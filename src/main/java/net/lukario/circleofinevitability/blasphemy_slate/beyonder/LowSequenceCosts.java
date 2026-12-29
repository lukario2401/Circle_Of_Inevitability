package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

/**
 * What the abilities of Sequence 9 and Sequence 8 cost, for every Pathway, so they fit the two smallest spirituality
 * pools (Beyonder.SEQUENCES: 300 at Sequence 9, 800 at Sequence 8). To make all of them cheaper or dearer, change the
 * number here. To move one ability to another tier, change the constant it uses in its own class.
 *
 *   static final int FLASK_COST = LowSequenceCosts.SEQ9_NORMAL;      // a new Sequence 9 ability
 *
 * Sequence 8 abilities that already cost 200 or less keep their own numbers.
 */
public final class LowSequenceCosts {

    // Sequence 9: a pool of 300
    /** Small tricks: ten casts from a full bar. */
    public static final int SEQ9_LIGHT = 30;
    /** The usual ability: six casts. */
    public static final int SEQ9_NORMAL = 45;
    /** Strong ones: four casts. */
    public static final int SEQ9_HEAVY = 75;
    /** The strongest: two casts. */
    public static final int SEQ9_GREAT = 150;

    // Sequence 8: a pool of 800
    /** The usual ability: six casts from a full bar. */
    public static final int SEQ8_NORMAL = 120;
    /** Strong ones: four casts. */
    public static final int SEQ8_HEAVY = 200;
    /** The strongest: one cast, with a little left. */
    public static final int SEQ8_GREAT = 600;

    private LowSequenceCosts() {}
}
