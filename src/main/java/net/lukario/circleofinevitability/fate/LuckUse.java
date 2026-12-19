package net.lukario.circleofinevitability.fate;

import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.world.entity.LivingEntity;

import java.util.Locale;

/**
 * What an ability means when it touches luck, said plainly, on top of the four bars in FortuneBars (Luck 0-200,
 * Hex 0-200, Fortune 0-100, Misfortune 0-100). The old signed Luck.add(+/-) still works, but it can only say "more luck"
 * or "more Hex"; spending luck you have, or washing Hex off, needs these:
 *
 *   LuckUse.bless(target, 30)         // +30 Luck                      LuckUse.curse(target, 30)     // +30 Hex
 *   LuckUse.spend(player, 1)          // takes up to 1 Luck, returns what it took
 *   LuckUse.spendSmall(player, 1)     // the same, but free at Luck 100+ (a small fortune never drains a full bar)
 *   LuckUse.cleanse(target, 10)       // washes up to 10 Hex off
 *   LuckUse.pay(player, 10)           // a price in luck: from Luck first, the rest becomes Hex
 *   LuckUse.spendRoll(player, tier)   // after a Wheel roll: a lucky result spends Luck, an unlucky one spends Hex
 *   LuckUse.net(e)                    // Luck - Hex, what Luck.balance gives (FateOdds reads this)
 *   LuckUse.mishapOdds(e)             // Misfortune mishaps x0.5 (Luck 200) to x2 (Hex 200)
 *   LuckUse.goodOdds(e)               // its own lucky rolls (a dodge, a resist) x0.5 to x1.5
 *   LuckUse.clearMisfortune(e)        // Misfortune status and the Misfortune bar, both gone
 *   LuckUse.purify(e)                 // a full cleanse: Misfortune, its bar and all Hex
 *   LuckUse.snapshot(e) / restore(e, bars)   // all four bars, for rewinds (Unbroken Circle)
 *
 * Pure numbers live in LuckMath. Everything here is server only and does nothing on the client.
 */
public final class LuckUse {
    private LuckUse() {}

    public static double luck(LivingEntity e) { return FortuneBars.get(e, FortuneBars.Bar.LUCK); }
    public static double hex(LivingEntity e) { return FortuneBars.get(e, FortuneBars.Bar.HEX); }
    public static double fortune(LivingEntity e) { return FortuneBars.get(e, FortuneBars.Bar.FORTUNE); }
    public static double misfortune(LivingEntity e) { return FortuneBars.get(e, FortuneBars.Bar.MISFORTUNE); }
    public static double net(LivingEntity e) { return luck(e) - hex(e); }

    private static boolean server(LivingEntity e) { return e != null && !e.level().isClientSide(); }

    public static void bless(LivingEntity e, double amount) {
        if (server(e) && amount > 0) FortuneBars.add(e, FortuneBars.Bar.LUCK, amount);
    }

    public static void curse(LivingEntity e, double amount) {
        if (server(e) && amount > 0) FortuneBars.add(e, FortuneBars.Bar.HEX, amount);
    }

    public static void addFortune(LivingEntity e, double amount) {
        if (server(e) && amount > 0) FortuneBars.add(e, FortuneBars.Bar.FORTUNE, amount);
    }

    public static void addMisfortune(LivingEntity e, double amount) {
        if (server(e) && amount > 0) FortuneBars.add(e, FortuneBars.Bar.MISFORTUNE, amount);
    }

    /** Takes up to 'amount' Luck. Returns what it took (never more than it had). */
    public static double spend(LivingEntity e, double amount) {
        if (!server(e) || !(amount > 0)) return 0;
        double took = Math.min(amount, luck(e));
        if (took > 0) FortuneBars.add(e, FortuneBars.Bar.LUCK, -took);
        return took;
    }

    /** A small fortune's cost: free while Luck is 100 or more (the bar stays full), otherwise spend(). */
    public static double spendSmall(LivingEntity e, double amount) {
        if (!server(e) || luck(e) >= LuckMath.FULL) return 0;
        return spend(e, amount);
    }

    /** Washes up to 'amount' Hex off. Returns what it washed off. */
    public static double cleanse(LivingEntity e, double amount) {
        if (!server(e) || !(amount > 0)) return 0;
        double took = Math.min(amount, hex(e));
        if (took > 0) FortuneBars.add(e, FortuneBars.Bar.HEX, -took);
        return took;
    }

    /** A price paid in luck: from Luck first, whatever Luck cannot cover becomes Hex. */
    public static void pay(LivingEntity e, double amount) {
        if (!server(e) || !(amount > 0)) return;
        curse(e, amount - spend(e, amount));
    }

    /** After a Wheel roll (0 Wood .. 3 Gold .. 6 Netherite): lucky results spend Luck, unlucky ones spend Hex. */
    public static void spendRoll(LivingEntity e, int tier) {
        double cost = LuckMath.rollCost(tier);
        if (tier > 3) spend(e, cost);
        else if (tier < 3) cleanse(e, cost);
    }

    /** Raises one bar to at least 'value' (never lowers it). */
    public static void atLeast(LivingEntity e, FortuneBars.Bar bar, double value) {
        if (!server(e)) return;
        double has = FortuneBars.get(e, bar);
        if (has < value) FortuneBars.add(e, bar, value - has);
    }

    public static double mishapOdds(LivingEntity e) { return LuckMath.mishapOdds(luck(e), hex(e)); }
    public static double goodOdds(LivingEntity e) { return LuckMath.goodOdds(luck(e), hex(e)); }

    /** The Misfortune curse and the Misfortune bar, both gone. */
    public static void clearMisfortune(LivingEntity e) {
        Misfortune.clear(e);
        if (server(e)) FortuneBars.set(e, FortuneBars.Bar.MISFORTUNE, 0);
    }

    /** A full cleanse of bad luck: the Misfortune curse, the Misfortune bar and every point of Hex. */
    public static void purify(LivingEntity e) {
        clearMisfortune(e);
        if (server(e)) FortuneBars.set(e, FortuneBars.Bar.HEX, 0);
    }

    /** Luck, Hex, Fortune, Misfortune, in that order. */
    public static double[] snapshot(LivingEntity e) {
        return new double[]{luck(e), hex(e), fortune(e), misfortune(e)};
    }

    public static void restore(LivingEntity e, double[] bars) {
        if (!server(e) || bars == null || bars.length < 4) return;
        FortuneBars.Bar[] order = {FortuneBars.Bar.LUCK, FortuneBars.Bar.HEX, FortuneBars.Bar.FORTUNE, FortuneBars.Bar.MISFORTUNE};
        for (int i = 0; i < 4; i++) FortuneBars.set(e, order[i], bars[i]);
    }

    /** "Luck 40 · Hex 12 · Fortune 3 · Misfortune 0", for readouts. */
    public static String describe(LivingEntity e) {
        return String.format(Locale.ROOT, "Luck %.0f · Hex %.0f · Fortune %.0f · Misfortune %.0f", luck(e), hex(e), fortune(e), misfortune(e));
    }
}
