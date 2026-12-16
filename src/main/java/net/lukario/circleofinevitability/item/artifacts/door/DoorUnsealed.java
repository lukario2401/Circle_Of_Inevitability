package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraftforge.fml.common.Mod;

/**
 * The Door unsealed (door-unsealed/CONTRACT.md, part 1). The sealed key stays as it was; unsealed it takes one of two
 * forms, chosen from the first rows of its list (sneak + R):
 *   KEY    in your hand, built for damage
 *   PANTS  worn as leggings, built for defence
 *
 * SKELETON: this first version holds the contract's interface so the other nine parts can code against it. The form
 * rows, the 1.5 s swap and the leggings follow.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorUnsealed {

    public enum Form {
        SEALED("Sealed Key", DoorUniqueness.STARLIGHT_RGB),
        KEY("Unsealed Key", 0xE8F0FF),
        PANTS("Leggings of the Threshold", 0x7C8CFF);

        private final String title;
        private final int rgb;

        Form(String title, int rgb) {
            this.title = title;
            this.rgb = rgb;
        }

        public String title() { return title; }

        public int rgb() { return rgb; }

        public Component label() {
            return Component.literal(title).withStyle(s -> s.withColor(TextColor.fromRgb(rgb)));
        }

        static Form of(int ordinal) {
            Form[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : SEALED;
        }
    }

    /** The price of every Door downside while unsealed (DoorWatcher, DoorLostCoordinates, DoorWildCasting read it). */
    public static final float DOWNSIDE_SCALE = 1.5f;
    /** Ticks a change of form takes: no attacks, no blocking and no casts meanwhile. */
    public static final int SWAP_TICKS = 30;

    /** On the key's stack (custom data): the form it is in, and the change under way. */
    static final String FORM_TAG = "door_form", SWAP_TO = "door_swap_to", SWAP_UNTIL = "door_swap_until";

    private DoorUnsealed() {}

    // ---------- the contract

    /**
     * The form this player's key is in. A key in the leggings form counts only while worn in the leggings slot: taken
     * off, the leggings sleep, and the Door counts as sealed until they are worn again or changed back into the key.
     */
    public static Form form(Player p) {
        ItemStack key = keyStack(p);
        if (key.isEmpty()) return Form.SEALED;
        Form form = form(key);
        if (form == Form.PANTS && p.getItemBySlot(EquipmentSlot.LEGS) != key) return Form.SEALED;
        return form;
    }

    /** True while the Door is unsealed (form != SEALED). */
    public static boolean unsealed(Player p) {
        return form(p) != Form.SEALED;
    }

    /** True during the 1.5 s change of form: no attacks, no blocking, no casts. */
    public static boolean swapping(Player p) {
        ItemStack key = keyStack(p);
        return !key.isEmpty() && tag(key).getLongOr(SWAP_UNTIL, 0L) > p.level().getGameTime();
    }

    /** 1.0 sealed; DOWNSIDE_SCALE (1.5) unsealed: the stars notice faster, doors miss more, random casts come more. */
    public static float downsideScale(Player p) {
        return p != null && unsealed(p) ? DOWNSIDE_SCALE : 1f;
    }

    // ---------- the key's stack

    /** The form saved on this stack. */
    public static Form form(ItemStack stack) {
        return stack.isEmpty() ? Form.SEALED : Form.of(tag(stack).getIntOr(FORM_TAG, 0));
    }

    /** This player's key: worn as leggings first, then the hands, then the inventory, then the cursor. EMPTY: none. */
    public static ItemStack keyStack(Player p) {
        if (p == null) return ItemStack.EMPTY;
        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        if (DoorUniqueness.isKey(legs)) return legs;
        if (DoorUniqueness.isKey(p.getMainHandItem())) return p.getMainHandItem();
        if (DoorUniqueness.isKey(p.getOffhandItem())) return p.getOffhandItem();
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (DoorUniqueness.isKey(inventory.getItem(i))) return inventory.getItem(i);
        if (p.containerMenu != null && DoorUniqueness.isKey(p.containerMenu.getCarried())) return p.containerMenu.getCarried();
        return ItemStack.EMPTY;
    }

    static net.minecraft.nbt.CompoundTag tag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
}
