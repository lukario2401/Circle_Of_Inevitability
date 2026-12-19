package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * How the Wheel of Fortune's die looks: its colour follows its holder's Luck and Hex bars. Server and client.
 *
 * Colour: the bars live on the server (fate/FortuneBars), so once a second the server paints every die a player
 * carries (paint(stack, luck, hex); it only touches the stack when the shown level changed, in steps of STEP). The
 * stack keeps it in custom_model_data: float 0 = Luck shown, float 1 = Hex shown, colour 0 = the body tint, colour 1 =
 * the pip colour. The ivory turns toward gold the more Luck, toward a dark violet the more Hex (both high: a dusky
 * bronze); the pips glow blood red, brighter with Luck, darker with Hex. The body is bone white with black edges (luka). items/wheel_of_fortune.json tints the item model
 * with those two colours; client/wheel_of_fortune/WheelOfFortuneDie reads them for the die drawn in the hand. Every
 * roll repaints at once too (WheelOfFortuneWiring, part 7), so a roll's Luck or Hex shows as the die lands.
 *
 * Rolls themselves reach the clients through WheelRollPacket (WheelOfFortune.onRoll -> WheelRollPacket.send), which
 * client/wheel_of_fortune/ClientDieRolls listens to for the toss-and-land animation.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WheelOfFortuneLook {

    /** The bar levels the die shows are rounded to this many points, so the stack changes now and then, not often. */
    public static final int STEP = 10;
    /** How often the server repaints the dice a player carries (ticks). */
    public static final int PAINT_EVERY = 20;
    /** Luck and Hex at which the colour is at its strongest (the bars' top). */
    public static final int FULL = 300;

    /** Body: bone white as painted (white tint), toward gold with Luck, dark violet with Hex. RGB. */
    public static final int IVORY = 0xFFFFFF, GOLD = 0xFFC94A, VIOLET = 0x7B4BB8;
    /** Pips (luka 2026-12-19: blood red): blood red, a brighter crimson with Luck, a deep dried-blood red with Hex. RGB. */
    public static final int PIP_PLAIN = 0x8A0A0A, PIP_LUCK = 0xD4141E, PIP_HEX = 0x4E0410;
    /**
     * How far toward gold / violet the bone white body goes at full Luck / Hex, and how much darker full Hex makes it.
     * Kept light so the die still reads as bone (its black edges and red pips are painted, not tinted toward these).
     */
    public static final float GOLD_SHARE = .45f, VIOLET_SHARE = .5f, HEX_DARKEN = .25f;

    private WheelOfFortuneLook() {}

    /** True for the Wheel of Fortune's die. */
    public static boolean isDie(ItemStack stack) {
        return stack != null && !stack.isEmpty() && WheelOfFortune.isDie(stack);
    }

    // ---- colours (plain maths; tools/model_gen/wheel_of_fortune/preview.py copies them)

    /** 'luck' rounded to the level the die shows (0..FULL, in steps of STEP). */
    public static int shown(double luck) {
        if (!(luck > 0)) return 0;
        return (int) Math.min(FULL, Math.round(luck / STEP) * STEP);
    }

    /** The body tint (RGB) for this much Luck and Hex. */
    public static int bodyColour(double luck, double hex) {
        float l = share(luck), h = share(hex);
        int c = mix(IVORY, GOLD, GOLD_SHARE * l);
        c = mix(c, VIOLET, VIOLET_SHARE * h);
        return scale(c, 1 - HEX_DARKEN * h);
    }

    /** The pip colour (RGB) for this much Luck and Hex. */
    public static int pipColour(double luck, double hex) {
        float l = share(luck), h = share(hex);
        return mix(mix(PIP_PLAIN, PIP_LUCK, l), PIP_HEX, h);
    }

    /** 0..1: how strongly the bars show (the larger of Luck and Hex, of FULL). */
    public static float strength(double luck, double hex) {
        return Math.max(share(luck), share(hex));
    }

    private static float share(double value) {
        return (float) Math.max(0, Math.min(1, value / FULL));
    }

    private static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    private static int scale(int c, float f) {
        f = Math.max(0, Math.min(1, f));
        return Math.round((c >> 16 & 255) * f) << 16 | Math.round((c >> 8 & 255) * f) << 8 | Math.round((c & 255) * f);
    }

    // ---- the stack

    /** Shows 'luck' and 'hex' on the die; does nothing if it already shows them, or if it isn't the die. */
    public static void paint(ItemStack stack, double luck, double hex) {
        if (!isDie(stack)) return;
        int l = shown(luck), h = shown(hex);
        List<Float> floats = List.of((float) l, (float) h);
        List<Integer> colours = List.of(bodyColour(l, h), pipColour(l, h));
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now != null && now.floats().equals(floats) && now.colors().equals(colours)) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(floats, List.of(), List.of(), colours));
    }

    /** The Luck the die shows (0 when never painted). */
    public static int luck(ItemStack stack) {
        return shownFloat(stack, 0);
    }

    /** The Hex the die shows (0 when never painted). */
    public static int hex(ItemStack stack) {
        return shownFloat(stack, 1);
    }

    private static int shownFloat(ItemStack stack, int index) {
        CustomModelData data = stack == null ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.floats().size() <= index ? 0 : Math.round(data.floats().get(index));
    }

    /** The body tint the die shows (RGB; plain ivory when never painted). */
    public static int shownBody(ItemStack stack) {
        CustomModelData data = stack == null ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.colors().isEmpty() ? IVORY : data.colors().get(0) & 0xFFFFFF;
    }

    /** The pip colour the die shows (RGB; warm white when never painted). */
    public static int shownPips(ItemStack stack) {
        CustomModelData data = stack == null ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.colors().size() < 2 ? PIP_PLAIN : data.colors().get(1) & 0xFFFFFF;
    }

    // ---- server: repaint once a second and after every roll

    /** Paints every die 'player' carries (hands and inventory) with their bars now. */
    public static void paintAll(Player player) {
        double luck = FortuneBars.get(player, FortuneBars.Bar.LUCK), hex = FortuneBars.get(player, FortuneBars.Bar.HEX);
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) paint(inventory.getItem(i), luck, hex);
        paint(player.getOffhandItem(), luck, hex);              // in case the off hand isn't one of the slots above
    }

    @SubscribeEvent
    public static void onWheelOfFortuneLookTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.isSpectator()) return;
        if ((player.level().getGameTime() + player.getId()) % PAINT_EVERY != 0) return;
        paintAll(player);
    }
}
