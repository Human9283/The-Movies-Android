# Privacy

The Android app does not request the `INTERNET` permission and does not include app-managed telemetry or an in-app diagnostic upload feature.

## Local runtime logs

The native runtime and graphics layer write diagnostic logs to the app's private storage on the device. These files may contain device/runtime details, local filesystem paths, game filenames and error traces.

The app does not send these logs to the project or upload them automatically. They remain in app-private storage and are normally removed when the app is uninstalled or its data is cleared. Anyone who manually extracts or shares a log should review it first and remove personal or otherwise sensitive information.

## Game data

The app imports game files selected by the user into its private storage. The project does not distribute the original game installation, disc images or user-created game-data archives.

## Repository

This repository is public. Do not commit personal information, credentials, original game files, save files, generated lifted code, proprietary assets or unredacted device logs.
