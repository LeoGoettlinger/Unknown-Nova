package net.spectre.client.util.seedscan;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Pure predicate/abstract-state tests, not full vanilla generation parity. */
class OreTargetRulesTest {
    private static JsonObject json(String value) { return JsonParser.parseString(value).getAsJsonObject(); }
    private static JsonObject tag(String value) {
        return json("{\"predicate_type\":\"minecraft:tag_match\",\"tag\":\"minecraft:" + value + "\"}");
    }
    private static JsonObject height(int min, int max) {
        return json("{\"predicate_type\":\"minecraft:height_match\",\"min_inclusive\":" + min + ",\"max_inclusive\":" + max + "}");
    }
    private static JsonObject not(JsonObject value) {
        JsonObject object = new JsonObject(); object.addProperty("predicate_type", "minecraft:not"); object.add("rule", value); return object;
    }
    private static JsonObject combine(String kind, JsonObject... children) {
        JsonObject object = new JsonObject(); object.addProperty("predicate_type", "minecraft:" + kind);
        var array = new com.google.gson.JsonArray(); for (JsonObject child : children) array.add(child);
        object.add("rules", array); return object;
    }
    private static OreTargetRules profile(int min, int max) {
        JsonObject tuff = tag("height_specific_ore_replaceables");
        // Actual coal target shape: (tuff AND height) OR (NOT tuff AND stone),
        // together with the separate deepslate output target (same compressed ore).
        JsonObject stone = combine("any_of", combine("all_of", tuff, height(min, max)),
                combine("all_of", not(tuff), tag("stone_ore_replaceables")));
        return OreTargetRules.compile(List.of(stone, tag("deepslate_ore_replaceables")));
    }

    @Test void exactCoalShapePreservesNegationAndInclusiveHeights() {
        OreTargetRules rules = profile(0, 2031);
        for (int y = -64; y <= 319; y++) for (byte kind = 0; kind < 16; kind++) {
            boolean expected = kind >= 3 && kind <= 6 || kind == 7 && y >= 0;
            assertEquals(expected, rules.allows(kind, y), "kind=" + kind + " y=" + y);
        }
        assertFalse(rules.allows((byte)7, -1)); assertTrue(rules.allows((byte)7, 0));
        assertFalse(rules.allows((byte)3, -65)); assertFalse(rules.allows((byte)3, 320));
        assertFalse(rules.allows((byte)-1, 0)); assertFalse(rules.allows((byte)16, 0));
    }

    @Test void complementaryHeightTargetsCanHaveConstantCompressedApplicability() {
        JsonObject tuff = tag("height_specific_ore_replaceables");
        JsonObject stone = combine("any_of", combine("all_of", tuff, height(0, 2031)),
                combine("all_of", not(tuff), tag("stone_ore_replaceables")));
        JsonObject deep = combine("any_of", combine("all_of", tuff, height(-2032, -1)),
                combine("all_of", not(tuff), tag("deepslate_ore_replaceables")));
        OreTargetRules rules = OreTargetRules.compile(List.of(stone, deep));
        for (int y = -64; y <= 319; y++) for (byte kind = 0; kind < 16; kind++) {
            assertEquals(kind >= 3 && kind <= 7, rules.allows(kind, y));
            assertFalse(rules.restrictedAt(y));
        }
    }

    @Test void bothHeightBoundsAndClippingAreExact() {
        for (int[] interval : new int[][]{{-32, 5}, {-64, -64}, {319, 319}, {-2032, 2031}, {400, 500}}) {
            OreTargetRules rules = profile(interval[0], interval[1]);
            for (int y = -64; y <= 319; y++) {
                assertEquals(y >= interval[0] && y <= interval[1], rules.allows((byte)7, y));
                assertTrue(rules.allows((byte)3, y));
            }
        }
    }

    @Test void flatBaseTargetRetainsOldEligibilityAndTuff() {
        OreTargetRules rules = OreTargetRules.compile(List.of(tag("base_stone_overworld")));
        for (int y = -64; y <= 319; y++) {
            assertFalse(rules.restrictedAt(y));
            for (byte kind = 0; kind < 16; kind++) assertEquals(kind >= 3 && kind <= 7, rules.allows(kind, y));
        }
    }

    @Test void simpleStoneAndDeepslateDoNotReintroduceTuff() {
        OreTargetRules rules = OreTargetRules.compile(List.of(tag("stone_ore_replaceables"), tag("deepslate_ore_replaceables")));
        assertFalse(rules.allows((byte)7, 0)); assertTrue(rules.allows((byte)3, 0));
        assertTrue(rules.restrictedAt(0));
    }

    @Test void unrepresentableCompressedStateAndNonbaseRulesFailClosed() {
        for (List<JsonObject> rules : List.of(List.of(tag("stone_ore_replaceables")),
                List.of(tag("deepslate_ore_replaceables")), List.of(height(-64, 319)),
                List.of(not(tag("base_stone_overworld"))), List.of(tag("height_specific_ore_replaceables")))) {
            assertThrows(IllegalStateException.class, () -> OreTargetRules.compile(rules));
        }
    }

    @Test void unknownMalformedAndRandomPredicatesAreNotIgnored() {
        for (String value : new String[]{
                "{}", "{\"predicate_type\":1}", "{\"predicate_type\":\"minecraft:random_block_match\"}",
                "{\"predicate_type\":\"minecraft:tag_match\",\"tag\":\"foreign:tag\"}",
                "{\"predicate_type\":\"minecraft:tag_match\",\"tag\":\"minecraft:base_stone_overworld\",\"extra\":true}",
                "{\"predicate_type\":\"minecraft:height_match\",\"min_inclusive\":\"0\",\"max_inclusive\":10}",
                "{\"predicate_type\":\"minecraft:height_match\",\"min_inclusive\":0.5,\"max_inclusive\":10}",
                "{\"predicate_type\":\"minecraft:height_match\",\"min_inclusive\":0,\"max_inclusive\":2147483648}",
                "{\"predicate_type\":\"minecraft:all_of\",\"rules\":[]}",
                "{\"predicate_type\":\"minecraft:any_of\",\"rules\":[null]}",
                "{\"predicate_type\":\"minecraft:not\",\"rule\":false}"}) {
            assertThrows(IllegalStateException.class, () -> OreTargetRules.compile(List.of(json(value))), value);
        }
        assertThrows(IllegalStateException.class, () -> profile(10, 0));
        assertThrows(IllegalStateException.class, () -> OreTargetRules.compile(List.of()));
    }

    @Test void complexityIsBoundedAndCompiledProfilesDoNotAliasInput() {
        JsonObject deep = tag("base_stone_overworld");
        for (int i = 0; i < 20; i++) deep = not(deep);
        JsonObject excessive = deep;
        assertThrows(IllegalStateException.class, () -> OreTargetRules.compile(List.of(excessive)));
        JsonObject original = tag("base_stone_overworld");
        OreTargetRules compiled = OreTargetRules.compile(List.of(original)); original.addProperty("tag", "foreign:tag");
        assertTrue(compiled.allows((byte)7, 0));
    }

    @Test void previousCertainAndPossibleWritesUseThreeValuedJoin() {
        OreTargetRules rules = profile(0, 2031);
        for (byte before = 0; before <= 2; before++) for (byte kind = 0; kind < 16; kind++) {
            byte after = (byte)(kind >= 3 && kind <= 6 ? 1 : 0);
            assertEquals(after, rules.afterWrite(before, kind, false, -1));
            assertEquals(before == after ? after : 2, rules.afterWrite(before, kind, true, -1));
        }
        // Replacing tuff with certain granite makes the next ore eligible; a possible
        // granite write cannot be promoted to certain. Certain ore blocks subsequent ores.
        assertEquals(1, rules.afterWrite((byte)0, (byte)4, false, -1));
        assertEquals(2, rules.afterWrite((byte)0, (byte)4, true, -1));
        assertEquals(0, rules.afterWrite((byte)1, (byte)11, false, -1));
    }

    @Test void unknownShownExternalAndGenericStatesNeverBecomeCertain() {
        OreTargetRules rules = profile(0, 2031);
        assertEquals(0, rules.initial((byte)1, (byte)7, (byte)7, false, -1));
        assertEquals(1, rules.initial((byte)1, (byte)7, (byte)7, false, 0));
        assertEquals(2, rules.initial((byte)1, (byte)7, (byte)3, false, -1));
        for (byte generic = 0; generic <= 2; generic++) {
            assertEquals(2, rules.initial(generic, (byte)7, (byte)7, true, -1));
            assertEquals(2, rules.initial(generic, (byte)7, (byte)15, false, -1));
        }
        assertEquals(2, rules.initial((byte)2, (byte)7, (byte)7, false, -1));
    }
}
