"""Explicit, local-only Spectre -> Unknown Nova migration (Python 3.11+, Windows: 3.12+).

Never run while Minecraft is open. Dry-run is the default. Only allowlisted JSON
settings are copied; accounts, proxies, browser data, caches and executables stay
untouched. No network requests, deletion, directory merging or overwriting.
"""
import argparse
from contextlib import contextmanager
import hashlib
import json
import os
from pathlib import Path
import shutil
import tempfile
import uuid

FILES = ("modules.json", "friends.json", "hud.json", "hud_theme.json", "clickgui.json")
MANIFEST = "migration.json"
MAX_FILE_BYTES = 8 * 1024 * 1024
MAX_TOTAL_BYTES = 64 * 1024 * 1024


def no_links(path):
    """Reject symlinks (including dangling ones) and Windows junctions in ancestors."""
    path = Path(os.path.abspath(path))
    for node in (path, *path.parents):
        if node.is_symlink() or (hasattr(node, "is_junction") and node.is_junction()):
            raise ValueError(f"Linked paths are not supported: {node}")
    return path


def roots(game_dir):
    if os.name == "nt" and not hasattr(Path, "is_junction"):
        raise ValueError("Windows migration requires Python 3.12+ for junction detection")
    game = no_links(game_dir)
    if not game.is_dir():
        raise ValueError("Minecraft instance directory does not exist")
    config = no_links(game / "config")
    return config, no_links(config / "spectre"), no_links(config / "unknown-nova")


def strict_json(raw):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("Duplicate JSON key")
            result[key] = value
        return result

    def invalid(_):
        raise ValueError("Non-finite JSON number")

    return json.loads(raw, object_pairs_hook=unique, parse_constant=invalid)


def sanitize_modules(data):
    if not isinstance(data, dict):
        raise ValueError("Module config must be an object")
    version = data.get("version", 1)
    if type(version) is not int or not 1 <= version <= 3:
        raise ValueError("Unsupported module config version")
    modules = data.get("modules")
    if not isinstance(modules, dict):
        raise ValueError("Missing module entries")
    # Profiles may enable network/game actions later when explicitly selected, but
    # migration must never silently resume modules or automatically load a profile.
    data.pop("activeProfile", None)
    for key, entry in modules.items():
        if not isinstance(entry, dict):
            raise ValueError("Invalid module entry")
        entry["enabled"] = False
        settings = entry.get("settings", {})
        if not isinstance(settings, dict):
            raise ValueError("Invalid module settings")
        # Both stable IDs and pre-v3 display labels are accepted by the client.
        if key in ("spotify-hud", "Spotify HUD", "media-hud", "Media HUD") or any(
            name in settings for name in ("lyrics-online", "Lyrics Online")
        ):
            settings["lyrics-online"] = False
            settings["Lyrics Online"] = False
            entry["settings"] = settings
    return data


def sanitize_profile(data):
    if not isinstance(data, dict):
        raise ValueError("Profile must be an object")
    if "spectreProfile" not in data:
        return sanitize_modules(data)  # Legacy module-only profile.
    if type(data["spectreProfile"]) is not int or data["spectreProfile"] != 1:
        raise ValueError("Unsupported profile version")
    parts = data.get("data")
    if not isinstance(parts, dict):
        raise ValueError("Missing profile parts")
    if "modules" in parts:
        parts["modules"] = sanitize_modules(parts["modules"])
    data["loadOnJoin"] = []
    return data


def collect(source):
    if not source.is_dir():
        raise ValueError("No legacy config/spectre directory found")
    candidates = [source / name for name in FILES]
    profiles = no_links(source / "profiles")
    if profiles.exists():
        if not profiles.is_dir():
            raise ValueError("Legacy profiles path is not a directory")
        candidates.extend(sorted(profiles.glob("*.json")))
    result = {}
    total_raw = total_output = 0
    for path in candidates:
        path = no_links(path)
        if not path.exists():
            continue
        if not path.is_file() or path.stat().st_size > MAX_FILE_BYTES:
            raise ValueError(f"Not a bounded JSON file: {path.name}")
        raw = path.read_bytes()
        if len(raw) > MAX_FILE_BYTES:
            raise ValueError("JSON file grew during migration")
        total_raw += len(raw)
        if total_raw > MAX_TOTAL_BYTES:
            raise ValueError("Migration input exceeds the total size limit")
        data = strict_json(raw)
        if not isinstance(data, (dict, list)):
            raise ValueError("Settings must be a JSON object or array")
        if path.parent == profiles:
            data = sanitize_profile(data)
        elif path.name == "modules.json":
            data = sanitize_modules(data)
        rel = path.relative_to(source).as_posix()
        output = (json.dumps(data, ensure_ascii=False, indent=2, allow_nan=False) + "\n").encode()
        total_output += len(output)
        if len(output) > MAX_FILE_BYTES or total_output > MAX_TOTAL_BYTES:
            raise ValueError("Formatted settings exceed the migration size limit")
        result[rel] = output
    if not result:
        raise ValueError("No supported settings to migrate")
    return result


def digest(data):
    return hashlib.sha256(data).hexdigest()


@contextmanager
def exclusive_lock(config):
    lock = config / ".unknown-nova-migration.lock"
    # Close the handle before unlinking: Windows cannot unlink an open file.
    # O_EXCL semantics from mode 'x' still protect against another invocation.
    with lock.open("x"):
        pass
    try:
        yield
    finally:
        lock.unlink()


def migrate(game_dir, apply=False):
    config, source, destination = roots(game_dir)
    if destination.exists():
        raise ValueError("Unknown Nova config already exists; refusing to merge or overwrite")
    files = collect(source)
    if not apply:
        return sorted(files)
    # Exclusive lock against another invocation of this tool, not against the game.
    with exclusive_lock(config):
        if destination.exists():
            raise ValueError("Destination appeared during migration")
        stage = Path(tempfile.mkdtemp(prefix=".unknown-nova-migration-", dir=config))
        try:
            for rel, data in files.items():
                target = stage / rel
                target.parent.mkdir(exist_ok=True)
                target.write_bytes(data)
            manifest = {"schema": 1, "source": "spectre", "files": {rel: digest(data) for rel, data in files.items()}}
            (stage / MANIFEST).write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
            # Same-filesystem publication. No game or other config editor may
            # run concurrently (documented precondition).
            if destination.exists():
                raise ValueError("Destination appeared during migration")
            stage.rename(destination)
        finally:
            if stage.exists():
                shutil.rmtree(stage)
    return sorted(files)


def rollback(game_dir, apply=False):
    config, _, destination = roots(game_dir)
    manifest_path = no_links(destination / MANIFEST)
    if not manifest_path.is_file() or manifest_path.stat().st_size > MAX_FILE_BYTES:
        raise ValueError("Missing or oversized migration manifest")
    manifest = strict_json(manifest_path.read_bytes())
    if not isinstance(manifest, dict) or type(manifest.get("schema")) is not int or manifest.get("schema") != 1 or manifest.get("source") != "spectre":
        raise ValueError("Not a supported migration manifest")
    expected = manifest.get("files")
    if not isinstance(expected, dict) or not expected:
        raise ValueError("Missing migration manifest entries")
    actual = {}
    for path in destination.rglob("*"):
        no_links(path)
        if path.is_file() and path != manifest_path:
            if path.stat().st_size > MAX_FILE_BYTES:
                raise ValueError("Config changed since migration; oversized file")
            actual[path.relative_to(destination).as_posix()] = digest(path.read_bytes())
    if actual != expected:
        raise ValueError("Config changed since migration; preserve it and roll back manually")
    if not apply:
        return sorted(actual)
    with exclusive_lock(config):
        backup = config / ("unknown-nova.rollback-" + uuid.uuid4().hex)
        destination.rename(backup)
    return backup.name


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--game-dir", type=Path, required=True, help="Existing Minecraft instance directory")
    parser.add_argument("--apply", action="store_true", help="Write changes; otherwise only validate and list")
    parser.add_argument("--rollback", action="store_true", help="Move an unchanged imported config aside without deleting it")
    args = parser.parse_args()
    try:
        result = (rollback if args.rollback else migrate)(args.game_dir, args.apply)
    except (OSError, ValueError, RecursionError) as error:
        parser.exit(1, f"Migration refused: {error}\n")
    print("Applied locally." if args.apply else "Dry-run only; no files changed.")
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
