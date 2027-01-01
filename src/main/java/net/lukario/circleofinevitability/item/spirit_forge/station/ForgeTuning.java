package net.lukario.circleofinevitability.item.spirit_forge.station;

/**
 * Every number of the four Spirit Forge stations. Ticks unless it says otherwise; 20 are a second. Where a number depends on the
 * Sequence there are two: at Sequence 9 (_WEAK) and at Sequence 0 (_STRONG), and a straight line between them. What a
 * Paragon's help changes of them is in SmithHelp. No Minecraft in here.
 */
public final class ForgeTuning {

    // ---- the smith
    /** Further off than this nobody works at a station. Blocks. */
    public static final double NEAR = 8;
    /** Away for so long: the station is free for somebody else. */
    public static final int SMITH_LEAVES = 200;
    /** Between giving a thing and taking the next, so that a held button does not put back what it just took. */
    public static final int HANDS_REST = 8;

    // ---- heat, 0 (cold) to 1
    public static final float WHITE = .8f, ORANGE = .55f, RED = .3f;
    /** In this time a billet loses half its heat. */
    public static final float HALF_LIFE_ANVIL = 22 * 20, HALF_LIFE_CARRIED = 30 * 20;

    // ---- 1 crucible. Temperature is 0 to 100
    public static final int FUEL_MOST = 300 * 20, FUEL_COAL = 30 * 20, FUEL_COAL_BLOCK = 270 * 20, FUEL_BLAZE_ROD = 60 * 20;
    public static final float PUMP_AIR = .22f, AIR_FADES = .012f;
    public static final int PUMP_REST = 4;
    public static final float FIRE_BASE = 25, FIRE_AIR = 90, COLD = 5, FOLLOWS = .035f;
    public static final float BAND_CENTRE = 62, DRIFT_WEAK = 6, DRIFT_STRONG = 14, BAND_WEAK = 12, BAND_STRONG = 6;
    public static final float DRIFT_SLOW = 17 * 20, DRIFT_FAST = 10.3f * 20;
    public static final float SMELT_WEAK = 15 * 20, SMELT_STRONG = 28 * 20;
    public static final float BURNS_ABOVE = 4, BURN_TIME = 3 * 20, SPARED_TEMPERATURE = 40;
    /** A smelt that failed without ruining anything leaves faults on the ingot: so much of the time it needs at no help, on top of its own. */
    public static final float FAIL_FAULTS = .25f;
    /** After that the bellows rest: the button may still be down, and it must not begin the next smelt unseen. */
    public static final int FAIL_PAUSE = 16;
    /** A billet in the fire is as hot as the fire's temperature divided by this, and gets there by this share each tick. */
    public static final float REHEAT_AT = 62, REHEAT_FOLLOWS = .03f;
    /** From here on an empty hand takes a billet out of the fire instead of pumping. */
    public static final float HOT_ENOUGH = .95f;
    /** With nothing in it and nobody pumping, the fire is put out after this, and the rest of the fuel kept. */
    public static final int EMBERS = 60 * 20;
    public static final int SMELT_SYNC = 4;

    // ---- 2 anvil
    public static final int STRIKE_REST = 7;
    /** How near to the smith's look, as the server knows it, the spot must be that their client says they struck: the cosine of 35 degrees. */
    public static final double AIM_NEAR = .82;
    public static final int WHITE_MOVES = 2, RED_MOVES = 1, WHITE_RUNS = 3, RED_RUNS = 1;
    public static final int BAR_THICK = 4;
    public static final float SLACK_WEAK = 1.6f, SLACK_STRONG = 1.2f;
    /** So many strikes on cold metal crack a billet. That one and each further one, where they are forgiven, take COLD_COSTS off the score. */
    public static final int COLD_STRIKES = 3;
    public static final float COLD_COSTS = .15f;
    /** After "good enough" the anvil cannot be broken for this long: the button may still be down. */
    public static final int NO_BREAK = 20;

    // ---- 3 basin
    public static final int WATER_MOST = 3;
    public static final float QUENCH_WEAK = 8 * 20, QUENCH_STRONG = 14 * 20;
    public static final int QUENCH_EASE = 30;
    /** What pulls at the blade each tick, and how much faster it tips the further it leans. */
    public static final float PULL_WEAK = .020f, PULL_STRONG = .032f, TIPS_WEAK = .034f, TIPS_STRONG = .034f;
    /** Lean for each degree the smith's head turns. A turn of more than MOST_TURN in a tick was no turn of the head. */
    public static final float TURN = .03f, MOST_TURN = 60;
    /** From this Sequence on it also pulls forward and back. */
    public static final int PITCH_FROM = 6;
    public static final float LEAN_COSTS = 1.4f, FLAW = .25f;

    // ---- 4 altar
    public static final int RUNES = 5, FIRST_ROW = 3, LAST_ROW_WEAK = 5, LAST_ROW_STRONG = 9;
    public static final float BEAT_WEAK = 10, BEAT_STRONG = 6;
    /** Before the row is shown, and after the last rune of a round. */
    public static final int BREATH = 20;
    public static final int IDLE = 20 * 20;
    public static final int PRESS_REST = 3;
    public static final float SPIRITUALITY_SHARE = .25f;
    public static final int WRONG_RUNES = 3;
    public static final float WRONG_COSTS = .3f, AWAKEN_LEAST = .1f;
    public static final float BACKLASH = 6;
    /** From this Sequence of the ingot up it takes a Ritual Table, this near. */
    public static final int TABLE_FROM = 4, TABLE_NEAR = 4;
    /** Of block-bell tones, one for each rune: a pentatonic scale. */
    public static final float[] TONES = {.75f, .84f, .94f, 1.12f, 1.26f};

    // ---- quality: the average of the four scores, 0 to 1
    public static final float SOUND = .5f, FINE = .75f, MASTERWORK = .92f;

    private ForgeTuning() {}

    /** A number that goes in a straight line from 'weak' at Sequence 9 to 'strong' at Sequence 0. */
    public static float at(int sequence, float weak, float strong) {
        return weak + (strong - weak) * (9 - Math.min(9, Math.max(0, sequence))) / 9f;
    }

    public static float clamp(float value) { return Math.min(1, Math.max(0, value)); }
}
