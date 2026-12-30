package dev.unknownnova.core;

import dev.unknownnova.core.features.combined.InventoryRules;
import java.util.Arrays;

/** Deterministic inventory planner/guard/budget checks, not actual Minecraft/server transaction evidence. */
public final class InventoryContracts {
    private static int checks;
    private static void check(boolean result){checks++;if(!result)throw new AssertionError("Inventory contract "+checks);}
    private static void invalid(Runnable action){try{action.run();throw new AssertionError("Accepted invalid action");}catch(IllegalArgumentException expected){checks++;}}
    private static InventoryRules.Context context(boolean[] v){return new InventoryRules.Context(v[0],v[1],v[2],v[3],v[4],v[5],v[6],v[7],v[8],v[9],v[10]);}
    public static void main(String[] args){
        boolean[] good={true,true,false,false,true,true,false,false,false,true,false};
        check(context(good).allowed() && context(good).retainTemplates(false) && !context(good).retainTemplates(true));
        for(int i=0;i<good.length;i++){boolean[] changed=good.clone();changed[i]=!changed[i];check(context(changed).retainTemplates(false)==(i==6 || i==7 || i==8));}
        for(int i=0;i<good.length;i++){boolean[] bad=good.clone();bad[i]=!bad[i];check(!context(bad).allowed());}
        for(int mask=0;mask<2048;mask++){
            boolean[] values=new boolean[11];for(int i=0;i<11;i++)values[i]=(mask&(1<<i))!=0;
            boolean expected=values[0]&&values[1]&&!values[2]&&!values[3]&&values[4]&&values[5]&&!values[6]&&!values[8]&&values[9]&&!values[10];
            check(context(values).toolAllowed()==expected);check(!context(values).allowed()||context(values).toolAllowed());
        }
        var attack=good.clone();attack[7]=true;check(context(attack).toolAllowed()&&!context(attack).allowed());
        for(int source=0;source<36;source++){
            var offhand=new InventoryRules.Swap(source,40);check(offhand.menuSlot()==(source<9?36+source:source));
            for(int button=0;button<9;button++)if(source!=button){var swap=new InventoryRules.Swap(source,button);check(swap.button()==button);check(swap.menuSlot()>=9 && swap.menuSlot()<=44);}
        }
        for(int source:new int[]{-1,36,40,45})invalid(()->new InventoryRules.Swap(source,40));
        for(int button:new int[]{-1,9,35,39,41,45})invalid(()->new InventoryRules.Swap(9,button));
        for(int i=0;i<9;i++){final int slot=i;invalid(()->new InventoryRules.Swap(slot,slot));}
        for(boolean already:new boolean[]{false,true})for(boolean empty:new boolean[]{false,true})for(boolean replace:new boolean[]{false,true})check(InventoryRules.needsTotem(already,empty,replace)==(!already&&(empty||replace)));
        boolean[] totems=new boolean[36];check(InventoryRules.totemSource(totems,0,true)==-1);
        totems[0]=true;check(InventoryRules.totemSource(totems,0,true)==-1);check(InventoryRules.totemSource(totems,1,false)==-1);check(InventoryRules.totemSource(totems,1,true)==0);
        totems[35]=true;check(InventoryRules.totemSource(totems,1,true)==35);
        totems[9]=true;check(InventoryRules.totemSource(totems,1,true)==9);
        invalid(()->InventoryRules.totemSource(new boolean[35],0,true));invalid(()->InventoryRules.totemSource(totems,9,true));
        for(int slot=0;slot<36;slot++){boolean[] one=new boolean[36];one[slot]=true;check(InventoryRules.totemSource(one,4,true)==(slot==4?-1:slot));}
        boolean[] compatible=new boolean[36];Arrays.fill(compatible,true);int[] counts=new int[36];Arrays.fill(counts,64);
        check(InventoryRules.replenishSource(8,64,8,compatible,counts)==9);
        check(InventoryRules.replenishSource(0,64,8,compatible,counts)==-1);
        check(InventoryRules.replenishSource(9,64,8,compatible,counts)==-1);
        check(InventoryRules.replenishSource(1,1,8,compatible,counts)==-1);
        Arrays.fill(compatible,false);check(InventoryRules.replenishSource(1,64,8,compatible,counts)==-1);
        compatible[35]=true;check(InventoryRules.replenishSource(1,64,8,compatible,counts)==35);
        counts[35]=8;check(InventoryRules.replenishSource(1,64,8,compatible,counts)==-1);
        counts[35]=65;check(InventoryRules.replenishSource(1,64,8,compatible,counts)==-1);
        compatible[9]=true;counts[9]=32;counts[35]=64;check(InventoryRules.replenishSource(1,64,8,compatible,counts)==35);
        for(int threshold=1;threshold<=63;threshold++)for(int amount=1;amount<=64;amount++)check((InventoryRules.replenishSource(amount,64,threshold,compatible,counts)>=0)==(amount<=threshold));
        invalid(()->InventoryRules.replenishSource(1,64,0,compatible,counts));invalid(()->InventoryRules.replenishSource(1,64,64,compatible,counts));
        for(int threshold=1;threshold<=63;threshold++)for(int max:new int[]{1,16,64}){
            boolean[] matches=new boolean[36];int[] reserves=new int[36];
            matches[0]=true;reserves[0]=max;check(InventoryRules.emptySource(max,threshold,matches,reserves)==-1); // never hotbar source
            for(int count=0;count<=65;count++){
                matches[9]=true;reserves[9]=count;
                check((InventoryRules.emptySource(max,threshold,matches,reserves)==9)==(max>1 && count>threshold && count<=max));
            }
        }
        boolean[] exact=new boolean[36];int[] reserves=new int[36];exact[10]=exact[11]=true;reserves[10]=reserves[11]=64;
        check(InventoryRules.emptySource(64,8,exact,reserves)==10);exact[10]=false;check(InventoryRules.emptySource(64,8,exact,reserves)==11);
        invalid(()->InventoryRules.emptySource(64,0,exact,reserves));invalid(()->InventoryRules.emptySource(64,64,exact,reserves));
        // New six-area refill union: all threshold/current/max/order combinations,
        // deterministic main-first and tie behavior, empty-only hotbar fallback.
        for(int max:new int[]{1,16,64})for(int threshold=0;threshold<=63;threshold++)
            for(int current=0;current<=max;current++)for(boolean single:new boolean[]{false,true})
                for(boolean hotbar:new boolean[]{false,true})for(int order=0;order<2;order++){
                    boolean[] m=new boolean[36];int[] n=new int[36];
                    m[2]=m[9]=m[10]=m[35]=true;n[2]=max;n[9]=Math.max(1,max/2);n[10]=n[35]=max;
                    int minimum=max==1?0:current==0?threshold:Math.max(current,threshold);
                    int expected=-1;
                    if(current<=threshold && (max>1 || single && current==0)){
                        for(int i=9;i<36;i++)if(m[i] && n[i]>minimum && (expected<0 || (order==0?n[i]>n[expected]:n[i]<n[expected])))expected=i;
                    }
                    check(InventoryRules.refillSource(current,max,threshold,single,hotbar,order,m,n)==expected);
                    m[9]=m[10]=m[35]=false;
                    check(InventoryRules.refillSource(current,max,threshold,single,hotbar,order,m,n)==(current==0 && hotbar && (max==1?single:max>threshold)?2:-1));
                }
        invalid(()->InventoryRules.refillSource(0,64,0,false,false,2,new boolean[36],new int[36]));
        invalid(()->InventoryRules.refillSource(0,64,-1,false,false,0,new boolean[36],new int[36]));
        invalid(()->InventoryRules.refillSource(65,64,8,false,false,0,new boolean[36],new int[36]));
        var clock=new dev.unknownnova.core.features.combined.ToolInventoryRules.Gate();
        var request=new InventoryRules.Swap(9,1);
        check(!clock.ready(request,100,40,40,bound->0));check(!clock.ready(request,139,40,40,bound->0));check(clock.ready(request,140,40,40,bound->0));
        clock.reset();check(clock.ready(request,140,0,0,bound->0));
        clock.reset();check(!clock.ready(request,200,40,40,bound->0));clock.reset();check(!clock.ready(request,239,40,40,bound->0));check(!clock.ready(request,240,40,40,bound->0));check(clock.ready(request,279,40,40,bound->0));
        // Offhand Smart/Strict is a policy, not explosion/fall/server safety prediction.
        for(int policy=1;policy<=2;policy++)for(int hp=0;hp<=40;hp++)for(int absorb=0;absorb<=12;absorb++)
            for(int threshold=0;threshold<=36;threshold++)for(int flags=0;flags<16;flags++){
                boolean e=(flags&1)!=0,f=(flags&2)!=0,a=(flags&4)!=0,m=(flags&8)!=0;
                check(InventoryRules.wantsTotem(policy,hp,absorb,threshold,e,f,a,m)==(policy==1 || hp+absorb<=threshold || e&&f || a&&m));
            }
        check(InventoryRules.wantsTotem(2,9.5,.5,10,false,false,false,false));
        check(!InventoryRules.wantsTotem(2,9.5,.5001,10,false,false,false,false));
        for(double invalid:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1}){
            invalid(()->InventoryRules.wantsTotem(2,invalid,0,10,false,false,false,false));
            invalid(()->InventoryRules.wantsTotem(2,20,invalid,10,false,false,false,false));
            invalid(()->InventoryRules.wantsTotem(2,20,0,invalid,false,false,false,false));
        }
        invalid(()->InventoryRules.wantsTotem(0,20,0,10,false,false,false,false));invalid(()->InventoryRules.wantsTotem(3,20,0,10,false,false,false,false));
        for(int preferred=0;preferred<=4;preferred++)for(boolean danger:new boolean[]{false,true})for(boolean gap:new boolean[]{false,true})for(boolean sword:new boolean[]{false,true})check(InventoryRules.offhandChoice(danger,preferred,gap,sword)==(danger?5:gap&&sword?2:preferred));
        invalid(()->InventoryRules.offhandChoice(false,-1,false,false));invalid(()->InventoryRules.offhandChoice(false,5,false,false));
        var first=new InventoryRules.Swap(9,40);var second=new InventoryRules.Swap(10,0);var delay=new InventoryRules.Delay();
        check(!delay.ready(first,3));check(!delay.ready(first,3));check(delay.ready(first,3));
        check(!delay.ready(second,3));check(!delay.ready(null,3));check(!delay.ready(second,3));check(!delay.ready(second,3));check(delay.ready(second,3));
        delay.reset();check(!delay.ready(second,3));check(delay.ready(first,1));
        invalid(()->delay.ready(first,0));invalid(()->delay.ready(first,101));
        for(int ticks=1;ticks<=100;ticks++){delay.reset();for(int i=1;i<ticks;i++)check(!delay.ready(first,ticks));check(delay.ready(first,ticks));}
        var budget=new InventoryRules.Budget();int[] clicks={0};
        check(!budget.run(()->clicks[0]++));budget.beginTick();check(budget.run(()->clicks[0]++));check(!budget.run(()->clicks[0]++));check(clicks[0]==1);
        budget.beginTick();try{budget.run(()->{throw new IllegalStateException("Simulated click failure");});throw new AssertionError("Swallowed failure");}catch(IllegalStateException expected){checks++;}
        check(!budget.run(()->clicks[0]++));budget.beginTick();check(budget.run(()->clicks[0]++));budget.close();check(!budget.run(()->clicks[0]++));check(clicks[0]==2);
        var priorityDelay=new InventoryRules.Delay();var refillDelay=new InventoryRules.Delay();
        budget.beginTick();check(!priorityDelay.ready(first,2));check(!refillDelay.ready(second,2));
        budget.beginTick();check(priorityDelay.ready(first,2));check(budget.run(()->clicks[0]++));priorityDelay.reset();
        check(refillDelay.ready(second,2));check(!budget.run(()->clicks[0]++)); // Retain ready state on denial.
        budget.beginTick();check(!priorityDelay.ready(first,2));check(refillDelay.ready(second,2));check(budget.run(()->clicks[0]++));refillDelay.reset();
        var ticks=Setting.integer("ticks","Ticks",10,1,100);check(ticks.value()==10);
        ticks.set(100);check(ticks.value()==100);invalid(()->ticks.set(0));check(ticks.value()==100);
        ticks.reset();check(ticks.value()==10);invalid(()->Setting.integer("bad","Bad",1,2,1));
        System.out.println("PASS "+checks+" inventory planner/guard/budget checks; NOT actual world/inventory/server swap acceptance");
    }
}
