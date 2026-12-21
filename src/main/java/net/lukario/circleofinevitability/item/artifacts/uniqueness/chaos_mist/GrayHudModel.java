package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudModel;
import net.minecraft.world.entity.player.Player;

/**
 * What the Gray bar's HUD (client/chaos_mist/GrayBarHud) decides, kept on the common side so game tests can check it:
 * whether it shows, how full, its marks, its flash and where it sits.
 *
 * Hidden without the sphere on you, dimmed while it is only carried (dormant), bright in either hand. It flashes when
 * the bar reaches a mark (Vortex ready at the top) and when a lot is spent at once (the Vortex, a paid brokering).
 */
public final class GrayHudModel {
    /** Hidden: no sphere on you. Dim: only carried (dormant). Full: in either hand. Same as the die's HUD. */
    public enum Mode { HIDDEN, DIM, FULL }

    /** Fill (ARGB): ash gray to a pale mist white at the top edge. */
    public static final int COLOUR = 0xFF8C8F98, HIGHLIGHT = 0xFFE6E8EE, FULL_COLOUR = 0xFFF4F6FF;
    /** Marks on the bar: 15 (a paid brokering) and the top (the Vortex). */
    public static final double[] MARKS = {15};
    /** A drop this big in one update flashes the bar as spent. */
    public static final double SPENT_DROP = 10;
    /** The die's HUD panel (with its roll popup) is this tall: the Gray bar sits above it when both show. */
    public static final int ABOVE_WHEEL = 74;

    private GrayHudModel() {}

    public static Mode mode(boolean held, boolean carried) {
        return held ? Mode.FULL : carried ? Mode.DIM : Mode.HIDDEN;
    }

    public static Mode mode(Player player) {
        return mode(ChaosMist.awake(player), ChaosMist.onPlayer(player));
    }

    /** Pixels of a 'width' bar filled at 'value' (a sliver when above 0). */
    public static int fill(double value, int width) {
        double fraction = Math.max(0, Math.min(1, value / Math.max(1, ChaosMistTuning.GRAY_MAX)));
        int pixels = (int) Math.round(fraction * width);
        return value > 0 && pixels == 0 ? 1 : pixels;
    }

    /** True at the top: the Vortex can be woven. */
    public static boolean ready(double value) {
        return value >= ChaosMistTuning.GRAY_MAX;
    }

    /** The mark crossed going up from 'before' to 'now' (the top counts), or -1. */
    public static double crossed(double before, double now) {
        if (now <= before) return -1;
        if (before < ChaosMistTuning.GRAY_MAX && now >= ChaosMistTuning.GRAY_MAX) return ChaosMistTuning.GRAY_MAX;
        for (int i = MARKS.length - 1; i >= 0; i--) if (before < MARKS[i] && now >= MARKS[i]) return MARKS[i];
        return -1;
    }

    /** True when this update spent a lot at once. */
    public static boolean spent(double before, double now) {
        return before - now >= SPENT_DROP;
    }

    /** What the flash says. */
    public static String flashText(double mark, boolean spent) {
        if (spent) return "Gray spent";
        if (mark >= ChaosMistTuning.GRAY_MAX) return "Vortex ready";
        if (mark >= 0) return "Gray " + (int) mark;
        return "";
    }

    /** How far up the bar sits from the bottom edge: above the die's panel when the die's HUD shows too. */
    public static int liftAboveWheel(Player player) {
        return WheelHudModel.mode(player) == WheelHudModel.Mode.HIDDEN ? 0 : ABOVE_WHEEL;
    }

    /** The flash for 'age' ticks since it started (the die HUD's pulse). */
    public static float flash(int age) {
        return WheelHudModel.flash(age);
    }

    public static int shade(int argb, Mode mode) {
        return WheelHudModel.shade(argb, mode == Mode.DIM ? WheelHudModel.Mode.DIM : WheelHudModel.Mode.FULL);
    }

    public static int brighten(int argb, float t) {
        return WheelHudModel.brighten(argb, t);
    }

    public static int withAlpha(int argb, float a) {
        return WheelHudModel.withAlpha(argb, a);
    }
}
