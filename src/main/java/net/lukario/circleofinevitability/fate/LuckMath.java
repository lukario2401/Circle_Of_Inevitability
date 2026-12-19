package net.lukario.circleofinevitability.fate;

/**
 * Pure numbers for how the four fate bars (Luck, Hex, Fortune, Misfortune) bend other rolls. No game code, so
 * tools/tests/WheelOfFortuneOddsTest.java checks it without a game.
 *
 * Luck and Hex run 0 to 300 (200 before 2026-12-19). Every effect that used to cap at a reserve of 100 keeps its old numbers up to 100, and the
 * second hundred adds a little more on top (ramp), so nothing gets weaker and the Wheel of Fortune's bigger bars still
 * matter.
 *
 *   LuckMath.ramp(luck, .002, .2, .3)      // 0.2% a point up to 20% at 100, then up to 30% at 200
 *   LuckMath.mishapOdds(luck, hex)         // how much likelier a Misfortune mishap is (x0.5 .. x2)
 *   LuckMath.skew(tierRoll, net, true)     // a material roll pushed toward the best material past 100 net luck
 */
public final class LuckMath {
    /** The top of the Luck and Hex bars. */
    public static final double BAR = 300;   // luka 2026-12-19 (was 200)
    /** The old reserve limit, and the point where Luck starts giving small fortunes for free. */
    public static final double FULL = 100;

    private LuckMath() {}

    /** Linear 'perPoint' per point up to 'atFull' at 100, then linear on to 'atTop' at BAR (300). Never below 0. */
    public static double ramp(double value, double perPoint, double atFull, double atTop) {
        if (!Double.isFinite(value) || value <= 0) return 0;
        double low = Math.min(atFull, Math.min(value, FULL) * perPoint);
        if (value <= FULL) return low;
        return low + (atTop - atFull) * Math.min(1, (value - FULL) / (BAR - FULL));
    }

    /** A multiplier on a Misfortune mishap's chance: Hex makes mishaps likelier (x2 at 200), Luck rarer (x0.5 at 200). */
    public static double mishapOdds(double luck, double hex) {
        luck = clampBar(luck); hex = clampBar(hex);
        return Math.clamp(1 + hex / BAR - luck / (2 * BAR), .5, 2);
    }

    /** A multiplier on a creature's own good roll (a dodge, a resist): Luck up to x1.5, Hex down to x0.5. */
    public static double goodOdds(double luck, double hex) {
        luck = clampBar(luck); hex = clampBar(hex);
        return Math.clamp(1 + (luck - hex) / (2 * BAR), .5, 1.5);
    }

    /**
     * Past 100 net luck the Wheel's material roll leans toward the best (lucky) or worst (unlucky) material: at 200 the
     * roll is squared toward that end. Below 100 the roll is unchanged, so old odds stay exact.
     */
    public static double skew(double tierRoll, double net, boolean towardHigh) {
        if (!Double.isFinite(tierRoll) || tierRoll < 0 || tierRoll >= 1) throw new IllegalArgumentException("Invalid roll");
        double excess = Math.clamp((Math.abs(clampNet(net)) - FULL) / (BAR - FULL), 0, 1);
        if (excess == 0) return tierRoll;
        double power = 1 + excess;
        double out = towardHigh ? 1 - Math.pow(1 - tierRoll, power) : Math.pow(tierRoll, power);
        return Math.min(Math.nextDown(1d), Math.max(0, out));
    }

    /** How much a roll spends: a lucky Wheel result spends Luck, an unlucky one spends Hex, Gold spends nothing. */
    public static double rollCost(int tier) {
        if (tier < 0 || tier > 6) throw new IllegalArgumentException("Invalid tier");
        return Math.abs(tier - 3);
    }

    public static double clampBar(double value) {
        return Double.isFinite(value) ? Math.clamp(value, 0, BAR) : 0;
    }

    public static double clampNet(double value) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Luck must be finite");
        return Math.clamp(value, -BAR, BAR);
    }
}
