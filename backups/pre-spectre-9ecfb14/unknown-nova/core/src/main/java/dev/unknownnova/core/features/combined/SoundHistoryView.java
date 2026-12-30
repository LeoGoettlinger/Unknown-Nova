package dev.unknownnova.core.features.combined;

import java.text.Normalizer;
import java.util.*;

/** Original read-only display policy. Stable ordering; origin is a caller-captured position. */
public final class SoundHistoryView {
    private SoundHistoryView(){}
    public enum Order { NEWEST, ID, NEAREST }
    public record Origin(double x,double y,double z){
        public Origin {if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)||Math.abs(x)>30000000||Math.abs(z)>30000000||Math.abs(y)>4096)throw new IllegalArgumentException("Invalid sound origin");}
    }
    private static String normalized(String text){return Normalizer.normalize(text,Normalizer.Form.NFKD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replace("ß","ss");}
    public static String coordinates(SoundHistory.Entry e){return (int)Math.floor(e.x())+" "+(int)Math.floor(e.y())+" "+(int)Math.floor(e.z());}
    public static List<SoundHistory.Entry> find(List<SoundHistory.Entry> source,String query,Order order,Origin origin){
        if(source==null || source.size()>SoundHistory.LIMIT || query==null || query.length()>64 || query.chars().anyMatch(Character::isISOControl) || order==null || order==Order.NEAREST && origin==null)throw new IllegalArgumentException("Invalid sound view");
        for(var e:source)if(e==null || e.id()==null || e.id().length()>160 || !e.id().matches("[a-z0-9_.-]+:[a-z0-9_./-]+") || !Double.isFinite(e.x()) || !Double.isFinite(e.y()) || !Double.isFinite(e.z()) || Math.abs(e.x())>30000000 || Math.abs(e.z())>30000000 || Math.abs(e.y())>4096 || e.count()<1 || e.count()>SoundHistory.MAX_COUNT)throw new IllegalArgumentException("Invalid sound record");
        var terms=normalized(query).strip().split("\\s+");
        var found=source.stream().filter(e->{String text=normalized(e.id()+" "+coordinates(e));for(String term:terms)if(!text.contains(term))return false;return true;});
        if(order==Order.ID)found=found.sorted(Comparator.comparing(SoundHistory.Entry::id));
        if(order==Order.NEAREST)found=found.sorted(Comparator.comparingDouble((SoundHistory.Entry e)->distance(e,origin)).thenComparing(SoundHistory.Entry::id));
        return found.toList(); // stable stream sort preserves incoming newest order on ties, including nanoTime wrap
    }
    private static double distance(SoundHistory.Entry e,Origin p){double x=e.x()-p.x(),y=e.y()-p.y(),z=e.z()-p.z();return x*x+y*y+z*z;}
}
