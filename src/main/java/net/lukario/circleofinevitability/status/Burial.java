package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * Burial: an entity is pulled down into the ground, held there and then put back where it stood. For hands
 * that drag something under, quicksand, a grave that opens. Works from any class/ability:
 *
 *   if (Burial.bury(target, 20, 40)) { ... }   // goes under in 1 second, stays under for 2. false if it cannot be buried
 *   Burial.isBuried(entity)
 *   Burial.ticksLeft(entity)
 *   Burial.release(target);                     // back on the surface now
 *
 * While it is under it can do nothing (it is rooted for that time), and the ground chokes it the way it chokes
 * anything that is buried: that damage is the game's own, about 2 a second.
 *
 * It sinks slowly at first and then faster (the same curve as ModelFx.Ease.IN). When something visible drags
 * it down, give that thing's own depth as 'pull' and the two go down together:
 *
 *   // arms that sink 3.4 blocks with Ease.IN in 20 ticks: what they hold goes down exactly as fast as they do,
 *   // and stops once all of it is under
 *   Burial.bury(target, 20, 40, 3.4);
 *
 *   Burial.buryTo(target, 8, 100, target.getBbHeight() / 2, RootRestriction.MOVE);     // only to the waist: held, not choked
 *
 * What cannot be buried: something already buried, anything taller than MAX_HEIGHT or wider than MAX_WIDTH,
 * creative players and spectators.
 *
 * Saved with the entity: one that is under when the world closes still comes back up after it opens again.
 * Something that dies while it is under is put back on the surface first, so its loot is not left in the ground.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Burial {

    /** Bigger things than this are not pulled under. */
    public static double MAX_HEIGHT = 4.0;
    public static double MAX_WIDTH = 3.0;

    /** How far below the surface the top of its head ends up. */
    private static final double COVER = 0.2;

    private static final String TAG = "circle_of_inevitability_burial";      // {X, Y, Z, Sink, Hold, Pull, Deepest, Age}
    private static final String X = "X";
    private static final String Y = "Y";
    private static final String Z = "Z";
    private static final String SINK = "Sink";
    private static final String HOLD = "Hold";
    private static final String PULL = "Pull";
    private static final String AGE = "Age";
    private static final String DEEPEST = "Deepest";

    private Burial() {}

    // =========================
    // API
    // =========================

    public static boolean canBury(LivingEntity target) {
        if (!target.isAlive() || isBuried(target)) return false;
        if (target.getBbHeight() > MAX_HEIGHT || target.getBbWidth() > MAX_WIDTH) return false;
        return !(target instanceof Player player && (player.getAbilities().invulnerable || player.isSpectator()));
    }

    /** Pulls it under over 'sinkTicks' ticks, keeps it there for 'holdTicks' and puts it back. False if it cannot be buried. */
    public static boolean bury(LivingEntity target, int sinkTicks, int holdTicks) {
        return bury(target, sinkTicks, holdTicks, target.getBbHeight() + COVER);
    }

    /**
     * The same, dragged by something that itself goes 'pull' blocks down in 'sinkTicks' ticks (with Ease.IN).
     * The entity goes down with it and stops once all of it is under.
     */
    public static boolean bury(LivingEntity target, int sinkTicks, int holdTicks, double pull) {
        return put(target, sinkTicks, holdTicks, pull, target.getBbHeight() + COVER, RootRestriction.EVERYTHING);
    }

    /**
     * Only 'depth' blocks down (half its height = to the waist): it can be seen and struck, nothing chokes it, and it is
     * held in the ways you name:  Burial.buryTo(target, 8, 100, target.getBbHeight() / 2, RootRestriction.MOVE, RootRestriction.JUMP)
     */
    public static boolean buryTo(LivingEntity target, int sinkTicks, int holdTicks, double depth, RootRestriction... held) {
        return put(target, sinkTicks, holdTicks, depth, depth, Set.of(held));
    }

    private static boolean put(LivingEntity target, int sinkTicks, int holdTicks, double pull, double deepest, Set<RootRestriction> held) {
        if (target.level().isClientSide() || !canBury(target)) return false;

        int sink = Math.max(1, sinkTicks);
        int hold = Math.max(0, holdTicks);

        CompoundTag tag = new CompoundTag();
        tag.putDouble(X, target.getX());
        tag.putDouble(Y, target.getY());
        tag.putDouble(Z, target.getZ());
        tag.putInt(SINK, sink);
        tag.putInt(HOLD, hold);
        tag.putDouble(PULL, pull);
        tag.putDouble(DEEPEST, deepest);
        tag.putInt(AGE, 0);
        target.getPersistentData().put(TAG, tag);

        Root.apply(target, sink + hold, held);
        return true;
    }

    public static boolean isBuried(Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    /** Ticks until it is put back (0 = it is not buried). */
    public static int ticksLeft(Entity entity) {
        if (!isBuried(entity)) return 0;
        CompoundTag tag = entity.getPersistentData().getCompoundOrEmpty(TAG);
        return Math.max(0, tag.getIntOr(SINK, 0) + tag.getIntOr(HOLD, 0) - tag.getIntOr(AGE, 0));
    }

    /**
     * Puts it back where it stood, now. Does nothing if it is not buried. (When this is called early, the root
     * that came with the burial still runs to its end: Root.remove(target) frees it at once.)
     */
    public static void release(LivingEntity target) {
        if (!isBuried(target)) return;
        CompoundTag tag = target.getPersistentData().getCompoundOrEmpty(TAG);
        target.getPersistentData().remove(TAG);
        place(target, tag.getDoubleOr(X, 0.0), tag.getDoubleOr(Y, 0.0), tag.getDoubleOr(Z, 0.0));
    }

    // =========================
    // Internals
    // =========================

    private static void place(LivingEntity entity, double x, double y, double z) {
        entity.teleportTo(x, y, z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onBurialLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !isBuried(entity)) return;

        CompoundTag tag = entity.getPersistentData().getCompoundOrEmpty(TAG);
        int sink = Math.max(1, tag.getIntOr(SINK, 0));
        int age = tag.getIntOr(AGE, 0) + 1;

        if (age >= sink + tag.getIntOr(HOLD, 0)) {
            release(entity);
            return;
        }
        tag.putInt(AGE, age);

        double deepest = tag.getDoubleOr(DEEPEST, entity.getBbHeight() + COVER);           // all of it under the ground
        double depth = deepest;
        if (age < sink) {
            double t = age / (double) sink;
            depth = Math.min(deepest, tag.getDoubleOr(PULL, 0.0) * t * t * t);      // slowly at first, then faster
        }
        place(entity, tag.getDoubleOr(X, 0.0), tag.getDoubleOr(Y, 0.0) - Math.max(0.0, depth), tag.getDoubleOr(Z, 0.0));
    }

    /** Whatever dies under the ground is put back first, so its loot and experience land where it was taken. */
    @SubscribeEvent
    public static void onBurialDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide() && isBuried(entity)) release(entity);
    }
}
