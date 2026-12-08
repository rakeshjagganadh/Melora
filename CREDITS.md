# Credits and upstream attribution

MELORA is an independent music player built upon the open-source foundation of
[SimpMusic](https://github.com/maxrave-dev/SimpMusic). We are grateful to the original SimpMusic
project, its maintainer Nguyen Duc Tuan Minh (maxrave-dev), and its contributors. The underlying
architecture, scraper, media layer and much of the feature set originate there.

MELORA maintains its own application identity (`org.melora.music`), branding (including the Sonic M
mark), interface and Liquid Glass design refinements, additional functionality, and independent
build, signing and release infrastructure. These changes are MELORA-specific; they are not the work
of the upstream project, and no endorsement by SimpMusic is implied.

## Licensing

Both projects are distributed under the GNU General Public License v3.0. The full licence text is
in [`LICENSE`](LICENSE) at the repository root; the core submodule carries its own copy. Original
copyright notices in source files are preserved unchanged. MELORA does not claim ownership of the
upstream code or of third-party works.

## Third-party components

The application relies on many open-source projects — including Jetpack Compose / Compose
Multiplatform, Media3, Room, Ktor, Coil, Kotlin, and the extractors and services listed in the
in-app *Third-party libraries* screen. Each retains its own licence and attribution. Build-time
dependency licences are also visible through the AboutLibraries configuration in the app.

## Distinguishing contributions

- **Inherited from SimpMusic:** the overall module structure, domain/data layers, YouTube Music
  scraper, playback engines (Media3 on Android, mpv on Desktop), and the original feature set.
- **MELORA-specific:** product identity and branding, launcher and in-app artwork, Liquid Glass and
  colour-system refinements, interface polish, the five selectively integrated upstream improvements,
  the independent signing/trust system, and MELORA's release infrastructure.

This distinction is descriptive, not a reassignment of copyright. All applicable upstream notices
remain in force.
