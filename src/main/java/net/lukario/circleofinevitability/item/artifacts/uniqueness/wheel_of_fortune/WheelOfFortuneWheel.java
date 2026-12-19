package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneTuning.*;

/**
 * The die's R wheel (part 9, luka 2026-12-19). R (WheelOfFortune.Hooks.pressR) and sneak + R (the Uniqueness's picker,
 * also the multi-Uniqueness chooser's "its own list") open it, aimed at the creature you look at when you press R.
 *
 *   1. Give away   pick a bar (Luck, Hex, Fortune, Misfortune) and how much, and pass it to the creature you aimed at
 *                  (FortuneBars.transfer). Enemies are meant to get your Hex and Misfortune, allies your Luck and
 *                  Fortune, but any bar can go to anyone. Downside 3, Gambler's debt: you take Hex equal to
 *                  DEBT_SHARE (10%) of what left your bar. The wheel stays open so you can give more.
 *   2. Cash in     Fortune: spend at least CASH_IN_MIN_FORTUNE for a smaller fortuitous encounter now (part 5,
 *                  FortuneEncounters.trigger). Misfortune: drop at least DROP_MIN_MISFORTUNE onto the aimed creature as
 *                  a disaster (part 6, FortuneDisasters.trigger). Both at half strength while the die is dormant.
 *                  Luck / Hex: turn EXCHANGE_RATE (2) Luck into 1 Fortune, or 2 Hex into 1 Misfortune (luka 2026-12-19).
 *   3. Cast        force a roll of the die now (WheelOfFortune.roll, forced), then wait CAST_COOLDOWN_SECONDS (30 s);
 *                  no wait in Frenzy.
 *   4. Frenzy      switch the die's Frenzy on or off (WheelOfFortuneFrenzy): it rolls FRENZY_SPEED times as fast.
 *
 * Every number is in WheelOfFortuneTuning ("The R wheel"). The client screen is client/wheel_of_fortune/
 * WheelOfFortuneScreen: it gets WheelOfFortuneOpenPacket (the bars, the aimed creature, the Cast wait) and sends
 * WheelOfFortuneActionPacket; act(...) checks everything again here, so a screen can never do more than this allows.
 */
public final class WheelOfFortuneWheel {

    /** Cooldowns key of Cast. */
    public static final String CAST_KEY = "wheel_of_fortune_cast";

    /** The four bars in the order the screen and the packets use (index 0..3). */
    public static final String[] BAR_NAMES = {"Luck", "Hex", "Fortune", "Misfortune"};
    public static final int LUCK = 0, HEX = 1, FORTUNE = 2, MISFORTUNE = 3;

    /** What the screen can ask for. */
    public enum Action {
        /** Pass 'amount' of bar 'bar' to the target. */ GIVE,
        /** Spend 'amount' Fortune on a smaller encounter now. */ CASH_FORTUNE,
        /** Drop 'amount' Misfortune onto the target as a disaster. */ CASH_MISFORTUNE,
        /** Force a roll now. */ CAST,
        /** Switch Frenzy on or off (WheelOfFortuneFrenzy). */ FRENZY,
        /** Turn 'amount' Luck into Fortune (bar 0) or Hex into Misfortune (bar 1), EXCHANGE_RATE to 1. */ EXCHANGE
    }

    private WheelOfFortuneWheel() {}

    // =========================
    // Opening
    // =========================

    /** R (WheelOfFortune.Hooks.pressR): opens the wheel. True: the die's cast look plays. */
    public static boolean pressR(ServerPlayer player, ServerLevel level) {
        open(player);
        return true;
    }

    /** Sneak + R and the chooser's "its own list" (Uniqueness.picker): the same wheel. */
    public static void openFromPicker(ServerPlayer player, ItemStack stack) {
        open(player);
    }

    /** Opens the wheel for this player, aimed at what they look at now. */
    public static void open(ServerPlayer player) {
        send(player, aim(player), false);
    }

    /** The creature this player gives to and drops Misfortune on: the one they aim at (AimCreature), or null. */
    public static @Nullable LivingEntity aim(ServerPlayer player) {
        return AimCreature.pick(player, player.level(), GIVE_RANGE, AIM_CONE_DEGREES);
    }

    /** Sends the wheel's state ('refresh': only update a wheel that is already open). */
    static void send(ServerPlayer player, @Nullable LivingEntity target, boolean refresh) {
        if (player.connection == null) return;                    // a game-test player
        PacketHandler.sendToPlayer(WheelOfFortuneOpenPacket.of(player, target, refresh), player);
    }

    // =========================
    // Reading
    // =========================

    /** The bar with this index (0 Luck, 1 Hex, 2 Fortune, 3 Misfortune), or null. */
    public static FortuneBars.@Nullable Bar bar(int index) {
        return switch (index) {
            case LUCK -> FortuneBars.Bar.LUCK;
            case HEX -> FortuneBars.Bar.HEX;
            case FORTUNE -> FortuneBars.Bar.FORTUNE;
            case MISFORTUNE -> FortuneBars.Bar.MISFORTUNE;
            default -> null;
        };
    }

    /** Ticks until Cast is ready (0 = ready). */
    public static int castLeft(ServerPlayer player) {
        if (WheelOfFortuneFrenzy.on(player)) return 0;             // Frenzy: no wait
        return Cooldowns.left(player, CAST_KEY);
    }

    /** True if 'target' is on the player's side (the screen colours its hint by it). */
    public static boolean friendly(ServerPlayer player, LivingEntity target) {
        return Spells.isFriend(player, target);
    }

    // =========================
    // The screen's choices
    // =========================

    /**
     * One choice from the screen. Checks that the die is on them and that the target is still in reach, then does it.
     * True if it went off.
     */
    public static boolean act(ServerPlayer player, @Nullable Action action, int barIndex, double amount, int targetId) {
        if (action == null || !player.isAlive() || !Double.isFinite(amount)) return false;
        if (!WheelOfFortune.carries(player)) {
            player.sendOverlayMessage(Component.literal("The die is no longer on you."));
            return false;
        }
        LivingEntity target = target(player, targetId);
        boolean went = switch (action) {
            case GIVE -> {
                FortuneBars.Bar bar = bar(barIndex);
                yield bar != null && give(player, target, bar, amount) > 0;
            }
            case CASH_FORTUNE -> cashFortune(player, amount);
            case CASH_MISFORTUNE -> cashMisfortune(player, target, amount);
            case CAST -> cast(player) > 0;
            case EXCHANGE -> exchange(player, barIndex == HEX ? FortuneBars.Bar.HEX : FortuneBars.Bar.LUCK, amount) > 0;
            case FRENZY -> {
                WheelOfFortuneFrenzy.toggle(player);
                yield true;
            }
        };
        // Give away keeps the wheel open: show the new bars there (and the same creature, if still in reach).
        if (action == Action.GIVE || action == Action.EXCHANGE) send(player, target, true);
        return went;
    }

    /** The creature the screen means: alive, in this level, in reach and pickable; null otherwise. */
    public static @Nullable LivingEntity target(ServerPlayer player, int targetId) {
        if (targetId < 0) return null;
        Entity e = player.level().getEntity(targetId);
        if (!(e instanceof LivingEntity living) || !AimCreature.allowed(player, living)) return null;
        if (living.distanceTo(player) > GIVE_RANGE + 4) return null;  // a little slack: they may have stepped back
        return living;
    }

    /**
     * Give away: up to 'amount' of 'bar' from the player to 'target' (FortuneBars.transfer: the target's Luck resistance
     * cuts what arrives, and the player loses only what arrived), then downside 3: the player takes Hex equal to
     * DEBT_SHARE of what they gave. Returns what was given (0: nothing).
     */
    public static double give(ServerPlayer player, @Nullable LivingEntity target, FortuneBars.Bar bar, double amount) {
        if (target == null) {
            player.sendOverlayMessage(Component.literal("Aim at a creature, then press R, to give it something."));
            return 0;
        }
        double have = FortuneBars.get(player, bar);
        double want = Math.min(Math.max(0, amount), have);
        if (!(want > 0)) {
            player.sendOverlayMessage(Component.literal("You have no " + name(bar) + " to give."));
            return 0;
        }
        double given = FortuneBars.transfer(player, target, bar, want);
        if (!(given > 0)) {
            player.sendOverlayMessage(Component.literal(target.getName().getString() + " cannot take any more " + name(bar) + "."));
            return 0;
        }
        double debt = debt(given);                                   // downside 3: Gambler's debt
        if (debt > 0) FortuneBars.addExact(player, FortuneBars.Bar.HEX, debt);
        player.sendOverlayMessage(Component.literal("You gave " + round(given) + " " + name(bar) + " to "
                + target.getName().getString() + (debt > 0 ? ". Gambler's debt: +" + round(debt) + " Hex." : ".")));
        WheelOfFortuneWheelFx.give(player, target, bar);
        return given;
    }

    /**
     * Cash in Fortune: spend 'amount' (at least CASH_IN_MIN_FORTUNE, at most what you have) on a smaller encounter now.
     * If no encounter fits here (FortuneEncounters.trigger gives null), nothing is spent.
     */
    public static boolean cashFortune(ServerPlayer player, double amount) {
        double have = FortuneBars.get(player, FortuneBars.Bar.FORTUNE);
        double spend = Math.min(Math.max(0, amount), have);
        if (spend < CASH_IN_MIN_FORTUNE) {
            player.sendOverlayMessage(Component.literal("Cashing in takes at least " + round(CASH_IN_MIN_FORTUNE)
                    + " Fortune. You have " + round(have) + "."));
            return false;
        }
        if (FortuneEncounters.trigger(player, fortuneStrength(player, spend)) == null) {
            player.sendOverlayMessage(Component.literal("Nothing answers your Fortune here. You keep it."));
            return false;
        }
        FortuneBars.spend(player, FortuneBars.Bar.FORTUNE, spend);
        WheelOfFortuneWheelFx.cash(player, true);
        return true;
    }

    /**
     * How strong an encounter 'spend' Fortune buys: CASH_IN_STRENGTH at CASH_IN_MIN_FORTUNE, rising in a straight line to
     * CASH_IN_TOP_STRENGTH at a full 100, times WheelOfFortune.power (half while dormant). 0 below the minimum.
     */
    public static double fortuneStrength(Player player, double spend) {
        if (spend < CASH_IN_MIN_FORTUNE) return 0;
        double span = Math.max(1e-6, ENCOUNTER_AT - CASH_IN_MIN_FORTUNE);
        double t = Math.clamp((spend - CASH_IN_MIN_FORTUNE) / span, 0, 20);   // past one old full bar it keeps growing
        return (CASH_IN_STRENGTH + (CASH_IN_TOP_STRENGTH - CASH_IN_STRENGTH) * t) * WheelOfFortune.power(player);
    }

    /**
     * Cash in Misfortune: drop 'amount' (at least DROP_MIN_MISFORTUNE) of your Misfortune onto 'target' as a disaster.
     * If no disaster came (the target is immune, or in creative), nothing is spent.
     */
    public static boolean cashMisfortune(ServerPlayer player, @Nullable LivingEntity target, double amount) {
        if (target == null) {
            player.sendOverlayMessage(Component.literal("Aim at a creature, then press R, to drop your Misfortune on it."));
            return false;
        }
        double have = FortuneBars.get(player, FortuneBars.Bar.MISFORTUNE);
        double spend = Math.min(Math.max(0, amount), have);
        if (spend < DROP_MIN_MISFORTUNE) {
            player.sendOverlayMessage(Component.literal("Dropping Misfortune takes at least " + round(DROP_MIN_MISFORTUNE)
                    + ". You have " + round(have) + "."));
            return false;
        }
        if (FortuneDisasters.trigger(target, misfortuneStrength(player, spend), player) == null) {
            player.sendOverlayMessage(Component.literal("Your Misfortune slides off " + target.getName().getString() + "."));
            return false;
        }
        FortuneBars.spend(player, FortuneBars.Bar.MISFORTUNE, spend);
        player.sendOverlayMessage(Component.literal("Your Misfortune falls on " + target.getName().getString() + "."));
        WheelOfFortuneWheelFx.cash(player, false);
        WheelOfFortuneWheelFx.give(player, target, FortuneBars.Bar.MISFORTUNE);
        return true;
    }

    /** How strong a disaster 'spend' Misfortune drops on a target: spend / 100 x DROP_STRENGTH x power, at most 1. */
    public static double misfortuneStrength(Player player, double spend) {
        return Math.min(10, spend / DISASTER_AT * DROP_STRENGTH) * WheelOfFortune.power(player);
    }

    /**
     * Cash in Luck or Hex (luka 2026-12-19): spend up to 'amount' of 'from' (LUCK or HEX) for Fortune or Misfortune,
     * EXCHANGE_RATE of it for each point. Never spends more than the Fortune / Misfortune bar has room for. Reaching
     * 100 sets off the encounter or disaster as usual. Returns the Fortune / Misfortune gained (0: nothing).
     */
    public static double exchange(ServerPlayer player, FortuneBars.Bar from, double amount) {
        FortuneBars.Bar to = from == FortuneBars.Bar.HEX ? FortuneBars.Bar.MISFORTUNE : FortuneBars.Bar.FORTUNE;
        double rate = Math.max(1e-6, EXCHANGE_RATE);
        double room = to.max - FortuneBars.get(player, to);
        double spend = Math.min(Math.min(Math.max(0, amount), FortuneBars.get(player, from)), room * rate);
        if (!(spend > 0)) {
            player.sendOverlayMessage(Component.literal(FortuneBars.get(player, from) <= 0 ? "You have no " + name(from) + " to cash in."
                    : "Your " + name(to) + " is full."));
            return 0;
        }
        FortuneBars.spend(player, from, spend);
        double gained = FortuneBars.addExact(player, to, spend / rate);
        player.sendOverlayMessage(Component.literal("You cash in " + round(spend) + " " + name(from) + " for "
                + round(gained) + " " + name(to) + "."));
        WheelOfFortuneWheelFx.cash(player, from == FortuneBars.Bar.LUCK);
        return gained;
    }

    /** Cast: force a roll now if Cast is ready, then start its wait. Returns the face rolled (0: no roll). */
    public static int cast(ServerPlayer player) {
        boolean frenzy = WheelOfFortuneFrenzy.on(player);
        if (!frenzy && !Cooldowns.ready(player, CAST_KEY, "Cast")) return 0;
        int face = WheelOfFortune.roll(player, true);
        if (face <= 0) return 0;
        if (!frenzy) Cooldowns.start(player, CAST_KEY, CAST_COOLDOWN_SECONDS * 20);
        player.sendOverlayMessage(Component.literal("You cast the die: " + face + "."));
        return face;
    }

    // =========================
    // Words
    // =========================

    public static String name(FortuneBars.Bar bar) {
        return switch (bar) {
            case LUCK -> "Luck";
            case HEX -> "Hex";
            case FORTUNE -> "Fortune";
            case MISFORTUNE -> "Misfortune";
            default -> bar.name().toLowerCase(Locale.ROOT);
        };
    }

    /** 12 or 12.5. */
    public static String round(double value) {
        double r = Math.round(value * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.format(Locale.ROOT, "%.1f", r);
    }
}
