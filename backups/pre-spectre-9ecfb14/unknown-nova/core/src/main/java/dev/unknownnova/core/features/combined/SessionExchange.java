package dev.unknownnova.core.features.combined;

import java.util.*;

/** Own strict ASCII/LF v1 clipboard formats, not donor configs or evidence of identity.
 * No IO, persistence, activation, observations, rule IDs or cooldown timestamps in either format.
 */
public final class SessionExchange {
    private SessionExchange(){}
    public static final int MAX_CHARS=8192;
    private static final String SOUND="unknown-nova-sound-rules\t1",WATCH="unknown-nova-watch\t1";
    private static List<String> lines(String text,String header,int limit){
        if(text==null || text.length()>MAX_CHARS || !text.endsWith("\n") || text.chars().anyMatch(c->c>126 || c<32 && c!='\n' && c!='\t'))throw new IllegalArgumentException("Nur Nova-ASCII/LF-Text bis 8 KiB");
        String[] lines=text.split("\n",-1);
        if(lines.length<3 || lines.length>limit+2 || !lines[0].equals(header))throw new IllegalArgumentException("Nova-Typ/Version/Zeilenanzahl passt nicht");
        return List.of(lines).subList(1,lines.length-1);
    }
    public static List<SoundRoutes.Draft> sounds(String text){
        var result=new ArrayList<SoundRoutes.Draft>();var patterns=new HashSet<String>();
        for(var line:lines(text,SOUND,SoundRoutes.LIMIT)){
            var fields=line.split("\t",-1);
            if(fields.length!=3 || !fields[2].matches("0|[1-9][0-9]{0,4}"))throw new IllegalArgumentException("Soundregel: Muster, Route, Abstand");
            SoundRoutes.Route route;
            try{route=SoundRoutes.Route.valueOf(fields[1]);}catch(IllegalArgumentException invalid){throw new IllegalArgumentException("Unbekannte Soundroute");}
            var entry=new SoundRoutes.Draft(fields[0],route,Integer.parseInt(fields[2]));
            if(!patterns.add(entry.pattern()))throw new IllegalArgumentException("Doppeltes Soundmuster");result.add(entry);
        }
        return List.copyOf(result);
    }
    public static String sounds(List<SoundRoutes.Draft> entries){
        if(entries==null || entries.isEmpty() || entries.size()>SoundRoutes.LIMIT)throw new IllegalArgumentException("Keine/zu viele Soundregeln");
        var text=new StringBuilder(SOUND).append('\n');for(var d:entries)text.append(d.pattern()).append('\t').append(d.route().name()).append('\t').append(d.cooldownMillis()).append('\n');
        String result=text.toString();sounds(result);return result;
    }
    public static List<String> watch(String text){
        var result=new ArrayList<String>();var keys=new HashSet<String>();
        for(var line:lines(text,WATCH,ObservationRules.Watch.LIMIT)){
            // Wire is canonical, no whitespace trim or UUID abbreviation/coercion.
            String value=ObservationRules.Watch.input(line);
            if(!value.equals(line) || !keys.add(value.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("Doppelter/nicht kanonischer Name oder UUID");result.add(value);
        }
        return List.copyOf(result);
    }
    public static String watch(List<String> entries){
        if(entries==null || entries.isEmpty() || entries.size()>ObservationRules.Watch.LIMIT)throw new IllegalArgumentException("Keine/zu viele Beobachtungen");
        var text=new StringBuilder(WATCH).append('\n');for(var value:entries)text.append(ObservationRules.Watch.input(value)).append('\n');
        String result=text.toString();watch(result);return result;
    }
}
