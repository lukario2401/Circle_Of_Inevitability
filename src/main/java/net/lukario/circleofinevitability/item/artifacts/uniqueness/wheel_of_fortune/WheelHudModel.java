package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.fate.FortuneBars;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Everything the Wheel of Fortune HUD (client/wheel_of_fortune/WheelOfFortuneHud) decides, kept free of client classes
 * so game tests can check it on the server: when the bars show and how bright, how full each one is drawn, which marks
 * make a bar flash, what each rolled face means and how the roll popup tumbles and fades.
 *
 * Bars are by index, in the order of FortuneBars.Bar: 0 Luck, 1 Hex, 2 Fortune, 3 Misfortune.
 */
public final class WheelHudModel {

    public static final int LUCK = 0, HEX = 1, FORTUNE = 2, MISFORTUNE = 3, BARS = 4;
    public static final String[] LABELS = {"Luck", "Hex", "Fortune", "Misfortune"};
    /** Each bar's top, from FortuneBars.Bar (Luck and Hex 300, Fortune and Misfortune 100). */
    public static final double[] MAX = {FortuneBars.Bar.LUCK.max, FortuneBars.Bar.HEX.max,
            FortuneBars.Bar.FORTUNE.max, FortuneBars.Bar.MISFORTUNE.max};

    /** Bar fill colours (ARGB): gold Luck, violet Hex, green Fortune, red Misfortune. */
    public static final int[] COLOURS = {0xFFE8B83A, 0xFF9150D8, 0xFF5CCB7A, 0xFFC8443C};
    /** The lighter top edge of each fill. */
    public static final int[] HIGHLIGHTS = {0xFFFFE08A, 0xFFC79BFF, 0xFFA8F0BC, 0xFFF08A80};

    /**
     * The marks on each bar. Crossing one upward flashes the bar. Luck: 100 constant small fortunes, 150 envy
     * (Misfortune fills twice as fast), 300 full. Hex: 100 starts filling Misfortune, 300 full. Fortune and
     * Misfortune are levels 0..100: 10 is the old worst curse (or best blessing), 50 and 100 are far past it.
     * They never go off on the die holder (luka 2026-12-19); they are only for giving and cashing in.
     */
    public static final double[][] MARKS = {{100, 150, 300}, {100, 300}, {10, 50, 100}, {10, 50, 100}};

    /** A Fortune or Misfortune drop this big in one update (given away or cashed in) flashes the bar as spent. */
    public static final double SPENT_DROP = 2.5;

    /** How long a flash lasts, and how many times it pulses in that time. */
    public static final int FLASH_TICKS = 30, FLASH_PULSES = 3;

    /** The roll popup: tumbling faces for the first TUMBLE_TICKS, then the face that came up, fading over FADE_TICKS. */
    public static final int POPUP_TICKS = 60, TUMBLE_TICKS = 10, FADE_TICKS = 15;

    /** Hidden: no die on you. Dim: the die is only carried (dormant). Full: the die is in either hand. */
    public enum Mode { HIDDEN, DIM, FULL }

    private WheelHudModel() {}

    /** The bar a FortuneBars.Bar is drawn as. */
    public static int index(FortuneBars.Bar bar) {
        return bar.ordinal();
    }

    /** True if this stack is the die. */
    public static boolean isDie(ItemStack stack) {
        return stack != null && !stack.isEmpty() && WheelOfFortune.isDie(stack);
    }

    /** The die is in the main or off hand. Client and server. */
    public static boolean held(Player player) {
        return WheelOfFortune.awake(player);
    }

    /** The die is anywhere on the player (hands, hotbar, inventory, armour slots). Client and server. */
    public static boolean carried(Player player) {
        return WheelOfFortune.onPlayer(player);
    }

    public static Mode mode(boolean held, boolean carried) {
        return held ? Mode.FULL : carried ? Mode.DIM : Mode.HIDDEN;
    }

    public static Mode mode(Player player) {
        return mode(held(player), carried(player));
    }

    /** How many of width pixels a bar fills for this value (clamped to the bar). A value above 0 shows at least 1. */
    public static int fill(int bar, double value, int width) {
        double fraction = Math.max(0, Math.min(1, value / MAX[bar]));
        int pixels = (int) Math.round(fraction * width);
        return value > 0 && pixels == 0 ? 1 : pixels;
    }

    /** Where a mark sits along a bar of this width. */
    public static int markAt(int bar, double mark, int width) {
        return (int) Math.round(Math.max(0, Math.min(1, mark / MAX[bar])) * width);
    }

    /** The highest mark this bar went up past between two updates, or -1. */
    public static double crossed(int bar, double before, double after) {
        double passed = -1;
        for (double mark : MARKS[bar]) if (before < mark && after >= mark) passed = mark;
        return passed;
    }

    /** True if a lump of Fortune or Misfortune just left the bar (given away or cashed in). */
    public static boolean spent(int bar, double before, double after) {
        return (bar == FORTUNE || bar == MISFORTUNE) && before - after >= SPENT_DROP;
    }

    /** What a flash says beside the bar, for the mark crossed (or spent = true). */
    public static String flashText(int bar, double mark, boolean spent) {
        if (spent) return "Spent";
        if (bar == LUCK) return mark >= 300 ? "Full" : mark >= 150 ? "Envy" : "Blessed";
        if (bar == HEX) return mark >= 300 ? "Full" : "Spreading";
        if (bar == FORTUNE) return mark >= 100 ? "Chosen" : mark >= 50 ? "Golden" : "Blessed";
        return mark >= 100 ? "Annihilation" : mark >= 50 ? "Doomed" : "Very bad";
    }

    /** 0..1 brightness of a flash this many ticks old: FLASH_PULSES bright pulses, gone after FLASH_TICKS. */
    public static float flash(int age) {
        if (age < 0 || age >= FLASH_TICKS) return 0;
        double phase = age * (FLASH_PULSES * 2 * Math.PI) / FLASH_TICKS;
        float pulse = (float) (0.5 - 0.5 * Math.cos(phase));
        return pulse * (1f - age / (float) FLASH_TICKS * 0.5f);
    }

    /** What a rolled face adds (WheelOfFortune.gift: 4-5 Luck, 6 Fortune, 1-2 Hex, 3 nothing). -1 for nothing. */
    public static int faceBar(int face) {
        WheelOfFortune.Gift gift = WheelOfFortune.gift(face);
        return gift == null ? -1 : index(gift.bar());
    }

    /** The popup's words for a face: "Rolled 5: Luck". */
    public static String faceText(int face) {
        int bar = faceBar(face);
        return "Rolled " + face + ": " + (bar < 0 ? "nothing" : LABELS[bar]);
    }

    /** The colour of a face's words (grey for 3). */
    public static int faceColour(int face) {
        int bar = faceBar(face);
        return bar < 0 ? 0xFFB8B8B8 : COLOURS[bar];
    }

    /** True while the popup should be drawn, this many ticks after the roll. */
    public static boolean popupShown(int age) {
        return age >= 0 && age < POPUP_TICKS;
    }

    /** The face drawn this many ticks after the roll: tumbling (a different face each 2 ticks, never the result) and then the result. */
    public static int shownFace(int face, int age, long seed) {
        if (age >= TUMBLE_TICKS) return face;
        int step = age / 2;
        int other = (int) Math.floorMod(seed * 31 + step * 7L + step * step, 5L) + 1;   // 1..5
        return other >= face ? other + 1 : other;                                       // skip the result
    }

    /** 0..1 opacity of the popup: full, then fading out over the last FADE_TICKS. */
    public static float popupAlpha(int age) {
        if (!popupShown(age)) return 0;
        int left = POPUP_TICKS - age;
        return left >= FADE_TICKS ? 1f : left / (float) FADE_TICKS;
    }

    /** The colour with its alpha multiplied by a (0..1). */
    public static int withAlpha(int argb, float a) {
        int alpha = Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, a)));
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    /** The colour mixed toward white by t (0..1), alpha kept. */
    public static int brighten(int argb, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r += Math.round((255 - r) * t);
        g += Math.round((255 - g) * t);
        b += Math.round((255 - b) * t);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** How a colour looks in this mode: dim halves its brightness and alpha. */
    public static int shade(int argb, Mode mode) {
        if (mode != Mode.DIM) return argb;
        int r = ((argb >> 16) & 0xFF) / 2, g = ((argb >> 8) & 0xFF) / 2, b = (argb & 0xFF) / 2;
        int a = ((argb >>> 24) & 0xFF) * 3 / 5;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Where each pip of a face sits on a 3 x 3 grid (0..8, row by row), the usual die layout.
     */
    public static int[] pips(int face) {
        return switch (face) {
            case 1 -> new int[]{4};
            case 2 -> new int[]{0, 8};
            case 3 -> new int[]{0, 4, 8};
            case 4 -> new int[]{0, 2, 6, 8};
            case 5 -> new int[]{0, 2, 4, 6, 8};
            case 6 -> new int[]{0, 2, 3, 5, 6, 8};
            default -> new int[0];
        };
    }
}
