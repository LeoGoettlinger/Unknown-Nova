package net.spectre.client.module.impl.render.ore;

import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import net.spectre.client.module.setting.*;

/** Seed remains decimal text, private in ordinary module shares; invalid input is reported, never replaced. */
public final class OrePredictionControls {
    private final OrePredictionSettings state;
    private final StringSetting seed;
    private final BooleanSetting emerald,coal,tracers,hud;
    private final NumberSetting radius,opacity;
    private final ColorSetting emeraldColor,coalColor;
    public final NumberSetting renderLimit,tracerLimit,hudX,hudY;
    public OrePredictionControls(OrePredictionSettings state,BiConsumer<String,Setting> register,BooleanSupplier visible,Runnable rescan) {
        this.state=state;
        seed=new StringSetting("Numeric World Seed (signed 64 bit)",state.seed);seed.privateValue();
        emerald=new BooleanSetting("Predicted Deepslate Emerald",state.emerald);coal=new BooleanSetting("Predicted Deepslate Coal",state.coal);
        tracers=new BooleanSetting("Prediction Tracers",state.tracers);hud=new BooleanSetting("Prediction Status HUD",state.showHud);
        radius=new NumberSetting("Prediction Radius (chunks)",state.radius,1,8).step(1);
        opacity=new NumberSetting("Prediction Opacity",state.opacity,0,255).step(1);
        emeraldColor=new ColorSetting("Predicted Emerald Color",0xff000000|state.emeraldColor);coalColor=new ColorSetting("Predicted Coal Color",0xff000000|state.coalColor);
        renderLimit=new NumberSetting("Maximum Prediction Boxes",2048,128,8192).step(128);
        tracerLimit=new NumberSetting("Maximum Prediction Tracers",128,0,512).step(16);
        hudX=new NumberSetting("Prediction HUD X",.02f,0,1);hudY=new NumberSetting("Prediction HUD Y",.8f,0,1);
        String[] ids={"seed","emerald","coal","tracers","hud","radius","opacity","emerald-color","coal-color","render-limit","tracer-limit","hud-x","hud-y","rescan"};
        Setting[] settings={seed,emerald,coal,tracers,hud,radius,opacity,emeraldColor,coalColor,renderLimit,tracerLimit,hudX,hudY,new ActionSetting("Rescan Original Ore Predictions",rescan)};
        for(int i=0;i<ids.length;i++){register.accept("prediction-"+ids[i],settings[i]);settings[i].visibleWhen(visible);}
        tracerLimit.visibleWhen(()->visible.getAsBoolean()&&tracers.get());
        hudX.visibleWhen(()->visible.getAsBoolean()&&hud.get());hudY.visibleWhen(()->visible.getAsBoolean()&&hud.get());
    }
    public void sync() {
        state.seed=seed.get();state.emerald=emerald.get();state.coal=coal.get();state.tracers=tracers.get();state.showHud=hud.get();state.radius=radius.getInt();state.opacity=opacity.getInt();state.emeraldColor=emeraldColor.rgb();state.coalColor=coalColor.rgb();state.sanitize();
    }
}
