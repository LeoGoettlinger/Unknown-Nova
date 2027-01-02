package dev.unknownnova.fabric;

import dev.unknownnova.core.*;
import dev.unknownnova.core.features.combined.ItemHudRules;
import dev.unknownnova.core.features.combined.FieldHudRules;
import dev.unknownnova.core.features.combined.HudRules;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Six separately toggled own-item/location modules. No world scans, packets, input or item writes. */
final class ItemHudModules {
    static final List<String> IDS=ItemHudRules.IDS;
    private final Minecraft mc=Minecraft.getInstance();private final ModuleRegistry registry;
    private final List<Panel> panels;
    ItemHudModules(ModuleRegistry registry){
        this.registry=registry;panels=List.of(
            new Panel("food-info","Food Info","Nahrungskomponente der eigenen Haupthand. Nominale Nahrung/Sättigung, keine Essbarkeit, Heilung oder automatische Benutzung.",0,15,"saturation","Nominale Sättigung anzeigen",true),
            new Panel("enchantment-hud","Enchantment HUD","Eigene Haupthand: empfangene Verzauberungs-IDs/Stufen oder gespeicherte Buchwerte. Max.32 Einträge plus1 Abbruchprüfung, keine Wirkungsrechnung.",100,15,null,null,false),
            new Panel("container-summary","Held Container Summary","Erste27 empfangene Komponentenslots der eigenen Haupthand. Keine Weltcontainer, verschachtelten Inhalte, Öffnung oder Kapazitätsgarantie.",0,40,"show-types","Bis zu4 Registrytypen anzeigen",false),
            new Panel("ammo-reserve","Ammo Reserve","Eigene36 Inventarslots, optional Nebenhand: normale/Spektral-/Effektpfeile nach Registrytyp. Kein Umschalten, Laden, Infinity- oder Schussversprechen.",100,40,"offhand","Nebenhand mitzählen",true),
            new Panel("item-use-hud","Item Use HUD","Aktuelle eigene manuelle Itembenutzung, beobachtete Ticks und nominaler Rest. Keine Eingabe, Freigabe oder Abschlussprognose.",50,20,"remaining","Nominale Restticks anzeigen",true),
            new Panel("chunk-position","Chunk Position","Eigener Block, Chunk-/Abschnittsgrenzen und Blockschritte zum Rand; optional nominaler Regiondateiname. Keine Chunk-/Dateiabfrage oder Terrainvisualisierung.",50,55,"region","Nominalen Regiondateinamen anzeigen",false));
        for(var panel:panels)registry.register(panel);
    }
    private static String itemId(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    private final class Panel implements ClientModule {
        final ModuleDefinition definition;final Setting<Double> x,y;final Setting<Boolean> flag;final Setting<Integer> rows;
        boolean active;List<String> lines=List.of();HudRules.Panel bounds;int frames,reads,maxReads,entries;
        Panel(String id,String title,String description,double x,double y,String option,String label,boolean initial){
            this.x=Setting.decimal("hud-x","HUD X %",x,0,100);this.y=Setting.decimal("hud-y","HUD Y %",y,0,100);
            flag=option==null?null:Setting.flag(option,label,initial);rows=option==null?Setting.integer("rows","Verzauberungszeilen (max.6)",3,1,6):null;
            definition=new ModuleDefinition(id,title,description,Category.UTILITY,flag==null?List.of(rows,this.x,this.y):List.of(flag,this.x,this.y));
        }
        public ModuleDefinition definition(){return definition;}
        private void clear(){lines=List.of();bounds=null;reads=entries=0;}
        public void onEnable(ModuleScope scope){active=true;clear();}public void onDisable(){active=false;clear();}
        public void onTick(){
            reads=entries=0;if(mc.player==null||mc.level==null){clear();return;}var p=mc.player;var result=new ArrayList<String>();result.add("NOVA / "+definition.title().toUpperCase(Locale.ROOT));
            switch(definition.id()){
                case "food-info"->{var main=p.getMainHandItem();reads=1;var food=main.get(DataComponents.FOOD);result.addAll(ItemHudRules.food(itemId(main),food==null?null:food.nutrition(),food==null?null:(double)food.saturation(),flag.value()));}
                case "enchantment-hud"->{
                    var main=p.getMainHandItem();reads=1;var enchantments=main.get(DataComponents.ENCHANTMENTS);boolean stored=false;
                    if(enchantments==null||enchantments.isEmpty()){var book=main.get(DataComponents.STORED_ENCHANTMENTS);if(book!=null&&!book.isEmpty()){enchantments=book;stored=true;}}
                    var captured=new ArrayList<ItemHudRules.Enchantment>();boolean more=false;
                    if(enchantments!=null)for(var holder:enchantments.keySet()){entries++;if(entries>32){more=true;break;}captured.add(new ItemHudRules.Enchantment(holder.unwrapKey().map(k->k.identifier().toString()).orElse("nova:unregistered"),enchantments.getLevel(holder)));}
                    result.addAll(ItemHudRules.enchantments(itemId(main),captured,more,rows.value(),stored));
                }
                case "container-summary"->{
                    var main=p.getMainHandItem();reads=1;var contents=main.get(DataComponents.CONTAINER);
                    if(contents==null)result.add("Keine empfangene Containerkomponente in Haupthand");else{
                        var copy=NonNullList.withSize(27,ItemStack.EMPTY);contents.copyInto(copy);var counts=new ArrayList<FieldHudRules.Stack>(27);
                        for(int i=0;i<27;i++){var stack=copy.get(i);reads++;counts.add(stack.isEmpty()?new FieldHudRules.Stack("",0):new FieldHudRules.Stack(itemId(stack),stack.getCount()));}
                        result.addAll(ItemHudRules.container(counts,flag.value()));
                    }
                }
                case "ammo-reserve"->{
                    long ordinary=0,spectral=0,tipped=0;int count=flag.value()?37:36;
                    for(int i=0;i<count;i++){var stack=i==36?p.getOffhandItem():p.getInventory().getItem(i);reads++;if(stack.isEmpty())continue;if(stack.is(Items.ARROW))ordinary+=stack.getCount();else if(stack.is(Items.SPECTRAL_ARROW))spectral+=stack.getCount();else if(stack.is(Items.TIPPED_ARROW))tipped+=stack.getCount();}
                    result.addAll(ItemHudRules.ammo(ordinary,spectral,tipped,flag.value()));
                }
                case "item-use-hud"->{if(!p.isUsingItem())result.add("Keine aktive eigene Itembenutzung");else{var use=p.getUseItem();reads=1;result.addAll(ItemHudRules.use(itemId(use),p.getTicksUsingItem(),use.getUseDuration(p),flag.value()));}}
                case "chunk-position"->{var pos=p.blockPosition();result.addAll(ItemHudRules.chunk(pos.getX(),pos.getY(),pos.getZ(),flag.value()));}
                default->throw new IllegalStateException("Unknown item module");
            }
            maxReads=Math.max(maxReads,reads);lines=List.copyOf(result);
        }
    }
    void installHud(){HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath("unknown-nova","item-panels"),VisualModules.novaHud((g,delta)->{
        if(mc.level==null||mc.player==null)return;
        for(var panel:panels)if(panel.active&&!panel.lines.isEmpty()){
            var bounds=HudRules.panel(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudCards.width(mc.font,panel.lines,true),HudCards.height(panel.lines),panel.x.value(),panel.y.value());
            HudCards.draw(g,mc.font,bounds,panel.lines,true);panel.bounds=bounds;panel.frames++;
        }
    }));}
    void worldChanged(){for(String id:IDS)if(registry.state(id)==ModuleRegistry.State.ENABLED)registry.disable(id);}
    private Panel find(String id){return panels.stream().filter(p->p.definition.id().equals(id)).findFirst().orElseThrow();}
    List<String> lines(String id){return find(id).lines;}int frames(String id){return find(id).frames;}HudRules.Panel bounds(String id){return find(id).bounds;}
    int reads(String id){return find(id).reads;}int maxReads(String id){return find(id).maxReads;}int enchantmentEntries(){return find("enchantment-hud").entries;}
}
