package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawGlass;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.ProjectileTempo;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The River's Pace (part 3, unsealed, from Dusk on): time does not run evenly round the hourglass any more. For every enemy within
 * RIVER_RADIUS, as in the broken pace of a Second Law Time Giant (SecondLawGlass has its numbers):
 *
 *   speed    another one each second, from a third to double (status/Tempo)
 *   footing  now and then (RIVER_STUMBLES a second) it stumbles: a bow half drawn, a shield, a wind-up break off
 *   casts    come up to a second late (combat/HeldActions)
 *   shots    an enemy's shot on its way to the holder flies at RIVER_SHOT_SPEED, and so sinks to the ground early (ProjectileTempo)
 *
 * A boss and a foe of a higher Sequence are only jerked about half as much and stumble half as often. Nothing touches the time of a God of
 * Decay. The holder does not notice. It lasts while the glass is in hand and the Hour holds; then everyone has their own time
 * again at once.
 */
public final class RiversPace implements UniquenessBoon {

    static final String NAME = "last_hourglass_river";
    private static final String SLOWED = "circle_of_inevitability_hourglass_shot_sinks";
    /** A little more than the second until the next beat. */
    private static final int HOLDS = 25;
    /** A shot so near to the holder is slowed wherever it is going (blocks). */
    private static final double CLOSE = 3;

    /** The holders whose River runs, each with whoever it carries along now. Empty for most of the time: the rules below ask it first. */
    private static final Map<ServerPlayer, Set<LivingEntity>> RUNS = new HashMap<>();

    /** Once, in HourglassWiring. */
    static void connect() {
        ProjectileTempo.addRule(shot -> RUNS.isEmpty() || !sinks(shot) ? 1 : HourglassTuning.RIVER_SHOT_SPEED);
        Shot.addPace(by -> RUNS.isEmpty() || !carries(by) ? 1 : HourglassTuning.RIVER_SHOT_SPEED);      // a Beyonder's bolts
        HeldActions.addRule(one -> RUNS.isEmpty() || !carries(one) ? 0 : SecondLawGlass.castLate(one.getRandom()));
        LastHourglass.onEnd((player, why) -> end(player));
        Hours.onReset(RiversPace::end);
    }

    @Override
    public int minLevel() {
        return LastHourglass.UNSEALED;
    }

    @Override
    public Component describe() {
        return Component.literal("River's Pace (Dusk): time jumps near you. Enemies within " + (int) HourglassTuning.RIVER_RADIUS
                + " blocks lurch and stumble, their casts come late, and shots at you sink to a third of their speed.");
    }

    // =========================
    // Enemies
    // =========================

    @Override
    public void second(Wielder wielder) {
        ServerPlayer player = wielder.player();
        if (!Hours.atLeast(player, Hours.Hour.DUSK)) {
            end(player);
            return;
        }
        Set<LivingEntity> now = new HashSet<>(HourglassFoes.near(player, HourglassTuning.RIVER_RADIUS));
        now.removeIf(SecondLawGlass::isUnslowed);
        Set<LivingEntity> before = RUNS.put(player, now);
        if (before != null) for (LivingEntity one : before) if (!now.contains(one)) Tempo.remove(one, NAME);
        RandomSource random = player.getRandom();
        for (LivingEntity one : now) {
            boolean great = HourglassFoes.isBoss(one) || SequenceGap.stronger(one, player);
            double jump = SecondLawGlass.brokenSpeed(random);
            Tempo.apply(one, NAME, great ? (1 + jump) / 2 : jump, HOLDS);
            if (random.nextFloat() >= HourglassTuning.RIVER_STUMBLES * (great ? .5f : 1)) continue;
            SecondLawGlass.slips(one);
            HourglassFx.riverJumps(player, one);
        }
    }

    @Override
    public void idle(Wielder wielder) {
        end(wielder.player());
    }

    /** Whether this one's time jumps now. */
    static boolean carries(LivingEntity one) {
        for (Map.Entry<ServerPlayer, Set<LivingEntity>> run : RUNS.entrySet())
            if (run.getValue().contains(one) && Hours.atLeast(run.getKey(), Hours.Hour.DUSK)) return true;
        return false;
    }

    static void end(ServerPlayer player) {
        if (RUNS.isEmpty()) return;
        for (ServerPlayer holder : List.copyOf(RUNS.keySet())) {                        // by its id: an old body's River ends too
            if (!holder.getUUID().equals(player.getUUID())) continue;
            for (LivingEntity one : RUNS.remove(holder)) Tempo.remove(one, NAME);
        }
    }

    // =========================
    // Shots
    // =========================

    /** An enemy's shot that is near a holder, or within the radius and on its way to them. */
    static boolean sinks(Projectile shot) {
        for (ServerPlayer holder : RUNS.keySet()) {
            if (holder.level() != shot.level()) continue;
            Vec3 way = holder.getBoundingBox().getCenter().subtract(shot.position());
            double far = way.length();
            if (far > HourglassTuning.RIVER_RADIUS || !(shot.getOwner() instanceof LivingEntity by)
                    || far > CLOSE && way.normalize().dot(shot.getDeltaMovement().normalize()) < HourglassTuning.RIVER_SHOT_AIM
                    || !HourglassFoes.isFoe(holder, by) || SecondLawGlass.isUnslowed(by) || !Hours.atLeast(holder, Hours.Hour.DUSK)) continue;
            if (!shot.getPersistentData().getBooleanOr(SLOWED, false)) {
                shot.getPersistentData().putBoolean(SLOWED, true);
                HourglassFx.shotSinks(shot);
            }
            return true;
        }
        return false;
    }
}
