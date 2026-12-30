package net.lukario.circleofinevitability.item.backpack;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.OpenItemMenu;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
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

/** An open backpack. Every change is written onto the backpack's stack at once. */
public final class BackpackMenu extends OpenItemMenu {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CircleOfInevitability.MOD_ID);

    /**
     * One for each tier (BackpackItem.ROWS), so the screen knows its rows without extra data (see OpenItemMenu).
     */
    public static final List<RegistryObject<MenuType<BackpackMenu>>> TYPES = new ArrayList<>();

    static {
        for (int i = 0; i < BackpackItem.ROWS.length; i++) {
            int tier = i + 1;
            TYPES.add(MENUS.register("backpack_" + tier, () -> new MenuType<>((id, inventory) ->
                    new BackpackMenu(id, inventory, tier, NOT_IN_INVENTORY, ItemStack.EMPTY, () -> ItemStack.EMPTY), FeatureFlags.VANILLA_SET)));
        }
    }

    private final int rows;
    private final Inside inside;

    BackpackMenu(int id, Inventory inventory, int tier, int ownSlot, ItemStack pack, Supplier<ItemStack> where) {
        super(TYPES.get(tier - 1).get(), id, ownSlot, pack, where);
        this.rows = BackpackItem.ROWS[tier - 1];
        this.inside = new Inside(this.rows * 9, pack);
        for (int i = 0; i < this.rows * 9; i++) addSlot(new Slot(inside, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(getContainerSlot(), stack);
            }
        });
        addInventory(inventory, 31 + this.rows * 18);
    }

    public int rows() {
        return rows;
    }

    ItemStack pack() {
        return opened;
    }

    ItemStack takeOne(Predicate<ItemStack> wanted) {
        for (int i = 0; i < inside.getContainerSize(); i++)
            if (!inside.getItem(i).isEmpty() && wanted.test(inside.getItem(i))) return inside.removeItem(i, 1);
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer user) BackpackItem.sound(user, ModSounds.BACKPACK_CLOSE.get());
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
