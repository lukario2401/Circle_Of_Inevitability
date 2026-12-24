package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.Sign;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxForms.GULLET;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxForms.thrownUp;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxLayer.DOME;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxLayer.MADE_FOR;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxRules.RAYS;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxRules.thing;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.*;

/**
 * Looks and sounds of key 7 and Sequence 0 of the Tail Devourer Pathway. The abilities only call these. Here: The Vortex, Devour the Place, Chaos Gastric Juices,
 * Digest Your Own Mind, Convergence, Hunger and Swallow Your Own Tail. The rules and concepts are in TailDevourerFxRules, The Third Layer in TailDevourerFxLayer; what
 * both are made of (signs in the sky, lines over 96 blocks) in TailDevourerFxSky. The models are drawn by tools/model_gen/tail_devourer/things.py and feast.py;
 * /taildevourerfxhighest shows every display (TailDevourerFxHighestPreview).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxHighest {
    private TailDevourerFxHighest() {}

    // =========================
    // The models
    // =========================
    private static final ModelFx CONE = lying("highest/wind_cone"), BALL = solid("highest/ball_of_all").pivot(8, 16, 8), SHED_LEFT = solid("highest/shed_left"), SHED_RIGHT = solid("highest/shed_right");
    private static final ModelFx POOL = lying("higher/juice_pool"), RING_BODY = solid("higher/ring_body"), RING_GLOW = lying("higher/ring_glow"), RING_HEAD = solid("higher/ring_head").frames(3).smooth(), RING_EYES = lying("higher/ring_eyes").frames(3).smooth();

    // =========================
    // Numbers
    // =========================
    // The Vortex
    /** A breath of wind every so many ticks, so long on its way; the cone it fills (as TailDevourerDevouring.VORTEX_ANGLE); the model is so long. */
    private static final int BREATH = 7, INWARD = 18, HUMS = 40;
    private static final double ANGLE = 25;
    private static final float CONE_LONG = 4, GAPE = 1.05f;
    // Devour the Place
    private static final int STANDS = 12;
    // Chaos Gastric Juices
    private static final int POOLS = 30;
    // Digest Your Own Mind
    private static final int MIND_BITE = 8;
    // Convergence and Hunger
    private static final int MEETS = 12, EYES_OPEN = 10, LOOKS_IN = 160;
    private static final double BALL_UP = 7;
    private static final float BALL_SIZE = 2.9f;
    /** Threads to the ball: everything there is, in the colours of its yarn. */
    private static final int[] YARN = {0xC03048, 0xF2EAD8, 0x3F9A58, 0xE0A840, 0x4060C0, 0x8A3A9A, 0xE07A4A};
    // Swallow Your Own Tail
    private static final int[] TAIL_BITES = {20, 40, 60, 80, 100};
    private static final float RING = 0.62f, OWN_RING = 0.5f;
    private static final int GOLD = 0xFFC060, HEART = 12;

    /** Somebody whose mouth is a vortex: since when, and when it was last heard and seen to. */
    private static final class Whirl {
        long begun, last;
        int ticks;
    }

    private static final Map<UUID, Whirl> WHIRLS = new HashMap<>();
    /** Whose Convergence or Hunger is seen now: a newer one takes the place of the old. */
    private static final Map<UUID, Integer> BALLS = new HashMap<>(), FAMINES = new HashMap<>();
    private static int count;

    @SubscribeEvent
    public static void onTailDevourerFxHighestServerStops(ServerStoppingEvent event) {
        WHIRLS.clear();
        BALLS.clear();
        FAMINES.clear();
    }

    /** Every colour there is, one after another. */
    private static int everyColour(double turn) {
        return Mth.hsvToRgb((float) Mth.frac(turn), 0.5f, 1f);
    }

    private static boolean isHere(LivingEntity one, ServerLevel sl) {
        return one.isAlive() && one.level() == sl;
    }

    // =========================
    // Eat a Rule, Eat a Concept (TailDevourerFxRules)
    // =========================

    /** Rule ids as in TailDevourerRules: light fire gravity healing edges armour shots passage, emotions memories spirit consciousness day_night good_evil order disaster. */
    static void ruleEaten(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
        TailDevourerFxRules.eaten(caster, sl, at, radius, rule, rgb);
    }

    /** Eaten from one alone. */
    static void ruleTaken(LivingEntity caster, LivingEntity target, ServerLevel sl, String rule, int rgb) {
        TailDevourerFxRules.taken(caster, target, sl, rule, rgb);
    }

    /** Every second while it is gone. */
    static void ruleMissing(ServerLevel sl, Vec3 at, double radius, String rule, int rgb) {
        TailDevourerFxRules.missing(sl, at, radius, rule, rgb);
    }

    static void ruleReturns(ServerLevel sl, Vec3 at, String rule, int rgb) {
        TailDevourerFxRules.returns(sl, at, rule, rgb);
    }

    /** Served back, once. */
    static void ruleServed(LivingEntity caster, ServerLevel sl, Vec3 at, String rule, int rgb) {
        TailDevourerFxRules.served(caster, sl, at, rule, rgb);
    }

    // =========================
    // The Vortex
    // =========================

    /** The mouth goes on opening: a hole full of teeth that turns, wider than whoever wears it, and a dark behind it that has no back. */
    static void vortexOpens(LivingEntity caster, ServerLevel sl, int ticks) {
        Whirl whirl = new Whirl();
        whirl.begun = whirl.last = sl.getGameTime();
        WHIRLS.put(caster.getUUID(), whirl);
        float k = GAPE * signSize(caster);
        double down = -(caster.getBbHeight() - caster.getEyeHeight()) - 0.1;
        ModelFx mouth = GULLET.scale(k, k, k * 0.42f).tag("td_vortex").lifetime(ticks + 40).fade(1, 4).during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 4, ModelFx.pose().scale(1.2f), ModelFx.Ease.OUT_BACK).during(4, 9, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT)
                .during(0, ticks + 40, ModelFx.pose().roll(7f * (ticks + 40))).during(0, 0, ModelFx.pose().forward(0.55f * wide(caster)));
        for (int t = 14; t + 12 < ticks; t += 14) mouth = mouth.during(t, t + 6, ModelFx.pose().scale(1.1f), ModelFx.Ease.IN_OUT).during(t + 6, t + 12, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnHead(sl, mouth.unseenByWearer(), caster, down, 0, 0, 0);
        inView(caster, mouthAround(ticks, 3.9f, 3.1f).tag("td_vortex"));
        play(sl, mouth(caster), "vortex_opens", 1.2f, 1f);
        Later.run(sl, 4, () -> {
            if (!isHere(caster, sl)) return;
            Vec3 way = caster.getLookAngle();
            for (int i = 0; i < 3; i++) ringFacing(sl, ROUND_WAVE.color(tint(220 - 40 * i, WINE)).width(0.6f).delay(i * 2).lifetime(9), mouth(caster).add(way.scale(1.5 + 1.6 * i)), way, 1.4 + 0.9 * i);
            if (!(caster instanceof Player)) leak(sl, mouth(caster), 0.6, 10);
        });
    }

    /** Every tick: everything before it is wind now, and the wind goes in. */
    static void vortex(LivingEntity caster, ServerLevel sl, double reach) {
        Whirl whirl = WHIRLS.computeIfAbsent(caster.getUUID(), id -> new Whirl());
        whirl.last = sl.getGameTime();
        int t = whirl.ticks++;
        RandomSource random = sl.getRandom();
        if (t % HUMS == 0) play(sl, mouth(caster), "vortex", 1f, 1f);
        if (t % BREATH == 0) breath(caster, sl, (float) reach, t / BREATH);
        if (t % 3 == 0) {                                                                         // what lies about comes along
            Vec3 way = Vec3.directionFromRotation(caster.getXRot() + (random.nextFloat() - 0.5f) * 30, caster.getYRot() + (random.nextFloat() * 2 - 1) * (float) ANGLE);
            Vec3 from = Spells.groundAt(caster, sl, caster.position().add(way.multiply(1, 0, 1).normalize().scale(4 + random.nextDouble() * (reach * 0.6))).add(0, 1, 0)).add(0, 0.4 + random.nextDouble() * 2, 0);
            swallowed(sl, from, caster, t % 2 == 0 ? TailDevourerFxHigher.groundColour(sl, from.add(0, -0.4, 0)) : t % 9 == 0 ? BONE : 0xB8A4A8, 1, 9);
            TailDevourerFxHigher.grounds(sl, from.add(0, -0.4, 0), 1.2, 3, 0.1);
        }
    }

    /** One breath: a cone of wind as long as the mouth reaches, drawn into its own tip. */
    private static void breath(LivingEntity caster, ServerLevel sl, float reach, int n) {
        float wide = (float) (reach * Math.tan(Math.toRadians(ANGLE)));
        double down = -(caster.getBbHeight() - caster.getEyeHeight()) - 0.14 * tall(caster);
        ModelFx wind = CONE.tag("td_vortex").color(tint(n % 2 == 0 ? 210 : 150, n % 3 == 0 ? 0xE8C0C8 : 0xF0E8E8)).scale(wide / 1.55f, wide / 1.55f, reach / CONE_LONG).lifetime(INWARD).fade(5, 3)
                .during(0, 0, ModelFx.pose().scale(1f).roll(n * 47)).during(0, INWARD, ModelFx.pose().scale(0.12f), ModelFx.Ease.IN).during(0, INWARD, ModelFx.pose().roll(n * 47 + 210));
        ParticleShapes.modelOnHead(sl, wind.unseenByWearer(), caster, down, 0, 0, 0);
        inView(caster, wind.color(tint(n % 2 == 0 ? 120 : 80, n % 3 == 0 ? 0xE8C0C8 : 0xF0E8E8)));         // from within: a turning ring round what they reach, nothing before the eye
    }

    /** It claps shut on nothing. */
    static void vortexShuts(LivingEntity caster, ServerLevel sl) {
        WHIRLS.remove(caster.getUUID());
        ParticleShapes.clearModels(sl, caster, "td_vortex");
        play(sl, mouth(caster), "vortex_shuts", 1.1f, 1f);
        float k = 1.5f * signSize(caster);
        double down = -(caster.getBbHeight() - caster.getEyeHeight()) - 0.1;
        ModelFx jaws = JAWS.scale(k).lifetime(13).fade(0, 6).key(0, ModelFx.pose().forward(0.35f).frame(4)).key(2, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(4, ModelFx.pose().frame(0.5f), ModelFx.Ease.OUT).key(6, ModelFx.pose().frame(0)).key(13, ModelFx.pose().scale(0.6f).forward(-0.2f), ModelFx.Ease.IN);
        ParticleShapes.modelOnHead(sl, jaws.unseenByWearer(), caster, down, 0, 0, 0);
        inView(caster, mouthAround(10, 3.4f, 0.8f));
        Later.run(sl, 2, () -> {
            Vec3 at = mouth(caster).add(caster.getLookAngle().scale(caster instanceof Player ? 2 : 0.8));
            ringFacing(sl, ROUND_WAVE.color(tint(220, BONE)).width(0.5f).lifetime(8), at, caster.getLookAngle(), 2.2);
            ParticleShapes.burst(sl, tinted(PUFF, 170, STEAM), at, 6, 0.06, 0.2);
        });
    }

    // =========================
    // Devour the Place
    // =========================

    /** Teeth as high as houses stand up round a place, lean over it, and close. Two seconds: whoever is quick runs out between them. */
    static void teethClose(ServerLevel sl, Vec3 at, double radius, int ticks) {
        float k = (float) radius / MADE_FOR;
        play(sl, at, "teeth_close", 1.1f, 1f);
        ParticleShapes.model(sl, closing(DOME.scale(k), ticks).during(0, 0, ModelFx.pose().up(-1.75f * k)).during(0, STANDS, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK), at.add(0, -0.35, 0), 0, 0, 0);
        teethRing(sl, at, radius * 0.97, 1.7f, ticks, 0);
        dark(sl, at, Math.min(5, radius * 0.4), ticks - STANDS + 1, STANDS);
        for (int i = 0; i < 3; i++) front(sl, at, radius * 0.96, 1, tint(190 + 30 * i, i % 2 == 0 ? WINE : COPPER), 1, STANDS + i * (ticks - STANDS - 10) / 3, 11);
        int ground = TailDevourerFxHigher.groundColour(sl, at);
        for (int i = 0; i < 8; i++) {
            Vec3 edge = TailDevourerFxSky.ground(sl, at.add(Vec3.directionFromRotation(0, i * 45 + 10).scale(radius)), 5);
            thrownUp(sl, edge, 0.65f, ground, 1 + i % 4, 20);
        }
        for (ServerPlayer viewer : watching(sl, at, radius + 48)) {
            if (viewer.distanceToSqr(at) < radius * radius) FogVeil.show(viewer, 0x1A0A12, 6, 46, ticks);         // it gets dark in there
        }
    }

    /** How the teeth of a dome move: open like a flower, upright, bent, shut at this tick. */
    private static ModelFx closing(ModelFx dome, int shut) {
        return dome.lifetime(shut + 2).fade(0, 2).during(0, 0, ModelFx.pose().frame(0)).during(STANDS, shut * 2 / 3, ModelFx.pose().frame(1.5f), ModelFx.Ease.IN_OUT).during(shut * 2 / 3, shut, ModelFx.pose().frame(4), ModelFx.Ease.IN);
    }

    /** There is nothing there any more, not even teeth. Then the air finds out, and falls in. */
    static void placeGone(ServerLevel sl, Vec3 at, double radius) {
        float k = (float) radius / MADE_FOR;
        play(sl, at, "place_gone", 1f, 1f);
        for (int half = 0; half < 2; half++) ParticleShapes.model(sl, DOME.scale(k).lifetime(8).fade(0, 1).key(0, ModelFx.pose().frame(4).scale(1f)).key(8, ModelFx.pose().scale(0.02f).spin(half == 0 ? 160 : -160), ModelFx.Ease.IN), at, 0, half * 180, 0);
        facing(sl, HOLE.scale((float) radius * 1.5f).lifetime(13).fade(1, 0).key(0, ModelFx.pose().scale(0.9f)).key(8, ModelFx.pose().scale(0.35f), ModelFx.Ease.IN).key(13, ModelFx.pose().scale(0.01f), ModelFx.Ease.OUT), at.add(0, 0.5, 0));
        for (ServerPlayer viewer : watching(sl, at, radius + 96)) {
            for (int i = 0; i < 3; i++) for (int side = 0; side < 2; side++)
                farArc(viewer, ROUND_WAVE.color(tint(200, i == 1 ? BONE : WINE)).width(1.6f).radius((float) radius * 1.7f).endRadius(0.4f).arc(212).sweep(1).delay(i * 3).lifetime(11), at.add(0, 1, 0), i * 60 + side * 180, i == 0 ? 0 : side == 0 ? -60 : 60);
        }
        for (int i = 0; i < 16; i++) {
            Vec3 from = at.add(Vec3.directionFromRotation(20 - 50 * (i % 3), i * 137.5f).scale(radius * 1.6));
            streak(sl, from, at.add(0, 0.5, 0).subtract(from), i % 3 == 0 ? BONE : 0xB8A8A8, 3f, 9 + i % 5, (i % 2 == 0 ? 3 : -3), 1.5f);
        }
        Later.run(sl, 13, () -> {
            front(sl, at.add(0, 0.5, 0), 0.4, radius * 1.4, tint(230, 0xF2E0D8), 1.2, 0, 12);
            for (ServerPlayer viewer : watching(sl, at, 128)) far(viewer, GLINT.color(tint(255, 0xFFFFFF)).size(2.6f).lifetime(9, 1), at.add(0, 0.6, 0), Vec3.ZERO);
            leak(sl, at.add(0, 0.5, 0), 1.4, 10);
        });
    }

    // =========================
    // Chaos Gastric Juices
    // =========================

    /** Their mouth runs over: every colour there is spreads over the ground, twenty blocks wide, and it is hungry. */
    static void juicesPour(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        RandomSource random = sl.getRandom();
        play(sl, at, "juices_pour", 1.3f, 1f);
        for (int i = 0; i < 14; i++) {                                                            // over their lips
            float yaw = caster.getYRot() + i * 26, far = 1.6f + 0.6f * (i % 4), high = 0.5f + 0.5f * (i % 3);
            ParticleShapes.model(sl, SHEEN_DROP.color(tint(255, blend(0.6f, 0xFFFFFF, everyColour(i / 14.0)))).scale(0.34f + 0.1f * (i % 3)).delay(i % 7).lifetime(16).fade(1, 3).during(0, 16, ModelFx.pose().forward(far)).during(0, 5, ModelFx.pose().up(high), ModelFx.Ease.OUT)
                    .during(5, 16, ModelFx.pose().up(-1.3f), ModelFx.Ease.IN).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(2)), chest(caster), yaw, 0, 0);
        }
        for (int i = 0; i < POOLS; i++) {
            double far = radius * 0.86 * Math.sqrt((i + 0.3) / POOLS);
            float wide = (float) Mth.clamp(4.4 + 0.18 * far + random.nextDouble() * 1.6, 3, 9);
            Vec3 spot = Spells.groundAt(caster, sl, at.add(Vec3.directionFromRotation(0, i * 137.5f).scale(far)).add(0, 1, 0)).add(0, 0.04 + 0.011 * (i % 7), 0);
            int comes = 3 + (int) (far * 1.1), stays = ticks - comes - random.nextInt(14);
            ModelFx pool = POOL.color(tint(235, blend(0.42f, 0xFFFFFF, everyColour(i * 0.618)))).scale(wide / 2.5f).delay(comes).lifetime(stays).fade(3, 26).during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                    .during(0, stays, ModelFx.pose().spin((i % 2 == 0 ? 0.55f : -0.55f) * stays));
            for (int t = 20 + i % 9; t + 30 < stays - 20; t += 30) pool = pool.during(t, t + 15, ModelFx.pose().scale(1.07f), ModelFx.Ease.IN_OUT).during(t + 15, t + 30, ModelFx.pose().scale(0.97f), ModelFx.Ease.IN_OUT);
            ParticleShapes.model(sl, pool.during(stays - 24, stays, ModelFx.pose().scale(0.3f), ModelFx.Ease.IN), spot, random.nextInt(360), 0, 0);
        }
        Later.run(sl, 3, () -> {
            for (int i = 0; i < 4; i++) front(sl, at, 1, radius * (1 - 0.06 * i), tint(230, everyColour(0.1 + i * 0.27)), 1.1, i * 3, 24);
        });
        inView(caster, mouthAround(24, 3.2f, 2.8f));
    }

    /** Every half second: it bubbles, licks at the air, and glistens at its edge. */
    static void juices(ServerLevel sl, Vec3 at, double radius) {
        RandomSource random = sl.getRandom();
        long beat = sl.getGameTime() / 10;
        if (beat % 4 == 0) play(sl, at, "juices", 1f, 1f);
        for (int i = 0; i < 2; i++) {                                                             // a tongue of it leaps and falls back
            Vec3 spot = TailDevourerFxSky.ground(sl, at.add(Vec3.directionFromRotation(0, random.nextInt(360)).scale(radius * 0.9 * Math.sqrt(random.nextDouble()))), 5);
            float high = 1.2f + random.nextFloat() * 1.6f;
            ParticleShapes.model(sl, SHEEN_DROP.color(tint(255, blend(0.5f, 0xFFFFFF, everyColour(random.nextDouble())))).scale(0.4f + 0.3f * random.nextFloat()).delay(i * 4).lifetime(18).fade(1, 3).during(0, 8, ModelFx.pose().up(high), ModelFx.Ease.OUT).during(8, 18, ModelFx.pose().up(-0.6f), ModelFx.Ease.IN)
                    .during(0, 18, ModelFx.pose().forward(1.2f)).key(0, ModelFx.pose().frame(0)).key(9, ModelFx.pose().frame(2)).key(18, ModelFx.pose().frame(0)), spot, random.nextInt(360), 0, 0);
            sheen(sl, spot, 1.3 + random.nextDouble(), 16, 12 + i * 4);
        }
        for (ServerPlayer viewer : watching(sl, at, radius + 40)) {
            for (int i = 0; i < 4; i++) {
                int rgb = everyColour(random.nextDouble());
                far(viewer, tinted(BUBBLE, 240, rgb).size(0.14f).endSize(0.34f).lifetime(20, 14), around(viewer, sl, at, radius).add(0, 0.15, 0), new Vec3(0, 0.02 + random.nextDouble() * 0.03, 0));
            }
            if (beat % 3 == 0) farRing(viewer, ROUND_OIL.width(1.1f).lifetime(34), at, radius);
        }
    }

    /** Something of it is gone, and it was not the clothes. */
    static void dissolved(LivingEntity one, ServerLevel sl) {
        RandomSource random = sl.getRandom();
        play(sl, chest(one), "dissolved", 0.7f, 1f);
        double wide = one.getBbWidth() * 0.6, high = one.getBbHeight();
        int rgb = everyColour(random.nextDouble());
        for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, tinted(BUBBLE, 240, everyColour(random.nextDouble())).size(0.1f * tall(one)).endSize(0.24f * tall(one)), one.position().add(SpellFx.jitter(wide)).add(0, high * (0.2 + 0.25 * i), 0), new Vec3(0, 0.04, 0));
        for (int i = 0; i < 2; i++) ParticleShapes.spawn(sl, tinted(DROP, 255, rgb).size(0.1f * tall(one)), one.position().add(SpellFx.jitter(wide)).add(0, high * 0.6, 0), SpellFx.jitter(0.06));
        sheen(sl, one.position(), 0.9 * wide(one), 14, 0);
    }

    // =========================
    // Digest Your Own Mind
    // =========================

    /** What they think with stands over them for a moment, and is eaten. For so long there is no face, only a mouth. */
    static void ownMind(LivingEntity caster, ServerLevel sl, int ticks) {
        play(sl, chest(caster), "own_mind", 1.1f, 1f);
        float size = 1.5f * signSize(caster);
        Vec3 off = over(caster, size * 0.6);
        ModelFx mind = thing("mind").scale(size / 2);
        showOn(sl, caster, RAYS.color(tint(190, 0xE8A0B8)).scale(size * 0.55f).lifetime(MIND_BITE + 2).fade(2, 2), off);
        showOn(sl, caster, mind.lifetime(MIND_BITE + 9).fade(0, 2).during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(MIND_BITE, MIND_BITE, ModelFx.pose().frame(2)).during(MIND_BITE + 4, MIND_BITE + 4, ModelFx.pose().frame(3)), off);
        Vec3 middle = caster.position().add(off);
        for (ServerPlayer viewer : watching(sl, middle, 96)) {
            if (viewer == caster) continue;
            Sign sign = sign(viewer, middle, size);
            Vec3 way = sign.right().add(sign.up().scale(-0.5)).normalize(), back = sign.right().scale(-1).add(sign.up().scale(-0.4)).normalize();
            sign.along(snapping(size * 0.85f, MIND_BITE, 3), middle.subtract(way.scale(size * 0.2)), way);
            sign.along(snapping(size * 0.85f, 4, 5).delay(MIND_BITE), middle.subtract(back.scale(size * 0.2)), back);
        }
        inView(caster, mind.scale(0.13f).lifetime(MIND_BITE + 7).fade(0, 2).during(0, 0, ModelFx.pose().yaw(180).forward(1.1f).up(0.34f).scale(0.1f)).during(0, 5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .during(MIND_BITE, MIND_BITE, ModelFx.pose().frame(2)).during(MIND_BITE + 4, MIND_BITE + 4, ModelFx.pose().frame(3)));
        inView(caster, mouthAround(MIND_BITE * 2 + 8, 3.6f, 0.6f));
        double down = -(caster.getBbHeight() - caster.getEyeHeight()) - 0.06 * tall(caster);
        int left = ticks - MIND_BITE - 6;
        ModelFx face = HOLE.scale(0.62f * tall(caster)).tag("td_mind").delay(MIND_BITE + 6).lifetime(left).fade(1, 6).during(0, 0, ModelFx.pose().scale(0.2f).forward(0.29f * tall(caster))).during(0, 6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, left, ModelFx.pose().roll(4f * left));
        for (int t = 16, i = 0; t + 16 < left && i < 18; t += 20, i++) face = face.during(t, t + 3, ModelFx.pose().scale(i % 3 == 0 ? 0.45f : 0.75f), ModelFx.Ease.IN).during(t + 3, t + 10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOnHead(sl, face.unseenByWearer(), caster, down, 0, 0, 0);
        Later.run(sl, MIND_BITE, () -> {
            struck(sl, middle, size, 0xF0B0C8);
            leak(sl, middle, size * 0.3, 7);
        });
        Later.repeat(sl, 10, ticks, t -> {                                                       // it breathes, and what it breathes is dark
            if (!isHere(caster, sl)) return false;
            if (t > 10) for (ServerPlayer viewer : watching(sl, caster.position(), 48)) if (viewer != caster) far(viewer, WISP.size(0.1f).endSize(0.26f), mouth(caster).add(caster.getLookAngle().scale(0.45)), caster.getLookAngle().scale(0.07));
            return true;
        }, () -> {
            ParticleShapes.clearModels(sl, caster, "td_mind");
            if (isHere(caster, sl)) showOn(sl, caster, mind.lifetime(20).fade(3, 8).key(0, ModelFx.pose().scale(0.4f).up(0.2f)).key(6, ModelFx.pose().scale(0.8f)).key(20, ModelFx.pose().up(-0.8f * size).scale(0.2f), ModelFx.Ease.IN), off);
        });
    }

    // =========================
    // Convergence
    // =========================

    /** A ball of yarn in every colour hangs in the air: everything there is, being wound up. Threads run to it from as far as one sees. */
    static void convergence(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        int mine = ++count;
        String tag = "td_ball_" + caster.getId();
        ParticleShapes.clearModels(sl, at, tag);
        BALLS.put(caster.getUUID(), mine);
        play(sl, at, "convergence", 1f, 1f);
        Vec3 middle = ball(sl, at);
        for (int from = 0; from < ticks; from += 100) {                                           // in pieces, for whoever comes later
            int begun = from, piece = Math.min(100, ticks - from);
            Later.run(sl, from, () -> {
                if (!isHere(caster, sl) || BALLS.getOrDefault(caster.getUUID(), 0) != mine) return;
                ModelFx ball = BALL.scale(BALL_SIZE).tag(tag).lifetime(piece + 1).fade(0, 0).during(0, 0, ModelFx.pose().spin(begun * 2.4f)).during(0, piece, ModelFx.pose().spin((begun + piece) * 2.4f));
                if (begun == 0) ball = ball.during(0, 0, ModelFx.pose().scale(0.05f)).during(4, MEETS, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
                for (int t = 20; t + 12 <= piece; t += 20) ball = ball.during(t, t + 3, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).during(t + 3, t + 6, ModelFx.pose().scale(1.02f), ModelFx.Ease.IN).during(t + 6, t + 9, ModelFx.pose().scale(1.09f), ModelFx.Ease.OUT).during(t + 9, t + 12, ModelFx.pose().scale(1f), ModelFx.Ease.IN);
                ParticleShapes.model(sl, ball, middle, 0, 12, 0);
            });
        }
        Later.repeat(sl, 1, ticks, t -> {
            if (!isHere(caster, sl) || BALLS.getOrDefault(caster.getUUID(), 0) != mine) return false;
            converges(sl, at, middle, radius, t);
            return true;
        }, () -> {
            if (BALLS.getOrDefault(caster.getUUID(), 0) != mine) return;
            BALLS.remove(caster.getUUID());
            ParticleShapes.clearModels(sl, at, tag);
            ParticleShapes.model(sl, BALL.scale(BALL_SIZE).lifetime(9).key(0, ModelFx.pose().scale(1.1f)).key(9, ModelFx.pose().scale(0.02f).spin(200), ModelFx.Ease.IN), middle, 0, 12, 0);
            for (int i = 0; i < YARN.length; i++) streak(sl, middle, Vec3.directionFromRotation(-30 + 20 * (i % 4), i * 51).scale(9), YARN[i], 1f, 12, 2, 1);
        });
    }

    private static Vec3 ball(ServerLevel sl, Vec3 at) {
        return at.add(0, Math.max(2.4, roof(sl, at, BALL_UP + 3) - 3), 0);
    }

    private static void converges(ServerLevel sl, Vec3 at, Vec3 middle, double radius, int t) {
        RandomSource random = sl.getRandom();
        if (t == 0 || t % 40 == 20) front(sl, at, radius, 2, tint(t == 0 ? 240 : 150, t % 80 == 20 ? WINE : COPPER), t == 0 ? 5 : 3, 0, t == 0 ? MEETS + 4 : 36);
        if (t == 0 || t % 40 == 20) for (ServerPlayer viewer : watching(sl, at, radius + 32)) {
            for (int i = 0; i < (t == 0 ? 16 : 4); i++) {                                         // a thread from out there, and something slides along it
                int rgb = YARN[random.nextInt(YARN.length)];
                Vec3 from = around(viewer, sl, at, radius).add(0, 0.2 + random.nextDouble() * 1.5, 0);
                farLine(viewer, THREAD.color(tint(225, rgb)).width(0.2f).delay(i % 6).lifetime(36).sweep(8), from, middle);
                streakFor(viewer, from, middle.subtract(from), rgb, 0.9f, 14, 4 + i, (i % 3 - 1) * 1.5f, 1);
            }
        }
        if (t == MEETS) {
            struck(sl, middle, 7, 0xF2D0A0);
            front(sl, at, 1, 16, tint(230, COPPER), 1.2, 0, 14);
        }
        if (t % 20 == 0 && t > 0) swirl(sl, middle, 5.2, YARN[t / 20 % YARN.length], 220);
        if (t % 6 == 0) {
            Vec3 from = middle.add(Vec3.directionFromRotation(random.nextInt(50) - 10, random.nextInt(360)).scale(9 + random.nextInt(6)));
            streak(sl, from, middle.subtract(from), YARN[random.nextInt(YARN.length)], 0.7f, 12, 2.4f, 1);
        }
    }

    /** One of them is on the line too: a thread out of its chest, straight to the middle. */
    static void drawn(LivingEntity one, ServerLevel sl, Vec3 at) {
        Vec3 from = chest(one), middle = ball(sl, at);
        int rgb = YARN[Math.floorMod(one.getId(), YARN.length)];
        play(sl, from, "drawn", 0.5f, 1f);
        for (ServerPlayer viewer : watching(sl, from, 72)) {
            farLine(viewer, THREAD.color(tint(235, rgb)).width(0.24f).lifetime(34).sweep(7), one == viewer ? from.add(0, -0.5, 0) : from, middle);
            streakFor(viewer, one == viewer ? from.add(0, -0.5, 0) : from, middle.subtract(from), BONE, 0.8f, 12, 3, 0.6f, 0.6f);
        }
        if (!(one instanceof Player)) swirl(sl, from, 0.8 * wide(one), rgb, 220);
    }

    // =========================
    // Hunger
    // =========================

    /** The oldest face there is looks down on all of them, as wide as a hill, and it is not they who will eat. */
    static void hungerFalls(LivingEntity caster, ServerLevel sl, double radius, int ticks) {
        int mine = ++count;
        FAMINES.put(caster.getUUID(), mine);
        play(sl, caster.position(), "hunger_falls", 1f, 1f);
        oldestFace(caster, sl, radius, 15);
        Later.run(sl, EYES_OPEN, () -> {
            waves(sl, caster.position(), radius, tint(250, WINE), 26, 3, 5);
            teethFront(sl, caster.position(), 2, radius, 6, 2, 30);
        });
        mask(sl, caster, 1.2f, 40, 2);
        Later.repeat(sl, 20, ticks, t -> {
            if (!isHere(caster, sl) || FAMINES.getOrDefault(caster.getUUID(), 0) != mine) return false;
            famine(caster, sl, radius, t);
            return true;
        }, () -> {
            if (FAMINES.getOrDefault(caster.getUUID(), 0) == mine) FAMINES.remove(caster.getUUID());
        });
    }

    /** It stands before each of them, shut eyes over a mouth that has no lower jaw; the eyes open, blink once, and it sinks away. */
    private static void oldestFace(LivingEntity caster, ServerLevel sl, double radius, float size) {
        for (Sign one : before(sl, caster.position(), radius + 48, size)) {
            Sign sign = one.viewer() != caster || size < 10 ? one : new Sign(one.viewer(), one.spot(0, 0.16, 0), one.size() * 0.62f, one.yaw(), one.pitch());      // it is not them it stares at
            float k = sign.size() / 2.1f;
            sign.show(RAYS.color(tint(150, WINE)).scale(sign.size() * 0.56f).lifetime(74).fade(8, 22).key(0, ModelFx.pose().scale(0.7f).roll(0)).key(EYES_OPEN + 4, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT).key(74, ModelFx.pose().scale(1.2f).roll(24)), sign.spot(0, 0.06, -0.3));
            sign.show(TAOTIE.scale(k).lifetime(72).fade(6, 20).during(0, 0, ModelFx.pose().frame(0).scale(1.25f).up(0.3f * sign.size())).during(0, EYES_OPEN, ModelFx.pose().scale(1f).up(0.06f * sign.size()), ModelFx.Ease.OUT)
                    .during(EYES_OPEN - 2, EYES_OPEN + 3, ModelFx.pose().frame(2), ModelFx.Ease.OUT).during(34, 36, ModelFx.pose().frame(0.3f)).during(36, 40, ModelFx.pose().frame(2), ModelFx.Ease.OUT).during(44, 72, ModelFx.pose().up(-0.1f * sign.size()).scale(1.1f), ModelFx.Ease.IN));
            Later.run(sl, EYES_OPEN, () -> farBurst(sign.viewer(), tinted(SPARK, 255, 0xFFB050).size(sign.size() * 0.02f), sign.spot(0, 0.1, 0.2), 8, sign.size() * 0.4, 0.12));
        }
    }

    /** One second of it: the air is dry and red, small mouths open and shut in the ground, and now and then the face looks in again. */
    private static void famine(LivingEntity caster, ServerLevel sl, double radius, int t) {
        for (ServerPlayer viewer : watching(sl, caster.position(), radius)) {
            if (viewer != caster) FogVeil.show(viewer, 0x4A1622, 44, 180, 34);
            if (t % 40 != 0) continue;
            Vec3 spot = beforeThem(viewer, sl, caster.position(), radius, 5, 15);
            ParticleShapes.modelFor(viewer, mawModel(1.6f, 7, 22), spot.add(0, 0.03, 0), viewer.level().getRandom().nextInt(360), 0, 0);
        }
        if (t % 60 == 0) waves(sl, caster.position(), radius, tint(110, WINE), 50, 1, 3);
        if (t > 0 && t % LOOKS_IN == 0) oldestFace(caster, sl, radius, 9);
    }

    /** Its belly is a hole, and what was in it goes to somebody else. */
    static void starves(LivingEntity one, LivingEntity caster, ServerLevel sl) {
        Vec3 belly = one.position().add(0, one.getBbHeight() * 0.45, 0);
        play(sl, belly, "starves", 0.8f, 1f);
        float size = 0.75f * wide(one);
        for (ServerPlayer viewer : watching(sl, belly, 64)) {
            if (viewer == one) continue;
            Sign sign = sign(viewer, belly, size);
            sign.show(HOLE.scale(size).lifetime(16).fade(1, 3).key(0, ModelFx.pose().scale(0.1f)).key(5, ModelFx.pose().scale(1f).roll(-45), ModelFx.Ease.OUT_BACK).key(16, ModelFx.pose().scale(0.1f).roll(-150), ModelFx.Ease.IN), sign.spot(0, 0, 0.75));
        }
        inView(one, mouthAround(18, 3.8f, 3.0f));
        swirl(sl, belly, 1.3 * wide(one), WINE, 230);
        swallowed(sl, belly, caster, blend(0.3f, WINE, COPPER), 4, 11);
    }

    // =========================
    // Swallow Your Own Tail
    // =========================

    /** There is a ring where they stood, scales and old gold, and it eats: five bites, each time it is smaller, and then there is nothing left to eat. */
    static void ownTail(LivingEntity caster, ServerLevel sl, int ticks) {
        HiddenBody.hide(caster, ticks);
        play(sl, caster.position(), "own_tail", 1.3f, 1f);
        Vec3 up = new Vec3(0, 0.35 + 3.1 * RING * tall(caster), 0);
        for (ModelFx part : List.of(RING_BODY, RING_GLOW.color(tint(255, GOLD)), RING_HEAD, RING_EYES.color(0xFFFFD050))) {
            ModelFx eats = eatsItself(part, ticks);
            for (ServerPlayer viewer : watching(sl, caster.position(), 192)) {
                float yaw = viewer == caster ? caster.getYRot() : yawToward(viewer, caster.position());                                     // they see it from behind themselves (F5)
                ParticleShapes.modelOnFor(viewer, eats.scale(RING * tall(caster)).unseenByWearer().shownWhileHidden(), caster, up, yaw, 66, 0);
            }
            if (caster instanceof ServerPlayer player) ParticleShapes.modelOnFor(player, eats.scale(OWN_RING).seenByWearer().firstPersonOnly().shownWhileHidden(), caster, new Vec3(0, 0.05, 0), 0, 0, 0);
        }
        dark(sl, caster.position(), 2.6, ticks, 2);
        teethRing(sl, caster.position(), 3.4, 0.9f, ticks, 4);
        for (int i = 0; i < TAIL_BITES.length; i++) {
            int bite = i;
            Later.run(sl, TAIL_BITES[i], () -> {
                if (isHere(caster, sl)) bitesTail(caster, sl, up, bite);
            });
        }
        Later.run(sl, ticks - 2, () -> {
            if (!isHere(caster, sl)) return;
            struck(sl, caster.position().add(up), 5, GOLD);
            for (int i = 0; i < 2; i++) ringFacing(sl, ROUND_WAVE.color(tint(230, i == 0 ? GOLD : WINE)).width(0.7f).delay(i * 3).lifetime(9), caster.position().add(up), Spells.flatLook(caster), 2.6 + i);
        });
    }

    /** It turns faster and faster, and with every bite there is less of it. */
    private static ModelFx eatsItself(ModelFx part, int ticks) {
        ModelFx ring = part.lifetime(ticks).fade(2, 0).during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        float turned = 0, size = 1;
        int last = 0;
        for (int i = 0; i < TAIL_BITES.length; i++) {
            int bite = TAIL_BITES[i];
            float next = 1 - 0.13f * (i + 1);
            ring = ring.during(last, bite, ModelFx.pose().spin(turned += 40 + 28 * i)).during(Math.max(10, bite - 8), bite - 3, ModelFx.pose().scale(size * 1.05f).frame(2), ModelFx.Ease.OUT).during(bite - 3, bite, ModelFx.pose().frame(0), ModelFx.Ease.IN)
                    .during(bite - 1, bite + 5, ModelFx.pose().scale(next), ModelFx.Ease.OUT_BACK).during(bite + 6, bite + 10, ModelFx.pose().frame(0.7f), ModelFx.Ease.IN_OUT);
            size = next;
            last = bite;
        }
        return ring.during(last, ticks, ModelFx.pose().spin(turned + 420), ModelFx.Ease.IN).during(ticks - 12, ticks, ModelFx.pose().scale(0.02f).frame(0), ModelFx.Ease.IN);
    }

    private static void bitesTail(LivingEntity caster, ServerLevel sl, Vec3 up, int bite) {
        Vec3 middle = caster.position().add(up);
        double r = 4.6 * RING * (1 - 0.13 * bite);
        for (int i = 0; i < 6; i++) {                                                             // scales and gold spring off it
            double a = Math.toRadians(i * 60 + bite * 23);
            Vec3 at = middle.add(Math.cos(a) * r * 0.8, Math.sin(a) * r * 0.8, 0);
            ParticleShapes.spawn(sl, CHIP.color(tint(255, i % 2 == 0 ? WINE : GOLD)).size(0.16f).endSize(0.12f), at, at.subtract(middle).scale(0.09).add(0, 0.12, 0));
        }
        ring(sl, ROUND_WAVE.color(tint(210, bite % 2 == 0 ? WINE : GOLD)).width(0.8f).lifetime(12), caster.position(), 3.4 + 0.6 * bite);
        swirl(sl, caster.position().add(0, 0.3, 0), 3.2, WINE, 220);
        if (!(caster instanceof Player)) leak(sl, middle, 1, 5);
        inView(caster, mouthAround(12, 3.4f, 1.2f));
    }

    /** One of the things that were in them goes off: a gob of colour flies out and bursts. */
    static void ownTailBursts(LivingEntity caster, ServerLevel sl, int piece) {
        Vec3 middle = caster.position().add(0, 0.35 + 3.1 * RING * tall(caster), 0), way = Vec3.directionFromRotation(-34 + 13 * (piece % 4), piece * 137.5f);
        int rgb = everyColour(piece * 0.618);
        double out = 8 + piece % 3 * 2;
        play(sl, middle, "own_tail_bursts", 0.9f, 1f);
        Vec3 from = middle.add(way.scale(1.6)), to = TailDevourerFxSky.ground(sl, caster.position().add(way.multiply(1, 0, 1).normalize().scale(out)), 5);
        ParticleShapes.model(sl, SHEEN_DROP.color(tint(255, blend(0.55f, 0xFFFFFF, rgb))).scale(0.75f).lifetime(9).fade(1, 1).during(0, 9, ModelFx.pose().forward((float) to.subtract(from).horizontalDistance())).during(0, 4, ModelFx.pose().up(1.2f), ModelFx.Ease.OUT)
                .during(4, 9, ModelFx.pose().up((float) (to.y - from.y)), ModelFx.Ease.IN).key(0, ModelFx.pose().frame(2)).key(9, ModelFx.pose().frame(0)), from, Spells.yawOf(to.subtract(from)), 0, 0);
        Later.run(sl, 1, () -> {
            for (ServerPlayer viewer : watching(sl, from, 96)) if (viewer != caster)                 // they themselves are in the middle of it
                sign(viewer, from, 2.6f).show(BURST.color(tint(245, rgb)).scale(2.6f).lifetime(7).fade(0, 4).key(0, ModelFx.pose().scale(0.35f).roll(-20)).key(3, ModelFx.pose().scale(1f).roll(8), ModelFx.Ease.OUT));
        });
        Later.run(sl, 9, () -> {
            sheen(sl, to, 2.8, 14, 0);
            struck(sl, to.add(0, 0.7, 0), 2.4f, rgb);
            ParticleShapes.burst(sl, tinted(DROP, 255, rgb).size(0.16f).endSize(0.12f), to.add(0, 0.3, 0), 5, 0.1, 0.26);
            ParticleShapes.burst(sl, tinted(BUBBLE, 235, rgb).size(0.14f), to.add(0, 0.3, 0), 3, 0.04, 0.1);
        });
    }

    /** A skin stands there, whole, and shut. Something knocks in it, and it falls open in two halves, and they step out: there is a heartbeat, and it is new. */
    static void anew(LivingEntity caster, ServerLevel sl) {
        float k = 0.95f * tall(caster);
        int falls = 26, stays = 70;
        float yaw = caster.getYRot();
        Vec3 feet = caster.position();
        play(sl, feet, "anew", 1.3f, 1f);
        for (int side = -1; side <= 1; side += 2) {
            ModelFx half = (side < 0 ? SHED_LEFT : SHED_RIGHT).scale(k).lifetime(stays).fade(1, 18);
            for (int t = 3; t < HEART; t += 4) half = half.during(t, t + 1, ModelFx.pose().right(0.05f * side)).during(t + 1, t + 3, ModelFx.pose().right(0));
            half = half.during(HEART, HEART + 5, ModelFx.pose().right(0.5f * k * side).roll(16 * side), ModelFx.Ease.OUT).during(HEART + 5, falls, ModelFx.pose().roll(86 * side).right(1.3f * k * side), ModelFx.Ease.IN)
                    .during(falls, falls + 4, ModelFx.pose().roll(80 * side), ModelFx.Ease.OUT).during(falls + 4, falls + 7, ModelFx.pose().roll(86 * side), ModelFx.Ease.IN);
            for (ServerPlayer viewer : watching(sl, feet, 192)) if (viewer != caster) ParticleShapes.modelFor(viewer, half, feet, yaw, 0, 0);
            if (caster instanceof ServerPlayer player) ParticleShapes.modelFor(player, half.lifetime(stays).fade(4, 18), feet.add(0, -0.05, 0), yaw, 0, 0);
        }
        HiddenBody.hide(caster, HEART);
        if (caster instanceof ServerPlayer player) FogVeil.show(player, 0x2A0C14, 6, 40, HEART);
        Later.run(sl, HEART, () -> {
            if (!isHere(caster, sl)) return;
            Vec3 middle = chest(caster);
            showOn(sl, caster, RAYS.color(tint(245, 0xFFE0A0)).scale(2.6f * tall(caster)).lifetime(26).fade(1, 16).key(0, ModelFx.pose().scale(0.1f).roll(0)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(26, ModelFx.pose().scale(0.7f).roll(40)), new Vec3(0, caster.getBbHeight() * 0.6, 0));
            waves(sl, feet, 24, tint(240, GOLD), 16, 3, 1.6);
            for (ServerPlayer viewer : watching(sl, feet, 96)) {                                   // for themselves it springs off lower down, not into their eyes
                Vec3 off = viewer == caster ? feet.add(caster.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8)).add(0, 0.5, 0) : middle;
                farBurst(viewer, tinted(SPARK, 255, GOLD).size(0.16f), off, 14, 0.1, 0.3);
                farBurst(viewer, CHIP.color(tint(255, WINE)).size(0.14f), off, 8, 0.08, viewer == caster ? 0.14 : 0.26);
            }
            for (int i = 0; i < 3; i++) worn(sl, caster, HELIX.color(tint(230, GOLD)).scale(1.3f * tall(caster)).delay(i * 5).lifetime(20).fade(2, 10).spin(16).key(0, ModelFx.pose().up(-0.5f)).key(20, ModelFx.pose().up(1.2f)), 0);
        });
        Later.run(sl, HEART + 6, () -> { if (isHere(caster, sl)) mask(sl, caster, 1.5f, 36, 0); });
        Later.run(sl, falls, () -> {
            for (int side = -1; side <= 1; side += 2) ParticleShapes.burst(sl, tinted(PUFF, 190, DUST), feet.add(Vec3.directionFromRotation(0, yaw + 90).scale(1.8 * side * k)).add(0, 0.2, 0), 6, 0.06, 0.14);
        });
        Later.times(sl, HEART, 14, 2, i -> { if (isHere(caster, sl)) ring(sl, ROUND_WAVE.color(tint(225, WINE)).width(0.9f).lifetime(11), feet, 3 + i); });
    }

    // =========================
    // The Third Layer (TailDevourerFxLayer)
    // =========================

    /** The sky becomes a mouth. */
    static void layerOpens(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        TailDevourerFxLayer.opens(caster, sl, at, radius, ticks);
    }

    /** 1 to 6: seen by all inside before it is eaten. */
    static void courseNext(ServerLevel sl, Vec3 at, double radius, int course) {
        TailDevourerFxLayer.next(sl, at, course);
    }

    static void course(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int course) {
        TailDevourerFxLayer.course(caster, sl, at, course);
    }

    static void layerShuts(ServerLevel sl, Vec3 at) {
        TailDevourerFxLayer.shuts(sl, at);
    }
}
