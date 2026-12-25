package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Fork (R, unsealed): the first press marks this moment, a second within FORK_SECONDS goes back to it: the place, the look,
 * health, absorption, effects, fire and air. What was done to anyone else stays done. Once in FORK_EVERY_SECONDS, counted from the mark.
 * A killing blow while the mark lasts takes the fork by itself, once in FORK_DEATH_EVERY_SECONDS (SpindleSaves asks).
 *
 * It never touches items, experience or blocks, so nothing is doubled and nothing comes back: what was eaten, thrown or used up
 * stays eaten, thrown and used up. Hunger goes back to what it was, but only down: nobody is fed by going back. Endless effects stay as
 * they are now, since whoever gives them also takes them away.
 *
 * The marked place built over or no longer safe: the nearest safe spot, else they fork where they stand. The mark ends unused with its
 * time, in another dimension, and when the spindle is sealed or put away, on death and on logout (FateSpindle.onEnd).
 */
public final class TheFork {
    /** In the Uniqueness's saved state of the player: until when it, and the fork a killing blow takes, wait. */
    private static final String READY = "the_fork_ready", DEATH_READY = "the_fork_death_ready";
    private static final String TIMER = "fate_spindle_the_fork";

    /** The marked moment: made and until are game times. */
    private record Mark(ServerLevel level, Vec3 at, float yaw, float pitch, Rewind.Moment then, long made, long until) {}

    private static final PlayerMap<Mark> MARKS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private TheFork() {}

    // =========================
    // Asking
    // =========================

    /** True while a moment is marked that they can still go back to. */
    public static boolean isMarked(ServerPlayer player) {
        return mark(player) != null;
    }

    private static @Nullable Mark mark(ServerPlayer player) {
        Mark mark = MARKS.get(player);
        return mark != null && mark.level == player.level() && mark.until > player.level().getGameTime() ? mark : null;
    }

    /** Both waits are over at once (tests). */
    static void refresh(ServerPlayer player) {
        SpindleSaves.timer(player).clear(READY).clear(DEATH_READY);
    }

    /** The save did not happen after all. */
    static void refund(ServerPlayer player) {
        SpindleSaves.timer(player).clear(DEATH_READY);
    }

    // =========================
    // R
    // =========================

    static boolean press(ServerPlayer player, ServerLevel sl) {
        Mark mark = mark(player);
        if (mark == null) return marks(player, sl);
        if (sl.getGameTime() - mark.made < SpindleTuning.FORK_LEAST_TICKS) return false;       // a held key repeats itself
        if (Teleport.isStopped(player) || !Teleport.canGo(player)) return refuse(player, "Something holds you here, and time does not fork.");
        if (OneWay.stops(player, null)) return refuse(player, "There is only one way here, and it does not fork.");
        take(player, sl, mark, placeOf(player, sl, mark), false);
        Spells.tell(player, Component.literal("Time forks, and you take the other way."));
        return true;
    }

    private static boolean refuse(ServerPlayer player, String why) {
        SpindlePowers.say(player, why);
        FateSpindleFx.fails(player);
        return false;
    }

    private static boolean marks(ServerPlayer player, ServerLevel sl) {
        Timers.Holder timer = SpindleSaves.timer(player);
        if (timer.active(READY)) return refuse(player, "Time forks again in " + timer.secondsLeft(READY) + " s.");
        int ticks = Math.max(1, Math.round(SpindleTuning.FORK_SECONDS * 20 * FateSpindle.power(player)));
        long now = sl.getGameTime();
        MARKS.put(player, new Mark(sl, player.position(), player.getYRot(), player.getXRot(), Rewind.now(player), now, now + ticks));
        timer.start(READY, SpindleTuning.FORK_EVERY_SECONDS * 20);
        HudTimer.show(player, TIMER, "The Fork", ticks, FateSpindle.UNSEALED_RGB);
        FateSpindleFx.forkMarked(player, ticks);
        return true;
    }

    // =========================
    // Going back
    // =========================

    /** The marked place if it still has room for them and is safe, else the nearest that is. Null: none, they fork where they are. */
    private static @Nullable Vec3 placeOf(ServerPlayer player, ServerLevel sl, Mark mark) {
        SafeSpots.load(sl, mark.at);
        if (Teleport.fits(player, sl, mark.at) && SafeSpots.landingSafe(sl, mark.at) && SafeSpots.overGround(sl, mark.at)) return mark.at;
        Vec3 near = StandBack.spotNear(player, sl, mark.at);
        return near != null && SafeSpots.overGround(sl, near) ? near : null;
    }

    /** They are as they were, and at 'to' (null: they stay). False: they should have gone there and could not. */
    private static boolean take(ServerPlayer player, ServerLevel sl, Mark mark, @Nullable Vec3 to, boolean byDeath) {
        Vec3 from = player.position();
        MARKS.remove(player);
        HudTimer.hide(player, TIMER);
        Rewind.put(player, whatGoesBack(player, mark.then));                       // (first: only the living are moved)
        player.stopRiding();
        boolean went = to != null && Teleport.of(player).ignoringTeleportRoots().fallGuard(StandBack.GRACE).go(sl, to);
        if (went) player.forceSetRotation(mark.yaw, false, mark.pitch, false);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        History.forget(player);                                                     // no second step back over this one
        FateSpindleFx.forkTaken(player, from, player.position(), byDeath);
        return went || to == null;
    }

    /** The marked moment without what must not come back: food nobody ate, and endless effects that are somebody else's to give. */
    private static Rewind.Moment whatGoesBack(ServerPlayer player, Rewind.Moment then) {
        Rewind.Moment now = Rewind.now(player);
        List<MobEffectInstance> effects = new ArrayList<>(now.effects());
        effects.removeIf(effect -> !effect.isInfiniteDuration());
        for (MobEffectInstance effect : then.effects()) if (!effect.isInfiniteDuration()) effects.add(effect);
        return new Rewind.Moment(then.time(), then.health(), then.absorption(), Math.min(then.food(), now.food()),
                Math.min(then.saturation(), now.saturation()), effects, then.sparing(), then.fire(), then.air());
    }

    /** They are dying of 'source': true, and time has forked by itself. False: nothing was spent. */
    static boolean save(ServerPlayer player, DamageSource source) {
        Mark mark = mark(player);
        if (mark == null || !FateSpindle.unsealed(player) || SpindleSaves.timer(player).active(DEATH_READY)) return false;
        DeathSaves.Check check = DeathSaves.check(player, source).price(FateSpindle.UNIQUENESS).voidToo().rules(Decree.Rule.RESURRECTION);
        if (!check.ok()) return false;
        Vec3 to = SpindleSaves.isHeld(player) ? null : placeOf(player, mark.level, mark);
        if (to == null && !SpindleSaves.isSafeHere(player, mark.level)) return false;            // (out of the void they have to be moved)
        if (!check.claim()) return false;
        SpindleSaves.timer(player).start(DEATH_READY, SpindleTuning.FORK_DEATH_EVERY_SECONDS * 20);
        if (!take(player, mark.level, mark, to, true) && !SpindleSaves.isSafeHere(player, mark.level)) {   // (asked above: something new stopped it)
            refund(player);
            player.setHealth(0);
            return false;
        }
        DeathSaves.grace(player, DeathSaves.GRACE);
        Spells.tell(player, Component.literal("You died there. Time forks, and here you did not."));
        return true;
    }

    // =========================
    // Its end
    // =========================

    static void tick(ServerPlayer player) {
        if (!MARKS.isEmpty() && MARKS.has(player) && mark(player) == null) end(player);
    }

    /** The mark goes unused. Safe to call at any time. */
    static void end(ServerPlayer player) {
        if (MARKS.remove(player) == null) return;
        HudTimer.hide(player, TIMER);
        FateSpindleFx.forkFades(player);
    }
}
