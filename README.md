# COMIC WORLD – Android APK & GitHub Releases

- **App Name:** `COMIC WORLD`
- **Package ID:** `com.comicworld.reader`
- **Debug APK Path:** `app/build/outputs/apk/debug/app-debug.apk`
- **Release APK Path (when signing secrets set):** `app/build/outputs/apk/release/app-release.apk`
- **GitHub Actions Workflow:** `.github/workflows/build.yml`
- **Artifact Name:** `COMIC-WORLD-ANDROID-APK`
- **GitHub Release Name:** `COMIC WORLD` (tag: `latest`)

---

## मोबाइल से APK डाउनलोड और इंस्टॉल करने की आसान हिंदी गाइड

1. **GitHub पर कोड Push करें**
   - AI Studio में **GitHub** बटन दबाएँ और इस प्रोजेक्ट को अपनी Repository की **`main`** branch में Push करें।
2. **GitHub Actions अपने-आप APK और Release बनाएगा**
   - मोबाइल Chrome ब्राउज़र में अपनी GitHub Repository खोलें → **Actions** टैब पर टैप करें → **`COMIC WORLD APK Builder`** देखें (हरा ✅ टिक आने तक 3–5 मिनट इंतज़ार करें)।
3. **Direct Download Link (बिना Unzip किए सीधे APK डाउनलोड!)**
   - अपनी Repository के मुख्य पेज पर **Releases → `COMIC WORLD`** खोलें (या Actions Summary में दिया गया direct link दबाएँ)।
   - **Assets** सेक्शन में से सीधे **`app-debug.apk`** पर टैप करें (अगर आपने signing secrets जोड़े हैं तो **`app-release.apk`** भी दिखेगा)।
   - *(विकल्प: आप Actions run के अंदर **Artifacts → `COMIC-WORLD-ANDROID-APK`** से भी ZIP डाउनलोड कर सकते हैं।)*
4. **मोबाइल में इंस्टॉल करें**
   - डाउनलोड हुई **`app-debug.apk`** (या `app-release.apk`) पर टैप करें।
   - अगर पूछे तो **Settings → Allow from this source (अज्ञात स्रोत)** चालू करें।
   - **Install** दबाएँ — **COMIC WORLD** तैयार है!

### Release APK बनाने के लिए (वैकल्पिक)
GitHub Repository → **Settings → Secrets and variables → Actions** में जोड़ें:
- `KEYSTORE_BASE64`: अपनी `.jks` keystore का Base64 टेक्स्ट (alias: `upload`)
- `STORE_PASSWORD`: Keystore पासवर्ड
- `KEY_PASSWORD`: Key पासवर्ड
