<div align="center">

# MELORA

**An independent music player built on an open-source foundation.**

Android and Desktop · Streaming, offline playback, synced lyrics and a highly customisable player

[![Latest release](https://img.shields.io/github/v/release/rakeshjagganadh/Melora?label=Latest%20release)](https://github.com/rakeshjagganadh/Melora/releases/latest)
[![License: GPLv3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

</div>

## About

MELORA is an independent music player with its own identity, design language and release
infrastructure. It is built on the open-source foundation of
[SimpMusic](https://github.com/maxrave-dev/SimpMusic) (see [Credits](#credits)) and focuses on
a personal, highly customisable listening experience — streaming and downloads from YouTube
Music and YouTube, synced lyrics, and a player you can restyle down to the waveform.

- **Android** (`org.melora.music`) — Kotlin/Compose, Media3 playback, background playback,
  Android Auto, and in-app updates through the Update Centre.
- **Desktop** — Compose Multiplatform with an mpv-based player (Windows, macOS, Linux),
  built from this repository; official desktop downloads are not published yet.
- **Full and FOSS builds** — the Full build can enable Sentry, Cast, Last.fm and Discord
  OAuth; the FOSS flavor contains no tracking and publishes no update offers.

## Screenshots

<sub>Screenshots from the current release, captured on device.</sub>

<p align="center">
  <img src="docs/screenshots/home.jpg" width="270" alt="MELORA home screen"/>
  <img src="docs/screenshots/player.jpg" width="270" alt="MELORA now playing screen"/>
  <img src="docs/screenshots/library.jpg" width="270" alt="MELORA library screen"/>
</p>

## Download

**Latest stable release: [MELORA 2.5.4](https://github.com/rakeshjagganadh/Melora/releases/tag/v2.5.4) (versionCode 66)**

- [Universal APK (all ABIs)](https://github.com/rakeshjagganadh/Melora/releases/download/v2.5.4/Melora-full-universal-release.apk)
- [ARM64-v8a APK (most phones)](https://github.com/rakeshjagganadh/Melora/releases/download/v2.5.4/Melora-full-arm64-v8a-release.apk)
- [All assets and release notes](https://github.com/rakeshjagganadh/Melora/releases/tag/v2.5.4)

| Platform | Status |
|---|---|
| Android (Full, `org.melora.music`) | **Published** — GitHub Releases, updated in-app via the Update Centre |
| Android (FOSS flavor) | Builds from source / CI artifacts; no separate published downloads yet |
| Desktop (Windows/macOS/Linux) | Implemented in this repository and built by CI; no official downloads published yet |
| Vivo variant (`com.spotify.music`) | Separate CI-built variant for vivo's Origin Island; not distributed through GitHub Releases |

### Installation

1. Download the APK for your device from the release page (ARM64 phones: the `arm64-v8a` APK;
   anything else: Universal).
2. Open the downloaded file. Android will ask you to allow installs from your browser or
   file manager the first time — allow it, then tap **Install**.
3. MELORA installs as `org.melora.music` and updates in place afterwards — your library,
   settings and downloads are preserved across updates.

Android 8.0+ (minSdk 26) is required. Debug builds install as `org.melora.music.dev`;
release builds as `org.melora.music`. The two are separate apps — see
[Moving an existing library](#moving-an-existing-library) if you are coming from a
development build.

### Verify a download

Release APKs are signed with the MELORA production key. Its SHA-256 certificate fingerprint
is published in [`distribution/signing.json`](distribution/signing.json):

```
9ebc39b0ef24d485128a4e585b002f706ea97fcab91d5b3c33675f70ffdbcd8b
```

With the Android SDK build-tools you can check any downloaded APK before installing:

```bash
apksigner verify --print-certs Melora-full-arm64-v8a-release.apk
# Signer #1 certificate SHA-256 digest: 9ebc39b0:ef24d485:128a4e58:5b002f70:6ea97fcab91d5b3c33675f70ffdbcd8b
```

## Update Centre

Full Android builds update in place, without a trip to the browser:

**Settings → Update Centre → Check for update**

MELORA fetches its signed update manifest from this repository, picks the artifact for your
device, downloads it, and verifies the SHA-256 checksum and the production signing
certificate before handing the file to the Android system installer. Nothing installs
without those checks passing, and the original app data is preserved.

The Update Centre is available in the standard Full Android distribution only. FOSS and
Vivo builds are deliberately excluded from the installer update flow.

## Features

- Stream music from YouTube Music and YouTube, with background playback, downloads for
  offline listening, SponsorBlock and ReturnYouTubeDislike support.
- Four Now Playing styles — Spotify, Material 3 Expressive, Apple Music and SoundCloud —
  each with its own layout, queue and lyrics views.
- Word-synced and character-level lyrics from several providers, timed community comments,
  and add-your-own lyrics for songs no provider has.
- Liquid Glass interface, artwork-derived colour system, profile popup and Recently
  Played shelf.
- Library with favourites, followed artists, local playlists, smart downloads and a
  cached-songs view; Analytics with listening history, Wrapped and a listening receipt.
- Queue editing, song recognition on Android, per-app audio output routing, a ten-band
  equalizer and delay/reverb effects, sleep timer fade-out.
- Phone ↔ desktop login sync (QR), listen-together sessions, playlist import/export and
  automatic backup/restore.

## Build from source

```bash
git clone --recurse-submodules https://github.com/rakeshjagganadh/Melora.git
cd Melora

# Android debug
./gradlew :androidApp:assembleDebug

# Android release (minified). Read local.properties for optional service keys.
./gradlew :androidApp:assembleRelease

# JVM checks
./gradlew :domain:jvmTest
```

JDK 21 and the Android SDK are required. `distribution/` contains the update feed and
signing manifest consumed by released builds. Release signing is supplied through
environment variables (`MELORA_KEYSTORE_PATH`, `MELORA_KEYSTORE_PASSWORD`,
`MELORA_KEY_ALIAS`, `MELORA_KEY_PASSWORD`); no keystore or credential is stored in this
repository.

The reusable layers live in [Melora-Core](https://github.com/rakeshjagganadh/Melora-Core),
included here as a submodule — see its README for the module map.

### Moving an existing library

MELORA installs as `org.melora.music`, separate from earlier development builds. Android
does not move app-private data between package IDs, so playback history, settings and
downloads start empty. To carry them over:

1. In the previous app: Settings → Backup, and save the generated `.backup` file somewhere accessible.
2. Install MELORA, then Settings → Restore and pick that file.

The restore reads DataStore, the Room database and (if backed up) downloads by entry name.
Verify playback history and Recently Played afterwards.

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
- Release builds verify package identity and signing certificate against a MELORA-controlled
  trust manifest, a cached copy, or a certificate pinned in the build; renamed or re-signed
  clones are blocked. Debug builds skip that check; release verification is never disabled.
- Signing material, tokens and passwords are supplied by environment variables/CI secrets and
  are never committed. Cookies and credentials are not written to application logs.
- The app requests only the permissions its features need (camera for QR login, microphone
  for song recognition, notifications and foreground-service permissions for playback).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Issues and pull requests are welcome — describe the
change, keep platform-specific code in its source set, and run the relevant Gradle checks
before opening a PR. When changing app identity, signing or the trust manifest, coordinate
with the release configuration in `distribution/`.

## License

MELORA is licensed under the [GNU General Public License v3.0](LICENSE). Third-party
components keep their own licences. Original copyright notices and legal attributions are
preserved.

## Credits

MELORA stands on the open-source foundation of [SimpMusic](https://github.com/maxrave-dev/SimpMusic)
by Nguyen Duc Tuan Minh (maxrave-dev) and its contributors — grateful thanks to them.
See [CREDITS.md](CREDITS.md) for the full attribution and licensing details.
