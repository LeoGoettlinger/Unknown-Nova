package net.spectre.client.module.impl.misc.sound;

import com.google.gson.JsonElement;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.spectre.client.module.setting.*;

/** Donut rules/zones/profiles exposed through the original Spectre widgets. Policy data stays private in shares. */
public final class SoundPolicyEditor {
    private final SoundDetectorSettings state;
    private final SoundControls controls;
    private final Consumer<String> message;
    private final Runnable changed;
    private final Setting persistent;
    private final NumberSetting ruleIndex,ruleCount,ruleScore,zoneIndex,zoneX,zoneY,zoneZ,zoneRadius;
    private final StringSetting ruleName,ruleSound,ruleBlock,ruleCategory,ruleActor,ruleRoute,ruleDimension,ruleUuid,zoneName,zoneDimension,trusted;
    private final ModeSetting rulePriority;
    private final BooleanSetting ruleEnabled,ruleExclude,rulePopup,ruleChime,ruleChat,ruleMarker,zoneExclude,zoneMute;

    public SoundPolicyEditor(SoundDetectorSettings state,SoundControls controls,Runnable changed,Consumer<String> message,Supplier<SoundDetectorSettings.Zone> playerZone) {
        this.state=state;this.controls=controls;this.changed=changed;this.message=message;
        ruleIndex=number("rule-index","Rule Slot",0,0,63,"Rules");
        ruleName=text("rule-name","Rule Name","Custom rule","Rules");
        ruleCategory=text("rule-category","Category (blank = any)","","Rules");
        ruleSound=text("rule-sound","Sound ID Pattern (* wildcard)","","Rules");
        ruleBlock=text("rule-block","Block ID Pattern / #tag","","Rules");
        ruleActor=text("rule-actor","Actor (SELF / PLAYER / NON_PLAYER / UNKNOWN)","","Rules");
        ruleRoute=text("rule-route","Route (blank = any)","","Rules");
        ruleDimension=text("rule-dimension","Dimension (blank = any)","","Rules");
        ruleUuid=text("rule-uuid","Exact Player UUID (blank = any)","","Rules");
        rulePriority=controls.add("rule-priority",new ModeSetting("Rule Priority","WARNING","INFO","WARNING","CRITICAL"));rulePriority.visibleWhen(() -> controls.section.is("Rules"));
        ruleCount=number("rule-min-count","Minimum Count",1,1,1000,"Rules");
        ruleScore=number("rule-min-score","Minimum Score",0,0,100,"Rules");
        ruleEnabled=bool("rule-enabled","Rule Enabled",true,"Rules");ruleExclude=bool("rule-exclude","Exclude Matches",false,"Rules");
        rulePopup=bool("rule-popup","Rule Popup",true,"Rules");ruleChime=bool("rule-chime","Rule Sound",true,"Rules");
        ruleChat=bool("rule-chat","Rule Chat",false,"Rules");ruleMarker=bool("rule-marker","Rule World Marker",false,"Rules");
        controls.action("rule-load","Load Selected Rule","Rules",this::loadRule);
        controls.action("rule-new","Add As New Rule","Rules",() -> mutate(() -> {if(state.rules.size()>=64)throw new IllegalArgumentException("64 rule limit reached.");state.rules.add(readRule(new SoundDetectorSettings.Rule()));ruleIndex.set(state.rules.size()-1);}));
        controls.action("rule-save","Replace Selected Rule","Rules",() -> mutate(() -> {int i=ruleIndex.getInt();if(i>=state.rules.size())throw new IllegalArgumentException("Select an existing rule or Add As New.");state.rules.set(i,readRule(state.rules.get(i)));}));
        controls.action("rule-delete","Delete Selected Rule","Rules",() -> mutate(() -> {int i=ruleIndex.getInt();if(i<state.rules.size())state.rules.remove(i);}));
        zoneIndex=number("zone-index","Zone Slot",0,0,63,"Zones");zoneName=text("zone-name","Zone Name","Expected area","Zones");zoneDimension=text("zone-dimension","Zone Dimension","","Zones");
        zoneX=number("zone-x","Center X",0,-30000000,30000000,"Zones");zoneY=number("zone-y","Center Y",0,-4096,4096,"Zones");zoneZ=number("zone-z","Center Z",0,-30000000,30000000,"Zones");zoneRadius=number("zone-radius","Radius",16,1,512,"Zones");
        zoneExclude=bool("zone-exclude","Exclude Area",false,"Zones");zoneMute=bool("zone-mute","Mute Area",true,"Zones");
        controls.action("zone-here","Use Current Position / Dimension","Zones",() -> {var zone=playerZone.get();if(zone==null){message.accept("Join a world first.");return;}showZone(zone);});
        controls.action("zone-load","Load Selected Zone","Zones",() -> {int i=zoneIndex.getInt();if(i<state.zones.size())showZone(state.zones.get(i));else message.accept("No zone in selected slot.");});
        controls.action("zone-new","Add As New Zone","Zones",() -> mutate(() -> {if(state.zones.size()>=64)throw new IllegalArgumentException("64 zone limit reached.");state.zones.add(readZone());zoneIndex.set(state.zones.size()-1);}));
        controls.action("zone-save","Replace Selected Zone","Zones",() -> mutate(() -> {int i=zoneIndex.getInt();if(i>=state.zones.size())throw new IllegalArgumentException("Select an existing zone or Add As New.");state.zones.set(i,readZone());}));
        controls.action("zone-delete","Delete Selected Zone","Zones",() -> mutate(() -> {int i=zoneIndex.getInt();if(i<state.zones.size())state.zones.remove(i);}));
        trusted=text("trusted-uuid","Trusted Player UUID","","Rules");
        controls.action("trusted-add","Trust Exact UUID","Rules",() -> mutate(() -> {String value=trusted.get().trim().toLowerCase(Locale.ROOT);if(!SoundPolicy.validUuid(value))throw new IllegalArgumentException("Enter a full UUID; nearby names are not identities.");if(!state.trustedUuids.contains(value)){if(state.trustedUuids.size()>=128)throw new IllegalArgumentException("128 trusted UUID limit reached.");state.trustedUuids.add(value);}}));
        controls.action("trusted-remove","Remove Trusted UUID","Rules",() -> mutate(() -> state.trustedUuids.removeIf(value -> value.equalsIgnoreCase(trusted.get().trim()))));
        persistent=controls.add("advanced-policy",new Setting("Private Sound Policy") {
            @Override public JsonElement serialize(){return SoundPolicy.snapshot(state);}
            @Override protected void deserializeValue(JsonElement element){try{SoundPolicy.restore(state,element==null?"{}":element.toString());}catch(RuntimeException e){message.accept("Invalid sound policy preserved existing state.");}}
        });persistent.visibleWhen(() -> false);persistent.privateValue();
    }
    public void touch() { persistent.notifyChanged(); }
    public void mutate(Runnable operation) {
        String before=SoundPolicy.snapshot(state).toString();
        try {
            operation.run();state.sanitize();
            if(SoundPolicy.snapshot(state).toString().length()>SoundPolicy.MAX_TEXT)throw new IllegalArgumentException("Policy exceeds the configured size limit.");
            persistent.notifyChanged();changed.run();message.accept("Sound policy updated: "+state.rules.size()+" rules, "+state.zones.size()+" zones, "+state.profiles.size()+" profiles.");
        } catch(RuntimeException e){SoundPolicy.restore(state,before);message.accept(e instanceof IllegalArgumentException?e.getMessage():"Policy update rejected; existing policy preserved.");}
    }
    private SoundDetectorSettings.Rule readRule(SoundDetectorSettings.Rule rule) {
        if(!ruleUuid.get().isBlank()&&!SoundPolicy.validUuid(ruleUuid.get().trim()))throw new IllegalArgumentException("Rule player UUID must be a full UUID.");
        if(!ruleCategory.get().isBlank()&&!SoundDetectorSettings.CATEGORIES.contains(ruleCategory.get().trim()))throw new IllegalArgumentException("Use an existing detection category or leave it blank.");
        try {
            if(!ruleActor.get().isBlank())SoundObservation.Actor.valueOf(ruleActor.get().trim().toUpperCase(Locale.ROOT));
            if(!ruleRoute.get().isBlank())SoundObservation.Route.valueOf(ruleRoute.get().trim().toUpperCase(Locale.ROOT));
        } catch(IllegalArgumentException e) { throw new IllegalArgumentException("Unknown actor or route; use the displayed enum name."); }
        rule.name=ruleName.get();rule.category=ruleCategory.get().trim();rule.soundPattern=ruleSound.get().trim();rule.blockPattern=ruleBlock.get().trim();rule.actor=ruleActor.get().trim().toUpperCase(Locale.ROOT);rule.route=ruleRoute.get().trim().toUpperCase(Locale.ROOT);rule.dimension=ruleDimension.get().trim();rule.playerUuid=ruleUuid.get().trim().toLowerCase(Locale.ROOT);rule.priority=rulePriority.get();rule.minCount=ruleCount.getInt();rule.minScore=ruleScore.getInt();rule.enabled=ruleEnabled.get();rule.exclude=ruleExclude.get();rule.popup=rulePopup.get();rule.chime=ruleChime.get();rule.chat=ruleChat.get();rule.worldMarker=ruleMarker.get();rule.sanitize();return rule;
    }
    private void loadRule() {
        int i=ruleIndex.getInt();if(i>=state.rules.size()){message.accept("No rule in selected slot.");return;}var rule=state.rules.get(i);
        ruleName.set(rule.name);ruleCategory.set(rule.category);ruleSound.set(rule.soundPattern);ruleBlock.set(rule.blockPattern);ruleActor.set(rule.actor);ruleRoute.set(rule.route);ruleDimension.set(rule.dimension);ruleUuid.set(rule.playerUuid);rulePriority.set(rule.priority);ruleCount.set(rule.minCount);ruleScore.set(rule.minScore);ruleEnabled.set(rule.enabled);ruleExclude.set(rule.exclude);rulePopup.set(rule.popup);ruleChime.set(rule.chime);ruleChat.set(rule.chat);ruleMarker.set(rule.worldMarker);
    }
    private SoundDetectorSettings.Zone readZone(){var zone=new SoundDetectorSettings.Zone();zone.name=zoneName.get();zone.dimension=zoneDimension.get().trim();zone.x=zoneX.get();zone.y=zoneY.get();zone.z=zoneZ.get();zone.radius=zoneRadius.get();zone.exclude=zoneExclude.get();zone.mute=zoneMute.get();zone.sanitize();return zone;}
    private void showZone(SoundDetectorSettings.Zone zone){zoneX.set((float)zone.x);zoneY.set((float)zone.y);zoneZ.set((float)zone.z);zoneDimension.set(zone.dimension);zoneName.set(zone.name);zoneRadius.set((float)zone.radius);zoneExclude.set(zone.exclude);zoneMute.set(zone.mute);}
    private StringSetting text(String id,String name,String value,String group){var setting=controls.add(id,new StringSetting(name,value));setting.visibleWhen(() -> controls.section.is(group));setting.privateValue();return setting;}
    private NumberSetting number(String id,String name,float value,float min,float max,String group){var setting=controls.add(id,new NumberSetting(name,value,min,max));if(id.endsWith("index")||id.startsWith("rule-min"))setting.step(1);setting.visibleWhen(() -> controls.section.is(group));setting.privateValue();return setting;}
    private BooleanSetting bool(String id,String name,boolean value,String group){var setting=controls.add(id,new BooleanSetting(name,value));setting.visibleWhen(() -> controls.section.is(group));return setting;}
}
