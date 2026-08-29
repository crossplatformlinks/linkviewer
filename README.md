# Link Viewer

A fast, dark PDF reader for Android — part of the **Link Ecosystem** app suite.

Link Viewer auto-scans your device for PDFs, keeps them in a searchable Room-backed
library, and opens them in a continuous-scroll reader with page scrubbing,
in-document search, bookmarks, page thumbnails, per-file reading settings and a
fixed AdMob banner on every screen.

## Features

- **Auto-scanning library** — MediaStore scan for `application/pdf`, grid/list views,
  search + sort, recent files, pull-to-refresh.
- **Continuous-scroll reader** — native pinch/double-tap zoom (Pdf-Viewer), auto-hiding
  toolbar, JetBrains Mono page indicator, page slider/scrubber.
- **In-document text search** — PDFBox-powered, per-page match list with navigation.
- **Bookmarks & page overview** — bookmark any page, browse all bookmarks, jump via
  thumbnail grid.
- **Global + per-file settings** — theme (dark/sepia/night), default zoom, scroll mode,
  keep-screen-on, auto-hide delay, library default view, thumbnails toggle; overridable
  per file.
- **Open-With** — handles `ACTION_VIEW` / `ACTION_SEND` for `application/pdf` from other apps.
- **Ads** — AdMob banner fixed at the bottom of every screen (never overlapped by content).

## Requirements

- Android SDK 34 (compileSdk), minSdk 24
- JDK 17
- Android Studio (or Gradle 8.x CLI)

## Build & run

1. Create `local.properties` from the example and point it at your SDK:

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ADMOB_APP_ID=ca-app-pub-3940256099942544~3347511713
   ```

   `ADMOB_APP_ID` is optional: the build falls back to Google's official test App ID.

2. Build and install:

   ```bash
   ./gradlew :app:assembleDebug
   ```

3. Open a PDF from the app's library, or open/share a PDF from another app into
   Link Viewer.

## AdMob setup (before release)

The project ships with **test ad units** so it works out of the box. Before
publishing, swap in your real IDs:

1. **App ID** — replace the `ADMOB_APP_ID` value in `local.properties` (or the fallback
   in `app/build.gradle.kts`) with your AdMob app ID.
2. **Banner unit ID** — replace the test ID in
   `app/src/main/java/com/linkecosystem/linkviewer/ads/AdConfig.kt` (marked
   `// SWAP-IN POINT`).

AdMob test IDs used: App ID `ca-app-pub-3940256099942544~3347511713`,
banner `ca-app-pub-3940256099942544/6300978111`.

## Tech stack

- Kotlin, MVVM (ViewModel + Repository), single-activity + Jetpack Navigation + Drawer
- Room (documents, per-file settings, bookmarks), DataStore (global preferences)
- MediaStore scanning + thumbnails
- `io.github.afreakyelf:Pdf-Viewer` 2.4.0 (continuous scroll rendering)
- `com.tom-roush:pdfbox-android` 2.0.27.0 (text search)
- Google Mobile Ads SDK 23.2.0

## Project layout

```
app/src/main/java/com/linkecosystem/linkviewer/
├── ads/            # AdConfig (swap-in point) + banner attach helper
├── data/           # Room: dao/, db/, model/; repo/; datastore/AppSettings
├── ui/
│   ├── library/    # Library, Recent, Bookmarks, Permission rationale
│   ├── reader/     # ReaderActivity, sheets, search, thumbnails
│   └── settings/   # Global settings, About
└── utils/          # PdfScanner, ThumbnailUtils, FileUtils, Formatters, PdfTextIndex
```

## Notes

- Room `exportSchema = true`: schemas are exported to `app/schemas`.
- `reset app data` clears the library index, per-file settings and bookmarks.
- The app stores `lastReadPage` per file and resumes there when you reopen it.
