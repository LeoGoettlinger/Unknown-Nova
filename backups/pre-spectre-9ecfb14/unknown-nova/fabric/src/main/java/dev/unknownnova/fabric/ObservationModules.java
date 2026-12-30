package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.ObservationRules;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Donut behavior references (MIT); own passive Nova implementation, no packet/probe/backend hooks. */
final class ObservationModules {
    static final List<String> IDS=List.of("staff-detector","amethyst-scanner");
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry registry;
    private final Staff staff=new Staff();
    private final Scanner scanner=new Scanner();
    private final ObservationRules.Watch watch=new ObservationRules.Watch();
    private final ObservationRules.Amethyst scan=new ObservationRules.Amethyst();
    private int maxReads,reads;
    private final AmethystOverlay overlay;
    private List<dev.unknownnova.core.features.combined.AmethystMarkers.Line> markerLines=List.of();
    ObservationRules.ScanResult markedResult;
    List<dev.unknownnova.core.features.combined.AmethystMarkers.Line> markerLines(){return markerLines;}
    AmethystOverlay overlay(){return overlay;}
    boolean showOutlines(){return registry.state("amethyst-scanner")==ModuleRegistry.State.ENABLED && scanner.outlines.value();}
    void closeRendering(){overlay.close();}
    private void clearScan(){scan.clear();clearMarkers();}
    private void clearMarkers(){markerLines=List.of();markedResult=null;overlay.invalidate();}
    ObservationModules(ModuleRegistry registry){this.registry=registry;registry.register(staff);registry.register(scanner);overlay=new AmethystOverlay(this);}
    ObservationRules.Watch watch(){return watch;}
    ObservationRules.ScanResult result(){return scan.result();}
    boolean collecting(){return scan.collecting();}
    int progress(){return scan.progress();}
    int reads(){return reads;}
    int maxReads(){return maxReads;}
    ModuleRegistry.State state(String id){return registry.state(id);}
    void worldChanged(){
        for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);
        watch.clear();clearScan();
    }
    private boolean ready(){return mc.level!=null && mc.player!=null && mc.getConnection()!=null;}
    private abstract static class Base implements ClientModule {
        private final ModuleDefinition definition;
        Base(String id,String title,String description,Setting<?>...settings){definition=new ModuleDefinition(id,title,description,Category.UTILITY,List.of(settings));}
        public ModuleDefinition definition(){return definition;}
    }
    private final class Staff extends Base {
        private final Setting<Integer> interval;
        private int cooldown;
        Staff(){this(Setting.integer("sample-ticks","Profil-Abstand in Ticks",20,5,100));}
        Staff(Setting<Integer> interval){
            super("staff-detector","Staff Detector","Manuelle RAM-Liste: nur empfangene Spielerprofile. Kein Rangbeweis, keine Vanish-/Offline-Erkennung; Liste unter Beobachtungen.",interval);this.interval=interval;
        }
        public void onEnable(ModuleScope scope){cooldown=0;watch.clearSamples();}
        public void onTick(){
            if(!ready()){watch.clearSamples();cooldown=0;return;}
            if(cooldown>0){cooldown--;return;}cooldown=interval.value()-1;
            var received=mc.getConnection().getOnlinePlayers();
            if(received.size()>ObservationRules.Watch.MAX_PROFILES){watch.clearSamples();return;}
            var profiles=new ArrayList<ObservationRules.Profile>();
            for(var info:received){
                var p=info.getProfile();
                // Vanilla/modded profiles may lack a standard username. Ignore, never guess identities.
                if(p.name()!=null && p.name().matches("[A-Za-z0-9_]{1,16}"))profiles.add(new ObservationRules.Profile(p.id(),p.name(),info.getGameMode()==GameType.SPECTATOR));
            }
            watch.sample(profiles);
        }
        public void onDisable(){cooldown=0;watch.clearSamples();}
    }
    private final class Scanner extends Base {
        private final Setting<Integer> radius,refresh;
        private final Setting<Boolean> budding,clusters,buds,outlines,storage,ores,spawners;
        private int cooldown,mask=-1;
        Scanner(){this(Setting.integer("radius","Würfel-Radius (1–16)",4,1,16),Setting.integer("refresh-ticks","Pause zwischen Scans (Ticks)",40,20,200),Setting.flag("budding","Knospender Amethyst",true),Setting.flag("clusters","Volle Cluster",true),Setting.flag("buds","Kleine/mittlere/große Knospen",false),Setting.flag("outlines","Farbige Weltkonturen (Tiefentest)",true),Setting.flag("storage","Lagerblöcke",false),Setting.flag("ores","Diamant/Smaragd/Antiker Schrott",false),Setting.flag("spawners","Spawner",false));}
        Scanner(Setting<Integer> radius,Setting<Integer> refresh,Setting<Boolean> budding,Setting<Boolean> clusters,Setting<Boolean> buds,Setting<Boolean> outlines,Setting<Boolean> storage,Setting<Boolean> ores,Setting<Boolean> spawners){
            super("amethyst-scanner","Block ESP / Amethyst","Geladene Lager-/Erz-/Spawner- und Amethyst-Funde, nächste 32 gemeinsam. Max. 128 Positionen/Tick; Tiefentest, keine Geoden-/Basis- oder Serverdaten-Garantie.",radius,refresh,budding,clusters,buds,outlines,storage,ores,spawners);this.radius=radius;this.refresh=refresh;this.budding=budding;this.clusters=clusters;this.buds=buds;this.outlines=outlines;this.storage=storage;this.ores=ores;this.spawners=spawners;
        }
        public void onEnable(ModuleScope scope){clearScan();cooldown=0;mask=-1;}
        public void onTick(){
            if(!ready()){clearScan();cooldown=0;return;}
            if(mc.isPaused())return;
            int selected=(budding.value()?1:0)|(clusters.value()?2:0)|(buds.value()?4:0)|(storage.value()?8:0)|(ores.value()?16:0)|(spawners.value()?32:0);
            if(mask!=selected){clearScan();mask=selected;cooldown=0;}
            if(selected==0){clearScan();return;}
            var pos=mc.player.blockPosition();
            if(!scan.centeredAt(pos.getX(),pos.getY(),pos.getZ(),radius.value())){scan.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());clearMarkers();cooldown=0;}
            else if(!scan.collecting() && ++cooldown>=refresh.value()){scan.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());clearMarkers();cooldown=0;}
            int count=scan.step((x,y,z)->{
                var sample=new net.minecraft.core.BlockPos(x,y,z);var level=mc.level;
                if(level.isOutsideBuildHeight(sample) || !level.hasChunkAt(sample))return -1;
                var block=level.getBlockState(sample);
                if(budding.value() && block.is(Blocks.BUDDING_AMETHYST))return 1;
                if(clusters.value() && block.is(Blocks.AMETHYST_CLUSTER))return 2;
                if(buds.value()){
                    if(block.is(Blocks.SMALL_AMETHYST_BUD))return 3;
                    if(block.is(Blocks.MEDIUM_AMETHYST_BUD))return 4;
                    if(block.is(Blocks.LARGE_AMETHYST_BUD))return 5;
                }
                if(storage.value()){
                    if(block.is(Blocks.CHEST) || block.is(Blocks.TRAPPED_CHEST))return ObservationRules.Kind.CHEST.code();
                    if(block.is(Blocks.ENDER_CHEST))return ObservationRules.Kind.ENDER_CHEST.code();
                    if(block.is(Blocks.BARREL))return ObservationRules.Kind.BARREL.code();
                    if(block.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock)return ObservationRules.Kind.SHULKER.code();
                    if(block.is(Blocks.HOPPER))return ObservationRules.Kind.HOPPER.code();
                }
                if(ores.value()){
                    if(block.is(Blocks.DIAMOND_ORE) || block.is(Blocks.DEEPSLATE_DIAMOND_ORE))return ObservationRules.Kind.DIAMOND.code();
                    if(block.is(Blocks.EMERALD_ORE) || block.is(Blocks.DEEPSLATE_EMERALD_ORE))return ObservationRules.Kind.EMERALD.code();
                    if(block.is(Blocks.ANCIENT_DEBRIS))return ObservationRules.Kind.ANCIENT_DEBRIS.code();
                }
                if(spawners.value() && block.is(Blocks.SPAWNER))return ObservationRules.Kind.SPAWNER.code();
                return 0;
            });
            reads+=count;maxReads=Math.max(maxReads,count);
            if(scan.result()!=markedResult){markedResult=scan.result();markerLines=markedResult==null?List.of():dev.unknownnova.core.features.combined.AmethystMarkers.lines(markedResult.hits());}
        }
        public void onDisable(){clearScan();cooldown=0;mask=-1;}
    }
}
