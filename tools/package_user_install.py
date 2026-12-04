#!/usr/bin/env python3
"""Package a locally installed, user-owned The Movies CD 1.1 copy for Android."""

from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import tarfile

EXPECTED_MOVIES_EXE_SHA256 = "62f868bd8dd6eecd1ca75ea8a6dde7e45e0e19d5024360ea56806a1c9e377c12"


def sha256_file(path: pathlib.Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Create a private Android import archive from your own installed CD 1.1 copy."
    )
    parser.add_argument("game_dir", type=pathlib.Path, help="Root of your installed The Movies game")
    parser.add_argument("output_dir", type=pathlib.Path, help="Directory for the private TAR archive")
    args = parser.parse_args()

    game_dir = args.game_dir.expanduser().resolve()
    output_dir = args.output_dir.expanduser().resolve()
    try:
        output_dir.relative_to(game_dir)
    except ValueError:
        pass
    else:
        raise SystemExit("Choose an output directory outside the game installation folder.")
    exe = game_dir / "Movies.exe"
    if not exe.is_file() or not (game_dir / "Data").is_dir():
        raise SystemExit("Select the game installation root containing Movies.exe and Data/.")
    actual_exe_hash = sha256_file(exe)
    if actual_exe_hash != EXPECTED_MOVIES_EXE_SHA256:
        raise SystemExit(
            "Movies.exe is not the supported Russian CD 1.1 executable. "
            f"Expected SHA-256 {EXPECTED_MOVIES_EXE_SHA256}, got {actual_exe_hash}."
        )

    output_dir.mkdir(parents=True, exist_ok=True)
    archive_path = output_dir / "game-data.tar"
    manifest_path = output_dir / "game-manifest.json"
    files: list[dict[str, object]] = []
    casefolded: dict[str, str] = {}
    total_bytes = 0

    for path in sorted(game_dir.rglob("*"), key=lambda p: p.relative_to(game_dir).as_posix().casefold()):
        if path.is_symlink():
            raise SystemExit(f"Symbolic links are not supported: {path}")
        if not path.is_file():
            continue
        relative = path.relative_to(game_dir).as_posix()
        if relative in {"tm_manifest.json", "game-manifest.json"}:
            continue
        parts = relative.split("/")
        if any(part in ("", ".", "..") for part in parts) or "\\" in relative:
            raise SystemExit(f"Unsafe game path: {relative!r}")
        if len(relative.encode("utf-8")) > 255:
            raise SystemExit(f"USTAR path exceeds 255 UTF-8 bytes: {relative}")
        for depth in range(1, len(parts) + 1):
            prefix = "/".join(parts[:depth])
            key = prefix.casefold()
            previous = casefolded.get(key)
            if previous is not None and previous != prefix:
                raise SystemExit(f"Windows case-insensitive path collision: {previous!r} and {prefix!r}")
            casefolded[key] = prefix
        size = path.stat().st_size
        digest = sha256_file(path)
        files.append({"path": relative, "size": size, "sha256": digest})
        total_bytes += size

    if not files:
        raise SystemExit("The selected game installation contains no files.")
    if not any(item["path"] == "Movies.exe" for item in files):
        raise SystemExit("Movies.exe is missing from the selected installation.")
    if not any(str(item["path"]).startswith("Data/") for item in files):
        raise SystemExit("The Data/ game resources are missing from the selected installation.")

    manifest = {
        "format": "the-movies-android-user-data-v1",
        "game": "The Movies",
        "edition": "Russian CD 1.1",
        "files": files,
        "total_bytes": total_bytes,
    }
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    if manifest_path.stat().st_size > 16 * 1024 * 1024:
        archive_path.unlink(missing_ok=True)
        manifest_path.unlink(missing_ok=True)
        raise SystemExit("The game manifest exceeds the Android installer limit of 16 MiB.")

    with tarfile.open(archive_path, "w", format=tarfile.USTAR_FORMAT) as archive:
        manifest_info = tarfile.TarInfo("game-manifest.json")
        manifest_info.size = manifest_path.stat().st_size
        manifest_info.mode = 0o644
        manifest_info.uid = manifest_info.gid = manifest_info.mtime = 0
        manifest_info.uname = manifest_info.gname = ""
        with manifest_path.open("rb") as stream:
            archive.addfile(manifest_info, stream)

        seen_directories: set[str] = set()
        for item in files:
            relative = str(item["path"])
            parent = pathlib.PurePosixPath(relative).parent
            parents = list(reversed(parent.parents)) + [parent] if str(parent) != "." else []
            for directory in parents:
                name = directory.as_posix()
                if name == "." or name in seen_directories:
                    continue
                seen_directories.add(name)
                info = tarfile.TarInfo(name.rstrip("/") + "/")
                info.type = tarfile.DIRTYPE
                info.mode = 0o755
                info.uid = info.gid = info.mtime = 0
                info.uname = info.gname = ""
                archive.addfile(info)

            path = game_dir / pathlib.PurePosixPath(relative)
            info = archive.gettarinfo(str(path), arcname=relative)
            info.uid = info.gid = info.mtime = 0
            info.uname = info.gname = ""
            with path.open("rb") as stream:
                archive.addfile(info, stream)

    with tarfile.open(archive_path, "r:") as archive:
        members = archive.getmembers()
        if not members or members[0].name != "game-manifest.json" or not members[0].isfile():
            archive_path.unlink(missing_ok=True)
            manifest_path.unlink(missing_ok=True)
            raise SystemExit("The first TAR entry must be game-manifest.json.")
        actual = {
            member.name: member.size
            for member in members
            if member.isfile() and member.name != "game-manifest.json"
        }
    expected = {str(item["path"]): int(item["size"]) for item in files}
    if actual != expected:
        archive_path.unlink(missing_ok=True)
        manifest_path.unlink(missing_ok=True)
        raise SystemExit("The archive inventory does not match the source installation.")

    print(f"Verified executable: {actual_exe_hash}")
    print(f"Game files: {len(files)}")
    print(f"Installed bytes: {total_bytes}")
    print(f"Private archive: {archive_path}")
    print("Keep this archive private; it contains files from your copy of the game.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
