package net.lukario.circleofinevitability.item;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/**
 * The menu of an item that is opened itself: a backpack, a revolver's cylinder. It shuts as soon as that item is no longer where it
 * was opened, and the item cannot be moved while it is open, so nothing can be doubled or lost.
 *
 * <p>A new one adds its own slots first (their changes are written onto 'opened' at once), then calls addInventory. Open it with
 * the vanilla player.openMenu(provider), not Forge's with extra data: that packet can be handled after the one with the contents,
 * and then the menu looks empty until a click.
 */
public abstract class OpenItemMenu extends AbstractContainerMenu {

    /** For 'ownSlot': it was not opened out of an inventory slot. */
    public static final int NOT_IN_INVENTORY = -1;

    /** The opened item; empty on the client. */
    protected final ItemStack opened;
    private final Supplier<ItemStack> where;
    /** The client is told it as menu data. */
    private final DataSlot ownSlot = addDataSlot(DataSlot.standalone());
    private int ownSlots;

    /** 'where' = the stack that is there now: once it is another one, the menu shuts. 'ownSlot' = its place in the inventory. */
    protected OpenItemMenu(MenuType<?> type, int id, int ownSlot, ItemStack opened, Supplier<ItemStack> where) {
        super(type, id);
        this.opened = opened;
        this.where = where;
        this.ownSlot.set(ownSlot);
    }

    /** The inventory slot it was opened from, on the client too; below 0: none. */
    protected final int ownSlot() {
        return ownSlot.get();
    }

    /** The opened item as this side knows it, the client too. Empty if it is not in an inventory slot there. */
    protected final ItemStack openedIn(Inventory inventory) {
        return !opened.isEmpty() || ownSlot.get() < 0 ? opened : inventory.getItem(ownSlot.get());
    }

    /** The player's inventory, with its first row at this y. */
    protected final void addInventory(Inventory inventory, int y) {
        ownSlots = slots.size();
        for (int i = 9; i < 36; i++) addSlot(new InventorySlot(inventory, i, 8 + i % 9 * 18, y + (i / 9 - 1) * 18));
        for (int i = 0; i < 9; i++) addSlot(new InventorySlot(inventory, i, 8 + i * 18, y + 58));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide() || player.isAlive() && !opened.isEmpty() && where.get() == opened;
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (!stillValid(player)) return;
        if (input == ContainerInput.SWAP && button == ownSlot.get()) return;       // the number key (or F) of the item's own slot
        if (slot >= 0 && slot < slots.size() && slots.get(slot) instanceof InventorySlot one && one.locked()) return;
        super.clicked(slot, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < ownSlots ? !moveItemStackTo(stack, ownSlots, slots.size(), true) : !moveItemStackTo(stack, 0, ownSlots, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    /** An inventory slot; the one the opened item is in is locked. */
    private final class InventorySlot extends Slot {
        InventorySlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        boolean locked() {
            return getContainerSlot() == ownSlot.get();
        }

        @Override
        public boolean mayPickup(Player player) {
            return !locked();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !locked();
        }
    }
}
