package dev.unknownnova.fabric;

import dev.unknownnova.core.Setting;
import dev.unknownnova.core.features.combined.InventoryRules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Items;

import java.util.concurrent.ThreadLocalRandom;

final class TotemSequence {
    private static final int MAX_INVENTORY_SWAPS = 2;
    private static final int RETRY_COOLDOWN = 4;

    private enum Step { IDLE, INVENTORY_SWAP, INVENTORY_CLOSE, HOTBAR_SWAP, HOTBAR_RETURN }

    private final Options settings = new Options();
    final Options options(){return settings;}
    private final InventoryRules.Budget budget;
    private final Runnable attempt;
    private static TotemSequence instance;
    static boolean busy(){return instance!=null&&instance.ownsInventory();}
    static final class Options {
        final Setting<Integer> mode=Setting.choice("mode","Totem-Modus",0,java.util.List.of("Konservativ","Donut Inventar","Donut Hotbar")),
            hotbarSlot=Setting.integer("hotbar-slot","Reservierter Hotbar-Slot",1,1,9),
            reactionDelay=Setting.integer("reaction-delay","Reaktionszeit",0,0,10),
            swapDelay=Setting.integer("swap-delay","Swap-Wartezeit",1,1,10),
            closeDelay=Setting.integer("close-delay","Inventar-Schließen-Wartezeit",0,0,10),
            switchBackDelay=Setting.integer("switch-back-delay","Slot-Rückwechsel-Wartezeit",2,0,10),
            jitter=Setting.integer("jitter","Zufällige Zusatzticks",0,0,3);
        final Setting<Boolean> hotbarRefill=Setting.flag("hotbar-refill","Hotbar-Reserve auffüllen",false);
    }
    private LocalPlayer player;
    private ClientLevel level;
    private int activeMode = -1;
    private Step step = Step.IDLE;
    private InventoryScreen openedInventory;
    private boolean armed;
    private boolean inventoryBusy;
    private long tick;
    private long reactionAt = -1;
    private long readyAt;
    private long nextPass;
    private long confirmUntil;
    private int swaps;
    private int previousSlot = -1;
    private int totemSlot = -1;

    TotemSequence(InventoryRules.Budget budget,Runnable attempt) {this.budget=budget;this.attempt=attempt;instance=this;}

    boolean armed(){return armed;}
    String state(){return step.name();}
    public boolean ownsInventory() {
        return inventoryBusy;
    }

    public void tick(Minecraft client,boolean enabled) {
        inventoryBusy = false;
        if (client.player != player || client.level != level) {
            reset();
            player = client.player;
            level = client.level;
        }
        if (!enabled || player == null || !player.isAlive() || player.isSpectator()) {
            cancel(client);
            armed = false;
            confirmUntil = 0;
            nextPass = 0;
            return;
        }
        if (client.gameMode == null || level == null || client.getConnection() == null) return;
        tick++;

        if (hasOffhandTotem()) {
            armed = true;
            confirmUntil = 0;
        }
        if (FreecamModule.active()) {
            cancel(client);
            return;
        }
        if (step != Step.IDLE && activeMode != settings.mode.value()) cancel(client);
        if (!client.isWindowActive() || client.isPaused()) {
            inventoryBusy = step != Step.IDLE;
            return;
        }

        if (step == Step.IDLE) tryStart(client, settings);
        if (step == Step.IDLE) return;
        inventoryBusy = true;
        if (tick < readyAt) return;

        switch (step) {
            case INVENTORY_SWAP -> inventorySwap(client, settings);
            case HOTBAR_SWAP -> hotbarSwap(client, settings);
            case INVENTORY_CLOSE, HOTBAR_RETURN, IDLE -> { }
        }
        if (step == Step.INVENTORY_CLOSE && tick >= readyAt) finish(client);
        if (step == Step.HOTBAR_RETURN && tick >= readyAt && client.gui.screen() == null) finish(client);
    }

    public void disconnect(Minecraft client) {
        if (client.player == player) cancel(client);
        
        reset();
    }

    private void tryStart(Minecraft client, Options settings) {
        boolean hotbar = settings.mode.value() == 2;
        boolean canStart = hotbar ? client.gui.screen() == null && needsOffhand() && hotbarTotem() >= 0
                : !player.isCreative() && player.containerMenu == player.inventoryMenu
                        && (client.gui.screen() == null || client.gui.screen() instanceof InventoryScreen)
                        && player.inventoryMenu.getCarried().isEmpty() && inventoryAction(settings) != null;
        if (!canStart || tick < confirmUntil) {
            reactionAt = -1;
            return;
        }
        if (hotbar) inventoryBusy = true;
        if (reactionAt < 0) reactionAt = tick + delay(settings.reactionDelay.value(), settings);
        if (tick < reactionAt || tick < nextPass) return;

        activeMode = settings.mode.value();
        if (hotbar) {
            var inventory = player.getInventory();
            previousSlot = inventory.getSelectedSlot();
            totemSlot = hotbarTotem();
            inventory.setSelectedSlot(totemSlot);
            schedule(Step.HOTBAR_SWAP, settings.swapDelay.value(), settings);
        } else {
            if (client.gui.screen() == null) {
                openedInventory = new InventoryScreen(player);
                client.gui.setScreen(openedInventory);
            }
            schedule(Step.INVENTORY_SWAP, settings.swapDelay.value(), settings);
        }
    }

    private void inventorySwap(Minecraft client, Options settings) {
        if (!(client.gui.screen() instanceof InventoryScreen screen) || screen.getMenu() != player.inventoryMenu
                || player.containerMenu != player.inventoryMenu) {
            finish(client);
            return;
        }

        var menu = player.inventoryMenu;
        var action = inventoryAction(settings);
        if (action != null && menu.getCarried().isEmpty()) {
            int source = action.source();
            int menuSlot = Inventory.isHotbarSlot(source) ? InventoryMenu.USE_ROW_SLOT_START + source : source;
            if(!budget.run(()->{attempt.run();client.gameMode.handleContainerInput(menu.containerId, menuSlot, action.button(), ContainerInput.SWAP, player);}))return;
            swaps++;
            if (swaps < MAX_INVENTORY_SWAPS && inventoryAction(settings) != null) {
                schedule(Step.INVENTORY_SWAP, settings.swapDelay.value(), settings);
                return;
            }
        }
        schedule(Step.INVENTORY_CLOSE, settings.closeDelay.value(), settings);
    }

    private InventoryAction inventoryAction(Options settings) {
        var inventory = player.getInventory();
        int reserve = settings.hotbarRefill.value() ? settings.hotbarSlot.value() - 1 : -1;
        boolean refillOffhand = needsOffhand();
        boolean refillReserve = reserve >= 0 && !inventory.getItem(reserve).is(Items.TOTEM_OF_UNDYING);
        if (!refillOffhand && !refillReserve) return null;
        int main = mainInventoryTotem(inventory);
        if (refillOffhand) {
            if (main >= 0) return new InventoryAction(main, Inventory.SLOT_OFFHAND);
            for (int slot = 0; slot < 9; slot++) {
                if (slot != reserve && inventory.getItem(slot).is(Items.TOTEM_OF_UNDYING)) {
                    return new InventoryAction(slot, Inventory.SLOT_OFFHAND);
                }
            }
            if (reserve >= 0 && inventory.getItem(reserve).is(Items.TOTEM_OF_UNDYING)) {
                return new InventoryAction(reserve, Inventory.SLOT_OFFHAND);
            }
        }
        if (refillReserve && main >= 0) {
            return new InventoryAction(main, reserve);
        }
        return null;
    }

    private void hotbarSwap(Minecraft client, Options settings) {
        if (client.gui.screen() != null) return;
        var inventory = player.getInventory();
        if (!needsOffhand() || inventory.getSelectedSlot() != totemSlot || !player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
            finish(client);
            return;
        }

        // The slot has been selected for at least one tick, allowing vanilla to synchronize it before swapping.
        var connection = client.getConnection();
        if(!budget.run(()->{attempt.run();connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                BlockPos.ZERO, Direction.DOWN));}))return;
        var info = connection.getPlayerInfo(player.getUUID());
        int latency = info == null ? 0 : info.getLatency();
        confirmUntil = tick + Math.clamp(latency / 25 + 4, 10, 40);
        schedule(Step.HOTBAR_RETURN, settings.switchBackDelay.value(), settings);
    }

    private void finish(Minecraft client) {
        cancel(client);
        nextPass = tick + RETRY_COOLDOWN;
    }

    private void cancel(Minecraft client) {
        if (player != null) {
            if (openedInventory != null && client.gui.screen() == openedInventory
                    && player.inventoryMenu.getCarried().isEmpty()) player.closeContainer();
            var inventory = player.getInventory();
            if (previousSlot >= 0 && inventory.getSelectedSlot() == totemSlot) inventory.setSelectedSlot(previousSlot);
        }
        clearSequence();
    }

    private void reset() {
        player = null;
        level = null;
        armed = false;
        inventoryBusy = false;
        tick = nextPass = confirmUntil = 0;
        clearSequence();
    }

    private void clearSequence() {
        step = Step.IDLE;
        activeMode = -1;
        openedInventory = null;
        reactionAt = -1;
        swaps = 0;
        previousSlot = totemSlot = -1;
    }

    private boolean needsOffhand() {
        return armed && !hasOffhandTotem();
    }

    private boolean hasOffhandTotem() {
        return player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    private int hotbarTotem() {
        var inventory = player.getInventory();
        if (player.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) return inventory.getSelectedSlot();
        for (int slot = 0; slot < 9; slot++) {
            if (inventory.getItem(slot).is(Items.TOTEM_OF_UNDYING)) return slot;
        }
        return -1;
    }

    private static int mainInventoryTotem(Inventory inventory) {
        for (int slot = 9; slot < 36; slot++) {
            if (inventory.getItem(slot).is(Items.TOTEM_OF_UNDYING)) return slot;
        }
        return -1;
    }

    private void schedule(Step next, int ticks, Options settings) {
        step = next;
        readyAt = tick + delay(ticks, settings);
    }

    private static int delay(int ticks, Options settings) {
        return ticks + (settings.jitter.value() > 0 ? ThreadLocalRandom.current().nextInt(settings.jitter.value() + 1) : 0);
    }

    private record InventoryAction(int source, int button) {}
}
