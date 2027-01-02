package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.FeatureRules;
import dev.unknownnova.core.features.combined.FreecamMotion;
import dev.unknownnova.core.features.combined.AimAssistRules;
import dev.unknownnova.core.features.combined.UtilityHudRules;
import dev.unknownnova.core.features.combined.ItemHudRules;
import dev.unknownnova.core.features.combined.SurvivalHudRules;
import dev.unknownnova.core.features.combined.UtilitySessions;
import dev.unknownnova.core.features.combined.AdventureHudRules;
import dev.unknownnova.core.features.combined.AdventureTools;
import dev.unknownnova.core.features.combined.FieldHudRules;
import dev.unknownnova.core.features.combined.FieldSessions;
import dev.unknownnova.core.features.combined.RespawnHistory;
import dev.unknownnova.core.features.combined.RespawnHistoryView;
import dev.unknownnova.core.features.combined.WaypointBook;
import java.util.*;

/** Rules are deterministic; this is NOT evidence of in-world movement/rendering or packets. */
public final class CombinedContracts {
    private static int checks;
    private static void check(boolean v){checks++;if(!v)throw new AssertionError("Combined contract "+checks);}
    private static void respawnHistory()throws Exception{
        var history=new dev.unknownnova.core.features.combined.RespawnHistory();var book=new dev.unknownnova.core.features.combined.WaypointBook();
        var home=book.add("Home","minecraft:overworld",0,64,0);book.select(home.id());
        var point=dev.unknownnova.core.features.combined.WaypointBook.observed("ignored","minecraft:overworld",-.1,65.9,2.1);
        var first=history.record(point,false,book);check(first.point().x()==-1 && first.point().y()==65 && first.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.OFF && book.points().size()==1);
        book.add("tOD 2","minecraft:overworld",9,9,9);
        var added=history.record(point,true,book);check(added.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.CREATED && added.point().name().equals("Tod 2_2"));
        check(book.selected().orElseThrow().equals(home) && book.points().getLast().x()==-1);
        var missing=history.record(null,true,book);check(missing.point()==null && missing.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.UNAVAILABLE && book.points().size()==3);
        check(history.contains(first) && !history.contains(new dev.unknownnova.core.features.combined.RespawnHistory.Attempt(first.id(),first.point(),first.waypoint())));
        var snapshot=history.entries();try{snapshot.clear();throw new AssertionError("Mutable history");}catch(UnsupportedOperationException expected){checks++;}
        for(int i=book.points().size();i<64;i++)book.add("Filler "+i,"minecraft:overworld",i,64,i);
        var old=book.points();long revision=book.revision();var full=history.record(point,true,book);
        check(full.waypoint()==dev.unknownnova.core.features.combined.RespawnHistory.Waypoint.UNAVAILABLE && book.points().equals(old) && book.revision()==revision && book.selected().orElseThrow().equals(home));
        for(int i=0;i<40;i++)history.record(point,false,book);
        check(history.entries().size()==16 && !history.contains(first) && snapshot.size()==3);
        long last=history.entries().getFirst().id();history.clear();check(history.entries().isEmpty() && !history.contains(full));
        check(history.record(point,false,book).id()>last);
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{history.clear();}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid attempt request");}catch(RuntimeException expected){checks++;}}
    private static void respawnHistoryTools()throws Exception{
        for(int size=1;size<=16;size++){
            var history=new RespawnHistory();var book=new WaypointBook();var home=book.add("Home","minecraft:overworld",1,64,1);book.select(home.id());
            for(int n=0;n<size;n++)history.record(n%3==2?null:new WaypointBook.Draft("Input","minecraft:overworld",-n-1,64,n),n%3!=0,book);
            var source=history.entries();var points=book.points();var selection=book.selected();long revision=history.revision(),bookRevision=book.revision();
            check(RespawnHistoryView.find(source,"",RespawnHistoryView.Filter.ALL).equals(source));
            for(var filter:RespawnHistoryView.Filter.values())for(String query:new String[]{"","TOD","ＯＶＥＲＷＯＲＬＤ 64","#1","-1 64","unavailable","NÍCHT VÉRFÜGBAR","missing xyz"}){
                var found=RespawnHistoryView.find(source,query,filter);rejects(()->found.clear());int last=-1;
                for(var e:found){check(source.indexOf(e)>last);last=source.indexOf(e);check(switch(filter){case ALL->true;case OFF->e.waypoint()==RespawnHistory.Waypoint.OFF;case CREATED->e.waypoint()==RespawnHistory.Waypoint.CREATED;case UNAVAILABLE->e.waypoint()==RespawnHistory.Waypoint.UNAVAILABLE;case NO_POSITION->e.point()==null;});}
            }
            for(var e:source)check(RespawnHistoryView.find(source,"#"+e.id()+" "+(e.point()==null?"NICHT VERFÜGBAR":"overworld 64"),RespawnHistoryView.Filter.ALL).contains(e));
            var order=new ArrayList<>(source);Collections.reverse(order);var export=history.prepareExport(order);var captured=List.copyOf(order);order.clear();
            check(export.entries().equals(captured));rejects(()->export.entries().clear());
            var expected=new StringBuilder("unknown-nova-respawn-attempts\t1\nlocal-attempts-only\tno-server-acknowledgement\n");
            for(var e:captured){var p=e.point();expected.append(e.id()+"\t"+e.waypoint()+"\t"+(p==null?"-\t-\t-\t-\t-":p.dimension()+"\t"+p.x()+"\t"+p.y()+"\t"+p.z()+"\t"+p.name())+"\n");}
            check(history.export(export).orElseThrow().equals(expected.toString()) && history.export(export).isEmpty());
            check(history.revision()==revision && history.entries().equals(source) && book.points().equals(points) && book.revision()==bookRevision && book.selected().equals(selection));
            var removal=history.prepareRemoval(source.get(size/2));var clear=history.prepareClear();check(removal.current() && clear.current() && removal.entries().equals(List.of(source.get(size/2))));
            check(history.remove(removal) && !history.remove(removal) && !clear.current() && !history.clear(clear));
            var remaining=new ArrayList<>(source);remaining.remove(size/2);check(history.entries().equals(remaining));
            if(!remaining.isEmpty()){var plan=history.prepareClear();check(history.clear(plan) && !history.clear(plan) && history.entries().isEmpty());}
            rejects(()->history.prepareClear());check(book.points().equals(points) && book.revision()==bookRevision && book.selected().equals(selection));
            long lastId=source.getFirst().id();check(history.record(null,false,book).id()>lastId);
        }
        var history=new RespawnHistory();var book=new WaypointBook();var entry=history.record(new WaypointBook.Draft("Input","minecraft:overworld",-1,64,-18),false,book);
        check(RespawnHistoryView.find(history.entries(),"TÓD 1 -18",RespawnHistoryView.Filter.ALL).equals(List.of(entry)));
        var forged=new RespawnHistory.Attempt(entry.id(),entry.point(),entry.waypoint());rejects(()->history.prepareRemoval(forged));rejects(()->history.prepareRemoval(null));
        rejects(()->history.prepareExport(List.of(forged)));rejects(()->history.prepareExport(null));rejects(()->history.prepareExport(List.of()));rejects(()->history.prepareExport(List.of(entry,entry)));
        var remove=history.prepareRemoval(entry);var clear=history.prepareClear();var export=history.prepareExport(history.entries());
        var foreign=new RespawnHistory();rejects(()->foreign.remove(remove));rejects(()->foreign.clear(clear));rejects(()->foreign.export(export));
        rejects(()->history.remove(clear));rejects(()->history.clear(export));rejects(()->history.export(remove));rejects(()->history.remove(null));
        var error=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{history.export(export);}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException && export.current());
        var other=history.record(null,true,book);check(!remove.current() && !history.remove(remove) && !history.clear(clear) && history.export(export).isEmpty());
        var untouched=history.prepareRemoval(other);var read=history.prepareExport(history.entries());check(history.export(read).isPresent() && untouched.current());
        var stale=history.prepareClear();history.clear();history.record(null,true,book);check(!stale.current() && !history.clear(stale));
        for(String query:new String[]{null,"x".repeat(65),"bad\nquery"})rejects(()->RespawnHistoryView.find(List.of(entry),query,RespawnHistoryView.Filter.ALL));
        rejects(()->RespawnHistoryView.find(null,"",RespawnHistoryView.Filter.ALL));rejects(()->RespawnHistoryView.find(List.of(entry),"",null));
        rejects(()->RespawnHistoryView.find(Collections.nCopies(17,entry),"",RespawnHistoryView.Filter.ALL));rejects(()->RespawnHistoryView.find(List.of(entry,entry),"",RespawnHistoryView.Filter.ALL));
        for(var invalid:List.of(new RespawnHistory.Attempt(0,null,RespawnHistory.Waypoint.OFF),new RespawnHistory.Attempt(1,null,null),new RespawnHistory.Attempt(1,null,RespawnHistory.Waypoint.CREATED)))rejects(()->RespawnHistoryView.find(List.of(invalid),"",RespawnHistoryView.Filter.ALL));
        history.clear();for(int n=0;n<17;n++)history.record(new WaypointBook.Draft("ignored","a:"+"a".repeat(126),-30000000,30000000,30000000),false,book);
        check(history.entries().size()==16 && !history.contains(other));var large=history.prepareExport(history.entries());check(large.text().length()<=8192 && history.export(large).isPresent());
        var frozen=history.entries();var eviction=history.prepareExport(frozen);history.record(null,false,book);check(!eviction.current() && frozen.size()==16 && history.entries().size()==16);
    }
    private static void utilityHudRules()throws Exception{
        for(int occupied=0;occupied<=36;occupied++)for(int count:new int[]{1,16,64,99,Integer.MAX_VALUE}){
            var slots=new ArrayList<Integer>(Collections.nCopies(36,0));for(int i=0;i<occupied;i++)slots.set(i,count);var copy=List.copyOf(slots);var result=UtilityHudRules.inventory(slots);
            check(result.occupied()==occupied && result.free()==36-occupied && result.items()==(long)occupied*count && slots.equals(copy));
        }
        rejects(()->UtilityHudRules.inventory(null));rejects(()->UtilityHudRules.inventory(List.of()));rejects(()->UtilityHudRules.inventory(Collections.nCopies(37,0)));rejects(()->UtilityHudRules.inventory(Collections.nCopies(36,-1)));rejects(()->UtilityHudRules.inventory(Collections.nCopies(36,null)));
        for(int mask=0;mask<128;mask++){var lines=UtilityHudRules.keys(mask);check(lines.size()==2 && lines.stream().flatMapToInt(String::chars).filter(c->c=='●').count()==Integer.bitCount(mask));rejects(()->lines.clear());}
        rejects(()->UtilityHudRules.keys(-1));rejects(()->UtilityHudRules.keys(128));
        for(long ticks:new long[]{Long.MIN_VALUE,-48000,-24001,-24000,-1,0,1,6000,12000,18000,23999,24000,Long.MAX_VALUE}){
            String clock=UtilityHudRules.worldClock(ticks);check(clock.matches("[0-2][0-9]:[0-5][0-9]") && Integer.parseInt(clock.substring(0,2))<24);
            if(ticks<Long.MAX_VALUE-24000)check(clock.equals(UtilityHudRules.worldClock(ticks+24000)));
        }
        check(UtilityHudRules.worldClock(0).equals("06:00") && UtilityHudRules.worldClock(18000).equals("00:00") && UtilityHudRules.worldClock(23999).equals("05:59"));
        check(UtilityHudRules.latency(null).contains("unbekannt") && UtilityHudRules.latency(-1).contains("unbekannt") && UtilityHudRules.latency(0).equals("Latenz: 0 ms") && UtilityHudRules.latency(Integer.MAX_VALUE).contains("2147483647"));
        check(UtilityHudRules.fps(-1).contains("nicht verfügbar") && UtilityHudRules.fps(0).equals("FPS: 0") && UtilityHudRules.fps(10000).equals("FPS: 10000"));
        check(UtilityHudRules.duration(0).equals("00:00:00") && UtilityHudRules.duration(3661).equals("01:01:01") && UtilityHudRules.duration(360000).equals("100:00:00"));rejects(()->UtilityHudRules.duration(-1));
        var now=new java.util.concurrent.atomic.AtomicLong();var clock=new UtilityHudRules.Elapsed(now::get);clock.reset();clock.tick(true);now.addAndGet(1500000000);clock.tick(true);check(clock.seconds()==1);
        now.addAndGet(10000000000L);clock.tick(false);now.addAndGet(10000000000L);clock.tick(false);now.addAndGet(10000000000L);clock.tick(true);check(clock.seconds()==1);
        now.addAndGet(500000000);clock.tick(true);check(clock.seconds()==2);now.addAndGet(-1000000000);clock.tick(true);check(clock.seconds()==2);
        clock.reset();check(clock.seconds()==0);now.set(Long.MAX_VALUE-5);var wrap=new UtilityHudRules.Elapsed(now::get);wrap.reset();wrap.tick(true);now.addAndGet(1000000000);wrap.tick(true);check(wrap.seconds()==1);
        var error=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{clock.reset();}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException);
    }
    private static void freecamContinuation(){
        for(int a=-720;a<=720;a+=30)for(int b=-720;b<=720;b+=30)for(float t:new float[]{-1,0,.25f,.5f,.75f,1,2}){
            var r=FreecamMotion.interpolateRotation(a,-80,b,80,t);check(Float.isFinite(r.yaw())&&r.yaw()>=-180&&r.yaw()<=180);check(Math.abs(r.pitch()-(-80+160*Math.clamp(t,0,1)))<1e-4);
        }
        check(Math.abs(FreecamMotion.interpolateRotation(179,0,-179,0,.5f).yaw())==180);
        check(Math.abs(FreecamMotion.interpolateRotation(-179,0,179,0,.5f).yaw())==180);
        var p=new FreecamMotion.Position(5,10,15);
        check(FreecamMotion.cameraJump(p,new FreecamMotion.Position(15,10,15),10).equals(new FreecamMotion.Position(14,10,15)));
        check(FreecamMotion.cameraJump(p,p,1).equals(p));
        check(!FreecamMotion.requestedHorizontal(0,0)&&!FreecamMotion.requestedHorizontal(Double.NaN,1)&&!FreecamMotion.requestedHorizontal(1,Double.POSITIVE_INFINITY));
        for(double x:new double[]{-1,-Double.MIN_VALUE,0,Double.MIN_VALUE,1})for(double z:new double[]{-1,0,1})check(FreecamMotion.requestedHorizontal(x,z)==(x!=0||z!=0));
        for(Runnable bad:List.<Runnable>of(()->FreecamMotion.interpolateRotation(0,0,0,0,Float.NaN),()->FreecamMotion.interpolateRotation(Float.POSITIVE_INFINITY,0,0,0,1),()->FreecamMotion.interpolateRotation(0,91,0,0,1),()->FreecamMotion.cameraJump(p,p,129),()->FreecamMotion.cameraJump(p,p,0),()->FreecamMotion.cameraJump(null,p,1),()->FreecamMotion.cameraJump(p,new FreecamMotion.Position(1000,10,15),5)))try{bad.run();throw new AssertionError("Freecam continuation accepted invalid arguments");}catch(IllegalArgumentException expected){checks++;}
    }
    private static void freecamMotion(){
        var origin=new FreecamMotion.Position(0,0,0);
        for(int yaw=-360;yaw<=360;yaw+=15)for(int pitch=-90;pitch<=90;pitch+=15)for(int forward=-1;forward<=1;forward++)for(int right=-1;right<=1;right++)for(int up=-1;up<=1;up++)for(boolean sprint:new boolean[]{false,true}){
            var p=FreecamMotion.move(origin,yaw,pitch,forward,right,up,1,3,sprint);double length=Math.sqrt(p.x()*p.x()+p.y()*p.y()+p.z()*p.z());check(length<1e-8||Math.abs(length-(sprint?3:1))<1e-8);
            check(FreecamMotion.move(0,origin,yaw,pitch,forward,right,up,1,3,sprint).equals(p));
            for(int model:new int[]{1,2}){
                var horizontal=FreecamMotion.move(model,origin,yaw,pitch,forward,right,up,1,9,sprint);double step=model==1&&!sprint?.5:1;
                check(Math.abs(horizontal.y()-up*step)<1e-8);
                check(Math.abs(Math.hypot(horizontal.x(),horizontal.z())-(forward==0&&right==0?0:step))<1e-8);
                check(horizontal.equals(FreecamMotion.move(model,origin,yaw,0,forward,right,up,1,1,sprint)));
                double angle=Math.toRadians(yaw);check(Math.abs(horizontal.x()*-Math.sin(angle)+horizontal.z()*Math.cos(angle)-(forward==0?0:forward*step/Math.hypot(forward,right)))<1e-8);
            }
            var mid=FreecamMotion.interpolate(origin,p,.5f);check(Math.abs(mid.x()*2-p.x())<1e-8 && Math.abs(mid.y()*2-p.y())<1e-8 && Math.abs(mid.z()*2-p.z())<1e-8);
        }
        check(FreecamMotion.scroll(1,1,1)==1.25 && FreecamMotion.scroll(1,-1,1)==.75);
        check(FreecamMotion.scroll(5,Double.MAX_VALUE,2)==5 && FreecamMotion.scroll(.1,-Double.MAX_VALUE,2)==.1);
        for(double speed:new double[]{.1,.5,1,2,5})for(double wheel:new double[]{-100,-2,-.5,0,.5,2,100})for(double sensitivity:new double[]{0,.01,1,2}){
            double changed=FreecamMotion.scroll(speed,wheel,sensitivity);check(Double.isFinite(changed)&&changed>=.1&&changed<=5);
            check(sensitivity!=0||changed==speed);check(wheel!=0||changed==speed);
        }
        check(FreecamMotion.healthDropped(20,19) && !FreecamMotion.healthDropped(19,20) && !FreecamMotion.healthDropped(19,19) && !FreecamMotion.healthDropped(Float.NaN,19));
        check(!FreecamMotion.bodyMoved(origin,new FreecamMotion.Position(0,100,0)) && FreecamMotion.bodyMoved(origin,new FreecamMotion.Position(.000001,0,0)) && FreecamMotion.bodyMoved(origin,new FreecamMotion.Position(0,0,-1)));
        for(int model:new int[]{1,2}){
            check(FreecamMotion.move(model,new FreecamMotion.Position(29999984,4096,29999984),-45,90,1,0,1,5,10,true).equals(new FreecamMotion.Position(29999984,4096,29999984)));
            check(FreecamMotion.move(model,new FreecamMotion.Position(-29999984,-2048,-29999984),135,-90,1,0,-1,5,10,true).equals(new FreecamMotion.Position(-29999984,-2048,-29999984)));
        }
        for(Runnable bad:List.<Runnable>of(()->FreecamMotion.scroll(1,Double.NaN,1),()->FreecamMotion.scroll(0,1,1),()->FreecamMotion.scroll(1,1,3),()->FreecamMotion.move(3,origin,0,0,0,0,0,1,3,false),()->FreecamMotion.move(1,origin,0,0,Integer.MIN_VALUE,0,0,1,3,false),()->FreecamMotion.move(2,origin,0,Float.NaN,0,0,0,1,3,false),()->FreecamMotion.bodyMoved(null,origin)))try{bad.run();throw new AssertionError("Accepted invalid Freecam policy");}catch(IllegalArgumentException expected){checks++;}
        check(FreecamMotion.move(origin,0,0,0,0,0,1,3,false)==origin);
        check(FreecamMotion.move(new FreecamMotion.Position(29_999_984,4096,29_999_984),-45,-90,1,0,1,5,10,true).y()==4096);
        check(FreecamMotion.move(new FreecamMotion.Position(-29_999_984,-2048,-29_999_984),135,90,1,0,-1,5,10,true).y()==-2048);
        check(FreecamMotion.turn(179,89,20,20).equals(new FreecamMotion.Rotation(-178,90)));
        check(FreecamMotion.turn(-179,-89,-20,-20).equals(new FreecamMotion.Rotation(178,-90)));
        check(FreecamMotion.interpolate(origin,new FreecamMotion.Position(2,4,6),2).equals(new FreecamMotion.Position(2,4,6)));
        check(FreecamMotion.interpolate(origin,new FreecamMotion.Position(2,4,6),-2).equals(origin));
        for(Runnable bad:List.<Runnable>of(()->new FreecamMotion.Position(Double.NaN,0,0),()->FreecamMotion.move(origin,0,0,2,0,0,1,3,false),()->FreecamMotion.move(origin,0,0,1,0,0,0,3,false),()->FreecamMotion.move(origin,0,0,1,0,0,1,11,false),()->FreecamMotion.turn(0,0,Double.POSITIVE_INFINITY,0),()->FreecamMotion.interpolate(origin,origin,Float.NaN)))try{bad.run();throw new AssertionError("Freecam invalid values");}catch(IllegalArgumentException expected){checks++;}
    }
    private static void survivalHudRules(){
        check(SurvivalHudRules.armor("Kopf","minecraft:diamond_helmet",90,100,10).getLast().contains("WARNUNG"));
        check(!SurvivalHudRules.armor("Kopf","minecraft:diamond_helmet",89,100,10).getLast().contains("WARNUNG"));
        check(!SurvivalHudRules.armor("Kopf","minecraft:diamond_helmet",100,100,0).getLast().contains("WARNUNG"));
        check(SurvivalHudRules.armor("Brust","minecraft:elytra",0,Integer.MAX_VALUE,100).getLast().contains("2147483647 / 2147483647"));
        check(SurvivalHudRules.armor("Beine","minecraft:stone",0,0,10).getLast().contains("keine Haltbarkeit"));
        check(SurvivalHudRules.armor("Füße","minecraft:diamond_boots",-1,100,10).getLast().contains("unbekannt"));
        for(int air:new int[]{Integer.MIN_VALUE,-20,0,1,150,300,Integer.MAX_VALUE}){var lines=SurvivalHudRules.air(air,300,true,true);check(lines.get(1).contains("Luft "+air+" / 300") && lines.size()==4);}
        check(SurvivalHudRules.air(Integer.MAX_VALUE,300,true,true).get(2).contains("Blasen 10 / 10"));
        check(SurvivalHudRules.air(5,0,false,false).get(1).contains("unbekannt"));
        var effects=List.of(new SurvivalHudRules.Effect("nova:z",Integer.MAX_VALUE,0,true),new SurvivalHudRules.Effect("nova:b",0,20,false),new SurvivalHudRules.Effect("nova:a",1,20,false));
        var lines=SurvivalHudRules.effects(effects,false,3);check(lines.get(1).contains("nova:a") && lines.get(2).contains("nova:b") && lines.get(3).contains("2147483648") && lines.get(3).contains("unbegrenzt"));
        for(int rows=1;rows<=6;rows++)check(SurvivalHudRules.effects(Collections.nCopies(32,effects.get(0)),true,rows).size()==rows+3);
        check(SurvivalHudRules.effects(List.of(),false,4).get(1).contains("Keine empfangenen"));
        for(int yaw=-1080;yaw<=1080;yaw+=45){var h=SurvivalHudRules.heading(yaw,0,true);check(h.size()==4 && h.equals(SurvivalHudRules.heading(yaw+360,0,true)));}
        check(SurvivalHudRules.heading(-90,0,false).getFirst().contains("Osten"));check(SurvivalHudRules.heading(180,0,false).getFirst().contains("Norden"));
        check(SurvivalHudRules.heading(Double.NaN,0,false).getFirst().contains("unbekannt") && SurvivalHudRules.heading(0,91,false).size()==1);
        check(SurvivalHudRules.recovery("minecraft:overworld",3,4,0,"minecraft:overworld",.5,.5,.5,true).get(2).contains("3.0 Blöcke"));
        check(SurvivalHudRules.recovery("minecraft:overworld",3,4,0,"minecraft:overworld",.5,.5,.5,false).get(2).contains("5.0 Blöcke"));
        check(SurvivalHudRules.recovery("minecraft:the_nether",0,0,0,"minecraft:overworld",0,0,0,true).get(2).contains("Andere Dimension"));
        check(SurvivalHudRules.recovery("minecraft:overworld",Integer.MIN_VALUE,0,Integer.MAX_VALUE,"minecraft:overworld",Integer.MAX_VALUE,0,Integer.MIN_VALUE,true).get(2).contains("6074000998.5"));
        check(SurvivalHudRules.attack(.5,50).get(1).endsWith("· erreicht") && SurvivalHudRules.attack(.49,50).get(1).contains("nicht erreicht"));
        check(SurvivalHudRules.attack(Double.NaN,50).getFirst().contains("unbekannt"));
        for(String id:SurvivalHudRules.IDS)for(boolean flag:new boolean[]{false,true}){var sample=SurvivalHudRules.sample(id,flag,3);check(!sample.isEmpty());try{sample.clear();throw new AssertionError("mutable survival sample");}catch(UnsupportedOperationException expected){checks++;}}
        for(Runnable invalid:List.<Runnable>of(()->SurvivalHudRules.effects(Collections.nCopies(33,effects.get(0)),false,3),()->SurvivalHudRules.effects(List.of(),false,0),()->new SurvivalHudRules.Effect("nova:a",-1,1,false),()->new SurvivalHudRules.Effect("nova:a",0,-1,false),()->SurvivalHudRules.armor("Invalid","nova:a",0,1,10),()->SurvivalHudRules.attack(1,101),()->SurvivalHudRules.sample("unknown",false,3)))try{invalid.run();throw new AssertionError("Invalid survival HUD");}catch(IllegalArgumentException expected){checks++;}
    }
    private static void itemHudRules(){
        check(ItemHudRules.food("minecraft:bread",5,6d,true).stream().anyMatch(s->s.contains("6.000")));
        check(ItemHudRules.food("minecraft:stone",null,null,true).size()==2 && ItemHudRules.food("minecraft:bread",-1,6d,true).getLast().contains("unbekannt"));
        check(ItemHudRules.food("minecraft:bread",5,Double.NaN,true).getLast().contains("unbekannt"));
        var ench=new ArrayList<ItemHudRules.Enchantment>();for(int i=0;i<32;i++)ench.add(new ItemHudRules.Enchantment("nova:e"+i,i));
        for(int rows=1;rows<=6;rows++){var lines=ItemHudRules.enchantments("minecraft:book",ench,true,rows,true);check(lines.size()==rows+3 && lines.stream().anyMatch(s->s.contains("auf32 begrenzt")));}
        var counts=new ArrayList<FieldHudRules.Stack>();for(int i=0;i<27;i++)counts.add(new FieldHudRules.Stack(i<5?"nova:item"+i:"",i<5?64:0));
        check(ItemHudRules.container(counts,true).stream().anyMatch(s->s.contains("320 Items")) && ItemHudRules.container(counts,true).stream().anyMatch(s->s.contains("Weitere Registrytypen")));
        check(ItemHudRules.container(Collections.nCopies(27,new FieldHudRules.Stack("nova:huge",Integer.MAX_VALUE)),false).getFirst().contains("57982058469"));
        check(ItemHudRules.ammo(64,8,4,true).get(1).contains("Gesamt 76"));check(ItemHudRules.use("minecraft:bread",40,32,true).get(2).contains("Rest 0 Ticks"));
        check(ItemHudRules.use("minecraft:bread",Integer.MAX_VALUE,Integer.MAX_VALUE,true).get(2).contains("Rest 0 Ticks"));
        for(int x:new int[]{Integer.MIN_VALUE,-1025,-513,-512,-17,-16,-1,0,15,16,511,512,1025,Integer.MAX_VALUE})for(int y:new int[]{-65,0,65}){
            var lines=ItemHudRules.chunk(x,y,x,true);long chunk=Math.floorDiv(x,16),region=Math.floorDiv(chunk,32);int local=Math.floorMod(x,16);check(lines.get(0).contains("Chunk X/Z "+chunk+" / "+chunk) && lines.get(1).contains(local+" / "+local) && lines.stream().anyMatch(s->s.contains("r."+region+"."+region+".mca")));check(chunk*16+local==x);
        }
        for(String id:ItemHudRules.IDS)for(boolean flag:new boolean[]{false,true}){var sample=ItemHudRules.sample(id,flag,3);check(!sample.isEmpty());try{sample.clear();throw new AssertionError("mutable sample");}catch(UnsupportedOperationException expected){checks++;}}
        for(Runnable invalid:List.<Runnable>of(()->ItemHudRules.container(List.of(),false),()->ItemHudRules.enchantments("minecraft:book",ench,false,7,false),()->ItemHudRules.ammo(-1,0,0,true),()->ItemHudRules.sample("unknown",false,3)))try{invalid.run();throw new AssertionError("invalid item HUD");}catch(IllegalArgumentException expected){checks++;}
    }
    private static void utilitySessionTools()throws Exception{
        var counts=new ArrayList<Integer>(Collections.nCopies(36,0));check(UtilitySessions.stacks(counts).contains("Keine belegten Stapel"));counts.set(0,64);counts.set(1,64);counts.set(2,1);
        var distribution=UtilitySessions.stacks(counts);check(distribution.contains("64 Items pro Stapel: 2 Slots") && distribution.contains("1 Items pro Stapel: 1 Slots") && distribution.stream().anyMatch(line->line.contains("129 Items")));counts.clear();check(distribution.contains("64 Items pro Stapel: 2 Slots"));
        try{UtilitySessions.stacks(counts);throw new AssertionError("wrong slot scope");}catch(IllegalArgumentException expected){checks++;}
        var extreme=UtilitySessions.stacks(Collections.nCopies(36,Integer.MAX_VALUE));check(extreme.stream().anyMatch(line->line.contains("77309411292 Items")));
        for(int mask=0;mask<128;mask++){
            var keys=new UtilitySessions.Keys();keys.observe(mask);keys.observe(mask);keys.gap();keys.gap();keys.observe(0);check(keys.ticks()==3);
            for(int bit=0;bit<7;bit++)check(keys.held(bit)==((mask&(1<<bit))==0?0:2));
            check(keys.lines().stream().anyMatch(line->line.contains("Fenster 2 · Unterbrechungen 1")));keys.clear();check(keys.ticks()==0 && keys.held(0)==0);
        }
        var keys=new UtilitySessions.Keys();for(int mask:new int[]{-1,128})try{keys.observe(mask);throw new AssertionError("mask accepted");}catch(IllegalArgumentException expected){checks++;}
        var reports=new UtilitySessions.Reports();check(reports.percentile(50).isEmpty());
        var oracle=new ArrayDeque<Integer>();var random=new Random(600037);
        for(int trial=0;trial<2000;trial++){
            Integer value=trial%17==0?null:trial%13==0?-1:trial%19==0?Integer.MAX_VALUE:random.nextInt(5001);reports.add(value);if(oracle.size()==60)oracle.removeFirst();oracle.addLast(value==null?-1:value);
            var valid=oracle.stream().filter(v->v>=0).sorted().toList();check(reports.size()==oracle.size() && reports.validSorted().equals(valid));
            for(int p:new int[]{1,10,50,90,100})check(valid.isEmpty()?reports.percentile(p).isEmpty():reports.percentile(p).orElseThrow()==valid.get((p*valid.size()+99)/100-1));
        }
        for(int i=0;i<60;i++)reports.add(null);check(reports.size()==60 && reports.percentile(50).isEmpty() && reports.lines("ms").getFirst().contains("60 unbekannt"));
        reports.clear();reports.add(20);reports.add(10);reports.add(40);reports.add(30);check(reports.percentile(50).orElseThrow()==20 && reports.percentile(90).orElseThrow()==40 && reports.lines("FPS").stream().anyMatch(line->line.contains("25.000")));
        try{reports.percentile(0);throw new AssertionError("percentile0");}catch(IllegalArgumentException expected){checks++;}try{reports.lines("ticks");throw new AssertionError("wrong units");}catch(IllegalArgumentException expected){checks++;}
        for(long ticks:new long[]{Long.MIN_VALUE,Long.MAX_VALUE,-24000,-1,0,6000,12000,13000,18000,23000,24000}){
            var clock=UtilitySessions.clock(ticks,false);check(clock.size()==8 && UtilitySessions.clock(ticks,true).size()==2);int previous=0,count=0;
            for(String line:clock)if(line.contains(" nominale Ticks")){int delta=Integer.parseInt(line.substring(line.lastIndexOf('+')+1,line.indexOf(" nominale Ticks")));check(delta>0 && delta<=24000 && delta>=previous);previous=delta;count++;}check(count==6);
        }
        check(UtilitySessions.clock(0,false).get(6).contains("Tagbeginn (Tick 0): +24000"));check(UtilitySessions.clock(-1,false).get(1).contains("Tagbeginn (Tick 0): +1"));
        var laps=new UtilitySessions.Laps();laps.observe(10);var capture=laps.prepare(false);laps.observe(15);check(capture.current() && capture.captured()==10 && capture.apply() && !capture.apply() && laps.entries().getFirst().totalSeconds()==10 && laps.entries().getFirst().segmentSeconds()==10);
        var competing=laps.prepare(false);var clearing=laps.prepare(true);laps.observe(20);check(clearing.apply() && !competing.current() && laps.entries().isEmpty());var next=laps.prepare(false);check(next.apply() && laps.entries().getFirst().segmentSeconds()==5);
        var stale=laps.prepare(false);laps.reset();laps.observe(20);check(!stale.current() && !stale.apply());
        for(int i=1;i<=20;i++){laps.observe(20+i);check(laps.prepare(false).apply());}check(laps.entries().size()==8 && laps.entries().getFirst().number()==13 && laps.entries().getLast().number()==20);
        try{laps.observe(39);throw new AssertionError("regressing total");}catch(IllegalArgumentException expected){checks++;}
        try{laps.entries().clear();throw new AssertionError("mutable laps");}catch(UnsupportedOperationException expected){checks++;}
        var threadReview=laps.prepare(false);var failures=new java.util.concurrent.atomic.AtomicInteger();Thread thread=new Thread(()->{for(Runnable operation:List.<Runnable>of(()->keys.observe(0),()->reports.add(1),()->threadReview.apply()))try{operation.run();}catch(IllegalStateException expected){failures.incrementAndGet();}});thread.start();thread.join();check(failures.get()==3 && threadReview.current());
    }
    private static void utilityModuleExtensions()throws Exception{
        for(int slot=0;slot<36;slot++)for(int count:new int[]{1,64,Integer.MAX_VALUE}){
            var counts=new ArrayList<Integer>(Collections.nCopies(36,0));counts.set(slot,count);var before=List.copyOf(counts);var total=UtilityHudRules.inventory(counts);var split=UtilityHudRules.splitInventory(counts);
            check(split.hotbar().occupied()==(slot<9?1:0) && split.main().occupied()==(slot>=9?1:0));
            check(split.hotbar().free()+split.hotbar().occupied()==9 && split.main().free()+split.main().occupied()==27 && split.hotbar().items()+split.main().items()==total.items() && counts.equals(before));
        }
        var full=Collections.nCopies(36,Integer.MAX_VALUE);var split=UtilityHudRules.splitInventory(full);check(split.hotbar().items()==9L*Integer.MAX_VALUE && split.main().items()==27L*Integer.MAX_VALUE);
        rejects(()->UtilityHudRules.splitInventory(null));rejects(()->UtilityHudRules.splitInventory(List.of()));rejects(()->UtilityHudRules.splitInventory(Collections.nCopies(36,-1)));
        for(int mask=0;mask<8;mask++){String state=UtilityHudRules.movementState((mask&1)!=0,(mask&2)!=0,(mask&4)!=0);check(state.equals("Spieler: Sprint "+((mask&1)!=0?"ja":"nein")+" · Ducken "+((mask&2)!=0?"ja":"nein")+" · Boden "+((mask&4)!=0?"ja":"nein")));}
        for(int mask=0;mask<32;mask++){
            boolean paused=(mask&1)!=0,screen=(mask&2)!=0,focused=(mask&4)!=0,menus=(mask&8)!=0,onlyFocused=(mask&16)!=0;
            boolean expected=!paused && (!screen || menus) && (focused || !onlyFocused);check(UtilityHudRules.timerEligible(paused,screen,focused,menus,onlyFocused)==expected);
            check(UtilityHudRules.timerEligible(paused,screen,focused,true,false)==!paused); // preserves old counting default
        }
        for(long value:new long[]{Long.MIN_VALUE,-24001,-24000,-1,0,11999,12000,12999,13000,22999,23000,23999,24000,Long.MAX_VALUE}){var cycle=UtilityHudRules.cycle(value);check(cycle.tick()==Math.floorMod(value,24000L) && cycle.day()==Math.floorDiv(value,24000L));}
        for(int tick=0;tick<24000;tick++){var cycle=UtilityHudRules.cycle(tick);check(cycle.tick()==tick && cycle.day()==0 && cycle.phase().equals(tick<12000?"Tag":tick<13000?"Abend":tick<23000?"Nacht":"Morgen"));check(UtilityHudRules.cycle(tick-24000L).phase().equals(cycle.phase()));}
        for(int threshold:new int[]{0,1,50,150,5000})for(Integer latency:new Integer[]{null,-1,0,1,49,50,149,150,4999,5000,Integer.MAX_VALUE})check(UtilityHudRules.latencyWarning(latency,threshold)==(threshold!=0 && latency!=null && latency>=threshold));
        rejects(()->UtilityHudRules.latencyWarning(100,-1));rejects(()->UtilityHudRules.latencyWarning(null,5001));
        var reports=new UtilityHudRules.FpsReports();check(reports.observations()==0 && reports.stats().isEmpty());var expected=new ArrayDeque<Integer>();
        for(int n=0;n<600;n++){
            int value=n%17==0?Integer.MAX_VALUE:n%13==0?-1:n%97;reports.add(value);expected.addLast(value);if(expected.size()>60)expected.removeFirst();
            var valid=expected.stream().filter(v->v>=0).toList();check(reports.observations()==expected.size());
            if(valid.isEmpty())check(reports.stats().isEmpty());else{var stats=reports.stats().orElseThrow();long sum=valid.stream().mapToLong(Integer::longValue).sum();check(stats.observations()==expected.size() && stats.valid()==valid.size() && stats.minimum()==Collections.min(valid) && stats.maximum()==Collections.max(valid) && Math.abs(stats.mean()-sum/(double)valid.size())<.000001);}
        }
        var frozen=reports.stats().orElseThrow();reports.clear();check(reports.stats().isEmpty() && reports.observations()==0 && frozen.observations()==60);
        reports.add(0);check(reports.stats().orElseThrow().minimum()==0 && reports.stats().orElseThrow().mean()==0);
        for(int n=0;n<60;n++)reports.add(-1);check(reports.observations()==60 && reports.stats().isEmpty());
        for(int action=0;action<3;action++){final int operation=action;var error=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{switch(operation){case 0->reports.clear();case 1->reports.add(0);default->reports.stats();}}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException && reports.stats().isEmpty());}
    }
    private static void adventureRules()throws Exception{
        var slots=new ArrayList<Integer>(Collections.nCopies(36,0));slots.set(0,64);slots.set(8,3);slots.set(9,12);slots.set(35,7);
        var items=AdventureHudRules.items(slots,1);check(items.hotbar()==67 && items.main()==19 && items.offhand()==1 && items.total()==87);
        check(AdventureHudRules.items(Collections.nCopies(36,Integer.MAX_VALUE),Integer.MAX_VALUE).total()==37L*Integer.MAX_VALUE);
        for(var bad:List.of(List.<Integer>of(),Collections.nCopies(35,1),Collections.nCopies(36,-1),Collections.<Integer>nCopies(36,null))){try{AdventureHudRules.items(bad,0);throw new AssertionError("Invalid inventory");}catch(IllegalArgumentException expected){checks++;}}
        try{AdventureHudRules.items(slots,-1);throw new AssertionError("Negative offhand");}catch(IllegalArgumentException expected){checks++;}
        check(AdventureHudRules.experience(12,.5,31,true).get(2).contains("≈ 16 / 31"));check(AdventureHudRules.experience(12,.5,31,false).size()==2);
        for(double p:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-.1,1.1}){check(AdventureHudRules.experience(1,p,10,true).size()==1);check(AdventureHudRules.weather(p,0,true).size()==1);}
        check(AdventureHudRules.experience(-1,0,10,true).size()==1);check(AdventureHudRules.experience(1,0,0,true).size()==1);
        check(AdventureHudRules.weather(1,1,false).get(2).contains("Ohne Himmelslicht"));check(AdventureHudRules.weather(0,0,true).get(0).equals("Regen-Signal 0 %"));
        check(AdventureHudRules.mountType("minecraft:horse").contains("minecraft:horse"));check(AdventureHudRules.mountHealth(Double.NaN,20).contains("unbekannt"));check(AdventureHudRules.mountMotion(Double.MAX_VALUE,0).contains("unbekannt"));
        for(String bad:List.of("", "bad\nname", "minecraft:Horse")){try{AdventureHudRules.mountType(bad);throw new AssertionError("Invalid entity ID");}catch(IllegalArgumentException expected){checks++;}}
        double previous=-1;
        for(int ticks=0;ticks<=1000;ticks++){double power=AdventureHudRules.bowPower(ticks);check(power>=previous && power>=0 && power<=1);previous=power;for(int threshold=0;threshold<=100;threshold++)check(AdventureHudRules.bowWarning(ticks,threshold)==(threshold>0 && power*100>=threshold));}
        check(Double.isNaN(AdventureHudRules.bowPower(-1)));check(AdventureHudRules.bowPower(20)==1);check(AdventureHudRules.bowPower(Integer.MAX_VALUE)==1);check(!AdventureHudRules.bowWarning(-1,50));
        for(int bad:new int[]{-1,101})try{AdventureHudRules.bowWarning(0,bad);throw new AssertionError("Threshold bounds");}catch(IllegalArgumentException expected){checks++;}
        var meter=new AdventureHudRules.Odometer();meter.sample(true,0,0,0,8);meter.sample(true,3,2,4,8);check(meter.horizontal()==5 && meter.up()==2 && meter.down()==0 && meter.accepted()==1);
        meter.sample(true,3,1,4,8);check(meter.down()==1);meter.sample(true,1000,1,4,8);check(meter.rejected()==1 && meter.horizontal()==5);meter.sample(true,1001,1,4,8);check(meter.horizontal()==6);
        meter.sample(false,0,0,0,8);meter.sample(true,5000,0,0,8);check(meter.horizontal()==6);meter.rebase();meter.sample(true,9000,0,0,8);check(meter.horizontal()==6);
        meter.sample(true,Double.NaN,0,0,8);meter.sample(true,0,0,0,8);check(meter.rejected()==2 && meter.horizontal()==6);meter.sample(true,8,0,0,8);check(meter.horizontal()==14);meter.sample(true,16.0001,0,0,8);check(meter.rejected()==3);
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,0,.49,64.01})try{meter.sample(true,0,0,0,bad);throw new AssertionError("Step limit");}catch(IllegalArgumentException expected){checks++;}
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var thread=new Thread(()->{try{meter.clear();}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
        check(meter.lines().size()==4);meter.clear();check(meter.horizontal()==0 && meter.up()==0 && meter.down()==0 && meter.accepted()==0 && meter.rejected()==0);
    }
    private static void adventureTools()throws Exception{
        check(AdventureTools.reserve(4,4).startsWith("Reserve erreicht"));check(AdventureTools.reserve(3,4).contains("fehlt 1"));check(AdventureTools.reserve(Long.MAX_VALUE,4096).contains("erreicht"));check(AdventureTools.reserve(0,0).isEmpty());
        check(AdventureTools.levelPoints(0)==0 && AdventureTools.levelPoints(16)==352 && AdventureTools.levelPoints(17)==394 && AdventureTools.levelPoints(30)==1395 && AdventureTools.levelPoints(31)==1507 && AdventureTools.levelPoints(32)==1628);
        for(int level=0;level<10000;level++){
            long step=AdventureTools.levelPoints(level+1)-AdventureTools.levelPoints(level);long expected=level<16?2L*level+7:level<31?5L*level-38:9L*level-158;check(step==expected);
            check(AdventureTools.xpPlan(level,0,1).contains("≈ "+step+" XP"));check(AdventureTools.xpPlan(level,1,1).contains("≈ 0 XP"));
        }
        check(AdventureTools.xpPlan(12,7d/31,2).contains("≈ 57 XP"));check(AdventureTools.xpPlan(10000,0,1).contains("nicht verfügbar"));check(AdventureTools.xpPlan(1,Double.NaN,1).contains("nicht verfügbar"));check(AdventureTools.xpPlan(1,0,0).isEmpty());
        for(int percent=1;percent<=100;percent++){int ticks=AdventureTools.bowTicks(percent);check(ticks>=1 && ticks<=20 && AdventureHudRules.bowPower(ticks)*100>=percent && AdventureHudRules.bowPower(ticks-1)*100<percent);check(AdventureTools.bowGuide(Integer.MAX_VALUE,percent).contains("noch 0"));}
        check(AdventureTools.bowTicks(100)==20 && AdventureTools.bowGuide(12,100).contains("noch 8"));
        for(Runnable invalid:List.<Runnable>of(()->AdventureTools.reserve(-1,0),()->AdventureTools.reserve(0,4097),()->AdventureTools.levelPoints(-1),()->AdventureTools.levelPoints(10001),()->AdventureTools.bowTicks(0),()->AdventureTools.bowTicks(101),()->AdventureTools.xpPlan(0,0,101))){try{invalid.run();throw new AssertionError("Adventure bounds");}catch(IllegalArgumentException expected){checks++;}}
        var weather=new AdventureTools.WeatherLog();weather.sample(0,0);weather.sample(.1,0);weather.sample(.9,0);check(weather.changes()==1 && weather.size()==2);weather.gap();weather.gap();weather.sample(0,1);check(weather.changes()==1 && weather.size()==3 && weather.summary().contains("Lücken 1"));var frozen=weather.lines();
        for(int i=0;i<40;i++)weather.sample(i%2,0);check(weather.size()==8 && frozen.size()==5);weather.clear();check(weather.size()==0 && weather.changes()==0 && frozen.size()==5);
        try{weather.sample(Double.NaN,0);throw new AssertionError("Weather finite");}catch(IllegalArgumentException expected){checks++;}
        var mount=new AdventureTools.MountTrip();Object horse=new Object(),boat=new Object();mount.sample(horse,0,0,0);mount.sample(horse,3,0,4);mount.sample(boat,1000,0,0);check(mount.horizontal()==5 && mount.windows()==2);mount.sample(boat,1001,0,0);mount.gap();mount.sample(boat,9000,0,0);check(mount.horizontal()==6 && mount.windows()==3);mount.sample(boat,Double.NaN,0,0);mount.sample(horse,9001,0,0);check(mount.horizontal()==6 && mount.windows()==4);mount.clear();check(mount.horizontal()==0 && mount.windows()==0);
        var meter=new AdventureHudRules.Odometer();var checkpoints=new AdventureTools.Checkpoints();meter.sample(true,0,0,0,8);
        for(int i=1;i<=12;i++){meter.sample(true,i,0,0,8);var review=checkpoints.prepare(meter,false);check(review.current() && review.apply() && !review.apply());var last=checkpoints.entries().getLast();check(last.number()==i && last.total().horizontal()==i && last.segment().horizontal()==1);}
        check(checkpoints.entries().size()==8 && checkpoints.entries().getFirst().number()==5);var captured=checkpoints.entries();var clear=checkpoints.prepare(meter,true);check(clear.apply() && !clear.apply() && checkpoints.entries().isEmpty() && meter.horizontal()==12 && captured.size()==8);
        check(checkpoints.prepare(meter,false).apply() && checkpoints.entries().getFirst().segment().horizontal()==12);
        var stale=checkpoints.prepare(meter,false);meter.sample(true,13,0,0,8);check(!stale.current() && !stale.apply());var reset=checkpoints.prepare(meter,false);meter.clear();meter.sample(true,0,0,0,8);for(int i=1;i<=13;i++)meter.sample(true,i,0,0,8);check(!reset.current());checkpoints.clear();
        for(Runnable action:List.<Runnable>of(weather::lines,mount::lines,checkpoints::entries,()->checkpoints.prepare(meter,false),()->new AdventureTools.Totals(Double.NaN,0,0,0,0))){
            var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var thread=new Thread(()->{try{action.run();}catch(Throwable e){failure.set(e);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException || failure.get() instanceof IllegalArgumentException);
        }
    }
    private static void fieldRules()throws Exception{
        check(FieldHudRules.target("minecraft:pig",2.5,10d,10d,true).size()==4);check(FieldHudRules.target("minecraft:pig",2.5,10d,10d,false).size()==3);
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,128.01})try{FieldHudRules.target("minecraft:pig",invalid,null,null,true);throw new AssertionError("Target bounds");}catch(IllegalArgumentException expected){checks++;}
        for(String invalid:List.of("Minecraft:Pig","bad\nname","", "x".repeat(257)))try{FieldHudRules.identifier(invalid);throw new AssertionError("Identifier");}catch(IllegalArgumentException expected){checks++;}
        for(int n=0;n<=100;n++)check(FieldHudRules.cooldown("Main",n/100d).equals("Main: "+n+" % Restsignal"));
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-.01,1.01})check(FieldHudRules.cooldown("Main",bad).contains("unbekannt"));
        check(!FieldHudRules.fall(5,-.3,false,false,false,0).getFirst().startsWith("!"));check(FieldHudRules.fall(5,-.3,false,false,false,5).getFirst().startsWith("!"));check(!FieldHudRules.fall(4.99,-.3,false,false,false,5).getFirst().startsWith("!"));
        check(FieldHudRules.fall(0,0,true,false,false,0).get(2).equals("Am Boden"));check(FieldHudRules.fall(0,0,false,true,false,0).get(2).equals("Im Wasser"));check(FieldHudRules.fall(Double.NaN,0,false,false,false,0).size()==1);
        for(int bad:new int[]{-1,65})try{FieldHudRules.fall(0,0,false,false,false,bad);throw new AssertionError("Fall bounds");}catch(IllegalArgumentException expected){checks++;}
        check(FieldHudRules.glide(3,-1,4,10,true).get(2).contains("5.00"));check(FieldHudRules.glide(1,0,0,0,true).get(2).contains("kein stabiler"));check(FieldHudRules.glide(1,-1,0,0,false).size()==3);
        check(FieldHudRules.glide(Double.NaN,0,0,0,true).size()==1);check(FieldHudRules.fishing(5,40,true,false).size()==2);check(FieldHudRules.fishing(5,40,true,true).size()==4);check(FieldHudRules.fishing(-1,0,false,true).size()==1);
        var ledger=new FieldHudRules.InventoryDelta();var empty=new ArrayList<FieldHudRules.Stack>(Collections.nCopies(36,new FieldHudRules.Stack("",0)));ledger.sample(empty);check(ledger.changes()==0 && ledger.recent().isEmpty());
        var slots=new ArrayList<>(empty);slots.set(0,new FieldHudRules.Stack("minecraft:stone",4));ledger.sample(slots);check(ledger.changes()==1 && ledger.recent().equals(List.of("+4 minecraft:stone")));
        Collections.swap(slots,0,9);ledger.sample(slots);check(ledger.changes()==1);slots.set(9,new FieldHudRules.Stack("minecraft:stone",1));ledger.sample(slots);check(ledger.changes()==2 && ledger.recent().getLast().equals("-3 minecraft:stone"));
        var random=new Random(81244);long expectedChanges=2;long before=1;
        for(int i=0;i<1000;i++){int count=random.nextInt(65);slots.set(9,count==0?new FieldHudRules.Stack("",0):new FieldHudRules.Stack("minecraft:stone",count));ledger.sample(slots);if(count!=before)expectedChanges++;before=count;check(ledger.changes()==expectedChanges && ledger.recent().size()<=4 && ledger.trackedTypes()<=36);}
        var frozen=ledger.recent();ledger.clear();check(ledger.changes()==0 && ledger.trackedTypes()==0 && ledger.recent().isEmpty() && !frozen.isEmpty());
        ledger.sample(Collections.nCopies(36,new FieldHudRules.Stack("minecraft:stone",Integer.MAX_VALUE)));ledger.sample(empty);check(ledger.recent().getFirst().equals("-"+(36L*Integer.MAX_VALUE)+" minecraft:stone"));
        ledger.clear();ledger.sample(empty.subList(0,27));check(ledger.changes()==0);try{ledger.sample(empty.subList(0,26));throw new AssertionError("Slot bounds");}catch(IllegalArgumentException expected){checks++;}
        try{new FieldHudRules.Stack("minecraft:stone",0);throw new AssertionError("Nonempty zero stack");}catch(IllegalArgumentException expected){checks++;}
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var thread=new Thread(()->{try{ledger.clear();}catch(Throwable e){failure.set(e);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void fieldSessions()throws Exception{
        var s=new FieldSessions();Object a=new Object(),b=new Object();s.target(a,2);s.target(a,3);check(s.targetWindows()==1);s.target(null,0);s.target(a,1);s.target(b,4);check(s.targetWindows()==3 && s.lines("target-hud").get(1).contains("1.00 / 4.00"));
        s.cooldown(0,1);s.cooldown(0,.5);s.cooldown(1,.2);check(s.cooldownWindows(0)==1 && s.cooldownTicks(0)==2 && s.cooldownWindows(1)==1);s.cooldown(0,0);s.cooldown(0,.4);check(s.cooldownWindows(0)==2);s.gap("held-cooldowns");s.cooldown(0,.1);check(s.cooldownWindows(0)==3);
        s.fall(true,2,-.4);s.fall(true,5,-.2);s.fall(false,0,0);check(s.falls()==1 && s.fallGaps()==0);s.fall(true,1,-.3);s.gap("fall-monitor");s.fall(false,0,0);check(s.falls()==1 && s.fallGaps()==1 && s.fallWindows()==2);check(s.lines("fall-monitor").get(1).contains("5.00"));
        s.glide(true,0,10,0);s.glide(true,3,9,4);check(s.glideHorizontal()==5 && s.glideTicks()==2);s.glide(true,1000,0,0);check(s.glideRejected()==1 && s.glideHorizontal()==5);s.glide(true,1001,0,0);check(s.glideHorizontal()==6);s.gap("glide-hud");s.glide(true,5000,0,0);check(s.glideHorizontal()==6);s.glide(true,Double.NaN,0,0);check(s.glideRejected()==2);long windows=s.glideWindows();s.glide(true,5001,0,0);check(s.glideWindows()==windows+1 && s.glideHorizontal()==6);
        s.fishing(a,4,false);s.fishing(a,5,true);s.fishing(null,0,false);check(s.casts()==1 && s.endedCasts()==1);s.fishing(b,7,true);s.gap("fishing-hud");s.fishing(null,0,false);check(s.casts()==2 && s.endedCasts()==1 && s.castGaps()==1);s.fishing(a,2,false);s.fishing(b,3,false);check(s.casts()==4 && s.castGaps()==2 && s.endedCasts()==1);
        s.inventory("minecraft:stone",8,36);s.inventory("minecraft:stone",-3,36);check(s.gained()==8 && s.lost()==3 && s.inventoryTypes()==1);var frozen=s.lines("inventory-delta");
        for(int i=0;i<100;i++)s.inventory("minecraft:type_"+i,1,36);check(s.inventoryTypes()==64 && s.gained()==108);s.inventory("minecraft:stone",Long.MAX_VALUE,36);check(s.gained()==Long.MAX_VALUE);s.inventory("minecraft:stone",1,36);check(s.gained()==Long.MAX_VALUE);
        for(String id:List.of("target-hud","held-cooldowns","fall-monitor","glide-hud","inventory-delta","fishing-hud")){s.clear(id);check(!s.lines(id).isEmpty());}check(s.targetWindows()==0 && s.gained()==0 && s.inventoryTypes()==0 && s.casts()==0 && s.falls()==0 && s.glideHorizontal()==0 && frozen.getFirst().contains("+8 / -3"));
        for(String id:List.of("unknown",""))try{s.clear(id);throw new AssertionError("Unknown session");}catch(IllegalArgumentException expected){checks++;}
        try{s.inventory("minecraft:stone",Long.MIN_VALUE,36);throw new AssertionError("Signed overflow");}catch(IllegalArgumentException expected){checks++;}
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var t=new Thread(()->{try{s.lines("target-hud");}catch(Throwable e){failure.set(e);}});t.start();t.join();check(failure.get() instanceof IllegalStateException);
        var ledger=new FieldHudRules.InventoryDelta();var slots=new ArrayList<FieldHudRules.Stack>(Collections.nCopies(36,new FieldHudRules.Stack("",0)));ledger.sample(slots);check(ledger.deltas().isEmpty());slots.set(0,new FieldHudRules.Stack("minecraft:stone",4));ledger.sample(slots);check(ledger.deltas().equals(Map.of("minecraft:stone",4L)));var captured=ledger.deltas();ledger.clear();check(ledger.deltas().isEmpty() && captured.get("minecraft:stone")==4L);
    }
    private static void aimAssist(){
        check(AimAssistRules.height(0)==.83 && AimAssistRules.height(1)==.56 && AimAssistRules.height(2)==.22);rejects(()->AimAssistRules.height(3));
        check(AimAssistRules.delta(0,0,0,0,0,360)==null);
        var forward=AimAssistRules.delta(0,0,1,0,0,0);check(forward.yaw()==0 && forward.pitch()==0 && forward.angle()==0);
        check(AimAssistRules.delta(1,0,0,0,0,179)==null);check(AimAssistRules.delta(1,0,0,0,0,180).yaw()==-90);
        check(AimAssistRules.delta(0,1,0,0,0,360).pitch()==-90);
        check(AimAssistRules.delta(0,0,-1,-179,0,360).yaw()==-1);
        check(AimAssistRules.frameSeconds(0,1)==1d/60 && AimAssistRules.frameSeconds(1,1_000_000_001L)==.05 && AimAssistRules.frameSeconds(10,5)==0);
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1}){rejects(()->AimAssistRules.fraction(bad,.18,.01));rejects(()->AimAssistRules.fraction(1,.18,bad));if(!Double.isFinite(bad))rejects(()->AimAssistRules.delta(bad,0,1,0,0,90));}
        for(double bad:new double[]{0,1.01,Double.NaN})rejects(()->AimAssistRules.fraction(1,bad,.01));
        for(int a=0;a<=180;a++)for(double speed:new double[]{.01,.18,1}){
            double f=AimAssistRules.fraction(a,speed,1d/60);check(f>=0 && f<=.18);
            double oracle=a<=.45?0:speed*.18*Math.pow(Math.min(a/12d,1),2.2);check(Math.abs(f-oracle)<1e-14);
            // Same constant angular error over equal time, independent of frame slicing.
            double full=AimAssistRules.fraction(a,speed,1d/20),third=AimAssistRules.fraction(a,speed,1d/60);
            check(Math.abs((1-full)-Math.pow(1-third,3))<1e-14);
            check(AimAssistRules.fraction(a,speed,1)==full && AimAssistRules.fraction(a,speed,0)==0);
        }
        check(AimAssistRules.fraction(.45,1,.05)==0 && AimAssistRules.fraction(.451,1,.05)>0);
        var choice=Setting.choice("choice","Choice",1,List.of("Head","Torso","Legs"));check(choice.value()==1 && choice.choices().size()==3);choice.set(2);choice.reset();check(choice.value()==1);rejects(()->choice.set(-1));rejects(()->choice.set(3));
        rejects(()->Setting.choice("bad","Bad",0,List.of("Duplicate","Duplicate")));rejects(()->Setting.choice("bad","Bad",2,List.of("A","B")));
        try{choice.choices().clear();throw new AssertionError("Mutable labels");}catch(UnsupportedOperationException expected){checks++;}
    }
    private static void combatRules(){
        var rules=dev.unknownnova.core.features.combined.CombatRules.class;
        check(dev.unknownnova.core.features.combined.CombatRules.cleanFriends(null).equals(""));
        check(dev.unknownnova.core.features.combined.CombatRules.cleanFriends("Alice, alice BOB\nBob bad-name __ valid_2").equals("Alice, BOB, __, valid_2"));
        check(dev.unknownnova.core.features.combined.CombatRules.isFriend("Alice, BOB","aLiCe")&&!dev.unknownnova.core.features.combined.CombatRules.isFriend("Alice, BOB","Ali"));
        var names=new StringBuilder();for(int n=0;n<100;n++)names.append("abcdefghijkl").append(n).append(',');
        String cleaned=dev.unknownnova.core.features.combined.CombatRules.cleanFriends(names.toString());check(cleaned.length()<=640 && cleaned.equals(dev.unknownnova.core.features.combined.CombatRules.cleanFriends(cleaned)));
        var setting=Setting.friendNames("friends","Friends","");setting.set("Alice, BOB");rejects(()->setting.set("Alice, alice"));rejects(()->setting.set("bad-name"));rejects(()->setting.set("A".repeat(641)));setting.reset();check(setting.value().isEmpty());
        for(int mode=0;mode<3;mode++)for(boolean stance:new boolean[]{false,true})for(boolean falling:new boolean[]{false,true})for(long air:new long[]{-1,0,1,11,12,13}){
            boolean oracle=mode==0||mode==2&&stance&&falling||mode==1&&(stance&&falling||!stance||air>=0&&12-air>=12);
            check(dev.unknownnova.core.features.combined.CombatRules.critAllows(mode,stance,falling,12,air)==oracle);
        }
        rejects(()->dev.unknownnova.core.features.combined.CombatRules.critAllows(3,true,true,0,0));
        for(int latency:new int[]{Integer.MIN_VALUE,-100,0,24,25,100,699,700,10000,Integer.MAX_VALUE})check(dev.unknownnova.core.features.combined.CombatRules.confirmationTicks(latency)==Math.clamp(12+latency/25,12,40));
    }
    private static void sprintUnion(){
        for(int model=1;model<=4;model++)for(float forward:new float[]{-1,0,1})for(float side:new float[]{-1,0,1})for(int state=0;state<1024;state++){
            boolean water=(state&1)!=0,under=(state&2)!=0,shallow=(state&4)!=0,restricted=(state&8)!=0,blind=(state&16)!=0,hungry=(state&32)!=0,collision=(state&64)!=0,minor=(state&128)!=0,sneak=(state&256)!=0,use=(state&512)!=0;
            var snapshot=new dev.unknownnova.core.features.combined.SprintRules.State(forward,side,water,under,shallow,restricted,blind,hungry?6:20,false,collision,minor,sneak,use);
            for(int flags=0;flags<128;flags++){
                boolean stationary=(flags&1)!=0,waterStop=(flags&2)!=0,ignoreBlind=(flags&4)!=0,ignoreFood=(flags&8)!=0,ignoreCollision=(flags&16)!=0,stopSneak=(flags&32)!=0,stopUse=(flags&64)!=0;
                boolean expected;
                if(model==2)expected=(!waterStop||!water)&&(stationary||Math.abs(forward)+Math.abs(side)>(under?1e-5f:.8f));
                else if(model==1)expected=(!waterStop||!water)&&forward>(under?1e-5f:.8f)&&!shallow&&!restricted&&!hungry&&(!collision||minor);
                else expected=(forward!=0||side!=0)&&(model==4||forward>0)&&(!stopSneak||!sneak)&&(!stopUse||!use)&&(!restricted||ignoreBlind&&blind)&&(!hungry||ignoreFood)&&(!collision||minor||ignoreCollision);
                check(dev.unknownnova.core.features.combined.SprintRules.desired(model,snapshot,stationary,waterStop,ignoreBlind,ignoreFood,ignoreCollision,stopSneak,stopUse)==expected);
            }
        }
        for(float yaw=-720;yaw<=720;yaw+=15)for(float forward:new float[]{-1,-.2f,0,.2f,1})for(float side:new float[]{-1,-.2f,0,.2f,1}){
            float turn=dev.unknownnova.core.features.combined.SprintRules.jumpYaw(yaw,forward,side);
            if(forward==0&&side==0){check(turn==yaw);continue;}
            double rad=Math.toRadians(yaw),x=side*Math.cos(rad)-forward*Math.sin(rad),z=forward*Math.cos(rad)+side*Math.sin(rad),length=Math.hypot(x,z);
            check(Math.abs(-Math.sin(Math.toRadians(turn))-x/length)<1e-6 && Math.abs(Math.cos(Math.toRadians(turn))-z/length)<1e-6);
            check(turn>=-180&&turn<180);
        }
        for(int model=0;model<5;model++)check(dev.unknownnova.core.features.combined.SprintRules.directionalJump(model)==(model==2||model==4));
        var state=new dev.unknownnova.core.features.combined.SprintRules.State(1,0,false,false,false,false,false,0,true,false,false,false,false);
        check(dev.unknownnova.core.features.combined.SprintRules.desired(1,state,false,true,false,false,false,true,true));
        rejects(()->dev.unknownnova.core.features.combined.SprintRules.desired(0,state,false,true,false,false,false,true,true));
        rejects(()->dev.unknownnova.core.features.combined.SprintRules.jumpYaw(Float.NaN,1,0));
        for(int model=1;model<=4;model++)for(float bad:new float[]{Float.NaN,Float.POSITIVE_INFINITY}){
            var invalid=new dev.unknownnova.core.features.combined.SprintRules.State(bad,0,false,false,false,false,false,20,false,false,false,false,false);
            check(!dev.unknownnova.core.features.combined.SprintRules.desired(model,invalid,true,false,true,true,true,false,false));
        }
    }
    private static void toolInventoryUnion(){
        var rng=new java.util.concurrent.atomic.AtomicInteger();
        var gate=new dev.unknownnova.core.features.combined.ToolInventoryRules.Gate();
        java.util.function.IntUnaryOperator random=bound->{rng.incrementAndGet();return bound-1;};
        check(!gate.ready("first",100,50,100,random));
        for(int i=0;i<100;i++)check(!gate.ready("first",199,50,100,random));
        check(rng.get()==1 && gate.ready("first",200,50,100,random));
        gate.clicked(200,100,200,random);check(!gate.ready("next",200,0,0,random));check(!gate.ready("next",399,0,0,random));check(gate.ready("next",400,0,0,random));
        gate.interrupt();check(!gate.ready("changed",401,50,100,random));check(!gate.ready("changed",450,50,100,random));check(gate.ready("changed",501,50,100,random));
        check(!gate.ready("changed",0,50,100,random));check(!gate.ready("changed",20,101,100,random));check(!gate.ready(null,1000,0,0,random));
        gate.reset();check(gate.ready("new",0,0,0,random));
        rejects(()->gate.ready("bad",1,0,100,bound->bound));
        for(int mask=0;mask<64;mask++)check(dev.unknownnova.core.features.combined.ToolInventoryRules.constraints((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0,(mask&16)!=0,(mask&32)!=0)==!((mask&9)==9||(mask&18)==18||(mask&36)==36));
        for(int selected=0;selected<9;selected++)for(int hot=0;hot<9;hot++)for(int source=9;source<36;source++){
            double[] scores=new double[36];Arrays.fill(scores,-1);scores[hot]=10;scores[source]=11;
            check(dev.unknownnova.core.features.combined.ToolInventoryRules.best(scores,selected,true)==source);
            check(dev.unknownnova.core.features.combined.ToolInventoryRules.best(scores,selected,false)==hot);
            scores[source]=10;check(dev.unknownnova.core.features.combined.ToolInventoryRules.best(scores,selected,true)==hot);
            scores[hot]=-1;scores[source]=-1;check(dev.unknownnova.core.features.combined.ToolInventoryRules.best(scores,selected,true)==-1);
        }
        for(int mask=0;mask<512;mask++)for(int selected=0;selected<9;selected++){
            boolean[] empty=new boolean[9];for(int i=0;i<9;i++)empty[i]=(mask&(1<<i))!=0;
            int expected=mask==0?selected:Integer.numberOfTrailingZeros(mask);
            check(dev.unknownnova.core.features.combined.ToolInventoryRules.anchor(empty,selected)==expected);
        }
        for(int radius:new int[]{3,10,50}){
            var visited=new HashSet<String>();int volume=dev.unknownnova.core.features.combined.ToolInventoryRules.volume(radius);
            for(int i=0;i<volume;i++){
                int x=dev.unknownnova.core.features.combined.ToolInventoryRules.offset(i,radius,0),y=dev.unknownnova.core.features.combined.ToolInventoryRules.offset(i,radius,1),z=dev.unknownnova.core.features.combined.ToolInventoryRules.offset(i,radius,2);
                check(Math.abs(x)<=radius && Math.abs(y)<=radius && Math.abs(z)<=radius);
                if(radius==3)check(visited.add(x+","+y+","+z));
            }
            if(radius==3)check(visited.size()==volume);
        }
        check(dev.unknownnova.core.features.combined.ToolInventoryRules.near(.5,3.5,.5,0,0,0,3));
        check(!dev.unknownnova.core.features.combined.ToolInventoryRules.near(.5,3.50001,.5,0,0,0,3));
        for(Runnable invalid:List.<Runnable>of(()->dev.unknownnova.core.features.combined.ToolInventoryRules.best(new double[9],0,true),()->dev.unknownnova.core.features.combined.ToolInventoryRules.anchor(new boolean[9],9),()->dev.unknownnova.core.features.combined.ToolInventoryRules.near(Double.NaN,0,0,0,0,0,3),()->dev.unknownnova.core.features.combined.ToolInventoryRules.offset(100,2,0)))rejects(invalid);
    }
    private static void autoToolUnion(){
        check(dev.unknownnova.core.features.combined.ToolRules.cleanIds(" minecraft:diamond_pickaxe, minecraft:iron_pickaxe minecraft:diamond_pickaxe ").equals("minecraft:diamond_pickaxe, minecraft:iron_pickaxe"));
        check(dev.unknownnova.core.features.combined.ToolRules.cleanIds(" ").isEmpty());
        for(String text:List.of("diamond_pickaxe","Minecraft:stone","#minecraft:logs","minecraft:stone;kill","minecraft:stone\n/kill"))try{dev.unknownnova.core.features.combined.ToolRules.cleanIds(text);throw new AssertionError("Accepted resource list");}catch(IllegalArgumentException expected){checks++;}
        for(int mode=0;mode<2;mode++)for(boolean member:new boolean[]{false,true}){
            check(dev.unknownnova.core.features.combined.ToolRules.allows(mode,member)==(mode==1?member:!member));
            for(boolean enabled:new boolean[]{false,true})for(int silk=0;silk<2;silk++)check(dev.unknownnova.core.features.combined.ToolRules.silkAllows(enabled,member,mode,silk)==(!enabled||!member||(mode==1)==(silk>0)));
        }
        for(int max:new int[]{1,59,250,1561,2031,Integer.MAX_VALUE})for(int percent=1;percent<=100;percent++)for(int damage:new int[]{0,max/2,max-1,max}){
            boolean expected=damage>=max || max-(long)damage<(long)max*percent/100;
            check(dev.unknownnova.core.features.combined.ToolRules.protectedTool(true,true,damage,max,percent)==expected);
            check(!dev.unknownnova.core.features.combined.ToolRules.protectedTool(false,true,damage,max,percent));
            check(!dev.unknownnova.core.features.combined.ToolRules.protectedTool(true,false,damage,max,percent));
        }
        check(dev.unknownnova.core.features.combined.ToolRules.meteor(8,true,true,false,3,5,1,3,1,1)==8012);
        check(dev.unknownnova.core.features.combined.ToolRules.meteor(8,true,true,false,3,5,1,3,1,2)==8010);
        check(dev.unknownnova.core.features.combined.ToolRules.meteor(8,false,true,false,0,0,0,0,0,0)<0);
        check(dev.unknownnova.core.features.combined.ToolRules.meteor(8,true,false,false,0,0,0,0,0,0)<0);
        check(dev.unknownnova.core.features.combined.ToolRules.meteor(8,true,false,true,0,0,0,0,0,0)==8000);
        for(int efficiency:new int[]{0,1,2,5,255,Integer.MAX_VALUE})for(double speed:new double[]{1,2,6,8,9}){
            check(dev.unknownnova.core.features.combined.ToolRules.liquid(speed,efficiency,false,true,0,100)==speed+(speed>1&&efficiency>0?Math.min(1024,(double)efficiency*efficiency+1):0));
            check(dev.unknownnova.core.features.combined.ToolRules.liquid(speed,efficiency,false,true,98,100)<0);
            check(dev.unknownnova.core.features.combined.ToolRules.liquid(speed,efficiency,true,true,99,100)>=speed);
        }
        var timing=new dev.unknownnova.core.features.combined.ToolTiming();
        check(!timing.ready("A",0,3));check(!timing.ready("A",0,3));check(!timing.ready("A",2,3));check(timing.ready("A",3,3));
        check(!timing.ready("B",3,3));check(!timing.ready("B",5,3));check(timing.ready("B",6,3));
        timing.active(6);check(!timing.returnReady(7,5));check(!timing.returnReady(10,5));check(timing.returnReady(11,5));
        timing.interrupt();check(!timing.ready("B",8,3));check(!timing.ready("B",1,3));check(timing.ready("B",4,3));
        timing.reset();check(timing.returnReady(4,100));check(timing.ready("C",4,0));check(!timing.ready(null,4,0));
        for(int bad:new int[]{-1,101})try{timing.ready("A",0,bad);throw new AssertionError("Accepted tool delay");}catch(IllegalArgumentException expected){checks++;}
    }
    public static void main(String[] args)throws Exception {
        for(int mask=0;mask<64;mask++){
            boolean exact=(mask&1)!=0,listed=(mask&2)!=0,family=(mask&4)!=0,object=(mask&8)!=0,empty=(mask&16)!=0,ownVehicle=(mask&32)!=0;
            check(FeatureRules.outlineSelection(exact,listed,family,object,empty,ownVehicle)==(!ownVehicle&&!empty&&(exact?listed:family||object)));
        }
        for(boolean self:new boolean[]{false,true})for(boolean include:new boolean[]{false,true})for(boolean first:new boolean[]{false,true})check(FeatureRules.outlineSelf(self,include,first)==(!self||include&&!first));
        autoToolUnion();toolInventoryUnion();sprintUnion();
        combatRules();aimAssist();respawnHistory();respawnHistoryTools();utilityHudRules();utilityModuleExtensions();utilitySessionTools();itemHudRules();survivalHudRules();freecamMotion();freecamContinuation();adventureRules();adventureTools();fieldRules();fieldSessions();
        for(int mask=0;mask<16;mask++)for(var kind:FeatureRules.EntityKind.values())for(boolean empty:new boolean[]{false,true}){
            boolean players=(mask&1)!=0,mobs=(mask&2)!=0,items=(mask&4)!=0,tnt=(mask&8)!=0;
            boolean expected=switch(kind){case PLAYER->players;case MOB->mobs;case ITEM->items && !empty;case TNT->tnt;default->false;};
            check(FeatureRules.entityTarget(kind,players,mobs,items,tnt,empty)==expected);
        }
        check(FeatureRules.sprint(1,0,false,false,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(0,1,false,false,true,false,false,false,false,20,false));
        check(FeatureRules.sprint(0,1,true,false,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,true,true,false,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,true,false,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,true,false,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,true,false,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,false,true,20,false));
        check(!FeatureRules.sprint(1,0,false,false,true,false,false,false,false,6,false));
        check(FeatureRules.sprint(1,0,false,false,true,false,false,false,false,0,true));
        check(!FeatureRules.sprint(Float.NaN,0,true,false,true,false,false,false,false,20,false));
        check(FeatureRules.outline(256,16,false,true,false,false,false));
        check(!FeatureRules.outline(257,16,false,true,false,false,false));
        check(!FeatureRules.outline(1,16,true,true,false,false,false));
        check(!FeatureRules.outline(1,16,false,false,false,false,false));
        check(!FeatureRules.outline(1,16,false,true,true,false,false));
        check(!FeatureRules.outline(1,16,false,true,false,true,false));
        check(FeatureRules.outline(1,16,false,true,false,true,true));
        check(!FeatureRules.outline(Double.NaN,16,false,true,false,false,false));
        check(!FeatureRules.outline(-1,16,false,true,false,false,false));
        check(FeatureRules.toolScore(8,true,true,true,90,100,10)==8);
        check(FeatureRules.toolScore(8,true,true,true,91,100,10)<0);
        check(FeatureRules.toolScore(8,false,true,false,0,0,10)<0);
        check(FeatureRules.toolScore(Float.NaN,true,false,false,0,0,0)<0);
        for(int mask=0;mask<2048;mask++){
            boolean[] b=new boolean[11];for(int i=0;i<11;i++)b[i]=(mask&(1<<i))!=0;
            check(FeatureRules.toolContext(b[0],b[1],b[2],b[3],b[4],b[5],b[6],b[7],b[8],b[9],b[10])==(b[0] && !b[1] && (!b[2] || b[3]) && !b[4] && b[5] && !b[6] && b[7] && !b[8] && !b[9] && b[10]));
        }
        check(FeatureRules.toolTarget(true,false,1,20.25,4.5));check(!FeatureRules.toolTarget(true,false,1,20.26,4.5));
        for(float hardness:new float[]{-1,0,Float.NaN,Float.POSITIVE_INFINITY})check(!FeatureRules.toolTarget(true,false,hardness,1,4.5));
        check(!FeatureRules.toolTarget(false,false,1,1,4.5) && !FeatureRules.toolTarget(true,true,1,1,4.5));
        check(!FeatureRules.toolTarget(true,false,1,-1,4.5) && !FeatureRules.toolTarget(true,false,1,Double.NaN,4.5));
        for(int damage:new int[]{-1,100,101,Integer.MAX_VALUE})check(FeatureRules.toolScore(8,true,false,true,damage,100,0)<0);
        for(double invalid:new double[]{-1,101,Double.NaN,Double.POSITIVE_INFINITY})try{FeatureRules.toolScore(8,true,false,false,0,0,invalid);throw new AssertionError("Invalid threshold");}catch(IllegalArgumentException expected){checks++;}
        for(int mask=0;mask<128;mask++){
            boolean[] b=new boolean[7];for(int i=0;i<7;i++)b[i]=(mask&(1<<i))!=0;
            check(FeatureRules.respawnContext(b[0],b[1],b[2],b[3],b[4],b[5],b[6])==(b[0] && b[1] && !b[2] && b[3] && !b[4] && (!b[6] || b[5])));
        }
        var gate=new FeatureRules.RespawnGate();var death=new Object();var player=new Object();
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,true,2));check(gate.tick(player,death,true,true,2));
        for(int i=0;i<20;i++){check(!gate.tick(player,new Object(),true,true,0));check(!gate.tick(player,null,true,false,0));}
        check(!gate.tick(player,death,false,false,2));check(gate.tick(player,new Object(),true,true,0));
        check(gate.tick(new Object(),death,true,true,0));gate.reset();
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,false,2));
        check(!gate.tick(player,death,true,true,2));check(!gate.tick(player,death,true,true,2));check(gate.tick(player,death,true,true,2));
        for(int delay:new int[]{0,1,20,200}){
            gate.reset();for(int i=0;i<delay;i++)check(!gate.tick(player,death,true,true,delay));check(gate.tick(player,death,true,true,delay));
        }
        var lease=new FeatureRules.ToolLease();check(lease.maySelect(0));lease.selected(0,3);check(lease.maySelect(3));check(lease.release(3,true)==0);
        lease.selected(2,4);check(!lease.maySelect(7));check(lease.release(7,true)==7);check(lease.maySelect(7));
        lease.selected(7,2);check(lease.release(2,false)==2);
        lease.selected(1,3);check(!lease.maySelect(7));check(lease.suspend(7,true,true)==7);check(!lease.maySelect(7));
        check(lease.suspend(7,true,false)==7 && lease.maySelect(7));
        lease.selected(1,3);check(lease.suspend(3,true,true)==1 && lease.maySelect(1));
        for(int original=0;original<9;original++)for(int chosen=0;chosen<9;chosen++)for(int current=0;current<9;current++){
            var candidate=new FeatureRules.ToolLease();candidate.selected(original,chosen);candidate.maySelect(current);
            check(candidate.release(current,true)==(current==chosen?original:current));
        }
        try{lease.release(9,true);throw new AssertionError("Invalid release slot");}catch(IllegalArgumentException expected){checks++;}
        System.out.println("PASS "+checks+" combined feature rule checks; no in-world acceptance");
    }
}
