# YuraMusic 🎵

A clean, lightweight, **fully native Android music app** — built with Kotlin, Jetpack Compose and Media3.

> **No login. No registration. No cloud accounts.** YuraMusic opens straight to Home and keeps *everything* on your device.

---

## ✨ Features

| Area | What you get |
| --- | --- |
| 🎧 **Streaming** | Online music streaming with global background playback |
| 🔍 **Search** | Search songs, albums and artists (debounced, 3-tab results) |
| 🏠 **Home** | Personal greeting, trending charts, recently played, liked songs |
| 📚 **Library** | Liked songs, recently played, saved albums, custom playlists |
| ▶️ **Global player** | Persistent mini player + full Now Playing screen |
| 📱 **Background playback** | Foreground `MediaSessionService` with media notification |
| 🔒 **Lock screen / Bluetooth** | Full Media3 transport controls (AVRCP + lock screen) |
| 🔀 **Queue & controls** | Shuffle, repeat (off/all/one), play-next, queue editing |
| 🎨 **Theme** | Light / Dark / Follow-system + Material You dynamic color |
| 👤 **Local profile** | Custom username, gallery profile picture, streaming quality, cache |
| 🏗️ **CI** | GitHub Actions builds a release APK on every push |

## 📸 Preview

The app boots directly into **Home** — there is no auth gate anywhere in the codebase.

## 🗄️ Storage (all on-device)

- **Room Database** — playlists, liked songs, recently played, saved albums (joined through a shared `tracks` cache table).
- **DataStore Preferences** — username, profile picture path, theme mode, streaming quality. Everything survives app restarts. Nothing ever leaves the device.

## 🏛️ Architecture

```
com.yuramusic.app
├── data/
│   ├── model/        # Domain models (Track, Album, Artist, Playlist…)
│   ├── local/        # Room: entities, DAOs, database
│   ├── prefs/        # DataStore: profile + app preferences
│   ├── remote/       # iTunes Search API client (keyless, no auth)
│   └── repo/         # MusicRepository — single data entry point
├── playback/         # MediaSessionService, MediaController wrapper, mappers
└── ui/
    ├── theme/        # Material 3 theme (light/dark/dynamic)
    ├── navigation/   # NavHost + bottom bar + mini player scaffold
    ├── components/   # Shared rows, cards, dialogs
    └── screens/      # home, search, library, profile, player, album, artist
```

- **DI** — manual wiring in the `YuraApp` application class (no Hilt, no Koin — fewer moving parts).
- **Playback** — one global `MediaController` owned by the app, one `ExoPlayer` inside `PlaybackService`. Queue, shuffle, repeat and now-playing state flow through a single `StateFlow<PlayerState>`.
- **Music source** — Apple's public [iTunes Search API](https://performance-partners.apple.com/search-api) (no API key, no user account) streams 30-second previews; Home charts come from the public RSS top-songs feed.

## 🛠️ Tech stack

- Kotlin 2.0.21 · AGP 8.7.2 · Gradle 8.9
- Jetpack Compose (BOM 2024.10.01) + Material 3
- Media3 1.4.1 (`media3-exoplayer`, `media3-session`)
- Room 2.6.1 (KSP) · DataStore Preferences 1.1.1
- Navigation Compose · Coil 2.7 · OkHttp 4.12
- minSdk 24 · target/compileSdk 35 · JVM 17

## 📦 Building

```bash
./gradlew assembleDebug        # local debug build
./gradlew assembleRelease      # release APK (falls back to debug signing)
```

Release signing picks up these environment variables when present (used by CI):

```
YURA_KEYSTORE_FILE
YURA_KEYSTORE_PASSWORD
YURA_KEY_ALIAS
YURA_KEY_PASSWORD
```

If they are absent the release build is signed with the **debug keystore**, so the APK is always installable.

### 🤖 GitHub Actions

Every push runs [`.github/workflows/build.yml`](.github/workflows/build.yml):
JDK 17 → `./gradlew assembleRelease` → **YuraMusic-release-apk** artifact.

## ⚠️ Notes

- Streaming uses Apple's 30-second **preview clips** — that is the keyless, account-free option the API offers. A full-track source would require an API key/account, which this app deliberately avoids.
- All artwork and catalog data are fetched at runtime; the first Home load needs a network connection.

## 📄 License

See [LICENSE](LICENSE) if present; otherwise all rights reserved by the repository owner.
