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

    /** The Judge ends what is below this share of its health, and a boss that was already worn down below that. */
    public static float ENDS_BELOW = .1f, ENDS_BOSS_BELOW = .04f;
    /** Her free blade: so much of each blow goes past armour. This and ENDS_BELOW grow with each round of the Turning. */
    public static float HAND_PAST_ARMOUR = .5f;
    /** A stroke of its own (an edict broken three times): past armour; a boss loses at most this share of its full health... */
    public static float STROKE_DAMAGE = 60, STROKE_BOSS_SHARE = .12f;
    /** ...and that only once in so long, whoever strikes: until then this share (or a law it keeps breaking would end any boss). */
    public static float STROKE_BOSS_AGAIN = .02f;
    public static int STROKE_BOSS_EVERY_SECONDS = 20;
    /** Blade of Fate: past armour, so much more for each thread you hold of it, and what a boss loses at most. */
    public static float BLADE_DAMAGE = 80, BLADE_PER_THREAD = .1f, BLADE_BOSS_SHARE = .12f;
    public static double BLADE_RANGE = 24;
    public static int BLADE_NO_HEAL_SECONDS = 10, BLADE_EVERY_SECONDS = 25;
    /** The Last Edict: so many threads must be held of whose end is named (and are used up), how often, and what a boss loses instead of dying. */
    public static int LAST_EDICT_THREADS = 5, LAST_EDICT_EVERY_SECONDS = 600;
    public static float LAST_EDICT_BOSS_SHARE = .3f;
    // (end of part 8)

    // =========================
    // Part 10: downsides and prices
    // =========================

    /** Fate Debt (0 to 100), what each adds: a weave, a swap of fates, a web, a law spoken, a Symphony. Dormant: half. */
    public static float DEBT_WEAVE = 6, DEBT_SWAP = 12, DEBT_WEB = 10, DEBT_LAW = 8, DEBT_SYMPHONY = 8;
    /** Unsealed, all of it grows so many times as fast. */
    public static float DEBT_UNSEALED = 2;
    /** Full: so long until Fate collects, and the seconds left at which it warns. It counts only while the spindle is in hand. */
    public static int COLLECTS_AFTER_SECONDS = 60;
    public static final int[] COLLECTS_WARNS_AT = {30, 10};
    /** Fate collects: this share of max health, but never the last so many health points... */
    public static float COLLECTED_SHARE = .6f, COLLECTED_LEAVES = 2;
    /** ...Wither (I) and a fate that runs wrong for so long, and this share of the debt is left. */
    public static int COLLECTED_WITHER_SECONDS = 10, COLLECTED_WRONG_SECONDS = 30;
    public static float COLLECTED_DEBT_LEFT = .5f;
    /** What a kill pays back: so much for each 20 max health of a plain enemy, at least and at most this. */
    public static float KILL_PAYS = 3, KILL_PAYS_LEAST = 1, KILL_PAYS_MOST = 15;
    /** A Beyonder: weaker than you, near your own Sequence or stronger, and so much more for each Sequence it stood above you. A boss, and the most. */
    public static float KILL_PAYS_WEAKER = 8, KILL_PAYS_EQUAL = 30, KILL_PAYS_ABOVE = 6, KILL_PAYS_BOSS = 60;
    /** "Near": no more than so many Sequences weaker. */
    public static int KILL_NEAR_SEQUENCES = 1;
    /** A full night's sleep with the spindle put away pays this; a death leaves this share. */
    public static float NIGHT_PAYS = 50, DEATH_LEAVES_DEBT = .5f;

    /** Fate's Backlash: the health a weave, a swap and a web cost (before Backlash.costFor). Dormant: half. */
    public static float BACKLASH_WEAVE = 3, BACKLASH_SWAP = 4, BACKLASH_WEB = 4;
    /** So many times as much for a boss, and up to so much more again the further off (none within NEAR blocks, all of it from FAR). */
    public static float BACKLASH_BOSS = 2, BACKLASH_FAR_MORE = .5f;
    public static double BACKLASH_NEAR = 12, BACKLASH_FAR = 32;
    /** It never takes the last so much health, and leaves Wither I for so long, which can't kill either. */
    public static float BACKLASH_LEAVES = 1;
    public static int BACKLASH_WITHER_SECONDS = 4;
    /** Torn threads, unsealed: max health lost with each price paid, and the least max health left. */
    public static float TORN_PER_PRICE = 1, TORN_LEAVES = 10;
    // (end of part 10)
}
