package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Fleeing: is a player running from a fight right now? For anything that answers a retreat (fog that covers you, a
 * burst of speed, a parting shot, a downside that punishes cowards).
 *
 *   if (Fleeing.fleeing(player)) releaseFog(player);                  // running away from what hunts them, right now
 *   List<Mob> after = Fleeing.hunters(player, 24);                    // the mobs hunting them, nearest first
 *   boolean fighting = Fleeing.inFight(player, 100);                  // hit or hit something in the last 5 s, or hunted up close
 *   Vec3 way = Fleeing.runDirection(player);                          // which way they ran (flat, length 1), ZERO if they stood
 *
 * Someone flees when all of these hold:
 *   - they were in a fight lately (hurt by a mob, or hurt one, within FIGHT_MEMORY ticks)
 *   - something still hunts them within HUNT_RANGE (its target, or its brain's attack target, is them)
 *   - over the last WINDOW_TICKS they moved at least MIN_AWAY blocks away from those hunters (their own steps, so a
 *     zombie that keeps up with them does not hide the run), heading away (AWAY_ALIGNMENT)
 *   - they did not strike anything in the last STRUCK_GRACE ticks (a fighter stepping back to swing is not fleeing)
 *
 * Every player's position is written down every SAMPLE_EVERY ticks; nothing is saved, and a death, logout or change of
 * world starts it afresh. Player-only: mobs never ask. Pure maths (away(...)) is public for tests.
 *
 * Its tests: combat/FleeingAndKillMemoryGameTests. The guide: docs/HELPERS.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Fleeing {

    /** Ticks between two written positions. */
    public static final int SAMPLE_EVERY = 5;
    /** How far back a run is measured (ticks): 1.5 s. */
    public static final int WINDOW_TICKS = 30;
    /** Blocks they must have put between themselves and the hunters over the window (a walk is ~6, a sprint ~8). */
    public static final double MIN_AWAY = 3.0;
    /** How straight away from the hunters the run must point: 1 dead away, 0 sideways. */
    public static final double AWAY_ALIGNMENT = .45;
    /** How long a fight is remembered after the last blow either way (ticks). */
    public static final int FIGHT_MEMORY = 160;
    /** A blow they struck this recently means they are still fighting, not fleeing (ticks). */
    public static final int STRUCK_GRACE = 20;
    /** How far away a mob may hunt them and still count. */
    public static final double HUNT_RANGE = 24;
    /** A hunter this close counts as a fight even if no blow was struck yet. */
    public static final double CLOSE_HUNTER = 8;

    private record Sample(Vec3 at, long tick) {}

    private static final Map<UUID, Deque<Sample>> SAMPLES = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH, Clear.DIMENSION, Clear.RESPAWN);

    private Fleeing() {}

    // =========================
    // API
    // =========================

    /** True while the player runs from a fight (see the class comment for what counts). */
    public static boolean fleeing(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return false;
        if (!inFight(player, FIGHT_MEMORY)) return false;
        if (player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() < STRUCK_GRACE) return false;
        List<Mob> hunters = hunters(player, HUNT_RANGE);
        if (hunters.isEmpty()) return false;
        Sample then = oldest(player);
        if (then == null) return false;
        return away(then.at(), player.position(), centre(hunters)) >= MIN_AWAY
                && alignment(then.at(), player.position(), centre(hunters)) >= AWAY_ALIGNMENT;
    }

    /**
     * True when the player was in a fight within 'ticks': a mob hurt them, they hurt something, or (now) a mob hunting
     * them is within CLOSE_HUNTER blocks.
     */
    public static boolean inFight(ServerPlayer player, int ticks) {
        if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() <= ticks) return true;
        if (player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() <= ticks) return true;
        return !hunters(player, CLOSE_HUNTER).isEmpty();
    }

    /** The mobs within 'range' hunting the player (LoseTrack.chasing: their target or brain's attack target), nearest first. Their own marionettes never. */
    public static List<Mob> hunters(Player player, double range) {
        List<Mob> found = new ArrayList<>(LoseTrack.chasing(player, range));
        found.removeIf(mob -> Marionette.isMarionetteOf(mob, player));
        return found;
    }

    /** Which way the player moved over the window, flat and of length 1 (ZERO when they barely moved or nothing is known). */
    public static Vec3 runDirection(ServerPlayer player) {
        Sample then = oldest(player);
        if (then == null) return Vec3.ZERO;
        Vec3 moved = flat(player.position().subtract(then.at()));
        return moved.lengthSqr() < .01 ? Vec3.ZERO : moved.normalize();
    }

    /**
     * How many blocks a step from 'from' to 'to' took someone away from 'threat' (flat), measured along the line from
     * the threat to where they started: walking straight away counts in full, sideways not at all, toward it negative.
     */
    public static double away(Vec3 from, Vec3 to, Vec3 threat) {
        Vec3 out = flat(from.subtract(threat));
        if (out.lengthSqr() < 1.0E-6) return flat(to.subtract(from)).length();   // standing on it: any step is away
        return flat(to.subtract(from)).dot(out.normalize());
    }

    /** How straight away from 'threat' a step from 'from' to 'to' points: 1 dead away, 0 sideways, -1 toward it. */
    public static double alignment(Vec3 from, Vec3 to, Vec3 threat) {
        Vec3 step = flat(to.subtract(from));
        if (step.lengthSqr() < 1.0E-6) return 0;
        Vec3 out = flat(from.subtract(threat));
        if (out.lengthSqr() < 1.0E-6) return 1;
        return step.normalize().dot(out.normalize());
    }

    /** Forgets the player's written positions (after a teleport, so it does not read as a run). */
    public static void forget(Player player) {
        SAMPLES.remove(player.getUUID());
    }

    // =========================
    // Internals
    // =========================

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }

    private static Vec3 centre(List<Mob> mobs) {
        double x = 0, y = 0, z = 0;
        for (Mob mob : mobs) {
            x += mob.getX();
            y += mob.getY();
            z += mob.getZ();
        }
        return new Vec3(x / mobs.size(), y / mobs.size(), z / mobs.size());
    }

    /** The oldest position still inside the window (at least most of a window back), or null. */
    private static Sample oldest(Player player) {
        Deque<Sample> samples = SAMPLES.get(player.getUUID());
        if (samples == null || samples.isEmpty()) return null;
        Sample first = samples.peekFirst();
        long age = player.level().getGameTime() - first.tick();
        return age >= WINDOW_TICKS - SAMPLE_EVERY ? first : null;      // just logged in or teleported: not a run yet
    }

    /** Writes the player's position now (every SAMPLE_EVERY ticks). Public so a test can write one at will. */
    public static void sample(Player player) {
        long now = player.level().getGameTime();
        Deque<Sample> samples = SAMPLES.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        samples.addLast(new Sample(player.position(), now));
        while (samples.size() > 1 && now - samples.peekFirst().tick() > WINDOW_TICKS) samples.removeFirst();
    }

    @SubscribeEvent
    public static void onFleeingPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.isSpectator()) return;
        if (player.level().getGameTime() % SAMPLE_EVERY != 0) return;
        sample(player);
    }
}
