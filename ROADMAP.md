# Development roadmap

**Last updated:** 2026-11-29  
**Current stage:** 2 of 6 — Android runtime and user-owned game-data import
**Verified stage progress:** 1 of 6 complete — 17%. Only fully completed stages count toward this figure.  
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

## Stage 2 — Android runtime and user-owned game-data import

**Status: IN PROGRESS**

Integrate the lifted game with the Android host and support importing a verified archive prepared locally from the player's own copy of the game. The project must not distribute original game files, disc images or game-data archives.

**Implemented**
- Android ARM64 application and native build pipeline.
- SDL2 window/input integration and a Win32 compatibility layer.
- Vulkan / DXVK Native D3D9 rendering path and the initial WMV/ASF video path.
- Added a local preparation tool that validates an extracted installation and creates a self-describing TAR archive with a file manifest and SHA-256 hashes.
- Updated the Android installer to read the manifest from the selected archive, validate safe paths and every file hash, report progress, and preserve an existing installation until the new data is verified.
- The APK contains the port only. The user-created game-data archive remains local and is not published by this project.
- A signed ARM64 debug-preview APK has been built. CI verified its signature, all nine packaged ARM64 shared libraries, 16 KB ELF load alignment, and absence of embedded game-data assets.

**Work remaining**
- Exercise the game-data preparation script against a real supported Russian CD 1.1 installation and verify the resulting archive end to end.
- Install the private preview APK on the target Android device, prepare an archive from the user's own copy, import it, and confirm the on-device SHA-256 checks.
- Confirm the app reaches the first game runtime screen on the physical device.

**Exit criteria**
- The game-data archive manifest matches the verified source installation.
- Every archive file passes integrity checks.
- The APK contains the expected ARM64 native libraries and no original game resources.
- The application installs, imports a locally prepared archive from the user's own game copy and reaches the game's first runtime screen.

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

The README progress bar and percentage count only fully completed stages; the current in-progress stage is shown separately. The stage indicator is updated when verified acceptance criteria change.
