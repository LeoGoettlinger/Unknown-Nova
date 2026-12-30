package dev.unknownnova.core.features.combined;

import java.util.Locale;

/** Pure display-only policies; no positions, options, light or world clocks are written. */
public final class ViewRules {
    private ViewRules() {}
    public static float zoom(float vanilla, boolean active, double factor) {
        if (!active) return vanilla;
        if (!Double.isFinite(factor) || factor < 1 || factor > 16) throw new IllegalArgumentException("Zoom factor");
        if (!Float.isFinite(vanilla) || vanilla <= 0) return vanilla;
        return Math.min(vanilla, Math.max(1f, (float)(vanilla / factor)));
    }
    public static String position(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return "XYZ nicht verfügbar";
        // Floor, not truncation: -0.5 is block -1, including linked-dimension coordinates.
        return String.format(Locale.ROOT,"XYZ %.0f / %.0f / %.0f",Math.floor(x),Math.floor(y),Math.floor(z));
    }
    public record ChunkAddress(int chunkX,int sectionY,int chunkZ,int localX,int localY,int localZ){}
    /** Received block-coordinate arithmetic only, not a chunk lookup/load or region-file promise. */
    public static ChunkAddress chunkAddress(int x,int y,int z){return new ChunkAddress(Math.floorDiv(x,16),Math.floorDiv(y,16),Math.floorDiv(z,16),Math.floorMod(x,16),Math.floorMod(y,16),Math.floorMod(z,16));}
    public static java.util.List<String> chunkLines(int x,int y,int z){
        var p=chunkAddress(x,y,z);return java.util.List.of("Chunk XZ "+p.chunkX()+" / "+p.chunkZ()+" · Abschnitt Y "+p.sectionY(),"Chunk-intern XYZ "+p.localX()+" / "+p.localY()+" / "+p.localZ());
    }
    public static String linkedPosition(double x, double z, boolean nether) {
        double scale = nether ? 8 : 1d/8;
        if (!Double.isFinite(x * scale) || !Double.isFinite(z * scale)) return "Umrechnung nicht verfügbar";
        return String.format(Locale.ROOT,"%s XZ %.0f / %.0f",nether?"Overworld":"Nether",Math.floor(x*scale),Math.floor(z*scale));
    }
    /** Independent render-effect policy. A false original is never enabled by Nova. */
    public static boolean suppressEffect(boolean active,boolean world,boolean player,boolean ownCamera,int mask,int surface,boolean original){
        if(mask<0||mask>63||surface<0||surface>5)throw new IllegalArgumentException("Render effect selector");
        return original && active && world && player && ownCamera && (mask&(1<<surface))!=0;
    }
    /** Six overlay selectors; context never confers immunity or changes the underlying state. */
    public static boolean suppressOverlay(boolean active,boolean world,boolean player,boolean firstPerson,boolean ownCamera,int mask,int surface){
        if(mask<0||mask>63||surface<0||surface>5)throw new IllegalArgumentException("Overlay selector");
        return active && world && player && firstPerson && ownCamera && (mask&(1<<surface))!=0;
    }
    /** Match only the two vanilla camera textures, not arbitrary equipment/mod overlays. */
    public static int comfortTexture(String id){
        if(id==null)return -1;
        return switch(id){case "minecraft:textures/misc/pumpkinblur.png","minecraft:misc/pumpkinblur"->4;
            case "minecraft:textures/misc/powder_snow_outline.png","minecraft:misc/powder_snow_outline"->5;default->-1;};
    }
    public static boolean suppressMotion(boolean active,boolean selected,boolean world,boolean player){return active && selected && world && player;}
    public static String heading(double yaw){
        if(!Double.isFinite(yaw))return "Blick nicht verfügbar";
        double degrees=((yaw%360)+360)%360;
        String[] points={"Süden","Südwest","Westen","Nordwest","Norden","Nordost","Osten","Südost"};
        return "Blick: "+points[(int)Math.floor((degrees+22.5)/45)%8]+" · "+Math.round(degrees)%360+"°";
    }
    public static String horizontalSpeed(double x,double z){
        double speed=Math.hypot(x,z);
        if(!Double.isFinite(speed) || !Double.isFinite(speed*20))return "Bewegung nicht verfügbar";
        return String.format(Locale.ROOT,"Horizontal %.3f B/Tick (~%.2f B/s)",speed,speed*20);
    }
    public static boolean targetContext(boolean screen,boolean focused,boolean paused,boolean alive,boolean spectator,double distanceSquared,double reach){
        return !screen && focused && !paused && alive && !spectator && Double.isFinite(distanceSquared) && distanceSquared>=0 && Double.isFinite(reach) && reach>0 && distanceSquared<=reach*reach;
    }
    public static java.util.List<String> target(String id,int x,int y,int z){
        if(id==null || id.length()>256 || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Block identifier");
        return java.util.List.of("Zielblock: "+id,"Block XYZ "+x+" / "+y+" / "+z);
    }
    public static String extremum(String label,LightSurvey.Sample sample){
        if(!"Minimum".equals(label) && !"Maximum".equals(label))throw new IllegalArgumentException("Extremum label");
        return sample==null?label+": keine verfügbaren Werte":label+" "+sample.block()+" bei "+sample.x()+" / "+sample.y()+" / "+sample.z();
    }
    public static String light(int block, int sky) {
        if (block < 0 || block > 15 || sky < 0 || sky > 15) throw new IllegalArgumentException("Light range");
        return "Licht · Block " + block + " / Himmel " + sky;
    }
}
