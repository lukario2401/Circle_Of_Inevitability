package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.fate.LuckBalance;
import net.minecraft.world.entity.LivingEntity;

/**
 * The old signed view of luck, kept so older callers still work. Luck now lives in two separate bars in
 * fate/FortuneBars: LUCK (0..200) and HEX (0..200, ill luck). Both can be high at once.
 *
 *   Luck.balance(e)       LUCK - HEX, -200..200
 *   Luck.add(e, +x)       fills LUCK by x          Luck.add(e, -x)   fills HEX by x (a curse)
 *   Luck.spend(e, +x)     takes up to x of LUCK    Luck.spend(e, -x) takes up to x of HEX (using it up, not cursing)
 *   Luck.set(e, v)        moves the net to v, spending the opposite bar first
 *   Luck.transfer(a, b, +x / -x)  moves LUCK / HEX from a to b (b's resistance cuts what arrives)
 *
 * New code should use FortuneBars directly. Independent of vanilla Luck and the Misfortune curse.
 */
public final class Luck {
    private Luck() {}

    /** LUCK - HEX, -200..200. */
    public static double balance(LivingEntity entity) {
        return LuckBalance.bounded(FortuneBars.net(entity));
    }

    /** Moves LUCK - HEX to 'value' (spending the opposite bar first, then filling the side it points to). */
    public static void set(LivingEntity entity, double value) {
        FortuneBars.setNet(entity, LuckBalance.bounded(value));
    }

    /** A positive amount fills LUCK, a negative one fills HEX: both can be high at once, they no longer cancel. */
    public static void add(LivingEntity entity, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("Luck must be finite");
        if (amount > 0) FortuneBars.add(entity, Bar.LUCK, amount);
        else if (amount < 0) FortuneBars.add(entity, Bar.HEX, -amount);
    }

    /** Uses luck up: a positive amount takes from LUCK, a negative one from HEX. Returns what it took (signed). */
    public static double spend(LivingEntity entity, double amount) {
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("Luck must be finite");
        if (amount > 0) return FortuneBars.spend(entity, Bar.LUCK, amount);
        if (amount < 0) return -FortuneBars.spend(entity, Bar.HEX, -amount);
        return 0;
    }

    public static double resistance(LivingEntity target) {
        return net.lukario.circleofinevitability.fate.Fate.applies(target)
                && net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore.getSequence((net.minecraft.world.entity.player.Player) target) <= 1 ? .5 : 1;
    }

    public static void bestow(LivingEntity source, LivingEntity target, double amount) {
        if (source.level() != target.level() || source.level().isClientSide()) return;
        add(target, amount * (source == target ? 1 : resistance(target)));
    }

    /** What transfer would move (signed: + LUCK, - HEX), without moving it. */
    public static double transferable(LivingEntity source, LivingEntity target, double amount) {
        if (!Double.isFinite(amount) || amount == 0) return 0;
        return Math.copySign(FortuneBars.transferable(source, target, amount > 0 ? Bar.LUCK : Bar.HEX, Math.abs(amount)), amount);
    }

    /** Moves LUCK (amount > 0) or HEX (amount < 0) from source to target. Returns what arrived (signed). */
    public static double transfer(LivingEntity source, LivingEntity target, double amount) {
        if (!Double.isFinite(amount) || amount == 0) return 0;
        return Math.copySign(FortuneBars.transfer(source, target, amount > 0 ? Bar.LUCK : Bar.HEX, Math.abs(amount)), amount);
    }

    /** A Wheel roll uses luck up: a good tier (4..6) spends LUCK by tier - 3, a bad one (0..2) spends HEX by 3 - tier. */
    public static void spendRoll(LivingEntity entity, int tier) {
        if (tier < 0 || tier > 6) throw new IllegalArgumentException("Invalid tier");
        if (tier != 3) spend(entity, tier - 3);
    }
}
