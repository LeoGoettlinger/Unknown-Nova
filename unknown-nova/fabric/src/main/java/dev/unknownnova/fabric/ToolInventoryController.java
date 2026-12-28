package dev.unknownnova.fabric;

import dev.unknownnova.core.features.combined.InventoryRules;
import dev.unknownnova.core.features.combined.ToolInventoryRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/** Fixed first-source restore anchor, vanilla SWAP only. Other inventory tools
 * retain priority. All writes occur after the module tick, never from mining hooks.
 * Manual slot/menu/focus/world/settings changes abandon the lease, not stale writes. */
final class ToolInventoryController {
    private static ToolInventoryController owner;
    static boolean busy(){return owner!=null;}
    private final Minecraft mc;
    private final ToolInventoryRules.Gate gate=new ToolInventoryRules.Gate();
    private LocalPlayer player;
    private int first=-1,anchor=-1,requested=-1,expectedSelected=-1,lastActivity,lastTick=Integer.MIN_VALUE;
    private float yaw,pitch;
    private boolean rotating=true;
    private ItemStack original=ItemStack.EMPTY,tool=ItemStack.EMPTY,planned=ItemStack.EMPTY;
    private int plannedSource=-1,attempts,restores;
    ToolInventoryController(Minecraft mc){this.mc=mc;}
    boolean owns(){return first>=0;}
    int anchor(){return anchor;}
    int attempts(){return attempts;}int restores(){return restores;}
    void begin(){requested=-1;}
    /** Verify the entire two-slot restore lease continuously, not just before a click. */
    boolean observe(){
        if(player!=mc.player){reset();player=mc.player;}
        if(player==null)return false;
        if(lastTick!=player.tickCount){rotating=lastTick==Integer.MIN_VALUE || player.getYRot()!=yaw || player.getXRot()!=pitch;yaw=player.getYRot();pitch=player.getXRot();lastTick=player.tickCount;}
        if(owns() && (player.getInventory().getSelectedSlot()!=expectedSelected || !InventoryModules.sameStack(player.getInventory().getItem(first),original) || !sameTool(player.getInventory().getItem(anchor)))){reset();return false;}
        return true;
    }
    private boolean sameTool(ItemStack current){
        if(InventoryModules.sameStack(current,tool))return true;
        if(!tool.isDamageableItem() || !current.isDamageableItem() || current.getDamageValue()<tool.getDamageValue() || current.getDamageValue()>=current.getMaxDamage())return false;
        var aged=tool.copy();aged.setDamageValue(current.getDamageValue());
        if(!InventoryModules.sameStack(current,aged))return false;
        tool=current.copy();return true; // Only observed monotonic mining wear may change.
    }
    void selected(int slot){if(owns())expectedSelected=slot;}
    void request(int source){if(source<9||source>=36)throw new IllegalArgumentException("Inventory tool source");requested=source;touch();}
    void touch(){if(owns())lastActivity=mc.player.tickCount;}
    boolean constraints(boolean noMove,boolean noRotate,boolean notBreaking){
        boolean moving=mc.player.zza!=0 || mc.player.xxa!=0 || mc.options.keyJump.isDown();
        return ToolInventoryRules.constraints(moving,rotating,mc.options.keyAttack.isDown(),noMove,noRotate,notBreaking);
    }
    void finish(InventoryModules inventory,int startMin,int startMax,int clickMin,int clickMax,int quiet,boolean noMove,boolean noRotate,boolean notBreaking){
        if(!observe())return;
        if(!inventory.toolContextAllowed()){reset();return;}
        if(!ToolInventoryRules.range(startMin,startMax)||!ToolInventoryRules.range(clickMin,clickMax)||!constraints(noMove,noRotate,notBreaking)){gate.interrupt();return;}
        boolean returning=owns() && requested<0 && mc.player.tickCount-lastActivity>=quiet;
        if(requested<0 && !returning){gate.interrupt();return;}
        int source=returning?first:requested;
        int destination=anchor;
        if(destination<0){boolean[] empty=new boolean[9];for(int i=0;i<9;i++)empty[i]=mc.player.getInventory().getItem(i).isEmpty();destination=ToolInventoryRules.anchor(empty,mc.player.getInventory().getSelectedSlot());}
        // First source holds the original anchor. A request for it finishes the old
        // lease first; a subsequent tick may start a new, separately guarded lease.
        if(owns() && source==first)returning=true;
        var from=mc.player.getInventory().getItem(source).copy();var to=mc.player.getInventory().getItem(destination).copy();
        if(plannedSource!=source || !InventoryModules.sameStack(planned,from)){gate.interrupt();plannedSource=source;planned=from.copy();}
        long now=System.nanoTime()/1_000_000;
        if(!gate.ready(new InventoryRules.Swap(source,destination),now,owns()?0:startMin,owns()?0:startMax,bound->java.util.concurrent.ThreadLocalRandom.current().nextInt(bound)))return;
        if(!inventory.toolSwap(source,destination,from,to))return;
        attempts++;
        gate.clicked(now,clickMin,clickMax,bound->java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
        if(returning){restores++;clearLease();}
        else {
            if(!owns()){first=source;anchor=destination;original=to.copy();player=mc.player;expectedSelected=player.getInventory().getSelectedSlot();owner=this;}
            tool=from.copy();lastActivity=player.tickCount;
        }
        requested=-1;plannedSource=-1;
    }
    private void clearLease(){if(owner==this)owner=null;first=anchor=expectedSelected=-1;original=tool=ItemStack.EMPTY;}
    void reset(){clearLease();requested=plannedSource=-1;planned=ItemStack.EMPTY;gate.reset();player=null;lastTick=Integer.MIN_VALUE;}
}
