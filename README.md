# COMIC WORLD – Multilingual Comics Reader

- **App Name:** `COMIC WORLD`
- **Package ID:** `com.comicworld.reader`
- **Gradle:** `9.3.1` | **AGP:** `9.1.1` | **Kotlin:** `2.4.21`
- **SDK:** `compileSdk 37` (`android-37.0`), `targetSdk 37`, `minSdk 24`
- **JDK:** `17` (Temurin)
- **GitHub Actions Workflow:** `.github/workflows/build.yml`
- **Artifact Name:** `COMIC-WORLD-ANDROID-APK`

---

## मोबाइल से APK बनाने और डाउनलोड करने की सरल हिंदी गाइड

1. **GitHub पर प्रोजेक्ट Push करें**
   - AI Studio में **GitHub** बटन दबाकर यह पूरा प्रोजेक्ट अपने GitHub Repository की **`main`** branch में Push करें।
2. **GitHub Actions खोलें**
   - अपने Android मोबाइल के Chrome ब्राउज़र में अपनी GitHub Repository खोलें।
   - ऊपर **Actions** टैब पर टैप करें।
   - बाईं ओर (या ड्रॉपडाउन में) **`COMIC WORLD APK Builder`** चुनें।
   - Push करते ही build अपने-आप शुरू हो जाता है। चाहें तो **Run workflow → Run workflow** दबाकर खुद भी शुरू कर सकते हैं।
3. **Build पूरा होने का इंतज़ार करें**
   - हरा ✅ टिक दिखने तक प्रतीक्षा करें (लगभग 3–5 मिनट)।
   - अगर कोई लाल ❌ error आए, तो उस step पर टैप करके exact log देख सकते हैं।
4. **APK डाउनलोड करें**
   - उस completed workflow run के अंदर नीचे **Artifacts** सेक्शन में जाएँ।
   - **`COMIC-WORLD-ANDROID-APK`** पर टैप करें — एक `.zip` फ़ाइल डाउनलोड होगी।
   - **Files / File Manager** ऐप से उसे **Extract / Unzip** करें — अंदर `app-debug.apk` मिलेगा।
5. **मोबाइल में इंस्टॉल करें**
   - `app-debug.apk` पर टैप करें।
   - अगर पूछे तो **Settings → Allow from this source (अज्ञात स्रोत)** चालू करें और **Install** दबाएँ।
