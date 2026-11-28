# The Movies for Android

Unofficial ARM64 Android port of *The Movies* (2005).

**Status: Work in progress — not yet playable or device-validated.** The current target is the Russian CD release 1.1. The project is building a native Android host around a statically lifted version of the original game executable.

## Current progress

- The private CD 1.1 lift pipeline has successfully translated **85,911 functions** with zero lift errors and zero unlifted stubs. Generated game code is kept out of this public repository.
- The Android host includes Win32 compatibility layers, SDL2 input/window integration, a Vulkan/DXVK D3D9 backend, and a video-only WMV/ASF playback path.
- The ARM64 packaging pipeline is being brought up. An APK is not considered complete until its native libraries are audited and it has been installed and tested on a physical device.
- Game startup, rendering, menus, simulation, audio, and full gameplay have not yet been validated on Android. Some Windows APIs and media features remain incomplete.

These are implementation milestones, not a claim that the game currently runs.

## Build

See **[Build the APK](docs/ANDROID-BUILD.md)** for the pinned toolchain, source build steps, and game-data preparation.

You need your own legally obtained copy of the original game. Game files, disc images, generated game code, and prebuilt game assets are not included in this repository.

## Project

- Target ABI: Android ARM64 (`arm64-v8a`).
- Graphics: Vulkan 1.1 through DXVK Native / D3D9.
- Host: SDL2 and a purpose-built Win32 compatibility layer.
- Current game target: Russian CD release 1.1.
- A Steam-version port may be considered after the Android version is validated.

This is an unofficial community project and is not affiliated with the original rights holders.

## Licence

The project source is MIT-licensed. Third-party components retain their own licences; see [LICENSE](LICENSE) and [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
