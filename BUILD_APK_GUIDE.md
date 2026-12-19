# How to Build & Download the Smilesleep APK (No USB / No PC Needed)

Your **Smilesleep** Android project includes everything needed to build an installable APK directly in the cloud:

## Option 1: GitHub Actions (Free, Safe & Automatic — Recommended)
1. Upload / push this project folder to a free **GitHub** repository (the workflow file `.github/workflows/build-apk.yml` is already included!).
2. Open your repository on GitHub in your phone browser and tap the **Actions** tab.
3. Tap **Build Smilesleep APK** (it starts automatically on push, or tap **Run workflow**).
4. When the green checkmark finishes (~2–3 minutes), scroll down to **Artifacts** and tap **Smilesleep-debug-apk** to download the APK zip directly to your phone.
5. Unzip it, tap **`app-debug.apk`**, allow **Install unknown apps** for your browser/files app, and enjoy **Smilesleep**!

## Option 2: Ready-Made Debug APK Already Inside This Folder
- **`Smilesleep-debug.apk`** is also saved right in the root folder of this project.
- Note: if you edit the app later, use Option 1 (GitHub Actions) or **Android Studio** / **Codemagic** to generate a fresh APK.

## Key Features Included
- Uninterrupted screen-off background playback (Media3 `MediaSessionService` + WakeLock + Audio Focus)
- Full-screen **Now Playing** player with seekbar, equalizer animation, loop modes, queue, and live ambient mixer
- 8 built-in offline synthesized sleep sound templates (Rain, Heavy Storm, Brown Noise, Pink Noise, White Noise, Ocean Waves, Bedroom Fan, Fireplace)
- Device music scanner & search, SAF audio file picker, YouTube link metadata/thumbnail bookmarking, and HTTPS direct audio downloader
- Exact wake-up alarms with custom ringtones, fade-in, snooze, vibration, lock-screen ringing UI, and reboot recovery
- Light theme matching your design + optional **Dim Night Mode** toggle
