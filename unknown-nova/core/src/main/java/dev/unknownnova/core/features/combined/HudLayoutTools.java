package dev.unknownnova.core.features.combined;

import dev.unknownnova.core.ModuleDefinition;
import dev.unknownnova.core.Setting;
import java.text.Normalizer;
import java.util.*;

/** Owner-thread editor-local positions, captured reviews and bounded undo/redo. No IO/activation. */
public final class HudLayoutTools {
    /** Reviewed live/sample registry size; not an unbounded extension allowance. */
    public static final int MAX_CARDS=18;
    public record Point(String id,String title,Setting<Double> x,Setting<Double> y){
        public Point{ModuleDefinition.id(id);ModuleDefinition.text(title,80);Objects.requireNonNull(x);Objects.requireNonNull(y);}
    }
    public record Card(String id,String title){}
    public record Position(double x,double y){public Position{if(!Double.isFinite(x)||!Double.isFinite(y)||x<0||x>100||y<0||y>100)throw new IllegalArgumentException("Position bounds");}}
    public enum Axes{X,Y,XY}
    private record Stamp(long x,long y){}
    private record Change(String id,Position before,Position after){}
    private final Thread owner=Thread.currentThread();
    private final Map<String,Point> points=new LinkedHashMap<>();
    private final Map<String,Stamp> observed=new HashMap<>();
    private final Deque<Change> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    public HudLayoutTools(List<Point> source){
        if(source==null || source.isEmpty() || source.size()>MAX_CARDS)throw new IllegalArgumentException("Layout points");
        Set<Setting<Double>> coordinates=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var p:source){Objects.requireNonNull(p);if(points.putIfAbsent(p.id(),p)!=null || !coordinates.add(p.x()) || !coordinates.add(p.y()))throw new IllegalArgumentException("Duplicate/aliased point");position(p);observed.put(p.id(),stamp(p));}
    }
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    private Point point(String id){check();var p=points.get(id);if(p==null)throw new IllegalArgumentException("Unknown layout card");return p;}
    private static Position position(Point p){return new Position(p.x().value(),p.y().value());}
    private static Stamp stamp(Point p){return new Stamp(p.x().revision(),p.y().revision());}
    public Position position(String id){return position(point(id));}
    private static String normalize(String text){return Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).strip().replaceAll("\\s+"," ");}
    public List<Card> find(String query){
        check();if(query==null || query.length()>64 || query.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Layout query");
        String normalized=normalize(query);var words=normalized.isEmpty()?List.<String>of():List.of(normalized.split(" "));
        return points.values().stream().filter(p->{String hay=normalize(p.id()+" "+p.title());return words.stream().allMatch(hay::contains);}).map(p->new Card(p.id(),p.title())).toList();
    }
    /** External edits, including ABA, invalidate only that card's history; never roll them back. */
    public void sync(){
        check();for(var p:points.values()){var now=stamp(p);if(!now.equals(observed.get(p.id()))){undo.removeIf(c->c.id().equals(p.id()));redo.removeIf(c->c.id().equals(p.id()));observed.put(p.id(),now);}}
    }
    private void write(Point p,Position next){
        p.x().validate(next.x());p.y().validate(next.y()); // Both validate before either write.
        p.x().set(next.x());p.y().set(next.y());observed.put(p.id(),stamp(p));
    }
    public boolean move(String id,double x,double y){
        var p=point(id);var next=new Position(x,y);sync();var before=position(p);if(before.equals(next))return false;
        write(p,next);if(undo.size()==64)undo.removeFirst();undo.addLast(new Change(id,before,next));redo.clear();return true;
    }
    public int undoSize(){sync();return undo.size();}public int redoSize(){sync();return redo.size();}
    public boolean undo(){
        sync();if(undo.isEmpty())return false;var change=undo.getLast();var p=point(change.id());
        if(!position(p).equals(change.after()))throw new IllegalStateException("Incoherent undo");
        write(p,change.before());undo.removeLast();redo.addLast(change);return true;
    }
    public boolean redo(){
        sync();if(redo.isEmpty())return false;var change=redo.getLast();var p=point(change.id());
        if(!position(p).equals(change.before()))throw new IllegalStateException("Incoherent redo");
        write(p,change.after());redo.removeLast();undo.addLast(change);return true;
    }
    public final class Review {
        private final HudLayoutTools book=HudLayoutTools.this;
        private final String source,target;private final Axes axes;private final boolean defaults;
        private final Position before,after;private final Stamp sourceStamp,targetStamp;private boolean used;
        private Review(String source,String target,Axes axes,boolean defaults){
            this.source=source;this.target=target;this.axes=Objects.requireNonNull(axes);this.defaults=defaults;
            var p=point(target);before=position(p);targetStamp=stamp(p);
            Position input;if(defaults){input=new Position(p.x().initialValue(),p.y().initialValue());sourceStamp=null;}
            else{var from=point(source);if(from==p)throw new IllegalArgumentException("Same layout card");input=position(from);sourceStamp=stamp(from);}
            after=new Position(axes==Axes.Y?before.x():input.x(),axes==Axes.X?before.y():input.y());
        }
        public String source(){check();return source;}public String target(){check();return target;}public Axes axes(){check();return axes;}
        public boolean defaults(){check();return defaults;}public Position before(){check();return before;}public Position after(){check();return after;}
        public boolean current(){check();if(!used && (!targetStamp.equals(stamp(point(target))) || !defaults && !sourceStamp.equals(stamp(point(source)))))used=true;return !used;}
    }
    public Review copy(String source,String target,Axes axes){check();return new Review(source,target,axes,false);}
    public Review reset(String target){check();return new Review(null,target,Axes.XY,true);}
    public boolean apply(Review plan){
        check();if(plan==null || plan.book!=this)throw new IllegalArgumentException("Foreign layout review");
        if(!plan.current())return false;plan.used=true;move(plan.target,plan.after.x(),plan.after.y());return true;
    }
}
