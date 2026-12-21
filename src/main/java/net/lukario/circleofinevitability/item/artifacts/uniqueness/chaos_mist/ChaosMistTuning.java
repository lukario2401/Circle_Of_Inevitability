package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

/**
 * Every number of the Chaos Mist (the Mist Sphere) in one place, so its balance can be tuned without hunting through
 * ten files. docs/CHAOS_MIST_TUNING.md lists them for players (part 10 owns the balance pass).
 *
 * The fields are plain statics (not final) so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used. Each part of the plan (/mnt/project-files/chaos-mist/CONTRACT.md) keeps its
 * numbers in its own section below.
 */
public final class ChaosMistTuning {
    private ChaosMistTuning() {}

    // =========================
    // Part 4: Accusation, guilt, backfire, Shifting Blame (Guilt, Accusation, GuiltBackfire, ShiftingBlame)
    // =========================

    /** Guilt stacks one accuser can lay on one target. */
    public static int GUILT_MAX_STACKS = 3;
    /** Without a new accusation one stack wears off this often (3 stacks gone a minute after the last). */
    public static int GUILT_DROP_SECONDS = 20;
    /** Stacks laid by one hit on the holder (a Beyonder's hit lays this many more on top). */
    public static int GUILT_PER_HIT = 1;
    /** Extra stacks when the attacker is a Beyonder (a Beyonder mob or a player with a Pathway). */
    public static int GUILT_EXTRA_FOR_BEYONDERS = 0;
    /** One attacker is accused at most once in this many ticks (a mob's quick double hits count once). */
    public static int ACCUSE_GAP_TICKS = 10;
    /** Gray for each Accusation that lands (a stack gained, not one refreshed at the top), times ChaosMist.rate. */
    public static double GRAY_PER_ACCUSATION = 2;
    /** The holder's hits on a guilty target do this much more per stack (x ChaosMist.power when merely carried). */
    public static double GUILT_DAMAGE_PER_STACK = .25;
    /** Above this many stacks the bonus stops growing (3 stacks = +75%). */
    public static int GUILT_DAMAGE_MAX_STACKS = 3;

    /** A guilty Beyonder mob's ability backfires with this chance per stack (x the accuser's ChaosMist.power). */
    public static double BACKFIRE_CHANCE_PER_STACK = .15;
    /** Never more likely than this, whatever the stacks. */
    public static double BACKFIRE_CHANCE_MAX = .45;
    /** After a backfiring cast goes off, its hits on others still turn back on it for this long (shots in flight). */
    public static int BACKFIRE_WINDOW_TICKS = 40;
    /** A turned hit lands on the caster at this share of what it would have done. */
    public static double BACKFIRE_DAMAGE_SCALE = 1.0;
    /** One backfire never takes more than this share of the caster's max health (bosses' area spells). */
    public static double BACKFIRE_MAX_HEALTH_SHARE = .35;
    /** A backfire that turned no hit (a buff, a summon, a blink) still costs the caster this share of max health. */
    public static double BACKFIRE_FIZZLE_HEALTH_SHARE = .08;
    /** And this much spirituality (MobSpirituality). */
    public static float BACKFIRE_FIZZLE_SPIRITUALITY = 20;
    /** A backfire pays off this many of the caster's stacks. */
    public static int BACKFIRE_SPENDS_STACKS = 1;
    /** Gray when a guilty Beyonder's power turns on it, times ChaosMist.rate. */
    public static double GRAY_PER_BACKFIRE = 4;

    /** Shifting Blame: guilty foes needed within SHIFT_RADIUS for a hit to move. */
    public static int SHIFT_MIN_GUILTY = 2;
    public static double SHIFT_RADIUS = 12;
    /** Chance a hit on the holder moves onto the most guilty one (x ChaosMist.power). */
    public static double SHIFT_CHANCE = .25;
    /** The shifted hit lands at this share of what the holder would have taken. */
    public static double SHIFT_DAMAGE_SCALE = 1.0;
    /** A hit moves at most once in this many seconds. */
    public static int SHIFT_COOLDOWN_SECONDS = 4;
    /** The one blamed pays off this many stacks. */
    public static int SHIFT_SPENDS_STACKS = 1;
    /** Gray for a shifted hit, times ChaosMist.rate. */
    public static double GRAY_PER_SHIFT = 3;
    // (end of part 4)
}
