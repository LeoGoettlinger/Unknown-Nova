package dev.unknownnova.core.profiles;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.timers.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** One explicit snapshot format for Nova settings/favorites/durations. No enabled state,
 * running clocks, remaining time, input bindings, account data or donor config trees.
 */
public final class ProfileManager {
    private final ModuleRegistry modules;
    private final ProgressTimerModule timers;
    private final Set<String> favorites;
    private final ProfileStore store;
    private long loadGeneration;
    /** Invalidate pending local reviews at connection/world lifecycle boundaries. */
    public void invalidateLoadReviews(){modules.definitions();loadGeneration++;}
    private List<Long> loadStamp(){
        var stamp=new ArrayList<Long>();stamp.add(loadGeneration);stamp.add(modules.revision());stamp.add(timers.timers().revision());
        settings().values().forEach(s->stamp.add(s.revision()));
        if(favorites instanceof RevisionSet<?> tracked)stamp.add(tracked.revision());
        return List.copyOf(stamp);
    }
    /** Explicit additive compatibility only; never arbitrary missing keys/modules or donor imports. */
    private static final Set<String> NEW_MODULE_FAVORITES=Set.of("favorite.triggerbot","favorite.anchor-macro","favorite.aim-assist","favorite.fly","favorite.freecam","favorite.armor-condition","favorite.air-supply","favorite.effect-timers","favorite.heading-hud","favorite.recovery-position","favorite.attack-cooldown","favorite.food-info","favorite.enchantment-hud","favorite.container-summary","favorite.ammo-reserve","favorite.item-use-hud","favorite.chunk-position","favorite.inventory-summary","favorite.keystrokes","favorite.session-timer","favorite.world-clock","favorite.fps-hud","favorite.connection-hud","favorite.item-counter","favorite.experience-hud","favorite.weather-hud","favorite.mount-hud","favorite.bow-charge","favorite.movement-odometer","favorite.target-hud","favorite.held-cooldowns","favorite.fall-monitor","favorite.glide-hud","favorite.inventory-delta","favorite.fishing-hud");
    private static final Set<String> ADDITIVE_KEYS=Set.of(
        "setting.time-changer.fog-environment-range","setting.time-changer.fog-environment-near","setting.time-changer.fog-environment-far","setting.time-changer.fog-render-range","setting.time-changer.fog-render-near","setting.time-changer.fog-render-far","setting.time-changer.fog-sky-range","setting.time-changer.fog-sky-end","setting.time-changer.fog-cloud-range","setting.time-changer.fog-cloud-end","setting.time-changer.fog-final-color","setting.time-changer.fog-final-red","setting.time-changer.fog-final-green","setting.time-changer.fog-final-blue","setting.time-changer.fog-final-alpha","setting.time-changer.fog-background-color","setting.time-changer.fog-background-red","setting.time-changer.fog-background-green","setting.time-changer.fog-background-blue","setting.time-changer.fog-background-alpha",
        "setting.freecam.stay-sneaking","setting.freecam.static-view","setting.freecam.exit-teleport","setting.freecam.exit-requested-move","setting.freecam.interpolate-rotation","setting.freecam.middle-click-camera-jump","setting.freecam.camera-jump-range",
        "setting.camera-comfort.nausea","setting.camera-comfort.totem-animation","setting.camera-comfort.weather","setting.camera-comfort.blindness-fog","setting.camera-comfort.darkness-fog","setting.camera-comfort.distance-fog",
        "setting.hud-privacy.crosshair","setting.hud-privacy.potion-icons","setting.hud-privacy.vignette","setting.hud-privacy.spyglass-overlay","setting.hud-privacy.titles-only","setting.hud-privacy.held-item-name",
        "setting.camera-comfort.fire-overlay","setting.camera-comfort.liquid-overlay","setting.camera-comfort.in-wall-overlay","setting.camera-comfort.portal-overlay","setting.camera-comfort.pumpkin-overlay","setting.camera-comfort.powdered-snow-overlay",
        "setting.player-esp.entity-filter","setting.player-esp.entity-list","setting.player-esp.crystals","setting.player-esp.projectiles","setting.player-esp.vehicles","setting.player-esp.include-self","setting.player-esp.color-mode","setting.player-esp.red","setting.player-esp.green","setting.player-esp.blue","setting.player-esp.color-priority","setting.player-esp.friends","setting.player-esp.friend-red","setting.player-esp.friend-green","setting.player-esp.friend-blue","setting.player-esp.invisible-red","setting.player-esp.invisible-green","setting.player-esp.invisible-blue","setting.player-esp.hurt-red","setting.player-esp.hurt-green","setting.player-esp.hurt-blue","setting.player-esp.highlight-target","setting.player-esp.target-red","setting.player-esp.target-green","setting.player-esp.target-blue","setting.freecam.reload-terrain",
        "setting.freecam.motion-model","setting.freecam.scroll-sensitivity","setting.freecam.exit-damage","setting.freecam.exit-move","setting.freecam.exit-liquid","setting.freecam.show-hands","setting.freecam.terrain-through-walls","setting.time-changer.clock-mode","setting.time-changer.time-preset","setting.time-changer.absolute-time","setting.time-changer.sky-color","setting.time-changer.sky-red","setting.time-changer.sky-green","setting.time-changer.sky-blue","setting.time-changer.cloud-color","setting.time-changer.cloud-red","setting.time-changer.cloud-green","setting.time-changer.cloud-blue","setting.time-changer.fog-color","setting.time-changer.fog-red","setting.time-changer.fog-green","setting.time-changer.fog-blue","setting.time-changer.skylight-color","setting.time-changer.skylight-red","setting.time-changer.skylight-green","setting.time-changer.skylight-blue","setting.auto-totem.offhand-policy","setting.auto-totem.smart-health","setting.auto-totem.smart-elytra","setting.auto-totem.missing-armor","setting.auto-totem.preferred-item","setting.auto-totem.sword-gapple","setting.auto-totem.restore-offhand","setting.auto-totem.restore-delay","setting.auto-replenish.empty-offhand","setting.auto-replenish.unstackable","setting.auto-replenish.same-enchantments","setting.auto-replenish.search-hotbar","setting.auto-replenish.excluded-items","setting.auto-replenish.reserve-order","setting.auto-replenish.timing-mode","setting.auto-replenish.delay-millis","setting.sprint.sprint-model","setting.sprint.stationary","setting.sprint.donor-water-stop","setting.sprint.ignore-blindness","setting.sprint.ignore-hunger","setting.sprint.ignore-collision","setting.sprint.stop-sneaking","setting.sprint.stop-using-item","setting.sprint.keep-sprint","setting.sprint.unsprint-on-hit","setting.auto-tool.consider-inventory","setting.auto-tool.inventory-start-min-ms","setting.auto-tool.inventory-start-max-ms","setting.auto-tool.inventory-click-min-ms","setting.auto-tool.inventory-click-max-ms","setting.auto-tool.inventory-no-movement","setting.auto-tool.inventory-no-rotation","setting.auto-tool.inventory-not-breaking","setting.auto-tool.require-near-bed","setting.auto-tool.bed-distance","setting.auto-tool.selection-mode","setting.auto-tool.static-slot","setting.auto-tool.enchant-preference","setting.auto-tool.silk-touch-ender-chest","setting.auto-tool.fortune-ores-crops","setting.auto-tool.anti-break","setting.auto-tool.ignore-durability","setting.auto-tool.anti-break-percent","setting.auto-tool.switch-delay","setting.auto-tool.switch-back-delay","setting.auto-tool.item-list-mode","setting.auto-tool.block-list-mode","setting.auto-tool.item-list","setting.auto-tool.block-list","setting.auto-tool.silk-handler","setting.auto-tool.silk-list-mode","setting.auto-tool.silk-blocks","setting.auto-tool.require-sneaking","setting.auto-tool.not-during-combat","setting.zoom.zoom-model","setting.zoom.meteor-factor","setting.zoom.target-fov","setting.zoom.scroll-sensitivity","setting.zoom.scroll-speed","setting.zoom.duration-factor","setting.zoom.smooth","setting.zoom.scroll","setting.zoom.cinematic","setting.zoom.hide-hud","setting.zoom.show-hands","setting.zoom.easing","setting.auto-respawn.instant-screen","setting.auto-totem.mode","setting.auto-totem.hotbar-refill","setting.auto-totem.hotbar-slot","setting.auto-totem.reaction-delay","setting.auto-totem.swap-delay","setting.auto-totem.close-delay","setting.auto-totem.switch-back-delay","setting.auto-totem.jitter","setting.fullbright.mode","setting.fullbright.light-type","setting.fullbright.minimum-light-level","setting.fullbright.brightness","favorite.triggerbot","favorite.anchor-macro","setting.triggerbot.reaction","setting.triggerbot.jitter","setting.triggerbot.crits","setting.triggerbot.hold-attack","setting.triggerbot.skip-shielding","setting.triggerbot.players","setting.triggerbot.hostiles","setting.triggerbot.passives","setting.triggerbot.invisible","setting.triggerbot.skip-friends","setting.triggerbot.any-item","setting.triggerbot.swords","setting.triggerbot.axes","setting.triggerbot.mace","setting.triggerbot.friends","setting.anchor-macro.mode","setting.anchor-macro.safety-slot","setting.anchor-macro.switch-delay","setting.anchor-macro.charge-delay","setting.anchor-macro.explode-delay","setting.anchor-macro.cycle-delay","setting.anchor-macro.place-delay","setting.anchor-macro.double-anchor","setting.anchor-macro.safe-anchor","setting.anchor-macro.guard-slot","setting.anchor-macro.if-unguarded","setting.anchor-macro.switch-back","setting.anchor-macro.switch-back-delay","setting.anchor-macro.jitter","favorite.aim-assist","favorite.fly","setting.aim-assist.target-mode","setting.aim-assist.aim-part","setting.aim-assist.range","setting.aim-assist.fov","setting.aim-assist.speed","setting.aim-assist.through-walls","setting.aim-assist.swords","setting.aim-assist.axes","setting.aim-assist.mace","setting.aim-assist.spears-and-tridents","setting.aim-assist.everything","favorite.freecam","setting.freecam.speed","setting.freecam.boost",
        "favorite.armor-condition","setting.armor-condition.warning-percent","setting.armor-condition.hud-x","setting.armor-condition.hud-y","favorite.air-supply","setting.air-supply.bubbles","setting.air-supply.hud-x","setting.air-supply.hud-y","favorite.effect-timers","setting.effect-timers.rows","setting.effect-timers.hud-x","setting.effect-timers.hud-y","favorite.heading-hud","setting.heading-hud.vector","setting.heading-hud.hud-x","setting.heading-hud.hud-y","favorite.recovery-position","setting.recovery-position.horizontal","setting.recovery-position.hud-x","setting.recovery-position.hud-y","favorite.attack-cooldown","setting.attack-cooldown.threshold-percent","setting.attack-cooldown.hud-x","setting.attack-cooldown.hud-y",
        "favorite.food-info","setting.food-info.saturation","setting.food-info.hud-x","setting.food-info.hud-y","favorite.enchantment-hud","setting.enchantment-hud.rows","setting.enchantment-hud.hud-x","setting.enchantment-hud.hud-y","favorite.container-summary","setting.container-summary.show-types","setting.container-summary.hud-x","setting.container-summary.hud-y","favorite.ammo-reserve","setting.ammo-reserve.offhand","setting.ammo-reserve.hud-x","setting.ammo-reserve.hud-y","favorite.item-use-hud","setting.item-use-hud.remaining","setting.item-use-hud.hud-x","setting.item-use-hud.hud-y","favorite.chunk-position","setting.chunk-position.region","setting.chunk-position.hud-x","setting.chunk-position.hud-y",
        "setting.item-counter.all-items","setting.item-counter.reserve-minimum","setting.experience-hud.goal-levels","setting.weather-hud.signal-history","setting.mount-hud.trip-meter","setting.bow-charge.draw-guide","setting.bow-charge.guide-percent",
        "setting.target-hud.session-summary","setting.held-cooldowns.session-summary","setting.fall-monitor.session-summary","setting.glide-hud.session-summary","setting.inventory-delta.session-summary","setting.fishing-hud.session-summary",
        "favorite.target-hud","setting.target-hud.health","setting.target-hud.hud-x","setting.target-hud.hud-y","favorite.held-cooldowns","setting.held-cooldowns.offhand","setting.held-cooldowns.hud-x","setting.held-cooldowns.hud-y","favorite.fall-monitor","setting.fall-monitor.only-airborne","setting.fall-monitor.warning-blocks","setting.fall-monitor.hud-x","setting.fall-monitor.hud-y","favorite.glide-hud","setting.glide-hud.ratio","setting.glide-hud.hud-x","setting.glide-hud.hud-y","favorite.inventory-delta","setting.inventory-delta.hotbar","setting.inventory-delta.hud-x","setting.inventory-delta.hud-y","favorite.fishing-hud","setting.fishing-hud.details","setting.fishing-hud.hud-x","setting.fishing-hud.hud-y",
        "favorite.item-counter","setting.item-counter.item-index","setting.item-counter.include-offhand","setting.item-counter.hud-x","setting.item-counter.hud-y","favorite.experience-hud","setting.experience-hud.approximate-points","setting.experience-hud.hud-x","setting.experience-hud.hud-y","favorite.weather-hud","setting.weather-hud.hud-x","setting.weather-hud.hud-y","favorite.mount-hud","setting.mount-hud.motion","setting.mount-hud.hud-x","setting.mount-hud.hud-y","favorite.bow-charge","setting.bow-charge.warning-percent","setting.bow-charge.hud-x","setting.bow-charge.hud-y","favorite.movement-odometer","setting.movement-odometer.max-step","setting.movement-odometer.hud-x","setting.movement-odometer.hud-y",
        "setting.status-hud.health-warning-percent","setting.status-hud.effect-category","setting.status-hud.attack-cooldown","setting.tnt-timer.proximity-warning","setting.break-progress.target-details","setting.world-info.chunk-details",
        "setting.inventory-summary.slot-breakdown","setting.keystrokes.movement-state","setting.session-timer.count-menus","setting.session-timer.only-focused","setting.world-clock.cycle-details","setting.fps-hud.statistics","setting.connection-hud.warning-ms",
        "favorite.inventory-summary","setting.inventory-summary.hud-x","setting.inventory-summary.hud-y","favorite.keystrokes","setting.keystrokes.hud-x","setting.keystrokes.hud-y","favorite.session-timer","setting.session-timer.hud-x","setting.session-timer.hud-y","favorite.world-clock","setting.world-clock.hud-x","setting.world-clock.hud-y","favorite.fps-hud","setting.fps-hud.hud-x","setting.fps-hud.hud-y","favorite.connection-hud","setting.connection-hud.hud-x","setting.connection-hud.hud-y",
        "setting.progress-timers.hud-scale","setting.progress-timers.hud-palette","setting.progress-timers.hud-opacity",
        "setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning",
        "setting.zoom.transition-millis","setting.status-hud.equipment-durability","setting.status-hud.equipment-warning-percent",
        "setting.tnt-timer.fuse-first","setting.tnt-timer.warning-ticks",
        "setting.sound-detector.hud","setting.sound-detector.x-percent","setting.sound-detector.y-percent",
        "setting.sound-detector.hud-rows","setting.sound-detector.direction","setting.sound-detector.coordinates",
        "setting.amethyst-scanner.budding","setting.amethyst-scanner.clusters","setting.amethyst-scanner.buds","setting.amethyst-scanner.outlines",
        "setting.amethyst-scanner.storage","setting.amethyst-scanner.ores","setting.amethyst-scanner.spawners",
        "setting.auto-replenish.empty-hotbar","setting.auto-replenish.offhand-stacks",
        "setting.auto-tool.creative","setting.auto-respawn.only-focused","setting.auto-respawn.death-waypoint",
        "setting.hud-privacy.chat","setting.hud-privacy.boss-bars","setting.hud-privacy.messages","setting.hud-privacy.nova-hud");
    private static final List<String> TIMER_KEYS=List.of("timer.duration-a","timer.duration-b","timer.duration-c");
    public ProfileManager(ModuleRegistry modules,ProgressTimerModule timers,Set<String> favorites,ProfileStore store){
        this.modules=Objects.requireNonNull(modules);this.timers=Objects.requireNonNull(timers);this.favorites=Objects.requireNonNull(favorites);this.store=Objects.requireNonNull(store);
    }
    public List<String> list()throws IOException{modules.definitions();return store.list();}
    private Map<String,Setting<?>> settings(){
        var result=new TreeMap<String,Setting<?>>();
        for(var module:modules.definitions())for(var setting:module.settings())result.put("setting."+module.id()+"."+setting.id(),setting);
        return result;
    }
    private static boolean resourceKey(String key){return Set.of("setting.player-esp.entity-list","setting.auto-tool.item-list","setting.auto-tool.block-list","setting.auto-tool.silk-blocks","setting.auto-replenish.excluded-items").contains(key);}
    private static String encode(Object value){return encode(value,false);}
    private static String encode(Object value,boolean resourceIds){
        if(resourceIds && value instanceof String ids && ids.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(ids)))return "r:"+(ids.isEmpty()?"-":ids.replace(", ",","));
        if(value instanceof Boolean)return "b:"+value;
        if(value instanceof Integer)return "i:"+value;
        if(value instanceof Double number && Double.isFinite(number))return "d:"+value;
        if(value instanceof String names && names.equals(dev.unknownnova.core.features.combined.CombatRules.cleanFriends(names)))return "n:"+(names.isEmpty()?"-":names.replace(", ","."));
        throw new IllegalArgumentException("Nicht unterstützter Setting-Typ");
    }
    public byte[] snapshot(){
        var result=new TreeMap<String,String>();settings().forEach((key,setting)->result.put(key,encode(setting.value(),resourceKey(key))));
        for(var definition:modules.definitions())result.put("favorite."+definition.id(),"b:"+favorites.contains(definition.id()));
        for(int i=0;i<CountdownTimers.COUNT;i++)result.put(TIMER_KEYS.get(i),"i:"+timers.timers().durationSeconds(i));
        return ProfileCodec.encode(result);
    }
    private static Object parse(String text,Object current){return parse(text,current,false);}
    private static Object parse(String text,Object current,boolean resourceIds){
        if(resourceIds){
            if(current instanceof String && text.startsWith("r:")){
                String ids=text.equals("r:-")?"":text.substring(2).replace(",",", ");
                if(ids.equals(dev.unknownnova.core.features.combined.ToolRules.cleanIds(ids)) && encode(ids,true).equals(text))return ids;
            }
            throw new IllegalArgumentException("Registry-ID-Profiltyp erwartet");
        }
        if(current instanceof Boolean){if(text.equals("b:true"))return true;if(text.equals("b:false"))return false;}
        else if(current instanceof Integer && text.matches("i:-?(?:0|[1-9][0-9]*)"))return Integer.valueOf(text.substring(2));
        else if(current instanceof Double && text.startsWith("d:")){
            double number=Double.parseDouble(text.substring(2));if(Double.isFinite(number))return number;
        }
        if(current instanceof String && text.startsWith("n:")){
            String names=text.equals("n:-")?"":text.substring(2).replace(".",", ");
            if(names.length()<=640 && names.equals(dev.unknownnova.core.features.combined.CombatRules.cleanFriends(names)) && encode(names).equals(text))return names;
        }
        throw new IllegalArgumentException("Profiltyp/-wert passt nicht zur installierten Nova-Version");
    }
    @SuppressWarnings("unchecked") private static <T> Runnable prepare(Setting<T> setting,Object value){
        T candidate=(T)value;setting.validate(candidate);return ()->setting.set(candidate);
    }
    private record Plan(List<Runnable> changes,Set<String> favorites,int[] durations) {}
    private Plan validate(byte[] bytes){
        // The same pure planner protects load, clipboard transfers and stored-profile copies.
        var incoming=ProfileCodec.decode(bytes);var expected=ProfileCodec.decode(snapshot());
        if(!incoming.keySet().equals(expected.keySet()))throw new IllegalArgumentException("Profil passt nicht zu diesen Nova-Settings");
        var changes=new ArrayList<Runnable>();
        for(var entry:settings().entrySet())changes.add(prepare(entry.getValue(),parse(incoming.get(entry.getKey()),entry.getValue().value(),resourceKey(entry.getKey()))));
        var nextFavorites=new HashSet<String>();
        for(var definition:modules.definitions())if((Boolean)parse(incoming.get("favorite."+definition.id()),false))nextFavorites.add(definition.id());
        int[] durations=new int[CountdownTimers.COUNT];
        for(int i=0;i<durations.length;i++){
            durations[i]=(Integer)parse(incoming.get(TIMER_KEYS.get(i)),0);
            if(durations[i]<1 || durations[i]>CountdownTimers.MAX_SECONDS)throw new IllegalArgumentException("Ungültige Timerdauer");
        }
        return new Plan(changes,nextFavorites,durations);
    }
    public void apply(byte[] bytes){
        var plan=validate(bytes);var durations=plan.durations();
        for(var definition:modules.definitions())if(modules.state(definition.id())!=ModuleRegistry.State.DISABLED)
            throw new IllegalStateException("Vor dem Laden alle Module ausschalten und Fehler explizit zurücksetzen");
        for(int i=0;i<durations.length;i++)if(timers.timers().running(i))throw new IllegalStateException("Vor dem Laden Timer pausieren");
        plan.changes().forEach(Runnable::run);
        for(int i=0;i<durations.length;i++)timers.timers().setDurationSeconds(i,durations[i]);
        favorites.clear();favorites.addAll(plan.favorites());
    }
    public record Difference(String key,String before,String after){}
    /** Captured strict source and current baseline, bound to this manager. No file reread on apply. */
    public static final class LoadReview {
        private final ProfileManager owner;private final byte[] baseline,source;
        private final List<Difference> differences;
        private final List<Long> stamp;
        private boolean used;
        private LoadReview(ProfileManager owner,byte[] baseline,byte[] source){
            this.owner=owner;this.baseline=baseline.clone();this.source=source.clone();this.stamp=owner.loadStamp();
            var before=ProfileCodec.decode(baseline);var after=ProfileCodec.decode(source);var result=new ArrayList<Difference>();
            for(var key:new TreeSet<>(before.keySet()))if(!before.get(key).equals(after.get(key)))result.add(new Difference(key,before.get(key),after.get(key)));
            differences=List.copyOf(result);
        }
        public List<Difference> differences(){return differences;}
        public boolean current(){owner.modules.definitions();if(!used && (!stamp.equals(owner.loadStamp()) || !Arrays.equals(baseline,owner.snapshot())))used=true;return !used;}
    }
    public LoadReview prepareLoad(String source)throws IOException{
        modules.definitions();var captured=transfer(store.read(source));return new LoadReview(this,snapshot(),captured.bytes);
    }
    public boolean canApply(){
        for(var definition:modules.definitions())if(modules.state(definition.id())!=ModuleRegistry.State.DISABLED)return false;
        for(int i=0;i<CountdownTimers.COUNT;i++)if(timers.timers().running(i))return false;
        return true;
    }
    /** One-shot, strict and conflict-aware. Busy failures never disable modules or pause timers. */
    public boolean applyReview(LoadReview review){
        modules.definitions();if(review==null || review.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Ladeprüfung");
        boolean current=review.current();review.used=true;if(!current)return false;
        apply(review.source);return true;
    }
    /** Immutable comparison of two validated saved snapshots; no session baseline or application. */
    public record Comparison(String left,String right,List<Difference> differences){
        public Comparison{ProfileCodec.name(left);ProfileCodec.name(right);differences=List.copyOf(differences);}
    }
    private static List<Difference> differences(byte[] left,byte[] right){
        var a=ProfileCodec.decode(left);var b=ProfileCodec.decode(right);var result=new ArrayList<Difference>();
        for(var key:new TreeSet<>(a.keySet()))if(!a.get(key).equals(b.get(key)))result.add(new Difference(key,a.get(key),b.get(key)));
        return List.copyOf(result);
    }
    public Comparison compareSaved(String left,String right)throws IOException{
        modules.definitions();var leftFile=store.capture(left);var rightFile=left.equals(right)?leftFile:store.capture(right);
        if(!leftFile.present() || !rightFile.present())throw new java.nio.file.NoSuchFileException("Vergleichsprofil fehlt");
        var a=transfer(leftFile.bytes());var b=leftFile==rightFile?a:transfer(rightFile.bytes());
        return new Comparison(left,right,differences(a.bytes,b.bytes));
    }
    /** One-shot save/delete plan, captured destination revision and source bytes; never a load. */
    public static final class FileReview {
        private final ProfileManager owner;
        private final ProfileStore.Captured file;
        private final byte[] replacement,baseline;
        private final List<Long> stamp;
        private final List<Difference> differences;
        private final String name;
        private boolean used;
        private FileReview(ProfileManager owner,String name,ProfileStore.Captured file,byte[] replacement){
            this.owner=owner;this.name=name;this.file=file;this.replacement=replacement==null?null:replacement.clone();
            baseline=owner.snapshot();stamp=owner.loadStamp();
            List<Difference> diff=List.of();
            // A bounded corrupt/legacy file may be explicitly removed/replaced, never loaded.
            if(file.present() && replacement!=null)try{owner.validate(file.bytes());diff=ProfileManager.differences(file.bytes(),replacement);}catch(IllegalArgumentException invalid){}
            differences=diff;
        }
        public String name(){return name;}
        public boolean deleting(){return replacement==null;}
        public boolean replacing(){return file.present() && replacement!=null;}
        public int previousBytes(){return file.size();}
        public int nextBytes(){return replacement==null?0:replacement.length;}
        public List<Difference> differences(){return differences;}
        public boolean current(){
            owner.modules.definitions();if(!used && (!stamp.equals(owner.loadStamp()) || !Arrays.equals(baseline,owner.snapshot())))used=true;
            return !used;
        }
    }
    public FileReview prepareSave(String name)throws IOException{modules.definitions();ProfileCodec.name(name);return new FileReview(this,name,store.capture(name),snapshot());}
    public FileReview prepareDelete(String name)throws IOException{
        modules.definitions();ProfileCodec.name(name);var captured=store.capture(name);
        if(!captured.present())throw new java.nio.file.NoSuchFileException(name);
        return new FileReview(this,name,captured,null);
    }
    public boolean commitFileReview(FileReview review)throws IOException{
        modules.definitions();if(review==null || review.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Dateiprüfung");
        boolean current=review.current();review.used=true;if(!current)return false;
        store.commit(review.file,review.replacement);return true;
    }
    /** Immutable staged bytes, never a live reference to the clipboard/file or a load request. */
    public record Addition(String key,String encodedDefault) {}
    public static final class Transfer {
        private final byte[] bytes;
        private final int entries;
        private final List<Addition> additions;
        private Transfer(byte[] bytes){this(bytes,List.of());}
        private Transfer(byte[] bytes,List<Addition> additions){this.bytes=bytes.clone();entries=ProfileCodec.decode(bytes).size();this.additions=List.copyOf(additions);}
        public List<Addition> additions(){return additions;}
        public int size(){return bytes.length;}
        public int entries(){return entries;}
    }
    private Transfer transfer(byte[] bytes){validate(bytes);return new Transfer(ProfileCodec.encode(ProfileCodec.decode(bytes)));}
    private byte[] importBytes(String text){
        modules.definitions();
        if(text==null || text.length()>ProfileCodec.MAX_BYTES)throw new IllegalArgumentException("Profiltext zu groß/fehlend");
        // Never silently replace non-ASCII characters (including unpaired surrogates) on conversion.
        for(int i=0;i<text.length();i++)if(text.charAt(i)>127)throw new IllegalArgumentException("Nur Nova-ASCII-Profiltext");
        return text.getBytes(StandardCharsets.US_ASCII);
    }
    public Transfer prepareImport(String text){return transfer(importBytes(text));}
    private Transfer upgrade(byte[] bytes){
        modules.definitions();
        var incoming=new TreeMap<>(ProfileCodec.decode(bytes));var expected=ProfileCodec.decode(snapshot());
        if(!expected.keySet().containsAll(incoming.keySet()))throw new IllegalArgumentException("Unbekannte/entfernte Profilschlüssel: keine Ergänzung");
        var missing=new TreeSet<>(expected.keySet());missing.removeAll(incoming.keySet());
        if(missing.isEmpty() || !ADDITIVE_KEYS.containsAll(missing))throw new IllegalArgumentException("Keine bekannte ergänzbare Nova-Version; exakt prüfen oder andere Quelle wählen");
        var installed=settings();var additions=new ArrayList<Addition>();
        for(String key:missing){
            var setting=installed.get(key);
            if(setting==null && !NEW_MODULE_FAVORITES.contains(key))throw new IllegalArgumentException("Ergänzung nur für installierte Einstellungen/bekannte neue Favoriten");
            String value=setting==null?"b:false":encode(setting.initialValue(),resourceKey(key));incoming.put(key,value);additions.add(new Addition(key,value));
        }
        byte[] merged=ProfileCodec.encode(incoming);validate(merged);
        return new Transfer(merged,additions);
    }
    /** Preview only. Strict apply/load/import paths above remain unchanged. */
    public Transfer prepareUpgrade(String text){return upgrade(importBytes(text));}
    public Transfer prepareSavedUpgrade(String source)throws IOException{modules.definitions();return upgrade(store.read(source));}
    public Transfer prepareCopy(String source)throws IOException{modules.definitions();return transfer(store.read(source));}
    public String exportText(String source)throws IOException{return new String(prepareCopy(source).bytes,StandardCharsets.US_ASCII);}
    /** Create only; a destination created since preview must also fail, never be replaced. No apply. */
    public void writeTransfer(String target,Transfer staged)throws IOException{
        modules.definitions();ProfileCodec.name(target);Objects.requireNonNull(staged);validate(staged.bytes);
        store.save(target,staged.bytes,false);
    }
    public void save(String name,boolean replace)throws IOException{store.save(name,snapshot(),replace);}
    public void load(String name)throws IOException{modules.definitions();apply(store.read(name));}
    public void delete(String name)throws IOException{modules.definitions();store.delete(name);}
    public void disableAll(){for(var definition:modules.definitions())if(modules.state(definition.id())==ModuleRegistry.State.ENABLED)modules.disable(definition.id());}
}
