package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.List;

/**
 * The colours of the forged weapons, and how a stack shows what it is. Server and client.
 *
 * The item models (items/spirit_*.json) read custom_model_data: flag 0 = awake, string 0 = the hilt's id, colours 0 = the vein, 1 = its bright heart,
 * 2 = what the gray metal is multiplied by. Call paint(stack) whenever the component FORGED_WEAPON was set or changed.
 *
 * The same tables are in tools/model_gen/spirit_forge/forge_kit.py (VEINS, CORES, METALS): change both.
 */
public final class SpiritForgeLook {
    private SpiritForgeLook() {}

    //                                    Sequence 0         1         2         3         4         5         6         7         8         9
    private static final int[] VEINS =  {0xFFF3D0, 0xFFB020, 0xF0452A, 0xE8388F, 0xA04BF0, 0x5B66F2, 0x3FA2F0, 0x58C95A, 0x5FC9B4, 0x86A8D0};
    private static final int[] HEARTS = {0xFFFFFF, 0xFFF2B0, 0xFFD09A, 0xFFC4E2, 0xEBCBFF, 0xCBD2FF, 0xC4ECFF, 0xD2FFB8, 0xC6FFF0, 0xE4EEF6};

    /** What the gray of a blade is multiplied by (RGB). */
    public static int metalColour(IngotTier.Metal metal) {
        return switch (metal) {
            case IRON -> 0xFFFFFF;
            case DIAMOND -> 0xA8EFE8;
            case NETHERITE -> 0x77696F;
        };
    }

    /** The base metal that goes with an ingot of this Sequence. */
    public static IngotTier.Metal metalOf(int sequence) { return IngotTier.of(sequence).metal(); }

    /** The glowing vein (RGB) by the Sequence of the ingot; a number outside 0..9 is the nearest. */
    public static int vein(int sequence) { return VEINS[Math.clamp(sequence, 0, 9)]; }

    /** The bright middle of the vein (RGB). */
    public static int heart(int sequence) { return HEARTS[Math.clamp(sequence, 0, 9)]; }

    /** Tint 0, 1 and 2 of every model: vein, heart, metal (RGB). */
    public static List<Integer> colours(int sequence) {
        return List.of(vein(sequence), heart(sequence), metalColour(metalOf(sequence)));
    }

    /** Makes the stack look like what its FORGED_WEAPON says. Nothing happens to other items, or when it looks like that already. */
    public static void paint(ItemStack stack) {
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null) return;
        List<Boolean> flags = List.of(weapon.awake());
        List<String> strings = List.of(weapon.hilt().id());
        List<Integer> colours = colours(weapon.sequence());
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now != null && now.flags().equals(flags) && now.strings().equals(strings) && now.colors().equals(colours)) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(now == null ? List.of() : now.floats(), flags, strings, colours));
    }

    /** Between two colours (RGB), t 0..1. */
    static int mix(int from, int to, float t) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((from >> s & 255) + ((to >> s & 255) - (from >> s & 255)) * t) << s;
        return out;
    }
}
