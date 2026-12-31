package net.lukario.circleofinevitability.item.revolver;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.OpenItemMenu;
import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A revolver's open cylinder: one bullet for each chamber, in a ring, clockwise from the top. They are fired in that order; an empty
 * chamber between two is skipped. The ring follows the tier's number of chambers by itself (up to 8 fit).
 */
public final class CylinderMenu extends OpenItemMenu {

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CircleOfInevitability.MOD_ID);
    /** One for each tier (RevolverItem.TIERS). */
    public static final List<RegistryObject<MenuType<CylinderMenu>>> TYPES = new ArrayList<>();

    static {
        for (int i = 0; i < RevolverItem.TIERS.size(); i++) {
            int tier = i + 1;
            TYPES.add(MENUS.register("revolver_" + tier, () -> new MenuType<>((id, inventory) ->
                    new CylinderMenu(id, inventory, tier, NOT_IN_INVENTORY, ItemStack.EMPTY, () -> ItemStack.EMPTY), FeatureFlags.VANILLA_SET)));
        }
    }

    /** The middle of the cylinder on the screen, how far the chambers are from it, and the first row of the inventory. */
    public static final int CENTRE_X = 88, CENTRE_Y = 68, RING = 28, INVENTORY_Y = 130;

    /** For the slot: the gun hangs on the belt (the accessory slot). */
    public static final int ON_BELT = -2;

    public final int chambers;
    private final Player player;

    CylinderMenu(int id, Inventory inventory, int tier, int ownSlot, ItemStack gun, Supplier<ItemStack> where) {
        super(TYPES.get(tier - 1).get(), id, ownSlot, gun, where);
        this.chambers = RevolverItem.TIERS.get(tier - 1).chambers();
        this.player = inventory.player;
        Chambers inside = new Chambers();
        for (int i = 0; i < chambers; i++) addSlot(new Slot(inside, i, CENTRE_X - 8 + along(i, RING, true), CENTRE_Y - 8 + along(i, RING, false)) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return RevolverItem.isAmmo(stack);
            }
        });
        addInventory(inventory, INVENTORY_Y);
    }

    /** Where chamber i is, this far from the middle: across (x) or down (y). */
    public int along(int i, double far, boolean x) {
        double angle = 2 * Math.PI * i / chambers;
        return (int) Math.round(far * (x ? Math.sin(angle) : -Math.cos(angle)));
    }

    public ItemStack gun() {
        return ownSlot() == ON_BELT ? Accessories.worn(player, Accessories.BELT) : openedIn(player.getInventory());
    }

    /** On the server: the order its owner wants reloads to follow. */
    public void setOrder(ServerPlayer by, List<Item> order) {
        if (stillValid(by)) ReloadOrder.set(opened, order);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer user) RevolverItem.sound(user.level(), user, ModSounds.REVOLVER_RELOAD_CLOSE.get(), 0.7f);
    }

    /** What is in the chambers, written back onto the revolver at every change. */
    private final class Chambers extends SimpleContainer {
        private boolean filling = true;

        Chambers() {
            super(chambers);
            if (!opened.isEmpty()) {
                List<Item> loaded = RevolverItem.loaded(opened);
                for (int i = 0; i < Math.min(chambers, loaded.size()); i++) setItem(i, new ItemStack(loaded.get(i)));
            }
            filling = false;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (filling || opened.isEmpty()) return;
            List<Item> rounds = new ArrayList<>();
            for (ItemStack one : getItems()) if (!one.isEmpty()) rounds.add(one.getItem());
            boolean more = rounds.size() > RevolverItem.rounds(opened);
            RevolverItem.setLoaded(opened, rounds);
            if (more && player instanceof ServerPlayer user) RevolverItem.sound(user.level(), user, ModSounds.REVOLVER_RELOAD_ROUND.get(), 0.7f);
        }
    }
}
