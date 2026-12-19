package dev.unknownnova.core;

import java.util.ArrayList;
import java.util.List;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Dependency-free executable contracts. No Minecraft/game evidence is implied. */
public final class CoreContracts {
    private static int checks;
    private static void check(boolean value) { checks++; if (!value) throw new AssertionError("Contract " + checks); }
    private static void rejects(Runnable task) { boolean rejected = false; try { task.run(); } catch (RuntimeException e) { rejected = true; } check(rejected); }
    private static ModuleDefinition definition(String id) { return new ModuleDefinition(id, "Kamera Größe", "Local visual tools", Category.VISUAL, List.of(Setting.flag("visible", "Sichtbar", false))); }
    private static class Probe implements ClientModule {
        final String id; int enabled, disabled, ticks; boolean failEnable, failTick, failDisable; final List<Integer> cleanup = new ArrayList<>();
        Probe(String id) { this.id = id; }
        public ModuleDefinition definition() { return CoreContracts.definition(id); }
        public void onEnable(ModuleScope scope) { enabled++; scope.own(() -> cleanup.add(1)); scope.own(() -> cleanup.add(2)); if (failEnable) throw new IllegalStateException("sensitive-message"); }
        public void onTick() { ticks++; if (failTick) throw new IllegalArgumentException("sensitive-message"); }
        public void onDisable() { disabled++; if (failDisable) throw new IllegalArgumentException("sensitive-message"); }
    }
    private static void workspaceAndPresses(){
        var tracked=new RevisionSet<String>();long revision=tracked.revision();check(tracked.add("a") && tracked.revision()>revision);revision=tracked.revision();check(!tracked.add("a") && !tracked.remove("missing") && tracked.revision()==revision);
        tracked.add("b");revision=tracked.revision();var iterator=tracked.iterator();check(iterator.hasNext() && iterator.next().equals("a"));iterator.remove();check(tracked.revision()>revision && tracked.equals(Set.of("b")));revision=tracked.revision();tracked.removeIf(v->true);check(tracked.isEmpty() && tracked.revision()>revision);rejects(()->tracked.add(null));
        var gate=new ToggleGate();check(!gate.tick("f6",false,false,true));check(gate.tick("f6",true,true,true));
        for(int i=0;i<100;i++)check(!gate.tick("f6",true,true,true));
        check(!gate.tick("f6",false,false,true));check(gate.tick("f6",false,true,true)); // A complete short press between ticks.
        check(!gate.tick("f6",true,true,false));check(!gate.tick("f6",true,true,true));check(!gate.tick("f6",false,false,true));check(gate.tick("f6",true,true,true));
        check(!gate.tick("f7",true,true,true));check(!gate.tick("f7",true,true,true));check(!gate.tick("f7",false,false,true));check(gate.tick("f7",true,true,true));
        gate.reset();check(!gate.tick("f7",true,true,true));check(!gate.tick("f7",false,false,true));check(gate.tick("f7",false,true,true));rejects(()->gate.tick(null,false,false,true));
        for(int sequence=0;sequence<4096;sequence++){
            var candidate=new ToggleGate();candidate.tick("key",false,false,true);boolean down=false;int fires=0,transitions=0;
            for(int i=0;i<12;i++){boolean next=(sequence&(1<<i))!=0;if(next && !down)transitions++;if(candidate.tick("key",next,next,true))fires++;down=next;}
            check(fires==transitions);
        }
        var a=new ModuleDefinition("zeta","Alpha","Tools",Category.VISUAL,List.of(Setting.flag("foo","Größe",false)));
        var b=new ModuleDefinition("alpha","Alpha","Tools",Category.PLAYER,List.of());var c=new ModuleDefinition("beta","Beta","Tools",Category.VISUAL,List.of());
        var source=List.of(c,a,b);var favorites=Set.of("beta");
        for(var first:ModuleRegistry.State.values())for(var second:ModuleRegistry.State.values())for(var third:ModuleRegistry.State.values())for(var filter:WorkspaceQuery.Filter.values())for(var sort:WorkspaceQuery.Sort.values())for(boolean fav:new boolean[]{true,false}){
            var states=Map.of("zeta",first,"alpha",second,"beta",third);
            var found=WorkspaceQuery.find(source,"",null,fav,favorites,states,filter,sort);
            var expected=new ArrayList<ModuleDefinition>();
            for(var d:source){var state=states.get(d.id());boolean eligible=switch(filter){case ALL->true;case ENABLED->state==ModuleRegistry.State.ENABLED;case DISABLED->state==ModuleRegistry.State.DISABLED;case FAULTED->state==ModuleRegistry.State.FAULTED;};if(eligible && (!fav || favorites.contains(d.id())))expected.add(d);}
            if(sort!=WorkspaceQuery.Sort.REGISTRY){expected.sort(Comparator.comparing((ModuleDefinition d)->sort==WorkspaceQuery.Sort.FAVORITES && !favorites.contains(d.id())).thenComparing(d->d.title().toLowerCase(Locale.ROOT)).thenComparing(ModuleDefinition::id));}
            check(found.equals(expected));rejects(()->found.clear());
        }
        var states=Map.of("zeta",ModuleRegistry.State.DISABLED,"alpha",ModuleRegistry.State.DISABLED,"beta",ModuleRegistry.State.ENABLED);
        check(WorkspaceQuery.find(source,"grosse",Category.VISUAL,false,Set.of(),states,WorkspaceQuery.Filter.ALL,WorkspaceQuery.Sort.NAME).equals(List.of(a)));
        rejects(()->WorkspaceQuery.find(source,"",null,false,Set.of(),Map.of(),WorkspaceQuery.Filter.ALL,WorkspaceQuery.Sort.NAME));
    }
    private static void resetContracts()throws Exception{
        var registry=new ModuleRegistry();var flag=Setting.flag("flag","Flag",false);var count=Setting.integer("count","Count",5,0,10);
        registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("reset-test","Reset test","Defaults only",Category.UTILITY,List.of(flag,count));}});
        flag.set(true);count.set(9);var plan=SettingsReset.prepare(registry,"reset-test");
        check(plan.current() && plan.allowed() && flag.value() && count.value()==9 && plan.differences().size()==2);
        rejects(()->plan.differences().clear());check(plan.differences().get(0).before().equals("true") && plan.differences().get(0).after().equals("false"));
        count.set(8);count.set(9);check(!plan.current() && !plan.apply() && flag.value());
        var good=SettingsReset.prepare(registry,"reset-test");check(good.apply() && !good.apply() && !flag.value() && count.value()==5 && registry.state("reset-test")==ModuleRegistry.State.DISABLED);
        check(SettingsReset.prepare(registry,"reset-test").differences().isEmpty());rejects(()->SettingsReset.prepare(registry,"missing"));
        registry.enable("reset-test");flag.set(true);var busy=SettingsReset.prepare(registry,"reset-test");check(!busy.allowed());rejects(busy::apply);check(flag.value() && registry.state("reset-test")==ModuleRegistry.State.ENABLED);registry.disable("reset-test");check(!busy.apply());
        var stale=SettingsReset.prepare(registry,"reset-test");registry.enable("reset-test");registry.disable("reset-test");check(!stale.apply());
        var threadPlan=SettingsReset.prepare(registry,"reset-test");var error=new AtomicReference<Throwable>();var worker=new Thread(()->{try{threadPlan.apply();}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException && threadPlan.current());
        var invalid=new ModuleRegistry();var accepts=new boolean[]{true};var first=Setting.flag("first","First",false);var second=new Setting<Integer>("second","Second",1,v->v==2 || accepts[0]);
        invalid.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("invalid","Invalid","Dynamic predicate fixture",Category.UTILITY,List.of(first,second));}});first.set(true);second.set(2);var strict=SettingsReset.prepare(invalid,"invalid");accepts[0]=false;rejects(strict::apply);check(first.value() && second.value()==2 && !strict.apply());
        var faulty=new ModuleRegistry();faulty.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("faulty","Faulty","Fixture",Category.UTILITY,List.of());}public void onEnable(ModuleScope scope){throw new IllegalStateException("private");}});faulty.enable("faulty");var fault=SettingsReset.prepare(faulty,"faulty");check(!fault.allowed());rejects(fault::apply);check(faulty.state("faulty")==ModuleRegistry.State.FAULTED);
    }
    public static void main(String[] args) throws Exception {
        workspaceAndPresses();resetContracts();
        var registry = new ModuleRegistry(); var first = new Probe("first"); var second = new Probe("second");
        registry.register(first); registry.register(second); rejects(() -> registry.register(new Probe("first")));
        check(registry.state("first") == ModuleRegistry.State.DISABLED); registry.tick(); check(first.ticks == 0);
        registry.enable("first"); registry.enable("first"); check(first.enabled == 1); registry.tick(); check(first.ticks == 1);
        registry.disable("first"); registry.disable("first"); check(first.disabled == 1); check(first.cleanup.equals(List.of(2, 1)));
        first.failEnable = true; registry.enable("first"); check(registry.state("first") == ModuleRegistry.State.FAULTED); check(first.cleanup.equals(List.of(2, 1, 2, 1)));
        rejects(() -> registry.enable("first")); registry.resetFault("first"); check(registry.state("first") == ModuleRegistry.State.DISABLED);
        first.failEnable = false; first.failTick = true; registry.enable("first"); registry.enable("second"); registry.tick();
        check(second.ticks == 1 && registry.state("first") == ModuleRegistry.State.FAULTED);
        check(registry.failures().size() == 2 && !registry.failures().toString().contains("sensitive-message"));
        second.failDisable = true; registry.close(); check(registry.state("second") == ModuleRegistry.State.FAULTED); check(second.cleanup.equals(List.of(2, 1)));
        registry.close(); rejects(() -> registry.enable("second")); rejects(() -> registry.register(new Probe("third")));
        var hub = new EventHub(); var scope = new ModuleScope(); var calls = new ArrayList<Integer>();
        scope.own(hub.listen(String.class, s -> { calls.add(1); throw new IllegalStateException("private-data"); }));
        scope.own(hub.listen(String.class, s -> calls.add(2)));
        check(hub.post("hello").equals(List.of("IllegalStateException"))); check(calls.equals(List.of(1, 2)));
        check(hub.post(1).isEmpty()); scope.close(); scope.close(); check(hub.post("again").isEmpty() && calls.size() == 2);
        rejects(() -> scope.own(() -> {}));
        var cleanup = new ArrayList<Integer>(); var broken = new ModuleScope(); broken.own(() -> cleanup.add(1)); broken.own(() -> { cleanup.add(2); throw new Exception("failed"); });
        try { broken.close(); throw new AssertionError(); } catch (Exception expected) { check(cleanup.equals(List.of(2, 1))); }
        var repeated = new ModuleScope(); var same = new Exception("same instance");
        var repeatedCleanup = new ArrayList<Integer>(); repeated.own(() -> repeatedCleanup.add(1));
        repeated.own(() -> { throw same; }); repeated.own(() -> { throw same; });
        try { repeated.close(); throw new AssertionError(); } catch (Exception expected) { check(expected == same && repeatedCleanup.equals(List.of(1))); }
        var flag = Setting.flag("enabled", "Enabled", false); flag.set(true); check(!flag.initialValue() && flag.value()); flag.reset(); check(!flag.value());
        var decimal = Setting.decimal("power", "Power", 1, 0, 2); rejects(() -> decimal.set(Double.NaN)); rejects(() -> decimal.set(Double.POSITIVE_INFINITY)); rejects(() -> decimal.set(3.0)); check(decimal.value() == 1);
        rejects(() -> definition("../bad")); rejects(() -> new ModuleDefinition("duplicate", "Name", "Description", Category.PLAYER, List.of(flag, flag)));
        var defs = List.of(definition("camera")); check(ModuleSearch.find(defs, "GROSSE kamera", null).size() == 1); check(ModuleSearch.find(defs, "sichtbar", Category.VISUAL).size() == 1);
        check(ModuleSearch.find(defs, "", Category.COMBAT).isEmpty()); check(ModuleSearch.find(defs, "secret-setting-value", null).isEmpty()); rejects(() -> ModuleSearch.find(defs, "x".repeat(129), null));
        var threadFailure = new AtomicReference<Throwable>(); var ownerRegistry = new ModuleRegistry();
        var thread = new Thread(() -> { try { ownerRegistry.register(new Probe("foreign-thread")); } catch (Throwable e) { threadFailure.set(e); } }); thread.start(); thread.join(); check(threadFailure.get() instanceof IllegalStateException);
        var nested = new ModuleRegistry(); nested.register(new ClientModule() { public ModuleDefinition definition() { return CoreContracts.definition("nested"); } public void onEnable(ModuleScope s) { nested.close(); } });
        nested.enable("nested"); check(nested.state("nested") == ModuleRegistry.State.FAULTED); nested.close();
        var wrongSettingThread = new AtomicReference<Throwable>();
        var thread2 = new Thread(() -> { try { flag.set(true); } catch (Throwable e) { wrongSettingThread.set(e); } }); thread2.start(); thread2.join(); check(wrongSettingThread.get() instanceof IllegalStateException);
        var defaultReadFailure=new AtomicReference<Throwable>();var defaultThread=new Thread(()->{try{flag.initialValue();}catch(Throwable error){defaultReadFailure.set(error);}});defaultThread.start();defaultThread.join();check(defaultReadFailure.get() instanceof IllegalStateException);
        var eventCleanup = new ModuleScope(); var mutationHub = new EventHub(); var dispatch = new ArrayList<Integer>();
        var later = new AutoCloseable[1];
        eventCleanup.own(mutationHub.listen(String.class, value -> { dispatch.add(1); try { later[0].close(); } catch (Exception e) { throw new IllegalStateException(e); } }));
        later[0] = eventCleanup.own(mutationHub.listen(String.class, value -> dispatch.add(2)));
        mutationHub.post("once"); check(dispatch.equals(List.of(1))); eventCleanup.close();
        var recursion = new EventHub(); recursion.listen(String.class, value -> recursion.post(value)); recursion.post("bounded"); check(recursion.post(1).isEmpty());
        var empty = new ModuleRegistry(); check(empty.definitions().isEmpty()); empty.close();
        System.out.println("PASS " + checks + " independent framework contracts; timer port tested separately; no game test");
    }
}
