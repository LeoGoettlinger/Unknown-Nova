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
    private static void clickLayoutContracts(){
        for(int width:new int[]{320,360,480,640,680,800,1024,1920,32768})for(int height:new int[]{240,260,320,360,600,1080,32768}){
            var l=WorkspaceLayout.of(width,height);
            check(l.x()>=0 && l.y()>=0 && l.x()+l.width()<=width && l.y()+l.height()<=height);
            check(l.columns()>=1 && l.columns()<=3 && l.rows()>=1 && l.cardWidth()>=180);
            for(int i=0;i<l.capacity();i++){
                int x=l.cardX(i),y=l.cardY(i);
                check(x>=l.x()+14 && x+l.cardWidth()<=l.x()+l.width()-14);
                check(y>=l.gridY() && y+64<=l.y()+l.height()-55);
                if(l.inspectorWidth()>0)check(x+l.cardWidth()+8<=l.inspectorX());
                for(int j=0;j<i;j++)check(x>=l.cardX(j)+l.cardWidth() || l.cardX(j)>=x+l.cardWidth() || y>=l.cardY(j)+64 || l.cardY(j)>=y+64);
            }
            rejects(()->l.cardX(-1));rejects(()->l.cardY(l.capacity()));
        }
        rejects(()->WorkspaceLayout.of(319,240));rejects(()->WorkspaceLayout.of(320,239));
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
    private static void settingBrowserContracts()throws Exception{
        for(int count=0;count<=64;count++){
            var values=new ArrayList<Setting<?>>();for(int n=0;n<count;n++)values.add(Setting.integer("value-"+n,"Größe Wert "+n,0,0,10));
            var definition=new ModuleDefinition("browser","Browser","Metadata",Category.UTILITY,values);
            check(SettingsQuery.find(definition,"",SettingsQuery.Filter.ALL).equals(values));check(SettingsQuery.find(definition,"",SettingsQuery.Filter.CHANGED).isEmpty());
            for(int n=0;n<count;n++)if(n%2==0)((Setting<Integer>)values.get(n)).set(2);
            var changed=SettingsQuery.find(definition,"grosse WERT",SettingsQuery.Filter.CHANGED);check(changed.size()==(count+1)/2);
            for(int n=0;n<changed.size();n++)check(changed.get(n)==values.get(n*2));
            check(SettingsQuery.find(definition,"2",SettingsQuery.Filter.ALL).stream().allMatch(v->v.id().contains("2"))); // no current value index
            rejects(()->changed.clear());
            var registry=new ModuleRegistry();registry.register(new ClientModule(){public ModuleDefinition definition(){return definition;}});
            if(count>0){
                var one=SettingsReset.prepare(registry,"browser","value-0");check(one.differences().size()==1 && one.allowed());
                if(count>1)((Setting<Integer>)values.get(1)).set(9);
                check(one.apply() && !one.apply() && values.getFirst().value().equals(0));
                if(count>1)check(values.get(1).value().equals(9)); // unrelated edits survive and do not invalidate a single-value plan
                var stale=SettingsReset.prepare(registry,"browser","value-0");((Setting<Integer>)values.getFirst()).set(1);((Setting<Integer>)values.getFirst()).set(0);check(!stale.apply());
                var busy=SettingsReset.prepare(registry,"browser","value-0");registry.enable("browser");registry.disable("browser");check(!busy.apply());
            }
            rejects(()->SettingsReset.prepare(registry,"browser","missing"));rejects(()->SettingsReset.prepare(registry,"browser",null));
            rejects(()->SettingsQuery.find(definition,null,SettingsQuery.Filter.ALL));rejects(()->SettingsQuery.find(definition,"x".repeat(129),SettingsQuery.Filter.ALL));rejects(()->SettingsQuery.find(definition,"bad\nquery",SettingsQuery.Filter.ALL));rejects(()->SettingsQuery.find(definition,"",null));
        }
        var flag=Setting.flag("flag","Straße Größe",false);var scalar=Setting.integer("scalar","Scalar",5,0,10);var def=new ModuleDefinition("single","Single","Fixture",Category.UTILITY,List.of(flag,scalar));var reg=new ModuleRegistry();reg.register(new ClientModule(){public ModuleDefinition definition(){return def;}});
        flag.set(true);scalar.set(9);check(SettingsQuery.find(def,"strasse grosse",SettingsQuery.Filter.CHANGED).equals(List.of(flag)));
        check(SettingsQuery.find(def,"true",SettingsQuery.Filter.ALL).isEmpty() && SettingsQuery.find(def,"false",SettingsQuery.Filter.ALL).isEmpty());
        var one=SettingsReset.prepare(reg,"single","flag");var failure=new AtomicReference<Throwable>();var worker=new Thread(()->{try{one.apply();}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException && one.current());
        check(one.apply() && !flag.value() && scalar.value()==9 && reg.state("single")==ModuleRegistry.State.DISABLED);
        flag.set(true);reg.enable("single");var blocked=SettingsReset.prepare(reg,"single","flag");check(!blocked.allowed());rejects(blocked::apply);check(flag.value());reg.disable("single");
        var accepts=new boolean[]{true};var dynamic=new Setting<Integer>("dynamic","Dynamic",1,v->v==2 || accepts[0]);var dynamicReg=new ModuleRegistry();dynamicReg.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("dynamic","Dynamic","Predicate",Category.UTILITY,List.of(dynamic));}});dynamic.set(2);var invalid=SettingsReset.prepare(dynamicReg,"dynamic","dynamic");accepts[0]=false;rejects(invalid::apply);check(dynamic.value()==2 && !invalid.apply());
    }
    private static BindingCatalog.Entry binding(String id,String module,String title,String token,boolean bound){return new BindingCatalog.Entry(id,module,title,token,token,bound);}
    private static void bindingCatalogContracts()throws Exception{
        var model=new BindingCatalog();var a=binding("0:module.a","alpha","Kamera Größe","keyboard:f8",true);
        var b=binding("1:module.b","beta","Beta","keyboard:f8",true);var c=binding("2:module.c","gamma","Gamma","unknown",false);
        var external=binding("3:key.vanilla",null,"Vanilla Aktion","keyboard:f8",true);
        var mouse=binding("4:key.mouse",null,"Same label, other type","mouse:f8",true);
        var upper=binding("5:key.upper",null,"Case sensitive token","keyboard:F8",true);
        var source=new ArrayList<>(List.of(a,b,c,external,mouse,upper));check(model.update(source));long revision=model.revision();source.clear();check(model.entries().size()==6);
        check(!model.update(model.entries()) && model.revision()==revision);check(model.conflicts("alpha").equals(List.of(b,external)) && model.conflicts("beta").equals(List.of(a,external)) && model.conflicts("gamma").isEmpty());
        check(model.find("",BindingCatalog.Filter.ALL).equals(List.of(a,b,c)));check(model.find("",BindingCatalog.Filter.CONFLICTS).equals(List.of(a,b)));
        check(model.find("",BindingCatalog.Filter.BOUND).equals(List.of(a,b)));check(model.find("",BindingCatalog.Filter.UNBOUND).equals(List.of(c)));
        check(model.find("GROSSE kamera",BindingCatalog.Filter.ALL).equals(List.of(a)));check(model.find("alpha f8",BindingCatalog.Filter.CONFLICTS).equals(List.of(a)));
        check(model.find("Vanilla Aktion",BindingCatalog.Filter.ALL).isEmpty());check(model.find("unknown",BindingCatalog.Filter.UNBOUND).equals(List.of(c)));
        rejects(()->model.entries().clear());rejects(()->model.conflicts("alpha").clear());rejects(()->model.find("",BindingCatalog.Filter.ALL).clear());
        rejects(()->model.find(null,BindingCatalog.Filter.ALL));rejects(()->model.find("x".repeat(129),BindingCatalog.Filter.ALL));rejects(()->model.find("\n",BindingCatalog.Filter.ALL));rejects(()->model.find("",null));
        rejects(()->model.prepareUnbind("gamma"));rejects(()->model.prepareUnbind("missing"));rejects(()->model.conflicts("missing"));
        var plan=model.prepareUnbind("alpha");check(plan.current() && plan.entry().equals(a));var other=model.prepareUnbind("beta");
        var foreign=new BindingCatalog();foreign.update(model.entries());rejects(()->foreign.consume(plan));rejects(()->model.consume(null));check(plan.current());
        check(model.consume(plan) && !model.consume(plan) && !plan.current() && !other.current());check(model.entries().equals(List.of(a,b,c,external,mouse,upper))); // authorization never assigns platform keys
        var aba=model.prepareUnbind("alpha");model.update(List.of(a,c,external,mouse,upper));model.update(List.of(a,b,c,external,mouse,upper));check(!aba.current() && !model.consume(aba));
        var fresh=model.prepareUnbind("alpha");check(model.consume(fresh));
        long before=model.revision();var captured=model.entries();rejects(()->model.update(List.of(a,a)));rejects(()->model.update(List.of(a,binding("unique","alpha","Duplicate module","x",true))));rejects(()->model.update(null));
        rejects(()->model.update(Collections.nCopies(BindingCatalog.LIMIT+1,a)));check(model.revision()==before && model.entries().equals(captured));
        rejects(()->binding("",null,"Title","token",true));rejects(()->binding("id","INVALID","Title","token",true));rejects(()->binding("id",null,null,"token",true));
        var error=new AtomicReference<Throwable>();var threadPlan=model.prepareUnbind("alpha");var worker=new Thread(()->{try{model.consume(threadPlan);}catch(Throwable failure){error.set(failure);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException && threadPlan.current());
        // Exhaustive generated key/type/bound combinations; unknown assignments never conflict.
        for(int mask=0;mask<4096;mask++){
            var catalog=new BindingCatalog();var entries=new ArrayList<BindingCatalog.Entry>();
            for(int n=0;n<6;n++){int value=mask>>(n*2)&3;entries.add(binding("id"+n,n<3?"module-"+n:null,"Entry "+n,value==3?"mouse:1":"keyboard:"+(value%2),value!=2));}
            catalog.update(entries);
            for(int n=0;n<3;n++){
                var selected=entries.get(n);var expected=new ArrayList<BindingCatalog.Entry>();for(var e:entries)if(e!=selected && selected.bound() && e.bound() && selected.token().equals(e.token()))expected.add(e);
                check(catalog.conflicts(selected.moduleId()).equals(expected));
                for(var filter:BindingCatalog.Filter.values()){
                    var view=catalog.find("",filter);boolean include=switch(filter){case ALL->true;case CONFLICTS->!expected.isEmpty();case BOUND->selected.bound();case UNBOUND->!selected.bound();};check(view.contains(selected)==include);
                }
            }
        }
        var full=new BindingCatalog();var all=new ArrayList<BindingCatalog.Entry>();for(int n=0;n<BindingCatalog.LIMIT;n++)all.add(binding("id"+n,n==0?"only":null,"Title","shared",true));full.update(all);check(full.conflicts("only").size()==BindingCatalog.LIMIT-1);
    }
    public static void main(String[] args) throws Exception {
        clickLayoutContracts();workspaceAndPresses();resetContracts();settingBrowserContracts();bindingCatalogContracts();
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
