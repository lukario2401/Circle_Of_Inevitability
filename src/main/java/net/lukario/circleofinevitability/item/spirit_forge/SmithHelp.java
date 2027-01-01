package net.lukario.circleofinevitability.item.spirit_forge;

/**
 * What a Paragon's pathway is worth at the Spirit Forge: one number, 'help', from 0 (no Paragon) to 4 (400%), and what each step makes of
 * it. It goes by how far the smith stands above the ingot (SequenceGap.weighted): on an ingot of their own Sequence it is moderate, on a
 * weaker one a lot, on a stronger one a little. Who is helped and by how much: Craftsman. No Minecraft in here.
 *
 *   float help = SmithHelp.help(SequenceGap.weighted(7, 8));   // 1.0
 *   half *= SmithHelp.bandWider(help);                         // every effect leaves things as they are at help 0
 */
public final class SmithHelp {

    // ---- the curve
    /** On an ingot of the smith's own Sequence. */
    public static float EVEN = .5f;
    /** For each step the smith is stronger, so much more help... */
    public static float PER_STEP = .5f;
    /** ...up to this: 400%. */
    public static float MOST = 4;
    /** For each step the ingot is stronger, the help is multiplied by this, down to LEAST: every Paragon is helped a bit. */
    public static float WEAKER = .65f, LEAST = .05f;

    // ---- the effects. What makes something bigger is added for each 100% of help; what makes it smaller divides it by 1 + this x help, so it never reaches nothing
    /** Crucible: the band is so much wider, drifts so much less far, and the smelt is so much shorter. */
    public static float BAND_WIDER = .7f, DRIFT_SLOWER = 6f / 7, SMELT_SHORTER = 6f / 17;
    /** Anvil (and in the hand): metal cools so much slower, and there are so many more strikes. */
    public static float COOLS_SLOWER = 6f / 7, MORE_STRIKES = .5f;
    /** Basin: the steam pulls so much less, and the blade tips so much less by itself. With much more of the second a blade needs no holding. */
    public static float PULLS_LESS = .5f, TIPS_LESS = 2f / 19;
    /** Altar: the runes come so much slower, and wrong ones and the spirituality cost so much less. */
    public static float SLOWER_BEAT = .6f, WRONG_COSTS_LESS = 2f / 3, SPIRITUALITY_LESS = .5f;
    /** Everywhere: mistakes that are forgiven before the work fails, rounded down. */
    public static float MISTAKES = 3;

    // ---- its words
    public static float A_LOT = .65f, MODERATE = .4f, A_LITTLE = .17f;

    private SmithHelp() {}

    /** @param lead how far the smith stands above the ingot, in weighted steps; below 0 when the ingot is the stronger */
    public static float help(double lead) {
        double help = lead > 0 ? Math.min(MOST, EVEN + PER_STEP * lead) : EVEN * Math.pow(WEAKER, -lead);
        return (float) Math.max(LEAST, help);
    }

    // ---- 1 crucible: each of these is what a number is multiplied by
    public static float bandWider(float help) { return 1 + BAND_WIDER * help; }
    /** For how far the band drifts from its middle. */
    public static float driftSlower(float help) { return less(DRIFT_SLOWER, help); }
    public static float smeltShorter(float help) { return less(SMELT_SHORTER, help); }

    // ---- 2 anvil
    /** For the speed of cooling. */
    public static float cooling(float help) { return less(COOLS_SLOWER, help); }
    public static float strikes(float help) { return 1 + MORE_STRIKES * help; }

    // ---- 3 basin
    public static float pull(float help) { return less(PULLS_LESS, help); }
    public static float tips(float help) { return less(TIPS_LESS, help); }

    // ---- 4 altar
    /** For the ticks between two runes. */
    public static float beat(float help) { return 1 + SLOWER_BEAT * help; }
    public static float wrongCosts(float help) { return less(WRONG_COSTS_LESS, help); }
    public static float spirituality(float help) { return less(SPIRITUALITY_LESS, help); }

    private static float less(float much, float help) { return 1 / (1 + much * help); }

    /** How many mistakes each step forgives on top of everybody's. */
    public static int extraMistakes(float help) { return (int) (MISTAKES * help); }

    /** "lot", "moderate", "little" or "barely", the end of a language key; "" for no help at all. */
    public static String level(float help) {
        return help <= 0 ? "" : help >= A_LOT ? "lot" : help >= MODERATE ? "moderate" : help >= A_LITTLE ? "little" : "barely";
    }
}
