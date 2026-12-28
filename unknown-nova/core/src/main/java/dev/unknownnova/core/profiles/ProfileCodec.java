package dev.unknownnova.core.profiles;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/** Nova-only bounded text format. No JSON coercion, activation, commands or polymorphic types. */
public final class ProfileCodec {
    public static final int MAX_BYTES=65536, MAX_ENTRIES=1024;
    private static final String HEADER="unknown-nova-profile\t1\n";
    private ProfileCodec(){}
    public static String name(String value){
        if(value==null || !value.matches("[a-z0-9][a-z0-9_-]{0,31}"))throw new IllegalArgumentException("Name: a-z, 0-9, _ oder -, maximal 32 Zeichen");
        // Avoid Windows device filenames even though unsupported providers fail closed separately.
        if(value.matches("(?:con|prn|aux|nul|com[0-9]|lpt[0-9])"))throw new IllegalArgumentException("Reservierter Profilname");
        return value;
    }
    private static void entry(String key,String value){
        if(key==null || !key.matches("[a-z][a-z0-9-]*(?:\\.[a-z][a-z0-9-]*){1,2}") || key.length()>160)
            throw new IllegalArgumentException("Ungültiger Profilschlüssel");
        if(value==null || !(value.matches("[bid]:[a-zA-Z0-9+.-]{1,32}") || value.length()<=642 && (value.matches("n:(?:-|[A-Za-z0-9_]{1,16}(?:\\.[A-Za-z0-9_]{1,16})*)") || value.matches("r:(?:-|[a-z0-9_.-]+:[a-z0-9_./-]+(?:,[a-z0-9_.-]+:[a-z0-9_./-]+)*)"))))throw new IllegalArgumentException("Ungültiger Profilwert");
    }
    public static byte[] encode(Map<String,String> values){
        if(values.size()>MAX_ENTRIES)throw new IllegalArgumentException("Zu viele Profilwerte");
        var text=new StringBuilder(HEADER);
        new TreeMap<>(values).forEach((key,value)->{entry(key,value);text.append(key).append('\t').append(value).append('\n');});
        byte[] result=text.toString().getBytes(StandardCharsets.US_ASCII);
        if(result.length>MAX_BYTES)throw new IllegalArgumentException("Profil zu groß");
        return result;
    }
    public static Map<String,String> decode(byte[] bytes){
        if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("Profil zu groß");
        for(byte value:bytes)if(value<0)throw new IllegalArgumentException("Profil ist kein Nova-ASCII-Format");
        String text=new String(bytes,StandardCharsets.US_ASCII);
        if(!text.startsWith(HEADER) || !text.endsWith("\n"))throw new IllegalArgumentException("Unbekanntes/abgebrochenes Profilformat");
        var result=new TreeMap<String,String>();
        for(String line:text.substring(HEADER.length()).split("\n",-1)){
            if(line.isEmpty())continue;
            int separator=line.indexOf('\t');
            if(separator<1 || separator!=line.lastIndexOf('\t'))throw new IllegalArgumentException("Ungültige Profilzeile");
            String key=line.substring(0,separator),value=line.substring(separator+1);entry(key,value);
            if(result.putIfAbsent(key,value)!=null || result.size()>MAX_ENTRIES)throw new IllegalArgumentException("Doppelte/zu viele Profilwerte");
        }
        return Map.copyOf(result);
    }
}
