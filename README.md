# The Movies for Android

An unofficial ARM64 Android port of *The Movies* (2005), targeting the Russian CD 1.1 release.

**Development status:** Work in progress. The port is not yet playable; the main menu and gameplay have not been verified on Android.

## Progress

The Android build pipeline is working, and a basic graphics-backend test has passed on Adreno 750 hardware. The current focus is getting the game data installed reliably and bringing the game through startup to its main menu. A recent APK build passed CI checks, but its first-launch installation flow has not yet been tested on-device.

## Build

See [Build the APK](docs/ANDROID-BUILD.md) for build instructions.

You must own a legally obtained copy of the game and prepare its data locally using the [game-data guide](docs/GAME-DATA.md). Original game files and prepared game-data archives are not distributed in this repository.

## Roadmap

See the [development roadmap](ROADMAP.md).

A Steam-version port may be considered after the Android version is working and validated.

## Credits and licences

Third-party components and their licence terms are listed in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md). The project source is MIT-licensed; see [LICENSE](LICENSE).

This is an unofficial community project and is not affiliated with the original rights holders.
