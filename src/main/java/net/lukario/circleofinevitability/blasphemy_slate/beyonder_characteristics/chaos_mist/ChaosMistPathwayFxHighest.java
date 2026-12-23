package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.above;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.chest;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayFx.play;

/** The looks and sounds of key 7 of the Chaos Mist Pathway: pale fog, black and white, nothing bright. */
final class ChaosMistPathwayFxHighest {

    private static ModelFx ground(String name) { return ModelFx.of("truth/" + name).pivot(8, 0, 8); }

    private static ModelFx floating(String name) { return ModelFx.of("truth/" + name).pivot(8, 8, 8); }

    static final ModelFx DIVIDE = ground("divide").frames(3).seeThrough();
    static final ModelFx SHATTER = floating("sacred_shatter").frames(3).smooth().glow();
    static final ModelFx TABLET = ground("sentence_tablet").frames(2).smooth();
    static final ModelFx GRAY_GAVEL = ModelFx.of("truth/gray_gavel").pivot(8, 8, 24).seeThrough();
    static final ModelFx QUESTION = floating("uncertain_mark").frames(3).smooth().glow();
    static final ModelFx EDDY = ground("chaos_eddy").frames(4).seeThrough().unshaded();
    static final ModelFx STAR = floating("settled_star").seeThrough().glow().unshaded();
    /** The divide is this many blocks from its middle to its edge at scale 1. */
    private static final float DIVIDE_REACH = 1.42f;
    private static final float HALO_TILT = 35;
    static final int FOG_COLOR = 0xC4C5CC;
    /** No bank of the fog starts nearer to the eyes than this. */
    private static final double FOG_CLEAR = 6;
    private static final String FOG_TAG = "truth_chaos_fog";

    /** The body of the Chaos Mist: wide soft banks, faint one by one, thick together. A copy with other colours is another fog. */
    private static final ParticleFx FOG = ParticleFx.of("fx/fog_bank").color(0x90E0E0E6).endColor(0x00C0C0C8).size(2.6f).endSize(4.4f)
            .sizeRandom(0.4f).lifetime(70, 30).gravity(0f).friction(0.98f).spin(0.4f).randomRotation();
    private static final ParticleFx DARK_FOG = FOG.color(0x809A9AA4).endColor(0x00B0B0B8);
    /** The same fog in small: what rolls away from a body. */
    private static final ParticleFx BREATH = FOG.color(0xA0DCDCE2).size(0.45f).endSize(1.3f).lifetime(24, 12).friction(0.9f).spin(1f);
    private static final ParticleFx DARK_BREATH = BREATH.color(0xB0202026).endColor(0x00101014);

    private ChaosMistPathwayFxHighest() {}

    /**
     * Fog rolls away from a body, a third of it dark. It starts round it and below the eyes, never in the face of the
     * player whose body it is. 'wide' = how far from the middle it starts.
     */
    private static void breath(ServerLevel sl, LivingEntity one, int count, double wide, double speed) {
        breath(sl, one.position(), one.getBbHeight() * 0.6, count, wide, speed);
    }

    private static void breath(ServerLevel sl, Vec3 feet, double high, int count, double wide, double speed) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, share = 0.4 + random.nextDouble() * 0.6;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            ParticleShapes.spawn(sl, i % 3 == 0 ? DARK_BREATH : BREATH, feet.add(out.scale(wide * (0.7 + 0.3 * share))).add(0, 0.15 + random.nextDouble() * high, 0),
                    out.scale(speed * share).add(0, 0.01, 0));
        }
    }

    // =========================
    // Blasphemy
    // =========================

    static void deconstruct(ServerLevel sl, LivingEntity caster, ChaosMistPathwayOpposites.Pair pair, double radius, int ticks) {
        ModelFx look = DIVIDE.scale((float) radius / DIVIDE_REACH, 2.2f, (float) radius / DIVIDE_REACH).lifetime(ticks).fade(6, 20);
        ParticleShapes.model(sl, look.key(0, ModelFx.pose().frame(0)).key(26, ModelFx.pose().frame(1)).key(60, ModelFx.pose().frame(2)),
                Spells.groundUnder(caster, sl, caster).add(0, 0.06, 0), caster.getYRot(), 0, 0);
        SpellFx.shockRing(sl, caster.position(), radius, ChaosMistPathwayFx.PALE, 24, 0);
        breath(sl, caster, 48, 1.4, 0.5);
        play(sl, caster.position(), "deconstruct", 1.4f, 1f);
        play(sl, caster.position(), "whispers", 1f, 1f);
    }

    /** Its halo, tipped toward whoever breaks it. */
    static void profaned(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        float scale = Math.max(1.3f, target.getBbWidth() * 1.6f);
        ParticleShapes.modelOn(sl, SHATTER.scale(scale).lifetime(34).fade(3, 12).key(0, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(0))
                .key(30, ModelFx.pose().frame(2).up(-0.3f), ModelFx.Ease.OUT), target, above(target, 0.6), caster.getYRot() + 180, HALO_TILT, 0);
        Later.run(sl, 13, () -> {
            breath(sl, target, 18, target.getBbWidth() * 0.8, 0.16);
            SpellFx.shockRing(sl, target.position(), 3, ChaosMistPathwayFx.DARK, 10, 0);
        });
        play(sl, target.position(), "profane", 1.2f, 1f);
    }

    // =========================
    // Truth
    // =========================

    static void sentence(ServerLevel sl, LivingEntity writer, int ticks, String tag) {
        Vec3 aside = Spells.flatLook(writer).yRot((float) Math.toRadians(-28)).scale(5);             // it stands there for long: not in the way
        Vec3 at = Spells.groundAt(writer, sl, writer.position().add(aside).add(0, 1, 0));
        ParticleShapes.model(sl, TABLET.scale(1.6f).lifetime(ticks).fade(8, 20).tag(tag).key(0, ModelFx.pose().up(-1.6f).frame(0))
                .key(16, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(28, ModelFx.pose().frame(1), ModelFx.Ease.IN), at, writer.getYRot() + 180, 0, 0);
        Later.run(sl, 28, () -> {
            SpellFx.shockRing(sl, at, 14, ChaosMistPathwayFx.PALE, 16, 0);
            ParticleShapes.burst(sl, ChaosMistPathwayFx.INK, at.add(0, 1.2, 0), 30, 0.08, 0.3);
            play(sl, at, "stamp", 1.4f, 0.8f);
        });
        play(sl, at, "truth_written", 1.3f, 1f);
    }

    /** Something was something else: a small mark, never a flood of them. */
    static void counted(ServerLevel sl, LivingEntity one, ChaosMistPathwaySentences.Predicate as) {
        Vec3 at = one instanceof ServerPlayer ? one.position().add(Spells.flatLook(one).scale(0.6)).add(0, 0.5, 0) : chest(one);   // not in their eyes
        if (as == ChaosMistPathwaySentences.Predicate.WOUND) ParticleShapes.burst(sl, ChaosMistPathwayFx.SPARK, at, 6, 0.04, 0.18);
        else if (as == ChaosMistPathwaySentences.Predicate.DEBT) ParticleShapes.burst(sl, ChaosMistPathwayFx.COIN, at, 3, 0.05, 0.14);
        else ParticleShapes.burst(sl, ChaosMistPathwayFx.INK, at, 4, 0.03, 0.1);
    }

    static void flaws(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.shockRing(sl, caster.position(), radius, ChaosMistPathwayFx.GRAY, 20, 0);
        play(sl, caster.position(), "flaw", 1.3f, 1f);
    }

    static void flaw(ServerLevel sl, LivingEntity by, LivingEntity one, ChaosMistPathwayFlaws.Flaw flaw, int ticks) {
        ModelFx mark = floating("flaw_" + flaw.name().toLowerCase(Locale.ROOT)).glow().scale(0.7f).lifetime(ticks).fade(5, 10)
                .key(0, ModelFx.pose().up(-0.4f).scale(0.3f)).key(8, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOn(sl, mark, one, above(one, 0.85), by.getYRot() + 180, 0, 0);
        breath(sl, one, 6, one.getBbWidth() * 0.8, 0.05);
    }

    static void verdict(ServerLevel sl, LivingEntity caster) {
        SpellFx.shockRing(sl, caster.position(), 12, ChaosMistPathwayFx.GRAY, 14, 0);
        play(sl, caster.position(), "gavel", 1.6f, 0.7f);
    }

    static void judged(ServerLevel sl, LivingEntity by, LivingEntity one) {
        float scale = Math.clamp(one.getBbWidth() * 1.6f, 0.9f, 3f);
        ParticleShapes.modelOn(sl, GRAY_GAVEL.scale(scale).lifetime(28).fade(3, 10).key(0, ModelFx.pose().pitch(-80)).key(7, ModelFx.pose().pitch(-92))
                .key(12, ModelFx.pose().pitch(0), ModelFx.Ease.IN), one, above(one, scale * 0.85).add(Spells.flatLook(by).scale(-scale * 1.7)), by.getYRot(), 0, 0);
        Later.run(sl, 12, () -> {
            breath(sl, one.position(), 0.3, 12, one.getBbWidth() * 0.8, 0.2);
            SpellFx.shockRing(sl, one.position(), 2.4, ChaosMistPathwayFx.GRAY, 8, 0);
            play(sl, one.position(), "gavel", 0.8f, 1f);
        });
    }

    // =========================
    // Chaos
    // =========================

    /** The mark hangs in front of whoever asks, above their line of sight, so that they see it too. */
    static void asked(ServerLevel sl, LivingEntity who, boolean not) {
        ParticleShapes.model(sl, QUESTION.scale(0.8f).lifetime(40).fade(3, 10).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(1))
                .key(16, ModelFx.pose().frame(2)).key(24, ModelFx.pose().frame(1)).key(32, ModelFx.pose().frame(not ? 2 : 0)),
                who.getEyePosition().add(Spells.flatLook(who).scale(3)).add(0, 0.7, 0), who.getYRot() + 180, 0, 0);
        play(sl, who.position(), not ? "uncertain" : "coins", 1.2f, not ? 1f : 0.6f);
    }

    static void neverWas(ServerLevel sl, LivingEntity one) {
        breath(sl, one, 12, one.getBbWidth() * 0.9, 0.07);
        play(sl, one.position(), "uncertain", 0.6f, 1.3f);
    }

    static void stoodUp(ServerLevel sl, LivingEntity one) {
        ParticleShapes.model(sl, EDDY.scale(2.5f).lifetime(30).fade(4, 14).key(0, ModelFx.pose().frame(0)).key(30, ModelFx.pose().yaw(140)), one.position().add(0, 0.05, 0), 0, 0, 0);
        breath(sl, one, 36, one.getBbWidth() * 1.2, 0.2);
        play(sl, one.position(), "uncertain", 1.4f, 0.7f);
    }

    static void elsewhere(ServerLevel sl, LivingEntity meant, LivingEntity other) {
        ParticleShapes.line(sl, ChaosMistPathwayFx.MIST, chest(meant), chest(other), 1.5);
    }

    static void fogBegins(ServerLevel sl, LivingEntity caster, double radius, int ticks) {
        RandomSource random = caster.getRandom();
        Vec3 center = caster.position();
        for (int i = 0; i < 16; i++) {                                                 // flat eddies on the ground, each turning its own way
            double angle = Math.PI * 2 * i * 5 / 16 + random.nextDouble() * 0.3, far = radius * (0.12 + 0.82 * i / 16);
            Vec3 at = Spells.groundUnder(caster, sl, caster).add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
            at = Spells.groundAt(caster, sl, at.add(0, 3, 0)).add(0, 0.05, 0);
            float turn = (random.nextBoolean() ? 1 : -1) * (300 + random.nextInt(300));
            float wide = 2.5f + random.nextFloat() * 2;
            ParticleShapes.model(sl, EDDY.scale(wide, wide * 0.3f, wide).lifetime(ticks).fade(16 + i, 30).tag(FOG_TAG)
                    .key(0, ModelFx.pose().frame(i % 4)).key(ticks, ModelFx.pose().yaw(turn)), at, random.nextInt(360), 0, 0);
        }
        SpellFx.shockRing(sl, center, radius, ChaosMistPathwayFx.PALE, 40, 0);
        breath(sl, caster, 60, 1.6, 0.7);
        play(sl, center, "chaos_mist", 2f, 1f);
        fogBeat(sl, caster, center, radius);
    }

    /**
     * A second of the fog. Everyone in it has their own: the view closes in (the enemies' far more than its owner's), and
     * soft banks drift round them, a few of them dark. Whoever stands outside sees the banks at its edge.
     */
    static void fogBeat(ServerLevel sl, LivingEntity owner, Vec3 center, double radius) {
        RandomSource random = sl.getRandom();
        for (ServerPlayer viewer : sl.players()) {
            double away = viewer.position().distanceTo(center);
            if (away > radius + 32) continue;
            boolean lost = Spells.isEnemy(owner, viewer);
            if (away <= radius) FogVeil.show(viewer, FOG_COLOR, lost ? 1 : 5, lost ? 22 : 52, 30);
            for (int i = 0; i < 40; i++) {
                double angle = random.nextDouble() * Math.PI * 2, far = FOG_CLEAR + Math.sqrt(random.nextDouble()) * 22;
                Vec3 at = viewer.position().add(Math.cos(angle) * far, random.nextDouble() * 3 - 0.5, Math.sin(angle) * far);
                if (at.distanceTo(center) > radius) continue;
                ParticleShapes.spawnFor(viewer, i % 6 == 0 ? DARK_FOG : FOG, at, new Vec3(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5).scale(0.06));
            }
        }
        if (random.nextInt(4) == 0) play(sl, center, "whispers", 1.6f, 0.8f + random.nextFloat() * 0.3f);
    }

    static void fogEnds(ServerLevel sl, Vec3 center, double radius) {
        ParticleShapes.clearModels(sl, center, FOG_TAG);
        for (ServerPlayer viewer : sl.players()) if (viewer.position().distanceTo(center) <= radius + 32) FogVeil.lift(viewer);
    }

    static void settled(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.modelOnTurning(sl, STAR.scale(1.6f).lifetime(50).fade(4, 16).seenByWearer().key(0, ModelFx.pose().scale(0.2f).roll(-90)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                caster, above(caster, 1.2), 0, 0, 0);
        SpellFx.closingRing(sl, caster.position(), 20, ChaosMistPathwayFx.PALE, 14, 0);
        Later.run(sl, 14, () -> SpellFx.shockRing(sl, caster.position(), 48, 0xFFFFFFFF, 20, 0));
        play(sl, caster.position(), "settled", 1.8f, 1f);
    }
}
