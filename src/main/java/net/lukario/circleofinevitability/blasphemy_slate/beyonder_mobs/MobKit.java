package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/**
 * Small building blocks for a Pathway's mob kit (its ...Mobs class) when its player abilities are written only for
 * players and the mob needs its own short version: a bolt at the target, a burst round itself, a zone that ticks, an
 * effect. Everything goes through MobSpells.strike, so players take BeyonderMobRules.DAMAGE_TO_PLAYERS of it.
 *
 *   MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Water Lash", 7, 150, 80, 16)
 *           .cast((mob, target, sl) -> MobKit.bolt(mob, target, sl, 9f, 0x2A6BD8, SoundEvents.PLAYER_SPLASH)));
 *
 * Damage and cost by Sequence, for a kit to stay in line with the others: MobKit.damage(sequence), MobKit.cost(sequence).
 */
public final class MobKit {

    private MobKit() {}

    //                                     Seq: 0     1     2     3     4     5     6     7     8     9
    private static final float[] DAMAGE = {100f,  70f,  45f,  30f,  22f,  16f,  12f,   9f,   6f,   4f};
    private static final float[] COST   = {20000, 12000, 8000, 5000, 2500, 1200,  500,  150,   40,   10};

    /** About what a mob ability of that Sequence deals (to a mob; a player takes DAMAGE_TO_PLAYERS of it). */
    public static float damage(int sequence) {
        return DAMAGE[Math.max(0, Math.min(9, sequence))];
    }

    /** About what a mob ability of that Sequence costs. */
    public static float cost(int sequence) {
        return COST[Math.max(0, Math.min(9, sequence))];
    }

    /** A mob ability with its name, Sequence, cost (of that Sequence), cooldown and range set. */
    public static MobAbility ability(String pathway, int key, boolean sneak, String name, int sequence, int cooldown, double range) {
        return MobAbility.of(pathway, key, sneak).named(name).sequence(sequence).cost(cost(sequence))
                .cooldown(cooldown).range(range);
    }

    // =========================
    // Shapes
    // =========================

    /** Turns to it, a line of its color to its chest, and the hit. True (it went off). */
    public static boolean bolt(Mob mob, LivingEntity target, ServerLevel sl, float damage, int rgb, SoundEvent sound) {
        MobSpells.face(mob, target);
        line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(target), rgb, 1.2f);
        MobSpells.strike(mob, target, damage);
        if (sound != null) Spells.sound(sl, target.position(), sound, 1f, 1f);
        return true;
    }

    /** Every enemy within 'radius' of 'center' is struck (and 'also' runs on each). A ring of its color. How many were hit. */
    public static int burst(Mob mob, ServerLevel sl, Vec3 center, double radius, float damage, int rgb,
                            Consumer<LivingEntity> also) {
        SpellFx.shockRing(sl, center, radius, 0xFF000000 | rgb, 10, 0);
        int hit = 0;
        for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, center, radius)) {
            if (damage > 0) MobSpells.strike(mob, enemy, damage);
            if (also != null) also.accept(enemy);
            hit++;
        }
        return hit;
    }

    /**
     * A zone at 'center' for 'ticks': every 'every' ticks its enemies in 'radius' are struck for 'damage' (and 'also'
     * runs on each). It ends early if the mob dies or leaves.
     */
    public static void zone(Mob mob, ServerLevel sl, Vec3 center, double radius, int ticks, int every, float damage,
                            int rgb, Consumer<LivingEntity> also) {
        SpellFx.steadyRing(sl, center, radius, 0xFF000000 | rgb, ticks, 0);
        for (int t = 0; t < ticks; t += Math.max(1, every)) {
            Later.run(sl, t, () -> {
                if (!MobSpells.casterStillHere(mob, sl)) return;
                puff(sl, center.add(0, 0.3, 0), rgb, (int) (radius * 4), radius * 0.5);
                for (LivingEntity enemy : MobSpells.enemiesAround(mob, sl, center, radius)) {
                    if (damage > 0) MobSpells.strike(mob, enemy, damage);
                    if (also != null) also.accept(enemy);
                }
            });
        }
    }

    /** The same blow 'times' times, 'every' ticks apart, at whatever the target is then (a storm, a volley). */
    public static void volley(Mob mob, LivingEntity target, ServerLevel sl, int times, int every, Consumer<LivingEntity> blow) {
        for (int i = 0; i < times; i++) {
            Later.run(sl, i * every, () -> {
                if (!MobSpells.casterStillHere(mob, sl) || !target.isAlive() || target.level() != sl) return;
                blow.accept(target);
            });
        }
    }

    // =========================
    // Looks and effects
    // =========================

    public static void line(ServerLevel sl, Vec3 from, Vec3 to, int rgb, float size) {
        ParticleShapes.line(sl, new DustParticleOptions(rgb & 0xFFFFFF, size), from, to, 4);
    }

    public static void puff(ServerLevel sl, Vec3 at, int rgb, int count, double spread) {
        sl.sendParticles(new DustParticleOptions(rgb & 0xFFFFFF, 1.2f), at.x, at.y, at.z,
                Math.max(1, count), spread, spread * 0.6, spread, 0.0);
    }

    /** A vanilla effect for 'ticks' (amplifier 0 = level I). */
    public static void effect(LivingEntity target, Holder<MobEffect> effect, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(effect, ticks, amplifier));
    }

    /** The friends of the mob round 'center' (itself included). */
    public static List<LivingEntity> friends(Mob mob, ServerLevel sl, Vec3 center, double radius) {
        List<LivingEntity> friends = new java.util.ArrayList<>(MobSpells.friendsAround(mob, sl, center, radius));
        if (!friends.contains(mob)) friends.add(mob);
        return friends;
    }

    // =========================
    // Servants
    // =========================

    /** True while it has fewer servants than BeyonderMobRules.MAX_SUMMONS (put it in the ability's when()). */
    public static boolean canSummon(Mob mob) {
        return net.lukario.circleofinevitability.status.Marionette.of(mob).size() < BeyonderMobRules.MAX_SUMMONS;
    }

    /**
     * Up to 'count' servants of 'type' (never more than MAX_SUMMONS in all) round it, fighting for it for 'ticks' and
     * then gone (status/Marionette summons: no drops, never Beyonders). 'each' runs on every one (null: nothing). How many came.
     */
    public static int summon(Mob mob, ServerLevel sl, net.minecraft.world.entity.EntityType<? extends Mob> type, int count,
                             int ticks, int rgb, Consumer<Mob> each) {
        int room = BeyonderMobRules.MAX_SUMMONS - net.lukario.circleofinevitability.status.Marionette.of(mob).size();
        int came = 0;
        for (int i = 0; i < Math.min(count, room); i++) {
            double angle = (Math.PI * 2 * i) / Math.max(1, count);
            Vec3 feet = mob.position().add(Math.cos(angle) * 1.8, 0, Math.sin(angle) * 1.8);
            Mob servant = net.lukario.circleofinevitability.status.Marionette.spawnSummon(type, mob, sl, feet, mob.getYRot(), ticks);
            if (servant == null) continue;
            if (mob.getTarget() != null) servant.setTarget(mob.getTarget());
            puff(sl, feet.add(0, 0.5, 0), rgb, 12, 0.4);
            if (each != null) each.accept(servant);
            came++;
        }
        return came;
    }
}
