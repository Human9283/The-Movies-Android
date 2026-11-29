# Prepare your own game data

The Android port does not include or download the original game files. You
must own a legally obtained copy of the **Russian CD 1.1** edition of
*The Movies* and install it on a PC first.

## Windows

1. Install the game normally from your own discs.
2. Find the installation directory. It must contain both `Movies.exe` and
   the `Data` folder.
3. Download or clone this repository.
4. Install Python 3 if it is not already available.
5. Open PowerShell in the repository directory and run:

~~~powershell
py tools\package_user_install.py "C:\Program Files (x86)\The Movies" "$env:USERPROFILE\Desktop\TheMovies-Android"
~~~

Replace the first path with the actual game installation directory on your PC.
The script checks that `Movies.exe` is the supported CD 1.1 executable,
calculates SHA-256 for every file, and creates:

- `game-data.tar` — the archive to transfer to your Android phone.
- `game-manifest.json` — a readable inventory and checksum list.

The TAR archive contains its manifest as the first entry. The Android app
reads it directly, validates the archive paths and checks every file hash
before installing the game.

## Install on Android

1. Transfer `game-data.tar` to your phone using USB or another private method.
2. Install the Android APK.
3. Open the app and select `game-data.tar` when prompted.
4. Wait for the import and SHA-256 verification to finish.

You do not need to select ISO images or browse through hundreds of individual
game files on the phone.

## Keep your copy private

The archive contains original game resources from your installation. Do not
upload it to GitHub, attach it to bug reports, or share it with other users.
Each player must prepare their own archive from their own copy of the game.
The project distributes the Android port only, not the original game data.
