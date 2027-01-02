package dev.unknownnova.core.features.timers;

/** Original bounded progress-card appearance. Logical base geometry remains216x124;
 * scale applies to the complete renderer, opacity only to its background, never timer state.
 */
public final class ProgressStyle {
    private ProgressStyle(){}
    public record Style(int scalePercent,int palette,int opacityPercent){
        public Style {
            if(scalePercent<50 || scalePercent>200 || palette<0 || palette>2 || opacityPercent<0 || opacityPercent>100)throw new IllegalArgumentException("Progress appearance bounds");
        }
        public float scale(){return scalePercent/100f;}
        public int width(){return (216*scalePercent+99)/100;}
        public int height(){return (124*scalePercent+99)/100;}
        public int stageColor(){return switch(palette){case 1->0xff6ee7ed;case 2->0xffffcf80;default->0xffb694ec;};}
        public int barColor(){return switch(palette){case 1->0xff8ce8c9;case 2->0xffff9e80;default->0xffe879b9;};}
        public int background(){return ((242*opacityPercent+50)/100<<24)|0x001f162b;}
    }
    public static Style defaults(){return new Style(100,0,100);}
}
