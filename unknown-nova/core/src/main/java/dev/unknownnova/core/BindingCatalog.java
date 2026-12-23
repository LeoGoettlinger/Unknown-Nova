package dev.unknownnova.core;

import java.text.Normalizer;
import java.util.*;

/** Observed platform-binding metadata only. No key events, module activation, IO or assignment.
 * Tokens must include the platform key type; equal display labels do not imply a conflict.
 */
public final class BindingCatalog {
    public static final int LIMIT=4096;
    public enum Filter { ALL, CONFLICTS, BOUND, UNBOUND }
    public record Entry(String id,String moduleId,String title,String token,String keyLabel,boolean bound) {
        public Entry {
            Objects.requireNonNull(id);Objects.requireNonNull(title);Objects.requireNonNull(token);Objects.requireNonNull(keyLabel);
            if(id.isEmpty() || id.length()>4096 || title.length()>4096 || token.length()>4096 || keyLabel.length()>4096)throw new IllegalArgumentException("Binding metadata size");
            if(moduleId!=null)ModuleDefinition.id(moduleId);
        }
    }
    private final Thread owner=Thread.currentThread();
    private List<Entry> entries=List.of();
    private long revision;
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public List<Entry> entries(){check();return entries;}
    public long revision(){check();return revision;}
    /** Revision tracks OBSERVED platform changes, not unobservable rebind/restore between samples. */
    public boolean update(List<Entry> source){
        check();Objects.requireNonNull(source);if(source.size()>LIMIT)throw new IllegalArgumentException("Too many platform bindings");
        var copy=List.copyOf(source);var ids=new HashSet<String>();var modules=new HashSet<String>();
        for(var e:copy)if(!ids.add(e.id()) || e.moduleId()!=null && !modules.add(e.moduleId()))throw new IllegalArgumentException("Duplicate binding identity");
        if(entries.equals(copy))return false;entries=copy;revision++;return true;
    }
    private Entry module(String id){check();Objects.requireNonNull(id);return entries.stream().filter(e->id.equals(e.moduleId())).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown module binding"));}
    public List<Entry> conflicts(String moduleId){
        var selected=module(moduleId);if(!selected.bound())return List.of();
        return entries.stream().filter(e->e!=selected && e.bound() && e.token().equals(selected.token())).toList();
    }
    private static String normalized(String value){return Normalizer.normalize(value,Normalizer.Form.NFKD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replace("ß","ss");}
    public List<Entry> find(String query,Filter filter){
        check();Objects.requireNonNull(filter);
        if(query==null || query.length()>128 || query.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid binding search");
        var terms=normalized(query).strip().split("\\s+");
        var counts=new HashMap<String,Integer>();for(var e:entries)if(e.bound())counts.merge(e.token(),1,Integer::sum);
        return entries.stream().filter(e->e.moduleId()!=null).filter(e->switch(filter){case ALL->true;case CONFLICTS->e.bound() && counts.get(e.token())>1;case BOUND->e.bound();case UNBOUND->!e.bound();}).filter(e->{
            String text=normalized(e.moduleId()+" "+e.title()+" "+e.keyLabel()+" "+e.token());
            for(var term:terms)if(!text.contains(term))return false;return true;
        }).toList();
    }
    public static final class Unbind {
        private final BindingCatalog owner;private final long revision;private final Entry entry;private boolean used;
        private Unbind(BindingCatalog owner,Entry entry){this.owner=owner;revision=owner.revision;this.entry=entry;}
        public Entry entry(){owner.check();return entry;}
        public boolean current(){owner.check();return !used && owner.revision==revision;}
    }
    public Unbind prepareUnbind(String moduleId){var entry=module(moduleId);if(!entry.bound())throw new IllegalStateException("Binding already unbound");return new Unbind(this,entry);}
    /** One-shot authorization only. Caller must resample platform keys before consuming, then
     * unbind exactly entry.moduleId through the ordinary platform API. No auto conflict resolution.
     */
    public boolean consume(Unbind plan){
        check();if(plan==null || plan.owner!=this)throw new IllegalArgumentException("Foreign/missing binding review");
        if(!plan.current())return false;plan.used=true;revision++;return true;
    }
}
