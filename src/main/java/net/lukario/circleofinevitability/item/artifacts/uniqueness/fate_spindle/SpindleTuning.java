package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

/**
 * Every number of The Fate Spindle in one place, one section for each part (docs/FATE_SPINDLE_TUNING.md, part 10, lists
 * them for players). Plain statics, not final, so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used, times FateSpindle.power(player) where strength matters.
 * Each part owns its section and adds what it needs.
 */
public final class SpindleTuning {
    private SpindleTuning() {}

    // =========================
    // Part 1: core
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you... */
    public static float AWAKE_POWER = 1f, CARRIED_POWER = .5f;
    /** ...and this many times as much for a Beyonder of the Eternal Edict Pathway. */
    public static float OWN_POWER = 1.5f;
    /** Seconds after the last blow before the eye can be closed again. */
    public static int SEAL_CALM_SECONDS = 30;
    // (end of part 1)

    // =========================
    // Part 2: threads and sight
    // =========================
    // (end of part 2)

    // =========================
    // Part 3: weaving
    // =========================
    // (end of part 3)

    // =========================
    // Part 4: the Turning
    // =========================

    /** The work of each woman: threads gathered, weaves come true, judged. */
    public static int GATHERER_WORK = 9, WEAVER_WORK = 5, JUDGE_WORK = 3;
    /** Each full round makes every gift this much stronger, so many times at most... */
    public static float ROUND_STRONGER = .15f;
    public static int ROUNDS_MOST = 5;
    /** ...until so many seconds went by without a blow to or from a foe and without any of the women's work. */
    public static int ROUNDS_KEPT_SECONDS = 30;
    /** The Gatherer's river: how far round the bearer it runs, and how far above and below their feet. */
    public static double RIVER_RADIUS = 24, RIVER_HIGH = 12, RIVER_DEEP = 8;
    /** Ticks between two threads it takes of one foe, divided by the gift, but never less than the second number. */
    public static int RIVER_GATHER_TICKS = 40, RIVER_GATHER_LEAST = 20;
    /** Blocks a tick it carries a foe or a boss, given again every 5 ticks (the pathway's great river: 0.3 and 0.08), times the gift up to the third. */
    public static double RIVER_DRIFT = .16, RIVER_DRIFT_BOSS = .05, RIVER_DRIFT_MOST = 1.8;
    /** Health a second for the bearer and each friend in it, times the gift. */
    public static float RIVER_HEALS = 1.5f;
    /** The Weaver: how likely one blow or shot sews, times the gift, and never likelier than the second. How many one foe carries: SEWN_MOST. */
    public static float SEW_CHANCE = .35f, SEW_CHANCE_MOST = .85f;
    /** The Judge: a boss that lost this share of its full health counts as one judged. */
    public static float JUDGE_BOSS_SHARE = .15f;
    // (end of part 4)

    // =========================
    // Part 5: the Edicts
    // =========================
    // (end of part 5)

    // =========================
    // Part 6: escaping death
    // =========================
    // (end of part 6)

    // =========================
    // Part 7: music and bending
    // =========================
    // (end of part 7)

    // =========================
    // Part 8: judgement
    // =========================
    // (end of part 8)

    // =========================
    // Part 10: downsides and prices
    // =========================
    // (end of part 10)
}
