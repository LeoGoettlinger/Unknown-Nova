package dev.unknownnova.core.features.combined;

import java.util.HashSet;
import java.util.Locale;
import java.util.StringJoiner;

/** Donut dcbb34b (MIT) combat decisions and the shared CrystalAura-style friend-name format. */
public final class CombatRules {
    private CombatRules(){}
    public static String cleanFriends(String value){
        if(value==null||value.isBlank())return "";
        var seen=new HashSet<String>();var clean=new StringJoiner(", ");
        for(String name:value.split("[,\\s]+")){
            if(!name.matches("[A-Za-z0-9_]{1,16}")||!seen.add(name.toLowerCase(Locale.ROOT)))continue;
            if(clean.length()+(clean.length()==0?0:2)+name.length()>640)break;
            clean.add(name);
        }return clean.toString();
    }
    public static boolean isFriend(String friends,String name){
        if(name==null||friends==null||friends.isEmpty())return false;
        for(String friend:friends.split("[,\\s]+"))if(friend.equalsIgnoreCase(name))return true;
        return false;
    }
    public static boolean critAllows(int mode,boolean stance,boolean falling,long tick,long airborneSince){
        if(mode<0||mode>2)throw new IllegalArgumentException("Critical mode");
        boolean critical=stance&&falling;
        return mode==0||mode==2&&critical||mode==1&&(critical||!stance||airborneSince>=0&&tick-airborneSince>=12);
    }
    public static int confirmationTicks(int latency){return Math.clamp(12+latency/25,12,40);}
}
