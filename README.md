# The Movies for Android

Unofficial ARM64 Android port of *The Movies* (2005), targeting the Russian CD 1.1 release.

**Status: Work in progress.** The Android app and native runtime are under development. The project has not yet reached a verified main-menu launch or playable gameplay on Android. No public APK is available.

## Progress

_Last updated: 4 December 2026._

- **Android ARM64 build:** the native application and Android dependencies compile and link in CI.
- **Graphics/runtime smoke tests:** a basic SDL/Vulkan and DXVK D3D9 device/present probe has passed on an Adreno 750 device. This does not establish compatibility with the full game.
- **Native compatibility checks:** CI passes the 16 KB native-library alignment check; the ASF/WMV decoder passes a host-side test.
- **Bundled game-data APK:** CI has produced an ARM64 APK containing the prepared game-data archive and verified the embedded archive's SHA-256 and GZIP integrity. Automatic first-launch extraction still needs on-device confirmation.
- **On-device game status:** an earlier run reached the game's startup/splash stage but did not reach the main menu. Stable rendering, performance and gameplay remain unverified.

**The port is not ready for everyday use.** CI success and low-level graphics probes are not evidence that the game is playable.

## Build

See [Build the APK](docs/ANDROID-BUILD.md) for the build instructions.

The public source repository does not contain the original game files. You must own a legally obtained copy and prepare game data using the [game-data guide](docs/GAME-DATA.md). Do not upload or redistribute the resulting archive.

## Development

See the [roadmap](ROADMAP.md) for the current project stages.

A Steam-version port may be considered after the Android version is working and validated.

## Credits and licences

This project uses third-party open-source components. Their notices and licence terms are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). The project source is MIT-licensed; see [LICENSE](LICENSE).

This is an unofficial community project and is not affiliated with the original rights holders.
