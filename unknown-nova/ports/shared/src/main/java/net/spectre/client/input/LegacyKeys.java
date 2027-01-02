package net.spectre.client.input;

import java.util.Arrays;

/** Stable Spectre config IDs, independent of the game's SDL scancodes and keyboard layout.
 * These are data conversions, not GLFW calls. Unknown IDs never alias a real key. */
public final class LegacyKeys {
    private static final int[] TO_SCAN = new int[349];
    private static final int[] FROM_SCAN = new int[512];
    static {
        Arrays.fill(TO_SCAN, -1);
        Arrays.fill(FROM_SCAN, -1);
        bind(32, 44); bind(39, 52); bind(44, 54); bind(45, 45); bind(46, 55); bind(47, 56);
        bind(48, 39);
        for (int i = 1; i <= 9; i++) bind(48 + i, 29 + i);
        for (int i = 0; i < 26; i++) bind(65 + i, 4 + i);
        bind(59, 51); bind(61, 46); bind(91, 47); bind(92, 49); bind(93, 48); bind(96, 53);
        int[] navigation = {41, 40, 43, 42, 73, 76, 79, 80, 81, 82, 75, 78, 74, 77};
        for (int i = 0; i < navigation.length; i++) bind(256 + i, navigation[i]);
        int[] locks = {57, 71, 83, 70, 72};
        for (int i = 0; i < locks.length; i++) bind(280 + i, locks[i]);
        for (int i = 0; i < 12; i++) { bind(290 + i, 58 + i); bind(302 + i, 104 + i); }
        bind(320, 98);
        for (int i = 1; i <= 9; i++) bind(320 + i, 88 + i);
        int[] keypad = {99, 84, 85, 86, 87, 88, 103};
        for (int i = 0; i < keypad.length; i++) bind(330 + i, keypad[i]);
        int[] modifiers = {225, 224, 226, 227, 229, 228, 230, 231, 101};
        for (int i = 0; i < modifiers.length; i++) bind(340 + i, modifiers[i]);
        // ISO extra key: retain a distinct stable ID rather than collapsing into backslash.
        bind(161, 100);
    }
    private LegacyKeys() {}
    private static void bind(int key, int scan) { TO_SCAN[key] = scan; FROM_SCAN[scan] = key; }
    public static int scancode(int key) { return key >= 0 && key < TO_SCAN.length ? TO_SCAN[key] : -1; }
    public static int legacy(int scan) { return scan >= 0 && scan < FROM_SCAN.length ? FROM_SCAN[scan] : -1; }
    /** Preserve the historical shift/control/alt/super/caps/num modifier bit contract. */
    public static int modifiers(int sdl) {
        return ((sdl & 0x0003) != 0 ? 1 : 0) | ((sdl & 0x00c0) != 0 ? 2 : 0)
            | ((sdl & 0x0300) != 0 ? 4 : 0) | ((sdl & 0x0c00) != 0 ? 8 : 0)
            | ((sdl & 0x2000) != 0 ? 16 : 0) | ((sdl & 0x1000) != 0 ? 32 : 0);
    }
    /** Reconstitute modifier categories at Minecraft event-construction boundaries.
     * Side identity belongs to the physical key event, not these category flags. */
    public static int nativeModifiers(int legacy) {
        return ((legacy & 1) != 0 ? 0x0003 : 0) | ((legacy & 2) != 0 ? 0x00c0 : 0)
            | ((legacy & 4) != 0 ? 0x0300 : 0) | ((legacy & 8) != 0 ? 0x0c00 : 0)
            | ((legacy & 16) != 0 ? 0x2000 : 0) | ((legacy & 32) != 0 ? 0x1000 : 0);
    }
    /** GLFW-order config buttons -> SDL button ordinals (right and middle differ). */
    public static int mouseButton(int button) {
        return switch (button) { case 0 -> 1; case 1 -> 3; case 2 -> 2; default -> button >= 3 && button <= 7 ? button + 1 : -1; };
    }
    public static int legacyMouseButton(int button) {
        return switch (button) { case 1 -> 0; case 3 -> 1; case 2 -> 2; default -> button >= 4 && button <= 8 ? button - 1 : -1; };
    }
    /** Event ownership shared by the SDL router and CPU regression fixture. */
    public static final class Capture {
        private final boolean[] keys = new boolean[512];
        public boolean accept(int scan, boolean down, boolean repeat, boolean active, int legacyMods) {
            if (scan < 0 || scan >= keys.length) return false;
            // A key held before opening the GUI still belongs to Minecraft. Do not steal
            // its release after seeing an auto-repeat, leaving a game mapping stuck down.
            if (down && repeat && !keys[scan]) return false;
            boolean capture = keys[scan] || (down && active && !(scan == 43 && (legacyMods & 2) != 0));
            if (capture) keys[scan] = down;
            return capture;
        }
        public void clear() { Arrays.fill(keys, false); }
    }

}
