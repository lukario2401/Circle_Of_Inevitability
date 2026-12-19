package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.fate.FortuneBars;

/**
 * Every number of the Wheel of Fortune (the die) in one place, so its balance can be tuned without hunting through ten
 * files. docs/WHEEL_OF_FORTUNE_TUNING.md lists them for players and says which part reads each.
 *
 * The fields are plain statics (not final) so a game test or a quick balance experiment can change one and put it
 * back. Read them where they are used. Two parts keep their own names for some numbers, initialised from here when
 * the class loads (WheelOfFortune: power, rate, roll clock, faces; FortuneEncounters: the encounters): change those
 * here too, but a change at run time only reaches code that reads this class.
 *
 * Balance (part 10, 2026-12-19), held in hand with no fighting, per 10 s roll on average: Luck +1.67, Hex +1.67 plus
 * the creep (+1), Fortune +1. So Luck reaches 100 in about 10 minutes, Hex 100 in about 6, Fortune's first encounter
 * comes after about 17 minutes. Kills and crits speed Luck up, big hits speed Hex up; Hex over 100 then fills
 * Misfortune (a disaster every 3 to 7 minutes at Hex 200 to 150, twice as often with 150+ Luck), so a holder gives Hex
 * away (R) or drops Misfortune on a foe now and then. Carried, everything fills at a quarter.
 *
 * Who reads what (the parts of the plan, /mnt/project-files/wheel-of-fortune/CONTRACT.md):
 *  - Bars and dormancy: part 1 (core) and part 2 (FortuneBars).
 *  - Self-roll faces: part 1.        - Luck / Hex combat: part 4.     - Fortune encounters: part 5.
 *  - Misfortune disasters, Hex to Misfortune, downside 2: part 6.     - R wheel, downside 3: part 9.
 *  - Downsides 1 and 4: part 10 (CantStopRollingDrawback, DeathFlipsItDrawback).
 */
public final class WheelOfFortuneTuning {
    private WheelOfFortuneTuning() {}

    // =========================
    // The four bars
    // =========================

    /** The bars' tops live in FortuneBars.Bar (part 2); here for reading beside the rest. */
    public static double LUCK_MAX = FortuneBars.Bar.LUCK.max, HEX_MAX = FortuneBars.Bar.HEX.max,
            FORTUNE_MAX = FortuneBars.Bar.FORTUNE.max, MISFORTUNE_MAX = FortuneBars.Bar.MISFORTUNE.max;
    /** At this much Luck small fortunes come all the time, and they do not cost Luck. */
    public static double CONSTANT_FORTUNES_AT = 100;
    /**
     * Fortune and Misfortune are levels since 2026-12-19 (luka): 0 to 100, 10 = the old top curse. A full bar no longer
     * sets anything off (status/GoodFortune and status/Misfortune bring events every second instead). These two are
     * now "one old full bar": what Cash in measures a full encounter or disaster against.
     */
    public static double ENCOUNTER_AT = 10;
    public static double DISASTER_AT = 10;
    // How much of the Misfortune bar one level of the Misfortune curse is worth is a shared rule, not the die's:
    // FortuneBars.MISFORTUNE_PER_LEVEL (10).

    // =========================
    // Held (awake) or carried (dormant)
    // =========================

    /** Effects at full strength in either hand, half anywhere else on you. */
    public static double AWAKE_POWER = 1, CARRIED_POWER = .5;
    /** Bars fill at full speed in either hand, a quarter anywhere else on you. */
    public static double AWAKE_RATE = 1, CARRIED_RATE = .25;

    /** WheelOfFortune.power for a die that is held (true) or only carried (false). */
    public static double power(boolean held) { return held ? AWAKE_POWER : CARRIED_POWER; }

    /** WheelOfFortune.rate for a die that is held (true) or only carried (false). */
    public static double rate(boolean held) { return held ? AWAKE_RATE : CARRIED_RATE; }

    // =========================
    // The self-roll (part 1)
    // =========================

    /** The die rolls itself this often while it is on you. */
    public static int ROLL_EVERY_SECONDS = 10;
    /**
     * What each face adds before the rate (WheelOfFortune.gift reads them): 1 and 2 Hex, 3 nothing, 4 and 5 Luck,
     * 6 Fortune. Part 1 first had 10 / 6 / 6 / 10 / 8; the balance pass slowed them so the bars fill over minutes, not
     * seconds (luka: "you're slowly going to start accumulating").
     */
    public static double HEX_ON_1 = 6, HEX_ON_2 = 4, LUCK_ON_4 = 4, LUCK_ON_5 = 6, FORTUNE_ON_6 = .6;
    /** Frenzy (luka 2026-12-19): the die rolls Fortune and Misfortune directly: a 1 gives this much Misfortune instead of Hex, a 6 this much Fortune. */
    public static double FRENZY_MISFORTUNE_ON_1 = 1, FRENZY_FORTUNE_ON_6 = 1;

    /** Cast on R (part 9): force a roll now, then wait this long. */
    public static int CAST_COOLDOWN_SECONDS = 30;

    // =========================
    // Frenzy (R wheel, 4; luka 2026-12-19)
    // =========================

    /** In Frenzy the die rolls this many times as fast (and turns this much faster in the hand); Cast has no wait. */
    public static int FRENZY_SPEED = 5;

    /** Seconds between the die's own rolls (and Hex creeps, downside 1): ROLL_EVERY_SECONDS, divided in Frenzy. */
    public static int rollEverySeconds(boolean frenzy) {
        int every = Math.max(1, ROLL_EVERY_SECONDS);
        return frenzy ? Math.max(1, Math.round(every / (float) Math.max(1, FRENZY_SPEED))) : every;
    }

    // =========================
    // Fate sight: held, the die shows the four bars of creatures near you (luka 2026-12-19)
    // =========================

    /** Creatures this close (blocks) show their bars above their heads while the die is held. */
    public static double SIGHT_RANGE = 16;
    /** At most this many of them (the nearest), sent this often (ticks). */
    public static int SIGHT_MAX = 32, SIGHT_EVERY_TICKS = 10;

    // =========================
    // Filling from play (part 4)
    // =========================

    public static double LUCK_PER_KILL = 2, LUCK_PER_BEYONDER_KILL = 6, LUCK_PER_CRIT = 1;
    /** A hit taken of at least this share of your max health is a big hit and adds Hex. */
    public static double BIG_HIT_SHARE = .25;
    public static double HEX_PER_BIG_HIT = 4;
    /** A hit taken of at least this many HP is a big hit too, whatever your max health. */
    public static double BIG_HIT_HP = 8;

    // =========================
    // Luck and Hex in a fight (part 4). Chances grow in a straight line from 0 at an empty bar to these at a full one.
    // =========================

    /** Luck: a chance your hit deals this much more. */
    public static double LUCKY_HIT_CHANCE = .35, LUCKY_HIT_MULTIPLIER = 1.5;
    /** Luck: a chance to shrug off this share of a hit. */
    public static double SHRUG_CHANCE = .30, SHRUG_SHARE = .5;
    /** Luck: arrows bend toward a target in this cone (degrees). */
    public static double ARROW_HOMING_DEGREES = 12;
    /** Luck: a chance of an extra roll of a kill's loot. */
    public static double BONUS_LOOT_CHANCE = .5;
    /** Hex: a chance your hit glances and deals only this share. */
    public static double GLANCE_CHANCE = .35, GLANCE_SHARE = .5;
    /** Hex: a chance a hit on you lands this much harder. */
    public static double HARDER_HIT_CHANCE = .30, HARDER_HIT_MULTIPLIER = 1.5;
    /** Hex: arrows drift off up to this many degrees. */
    public static double ARROW_WIDE_DEGREES = 12;
    /** Luck at or above CONSTANT_FORTUNES_AT: chance of a small fortune on a kill, and the heal on a crit (half hearts). */
    public static double SMALL_FORTUNE_ON_KILL = .25, HEAL_ON_CRIT = 2;
    /** Luck at or above CONSTANT_FORTUNES_AT: every this many seconds, this chance of a tiny boon (regeneration, speed, absorption, a little XP). */
    public static int SMALL_FORTUNE_TICK_SECONDS = 10;
    public static double SMALL_FORTUNE_TICK_CHANCE = .3;
    /** Luck: a chance an arrow bends toward a foe ahead (within ARROW_HOMING_DEGREES and ARROW_HOMING_RANGE blocks), and how far of the way it turns. */
    public static double ARROW_HOMING_CHANCE = .7, ARROW_HOMING_PULL = .5, ARROW_HOMING_RANGE = 32;
    /** Hex: a chance an arrow drifts off (half to all of ARROW_WIDE_DEGREES). */
    public static double ARROW_WIDE_CHANCE = .7;
    /** Hex: a chance one ordinary drop stack of a kill shrinks by one. */
    public static double WORSE_LOOT_CHANCE = .5;
    /** A kill's experience: up to this much more at full Luck, this much less at full Hex. */
    public static double XP_SWING = .5;
    /** How strongly Luck and Hex work for someone with bars but no die (an enemy given Hex, an ally given Luck). */
    public static double NON_HOLDER_POWER = .4;

    /** A chance that grows from 0 at an empty bar to 'atFull' at a full one, times 'power' (1 held, 0.5 carried). */
    public static double chance(double bar, double max, double atFull, double power) {
        if (max <= 0) return 0;
        return Math.max(0, Math.min(1, bar / max)) * atFull * power;
    }

    // =========================
    // Misfortune (part 6)
    // =========================

    /** Hex above this slowly fills Misfortune. */
    public static double HEX_FILLS_MISFORTUNE_FROM = 100;
    /** Misfortune a second at full Hex (300; 0.5 at 200, as before the bar grew); a straight line down to 0 at HEX_FILLS_MISFORTUNE_FROM. */
    public static double MISFORTUNE_PER_SECOND_AT_FULL_HEX = .1;      // levels (0.05 a second at Hex 200)
    /** Downside 2, Luck draws envy: at this much Luck or more Misfortune fills this many times as fast. */
    public static double ENVY_LUCK = 150, ENVY_MULTIPLIER = 2;

    /** Downside 2: how many times as fast Misfortune fills with this much Luck. */
    public static double misfortuneFillMultiplier(double luck) {
        return luck >= ENVY_LUCK ? ENVY_MULTIPLIER : 1;
    }

    /** The weakest disaster (a sliver of Misfortune cashed in) strikes at this curse level; a full bar at 10. */
    public static int DISASTER_MIN_LEVEL = 4;
    /** A disaster hit on a player: at most this share of its max health, times the strength (never under 2). */
    public static float DISASTER_PLAYER_HIT_SHARE = .35f;
    /** ...and a disaster never takes a player below this much health (1 heart): disasters do not kill players. */
    public static float DISASTER_PLAYER_FLOOR = 2f;
    /** Turn of the wheel: this share of Luck (times the strength) turns into Hex, and Fortune is lost. */
    public static double DISASTER_TURN_SHARE = .25;
    /** A player's wither from a disaster is cut to Wither I for this many ticks. */
    public static int DISASTER_SOFT_WITHER_TICKS = 60;

    /** Misfortune added a second by Hex alone (before the rate), with downside 2 applied. */
    public static double misfortunePerSecond(double hex, double luck) {
        if (hex <= HEX_FILLS_MISFORTUNE_FROM) return 0;
        double share = (Math.min(hex, HEX_MAX) - HEX_FILLS_MISFORTUNE_FROM) / (HEX_MAX - HEX_FILLS_MISFORTUNE_FROM);
        return share * MISFORTUNE_PER_SECOND_AT_FULL_HEX * misfortuneFillMultiplier(luck);
    }

    // =========================
    // Fortuitous encounters (part 5; FortuneEncounters keeps its own names, initialised from these)
    // =========================

    /** An encounter's strength is held to this range (1 = a full Fortune bar). */
    public static double ENCOUNTER_MIN_STRENGTH = .1, ENCOUNTER_MAX_STRENGTH = 2;
    /** A treasure chest: this many stacks, plus up to this many more with strength. */
    public static int ENCOUNTER_TREASURE_STACKS = 3, ENCOUNTER_TREASURE_EXTRA_STACKS = 5;
    /** Heaven's favour: looks for a foe this far away, branches to others this close, hits this hard (times strength). */
    public static double ENCOUNTER_LIGHTNING_SEARCH = 24, ENCOUNTER_LIGHTNING_BRANCH_REACH = 6;
    public static float ENCOUNTER_LIGHTNING_DAMAGE = 40f;
    public static int ENCOUNTER_LIGHTNING_EXTRA_BRANCHES = 2;
    /** A blessing: how long its effects last (ticks). */
    public static int ENCOUNTER_BLESSING_REGEN_TICKS = 200, ENCOUNTER_BLESSING_ABSORB_TICKS = 1200,
            ENCOUNTER_BLESSING_RESIST_TICKS = 600, ENCOUNTER_BLESSING_LUCK_TICKS = 2400;
    /** A rare Beyonder ingredient: the chance it is one Sequence higher. */
    public static double ENCOUNTER_INGREDIENT_HIGHER_CHANCE = .25;
    /** A friendly stranger: stays this long, plus this much more with strength; an iron golem from this strength. */
    public static int ENCOUNTER_HELPER_TICKS = 600, ENCOUNTER_HELPER_EXTRA_TICKS = 600;
    public static double ENCOUNTER_HELPER_GOLEM_FROM = .75;
    /** A shower of experience: this much XP plus this much more with strength, in this many orbs, this many ticks apart. */
    public static int ENCOUNTER_XP = 30, ENCOUNTER_XP_EXTRA = 70, ENCOUNTER_XP_DROPS = 10, ENCOUNTER_XP_GAP = 4;
    /** A lucky find: this many items, plus up to this many more with strength. */
    public static int ENCOUNTER_FIND = 2, ENCOUNTER_FIND_EXTRA = 3;
    /** A lucky streak: this much Luck for this long (ticks). */
    public static double ENCOUNTER_STREAK_LUCK = 40;
    public static int ENCOUNTER_STREAK_TICKS = 600;

    // =========================
    // The R wheel (part 9)
    // =========================

    /** Give away reaches a creature this far in front of you. */
    public static double GIVE_RANGE = 16;
    /** Give away moves this much at a time by default (Luck and Hex; Fortune and Misfortune move GIVE_STEP_LEVELS). */
    public static double GIVE_STEP = 10, GIVE_STEP_LEVELS = 1;
    /** Downside 3, gambler's debt: you take this share of whatever you give away, as Hex. */
    public static double DEBT_SHARE = .10;
    /** Cash in: the smaller encounter is this strong next to a full one, and needs this much Fortune. */
    public static double CASH_IN_STRENGTH = .4, CASH_IN_MIN_FORTUNE = 2.5;
    /** Cash in: the encounter grows in a straight line from CASH_IN_STRENGTH at CASH_IN_MIN_FORTUNE to this at ENCOUNTER_AT (10) Fortune, and on past it. */
    public static double CASH_IN_TOP_STRENGTH = .75;
    /** Cash in Misfortune: drop at least this much on the aimed creature; its disaster is (dropped / 100) times this strong. */
    public static double DROP_MIN_MISFORTUNE = 2.5, DROP_STRENGTH = 1;
    /** Cash in Luck / Hex (luka 2026-12-19): this much Luck buys 1 Fortune, this much Hex 1 Misfortune. */
    public static double EXCHANGE_RATE = 20;      // 20 Luck = 1 level of Fortune (2 for 1 on the old tenfold bar)

    /** A creature this many degrees from the crosshair still counts as aimed at (Give away, dropping Misfortune). */
    public static double AIM_CONE_DEGREES = 20;

    /** Downside 3: the Hex you take for giving 'given' away. */
    public static double debt(double given) {
        return Math.max(0, given) * DEBT_SHARE;
    }

    // =========================
    // Downsides 1 and 4 (part 10)
    // =========================

    /** Downside 1, can't stop rolling: Hex added every ROLL_EVERY_SECONDS on top of the roll, before the rate. */
    public static double HEX_CREEP = 1;
    /** Downside 4, death flips it: this share of your Luck turns into Hex when you die. */
    public static double DEATH_FLIP_SHARE = .5;

    /** Downside 1: the Hex that creeps in each roll at 'rate' (1 held, 0.25 carried). */
    public static double hexCreep(double rate) {
        return HEX_CREEP * rate;
    }

    /** Downside 4: how much Luck turns into Hex on death with 'luck' Luck (Hex above HEX_MAX is lost, not kept). */
    public static double deathFlip(double luck) {
        return Math.max(0, luck) * DEATH_FLIP_SHARE;
    }
}
