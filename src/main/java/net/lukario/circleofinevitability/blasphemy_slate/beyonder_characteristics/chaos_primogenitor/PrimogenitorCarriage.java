package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.mount.Coach;
import net.lukario.circleofinevitability.mount.Mounts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Carriage (key 6, Sequence 4) of the Chaos Primogenitor Pathway: a black carriage drawn by two demons (mount/Coach). Whoever called it
 * drives, up to three friends get in with a right-click. Faster than any horse, up whatever is in the way, and it runs over enemies. It
 * waits a while when everybody has got out. Cast from inside it drives off, cast from elsewhere it comes again.
 */
final class PrimogenitorCarriage {

    static final float RUNS_OVER = 14;
    /** From this speed on (blocks a tick) it runs over somebody, and how far that throws them. */
    static final double FAST = 0.2, THROWS = 1.1, LIFTS = 0.45;
    /** It stands empty for 20 seconds, then it is gone. */
    static final int WAITS = 400;
    private static final int LOOK_EVERY = 10, LOOK_TICKS = 20;

    private static final Map<UUID, Coach> OUT = new HashMap<>();

    static AbilityWheel.Result carriage(ServerPlayer player, ServerLevel sl) {
        Coach theirs = of(player);
        if (theirs != null && player.getVehicle() == theirs) {
            theirs.drivesOff();
            return AbilityWheel.Result.FREE;
        }
        if (!call(player, sl)) return ChaosPrimogenitor.refuse(player, "There is no room for it here.");
        return AbilityWheel.Result.DONE;
    }

    /** Carriage, for anyone: a mob drives it at whoever it fights. False: no room. The one they had is gone. */
    static boolean call(LivingEntity caster, ServerLevel sl) {
        Entity mount = caster.getVehicle();
        caster.stopRiding();
        Coach coach = Coach.call(caster, sl, Mounts.DEMON_CARRIAGE);
        if (coach == null) {
            if (mount != null && !mount.isRemoved()) caster.startRiding(mount);
            return false;
        }
        sendAway(caster);
        OUT.put(caster.getUUID(), coach);
        coach.guests(one -> Spells.isFriend(caster, one))
                .runsOver(FAST, one -> Spells.isEnemy(caster, one), one -> runsOver(caster, coach, one, sl))
                .waits(WAITS)
                .onEnd(gone -> {
                    OUT.remove(caster.getUUID(), gone);
                    PrimogenitorFxHigher.carriageLeaves(sl, gone.position());
                });
        PrimogenitorFxHigher.carriageComes(caster, sl, coach.position());
        coach.looks(LOOK_EVERY, (one, speed) -> PrimogenitorFxHigher.carriage(one, sl, LOOK_TICKS, speed));
        return true;
    }

    /** Do they sit in their own carriage? */
    static boolean isInside(ServerPlayer player) {
        Coach coach = of(player);
        return coach != null && player.getVehicle() == coach;
    }

    /** The one they have out, or null. */
    static @Nullable Coach of(LivingEntity caster) {
        Coach coach = OUT.get(caster.getUUID());
        return coach == null || coach.isRemoved() ? null : coach;
    }

    private static void runsOver(LivingEntity caster, Coach coach, LivingEntity one, ServerLevel sl) {
        PrimogenitorFxHigher.carriageRunsOver(one, sl);
        ChaosPrimogenitor.strike(caster, one, RUNS_OVER * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.MADAME));
        Spells.push(one, coach.position(), THROWS, LIFTS);
    }

    static void sendAway(LivingEntity caster) {
        Coach coach = OUT.remove(caster.getUUID());
        if (coach != null && !coach.isRemoved()) coach.drivesOff();
    }

    /** Respawned, left the Pathway, or logged out (PrimogenitorParamita passes the moments on). */
    static void forget(Player player) { sendAway(player); }

    static void stops() {
        for (Coach coach : List.copyOf(OUT.values())) if (!coach.isRemoved()) coach.drivesOff();
        OUT.clear();
    }

    private PrimogenitorCarriage() {}
}
