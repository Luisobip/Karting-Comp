# Karting Companion for Android

Kotlin, Jetpack Compose and Material 3. Everything runs on the device: data is stored in Room and RaceFacer PDFs are parsed locally.

## Install the debug APK

1. Get `karting-companion-debug.apk` (or build it, see below).
2. With a phone connected over USB debugging: `adb install -r karting-companion-debug.apk`.
3. Without adb: copy the file to the phone, open it, and allow "Install unknown apps" for your file manager or browser when asked.

The debug build has the application id `com.kartingcompanion.app.debug`. Android 8.0 (API 26) or newer is required.

## Build

Requires JDK 17 and the Android SDK (platform 34). Point `sdk.dir` at the SDK in `android/local.properties`.

```bash
cd android
./gradlew :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

## Tests

```bash
cd android
./gradlew test
```

- `parser` unit tests parse the sample RaceFacer PDFs with Apache PDFBox and compare them to the web app's extracted JSON.
- `app` tests run the same parser through PdfBox-Android under Robolectric, and `UiSmokeTest` drives the Compose UI end to end (championship, wizard, PDF import, tabs). Screenshots land in `app/build/screenshots`.
- The sample PDFs contain real driver names and are not committed. Set `KARTING_SAMPLE_DIR` to a folder with them (default `/cursor/stores/self/uploads`). Tests that need them are skipped when the folder is missing.

## Layout

| Path | Purpose |
| --- | --- |
| `parser/` | Pure Kotlin RaceFacer parser. It takes glyph coordinates, so it has no Android dependency. |
| `app/.../pdf/PdfImporter.kt` | Extracts glyphs on device with PdfBox-Android and feeds the parser. |
| `app/.../data/` | Room entities, DAOs and repository. Parsed sheets are stored as JSON on the session row. |
| `app/.../ui/` | Navigation, view models and Compose screens. |

## Screens

- Home: Championships, Free races, Last race.
- All sessions: chronological list with a search bar (session, race, championship and driver names).
- Account: sign-in placeholder and local stats.
- New championship (points system optional), championship detail, season standings, drivers and karts.
- Race wizard (full screen, create and edit): race details, sessions with PDF import, penalties/warnings/notes, review.
- Race detail and session detail (penalties from the PDF, results, per-driver laps).

## Parser notes

- Race `Pos` is penalty-adjusted while `Gap`, `Int` and `Total` are raw, as printed by RaceFacer.
- The category is not in the PDF. It is guessed from the file name (`+85`, `+95`) and can be edited in the wizard.
- The venue is a logo in the PDF and is not extracted.
- Qualifying lap matrices can be incomplete in the PDF. The parser keeps the best time from the results table and shows a warning.
