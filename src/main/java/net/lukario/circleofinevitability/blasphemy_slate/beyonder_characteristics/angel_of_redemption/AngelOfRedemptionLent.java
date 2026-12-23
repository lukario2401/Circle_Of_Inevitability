package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Sufferings;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * The Eternal Aeon Pathway's trinity (key 7: the past Sinner, the present Sufferer, the future Angel of Redemption) lent
 * to someone outside the Pathway: the Unbroken Circle, its Uniqueness, casts these with the Uniqueness key. Each one is
 * the Pathway's own ability (AngelOfRedemptionTrinity), with what only a Beyonder of the Pathway has left out:
 * Return to the Past offers moments but no past selves, and Through the River rises Unharmed or Elsewhere but never
 * Unburdened (that would silence the lender's own price).
 *
 * The list-opening ones take a 'done' that runs only once something was picked and went off, so closing a list costs
 * nothing (UniquePower.choosing). Who has moments kept, the Present State or the Redemption Instinct is decided by the
 * lender: rememberFor(...) once, holdPresent / holdRedemption every second while it should last.
 */
public final class AngelOfRedemptionLent {

    /** The moments Return to the Past offers, in seconds ago. */
    public static final int[] MOMENTS = AngelOfRedemptionTrinity.MOMENTS.clone();
    /** Where the lent Redemption Instinct is kept (game time it lasts until). */
    static final String LENT_REDEMPTION_UNTIL = "eternal_aeon_lent_redemption_until";

    private static final List<Predicate<Player>> REMEMBERED = new ArrayList<>();

    private AngelOfRedemptionLent() {}

    // ---------- who is lent what

    /** Players this keeps a minute of moments for (place, body), as it does for a Sinner: Return to the Past needs them. */
    public static void rememberFor(Predicate<Player> who) {
        REMEMBERED.add(who);
    }

    static boolean remembered(Player player) {
        for (Predicate<Player> who : REMEMBERED) if (who.test(player)) return true;
        return false;
    }

    /** The Present State (fear, madness, sleep and silence slide off) for the next 'ticks'. Call it every second. */
    public static void holdPresent(Player player, int ticks) {
        long until = player.level().getGameTime() + ticks;
        var data = player.getPersistentData();
        if (data.getLongOr(AngelOfRedemptionCircle.PRESENT_UNTIL, 0L) < until) data.putLong(AngelOfRedemptionCircle.PRESENT_UNTIL, until);
        if (player instanceof ServerPlayer sp && sp.level() instanceof ServerLevel sl) AngelOfRedemptionCircle.secondTick(sp, sl);
    }

    /** True while the Present State holds this player (theirs, a Form's or a lent one). */
    public static boolean inPresentState(Player player) {
        return AngelOfRedemptionCircle.presentState(player);
    }

    /** The Redemption Instinct (an ally within 24 blocks who would die is redeemed) for the next 'ticks'. Call it every second. */
    public static void holdRedemption(Player player, int ticks) {
        player.getPersistentData().putLong(LENT_REDEMPTION_UNTIL, player.level().getGameTime() + ticks);
    }

    static boolean redemptionLent(Player player) {
        return player.getPersistentData().getLongOr(LENT_REDEMPTION_UNTIL, 0L) > player.level().getGameTime();
    }

    // ---------- the present: the Sufferer

    /**
     * Reenactment: opens the ledger of Sufferings (status/Sufferings), deepest first; the one picked is reproduced on
     * the creature looked at, at 'strength' of what was suffered.
     */
    public static void reenactment(ServerPlayer player, ServerLevel sl, float strength, Runnable done) {
        List<Sufferings.Suffering> ledger = Sufferings.of(player);
        if (ledger.isEmpty()) {
            Spells.tell(player, Component.literal("You have suffered nothing worth giving back yet (a hit of a tenth of your health or more, survived)."));
            return;
        }
        LivingEntity target = Spells.aimLiving(player, sl, AngelOfRedemptionTrinity.REENACT_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature that will suffer it."));
            return;
        }
        AbilityList list = AbilityList.create("unbroken_circle_reenactment").title("Which Suffering?").glyphs(true);
        for (Sufferings.Suffering one : ledger) list.row(AngelOfRedemptionFx.icon("reenactment"), one.describe(), one.usesLeft() + " uses");
        list.onPick((p, picks) -> {
            Sufferings.Suffering one = ledger.get(picks.getFirst());
            if (!Sufferings.use(p, one)) return;
            AngelOfRedemptionTrinity.reenact(p, sl, one, target, strength);
            done.run();
        });
        list.open(player);
    }

    // ---------- the past: the Sinner

    /** Return to the Past: a list of moments (where you stood, your body); a past self is never offered. */
    public static void returnToThePast(ServerPlayer player, ServerLevel sl, Runnable done) {
        if (AngelOfRedemptionTrinity.momentAgo(player, MOMENTS[0]) == null) {
            Spells.tell(player, Component.literal("You have no past here yet. Wear it a little longer."));
            return;
        }
        AbilityList list = AbilityList.create("unbroken_circle_return").title("Return to...").glyphs(true);
        for (int s : MOMENTS) list.row(AngelOfRedemptionFx.icon("return_to_the_past"), s + " seconds ago", "Where you stood, and your body as it was");
        list.onPick((p, picks) -> {
            if (AngelOfRedemptionTrinity.back(p, sl, MOMENTS[picks.getFirst()])) done.run();
        });
        list.open(player);
    }

    /** Sins Come Due: the creature looked at takes half of every harm it did in the last five minutes, more for each life it took. */
    public static boolean sinsComeDue(ServerPlayer player, ServerLevel sl) {
        return AngelOfRedemptionTrinity.sinsComeDue(player, sl) != AbilityWheel.Result.REFUSED;
    }

    /** False Cause: a cause that never happened is planted in the past of the creature looked at (one every 30 s per creature). */
    public static void falseCause(ServerPlayer player, ServerLevel sl, Runnable done) {
        LivingEntity target = Spells.aimLiving(player, sl, AngelOfRedemptionTrinity.REENACT_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature whose past you will plant."));
            return;
        }
        if (target.getPersistentData().getLongOr(AngelOfRedemptionTrinity.FALSE_READY, 0L) > sl.getGameTime()) {
            Spells.tell(player, Component.literal("Its past still remembers the last false cause."));
            return;
        }
        AbilityList list = AbilityList.create("unbroken_circle_false_cause").title("Plant which cause?").glyphs(true);
        for (AngelOfRedemptionTrinity.Cause cause : AngelOfRedemptionTrinity.Cause.values())
            list.row(AngelOfRedemptionFx.icon("false_cause"), cause.title, cause.words);
        list.onPick((p, picks) -> {
            if (!target.isAlive()) return;
            AngelOfRedemptionTrinity.plant(p, sl, target, AngelOfRedemptionTrinity.Cause.values()[picks.getFirst()]);
            done.run();
        });
        list.open(player);
    }

    // ---------- the future: the Angel of Redemption

    /**
     * Fixed Fate: pick a current, then up to three creatures within 32 blocks (you among them). Fixing a boss or a
     * Beyonder of Sequence 1 or 0 lashes back (a fifth of your health, half as long): what is greater than an Angel.
     */
    public static void fixedFate(ServerPlayer player, ServerLevel sl, Runnable done) {
        double range = AngelOfRedemptionTrinity.REENACT_RANGE;
        List<LivingEntity> near = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
                e -> e.isAlive() && e.distanceTo(player) <= range));
        near.sort(Comparator.comparingDouble(player::distanceToSqr));
        List<LivingEntity> shown = near.size() > 12 ? new ArrayList<>(near.subList(0, 12)) : near;
        AbilityList currents = AbilityList.create("unbroken_circle_fixed_current").title("Fix them onto...").glyphs(true);
        for (AngelOfRedemptionTrinity.Current current : AngelOfRedemptionTrinity.Current.values())
            currents.row(AngelOfRedemptionFx.icon("fixed_fate"), current.title, current.words);
        currents.onPick((p, picks) -> {
            AngelOfRedemptionTrinity.Current current = AngelOfRedemptionTrinity.Current.values()[picks.getFirst()];
            AbilityList who = AbilityList.create("unbroken_circle_fixed_who").title("Whose fate? (up to 3)").glyphs(true)
                    .maxPicks(AngelOfRedemptionTrinity.FIXED_TARGETS);
            for (LivingEntity one : shown) who.row(AngelOfRedemptionFx.icon("fixed_fate"), one == p ? "Yourself" : one.getName().getString(),
                    Math.round(one.distanceTo(p)) + " blocks");
            who.onPick((p2, chosen) -> {
                boolean any = false;
                for (int i : chosen) {
                    LivingEntity one = shown.get(i);
                    if (!one.isAlive()) continue;
                    AngelOfRedemptionTrinity.fix(p2, sl, one, current, one != p2 && greaterThanAnAngel(one));
                    any = true;
                }
                if (any) done.run();
            });
            who.open(p);
        });
        currents.open(player);
    }

    /** A boss, or a Beyonder of Sequence 1 or 0. */
    static boolean greaterThanAnAngel(LivingEntity one) {
        int sequence = Beyonders.sequenceOf(one);
        return Spells.isBoss(one) || (sequence >= 0 && sequence <= AngelOfRedemption.ANGEL_OF_REDEMPTION);
    }

    /** A New Possibility: the inescapable things on you (or the ally you look at) break; with none, foes around you slow. */
    public static boolean aNewPossibility(ServerPlayer player, ServerLevel sl) {
        return AngelOfRedemptionTrinity.aNewPossibility(player, sl) != AbilityWheel.Result.REFUSED;
    }

    /** Through the River: 3 s untouchable and unseen in the River of Fate, then rise Unharmed or Elsewhere (3 min apart). */
    public static void throughTheRiver(ServerPlayer player, ServerLevel sl, Runnable done) {
        long ready = player.getPersistentData().getLongOr(AngelOfRedemptionTrinity.RIVER_READY, 0L);
        if (ready > sl.getGameTime()) {
            Spells.tell(player, Component.literal("The River will take you again in " + (ready - sl.getGameTime() + 19) / 20 + " seconds."));
            return;
        }
        AngelOfRedemptionTrinity.Future[] futures = {AngelOfRedemptionTrinity.Future.UNHARMED, AngelOfRedemptionTrinity.Future.ELSEWHERE};
        AbilityList list = AbilityList.create("unbroken_circle_river").title("Rise into which future?").glyphs(true);
        for (AngelOfRedemptionTrinity.Future future : futures) list.row(AngelOfRedemptionFx.icon("through_the_river"), future.title, future.words);
        list.onPick((p, picks) -> {
            AngelOfRedemptionTrinity.dive(p, sl, futures[picks.getFirst()]);
            done.run();
        });
        list.open(player);
    }
}
