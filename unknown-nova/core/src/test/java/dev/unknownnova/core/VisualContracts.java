package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.VisualRules;

/** Deterministic pure policy tests, not evidence of world lightmap or privacy/anonymity. */
public final class VisualContracts {
    private static int checks;
    private static void check(boolean result){checks++;if(!result)throw new AssertionError("Visual contract "+checks);}
    private static void invalid(double gamma){
        try{VisualRules.gamma(.5f,true,gamma);throw new AssertionError("Accepted invalid gamma");}
        catch(IllegalArgumentException expected){checks++;}
    }
    private static void hudDetailSelectors(){
        for(int mask=0;mask<64;mask++)for(int surface=0;surface<6;surface++)for(int context=0;context<8;context++){
            boolean enabled=(context&1)!=0,world=(context&2)!=0,player=(context&4)!=0;
            check(VisualRules.hideDetail(enabled,world,player,mask,surface)==(context==7 && (mask&(1<<surface))!=0));
        }
        for(int mask:new int[]{-1,64,Integer.MAX_VALUE})try{VisualRules.hideDetail(false,false,false,mask,0);throw new AssertionError("Accepted detail mask");}catch(IllegalArgumentException expected){checks++;}
        for(int surface:new int[]{-1,6,Integer.MAX_VALUE})try{VisualRules.hideDetail(false,false,false,0,surface);throw new AssertionError("Accepted detail surface");}catch(IllegalArgumentException expected){checks++;}
    }
    private static void outlineColors(){
        check(VisualRules.rgb(17,83,211)==0x1153d3);
        check(VisualRules.outlineHealth(10,20,true,0)==0xffff00);
        check(VisualRules.outlineHealth(10,20,false,0)==0x7f7f00);
        for(float maximum:new float[]{1,20,100,Float.MAX_VALUE})for(float health:new float[]{-1,0,.25f,.5f,1,10,20,50,100,Float.MAX_VALUE}){
            int meteor=VisualRules.outlineHealth(health,maximum,true,0),lb=VisualRules.outlineHealth(health,maximum,false,0);float ratio=Math.clamp(health/maximum,0,1);
            check((meteor&0xff0000ff)==0 && (lb&0xff0000ff)==0);
            check((meteor>>16)==255||(meteor>>8&255)==255);
            check(lb==((int)(255*(1-ratio))<<16|(int)(255*ratio)<<8));
        }
        for(float invalid:new float[]{0,-1,Float.NaN,Float.POSITIVE_INFINITY})check(VisualRules.outlineHealth(10,invalid,true,0x123456)==0x123456);
        check(VisualRules.outlineHealth(Float.NaN,20,false,0x123456)==0x123456);
        check(VisualRules.outlineDistance(0)==0xff0000 && VisualRules.outlineDistance(30)==0xffff00 && VisualRules.outlineDistance(60)==0x00ff00 && VisualRules.outlineDistance(10000)==0x00ff00);
        for(int n=0;n<=60000;n++){int rgb=VisualRules.outlineDistance(n/1000d);check((rgb&0xff)==0 && rgb>=0 && rgb<=0xffffff);}
        int[] categories={0xffffff,0x19ff19,0x1919ff,0xff1919,0xff19ff,0xafafaf};for(int i=0;i<6;i++)check(VisualRules.outlineCategory(i)==categories[i]);
        for(int policy=0;policy<3;policy++)for(int mask=0;mask<32;mask++)for(int alpha:new int[]{0,1,127,255}){
            boolean living=(mask&1)!=0,hurt=(mask&2)!=0,invisible=(mask&4)!=0,friend=(mask&8)!=0,target=(mask&16)!=0;
            int original=alpha<<24|0x654321,base=0x010203,f=0x123456,v=0x345678,h=0x56789a,t=0x789abc;
            int expected=target?t:policy==2&&living&&hurt?h:policy==2&&living&&invisible?v:policy!=0&&living&&friend?f:base;
            check(VisualRules.outlinePriority(original,base,policy,living,hurt,invisible,friend,target,f,v,h,t)==(alpha<<24|expected));
            check(VisualRules.outlinePriority(0,base,policy,living,hurt,invisible,friend,target,f,v,h,t)==0);
        }
        for(Runnable bad:java.util.List.<Runnable>of(()->VisualRules.rgb(-1,0,0),()->VisualRules.rgb(0,256,0),()->VisualRules.outlineDistance(-1),()->VisualRules.outlineDistance(Double.NaN),()->VisualRules.meteorGradient(Double.POSITIVE_INFINITY),()->VisualRules.outlineCategory(6),()->VisualRules.outlinePriority(1,1,3,true,false,false,false,false,1,1,1,1)))try{bad.run();throw new AssertionError("Accepted invalid outline color");}catch(IllegalArgumentException expected){checks++;}
    }
    public static void main(String[] args){
        outlineColors();hudDetailSelectors();
        for(float vanilla:new float[]{0,.5f,1,4,2000}){
            check(VisualRules.gamma(vanilla,false,16)==vanilla);
            check(VisualRules.gamma(vanilla,true,16)==Math.max(vanilla,16));
            check(VisualRules.gamma(vanilla,true,1000)==Math.max(vanilla,1000));
        }
        check(VisualRules.gamma(0,true,1)==1);
        check(VisualRules.gamma(Float.NaN,true,16)==16);
        check(VisualRules.gamma(Float.POSITIVE_INFINITY,true,16)==16);
        check(Float.isNaN(VisualRules.gamma(Float.NaN,false,16)));
        invalid(Double.NaN);invalid(Double.NEGATIVE_INFINITY);invalid(Double.POSITIVE_INFINITY);invalid(0);invalid(1001);
        for(boolean enabled:new boolean[]{false,true})for(boolean selected:new boolean[]{false,true})check(VisualRules.hide(enabled,selected)==(enabled&&selected));
        var setting=Setting.decimal("gamma","Gamma",16,1,1000);
        setting.set(1000d);check(setting.value()==1000);
        try{setting.set(Double.NaN);throw new AssertionError("NaN setting");}catch(IllegalArgumentException expected){checks++;}
        check(setting.value()==1000);
        for(int target=1;target<=15;target++){
            float v=.5f;for(int tick=0;tick<160;tick++){float old=v;v=VisualRules.ramp(v,target);check(v>=old&&v<=target);}check(v==target);
            check(VisualRules.ramp(target+1,target)==target+1);
        }
        for(boolean enabled:new boolean[]{false,true})for(int selected=0;selected<2;selected++)for(int layer=0;layer<2;layer++)for(int floor=0;floor<16;floor++)for(int value=0;value<16;value++)check(VisualRules.luminance(value,enabled,selected,layer,floor)==(enabled&&selected==layer?Math.max(value,floor):value));
        try{VisualRules.ramp(0,16);throw new AssertionError("Invalid ramp");}catch(IllegalArgumentException expected){checks++;}
        System.out.println("PASS "+checks+" visual policy checks; no in-world lighting/privacy acceptance");
    }
}
