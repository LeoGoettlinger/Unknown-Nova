package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

/** Actual camera probe and normal render callbacks, not a GPU pixel/colorimetry test.
 * Server time/weather commands only establish independent fixtures. No fake packets,
 * manual module ticks or direct successful sample bridge calls drive acceptance. */
final class WorldInventorySmokeAmbience {
    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;
    private final NovaClient nova;
    private final BiConsumer<Boolean,String> check;
    private static final List<EnvironmentAttribute<?>> COLORS=List.of(EnvironmentAttributes.SKY_COLOR,EnvironmentAttributes.CLOUD_COLOR,EnvironmentAttributes.FOG_COLOR,EnvironmentAttributes.SKY_LIGHT_COLOR);
    WorldInventorySmokeAmbience(ClientGameTestContext context,TestSingleplayerContext world,NovaClient nova,BiConsumer<Boolean,String> check){this.context=context;this.world=world;this.nova=nova;this.check=check;}
    @SuppressWarnings("unchecked") private <T> void setting(String key,T value){var d=nova.registry().definitions().stream().filter(v->v.id().equals("time-changer")).findFirst().orElseThrow();((Setting<T>)d.settings().stream().filter(v->v.id().equals(key)).findFirst().orElseThrow()).set(value);}
    private void set(String key,Object value){context.runOnClient(client->setting(key,value));}
    private Object camera(EnvironmentAttribute<?> attribute){return context.computeOnClient(client->copy(client.gameRenderer.mainCamera().attributeProbe().getValue(attribute,1)));}
    private static Object copy(Object value){if(value instanceof org.joml.Vector3fc v)return List.of(v.x(),v.y(),v.z());if(value instanceof org.joml.Vector4fc v)return List.of(v.x(),v.y(),v.z(),v.w());if(value instanceof net.minecraft.world.phys.Vec3 v)return List.of(v.x,v.y,v.z);return value;}
    private static boolean rgb(Object value,int red,int green,int blue){
        if(value instanceof Integer packed)return (packed&0xffffff)==(red<<16|green<<8|blue);
        if(value instanceof List<?> list && list.size()>=3)return Math.abs(((Number)list.get(0)).doubleValue()-red/255d)<1e-6 && Math.abs(((Number)list.get(1)).doubleValue()-green/255d)<1e-6 && Math.abs(((Number)list.get(2)).doubleValue()-blue/255d)<1e-6;
        throw new AssertionError("Unknown camera color value "+value);
    }
    private void serverTime(int tick){world.getServer().runCommand("time set "+tick);context.waitFor(client->client.level.getDefaultClockTime()==tick);context.waitTicks(2);}
    private void waitTime(long ticks){context.waitFor(client->nova.timeFeatures().cached() && nova.timeFeatures().sampledTime()==ticks);}
    private static final List<String> FOG_FLAGS=List.of("fog-environment-range","fog-render-range","fog-sky-range","fog-cloud-range","fog-final-color","fog-background-color");
    private static boolean near(float actual,float expected){return Math.abs(actual-expected)<1e-5f;}
    private void fogExpected(int part,float[] values){
        int[] starts={0,2,4,5,6,10};int start=starts[part];
        float[][] expected={{-8,96},{64,192},{128},{512},{17/255f,83/255f,211/255f,117/255f},{211/255f,17/255f,83/255f,173/255f}};
        for(int i=0;i<expected[part].length;i++)check.accept(near(values[start+i],expected[part][i]),"actual final fog consumer has selected value part="+part+" component="+i+" actual="+values[start+i]);
    }
    private void fogContinuation(){
        var module=nova.timeFeatures();
        var options=context.computeOnClient(client->List.of(client.options.fov().get(),client.options.bobView().get(),client.options.renderDistance().get(),client.options.screenEffectScale().get()));
        String clipboard=context.computeOnClient(client->client.keyboardHandler.getClipboard());
        // All six mandatory ordinary consumers must first delegate before any opt-in.
        for(int part=0;part<6;part++){final int p=part;long before=context.computeOnClient(client->module.fogDelegated(p));context.waitFor(client->module.fogDelegated(p)>before);}
        float[] vanilla=context.computeOnClient(client->module.fogValues());
        set("fog-environment-near",-8d);set("fog-environment-far",96d);set("fog-render-near",64d);set("fog-render-far",192d);set("fog-sky-end",128d);set("fog-cloud-end",512d);
        for(String kind:List.of("fog-final","fog-background")){set(kind+"-red",kind.equals("fog-final")?17:211);set(kind+"-green",kind.equals("fog-final")?83:17);set(kind+"-blue",kind.equals("fog-final")?211:83);set(kind+"-alpha",kind.equals("fog-final")?117:173);}
        for(int part=0;part<6;part++){
            final int p=part;long[] changed=context.computeOnClient(client->{long[] copy=new long[6];for(int n=0;n<6;n++)copy[n]=module.fogChanged(n);return copy;});
            set(FOG_FLAGS.get(p),true);context.waitFor(client->module.fogChanged(p)>changed[p]);
            context.runOnClient(client->{fogExpected(p,module.fogValues());for(int n=0;n<6;n++)if(n!=p)check.accept(module.fogChanged(n)==changed[n],"independent fog flag does not activate peer "+n);
                var v=module.fogValues();if(p==4)for(int i=10;i<14;i++)check.accept(near(v[i],vanilla[i]),"final fog upload leaves world background RGBA unchanged "+i);
                if(p==5)for(int i=6;i<10;i++)check.accept(near(v[i],vanilla[i]),"world background clear leaves uploaded fog RGBA unchanged "+i);
            });
            set(FOG_FLAGS.get(p),false);long delegated=context.computeOnClient(client->module.fogDelegated(p));context.waitFor(client->module.fogDelegated(p)>delegated);
            context.runOnClient(client->{var restored=module.fogValues();for(int i=0;i<restored.length;i++)check.accept(near(restored[i],vanilla[i]),"toggle off delegates final Vanilla fog/background component "+i);});
        }
        // Endpoints are ordered at render time; persisted user values remain exactly as entered.
        set("fog-environment-near",96d);set("fog-environment-far",-8d);set("fog-environment-range",true);context.waitTicks(3);context.runOnClient(client->fogExpected(0,module.fogValues()));
        set("fog-environment-near",-16d);set("fog-environment-far",-16d);context.waitTicks(3);context.runOnClient(client->{var v=module.fogValues();check.accept(v[0]==-16&&v[1]==-16+1f/1024,"equal minimum range retains ordered finite shader span");});
        set("fog-environment-near",-8d);set("fog-environment-far",96d);set("fog-render-near",1024d);set("fog-render-far",1024d);set("fog-render-range",true);context.waitTicks(3);
        context.runOnClient(client->{var v=module.fogValues();check.accept(v[2]==1024-1f/1024&&v[3]==1024,"equal maximum range remains bounded and nonzero");});set("fog-render-near",64d);set("fog-render-far",192d);
        // Background alpha0 means exact delegation, whereas final fog alpha0 is an actual override.
        set("fog-background-alpha",0);set("fog-background-color",true);long delegated=context.computeOnClient(client->module.fogDelegated(5));context.waitFor(client->module.fogDelegated(5)>delegated);
        context.runOnClient(client->{var v=module.fogValues();for(int n=10;n<14;n++)check.accept(near(v[n],vanilla[n]),"transparent background delegates original RGBA "+n);});
        set("fog-final-alpha",0);set("fog-final-color",true);long color=context.computeOnClient(client->module.fogChanged(4));context.waitFor(client->module.fogChanged(4)>color);context.runOnClient(client->check.accept(module.fogValues()[9]==0,"final fog alpha0 is preserved, not silently delegated"));
        set("fog-final-alpha",117);set("fog-background-alpha",173);for(String flag:FOG_FLAGS)set(flag,true);context.waitTicks(4);
        context.runOnClient(client->{for(int part=0;part<6;part++)fogExpected(part,module.fogValues());check.accept(options.equals(List.of(client.options.fov().get(),client.options.bobView().get(),client.options.renderDistance().get(),client.options.screenEffectScale().get()))&&clipboard.equals(client.keyboardHandler.getClipboard()),"all fog controls preserve saved options/render distance and clipboard");nova.registry().disable("time-changer");});
        long[] stopped=context.computeOnClient(client->{long[] values=new long[6];for(int n=0;n<6;n++)values[n]=module.fogChanged(n);return values;});context.waitTicks(4);
        context.runOnClient(client->{for(int n=0;n<6;n++)check.accept(module.fogChanged(n)==stopped[n],"disabled module delegates fog even while flag remains set "+n);var values=module.fogValues();for(int i=0;i<values.length;i++)check.accept(near(values[i],vanilla[i]),"disable restores Vanilla fog/background component "+i);});
        System.out.println("UNKNOWN_NOVA_FOG_WORLD_PASS: six independent real final fog/background consumers; environmental/render ranges incl reversed/equal bounds, sky/cloud ends, final fog RGBA incl zero alpha and independent clear RGBA incl zero-alpha delegation, peer/toggle/disable/option isolation; ordinary render callbacks, not direct successful bridges, physical mouse, GPU pixels, shader mods or external server acceptance");
    }
    void run(){
        byte[] profile=context.computeOnClient(client->nova.profileFeatures().snapshot());
        long original=world.getServer().computeOnServer(server->server.overworld().getDefaultClockTime());
        int clicks=context.computeOnClient(client->nova.inventoryFeatures().attempts());
        var module=nova.timeFeatures();
        try{
            context.setScreen(()->null);context.runOnClient(client->{nova.registry().disable("time-changer");for(var s:module.definition().settings())s.reset();});serverTime(6000);
            Object noon=camera(EnvironmentAttributes.SUN_ANGLE);
            long game=world.getServer().computeOnServer(server->server.overworld().getGameTime());
            //1. Every pinned LB preset, including exact NoChange on received updates.
            set("clock-mode",1);context.runOnClient(client->nova.registry().enable("time-changer"));
            int before=context.computeOnClient(client->module.samples());context.waitTicks(3);check.accept(context.computeOnClient(client->module.samples())==before && !context.computeOnClient(client->module.cached()),"preset NoChange does not construct or sample replacement timeline");
            long[] ticks={0,23041,1000,6000,12610,13000,18000};
            for(int preset=1;preset<=6;preset++){
                set("time-preset",preset);waitTime(ticks[preset]);Object selected=camera(EnvironmentAttributes.SUN_ANGLE);check.accept(context.computeOnClient(client->client.level.getDefaultClockTime())==6000,"each preset leaves synchronized client clock unchanged");
                set("clock-mode",0);set("time",(int)ticks[preset]);waitTime(ticks[preset]);check.accept(selected.equals(camera(EnvironmentAttributes.SUN_ANGLE)),"actual preset camera sun equals exact donor phase");set("clock-mode",1);
            }
            set("time-preset",0);serverTime(1000);check.accept(!context.computeOnClient(client->module.cached()),"preset NoChange drops timeline after server update");
            context.runOnClient(client->check.accept(client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE,1).equals(client.level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE)),"NoChange delegates to newly received real sun"));

            //2. Signed raw absolute ticks and ABA/settings cache ownership.
            set("clock-mode",2);
            for(int absolute:new int[]{-2000000000,-24001,-1,0,24000,2000000000}){set("absolute-time",absolute);waitTime(absolute);check.accept(context.computeOnClient(client->client.level.getDefaultClockTime())==1000,"signed absolute visual time never writes client clock");}
            set("absolute-time",6000);waitTime(6000);check.accept(noon.equals(camera(EnvironmentAttributes.SUN_ANGLE)),"absolute noon is actual camera noon");
            int builds=context.computeOnClient(client->module.builds());context.runOnClient(client->{setting("absolute-time",18000);setting("absolute-time",6000);});context.waitFor(client->module.builds()>builds);waitTime(6000);check.accept(noon.equals(camera(EnvironmentAttributes.SUN_ANGLE)),"absolute-time ABA rebuilds independent timeline even at same final phase");
            serverTime(18000);waitTime(6000);check.accept(noon.equals(camera(EnvironmentAttributes.SUN_ANGLE)),"received server midnight does not overwrite selected absolute camera noon");
            set("clock-mode",3);context.waitTicks(2);check.accept(!context.computeOnClient(client->module.cached()),"Server mode drops cached timeline and delegates immediately");

            //3–6. Four independent actual render attributes, channel/alpha preservation,
            // exact Vanilla delegation after toggle and no level/gameplay mutation.
            int expectedDarken=context.computeOnClient(client->client.level.getSkyDarken());Object expectedFactor=camera(EnvironmentAttributes.SKY_LIGHT_FACTOR);
            int index=0;
            for(String kind:List.of("sky","cloud","fog","skylight")){
                final int colorIndex=index;var attribute=COLORS.get(index++);Object vanilla=camera(attribute);Object[] worldColor={null};
                context.runOnClient(client->worldColor[0]=copy(client.level.environmentAttributes().getDimensionValue(attribute)));
                set(kind+"-red",17);set(kind+"-green",83);set(kind+"-blue",211);before=context.computeOnClient(client->module.colorSamples(colorIndex));set(kind+"-color",true);final int renderedBefore=before;
                context.waitFor(client->module.colorSamples(colorIndex)>renderedBefore);check.accept(rgb(camera(attribute),17,83,211),"actual rendered camera attribute uses independent RGB channels: "+kind);
                check.accept(!context.computeOnClient(client->module.cached()),"color-only Server mode never builds a fake clock: "+kind);
                context.runOnClient(client->{check.accept(worldColor[0].equals(copy(client.level.environmentAttributes().getDimensionValue(attribute))),"color override never mutates world/biome vector or packed color: "+kind);check.accept(client.level.getDefaultClockTime()==18000 && client.level.getSkyDarken()==expectedDarken && expectedFactor.equals(copy(client.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.SKY_LIGHT_FACTOR,1))),"RGB override never changes synchronized clock, gameplay darkening or independent factor: "+kind);});
                Object changed=camera(attribute);if(vanilla instanceof Integer old && changed instanceof Integer now)check.accept((old&0xff000000)==(now&0xff000000),"packed attribute alpha retained: "+kind);
                if(vanilla instanceof List<?> old && old.size()==4)check.accept(old.get(3).equals(((List<?>)changed).get(3)),"vector attribute alpha retained: "+kind);
                set(kind+"-red",255);set(kind+"-green",0);set(kind+"-blue",127);context.waitTicks(2);check.accept(rgb(camera(attribute),255,0,127),"live RGB edits reach camera without world write: "+kind);
                set(kind+"-color",false);context.waitTicks(2);check.accept(vanilla.equals(camera(attribute)),"color toggle-off delegates exact cached Vanilla value: "+kind);
            }
            context.runOnClient(client->{check.accept(TimeChangerModule.sample(null,client.level,client.player.getEyePosition(),null,EnvironmentAttributes.SKY_COLOR)==null,"non-camera probe rejected even with live module");check.accept(client.level.getDefaultClockTime()==18000,"all six areas preserve received client clock");});
            world.getServer().runOnServer(server->{check.accept(server.overworld().getDefaultClockTime()==18000,"authoritative server clock retains latest fixture value after all visual overrides");check.accept(server.overworld().getGameTime()>game,"simulation continues advancing under camera overrides");check.accept(!server.overworld().isRaining() && !server.overworld().isThundering(),"camera-only features never change authoritative weather");});
            check.accept(context.computeOnClient(client->nova.inventoryFeatures().attempts())==clicks,"visual batch produces no inventory actions");
            fogContinuation();
            context.runOnClient(client->{nova.registry().disable("time-changer");check.accept(!module.cached(),"disable drops all ambience world/timeline cache");});before=context.computeOnClient(client->module.samples());context.waitTicks(3);check.accept(context.computeOnClient(client->module.samples())==before,"disabled ambience normal rendering delegates without active samples");
            System.out.println("UNKNOWN_NOVA_AMBIENCE_WORLD_PASS: six selected camera-only areas; exact six presets/NoChange, signed absolute clocks/ABA cache, actual normal-render sky/cloud/base-fog/skylight RGB with immutable Vanilla values and alpha/toggle isolation, client/server time/weather and inventory isolation, cleanup; no GPU pixel/full fog/lightmap/weather/dimension palette or external-server/physical proof");
        }finally{
            context.runOnClient(client->{nova.registry().disable("time-changer");nova.profileFeatures().apply(profile);check.accept(Arrays.equals(profile,nova.profileFeatures().snapshot()) && !module.cached(),"ambience fixture restores exact profile and drops cache");});
            world.getServer().runCommand("time set "+original);context.waitFor(client->client.level.getDefaultClockTime()==original);
        }
    }
}
