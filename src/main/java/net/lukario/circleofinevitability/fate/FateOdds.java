package net.lukario.circleofinevitability.fate;

import net.lukario.circleofinevitability.combat.Weighted;

/**
 * Material progression weights; live rolls additionally obey net luck (the Luck bar minus the Hex bar, -200..200).
 * Up to 100 net luck the chance of leaving Gold is the old one (1% a point). Past 100 the roll always leaves Gold and the
 * material leans toward Netherite (lucky) or Wood (unlucky): LuckMath.skew.
 */
public final class FateOdds {
    private FateOdds() {}
    // Emerald, Diamond, Netherite, indexed by sequence.
    private static final int[][] LUCKY_WEIGHTS = {
        {0,35,65}, {35,30,15}, {40,22,8}, {35,15,5},
        {20,8,2}, {20,8,2}, {20,8,2}, {20,8,2}, {10,4,1}, {10,4,1}
    };
    private static final int[] UNLUCKY_WEIGHTS = {20,30,50}; // Wood, Stone, Iron
    /** Magnitude is the percent chance of leaving Gold; sign chooses the side of the Wheel. */
    public static int outcome(int sequence, double luck, double biasRoll, double tierRoll) {
        if (sequence < 0 || sequence > 9 || !Double.isFinite(biasRoll) || biasRoll < 0 || biasRoll >= 1
                || !Double.isFinite(tierRoll) || tierRoll < 0 || tierRoll >= 1)
            throw new IllegalArgumentException("Invalid wheel roll");
        double reserve = LuckMath.clampNet(luck);
        if (Math.abs(reserve) <= biasRoll * LuckMath.FULL) return 3;
        // Retain the material progression within the lucky side. Negative luck must work at every sequence.
        int[] weights = reserve > 0 ? LUCKY_WEIGHTS[sequence] : UNLUCKY_WEIGHTS;
        int tier = Weighted.indexAt(weights, LuckMath.skew(tierRoll, reserve, reserve > 0));
        if (tier < 0) throw new IllegalStateException("Invalid Wheel distribution");
        return tier + (reserve > 0 ? 4 : 0);
    }
}
