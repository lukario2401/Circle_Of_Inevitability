package net.lukario.circleofinevitability.fate;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneTuning;

/**
 * The rules behind what Luck and Hex do in a fight (Wheel of Fortune part 4, 2026-12-19), with no game code in here so
 * every rule can be checked without a server; WheelOfFortuneLuck applies them in events. The numbers themselves live in
 * WheelOfFortuneTuning ("Luck and Hex in a fight (part 4)"), read fresh on every call so a balance change takes at once.
 *
 * Every chance grows in a straight line from 0 at an empty bar to its number at a full one (Luck and Hex are 0..200),
 * times 'strength': 1 for a die holder with the die in hand, 0.5 while it is only carried, NON_HOLDER_POWER for anyone
 * else with bars (an enemy you gave Hex, an ally you gave Luck, a Wheel Of Fortune Beyonder).
 *
 * Luck and Hex are separate bars: both can be high at once, and then both sides roll (a lucky strike can also glance).
 *
 * Shared helper: any power that wants "the luckier you are, the more often X" can use share() and chance().
 */
public final class LuckOdds {
    private LuckOdds() {}

    private static double luckMax() { return WheelOfFortuneTuning.LUCK_MAX; }
    private static double hexMax() { return WheelOfFortuneTuning.HEX_MAX; }

    // =========================
    // Shared helpers
    // =========================

    /** The bar's share of its maximum, 0..1 (anything odd counts as 0). */
    public static double share(double bar, double max) {
        if (!Double.isFinite(bar) || !(max > 0)) return 0;
        return Math.clamp(bar / max, 0, 1);
    }

    /** A chance that grows with the bar: 'atFull' at a full bar, times strength, kept to 0..1. */
    public static double chance(double bar, double max, double atFull, double strength) {
        return Math.clamp(atFull * share(bar, max) * Math.max(0, strength), 0, 1);
    }

    /** True from Luck 100 up (WheelOfFortuneTuning.CONSTANT_FORTUNES_AT): the free small fortunes are on. */
    public static boolean isFortunate(double luck) {
        return Double.isFinite(luck) && luck >= WheelOfFortuneTuning.CONSTANT_FORTUNES_AT;
    }

    // =========================
    // Blows
    // =========================

    /** Your blow lands a lucky strike (LUCKY_HIT_MULTIPLIER). */
    public static double luckyStrikeChance(double luck, double strength) {
        return chance(luck, luckMax(), WheelOfFortuneTuning.LUCKY_HIT_CHANCE, strength);
    }
    /** Your blow glances (only GLANCE_SHARE of it lands). */
    public static double glanceChance(double hex, double strength) {
        return chance(hex, hexMax(), WheelOfFortuneTuning.GLANCE_CHANCE, strength);
    }
    /** You shrug off a blow (you take SHRUG_SHARE less of it). */
    public static double shrugChance(double luck, double strength) {
        return chance(luck, luckMax(), WheelOfFortuneTuning.SHRUG_CHANCE, strength);
    }
    /** A blow on you lands harder (HARDER_HIT_MULTIPLIER). */
    public static double harderChance(double hex, double strength) {
        return chance(hex, hexMax(), WheelOfFortuneTuning.HARDER_HIT_CHANCE, strength);
    }
    public static double luckyStrikeMultiplier() { return WheelOfFortuneTuning.LUCKY_HIT_MULTIPLIER; }
    public static double glanceMultiplier() { return WheelOfFortuneTuning.GLANCE_SHARE; }
    public static double shrugMultiplier() { return 1 - WheelOfFortuneTuning.SHRUG_SHARE; }
    public static double harderMultiplier() { return WheelOfFortuneTuning.HARDER_HIT_MULTIPLIER; }

    // =========================
    // Arrows
    // =========================

    public static double homingChance(double luck, double strength) {
        return chance(luck, luckMax(), WheelOfFortuneTuning.ARROW_HOMING_CHANCE, strength);
    }
    public static double wideChance(double hex, double strength) {
        return chance(hex, hexMax(), WheelOfFortuneTuning.ARROW_WIDE_CHANCE, strength);
    }
    /** How many degrees a wide shot is thrown off: half to all of ARROW_WIDE_DEGREES, more with more Hex. */
    public static double wideDegrees(double hex) {
        return WheelOfFortuneTuning.ARROW_WIDE_DEGREES * (.5 + .5 * share(hex, hexMax()));
    }

    // =========================
    // Drops
    // =========================

    /** A kill's ordinary drop stack grows by one (two from Luck 100 up). */
    public static double betterDropChance(double luck, double strength) {
        return chance(luck, luckMax(), WheelOfFortuneTuning.BONUS_LOOT_CHANCE, strength);
    }
    public static int betterDropExtra(double luck) { return isFortunate(luck) ? 2 : 1; }
    /** A kill's ordinary drop stack shrinks by one. */
    public static double worseDropChance(double hex, double strength) {
        return chance(hex, hexMax(), WheelOfFortuneTuning.WORSE_LOOT_CHANCE, strength);
    }

    /** The experience multiplier for a kill: Luck raises it, Hex lowers it, both scaled by strength; never below 0. */
    public static double xpMultiplier(double luck, double hex, double strength) {
        double s = Math.max(0, strength);
        return Math.max(0, 1 + WheelOfFortuneTuning.XP_SWING * s * (share(luck, luckMax()) - share(hex, hexMax())));
    }

    // =========================
    // Small fortunes (Luck 100+, free)
    // =========================

    /** HP healed when you land a critical hit; 0 below Luck 100. */
    public static double critHeal(double luck, double strength) {
        return isFortunate(luck) ? WheelOfFortuneTuning.HEAL_ON_CRIT * Math.max(0, strength) : 0;
    }

    /** Chance of bonus loot (one more ordinary item, or a gold nugget) on a kill; 0 below Luck 100. */
    public static double bonusLootChance(double luck, double strength) {
        return isFortunate(luck) ? Math.clamp(WheelOfFortuneTuning.SMALL_FORTUNE_ON_KILL * Math.max(0, strength), 0, 1) : 0;
    }

    /** Chance of a tiny boon every FORTUNE_TICK_SECONDS; 0 below Luck 100. */
    public static double fortuneTickChance(double luck, double strength) {
        return isFortunate(luck) ? Math.clamp(WheelOfFortuneTuning.SMALL_FORTUNE_TICK_CHANCE * Math.max(0, strength), 0, 1) : 0;
    }

    // =========================
    // Filling
    // =========================

    /** Luck a die holder earns for a kill (before the die's rate). */
    public static double killLuck(boolean beyonder) {
        return beyonder ? WheelOfFortuneTuning.LUCK_PER_BEYONDER_KILL : WheelOfFortuneTuning.LUCK_PER_KILL;
    }

    /** True when a hit that took 'damage' (after armour) out of 'maxHealth' is a big hit. */
    public static boolean isBigHit(double damage, double maxHealth) {
        if (!(damage > 0) || !(maxHealth > 0)) return false;
        return damage >= WheelOfFortuneTuning.BIG_HIT_HP || damage / maxHealth >= WheelOfFortuneTuning.BIG_HIT_SHARE;
    }

    /** Hex a die holder earns for a hit taken (before the die's rate); 0 for a small one. */
    public static double bigHitHex(double damage, double maxHealth) {
        return isBigHit(damage, maxHealth) ? WheelOfFortuneTuning.HEX_PER_BIG_HIT : 0;
    }
}
