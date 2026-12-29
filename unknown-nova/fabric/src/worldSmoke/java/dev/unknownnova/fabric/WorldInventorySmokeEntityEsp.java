package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.ModuleRegistry;
import dev.unknownnova.core.features.combined.VisualRules;
import java.util.*;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;

/** Server-established real object/type/team/health fixtures and normal entity extraction.
 * Friend/hurt/invisibility overrides use one explicit synthetic RemotePlayer, not a real
 * friend service, physical combat, arbitrary external server or GPU pixel proof. */
final class WorldInventorySmokeEntityEsp {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    private static final String TAG="nova_esp_six",TEAM="nova_esp_scope";
    WorldInventorySmokeEntityEsp(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    private dev.unknownnova.core.ModuleDefinition definition(){return nova.registry().definitions().stream().filter(v->v.id().equals("player-esp")).findFirst().orElseThrow();}
    @SuppressWarnings("unchecked") private <T> void setting(String key,T value){((Setting<T>)definition().settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(String key,Object value){context.runOnClient(client->setting(key,value));}
    private void observe(int id,int expected,String label){
        int before=context.computeOnClient(client->nova.utilityFeatures().outlineObservation(id)[0]);
        context.waitFor(client->{var sample=nova.utilityFeatures().outlineObservation(id);return sample[0]>before&&(sample[1]&0xffffff)==expected;});
        context.runOnClient(client->{var sample=nova.utilityFeatures().outlineObservation(id);check.accept(sample[0]>before&&(sample[1]&0xffffff)==expected,"actual normal entity extraction color: "+label);check.accept((sample[1]>>>24)==255,"Vanilla opaque outline alpha retained: "+label);});
    }
    private void selected(int id,boolean expected,String label){context.runOnClient(client->check.accept(client.shouldEntityAppearGlowing(client.level.getEntity(id))==expected,label));}
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());var saved=dev.unknownnova.core.profiles.ProfileCodec.decode(profile);
        boolean enabled=context.computeOnClient(client->nova.registry().state("player-esp")==ModuleRegistry.State.ENABLED);
        var position=context.computeOnClient(client->client.player.position());var cameraType=context.computeOnClient(client->client.options.getCameraType());
        float[] angles=context.computeOnClient(client->new float[]{client.player.getYRot(),client.player.getXRot()});
        int attempts=context.computeOnClient(client->nova.inventoryFeatures().attempts()),slot=context.computeOnClient(client->client.player.getInventory().getSelectedSlot());
        var main=context.computeOnClient(client->client.player.getMainHandItem().copy());var off=context.computeOnClient(client->client.player.getOffhandItem().copy());
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        var ids=new HashMap<String,Integer>();var uuids=new HashMap<String,UUID>();var synthetic=new ArrayList<net.minecraft.client.player.RemotePlayer>();
        try{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("player-esp");for(var s:definition().settings())s.reset();client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);client.player.setYRot(0);client.player.setXRot(0);client.player.yRotO=0;client.player.xRotO=0;});
            String[] kinds={"cow","armor_stand","arrow","oak_boat","end_crystal"};double[] offsets={0,-2,2,4,-4};
            for(int i=0;i<kinds.length;i++)world.getServer().runCommand("summon minecraft:"+kinds[i]+" "+(position.x+offsets[i])+" "+position.y+" "+(position.z+4)+" {Tags:[\""+TAG+"\"],NoAI:1b,NoGravity:1b,Silent:1b,Invulnerable:1b,ShowBottom:0b}");
            var area=new AABB(position.x-8,position.y-3,position.z-2,position.x+8,position.y+8,position.z+10);
            world.getServer().runOnServer(server->{
                var entities=server.overworld().getEntitiesOfClass(Entity.class,area,e->{String type=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();for(int i=0;i<kinds.length;i++)if(type.equals(kinds[i]) && Math.abs(e.getX()-position.x-offsets[i])<.3 && Math.abs(e.getZ()-position.z-4)<.3)return true;return false;});check.accept(entities.size()==5,"five authoritative tagged ESP entity/object fixtures exist");
                for(var e:entities){String key=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();ids.put(key,e.getId());uuids.put(key,e.getUUID());e.setDeltaMovement(Vec3.ZERO);if(e instanceof LivingEntity l)l.setHealth(l.getMaxHealth()/2);}
            });
            context.waitFor(client->ids.values().stream().allMatch(id->client.level.getEntity(id)!=null));
            int cow=ids.get("cow"),stand=ids.get("armor_stand"),arrow=ids.get("arrow"),boat=ids.get("oak_boat"),crystal=ids.get("end_crystal");
            world.getServer().runCommand("team add "+TEAM);world.getServer().runCommand("team modify "+TEAM+" color blue");world.getServer().runCommand("team join "+TEAM+" "+uuids.get("cow"));context.waitFor(client->client.level.getEntity(cow).getTeamColor()==0x5555ff);
            context.runOnClient(client->{nova.registry().enable("player-esp");check.accept(!NovaRendering.outline(client.player),"self remains excluded by default");});context.waitTicks(2);
            for(int id:ids.values())selected(id,false,"new non-player ESP categories remain default off");
            // 1. Exact namespaced types replace broad families, including otherwise unsupported armor stands.
            set("entity-filter",1);set("entity-list","minecraft:armor_stand");context.waitTicks(2);selected(stand,true,"exact type list selects actual received armor stand");selected(cow,false,"exact type list does not leak unlisted mob");
            set("entity-list","");context.waitTicks(2);selected(stand,false,"empty exact list selects nothing, not all entities");
            set("entity-list","minecraft:not_a_real_entity");context.waitTicks(2);selected(stand,false,"unknown but canonical entity ID never matches a different type");
            // 2. LiquidBounce object families stay independent; existing selection mode is preserved.
            set("entity-filter",0);
            for(String key:List.of("crystals","projectiles","vehicles"))set(key,true);context.waitTicks(2);
            selected(arrow,true,"projectile family selects actual server arrow");selected(crystal,true,"crystal family selects actual server EndCrystal");selected(boat,true,"vehicle family selects actual server boat");selected(stand,false,"object families do not include arbitrary nonliving armor stands");
            set("projectiles",false);context.waitTicks(2);selected(arrow,false,"projectile switch is independently reversible");set("projectiles",true);
            // 3. First-person self is always excluded, third-person opt-in exercises ordinary body extraction.
            set("include-self",true);context.waitTicks(2);context.runOnClient(client->check.accept(!client.shouldEntityAppearGlowing(client.player),"include-self cannot glow the first-person camera entity"));
            context.runOnClient(client->client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));context.waitFor(client->nova.utilityFeatures().outlineObservation(client.player.getId())[0]>0);
            context.runOnClient(client->check.accept(client.shouldEntityAppearGlowing(client.player),"third-person opt-in selects actual local body"));set("include-self",false);context.waitTicks(2);context.runOnClient(client->{check.accept(!client.shouldEntityAppearGlowing(client.player),"self opt-out restores normal glow decision");client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);});
            // 4. Preserve Vanilla team colors, then actual transient Static/Category/two Health/Distance colors.
            set("mobs",true);context.waitTicks(2);observe(cow,0x5555ff,"Vanilla team-blue delegation");
            set("red",17);set("green",83);set("blue",211);set("color-mode",1);observe(cow,0x1153d3,"independent static RGB channels");
            set("color-mode",2);observe(cow,0x19ff19,"Meteor creature category");
            context.waitFor(client->{var e=(LivingEntity)client.level.getEntity(cow);return e.getHealth()==e.getMaxHealth()/2;});
            set("color-mode",3);observe(cow,0xffff00,"Meteor half-health yellow");set("color-mode",5);observe(cow,0x7f7f00,"LB half-health red/green linear, no scoreboard inference");
            set("color-mode",4);context.waitTicks(2);int distance=context.computeOnClient(client->VisualRules.outlineDistance(client.level.getEntity(cow).getEyePosition().distanceTo(client.gameRenderer.mainCamera().position())));observe(cow,distance,"Meteor actual camera-to-eye distance");
            context.runOnClient(client->{check.accept(!client.level.getEntity(cow).isCurrentlyGlowing() && client.level.getEntity(cow).getTeamColor()==0x5555ff,"all outline colors leave synchronized glow flag and original team color untouched");check.accept(nova.utilityFeatures().outlineObservations()<=16,"bounded render diagnostics retain at most16 integer entity IDs, not entity references");});
            // 5. Explicit synthetic remote player's local friend/hurt/invisibility signals; no invented friend service.
            context.runOnClient(client->{var p=new net.minecraft.client.player.RemotePlayer(client.level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"NovaEspFriend"));int id=-1900000001;while(client.level.getEntity(id)!=null)id++;p.setId(id);p.setNoGravity(true);p.setPos(client.player.getX(),client.player.getY(),client.player.getZ()+2.5);client.level.addEntity(p);synthetic.add(p);});
            var friend=synthetic.getFirst();int player=friend.getId();set("friends","NovaEspFriend");set("color-mode",1);set("color-priority",2);observe(player,0x00ff00,"LB local friend override");
            set("invisible",true);context.runOnClient(client->friend.setInvisible(true));observe(player,0xffa500,"LB invisible precedes friend");
            context.runOnClient(client->friend.hurtTime=100);observe(player,0xff0000,"LB hurt precedes invisible/friend");
            set("color-priority",1);observe(player,0x00ff00,"Meteor friend policy does not inherit LB hurt/invisibility order");
            // 6. Actual Vanilla pick, not a manually forged hit result, drives top-priority target color.
            context.runOnClient(client->{friend.setInvisible(false);friend.hurtTime=0;client.player.setYRot(0);client.player.setXRot(0);client.player.yRotO=0;client.player.xRotO=0;});
            context.waitFor(client->client.hitResult instanceof EntityHitResult hit&&hit.getEntity()==friend);
            set("highlight-target",true);observe(player,0xc8c8ff,"actual crosshair target precedes friend color");
            set("target-red",45);set("target-green",67);set("target-blue",89);observe(player,0x2d4359,"live target RGB edits without target/entity mutation");
            set("players",false);context.waitTicks(2);selected(player,false,"target highlight never bypasses disabled player family");context.runOnClient(client->check.accept(NovaRendering.outlineColor(friend,0x7f123456)==0x7f123456,"excluded crosshair entity delegates exact original outline including alpha"));
            set("players",true);context.waitTicks(2);context.runOnClient(client->{friend.setPos(client.player.getX()+257,client.player.getY(),client.player.getZ());check.accept(!client.shouldEntityAppearGlowing(friend),"crosshair/friend policy never bypasses existing body-distance limit");friend.setPos(client.player.getX(),client.player.getY(),client.player.getZ()+2.5);});
            // Excluded server-provided Vanilla Glowing survives; it must not be recolored by this module.
            set("entity-filter",1);set("entity-list","minecraft:armor_stand");context.waitTicks(2);world.getServer().runCommand("effect give "+uuids.get("cow")+" minecraft:glowing 30 0 true");context.waitFor(client->client.level.getEntity(cow).isCurrentlyGlowing());
            context.runOnClient(client->{var e=client.level.getEntity(cow);check.accept(client.shouldEntityAppearGlowing(e),"excluded entity retains actual server Vanilla Glowing");check.accept(NovaRendering.outlineColor(e,0xff5555ff)==0xff5555ff,"excluded Vanilla-glowing entity keeps exact original team outline");});
            // Real received vehicle ownership excludes the vehicle, even when explicitly listed.
            world.getServer().runCommand("ride @a[limit=1] mount "+uuids.get("oak_boat"));context.waitFor(client->client.player.getVehicle()!=null&&client.player.getVehicle().getId()==boat);
            set("entity-list","minecraft:oak_boat");context.waitTicks(2);selected(boat,false,"own actual server-ridden vehicle is excluded even in exact type mode");world.getServer().runCommand("ride @a[limit=1] dismount");context.waitFor(client->client.player.getVehicle()==null);
            world.getServer().runOnServer(server->{for(var entry:ids.entrySet()){var e=server.overworld().getEntity(entry.getValue());check.accept(e!=null && (entry.getKey().equals("cow")||!e.isCurrentlyGlowing()),"ESP never changes authoritative object glow flag: "+entry.getKey());}check.accept(server.overworld().getEntity(cow).getTeamColor()==0x5555ff,"ESP never writes authoritative team color");});
            context.runOnClient(client->{nova.registry().disable("player-esp");check.accept(nova.utilityFeatures().outlineObservations()==0,"disable drops all bounded render diagnostics");check.accept(NovaRendering.outlineColor(friend,0x7f123456)==0x7f123456,"disabled colors delegate exact alpha/RGB");check.accept(nova.inventoryFeatures().attempts()==attempts && client.player.getInventory().getSelectedSlot()==slot && InventoryModules.sameStack(main,client.player.getMainHandItem()) && InventoryModules.sameStack(off,client.player.getOffhandItem()) && client.player.inventoryMenu.getCarried().isEmpty(),"all six ESP areas leave inventory, selected slot, cursor and shared action budget unchanged");check.accept(clipboard.equals(client.keyboardHandler.getClipboard()),"ESP never exports entity names or coordinates");});context.waitTicks(2);context.runOnClient(client->check.accept(nova.utilityFeatures().outlineObservations()==0,"disabled ordinary rendering never repopulates diagnostics"));
            System.out.println("UNKNOWN_NOVA_ENTITY_ESP_WORLD_PASS: six selected donor areas; real received exact types/objects/team/health/vehicle state and ordinary render-state RGB/alpha callbacks, actual third-person self/Vanilla crosshair, explicitly synthetic remote friend/hurt/invisibility priorities, exact exclusions/server Glowing delegation, no synchronized glow/team/inventory writes, bounded cleanup; not custom shaders/boxes/tracers/GPU pixels/external server/full donor parity");
        }catch(RuntimeException|Error failure){failure.printStackTrace();throw failure;}finally{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("player-esp");for(var p:synthetic)p.discard();for(var option:definition().settings()){
                String value=saved.get("setting.player-esp."+option.id());if(option.value() instanceof Boolean)setting(option.id(),Boolean.parseBoolean(value.substring(2)));else if(option.value() instanceof Integer)setting(option.id(),Integer.parseInt(value.substring(2)));else if(option.value() instanceof Double)setting(option.id(),Double.parseDouble(value.substring(2)));else setting(option.id(),value.startsWith("r:")?(value.equals("r:-")?"":value.substring(2).replace(",",", ")):value.equals("n:-")?"":value.substring(2).replace(".",", "));
            }client.options.setCameraType(cameraType);client.player.setYRot(angles[0]);client.player.setXRot(angles[1]);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()) && nova.utilityFeatures().outlineObservations()==0,"ESP fixture restores exact owned settings/profile/perspective with no cached entities");if(enabled)nova.registry().enable("player-esp");});
            world.getServer().runCommand("ride @a[limit=1] dismount");world.getServer().runCommand("kill @e[tag="+TAG+"]");world.getServer().runCommand("team remove "+TEAM);world.getServer().runCommand("tp @a "+position.x+" "+position.y+" "+position.z+" "+angles[0]+" "+angles[1]);context.waitTicks(3);
        }
    }
}
