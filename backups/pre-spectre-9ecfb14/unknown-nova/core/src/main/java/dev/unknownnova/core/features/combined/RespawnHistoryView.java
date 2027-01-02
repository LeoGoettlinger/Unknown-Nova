package dev.unknownnova.core.features.combined;

import java.text.Normalizer;
import java.util.*;

/** Read-only local attempt display. Filters describe waypoint creation, never respawn success. */
public final class RespawnHistoryView {
    private RespawnHistoryView(){}
    public enum Filter { ALL,OFF,CREATED,UNAVAILABLE,NO_POSITION }
    public static String outcome(RespawnHistory.Attempt entry){return switch(entry.waypoint()){
        case OFF->"Todpunkt aus";case CREATED->"Todpunkt angelegt";case UNAVAILABLE->"Todpunkt nicht angelegt";
    };}
    private static String normalized(String text){return Normalizer.normalize(text,Normalizer.Form.NFKD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replace("ß","ss");}
    public static List<RespawnHistory.Attempt> find(List<RespawnHistory.Attempt> source,String query,Filter filter){
        if(source==null || source.size()>RespawnHistory.LIMIT || query==null || query.length()>64 || query.chars().anyMatch(Character::isISOControl) || filter==null)throw new IllegalArgumentException("Invalid attempt view");
        var ids=new HashSet<Long>();
        for(var e:source)if(e==null || e.id()<1 || e.waypoint()==null || !ids.add(e.id()) || e.point()==null && e.waypoint()==RespawnHistory.Waypoint.CREATED)throw new IllegalArgumentException("Invalid attempt");
        var terms=normalized(query).strip().split("\\s+");
        return source.stream().filter(e->switch(filter){
            case ALL->true;case OFF->e.waypoint()==RespawnHistory.Waypoint.OFF;case CREATED->e.waypoint()==RespawnHistory.Waypoint.CREATED;
            case UNAVAILABLE->e.waypoint()==RespawnHistory.Waypoint.UNAVAILABLE;case NO_POSITION->e.point()==null;
        }).filter(e->{var p=e.point();String text=normalized("#"+e.id()+" "+e.waypoint()+" "+outcome(e)+" "+(p==null?"Position nicht verfügbar":p.name()+" "+p.dimension()+" "+p.x()+" "+p.y()+" "+p.z()));for(String term:terms)if(!text.contains(term))return false;return true;}).toList();
    }
}
