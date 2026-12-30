package dev.unknownnova.core.features.combined;

import java.util.LinkedHashSet;

/** Pinned Meteor / LiquidBounce AutoTool scoring and bounded registry-ID filters.
 * Pure values only: selection never mutates stacks, bindings or inventory here. */
public final class ToolRules {
    private ToolRules(){}
    /** Canonical comma-separated IDs; no tags, wildcards, commands or silent truncation. */
    public static String cleanIds(String text){
        if(text==null || text.length()>640)throw new IllegalArgumentException("Tool ID list length");
        var ids=new LinkedHashSet<String>();
        if(!text.isBlank())for(String token:text.trim().split("[,\\s]+")){
            if(!token.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Use namespaced registry IDs");
            ids.add(token);
        }
        if(ids.size()>24)throw new IllegalArgumentException("At most24 tool filter entries");
        String result=String.join(", ",ids);if(result.length()>640)throw new IllegalArgumentException("Tool ID list length");return result;
    }
    public static boolean member(String canonical,String id){
        if(canonical.isEmpty())return false;
        for(String token:canonical.split(", "))if(token.equals(id))return true;
        return false;
    }
    public static boolean allows(int mode,boolean member){if(mode<0||mode>1)throw new IllegalArgumentException("Filter mode");return mode==1?member:!member;}
    public static boolean protectedTool(boolean enabled,boolean damageable,int damage,int maximum,int percent){
        if(percent<1||percent>100)throw new IllegalArgumentException("Anti-break percent");
        return enabled && damageable && (maximum<=0 || damage<0 || damage>=maximum || maximum-(long)damage<(long)maximum*percent/100);
    }
    public static double meteor(double speed,boolean tool,boolean correct,boolean special,int unbreaking,int efficiency,int mending,int fortune,int silk,int preference){
        if(preference<0||preference>2)throw new IllegalArgumentException("Enchant preference");
        if(!Double.isFinite(speed)||speed<0||!tool||!correct&&!special)return -1;
        return speed*1000+unbreaking+efficiency+mending+(preference==1?fortune:preference==2?silk:0);
    }
    public static double liquid(double speed,int efficiency,boolean ignoreDurability,boolean damageable,int damage,int maximum){
        if(!Double.isFinite(speed)||speed<0||efficiency<0)return -1;
        if(!ignoreDurability && damageable && maximum-(long)damage<=2)return -1;
        return speed+(speed>1&&efficiency>0?Math.min(1024,(double)efficiency*efficiency+1):0);
    }
    /** Source SilkTouchHandler: on listed blocks whitelist requires silk,
     * blacklist rejects silk; unlisted blocks remain eligible in either mode. */
    public static boolean silkAllows(boolean enabled,boolean listed,int mode,int silk){
        if(mode<0||mode>1)throw new IllegalArgumentException("Silk filter mode");
        return !enabled || !listed || (mode==1)==(silk>0);
    }
}
