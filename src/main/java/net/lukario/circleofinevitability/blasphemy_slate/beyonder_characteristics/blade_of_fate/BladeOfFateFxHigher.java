package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.blade_of_fate.BladeOfFateFx.*;

/**
 * Looks and sounds of keys 5 and 6 of the Blade Of Fate Pathway (False Death, Fatebending, the Mythical Form). The abilities
 * only call these. Colours, particles, lines and the older models are BladeOfFateFx's; the new models are drawn by
 * tools/model_gen/blade_of_fate/models2.py.
 */
public final class BladeOfFateFxHigher {

    // =========================
    // Models (tools/model_gen/blade_of_fate/models2.py)
    // =========================
    /** Those with five frames move in a loop: the last is the first again. */
    private static final int LOOP = 4;
    static final ModelFx SHROUD = looping(ModelFx.of("blade_of_fate/shroud")).glow().seeThrough();
    static final ModelFx CUT_STRAND = looping(shining("cut_strand"));
    static final ModelFx FOLDED = ModelFx.of("blade_of_fate/folded_death").pivot(8, 8, 8).frames(3).smooth().glow().seeThrough();
    static final ModelFx BENT_WRONG = looping(shining("bent_wrong")), BENT_RIGHT = looping(shining("bent_right"));
    static final ModelFx KNOT = ModelFx.of("blade_of_fate/knot").pivot(8, 8, 8).frames(2).smooth().glow();
    static final ModelFx WOUND = shining("wound_threads").pivot(8, -16, 8);
    static final ModelFx SPINDLE = looping(ModelFx.of("blade_of_fate/spindle")).pivot(8, 8, 8).glow().seeThrough();
    static final ModelFx KNIFE = ModelFx.of("blade_of_fate/judge_knife").pivot(8, 2, 8).glow();
    static final ModelFx WEAVER = woman("form_weaver"), GATHERER = woman("form_gatherer"), JUDGE = woman("form_judge");
    static final ModelFx WEAVER_BLURRED = woman("form_weaver_blurred").noAura().seeThrough(), JUDGE_BLURRED = woman("form_judge_blurred").noAura().seeThrough();
    static final ModelFx WEAVERS_LOOM = looping(shining("form_loom")), RISING = looping(shining("form_rise")), CRESCENT = looping(shining("form_halo"));
    static final ModelFx STREAMS = shining("form_streams");

    private static ModelFx looping(ModelFx model) {
        return model.frames(LOOP + 1).smooth();
    }

    /** One of the three: lit like a statue in moonlight, with the faintest light round her edge. */
    private static ModelFx woman(String name) {
        return looping(ModelFx.of("blade_of_fate/" + name)).glow().aura(0x24A8C8F0, 0.035f, 2);
    }

    /** Bits of white cloth. */
    private static final ParticleFx SCRAP = SNIPPET.color(LINEN).endColor(0x00F2F0EA).size(0.2f).endSize(0.14f).lifetime(30, 10).gravity(0.025f).spin(8f);
    /** The judge's edge: black with a white middle, and the silver that follows it. */
    private static final SlashFx BLACK_CUT = SlashFx.arc("slash/smooth").color(0xF0101219).core(0xFF040508).translucent().radius(1.6f).arc(150).width(0.2f).lifetime(12).sweep(2);
    private static final SlashFx SILVER_CUT = SlashFx.arc("slash/smooth").color(0xE0D8E2EE).core(0xFFFFFFFF).translucent().radius(1.66f).arc(150).width(0.07f).lifetime(13).sweep(2);

    static final String DEAD_TAG = "bof_dead", FOLDED_TAG = "bof_folded", BENT_TAG = "bof_bent", TIED_TAG = "bof_tied", FORM_TAG = "bof_form", FORM_GROUND_TAG = "bof_form_ground";

    private BladeOfFateFxHigher() {}

    // =========================
    // Shared pieces
    // =========================

    /** Goes through a looping model's frames there and back for 'ticks', 'round' ticks each way (longer when there is not room for so many keys). */
    private static ModelFx swaying(ModelFx model, int from, int ticks, int round) {
        int step = Math.max(round, ticks / 48 + 1);
        for (int i = 1; from + (i - 1) * step < ticks; i++) model = model.key(from + i * step, ModelFx.pose().frame(i % 2 == 0 ? 0 : LOOP));
        return model;
    }

    /** Where a frame that goes there and back is at this tick, 'round' ticks each way. */
    private static float backAndForth(long time, int round) {
        float at = Math.floorMod(time, 2L * round) / (float) round;
        return LOOP * (at <= 1 ? at : 2 - at);
    }

    /** A pale shape of someone, for a moment. */
    private static ModelFx pale(Entity who, int ticks) {
        return DOUBLE.scale(0.95f * tall(who)).lifetime(ticks);
    }

    // =========================
    // Key 5: False Death
    // =========================

    /** A thread snaps over the one who falls: the body drops, a pale shape of them steps out of it and is gone. */
    static void falseDeath(ServerLevel sl, LivingEntity who, Vec3 body) {
        float yaw = who.getYRot(), k = tall(who);
        Vec3 over = body.add(0, who.getBbHeight() + 0.35, 0);
        ParticleShapes.model(sl, CUT_STRAND.scale(0.8f * k).lifetime(30).fade(1, 14).key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(1).up(0.12f), ModelFx.Ease.OUT)
                .key(30, ModelFx.pose().frame(3).up(-0.25f)), over, yaw + 180, 0, 0);
        ParticleShapes.slash(sl, CUTTING.radius(0.8f), over.add(0, 0.62 * k, 0).subtract(Spells.flatLook(who).scale(0.8)), yaw, 0, 12);
        for (int i = 0; i < 3; i++) {                                                        // it steps out, and leaves itself behind twice
            ParticleShapes.model(sl, pale(who, 26 - i * 4).color(i == 0 ? 0xE0FFFFFF : 0x60FFFFFF).delay(3 + i * 3).fade(3, 16)
                    .key(0, ModelFx.pose().forward(0)).key(24, ModelFx.pose().forward(1.7f * k - i * 0.3f).up(0.05f), ModelFx.Ease.OUT), body, yaw, 0, 0);
        }
        Later.run(sl, 2, () -> {
            ParticleShapes.burst(sl, CUT_SNIPPET, over.add(0, 0.5, 0), 6, 0.03, 0.12);
            ParticleShapes.burst(sl, SNIPPET, over.add(0, 0.4, 0), 6, 0.02, 0.1);
        });
        Later.run(sl, 11, () -> {
            ParticleShapes.model(sl, RIPPLE.scale(3.4f * k).lifetime(18).key(0, ModelFx.pose().scale(0.15f)).key(18, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                    .during(5, 18, ModelFx.pose().alpha(0f)), body.add(0, 0.06, 0), 0, 0, 0);
            ParticleShapes.ring(sl, SCRAP, body.add(0, 0.15, 0), 0.4, 8, 0.05);
        });
        play(sl, body, "body_falls", 1.1f, 1f);
    }

    /** Once a second while the false body lies there: a cut thread sways over it. */
    static void bodyBeat(ServerLevel sl, Entity body) {
        long now = sl.getGameTime();
        int ticks = 23;                                                                       // a little longer than the way to the next one
        ParticleShapes.modelOn(sl, CUT_STRAND.scale(0.62f).lifetime(ticks).key(0, ModelFx.pose().frame(backAndForth(now, 80))).key(ticks, ModelFx.pose().frame(backAndForth(now + ticks, 80))),
                body, new Vec3(0, body.getBbHeight() + 0.3, 0), 0, 0, 0);
        if (now % 3 == 0) ParticleShapes.burst(sl, DROP, body.position().add(0, body.getBbHeight() + 0.55, 0), 1, 0, 0.01);
    }

    /** The false body comes apart into linen and silver threads. */
    static void bodyGone(ServerLevel sl, Vec3 at) {
        ParticleShapes.model(sl, SHROUD.scale(0.8f, 0.42f, 0.8f).lifetime(18).fade(0, 12)       // for a breath the cloth still has its shape
                .key(0, ModelFx.pose().frame(2).up(-0.35f)).key(18, ModelFx.pose().frame(0).up(-0.75f).scale(1.15f), ModelFx.Ease.OUT), at, sl.getRandom().nextFloat() * 360f, 0, 0);
        ParticleShapes.burst(sl, SCRAP, at.add(0, 0.35, 0), 22, 0.05, 0.18);
        ParticleShapes.burst(sl, SNIPPET, at.add(0, 0.35, 0), 16, 0.04, 0.2);
        ParticleShapes.ring(sl, GLINT, at.add(0, 0.2, 0), 0.5, 8, 0.04);
        play(sl, at, "cloth", 1f, 1.25f);
        play(sl, at, "snap", 0.6f, 0.8f);
    }

    /** Their own death is folded up and tied to them with a thread. */
    static void preparedDeath(ServerLevel sl, LivingEntity who, int ticks) {
        ParticleShapes.clearModels(sl, who, FOLDED_TAG);
        float k = tall(who);
        ParticleShapes.modelOnTurning(sl, FOLDED.scale(0.62f * k).lifetime(42).fade(4, 3)        // before the breast: it folds, is tied, and slips to the hip
                .key(0, ModelFx.pose().forward(0.95f * k).yaw(180).frame(0).scale(0.5f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .key(18, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(28, ModelFx.pose().frame(2), ModelFx.Ease.IN)
                .key(42, ModelFx.pose().move(0.05f, -0.45f * k, 0.36f * k).yaw(90).scale(0.35f), ModelFx.Ease.IN_OUT), who, new Vec3(0, 1.25 * k, 0), 0, 0, 0);
        ModelFx worn = FOLDED.scale(0.21f * k).delay(40).lifetime(Math.max(20, ticks - 40)).fade(3, 20).tag(FOLDED_TAG).unseenByWearer()
                .during(0, 0, ModelFx.pose().move(0.05f, 0, 0.36f * k).yaw(90).frame(2));
        int step = Math.max(26, ticks / 44);
        for (int i = 0; i * step < ticks && i < 48; i++) worn = worn.key(i * step, ModelFx.pose().roll(i % 2 == 0 ? 9 : -9), ModelFx.Ease.IN_OUT);     // it swings from its thread
        ParticleShapes.modelOnTurning(sl, worn, who, new Vec3(0, 0.8 * k, 0), 0, 0, 0);
        Later.run(sl, 28, () -> {
            if (!who.isAlive() || who.level() != sl) return;
            Vec3 at = chest(who).add(Spells.flatLook(who).scale(0.9 * k));
            ParticleShapes.burst(sl, GLINT, at, 6, 0.01, 0.06);
            play(sl, at, "knot", 0.8f, 1.25f);
        });
        play(sl, who.position(), "score_written", 0.7f, 0.8f);
    }

    /** The arranged death happens: from where they died to where they stand. */
    static void deathArranged(ServerLevel sl, LivingEntity who, Vec3 died, Vec3 stands) {
        ParticleShapes.clearModels(sl, who, FOLDED_TAG);
        float k = tall(who), yaw = who.getYRot();
        Vec3 breast = died.add(0, 1.15 * k, 0), there = stands.add(0, 1.15 * k, 0);
        ParticleShapes.model(sl, FOLDED.scale(1.1f * k).lifetime(26).fade(0, 12)                 // its thread is cut, it unfolds as large as they are, and falls
                .key(0, ModelFx.pose().frame(2).scale(0.4f)).key(9, ModelFx.pose().frame(0).scale(1.25f), ModelFx.Ease.OUT)
                .key(26, ModelFx.pose().pitch(-80).up(-0.9f * k), ModelFx.Ease.IN), breast, yaw, 0, 0);
        ParticleShapes.slash(sl, CUTTING.radius(1.2f * k), breast.subtract(Spells.flatLook(who).scale(1.0)), yaw, 0, -25);
        ParticleShapes.burst(sl, CUT_SNIPPET, breast, 12, 0.05, 0.2);
        ParticleShapes.burst(sl, SCRAP, breast, 14, 0.05, 0.16);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(20).sweep(8).delay(3), breast, there);
        ParticleShapes.slashBetween(sl, SHINE.lifetime(14).sweep(8).delay(3), breast, there);
        ParticleShapes.model(sl, pale(who, 20).delay(8).fade(2, 14).key(0, ModelFx.pose().scale(1.25f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), stands, yaw, 0, 0);
        Later.run(sl, 9, () -> ParticleShapes.ring(sl, GLINT, stands.add(0, 0.9 * k, 0), 0.6, 10, 0.02));
        play(sl, died, "death_arranged", 1.2f, 1f);
    }

    /** The body sits up: a ring of cold light and torn threads. */
    static void riseAgain(ServerLevel sl, LivingEntity who, Vec3 from, Vec3 body, double radius) {
        float k = tall(who), yaw = who.getYRot();
        Vec3 breast = body.add(0, 1.1 * k, 0);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(14).sweep(5), from.add(0, 1.1 * k, 0), breast);
        ParticleShapes.model(sl, pale(who, 12).fade(0, 10), from, yaw, 0, 0);
        ParticleShapes.model(sl, pale(who, 24).fade(0, 12).key(0, ModelFx.pose().pitch(-88)).key(9, ModelFx.pose().pitch(6), ModelFx.Ease.OUT).key(14, ModelFx.pose().pitch(0)), body.add(0, 0.05, 0), yaw, 0, 0);
        ParticleShapes.model(sl, STREAMS.scale((float) radius * 2).delay(5).lifetime(26).fade(1, 18).spin(5f)      // what ran together there is flung out again
                .key(0, ModelFx.pose().scale(0.12f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), body.add(0, 0.08, 0), yaw, 0, 0);
        ParticleShapes.model(sl, RIPPLE.scale((float) radius * 2.1f).delay(6).lifetime(18).key(0, ModelFx.pose().scale(0.05f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(8, 18, ModelFx.pose().alpha(0f)), body.add(0, 0.12, 0), 0, 0, 0);
        Later.run(sl, 6, () -> {
            SpellFx.shockRing(sl, body, radius, SILVER, 9, 0);
            for (int i = 0; i < 9; i++) {                                                    // torn threads stand up out of the ground
                Vec3 out = Vec3.directionFromRotation(0, i * 40);
                Vec3 foot = body.add(out.scale(0.7 + i % 3 * 0.35));
                ParticleShapes.slashBetween(sl, DRAWN.lifetime(13).sweep(3), foot, foot.add(out.scale(0.35)).add(0, 1.3 + i % 4 * 0.45, 0));
            }
            ParticleShapes.burst(sl, SNIPPET, breast, 18, 0.06, 0.26);
            ParticleShapes.burst(sl, SCRAP, breast, 10, 0.05, 0.2);
        });
        play(sl, body, "rise", 1.5f, 1f);
    }

    /** A white burial cloth settles on the target, and a snapped thread hangs over its head for as long as it lasts. */
    static void declaredDead(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        ParticleShapes.clearModels(sl, target, DEAD_TAG);
        int life = Math.max(40, ticks);
        ModelFx cloth = shroud(target).lifetime(life).fade(4, 12).tag(DEAD_TAG).unseenByWearer()
                .key(0, ModelFx.pose().frame(0).up(0.7f)).key(8, ModelFx.pose().frame(1).up(0.1f), ModelFx.Ease.IN).key(14, ModelFx.pose().frame(2).up(0)).key(20, ModelFx.pose().frame(3), ModelFx.Ease.OUT)
                .during(30, 60, ModelFx.pose().alpha(0.62f));
        int step = Math.max(26, life / 46);
        for (int i = 1; 20 + i * step < life; i++) cloth = cloth.key(20 + i * step, ModelFx.pose().frame(i % 2 == 0 ? 3 : 4), ModelFx.Ease.IN_OUT);      // as if something still breathed
        ParticleShapes.modelOnTurning(sl, cloth, target, Vec3.ZERO, 0, 0, 0);
        Vec3 over = overhead(target, 0.3);
        ParticleShapes.modelOn(sl, swaying(CUT_STRAND.scale(0.66f).lifetime(life).fade(4, 10).tag(DEAD_TAG).key(0, ModelFx.pose().frame(0)), 0, life, 70), target, over, 0, 0, 0);
        ParticleShapes.slash(sl, CUTTING.radius(0.7f), target.position().add(over).add(0, 0.55, 0).subtract(Spells.flatLook(caster).scale(0.7)), caster.getYRot(), 0, 10);
        ParticleShapes.burst(sl, CUT_SNIPPET, target.position().add(over).add(0, 0.55, 0), 7, 0.03, 0.12);
        Later.run(sl, 19, () -> {
            if (target.isAlive()) ParticleShapes.ring(sl, SCRAP, target.position().add(0, 0.2, 0), 0.6 * wide(target), 8, 0.03);
        });
        play(sl, target.position(), "snap", 0.8f, 0.7f);
        play(sl, target.position(), "cloth", 1.3f, 0.85f);
    }

    /** The cloth cut to a creature's size. */
    private static ModelFx shroud(LivingEntity target) {
        float w = Mth.clamp(target.getBbWidth() / 0.62f, 0.55f, 6f) * 0.95f;
        return SHROUD.scale(w, Mth.clamp(target.getBbHeight() / 1.95f, 0.25f, 5f), w);
    }

    static void declaredOver(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, DEAD_TAG);
        ParticleShapes.modelOnTurning(sl, shroud(target).color(0xA0FFFFFF).lifetime(16).fade(0, 13).unseenByWearer()       // it slides off upward and is gone
                .key(0, ModelFx.pose().frame(3)).key(16, ModelFx.pose().frame(1).up(0.9f), ModelFx.Ease.IN), target, Vec3.ZERO, 0, 0, 0);
        ParticleShapes.burst(sl, SCRAP, chest(target), 8, 0.03, 0.1);
        play(sl, target.position(), "cloth", 0.7f, 1.4f);
    }

    // =========================
    // Key 6: Fatebending
    // =========================

    /** The threads round the target bend: crooked and red-tipped when all goes wrong, smooth and bright when all goes right. */
    static void bendFate(ServerLevel sl, LivingEntity caster, LivingEntity target, boolean wrong, int ticks) {
        ParticleShapes.clearModels(sl, target, BENT_TAG);
        float w = 0.92f * wide(target), h = target.getBbHeight() / 1.85f;
        ModelFx threads = (wrong ? BENT_WRONG : BENT_RIGHT).scale(w, h, w).lifetime(ticks).fade(2, 14).spin(wrong ? -0.35f : 1.1f).tag(BENT_TAG).unseenByWearer()
                .during(0, 12, ModelFx.pose().scale(1f), wrong ? ModelFx.Ease.OUT_BACK : ModelFx.Ease.OUT).during(0, 0, ModelFx.pose().scale(wrong ? 1.7f : 0.3f));
        ParticleShapes.modelOn(sl, swaying(threads, 0, ticks, wrong ? 26 : 60), target, Vec3.ZERO, caster.getYRot(), 0, 0);
        if (caster != target) BladeOfFateFx.thread(sl, caster, target, SILVER, 22);
        if (wrong) {
            ParticleShapes.modelOn(sl, TWITCH.scale(0.7f * tall(target)).lifetime(18).fade(1, 7).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(1), ModelFx.Ease.OUT)
                    .key(7, ModelFx.pose().frame(2)).key(11, ModelFx.pose().frame(1).roll(20)), target, chest(target).subtract(target.position()), caster.getYRot() + 180, 0, 0);
            ParticleShapes.burst(sl, CUT_SNIPPET, chest(target), 8, 0.04, 0.16);
        } else {
            ParticleShapes.modelOn(sl, DROP_RING.scale(w).lifetime(26).fade(3, 12).spin(3f).key(0, ModelFx.pose().up(0.2f)).key(26, ModelFx.pose().up(target.getBbHeight() + 0.3f), ModelFx.Ease.IN_OUT),
                    target, Vec3.ZERO, 0, 0, 0);
            ParticleShapes.ring(sl, GLINT, chest(target), 0.6 * wide(target), 10, 0.02);
        }
        play(sl, target.position(), wrong ? "bend_wrong" : "bend_right", 1.2f, 1f);
    }

    /** Every 10 ticks while it lasts: light, short-lived. */
    static void bentBeat(ServerLevel sl, LivingEntity target, boolean wrong) {
        Vec3 at = target.position().add(SpellFx.jitter(target.getBbWidth() * 0.7)).add(0, target.getBbHeight() * (0.3 + sl.getRandom().nextFloat() * 0.7), 0);
        ParticleShapes.burst(sl, !wrong ? GLINT : sl.getRandom().nextBoolean() ? CUT_SNIPPET : SNIPPET, at, 1, 0.01, 0.04);
    }

    static void bentOver(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, BENT_TAG);
        ParticleShapes.burst(sl, SNIPPET, chest(target), 10, 0.03, 0.12);
        play(sl, target.position(), "thread", 0.6f, 0.7f);
    }

    /** Something went wrong (or right) just now: a small flick of a thread at the place. */
    static void bentMoment(ServerLevel sl, Vec3 at, boolean wrong) {
        ModelFx flick = TWITCH.scale(0.34f).lifetime(12).fade(1, 6).key(0, ModelFx.pose().frame(0)).key(2, ModelFx.pose().frame(1), ModelFx.Ease.OUT);
        flick = wrong ? flick.key(5, ModelFx.pose().frame(2).roll(35)).key(12, ModelFx.pose().roll(80).up(-0.25f), ModelFx.Ease.IN)
                : flick.key(6, ModelFx.pose().frame(0)).key(12, ModelFx.pose().up(0.3f));
        ParticleShapes.model(sl, flick, at, sl.getRandom().nextFloat() * 360f, 0, wrong ? 25 : 0);
        ParticleShapes.burst(sl, wrong ? CUT_SNIPPET : GLINT, at, wrong ? 4 : 5, 0.02, 0.09);
        play(sl, at, "pluck", 0.45f, wrong ? 0.6f : 1.5f);
    }

    /** Knots close between them all; the threads between them stay for 'ticks'. */
    static void tieFates(ServerLevel sl, LivingEntity caster, Collection<LivingEntity> tied, int ticks) {
        List<LivingEntity> all = new ArrayList<>(tied);
        if (all.size() == 1 && all.get(0) != caster) all.add(caster);
        SlashFx line = THREAD.width(0.075f);
        for (int i = 0; i < all.size(); i++) {
            LivingEntity one = all.get(i);
            if (all.size() > 1 && (all.size() > 2 || i == 0)) {                                 // each to the next, and the last to the first
                LivingEntity next = all.get((i + 1) % all.size());
                SpellFx.tether(sl, line, () -> one.isAlive() && one.level() == sl ? chest(one) : null, () -> next.isAlive() && next.level() == sl ? chest(next) : null, ticks);
                ParticleShapes.slashBetween(sl, SHINE.width(0.3f), chest(one), chest(next));
            }
            ParticleShapes.clearModels(sl, one, TIED_TAG);
            float k = tall(one);
            ParticleShapes.modelOnTurning(sl, KNOT.scale(0.36f * k).lifetime(ticks).fade(2, 10).tag(TIED_TAG).unseenByWearer()              // a knot before the breast of each
                    .key(0, ModelFx.pose().forward(one.getBbWidth() * 0.5f + 0.5f).frame(0).scale(2f)).key(12, ModelFx.pose().forward(one.getBbWidth() * 0.5f + 0.02f).frame(1).scale(1f), ModelFx.Ease.IN),
                    one, new Vec3(0, one.getBbHeight() * 0.64, 0), 0, 0, 0);
            Later.run(sl, 12, () -> {
                if (one.isAlive()) ParticleShapes.burst(sl, GLINT, chest(one), 5, 0.02, 0.09);
            });
            if (i < 3) play(sl, one.position(), "knot", 1f, 0.95f + 0.08f * i);
        }
    }

    /** What one suffered runs along the threads to another. */
    static void passedOn(ServerLevel sl, LivingEntity from, LivingEntity to) {
        Vec3 a = chest(from), b = chest(to);
        ParticleShapes.slashBetween(sl, SHINE.color(0xB0D86A76).width(0.26f), a, b);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(9).sweep(4), a, b);
        Later.run(sl, 4, () -> {
            ParticleShapes.slash(sl, CUTTING.radius(0.7f * wide(to)).lifetime(7), chest(to).subtract(Spells.flatLook(to).scale(0.5)), to.getYRot(), 0, sl.getRandom().nextFloat() * 120 - 60);
            ParticleShapes.burst(sl, CUT_SNIPPET, chest(to), 4, 0.03, 0.12);
        });
        play(sl, b, "pluck", 0.6f, 0.7f);
    }

    /** How much of the way is drawn at each end when the meeting is a long way off. */
    private static final double MEETING_SHOWN = 20;

    /** Two threads wind into one, and the traveller is pulled along it: from, to. */
    static void meeting(ServerLevel sl, LivingEntity traveller, Vec3 from, Vec3 to) {
        float k = tall(traveller), yaw = Spells.yawOf(to.subtract(from));
        Vec3 up = new Vec3(0, traveller.getBbHeight() * 0.6, 0), a = from.add(up), b = to.add(up), way = b.subtract(a);
        double length = way.length();
        if (length > 0.6) {
            Vec3 dir = way.scale(1 / length);
            if (length <= MEETING_SHOWN * 2) wound(sl, a, dir, length, 0);
            else {
                wound(sl, a, dir, MEETING_SHOWN, 0);
                wound(sl, b.subtract(dir.scale(MEETING_SHOWN)), dir, MEETING_SHOWN, 3);
            }
            ParticleShapes.slashBetween(sl, SHINE.width(0.4f).lifetime(12).sweep(7), a, a.add(dir.scale(Math.min(length, MEETING_SHOWN * 2))));
        }
        for (int i = 0; i < 3; i++) {                                                        // drawn out of where they stood...
            ParticleShapes.model(sl, pale(traveller, 13).color(0xA0FFFFFF).delay(i * 2).fade(0, 10).key(13, ModelFx.pose().forward(1.8f).scale(0.75f), ModelFx.Ease.IN), from, yaw, 0, 0);
        }
        ParticleShapes.model(sl, pale(traveller, 18).delay(2).fade(2, 12).key(0, ModelFx.pose().forward(-1.6f).scale(0.8f)).key(8, ModelFx.pose().forward(0).scale(1f), ModelFx.Ease.OUT), to, yaw, 0, 0);
        SpellFx.closingRing(sl, from, 2.2 * k, RIVER, 10, 0);
        SpellFx.shockRing(sl, to, 2.6 * k, SILVER, 11, 4);                                      // ...into where they were meant to
        ParticleShapes.burst(sl, SNIPPET, a, 10, 0.03, 0.12);
        Later.run(sl, 5, () -> ParticleShapes.burst(sl, GLINT, b, 14, 0.04, 0.16));
        play(sl, to, "meeting", 1.2f, 1f);
        if (length > 12) play(sl, from, "meeting", 0.8f, 1f);
    }

    private static void wound(ServerLevel sl, Vec3 from, Vec3 dir, double length, int delay) {
        ParticleShapes.modelAlong(sl, WOUND.scale(1.1f, (float) length / 3f, 1.1f).delay(delay).lifetime(26).fade(2, 15).spin(14f)
                .during(0, 10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), from, dir);
    }

    // =========================
    // The Mythical Form: three women in white, side by side
    // =========================

    /** One round of their movement, and how often they are drawn anew: half a round, so each new drawing begins where the last one is. */
    private static final int ROUND = 100, DRAWN_FOR = ROUND / 2;
    /** Blocks between one and the next, and between the two of Sequence 3 (half of it), at scale 1. */
    private static final float APART = 0.8f, APART_TWO = 0.44f;
    /** How tall they are at Sequence 0. */
    private static final float TOWERING = 1.6f;

    /** Since when a form is shown, when it was drawn last, how many times, and for which Sequence. */
    private record Shown(long since, long drawn, int times, int sequence) {}

    private static final Map<UUID, Shown> FORMS = new HashMap<>();
    /** When what flowed to the gatherer was last shown, so a storm of blows does not cover her. */
    private static final Map<UUID, Long> GATHERED = new HashMap<>();

    private enum Sister { WEAVER, GATHERER, JUDGE }

    private static float size(int sequence) {
        return sequence <= 0 ? TOWERING : 1f;
    }

    /** Blocks to their right: seen from before them the weaver is the left one, the judge the right one. */
    private static float side(Sister sister, int sequence) {
        if (sequence >= 4) return 0;
        if (sequence == 3) return sister == Sister.WEAVER ? APART_TWO : -APART_TWO;
        return (sister == Sister.WEAVER ? APART : sister == Sister.JUDGE ? -APART : 0) * size(sequence);
    }

    /** A place on one of the three: up and ahead in blocks at scale 1. */
    private static Vec3 on(LivingEntity who, Sister sister, int sequence, double up, double ahead) {
        Vec3 look = Vec3.directionFromRotation(0, who.yBodyRot), right = new Vec3(-look.z, 0, look.x);
        return who.position().add(right.scale(side(sister, sequence))).add(look.scale(ahead * size(sequence))).add(0, up * size(sequence), 0);
    }

    private static int shownSequence(LivingEntity who) {
        Shown shown = FORMS.get(who.getUUID());
        return shown == null ? 4 : shown.sequence;
    }

    /**
     * How the form looks at each Sequence: 4 the eyeless weaver alone, blurred, half made of threads; 3 the armless
     * gatherer beside her; 2 all three, the headless judge with her silver-black knife blurred; 1 the judge clear;
     * 0 all clear and towering (1.6 times as tall). The player's own body is hidden (status/HiddenBody).
     */
    static void formBegins(ServerLevel sl, LivingEntity who, int sequence) {
        float k = size(sequence), wide = sequence >= 4 ? 1f : 1.7f;
        Vec3 feet = who.position();
        clearForm(sl, who);
        ParticleShapes.model(sl, pale(who, 18).fade(0, 16).key(18, ModelFx.pose().scale(1.12f).up(0.15f), ModelFx.Ease.OUT), feet, who.yBodyRot, 0, 0);       // what they were is let go
        for (int i = 0; i < 14; i++) {                                                       // threads run up out of the ground where the three will stand
            Vec3 out = Vec3.directionFromRotation(0, i * 25.7f).scale((0.55 + i % 3 * 0.3) * k * wide);
            Vec3 foot = feet.add(out);
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(16).sweep(6).delay(i % 5), foot, foot.add(out.scale(-0.45)).add(0, (1.7 + i % 4 * 0.3) * k, 0));
        }
        ParticleShapes.model(sl, RIPPLE.scale(9f * k).lifetime(30).key(0, ModelFx.pose().scale(0.05f)).key(30, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(10, 30, ModelFx.pose().alpha(0f)), feet.add(0, 0.07, 0), 0, 0, 0);
        ParticleShapes.burst(sl, SNIPPET, chest(who), 18, 0.05, 0.2);
        ParticleShapes.ring(sl, DROP, feet.add(0, 0.2, 0), 1.2 * k, 16, 0.04);
        long now = sl.getGameTime();
        FORMS.put(who.getUUID(), new Shown(now, now, 0, sequence));
        drawForm(sl, who, sequence, 0, 0, true);
        play(sl, feet, "form", 1.6f, sequence <= 0 ? 0.88f : 1f);
    }

    /** Every 10 ticks: keeps the models on them (they glide, sway, weave and turn with the body), the loom's threads, the river at their feet. */
    static void formBeat(ServerLevel sl, LivingEntity who, int sequence) {
        long now = sl.getGameTime();
        Shown shown = FORMS.get(who.getUUID());
        boolean first = shown == null || shown.sequence != sequence || now < shown.drawn || now - shown.drawn > DRAWN_FOR + 20;
        if (first) {                                                                          // (never seen here, or they grew)
            clearForm(sl, who);
            FORMS.put(who.getUUID(), new Shown(now, now, 0, sequence));
            drawForm(sl, who, sequence, 0, 0, true);
        } else if (now - shown.drawn >= DRAWN_FOR - 2) {
            int times = shown.times + 1;
            FORMS.put(who.getUUID(), new Shown(shown.since, now, times, sequence));
            drawForm(sl, who, sequence, times, now - shown.since, false);
            if (times % 3 == 1) play(sl, who.position(), "loom", 0.35f, SpellFx.wobble(0.95f));
        }
        if (sl.getRandom().nextInt(3) == 0) ParticleShapes.burst(sl, GLINT, on(who, Sister.WEAVER, sequence, 0.7 + sl.getRandom().nextFloat() * 0.5, 0.55), 1, 0.01, 0.03);
        if (sequence > 3 || !who.onGround()) return;
        Vec3 hem = on(who, Sister.GATHERER, sequence, 0.05, 0);                                  // light runs in along the ground to the one who gathers
        for (int i = 0; i < 2; i++) {
            Vec3 out = Vec3.directionFromRotation(0, sl.getRandom().nextFloat() * 360f);
            ParticleShapes.slashBetween(sl, SHINE.width(0.12f).lifetime(14).sweep(8).delay(i * 5), hem.add(out.scale(3.2 * size(sequence))), hem.add(out.scale(0.5 * size(sequence))));
        }
    }

    /**
     * Draws all of it for the next half round. The old drawing goes two ticks after the new one stands in the same place, so nothing blinks; what is see-through
     * fades over into the next instead. times = how many drawings there were before; age = ticks since the first.
     */
    private static void drawForm(ServerLevel sl, LivingEntity who, int sequence, int times, long age, boolean first) {
        String tag = FORM_TAG + times % 2;
        int half = times % 2 * (LOOP / 2);
        if (sequence >= 4) {
            woman(sl, who, WEAVER_BLURRED, Sister.WEAVER, sequence, tag, half, first, 0);
            woman(sl, who, WEAVER_BLURRED.color(0x48FFFFFF), Sister.WEAVER, sequence, tag, half, first, times % 2 == 0 ? 0.09f : -0.09f);           // and beside herself
        } else {
            woman(sl, who, WEAVER, Sister.WEAVER, sequence, tag, half, first, 0);
            woman(sl, who, GATHERER, Sister.GATHERER, sequence, tag, half, first, 0);
        }
        if (sequence == 2) {
            woman(sl, who, JUDGE_BLURRED, Sister.JUDGE, sequence, tag, half, first, 0);
            woman(sl, who, JUDGE_BLURRED.color(0x48FFFFFF), Sister.JUDGE, sequence, tag, half, first, times % 2 == 0 ? 0.09f : -0.09f);
        }
        if (sequence <= 1) woman(sl, who, JUDGE, Sister.JUDGE, sequence, tag, half, first, 0);
        light(sl, who, WEAVERS_LOOM, side(Sister.WEAVER, sequence), sequence, half, first);
        if (sequence <= 2) light(sl, who, RISING.unseenByWearer(), side(Sister.JUDGE, sequence), sequence, half, first);
        if (sequence <= 0) light(sl, who, CRESCENT, 0, sequence, half, first);

        float across = (sequence >= 4 ? 2.6f : sequence == 3 ? 3.6f : 4.6f) * size(sequence), turned = -age * 1.1f % 360f;
        ModelFx streams = STREAMS.scale(across).color(sequence >= 4 ? 0xA0FFFFFF : 0xF0FFFFFF).spin(-1.1f), pool = RIVER_POOL.scale(across * 0.9f).color(0xC0FFFFFF).spin(-0.3f);
        ground(sl, who, streams, turned, 0.06, first);
        if (sequence <= 3 && who.onGround()) ground(sl, who, pool, -age * 0.3f % 360f, 0.03, first);
        if (first) return;
        String old = FORM_TAG + (times + 1) % 2;
        Later.run(sl, 2, () -> {
            Shown shown = FORMS.get(who.getUUID());
            if (shown != null && shown.times == times) ParticleShapes.clearModels(sl, who, old);
        });
    }

    /** One of the three. astray = how far a blurred one drifts out of herself during the half round. */
    private static void woman(ServerLevel sl, LivingEntity who, ModelFx model, Sister sister, int sequence, String tag, int half, boolean first, float astray) {
        float k = size(sequence), right = side(sister, sequence);
        ModelFx her = model.scale(k).lifetime(DRAWN_FOR + 14).fade(first ? 16 + sister.ordinal() * 5 : 0, 6).tag(tag).shownWhileHidden().unseenByWearer()
                .during(0, 0, ModelFx.pose().right(right).frame(half)).key(DRAWN_FOR, ModelFx.pose().frame(half + LOOP / 2f));
        if (astray != 0) her = her.during(0, DRAWN_FOR / 2, ModelFx.pose().right(right + astray), ModelFx.Ease.IN_OUT).during(DRAWN_FOR / 2, DRAWN_FOR, ModelFx.pose().right(right), ModelFx.Ease.IN_OUT);
        if (first) her = her.during(0, 0, ModelFx.pose().up(-0.35f * k)).during(0, 24, ModelFx.pose().up(0), ModelFx.Ease.OUT);          // one after another they come up out of the river
        ParticleShapes.modelOnTurning(sl, her, who, Vec3.ZERO, 0, 0, 0);
    }

    /** What is made of light goes over into its next drawing. */
    private static void light(ServerLevel sl, LivingEntity who, ModelFx model, float right, int sequence, int half, boolean first) {
        ParticleShapes.modelOnTurning(sl, model.scale(size(sequence)).lifetime(DRAWN_FOR + 5).fade(first ? 26 : 4, 5).tag(FORM_GROUND_TAG).shownWhileHidden()
                .during(0, 0, ModelFx.pose().right(right).frame(half)).key(DRAWN_FOR, ModelFx.pose().frame(half + LOOP / 2f)), who, Vec3.ZERO, 0, 0, 0);
    }

    private static void ground(ServerLevel sl, LivingEntity who, ModelFx model, float yaw, double up, boolean first) {
        ParticleShapes.modelOn(sl, model.lifetime(DRAWN_FOR + 12).fade(first ? 24 : 12, 12).tag(FORM_GROUND_TAG).shownWhileHidden(), who, new Vec3(0, up, 0), yaw, 0, 0);
    }

    private static void clearForm(ServerLevel sl, LivingEntity who) {
        for (String tag : List.of(FORM_TAG + 0, FORM_TAG + 1, FORM_GROUND_TAG)) ParticleShapes.clearModels(sl, who, tag);
    }

    static void formEnds(ServerLevel sl, LivingEntity who) {
        Shown shown = FORMS.remove(who.getUUID());
        GATHERED.remove(who.getUUID());
        clearForm(sl, who);
        if (shown == null || who.level() != sl) return;
        int sequence = shown.sequence;
        float yaw = who.yBodyRot;
        Vec3 feet = who.position();
        for (Sister sister : Sister.values()) {                                               // they stay where they stood, and go up in threads
            if (sister == Sister.GATHERER && sequence > 3 || sister == Sister.JUDGE && sequence > 2) continue;
            ModelFx her = switch (sister) {
                case WEAVER -> WEAVER_BLURRED;
                case GATHERER -> GATHERER.noAura().seeThrough();
                case JUDGE -> JUDGE_BLURRED;
            };
            ParticleShapes.model(sl, her.scale(size(sequence)).lifetime(22).fade(0, 20).during(0, 0, ModelFx.pose().right(side(sister, sequence)))
                    .key(22, ModelFx.pose().up(0.55f).frame(1), ModelFx.Ease.IN), feet, yaw, 0, 0);
            ParticleShapes.burst(sl, SNIPPET, on(who, sister, sequence, 1.0, 0), 12, 0.04, 0.16);
            ParticleShapes.burst(sl, SCRAP, on(who, sister, sequence, 0.6, 0), 6, 0.03, 0.12);
        }
        ParticleShapes.model(sl, RIPPLE.scale(5f * size(sequence)).lifetime(20).key(0, ModelFx.pose().scale(1f)).key(20, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), feet.add(0, 0.07, 0), 0, 0, 0);
        play(sl, feet, "form_ends", 1.2f, 1f);
    }

    /** The weaver takes a thread from someone near. */
    static void woven(ServerLevel sl, LivingEntity who, LivingEntity from) {
        Vec3 frame = on(who, Sister.WEAVER, shownSequence(who), 0.95, 0.5), way = frame.subtract(chest(from));
        double length = way.length();
        if (length < 0.1) return;
        int ticks = Mth.clamp((int) (7 + length * 0.5), 8, 16);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(ticks + 5).sweep(4), chest(from), frame);
        ParticleShapes.modelAlong(sl, BEAD.scale(0.24f).lifetime(ticks).fade(1, 2).key(0, ModelFx.pose().up(0)).key(ticks, ModelFx.pose().up((float) length), ModelFx.Ease.IN), chest(from), way);
        Later.run(sl, ticks, () -> ParticleShapes.burst(sl, GLINT, frame, 4, 0.01, 0.05));
        play(sl, frame, "loom", 0.7f, SpellFx.wobble(1f));
    }

    /** What flowed near is gathered into them (a heal). */
    static void flowGathered(ServerLevel sl, LivingEntity who, Vec3 from) {
        long now = sl.getGameTime();
        Long last = GATHERED.get(who.getUUID());
        if (last != null && now - last < 5 && now >= last) return;
        GATHERED.put(who.getUUID(), now);
        int sequence = shownSequence(who);
        Vec3 hem = on(who, Sister.GATHERER, sequence, 0.12, 0), fallen = new Vec3(from.x, Math.min(from.y, hem.y + 0.1), from.z);
        SlashFx water = SHINE.color(0xB08FB4D8).core(0xD0E6F2FF).width(0.3f);
        ParticleShapes.slashBetween(sl, water.lifetime(8).sweep(3), from, fallen);                    // it runs down, then along the ground to her
        ParticleShapes.slashBetween(sl, water.lifetime(14).sweep(7).delay(2), fallen, hem);
        ParticleShapes.burst(sl, DROP, from, 4, 0.02, 0.08);
        Later.run(sl, 8, () -> {
            float k = size(sequence);
            ParticleShapes.model(sl, RIPPLE.scale(2.6f * k).lifetime(14).key(0, ModelFx.pose().scale(1f)).key(14, ModelFx.pose().scale(0.2f), ModelFx.Ease.IN), hem, 0, 0, 0);
            ParticleShapes.ring(sl, DROP, hem, 0.5 * k, 6, -0.02);
        });
        play(sl, hem, "ripple", 0.3f, SpellFx.wobble(1.3f));
    }

    /** The judge's knife goes over the victim: a thin black and silver cut. */
    static void judged(ServerLevel sl, LivingEntity who, LivingEntity victim) {
        float k = Mth.clamp(tall(victim), 0.8f, 3f), yaw = who.getYRot();
        Vec3 middle = chest(victim).subtract(victim.position());
        ParticleShapes.modelOn(sl, KNIFE.scale(0.85f * k).lifetime(16).fade(2, 7)                       // it hangs over the head and falls through
                .key(0, ModelFx.pose().up(1.5f * k).forward(-0.7f * k).pitch(-35).spin(90)).key(3, ModelFx.pose().pitch(-60), ModelFx.Ease.OUT)
                .key(7, ModelFx.pose().pitch(125).up(0.55f * k), ModelFx.Ease.IN).key(16, ModelFx.pose().pitch(150)), victim, middle, yaw, 0, 0);
        Later.run(sl, 5, () -> {
            if (victim.level() != sl) return;
            Vec3 at = chest(victim), before = at.subtract(Spells.flatLook(who).scale(1.35 * k));
            float roll = sl.getRandom().nextBoolean() ? 80 : -80;
            ParticleShapes.slash(sl, BLACK_CUT.radius(1.6f * k).width(0.2f * k), before, yaw, 0, roll);
            ParticleShapes.slash(sl, SILVER_CUT.radius(1.66f * k), before, yaw, 0, roll);
            ParticleShapes.burst(sl, CUT_SNIPPET, at, 6, 0.05, 0.2);
            ParticleShapes.burst(sl, SNIPPET, at, 8, 0.05, 0.22);
        });
        play(sl, victim.position(), "judge_cut", 1f, SpellFx.wobble(1f));
    }

    // =========================
    // Destiny Thread
    // =========================

    static void destinySpun(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        float k = tall(caster);
        ParticleShapes.modelOnTurning(sl, swaying(SPINDLE.scale(0.5f * k).lifetime(48).fade(3, 3).key(0, ModelFx.pose().forward(0.85f * k).frame(0).scale(0.4f)), 0, 48, 40)
                        .during(0, 6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(4, 38, ModelFx.pose().spin(1440), ModelFx.Ease.IN_OUT)
                        .during(38, 48, ModelFx.pose().move(0.45f * k, -0.35f * k, 0.3f * k).scale(0.3f), ModelFx.Ease.IN),
                caster, new Vec3(0, 1.3 * k, 0), 0, 0, 0);
        SpellFx.tether(sl, THREAD, () -> target.isAlive() && target.level() == sl ? chest(target) : null,
                () -> caster.isAlive() ? caster.position().add(0, 1.3 * k, 0).add(Spells.flatLook(caster).scale(0.85 * k)) : null, 36);
        Later.times(sl, 4, 7, 5, i -> {
            if (!target.isAlive() || !caster.isAlive() || caster.level() != sl) return;
            ParticleShapes.slashBetween(sl, SHINE, chest(target), caster.position().add(0, 1.3 * k, 0).add(Spells.flatLook(caster).scale(0.85 * k)));
        });
        ParticleShapes.modelOn(sl, DROP_RING.scale(0.7f * wide(target)).lifetime(38).fade(3, 10).spin(9f).key(0, ModelFx.pose().scale(1.5f))
                .key(38, ModelFx.pose().scale(0.6f).up(0.4f), ModelFx.Ease.IN), target, new Vec3(0, target.getBbHeight() * 0.6, 0), 0, 0, 0);           // it is unwound
        Later.run(sl, 38, () -> ParticleShapes.burst(sl, GLINT, hand(caster), 8, 0.02, 0.08));
        play(sl, caster.position(), "destiny", 1f, 1f);
    }

    static void destinySnapped(ServerPlayer holder) {
        Vec3 at = hand(holder);
        for (int i = 0; i < 9; i++) ParticleShapes.spawnFor(holder, i % 3 == 0 ? CUT_SNIPPET : SNIPPET, at.add(SpellFx.jitter(0.18)), SpellFx.jitter(0.05));
        ParticleShapes.modelOnFor(holder, CUT_STRAND.scale(0.3f).lifetime(34).fade(2, 14).key(0, ModelFx.pose().frame(0)).key(34, ModelFx.pose().frame(3).up(-0.12f)),
                holder, at.subtract(holder.position()).add(Spells.flatLook(holder).scale(0.35)), holder.getYRot() + 180, 0, 0);
        playFor(holder, at, "snap", 0.9f, 0.7f);
        playFor(holder, at, "form_ends", 0.35f, 1.2f);
    }

    /** What these looks remember of someone, forgotten. Safe to call at any time (BladeOfFateFx.forget does). */
    static void forget(UUID id) {
        FORMS.remove(id);
        GATHERED.remove(id);
    }
}
