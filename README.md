# The Movies for Android

Unofficial ARM64 Android port of *The Movies* (2005), targeting the Russian CD 1.1 release.

**Status: Work in progress.** The app and native runtime are under development. A successful main-menu launch and playable gameplay have not yet been verified on Android. No public APK is available.

## Progress

_Last updated: 3 December 2026._

- **Android ARM64 build:** the native application and its Android dependencies compile and link in CI.
- **Native compatibility checks:** CI has passed the 16 KB native-library alignment check; the ASF/WMV decoder passes a host-side test.
- **Packaging and installation:** game-data packaging and first-launch installation are still being validated.
- **On-device status:** a verified main-menu launch and playable gameplay have not yet been demonstrated.

**The port is not ready for everyday use, and no public APK is available.**

## Build

See [Build the APK](docs/ANDROID-BUILD.md) for the build instructions.

The game is not included. You must own a legally obtained copy and prepare the local game-data archive using the [game-data guide](docs/GAME-DATA.md). The project does not distribute original game files, disc images or generated game data.

## Development

See the [roadmap](ROADMAP.md) for the current project stages.

A Steam-version port may be considered after the Android version is working and validated.

## Credits and licences

This project uses third-party open-source components. Their notices and licence terms are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). The project source is MIT-licensed; see [LICENSE](LICENSE).

This is an unofficial community project and is not affiliated with the original rights holders.
