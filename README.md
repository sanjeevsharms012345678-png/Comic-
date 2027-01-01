# Comic World – Multilingual Comics Reader

A complete Android comics reader built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **OkHttp**, and Android's native **`PdfRenderer` / `PdfDocument`**.

## Features
- **12 Languages** with instant UI switching & RTL layout support for Arabic:
  हिंदी, English, Japanese, Korean, Chinese, Bengali, Tamil, Telugu, Marathi, Spanish, French, Arabic.
- **Library & Live Public-Domain Explore**:
  - 15 curated original multilingual comic series spanning **Adventure, Fantasy, Comedy, Mystery, and Superhero**.
  - Search by title/description/author, filter by language and category.
  - Browse & download free public-domain comics directly from **Internet Archive** (`archive.org`).
  - Import your own **PDF, JPG, PNG, or WebP** comics using Android's zero-permission document picker.
- **Full-Featured Comic Reader**:
  - Supports **JPG, PNG, WebP, and PDF** natively.
  - Vertical smooth scroll **and** horizontal paged swipe modes.
  - Next/Previous page buttons, page scrubber slider, Zoom In/Out buttons, pinch-to-zoom & double-tap zoom (1x–4x), drag panning, and immersive **Full-Screen Mode**.
  - Automatic reading progress persistence.
- **Real Offline Download System**:
  - Download individual chapters or entire series in **WebP, PNG, JPG, or PDF**.
  - Real **HTTP Range resumable downloads** for Archive.org PDFs and chunked resumable file exports for original comics.
  - Live progress bar, **Pause**, **Resume**, **Retry**, **Delete**, and **My Downloads** storage manager.
- **Premium Dark & Light Themes**:
  - Supports **System**, **Light** (Collector's Newsprint), and **Dark** (Midnight Ink & Amber Gold) themes.

## Build the APK

### Option 1: GitHub Actions (Automatic Artifact)
1. Push this repository to GitHub (`main` or `master` branch) — or open **Actions → Build Android APK → Run workflow**.
2. Wait for the **build-apk** job to finish.
3. Download **`comic-world-debug-apk`** from the workflow run's **Artifacts** section and extract `app-debug.apk`.

### Option 2: Build Locally
```bash
chmod +x ./gradlew
./gradlew assembleDebug
```
The compiled APK will be located at:
```
app/build/outputs/apk/debug/app-debug.apk
```
