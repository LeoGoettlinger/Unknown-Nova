package net.spectre.client.module.impl.misc.staff;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Local/private roster persistence. No account lookup; identity is bound only by received profiles. */
public final class StaffRosterData {
    public static final int MAX_TEXT = 1_048_576;
    private static final Gson GSON = new Gson();
    private StaffRosterData() { }

    public static JsonElement snapshot(StaffDetectorSettings state) {
        return GSON.toJsonTree(state.rosters);
    }
    public static void restore(StaffDetectorSettings target, String text) {
        checkText(text);
        JsonElement json=JsonParser.parseString(text);
        if(!json.isJsonObject())throw new IllegalArgumentException("Roster must be a server-to-members JSON object.");
        for(var entry:json.getAsJsonObject().entrySet()) {
            if(!entry.getValue().isJsonArray())throw new IllegalArgumentException("Each server roster must be an array.");
            for(var element:entry.getValue().getAsJsonArray()) {
                if(!element.isJsonObject())throw new IllegalArgumentException("Roster members must be objects.");
                JsonObject member=element.getAsJsonObject();
                for(String key:member.keySet())if(!key.equals("uuid")&&!key.equals("name"))throw new IllegalArgumentException("Only uuid/name fields are supported.");
                for(String key:new String[]{"uuid","name"}) {
                    var value=member.get(key);
                    if(value!=null&&!value.isJsonNull()&&(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isString()))throw new IllegalArgumentException("Roster names and UUIDs must be strings.");
                }
                var uuid=member.get("uuid");
                if(uuid!=null&&!uuid.isJsonNull()&&!uuid.getAsString().isBlank()&&StaffDetectorSettings.parseUuid(uuid.getAsString())==null)
                    throw new IllegalArgumentException("Malformed roster UUID; old roster preserved.");
            }
        }
        JsonObject wrapper=new JsonObject();wrapper.add("rosters",json);
        StaffDetectorSettings staged=GSON.fromJson(wrapper,StaffDetectorSettings.class);staged.sanitize();
        target.rosters=staged.rosters;
    }
    /** Never rebind an already bound UUID because a username is later reused by somebody else. */
    public static boolean bind(StaffDetectorSettings state,String server,String uuid,String name) {
        var observed=StaffDetectorSettings.parseUuid(uuid);
        if(observed==null||!StaffDetectorSettings.validName(name))return false;
        boolean changed=false;
        for(var member:state.roster(server)) {
            if(member.id()==null?name.equalsIgnoreCase(member.name):observed.equals(member.id())) {
                if(!uuid.equals(member.uuid)||!name.equals(member.name)) {
                    member.uuid=observed.toString();member.name=name;changed=true;
                }
            }
        }
        return changed;
    }
    private static void checkText(String text) {
        if(text==null||text.length()>MAX_TEXT)throw new IllegalArgumentException("Roster exceeds the 1 MiB character limit.");
        int depth=0;boolean quoted=false,escaped=false;
        for(int i=0;i<text.length();i++) {
            char c=text.charAt(i);
            if(quoted){if(escaped)escaped=false;else if(c=='\\')escaped=true;else if(c=='\"')quoted=false;continue;}
            if(c=='\"')quoted=true;
            else if(c=='{'||c=='['){if(++depth>8)throw new IllegalArgumentException("Roster nesting exceeds 8 levels.");}
            else if(c=='}'||c==']')depth--;
        }
    }
}
