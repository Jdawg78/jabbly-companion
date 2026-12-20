# Jabbly Companion (Android)

Companion Android app for **Jabbly Tabletop Suite** (`https://jabbly-tools.web.app`), reconstructed cleanly into Kotlin + Jetpack Compose + Firebase Auth/Firestore from the installed `com.jabbly.companion` APK (version `1.0`, `minSdk 24`, `targetSdk 36`).

## Features
- **Sessions** — Real-time public session browser (`sessions` where `isPublic == true`) and invite code lookup (`inviteCode`).
- **Characters** — Live character vault synced from `users/{uid}/characters` (**GURPS 4e**) and `users/{uid}/d20_characters` (**D&D 5e / d20**).
- **Tavern Chat** — Real-time messaging across `channels/{roomId}/messages` with built-in `/roll XdY[+|-Z]` dice bot parsing.
- **Dice Roller** — Quick polyhedral dice roller (`d4`, `d6`, `d8`, `d10`, `d12`, `d20`, `d100`) with modifier and roll history.
- **Auth** — Guest mode (`Guest-XXX`) plus username/email Firebase Auth sign-in (`username@users.jabbly.app` slug mapping matching the web suite).
- **OTA Updates** — Automatically checks GitHub Releases (`Jdawg78/jabbly-companion`) on launch (and via the top-bar update button), downloads the latest APK into cache, and triggers the Android package installer via `FileProvider`.

## Setup
1. Download your real `google-services.json` from the Firebase Console (`jabbly-optikl` → Android app `com.jabbly.companion`) and place it at `app/google-services.json`.
   *(An example template is provided at `app/google-services.json.example`; real `google-services.json` is git-ignored.)*
2. Open this folder in **Android Studio** (or build with `./gradlew assembleDebug` after adding a Gradle wrapper).

## OTA Updates (GitHub Releases)
The app checks `https://api.github.com/repos/Jdawg78/jabbly-companion/releases/latest` on startup and whenever you tap the update icon in the top bar.

To publish a new OTA update:
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` (e.g. `versionCode = 2`, `versionName = "1.1"`).
2. Commit and push a matching tag:
   ```bash
   git tag v1.1
   git push origin v1.1
   ```
3. Either let `.github/workflows/release.yml` build & attach the APK automatically (requires `GOOGLE_SERVICES_JSON` repo secret; optional `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` for signed release APKs), **or** upload your locally built APK manually:
   ```bash
   gh release create v1.1 app/build/outputs/apk/debug/app-debug.apk --generate-notes
   ```
> **Signing note:** Android only lets an OTA APK overwrite an installed app if both are signed with the **same keystore** (debug-to-debug from the same machine or release-to-release with your saved keystore).

## Architecture Notes (from APK `9e00757d...742`)
- **Theme**: Dark Jabbly palette (`#0E121F` background, `#F5A623` amber primary, `#7AD7FF` cyan secondary).
- **Firestore collections observed**:
  - `users/{uid}` (username, color)
  - `users/{uid}/characters` (GURPS 4e)
  - `users/{uid}/d20_characters` (D&D 5e / d20)
  - `sessions` (`isPublic`, `inviteCode`, `name`, `system`, `description`, `gmName`, `players`)
  - `channels/{roomId}/messages` (`author`, `color`, `text`, `system`, `ts`, `clientTs`)
- **Next optional upgrades**: Add `v5_characters`, `cyberpunk_characters`, and `coc_characters` listeners in `JabblyRepository.kt` to match all 5 web systems, plus `community_packs` browsing.
