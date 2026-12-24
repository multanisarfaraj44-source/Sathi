# Saathi (साथी) — Voice-First AI Android Assistant

Saathi is a native Android app (Kotlin, Jetpack Compose, Material 3) powered by Gemini via Firebase AI Logic. It supports **Hindi, Gujarati, English, and Hinglish** voice interaction, on-device notes/tasks/reminders, safe phone controls, and an HTML mini-app builder.

## GitHub se APK kaise banayein (Auto Build)

This repository includes a ready-to-use GitHub Actions workflow (`.github/workflows/build-apk.yml`) so your code automatically converts into an installable APK on GitHub:

1. AI Studio se project ko **GitHub** par push karein.
2. GitHub repo mein **Actions** tab kholein.
3. **Build Saathi APK** workflow automatically chalega (ya **Run workflow** dabayein).
4. Build green hone ke baad neeche **Artifacts** section se **`Saathi-debug-apk`** download karein, ZIP unzip karein aur `app-debug.apk` phone mein install karein.

### Notes
- **No API key needed:** AI calls use Firebase AI Logic configured via `app/google-services.json`.
- **Debug keystore (optional):** If `DEBUG_KEYSTORE_BASE64` is not set in GitHub Actions Secrets, the workflow generates a temporary CI debug keystore automatically so the APK builds immediately.
  - *Note:* If Firebase App Check enforcement is enabled for release/external builds, add the SHA-1 of your signing keystore (or set `DEBUG_KEYSTORE_BASE64`) in Firebase Console.

## Local Build (Android Studio)

1. Open this folder in Android Studio.
2. Ensure `debug.keystore` exists in the project root (standard Android debug keystore with alias `androiddebugkey`, password `android`).
3. Run `./gradlew :app:assembleDebug` or click **Run**.
