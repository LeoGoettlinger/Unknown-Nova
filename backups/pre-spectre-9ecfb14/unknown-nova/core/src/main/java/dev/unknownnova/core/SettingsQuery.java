package dev.unknownnova.core;

import java.text.Normalizer;
import java.util.*;

/** Original read-only metadata view. Never search current/default values, profiles or world data. */
public final class SettingsQuery {
    private SettingsQuery(){}
    public enum Filter { ALL, CHANGED }
    private static String normalized(String text){return Normalizer.normalize(text,Normalizer.Form.NFKD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replace("ß","ss");}
    public static List<Setting<?>> find(ModuleDefinition definition,String query,Filter filter){
        if(definition==null || filter==null || query==null || query.length()>128 || query.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Invalid settings query");
        var terms=normalized(query).strip().split("\\s+");
        return definition.settings().stream().filter(s->filter!=Filter.CHANGED || !Objects.equals(s.value(),s.initialValue())).filter(s->{
            String text=normalized(s.id()+" "+s.title());for(String term:terms)if(!text.contains(term))return false;return true;
        }).toList();
    }
}
