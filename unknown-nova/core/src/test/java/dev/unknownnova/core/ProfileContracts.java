package dev.unknownnova.core;

import dev.unknownnova.core.profiles.*;
import dev.unknownnova.core.features.timers.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Real disposable Linux filesystem + strict snapshot tests, no game/account/platform approval. */
public final class ProfileContracts {
    private static int checks;
    private static void check(boolean valid){checks++;if(!valid)throw new AssertionError("Profile contract "+checks);}
    @FunctionalInterface private interface Action {void run()throws Exception;}
    private static void rejects(Action action)throws Exception{try{action.run();throw new AssertionError("Accepted unsafe profile");}catch(java.io.IOException | IllegalArgumentException | IllegalStateException expected){checks++;}}
    private static final class Fixture {
        final ModuleRegistry registry=new ModuleRegistry();
        final ProgressTimerModule timers=new ProgressTimerModule();
        final Setting<Boolean> flag=Setting.flag("flag","Flag",false);
        final Setting<Integer> count=Setting.integer("count","Count",3,0,10);
        final Setting<Double> factor=Setting.decimal("factor","Factor",4,1,16);
        final Set<String> favorites=new HashSet<>();
        final ProfileManager manager;
        Fixture(Path root){
            registry.register(timers);
            registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("example","Example","Example",Category.UTILITY,List.of(flag,count,factor));}});
            manager=new ProfileManager(registry,timers,favorites,new ProfileStore(root));
        }
    }
    private static byte[] changed(byte[] source,String key,String value){var map=new HashMap<>(ProfileCodec.decode(source));map.put(key,value);return ProfileCodec.encode(map);}
    public static void main(String[] args)throws Exception{
        Path temp=Files.createTempDirectory("nova-profile-contract-");
        try{
            for(String name:List.of("default","a","raid_2","hello-world","a".repeat(32)))check(ProfileCodec.name(name).equals(name));
            for(String name:List.of("","..","../outside","a/b","a\\b","A","a b","x.nova-profile","con","nul","com1","lpt9","é","a".repeat(33)))rejects(()->ProfileCodec.name(name));
            var passive=new Fixture(temp.resolve("passive"));byte[] oldLayout=passive.manager.snapshot();
            var interval=Setting.integer("sample-ticks","Interval",20,5,100);var radius=Setting.integer("radius","Radius",4,1,8);var refresh=Setting.integer("refresh-ticks","Refresh",40,20,200);
            passive.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("staff-detector","Staff Detector","Received profiles",Category.UTILITY,List.of(interval));}});
            passive.registry.register(new ClientModule(){public ModuleDefinition definition(){return new ModuleDefinition("amethyst-scanner","Amethyst Scanner","Loaded blocks",Category.UTILITY,List.of(radius,refresh));}});
            byte[] passiveDefault=passive.manager.snapshot();rejects(()->passive.manager.apply(oldLayout));check(Arrays.equals(passiveDefault,passive.manager.snapshot()));
            var watch=new dev.unknownnova.core.features.combined.ObservationRules.Watch();watch.add("PrivateRoster");
            watch.sample(List.of(new dev.unknownnova.core.features.combined.ObservationRules.Profile(new UUID(0,7),"PrivateRoster",true)));
            check(Arrays.equals(passiveDefault,passive.manager.snapshot())); // no identity/history/scan data in profile
            interval.set(5);radius.set(8);refresh.set(200);passive.favorites.add("amethyst-scanner");byte[] wantedPassive=passive.manager.snapshot();passive.manager.save("observers",false);
            interval.reset();radius.reset();refresh.reset();passive.favorites.clear();passive.manager.load("observers");check(Arrays.equals(wantedPassive,passive.manager.snapshot()));
            for(String id:List.of("staff-detector","amethyst-scanner"))check(passive.registry.state(id)==ModuleRegistry.State.DISABLED);
            rejects(()->passive.manager.apply(changed(wantedPassive,"setting.amethyst-scanner.radius","i:9")));check(Arrays.equals(wantedPassive,passive.manager.snapshot()));
            var fixture=new Fixture(temp.resolve("profiles"));var manager=fixture.manager;
            byte[] initial=manager.snapshot();check(Arrays.equals(initial,ProfileCodec.encode(ProfileCodec.decode(initial))));
            check(!Files.exists(temp.resolve("profiles"))); // Construction/snapshot has no disk side effect.
            for(byte[] invalid:new byte[][]{new byte[]{(byte)255},new byte[65537],"{}".getBytes(),"unknown-nova-profile\t9\n".getBytes(),"unknown-nova-profile\t1\nsetting.a.b\ti:1\nsetting.a.b\ti:2\n".getBytes()})rejects(()->manager.apply(invalid));
            for(var edit:Map.of("setting.example.count","i:11","setting.example.flag","b:TRUE","setting.example.factor","d:NaN","timer.duration-c","i:0","favorite.example","b:1").entrySet()){
                rejects(()->manager.apply(changed(initial,edit.getKey(),edit.getValue())));check(Arrays.equals(initial,manager.snapshot()));
            }
            rejects(()->manager.apply(changed(initial,"setting.example.count","d:1.0")));
            rejects(()->manager.apply(changed(initial,"setting.example.factor","d:Infinity")));
            rejects(()->manager.apply(changed(initial,"setting.example.count","i:2147483648")));
            rejects(()->manager.apply(changed(initial,"module.example.enabled","b:true")));
            var missing=new HashMap<>(ProfileCodec.decode(initial));missing.remove("timer.duration-a");rejects(()->manager.apply(ProfileCodec.encode(missing)));
            var poisoned=new HashMap<>(ProfileCodec.decode(initial));poisoned.put("setting.example.flag","b:true");poisoned.put("timer.duration-c","i:360000");rejects(()->manager.apply(ProfileCodec.encode(poisoned)));check(!fixture.flag.value());
            fixture.flag.set(true);fixture.count.set(9);fixture.factor.set(8d);fixture.favorites.add("example");fixture.timers.milestones().setCompleted(2);fixture.timers.milestones().setBases(7);fixture.timers.timers().setDurationSeconds(0,77);
            var position=fixture.timers.milestones();var gesture=new ProgressMilestones.Drag(position);
            byte[] beforeDrag=manager.snapshot();check(gesture.begin(480,300,10,10));gesture.move(480,300,300,200);gesture.cancel();
            check(Arrays.equals(beforeDrag,manager.snapshot())); // unfinished gesture cannot leave persisted percent drift
            check(gesture.begin(480,300,10,10));gesture.finish(480,300,100000,100000);
            check(position.xPercent()==100 && position.yPercent()==100 && !fixture.timers.active());
            byte[] desired=manager.snapshot();manager.save("testing",false);
            check(manager.list().equals(List.of("testing")));rejects(()->manager.save("testing",false));
            fixture.flag.set(false);fixture.count.set(0);fixture.favorites.clear();fixture.timers.milestones().setBases(0);
            manager.load("testing");check(Arrays.equals(desired,manager.snapshot()));check(!fixture.timers.active() && !fixture.timers.timers().running(0));
            var restarted=new Fixture(temp.resolve("profiles"));check(!restarted.flag.value() && restarted.favorites.isEmpty());restarted.manager.load("testing");check(Arrays.equals(desired,restarted.manager.snapshot()));
            check(restarted.timers.milestones().xPercent()==100 && restarted.timers.milestones().yPercent()==100 && !restarted.timers.active());
            var precision=new Fixture(temp.resolve("precision"));var fine=precision.timers.milestones();
            fine.positionAt(480,300,134,90,true);fine.nudge(480,300,1,10);
            byte[] fineSnapshot=precision.manager.snapshot();
            check(!Files.exists(temp.resolve("precision")) && !precision.timers.active());
            check(ProfileCodec.decode(fineSnapshot).keySet().equals(ProfileCodec.decode(initial).keySet())); // same old profile schema/keys
            precision.manager.save("fine",false);
            var loadedFine=new Fixture(temp.resolve("precision"));loadedFine.manager.load("fine");
            check(Arrays.equals(fineSnapshot,loadedFine.manager.snapshot()) && !loadedFine.timers.active() && !loadedFine.timers.timers().running(0));
            fixture.registry.enable("example");rejects(()->manager.load("testing"));check(fixture.registry.state("example")==ModuleRegistry.State.ENABLED);
            manager.disableAll();check(fixture.registry.state("example")==ModuleRegistry.State.DISABLED);
            fixture.registry.enable("progress-timers");fixture.timers.start(0);byte[] running=manager.snapshot();check(Arrays.equals(running,desired));rejects(()->manager.apply(initial));check(fixture.timers.active() && fixture.timers.timers().running(0));manager.disableAll();
            manager.apply(initial);check(!fixture.timers.timers().running(0) && fixture.timers.timers().durationSeconds(0)==3600 && fixture.favorites.isEmpty());
            var faulted=new Fixture(temp.resolve("faulted"));
            faulted.registry.register(new ClientModule(){
                public ModuleDefinition definition(){return new ModuleDefinition("bad","Bad","Fault fixture",Category.UTILITY,List.of());}
                public void onEnable(ModuleScope scope){throw new IllegalStateException("Expected fixture fault");}
            });
            byte[] faultSnapshot=faulted.manager.snapshot();faulted.registry.enable("bad");rejects(()->faulted.manager.apply(faultSnapshot));
            check(faulted.registry.state("bad")==ModuleRegistry.State.FAULTED && faulted.registry.failures().size()==1);
            var store=new ProfileStore(temp.resolve("profiles"));byte[] old=store.read("testing");rejects(()->store.save("testing",new byte[]{1,2},true));check(Arrays.equals(old,store.read("testing")));
            manager.save("testing",true);check(Arrays.equals(initial,store.read("testing")));
            for(int i=0;i<31;i++)store.save("profile-"+i,initial,false);
            check(store.list().size()==32);rejects(()->store.save("extra",initial,false));store.save("testing",desired,true);check(Arrays.equals(desired,store.read("testing")));
            store.delete("profile-0");rejects(()->store.delete("profile-0"));check(store.list().size()==31);
            Files.write(temp.resolve("profiles/oversize.nova-profile"),new byte[65537]);rejects(()->store.read("oversize"));Files.delete(temp.resolve("profiles/oversize.nova-profile"));
            Path outside=temp.resolve("outside.txt");Files.writeString(outside,"unchanged");
            Files.createSymbolicLink(temp.resolve("profiles/link.nova-profile"),outside);
            rejects(()->store.read("link"));rejects(()->store.save("link",initial,true));rejects(()->store.delete("link"));check(Files.readString(outside).equals("unchanged"));Files.delete(temp.resolve("profiles/link.nova-profile"));
            Files.createSymbolicLink(temp.resolve("linked-root"),temp.resolve("profiles"));rejects(()->new ProfileStore(temp.resolve("linked-root")).read("testing"));
            Files.delete(temp.resolve("profiles/.writer-lock"));Files.createSymbolicLink(temp.resolve("profiles/.writer-lock"),outside);
            rejects(()->store.save("testing",initial,true));check(Files.readString(outside).equals("unchanged"));
            Files.delete(temp.resolve("profiles/.writer-lock"));Files.createDirectory(temp.resolve("profiles/.writer-lock"));
            rejects(()->store.save("testing",initial,true));Files.delete(temp.resolve("profiles/.writer-lock"));Files.createFile(temp.resolve("profiles/.writer-lock"));
            try(var lockChannel=FileChannel.open(temp.resolve("profiles/.writer-lock"),StandardOpenOption.WRITE);var lock=lockChannel.lock()){
                rejects(()->store.save("testing",initial,true));rejects(()->store.delete("testing"));check(Arrays.equals(desired,store.read("testing")));
            }
            var failure=new AtomicReference<Throwable>();var thread=new Thread(()->{try{manager.apply(initial);}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException);
            try(var stream=Files.list(temp.resolve("profiles"))){check(stream.noneMatch(path->path.toString().endsWith(".tmp")));}
            check(manager.list().size()==31);
        }finally{
            // Only this test's own temporary directory, no FOLLOW_LINKS or user profile tree.
            try(var paths=Files.walk(temp)){for(Path path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}
        }
        System.out.println("PASS "+checks+" local profile validation/filesystem contracts; not game/native-platform/release acceptance");
    }
}
