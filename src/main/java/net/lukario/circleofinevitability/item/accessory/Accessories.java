package net.lukario.circleofinevitability.item.accessory;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The accessory slots of every player: real inventory slots, shown left of the chestplate slot when the gold ring over the
 * off hand slot is clicked (client/accessory/AccessoryPanel). Saved with the player, dropped at death like the inventory,
 * seen by other players.
 *
 * <p>A new item for a slot that exists: add it to data/circle_of_inevitability/tags/item/accessory/&lt;slot&gt;.json, and let its
 * class implement Accessory if it should do something while worn.
 * <p>A new slot: a line here and in SLOTS (the panel grows by itself), its tag, its empty picture
 * (textures/gui/sprites/accessories/slot_&lt;id&gt;.png) and its name in lang (accessory.circle_of_inevitability.&lt;id&gt;).
 *
 * <pre>
 *   ItemStack pack = Accessories.worn(player, Accessories.BACK);      // ItemStack.EMPTY if none
 * </pre>
 * The guide: docs/ACCESSORIES.md
 */
public final class Accessories {

    /** On the back: backpacks. */
    public static final AccessoryType BACK = AccessoryType.of("back");

    /** On the belt: a revolver, drawn and put back with the belt key (Belt). */
    public static final AccessoryType BELT = AccessoryType.of("belt");

    /** Every slot, top to bottom in the panel. */
    public static final List<AccessoryType> SLOTS = List.of(BACK, BELT);

    /** Where the accessory slots begin in the inventory menu (vanilla's own are 0 to 45). */
    public static final int FIRST_MENU_SLOT = 46;

    private Accessories() {}

    /** Everything this player wears. Also right for other players on the client. */
    public static AccessoryContainer of(Player player) {
        return ((AccessoryHolder) player).coi$accessories();
    }

    /** What is worn in this slot (the stack itself, not a copy), or ItemStack.EMPTY. */
    public static ItemStack worn(Player player, AccessoryType slot) {
        return of(player).getItem(SLOTS.indexOf(slot));
    }

    public static void wear(Player player, AccessoryType slot, ItemStack stack) {
        of(player).setItem(SLOTS.indexOf(slot), stack);
    }
}
