# How to Build & Download the Smilesleep APK (No USB / No PC Needed)

## Option 1: GitHub Actions (Recommended — Free & Fixed!)
Your workflow file **`.github/workflows/build-apk.yml`** now works automatically **even if `gradlew` or `debug.keystore` are missing** from your GitHub repo!

1. If you already uploaded the project to GitHub, open **`.github/workflows/build-apk.yml`** in your GitHub repo, tap the pencil (edit) icon, and replace its contents with the updated `.github/workflows/build-apk.yml` (or re-upload the exported ZIP).
2. Open the **Actions** tab on GitHub and tap **Build Smilesleep APK** → **Run workflow** (it also runs automatically on every push).
3. Wait ~2–4 minutes until the green checkmark appears.
4. Scroll down to **Artifacts** and tap **Smilesleep-debug-apk** to download the APK zip directly to your phone.
5. Unzip it, tap **`app-debug.apk`**, allow **Install unknown apps**, and enjoy **Smilesleep**!

## Option 2: Direct Prebuilt APK
- **`Smilesleep-debug.apk`** is also saved right in the root folder of this project.

## What Was Fixed for GitHub Actions
- Uses **Gradle 9.3.1** directly via `gradle/actions/setup-gradle@v4` if `./gradlew` is missing (fixes exit code `127: ./gradlew: No such file or directory`).
- Auto-detects the Android project root even if uploaded inside a subfolder.
- Restores `debug.keystore` from `debug.keystore.base64` (or generates one via `keytool` if missing, since `debug.keystore` is gitignored).
- Automatically accepts Android SDK licenses before compiling.
