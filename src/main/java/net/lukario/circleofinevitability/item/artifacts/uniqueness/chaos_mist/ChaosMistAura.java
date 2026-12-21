package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Pacifying Aura (Chaos Mist system 6, part 3): weak mobs near the bearer of the Mist Sphere stay calm until the
 * bearer strikes first.
 *
 *  - Weak: a mob (never a player) that is no Beyonder and has less than 20 max health (spiders, silverfish, small
 *    slimes, vexes, piglins, bees...). Zombies, skeletons and creepers have exactly 20, so they are not weak (default).
 *  - Calm: within 12 blocks (6 while the Sphere is only carried) such a mob cannot pick the bearer as its target, and
 *    once a second the ones already chasing the bearer forget them (LoseTrack.forget: target, anger, path).
 *  - Strike first: hurting a mob in any way provokes it for 60 s (combat/Provoked), and its own kind within 8 blocks
 *    saw it and are provoked too. A weak mob that hurts the bearer anyway (it was angry before the aura reached it)
 *    is provoked as well, so a fight that started keeps going.
 *
 * Numbers in ChaosMistTuning (AURA_*). Part 9 adds sounds and looks through onCalmed / onProvoked; plain particles
 * play already.
 */
public final class ChaosMistAura implements UniquenessBoon {

    /** The one boon, as part 1 adds it to the Sphere: .boon(ChaosMistAura.BOON). */
    public static final ChaosMistAura BOON = new ChaosMistAura();

    /** 'mob' was chasing the bearer and calmed down just now. */
    @FunctionalInterface
    public interface CalmListener {
        void calmed(ServerPlayer bearer, Mob mob);
    }

    /** The bearer struck a calm mob first: 'mob' and 'kin' more of its kind are provoked. */
    @FunctionalInterface
    public interface ProvokeListener {
        void provoked(ServerPlayer bearer, Mob mob, int kin);
    }

    private static final List<CalmListener> CALMED = new ArrayList<>();
    private static final List<ProvokeListener> PROVOKED = new ArrayList<>();

    public static void onCalmed(CalmListener listener) { CALMED.add(listener); }
    public static void onProvoked(ProvokeListener listener) { PROVOKED.add(listener); }

    /** Plays its own plain particles (part 9 may turn them off when it brings its own). */
    public static boolean plainFx = true;

    private ChaosMistAura() {}

    @Override
    public Component describe() {
        return Component.literal("Pacifying Aura: weak mobs (under " + (int) ChaosMistTuning.AURA_MAX_HEALTH + " max health) within "
                + (int) ChaosMistTuning.AURA_RADIUS + " blocks stay calm until you strike first. Half the reach while not held.");
    }

    // =========================
    // Who is calm
    // =========================

    /** The aura's reach for this bearer now: 12 blocks held, 6 carried. */
    public static double radius(Player bearer) {
        return ChaosMistTuning.AURA_RADIUS * ChaosMist.power(bearer);
    }

    /** Weak enough to be calmed: a mob, no Beyonder, under the health line. */
    public static boolean weak(LivingEntity e) {
        return e instanceof Mob mob && mob.isAlive() && !BeyonderMobs.isBeyonder(mob)
                && mob.getMaxHealth() < ChaosMistTuning.AURA_MAX_HEALTH;
    }

    /** True when 'bearer' struck 'mob' (or it struck them) within the provoked window. */
    public static boolean provoked(Mob mob, Player bearer) {
        return Provoked.within(mob, bearer, ChaosMistTuning.AURA_PROVOKED_TICKS);
    }

    /** True when the aura keeps 'mob' calm towards 'bearer' right now (weak, in reach, not provoked). */
    public static boolean calm(Mob mob, Player bearer) {
        if (!weak(mob) || mob.level() != bearer.level()) return false;
        double r = radius(bearer);
        return mob.distanceToSqr(bearer) <= r * r && !provoked(mob, bearer);
    }

    // =========================
    // Hooks
    // =========================

    @Override
    public boolean refusesTarget(Wielder w, Mob mob) {
        return calm(mob, w.player());
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        for (Mob mob : LoseTrack.chasing(player, radius(player))) {
            if (!calm(mob, player)) continue;
            LoseTrack.forget(mob, player);
            if (plainFx) w.level().sendParticles(ParticleTypes.WHITE_ASH, mob.getX(), mob.getY() + mob.getBbHeight() * .8, mob.getZ(),
                    6, .2, .2, .2, .01);
            for (CalmListener l : CALMED) l.calmed(player, mob);
        }
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        if (!(victim instanceof Mob mob) || !mob.isAlive()) return;
        ServerPlayer player = w.player();
        boolean wasCalm = calm(mob, player);
        Provoked.by(mob, player);
        int kin = Provoked.spread(mob, player, ChaosMistTuning.AURA_PACK_RADIUS);
        if (!wasCalm) return;
        if (plainFx) Spells.sound(w.level(), mob.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, .5f, .7f);
        for (ProvokeListener l : PROVOKED) l.provoked(player, mob, kin);
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        LivingEntity attacker = Graft.attackerOf(source);
        if (attacker instanceof Mob mob && weak(mob)) Provoked.by(mob, w.player());   // it is in the fight already
        return amount;
    }
}
