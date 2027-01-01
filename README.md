# COMIC WORLD – Multilingual Comics Reader

A complete Android comics reader built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **OkHttp**, and Android's native **`PdfRenderer` / `PdfDocument`**.

- **App Name:** `COMIC WORLD`
- **Application ID:** `com.comicworld.reader`
- **APK Output Paths:**
  - Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
  - Signed Release APK: `app/build/outputs/apk/release/app-release.apk`

## Features
- **12 Languages** including **Hindi (हिंदी)**, **English**, Japanese, Korean, Chinese, Bengali, Tamil, Telugu, Marathi, Spanish, French, and Arabic (RTL).
- **Library & Live Public-Domain Explore** (Internet Archive `archive.org`) + local **PDF / JPG / PNG / WebP** file import.
- **Comic Reader**: Vertical smooth scroll, horizontal page swipe, Next/Previous buttons, page scrubber, pinch/double-tap/button zoom, panning, and full-screen reading mode.
- **Offline Download Manager**: Download full comics or individual chapters in WebP/PNG/JPG/PDF with progress bar, pause, resume, retry, and delete.
- **Dark & Light Themes** + custom adaptive launcher icon.

---

## मोबाइल से APK डाउनलोड और इंस्टॉल करने की आसान हिंदी गाइड

1. **GitHub पर कोड भेजें**
   - AI Studio में नीचे दिए गए **GitHub** बटन पर टैप करके इस प्रोजेक्ट को अपने GitHub खाते में Push करें।
2. **GitHub Actions खोलें**
   - अपने मोबाइल ब्राउज़र (Chrome) में GitHub Repository खोलें।
   - ऊपर **Actions** टैब पर टैप करें।
   - **Build COMIC WORLD APK** नाम के latest workflow को खोलें (हरा ✅ टिक आने का इंतज़ार करें — लगभग 3 से 5 मिनट लगते हैं)।
3. **APK डाउनलोड करें**
   - नीचे स्क्रॉल करके **Artifacts** सेक्शन में जाएँ।
   - **`COMIC-WORLD-APK`** पर टैप करके ZIP फाइल डाउनलोड करें।
   - डाउनलोड हुई ZIP फाइल को **Files / File Manager** ऐप से Extract (Unzip) करें।
   - अंदर आपको दो फाइलें मिलेंगी:
     - `app-debug.apk`
     - `app-release.apk` (Signed Release APK — इसे इंस्टॉल करें)
4. **मोबाइल में इंस्टॉल करें**
   - `app-release.apk` पर टैप करें।
   - अगर **Unknown Apps / अज्ञात स्रोत** की अनुमति मांगे, तो **Settings → Allow from this source** चालू करें।
   - **Install** पर टैप करें — **COMIC WORLD** आपके फोन में खुल जाएगा!

### स्थायी Release Signing Secrets (वैकल्पिक — Play Store के लिए)
GitHub Repository → **Settings → Secrets and variables → Actions** में ये 3 Secrets जोड़ने पर Workflow हर बार आपकी अपनी permanently signed Release Key इस्तेमाल करेगा:
- `KEYSTORE_BASE64`: अपनी `.jks` फाइल का Base64 टेक्स्ट (alias: `upload`)
- `STORE_PASSWORD`: Keystore पासवर्ड
- `KEY_PASSWORD`: Key पासवर्ड

*(Secrets न होने पर भी Workflow एक अस्थायी secure key से signed `app-release.apk` बना देगा ताकि आप तुरंत मोबाइल पर इंस्टॉल कर सकें।)*

---

## Build Locally (Gradle)
```bash
chmod +x ./gradlew
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew assembleDebug assembleRelease
```
