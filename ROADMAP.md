# Development roadmap

**Current status:** Stage 2 of 6 — Android runtime and game-data installation validation.  
**Overall:** Work in progress; the game is not yet confirmed playable on Android.

| Stage | Goal | Status |
|---|---|---|
| 1 | Translate the original executable to native code | Complete |
| 2 | Android runtime and reliable game-data installation | In progress |
| 3 | Reach and use the main menu | Not started |
| 4 | Play the core studio-management and film-production loop | Not started |
| 5 | Complete required features and improve compatibility and stability | Not started |
| 6 | Validate on supported devices and prepare a release | Not started |

A stage is marked complete only after its result has been verified. CI compilation, archive checks and isolated graphics probes do not count as proof of full-game functionality.

## Current validation

- The Android ARM64 application and native dependencies compile and link in CI.
- A basic SDL/Vulkan and DXVK D3D9 device/present probe has passed on an Adreno 750 device.
- The bundled-data APK pipeline has produced an APK; CI verified the embedded archive's SHA-256 and GZIP integrity.
- Automatic first-launch extraction of the bundled archive has not yet been confirmed on a physical device.
- A previous device run reached the startup/splash stage but did not reach the main menu. Rendering stability, performance and gameplay remain unverified.

## Completion criteria

- **Stage 1:** The supported game executable has been translated; generated game code remains private.
- **Stage 2:** The Android app builds and installs; it reliably installs and verifies the bundled game data on first launch. The user-owned archive import path must also work when used.
- **Stage 3:** The game starts reliably, renders the main menu and accepts input.
- **Stage 4:** A player can start a game, operate the studio, produce a film, save and reload.
- **Stage 5:** Required audio, video, interface, lifecycle and performance behavior works during normal play.
- **Stage 6:** Installation, updates and sustained gameplay are validated on the declared Android devices; release files and instructions are published.

The Steam version is a possible future target, not part of the current Android milestones.
