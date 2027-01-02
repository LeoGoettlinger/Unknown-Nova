package dev.unknownnova.core.features.combined;

import java.util.Arrays;
import java.util.List;

/** Own bounded diagnostic grid, not donor chunk scanner, source finder or spawn predictor.
 * Client thread only; immutable completed histogram plus at most two extrema positions.
 * No per-sample geometry list or second scan.
 */
public final class LightSurvey {
    public static final int BUDGET=27;
    @FunctionalInterface public interface Reader { int read(int x,int y,int z); } // -1 unavailable, else block*16+sky
    public record Sample(int x,int y,int z,int block,int sky){
        public Sample{if(block<0 || block>15 || sky<0 || sky>15)throw new IllegalArgumentException("Light sample");}
    }
    public record Result(int x,int y,int z,int radius,int available,int unavailable,List<Integer> block,List<Integer> sky,Sample minimum,Sample maximum) {
        public Result { block=List.copyOf(block);sky=List.copyOf(sky); }
        public int lowBlock(int threshold){if(threshold<0 || threshold>15)throw new IllegalArgumentException("Light threshold");return block.subList(0,threshold+1).stream().mapToInt(Integer::intValue).sum();}
    }
    private final Thread owner=Thread.currentThread();
    private final int[] block=new int[16],sky=new int[16];
    private int x,y,z,radius,index,missing;
    private boolean collecting;
    private Sample minimum,maximum;
    private Result result;
    private void check(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong client thread");}
    public void begin(int x,int y,int z,int radius){
        check();if(radius<1 || radius>4 || x<Integer.MIN_VALUE+4 || x>Integer.MAX_VALUE-4 || y==Integer.MIN_VALUE || y==Integer.MAX_VALUE || z<Integer.MIN_VALUE+4 || z>Integer.MAX_VALUE-4)throw new IllegalArgumentException("Survey bounds");
        this.x=x;this.y=y;this.z=z;this.radius=radius;index=0;missing=0;collecting=true;result=null;minimum=maximum=null;Arrays.fill(block,0);Arrays.fill(sky,0);
    }
    public boolean centeredAt(int x,int y,int z,int radius){check();return (collecting || result!=null) && this.x==x && this.y==y && this.z==z && this.radius==radius;}
    public int step(Reader reader){
        check();if(!collecting)return 0;
        int width=radius*2+1,total=width*width*3,reads=0;
        while(index<total && reads<BUDGET){
            int i=index++,sx=x+(i%width)-radius,sy=y+i/(width*width)-1,sz=z+(i/width)%width-radius;
            int value=reader.read(sx,sy,sz);reads++;
            if(value == -1)missing++;else if(value>=0 && value<=255){
                block[value/16]++;sky[value%16]++;var sample=new Sample(sx,sy,sz,value/16,value%16);
                if(minimum==null || sample.block()<minimum.block() || sample.block()==minimum.block() && nearer(sample,minimum))minimum=sample;
                if(maximum==null || sample.block()>maximum.block() || sample.block()==maximum.block() && nearer(sample,maximum))maximum=sample;
            }else throw new IllegalArgumentException("Light sample");
        }
        if(index==total){collecting=false;result=new Result(x,y,z,radius,total-missing,missing,Arrays.stream(block).boxed().toList(),Arrays.stream(sky).boxed().toList(),minimum,maximum);}
        return reads;
    }
    private long distance(Sample sample){long dx=(long)sample.x()-x,dy=(long)sample.y()-y,dz=(long)sample.z()-z;return dx*dx+dy*dy+dz*dz;}
    private boolean nearer(Sample a,Sample b){
        int order=Long.compare(distance(a),distance(b));if(order==0)order=Integer.compare(a.x(),b.x());if(order==0)order=Integer.compare(a.y(),b.y());if(order==0)order=Integer.compare(a.z(),b.z());return order<0;
    }
    public Result result(){check();return result;}
    public boolean collecting(){check();return collecting;}
    public void clear(){check();collecting=false;result=null;minimum=maximum=null;index=0;}
}
