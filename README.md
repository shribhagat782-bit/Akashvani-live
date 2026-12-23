# Akashvani Live

Live All India Radio Android app built with Kotlin, Jetpack Compose, and Media3 ExoPlayer in a neon blue-to-magenta dark player theme.

## GitHub Actions (Automatic APK Build)

This repository includes `.github/workflows/android.yml`:

- **Debug APK (Automatic):** Runs on every push to `main` / `master`, pull requests, and manual runs (`workflow_dispatch`).
  - Download your APK from **Actions → Build Android APK → Artifacts → `Akashvani-Live-debug-apk`**.
  - Automatically restores `debug.keystore` from `debug.keystore.base64` (or generates a fallback keystore if missing).
- **Signed Release APK & AAB (Optional):** Runs on manual trigger or git tags (`v*`) when these repository secrets are added under **Settings → Secrets and variables → Actions**:
  - `KEYSTORE_BASE64` — base64-encoded upload keystore (`.jks`)
  - `STORE_PASSWORD` — keystore password
  - `KEY_PASSWORD` — key password (alias: `upload`)
