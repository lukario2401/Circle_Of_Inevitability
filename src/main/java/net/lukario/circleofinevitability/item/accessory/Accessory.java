package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * An item that does something while it is worn in an accessory slot. Optional: any item in the slot's tag can be worn, this is
 * only for what it does there. Everything runs on the server. The guide: docs/ACCESSORIES.md
 */
public interface Accessory {

    /** Once a tick while it is worn. */
    default void wornTick(ServerPlayer player, ItemStack stack) {}

    /** It was put on. Also called when the player joins or respawns wearing it. */
    default void onEquipped(ServerPlayer player, ItemStack stack) {}

    /** It was taken off (or swapped, or dropped at death). 'stack' is a copy of what was worn. */
    default void onUnequipped(ServerPlayer player, ItemStack stack) {}

    /** True: the accessory key and a right click on its slot call use(...). */
    default boolean hasUse() { return false; }

    /** The accessory key was pressed, or its slot was right clicked. */
    default void use(ServerPlayer player, ItemStack stack) {}
}
