package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * The True Name, Listen to Him, the Voice of the Heart and Think of Me (EverlastingFxHighest). A black mouth opens slowly before a face and
 * says symbols nobody can read; where they go through somebody the picture itself tears, and for a moment they are only strips of it. An ear
 * of writing bends down over whoever listens. A heart of ink beats so that everybody hears it, and small ones answer on their chests. The
 * models: tools/model_gen/everlasting/hearts.py.
 */
final class EverlastingFxHearts {

    private EverlastingFxHearts() {}

    private static final ModelFx MOUTH_BLACK = middle("highest/name_mouth").frames(5).smooth(), TEAR_OPEN = solid("highest/name_tear").unshaded().frames(4),
            PERSON = solid("highest/torn_person").unshaded().frames(4), BEAST = solid("highest/torn_beast").unshaded().frames(4), EAR = solid("highest/ear_vast").pivot(8, 20, 8),
            HEART = middle("highest/heart_voice").frames(4).smooth(), CHEST_DOOR = solid("highest/heart_door").unshaded().frames(4).smooth();
    private static final ModelFx[] SIGNS = {middle("highest/name_sign_0").unshaded(), middle("highest/name_sign_1").unshaded(), middle("highest/name_sign_2").unshaded(), middle("highest/name_sign_3").unshaded()};

    /** The sound of the breath before the name is this long, and stops with it (ticks). */
    private static final int BREATH = 30;
    private static final double SEEN = 96;
    private static final String MOUTH_TAG = "ev_name_mouth", EAR_TAG = "ev_ear_", HEART_TAG = "ev_heart_";

    // =========================
    // The True Name
    // =========================

    static void trueNameGathers(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        float size = signSize(caster), k = tall(caster);
        double below = caster.getBbHeight() - caster.getEyeHeight() + 0.1 * k;
        ParticleShapes.modelOnHead(sl, MOUTH_BLACK.tag(MOUTH_TAG).scale(0.78f * size).lifetime(ticks + 16).fade(2, 4)
                .key(0, ModelFx.pose().forward(0.42f * k).scale(0.15f).frame(0)).key(6, ModelFx.pose().forward(0.62f * k).scale(0.8f).frame(0.15f), ModelFx.Ease.OUT)
                .key(ticks - 3, ModelFx.pose().forward(0.74f * k).scale(1f).frame(2.8f), ModelFx.Ease.IN_OUT).key(ticks, ModelFx.pose().scale(1.15f).frame(4), ModelFx.Ease.OUT).key(ticks + 9, ModelFx.pose().frame(3.4f))
                .key(ticks + 13, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.IN).key(ticks + 16, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN), caster, -below, 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, RING_SCRIPT.firstPersonOnly().color(tint(150, LILAC)).lifetime(ticks + 4).fade(6, 4).key(0, ModelFx.pose().forward(1.7f).scale(3.4f).roll(0))
                .key(ticks, ModelFx.pose().scale(1.5f).roll(140), ModelFx.Ease.IN_OUT).key(ticks + 4, ModelFx.pose().scale(4f)), caster, new Vec3(0, caster.getEyeHeight(), 0), 0, 0, 0);
        Later.run(sl, ticks - BREATH, () -> play(sl, caster.position(), "name_gathers", 1.2f, 1f));
        Later.repeat(sl, 3, ticks - 3, t -> {                                                                            // the light round them leans in
            if (!caster.isAlive() || caster.level() != sl) return false;
            Vec3 at = mouth(caster).add(caster.getLookAngle().scale(0.6 * k));
            RandomSource random = sl.getRandom();
            double far = Mth.lerp((double) t / ticks, 6.5, 3.2);
            for (int i = 0; i < 3; i++) {
                double a = random.nextDouble() * Math.TAU, up = 0.1 + random.nextDouble() * 0.7;
                Vec3 from = at.add(Math.cos(a) * far, up * far * 0.7, Math.sin(a) * far);
                ParticleShapes.slashBetween(sl, THREAD.color(tint(150 + 90 * t / ticks, i == 0 ? VOICE : LILAC)).width(0.09f).taper(SlashFx.Taper.COMET).sweep(5).lifetime(10), from, at.add(from.subtract(at).scale(0.1)));
            }
            for (int i = 0; i < 2; i++) {
                Vec3 off = SpellFx.jitter(1).normalize().scale(far * 0.55);
                ParticleShapes.spawn(sl, GLYPHS.color(tint(220, LILAC)).endColor(0xFF120C28).size(0.12f).endSize(0.02f).lifetime(14).friction(1f).gravity(0), at.add(off), off.scale(-1 / 14.0));
            }
            return true;
        });
        ParticleShapes.model(sl, RING_VOID_FLAT.lifetime(ticks + 4).fade(6, 4).key(0, ModelFx.pose().scale(7.5f)).key(ticks, ModelFx.pose().scale(1.6f), ModelFx.Ease.IN), caster.position().add(0, 0.05, 0), 0, 0, 0);
        // it closes round whoever it is about
        float round = 1.5f * wide(target);
        ParticleShapes.modelOn(sl, RING_SCRIPT_FLAT.color(tint(230, VOICE)).unseenByWearer().scale(round).lifetime(ticks + 4).fade(5, 3).spin(3f).key(0, ModelFx.pose().scale(3f).up(0.05f))
                .key(ticks, ModelFx.pose().scale(0.9f).up(target.getBbHeight() * 0.62f), ModelFx.Ease.IN_OUT), target, Vec3.ZERO, 0, 0, 0);
        if (target instanceof ServerPlayer player) FogVeil.show(player, 0x07040F, 3, 26, ticks + 12);
    }

    static void trueName(ServerLevel sl, LivingEntity caster, LivingEntity target, boolean dies) {
        Vec3 from = mouth(caster), at = target.position(), heart = chest(target);
        float k = tall(target);
        play(sl, caster.position(), "name", 1.3f, 1f);
        for (int i = 0; i < 5; i++) goesThrough(sl, i, from, heart, 1.15f * signSize(target));
        flatRing(sl, RING_VOID_FLAT, at, 3.4 * wide(target), 24, 3);
        Later.run(sl, 3, () -> {
            torn(sl, target, at, dies);
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(at) > SEEN * SEEN || viewer == target) continue;
                int stays = dies ? 26 : 18;                                                                              // the tear stands behind them, whoever looks
                ParticleShapes.modelFor(viewer, TEAR_OPEN.scale(1.7f * Math.max(0.7f, k), 1.1f * Math.max(0.7f, k), 1).lifetime(stays).key(0, ModelFx.pose().forward(-0.7f * wide(target)).up(-0.35f * k).frame(0)).key(1, ModelFx.pose().frame(1)).key(3, ModelFx.pose().frame(3).right(0))
                        .key(6, ModelFx.pose().frame(3).right(0.12f)).key(7, ModelFx.pose().frame(2).right(-0.16f)).key(9, ModelFx.pose().frame(3).right(0)).key(stays - 6, ModelFx.pose().frame(3)).key(stays - 5, ModelFx.pose().frame(2).right(0.1f))
                        .key(stays - 2, ModelFx.pose().frame(1).right(0)).key(stays, ModelFx.pose().frame(0)), at, yawToward(viewer, at), 0, 0);
            }
            if (target instanceof ServerPlayer) for (int side = -1; side <= 1; side += 2)                                // the one it is said to sees the picture tear left and right of them
                ParticleShapes.modelOnTurning(sl, TEAR_OPEN.firstPersonOnly().scale(0.8f).lifetime(12).key(0, ModelFx.pose().forward(2.4f).right(side * 2.1f).yaw(180).up(-1.6f).frame(1)).key(2, ModelFx.pose().frame(3)).key(8, ModelFx.pose().frame(2)).key(12, ModelFx.pose().frame(0)),
                        target, new Vec3(0, target.getEyeHeight(), 0), 0, 0, 0);
            RandomSource random = sl.getRandom();
            for (int i = 0; i < 7; i++) {                                                                                 // and whole lines of it are out of place
                Vec3 mid = at.add(0, target.getBbHeight() * (i + 0.5) / 7, 0), side = Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(1.2 + random.nextDouble() * 1.8);
                ParticleShapes.slashBetween(sl, THREAD.color(i % 3 == 0 ? 0xF0FFFFFF : tint(230, i % 3 == 1 ? LILAC : VOICE)).width(0.05f + 0.06f * random.nextFloat()).delay(random.nextInt(9)).sweep(1).lifetime(5), mid.subtract(side.scale(random.nextDouble())), mid.add(side));
            }
            ParticleShapes.burst(sl, GLYPHS.color(0xFFFFFFFF).size(0.12f), heart, 14, 0.08, 0.36);
        });
    }

    /** One of the symbols: out of the mouth, into them, and out behind, never quite where it should be. Everyone sees its face. */
    private static void goesThrough(ServerLevel sl, int i, Vec3 from, Vec3 heart, float size) {
        Vec3 way = heart.subtract(from), dir = way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way.normalize(), side = dir.cross(Spells.UP),
                beyond = heart.add(dir.scale(4.2 + i * 0.7)).add(side.scale((i % 3 - 1) * 1.5)).add(0, (i % 2 == 0 ? 0.3 : 1.7) + i * 0.15, 0);
        RandomSource random = sl.getRandom();
        float lean = random.nextFloat() * 40 - 20;
        int there = 4;
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(heart) > SEEN * SEEN) continue;
            float yaw = yawToward(viewer, heart);
            Vec3 front = Vec3.directionFromRotation(0, yaw), right = front.cross(Spells.UP), a = from.subtract(heart), b = beyond.subtract(heart);
            boolean near = viewer.getEyePosition().distanceToSqr(from) < 4 || viewer.getEyePosition().distanceToSqr(heart) < 4;           // said by them, or to them: not in their eyes
            ParticleShapes.modelFor(viewer, SIGNS[i % 4].scale(size * (near ? 0.45f : 1)).delay(i * 2).lifetime(there + 13).fade(near ? 3 : 1, 4)
                    .key(0, ModelFx.pose().forward((float) a.dot(front)).right((float) a.dot(right)).up((float) a.y).scale(0.3f).roll(lean))
                    .key(there, ModelFx.pose().forward(0.3f).right(0).up(0).scale(1f).roll(lean * 0.4f), ModelFx.Ease.IN).key(there + 1, ModelFx.pose().roll(lean + 90).scale(1.25f)).key(there + 2, ModelFx.pose().roll(-lean).scale(0.9f))
                    .key(there + 13, ModelFx.pose().forward((float) b.dot(front)).right((float) b.dot(right)).up((float) b.y).scale(1.2f).roll(-lean * 2), ModelFx.Ease.OUT), heart, yaw, 0, 0);
        }
    }

    /** For a moment they are only strips of a picture. Whoever ends by it does not come back out of it. */
    private static void torn(ServerLevel sl, LivingEntity target, Vec3 at, boolean dies) {
        boolean stands = upright(target);
        float h = target.getBbHeight(), w = target.getBbWidth();
        ModelFx strips = stands ? PERSON.scale(h / 2 * 1.02f) : BEAST.scale(w * 1.06f, h * 1.03f, w * 1.06f);
        strips = strips.unseenByWearer().lifetime(dies ? 26 : 10).fade(0, dies ? 5 : 2).key(0, ModelFx.pose().frame(1)).key(2, ModelFx.pose().frame(2)).key(3, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(1).right(0.08f)).key(6, ModelFx.pose().frame(2).right(-0.1f));
        if (!dies) ParticleShapes.modelOnTurning(sl, strips.key(8, ModelFx.pose().frame(1).right(0)), target, Vec3.ZERO, 0, 0, 0);
        else {
            ParticleShapes.model(sl, strips.key(9, ModelFx.pose().frame(1)).key(12, ModelFx.pose().frame(2)).key(15, ModelFx.pose().frame(3)).key(26, ModelFx.pose().frame(3).up(0.7f).scale(1.25f), ModelFx.Ease.IN), at, target.yBodyRot, 0, 0);
            Later.run(sl, 15, () -> {
                ParticleShapes.burst(sl, GLYPHS.color(0xFFFFFFFF).size(0.14f).lifetime(34, 16), at.add(0, h * 0.5, 0), 18, 0.04, 0.24);
                scriptRing(sl, at, 1.7 * wide(target), 0.42f, tint(230, LILAC), 30, 0);
            });
        }
    }

    static void trueNameEcho(ServerLevel sl, LivingEntity near) {
        play(sl, near.position(), "name_echo", 0.8f, 1f);
        float size = 0.5f * signSize(near);
        showOn(sl, near, SIGNS[sl.getRandom().nextInt(4)].scale(size).lifetime(16).fade(1, 7).key(0, ModelFx.pose().forward(-1.2f).scale(0.5f).roll(-15)).key(5, ModelFx.pose().forward(0.5f).scale(1f), ModelFx.Ease.IN).key(6, ModelFx.pose().roll(70)).key(7, ModelFx.pose().roll(8))
                .key(16, ModelFx.pose().up(0.9f).scale(1.1f)), new Vec3(0, near.getBbHeight() * 0.7, 0));
        ModelFx strips = upright(near) ? PERSON.scale(near.getBbHeight() / 2 * 1.02f) : BEAST.scale(near.getBbWidth() * 1.06f, near.getBbHeight() * 1.03f, near.getBbWidth() * 1.06f);
        ParticleShapes.modelOnTurning(sl, strips.unseenByWearer().delay(5).lifetime(4).key(0, ModelFx.pose().frame(1)).key(2, ModelFx.pose().frame(2)), near, Vec3.ZERO, 0, 0, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(200, LILAC)), near.position(), 1.5 * wide(near), 14, 5);
    }

    // =========================
    // Listen to Him
    // =========================

    /** It goes on while it is true; a display is not, and lasts six seconds. */
    private static boolean isDone(LivingEntity who, int t, boolean wasTrue, Predicate<LivingEntity> isTrue) {
        return wasTrue ? !isTrue.test(who) : t >= 120;
    }

    /** It bends toward everyone who looks; whoever listens finds it before them when they look up. */
    private static void bends(ServerLevel sl, LivingEntity caster, ModelFx ear, Vec3 over) {
        showOn(sl, caster, ear, over);
        if (caster instanceof ServerPlayer player)
            ParticleShapes.modelOnFor(player, ear.firstPersonOnly(), caster, over.add(Spells.flatLook(caster).scale(4.6)).add(0, 0.9, 0), caster.getYRot() + 180, 0, 0);
    }

    static void listens(ServerLevel sl, LivingEntity caster, int ticks) {
        play(sl, caster.position(), "listens", 1.1f, 1f);
        boolean real = EverlastingVoice.isListening(caster);
        int stays = 100;
        float size = 1.7f * signSize(caster);
        Vec3 over = over(caster, 0.75 + 1.25 * size);
        ModelFx.Pose bent = ModelFx.pose().up(0).forward(0.2f).pitch(27).scale(1f).yaw(0);
        int[] shown = {0};
        Later.repeat(sl, 20, ticks, t -> {
            if (!caster.isAlive() || caster.level() != sl || isDone(caster, t, real, EverlastingVoice::isListening)) return false;
            if (t % stays == 0) {
                int turn = shown[0]++ % 2;
                ModelFx ear = EAR.color(0xFFDCD4F6).tag(EAR_TAG + turn).scale(size).lifetime(stays + 4);
                if (t == 0) ear = ear.fade(12, 0).key(0, ModelFx.pose().up(5f).forward(-1.8f).pitch(-12).scale(0.8f)).key(34, bent, ModelFx.Ease.OUT).key(stays + 4, bent);
                else ear = ear.key(0, bent).key(stays / 2, ModelFx.pose().up(-0.2f).pitch(33).yaw(turn == 0 ? 5 : -5), ModelFx.Ease.IN_OUT).key(stays, bent, ModelFx.Ease.IN_OUT).key(stays + 4, bent);
                bends(sl, caster, ear, over);
                if (t > 0) Later.run(sl, 2, () -> ParticleShapes.clearModels(sl, caster, EAR_TAG + (1 - turn)));
            }
            if (t >= 20) {                                                                                                // what they think goes up into it
                Vec3 head = brow(caster), up = caster.position().add(over).add(0, -0.55 * size, 0);
                Vec3 side = SpellFx.jitter(0.55);
                written(sl, LINE_WORDS, head.add(side), up.add(side.scale(0.4)), 0.2f, tint(190, t % 40 == 0 ? VOICE : LILAC), 0.22, 10);
                ParticleShapes.spawn(sl, GLYPHS.color(tint(200, LILAC)).size(0.08f), head.add(SpellFx.jitter(0.5)), new Vec3(0, 0.09, 0));
            }
            return true;
        }, () -> {                                                                                                        // it has heard enough
            for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, caster, EAR_TAG + turn);
            if (caster.isAlive() && caster.level() == sl) bends(sl, caster, EAR.color(0xFFDCD4F6).scale(size).lifetime(22).fade(0, 14).key(0, bent).key(22, ModelFx.pose().up(4.5f).forward(-1f).pitch(0).scale(0.85f), ModelFx.Ease.IN), over);
        });
        scriptRing(sl, caster.position(), 2.2 * wide(caster), 0.42f, tint(200, LILAC), 44, 20);
    }

    // =========================
    // Voice of the Heart
    // =========================

    static void voiceOfTheHeart(ServerLevel sl, LivingEntity caster, int ticks) {
        boolean real = EverlastingVoice.isInEveryHeart(caster);
        int round = 80;                                                                                                   // the sound: three beats, one a second, and what it says between them
        float size = 1.05f * signSize(caster);
        Vec3 at = over(caster, 0.62 + 0.55 * size);
        int[] shown = {0};
        Later.repeat(sl, 20, ticks, t -> {
            if (!caster.isAlive() || caster.level() != sl || isDone(caster, t, real, EverlastingVoice::isInEveryHeart)) return false;
            if (t % round == 0) {
                int turn = shown[0]++ % 2;
                play(sl, caster.position(), "heart", t == 0 ? 1f : 0.6f, 1f);
                ModelFx heart = HEART.tag(HEART_TAG + turn).unseenByWearer().scale(size).lifetime(round + 3).aura(tint(50, PATHWAY), 0.05f, 3);
                for (int beat = 0; beat < 4; beat++) {
                    int b = beat * 20;
                    float says = beat == 3 ? 0 : 2;
                    heart = heart.during(b + 1, b + 4, ModelFx.pose().frame(says + 1).scale(beat == 3 ? 1.03f : 1.16f), ModelFx.Ease.OUT).during(b + 4, b + 9, ModelFx.pose().frame(says).scale(1f), ModelFx.Ease.IN_OUT)
                            .during(b + 13, b + 18, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT);
                }
                if (t == 0) heart = heart.fade(2, 0).during(0, 0, ModelFx.pose().up(-1.5f)).during(0, 9, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
                ParticleShapes.modelOnTurning(sl, heart, caster, at, 0, 0, 0);
                if (t > 0) Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, caster, HEART_TAG + (1 - turn)));
            }
            if (t % round < 60) beats(sl, caster, t < 60);
            return true;
        }, () -> {
            for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, caster, HEART_TAG + turn);
            if (caster.isAlive() && caster.level() == sl) ParticleShapes.modelOnTurning(sl, HEART.unseenByWearer().scale(size).lifetime(16).fade(0, 8).key(0, ModelFx.pose().frame(1)).key(6, ModelFx.pose().frame(0)).key(16, ModelFx.pose().scale(0.3f).up(-0.9f), ModelFx.Ease.IN), caster, at, 0, 0, 0);
        });
    }

    /** Everybody feels it in the ground: a dull front and a bright one close behind. The first three go far. */
    private static void beats(ServerLevel sl, LivingEntity caster, boolean first) {
        Vec3 at = caster.position();
        if (first) {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(at) > 150 * 150) continue;
                EverlastingFxSky.farFronts(viewer, at, 44, tint(230, PATHWAY), 14, 7, 1.3f);
                EverlastingFxSky.farStanding(viewer, at, 9, 0.8f, tint(190, VOICE), 18, 5);
            }
        } else fronts(sl, at, 13, tint(190, PATHWAY), 9, 4, 0.7f);
        flatRing(sl, RING_VOID_FLAT.color(tint(170, 0xFFFFFF)), at, 3.2, 14, 0);
        Vec3 heart = at.add(0, caster.getBbHeight() * 0.66, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 way = Vec3.directionFromRotation(0, sl.getRandom().nextFloat() * 360);
            written(sl, LINE_WORDS, heart.add(way.scale(0.9)), heart.add(way.scale(first ? 9 : 5)), 0.32f, tint(210, i == 0 ? VOICE : LILAC), 1.1, 5);
        }
    }

    static void inTheHeart(ServerLevel sl, LivingEntity target) {
        boolean stands = upright(target);
        float size = (stands ? 0.27f : 0.36f) * signSize(target);
        double half = target.getBbWidth() * 0.5;
        ModelFx heart = HEART.unseenByWearer().scale(size).lifetime(17).fade(1, 3).aura(tint(60, PATHWAY), 0.03f, 2)
                .key(0, ModelFx.pose().forward(stands ? (float) (half * 0.62 + 0.3 * size) : 0).scale(0.2f).frame(0)).key(3, ModelFx.pose().scale(1.1f).frame(3), ModelFx.Ease.OUT_BACK).key(6, ModelFx.pose().scale(0.95f).frame(2)).key(9, ModelFx.pose().scale(1.05f).frame(3))
                .key(13, ModelFx.pose().scale(0.95f).frame(0), ModelFx.Ease.IN_OUT).key(17, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN);
        if (stands) ParticleShapes.modelOnTurning(sl, heart, target, new Vec3(0, target.getBbHeight() * 0.67, 0), 0, 0, 0);
        else showOn(sl, target, heart, new Vec3(0, target.getBbHeight() + 0.6 * size + 0.1, 0));
        if (target instanceof ServerPlayer) ParticleShapes.modelOnTurning(sl, RING_SOUND.firstPersonOnly().color(tint(105, PATHWAY)).lifetime(14).fade(1, 9)
                .key(0, ModelFx.pose().forward(1.8f).up(-1.05f).scale(0.3f)).key(14, ModelFx.pose().scale(2.2f), ModelFx.Ease.OUT), target, new Vec3(0, target.getEyeHeight(), 0), 0, 0, 0);
        ParticleShapes.spawn(sl, RIPPLE.color(tint(200, VOICE)).endColor(tint(0, PATHWAY)), stands ? chest(target).add(target.getLookAngle().multiply(1, 0, 1).scale(half + 0.25)) : brow(target));
        play(sl, target.position(), "heart_mouth", 0.45f, 1f);
    }

    // =========================
    // Think of Me
    // =========================

    static void outOfTheHeart(ServerLevel sl, Vec3 from, LivingEntity caster, LivingEntity host) {
        play(sl, from, "out_of_heart", 1.2f, 1f);
        Vec3 way = caster.position().subtract(from).multiply(1, 0, 1);
        double far = way.length();
        way = far < 0.1 ? Spells.flatLook(caster).scale(-1) : way.scale(1 / far);
        float yaw = Spells.yawOf(way), size = 1.02f * Math.max(0.8f, tall(caster)), goes = (float) Math.max(0.1, far * 0.42), low = (float) (caster.getY() - from.y);
        ModelFx door = CHEST_DOOR.scale(size).lifetime(38).fade(1, 3).key(0, ModelFx.pose().scale(0.12f).frame(0)).key(6, ModelFx.pose().scale(0.3f).frame(0.3f), ModelFx.Ease.OUT).key(8, ModelFx.pose().scale(0.34f).frame(0))
                .key(15, ModelFx.pose().forward(goes).up(low + 0.02f).scale(1f).frame(3), ModelFx.Ease.OUT).key(24, ModelFx.pose().frame(2.7f)).key(31, ModelFx.pose().frame(0).scale(0.9f), ModelFx.Ease.IN)
                .key(38, ModelFx.pose().forward(0).up(0).scale(0.1f), ModelFx.Ease.IN);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(from) > SEEN * SEEN) continue;
            if (viewer != caster) ParticleShapes.modelFor(viewer, door, from, yaw, 0, 0);
            else ParticleShapes.modelFor(viewer, RING_SOUND.color(tint(170, LILAC)).lifetime(16).fade(1, 10).key(0, ModelFx.pose().scale(2.6f)).key(16, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN), from, yaw, 0, 0);      // they are out already, and right before it
        }
        if (host != caster && upright(host)) ParticleShapes.modelOnTurning(sl, HEART.unseenByWearer().scale(0.3f * signSize(host)).lifetime(34).fade(1, 6).key(0, ModelFx.pose().forward(0.62f * host.getBbWidth() * 0.5f + 0.08f).scale(0.3f).frame(0)).key(3, ModelFx.pose().scale(1.3f).frame(1), ModelFx.Ease.OUT)
                .key(9, ModelFx.pose().scale(1f).frame(0)).key(15, ModelFx.pose().scale(1.4f).frame(3), ModelFx.Ease.OUT).key(28, ModelFx.pose().scale(1f).frame(0)), host, new Vec3(0, host.getBbHeight() * 0.67, 0), 0, 0, 0);
        Vec3 out = way;
        Later.run(sl, 14, () -> {
            Vec3 at = caster.position(), side = out.cross(Spells.UP);
            flatRing(sl, RING_SOUND_FLAT.color(tint(230, LILAC)), at, 2.6, 16, 0);
            scriptRing(sl, at, 1.5, 0.36f, tint(230, VOICE), 26, 2);
            for (int i = 0; i < 6; i++) {                                                                                 // thoughts that come out with them, torn off
                Vec3 begins = from.add(side.scale((i % 3 - 1) * 0.35)).add(0, (i / 3 - 0.5) * 0.7, 0);
                written(sl, LINE_WORDS, begins, begins.add(out.scale(far + 1.2)).add(side.scale((i % 3 - 1) * 0.9)).add(0, (i / 3 - 0.5) * 0.8, 0), 0.2f, tint(220, i % 2 == 0 ? VOICE : LILAC), 0.8, 8);
            }
            ParticleShapes.burst(sl, GLYPHS.color(tint(255, LILAC)).size(0.1f), at.add(out.scale(0.5)).add(0, 0.7, 0), 8, 0.04, 0.2);
        });
    }
}
