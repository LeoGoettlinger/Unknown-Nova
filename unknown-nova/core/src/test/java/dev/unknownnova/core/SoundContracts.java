package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.SoundHistory;
import dev.unknownnova.core.features.combined.SoundHistoryView;
import dev.unknownnova.core.features.combined.SoundRoutes;
import dev.unknownnova.core.features.combined.SessionExchange;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public final class SoundContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Sound contract "+checks);}
    private static void rejects(Runnable action){try{action.run();throw new AssertionError("Accepted invalid request");}catch(RuntimeException expected){checks++;}}
    private static void routing()throws Exception{
        var now=new AtomicLong();var routes=new SoundRoutes(now::get);String chest="minecraft:block.chest.open";
        check(routes.rules().isEmpty() && routes.route(chest)==SoundRoutes.Route.BOTH);
        for(String invalid:new String[]{null,"","*","minecraft:*","minecraft:block.*.open","minecraft:Block","minecraft:a\n","a".repeat(161),"a:b**"})rejects(()->routes.add(invalid,SoundRoutes.Route.BOTH,0));
        rejects(()->routes.add(chest,SoundRoutes.Route.HUD,-1));rejects(()->routes.add(chest,SoundRoutes.Route.HUD,30001));
        check(routes.route(null)==SoundRoutes.Route.IGNORE && routes.route("invalid")==SoundRoutes.Route.IGNORE);
        var exact=routes.add(chest,SoundRoutes.Route.HISTORY,1000);var prefix=routes.add("minecraft:block.chest.*",SoundRoutes.Route.HUD,0);
        check(routes.route(chest)==SoundRoutes.Route.HISTORY);check(routes.route(chest)==SoundRoutes.Route.IGNORE);
        check(routes.route("minecraft:block.chest.close")==SoundRoutes.Route.HUD);
        now.addAndGet(999999999);check(routes.route(chest)==SoundRoutes.Route.IGNORE);now.incrementAndGet();check(routes.route(chest)==SoundRoutes.Route.HISTORY);
        now.addAndGet(-500000000);check(routes.route(chest)==SoundRoutes.Route.IGNORE);
        routes.resetCooldowns();check(routes.route(chest)==SoundRoutes.Route.HISTORY);
        var frozen=routes.rules();rejects(()->frozen.clear());rejects(()->routes.add(chest,SoundRoutes.Route.IGNORE,0));
        check(routes.remove(exact.id()) && !routes.remove(exact.id()));check(routes.route(chest)==SoundRoutes.Route.HUD);
        check(frozen.size()==2 && frozen.getFirst().id()==exact.id());routes.clear();
        var ignore=routes.add("minecraft:block.*",SoundRoutes.Route.IGNORE,0);routes.add(chest,SoundRoutes.Route.BOTH,0);
        check(ignore.id()>prefix.id() && routes.route(chest)==SoundRoutes.Route.IGNORE);
        check(routes.route("minecraft:entity.cat.ambient")==SoundRoutes.Route.BOTH);
        routes.clear();for(int i=0;i<16;i++)routes.add("minecraft:event."+i,SoundRoutes.Route.BOTH,0);
        rejects(()->routes.add("minecraft:overflow",SoundRoutes.Route.HUD,0));check(routes.rules().size()==16);
        var wrapNow=new AtomicLong(Long.MAX_VALUE-100000);var wrap=new SoundRoutes(wrapNow::get);wrap.add(chest,SoundRoutes.Route.HUD,1000);
        check(wrap.route(chest)==SoundRoutes.Route.HUD);wrapNow.addAndGet(1000000000);check(wrap.route(chest)==SoundRoutes.Route.HUD);
        check(SoundRoutes.direction(10,0,0).equals("90° links"));check(SoundRoutes.direction(-10,0,0).equals("90° rechts"));
        check(SoundRoutes.direction(10,0,-90).equals("vorne") && SoundRoutes.direction(0,0,90).equals("hier (XZ)"));
        check(SoundRoutes.direction(Double.NaN,0,0).equals("Richtung unbekannt"));
        for(int yaw=-720;yaw<=720;yaw++)check(SoundRoutes.direction(10,0,yaw).equals(SoundRoutes.direction(10,0,yaw+360)));
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{routes.route(chest);}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void definitionManagement()throws Exception{
        String chest="minecraft:block.chest.open";
        for(int count=1;count<=16;count++){
            var drafts=new ArrayList<SoundRoutes.Draft>();for(int i=0;i<count;i++)drafts.add(new SoundRoutes.Draft("minecraft:event."+i,SoundRoutes.Route.values()[i%4],i*2000));
            String wire=SessionExchange.sounds(drafts);check(SessionExchange.sounds(wire).equals(drafts));
            var routes=new SoundRoutes();var plan=routes.prepareImport(SessionExchange.sounds(wire));check(routes.rules().isEmpty() && plan.current());rejects(()->plan.entries().clear());
            check(routes.append(plan) && !plan.current() && !routes.append(plan));check(routes.rules().size()==count);
            check(SessionExchange.sounds(routes.rules().stream().map(r->new SoundRoutes.Draft(r.pattern(),r.route(),r.cooldownMillis())).toList()).equals(wire));
            var snapshot=routes.rules();long rev=routes.revision();rejects(()->routes.prepareImport(drafts));check(routes.rules().equals(snapshot) && routes.revision()==rev);
            rejects(()->new SoundRoutes().append(plan));routes.clear();check(!routes.append(plan));
        }
        for(int length=1;length<=150;length++){
            var longest=List.of(new SoundRoutes.Draft("minecraft:"+"a".repeat(length),SoundRoutes.Route.BOTH,30000));
            check(SessionExchange.sounds(SessionExchange.sounds(longest)).equals(longest));
        }
        String wire="unknown-nova-sound-rules\t1\nminecraft:block.chest.*\tHISTORY\t250\n";
        for(String bad:new String[]{null,"",wire.replace("\t1","\t2"),wire.replace("\n","\r\n"),wire.substring(0,wire.length()-1),wire+"\n",wire.replace("HISTORY","history"),wire.replace("250","030"),wire.replace("250","30001"),wire.replace("250","-1"),wire.replace("minecraft:","MINECRAFT:"),wire.replace("chest.*","chest.*.bad"),wire+"minecraft:block.chest.*\tHUD\t0\n","x".repeat(8193),wire+"é",wire.replace("HISTORY","HIS\u0000TORY"),"unknown-nova-watch\t1\nAlice\n"})rejects(()->SessionExchange.sounds(bad));
        rejects(()->SessionExchange.sounds(List.of()));rejects(()->SessionExchange.sounds(Collections.nCopies(17,new SoundRoutes.Draft("minecraft:a",SoundRoutes.Route.BOTH,0))));
        for(int from=0;from<16;from++)for(int to=0;to<16;to++)for(var route:SoundRoutes.Route.values()){
            var routes=new SoundRoutes();for(int i=0;i<16;i++)routes.add("minecraft:item."+i,SoundRoutes.Route.BOTH,0);
            var rule=routes.rules().get(from);var ids=routes.rules().stream().map(SoundRoutes.Rule::id).toList();long revision=routes.revision();
            var plan=routes.prepareEdit(rule.id(),"minecraft:changed",route,12345,to);check(routes.rules().get(from).equals(rule) && routes.revision()==revision);
            check(routes.apply(plan) && !routes.apply(plan));var changed=routes.rules().get(to);check(changed.id()==rule.id() && changed.route()==route && changed.cooldownMillis()==12345);
            var expected=new ArrayList<>(ids);expected.remove(from);expected.add(to,rule.id());check(routes.rules().stream().map(SoundRoutes.Rule::id).toList().equals(expected));
            check(new HashSet<>(routes.rules().stream().map(SoundRoutes.Rule::id).toList()).size()==16);
        }
        var clock=new AtomicLong();var routes=new SoundRoutes(clock::get);var prefix=routes.add("minecraft:block.chest.*",SoundRoutes.Route.HUD,1000);var exact=routes.add(chest,SoundRoutes.Route.HISTORY,0);
        check(routes.route(chest)==SoundRoutes.Route.HUD);check(routes.route(chest)==SoundRoutes.Route.IGNORE);
        var unchanged=routes.rules();rejects(()->routes.prepareEdit(exact.id(),prefix.pattern(),exact.route(),0,1));check(routes.rules().equals(unchanged));
        var reorder=routes.prepareEdit(prefix.id(),prefix.pattern(),prefix.route(),prefix.cooldownMillis(),1);check(routes.apply(reorder) && routes.route(chest)==SoundRoutes.Route.HISTORY);
        check(routes.route("minecraft:block.chest.close")==SoundRoutes.Route.IGNORE); // Pure reorder preserved prefix cooldown.
        var edit=routes.prepareEdit(prefix.id(),prefix.pattern(),SoundRoutes.Route.BOTH,1000,1);check(routes.apply(edit) && routes.route("minecraft:block.chest.close")==SoundRoutes.Route.BOTH);
        long revision=routes.revision();var noop=routes.prepareEdit(exact.id(),exact.pattern(),exact.route(),exact.cooldownMillis(),0);check(routes.apply(noop) && routes.revision()==revision);
        var pending=routes.prepareEdit(exact.id(),exact.pattern(),exact.route(),0,1);routes.remove(prefix.id());check(!routes.apply(pending));
        rejects(()->routes.prepareEdit(exact.id(),chest,SoundRoutes.Route.BOTH,0,1));rejects(()->routes.prepareEdit(999,chest,SoundRoutes.Route.BOTH,0,0));
        rejects(()->new SoundRoutes().apply(noop));var stale=routes.prepareImport(List.of(new SoundRoutes.Draft("minecraft:future",SoundRoutes.Route.HUD,0)));routes.clear();check(!routes.append(stale));
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{stale.current();}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void diagnosticsAndRemoval()throws Exception{
        String chest="minecraft:block.chest.open";var clock=new AtomicLong();var reads=new AtomicLong();var routes=new SoundRoutes(()->{reads.incrementAndGet();return clock.get();});
        var prefix=routes.add("minecraft:block.chest.*",SoundRoutes.Route.HUD,30000);var exact=routes.add(chest,SoundRoutes.Route.HISTORY,0);
        var before=routes.rules();long revision=routes.revision(),clockReads=reads.get();
        for(int i=0;i<1000;i++){
            var result=routes.inspect(chest);check(result.sound().equals(chest) && result.priority()==1 && result.rule().equals(prefix) && result.configuredRoute()==SoundRoutes.Route.HUD);
            var shadows=routes.shadows();check(shadows.size()==1 && shadows.getFirst().rule().equals(exact) && shadows.getFirst().priority()==2 && shadows.getFirst().covering().equals(prefix) && shadows.getFirst().coveringPriority()==1);
        }
        check(reads.get()==clockReads && routes.revision()==revision && routes.rules().equals(before));check(routes.route(chest)==SoundRoutes.Route.HUD);
        check(routes.inspect(chest).configuredRoute()==SoundRoutes.Route.HUD && routes.route(chest)==SoundRoutes.Route.IGNORE); // definition is NOT remaining cooldown
        clock.set(29999999999L);routes.inspect(chest);routes.shadows();check(routes.route(chest)==SoundRoutes.Route.IGNORE);clock.incrementAndGet();check(routes.route(chest)==SoundRoutes.Route.HUD);
        var removal=routes.prepareRemoval(exact.id());check(removal.current() && removal.rule().equals(exact) && routes.rules().equals(before));
        check(routes.remove(removal) && !routes.remove(removal) && routes.rules().equals(List.of(prefix)) && routes.route(chest)==SoundRoutes.Route.IGNORE); // other cooldown preserved
        var miss=routes.inspect("minecraft:entity.cat.ambient");check(miss.priority()==0 && miss.rule()==null && miss.configuredRoute()==SoundRoutes.Route.BOTH);
        for(String id:new String[]{null,"","minecraft:bad*","a:b\n","INVALID", "a:"+"a".repeat(159)})rejects(()->routes.inspect(id));
        rejects(()->routes.prepareRemoval(999));rejects(()->routes.remove((SoundRoutes.Removal)null));
        var foreign=new SoundRoutes();var foreignRule=foreign.add("minecraft:foreign",SoundRoutes.Route.BOTH,0);rejects(()->routes.remove(foreign.prepareRemoval(foreignRule.id())));
        var stale=routes.prepareRemoval(prefix.id());routes.add("minecraft:extra",SoundRoutes.Route.BOTH,0);routes.remove(routes.rules().getLast().id());check(!stale.current() && !routes.remove(stale));
        var cleared=routes.prepareRemoval(prefix.id());routes.clear();check(!routes.remove(cleared));
        for(int length=1;length<=32;length++)for(var first:SoundRoutes.Route.values())for(var second:SoundRoutes.Route.values()){
            var model=new SoundRoutes();String stem="minecraft:"+"a".repeat(length);var covering=model.add(stem+"*",first,30000);var child=model.add(stem+"b*",second,0);var literal=model.add(stem+"exact",second,0);
            var snapshot=model.rules();long rev=model.revision();var shadowed=model.shadows();check(shadowed.size()==2 && shadowed.stream().allMatch(s->s.covering().id()==covering.id()));
            check(model.inspect(stem+"b").rule().id()==covering.id() && model.inspect(stem+"b").configuredRoute()==first);
            check(model.inspect(stem+"exact").rule().id()==covering.id() && model.rules().equals(snapshot) && model.revision()==rev);
            rejects(()->shadowed.clear());
            var remove=model.prepareRemoval(covering.id());check(model.remove(remove));check(model.inspect(stem+"b").rule().equals(child) && model.inspect(stem+"exact").rule().equals(literal) && model.shadows().isEmpty());
        }
        var partial=new SoundRoutes();partial.add("minecraft:abc",SoundRoutes.Route.IGNORE,0);var broad=partial.add("minecraft:a*",SoundRoutes.Route.BOTH,0);var narrow=partial.add("minecraft:ab*",SoundRoutes.Route.HUD,0);
        check(partial.shadows().size()==1 && partial.shadows().getFirst().rule().equals(narrow) && partial.shadows().getFirst().covering().equals(broad)); // exact does not cover a prefix
        for(int size=1;size<=16;size++)for(int index=0;index<size;index++){
            var model=new SoundRoutes();for(int i=0;i<size;i++)model.add("minecraft:event."+i,SoundRoutes.Route.BOTH,1000);
            var snapshot=model.rules();var target=snapshot.get(index);long rev=model.revision();var plan=model.prepareRemoval(target.id());check(model.rules().equals(snapshot) && model.revision()==rev);
            check(model.remove(plan) && !model.remove(plan));var expected=new ArrayList<>(snapshot);expected.remove(index);check(model.rules().equals(expected));
            var later=model.add("minecraft:new",SoundRoutes.Route.HUD,0);check(later.id()>snapshot.getLast().id());
        }
        var captured=partial.prepareRemoval(broad.id());var failed=new AtomicReference<Throwable>();var worker=new Thread(()->{try{captured.current();}catch(Throwable error){failed.set(error);}});worker.start();worker.join();check(failed.get() instanceof IllegalStateException);
    }
    private static void historyManagement()throws Exception{
        for(int size=1;size<=32;size++){
            var now=new AtomicLong();var history=new SoundHistory(now::get);
            for(int n=0;n<size;n++){history.add("minecraft:sound."+(size-n),n-.1,64,n,30);now.addAndGet(250000000);}
            var snapshot=history.snapshot(30);long rev=history.revision();
            check(SoundHistoryView.find(snapshot,"",SoundHistoryView.Order.NEWEST,null).equals(snapshot));
            var ids=SoundHistoryView.find(snapshot,"MINECRAFT sound",SoundHistoryView.Order.ID,null);
            for(int n=1;n<ids.size();n++)check(ids.get(n-1).id().compareTo(ids.get(n).id())<=0);
            for(int origin:new int[]{-30000000,-100,0,10,30000000}){
                var nearest=SoundHistoryView.find(snapshot,"",SoundHistoryView.Order.NEAREST,new SoundHistoryView.Origin(origin,64,0));double previous=-1;
                for(var e:nearest){double distance=(e.x()-origin)*(e.x()-origin)+(e.z()*e.z());check(distance>=previous);previous=distance;}
                rejects(()->nearest.clear());
            }
            check(history.revision()==rev && history.snapshot(30).equals(snapshot));
            var order=new ArrayList<>(ids);var export=history.prepareExport(order,30,"minecraft:overworld");order.clear();
            check(export.entries().equals(ids) && history.revision()==rev);rejects(()->export.entries().clear());
            var text=history.export(export).orElseThrow();check(text.startsWith("unknown-nova-sound-observations\t1\ndimension\tminecraft:overworld\n") && text.lines().count()==size+2 && history.export(export).isEmpty());
            check(history.revision()==rev && history.snapshot(30).equals(snapshot));
            for(int index=0;index<size;index++){
                var target=snapshot.get(index);var removal=history.prepareRemoval(target,30);check(removal.entries().equals(List.of(target)) && removal.current());
                check(history.remove(removal) && !history.remove(removal));var expected=new ArrayList<>(snapshot);expected.remove(index);check(history.snapshot(30).equals(expected));
                history.clear();for(int n=size-1;n>=0;n--){var e=snapshot.get(n);history.add(e.id(),e.x(),e.y(),e.z(),30);}snapshot=history.snapshot(30);
            }
            var clear=history.prepareClear(30);check(history.clear(clear) && !history.clear(clear) && history.snapshot(30).isEmpty());rejects(()->history.prepareClear(30));
        }
        var clock=new AtomicLong();var history=new SoundHistory(clock::get);String id="minecraft:block.chest.open";history.add(id,-.1,64,-17.1,30);
        var entry=history.snapshot(30).getFirst();
        check(SoundHistoryView.find(List.of(entry),"CHEST -1 -18",SoundHistoryView.Order.NEWEST,null).equals(List.of(entry)));
        check(SoundHistoryView.find(List.of(entry),"ＣＨＥＳＴ ópén",SoundHistoryView.Order.NEWEST,null).equals(List.of(entry)));
        check(SoundHistoryView.find(List.of(entry),"chest 999",SoundHistoryView.Order.NEWEST,null).isEmpty());
        for(String query:new String[]{null,"x".repeat(65),"bad\nquery"})rejects(()->SoundHistoryView.find(List.of(entry),query,SoundHistoryView.Order.NEWEST,null));
        rejects(()->SoundHistoryView.find(List.of(entry),"",null,null));rejects(()->SoundHistoryView.find(List.of(entry),"",SoundHistoryView.Order.NEAREST,null));
        rejects(()->SoundHistoryView.find(Collections.nCopies(33,entry),"",SoundHistoryView.Order.NEWEST,null));
        for(double bad:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,30000001})rejects(()->new SoundHistoryView.Origin(bad,0,0));
        rejects(()->new SoundHistoryView.Origin(0,4097,0));
        var forged=new SoundHistory.Entry(entry.id(),entry.x(),entry.y(),entry.z(),entry.observedNanos(),entry.count());
        rejects(()->history.prepareRemoval(forged,30));rejects(()->history.prepareExport(List.of(forged),30,"minecraft:overworld"));
        rejects(()->history.prepareExport(List.of(entry,entry),30,"minecraft:overworld"));rejects(()->history.prepareExport(List.of(entry),30,"invalid"));
        var removal=history.prepareRemoval(entry,30);var clear=history.prepareClear(30);var export=history.prepareExport(List.of(entry),30,"minecraft:overworld");
        rejects(()->history.clear(removal));rejects(()->history.remove(export));rejects(()->history.export(clear));
        var foreign=new SoundHistory(clock::get);rejects(()->foreign.remove(removal));rejects(()->foreign.clear(clear));rejects(()->foreign.export(export));
        var failed=new AtomicReference<Throwable>();var thread=new Thread(()->{try{history.export(export);}catch(Throwable e){failed.set(e);}});thread.start();thread.join();check(failed.get() instanceof IllegalStateException && export.current());
        clock.incrementAndGet();history.add(id,-.2,64,-17.2,30);check(!removal.current() && !history.remove(removal) && !clear.current() && history.export(export).isEmpty()); // merged group invalidates all captures
        var expiry=history.prepareClear(1);clock.addAndGet(1000000000);check(!expiry.current() && !history.clear(expiry));
        history.add(id,0,64,0,30);var old=history.prepareClear(30);history.clear();history.add(id,0,64,0,30);check(!old.current()); // same values, new revision/identity
        var keep=history.prepareRemoval(history.snapshot(30).getFirst(),30);var read=history.prepareExport(history.snapshot(30),30,"minecraft:the_nether");check(history.export(read).isPresent() && keep.current());
        history.clear();String longest="a:"+"a".repeat(158);for(int n=0;n<32;n++)history.add(longest,30000000-n,4096,-30000000,30);
        var large=history.prepareExport(history.snapshot(30),30,"a:"+"a".repeat(126));check(large.text().length()<=8192 && history.export(large).isPresent());
        var invalid=new SoundHistory.Entry("bad",Double.NaN,0,0,0,0);rejects(()->SoundHistoryView.find(List.of(invalid),"",SoundHistoryView.Order.NEWEST,null));
    }
    public static void main(String[] args)throws Exception{
        routing();definitionManagement();diagnosticsAndRemoval();historyManagement();
        var now=new AtomicLong();var history=new SoundHistory(now::get);String id="minecraft:block.chest.open";
        for(String invalid:new String[]{null,"","Minecraft:bad","bad\nid","a".repeat(161)})check(!history.add(invalid,0,64,0,8));
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,30000001})check(!history.add(id,invalid,64,0,8));
        check(!history.add(id,0,4097,0,8));check(history.snapshot(8).isEmpty());
        rejects(()->history.snapshot(0));rejects(()->history.add(id,0,0,0,31));
        for(int x=-16;x<=16;x++)for(int y=-16;y<=16;y++)for(int z=-16;z<=16;z++)for(double range:new double[]{0,.5,1,8,16,128})
            check(SoundHistory.inRange(x,y,z,0,0,0,range)==((double)x*x+(double)y*y+(double)z*z<=range*range));
        for(double range:new double[]{-1,128.1,Double.NaN,Double.POSITIVE_INFINITY})rejects(()->SoundHistory.inRange(0,0,0,0,0,0,range));
        check(!SoundHistory.inRange(0,0,0,Double.NaN,0,0,128));
        check(history.add(id,1.1,64,2.1,8));check(history.add(id,1.9,64,2.9,8));check(history.snapshot(8).size()==1 && history.snapshot(8).getFirst().count()==2);
        now.addAndGet(250000000);history.add(id,1.9,64,2.9,8);check(history.snapshot(8).size()==2);
        var immutable=history.snapshot(8);rejects(()->immutable.clear());
        history.clear();history.add(id,-.1,64,0,8);history.add(id,.1,64,0,8);check(history.snapshot(8).size()==2);
        history.clear();for(int i=0;i<2000;i++)history.add(id,0,64,0,8);check(history.snapshot(8).size()==1 && history.snapshot(8).getFirst().count()==SoundHistory.MAX_COUNT);
        history.clear();for(int i=0;i<100;i++)history.add("minecraft:sound."+i,i,64,0,30);
        var entries=history.snapshot(30);check(entries.size()==32 && entries.getFirst().id().endsWith("99") && entries.getLast().id().endsWith("68"));
        now.addAndGet(999999999);check(history.snapshot(1).size()==32);now.incrementAndGet();check(history.snapshot(1).isEmpty());
        history.add(id,0,64,0,8);now.addAndGet(2000000000);check(history.ageSeconds(history.snapshot(8).getFirst())==2);now.addAndGet(-1000000000);check(history.ageSeconds(history.snapshot(8).getFirst())==2);
        history.clear();check(history.snapshot(8).isEmpty());
        var wrapClock=new AtomicLong(Long.MAX_VALUE-100000);var wrap=new SoundHistory(wrapClock::get);wrap.add(id,0,0,0,1);wrapClock.addAndGet(1000000000);check(wrap.snapshot(1).isEmpty());
        var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{history.add(id,0,0,0,8);}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
        System.out.println("PASS "+checks+" local sound range/history policy assertions; generated combinations, not player/base detection or audio acceptance");
    }
}
