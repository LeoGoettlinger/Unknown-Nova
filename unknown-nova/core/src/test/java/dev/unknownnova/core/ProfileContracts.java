package dev.unknownnova.core;

import dev.unknownnova.core.profiles.*;
import dev.unknownnova.core.features.timers.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Real disposable Linux filesystem + strict snapshot tests, no game/account/platform approval. */
public final class ProfileContracts {
    private static int checks;
    private static void check(boolean valid){checks++;if(!valid)throw new AssertionError("Profile contract "+checks);}
    @FunctionalInterface private interface Action {void run()throws Exception;}
    private static void rejects(Action action)throws Exception{try{action.run();throw new AssertionError("Accepted unsafe profile");}catch(java.io.IOException | IllegalArgumentException | IllegalStateException expected){checks++;}}
    private static final class Fixture {
        final ModuleRegistry registry=new ModuleRegistry();
        final ProgressTimerModule timers=new ProgressTimerModule();
        final Setting<Boolean> flag=Setting.flag("flag","Flag",false);
        final Setting<Integer> count=Setting.integer("count","Count",3,0,10);
        final Setting<Double> factor=Setting.decimal("factor","Factor",4,1,16);
        final Set<String> favorites=new RevisionSet<>();
        final ProfileManager manager;
        Fixture(Path root){
            registry.register(timers);
            registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("example","Example","Example",Category.UTILITY,List.of(flag,count,factor));}});
            manager=new ProfileManager(registry,timers,favorites,new ProfileStore(root));
        }
    }
    private static void privacyDetailUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var keys=List.of("crosshair","potion-icons","vignette","spyglass-overlay","titles-only","held-item-name");var options=new java.util.ArrayList<Setting<?>>();for(String key:List.of("hotbar","sidebar","player-list","chat","boss-bars","messages","nova-hud"))options.add(Setting.flag(key,key,true));for(String key:keys)options.add(Setting.flag(key,key,false));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("hud-privacy","Privacy","Render only",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("privacy-details")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        for(int mask=1;mask<64;mask++){
            var old=new TreeMap<>(defaults);int count=0;for(int i=0;i<6;i++)if((mask&(1<<i))!=0){old.remove("setting.hud-privacy."+keys.get(i));count++;}
            String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==count);for(var addition:review.additions())check(addition.encodedDefault().equals("b:false"));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:keys)for(String invalid:List.of("i:0","b:True","b:1","n:-","d:NaN")){var bad=new TreeMap<>(defaults);bad.put("setting.hud-privacy."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        for(var option:options){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)option;flag.set(!flag.value());}byte[] configured=manager.snapshot();manager.apply(before);check(Arrays.equals(before,manager.snapshot()));manager.apply(configured);check(Arrays.equals(configured,manager.snapshot()));manager.apply(before);
        for(String legacy:List.of("hotbar","sidebar","player-list")){var missing=new TreeMap<>(defaults);missing.remove("setting.hud-privacy."+legacy);rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(missing),java.nio.charset.StandardCharsets.US_ASCII)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void comfortEffectUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var keys=List.of("nausea","totem-animation","weather","blindness-fog","darkness-fog","distance-fog");var options=new java.util.ArrayList<Setting<?>>();options.add(Setting.flag("damage-tilt","Tilt",true));options.add(Setting.flag("walking-bob","Bob",true));for(String key:keys)options.add(Setting.flag(key,key,false));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("camera-comfort","Comfort","Render only",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("comfort-effects")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        for(int mask=1;mask<64;mask++){
            var old=new TreeMap<>(defaults);int count=0;for(int i=0;i<6;i++)if((mask&(1<<i))!=0){old.remove("setting.camera-comfort."+keys.get(i));count++;}
            String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==count);for(var addition:review.additions())check(addition.encodedDefault().equals("b:false"));check(Arrays.equals(before,manager.snapshot()));
        }
        for(int i=2;i<8;i++)for(String invalid:List.of("i:0","b:True","b:1","n:-","d:NaN")){var bad=new TreeMap<>(defaults);bad.put("setting.camera-comfort."+options.get(i).id(),invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        for(var option:options){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)option;flag.set(!flag.value());}byte[] configured=manager.snapshot();manager.apply(before);check(Arrays.equals(before,manager.snapshot()));manager.apply(configured);check(Arrays.equals(configured,manager.snapshot()));manager.apply(before);
        for(String legacy:List.of("damage-tilt","walking-bob")){var missing=new TreeMap<>(defaults);missing.remove("setting.camera-comfort."+legacy);rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(missing),java.nio.charset.StandardCharsets.US_ASCII)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void comfortOverlayUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var keys=List.of("fire-overlay","liquid-overlay","in-wall-overlay","portal-overlay","pumpkin-overlay","powdered-snow-overlay");var options=new java.util.ArrayList<Setting<?>>();options.add(Setting.flag("damage-tilt","Tilt",true));options.add(Setting.flag("walking-bob","Bob",true));for(String key:keys)options.add(Setting.flag(key,key,false));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("camera-comfort","Comfort","Render only",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("comfort-overlays")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        for(int mask=1;mask<64;mask++){
            var old=new TreeMap<>(defaults);int count=0;for(int i=0;i<6;i++)if((mask&(1<<i))!=0){old.remove("setting.camera-comfort."+keys.get(i));count++;}
            String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==count);for(var addition:review.additions())check(addition.encodedDefault().equals("b:false"));check(Arrays.equals(before,manager.snapshot()));
        }
        for(int i=2;i<8;i++)for(String invalid:List.of("i:0","b:True","b:1","n:-","d:NaN")){var bad=new TreeMap<>(defaults);bad.put("setting.camera-comfort."+options.get(i).id(),invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        for(var option:options){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)option;flag.set(!flag.value());}byte[] configured=manager.snapshot();manager.apply(before);check(Arrays.equals(before,manager.snapshot()));manager.apply(configured);check(Arrays.equals(configured,manager.snapshot()));manager.apply(before);
        for(String legacy:List.of("damage-tilt","walking-bob")){var missing=new TreeMap<>(defaults);missing.remove("setting.camera-comfort."+legacy);rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(missing),java.nio.charset.StandardCharsets.US_ASCII)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void entityEspUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);var options=new ArrayList<Setting<?>>();
        options.add(Setting.choice("entity-filter","Filter",0,List.of("Families","Types")));options.add(new Setting<String>("entity-list","Types","",v->v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v))));
        for(String key:List.of("crystals","projectiles","vehicles","include-self","highlight-target"))options.add(Setting.flag(key,key,false));
        options.add(Setting.choice("color-mode","Color",0,List.of("Vanilla","Static","Category","Health","Distance","LBHealth")));options.add(Setting.choice("color-priority","Priority",0,List.of("None","Meteor","LB")));options.add(Setting.friendNames("friends","Friends",""));
        for(String prefix:List.of("","friend-","invisible-","hurt-","target-"))for(String channel:List.of("red","green","blue"))options.add(Setting.integer(prefix+channel,channel,255,0,255));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("player-esp","ESP","ESP",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("entity-esp")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().map(v->"setting.player-esp."+v.id()).toList();check(keys.size()==25);
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?25:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:List.of("red","friend-green","invisible-blue","hurt-red","target-blue"))for(String invalid:List.of("i:-1","i:256","d:1.0","b:true")){var bad=new TreeMap<>(defaults);bad.put("setting.player-esp."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        for(String invalid:List.of("n:minecraft:cow","r:cow","r:minecraft:cow, minecraft:pig","r:minecraft:cow,minecraft:cow","r:minecraft:cow;kill")){var bad=new TreeMap<>(defaults);bad.put("setting.player-esp.entity-list",invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        for(String key:List.of("entity-filter","color-mode","color-priority"))for(String invalid:List.of("i:-1","i:6","d:1.0")){var bad=new TreeMap<>(defaults);bad.put("setting.player-esp."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        var donor=new TreeMap<>(defaults);donor.put("setting.player-esp.entity-filter","i:1");donor.put("setting.player-esp.entity-list","r:minecraft:cow,minecraft:armor_stand");donor.put("setting.player-esp.friends","n:NovaFriend.novaOther");donor.put("setting.player-esp.color-mode","i:5");manager.apply(ProfileCodec.encode(donor));check(ProfileCodec.decode(manager.snapshot()).equals(donor) && registry.state("player-esp")==ModuleRegistry.State.DISABLED);manager.apply(before);
    }
    private static void fogUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);var options=new ArrayList<Setting<?>>();
        for(String id:List.of("fog-environment-range","fog-render-range","fog-sky-range","fog-cloud-range","fog-final-color","fog-background-color"))options.add(Setting.flag(id,id,false));
        options.add(Setting.decimal("fog-environment-near","Near",5,-16,2048));options.add(Setting.decimal("fog-environment-far","Far",40,-16,2048));
        options.add(Setting.decimal("fog-render-near","Near",230,0,1024));options.add(Setting.decimal("fog-render-far","Far",256,0,1024));
        options.add(Setting.decimal("fog-sky-end","Sky",40,0,1024));options.add(Setting.decimal("fog-cloud-end","Cloud",40,0,4096));
        for(String kind:List.of("fog-final","fog-background")){options.add(Setting.integer(kind+"-red","Red",0,0,255));options.add(Setting.integer(kind+"-green","Green",125,0,255));options.add(Setting.integer(kind+"-blue","Blue",255,0,255));options.add(Setting.integer(kind+"-alpha","Alpha",201,0,255));}
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("time-changer","Ambience","Fog",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("fog")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        for(int missing=0;missing<=options.size();missing++){
            var old=new TreeMap<>(defaults);for(int n=0;n<options.size();n++)if(n==missing||missing==options.size())old.remove("setting.time-changer."+options.get(n).id());
            String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(missing==options.size()?20:1));for(var add:review.additions())check(add.encodedDefault().equals(defaults.get(add.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(var option:options){
            String key="setting.time-changer."+option.id();var bad=new TreeMap<>(defaults);
            for(String invalid:List.of("s:arbitrary","d:NaN","d:Infinity","i:4097","d:-17.0")){bad.put(key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        }
        var reversed=new TreeMap<>(defaults);reversed.put("setting.time-changer.fog-environment-near","d:40.0");reversed.put("setting.time-changer.fog-environment-far","d:5.0");manager.apply(ProfileCodec.encode(reversed));check(ProfileCodec.decode(manager.snapshot()).equals(reversed));check(registry.state("time-changer")==ModuleRegistry.State.DISABLED);manager.apply(before);
        for(String ephemeral:List.of("fog-observed","fog-counters","fog-buffer")){var bad=new TreeMap<>(defaults);bad.put("setting.time-changer."+ephemeral,"b:false");rejects(()->manager.apply(ProfileCodec.encode(bad)));}
    }
    private static void ambienceUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=new ArrayList<Setting<?>>();options.add(Setting.integer("time","Phase",6000,0,23999));options.add(Setting.choice("clock-mode","Clock",0,List.of("Legacy","Presets","Absolute","Server")));options.add(Setting.choice("time-preset","Preset",0,List.of("No change","Dawn","Day","Noon","Dusk","Night","Midnight")));options.add(Setting.integer("absolute-time","Absolute",0,-2000000000,2000000000));
        for(String kind:List.of("sky","cloud","fog","skylight")){options.add(Setting.flag(kind+"-color",kind,false));for(String channel:List.of("red","green","blue"))options.add(Setting.integer(kind+"-"+channel,channel,0,0,255));}
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("time-changer","Time","Time",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("ambience")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().skip(1).map(v->"setting.time-changer."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?19:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:List.of("clock-mode","time-preset","sky-red","cloud-green","fog-blue","skylight-red"))for(String invalid:List.of("i:-1","i:256","d:1.0","b:true")){var bad=new TreeMap<>(defaults);bad.put("setting.time-changer."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        var signed=new TreeMap<>(defaults);signed.put("setting.time-changer.absolute-time","i:-24001");manager.apply(ProfileCodec.encode(signed));check(ProfileCodec.decode(manager.snapshot()).get("setting.time-changer.absolute-time").equals("i:-24001"));manager.apply(before);
    }
    private static void offhandUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=List.<Setting<?>>of(Setting.flag("replace-offhand","Replace",false),Setting.choice("offhand-policy","Policy",0,List.of("Legacy","Strict","Smart")),Setting.decimal("smart-health","Health",10,0,36),Setting.flag("smart-elytra","Elytra",false),Setting.flag("missing-armor","Armor",false),Setting.choice("preferred-item","Preferred",0,List.of("Keep","Golden","Enchanted","Crystal","Shield")),Setting.flag("sword-gapple","Sword",false),Setting.flag("restore-offhand","Return",false),Setting.integer("restore-delay","Wait",10,0,100));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-totem","Totem","Totem",Category.COMBAT,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("offhand")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().skip(1).map(v->"setting.auto-totem."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?8:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:List.of("offhand-policy","preferred-item","restore-delay","smart-health"))for(String invalid:List.of("i:-1","i:1001","d:NaN","b:true")){var bad=new TreeMap<>(defaults);bad.put("setting.auto-totem."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        check(defaults.get("setting.auto-totem.offhand-policy").equals("i:0"));check(defaults.get("setting.auto-totem.smart-health").equals("d:10.0"));
    }
    private static void replenishUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=List.<Setting<?>>of(Setting.flag("empty-hotbar","Hotbar",false),Setting.flag("empty-offhand","Offhand",false),Setting.flag("unstackable","Single",false),Setting.flag("same-enchantments","Enchant",true),Setting.flag("search-hotbar","Reserve",false),new Setting<String>("excluded-items","IDs","",v->v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v))),Setting.choice("reserve-order","Order",0,List.of("Largest","Smallest")),Setting.choice("timing-mode","Time",0,List.of("Ticks","Milliseconds")),Setting.integer("delay-millis","Delay",40,0,1000));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-replenish","Replenish","Replenish",Category.PLAYER,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("refill")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().skip(1).map(v->"setting.auto-replenish."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?8:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:List.of("reserve-order","timing-mode","delay-millis"))for(String invalid:List.of("i:-1","i:1001","b:true")){var bad=new TreeMap<>(defaults);bad.put("setting.auto-replenish."+key,invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        check(defaults.get("setting.auto-replenish.excluded-items").equals("r:-"));
    }
    private static void sprintUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=List.<Setting<?>>of(Setting.flag("omnidirectional","Omni",false),Setting.flag("avoid-water","Water",true),Setting.choice("sprint-model","Mode",0,List.of("Legacy","Strict","Rage","Legit","Omni")),Setting.flag("stationary","Stationary",false),Setting.flag("donor-water-stop","Water stop",true),Setting.flag("ignore-blindness","Blind",false),Setting.flag("ignore-hunger","Hunger",false),Setting.flag("ignore-collision","Collision",false),Setting.flag("stop-sneaking","Sneak",true),Setting.flag("stop-using-item","Use",true),Setting.flag("keep-sprint","Keep",false),Setting.flag("unsprint-on-hit","Hit",false));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("sprint","Sprint","Sprint",Category.MOVEMENT,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("sprint")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().skip(2).map(v->"setting.sprint."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?10:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String invalid:List.of("i:5","i:-1","d:1.0")){var changed=new TreeMap<>(defaults);changed.put("setting.sprint.sprint-model",invalid);rejects(()->manager.apply(ProfileCodec.encode(changed)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void autoToolUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=List.<Setting<?>>of(Setting.choice("selection-mode","Mode",0,List.of("Legacy","Meteor","Dynamic","Static")),Setting.integer("static-slot","Slot",1,1,9),Setting.choice("enchant-preference","Preference",1,List.of("None","Fortune","Silk")),Setting.flag("silk-touch-ender-chest","Ender",true),Setting.flag("fortune-ores-crops","Fortune",false),Setting.flag("anti-break","Protect",false),Setting.flag("ignore-durability","Ignore",false),Setting.integer("anti-break-percent","Percent",10,1,100),Setting.integer("switch-delay","Delay",0,0,100),Setting.integer("switch-back-delay","Return",20,0,100),Setting.choice("item-list-mode","Items",0,List.of("Blacklist","Whitelist")),Setting.choice("block-list-mode","Blocks",0,List.of("Blacklist","Whitelist")),new Setting<String>("item-list","IDs","",v->v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v))),new Setting<String>("block-list","Blocks","",v->v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v))),Setting.flag("silk-handler","Silk",false),Setting.choice("silk-list-mode","Silk mode",1,List.of("Blacklist","Whitelist")),new Setting<String>("silk-blocks","Silk blocks","minecraft:ender_chest, minecraft:glowstone, minecraft:sea_lantern, minecraft:turtle_egg",v->v.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(v))),Setting.flag("require-sneaking","Sneak",false),Setting.flag("not-during-combat","Combat",false),Setting.flag("consider-inventory","Inventory",false),Setting.integer("inventory-start-min-ms","Start min",50,0,1000),Setting.integer("inventory-start-max-ms","Start max",100,0,1000),Setting.integer("inventory-click-min-ms","Click min",100,0,1000),Setting.integer("inventory-click-max-ms","Click max",200,0,1000),Setting.flag("inventory-no-movement","No movement",false),Setting.flag("inventory-no-rotation","No rotation",false),Setting.flag("inventory-not-breaking","No breaking",false),Setting.flag("require-near-bed","Near bed",false),Setting.decimal("bed-distance","Distance",10,3,50));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-tool","Tool","Tool",Category.PLAYER,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("auto-tool")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().map(v->"setting.auto-tool."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?29:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        check(defaults.get("setting.auto-tool.item-list").equals("r:-"));
        var changedIds=new TreeMap<>(defaults);changedIds.put("setting.auto-tool.item-list","r:minecraft:diamond_pickaxe,minecraft:iron_pickaxe");manager.apply(ProfileCodec.encode(changedIds));check(ProfileCodec.decode(manager.snapshot()).equals(changedIds));manager.apply(before);
        for(String invalid:List.of("n:Alice","r:minecraft:stone,minecraft:stone","r:minecraft:stone/../stone,minecraft:stone/../stone")){var old=new TreeMap<>(defaults);old.put("setting.auto-tool.item-list",invalid);rejects(()->manager.apply(ProfileCodec.encode(old)));check(Arrays.equals(before,manager.snapshot()));}
        for(String invalid:List.of("i:4","i:-1","d:1.0")){var old=new TreeMap<>(defaults);old.put("setting.auto-tool.selection-mode",invalid);rejects(()->manager.apply(ProfileCodec.encode(old)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void zoomRespawnUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var settings=List.<Setting<?>>of(Setting.choice("zoom-model","Model",0,List.of("Legacy","Meteor","LiquidBounce")),Setting.decimal("meteor-factor","Factor",6,1,1000000),Setting.decimal("target-fov","FOV",30,10,150),Setting.decimal("scroll-sensitivity","Sensitivity",1,0,100),Setting.decimal("scroll-speed","Speed",2,.5,8),Setting.decimal("duration-factor","Duration",2,0,10),Setting.flag("smooth","Smooth",true),Setting.flag("scroll","Scroll",true),Setting.flag("cinematic","Cinematic",false),Setting.flag("hide-hud","HUD",false),Setting.flag("show-hands","Hands",false),Setting.choice("easing","Easing",1,List.of("Linear","In","Out","InOut","ExpIn","ExpOut","None")));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("zoom","Zoom","Zoom",Category.VISUAL,settings);}});
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-respawn","Respawn","Respawn",Category.PLAYER,List.of(Setting.flag("instant-screen","Instant",false)));}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("zoom-respawn")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        var keys=new ArrayList<String>();for(var option:settings)keys.add("setting.zoom."+option.id());keys.add("setting.auto-respawn.instant-screen");
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));
            var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);
            check(review.additions().size()==(i==keys.size()?13:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String invalid:List.of("i:3","i:-1","d:1.0")){var old=new TreeMap<>(defaults);old.put("setting.zoom.zoom-model",invalid);rejects(()->manager.apply(ProfileCodec.encode(old)));check(Arrays.equals(before,manager.snapshot()));}
    }
    private static void freecamContinuationUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=new ArrayList<Setting<?>>();
        for(String key:List.of("stay-sneaking","static-view","exit-teleport","exit-requested-move","interpolate-rotation","middle-click-camera-jump"))options.add(Setting.flag(key,key,false));
        options.add(Setting.decimal("camera-jump-range","Range",64,1,128));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("freecam","Freecam","Camera",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("freecam-continuation")));byte[] before=manager.snapshot();var defaults=ProfileCodec.decode(before);
        for(int missing=0;missing<=options.size();missing++){
            var old=new TreeMap<>(defaults);for(int i=0;i<options.size();i++)if(i==missing||missing==options.size())old.remove("setting.freecam."+options.get(i).id());
            String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);
            check(review.additions().size()==(missing==options.size()?7:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String invalid:List.of("d:0.0","d:129.0","d:NaN","i:64","b:true")){var bad=new TreeMap<>(defaults);bad.put("setting.freecam.camera-jump-range",invalid);rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));}
        var all=new TreeMap<>(defaults);for(var option:options)if(option.value() instanceof Boolean)all.put("setting.freecam."+option.id(),"b:true");all.put("setting.freecam.camera-jump-range","d:128.0");manager.apply(ProfileCodec.encode(all));check(registry.state("freecam")==ModuleRegistry.State.DISABLED);manager.apply(before);
        for(String transientKey:List.of("entry-sneaking","previous-yaw","camera-position","teleport-exits")){var bad=new TreeMap<>(defaults);bad.put("setting.freecam."+transientKey,"b:true");rejects(()->manager.apply(ProfileCodec.encode(bad)));}
    }
    private static void freecamExpansionUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var options=List.<Setting<?>>of(Setting.choice("motion-model","Model",0,List.of("Donut","Meteor","LB")),Setting.decimal("scroll-sensitivity","Scroll",0,0,2),Setting.flag("exit-damage","Damage",false),Setting.flag("exit-move","Move",false),Setting.flag("exit-liquid","Liquid",false),Setting.flag("show-hands","Hands",false),Setting.flag("terrain-through-walls","Terrain",true),Setting.flag("reload-terrain","Reload",false));
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("freecam","Freecam","Camera",Category.VISUAL,options);}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("freecam-expansion")));var before=manager.snapshot();var defaults=ProfileCodec.decode(before);var keys=options.stream().map(v->"setting.freecam."+v.id()).toList();
        for(int i=0;i<=keys.size();i++){
            var old=new TreeMap<>(defaults);if(i==keys.size())keys.forEach(old::remove);else old.remove(keys.get(i));var text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));var review=manager.prepareUpgrade(text);check(review.additions().size()==(i==keys.size()?8:1));for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(before,manager.snapshot()));
        }
        for(String key:List.of("motion-model","scroll-sensitivity","exit-damage","exit-move","exit-liquid","show-hands","terrain-through-walls","reload-terrain"))for(String invalid:List.of("i:-1","i:3","d:NaN","d:3.0","b:1","i:0")){
            var bad=new TreeMap<>(defaults);bad.put("setting.freecam."+key,invalid);if(key.equals("motion-model")&&invalid.equals("i:0"))continue;
            rejects(()->manager.apply(ProfileCodec.encode(bad)));check(Arrays.equals(before,manager.snapshot()));
        }
        var donor=new TreeMap<>(defaults);donor.put("setting.freecam.motion-model","i:2");donor.put("setting.freecam.scroll-sensitivity","d:2.0");for(String key:keys)if(defaults.get(key).startsWith("b:"))donor.put(key,"b:true");manager.apply(ProfileCodec.encode(donor));check(registry.state("freecam")==ModuleRegistry.State.DISABLED && ProfileCodec.decode(manager.snapshot()).equals(donor));manager.apply(before);
        var extra=new TreeMap<>(defaults);extra.put("setting.freecam.session-speed","d:1.25");rejects(()->manager.apply(ProfileCodec.encode(extra)));check(Arrays.equals(before,manager.snapshot()));
    }
    private static void freecamUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);
        var speed=Setting.decimal("speed","Speed",1,.1,5);var boost=Setting.decimal("boost","Boost",3,1,10);
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("freecam","Freecam","Camera",Category.VISUAL,List.of(speed,boost));}});
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("freecam")));var before=manager.snapshot();var old=new TreeMap<>(ProfileCodec.decode(before));old.remove("favorite.freecam");old.remove("setting.freecam.speed");old.remove("setting.freecam.boost");String legacy=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->manager.prepareImport(legacy));
        speed.set(5d);boost.set(10d);var current=manager.snapshot();var review=manager.prepareUpgrade(legacy);check(review.additions().size()==3 && Arrays.equals(current,manager.snapshot()));manager.writeTransfer("freecam-upgrade",review);check(Arrays.equals(current,manager.snapshot()) && registry.state("freecam")==ModuleRegistry.State.DISABLED);
        var saved=ProfileCodec.decode(manager.exportText("freecam-upgrade").getBytes(java.nio.charset.StandardCharsets.US_ASCII));check(saved.get("favorite.freecam").equals("b:false") && saved.get("setting.freecam.speed").equals("d:1.0") && saved.get("setting.freecam.boost").equals("d:3.0"));
    }
    private static void survivalModuleUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);String[] ids={"armor-condition","air-supply","effect-timers","heading-hud","recovery-position","attack-cooldown"};String[] options={"warning-percent","bubbles","rows","vector","horizontal","threshold-percent"};
        for(int i=0;i<ids.length;i++){final int index=i;registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(ids[index],ids[index],"Original item module",Category.UTILITY,List.of(index==0||index==2||index==5?Setting.integer(options[index],"Number",index==0?10:index==2?4:100,index==2?1:0,index==2?6:100):Setting.flag(options[index],"Option",index==1||index==4),Setting.decimal("hud-x","X",50,0,100),Setting.decimal("hud-y","Y",50,0,100)));}});}
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("survival-modules")));byte[] before=manager.snapshot();var old=new TreeMap<>(ProfileCodec.decode(before));for(String id:ids)old.keySet().removeIf(k->k.equals("favorite."+id)||k.startsWith("setting."+id+"."));String legacy=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        rejects(()->manager.prepareImport(legacy));var review=manager.prepareUpgrade(legacy);check(review.additions().size()==24 && Arrays.equals(before,manager.snapshot()) && manager.list().isEmpty());
        check(review.additions().stream().filter(a->a.key().startsWith("favorite.")).allMatch(a->a.encodedDefault().equals("b:false")));manager.writeTransfer("survival-upgrade",review);check(manager.list().contains("survival-upgrade") && Arrays.equals(before,manager.snapshot()));
        for(String id:ids)check(registry.state(id)==ModuleRegistry.State.DISABLED);
        var all=ProfileCodec.decode(before);for(String id:ids){var partial=new TreeMap<>(all);partial.remove("favorite."+id);var r=manager.prepareUpgrade(new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII));check(r.additions().size()==1);}
    }
    private static void itemModuleUpgrade(Path root)throws Exception{
        var registry=new ModuleRegistry();var timers=new ProgressTimerModule();registry.register(timers);String[] ids={"food-info","enchantment-hud","container-summary","ammo-reserve","item-use-hud","chunk-position"};String[] options={"saturation","rows","show-types","offhand","remaining","region"};
        for(int i=0;i<ids.length;i++){final int index=i;registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(ids[index],ids[index],"Original item module",Category.UTILITY,List.of(index==1?Setting.integer(options[index],"Rows",3,1,6):Setting.flag(options[index],"Option",index==0||index==3||index==4),Setting.decimal("hud-x","X",50,0,100),Setting.decimal("hud-y","Y",50,0,100)));}});}
        var manager=new ProfileManager(registry,timers,new RevisionSet<>(),new ProfileStore(root.resolve("item-modules")));byte[] before=manager.snapshot();var old=new TreeMap<>(ProfileCodec.decode(before));for(String id:ids)old.keySet().removeIf(k->k.equals("favorite."+id)||k.startsWith("setting."+id+"."));String legacy=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        rejects(()->manager.prepareImport(legacy));var review=manager.prepareUpgrade(legacy);check(review.additions().size()==24 && Arrays.equals(before,manager.snapshot()) && manager.list().isEmpty());
        check(review.additions().stream().filter(a->a.key().startsWith("favorite.")).allMatch(a->a.encodedDefault().equals("b:false")));manager.writeTransfer("item-upgrade",review);check(manager.list().contains("item-upgrade") && Arrays.equals(before,manager.snapshot()));
        for(String id:ids)check(registry.state(id)==ModuleRegistry.State.DISABLED);
        var all=ProfileCodec.decode(before);for(String id:ids){var partial=new TreeMap<>(all);partial.remove("favorite."+id);var r=manager.prepareUpgrade(new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII));check(r.additions().size()==1);}
    }
    private static byte[] changed(byte[] source,String key,String value){var map=new HashMap<>(ProfileCodec.decode(source));map.put(key,value);return ProfileCodec.encode(map);}
    private static void fileReviewsAndComparisons(Path temp)throws Exception{
        var root=temp.resolve("file-reviews");var f=new Fixture(root);var m=f.manager;byte[] initial=m.snapshot();
        var save=m.prepareSave("alpha");check(!save.replacing() && !save.deleting() && save.previousBytes()==0 && save.nextBytes()==initial.length && m.list().isEmpty());
        check(m.commitFileReview(save) && !m.commitFileReview(save) && Arrays.equals(initial,Files.readAllBytes(root.resolve("alpha.nova-profile"))));
        f.flag.set(true);f.count.set(7);m.save("beta",false);byte[] live=m.snapshot();
        var compare=m.compareSaved("alpha","beta");check(compare.differences().size()==2 && compare.left().equals("alpha") && compare.right().equals("beta"));
        check(compare.differences().get(0).key().equals("setting.example.count") && compare.differences().get(0).before().equals("i:3") && compare.differences().get(0).after().equals("i:7"));
        try{compare.differences().clear();throw new AssertionError("Mutable comparison");}catch(UnsupportedOperationException expected){checks++;}
        check(m.compareSaved("alpha","alpha").differences().isEmpty());f.count.set(8);m.save("beta",true);check(compare.differences().get(0).after().equals("i:7"));
        var rewrite=m.prepareSave("alpha");check(rewrite.replacing() && rewrite.differences().size()==2 && !rewrite.deleting());f.count.set(9);f.count.set(8);check(!rewrite.current() && !m.commitFileReview(rewrite) && Arrays.equals(initial,Files.readAllBytes(root.resolve("alpha.nova-profile"))));
        rewrite=m.prepareSave("alpha");check(m.commitFileReview(rewrite) && Arrays.equals(m.snapshot(),Files.readAllBytes(root.resolve("alpha.nova-profile"))));
        var changedFile=m.prepareDelete("alpha");Files.setLastModifiedTime(root.resolve("alpha.nova-profile"),java.nio.file.attribute.FileTime.fromMillis(1000));rejects(()->m.commitFileReview(changedFile));check(Files.exists(root.resolve("alpha.nova-profile")) && !m.commitFileReview(changedFile));
        var identity=m.prepareDelete("alpha");Files.write(root.resolve("replacement"),m.snapshot());Files.move(root.resolve("replacement"),root.resolve("alpha.nova-profile"),StandardCopyOption.REPLACE_EXISTING);rejects(()->m.commitFileReview(identity));check(Files.exists(root.resolve("alpha.nova-profile")));
        var absent=m.prepareSave("new");m.save("new",false);rejects(()->m.commitFileReview(absent));check(Arrays.equals(m.snapshot(),Files.readAllBytes(root.resolve("new.nova-profile"))));
        var removed=m.prepareDelete("new");m.delete("new");rejects(()->m.commitFileReview(removed));rejects(()->m.prepareDelete("missing"));
        m.save("locked",false);var locked=m.prepareDelete("locked");try(var channel=FileChannel.open(root.resolve(".writer-lock"),StandardOpenOption.WRITE);var lock=channel.lock()){rejects(()->m.commitFileReview(locked));}check(m.list().contains("locked") && !m.commitFileReview(locked));
        Files.writeString(root.resolve("corrupt.nova-profile"),"not a Nova profile");rejects(()->m.compareSaved("alpha","corrupt"));check(m.prepareDelete("corrupt").previousBytes()==18);
        var corrupt=m.prepareDelete("corrupt");check(m.commitFileReview(corrupt) && !Files.exists(root.resolve("corrupt.nova-profile")));
        Files.writeString(root.resolve("corrupt.nova-profile"),"bad");var replaceCorrupt=m.prepareSave("corrupt");check(replaceCorrupt.replacing() && replaceCorrupt.differences().isEmpty() && m.commitFileReview(replaceCorrupt));check(m.compareSaved("corrupt","alpha").differences().isEmpty());
        var foreign=m.prepareDelete("corrupt");rejects(()->new Fixture(temp.resolve("foreign-file")).manager.commitFileReview(foreign));check(foreign.current());
        var error=new AtomicReference<Throwable>();var worker=new Thread(()->{try{m.commitFileReview(foreign);}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException && foreign.current());
        var world=m.prepareDelete("corrupt");m.invalidateLoadReviews();check(!m.commitFileReview(world));
        var link=m.prepareDelete("corrupt");Files.delete(root.resolve("corrupt.nova-profile"));Files.createSymbolicLink(root.resolve("corrupt.nova-profile"),root.resolve("alpha.nova-profile"));rejects(()->m.commitFileReview(link));check(Arrays.equals(m.snapshot(),Files.readAllBytes(root.resolve("alpha.nova-profile"))));Files.delete(root.resolve("corrupt.nova-profile"));
        f.registry.enable("progress-timers");f.timers.start(0);long remaining=f.timers.timers().remainingMillis(0);byte[] before=m.snapshot();var running=m.prepareSave("running");check(m.commitFileReview(running) && Arrays.equals(before,m.snapshot()) && f.timers.timers().running(0) && f.registry.state("progress-timers")==ModuleRegistry.State.ENABLED && f.timers.timers().remainingMillis(0)<=remaining);f.timers.timers().pauseAll();f.registry.disable("progress-timers");
        var store=new ProfileStore(root);var token=store.capture("alpha");rejects(()->new ProfileStore(root).commit(token,null));rejects(()->store.commit(token,"bad".getBytes(java.nio.charset.StandardCharsets.US_ASCII)));check(Files.exists(root.resolve("alpha.nova-profile")));
        var fullRoot=temp.resolve("captured-full");var full=new ProfileStore(fullRoot);for(int i=0;i<32;i++)full.save("p"+i,initial,false);var fullPlan=full.capture("overflow");rejects(()->full.commit(fullPlan,initial));check(full.list().size()==32);full.commit(full.capture("p0"),initial);check(full.list().size()==32);
        Files.write(root.resolve("huge.nova-profile"),new byte[ProfileCodec.MAX_BYTES+1]);rejects(()->m.prepareDelete("huge"));check(Files.size(root.resolve("huge.nova-profile"))==ProfileCodec.MAX_BYTES+1);
        rejects(()->m.prepareSave("../escape"));rejects(()->m.compareSaved("alpha","missing"));check(!Files.exists(temp.resolve("escape.nova-profile")));
    }
    private static void loadReviews(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("load-reviews"));var m=f.manager;byte[] target=m.snapshot();m.save("target",false);
        f.count.set(9);f.flag.set(true);f.favorites.add("example");byte[] before=m.snapshot();
        var review=m.prepareLoad("target");check(review.current() && Arrays.equals(before,m.snapshot()) && review.differences().size()==3);
        check(review.differences().stream().map(ProfileManager.Difference::key).toList().equals(List.of("favorite.example","setting.example.count","setting.example.flag")));
        try{review.differences().clear();throw new AssertionError("Mutable differences");}catch(UnsupportedOperationException expected){checks++;}rejects(()->new Fixture(temp.resolve("other-load")).manager.applyReview(review));
        f.count.set(8);f.count.set(9);check(!review.current() && !m.applyReview(review));f.count.set(8);check(!review.current() && !m.applyReview(review) && f.count.value()==8);f.count.set(9);check(!m.applyReview(review));
        var captured=m.prepareLoad("target");Files.write(temp.resolve("load-reviews/target.nova-profile"),before);
        check(captured.current() && m.applyReview(captured) && Arrays.equals(target,m.snapshot()) && !m.applyReview(captured));
        f.count.set(6);var busy=m.prepareLoad("target");f.registry.enable("example");check(!m.canApply());check(!m.applyReview(busy));check(f.count.value()==6 && f.registry.state("example")==ModuleRegistry.State.ENABLED);
        var busyAtCapture=m.prepareLoad("target");check(busyAtCapture.current());rejects(()->m.applyReview(busyAtCapture));check(!busyAtCapture.current() && f.count.value()==6);
        f.registry.disable("example");check(!m.applyReview(busy));m.save("timer-target",false);
        var aba=m.prepareLoad("timer-target");f.favorites.add("example");f.favorites.remove("example");check(!aba.current());
        var lifecycle=m.prepareLoad("timer-target");f.registry.enable("example");f.registry.disable("example");check(!lifecycle.current());
        var world=m.prepareLoad("timer-target");m.invalidateLoadReviews();check(!world.current());
        var timers=m.prepareLoad("timer-target");f.timers.timers().start(0);check(!m.canApply());check(!m.applyReview(timers));check(f.timers.timers().running(0));var runningAtCapture=m.prepareLoad("timer-target");rejects(()->m.applyReview(runningAtCapture));check(f.timers.timers().running(0));f.timers.timers().pauseAll();
        var reset=m.prepareLoad("timer-target");check(reset.differences().isEmpty() && m.canApply() && m.applyReview(reset));check(f.timers.timers().remainingMillis(0)==f.timers.timers().durationSeconds(0)*1000L);
        var wrongThread=m.prepareLoad("timer-target");var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{m.applyReview(wrongThread);}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException && wrongThread.current());
        Files.writeString(temp.resolve("load-reviews/bad.nova-profile"),"{}");rejects(()->m.prepareLoad("bad"));check(f.count.value()==6);
    }
    private static void transfers(Path temp)throws Exception{
        var fixture=new Fixture(temp.resolve("transfers"));var manager=fixture.manager;
        byte[] initial=manager.snapshot();String text=new String(initial,java.nio.charset.StandardCharsets.US_ASCII);
        var staged=manager.prepareImport(text);
        check(staged.size()==initial.length && staged.entries()==ProfileCodec.decode(initial).size());
        check(!Files.exists(temp.resolve("transfers")) && Arrays.equals(initial,manager.snapshot()));
        for(String invalid:List.of("", "{}",text+"é",text+"\ud800",text.replace("\n","\r\n"),"x".repeat(65537),"unknown-nova-profile\t9\n"))rejects(()->manager.prepareImport(invalid));
        rejects(()->manager.prepareImport(null));
        rejects(()->manager.prepareImport(new String(changed(initial,"setting.example.count","i:99"),java.nio.charset.StandardCharsets.US_ASCII)));
        rejects(()->manager.prepareImport(new String(changed(initial,"module.example.enabled","b:true"),java.nio.charset.StandardCharsets.US_ASCII)));
        rejects(()->manager.writeTransfer("../outside",staged));check(!Files.exists(temp.resolve("transfers")));
        manager.writeTransfer("imported",staged);check(Arrays.equals(initial,Files.readAllBytes(temp.resolve("transfers/imported.nova-profile"))));
        check(manager.exportText("imported").equals(text));check(Arrays.equals(initial,manager.snapshot()));
        var copy=manager.prepareCopy("imported");fixture.flag.set(true);manager.save("imported",true);
        manager.writeTransfer("copy",copy);check(manager.exportText("copy").equals(text));check(fixture.flag.value()); // captured source, not a later file revision
        rejects(()->manager.writeTransfer("copy",staged));check(manager.exportText("copy").equals(text));
        var late=manager.prepareCopy("copy");manager.save("late",false);String oldLate=manager.exportText("late");rejects(()->manager.writeTransfer("late",late));check(manager.exportText("late").equals(oldLate));
        fixture.registry.enable("progress-timers");fixture.timers.start(0);long remaining=fixture.timers.timers().remainingMillis(0);
        manager.writeTransfer("running",manager.prepareImport(text));manager.exportText("running");manager.writeTransfer("running-copy",manager.prepareCopy("copy"));
        check(fixture.timers.active() && fixture.timers.timers().running(0) && fixture.timers.timers().durationSeconds(0)==3600 && fixture.timers.timers().remainingMillis(0)<=remaining && fixture.flag.value());
        fixture.registry.disable("progress-timers");
        var other=new Fixture(temp.resolve("other-layout"));other.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("other","Other","Other",Category.UTILITY,List.of());}});
        rejects(()->other.manager.writeTransfer("wrong-layout",staged));check(!Files.exists(temp.resolve("other-layout")));
        Files.writeString(temp.resolve("transfers/bad.nova-profile"),"{}");rejects(()->manager.exportText("bad"));rejects(()->manager.prepareCopy("bad"));
        Files.createSymbolicLink(temp.resolve("transfers/link.nova-profile"),temp.resolve("transfers/copy.nova-profile"));rejects(()->manager.writeTransfer("link",staged));rejects(()->manager.exportText("link"));
        Files.delete(temp.resolve("transfers/link.nova-profile"));Files.delete(temp.resolve("transfers/bad.nova-profile"));
        for(int i=manager.list().size();i<32;i++)manager.writeTransfer("filler-"+i,staged);
        check(manager.list().size()==32);rejects(()->manager.writeTransfer("full",staged));check(manager.list().size()==32);
        var failure=new AtomicReference<Throwable>();var thread=new Thread(()->{try{manager.prepareCopy("copy");}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
        failure.set(null);var writer=new Thread(()->{try{manager.writeTransfer("wrong-thread",staged);}catch(Throwable error){failure.set(error);}});writer.start();writer.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void upgrades(Path temp)throws Exception{
        var fixture=new Fixture(temp.resolve("profile-upgrades"));var manager=fixture.manager;
        var hud=Setting.flag("hud","HUD",true);var x=Setting.decimal("x-percent","X",100,0,100);var y=Setting.decimal("y-percent","Y",0,0,100);
        var rows=Setting.integer("hud-rows","Rows",4,1,6);var direction=Setting.flag("direction","Direction",true);var coords=Setting.flag("coordinates","Coords",false);var range=Setting.decimal("range","Range",64,1,128);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("sound-detector","Sound","Sound",Category.WORLD,List.of(hud,x,y,rows,direction,coords,range));}});
        var budding=Setting.flag("budding","Budding",true);var clusters=Setting.flag("clusters","Clusters",true);var buds=Setting.flag("buds","Buds",false);var outlines=Setting.flag("outlines","Outlines",true);var storage=Setting.flag("storage","Storage",false);var ores=Setting.flag("ores","Ores",false);var spawners=Setting.flag("spawners","Spawners",false);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("amethyst-scanner","Amethyst","Amethyst",Category.UTILITY,List.of(budding,clusters,buds,outlines,storage,ores,spawners));}});
        var creative=Setting.flag("creative","Creative",false);var focused=Setting.flag("only-focused","Focused",true);var death=Setting.flag("death-waypoint","Death",false);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-tool","Tool","Tool",Category.PLAYER,List.of(creative));}});
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-respawn","Respawn","Respawn",Category.PLAYER,List.of(focused,death));}});
        var chat=Setting.flag("chat","Chat",true);var boss=Setting.flag("boss-bars","Boss",true);var messages=Setting.flag("messages","Messages",true);var nova=Setting.flag("nova-hud","Nova",true);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("hud-privacy","Privacy","Rendering only",Category.VISUAL,List.of(chat,boss,messages,nova));}});
        var emptyHotbar=Setting.flag("empty-hotbar","Empty",false);var offhand=Setting.flag("offhand-stacks","Offhand",false);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-replenish","Refill","Refill",Category.PLAYER,List.of(emptyHotbar,offhand));}});
        var survival=Setting.flag("survival-status","Survival",false);var lowFood=Setting.integer("low-food-warning","Food",0,0,20);
        var zoomMillis=Setting.integer("transition-millis","Zoom ms",0,0,1000);var equipment=Setting.flag("equipment-durability","Equipment",false);var equipmentWarning=Setting.integer("equipment-warning-percent","Warning",10,0,100);var fuseFirst=Setting.flag("fuse-first","Fuse first",false);var fuseWarning=Setting.integer("warning-ticks","Ticks",0,0,2000);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("zoom","Zoom","Zoom",Category.VISUAL,List.of(zoomMillis));}});
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("status-hud","Status","Status",Category.VISUAL,List.of(equipment,equipmentWarning,survival,lowFood));}});
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("tnt-timer","TNT","TNT",Category.VISUAL,List.of(fuseFirst,fuseWarning));}});
        var targetBlock=Setting.flag("target-block","Target",false);var extrema=Setting.flag("light-extrema","Extrema",false);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("world-info","Info","Info",Category.VISUAL,List.of(targetBlock,extrema));}});
        var defaults=ProfileCodec.decode(manager.snapshot());
        var optional=new java.util.TreeSet<String>();for(String key:defaults.keySet())if(key.startsWith("setting.sound-detector.") && !key.endsWith(".range") || key.startsWith("setting.amethyst-scanner.") || key.equals("setting.auto-tool.creative") || key.equals("setting.auto-respawn.only-focused") || key.equals("setting.auto-respawn.death-waypoint") || key.startsWith("setting.hud-privacy.") || key.startsWith("setting.auto-replenish.") || key.startsWith("setting.zoom.") || key.startsWith("setting.status-hud.") || key.startsWith("setting.tnt-timer.") || key.startsWith("setting.world-info.") || Set.of("setting.progress-timers.hud-scale","setting.progress-timers.hud-palette","setting.progress-timers.hud-opacity").contains(key))optional.add(key);
        check(optional.size()==34);
        fixture.timers.milestones().setScalePercent(180);fixture.timers.milestones().setPalette(2);fixture.timers.milestones().setOpacityPercent(30);
        targetBlock.set(true);extrema.set(true);survival.set(true);lowFood.set(10);
        zoomMillis.set(500);equipment.set(true);equipmentWarning.set(50);fuseFirst.set(true);fuseWarning.set(200);
        death.set(true);emptyHotbar.set(true);offhand.set(true);storage.set(true);ores.set(true);spawners.set(true);hud.set(false);x.set(12d);rows.set(6);buds.set(true);focused.set(false);chat.set(false);boss.set(false);messages.set(false);nova.set(false);fixture.flag.set(true);var current=manager.snapshot();
        check(hud.initialValue() && x.initialValue()==100 && rows.initialValue()==4 && !buds.initialValue() && focused.initialValue());
        check(!hud.value() && x.value()==12 && rows.value()==6 && buds.value() && !focused.value());
        for(String key:optional){
            var old=new java.util.TreeMap<>(defaults);old.remove(key);String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.prepareImport(text));rejects(()->manager.apply(ProfileCodec.encode(old)));
            var staged=manager.prepareUpgrade(text);check(staged.additions().equals(List.of(new ProfileManager.Addition(key,defaults.get(key)))));
            check(Arrays.equals(current,manager.snapshot()) && !Files.exists(temp.resolve("profile-upgrades")));
        }
        var styleKeys=List.of("setting.progress-timers.hud-scale","setting.progress-timers.hud-palette","setting.progress-timers.hud-opacity");
        for(int mask=1;mask<8;mask++){
            var legacy=new TreeMap<>(defaults);for(int n=0;n<3;n++)if((mask&(1<<n))!=0)legacy.remove(styleKeys.get(n));
            byte[] encoded=ProfileCodec.encode(legacy);rejects(()->manager.apply(encoded));rejects(()->manager.prepareImport(new String(encoded,java.nio.charset.StandardCharsets.US_ASCII)));
            var review=manager.prepareUpgrade(new String(encoded,java.nio.charset.StandardCharsets.US_ASCII));check(review.additions().size()==Integer.bitCount(mask));
            for(var addition:review.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));
            check(Arrays.equals(current,manager.snapshot()));
        }
        for(int n=0;n<3;n++)for(String bad:List.of("i:-1",n==0?"i:201":n==1?"i:3":"i:101","d:100.0","b:true")){
            var invalid=new TreeMap<>(defaults);invalid.put(styleKeys.get(n),bad);byte[] encoded=ProfileCodec.encode(invalid);
            rejects(()->manager.apply(encoded));rejects(()->manager.prepareImport(new String(encoded,java.nio.charset.StandardCharsets.US_ASCII)));check(Arrays.equals(current,manager.snapshot()));
            invalid.remove("setting.world-info.target-block");rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(invalid),java.nio.charset.StandardCharsets.US_ASCII)));
        }
        manager.save("appearance",false);fixture.timers.milestones().setScalePercent(50);fixture.timers.milestones().setPalette(0);fixture.timers.milestones().setOpacityPercent(0);
        manager.load("appearance");check(Arrays.equals(current,manager.snapshot()) && fixture.timers.milestones().appearance().equals(new ProgressStyle.Style(180,2,30)));
        check(!fixture.timers.active() && !fixture.timers.timers().running(0));
        // Every nonempty combination of the three new scanner additions remains
        // explicit; current true selectors must never become compatibility defaults.
        var scannerKeys=List.of("setting.amethyst-scanner.storage","setting.amethyst-scanner.ores","setting.amethyst-scanner.spawners");
        for(int mask=1;mask<8;mask++){
            var legacy=new java.util.TreeMap<>(defaults);for(int i=0;i<3;i++)if((mask&(1<<i))!=0)legacy.remove(scannerKeys.get(i));
            String text=new String(ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.apply(ProfileCodec.encode(legacy)));var upgrade=manager.prepareUpgrade(text);
            check(upgrade.additions().size()==Integer.bitCount(mask) && upgrade.additions().stream().allMatch(a->a.encodedDefault().equals("b:false")));
            check(Arrays.equals(current,manager.snapshot()));
        }
        var refillKeys=List.of("setting.auto-replenish.empty-hotbar","setting.auto-replenish.offhand-stacks");
        for(int mask=1;mask<4;mask++){
            var legacy=new java.util.TreeMap<>(defaults);for(int i=0;i<2;i++)if((mask&(1<<i))!=0)legacy.remove(refillKeys.get(i));
            String text=new String(ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);
            rejects(()->manager.apply(ProfileCodec.encode(legacy)));var upgrade=manager.prepareUpgrade(text);
            check(upgrade.additions().size()==Integer.bitCount(mask) && upgrade.additions().stream().allMatch(a->a.encodedDefault().equals("b:false")));
            check(Arrays.equals(current,manager.snapshot()));
        }
        var displayKeys=List.of("setting.zoom.transition-millis","setting.status-hud.equipment-durability","setting.status-hud.equipment-warning-percent","setting.tnt-timer.fuse-first","setting.tnt-timer.warning-ticks");
        for(int mask=1;mask<32;mask++){
            var legacy=new java.util.TreeMap<>(defaults);for(int i=0;i<5;i++)if((mask&(1<<i))!=0)legacy.remove(displayKeys.get(i));
            rejects(()->manager.apply(ProfileCodec.encode(legacy)));var upgraded=manager.prepareUpgrade(new String(ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII));
            check(upgraded.additions().size()==Integer.bitCount(mask));for(var addition:upgraded.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(current,manager.snapshot()));
        }
        var diagnostics=List.of("setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning");
        for(int mask=1;mask<16;mask++){
            var legacy=new java.util.TreeMap<>(defaults);for(int i=0;i<4;i++)if((mask&(1<<i))!=0)legacy.remove(diagnostics.get(i));rejects(()->manager.apply(ProfileCodec.encode(legacy)));
            var upgraded=manager.prepareUpgrade(new String(ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII));check(upgraded.additions().size()==Integer.bitCount(mask));for(var addition:upgraded.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));check(Arrays.equals(current,manager.snapshot()));
        }
        var old=new java.util.TreeMap<>(defaults);optional.forEach(old::remove);old.put("setting.example.count","i:9");old.put("favorite.auto-tool","b:true");
        String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);var staged=manager.prepareUpgrade(text);
        check(staged.additions().size()==34);
        try{staged.additions().clear();throw new AssertionError("Mutable additions");}catch(UnsupportedOperationException expectedImmutable){checks++;}
        check(Arrays.equals(current,manager.snapshot()));
        manager.writeTransfer("upgraded",staged);var expected=new java.util.TreeMap<>(old);for(var addition:staged.additions())expected.put(addition.key(),addition.encodedDefault());
        check(manager.exportText("upgraded").equals(new String(ProfileCodec.encode(expected),java.nio.charset.StandardCharsets.US_ASCII)));
        check(Arrays.equals(current,manager.snapshot()));rejects(()->manager.writeTransfer("upgraded",staged));
        Files.write(temp.resolve("profile-upgrades/old.nova-profile"),ProfileCodec.encode(old));var copy=manager.prepareSavedUpgrade("old");
        manager.writeTransfer("from-file",copy);check(Files.readString(temp.resolve("profile-upgrades/old.nova-profile")).equals(text));
        check(manager.exportText("from-file").equals(manager.exportText("upgraded")));
        rejects(()->manager.prepareUpgrade(manager.exportText("upgraded")));rejects(()->manager.prepareCopy("old"));
        for(String key:List.of("timer.duration-a","favorite.auto-tool","setting.example.flag","setting.sound-detector.range")){
            var invalid=new java.util.TreeMap<>(old);invalid.remove(key);rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(invalid),java.nio.charset.StandardCharsets.US_ASCII)));
        }
        for(String key:List.of("module.auto-tool.enabled","account.token","setting.unknown.anything")){
            var invalid=new java.util.TreeMap<>(old);invalid.put(key,"b:true");rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(invalid),java.nio.charset.StandardCharsets.US_ASCII)));
        }
        var invalidValue=new java.util.TreeMap<>(old);invalidValue.put("setting.example.count","i:99");rejects(()->manager.prepareUpgrade(new String(ProfileCodec.encode(invalidValue),java.nio.charset.StandardCharsets.US_ASCII)));
        rejects(()->manager.prepareUpgrade(null));rejects(()->manager.prepareUpgrade("{}"));rejects(()->manager.prepareUpgrade(text+"é"));rejects(()->manager.prepareSavedUpgrade("../old"));
        fixture.registry.enable("progress-timers");fixture.timers.start(0);long remaining=fixture.timers.timers().remainingMillis(0);
        manager.writeTransfer("active-copy",manager.prepareUpgrade(text));check(fixture.timers.active() && fixture.timers.timers().running(0) && fixture.timers.timers().remainingMillis(0)<=remaining && Arrays.equals(current,manager.snapshot()));
        fixture.registry.disable("progress-timers");
        var failure=new AtomicReference<Throwable>();var thread=new Thread(()->{try{manager.prepareUpgrade(text);}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void utilityProfiles(Path temp)throws Exception{
        var fixture=new Fixture(temp.resolve("utility-profiles"));byte[] previous=fixture.manager.snapshot();
        var creative=Setting.flag("creative","Creative",false);var focused=Setting.flag("only-focused","Focus",true);
        var delay=Setting.decimal("delay-ticks","Delay",20,0,200);var minimum=Setting.decimal("minimum-durability","Durability",10,0,100);var restore=Setting.flag("switch-back","Restore",true);
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-tool","Auto Tool","Tool",Category.PLAYER,List.of(creative,minimum,restore));}});
        fixture.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-respawn","Auto Respawn","Respawn",Category.PLAYER,List.of(focused,delay));}});
        byte[] defaults=fixture.manager.snapshot();rejects(()->fixture.manager.apply(previous));check(Arrays.equals(defaults,fixture.manager.snapshot()));
        creative.set(true);focused.set(false);delay.set(40d);minimum.set(25d);restore.set(false);byte[] wanted=fixture.manager.snapshot();fixture.manager.save("utilities",false);
        creative.reset();focused.reset();delay.reset();minimum.reset();restore.reset();fixture.manager.load("utilities");check(Arrays.equals(wanted,fixture.manager.snapshot()));
        check(fixture.registry.state("auto-tool")==ModuleRegistry.State.DISABLED && fixture.registry.state("auto-respawn")==ModuleRegistry.State.DISABLED);
        var gate=new dev.unknownnova.core.features.combined.FeatureRules.RespawnGate();gate.tick(new Object(),new Object(),true,true,0);
        var lease=new dev.unknownnova.core.features.combined.FeatureRules.ToolLease();lease.selected(0,3);check(Arrays.equals(wanted,fixture.manager.snapshot()));
    }
    private static void adventureModuleUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("adventure-modules"));byte[] legacy=f.manager.snapshot();var defaults=new TreeMap<String,String>();
        var options=new LinkedHashMap<String,List<Setting<?>>>();
        options.put("item-counter",List.of(Setting.integer("item-index","Item",0,0,5),Setting.flag("include-offhand","Offhand",true)));
        options.put("experience-hud",List.of(Setting.flag("approximate-points","Points",false)));options.put("weather-hud",List.of());
        options.put("mount-hud",List.of(Setting.flag("motion","Motion",true)));options.put("bow-charge",List.of(Setting.integer("warning-percent","Warn",0,0,100)));options.put("movement-odometer",List.of(Setting.decimal("max-step","Step",8,.5,64)));
        for(var e:options.entrySet()){
            String id=e.getKey();var settings=new ArrayList<Setting<?>>(e.getValue());settings.add(Setting.decimal("hud-x","X",25,0,100));settings.add(Setting.decimal("hud-y","Y",75,0,100));
            f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Adventure instrument",Category.UTILITY,settings);}});
            defaults.put("favorite."+id,"b:false");for(var v:settings)defaults.put("setting."+id+"."+v.id(),(v.value() instanceof Boolean?"b:":v.value() instanceof Integer?"i:":"d:")+v.value());f.favorites.add(id);
        }
        var current=f.manager.snapshot();String old=new String(legacy,java.nio.charset.StandardCharsets.US_ASCII);rejects(()->f.manager.prepareImport(old));
        var plan=f.manager.prepareUpgrade(old);check(plan.additions().size()==24 && Arrays.equals(current,f.manager.snapshot()) && f.manager.list().isEmpty());
        for(var addition:plan.additions())check(defaults.get(addition.key()).equals(addition.encodedDefault()));
        f.manager.writeTransfer("adventure",plan);f.manager.load("adventure");check(f.favorites.isEmpty());
        var upgraded=ProfileCodec.decode(f.manager.snapshot());for(var e:defaults.entrySet())check(upgraded.get(e.getKey()).equals(e.getValue()));
        for(String key:defaults.keySet()){
            var partial=new TreeMap<>(upgraded);partial.remove(key);var review=f.manager.prepareUpgrade(new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII));check(review.additions().equals(List.of(new ProfileManager.Addition(key,defaults.get(key)))));
        }
        for(String id:options.keySet())check(f.registry.state(id)==ModuleRegistry.State.DISABLED);
        var bad=new TreeMap<>(upgraded);bad.remove("favorite.example");rejects(()->f.manager.prepareUpgrade(new String(ProfileCodec.encode(bad),java.nio.charset.StandardCharsets.US_ASCII)));
    }
    private static void adventureToolUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("adventure-tools"));var options=new LinkedHashMap<String,List<Setting<?>>>();
        options.put("item-counter",List.of(Setting.flag("all-items","All",false),Setting.integer("reserve-minimum","Reserve",0,0,4096)));
        options.put("experience-hud",List.of(Setting.integer("goal-levels","Goal",0,0,100)));options.put("weather-hud",List.of(Setting.flag("signal-history","History",false)));options.put("mount-hud",List.of(Setting.flag("trip-meter","Trip",false)));
        options.put("bow-charge",List.of(Setting.flag("draw-guide","Guide",false),Setting.integer("guide-percent","Percent",100,1,100)));
        for(var entry:options.entrySet())f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(entry.getKey(),entry.getKey(),"Adventure tools",Category.UTILITY,entry.getValue());}});
        var old=new TreeMap<>(ProfileCodec.decode(f.manager.snapshot()));var defaults=new TreeMap<String,String>();
        for(var entry:options.entrySet())for(var value:entry.getValue()){String key="setting."+entry.getKey()+"."+value.id();defaults.put(key,old.remove(key));if(value.value() instanceof Boolean)((Setting<Boolean>)value).set(true);else ((Setting<Integer>)value).set(2);}
        byte[] before=f.manager.snapshot();String legacy=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->f.manager.prepareImport(legacy));var plan=f.manager.prepareUpgrade(legacy);check(plan.additions().size()==7 && Arrays.equals(before,f.manager.snapshot()));
        for(var addition:plan.additions())check(defaults.get(addition.key()).equals(addition.encodedDefault()));f.manager.writeTransfer("tools",plan);f.manager.load("tools");var after=ProfileCodec.decode(f.manager.snapshot());for(var e:defaults.entrySet())check(after.get(e.getKey()).equals(e.getValue()));
        for(String id:options.keySet())check(f.registry.state(id)==ModuleRegistry.State.DISABLED);
    }
    private static void fieldSessionUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("field-sessions"));var settings=new ArrayList<Setting<Boolean>>();
        for(String id:List.of("target-hud","held-cooldowns","fall-monitor","glide-hud","inventory-delta","fishing-hud")){
            var flag=Setting.flag("session-summary","Session",false);settings.add(flag);f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Session summary",Category.UTILITY,List.of(flag));}});
        }
        var current=new TreeMap<>(ProfileCodec.decode(f.manager.snapshot()));for(String id:List.of("target-hud","held-cooldowns","fall-monitor","glide-hud","inventory-delta","fishing-hud"))current.remove("setting."+id+".session-summary");String legacy=new String(ProfileCodec.encode(current),java.nio.charset.StandardCharsets.US_ASCII);
        for(var flag:settings)flag.set(true);byte[] before=f.manager.snapshot();var plan=f.manager.prepareUpgrade(legacy);check(plan.additions().size()==6 && Arrays.equals(before,f.manager.snapshot()));for(var a:plan.additions())check(a.encodedDefault().equals("b:false"));
        f.manager.writeTransfer("field-sessions",plan);f.manager.load("field-sessions");for(var flag:settings)check(!flag.value());
    }
    private static void fieldModuleUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("field-modules"));byte[] legacy=f.manager.snapshot();var defaults=new TreeMap<String,String>();
        var options=new LinkedHashMap<String,List<Setting<?>>>();
        options.put("target-hud",List.of(Setting.flag("health","Health",true)));options.put("held-cooldowns",List.of(Setting.flag("offhand","Offhand",false)));
        options.put("fall-monitor",List.of(Setting.flag("only-airborne","Airborne",true),Setting.integer("warning-blocks","Warning",0,0,64)));
        options.put("glide-hud",List.of(Setting.flag("ratio","Ratio",false)));options.put("inventory-delta",List.of(Setting.flag("hotbar","Hotbar",true)));options.put("fishing-hud",List.of(Setting.flag("details","Details",false)));
        for(var e:options.entrySet()){
            String id=e.getKey();var settings=new ArrayList<Setting<?>>(e.getValue());settings.add(Setting.decimal("hud-x","X",25,0,100));settings.add(Setting.decimal("hud-y","Y",75,0,100));
            f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Field instrument",Category.UTILITY,settings);}});
            defaults.put("favorite."+id,"b:false");for(var v:settings)defaults.put("setting."+id+"."+v.id(),(v.value() instanceof Boolean?"b:":v.value() instanceof Integer?"i:":"d:")+v.value());f.favorites.add(id);
        }
        var current=f.manager.snapshot();String old=new String(legacy,java.nio.charset.StandardCharsets.US_ASCII);rejects(()->f.manager.prepareImport(old));
        var plan=f.manager.prepareUpgrade(old);check(plan.additions().size()==25 && Arrays.equals(current,f.manager.snapshot()) && f.manager.list().isEmpty());
        for(var addition:plan.additions())check(defaults.get(addition.key()).equals(addition.encodedDefault()));
        f.manager.writeTransfer("field",plan);f.manager.load("field");check(f.favorites.isEmpty());
        var upgraded=ProfileCodec.decode(f.manager.snapshot());for(var e:defaults.entrySet())check(upgraded.get(e.getKey()).equals(e.getValue()));
        for(String key:defaults.keySet()){
            var partial=new TreeMap<>(upgraded);partial.remove(key);var review=f.manager.prepareUpgrade(new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII));check(review.additions().equals(List.of(new ProfileManager.Addition(key,defaults.get(key)))));
        }
        for(String id:options.keySet())check(f.registry.state(id)==ModuleRegistry.State.DISABLED);
        var bad=new TreeMap<>(upgraded);bad.remove("favorite.example");rejects(()->f.manager.prepareUpgrade(new String(ProfileCodec.encode(bad),java.nio.charset.StandardCharsets.US_ASCII)));
    }
    private static void utilityModuleUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("utility-modules"));byte[] legacy=f.manager.snapshot();
        var ids=List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud");var defaults=new TreeMap<String,String>();
        for(String id:ids){var x=Setting.decimal("hud-x","X",25,0,100);var y=Setting.decimal("hud-y","Y",75,0,100);
            f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Original utility",Category.UTILITY,List.of(x,y));}});
            defaults.put("favorite."+id,"b:false");defaults.put("setting."+id+".hud-x","d:25.0");defaults.put("setting."+id+".hud-y","d:75.0");x.set(99d);y.set(1d);f.favorites.add(id);
        }
        byte[] current=f.manager.snapshot();String old=new String(legacy,java.nio.charset.StandardCharsets.US_ASCII);rejects(()->f.manager.prepareImport(old));
        var preview=f.manager.prepareUpgrade(old);check(preview.additions().size()==18 && Arrays.equals(current,f.manager.snapshot()) && f.manager.list().isEmpty());
        for(var addition:preview.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));
        f.manager.writeTransfer("utilities",preview);f.manager.load("utilities");check(f.favorites.isEmpty());
        for(String id:ids)check(f.registry.state(id)==ModuleRegistry.State.DISABLED);
        var upgraded=ProfileCodec.decode(f.manager.snapshot());for(var e:defaults.entrySet())check(upgraded.get(e.getKey()).equals(e.getValue()));
        for(String key:defaults.keySet()){
            var partial=new TreeMap<>(upgraded);partial.remove(key);String text=new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII);var plan=f.manager.prepareUpgrade(text);
            check(plan.additions().equals(List.of(new ProfileManager.Addition(key,defaults.get(key)))));
        }
        var bad=new TreeMap<>(upgraded);bad.remove("favorite.example");rejects(()->f.manager.prepareUpgrade(new String(ProfileCodec.encode(bad),java.nio.charset.StandardCharsets.US_ASCII)));
        var unknown=new TreeMap<>(upgraded);unknown.put("favorite.unknown","b:false");rejects(()->f.manager.prepareUpgrade(new String(ProfileCodec.encode(unknown),java.nio.charset.StandardCharsets.US_ASCII)));
    }
    private static void utilityExtensionUpgrade(Path temp)throws Exception{
        var f=new Fixture(temp.resolve("utility-extensions"));
        var additions=new LinkedHashMap<String,Setting<?>>();
        additions.put("setting.inventory-summary.slot-breakdown",Setting.flag("slot-breakdown","Split",false));additions.put("setting.keystrokes.movement-state",Setting.flag("movement-state","State",false));
        additions.put("setting.session-timer.count-menus",Setting.flag("count-menus","Menus",true));additions.put("setting.session-timer.only-focused",Setting.flag("only-focused","Focus",false));
        additions.put("setting.world-clock.cycle-details",Setting.flag("cycle-details","Cycle",false));additions.put("setting.fps-hud.statistics",Setting.flag("statistics","Statistics",false));additions.put("setting.connection-hud.warning-ms",Setting.integer("warning-ms","Warning",0,0,5000));
        for(String id:List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud")){
            var settings=new ArrayList<Setting<?>>();settings.add(Setting.decimal("hud-x","X",25,0,100));settings.add(Setting.decimal("hud-y","Y",75,0,100));
            additions.forEach((key,value)->{if(key.startsWith("setting."+id+"."))settings.add(value);});f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Utility extension",Category.UTILITY,settings);}});
        }
        var defaults=ProfileCodec.decode(f.manager.snapshot());var legacy=new TreeMap<>(defaults);additions.keySet().forEach(legacy::remove);
        for(var setting:additions.values()){if(setting.value() instanceof Boolean){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)setting;flag.set(!flag.value());}else{@SuppressWarnings("unchecked") var number=(Setting<Integer>)setting;number.set(5000);}}
        byte[] live=f.manager.snapshot();String old=new String(ProfileCodec.encode(legacy),java.nio.charset.StandardCharsets.US_ASCII);rejects(()->f.manager.prepareImport(old));
        var plan=f.manager.prepareUpgrade(old);check(plan.additions().size()==7 && Arrays.equals(live,f.manager.snapshot()) && f.manager.list().isEmpty());
        for(var addition:plan.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));
        var keys=List.copyOf(additions.keySet());
        for(int mask=1;mask<128;mask++){
            var partial=new TreeMap<>(defaults);for(int i=0;i<7;i++)if((mask&(1<<i))!=0)partial.remove(keys.get(i));
            var preview=f.manager.prepareUpgrade(new String(ProfileCodec.encode(partial),java.nio.charset.StandardCharsets.US_ASCII));check(preview.additions().size()==Integer.bitCount(mask));
            for(var a:preview.additions())check(a.encodedDefault().equals(defaults.get(a.key())));check(Arrays.equals(live,f.manager.snapshot()));
        }
        f.manager.writeTransfer("extended",plan);f.manager.load("extended");check(ProfileCodec.decode(f.manager.snapshot()).equals(defaults));
        rejects(()->f.manager.apply(changed(f.manager.snapshot(),"setting.connection-hud.warning-ms","i:-1")));rejects(()->f.manager.apply(changed(f.manager.snapshot(),"setting.connection-hud.warning-ms","i:5001")));check(ProfileCodec.decode(f.manager.snapshot()).equals(defaults));
    }
    private static void passiveDisplayUpgrade(Path temp)throws Exception{
        var root=temp.resolve("passive-display-options");var f=new Fixture(root);var store=new ProfileStore(root);var additions=new LinkedHashMap<String,Setting<?>>();
        additions.put("setting.status-hud.health-warning-percent",Setting.integer("health-warning-percent","Health",0,0,100));
        additions.put("setting.status-hud.effect-category",Setting.integer("effect-category","Category",0,0,3));
        additions.put("setting.status-hud.attack-cooldown",Setting.flag("attack-cooldown","Cooldown",false));
        additions.put("setting.tnt-timer.proximity-warning",Setting.integer("proximity-warning","Proximity",0,0,128));
        additions.put("setting.break-progress.target-details",Setting.flag("target-details","Look target",false));
        additions.put("setting.world-info.chunk-details",Setting.flag("chunk-details","Chunk",false));
        for(String id:List.of("status-hud","tnt-timer","break-progress","world-info")){
            var settings=new ArrayList<Setting<?>>();additions.forEach((key,value)->{if(key.startsWith("setting."+id+"."))settings.add(value);});
            f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition(id,id,"Passive options",Category.VISUAL,settings);}});
        }
        var defaults=ProfileCodec.decode(f.manager.snapshot());
        for(var setting:additions.values()){if(setting.value() instanceof Boolean){@SuppressWarnings("unchecked") var flag=(Setting<Boolean>)setting;flag.set(true);}else{@SuppressWarnings("unchecked") var number=(Setting<Integer>)setting;number.set(1);}}
        byte[] live=f.manager.snapshot();var keys=List.copyOf(additions.keySet());
        for(int mask=1;mask<64;mask++){
            var partial=new TreeMap<>(defaults);for(int i=0;i<6;i++)if((mask&(1<<i))!=0)partial.remove(keys.get(i));
            byte[] old=ProfileCodec.encode(partial);rejects(()->f.manager.apply(old));check(Arrays.equals(live,f.manager.snapshot()));
            var plan=f.manager.prepareUpgrade(new String(old,java.nio.charset.StandardCharsets.US_ASCII));check(plan.additions().size()==Integer.bitCount(mask));
            for(var addition:plan.additions())check(addition.encodedDefault().equals(defaults.get(addition.key())));
            check(Arrays.equals(live,f.manager.snapshot()) && f.manager.list().isEmpty());
        }
        var legacy=new TreeMap<>(defaults);keys.forEach(legacy::remove);byte[] source=ProfileCodec.encode(legacy);store.save("old",source,false);
        var plan=f.manager.prepareUpgrade(new String(source,java.nio.charset.StandardCharsets.US_ASCII));f.manager.writeTransfer("new",plan);check(Arrays.equals(source,store.read("old")) && Arrays.equals(live,f.manager.snapshot()));
        f.manager.load("new");check(ProfileCodec.decode(f.manager.snapshot()).equals(defaults));
        for(int i=0;i<keys.size();i++)for(String invalid:List.of("i:-1","i:"+new int[]{101,4,1,129,1,1}[i],"d:1.0","b:true")){
            if(i==2 || i==4 || i==5){if(invalid.equals("b:true"))continue;} // valid booleans remain covered by round-trip below
            else if(invalid.equals("i:1"))continue;
            final String key=keys.get(i);rejects(()->f.manager.apply(changed(f.manager.snapshot(),key,invalid)));check(ProfileCodec.decode(f.manager.snapshot()).equals(defaults));
        }
        f.manager.apply(live);check(Arrays.equals(live,f.manager.snapshot()));for(String id:List.of("status-hud","tnt-timer","break-progress","world-info"))check(f.registry.state(id)==ModuleRegistry.State.DISABLED);
    }
    private static void aimFlyUpgrade(Path root)throws Exception{
        var f=new Fixture(root.resolve("aim-fly"));byte[] legacy=f.manager.snapshot();
        var mode=Setting.choice("target-mode","Target",0,List.of("FOV","Closest"));var part=Setting.choice("aim-part","Part",1,List.of("Head","Torso","Legs"));
        var options=List.<Setting<?>>of(mode,part,Setting.decimal("range","Range",3.2,0,10),Setting.decimal("fov","FOV",90,0,360),Setting.decimal("speed","Speed",.18,.01,1),Setting.flag("through-walls","Walls",false),Setting.flag("swords","Swords",true),Setting.flag("axes","Axes",true),Setting.flag("mace","Mace",true),Setting.flag("spears-and-tridents","Spears",true),Setting.flag("everything","Everything",false));
        f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("aim-assist","Aim Assist","Aim",Category.COMBAT,options);}});
        f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("fly","Fly","Fly",Category.MOVEMENT,List.of());}});
        byte[] initial=f.manager.snapshot();String old=new String(legacy,java.nio.charset.StandardCharsets.US_ASCII);
        rejects(()->f.manager.apply(legacy));mode.set(1);part.set(2);f.favorites.add("aim-assist");
        var upgrade=f.manager.prepareUpgrade(old);check(upgrade.additions().size()==13);check(!Arrays.equals(initial,f.manager.snapshot()));
        var upgraded=new TreeMap<String,String>();for(var addition:upgrade.additions())upgraded.put(addition.key(),addition.encodedDefault());check(upgraded.get("setting.aim-assist.aim-part").equals("i:1") && upgraded.get("favorite.fly").equals("b:false"));
        f.favorites.clear();mode.reset();part.reset();check(Arrays.equals(initial,f.manager.snapshot()));
        for(String bad:List.of("i:-1","i:2","b:true","d:1.0"))rejects(()->f.manager.apply(changed(initial,"setting.aim-assist.target-mode",bad)));
        check(Arrays.equals(initial,f.manager.snapshot()));mode.set(1);part.set(2);byte[] selected=f.manager.snapshot();mode.reset();part.reset();f.manager.apply(selected);check(mode.value()==1 && part.value()==2);
        check(f.registry.state("aim-assist")==ModuleRegistry.State.DISABLED && f.registry.state("fly")==ModuleRegistry.State.DISABLED);
        f.manager.apply(initial);check(Arrays.equals(initial,f.manager.snapshot()));
    }
    private static void combatUpgrade(Path root)throws Exception{
        var f=new Fixture(root.resolve("combat"));byte[] legacy=f.manager.snapshot();
        var friends=Setting.friendNames("friends","Friends","");var trigger=new java.util.ArrayList<Setting<?>>();
        trigger.add(Setting.integer("reaction","Reaction",2,0,10));trigger.add(Setting.integer("jitter","Jitter",1,0,4));trigger.add(Setting.choice("crits","Crits",1,List.of("Off","Smart","Only")));
        for(String key:List.of("hold-attack","skip-shielding","players","hostiles","passives","invisible","skip-friends","any-item","swords","axes","mace"))trigger.add(Setting.flag(key,key,false));trigger.add(friends);
        var anchor=new java.util.ArrayList<Setting<?>>();for(String key:List.of("mode","safety-slot","switch-delay","charge-delay","explode-delay","cycle-delay","place-delay","guard-slot","if-unguarded","switch-back-delay","jitter"))anchor.add(Setting.integer(key,key,0,0,20));for(String key:List.of("double-anchor","safe-anchor","switch-back"))anchor.add(Setting.flag(key,key,false));
        f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("triggerbot","Triggerbot","Combat",Category.COMBAT,trigger);}});f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("anchor-macro","Anchor Macro","Combat",Category.COMBAT,anchor);}});
        byte[] initial=f.manager.snapshot();rejects(()->f.manager.apply(legacy));var upgrade=f.manager.prepareUpgrade(new String(legacy,java.nio.charset.StandardCharsets.US_ASCII));check(upgrade.additions().size()==31 && Arrays.equals(initial,f.manager.snapshot()));
        check(ProfileCodec.decode(initial).get("setting.triggerbot.friends").equals("n:-"));friends.set("Alice, BOB_2");byte[] chosen=f.manager.snapshot();check(ProfileCodec.decode(chosen).get("setting.triggerbot.friends").equals("n:Alice.BOB_2"));friends.reset();f.manager.apply(chosen);check(friends.value().equals("Alice, BOB_2"));f.manager.apply(initial);
        for(String bad:List.of("n:Alice.alice","n:Bad-Name","n:Alice.","n:" ,"n:"+"A".repeat(641),"b:true"))rejects(()->f.manager.apply(changed(initial,"setting.triggerbot.friends",bad)));
        check(Arrays.equals(initial,f.manager.snapshot())&&f.registry.state("triggerbot")==ModuleRegistry.State.DISABLED&&f.registry.state("anchor-macro")==ModuleRegistry.State.DISABLED);
    }
    private static void totemFullbrightUpgrade(Path root)throws Exception{
        var f=new Fixture(root.resolve("totem-fullbright"));
        var totem=new ArrayList<Setting<?>>();totem.add(Setting.integer("mode","Mode",0,0,2));totem.add(Setting.flag("hotbar-refill","Reserve",false));totem.add(Setting.integer("hotbar-slot","Slot",1,1,9));
        for(String key:List.of("reaction-delay","swap-delay","close-delay","switch-back-delay","jitter"))totem.add(Setting.integer(key,key,key.equals("swap-delay")?1:0,key.equals("swap-delay")?1:0,key.equals("jitter")?3:10));
        var light=List.<Setting<?>>of(Setting.integer("mode","Mode",0,0,4),Setting.integer("light-type","Layer",0,0,1),Setting.integer("minimum-light-level","Floor",8,0,15),Setting.integer("brightness","Brightness",15,1,15));
        f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("auto-totem","Totem","Parity",Category.COMBAT,totem);}});f.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("fullbright","Fullbright","Parity",Category.VISUAL,light);}});
        byte[] current=f.manager.snapshot();var old=new TreeMap<>(ProfileCodec.decode(current));old.keySet().removeIf(k->k.startsWith("setting.auto-totem.")||k.startsWith("setting.fullbright."));String text=new String(ProfileCodec.encode(old),java.nio.charset.StandardCharsets.US_ASCII);
        rejects(()->f.manager.prepareImport(text));var upgrade=f.manager.prepareUpgrade(text);check(upgrade.additions().size()==12&&Arrays.equals(current,f.manager.snapshot()));
        for(String key:ProfileCodec.decode(current).keySet())if(key.startsWith("setting.auto-totem.")||key.startsWith("setting.fullbright.")){
            var one=new TreeMap<>(ProfileCodec.decode(current));one.remove(key);check(f.manager.prepareUpgrade(new String(ProfileCodec.encode(one),java.nio.charset.StandardCharsets.US_ASCII)).additions().size()==1);
            rejects(()->f.manager.apply(changed(current,key,"i:999")));check(Arrays.equals(current,f.manager.snapshot()));
        }
        for(var option:totem)if(option.value() instanceof Integer){@SuppressWarnings("unchecked") var number=(Setting<Integer>)option;number.set(2);}
        byte[] selected=f.manager.snapshot();f.manager.apply(current);f.manager.apply(selected);check(Arrays.equals(selected,f.manager.snapshot())&&f.registry.state("auto-totem")==ModuleRegistry.State.DISABLED);f.manager.apply(current);
    }
    public static void main(String[] args)throws Exception{
        Path temp=Files.createTempDirectory("nova-profile-contract-");
        try{
            totemFullbrightUpgrade(temp);combatUpgrade(temp);aimFlyUpgrade(temp);itemModuleUpgrade(temp);survivalModuleUpgrade(temp);autoToolUpgrade(temp);sprintUpgrade(temp);replenishUpgrade(temp);offhandUpgrade(temp);ambienceUpgrade(temp);fogUpgrade(temp);entityEspUpgrade(temp);comfortOverlayUpgrade(temp);comfortEffectUpgrade(temp);privacyDetailUpgrade(temp);freecamExpansionUpgrade(temp);freecamContinuationUpgrade(temp);zoomRespawnUpgrade(temp);freecamUpgrade(temp);
            fileReviewsAndComparisons(temp);loadReviews(temp);transfers(temp);utilityProfiles(temp);upgrades(temp);utilityModuleUpgrade(temp);utilityExtensionUpgrade(temp);passiveDisplayUpgrade(temp);adventureModuleUpgrade(temp);adventureToolUpgrade(temp);fieldModuleUpgrade(temp);fieldSessionUpgrade(temp);
            for(String name:List.of("default","a","raid_2","hello-world","a".repeat(32)))check(ProfileCodec.name(name).equals(name));
            for(String name:List.of("","..","../outside","a/b","a\\b","A","a b","x.nova-profile","con","nul","com1","lpt9","é","a".repeat(33)))rejects(()->ProfileCodec.name(name));
            var passive=new Fixture(temp.resolve("passive"));byte[] oldLayout=passive.manager.snapshot();
            var interval=Setting.integer("sample-ticks","Interval",20,5,100);var radius=Setting.integer("radius","Radius",4,1,8);var refresh=Setting.integer("refresh-ticks","Refresh",40,20,200);
            passive.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("staff-detector","Staff Detector","Received profiles",Category.UTILITY,List.of(interval));}});
            passive.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("amethyst-scanner","Amethyst Scanner","Loaded blocks",Category.UTILITY,List.of(radius,refresh));}});
            byte[] passiveDefault=passive.manager.snapshot();rejects(()->passive.manager.apply(oldLayout));check(Arrays.equals(passiveDefault,passive.manager.snapshot()));
            var watch=new dev.unknownnova.core.features.combined.ObservationRules.Watch();watch.add("PrivateRoster");
            watch.sample(List.of(new dev.unknownnova.core.features.combined.ObservationRules.Profile(new UUID(0,7),"PrivateRoster",true)));
            check(Arrays.equals(passiveDefault,passive.manager.snapshot())); // no identity/history/scan data in profile
            interval.set(5);radius.set(8);refresh.set(200);passive.favorites.add("amethyst-scanner");byte[] wantedPassive=passive.manager.snapshot();passive.manager.save("observers",false);
            interval.reset();radius.reset();refresh.reset();passive.favorites.clear();passive.manager.load("observers");check(Arrays.equals(wantedPassive,passive.manager.snapshot()));
            for(String id:List.of("staff-detector","amethyst-scanner"))check(passive.registry.state(id)==ModuleRegistry.State.DISABLED);
            rejects(()->passive.manager.apply(changed(wantedPassive,"setting.amethyst-scanner.radius","i:9")));check(Arrays.equals(wantedPassive,passive.manager.snapshot()));
            var display=new Fixture(temp.resolve("display-profiles"));byte[] preDisplay=display.manager.snapshot();
            var hudX=Setting.decimal("hud-x","HUD X %",100,0,100);var hudY=Setting.decimal("hud-y","HUD Y %",100,0,100);
            var effects=Setting.flag("effects","Effects",true);var rows=Setting.integer("effect-rows","Rows",4,1,8);
            display.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("status-hud","Status HUD","Passive status",Category.VISUAL,List.of(hudX,hudY,effects,rows));}});
            var range=Setting.decimal("range","Range",64,1,128);
            display.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("tnt-timer","TNT Timer","Local fuse",Category.VISUAL,List.of(range));}});
            display.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("break-progress","Break Progress","Local stage",Category.VISUAL,List.of());}});
            byte[] defaultDisplay=display.manager.snapshot();rejects(()->display.manager.apply(preDisplay));check(Arrays.equals(defaultDisplay,display.manager.snapshot()));
            hudX.set(12.5);hudY.set(80d);effects.set(false);rows.set(8);range.set(128d);display.favorites.add("tnt-timer");
            for(String id:List.of("status-hud","tnt-timer","break-progress"))display.registry.enable(id);
            byte[] desiredDisplay=display.manager.snapshot();display.manager.save("cards",false);
            for(String id:List.of("status-hud","tnt-timer","break-progress"))display.registry.disable(id);
            hudX.reset();hudY.reset();effects.reset();rows.reset();range.reset();display.favorites.clear();display.manager.load("cards");
            check(Arrays.equals(desiredDisplay,display.manager.snapshot()));
            for(String id:List.of("status-hud","tnt-timer","break-progress"))check(display.registry.state(id)==ModuleRegistry.State.DISABLED);
            for(var edit:Map.of("setting.status-hud.hud-x","d:NaN","setting.status-hud.hud-y","d:100.1","setting.status-hud.effect-rows","i:9","setting.tnt-timer.range","d:0").entrySet()){
                rejects(()->display.manager.apply(changed(desiredDisplay,edit.getKey(),edit.getValue())));check(Arrays.equals(desiredDisplay,display.manager.snapshot()));
            }
            var comfort=Setting.flag("damage-tilt","Damage tilt",true);
            var bob=Setting.flag("walking-bob","Walking bob",true);byte[] preComfort=display.manager.snapshot();
            display.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("camera-comfort","Camera Comfort","Render only",Category.VISUAL,List.of(comfort,bob));}});
            byte[] comfortDefaults=display.manager.snapshot();rejects(()->display.manager.apply(preComfort));check(Arrays.equals(comfortDefaults,display.manager.snapshot()));
            comfort.set(false);bob.set(false);display.favorites.add("camera-comfort");byte[] wantedComfort=display.manager.snapshot();display.manager.save("comfort",false);
            comfort.reset();bob.reset();display.favorites.clear();display.manager.load("comfort");check(Arrays.equals(wantedComfort,display.manager.snapshot()));check(display.registry.state("camera-comfort")==ModuleRegistry.State.DISABLED);
            var layout=new dev.unknownnova.core.features.combined.HudPlacement(hudX,hudY,228,88);
            byte[] beforeLayout=display.manager.snapshot();var layoutKeys=ProfileCodec.decode(beforeLayout).keySet();
            var card=layout.layout(600,400);check(layout.begin(600,400,card.x()+2,card.y()+2));
            check(layout.move(600,400,0,0,false));check(Arrays.equals(beforeLayout,display.manager.snapshot()));
            layout.cancel();check(Arrays.equals(beforeLayout,display.manager.snapshot()));
            check(layout.begin(600,400,card.x()+2,card.y()+2));check(layout.finish(600,400,100000,100000,false));
            check(ProfileCodec.decode(display.manager.snapshot()).keySet().equals(layoutKeys));
            check(hudX.value()==100 && hudY.value()==100);display.manager.save("layout",false);
            hudX.set(0d);hudY.set(0d);display.manager.load("layout");check(hudX.value()==100 && hudY.value()==100);
            check(display.registry.state("status-hud")==ModuleRegistry.State.DISABLED);
            byte[] beforeWaypoints=display.manager.snapshot();
            var waypoints=new dev.unknownnova.core.features.combined.WaypointBook();var marker=waypoints.add("Private Cave","minecraft:overworld",12,70,-32);waypoints.select(marker.id());
            check(Arrays.equals(beforeWaypoints,display.manager.snapshot()));
            check(!new String(display.manager.snapshot(),java.nio.charset.StandardCharsets.US_ASCII).contains("Private Cave"));
            waypoints.rename(marker.id(),"Secret Camp");waypoints.clear();check(Arrays.equals(beforeWaypoints,display.manager.snapshot()));
            var fixture=new Fixture(temp.resolve("profiles"));var manager=fixture.manager;
            byte[] initial=manager.snapshot();check(Arrays.equals(initial,ProfileCodec.encode(ProfileCodec.decode(initial))));
            var soundRules=new dev.unknownnova.core.features.combined.SoundRoutes();soundRules.add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,1000);
            check(Arrays.equals(initial,manager.snapshot()));soundRules.route("minecraft:block.chest.open");soundRules.clear();check(Arrays.equals(initial,manager.snapshot()));
            check(!Files.exists(temp.resolve("profiles"))); // Construction/snapshot has no disk side effect.
            for(byte[] invalid:new byte[][]{new byte[]{(byte)255},new byte[65537],"{}".getBytes(),"unknown-nova-profile\t9\n".getBytes(),"unknown-nova-profile\t1\nsetting.a.b\ti:1\nsetting.a.b\ti:2\n".getBytes()})rejects(()->manager.apply(invalid));
            for(var edit:Map.of("setting.example.count","i:11","setting.example.flag","b:TRUE","setting.example.factor","d:NaN","timer.duration-c","i:0","favorite.example","b:1").entrySet()){
                rejects(()->manager.apply(changed(initial,edit.getKey(),edit.getValue())));check(Arrays.equals(initial,manager.snapshot()));
            }
            rejects(()->manager.apply(changed(initial,"setting.example.count","d:1.0")));
            rejects(()->manager.apply(changed(initial,"setting.example.factor","d:Infinity")));
            rejects(()->manager.apply(changed(initial,"setting.example.count","i:2147483648")));
            rejects(()->manager.apply(changed(initial,"module.example.enabled","b:true")));
            var missing=new HashMap<>(ProfileCodec.decode(initial));missing.remove("timer.duration-a");rejects(()->manager.apply(ProfileCodec.encode(missing)));
            var poisoned=new HashMap<>(ProfileCodec.decode(initial));poisoned.put("setting.example.flag","b:true");poisoned.put("timer.duration-c","i:360000");rejects(()->manager.apply(ProfileCodec.encode(poisoned)));check(!fixture.flag.value());
            fixture.flag.set(true);fixture.count.set(9);fixture.factor.set(8d);fixture.favorites.add("example");fixture.timers.milestones().setCompleted(2);fixture.timers.milestones().setBases(7);fixture.timers.timers().setDurationSeconds(0,77);
            var position=fixture.timers.milestones();var gesture=new ProgressMilestones.Drag(position);
            byte[] beforeDrag=manager.snapshot();check(gesture.begin(480,300,10,10));gesture.move(480,300,300,200);check(Arrays.equals(beforeDrag,manager.snapshot()));gesture.cancel();
            check(Arrays.equals(beforeDrag,manager.snapshot())); // unfinished gesture cannot leave persisted percent drift
            check(gesture.begin(480,300,10,10));gesture.finish(480,300,100000,100000);
            check(position.xPercent()==100 && position.yPercent()==100 && !fixture.timers.active());
            byte[] desired=manager.snapshot();manager.save("testing",false);
            check(manager.list().equals(List.of("testing")));rejects(()->manager.save("testing",false));
            fixture.flag.set(false);fixture.count.set(0);fixture.favorites.clear();fixture.timers.milestones().setBases(0);
            manager.load("testing");check(Arrays.equals(desired,manager.snapshot()));check(!fixture.timers.active() && !fixture.timers.timers().running(0));
            var restarted=new Fixture(temp.resolve("profiles"));check(!restarted.flag.value() && restarted.favorites.isEmpty());restarted.manager.load("testing");check(Arrays.equals(desired,restarted.manager.snapshot()));
            check(restarted.timers.milestones().xPercent()==100 && restarted.timers.milestones().yPercent()==100 && !restarted.timers.active());
            var precision=new Fixture(temp.resolve("precision"));var fine=precision.timers.milestones();
            fine.positionAt(480,300,134,90,true);fine.nudge(480,300,1,10);
            byte[] fineSnapshot=precision.manager.snapshot();
            check(!Files.exists(temp.resolve("precision")) && !precision.timers.active());
            check(ProfileCodec.decode(fineSnapshot).keySet().equals(ProfileCodec.decode(initial).keySet())); // same old profile schema/keys
            precision.manager.save("fine",false);
            var loadedFine=new Fixture(temp.resolve("precision"));loadedFine.manager.load("fine");
            check(Arrays.equals(fineSnapshot,loadedFine.manager.snapshot()) && !loadedFine.timers.active() && !loadedFine.timers.timers().running(0));
            fixture.registry.enable("example");rejects(()->manager.load("testing"));check(fixture.registry.state("example")==ModuleRegistry.State.ENABLED);
            manager.disableAll();check(fixture.registry.state("example")==ModuleRegistry.State.DISABLED);
            fixture.registry.enable("progress-timers");fixture.timers.start(0);byte[] running=manager.snapshot();check(Arrays.equals(running,desired));rejects(()->manager.apply(initial));check(fixture.timers.active() && fixture.timers.timers().running(0));manager.disableAll();
            manager.apply(initial);check(!fixture.timers.timers().running(0) && fixture.timers.timers().durationSeconds(0)==3600 && fixture.favorites.isEmpty());
            var faulted=new Fixture(temp.resolve("faulted"));
            faulted.registry.register(new ClientModule(){
                public ModuleDefinition definition(){return new ModuleDefinition("bad","Bad","Fault fixture",Category.UTILITY,List.of());}
                public void onEnable(ModuleScope scope){throw new IllegalStateException("Expected fixture fault");}
            });
            byte[] faultSnapshot=faulted.manager.snapshot();faulted.registry.enable("bad");rejects(()->faulted.manager.apply(faultSnapshot));
            check(faulted.registry.state("bad")==ModuleRegistry.State.FAULTED && faulted.registry.failures().size()==1);
            var store=new ProfileStore(temp.resolve("profiles"));byte[] old=store.read("testing");rejects(()->store.save("testing",new byte[]{1,2},true));check(Arrays.equals(old,store.read("testing")));
            manager.save("testing",true);check(Arrays.equals(initial,store.read("testing")));
            for(int i=0;i<31;i++)store.save("profile-"+i,initial,false);
            check(store.list().size()==32);rejects(()->store.save("extra",initial,false));store.save("testing",desired,true);check(Arrays.equals(desired,store.read("testing")));
            store.delete("profile-0");rejects(()->store.delete("profile-0"));check(store.list().size()==31);
            Files.write(temp.resolve("profiles/oversize.nova-profile"),new byte[65537]);rejects(()->store.read("oversize"));Files.delete(temp.resolve("profiles/oversize.nova-profile"));
            Path outside=temp.resolve("outside.txt");Files.writeString(outside,"unchanged");
            Files.createSymbolicLink(temp.resolve("profiles/link.nova-profile"),outside);
            rejects(()->store.read("link"));rejects(()->store.save("link",initial,true));rejects(()->store.delete("link"));check(Files.readString(outside).equals("unchanged"));Files.delete(temp.resolve("profiles/link.nova-profile"));
            Files.createSymbolicLink(temp.resolve("linked-root"),temp.resolve("profiles"));rejects(()->new ProfileStore(temp.resolve("linked-root")).read("testing"));
            Files.delete(temp.resolve("profiles/.writer-lock"));Files.createSymbolicLink(temp.resolve("profiles/.writer-lock"),outside);
            rejects(()->store.save("testing",initial,true));check(Files.readString(outside).equals("unchanged"));
            Files.delete(temp.resolve("profiles/.writer-lock"));Files.createDirectory(temp.resolve("profiles/.writer-lock"));
            rejects(()->store.save("testing",initial,true));Files.delete(temp.resolve("profiles/.writer-lock"));Files.createFile(temp.resolve("profiles/.writer-lock"));
            try(var lockChannel=FileChannel.open(temp.resolve("profiles/.writer-lock"),StandardOpenOption.WRITE);var lock=lockChannel.lock()){
                rejects(()->store.save("testing",initial,true));rejects(()->store.delete("testing"));check(Arrays.equals(desired,store.read("testing")));
            }
            var failure=new AtomicReference<Throwable>();var thread=new Thread(()->{try{manager.apply(initial);}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
            try(var stream=Files.list(temp.resolve("profiles"))){check(stream.noneMatch(path->path.toString().endsWith(".tmp")));}
            check(manager.list().size()==31);
        }finally{
            // Only this test's own temporary directory, no FOLLOW_LINKS or user profile tree.
            try(var paths=Files.walk(temp)){for(Path path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}
        }
        System.out.println("PASS "+checks+" local profile validation/filesystem contracts; not game/native-platform/release acceptance");
    }
}
