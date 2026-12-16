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
    ObservationModules(ModuleRegistry registry){this.registry=registry;registry.register(staff);registry.register(scanner);}
    ObservationRules.Watch watch(){return watch;}
    ObservationRules.ScanResult result(){return scan.result();}
    boolean collecting(){return scan.collecting();}
    int progress(){return scan.progress();}
    int reads(){return reads;}
    int maxReads(){return maxReads;}
    ModuleRegistry.State state(String id){return registry.state(id);}
    void worldChanged(){
        for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);
        watch.clear();scan.clear();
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
        private int cooldown;
        Scanner(){this(Setting.integer("radius","Würfel-Radius (1–8)",4,1,8),Setting.integer("refresh-ticks","Pause zwischen Scans (Ticks)",40,20,200));}
        Scanner(Setting<Integer> radius,Setting<Integer> refresh){
            super("amethyst-scanner","Amethyst Scanner","Nur geladene Blöcke: knospender Amethyst / volle Cluster. Max. 128 Positionen/Tick; Koordinatenliste, keine ESP-Boxen oder Geoden-/Basissuche.",radius,refresh);this.radius=radius;this.refresh=refresh;
        }
        public void onEnable(ModuleScope scope){scan.clear();cooldown=0;}
        public void onTick(){
            if(!ready()){scan.clear();cooldown=0;return;}
            if(mc.isPaused())return;
            var pos=mc.player.blockPosition();
            if(!scan.centeredAt(pos.getX(),pos.getY(),pos.getZ(),radius.value())){scan.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());cooldown=0;}
            else if(!scan.collecting() && ++cooldown>=refresh.value()){scan.begin(pos.getX(),pos.getY(),pos.getZ(),radius.value());cooldown=0;}
            int count=scan.step((x,y,z)->{
                var sample=new net.minecraft.core.BlockPos(x,y,z);var level=mc.level;
                if(level.isOutsideBuildHeight(sample) || !level.hasChunkAt(sample))return -1;
                var block=level.getBlockState(sample);
                return block.is(Blocks.BUDDING_AMETHYST)?1:block.is(Blocks.AMETHYST_CLUSTER)?2:0;
            });
            reads+=count;maxReads=Math.max(maxReads,count);
        }
        public void onDisable(){scan.clear();cooldown=0;}
    }
}
