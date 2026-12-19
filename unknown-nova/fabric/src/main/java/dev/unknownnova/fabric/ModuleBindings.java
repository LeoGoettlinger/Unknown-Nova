package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import java.util.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Default-unbound Vanilla mappings; no custom file/profile or automatic assignment.
 * In-game presses only, exact conflicts with ANY Vanilla mapping block activation.
 */
final class ModuleBindings {
    private static ModuleBindings current;
    private final Minecraft mc=Minecraft.getInstance();
    private final ModuleRegistry modules;
    private final Map<String,KeyMapping> keys=new LinkedHashMap<>();
    private final Map<String,ToggleGate> gates=new LinkedHashMap<>();
    ModuleBindings(ModuleRegistry modules){
        this.modules=modules;for(var d:modules.definitions()){keys.put(d.id(),KeyMappingHelper.registerKeyMapping(PlatformKeys.moduleToggle(d.id())));gates.put(d.id(),new ToggleGate());}current=this;
    }
    static ModuleBindings current(){return Objects.requireNonNull(current,"Bindings not initialized");}
    KeyMapping mapping(String id){return Objects.requireNonNull(keys.get(id),"Unknown binding");}
    String label(String id){return mapping(id).getTranslatedKeyMessage().getString();}
    boolean bound(String id){return KeyMappingHelper.getBoundKeyOf(mapping(id)).getValue()!=com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue();}
    boolean conflict(String id){
        var mapping=mapping(id);if(!bound(id))return false;var key=KeyMappingHelper.getBoundKeyOf(mapping);
        for(var other:mc.options.keyMappings)if(other!=mapping && key.equals(KeyMappingHelper.getBoundKeyOf(other)))return true;
        return false;
    }
    void worldChanged(){gates.values().forEach(ToggleGate::reset);drain();}
    private void drain(){for(var key:keys.values())while(key.consumeClick()){} }
    void tick(){
        boolean context=mc.player!=null && mc.level!=null && mc.player.isAlive() && !mc.player.isSpectator() && mc.gui.screen()==null && mc.isWindowActive() && !mc.isPaused();
        for(var entry:keys.entrySet()){
            String id=entry.getKey();var key=entry.getValue();boolean pressed=false;while(key.consumeClick())pressed=true;
            boolean eligible=context && bound(id) && !conflict(id);
            if(!gates.get(id).tick(KeyMappingHelper.getBoundKeyOf(key).toString(),key.isDown(),pressed,eligible))continue;
            var state=modules.state(id);
            if(state==ModuleRegistry.State.DISABLED)modules.enable(id);
            else if(state==ModuleRegistry.State.ENABLED)modules.disable(id);
            // Never reset faults, retry callbacks, start timers or apply profiles.
        }
    }
}
