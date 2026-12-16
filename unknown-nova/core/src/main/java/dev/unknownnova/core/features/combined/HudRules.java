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
    public static boolean near(double distanceSquared,double range){return Double.isFinite(distanceSquared) && distanceSquared>=0 && Double.isFinite(range) && range>=1 && range<=128 && distanceSquared<=range*range;}
}
