package dev.unknownnova.fabric;

import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.Setting;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Disposable integrated-singleplayer test, not a shipped mod or external-server acceptance.
 * Server-side item placement below is ONLY fixture setup. Actual actions come from normal
 * NovaClient tick callbacks, with the real ContainerInput path and separate server assertions.
 * Fabric simulates input and controls client/server ticks/focus; never physical keyboard/GPU proof.
 */
public final class WorldInventorySmoke implements FabricClientGameTest {
    private ClientGameTestContext context;
    private TestSingleplayerContext world;
    private NovaClient nova;
    private WaypointService.Observation disconnectObservation;
    private net.minecraft.client.gui.components.Button disconnectTransferConfirm;
    private String disconnectClipboard;
    private String stage="bootstrap";
    private int checks,passiveDisplayCoverage;
    private void check(boolean result,String message){checks++;if(!result)throw new AssertionError(stage+": "+message);}
    private ModuleRegistry modules(){return nova.registry();} // Client thread only.
    @SuppressWarnings("unchecked") private <T> void setting(String module,String id,T value){
        var definition=modules().definitions().stream().filter(d->d.id().equals(module)).findFirst().orElseThrow();
        ((Setting<T>)definition.settings().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow()).set(value);
    }
    private void disableInventory(){for(String id:InventoryModules.IDS)if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);}
    private int attempts(){return context.computeOnClient(client->nova.inventoryFeatures().attempts());}
    private void enable(String id){context.runOnClient(client->modules().enable(id));}
    private void set(String module,String id,Object value){context.runOnClient(client->setting(module,id,value));}
    private static ItemStack namedStone(int count){var stack=new ItemStack(Items.STONE,count);stack.set(DataComponents.CUSTOM_NAME,Component.literal("Nova Fixture"));return stack;}
    private void fixture(boolean hotbarTotem,boolean selectedTotem,boolean shield,boolean refill,boolean namedOnly){
        context.runOnClient(client->{disableInventory();client.gui.setScreen(null);});
        world.getServer().runOnServer(server->{
            var player=server.getPlayerList().getPlayers().getFirst();
            for(int slot=0;slot<36;slot++)player.getInventory().setItem(slot,ItemStack.EMPTY);
            player.getInventory().setSelectedSlot(0);
            player.setItemSlot(EquipmentSlot.OFFHAND,shield?new ItemStack(Items.SHIELD):ItemStack.EMPTY);
            if(selectedTotem)player.getInventory().setItem(0,new ItemStack(Items.TOTEM_OF_UNDYING));
            else player.getInventory().setItem(0,new ItemStack(Items.BLAZE_ROD));
            if(hotbarTotem)player.getInventory().setItem(5,new ItemStack(Items.TOTEM_OF_UNDYING));
            else if(!refill && !selectedTotem)player.getInventory().setItem(9,new ItemStack(Items.TOTEM_OF_UNDYING));
            if(refill){
                player.getInventory().setItem(1,new ItemStack(Items.STONE,4));
                player.getInventory().setItem(9,namedOnly?namedStone(64):new ItemStack(Items.STONE,64));
                player.getInventory().setItem(10,namedOnly?ItemStack.EMPTY:namedStone(64));
            }
            player.inventoryMenu.broadcastChanges();
        });
        context.waitTicks(3);
        context.runOnClient(client->{
            client.player.getInventory().setSelectedSlot(0);
            check(shield?client.player.getOffhandItem().is(Items.SHIELD):client.player.getOffhandItem().isEmpty(),"client received authoritative offhand fixture");
            check(client.player.getInventory().getItem(0).is(selectedTotem?Items.TOTEM_OF_UNDYING:Items.BLAZE_ROD),"client received authoritative selected-slot fixture");
            if(hotbarTotem)check(client.player.getInventory().getItem(5).is(Items.TOTEM_OF_UNDYING),"client received hotbar reserve");
            if(refill){
                check(client.player.getInventory().getItem(1).is(Items.STONE) && client.player.getInventory().getItem(1).getCount()==4,"client received low refill target");
                check(client.player.getInventory().getItem(9).getCount()==64,"client received reserve count");
                check((client.player.getInventory().getItem(9).get(DataComponents.CUSTOM_NAME)!=null)==namedOnly,"client received reserve components");
            }else if(!hotbarTotem && !selectedTotem)check(client.player.getInventory().getItem(9).is(Items.TOTEM_OF_UNDYING),"client received main reserve");
            check(client.player.inventoryMenu.getCarried().isEmpty(),"fixture cursor must be empty");
            check(client.player.containerMenu==client.player.inventoryMenu,"fixture must be own menu");
            check(client.isWindowActive() && !client.isPaused(),"Fabric test window must be focused/unpaused");
            setting("auto-totem","delay-ticks",4);setting("auto-totem","replace-offhand",false);setting("auto-totem","include-hotbar",true);
            setting("auto-replenish","empty-hotbar",false);setting("auto-replenish","offhand-stacks",false);
            setting("auto-replenish","delay-ticks",4);setting("auto-replenish","threshold",8);setting("auto-replenish","skip-selected",true);
        });
    }
    // Fabric 0.155.2/26.2 has no connection packet-barrier API. Advance actual
    // client/server ticks, then assert authoritative server state separately; never fake an ack.
    private void syncAction(){context.waitTicks(3);}
    private void waitTotem(){context.waitFor(client->client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING));syncAction();}
    private void assertTotemServer(int source,boolean shield){
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();
            check(p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && p.getOffhandItem().getCount()==1,"server must accept one offhand totem");
            check(shield?p.getInventory().getItem(source).is(Items.SHIELD):p.getInventory().getItem(source).isEmpty(),"server source must contain displaced shield or be empty");
            check(p.inventoryMenu.getCarried().isEmpty(),"server cursor unchanged");
        });
        context.runOnClient(client->{check(client.player.getInventory().getSelectedSlot()==0,"selected slot preserved");check(client.player.inventoryMenu.getCarried().isEmpty(),"client cursor unchanged");});
    }
    private void waypointField(String field,String value){context.runOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).filter(box->box.getMessage().getString().equals(field)).findFirst().orElseThrow().setValue(value));}
    private void testWaypoints(){
        stage="session-waypoint-mark-rename-filter-copy-confirm-and-hud";
        byte[] profileBefore=context.computeOnClient(client->nova.profileFeatures().snapshot());
        String clipboardBefore=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        try{
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()));context.clickScreenButton("Wegpunkte");context.waitForScreen(WaypointScreen.class);
            waypointField("Wegpunktname","CI Camp");context.clickScreenButton("Hier markieren");
            long first=context.computeOnClient(client->nova.waypointFeatures().book().selected().orElseThrow().id());
            context.runOnClient(client->{
                var service=nova.waypointFeatures();var point=service.book().selected().orElseThrow();var pos=client.player.blockPosition();
                check(service.ready() && service.book().points().size()==1 && point.name().equals("CI Camp"),"actual mark button creates one selected session point");
                check(point.x()==pos.getX() && point.y()==pos.getY() && point.z()==pos.getZ() && point.dimension().equals(client.level.dimension().identifier().toString()),"waypoint captures authoritative received local block and dimension");
                check(java.util.Arrays.equals(profileBefore,nova.profileFeatures().snapshot()),"waypoint coordinates and selection never enter explicit Nova profiles");
                check(modules().state("world-info")==ModuleRegistry.State.ENABLED,"mark preserves active World Info without toggling");
                for(String id:TelemetryModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED,"mark never enables telemetry "+id);
            });
            context.clickScreenButton("Ziel kopieren");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().equals(dev.unknownnova.core.features.combined.WaypointBook.clipboard(nova.waypointFeatures().book().selected().orElseThrow())),"explicit native clipboard action copies dimension/coordinates/name, not a command"));
            waypointField("Wegpunktname","CI Renamed");context.clickScreenButton("Umbenennen");
            context.runOnClient(client->check(nova.waypointFeatures().book().selected().orElseThrow().id()==first && nova.waypointFeatures().book().selected().orElseThrow().name().equals("CI Renamed"),"rename retains stable selected waypoint ID"));
            waypointField("Wegpunkte filtern","missing");
            context.runOnClient(client->check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).noneMatch(b->b.getMessage().getString().contains("CI Renamed")),"actual filter hides nonmatching point rows"));
            waypointField("Wegpunkte filtern","Renamed");
            context.runOnClient(client->check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).anyMatch(b->b.getMessage().getString().contains("CI Renamed")),"actual filter restores matching stable point row"));
            context.clickScreenButton("Ziel löschen …");waypointField("Wegpunktname","Changed pending");
            context.runOnClient(client->check(!client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Bestätigen")).findFirst().orElseThrow().active,"editing discards destructive waypoint preview"));
            context.clickScreenButton("Ziel löschen …");context.runOnClient(client->{var screen=client.gui.screen();screen.resize(screen.width,screen.height);});
            context.runOnClient(client->check(!client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Bestätigen")).findFirst().orElseThrow().active,"resize discards destructive waypoint preview"));
            context.clickScreenButton("Ziel löschen …");context.clickScreenButton("Bestätigen");
            context.runOnClient(client->check(nova.waypointFeatures().book().points().isEmpty() && nova.waypointFeatures().book().selected().isEmpty(),"confirmed deletion removes only chosen stable point and route"));
            waypointField("Wegpunktname","CI Camp");context.clickScreenButton("Hier markieren");
            context.runOnClient(client->check(nova.waypointFeatures().book().selected().orElseThrow().id()>first,"removed waypoint ID never reused by new mark"));
            context.clickScreenButton("Zurück");context.waitForScreen(NovaScreen.class);context.setScreen(()->null);
            context.waitFor(client->nova.viewFeatures().infoLines().contains("NOVA / ZIEL: CI Camp"));
            context.runOnClient(client->{
                check(nova.viewFeatures().infoLines().containsAll(nova.waypointFeatures().hud()),"actual World Info card includes selected local route summary");
                check(nova.waypointFeatures().hud().get(1).contains("ΔY"),"same-dimension navigation includes foot-level vertical delta and direct/XZ distances");
                check(java.util.Arrays.equals(profileBefore,nova.profileFeatures().snapshot()),"all waypoint UI actions leave profile schema/settings bytes unchanged");
                nova.waypointFeatures().book().unselect();
            });context.waitTicks(2);
            context.runOnClient(client->check(nova.viewFeatures().infoLines().stream().noneMatch(line->line.startsWith("NOVA / ZIEL:")),"target off clears route without removing point or stopping HUD"));
            System.out.println("UNKNOWN_NOVA_WAYPOINT_WORLD_PASS: actual mark/local block+dimension, stable rename/filter, native clipboard, destructive confirmation cancellation/delete, live World Info route and target off, unchanged profile bytes; no teleport/server probing/physical acceptance");
        }finally{context.runOnClient(client->client.keyboardHandler.setClipboard(clipboardBefore));}
    }
    private boolean waypointConfirm(){return context.computeOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Bestätigen")).findFirst().orElseThrow().active);}
    private void restockFixture(int hotbar,int offhand,boolean namedReserve){
        fixture(false,false,false,true,namedReserve);
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(1,hotbar==0?ItemStack.EMPTY:new ItemStack(Items.STONE,hotbar));p.setItemSlot(EquipmentSlot.OFFHAND,offhand==0?ItemStack.EMPTY:new ItemStack(Items.STONE,offhand));p.inventoryMenu.broadcastChanges();});
        context.waitFor(client->client.player.getInventory().getItem(1).getCount()==hotbar && client.player.getOffhandItem().getCount()==offhand);
    }
    private void emptyRestockSlot(){
        // Controlled authoritative removal is fixture setup, not a natural consumption proof.
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(1,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});
    }
    private void testReplenishModes(){
        stage="replenish-offhand-and-opt-in-observed-empty-hotbar";
        try{
            restockFixture(0,4,false);int before=attempts();enable("auto-replenish");context.waitTicks(10);
            check(attempts()==before && context.computeOnClient(client->nova.inventoryFeatures().rememberedSlots())==0,"both new modes default off: no offhand refill, empty inference or remembered templates");
            set("auto-replenish","offhand-stacks",true);context.waitFor(client->client.player.getOffhandItem().getCount()==64);syncAction();
            check(attempts()==before+1,"one actual nonempty offhand refill through existing SWAP path");
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();check(p.getOffhandItem().is(Items.STONE) && p.getOffhandItem().getCount()==64 && p.getInventory().getItem(9).getCount()==4,"server accepts offhand refill and keeps displaced low stack in reserve");check(p.getInventory().getItem(10).getCount()==64 && p.getInventory().getItem(10).get(DataComponents.CUSTOM_NAME)!=null,"offhand refill preserves named mismatch reserve and total132 items");});
            context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0 && client.player.inventoryMenu.getCarried().isEmpty(),"offhand refill never changes selected slot or cursor"));
            restockFixture(0,4,true);set("auto-replenish","offhand-stacks",true);before=attempts();enable("auto-replenish");context.waitTicks(10);check(attempts()==before,"offhand refill rejects different data components");
            restockFixture(0,0,false);set("auto-replenish","offhand-stacks",true);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(10);
            check(attempts()==before,"unobserved empty hotbar and empty offhand never infer a type from reserves");
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);
            context.runOnClient(client->check(nova.inventoryFeatures().rememberedSlots()>0 && nova.inventoryFeatures().rememberedSlots()<=9,"enabled empty mode keeps at most nine copied nonempty hotbar templates"));
            byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
            emptyRestockSlot();context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);syncAction();
            check(attempts()==before+1,"observed empty slot refilled exactly once after normal warmup");
            world.getServer().runOnServer(server->{var inv=server.getPlayerList().getPlayers().getFirst().getInventory();check(inv.getItem(1).getCount()==64 && inv.getItem(9).isEmpty() && inv.getItem(10).getCount()==64,"server accepts exact empty-slot swap; all128 post-fixture items conserved, mismatched named reserve untouched");});
            context.runOnClient(client->check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"remembering and using exact stack templates never serializes item data into profiles"));
            restockFixture(16,0,true);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);emptyRestockSlot();context.waitTicks(10);check(attempts()==before,"remembered plain template cannot be replaced by named reserve");
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();
            context.runOnClient(client->client.player.getInventory().setSelectedSlot(1));enable("auto-replenish");context.waitTicks(2);emptyRestockSlot();context.waitTicks(10);
            check(attempts()==before,"selected empty hotbar remains protected even with a known template");
            context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);syncAction();check(attempts()==before+1,"explicit manual selection away permits remembered refill without automatic slot selection");
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));context.waitTicks(2);check(context.computeOnClient(client->nova.inventoryFeatures().rememberedSlots())==0,"opening nonpausing GUI discards templates rather than restoring a manual inventory edit");
            emptyRestockSlot();
            // The server callback/broadcast is not a client packet barrier. Keep the
            // GUI open until the authoritative removal is actually observed there;
            // closing earlier would correctly relearn the still-visible old stack.
            context.waitFor(client->client.gui.screen() instanceof NovaScreen && client.player.getInventory().getItem(1).isEmpty());
            context.runOnClient(client->check(nova.inventoryFeatures().rememberedSlots()==0,"GUI fixture observes authoritative empty slot before close, with zero retained templates"));
            context.setScreen(()->null);context.waitTicks(10);check(attempts()==before,"GUI-cleared slot cannot resurrect a pre-GUI template after close");
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);
            context.getInput().holdKey(options->options.keyUse);emptyRestockSlot();context.waitTicks(10);check(attempts()==before,"held use suppresses refill while preserving the previous exact template");
            context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);syncAction();check(attempts()==before+1,"release of held use allows retained-template refill after fresh consecutive delay");
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);
            context.getInput().holdKey(options->options.keyDrop);context.waitTicks(2);check(context.computeOnClient(client->nova.inventoryFeatures().rememberedSlots())==0 && attempts()==before,"actual held drop input clears all templates and blocks automatic clicks");context.getInput().releaseKey(options->options.keyDrop);
            restockFixture(16,0,false);set("auto-replenish","empty-hotbar",true);before=attempts();enable("auto-replenish");context.waitTicks(2);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(1,new ItemStack(Items.DIAMOND_PICKAXE));p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getInventory().getItem(1).is(Items.DIAMOND_PICKAXE));context.waitTicks(2);emptyRestockSlot();context.waitTicks(10);check(attempts()==before,"observed nonstackable replacement cancels the old slot template");
            // A ready Totem change invalidates the competing low-offhand candidate.
            restockFixture(0,4,false);set("auto-replenish","offhand-stacks",true);set("auto-totem","replace-offhand",true);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(11,new ItemStack(Items.TOTEM_OF_UNDYING));p.inventoryMenu.broadcastChanges();});context.waitTicks(3);
            before=attempts();context.runOnClient(client->{modules().enable("auto-totem");modules().enable("auto-replenish");});waitTotem();context.waitTicks(5);
            check(attempts()==before+1,"Auto Totem priority prevents any stale competing offhand refill click");
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();check(p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && p.getInventory().getItem(9).getCount()==64 && p.getInventory().getItem(11).getCount()==4,"authoritative Totem replaces offhand once; stack reserve remains untouched");});
            System.out.println("UNKNOWN_NOVA_REPLENISH_MODES_WORLD_PASS: default-off offhand/empty modes, actual accepted nonempty offhand and observed-empty hotbar SWAP, exact component/count/conservation checks, no unknown-slot inference, selected protection/manual release, GUI discard, held-use retain/no action then refill, actual drop-key clear, nonstackable replacement, no profile item data and Totem priority; controlled server emptying is fixture setup, NOT natural consumption/pop/external-server/physical-input acceptance");
        }finally{
            context.getInput().releaseKey(options->options.keyUse);context.getInput().releaseKey(options->options.keyDrop);context.setScreen(()->null);
            context.runOnClient(client->{disableInventory();setting("auto-replenish","empty-hotbar",false);setting("auto-replenish","offhand-stacks",false);client.player.getInventory().setSelectedSlot(0);check(nova.inventoryFeatures().rememberedSlots()==0,"module disable clears all copied templates");});
        }
    }
    private void testWaypointExchange(){
        stage="waypoint-manual-coordinates-and-captured-session-exchange";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        var existing=context.computeOnClient(client->nova.waypointFeatures().book().points());
        long original=existing.getFirst().id();
        context.runOnClient(client->nova.waypointFeatures().book().select(original));
        var position=context.computeOnClient(client->client.player.blockPosition());
        try{
            context.setScreen(()->new WaypointScreen(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.waypointFeatures()));
            context.clickScreenButton("Koordinaten");context.waitForScreen(WaypointEntryScreen.class);
            waypointField("Neuer Wegpunktname","Manual Camp");waypointField("Dimension-ID","minecraft:the_end");waypointField("Block X","-120");waypointField("Block Y","80");waypointField("Block Z","300");
            context.clickScreenButton("Prüfen");
            context.runOnClient(client->check(nova.waypointFeatures().book().points().size()==existing.size() && waypointConfirmUnsafe(client),"manual coordinate preview requires separate confirmation without adding point"));
            waypointField("Block X","-121");check(!waypointConfirm(),"coordinate edit cancels pending manual append");context.clickScreenButton("Prüfen");context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{var book=nova.waypointFeatures().book();var p=book.points().getLast();check(p.name().equals("Manual Camp") && p.dimension().equals("minecraft:the_end") && p.x()==-121 && p.y()==80 && p.z()==300,"manual absolute coordinates/dimension used without world lookup or Nether scaling");check(book.selected().orElseThrow().id()==original && client.player.blockPosition().equals(position),"manual append preserves original route and actual player position");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Transfer");context.waitForScreen(WaypointTransferScreen.class);
            context.runOnClient(client->client.keyboardHandler.setClipboard("keep before explicit export"));context.clickScreenButton("Export prüfen");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().equals("keep before explicit export"),"export preview never overwrites clipboard before confirmation"));
            context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{var drafts=dev.unknownnova.core.features.combined.WaypointExchange.decode(client.keyboardHandler.getClipboard());check(drafts.size()==existing.size()+1 && drafts.getLast().name().equals("Manual Camp"),"confirmed export includes original and cross-dimension manually added points only");});
            var incoming=new dev.unknownnova.core.features.combined.WaypointBook();incoming.add("Imported Höhle","minecraft:overworld",12,65,-31);incoming.add("Imported Portal","minecraft:the_nether",2,70,3);
            String text=dev.unknownnova.core.features.combined.WaypointExchange.encode(incoming.points());
            context.runOnClient(client->client.keyboardHandler.setClipboard(text));context.clickScreenButton("Import prüfen");
            context.runOnClient(client->client.keyboardHandler.setClipboard("changed after preview"));context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{var book=nova.waypointFeatures().book();check(book.points().size()==existing.size()+3 && book.filter("Imported",null).size()==2,"confirmed import uses captured valid Unicode points, not later clipboard text");check(book.selected().orElseThrow().id()==original && !waypointConfirmUnsafe(client),"import appends once with fresh IDs, keeps selected route and consumes confirmation");});
            context.runOnClient(client->client.keyboardHandler.setClipboard(text));context.clickScreenButton("Import prüfen");check(!waypointConfirm(),"duplicate import batch rejected without overwriting existing points");
            context.runOnClient(client->client.keyboardHandler.setClipboard("{}"));context.clickScreenButton("Import prüfen");check(!waypointConfirm(),"non-Nova clipboard rejected without partial application");
            context.clickScreenButton("Export prüfen");context.runOnClient(client->{var view=client.gui.screen();view.resize(view.width,view.height);});check(!waypointConfirm(),"waypoint transfer resize invalidates captured approval");
            context.clickScreenButton("Export prüfen");context.runOnClient(client->nova.waypointFeatures().book().rename(original,"Temporary changed route"));context.waitTicks(2);check(!waypointConfirm(),"waypoint book revision change invalidates transfer approval");
            context.runOnClient(client->{var book=nova.waypointFeatures().book();book.rename(original,existing.getFirst().name());check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"manual/transfer coordinates never enter explicit settings profiles");check(modules().state("world-info")==ModuleRegistry.State.ENABLED && book.selected().orElseThrow().id()==original,"waypoint exchange never toggles existing HUD or selects imported target");});
            context.takeScreenshot("nova-waypoint-transfer-review");
            System.out.println("UNKNOWN_NOVA_WAYPOINT_EXCHANGE_WORLD_PASS: actual five-field manual/cross-dimension coordinate append, edit confirmation invalidation, explicit captured export/import with Unicode and no clipboard write before confirmation, duplicate/foreign format rejection, resize/revision cancellation, unchanged route/player/profile/HUD; no teleport/file/server/physical clipboard acceptance");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{
                var book=nova.waypointFeatures().book();for(var point:book.points())if(existing.stream().noneMatch(old->old.id()==point.id()))book.remove(point.id(),book.revision());
                book.rename(original,existing.getFirst().name());book.unselect();client.keyboardHandler.setClipboard(clipboard);
            });
        }
    }
    private void geometryReference(long id){
        context.clickScreenButton("Referenz wählen");context.waitForScreen(WaypointReferenceScreen.class);
        for(int page=0;page<16;page++){
            String label=context.computeOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).map(button->button.getMessage().getString()).filter(text->text.startsWith("#"+id+" ")).findFirst().orElse(null));
            if(label!=null){context.clickScreenButton(label);context.waitForScreen(WaypointGeometryScreen.class);return;}
            if(!context.computeOnClient(client->valueButton(client.gui.screen(),">").active))throw new AssertionError("Missing geometry reference");context.clickScreenButton(">");
        }
        throw new AssertionError("Unbounded geometry reference pages");
    }
    private void geometryForm(long source,dev.unknownnova.core.features.combined.WaypointGeometry.Kind kind){context.setScreen(()->new WaypointGeometryScreen(null,nova.waypointFeatures(),nova.waypointFeatures().book().point(source),kind));}
    private void testWaypointSets(){
        stage="six-frozen-waypoint-set-analyses";var service=nova.waypointFeatures();var book=service.book();
        var original=context.computeOnClient(client->book.points());var selected=context.computeOnClient(client->book.selected());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());var position=context.computeOnClient(client->client.player.blockPosition());
        var states=context.computeOnClient(client->{var result=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules().definitions())result.put(d.id(),modules().state(d.id()));return result;});
        long source=context.computeOnClient(client->{var a=book.add("CI Set A","nova:set_analysis",0,0,0);book.add("CI Set B","nova:set_analysis",3,4,0);book.add("CI Set C","nova:set_analysis",3,4,0);book.add("CI Set Foreign","nova:set_other",30000000,30000000,30000000);book.select(a.id());return a.id();});
        long revision=context.computeOnClient(client->book.revision());
        try{
            for(var kind:dev.unknownnova.core.features.combined.WaypointSetAnalysis.Kind.values()){
                stage="waypoint-set-"+kind.name();
                context.setScreen(()->new WaypointScreen(new NovaScreen(modules(),nova.timerFeature()),service));context.clickScreenButton("Werkzeuge");context.clickScreenButton("Mengen …");context.waitForScreen(WaypointSetScreen.class);context.clickScreenButton(kind.title());context.waitForScreen(ValueReviewScreen.class);
                context.runOnClient(client->{
                    var review=(ValueReviewScreen)client.gui.screen();var rows=review.capturedLines();String expected=switch(kind){
                        case CENSUS->"nova:set_analysis: 3";case BOUNDS->"Exaktes Hüllvolumen: 20 Blockpositionen";case CENTROID->"2.000000 / 2.666667 / 0.000000";case CLOSEST->"Exakter quadratischer XYZ-Abstand: 0";case FARTHEST->"Exakter quadratischer XYZ-Abstand: 25";case POLYLINE->"Offene Folge: 2 Abschnitte · 1 Nullabschnitte";
                    };
                    check(rows.stream().anyMatch(line->line.contains(expected)),"set tool computes expected result via actual entry: "+kind);
                    check(review.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"set results expose only three navigation controls: "+kind);
                    check(rows.stream().anyMatch(line->line.contains("andere ausgelassen: "+(original.size()+1))),"set geometry excludes foreign dimensions without scaling: "+kind);
                    review.resize(320,240);check(rows.equals(review.capturedLines()),"set review retains frozen full lines after resize: "+kind);
                    check(book.revision()==revision && book.points().size()==original.size()+4 && book.selected().orElseThrow().id()==source,"set analysis never changes source/order/target: "+kind);
                });
            }
            context.takeScreenshot("nova-waypoint-set-polyline");
            context.runOnClient(client->{var review=(ValueReviewScreen)client.gui.screen();var frozen=review.capturedLines();book.rename(source,"CI Set Changed");book.rename(source,"CI Set A");check(frozen.equals(review.capturedLines()),"set result remains frozen after book ABA");});
            context.clickScreenButton("Zurück");context.runOnClient(client->{var hub=client.gui.screen();var stale=valueButton(hub,"Hüllquader");clickSessionButton(stale);check(client.gui.screen()==hub && !stale.active,"set hub rejects old snapshot after book ABA before tick");});
            context.setScreen(()->new WaypointSetScreen(null,service,book.point(source)));context.runOnClient(client->{var hub=client.gui.screen();var stale=valueButton(hub,"Schwerpunkt");hub.resize(320,240);clickSessionButton(stale);check(client.gui.screen()==hub,"resized set analysis callback cannot open result");});
            context.clickScreenButton("Schwerpunkt");context.runOnClient(client->{check(client.gui.screen() instanceof ValueReviewScreen,"fresh set callback works after resize");check(client.player.blockPosition().equals(position) && client.keyboardHandler.getClipboard().equals(clipboard) && java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"six set tools preserve player/clipboard/profile");for(var state:states.entrySet())check(modules().state(state.getKey())==state.getValue(),"set tools preserve module: "+state.getKey());});
            System.out.println("UNKNOWN_NOVA_WAYPOINT_SET_WORLD_PASS: all six actual entry/hub/review tools; dimension census, enclosing volume, centroid/RMS, exact closest/farthest tie-safe pairs and open stored-order polyline; dimension exclusion, frozen resize/ABA reviews, stale hub callbacks and source/order/target/profile/player/clipboard isolation; no route/scans/physical-input/release proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(var point:book.points())if(original.stream().noneMatch(old->old.id()==point.id()))book.remove(point.id(),book.revision());if(selected.isPresent())book.select(selected.get().id());else book.unselect();check(book.points().equals(original),"set fixture restores preexisting book and target");});
        }
    }
    private void testWaypointGeometry(){
        stage="six-manual-waypoint-geometry-tools";var service=nova.waypointFeatures();var book=service.book();
        var original=context.computeOnClient(client->book.points());var selected=context.computeOnClient(client->book.selected());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());var position=context.computeOnClient(client->client.player.blockPosition());
        var states=context.computeOnClient(client->{var result=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules().definitions())result.put(d.id(),modules().state(d.id()));return result;});
        long[] ids=context.computeOnClient(client->{
            var source=book.add("CI Geometry Source",service.dimension(),-17,70,25);for(int i=0;i<15;i++)book.add("CI Geometry Page "+i,service.dimension(),i,64,i);
            var reference=book.add("CI Geometry Reference",service.dimension(),18,75,-26);var foreign=book.add("CI Geometry Foreign","nova:other",0,64,0);book.select(source.id());return new long[]{source.id(),reference.id(),foreign.id()};
        });
        int baseline=original.size()+18;
        try{
            stage="geometry-read-only-measurement-and-paged-reference";
            context.setScreen(()->new WaypointScreen(new NovaScreen(modules(),nova.timerFeature()),service));context.clickScreenButton("Werkzeuge");context.clickScreenButton("Geometrie …");context.waitForScreen(WaypointGeometryScreen.class);
            long revision=context.computeOnClient(client->book.revision());geometryReference(ids[1]);context.runOnClient(client->check(book.revision()==revision && book.selected().orElseThrow().id()==ids[0],"paged geometry reference selection never changes book revision or active target"));
            context.clickScreenButton("Geometrie prüfen");var measured=context.computeOnClient(client->((ValueReviewScreen)client.gui.screen()).capturedLines());
            context.runOnClient(client->{check(measured.stream().anyMatch(line->line.contains("ΔY +5 B")) && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3 && book.points().size()==baseline,"two-point measurement is frozen/read-only and preserves book");book.rename(ids[1],"CI Geometry Ref Changed");book.rename(ids[1],"CI Geometry Reference");check(measured.equals(((ValueReviewScreen)client.gui.screen()).capturedLines()),"read-only geometry snapshot does not refresh underneath user");});
            stage="geometry-reviewed-negative-midpoint";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.MIDPOINT);waypointField("Neuer Name","CI Geometry Middle");geometryReference(ids[1]);context.clickScreenButton("Geometrie prüfen");
            context.runOnClient(client->check(book.points().size()==baseline,"midpoint review does not append before confirmation"));context.clickScreenButton("Geometriepunkt anhängen");
            context.runOnClient(client->{var point=book.points().getLast();check(point.x()==0 && point.y()==72 && point.z()==-1 && point.name().equals("CI Geometry Middle") && book.selected().orElseThrow().id()==ids[0],"midpoint floors negative half coordinates and preserves active target");clickSessionButton(valueButton(client.gui.screen(),"Geometriepunkt anhängen"));check(book.points().size()==baseline+1,"geometry append review is one-shot");});
            context.clickScreenButton("Zurück");context.runOnClient(client->check(!valueButton(client.gui.screen(),"Geometrie prüfen").active,"successful append invalidates captured source form until reopened"));
            stage="geometry-reviewed-bearing-offset";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.RADIAL);waypointField("Neuer Name","CI Geometry Radial");waypointField("Gier0..359","270");waypointField("Distanz0..4096","16");context.clickScreenButton("Geometrie prüfen");context.clickScreenButton("Geometriepunkt anhängen");
            context.runOnClient(client->{var point=book.points().getLast();check(point.x()==-1 && point.y()==70 && point.z()==25,"bearing offset applies Vanilla east heading with unchanged Y");});
            stage="geometry-reviewed-grid-copy";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID);waypointField("Neuer Name","CI Geometry Grid");waypointField("Raster1..512","16");context.clickScreenButton("Geometrie prüfen");context.clickScreenButton("Geometriepunkt anhängen");
            context.runOnClient(client->{var point=book.points().getLast();check(point.x()==-16 && point.y()==70 && point.z()==32,"grid copy rounds negative/positive XZ to nearest multiple, not terrain");});
            stage="geometry-read-only-box-volume";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.BOX);geometryReference(ids[1]);context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->{var rows=((ValueReviewScreen)client.gui.screen()).capturedLines();check(rows.stream().anyMatch(line->line.contains("36 / 6 / 52")) && rows.stream().anyMatch(line->line.contains("11232 Blockpositionen")) && book.points().size()==baseline+3,"box measures inclusive coordinates without scanning or appending");});
            stage="geometry-captured-own-position-projection";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.PROJECTION);geometryReference(ids[1]);context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->{var rows=((ValueReviewScreen)client.gui.screen()).capturedLines();check(rows.stream().anyMatch(line->line.startsWith("Eigene erfasste Position:")) && rows.stream().anyMatch(line->line.contains("XZ-Abstand")) && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"line projection freezes own position and exposes no action/export");});context.takeScreenshot("nova-waypoint-geometry-projection");
            stage="geometry-input-context-and-stale-widget-rejection";
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.MEASURE);geometryReference(ids[2]);context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->check(client.gui.screen() instanceof WaypointGeometryScreen && book.points().size()==baseline+3,"cross-dimension geometry refuses implicit scaling"));
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID);waypointField("Neuer Name","CI Geometry Invalid");waypointField("Raster1..512","0");context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->check(client.gui.screen() instanceof WaypointGeometryScreen && book.points().size()==baseline+3,"invalid grid rejects without partial append"));
            waypointField("Raster1..512","16");context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->{var review=client.gui.screen();var old=valueButton(review,"Geometriepunkt anhängen");review.resize(320,240);clickSessionButton(old);check(!valueButton(review,"Geometriepunkt anhängen").active && book.points().size()==baseline+3,"geometry resize rejects obsolete confirmation callback");});
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID);waypointField("Neuer Name","CI Geometry ABA");context.clickScreenButton("Geometrie prüfen");context.runOnClient(client->{var old=valueButton(client.gui.screen(),"Geometriepunkt anhängen");book.rename(ids[0],"CI Geometry Source Changed");book.rename(ids[0],"CI Geometry Source");clickSessionButton(old);check(!old.active && book.points().size()==baseline+3,"geometry append rejects source ABA before tick");});
            geometryForm(ids[0],dev.unknownnova.core.features.combined.WaypointGeometry.Kind.MEASURE);context.clickScreenButton("Referenz wählen");context.runOnClient(client->{var picker=client.gui.screen();var old=picker.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(button->button.getMessage().getString().startsWith("#")).findFirst().orElseThrow();picker.resize(320,240);clickSessionButton(old);check(client.gui.screen()==picker,"resized reference picker rejects stale row callback");});
            context.runOnClient(client->{var old=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(button->button.getMessage().getString().startsWith("#")).findFirst().orElseThrow();book.rename(ids[0],"CI Geometry Source Changed");book.rename(ids[0],"CI Geometry Source");clickSessionButton(old);check(client.gui.screen() instanceof WaypointReferenceScreen && book.selected().orElseThrow().id()==ids[0],"reference picker rejects list/source ABA without changing active target");});
            context.runOnClient(client->{check(client.player.blockPosition().equals(position) && client.keyboardHandler.getClipboard().equals(clipboard) && java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"six geometry tools never teleport, export or change profiles");for(var state:states.entrySet())check(modules().state(state.getKey())==state.getValue(),"geometry tools never activate module: "+state.getKey());check(book.point(ids[0]).x()==-17 && book.point(ids[0]).y()==70 && book.point(ids[0]).z()==25,"geometry originals remain unchanged");});
            System.out.println("UNKNOWN_NOVA_WAYPOINT_GEOMETRY_WORLD_PASS: all six manual tools via actual native entry/forms/reference pagination/reviews: read-only distance, negative midpoint, Vanilla bearing offset, nearest XZ grid, inclusive cuboid volume and captured own-position line projection; explicit one-shot append only, target/profile/module/player/clipboard isolation, invalid dimension/grid and resize/source-ABA/stale-picker rejection; no terrain/path/arrival/safety/physical-input proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(var point:book.points())if(original.stream().noneMatch(old->old.id()==point.id()))book.remove(point.id(),book.revision());if(selected.isPresent())book.select(selected.get().id());else book.unselect();check(book.points().equals(original),"geometry fixture restores exact preexisting points and target");});
        }
    }
    private void testWaypointTools(){
        stage="waypoint-copy-offset-and-nominal-dimension-review";var service=nova.waypointFeatures();var book=service.book();
        var original=context.computeOnClient(client->book.points());var selected=context.computeOnClient(client->book.selected());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var position=context.computeOnClient(client->client.player.blockPosition());
        var states=context.computeOnClient(client->{var map=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var def:modules().definitions())map.put(def.id(),modules().state(def.id()));return map;});
        long source=context.computeOnClient(client->{var p=book.add("CI Tools Source","minecraft:overworld",-17,70,25);book.select(p.id());return p.id();});
        try{
            context.setScreen(()->new WaypointScreen(new NovaScreen(modules(),nova.timerFeature()),service));context.clickScreenButton("Werkzeuge");context.waitForScreen(WaypointToolsScreen.class);
            waypointField("Name der neuen Kopie","CI Tools Copy");context.clickScreenButton("Ergebnis prüfen");context.waitForScreen(ValueReviewScreen.class);
            context.runOnClient(client->check(book.points().size()==original.size()+1 && valueButton(client.gui.screen(),"Punkt anhängen").active,"copy preview shows captured source/result without append"));
            context.takeScreenshot("nova-waypoint-copy-review");context.clickScreenButton("Punkt anhängen");
            context.runOnClient(client->{var p=book.points().getLast();check(p.name().equals("CI Tools Copy") && p.x()==-17 && p.y()==70 && p.z()==25 && p.dimension().equals("minecraft:overworld"),"confirmed duplicate copies all coordinates and dimension with fresh name/ID");check(p.id()!=source && book.selected().orElseThrow().id()==source,"duplicate allocates new ID without selected route change");clickSessionButton(valueButton(client.gui.screen(),"Punkt anhängen"));check(book.points().size()==original.size()+2,"duplicate review is one-shot even direct callback");});
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(source)));context.clickScreenButton("Aktion: Kopieren");
            waypointField("Name der neuen Kopie","CI Tools Offset");waypointField("Versatz X","-8");waypointField("Versatz Y","2");waypointField("Versatz Z","7");context.clickScreenButton("Ergebnis prüfen");context.waitForScreen(ValueReviewScreen.class);
            context.runOnClient(client->check(book.points().size()==original.size()+2,"offset preview never changes original or appends"));context.takeScreenshot("nova-waypoint-offset-review");context.clickScreenButton("Punkt anhängen");
            context.runOnClient(client->{var p=book.points().getLast();check(p.name().equals("CI Tools Offset") && p.x()==-25 && p.y()==72 && p.z()==32 && p.dimension().equals("minecraft:overworld"),"offset adds signed bounded block deltas and copies dimension");});
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(source)));context.clickScreenButton("Aktion: Kopieren");context.clickScreenButton("Aktion: Versetzen");
            waypointField("Name der neuen Kopie","CI Tools Nether");context.clickScreenButton("Ergebnis prüfen");context.waitForScreen(ValueReviewScreen.class);context.takeScreenshot("nova-waypoint-dimension-review");context.clickScreenButton("Punkt anhängen");
            long nether=context.computeOnClient(client->{var p=book.points().getLast();check(p.name().equals("CI Tools Nether") && p.dimension().equals("minecraft:the_nether") && p.x()==-3 && p.y()==70 && p.z()==3,"nominal Overworld-to-Nether floors negative XZ and keeps Y, no portal lookup");check(book.selected().orElseThrow().id()==source,"dimension derivation preserves selected source target");return p.id();});
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(nether)));context.clickScreenButton("Aktion: Kopieren");context.clickScreenButton("Aktion: Versetzen");waypointField("Name der neuen Kopie","CI Tools Return");context.clickScreenButton("Ergebnis prüfen");context.clickScreenButton("Punkt anhängen");
            context.runOnClient(client->{var p=book.points().getLast();check(p.dimension().equals("minecraft:overworld") && p.x()==-24 && p.y()==70 && p.z()==24,"Nether-to-Overworld multiplies by8 without claiming invertible rounded coordinates");});
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(source)));context.clickScreenButton("Aktion: Kopieren");waypointField("Name der neuen Kopie","CI Tools Invalid");waypointField("Versatz Y","30000000");context.clickScreenButton("Ergebnis prüfen");
            context.runOnClient(client->check(client.gui.screen() instanceof WaypointToolsScreen && book.points().size()==original.size()+5,"overflowing offset rejects without partial append or source change"));
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(source)));waypointField("Name der neuen Kopie","CI Tools Cancel");context.clickScreenButton("Ergebnis prüfen");
            context.runOnClient(client->{var review=client.gui.screen();var stale=valueButton(review,"Punkt anhängen");review.resize(review.width,review.height);clickSessionButton(stale);check(!valueButton(review,"Punkt anhängen").active && book.points().size()==original.size()+5,"derivation review resize cancels captured append and stale confirm widget");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Ergebnis prüfen");
            context.runOnClient(client->{var review=client.gui.screen();var stale=valueButton(review,"Punkt anhängen");book.rename(source,"CI Tools Changed");book.rename(source,"CI Tools Source");clickSessionButton(stale);check(!stale.active && book.points().size()==original.size()+5,"derivation review rejects source revision ABA before tick");});
            context.setScreen(()->new WaypointToolsScreen(null,service,book.point(source)));waypointField("Name der neuen Kopie","CI Tools Reopen");context.clickScreenButton("Ergebnis prüfen");
            context.runOnClient(client->{var review=client.gui.screen();client.gui.setScreen(null);client.gui.setScreen(review);check(!valueButton(review,"Punkt anhängen").active,"removed derivation review cannot revive captured append on reopen");
                check(book.point(source).x()==-17 && book.point(source).y()==70 && book.point(source).z()==25 && book.selected().orElseThrow().id()==source,"all tools preserve source coordinates and selected target");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard),"waypoint coordinate tools preserve all profile bytes and clipboard");
                check(client.player.blockPosition().equals(position),"coordinate derivations never teleport actual player");for(var entry:states.entrySet())check(modules().state(entry.getKey())==entry.getValue(),"coordinate tools preserve module activation: "+entry.getKey());
            });
            System.out.println("UNKNOWN_NOVA_WAYPOINT_TOOLS_WORLD_PASS: actual native duplicate/offset/Overworld-Nether-inverse full reviews and one-shot new-point confirmation, signed floor/range validation, source/route/player/profiles/clipboard/module isolation, resize/source-ABA/removed guards; arithmetic only, no portal terrain or safe-arrival/physical-input proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(var p:book.points())if(original.stream().noneMatch(old->old.id()==p.id()))book.remove(p.id(),book.revision());if(selected.isPresent())book.select(selected.get().id());else book.unselect();});
        }
    }
    private List<String> managementRows(net.minecraft.client.Minecraft client){return client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).map(b->b.getMessage().getString()).filter(t->t.contains("CI Manage")).toList();}
    private List<String> managementOrder(){
        var rows=new ArrayList<String>();
        for(int page=0;page<64;page++){
            rows.addAll(context.computeOnClient(this::managementRows));
            if(!context.computeOnClient(client->valueButton(client.gui.screen(),">").active))return List.copyOf(rows);
            context.clickScreenButton(">");
        }
        throw new AssertionError("Unbounded waypoint pages");
    }
    private void testWaypointManagement(){
        stage="waypoint-sort-stable-edit-and-dimension-cleanup";
        var service=nova.waypointFeatures();var book=service.book();
        var original=context.computeOnClient(client->book.points());var selected=context.computeOnClient(client->book.selected());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var position=context.computeOnClient(client->client.player.blockPosition());var ids=new long[3];
        try{
            context.runOnClient(client->{
                // Keep preexisting stable IDs outside this disposable dimension-scoped deletion.
                for(var p:original)book.apply(book.prepareEdit(p.id(),new dev.unknownnova.core.features.combined.WaypointBook.Draft(p.name(),"nova:retained_"+p.id(),p.x(),p.y(),p.z())));
                var pos=client.player.blockPosition();String dimension=service.dimension();
                ids[0]=book.add("CI Manage Z Far",dimension,pos.getX()+10,pos.getY(),pos.getZ()).id();
                ids[1]=book.add("CI Manage A Near",dimension,pos.getX()+1,pos.getY(),pos.getZ()).id();
                ids[2]=book.add("CI Manage 0 Foreign","nova:foreign",0,0,0).id();book.unselect();
            });
            long revision=context.computeOnClient(client->book.revision());
            context.setScreen(()->new WaypointScreen(new NovaScreen(modules(),nova.timerFeature()),service));waypointField("Wegpunkte filtern","CI Manage");
            check(managementOrder().getFirst().contains("Z Far"),"default waypoint view keeps insertion order");
            context.clickScreenButton("Sort: Erstellung");check(managementOrder().getFirst().contains("0 Foreign"),"name sort uses same filtered rows without spatial comparison");
            context.clickScreenButton("Sort: Name");var nearest=managementOrder();check(nearest.size()==3 && nearest.getFirst().contains("A Near") && nearest.getLast().contains("0 Foreign"),"nearest sort orders direct same-dimension positions before foreign dimensions");
            context.runOnClient(client->{check(book.revision()==revision && book.selected().isEmpty(),"sorting never changes book revision or selected route");book.select(ids[1]);});
            context.waitTicks(2);context.clickScreenButton("Ziel bearbeiten");context.waitForScreen(WaypointEntryScreen.class);
            waypointField("Neuer Wegpunktname","CI Manage Edited");waypointField("Block X","24");context.clickScreenButton("Prüfen");
            context.runOnClient(client->check(book.point(ids[1]).name().equals("CI Manage A Near") && waypointConfirmUnsafe(client),"editing preview leaves original stable point unchanged"));
            waypointField("Block X","25");check(!waypointConfirm(),"changing edit fields cancels replacement confirmation");context.clickScreenButton("Prüfen");context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{check(book.point(ids[1]).name().equals("CI Manage Edited") && book.point(ids[1]).x()==25 && book.points().get(original.size()+1).id()==ids[1],"confirmed edit replaces coordinates/name in original slot with stable ID");check(book.selected().orElseThrow().id()==ids[1] && book.points().size()==original.size()+3 && client.player.blockPosition().equals(position),"editing preserves selected ID/count and never teleports own player");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Ziel bearbeiten");waypointField("Block X","26");context.clickScreenButton("Prüfen");
            context.runOnClient(client->{var confirm=valueButton(client.gui.screen(),"Bestätigen");book.rename(ids[2],"Changed");book.rename(ids[2],"CI Manage 0 Foreign");confirm.onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));check(book.point(ids[1]).x()==25 && !confirm.active,"changed-and-restored book invalidates captured editor callback");});
            context.clickScreenButton("Zurück");waypointField("Wegpunkte filtern","missing all rows");context.clickScreenButton("Transfer");context.clickScreenButton("Dimension leeren");
            context.runOnClient(client->{check(book.points().size()==original.size()+3,"dimension cleanup preview never deletes before confirmation");var confirm=valueButton(client.gui.screen(),"Löschen bestätigen");book.rename(ids[2],"Changed again");book.rename(ids[2],"CI Manage 0 Foreign");confirm.onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));check(book.points().size()==original.size()+3 && !confirm.active,"stale cleanup callback rejects revision ABA before deleting any point");});
            context.clickScreenButton("Dimension leeren");context.runOnClient(client->{var screen=client.gui.screen();var confirm=valueButton(screen,"Löschen bestätigen");screen.resize(screen.width,screen.height);confirm.onPress(new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0)));check(book.points().size()==original.size()+3 && !valueButton(screen,"Bestätigen").active,"cleanup resize discards pending deletion even through obsolete widget");book.select(ids[2]);});
            context.clickScreenButton("Dimension leeren");context.clickScreenButton("Löschen bestätigen");
            context.runOnClient(client->{check(book.points().size()==original.size()+1 && book.filter("",service.dimension()).isEmpty(),"confirmed dimension cleanup deletes all scoped points despite parent search hiding rows");check(book.selected().orElseThrow().id()==ids[2] && original.stream().allMatch(p->book.point(p.id()).dimension().startsWith("nova:retained_")),"cleanup retains foreign selection and all foreign stable IDs");
                var pos=client.player.blockPosition();var point=book.add("CI Manage Selected",service.dimension(),pos.getX(),pos.getY(),pos.getZ());book.select(point.id());});
            context.clickScreenButton("Dimension leeren");context.clickScreenButton("Löschen bestätigen");
            context.runOnClient(client->{check(book.selected().isEmpty() && book.points().size()==original.size()+1,"cleanup clears selection only when its captured point was removed");check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard),"management never changes profile bytes or clipboard");});
            context.takeScreenshot("nova-waypoint-management");
            System.out.println("UNKNOWN_NOVA_WAYPOINT_MANAGEMENT_WORLD_PASS: actual existing sort/filter controls, captured stable-ID edit with field/revision ABA cancellation, scoped dimension cleanup review/resize/ABA/confirm including hidden rows, foreign retention and selected-point clearing; unchanged profile/clipboard/player, no teleport/files or physical input acceptance");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{
                for(var p:book.points())if(original.stream().noneMatch(old->old.id()==p.id()))book.remove(p.id(),book.revision());
                for(var p:original)book.apply(book.prepareEdit(p.id(),new dev.unknownnova.core.features.combined.WaypointBook.Draft(p.name(),p.dimension(),p.x(),p.y(),p.z())));
                if(selected.isPresent())book.select(selected.get().id());else book.unselect();
            });
        }
    }
    private static boolean waypointConfirmUnsafe(net.minecraft.client.Minecraft client){return client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Bestätigen")).findFirst().orElseThrow().active;}
    private void testObservedWaypoint(dev.unknownnova.core.features.combined.WaypointBook.Draft expected,boolean sound){testObservedWaypoint(expected,sound,sound?"SOUND":"AMETHYST");}
    private void testObservedWaypoint(dev.unknownnova.core.features.combined.WaypointBook.Draft expected,boolean sound,String source){
        var original=context.computeOnClient(client->nova.waypointFeatures().book().points());
        var selected=context.computeOnClient(client->nova.waypointFeatures().book().selected());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        var position=context.computeOnClient(client->client.player.position());
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var parent=context.computeOnClient(client->client.gui.screen());
        context.clickScreenButton("Wegpunkt …");context.waitForScreen(WaypointEntryScreen.class);
        try{
            context.runOnClient(client->{
                String[] labels={"Neuer Wegpunktname","Dimension-ID","Block X","Block Y","Block Z"};
                String[] values={expected.name(),expected.dimension(),Integer.toString(expected.x()),Integer.toString(expected.y()),Integer.toString(expected.z())};
                for(int i=0;i<labels.length;i++){
                    final String label=labels[i];var field=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).filter(f->f.getMessage().getString().equals(label)).findFirst().orElseThrow();
                    check(field.getValue().equals(values[i]),"observation prefill captures field "+label);
                }
                check(nova.waypointFeatures().book().points().equals(original) && !waypointConfirmUnsafe(client),"opening observation coordinate preview never appends or prepares confirmation");
                // Source may expire/refresh AFTER explicit capture; copied primitives stay intentional.
                if(sound)nova.soundFeatures().clearHistory();else modules().disable("amethyst-scanner");
            });
            waypointField("Neuer Wegpunktname","CI "+source+" Fund");
            context.clickScreenButton("Prüfen");check(waypointConfirm(),"captured observation remains usable after source history/scan clear in same world");
            context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{
                var book=nova.waypointFeatures().book();var added=book.points().getLast();
                check(book.points().size()==original.size()+1 && added.dimension().equals(expected.dimension()) && added.x()==expected.x() && added.y()==expected.y() && added.z()==expected.z(),"confirmed observed point appends original floored position and dimension only");
                check(book.selected().equals(selected) && client.player.position().equals(position),"observed append never changes route or actual player position");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard),"observation handoff has zero profile or clipboard IO");
            });
            context.clickScreenButton("Prüfen");check(!waypointConfirm(),"same observed name/dimension duplicate cannot overwrite an existing waypoint");
            context.clickScreenButton("Zurück");context.runOnClient(client->check(client.gui.screen()==parent,"observation coordinate Back returns to exact filtered source screen"));
            System.out.println("UNKNOWN_NOVA_OBSERVED_WAYPOINT_"+source+"_WORLD_PASS: actual filtered row capture, five-field prefill, no append on open, survives source clear after capture, separate check/confirm, no route/player/profile/clipboard mutation, duplicate rejection and exact parent return; playback position is NOT actor attribution");
        }finally{
            context.runOnClient(client->{var book=nova.waypointFeatures().book();for(var point:book.points())if(original.stream().noneMatch(p->p.id()==point.id()))book.remove(point.id(),book.revision());if(!sound)modules().enable("amethyst-scanner");});
        }
    }
    private void playChest(PlaybackProbe probe){
        int before=context.computeOnClient(client->probe.chests);
        world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
        context.waitFor(client->probe.chests>before);
    }
    private static net.minecraft.client.gui.components.Button sessionButton(net.minecraft.client.Minecraft client,String label){
        return client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals(label)).findFirst().orElseThrow();
    }
    private static void clickSessionButton(net.minecraft.client.gui.components.Button button){
        // Invoke the actual native press callback directly, including when a captured old
        // widget has been disabled. mouseClicked alone may only arm a release-triggered
        // button and would not exercise the adversarial stale-callback path at all.
        button.onPress(new net.minecraft.client.input.MouseButtonEvent(button.getX()+2,button.getY()+2,new net.minecraft.client.input.MouseButtonInfo(0,0)));
    }
    private void testSessionTools(PlaybackProbe probe){
        stage="three-session-tools-real-edit-priority-exchange-and-passive-watch-import";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        var originalWatch=context.computeOnClient(client->nova.observationFeatures().watch().inputs());
        var rows=List.of(new dev.unknownnova.core.features.combined.SoundRoutes.Draft("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.HISTORY,0),new dev.unknownnova.core.features.combined.SoundRoutes.Draft("minecraft:entity.cat.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,250));
        String soundWire=dev.unknownnova.core.features.combined.SessionExchange.sounds(rows);
        String watchWire=dev.unknownnova.core.features.combined.SessionExchange.watch(List.of("Nova_CI_A","Nova_CI_B"));
        try{
            context.runOnClient(client->{
                check(modules().state("sound-detector")==ModuleRegistry.State.ENABLED && modules().state("staff-detector")==ModuleRegistry.State.DISABLED,"session tools preserve existing independent activation states");
                var routes=nova.soundFeatures().routes();routes.clear();nova.soundFeatures().clearHistory();
                routes.add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0);routes.add("minecraft:block.chest.open",dev.unknownnova.core.features.combined.SoundRoutes.Route.HISTORY,0);
            });
            playChest(probe);context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"prefix first-match ignores real chest before priority edit, independent playback probe still receives it"));
            var before=context.computeOnClient(client->nova.soundFeatures().routes().rules());
            context.setScreen(()->new SoundRulesScreen(null,nova.soundFeatures()));context.clickScreenButton("Bearbeiten");context.waitForScreen(SoundRuleEditScreen.class);
            context.clickScreenButton("Ignorieren");context.clickScreenButton("Tiefer");waypointField("Regelabstand ms","250");
            context.runOnClient(client->check(nova.soundFeatures().routes().rules().equals(before),"native rule drafts and priority buttons do not alter live routing"));
            context.clickScreenButton("Prüfen");check(waypointConfirm(),"valid sound edit has separate confirmation");
            waypointField("Regelabstand ms","500");check(!waypointConfirm(),"sound edit field change invalidates prepared confirmation");
            context.clickScreenButton("Prüfen");context.runOnClient(client->{var screen=client.gui.screen();screen.resize(screen.width,screen.height);});check(!waypointConfirm(),"sound edit resize discards prepared change");
            context.clickScreenButton("Prüfen");context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{
                var rules=nova.soundFeatures().routes().rules();check(rules.getFirst().id()==before.get(1).id() && rules.getLast().id()==before.getFirst().id(),"confirmed priority change moves captured stable ID without replacing other rules");
                check(rules.getLast().route()==dev.unknownnova.core.features.combined.SoundRoutes.Route.BOTH && rules.getLast().cooldownMillis()==500,"confirmed route/cooldown draft becomes actual rule");nova.soundFeatures().clearHistory();
            });
            playChest(probe);context.runOnClient(client->check(!nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"real chest now follows higher-priority exact history rule rather than edited BOTH prefix"));
            context.clickScreenButton("Zurück");context.waitForScreen(SoundRulesScreen.class);context.clickScreenButton("Bearbeiten");context.clickScreenButton("Prüfen");
            context.runOnClient(client->{
                var confirm=sessionButton(client,"Bestätigen");var rules=nova.soundFeatures().routes();rules.add("minecraft:stale.fixture",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0);var snapshot=rules.rules();clickSessionButton(confirm);
                check(rules.rules().equals(snapshot) && !confirm.active,"captured edit confirm rejects intervening structural revision even before next screen tick");
            });
            context.clickScreenButton("Zurück");context.runOnClient(client->{nova.soundFeatures().routes().clear();nova.soundFeatures().clearHistory();});
            context.clickScreenButton("Transfer");context.waitForScreen(SessionTransferScreen.class);
            context.runOnClient(client->client.keyboardHandler.setClipboard(soundWire));context.clickScreenButton("Import prüfen");
            context.runOnClient(client->{check(nova.soundFeatures().routes().rules().isEmpty(),"sound import preview is non-mutating");client.keyboardHandler.setClipboard("changed after capture");});
            context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{var actual=nova.soundFeatures().routes().rules();check(actual.size()==2 && actual.getFirst().pattern().equals(rows.getFirst().pattern()) && actual.getLast().route()==rows.getLast().route(),"sound transfer appends captured ordered definitions, not later clipboard");check(!waypointConfirmUnsafe(client),"sound transfer confirmation is one shot");});
            playChest(probe);context.runOnClient(client->check(!nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"imported first-match rule drives actual sound event routing without audio suppression"));
            context.clickScreenButton("Export prüfen");context.runOnClient(client->client.keyboardHandler.setClipboard("sound export sentinel"));context.clickScreenButton("Bestätigen");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().equals(soundWire),"confirmed sound export contains only canonical ordered definitions, no IDs/timing/history"));
            context.clickScreenButton("Import prüfen");check(!waypointConfirm(),"duplicate sound import rejected without overwrite");
            context.runOnClient(client->check(nova.soundFeatures().routes().rules().size()==2,"duplicate sound import is atomic"));
            var longRules=java.util.stream.IntStream.range(0,6).mapToObj(i->new dev.unknownnova.core.features.combined.SoundRoutes.Draft("minecraft:"+"a".repeat(149)+i,dev.unknownnova.core.features.combined.SoundRoutes.Route.BOTH,30000)).toList();
            context.runOnClient(client->client.keyboardHandler.setClipboard(dev.unknownnova.core.features.combined.SessionExchange.sounds(longRules)));context.clickScreenButton("Import prüfen");
            context.runOnClient(client->{
                var screen=(SessionTransferScreen)client.gui.screen();screen.resize(320,240);
                check(!waypointConfirmUnsafe(client),"transfer resize cancels captured import before rendering new width");
            });
            context.clickScreenButton("Import prüfen");
            context.runOnClient(client->{
                var lines=((SessionTransferScreen)client.gui.screen()).previewLines();String combined=String.join("",lines);
                check(lines.size()>longRules.size()*2 && longRules.stream().allMatch(r->combined.contains(r.pattern())),"actual 320px preview wraps entire 160-character sound patterns instead of hiding suffixes");
                check(sessionButton(client,">").active && nova.soundFeatures().routes().rules().size()==2,"long sound import preview paginates without mutating live rules");
            });context.clickScreenButton(">");context.clickScreenButton("<");
            context.runOnClient(client->{var screen=client.gui.screen();screen.resize(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());});check(!waypointConfirm(),"long pattern preview resize invalidates pending import");
            context.clickScreenButton("Export prüfen");context.runOnClient(client->{var screen=client.gui.screen();screen.resize(screen.width,screen.height);});check(!waypointConfirm(),"sound transfer resize discards export bytes");
            context.clickScreenButton("Export prüfen");context.runOnClient(client->{
                var confirm=sessionButton(client,"Bestätigen");nova.soundFeatures().routes().add("minecraft:changed.fixture",dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,0);client.keyboardHandler.setClipboard("stale export sentinel");clickSessionButton(confirm);
                check(client.keyboardHandler.getClipboard().equals("stale export sentinel") && !confirm.active,"stale sound export cannot write clipboard after rule change");
            });
            context.clickScreenButton("Zurück");context.waitForScreen(SoundRulesScreen.class);
            System.out.println("UNKNOWN_NOVA_SOUND_MANAGEMENT_WORLD_PASS: actual stable-ID rule editor, deferred route/cooldown/priority change, edit/resize/revision invalidation, real first-match chest playback before/after; captured append-only sound import/export and duplicate/stale guards, no audio changes or activation");

            context.setScreen(()->new ObservationScreen(null,nova.observationFeatures(),0));context.clickScreenButton("Liste transferieren");context.waitForScreen(SessionTransferScreen.class);
            context.clickScreenButton("Export prüfen");context.runOnClient(client->client.keyboardHandler.setClipboard("watch export sentinel"));context.clickScreenButton("Bestätigen");
            context.runOnClient(client->check(dev.unknownnova.core.features.combined.SessionExchange.watch(client.keyboardHandler.getClipboard()).equals(originalWatch),"watch export contains only explicit user inputs, not bound profile UUID/presence/history"));
            context.runOnClient(client->client.keyboardHandler.setClipboard(soundWire));context.clickScreenButton("Import prüfen");check(!waypointConfirm(),"watch transfer rejects sound format without mutation");
            context.runOnClient(client->client.keyboardHandler.setClipboard(watchWire));context.clickScreenButton("Import prüfen");
            context.runOnClient(client->{check(nova.observationFeatures().watch().inputs().equals(originalWatch),"watch import preview does not add entries");client.keyboardHandler.setClipboard("changed watch clipboard");});
            context.clickScreenButton("Bestätigen");
            context.runOnClient(client->{
                var members=nova.observationFeatures().watch().members();check(members.size()==originalWatch.size()+2 && members.getLast().input().equals("Nova_CI_B"),"watch transfer appends captured explicit inputs atomically");
                for(var member:members)check(!member.sampled() && !member.present() && !member.spectator(),"disabled watch imports cannot invent sampled/present/staff observations");
                check(modules().state("staff-detector")==ModuleRegistry.State.DISABLED && modules().state("sound-detector")==ModuleRegistry.State.ENABLED,"both transfers preserve independent activation state and one listener");
            });
            context.runOnClient(client->client.keyboardHandler.setClipboard(watchWire));context.clickScreenButton("Import prüfen");check(!waypointConfirm(),"duplicate watch batch rejected before mutation");
            context.clickScreenButton("Export prüfen");context.clickScreenButton("Zurück");context.waitForScreen(ObservationScreen.class);context.clickScreenButton("Liste transferieren");check(!waypointConfirm(),"leaving/reopening watch transfer cannot resurrect pending export");
            context.runOnClient(client->client.keyboardHandler.setClipboard(dev.unknownnova.core.features.combined.SessionExchange.watch(List.of("Nova_CI_C"))));context.clickScreenButton("Import prüfen");
            context.runOnClient(client->{
                var confirm=sessionButton(client,"Bestätigen");nova.observationFeatures().watch().add("Nova_CI_D");clickSessionButton(confirm);
                check(nova.observationFeatures().watch().inputs().stream().noneMatch(s->s.equals("Nova_CI_C")),"captured watch import rejects an intervening definition change without partial append");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"all three session tools leave exact profile bytes and settings unchanged");
            });
            context.clickScreenButton("Zurück");context.setScreen(()->null);enable("staff-detector");
            context.waitFor(client->nova.observationFeatures().watch().members().stream().allMatch(dev.unknownnova.core.features.combined.ObservationRules.Member::sampled));
            context.runOnClient(client->{
                var imported=nova.observationFeatures().watch().members().stream().filter(m->m.input().startsWith("Nova_CI_")).toList();
                check(imported.stream().noneMatch(m->m.present() || m.spectator() || m.id()!=null),"only later actual received-profile sampling can mark imported definitions sampled; absent is not vanished/staff proof");modules().disable("staff-detector");
            });
            System.out.println("UNKNOWN_NOVA_WATCH_EXCHANGE_WORLD_PASS: actual observation-list navigation and definition-only captured export/import, wrong type/duplicate/revision/removal guards, no forged profile observations or activation, later independent received PlayerInfo sampling, unchanged exact profile bytes; no network identity lookup/persistent roster/staff inference");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{
                if(modules().state("staff-detector")==ModuleRegistry.State.ENABLED)modules().disable("staff-detector");
                var watch=nova.observationFeatures().watch();watch.clear();for(var input:originalWatch)watch.add(input);
                nova.soundFeatures().routes().clear();nova.soundFeatures().clearHistory();client.keyboardHandler.setClipboard(clipboard);
            });
        }
    }
    private void testTimerTools(){
        stage="timer-correction-copy-history-native-world";
        var durations=context.computeOnClient(client->{var t=nova.timerFeature().timers();return new int[]{t.durationSeconds(0),t.durationSeconds(1),t.durationSeconds(2)};});
        try{
            context.runOnClient(client->{var t=nova.timerFeature().timers();t.pauseAll();t.clearCompletions();t.setDurationSeconds(0,120);t.setDurationSeconds(1,75);t.setDurationSeconds(2,80);modules().enable("progress-timers");nova.timerFeature().start(0);});
            context.setScreen(()->new TimerScreen(modules(),nova.timerFeature()));context.clickScreenButton("Werkzeuge");
            context.clickScreenButton("−60 s Restzeit");
            context.runOnClient(client->{var t=nova.timerFeature().timers();check(t.running(0) && t.durationSeconds(0)==120 && t.remainingMillis(0)<60000 && t.remainingMillis(0)>45000,"real running timer correction preserves source duration/running state");});
            context.clickScreenButton("Vorgabe auf andere prüfen");
            context.runOnClient(client->{var t=nova.timerFeature().timers();check(t.durationSeconds(1)==75 && t.durationSeconds(2)==80,"timer copy preview does not mutate targets");});
            context.clickScreenButton("Kopie bestätigen");
            context.runOnClient(client->{var t=nova.timerFeature().timers();check(t.running(0) && t.remainingMillis(0)<60000 && t.durationSeconds(1)==120 && t.durationSeconds(2)==120 && t.remainingMillis(1)==120000 && !t.running(1),"confirmed copy resets only paused targets and preserves running source");});
            context.clickScreenButton("Vorgabe auf andere prüfen");
            context.runOnClient(client->{var old=sessionButton(client,"Kopie bestätigen");var t=nova.timerFeature().timers();t.adjustRemainingSeconds(1,-60);t.adjustRemainingSeconds(1,60);clickSessionButton(old);check(t.remainingMillis(1)==120000 && !old.active,"copy rejects changed-and-restored revision ABA before tick");});
            context.clickScreenButton("Vorgabe auf andere prüfen");var closed=context.computeOnClient(client->sessionButton(client,"Kopie bestätigen"));context.setScreen(()->null);
            context.runOnClient(client->{var t=nova.timerFeature().timers();t.setDurationSeconds(1,77);clickSessionButton(closed);check(t.durationSeconds(1)==77,"screen removal cancels timer copy even through old callback");t.pauseAll();});
            // Real monotonic clocks expire through normal enabled-module ticks, never registry.tick().
            for(int round=0;round<6;round++){
                context.runOnClient(client->{var t=nova.timerFeature().timers();for(int i=0;i<3;i++){t.setDurationSeconds(i,1);nova.timerFeature().start(i);}});
                context.waitFor(client->!nova.timerFeature().timers().running(0) && !nova.timerFeature().timers().running(1) && !nova.timerFeature().timers().running(2));
                final int expected=Math.min(16,(round+1)*3);context.runOnClient(client->check(nova.timerFeature().timers().completions().size()==expected,"real expirations append once and retain newest sixteen"));
            }
            context.setScreen(()->new TimerScreen(modules(),nova.timerFeature()));context.clickScreenButton("Verlauf");context.clickScreenButton(">");context.clickScreenButton("Verlauf leeren");
            context.runOnClient(client->check(nova.timerFeature().timers().completions().size()==16,"history requires a separate confirmation"));
            context.takeScreenshot("nova-timer-history-world");
            context.runOnClient(client->{var screen=client.gui.screen();var old=sessionButton(client,"Leeren bestätigen");screen.resize(320,240);clickSessionButton(old);check(nova.timerFeature().timers().completions().size()==16,"timer history resize cancels obsolete clear callback");screen.resize(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());});
            context.clickScreenButton("Verlauf leeren");context.clickScreenButton("Leeren bestätigen");
            context.runOnClient(client->{var t=nova.timerFeature().timers();check(t.completions().isEmpty() && t.durationSeconds(0)==1 && t.remainingMillis(0)==0,"confirmed clear changes only RAM history");});
            System.out.println("UNKNOWN_NOVA_TIMER_TOOLS_WORLD_PASS: real running correction, separately confirmed paused-target duration copy, pre-tick revision ABA/close cancellation, eighteen real monotonic expirations bounded to sixteen, history page/resize/confirmed clear; no server timer accuracy claim");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{var t=nova.timerFeature().timers();t.pauseAll();t.clearCompletions();for(int i=0;i<3;i++)t.setDurationSeconds(i,durations[i]);modules().disable("progress-timers");});
        }
    }
    private void testSoundHistoryTools(PlaybackProbe probe){
        stage="six-sound-history-tools-real-playback";var sounds=nova.soundFeatures();int originalLifetime=context.computeOnClient(client->sounds.historyLifetime());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        try{
            set("sound-detector","lifetime-seconds",30);
            context.runOnClient(client->{sounds.routes().clear();sounds.clearHistory();sounds.routes().add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.BOTH,0);sounds.routes().add("minecraft:block.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0);sounds.routes().add("minecraft:entity.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0);});
            playChest(probe);int before=context.computeOnClient(client->probe.chests);
            world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~8 ~ ~ 1 1");context.waitFor(client->probe.chests>before);
            context.setScreen(()->new SoundHistoryScreen(null,sounds));
            var target=context.computeOnClient(client->{var list=sounds.observations();check(list.size()==2,"two real positional playback groups at distinct blocks");return list.getFirst();});
            waypointField("Sound-Verlauf filtern","CHEST "+SoundDetectorModule.coordinateText(target));
            context.runOnClient(client->check(((SoundHistoryScreen)client.gui.screen()).visibleEntries().equals(java.util.List.of(target)),"multiword ID plus floored coordinates filters captured real playback"));
            context.clickScreenButton("Sort: neu");context.clickScreenButton("Sort: ID");
            var origin=context.computeOnClient(client->{var screen=(SoundHistoryScreen)client.gui.screen();check(screen.distanceOrigin()!=null,"explicit nearest mode captures own current position");return screen.distanceOrigin();});
            context.clickScreenButton("Details");
            var frozen=context.computeOnClient(client->{var screen=(ValueReviewScreen)client.gui.screen();check(screen.capturedLines().contains(target.id()) && screen.capturedLines().contains("Exakte Position: "+target.x()+" / "+target.y()+" / "+target.z()),"frozen detail view includes full sound ID and exact real coordinates");check(screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"frozen details only expose pagination and back, no mutation/export");return screen.capturedLines();});
            playChest(probe);context.runOnClient(client->check(((ValueReviewScreen)client.gui.screen()).capturedLines().equals(frozen),"new real playback does not rewrite frozen event details"));context.clickScreenButton("Zurück");
            context.runOnClient(client->check(((SoundHistoryScreen)client.gui.screen()).distanceOrigin()==origin,"return and new events preserve explicitly captured distance origin"));
            context.clickScreenButton("Standort neu");context.runOnClient(client->check(((SoundHistoryScreen)client.gui.screen()).distanceOrigin()!=origin,"explicit origin refresh recaptures without moving player"));
            waypointField("Sound-Verlauf filtern","chest");
            context.runOnClient(client->{client.keyboardHandler.setClipboard("CI sound export sentinel");});context.clickScreenButton("Ansicht prüfen");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().equals("CI sound export sentinel"),"export review never writes clipboard on opening"));
            playChest(probe);context.runOnClient(client->{clickSessionButton(sessionButton(client,"Ansicht kopieren"));check(client.keyboardHandler.getClipboard().equals("CI sound export sentinel") && !sessionButton(client,"Ansicht kopieren").active,"new real playback invalidates pending filtered export before old callback");});context.clickScreenButton("Zurück");
            waypointField("Sound-Verlauf filtern","CHEST "+SoundDetectorModule.coordinateText(target));
            var expected=context.computeOnClient(client->{var screen=(SoundHistoryScreen)client.gui.screen();check(screen.visibleEntries().size()==1,"filtered export captures only one matching real playback group");return sounds.historyModel().prepareExport(screen.visibleEntries(),30,client.level.dimension().identifier().toString()).text();});
            context.clickScreenButton("Ansicht prüfen");context.runOnClient(client->{var snapshot=sounds.observations();var hud=sounds.hudObservations();var confirm=sessionButton(client,"Ansicht kopieren");clickSessionButton(confirm);check(client.keyboardHandler.getClipboard().equals(expected),"confirmed export writes exact captured version/dimension/floored position/count text");client.keyboardHandler.setClipboard("CI consumed export");clickSessionButton(confirm);check(client.keyboardHandler.getClipboard().equals("CI consumed export") && sounds.observations().equals(snapshot) && sounds.hudObservations().equals(hud),"export is one-shot and does not mutate either observation list");});context.clickScreenButton("Zurück");
            context.clickScreenButton("Ansicht prüfen");var lifetime=context.computeOnClient(client->sessionButton(client,"Ansicht kopieren"));set("sound-detector","lifetime-seconds",29);set("sound-detector","lifetime-seconds",30);
            context.runOnClient(client->{clickSessionButton(lifetime);check(!lifetime.active && client.keyboardHandler.getClipboard().equals("CI consumed export"),"changed-and-restored lifetime invalidates export revision even with same final value");});context.clickScreenButton("Zurück");
            context.clickScreenButton("Verlauf leeren");context.runOnClient(client->{var screen=client.gui.screen();var old=sessionButton(client,"Historie leeren");var snapshot=sounds.observations();screen.resize(320,240);clickSessionButton(old);check(sounds.observations().equals(snapshot) && !sessionButton(client,"Historie leeren").active,"resize discards pending clear before obsolete native callback");for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=320 && widget.getY()+widget.getHeight()<=240,"sound review controls fit native320x240 viewport");});context.clickScreenButton("Zurück");
            context.runOnClient(client->{var screen=client.gui.screen();screen.resize(320,240);for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=320 && widget.getY()+widget.getHeight()<=240,"six sound history tools fit native320x240 viewport");screen.resize(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());});
            context.clickScreenButton("Verlauf leeren");var closed=context.computeOnClient(client->sessionButton(client,"Historie leeren"));context.clickScreenButton("Zurück");
            context.runOnClient(client->{var snapshot=sounds.observations();clickSessionButton(closed);check(sounds.observations().equals(snapshot),"back/removed screen invalidates captured history clear");});
            context.clickScreenButton("Entfernen");context.runOnClient(client->{var snapshot=sounds.observations();var hud=sounds.hudObservations();check(snapshot.contains(target),"entry removal review does not delete early");var confirm=sessionButton(client,"Ereignis entfernen");clickSessionButton(confirm);var remaining=new java.util.ArrayList<>(snapshot);remaining.removeIf(e->e==target);check(sounds.observations().equals(remaining) && sounds.hudObservations().equals(hud),"confirmed captured-entry removal changes only reviewed history identity and preserves HUD");clickSessionButton(confirm);check(sounds.observations().equals(remaining),"captured removal confirmation consumes once");});context.clickScreenButton("Zurück");
            waypointField("Sound-Verlauf filtern","no matching history groups");context.clickScreenButton("Verlauf leeren");
            context.runOnClient(client->{var snapshot=sounds.observations();var hud=sounds.hudObservations();var rules=sounds.routes().rules();long revision=sounds.routes().revision();int accepted=sounds.accepted();var position=client.player.position();check(!snapshot.isEmpty() && !hud.isEmpty(),"clear review captures hidden history without clearing HUD early");clickSessionButton(sessionButton(client,"Historie leeren"));check(sounds.observations().isEmpty() && sounds.hudObservations().equals(hud),"history-only clear includes filter-hidden entries but preserves independent HUD observations");check(sounds.routes().revision()==revision && sounds.routes().rules().equals(rules) && sounds.accepted()==accepted && sounds.registered() && modules().state("sound-detector")==ModuleRegistry.State.ENABLED && client.player.position().equals(position),"history tools preserve rules/revision/listener/module/player/accepted count");});
            set("sound-detector","lifetime-seconds",originalLifetime);
            context.runOnClient(client->check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"six sound tools add no profile fields and preserve exact restored profile bytes"));
            System.out.println("UNKNOWN_NOVA_SOUND_HISTORY_TOOLS_WORLD_PASS: six native tools over independent real vanilla positional playback, multiword ID/block search, captured/refreshed nearest origin, frozen full detail rows, exact filtered one-shot reviewed export, lifetime ABA/new-playback/resize/back guards, captured removal and hidden-entry history-only clear preserving HUD/rules/listener/profile/player; no source attribution or physical input/hardware proof");
        }finally{context.setScreen(()->null);set("sound-detector","lifetime-seconds",originalLifetime);context.runOnClient(client->{sounds.routes().clear();sounds.clearHistory();client.keyboardHandler.setClipboard(clipboard);});}
    }
    private void testSoundDiagnostics(PlaybackProbe probe){
        stage="sound-definition-diagnostics-shadows-and-captured-removal";
        var sounds=nova.soundFeatures();String chest="minecraft:block.chest.open";
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());var ids=new long[2];
        try{
            context.runOnClient(client->{sounds.routes().clear();sounds.clearHistory();ids[0]=sounds.routes().add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,30000).id();ids[1]=sounds.routes().add(chest,dev.unknownnova.core.features.combined.SoundRoutes.Route.HISTORY,0).id();});
            context.setScreen(()->new SoundRulesScreen(null,sounds));waypointField("Sound-Regelmuster",chest);
            context.runOnClient(client->{
                int played=probe.chests,accepted=sounds.accepted();long revision=sounds.routes().revision();var screen=(SoundRulesScreen)client.gui.screen();
                for(int i=0;i<3;i++)clickSessionButton(sessionButton(client,"Sound prüfen"));
                check(screen.inspection().rule().id()==ids[0] && screen.inspection().configuredRoute()==dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,"native exact-ID test reports configured first rule without consuming cooldown");
                check(screen.shadowRows().size()==1 && screen.shadowRows().getFirst().rule().id()==ids[1] && screen.shadowRows().getFirst().covering().id()==ids[0],"native rule screen identifies full later-pattern coverage by earlier prefix");
                check(probe.chests==played && sounds.accepted()==accepted && sounds.routes().revision()==revision && sounds.observations().isEmpty() && sounds.hudObservations().isEmpty(),"definition test creates no playback/history/HUD/revision side effect");
            });
            playChest(probe);context.runOnClient(client->check(sounds.hudObservations().stream().filter(e->e.id().equals(chest)).count()==1 && sounds.observations().isEmpty(),"real first chest still reaches HUD after repeated dry tests"));
            context.clickScreenButton("Sound prüfen");playChest(probe);context.runOnClient(client->{check(((SoundRulesScreen)client.gui.screen()).inspection().configuredRoute()==dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,"definition preview deliberately ignores live cooldown availability");check(sounds.hudObservations().stream().filter(e->e.id().equals(chest)).count()==1 && sounds.observations().isEmpty(),"real cooldown repeat does not fall through to shadowed history rule while vanilla listener hears it");});
            context.clickScreenButton("Entfernen");context.runOnClient(client->{check(sounds.routes().rules().size()==2 && sessionButton(client,"Entfernen bestätigen").active,"sound deletion only stages captured stable rule ID");var field=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();check(field.getValue().equals("minecraft:block.chest.*"),"full removal pattern captured into scrollable input rather than only clipped row");});
            waypointField("Sound-Regelmuster",chest);context.runOnClient(client->{clickSessionButton(sessionButton(client,"Entfernen bestätigen"));check(sounds.routes().rules().size()==2 && !sessionButton(client,"Entfernen bestätigen").active,"input edit cancels captured sound deletion even via direct callback");});
            context.clickScreenButton("Entfernen");context.runOnClient(client->{var screen=client.gui.screen();var old=sessionButton(client,"Entfernen bestätigen");screen.resize(320,240);clickSessionButton(old);check(sounds.routes().rules().size()==2 && !sessionButton(client,"Entfernen bestätigen").active,"sound deletion resize cancels obsolete native confirmation widget");for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=320 && widget.getY()+widget.getHeight()<=240,"sound diagnostic/removal controls fit 320x240 native viewport");screen.resize(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());});
            context.clickScreenButton("Entfernen");context.runOnClient(client->{var old=sessionButton(client,"Entfernen bestätigen");var last=sounds.routes().rules().getLast();sounds.routes().apply(sounds.routes().prepareEdit(last.id(),last.pattern(),dev.unknownnova.core.features.combined.SoundRoutes.Route.BOTH,0,1));sounds.routes().apply(sounds.routes().prepareEdit(last.id(),last.pattern(),last.route(),0,1));clickSessionButton(old);check(sounds.routes().rules().size()==2 && !old.active,"sound deletion rejects definition changed-and-restored revision ABA before tick");});
            context.waitTicks(2);context.clickScreenButton("Entfernen");
            var consumed=context.computeOnClient(client->{var confirm=sessionButton(client,"Entfernen bestätigen");check(confirm.active,"sound row callbacks rebuild from revision after ABA so a fresh deletion can be staged");return confirm;});context.clickScreenButton("Entfernen bestätigen");
            context.runOnClient(client->{clickSessionButton(consumed);check(sounds.routes().rules().size()==1 && sounds.routes().rules().getFirst().id()==ids[1],"confirmed sound deletion consumes once and preserves later stable rule ID");check(((SoundRulesScreen)client.gui.screen()).shadowRows().isEmpty(),"removing covering prefix removes obsolete shadow marker without rewriting remaining rule");});
            playChest(probe);context.runOnClient(client->check(sounds.observations().stream().anyMatch(e->e.id().equals(chest)),"real chest uses revealed history rule after confirmed prefix removal"));
            context.clickScreenButton("Entfernen");var closed=context.computeOnClient(client->sessionButton(client,"Entfernen bestätigen"));context.setScreen(()->null);
            context.runOnClient(client->{clickSessionButton(closed);check(sounds.routes().rules().size()==1,"screen removal cancels pending sound deletion without removing surviving rule");check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard),"sound diagnostics/removal preserve exact profile bytes and clipboard");check(modules().state("sound-detector")==ModuleRegistry.State.ENABLED && sounds.registered(),"diagnostics keep single existing enabled playback listener");});
            System.out.println("UNKNOWN_NOVA_SOUND_DIAGNOSTICS_WORLD_PASS: actual native definition-only ID test, full-prefix coverage marker, repeated real chest playback proves no dry-test cooldown consumption/no fallthrough, stable-ID captured deletion with field/resize/ABA/removed/one-shot guards and revealed live history route; unchanged profiles/clipboard/listener, no synthetic audio or physical proof");
        }finally{context.setScreen(()->null);context.runOnClient(client->{sounds.routes().clear();sounds.clearHistory();});}
    }
    private void testSoundRoutes(PlaybackProbe probe){
        stage="sound-route-real-playback-ui-and-profile-isolation";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        try{
            context.runOnClient(client->{nova.soundFeatures().clearHistory();nova.soundFeatures().routes().clear();});
            context.setScreen(()->new SoundHistoryScreen(new NovaScreen(nova.registry(),nova.timerFeature()),nova.soundFeatures()));
            context.clickScreenButton("Sound-Regeln");context.waitForScreen(SoundRulesScreen.class);
            waypointField("Sound-Regelmuster","minecraft:block.chest.*");context.clickScreenButton("HUD + Verlauf");context.clickScreenButton("Regel hinzufügen");
            context.runOnClient(client->{
                var rules=nova.soundFeatures().routes().rules();check(rules.size()==1 && rules.getFirst().route()==dev.unknownnova.core.features.combined.SoundRoutes.Route.HISTORY,"actual bounded rule editor adds explicit history-only prefix rule");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"session sound rules never serialize into explicit profile bytes");
                check(modules().state("sound-detector")==ModuleRegistry.State.ENABLED && nova.soundFeatures().registered(),"rule editor preserves one existing active sound module/listener");
            });
            context.clickScreenButton("Zurück");context.waitForScreen(SoundHistoryScreen.class);playChest(probe);
            context.runOnClient(client->check(!nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"real playback follows history-only rule without HUD leakage"));
            waypointField("Sound-Verlauf filtern","no-match");
            context.runOnClient(client->check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).noneMatch(b->b.getMessage().getString().equals("Kopieren")),"native sound search removes nonmatching copy actions"));
            waypointField("Sound-Verlauf filtern","chest");
            var soundPoint=context.computeOnClient(client->{var entry=nova.soundFeatures().observations().getFirst();return dev.unknownnova.core.features.combined.WaypointBook.observed("Sound",nova.waypointFeatures().dimension(),entry.x(),entry.y(),entry.z());});
            testObservedWaypoint(soundPoint,true);playChest(probe);
            // Playback listeners run before the Screen's next refresh. Wait for the actual
            // repopulated UI row, not merely the independent vanilla playback listener.
            context.waitFor(client->client.gui.screen() instanceof SoundHistoryScreen && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).anyMatch(b->b.active && b.getMessage().getString().equals("Kopieren")));
            context.clickScreenButton("Kopieren");
            context.runOnClient(client->{
                var entry=nova.soundFeatures().observations().getFirst();check(client.keyboardHandler.getClipboard().equals(entry.id()+" · "+SoundDetectorModule.coordinateText(entry)),"explicit sound copy uses captured playback position and ID");
                var old=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Kopieren")).findFirst().orElseThrow();
                var staleWaypoint=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Wegpunkt …")).findFirst().orElseThrow();
                var sourceScreen=client.gui.screen();nova.soundFeatures().clearHistory();client.keyboardHandler.setClipboard("CI stale target sentinel");
                staleWaypoint.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(staleWaypoint.getX()+2,staleWaypoint.getY()+2,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                check(client.gui.screen()==sourceScreen,"stale sound waypoint widget rejects cleared entry without opening a replacement coordinate screen");
                old.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(old.getX()+2,old.getY()+2,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                check(client.keyboardHandler.getClipboard().equals("CI stale target sentinel"),"stale sound copy widget cannot copy cleared entry or a replacement row");
            });
            context.clickScreenButton("Sound-Regeln");context.clickScreenButton("Entfernen");
            context.runOnClient(client->check(nova.soundFeatures().routes().rules().size()==1,"captured sound removal preview requires separate confirmation"));context.clickScreenButton("Entfernen bestätigen");
            context.runOnClient(client->check(nova.soundFeatures().routes().rules().isEmpty(),"actual remove uses captured rule ID"));
            context.setScreen(()->null);
            context.runOnClient(client->nova.soundFeatures().routes().add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0));
            int accepted=context.computeOnClient(client->nova.soundFeatures().accepted());playChest(probe);
            final int ignored=accepted;context.runOnClient(client->check(nova.soundFeatures().accepted()==ignored && nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"ignore rule rejects both routes while independent vanilla listener still hears playback"));
            context.runOnClient(client->{nova.soundFeatures().routes().clear();nova.soundFeatures().routes().add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.HUD,30000);});
            playChest(probe);
            context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty() && nova.soundFeatures().hudObservations().size()==1,"HUD-only prefix rule does not populate history"));
            accepted=context.computeOnClient(client->nova.soundFeatures().accepted());playChest(probe);
            final int cooled=accepted;context.runOnClient(client->check(nova.soundFeatures().accepted()==cooled,"per-rule monotonic cooldown suppresses repeat without changing vanilla playback"));
            context.runOnClient(client->{modules().disable("sound-detector");check(!nova.soundFeatures().registered() && nova.soundFeatures().hudObservations().isEmpty() && nova.soundFeatures().observations().isEmpty(),"disable clears both sound routes and removes listener");check(nova.soundFeatures().routes().rules().size()==1,"manual disable retains explicit rules until world boundary");modules().enable("sound-detector");});
            playChest(probe);
            context.runOnClient(client->check(nova.soundFeatures().accepted()>cooled,"re-enable resets per-rule cooldown and owns one listener"));
            context.runOnClient(client->{nova.soundFeatures().routes().clear();nova.soundFeatures().clearHistory();});
            set("sound-detector","hud",false);int frames=context.computeOnClient(client->nova.soundFeatures().hudFrames());playChest(probe);context.waitTicks(3);
            check(context.computeOnClient(client->nova.soundFeatures().hudFrames())==frames,"HUD opt-out does not draw even when both routes collect");
            context.runOnClient(client->check(!nova.soundFeatures().observations().isEmpty() && !nova.soundFeatures().hudObservations().isEmpty(),"HUD opt-out preserves independently collected events"));
            set("sound-detector","x-percent",0d);set("sound-detector","y-percent",100d);set("sound-detector","hud-rows",2);set("sound-detector","coordinates",true);set("sound-detector","hud",true);
            context.waitFor(client->nova.soundFeatures().hudFrames()>frames);
            context.runOnClient(client->{
                var panel=nova.soundFeatures().lastPanel();check(panel!=null && panel.x()>=0 && panel.y()>=0 && panel.x()+panel.width()<=client.getWindow().getGuiScaledWidth() && panel.y()+panel.height()<=client.getWindow().getGuiScaledHeight(),"actual sound HUD uses shared clipped normalized panel geometry");
                var entry=nova.soundFeatures().hudObservations().getFirst();check(nova.soundFeatures().details(entry).contains(SoundDetectorModule.coordinateText(entry)),"explicit coordinate option reaches sound HUD details");
            });
            System.out.println("UNKNOWN_NOVA_SOUND_ROUTES_WORLD_PASS: actual rule UI/add/remove, history search/stable copy, real vanilla history-only/HUD-only/ignore routing and cooldown, profile isolation, disable/re-enable ownership, independent HUD opt-out and bounded shared panel; no attribution, physical audio or release proof");
        }finally{
            context.runOnClient(client->{nova.soundFeatures().routes().clear();nova.soundFeatures().clearHistory();client.keyboardHandler.setClipboard(clipboard);});
            set("sound-detector","hud",true);set("sound-detector","x-percent",100d);set("sound-detector","y-percent",0d);set("sound-detector","hud-rows",4);set("sound-detector","coordinates",false);
            context.setScreen(()->null);
        }
    }
    private void testUnifiedHud(PlaybackProbe probe){
        stage="six-card-progress-sound-layout-live-render-and-isolation";
        var original=context.computeOnClient(client->dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()));
        context.runOnClient(client->{modules().enable("progress-timers");nova.timerFeature().start(0);nova.soundFeatures().routes().clear();nova.soundFeatures().clearHistory();});
        playChest(probe);context.waitFor(client->nova.soundFeatures().lastPanel()!=null);
        long remaining=context.computeOnClient(client->nova.timerFeature().timers().remainingMillis(0));
        try{
            context.setScreen(()->new HudLayoutScreen(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.registry()));
            for(String title:List.of("World Info","Status HUD","TNT Timer","Break Progress"))context.clickScreenButton("Anzeige: "+title);
            context.clickScreenButton("Raster: AUS");
            for(String id:List.of("progress-timers","sound-detector")){
                context.clickScreenButton("Zentrieren");byte[] centered=context.computeOnClient(client->nova.profileFeatures().snapshot());
                context.runOnClient(client->{
                    var editor=(HudLayoutScreen)client.gui.screen();var b=editor.selectedBounds();
                    check(b.equals(editor.cardBounds(id)),"selector reaches existing shared card "+id);
                    double x=b.x()+10,y=Math.max(56,b.y()+10);
                    var down=new net.minecraft.client.input.MouseButtonEvent(x,y,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    var end=new net.minecraft.client.input.MouseButtonEvent(x+17,y+17,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    check(editor.mouseClicked(down,false) && editor.mouseDragged(end,17,17),"actual six-card native drag starts "+id);
                    check(java.util.Arrays.equals(centered,nova.profileFeatures().snapshot()),"six-card pending drag never touches actual profile "+id);
                    check(editor.mouseReleased(end),"six-card explicit release commits "+id);
                    check(nova.timerFeature().active() && nova.timerFeature().timers().running(0) && modules().state("sound-detector")==ModuleRegistry.State.ENABLED,"layout move neither pauses running timer nor disables sound listener");
                });context.waitTicks(3);
                context.runOnClient(client->{
                    if(id.equals("progress-timers"))check(TimerHud.lastBounds().equals(nova.timerFeature().milestones().layout(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight())),"actual progress renderer reads shared-editor committed existing percent fields");
                    else{
                        var actual=nova.soundFeatures().lastPanel();var values=dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot());
                        var expected=dev.unknownnova.core.features.combined.HudRules.panel(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight(),actual.width(),actual.height(),Double.parseDouble(values.get("setting.sound-detector.x-percent").substring(2)),Double.parseDouble(values.get("setting.sound-detector.y-percent").substring(2)));
                        check(actual.equals(expected),"actual received-sound renderer reads shared-editor committed existing percent fields");
                    }
                });
                context.takeScreenshot("nova-unified-hud-"+id);context.clickScreenButton("Rückgängig");
                context.runOnClient(client->check(java.util.Arrays.equals(centered,nova.profileFeatures().snapshot()),"shared editor exact undo restores existing percent keys "+id));
                if(id.equals("progress-timers"))context.clickScreenButton("Anzeige: Progress Timers");
            }
            context.setScreen(()->new ProgressScreen.Preview(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.timerFeature()));
            byte[] beforeLegacy=context.computeOnClient(client->nova.profileFeatures().snapshot());
            context.runOnClient(client->{
                var preview=(ProgressScreen.Preview)client.gui.screen();var b=preview.previewBounds();
                var down=new net.minecraft.client.input.MouseButtonEvent(b.x()+8,b.y()+8,new net.minecraft.client.input.MouseButtonInfo(0,0));
                var end=new net.minecraft.client.input.MouseButtonEvent(-100,-100,new net.minecraft.client.input.MouseButtonInfo(0,0));
                check(preview.mouseClicked(down,false) && preview.mouseDragged(end,-100,-100),"live legacy progress drag uses separate preview geometry");
                check(java.util.Arrays.equals(beforeLegacy,nova.profileFeatures().snapshot()),"live legacy pending preview never leaks into serializable profile");
                nova.timerFeature().milestones().setXPercent(23d);nova.timerFeature().milestones().setYPercent(71d);
                preview.onClose();
                check(nova.timerFeature().milestones().xPercent()==23d && nova.timerFeature().milestones().yPercent()==71d,"live legacy cancel preserves newer external position values instead of stale rollback");
            });
            context.runOnClient(client->{
                check(nova.timerFeature().timers().running(0) && nova.timerFeature().timers().remainingMillis(0)>0 && nova.timerFeature().timers().remainingMillis(0)<=remaining,"six-card sample drawing never restarts or pauses timer");
                check(nova.soundFeatures().registered() && !nova.soundFeatures().hudObservations().isEmpty(),"layout editing preserves actual positional sound observation and listener ownership");
            });
            System.out.println("UNKNOWN_NOVA_UNIFIED_HUD_WORLD_PASS: explicit six-card selection, native progress/sound drag previews and release/undo, both actual live renderer positions, no pending profile writes, continued running timer/listener and sound data; representative sample sizes, not collision/scale/physical-input/pixel proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{
                modules().disable("progress-timers");
                for(String id:List.of("progress-timers","sound-detector"))for(String axis:List.of("x","y")){
                    String key=id.equals("sound-detector")?axis+"-percent":"hud-"+axis;
                    setting(id,key,Double.parseDouble(original.get("setting."+id+"."+key).substring(2)));
                }
            });
        }
    }
    private int[] privacyFrames(){return context.computeOnClient(client->new int[]{TimerHud.frames(),nova.viewFeatures().hudFrames(),nova.telemetryFeatures().frames("status-hud"),nova.telemetryFeatures().frames("tnt-timer"),nova.telemetryFeatures().frames("break-progress"),nova.soundFeatures().hudFrames()});}
    private void testPrivacy(PlaybackProbe probe){
        stage="privacy-real-fabric-layer-extraction-and-live-nova-data-isolation";
        context.setScreen(()->null);
        context.runOnClient(client->{
            for(String id:List.of("progress-timers","world-info","status-hud"))modules().enable(id);
            nova.timerFeature().start(0);client.gui.hud.getChat().addRecentChat("nova-privacy-fixture");
            client.gui.hud.getChat().addClientSystemMessage(Component.literal("Nova local privacy fixture"));
        });
        world.getServer().runCommand("tellraw @a {\"text\":\"Nova privacy server fixture\"}");
        world.getServer().runCommand("bossbar add unknown_nova:privacy {\"text\":\"Nova privacy fixture\"}");world.getServer().runCommand("bossbar set unknown_nova:privacy players @a");
        world.getServer().runCommand("title @a times 0 200 0");world.getServer().runCommand("title @a title {\"text\":\"Nova privacy fixture\"}");world.getServer().runCommand("title @a actionbar {\"text\":\"Nova privacy fixture\"}");
        playChest(probe);context.waitFor(client->TimerHud.lastBounds()!=null && nova.viewFeatures().infoBounds()!=null && !nova.telemetryFeatures().statusLines().isEmpty() && nova.soundFeatures().lastPanel()!=null);
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        long remaining=context.computeOnClient(client->nova.timerFeature().timers().remainingMillis(0));
        try{
            var surfaces=List.of(VisualModules.Surface.CHAT,VisualModules.Surface.BOSS_BARS,VisualModules.Surface.MESSAGES,VisualModules.Surface.NOVA);
            long[] hidden=context.computeOnClient(client->surfaces.stream().mapToLong(s->nova.visualFeatures().suppressed(s)).toArray());
            enable("hud-privacy");context.waitFor(client->{for(int i=0;i<surfaces.size();i++)if(nova.visualFeatures().suppressed(surfaces.get(i))<=hidden[i])return false;return true;});
            context.waitTicks(2);int[] frames=privacyFrames();context.waitTicks(5);
            check(java.util.Arrays.equals(frames,privacyFrames()),"privacy suppresses all six Nova HUD frame callbacks without disabling modules");
            int accepted=context.computeOnClient(client->nova.soundFeatures().accepted());playChest(probe);
            context.runOnClient(client->{
                check(nova.soundFeatures().accepted()>accepted && !nova.soundFeatures().hudObservations().isEmpty(),"hidden sound HUD still collects real vanilla playback without listener cancellation");
                check(nova.timerFeature().timers().running(0) && nova.timerFeature().timers().remainingMillis(0)>0 && nova.timerFeature().timers().remainingMillis(0)<=remaining,"HUD Privacy never pauses or restarts running countdown");
                check(!nova.viewFeatures().infoLines().isEmpty() && !nova.telemetryFeatures().statusLines().isEmpty(),"hidden Nova HUD snapshots remain available and tick normally");
                check(client.gui.hud.getChat().getRecentChat().contains("nova-privacy-fixture"),"privacy leaves actual local typed-chat history intact");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"privacy enable does not change stored settings favorites durations or live manual progress");
                for(String id:List.of("progress-timers","world-info","status-hud","sound-detector"))check(modules().state(id)==ModuleRegistry.State.ENABLED,"privacy preserves active module "+id);
            });
            context.takeScreenshot("nova-privacy-hidden-hud");
            set("hud-privacy","nova-hud",false);
            context.waitFor(client->TimerHud.frames()>frames[0] && nova.viewFeatures().hudFrames()>frames[1] && nova.telemetryFeatures().frames("status-hud")>frames[2] && nova.soundFeatures().hudFrames()>frames[5]);
            context.runOnClient(client->check(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED,"selective Nova display returns while vanilla chat remains selected for suppression"));
            long[] delegated=context.computeOnClient(client->surfaces.stream().mapToLong(s->nova.visualFeatures().delegated(s)).toArray());
            for(String id:List.of("chat","boss-bars","messages"))set("hud-privacy",id,false);
            context.waitFor(client->{for(int i=0;i<3;i++)if(nova.visualFeatures().delegated(surfaces.get(i))<=delegated[i])return false;return true;});
            context.runOnClient(client->check(client.gui.hud.getChat().getRecentChat().contains("nova-privacy-fixture"),"selective vanilla-layer delegation does not purge chat history"));
            for(String id:List.of("chat","boss-bars","messages","nova-hud"))set("hud-privacy",id,true);
            context.runOnClient(client->modules().disable("hud-privacy"));int resume=context.computeOnClient(client->TimerHud.frames());
            context.waitFor(client->TimerHud.frames()>resume && nova.soundFeatures().registered());
            System.out.println("UNKNOWN_NOVA_PRIVACY_WORLD_PASS: actual Fabric chat/boss/title/actionbar extraction gates and selective original delegation, all-Nova callback suppression/recovery, continued real sound events/running timer/status-world snapshots and typed-chat history; no data deletion, name/anonymity or physical/pixel/third-party coverage proof");
        }finally{
            context.runOnClient(client->{
                if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");
                for(String id:List.of("progress-timers","world-info","status-hud"))if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);
                for(String id:List.of("chat","boss-bars","messages","nova-hud"))setting("hud-privacy",id,true);
                client.gui.hud.getChat().getRecentChat().remove("nova-privacy-fixture");
            });
            world.getServer().runCommand("bossbar remove unknown_nova:privacy");world.getServer().runCommand("title @a clear");
        }
    }
    private void testAmethystExpansion(){
        stage="amethyst-growth-filters-extraction-and-stable-copy";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        try{
            set("amethyst-scanner","buds",true);
            context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().result().hits().stream().map(dev.unknownnova.core.features.combined.ObservationRules.Hit::kind).distinct().count()==5);
            context.waitFor(client->nova.observationFeatures().overlay().geometryCalls()>0 && nova.observationFeatures().overlay().lastVertices()==120);
            byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
            context.runOnClient(client->{
                var observer=nova.observationFeatures();check(observer.result().matches()==5,"actual scanner classifies budding, cluster and all three received bud stages");
                check(observer.markerLines().size()==60 && observer.markerLines().stream().map(dev.unknownnova.core.features.combined.AmethystMarkers.Line::color).distinct().count()==5,"five actual sample kinds produce bounded distinct-color unit-block geometry");
                check(observer.overlay().lastVertices()==120,"actual submit callback writes two vertices per each of twelve edges for five hits");
                check(observer.maxReads()<=128,"growth filters and rendering never exceed scanner tick-read budget");
            });
            context.setScreen(()->new ObservationScreen(null,nova.observationFeatures(),1));
            waypointField("Block-Funde filtern","Mittel");context.clickScreenButton("Kopieren");
            context.runOnClient(client->{
                check(client.keyboardHandler.getClipboard().equals("1 200 1"),"filtered copy captures the actual medium-bud coordinate, not original row index");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"observation query and displayed kind selection never serialize samples into profiles");
            });
            testObservedWaypoint(new dev.unknownnova.core.features.combined.WaypointBook.Draft("Amethyst","minecraft:overworld",1,200,1),false);
            context.waitFor(client->nova.observationFeatures().result()!=null);context.waitTicks(2);
            waypointField("Block-Funde filtern","no-match");
            context.runOnClient(client->check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).noneMatch(b->b.getMessage().getString().equals("Kopieren")),"native amethyst query hides unmatched copy targets"));
            waypointField("Block-Funde filtern","");context.clickScreenButton("Art: alle");
            context.runOnClient(client->check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Kopieren")).count()==1,"budding-only view exposes one stable matching result"));
            context.clickScreenButton("Art: knospend");context.clickScreenButton("Kopieren");
            context.runOnClient(client->{
                check(client.keyboardHandler.getClipboard().equals("-1 200 0"),"cluster view action captures actual cluster rather than moving index");
                var stale=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Kopieren")).findFirst().orElseThrow();
                var staleWaypoint=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Wegpunkt …")).findFirst().orElseThrow();
                var sourceScreen=client.gui.screen();modules().disable("amethyst-scanner");client.keyboardHandler.setClipboard("CI scan stale sentinel");
                staleWaypoint.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(staleWaypoint.getX()+2,staleWaypoint.getY()+2,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                check(client.gui.screen()==sourceScreen,"stale amethyst waypoint widget rejects cleared/replaced scan instead of rebinding a row");
                stale.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(stale.getX()+2,stale.getY()+2,new net.minecraft.client.input.MouseButtonInfo(0,0)),false);
                check(client.keyboardHandler.getClipboard().equals("CI scan stale sentinel"),"stale amethyst widget refuses cleared/replaced result, not a different row");
                check(nova.observationFeatures().markerLines().isEmpty(),"disable invalidates extracted marker generation and clears primitives");
                modules().enable("amethyst-scanner");
            });
            context.setScreen(()->null);context.waitFor(client->nova.observationFeatures().result()!=null);
            set("amethyst-scanner","outlines",false);context.waitTicks(3);
            int frames=context.computeOnClient(client->nova.observationFeatures().overlay().submittedFrames());context.waitTicks(3);
            check(context.computeOnClient(client->nova.observationFeatures().overlay().submittedFrames())==frames,"outline opt-out stops new submissions without stopping scanner");
            context.runOnClient(client->check(nova.observationFeatures().result()!=null && !nova.observationFeatures().result().hits().isEmpty(),"outline toggle preserves sampled coordinate list"));
            set("amethyst-scanner","outlines",true);final int resumed=frames;context.waitFor(client->nova.observationFeatures().overlay().submittedFrames()>resumed);
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);
            frames=context.computeOnClient(client->nova.observationFeatures().overlay().submittedFrames());context.waitTicks(3);
            check(context.computeOnClient(client->nova.observationFeatures().overlay().submittedFrames())==frames,"amethyst world markers respect F1 without changing block data");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.takeScreenshot("nova-amethyst-depth-tested-growth-outlines");
            set("amethyst-scanner","budding",false);set("amethyst-scanner","clusters",false);
            context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().result().matches()==3);
            context.runOnClient(client->check(nova.observationFeatures().result().hits().stream().noneMatch(hit->hit.budding() || hit.kind()==dev.unknownnova.core.features.combined.ObservationRules.Kind.CLUSTER),"adapter kind changes restart scan and exclude previously selected block families"));
            set("amethyst-scanner","buds",false);context.waitTicks(2);
            int reads=context.computeOnClient(client->nova.observationFeatures().reads());context.waitTicks(3);
            check(context.computeOnClient(client->nova.observationFeatures().reads())==reads,"all scan kinds disabled performs zero further block samples");
            context.runOnClient(client->check(nova.observationFeatures().result()==null && nova.observationFeatures().markerLines().isEmpty(),"all kinds off clears result and render generation"));
            System.out.println("UNKNOWN_NOVA_AMETHYST_EXPANSION_WORLD_PASS: real five block kinds, filter/search/stable captured clipboard actions and stale rejection, actual immutable line submit/vertex bounds, independent outline opt-out and F1, selector restart/zero-read empty selection; no through-wall/pixel/geode/server acceptance");
        }finally{
            context.runOnClient(client->client.keyboardHandler.setClipboard(clipboard));
            set("amethyst-scanner","budding",true);set("amethyst-scanner","clusters",true);set("amethyst-scanner","buds",false);set("amethyst-scanner","outlines",true);context.setScreen(()->null);
        }
    }
    private int countBlockRowActions(){
        int total=0;
        for(int page=0;page<32;page++){
            total+=context.computeOnClient(client->(int)client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Wegpunkt …")).count());
            boolean next=context.computeOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).anyMatch(b->b.active && b.getMessage().getString().equals(">")));
            if(!next)return total;context.clickScreenButton(">");
        }
        throw new AssertionError("Block result pagination unbounded");
    }
    private void testBlockEsp(){
        stage="combined-block-esp-families-budget-filters-and-observed-waypoint";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        String[][] blocks={
            {"2 200 0","chest"},{"-2 200 0","trapped_chest"},{"0 200 2","ender_chest"},{"2 200 1","barrel"},
            {"-2 200 1","red_shulker_box"},{"2 200 -1","shulker_box"},{"-2 200 -1","hopper"},
            {"1 200 2","diamond_ore"},{"-1 200 2","deepslate_diamond_ore"},{"2 200 2","emerald_ore"},{"-2 200 2","deepslate_emerald_ore"},
            {"1 200 -2","ancient_debris"},{"-1 200 -2","spawner{SpawnCount:0s,Delay:32767s}"}
        };
        try{
            context.runOnClient(client->{
                var definition=modules().definitions().stream().filter(d->d.id().equals("amethyst-scanner")).findFirst().orElseThrow();
                for(String key:List.of("storage","ores","spawners"))check(definition.settings().stream().filter(f->f.id().equals(key)).noneMatch(f->(Boolean)f.value()),"new block family default off: "+key);
                check(modules().definitions().stream().noneMatch(d->d.id().equals("block-esp")),"Block ESP merged into original scanner identity, not parallel registry/event paths");
            });
            for(var block:blocks)world.getServer().runCommand("setblock "+block[0]+" minecraft:"+block[1]);
            context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(-1,200,-2)).is(net.minecraft.world.level.block.Blocks.SPAWNER));
            set("amethyst-scanner","radius",3);
            context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().result().radius()==3);
            context.runOnClient(client->check(nova.observationFeatures().result().matches()==2 && nova.observationFeatures().result().hits().stream().allMatch(h->h.kind().amethyst()),"default scanner ignores actual storage/ore/spawner fixtures until explicitly selected"));
            set("amethyst-scanner","buds",true);for(String key:List.of("storage","ores","spawners"))set("amethyst-scanner",key,true);
            context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().result().matches()==18);
            context.waitFor(client->nova.observationFeatures().overlay().lastVertices()==432);
            context.runOnClient(client->{
                var observer=nova.observationFeatures();var result=observer.result();
                check(result.hits().stream().map(dev.unknownnova.core.features.combined.ObservationRules.Hit::kind).distinct().count()==14,"actual fourteen block kinds include all old Amethyst and selected storage/ore/spawner families");
                check(result.checked()+result.unavailable()==343 && observer.maxReads()<=128,"all block families use one cube and one shared 128-position tick budget");
                check(result.hits().stream().filter(h->h.kind()==dev.unknownnova.core.features.combined.ObservationRules.Kind.CHEST).count()==2,"normal and trapped chests share explicit storage kind");
                check(result.hits().stream().filter(h->h.kind()==dev.unknownnova.core.features.combined.ObservationRules.Kind.SHULKER).count()==2,"colored and uncolored shulkers classified by existing block type, no inventory reads");
                check(result.hits().stream().filter(h->h.kind()==dev.unknownnova.core.features.combined.ObservationRules.Kind.DIAMOND).count()==2 && result.hits().stream().filter(h->h.kind()==dev.unknownnova.core.features.combined.ObservationRules.Kind.EMERALD).count()==2,"deepslate and regular ore variants share their semantic kinds");
                check(observer.markerLines().size()==216 && observer.overlay().lastVertices()==432,"actual shared depth-tested submit emits only twelve edges per retained block, not one renderer per family");
            });
            context.setScreen(()->new ObservationScreen(null,nova.observationFeatures(),1));
            waypointField("Block-Funde filtern","Antiker");context.clickScreenButton("Kopieren");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().equals("1 200 -2"),"filtered non-Amethyst block copies exact captured coordinate"));
            testObservedWaypoint(new dev.unknownnova.core.features.combined.WaypointBook.Draft("Antiker Schrott","minecraft:overworld",1,200,-2),false,"BLOCK");
            context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().result().matches()==18);context.waitTicks(2);
            waypointField("Block-Funde filtern","");
            context.clickScreenButton("Art: alle");check(countBlockRowActions()==1,"budding view excludes all extra block families");
            context.clickScreenButton("Art: knospend");check(countBlockRowActions()==1,"cluster view excludes storage and ores");
            context.clickScreenButton("Art: Cluster");check(countBlockRowActions()==3,"bud view contains only three growth stages, never new block kinds");
            context.clickScreenButton("Art: Knospen");check(countBlockRowActions()==7,"paged storage view exposes seven actual chest/barrel/shulker/hopper samples");
            context.clickScreenButton("Art: Lager");check(countBlockRowActions()==5,"paged ore view exposes regular/deepslate variants and ancient debris");
            context.clickScreenButton("Art: Erze");check(countBlockRowActions()==1,"spawner view contains only received spawner block, no spawn/NBT inference");
            context.clickScreenButton("Art: Spawner");check(countBlockRowActions()==18,"all view restores shared bounded result without rescanning per family");
            context.setScreen(()->null);
            for(String key:List.of("budding","clusters","buds","storage","ores","spawners"))set("amethyst-scanner",key,false);
            context.waitTicks(2);int reads=context.computeOnClient(client->nova.observationFeatures().reads());context.waitTicks(3);
            context.runOnClient(client->check(nova.observationFeatures().reads()==reads && nova.observationFeatures().result()==null && nova.observationFeatures().markerLines().isEmpty(),"all six families off performs zero reads and clears shared result/marker generation"));
            world.getServer().runOnServer(server->{
                check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(1,200,-2)).is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS),"actual scan/list/waypoint operations never mine or mutate ore on server");
                check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(2,200,0)).is(net.minecraft.world.level.block.Blocks.CHEST),"actual scanner never opens/mutates a received container");
            });
            System.out.println("UNKNOWN_NOVA_BLOCK_ESP_WORLD_PASS: actual fourteen kinds/eighteen blocks with default-off storage/ores/spawner families, shared128 reads/nearest32/one marker submit, deepslate/trapped/colored variants, seven native filtered and paginated views, non-Amethyst stable copy and confirmed captured waypoint, all-families-off zero reads; no through-wall pixel/hidden server data/container contents/spawner identity/base claims");
        }finally{
            context.setScreen(()->null);
            for(var block:blocks)world.getServer().runCommand("setblock "+block[0]+" minecraft:air");
            for(String key:List.of("storage","ores","spawners","buds"))set("amethyst-scanner",key,false);
            set("amethyst-scanner","budding",true);set("amethyst-scanner","clusters",true);set("amethyst-scanner","radius",2);
            context.runOnClient(client->{check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"restored block family controls leave no samples/source data in profile bytes");client.keyboardHandler.setClipboard(clipboard);});
        }
    }
    private void toolAttack(){context.getInput().holdKey(options->options.keyAttack);context.waitFor(client->client.player.getInventory().getSelectedSlot()==3);}
    private void toolRelease(int selected){
        context.getInput().releaseKey(options->options.keyAttack);
        // The selected slot may ALREADY equal this manual/no-restore value. Do not
        // re-press in the same tick: the client must actually observe release.
        context.waitTicks(2);context.waitFor(client->client.player.getInventory().getSelectedSlot()==selected);
    }
    private void testUtilityTools(){
        stage="auto-tool-real-hotbar-lease-and-manual-priority";
        world.getServer().runCommand("setblock 0 201 2 minecraft:obsidian");
        world.getServer().runCommand("tp @a 0.5 200 0.5 0 0");
        world.getServer().runOnServer(server->{
            var player=server.getPlayerList().getPlayers().getFirst();var inv=player.getInventory();
            for(int slot=0;slot<9;slot++)inv.setItem(slot,ItemStack.EMPTY);
            inv.setItem(0,new ItemStack(Items.BLAZE_ROD));inv.setItem(1,new ItemStack(Items.IRON_PICKAXE));
            var worn=new ItemStack(Items.NETHERITE_PICKAXE);worn.setDamageValue(worn.getMaxDamage()-1);inv.setItem(2,worn);
            inv.setItem(3,new ItemStack(Items.DIAMOND_PICKAXE));inv.setItem(4,new ItemStack(Items.BLAZE_ROD));player.inventoryMenu.broadcastChanges();
        });
        context.waitFor(client->client.player.getInventory().getItem(3).is(Items.DIAMOND_PICKAXE) && client.player.getInventory().getItem(2).getDamageValue()>100);
        context.runOnClient(client->{client.player.getInventory().setSelectedSlot(0);client.player.setYRot(0);client.player.setXRot(0);});
        context.waitFor(client->client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(new net.minecraft.core.BlockPos(0,201,2)));
        int initial=context.computeOnClient(client->nova.utilityFeatures().toolSwitches());
        try{
            enable("auto-tool");toolAttack();context.waitTicks(2);
            context.runOnClient(client->check(nova.utilityFeatures().toolSwitches()==initial+1 && client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE),"actual held attack selects correct viable hotbar tool, skips wrong-tier iron and near-broken faster netherite"));
            world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().getInventory().getSelectedSlot()==3,"vanilla selected-item synchronization reaches authoritative server without custom packet"));
            toolRelease(0);
            context.runOnClient(client->check(nova.utilityFeatures().toolRestores()>0,"actual release restores original slot when still owned"));
            set("auto-tool","switch-back",false);toolAttack();toolRelease(3);
            context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==3,"explicit no-restore retains automatically chosen tool"));
            set("auto-tool","switch-back",true);context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));
            toolAttack();context.runOnClient(client->client.player.getInventory().setSelectedSlot(4));context.waitTicks(3);
            context.runOnClient(client->{check(client.player.getInventory().getSelectedSlot()==4,"manual hotbar selection wins during held attack");client.player.setYRot(180);});context.waitTicks(3);
            context.runOnClient(client->client.player.setYRot(0));context.waitTicks(3);
            context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==4,"manual yield survives temporary missed target until actual attack release"));
            toolRelease(4);toolAttack();toolRelease(4);
            context.runOnClient(client->client.player.getInventory().setSelectedSlot(0));toolAttack();
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));context.waitFor(client->client.player.getInventory().getSelectedSlot()==0);
            context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"nonpausing Nova GUI cancels tool lease and restores owned slot"));
            context.getInput().releaseKey(options->options.keyAttack);context.setScreen(()->null);
            toolAttack();context.runOnClient(client->{modules().disable("auto-tool");check(client.player.getInventory().getSelectedSlot()==0,"explicit disable restores only current owned selection");});
            world.getServer().runOnServer(server->check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN),"tool selection never directly mines or rewrites authoritative block"));
            System.out.println("UNKNOWN_NOVA_TOOL_LEASE_WORLD_PASS: actual held attack and vanilla server-selected item, correct-tier/durability selection, release/no-restore, manual priority across miss, GUI and disable cleanup; not efficiency/enchanted speed/external-server/physical input acceptance");
        }finally{
            context.getInput().releaseKey(options->options.keyAttack);context.setScreen(()->null);
            context.runOnClient(client->{if(modules().state("auto-tool")==ModuleRegistry.State.ENABLED)modules().disable("auto-tool");});set("auto-tool","switch-back",true);
        }
    }
    private void holdToolSlot(int slot){context.getInput().holdKey(options->options.keyAttack);context.waitFor(client->client.player.getInventory().getSelectedSlot()==slot);}
    private void testAutoToolUnion(){
        stage="auto-tool-donor-selection-and-pre-action-protection";
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        world.getServer().runCommand("setblock 0 201 2 minecraft:obsidian");world.getServer().runCommand("tp @a 0.5 200 0.5 0 0");
        world.getServer().runOnServer(server->{
            var player=server.getPlayerList().getPlayers().getFirst();var inv=player.getInventory();var ench=server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
            inv.setItem(0,new ItemStack(Items.BLAZE_ROD));
            var fortune=new ItemStack(Items.DIAMOND_PICKAXE);fortune.enchant(ench.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FORTUNE),3);inv.setItem(1,fortune);
            var silk=new ItemStack(Items.DIAMOND_PICKAXE);silk.enchant(ench.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),1);inv.setItem(2,silk);
            var fast=new ItemStack(Items.DIAMOND_PICKAXE);fast.enchant(ench.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY),1);inv.setItem(3,fast);
            var worn=new ItemStack(Items.NETHERITE_PICKAXE);worn.enchant(ench.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY),5);worn.setDamageValue(worn.getMaxDamage()-1);inv.setItem(4,worn);
            inv.setItem(5,new ItemStack(Items.DIAMOND_PICKAXE));inv.setItem(6,new ItemStack(Items.IRON_PICKAXE));inv.setItem(7,new ItemStack(Items.SHEARS));inv.setItem(8,new ItemStack(Items.STICK));player.inventoryMenu.broadcastChanges();
        });
        context.waitFor(client->client.player.getInventory().getItem(1).getEnchantments().size()>0 && client.player.getInventory().getItem(4).is(Items.NETHERITE_PICKAXE));
        context.runOnClient(client->{client.player.getInventory().setSelectedSlot(0);client.player.setYRot(0);client.player.setXRot(0);});
        context.waitFor(client->client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(new net.minecraft.core.BlockPos(0,201,2)));
        try{
            set("auto-tool","selection-mode",1);set("auto-tool","anti-break",true);set("auto-tool","switch-back-delay",0);enable("auto-tool");
            holdToolSlot(1);context.runOnClient(client->check(client.player.getMainHandItem().getEnchantments().size()>0,"Meteor Fortune preference selects real received Fortune tool over equal-speed alternatives"));toolRelease(0);
            set("auto-tool","enchant-preference",2);holdToolSlot(2);toolRelease(0);
            set("auto-tool","enchant-preference",0);holdToolSlot(3);toolRelease(0);
            set("auto-tool","selection-mode",2);holdToolSlot(3);toolRelease(0);
            set("auto-tool","ignore-durability",true);set("auto-tool","anti-break",false);holdToolSlot(4);toolRelease(0);
            set("auto-tool","ignore-durability",false);set("auto-tool","anti-break",true);
            set("auto-tool","item-list-mode",1);set("auto-tool","item-list","minecraft:iron_pickaxe");holdToolSlot(6);toolRelease(0);
            set("auto-tool","item-list-mode",0);set("auto-tool","item-list","minecraft:diamond_pickaxe");holdToolSlot(6);toolRelease(0);
            set("auto-tool","item-list","");set("auto-tool","block-list","minecraft:obsidian");
            context.getInput().holdKey(options->options.keyAttack);context.waitTicks(3);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"block blacklist leaves manual hotbar unchanged"));toolRelease(0);set("auto-tool","block-list","");
            set("auto-tool","block-list-mode",1);set("auto-tool","block-list","minecraft:stone");context.getInput().holdKey(options->options.keyAttack);context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"block whitelist excludes nonmatching target without inventing a selection"));toolRelease(0);
            set("auto-tool","block-list","minecraft:obsidian");holdToolSlot(3);toolRelease(0);set("auto-tool","block-list-mode",0);set("auto-tool","block-list","");
            set("auto-tool","silk-handler",true);set("auto-tool","silk-blocks","minecraft:obsidian");holdToolSlot(2);toolRelease(0);
            set("auto-tool","silk-list-mode",0);holdToolSlot(3);toolRelease(0);set("auto-tool","silk-handler",false);
            set("auto-tool","selection-mode",3);set("auto-tool","static-slot",9);holdToolSlot(8);toolRelease(0);
            set("auto-tool","selection-mode",2);set("auto-tool","switch-delay",10);set("auto-tool","switch-back-delay",5);
            context.getInput().holdKey(options->options.keyAttack);context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"per-block delay is not consumed by repeated tick/break-hook calls"));context.waitFor(client->client.player.getInventory().getSelectedSlot()==3);
            context.getInput().releaseKey(options->options.keyAttack);context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==3,"quiet return cooldown retains owned tool before its deadline"));context.waitFor(client->client.player.getInventory().getSelectedSlot()==0);
            set("auto-tool","switch-delay",0);set("auto-tool","switch-back-delay",10);holdToolSlot(3);context.getInput().releaseKey(options->options.keyAttack);context.runOnClient(client->client.player.getInventory().setSelectedSlot(8));context.waitTicks(12);
            context.runOnClient(client->{check(client.player.getInventory().getSelectedSlot()==8,"manual selection during return cooldown prevents stale restoration");client.player.getInventory().setSelectedSlot(0);});set("auto-tool","switch-back-delay",0);
            set("auto-tool","require-sneaking",true);context.getInput().holdKey(options->options.keyAttack);context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"require-sneaking gate blocks unrequested selection"));context.getInput().holdKey(options->options.keyShift);context.waitFor(client->client.player.getInventory().getSelectedSlot()==3);toolRelease(0);context.getInput().releaseKey(options->options.keyShift);set("auto-tool","require-sneaking",false);
            set("auto-tool","not-during-combat",true);world.getServer().runCommand("damage @a[limit=1] 1 minecraft:generic");context.waitFor(client->client.player.hurtTime>0);context.getInput().holdKey(options->options.keyAttack);context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0,"real received hurt state starts combat pause without a fabricated combat flag"));toolRelease(0);set("auto-tool","not-during-combat",false);
            world.getServer().runCommand("setblock 0 201 2 minecraft:ender_chest");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.ENDER_CHEST));set("auto-tool","selection-mode",1);holdToolSlot(2);toolRelease(0);
            world.getServer().runCommand("setblock 0 201 2 minecraft:diamond_ore");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.DIAMOND_ORE));set("auto-tool","fortune-ores-crops",true);holdToolSlot(1);toolRelease(0);
            world.getServer().runCommand("setblock 0 201 2 minecraft:ancient_debris");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS));holdToolSlot(3);toolRelease(0);
            world.getServer().runCommand("setblock 0 201 2 minecraft:obsidian");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN));set("auto-tool","selection-mode",3);set("auto-tool","static-slot",5);
            holdToolSlot(4);int blocked=context.computeOnClient(client->nova.utilityFeatures().toolBlocks());
            context.runOnClient(client->{var pos=new net.minecraft.core.BlockPos(0,201,2);check(!client.gameMode.startDestroyBlock(pos,net.minecraft.core.Direction.NORTH),"actual first-hit hook rejects protected worn tool");check(!client.gameMode.continueDestroyBlock(pos,net.minecraft.core.Direction.NORTH),"actual continued-mining hook rejects protected worn tool");check(client.options.keyAttack.isDown(),"anti-break never forges a released attack binding");check(nova.utilityFeatures().toolBlocks()>=blocked+2,"both required pre-action hooks actually executed");});toolRelease(0);
            world.getServer().runOnServer(server->{var player=server.getPlayerList().getPlayers().getFirst();check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN),"authoritative block unchanged after denied mining");var worn=player.getInventory().getItem(4);check(worn.is(Items.NETHERITE_PICKAXE)&&worn.getDamageValue()==worn.getMaxDamage()-1,"authoritative protected tool retained with exact damage");});
            System.out.println("UNKNOWN_NOVA_AUTOTOOL_UNION_WORLD_PASS: actual received enchanted tools, Meteor preferences and silk/Fortune gates, LiquidBounce enchanted speed/durability/static slot, item/block/silk filters, per-block delay and quiet return/manual priority, sneak/received-hurt gates and both actual pre-action protection hooks; no inventory/silent-hotbar/near-bed/external-server claim");
        }finally{
            context.getInput().releaseKey(options->options.keyAttack);context.getInput().releaseKey(options->options.keyShift);context.runOnClient(client->{modules().disable("auto-tool");nova.profileFeatures().apply(profile);client.player.getInventory().setSelectedSlot(0);});
        }
    }
    private void awaitToolInventory(java.util.function.Predicate<net.minecraft.world.entity.player.Inventory> expected,String message){
        var matched=new java.util.concurrent.atomic.AtomicBoolean();var details=new java.util.concurrent.atomic.AtomicReference<String>();
        for(int tick=0;tick<40;tick++){
            world.getServer().runOnServer(server->{var inv=server.getPlayerList().getPlayers().getFirst().getInventory();matched.set(expected.test(inv));details.set("0="+inv.getItem(0)+" 8="+inv.getItem(8)+" 9="+inv.getItem(9)+" 10="+inv.getItem(10));});
            if(matched.get())break;context.waitTicks(1);
        }
        check(matched.get(),message+"; authoritative observed "+details.get());
    }
    private void inventoryToolFixture(boolean fullHotbar){
        context.getInput().releaseKey(options->options.keyAttack);
        context.runOnClient(client->{if(modules().state("auto-tool")==ModuleRegistry.State.ENABLED)modules().disable("auto-tool");client.player.getInventory().setSelectedSlot(0);client.player.setYRot(0);client.player.setXRot(0);});
        world.getServer().runCommand("setblock 0 201 2 minecraft:obsidian");world.getServer().runCommand("tp @a 0.5 200 0.5 0 0");
        world.getServer().runOnServer(server->{
            var player=server.getPlayerList().getPlayers().getFirst();var inv=player.getInventory();
            for(int i=0;i<36;i++)inv.setItem(i,ItemStack.EMPTY);
            inv.setItem(0,new ItemStack(Items.BLAZE_ROD));for(int i=1;i<(fullHotbar?9:8);i++)inv.setItem(i,new ItemStack(Items.STICK,i+1));
            inv.setItem(9,new ItemStack(Items.DIAMOND_PICKAXE));inv.setItem(10,new ItemStack(Items.DIAMOND_AXE));player.inventoryMenu.broadcastChanges();
        });
        context.waitFor(client->client.player.getInventory().getItem(9).is(Items.DIAMOND_PICKAXE) && client.player.getInventory().getItem(10).is(Items.DIAMOND_AXE) && client.player.getInventory().getItem(8).isEmpty()!=fullHotbar);
        context.waitFor(client->client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(new net.minecraft.core.BlockPos(0,201,2)));
    }
    private void testAutoToolInventory(){
        stage="auto-tool-full-inventory-anchors-constraints-and-near-bed";
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        try{
            inventoryToolFixture(false);set("auto-tool","selection-mode",2);set("auto-tool","switch-back-delay",8);
            for(String key:List.of("inventory-start-min-ms","inventory-start-max-ms","inventory-click-min-ms","inventory-click-max-ms"))set("auto-tool",key,0);
            int initial=context.computeOnClient(client->nova.utilityFeatures().toolInventoryAttempts());
            enable("auto-tool");context.getInput().holdKey(options->options.keyAttack);context.waitTicks(3);
            context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==initial && client.player.getInventory().getSelectedSlot()==0,"default-off inventory consideration cannot borrow a main-inventory tool"));
            set("auto-tool","inventory-not-breaking",true);set("auto-tool","consider-inventory",true);context.waitTicks(3);
            context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==initial,"NotBreaking really prevents SWAP while the actual mining key is held"));
            context.getInput().holdKey(options->options.keyUp);set("auto-tool","inventory-no-movement",true);set("auto-tool","inventory-not-breaking",false);context.waitTicks(2);
            context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==initial,"NoMovement suppresses borrowed-tool SWAP during real forward input"));
            set("auto-tool","inventory-not-breaking",true);context.getInput().releaseKey(options->options.keyUp);world.getServer().runCommand("tp @a 0.5 200 0.5 0 0");context.waitTicks(2);set("auto-tool","inventory-no-movement",false);set("auto-tool","inventory-not-breaking",false);
            context.waitFor(client->client.player.getInventory().getSelectedSlot()==8 && client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE));
            context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==initial+1 && client.player.getInventory().getItem(9).isEmpty(),"one real SWAP borrows the best tool into the first empty hotbar anchor"));
            awaitToolInventory(inv->inv.getItem(8).is(Items.DIAMOND_PICKAXE)&&inv.getItem(9).isEmpty(),"authoritative server receives the first tool SWAP without fabricated stacks");
            world.getServer().runCommand("setblock 0 201 2 minecraft:oak_log");
            context.waitFor(client->client.player.getInventory().getItem(8).is(Items.DIAMOND_AXE));context.getInput().releaseKey(options->options.keyAttack);
            context.waitTicks(2);context.runOnClient(client->check(client.player.getInventory().getItem(8).is(Items.DIAMOND_AXE),"quiet restoration delay keeps the second borrowed tool before its deadline"));
            context.waitFor(client->client.player.getInventory().getItem(8).isEmpty());
            awaitToolInventory(inv->{int picks=0,axes=0;for(int i=0;i<36;i++){if(inv.getItem(i).is(Items.DIAMOND_PICKAXE))picks+=inv.getItem(i).getCount();if(inv.getItem(i).is(Items.DIAMOND_AXE))axes+=inv.getItem(i).getCount();}return inv.getItem(8).isEmpty()&&inv.getItem(9).is(Items.DIAMOND_AXE)&&inv.getItem(10).is(Items.DIAMOND_PICKAXE)&&picks==1&&axes==1;},"first restore anchor survives chained tool switches; server multiset conserved without pretending all source slots return");
            inventoryToolFixture(true);enable("auto-tool");context.getInput().holdKey(options->options.keyAttack);context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE));
            context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==0&&client.player.getInventory().getItem(9).is(Items.BLAZE_ROD),"full hotbar borrows into the selected anchor and preserves its occupied original"));
            context.getInput().releaseKey(options->options.keyAttack);context.waitFor(client->client.player.getInventory().getItem(0).is(Items.BLAZE_ROD));
            awaitToolInventory(inv->inv.getItem(0).is(Items.BLAZE_ROD)&&inv.getItem(9).is(Items.DIAMOND_PICKAXE),"occupied-anchor original is independently restored on the server");
            inventoryToolFixture(false);set("auto-tool","require-near-bed",true);set("auto-tool","bed-distance",3d);enable("auto-tool");int bedStart=context.computeOnClient(client->nova.utilityFeatures().toolInventoryAttempts());context.getInput().holdKey(options->options.keyAttack);context.waitTicks(3);
            context.runOnClient(client->{check(nova.utilityFeatures().toolInventoryAttempts()==bedStart,"no nearby bed means no inventory action");int reads=nova.utilityFeatures().toolBedReads();for(int i=0;i<1000;i++)NovaRendering.protectMining(new net.minecraft.core.BlockPos(0,201,2));check(nova.utilityFeatures().toolBedReads()==reads,"repeated actual mining bridges cannot multiply the per-tick bed-search budget");});
            world.getServer().runOnServer(server->{var level=server.overworld();net.minecraft.world.level.block.Block bed=null;for(var block:net.minecraft.core.registries.BuiltInRegistries.BLOCK)if(block instanceof net.minecraft.world.level.block.BedBlock){bed=block;break;}check(bed!=null,"actual target registry contains a bed block");var state=bed.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING,net.minecraft.core.Direction.EAST);level.setBlock(new net.minecraft.core.BlockPos(1,200,1),state.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.FOOT),2);level.setBlock(new net.minecraft.core.BlockPos(2,200,1),state.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD),2);});
            context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE));context.getInput().releaseKey(options->options.keyAttack);context.waitFor(client->client.player.getInventory().getItem(8).isEmpty());
            world.getServer().runCommand("setblock 1 200 1 minecraft:air");world.getServer().runCommand("setblock 2 200 1 minecraft:air");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(1,200,1)).isAir()&&client.level.getBlockState(new net.minecraft.core.BlockPos(2,200,1)).isAir());
            int afterBed=context.computeOnClient(client->nova.utilityFeatures().toolInventoryAttempts());context.getInput().holdKey(options->options.keyAttack);context.waitTicks(3);context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==afterBed,"removed bed invalidates cached eligibility before any new borrow"));
            inventoryToolFixture(false);set("auto-tool","require-near-bed",false);enable("auto-tool");context.getInput().holdKey(options->options.keyAttack);context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE));
            context.runOnClient(client->client.player.getInventory().setSelectedSlot(1));context.getInput().releaseKey(options->options.keyAttack);int manual=context.computeOnClient(client->nova.utilityFeatures().toolInventoryAttempts());context.waitTicks(12);
            context.runOnClient(client->check(client.player.getInventory().getSelectedSlot()==1&&client.player.getInventory().getItem(8).is(Items.DIAMOND_PICKAXE)&&nova.utilityFeatures().toolInventoryAttempts()==manual,"manual selection abandons borrowed-slot ownership, not a deferred overwrite"));
            inventoryToolFixture(false);enable("auto-tool");context.getInput().holdKey(options->options.keyAttack);context.waitFor(client->client.player.getMainHandItem().is(Items.DIAMOND_PICKAXE));
            world.getServer().runOnServer(server->{var player=server.getPlayerList().getPlayers().getFirst();player.getInventory().setItem(9,new ItemStack(Items.EMERALD,7));player.inventoryMenu.broadcastChanges();});context.waitFor(client->client.player.getInventory().getItem(9).is(Items.EMERALD));context.getInput().releaseKey(options->options.keyAttack);context.waitTicks(12);
            world.getServer().runOnServer(server->{var inv=server.getPlayerList().getPlayers().getFirst().getInventory();check(inv.getItem(9).is(Items.EMERALD)&&inv.getItem(9).getCount()==7&&inv.getItem(8).is(Items.DIAMOND_PICKAXE),"external source replacement cancels restore and preserves exact authoritative unrelated item count");});
            inventoryToolFixture(false);set("auto-tool","inventory-start-min-ms",1000);set("auto-tool","inventory-start-max-ms",1000);enable("auto-tool");int pending=context.computeOnClient(client->nova.utilityFeatures().toolInventoryAttempts());context.getInput().holdKey(options->options.keyAttack);context.waitTicks(2);context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));context.getInput().releaseKey(options->options.keyAttack);context.waitTicks(25);
            context.runOnClient(client->check(nova.utilityFeatures().toolInventoryAttempts()==pending&&client.player.getInventory().getItem(9).is(Items.DIAMOND_PICKAXE),"real GUI cancels a warmed inventory request; no delayed SWAP after its original deadline"));
            System.out.println("UNKNOWN_NOVA_AUTOTOOL_INVENTORY_WORLD_PASS: actual main-inventory candidates, empty/occupied fixed anchor, chained first-anchor restoration and authoritative conservation, vanilla SWAP/shared coordinator, real no-movement/not-breaking constraints, bounded loaded-bed discovery/removal, manual selection/source replacement/GUI cancellation; visible hotbar, no silent mode/InfinityMiner/full donor constraints claim");
        }finally{
            context.getInput().releaseKey(options->options.keyAttack);context.getInput().releaseKey(options->options.keyUp);context.setScreen(()->null);context.runOnClient(client->{modules().disable("auto-tool");nova.profileFeatures().apply(profile);client.player.getInventory().setSelectedSlot(0);});
        }
    }
    private void testRespawnHistoryTools(){
        stage="six-respawn-history-tools-real-attempts";var history=nova.utilityFeatures().respawns();
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        var points=context.computeOnClient(client->nova.waypointFeatures().book().points());var selected=context.computeOnClient(client->nova.waypointFeatures().book().selected());
        long bookRevision=context.computeOnClient(client->nova.waypointFeatures().book().revision());int requests=context.computeOnClient(client->nova.utilityFeatures().respawnRequests());
        var attempts=context.computeOnClient(client->history.entries());check(attempts.size()==3,"six tools consume three retained real gated attempts, no fabricated model observations");
        waypointField("Respawn-Verlauf filtern","TÓD OVERWORLD 200");
        context.runOnClient(client->check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().equals(attempts),"normalized multiword name/dimension/block search over real death snapshots"));
        context.clickScreenButton("Todpunkt: alle");context.runOnClient(client->check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().equals(java.util.List.of(attempts.getLast())),"outcome filter OFF describes disabled automatic waypoint, not failed respawn"));
        context.clickScreenButton("Todpunkt: aus");context.runOnClient(client->check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().equals(java.util.List.of(attempts.get(1))),"outcome CREATED matches real opted-in point append"));
        context.clickScreenButton("Todpunkt: angelegt");context.runOnClient(client->check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().equals(java.util.List.of(attempts.getFirst())),"outcome UNAVAILABLE matches real full-book skipped append"));
        context.clickScreenButton("Todpunkt: fehlt");context.runOnClient(client->check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().isEmpty(),"missing-position view never treats known coordinates as unavailable"));context.clickScreenButton("Position: fehlt");
        waypointField("Respawn-Verlauf filtern","#"+attempts.getFirst().id());context.clickScreenButton("Details");
        var details=context.computeOnClient(client->{var screen=(ValueReviewScreen)client.gui.screen();check(screen.capturedLines().contains("Lokaler Versuch #"+attempts.getFirst().id()) && screen.capturedLines().contains("Dimension: minecraft:overworld") && screen.capturedLines().contains("Blockposition: 0 / 200 / 0"),"full frozen detail ID/dimension/block position from actual death snapshot");check(screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"attempt details expose only pagination and back, never respawn or mutation");return screen;});
        var frozen=context.computeOnClient(client->details.capturedLines());context.clickScreenButton("Zurück");waypointField("Respawn-Verlauf filtern","");
        context.clickScreenButton("Todpunkt: alle");context.clickScreenButton("Todpunkt: aus");
        var expected=context.computeOnClient(client->{var e=attempts.get(1);var point=e.point();check(((RespawnHistoryScreen)client.gui.screen()).visibleEntries().equals(java.util.List.of(e)),"filtered export includes only CREATED attempt, not other real attempts");client.keyboardHandler.setClipboard("CI attempt export sentinel");return "unknown-nova-respawn-attempts\t1\nlocal-attempts-only\tno-server-acknowledgement\n"+e.id()+"\t"+e.waypoint()+"\t"+point.dimension()+"\t"+point.x()+"\t"+point.y()+"\t"+point.z()+"\t"+point.name()+"\n";});
        context.clickScreenButton("Ansicht prüfen");context.runOnClient(client->{check(history.entries().equals(attempts) && client.keyboardHandler.getClipboard().equals("CI attempt export sentinel"),"filtered attempt export preview has no history/clipboard side effects");var screen=client.gui.screen();var old=sessionButton(client,"Versuche kopieren");screen.resize(320,240);clickSessionButton(old);check(client.keyboardHandler.getClipboard().equals("CI attempt export sentinel") && !sessionButton(client,"Versuche kopieren").active,"attempt export resize discards obsolete confirmation before callback");for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=320 && widget.getY()+widget.getHeight()<=240,"attempt review controls fit320x240 native viewport");});context.clickScreenButton("Zurück");
        context.runOnClient(client->{var screen=client.gui.screen();screen.resize(320,240);for(var child:screen.children())if(child instanceof net.minecraft.client.gui.components.AbstractWidget widget)check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=320 && widget.getY()+widget.getHeight()<=240,"six attempt controls fit320x240 native viewport");screen.resize(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());});
        context.clickScreenButton("Ansicht prüfen");context.runOnClient(client->{var confirm=sessionButton(client,"Versuche kopieren");clickSessionButton(confirm);check(client.keyboardHandler.getClipboard().equals(expected) && history.entries().equals(attempts),"confirmed filtered attempt export writes exact bounded version/no-ack/coordinate/outcome text only once");client.keyboardHandler.setClipboard("CI consumed attempt export");clickSessionButton(confirm);check(client.keyboardHandler.getClipboard().equals("CI consumed attempt export"),"attempt export consumes once and cannot write again through old widget");});context.clickScreenButton("Zurück");
        context.clickScreenButton("Todpunkt: angelegt");context.clickScreenButton("Todpunkt: fehlt");context.clickScreenButton("Position: fehlt");context.clickScreenButton("Todpunkt: alle");
        context.clickScreenButton("Entfernen");var cancelled=context.computeOnClient(client->sessionButton(client,"Versuch entfernen"));context.clickScreenButton("Zurück");
        context.runOnClient(client->{clickSessionButton(cancelled);check(history.entries().equals(attempts),"back/removed review rejects captured attempt deletion");});
        var stale=context.computeOnClient(client->history.prepareExport(history.entries()));context.clickScreenButton("Entfernen");
        context.runOnClient(client->{check(history.entries().equals(attempts),"captured attempt removal preview does not delete early");var confirm=sessionButton(client,"Versuch entfernen");clickSessionButton(confirm);check(history.entries().equals(attempts.subList(0,2)) && !stale.current() && history.export(stale).isEmpty(),"native single-attempt removal preserves other identities and invalidates previous full-revision export");clickSessionButton(confirm);check(history.entries().size()==2,"captured attempt removal confirmation consumes once");});context.clickScreenButton("Zurück");context.clickScreenButton("Todpunkt: aus");
        var copy=context.computeOnClient(client->sessionButton(client,"Kopieren"));var waypoint=context.computeOnClient(client->sessionButton(client,"Wegpunkt …"));
        waypointField("Respawn-Verlauf filtern","no matching retained attempts");context.clickScreenButton("Verlauf leeren");
        context.runOnClient(client->check(history.entries().size()==2 && ((ValueReviewScreen)client.gui.screen()).capturedLines().contains("Erfasste Versuche: 2"),"whole-history clear reviews both filter-hidden real attempts without deleting early"));context.clickScreenButton("Verlauf bestätigen");
        context.runOnClient(client->{var screen=client.gui.screen();client.keyboardHandler.setClipboard("CI stale death sentinel");clickSessionButton(copy);clickSessionButton(waypoint);check(history.entries().isEmpty() && client.gui.screen()==screen && client.keyboardHandler.getClipboard().equals("CI stale death sentinel"),"cleared history invalidates captured copy/waypoint widgets rather than rebinding another row");
            check(details.capturedLines().equals(frozen),"full frozen attempt details remain unchanged after actual confirmed history removal/clear");
            var book=nova.waypointFeatures().book();check(book.points().equals(points) && book.revision()==bookRevision && book.selected().equals(selected),"history removal/clear preserve independent death waypoints and selected route exactly");
            check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && nova.utilityFeatures().respawnRequests()==requests && modules().state("auto-respawn")==ModuleRegistry.State.DISABLED,"six attempt tools preserve profile bytes/request count/module state without enabling or sending respawn");
        });
        System.out.println("UNKNOWN_NOVA_RESPAWN_HISTORY_TOOLS_WORLD_PASS: six native tools over three real gated attempts/default-off/created/full-book-skipped snapshots, normalized composed search/outcome/missing-position filters, full frozen details, exact separately reviewed one-shot filtered export, captured removal/revision invalidation, hidden-entry confirmed clear preserving death waypoints/selection/profile/request count/module; resize/back/stale widget guards, no fabricated attempts/server-ack or physical input claim");
    }
    private void testHudWorkflowWorld(){
        stage="six-hud-workflow-tools-active-world";
        byte[] original=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(original);
        var states=context.computeOnClient(client->modules().definitions().stream().map(d->modules().state(d.id())).toList());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int requests=context.computeOnClient(client->nova.utilityFeatures().respawnRequests());
        try{
            context.setScreen(()->new HudLayoutScreen(new NovaScreen(modules(),nova.timerFeature(),nova.profileFeatures()),modules()));context.clickScreenButton("Werkzeuge");context.clickScreenButton("Karte suchen");
            context.runOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("fps hud"));
            context.clickScreenButton("FPS HUD [fps-hud]");
            var layout=context.computeOnClient(client->(HudLayoutScreen)client.gui.screen());
            context.runOnClient(client->{check(layout.selectedId().equals("fps-hud"),"actual searchable card navigation selects active FPS without toggling it");setting("world-info","hud-x",13d);setting("world-info","hud-y",27d);setting("fps-hud","hud-x",67d);setting("fps-hud","hud-y",83d);});
            context.clickScreenButton("Werkzeuge");context.clickScreenButton("Vorschau: alle Karten");context.clickScreenButton("Zurück");context.waitTicks(2);
            context.runOnClient(client->check(layout.visibleIds().equals(List.of("fps-hud")) && modules().state("fps-hud")==ModuleRegistry.State.ENABLED,"selected-only hides editor samples only, active live module stays enabled"));context.takeScreenshot("nova-hud-selected-only");
            context.clickScreenButton("Werkzeuge");context.clickScreenButton("X bearbeiten");
            context.runOnClient(client->{var editor=client.gui.screen();editor.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("22");clickSessionButton(sessionButton(client,"Setzen"));});context.clickScreenButton("Zurück");
            context.runOnClient(client->check(layout.tools().position("fps-hud").x()==22 && layout.tools().position("fps-hud").y()==83,"direct axis editor changes only selected X in active world"));
            context.clickScreenButton("Quelle: world-info");context.runOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("world info"));context.clickScreenButton("World Info [world-info]");
            context.runOnClient(client->check(layout.selectedId().equals("fps-hud"),"source-picker choice preserves selected target and active module"));
            context.clickScreenButton("Achsen: XY");byte[] before=context.computeOnClient(client->nova.profileFeatures().snapshot());context.clickScreenButton("Kopie prüfen");
            context.runOnClient(client->{check(java.util.Arrays.equals(before,nova.profileFeatures().snapshot()),"captured axis-copy preview has no settings write");var captured=sessionButton(client,"Position übernehmen");setting("world-info","hud-x",14d);setting("world-info","hud-x",13d);clickSessionButton(captured);check(!captured.active && java.util.Arrays.equals(before,nova.profileFeatures().snapshot()),"live source-coordinate ABA rejects captured position-copy review without target write");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Kopie prüfen");context.clickScreenButton("Position übernehmen");
            context.runOnClient(client->{byte[] consumed=nova.profileFeatures().snapshot();var old=sessionButton(client,"Position übernehmen");clickSessionButton(old);check(!old.active && java.util.Arrays.equals(consumed,nova.profileFeatures().snapshot()),"consumed live position-copy confirmation cannot write twice");});
            context.clickScreenButton("Zurück");
            context.runOnClient(client->check(layout.tools().position("fps-hud").x()==13 && layout.tools().position("fps-hud").y()==83,"reviewed X-only copy preserves target Y and source positions"));
            context.clickScreenButton("Position-Standard prüfen");context.clickScreenButton("Position übernehmen");context.clickScreenButton("Zurück");
            context.runOnClient(client->check(layout.tools().position("fps-hud").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(0,0)),"position-only reset uses built-in FPS positions without resetting statistics/module"));
            context.clickScreenButton("Rückgängig");context.runOnClient(client->check(layout.tools().position("fps-hud").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(13,83)),"reviewed position-only reset undo restores captured coordinates"));context.clickScreenButton("Wiederholen");
            context.runOnClient(client->check(layout.tools().position("fps-hud").equals(new dev.unknownnova.core.features.combined.HudLayoutTools.Position(0,0)),"redo reapplies owned layout change without toggling module"));
            context.takeScreenshot("nova-hud-workflow-tools");context.clickScreenButton("Zurück");context.setScreen(()->null);context.waitTicks(3);
            context.runOnClient(client->{var panel=nova.utilityHudFeatures().panel("fps-hud");check(panel.x()==4 && panel.y()==4,"live FPS HUD consumes position reset/redo result");check(states.equals(modules().definitions().stream().map(d->modules().state(d.id())).toList()) && clipboard.equals(client.keyboardHandler.getClipboard()) && requests==nova.utilityFeatures().respawnRequests(),"all six workflow tools preserve every module state, clipboard and respawn requests");});
            System.out.println("UNKNOWN_NOVA_HUD_WORKFLOW_WORLD_PASS: actual searchable active-card selection, editor-only focus view, selected X editor, reviewed X-only copy preserving Y, built-in position-only reset/undo/redo and live FPS placement; all module states/clipboard/request isolation, no pixel/physical-input proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(String id:List.of("world-info","fps-hud")){setting(id,"hud-x",Double.parseDouble(values.get("setting."+id+".hud-x").substring(2)));setting(id,"hud-y",Double.parseDouble(values.get("setting."+id+".hud-y").substring(2)));}check(java.util.Arrays.equals(original,nova.profileFeatures().snapshot()),"workflow batch restores exact initial profile values without activation");});
        }
    }
    private void testUtilityHudLayoutWorld(){
        stage="six-utility-layout-live-placement-and-isolation";var utilities=nova.utilityHudFeatures();
        byte[] original=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(original);
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int requests=context.computeOnClient(client->nova.utilityFeatures().respawnRequests());
        var states=context.computeOnClient(client->modules().definitions().stream().map(d->modules().state(d.id())).toList());
        try{
            context.setScreen(()->new HudLayoutScreen(new NovaScreen(modules(),nova.timerFeature(),nova.profileFeatures()),modules()));context.clickScreenButton("Raster: AUS");
            for(String id:UtilityHudModules.IDS){
                context.runOnClient(client->{
                    var editor=(HudLayoutScreen)client.gui.screen();
                    for(int i=0;i<HudLayoutScreen.IDS.size() && !editor.selectedId().equals(id);i++){
                        String selected=editor.selectedId();String title=modules().definitions().stream().filter(d->d.id().equals(selected)).findFirst().orElseThrow().title();clickSessionButton(sessionButton(client,"Anzeige: "+title));
                    }
                    check(editor.selectedId().equals(id),"actual shared-card selector reaches utility: "+id);setting(id,"hud-x",37.7d);setting(id,"hud-y",62.3d);
                    check(editor.sampleLines(id).getFirst().contains("MUSTER"),"in-world editor remains representative, never masquerades as live telemetry: "+id);
                });
                byte[] before=context.computeOnClient(client->nova.profileFeatures().snapshot());
                context.runOnClient(client->{
                    var editor=(HudLayoutScreen)client.gui.screen();var b=editor.selectedBounds();double mx=b.x()+10,my=b.y()+10;
                    var down=new net.minecraft.client.input.MouseButtonEvent(mx,my,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    var end=new net.minecraft.client.input.MouseButtonEvent(mx+21,my+21,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    check(editor.mouseClicked(down,false) && editor.mouseDragged(end,21,21),"actual utility card native drag accepted: "+id);
                    check(java.util.Arrays.equals(before,nova.profileFeatures().snapshot()),"utility sample drag is pending until release: "+id);
                    check(editor.mouseReleased(end),"utility sample release commits existing position fields: "+id);
                    check(!java.util.Arrays.equals(before,nova.profileFeatures().snapshot()),"utility release actually changes a bounded percentage: "+id);
                });
                context.waitTicks(3);
                context.runOnClient(client->{
                    var actual=utilities.panel(id);var definition=modules().definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow();
                    double x=(Double)definition.settings().stream().filter(v->v.id().equals("hud-x")).findFirst().orElseThrow().value(),y=(Double)definition.settings().stream().filter(v->v.id().equals("hud-y")).findFirst().orElseThrow().value();
                    var expected=dev.unknownnova.core.features.combined.HudRules.panel(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight(),actual.width(),actual.height(),x,y);
                    check(actual.equals(expected),"live utility renderer consumes editor percentages using its own content geometry: "+id);
                    check(modules().state(id)==ModuleRegistry.State.ENABLED,"layout preserves already-active utility: "+id);
                });
                context.clickScreenButton("Rückgängig");context.runOnClient(client->check(java.util.Arrays.equals(before,nova.profileFeatures().snapshot()),"utility layout undo restores exact pre-gesture profile bytes: "+id));
            }
            context.takeScreenshot("nova-shared-utility-layout");context.setScreen(()->null);context.waitTicks(2);
            context.runOnClient(client->check(states.equals(modules().definitions().stream().map(d->modules().state(d.id())).toList()) && clipboard.equals(client.keyboardHandler.getClipboard()) && requests==nova.utilityFeatures().respawnRequests(),"six utility layout operations preserve every module state/clipboard/respawn request count"));
            System.out.println("UNKNOWN_NOVA_UTILITY_LAYOUT_WORLD_PASS: all six utility cards reached through actual shared-card selector, native grid drag deferred/committed and exact profile undo, live own-size HUD consumption, all module states/clipboard/request isolation; MUSTER data and software screenshot, no collision/pixel/physical-input claim");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(String id:UtilityHudModules.IDS){setting(id,"hud-x",Double.parseDouble(values.get("setting."+id+".hud-x").substring(2)));setting(id,"hud-y",Double.parseDouble(values.get("setting."+id+".hud-y").substring(2)));}check(java.util.Arrays.equals(original,nova.profileFeatures().snapshot()),"utility layout batch restores initial complete profile without activation");});
        }
    }
    private void utilityTool(String id){
        context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(modules(),nova.timerFeature()),modules(),modules().definitions().stream().filter(d->d.id().equals(id)).findFirst().orElseThrow()));
        context.clickScreenButton("Nutzwerkzeuge");context.waitForScreen(UtilityToolsScreen.class);
    }
    private void testUtilitySessionTools(){
        stage="six-utility-session-tools";var tools=nova.utilityHudFeatures();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());var position=context.computeOnClient(client->client.player.blockPosition());
        var states=context.computeOnClient(client->{var result=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules().definitions())result.put(d.id(),modules().state(d.id()));return result;});
        boolean originalMenus=context.computeOnClient(client->(Boolean)modules().definitions().stream().filter(d->d.id().equals("session-timer")).findFirst().orElseThrow().settings().stream().filter(v->v.id().equals("count-menus")).findFirst().orElseThrow().value());
        try{
            context.setScreen(()->null);long before=context.computeOnClient(client->tools.heldTicks(6));context.getInput().holdKey(options->options.keySprint);context.waitFor(client->tools.heldTicks(6)>=before+3);context.getInput().releaseKey(options->options.keySprint);
            utilityTool("keystrokes");context.waitTicks(2);long keyTicks=context.computeOnClient(client->tools.keyTicks());context.waitTicks(4);context.runOnClient(client->check(tools.keyTicks()==keyTicks && tools.keyMask()==0,"utility mapping totals stop in real GUI rather than logging paused states"));
            context.waitFor(client->tools.fpsReportCount()==60 && tools.latencyReportCount()==60);
            for(String id:UtilityHudModules.IDS){
                stage="utility-session-tool-"+id;utilityTool(id);context.clickScreenButton("Erfasste Auswertung");context.waitForScreen(ValueReviewScreen.class);
                context.runOnClient(client->{var review=(ValueReviewScreen)client.gui.screen();var rows=review.capturedLines();
                    String expected=switch(id){case "inventory-summary"->"Stapelverteilung";case "keystrokes"->"beobachtete Halteticks";case "session-timer"->"manuelle Runden";case "world-clock"->"nominale Ticks";case "fps-hud"->"P10 ";case "connection-hud"->"P90 ";default->throw new AssertionError("utility ID");};
                    check(rows.stream().anyMatch(line->line.contains(expected)),"actual utility settings/hub/review reaches populated tool: "+id);
                    check(review.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"utility details are read-only without export: "+id);review.resize(320,240);check(rows.equals(review.capturedLines()),"utility details retain frozen full content on resize: "+id);
                    if(id.equals("inventory-summary")){var counts=new java.util.ArrayList<Integer>();for(int slot=0;slot<36;slot++){var stack=client.player.getInventory().getItem(slot);counts.add(stack.isEmpty()?0:stack.getCount());}check(rows.containsAll(dev.unknownnova.core.features.combined.UtilitySessions.stacks(counts)) && tools.inventoryReads()==36 && tools.maxInventoryReads()==36,"stack histogram matches real36 copied slot counts without extra production reads");}
                    if(id.equals("fps-hud"))check(tools.fpsReportCount()==60 && rows.stream().anyMatch(line->line.contains("Framezeiten")),"FPS percentile tool uses60 tickreports, not frametime lows");
                    if(id.equals("connection-hud"))check(tools.latencyReportCount()==60 && rows.stream().anyMatch(line->line.contains("eigenen Pings")),"latency distribution only observes own received reports without pings");
                });
            }
            context.takeScreenshot("nova-utility-latency-summary");
            context.runOnClient(client->setting("session-timer","count-menus",true));utilityTool("session-timer");context.clickScreenButton("Runde prüfen");
            String captured=context.computeOnClient(client->((ValueReviewScreen)client.gui.screen()).capturedLines().stream().filter(line->line.startsWith("Erfasster Stand: ")).findFirst().orElseThrow().substring("Erfasster Stand: ".length()));
            context.waitTicks(25);context.clickScreenButton("Runde speichern");context.runOnClient(client->{check(tools.laps().entries().size()==1 && dev.unknownnova.core.features.combined.UtilityHudRules.duration(tools.laps().entries().getFirst().totalSeconds()).equals(captured),"lap stores explicitly captured time while actual session clock may advance");clickSessionButton(valueButton(client.gui.screen(),"Runde speichern"));check(tools.laps().entries().size()==1,"native lap confirmation is one-shot");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Runden leeren …");long elapsed=context.computeOnClient(client->tools.elapsedSeconds());context.clickScreenButton("Runden leeren");context.runOnClient(client->check(tools.laps().entries().isEmpty() && tools.elapsedSeconds()>=elapsed,"reviewed lap clearing preserves running elapsed timer"));
            utilityTool("session-timer");context.clickScreenButton("Runde prüfen");context.runOnClient(client->{var review=client.gui.screen();var stale=valueButton(review,"Runde speichern");review.resize(320,240);clickSessionButton(stale);check(!valueButton(review,"Runde speichern").active && tools.laps().entries().isEmpty(),"resized lap review rejects old confirmation callback");});
            utilityTool("session-timer");context.clickScreenButton("Runde prüfen");context.runOnClient(client->{var stale=valueButton(client.gui.screen(),"Runde speichern");setting("session-timer","count-menus",false);setting("session-timer","count-menus",true);clickSessionButton(stale);check(!stale.active && tools.laps().entries().isEmpty(),"lap confirmation rejects timer-rule ABA before tick");});
            utilityTool("session-timer");context.clickScreenButton("Runde prüfen");context.runOnClient(client->{var stale=valueButton(client.gui.screen(),"Runde speichern");modules().disable("session-timer");modules().enable("session-timer");clickSessionButton(stale);check(!stale.active && tools.laps().entries().isEmpty(),"timer restart invalidates old lap review even after reenable");});
            utilityTool("inventory-summary");context.runOnClient(client->{var hub=client.gui.screen();var old=valueButton(hub,"Erfasste Auswertung");hub.resize(320,240);clickSessionButton(old);check(client.gui.screen()==hub,"resized utility hub rejects stale detail callback");});context.clickScreenButton("Erfasste Auswertung");
            var frozen=context.computeOnClient(client->((ValueReviewScreen)client.gui.screen()).capturedLines());context.waitTicks(3);context.runOnClient(client->{check(frozen.equals(((ValueReviewScreen)client.gui.screen()).capturedLines()),"utility review does not refresh from later live observations");check(client.player.blockPosition().equals(position) && client.keyboardHandler.getClipboard().equals(clipboard),"six utility session tools preserve player position and clipboard");for(var state:states.entrySet())check(modules().state(state.getKey())==state.getValue(),"utility tools preserve module activation: "+state.getKey());});
            System.out.println("UNKNOWN_NOVA_UTILITY_TOOLS_WORLD_PASS: six actual settings/hub/frozen review tools, same36-slot stack distribution, eligible mapping totals/GUI gap, captured one-shot timer laps and history-only clearing, nominal received-clock milestones, bounded60 FPS/own-latency percentiles; resize/rule-ABA/restart rejection and profile/module/player/clipboard isolation; not physical input, frame-time, ping/TPS or forecasting proof");
        }finally{
            context.getInput().releaseKey(options->options.keySprint);context.setScreen(()->null);context.runOnClient(client->{setting("session-timer","count-menus",originalMenus);check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"utility session tools restore exact original profile fields");});
        }
    }
    private void testUtilityExtensions(){
        stage="six-utility-enhancements-live-world";var utilities=nova.utilityHudFeatures();
        try{
            context.runOnClient(client->{setting("inventory-summary","slot-breakdown",true);setting("keystrokes","movement-state",true);setting("world-clock","cycle-details",true);setting("fps-hud","statistics",true);setting("connection-hud","warning-ms",1);});
            context.waitFor(client->utilities.inventorySplit()!=null && utilities.fpsObservations()==60);
            context.runOnClient(client->{
                var counts=new java.util.ArrayList<Integer>();for(int i=0;i<36;i++){var stack=client.player.getInventory().getItem(i);counts.add(stack.isEmpty()?0:stack.getCount());}
                check(utilities.inventorySplit().equals(dev.unknownnova.core.features.combined.UtilityHudRules.splitInventory(counts)) && utilities.inventoryReads()==36 && utilities.maxInventoryReads()==36,"optional hotbar/main split matches same36 actual slots without extra slot reads");
                var split=utilities.inventorySplit();check(split.hotbar().items()+split.main().items()==utilities.inventory().items() && utilities.lines("inventory-summary").size()==5,"split item totals conserve whole inventory and add two labeled rows");
                check(utilities.fpsStats().isPresent() && utilities.fpsStats().orElseThrow().observations()==60 && utilities.lines("fps-hud").size()==5,"bounded FPS report ring reaches exactly60 real client ticks with explicit valid/report count");
            });
            context.waitFor(client->utilities.lines("keystrokes").getLast().equals(dev.unknownnova.core.features.combined.UtilityHudRules.movementState(client.player.isSprinting(),client.player.isCrouching(),client.player.onGround())));
            context.runOnClient(client->check(utilities.lines("keystrokes").size()==5,"optional player-state row is separate from seven Vanilla mapping states"));
            context.waitFor(client->{var cycle=dev.unknownnova.core.features.combined.UtilityHudRules.cycle(client.level.getDefaultClockTime());return utilities.lines("world-clock").contains("Zyklus "+cycle.day()+" · Tick "+cycle.tick());});
            context.runOnClient(client->check(utilities.lines("world-clock").getLast().contains("nominal"),"optional received cycle phase explicitly refuses light/sleep prediction"));
            context.waitFor(client->{var info=client.getConnection().getPlayerInfo(client.player.getUUID());Integer latency=info==null?null:info.getLatency();boolean alert=dev.unknownnova.core.features.combined.UtilityHudRules.latencyWarning(latency,1);return utilities.lines("connection-hud").get(1).equals((alert?"! ":"")+dev.unknownnova.core.features.combined.UtilityHudRules.latency(latency)) && utilities.lines("connection-hud").size()==(alert?4:3);});
            context.runOnClient(client->check(utilities.lines("connection-hud").size()>=3,"warning setting reflects only actual received own latency; zero/unknown remain nonwarnings"));
            context.takeScreenshot("nova-six-utility-enhancements");
            // A real unpaused Nova menu exercises the rule without fabricated timing/focus changes.
            set("session-timer","count-menus",false);context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));context.waitFor(client->!utilities.counting());
            long paused=context.computeOnClient(client->utilities.elapsedSeconds());context.waitTicks(25);
            context.runOnClient(client->check(!client.isPaused() && !utilities.counting() && utilities.elapsedSeconds()==paused && utilities.keyMask()==0,"menu exclusion freezes monotonic session time in actual nonpausing Nova screen and suppresses mappings"));
            set("session-timer","count-menus",true);context.waitFor(client->utilities.counting());
            context.runOnClient(client->check(!client.isPaused() && utilities.counting(),"compatible default resumes counting an unpaused menu"));
            set("session-timer","only-focused",true);
            context.waitFor(client->utilities.counting()==dev.unknownnova.core.features.combined.UtilityHudRules.timerEligible(client.isPaused(),client.gui.screen()!=null,client.isWindowActive(),true,true));
            context.runOnClient(client->check(utilities.counting()==(!client.isPaused() && client.isWindowActive()),"focus-only option reads actual client window state; no physical focus simulation claim"));
            context.setScreen(()->null);
            context.runOnClient(client->{setting("fps-hud","statistics",false);setting("fps-hud","statistics",true);});context.waitTicks(3);
            context.runOnClient(client->check(utilities.fpsObservations()>0 && utilities.fpsObservations()<10,"FPS statistics setting ABA revision clears old60-report window before collecting new reports"));
            set("fps-hud","statistics",false);context.waitFor(client->utilities.fpsObservations()==0);
            context.runOnClient(client->check(utilities.fpsStats().isEmpty() && utilities.lines("fps-hud").size()==3,"disabled statistics drop retained samples and restore compatible card"));
            set("inventory-summary","slot-breakdown",false);set("keystrokes","movement-state",false);set("world-clock","cycle-details",false);set("connection-hud","warning-ms",0);
            context.waitFor(client->utilities.inventorySplit()==null && utilities.lines("inventory-summary").size()==3 && utilities.lines("keystrokes").size()==4 && utilities.lines("world-clock").size()==3 && utilities.lines("connection-hud").size()==3);
            context.runOnClient(client->check(utilities.inventorySplit()==null && utilities.lines("connection-hud").get(1).charAt(0)!='!',"optional rows/warning clear on next client tick without module activation changes"));
            System.out.println("UNKNOWN_NOVA_UTILITY_EXTENSIONS_WORLD_PASS: six enhancements over actual own36 slots/player states/nonpausing menu/received clock/FPS/own latency, seven compatible settings,60-report bound and ABA reset, option-off cleanup; focus uses current window state, threshold truth table and negative/extreme clocks in core, no fabricated ping/physical-input/frametime proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{setting("inventory-summary","slot-breakdown",false);setting("keystrokes","movement-state",false);setting("session-timer","count-menus",true);setting("session-timer","only-focused",false);setting("world-clock","cycle-details",false);setting("fps-hud","statistics",false);setting("connection-hud","warning-ms",0);});
        }
    }
    private void testFieldHudModules(){
        stage="six-field-instruments-live-world";var hud=nova.fieldHudFeatures();
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int clicks=attempts();
        try{
            context.setScreen(()->null);world.getServer().runCommand("gamemode survival @a");world.getServer().runCommand("effect give @a minecraft:resistance infinite 255 true");
            world.getServer().runCommand("tp @a 70.5 200 0.5 0 0");context.waitFor(client->client.player.onGround() && Math.abs(client.player.getX()-70.5)<.1);
            context.runOnClient(client->{for(String id:FieldHudModules.IDS){check(modules().state(id)==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound(id),"field starts independently off/unbound: "+id);setting(id,"session-summary",true);modules().enable(id);}});
            stage="field-vanilla-crosshair-entity-target";
            world.getServer().runCommand("summon minecraft:pig 70.5 200 2.5 {Tags:[\"nova_field_target\"],NoAI:1b}");aimAt(new net.minecraft.world.phys.Vec3(70.5,200.6,2.5));
            context.waitFor(client->client.hitResult instanceof net.minecraft.world.phys.EntityHitResult && hud.lines("target-hud").size()==6 && hud.lines("target-hud").get(1).equals("minecraft:pig"));
            context.waitFor(client->hud.frames("target-hud")>0);context.takeScreenshot("nova-field-vanilla-target");context.runOnClient(client->check(hud.sessions().targetWindows()>0 && hud.sessionLines("target-hud").stream().anyMatch(line->line.contains("min/max")),"target session records windows/distances without identities"));set("target-hud","health",false);context.waitFor(client->hud.lines("target-hud").size()==5);
            context.runOnClient(client->client.player.setXRot(-90));context.waitFor(client->hud.lines("target-hud").isEmpty());world.getServer().runCommand("kill @e[tag=nova_field_target]");
            stage="field-own-held-client-cooldowns";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(0,new ItemStack(Items.ENDER_PEARL));p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.ENDER_PEARL));p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getMainHandItem().is(Items.ENDER_PEARL) && client.player.getOffhandItem().is(Items.ENDER_PEARL));set("held-cooldowns","offhand",true);
            // Explicit local fixture cooldown, not a claim of server item availability.
            context.runOnClient(client->client.player.getCooldowns().addCooldown(client.player.getMainHandItem(),200));
            context.waitFor(client->hud.heldReads()==2 && hud.lines("held-cooldowns").size()==5 && !hud.lines("held-cooldowns").get(1).equals("Haupthand: 0 % Restsignal"));
            context.runOnClient(client->check(hud.lines("held-cooldowns").stream().anyMatch(line->line.contains("keine Serverbereitschaft")),"own held cooldown is qualified as client signal, not server-ready"));
            context.runOnClient(client->check(hud.sessions().cooldownWindows(0)>0 && hud.sessions().cooldownTicks(0)>0,"held cooldown session counts observed active windows, not uses"));
            stage="field-actual-fall-and-warning";set("fall-monitor","warning-blocks",2);
            world.getServer().runCommand("tp @a 70.5 220 0.5");context.waitFor(client->client.player.fallDistance>=2 && !hud.lines("fall-monitor").isEmpty() && hud.lines("fall-monitor").get(1).startsWith("! "));
            context.waitFor(client->hud.frames("fall-monitor")>0);context.waitFor(client->client.player.onGround() && hud.lines("fall-monitor").isEmpty());context.runOnClient(client->check(hud.sessions().falls()==1,"fall session records actual observed ground end despite hidden-on-ground HUD"));
            stage="field-server-fixture-glide-observation";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.ELYTRA));p.inventoryMenu.broadcastChanges();});
            world.getServer().runCommand("tp @a 70.5 250 0.5 0 10");context.waitFor(client->!client.player.onGround() && client.player.fallDistance>1);
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().startFallFlying());set("glide-hud","ratio",true);
            context.waitFor(client->client.player.isFallFlying() && hud.lines("glide-hud").size()==6);context.waitFor(client->hud.frames("glide-hud")>0);context.takeScreenshot("nova-field-received-glide");context.runOnClient(client->check(hud.sessions().glideTicks()>0,"glide session records eligible received glide observations"));
            world.getServer().runCommand("tp @a 70.5 200 0.5 0 0");context.waitFor(client->client.player.onGround() && !client.player.isFallFlying() && hud.lines("glide-hud").isEmpty());
            stage="field-manual-vanilla-fishing-cast-and-reel";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(0,new ItemStack(Items.FISHING_ROD));p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getMainHandItem().is(Items.FISHING_ROD));context.runOnClient(client->{client.player.setYRot(0);client.player.setXRot(20);});set("fishing-hud","details",true);
            context.getInput().pressKey(options->options.keyUse);context.waitFor(client->client.player.fishing!=null && hud.fishTicks()>1 && hud.lines("fishing-hud").size()==6);context.waitFor(client->hud.frames("fishing-hud")>0);context.takeScreenshot("nova-field-own-fishing-hook");
            context.getInput().pressKey(options->options.keyUse);context.waitFor(client->client.player.fishing==null && hud.lines("fishing-hud").isEmpty() && hud.fishTicks()==0);context.runOnClient(client->check(hud.sessions().casts()>0 && hud.sessions().endedCasts()>0,"fishing session distinguishes observed hook disappearance from context gap"));
            stage="field-inventory-registry-delta-not-pickup-attribution";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<36;slot++)p.getInventory().setItem(slot,ItemStack.EMPTY);p.getInventory().setItem(9,new ItemStack(Items.STONE,4));p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getInventory().getItem(9).is(Items.STONE) && client.player.getInventory().getItem(9).getCount()==4 && client.player.getMainHandItem().isEmpty());
            context.runOnClient(client->{modules().disable("inventory-delta");modules().enable("inventory-delta");});context.waitFor(client->hud.inventoryReads()==36 && hud.changes().trackedTypes()==1 && hud.changes().changes()==0);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(9,new ItemStack(Items.STONE,12));p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->hud.changes().recent().equals(List.of("+8 minecraft:stone")));context.runOnClient(client->check(hud.sessions().gained()==8 && hud.sessions().lost()==0 && hud.sessions().inventoryTypes()==1,"inventory session aggregates coherent type gains without pickup attribution"));
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(9,ItemStack.EMPTY);p.getInventory().setItem(10,new ItemStack(Items.STONE,12));p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getInventory().getItem(10).getCount()==12);context.waitTicks(3);context.runOnClient(client->check(hud.changes().changes()==1,"internal same-type move is not an inventory delta"));
            set("inventory-delta","hotbar",false);context.waitFor(client->hud.inventoryReads()==27 && hud.changes().changes()==0 && hud.changes().recent().isEmpty());context.runOnClient(client->check(hud.sessions().gained()==0 && hud.sessions().lost()==0,"inventory scope revision clears session totals and rebases atomically"));
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(0,new ItemStack(Items.STICK,3));p.inventoryMenu.broadcastChanges();});context.waitFor(client->client.player.getMainHandItem().is(Items.STICK));context.waitTicks(3);
            context.runOnClient(client->check(hud.changes().changes()==0 && hud.maxInventoryReads()==36,"excluded hotbar does not contaminate27-slot baseline,36 read hard cap"));
            stage="field-frozen-session-details-and-profile-isolation";
            var detailsProfile=context.computeOnClient(client->nova.profileFeatures().snapshot());
            context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(modules(),nova.timerFeature()),modules(),modules().definitions().stream().filter(d->d.id().equals("fishing-hud")).findFirst().orElseThrow()));context.clickScreenButton("Sitzungsdaten ansehen");
            var captured=context.computeOnClient(client->((ValueReviewScreen)client.gui.screen()).capturedLines());
            context.runOnClient(client->check(hud.sessions().casts()>0,"frozen details start with a real retained hook observation"));set("fishing-hud","session-summary",false);context.waitTicks(3);
            context.runOnClient(client->check(hud.sessions().casts()==0 && captured.equals(((ValueReviewScreen)client.gui.screen()).capturedLines()) && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"session details are frozen/read-only while live aggregate changes"));
            set("fishing-hud","session-summary",true);context.waitTicks(3);context.runOnClient(client->check(hud.sessions().casts()==0 && java.util.Arrays.equals(detailsProfile,nova.profileFeatures().snapshot()),"session option revision resets observations without changing other settings or persisting runtime state"));context.setScreen(()->null);
            stage="field-viewport-f1-privacy-and-lifecycle";set("fall-monitor","only-airborne",false);
            for(String id:FieldHudModules.IDS){set(id,"hud-x",100d);set(id,"hud-y",100d);}context.waitTicks(3);
            context.runOnClient(client->{for(String id:FieldHudModules.IDS)check(hud.frames(id)>0,"each of six field instruments extracted live content at least once: "+id);for(String id:List.of("held-cooldowns","fall-monitor","inventory-delta")){var b=hud.bounds(id);check(b!=null && b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"field content clips normalized viewport: "+id);}});
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);
            var hidden=context.computeOnClient(client->FieldHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->check(hidden.equals(FieldHudModules.IDS.stream().map(hud::frames).toList()),"all field instruments inherit F1"));context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.runOnClient(client->{setting("hud-privacy","nova-hud",true);modules().enable("hud-privacy");});context.waitTicks(2);var privateFrames=context.computeOnClient(client->FieldHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);
            context.runOnClient(client->{check(privateFrames.equals(FieldHudModules.IDS.stream().map(hud::frames).toList()),"all field instruments inherit Nova privacy");modules().disable("hud-privacy");for(String id:FieldHudModules.IDS){modules().disable(id);check(hud.lines(id).isEmpty() && hud.bounds(id)==null,"field disable clears snapshot: "+id);}check(hud.changes().changes()==0 && hud.changes().recent().isEmpty() && hud.inventoryReads()==0 && hud.heldReads()==0 && hud.fishTicks()==0,"field disable clears bounded caches and read counts");check(clipboard.equals(client.keyboardHandler.getClipboard()),"field instruments never touch clipboard");});
            context.runOnClient(client->check(hud.sessions().gained()==0 && hud.sessions().casts()==0 && hud.sessions().falls()==0 && hud.sessions().glideTicks()==0,"disable clears all six independent session trackers"));
            System.out.println("UNKNOWN_NOVA_FIELD_SESSIONS_WORLD_PASS: six opt-in session summaries in actual target/cooldown/fall/glide/inventory/fishing paths, hidden-on-ground completion, registry gain/scope rebase, hook disappearance versus context gaps, frozen read-only actual details and disable cleanup; no identities/causes/bites/damage/server timing proof");
            check(clicks==attempts(),"all six field instruments produce zero inventory clicks");
            System.out.println("UNKNOWN_NOVA_FIELD_WORLD_PASS: six separately default-off/unbound instruments, actual Vanilla crosshair pig/health toggle/miss clearing; explicit local held cooldown fixture; actual falling/inclusive warning/landing; disposable server-initiated received Elytra glide; synthetic normal Vanilla fishing cast/manual reel/own-hook clearing; own36-or27-slot registry quantity changes, internal move/excluded hotbar and scope rebase; all six actual extraction, viewport/F1/Nova privacy/disable cleanup; no natural pickup attribution/bites/physical-input/server-ready/damage/range prediction proof");
        }finally{
            context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);
            context.runOnClient(client->{for(String id:FieldHudModules.IDS)if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");var original=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);for(var d:modules().definitions())if(FieldHudModules.IDS.contains(d.id()) || d.id().equals("hud-privacy"))for(var v:d.settings()){String text=original.get("setting."+d.id()+"."+v.id()).substring(2);if(v.value() instanceof Boolean)setting(d.id(),v.id(),Boolean.parseBoolean(text));else if(v.value() instanceof Integer)setting(d.id(),v.id(),Integer.parseInt(text));else setting(d.id(),v.id(),Double.parseDouble(text));}check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"field batch restores exact profile without loading unrelated clocks");});
            world.getServer().runCommand("effect clear @a minecraft:resistance");
        }
    }
    private void testAdventureHudModules(){
        stage="six-adventure-modules-live-world";var hud=nova.adventureHudFeatures();
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int clicks=attempts();
        try{
            context.setScreen(()->null);
            world.getServer().runCommand("fill 60 199 -10 90 199 10 minecraft:stone");
            world.getServer().runCommand("fill 60 200 -10 90 204 10 minecraft:air");
            world.getServer().runCommand("tp @a 70.5 200 0.5 0 0");
            context.waitFor(client->Math.abs(client.player.getX()-70.5)<.1 && client.player.onGround());
            context.runOnClient(client->{for(String id:AdventureHudModules.IDS){check(modules().state(id)==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound(id),"adventure starts independently off/unbound: "+id);modules().enable(id);}});
            stage="adventure-six-item-types-own-slots";
            for(int index=0;index<AdventureHudModules.WATCHED.size();index++){
                final int selected=index;
                world.getServer().runOnServer(server->{
                    var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<36;slot++)p.getInventory().setItem(slot,ItemStack.EMPTY);
                    var watched=AdventureHudModules.WATCHED.get(selected);p.getInventory().setItem(0,new ItemStack(watched,1));p.getInventory().setItem(9,new ItemStack(watched,1));
                    var named=new ItemStack(watched,1);named.set(DataComponents.CUSTOM_NAME,Component.literal("Component variant fixture"));p.getInventory().setItem(35,named);p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(watched,1));p.inventoryMenu.broadcastChanges();
                });
                set("item-counter","item-index",index);set("item-counter","include-offhand",true);
                context.waitFor(client->{var counts=hud.counts();return counts!=null && counts.hotbar()==1 && counts.main()==2 && counts.offhand()==1 && client.player.getInventory().getItem(0).is(AdventureHudModules.WATCHED.get(selected));});
                context.runOnClient(client->check(hud.counts().total()==4 && hud.itemReads()==37,"six registry selections count component variants in own36+offhand with37-read cap"));
                set("item-counter","include-offhand",false);context.waitFor(client->hud.counts()!=null && hud.counts().total()==3 && hud.itemReads()==36);
            }
            stage="adventure-single-pass-reserve-board";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int slot=0;slot<36;slot++)p.getInventory().setItem(slot,ItemStack.EMPTY);for(int type=0;type<6;type++)p.getInventory().setItem(type,new ItemStack(AdventureHudModules.WATCHED.get(type),type+1));p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.TOTEM_OF_UNDYING));p.inventoryMenu.broadcastChanges();});
            set("item-counter","all-items",true);set("item-counter","reserve-minimum",3);set("item-counter","include-offhand",true);
            context.waitFor(client->hud.itemReads()==37 && hud.itemTotal(0)==2 && hud.itemTotal(5)==6 && hud.lines("item-counter").size()==11);
            context.runOnClient(client->check(hud.lines("item-counter").stream().anyMatch(line->line.contains("! Reserve fehlt 1 / 3")) && hud.lines("item-counter").stream().anyMatch(line->line.contains("Reserve erreicht (≥ 3)")),"all six reserve types share one37-read sample with inclusive threshold"));
            set("item-counter","include-offhand",false);context.waitFor(client->hud.itemReads()==36 && hud.itemTotal(0)==1);set("item-counter","all-items",false);set("item-counter","reserve-minimum",0);
            stage="adventure-received-experience-and-weather";
            world.getServer().runCommand("experience set @a 12 levels");world.getServer().runCommand("experience set @a 7 points");set("experience-hud","approximate-points",true);
            context.waitFor(client->hud.lines("experience-hud").size()==4 && hud.lines("experience-hud").subList(1,4).equals(dev.unknownnova.core.features.combined.AdventureHudRules.experience(client.player.experienceLevel,client.player.experienceProgress,client.player.getXpNeededForNextLevel(),true)));
            set("experience-hud","goal-levels",2);context.waitFor(client->hud.lines("experience-hud").getLast().contains("Ziel Level 14"));
            context.runOnClient(client->check(hud.lines("experience-hud").getLast().equals(dev.unknownnova.core.features.combined.AdventureTools.xpPlan(client.player.experienceLevel,client.player.experienceProgress,2)) && hud.lines("experience-hud").getLast().contains("≈ 57 XP"),"XP planner uses actual received level and progress on nominal curve"));set("experience-hud","goal-levels",0);
            world.getServer().runCommand("weather clear");context.waitFor(client->client.level.getRainLevel(1f)==0 && client.level.getThunderLevel(1f)==0);set("weather-hud","signal-history",true);context.waitFor(client->hud.weatherLog().size()==1);
            world.getServer().runCommand("weather rain");
            context.waitFor(client->client.level.getRainLevel(1f)>0 && hud.lines("weather-hud").subList(1,4).equals(dev.unknownnova.core.features.combined.AdventureHudRules.weather(client.level.getRainLevel(1f),client.level.getThunderLevel(1f),client.level.dimensionType().hasSkyLight())));
            context.waitFor(client->hud.weatherLog().changes()>0);context.runOnClient(client->check(hud.weatherLog().size()<=8 && hud.lines("weather-hud").getLast().startsWith("Signalwechsel"),"weather journal observes received clear-to-rain signal without forecasting"));
            context.runOnClient(client->check(hud.lines("mount-hud").isEmpty() && hud.lines("bow-charge").isEmpty(),"no vehicle/idle bow produce no stale cards"));
            stage="adventure-odometer-actual-walk-gaps-and-corrections";
            // Normal synthetic Vanilla movement, not a call to the odometer sampler.
            context.getInput().holdKey(options->options.keyUp);context.waitFor(client->hud.odometer().horizontal()>.25);context.getInput().releaseKey(options->options.keyUp);context.waitTicks(5);
            stage="adventure-manual-checkpoint-review";
            byte[] checkpointProfile=context.computeOnClient(client->nova.profileFeatures().snapshot());
            context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(modules(),nova.timerFeature()),modules(),modules().definitions().stream().filter(d->d.id().equals("movement-odometer")).findFirst().orElseThrow()));context.clickScreenButton("Abenteuerwerkzeuge");context.clickScreenButton("Kontrollpunkt prüfen");
            var checkpointButton=context.computeOnClient(client->sessionButton(client,"Kontrollpunkt speichern"));context.clickScreenButton("Kontrollpunkt speichern");context.runOnClient(client->{clickSessionButton(checkpointButton);check(hud.checkpoints().entries().size()==1 && hud.checkpoints().entries().getFirst().total().horizontal()>.25,"actual checkpoint confirmation is one-shot and captures real walking totals");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Kontrollpunkt prüfen");context.runOnClient(client->client.gui.screen().resize(320,240));context.runOnClient(client->check(!sessionButton(client,"Kontrollpunkt speichern").active && hud.checkpoints().entries().size()==1,"checkpoint resize discards review without duplicate entry"));
            context.clickScreenButton("Zurück");context.clickScreenButton("Kontrollpunkte leeren …");double checkpointTotal=context.computeOnClient(client->hud.odometer().horizontal());context.clickScreenButton("Nur Kontrollpunkte leeren");
            context.runOnClient(client->check(hud.checkpoints().entries().isEmpty() && hud.odometer().horizontal()==checkpointTotal && java.util.Arrays.equals(checkpointProfile,nova.profileFeatures().snapshot()),"reviewed checkpoint clear preserves cumulative travel and exact settings profile"));
            context.clickScreenButton("Zurück");context.clickScreenButton("Erfasste Details");var checkpointDetails=context.computeOnClient(client->((ValueReviewScreen)client.gui.screen()).capturedLines());context.waitTicks(3);context.runOnClient(client->check(checkpointDetails.equals(((ValueReviewScreen)client.gui.screen()).capturedLines()) && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"adventure details are frozen and expose no export/action"));
            context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));context.waitTicks(2);
            double paused=context.computeOnClient(client->hud.odometer().horizontal());world.getServer().runCommand("tp @a 80.5 200 0.5");context.waitTicks(5);
            context.runOnClient(client->check(hud.odometer().horizontal()==paused,"GUI observation gap rebases odometer without counting teleport"));
            context.setScreen(()->null);context.waitTicks(3);long rejected=context.computeOnClient(client->hud.odometer().rejected());
            world.getServer().runCommand("tp @a 65.5 200 0.5");context.waitFor(client->hud.odometer().rejected()>rejected);
            context.runOnClient(client->{check(hud.odometer().horizontal()>=.25 && hud.odometer().horizontal()<5,"actual large position correction rejected without losing eligible travel");modules().disable("movement-odometer");check(hud.odometer().horizontal()==0 && hud.lines("movement-odometer").isEmpty(),"odometer reset is explicit disable/re-enable, no persistent travel history");modules().enable("movement-odometer");});
            stage="adventure-own-vehicle-and-mount-exclusion";
            world.getServer().runCommand("execute at @a run summon minecraft:pig ~ ~ ~ {Tags:[\"nova_hud_vehicle\"],NoAI:1b,Invulnerable:1b}");
            world.getServer().runCommand("ride @a[limit=1] mount @e[tag=nova_hud_vehicle,limit=1]");
            context.waitFor(client->client.player.isPassenger() && hud.lines("mount-hud").size()==5);
            context.runOnClient(client->{var v=(net.minecraft.world.entity.LivingEntity)client.player.getVehicle();check(hud.lines("mount-hud").get(1).equals("Fahrzeug: minecraft:pig") && hud.lines("mount-hud").get(2).equals(dev.unknownnova.core.features.combined.AdventureHudRules.mountHealth(v.getHealth(),v.getMaxHealth())),"actual own living vehicle registry/received health without names or scans");});
            set("mount-hud","motion",false);context.waitFor(client->hud.lines("mount-hud").size()==4);
            set("mount-hud","trip-meter",true);context.waitFor(client->hud.mountMeter().windows()>0);
            world.getServer().runCommand("execute as @e[tag=nova_hud_vehicle,limit=1] at @s run tp @s ~0.5 ~ ~");context.waitFor(client->hud.mountMeter().horizontal()>0);
            context.runOnClient(client->check(hud.mountMeter().horizontal()<=2 && hud.lines("mount-hud").getLast().startsWith("Fahrweg XZ"),"mount trip samples own received vehicle movement, no steering"));
            context.waitTicks(2);double mounted=context.computeOnClient(client->hud.odometer().horizontal());context.waitTicks(5);context.runOnClient(client->check(hud.odometer().horizontal()==mounted,"mounted ticks excluded from walking odometer"));
            world.getServer().runCommand("ride @a[limit=1] dismount");context.waitFor(client->!client.player.isPassenger() && hud.lines("mount-hud").isEmpty());
            world.getServer().runCommand("kill @e[tag=nova_hud_vehicle]");
            stage="adventure-manual-vanilla-bow-use";
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,new ItemStack(Items.BOW));p.getInventory().setItem(9,new ItemStack(Items.ARROW,16));p.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->client.player.getMainHandItem().is(Items.BOW));context.runOnClient(client->{client.player.getInventory().setSelectedSlot(0);client.player.setXRot(-80);});set("bow-charge","warning-percent",100);
            context.getInput().holdKey(options->options.keyUse);context.waitFor(client->client.player.isUsingItem() && client.player.getTicksUsingItem()>=20 && hud.lines("bow-charge").size()==4 && hud.lines("bow-charge").get(1).equals("! Bogenkurve 100 %"));
            set("bow-charge","draw-guide",true);context.waitFor(client->hud.lines("bow-charge").getLast().contains("noch 0 lokale Ticks"));context.runOnClient(client->check(client.player.isUsingItem() && hud.lines("bow-charge").getLast().contains("ab 20 Ticks"),"bow guide reaches nominal target without releasing Vanilla use"));
            context.waitFor(client->hud.frames("bow-charge")>0);context.takeScreenshot("nova-adventure-bow-charge");
            // Only the fixture releases use; production module never calls releaseUsingItem.
            context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->!client.player.isUsingItem() && hud.lines("bow-charge").isEmpty());
            stage="adventure-viewport-privacy-and-disable-cleanup";
            for(String id:AdventureHudModules.IDS){set(id,"hud-x",100d);set(id,"hud-y",100d);}
            context.waitTicks(3);context.runOnClient(client->{for(String id:List.of("item-counter","experience-hud","weather-hud","movement-odometer")){var b=hud.bounds(id);check(b!=null && b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"adventure runtime clips normalized card: "+id);}});
            context.takeScreenshot("nova-six-adventure-instruments");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);
            var hidden=context.computeOnClient(client->AdventureHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->check(hidden.equals(AdventureHudModules.IDS.stream().map(hud::frames).toList()),"six adventure cards inherit F1 gate"));
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.runOnClient(client->{setting("hud-privacy","nova-hud",true);modules().enable("hud-privacy");});context.waitTicks(2);
            var privateFrames=context.computeOnClient(client->AdventureHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->check(privateFrames.equals(AdventureHudModules.IDS.stream().map(hud::frames).toList()),"six adventure cards inherit Nova privacy wrapper"));
            context.runOnClient(client->{modules().disable("hud-privacy");for(String id:AdventureHudModules.IDS){modules().disable(id);check(hud.lines(id).isEmpty() && hud.bounds(id)==null,"disable clears adventure card: "+id);}check(hud.counts()==null && hud.itemReads()==0 && hud.maxItemReads()==37 && hud.odometer().accepted()==0,"all bounded item/travel snapshots cleared");check(client.keyboardHandler.getClipboard().equals(clipboard),"adventure instruments never write clipboard");});
            context.runOnClient(client->check(hud.weatherLog().size()==0 && hud.mountMeter().windows()==0 && hud.checkpoints().entries().isEmpty(),"adventure tools disable clears bounded journals and mount references"));
            System.out.println("UNKNOWN_NOVA_ADVENTURE_TOOLS_WORLD_PASS: six tools executed: six-type single-pass reserves/inclusive threshold and36/37-read cap, actual received XP goal, observed clear/rain journal, own mounted position intervals, nominal bow ticks without release, actual one-shot checkpoint review/resize invalidation/history-only clear and frozen no-export details; default restoration and cleanup, no physical-input/forecast/server-ready/travel-authority proof");
            check(attempts()==clicks,"six passive instruments never create inventory clicks");
            System.out.println("UNKNOWN_NOVA_ADVENTURE_WORLD_PASS: six actual independently default-off/unbound modules, six item selections with component variants/exact36-or37 read caps, received XP/weather, own pig mount/health and optional motion, synthetic Vanilla bow hold/full curve/manual release, actual eligible walking plus GUI-gap/large-correction/mount odometer gates, clipped HUD/F1/Nova privacy/disable cleanup; no physical input/projectile/server timing or natural-travel statistics proof");
        }finally{
            context.getInput().releaseKey(options->options.keyUp);context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);
            context.runOnClient(client->{for(String id:AdventureHudModules.IDS)if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");var original=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);for(var definition:modules().definitions())if(AdventureHudModules.IDS.contains(definition.id()) || definition.id().equals("hud-privacy"))for(var v:definition.settings()){String value=original.get("setting."+definition.id()+"."+v.id());if(v.value() instanceof Boolean)setting(definition.id(),v.id(),Boolean.parseBoolean(value.substring(2)));else if(v.value() instanceof Integer)setting(definition.id(),v.id(),Integer.parseInt(value.substring(2)));else setting(definition.id(),v.id(),Double.parseDouble(value.substring(2)));}check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"adventure combined fixture restores exact profile without loading unrelated timers or requiring unrelated modules disabled");});
        }
    }
    /** Invoke actual private Vanilla entrypoints solely inside a disposable test, while Freecam must cancel them. */
    private static Object freecamVanillaCall(Object instance,String name)throws Exception{
        var method=java.util.Arrays.stream(instance.getClass().getDeclaredMethods()).filter(m->m.getName().equals(name)).findFirst().orElseThrow();method.setAccessible(true);var types=method.getParameterTypes();Object[] args=new Object[types.length];for(int i=0;i<types.length;i++){if(types[i]==boolean.class)args[i]=true;else if(types[i]==float.class)args[i]=0f;else throw new IllegalStateException("Unexpected Vanilla test entrypoint signature: "+method);}return method.invoke(instance,args);
    }
    private void testFullAimAssist(){
        stage="full-reference-aim-assist";var aim=nova.aimAssistFeature();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var original=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);var position=context.computeOnClient(client->client.player.position());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());
        var targets=new java.util.ArrayList<net.minecraft.client.player.RemotePlayer>();
        world.getServer().runOnServer(server->server.overworld().getChunk(6,6)); // Explicit disposable fixture load, never a production aim scan.
        world.getServer().runCommand("gamemode creative @a");world.getServer().runCommand("fill 98 200 98 104 200 105 minecraft:stone");world.getServer().runCommand("fill 98 201 98 104 204 105 minecraft:air");world.getServer().runCommand("tp @a 100.5 201 100.5 0 0");context.waitFor(client->client.player.position().distanceToSqr(new net.minecraft.world.phys.Vec3(100.5,201,100.5))<.1);context.waitTicks(3);context.setScreen(()->null);
        try{
            context.runOnClient(client->{
                for(int n=0;n<2;n++){var t=new net.minecraft.client.player.RemotePlayer(client.level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"NovaAim"+n));int localId=-2_000_000_000+n;while(client.level.getEntity(localId)!=null)localId++;t.setId(localId);t.setNoGravity(true);t.setPos(client.player.getX()+(n==0?.15:1.4),client.player.getY(),client.player.getZ()+(n==0?2.8:1.2));client.level.addEntity(t);targets.add(t);}
                setting("aim-assist","everything",true);setting("aim-assist","fov",360d);setting("aim-assist","range",3.2d);
                check((Integer)modules().definitions().stream().filter(d->d.id().equals("aim-assist")).findFirst().orElseThrow().settings().stream().filter(v->v.id().equals("aim-part")).findFirst().orElseThrow().value()==1,"reference default aim part is torso, not head");
                client.player.setYRot(0);client.player.setXRot(0);
            });context.waitTicks(3);int before=context.computeOnClient(client->aim.turns());enable("aim-assist");context.waitFor(client->aim.turns()>before);
            context.runOnClient(client->{
                check(aim.frames()>0 && aim.target()==targets.get(0),"real frame hook acquires best FOV player and turns view");
                modules().disable("aim-assist");setting("aim-assist","target-mode",1);client.player.setYRot(0);client.player.setXRot(0);modules().enable("aim-assist");AimAssistModule.renderFrame(1);check(aim.target()==targets.get(1),"closest mode selects nearer player rather than smaller FOV");
                var near=targets.get(1);near.setPos(client.player.getX(),client.player.getY(),client.player.getZ()+3.8);aim.preferTarget(near);AimAssistModule.renderFrame(1);check(aim.target()==near,"preferred/retained target survives the reference extra one-block range");
                near.setPos(client.player.getX(),client.player.getY(),client.player.getZ()+4.3);AimAssistModule.renderFrame(1);check(aim.target()==targets.get(0),"out-of-retain-range target is reacquired from normal range");near.setHealth(0);
                int turns=aim.turns();aim.setCombatBusy(true);AimAssistModule.renderFrame(1);check(aim.turns()==turns,"combat busy integration pauses aim");aim.setCombatBusy(false);
                client.options.keyUse.setDown(true);AimAssistModule.renderFrame(1);check(aim.turns()==turns && aim.target()==null,"manual use input clears tracking without turning");client.options.keyUse.setDown(false);
                setting("aim-assist","everything",false);
                var items=List.of(Items.DIAMOND_SWORD,Items.DIAMOND_AXE,Items.MACE,Items.TRIDENT);var keys=List.of("swords","axes","mace","spears-and-tridents");
                for(int n=0;n<items.size();n++){check(aim.allowsItem(new ItemStack(items.get(n))),"default weapon filter permits family");setting("aim-assist",keys.get(n),false);check(!aim.allowsItem(new ItemStack(items.get(n))),"disabled weapon family rejected");setting("aim-assist",keys.get(n),true);}
                int spearCount=0;for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM){var stack=new ItemStack(item);if(stack.is(net.minecraft.tags.ItemTags.SPEARS)){spearCount++;check(aim.allowsItem(stack),"spear tag family allowed");setting("aim-assist","spears-and-tridents",false);check(!aim.allowsItem(stack),"spear tag family disabled");setting("aim-assist","spears-and-tridents",true);}}check(spearCount>0,"real registry has spear-tag fixtures");
                check(!aim.allowsItem(ItemStack.EMPTY)&&!aim.allowsItem(new ItemStack(Items.STONE)),"everything off rejects empty/nonweapon");setting("aim-assist","everything",true);check(aim.allowsItem(ItemStack.EMPTY),"everything includes empty hand");
                modules().enable("freecam");turns=aim.turns();AimAssistModule.renderFrame(1);check(aim.turns()==turns,"freecam input ownership suppresses aim");modules().disable("freecam");
            });
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));int paused=context.computeOnClient(client->aim.turns());context.waitTicks(3);context.runOnClient(client->check(aim.turns()==paused,"actual GUI pauses aim frames"));context.setScreen(()->null);
            world.getServer().runCommand("fill 99 201 102 102 204 102 minecraft:stone");context.waitFor(client->client.level.getBlockState(new net.minecraft.core.BlockPos(100,202,102)).is(net.minecraft.world.level.block.Blocks.STONE));
            context.runOnClient(client->{client.player.setYRot(0);client.player.setXRot(0);aim.preferTarget(targets.get(0));AimAssistModule.renderFrame(1);check(aim.target()==null,"collider sightline rejects obstructed player");setting("aim-assist","through-walls",true);AimAssistModule.renderFrame(1);check(aim.target()==targets.get(0),"through-walls switch enables otherwise obstructed player");
                float last=-1;for(int part=0;part<3;part++){setting("aim-assist","aim-part",part);client.player.setYRot(0);client.player.setXRot(0);aim.setCombatBusy(true);AimAssistModule.renderFrame(1);aim.setCombatBusy(false);AimAssistModule.renderFrame(1);float pitch=client.player.getXRot();check(pitch>last,"head/torso/legs produce ordered actual pitch changes");last=pitch;}
                setting("aim-assist","range",0d);int count=aim.turns();AimAssistModule.renderFrame(1);check(aim.turns()==count&&aim.target()==null,"zero range clears tracking");modules().disable("aim-assist");check(aim.target()==null,"disable clears retained target");
            });
            System.out.println("UNKNOWN_NOVA_AIM_WORLD_PASS: actual frame-hook turn, both target modes, retained/preferred target and range margin, combat/use/GUI/freecam guards, weapon family switches, sightline/through-walls, three aim heights, zero range and disable cleanup; local synthetic RemotePlayer fixtures, not external combat/physical mouse evidence");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{client.options.keyUse.setDown(false);if(modules().state("aim-assist")==ModuleRegistry.State.ENABLED)modules().disable("aim-assist");if(modules().state("freecam")==ModuleRegistry.State.ENABLED)modules().disable("freecam");for(var t:targets)t.discard();for(var d:modules().definitions())if(d.id().equals("aim-assist"))for(var v:d.settings()){String value=original.get("setting.aim-assist."+v.id()).substring(2);if(v.value() instanceof Boolean)setting(d.id(),v.id(),Boolean.parseBoolean(value));else if(v.value() instanceof Integer)setting(d.id(),v.id(),Integer.parseInt(value));else setting(d.id(),v.id(),Double.parseDouble(value));}check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"aim fixture restores exact profile");});world.getServer().runCommand("fill 99 201 102 102 204 102 minecraft:air");world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z);world.getServer().runCommand("gamemode "+mode.getName()+" @a");context.waitTicks(3);
        }
    }
    private void testFullFly(){
        stage="full-reference-fly";var fly=nova.flyFeature();var position=context.computeOnClient(client->client.player.position());var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        world.getServer().runCommand("gamemode survival @a");world.getServer().runCommand("tp @a 100.5 210 100.5");context.waitFor(client->!client.player.getAbilities().mayfly);context.setScreen(()->null);
        try{
            enable("fly");context.waitFor(client->FlyModule.active()&&client.player.getAbilities().mayfly&&client.player.getAbilities().flying);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();check(p.getAbilities().mayfly&&p.getAbilities().flying,"hosted own-server flight granted on server thread");
                var packed=FlyModule.abilitiesForSave(p,p.getAbilities());var saved=new net.minecraft.world.entity.player.Abilities();saved.apply(packed);check(!saved.mayfly&&!saved.flying,"serialized survival baseline excludes temporary flight");check(p.getAbilities().mayfly&&p.getAbilities().flying,"save projection never mutates live flags");int count=fly.saveFilters();server.getPlayerList().saveAll();check(fly.saveFilters()>count,"actual vanilla player save invokes required abilities redirect");
            });
            double start=context.computeOnClient(client->client.player.getY());context.getInput().holdKey(options->options.keyJump);context.waitTicks(8);context.getInput().releaseKey(options->options.keyJump);context.runOnClient(client->check(client.player.getY()>start+.1,"vanilla jump flight control raises actual local player"));double top=context.computeOnClient(client->client.player.getY());context.getInput().holdKey(options->options.keyShift);context.waitTicks(8);context.getInput().releaseKey(options->options.keyShift);context.runOnClient(client->check(client.player.getY()<top-.1,"vanilla sneak flight control lowers actual local player"));
            context.runOnClient(client->{modules().disable("fly");check(!FlyModule.active()&&!client.player.getAbilities().mayfly&&!client.player.getAbilities().flying,"disable restores survival client flags");});context.waitTicks(3);world.getServer().runOnServer(server->{var a=server.getPlayerList().getPlayers().getFirst().getAbilities();check(!a.mayfly&&!a.flying,"disable restores hosted server flags");});
            enable("fly");context.waitFor(client->client.player.getAbilities().mayfly);world.getServer().runCommand("gamemode spectator @a");context.waitFor(client->client.player.isSpectator());context.waitTicks(3);context.runOnClient(client->{modules().disable("fly");check(client.player.getAbilities().mayfly&&client.player.getAbilities().flying,"mode change restores spectator baseline rather than stale survival flags");});context.waitTicks(2);world.getServer().runOnServer(server->{var a=server.getPlayerList().getPlayers().getFirst().getAbilities();check(a.mayfly&&a.flying,"server restoration respects changed spectator mode");});
            context.runOnClient(client->{modules().enable("fly");modules().disable("fly");modules().enable("fly");modules().disable("fly");check(!FlyModule.active(),"rapid toggles close superseded sessions");});context.waitTicks(2);
            context.runOnClient(client->check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"flight sessions persist no enabled/ability state in profiles"));
            System.out.println("UNKNOWN_NOVA_FLY_WORLD_PASS: actual hosted own-player server grant, live Vanilla ascend/descend controls, save baseline projection plus actual player-save redirect, client/server restore, changed game-mode baseline and rapid toggles; no remote-server permission/anti-cheat acceptance");
        }finally{
            context.getInput().releaseKey(options->options.keyJump);context.getInput().releaseKey(options->options.keyShift);context.runOnClient(client->{if(modules().state("fly")==ModuleRegistry.State.ENABLED)modules().disable("fly");});world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z);context.waitTicks(3);
        }
    }
    private void testFullFreecam(){
        stage="full-reference-freecam";var camera=nova.freecamFeature();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int clicks=attempts();
        var mode=context.computeOnClient(client->client.gameMode.getPlayerMode());boolean[] flags=context.computeOnClient(client->new boolean[]{client.player.getAbilities().mayfly,client.player.getAbilities().flying});float[] rotation=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        world.getServer().runCommand("gamemode creative @a");world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().flying=true;p.onUpdateAbilities();p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);});context.waitFor(client->client.player.getAbilities().flying);context.waitTicks(4);
        try{
            context.setScreen(()->null);context.runOnClient(client->{check(modules().state("freecam")==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound("freecam"),"freecam default off/unbound before real activation");});
            var savedInput=context.computeOnClient(client->client.player.input);var body=context.computeOnClient(client->client.player.position());var ownAngles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});int selected=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());boolean[] activeFlags=context.computeOnClient(client->new boolean[]{client.player.getAbilities().mayfly,client.player.getAbilities().flying});
            enable("freecam");context.waitFor(client->FreecamModule.active()&&camera.counters()[0]>0&&camera.counters()[6]>0);
            context.runOnClient(client->{check(camera.ownsInput() && client.player.input!=savedInput,"freecam owns a separate neutral input lease");client.player.input.makeJump();client.player.input.tick();check(client.player.input.keyPresses.equals(net.minecraft.world.entity.player.Input.EMPTY),"freecam neutralizes auto-jump and movement input");FreecamModule.turn(client.player,1200,-100);check(client.player.getYRot()==ownAngles[0]&&client.player.getXRot()==ownAngles[1],"freecam mouse delta changes camera only, never body angles");});
            var origin=context.computeOnClient(client->camera.position());context.getInput().holdKey(options->options.keyUp);context.getInput().holdKey(options->options.keyJump);context.waitTicks(5);context.getInput().releaseKey(options->options.keyUp);context.getInput().releaseKey(options->options.keyJump);
            context.runOnClient(client->{check(camera.position().distanceTo(origin)>1 && client.player.position().distanceTo(body)<1e-3,"freecam actually moves detached camera while local body stays put");check(client.player.getAbilities().mayfly==activeFlags[0] && client.player.getAbilities().flying==activeFlags[1],"freecam leaves settled fixture ability flags untouched");check(client.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.MISS && client.crosshairPickEntity==null,"freecam clears both Vanilla target surfaces");});world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().position().distanceTo(body)<1e-3,"freecam camera movement never moves authoritative server body"));
            set("freecam","speed",2d);set("freecam","boost",4d);context.getInput().holdKey(options->options.keySprint);context.getInput().holdKey(options->options.keyRight);context.waitTicks(2);context.getInput().releaseKey(options->options.keyRight);context.getInput().releaseKey(options->options.keySprint);
            context.runOnClient(client->{
                var actions=new java.util.ArrayList<net.minecraft.client.KeyMapping>(List.of(client.options.keyAttack,client.options.keyUse,client.options.keyPickItem,client.options.keyDrop,client.options.keySwapOffhand));actions.addAll(java.util.Arrays.asList(client.options.keyHotbarSlots));
                for(var action:actions){action.setDown(true);net.minecraft.client.KeyMapping.click(net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(action));}
                try{freecamVanillaCall(client,"handleKeybinds");check(Boolean.FALSE.equals(freecamVanillaCall(client,"startAttack")),"actual Vanilla startAttack is cancelled by freecam");freecamVanillaCall(client,"startUseItem");freecamVanillaCall(client,"continueAttack");freecamVanillaCall(client,"pickBlockOrEntity");freecamVanillaCall(client,"pick");}catch(Exception failure){throw new AssertionError("Freecam actual interaction gates",failure);}
                for(var action:actions)check(!action.isDown()&&!action.consumeClick(),"freecam drains held and queued action: "+action.getName());
                check(client.player.getInventory().getSelectedSlot()==selected && client.player.inventoryMenu.getCarried().isEmpty() && clicks==nova.inventoryFeatures().attempts(),"freecam action gates preserve hotbar/cursor/inventory action count");
                var eye=client.player.getEyePosition();check(FreecamModule.hideBody(client.player,eye.x,eye.y,eye.z)&&!FreecamModule.hideBody(client.player,eye.x+20,eye.y,eye.z),"freecam own body hidden near actual camera but visible away");check(FreecamModule.blockHand()&&FreecamModule.blockOverlays(),"freecam hand/body-overlay gates active (direct bridge probes, not pixel proof)");
            });
            context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));var stopped=context.computeOnClient(client->camera.position());context.getInput().holdKey(options->options.keyUp);context.waitTicks(4);context.getInput().releaseKey(options->options.keyUp);context.runOnClient(client->check(camera.position().equals(stopped),"freecam pauses camera motion in real GUI"));context.setScreen(()->null);context.takeScreenshot("nova-freecam-full-reference");
            context.runOnClient(client->{modules().disable("freecam");check(!FreecamModule.active()&&!camera.ownsInput()&&client.player.input==savedInput && camera.position().equals(net.minecraft.world.phys.Vec3.ZERO),"freecam disable restores exact input and clears camera coordinates");check(!FreecamModule.blockHand()&&!FreecamModule.blockOverlays()&&!FreecamModule.blockAction(),"freecam gates delegate when disabled");});
            // An unrelated input owner must not be overwritten by stale cleanup.
            enable("freecam");context.runOnClient(client->{client.player.input=savedInput;});context.waitTicks(2);context.runOnClient(client->check(modules().state("freecam")==ModuleRegistry.State.DISABLED && client.player.input==savedInput,"freecam input ownership loss disables without overwriting replacement"));
            // Refuse activation without releasing an in-progress Vanilla use action.
            var held=new java.util.concurrent.atomic.AtomicReference<ItemStack>();
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();int slot=p.getInventory().getSelectedSlot();held.set(p.getInventory().getItem(slot).copy());p.getInventory().setItem(slot,new ItemStack(Items.SHIELD));p.inventoryMenu.broadcastChanges();});
            try{
                context.waitFor(client->client.player.getMainHandItem().is(Items.SHIELD));context.runOnClient(client->client.player.setXRot(-80));context.waitTicks(2);context.getInput().holdKey(options->options.keyUse);context.waitFor(client->client.player.isUsingItem());enable("freecam");context.waitTicks(2);
                context.runOnClient(client->check(modules().state("freecam")==ModuleRegistry.State.DISABLED&&!FreecamModule.active()&&client.player.isUsingItem()&&client.player.input==savedInput,"freecam refuses real manual item use without releasing it or taking input"));
            }finally{
                context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->!client.player.isUsingItem());world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(p.getInventory().getSelectedSlot(),held.get());p.inventoryMenu.broadcastChanges();});context.waitTicks(2);
            }
            context.runOnClient(client->check(clipboard.equals(client.keyboardHandler.getClipboard()),"freecam never writes clipboard"));
            System.out.println("UNKNOWN_NOVA_FREECAM_WORLD_PASS: complete audited Donut camera module (not HUD substitute): real render camera/terrain hooks, speed/boost/normalized multi-axis motion, body/server-position and rotation isolation, actual Vanilla attack/use/pick/drain cancellations, body-near-camera and hand/overlay bridge probes, GUI pause, exact input restoration/ownership loss and cleanup. Synthetic input/software extraction, not physical mouse/pixel/GPU/server-wide proof");
        }finally{
            context.getInput().releaseKey(options->options.keyUp);context.getInput().releaseKey(options->options.keyJump);context.getInput().releaseKey(options->options.keyRight);context.getInput().releaseKey(options->options.keySprint);context.setScreen(()->null);context.runOnClient(client->{if(modules().state("freecam")==ModuleRegistry.State.ENABLED)modules().disable("freecam");setting("freecam","speed",Double.parseDouble(values.get("setting.freecam.speed").substring(2)));setting("freecam","boost",Double.parseDouble(values.get("setting.freecam.boost").substring(2)));client.player.setYRot(rotation[0]);client.player.setXRot(rotation[1]);check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"freecam fixture restores exact profile");});
            world.getServer().runCommand("gamemode "+mode.getName()+" @a");world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getAbilities().mayfly=flags[0];p.getAbilities().flying=flags[1];p.onUpdateAbilities();});context.waitTicks(3);
        }
    }
    private void testSixSurvivalModules(){
        stage="six-new-survival-modules";var hud=nova.survivalHudFeatures();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);int clicks=attempts();String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        var slots=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET);var saved=new ArrayList<ItemStack>();var savedEffects=new ArrayList<net.minecraft.world.effect.MobEffectInstance>();
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(var slot:slots)saved.add(p.getItemBySlot(slot).copy());for(var e:p.getActiveEffects())savedEffects.add(new net.minecraft.world.effect.MobEffectInstance(e));var helmet=new ItemStack(Items.DIAMOND_HELMET);helmet.setDamageValue(helmet.getMaxDamage()-5);p.setItemSlot(EquipmentSlot.HEAD,helmet);p.inventoryMenu.broadcastChanges();});
        world.getServer().runCommand("effect give @a minecraft:luck 60 1 true");
        try{
            context.setScreen(()->null);context.runOnClient(client->{for(String id:SurvivalHudModules.IDS){check(modules().state(id)==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound(id),"survival module default-off/unbound: "+id);modules().enable(id);}client.player.setYRot(-90);client.player.setXRot(-15);});
            context.waitFor(client->hud.lines("armor-condition").stream().anyMatch(s->s.contains("Rest 5 /")) && hud.lines("effect-timers").stream().anyMatch(s->s.contains("minecraft:luck")));
            context.runOnClient(client->{var helmet=client.player.getItemBySlot(EquipmentSlot.HEAD);check(hud.reads("armor-condition")==4 && hud.lines("armor-condition").containsAll(dev.unknownnova.core.features.combined.SurvivalHudRules.armor("Kopf","minecraft:diamond_helmet",helmet.getDamageValue(),helmet.getMaxDamage(),10)),"armor module received exact durability and four-slot cap");check(hud.reads("effect-timers")<=33 && hud.lines("effect-timers").stream().anyMatch(s->s.contains("Stufe 2")),"effects module received luck level with33-probe bound");});
            set("armor-condition","warning-percent",0);context.waitFor(client->hud.lines("armor-condition").stream().noneMatch(s->s.contains("WARNUNG")));set("armor-condition","warning-percent",10);set("effect-timers","rows",1);context.waitTicks(2);context.runOnClient(client->check(hud.lines("effect-timers").size()<=5,"effects one-row option bounds rendered rows"));set("effect-timers","rows",4);
            context.runOnClient(client->{var p=client.player;check(hud.lines("air-supply").containsAll(dev.unknownnova.core.features.combined.SurvivalHudRules.air(p.getAirSupply(),p.getMaxAirSupply(),p.isEyeInFluid(net.minecraft.tags.FluidTags.WATER),true)),"air module reflects actual own air and eye-fluid state");});set("air-supply","bubbles",false);context.waitFor(client->hud.lines("air-supply").stream().noneMatch(s->s.contains("Nominale Blasen")));set("air-supply","bubbles",true);
            set("heading-hud","vector",true);context.waitFor(client->hud.lines("heading-hud").stream().anyMatch(s->s.contains("Einheitsvektor")));context.runOnClient(client->check(hud.lines("heading-hud").containsAll(dev.unknownnova.core.features.combined.SurvivalHudRules.heading(client.player.getYRot(),client.player.getXRot(),true)),"heading module matches own negative-yaw vector arithmetic"));set("heading-hud","vector",false);
            context.runOnClient(client->check(client.player.getLastDeathLocation().isPresent(),"earlier real server kill/respawn supplies own recovery field"));
            context.waitFor(client->hud.lines("recovery-position").stream().anyMatch(s->s.contains("Letzter empfangener Todesort")));
            context.runOnClient(client->{var p=client.player;var d=p.getLastDeathLocation().orElseThrow();check(hud.lines("recovery-position").containsAll(dev.unknownnova.core.features.combined.SurvivalHudRules.recovery(d.dimension().identifier().toString(),d.pos().getX(),d.pos().getY(),d.pos().getZ(),client.level.dimension().identifier().toString(),p.getX(),p.getY(),p.getZ(),true)),"recovery module matches own received death field, not grave or item presence");});set("recovery-position","horizontal",false);context.waitTicks(2);set("recovery-position","horizontal",true);
            context.runOnClient(client->client.player.resetAttackStrengthTicker());context.waitTicks(1);context.runOnClient(client->check(client.player.getAttackStrengthScale(0f)<1,"controlled fixture resets local attack signal without target/attack"));context.waitFor(client->hud.lines("attack-cooldown").stream().anyMatch(s->s.equals("Marke 100 % · erreicht")));set("attack-cooldown","threshold-percent",0);context.waitFor(client->hud.lines("attack-cooldown").contains("Marke 0 % · erreicht"));set("attack-cooldown","threshold-percent",100);
            for(String id:SurvivalHudModules.IDS){set(id,"hud-x",100d);set(id,"hud-y",100d);}context.waitTicks(3);context.runOnClient(client->{for(String id:SurvivalHudModules.IDS){var b=hud.bounds(id);check(hud.frames(id)>0 && b!=null && b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"survival module live HUD clipped at viewport: "+id);}});context.takeScreenshot("nova-six-survival-modules");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);var hidden=context.computeOnClient(client->SurvivalHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->check(hidden.equals(SurvivalHudModules.IDS.stream().map(hud::frames).toList()),"six survival modules inherit F1 suppression"));context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.runOnClient(client->{setting("hud-privacy","nova-hud",true);modules().enable("hud-privacy");});context.waitTicks(2);var privacy=context.computeOnClient(client->SurvivalHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->{check(privacy.equals(SurvivalHudModules.IDS.stream().map(hud::frames).toList()),"six survival modules inherit Nova privacy");modules().disable("hud-privacy");check(clicks==nova.inventoryFeatures().attempts() && clipboard.equals(client.keyboardHandler.getClipboard()) && client.player.inventoryMenu.getCarried().isEmpty(),"survival modules never click inventory, touch cursor or write clipboard");});
            System.out.println("UNKNOWN_NOVA_SURVIVAL_MODULES_WORLD_PASS: six default-off independent modules, received four-slot armor/effects/own air and real-respawn death position, negative-yaw vector and controlled local strength-reset fixture, own-only bounded reads, clipped HUD/F1/privacy and disable/profile restoration; not natural drowning, actual attack/damage, grave existence, physical input or server timing proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{for(String id:SurvivalHudModules.IDS){if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);check(hud.lines(id).isEmpty() && hud.bounds(id)==null && hud.reads(id)==0,"survival disable clears own snapshots: "+id);}if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");for(var d:modules().definitions())if(SurvivalHudModules.IDS.contains(d.id())||d.id().equals("hud-privacy"))for(var v:d.settings()){String text=values.get("setting."+d.id()+"."+v.id()).substring(2);if(v.value() instanceof Boolean)setting(d.id(),v.id(),Boolean.parseBoolean(text));else if(v.value() instanceof Integer)setting(d.id(),v.id(),Integer.parseInt(text));else setting(d.id(),v.id(),Double.parseDouble(text));}client.player.setYRot(angles[0]);client.player.setXRot(angles[1]);check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"survival fixture restores exact profile");});
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int i=0;i<4;i++)p.setItemSlot(slots.get(i),saved.get(i));p.removeAllEffects();for(var e:savedEffects)p.addEffect(new net.minecraft.world.effect.MobEffectInstance(e));p.inventoryMenu.broadcastChanges();});context.waitTicks(3);
        }
    }
    private void testSixItemModules(){
        stage="six-new-item-modules";var hud=nova.itemHudFeatures();byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int clicks=attempts();
        var original=new java.util.ArrayList<ItemStack>();ItemStack[] off={ItemStack.EMPTY};int[] selected={0};float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();selected[0]=p.getInventory().getSelectedSlot();for(int i=0;i<36;i++)original.add(p.getInventory().getItem(i).copy());off[0]=p.getOffhandItem().copy();for(int i=0;i<36;i++)p.getInventory().setItem(i,ItemStack.EMPTY);p.getInventory().setSelectedSlot(0);p.getInventory().setItem(0,new ItemStack(Items.BREAD,3));p.getInventory().setItem(1,new ItemStack(Items.ARROW,20));p.getInventory().setItem(2,new ItemStack(Items.SPECTRAL_ARROW,5));p.getInventory().setItem(3,new ItemStack(Items.TIPPED_ARROW,7));p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.ARROW,4));p.inventoryMenu.broadcastChanges();});
        try{
            context.setScreen(()->null);context.runOnClient(client->{client.player.getInventory().setSelectedSlot(0);for(String id:ItemHudModules.IDS){check(modules().state(id)==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound(id),"new item module starts disabled/unbound: "+id);modules().enable(id);}});
            context.waitFor(client->hud.lines("food-info").stream().anyMatch(line->line.contains("minecraft:bread")) && hud.lines("ammo-reserve").stream().anyMatch(line->line.contains("Gesamt 36")));
            context.runOnClient(client->{var food=client.player.getMainHandItem().get(DataComponents.FOOD);check(hud.lines("food-info").containsAll(dev.unknownnova.core.features.combined.ItemHudRules.food("minecraft:bread",food.nutrition(),(double)food.saturation(),true)),"food module matches received bread component");check(hud.reads("ammo-reserve")==37,"ammo module bounds inventory plus offhand reads at37");});
            set("ammo-reserve","offhand",false);context.waitFor(client->hud.lines("ammo-reserve").stream().anyMatch(line->line.contains("Gesamt 32")));context.runOnClient(client->check(hud.reads("ammo-reserve")==36,"ammo optional offhand exclusion uses36 reads"));set("ammo-reserve","offhand",true);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();var sword=new ItemStack(Items.DIAMOND_SWORD);var registry=server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);sword.enchant(registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS),3);sword.enchant(registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),2);p.getInventory().setItem(0,sword);p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->hud.lines("enchantment-hud").stream().anyMatch(line->line.contains("minecraft:sharpness · Stufe 3")) && hud.enchantmentEntries()==2);set("enchantment-hud","rows",1);context.waitFor(client->hud.lines("enchantment-hud").stream().anyMatch(line->line.contains("Weitere Werte ausgeblendet")));set("enchantment-hud","rows",3);
            context.runOnClient(client->check(hud.reads("enchantment-hud")==1 && hud.enchantmentEntries()<=33,"enchantment module bounds one own hand and33-entry lookahead"));
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();var nested=new ItemStack(Items.SHULKER_BOX);nested.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND,32))));var box=new ItemStack(Items.SHULKER_BOX);box.set(DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE,64),new ItemStack(Items.DIRT,2),nested)));p.getInventory().setItem(0,box);p.inventoryMenu.broadcastChanges();});
            context.waitFor(client->hud.lines("container-summary").stream().anyMatch(line->line.contains("3 belegt · 67 Items")));context.runOnClient(client->check(hud.reads("container-summary")==28 && hud.lines("container-summary").stream().noneMatch(line->line.contains("minecraft:diamond")),"container module samples only first27 slots and never traverses nested diamonds"));set("container-summary","show-types",true);context.waitFor(client->hud.lines("container-summary").contains("minecraft:stone: 64"));set("container-summary","show-types",false);
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(0,new ItemStack(Items.SHIELD));p.inventoryMenu.broadcastChanges();});context.waitFor(client->client.player.getMainHandItem().is(Items.SHIELD));context.runOnClient(client->client.player.setXRot(-80));context.waitTicks(3);
            context.getInput().holdKey(options->options.keyUse);context.waitFor(client->client.player.isUsingItem() && client.player.getTicksUsingItem()>=3 && hud.lines("item-use-hud").stream().anyMatch(line->line.contains("minecraft:shield")));context.runOnClient(client->check(hud.lines("item-use-hud").stream().anyMatch(line->line.contains("Nominale Dauer")) && hud.reads("item-use-hud")==1,"item-use module observes manual shield hold without generating input"));context.getInput().releaseKey(options->options.keyUse);context.waitFor(client->!client.player.isUsingItem());
            set("chunk-position","region",true);context.waitFor(client->hud.lines("chunk-position").stream().anyMatch(line->line.contains("Nominale Region")));context.runOnClient(client->{var pos=client.player.blockPosition();check(hud.lines("chunk-position").containsAll(dev.unknownnova.core.features.combined.ItemHudRules.chunk(pos.getX(),pos.getY(),pos.getZ(),true)) && hud.reads("chunk-position")==0,"chunk module matches own negative-safe arithmetic without chunk reads");});set("chunk-position","region",false);
            context.waitFor(client->ItemHudModules.IDS.stream().allMatch(id->hud.frames(id)>0));
            for(String id:ItemHudModules.IDS){set(id,"hud-x",100d);set(id,"hud-y",100d);}context.waitTicks(3);context.runOnClient(client->{for(String id:ItemHudModules.IDS){var b=hud.bounds(id);check(b!=null && b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"new item card clips viewport: "+id);}check(client.player.getInventory().getSelectedSlot()==0 && client.player.inventoryMenu.getCarried().isEmpty(),"item modules never select slots or touch cursor");});context.takeScreenshot("nova-six-item-modules");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);var hidden=context.computeOnClient(client->ItemHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->check(hidden.equals(ItemHudModules.IDS.stream().map(hud::frames).toList()),"six new modules inherit actual F1 suppression"));context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.runOnClient(client->{setting("hud-privacy","nova-hud",true);modules().enable("hud-privacy");});context.waitTicks(2);var privateFrames=context.computeOnClient(client->ItemHudModules.IDS.stream().map(hud::frames).toList());context.waitTicks(4);context.runOnClient(client->{check(privateFrames.equals(ItemHudModules.IDS.stream().map(hud::frames).toList()),"six new modules inherit Nova HUD privacy");modules().disable("hud-privacy");check(clicks==nova.inventoryFeatures().attempts() && clipboard.equals(client.keyboardHandler.getClipboard()),"six item modules never click inventory or write clipboard");});
            System.out.println("UNKNOWN_NOVA_ITEM_MODULES_WORLD_PASS: six actual new canonical modules, received food/enchantments, bounded first27 container slots without nested traversal,36/37-slot arrow reserve, manual shield use observation, own chunk/region arithmetic, live clipped cards/F1/privacy and inventory/clipboard isolation; no physical input, automation, terrain or server-authority claim");
        }finally{
            context.getInput().releaseKey(options->options.keyUse);context.setScreen(()->null);context.runOnClient(client->{for(String id:ItemHudModules.IDS){if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);check(hud.lines(id).isEmpty() && hud.bounds(id)==null && hud.reads(id)==0,"new item module disable clears snapshots: "+id);}if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");for(var d:modules().definitions())if(ItemHudModules.IDS.contains(d.id()) || d.id().equals("hud-privacy"))for(var v:d.settings()){String text=values.get("setting."+d.id()+"."+v.id()).substring(2);if(v.value() instanceof Boolean)setting(d.id(),v.id(),Boolean.parseBoolean(text));else if(v.value() instanceof Integer)setting(d.id(),v.id(),Integer.parseInt(text));else setting(d.id(),v.id(),Double.parseDouble(text));}client.player.setYRot(angles[0]);client.player.setXRot(angles[1]);check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"new item module fixture restores exact profile");});
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();for(int i=0;i<36;i++)p.getInventory().setItem(i,original.get(i));p.setItemSlot(EquipmentSlot.OFFHAND,off[0]);p.getInventory().setSelectedSlot(selected[0]);p.inventoryMenu.broadcastChanges();});context.waitTicks(3);context.runOnClient(client->client.player.getInventory().setSelectedSlot(selected[0]));
        }
    }
    private void testSixUtilityModules(){
        stage="six-new-utility-modules-live-world";var utilities=nova.utilityHudFeatures();
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var values=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());int requests=context.computeOnClient(client->nova.utilityFeatures().respawnRequests());
        try{
            context.setScreen(()->null);world.getServer().runCommand("give @a minecraft:stone 17");world.getServer().runCommand("give @a minecraft:stick 2");
            context.runOnClient(client->{for(String id:UtilityHudModules.IDS){check(modules().state(id)==ModuleRegistry.State.DISABLED && !nova.bindingFeatures().bound(id),"new utility module starts disabled/unbound: "+id);modules().enable(id);}});
            context.waitFor(client->utilities.inventory()!=null && utilities.inventory().items()>=19 && UtilityHudModules.IDS.stream().allMatch(id->utilities.frames(id)>0));
            // Server-given slots can arrive between Nova's END_CLIENT_TICK and the test callback.
            // Wait for a coherent current observation, then assert in that SAME callback, not next tick.
            context.waitFor(client->{
                var counts=new java.util.ArrayList<Integer>();int stones=0,sticks=0;
                for(int i=0;i<36;i++){var stack=client.player.getInventory().getItem(i);counts.add(stack.isEmpty()?0:stack.getCount());if(stack.is(Items.STONE))stones+=stack.getCount();if(stack.is(Items.STICK))sticks+=stack.getCount();}
                if(stones<17 || sticks<2 || !dev.unknownnova.core.features.combined.UtilityHudRules.inventory(counts).equals(utilities.inventory()))return false;
                check(utilities.inventoryReads()==36 && utilities.maxInventoryReads()==36,"inventory-summary reads exactly own36 slots and matches actual given stack totals without clicks");
                return true;
            });
            context.runOnClient(client->check(UtilityHudModules.IDS.stream().allMatch(id->utilities.lines(id).size()>=3),"all six new actual registered modules publish independent live utility cards"));
            context.waitFor(client->utilities.lines("fps-hud").get(1).equals(dev.unknownnova.core.features.combined.UtilityHudRules.fps(client.getFps())));
            context.waitFor(client->{var info=client.getConnection().getPlayerInfo(client.player.getUUID());return utilities.lines("connection-hud").get(1).equals(dev.unknownnova.core.features.combined.UtilityHudRules.latency(info==null?null:info.getLatency()));});
            testUtilityExtensions();testUtilitySessionTools();testUtilityHudLayoutWorld();testHudWorkflowWorld();stage="six-new-utility-modules-live-world";
            context.getInput().holdKey(options->options.keySprint);context.waitFor(client->(utilities.keyMask()&64)!=0);
            context.runOnClient(client->check(client.options.keySprint.isDown() && utilities.lines("keystrokes").get(2).contains("Sprint ●"),"keystrokes displays actual synthetic-held Vanilla mapping without creating/releasing it"));
            context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));context.waitFor(client->utilities.keyMask()==0);context.getInput().releaseKey(options->options.keySprint);context.setScreen(()->null);
            context.waitFor(client->utilities.elapsedSeconds()>=1,1200);
            context.runOnClient(client->{check(utilities.lines("session-timer").get(1).equals(dev.unknownnova.core.features.combined.UtilityHudRules.duration(utilities.elapsedSeconds())),"session-timer formats live monotonic eligible time");modules().disable("session-timer");check(utilities.elapsedSeconds()==0 && utilities.lines("session-timer").isEmpty(),"session-timer explicit disable resets local elapsed state");modules().enable("session-timer");});
            set("time-changer","time",23456);context.runOnClient(client->modules().enable("time-changer"));
            context.waitFor(client->utilities.lines("world-clock").get(1).equals(dev.unknownnova.core.features.combined.UtilityHudRules.worldClock(client.level.getDefaultClockTime())));
            context.runOnClient(client->{check(!utilities.lines("world-clock").get(1).equals(dev.unknownnova.core.features.combined.UtilityHudRules.worldClock(23456)),"world-clock reads received synchronized clock rather than camera-only time override");modules().disable("time-changer");setting("time-changer","time",Integer.parseInt(values.get("setting.time-changer.time").substring(2)));for(String id:UtilityHudModules.IDS){setting(id,"hud-x",100d);setting(id,"hud-y",100d);}});
            context.waitTicks(3);context.runOnClient(client->{for(String id:UtilityHudModules.IDS){var box=utilities.panel(id);check(box!=null && box.x()>=0 && box.y()>=0 && box.x()+box.width()<=client.getWindow().getGuiScaledWidth() && box.y()+box.height()<=client.getWindow().getGuiScaledHeight(),"utility HUD normalized position clips to actual viewport: "+id);}});
            context.takeScreenshot("nova-six-utility-modules");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->client.gui.hud.isHidden());context.waitTicks(2);
            var hidden=context.computeOnClient(client->UtilityHudModules.IDS.stream().map(utilities::frames).toList());context.waitTicks(4);
            context.runOnClient(client->check(hidden.equals(UtilityHudModules.IDS.stream().map(utilities::frames).toList()),"all six utility cards inherit Vanilla F1 suppression"));context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->!client.gui.hud.isHidden());
            context.runOnClient(client->{setting("hud-privacy","nova-hud",true);modules().enable("hud-privacy");});context.waitTicks(2);
            var privateFrames=context.computeOnClient(client->UtilityHudModules.IDS.stream().map(utilities::frames).toList());context.waitTicks(4);
            context.runOnClient(client->check(privateFrames.equals(UtilityHudModules.IDS.stream().map(utilities::frames).toList()),"all six utility cards use existing Nova HUD privacy gate"));
            context.runOnClient(client->{modules().disable("hud-privacy");setting("hud-privacy","nova-hud",Boolean.parseBoolean(values.get("setting.hud-privacy.nova-hud").substring(2)));for(String id:UtilityHudModules.IDS){modules().disable(id);check(utilities.lines(id).isEmpty() && utilities.panel(id)==null,"explicit disable clears module HUD data: "+id);setting(id,"hud-x",Double.parseDouble(values.get("setting."+id+".hud-x").substring(2)));setting(id,"hud-y",Double.parseDouble(values.get("setting."+id+".hud-y").substring(2)));}check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard) && nova.utilityFeatures().respawnRequests()==requests,"six utility modules retain exact restored profile/clipboard/request count and never activate gameplay modules");});
            System.out.println("UNKNOWN_NOVA_SIX_UTILITY_MODULES_WORLD_PASS: six new separately registered default-off/unbound modules, actual own36-slot stack summary/read cap, Vanilla held mapping and GUI suppression, monotonic local session restart, received clock versus visual override, actual client FPS/own received latency, normalized clipped HUD cards, F1/Nova privacy/disable cleanup and restored profile/clipboard/request isolation; synthetic held input and software screenshots not physical/GPU/TPS proof");
        }finally{
            context.getInput().releaseKey(options->options.keySprint);context.setScreen(()->null);
            context.runOnClient(client->{for(String id:UtilityHudModules.IDS){if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);setting(id,"hud-x",Double.parseDouble(values.get("setting."+id+".hud-x").substring(2)));setting(id,"hud-y",Double.parseDouble(values.get("setting."+id+".hud-y").substring(2)));}if(modules().state("time-changer")==ModuleRegistry.State.ENABLED)modules().disable("time-changer");if(modules().state("hud-privacy")==ModuleRegistry.State.ENABLED)modules().disable("hud-privacy");setting("time-changer","time",Integer.parseInt(values.get("setting.time-changer.time").substring(2)));setting("hud-privacy","nova-hud",Boolean.parseBoolean(values.get("setting.hud-privacy.nova-hud").substring(2)));});
        }
    }
    private void testZoomUnion(){
        stage="zoom-source-mode-union";byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        boolean smoothCamera=context.computeOnClient(client->client.options.smoothCamera);
        double sensitivity=context.computeOnClient(client->client.options.sensitivity().get());
        try{
            context.runOnClient(client->{
                setting("zoom","zoom-model",1);setting("zoom","hold-key",false);setting("zoom","smooth",false);setting("zoom","meteor-factor",6d);modules().enable("zoom");
                check(NovaRendering.fov(80)==(float)(80d/6),"Meteor mode divides received camera FOV by source factor");
                check(NovaRendering.scrollZoom(1) && NovaRendering.fov(80)==(float)(80d/7.5),"Meteor wheel multiplicatively changes transient factor without hotbar action");
                check(NovaRendering.zoomMouseScale()<1 && !NovaRendering.zoomSmoothCamera(true),"Meteor noncinematic mouse uses source cubic sensitivity transfer and bypasses cinematic read");
                check(NovaRendering.hideZoomHands() && !NovaRendering.hideZoomHud(),"Meteor default hands hidden but HUD visible");
                setting("zoom","show-hands",true);check(!NovaRendering.hideZoomHands(),"show-hands releases shared Freecam hand hook");
                setting("zoom","hide-hud",true);check(NovaRendering.hideZoomHands() && NovaRendering.hideZoomHud(),"hide HUD dominates optional visible hands without F1 mutation");
                setting("zoom","cinematic",true);check(NovaRendering.zoomSmoothCamera(false) && NovaRendering.zoomMouseScale()==1,"cinematic mode uses vanilla smoothing instead of sensitivity reduction");
                modules().disable("zoom");check(NovaRendering.fov(80)==80 && NovaRendering.fov(200)==200 && !NovaRendering.hideZoomHud() && !NovaRendering.hideZoomHands(),"instant Meteor exit releases display and input gates and delegates large vanilla FOV exactly");
                setting("zoom","smooth",true);setting("zoom","meteor-factor",2d);modules().enable("zoom");NovaRendering.fov(80);
            });
            context.waitFor(client->NovaRendering.fov(80)==40);
            context.runOnClient(client->{modules().disable("zoom");check(NovaRendering.fov(80)<80,"Meteor disable retains smooth FOV exit tail");});
            context.waitFor(client->NovaRendering.fov(80)==80);
            context.runOnClient(client->{
                setting("zoom","zoom-model",2);setting("zoom","duration-factor",0d);setting("zoom","target-fov",30d);modules().enable("zoom");double base=client.options.fov().get();
                check(NovaRendering.fov(80)==(float)(80*30/base) && NovaRendering.scopedZoom(),"LiquidBounce absolute FOV composes with received camera effects and enables scoped mouse path");
                check(!NovaRendering.scrollZoom(2) && NovaRendering.scrollHotbarZoom(2) && NovaRendering.fov(80)==(float)(80*26/base),"LiquidBounce wheel uses rounded additive angle changes and exact zero-duration target");
                setting("zoom","scroll",false);check(!NovaRendering.scrollHotbarZoom(1),"LiquidBounce scroll switch yields wheel to vanilla");
                setting("zoom","scroll",true);setting("zoom","duration-factor",2d);modules().disable("zoom");
                check(NovaRendering.fov(80)<80 && !NovaRendering.scopedZoom(),"LiquidBounce disable animates FOV but releases scoped mouse immediately");
            });
            context.waitFor(client->NovaRendering.fov(80)==80);
            context.runOnClient(client->{modules().enable("zoom");NovaRendering.fov(80);});
            context.waitFor(client->NovaRendering.fov(80)<79);
            context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));
            context.runOnClient(client->{
                check(NovaRendering.fov(80)==80 && !NovaRendering.scrollZoom(1) && !NovaRendering.hideZoomHud() && !NovaRendering.scopedZoom(),"screen/context loss hard-resets donor animation and yields all input");
                check(client.options.smoothCamera==smoothCamera && client.options.sensitivity().get()==sensitivity,"both donor modes leave stored cinematic and sensitivity options untouched");
            });
            System.out.println("UNKNOWN_NOVA_ZOOM_UNION_WORLD_PASS: live Meteor/LiquidBounce FOV bridges, multiplicative/additive scroll, hands/HUD precedence, mouse gate selection, smooth exits and hard screen reset; no physical wheel/cinematic GPU proof");
        }finally{
            context.runOnClient(client->{modules().disable("zoom");nova.profileFeatures().apply(profile);});context.setScreen(()->null);
        }
    }
    private void testUtilityRespawn(){
        stage="auto-respawn-real-death-delay-and-manual-cancellation";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var original=context.computeOnClient(client->nova.waypointFeatures().book().points());
        var previousSelection=context.computeOnClient(client->nova.waypointFeatures().book().selected());
        context.runOnClient(client->nova.waypointFeatures().book().select(original.getFirst().id()));
        var selected=context.computeOnClient(client->nova.waypointFeatures().book().selected());
        int before=context.computeOnClient(client->nova.utilityFeatures().respawnRequests());
        try{
            context.runOnClient(client->nova.utilityFeatures().respawns().clear());
            set("auto-respawn","delay-ticks",200d);enable("auto-respawn");
            world.getServer().runCommand("kill @a");context.waitForScreen(net.minecraft.client.gui.screens.DeathScreen.class);context.waitTicks(4);
            check(context.computeOnClient(client->nova.utilityFeatures().respawnRequests())==before,"actual death screen does not bypass configured consecutive delay");
            context.runOnClient(client->{client.player.respawn();client.gui.setScreen(null);});
            context.waitFor(client->client.player!=null && client.player.isAlive() && !client.player.isDeadOrDying() && !(client.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen));context.waitTicks(4);
            check(context.computeOnClient(client->nova.utilityFeatures().respawnRequests())==before,"real manual respawn cancels unsent automatic request");
            context.runOnClient(client->check(nova.utilityFeatures().respawns().entries().isEmpty() && nova.waypointFeatures().book().points().equals(original),"manual cancellation creates neither attempt history nor death waypoint"));
            world.getServer().runCommand("tp @a 0.5 200 0.5");context.waitTicks(3);
            context.runOnClient(client->{if(modules().state("auto-respawn")==ModuleRegistry.State.DISABLED)modules().enable("auto-respawn");});
            set("auto-respawn","delay-ticks",40d);
            world.getServer().runCommand("kill @a");context.waitForScreen(net.minecraft.client.gui.screens.DeathScreen.class);context.waitTicks(4);
            check(context.computeOnClient(client->nova.utilityFeatures().respawnRequests())==before,"second actual death starts a fresh nonzero countdown");
            final int firstRequest=before+1;
            context.waitFor(client->nova.utilityFeatures().respawnRequests()==firstRequest && client.player!=null && client.player.isAlive() && !client.player.isDeadOrDying() && !(client.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen),1200);
            context.waitTicks(5);check(context.computeOnClient(client->nova.utilityFeatures().respawnRequests())==before+1,"actual automatic respawn sends exactly one request and does not loop after living confirmation");
            world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().isAlive(),"server independently confirms actual successful respawn"));
            context.runOnClient(client->{
                var history=nova.utilityFeatures().respawns();var entry=history.entries().getFirst();
                check(history.entries().size()==1 && entry.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.OFF && entry.point().x()==0 && entry.point().y()==200 && entry.point().z()==0,"default-off automatic request logs received death position but adds no point");
                check(nova.waypointFeatures().book().points().equals(original),"default death-waypoint flag leaves book unchanged");
                nova.waypointFeatures().book().add("tOD "+(entry.id()+1),"minecraft:overworld",9,64,9);
            });
            set("auto-respawn","death-waypoint",true);set("auto-respawn","delay-ticks",20d);
            byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
            world.getServer().runCommand("tp @a 0.5 200 0.5");context.waitFor(client->client.player.blockPosition().equals(new net.minecraft.core.BlockPos(0,200,0)));
            world.getServer().runCommand("kill @a");final int secondRequest=before+2;
            context.waitFor(client->nova.utilityFeatures().respawnRequests()==secondRequest && client.player!=null && client.player.isAlive() && !client.player.isDeadOrDying() && !(client.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen),1200);context.waitTicks(4);
            context.runOnClient(client->{
                var entry=nova.utilityFeatures().respawns().entries().getFirst();var book=nova.waypointFeatures().book();var point=book.points().getLast();
                check(entry.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.CREATED && point.name().equals("Tod "+entry.id()+"_2"),"opted-in death point uses fresh case-insensitive collision-free name without overwrite");
                check(point.x()==0 && point.y()==200 && point.z()==0 && point.dimension().equals("minecraft:overworld"),"automatic waypoint uses first received dead-position snapshot, not new spawn location");
                check(book.selected().equals(selected) && java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"death point keeps route and profile bytes unchanged");
                for(int i=book.points().size();i<64;i++)book.add("CI Full "+i,"minecraft:overworld",i,64,i);
            });
            world.getServer().runCommand("tp @a 0.5 200 0.5");context.waitFor(client->client.player.blockPosition().equals(new net.minecraft.core.BlockPos(0,200,0)));
            world.getServer().runCommand("kill @a");final int fullRequest=before+3;
            context.waitFor(client->nova.utilityFeatures().respawnRequests()==fullRequest && client.player!=null && client.player.isAlive() && !client.player.isDeadOrDying() && !(client.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen),1200);context.waitTicks(4);
            context.runOnClient(client->{
                var book=nova.waypointFeatures().book();var history=nova.utilityFeatures().respawns();
                check(book.points().size()==64 && history.entries().size()==3 && history.entries().getFirst().waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.UNAVAILABLE,"full book skips automatic point without blocking actual respawn or overwriting points");
                for(var point:book.points())if(point.name().startsWith("CI Full "))book.remove(point.id(),book.revision());
                modules().disable("auto-respawn");check(history.entries().size()==3,"manual disable retains bounded local attempt log until explicit clear/world change");
            });
            context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(nova.registry(),nova.timerFeature()),modules(),modules().definitions().stream().filter(d->d.id().equals("auto-respawn")).findFirst().orElseThrow()));
            context.clickScreenButton("Respawn-Verlauf");context.waitForScreen(RespawnHistoryScreen.class);context.clickScreenButton("Kopieren");
            context.runOnClient(client->check(client.keyboardHandler.getClipboard().contains("minecraft:overworld 0 200 0"),"explicit history copy uses captured death coordinate rather than current spawn"));
            context.clickScreenButton("Wegpunkt …");context.waitForScreen(WaypointEntryScreen.class);
            waypointField("Neuer Wegpunktname","CI Todkopie");context.clickScreenButton("Prüfen");context.clickScreenButton("Bestätigen");context.clickScreenButton("Zurück");context.waitForScreen(RespawnHistoryScreen.class);
            context.runOnClient(client->{var book=nova.waypointFeatures().book();check(book.points().getLast().name().equals("CI Todkopie") && book.points().getLast().y()==200 && book.selected().equals(selected),"history manual waypoint handoff uses existing separate confirmation without changing route");});
            testRespawnHistoryTools();
            // Retain one real local attempt for the later actual PLAY disconnect check.
            context.setScreen(()->null);set("auto-respawn","death-waypoint",false);set("auto-respawn","instant-screen",true);set("auto-respawn","delay-ticks",200d);enable("auto-respawn");
            int screenBefore=context.computeOnClient(client->nova.utilityFeatures().screenRespawnRequests());
            world.getServer().runCommand("tp @a 0.5 200 0.5");context.waitFor(client->client.player.blockPosition().equals(new net.minecraft.core.BlockPos(0,200,0)));
            world.getServer().runCommand("kill @a");final int lastRequest=before+4;
            context.waitFor(client->nova.utilityFeatures().respawnRequests()==lastRequest && client.player!=null && client.player.isAlive() && !client.player.isDeadOrDying() && !(client.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen),80);context.waitTicks(4);
            context.runOnClient(client->{check(nova.utilityFeatures().screenRespawnRequests()==screenBefore+1,"actual Gui.setScreen hook sends immediate request before death screen opens, overriding tick delay; observed hooks="+nova.utilityFeatures().screenRespawnRequests()+", expected="+(screenBefore+1));check(nova.utilityFeatures().respawnRequests()==lastRequest,"screen-open and tick paths share exactly one attempt per real death");});
            System.out.println("UNKNOWN_NOVA_RESPAWN_SCREEN_OPEN_WORLD_PASS: real death intercepted at Gui.setScreen, explicit instant mode overrides200-tick delay, one request shared with tick gate and authoritative living confirmation");
            context.runOnClient(client->check(nova.utilityFeatures().respawns().entries().size()==1,"real post-clear automatic attempt retained for actual disconnect cleanup"));
            System.out.println("UNKNOWN_NOVA_RESPAWN_HISTORY_WORLD_PASS: five real deaths, manual cancellation/no log, default-off then opted-in death snapshot before request, collision-free append without route/profile mutation, full-book nonblocking skip, bounded local attempt log retained on disable, actual history navigation/copy/confirmed manual waypoint and stale clear guards; log is NOT server success acknowledgement or fatal-hit attribution");
            System.out.println("UNKNOWN_NOVA_RESPAWN_WORLD_PASS: actual vanilla deaths, configured delay, manual cancellation then one automatic request per observed death and authoritative living confirmation; no hardcore-world/physical focus/external-server or release proof");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{
                if(modules().state("auto-respawn")==ModuleRegistry.State.ENABLED)modules().disable("auto-respawn");setting("auto-respawn","instant-screen",false);setting("auto-respawn","death-waypoint",false);setting("auto-respawn","delay-ticks",20d);
                var book=nova.waypointFeatures().book();for(var point:book.points())if(original.stream().noneMatch(p->p.id()==point.id()))book.remove(point.id(),book.revision());if(previousSelection.isPresent())book.select(previousSelection.get().id());else book.unselect();client.keyboardHandler.setClipboard(clipboard);
            });
            world.getServer().runCommand("tp @a 0.5 200 0.5");context.waitFor(client->client.player.blockPosition().equals(new net.minecraft.core.BlockPos(0,200,0)));
        }
    }
    private void testProgressAppearance(){
        stage="progress-appearance-live-render-and-both-previews";
        for(int palette=0;palette<3;palette++){
            final int chosen=palette,scale=new int[]{50,150,200}[palette],opacity=new int[]{0,40,100}[palette];
            int before=context.computeOnClient(client->TimerHud.frames());
            context.runOnClient(client->{var model=nova.timerFeature().milestones();model.setScalePercent(scale);model.setPalette(chosen);model.setOpacityPercent(opacity);});
            var expected=new dev.unknownnova.core.features.timers.ProgressStyle.Style(scale,chosen,opacity);
            context.waitFor(client->TimerHud.frames()>before && expected.equals(TimerHud.lastStyle()));
            context.runOnClient(client->{
                var model=nova.timerFeature().milestones();var b=model.layout(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());
                check(b.equals(TimerHud.lastBounds()),"actual live progress renderer uses scaled bounded geometry");
                check(b.width()==Math.min(expected.width(),client.getWindow().getGuiScaledWidth()) && b.height()==Math.min(expected.height(),client.getWindow().getGuiScaledHeight()),"actual live scale clips to viewport");
                check(model.completed()==3 && model.bases()==7 && nova.timerFeature().active() && !nova.timerFeature().timers().running(0),"appearance leaves manual counters, module and countdown state unchanged");
            });
            context.takeScreenshot("nova-progress-style-"+chosen);
            context.setScreen(()->new ProgressScreen.Preview(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.timerFeature()));
            context.waitTicks(2);
            context.runOnClient(client->{var preview=(ProgressScreen.Preview)client.gui.screen();check(preview.previewBounds().equals(nova.timerFeature().milestones().layout(preview.width,preview.height)),"real dedicated preview shares scaled live geometry");});
            context.takeScreenshot("nova-progress-style-preview-"+chosen);
            context.setScreen(()->new HudLayoutScreen(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.registry()));context.waitTicks(2);
            context.runOnClient(client->{var shared=(HudLayoutScreen)client.gui.screen();var b=shared.cardBounds("progress-timers");var live=nova.timerFeature().milestones().layout(shared.width,shared.height);check(b.x()==live.x() && b.y()==live.y() && b.width()==live.width() && b.height()==live.height(),"real shared sample uses same scaled placement without activation");});
            context.takeScreenshot("nova-progress-style-layout-"+chosen);context.setScreen(()->null);
        }
        context.runOnClient(client->{var model=nova.timerFeature().milestones();model.setScalePercent(100);model.setPalette(0);model.setOpacityPercent(100);});
        context.waitFor(client->dev.unknownnova.core.features.timers.ProgressStyle.defaults().equals(TimerHud.lastStyle()));
        System.out.println("UNKNOWN_NOVA_PROGRESS_APPEARANCE_WORLD_PASS: actual live HUD and both preview extractors at50/150/200 percent, three palettes and0/40/100 panel opacity, viewport clipping, counters/activation/countdown isolation, software screenshots; no physical/DPI/crossplatform/pixel acceptance");
    }
    private void testProfileUpgrades()throws java.io.IOException{
        stage="explicit-profile-upgrade-live-module-and-timer-isolation";
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var root=FabricLoader.getInstance().getConfigDir().resolve("unknown-nova/profiles");
        try{
            context.runOnClient(client->{
                var source=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()));
                for(String key:List.of("setting.progress-timers.hud-scale","setting.progress-timers.hud-palette","setting.progress-timers.hud-opacity","setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning","setting.zoom.transition-millis","setting.status-hud.equipment-durability","setting.status-hud.equipment-warning-percent","setting.tnt-timer.fuse-first","setting.tnt-timer.warning-ticks"))source.remove(key);
                for(String key:List.of("setting.status-hud.health-warning-percent","setting.status-hud.effect-category","setting.status-hud.attack-cooldown","setting.tnt-timer.proximity-warning","setting.break-progress.target-details","setting.world-info.chunk-details"))source.remove(key);
                source.remove("setting.auto-tool.creative");source.remove("setting.auto-respawn.only-focused");source.remove("setting.auto-respawn.death-waypoint");source.remove("setting.auto-replenish.empty-hotbar");source.remove("setting.auto-replenish.offhand-stacks");
                new dev.unknownnova.core.profiles.ProfileStore(root).save("ci-legacy-upgrade",dev.unknownnova.core.profiles.ProfileCodec.encode(source),false);
                setting("progress-timers","hud-scale",180);setting("progress-timers","hud-palette",2);setting("progress-timers","hud-opacity",30);
                setting("world-info","target-block",true);setting("world-info","light-extrema",true);setting("status-hud","survival-status",true);setting("status-hud","low-food-warning",10);
                setting("zoom","transition-millis",500);setting("status-hud","equipment-durability",true);setting("status-hud","equipment-warning-percent",50);setting("tnt-timer","fuse-first",true);setting("tnt-timer","warning-ticks",200);
                setting("auto-tool","creative",true);setting("auto-respawn","only-focused",false);setting("auto-respawn","death-waypoint",true);setting("auto-replenish","empty-hotbar",true);setting("auto-replenish","offhand-stacks",true);
                setting("status-hud","health-warning-percent",75);setting("status-hud","effect-category",3);setting("status-hud","attack-cooldown",true);setting("tnt-timer","proximity-warning",16);setting("break-progress","target-details",true);setting("world-info","chunk-details",true);
                modules().enable("world-info");modules().enable("progress-timers");nova.timerFeature().start(0);
            });
            byte[] original= context.computeOnClient(client->java.nio.file.Files.readAllBytes(root.resolve("ci-legacy-upgrade.nova-profile")));
            byte[] current=context.computeOnClient(client->nova.profileFeatures().snapshot());
            var states=context.computeOnClient(client->{var values=new java.util.LinkedHashMap<String,ModuleRegistry.State>();for(var d:modules().definitions())values.put(d.id(),modules().state(d.id()));return values;});
            long remaining=context.computeOnClient(client->nova.timerFeature().timers().remainingMillis(0));
            context.setScreen(()->new ProfileTransferScreen(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.profileFeatures(),"ci-legacy-upgrade"));
            waypointField("Neues Zielprofil für Import/Kopie","ci-upgraded");context.clickScreenButton("Nova ergänzen: AUS");context.clickScreenButton("Kopie prüfen");context.waitForScreen(ProfileUpgradeScreen.class);
            context.runOnClient(client->{
                check(!nova.profileFeatures().list().contains("ci-upgraded"),"actual upgrade preview never creates a file before confirmation");
                check(modules().state("world-info")==ModuleRegistry.State.ENABLED && nova.timerFeature().timers().running(0),"upgrade preview preserves existing live HUD and running timer");
                check(java.util.Arrays.equals(current,nova.profileFeatures().snapshot()),"additive preview never resets current settings to defaults");
            });
            context.takeScreenshot("nova-explicit-profile-upgrade-defaults");context.clickScreenButton("Neu speichern");
            context.runOnClient(client->{
                var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().exportText("ci-upgraded").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                check(saved.get("setting.progress-timers.hud-scale").equals("i:100") && saved.get("setting.progress-timers.hud-palette").equals("i:0") && saved.get("setting.progress-timers.hud-opacity").equals("i:100"),"actual appearance upgrade uses built-in style defaults without applying live values");
                check(saved.get("setting.auto-tool.creative").equals("b:false") && saved.get("setting.auto-respawn.only-focused").equals("b:true"),"actual saved upgrade uses built-in creative/focus defaults, not active session values");
                check(saved.get("setting.auto-respawn.death-waypoint").equals("b:false"),"actual death-waypoint profile upgrade uses built-in false without activation");
                check(saved.get("setting.auto-replenish.empty-hotbar").equals("b:false") && saved.get("setting.auto-replenish.offhand-stacks").equals("b:false"),"actual explicit refill upgrade writes built-in false defaults, never live true modes");
                check(saved.get("setting.zoom.transition-millis").equals("i:0") && saved.get("setting.status-hud.equipment-durability").equals("b:false") && saved.get("setting.status-hud.equipment-warning-percent").equals("i:10") && saved.get("setting.tnt-timer.fuse-first").equals("b:false") && saved.get("setting.tnt-timer.warning-ticks").equals("i:0"),"actual gameplay display upgrade uses all five built-in defaults, never active values");
                for(String key:List.of("setting.world-info.target-block","setting.world-info.light-extrema","setting.status-hud.survival-status","setting.status-hud.low-food-warning"))check(saved.get(key).equals(key.endsWith("low-food-warning")?"i:0":"b:false"),"actual diagnostic upgrade uses built-in default-off, never current modes");
                for(String key:List.of("setting.status-hud.health-warning-percent","setting.status-hud.effect-category","setting.status-hud.attack-cooldown","setting.tnt-timer.proximity-warning","setting.break-progress.target-details","setting.world-info.chunk-details"))check(saved.get(key).equals(key.endsWith("attack-cooldown") || key.endsWith("target-details") || key.endsWith("chunk-details")?"b:false":"i:0"),"actual passive six-field upgrade saves built-in defaults, not changed session values");
                check(java.util.Arrays.equals(original,java.nio.file.Files.readAllBytes(root.resolve("ci-legacy-upgrade.nova-profile"))),"explicit create-only upgrade leaves old saved source bytes unchanged");
                check(java.util.Arrays.equals(current,nova.profileFeatures().snapshot()),"confirmed upgrade saves a new file without applying its defaults");
                check(modules().state("world-info")==ModuleRegistry.State.ENABLED && nova.timerFeature().timers().running(0) && nova.timerFeature().timers().remainingMillis(0)>0 && nova.timerFeature().timers().remainingMillis(0)<=remaining,"upgrade confirmation never pauses/restarts timer or toggles live HUD");
                check(modules().state("auto-tool")==ModuleRegistry.State.DISABLED && modules().state("auto-respawn")==ModuleRegistry.State.DISABLED,"profile upgrade never activates guarded utility modules");
                for(var entry:states.entrySet())check(modules().state(entry.getKey())==entry.getValue(),"upgrade preserves every registered module state: "+entry.getKey());passiveDisplayCoverage|=64;
            });
            System.out.println("UNKNOWN_NOVA_PROFILE_UPGRADE_WORLD_PASS: actual saved legacy source and explicit native additive review/create-only confirmation, built-in defaults vs current values, unchanged source/session bytes and continued active World Info/timer; no activation, direct load/migration/donor or physical OS proof");
        }finally{
            context.setScreen(()->null);
            context.runOnClient(client->{
                for(String id:List.of("world-info","progress-timers"))if(modules().state(id)==ModuleRegistry.State.ENABLED)modules().disable(id);
                setting("progress-timers","hud-scale",100);setting("progress-timers","hud-palette",0);setting("progress-timers","hud-opacity",100);
                setting("world-info","target-block",false);setting("world-info","light-extrema",false);setting("status-hud","survival-status",false);setting("status-hud","low-food-warning",0);
                setting("zoom","transition-millis",0);setting("status-hud","equipment-durability",false);setting("status-hud","equipment-warning-percent",10);setting("tnt-timer","fuse-first",false);setting("tnt-timer","warning-ticks",0);
                setting("status-hud","health-warning-percent",0);setting("status-hud","effect-category",0);setting("status-hud","attack-cooldown",false);setting("tnt-timer","proximity-warning",0);setting("break-progress","target-details",false);setting("world-info","chunk-details",false);
                setting("auto-tool","creative",false);setting("auto-respawn","only-focused",true);setting("auto-respawn","death-waypoint",false);setting("auto-replenish","empty-hotbar",false);setting("auto-replenish","offhand-stacks",false);client.keyboardHandler.setClipboard(clipboard);
                for(String name:List.of("ci-legacy-upgrade","ci-upgraded"))if(nova.profileFeatures().list().contains(name))nova.profileFeatures().delete(name);
            });
        }
    }
    private net.minecraft.client.gui.components.Button valueButton(net.minecraft.client.gui.screens.Screen screen,String label){return screen.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals(label)).findFirst().orElseThrow();}
    private void aimAt(net.minecraft.world.phys.Vec3 target){
        context.runOnClient(client->{var p=client.player;var delta=target.subtract(p.getEyePosition());p.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));p.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,Math.hypot(delta.x,delta.z))));});
    }
    private void testDiagnosticDisplays(){
        stage="loaded-target-and-local-survival-diagnostics";
        var position=new java.util.concurrent.atomic.AtomicReference<net.minecraft.core.BlockPos>();
        var previous=new java.util.concurrent.atomic.AtomicReference<net.minecraft.world.level.block.state.BlockState>();
        var rotation=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        boolean statusActive=context.computeOnClient(client->modules().state("status-hud")==ModuleRegistry.State.ENABLED);
        boolean infoActive=context.computeOnClient(client->modules().state("world-info")==ModuleRegistry.State.ENABLED);
        if(!infoActive)enable("world-info");
        world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();var pos=p.blockPosition().above().east();position.set(pos);previous.set(server.overworld().getBlockState(pos));server.overworld().setBlock(pos,net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState(),3);});
        try{
            context.waitFor(client->client.level.getBlockState(position.get()).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK));
            context.runOnClient(client->{
                check(client.gui.screen()==null && client.isWindowActive() && !client.isPaused(),"focused gameplay diagnostic fixture");
                if(!statusActive)modules().enable("status-hud");
            });
            aimAt(net.minecraft.world.phys.Vec3.atCenterOf(position.get()));context.waitTicks(3);
            context.runOnClient(client->{
                check(nova.viewFeatures().infoLines().stream().noneMatch(l->l.startsWith("Zielblock:")),"target identification remains default-off");
                check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("Luft:") || l.startsWith("Feuer:")),"survival ticks remain default-off");
            });
            set("world-info","chunk-details",true);context.waitTicks(2);
            context.runOnClient(client->{var pos=client.player.blockPosition();check(nova.viewFeatures().infoLines().contains("Chunk XZ "+Math.floorDiv(pos.getX(),16)+" / "+Math.floorDiv(pos.getZ(),16)+" · Abschnitt Y "+Math.floorDiv(pos.getY(),16)),"actual own chunk and vertical section from block coordinates only");check(nova.viewFeatures().infoLines().contains("Chunk-intern XYZ "+Math.floorMod(pos.getX(),16)+" / "+Math.floorMod(pos.getY(),16)+" / "+Math.floorMod(pos.getZ(),16)),"actual own local chunk coordinates");});
            set("world-info","chunk-details",false);context.waitTicks(2);context.runOnClient(client->check(nova.viewFeatures().infoLines().stream().noneMatch(l->l.startsWith("Chunk")),"chunk detail toggle clears optional coordinate rows"));
            context.runOnClient(client->passiveDisplayCoverage|=32);
            System.out.println("UNKNOWN_NOVA_CHUNK_DETAILS_WORLD_PASS: current own block-coordinate chunk/section/local arithmetic and toggle clearing; no chunk load, region file or negative-coordinate world fixture claim");
            set("world-info","target-block",true);
            context.waitFor(client->nova.viewFeatures().infoLines().contains("Zielblock: minecraft:gold_block"));
            context.runOnClient(client->{var pos=position.get();check(nova.viewFeatures().infoLines().containsAll(dev.unknownnova.core.features.combined.ViewRules.target("minecraft:gold_block",pos.getX(),pos.getY(),pos.getZ())),"received loaded target ID and position in actual shared HUD");check(client.level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK),"target display does not edit block");client.player.setXRot(-90);});
            context.waitFor(client->nova.viewFeatures().infoLines().stream().noneMatch(l->l.startsWith("Zielblock:")));
            aimAt(net.minecraft.world.phys.Vec3.atCenterOf(position.get()));context.waitFor(client->nova.viewFeatures().infoLines().contains("Zielblock: minecraft:gold_block"));
            context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));context.waitTicks(3);
            context.runOnClient(client->check(nova.viewFeatures().infoLines().stream().noneMatch(l->l.startsWith("Zielblock:")),"screen context clears otherwise valid target"));context.setScreen(()->null);
            set("status-hud","survival-status",true);set("status-hud","low-food-warning",20);
            context.waitFor(client->nova.telemetryFeatures().statusLines().stream().anyMatch(l->l.startsWith("Luft:")) && nova.telemetryFeatures().statusLines().stream().anyMatch(l->l.startsWith("! Hunger ")));
            context.runOnClient(client->{var p=client.player;check(nova.telemetryFeatures().statusLines().containsAll(dev.unknownnova.core.features.combined.HudRules.survival(p.getAirSupply(),p.getMaxAirSupply(),p.getRemainingFireTicks())),"actual adapter displays current own air and local fire ticks without conversion claims");});
            set("status-hud","low-food-warning",0);context.waitTicks(2);context.runOnClient(client->check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("! Hunger ")),"zero food threshold disables marker"));
            System.out.println("UNKNOWN_NOVA_DIAGNOSTIC_DISPLAYS_WORLD_PASS: received loaded block ID/position with synthetic camera aim and normal tick/raycast, aim-away/screen clearing, current own air/local fire ticks and food threshold/zero-off; not physical aiming, drowning/fire server prediction or source/spawn detection acceptance");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{setting("world-info","target-block",false);setting("world-info","chunk-details",false);setting("status-hud","survival-status",false);setting("status-hud","low-food-warning",0);client.player.setYRot(rotation[0]);client.player.setXRot(rotation[1]);if(!statusActive)modules().disable("status-hud");if(!infoActive)modules().disable("world-info");});
            world.getServer().runOnServer(server->server.overworld().setBlock(position.get(),previous.get(),3));
        }
    }
    private void testPassiveStatusOptions(){
        stage="passive-status-health-category-and-cooldown";
        var before=context.computeOnClient(client->dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()));
        world.getServer().runCommand("effect give @a minecraft:weakness 60 0 true");world.getServer().runCommand("effect give @a minecraft:glowing 60 0 true");
        try{
            context.waitFor(client->client.player.getActiveEffects().stream().map(effect->effect.getEffect().value().getCategory()).distinct().count()==3);
            context.runOnClient(client->{
                check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("! Leben") || l.startsWith("Angriffsladung:") || l.startsWith("Effektfilter:")),"passive status defaults preserve original rows");
                setting("status-hud","health-warning-percent",100);setting("status-hud","attack-cooldown",true);setting("status-hud","effect-rows",8);
            });context.waitTicks(2);
            context.runOnClient(client->{
                check(nova.telemetryFeatures().statusLines().stream().anyMatch(l->l.startsWith("! Leben ")),"inclusive hundred-percent received health warning");
                check(nova.telemetryFeatures().statusLines().contains(dev.unknownnova.core.features.combined.HudRules.attackCooldown(client.player.getAttackStrengthScale(0f))),"own local attack-strength snapshot, not target damage/server readiness");
                passiveDisplayCoverage|=4;setting("status-hud","health-warning-percent",0);
            });context.waitTicks(2);
            context.runOnClient(client->{check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("! Leben ")),"zero health warning leaves ordinary row");passiveDisplayCoverage|=1;});
            for(int mode=1;mode<=3;mode++){
                final int filter=mode;set("status-hud","effect-category",mode);context.waitTicks(2);
                context.runOnClient(client->{
                    var lines=nova.telemetryFeatures().statusLines();check(lines.contains(dev.unknownnova.core.features.combined.HudRules.effectFilter(filter)),"active category is labeled even when empty");
                    for(var effect:client.player.getActiveEffects()){
                        int category=switch(effect.getEffect().value().getCategory()){case BENEFICIAL->0;case HARMFUL->1;case NEUTRAL->2;};
                        String label=effect.getEffect().value().getDisplayName().getString();boolean expected=filter==1?category==1:filter==2?category==0:category==2;
                        check(lines.stream().anyMatch(l->l.startsWith(label+" "))==expected,"category filtering of actual received effect without removing it");
                    }
                    check(client.player.getActiveEffects().size()>=2,"filter never removes received effects");
                });
            }
            world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeEffect(net.minecraft.world.effect.MobEffects.GLOWING));
            context.waitFor(client->client.player.getActiveEffects().stream().noneMatch(effect->effect.getEffect().value().getCategory()==net.minecraft.world.effect.MobEffectCategory.NEUTRAL));context.waitTicks(2);
            context.runOnClient(client->{check(nova.telemetryFeatures().statusLines().contains("Effektfilter: neutral"),"empty category retains explicit label");for(var effect:client.player.getActiveEffects())check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith(effect.getEffect().value().getDisplayName().getString()+" ")),"empty neutral filter never leaks beneficial/harmful rows");});
            set("status-hud","effects",false);context.waitTicks(2);context.runOnClient(client->{check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("Effektfilter:")),"master effects switch suppresses category header");for(var effect:client.player.getActiveEffects())check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith(effect.getEffect().value().getDisplayName().getString()+" ")),"master effects switch suppresses effect rows");passiveDisplayCoverage|=2;});
            System.out.println("UNKNOWN_NOVA_PASSIVE_STATUS_WORLD_PASS: own received health percentage inclusive/zero, own local attack-strength row, all three effect filters/empty label/master-off and unchanged received effects; no attacks or server-readiness claim");
        }finally{
            context.runOnClient(client->{for(String id:List.of("health-warning-percent","effect-category","effect-rows","attack-cooldown","effects")){String encoded=before.get("setting.status-hud."+id);setting("status-hud",id,encoded.startsWith("b:")?Boolean.valueOf(encoded.substring(2)):Integer.valueOf(encoded.substring(2)));}});
            world.getServer().runCommand("effect clear @a minecraft:weakness");world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().removeEffect(net.minecraft.world.effect.MobEffects.GLOWING));context.waitTicks(2);
        }
    }
    private void testEquipmentAndUrgency(){
        stage="received-equipment-durability-and-tnt-urgency";
        var saved=new java.util.concurrent.atomic.AtomicReference<List<ItemStack>>();var urgent=new java.util.concurrent.atomic.AtomicInteger();var nearest=new java.util.concurrent.atomic.AtomicInteger();
        // Disposable fixture only. Older free-falling TNT may already be outside a fixed Y box.
        // Use exactly two fresh player-relative non-gravity samples, never old coordinates.
        world.getServer().runCommand("kill @e[type=minecraft:tnt]");
        world.getServer().runCommand("execute at @a run summon minecraft:tnt ~2 ~ ~ {fuse:6000,NoGravity:1b}");
        world.getServer().runCommand("execute at @a run summon minecraft:tnt ~12 ~ ~ {fuse:1200,NoGravity:1b}");
        world.getServer().runOnServer(server->{
            var p=server.getPlayerList().getPlayers().getFirst();saved.set(List.of(p.getItemBySlot(EquipmentSlot.HEAD).copy(),p.getItemBySlot(EquipmentSlot.OFFHAND).copy()));
            var helmet=new ItemStack(Items.DIAMOND_HELMET);helmet.setDamageValue(helmet.getMaxDamage()-5);var shield=new ItemStack(Items.SHIELD);shield.setDamageValue(shield.getMaxDamage()-10);p.setItemSlot(EquipmentSlot.HEAD,helmet);p.setItemSlot(EquipmentSlot.OFFHAND,shield);p.inventoryMenu.broadcastChanges();
            var entities=server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class,new net.minecraft.world.phys.AABB(p.getX()-32,p.getY()-32,p.getZ()-32,p.getX()+32,p.getY()+32,p.getZ()+32)).stream().sorted(java.util.Comparator.comparingDouble((net.minecraft.world.entity.item.PrimedTnt t)->p.distanceToSqr(t)).thenComparingInt(net.minecraft.world.entity.Entity::getId)).toList();check(entities.size()==2,"authoritative urgency fixture has two TNT entities");
            for(int i=0;i<entities.size();i++){var t=entities.get(i);boolean far=i==1;t.setNoGravity(true);t.setDeltaMovement(0,0,0);t.setPos(p.getX()+(far?12:2),p.getY(),p.getZ()+1);t.setFuse(far?1200:6000);if(far)urgent.set(t.getId());else nearest.set(t.getId());}
        });
        try{
            context.waitFor(client->client.player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET) && client.player.getOffhandItem().is(Items.SHIELD) && client.player.getItemBySlot(EquipmentSlot.HEAD).getMaxDamage()-client.player.getItemBySlot(EquipmentSlot.HEAD).getDamageValue()==5);
            context.runOnClient(client->{check(nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.contains("Kopf:") || l.contains("Nebenhand:")),"new equipment rows remain absent by default");setting("status-hud","equipment-durability",true);setting("status-hud","equipment-warning-percent",10);setting("tnt-timer","rows",1);});context.waitTicks(3);
            context.waitFor(client->nova.telemetryFeatures().tntSamples().size()==1 && nova.telemetryFeatures().tntSamples().getFirst().id()==nearest.get());
            context.runOnClient(client->{
                var head=client.player.getItemBySlot(EquipmentSlot.HEAD);var shield=client.player.getOffhandItem();var lines=nova.telemetryFeatures().statusLines();
                check(lines.contains("! Kopf: "+((head.getMaxDamage()-head.getDamageValue())*100/head.getMaxDamage())+" % (5/"+head.getMaxDamage()+")"),"actual received helmet exact durability and threshold warning displayed");
                check(lines.stream().anyMatch(l->l.startsWith("! Nebenhand:") && l.contains("(10/"+shield.getMaxDamage()+")")),"actual received shield durability displayed without mainhand duplication");
                check(head.getMaxDamage()-head.getDamageValue()==5 && shield.getMaxDamage()-shield.getDamageValue()==10,"read-only equipment display never repairs or damages stacks");
                setting("status-hud","equipment-warning-percent",0);setting("tnt-timer","fuse-first",true);setting("tnt-timer","warning-ticks",2000);
            });
            context.waitFor(client->nova.telemetryFeatures().tntSamples().size()==1 && nova.telemetryFeatures().tntSamples().getFirst().id()==urgent.get() && nova.telemetryFeatures().tntLines().stream().anyMatch(l->l.startsWith("! BALD")));
            context.runOnClient(client->{
                check(nova.telemetryFeatures().statusLines().stream().anyMatch(l->l.startsWith("Kopf:")) && nova.telemetryFeatures().statusLines().stream().noneMatch(l->l.startsWith("! Kopf:")),"zero equipment threshold hides warning but keeps actual row");
                check(nova.telemetryFeatures().maxEntityReads()<=256,"fuse-priority mode preserves shared 256-entity sample budget");setting("tnt-timer","warning-ticks",0);
            });context.waitTicks(2);
            context.runOnClient(client->check(nova.telemetryFeatures().tntLines().stream().noneMatch(l->l.startsWith("! BALD")) && nova.telemetryFeatures().tntSamples().getFirst().id()==urgent.get(),"zero TNT warning leaves fuse-first ordering without marker"));
            set("tnt-timer","fuse-first",false);set("tnt-timer","proximity-warning",5);
            context.waitFor(client->nova.telemetryFeatures().tntSamples().getFirst().id()==nearest.get() && nova.telemetryFeatures().tntLines().stream().anyMatch(l->l.startsWith("! NAH")));
            context.runOnClient(client->{check(nova.telemetryFeatures().maxEntityReads()<=256,"proximity reuses bounded sample, no second scan");setting("tnt-timer","fuse-first",true);});
            context.waitFor(client->nova.telemetryFeatures().tntSamples().getFirst().id()==urgent.get() && nova.telemetryFeatures().tntLines().stream().noneMatch(l->l.startsWith("! NAH")));
            set("tnt-timer","proximity-warning",128);context.waitFor(client->nova.telemetryFeatures().tntLines().stream().anyMatch(l->l.startsWith("! NAH")));
            set("tnt-timer","proximity-warning",0);context.waitTicks(2);context.runOnClient(client->check(nova.telemetryFeatures().tntLines().stream().noneMatch(l->l.startsWith("! NAH")),"zero proximity threshold suppresses distance marker"));
            context.runOnClient(client->passiveDisplayCoverage|=8);
            System.out.println("UNKNOWN_NOVA_TNT_PROXIMITY_WORLD_PASS: received near/far TNT distance threshold with unchanged fuse sort and shared256 budget, range128/zero off; not explosion-radius or damage prediction");
            context.takeScreenshot("nova-equipment-and-tnt-urgency");
            System.out.println("UNKNOWN_NOVA_GAMEPLAY_DISPLAYS_WORLD_PASS: received damaged armor/offhand read-only status, exact threshold warning/zero disable, authoritative distant-shorter-fuse vs nearest fixture, same bounded TNT sample/sort and optional warning; no server/wall-clock explosion or physical HUD proof");
        }finally{
            context.runOnClient(client->{setting("status-hud","equipment-durability",false);setting("status-hud","equipment-warning-percent",10);setting("tnt-timer","rows",4);setting("tnt-timer","fuse-first",false);setting("tnt-timer","warning-ticks",0);setting("tnt-timer","proximity-warning",0);});
            world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.setItemSlot(EquipmentSlot.HEAD,saved.get().get(0));p.setItemSlot(EquipmentSlot.OFFHAND,saved.get().get(1));p.inventoryMenu.broadcastChanges();for(var t:server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class,new net.minecraft.world.phys.AABB(p.getX()-64,p.getY()-64,p.getZ()-64,p.getX()+64,p.getY()+64,p.getZ()+64)))t.setFuse(6000);});
        }
    }
    private void testSettingsBrowser(){
        stage="shared-settings-metadata-browser-and-one-value-reset";
        context.runOnClient(client->{
            byte[] initial=nova.profileFeatures().snapshot();String clipboard=client.keyboardHandler.getClipboard();
            var definition=modules().definitions().stream().filter(d->d.id().equals("status-hud")).findFirst().orElseThrow();
            try{
                setting("status-hud","low-food-warning",10);setting("status-hud","effect-rows",6);
                byte[] beforeQuery=nova.profileFeatures().snapshot();var editor=new ModuleSettingsScreen(null,modules(),definition);client.gui.setScreen(editor);clickSessionButton(valueButton(editor,"Werte finden"));var browser=client.gui.screen();
                browser.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("low-food");clickSessionButton(valueButton(browser,"Ansicht: alle"));
                check(java.util.Arrays.equals(beforeQuery,nova.profileFeatures().snapshot()),"settings query is read-only");
                var row=browser.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->!b.getMessage().getString().equals("Standard") && b.getY()==98).findFirst().orElseThrow();clickSessionButton(row);
                check(client.gui.screen() instanceof ModuleSettingsScreen && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).anyMatch(b->b.getMessage().getString().contains("Hungerwarnung")),"actual settings browser reveals target on existing paginated editor");
                client.gui.screen().onClose();browser=client.gui.screen();clickSessionButton(valueButton(browser,"Standard"));var review=client.gui.screen();
                var expected=new java.util.TreeMap<>(dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()));expected.put("setting.status-hud.low-food-warning","i:0");expected.put("setting.status-hud.effect-rows","i:7");
                setting("status-hud","effect-rows",7);clickSessionButton(valueButton(review,"Diesen Wert zurücksetzen"));
                check(dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()).equals(expected),"single reset changes only captured target and preserves later unrelated edit");
                check(modules().state("status-hud")==ModuleRegistry.State.DISABLED && client.keyboardHandler.getClipboard().equals(clipboard),"single setting reset never activates module or writes clipboard");
                client.gui.screen().onClose();browser=client.gui.screen();check(browser.children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).noneMatch(b->b.getMessage().getString().equals("Standard")),"changed-only search removes now-default target on return");
                setting("status-hud","low-food-warning",10);browser.tick();clickSessionButton(valueButton(browser,"Standard"));review=client.gui.screen();var stale=valueButton(review,"Diesen Wert zurücksetzen");setting("status-hud","low-food-warning",9);setting("status-hud","low-food-warning",10);clickSessionButton(stale);
                check(!stale.active && dev.unknownnova.core.profiles.ProfileCodec.decode(nova.profileFeatures().snapshot()).get("setting.status-hud.low-food-warning").equals("i:10"),"actual single reset rejects target revision ABA before tick");
                client.gui.screen().onClose();browser=client.gui.screen();clickSessionButton(valueButton(browser,"Standard"));review=client.gui.screen();stale=valueButton(review,"Diesen Wert zurücksetzen");review.resize(review.width,review.height);clickSessionButton(stale);check(!valueButton(review,"Diesen Wert zurücksetzen").active,"actual single reset resize invalidates old confirmation widget");
                client.gui.screen().onClose();browser=client.gui.screen();clickSessionButton(valueButton(browser,"Standard"));review=client.gui.screen();modules().enable("status-hud");review.tick();check(!valueButton(review,"Diesen Wert zurücksetzen").active,"single reset rejects active-module lifecycle without implicit disable");modules().disable("status-hud");
            }finally{client.gui.setScreen(null);if(modules().state("status-hud")==ModuleRegistry.State.ENABLED)modules().disable("status-hud");nova.profileFeatures().apply(initial);}
        });
        context.setScreen(()->new SettingsBrowserScreen(null,modules(),modules().definitions().stream().filter(d->d.id().equals("status-hud")).findFirst().orElseThrow(),null,null));context.takeScreenshot("nova-settings-browser");context.setScreen(()->null);
        System.out.println("UNKNOWN_NOVA_SETTINGS_BROWSER_WORLD_PASS: actual metadata query/changed composition, revealed shared editor page, captured one-value default reset retaining unrelated edit/profile keys/clipboard/disabled state, membership refresh, target-ABA/resize/lifecycle rejection; synthetic handlers/software screenshot, no physical/OS acceptance");
    }
    private void testValueTools()throws Exception{
        stage="captured-defaults-comparison-and-file-review";
        context.runOnClient(client->{
            byte[] initial=nova.profileFeatures().snapshot();var profiles=nova.profileFeatures();
            var back=new NovaScreen(modules(),nova.timerFeature(),profiles);
            try{
                var definition=modules().definitions().stream().filter(d->d.id().equals("fullbright")).findFirst().orElseThrow();
                setting("fullbright","gamma",32d);var settings=new ModuleSettingsScreen(back,modules(),definition);client.gui.setScreen(settings);
                var click=new net.minecraft.client.input.MouseButtonEvent(0,0,new net.minecraft.client.input.MouseButtonInfo(0,0));
                valueButton(settings,"Standards prüfen").onPress(click);var reset=client.gui.screen();check(reset instanceof ValueReviewScreen,"module defaults reached through actual settings navigation");
                check(definition.settings().getFirst().value().equals(32d),"default review never applies on open");
                valueButton(reset,"Standards übernehmen").onPress(click);check(definition.settings().getFirst().value().equals(16d) && modules().state("fullbright")==ModuleRegistry.State.DISABLED,"captured default confirmation changes only disabled module settings");
                check(java.util.Arrays.equals(initial,profiles.snapshot()),"default reset leaves favorites all other settings and timer durations intact");
                client.gui.setScreen(ValueReviewScreen.reset(back,modules(),"fullbright"));var stale=client.gui.screen();var staleButton=valueButton(stale,"Standards übernehmen");setting("fullbright","gamma",48d);setting("fullbright","gamma",16d);staleButton.onPress(click);check(!staleButton.active && java.util.Arrays.equals(initial,profiles.snapshot()),"actual stale defaults callback rejects changed-and-restored values");
                profiles.save("ci-value-left",false);setting("fullbright","gamma",32d);profiles.save("ci-value-right",false);setting("fullbright","gamma",16d);
                var compare=new ProfileCompareScreen(back,profiles,"ci-value-left");client.gui.setScreen(compare);
                var fields=compare.children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).toList();fields.get(1).setValue("ci-value-right");valueButton(compare,"Vergleich erfassen").onPress(click);
                check(client.gui.screen() instanceof ValueReviewScreen && client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).count()==3,"saved profile comparison has paging and Back only, no apply button");check(java.util.Arrays.equals(initial,profiles.snapshot()),"actual comparison never loads either saved profile");
                client.gui.setScreen(ValueReviewScreen.file(back,profiles,profiles.prepareDelete("ci-value-right")));var delete=client.gui.screen();var confirm=valueButton(delete,"Löschen bestätigen");profiles.save("ci-value-right",true);byte[] rewritten=java.nio.file.Files.readAllBytes(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("unknown-nova/profiles/ci-value-right.nova-profile"));confirm.onPress(click);
                check(profiles.list().contains("ci-value-right") && java.util.Arrays.equals(rewritten,java.nio.file.Files.readAllBytes(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("unknown-nova/profiles/ci-value-right.nova-profile"))),"actual captured delete callback refuses replaced file revision");
                client.gui.setScreen(ValueReviewScreen.file(back,profiles,profiles.prepareSave("ci-value-fresh")));var save=client.gui.screen();var captured=valueButton(save,"Speichern bestätigen");save.resize(320,240);captured.onPress(click);check(!profiles.list().contains("ci-value-fresh"),"resize cancels captured save even via obsolete native button callback");
                check(java.util.Arrays.equals(initial,profiles.snapshot()),"file reviews preserve session settings/favorites/durations and never activate");
            }finally{
                client.gui.setScreen(null);profiles.apply(initial);
                for(String name:List.of("ci-value-left","ci-value-right","ci-value-fresh"))if(profiles.list().contains(name))profiles.delete(name);
            }
        });
        System.out.println("UNKNOWN_NOVA_VALUE_TOOLS_WORLD_PASS: actual module defaults navigation/confirm/ABA stale callback, two-saved-file comparison with no apply, captured deletion rejects replacement and resize rejects old save widget; no activation/profile schema change or physical OS proof");
    }
    private void testWatchManagement(){
        stage="watch-search-presence-confirmed-removal-and-history-clear";
        String own=context.computeOnClient(client->nova.observationFeatures().watch().members().getFirst().input());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        try{
            context.runOnClient(client->nova.observationFeatures().watch().add("Nova_Unseen"));
            context.waitFor(client->nova.observationFeatures().watch().members().stream().anyMatch(m->m.input().equals("Nova_Unseen") && m.sampled() && !m.present()));
            context.setScreen(()->new ObservationScreen(null,nova.observationFeatures(),0));waypointField("Beobachtungsliste suchen",own);context.clickScreenButton("Profile: alle");
            context.runOnClient(client->check(((ObservationScreen)client.gui.screen()).shownWatch().size()==1 && ((ObservationScreen)client.gui.screen()).shownWatch().getFirst().present(),"watch search and received-only filter use actual PlayerInfo binding"));
            waypointField("Beobachtungsliste suchen","Nova_Unseen");context.clickScreenButton("Empfangen");
            context.runOnClient(client->check(((ObservationScreen)client.gui.screen()).shownWatch().size()==1 && !((ObservationScreen)client.gui.screen()).shownWatch().getFirst().present(),"sampled-not-received is a separate filtered state, not offline evidence"));
            var before=context.computeOnClient(client->nova.observationFeatures().watch().history());context.clickScreenButton("Entfernen");
            context.runOnClient(client->{var watch=nova.observationFeatures().watch();check(watch.members().size()==2,"watch removal preview leaves definition intact");var old=sessionButton(client,"Eintrag entfernen");watch.add("Nova_Temp");watch.remove("Nova_Temp");clickSessionButton(old);check(watch.members().size()==2 && !old.active,"watch removal rejects definition changed-and-restored ABA before tick");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Entfernen");var consumed=context.computeOnClient(client->sessionButton(client,"Eintrag entfernen"));context.clickScreenButton("Eintrag entfernen");
            context.runOnClient(client->{clickSessionButton(consumed);var watch=nova.observationFeatures().watch();check(watch.inputs().equals(List.of(own)) && watch.history().equals(before),"confirmed single-entry watch removal preserves unrelated real history and consumes once");});
            context.setScreen(()->new ObservationScreen(null,nova.observationFeatures(),0));context.clickScreenButton("Entfernen");var sampled=context.computeOnClient(client->sessionButton(client,"Eintrag entfernen"));
            world.getServer().runCommand("gamemode spectator @a");context.waitFor(client->nova.observationFeatures().watch().members().getFirst().spectator());
            context.runOnClient(client->{clickSessionButton(sampled);check(nova.observationFeatures().watch().inputs().equals(List.of(own)) && !sampled.active,"actual received game-mode change invalidates captured watch removal");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Verlauf leeren");
            var staleClear=context.computeOnClient(client->{check(!nova.observationFeatures().watch().history().isEmpty(),"watch history clear requires separate captured confirmation");return sessionButton(client,"Profilverlauf leeren");});
            context.takeScreenshot("nova-watch-history-review-world");world.getServer().runCommand("gamemode survival @a");context.waitFor(client->!nova.observationFeatures().watch().members().getFirst().spectator());
            context.runOnClient(client->{clickSessionButton(staleClear);check(!nova.observationFeatures().watch().history().isEmpty() && !staleClear.active,"new real PlayerInfo event invalidates captured history clear");});
            context.clickScreenButton("Zurück");context.clickScreenButton("Verlauf leeren");var members=context.computeOnClient(client->nova.observationFeatures().watch().members());context.clickScreenButton("Profilverlauf leeren");
            context.runOnClient(client->{var watch=nova.observationFeatures().watch();check(watch.history().isEmpty() && watch.members().equals(members),"confirmed watch history clear preserves definitions and currently received samples");check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()) && client.keyboardHandler.getClipboard().equals(clipboard),"watch management leaves exact profile bytes and clipboard unchanged");check(modules().state("staff-detector")==ModuleRegistry.State.ENABLED && modules().state("amethyst-scanner")==ModuleRegistry.State.ENABLED,"watch views and destructive confirmations do not toggle sampler or scanner");});
            System.out.println("UNKNOWN_NOVA_WATCH_MANAGEMENT_WORLD_PASS: real received/absent search views, definition ABA and actual game-mode sample invalidation, one-shot removal preserves unrelated real events, new event invalidates history clear, confirmed clear preserves definitions/current samples/profile/clipboard/module states; no rank/offline/vanish inference");
        }finally{context.setScreen(()->null);context.runOnClient(client->{nova.observationFeatures().watch().remove("Nova_Unseen");nova.observationFeatures().watch().remove("Nova_Temp");});}
    }
    private void testBindingTools(){
        stage="binding-diagnostics-filter-reviewed-unbind-and-world-boundary";
        var original=context.computeOnClient(client->net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(nova.bindingFeatures().mapping("fullbright")));
        var otherOriginal=context.computeOnClient(client->net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(nova.bindingFeatures().mapping("zoom")));
        var position=context.computeOnClient(client->client.player.position());
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        try{
            context.runOnClient(client->{var bindings=nova.bindingFeatures();var assigned=PlatformKeys.bindingKey(com.mojang.blaze3d.platform.InputConstants.KEY_F8);bindings.mapping("fullbright").setKey(assigned);bindings.mapping("zoom").setKey(assigned);net.minecraft.client.KeyMapping.resetMapping();modules().enable("fullbright");});
            context.setScreen(()->new ModuleBindingsScreen(null,modules()));waypointField("Modul-Tasten suchen","fullbright");context.clickScreenButton("Alle");
            context.runOnClient(client->{var view=(ModuleBindingsScreen)client.gui.screen();check(view.shownEntries().size()==1 && nova.bindingFeatures().snapshot().conflicts("fullbright").stream().anyMatch(e->"zoom".equals(e.moduleId())),"binding conflict view composes search and reports exact other module");});
            context.clickScreenButton("Konflikte …");context.waitForScreen(ValueReviewScreen.class);context.takeScreenshot("nova-binding-conflicts-world");context.clickScreenButton("Zurück");
            context.clickScreenButton("Lösen …");
            context.runOnClient(client->{
                var confirm=sessionButton(client,"Belegung lösen");var bindings=nova.bindingFeatures();var key=bindings.mapping("fullbright");var assigned=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(key);
                key.setKey(PlatformKeys.bindingKey(com.mojang.blaze3d.platform.InputConstants.KEY_F9));net.minecraft.client.KeyMapping.resetMapping();bindings.snapshot();key.setKey(assigned);net.minecraft.client.KeyMapping.resetMapping();bindings.snapshot();clickSessionButton(confirm);
                check(bindings.bound("fullbright") && !confirm.active,"observed rebind-and-restore ABA rejects captured unbind without changing key");
            });
            context.clickScreenButton("Zurück");context.clickScreenButton("Lösen …");
            var consumed=context.computeOnClient(client->{var b=nova.bindingFeatures();var assigned=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(b.mapping("zoom"));b.mapping("zoom").setDown(true);net.minecraft.client.KeyMapping.click(assigned);return sessionButton(client,"Belegung lösen");});
            context.clickScreenButton("Belegung lösen");
            context.runOnClient(client->{
                var b=nova.bindingFeatures();clickSessionButton(consumed);check(!b.bound("fullbright") && b.bound("zoom") && b.snapshot().conflicts("zoom").isEmpty(),"one-shot reviewed unbind changes only captured mapping and resolves exact peer conflict");
                check(modules().state("fullbright")==ModuleRegistry.State.ENABLED && modules().state("zoom")==ModuleRegistry.State.DISABLED,"unbinding leaves enabled selected module and disabled peer states unchanged");
                check(!b.mapping("zoom").consumeClick(),"confirmed clear drains queued peer presses rather than replaying newly conflict-free activation");
                try{String options=java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("options.txt"));check(options.contains("key_"+b.mapping("fullbright").getName()+":"+com.mojang.blaze3d.platform.InputConstants.UNKNOWN),"explicit clear persists unbound mapping through Vanilla options save");}catch(java.io.IOException failure){throw new java.io.UncheckedIOException(failure);}
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"binding tools leave exact Nova profile bytes unchanged");
            });
            context.setScreen(()->null);
            context.runOnClient(client->{var b=nova.bindingFeatures();b.tick();check(modules().state("zoom")==ModuleRegistry.State.DISABLED,"held peer does not activate after conflict removal or leaving review");b.mapping("zoom").setDown(false);b.tick();});
            // Prepare a live native confirmation before an actual ClientLevel transition.
            context.runOnClient(client->{var b=nova.bindingFeatures();b.mapping("fullbright").setKey(PlatformKeys.bindingKey(com.mojang.blaze3d.platform.InputConstants.KEY_F8));net.minecraft.client.KeyMapping.resetMapping();client.gui.setScreen(ValueReviewScreen.bindingClear(null,modules(),b,b.prepareUnbind("fullbright")));});
            var boundary=context.computeOnClient(client->sessionButton(client,"Belegung lösen"));
            world.getServer().runCommand("gamemode spectator @a");world.getServer().runCommand("execute in minecraft:the_nether run tp @a 0 100 0");
            context.waitFor(client->client.level.dimension().equals(net.minecraft.world.level.Level.NETHER));context.waitTicks(3);
            context.runOnClient(client->{clickSessionButton(boundary);check(nova.bindingFeatures().bound("fullbright") && !boundary.active,"actual dimension transition invalidates pending native binding clear");});
            context.setScreen(()->null);
            world.getServer().runCommand("execute in minecraft:overworld run tp @a "+position.x+" "+position.y+" "+position.z);context.waitFor(client->client.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD));context.waitTicks(3);world.getServer().runCommand("gamemode survival @a");
            System.out.println("UNKNOWN_NOVA_BINDING_TOOLS_WORLD_PASS: real conflict metadata/search, read-only review, observed rebind ABA invalidation, one-shot single-key Vanilla-save clear with unchanged peers/profile/module states, queued/held peer non-replay and actual dimension cancellation; no physical input or unobserved external-rebind claim");
        }finally{
            context.setScreen(()->null);context.runOnClient(client->{var b=nova.bindingFeatures();b.mapping("fullbright").setKey(original);b.mapping("zoom").setKey(otherOriginal);b.mapping("fullbright").setDown(false);b.mapping("zoom").setDown(false);net.minecraft.client.KeyMapping.resetMapping();b.worldChanged();b.snapshot();client.options.save();modules().disable("fullbright");modules().disable("zoom");});
        }
    }
    private void testModuleBindings(){
        stage="module-hotkey-gameplay-and-boundaries";
        context.runOnClient(client->{
            var bindings=nova.bindingFeatures();var key=bindings.mapping("fullbright");var other=bindings.mapping("zoom");
            var original=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(key);
            var otherOriginal=net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(other);
            byte[] profile=nova.profileFeatures().snapshot();
            var assigned=PlatformKeys.bindingKey(com.mojang.blaze3d.platform.InputConstants.KEY_F8);
            try{
                key.setKey(assigned);net.minecraft.client.KeyMapping.resetMapping();check(!bindings.conflict("fullbright"),"isolated fixture hotkey has no Vanilla conflict");
                bindings.worldChanged();key.setDown(false);bindings.tick();bindings.tick();
                key.setDown(true);net.minecraft.client.KeyMapping.click(assigned);bindings.tick();check(modules().state("fullbright")==ModuleRegistry.State.ENABLED,"fresh gameplay binding toggles module on");
                for(int i=0;i<12;i++){net.minecraft.client.KeyMapping.click(assigned);bindings.tick();}
                check(modules().state("fullbright")==ModuleRegistry.State.ENABLED,"held/repeated queued module key cannot oscillate");
                key.setDown(false);bindings.tick();key.setDown(true);net.minecraft.client.KeyMapping.click(assigned);bindings.tick();check(modules().state("fullbright")==ModuleRegistry.State.DISABLED,"release and fresh press toggles module off");
                key.setDown(false);bindings.tick();other.setKey(assigned);net.minecraft.client.KeyMapping.resetMapping();check(bindings.conflict("fullbright") && bindings.conflict("zoom"),"duplicate module mappings conflict symmetrically");
                key.setDown(true);net.minecraft.client.KeyMapping.click(assigned);bindings.tick();check(modules().state("fullbright")==ModuleRegistry.State.DISABLED && modules().state("zoom")==ModuleRegistry.State.DISABLED,"conflict blocks both toggles");
                other.setKey(otherOriginal);net.minecraft.client.KeyMapping.resetMapping();bindings.tick();check(modules().state("fullbright")==ModuleRegistry.State.DISABLED,"resolving conflict while held never defers activation");
                key.setDown(false);bindings.tick();client.gui.setScreen(new NovaScreen(modules(),nova.timerFeature(),nova.profileFeatures()));
                key.setDown(true);net.minecraft.client.KeyMapping.click(assigned);bindings.tick();client.gui.setScreen(null);bindings.tick();check(!key.consumeClick() && modules().state("fullbright")==ModuleRegistry.State.DISABLED,"screen boundary drains presses without replay on return");
                check(java.util.Arrays.equals(profile,nova.profileFeatures().snapshot()),"Vanilla module bindings stay outside Nova profile schema and bytes");
                key.setDown(false);bindings.tick();net.minecraft.client.KeyMapping.click(assigned);bindings.worldChanged();bindings.tick();check(modules().state("fullbright")==ModuleRegistry.State.DISABLED,"world boundary drains pending hotkey");
            }finally{
                client.gui.setScreen(null);key.setDown(false);other.setDown(false);key.setKey(original);other.setKey(otherOriginal);net.minecraft.client.KeyMapping.resetMapping();bindings.worldChanged();
                if(modules().state("fullbright")==ModuleRegistry.State.ENABLED)modules().disable("fullbright");if(modules().state("zoom")==ModuleRegistry.State.ENABLED)modules().disable("zoom");
            }
        });
        System.out.println("UNKNOWN_NOVA_MODULE_BINDINGS_WORLD_PASS: real gameplay context with synthetic Vanilla key queue/down flags, fresh toggle/release, repeat suppression, exact mapping conflicts, screen/world drain and unchanged profile bytes; not physical keyboard/OS-focus proof");
    }
    @Override public void runTest(ClientGameTestContext context){
        this.context=context;
        try{
            context.runOnClient(client->nova=FabricLoader.getInstance().getEntrypoints("client",ClientModInitializer.class).stream().filter(NovaClient.class::isInstance).map(NovaClient.class::cast).findFirst().orElseThrow());
            context.waitForScreen(TitleScreen.class);
            stage="title-minus-event";
            context.getInput().pressKey(options->nova.workspaceBinding());
            context.waitForScreen(NovaScreen.class);
            context.takeScreenshot("nova-title-workspace");
            context.setScreen(()->null);
            stage="create-disposable-singleplayer-world";
            try(var created=context.worldBuilder().create()){
                world=created;
                world.getServer().runCommand("gamemode survival @a");
                context.waitTicks(3);
                context.waitFor(client->client.player!=null && client.level!=null && client.gui.screen()==null);
                context.waitTicks(3);
                context.runOnClient(client->{check(!client.player.isCreative() && !client.player.isSpectator() && client.player.isAlive(),"actual survival fixture");for(var d:modules().definitions())check(modules().state(d.id())==ModuleRegistry.State.DISABLED,"default off on world join: "+d.id());});
                testModuleBindings();testBindingTools();testSettingsBrowser();testValueTools();
                context.runOnClient(client->check(!NovaRendering.suppressHurt() && !NovaRendering.suppressBob(),"camera comfort leaves actual initial world motion vanilla until enabled"));
                stage="passive-observation-profile-identity-and-loaded-blocks";
                // Fixture setup only: explicitly load the four test chunks, never in production scanner code.
                world.getServer().runOnServer(server->{for(int x=-1;x<=0;x++)for(int z=-1;z<=0;z++)server.overworld().getChunk(x,z);});
                // Disposable classifier fixture, not a natural-growth test: random ticks
                // can create extra buds on the budding block while slower launcher/UI
                // screenshots run, invalidating the fixed five/three-kind expectations.
                // Freeze random block growth BEFORE placing that fixture; keep the exact
                // scanner assertions, budgets and production world behavior unchanged.
                world.getServer().runCommand("gamerule minecraft:random_tick_speed 0");
                world.getServer().runCommand("fill -3 199 -3 3 199 3 minecraft:stone");
                world.getServer().runCommand("fill -3 200 -3 3 204 3 minecraft:air");
                world.getServer().runCommand("setblock 1 200 0 minecraft:budding_amethyst");
                world.getServer().runCommand("setblock -1 200 0 minecraft:amethyst_cluster");
                world.getServer().runCommand("setblock 0 200 1 minecraft:small_amethyst_bud");
                world.getServer().runCommand("setblock 1 200 1 minecraft:medium_amethyst_bud");
                world.getServer().runCommand("setblock -1 200 1 minecraft:large_amethyst_bud");
                world.getServer().runCommand("tp @a 0.5 200 0.5");
                context.waitFor(client->client.player.blockPosition().equals(new net.minecraft.core.BlockPos(0,200,0)) && client.level.getBlockState(new net.minecraft.core.BlockPos(1,200,0)).is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST));
                context.waitTicks(3);
                context.runOnClient(client->{
                    var observer=nova.observationFeatures();
                    String name=client.getConnection().getPlayerInfo(client.player.getUUID()).getProfile().name();
                    client.gui.setScreen(new ObservationScreen(null,observer,0));
                    var field=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();field.setValue(name);
                });
                context.clickScreenButton("Hinzufügen");
                context.runOnClient(client->{
                    check(nova.observationFeatures().watch().members().size()==1 && nova.observationFeatures().watch().members().getFirst().id()==null,"native add action records only explicit name, initially unbound");
                    setting("staff-detector","sample-ticks",5);setting("amethyst-scanner","radius",2);setting("amethyst-scanner","refresh-ticks",200);
                    modules().enable("staff-detector");modules().enable("amethyst-scanner");client.gui.setScreen(null);
                });
                context.waitFor(client->nova.observationFeatures().result()!=null && nova.observationFeatures().watch().members().getFirst().present());
                context.runOnClient(client->{
                    var observer=nova.observationFeatures();var result=observer.result();var member=observer.watch().members().getFirst();
                    check(member.id().equals(client.player.getUUID()) && member.present() && !member.spectator(),"bind only to actually received local profile UUID");
                    check(observer.watch().history().size()==1,"one initial presence event, no periodic spam");
                    check(result.checked()+result.unavailable()==125 && result.matches()>=2,"completed real bounded cube contains known fixture blocks");
                    check(result.hits().contains(new dev.unknownnova.core.features.combined.ObservationRules.Hit(1,200,0,true)),"actual budding block found");
                    check(result.hits().contains(new dev.unknownnova.core.features.combined.ObservationRules.Hit(-1,200,0,false)),"actual supported full cluster found");
                    check(observer.maxReads()>0 && observer.maxReads()<=128,"adapter includes all samples within tick budget");
                    client.gui.setScreen(new ObservationScreen(null,observer,1));
                });
                context.waitForScreen(ObservationScreen.class);context.waitTicks(3);context.takeScreenshot("nova-passive-amethyst-results");context.setScreen(()->null);
                testAmethystExpansion();testBlockEsp();
                world.getServer().runCommand("gamemode spectator @a");
                context.waitFor(client->nova.observationFeatures().watch().members().getFirst().spectator());
                context.runOnClient(client->check(nova.observationFeatures().watch().history().getFirst().spectator(),"actual PlayerInfo game-mode update, not invisible/staff inference"));
                world.getServer().runCommand("gamemode survival @a");context.waitFor(client->!nova.observationFeatures().watch().members().getFirst().spectator());
                testWatchManagement();
                context.runOnClient(client->{
                    var observer=nova.observationFeatures();modules().disable("staff-detector");modules().disable("amethyst-scanner");
                    check(observer.result()==null && !observer.collecting(),"disable clears scan results and work");
                    check(observer.markerLines().isEmpty(),"disabled scanner retains no marker geometry");
                    check(observer.watch().members().size()==1 && !observer.watch().members().getFirst().sampled() && observer.watch().history().isEmpty(),"disable keeps explicit list but removes observations");
                });
                int scanReads=context.computeOnClient(client->nova.observationFeatures().reads());context.waitTicks(3);
                check(context.computeOnClient(client->nova.observationFeatures().reads())==scanReads,"no disabled block reads");
                world.getServer().runOnServer(server->{
                    check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(1,200,0)).is(net.minecraft.world.level.block.Blocks.BUDDING_AMETHYST),"scanner did not mutate server block");
                    check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(-1,200,0)).is(net.minecraft.world.level.block.Blocks.AMETHYST_CLUSTER),"scanner did not mine cluster");
                });
                System.out.println("UNKNOWN_NOVA_OBSERVATION_WORLD_PASS: actual received UUID/game-mode transitions and loaded budding/cluster blocks, bounded reads/disable cleanup; disposable integrated world, not hidden-player/geode/physical-input acceptance");
                testUtilityTools();testAutoToolUnion();testAutoToolInventory();stage="sprint-six-area-union";new WorldInventorySmokeSprint(context,world,nova,this::check).run();
                stage="raven-independent-telemetry-and-combined-entity-glow";
                world.getServer().runCommand("summon minecraft:cow 2 200 0");
                world.getServer().runCommand("summon minecraft:item 2 201 -2 {Item:{id:\"minecraft:diamond\",count:1},PickupDelay:32767s,NoGravity:1b}");
                world.getServer().runCommand("summon minecraft:tnt -2 200 1 {fuse:6000}");
                world.getServer().runCommand("effect give @a minecraft:speed 60 1 true");
                world.getServer().runOnServer(server->server.getPlayerList().getPlayers().getFirst().addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HASTE,200,0,true,false)));
                world.getServer().runCommand("setblock 0 201 2 minecraft:obsidian");
                world.getServer().runOnServer(server->{var player=server.getPlayerList().getPlayers().getFirst();var tool=new ItemStack(Items.IRON_PICKAXE);tool.setDamageValue(42);player.getInventory().setItem(0,tool);player.getInventory().setSelectedSlot(0);player.inventoryMenu.broadcastChanges();});
                world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().getInventory().getItem(0).is(Items.IRON_PICKAXE),"authoritative telemetry fixture tool installed before client receipt"));
                stage="raven-fixture-receive-cow";context.waitFor(client->{for(var entity:client.level.entitiesForRendering())if(entity instanceof net.minecraft.world.entity.Mob)return true;return false;});
                stage="raven-fixture-receive-drop";context.waitFor(client->{for(var entity:client.level.entitiesForRendering())if(entity instanceof net.minecraft.world.entity.item.ItemEntity)return true;return false;});
                stage="raven-fixture-receive-tnt";context.waitFor(client->{for(var entity:client.level.entitiesForRendering())if(entity instanceof net.minecraft.world.entity.item.PrimedTnt)return true;return false;});
                stage="raven-fixture-receive-effect-and-tool";context.waitFor(client->!client.player.getActiveEffects().isEmpty() && client.player.getInventory().getItem(0).is(Items.IRON_PICKAXE));
                stage="raven-combined-entity-glow";
                context.runOnClient(client->{
                    client.player.getInventory().setSelectedSlot(0);modules().enable("player-esp");
                    for(var entity:client.level.entitiesForRendering())if(entity instanceof net.minecraft.world.entity.Mob || entity instanceof net.minecraft.world.entity.item.ItemEntity || entity instanceof net.minecraft.world.entity.item.PrimedTnt)check(!client.shouldEntityAppearGlowing(entity),"new ESP categories default off in same canonical module");
                    setting("player-esp","mobs",true);setting("player-esp","items",true);setting("player-esp","primed-tnt",true);
                });context.waitTicks(2);
                context.runOnClient(client->{
                    for(var entity:client.level.entitiesForRendering())if((entity instanceof net.minecraft.world.entity.Mob || entity instanceof net.minecraft.world.entity.item.ItemEntity || entity instanceof net.minecraft.world.entity.item.PrimedTnt) && client.player.distanceToSqr(entity)<=128*128){
                        check(client.shouldEntityAppearGlowing(entity),"actual Minecraft glow hook selects loaded mob/drop/TNT");
                        check(!entity.isCurrentlyGlowing(),"render-only outline never mutates synchronized entity glow flag");
                    }
                    modules().enable("status-hud");modules().enable("tnt-timer");modules().enable("break-progress");
                    client.player.setYRot(0);client.player.setXRot(0);
                });
                stage="raven-telemetry-player-effect-and-fuse";
                context.waitFor(client->!nova.telemetryFeatures().tntSamples().isEmpty() && nova.telemetryFeatures().statusLines().size()>=6 && nova.telemetryFeatures().frames("status-hud")>0 && nova.telemetryFeatures().frames("tnt-timer")>0);
                var expectedHealth=new java.util.concurrent.atomic.AtomicReference<String>();
                var sampledStatus=new java.util.concurrent.atomic.AtomicReference<java.util.List<String>>();
                context.runOnClient(client->{var once=new java.util.concurrent.atomic.AtomicBoolean(true);ClientTickEvents.END_CLIENT_TICK.register(mc->{
                    if(once.getAndSet(false)&&mc.player!=null){
                        var p=mc.player;expectedHealth.set(String.format(java.util.Locale.ROOT,"Leben %.1f / %.1f · Abs. %.1f",p.getHealth(),p.getMaxHealth(),p.getAbsorptionAmount()));
                        sampledStatus.set(nova.telemetryFeatures().statusLines());
                    }
                });});
                context.waitFor(client->sampledStatus.get()!=null);
                context.runOnClient(client->{
                    var telemetry=nova.telemetryFeatures();var p=client.player;
                    check(sampledStatus.get().contains(expectedHealth.get()),"actual player health/absorption matches status snapshot at real END_CLIENT_TICK: expected="+expectedHealth.get()+", sampled="+sampledStatus.get());
                    check(telemetry.statusLines().stream().anyMatch(line->line.startsWith("Haupthand:")),"actual held damageable tool durability displayed: sampled="+sampledStatus.get()+", now="+telemetry.statusLines()+", held="+p.getMainHandItem()+", selected="+p.getInventory().getSelectedSlot()+", option="+modules().definitions().stream().filter(d->d.id().equals("status-hud")).findFirst().orElseThrow().settings().stream().filter(s->s.id().equals("held-durability")).findFirst().orElseThrow().value());
                    check(p.getActiveEffects().stream().anyMatch(effect->telemetry.statusLines().stream().anyMatch(line->line.startsWith(effect.getEffect().value().getDisplayName().getString()))),"actual received active effect displayed");
                    for(var sample:telemetry.tntSamples()){
                        var entity=client.level.getEntity(sample.id());check(entity instanceof net.minecraft.world.entity.item.PrimedTnt,"only actual primed TNT sampled");
                        int fuse=((net.minecraft.world.entity.item.PrimedTnt)entity).getFuse();check(Math.abs((long)fuse-sample.ticks())<=2,"display uses actual local fuse ticks, no minigame guess");
                    }
                    check(telemetry.maxEntityReads()>0 && telemetry.maxEntityReads()<=256,"TNT adapter bounds all visited entities");
                });
                stage="status-effect-duration-sort-and-ambient-filter";
                context.waitFor(client->client.player.getActiveEffects().size()>=2);
                context.runOnClient(client->{
                    var ambient=client.player.getActiveEffects().stream().filter(net.minecraft.world.effect.MobEffectInstance::isAmbient).findFirst().orElseThrow();
                    String label=ambient.getEffect().value().getDisplayName().getString();
                    check(nova.telemetryFeatures().statusLines().stream().filter(line->line.contains(" · ") && !line.startsWith("Leben") && !line.startsWith("Hunger")).findFirst().orElseThrow().startsWith(label),"shorter ambient effect listed before longer speed effect");
                    setting("status-hud","ambient-effects",false);
                });context.waitTicks(2);
                context.runOnClient(client->{
                    String label=client.player.getActiveEffects().stream().filter(net.minecraft.world.effect.MobEffectInstance::isAmbient).findFirst().orElseThrow().getEffect().value().getDisplayName().getString();
                    check(nova.telemetryFeatures().statusLines().stream().noneMatch(line->line.startsWith(label)),"ambient filter hides row without removing received effect");
                    setting("status-hud","ambient-effects",true);
                });
                testPassiveStatusOptions();
                testEquipmentAndUrgency();
                stage="raven-natural-manual-break-stage";
                set("break-progress","target-details",true);
                context.getInput().holdKey(options->options.keyAttack);
                context.waitFor(client->nova.telemetryFeatures().breakStage()>=0 && nova.telemetryFeatures().frames("break-progress")>0);
                context.runOnClient(client->check(client.gameMode.isDestroying() && nova.telemetryFeatures().breakLines().contains(dev.unknownnova.core.features.combined.HudRules.breaking(nova.telemetryFeatures().breakStage())),"actual vanilla manual breaking stage, no speed modification"));
                context.waitFor(client->nova.telemetryFeatures().breakLines().contains("Blickziel: minecraft:obsidian"));
                context.runOnClient(client->{check(nova.telemetryFeatures().breakLines().contains("Blickblock XYZ 0 / 201 / 2"),"received crosshair block details during manual vanilla breaking");check(nova.telemetryFeatures().breakLines().contains("Blickziel, kein bestätigter Abbaublock"),"crosshair sample never misrepresents authoritative mining target");});
                context.getInput().releaseKey(options->options.keyAttack);context.waitFor(client->nova.telemetryFeatures().breakLines().isEmpty());set("break-progress","target-details",false);
                context.runOnClient(client->passiveDisplayCoverage|=16);
                System.out.println("UNKNOWN_NOVA_BREAK_TARGET_DETAILS_WORLD_PASS: received loaded crosshair obsidian ID/position during natural manual breaking, explicit non-authoritative target label and release clearing; no speed/action modification");
                context.takeScreenshot("nova-raven-independent-telemetry");
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitTicks(2);
                int statusFrames=context.computeOnClient(client->nova.telemetryFeatures().frames("status-hud")),tntFrames=context.computeOnClient(client->nova.telemetryFeatures().frames("tnt-timer"));context.waitTicks(3);
                context.runOnClient(client->{check(nova.telemetryFeatures().frames("status-hud")==statusFrames && nova.telemetryFeatures().frames("tnt-timer")==tntFrames,"both telemetry cards inherit vanilla F1 hide conditions");});
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->nova.telemetryFeatures().frames("status-hud")>statusFrames);
                context.runOnClient(client->{
                    modules().disable("player-esp");for(String id:TelemetryModules.IDS)modules().disable(id);
                    check(modules().state("camera-comfort")==ModuleRegistry.State.DISABLED && !NovaRendering.suppressHurt() && !NovaRendering.suppressBob(),"telemetry cleanup leaves unrelated camera comfort disabled");
                check(nova.telemetryFeatures().statusLines().isEmpty() && nova.telemetryFeatures().tntSamples().isEmpty() && nova.telemetryFeatures().breakLines().isEmpty(),"disable clears every telemetry snapshot");
                    for(var entity:client.level.entitiesForRendering())if(entity instanceof net.minecraft.world.entity.Mob || entity instanceof net.minecraft.world.entity.item.ItemEntity || entity instanceof net.minecraft.world.entity.item.PrimedTnt)check(!client.shouldEntityAppearGlowing(entity),"disable restores all categories to vanilla rendering");
                });
                world.getServer().runOnServer(server->check(server.overworld().getBlockState(new net.minecraft.core.BlockPos(0,201,2)).is(net.minecraft.world.level.block.Blocks.OBSIDIAN),"passive break display did not accelerate/mine fixture block"));
                world.getServer().runCommand("kill @e[type=minecraft:tnt]");world.getServer().runCommand("kill @e[type=minecraft:cow]");world.getServer().runCommand("kill @e[type=minecraft:item]");world.getServer().runCommand("effect clear @a");
                System.out.println("UNKNOWN_NOVA_RAVEN_WORLD_PASS: actual entity-glow delegation without entity flag writes, player/effect/held-tool snapshots, local TNT fuse, natural manual break stages, F1 and cleanup; own independent code, no Raven/hidden-entity/server timing/physical-input parity claim");
                stage="camera-comfort-actual-render-hooks-and-authoritative-damage";
                boolean savedBob=context.computeOnClient(client->client.options.bobView().get());
                double savedTilt=context.computeOnClient(client->client.options.damageTiltStrength().get());
                int hurtBefore=context.computeOnClient(client->nova.viewFeatures().hurtSuppressed()),bobBefore=context.computeOnClient(client->nova.viewFeatures().bobSuppressed());
                enable("camera-comfort");
                context.waitFor(client->nova.viewFeatures().hurtSuppressed()>hurtBefore && (!savedBob || nova.viewFeatures().bobSuppressed()>bobBefore));
                float healthBefore=context.computeOnClient(client->client.player.getHealth());
                stage="camera-comfort-authoritative-single-player-damage";
                world.getServer().runCommand("damage @p 1 minecraft:generic");context.waitFor(client->client.player.getHealth()<healthBefore);
                context.runOnClient(client->{
                    check(NovaRendering.suppressHurt() && NovaRendering.suppressBob(),"both explicit comfort render gates active");
                    check(client.options.bobView().get()==savedBob && client.options.damageTiltStrength().get()==savedTilt,"comfort never changes saved bob or damage tilt options");
                    setting("camera-comfort","damage-tilt",false);
                });context.waitTicks(2);
                int unselectedHurt=context.computeOnClient(client->nova.viewFeatures().hurtSuppressed());context.waitTicks(3);
                context.runOnClient(client->{
                    check(!NovaRendering.suppressHurt() && NovaRendering.suppressBob(),"hurt and walking suppression are independent");
                    check(nova.viewFeatures().hurtSuppressed()==unselectedHurt,"actual unselected hurt render hook delegates to vanilla");
                    modules().disable("camera-comfort");check(!NovaRendering.suppressHurt() && !NovaRendering.suppressBob(),"disable immediately restores vanilla motion hooks");
                    setting("camera-comfort","damage-tilt",true);
                });
                System.out.println("UNKNOWN_NOVA_COMFORT_WORLD_PASS: actual required GameRenderer hooks, separate selectors, unchanged saved options, received authoritative damage still lowers health and disable delegates; no damage protection or physical motion/pixel approval");
                stage="camera-only-time-override-and-clock-isolation";
                world.getServer().runCommand("gamerule minecraft:advance_time false");
                world.getServer().runCommand("gamerule minecraft:advance_weather false");
                world.getServer().runCommand("weather clear");
                world.getServer().runCommand("time set 6000");
                context.waitFor(client->client.level.getDefaultClockTime()==6000);
                context.waitTicks(3);
                var noon=context.computeOnClient(WorldInventorySmoke::sky);
                int skyDarken=context.computeOnClient(client->client.level.getSkyDarken());
                long gameTick=world.getServer().computeOnServer(server->server.overworld().getGameTime());
                int samplesBefore=context.computeOnClient(client->nova.timeFeatures().samples());
                set("time-changer","time",18000);enable("time-changer");
                context.waitFor(client->nova.timeFeatures().samples()>samplesBefore); // normal render path, not just a bridge invocation
                var midnight=context.computeOnClient(WorldInventorySmoke::sky);
                context.runOnClient(client->{
                    check(midnight.sun()!=noon.sun() && midnight.stars()>noon.stars() && midnight.light()<noon.light(),"actual camera probe samples selected midnight sun/stars/sky light");
                    check(!java.util.Objects.equals(midnight.sky(),noon.sky()) && !java.util.Objects.equals(midnight.fog(),noon.fog()),"actual camera sky/fog colors change");
                    check(client.level.getDefaultClockTime()==6000 && client.level.getSkyDarken()==skyDarken,"client synchronized time and gameplay sky darkening unchanged");
                    check(client.level.environmentAttributes().getDimensionValue(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE)==noon.sun(),"world environment remains noon, only camera differs");
                    check(nova.timeFeatures().cached(),"separate visual environment exists only while sampled");
                });
                world.getServer().runOnServer(server->{check(server.overworld().getDefaultClockTime()==6000,"visual time never changes authoritative server day time");check(server.overworld().getGameTime()>gameTick,"server simulation keeps advancing");});
                context.takeScreenshot("nova-visual-midnight-server-noon");
                world.getServer().runCommand("time set 12000");context.waitFor(client->client.level.getDefaultClockTime()==12000);context.waitTicks(2);
                check(midnight.equals(context.computeOnClient(WorldInventorySmoke::sky)),"server time update does not overwrite selected visual phase");
                set("time-changer","time",6000);
                context.waitFor(client->sky(client).sun()==noon.sun());
                context.runOnClient(client->{
                    check(sky(client).equals(noon),"live setting invalidates separate visual timeline cache");
                    modules().disable("time-changer");
                    check(!nova.timeFeatures().cached(),"disable drops cached environment/world reference");
                    check(sky(client).sun()==client.level.environmentAttributes().getDimensionValue(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE),"disable immediately delegates to latest world time");
                });
                int disabledSamples=context.computeOnClient(client->nova.timeFeatures().samples());context.waitTicks(3);
                check(context.computeOnClient(client->nova.timeFeatures().samples())==disabledSamples,"disabled render sampling does not retain active override");
                set("time-changer","time",18000);enable("time-changer");context.waitFor(client->nova.timeFeatures().samples()>disabledSamples);
                check(midnight.equals(context.computeOnClient(WorldInventorySmoke::sky)),"re-enable builds fresh visual environment with current setting");
                context.runOnClient(client->modules().disable("time-changer"));
                world.getServer().runOnServer(server->check(server.overworld().getDefaultClockTime()==12000,"disable/re-enable leaves latest authoritative time intact"));
                stage="time-ambience-six-area-union";new WorldInventorySmokeAmbience(context,world,nova,this::check).run();
                stage="zoom-camera-hook-and-world-info-hud";
                double savedFov=context.computeOnClient(client->client.options.fov().get().doubleValue());
                double savedSensitivity=context.computeOnClient(client->client.options.sensitivity().get());
                int zoomBefore=context.computeOnClient(client->nova.viewFeatures().zoomSamples());
                enable("zoom");context.waitTicks(3);
                context.runOnClient(client->{
                    check(NovaRendering.fov(80)==80,"hold-to-zoom delegates when key up");
                    check(nova.viewFeatures().zoomSamples()==zoomBefore,"camera never zooms without held key");
                });
                context.getInput().holdKey(options->nova.viewFeatures().zoomBinding());
                context.waitFor(client->nova.viewFeatures().zoomSamples()>zoomBefore);
                context.runOnClient(client->{
                    check(NovaRendering.fov(80)==20,"held zoom factor four");
                    check(client.options.fov().get().doubleValue()==savedFov,"saved FOV unchanged");
                    check(client.options.sensitivity().get()==savedSensitivity,"mouse option unchanged");
                });
                set("zoom","factor",8d);
                context.runOnClient(client->check(NovaRendering.fov(80)==10,"live zoom setting"));
                context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));
                context.runOnClient(client->check(NovaRendering.fov(80)==80,"GUI suspends held zoom"));
                context.getInput().releaseKey(options->nova.viewFeatures().zoomBinding());context.setScreen(()->null);
                context.runOnClient(client->check(NovaRendering.fov(80)==80,"key release restores zoom immediately"));
                context.runOnClient(client->modules().disable("zoom"));
                stage="optional-smooth-zoom-render-gates";
                context.runOnClient(client->{
                    setting("zoom","factor",4d);setting("zoom","transition-millis",200);setting("zoom","hold-key",false);modules().enable("zoom");check(NovaRendering.fov(80)==80,"smooth zoom begins at exact Vanilla FOV inside enable callback");
                });context.waitFor(client->NovaRendering.fov(80)==20);
                context.runOnClient(client->{
                    check(client.options.fov().get().doubleValue()==savedFov && client.options.sensitivity().get()==savedSensitivity,"smooth render transition never changes stored FOV or mouse options");
                    setting("zoom","hold-key",true);check(NovaRendering.fov(80)==80,"smooth mode key release restores Vanilla immediately");setting("zoom","hold-key",false);check(NovaRendering.fov(80)==80,"re-eligible smooth zoom starts fresh after release");
                });context.waitFor(client->NovaRendering.fov(80)==20);
                context.setScreen(()->new NovaScreen(modules(),nova.timerFeature()));context.runOnClient(client->check(NovaRendering.fov(80)==80,"smooth mode screen boundary resets instantly"));context.setScreen(()->null);
                context.runOnClient(client->{modules().disable("zoom");check(NovaRendering.fov(80)==80,"smooth mode disable delegates immediately");setting("zoom","factor",8d);setting("zoom","transition-millis",0);setting("zoom","hold-key",true);});
                System.out.println("UNKNOWN_NOVA_SMOOTH_ZOOM_WORLD_PASS: actual render bridge with optional timed entry, exact Vanilla start/target, key/screen/disable immediate reset and unchanged FOV/sensitivity options; pure fake-clock contracts cover intermediate trajectory, not physical input/focus/GPU proof");
                testZoomUnion();
                set("world-info","biome",true);set("world-info","horizontal-speed",true);
                enable("world-info");
                context.waitFor(client->nova.viewFeatures().hudFrames()>0);
                context.runOnClient(client->{
                    var lines=nova.viewFeatures().infoLines();
                    check(lines.contains(dev.unknownnova.core.features.combined.ViewRules.heading(client.player.getYRot())),"world-info heading from actual local yaw");
                    check(lines.stream().anyMatch(line->line.startsWith("Horizontal ")),"world-info explicitly local nominal horizontal velocity");
                    var key=client.level.getBiome(client.player.blockPosition()).unwrapKey().orElseThrow().identifier().toString();
                    check(lines.contains("Biom: "+key),"world-info biome ID matches actually loaded local chunk");
                });
                context.runOnClient(client->{
                    var p=client.player;var lines=nova.viewFeatures().infoLines();
                    check(lines.contains(dev.unknownnova.core.features.combined.ViewRules.position(p.getX(),p.getY(),p.getZ())),"world-info actual coordinates");
                    check(lines.stream().anyMatch(line->line.startsWith("Nether XZ")),"overworld linked coordinates");
                    check(lines.stream().anyMatch(line->line.equals(dev.unknownnova.core.features.combined.ViewRules.light(client.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,p.blockPosition()),client.level.getBrightness(net.minecraft.world.level.LightLayer.SKY,p.blockPosition())))),"HUD raw light matches actual client world");
                });
                stage="multi-hud-editor-actual-world-position-and-undo";
                context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()));
                context.clickScreenButton("HUD Layout");context.waitForScreen(HudLayoutScreen.class);
                context.clickScreenButton("Zentrieren");
                context.waitFor(client->{var b=nova.viewFeatures().infoBounds();return b!=null && b.x()==Math.round((client.getWindow().getGuiScaledWidth()-b.width())/2d) && b.y()==Math.round((client.getWindow().getGuiScaledHeight()-b.height())/2d);});
                context.runOnClient(client->{
                    check(modules().state("world-info")==ModuleRegistry.State.ENABLED,"layout editor preserves already-active World Info");
                    for(String id:TelemetryModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED,"layout samples never enable telemetry "+id);
                    var b=nova.viewFeatures().infoBounds();check(b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"actual shared card renderer uses bounded editor position");
                });
                stage="hud-grid-real-world-preview-release-and-live-render";
                byte[] beforeGrid=context.computeOnClient(client->nova.profileFeatures().snapshot());
                context.clickScreenButton("Raster: AUS");
                context.runOnClient(client->{
                    var editor=(HudLayoutScreen)client.gui.screen();var b=editor.selectedBounds();
                    double mx=b.x()+10,my=Math.max(56,b.y()+10);
                    var down=new net.minecraft.client.input.MouseButtonEvent(mx,my,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    var end=new net.minecraft.client.input.MouseButtonEvent(mx+21,my+21,new net.minecraft.client.input.MouseButtonInfo(0,0));
                    check(editor.mouseClicked(down,false) && editor.mouseDragged(end,21,21),"actual world raster native press/drag handled");
                    check(java.util.Arrays.equals(beforeGrid,nova.profileFeatures().snapshot()),"world raster preview never writes profile before release");
                    var preview=editor.selectedBounds();int marginX=Math.min(4,(editor.width-preview.width())/2),marginY=Math.min(4,(editor.height-preview.height())/2);
                    check((preview.x()%8==0 || preview.x()==marginX || preview.x()==editor.width-preview.width()-marginX) && (preview.y()%8==0 || preview.y()==marginY || preview.y()==editor.height-preview.height()-marginY),"world sample raster preview aligned or bounded at margins");
                    check(editor.mouseReleased(end),"actual world raster release commits gesture");
                    check(modules().state("world-info")==ModuleRegistry.State.ENABLED,"raster operation preserves already-enabled HUD");
                });
                context.waitTicks(3);
                context.runOnClient(client->{
                    var actual=nova.viewFeatures().infoBounds();var d=modules().definitions().stream().filter(def->def.id().equals("world-info")).findFirst().orElseThrow();
                    double x=(Double)d.settings().stream().filter(v->v.id().equals("hud-x")).findFirst().orElseThrow().value(),y=(Double)d.settings().stream().filter(v->v.id().equals("hud-y")).findFirst().orElseThrow().value();
                    var expected=dev.unknownnova.core.features.combined.HudRules.panel(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight(),actual.width(),actual.height(),x,y);
                    check(actual.equals(expected),"live world HUD consumes raster percentage commit using its own current content size");
                });
                context.takeScreenshot("nova-world-hud-grid-layout");context.clickScreenButton("Rückgängig");
                context.runOnClient(client->check(java.util.Arrays.equals(beforeGrid,nova.profileFeatures().snapshot()),"actual world raster undo restores exact pre-drag profile bytes"));
                System.out.println("UNKNOWN_NOVA_HUD_ALIGNMENT_WORLD_PASS: explicit grid control, actual native press/drag/preview/release in integrated world, unchanged pending profile bytes, live HUD percentage consumption and exact undo without activation; sample sizes not live collision or physical-input/pixel proof");
                context.clickScreenButton("Rückgängig");context.clickScreenButton("Zurück");context.waitForScreen(NovaScreen.class);
                context.setScreen(()->null);context.waitTicks(2);
                context.runOnClient(client->check(nova.viewFeatures().infoBounds().x()==4,"editor undo restores original actual left margin without toggling HUD"));
                System.out.println("UNKNOWN_NOVA_HUD_LAYOUT_WORLD_PASS: actual world navigation/editor center/undo, live shared card render bounds, preserves active World Info and disabled telemetry; no auto-save/physical/pixel acceptance");
                testWaypoints();testWaypointExchange();testWaypointManagement();testWaypointTools();testWaypointGeometry();testWaypointSets();
                context.takeScreenshot("nova-world-info-hud");
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitTicks(2);
                int hiddenFrames=context.computeOnClient(client->nova.viewFeatures().hudFrames());context.waitTicks(4);
                check(context.computeOnClient(client->nova.viewFeatures().hudFrames())==hiddenFrames,"F1 inherits hidden-HUD gate");
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);
                context.waitFor(client->nova.viewFeatures().hudFrames()>hiddenFrames);
                set("world-info","linked-position",false);set("world-info","light",false);set("world-info","heading",false);set("world-info","biome",false);set("world-info","horizontal-speed",false);context.waitTicks(2);
                context.runOnClient(client->{check(nova.viewFeatures().infoLines().size()==2,"HUD optional rows disabled");modules().disable("world-info");check(nova.viewFeatures().infoLines().isEmpty(),"HUD snapshot cleared on disable");});
                stage="bounded-loaded-light-survey-and-paged-settings";
                check(context.computeOnClient(client->nova.viewFeatures().lightReads())==0,"light survey defaults off, no sampling reads");
                enable("world-info");set("world-info","light-survey",true);set("world-info","survey-radius",1);
                context.waitFor(client->nova.viewFeatures().lightResult()!=null);
                context.runOnClient(client->{
                    var result=nova.viewFeatures().lightResult();var p=client.player.blockPosition();
                    check(result.x()==p.getX() && result.y()==p.getY() && result.z()==p.getZ(),"survey anchored at actual player block");
                    int[] block=new int[16],sky=new int[16];int missing=0;
                    for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=-1;y<=1;y++){
                        var sample=p.offset(x,y,z);
                        if(client.level.isOutsideBuildHeight(sample) || !client.level.hasChunkAt(sample)){missing++;continue;}
                        block[client.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,sample)]++;
                        sky[client.level.getBrightness(net.minecraft.world.level.LightLayer.SKY,sample)]++;
                    }
                    check(result.available()+result.unavailable()==27 && result.unavailable()==missing,"survey accounts all positions including unavailable");
                    check(result.block().equals(java.util.Arrays.stream(block).boxed().toList()) && result.sky().equals(java.util.Arrays.stream(sky).boxed().toList()),"completed light histograms match independent actual loaded-world reads");
                    check(nova.viewFeatures().maxLightReads()<=27,"adapter keeps bounded per-tick sample budget");
                });
                set("world-info","light-extrema",true);context.waitFor(client->nova.viewFeatures().lightResult()!=null && nova.viewFeatures().infoLines().stream().anyMatch(l->l.startsWith("Minimum ")));
                context.runOnClient(client->{
                    var result=nova.viewFeatures().lightResult();
                    int min=result.block().indexOf(result.block().stream().filter(v->v>0).findFirst().orElseThrow());int max=15;while(result.block().get(max)==0)max--;
                    check(result.minimum().block()==min && result.maximum().block()==max,"extrema agree with independently verified world histogram bins");
                    for(var sample:List.of(result.minimum(),result.maximum())){
                        check(Math.abs(sample.x()-result.x())<=result.radius() && Math.abs(sample.y()-result.y())<=1 && Math.abs(sample.z()-result.z())<=result.radius(),"extrema coordinates remain in original bounded grid");
                        var pos=new net.minecraft.core.BlockPos(sample.x(),sample.y(),sample.z());check(client.level.hasChunkAt(pos) && sample.block()==client.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,pos),"extremum points to an actual loaded sample at displayed light value");
                    }
                    check(nova.viewFeatures().infoLines().contains(dev.unknownnova.core.features.combined.ViewRules.extremum("Minimum",result.minimum())) && nova.viewFeatures().infoLines().contains(dev.unknownnova.core.features.combined.ViewRules.extremum("Maximum",result.maximum())),"same completed survey renders both extrema without separate scan");
                    check(nova.viewFeatures().maxLightReads()<=27,"extrema keep original shared sample budget");
                });
                set("world-info","light-extrema",false);context.waitTicks(2);context.runOnClient(client->check(nova.viewFeatures().infoLines().stream().noneMatch(l->l.startsWith("Minimum") || l.startsWith("Maximum")),"extrema toggle clears rows without disabling survey"));
                System.out.println("UNKNOWN_NOVA_LIGHT_EXTREMA_WORLD_PASS: completed shared bounded survey, actual loaded sample positions/values and histogram extrema, optional rows clear, unchanged 27-read cap; no second scan, source/spawn inference or physical pixel proof");
                context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(nova.registry(),nova.timerFeature()),nova.registry(),nova.registry().definitions().stream().filter(d->d.id().equals("world-info")).findFirst().orElseThrow()));
                // Real launcher and Loom have different viewport sizes/GUI scales. Visit all
                // bounded pages rather than assuming both numeric rows occupy page two.
                var numericSettings=new java.util.HashSet<String>();
                for(int page=0;page<16;page++){
                    boolean next=context.computeOnClient(client->{
                        var screen=client.gui.screen();
                        var widgets=screen.children().stream().filter(net.minecraft.client.gui.components.AbstractWidget.class::isInstance).map(net.minecraft.client.gui.components.AbstractWidget.class::cast).toList();
                        for(var widget:widgets){
                            check(widget.getX()>=0 && widget.getY()>=0 && widget.getX()+widget.getWidth()<=screen.width && widget.getY()+widget.getHeight()<=screen.height,"every paged setting widget stays inside actual launcher viewport");
                            if(widget instanceof net.minecraft.client.gui.components.EditBox)numericSettings.add(widget.getMessage().getString());
                        }
                        return widgets.stream().anyMatch(widget->widget.getMessage().getString().equals(">"));
                    });
                    if(!next)break;
                    context.clickScreenButton(">");
                }
                context.runOnClient(client->{
                    var expected=modules().definitions().stream().filter(d->d.id().equals("world-info")).findFirst().orElseThrow().settings().stream().filter(s->s.value() instanceof Number).map(Setting::title).collect(java.util.stream.Collectors.toSet());
                    check(expected.size()==4 && numericSettings.equals(expected),"paged World Info settings expose radius and threshold controls across actual viewport pages");
                });
                context.takeScreenshot("nova-paged-world-info-settings");context.setScreen(()->null);
                set("world-info","survey-radius",4);
                context.waitFor(client->nova.viewFeatures().lightResult()!=null && nova.viewFeatures().lightResult().radius()==4);
                context.runOnClient(client->{var result=nova.viewFeatures().lightResult();check(result.available()+result.unavailable()==243,"radius change replaces rather than mixes completed survey");check(nova.viewFeatures().maxLightReads()<=27,"largest grid still respects per-tick budget");});
                context.takeScreenshot("nova-loaded-light-survey");
                set("world-info","light-survey",false);context.waitTicks(2);
                int readsAfter=context.computeOnClient(client->nova.viewFeatures().lightReads());context.waitTicks(4);
                context.runOnClient(client->{check(nova.viewFeatures().lightResult()==null && nova.viewFeatures().lightReads()==readsAfter,"survey toggle clears result and stops reads");check(nova.viewFeatures().infoLines().stream().noneMatch(line->line.contains("LICHTRASTER")),"survey toggle removes diagnostic HUD rows");modules().disable("world-info");});
                // Keep block placement/restoration after the stable light comparison: received
                // block updates and the light engine need not become visible simultaneously.
                testDiagnosticDisplays();
                stage="manual-progress-editor-preview-and-hud";
                context.setScreen(()->new TimerScreen(nova.registry(),nova.timerFeature()));
                context.clickScreenButton("Fortschritt");context.waitForScreen(ProgressScreen.class);
                context.clickScreenButton("3 / 3");
                context.runOnClient(client->{
                    var field=client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow();
                    field.setValue("7");
                });
                context.clickScreenButton("Setzen");
                context.runOnClient(client->{
                    check(nova.timerFeature().milestones().completed()==3 && nova.timerFeature().milestones().bases()==7,"editor applies manual milestone and counter");
                    check(!nova.timerFeature().active() && !nova.timerFeature().timers().running(0),"editor never activates or starts timer");
                    client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("-1");
                });
                context.clickScreenButton("Setzen");
                context.runOnClient(client->{
                    check(nova.timerFeature().milestones().bases()==7,"invalid editor counter preserves previous value");
                    nova.timerFeature().milestones().setXPercent(100);nova.timerFeature().milestones().setYPercent(100);
                });
                context.clickScreenButton("Vorschau");context.waitForScreen(ProgressScreen.Preview.class);
                context.takeScreenshot("nova-progress-preview");
                context.runOnClient(client->check(!nova.timerFeature().active(),"preview leaves module disabled"));
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);context.waitForScreen(ProgressScreen.class);
                context.clickScreenButton("Position zurücksetzen");
                context.runOnClient(client->{var progress=nova.timerFeature().milestones();check(progress.xPercent()==0 && progress.yPercent()==0 && progress.completed()==3 && progress.bases()==7,"position reset preserves manual progress");});
                context.setScreen(()->null);int timerFrames=context.computeOnClient(client->TimerHud.frames());enable("progress-timers");
                context.waitFor(client->TimerHud.frames()>timerFrames);
                context.runOnClient(client->{
                    var b=nova.timerFeature().milestones().layout(client.getWindow().getGuiScaledWidth(),client.getWindow().getGuiScaledHeight());
                    check(b.x()>=0 && b.y()>=0 && b.x()+b.width()<=client.getWindow().getGuiScaledWidth() && b.y()+b.height()<=client.getWindow().getGuiScaledHeight(),"actual progress HUD bounds in viewport");
                    check(!nova.timerFeature().timers().running(0),"manual progress never auto-starts countdown");
                });
                context.takeScreenshot("nova-progress-world-hud");
                testProgressAppearance();
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitTicks(2);
                int hiddenTimerFrames=context.computeOnClient(client->TimerHud.frames());context.waitTicks(4);
                check(context.computeOnClient(client->TimerHud.frames())==hiddenTimerFrames,"progress HUD inherits F1 gate");
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->TimerHud.frames()>hiddenTimerFrames);
                context.runOnClient(client->modules().disable("progress-timers"));context.waitTicks(2);
                int disabledTimerFrames=context.computeOnClient(client->TimerHud.frames());context.waitTicks(3);
                check(context.computeOnClient(client->TimerHud.frames())==disabledTimerFrames,"disabled progress HUD stops extraction");
                testTimerTools();
                stage="explicit-local-profile-ui-roundtrip";
                context.runOnClient(client->NovaScreen.favoriteState().add("zoom"));
                byte[] profileSnapshot=context.computeOnClient(client->nova.profileFeatures().snapshot());
                context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()));
                context.clickScreenButton("Profile");context.waitForScreen(ProfileScreen.class);
                context.runOnClient(client->client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.EditBox.class::isInstance).map(net.minecraft.client.gui.components.EditBox.class::cast).findFirst().orElseThrow().setValue("ci-profile"));
                context.clickScreenButton("Speichern");context.waitForScreen(ValueReviewScreen.class);
                context.runOnClient(client->check(!nova.profileFeatures().list().contains("ci-profile"),"profile save requires second confirmation"));
                context.clickScreenButton("Speichern bestätigen");context.clickScreenButton("Zurück");
                context.runOnClient(client->{
                    check(nova.profileFeatures().list().contains("ci-profile"),"profile file listed after explicit save");
                    nova.timerFeature().milestones().setBases(0);nova.timerFeature().timers().setDurationSeconds(0,17);NovaScreen.favoriteState().clear();
                    setting("fullbright","gamma",32d);
                });
                context.clickScreenButton("Laden");context.waitForScreen(ProfileLoadScreen.class);
                context.runOnClient(client->check(nova.timerFeature().milestones().bases()==0,"profile load requires second confirmation"));
                context.clickScreenButton("Erfasstes Profil laden");
                context.runOnClient(client->{
                    check(java.util.Arrays.equals(profileSnapshot,nova.profileFeatures().snapshot()),"profile roundtrip restores all settings favorites and durations");
                    check(!nova.timerFeature().timers().running(0) && nova.timerFeature().timers().durationSeconds(0)==3600,"profile timer duration restored paused, never resumed");
                    for(var definition:modules().definitions())check(modules().state(definition.id())==ModuleRegistry.State.DISABLED,"profile never activates "+definition.id());
                    modules().enable("fullbright");nova.timerFeature().milestones().setBases(99);
                });
                context.clickScreenButton("Zurück");context.clickScreenButton("Laden");context.waitForScreen(ProfileLoadScreen.class);
                context.runOnClient(client->{check(!client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Erfasstes Profil laden")).findFirst().orElseThrow().active,"busy review confirmation disabled");check(modules().state("fullbright")==ModuleRegistry.State.ENABLED && nova.timerFeature().milestones().bases()==99,"active-module profile load refused without partial apply or implicit disable");});
                context.clickScreenButton("Zurück");context.clickScreenButton("Alle aus");
                context.runOnClient(client->check(modules().state("fullbright")==ModuleRegistry.State.ENABLED,"disable all requires explicit second confirmation"));
                context.clickScreenButton("Alle aus");context.clickScreenButton("Laden");context.waitForScreen(ProfileLoadScreen.class);context.clickScreenButton("Erfasstes Profil laden");
                context.runOnClient(client->check(java.util.Arrays.equals(profileSnapshot,nova.profileFeatures().snapshot()),"profile load succeeds only after explicit module disable"));
                context.takeScreenshot("nova-local-profiles");
                context.clickScreenButton("Zurück");context.clickScreenButton("Löschen");
                context.runOnClient(client->check(nova.profileFeatures().list().contains("ci-profile"),"profile delete requires second confirmation"));
                context.clickScreenButton("Löschen bestätigen");
                context.runOnClient(client->check(!nova.profileFeatures().list().contains("ci-profile"),"confirmed delete removes only test profile"));
                context.setScreen(()->null);
                testProfileUpgrades();
                stage="vanilla-sound-listener-real-playback-history";
                var soundProbe=new PlaybackProbe();
                context.runOnClient(client->client.getSoundManager().addListener(soundProbe));
                try{
                    int beforeSound=context.computeOnClient(client->nova.soundFeatures().accepted());
                    int rawBefore=context.computeOnClient(client->soundProbe.chests);
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    final int disabledRaw=rawBefore;context.waitFor(client->soundProbe.chests>disabledRaw);
                    context.runOnClient(client->check(!nova.soundFeatures().registered() && nova.soundFeatures().accepted()==beforeSound && nova.soundFeatures().observations().isEmpty(),"disabled sound module does not observe actual playback"));
                    set("sound-detector","entities",false);set("sound-detector","lifetime-seconds",30);enable("sound-detector");
                    int soundFrames=context.computeOnClient(client->nova.soundFeatures().hudFrames());
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    context.waitFor(client->nova.soundFeatures().observations().stream().anyMatch(entry->entry.id().equals("minecraft:block.chest.open")));
                    final int initialSoundFrames=soundFrames;context.waitFor(client->nova.soundFeatures().hudFrames()>initialSoundFrames);
                    context.runOnClient(client->{
                        check(nova.soundFeatures().registered(),"enabled sound module owns vanilla listener");
                        var entry=nova.soundFeatures().observations().stream().filter(e->e.id().equals("minecraft:block.chest.open")).findFirst().orElseThrow();
                        check(entry.count()==1 && Math.abs(entry.x()-client.player.getX()-3)<1,"real positional playback retained, not guessed actor");
                    });
                    context.setScreen(()->new ModuleSettingsScreen(new NovaScreen(nova.registry(),nova.timerFeature()),nova.registry(),nova.registry().definitions().stream().filter(d->d.id().equals("sound-detector")).findFirst().orElseThrow(),nova.soundFeatures()));
                    context.clickScreenButton("Sound-Verlauf");context.waitForScreen(SoundHistoryScreen.class);context.takeScreenshot("nova-sound-history");
                    context.clickScreenButton("Verlauf leeren");context.waitForScreen(ValueReviewScreen.class);
                    context.runOnClient(client->check(!nova.soundFeatures().observations().isEmpty(),"history clear review preserves playback until separate explicit confirmation"));
                    context.clickScreenButton("Historie leeren");context.waitTicks(2);
                    context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty(),"history clear and relative UI sounds leave no positional evidence"));
                    context.setScreen(()->null);
                    set("sound-detector","range",1d);rawBefore=context.computeOnClient(client->soundProbe.chests);
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    final int rangeRaw=rawBefore;context.waitFor(client->soundProbe.chests>rangeRaw);
                    context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty(),"configured range rejects sound confirmed by independent vanilla listener"));
                    set("sound-detector","range",64d);set("sound-detector","blocks",false);rawBefore=context.computeOnClient(client->soundProbe.chests);
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    final int categoryRaw=rawBefore;context.waitFor(client->soundProbe.chests>categoryRaw);
                    context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty(),"block category opt-out rejects real playback"));
                    set("sound-detector","blocks",true);set("sound-detector","lifetime-seconds",1);
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    context.waitFor(client->!nova.soundFeatures().observations().isEmpty());
                    context.waitFor(client->nova.soundFeatures().observations().isEmpty(),1200);
                    context.runOnClient(client->check(nova.soundFeatures().observations().isEmpty(),"actual monotonic sound expiry"));
                    set("sound-detector","lifetime-seconds",30);soundFrames=context.computeOnClient(client->nova.soundFeatures().hudFrames());
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    final int visibleSounds=soundFrames;context.waitFor(client->nova.soundFeatures().hudFrames()>visibleSounds);
                    context.takeScreenshot("nova-sound-hud");
                    context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitTicks(2);
                    int hiddenSoundFrames=context.computeOnClient(client->nova.soundFeatures().hudFrames());context.waitTicks(4);
                    check(context.computeOnClient(client->nova.soundFeatures().hudFrames())==hiddenSoundFrames,"sound HUD inherits F1 visibility gate");
                    context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_F1);context.waitFor(client->nova.soundFeatures().hudFrames()>hiddenSoundFrames);
                    context.runOnClient(client->modules().disable("sound-detector"));
                    context.runOnClient(client->check(!nova.soundFeatures().registered() && nova.soundFeatures().observations().isEmpty(),"disable removes sound listener and clears history"));
                    rawBefore=context.computeOnClient(client->soundProbe.chests);int acceptedAfter=context.computeOnClient(client->nova.soundFeatures().accepted());
                    world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    final int removedRaw=rawBefore;context.waitFor(client->soundProbe.chests>removedRaw);
                    check(context.computeOnClient(client->nova.soundFeatures().accepted())==acceptedAfter,"disabled sound listener has no new callbacks accepted");
                    enable("sound-detector");world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                    context.waitFor(client->nova.soundFeatures().accepted()>acceptedAfter);context.waitTicks(2);
                    check(context.computeOnClient(client->nova.soundFeatures().accepted())==acceptedAfter+1,"re-enable registers exactly one listener, not duplicates");
                    testSoundRoutes(soundProbe);testSoundHistoryTools(soundProbe);testSoundDiagnostics(soundProbe);testSessionTools(soundProbe);testUnifiedHud(soundProbe);testPrivacy(soundProbe);
                    context.runOnClient(client->modules().disable("sound-detector"));
                }finally{context.runOnClient(client->client.getSoundManager().removeListener(soundProbe));}
                stage="main-inventory-totem";
                fixture(false,false,false,false,false);int before=attempts();enable("auto-totem");waitTotem();
                check(attempts()==before+1,"one actual totem click");assertTotemServer(9,false);
                stage="occupied-offhand-protection-and-opt-in";
                fixture(false,false,true,false,false);before=attempts();enable("auto-totem");context.waitTicks(12);
                check(attempts()==before,"default must preserve occupied offhand");
                world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().getOffhandItem().is(Items.SHIELD),"server shield preserved"));
                set("auto-totem","replace-offhand",true);waitTotem();assertTotemServer(9,true);
                stage="selected-main-hand-protection";
                fixture(false,true,false,false,false);before=attempts();enable("auto-totem");context.waitTicks(12);
                check(attempts()==before,"never take selected main-hand totem");
                world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();check(p.getInventory().getItem(0).is(Items.TOTEM_OF_UNDYING) && p.getOffhandItem().isEmpty(),"server selected totem remains in main hand");});
                stage="hotbar-source-and-opt-out";
                fixture(true,false,false,false,false);before=attempts();set("auto-totem","include-hotbar",false);enable("auto-totem");context.waitTicks(12);
                check(attempts()==before,"hotbar opt-out");set("auto-totem","include-hotbar",true);waitTotem();assertTotemServer(5,false);
                stage="world-component-comparison-and-refill";
                fixture(false,false,false,true,false);
                context.runOnClient(client->{
                    var plain=client.player.getInventory().getItem(9);var low=client.player.getInventory().getItem(1);var named=client.player.getInventory().getItem(10);
                    check(InventoryModules.compatible(plain,low),"same components, different counts compatible");
                    check(!InventoryModules.sameStack(plain,low),"exact count mismatch detected");
                    check(!InventoryModules.compatible(plain,named),"custom name mismatch rejected");
                    check(InventoryModules.sameStack(named,named.copy()),"named snapshot preserves components");
                });
                before=attempts();enable("auto-replenish");context.waitFor(client->client.player.getInventory().getItem(1).getCount()==64);syncAction();
                check(attempts()==before+1,"one refill click");
                world.getServer().runOnServer(server->{
                    var inv=server.getPlayerList().getPlayers().getFirst().getInventory();
                    check(inv.getItem(1).is(Items.STONE) && inv.getItem(1).getCount()==64,"server hotbar refilled");
                    check(inv.getItem(9).getCount()==4,"server reserve retains displaced small stack");
                    check(inv.getItem(10).getCount()==64 && inv.getItem(10).get(DataComponents.CUSTOM_NAME)!=null,"server named stack untouched");
                    check(inv.getItem(1).getCount()+inv.getItem(9).getCount()+inv.getItem(10).getCount()==132,"server total item count conserved");
                });
                stage="named-only-reserve-rejected";
                fixture(false,false,false,true,true);before=attempts();enable("auto-replenish");context.waitTicks(12);
                check(attempts()==before,"named reserve cannot replace plain hotbar stack");
                testReplenishModes();
                stage="replenish-six-area-union";new WorldInventorySmokeReplenish(context,world,nova,this::check).run();
                stage="totem-six-area-offhand-policies";new WorldInventorySmokeOffhand(context,world,nova,this::check).run();
                stage="gui-and-held-use-input-gates";
                fixture(false,false,false,false,false);before=attempts();
                context.setScreen(()->new NovaScreen(nova.registry(),nova.timerFeature()));enable("auto-totem");context.waitTicks(12);
                check(attempts()==before,"nonpausing Nova screen must block clicks");context.setScreen(()->null);
                context.getInput().holdKey(options->options.keyUse);
                context.runOnClient(client->check(client.options.keyUse.isDown(),"actual synthetic held-use key state"));context.waitTicks(12);
                check(attempts()==before,"held use must block clicks");context.getInput().releaseKey(options->options.keyUse);waitTotem();assertTotemServer(9,false);
                stage="shared-budget-live-ticks";
                fixture(false,false,false,true,false);
                world.getServer().runOnServer(server->{var p=server.getPlayerList().getPlayers().getFirst();p.getInventory().setItem(11,new ItemStack(Items.TOTEM_OF_UNDYING));p.inventoryMenu.broadcastChanges();});
                context.waitTicks(3);
                var observed=new TickObservation();
                context.runOnClient(client->{observed.previous=nova.inventoryFeatures().attempts();ClientTickEvents.END_CLIENT_TICK.register(mc->{
                    if(!observed.active)return;
                    int current=nova.inventoryFeatures().attempts(),delta=current-observed.previous;observed.previous=current;
                    observed.maxDelta=Math.max(observed.maxDelta,delta);
                    if(delta>0)observed.order.add(mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)+":"+mc.player.getInventory().getItem(1).getCount());
                });observed.active=true;modules().enable("auto-totem");modules().enable("auto-replenish");});
                context.waitFor(client->observed.order.size()>=2);
                context.runOnClient(client->{observed.active=false;check(observed.maxDelta==1,"at most one observed click per real client tick");check(observed.order.equals(List.of("true:4","true:64")),"totem priority then nonstarved refill: "+observed.order);disableInventory();});
                syncAction();assertTotemServer(11,false);
                world.getServer().runOnServer(server->check(server.getPlayerList().getPlayers().getFirst().getInventory().getItem(1).getCount()==64,"server accepts coordinated refill"));
                stage="visual-time-dimension-transition-and-nether-delegation";
                context.runOnClient(client->nova.soundFeatures().routes().add("minecraft:block.chest.*",dev.unknownnova.core.features.combined.SoundRoutes.Route.IGNORE,0));
                var returnPosition=context.computeOnClient(client->client.player.position());
                set("auto-replenish","empty-hotbar",true);enable("auto-replenish");context.waitTicks(2);
                context.runOnClient(client->check(nova.inventoryFeatures().rememberedSlots()>0,"real hotbar templates retained before dimension transition"));
                context.runOnClient(client->{var t=nova.timerFeature().timers();t.setDurationSeconds(0,1);modules().enable("progress-timers");nova.timerFeature().start(0);});
                context.waitFor(client->!nova.timerFeature().timers().completions().isEmpty());
                context.runOnClient(client->{check(!nova.timerFeature().timers().completions().isEmpty(),"real timer history retained before dimension boundary");nova.timerFeature().timers().setDurationSeconds(0,3600);nova.timerFeature().start(0);});
                var oldWatchRemoval=context.computeOnClient(client->{var watch=nova.observationFeatures().watch();return watch.prepareRemoval(watch.inputs().getFirst());});
                var oldSoundRemoval=context.computeOnClient(client->nova.soundFeatures().routes().prepareRemoval(nova.soundFeatures().routes().rules().getFirst().id()));
                var oldWaypointContext=context.computeOnClient(client->nova.waypointFeatures().context());
                var oldWaypointTools=context.computeOnClient(client->new WaypointToolsScreen(null,nova.waypointFeatures(),nova.waypointFeatures().book().points().getFirst()));
                var oldWaypointDerivedReview=context.computeOnClient(client->{var service=nova.waypointFeatures();return ValueReviewScreen.waypointDerivation(null,service,service.context(),dev.unknownnova.core.features.combined.WaypointDerivations.copy(service.book(),service.book().points().getFirst().id(),"Old world copy"));});
                var oldUtilityHub=context.computeOnClient(client->new UtilityToolsScreen(null,modules(),nova.utilityHudFeatures(),"world-clock"));
                var oldWaypointSet=context.computeOnClient(client->new WaypointSetScreen(null,nova.waypointFeatures(),nova.waypointFeatures().book().points().getFirst()));
                var oldGeometryForm=context.computeOnClient(client->new WaypointGeometryScreen(null,nova.waypointFeatures(),nova.waypointFeatures().book().points().getFirst(),dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID));
                var oldGeometryReview=context.computeOnClient(client->{var service=nova.waypointFeatures();return ValueReviewScreen.waypointGeometry(null,service,service.context(),dev.unknownnova.core.features.combined.WaypointGeometry.prepare(service.book(),dev.unknownnova.core.features.combined.WaypointGeometry.Kind.GRID,service.book().points().getFirst().id(),null,"Old geometry copy",0,0,16,null));});
                var oldWaypointEditor=context.computeOnClient(client->WaypointEntryScreen.edit(null,nova.waypointFeatures(),nova.waypointFeatures().book().points().getFirst()));
                var capturedFund=context.computeOnClient(client->nova.waypointFeatures().observe("Alter Fund",-1.2,64.1,2.9));
                enable("time-changer");context.waitFor(client->nova.timeFeatures().cached());
                String dimensionClipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
                context.setScreen(()->SessionTransferScreen.sounds(null,nova.soundFeatures()));context.clickScreenButton("Export prüfen");
                var dimensionSoundConfirm=context.computeOnClient(client->sessionButton(client,"Bestätigen"));
                context.runOnClient(client->client.keyboardHandler.setClipboard("dimension sound sentinel"));
                world.getServer().runCommand("gamemode spectator @a");
                world.getServer().runCommand("execute in minecraft:the_nether run tp @a 0 100 0");
                context.waitFor(client->client.level.dimension().equals(net.minecraft.world.level.Level.NETHER));context.waitTicks(4);
                context.runOnClient(client->{
                    check(nova.timerFeature().timers().completions().isEmpty() && !nova.timerFeature().timers().running(0),"actual dimension boundary pauses timers and clears expiration history");
                    clickSessionButton(dimensionSoundConfirm);check(client.keyboardHandler.getClipboard().equals("dimension sound sentinel") && !dimensionSoundConfirm.active,"actual dimension transition invalidates prepared sound export and stale confirm widget");
                    check(nova.inventoryFeatures().rememberedSlots()==0 && modules().state("auto-replenish")==ModuleRegistry.State.DISABLED,"actual dimension replacement clears refill templates and disables owner");setting("auto-replenish","empty-hotbar",false);
                    check(nova.soundFeatures().routes().rules().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"dimension world boundary clears session sound rules and both routes");
                    check(!oldWatchRemoval.current() && !nova.observationFeatures().watch().remove(oldWatchRemoval),"actual dimension boundary invalidates captured watch removal without touching new world definitions");
                    check(!oldSoundRemoval.current() && !nova.soundFeatures().routes().remove(oldSoundRemoval),"actual world boundary invalidates captured sound removal plan without touching new world rules");
                    check(nova.observationFeatures().markerLines().isEmpty(),"actual dimension replacement clears all amethyst marker primitives");
                    var book=nova.waypointFeatures().book();check(book.points().size()==1,"PLAY connection waypoint book survives ClientLevel dimension replacement");book.select(book.points().getFirst().id());
                    check(nova.waypointFeatures().hud().get(1).equals("Andere Dimension: minecraft:overworld"),"cross-dimension target explicitly refuses distance or automatic Nether conversion");
                    check(modules().state("time-changer")==ModuleRegistry.State.DISABLED && !nova.timeFeatures().cached(),"actual dimension transition disables visual time and drops old world cache");
                    check(client.level.dimensionType().hasFixedTime() || client.level.dimensionType().skybox()!=net.minecraft.world.level.dimension.DimensionType.Skybox.OVERWORLD,"Nether is outside supported dynamic Overworld sky");
                });
                context.setScreen(()->new WaypointEntryScreen(null,nova.waypointFeatures(),capturedFund));
                context.runOnClient(client->{
                    check(!nova.waypointFeatures().accepts(capturedFund),"actual dimension transition invalidates captured observation world identity although PLAY book persists");
                    check(client.gui.screen().children().stream().filter(net.minecraft.client.gui.components.Button.class::isInstance).map(net.minecraft.client.gui.components.Button.class::cast).filter(b->b.getMessage().getString().equals("Prüfen")).noneMatch(b->b.active),"old-world observed coordinates cannot be prepared after dimension replacement");
                    check(!waypointConfirmUnsafe(client),"old-world observed confirmation remains unavailable");
                });
                context.setScreen(()->oldUtilityHub);context.runOnClient(client->{var old=valueButton(client.gui.screen(),"Erfasste Auswertung");clickSessionButton(old);check(!old.active && client.gui.screen()==oldUtilityHub,"actual dimension replacement invalidates utility tool hub");});
                context.runOnClient(client->modules().enable("world-clock"));context.waitFor(client->nova.utilityHudFeatures().toolLines("world-clock").stream().anyMatch(line->line.contains("Feste Dimension")));
                context.runOnClient(client->{check(nova.utilityHudFeatures().toolLines("world-clock").stream().noneMatch(line->line.contains("nominale Ticks")),"actual fixed Nether clock suppresses nominal milestone schedule");modules().disable("world-clock");});
                context.setScreen(()->oldWaypointSet);context.runOnClient(client->{var button=valueButton(client.gui.screen(),"Dimensionen");clickSessionButton(button);check(!button.active && client.gui.screen()==oldWaypointSet,"actual dimension replacement rejects captured set hub");});
                context.setScreen(()->oldGeometryForm);context.runOnClient(client->check(!valueButton(client.gui.screen(),"Geometrie prüfen").active,"actual dimension replacement invalidates old geometry form"));
                context.setScreen(()->oldGeometryReview);context.runOnClient(client->{var old=valueButton(client.gui.screen(),"Geometriepunkt anhängen");clickSessionButton(old);check(!old.active && nova.waypointFeatures().book().points().size()==1,"actual dimension replacement rejects captured geometry append while keeping PLAY points");});
                context.setScreen(()->oldWaypointEditor);
                context.runOnClient(client->{check(!nova.waypointFeatures().accepts(oldWaypointContext),"actual dimension transition invalidates waypoint management context while retaining book");check(!valueButton(client.gui.screen(),"Prüfen").active && !valueButton(client.gui.screen(),"Bestätigen").active,"old-world waypoint editor cannot prepare or commit after actual dimension replacement");});
                context.setScreen(()->oldWaypointTools);
                context.runOnClient(client->check(!valueButton(client.gui.screen(),"Ergebnis prüfen").active,"actual dimension replacement invalidates old waypoint tools source form"));
                context.setScreen(()->oldWaypointDerivedReview);
                context.runOnClient(client->{var stale=valueButton(client.gui.screen(),"Punkt anhängen");clickSessionButton(stale);check(!stale.active && nova.waypointFeatures().book().points().size()==1,"actual dimension replacement rejects old captured derived append while keeping PLAY book");});
                context.setScreen(()->new WaypointScreen(new NovaScreen(nova.registry(),nova.timerFeature(),nova.profileFeatures()),nova.waypointFeatures()));
                waypointField("Wegpunktname","Nether Camp");context.clickScreenButton("Hier markieren");context.clickScreenButton("Dimension: alle");
                context.runOnClient(client->{var book=nova.waypointFeatures().book();check(book.points().size()==2 && book.selected().orElseThrow().dimension().equals("minecraft:the_nether"),"explicit Nether mark belongs to same connection but its own dimension");check(book.filter("","minecraft:the_nether").size()==1,"current-dimension filter never scales or mixes Overworld marker");});
                context.clickScreenButton("Zurück");context.setScreen(()->null);
                int netherSamples=context.computeOnClient(client->nova.timeFeatures().samples());
                context.runOnClient(client->{
                    // Compare within one client task. Vanilla biome/fog sampling may naturally change
                    // across ticks while a newly entered dimension is still receiving its chunks.
                    var vanilla=sky(client);modules().enable("time-changer");
                    check(sky(client).equals(vanilla),"Nether activation delegates identical camera attributes within the same client task");
                });
                context.waitTicks(4);
                context.runOnClient(client->check(nova.timeFeatures().samples()==netherSamples && !nova.timeFeatures().cached(),"enabled visual time delegates in real Nether without constructing replacement environment"));
                context.setScreen(()->SessionTransferScreen.watch(null,nova.observationFeatures()));
                context.runOnClient(client->client.keyboardHandler.setClipboard(dev.unknownnova.core.features.combined.SessionExchange.watch(List.of("Nova_OldWorld"))));context.clickScreenButton("Import prüfen");
                var dimensionWatchConfirm=context.computeOnClient(client->sessionButton(client,"Bestätigen"));
                world.getServer().runCommand("execute in minecraft:overworld run tp @a "+returnPosition.x+" "+returnPosition.y+" "+returnPosition.z);
                context.waitFor(client->client.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD));context.waitTicks(4);
                context.runOnClient(client->check(modules().state("time-changer")==ModuleRegistry.State.DISABLED && !nova.timeFeatures().cached(),"return dimension transition disables unsupported-world activation too"));
                context.runOnClient(client->{check(nova.waypointFeatures().book().points().size()==2 && nova.waypointFeatures().hud().get(1).equals("Andere Dimension: minecraft:the_nether"),"return dimension retains explicit points without server/dimension mixup");nova.waypointFeatures().book().unselect();});
                context.runOnClient(client->{clickSessionButton(dimensionWatchConfirm);check(nova.observationFeatures().watch().members().isEmpty() && !dimensionWatchConfirm.active,"actual return dimension transition invalidates prepared watch import with no cross-world append");client.keyboardHandler.setClipboard(dimensionClipboard);});context.setScreen(()->null);
                System.out.println("UNKNOWN_NOVA_SESSION_EXCHANGE_BOUNDARY_PASS: pending sound export and watch import rejected across actual Nether/Overworld ClientLevel changes without clipboard write or cross-world append; existing session cleanup preserved");
                world.getServer().runCommand("gamemode survival @a");
                testUtilityRespawn();testSixUtilityModules();testAdventureHudModules();testFieldHudModules();testSixItemModules();testSixSurvivalModules();stage="full-reference-combat-batch";new WorldInventorySmokeCombat(context,world,nova,this::check).run();stage="totem-fullbright-parity";new WorldInventorySmokeParity(context,world,nova,this::check).run();testFullAimAssist();testFullFly();testFullFreecam();stage="six-freecam-donor-areas";new WorldInventorySmokeFreecam(context,world,nova,this::check).run();stage="six-entity-esp-donor-areas";new WorldInventorySmokeEntityEsp(context,world,nova,this::check).run();stage="six-camera-comfort-overlays";new WorldInventorySmokeComfortOverlays(context,world,nova,this::check).run();stage="six-hud-privacy-details";new WorldInventorySmokePrivacyDetails(context,world,nova,this::check).run();stage="six-comfort-render-effects";new WorldInventorySmokeComfortEffects(context,world,nova,this::check).run();
                stage="in-world-minus-event-and-screenshot";
                context.getInput().pressKey(options->nova.workspaceBinding());context.waitForScreen(NovaScreen.class);
                context.takeScreenshot("nova-world-workspace");context.setScreen(()->null);
                stage="disconnect-cleanup";
                disconnectObservation=context.computeOnClient(client->nova.waypointFeatures().observe("Disconnect Fund",0,64,0));
                context.runOnClient(client->{setting("inventory-summary","slot-breakdown",true);setting("fps-hud","statistics",true);modules().enable("auto-totem");modules().enable("auto-replenish");modules().enable("fullbright");modules().enable("zoom");modules().enable("world-info");modules().enable("sound-detector");modules().enable("time-changer");modules().enable("staff-detector");modules().enable("amethyst-scanner");for(String id:TelemetryModules.IDS)modules().enable(id);for(String id:UtilityHudModules.IDS)modules().enable(id);for(String id:ItemHudModules.IDS)modules().enable(id);for(String id:SurvivalHudModules.IDS)modules().enable(id);setting("weather-hud","signal-history",true);setting("mount-hud","trip-meter",true);for(String id:AdventureHudModules.IDS)modules().enable(id);for(String id:FieldHudModules.IDS){setting(id,"session-summary",true);modules().enable(id);}modules().enable("camera-comfort");setting("world-info","light-survey",true);nova.timerFeature().timers().setDurationSeconds(0,3600);modules().enable("progress-timers");nova.timerFeature().start(0);check(nova.timerFeature().timers().running(0),"timer running before disconnect");modules().enable("anchor-macro");modules().enable("triggerbot");modules().enable("aim-assist");modules().enable("fly");modules().enable("freecam");});
                world.getServer().runCommand("execute at @a run playsound minecraft:block.chest.open block @a ~3 ~ ~ 1 1");
                context.waitFor(client->!nova.soundFeatures().observations().isEmpty());
                context.waitFor(client->nova.timeFeatures().cached() && nova.viewFeatures().lightResult()!=null && nova.utilityHudFeatures().inventorySplit()!=null && nova.utilityHudFeatures().fpsObservations()>0);
                context.runOnClient(client->{disconnectClipboard=client.keyboardHandler.getClipboard();nova.observationFeatures().watch().add("Nova_Disconnect");});
                context.setScreen(()->SessionTransferScreen.watch(null,nova.observationFeatures()));context.clickScreenButton("Export prüfen");
                context.runOnClient(client->{disconnectTransferConfirm=sessionButton(client,"Bestätigen");client.keyboardHandler.setClipboard("disconnect transfer sentinel");});
            }
            world=null;context.waitTicks(2);
            context.runOnClient(client->{
                for(String id:FieldHudModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED && nova.fieldHudFeatures().lines(id).isEmpty() && nova.fieldHudFeatures().bounds(id)==null,"actual PLAY disconnect disables/clears field instrument: "+id);
                check(nova.fieldHudFeatures().sessions().gained()==0 && nova.fieldHudFeatures().sessions().casts()==0 && nova.fieldHudFeatures().sessions().targetWindows()==0,"actual disconnect clears field session aggregates and live references");
                for(String id:FieldHudModules.IDS)setting(id,"session-summary",false);
                check(nova.fieldHudFeatures().changes().recent().isEmpty() && nova.fieldHudFeatures().inventoryReads()==0 && nova.fieldHudFeatures().fishTicks()==0,"disconnect clears field observations");
                for(String id:AdventureHudModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED && nova.adventureHudFeatures().lines(id).isEmpty() && nova.adventureHudFeatures().bounds(id)==null,"actual PLAY disconnect disables/clears adventure instrument: "+id);
                check(nova.adventureHudFeatures().weatherLog().size()==0 && nova.adventureHudFeatures().mountMeter().windows()==0 && nova.adventureHudFeatures().checkpoints().entries().isEmpty(),"actual PLAY disconnect clears adventure tools and checkpoint reviews");
                setting("weather-hud","signal-history",false);setting("mount-hud","trip-meter",false);
                check(nova.adventureHudFeatures().counts()==null && nova.adventureHudFeatures().itemReads()==0 && nova.adventureHudFeatures().odometer().accepted()==0,"disconnect clears item and travel snapshots");
                check(modules().state("anchor-macro")==ModuleRegistry.State.DISABLED && modules().state("triggerbot")==ModuleRegistry.State.DISABLED && !nova.anchorFeature().ownsInteraction(),"actual disconnect clears both combat modules and ownership");check(modules().state("aim-assist")==ModuleRegistry.State.DISABLED && modules().state("fly")==ModuleRegistry.State.DISABLED && !FlyModule.active() && nova.aimAssistFeature().target()==null,"actual disconnect clears aim and fly sessions");check(modules().state("freecam")==ModuleRegistry.State.DISABLED&&!FreecamModule.active()&&!nova.freecamFeature().ownsInput()&&nova.freecamFeature().position().equals(net.minecraft.world.phys.Vec3.ZERO),"actual disconnect clears freecam input/camera state");
                for(String id:SurvivalHudModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED && nova.survivalHudFeatures().lines(id).isEmpty() && nova.survivalHudFeatures().bounds(id)==null && nova.survivalHudFeatures().reads(id)==0,"actual disconnect clears survival module: "+id);
                for(String id:ItemHudModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED && nova.itemHudFeatures().lines(id).isEmpty() && nova.itemHudFeatures().bounds(id)==null && nova.itemHudFeatures().reads(id)==0,"actual disconnect clears new item module: "+id);
                for(String id:UtilityHudModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED && nova.utilityHudFeatures().lines(id).isEmpty() && nova.utilityHudFeatures().panel(id)==null,"actual PLAY disconnect disables/clears new utility module: "+id);
                check(nova.utilityHudFeatures().elapsedSeconds()==0 && nova.utilityHudFeatures().inventory()==null && nova.utilityHudFeatures().keyMask()==0,"disconnect clears own utility snapshots and monotonic clock");
                check(nova.utilityHudFeatures().keyTicks()==0 && nova.utilityHudFeatures().fpsReportCount()==0 && nova.utilityHudFeatures().latencyReportCount()==0 && nova.utilityHudFeatures().laps().entries().isEmpty(),"actual disconnect clears utility session tools and pending laps");
                check(nova.utilityHudFeatures().inventorySplit()==null && nova.utilityHudFeatures().fpsObservations()==0 && nova.utilityHudFeatures().fpsStats().isEmpty() && !nova.utilityHudFeatures().counting(),"actual disconnect clears utility extension caches and counting gate");
                for(String id:TelemetryModules.IDS)check(modules().state(id)==ModuleRegistry.State.DISABLED,"actual disconnect disables telemetry "+id);
                check(modules().state("camera-comfort")==ModuleRegistry.State.DISABLED && !NovaRendering.suppressHurt() && !NovaRendering.suppressBob(),"actual disconnect clears camera comfort gates");
                check(nova.telemetryFeatures().statusLines().isEmpty() && nova.telemetryFeatures().tntSamples().isEmpty() && nova.telemetryFeatures().breakLines().isEmpty(),"actual disconnect clears telemetry data");
                clickSessionButton(disconnectTransferConfirm);check(client.keyboardHandler.getClipboard().equals("disconnect transfer sentinel") && !disconnectTransferConfirm.active,"actual PLAY disconnect invalidates captured watch export without leaking old inputs");client.keyboardHandler.setClipboard(disconnectClipboard);
                check(nova.utilityFeatures().respawns().entries().isEmpty(),"actual PLAY disconnect clears retained real respawn attempt coordinates");
                check(!nova.waypointFeatures().ready(),"actual PLAY disconnect makes navigation unavailable");
                check(!nova.waypointFeatures().accepts(disconnectObservation),"actual PLAY disconnect invalidates captured observation session token");
                check(nova.waypointFeatures().book().points().isEmpty(),"actual PLAY disconnect clears all waypoint coordinates");
                check(nova.waypointFeatures().book().selected().isEmpty(),"actual PLAY disconnect clears selected waypoint target");
                System.out.println("UNKNOWN_NOVA_WAYPOINT_CONNECTION_PASS: two real dimension transitions retain per-dimension session points, cross-dimension route refuses conversion, actual PLAY disconnect clears points and selection; no persistent server roster or migration claim");
                check(nova.observationFeatures().markerLines().isEmpty(),"actual disconnect clears amethyst overlay primitives");
                check(nova.observationFeatures().watch().members().isEmpty() && nova.observationFeatures().result()==null,"actual disconnect clears all transient roster identities and scan coordinates");
                for(String id:List.of("auto-totem","auto-replenish","fullbright","zoom","world-info","sound-detector","time-changer","staff-detector","amethyst-scanner"))check(modules().state(id)==ModuleRegistry.State.DISABLED,"actual disconnect disables "+id);
                check(nova.timerFeature().milestones().completed()==3 && nova.timerFeature().milestones().bases()==7,"manual progress remains session-only across disconnect");
                check(!nova.soundFeatures().registered() && nova.soundFeatures().observations().isEmpty(),"disconnect removes sound listener and observations");
                check(nova.soundFeatures().routes().rules().isEmpty() && nova.soundFeatures().hudObservations().isEmpty(),"disconnect clears sound routing rules and HUD history");
                check(nova.viewFeatures().infoLines().isEmpty() && nova.viewFeatures().lightResult()==null,"disconnect clears HUD snapshot and light survey");
                check(!nova.timeFeatures().cached(),"disconnect removes visual-time cached environment");
                check(NovaRendering.fov(80)==80,"disconnect restores FOV bridge");
                check(!nova.timerFeature().timers().running(0),"actual disconnect pauses timer");
                check(modules().failures().isEmpty(),"no module fault history");modules().disable("progress-timers");
            });
            context.runOnClient(client->check(passiveDisplayCoverage==127,"all six passive options and actual create-only profile upgrade executed"));
            System.out.println("UNKNOWN_NOVA_PASSIVE_DISPLAY_OPTIONS_WORLD_PASS: all six executed: own received health inclusive/zero, local attack-strength row, beneficial/harmful/neutral filters plus empty/master-off, near/far TNT shared256 budget/zero, loaded in-reach crosshair during natural manual breaking/release clearing, own chunk/section/local arithmetic/toggle; six-field create-only profile upgrade built-in defaults versus changed session values with unchanged source/live state. No automation/server readiness/explosion radius/authoritative mining target/physical input proof");
            System.out.println("UNKNOWN_NOVA_WORLD_SMOKE_PASS: "+checks+" assertions; AutoTool inventory+near-bed and Sprint union fixtures completed; disposable integrated singleplayer, real vanilla SWAP client/server states, main/hotbar totem, occupied/selected protection, component-safe refill and item conservation, GUI/use gates, shared per-tick budget, synthetic minus events, camera zoom hook/held key/options isolation, world-info coordinates/light/F1 delegation and bounded loaded light histogram/settings paging, camera-only visual time and client/server clock isolation plus actual Nether/return transitions, manual progress editor/preview/HUD/F1, explicit local profile save/load/delete confirmations and zero activation, real vanilla sound playback/history/range/category/expiry/F1/listener cleanup, disconnect cleanup; NOT general player-combat/external-server/physical-input/GPU/release acceptance");
        }catch(Throwable error){
            System.err.println("UNKNOWN_NOVA_WORLD_SMOKE_FAIL: stage="+stage+" checks="+checks+" "+error);
            throw new AssertionError("Nova disposable world test failed at "+stage,error);
        }
    }
    private record Sky(float sun,float stars,float light,Object sky,Object fog){}
    private static Object colorSnapshot(Object color){
        return color instanceof org.joml.Vector3fc v?List.of(v.x(),v.y(),v.z()):color;
    }
    private static Sky sky(net.minecraft.client.Minecraft client){
        var probe=client.gameRenderer.mainCamera().attributeProbe();
        return new Sky(probe.getValue(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE,1),
            probe.getValue(net.minecraft.world.attribute.EnvironmentAttributes.STAR_BRIGHTNESS,1),
            probe.getValue(net.minecraft.world.attribute.EnvironmentAttributes.SKY_LIGHT_FACTOR,1),
            colorSnapshot(probe.getValue(net.minecraft.world.attribute.EnvironmentAttributes.SKY_COLOR,1)),
            colorSnapshot(probe.getValue(net.minecraft.world.attribute.EnvironmentAttributes.FOG_COLOR,1)));
    }
    private static final class PlaybackProbe implements net.minecraft.client.sounds.SoundEventListener {
        int chests;
        public void onPlaySound(net.minecraft.client.resources.sounds.SoundInstance sound,net.minecraft.client.sounds.WeighedSoundEvents event,float range){
            if(sound.getIdentifier().toString().equals("minecraft:block.chest.open"))chests++;
        }
    }
    private static final class TickObservation {
        boolean active;
        int previous,maxDelta;
        final List<String> order=new ArrayList<>();
    }
}
