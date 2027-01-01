package net.lukario.circleofinevitability.item.spirit_forge;

/**
 * What a Paragon's pathway is worth at the Spirit Forge: one number, 'help', from 0 (no Paragon) to almost 1, and what each step makes of
 * it. It goes by how far the smith stands above the ingot (SequenceGap.weighted): on an ingot of their own Sequence it is moderate, on a
 * weaker one a lot, on a stronger one a little. Who is helped and by how much: Craftsman. No Minecraft in here.
 *
 *   float help = SmithHelp.help(SequenceGap.weighted(7, 8));   // .725
 *   half *= SmithHelp.bandWider(help);                         // every effect leaves things as they are at help 0
 */
public final class SmithHelp {

    // ---- the curve
    /** On an ingot of the smith's own Sequence. */
    public static float EVEN = .5f;
    /** For each step the smith is stronger, what is missing to 1 is multiplied by this. */
    public static float STRONGER = .55f;
    /** For each step the ingot is stronger, the help is multiplied by this, down to LEAST: every Paragon is helped a bit. */
    public static float WEAKER = .65f, LEAST = .05f;

    // ---- the effects, each at help 1
    /** Crucible: the band is so much wider, drifts so much less far, and the smelt is so much shorter. */
    public static float BAND_WIDER = .7f, DRIFT_SLOWER = .6f, SMELT_SHORTER = .3f;
    /** Anvil (and in the hand): metal cools so much slower, and there are so many more strikes. */
    public static float COOLS_SLOWER = .6f, MORE_STRIKES = .5f;
    /** Basin: the steam pulls so much less, and the blade tips so much less by itself. With much more of the second a blade needs no holding. */
    public static float PULLS_LESS = .4f, TIPS_LESS = .1f;
    /** Altar: the runes come so much slower, and wrong ones and the spirituality cost so much less. */
    public static float SLOWER_BEAT = .6f, WRONG_COSTS_LESS = .5f, SPIRITUALITY_LESS = .4f;
    /** Everywhere: mistakes that are forgiven before the work fails, rounded down. */
    public static float MISTAKES = 3;

    // ---- its words
    public static float A_LOT = .65f, MODERATE = .4f, A_LITTLE = .17f;

    private SmithHelp() {}

    /** @param lead how far the smith stands above the ingot, in weighted steps; below 0 when the ingot is the stronger */
    public static float help(double lead) {
        double help = lead > 0 ? 1 - (1 - EVEN) * Math.pow(STRONGER, lead) : EVEN * Math.pow(WEAKER, -lead);
        return (float) Math.max(LEAST, help);
    }

    // ---- 1 crucible: each of these is what a number is multiplied by
    public static float bandWider(float help) { return 1 + BAND_WIDER * help; }
    /** For how far the band drifts from its middle. */
    public static float driftSlower(float help) { return 1 - DRIFT_SLOWER * help; }
    public static float smeltShorter(float help) { return 1 - SMELT_SHORTER * help; }

    // ---- 2 anvil
    /** For the speed of cooling. */
    public static float cooling(float help) { return 1 - COOLS_SLOWER * help; }
    public static float strikes(float help) { return 1 + MORE_STRIKES * help; }

    // ---- 3 basin
    public static float pull(float help) { return 1 - PULLS_LESS * help; }
    public static float tips(float help) { return 1 - TIPS_LESS * help; }

    // ---- 4 altar
    /** For the ticks between two runes. */
    public static float beat(float help) { return 1 + SLOWER_BEAT * help; }
    public static float wrongCosts(float help) { return 1 - WRONG_COSTS_LESS * help; }
    public static float spirituality(float help) { return 1 - SPIRITUALITY_LESS * help; }

    /** How many mistakes each step forgives on top of everybody's. */
    public static int extraMistakes(float help) { return (int) (MISTAKES * help); }

    /** "lot", "moderate", "little" or "barely", the end of a language key; "" for no help at all. */
    public static String level(float help) {
        return help <= 0 ? "" : help >= A_LOT ? "lot" : help >= MODERATE ? "moderate" : help >= A_LITTLE ? "little" : "barely";
    }
}
