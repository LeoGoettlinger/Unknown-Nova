package net.spectre.client.module.impl.misc.sound;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Transactional, bounded policy interchange. Only policy fields cross this boundary; never runtime evidence. */
public final class SoundPolicy {
    public static final int MAX_TEXT = 262144;
    private static final Gson GSON = new Gson();
    private static final Set<String> KEYS = Set.of("rules","zones","trustedUuids","profiles");
    private SoundPolicy() { }

    public static JsonObject snapshot(SoundDetectorSettings settings) {
        JsonObject full=GSON.toJsonTree(settings).getAsJsonObject(),result=new JsonObject();
        for(String key:KEYS) result.add(key,full.get(key));
        return result;
    }
    public static void restore(SoundDetectorSettings target,String text) {
        checkText(text);
        JsonElement json=JsonParser.parseString(text);
        if(!json.isJsonObject()) throw new IllegalArgumentException("Policy must be a JSON object.");
        JsonObject object=json.getAsJsonObject();
        if(!KEYS.containsAll(object.keySet())) throw new IllegalArgumentException("Only rules, zones, trustedUuids and profiles are policy fields.");
        SoundDetectorSettings staged=GSON.fromJson(object,SoundDetectorSettings.class);
        staged.sanitize();
        for(String uuid:staged.trustedUuids) if(!validUuid(uuid)) throw new IllegalArgumentException("Trusted players require full UUIDs.");
        // Commit only after all parsing/validation. Invalid clipboard/config input preserves the old policy.
        target.rules=staged.rules;target.zones=staged.zones;target.trustedUuids=staged.trustedUuids;target.profiles=staged.profiles;
    }
    public static boolean validUuid(String text) {
        if(text==null || !text.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))return false;
        try {UUID.fromString(text);return true;}catch(IllegalArgumentException e){return false;}
    }
    public static String history(List<SoundIncident> incidents,boolean hideNames,boolean hideCoordinates,long dropped) {
        var rows=new com.google.gson.JsonArray();
        for(SoundIncident incident:incidents) {
            var row=new JsonObject();
            row.addProperty("id",incident.id());row.addProperty("event",incident.label());row.addProperty("category",incident.category());
            row.addProperty("score",incident.score());row.addProperty("priority",incident.priority().name());row.addProperty("actor",incident.actor().name());row.addProperty("count",incident.count());
            // Never serialize evidence objects: they retain raw identities and coordinates.
            if(!hideNames){row.addProperty("actorName",incident.actorName());row.addProperty("actorUuid",incident.actorUuid());}
            if(!hideCoordinates && incident.located()){row.addProperty("x",incident.x());row.addProperty("y",incident.y());row.addProperty("z",incident.z());}
            rows.add(row);
        }
        var result=new JsonObject();result.addProperty("formatVersion",1);result.addProperty("droppedObservations",dropped);result.add("incidents",rows);return GSON.toJson(result);
    }
    private static void checkText(String text) {
        if(text==null || text.length()>MAX_TEXT)throw new IllegalArgumentException("Policy exceeds 256 KiB character limit.");
        int depth=0;boolean quoted=false,escape=false;
        for(int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if(quoted){if(escape)escape=false;else if(c=='\\')escape=true;else if(c=='\"')quoted=false;continue;}
            if(c=='\"')quoted=true;
            else if(c=='{' || c=='['){if(++depth>32)throw new IllegalArgumentException("Policy nesting exceeds 32 levels.");}
            else if(c=='}' || c==']')depth--;
        }
    }
}
