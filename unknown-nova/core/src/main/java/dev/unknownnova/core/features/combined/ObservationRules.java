package dev.unknownnova.core.features.combined;

import java.util.*;

/** Own bounded client-thread observations. No network, clocks, persistence or detection claims. */
public final class ObservationRules {
    private ObservationRules() {}
    private abstract static class Owned {
        private final Thread owner=Thread.currentThread();
        final void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    }
    public record Profile(UUID id,String name,boolean spectator) {
        public Profile { Objects.requireNonNull(id);if(!validName(name))throw new IllegalArgumentException("Player name"); }
    }
    private static boolean validName(String name){return name!=null && name.matches("[A-Za-z0-9_]{1,16}");}
    public record Member(String input,UUID id,String name,boolean sampled,boolean present,boolean spectator) {}
    public record Change(UUID id,String name,boolean present,boolean spectator) {}
    /** Explicit user list, not rank/name-prefix heuristics. Absent only means not in received PlayerInfo. */
    public static final class Watch extends Owned {
        public static final int LIMIT=32,HISTORY=64,MAX_PROFILES=1024;
        private final List<Member> members=new ArrayList<>();
        private long revision;
        private final Deque<Change> history=new ArrayDeque<>();
        public boolean add(String input){
            check();String value=Objects.requireNonNull(input).trim();UUID id=null;
            if(!validName(value)){
                if(!value.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IllegalArgumentException("Minecraft-Name oder vollständige UUID erforderlich");
                id=UUID.fromString(value);value=id.toString();
            }
            final UUID candidate=id;final String key=value;
            if(members.stream().anyMatch(m->candidate!=null?candidate.equals(m.id()):key.equalsIgnoreCase(m.name()) || key.equalsIgnoreCase(m.input())))return false;
            if(members.size()>=LIMIT)throw new IllegalArgumentException("Beobachtungsliste voll (32)");
            members.add(new Member(value,id,id==null?value:"",false,false,false));revision++;return true;
        }
        public void remove(String input){check();if(members.removeIf(m->m.input().equals(input)))revision++;history.clear();}
        public List<Member> members(){check();return List.copyOf(members);}
        public List<Change> history(){check();return List.copyOf(history);}
        public void clearHistory(){check();history.clear();}
        public void clearSamples(){check();for(int i=0;i<members.size();i++){var m=members.get(i);members.set(i,new Member(m.input(),m.id(),m.name(),false,false,false));}history.clear();}
        public void clear(){check();members.clear();history.clear();revision++;}
        public long revision(){check();return revision;}
        /** Only explicit input definitions, never observed UUID/name/status/history data. */
        public List<String> inputs(){check();return members.stream().map(Member::input).toList();}
        public static String input(String value){
            if(value==null)throw new IllegalArgumentException("Name/UUID fehlt");
            var scratch=new Watch();scratch.add(value);return scratch.members.getFirst().input();
        }
        public static final class Import {
            private final Watch owner;private final long revision;private final List<String> entries;
            private Import(Watch owner,List<String> entries){this.owner=owner;revision=owner.revision;this.entries=List.copyOf(entries);}
            public List<String> entries(){return entries;}
            public boolean current(){owner.check();return revision==owner.revision;}
        }
        public Import prepareImport(List<String> entries){
            check();if(entries==null || entries.isEmpty() || entries.size()>LIMIT-members.size())throw new IllegalArgumentException("Beobachtungsliste fehlt/voll (32)");
            // Validate against current resolved identities without exporting or trusting them.
            var scratch=new Watch();scratch.members.addAll(members);var normalized=new ArrayList<String>();
            for(var entry:entries){String value=input(entry);if(!scratch.add(value))throw new IllegalArgumentException("Doppelter Name/UUID");normalized.add(value);}
            return new Import(this,normalized);
        }
        public boolean append(Import plan){
            check();if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Fremde/fehlende Beobachtungsvorschau");if(!plan.current())return false;
            // Sampling can bind a name to a UUID after preview. Revalidate the ENTIRE batch
            // before mutation, rejecting newly known aliases atomically.
            var fresh=prepareImport(plan.entries);for(var entry:fresh.entries)add(entry);return true;
        }
        public void sample(List<Profile> profiles){
            check();Objects.requireNonNull(profiles);
            if(profiles.size()>MAX_PROFILES)throw new IllegalArgumentException("PlayerInfo snapshot too large");
            var byId=new HashMap<UUID,Profile>();var byName=new HashMap<String,Profile>();var ambiguous=new HashSet<String>();
            for(var profile:profiles){
                Objects.requireNonNull(profile);
                if(byId.putIfAbsent(profile.id(),profile)!=null)throw new IllegalArgumentException("Duplicate profile UUID");
                String key=profile.name().toLowerCase(Locale.ROOT);
                if(byName.putIfAbsent(key,profile)!=null)ambiguous.add(key);
            }
            var bound=new HashSet<UUID>();
            for(int i=0;i<members.size();i++){
                var m=members.get(i);String key=m.name().toLowerCase(Locale.ROOT);
                var p=m.id()!=null?byId.get(m.id()):ambiguous.contains(key)?null:byName.get(key);
                UUID id=p!=null?p.id():m.id();String name=p!=null?p.name():m.name();
                if(id!=null && !bound.add(id)){members.remove(i--);revision++;continue;}
                boolean present=p!=null,spectator=present && p.spectator();
                members.set(i,new Member(m.input(),id,name,true,present,spectator));
                if(id!=null && ((!m.sampled() && present) || (m.sampled() && (m.present()!=present || m.spectator()!=spectator)))){
                    if(history.size()==HISTORY)history.removeLast();history.addFirst(new Change(id,name,present,spectator));
                }
            }
        }
    }
    /** One taxonomy shared by bounded sampling, list filters, markers and captured waypoint actions.
     * Stable first five sample codes preserve the original Amethyst reader contract.
     */
    public enum Kind {
        BUDDING("Knospend",0xffc097ff,1),CLUSTER("Cluster",0xff6ee7ed,2),SMALL("Klein",0xffffd18a,3),MEDIUM("Mittel",0xffefabeb,3),LARGE("Groß",0xffbf8aff,3),
        CHEST("Truhe",0xffffc56e,4),ENDER_CHEST("Endertruhe",0xff8ce8c9,4),BARREL("Fass",0xffcba877,4),SHULKER("Shulkerkiste",0xffc8a2ef,4),HOPPER("Trichter",0xffb1bec9,4),
        DIAMOND("Diamanterz",0xff52e8ef,5),EMERALD("Smaragderz",0xff65e991,5),ANCIENT_DEBRIS("Antiker Schrott",0xffdf9b85,5),SPAWNER("Spawner",0xffff8b8b,6);
        private final String label;private final int color,group;
        Kind(String label,int color,int group){this.label=label;this.color=color;this.group=group;}
        public String label(){return label;}public int color(){return color;}
        public int code(){return ordinal()+1;}
        public boolean amethyst(){return group<=3;}
        public boolean matches(int filter){
            if(filter<0 || filter>6)throw new IllegalArgumentException("Block fund filter");
            return filter==0 || group==filter;
        }
    }
    public record Hit(int x,int y,int z,Kind kind) {
        public Hit {Objects.requireNonNull(kind);}
        public Hit(int x,int y,int z,boolean budding){this(x,y,z,budding?Kind.BUDDING:Kind.CLUSTER);}
        public boolean budding(){return kind==Kind.BUDDING;}
    }
    public record ScanResult(int x,int y,int z,int radius,int checked,int unavailable,int matches,List<Hit> hits) {
        public ScanResult { hits=List.copyOf(hits); }
    }
    /** Incremental cube, budget includes unavailable samples. Codes: -1 unavailable, 0 other, positive Kind.code(); one shared 128-position budget for all selected families. */
    public static final class Amethyst extends Owned {
        public static final int BUDGET=128,LIMIT=32;
        private static final Kind[] KINDS=Kind.values();
        @FunctionalInterface public interface Reader { int read(int x,int y,int z); }
        private int x,y,z,radius,index,missing,matches;
        private boolean collecting;
        private final List<Hit> hits=new ArrayList<>();
        private ScanResult result;
        public void begin(int x,int y,int z,int radius){
            check();if(radius<1 || radius>16 || x<Integer.MIN_VALUE+16 || x>Integer.MAX_VALUE-16 || y<Integer.MIN_VALUE+16 || y>Integer.MAX_VALUE-16 || z<Integer.MIN_VALUE+16 || z>Integer.MAX_VALUE-16)throw new IllegalArgumentException("Scan bounds");
            this.x=x;this.y=y;this.z=z;this.radius=radius;index=missing=matches=0;collecting=true;hits.clear();result=null;
        }
        public boolean centeredAt(int x,int y,int z,int radius){check();return (collecting || result!=null) && this.x==x && this.y==y && this.z==z && this.radius==radius;}
        public int step(Reader reader){
            check();Objects.requireNonNull(reader);if(!collecting)return 0;
            int width=radius*2+1,total=width*width*width,reads=0;
            while(index<total && reads<BUDGET){
                int i=index,sx=x+i%width-radius,sy=y+i/(width*width)-radius,sz=z+(i/width)%width-radius;
                int code=reader.read(sx,sy,sz);
                if(code < -1 || code > KINDS.length)throw new IllegalArgumentException("Block sample");
                index++;reads++;
                if(code==-1)missing++;
                if(code>0){
                    matches++;hits.add(new Hit(sx,sy,sz,KINDS[code-1]));
                    hits.sort(Comparator.comparingLong(this::distance).thenComparingInt(Hit::x).thenComparingInt(Hit::y).thenComparingInt(Hit::z));
                    if(hits.size()>LIMIT)hits.removeLast();
                }
            }
            if(index==total){collecting=false;result=new ScanResult(x,y,z,radius,total-missing,missing,matches,hits);}
            return reads;
        }
        private long distance(Hit hit){long dx=(long)hit.x()-x,dy=(long)hit.y()-y,dz=(long)hit.z()-z;return dx*dx+dy*dy+dz*dz;}
        public ScanResult result(){check();return result;}
        public boolean collecting(){check();return collecting;}
        public int progress(){check();return index;}
        public void clear(){check();collecting=false;result=null;hits.clear();index=missing=matches=0;}
    }
}
