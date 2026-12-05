"""Source wiring checks; behavioral helper tests execute as Gradle workspaceChecks."""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[3]
MODULE = ROOT / "unknown-nova/Spectre-26.2"
JAVA = MODULE / "src/main/java/net/spectre/client"


class WorkspaceContracts(unittest.TestCase):
    def test_search_indexes_metadata_not_setting_values(self):
        renderer = (JAVA / "gui/ClickGuiRenderer.java").read_text(encoding="utf-8")
        adapter = renderer.split("private List<ClientModule> searchModules(String query)", 1)[1].split("private static String normalizeSearch", 1)[0]
        self.assertIn("ModuleRegistry.all()", adapter)
        self.assertIn("setting.id(), setting.name()", adapter)
        self.assertIn("cachedSettingCount", adapter)
        for forbidden in ("serialize(", "getImString(", "setting.get(", "toJson("):
            self.assertNotIn(forbidden, adapter)
        self.assertIn("WorkspaceLayout.displayed(workspaceSelected, workspaceHovered, workspaceDetails)", renderer)

    def test_all_builtin_setting_types_have_an_editor(self):
        renderer = (JAVA / "gui/ClickGuiRenderer.java").read_text(encoding="utf-8")
        editor = renderer.split("private void renderSetting(", 1)[1]
        types = []
        for path in (JAVA / "module/setting").glob("*.java"):
            if re.search(r"\bclass\s+\w+\s+extends Setting\b", path.read_text(encoding="utf-8")):
                types.append(path.stem)
                self.assertRegex(editor, r"instanceof " + path.stem + r"\b")
        self.assertEqual(len(types), 9)
        self.assertIn('ImGui.textDisabled("No editor for "', editor)

    def test_closing_does_not_invoke_escape_unbinding(self):
        screen = (JAVA / "gui/ImGuiScreen.java").read_text(encoding="utf-8")
        removed = screen.split("public void removed()", 1)[1].split("@Override", 1)[0]
        self.assertIn("this.clickGui.closed()", removed)
        self.assertNotIn("handleEscape", removed)
        renderer = (JAVA / "gui/ClickGuiRenderer.java").read_text(encoding="utf-8")
        cleanup = renderer.split("private void cancelWorkspaceEditors()", 1)[1].split("private void selectWorkspaceModule", 1)[0]
        self.assertNotIn("setKeybind", cleanup)
        self.assertNotIn("setValue", cleanup)
        self.assertIn("blockLists.close()", cleanup)
        self.assertIn("itemColorPickerOpen.set(false)", cleanup)

    def test_workspace_helpers_cannot_enable_modules_or_contact_a_backend(self):
        for path in (JAVA / "gui/workspace").glob("*.java"):
            source = path.read_text(encoding="utf-8")
            self.assertNotIn("net.minecraft", source)
            self.assertNotIn("java.net", source)
            for forbidden in (".setEnabled(", ".toggle(", ".runAction(", "HttpClient", "Socket"):
                self.assertNotIn(forbidden, source, str(path))
        build = (MODULE / "build.gradle").read_text(encoding="utf-8")
        self.assertIn("tasks.named('check') { dependsOn 'workspaceChecks' }", build)
        self.assertIn("src/workspaceTest/java", build)

    def test_donut_license_and_keyboard_navigable_workspace_controls(self):
        self.assertEqual((MODULE / "src/main/resources/LICENSE_donut").read_bytes(),
                         (ROOT / "upstream/donut-client-main/LICENSE").read_bytes())
        renderer = (JAVA / "gui/ClickGuiRenderer.java").read_text(encoding="utf-8")
        button = renderer.split("private static boolean workspaceButton", 1)[1].split("private void toggleWorkspaceFavorite", 1)[0]
        self.assertIn("ImGui.button(", button)
        self.assertNotIn("invisibleButton", button)
        self.assertIn("ImGui.isItemFocused()", renderer)
        self.assertIn("workspaceFavoritesOnly", renderer)
        self.assertIn("workspaceBuilderTool && workspaceCategory", renderer)
        self.assertIn('resolve("workspace.json")', renderer)
        self.assertIn("if (tab == Tab.CONFIG) ConfigProfiles.getInstance().refresh()", renderer)


if __name__ == "__main__":
    unittest.main()
