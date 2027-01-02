package dev.unknownnova.core.features.combined;

import java.util.Locale;

/** Own display-only policies. Local ticks/stages are not server confirmations or wall-clock forecasts. */
public final class HudRules {
    private HudRules() {}
    public record Panel(int x,int y,int width,int height) {}
    public static Panel panel(int viewportWidth,int viewportHeight,int width,int height,double x,double y){
        if(viewportWidth<1 || viewportHeight<1 || width<1 || height<1 || !Double.isFinite(x) || !Double.isFinite(y) || x<0 || x>100 || y<0 || y>100)throw new IllegalArgumentException("HUD bounds");
        int w=Math.min(width,viewportWidth),h=Math.min(height,viewportHeight);
        int mx=Math.min(4,(viewportWidth-w)/2),my=Math.min(4,(viewportHeight-h)/2);
        return new Panel(mx+(int)Math.round((viewportWidth-w-2*mx)*(x/100)),my+(int)Math.round((viewportHeight-h-2*my)*(y/100)),w,h);
    }
    /** Own received health only. Absorption is displayed separately and excluded from this ratio. */
    public static boolean healthWarning(double health,double maximum,int percent){
        if(percent<0 || percent>100)throw new IllegalArgumentException("Health warning percent");
        return percent>0 && Double.isFinite(health) && Double.isFinite(maximum) && health>=0 && maximum>0 && health/maximum<=percent/100d;
    }
    /** Category0 beneficial/1 harmful/2 neutral; filter0 all/1 harmful/2 beneficial/3 neutral. */
    public static boolean acceptEffect(int category,int filter){
        if(category<0 || category>2 || filter<0 || filter>3)throw new IllegalArgumentException("Effect display category");
        return filter==0 || category==(filter==1?1:filter==2?0:2);
    }
    public static String effectFilter(int filter){
        if(filter<0 || filter>3)throw new IllegalArgumentException("Effect display filter");
        return "Effektfilter: "+switch(filter){case 0->"alle";case 1->"schädlich";case 2->"nützlich";default->"neutral";};
    }
    public static String attackCooldown(double strength){
        return !Double.isFinite(strength) || strength<0 || strength>1?"Angriffsladung: unbekannt":"Angriffsladung: "+(int)Math.floor(strength*100)+" % (lokal)";
    }
    public static boolean proximityWarning(double distanceSquared,int blocks){
        if(blocks<0 || blocks>128)throw new IllegalArgumentException("Proximity display bounds");
        return blocks>0 && Double.isFinite(distanceSquared) && distanceSquared>=0 && distanceSquared<=(double)blocks*blocks;
    }
    public static String duration(int ticks,boolean infinite){
        if(infinite)return "∞";
        long seconds=(Math.max(0,(long)ticks)+19)/20;
        return (seconds/60)+":"+String.format(Locale.ROOT,"%02d",seconds%60);
    }
    public static String fuse(int ticks){return Math.max(0,ticks)+" Ticks (~"+String.format(Locale.ROOT,"%.1f",Math.max(0,ticks)/20d)+" s)";}
    public static String breaking(int stage){
        if(stage<0 || stage>9)throw new IllegalArgumentException("Break stage");
        return (stage*10)+"–"+(stage*10+9)+" % · lokal";
    }
    public static int durability(int damage,int max){
        if(max<=0 || damage<0)return -1;
        return (int)Math.max(0,Math.min(100,((long)max-damage)*100/max));
    }
    public static java.util.List<String> survival(int air,int maximumAir,int fireTicks){
        String oxygen=maximumAir<=0?"Luft: nicht verfügbar":"Luft: "+Math.max(0,Math.min(air,maximumAir))+" / "+maximumAir+" Ticks";
        return java.util.List.of(oxygen,"Feuer: "+Math.max(0,fireTicks)+" Ticks (lokal)");
    }
    public static boolean foodWarning(int food,int threshold){
        if(threshold<0 || threshold>20)throw new IllegalArgumentException("Food display bounds");
        return food>=0 && food<=20 && threshold>0 && food<=threshold;
    }
    /** Prefix warning stays visible even in the shared clipped card. No custom item names. */
    public static String equipment(String slot,int damage,int max,int threshold){
        if(slot==null || slot.isBlank() || slot.length()>16 || slot.chars().anyMatch(Character::isISOControl) || threshold<0 || threshold>100)throw new IllegalArgumentException("Equipment display bounds");
        int percent=durability(damage,max);if(percent<0)return "";
        long remaining=Math.max(0,max-(long)damage);
        boolean warning=threshold>0 && remaining*100<=((long)max)*threshold;
        return (warning?"! ":"")+slot+": "+percent+" % ("+remaining+"/"+max+")";
    }
    /** Same bounded TNT sample set; selected ordering must not imply global completeness. */
    public static int compareTnt(int ticksA,double distanceA,int idA,int ticksB,double distanceB,int idB,boolean fuseFirst){
        if(ticksA<0 || ticksB<0 || !Double.isFinite(distanceA) || distanceA<0 || !Double.isFinite(distanceB) || distanceB<0)throw new IllegalArgumentException("TNT sample bounds");
        int result=fuseFirst?Integer.compare(ticksA,ticksB):Double.compare(distanceA,distanceB);
        if(result==0 && fuseFirst)result=Double.compare(distanceA,distanceB);
        return result==0?Integer.compare(idA,idB):result;
    }
    public static String fuseLine(int ticks,int warningTicks){
        if(warningTicks<0 || warningTicks>2000)throw new IllegalArgumentException("Fuse warning bounds");
        return (warningTicks>0 && ticks>=0 && ticks<=warningTicks?"! BALD · ":"")+fuse(ticks);
    }
    public static boolean near(double distanceSquared,double range){return Double.isFinite(distanceSquared) && distanceSquared>=0 && Double.isFinite(range) && range>=1 && range<=128 && distanceSquared<=range*range;}
}
