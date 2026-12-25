package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictFxHigher.*;

/**
 * Looks and sounds of key 7 of the Eternal Edict Pathway (Weave, Judge, Gather) and of Eternal Life. The abilities only call
 * these. Colours, particles, lines and the older models are EternalEdictFx's and EternalEdictFxHigher's; the new models are
 * drawn by tools/model_gen/blade_of_fate/models3.py, which also says where each one's pivot is.
 */
public final class EternalEdictFxHighest {

    // =========================
    // Models (tools/model_gen/blade_of_fate/models3.py)
    // =========================
    /** Frames 0 to 4 its movement, 5 and 6 its threads snapping back. */
    static final ModelFx GREAT_LOOM = shining("great_loom").frames(7).smooth();
    static final ModelFx SHUTTLE = solid("shuttle").pivot(8, 8, 8);
    /** 0 good, 1 with one red thread. */
    static final ModelFx PATTERN = shining("pattern").pivot(8, 8, 8).frames(2);
    static final ModelFx SKY_PIECE = ModelFx.of("blade_of_fate/sky_piece").pivot(8, -1.6f, 8).glow().aura(0x3090B8E0, 0.12f, 2);
    static final ModelFx SKY_SHARDS = ModelFx.of("blade_of_fate/sky_shards").frames(2).smooth().glow();
    static final ModelFx SKY_HOLE = shining("sky_hole").pivot(8, 8, 8);
    static final ModelFx STILL_HEART = solid("still_heart").pivot(8, 8, 8);
    static final ModelFx WEB = shining("web"), COCOON = shining("cocoon");
    /** 0 to 3 four pictures, 4 to 7 the same sewn on with red. */
    static final ModelFx PANE = solid("past_pane").pivot(8, 8, 8).frames(8);
    static final ModelFx THREE_FATES = solid("three_fates").pivot(8, 8, 8).frames(5).smooth(), FATE_CARD = solid("fate_card").pivot(8, 8, 8);
    static final ModelFx FATE_BLADE = solid("fate_blade").pivot(8, 3.4f, 8).frames(5).smooth();
    /** Its point is its pivot: modelAlong(DOWN) stands it on its point, and up(-n) in a key holds it n blocks over the ground. */
    static final ModelFx JUDGEMENT_BLADE = solid("judgement_blade").pivot(8, 64, 8);
    static final ModelFx BLADE_THREADS = shining("blade_threads").pivot(8, 64, 8).frames(2).smooth();
    static final ModelFx CLEFT = shining("cleft");
    /** Without .seeThrough(): drawn before everything else, so the lights always stand out against them. */
    static final ModelFx NIGHT_DOME = ModelFx.of("blade_of_fate/night_dome").glow().unshaded(), FATE_RIVER = ModelFx.of("blade_of_fate/fate_river").glow().unshaded();
    static final ModelFx TAUT = shining("taut_thread").pivot(8, 8, 8).frames(3).smooth(), BRANCH = shining("branch").pivot(8, 8, 8).frames(3).smooth();
    static final ModelFx HOURGLASS = solid("hourglass").frames(2).smooth();
    static final ModelFx CURRENT = shining("fate_current").frames(2), DRIFTING = shining("drifting_drops").frames(5).smooth();
    static final ModelFx BODY_OF_DROPS = shining("body_of_drops").frames(3).smooth();

    /** Lit from above like a real thing, but as bright by night as by day. */
    private static ModelFx solid(String name) {
        return ModelFx.of("blade_of_fate/" + name).glow().seeThrough();
    }

    /** One straight cut: black, with the thinnest silver edge. */
    private static final SlashFx BLACK_LINE = SlashFx.line("slash/smooth").color(0xF4101219).core(0xFF040508).translucent().width(0.3f).taper(SlashFx.Taper.CRESCENT).lifetime(13).sweep(2);
    private static final SlashFx SILVER_LINE = SlashFx.line("slash/smooth").color(0xF0E6EEF8).core(0xFFFFFFFF).translucent().width(0.07f).taper(SlashFx.Taper.CRESCENT).lifetime(18).sweep(2);

    static final String LOOM_TAG = "bof_loom", WEB_TAG = "bof_web", FATES_TAG = "bof_fates", CARD_TAG = "bof_card", BLADE_TAG = "bof_blade", EDICT_TAG = "bof_edict";
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    /** Whose loom stands, and the number of its drawing. */
    private static final Map<UUID, Integer> LOOMS = new HashMap<>();
    /** The blade in someone's hand: gone at this tick, drawn anew this many times, the number of this drawing of it. */
    private record InHand(long until, int times, int run) {}

    private static final Map<UUID, InHand> BLADES = new HashMap<>();
    /** How wide the river that has its middle here is. */
    private static final Map<BlockPos, Double> RIVERS = new HashMap<>();
    private static int runs;

    private EternalEdictFxHighest() {}

    private static boolean here(LivingEntity who, ServerLevel sl) {
        return who.isAlive() && who.level() == sl;
    }

    // =========================
    // Weave
    // =========================

    /** How long one drawing of the loom stands before the next takes its place. */
    private static final int LOOM_DRAWN = 600;

    /** While the Loom screen is open: the illusory loom stands before the weaver, drops sliding along its threads. */
    static void loomOpens(ServerLevel sl, LivingEntity weaver) {
        ParticleShapes.clearModels(sl, weaver, LOOM_TAG);
        int run = ++runs;
        LOOMS.put(weaver.getUUID(), run);
        float k = tall(weaver);
        Later.repeat(sl, LOOM_DRAWN, 12000, t -> {
            if (!here(weaver, sl) || LOOMS.getOrDefault(weaver.getUUID(), 0) != run) return false;
            ModelFx loom = swaying(GREAT_LOOM.scale(0.92f * k).lifetime(LOOM_DRAWN + 6).fade(t == 0 ? 12 : 5, 6).tag(LOOM_TAG).key(0, ModelFx.pose().frame(0)), 0, LOOM_DRAWN + 6, 34)
                    .during(0, 0, ModelFx.pose().forward(1.25f * k));
            if (t == 0) loom = loom.during(0, 0, ModelFx.pose().up(-0.5f * k)).during(0, 16, ModelFx.pose().up(0), ModelFx.Ease.OUT);
            ParticleShapes.modelOnTurning(sl, loom, weaver, Vec3.ZERO, 0, 0, 0);
            return true;
        });
        Vec3 before = weaver.position().add(Spells.flatLook(weaver).scale(1.25 * k));
        for (int i = -2; i <= 2; i++) {                                                     // threads come down out of nothing to be its warp
            Vec3 foot = before.add(Spells.rightOf(weaver).scale(i * 0.36 * k));
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(14).sweep(6).delay(i + 2), foot.add(0, 3.4 * k, 0), foot.add(0, 0.2, 0));
        }
        ParticleShapes.burst(sl, GLINT, before.add(0, 1.1 * k, 0), 8, 0.02, 0.07);
        play(sl, before, "shuttle", 0.8f, 0.85f);
    }

    static void loomCloses(ServerLevel sl, LivingEntity weaver) {
        if (LOOMS.remove(weaver.getUUID()) == null) return;
        ParticleShapes.clearModels(sl, weaver, LOOM_TAG);
        float k = tall(weaver);
        ParticleShapes.modelOnTurning(sl, GREAT_LOOM.scale(0.92f * k).lifetime(14).fade(0, 12).during(0, 0, ModelFx.pose().forward(1.25f * k))
                .key(14, ModelFx.pose().frame(1).up(0.3f * k), ModelFx.Ease.IN), weaver, Vec3.ZERO, 0, 0, 0);
    }

    /** A weave is laid on someone: a small woven pattern sinks into them. Good: bright; bad: with one red thread. */
    static void woven(ServerLevel sl, LivingEntity weaver, LivingEntity target, boolean good) {
        float w = wide(target), yaw = weaver == target ? target.getYRot() : weaver.getYRot() + 180;
        ParticleShapes.modelOn(sl, PATTERN.scale(1.35f * w).lifetime(30).fade(3, 6)
                .during(0, 0, ModelFx.pose().frame(good ? 0 : 1).forward(0.55f * w + 0.75f).scale(0.15f).roll(-150))
                .key(12, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.OUT).key(17, ModelFx.pose().scale(1.05f))
                .key(30, ModelFx.pose().forward(0).scale(0.25f).roll(60), ModelFx.Ease.IN), target, new Vec3(0, target.getBbHeight() * 0.6, 0), yaw, 0, 0);
        if (weaver != target) thread(sl, weaver, target, SILVER, 18);
        Later.run(sl, 28, () -> {
            if (!here(target, sl)) return;
            ParticleShapes.ring(sl, GLINT, chest(target), 0.4 * w, 9, 0.05);
            if (!good) ParticleShapes.burst(sl, CUT_SNIPPET, chest(target), 4, 0.03, 0.1);
        });
        play(sl, target.position(), "weave", 1.1f, good ? 1f : 0.84f);
    }

    /** The "When" came true: a shuttle clacks, and the pattern flares round them just before the "Then". */
    static void cameTrue(ServerLevel sl, LivingEntity target, boolean good) {
        float w = wide(target), yaw = target.getYRot();
        Vec3 middle = new Vec3(0, target.getBbHeight() * 0.6, 0);
        ParticleShapes.modelOn(sl, SHUTTLE.scale(0.75f * Math.min(w, 2.5f)).lifetime(9).fade(1, 2)                    // it runs across before them, its thread behind it
                .during(0, 0, ModelFx.pose().forward(0.5f * w + 0.15f).right(1.5f * w)).key(8, ModelFx.pose().right(-1.5f * w), ModelFx.Ease.IN_OUT), target, middle, yaw + 180, 0, 0);
        for (int i = 0; i < 2; i++) {
            ParticleShapes.modelOn(sl, PATTERN.scale(1.1f * w).delay(3).lifetime(15).fade(0, 9).during(0, 0, ModelFx.pose().frame(good ? 0 : 1).scale(0.4f))
                    .key(15, ModelFx.pose().scale(2.1f).roll(i == 0 ? 50 : -50), ModelFx.Ease.OUT), target, i == 0 ? middle : new Vec3(0, 0.08, 0), yaw, i == 0 ? 0 : 90, 0);
        }
        ParticleShapes.burst(sl, good ? GLINT : CUT_SNIPPET, chest(target), 7, 0.04, 0.16);
        play(sl, target.position(), "shuttle", 1.1f, SpellFx.wobble(good ? 1.06f : 0.94f));
    }

    /** The weave was too great for the weaver: threads snap back into their hands. */
    static void backlash(ServerLevel sl, LivingEntity weaver) {
        LOOMS.remove(weaver.getUUID());
        ParticleShapes.clearModels(sl, weaver, LOOM_TAG);
        float k = tall(weaver);
        ParticleShapes.modelOnTurning(sl, GREAT_LOOM.scale(0.92f * k).lifetime(24).fade(0, 12).during(0, 0, ModelFx.pose().forward(1.25f * k).frame(4))
                .key(2, ModelFx.pose().frame(4)).key(5, ModelFx.pose().frame(5), ModelFx.Ease.OUT).key(10, ModelFx.pose().frame(6), ModelFx.Ease.OUT)
                .key(24, ModelFx.pose().up(-0.35f * k).pitch(-14), ModelFx.Ease.IN), weaver, Vec3.ZERO, 0, 0, 0);
        Vec3 look = Spells.flatLook(weaver), right = Spells.rightOf(weaver), loom = weaver.position().add(look.scale(1.25 * k));
        for (int i = 0; i < 8; i++) {                                                       // the ends whip into both hands
            Vec3 from = loom.add(right.scale((i - 3.5) * 0.2 * k)).add(0, (1.0 + i % 3 * 0.3) * k, 0);
            Vec3 palm = chest(weaver).add(look.scale(0.4 * k)).add(right.scale((i % 2 == 0 ? 0.3 : -0.3) * k));
            ParticleShapes.slashBetween(sl, (i % 3 == 0 ? THREAD.color(0xE0B03A4A).core(0xF0FFD0D6) : THREAD).width(0.09f).lifetime(8).sweep(2).delay(3 + i / 2), from, palm);
        }
        Later.run(sl, 4, () -> {
            ParticleShapes.burst(sl, CUT_SNIPPET, chest(weaver).add(look.scale(0.45 * k)), 14, 0.05, 0.22);
            ParticleShapes.burst(sl, SNIPPET, loom.add(0, 1.1 * k, 0), 12, 0.05, 0.22);
        });
        play(sl, weaver.position(), "backlash", 1.3f, 1f);
    }

    /** How high the piece of sky breaks loose, and how many ticks into its sound it lands. */
    private static final float SKY_HEIGHT = 14f;
    private static final int SKY_SOUND_LANDS = 16;

    /** Outcomes that need a look of their own. The sky falls on it: a loose block of the sky, silver and heavy, comes down on the place after 'ticks'. */
    static void skyFalls(ServerLevel sl, Vec3 ground, int ticks) {
        int lands = Math.max(4, ticks);
        boolean heard = !isQuiet();
        float turned = sl.getRandom().nextFloat() * 360f;
        ParticleShapes.model(sl, SKY_HOLE.scale(5f).lifetime(lands + 26).fade(2, 16).key(0, ModelFx.pose().scale(0.3f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), ground.add(0, SKY_HEIGHT + 2.4, 0), turned, 0, 0);
        ParticleShapes.model(sl, SKY_PIECE.scale(2.7f).lifetime(lands + 1).fade(2, 0)                 // it tears loose, hangs crooked for a moment, and comes down
                .during(0, 0, ModelFx.pose().up(SKY_HEIGHT)).key(lands / 3, ModelFx.pose().roll(9).pitch(-6)).key(lands, ModelFx.pose().up(-0.2f).roll(-7).pitch(8), ModelFx.Ease.IN), ground, turned, 0, 0);
        ParticleShapes.model(sl, RIVER_POOL.scale(5.4f).color(0xE0FFFFFF).lifetime(lands + 14).fade(4, 12).key(0, ModelFx.pose().scale(0.25f)).key(lands, ModelFx.pose().scale(1f), ModelFx.Ease.IN), ground.add(0, 0.06, 0), turned, 0, 0);     // its shadow
        SpellFx.closingRing(sl, ground, 3.4, SILVER, lands, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 out = Vec3.directionFromRotation(0, turned + i * 90).scale(1.6);
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(lands + 2).sweep(3), ground.add(out).add(0, SKY_HEIGHT + 2.3, 0), ground.add(out.scale(0.8)).add(0, SKY_HEIGHT - 1, 0));      // the threads that held it
        }
        Later.run(sl, lands, () -> {
            ParticleShapes.model(sl, SKY_SHARDS.scale(1.8f).lifetime(26).fade(0, 12).key(9, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(26, ModelFx.pose().up(-0.7f), ModelFx.Ease.IN), ground, turned, 0, 0);
            ParticleShapes.model(sl, CLEFT.scale(6.5f).lifetime(44).fade(0, 24), ground.add(0, 0.08, 0), turned, 0, 0);
            SpellFx.shockRing(sl, ground, 4.6, SILVER, 9, 0);
            SpellFx.shockRing(sl, ground, 3.2, RIVER, 12, 2);
            ParticleShapes.burst(sl, GLINT, ground.add(0, 0.8, 0), 18, 0.08, 0.34);
            ParticleShapes.ring(sl, SCRAP.color(0xFF7F93B2), ground.add(0, 0.2, 0), 1.2, 12, 0.14);
        });
        if (heard) Later.run(sl, Math.max(0, lands - SKY_SOUND_LANDS), () -> play(sl, ground, "sky_falls", 1.8f, 1f));
    }

    /** Its heart stops: a drop hangs still, then falls. */
    static void heartStops(ServerLevel sl, LivingEntity target) {
        float k = Mth.clamp(tall(target), 0.6f, 2.6f), w = target.getBbWidth() * 0.5f + 0.32f * k;
        Vec3 breast = new Vec3(0, target.getBbHeight() * 0.62, 0);
        ParticleShapes.modelOnTurning(sl, STILL_HEART.scale(0.62f * k).lifetime(22).fade(3, 0).during(0, 0, ModelFx.pose().forward(w))        // two beats...
                .key(2, ModelFx.pose().scale(0.9f)).key(4, ModelFx.pose().scale(1.18f), ModelFx.Ease.OUT).key(9, ModelFx.pose().scale(0.95f)).key(11, ModelFx.pose().scale(0.9f))
                .key(13, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).key(19, ModelFx.pose().scale(0.92f), ModelFx.Ease.OUT), target, breast, 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, STILL_HEART.scale(0.62f * k).color(0xFF6A7488).delay(18).lifetime(36).fade(4, 10).during(0, 0, ModelFx.pose().forward(w).scale(0.92f))         // ...and none
                .key(26, ModelFx.pose().roll(0)).key(36, ModelFx.pose().roll(24).up(-0.5f * k), ModelFx.Ease.IN), target, breast, 0, 0, 0);
        float low = (float) breast.y - 0.15f;
        ParticleShapes.modelOnTurning(sl, BEAD.scale(0.3f * k).lifetime(42).fade(6, 1).during(0, 0, ModelFx.pose().forward(w).up(-0.52f * k)).key(34, ModelFx.pose().scale(1.25f))
                .key(42, ModelFx.pose().up(-low), ModelFx.Ease.IN), target, breast, 0, 0, 0);
        Later.run(sl, 42, () -> {
            Vec3 at = target.position().add(Spells.flatLook(target).scale(w)).add(0, 0.07, 0);
            ParticleShapes.model(sl, RIPPLE.scale(3f * k).lifetime(18).key(0, ModelFx.pose().scale(0.05f)).key(18, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).during(6, 18, ModelFx.pose().alpha(0f)), at, 0, 0, 0);
            ParticleShapes.ring(sl, DROP, at, 0.1, 6, 0.04);
        });
        play(sl, target.position(), "heart_stops", 1.4f, 1f);
    }

    /** At most this many of the caught get strands and threads of their own. */
    private static final int MOST_WRAPPED = 24, WEB_SPOKES = 12, WEB_RINGS = 5;
    private static final double WEB_HEART = 6;
    private static final SlashFx WEB_LINE = THREAD.width(0.09f);

    /** The Web: strands between the weaver and all of them on the ground, like a great spider's web, for 'ticks'. */
    static void web(ServerLevel sl, LivingEntity weaver, Collection<LivingEntity> caught, double radius, int ticks) {
        Vec3 middle = weaver.position().add(0, 0.09, 0);
        float yaw = weaver.getYRot();
        float heart = (float) Math.min(radius, WEB_HEART);
        ParticleShapes.model(sl, WEB.scale(heart * 2).lifetime(ticks).fade(2, 20)                          // its heart, round the weaver
                .key(0, ModelFx.pose().scale(0.1f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), middle, yaw, 0, 0);
        Vec3[] spokes = new Vec3[WEB_SPOKES];                                                 // and from there strand by strand out to its edge: drawn, a picture so large would be all white
        for (int i = 0; i < WEB_SPOKES; i++) {
            spokes[i] = Vec3.directionFromRotation(0, yaw + (i + 0.5f) * 360f / WEB_SPOKES);
            ParticleShapes.slashBetween(sl, WEB_LINE.lifetime(ticks).sweep(16), middle.add(spokes[i].scale(heart * 0.5)), middle.add(spokes[i].scale(radius)));
        }
        for (int ring = 1; ring <= WEB_RINGS; ring++) {
            double from = heart + (radius - heart) * ring / WEB_RINGS * (0.9 + 0.1 * ring / WEB_RINGS);
            for (int i = 0; i < WEB_SPOKES; i++)
                ParticleShapes.slashBetween(sl, WEB_LINE.delay(4 + ring * 2).lifetime(ticks - 6).sweep(5), middle.add(spokes[i].scale(from)), middle.add(spokes[(i + 1) % WEB_SPOKES].scale(from)));
        }
        List<LivingEntity> those = caught.stream().limit(MOST_WRAPPED).toList();
        Later.each(sl, those, 5, 1, one -> {
            if (!here(one, sl)) return;
            float w = 0.95f * wide(one);
            ParticleShapes.clearModels(sl, one, WEB_TAG);
            ParticleShapes.modelOn(sl, COCOON.scale(w, one.getBbHeight() * 0.42f, w).lifetime(Math.max(20, ticks - 6)).fade(3, 14).spin(0.8f).tag(WEB_TAG).unseenByWearer()
                    .key(0, ModelFx.pose().scale(1.8f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.IN), one, new Vec3(0, 0.03, 0), 0, 0, 0);
            ParticleShapes.slashBetween(sl, SHINE.width(0.3f), middle, one.position().add(0, 0.25, 0));
        });
        Later.repeat(sl, 10, Math.max(1, ticks - 12), t -> {                                  // each on its own strand, wherever it goes
            boolean any = false;
            for (LivingEntity one : those) {
                if (!here(one, sl)) continue;
                any = true;
                ParticleShapes.slashBetween(sl, THREAD.width(0.07f).lifetime(14).sweep(t == 0 ? 6 : 1), middle.add(0, 0.12, 0), one.position().add(0, 0.3, 0));
            }
            return any;
        });
        play(sl, middle, "web", 1.6f, 1f);
    }

    /** Another past is sewn in: old photographs-like panes of thread fly round the target and sink in. */
    static void pastWoven(ServerLevel sl, LivingEntity weaver, LivingEntity target, boolean good) {
        float w = Math.min(wide(target), 3.5f), size = 0.95f * w, away = 0.62f * w + 0.75f;
        if (weaver != target) thread(sl, weaver, target, SILVER, 30);
        for (int i = 0; i < 4; i++) {                                                         // they circle twice, ever closer, and are part of it
            ParticleShapes.modelOn(sl, PANE.scale(size).pivot(8, 8, 8 + 16 * away / size).delay(i * 3).lifetime(48).fade(6, 5)
                    .during(0, 0, ModelFx.pose().frame(i + (good ? 0 : 4)).scale(1.35f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                    .key(30, ModelFx.pose().up((i % 2 == 0 ? 0.18f : -0.18f) * w)).key(48, ModelFx.pose().scale(0.1f).up(0), ModelFx.Ease.IN)
                    .during(0, 48, ModelFx.pose().spin(good ? 460 : -460), ModelFx.Ease.IN_OUT), target, new Vec3(0, target.getBbHeight() * 0.58, 0), weaver.getYRot() + i * 90, 0, 0);
        }
        Later.run(sl, 50, () -> {
            if (!here(target, sl)) return;
            ParticleShapes.modelOn(sl, PATTERN.scale(1.1f * w).lifetime(16).fade(0, 10).during(0, 0, ModelFx.pose().frame(good ? 0 : 1).scale(0.3f)).key(16, ModelFx.pose().scale(1.7f), ModelFx.Ease.OUT),
                    target, new Vec3(0, target.getBbHeight() * 0.6, 0), weaver.getYRot() + 180, 0, 0);
            ParticleShapes.burst(sl, good ? GLINT : CUT_SNIPPET, chest(target), 10, 0.03, 0.14);
        });
        play(sl, target.position(), "past", 1.2f, good ? 1f : 0.88f);
    }

    /** Three threads hang before the player's eyes while they choose. */
    static void threeFates(ServerLevel sl, LivingEntity who) {
        int ticks = 240;
        float k = tall(who);
        ParticleShapes.clearModels(sl, who, FATES_TAG);
        ModelFx cards = swaying(THREE_FATES.lifetime(ticks).fade(8, 10).tag(FATES_TAG).key(0, ModelFx.pose().frame(0)), 0, ticks, 40).during(0, 14, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
        ParticleShapes.modelOnTurning(sl, cards.scale(0.55f * k).unseenByWearer().during(0, 0, ModelFx.pose().forward(1.1f * k).up(0.8f)), who, new Vec3(0, 1.45 * k, 0), 0, 0, 0);
        if (who instanceof ServerPlayer viewer) beforeEyes(viewer, cards.scale(0.62f).during(0, 0, ModelFx.pose().forward(1.35f).up(0.7f).yaw(180)));
        play(sl, who.position(), "thread", 0.9f, 0.7f);
    }

    static void fateTaken(ServerLevel sl, LivingEntity who, int ticks) {
        ParticleShapes.clearModels(sl, who, FATES_TAG);
        ParticleShapes.clearModels(sl, who, CARD_TAG);
        float k = tall(who);
        ParticleShapes.modelOnTurning(sl, FATE_CARD.scale(0.6f * k).lifetime(34).fade(1, 6).during(0, 0, ModelFx.pose().forward(1.1f * k)).during(0, 20, ModelFx.pose().yaw(540), ModelFx.Ease.OUT)
                .key(18, ModelFx.pose().scale(1.15f)).key(34, ModelFx.pose().forward(0.1f).scale(0.12f), ModelFx.Ease.IN), who, new Vec3(0, 1.35 * k, 0), 0, 0, 0);      // it turns over, and goes in
        ModelFx worn = FATE_CARD.scale(0.24f * k).delay(32).lifetime(Math.max(20, ticks - 32)).fade(4, 20).tag(CARD_TAG).unseenByWearer().during(0, 0, ModelFx.pose().right(-0.36f * k).forward(0.06f).yaw(-90));
        int step = Math.max(30, ticks / 44);
        for (int i = 0; i * step < ticks && i < 48; i++) worn = worn.key(i * step, ModelFx.pose().roll(i % 2 == 0 ? 8 : -8), ModelFx.Ease.IN_OUT);         // and hangs from their hip as long as it is theirs
        ParticleShapes.modelOnTurning(sl, worn, who, new Vec3(0, 0.78 * k, 0), 0, 0, 0);
        Later.run(sl, 32, () -> {
            if (!here(who, sl)) return;
            ParticleShapes.ring(sl, GLINT, chest(who), 0.4 * k, 12, 0.05);
            SpellFx.shockRing(sl, who.position(), 2.4 * k, SILVER, 11, 0);
        });
        play(sl, who.position(), "new_fate", 1.2f, 1f);
    }

    // =========================
    // Judge
    // =========================

    /** How the blade is held: blocks to the right, up and ahead, how it leans, its size. */
    private record Grip(float right, float up, float ahead, float yaw, float pitch, float roll, float size) {}

    /** In the hand that hangs beside the body, from the feet; and before the player's own eyes, from the top of the head: low on the right, like an item. */
    private static final Grip IN_HAND = new Grip(0.37f, 0.78f, 0.08f, 0f, 58f, 0f, 0.8f), OWN_HAND = new Grip(0.52f, -0.62f, 0.72f, -14f, 34f, -12f, 0.5f);
    /** A blade its edge ahead: the model's edge is to its right. */
    private static final float EDGE_AHEAD = -90f;
    private static final int SWING = 9, HELD_FOR = 200;

    /** The blade as everyone else sees it and as its holder does. first/last: the drawing that is replaced goes a tick later, so it never blinks. */
    private static void inHand(ServerLevel sl, LivingEntity who, int ticks, String tag, boolean appears, boolean swings) {
        float k = tall(who);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(who) > 160 * 160) continue;
            if (viewer == who) beforeEyesHeld(viewer, blade(OWN_HAND, k, ticks, tag, appears, swings), k);
            ParticleShapes.modelOnFor(viewer, blade(IN_HAND, k, ticks, tag, appears, swings).turning().unseenByWearer(), who, new Vec3(0, IN_HAND.up * k, 0), 0, 0, 0);
        }
    }

    private static void beforeEyesHeld(ServerPlayer viewer, ModelFx model, float k) {
        ParticleShapes.modelOnFor(viewer, model.turningWithHead().firstPersonOnly(), viewer, new Vec3(0, OWN_HAND.up * k, 0), 0, 0, 0);
    }

    private static ModelFx blade(Grip way, float k, int ticks, String tag, boolean appears, boolean swings) {
        ModelFx held = FATE_BLADE.scale(way.size * k).lifetime(ticks).fade(0, 4).tag(tag);
        ModelFx.Pose rest = ModelFx.pose().move(way.ahead * k, 0, way.right * k).rotation(way.yaw, way.pitch, way.roll).spin(EDGE_AHEAD).scale(1f);
        int from = 0;
        if (appears) {                                                                      // drawn out of nothing, point first, turning once
            held = held.fade(3, 4).during(0, 0, rest.up(-0.5f * k).pitch(way.pitch - 50).spin(EDGE_AHEAD - 360).scale(0.2f)).key(12, rest.up(0).frame(0), ModelFx.Ease.OUT_BACK);
            from = 12;
        } else if (swings) {                                                                // back over the shoulder, across, and home
            boolean own = way == OWN_HAND;
            held = held.during(0, 0, rest.up(0)).key(1, ModelFx.pose().yaw(way.yaw + 40).pitch(way.pitch - 45).up(0.22f * k).right((way.right + 0.1f) * k))
                    .key(4, ModelFx.pose().yaw(way.yaw - 75).pitch(own ? 84 : 98).roll(-25).up((own ? 0.1f : 0.3f) * k).right((own ? 0f : -0.05f) * k).forward((way.ahead + 0.25f) * k), ModelFx.Ease.OUT)
                    .key(SWING, rest.up(0).frame(0), ModelFx.Ease.IN_OUT);
            from = SWING;
        } else held = held.during(0, 0, rest).key(1, ModelFx.pose().frame(0));
        return swaying(held.during(0, 0, ModelFx.pose().frame(0)), from, ticks, 30);
    }

    /** Draws it anew for what is left of its time; the drawing before goes a tick later. */
    private static void redraw(ServerLevel sl, LivingEntity who, InHand now, boolean appears, boolean swings) {
        int left = (int) Math.min(HELD_FOR + 6, now.until - sl.getGameTime());
        if (left <= 0) return;
        inHand(sl, who, left, BLADE_TAG + now.times % 2, appears, swings);
        String old = BLADE_TAG + (now.times + 1) % 2;
        if (!appears) Later.run(sl, 1, () -> {
            InHand latest = BLADES.get(who.getUUID());
            if (latest != null && latest.times == now.times && latest.run == now.run) ParticleShapes.clearModels(sl, who, old);
        });
    }

    /** The silver-black blade in the hand (first and third person), until sheathed. */
    static void bladeDrawn(ServerLevel sl, LivingEntity who, int ticks) {
        clearBlade(sl, who);
        InHand first = new InHand(sl.getGameTime() + ticks, 0, ++runs);
        BLADES.put(who.getUUID(), first);
        redraw(sl, who, first, true, false);
        Later.repeat(sl, HELD_FOR, Math.max(1, ticks), t -> {                                  // again and again, so that whoever comes near later sees it too
            InHand now = BLADES.get(who.getUUID());
            if (now == null || now.run != first.run || !here(who, sl)) return false;
            if (t > 0) redrawNext(sl, who, now, false);
            return true;
        });
        float k = tall(who);
        Vec3 palm = who.position().add(0, 0.85 * k, 0).add(Spells.rightOf(who).scale(0.37 * k)).add(Spells.flatLook(who).scale(0.3 * k));
        ParticleShapes.slashBetween(sl, BLACK_LINE.width(0.2f).lifetime(12).sweep(4), palm.add(0, -0.7 * k, 0), palm.add(0, 1.7 * k, 0));         // the night opens a crack, and it is drawn out of there
        ParticleShapes.slashBetween(sl, SILVER_LINE.lifetime(16).sweep(4), palm.add(0, -0.7 * k, 0), palm.add(0, 1.7 * k, 0));
        SpellFx.shockRing(sl, who.position(), 2.6 * k, RIVER, 12, 3);
        ParticleShapes.burst(sl, SNIPPET, palm.add(0, 0.4 * k, 0), 10, 0.03, 0.14);
        ParticleShapes.burst(sl, GLINT, palm.add(0, 0.6 * k, 0), 8, 0.02, 0.1);
        play(sl, who.position(), "blade_drawn", 1.2f, 1f);
    }

    private static void redrawNext(ServerLevel sl, LivingEntity who, InHand now, boolean swings) {
        InHand next = new InHand(now.until, now.times + 1, now.run);
        BLADES.put(who.getUUID(), next);
        redraw(sl, who, next, false, swings);
    }

    private static void clearBlade(ServerLevel sl, LivingEntity who) {
        ParticleShapes.clearModels(sl, who, BLADE_TAG + 0);
        ParticleShapes.clearModels(sl, who, BLADE_TAG + 1);
    }

    static void bladeSheathed(ServerLevel sl, LivingEntity who) {
        if (BLADES.remove(who.getUUID()) == null) return;
        clearBlade(sl, who);
        float k = tall(who);
        Vec3 palm = who.position().add(0, 0.95 * k, 0).add(Spells.rightOf(who).scale(0.37 * k)).add(Spells.flatLook(who).scale(0.4 * k));
        ParticleShapes.burst(sl, SNIPPET, palm, 12, 0.02, 0.1);                               // it comes apart into the threads it cut
        ParticleShapes.burst(sl, GLINT, palm, 5, 0.01, 0.06);
        play(sl, palm, "blade_drawn", 0.5f, 1.35f);
    }

    /** A swing: a thin black slash with a silver edge. */
    static void bladeSwing(ServerLevel sl, LivingEntity who) {
        InHand now = BLADES.get(who.getUUID());
        if (now != null) redrawNext(sl, who, now, true);
        float k = tall(who), roll = sl.getRandom().nextBoolean() ? -24 : -38;
        Vec3 middle = who.position().add(0, who.getBbHeight() * 0.68, 0).add(Spells.flatLook(who).scale(0.35 * k));
        ParticleShapes.slash(sl, BLACK_CUT.radius(2.1f * k).arc(140).width(0.16f * k).lifetime(8).delay(1), middle, who.getYRot(), 0, roll);
        ParticleShapes.slash(sl, SILVER_CUT.radius(2.17f * k).arc(140).lifetime(10).delay(1), middle, who.getYRot(), 0, roll);
        play(sl, middle, "blade_cut", 0.75f, SpellFx.wobble(1.12f));
    }

    /** It cut one branch from the target's fate. */
    static void branchCut(ServerLevel sl, LivingEntity who, LivingEntity target) {
        float k = Mth.clamp(tall(target), 0.7f, 3f), yaw = who.getYRot() + 180;
        ParticleShapes.modelOn(sl, BRANCH.scale(1.25f * k).lifetime(24).fade(1, 10).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(1), ModelFx.Ease.OUT)
                .key(24, ModelFx.pose().frame(2), ModelFx.Ease.IN), target, new Vec3(0, target.getBbHeight() * 0.85, 0), yaw, 0, 0);
        Later.run(sl, 3, () -> {
            Vec3 at = target.position().add(0, target.getBbHeight() * 0.75, 0).add(Spells.rightOf(who).scale(0.2 * k)).subtract(Spells.flatLook(who).scale(target.getBbWidth() * 0.5));
            cutAcross(sl, who, at, 0.75 * k, 0.12f, false);
            ParticleShapes.burst(sl, CUT_SNIPPET, at, 4, 0.03, 0.12);
        });
        play(sl, target.position(), "snap", 0.5f, 1.35f);
    }

    /** One straight line through the air, from the upper right to the lower left of whoever cuts. */
    private static void cutAcross(ServerLevel sl, LivingEntity who, Vec3 at, double half, float width, boolean red) {
        Vec3 slant = Spells.rightOf(who).scale(0.75).add(0, 0.66, 0).scale(half);
        ParticleShapes.slashBetween(sl, BLACK_LINE.width(width), at.add(slant), at.subtract(slant));
        ParticleShapes.slashBetween(sl, SILVER_LINE.width(Math.max(0.05f, width * 0.24f)), at.add(slant.scale(1.12)), at.subtract(slant.scale(1.12)));
        if (red) ParticleShapes.slashBetween(sl, SILVER_LINE.color(CUT).core(0xFFFFE4E8).width(width * 0.3f).lifetime(10).delay(2), at.add(slant.scale(0.6)), at.subtract(slant.scale(0.6)));
    }

    /** Ticks from the call of sever(...) until the cut itself. */
    static final int SEVER_CUTS = 16;

    /** What is cut: "future", "power", "fortune", "bonds" or "life". The target's thread is drawn taut in the air and cut through, once, very cleanly; 'threads' 0 to 9 makes it bigger. */
    static void sever(ServerLevel sl, LivingEntity who, LivingEntity target, String what, int threads) {
        int held = Mth.clamp(threads, 0, 9);
        float k = 0.9f + held * 0.12f, yaw = who.getYRot() + 180;
        Vec3 over = overhead(target, 0.75 * k), at = target.position().add(over);
        String sign = List.of("future", "power", "fortune", "bonds", "life").contains(what) ? what : "life";
        ParticleShapes.model(sl, TAUT.scale(1f, 1.5f * k, 1f).lifetime(46).fade(4, 16).during(0, 0, ModelFx.pose().frame(0)).key(SEVER_CUTS, ModelFx.pose().frame(0))         // the whole of its fate, from the ground to the sky
                .key(SEVER_CUTS + 2, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(SEVER_CUTS + 12, ModelFx.pose().frame(2), ModelFx.Ease.OUT), at, yaw, 0, 0);
        ParticleShapes.slashBetween(sl, SHINE.width(0.3f).lifetime(10).sweep(6), hand(who), at);
        ParticleShapes.model(sl, solid("severed_" + sign).pivot(8, 8, 8).frames(2).smooth().scale(0.85f * k).lifetime(44).fade(4, 12)
                .during(0, 0, ModelFx.pose().forward(0.25f).scale(0.5f)).during(0, 8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(SEVER_CUTS, ModelFx.pose().frame(0))
                .key(SEVER_CUTS + 5, ModelFx.pose().frame(0.55f), ModelFx.Ease.OUT).key(44, ModelFx.pose().frame(1).up(-0.3f), ModelFx.Ease.IN), at, yaw, 0, 0);
        Later.run(sl, SEVER_CUTS, () -> {
            Vec3 before = at.subtract(Spells.flatLook(who).scale(0.4));
            cutAcross(sl, who, before, 2.4 + held * 0.45, 0.3f + held * 0.03f, true);
            ParticleShapes.burst(sl, CUT_SNIPPET, at, 6 + held, 0.03, 0.16);
            ParticleShapes.burst(sl, SNIPPET, at, 6 + held, 0.03, 0.18);
            SpellFx.shockRing(sl, target.position(), 2.5 + held * 0.4, SILVER, 12, 1);
        });
        play(sl, at, "sever", 1.7f, 1f);
    }

    /** How long the sky stays dark after the last blade fell, and how long the great blade over the judge takes to gather. */
    private static final int DARK_AFTER = 70, GATHERS = 30;
    /** How high the point of that blade hangs. */
    private static final double GATHERS_AT = 13;

    /** The world darkens round the judge and a giant blade gathers high above, before the first falls. 'ticks': until the last has fallen; so long it hangs there. */
    static void judgementBegins(ServerLevel sl, LivingEntity who, double radius, int ticks) {
        int all = Math.max(GATHERS + 6, ticks);
        float wide = (float) Math.min(radius, 64) * 2.2f, face = Spells.yawOf(Spells.flatLook(who)), size = 4.6f;
        Vec3 feet = who.position(), point = feet.add(0, GATHERS_AT, 0);
        ParticleShapes.model(sl, NIGHT_DOME.scale(wide, wide * 0.8f, wide).lifetime(all + DARK_AFTER).fade(16, 40).spin(0.05f), feet.add(0, -1, 0), face, 0, 0);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(who) < radius * radius) ScreenImages.showFullScreen(viewer, "bof_judgement", SMALL + "judgement_dark", all + DARK_AFTER - 25);
        }
        ParticleShapes.model(sl, WORD_SEAL_GROUND.scale(11f).lifetime(all + 30).fade(8, 24).spin(0.6f).key(0, ModelFx.pose().scale(1.5f)).key(GATHERS, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.08, 0), face + 180, 0, 0);
        ParticleShapes.modelAlong(sl, BLADE_THREADS.scale(size).lifetime(GATHERS + 10).fade(6, 12).during(0, 0, ModelFx.pose().frame(1).spin(180)).key(GATHERS - 6, ModelFx.pose().frame(0).spin(0), ModelFx.Ease.IN_OUT), point, DOWN);    // threads run together...
        ParticleShapes.modelAlong(sl, JUDGEMENT_BLADE.scale(size).delay(GATHERS / 2).lifetime(all - GATHERS / 2 + 30).fade(GATHERS / 2, 18)                       // ...and are a blade, as long as there is someone to judge
                .key(all - GATHERS / 2, ModelFx.pose().up(-0.8f), ModelFx.Ease.IN_OUT).key(all - GATHERS / 2 + 30, ModelFx.pose().up(-8f), ModelFx.Ease.IN), point, DOWN);
        Later.times(sl, 2, 3, 7, i -> {                                                       // everything near gives it a thread
            for (int j = 0; j < 2; j++) {
                Vec3 foot = feet.add(Vec3.directionFromRotation(0, face + i * 51 + j * 180).scale(9 + i % 3 * 3));
                ParticleShapes.slashBetween(sl, DRAWN.width(0.12f).lifetime(20).sweep(10), foot, point.add(0, 6 + i * 1.3, 0));
            }
        });
        play(sl, feet, "judgement_begins", 2.6f, 1f);
    }

    /** From this high it falls, for this many ticks; the blow is that many ticks into its sound. */
    private static final float FALLS_FROM = 34f;
    private static final int FALL = 8, JUDGEMENT_SOUND_LANDS = 9;

    /** The blade falls on this one (it lands 'ticks' from now). Ends: it dies of it. */
    static void judgementFalls(ServerLevel sl, LivingEntity who, LivingEntity target, int threads, int ticks, boolean ends) {
        int lands = Math.max(1, ticks), starts = Math.max(0, lands - FALL), fall = lands - starts, held = Mth.clamp(threads, 0, 9);
        float size = 2.5f + held * 0.11f, w = wide(target);
        String tag = "bof_judge_" + ++runs;
        ParticleShapes.modelOn(sl, WORD_SEAL_GROUND.scale(3f * w).lifetime(lands + 4).fade(3, 6).key(0, ModelFx.pose().scale(1.8f).spin(-90)).key(lands, ModelFx.pose().scale(0.8f).spin(0), ModelFx.Ease.IN),
                target, new Vec3(0, 0.07, 0), who.getYRot(), 0, 0);
        Vec3[] place = {target.position()};
        ParticleShapes.slashBetween(sl, DRAWN.width(0.1f).lifetime(lands + 3).sweep(3), chest(target), place[0].add(0, FALLS_FROM * 0.8, 0));         // it comes down the thread it is going to cut
        Later.run(sl, starts, () -> {
            if (here(target, sl)) place[0] = target.position();
            ModelFx blade = JUDGEMENT_BLADE.scale(size).lifetime(fall + 30).fade(2, 12).tag(tag).during(0, 0, ModelFx.pose().up(-FALLS_FROM)).key(fall, ModelFx.pose().up(1.5f), ModelFx.Ease.IN);
            ParticleShapes.modelAlong(sl, blade, place[0], DOWN);
            Later.repeat(sl, 2, Math.max(1, fall - 1), t -> {                                   // and finds whoever steps aside
                if (!here(target, sl)) return false;
                if (target.position().distanceToSqr(place[0]) > 0.01) {
                    place[0] = target.position();
                    ParticleShapes.moveModelAlong(sl, tag, place[0], DOWN);
                }
                return true;
            });
        });
        Later.run(sl, Math.max(0, lands - JUDGEMENT_SOUND_LANDS), () -> play(sl, place[0], "judgement_falls", 1.7f, ends ? 0.86f : SpellFx.wobble(1f)));
        Later.run(sl, lands, () -> {
            Vec3 at = place[0], middle = at.add(0, target.getBbHeight() * 0.6, 0);
            RandomSource random = sl.getRandom();
            ParticleShapes.model(sl, CLEFT.scale(5f + held * 0.35f).lifetime(60).fade(0, 34), at.add(0, 0.08, 0), random.nextFloat() * 360f, 0, 0);
            SpellFx.shockRing(sl, at, 4.5 + held * 0.35, SILVER, 9, 0);
            ParticleShapes.burst(sl, SNIPPET, middle, 9 + held, 0.06, 0.32);
            ParticleShapes.burst(sl, CUT_SNIPPET, middle, ends ? 14 : 5, 0.05, 0.24);
            ParticleShapes.modelAlong(sl, BLADE_THREADS.scale(size).delay(17).lifetime(30).fade(9, 17).during(0, 0, ModelFx.pose().up(1.5f)).key(30, ModelFx.pose().frame(1).spin(35), ModelFx.Ease.IN), at, DOWN);         // it stands a moment, then only threads do
            if (!ends) return;
            ParticleShapes.model(sl, pale(target, 26).color(0xE0FFFFFF).fade(0, 18).key(26, ModelFx.pose().up(1.4f).scale(0.8f), ModelFx.Ease.IN), at, target.getYRot(), 0, 0);
            ParticleShapes.model(sl, CUT_STRAND.scale(1.5f).delay(2).lifetime(40).fade(1, 18).key(0, ModelFx.pose().frame(0)).key(40, ModelFx.pose().frame(3).up(-0.3f)), at.add(0, target.getBbHeight() + 0.2, 0), who.getYRot() + 180, 0, 0);
            SpellFx.shockRing(sl, at, 6.5 + held * 0.4, CUT, 12, 2);
        });
    }

    // =========================
    // Gather
    // =========================

    /** How high the river stands, and how long its sound is. */
    private static final double RIVER_DEEP = 0.32;
    private static final int RIVER_SOUND = 110;

    private static String riverTag(Vec3 center) {
        return "bof_river_" + BlockPos.containing(center).toShortString();
    }

    /** The river rises: dark water full of drifting lights over the ground out to 'radius', flowing one way. */
    static void riverRises(ServerLevel sl, Vec3 center, double radius, int ticks) {
        String tag = riverTag(center);
        if (RIVERS.size() > 60) RIVERS.clear();
        RIVERS.put(BlockPos.containing(center), radius);
        Vec3 face = center.add(0, RIVER_DEEP, 0);
        ParticleShapes.model(sl, FATE_RIVER.scale((float) radius * 2, 1f, (float) radius * 2).lifetime(ticks + 30).fade(8, 30).tag(tag)
                .key(0, ModelFx.pose().scale(0.04f).up(-0.3f)).key(34, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT), face, 0, 0, 0);
        for (int i = 0; i < 2; i++) {                                                        // it runs out from their feet
            ParticleShapes.model(sl, RIPPLE.scale((float) radius * 2).delay(i * 9).lifetime(38).key(0, ModelFx.pose().scale(0.02f)).key(38, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                    .during(16, 38, ModelFx.pose().alpha(0f)), face.add(0, 0.08 + i * 0.03, 0), i * 80, 0, 0);
        }
        ParticleShapes.model(sl, STREAMS.scale(16f).lifetime(40).fade(4, 24).spin(4f).key(0, ModelFx.pose().scale(0.1f)).key(26, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), face.add(0, 0.06, 0), 0, 0, 0);
        ParticleShapes.ring(sl, DROP, face.add(0, 0.2, 0), 1.2, 18, 0.12);
        play(sl, center, "river", 2.4f, 1f);
    }

    /** Every 10 ticks: it flows this way ('flow' is flat and of length 1). */
    static void riverBeat(ServerLevel sl, Vec3 center, double radius, Vec3 flow) {
        RandomSource random = sl.getRandom();
        float yaw = Spells.yawOf(flow);
        String tag = riverTag(center);
        Vec3 face = center.add(0, RIVER_DEEP, 0);
        for (int i = 0; i < 3; i++) {                                                         // long lights slide along it, a few at a time, each for four seconds
            double r = radius * 0.82 * (i == 0 ? 0.45 * random.nextDouble() : Math.sqrt(random.nextDouble()));
            Vec3 at = face.add(Vec3.directionFromRotation(0, random.nextFloat() * 360f).scale(r)).add(0, 0.05 + i * 0.03, 0);
            float broad = 5f + random.nextFloat() * 4f, run = 11f + random.nextFloat() * 5f;
            ParticleShapes.model(sl, CURRENT.color(0xB4FFFFFF).scale(broad, 1f, broad * 0.8f).lifetime(80).fade(22, 26).tag(tag).during(0, 0, ModelFx.pose().frame(random.nextInt(2)).forward(-run * 0.5f))
                    .key(80, ModelFx.pose().forward(run * 0.5f)), at, yaw + random.nextFloat() * 10 - 5, 0, 0);
        }
        long now = sl.getGameTime() / 10;
        if (now % 2 == 0) {                                                                   // and drops over it, adrift
            Vec3 at = face.add(Vec3.directionFromRotation(0, random.nextFloat() * 360f).scale(radius * 0.7 * Math.sqrt(random.nextDouble())));
            ParticleShapes.model(sl, swaying(DRIFTING.scale(1.5f).lifetime(100).fade(20, 24).tag(tag).key(0, ModelFx.pose().frame(0)), 0, 100, 28)
                    .during(0, 0, ModelFx.pose().forward(-5f)).during(0, 100, ModelFx.pose().forward(6f)), at, yaw, 0, 0);
        }
        if (now % (RIVER_SOUND / 10) == 0) play(sl, center, "river", 1.8f, SpellFx.wobble(1f, 0.03f));
    }

    static void riverEnds(ServerLevel sl, Vec3 center) {
        Double radius = RIVERS.remove(BlockPos.containing(center));
        ParticleShapes.clearModels(sl, center, riverTag(center));
        if (radius == null) return;
        float wide = (float) (radius * 2);
        ParticleShapes.model(sl, FATE_RIVER.scale(wide, 1f, wide).lifetime(34).fade(0, 26).key(34, ModelFx.pose().scale(0.55f).up(-0.45f), ModelFx.Ease.IN), center.add(0, RIVER_DEEP, 0), 0, 0, 0);
        ParticleShapes.model(sl, RIPPLE.scale(wide).lifetime(30).fade(4, 0).key(30, ModelFx.pose().scale(0.03f), ModelFx.Ease.IN), center.add(0, RIVER_DEEP + 0.06, 0), 0, 0, 0);
        play(sl, center, "ripple", 1.4f, 0.7f);
    }

    /** An end is named: a silver hourglass of thread hangs over the creature and runs out in 'ticks'. What: "death", "sleep", "exile", "service" or "forgiveness". */
    static void edictSpoken(ServerLevel sl, LivingEntity who, LivingEntity target, String what, int ticks) {
        ParticleShapes.clearModels(sl, target, EDICT_TAG);
        float k = Mth.clamp(tall(target), 0.8f, 2.2f);
        Vec3 over = overhead(target, 0.35);
        ParticleShapes.modelOn(sl, HOURGLASS.scale(0.8f * k).lifetime(ticks + 4).fade(8, 4).spin(0.7f).tag(EDICT_TAG).during(0, 0, ModelFx.pose().up(1.6f * k).roll(180).frame(0))
                .during(0, 16, ModelFx.pose().up(0).roll(0), ModelFx.Ease.OUT).during(16, ticks, ModelFx.pose().frame(1)), target, over, 0, 0, 0);          // it is turned over, and runs
        ParticleShapes.modelOn(sl, endSign(what).scale(0.42f * k).lifetime(ticks + 4).fade(12, 4).spin(-1.6f).tag(EDICT_TAG).during(0, 0, ModelFx.pose().scale(0.2f)).during(8, 20, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK),
                target, over.add(0, 1.72 * k, 0), 0, 0, 0);
        if (who.level() == sl && who.distanceToSqr(target) < 64 * 64) word(sl, who, target);
        else word(sl, target, target);
        play(sl, target.position(), "edict", 1.6f, 1f);
        if (who.level() == sl && who != target && who.distanceToSqr(target) > 40 * 40) play(sl, who.position(), "edict", 1f, 1f);
    }

    /** The word is taken back: the hourglass turns over once more and comes apart into thread. */
    static void edictUndone(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, EDICT_TAG);
        float k = Mth.clamp(tall(target), 0.8f, 2.2f);
        Vec3 over = target.position().add(overhead(target, 0.35));
        ParticleShapes.model(sl, HOURGLASS.scale(0.8f * k).lifetime(16).fade(0, 10).during(0, 0, ModelFx.pose().frame(1)).key(16, ModelFx.pose().frame(0).roll(180).up(1.6f * k).scale(0.7f), ModelFx.Ease.OUT), over, 0, 0, 0);
        ParticleShapes.burst(sl, SNIPPET, over.add(0, 0.8 * k, 0), 16, 0.04, 0.16);
    }

    /** The solid sign of an end: "forgiveness" (or "forgiven") is the hand with the light. */
    private static ModelFx endSign(String what) {
        String id = what.startsWith("forgiv") ? "forgiven" : List.of("death", "sleep", "exile", "service").contains(what) ? what : "death";
        return solid("sign_end_" + id).pivot(8, 8, 8);
    }

    static void edictComes(ServerLevel sl, LivingEntity target, String what) {
        ParticleShapes.clearModels(sl, target, EDICT_TAG);
        float k = Mth.clamp(tall(target), 0.8f, 2.2f), w = wide(target), yaw = target.getYRot();
        Vec3 feet = target.position(), over = feet.add(overhead(target, 0.35)), middle = feet.add(0, target.getBbHeight() * 0.6, 0);
        ParticleShapes.model(sl, HOURGLASS.scale(0.8f * k).lifetime(14).fade(0, 9).during(0, 0, ModelFx.pose().frame(1)).key(14, ModelFx.pose().scale(1.35f).up(-0.2f), ModelFx.Ease.OUT), over, 0, 0, 0);      // the last grain
        ParticleShapes.model(sl, endSign(what).scale(0.6f * k).lifetime(30).fade(0, 14).key(8, ModelFx.pose().scale(1.7f), ModelFx.Ease.OUT_BACK).key(30, ModelFx.pose().up(0.5f)), over.add(0, 1.1 * k, 0), yaw, 0, 0);
        ParticleShapes.burst(sl, SNIPPET, over.add(0, 0.6 * k, 0), 14, 0.05, 0.2);
        switch (what) {
            case "sleep" -> {
                ParticleShapes.model(sl, SHROUD.scale(w, target.getBbHeight() / 1.95f, w).lifetime(34).fade(3, 18).during(0, 0, ModelFx.pose().frame(0).up(0.7f)).key(12, ModelFx.pose().frame(2).up(0), ModelFx.Ease.IN)
                        .key(18, ModelFx.pose().frame(3), ModelFx.Ease.OUT), feet, yaw, 0, 0);
                ParticleShapes.ring(sl, DROP, middle, 0.6 * w, 8, 0.01);
            }
            case "exile" -> {                                                                  // folded up like paper, and drawn off along a thread
                ParticleShapes.model(sl, pale(target, 18).fade(0, 6).key(18, ModelFx.pose().up(3.5f).scale(0.12f).spin(400), ModelFx.Ease.IN), feet, yaw, 0, 0);
                ParticleShapes.model(sl, FOLDED.scale(1.3f * k).delay(2).lifetime(22).fade(2, 4).key(8, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT).key(22, ModelFx.pose().up(9f).scale(0.3f), ModelFx.Ease.IN), middle, yaw, 0, 0);
                ParticleShapes.slashBetween(sl, DRAWN.lifetime(26).sweep(5), middle, middle.add(0, 14, 0));
            }
            case "service" -> {
                ParticleShapes.modelOn(sl, KNOT.scale(0.75f * w).lifetime(40).fade(2, 14).during(0, 0, ModelFx.pose().frame(0).scale(1.8f)).key(12, ModelFx.pose().frame(1).scale(0.8f), ModelFx.Ease.IN), target,
                        new Vec3(0, target.getBbHeight() * 0.8, 0), yaw, 90, 0);
                for (int i = 0; i < 4; i++) ParticleShapes.slashBetween(sl, DRAWN.lifetime(30).sweep(7).delay(i), middle.add((i % 2 - 0.5) * 1.2 * w, 7, (i / 2 - 0.5) * 1.2 * w), middle.add((i % 2 - 0.5) * 0.7 * w, 0.2, (i / 2 - 0.5) * 0.4 * w));      // strings from above
            }
            case "forgiveness", "forgiven" -> {
                ParticleShapes.modelOn(sl, BENT_RIGHT.scale(w, target.getBbHeight() / 1.85f, w).lifetime(50).fade(8, 20).spin(2f).key(0, ModelFx.pose().scale(0.5f)).key(20, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), target, Vec3.ZERO, 0, 0, 0);
                SpellFx.risingRings(sl, feet, 1.8 * w, target.getBbHeight() + 0.5, 4, GOLD);
                ParticleShapes.burst(sl, GLINT, middle, 20, 0.03, 0.16);
            }
            default -> {
                ParticleShapes.model(sl, CUT_STRAND.scale(1.3f * k).lifetime(44).fade(0, 20).during(0, 0, ModelFx.pose().frame(0)).key(44, ModelFx.pose().frame(3).up(-0.4f)), over, yaw, 0, 0);
                ParticleShapes.model(sl, pale(target, 28).fade(0, 20).key(12, ModelFx.pose().pitch(-20)).key(28, ModelFx.pose().pitch(-88), ModelFx.Ease.IN), feet, yaw, 0, 0);
                cutAcross(sl, target, middle, 1.8 * w, 0.26f, true);
                ParticleShapes.burst(sl, CUT_SNIPPET, middle, 14, 0.04, 0.2);
            }
        }
        SpellFx.shockRing(sl, feet, 3.4 * w, what.startsWith("forgiv") ? GOLD : SILVER, 12, 2);
        play(sl, target.position(), "edict_comes", 1.7f, what.startsWith("forgiv") ? 1.12f : 1f);
    }

    /** Eternal Life: the body comes apart into the river; drops drift together at the place for 'ticks'. */
    static void intoTheRiver(ServerLevel sl, LivingEntity who, int ticks) {
        intoTheRiver(sl, who, who.position(), ticks);
    }

    static void intoTheRiver(ServerLevel sl, LivingEntity who, Vec3 feet, int ticks) {
        float k = tall(who), yaw = who.getYRot();
        int wait = Math.max(30, ticks);
        ParticleShapes.model(sl, pale(who, 16).fade(0, 14).key(16, ModelFx.pose().up(-0.5f * k).scale(0.95f), ModelFx.Ease.IN), feet, yaw, 0, 0);
        ParticleShapes.model(sl, BODY_OF_DROPS.scale(k).lifetime(20).fade(2, 0).during(0, 0, ModelFx.pose().frame(2)).key(4, ModelFx.pose().frame(2)).key(20, ModelFx.pose().frame(0), ModelFx.Ease.IN), feet, yaw, 0, 0);           // nothing but drops, and they fall
        ParticleShapes.model(sl, BODY_OF_DROPS.scale(k).delay(20).lifetime(wait - 18).fade(0, 6).during(0, 0, ModelFx.pose().frame(0)).key((wait - 20) / 2, ModelFx.pose().frame(0.35f)).key(wait - 22, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT)
                .during(0, wait - 22, ModelFx.pose().spin(360), ModelFx.Ease.IN_OUT), feet, yaw, 0, 0);                                       // but the river gives back what it is given
        ParticleShapes.model(sl, RIVER_POOL.scale(6.5f * k).lifetime(wait + 14).fade(8, 16).spin(0.5f).key(0, ModelFx.pose().scale(0.15f)).key(22, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.05, 0), 0, 0, 0);
        ParticleShapes.model(sl, STREAMS.scale(7.5f * k).delay(14).lifetime(wait - 4).fade(18, 12).spin(-1.4f), feet.add(0, 0.09, 0), 0, 0, 0);
        ParticleShapes.burst(sl, DROP, feet.add(0, who.getBbHeight() * 0.62, 0), 24, 0.03, 0.16);
        ParticleShapes.model(sl, CUT_STRAND.scale(0.9f * k).lifetime(34).fade(1, 16).key(0, ModelFx.pose().frame(0)).key(34, ModelFx.pose().frame(3).up(-0.3f)), feet.add(0, who.getBbHeight() + 0.2, 0), yaw + 180, 0, 0);
        Later.repeat(sl, 20, wait - 10, t -> {
            ParticleShapes.model(sl, RIPPLE.scale(5f * k).lifetime(24).key(0, ModelFx.pose().scale(1f).alpha(0f)).key(8, ModelFx.pose().alpha(1f)).key(24, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), feet.add(0, 0.11, 0), t * 40, 0, 0);
            return true;
        });
        play(sl, feet, "into_river", 1.6f, 1f);
    }

    /** ...and they step out of it again, the three behind them for a breath. */
    static void outOfTheRiver(ServerLevel sl, LivingEntity who) {
        outOfTheRiver(sl, who, who.position());
    }

    static void outOfTheRiver(ServerLevel sl, LivingEntity who, Vec3 feet) {
        float k = tall(who), yaw = who.getYRot(), size = 1.15f * k;
        ParticleShapes.model(sl, pale(who, 16).fade(0, 12).key(0, ModelFx.pose().scale(1.15f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet, yaw, 0, 0);
        ModelFx[] three = {WEAVER, GATHERER, JUDGE};
        for (int i = 0; i < 3; i++) {                                                         // the weaver, the gatherer, the judge, as they always stand
            float right = (1 - i) * 0.86f * size, back = i == 1 ? -1.55f * size : -1.25f * size;
            sister(sl, three[i], feet, yaw, right, back, size, i * 3);
            if (i == 0) sister(sl, WEAVERS_LOOM, feet, yaw, right, back, size, 0);
            if (i == 2) sister(sl, RISING, feet, yaw, right, back, size, 6);
        }
        ParticleShapes.model(sl, RIVER_POOL.scale(7f * size).lifetime(66).fade(2, 34).spin(-0.5f), feet.add(0, 0.05, 0), 0, 0, 0);
        ParticleShapes.model(sl, STREAMS.scale(7f * size).lifetime(60).fade(2, 34).spin(-2f), feet.add(0, 0.09, 0), 0, 0, 0);
        for (int i = 0; i < 10; i++) {                                                        // water runs up off them
            Vec3 foot = feet.add(Vec3.directionFromRotation(0, i * 36).scale(0.45 * k));
            ParticleShapes.slashBetween(sl, SHINE.lifetime(13).sweep(6).delay(i % 4), foot, foot.add(0, (1.4 + i % 3 * 0.4) * k, 0));
        }
        SpellFx.shockRing(sl, feet, 5 * k, SILVER, 14, 0);
        SpellFx.shockRing(sl, feet, 3.5 * k, RIVER, 16, 4);
        Vec3 middle = feet.add(0, who.getBbHeight() * 0.62, 0);
        ParticleShapes.burst(sl, DROP, middle, 26, 0.06, 0.26);
        ParticleShapes.burst(sl, GLINT, middle, 16, 0.04, 0.2);
        play(sl, feet, "out_of_river", 1.8f, 1f);
    }

    /** One of them rises out of the water, stands for a breath and is gone. */
    private static void sister(ServerLevel sl, ModelFx her, Vec3 feet, float yaw, float right, float back, float size, int delay) {
        ParticleShapes.model(sl, her.noAura().seeThrough().scale(size).delay(delay).lifetime(60).fade(12, 26).during(0, 0, ModelFx.pose().right(right).forward(back).up(-0.45f * size))
                .during(0, 18, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(60, ModelFx.pose().frame(3)), feet, yaw, 0, 0);
    }

    /** Severing blows (Sequence 1, passive): now and then the plain blow of a judge leaves a thin cut in the air. */
    static void severingBlow(ServerLevel sl, LivingEntity who, LivingEntity target) {
        Vec3 at = chest(target).subtract(Spells.flatLook(who).scale(target.getBbWidth() * 0.5 + 0.1));
        cutAcross(sl, who, at, 1.0 * Math.min(wide(target), 3), 0.11f, true);
        ParticleShapes.burst(sl, CUT_SNIPPET, at, 4, 0.03, 0.12);
        play(sl, at, "blade_cut", 0.8f, SpellFx.wobble(0.9f));
    }

    /** A prayer reaches the Weaver of All Fates: one thread lights up, for that player alone. */
    static void prayerHeard(ServerPlayer viewer) {
        beforeEyes(viewer, STRANDS.scale(0.5f).lifetime(70).fade(10, 24).during(0, 0, ModelFx.pose().frame(0).forward(1.3f).right(0.62f).up(0.5f))
                .key(16, ModelFx.pose().up(0.05f), ModelFx.Ease.OUT).key(26, ModelFx.pose().scale(1.12f)).key(40, ModelFx.pose().scale(1f)).key(70, ModelFx.pose().up(0.12f)));
        if (viewer.level() instanceof ServerLevel sl) {
            Later.run(sl, 16, () -> {
                Vec3 at = viewer.getEyePosition().add(Spells.flatLook(viewer).scale(1.3)).add(Spells.rightOf(viewer).scale(0.62));
                lineFor(viewer, SHINE.width(0.14f).lifetime(14).sweep(8), at.add(0, 0.7, 0), at.add(0, -0.05, 0));
                for (int i = 0; i < 5; i++) ParticleShapes.spawnFor(viewer, GLINT.size(0.06f), at.add(SpellFx.jitter(0.1)), SpellFx.jitter(0.02));
            });
        }
        playFor(viewer, viewer.getEyePosition(), "prayer", 0.9f, 1f);
    }

    /** What these looks remember of someone, forgotten. Safe to call at any time (EternalEdictFx.forget does). */
    static void forget(UUID id) {
        LOOMS.remove(id);
        BLADES.remove(id);
    }
}
