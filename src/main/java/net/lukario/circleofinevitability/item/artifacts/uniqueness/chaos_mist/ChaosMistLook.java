package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * How the Mist Sphere looks: its fog follows its holder's Gray bar, and it churns while its holder is mist or weaving
 * the Vortex. Server and client.
 *
 * The Gray bar lives on the server (GrayBar, part 1), and other players' games never see it, so once a second the
 * server paints every sphere a player carries (paint(stack, gray, vortex, mist); it only touches the stack when what it
 * shows changed, the bar in steps of STEP). The stack keeps it in custom_model_data: float 0 = the Gray shown (0..100),
 * flag 0 = the Vortex is woven, flag 1 = its holder is white mist, colour 0 = the fog's colour (pale white, turning
 * pearl gray the fuller the bar), colour 1 = the glow at its heart. client/chaos_mist/ChaosMistSphere reads them for
 * the sphere drawn in the hand (more fog the fuller the bar, a brighter heart, the fog racing in the Vortex);
 * items/chaos_mist.json tints the 3D model's fog with colour 0.
 *
 * ChaosMistFx.Hooks gives the bar and the two states (wired by part 1 in ChaosMistWiring), so this class needs no other
 * part to build. ChaosMistFx repaints at once when mist form or the Vortex starts or ends.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ChaosMistLook {

    /** The Uniqueness's id (ChaosMist.ID). */
    public static final String ID = "chaos_mist";
    /** The bar level the sphere shows is rounded to this many points, so the stack changes now and then, not often. */
    public static final int STEP = 10;
    /** How often the server repaints the spheres a player carries (ticks). */
    public static final int PAINT_EVERY = 20;
    /** The bar's top. */
    public static final int FULL = 100;

    /** Fog: pale white with an empty bar, pearl gray with a full one. RGB. */
    public static final int FOG_PLAIN = 0xF4F5F9, FOG_FULL = 0xC6CAD6;
    /** The glow at the sphere's heart: a cool white, then pure white. RGB. */
    public static final int GLOW_PLAIN = 0xDCE2F0, GLOW_FULL = 0xFFFFFF;

    private ChaosMistLook() {}

    /** True for the Mist Sphere. */
    public static boolean isSphere(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof UniquenessItem item
                && item.uniqueness() != null && ID.equals(item.uniqueness().id());
    }

    // ---- colours (plain maths; tools/model_gen/chaos_mist/preview.py copies them)

    /** 'gray' rounded to the level the sphere shows (0..FULL, in steps of STEP). */
    public static int shown(double gray) {
        if (!(gray > 0)) return 0;
        return (int) Math.min(FULL, Math.round(gray / STEP) * STEP);
    }

    /** The fog's colour (RGB) for this much Gray. */
    public static int fogColour(double gray) {
        return mix(FOG_PLAIN, FOG_FULL, share(gray));
    }

    /** The heart's glow colour (RGB) for this much Gray. */
    public static int glowColour(double gray) {
        return mix(GLOW_PLAIN, GLOW_FULL, share(gray));
    }

    /** 0..1: how full the bar is. */
    public static float share(double gray) {
        return (float) Math.max(0, Math.min(1, (Double.isNaN(gray) ? 0 : gray) / FULL));
    }

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | g << 8 | bl;
    }

    // ---- the stack

    /** Shows 'gray' and the two states on the sphere; does nothing if it already shows them, or if it isn't the sphere. */
    public static void paint(ItemStack stack, double gray, boolean vortex, boolean mist) {
        if (!isSphere(stack)) return;
        int g = shown(gray);
        List<Float> floats = List.of((float) g);
        List<Boolean> flags = List.of(vortex, mist);
        List<Integer> colours = List.of(fogColour(g), glowColour(g));
        CustomModelData now = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (now != null && now.floats().equals(floats) && now.flags().equals(flags) && now.colors().equals(colours)) return;
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(floats, flags, List.of(), colours));
    }

    /** The Gray the sphere shows (0 when never painted). */
    public static int gray(ItemStack stack) {
        CustomModelData data = data(stack);
        return data == null || data.floats().isEmpty() ? 0 : Math.round(data.floats().get(0));
    }

    /** True while the sphere shows the Vortex woven. */
    public static boolean vortex(ItemStack stack) {
        return flag(stack, 0);
    }

    /** True while the sphere shows its holder as white mist. */
    public static boolean mist(ItemStack stack) {
        return flag(stack, 1);
    }

    /** The fog colour the sphere shows (RGB; pale white when never painted). */
    public static int shownFog(ItemStack stack) {
        CustomModelData data = data(stack);
        return data == null || data.colors().isEmpty() ? FOG_PLAIN : data.colors().get(0) & 0xFFFFFF;
    }

    /** The glow colour the sphere shows (RGB). */
    public static int shownGlow(ItemStack stack) {
        CustomModelData data = data(stack);
        return data == null || data.colors().size() < 2 ? GLOW_PLAIN : data.colors().get(1) & 0xFFFFFF;
    }

    private static boolean flag(ItemStack stack, int index) {
        CustomModelData data = data(stack);
        return data != null && data.flags().size() > index && Boolean.TRUE.equals(data.flags().get(index));
    }

    private static CustomModelData data(ItemStack stack) {
        return stack == null || !isSphere(stack) ? null : stack.get(DataComponents.CUSTOM_MODEL_DATA);
    }

    // ---- server: repaint once a second, and at once when a state changes (ChaosMistFx)

    /** Paints every sphere 'player' carries (hands and inventory) with their bar and states now. */
    public static void paintAll(Player player) {
        if (player == null) return;
        double gray = ChaosMistFx.Hooks.gray(player);
        boolean vortex = ChaosMistFx.Hooks.inVortex(player), mist = ChaosMistFx.Hooks.isMist(player);
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) paint(inventory.getItem(i), gray, vortex, mist);
        paint(player.getOffhandItem(), gray, vortex, mist);     // in case the off hand isn't one of the slots above
    }

    @SubscribeEvent
    public static void onChaosMistLookTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.isSpectator()) return;
        if ((player.level().getGameTime() + player.getId()) % PAINT_EVERY != 0) return;
        paintAll(player);
    }
}
