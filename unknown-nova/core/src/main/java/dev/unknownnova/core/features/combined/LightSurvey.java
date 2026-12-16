package dev.unknownnova.core.features.combined;

import java.util.Arrays;
import java.util.List;

/** Own bounded diagnostic grid, not donor chunk scanner, source finder or spawn predictor.
 * Client thread only; one immutable completed result. No coordinates/geometry retained per sample.
 */
public final class LightSurvey {
    public static final int BUDGET=27;
    @FunctionalInterface public interface Reader { int read(int x,int y,int z); } // -1 unavailable, else block*16+sky
    public record Result(int x,int y,int z,int radius,int available,int unavailable,List<Integer> block,List<Integer> sky) {
        public Result { block=List.copyOf(block);sky=List.copyOf(sky); }
        public int lowBlock(int threshold){if(threshold<0 || threshold>15)throw new IllegalArgumentException("Light threshold");return block.subList(0,threshold+1).stream().mapToInt(Integer::intValue).sum();}
    }
    private final Thread owner=Thread.currentThread();
    private final int[] block=new int[16],sky=new int[16];
    private int x,y,z,radius,index,missing;
    private boolean collecting;
    private Result result;
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public void begin(int x,int y,int z,int radius){
        check();if(radius<1 || radius>4 || x<Integer.MIN_VALUE+4 || x>Integer.MAX_VALUE-4 || y==Integer.MIN_VALUE || y==Integer.MAX_VALUE || z<Integer.MIN_VALUE+4 || z>Integer.MAX_VALUE-4)throw new IllegalArgumentException("Survey bounds");
        this.x=x;this.y=y;this.z=z;this.radius=radius;index=0;missing=0;collecting=true;result=null;Arrays.fill(block,0);Arrays.fill(sky,0);
    }
    public boolean centeredAt(int x,int y,int z,int radius){check();return (collecting || result!=null) && this.x==x && this.y==y && this.z==z && this.radius==radius;}
    public int step(Reader reader){
        check();if(!collecting)return 0;
        int width=radius*2+1,total=width*width*3,reads=0;
        while(index<total && reads<BUDGET){
            int i=index++,value=reader.read(x+(i%width)-radius,y+i/(width*width)-1,z+(i/width)%width-radius);reads++;
            if(value == -1)missing++;else if(value>=0 && value<=255){block[value/16]++;sky[value%16]++;}else throw new IllegalArgumentException("Light sample");
        }
        if(index==total){collecting=false;result=new Result(x,y,z,radius,total-missing,missing,Arrays.stream(block).boxed().toList(),Arrays.stream(sky).boxed().toList());}
        return reads;
    }
    public Result result(){check();return result;}
    public boolean collecting(){check();return collecting;}
    public void clear(){check();collecting=false;result=null;index=0;}
}
