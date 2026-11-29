# The Movies for Android

[![GitHub stars](https://img.shields.io/github/stars/Human9283/The-Movies-Android?style=for-the-badge&logo=github)](https://github.com/Human9283/The-Movies-Android/stargazers)
[![License](https://img.shields.io/github/license/Human9283/The-Movies-Android?style=for-the-badge)](LICENSE)
[![Last commit](https://img.shields.io/github/last-commit/Human9283/The-Movies-Android/main?style=for-the-badge)](https://github.com/Human9283/The-Movies-Android/commits/main)
[![Issues](https://img.shields.io/github/issues/Human9283/The-Movies-Android?style=for-the-badge)](https://github.com/Human9283/The-Movies-Android/issues)

[![Build guide](https://img.shields.io/badge/Build-Guide-blue?style=for-the-badge&logo=readthedocs&logoColor=white)](docs/ANDROID-BUILD.md)
[![Roadmap](https://img.shields.io/badge/Roadmap-Stage_2_of_6-blue?style=for-the-badge&logo=github)](ROADMAP.md)
[![Verified progress](https://img.shields.io/badge/Verified_progress-17%25-blue?style=for-the-badge)](ROADMAP.md)
[![Source code](https://img.shields.io/badge/Source-Code-181717?style=for-the-badge&logo=github)](src)
[![Report a bug](https://img.shields.io/badge/Report-a_bug-orange?style=for-the-badge&logo=github)](https://github.com/Human9283/The-Movies-Android/issues/new)

Unofficial ARM64 Android port of *The Movies* (2005).

**Status: Work in progress — not yet playable or device-validated.** The current target is the Russian CD release 1.1. The project is building a native Android host around a statically lifted version of the original game executable.

**Verified project progress:** `█░░░░░` **17% (1 of 6 stages complete)** · Stage 2 is in progress. The percentage counts completed stages only; unfinished stages do not receive partial credit.

## Development roadmap

The project is tracked through six implementation stages. **Stage 1 is complete; Stage 2 is in progress.** The remaining stages are planned and are not presented as completed work.

| Stage | Goal | Status |
|---|---|---|
| 1 | Static recompilation of the game executable | Complete |
| 2 | Android runtime and user-owned game-data import | In progress |
| 3 | First successful boot and main menu | Planned |
| 4 | Playable core game loop | Planned |
| 5 | Required features, compatibility and stability | Planned |
| 6 | Physical-device validation and release | Planned |

See **[ROADMAP.md](ROADMAP.md)** for the scope and acceptance criteria of each stage. A stage is marked complete only after its stated checks have been verified.

## Technical progress

- The private CD 1.1 lift pipeline translated **85,911 functions**, with zero lift errors and zero unlifted stubs. Generated game code is kept out of this public repository.
- The Android host includes Win32 compatibility layers, SDL2 input/window integration, a Vulkan/DXVK D3D9 backend, and a video-only WMV/ASF playback path.
- The ARM64 native build has succeeded. The app imports a self-prepared TAR archive made from the user's own legally obtained copy of the game. The archive carries its own file manifest; the installer validates every installed file by SHA-256. This project does not distribute original game files or disc images.
- Game startup, rendering, menus, simulation, audio and full gameplay have not yet been validated on Android.

## Build

See **[Build the APK](docs/ANDROID-BUILD.md)** for the pinned toolchain, source build steps, and game-data preparation.

You need your own legally obtained copy of the original game. Game files, disc images, generated game code, and prebuilt game assets are not included or distributed by this project. Prepare a local import archive using [the game-data guide](docs/GAME-DATA.md); keep that archive private.

## Project

- Target ABI: Android ARM64 (`arm64-v8a`).
- Graphics: Vulkan 1.1 through DXVK Native / D3D9.
- Host: SDL2 and a purpose-built Win32 compatibility layer.
- Current game target: Russian CD release 1.1.
- A Steam-version port may be considered after the Android version is validated.

This is an unofficial community project and is not affiliated with the original rights holders.

## Licence

The project source is MIT-licensed. Third-party components retain their own licences; see [LICENSE](LICENSE) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
