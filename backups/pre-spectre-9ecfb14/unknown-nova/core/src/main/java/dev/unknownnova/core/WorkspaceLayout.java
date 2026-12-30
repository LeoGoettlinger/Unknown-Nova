package dev.unknownnova.core;

/** Geometry for Nova's new floating ClickGUI: top categories, module grid and responsive inspector.
 * Logical GUI pixels; no game state, graphics or settings mutations. */
public record WorkspaceLayout(int x,int y,int width,int height,int columns,int rows,int cardWidth,int inspectorWidth) {
    public static WorkspaceLayout of(int width,int height) {
        if(width<320 || height<240 || width>32768 || height>32768)throw new IllegalArgumentException("Workspace viewport");
        int w=Math.min(1100,width-16),h=Math.min(720,height-16),inspector=w>=660 && h>=330?212:0;
        int available=w-28-(inspector==0?0:inspector+12);
        int columns=Math.min(3,Math.max(1,(available+8)/208));
        int card=(available-(columns-1)*8)/columns;
        return new WorkspaceLayout((width-w)/2,(height-h)/2,w,h,columns,Math.max(1,(h-151+8)/72),card,inspector);
    }
    public int capacity(){return columns*rows;}
    public int gridX(){return x+14;}
    public int gridY(){return y+92;}
    public int gridWidth(){return columns*cardWidth+(columns-1)*8;}
    public int cardX(int index){check(index);return gridX()+(index%columns)*(cardWidth+8);}
    public int cardY(int index){check(index);return gridY()+(index/columns)*72;}
    public int inspectorX(){return x+width-14-inspectorWidth;}
    public int footerY(){return y+height-28;}
    private void check(int index){if(index<0 || index>=capacity())throw new IllegalArgumentException("Workspace cell");}
}
