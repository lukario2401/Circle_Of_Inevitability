package net.lukario.circleofinevitability.item.backpack;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * An open backpack. Every change is written onto the backpack's stack at once, and it shuts as soon as that stack is no longer
 * where it was opened, so nothing can be doubled or lost. The backpack itself cannot be moved while it is open.
 */
public final class BackpackMenu extends AbstractContainerMenu {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CircleOfInevitability.MOD_ID);

    /**
     * One for each tier (BackpackItem.ROWS), so the screen knows its rows without extra data. Forge's openMenu with extra data must not
     * be used here: its packet can be handled after the one with the contents, and then the backpack looks empty until a click.
     */
    public static final List<RegistryObject<MenuType<BackpackMenu>>> TYPES = new ArrayList<>();

    static {
        for (int i = 0; i < BackpackItem.ROWS.length; i++) {
            int tier = i + 1;
            TYPES.add(MENUS.register("backpack_" + tier, () -> new MenuType<>((id, inventory) ->
                    new BackpackMenu(id, inventory, tier, BackpackMenu.NOT_IN_INVENTORY, ItemStack.EMPTY, () -> ItemStack.EMPTY), FeatureFlags.VANILLA_SET)));
        }
    }

    /** It was opened off the back, not out of an inventory slot. */
    static final int NOT_IN_INVENTORY = -1;

    private final int rows;
    /** The inventory slot the backpack is in; the client is told it as menu data. */
    private final DataSlot ownSlot = addDataSlot(DataSlot.standalone());
    private final ItemStack pack;
    private final Supplier<ItemStack> where;
    private final Inside inside;

    BackpackMenu(int id, Inventory inventory, int tier, int ownSlot, ItemStack pack, Supplier<ItemStack> where) {
        super(TYPES.get(tier - 1).get(), id);
        this.rows = BackpackItem.ROWS[tier - 1];
        this.ownSlot.set(ownSlot);
        this.pack = pack;
        this.where = where;
        this.inside = new Inside(this.rows * 9, pack);
        for (int i = 0; i < this.rows * 9; i++) addSlot(new Slot(inside, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(getContainerSlot(), stack);
            }
        });
        int y = 31 + this.rows * 18;
        for (int i = 9; i < 36; i++) addSlot(new OwnSlot(inventory, i, 8 + i % 9 * 18, y + (i / 9 - 1) * 18));
        for (int i = 0; i < 9; i++) addSlot(new OwnSlot(inventory, i, 8 + i * 18, y + 58));
    }

    public int rows() {
        return rows;
    }

    ItemStack pack() {
        return pack;
    }

    ItemStack takeOne(Predicate<ItemStack> wanted) {
        for (int i = 0; i < inside.getContainerSize(); i++)
            if (!inside.getItem(i).isEmpty() && wanted.test(inside.getItem(i))) return inside.removeItem(i, 1);
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide() || player.isAlive() && !pack.isEmpty() && where.get() == pack;
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.SWAP && button == ownSlot.get()) return;       // the number key (or F) of the backpack's own slot
        super.clicked(slot, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        int size = rows * 9;
        if (index < size ? !moveItemStackTo(stack, size, slots.size(), true) : !moveItemStackTo(stack, 0, size, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer user) BackpackItem.sound(user, ModSounds.BACKPACK_CLOSE.get());
    }

    /** An inventory slot; the one the open backpack is in is locked. */
    private final class OwnSlot extends Slot {
        OwnSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return getContainerSlot() != ownSlot.get();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() != ownSlot.get();
        }
    }

    /** What is in the backpack, written back onto it at every change. */
    private static final class Inside extends SimpleContainer {
        private final ItemStack pack;
        private boolean filling = true;

        Inside(int size, ItemStack pack) {
            super(size);
            this.pack = pack;
            List<ItemStack> saved = BackpackItem.contents(pack).allItemsCopyStream().toList();
            for (int i = 0; i < Math.min(size, saved.size()); i++) setItem(i, saved.get(i));
            filling = false;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem().canFitInsideContainerItems();
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!filling && !pack.isEmpty()) pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
        }
    }
}
