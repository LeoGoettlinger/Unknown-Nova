package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.*;
import java.util.HashSet;
import java.util.concurrent.atomic.AtomicBoolean;

public final class EnvironmentContracts {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Environment contract "+checks);}
    private static void invalid(Runnable task){try{task.run();throw new AssertionError("Accepted invalid bounds");}catch(IllegalArgumentException expected){checks++;}}
    private static void watchExchange()throws Exception{
        for(int count=1;count<=32;count++){
            var entries=new java.util.ArrayList<String>();for(int i=0;i<count;i++)entries.add("Player_"+i);
            String wire=SessionExchange.watch(entries);check(SessionExchange.watch(wire).equals(entries));
            var watch=new ObservationRules.Watch();var plan=watch.prepareImport(SessionExchange.watch(wire));check(watch.members().isEmpty() && plan.current());
            check(watch.append(plan) && !watch.append(plan) && watch.inputs().equals(entries));
            try{plan.entries().clear();throw new AssertionError("Mutable watch plan");}catch(UnsupportedOperationException expected){check(true);}
            var before=watch.members();long rev=watch.revision();invalid(()->watch.prepareImport(entries));check(watch.members().equals(before) && watch.revision()==rev);
            invalid(()->new ObservationRules.Watch().append(plan));watch.clear();check(!watch.append(plan));
        }
        var id=java.util.UUID.fromString("12345678-abcd-4567-89ab-123456789abc");String wire="unknown-nova-watch\t1\nAlice\n";
        for(String bad:new String[]{null,"",wire.replace("\t1","\t2"),wire.replace("\n","\r\n"),wire.substring(0,wire.length()-1),wire+"\n",wire+"alice\n",wire.replace("Alice"," Alice"),wire.replace("Alice","é"),wire.replace("Alice","A\tB"),wire.replace("Alice","a".repeat(17)),wire.replace("Alice",id.toString().toUpperCase(java.util.Locale.ROOT)),"x".repeat(8193),"unknown-nova-sound-rules\t1\nminecraft:a\tHUD\t0\n"})invalid(()->SessionExchange.watch(bad));
        invalid(()->SessionExchange.watch(java.util.List.of()));invalid(()->SessionExchange.watch(java.util.Collections.nCopies(33,"Alice")));
        var watch=new ObservationRules.Watch();watch.add("Alice");
        var batch=watch.prepareImport(java.util.List.of("Bob",id.toString()));
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",true)));
        check(batch.current());var before=watch.members();invalid(()->watch.append(batch));check(watch.members().equals(before) && watch.history().size()==1); // Atomic late alias rejection, no Bob added.
        check(watch.inputs().equals(java.util.List.of("Alice")) && SessionExchange.watch(watch.inputs()).equals(wire));
        var other=java.util.UUID.fromString("22345678-abcd-4567-89ab-123456789abc");var plan=watch.prepareImport(java.util.List.of(other.toString(),"Bob"));
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",false)));check(plan.current() && watch.append(plan));
        var imported=watch.members().get(1);check(!imported.sampled() && !imported.present() && !imported.spectator() && imported.name().isEmpty());
        var stale=watch.prepareImport(java.util.List.of("Carol"));watch.remove("Bob");check(!watch.append(stale));
        var after=watch.prepareImport(java.util.List.of("Carol"));watch.clearSamples();check(after.current());watch.clear();check(!watch.append(after));
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{after.current();}catch(Throwable e){failure.set(e);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void observations()throws Exception{
        var scan=new ObservationRules.Amethyst();check(scan.result()==null && !scan.collecting() && scan.progress()==0);
        check(scan.step((x,y,z)->{throw new AssertionError("Disabled reader");})==0);
        for(int radius=1;radius<=16;radius++){
            int r=radius;var unique=new HashSet<String>();scan.begin(-24,40,-31,r);int total=0;
            while(scan.collecting()){
                int reads=scan.step((x,y,z)->{
                    check(Math.abs(x+24)<=r && Math.abs(y-40)<=r && Math.abs(z+31)<=r);
                    check(unique.add(x+","+y+","+z));return x==-24 && y==40 && z==-31?1:(x==-24?2:0);
                });check(reads>0 && reads<=ObservationRules.Amethyst.BUDGET);total+=reads;
            }
            var result=scan.result();int width=2*r+1;check(total==width*width*width && unique.size()==total);
            check(result.checked()==total && result.unavailable()==0 && result.matches()==width*width);
            check(result.hits().size()==Math.min(32,width*width));check(result.hits().getFirst().equals(new ObservationRules.Hit(-24,40,-31,true)));
            check(scan.centeredAt(-24,40,-31,r) && !scan.centeredAt(-24,40,-30,r));
            try{result.hits().clear();throw new AssertionError("Mutable hits");}catch(UnsupportedOperationException expected){check(true);}
            scan.clear();check(scan.result()==null && scan.progress()==0 && !scan.collecting());
        }
        scan.begin(0,0,0,2);while(scan.collecting())scan.step((x,y,z)->-1);
        check(scan.result().checked()==0 && scan.result().unavailable()==125 && scan.result().matches()==0);
        scan.begin(0,0,0,8);scan.step((x,y,z)->1);scan.begin(1,2,3,1);
        check(scan.result()==null && scan.progress()==0);scan.step((x,y,z)->0);check(scan.result().matches()==0);
        for(int r:new int[]{0,17,Integer.MAX_VALUE})invalid(()->scan.begin(0,0,0,r));
        invalid(()->scan.begin(Integer.MAX_VALUE,0,0,1));invalid(()->scan.begin(0,Integer.MIN_VALUE,0,1));
        scan.begin(0,0,0,1);invalid(()->scan.step((x,y,z)->ObservationRules.Kind.values().length+1));check(scan.progress()==0);
        for(int code=1;code<=ObservationRules.Kind.values().length;code++){
            final int value=code;scan.begin(0,64,0,1);while(scan.collecting())scan.step((x,y,z)->value);
            check(scan.result().hits().size()==27 && scan.result().hits().stream().allMatch(hit->hit.kind()==ObservationRules.Kind.values()[value-1]));
        }
        var colors=new HashSet<Integer>();
        for(var kind:ObservationRules.Kind.values()){
            check(kind.code()==kind.ordinal()+1 && colors.add(kind.color()));
            int selected=0;for(int filter=1;filter<=6;filter++)if(kind.matches(filter))selected++;
            check(kind.matches(0) && selected==1);
            check(kind.amethyst()==(kind.matches(1) || kind.matches(2) || kind.matches(3)));
            invalid(()->kind.matches(-1));invalid(()->kind.matches(7));
        }
        scan.begin(0,0,0,1);invalid(()->scan.step((x,y,z)->-2));check(scan.progress()==0);
        // All families share one nearest32 list and one budget, not 128 per family.
        scan.begin(0,0,0,3);int mixed=0;
        while(scan.collecting()){int read=scan.step((x,y,z)->Math.floorMod(x+y+z,ObservationRules.Kind.values().length)+1);check(read<=128);mixed+=read;}
        check(mixed==343 && scan.result().matches()==343 && scan.result().hits().size()==32);
        long last=-1;for(var hit:scan.result().hits()){long distance=(long)hit.x()*hit.x()+(long)hit.y()*hit.y()+(long)hit.z()*hit.z();check(distance>=last);last=distance;}
        var allKinds=java.util.Arrays.stream(ObservationRules.Kind.values()).map(kind->new ObservationRules.Hit(-30000000,64,30000000,kind)).toList();
        var lines=AmethystMarkers.lines(allKinds);check(lines.size()==ObservationRules.Kind.values().length*12);
        for(var line:lines){
            double dx=Math.abs(line.x2()-line.x1()),dy=Math.abs(line.y2()-line.y1()),dz=Math.abs(line.z2()-line.z1());
            check(dx+dy+dz==1 && (dx==1 || dy==1 || dz==1));
            check(line.x1()>=-30000000 && line.x2()<=-29999999 && line.z1()>=30000000 && line.z2()<=30000001);
        }
        check(AmethystMarkers.lines(java.util.Collections.nCopies(32,allKinds.getFirst())).size()==384);
        invalid(()->AmethystMarkers.lines(java.util.Collections.nCopies(33,allKinds.getFirst())));
        try{lines.clear();throw new AssertionError("Mutable geometry");}catch(UnsupportedOperationException expected){check(true);}
        scan.clear();scan.begin(0,0,0,16);int partial=scan.step((x,y,z)->1);check(partial==128 && scan.result()==null && scan.collecting());scan.clear();check(scan.result()==null && !scan.collecting());
        var watch=new ObservationRules.Watch();var id=new java.util.UUID(0,1);var second=new java.util.UUID(0,2);
        check(watch.add("TestPlayer") && !watch.add("testplayer"));
        watch.sample(java.util.List.of());check(watch.history().isEmpty() && watch.members().getFirst().sampled() && !watch.members().getFirst().present());
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"testplayer",false)));
        check(watch.members().getFirst().id().equals(id) && watch.members().getFirst().present() && watch.history().size()==1);
        check(!watch.add(id.toString()));
        watch.sample(java.util.List.of(new ObservationRules.Profile(second,"testplayer",true)));
        check(!watch.members().getFirst().present() && !watch.members().getFirst().spectator()); // UUID binding cannot silently follow recycled names.
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Renamed",true)));
        check(watch.members().getFirst().name().equals("Renamed") && watch.members().getFirst().spectator());
        int events=watch.history().size();watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Renamed",true)));check(watch.history().size()==events);
        for(int i=0;i<100;i++)watch.sample(i%2==0?java.util.List.of():java.util.List.of(new ObservationRules.Profile(id,"Renamed",false)));
        check(watch.history().size()==64);watch.clearSamples();check(watch.history().isEmpty() && !watch.members().getFirst().sampled() && watch.members().getFirst().id().equals(id));
        var before=watch.members();invalid(()->watch.sample(java.util.List.of(new ObservationRules.Profile(id,"One",false),new ObservationRules.Profile(id,"Two",false))));check(watch.members().equals(before));
        invalid(()->watch.add("../outside"));invalid(()->watch.add("bad name"));invalid(()->watch.add("1-1-1-1-1"));
        watch.clear();watch.add("Ambiguous");watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Ambiguous",false),new ObservationRules.Profile(second,"AMBIGUOUS",false)));
        check(watch.members().getFirst().id()==null && !watch.members().getFirst().present());
        watch.clear();watch.add("Alias");watch.add(id.toString());watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alias",false)));
        check(watch.members().size()==1 && watch.history().size()==1); // canonical UUID, not two duplicate detections
        watch.clear();for(int i=0;i<32;i++)check(watch.add("Player"+i));invalid(()->watch.add("Overflow"));check(watch.members().size()==32);
        watch.remove("Player0");check(watch.members().size()==31 && watch.history().isEmpty());watch.clear();check(watch.members().isEmpty());
        var rejected=new AtomicBoolean();Thread other=new Thread(()->{try{watch.clear();}catch(IllegalStateException expected){rejected.set(true);}});other.start();other.join();check(rejected.get());
        rejected.set(false);Thread scanThread=new Thread(()->{try{scan.clear();}catch(IllegalStateException expected){rejected.set(true);}});scanThread.start();scanThread.join();check(rejected.get());
    }
    private static void watchManagement()throws Exception{
        for(int count=1;count<=32;count++)for(int target=0;target<count;target++){
            var watch=new ObservationRules.Watch();var profiles=new java.util.ArrayList<ObservationRules.Profile>();
            for(int n=0;n<count;n++){watch.add("Player_"+n);profiles.add(new ObservationRules.Profile(new java.util.UUID(0,n+1),"Player_"+n,n%2==0));}
            watch.sample(profiles);var before=watch.members();var history=watch.history();long revision=watch.revision();
            var selected=before.get(target);var plan=watch.prepareRemoval(selected.input());check(plan.current() && plan.member().equals(selected) && plan.events().size()==1);
            try{plan.events().clear();throw new AssertionError("Mutable removal events");}catch(UnsupportedOperationException expected){check(true);}
            check(watch.remove(plan) && !watch.remove(plan) && watch.revision()==revision+1);
            check(watch.members().equals(before.stream().filter(m->m!=selected).toList()));check(watch.history().equals(history.stream().filter(e->!e.id().equals(selected.id())).toList()));
            var unchanged=watch.history();watch.remove("missing");check(watch.history().equals(unchanged));
        }
        for(int mask=0;mask<256;mask++){
            var watch=new ObservationRules.Watch();var profiles=new java.util.ArrayList<ObservationRules.Profile>();
            for(int n=0;n<4;n++){int state=mask>>(n*2)&3;if(state!=0)watch.add("Player_"+n);if(state>=2)profiles.add(new ObservationRules.Profile(new java.util.UUID(0,n+1),"Player_"+n,state==3));}
            watch.sample(profiles);for(int n=0;n<4;n++)if((mask>>(n*2)&3)==0)watch.add("Player_"+n);
            long definition=watch.revision(),sample=watch.sampleRevision(),history=watch.historyRevision();
            for(var filter:ObservationRules.Watch.Presence.values()){
                var found=watch.find("pLaYeR_",filter);var expected=watch.members().stream().filter(m->switch(filter){case ALL->true;case RECEIVED->m.sampled()&&m.present();case ABSENT->m.sampled()&&!m.present();case UNKNOWN->!m.sampled();}).toList();check(found.equals(expected));
                try{found.clear();throw new AssertionError("Mutable filtered list");}catch(UnsupportedOperationException expectedError){check(true);}
            }
            check(watch.revision()==definition && watch.sampleRevision()==sample && watch.historyRevision()==history);
        }
        var watch=new ObservationRules.Watch();var id=new java.util.UUID(0,1);watch.add("Alice");watch.add("Unknown");
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",false)));watch.add("Late");
        check(watch.find("ALICE "+id.toString().substring(20),ObservationRules.Watch.Presence.RECEIVED).size()==1);
        check(watch.find("late",ObservationRules.Watch.Presence.UNKNOWN).size()==1 && watch.find("unknown",ObservationRules.Watch.Presence.ABSENT).size()==1);
        invalid(()->watch.find(null,ObservationRules.Watch.Presence.ALL));invalid(()->watch.find("x".repeat(65),ObservationRules.Watch.Presence.ALL));invalid(()->watch.find("\n",ObservationRules.Watch.Presence.ALL));invalid(()->watch.prepareRemoval("missing"));
        watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",false)));
        var plan=watch.prepareRemoval("Alice");long stable=watch.sampleRevision();watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",false)));check(plan.current() && watch.sampleRevision()==stable);
        watch.sample(java.util.List.of());watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",false)));check(!plan.current() && !watch.remove(plan));
        var foreign=new ObservationRules.Watch();invalid(()->foreign.remove(watch.prepareRemoval("Alice")));invalid(()->watch.remove((ObservationRules.Watch.Removal)null));
        var aba=watch.prepareRemoval("Late");watch.remove("Late");watch.add("Late");check(!aba.current() && !watch.remove(aba));
        var clear=watch.prepareHistoryClear();var members=watch.members();long definition=watch.revision(),samples=watch.sampleRevision();
        try{clear.events().clear();throw new AssertionError("Mutable history capture");}catch(UnsupportedOperationException expected){check(true);}
        invalid(()->foreign.clearHistory(clear));invalid(()->watch.clearHistory((ObservationRules.Watch.HistoryClear)null));
        check(watch.clearHistory(clear) && !watch.clearHistory(clear) && watch.history().isEmpty() && watch.members().equals(members) && watch.revision()==definition && watch.sampleRevision()==samples);
        try{watch.prepareHistoryClear();throw new AssertionError("Empty history clear accepted");}catch(IllegalStateException expected){check(true);}
        watch.sample(java.util.List.of());var stale=watch.prepareHistoryClear();watch.sample(java.util.List.of(new ObservationRules.Profile(id,"Alice",true)));check(!stale.current() && !watch.clearHistory(stale));
        var addSafe=watch.prepareHistoryClear();watch.add("NewDefinition");check(addSafe.current() && watch.clearHistory(addSafe) && watch.inputs().contains("NewDefinition"));
        watch.sample(java.util.List.of());var world=watch.prepareHistoryClear();var removal=watch.prepareRemoval("Alice");watch.clear();check(!world.current() && !watch.clearHistory(world) && !removal.current() && !watch.remove(removal));
        watch.add("Thread");var threadPlan=watch.prepareRemoval("Thread");var rejected=new AtomicBoolean();var worker=new Thread(()->{try{watch.remove(threadPlan);}catch(IllegalStateException expected){rejected.set(true);}});worker.start();worker.join();check(rejected.get() && threadPlan.current());
    }
    private static void fogRanges(){
        for(double min:new double[]{-16,0})for(double max:new double[]{1024,2048,4096}){
            double[] endpoints={min,min+1d/4096,min+1d/1024,5,40,230,256,max-1d/4096,max};
            for(double a:endpoints)for(double b:endpoints){
                var range=VisualClock.fogRange(a,b,min,max);check(range.equals(VisualClock.fogRange(b,a,min,max)));
                check(range.start()>=min&&range.end()<=max&&range.end()>range.start());
                check(Float.isFinite(range.start())&&Float.isFinite(range.end())&&range.end()-range.start()>=1f/1024);
                if(Math.abs(a-b)>=1d/1024){check(range.start()==(float)Math.min(a,b));check(range.end()==(float)Math.max(a,b));}
            }
        }
        for(int alpha=0;alpha<=255;alpha++){check(VisualClock.opacity(alpha)==alpha/255f);check(VisualClock.opacity(alpha)>=0&&VisualClock.opacity(alpha)<=1);}
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,-17,4097}){invalid(()->VisualClock.fogRange(bad,0,-16,4096));invalid(()->VisualClock.fogRange(0,bad,-16,4096));}
        invalid(()->VisualClock.fogRange(0,0,1,0));invalid(()->VisualClock.fogRange(0,0,0,0));invalid(()->VisualClock.fogRange(0,0,0,1d/4096));invalid(()->VisualClock.fogRange(0,0,Double.NaN,1));invalid(()->VisualClock.fogRange(0,0,0,Double.POSITIVE_INFINITY));
        invalid(()->new VisualClock.FogRange(Float.NaN,1));invalid(()->new VisualClock.FogRange(1,1));invalid(()->new VisualClock.FogRange(2,1));invalid(()->VisualClock.opacity(-1));invalid(()->VisualClock.opacity(256));
    }
    public static void main(String[] args)throws Exception{fogRanges();
        watchExchange();watchManagement();
        observations();
        var survey=new LightSurvey();check(survey.result()==null && !survey.collecting());check(survey.step((x,y,z)->{throw new AssertionError("Unexpected read");})==0);
        for(int r=1;r<=4;r++)for(int encoded=0;encoded<256;encoded++){
            final int radius=r,value=encoded;var positions=new HashSet<String>();
            survey.begin(-12,63,-31,r);
            check(survey.centeredAt(-12,63,-31,r) && !survey.centeredAt(-11,63,-31,r));
            int reads=0;
            while(survey.collecting()){
                check(survey.result()==null);
                int step=survey.step((x,y,z)->{
                    if(x < -12-radius || x > -12+radius || z < -31-radius || z > -31+radius || y<62 || y>64 || !positions.add(x+","+y+","+z))throw new AssertionError("Duplicate/outside sample");
                    return value;
                });check(step>0 && step<=27);reads+=step;
            }
            int total=(2*r+1)*(2*r+1)*3;var result=survey.result();
            check(result.minimum().equals(new LightSurvey.Sample(-12,63,-31,value/16,value%16)) && result.maximum().equals(result.minimum()));
            check(reads==total && positions.size()==total);check(result.available()==total && result.unavailable()==0);
            check(result.block().get(value/16)==total && result.sky().get(value%16)==total);
            check(result.block().stream().mapToInt(Integer::intValue).sum()==total && result.sky().stream().mapToInt(Integer::intValue).sum()==total);
            for(int threshold=0;threshold<16;threshold++)check(result.lowBlock(threshold)==(value/16<=threshold?total:0));
            check(survey.step((x,y,z)->{throw new AssertionError("Completed survey read");})==0);
        }
        survey.begin(0,0,0,1);survey.step((x,y,z)->x==0?-1:255);var old=survey.result();check(old.unavailable()==9 && old.available()==18);
        try{old.block().set(15,0);throw new AssertionError("Mutable snapshot");}catch(UnsupportedOperationException expected){checks++;}
        check(old.minimum().equals(new LightSurvey.Sample(-1,0,0,15,15)) && old.maximum().equals(old.minimum()));
        survey.begin(0,0,0,4);while(survey.collecting())survey.step((x,y,z)->(x+4)*16+(y+1));var gradient=survey.result();check(gradient.minimum().equals(new LightSurvey.Sample(-4,0,0,0,1)) && gradient.maximum().equals(new LightSurvey.Sample(4,0,0,8,1)));
        survey.begin(0,0,0,1);survey.step((x,y,z)->-1);check(survey.result().minimum()==null && survey.result().maximum()==null && survey.result().available()==0);
        survey.begin(Integer.MAX_VALUE-4,Integer.MIN_VALUE+1,Integer.MIN_VALUE+4,4);while(survey.collecting())survey.step((x,y,z)->17);check(survey.result().minimum().equals(new LightSurvey.Sample(Integer.MAX_VALUE-4,Integer.MIN_VALUE+1,Integer.MIN_VALUE+4,1,1)));
        check(old.minimum().x()==-1 && gradient.minimum().x()==-4);invalid(()->new LightSurvey.Sample(0,0,0,16,0));
        survey.begin(8,9,10,4);check(survey.result()==null);survey.step((x,y,z)->0);survey.clear();check(!survey.collecting() && survey.result()==null);check(old.available()==18);
        for(int r:new int[]{-1,0,5,Integer.MAX_VALUE})invalid(()->survey.begin(0,0,0,r));
        invalid(()->survey.begin(Integer.MAX_VALUE,0,0,1));invalid(()->survey.begin(0,Integer.MIN_VALUE,0,1));invalid(()->old.lowBlock(-1));invalid(()->old.lowBlock(16));
        survey.begin(0,0,0,1);invalid(()->survey.step((x,y,z)->256));survey.clear();
        var rejected=new AtomicBoolean();var thread=new Thread(()->{try{survey.begin(0,0,0,1);}catch(IllegalStateException expected){rejected.set(true);}});thread.start();thread.join();check(rejected.get());
        for(long day:new long[]{-48001,-24000,-1,0,1,23999,24000,90000,Long.MAX_VALUE,Long.MIN_VALUE})for(int phase:new int[]{0,6000,12000,18000,23999}){
            long visual=VisualClock.at(day,phase);check(Math.floorMod(visual,24000)==phase);
            if(day>-100000 && day<100000)check(Math.floorDiv(visual,24000)==Math.floorDiv(day,24000));
        }
        invalid(()->VisualClock.at(0,-1));invalid(()->VisualClock.at(0,24000));
        long[] presets={0,23041,1000,6000,12610,13000,18000};
        for(long server:new long[]{Long.MIN_VALUE,-96001,-1,0,23999,24000,Long.MAX_VALUE})for(int phase:new int[]{0,1,6000,18000,23999})
            for(int mode=0;mode<=3;mode++)for(int preset=0;preset<=6;preset++)for(int absolute:new int[]{-2000000000,-24001,-1,0,2000000000}){
                long expected=mode==0?VisualClock.at(server,phase):mode==1?(preset==0?server:presets[preset]):mode==2?absolute:server;
                check(VisualClock.select(server,phase,mode,preset,absolute)==expected);
                check(VisualClock.overrides(mode,preset)==(mode!=3 && (mode!=1||preset!=0)));
            }
        for(int r=0;r<=255;r++)for(int g=0;g<=255;g++)for(int b:new int[]{0,1,127,255}){
            int rgb=VisualClock.rgb(r,g,b);check(rgb==r*65536+g*256+b);
            check(VisualClock.channel(rgb,0)==r/255f);check(VisualClock.channel(rgb,1)==g/255f);check(VisualClock.channel(rgb,2)==b/255f);
        }
        invalid(()->VisualClock.select(0,0,4,0,0));invalid(()->VisualClock.select(0,0,0,7,0));invalid(()->VisualClock.select(0,0,0,0,Integer.MIN_VALUE));invalid(()->VisualClock.select(0,0,0,0,Integer.MAX_VALUE));
        invalid(()->VisualClock.overrides(-1,0));invalid(()->VisualClock.overrides(0,-1));
        for(int bad:new int[]{-1,256,Integer.MAX_VALUE}){invalid(()->VisualClock.rgb(bad,0,0));invalid(()->VisualClock.rgb(0,bad,0));invalid(()->VisualClock.rgb(0,0,bad));}
        invalid(()->VisualClock.channel(-1,0));invalid(()->VisualClock.channel(0x1000000,0));invalid(()->VisualClock.channel(0,-1));invalid(()->VisualClock.channel(0,3));
        System.out.println("PASS "+checks+" environment clock/bounded light-grid/passive-observation assertions; generated synthetic samples, not rendered sky/spawn/source detection acceptance");
    }
}
