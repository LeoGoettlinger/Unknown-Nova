package net.spectre.client.module.impl.misc.sound;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.spectre.client.module.setting.*;
import net.spectre.client.module.StableId;

/** Uses existing Spectre setting widgets; no additional GUI, registry or config file. */
public final class SoundControls {
    private final SoundDetectorSettings state;
    private final BiConsumer<String, Setting> register;
    private final List<Runnable> reads = new ArrayList<>(), writes = new ArrayList<>();
    public final ModeSetting section;
    private boolean loading;
    private boolean dirty;

    public SoundControls(SoundDetectorSettings state, BiConsumer<String, Setting> register) {
        this.state=state; this.register=register;
        section=add("controls", new ModeSetting("Sound Settings", "Detection", "Detection", "Presentation", "Rules", "Zones", "Profiles", "Evidence"));
        number("range","Range","range",0,512,"Detection");
        number("min-range","Minimum Range","minRange",0,512,"Detection");
        number("min-height","Minimum Y","minHeight",-4096,4096,"Detection");
        number("max-height","Maximum Y","maxHeight",-4096,4096,"Detection");
        number("warning","Warning Score","warningThreshold",1,100,"Detection");
        number("critical","Critical Score","criticalThreshold",1,100,"Detection");
        number("cooldown","Cooldown Seconds","cooldownSeconds",.1,300,"Detection");
        for(String field:List.of("selfWindowSeconds","evidenceSeconds","warmupSeconds","groupingHorizontal","groupingVertical","dedupeMillis","historyLimit","maxIncidents","maxObservations")) {
            double min=0,max=switch(field) {case "selfWindowSeconds"->3;case "evidenceSeconds"->60;case "warmupSeconds"->10;case "groupingHorizontal"->32;case "groupingVertical"->64;case "dedupeMillis"->1000;case "historyLimit"->2000;case "maxIncidents"->512;default->4096;};
            number("detection-"+field,label(field),field,min,max,"Detection");
        }
        bool("players-only","Confirmed Players Only","playersOnly","Detection");
        bool("suppress-self","Suppress Own Activity","suppressSelf","Detection");
        for(String field:List.of("horizontalOnly","suppressProbableSelf","ignoreNonPlayers","includeClientDerived")) bool("detection-"+field,label(field),field,"Detection");
        for(String category:SoundDetectorSettings.CATEGORIES) {
            BooleanSetting setting=add("category-"+category,new BooleanSetting(SoundCatalog.humanize(category),state.categoryEnabled(category)));
            setting.visibleWhen(() -> section.is("Detection"));
            reads.add(() -> setting.set(state.categoryEnabled(category)));
            writes.add(() -> state.categories.put(category,setting.get()));
            setting.onChange(() -> { if(!loading) state.categories.put(category,setting.get()); });
        }
        ModeSetting preset=add("preset",new ModeSetting("Detection Preset",state.preset,SoundDetectorSettings.PRESETS.toArray(String[]::new)));
        preset.visibleWhen(() -> section.is("Detection"));
        reads.add(() -> preset.set(state.preset));
        action("apply-preset","Apply Detection Preset","Detection",() -> {state.applyPreset(preset.get());pull();});
        bool("popup","Popup","popup","Presentation");
        bool("chime","Sound","chime","Presentation");
        bool("chat","Chat","chat","Presentation");
        bool("hide-names","Hide Actor Names","hideNames","Presentation");
        BooleanSetting coordinates=add("coordinates",new BooleanSetting("Show Coordinates",!state.hideCoordinates));
        coordinates.visibleWhen(() -> section.is("Presentation"));
        reads.add(() -> {state.showCoordinates=!state.hideCoordinates;coordinates.set(state.showCoordinates);});
        writes.add(() -> {state.hideCoordinates=!coordinates.get();state.showCoordinates=coordinates.get();});
        coordinates.onChange(() -> {if(!loading){state.hideCoordinates=!coordinates.get();state.showCoordinates=coordinates.get();}});
        for(String field:List.of("worldMarkers","showInMenus","audioWhenHidden","showWhenHudHidden","respectHud","priorityFirst","compact","animation","shadow","showActor","showDirection","showDistance","showHeight","showCount","showReason","showAge","pinCritical")) bool("presentation-"+field,label(field),field,"Presentation");
        for(String field:List.of("sound","criticalSound","titleTemplate","detailTemplate")) text("presentation-"+field,label(field),field,"Presentation");
        for(String field:List.of("x","y","scale","opacity","textOpacity","borderOpacity","fontScale","durationSeconds","markerSeconds","volume","pitch","repeatCount","repeatIntervalSeconds","fadeInMillis","fadeOutMillis","slidePixels","width","padding","radius","borderThickness","maxCards")) {
            double max=switch(field) {case "scale","pitch","repeatIntervalSeconds"->2;case "fontScale"->1.5;case "durationSeconds"->60;case "markerSeconds"->120;case "repeatCount"->3;case "fadeInMillis","fadeOutMillis"->2000;case "slidePixels"->80;case "width"->640;case "padding","radius"->24;case "borderThickness"->4;case "maxCards"->5;default->1;};
            number("presentation-"+field,label(field),field,0,max,"Presentation");
        }
        for(String name:List.of("topColor","bottomColor","textColor","borderColor","warningColor","criticalColor")) {
            Field field=field(name);ColorSetting setting=add("presentation-"+name,new ColorSetting(label(name),0xff000000|((Number)value(field)).intValue()));
            setting.visibleWhen(() -> section.is("Presentation"));reads.add(() -> setting.setArgb(0xff000000|((Number)value(field)).intValue()));
            Runnable write=() -> set(field,setting.rgb());writes.add(write);setting.onChange(() -> {if(!loading) write.run();});
        }
        ModeSetting material=add("material",new ModeSetting("Material",state.material,"Glass","Solid","Minimal"));
        material.visibleWhen(() -> section.is("Presentation"));reads.add(() -> material.set(state.material));writes.add(() -> state.material=material.get());material.onChange(() -> {if(!loading)state.material=material.get();});
        bool("auto-profiles","Auto Load Server Profile","autoLoadProfiles","Profiles");
    }
    public <T extends Setting> T add(String id,T setting) {register.accept(StableId.legacy(label(id)),setting);setting.onChange(() -> {if(!loading)dirty=true;});return setting;}
    public void action(String id,String label,String group,Runnable action) {add(id,new ActionSetting(label,action)).visibleWhen(() -> section.is(group));}
    public void pull() {loading=true;try {reads.forEach(Runnable::run);}finally {loading=false;}}
    public void push() {writes.forEach(Runnable::run);state.sanitize();pull();dirty=false;}
    public void flush() {if(dirty){state.sanitize();pull();dirty=false;}}
    private void bool(String id,String label,String name,String group) {
        Field field=field(name);BooleanSetting setting=add(id,new BooleanSetting(label,(Boolean)value(field)));
        setting.visibleWhen(() -> section.is(group));reads.add(() -> setting.set((Boolean)value(field)));
        Runnable write=() -> set(field,setting.get());writes.add(write);setting.onChange(() -> {if(!loading)write.run();});
    }
    private void text(String id,String label,String name,String group) {
        Field field=field(name);StringSetting setting=add(id,new StringSetting(label,(String)value(field)));
        setting.visibleWhen(() -> section.is(group));reads.add(() -> setting.set((String)value(field)));
        Runnable write=() -> set(field,setting.get());writes.add(write);setting.onChange(() -> {if(!loading)write.run();});
    }
    private void number(String id,String label,String name,double min,double max,String group) {
        Field field=field(name);NumberSetting setting=add(id,new NumberSetting(label,((Number)value(field)).floatValue(),(float)min,(float)max));
        if(field.getType()==int.class)setting.step(1);
        setting.visibleWhen(() -> section.is(group));reads.add(() -> setting.set(((Number)value(field)).floatValue()));
        Runnable write=() -> {if(field.getType()==int.class)set(field,setting.getInt());else set(field,(double)setting.get());};
        writes.add(write);setting.onChange(() -> {if(!loading)write.run();});
    }
    private Field field(String name) {try {return SoundDetectorSettings.class.getField(name);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private Object value(Field field) {try {return field.get(state);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private void set(Field field,Object value) {try {field.set(state,value);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private static String label(String value) {return value.replaceAll("([a-z])([A-Z])","$1 $2");}
}
