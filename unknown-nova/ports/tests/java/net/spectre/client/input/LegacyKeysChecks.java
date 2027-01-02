package net.spectre.client.input;

/** CPU-only ID contract tests; intentionally no Minecraft, ImGui or native library dependencies. */
public final class LegacyKeysChecks {
    private static int checks;
    private static void equal(int expected, int actual, String name) {
        checks++;
        if (expected != actual) throw new AssertionError(name + ": expected " + expected + ", got " + actual);
    }
    public static void main(String[] args) {
        equal(4, LegacyKeys.scancode(65), "A");
        equal(29, LegacyKeys.scancode(90), "Z");
        equal(39, LegacyKeys.scancode(48), "zero");
        equal(30, LegacyKeys.scancode(49), "one");
        equal(41, LegacyKeys.scancode(256), "escape");
        equal(43, LegacyKeys.scancode(258), "tab");
        equal(229, LegacyKeys.scancode(344), "right shift GUI default");
        equal(115, LegacyKeys.scancode(313), "F24");
        equal(88, LegacyKeys.scancode(335), "keypad enter");
        int mapped = 0;
        boolean[] seen = new boolean[512];
        for (int key = 0; key <= 348; key++) {
            int scan = LegacyKeys.scancode(key);
            if (scan < 0) continue;
            if (seen[scan]) throw new AssertionError("duplicate scancode " + scan);
            seen[scan] = true;
            equal(key, LegacyKeys.legacy(scan), "round trip " + key);
            mapped++;
        }
        if (mapped < 110) throw new AssertionError("incomplete key mapping " + mapped);
        for (int invalid : new int[]{-100, -1, 0, 31, 162, 270, 314, 349, 1000, Integer.MAX_VALUE})
            equal(-1, LegacyKeys.scancode(invalid), "unknown config ID");
        for (int invalid : new int[]{-1, 0, 3, 511, 512, Integer.MAX_VALUE})
            equal(-1, LegacyKeys.legacy(invalid), "unknown scan");
        for (int button = 0; button < 8; button++)
            equal(button, LegacyKeys.legacyMouseButton(LegacyKeys.mouseButton(button)), "mouse round trip");
        equal(3, LegacyKeys.mouseButton(1), "right button is SDL 3");
        equal(2, LegacyKeys.mouseButton(2), "middle button is SDL 2");
        equal(-1, LegacyKeys.mouseButton(-1), "negative button");
        equal(-1, LegacyKeys.mouseButton(8), "button overflow");
        equal(-1, LegacyKeys.legacyMouseButton(0), "SDL no button");
        equal(0, LegacyKeys.modifiers(0), "no modifiers");
        for (int leftRight : new int[]{0x1,0x2,0x3}) equal(1, LegacyKeys.modifiers(leftRight), "shift sides");
        for (int leftRight : new int[]{0x40,0x80,0xc0}) equal(2, LegacyKeys.modifiers(leftRight), "control sides");
        for (int leftRight : new int[]{0x100,0x200,0x300}) equal(4, LegacyKeys.modifiers(leftRight), "alt sides");
        for (int leftRight : new int[]{0x400,0x800,0xc00}) equal(8, LegacyKeys.modifiers(leftRight), "super sides");
        equal(63, LegacyKeys.modifiers(0x3fc3), "all modifiers plus locks");
        equal(0, LegacyKeys.modifiers(0x4000), "mode flag is not control");
        for (int mods = 0; mods < 64; mods++)
            equal(mods, LegacyKeys.modifiers(LegacyKeys.nativeModifiers(mods)), "modifier category round trip");
        equal(192, LegacyKeys.nativeModifiers(2), "control mask in native KeyEvent");
        equal(1, LegacyKeys.mouseButton(0), "left click in native MouseButtonInfo");
        var capture = new LegacyKeys.Capture();
        equal(0, capture.accept(4, true, false, false, 0) ? 1 : 0, "inactive press passes through");
        equal(0, capture.accept(4, true, true, true, 0) ? 1 : 0, "preheld repeat retains game ownership");
        equal(0, capture.accept(4, false, false, true, 0) ? 1 : 0, "preheld release reaches game");
        equal(1, capture.accept(4, true, false, true, 0) ? 1 : 0, "active press captured");
        equal(1, capture.accept(4, true, true, true, 0) ? 1 : 0, "owned repeat captured");
        equal(1, capture.accept(4, false, false, false, 0) ? 1 : 0, "paired release after GUI closes");
        equal(0, capture.accept(4, false, false, true, 0) ? 1 : 0, "duplicate release not stolen");
        equal(0, capture.accept(43, true, false, true, 2) ? 1 : 0, "Ctrl Tab remains a game shortcut");
        equal(0, capture.accept(43, false, false, true, 2) ? 1 : 0, "Ctrl Tab release remains a game event");
        equal(1, capture.accept(43, true, false, true, 0) ? 1 : 0, "ordinary Tab captured");
        equal(1, capture.accept(43, true, true, true, 2) ? 1 : 0, "modifier changes do not change repeat ownership");
        equal(1, capture.accept(43, false, false, false, 2) ? 1 : 0, "Tab still releases after modifiers change");
        equal(1, capture.accept(5, true, false, true, 0) ? 1 : 0, "new capture before focus loss");
        capture.clear();
        equal(0, capture.accept(5, false, false, false, 0) ? 1 : 0, "focus loss clears ownership");
        equal(0, capture.accept(-1, true, false, true, 0) ? 1 : 0, "unknown scan not captured");
        equal(0, capture.accept(512, true, false, true, 0) ? 1 : 0, "scan overflow not captured");
        System.out.println("NOVA_INPUT_ID_CHECKS_PASS=" + checks + "; mapped=" + mapped + "; native_runtime_accepted=false");
    }
}
