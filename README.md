# MIQRA — Quran learning for Android

MIQRA is an Android/Kotlin starter project with:
- Quran surah list and full surah/ayah text from the AlQuran Cloud API
- Arabic text and Indonesian translation
- audio playback for ayahs
- tajwid learning notes and a short quiz
- guided voice practice using Android SpeechRecognizer (device language support required)
- GitHub Actions workflow to build a debug APK

## Important accuracy note
The voice practice screen can capture/transcribe speech and guide repetition. It does **not** yet provide reliable phoneme-level tajwid grading (makharij, mad duration, ghunnah, etc.). A dedicated Arabic recitation evaluation model/backend and review by qualified teachers are needed before presenting automated tajwid scores as authoritative.

Quran content is loaded online from `api.alquran.cloud`; internet is required. Verify the chosen mushaf, translation, and reciter before public release.

## Build on GitHub
1. Create a repository, for example `aazri8114-png/miqra`.
2. Upload/push the contents of this folder to the repository's `main` branch.
3. Open **Actions** and run **Build MIQRA APK**, or push to `main`.
4. Download `MIQRA-debug-apk` from the workflow artifact.

## Build locally
Requires JDK 17, Android SDK, and Gradle 8.9:
```bash
gradle assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`

Package: `com.noble.miqra`
