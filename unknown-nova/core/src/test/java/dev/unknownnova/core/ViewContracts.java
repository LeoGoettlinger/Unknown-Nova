package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.ViewRules;
import dev.unknownnova.core.features.combined.HudRules;
import dev.unknownnova.core.features.combined.HudPlacement;
import java.util.Locale;

public final class ViewContracts {
    private static int checks;
    private static void check(boolean valid){checks++;if(!valid)throw new AssertionError("View contract "+checks);}
    private static void invalid(double factor){try{ViewRules.zoom(90,true,factor);throw new AssertionError("Accepted factor");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args){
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
        System.out.println("PASS "+checks+" view policy assertions; generated FOV/light combinations, not gameplay scenarios");
    }
}
