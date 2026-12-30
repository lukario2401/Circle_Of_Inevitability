package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One accessory slot in the player's inventory menu (added by client/mixin/AccessoryMenuMixin). */
public final class AccessorySlot extends Slot {

    /** Rows before the panel starts another column to the left. */
    private static final int ROWS = 6;

    /** Client: the panel is open now (AccessoryPanel). A shut slot is neither drawn nor clickable. */
    public static boolean shown;

    private final AccessoryType type;
    private final Player owner;

    public AccessorySlot(Player owner, int index) {
        super(Accessories.of(owner), index, x(index), y(index, 26));
        this.type = Accessories.SLOTS.get(index);
        this.owner = owner;
    }

    /** Left of the inventory's own edge, one column of slots after another. */
    public static int x(int index) {
        return -21 - index / ROWS * 18;
    }

    /** The first slot is level with the chestplate slot (at 'chestY' on this screen). */
    public static int y(int index, int chestY) {
        return chestY + index % ROWS * 18;
    }

    public AccessoryType type() {
        return type;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return type.fits(stack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean isActive() {
        return !owner.level().isClientSide() || shown;
    }

    @Override
    public Identifier getNoItemIcon() {
        return type.emptyIcon();
    }
}
