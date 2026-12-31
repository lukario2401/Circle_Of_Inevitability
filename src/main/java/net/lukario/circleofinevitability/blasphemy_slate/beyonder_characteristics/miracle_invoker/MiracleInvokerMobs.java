package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.miracle_invoker;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Miracle Invoker abilities as a Beyonder mob casts them (blasphemy_slate/beyonder_mobs: MobAbility, MobCasting).
 *
 * Its keys are written for any caster (its caster a LivingEntity, its aim the caster's facing, its sneak form read
 * from isShiftKeyDown), so a mob runs the very key a player presses: MobSpells.key turns it to its target, crouches it
 * for the sneak form, and the key checks, pays (out of what the mob's cast covers) and goes off, stacks and echoes of
 * its past self included. MiracleInvokerMobs.Events counts its juggle and projection down as a player's tick.
 *
 *   1  Paper Daggers (9), Wide Fan (9, sneak: close)
 *   2  Flaming Jump (8: to a target far off), Flame Control (8, sneak)
 *   3  Damage Transfer (7), Paper Figurine Substitute (7, sneak)
 *   4  Air Cannon (6), Air Leap (6, sneak: when an enemy is close)
 *   5  Spirit Body Threads (5: its target becomes its marionette), Thread Web (5, sneak)
 *   6  Historical Void (4: a projection of its past self), Fog of History (4, sneak: when hurt)
 *   7  Grafting (3), Miracle (3, sneak)
 */
public final class MiracleInvokerMobs {

    private static final String P = MiracleInvoker.PATHWAY;

    private MiracleInvokerMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        // ---- key 1: Paper Daggers
        key(1, false, null, MiracleInvoker.DAGGER_COST, 40, MiracleInvoker.DAGGER_RANGE, true, null,
                MiracleInvoker::miracleInvokerPaperDagger);
        key(1, true, "Wide Fan", MiracleInvoker.DAGGER_COST, 80, MiracleInvoker.WIDE_FAN_RANGE, true, null,
                MiracleInvoker::miracleInvokerPaperDagger);

        // ---- key 2: Flaming Jump / Flame Control
        key(2, false, null, MiracleInvoker.FLAME_COST, 200, MiracleInvoker.JUMP_NEW_FLAME_RANGE, true,
                (mob, target, sl) -> mob.distanceTo(target) > 8.0, MiracleInvoker::miracleInvokerFlamingJump);
        key(2, true, "Flame Control", MiracleInvoker.FLAME_COST, MiracleInvoker.FLAME_TICKS, MiracleInvoker.FLAME_RANGE, true,
                null, MiracleInvoker::miracleInvokerFlamingJump);

        // ---- key 3: Damage Transfer / Paper Figurine Substitute
        key(3, false, null, MiracleInvoker.TRANSFER_COST, MiracleInvoker.TRANSFER_TICKS + 100, MiracleInvoker.TRANSFER_RANGE,
                true, null, MiracleInvoker::miracleInvokerDamageTransfer);
        key(3, true, "Paper Figurine Substitute", MiracleInvoker.TRANSFER_COST, MiracleInvoker.SUBSTITUTE_TICKS + 100, 16.0,
                false, (mob, target, sl) -> !Substitute.isArmed(mob), MiracleInvoker::miracleInvokerDamageTransfer);

        // ---- key 4: Air Cannon / Air Leap
        key(4, false, null, MiracleInvoker.CANNON_COST, 100, MiracleInvoker.CANNON_RANGE, true,
                (mob, target, sl) -> mob.distanceTo(target) > MiracleInvoker.CANNON_BLAST_RADIUS,
                MiracleInvoker::miracleInvokerAirCannon);
        key(4, true, "Air Leap", MiracleInvoker.CANNON_COST, 200, MiracleInvoker.LEAP_BLAST_RADIUS, false, null,
                MiracleInvoker::miracleInvokerAirCannon);

        // ---- key 5: Spirit Body Threads / Thread Web
        key(5, false, null, MiracleInvoker.THREADS_COST, MiracleInvoker.COUNTDOWN_SECONDS * 20 + 200, MiracleInvoker.THREADS_RANGE,
                true, (mob, target, sl) -> !Countdown.isRunning(mob) && Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS,
                MiracleInvoker::miracleInvokerCountdown);
        key(5, true, "Thread Web", MiracleInvoker.THREADS_COST, MiracleInvoker.COUNTDOWN_SECONDS * 20 + 200,
                MiracleInvoker.WEB_RADIUS, false, (mob, target, sl) -> !Countdown.isRunning(mob),
                MiracleInvoker::miracleInvokerCountdown);

        // ---- key 6: Historical Void / Fog of History
        key(6, false, null, MiracleInvoker.HISTORY_COST, MiracleInvoker.PROJECTION_TICKS + 200, 16.0, false, null,
                MiracleInvoker::miracleInvokerHistoricalVoid);
        key(6, true, "Fog of History", MiracleInvoker.HISTORY_COST, MiracleInvoker.FOG_TICKS + 400, 16.0, false,
                (mob, target, sl) -> MobSpells.hurt(mob, 0.4f) && !Concealment.isHidden(mob),     // never to step back out
                MiracleInvoker::miracleInvokerHistoricalVoid);

        // ---- key 7: Grafting / Miracle
        key(7, false, null, MiracleInvoker.GRAFT_COST, MiracleInvoker.GRAFT_TICKS + 200, MiracleInvoker.GRAFT_RANGE, true,
                null, MiracleInvoker::miracleInvokerGrafting);
        key(7, true, "Miracle", MiracleInvoker.GRAFT_COST, MiracleInvoker.MIRACLE_TICKS, 16.0, false,
                (mob, target, sl) -> MobSpells.hurt(mob, 0.5f), MiracleInvoker::miracleInvokerGrafting);
    }

    /** The player's key, run by the mob in one form. */
    private interface PlayerKey {
        void run(net.minecraft.world.entity.LivingEntity caster, net.minecraft.world.level.Level level, ServerLevel sl, boolean bypassClassCheck);
    }

    private static void key(int key, boolean sneak, String name, int cost, int cooldown, double range, boolean sight,
                            MobAbility.When when, PlayerKey cast) {
        MobAbility ability = MobAbility.of(P, key, sneak).cost(cost).cooldown(Math.max(40, cooldown)).range(range)
                .cast(MobSpells.key(sneak, (mob, sl) -> cast.run(mob, sl, sl, true)));
        if (name != null) ability.named(name);
        if (sight) ability.sight();
        if (when != null) ability.when(when);
        MobAbilities.register(ability);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Events {

        /** An Attendant mob: its juggle and its projection count down as a player's do. */
        @SubscribeEvent
        public static void onMiracleInvokerMobTick(LivingEvent.LivingTickEvent event) {
            if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel)) return;
            if (!P.equals(Beyonders.pathwayOf(mob))) return;
            MiracleInvoker.countDown(mob.getPersistentData(), MiracleInvoker.JUGGLE_LEFT);
            MiracleInvoker.countDown(mob.getPersistentData(), MiracleInvoker.PROJECTION_LEFT);
        }
    }
}
