package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * Key 6: the philosophical world of The Question and the doctrines (EverlastingFxHigher.question to nihilismOn). The models are drawn by
 * tools/model_gen/everlasting/doctrines.py. Each doctrine has a hand of its own: The Question is violet light and marble, thought is drawn with a
 * pencil and rubbed out, Materialism is grey iron, Zeno is measuring tape, the Stoic marble, the Nihilist ash.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxDoctrines {

    private EverlastingFxDoctrines() {}

    // =========================
    // Models, particles, lines
    // =========================
    private static final ModelFx POOL = lying("higher/pool_dim"), STAIR = solid("higher/stair_endless").frames(6).smooth(), STONE_MARK = solid("higher/question_stone").pivot(8, 19, 8);
    private static final ModelFx RIND = solid("higher/marble_rind").frames(5).smooth(), RIND_BOX = solid("higher/marble_rind_box").frames(5).smooth(), HEADS = lying("higher/shadow_heads").frames(3).smooth(), CRACKS = lying("higher/crack_shell"), RAYS = middle("higher/rays_burst").unshaded();
    private static final ModelFx DRAWN = solid("higher/outline_drawn").unshaded().frames(5).smooth(), DOTTED = solid("higher/outline_dotted").unshaded(), DOTTED_BOX = solid("higher/outline_box").unshaded();
    private static final ModelFx FLOOR = lying("higher/floor_plain"), PLATE = solid("higher/plate_iron"), PLUMB = solid("higher/plumb").pivot(8, 56, 8);
    private static final ModelFx TAPES = solid("higher/zeno_rings"), TORTOISE = solid("higher/tortoise").frames(5).smooth(), ARROW_STILL = middle("higher/arrow_still");
    private static final ModelFx MASK = solid("higher/mask_stoic").frames(3).smooth(), SHARDS = solid("higher/mask_shards").frames(2).smooth(), TALLY = middle("higher/tally").unshaded().frames(6), BILL = solid("higher/bill").frames(3).smooth();
    private static final ModelFx VEIL = lying("higher/ash_veil"), HOLLOW = lying("higher/hollow_ring");

    private static final int IRON = 0x9A9DA3, ASHEN = 0xB9B7C0, TAPE = 0xF2DFAE;
    private static final ParticleFx ASH = ParticleFx.of("fx/everlasting/ash").color(0xFFD8D6DE).endColor(0x00606068).size(0.09f).endSize(0.05f).sizeRandom(0.6f).lifetime(40, 24).gravity(0.03f).friction(0.93f).spin(4f).randomRotation();
    private static final ParticleFx DUST = ParticleFx.of("fx/everlasting/ash").color(0xFFA9ABB0).endColor(0x005C5F65).size(0.08f).endSize(0.04f).sizeRandom(0.5f).lifetime(22, 12).gravity(0.5f).friction(0.9f).collide().spin(8f).randomRotation();
    private static final ParticleFx MARK = ParticleFx.of("fx/everlasting/tally").color(0xFFF5F3FA).endColor(0x00C9C4DC).size(0.1f).lifetime(20, 8).gravity(0.05f).friction(0.92f);
    private static final SlashFx PENCIL = SlashFx.line("fx/everlasting/line_pencil").core(0).width(0.16f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(2).color(0xF0DAD5F0);
    private static final SlashFx TAPE_LINE = SlashFx.line("fx/everlasting/line_ruler").core(0).width(0.3f).taper(SlashFx.Taper.UNIFORM).lifetime(20).sweep(3).color(0xF0F2DFAE).translucent();
    private static final SlashFx ARC_TAPE = SlashFx.arc("fx/everlasting/line_ruler").flat().core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(20).sweep(3).translucent();

    /** A broad soft band on the floor. */
    private static final SlashFx ARC_GREY = SlashFx.arc("slash/smooth").flat().core(0).taper(SlashFx.Taper.UNIFORM).sweep(4).translucent();

    /** How high the stair and the stone question mark hang over the head (blocks), and how fast they turn (degrees a tick). */
    private static final double STAIR_OVER = 0.75, MARK_OVER = 1.7;
    private static final float STAIR_TURNS = 0.7f, MARK_TURNS = -2.2f;
    private static final int STAIR_ROUND = 40;
    /** The widest thing that is seen through (blocks). */
    private static final double WIDEST_FLOOR = 13;
    /** What stays on a body until it is told to go. */
    private static final String QUESTION = "ev_question", THOUGHT = "ev_thought", THERE = "ev_there", STOIC = "ev_stoic", TALLIES = "ev_tally", NOTHING = "ev_nothing";

    /** The blows a Stoic has noted: how many strokes stand over them. */
    private static final Map<UUID, Integer> NOTED = new HashMap<>();

    @SubscribeEvent
    public static void onEverlastingFxDoctrinesServerStops(ServerStoppingEvent event) {
        NOTED.clear();
    }

    // =========================
    // Shared
    // =========================

    /** A model made to fit a player, stretched to fit this body. */
    private static ModelFx fits(ModelFx model, LivingEntity on) {
        float tall = Mth.clamp(on.getBbHeight() / 1.8f, 0.3f, 6f), broad = Mth.clamp(on.getBbWidth() / 0.6f, 0.4f, 8f);
        return upright(on) ? model.scale(Math.max(broad, tall * 0.8f), tall, Math.max(broad, tall * 0.8f)) : model.scale(broad * 0.72f, tall, broad * 1.25f);
    }

    /** The outline of a body: a player's, or a box round whatever is shaped otherwise. */
    private static ModelFx dotted(LivingEntity on) {
        return upright(on) ? fits(DOTTED, on) : around(DOTTED_BOX, on);
    }

    /** A box of one block, stretched round a body that is longer than it is tall. */
    private static ModelFx around(ModelFx box, LivingEntity on) {
        return box.scale(on.getBbWidth() * 1.05f, on.getBbHeight() * 1.05f, on.getBbWidth() * 1.4f);
    }

    /** There and back between two frames, 'half' ticks each way, for so long. */
    private static ModelFx swaying(ModelFx model, float one, float other, int half, int from, int ticks) {
        for (int t = from, i = 0; t < ticks; t += half, i++) model = model.during(t, Math.min(ticks, t + half), ModelFx.pose().frame(i % 2 == 0 ? other : one), ModelFx.Ease.IN_OUT);
        return model;
    }

    /** Scribbled strokes across a body: it is being rubbed out. */
    private static void scribbles(ServerLevel sl, Entity on, int count, int argb) {
        double w = Math.max(0.35, on.getBbWidth() * 0.75), h = on.getBbHeight();
        float turn = sl.getRandom().nextFloat() * 360;
        for (int i = 0; i < count; i++) {
            Vec3 side = Vec3.directionFromRotation(0, turn + i * 67).scale(w), at = on.position().add(0, h * (0.12 + 0.8 * i / Math.max(1, count - 1)), 0);
            ParticleShapes.slashBetween(sl, PENCIL.color(argb).delay(i).width(0.2f), at.add(side).add(0, -0.12, 0), at.subtract(side).add(0, 0.16, 0));
        }
    }

    /** An empty outline at a place, for everyone but whoever stands right there: they would have it before their eyes. */
    private static void outline(ServerLevel sl, ModelFx model, Vec3 at, float yaw) {
        for (ServerPlayer viewer : sl.players()) {
            double far = viewer.distanceToSqr(at);
            if (far > 1.5 * 1.5 && far < 96 * 96) ParticleShapes.modelFor(viewer, model, at, yaw, 0, 0);
        }
    }

    /** Sparks at a body, but never in a player's own eyes. */
    private static Vec3 beside(ServerLevel sl, LivingEntity on, double high) {
        return on.position().add(Vec3.directionFromRotation(0, on.yBodyRot + 70 + sl.getRandom().nextFloat() * 220).scale(on.getBbWidth() * 0.7 + 0.15)).add(0, on.getBbHeight() * high, 0);
    }

    // =========================
    // The Question
    // =========================

    /** The floor goes dim and deep, a stair that only ever goes up turns over its head, and in it the question, hewn from stone. */
    static void question(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        float k = Mth.clamp((float) Math.sqrt(wide(target)), 0.9f, 1.7f);
        double h = target.getBbHeight();
        ends(sl, target);
        voiceRings(sl, caster, LILAC, false);
        written(sl, LINE_WORDS, mouth(caster), head(target), 0.34f, tint(230, VOICE), 2.4, 8);
        ParticleShapes.modelOn(sl, POOL.tag(QUESTION).scale(2.4f * k).spin(-0.5f).lifetime(ticks).fade(8, 10).during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), target, new Vec3(0, 0.04, 0), 0, 0, 0);
        ModelFx stair = STAIR.tag(QUESTION).unseenByWearer().scale(1.6f * k).spin(STAIR_TURNS).lifetime(ticks).fade(0, 6).during(0, 0, ModelFx.pose().scale(0.05f).up(-0.6f)).during(4, 22, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK)
                .during(ticks - 9, ticks, ModelFx.pose().scale(0.05f).up(1.2f), ModelFx.Ease.IN);
        for (int t = 0; t < ticks; t += STAIR_ROUND) stair = stair.key(t, ModelFx.pose().frame(0)).key(Math.min(ticks, t + STAIR_ROUND), ModelFx.pose().frame(5f * Math.min(1, (ticks - t) / (float) STAIR_ROUND)));
        ParticleShapes.modelOn(sl, stair, target, new Vec3(0, h + STAIR_OVER * k, 0), sl.getRandom().nextInt(4) * 90, 0, 0);
        ModelFx mark = STONE_MARK.tag(QUESTION).unseenByWearer().scale(1.0f * k).spin(MARK_TURNS).lifetime(ticks).fade(0, 6).aura(tint(50, 0xA98BFF), 0.05f, 3).during(0, 0, ModelFx.pose().scale(0.05f).up(2.6f)).during(8, 26, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BOUNCE)
                .during(ticks - 9, ticks, ModelFx.pose().scale(0.05f), ModelFx.Ease.IN);
        for (int t = 30; t + 20 <= ticks - 9; t += 20) mark = mark.during(t, t + 20, ModelFx.pose().up((t / 20) % 2 == 0 ? 0 : 0.14f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOn(sl, mark, target, new Vec3(0, h + MARK_OVER * k, 0), 0, 0, 0);
        seesQuestion(sl, target, ticks);
        Later.times(sl, 14, 9, Math.max(1, (ticks - 20) / 9), i -> {
            if (target.level() == sl && target.isAlive()) ParticleShapes.spawn(sl, i % 2 == 0 ? MOTE.size(0.07f) : GLYPHS.size(0.09f), target.position().add(Vec3.directionFromRotation(0, i * 137).scale(1.5 * k)).add(0, 0.15, 0), new Vec3(0, 0.06, 0));
        });
        play(sl, target.position(), "question", 1.3f, 1f);
    }

    /** What the one who is asked sees: the same stair far over them, and the question small above their view. */
    private static void seesQuestion(ServerLevel sl, LivingEntity target, int ticks) {
        ModelFx mark = STONE_MARK.tag(QUESTION).firstPersonOnly().scale(0.3f).spin(MARK_TURNS).lifetime(ticks).fade(6, 6).key(0, ModelFx.pose().forward(2.6f).up(1.25f).scale(0.3f)).key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.modelOnTurning(sl, mark, target, new Vec3(0, target.getEyeHeight(), 0), 0, 0, 0);
    }

    static void ends(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, QUESTION);
    }

    static void questionEnds(ServerLevel sl, LivingEntity target) {
        ends(sl, target);
        double top = target.getBbHeight() + MARK_OVER;
        ParticleShapes.burst(sl, EverlastingFxForms.CHIP.size(0.05f), target.position().add(0, top, 0), 10, 0.05, 0.18);
        flatRing(sl, RING_THIN_FLAT.color(tint(170, LILAC)), target.position(), 1.8, 14, 0);
    }

    /** The blow jolts the world that thinks with it: a ripple, a few loose chips. */
    static void questionMoves(ServerLevel sl, LivingEntity target) {
        double h = target.getBbHeight();
        flatRing(sl, RING_SOUND_FLAT.color(tint(225, VOICE)), target.position(), 2.4 * wide(target), 12, 0);
        showOn(sl, target, RING_THIN.color(tint(230, LILAC)).scale(2.2f).lifetime(10).fade(0, 7).key(0, ModelFx.pose().scale(0.3f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), new Vec3(0, h + MARK_OVER, 0));
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, EverlastingFxForms.CHIP.size(0.06f), target.position().add(SpellFx.jitter(1.1)).add(0, h + STAIR_OVER, 0), SpellFx.jitter(0.06));
        play(sl, target.position(), "question_moves", 0.9f, 1f);
    }

    /** "Nothing": marble creeps up from its feet and closes over it, stands, and falls off in the end. */
    static void questionStone(ServerLevel sl, LivingEntity target, int ticks) {
        int grows = 26, falls = 8;
        ModelFx rind = (upright(target) ? fits(RIND, target) : around(RIND_BOX, target)).unseenByWearer().lifetime(ticks + falls).fade(0, 0).key(0, ModelFx.pose().frame(0)).key(grows, ModelFx.pose().frame(4), ModelFx.Ease.OUT).key(ticks, ModelFx.pose()).key(ticks + falls, ModelFx.pose().frame(0), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, rind, target, Vec3.ZERO, 0, 0, 0);
        flatRing(sl, RING_VOID_FLAT.color(tint(210, VIOLET)), target.position(), 1.7 * wide(target), 30, 0);
        Later.times(sl, 4, 5, 5, i -> {
            if (target.level() == sl) ParticleShapes.ring(sl, EverlastingFxForms.CHIP.size(0.05f), target.position().add(0, target.getBbHeight() * i / 5.0, 0), target.getBbWidth() * 0.8, 4, 0.05);
        });
        Later.run(sl, ticks, () -> {
            if (target.level() != sl) return;
            ParticleShapes.burst(sl, EverlastingFxForms.CHIP, chest(target), 20, 0.1, 0.26);
            play(sl, target.position(), "question_stone", 0.6f, 1.4f);
        });
        play(sl, target.position(), "question_stone", 1.2f, 1f);
    }

    /** Laughter: its own shadow stands up behind it with too many heads. */
    static void questionMad(ServerLevel sl, LivingEntity target, int ticks) {
        ModelFx heads = fits(HEADS, target).unseenByWearer().lifetime(ticks).fade(4, 12).during(0, 0, ModelFx.pose().scale(0.2f).frame(1)).during(0, 14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(ticks - 14, ticks, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, swaying(heads, 0, 2, 9, 0, Math.min(ticks, 260)), target, new Vec3(0, 0.02, 0), 0, 0, 0);
        Later.times(sl, 6, 16, Math.max(1, Math.min(ticks, 400) / 16), i -> {
            if (target.level() != sl || !target.isAlive()) return;
            ParticleShapes.spawn(sl, GLYPHS.color(RED_SCRIPT).size(0.12f), beside(sl, target, 1.0), new Vec3(0, 0.07, 0).add(SpellFx.jitter(0.05)));
            if (i % 3 == 0) scriptRing(sl, target.position(), 1.3 * wide(target), 0.26f, tint(225, RED_SCRIPT), 26, 0);
        });
        play(sl, target.position(), "question_mad", 1.1f, 1f);
    }

    /** It falls apart inside: cracks of violet light all over it, a held breath, and a burst without a sound. dies: the light falls back into nothing. */
    static void questionLost(ServerLevel sl, LivingEntity target, boolean dies) {
        int holds = 12;
        double middle = target.getBbHeight() * 0.55;
        float k = Mth.clamp((float) Math.sqrt(tall(target) * wide(target)), 0.8f, 3f);
        for (int side = 0; side < 2; side++) {
            ParticleShapes.modelOnTurning(sl, fits(CRACKS, target).color(side == 0 ? 0xFFB388FF : 0xFFF1E6FF).unseenByWearer().lifetime(holds + 14).fade(2, 10).delay(side * 4)
                    .key(0, ModelFx.pose().scale(0.7f)).key(holds, ModelFx.pose().scale(1f + side * 0.06f), ModelFx.Ease.OUT), target, Vec3.ZERO, 0, 0, 0);
        }
        flatRing(sl, RING_VOID_FLAT.color(tint(230, 0x8A5CFF)), target.position(), 2.4 * k, 32, 0);
        play(sl, target.position(), "question_lost", 1.3f, 1f);
        Later.run(sl, holds, () -> {
            Vec3 at = target.position().add(0, middle, 0);
            ModelFx rays = RAYS.scale(0.95f * k).lifetime(dies ? 20 : 14).fade(0, 8).aura(tint(60, 0x8A5CFF), 0.05f, 2);
            ParticleShapes.model(sl, dies ? rays.key(0, ModelFx.pose().scale(0.2f)).key(6, ModelFx.pose().scale(1.15f).spin(20), ModelFx.Ease.OUT).key(20, ModelFx.pose().scale(0.02f).spin(150), ModelFx.Ease.IN)
                    : rays.key(0, ModelFx.pose().scale(0.2f)).key(14, ModelFx.pose().scale(1.5f).spin(30), ModelFx.Ease.OUT), at, sl.getRandom().nextFloat() * 360, 0, 0);
            facing(sl, RING_VOID.color(tint(240, 0xB388FF)).scale(4.6f * k).lifetime(16).fade(0, 10).key(0, ModelFx.pose().scale(0.15f)).key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at);
            flatRing(sl, RING_SHOCK_FLAT.color(tint(240, 0xB388FF)), target.position(), 3.4 * k, 16, 0);
            ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).color(0xFFE3D2FF).endColor(0x006A3FD0).size(0.13f), at, 18, 0.08, 0.36);
            if (!dies) return;
            Later.run(sl, 14, () -> {                                                             // it goes out: nothing is left but an outline of ash
                facing(sl, RING_THIN.color(tint(230, 0xB388FF)).scale(3.4f * k).lifetime(8).key(0, ModelFx.pose().scale(1f)).key(8, ModelFx.pose().scale(0.05f), ModelFx.Ease.IN), at);
                ParticleShapes.burst(sl, ASH.color(0xFFB9A8DD), at, 14, 0.02, 0.1);
            });
        });
    }

    // =========================
    // I Think, Therefore I Am
    // =========================

    /** Someone is thought into being: a pencil draws them from the head down, line by line; then they stand there. */
    static void thereAppears(ServerLevel sl, LivingEntity body) {
        ParticleShapes.modelOnTurning(sl, fits(DRAWN, body).tag(THERE).lifetime(54).fade(0, 18).key(0, ModelFx.pose().frame(0)).key(26, ModelFx.pose().frame(4)).key(36, ModelFx.pose()).key(54, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).unseenByWearer(), body, Vec3.ZERO, 0, 0, 0);
        Later.times(sl, 0, 3, 8, i -> {                                                          // the point of the pencil
            Vec3 at = body.position().add(Vec3.directionFromRotation(0, i * 100).scale(body.getBbWidth() * 0.7)).add(0, body.getBbHeight() * (1 - i / 8.0), 0);
            ParticleShapes.slashBetween(sl, PENCIL.lifetime(9), at, at.add(SpellFx.jitter(0.6)));
            ParticleShapes.spawn(sl, MOTE.size(0.06f), at, SpellFx.jitter(0.02));
        });
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(210, LILAC)), body.position(), 1.6 * wide(body), 34, 0);
        Later.run(sl, 26, () -> {
            if (body.level() != sl) return;
            flatRing(sl, RING_SOUND_FLAT.color(tint(210, VOICE)), body.position(), 1.9 * wide(body), 14, 0);
            ParticleShapes.burst(sl, GLYPHS, beside(sl, body, 0.9), 5, 0.03, 0.1);
        });
        play(sl, body.position(), "thought_body", 1f, 1f);
    }

    /** Thoughts drift off it: a letter, a line that was not needed. */
    static void thereLives(ServerLevel sl, LivingEntity body) {
        ParticleShapes.spawn(sl, GLYPHS.size(0.08f), beside(sl, body, 0.95), new Vec3(0, 0.05, 0).add(SpellFx.jitter(0.03)));
        ParticleShapes.spawn(sl, MOTE.size(0.05f), beside(sl, body, 0.5), new Vec3(0, 0.03, 0));
        if (sl.getRandom().nextInt(3) == 0) {
            Vec3 at = beside(sl, body, 0.3 + 0.5 * sl.getRandom().nextDouble());
            ParticleShapes.slashBetween(sl, PENCIL.color(0xB0DAD5F0).width(0.1f), at, at.add(SpellFx.jitter(0.35)).add(0, 0.2, 0));
        }
    }

    /** It is not thought any more: the outline stands for a moment, and undraws itself. */
    static void thereGone(ServerLevel sl, Vec3 at) {
        outline(sl, DRAWN.lifetime(20).fade(0, 4).key(0, ModelFx.pose().frame(4)).key(20, ModelFx.pose().frame(0).up(0.25f), ModelFx.Ease.IN), at, sl.getRandom().nextFloat() * 360);
        ParticleShapes.burst(sl, GLYPHS, at.add(0, 1.1, 0), 9, 0.03, 0.12);
        flatRing(sl, RING_THIN_FLAT.color(tint(190, LILAC)), at, 1.6, 14, 0);
        play(sl, at, "never_there", 0.7f, 1.2f);
    }

    /** Which of the two is thinking has changed: an outline at both ends, a line of thought between them. */
    static void tradePlaces(ServerLevel sl, Vec3 one, Vec3 other) {
        for (int i = 0; i < 2; i++) {
            Vec3 at = i == 0 ? one : other, to = i == 0 ? other : one;
            float yaw = Spells.yawOf(to.subtract(at).multiply(1, 0, 1).add(0, 0, 0.001));
            outline(sl, DRAWN.lifetime(16).fade(0, 10).key(0, ModelFx.pose().frame(4).scale(1.05f)).key(16, ModelFx.pose().scale(1.35f), ModelFx.Ease.OUT), at, yaw);
            flatRing(sl, RING_SOUND_FLAT.color(tint(225, i == 0 ? LILAC : VOICE)), at, 2.2, 14, 0);
            ParticleShapes.burst(sl, GLYPHS.color(i == 0 ? LILAC : VOICE), at.add(0, 2.3, 0), 6, 0.03, 0.13);
            written(sl, LINE_WORDS, at.add(0, 0.9 + i * 0.5, 0), to.add(0, 0.9 + i * 0.5, 0), 0.32f, tint(225, i == 0 ? LILAC : VOICE), Math.max(2, at.distanceTo(to) / 6), 7);
        }
        play(sl, one, "trade_places", 1f, 1f);
        play(sl, other, "trade_places", 1f, 1f);
    }

    // =========================
    // You Are Only a Thought
    // =========================

    /** It grows thin: only a dotted line says where it is, and bits of it are rubbed out again and again. */
    static void onlyAThought(ServerLevel sl, LivingEntity target, int ticks) {
        ModelFx outline = dotted(target).tag(THOUGHT).unseenByWearer().lifetime(ticks).fade(10, 6);
        for (int t = 0; t + 15 <= Math.min(ticks, 440); t += 15) outline = outline.during(t, t + 15, ModelFx.pose().alpha(t / 15 % 2 == 0 ? 0.55f : 1f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, outline, target, Vec3.ZERO, 0, 0, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(190, LILAC)), target.position(), 1.6 * wide(target), 16, 0);
        scribbles(sl, target, 5, 0xF0DAD5F0);
        Later.repeat(sl, 20, ticks - 6, t -> {
            if (target.level() != sl || !target.isAlive()) return false;
            scribbles(sl, target, 2 + 3 * t / Math.max(1, ticks), tint(230, 0xDAD5F0));               // the less time is left, the harder it is rubbed
            for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, ASH.color(0xFFC9C4E4).size(0.05f), beside(sl, target, 0.2 + 0.3 * i), SpellFx.jitter(0.05));
            return true;
        });
        play(sl, target.position(), "only_a_thought", 1.1f, 1f);
    }

    /** Someone beside it knows it is real: a warm line from heart to heart, and the outline there is whole. */
    static void believedIn(ServerLevel sl, LivingEntity target, LivingEntity believer) {
        Vec3 from = chest(believer), to = chest(target);
        ParticleShapes.slashBetween(sl, THREAD.color(tint(230, VOICE)).width(0.07f).lifetime(16), from, to);
        written(sl, LINE_WORDS, from, to, 0.2f, tint(200, 0xFFE3A8), Math.max(0.5, from.distanceTo(to) / 8), 8);
        flatRing(sl, RING_THIN_FLAT.color(tint(200, 0xFFE3A8)), target.position(), 1.1 * wide(target), 16, 4);
        ParticleShapes.spawn(sl, MOTE.size(0.09f), beside(sl, target, 0.7), new Vec3(0, 0.04, 0));
    }

    /** It was never there: quick strokes rub it out from the head down, shavings fall, an empty outline stays for a moment. */
    static void neverThere(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, THOUGHT);
        Vec3 feet = target.position();
        double h = target.getBbHeight(), w = Math.max(0.4, target.getBbWidth() * 0.8);
        float yaw = target.yBodyRot;
        for (int i = 0; i < 9; i++) {                                                             // to and fro, as with a rubber
            Vec3 side = Vec3.directionFromRotation(0, yaw + 90 + (i % 3 - 1) * 35).scale(i % 2 == 0 ? w : -w), at = feet.add(0, h * (1 - i / 9.0), 0);
            ParticleShapes.slashBetween(sl, PENCIL.color(0xFFF4F1FF).width(0.34f).delay(i).lifetime(9), at.add(side), at.subtract(side).add(0, -h / 9, 0));
        }
        outline(sl, dotted(target).delay(6).lifetime(44).fade(3, 26).key(0, ModelFx.pose().up(0)).key(44, ModelFx.pose().up(0.18f)), feet, yaw);
        Later.times(sl, 0, 3, 4, i -> {
            for (int n = 0; n < 5; n++) ParticleShapes.spawn(sl, ASH.color(0xFFDAD5F0), feet.add(SpellFx.jitter(w)).add(0, h * (0.9 - 0.25 * i), 0), SpellFx.jitter(0.05));
        });
        flatRing(sl, RING_THIN_FLAT.color(tint(210, LILAC)), feet, 2 * wide(target), 26, 8);
        play(sl, feet, "never_there", 1.3f, 1f);
    }

    // =========================
    // Materialism
    // =========================

    /** Everything that is not matter goes: a measured grey floor, iron plates round it, plumb lines that hang dead straight. */
    static void materialism(ServerLevel sl, Vec3 centre, double radius, int ticks) {
        int comes = 12, count = Mth.clamp((int) Math.round(radius * 1.1), 6, 16);
        ParticleShapes.model(sl, FLOOR.scale((float) Math.min(radius, WIDEST_FLOOR / 2)).lifetime(ticks).fade(6, 12).key(0, ModelFx.pose().scale(0.1f)).key(comes, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), centre.add(0, 0.03, 0), 0, 0, 0);
        int stays = Math.min(80, ticks);
        Later.times(sl, 4, 36, Math.max(1, (ticks - 40) / 36), i -> {                             // a line begins to fade before its time is up: the next one is drawn over it
            ring(sl, ARC_TAPE.color(tint(235, IRON)).width(0.55f).lifetime(stays), centre, radius);
            if (radius > WIDEST_FLOOR / 2) ring(sl, ARC_GREY.color(tint(150, 0xB4B6BC)).width((float) (radius - WIDEST_FLOOR / 2 + 1.4)).lifetime(stays), centre, (radius + WIDEST_FLOOR / 2 - 0.4) / 2);
        });
        for (int i = 0; i < count; i++) {
            float a = 360f * i / count;
            Vec3 at = onFloor(sl, centre, centre.add(Vec3.directionFromRotation(0, a).scale(radius)));
            ParticleShapes.model(sl, PLATE.delay(i % 2 * 2).lifetime(ticks).fade(0, 4).key(0, ModelFx.pose().up(-1.3f)).key(comes - 3, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(ticks - 10, ModelFx.pose()).key(ticks, ModelFx.pose().up(-1.3f), ModelFx.Ease.IN), at, a, 0, 0);
        }
        for (int i = 0; i < 5; i++) {                                                             // they swing once, and then never again
            Vec3 at = centre.add(Vec3.directionFromRotation(0, 40 + i * 72).scale(radius * (i % 2 == 0 ? 0.55 : 0.32)));
            ModelFx line = PLUMB.scale(1.5f).delay(4 + i * 2).lifetime(ticks - 14).fade(4, 6).key(0, ModelFx.pose().up(1.5f).roll(14)).key(8, ModelFx.pose().up(0).roll(-9), ModelFx.Ease.OUT).key(16, ModelFx.pose().roll(5), ModelFx.Ease.IN_OUT).key(24, ModelFx.pose().roll(0), ModelFx.Ease.OUT);
            ParticleShapes.model(sl, line, onFloor(sl, centre, at).add(0, 5.25, 0), i * 50, 0, 0);
        }
        Later.times(sl, 2, 4, 3, i -> ParticleShapes.ring(sl, DUST, centre.add(0, 0.3, 0), radius * (0.35 + 0.3 * i), 9, 0.06));
        fronts(sl, centre, radius, tint(200, IRON), 14, 4, 0.5f);
        play(sl, centre, "materialism", 1.8f, 1f);
    }

    /** The floor there, no more than a few blocks higher or lower than the middle. */
    private static Vec3 onFloor(ServerLevel sl, Vec3 centre, Vec3 at) {
        LivingEntity near = null;
        for (var one : sl.players()) if (near == null || one.distanceToSqr(centre) < near.distanceToSqr(centre)) near = one;
        if (near == null) return at;
        Vec3 ground = Spells.groundAt(near, sl, at.add(0, 0.5, 0));
        return Math.abs(ground.y - centre.y) > 3 ? at : ground;
    }

    /** What was a power is a handful of dust. */
    static void materialismHolds(ServerLevel sl, Vec3 at) {
        ParticleShapes.burst(sl, DUST, at, 12, 0.03, 0.14);
        facing(sl, RING_THIN.color(tint(220, IRON)).scale(1.3f).lifetime(10).fade(0, 6).key(0, ModelFx.pose().scale(1f)).key(10, ModelFx.pose().scale(0.2f), ModelFx.Ease.IN), at);
        play(sl, at, "fizzle", 0.8f, 1f);
    }

    /** The world shuts on them like an iron plate, and they are elsewhere. */
    static void expelled(ServerLevel sl, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        float yaw = Spells.yawOf(way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way);
        ParticleShapes.model(sl, PLATE.scale(2.3f).lifetime(20).fade(0, 7).key(0, ModelFx.pose().forward(-2.6f).up(-0.4f)).key(5, ModelFx.pose().forward(0.2f).up(0), ModelFx.Ease.IN).key(8, ModelFx.pose().forward(-0.15f)).key(20, ModelFx.pose().up(-1.2f), ModelFx.Ease.IN), from, yaw, 0, 0);
        ParticleShapes.slashBetween(sl, TAPE_LINE.color(tint(240, IRON)).width(0.5f).delay(4).sweep(4).lifetime(16), from.add(0, 1, 0), to.add(0, 1, 0));
        Later.run(sl, 5, () -> {
            ParticleShapes.burst(sl, DUST, from.add(0, 0.9, 0), 14, 0.06, 0.28);
            flatRing(sl, RING_SHOCK_FLAT.color(tint(230, IRON)), from, 2.6, 12, 0);
        });
        Later.run(sl, 8, () -> {
            outline(sl, DOTTED.color(0xFFC9CBD0).lifetime(18).fade(0, 12).key(0, ModelFx.pose().scale(1.3f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.IN), to, yaw);
            flatRing(sl, RING_THIN_FLAT.color(tint(230, IRON)), to, 2.4, 16, 0);
            ParticleShapes.ring(sl, DUST, to.add(0, 0.2, 0), 0.6, 10, 0.12);
        });
        play(sl, from, "expelled", 1.4f, 1f);
    }

    // =========================
    // Zeno's Step
    // =========================

    /** Five rings of measuring tape go with them, each half as far as the last; a tortoise walks the third, and an arrow hangs in the air. */
    static void zeno(ServerLevel sl, LivingEntity caster, int ticks) {
        ModelFx rings = TAPES.scale(8f).lifetime(ticks).fade(0, 8).key(0, ModelFx.pose().scale(0.03f)).key(6, ModelFx.pose().scale(0.5f), ModelFx.Ease.OUT).key(12, ModelFx.pose().scale(0.75f), ModelFx.Ease.OUT).key(18, ModelFx.pose().scale(0.875f), ModelFx.Ease.OUT).key(24, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .key(ticks - 8, ModelFx.pose()).key(ticks, ModelFx.pose().scale(0.03f), ModelFx.Ease.IN);                                      // it, too, first goes half the way
        ParticleShapes.modelOn(sl, rings, caster, new Vec3(0, 0.05, 0), sl.getRandom().nextInt(8) * 45, 0, 0);
        double around = 3.1;
        float size = 0.85f;
        ModelFx walker = TORTOISE.scale(size).pivot(8 + (float) around * 16 / size, 0, 8).spin(0.9f).lifetime(ticks).fade(4, 6).during(0, 0, ModelFx.pose().scale(0.4f)).during(14, 24, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        for (int t = 0; t < ticks; t += 24) walker = walker.key(t, ModelFx.pose().frame(0)).key(Math.min(ticks, t + 24), ModelFx.pose().frame(4f * Math.min(1, (ticks - t) / 24f)));
        ParticleShapes.modelOn(sl, walker, caster, new Vec3(0, 0.06, 0), 0, 0, 0);
        ModelFx arrow = ARROW_STILL.scale(0.75f).lifetime(ticks).fade(2, 6).aura(tint(60, TAPE), 0.03f, 2).key(0, ModelFx.pose().forward(-8f)).key(8, ModelFx.pose().forward(-6f), ModelFx.Ease.OUT).key(18, ModelFx.pose().forward(-5f), ModelFx.Ease.OUT).key(34, ModelFx.pose().forward(-4.5f), ModelFx.Ease.OUT)
                .key(60, ModelFx.pose().forward(-4.25f), ModelFx.Ease.OUT).key(110, ModelFx.pose().forward(-4.12f), ModelFx.Ease.OUT);
        ParticleShapes.modelOn(sl, arrow, caster, new Vec3(0, 1.35, 0), caster.getYRot() + 120, 0, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(220, TAPE)), caster.position(), 7, 24, 0);
        ParticleShapes.ring(sl, MOTE.color(0xFFF2DFAE), caster.position().add(0, 0.2, 0), 4, 10, 0.02);
        play(sl, caster.position(), "zeno", 1.2f, 1f);
    }

    /** What comes at them slows and slows; where it was a moment ago it can still be seen. */
    static void zenoHolds(ServerLevel sl, Entity thing) {
        Vec3 at = thing.position();
        if (thing instanceof LivingEntity body && upright(body)) {
            outline(sl, fits(DRAWN, body).color(0xFFF2DFAE).lifetime(14).fade(0, 12).key(0, ModelFx.pose().frame(4).alpha(0.7f)), at, body.yBodyRot);
        } else {
            double h = Math.max(0.3, thing.getBbHeight() * 0.5);
            facing(sl, RING_THIN.color(tint(210, TAPE)).scale(Math.max(0.6f, thing.getBbWidth() * 1.2f)).lifetime(14).fade(0, 10).key(0, ModelFx.pose().scale(1f)).key(14, ModelFx.pose().scale(0.5f), ModelFx.Ease.OUT), at.add(0, h, 0));
        }
        flatRing(sl, RING_THIN_FLAT.color(tint(170, TAPE)), at, Math.max(0.7, thing.getBbWidth()), 12, 0);
        ParticleShapes.spawn(sl, MOTE.color(0xFFF2DFAE).size(0.06f), at.add(0, thing.getBbHeight() + 0.2, 0), new Vec3(0, 0.02, 0));
        play(sl, at, "zeno_holds", 0.35f, 1f);
    }

    // =========================
    // Stoicism
    // =========================

    /** The mask lies round the front of a player's head, 8 units wide; on others it grows with the body. */
    private static ModelFx onFace(ModelFx mask, LivingEntity on) {
        return mask.scale(Mth.clamp(on instanceof Player || upright(on) ? on.getBbHeight() / 1.8f : on.getBbHeight() / 1.2f, 0.5f, 4f));
    }

    /** How far ahead of the middle of a body its head is (blocks): not at all for what stands upright. */
    private static float ahead(LivingEntity on) {
        return upright(on) ? 0 : on.getBbWidth() * 0.75f;
    }

    /** A calm face of marble comes down before theirs. Nothing shows on it. */
    static void stoicism(ServerLevel sl, LivingEntity target, int ticks) {
        NOTED.put(target.getUUID(), 0);
        clearStoic(sl, target);
        ParticleShapes.modelOnHead(sl, onFace(MASK, target).tag(STOIC).lifetime(ticks + 30).fade(0, 0).aura(tint(35, LILAC), 0.03f, 2).key(0, ModelFx.pose().forward(1.1f + ahead(target)).up(0.5f).scale(0.3f)).key(10, ModelFx.pose().scale(1.05f).forward(0.35f + ahead(target)).up(0.05f), ModelFx.Ease.OUT)
                .key(16, ModelFx.pose().forward(ahead(target)).up(0).scale(1f), ModelFx.Ease.IN), target, 0, 0, 0, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(220, 0xE8E4F4)), target.position(), 1.7 * wide(target), 24, 6);
        Later.run(sl, 16, () -> {
            if (target.level() != sl) return;
            showOn(sl, target, RING_THIN.color(tint(190, 0xE8E4F4)).scale(1.5f * signSize(target)).lifetime(12).fade(0, 8).key(0, ModelFx.pose().scale(0.4f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), new Vec3(0, target.getBbHeight() * 0.88, 0));
        });
        play(sl, target.position(), "stoicism", 1.1f, 1f);
    }

    /** The blow is only written down: one more stroke over their head, the fifth across. */
    static void stoicismNotes(ServerLevel sl, LivingEntity target) {
        int count = NOTED.merge(target.getUUID(), 1, Integer::sum), shown = (count - 1) % 5 + 1;
        ParticleShapes.clearModels(sl, target, TALLIES);
        showOn(sl, target, TALLY.tag(TALLIES).scale(0.62f * signSize(target)).lifetime(40).fade(0, 10).key(0, ModelFx.pose().frame(shown).scale(1.35f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), over(target, 0.5));
        ParticleShapes.spawn(sl, MARK, beside(sl, target, 0.8), new Vec3(0, 0.05, 0).add(SpellFx.jitter(0.05)));
        play(sl, target.position(), "zeno_holds", 0.25f, 1.5f);
    }

    /** It is over: the mask cracks from top to bottom and falls, and the bill for all of it rolls open. */
    static void stoicismDue(ServerLevel sl, LivingEntity target, int ticks) {
        int cracks = 12, marks = NOTED.getOrDefault(target.getUUID(), 0);
        NOTED.remove(target.getUUID());
        clearStoic(sl, target);
        ParticleShapes.modelOnHead(sl, onFace(MASK, target).lifetime(cracks).fade(0, 0).key(0, ModelFx.pose().forward(ahead(target)).frame(0)).key(cracks - 2, ModelFx.pose().frame(2), ModelFx.Ease.IN), target, 0, 0, 0, 0);
        ParticleShapes.modelOnHead(sl, onFace(SHARDS, target).delay(cracks).lifetime(18).fade(0, 6).key(0, ModelFx.pose().forward(ahead(target)).frame(0)).key(18, ModelFx.pose().frame(1).up(-0.9f), ModelFx.Ease.IN), target, 0, 0, 0, 0);
        int stays = Mth.clamp(ticks, 30, 160);
        ModelFx bill = BILL.scale(0.62f * signSize(target)).lifetime(stays).fade(2, 8).key(0, ModelFx.pose().frame(0).up(0.3f)).key(cracks, ModelFx.pose().up(0)).key(cracks + 14, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BOUNCE);
        float side = target.getBbWidth() * 0.5f + 0.75f;
        for (ServerPlayer viewer : sl.players()) {                                                         // beside them, not before them
            if (viewer.distanceToSqr(target) < 96 * 96) showOnFor(viewer, target, bill.during(0, 0, ModelFx.pose().right(side)), new Vec3(0, target.getBbHeight() * 1.12, 0));
        }
        Later.run(sl, cracks, () -> {
            if (target.level() != sl) return;
            ParticleShapes.burst(sl, EverlastingFxForms.CHIP, brow(target), 12, 0.05, 0.2);
            for (int i = 0; i < Math.min(8, marks); i++) ParticleShapes.spawn(sl, MARK.color(0xFFE85A68).size(0.13f), beside(sl, target, 1.0), SpellFx.jitter(0.12));
            flatRing(sl, RING_SHOCK_FLAT.color(tint(225, RED_SCRIPT)), target.position(), 1.8 * wide(target), 14, 0);
        });
        play(sl, target.position(), "stoicism_due", 1.2f, 1f);
    }

    private static void clearStoic(ServerLevel sl, LivingEntity target) {
        for (String tag : new String[]{STOIC, TALLIES}) ParticleShapes.clearModels(sl, target, tag);
    }

    // =========================
    // Nihilism
    // =========================

    /** One breath, and there is no colour in the circle: the grey runs out from their feet, hollow rings rise and go out, ash comes down. */
    static void nihilism(ServerLevel sl, LivingEntity caster, double radius) {
        Vec3 at = caster.position();
        ParticleShapes.model(sl, VEIL.scale((float) Math.min(radius, WIDEST_FLOOR / 2)).lifetime(76).fade(2, 34).spin(0.15f).key(0, ModelFx.pose().scale(0.06f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at.add(0, 0.04, 0), 0, 0, 0);
        SlashFx ink = ARC_INK.color(tint(210, 0x8E8E94));
        for (int i = 1; i <= 6; i++) ring(sl, ink.width(1.1f).delay(i * 2).lifetime(34 - i * 2), at, radius * i / 6);
        ring(sl, ARC_SOUND.color(0xF0FFFFFF).width(0.8f).delay(12).lifetime(24), at, radius);
        for (int i = 0; i < 7; i++) {
            Vec3 spot = i == 0 ? at : at.add(Vec3.directionFromRotation(0, i * 60 + 15).scale(radius * 0.55));
            ParticleShapes.model(sl, HOLLOW.color(tint(225, 0xE4E3EA)).scale(i == 0 ? 4.4f : 2.2f).delay(4 + i).lifetime(38).fade(3, 22).key(0, ModelFx.pose().scale(0.3f)).key(38, ModelFx.pose().scale(1f).up(i == 0 ? 0.7f : 1.6f).roll(i == 0 ? 0 : i % 2 == 0 ? 14 : -14), ModelFx.Ease.OUT), spot.add(0, 0.2, 0), i * 50, 0, 0);
        }
        Later.times(sl, 10, 4, 6, i -> {
            for (int n = 0; n < 6; n++) {
                double a = sl.getRandom().nextDouble() * Math.TAU, r = radius * Math.sqrt(sl.getRandom().nextDouble());
                ParticleShapes.spawnFar(sl, ASH.size(0.13f), at.add(Math.cos(a) * r, 2.4 + sl.getRandom().nextDouble() * 1.6, Math.sin(a) * r), SpellFx.jitter(0.02));
            }
        });
        play(sl, at, "nihilism", 2f, 1f);
    }

    /** Every blessing on it is a ring for a moment, turns grey, tips and falls off as ash; one hollow ring stays over its head. */
    static void nihilismOn(ServerLevel sl, LivingEntity target, int ticks) {
        double h = target.getBbHeight();
        float w = Math.max(1.1f, target.getBbWidth() * 1.9f);
        for (int i = 0; i < 3; i++) {
            ParticleShapes.modelOn(sl, HOLLOW.color(tint(235, i == 0 ? 0xF6EFD6 : i == 1 ? 0xE2DAF6 : 0xD8E6EC)).scale(w * (1 + 0.12f * i)).unseenByWearer().delay(i * 4).lifetime(24).fade(2, 8).spin(3)
                    .key(0, ModelFx.pose().scale(1.15f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(24, ModelFx.pose().up((float) (-h * (0.3 + 0.25 * i))).roll(i % 2 == 0 ? 26 : -22).scale(1.3f), ModelFx.Ease.IN), target, new Vec3(0, h * (0.36 + 0.26 * i), 0), i * 90, 0, 0);
        }
        Later.times(sl, 6, 4, 4, i -> {
            for (int n = 0; n < 4; n++) ParticleShapes.spawn(sl, ASH, beside(sl, target, 0.9 - 0.2 * i), SpellFx.jitter(0.05));
        });
        ParticleShapes.clearModels(sl, target, NOTHING);
        ParticleShapes.modelOn(sl, HOLLOW.tag(NOTHING).color(tint(190, ASHEN)).scale(0.85f * Mth.clamp(wide(target), 0.8f, 2.5f)).unseenByWearer().delay(18).lifetime(Math.max(20, ticks - 18)).fade(8, 14).spin(-0.8f), target, over(target, 0.12), 0, 6, 4);
        flatRing(sl, RING_VOID_FLAT.color(tint(200, 0x77767E)), target.position(), 1.6 * wide(target), 30, 0);
    }
}
