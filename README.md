# حكاياتي الصوتية — Hikayaty Audio Reader

Arabic audiobook reader for Android, built from source in this repository.
No Gradle, no Android Studio, no external services.

## What it does

- **Library.** Three public-domain Arabic books ship with the app (حي بن يقظان، كليلة ودمنة،
  مقامات الحريري). Anything you add lands in the same list and opens the same way.
- **Import.** A PDF from the phone's file picker, or a book by name from Arabic Wikisource
  (the page plus its chapters). Extracted text is cleaned once, before it is stored or
  spoken: literal `\n` escapes, direction marks, repeated blank lines and page furniture
  are removed, and pages that still look like noise are dropped.
- **Pictures.** Every section gets a real photograph from Wikimedia Commons, with the
  author and licence kept and shown under the player. The next sections are fetched
  ahead of the reader, so a section never opens blank.
- **Voices.** One interface (`Tts`), two engines behind it:
  - `GeminiTts` — Google AI Studio, voices Charon (male) and Kore (female).
  - `EdgeTts` — Microsoft Edge neural voices `ar-EG-ShakirNeural` and `ar-EG-SalmaNeural`,
    used when Gemini refuses, the day's quota is spent, or the phone is offline.
  If neither can produce audio the player says so in one line and offers a retry; it never
  returns silently.
- **Player.** Play and pause, fifteen-second jumps, previous and next section, playback
  speed (١× ١٫٢٥× ١٫٥× ٠٫٧٥×) and a male/female voice switch. One `MediaPlayer` behind a
  foreground service, so the book keeps playing with the screen off, with the notification
  reading the same state.
- **Look.** Light and dark palettes, Arabic-Indic digits, right-to-left layouts.

## Build

    ./build.sh [output.apk]

Requires the Android build-tools (`aapt2`, `d8`, `zipalign`, `apksigner`), an
`android.jar` for API 34, the Eclipse compiler (`ecj.jar`), PDFBox for Android
(`classes.jar`) and a keystore. Paths can be overridden with the environment variables
`BT`, `AJ`, `ECJ`, `PDFBOX`, `KS` and `KSPASS` at the top of the script.

The speech key is **not** in this repository. To build a personal APK with the Gemini
voice enabled:

    KEYFILE=/path/to/key.txt ./build.sh out.apk

The key is copied in as `assets/key.txt` while the APK is assembled and never appears in
the source.

## Layout

    AndroidManifest.xml
    build.sh
    assets/catalogue.json          three bundled books, section by section
    res/                           layouts, colours (light and night), icon
    src/com/moamen/hikayaty/
      MainActivity                 library, import by PDF and by name, prefetch
      PlayerActivity               one section at a time, art, controls
      PlaybackService              MediaPlayer + notification, one source of truth
      Catalogue                    bundled books and the imported library
      PdfImport                    PDFBox extraction through TextClean
      TextClean                    the cleaning rules everything passes through
      Commons                      Wikimedia Commons search and download
      Http, Wav                    small helpers
      Tts, GeminiTts, EdgeTts, EdgeClient

## Licence

Code: MIT (see `LICENSE`). Books are public domain. Photographs come from Wikimedia
Commons under their own licences, credited in the app next to each picture.
