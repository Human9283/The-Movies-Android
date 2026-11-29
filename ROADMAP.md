# Development roadmap

**Last updated:** 2026-11-29  
**Current stage:** 2 of 6 — Android runtime and self-contained game installation  
**Overall status:** Work in progress. The game is not yet playable or validated on a physical Android device.

This roadmap describes observable project outcomes, not estimates of effort or calendar promises. A stage is marked **Complete** only when its acceptance criteria have been verified. Planned work is not counted as progress.

## Stage 1 — Static recompilation

**Status: COMPLETE**

Translate the target game's executable into native code while preserving the original program's control flow and behavior.

**Verified result**
- Russian CD 1.1 executable processed by the private lift pipeline.
- 85,911 functions translated.
- Zero lift errors.
- Zero unlifted stubs.

Generated game code and proprietary game data remain outside this public repository.

## Stage 2 — Android runtime and self-contained game installation

**Status: IN PROGRESS**

Integrate the lifted game with the Android host and produce an installable APK plus a verified CD 1.1 game-data archive. The app must import the archive safely without asking the player to browse for a Windows game folder.

**Implemented**
- Android ARM64 application and native build pipeline.
- SDL2 window/input integration.
- Win32 compatibility layer.
- Vulkan / DXVK Native D3D9 rendering path.
- Initial WMV/ASF video playback path.
- Bundled-data installer design with manifest and per-file SHA-256 validation.

**Work remaining**
- Independently verify the extracted installation files and resolve discrepancies between extracted file sizes and installer metadata.
- Produce the game-data archive only after source-file integrity has been established.
- Build and inspect the ARM64 APK and its companion game-data archive as separate release assets.
- Verify that the app imports the archive and validates every installed file without a manual game-folder selection step.

**Exit criteria**
- The game-data archive manifest matches the verified source installation.
- Every archive file passes integrity checks.
- The APK contains the expected ARM64 native libraries and matching game-data manifest.
- The application installs, imports the companion archive and reaches the game's first runtime screen without requesting an ISO or Windows game folder.

## Stage 3 — First successful boot and main menu

**Status: PLANNED**

Get from Android process launch to a usable main menu.

**Scope**
- Initialize the game runtime without fatal startup errors.
- Handle startup sequence, intro media and transitions.
- Render the expected game screen correctly through the Android graphics path.
- Deliver touch and controller input to the game.
- Make main-menu navigation usable.

**Exit criteria**
- A clean install can launch into the main menu repeatedly.
- Rendering is stable and input works across the menu.
- No blocking crash, frozen splash screen or missing mandatory game asset remains.

## Stage 4 — Playable core game loop

**Status: PLANNED**

Make the central management and film-production gameplay usable.

**Scope**
- Start a new game and load the playable environment.
- Operate the studio and its essential buildings, staff and production systems.
- Create and complete a film through the core production workflow.
- Advance simulation time and interact with the essential management interfaces.
- Save and reload a game.

**Exit criteria**
- A player can start a new game, complete the central gameplay loop, save, exit and reload without a blocking failure.

## Stage 5 — Required features, compatibility and stability

**Status: PLANNED**

Close the gaps that prevent sustained, practical play.

**Scope**
- Audio playback and synchronization.
- In-game video and tutorial playback.
- Essential UI, text, localization and settings behavior.
- Input handling, focus changes, pause/resume and lifecycle interruptions.
- Graphics correctness, resource management and performance.
- Compatibility fixes discovered during real gameplay.

**Exit criteria**
- Required game systems work together during an extended play session.
- No known blocking issue prevents normal progression through the core game.
- Performance and memory behavior are measured on target hardware.

## Stage 6 — Physical-device validation and release

**Status: PLANNED**

Validate the complete application on real Android hardware and prepare a reproducible public release.

**Scope**
- Install, launch, upgrade and uninstall tests on supported Android versions.
- Physical-device validation on the target ARM64 hardware, including the Samsung Galaxy S24 Ultra.
- Check graphics, controls, audio, save data, thermal behavior and sustained performance.
- Verify APK signing, package contents, checksums and release documentation.
- Publish a versioned release with clear installation instructions and known limitations.

**Exit criteria**
- The release APK passes installation and gameplay checks on the declared supported devices.
- A clean installation and an update installation both work.
- Release artifacts and checksums are published with reproducible build instructions.

## Status definitions

- **Complete** — all exit criteria for the stage have been verified.
- **In progress** — implementation or verification work is actively underway.
- **Planned** — work has not yet reached the in-progress stage.

The stage badge in the README is a manually maintained pointer to the current stage, not a percentage-complete estimate. It is updated when the project's verified stage changes.
