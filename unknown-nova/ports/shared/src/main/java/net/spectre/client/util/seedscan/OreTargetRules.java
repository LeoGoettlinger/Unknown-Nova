package net.spectre.client.util.seedscan;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Deterministic 26.3 target predicates, not placement or random-number generation.
 * Accept only profiles representable by the existing compressed terrain model.
 * The four referenced vanilla block tags must be checked before using this class.
 */
public final class OreTargetRules {
    private static final int MIN_Y = -64, MAX_Y = 319;
    private static final int ALL_BASE = 0b11111000;
    private static final int WITHOUT_TUFF = ALL_BASE & ~(1 << 7);
    private final int[] masks;

    private OreTargetRules(int[] masks) { this.masks = masks; }

    @FunctionalInterface
    private interface Rule { boolean test(int block, int y); }

    public static OreTargetRules compile(List<JsonObject> encoded) {
        if (encoded.isEmpty() || encoded.size() > 64) throw invalid("target count");
        List<Rule> rules = new ArrayList<>();
        int[] budget = {256};
        for (JsonObject object : encoded) rules.add(parse(object, 0, budget));
        int[] masks = new int[MAX_Y - MIN_Y + 1];
        for (int y = MIN_Y; y <= MAX_Y; y++) {
            // All supported tags contain only these six base blocks. For every
            // other block every tag predicate is false (represented by bit 0).
            if (matches(rules, 0, y)) throw invalid("target accepts non-base blocks");
            boolean stone = matches(rules, 1, y), deep = matches(rules, 32, y);
            if (stone != deep) throw invalid("STONE/DEEPSLATE compression loses applicability at " + y);
            int mask = stone ? 1 << 3 : 0;
            if (matches(rules, 2, y)) mask |= 1 << 4;
            if (matches(rules, 4, y)) mask |= 1 << 5;
            if (matches(rules, 8, y)) mask |= 1 << 6;
            if (matches(rules, 16, y)) mask |= 1 << 7;
            // A broader model requires a separately reviewed state/order port.
            if (mask != ALL_BASE && mask != WITHOUT_TUFF) throw invalid("unsupported base-block profile at " + y);
            masks[y - MIN_Y] = mask;
        }
        return new OreTargetRules(masks);
    }

    public boolean allows(byte kind, int y) {
        return y >= MIN_Y && y <= MAX_Y && kind >= 0 && kind < 16
                && (masks[y - MIN_Y] & (1 << kind)) != 0;
    }

    public boolean restrictedAt(int y) {
        return y < MIN_Y || y > MAX_Y || masks[y - MIN_Y] != ALL_BASE;
    }

    /** Three-valued eligibility. Uncertain external writes never become certain. */
    public byte initial(byte generic, byte model, byte shown, boolean externalWrites, int y) {
        if (generic < 0 || generic > 2) throw invalid("invalid eligibility");
        if (generic == 2 || externalWrites || shown == 15) return 2;
        boolean expected = allows(model, y);
        if (expected != allows(shown, y)) return 2;
        return (byte)(generic == 1 && expected ? 1 : 0);
    }

    /** Replay previous feature writes in their original order, joining possible writes. */
    public byte afterWrite(byte before, byte kind, boolean possible, int y) {
        if (before < 0 || before > 2) throw invalid("invalid eligibility");
        byte after = (byte)(allows(kind, y) ? 1 : 0);
        return possible && before != after ? 2 : after;
    }

    private static boolean matches(List<Rule> rules, int block, int y) {
        for (Rule rule : rules) if (rule.test(block, y)) return true;
        return false;
    }

    private static Rule parse(JsonObject object, int depth, int[] budget) {
        if (object == null || depth > 16 || --budget[0] < 0) throw invalid("predicate complexity");
        String type = string(object, "predicate_type");
        return switch (type) {
            case "minecraft:tag_match" -> {
                fields(object, "predicate_type", "tag");
                int mask = switch (string(object, "tag")) {
                    case "minecraft:base_stone_overworld" -> 63;
                    case "minecraft:stone_ore_replaceables" -> 15;
                    case "minecraft:deepslate_ore_replaceables" -> 32;
                    case "minecraft:height_specific_ore_replaceables" -> 16;
                    default -> throw invalid("unknown block tag");
                };
                yield (block, y) -> (mask & block) != 0;
            }
            case "minecraft:height_match" -> {
                fields(object, "predicate_type", "min_inclusive", "max_inclusive");
                int min = integer(object, "min_inclusive"), max = integer(object, "max_inclusive");
                if (min > max) throw invalid("reversed height interval");
                yield (block, y) -> y >= min && y <= max;
            }
            case "minecraft:not" -> {
                fields(object, "predicate_type", "rule");
                if (!object.get("rule").isJsonObject()) throw invalid("not operand");
                Rule child = parse(object.getAsJsonObject("rule"), depth + 1, budget);
                yield (block, y) -> !child.test(block, y);
            }
            case "minecraft:any_of", "minecraft:all_of" -> {
                fields(object, "predicate_type", "rules");
                JsonElement value = object.get("rules");
                if (!value.isJsonArray() || value.getAsJsonArray().isEmpty()
                        || value.getAsJsonArray().size() > 64) throw invalid("boolean operands");
                List<Rule> children = new ArrayList<>();
                for (JsonElement child : value.getAsJsonArray()) {
                    if (!child.isJsonObject()) throw invalid("boolean operand");
                    children.add(parse(child.getAsJsonObject(), depth + 1, budget));
                }
                boolean all = type.equals("minecraft:all_of");
                yield (block, y) -> {
                    for (Rule child : children) if (child.test(block, y) != all) return !all;
                    return all;
                };
            }
            default -> throw invalid("unknown predicate " + type);
        };
    }

    private static void fields(JsonObject object, String... keys) {
        if (!object.keySet().equals(Set.of(keys))) throw invalid("predicate fields");
    }
    private static String string(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw invalid(key);
        return value.getAsString();
    }
    private static int integer(JsonObject object, String key) {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw invalid(key);
        try { return value.getAsBigDecimal().intValueExact(); }
        catch (ArithmeticException | NumberFormatException error) { throw invalid(key); }
    }
    private static IllegalStateException invalid(String reason) {
        return new IllegalStateException("Unsupported 26.3 ore target: " + reason);
    }
}
