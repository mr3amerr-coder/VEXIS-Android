# VEXIS — Phase-Shift Kinetic Arcade (Android)

A minimalist, tactile, 60–120fps Android arcade game built with **Kotlin**, **Jetpack Compose Canvas**, procedural **PCM Pentatonic Audio Synthesis**, and **Google Play 2026 (API 36)** compliance out of the box.

## Build APK Automatically on GitHub (No Android Studio Needed)
1. Create a new GitHub repository and upload all files from this folder.
2. Push to `main`.
3. Open the **Actions** tab → click **Build Debug APK & Run Tests**.
4. Download **VEXIS-debug-apk** from the Artifacts section and install it on your Android phone!

## Build Signed Release APK + Play Store `.aab`
See [`docs/PLAY_STORE_LISTING.md`](docs/PLAY_STORE_LISTING.md) for the 60-second keystore setup and Play Console checklist.

## Project Structure
- `app/src/main/java/com/vexis/game/engine/` — Pure Kotlin game loop, physics, collision, graze/nova logic, and vector renderer
- `app/src/main/java/com/vexis/game/audio/` — Zero-dependency real-time PCM audio synth & Android haptics
- `app/src/main/java/com/vexis/game/data/` — Local persistence & unlockable themes
- `app/src/main/java/com/vexis/game/ui/` — Edge-to-edge Compose screens (Home, Arena, Vault, Settings, Game Over)
- `.github/workflows/` — Automated Debug APK + Signed Play Store AAB pipelines
