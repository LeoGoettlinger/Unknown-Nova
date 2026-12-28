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
    public static void main(String[] args){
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
