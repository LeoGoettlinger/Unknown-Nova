package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.ViewRules;
import dev.unknownnova.core.features.combined.ZoomTransition;
import dev.unknownnova.core.features.combined.HudRules;
import dev.unknownnova.core.features.combined.HudPlacement;
import dev.unknownnova.core.features.combined.UtilityHudPreview;
import dev.unknownnova.core.features.combined.HudLayoutTools;
import dev.unknownnova.core.features.combined.WaypointBook;
import dev.unknownnova.core.features.combined.WaypointExchange;
import dev.unknownnova.core.features.combined.WaypointDerivations;
import dev.unknownnova.core.features.combined.WaypointGeometry;
import dev.unknownnova.core.features.combined.WaypointSetAnalysis;
import java.util.Locale;
import java.util.List;
import dev.unknownnova.core.features.combined.HudAlignment;

public final class ViewContracts {
    private static int checks;
    private static void check(boolean valid){checks++;if(!valid)throw new AssertionError("View contract "+checks);}
    private static void invalid(double factor){try{ViewRules.zoom(90,true,factor);throw new AssertionError("Accepted factor");}catch(IllegalArgumentException expected){checks++;}}
    private static void bad(Runnable operation){try{operation.run();throw new AssertionError("Accepted invalid waypoint");}catch(IllegalArgumentException expected){checks++;}}
    private static void effectSelectors(){
        for(int mask=0;mask<64;mask++)for(int surface=0;surface<6;surface++)for(int context=0;context<32;context++){
            boolean active=(context&1)!=0,world=(context&2)!=0,player=(context&4)!=0,own=(context&8)!=0,original=(context&16)!=0;
            check(ViewRules.suppressEffect(active,world,player,own,mask,surface,original)==(context==31 && (mask&(1<<surface))!=0));
        }
        bad(()->ViewRules.suppressEffect(false,false,false,false,64,0,false));bad(()->ViewRules.suppressEffect(false,false,false,false,-1,0,false));bad(()->ViewRules.suppressEffect(false,false,false,false,0,-1,false));bad(()->ViewRules.suppressEffect(false,false,false,false,0,6,false));
    }
    private static void overlaySelectors(){
        for(int mask=0;mask<64;mask++)for(int surface=0;surface<6;surface++)for(int ctx=0;ctx<32;ctx++){
            boolean active=(ctx&1)!=0,world=(ctx&2)!=0,player=(ctx&4)!=0,first=(ctx&8)!=0,own=(ctx&16)!=0;
            check(ViewRules.suppressOverlay(active,world,player,first,own,mask,surface)==(ctx==31 && (mask&(1<<surface))!=0));
        }
        for(String prefix:List.of("minecraft:textures/","minecraft:")){
            String suffix=prefix.endsWith("textures/")?".png":"";
            check(ViewRules.comfortTexture(prefix+"misc/pumpkinblur"+suffix)==4);
            check(ViewRules.comfortTexture(prefix+"misc/powder_snow_outline"+suffix)==5);
        }
        for(String unrelated:List.of("minecraft:textures/misc/vignette.png","minecraft:misc/spyglass_scope","other:misc/pumpkinblur","minecraft:misc/pumpkinblur_fake","minecraft:textures/misc/pumpkinblur.png/more",""))check(ViewRules.comfortTexture(unrelated)==-1);
        check(ViewRules.comfortTexture(null)==-1);
        bad(()->ViewRules.suppressOverlay(true,true,true,true,true,64,0));bad(()->ViewRules.suppressOverlay(true,true,true,true,true,-1,0));bad(()->ViewRules.suppressOverlay(true,true,true,true,true,0,-1));bad(()->ViewRules.suppressOverlay(true,true,true,true,true,0,6));
    }
    private static void waypointSetAnalysis(){
        String dim="minecraft:overworld";var empty=new WaypointSetAnalysis.Snapshot(List.of(),dim);
        check(empty.census().isEmpty() && empty.bounds().isEmpty() && empty.centroid().isEmpty() && empty.pair(false).isEmpty() && empty.polyline().legs()==0);
        for(var kind:WaypointSetAnalysis.Kind.values())check(!empty.lines(kind).isEmpty());
        var a=new WaypointBook.Point(4,"A",dim,-3,-2,-1);var b=new WaypointBook.Point(2,"B",dim,3,6,7);var c=new WaypointBook.Point(3,"C",dim,-3,-2,-1);var foreign=new WaypointBook.Point(1,"Other","nova:other",30000000,30000000,30000000);
        var input=new java.util.ArrayList<>(List.of(a,foreign,b,c));var set=new WaypointSetAnalysis.Snapshot(input,dim);input.clear();
        check(set.all().size()==4 && set.points().equals(List.of(a,b,c)) && set.census().get(dim)==3 && set.census().get("nova:other")==1);
        var bounds=set.bounds().orElseThrow();check(bounds.minX()==-3 && bounds.maxZ()==7 && bounds.x()==7 && bounds.y()==9 && bounds.z()==9 && bounds.volume().intValueExact()==567);
        var center=set.centroid().orElseThrow();check(center.x()==-1 && Math.abs(center.y()-2d/3)<1e-12 && Math.abs(center.z()-5d/3)<1e-12 && center.rms()>0 && center.maximumRadius()>=center.rms());
        var nearest=set.pair(false).orElseThrow();check(nearest.a().id()==3 && nearest.b().id()==4 && nearest.squared()==0);
        var farthest=set.pair(true).orElseThrow();check(farthest.a().id()==2 && farthest.b().id()==3 && farthest.squared()==164 && Math.abs(farthest.direct()-Math.sqrt(164))<1e-12);
        var path=set.polyline();check(path.legs()==2 && path.ascent()==8 && path.descent()==8 && path.closingDistance()==0 && Math.abs(path.direct()-2*Math.sqrt(164))<1e-12);
        var one=new WaypointSetAnalysis.Snapshot(List.of(a),dim);check(one.bounds().orElseThrow().volume().intValueExact()==1 && one.centroid().orElseThrow().rms()==0 && one.pair(true).isEmpty() && one.polyline().legs()==0);
        var duplicates=new WaypointSetAnalysis.Snapshot(List.of(a,c),dim);check(duplicates.polyline().zeroLegs()==1 && duplicates.centroid().orElseThrow().maximumRadius()==0);
        var low=new WaypointBook.Point(10,"Low",dim,-30000000,-30000000,-30000000);var high=new WaypointBook.Point(11,"High",dim,30000000,30000000,30000000);
        var huge=new WaypointSetAnalysis.Snapshot(List.of(low,high),dim);check(huge.bounds().orElseThrow().volume().equals(java.math.BigInteger.valueOf(60000001).pow(3)) && huge.pair(true).orElseThrow().squared()==10800000000000000L && huge.centroid().orElseThrow().x()==0);
        bad(()->new WaypointSetAnalysis.Snapshot(null,dim));bad(()->new WaypointSetAnalysis.Snapshot(List.of(a,a),dim));bad(()->new WaypointSetAnalysis.Snapshot(java.util.Arrays.asList(a,null),dim));bad(()->new WaypointSetAnalysis.Snapshot(java.util.Collections.nCopies(65,a),dim));bad(()->new WaypointSetAnalysis.Snapshot(List.of(),"bad dimension"));bad(()->set.lines(null));
        try{set.all().clear();throw new AssertionError("mutable snapshot");}catch(UnsupportedOperationException expected){checks++;}
        try{set.census().clear();throw new AssertionError("mutable census");}catch(UnsupportedOperationException expected){checks++;}
        for(var kind:WaypointSetAnalysis.Kind.values()){var rows=set.lines(kind);check(rows.stream().anyMatch(line->line.contains("#4:")) && rows.stream().anyMatch(line->line.contains("kein Export")));try{rows.clear();throw new AssertionError("mutable review");}catch(UnsupportedOperationException expected){checks++;}}
        var book=new WaypointBook();book.add("Original",dim,0,0,0);var frozen=new WaypointSetAnalysis.Snapshot(book.points(),dim);var captured=frozen.lines(WaypointSetAnalysis.Kind.CENSUS);book.clear();check(frozen.all().size()==1 && frozen.lines(WaypointSetAnalysis.Kind.CENSUS).equals(captured));
        var random=new java.util.Random(370064);
        for(int trial=0;trial<500;trial++){
            var points=new java.util.ArrayList<WaypointBook.Point>();int n=2+random.nextInt(63);
            for(int i=0;i<n;i++)points.add(new WaypointBook.Point(i+1,"Point "+i,dim,random.nextInt(60000001)-30000000,random.nextInt(60000001)-30000000,random.nextInt(60000001)-30000000));
            var snapshot=new WaypointSetAnalysis.Snapshot(points,dim);var box=snapshot.bounds().orElseThrow();var mean=snapshot.centroid().orElseThrow();
            check(mean.x()>=box.minX() && mean.x()<=box.maxX() && mean.y()>=box.minY() && mean.y()<=box.maxY() && mean.z()>=box.minZ() && mean.z()<=box.maxZ() && mean.maximumRadius()+1e-6>=mean.rms());
            long minimum=Long.MAX_VALUE,maximum=0;double direct=0,horizontal=0;long rise=0,fall=0;
            for(int i=0;i<n;i++){
                var first=points.get(i);check(first.x()>=box.minX() && first.x()<=box.maxX() && first.y()>=box.minY() && first.y()<=box.maxY() && first.z()>=box.minZ() && first.z()<=box.maxZ());
                for(int j=i+1;j<n;j++){
                    var second=points.get(j);var dx=java.math.BigInteger.valueOf((long)second.x()-first.x());var dy=java.math.BigInteger.valueOf((long)second.y()-first.y());var dz=java.math.BigInteger.valueOf((long)second.z()-first.z());long exact=dx.pow(2).add(dy.pow(2)).add(dz.pow(2)).longValueExact();minimum=Math.min(minimum,exact);maximum=Math.max(maximum,exact);
                }
                if(i>0){var previous=points.get(i-1);var m=WaypointGeometry.measure(previous,first);direct+=m.direct();horizontal+=m.horizontal();long delta=(long)first.y()-previous.y();rise+=Math.max(0,delta);fall+=Math.max(0,-delta);}
            }
            check(snapshot.pair(false).orElseThrow().squared()==minimum && snapshot.pair(true).orElseThrow().squared()==maximum);
            var route=snapshot.polyline();check(route.legs()==n-1 && route.direct()==direct && route.horizontal()==horizontal && route.ascent()==rise && route.descent()==fall);
            java.util.Collections.reverse(points);var reversed=new WaypointSetAnalysis.Snapshot(points,dim);check(reversed.pair(false).equals(snapshot.pair(false)) && reversed.pair(true).equals(snapshot.pair(true)) && reversed.polyline().ascent()==fall && reversed.polyline().descent()==rise);
        }
        var full=new java.util.ArrayList<WaypointBook.Point>();for(int i=0;i<64;i++)full.add(new WaypointBook.Point(i+1,"Full "+i,dim,i%2==0?-30000000:30000000,i%2==0?-30000000:30000000,0));
        var maximumSet=new WaypointSetAnalysis.Snapshot(full,dim);check(maximumSet.polyline().legs()==63 && maximumSet.polyline().ascent()==1920000000L && maximumSet.polyline().descent()==1860000000L && maximumSet.pair(false).orElseThrow().a().id()==1 && maximumSet.pair(false).orElseThrow().b().id()==3);
    }
    private static void passiveDisplayOptions(){
        for(int limit=0;limit<=100;limit++)for(int maximum:new int[]{1,20,40,1024})for(int health=0;health<=maximum;health++)
            check(HudRules.healthWarning(health,maximum,limit)==(limit>0 && (long)health*100<=(long)maximum*limit));
        for(double invalid:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,-1}){
            check(!HudRules.healthWarning(invalid,20,100));check(!HudRules.healthWarning(10,invalid,100));check(!HudRules.proximityWarning(invalid,128));check(HudRules.attackCooldown(invalid).equals("Angriffsladung: unbekannt"));
        }
        check(!HudRules.healthWarning(0,0,100));check(!HudRules.healthWarning(21,20,100));bad(()->HudRules.healthWarning(1,20,-1));bad(()->HudRules.healthWarning(1,20,101));
        for(int category=0;category<3;category++)for(int filter=0;filter<4;filter++)check(HudRules.acceptEffect(category,filter)==(filter==0 || new int[]{-1,1,0,2}[filter]==category));
        for(int invalid:new int[]{-1,4,Integer.MAX_VALUE}){bad(()->HudRules.acceptEffect(0,invalid));bad(()->HudRules.effectFilter(invalid));}
        bad(()->HudRules.acceptEffect(-1,0));bad(()->HudRules.acceptEffect(3,0));check(HudRules.effectFilter(3).equals("Effektfilter: neutral"));
        for(int i=0;i<=100;i++)check(HudRules.attackCooldown(i/100d).equals("Angriffsladung: "+(int)Math.floor((i/100d)*100)+" % (lokal)"));
        check(HudRules.attackCooldown(1.01).equals("Angriffsladung: unbekannt"));
        for(int blocks=0;blocks<=128;blocks++)for(double distance:new double[]{0,0.25,(double)blocks*blocks,Math.nextUp((double)blocks*blocks),16384,Double.MAX_VALUE})
            check(HudRules.proximityWarning(distance,blocks)==(blocks>0 && Math.sqrt(distance)<=blocks && distance<=(double)blocks*blocks));
        bad(()->HudRules.proximityWarning(0,-1));bad(()->HudRules.proximityWarning(0,129));
        for(int value:new int[]{Integer.MIN_VALUE,-1025,-1024,-17,-16,-15,-1,0,1,15,16,17,1024,Integer.MAX_VALUE}){
            var a=ViewRules.chunkAddress(value,value,value);int q=Math.floorDiv(value,16),r=Math.floorMod(value,16);
            check(a.chunkX()==q && a.sectionY()==q && a.chunkZ()==q && a.localX()==r && a.localY()==r && a.localZ()==r);
            check((long)q*16+r==value && r>=0 && r<16);
        }
        check(ViewRules.chunkLines(-1,-17,16).equals(List.of("Chunk XZ -1 / 1 · Abschnitt Y -2","Chunk-intern XYZ 15 / 15 / 0")));
        var random=new java.util.Random(96174);for(int i=0;i<10000;i++){
            int x=random.nextInt(),y=random.nextInt(),z=random.nextInt();var a=ViewRules.chunkAddress(x,y,z);
            check((long)a.chunkX()*16+a.localX()==x && (long)a.sectionY()*16+a.localY()==y && (long)a.chunkZ()*16+a.localZ()==z);
            check(a.localX()>=0 && a.localX()<16 && a.localY()>=0 && a.localY()<16 && a.localZ()>=0 && a.localZ()<16);
        }
    }
    private static void diagnosticPolicies(){
        for(int mask=0;mask<32;mask++)for(double distance:new double[]{-1,0,4,9,10,Double.NaN,Double.POSITIVE_INFINITY}){
            boolean screen=(mask&1)!=0,focus=(mask&2)!=0,pause=(mask&4)!=0,alive=(mask&8)!=0,spectator=(mask&16)!=0;
            check(ViewRules.targetContext(screen,focus,pause,alive,spectator,distance,3)==(!screen && focus && !pause && alive && !spectator && distance>=0 && distance<=9));
        }
        check(!ViewRules.targetContext(false,true,false,true,false,1,Double.NaN));check(!ViewRules.targetContext(false,true,false,true,false,1,0));
        check(ViewRules.target("minecraft:gold_block",-1,64,3).equals(List.of("Zielblock: minecraft:gold_block","Block XYZ -1 / 64 / 3")));
        bad(()->ViewRules.target("not an id",0,0,0));bad(()->ViewRules.target("minecraft:stone\n",0,0,0));
        check(ViewRules.extremum("Minimum",null).equals("Minimum: keine verfügbaren Werte"));check(ViewRules.extremum("Maximum",new dev.unknownnova.core.features.combined.LightSurvey.Sample(-4,2,3,15,0)).equals("Maximum 15 bei -4 / 2 / 3"));bad(()->ViewRules.extremum(null,null));
        for(int food=-1;food<=21;food++)for(int threshold=0;threshold<=20;threshold++)check(HudRules.foodWarning(food,threshold)==(food>=0 && food<=20 && threshold>0 && food<=threshold));
        bad(()->HudRules.foodWarning(4,-1));bad(()->HudRules.foodWarning(4,21));
        for(int max:new int[]{0,1,300,Integer.MAX_VALUE})for(int air:new int[]{Integer.MIN_VALUE,-1,0,1,150,300,Integer.MAX_VALUE})for(int fire:new int[]{Integer.MIN_VALUE,-20,0,1,100,Integer.MAX_VALUE}){
            var lines=HudRules.survival(air,max,fire);check(lines.size()==2 && lines.get(1).equals("Feuer: "+Math.max(0,fire)+" Ticks (lokal)"));
            check(lines.get(0).equals(max<=0?"Luft: nicht verfügbar":"Luft: "+Math.max(0,Math.min(air,max))+" / "+max+" Ticks"));
        }
    }
    private static void zoomUnion(){
        var z=new dev.unknownnova.core.features.combined.ZoomDynamics();
        check(z.sample(1,true,true,90,6,true,1,2,0)<1);
        check(z.sample(1,true,true,90,6,true,1,2,200_000_000)==1d/6);
        check(z.scroll(1,1,2,2,200_000_000));check(z.sample(1,true,true,90,6,true,1,2,200_000_000)==1d/7.5);
        check(!z.scroll(1,0,2,2,200_000_000));
        double exit=z.sample(1,false,true,90,6,true,1,2,300_000_000);check(exit>1d/7.5 && exit<1 && z.tail());
        check(z.sample(1,false,true,90,6,true,1,2,500_000_000)==1 && !z.tail());
        check(z.sample(1,true,true,90,6,false,1,2,500_000_000)==1d/6);
        check(z.sample(1,true,false,90,6,true,1,2,600_000_000)==1 && !z.tail() && !z.held());
        check(z.sample(2,true,true,90,30,true,1,2,0)==1);
        check(z.sample(2,true,true,90,30,true,1,2,60_000_000)==75d/90);
        check(z.scroll(1,1,2,2,60_000_000));
        check(z.sample(2,true,true,90,30,true,1,2,60_000_000)==75d/90);
        check(z.sample(2,true,true,90,30,true,1,2,107_000_000)==63.25/90);
        double before=z.sample(2,false,true,90,30,true,1,2,107_000_000);check(before==63.25/90);
        double repressed=z.sample(2,true,true,90,30,true,1,2,120_000_000);check(repressed>=before && repressed<1);
        check(z.sample(2,true,true,90,30,true,1,2,500_000_000)==30d/90);
        check(z.sample(2,false,true,90,30,true,1,2,500_000_000)==30d/90);
        check(z.sample(2,false,true,90,30,true,1,2,1_000_000_000)==1 && !z.tail());
        for(int curve=0;curve<7;curve++){
            double previous=0;
            for(int step=0;step<=100;step++){
                double x=step/100d,v=dev.unknownnova.core.features.combined.ZoomDynamics.ease(curve,x);
                double expected=switch(curve){case 0->x;case 1->x*x;case 2->2*x-x*x;case 3->3*x*x-2*x*x*x;case 4->step==0?0:Math.pow(2,10*x-10);case 5->step==100?1:1-Math.pow(2,-10*x);default->1;};
                check(Math.abs(v-expected)<1e-12 && v>=previous && v>=0 && v<=1);previous=v;
            }
            z.reset();z.sample(2,true,true,90,30,true,curve,2,0);
            check(z.sample(2,true,true,90,30,true,curve,2,120_000_000)==30d/90);
            check(z.sample(2,true,true,90,30,true,curve,2,60_000_000)==30d/90); // backwards clock
            check(z.scroll(-1000,1,8,0,200_000_000));check(z.sample(2,true,true,90,30,true,curve,2,200_000_000)==179d/90);
            check(z.scroll(1000,1,8,0,200_000_000));check(z.sample(2,true,true,90,30,true,curve,2,200_000_000)==1d/90);
            check(z.sample(2,false,false,90,30,true,curve,2,200_000_000)==1 && !z.tail());
        }
        z.reset();z.sample(2,true,true,90,30,true,1,0,0);
        check(z.scroll(.25,1,2,0,0));check(z.sample(2,true,true,90,30,true,1,0,0)==30d/90); // +0.5 ties to even0
        check(z.scroll(-.25,1,2,0,0));check(z.sample(2,true,true,90,30,true,1,0,0)==30d/90); // -0.5 ties to even0
        check(z.scroll(1.25,1,2,0,0));check(z.sample(2,true,true,90,30,true,1,0,0)==28d/90); // 2.5 ties to even2
        for(double sensitivity:new double[]{0,.1,.5,1})for(double scale:new double[]{1,2,4,16,1000000}){
            double ratio=dev.unknownnova.core.features.combined.ZoomDynamics.mouseScale(sensitivity,scale);
            double source=Math.pow((sensitivity/Math.max(scale*.5,1)*.6+.2)/(sensitivity*.6+.2),3);
            check(ratio==source && ratio>0 && ratio<=1);
        }
        z.reset();z.sample(1,true,true,90,1000000,false,1,2,Long.MIN_VALUE);check(z.scroll(Double.MAX_VALUE,100,2,2,0));check(z.sample(1,true,true,90,1000000,true,1,2,Long.MAX_VALUE)==.000001);
        bad(()->z.sample(0,true,true,90,6,true,1,2,0));bad(()->z.sample(1,true,true,Double.NaN,6,true,1,2,0));bad(()->z.sample(1,true,true,90,Double.POSITIVE_INFINITY,true,1,2,0));bad(()->z.scroll(1,1,2,Double.NaN,0));
        bad(()->dev.unknownnova.core.features.combined.ZoomDynamics.ease(7,.5));bad(()->dev.unknownnova.core.features.combined.ZoomDynamics.mouseScale(.5,0));
    }
    private static void gameplayDisplays(){
        var clock=new java.util.concurrent.atomic.AtomicLong();var zoom=new ZoomTransition(clock::get);
        check(zoom.sample(true,4,200)==1);clock.set(100_000_000);check(zoom.sample(true,4,200)==2.5);check(zoom.sample(true,4,200)==2.5);
        clock.set(50_000_000);check(zoom.sample(true,4,200)==2.5);clock.set(200_000_000);check(zoom.sample(true,4,200)==4);
        check(zoom.sample(false,4,200)==1 && zoom.sample(true,4,200)==1);clock.addAndGet(100_000_000);double before=zoom.sample(true,4,200);check(before==2.5 && zoom.sample(true,8,200)==before);clock.addAndGet(200_000_000);check(zoom.sample(true,8,200)==8);
        check(zoom.sample(true,4,0)==4);zoom.reset();check(zoom.sample(true,4,0)==4);check(zoom.sample(false,4,0)==1);
        for(double factor:new double[]{1,2,4,16})for(int millis:new int[]{0,1,50,1000}){
            zoom.reset();clock.set(0);double previous=1;
            for(int step=0;step<=100;step++){clock.set(millis*1_000_000L*step/100);double value=zoom.sample(true,factor,millis);check(value>=previous && value<=factor && value>=1);previous=value;}
            check(previous==factor && zoom.sample(false,factor,millis)==1);
        }
        for(double factor:new double[]{Double.NaN,Double.POSITIVE_INFINITY,0,17})bad(()->zoom.sample(true,factor,100));bad(()->zoom.sample(true,4,-1));bad(()->zoom.sample(true,4,1001));
        clock.set(Long.MIN_VALUE);zoom.reset();zoom.sample(true,16,1000);clock.set(Long.MAX_VALUE);check(zoom.sample(true,16,1000)==16);
        for(int max:new int[]{1,10,101,1000,Integer.MAX_VALUE})for(int threshold:new int[]{0,1,10,50,100})for(int step=0;step<=100;step++){
            int damage=(int)((long)max*step/100);String line=HudRules.equipment("Kopf",damage,max,threshold);long remaining=max-(long)damage;
            check(line.startsWith("! ")==(threshold>0 && remaining*100<=(long)max*threshold));check(line.contains(HudRules.durability(damage,max)+" %"));
        }
        check(!HudRules.equipment("Kopf",89,101,10).startsWith("! "));check(HudRules.equipment("Kopf",91,101,10).startsWith("! "));check(HudRules.equipment("Kopf",-1,10,10).isEmpty());check(HudRules.equipment("Kopf",10,0,10).isEmpty());
        bad(()->HudRules.equipment("Kopf",0,10,101));bad(()->HudRules.equipment("bad\n",0,10,10));
        for(boolean urgency:new boolean[]{false,true})for(int ticksA:new int[]{0,20,100})for(int ticksB:new int[]{0,20,100})for(double distanceA:new double[]{0,4,100})for(double distanceB:new double[]{0,4,100}){
            int forward=HudRules.compareTnt(ticksA,distanceA,1,ticksB,distanceB,2,urgency),back=HudRules.compareTnt(ticksB,distanceB,2,ticksA,distanceA,1,urgency);
            check(Integer.signum(forward)==-Integer.signum(back));int expected=urgency && ticksA!=ticksB?Integer.compare(ticksA,ticksB):distanceA!=distanceB?Double.compare(distanceA,distanceB):-1;check(Integer.signum(forward)==Integer.signum(expected));
        }
        for(int threshold:new int[]{0,1,40,2000})for(int ticks=0;ticks<2100;ticks++)check(HudRules.fuseLine(ticks,threshold).startsWith("! BALD")==(threshold>0 && ticks<=threshold));
        bad(()->HudRules.compareTnt(-1,0,0,0,0,0,true));bad(()->HudRules.compareTnt(0,Double.NaN,0,0,0,0,true));bad(()->HudRules.fuseLine(1,2001));
    }
    private static void navigation()throws Exception{
        var book=new WaypointBook();check(book.points().isEmpty() && book.selected().isEmpty());
        for(String name:new String[]{null,""," ","bad\nname","\rname","§color","<tag>","a".repeat(33),"a\u202eb"})bad(()->book.add(name,"minecraft:overworld",0,64,0));
        for(String dim:new String[]{"Overworld","minecraft:","a:b c","a:b\n","x".repeat(129)})bad(()->book.add("Name",dim,0,0,0));
        bad(()->book.add("TooFar","minecraft:overworld",Integer.MIN_VALUE,0,0));
        bad(()->book.add("TooFar","minecraft:overworld",0,30000001,0));
        var home=book.add(" Höhle 1 ","minecraft:overworld",-12,64,-31);check(home.name().equals("Höhle 1"));
        var nether=book.add("Höhle 1","minecraft:the_nether",2,70,3);
        bad(()->book.add("HÖHLE 1","minecraft:overworld",99,1,99));
        book.select(home.id());check(book.selected().orElseThrow().equals(home));
        var snapshot=book.points();try{snapshot.clear();throw new AssertionError("Mutable book snapshot");}catch(UnsupportedOperationException expected){checks++;}
        long revision=book.revision();book.rename(home.id(),"Lager");check(!book.remove(home.id(),revision));
        check(book.selected().orElseThrow().name().equals("Lager") && snapshot.getFirst().name().equals("Höhle 1"));
        book.select(nether.id());bad(()->book.rename(nether.id(),"bad/name"));
        check(book.filter("LAGER","minecraft:overworld").size()==1 && book.filter("","minecraft:the_nether").size()==1 && book.filter("-12",null).size()==1);
        bad(()->book.filter("x".repeat(65),null));bad(()->book.select(999));
        check(book.remove(nether.id(),book.revision()) && book.selected().isEmpty());
        book.unselect();long oldId=home.id();book.clear();check(book.points().isEmpty() && book.selected().isEmpty());
        var after=book.add("New session","minecraft:overworld",0,0,0);check(after.id()>oldId);
        for(int i=1;i<64;i++)book.add("Point "+i,"minecraft:overworld",i,0,i);
        bad(()->book.add("overflow","minecraft:overworld",0,0,0));check(book.points().size()==64);
        var failed=new java.util.concurrent.atomic.AtomicReference<Throwable>();var thread=new Thread(()->{try{book.points();}catch(Throwable error){failed.set(error);}});thread.start();thread.join();check(failed.get() instanceof IllegalStateException);
        var east=new WaypointBook.Point(1,"East","minecraft:overworld",10,67,0);
        var route=WaypointBook.route(east,"minecraft:overworld",.5,64,.5,0);
        check(route.horizontal()==10 && route.vertical()==3 && Math.abs(route.direct()-Math.sqrt(109))<1e-9);
        check(route.bearing()==-90 && route.turn()==-90 && WaypointBook.routeText(route).endsWith("90° links"));
        check(WaypointBook.route(east,"minecraft:overworld",.5,64,.5,-90).turn()==0);
        check(WaypointBook.routeText(WaypointBook.route(east,"minecraft:overworld",10.5,64,.5,123)).endsWith("XZ erreicht"));
        bad(()->WaypointBook.route(east,"minecraft:the_nether",0,0,0,0));bad(()->WaypointBook.route(east,"minecraft:overworld",Double.NaN,0,0,0));
        bad(()->WaypointBook.route(east,"minecraft:overworld",0,0,0,Double.POSITIVE_INFINITY));
        for(int yaw=-720;yaw<=720;yaw++){
            var r=WaypointBook.route(east,"minecraft:overworld",.5,64,.5,yaw);check(r.turn()>=-180 && r.turn()<180);check(Double.isFinite(r.direct()));
        }
        check(WaypointBook.clipboard(east).equals("minecraft:overworld 10 67 0 · East"));
    }
    private static void waypointManagement()throws Exception{
        for(int count=1;count<=64;count++){
            var book=new WaypointBook();
            for(int i=0;i<count;i++)book.add("Point "+(count-i),i%3==0?"minecraft:the_nether":"minecraft:overworld",i-32,i%7,-i);
            var snapshot=book.points();long rev=book.revision();var origin=new WaypointBook.Origin("minecraft:overworld",.5,0,.5);
            check(book.view("",null,WaypointBook.Order.CREATED,null).equals(snapshot));
            var names=book.view("",null,WaypointBook.Order.NAME,null);for(int i=1;i<names.size();i++)check(String.CASE_INSENSITIVE_ORDER.compare(names.get(i-1).name(),names.get(i).name())<=0);
            var nearest=book.view("",null,WaypointBook.Order.NEAREST,origin);boolean foreign=false;double previous=-1;
            for(var point:nearest){
                if(!point.dimension().equals(origin.dimension()))foreign=true;
                else{check(!foreign);double distance=WaypointBook.route(point,origin.dimension(),origin.x(),origin.y(),origin.z(),0).direct();check(distance>=previous);previous=distance;}
            }
            check(book.view("POINT 1","minecraft:overworld",WaypointBook.Order.NEAREST,origin).stream().allMatch(p->p.name().contains("1") && p.dimension().equals("minecraft:overworld")));
            check(book.points().equals(snapshot) && book.revision()==rev && book.selected().isEmpty());
            try{nearest.clear();throw new AssertionError("Mutable sorted view");}catch(UnsupportedOperationException expected){checks++;}
            book.select(snapshot.getFirst().id());var before=book.points();var selected=book.selected();
            var edit=book.prepareEdit(snapshot.getFirst().id(),new WaypointBook.Draft("Edited","minecraft:the_end",-30000000,30000000,0));
            check(edit.current() && edit.before().equals(snapshot.getFirst()) && edit.after().id()==edit.before().id());check(book.points().equals(before) && book.selected().equals(selected));
            check(book.apply(edit) && !edit.current() && !book.apply(edit));check(book.points().size()==count && book.selected().orElseThrow().equals(edit.after()) && book.points().getFirst().equals(edit.after()));
            check(snapshot.getFirst().name().startsWith("Point "));
            var same=book.prepareEdit(edit.after().id(),new WaypointBook.Draft("Edited","minecraft:the_end",-30000000,30000000,0));check(book.apply(same) && !book.apply(same));
            var removal=book.prepareRemoval("minecraft:the_end");check(removal.points().equals(List.of(edit.after())) && removal.dimension().equals("minecraft:the_end"));
            try{removal.points().clear();throw new AssertionError("Mutable removal");}catch(UnsupportedOperationException expected){checks++;}
            check(book.remove(removal) && !book.remove(removal) && book.selected().isEmpty() && book.points().size()==count-1);
            check(book.points().equals(snapshot.subList(1,count)));
            var newPoint=book.add("Later","minecraft:the_end",0,0,0);check(newPoint.id()>snapshot.getLast().id());
        }
        var book=new WaypointBook();var a=book.add("A","minecraft:overworld",0,0,0);var b=book.add("b","minecraft:the_nether",0,0,0);book.add("a","minecraft:the_nether",100,100,100);book.select(b.id());
        var snapshot=book.points();long rev=book.revision();
        bad(()->book.prepareEdit(a.id(),new WaypointBook.Draft("B","minecraft:the_nether",0,0,0)));bad(()->book.prepareEdit(999,new WaypointBook.Draft("X","minecraft:overworld",0,0,0)));bad(()->book.prepareEdit(a.id(),null));
        check(book.points().equals(snapshot) && book.revision()==rev);
        var changed=book.prepareEdit(a.id(),new WaypointBook.Draft("Updated","minecraft:overworld",1,2,3));var removal=book.prepareRemoval("minecraft:overworld");book.rename(b.id(),"Z");book.rename(b.id(),"b");
        check(!changed.current() && !book.apply(changed) && !removal.current() && !book.remove(removal) && book.points().equals(snapshot));
        var foreign=new WaypointBook();var foreignPoint=foreign.add("X","minecraft:overworld",0,0,0);var foreignEdit=foreign.prepareEdit(foreignPoint.id(),new WaypointBook.Draft("Y","minecraft:overworld",0,0,0));
        bad(()->book.apply(foreignEdit));bad(()->book.remove(foreign.prepareRemoval("minecraft:overworld")));bad(()->book.apply(null));bad(()->book.remove((WaypointBook.Removal)null));bad(()->book.prepareRemoval("minecraft:the_end"));
        removal=book.prepareRemoval("minecraft:overworld");check(book.remove(removal) && book.selected().orElseThrow().id()==b.id() && book.points().size()==2);
        var stale=book.prepareRemoval("minecraft:the_nether");book.unselect();check(!book.remove(stale));
        var edit=book.prepareEdit(b.id(),new WaypointBook.Draft("New","minecraft:the_nether",1,2,3));var all=book.prepareRemoval("minecraft:the_nether");book.clear();check(!book.apply(edit) && !book.remove(all));
        bad(()->book.view("",null,null,null));bad(()->book.view("",null,WaypointBook.Order.NEAREST,null));
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,30000001,-30000001})bad(()->new WaypointBook.Origin("minecraft:overworld",invalid,0,0));
        var ties=new WaypointBook();var second=ties.add("Z","minecraft:overworld",-1,0,0);var first=ties.add("A","minecraft:overworld",1,0,0);ties.add("A","minecraft:the_nether",0,0,0);
        check(ties.view("",null,WaypointBook.Order.NEAREST,new WaypointBook.Origin("minecraft:overworld",.5,0,.5)).equals(List.of(first,second,ties.points().getLast())));
        var failed=new java.util.concurrent.atomic.AtomicBoolean();var thread=new Thread(()->{try{edit.current();}catch(IllegalStateException expected){failed.set(true);}});thread.start();thread.join();check(failed.get());
    }
    private static void waypointExchanges()throws Exception{
        var source=new WaypointBook();var first=source.add(" Höhle 1 ","minecraft:overworld",-30000000,-64,30000000);source.add("Portal","minecraft:the_nether",0,70,-12);
        String text=WaypointExchange.encode(source.points());var drafts=WaypointExchange.decode(text);
        check(drafts.size()==2 && drafts.getFirst().name().equals("Höhle 1") && drafts.getFirst().x()==-30000000 && drafts.getLast().dimension().equals("minecraft:the_nether"));
        try{drafts.clear();throw new AssertionError("Mutable decoded list");}catch(UnsupportedOperationException expected){checks++;}
        var target=new WaypointBook();var home=target.add("Home","minecraft:overworld",0,64,0);target.select(home.id());
        long rev=target.revision();var pending=target.prepareImport(drafts);check(pending.current() && target.revision()==rev && target.points().size()==1);
        check(target.append(pending) && !pending.current() && !target.append(pending));
        check(target.points().size()==3 && target.selected().orElseThrow().id()==home.id() && target.point(home.id()).name().equals("Home"));
        check(target.points().get(1).id()>home.id() && target.points().get(2).id()>target.points().get(1).id());
        var snapshot=target.points();rev=target.revision();bad(()->target.prepareImport(drafts));check(target.points().equals(snapshot) && target.revision()==rev);
        var extra=new WaypointBook.Draft("New","minecraft:overworld",1,2,3);var duplicate=new WaypointBook.Draft("new","minecraft:overworld",2,3,4);
        bad(()->target.prepareImport(List.of(extra,duplicate)));bad(()->target.prepareImport(List.of(extra,extra)));check(target.points().equals(snapshot));
        var foreign=source.prepareImport(List.of(extra));bad(()->target.append(foreign));check(target.points().equals(snapshot));
        pending=target.prepareImport(List.of(extra));target.unselect();check(!target.append(pending) && target.points().equals(snapshot));
        pending=target.prepareImport(List.of(extra));target.clear();check(!target.append(pending) && target.points().isEmpty());
        var fresh=target.prepareImport(List.of(extra));check(target.append(fresh));check(target.points().getFirst().id()>snapshot.getLast().id() && target.selected().isEmpty());
        var mutable=new java.util.ArrayList<WaypointBook.Draft>();mutable.add(new WaypointBook.Draft("Captured","minecraft:the_end",9,10,11));var captured=target.prepareImport(mutable);mutable.clear();check(captured.points().size()==1 && target.append(captured));
        var full=new WaypointBook();for(int i=0;i<63;i++)full.add("Point "+i,"minecraft:overworld",i,0,i);
        var before=full.points();long revision=full.revision();bad(()->full.prepareImport(List.of(extra,new WaypointBook.Draft("More","minecraft:overworld",1,2,3))));check(full.points().equals(before) && full.revision()==revision);
        check(full.append(full.prepareImport(List.of(extra))) && full.points().size()==64);bad(()->full.prepareImport(List.of(new WaypointBook.Draft("More","minecraft:overworld",1,2,3))));
        var all=WaypointExchange.decode(WaypointExchange.encode(full.points()));check(all.size()==64);
        for(String invalid:List.of("", "{}",text.substring(0,text.length()-1),text.replace("\n","\r\n"),text+"\n",text.replace("-30000000","-30000001"),text.replace("-64","+64"),text.replace("-64","-0"),text.replace("-64","01"),text.replace("Höhle 1","bad/name"),text.replace("Höhle 1"," Höhle 1"),text.replace("Höhle 1","bad\ud800"),text.replace("Höhle 1","bad\tname"),"x".repeat(WaypointExchange.MAX_BYTES+1))){bad(()->WaypointExchange.decode(invalid));}
        bad(()->WaypointExchange.decode(null));bad(()->WaypointExchange.decode("unknown-nova-waypoints\t1\n"));bad(()->WaypointExchange.decode("unknown-nova-waypoints\t2\n"));
        bad(()->WaypointExchange.encode(List.of()));bad(()->WaypointExchange.encode(null));bad(()->WaypointExchange.encode(java.util.Collections.nCopies(65,first)));
        bad(()->target.prepareImport(List.of()));bad(()->target.prepareImport(null));bad(()->target.prepareImport(java.util.Arrays.asList((WaypointBook.Draft)null)));bad(()->target.append(null));
        for(String invalid:List.of("~1","^0","1.0"," 1","1 ","30000001","-30000001","999999999","NaN"))bad(()->WaypointExchange.coordinateText(invalid));
        for(String valid:List.of("0","-1","30000000","-30000000"))check(WaypointExchange.coordinateText(valid)==Integer.parseInt(valid));
        var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{target.prepareImport(List.of(extra));}catch(Throwable error){failure.set(error);}});worker.start();worker.join();check(failure.get() instanceof IllegalStateException);
    }
    private static void observedWaypoints(){
        var p=WaypointBook.observed("Sound","minecraft:overworld",-.01,64.99,-12.9);
        check(p.x()==-1 && p.y()==64 && p.z()==-13);
        for(double value:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,Math.nextUp(30000000d),Math.nextDown(-30000000d),Double.MAX_VALUE}){
            bad(()->WaypointBook.observed("Sound","minecraft:overworld",value,0,0));
            bad(()->WaypointBook.observed("Sound","minecraft:overworld",0,value,0));
            bad(()->WaypointBook.observed("Sound","minecraft:overworld",0,0,value));
        }
        for(double value:new double[]{-30000000,-100.99,-1,-.1,-0d,0,.99,1,30000000}){
            var draft=WaypointBook.observed("Amethyst","minecraft:the_nether",value,value,value);
            check(draft.x()==Math.floor(value) && draft.y()==draft.x() && draft.z()==draft.x());
            check(draft.dimension().equals("minecraft:the_nether"));
        }
        bad(()->WaypointBook.observed("bad\nname","minecraft:overworld",0,0,0));
        bad(()->WaypointBook.observed("Sound","unknown dimension",0,0,0));
        var book=new WaypointBook();var route=book.add("Route","minecraft:overworld",0,64,0);book.select(route.id());long revision=book.revision();
        var captured=WaypointBook.observed("Sound","minecraft:overworld",-1.2,64.5,3.6);
        check(book.revision()==revision && book.points().size()==1);
        check(book.append(book.prepareImport(List.of(captured))) && book.selected().orElseThrow().equals(route));
        bad(()->book.prepareImport(List.of(captured)));check(book.points().size()==2);
    }
    private static void waypointGeometry()throws Exception{
        var book=new WaypointBook();var a=book.add("A","minecraft:overworld",0,0,0);var b=book.add("B","minecraft:overworld",3,12,4);book.select(a.id());
        var measured=WaypointGeometry.measure(a,b);check(measured.horizontal()==5 && measured.direct()==13 && measured.vertical()==12 && Math.abs(measured.yaw()-323.13010235415595)<1e-9);check(WaypointGeometry.measure(a,a).yaw()==null);
        check(WaypointGeometry.box(a,b).volume().intValueExact()==260);check(WaypointGeometry.box(a,a).volume().intValueExact()==1);
        var low=new WaypointBook.Point(100,"Low","minecraft:overworld",-30000000,-30000000,-30000000);var high=new WaypointBook.Point(101,"High","minecraft:overworld",30000000,30000000,30000000);
        check(WaypointGeometry.box(low,high).volume().equals(java.math.BigInteger.valueOf(60000001).pow(3)));check(WaypointGeometry.box(low,high).volume().compareTo(java.math.BigInteger.valueOf(Long.MAX_VALUE))>0);
        for(int grid=1;grid<=64;grid++)for(int x=-128;x<=128;x++){
            int result=WaypointGeometry.grid(x,grid);check(result%grid==0 && Math.abs(result-x)<=grid/2d);check(WaypointGeometry.grid(result,grid)==result);
            if(grid%2==0)check(WaypointGeometry.grid(-grid/2,grid)==0 && WaypointGeometry.grid(grid/2,grid)==grid);
        }
        check(WaypointGeometry.grid(-17,16)==-16 && WaypointGeometry.grid(25,16)==32);bad(()->WaypointGeometry.grid(0,0));bad(()->WaypointGeometry.grid(0,513));bad(()->WaypointGeometry.grid(30000000,512));bad(()->WaypointGeometry.grid(Integer.MIN_VALUE,1));
        var end=new WaypointBook.Point(102,"End","minecraft:overworld",10,10,0);var projection=WaypointGeometry.project(a,end,new WaypointBook.Origin(a.dimension(),5.5,8,3.5));
        check(projection.fraction()==.5 && projection.rawFraction()==.5 && projection.crossTrack()==3 && projection.verticalOffset()==3 && projection.along()==5 && projection.x()==5.5 && projection.y()==5 && projection.z()==.5);
        check(WaypointGeometry.project(a,end,new WaypointBook.Origin(a.dimension(),-5,0,.5)).fraction()==0);check(WaypointGeometry.project(a,end,new WaypointBook.Origin(a.dimension(),20.5,0,.5)).fraction()==1);
        bad(()->WaypointGeometry.project(a,a,new WaypointBook.Origin(a.dimension(),0,0,0)));bad(()->WaypointGeometry.project(a,b,new WaypointBook.Origin("minecraft:the_nether",0,0,0)));
        var random=new java.util.Random(70741);
        for(int n=0;n<2000;n++){
            var p=new WaypointBook.Point(1000+n,"P",a.dimension(),random.nextInt(601)-300,random.nextInt(601)-300,random.nextInt(601)-300);if(p.x()==0 && p.z()==0)continue;
            var origin=new WaypointBook.Origin(a.dimension(),random.nextDouble()*600-300,random.nextDouble()*600-300,random.nextDouble()*600-300);var projected=WaypointGeometry.project(a,p,origin);
            check(projected.fraction()>=0 && projected.fraction()<=1 && Double.isFinite(projected.crossTrack()));check(projected.crossTrack()<=Math.hypot(origin.x()-.5,origin.z()-.5)+1e-8 && projected.crossTrack()<=Math.hypot(origin.x()-p.x()-.5,origin.z()-p.z()-.5)+1e-8);
            if(projected.fraction()>0 && projected.fraction()<1)check(Math.abs((origin.x()-projected.x())*p.x()+(origin.z()-projected.z())*p.z())<1e-7);
        }
        for(var kind:WaypointGeometry.Kind.values()){
            long revision=book.revision();var before=book.points();var plan=WaypointGeometry.prepare(book,kind,a.id(),b.id(),"New "+kind.name(),270,16,16,new WaypointBook.Origin(a.dimension(),1,1,1));
            check(plan.current() && book.revision()==revision && book.points().equals(before) && !plan.lines().isEmpty());
            if(kind.creating()){check(plan.apply() && !plan.apply() && book.selected().orElseThrow().equals(a));check(book.points().getLast().name().equals("New "+kind.name()));}else{check(plan.result().isEmpty());try{plan.apply();throw new AssertionError("Read-only result mutated");}catch(IllegalStateException expected){checks++;}}
        }
        var neg=book.add("Negative",a.dimension(),-17,70,25);var other=book.add("Other",a.dimension(),18,75,-26);
        var midpoint=WaypointGeometry.prepare(book,WaypointGeometry.Kind.MIDPOINT,neg.id(),other.id(),"Middle",0,0,1,null).result().orElseThrow();check(midpoint.x()==0 && midpoint.y()==72 && midpoint.z()==-1);
        for(int yaw:new int[]{0,90,180,270}){var radial=WaypointGeometry.prepare(book,WaypointGeometry.Kind.RADIAL,neg.id(),null,"Heading "+yaw,yaw,16,1,null).result().orElseThrow();check(radial.x()==-17+(yaw==90?-16:yaw==270?16:0) && radial.z()==25+(yaw==0?16:yaw==180?-16:0) && radial.y()==70);}
        for(int yaw:new int[]{-1,360})bad(()->WaypointGeometry.prepare(book,WaypointGeometry.Kind.RADIAL,a.id(),null,"Bad",yaw,1,1,null));for(int distance:new int[]{-1,4097})bad(()->WaypointGeometry.prepare(book,WaypointGeometry.Kind.RADIAL,a.id(),null,"Bad",0,distance,1,null));
        bad(()->WaypointGeometry.prepare(book,WaypointGeometry.Kind.MEASURE,a.id(),null,"",0,0,1,null));var foreign=book.add("Foreign","minecraft:the_nether",0,0,0);bad(()->WaypointGeometry.prepare(book,WaypointGeometry.Kind.MIDPOINT,a.id(),foreign.id(),"Bad",0,0,1,null));
        var stale=WaypointGeometry.prepare(book,WaypointGeometry.Kind.GRID,a.id(),null,"Stale",0,0,16,null);book.rename(a.id(),"ABA");book.rename(a.id(),"A");check(!stale.current() && !stale.apply());
        var threadPlan=WaypointGeometry.prepare(book,WaypointGeometry.Kind.GRID,a.id(),null,"Thread",0,0,16,null);var failure=new java.util.concurrent.atomic.AtomicReference<Throwable>();var thread=new Thread(()->{try{threadPlan.apply();}catch(Throwable error){failure.set(error);}});thread.start();thread.join();check(failure.get() instanceof IllegalStateException && threadPlan.current());
        var full=new WaypointBook();for(int i=0;i<64;i++)full.add("Point "+i,a.dimension(),i,0,0);var first=full.points().getFirst();var last=full.points().getLast();check(WaypointGeometry.prepare(full,WaypointGeometry.Kind.BOX,first.id(),last.id(),"",0,0,1,null).current());bad(()->WaypointGeometry.prepare(full,WaypointGeometry.Kind.GRID,first.id(),null,"Overflow",0,0,16,null));
        var snapshot=threadPlan.lines();book.clear();check(!threadPlan.current() && !threadPlan.apply() && !snapshot.isEmpty());
    }
    private static void waypointDerivations()throws Exception{
        for(int x:new int[]{-30000000,-29999999,-17,-9,-8,-7,-1,0,1,7,8,9,17,29999999,30000000})
            for(int z:new int[]{-30000000,-17,-8,-1,0,1,8,17,30000000})for(int y:new int[]{-30000000,-64,0,70,30000000}){
                var book=new WaypointBook();var source=book.add("Source","minecraft:overworld",x,y,z);book.select(source.id());long revision=book.revision();
                var copy=WaypointDerivations.copy(book,source.id()," Copy ");var projection=WaypointDerivations.dimension(book,source.id(),"Nether");
                check(copy.kind()==WaypointDerivations.Kind.COPY && copy.source().equals(source) && copy.result().equals(new WaypointBook.Draft("Copy",source.dimension(),x,y,z)));
                check(projection.kind()==WaypointDerivations.Kind.DIMENSION && projection.result().dimension().equals("minecraft:the_nether") && projection.result().x()==(int)Math.floor(x/8d) && projection.result().z()==(int)Math.floor(z/8d) && projection.result().y()==y);
                check(book.revision()==revision && book.points().equals(List.of(source)) && book.selected().orElseThrow().equals(source));
                check(projection.apply() && !projection.current() && !projection.apply() && !copy.apply());
                var nether=book.points().getLast();check(nether.id()>source.id() && book.selected().orElseThrow().equals(source) && book.point(source.id()).equals(source));
                var reverse=WaypointDerivations.dimension(book,nether.id(),"Return");check(reverse.result().x()==Math.floorDiv(x,8)*8 && reverse.result().z()==Math.floorDiv(z,8)*8 && reverse.result().y()==y);
                check(reverse.apply() && book.selected().orElseThrow().equals(source));
            }
        for(int x:new int[]{-30000000,-1,0,1,30000000})for(int dx:new int[]{-30000000,-2,-1,0,1,2,30000000}){
            var book=new WaypointBook();var p=book.add("Source","nova:custom",x,0,-x);long sum=(long)x+dx;
            if(sum < -30000000 || sum > 30000000){bad(()->WaypointDerivations.offset(book,p.id(),"Offset",dx,0,0));check(book.points().equals(List.of(p)));}
            else{var plan=WaypointDerivations.offset(book,p.id(),"Offset",dx,2,-dx);check(plan.kind()==WaypointDerivations.Kind.OFFSET && plan.result().x()==sum && plan.result().y()==2 && plan.result().z()==-sum && plan.result().dimension().equals("nova:custom"));check(plan.apply() && book.selected().isEmpty() && book.point(p.id()).equals(p));}
        }
        var book=new WaypointBook();var p=book.add("Source","minecraft:the_nether",3750000,70,-3750000);book.select(p.id());
        var edge=WaypointDerivations.dimension(book,p.id(),"Edge");check(edge.result().x()==30000000 && edge.result().z()==-30000000);
        for(int x:new int[]{-30000000,-3750001,3750001,30000000}){
            var other=new WaypointBook();var tooFar=other.add("N","minecraft:the_nether",x,0,0);bad(()->WaypointDerivations.dimension(other,tooFar.id(),"Bad"));check(other.points().size()==1);
        }
        for(String dim:List.of("minecraft:the_end","nova:overworld","minecraft:nether")){
            var other=new WaypointBook();var custom=other.add("Custom",dim,1,2,3);bad(()->WaypointDerivations.dimension(other,custom.id(),"Bad"));check(WaypointDerivations.copy(other,custom.id(),"Valid copy").apply());
        }
        bad(()->WaypointDerivations.copy(null,1,"X"));bad(()->WaypointDerivations.copy(book,999,"X"));
        for(String name:new String[]{null,"","SOURCE","bad/name","bad\nname","x".repeat(33)})bad(()->WaypointDerivations.copy(book,p.id(),name));
        for(int bad:new int[]{Integer.MIN_VALUE,-30000001,30000001,Integer.MAX_VALUE}){
            bad(()->WaypointDerivations.offset(book,p.id(),"Bad",bad,0,0));bad(()->WaypointDerivations.offset(book,p.id(),"Bad",0,bad,0));bad(()->WaypointDerivations.offset(book,p.id(),"Bad",0,0,bad));
        }
        var stale=WaypointDerivations.copy(book,p.id(),"Stale");book.rename(p.id(),"Changed");book.rename(p.id(),"Source");check(!stale.current() && !stale.apply()); // observed source ABA
        stale=WaypointDerivations.copy(book,p.id(),"Selection");book.unselect();book.select(p.id());check(!stale.apply());
        var threadPlan=WaypointDerivations.copy(book,p.id(),"Thread");var failed=new java.util.concurrent.atomic.AtomicBoolean();
        var worker=new Thread(()->{try{threadPlan.apply();}catch(IllegalStateException expected){failed.set(true);}});worker.start();worker.join();check(failed.get() && threadPlan.current());
        var clear=WaypointDerivations.copy(book,p.id(),"Clear");book.clear();check(!clear.apply() && book.points().isEmpty());
        for(int count=1;count<=64;count++){
            var sized=new WaypointBook();for(int n=0;n<count;n++)sized.add("P "+n,"minecraft:overworld",n,n,n);var first=sized.points().getFirst();var snapshot=sized.points();long revision=sized.revision();
            if(count==64){bad(()->WaypointDerivations.copy(sized,first.id(),"Copy"));bad(()->WaypointDerivations.offset(sized,first.id(),"Offset",1,1,1));bad(()->WaypointDerivations.dimension(sized,first.id(),"Nether"));}
            else{var candidate=WaypointDerivations.copy(sized,first.id(),"Copy");check(sized.points().equals(snapshot) && sized.revision()==revision);check(candidate.apply() && sized.points().subList(0,count).equals(snapshot) && sized.points().size()==count+1);}
        }
        var left=new WaypointBook();var right=new WaypointBook();var a=left.add("A","minecraft:overworld",0,0,0);right.add("B","minecraft:overworld",1,1,1);
        check(WaypointDerivations.copy(left,a.id(),"Own").apply() && left.points().size()==2 && right.points().size()==1); // captured owner, no alternate-book apply API
    }
    private static void utilityPreviews(){
        check(UtilityHudPreview.IDS.equals(List.of("inventory-summary","keystrokes","session-timer","world-clock","fps-hud","connection-hud")));
        try{UtilityHudPreview.IDS.clear();throw new AssertionError("Mutable preview IDs");}catch(UnsupportedOperationException expected){checks++;}
        for(int mask=0;mask<64;mask++)for(int threshold:new int[]{0,1,149,150,151,5000}){
            var options=new UtilityHudPreview.Options((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0,(mask&16)!=0,(mask&32)!=0,threshold);
            for(String id:UtilityHudPreview.IDS){
                var lines=UtilityHudPreview.lines(id,options);check(lines.equals(UtilityHudPreview.lines(id,options)) && lines.getFirst().contains("MUSTER"));
                check(lines.size()==switch(id){case "inventory-summary"->options.slotBreakdown()?5:3;case "keystrokes"->options.movementState()?5:4;case "session-timer"->3;case "world-clock"->options.cycleDetails()?5:3;case "fps-hud"->options.statistics()?5:3;default->threshold>0 && threshold<=150?4:3;});
                check(lines.stream().allMatch(line->!line.isBlank() && line.length()<100 && line.chars().noneMatch(Character::isISOControl)));
                try{lines.add("not a sample");throw new AssertionError("Mutable sample");}catch(UnsupportedOperationException expected){checks++;}
            }
            var connection=UtilityHudPreview.lines("connection-hud",options);check(connection.get(1).startsWith("! ")==(threshold>0 && threshold<=150));
            var timer=UtilityHudPreview.lines("session-timer",options);check(timer.get(2).contains(options.countMenus()?"mitzählen":"auslassen") && timer.get(2).contains(options.onlyFocused()?"nötig":"optional"));
        }
        bad(()->new UtilityHudPreview.Options(false,false,true,false,false,false,-1));bad(()->new UtilityHudPreview.Options(false,false,true,false,false,false,5001));
        bad(()->UtilityHudPreview.lines(null,UtilityHudPreview.DEFAULT));bad(()->UtilityHudPreview.lines("fps-hud",null));bad(()->UtilityHudPreview.lines("unknown",UtilityHudPreview.DEFAULT));
        // A sample option change cannot mutate an already captured immutable row list.
        var basic=UtilityHudPreview.lines("inventory-summary",UtilityHudPreview.DEFAULT);
        var detailed=UtilityHudPreview.lines("inventory-summary",new UtilityHudPreview.Options(true,false,true,false,false,false,0));check(basic.size()==3 && detailed.size()==5);
        for(int axis=0;axis<2;axis++)for(boolean changeBack:new boolean[]{false,true}){
            var x=Setting.decimal("x","X",37.7,0,100);var y=Setting.decimal("y","Y",62.3,0,100);var placement=new HudPlacement(x,y,240,68);var b=placement.layout(960,540);
            check(placement.begin(960,540,b.x()+10,b.y()+10));check(placement.move(960,540,600,300,false));
            var changed=axis==0?x:y;double initial=changed.value();changed.set(50d);if(changeBack)changed.set(initial);
            double beforeX=x.value(),beforeY=y.value();check(!placement.finish(960,540,700,400,false) && !placement.active() && x.value()==beforeX && y.value()==beforeY);
        }
        // Same-value validation is not a change: exact click/drag/commit remains usable.
        var x=Setting.decimal("x","X",37.7,0,100);var y=Setting.decimal("y","Y",62.3,0,100);var p=new HudPlacement(x,y,240,68);var b=p.layout(960,540);
        check(p.begin(960,540,b.x()+10,b.y()+10));x.set(x.value());y.set(y.value());check(p.finish(960,540,b.x()+10,b.y()+10,false) && x.value()==37.7 && y.value()==62.3);
    }
    private static void hudLayoutTools()throws Exception{
        var ax=Setting.decimal("ax","X",10,0,100);var ay=Setting.decimal("ay","Y",20,0,100);var bx=Setting.decimal("bx","X",30,0,100);var by=Setting.decimal("by","Y",40,0,100);
        var a=new HudLayoutTools.Point("world-info","World Info",ax,ay);var b=new HudLayoutTools.Point("fps-hud","FPS HUD",bx,by);var book=new HudLayoutTools(List.of(a,b));
        check(book.find("").size()==2 && book.find(" ＦＰＳ   hud ").getFirst().id().equals("fps-hud") && book.find("world info").getFirst().id().equals("world-info") && book.find("unknown").isEmpty());
        try{book.find("").clear();throw new AssertionError("Mutable card search");}catch(UnsupportedOperationException expected){checks++;}
        var initialBook=book;
        bad(()->initialBook.find(null));bad(()->initialBook.find("x".repeat(65)));bad(()->initialBook.find("bad\nquery"));bad(()->new HudLayoutTools(List.of(a,a)));bad(()->new HudLayoutTools(List.of(a,new HudLayoutTools.Point("alias","Alias",ax,by))));bad(()->new HudLayoutTools(List.of()));bad(()->new HudLayoutTools(java.util.Collections.nCopies(25,a)));
        for(var axes:HudLayoutTools.Axes.values())for(double source:new double[]{0,1,37.7,100}){
            book.move(a.id(),source,100-source);book.move(b.id(),62.3,75);var plan=book.copy(a.id(),b.id(),axes);var before=book.position(b.id());
            check(plan.current() && plan.before().equals(before) && plan.after().x()==(axes==HudLayoutTools.Axes.Y?62.3:source) && plan.after().y()==(axes==HudLayoutTools.Axes.X?75:100-source));
            check(book.apply(plan) && !plan.current() && !book.apply(plan) && book.position(b.id()).equals(plan.after()));
            if(!before.equals(plan.after())){check(book.undo() && book.position(b.id()).equals(before));check(book.redo() && book.position(b.id()).equals(plan.after()));}
        }
        for(boolean source:new boolean[]{false,true}){
            var plan=book.copy(a.id(),b.id(),HudLayoutTools.Axes.XY);var changed=source?ax:by;double old=changed.value();changed.set(old==50?51d:50d);changed.set(old);check(!plan.current() && !book.apply(plan));
        }
        var reset=book.reset(b.id());check(reset.defaults() && reset.after().equals(new HudLayoutTools.Position(30,40)));check(book.apply(reset) && book.position(b.id()).equals(reset.after()));
        var other=new HudLayoutTools(List.of(new HudLayoutTools.Point("other","Other",Setting.decimal("x","X",0,0,100),Setting.decimal("y","Y",0,0,100))));bad(()->other.apply(initialBook.reset(a.id())));bad(()->initialBook.copy(a.id(),a.id(),HudLayoutTools.Axes.X));bad(()->initialBook.move(a.id(),Double.NaN,0));bad(()->initialBook.move(a.id(),0,101));
        // Independent reference history: external coordinate ABA invalidates only that card's entries.
        record Entry(String id,HudLayoutTools.Position before,HudLayoutTools.Position after){}
        var state=new java.util.HashMap<String,HudLayoutTools.Position>();state.put(a.id(),book.position(a.id()));state.put(b.id(),book.position(b.id()));
        // Start a fresh journal over the same existing settings; construction is read-only.
        book=new HudLayoutTools(List.of(a,b));var undo=new java.util.ArrayDeque<Entry>();var redo=new java.util.ArrayDeque<Entry>();var random=new java.util.Random(48370);
        for(int i=0;i<10000;i++){
            String id=random.nextBoolean()?a.id():b.id();int operation=random.nextInt(5);
            if(operation<=1){var next=new HudLayoutTools.Position(random.nextInt(101),random.nextInt(101));var before=state.get(id);boolean changed=!before.equals(next);check(book.move(id,next.x(),next.y())==changed);if(changed){if(undo.size()==64)undo.removeFirst();undo.addLast(new Entry(id,before,next));redo.clear();state.put(id,next);}}
            else if(operation==2){boolean expected=!undo.isEmpty();check(book.undo()==expected);if(expected){var change=undo.removeLast();state.put(change.id(),change.before());redo.addLast(change);}}
            else if(operation==3){boolean expected=!redo.isEmpty();check(book.redo()==expected);if(expected){var change=redo.removeLast();state.put(change.id(),change.after());undo.addLast(change);}}
            else{var setting=id.equals(a.id())?ax:bx;double value=setting.value();setting.set(value==50?51d:50d);setting.set(value);undo.removeIf(c->c.id().equals(id));redo.removeIf(c->c.id().equals(id));}
            check(book.undoSize()==undo.size() && book.redoSize()==redo.size() && undo.size()+redo.size()<=64);check(book.position(a.id()).equals(state.get(a.id())) && book.position(b.id()).equals(state.get(b.id())));
        }
        for(int i=0;i<100;i++)book.move(a.id(),i%2==0?1:2,3);check(book.undoSize()==64);for(int i=0;i<64;i++)check(book.undo());check(!book.undo() && book.redoSize()==64);for(int i=0;i<64;i++)check(book.redo());check(!book.redo() && book.undoSize()==64);
        check(book.undo());var unchanged=book.position(a.id());int remainingRedo=book.redoSize();check(!book.move(a.id(),unchanged.x(),unchanged.y()) && book.redoSize()==remainingRedo);check(book.move(a.id(),7,8) && book.redoSize()==0);
        // A rejected Y predicate never leaves a partial X write or journal entry.
        var gate=new boolean[]{true};var x=Setting.decimal("x","X",10,0,100);var y=new Setting<Double>("y","Y",20d,v->gate[0] && v>=0 && v<=100);var guarded=new HudLayoutTools(List.of(new HudLayoutTools.Point("guarded","Guarded",x,y)));gate[0]=false;bad(()->guarded.move("guarded",30,40));check(x.value()==10 && y.value()==20 && guarded.undoSize()==0);
        var frozenBook=book;var error=new java.util.concurrent.atomic.AtomicReference<Throwable>();var worker=new Thread(()->{try{frozenBook.undo();}catch(Throwable e){error.set(e);}});worker.start();worker.join();check(error.get() instanceof IllegalStateException);
        var placement=new HudPlacement(ax,ay,200,60);var old=book.position(a.id());var target=placement.nudgeTarget(960,540,1,-1);check(book.position(a.id()).equals(old));check(book.move(a.id(),target.x(),target.y()));
    }
    private static void adventureLayoutBudget(){
        var points=new java.util.ArrayList<HudLayoutTools.Point>();
        for(int i=0;i<37;i++)points.add(new HudLayoutTools.Point("card-"+i,"Card "+i,Setting.decimal("x","X",50,0,100),Setting.decimal("y","Y",50,0,100)));
        var layout=new HudLayoutTools(points.subList(0,36));check(layout.find("").size()==36);bad(()->new HudLayoutTools(points));
        var targets=new java.util.ArrayList<HudRules.Panel>();for(int i=0;i<36;i++)targets.add(new HudRules.Panel(i,i,10,10));
        check(HudAlignment.axis(320,20,103,false,0,targets.subList(0,35),true)!=null);bad(()->HudAlignment.axis(320,20,103,false,0,targets,true));
    }
    public static void main(String[] args)throws Exception{
        overlaySelectors();effectSelectors();
        zoomUnion();
        adventureLayoutBudget();
        passiveDisplayOptions();
        utilityPreviews();hudLayoutTools();
        diagnosticPolicies();gameplayDisplays();
        observedWaypoints();
        waypointManagement();waypointExchanges();waypointDerivations();waypointGeometry();waypointSetAnalysis();
        navigation();
        for(int fov=1;fov<=179;fov++)for(int factor=1;factor<=16;factor++){
            check(ViewRules.zoom(fov,false,factor)==fov);
            float zoom=ViewRules.zoom(fov,true,factor);
            check(zoom>=1 && zoom<=fov);
            check(zoom==Math.max(1f,(float)fov/factor));
        }
        for(double v:new double[]{Double.NaN,Double.NEGATIVE_INFINITY,Double.POSITIVE_INFINITY,0,.99,16.01})invalid(v);
        check(Float.isNaN(ViewRules.zoom(Float.NaN,true,4)));
        check(ViewRules.zoom(0,true,4)==0);
        check(ViewRules.zoom(-1,true,4)==-1);
        check(ViewRules.zoom(Float.POSITIVE_INFINITY,true,4)==Float.POSITIVE_INFINITY);
        check(ViewRules.zoom(90,false,Double.NaN)==90);
        Locale old=Locale.getDefault();
        try{
            Locale.setDefault(Locale.GERMANY);
            check(ViewRules.position(-.5,64.9,8.5).equals("XYZ -1 / 64 / 8"));
            check(ViewRules.linkedPosition(-.5,8.5,false).equals("Nether XZ -1 / 1"));
            check(ViewRules.linkedPosition(-.5,8.5,true).equals("Overworld XZ -4 / 68"));
            check(ViewRules.position(0,0,0).equals("XYZ 0 / 0 / 0"));
            check(ViewRules.position(Double.NaN,0,0).contains("nicht verfügbar"));
            check(ViewRules.linkedPosition(Double.POSITIVE_INFINITY,0,true).contains("nicht verfügbar"));
        }finally{Locale.setDefault(old);}
        for(int block=0;block<=15;block++)for(int sky=0;sky<=15;sky++)check(ViewRules.light(block,sky).equals("Licht · Block "+block+" / Himmel "+sky));
        for(int value:new int[]{-1,16,Integer.MIN_VALUE,Integer.MAX_VALUE}){
            try{ViewRules.light(value,0);throw new AssertionError("Bad block light");}catch(IllegalArgumentException expected){checks++;}
            try{ViewRules.light(0,value);throw new AssertionError("Bad sky light");}catch(IllegalArgumentException expected){checks++;}
        }
        for(int width:new int[]{1,2,8,64,228,320,1920,Integer.MAX_VALUE})for(int height:new int[]{1,2,16,80,240,1080,Integer.MAX_VALUE})for(int x:new int[]{0,1,50,99,100})for(int y:new int[]{0,1,50,99,100}){
            var panel=HudRules.panel(width,height,228,184,x,y);
            check(panel.x()>=0 && panel.y()>=0 && panel.width()>0 && panel.height()>0);
            check((long)panel.x()+panel.width()<=width && (long)panel.y()+panel.height()<=height);
        }
        for(int stage=0;stage<10;stage++)check(HudRules.breaking(stage).startsWith((stage*10)+"–"+(stage*10+9)));
        for(int invalid:new int[]{-1,10,Integer.MAX_VALUE})try{HudRules.breaking(invalid);throw new AssertionError("Invalid stage");}catch(IllegalArgumentException expected){checks++;}
        check(HudRules.duration(1,false).equals("0:01"));check(HudRules.duration(1200,false).equals("1:00"));check(HudRules.duration(-1,true).equals("∞"));check(HudRules.duration(-100,false).equals("0:00"));
        check(HudRules.duration(Integer.MAX_VALUE,false).equals("1789569:43"));
        check(HudRules.fuse(80).equals("80 Ticks (~4.0 s)"));check(HudRules.fuse(-1).equals("0 Ticks (~0.0 s)"));
        check(HudRules.durability(0,100)==100 && HudRules.durability(75,100)==25 && HudRules.durability(Integer.MAX_VALUE,100)==0);
        check(HudRules.durability(-1,100)==-1 && HudRules.durability(0,0)==-1);
        check(HudRules.near(4096,64) && !HudRules.near(4097,64) && !HudRules.near(Double.NaN,64) && !HudRules.near(-1,64));
        try{HudRules.panel(320,240,228,100,Double.NaN,0);throw new AssertionError("Invalid panel");}catch(IllegalArgumentException expected){checks++;}
        for(int mask=0;mask<16;mask++)check(ViewRules.suppressMotion((mask&1)!=0,(mask&2)!=0,(mask&4)!=0,(mask&8)!=0)==(mask==15));
        String[] cardinal={"Süden","Südwest","Westen","Nordwest","Norden","Nordost","Osten","Südost"};
        for(int i=0;i<8;i++)for(int rotations=-10;rotations<=10;rotations++)check(ViewRules.heading(i*45+rotations*360).contains(cardinal[i]+" · "+(i*45)+"°"));
        check(ViewRules.heading(-90).contains("Osten"));check(ViewRules.heading(22.499).contains("Süden"));check(ViewRules.heading(22.5).contains("Südwest"));
        check(ViewRules.heading(Double.NaN).contains("nicht verfügbar"));check(ViewRules.heading(Double.POSITIVE_INFINITY).contains("nicht verfügbar"));
        check(ViewRules.horizontalSpeed(.3,.4).equals("Horizontal 0.500 B/Tick (~10.00 B/s)"));
        check(ViewRules.horizontalSpeed(Double.NaN,0).contains("nicht verfügbar"));check(ViewRules.horizontalSpeed(Double.MAX_VALUE,Double.MAX_VALUE).contains("nicht verfügbar"));
        for(int width:new int[]{1,16,228,320,1920})for(int height:new int[]{1,24,88,240,1080}){
            var x=Setting.decimal("x","X",37.7,0,100);var y=Setting.decimal("y","Y",62.3,0,100);
            var drag=new HudPlacement(x,y,228,88);var b=drag.layout(width,height);
            check(!drag.begin(width,height,-1,-1));check(drag.begin(width,height,b.x(),b.y()));
            check(!drag.begin(width,height,b.x(),b.y()));check(drag.finish(width,height,b.x(),b.y(),true));
            check(x.value()==37.7 && y.value()==62.3); // Shift click is not movement
            check(drag.begin(width,height,b.x(),b.y()));check(drag.move(width,height,-1000,-1000,false));
            check(x.value()==37.7 && y.value()==62.3);check(drag.x()==(width>228?0:37.7));check(drag.y()==(height>88?0:62.3));
            drag.cancel();check(!drag.active() && drag.x()==37.7 && drag.y()==62.3);
            check(drag.begin(width,height,b.x(),b.y()));check(drag.finish(width,height,100000,100000,false));
            check(x.value()==(width>228?100:37.7));check(y.value()==(height>88?100:62.3));
            var end=drag.layout(width,height);check(drag.begin(width,height,end.x(),end.y()));
            x.set(15d);check(!drag.finish(width,height,0,0,false));check(x.value()==15d); // another owner edit wins
            end=drag.layout(width,height);check(drag.begin(width,height,end.x(),end.y()));
            check(!drag.move(width+1,height,0,0,false));check(!drag.active() && x.value()==15d);
            x.set(37.7);y.set(62.3);drag.nudge(width,height,0,0);check(x.value()==37.7 && y.value()==62.3);
        }
        var px=Setting.decimal("x","X",10,0,100);var py=Setting.decimal("y","Y",10,0,100);
        var gesture=new HudPlacement(px,py,228,88);var start=gesture.layout(600,400);
        check(gesture.begin(600,400,start.x()+5,start.y()+5));
        var center=HudRules.panel(600,400,228,88,50,50);
        check(gesture.move(600,400,center.x()+7,center.y()+7,true));check(gesture.x()==50 && gesture.y()==50);
        check(px.value()==10 && py.value()==10);gesture.nudge(600,400,10,10);check(px.value()==10 && py.value()==10);
        check(gesture.finish(600,400,center.x()+7,center.y()+7,true));check(px.value()==50 && py.value()==50);
        gesture.nudge(600,400,1,-1);var after=gesture.layout(600,400);check(after.x()==center.x()+1 && after.y()==center.y()-1);
        try{gesture.begin(600,400,Double.NaN,0);throw new AssertionError("NaN pointer");}catch(IllegalArgumentException expected){checks++;}
        try{gesture.nudge(600,400,Integer.MIN_VALUE,0);throw new AssertionError("Bad nudge");}catch(IllegalArgumentException expected){checks++;}
        for(int viewport:new int[]{1,16,65,320,1920})for(int desired:new int[]{1,16,64,228})for(int grid:new int[]{0,8,16,32}){
            int size=Math.min(viewport,desired),margin=Math.min(4,(viewport-size)/2);
            for(int pixel=-40;pixel<=viewport+40;pixel+=7){
                var aligned=HudAlignment.axis(viewport,size,pixel,false,grid,List.of(),true);
                check(aligned.pixel()>=margin && aligned.pixel()<=viewport-size-margin && aligned.guide()==null);
                if(grid==0)check(aligned.pixel()==Math.max(margin,Math.min(viewport-size-margin,pixel)));
            }
        }
        var target=new HudRules.Panel(100,80,40,20);
        check(HudAlignment.axis(320,20,103,false,0,List.of(target),true).pixel()==100);
        check(HudAlignment.axis(320,20,103,false,16,List.of(target),true).guide()==100);
        check(HudAlignment.axis(320,20,128,false,0,List.of(target),true).pixel()==130); // center to far edge
        check(HudAlignment.axis(320,20,156,false,16,List.of(target),true).pixel()==160); // out of magnetic range -> grid
        check(HudAlignment.axis(320,20,103,true,16,List.of(target),true).pixel()==103); // Shift excludes cards/grid
        check(HudAlignment.axis(320,20,101,false,0,List.of(target),false).pixel()==100);
        check(HudAlignment.axis(320,20,103,false,16,List.of(target),true).equals(HudAlignment.axis(320,20,103,false,16,List.of(target),true)));
        for(int bad:new int[]{-1,1,4,64})try{HudAlignment.axis(320,20,10,false,bad,List.of(),true);throw new AssertionError("Bad grid");}catch(IllegalArgumentException expected){checks++;}
        try{HudAlignment.axis(320,20,10,false,0,java.util.Collections.nCopies(36,target),true);throw new AssertionError("Too many targets");}catch(IllegalArgumentException expected){checks++;}
        for(var invalid:List.of(new HudRules.Panel(-1,0,10,10),new HudRules.Panel(0,0,0,10),new HudRules.Panel(319,0,10,10)))try{HudAlignment.axis(320,20,10,false,0,List.of(invalid),true);throw new AssertionError("Bad bounds");}catch(IllegalArgumentException expected){checks++;}
        var gx=Setting.decimal("x","X",37.7,0,100);var gy=Setting.decimal("y","Y",62.3,0,100);
        var aligned=new HudPlacement(gx,gy,20,20);var origin=aligned.layout(320,240);
        check(aligned.begin(320,240,origin.x()+2,origin.y()+2));
        check(aligned.finish(320,240,origin.x()+2,origin.y()+2,false,16,List.of(target)));check(gx.value()==37.7 && gy.value()==62.3); // modes never quantize click-only
        check(aligned.begin(320,240,origin.x()+2,origin.y()+2));check(aligned.move(320,240,105,85,false,16,List.of(target)));
        check(aligned.layout(320,240).x()==100 && aligned.layout(320,240).y()==80 && aligned.guideX()==100 && aligned.guideY()==80);
        check(gx.value()==37.7 && gy.value()==62.3);aligned.cancel();check(aligned.guideX()==null && aligned.guideY()==null && gx.value()==37.7);
        check(aligned.begin(320,240,origin.x()+2,origin.y()+2));check(aligned.finish(320,240,105,85,false,16,List.of(target)));
        check(aligned.layout(320,240).x()==100 && aligned.layout(320,240).y()==80);
        for(int travel:new int[]{1,2,3,4})for(double value:new double[]{1,37.7,62.3,99}){
            var smallX=Setting.decimal("x","X",value,0,100);var smallY=Setting.decimal("y","Y",value,0,100);
            var small=new HudPlacement(smallX,smallY,20,20);int viewport=20+travel;var p=small.layout(viewport,viewport);
            check(small.begin(viewport,viewport,p.x(),p.y()));check(small.finish(viewport,viewport,Double.MAX_VALUE,Double.MAX_VALUE,false));
            boolean room=viewport-20-2*((viewport-20)/2)>0;
            check(smallX.value()==(room?100:value) && smallY.value()==(room?100:value));
        }
        System.out.println("PASS "+checks+" view policy assertions; generated FOV/light combinations, not gameplay scenarios");
    }
}
