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
    private final BindingCatalog catalog=new BindingCatalog();
    BindingCatalog snapshot(){
        var entries=new ArrayList<BindingCatalog.Entry>();var moduleIds=new IdentityHashMap<KeyMapping,String>();
        keys.forEach((id,key)->moduleIds.put(key,id));
        var titles=new HashMap<String,String>();for(var d:modules.definitions())titles.put(d.id(),d.title());
        for(int i=0;i<mc.options.keyMappings.length;i++){
            var mapping=mc.options.keyMappings[i];var key=KeyMappingHelper.getBoundKeyOf(mapping);String module=moduleIds.get(mapping);
            String title=module==null?net.minecraft.network.chat.Component.translatable(mapping.getName()).getString():titles.get(module);
            entries.add(new BindingCatalog.Entry(i+":"+mapping.getName(),module,title,key.toString(),mapping.getTranslatedKeyMessage().getString(),key.getValue()!=com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue()));
        }
        catalog.update(entries);return catalog;
    }
    BindingCatalog.Unbind prepareUnbind(String id){return snapshot().prepareUnbind(id);}
    boolean unbind(BindingCatalog.Unbind captured){
        snapshot();if(!catalog.consume(captured))return false;
        var selected=mapping(captured.entry().moduleId());
        selected.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);selected.setDown(false);
        KeyMapping.resetMapping();worldChanged();snapshot();mc.options.save();return true;
    }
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
        snapshot();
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
