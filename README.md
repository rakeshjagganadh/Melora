<div align="center">

# MELORA

**An independent music player built on an open-source foundation.**

Android and Desktop · Streaming, offline playback, synced lyrics and a highly customisable player

</div>

## About

MELORA is an independent continuation of [SimpMusic](https://github.com/maxrave-dev/SimpMusic).
It keeps the project's engineering base while presenting its own identity, design language and
release infrastructure. See [CREDITS.md](CREDITS.md) for attribution and licensing.

- **Android** (`org.melora.music`) — Kotlin/Compose, Media3 playback, background playback, Android Auto.
- **Desktop** — Compose Multiplatform with an mpv-based player (Windows, macOS, Linux).
- **Full and FOSS builds** — optional Sentry, Cast, Last.fm and Discord OAuth versus a no-tracking build.

## Features

- Stream music from YouTube Music and YouTube, with background playback and offline downloads.
- Four Now Playing styles: Spotify, Material 3 Expressive, Apple Music and SoundCloud.
- Word-synced and character-level lyrics from several providers, plus user-added lyrics.
- Liquid Glass interface, artwork-derived colour system, profile popup and Recently Played shelf.
- Library, local playlists, Analytics with playback history, Wrapped and listening receipt.
- Queue editing, smart downloads, per-app audio output routing, equalizer and audio effects.
- Song recognition on Android, login sync from phone to Desktop, and playlist import/export.
- Timed SoundCloud-style comments, waveform view and automatic backup/restore.

## Screenshots

Genuine screenshots will be added under `docs/screenshots/`. Placeholders:

| Screen | Placeholder |
|---|---|
| Home | `docs/screenshots/home.png` |
| Full player (Spotify style) | `docs/screenshots/player-spotify.png` |
| Full player (Apple Music style) | `docs/screenshots/player-apple.png` |
| Library | `docs/screenshots/library.png` |
| Analytics | `docs/screenshots/analytics.png` |

## Download and install

No public binary is published yet, and no release or tag has been created. Android builds are
produced by the repository's GitHub Actions workflows; once published, releases will be linked from
[Releases](https://github.com/rakeshjagganadh/Melora/releases).

- Android 8.0+ (`minSdk 26`). Debug builds install as `org.melora.music.dev`; release builds as
  `org.melora.music`. The two are separate apps.
- Moving from SimpMusic or the old development package: use Settings → Backup in the old app, then
  Settings → Restore in MELORA. Android does not move app-private data between package IDs; see
  [Moving from SimpMusic](#moving-from-simpmusic).

Verify a release APK's signing certificate against the published fingerprint in
[`distribution/signing.json`](distribution/signing.json).

## Build from source

```bash
# Android debug
./gradlew :androidApp:assembleDebug

# Android release (minified). Read local.properties for optional service keys.
./gradlew :androidApp:assembleRelease

# JVM checks
./gradlew :domain:jvmTest
```

JDK 21 and the Android SDK are required. `distribution/` contains the update feed and signing
manifest consumed by the release app. Release signing is supplied through environment variables
(`MELORA_KEYSTORE_PATH`, `MELORA_KEYSTORE_PASSWORD`, `MELORA_KEY_ALIAS`, `MELORA_KEY_PASSWORD`);
no keystore or credential is stored in this repository.

### Moving from SimpMusic

MELORA installs as `org.melora.music`, separate from SimpMusic and from the old
`com.maxrave.simpmusic.dev` development build. Android does not move app-private data between
package IDs, so playback history, settings and downloads start empty. To carry them over:

1. In the old app: Settings → Backup (writes `Download/SimpMusic/simpmusic_backup_*.zip`).
2. Install MELORA, then Settings → Restore and pick that ZIP.

The restore reads DataStore, the Room database and (if backed up) downloads by entry name, so it
works across the package change. Verify playback history and Recently Played afterwards.

## Architecture

Clean architecture with MVVM:

- `composeApp` — shared Compose UI and ViewModels (Android + JVM).
- `androidApp` / `desktopApp` / `vivoAndroidApp` — platform entry points and distribution.
- `core/domain` — models, repository interfaces and pure logic.
- `core/data` — repository implementations, Room, DataStore, media handlers.
- `core/service/*` — scraper, Spotify, lyrics, listen-together, login sync and other services.
- `core/media/*` — Media3 on Android, mpv on Desktop.

Kotlin, Compose Multiplatform, Coroutines/Flow, Koin, Room, DataStore, Ktor, Coil and Media3/mpv.

## Privacy and security

- FOSS builds contain no tracking or Sentry; the Full build enables Sentry only when configured.
- The app verifies its own signing certificate against a MELORA-controlled manifest, a cached copy,
  or a pinned certificate compiled into the build. Unknown or re-signed release builds are blocked.
- Debug builds bypass that check; release verification is never disabled.
- Signing material, tokens and passwords are supplied by environment variables/CI secrets and are
  never committed. Cookies and credentials are not written to application logs.
- The app requests only the permissions its features need (camera for QR login, microphone for song
  recognition, notifications and foreground-service permissions for playback).

## Contributing

Issues and pull requests are welcome. Please describe the change, keep platform-specific code in
its source set, and run the relevant Gradle checks before opening a PR. When changing the app
identity, signing or trust manifest, coordinate with the release configuration in `distribution/`.
Do not include secrets, keystores or local machine files in commits.

## License

MELORA is licensed under the [GNU General Public License v3.0](LICENSE). Third-party components keep
their own licences. Upstream SimpMusic copyrights and notices are preserved.

## Credits

Originally derived from [SimpMusic](https://github.com/maxrave-dev/SimpMusic). See
[CREDITS.md](CREDITS.md) for the full attribution statement.
