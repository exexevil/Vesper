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

## Build Requirements & Configuration

- **JDK:** `21` (Temurin recommended; bytecode targets Java `11`)
- **Gradle Wrapper:** `9.3.1` (`./gradlew`)
- **Android Gradle Plugin:** `9.1.1`
- **Kotlin:** `2.4.21` (Compose compiler plugin, KSP `2.3.14`)
- **Android SDK:** `compileSdk 37.0` / `targetSdk 37` / `minSdk 24` (`build-tools;37.0.0`, `platforms;android-37.0`)
- **Application ID:** `com.aistudio.vesper.kqmztx` (`namespace = "com.example"`)

### Local Build & Test Commands

```bash
# Make Gradle Wrapper executable (macOS/Linux)
chmod +x gradlew

# Run unit and Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

Before building locally, make sure `debug.keystore` exists in the project root. You can restore the repo's debug keystore with:

```bash
base64 --decode debug.keystore.base64 > debug.keystore
```

## Automated GitHub Actions APK Build

The workflow at **`.github/workflows/build-apk.yml`** builds and tests Vesper automatically on GitHub.

### Triggers

- Every push to **`main`** or **`master`**
- Every Git tag matching **`v*`**
- Every pull request targeting **`main`** or **`master`**
- Manual runs via **workflow_dispatch**

### What the Workflow Does

1. Checks out the repository and sets up **JDK 21 (Temurin)**.
2. Configures the Android SDK (`android-actions/setup-android@v4`), accepts licenses, installs `platform-tools`, `build-tools;37.0.0`, and `platforms;android-37.0`, and symlinks `platforms/android-37` to `android-37.0` if needed.
3. Configures **Gradle** with dependency/build caching (`gradle/actions/setup-gradle@v6`, `basic` cache provider).
4. Verifies required Gradle Wrapper files (`gradlew`, `gradle-wrapper.jar`, `gradle-wrapper.properties`) and sets `chmod +x gradlew`.
5. Restores `debug.keystore` from `debug.keystore.base64` (falling back to generating a standard Android debug keystore with alias `androiddebugkey` if missing).
6. Builds the Debug APK (`:app:assembleDebug`), verifies manifest metadata (`aapt2 dump badging`), cryptographic signature (`apksigner verify`), file size, and SHA-256 checksum (pipefail-safe), and uploads **`vesper-debug-apk`** for 30 days.
7. If release signing secrets are configured, decodes the release keystore safely (never logged), verifies the `upload` alias exists, builds `:app:assembleRelease`, verifies its signature with `apksigner`, uploads **`vesper-release-apk`** for 30 days, and removes the temporary keystore file in an `always()` cleanup step.
8. Runs unit and Robolectric tests (`:app:testDebugUnitTest`). On test failure, uploads the HTML/XML test report (`vesper-unit-test-report`) for 7 days.
9. On any failure, uploads available Lint HTML reports (`vesper-lint-report`) for 7 days, and always publishes a build summary table (statuses, file sizes, and SHA-256 checksums) in the workflow run's **Summary** tab.

### How to Manually Trigger a Build

1. Open your repository on GitHub and click the **Actions** tab.
2. Select **Build Android APK** in the left sidebar.
3. Click **Run workflow**, choose your branch, optionally toggle **Attempt signed release APK**, and click **Run workflow**.

### Where to Find & Download APK Artifacts

1. Go to the **Actions** tab in your GitHub repository.
2. Click the completed **Build Android APK** workflow run.
3. Scroll down to **Artifacts** on the run's **Summary** page.
4. Click **`vesper-debug-apk`** (or **`vesper-release-apk`** if release signing is enabled) to download a `.zip` archive containing the `.apk` file.
5. Extract the `.zip` and install the `.apk` on your Android device (enable *Install unknown apps* if prompted).

## Configuring Signed Release APKs (Optional)

The debug APK always builds automatically even with no secrets configured. To also produce a **signed Release APK**, add these three **Repository Secrets** under **Settings → Secrets and variables → Actions → New repository secret**:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Base64-encoded contents of your `.jks` / `.keystore` file |
| `STORE_PASSWORD` | Password for the keystore |
| `KEY_PASSWORD` | Password for the `upload` key |

> **Important:** `app/build.gradle.kts` expects the signing key inside the keystore to have the alias **`upload`**.

To generate a new upload keystore and encode it for GitHub Secrets:

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000

# macOS / Linux: base64 single-line output
base64 -w 0 my-upload-key.jks   # Linux
base64 -i my-upload-key.jks | tr -d '\n'   # macOS
```

Never commit `my-upload-key.jks`, `debug.keystore`, or `.env` to Git (they are excluded by `.gitignore`).

## Troubleshooting

- **`SDK location not found` or missing `platforms;android-37.0`:** Locally, install Android SDK Platform 37.0 and Build Tools 37.0.0 in Android Studio's SDK Manager and ensure `ANDROID_HOME` / `ANDROID_SDK_ROOT` is set. In GitHub Actions, the workflow installs them automatically via `sdkmanager`.
- **`debug.keystore` missing:** Confirm `debug.keystore.base64` is committed to the repository root, or let the workflow generate a fresh debug keystore automatically.
- **`Unable to open release keystore or find key alias 'upload'`:** Double-check `STORE_PASSWORD`, confirm `KEYSTORE_BASE64` was encoded without truncation, and verify the key alias is literally `upload` using `keytool -list -keystore my-upload-key.jks`.
- **`/bin/sh^M: bad interpreter` when running `./gradlew`:** Line endings were converted to CRLF. `.gitattributes` forces LF endings for `gradlew`; re-checkout or run `dos2unix gradlew`.
- **Unit test failure in CI:** Download the `vesper-unit-test-report` artifact from the failed workflow run to inspect the full HTML test report.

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
- **Verification scope:** Compilation, debug APK assembly, and local JVM unit/Robolectric tests (`LibraryRulesTest` and `ExampleRobolectricTest`) are verified in this build environment. Live on-device playback, headset unplug, lock-screen controls, and real audio file decoding require an Android device or emulator with audio files.
