package dev.unknownnova.core.features.combined;

import java.util.List;
import java.util.Locale;

/** Original passive readout policies. No Minecraft/world/network/filesystem dependency. */
public final class AdventureHudRules {
    private AdventureHudRules(){}
    public record Items(long hotbar,long main,long offhand){public long total(){return hotbar+main+offhand;}}
    public static Items items(List<Integer> counts,int offhand){
        if(counts==null || counts.size()!=36 || offhand<0)throw new IllegalArgumentException("Exactly36 nonnegative counts required");
        long hotbar=0,main=0;
        for(int i=0;i<36;i++){Integer count=counts.get(i);if(count==null || count<0)throw new IllegalArgumentException("Invalid item count");if(i<9)hotbar+=count;else main+=count;}
        return new Items(hotbar,main,offhand);
    }
    public static List<String> experience(int level,double progress,int needed,boolean points){
        if(level<0 || !unit(progress) || needed<=0)return List.of("Erfahrung nicht verfügbar");
        long earned=Math.round(progress*needed),remaining=needed-earned;
        var lines=new java.util.ArrayList<String>();lines.add("Level "+level);lines.add(String.format(Locale.ROOT,"Level-Fortschritt %.1f %%",progress*100));
        if(points)lines.add("Punkte ≈ "+earned+" / "+needed+" · bis Level ≈ "+remaining);
        return List.copyOf(lines);
    }
    private static boolean unit(double value){return Double.isFinite(value) && value>=0 && value<=1;}
    public static List<String> weather(double rain,double thunder,boolean skylight){
        if(!unit(rain) || !unit(thunder))return List.of("Wettersignal nicht verfügbar");
        return List.of("Regen-Signal "+Math.round(rain*100)+" %","Gewitter-Signal "+Math.round(thunder*100)+" %",
            skylight?"Clientsignal · kein lokaler Niederschlagsnachweis":"Ohne Himmelslicht · kein Niederschlagsnachweis");
    }
    public static String mountType(String id){
        if(id==null || id.length()>256 || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Vehicle type identifier");
        return "Fahrzeug: "+id;
    }
    public static String mountHealth(double health,double maximum){
        return !Double.isFinite(health) || !Double.isFinite(maximum) || health<0 || maximum<=0?"Fahrzeugleben unbekannt":String.format(Locale.ROOT,"Fahrzeugleben %.1f / %.1f",health,maximum);
    }
    public static String mountMotion(double x,double z){
        double perTick=Math.hypot(x,z);
        return !Double.isFinite(perTick) || !Double.isFinite(perTick*20)?"Fahrzeugbewegung unbekannt":String.format(Locale.ROOT,"Horizontal %.3f B/Tick (~%.2f B/s)",perTick,perTick*20);
    }
    /** Vanilla's nominal bow draw curve, not projectile damage, velocity or server readiness. */
    public static double bowPower(int ticks){if(ticks<0)return Double.NaN;double t=ticks/20d;return Math.min(1,(t*t+2*t)/3);}
    public static boolean bowWarning(int ticks,int threshold){
        if(threshold<0 || threshold>100)throw new IllegalArgumentException("Bow warning threshold");
        return threshold>0 && ticks>=0 && bowPower(ticks)*100>=threshold;
    }
    public static List<String> bow(int ticks,int threshold){
        boolean warn=bowWarning(ticks,threshold);double power=bowPower(ticks);
        if(!Double.isFinite(power))return List.of("Bogenladung unbekannt");
        return List.of((warn?"! ":"")+"Bogenkurve "+(int)Math.floor(power*100)+" %","Ziehzeit "+ticks+" lokale Ticks","Kein Schuss-/Treffer-/Serverversprechen");
    }
    /** Client position distances, not steps or authoritative travel statistics. Bounded RAM only. */
    public static final class Odometer {
        public static final double MAX_DISTANCE=1_000_000_000d;
        private final Thread owner=Thread.currentThread();
        private boolean anchored;private double x,y,z,horizontal,up,down;private long accepted,rejected,epoch;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Odometer owner thread");}
        public void rebase(){check();anchored=false;}
        public void clear(){check();epoch++;anchored=false;x=y=z=horizontal=up=down=0;accepted=rejected=0;}
        public long epoch(){check();return epoch;}
        private static long increment(long value){return value==Long.MAX_VALUE?value:value+1;}
        public void sample(boolean eligible,double x,double y,double z,double limit){
            check();if(!Double.isFinite(limit) || limit<0.5 || limit>64)throw new IllegalArgumentException("Step limit0.5..64");
            if(!eligible){anchored=false;return;}
            if(!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)){anchored=false;rejected=increment(rejected);return;}
            if(!anchored){this.x=x;this.y=y;this.z=z;anchored=true;return;}
            double dx=x-this.x,dy=y-this.y,dz=z-this.z,h=Math.hypot(dx,dz),step=Math.hypot(h,dy);
            this.x=x;this.y=y;this.z=z;
            double nextHorizontal=horizontal+h,nextUp=up+Math.max(0,dy),nextDown=down+Math.max(0,-dy);
            if(!Double.isFinite(step) || step>limit || nextHorizontal>MAX_DISTANCE || nextUp>MAX_DISTANCE || nextDown>MAX_DISTANCE){rejected=increment(rejected);return;}
            horizontal=nextHorizontal;up=nextUp;down=nextDown;accepted=increment(accepted);
        }
        public double horizontal(){check();return horizontal;}public double up(){check();return up;}public double down(){check();return down;}
        public long accepted(){check();return accepted;}public long rejected(){check();return rejected;}
        public List<String> lines(){check();return List.of(String.format(Locale.ROOT,"Horizontal %.2f B",horizontal),String.format(Locale.ROOT,"Auf %.2f B · Ab %.2f B",up,down),accepted+" Intervalle · "+rejected+" verworfen","Lokale Positionen · keine Schrittstatistik");}
    }
}
