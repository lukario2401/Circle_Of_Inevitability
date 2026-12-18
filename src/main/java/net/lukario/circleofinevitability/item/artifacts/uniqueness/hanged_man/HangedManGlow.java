package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.List;

/**
 * How brightly The Hanged Man's glove glows: the more souls it holds, the brighter and bluer its soul eye and the veins
 * under its leather (a dim ash teal when empty, a bright soul cyan at 33). Server and client.
 *
 * The count lives on the stack, so everyone who sees the glove sees the same glow: the server calls paint(stack,
 * souls) whenever it ticks the glove (it only touches the stack when the count changed). The stack keeps it in
 * custom_model_data: float 0 = souls held, colour 0 = the glow colour. items/hanged_man.json tints the eye and veins of
 * the item model with colour 0; client/hanged_man/HangedManGlove reads both for the glove drawn on the hand.
 */
public final class HangedManGlow {

    /** The item's id (registered by the Hanged Man's core as its Uniqueness id). */
    public static final String ITEM_ID = "hanged_man";
    /** Souls at which the glow is at its brightest (the glove's limit). */
    public static final int FULL = 33;
    /** The glow colour empty and full (RGB). */
    public static final int EMPTY_COLOUR = 0x5E7F7C, FULL_COLOUR = 0x7CFFEE;

    private HangedManGlow() {}

    /** True for The Hanged Man's glove (by item id, so it works whatever class registers it). */
    public static boolean isGlove(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key != null && CircleOfInevitability.MOD_ID.equals(key.getNamespace()) && ITEM_ID.equals(key.getPath());
    }

    /** The glow colour (RGB) for this many souls. */
    public static int colour(int souls) {
        float t = Math.max(0, Math.min(FULL, souls)) / (float) FULL;
        int r = lerp(EMPTY_COLOUR >> 16 & 255, FULL_COLOUR >> 16 & 255, t);
        int g = lerp(EMPTY_COLOUR >> 8 & 255, FULL_COLOUR >> 8 & 255, t);
        int b = lerp(EMPTY_COLOUR & 255, FULL_COLOUR & 255, t);
        return r << 16 | g << 8 | b;
    }

    private static int lerp(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }

    /** Shows 'souls' on the glove (count and colour); does nothing if it already does, or if it isn't the glove. */
    public static void paint(ItemStack stack, int souls) {
        if (!isGlove(stack)) return;
        souls = Math.max(0, Math.min(FULL, souls));
        int rgb = colour(souls);
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now != null && now.floats().equals(List.of((float) souls)) && now.colors().equals(List.of(rgb))) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) souls), List.of(), List.of(), List.of(rgb)));
    }

    /** The souls the glove shows (0 when never painted). */
    public static int souls(ItemStack stack) {
        CustomModelData data = stack == null ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.floats().isEmpty() ? 0 : Math.round(data.floats().getFirst());
    }

    /** 0 (empty) .. 1 (full): how strongly it glows. */
    public static float level(ItemStack stack) {
        return Math.max(0, Math.min(FULL, souls(stack))) / (float) FULL;
    }

    /** The colour the glove shows (the empty colour when never painted). */
    public static int shownColour(ItemStack stack) {
        CustomModelData data = stack == null ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.colors().isEmpty() ? EMPTY_COLOUR : data.colors().getFirst();
    }
}
