# How to Build & Download the Smilesleep APK

## Option 1: Direct Prebuilt APK (Fastest!)
- **`Smilesleep-debug.apk`** is already built, signed with the matching Firebase SHA-1 keystore, and saved right in the root folder of this project. You can download it straight from the file explorer and install it on your phone.

## Option 2: GitHub Actions (Automatic Cloud Builds)
If GitHub Actions says **`Missing ./app/google-services.json`** or **`debug.keystore.base64 not found`**, it means your GitHub repo doesn't have those two files yet (they are already included in this project and are safe to keep together).

### Quick Fix (pick either A or B):
- **A. Re-push / upload the two files to your repo:**
  - `app/google-services.json`
  - `debug.keystore.base64`
  - (Also update `.github/workflows/build-apk.yml` so it auto-finds them even inside subfolders.)
- **B. OR add them as GitHub Secrets:**
  1. Go to your GitHub repo → **Settings → Secrets and variables → Actions → New repository secret**.
  2. Add `GOOGLE_SERVICES_JSON` (paste the full contents of `app/google-services.json`).
  3. Add `DEBUG_KEYSTORE_BASE64` (paste the full contents of `debug.keystore.base64`).

Then open the **Actions** tab → **Build Smilesleep APK** → **Run workflow**, wait ~2–4 minutes, and download **`Smilesleep-debug-apk`** from **Artifacts**.

## What Was Fixed
- Updated `.github/workflows/build-apk.yml` to auto-locate `google-services.json` and `debug.keystore.base64` even if uploaded to a subfolder, and validate JSON before building.
- Keeps Gradle 9.3.1 fallback if `./gradlew` is missing.
- Keeps Google Sign-In working reliably by matching the Firebase SHA-1 keystore (`debug.keystore.base64`).
