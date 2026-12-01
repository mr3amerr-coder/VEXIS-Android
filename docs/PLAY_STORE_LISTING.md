# VEXIS — Google Play Store Submission Kit (2026 Compliant)

## 1. Technical Compliance Checklist (2026)
- [x] `compileSdk = 36` & `targetSdk = 36` (Android 16 — mandatory since August 31, 2026)
- [x] `minSdk = 24` (Android 7.0+ — covers >98% of active devices)
- [x] 100% Pure Kotlin / Jetpack Compose — **zero native `.so` libraries** (automatically passes 16 KB memory page size checks)
- [x] Mandatory Edge-to-Edge UI (`enableEdgeToEdge()` + `safeDrawingPadding()`)
- [x] Predictive Back Gesture enabled (`android:enableOnBackInvokedCallback="true"`)
- [x] R8 Minification + Resource Shrinking enabled on `release`
- [x] Adaptive Vector Icon + Monochrome Themed Icon (Android 13+)
- [x] Zero sensitive permissions (only `VIBRATE`)

## 2. Store Listing Copy
- **App Title (30 chars max):** `VEXIS: Kinetic Orbit Arcade`
- **Short Description (80 chars max):**
  `Switch rings. Graze danger. Shatter hazards in this tactile one-thumb arcade.`
- **Full Description:**
  Master the rhythm of dual-ring orbital precision in **VEXIS** — an architectural, zero-clutter kinetic arcade game built for pure flow.

  **ONE-THUMB PRECISION**
  • **Tap** to phase-switch between the Inner and Outer rings with instant snap response.
  • **Swipe** to reverse your orbital direction on a dime (or enable Split-Touch in Settings).

  **RISK, REWARD & NOVA SHATTER**
  • Collect golden Resonance Nodes to climb a procedural pentatonic scale and stack up to an **x8 Combo Multiplier**.
  • **GRAZE** hazards by a razor-thin margin to trigger hit-stop sparks, bonus points, and rapid **Nova Charge**.
  • When your core reaches 100%, your next Ring Switch unleashes a **Nova Shatter** shockwave that vaporizes every hazard on screen.

  **THREE DISTINCT MODES**
  • **Arcade:** Escalating 4-phase choreography — Calibration, Twin Arcs, Pulse Waves, and Singularity.
  • **Daily Trial:** One deterministic seeded pattern every day for everyone, with Bronze, Silver, Gold, and Obsidian medals.
  • **Zen Drift:** Zero hazards, pure harmonic node-chaining.

  **EARNED ARCHITECTURAL THEMES**
  Unlock *Alabaster Ink*, *Cobalt Dusk*, and *Monolith Violet* purely through skill milestones. Zero pay-to-win, zero ads, 100% offline.

## 3. Data Safety & Content Rating Answers
- **Does your app collect or share any of the required user data types?** → **No**
- **Content Rating:** Everyone / PEGI 3 (no violence, no user-generated content, no ads, no IAP)
- **Category:** Games → Arcade

## 4. Generating Your Release Keystore (One-Time Setup)
Run this locally on your PC:
```bash
keytool -genkey -v -keystore vexis-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias vexis
```
Then encode it to Base64 for GitHub Actions:
- **Windows PowerShell:**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("vexis-release.jks")) | Set-Clipboard
  ```
Add these 4 Repository Secrets in GitHub (`Settings → Secrets and variables → Actions`):
1. `KEYSTORE_BASE64` — Paste the Base64 string
2. `KEYSTORE_PASSWORD` — Your keystore password
3. `KEY_ALIAS` — `vexis`
4. `KEY_PASSWORD` — Your key password

Push a tag like `git tag v1.0.0 && git push origin v1.0.0` to automatically generate your signed **Release APK** and **Google Play `.aab` bundle**!
