# Vesper — Offline Android Music Player

Vesper is a native Kotlin / Jetpack Compose offline local music player built with **Media3 ExoPlayer**, **MediaSessionService**, **Room**, **DataStore Preferences**, **Coil**, and **Palette**.

No accounts, no streaming, no ads, no analytics, and **no `INTERNET` permission** — all indexing, search, playlists, artwork caching, and playback stay on-device.

## Architecture

- **`domain/model/`** — Immutable models and typed settings enums (`AppSettings`, `PlayerPreset`, `MiniPlayerStyle`, `NavTab`, `HomeSection`, etc.).
- **`domain/rules/LibraryRules.kt`** — Pure JVM-testable rules for sorting, filtering, deduplication, `"Play next"` insertion, shuffle-keeping-tapped-first, previous-track restart threshold, continue-listening candidacy, and safe session restore.
- **`data/db/`** — Room database (`VesperDatabase`) with tracks, playlists, entries, favorites, play history, excluded folders, hidden tracks, and local search history.
- **`data/datastore/`** — Typed `DataStore Preferences` persistence for all settings and the saved playback session.
- **`data/media/`** — Off-main-thread `MediaStoreScanner` (batched upsert, safe deletion guard, minimum duration filtering) and `ArtworkColorCache` (bounded LRU + small-bitmap `Palette` extraction).
- **`playback/`** — `VesperPlaybackService` (`MediaSessionService` owning the single `ExoPlayer` instance, audio focus, becoming-noisy handling, notification with explicit Stop action, and sleep timer) + `PlaybackController` (`MediaController` bridge with isolated progress polling).
- **`ui/`** — Compose + Material 3 dark glass-inspired UI with layered translucent surfaces (no full-screen blur), 4 full-player presets, 4 mini-player styles, customizable bottom nav bar & Home sections, Songs/Albums/Artists/Folders/Playlists/Favorites, debounced search, queue sheet, and full Settings screen.

## Build & Configuration

- **minSdk:** `24` (kept aligned with the project template; runtime branches handle API 26+ notification channels, API 29+ `RELATIVE_PATH`, and API 33+ `READ_MEDIA_AUDIO` / `POST_NOTIFICATIONS`).
- **compileSdk / targetSdk:** `37`
- **Build command:** `./gradlew :app:assembleDebug`
- **Unit tests:** `./gradlew :app:testDebugUnitTest`
- **GitHub Actions:** Pushing to `main` or `master` (or running the workflow manually from the **Actions** tab) automatically runs unit tests, restores `debug.keystore` from `debug.keystore.base64`, builds `app-debug.apk`, and uploads it as the `vesper-debug-apk` artifact. To also build a signed release APK, add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to your repository Secrets.

## Permissions

- `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (maxSdk 32) — used strictly for reading local device audio via MediaStore.
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `WAKE_LOCK` — required for uninterrupted background audio playback.
- `POST_NOTIFICATIONS` (optional, Android 13+) — displays playback notification controls when granted.
- `MANAGE_EXTERNAL_STORAGE` and `INTERNET` are **not** requested.

## How Scanning Works

1. On first launch after audio permission is granted, `MediaStoreScanner` runs off the main thread (`Dispatchers.IO`) and queries `MediaStore.Audio.Media`.
2. Tracks shorter than the configured minimum duration (default 30s; configurable to All / 15s / 30s / 60s) and non-audio MIME types are skipped.
3. Rows are deduplicated by stable MediaStore ID (`ms:<_ID>`) and upserted in batched Room transactions so playlists and favorites are preserved on rescan.
4. Opening tabs reads Room directly without rescanning storage. Pull-to-refresh or **Settings → Library → Rescan now** triggers a manual rescan.

## Audio Formats & Honest Limits

- ExoPlayer default extractors are enabled so **MP3, FLAC, WAV, AAC/M4A, OGG Vorbis, OPUS, and ALAC** play **when your device provides a compatible decoder**.
- Playback speed (`0.75x`–`2.0x`) uses ExoPlayer playback parameters and notes in the UI that speed adjusts pitch.
- **No bundled sample tracks:** a fresh install with no device audio displays proper empty states.
- **Queue & playlist reordering** uses accessible Up/Down controls on each row rather than custom drag-gesture physics, keeping list scrolling jitter-free on low-to-mid-range devices.
- **Verification scope:** Compilation and local JVM unit tests (`LibraryRulesTest` and Robolectric smoke test) are verified in this build environment. Live on-device playback, headset unplug, lock-screen controls, and real audio file decoding could not be executed in the headless build container (no emulator/ADB available).
