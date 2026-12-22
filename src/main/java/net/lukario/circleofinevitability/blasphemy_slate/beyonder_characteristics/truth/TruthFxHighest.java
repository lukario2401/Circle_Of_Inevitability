package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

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

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthFx.above;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthFx.chest;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthFx.mist;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthFx.play;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth.TruthFx.shade;

/** The looks and sounds of key 7 of the Truth Pathway and of its full Mythical Form: pale fog, black and white, nothing bright. */
final class TruthFxHighest {

    private static ModelFx ground(String name) { return ModelFx.of("truth/" + name).pivot(8, 0, 8); }

    private static ModelFx floating(String name) { return ModelFx.of("truth/" + name).pivot(8, 8, 8); }

    static final ModelFx DIVIDE = ground("divide").frames(3).seeThrough();
    static final ModelFx SHATTER = floating("sacred_shatter").frames(3).smooth().glow();
    static final ModelFx TABLET = ground("sentence_tablet").frames(2).smooth();
    static final ModelFx GRAY_GAVEL = ModelFx.of("truth/gray_gavel").pivot(8, 8, 24).seeThrough();
    static final ModelFx QUESTION = floating("uncertain_mark").frames(3).smooth().glow();
    static final ModelFx EDDY = ground("chaos_eddy").frames(4).seeThrough().unshaded();
    static final ModelFx GIANT = ground("fog_giant").frames(4).smooth().seeThrough().unshaded().unseenByWearer();
    static final ModelFx STAR = floating("settled_star").seeThrough().glow().unshaded();
    /** The divide is this many blocks from its middle to its edge at scale 1. */
    private static final float DIVIDE_REACH = 1.42f;
    private static final String FOG_TAG = "truth_chaos_fog", GIANT_TAG = "truth_fog_giant";

    private TruthFxHighest() {}

    // =========================
    // Blasphemy
    // =========================

    static void deconstruct(ServerLevel sl, LivingEntity caster, TruthOpposites.Pair pair, double radius, int ticks) {
        ModelFx look = DIVIDE.scale((float) radius / DIVIDE_REACH, 2.2f, (float) radius / DIVIDE_REACH).lifetime(ticks).fade(6, 20);
        ParticleShapes.model(sl, look.key(0, ModelFx.pose().frame(0)).key(26, ModelFx.pose().frame(1)).key(60, ModelFx.pose().frame(2)),
                Spells.groundUnder(caster, sl, caster).add(0, 0.06, 0), caster.getYRot(), 0, 0);
        SpellFx.shockRing(sl, caster.position(), radius, TruthFx.PALE, 24, 0);
        mist(sl, chest(caster), 40, 0.35);
        shade(sl, chest(caster), 40, 0.35);
        play(sl, caster.position(), "deconstruct", 1.4f, 1f);
        play(sl, caster.position(), "whispers", 1f, 1f);
    }

    static void profaned(ServerLevel sl, LivingEntity target, int ticks) {
        float scale = Math.max(1f, target.getBbWidth() * 1.2f);
        ParticleShapes.modelOn(sl, SHATTER.scale(scale).lifetime(34).fade(3, 12).key(0, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(0))
                .key(30, ModelFx.pose().frame(2).up(-0.3f), ModelFx.Ease.OUT), target, above(target, 0.5), target.getYRot() + 180, 0, 0);
        Later.run(sl, 13, () -> {
            shade(sl, chest(target), 30, 0.2);
            SpellFx.shockRing(sl, target.position(), 3, TruthFx.DARK, 10, 0);
        });
        play(sl, target.position(), "profane", 1.2f, 1f);
    }

    // =========================
    // Truth
    // =========================

    static void sentence(ServerLevel sl, LivingEntity writer, int ticks) {
        Vec3 at = writer.position().add(Spells.flatLook(writer).scale(2.2));
        ParticleShapes.model(sl, TABLET.scale(1.6f).lifetime(ticks).fade(8, 20).key(0, ModelFx.pose().up(-1.6f).frame(0))
                .key(16, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(28, ModelFx.pose().frame(1), ModelFx.Ease.IN), at, writer.getYRot() + 180, 0, 0);
        Later.run(sl, 28, () -> {
            SpellFx.shockRing(sl, at, 14, TruthFx.PALE, 16, 0);
            ParticleShapes.burst(sl, TruthFx.INK, at.add(0, 1.2, 0), 30, 0.08, 0.3);
            play(sl, at, "stamp", 1.4f, 0.8f);
        });
        play(sl, at, "truth_written", 1.3f, 1f);
    }

    /** Something was something else: a small mark, never a flood of them. */
    static void counted(ServerLevel sl, LivingEntity one, TruthSentences.Predicate as) {
        if (as == TruthSentences.Predicate.WOUND) ParticleShapes.burst(sl, TruthFx.SPARK, chest(one), 6, 0.04, 0.18);
        else if (as == TruthSentences.Predicate.DEBT) ParticleShapes.burst(sl, TruthFx.COIN, chest(one), 3, 0.05, 0.14);
        else ParticleShapes.burst(sl, TruthFx.INK, chest(one), 4, 0.03, 0.1);
    }

    static void flaws(ServerLevel sl, LivingEntity caster, double radius) {
        SpellFx.shockRing(sl, caster.position(), radius, TruthFx.GRAY, 20, 0);
        play(sl, caster.position(), "flaw", 1.3f, 1f);
    }

    static void flaw(ServerLevel sl, LivingEntity by, LivingEntity one, TruthFlaws.Flaw flaw, int ticks) {
        ModelFx mark = floating("flaw_" + flaw.name().toLowerCase(Locale.ROOT)).glow().scale(0.7f).lifetime(ticks).fade(5, 10)
                .key(0, ModelFx.pose().up(-0.4f).scale(0.3f)).key(8, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOn(sl, mark, one, above(one, 0.85), by.getYRot() + 180, 0, 0);
        shade(sl, chest(one), 8, 0.06);
    }

    static void verdict(ServerLevel sl, LivingEntity caster) {
        SpellFx.shockRing(sl, caster.position(), 12, TruthFx.GRAY, 14, 0);
        play(sl, caster.position(), "gavel", 1.6f, 0.7f);
    }

    static void judged(ServerLevel sl, LivingEntity by, LivingEntity one) {
        float scale = Math.clamp(one.getBbWidth() * 1.6f, 0.9f, 3f);
        ParticleShapes.modelOn(sl, GRAY_GAVEL.scale(scale).lifetime(28).fade(3, 10).key(0, ModelFx.pose().pitch(-80)).key(7, ModelFx.pose().pitch(-92))
                .key(12, ModelFx.pose().pitch(0), ModelFx.Ease.IN), one, above(one, scale * 0.85).add(Spells.flatLook(by).scale(-scale * 1.7)), by.getYRot(), 0, 0);
        Later.run(sl, 12, () -> {
            mist(sl, one.position().add(0, 0.2, 0), 14, 0.2);
            SpellFx.shockRing(sl, one.position(), 2.4, TruthFx.GRAY, 8, 0);
            play(sl, one.position(), "gavel", 0.8f, 1f);
        });
    }

    // =========================
    // Chaos
    // =========================

    static void asked(ServerLevel sl, LivingEntity who, boolean not) {
        ParticleShapes.modelOnTurning(sl, QUESTION.scale(0.9f).lifetime(40).fade(3, 10).seenByWearer().key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(1))
                .key(16, ModelFx.pose().frame(2)).key(24, ModelFx.pose().frame(1)).key(32, ModelFx.pose().frame(not ? 2 : 0)), who, above(who, 0.7), 0, 0, 0);
        play(sl, who.position(), not ? "uncertain" : "coins", 1.2f, not ? 1f : 0.6f);
    }

    static void neverWas(ServerLevel sl, LivingEntity one) {
        mist(sl, chest(one), 14, 0.08);
        play(sl, one.position(), "uncertain", 0.6f, 1.3f);
    }

    static void stoodUp(ServerLevel sl, LivingEntity one) {
        ParticleShapes.model(sl, EDDY.scale(2.5f).lifetime(30).fade(4, 14).key(0, ModelFx.pose().frame(0)).key(30, ModelFx.pose().yaw(140)), one.position().add(0, 0.05, 0), 0, 0, 0);
        mist(sl, chest(one), 50, 0.2);
        shade(sl, chest(one), 12, 0.1);
        play(sl, one.position(), "uncertain", 1.4f, 0.7f);
    }

    static void elsewhere(ServerLevel sl, LivingEntity meant, LivingEntity other) {
        ParticleShapes.line(sl, TruthFx.MIST, chest(meant), chest(other), 1.5);
    }

    /** The body of the Chaos Mist: wide soft banks, faint one by one, thick together. A copy with other colours is another fog. */
    private static final ParticleFx FOG = ParticleFx.of("fx/fog_bank").color(0x70D8D8DE).endColor(0x00B4B4BC).size(2.6f).endSize(4.4f)
            .sizeRandom(0.4f).lifetime(70, 30).gravity(0f).friction(0.98f).spin(0.4f).randomRotation();
    private static final ParticleFx DARK_FOG = FOG.color(0x58303038).endColor(0x00202028).size(1.4f).endSize(2.6f);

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
        SpellFx.shockRing(sl, center, radius, TruthFx.PALE, 40, 0);
        mist(sl, caster.position().add(0, 0.3, 0), 60, 0.6);
        play(sl, center, "chaos_mist", 2f, 1f);
        fogBeat(sl, center, radius);
    }

    /** A second of drifting fog: wide soft banks, a few of them dark. */
    static void fogBeat(ServerLevel sl, Vec3 center, double radius) {
        RandomSource random = sl.getRandom();
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.position().distanceTo(center) > radius + 32) continue;
            for (int i = 0; i < 90; i++) {
                double angle = random.nextDouble() * Math.PI * 2, far = 3 + Math.sqrt(random.nextDouble()) * 20;
                Vec3 at = viewer.position().add(Math.cos(angle) * far, random.nextDouble() * 5 - 0.5, Math.sin(angle) * far);
                if (at.distanceTo(center) > radius) continue;
                ParticleShapes.burst(sl, i % 9 == 0 ? DARK_FOG : FOG, at, 1, 0.01, 0.04);
            }
        }
        if (random.nextInt(4) == 0) play(sl, center, "whispers", 1.6f, 0.8f + random.nextFloat() * 0.3f);
    }

    static void fogEnds(ServerLevel sl, Vec3 center) {
        ParticleShapes.clearModels(sl, center, FOG_TAG);
        mist(sl, center.add(0, 1, 0), 40, 0.4);
    }

    static void settled(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.modelOnTurning(sl, STAR.scale(1.6f).lifetime(50).fade(4, 16).seenByWearer().key(0, ModelFx.pose().scale(0.2f).roll(-90)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                caster, above(caster, 1.2), 0, 0, 0);
        SpellFx.closingRing(sl, caster.position(), 20, TruthFx.PALE, 14, 0);
        Later.run(sl, 14, () -> SpellFx.shockRing(sl, caster.position(), 48, 0xFFFFFFFF, 20, 0));
        play(sl, caster.position(), "settled", 1.8f, 1f);
    }

    // =========================
    // The full Mythical Form
    // =========================

    static void giantBegins(ServerLevel sl, ServerPlayer who, boolean mist) {
        mist(sl, chest(who), 90, 0.5);
        shade(sl, chest(who), 30, 0.4);
        SpellFx.shockRing(sl, who.position(), mist ? 16 : 8, TruthFx.PALE, 16, 0);
        play(sl, who.position(), "fog_form", 1.6f, mist ? 0.7f : 1f);
        giantBeat(sl, who, mist);
    }

    /** Half a second of the great fog, redrawn as it goes. */
    static void giantBeat(ServerLevel sl, ServerPlayer who, boolean mist) {
        int now = who.tickCount / 10;
        float scale = mist ? 5.4f : 2.7f;
        ParticleShapes.modelOn(sl, GIANT.scale(scale).lifetime(16).fade(4, 5).tag(GIANT_TAG).key(0, ModelFx.pose().frame(now % 4)).key(14, ModelFx.pose().yaw(6)),
                who, new Vec3(0, mist ? -2 : -0.8, 0), now * 6f % 360, 0, 0);
        Vec3 middle = chest(who);
        double wide = mist ? 7 : 3.5;
        for (int i = 0; i < (mist ? 12 : 6); i++) {
            double angle = who.getRandom().nextDouble() * Math.PI * 2;
            Vec3 at = middle.add(Math.cos(angle) * wide, who.getRandom().nextDouble() * wide - wide / 3, Math.sin(angle) * wide);
            ParticleShapes.burst(sl, (i % 4 == 0 ? DARK_FOG : FOG).size(mist ? 1.6f : 0.9f).endSize(mist ? 3f : 2f).lifetime(30, 15), at, 1, 0.01, 0.04);
        }
    }

    static void giantEnds(ServerLevel sl, LivingEntity who) {
        ParticleShapes.clearModels(sl, who, GIANT_TAG);
        mist(sl, chest(who), 60, 0.4);
        play(sl, who.position(), "fog_form", 1f, 1.4f);
    }

    static void staredTooLong(ServerLevel sl, LivingEntity who) {
        shade(sl, who.getEyePosition(), 10, 0.05);
        play(sl, who.position(), "whispers", 1f, 1.2f);
    }
}
