package dev.unknownnova.core.features.combined;

import java.util.*;

/** Original bounded adventure tools. Owner-thread models; no clock, game, IO or network dependency. */
public final class AdventureTools {
    private AdventureTools(){}
    private static long inc(long n){return n==Long.MAX_VALUE?n:n+1;}
    private static void unit(double n){if(!Double.isFinite(n)||n<0||n>1)throw new IllegalArgumentException("Unit signal");}

    public static String reserve(long count,int minimum){
        if(count<0||minimum<0||minimum>4096)throw new IllegalArgumentException("Reserve bounds");
        return minimum==0?"":count<minimum?"! Reserve fehlt "+(minimum-count)+" / "+minimum:"Reserve erreicht (≥ "+minimum+")";
    }
    /** Vanilla nominal level curve. Bound levels explicitly; long arithmetic avoids int overflow. */
    public static long levelPoints(int level){
        if(level<0||level>10000)throw new IllegalArgumentException("Level0..10000");
        long n=level;return level<=16?n*n+6*n:level<=31?(5*n*n-81*n+720)/2:(9*n*n-325*n+4440)/2;
    }
    public static String xpPlan(int level,double progress,int ahead){
        if(ahead<0||ahead>100)throw new IllegalArgumentException("Level goal0..100");
        if(ahead==0)return "";
        if(level<0||level>10000-ahead||!Double.isFinite(progress)||progress<0||progress>1)return "Levelziel nicht verfügbar (max. Level10000)";
        long step=levelPoints(level+1)-levelPoints(level),earned=Math.round(step*progress);
        long missing=levelPoints(level+ahead)-levelPoints(level)-earned;
        return "Ziel Level "+(level+ahead)+" · noch ≈ "+Math.max(0,missing)+" XP · nominale Vanilla-Kurve";
    }
    /** First integer draw tick meeting the nominal curve, not a release or projectile promise. */
    public static int bowTicks(int percent){
        if(percent<1||percent>100)throw new IllegalArgumentException("Guide1..100");
        for(int tick=0;tick<=20;tick++)if(AdventureHudRules.bowPower(tick)*100>=percent)return tick;
        throw new IllegalStateException("Bow curve");
    }
    public static String bowGuide(int ticks,int percent){
        int goal=bowTicks(percent);if(ticks<0)return "Ziehhilfe nicht verfügbar";
        return "Kurvenziel "+percent+" % ab "+goal+" Ticks · noch "+Math.max(0,goal-ticks)+" lokale Ticks";
    }

    public static final class WeatherLog {
        private final Thread owner=Thread.currentThread();
        private final Deque<String> events=new ArrayDeque<>();
        private String state;private long ticks,changes,gaps;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Weather owner thread");}
        public void clear(){check();events.clear();state=null;ticks=changes=gaps=0;}
        public void gap(){check();if(state!=null)gaps=inc(gaps);state=null;}
        public void sample(double rain,double thunder){
            check();unit(rain);unit(thunder);ticks=inc(ticks);
            String next=thunder>0?"Gewittersignal":rain>0?"Regensignal":"Kein Regen-/Gewittersignal";
            if(!next.equals(state)){
                if(events.size()==8)events.removeFirst();
                events.addLast("Beobachtungstick "+ticks+" · "+(state==null?"Basis: ":"Wechsel: ")+next);
                if(state!=null)changes=inc(changes);state=next;
            }
        }
        public long changes(){check();return changes;}public int size(){check();return events.size();}
        public String summary(){check();return "Signalwechsel "+changes+" · Beobachtungsticks "+ticks+" · Lücken "+gaps;}
        public List<String> lines(){check();var result=new ArrayList<String>();result.add(summary());result.addAll(events);result.add("Letzte8 Signalzustände · nach Lücke nur neue Basis · kein lokaler Niederschlag/Wetterbericht");return List.copyOf(result);}
    }

    /** Cumulative own-mount position intervals. Reacquisition/replacement never bridges a gap. */
    public static final class MountTrip {
        private final Thread owner=Thread.currentThread();
        private final AdventureHudRules.Odometer meter=new AdventureHudRules.Odometer();
        private Object mount;private long windows;
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Mount trip owner thread");}
        public void clear(){check();mount=null;windows=0;meter.clear();}
        public void gap(){check();mount=null;meter.rebase();}
        public void sample(Object current,double x,double y,double z){
            check();if(current==null){gap();return;}
            if(mount!=current){meter.rebase();windows=inc(windows);mount=current;}
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)){meter.sample(true,x,y,z,8);gap();return;}
            meter.sample(true,x,y,z,8);
        }
        public double horizontal(){check();return meter.horizontal();}public long windows(){check();return windows;}
        public String summary(){check();return String.format(Locale.ROOT,"Fahrweg XZ %.2f B · %d Beobachtungsfenster",meter.horizontal(),windows);}
        public List<String> lines(){check();var result=new ArrayList<String>();result.add(summary());result.addAll(meter.lines());result.add("Nur eigene zusammenhängende Fahrzeugpositionen · Sprünge >8 B verworfen · keine Fahrt-/Identitätsstatistik");return List.copyOf(result);}
    }

    public record Totals(double horizontal,double up,double down,long accepted,long rejected){
        public Totals{if(!Double.isFinite(horizontal)||!Double.isFinite(up)||!Double.isFinite(down)||horizontal<0||up<0||down<0||accepted<0||rejected<0)throw new IllegalArgumentException("Trip totals");}
        static Totals of(AdventureHudRules.Odometer meter){return new Totals(meter.horizontal(),meter.up(),meter.down(),meter.accepted(),meter.rejected());}
        public String text(){return String.format(Locale.ROOT,"XZ %.2f B · auf %.2f / ab %.2f B · %d Intervalle / %d verworfen",horizontal,up,down,accepted,rejected);}
    }
    public record Checkpoint(long number,Totals total,Totals segment){}
    public static final class Checkpoints {
        private final Thread owner=Thread.currentThread();
        private final Deque<Checkpoint> entries=new ArrayDeque<>();
        private long revision,sequence;
        private Totals last=new Totals(0,0,0,0,0);
        private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Checkpoint owner thread");}
        public void clear(){check();entries.clear();last=new Totals(0,0,0,0,0);sequence=0;revision++;}
        public List<Checkpoint> entries(){check();return List.copyOf(entries);}
        public List<String> lines(){check();var result=new ArrayList<String>();result.add(entries.size()+" /8 manuelle Kontrollpunkte · nur RAM");for(var e:entries){result.add("#"+e.number()+" Gesamt: "+e.total().text());result.add("Abschnitt: "+e.segment().text());}result.add("Abschnitt seit letztem Kontrollpunkt; erster seit Aktivierung/Leeren · keine Koordinaten/Zeiten");return List.copyOf(result);}
        public final class Review {
            private final AdventureHudRules.Odometer meter;
            private final Totals captured;
            private final long stamp,epoch;
            private final boolean clearing;
            private boolean used;
            private Review(AdventureHudRules.Odometer meter,boolean clearing){this.meter=Objects.requireNonNull(meter);captured=Totals.of(meter);stamp=revision;epoch=meter.epoch();this.clearing=clearing;}
            public Totals captured(){check();return captured;}public boolean clearing(){check();return clearing;}
            public boolean current(){check();if(!used && (stamp!=revision||epoch!=meter.epoch()||!captured.equals(Totals.of(meter))))used=true;return !used;}
            public boolean apply(){
                check();if(!current())return false;used=true;
                if(clearing){clear();return true;}
                if(sequence==Long.MAX_VALUE||captured.horizontal()<last.horizontal()||captured.up()<last.up()||captured.down()<last.down()||captured.accepted()<last.accepted()||captured.rejected()<last.rejected())return false;
                var delta=new Totals(captured.horizontal()-last.horizontal(),captured.up()-last.up(),captured.down()-last.down(),captured.accepted()-last.accepted(),captured.rejected()-last.rejected());
                if(entries.size()==8)entries.removeFirst();entries.addLast(new Checkpoint(++sequence,captured,delta));last=captured;revision++;return true;
            }
        }
        public Review prepare(AdventureHudRules.Odometer meter,boolean clearing){check();return new Review(meter,clearing);}
    }
}
