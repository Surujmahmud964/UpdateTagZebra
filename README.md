# Update Tag Zebra — GitHub Actions APK Builder

## GitHub-এ আপলোড
1. এই ZIP Extract করুন।
2. GitHub-এ `UpdateTagZebra` নামে নতুন repository বানান।
3. Extract করা ফোল্ডারের ভেতরের সব ফাইল ও `.github` ফোল্ডার repository-র root-এ upload করুন।
4. `Actions` tab খুলুন; workflow enable করতে বললে enable করুন।
5. `Build Android APK` workflow → `Run workflow` চাপুন।
6. Build শেষ হলে নিচে `Artifacts` থেকে `UpdateTagZebra-debug-apk` ডাউনলোড করুন।
7. ZIP extract করে `app-debug.apk` Android ফোনে install করুন।

## ফোনে প্রিন্ট
- Android Bluetooth settings থেকে আগে Zebra printer pair করুন।
- অ্যাপ খুলে Excel/ছবি থেকে ডাটা লোড করুন, ট্যাগ queue করুন, Print চাপুন।
- Paired printer list থেকে Zebra নির্বাচন করুন।
- অ্যাপটি Bluetooth Classic SPP (serial) দিয়ে ZPL পাঠায়।

## গুরুত্বপূর্ণ
- এটি debug APK; Play Store release APK নয়।
- Printer-এর Bluetooth Classic SPP profile সক্রিয় থাকতে হবে। BLE-only printer connection এই build-এ নেই।
- ZPL label dimensions 100 x 53 mm, 203 dpi (800 x 424 dots) হিসেবে দেওয়া। 300 dpi হলে ZPL dimensions বদলাতে হবে।
- Darkness, speed, media calibration-এর মতো printer settings printer-এ সেট করুন। Zebra Print অ্যাপের private preferences অন্য অ্যাপ পড়তে পারে না।
- বাংলা glyph standard Zebra font-এ নাও থাকতে পারে; বাংলা text print করতে compatible Bengali font install/encode support দরকার।
- প্রথমে একটি test label দিয়ে যাচাই করুন; printer model/configuration ভেদে adjustment লাগতে পারে।
