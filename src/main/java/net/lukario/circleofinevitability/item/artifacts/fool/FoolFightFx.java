package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * How the Fool's four fight tricks look and sound (Paper Daggers, Air Bullet, Flaming Jump, Illusion). The paper dagger
 * and the orb are the models the Seer pathway's own abilities already use (attendant_of_mysteries/paper_dagger, orb);
 * the Illusion's double is fool/illusion_double, written by tools/model_gen/fool/illusion.py.
 */
public final class FoolFightFx {
    private FoolFightFx() {}

    // ---------- Paper Daggers ----------

    static final float DAGGER_SIZE = 0.9f;
    /** Middle of the dagger to its tip, in blocks (the model's tip is 10 px above its pivot). */
    static final double DAGGER_TIP = (20 - 10) / 16.0 * DAGGER_SIZE;
    static final ModelFx PAPER_DAGGER = ModelFx.of("attendant_of_mysteries/paper_dagger")
            .scale(DAGGER_SIZE).pivot(8, 10, 8)
            .glow().aura(0x60FFF2D0, 0.04f, 2).spin(34f);
    static final ParticleFx PAPER_SCRAP = ParticleFx.of("fx/paper")
            .color(0xFFFFF8E8).endColor(0x00E0D4B8)
            .size(0.1f).endSize(0.07f).sizeRandom(0.45f)
            .lifetime(24, 14).gravity(0.3f).friction(0.9f)
            .collide().spin(16f).randomRotation();
    static final SlashFx DAGGER_STREAK = SlashFx.line("slash/smooth")
            .color(0xA0FFF4DC).core(0xE0FFFFFF)
            .width(0.1f).taper(SlashFx.Taper.COMET);
    /** One dagger in flight; the hit is added per throw. Hangs a moment over the shoulder before it goes. */
    static final Shot DAGGER_SHOT = Shot.of(PAPER_DAGGER)
            .speed(2.6).width(0.35).tip(DAGGER_TIP)
            .trail(DAGGER_STREAK).stick(30);

    /** Paper leaves the pockets: a flurry of sheets round the wielder, folding sharp. */
    static void paperRises(ServerLevel sl, Vec3 chest, int daggers) {
        ParticleShapes.burst(sl, PAPER_SCRAP, chest, 6 + daggers * 4, 0.04, 0.16);
        Spells.sound(sl, chest, SoundEvents.BOOK_PAGE_TURN, 0.9f, SpellFx.wobble(1.4f, 0.1f));
    }

    /** One dagger leaves (pitch climbs with each one). */
    static void daggerThrown(ServerLevel sl, Vec3 from, int index) {
        Spells.sound(sl, from, SoundEvents.ARROW_SHOOT, 0.7f, 1.5f + index * 0.12f);
    }

    static void daggerHit(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, PAPER_SCRAP, at, 7, 0.05, 0.2);
        Spells.sound(sl, at, SoundEvents.PLAYER_ATTACK_CRIT, 0.7f, 1.5f);
    }

    static void daggerStuck(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, PAPER_SCRAP, at, 4, 0.03, 0.12);
        Spells.sound(sl, at, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.3f, 1.9f);
    }

    // ---------- Air Bullet ----------

    /** The bullet: compressed air, barely there (a faint shimmer, not a ball you can watch coming). */
    static final ModelFx AIR_BULLET = ModelFx.of("orb")
            .scale(0.35f).pivot(8, 8, 8).glow().unshaded().seeThrough()
            .color(0x30E4F4FF).spin(40f);
    static final ParticleFx AIR_PUFF = ParticleFx.of("fx/smoke")
            .color(0x60E8F4FF).endColor(0x00C8DCF0)
            .size(0.2f).endSize(0.6f).sizeRandom(0.3f)
            .lifetime(10, 6).friction(0.84f)
            .spin(3f).randomRotation();
    static final SlashFx AIR_WAKE = SlashFx.line("slash/smooth")
            .color(0x28DCEEFF).core(0x50FFFFFF)
            .width(0.18f).taper(SlashFx.Taper.COMET);
    static final Shot AIR_SHOT = Shot.of(AIR_BULLET)
            .speed(4.5).width(0.4).trail(AIR_WAKE);

    /** A snap of air at the fingertips, a ripple where it leaves. */
    static void airFired(ServerLevel sl, Vec3 from, Vec3 direction) {
        ModelFx ring = SpellFx.SHOCK_RING.color(0x70E4F4FF).lifetime(6)
                .key(0, ModelFx.pose().scale(0.2f))
                .key(6, ModelFx.pose().scale(0.9f), ModelFx.Ease.OUT)
                .during(1, 6, ModelFx.pose().alpha(0f));
        ParticleShapes.modelAlong(sl, ring, from, direction);
        ParticleShapes.cone(sl, AIR_PUFF, from, direction, 30, 5, 0.05, 0.25);
        Spells.sound(sl, from, SoundEvents.WIND_CHARGE_THROW, 0.6f, SpellFx.wobble(1.7f, 0.1f));
    }

    /** It lands: the air bursts out of it in a small pale ring. */
    static void airHit(ServerLevel sl, Vec3 at) {
        SpellFx.shockRing(sl, at.add(0, -0.3, 0), 1.2, 0xA0E8F6FF, 6, 0);
        ParticleShapes.burst(sl, AIR_PUFF, at, 8, 0.08, 0.3);
        Spells.sound(sl, at, SoundEvents.WIND_CHARGE_BURST.value(), 0.7f, SpellFx.wobble(1.4f, 0.1f));
    }

    static void airMissed(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, AIR_PUFF, at, 4, 0.04, 0.15);
    }

    // ---------- Flaming Jump ----------

    /** Sinks into the flames where they stand: a flare, the fire roaring up. */
    static void flameLeave(ServerLevel sl, Vec3 feet) {
        SpellFx.fireBurst(sl, feet.add(0, 0.9, 0), 1.6);
        Spells.sound(sl, feet, SoundEvents.FIRECHARGE_USE, 0.9f, 0.8f);
        Spells.sound(sl, feet, SoundEvents.ENDERMAN_TELEPORT, 0.5f, 0.6f);
    }

    /** A trail of embers arcing from one fire to the other. */
    static void flameArc(ServerLevel sl, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        int steps = Math.max(6, (int) (length * 2));
        double rise = Math.min(4.0, 1.0 + length * 0.15);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 at = from.lerp(to, t).add(0, 0.9 + Math.sin(t * Math.PI) * rise, 0);
            ParticleShapes.burst(sl, SpellFx.FIRE_EMBER, at, 2, 0.01, 0.05);
        }
    }

    /** Steps out of the other fire, the flames bowing out of the way. */
    static void flameArrive(ServerLevel sl, Vec3 feet) {
        SpellFx.fireBurst(sl, feet.add(0, 0.9, 0), 2.0);
        ParticleShapes.cone(sl, SpellFx.FIRE_EMBER, feet.add(0, 0.2, 0), Spells.UP, 60, 24, 0.1, 0.4);
        Spells.sound(sl, feet, SoundEvents.BLAZE_SHOOT, 0.9f, 0.7f);
    }

    // ---------- Illusion ----------

    /** The double: an empty hooded cape with the white mask, a little see-through, swaying gently. */
    static final ModelFx DOUBLE = ModelFx.of("fool/illusion_double")
            .pivot(8, 0, 8).unshaded().seeThrough().color(0xD8FFFFFF);
    /** Gray fog that curls round the double and the spot it leaves. */
    static final ParticleFx FOG = ParticleFx.of("fx/smoke")
            .color(0xB0C4C8D2).endColor(0x00808490)
            .size(0.5f).endSize(1.3f).sizeRandom(0.35f)
            .lifetime(30, 16).gravity(-0.01f).friction(0.9f)
            .spin(2f).randomRotation();
    static final String DOUBLE_TAG = "fool_illusion_double";

    /** The double steps out of the wielder: fog, a mirror's shimmer, and the model on the body for as long as it lasts. */
    static void doubleAppears(ServerLevel sl, Entity body, Vec3 from, int ticks) {
        ModelFx look = DOUBLE.lifetime(ticks + 10).fade(6, 10).tag(DOUBLE_TAG)
                .key(0, ModelFx.pose().scale(0.6f).alpha(0f))
                .key(6, ModelFx.pose().scale(1f).alpha(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOnTurning(sl, look, body, Vec3.ZERO, 0f, 0f, 0f);
        ParticleShapes.burst(sl, FOG, from.add(0, 1.0, 0), 16, 0.02, 0.1);
        ParticleShapes.burst(sl, FOG, body.position().add(0, 1.0, 0), 22, 0.02, 0.12);
        Spells.sound(sl, body.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f, 0.9f);
        Spells.sound(sl, from, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.6f, 1.2f);
    }

    /** A wisp of fog off the double now and then while it stands. */
    static void doubleBreathes(ServerLevel sl, Entity body) {
        ParticleShapes.burst(sl, FOG, body.position().add(0, 1.1, 0), 2, 0.005, 0.03);
    }

    /** It is struck down, or its time is up: it tears like paper and is gone in the fog. */
    static void doubleBursts(ServerLevel sl, Entity body, Vec3 at) {
        ParticleShapes.clearModels(sl, body, DOUBLE_TAG);
        ParticleShapes.burst(sl, FOG, at.add(0, 1.0, 0), 30, 0.03, 0.2);
        ParticleShapes.burst(sl, PAPER_SCRAP, at.add(0, 1.2, 0), 18, 0.05, 0.25);
        Spells.sound(sl, at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8f, 1.5f);
        Spells.sound(sl, at, SoundEvents.BOOK_PAGE_TURN, 1f, 0.7f);
    }
}
