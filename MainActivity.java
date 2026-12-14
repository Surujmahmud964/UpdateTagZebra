package com.suruj.updatetagzebra;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import android.content.Intent;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int REQ_BT = 71;
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private WebView web;
    private BluetoothAdapter adapter;
    private ValueCallback<android.net.Uri[]> fileCallback;
    private static final int REQ_FILE = 72;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        adapter = BluetoothAdapter.getDefaultAdapter();
        web = new WebView(this);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<android.net.Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                try { startActivityForResult(intent, REQ_FILE); }
                catch (Exception e) { fileCallback = null; return false; }
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new PrinterBridge(), "AndroidPrinter");
        web.loadUrl("file:///android_asset/index.html");
    }

    private class PrinterBridge {
        @JavascriptInterface public void printTags(String json) {
            runOnUiThread(() -> {
                if (adapter == null) { toast("এই ফোনে Bluetooth নেই।"); return; }
                if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQ_BT);
                    toast("Bluetooth permission দিন, তারপর আবার Print চাপুন।");
                    return;
                }
                choosePrinter(json);
            });
        }
    }

    private void choosePrinter(String json) {
        try {
            if (!adapter.isEnabled()) { toast("আগে ফোনের Bluetooth চালু করুন।"); return; }
            Set<BluetoothDevice> bonded = adapter.getBondedDevices();
            ArrayList<BluetoothDevice> devices = new ArrayList<>(bonded);
            if (devices.isEmpty()) { toast("আগে Android Bluetooth Settings থেকে Zebra printer pair করুন।"); return; }
            String[] names = new String[devices.size()];
            for (int i=0;i<devices.size();i++) {
                BluetoothDevice d = devices.get(i);
                names[i] = (d.getName()==null ? "Bluetooth Printer" : d.getName()) + "  (" + d.getAddress() + ")";
            }
            new AlertDialog.Builder(this).setTitle("Paired Printer নির্বাচন করুন")
                .setItems(names, (dialog, which) -> sendToPrinter(devices.get(which), json)).setNegativeButton("Cancel", null).show();
        } catch (SecurityException e) { toast("Bluetooth permission পাওয়া যায়নি।"); }
    }

    private void sendToPrinter(BluetoothDevice device, String json) {
        new Thread(() -> {
            BluetoothSocket socket = null;
            try {
                JSONArray tags = new JSONArray(json);
                StringBuilder data = new StringBuilder();
                for (int i=0;i<tags.length();i++) data.append(toZpl(tags.getJSONObject(i)));
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
                socket.connect();
                OutputStream out = socket.getOutputStream();
                out.write(data.toString().getBytes(StandardCharsets.UTF_8));
                out.flush();
                runOnUiThread(() -> toast("প্রিন্ট ডাটা পাঠানো হয়েছে।"));
            } catch (Exception e) {
                String msg = e.getMessage()==null ? "Bluetooth print failed" : e.getMessage();
                runOnUiThread(() -> toast("প্রিন্ট হয়নি: " + msg));
            } finally {
                try { if (socket != null) socket.close(); } catch (Exception ignored) {}
            }
        }).start();
    }

    // 100 x 53 mm at 203 dpi = approximately 800 x 424 dots.
    private String toZpl(JSONObject d) throws Exception {
        String[] labels = {"Order Name","Code","Item Name","Color","Qty","Op Name","Op ID","Date & Shift","Line & MC","Sr Op"};
        String[] keys = {"order","code","item","color","qty","op","opid","dateShift","lineMc","sr"};
        String date = d.optString("date","");
        String shift = d.optString("shift","");
        String[] values = {
            d.optString("order",""), d.optString("code",""), d.optString("item",""),
            d.optString("color",""), d.optString("qty","") + (d.optString("qty","").isEmpty() ? "" : " PCS"),
            d.optString("op",""), d.optString("opid",""), date + " (" + shift + ")",
            "Line: " + d.optString("line","—") + "   MC: " + d.optString("mc","—"), d.optString("sr","")
        };
        StringBuilder z = new StringBuilder("^XA^CI28^PW800^LL424^LH0,0");
        int rowH = 42;
        for (int i=0;i<labels.length;i++) {
            int y = i * rowH;
            z.append("^FO0,").append(y).append("^GB800,").append(rowH).append(",2^FS");
            z.append("^FO0,").append(y+8).append("^A0N,20,18^FB238,1,0,C,0^FD").append(clean(labels[i])).append("^FS");
            z.append("^FO240,").append(y+7).append("^A0N,22,20^FB555,1,0,C,0^FD").append(clean(values[i])).append("^FS");
            z.append("^FO238,").append(y).append("^GB2,").append(rowH).append(",2^FS");
        }
        z.append("^XZ");
        return z.toString();
    }

    private String clean(String s) {
        if (s == null) return "";
        return s.replace("^"," ").replace("~"," ").replace("\n"," ").replace("\r"," ");
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_BT && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED)
            toast("Bluetooth permission দেওয়া হয়েছে। এবার Print চাপুন।");
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            android.net.Uri[] result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }
    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
