import importlib.util
import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

TOOL = Path(__file__).resolve().parents[1] / "migrate-config.py"
spec = importlib.util.spec_from_file_location("migration", TOOL)
migration = importlib.util.module_from_spec(spec)
spec.loader.exec_module(migration)


def sample():
    return {"version": 3, "activeProfile": "Remote", "modules": {
        "air-jump": {"enabled": True, "keybind": 32, "settings": {"maintain-level": True}},
        "media-hud": {"enabled": True, "settings": {"lyrics-online": True}},
        "unknown-addon": {"enabled": True, "settings": {"custom": 7}},
    }}


class MigrationChecks(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.game = Path(self.temp.name)
        self.old = self.game / "config/spectre"
        self.old.mkdir(parents=True)
        self.new = self.game / "config/unknown-nova"
        self.write("modules.json", sample())

    def write(self, name, data):
        target = self.old / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(data), encoding="utf-8")
        return target

    def snapshot(self, folder):
        return {p.relative_to(folder).as_posix(): p.read_bytes() for p in folder.rglob("*") if p.is_file()}

    def test_dry_run_is_read_only(self):
        before = self.snapshot(self.game)
        self.assertEqual(migration.migrate(self.game), ["modules.json"])
        self.assertEqual(before, self.snapshot(self.game))
        self.assertFalse(self.new.exists())

    def test_apply_preserves_legacy_and_isolates_credentials(self):
        for name in ("accounts.json", "proxies.json", "media/profile/session.json", "theme.json", "builder/jobs/job.json"):
            self.write(name, {"synthetic-sensitive-fixture": "not-a-real-token"})
        before = self.snapshot(self.old)
        migration.migrate(self.game, apply=True)
        self.assertEqual(before, self.snapshot(self.old))
        self.assertEqual(set(self.snapshot(self.new)), {"modules.json", "migration.json"})

    def test_import_disables_every_module_and_online_lyrics(self):
        migration.migrate(self.game, apply=True)
        data = json.loads((self.new / "modules.json").read_text(encoding="utf-8"))
        self.assertNotIn("activeProfile", data)
        self.assertTrue(all(not x["enabled"] for x in data["modules"].values()))
        self.assertFalse(data["modules"]["media-hud"]["settings"]["lyrics-online"])
        self.assertTrue(data["modules"]["air-jump"]["settings"]["maintain-level"])
        self.assertEqual(data["modules"]["unknown-addon"]["settings"]["custom"], 7)

    def test_legacy_labels_disable_online_lyrics(self):
        self.write("modules.json", {"modules": {"Spotify HUD": {"settings": {"Lyrics Online": True}}}})
        migration.migrate(self.game, apply=True)
        settings = json.loads((self.new / "modules.json").read_text(encoding="utf-8"))["modules"]["Spotify HUD"]["settings"]
        self.assertFalse(settings["Lyrics Online"])
        self.assertFalse(settings["lyrics-online"])

    def test_existing_destination_is_never_merged(self):
        self.new.mkdir()
        sentinel = self.new / "keep.txt"
        sentinel.write_text("keep")
        for apply in (False, True):
            with self.assertRaises(ValueError):
                migration.migrate(self.game, apply=apply)
        self.assertEqual(sentinel.read_text(encoding="utf-8"), "keep")

    def test_empty_existing_destination_is_also_refused(self):
        self.new.mkdir()
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)
        self.assertTrue(self.new.is_dir())

    def test_profiles_use_real_nested_format_and_disable_autoload(self):
        self.write("profiles/test.json", {"spectreProfile": 1, "loadOnJoin": ["example.invalid"], "data": {"modules": sample(), "friends": ["SyntheticPlayer"]}})
        migration.migrate(self.game, apply=True)
        profile = json.loads((self.new / "profiles/test.json").read_text(encoding="utf-8"))
        self.assertEqual(profile["loadOnJoin"], [])
        self.assertFalse(profile["data"]["modules"]["modules"]["air-jump"]["enabled"])
        self.assertEqual(profile["data"]["friends"], ["SyntheticPlayer"])

    def test_hud_only_profile_is_supported(self):
        self.write("profiles/hud.json", {"spectreProfile": 1, "data": {"hud": {"layout": {}}}})
        migration.migrate(self.game, apply=True)
        self.assertTrue((self.new / "profiles/hud.json").is_file())

    def test_old_module_only_profile_is_supported(self):
        self.write("profiles/old.json", sample())
        migration.migrate(self.game, apply=True)
        profile = json.loads((self.new / "profiles/old.json").read_text(encoding="utf-8"))
        self.assertFalse(profile["modules"]["air-jump"]["enabled"])

    def test_invalid_inputs_fail_before_writing(self):
        invalid = ["{broken", '{"version":3,"version":2,"modules":{}}', '{"version":NaN}',
                   '{"version":true,"modules":{}}', '{"version":4,"modules":{}}',
                   '{"version":0,"modules":{}}', '{"modules":[]}', '{"modules":{"air-jump":null}}',
                   '{"modules":{"air-jump":{"settings":[]}}}', '42',
                   '{"modules":{"x":{"settings":{"n":1e9999}}}}']
        for raw in invalid:
            with self.subTest(raw=raw):
                (self.old / "modules.json").write_text(raw)
                with self.assertRaises(ValueError):
                    migration.migrate(self.game, apply=True)
                self.assertFalse(self.new.exists())

    def test_future_profile_format_refused(self):
        self.write("profiles/future.json", {"spectreProfile": 2, "data": {}})
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)
        self.assertFalse(self.new.exists())

    def test_oversize_file_refused(self):
        with patch.object(migration, "MAX_FILE_BYTES", 4):
            with self.assertRaises(ValueError):
                migration.migrate(self.game, apply=True)
        self.assertFalse(self.new.exists())

    def test_source_link_refused(self):
        real = self.old.with_name("legacy-real")
        self.old.rename(real)
        self.old.symlink_to(real, target_is_directory=True)
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)
        self.assertFalse(self.new.exists())

    def test_linked_file_refused(self):
        target = self.write("outside.json", sample())
        (self.old / "modules.json").unlink()
        (self.old / "modules.json").symlink_to(target)
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)
        self.assertFalse(self.new.exists())

    def test_dangling_destination_link_refused(self):
        self.new.symlink_to(self.game / "not-present", target_is_directory=True)
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)

    def test_linked_profiles_directory_refused(self):
        outside = self.game / "outside"
        outside.mkdir()
        (self.old / "profiles").symlink_to(outside, target_is_directory=True)
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)

    def test_no_supported_files_refused(self):
        (self.old / "modules.json").unlink()
        self.write("accounts.json", {})
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)

    def test_concurrent_tool_invocation_refused(self):
        lock = self.game / "config/.unknown-nova-migration.lock"
        lock.write_text("other invocation")
        with self.assertRaises(FileExistsError):
            migration.migrate(self.game, apply=True)
        self.assertEqual(lock.read_text(encoding="utf-8"), "other invocation")
        self.assertFalse(self.new.exists())

    def test_failure_cleans_own_staging_but_not_source(self):
        before = self.snapshot(self.old)
        with patch.object(Path, "rename", side_effect=OSError("synthetic disk failure")):
            with self.assertRaises(OSError):
                migration.migrate(self.game, apply=True)
        self.assertEqual(before, self.snapshot(self.old))
        self.assertEqual(sorted(p.name for p in self.old.parent.iterdir()), ["spectre"])

    def test_repeat_is_refused_without_changes(self):
        migration.migrate(self.game, apply=True)
        before = self.snapshot(self.game)
        with self.assertRaises(ValueError):
            migration.migrate(self.game, apply=True)
        self.assertEqual(before, self.snapshot(self.game))

    def test_rollback_is_non_destructive(self):
        original = self.snapshot(self.old)
        migration.migrate(self.game, apply=True)
        imported = self.snapshot(self.new)
        self.assertEqual(migration.rollback(self.game), ["modules.json"])
        self.assertTrue(self.new.exists())
        backup = migration.rollback(self.game, apply=True)
        self.assertFalse(self.new.exists())
        self.assertEqual(imported, self.snapshot(self.game / "config" / backup))
        self.assertEqual(original, self.snapshot(self.old))
        migration.migrate(self.game, apply=True)
        self.assertTrue(self.new.is_dir())

    def test_changed_configuration_blocks_automatic_rollback(self):
        migration.migrate(self.game, apply=True)
        (self.new / "hud.json").write_text("{}")
        with self.assertRaises(ValueError):
            migration.rollback(self.game, apply=True)
        self.assertTrue(self.new.exists())

    def test_changed_imported_file_blocks_rollback(self):
        migration.migrate(self.game, apply=True)
        (self.new / "modules.json").write_text("{}")
        with self.assertRaises(ValueError):
            migration.rollback(self.game, apply=True)

    def test_lock_handle_is_closed_before_cleanup_for_windows(self):
        handles = []
        original = Path.open

        def record(path, *args, **kwargs):
            handle = original(path, *args, **kwargs)
            handles.append(handle)
            return handle

        with patch.object(Path, "open", record):
            with migration.exclusive_lock(self.game / "config"):
                self.assertTrue(handles[-1].closed)
                with self.assertRaises(FileExistsError):
                    with migration.exclusive_lock(self.game / "config"):
                        self.fail("A second lock was accepted")
        self.assertFalse((self.game / "config/.unknown-nova-migration.lock").exists())

    def test_corrupt_rollback_manifest_is_refused_without_changes(self):
        migration.migrate(self.game, apply=True)
        for data in ([], None, {"schema": True, "source": "spectre"}, {"schema": 2, "source": "spectre"},
                     {"schema": 1, "source": "spectre", "files": []}):
            with self.subTest(data=data):
                (self.new / "migration.json").write_text(json.dumps(data))
                before = self.snapshot(self.game)
                with self.assertRaises(ValueError):
                    migration.rollback(self.game, apply=True)
                self.assertEqual(before, self.snapshot(self.game))

    def test_aggregate_size_limit_is_enforced_before_writing(self):
        self.write("friends.json", ["SyntheticPlayer"])
        with patch.object(migration, "MAX_TOTAL_BYTES", 8):
            with self.assertRaises(ValueError):
                migration.migrate(self.game, apply=True)
        self.assertFalse(self.new.exists())


if __name__ == "__main__":
    unittest.main()
