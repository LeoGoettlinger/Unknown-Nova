package dev.unknownnova.core.features.combined;

import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Original bounded Nova-only clipboard text, never file/network/command import.
 * No IDs, selected route, server identity or activation state. Coordinate privacy is the user's choice.
 */
public final class WaypointExchange {
    public static final int MAX_BYTES=32768;
    private static final String HEADER="unknown-nova-waypoints\t1\n";
    private WaypointExchange(){}
    private static void bounded(String text){
        if(text==null || text.length()>MAX_BYTES)throw new IllegalArgumentException("Wegpunkttext fehlt/zu groß (32 KiB)");
        try{
            var encoded=StandardCharsets.UTF_8.newEncoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).encode(CharBuffer.wrap(text));
            if(encoded.remaining()>MAX_BYTES)throw new IllegalArgumentException("Wegpunkttext zu groß");
        }catch(CharacterCodingException invalid){throw new IllegalArgumentException("Ungültiger Unicode-Text",invalid);}
    }
    public static String encode(List<WaypointBook.Point> points){
        if(points==null || points.isEmpty() || points.size()>WaypointBook.LIMIT)throw new IllegalArgumentException("1–64 Wegpunkte erforderlich");
        var text=new StringBuilder(HEADER);
        for(var p:points){if(p==null)throw new IllegalArgumentException("Fehlender Wegpunkt");text.append(p.dimension()).append('\t').append(p.x()).append('\t').append(p.y()).append('\t').append(p.z()).append('\t').append(p.name()).append('\n');}
        String result=text.toString();bounded(result);return result;
    }
    private static int coordinate(String value){
        if(!value.matches("-?(?:0|[1-9][0-9]{0,7})"))throw new IllegalArgumentException("Ganzzahlige absolute Koordinaten erforderlich");
        int result=Integer.parseInt(value);
        if(!Integer.toString(result).equals(value) || Math.abs((long)result)>WaypointBook.COORDINATE_LIMIT)throw new IllegalArgumentException("Koordinaten außerhalb ±30000000");
        return result;
    }
    public static int coordinateText(String value){if(value==null || value.length()>9)throw new IllegalArgumentException("Koordinate fehlt/zu lang");return coordinate(value);}
    public static List<WaypointBook.Draft> decode(String text){
        bounded(text);
        if(!text.startsWith(HEADER) || !text.endsWith("\n"))throw new IllegalArgumentException("Nur Nova-Wegpunktformat v1 mit LF-Zeilenende");
        String[] lines=text.substring(HEADER.length()).split("\n",-1);
        if(lines.length<2 || lines.length>WaypointBook.LIMIT+1)throw new IllegalArgumentException("1–64 Wegpunkte erforderlich");
        var points=new ArrayList<WaypointBook.Draft>();
        for(int i=0;i<lines.length-1;i++){
            String[] fields=lines[i].split("\t",-1);
            if(fields.length!=5)throw new IllegalArgumentException("Ungültige Wegpunktzeile");
            var p=new WaypointBook.Draft(fields[4],fields[0],coordinate(fields[1]),coordinate(fields[2]),coordinate(fields[3]));
            if(!p.name().equals(fields[4]))throw new IllegalArgumentException("Name nicht normalisiert");
            points.add(p);
        }
        return List.copyOf(points);
    }
}
