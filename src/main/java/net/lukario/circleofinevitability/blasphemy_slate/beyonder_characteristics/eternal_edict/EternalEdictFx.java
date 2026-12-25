package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Looks and sounds of keys 1 to 4 of the Eternal Edict Pathway (EternalEdict.java), and the pieces every key shares. The
 * abilities only call these. Its colours are moonlit silver, river blue and white linen; muted red is only ever a cut.
 * The models are drawn by tools/model_gen/blade_of_fate (docs/pathways/eternal_edict/ETERNAL_EDICT.md).
 */
public final class EternalEdictFx {

    // =========================
    // Colors (0xAARRGGBB)
    // =========================
    public static final int SILVER = 0xFFD8E2EE, RIVER = 0xFF8FB4D8, DARK = 0xFF1A1C26, LINEN = 0xFFF2F0EA;
    public static final int CUT = 0xFFB03A4A, WOOD = 0xFF7A4A2A, GOLD = 0xFFE0C070, VIOLET = 0xFF8A6AB0;

    /** Wheel icons: textures/gui/ability_menus/blade_of_fate. Small icons: textures/gui/blade_of_fate. */
    static final String WHEEL = "ability_menus/blade_of_fate/", SMALL = "blade_of_fate/";

    // =========================
    // Particles
    // =========================
    static final ParticleFx GLINT = ParticleFx.of("fx/sparkle")
            .color(0xFFF6FAFF).endColor(0x008FB4D8).size(0.12f).endSize(0.04f).sizeRandom(0.35f)
            .lifetime(22, 10).gravity(0.004f).friction(0.9f).glow();
    static final ParticleFx DROP = ParticleFx.of("fx/droplet")
            .color(0xFFE6EEF8).endColor(0x008FB4D8).size(0.08f).endSize(0.05f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(0.05f).friction(0.96f).glow();
    static final ParticleFx NOTES = ParticleFx.of("fx/note")
            .color(0xFFE6EEF8).endColor(0x008FB4D8).size(0.16f).endSize(0.12f).sizeRandom(0.3f)
            .lifetime(26, 10).gravity(-0.015f).friction(0.92f).glow();
    /** A bit of torn thread. */
    static final ParticleFx SNIPPET = ParticleFx.of("fx/sliver")
            .color(0xFFE6EEF8).endColor(0x00D8E2EE).size(0.13f).endSize(0.09f).sizeRandom(0.4f)
            .lifetime(22, 8).gravity(0.04f).friction(0.92f).spin(14f).randomRotation().glow();
    /** The same, from a cut. */
    static final ParticleFx CUT_SNIPPET = SNIPPET.color(CUT).endColor(0x00701E2C);
    static final ParticleFx LINES = ParticleFx.of("fx/text_line")
            .color(0xE0D8E2EE).endColor(0x008FB4D8).size(0.12f).endSize(0.08f).sizeRandom(0.3f)
            .lifetime(22, 8).gravity(-0.01f).friction(0.92f).glow();

    // =========================
    // Lines
    // =========================
    /** A thread of fate: hair-thin, white in its middle, seen by day and by night. */
    static final SlashFx THREAD = SlashFx.line("slash/smooth")
            .color(0xB0D8E2EE).core(0xF0FFFFFF).translucent().width(0.055f).taper(SlashFx.Taper.UNIFORM).lifetime(6).sweep(1);
    /** One that draws itself from its first end to its second. */
    static final SlashFx DRAWN = THREAD.width(0.07f).lifetime(12).sweep(5);
    /** The light round a thread that something runs along. */
    static final SlashFx SHINE = SlashFx.line("slash/smooth")
            .color(0x90A8C8E8).core(0x80FFFFFF).width(0.22f).taper(SlashFx.Taper.COMET).lifetime(9).sweep(4);
    /** The knife's cut: a thin red crescent. */
    static final SlashFx CUTTING = SlashFx.arc("slash/smooth")
            .color(0xE0B03A4A).core(0xF0FFE4E8).translucent().radius(1.1f).arc(120).width(0.16f).lifetime(9).sweep(2);

    // =========================
    // Models (tools/model_gen/blade_of_fate/models.py says where each one's pivot is)
    // =========================
    static final ModelFx VIOLIN = ModelFx.of("blade_of_fate/violin").pivot(8, -14.5f, 8).glow();
    static final ModelFx BOW = ModelFx.of("blade_of_fate/bow").pivot(8, 8, 8.1f).glow();
    static final ModelFx NOTE = shining("note").pivot(8, 8, 8).frames(3);
    static final ModelFx STAVE_RING = shining("stave_ring").pivot(8, 8, 8);
    static final ModelFx STAVE_CIRCLE = shining("stave_circle");
    static final ModelFx STAVE_RIBBON = shining("stave_ribbon").pivot(8, -16, 8);
    static final ModelFx STRINGS = shining("strings").pivot(8, -16, 8).frames(3);
    static final ModelFx SCORE = ModelFx.of("blade_of_fate/score").pivot(8, 8, 8).frames(9).smooth().glow().seeThrough();
    static final ModelFx EYE_CLOTH = ModelFx.of("blade_of_fate/eye_cloth").pivot(8, -1.28f, 8).frames(2).smooth();
    static final ModelFx BEAD = shining("bead").pivot(8, 8, 8);
    static final ModelFx STRANDS = shining("strands").frames(9);
    static final ModelFx DROP_RING = shining("drop_ring").pivot(8, 8, 8);
    static final ModelFx TWITCH = shining("twitch").pivot(8, 8, 8).frames(3).smooth();
    static final ModelFx RIVER_POOL = shining("river_pool");
    static final ModelFx RIPPLE = shining("ripple");
    static final ModelFx DOUBLE = shining("double");
    static final ModelFx SCRIPT = shining("script_line").pivot(8, 8, 8).frames(2).smooth();
    static final ModelFx LETTER = shining("letter").pivot(8, 8, 8).frames(16);
    static final ModelFx LETTER_RING = shining("letter_ring").pivot(8, 8, 8).frames(2).smooth();
    static final ModelFx WORD_SEAL = shining("word_seal").pivot(8, 8, 8);
    static final ModelFx WORD_SEAL_GROUND = shining("word_seal_ground");
    static final ModelFx SEWN_LIPS = ModelFx.of("blade_of_fate/sewn_lips").pivot(8, 8, 8).frames(7).smooth().glow().seeThrough();
    static final ModelFx MIRROR = shining("mirror").pivot(8, 8, 8).frames(3).smooth();
    static final ModelFx FALLEN = shining("fallen");
    static final ModelFx THREAD_WALL = shining("thread_wall").pivot(8, -16, 8).frames(2).smooth();
    static final ModelFx HEART_HOLD = shining("heart_hold").pivot(8, -12.2f, 8);
    static final ModelFx TIMER = shining("timer").pivot(8, 8, 8).frames(9);

    /** Made of light: not darkened by night or by the way it faces, and see-through where its picture is. */
    static ModelFx shining(String name) {
        return ModelFx.of("blade_of_fate/" + name).glow().unshaded().seeThrough();
    }

    /** The ids that have a sign of their own (tools/model_gen/blade_of_fate/pictures.py, SIGNS); any other shows a drop. */
    private static final Set<String> SIGNS = Set.of("wound", "fire", "luck", "mind", "desire", "sickness", "fear", "fall", "silence",
            "guess_strike", "guess_run", "guess_power", "guess_bleed");

    /** The small solid sign of this id, one block across at scale 1. */
    static ModelFx sign(String id) {
        return SIGNS.contains(id) ? ModelFx.of("blade_of_fate/sign_" + id).pivot(8, 8, 8).glow().seeThrough() : BEAD.scale(0.7f);
    }

    /** How far over a creature a sign hangs: clear of the strands, which hang lower. */
    private static final double SIGN_ABOVE = 0.98;

    static final String MUSIC_TAG = "bof_music", CLOTH_TAG = "bof_cloth", CHANGE_TAG = "bof_change", VOW_TAG = "bof_vow";
    static final String AHEAD_TAG = "bof_ahead", REACH_TAG = "bof_reach", LIVE_TAG = "bof_live", GUESS_TAG = "bof_guess";

    /** Who plays now, whose eyes are covered, whose guess hangs somewhere: a number that ends the older loop when it changes. */
    private static final Map<UUID, Integer> PLAYING = new HashMap<>(), COVERED = new HashMap<>(), GUESSING = new HashMap<>();
    /** When a sign was last shown over a creature and how many stand there already, so two never hide each other. */
    private static final Map<UUID, long[]> SIGNS_OVER = new HashMap<>();
    /** When the wall of threads round someone last shimmered. */
    private static final Map<UUID, Long> WALL_SHOWN = new HashMap<>();
    private static int runs;

    private EternalEdictFx() {}

    // =========================
    // Places on a body
    // =========================

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.62, 0);
    }

    /** Over the head, and over the name too where one is written there. */
    static Vec3 overhead(Entity entity, double more) {
        return new Vec3(0, entity.getBbHeight() + more + (entity.hasCustomName() || entity instanceof Player ? 0.35 : 0), 0);
    }

    /** Where the fingers that hold a thread are. */
    static Vec3 hand(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.66, 0)
                .add(Spells.flatLook(entity).scale(entity.getBbWidth() * 0.8)).add(Spells.rightOf(entity).scale(entity.getBbWidth() * 0.45));
    }

    static Vec3 lips(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.83, 0).add(Spells.flatLook(entity).scale(entity.getBbWidth() * 0.55));
    }

    /** How much bigger than a player this creature is, within reason: for what is worn. */
    static float tall(Entity entity) {
        return Mth.clamp(entity.getBbHeight() / 1.8f, 0.4f, 4f);
    }

    static float wide(Entity entity) {
        return Mth.clamp(entity.getBbWidth() / 0.6f, 0.7f, 5f);
    }

    // =========================
    // Shared pieces
    // =========================

    /** True while a look is shown without its sound (EternalEdictLooks: whoever borrows it has a sound of its own). */
    private static boolean quiet;

    /** Shows these looks without what they play at once. One that plays something later asks isQuiet() now and keeps the answer. */
    static void quietly(Runnable looks) {
        boolean before = quiet;
        quiet = true;
        try {
            looks.run();
        } finally {
            quiet = before;
        }
    }

    static boolean isQuiet() {
        return quiet;
    }

    /** One of the Pathway's own sounds (ModSounds.BLADE_OF_FATE), heard by everyone near. */
    static void play(ServerLevel sl, Vec3 at, String sound, float volume, float pitch) {
        if (quiet) return;
        Spells.sound(sl, at, ModSounds.BLADE_OF_FATE.get(sound).get(), volume, pitch);
    }

    /** The same, heard by one player only. */
    static void playFor(ServerPlayer viewer, Vec3 at, String sound, float volume, float pitch) {
        if (quiet) return;
        SpellFx.soundFor(viewer, at, ModSounds.BLADE_OF_FATE.get(sound), volume, pitch);
    }

    /** A straight line only one player sees (ParticleShapes.slashBetween for one pair of eyes). */
    static void lineFor(ServerPlayer viewer, SlashFx line, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 1.0e-3) return;
        Vec3 dir = delta.scale(1 / length);
        Vec3 forward = dir.cross(Math.abs(dir.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
        float pitch = (float) Math.toDegrees(-Math.asin(Mth.clamp(forward.y, -1, 1))), yaw = Spells.yawOf(forward);
        Vec3 right = new Vec3(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
        Vec3 up = right.cross(Vec3.directionFromRotation(pitch, yaw)).normalize();
        float roll = (float) Math.toDegrees(Math.atan2(dir.dot(up), dir.dot(right)));
        ParticleShapes.spawnFor(viewer, line.rotation(yaw, pitch, roll).radius((float) (length / 2)), from.add(to).scale(0.5), Vec3.ZERO);
    }

    /** Models with this tag on 'entity' are gone, for one pair of eyes. */
    static void clearFor(ServerPlayer viewer, Entity entity, String tag) {
        ParticleShapes.spawnFor(viewer, ModelFx.clearing(entity, tag), entity.position(), Vec3.ZERO);
    }

    /** What the viewer wears on the head, shown to the viewer alone, in first person too. */
    static void beforeEyes(ServerPlayer viewer, ModelFx model) {
        Vec3 eyes = new Vec3(0, viewer.getEyeHeight() - viewer.getBbHeight(), 0);
        ParticleShapes.modelOnFor(viewer, model.turningWithHead().seenByWearer(), viewer, eyes, 0, 0, 0);
    }

    private static SlashFx thread(int color) {
        return THREAD.color(color & 0x00FFFFFF | 0xB0000000);
    }

    /** A thread of fate drawn between two creatures, following both for 'ticks'. Seen by everyone. */
    static void thread(ServerLevel sl, LivingEntity from, LivingEntity to, int color, int ticks) {
        SpellFx.tether(sl, thread(color), () -> from.isAlive() && from.level() == sl ? hand(from) : null,
                () -> to.isAlive() && to.level() == sl ? chest(to) : null, ticks);
    }

    /** The same, seen by one player only. */
    static void threadFor(ServerPlayer viewer, LivingEntity from, LivingEntity to, int color, int ticks) {
        if (!(viewer.level() instanceof ServerLevel sl)) return;
        SlashFx line = thread(color).lifetime(5);
        Later.repeat(sl, 2, Math.max(1, ticks), t -> {
            if (gone(viewer, from, sl) || gone(viewer, to, sl)) return false;
            lineFor(viewer, line, from == viewer ? hand(viewer) : chest(from), to == viewer ? hand(viewer) : chest(to));
            return true;
        });
    }

    private static boolean gone(ServerPlayer viewer, LivingEntity entity, ServerLevel sl) {
        return viewer.hasDisconnected() || viewer.level() != sl || !entity.isAlive() || entity.level() != sl;
    }

    /** The strands a holder has of this creature, hanging over its head and seen by the holder alone. Call it again to refresh (it lives about 2 seconds); 0 clears it. */
    static void strands(ServerPlayer holder, LivingEntity target, int count, int max) {
        String tag = "bof_strands_" + holder.getUUID();
        clearFor(holder, target, tag);
        if (count <= 0) return;
        ModelFx held = STRANDS.scale(0.42f).lifetime(46).fade(0, 8).tag(tag).key(0, ModelFx.pose().frame(Math.min(count, 9) - 1));
        if (count >= max) held = held.aura(0x30A8C8F0, 0.05f, 2);                 // all it can give
        ParticleShapes.modelOnFor(holder, held, target, overhead(target, 0.22), holder.getYRot() + 180, 0, 0);
    }

    /** A silver bead runs down a thread from the target into the holder's hand. */
    static void threadGathered(ServerLevel sl, LivingEntity holder, LivingEntity target, int now) {
        Vec3 palm = hand(holder), way = chest(target).subtract(palm);
        double length = way.length();
        if (length < 0.05) return;
        int ticks = Mth.clamp((int) (6 + length * 0.5), 7, 16);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(ticks + 4).sweep(3), chest(target), palm);
        float yaw = Spells.yawOf(way), pitch = 90f - (float) Math.toDegrees(Math.asin(Mth.clamp(way.y / length, -1, 1)));
        ModelFx bead = BEAD.scale(0.2f).lifetime(ticks + 3).fade(1, 3)                   // its tip looks back the way it came
                .key(0, ModelFx.pose().up((float) length)).key(ticks, ModelFx.pose().up(0.05f), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOn(sl, bead, holder, palm.subtract(holder.position()), yaw, pitch, 0);
        play(sl, palm, "thread", 0.7f, 0.9f + Math.min(now, 9) * 0.06f);                 // each one a little higher
        Later.run(sl, ticks, () -> ParticleShapes.burst(sl, GLINT, hand(holder), 3, 0.01, 0.04));
    }

    /** Threads snap: used up on the target. */
    static void threadsSpent(ServerLevel sl, LivingEntity holder, LivingEntity target, int used) {
        if (used <= 0) return;
        boolean heard = !isQuiet();
        Vec3 over = overhead(target, 0.22);
        ParticleShapes.modelOn(sl, STRANDS.scale(0.5f).lifetime(14).fade(1, 6)
                .key(0, ModelFx.pose().frame(Math.min(used, 9) - 1)).key(4, ModelFx.pose().up(0.05f)).key(14, ModelFx.pose().up(-0.7f), ModelFx.Ease.IN),
                target, over, holder.getYRot() + 180, 0, 0);
        Later.run(sl, 3, () -> {
            Vec3 at = target.position().add(over).add(0, 0.42, 0);
            ParticleShapes.slash(sl, CUTTING.radius(0.7f), at.subtract(Spells.flatLook(holder).scale(0.7)), holder.getYRot(), 0, 8);
            ParticleShapes.burst(sl, SNIPPET, at, 3 + used * 2, 0.03, 0.12);
            if (heard) play(sl, at, "snap", 0.8f, SpellFx.wobble(1.1f));
        });
    }

    /** A silver line through the body from the caster's side, and what it leaves in the air. */
    private static void cutThrough(ServerLevel sl, LivingEntity caster, LivingEntity target, float roll, float size) {
        ParticleShapes.slash(sl, CUTTING.radius(size), chest(target).subtract(Spells.flatLook(caster).scale(size * 0.8)), caster.getYRot(), 0, roll);
        ParticleShapes.burst(sl, CUT_SNIPPET, chest(target), 5, 0.04, 0.16);
    }

    // =========================
    // Key 1: Fate Sensation
    // =========================

    /** A ripple like a drop in a dark river runs out from the player to 'radius'. */
    static void feelTheFlow(ServerLevel sl, LivingEntity caster, double radius) {
        Vec3 feet = caster.position().add(0, 0.06, 0);
        Vec3 before = feet.add(Spells.flatLook(caster).scale(0.6));
        ParticleShapes.model(sl, BEAD.scale(0.3f).lifetime(7).fade(1, 0)
                .key(0, ModelFx.pose().up(1.5f)).key(6, ModelFx.pose().up(0.1f), ModelFx.Ease.IN), before, 0, 0, 0);
        ParticleShapes.model(sl, RIVER_POOL.scale(4.2f).delay(5).lifetime(46).fade(5, 22).spin(0.4f)
                .key(0, ModelFx.pose().scale(0.25f)).key(20, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), before, 0, 0, 0);
        int ticks = 14 + (int) (radius * 0.5);
        for (int i = 0; i < 3; i++) {
            ParticleShapes.model(sl, RIPPLE.scale((float) radius * 2).delay(6 + i * 7).lifetime(ticks)
                    .key(0, ModelFx.pose().scale(0.02f)).key(ticks, ModelFx.pose().scale(1f - i * 0.12f), ModelFx.Ease.OUT)
                    .during(ticks / 3, ticks, ModelFx.pose().alpha(0f), ModelFx.Ease.IN), before.add(0, 0.03 + i * 0.02, 0), i * 70, 0, 0);
        }
        Later.run(sl, 6, () -> ParticleShapes.ring(sl, DROP, before.add(0, 0.1, 0), 0.15, 8, 0.05));
        play(sl, caster.position(), "ripple", 1f, 1f);
    }

    /** A red-tipped thread from the hunter points at the viewer, for the viewer alone. */
    static void huntsYou(ServerPlayer viewer, LivingEntity hunter, int ticks) {
        if (!(viewer.level() instanceof ServerLevel sl)) return;
        Later.repeat(sl, 3, Math.max(1, ticks), t -> {
            if (gone(viewer, hunter, sl)) return false;
            Vec3 from = chest(hunter), to = chest(viewer), way = to.subtract(from);
            if (way.lengthSqr() < 2.5) return true;                                        // it is here already
            Vec3 tip = to.subtract(way.normalize().scale(0.9)), turn = from.add(tip.subtract(from).scale(0.72));
            lineFor(viewer, thread(SILVER).lifetime(6), from, turn);
            lineFor(viewer, THREAD.color(0xE0B03A4A).core(0xF0FFD0D6).width(0.08f).taper(SlashFx.Taper.COMET).lifetime(6), turn, tip);
            return true;
        });
    }

    /** Two fingers pluck: one tight silver line, a snap at the target, a string's twang. */
    static void pluck(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        Vec3 from = hand(caster), to = chest(target);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(9).sweep(2), from, to);
        ParticleShapes.slashBetween(sl, SHINE, from, to);
        ParticleShapes.modelOn(sl, TWITCH.scale(0.5f * tall(target)).lifetime(15).fade(1, 6).delay(2)
                .key(0, ModelFx.pose().frame(0)).key(2, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(5, ModelFx.pose().frame(2))
                .key(8, ModelFx.pose().frame(1)).key(11, ModelFx.pose().frame(0)), target, chest(target).subtract(target.position()), caster.getYRot() + 180, 0, 0);
        Later.run(sl, 2, () -> {
            ParticleShapes.burst(sl, SNIPPET, chest(target), 7, 0.04, 0.16);
            ParticleShapes.burst(sl, GLINT, chest(target), 5, 0.02, 0.08);
        });
        play(sl, from, "pluck", 1f, SpellFx.wobble(1f));
        play(sl, to, "snap", 0.5f, 1.3f);
    }

    /** Called every 10 ticks while a thread leads somewhere: a running line from the viewer's chest along the way to 'to' (12 blocks of it at most), for the viewer alone. */
    static void leads(ServerPlayer viewer, Vec3 to) {
        Vec3 from = chest(viewer).add(0, -0.1, 0), way = to.subtract(from);
        double length = way.length();
        if (length < 1) return;
        Vec3 dir = way.scale(1 / length), start = from.add(dir.scale(Math.min(0.7, length / 2)));
        double run = Math.min(12, length - Math.min(0.7, length / 2));
        lineFor(viewer, THREAD.lifetime(13).tailColor(0x40D8E2EE), start, start.add(dir.scale(run)));
        lineFor(viewer, SHINE.width(0.16f).lifetime(12).sweep(9), start, start.add(dir.scale(run)));
        float pitch = 90f - (float) Math.toDegrees(Math.asin(Mth.clamp(dir.y, -1, 1)));
        ParticleShapes.modelFor(viewer, BEAD.scale(0.13f).lifetime(12).fade(1, 3)
                .key(0, ModelFx.pose().up(0)).key(11, ModelFx.pose().up((float) run), ModelFx.Ease.IN), start, Spells.yawOf(dir), pitch, 0);
    }

    /** The caster's outline doubles faintly: the next blow is already felt. */
    static void feelTheChange(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, CHANGE_TAG);
        float size = tall(caster);
        for (int side = -1; side <= 1; side += 2) {
            ModelFx ghost = DOUBLE.scale(0.95f * size).color(0x70FFFFFF).lifetime(ticks).fade(6, 10).tag(CHANGE_TAG).unseenByWearer();
            for (int i = 0, step = Math.max(10, ticks / 40 + 1); i * step <= ticks; i++) {       // it drifts out of the body and back
                ghost = ghost.key(i * step, ModelFx.pose().right(side * size * (i % 2 == 0 ? 0.04f : 0.17f)), ModelFx.Ease.IN_OUT);
            }
            ParticleShapes.modelOnTurning(sl, ghost, caster, Vec3.ZERO, 0, 0, 0);
        }
        ParticleShapes.modelOn(sl, DROP_RING.scale(0.95f * size).lifetime(ticks).fade(8, 10).spin(1.6f).tag(CHANGE_TAG)
                .key(0, ModelFx.pose().scale(1.8f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), caster, new Vec3(0, caster.getBbHeight() * 0.5, 0), 0, 0, 0);
        play(sl, caster.position(), "premonition", 0.5f, 0.7f);
    }

    /** The blow lands on an after-image where they stood; they are already a step away. */
    static void steppedOut(ServerLevel sl, LivingEntity who, Vec3 from, Vec3 to) {
        float size = 0.95f * tall(who), yaw = who.getYRot();
        ParticleShapes.model(sl, DOUBLE.scale(size).lifetime(16).fade(0, 9)
                .key(0, ModelFx.pose().scale(1f)).key(3, ModelFx.pose().scale(1f)).key(16, ModelFx.pose().scale(1.12f).up(-0.05f), ModelFx.Ease.OUT), from, yaw, 0, 0);
        for (int i = 1; i <= 2; i++) {
            ParticleShapes.model(sl, DOUBLE.scale(size).color(0x60FFFFFF).delay(i).lifetime(7).fade(0, 5), from.add(to.subtract(from).scale(i / 3.0)), yaw, 0, 0);
        }
        Vec3 middle = from.add(0, who.getBbHeight() * 0.6, 0);
        ParticleShapes.slash(sl, CUTTING.radius(1.2f), middle, yaw, 0, -35);
        ParticleShapes.burst(sl, SNIPPET, middle, 10, 0.04, 0.14);
        ParticleShapes.slashBetween(sl, DRAWN, middle, to.add(0, who.getBbHeight() * 0.6, 0));
        if (EternalEdictSensation.changeLeft(who) <= 0) ParticleShapes.clearModels(sl, who, CHANGE_TAG);         // that was the last one
        play(sl, to, "pluck", 0.8f, 1.4f);
        play(sl, from, "snap", 0.6f, 0.8f);
    }

    // =========================
    // Key 2: Fate Symphony
    // =========================

    /** How the violin is held, from the top of the head: right, up, ahead (blocks); which way its neck looks; its size. */
    private record Held(float right, float up, float ahead, float yaw, float pitch, float size) {}

    /** Under the chin, as everyone sees it; and as the player's own eyes see it: further off, lower and smaller, in the corner of the screen. */
    private static final Held UNDER_CHIN = new Held(-0.14f, -0.46f, 0.13f, -35f, 80f, 0.36f), OWN_VIEW = new Held(-0.44f, -0.63f, 0.52f, -22f, 68f, 0.23f);
    /** How far the bow travels to either side. */
    private static final float BOW_WAY = 0.21f;

    /** Something worn on the head that others see one way and the wearer another. */
    private static void held(ServerLevel sl, LivingEntity player, Function<Held, ModelFx> model) {
        float k = tall(player);
        ModelFx seen = model.apply(UNDER_CHIN).turningWithHead(), own = model.apply(OWN_VIEW).turningWithHead().seenByWearer();
        for (ServerPlayer viewer : sl.players()) {
            Held way = viewer == player ? OWN_VIEW : UNDER_CHIN;
            if (viewer.distanceToSqr(player) < 160 * 160) ParticleShapes.modelOnFor(viewer, viewer == player ? own : seen, player, new Vec3(0, way.up * k, 0), 0, 0, 0);
        }
    }

    /**
     * The violin under the chin and the bow on its strings: it goes with the head, so the player sees it too, as a violinist
     * does. strokes = the ticks each bow stroke takes, one after another, the last one again and again.
     */
    private static void violin(ServerLevel sl, LivingEntity player, int ticks, String tag, int... strokes) {
        float k = tall(player);
        held(sl, player, way -> VIOLIN.scale(way.size * k).lifetime(ticks).fade(4, 6).tag(tag)
                .key(0, ModelFx.pose().move(way.ahead * k, -0.12f * k, way.right * k).yaw(way.yaw).pitch(way.pitch + 14).spin(194))
                .key(5, ModelFx.pose().up(0).pitch(way.pitch), ModelFx.Ease.OUT));
        held(sl, player, way -> bow(way, k, ticks, tag, strokes));
    }

    private static ModelFx bow(Held way, float k, int ticks, String tag, int... strokes) {
        float size = way.size * k, reach = BOW_WAY * size / UNDER_CHIN.size;
        double neck = Math.toRadians(way.yaw), across = Math.toRadians(way.yaw - 90), lie = Math.toRadians(way.pitch);
        double along = 13.0 / 16 * size;                                                    // from the chin to where the bow lies on the strings
        float right = (float) (way.right * k + Math.sin(neck) * Math.sin(lie) * along);
        float ahead = (float) (way.ahead * k + Math.cos(neck) * Math.sin(lie) * along);
        float up = (float) (Math.cos(lie) * along + 4.1 / 16 * size);
        float outX = (float) Math.sin(across) * reach, outZ = (float) Math.cos(across) * reach;
        ModelFx bow = BOW.scale(size * 1.1f).lifetime(ticks).fade(4, 6).tag(tag)
                .key(0, ModelFx.pose().move(ahead - outZ, up + 0.12f * k, right - outX).yaw(way.yaw - 90).pitch(90))
                .key(5, ModelFx.pose().up(up), ModelFx.Ease.OUT);
        int at = 5;
        for (int i = 0; at < ticks && i < 56; i++) {
            at += strokes[Math.min(i, strokes.length - 1)];
            int side = i % 2 == 0 ? 1 : -1;
            bow = bow.key(at, ModelFx.pose().right(right + outX * side).forward(ahead + outZ * side).roll(i % 3 * 5 - 5), ModelFx.Ease.IN_OUT);
        }
        return bow;
    }

    /** One silver note let go at a place, rising as it fades. */
    private static void note(ServerLevel sl, Vec3 at, float size, float yaw, float up) {
        ParticleShapes.model(sl, NOTE.scale(size).lifetime(28).fade(4, 12)
                .key(0, ModelFx.pose().frame(sl.getRandom().nextInt(3)).roll(-10).scale(0.5f))
                .key(9, ModelFx.pose().up(up * 0.4f).roll(8).scale(1f), ModelFx.Ease.OUT).key(28, ModelFx.pose().up(up).roll(-8), ModelFx.Ease.IN_OUT), at, yaw, 0, 0);
    }

    /** The violin and bow in the player's hands, playing until musicEnds, with a slow ring of staves and notes round them. */
    static void musicStarts(ServerLevel sl, LivingEntity player, int ticks) {
        ParticleShapes.clearModels(sl, player, MUSIC_TAG);
        int run = ++runs;
        PLAYING.put(player.getUUID(), run);
        int life = ticks + 20;                                                               // musicEnds takes it away in time
        violin(sl, player, life, MUSIC_TAG, 14, 10, 12, 8, 10, 7, 7, 6, 6, 5, 5, 5, 4);
        float k = tall(player);
        ParticleShapes.modelOn(sl, STAVE_RING.scale(0.95f * k).lifetime(life).fade(12, 12).spin(-1.5f).tag(MUSIC_TAG)
                .key(0, ModelFx.pose().scale(0.4f).up(-0.5f)).key(16, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK), player, new Vec3(0, 0.95 * k, 0), player.getYRot(), 0, 0);
        ParticleShapes.modelOn(sl, STAVE_CIRCLE.scale(3.6f * k).color(0xB0FFFFFF).lifetime(life).fade(14, 12).spin(0.8f).tag(MUSIC_TAG)
                .key(0, ModelFx.pose().scale(0.3f)).key(18, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), player, new Vec3(0, 0.05, 0), player.getYRot(), 0, 0);
        Later.repeat(sl, 6, Math.max(1, ticks), t -> {
            if (!player.isAlive() || player.level() != sl || PLAYING.getOrDefault(player.getUUID(), 0) != run) return false;
            if (t > 12) {
                float angle = sl.getRandom().nextFloat() * 360f;
                Vec3 at = player.position().add(Vec3.directionFromRotation(0, angle).scale(0.8 + sl.getRandom().nextFloat() * 0.8)).add(0, 1.1 * k, 0);
                note(sl, at, 0.24f, angle, 1.1f);
            }
            return true;
        });
        play(sl, player.position(), "tuning", 0.9f, 1f);
    }

    /** One movement (0, 1, 2): a wave of notes runs out to 'radius', each higher and faster than the last. */
    static void movement(ServerLevel sl, LivingEntity player, int movement, double radius) {
        int m = Mth.clamp(movement, 0, 2), ticks = 20 - m * 3, count = 8 + m * 2;
        Vec3 feet = player.position();
        ParticleShapes.model(sl, STAVE_CIRCLE.scale((float) radius * 2).lifetime(ticks + 4).spin(3f - m)
                .key(0, ModelFx.pose().scale(0.1f)).key(ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(ticks / 3, ticks + 4, ModelFx.pose().alpha(0f)), feet.add(0, 0.09, 0), player.getYRot(), 0, 0);
        SpellFx.shockRing(sl, feet, radius, 0xC0D8E2EE, ticks, 0);
        for (int i = 0; i < count; i++) {
            float yaw = player.getYRot() + 360f * i / count + m * 15;
            float out = (float) radius * 0.85f, height = 0.5f + m * 0.45f;
            ParticleShapes.model(sl, NOTE.scale(0.42f).lifetime(ticks + 4).fade(1, 8)
                    .key(0, ModelFx.pose().frame(i % 3).forward(0.8f).scale(0.5f))
                    .during(0, ticks, ModelFx.pose().forward(out).scale(1.2f), ModelFx.Ease.OUT)
                    .key(ticks / 2, ModelFx.pose().up(height), ModelFx.Ease.OUT).key(ticks + 4, ModelFx.pose().up(0.2f), ModelFx.Ease.IN),
                    feet.add(0, 0.9, 0), yaw, 0, 0);
        }
        play(sl, feet, "movement_" + (m + 1), 1.8f, 1f);
    }

    /** All of it at once: staves burst outward, strings rise from the ground under every enemy. */
    static void crescendo(ServerLevel sl, LivingEntity player, double radius, boolean prepared) {
        Vec3 feet = player.position();
        ParticleShapes.model(sl, STAVE_CIRCLE.scale((float) radius * 2).lifetime(34).fade(0, 16).spin(1.5f)
                .key(0, ModelFx.pose().scale(0.1f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.09, 0), player.getYRot(), 0, 0);
        for (int i = 0; i < 3; i++) {                                                         // the ring round the player bursts, three high
            float to = (float) (radius * (0.9 - i * 0.2) / 1.4);
            ParticleShapes.model(sl, STAVE_RING.scale(1f, 1f, 1f).lifetime(20).fade(0, 12).delay(i * 2).spin(i % 2 == 0 ? 5f : -5f)
                    .key(0, ModelFx.pose().scale(0.9f)).key(20, ModelFx.pose().scale(Math.min(to, 7f)).up(i * 0.5f), ModelFx.Ease.OUT), feet.add(0, 0.8 + i * 0.7, 0), i * 50, 0, 0);
        }
        SpellFx.shockRing(sl, feet, radius, SILVER, 10, 0);
        SpellFx.shockRing(sl, feet, radius * 0.8, RIVER, 14, 3);
        ParticleShapes.burst(sl, NOTES, chest(player), 22, 0.15, 0.55);
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, feet, radius);
        for (LivingEntity enemy : enemies.subList(0, Math.min(12, enemies.size()))) stringsUnder(sl, enemy);
        if (prepared) {                                                                       // the score it was read from goes up in notes
            ParticleShapes.modelOn(sl, SCORE.scale(0.8f).lifetime(20).fade(2, 12).key(0, ModelFx.pose().frame(8))
                    .key(20, ModelFx.pose().up(0.9f).scale(1.5f), ModelFx.Ease.OUT), player, overhead(player, 0.7), player.getYRot(), 0, 0);
            for (int i = 0; i < 6; i++) {
                float yaw = i * 60;
                note(sl, player.position().add(overhead(player, 0.8)).add(Vec3.directionFromRotation(0, yaw).scale(0.6)), 0.3f, yaw, 1.4f);
            }
        }
        play(sl, feet, "crescendo", 2.4f, 1f);
    }

    /** Seven strings shoot out of the ground round a creature and sound. */
    static void stringsUnder(ServerLevel sl, LivingEntity enemy) {
        float w = 1.15f * wide(enemy), h = Mth.clamp(enemy.getBbHeight() * 0.55f, 0.7f, 4f);
        ModelFx strings = STRINGS.scale(w, h, w).delay(2).lifetime(34).fade(1, 12)
                .key(0, ModelFx.pose().up(-3f * h).frame(0)).key(5, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        for (int t = 6; t < 30; t += 2) strings = strings.key(t, ModelFx.pose().frame(t % 4 == 0 ? 1 : 2)).key(t + 1, ModelFx.pose().frame(t % 4 == 0 ? 1 : 2));
        ParticleShapes.model(sl, strings, enemy.position(), enemy.getYRot(), 0, 0);
        Later.run(sl, 7, () -> {
            if (!enemy.isAlive()) return;
            ParticleShapes.burst(sl, SNIPPET, chest(enemy), 6, 0.05, 0.2);
            ParticleShapes.burst(sl, NOTES, chest(enemy), 4, 0.04, 0.14);
        });
    }

    /** The violin is put away. Broken: a string snaps, a sour note. */
    static void musicEnds(ServerLevel sl, LivingEntity player, boolean broken) {
        if (PLAYING.remove(player.getUUID()) == null && !broken) return;
        ParticleShapes.clearModels(sl, player, MUSIC_TAG);
        float k = tall(player);
        held(sl, player, way -> VIOLIN.scale(way.size * k).lifetime(12).fade(0, 8)                              // it sinks from the shoulder
                .key(0, ModelFx.pose().move(way.ahead * k, 0, way.right * k).yaw(way.yaw).pitch(way.pitch).spin(194))
                .key(12, ModelFx.pose().up(-0.5f * k).pitch(way.pitch + (broken ? 60 : 25)).roll(broken ? 25 : 0), ModelFx.Ease.IN));
        Vec3 at = chest(player).add(Spells.flatLook(player).scale(0.5));
        ParticleShapes.modelOn(sl, STAVE_RING.scale(0.95f * k).lifetime(14).fade(0, 12).spin(broken ? 9f : -1f)
                .key(14, ModelFx.pose().scale(broken ? 1.5f : 0.7f).up(broken ? -0.7f : 0.5f), ModelFx.Ease.OUT), player, new Vec3(0, 0.95 * k, 0), player.getYRot(), 0, 0);
        if (!broken) {
            ParticleShapes.burst(sl, GLINT, at, 8, 0.02, 0.07);
            play(sl, at, "pluck", 0.5f, 0.75f);
            return;
        }
        ParticleShapes.slash(sl, CUTTING.radius(0.6f).arc(200).lifetime(12), at, player.getYRot(), 0, 50);
        ParticleShapes.burst(sl, CUT_SNIPPET, at, 10, 0.05, 0.2);
        ParticleShapes.burst(sl, NOTES.gravity(0.05f).color(0xFF8A92A4), at, 8, 0.05, 0.16);                      // they fall, gray
        play(sl, at, "sour", 1.3f, 1f);
    }

    static void phrase(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        violin(sl, caster, 28, "bof_phrase", 4, 3, 3, 14);
        Vec3 from = chest(caster).add(Spells.flatLook(caster).scale(0.5)).add(0, 0.25, 0), to = chest(target), way = to.subtract(from);
        float length = (float) way.length();
        if (length > 0.5f) {
            float width = 0.9f;
            ParticleShapes.modelAlong(sl, STAVE_RIBBON.scale(width, length / 3f, width).lifetime(20).fade(2, 12).spin(7f)
                    .key(0, ModelFx.pose().scale(0.1f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.IN), from, way);
        }
        Later.run(sl, 6, () -> {
            cutThrough(sl, caster, target, -30, 1.1f * wide(target));
            for (int i = 0; i < 4; i++) {
                float yaw = caster.getYRot() + 45 + i * 90;
                note(sl, chest(target).add(Vec3.directionFromRotation(0, yaw).scale(target.getBbWidth() * 0.6 + 0.3)), 0.3f, yaw, 0.9f);
            }
            ParticleShapes.burst(sl, NOTES, chest(target), 5, 0.05, 0.18);
        });
        play(sl, from, "phrase", 1.3f, 1f);
    }

    static void gentle(ServerLevel sl, LivingEntity caster, Collection<LivingEntity> friends) {
        violin(sl, caster, 66, "bof_phrase", 15, 13, 14, 12, 14);
        ParticleShapes.model(sl, STAVE_CIRCLE.scale(24f).color(0x90FFFFFF).lifetime(56).fade(10, 24).spin(0.5f)
                .key(0, ModelFx.pose().scale(0.12f)).key(34, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), caster.position().add(0, 0.07, 0), caster.getYRot(), 0, 0);
        Later.each(sl, friends, 8, 2, friend -> {
            if (!friend.isAlive() || friend.level() != sl) return;
            float k = tall(friend), w = 0.52f * wide(friend);
            ParticleShapes.modelOn(sl, STAVE_RING.scale(w, 0.7f, w).lifetime(40).fade(8, 14).spin(3.5f)            // music goes up round them
                    .key(0, ModelFx.pose().up(0.2f)).key(40, ModelFx.pose().up(friend.getBbHeight() + 0.2f), ModelFx.Ease.IN_OUT), friend, Vec3.ZERO, friend.getYRot(), 0, 0);
            for (int i = 0; i < 3; i++) {
                float yaw = i * 120;
                note(sl, friend.position().add(Vec3.directionFromRotation(0, yaw).scale(0.75 * wide(friend))).add(0, (0.4 + i * 0.4) * k, 0), 0.24f, yaw, 0.8f);
            }
            ParticleShapes.burst(sl, GLINT, chest(friend), 6, 0.01, 0.06);
        });
        play(sl, caster.position(), "gentle", 1.3f, 1f);
    }

    /** A sheet of music writes itself and slips into the player's sleeve; 'scores' are held now. */
    static void scoreWritten(ServerLevel sl, LivingEntity player, int scores) {
        float k = tall(player);
        ModelFx sheet = SCORE.scale(0.52f * k).lifetime(46).fade(3, 3)
                .key(0, ModelFx.pose().forward(0.95f * k).yaw(180).pitch(12).scale(0.4f).frame(0))
                .key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        for (int row = 0; row < 4; row++) {                                                 // a row each 6 ticks, 2 more to go back
            sheet = sheet.key(10 + row * 7, ModelFx.pose().frame(row * 2 + 1)).key(11 + row * 7, ModelFx.pose().frame(row * 2 + 2));
        }
        sheet = sheet.key(35, ModelFx.pose().frame(8)).key(46, ModelFx.pose().move(0.25f * k, -0.35f * k, 0.36f * k).roll(80).scale(0.12f), ModelFx.Ease.IN);
        ParticleShapes.modelOnTurning(sl, sheet, player, new Vec3(0, 1.28 * k, 0), 0, 0, 0);
        Later.run(sl, 44, () -> {
            if (!player.isAlive() || player.level() != sl) return;
            Vec3 at = hand(player).add(0, -0.2, 0);
            for (int i = 0; i < Math.min(scores, 5); i++) note(sl, at.add(Spells.rightOf(player).scale(0.12 * i)), 0.2f, player.getYRot() + 180, 0.5f);      // one for each held
            ParticleShapes.burst(sl, GLINT, at, 6, 0.01, 0.06);
        });
        play(sl, player.position(), "score_written", 1f, 1f);
    }

    /** A white cloth over the player's eyes, worn until closed is false. */
    static void eyesClosed(ServerLevel sl, LivingEntity player, boolean closed) {
        boolean was = COVERED.remove(player.getUUID()) != null;
        ParticleShapes.clearModels(sl, player, CLOTH_TAG);
        if (!closed) {
            if (was) {
                ParticleShapes.modelOnHead(sl, cloth(player, 12).fade(0, 9).key(12, ModelFx.pose().up(-0.35f).forward(0.25f).pitch(40), ModelFx.Ease.IN), player, 0, 0, 0, 0);
                play(sl, player.position(), "vow", 0.4f, 1.5f);
            }
            return;
        }
        int run = ++runs;
        COVERED.put(player.getUUID(), run);
        ParticleShapes.modelOnHead(sl, cloth(player, 604).fade(6, 0), player, 0, 0, 0, 0);
        Later.repeat(sl, 600, 72000, t -> {                                                    // put on again, for whoever came near since
            if (!player.isAlive() || player.level() != sl || COVERED.getOrDefault(player.getUUID(), 0) != run) return false;
            if (t > 0) {
                ParticleShapes.clearModels(sl, player, CLOTH_TAG);
                ParticleShapes.modelOnHead(sl, cloth(player, 604).fade(0, 0), player, 0, 0, 0, 0);
            }
            return true;
        });
        play(sl, player.position(), "vow", 0.5f, 1.2f);
    }

    /** The cloth, its two ends streaming as long as it is worn. */
    static ModelFx cloth(LivingEntity player, int ticks) {
        ModelFx cloth = EYE_CLOTH.scale(0.9375f * tall(player)).lifetime(ticks).tag(CLOTH_TAG).shownWhileHidden();
        int step = Math.max(12, ticks / 40);
        for (int i = 0; i * step <= ticks && i < 50; i++) cloth = cloth.key(i * step, ModelFx.pose().frame(i % 2), ModelFx.Ease.IN_OUT);
        return cloth;
    }

    /** What waited in the creature happens: its small sign over the creature (combat/LatentFates' id, such as "wound"). */
    static void fateMagnified(ServerLevel sl, LivingEntity target, String id) {
        long now = sl.getGameTime();
        if (SIGNS_OVER.size() > 200) SIGNS_OVER.clear();
        long[] last = SIGNS_OVER.computeIfAbsent(target.getUUID(), key -> new long[2]);
        last[1] = now - last[0] > 12 ? 0 : last[1] + 1;
        last[0] = now;
        int place = (int) (last[1] % 5);                                                       // the middle, then left and right of it
        float side = (place + 1) / 2 * (place % 2 == 0 ? 0.62f : -0.62f);
        ParticleShapes.modelOn(sl, sign(id).scale(0.52f).lifetime(30).fade(1, 10)
                .key(0, ModelFx.pose().right(side).up(-0.4f).scale(0.2f)).key(6, ModelFx.pose().up(0.1f).scale(1f), ModelFx.Ease.OUT_BACK)
                .key(30, ModelFx.pose().up(0.35f)).during(0, 30, ModelFx.pose().yaw(40), ModelFx.Ease.OUT),
                target, overhead(target, SIGN_ABOVE), target.getYRot() - 20, 0, 0);
        ParticleShapes.burst(sl, "wound".equals(id) ? CUT_SNIPPET : GLINT, target.position().add(overhead(target, SIGN_ABOVE)), 4, 0.02, 0.08);
        play(sl, target.position(), "thread", 0.6f, 0.7f + 0.08f * place);
    }

    // =========================
    // Key 3: Fate Prying
    // =========================

    static void pry(ServerLevel sl, LivingEntity caster, double radius) {
        Vec3 eyes = caster.getEyePosition();
        for (int i = 0; i < 14; i++) {                                                         // threads of everything run together in one pair of eyes
            float yaw = 360f * i / 14 + sl.getRandom().nextFloat() * 20, pitch = sl.getRandom().nextFloat() * 50 - 30;
            Vec3 out = Vec3.directionFromRotation(pitch, yaw);
            int color = switch (i % 7) { case 0 -> CUT; case 2 -> GOLD; case 4 -> VIOLET; default -> SILVER; };
            ParticleShapes.slashBetween(sl, thread(color).width(0.07f).lifetime(20).sweep(9).delay(i % 5), eyes.add(out.scale(Math.min(9, radius * 0.4))), eyes.add(out.scale(0.7)));
        }
        ParticleShapes.modelOn(sl, LETTER_RING.scale(0.9f).lifetime(34).fade(6, 14).spin(2.4f)
                .key(0, ModelFx.pose().frame(1).scale(0.7f)).key(24, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.OUT), caster, new Vec3(0, caster.getEyeHeight(), 0), 0, 0, 0);
        ParticleShapes.model(sl, RIPPLE.scale((float) radius * 2).color(0x90C8C0FF).delay(4).lifetime(26)
                .key(0, ModelFx.pose().scale(0.03f)).key(26, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).during(8, 26, ModelFx.pose().alpha(0f)), caster.position().add(0, 0.08, 0), 0, 0, 0);
        play(sl, caster.position(), "pry", 1f, 1f);
    }

    /** The thread between two creatures as the pryer sees it. */
    static void relation(ServerPlayer viewer, LivingEntity a, LivingEntity b, int color, int ticks) {
        if (!(viewer.level() instanceof ServerLevel sl)) return;
        SlashFx line = thread(color).width(0.07f).lifetime(7);
        Later.repeat(sl, 4, Math.max(1, ticks), t -> {
            if (gone(viewer, a, sl) || gone(viewer, b, sl)) return false;
            lineFor(viewer, line, chest(a), b == viewer ? hand(viewer) : chest(b));
            return true;
        });
    }

    /** One thread is drawn out of the target between the caster's fingers and read like a line of writing. */
    static void readOne(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        float k = tall(caster);
        thread(sl, caster, target, SILVER, 36);
        ParticleShapes.modelOnTurning(sl, SCRIPT.scale(0.46f * k).lifetime(52).fade(2, 14)
                .key(0, ModelFx.pose().forward(1.0f * k).yaw(180).frame(0)).key(30, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT)
                .key(52, ModelFx.pose().up(0.12f)), caster, new Vec3(0, 1.38 * k, 0), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, SCRIPT.scale(0.34f * k).color(0x90FFFFFF).delay(8).lifetime(44).fade(2, 14)
                .key(0, ModelFx.pose().forward(1.08f * k).right(-0.1f).yaw(180).frame(0)).key(26, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT)
                .key(44, ModelFx.pose().up(0.1f)), caster, new Vec3(0, 1.2 * k, 0), 0, 0, 0);
        ParticleShapes.ring(sl, LINES, chest(target), target.getBbWidth() * 0.5 + 0.3, 7, -0.01);
        play(sl, caster.position(), "read", 1f, 1f);
    }

    static void readAhead(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, AHEAD_TAG);
        float k = tall(caster);
        for (int i = 0; i < 3; i++) {                                                          // three lines already written circle them
            float size = 0.62f * k, away = 1.3f * k;
            ParticleShapes.modelOn(sl, SCRIPT.scale(size).pivot(8, 8, 8 + 16 * away / size).color(0xC0FFFFFF).lifetime(ticks).fade(8, 12)
                    .spin(i % 2 == 0 ? 1.8f : -1.4f).tag(AHEAD_TAG).delay(i * 3)
                    .key(0, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT), caster, new Vec3(0, (0.55 + i * 0.4) * k, 0), i * 120, 0, 0);
        }
        ParticleShapes.ring(sl, GLINT, caster.position().add(0, 1 * k, 0), 1.1, 10, 0.01);
        play(sl, caster.position(), "read", 1f, 0.8f);
    }

    /** The attacker's blow slides along a thread past the caster, and (when landsOn is not null) into that creature. */
    static void turnedAside(ServerLevel sl, LivingEntity caster, LivingEntity attacker, @Nullable LivingEntity landsOn) {
        Vec3 from = chest(attacker), way = chest(caster).subtract(from);
        Vec3 flat = new Vec3(way.x, 0, way.z);
        if (flat.lengthSqr() < 1.0e-4) flat = Spells.flatLook(attacker);
        Vec3 aside = flat.normalize().cross(new Vec3(0, 1, 0)).scale(caster.getBbWidth() * 0.5 + 0.55);
        if (landsOn != null && landsOn != attacker && aside.dot(chest(landsOn).subtract(chest(caster))) < 0) aside = aside.scale(-1);    // on the side it goes on to
        Vec3 bend = chest(caster).add(aside), end = landsOn != null ? chest(landsOn) : bend.add(flat.normalize().scale(4));
        ParticleShapes.slashBetween(sl, DRAWN.sweep(3), from, bend);
        ParticleShapes.slashBetween(sl, SHINE, from, bend);
        ParticleShapes.slashBetween(sl, DRAWN.sweep(3).delay(3), bend, end);
        ParticleShapes.slashBetween(sl, SHINE.delay(3), bend, end);
        ParticleShapes.burst(sl, GLINT, bend, 6, 0.02, 0.1);
        play(sl, bend, "pluck", 0.8f, 1.5f);
        if (landsOn == null) return;
        Later.run(sl, 5, () -> {
            cutThrough(sl, caster, landsOn, 25, 0.9f * wide(landsOn));
            play(sl, landsOn.position(), "snap", 0.8f, 0.9f);
        });
    }

    /** Guess is "strike", "run", "power" or "bleed": its small sign hangs over the target for the caster alone. */
    static void foretold(ServerPlayer caster, LivingEntity target, String guess, int ticks) {
        if (!(caster.level() instanceof ServerLevel sl)) return;
        int run = ++runs;
        GUESSING.put(caster.getUUID(), run);
        Later.repeat(sl, 10, Math.max(1, ticks), t -> {                                          // drawn anew twice a second, so it always looks at the caster
            clearFor(caster, target, GUESS_TAG);
            if (gone(caster, target, sl) || GUESSING.getOrDefault(caster.getUUID(), 0) != run) return false;
            float yaw = caster.getYRot() + 180;
            ModelFx sign = sign("guess_" + guess).scale(0.42f).lifetime(11).tag(GUESS_TAG);
            if (t == 0) sign = sign.key(0, ModelFx.pose().scale(0.2f)).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            ParticleShapes.modelOnFor(caster, sign, target, overhead(target, SIGN_ABOVE), yaw, 0, 0);
            ParticleShapes.modelOnFor(caster, TIMER.scale(0.5f).lifetime(11).tag(GUESS_TAG).key(0, ModelFx.pose().frame(Math.min(8, 8f * t / ticks))),
                    target, overhead(target, SIGN_ABOVE), yaw, 0, 0);
            return true;
        });
        playFor(caster, target.position(), "word", 0.5f, 1.4f);
    }

    private static void guessOver(LivingEntity caster, LivingEntity target) {
        GUESSING.remove(caster.getUUID());
        if (caster instanceof ServerPlayer viewer) clearFor(viewer, target, GUESS_TAG);
    }

    static void foretellTrue(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        guessOver(caster, target);
        float w = wide(target), yaw = caster.getYRot() + 180;
        ParticleShapes.modelOn(sl, WORD_SEAL.scale(1.5f * w).lifetime(40).fade(1, 14)              // its fate is sealed before its breast
                .key(0, ModelFx.pose().forward(0.45f * w + 1.2f).scale(1.9f).roll(-50)).key(6, ModelFx.pose().forward(0.45f * w).scale(0.85f).roll(0), ModelFx.Ease.IN)
                .key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), target, new Vec3(0, target.getBbHeight() * 0.6, 0), yaw, 0, 0);
        for (int i = 0; i < 3; i++) {
            ParticleShapes.modelOn(sl, DROP_RING.scale(0.62f * w).delay(4 + i * 2).lifetime(38).fade(1, 10).spin(i % 2 == 0 ? 4 : -4)
                    .key(0, ModelFx.pose().scale(2.6f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.IN), target, new Vec3(0, target.getBbHeight() * (0.3 + i * 0.28), 0), 0, 0, 0);
        }
        Later.run(sl, 6, () -> {
            cutThrough(sl, caster, target, -40, 1.2f * w);
            SpellFx.shockRing(sl, target.position(), 2.2 * w, SILVER, 9, 0);
        });
        play(sl, target.position(), "foretell_true", 1.4f, 1f);
    }

    static void foretellFalse(ServerPlayer caster, LivingEntity target) {
        guessOver(caster, target);
        for (int i = 0; i < 7; i++) {
            ParticleShapes.spawnFor(caster, SNIPPET, target.position().add(overhead(target, SIGN_ABOVE)).add(SpellFx.jitter(0.25)), new Vec3(0, -0.02, 0));
        }
        playFor(caster, caster.position(), "snap", 0.4f, 0.6f);
    }

    // =========================
    // Key 4: Words of Fate
    // =========================

    /** Ticks until the letters of a Word have reached their target. */
    static final int WORD_ARRIVES = 9;

    /** A Word is spoken: silver letters flow from the caster's lips to the target and close round it like a seal. */
    static void word(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        float w = wide(target), h = target.getBbHeight();
        if (caster != target) {
            Vec3 middle = target.position().add(0, h * 0.6, 0), way = middle.subtract(lips(caster));
            float yaw = Spells.yawOf(way), away = (float) Math.sqrt(way.x * way.x + way.z * way.z);
            int first = sl.getRandom().nextInt(16);
            for (int i = 0; i < 10; i++) {                                                     // one after another, weaving, into the body
                float side = i % 2 == 0 ? 0.35f : -0.35f;
                ModelFx letter = LETTER.scale(0.34f).delay(i).lifetime(WORD_ARRIVES + 2).fade(1, 3)
                        .key(0, ModelFx.pose().frame((first + i * 5) % 16)).during(0, 0, ModelFx.pose().forward(-away).up((float) -way.y).scale(0.5f))
                        .during(0, WORD_ARRIVES, ModelFx.pose().forward(0).up(0).scale(1.2f), ModelFx.Ease.IN)
                        .key(WORD_ARRIVES / 2, ModelFx.pose().right(side), ModelFx.Ease.OUT).key(WORD_ARRIVES, ModelFx.pose().right(0), ModelFx.Ease.IN);
                ParticleShapes.modelOn(sl, letter, target, new Vec3(0, h * 0.6, 0), yaw, 0, 0);
            }
        }
        int wait = caster == target ? 0 : WORD_ARRIVES - 3;
        for (int i = 0; i < 2; i++) {                                                          // two rings of letters close, turning against each other
            ParticleShapes.modelOn(sl, LETTER_RING.scale((0.92f - i * 0.1f) * w).delay(wait + i * 2).lifetime(40).fade(3, 14).spin(i == 0 ? 2.6f : -2.6f)
                    .key(0, ModelFx.pose().frame(0)).key(9, ModelFx.pose().frame(1), ModelFx.Ease.IN), target, new Vec3(0, h * (0.4 + i * 0.34), 0), 0, 0, 0);
        }
        ParticleShapes.modelOn(sl, WORD_SEAL_GROUND.scale(2.6f * w).delay(wait).lifetime(46).fade(4, 16).spin(-0.8f)
                .key(0, ModelFx.pose().scale(1.7f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.IN), target, new Vec3(0, 0.06, 0), caster.getYRot(), 0, 0);
        Later.run(sl, wait + 9, () -> {
            if (target.isAlive()) ParticleShapes.ring(sl, GLINT, chest(target), 0.55 * w, 10, 0.05);
        });
        play(sl, lips(caster), "word", 1.4f, 1f);
    }

    /** The lips before a mouth; for the one who wears them they show for a moment before their own eyes. */
    private static void lips(ServerLevel sl, LivingEntity caster, ModelFx lips) {
        float k = tall(caster);
        ParticleShapes.modelOnHead(sl, lips.scale(0.27f * k).during(0, 0, ModelFx.pose().forward(0.27f * k)), caster, -0.305 * k, 0, 0, 0);
    }

    /** The Vow of Silence begins: a silver thread sews the lips shut (a small seal before the mouth). */
    static void vowBegins(ServerLevel sl, LivingEntity caster, int ticks) {
        ParticleShapes.clearModels(sl, caster, VOW_TAG);
        ModelFx sewing = SEWN_LIPS.fade(3, 6).key(0, ModelFx.pose().frame(0)).key(24, ModelFx.pose().frame(6));
        lips(sl, caster, sewing.lifetime(Math.max(30, ticks)).tag(VOW_TAG));
        if (caster instanceof ServerPlayer viewer) {
            beforeEyes(viewer, sewing.scale(0.4f).color(0xC0FFFFFF).lifetime(34).fade(3, 10).tag(VOW_TAG)
                    .during(0, 0, ModelFx.pose().forward(0.95f).up(-0.42f).yaw(180)));
        }
        play(sl, lips(caster), "vow", 0.9f, 1f);
    }

    static void vowEnds(ServerLevel sl, LivingEntity caster, boolean broken) {
        ParticleShapes.clearModels(sl, caster, VOW_TAG);
        Vec3 at = lips(caster);
        if (broken) {                                                                          // torn open
            lips(sl, caster, SEWN_LIPS.lifetime(12).fade(0, 8).key(0, ModelFx.pose().frame(6)).key(2, ModelFx.pose().frame(6)).key(5, ModelFx.pose().frame(0).scale(1.5f), ModelFx.Ease.OUT));
            ParticleShapes.burst(sl, CUT_SNIPPET, at, 12, 0.05, 0.18);
            play(sl, at, "snap", 1f, 0.8f);
            play(sl, at, "sour", 0.6f, 0.7f);
            return;
        }
        lips(sl, caster, SEWN_LIPS.lifetime(16).fade(0, 8).key(0, ModelFx.pose().frame(6)).key(12, ModelFx.pose().frame(0), ModelFx.Ease.IN));
        ParticleShapes.burst(sl, SNIPPET, at, 4, 0.02, 0.06);
        play(sl, at, "thread", 0.6f, 0.8f);
    }

    static void cannotBeAvoided(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        float h = Mth.clamp(target.getBbHeight() / 1.8f, 0.7f, 3f), yaw = Spells.yawOf(chest(target).subtract(chest(caster)));
        float away = target.getBbWidth() / 2 + 1.1f * h;
        ParticleShapes.modelOn(sl, MIRROR.scale(1.05f * h).lifetime(26).fade(3, 9)               // it looks at the one it shows
                .key(0, ModelFx.pose().forward(-away).up(-0.25f).frame(0)).key(6, ModelFx.pose().up(0).frame(0), ModelFx.Ease.OUT)
                .key(8, ModelFx.pose().frame(1)).key(11, ModelFx.pose().frame(1)).key(18, ModelFx.pose().frame(2).forward(-away * 0.55f), ModelFx.Ease.OUT),
                target, new Vec3(0, target.getBbHeight() * 0.55, 0), yaw, 0, 0);
        Later.times(sl, 12, 3, 3, i -> {
            if (target.isAlive()) cutThrough(sl, caster, target, new float[]{-35, 30, -80}[i % 3], (1.1f + i * 0.15f) * wide(target));       // every wound again
        });
        Later.run(sl, 12, () -> {
            ParticleShapes.burst(sl, GLINT, chest(target), 12, 0.05, 0.2);
            SpellFx.shockRing(sl, target.position(), 2.4 * h, CUT, 9, 0);
        });
        play(sl, target.position(), "trauma", 1.5f, 1f);
    }

    /** A silver outline of the fallen target lies on the ground at 'place' until it is over. */
    static void fallHere(ServerLevel sl, LivingEntity target, Vec3 place, int ticks) {
        Vec3 ground = place.add(0, 0.03, 0);
        ParticleShapes.model(sl, FALLEN.scale(Mth.clamp(target.getBbHeight() / 1.9f, 0.5f, 5f)).lifetime(ticks).fade(18, 20)
                .key(0, ModelFx.pose().up(0.9f)).key(20, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT), ground, target.getYRot(), 0, 0);
        ParticleShapes.model(sl, WORD_SEAL_GROUND.scale(5.2f).color(0x70FFFFFF).lifetime(ticks).fade(20, 20).spin(0.5f), ground.add(0, 0.02, 0), 0, 0, 0);
        ParticleShapes.model(sl, SpellFx.SHOCK_RING.scale(24f).color(0x60D8E2EE).lifetime(ticks).fade(20, 20).key(0, ModelFx.pose().scale(0.1f))
                .key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), ground, 0, 0, 0);          // as far as it can go
        Vec3 knot = place.add(0, 0.15, 0);
        SpellFx.tether(sl, THREAD.color(0x70D8E2EE).core(0x90FFFFFF).width(0.04f), () -> knot,
                () -> target.isAlive() && target.level() == sl ? chest(target) : null, ticks);
        play(sl, place, "fall_here", 1.4f, 1f);
    }

    static void draggedBack(ServerLevel sl, LivingEntity target, Vec3 place) {
        Vec3 knot = place.add(0, 0.15, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 at = target.position().add(0, target.getBbHeight() * (0.25 + i * 0.18), 0).add(SpellFx.jitter(target.getBbWidth() * 0.3));
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(10).sweep(2), knot, at);
        }
        ParticleShapes.slashBetween(sl, SHINE.width(0.3f), chest(target), knot);
        ParticleShapes.burst(sl, SNIPPET, chest(target), 6, 0.03, 0.12);
        play(sl, target.position(), "pluck", 1f, 0.55f);
    }

    /** The wall of threads before the caster, 'away' blocks from them, toward yaw. */
    private static ModelFx wall(float size, float away) {
        return THREAD_WALL.scale(size, 1f, size).pivot(8, -16, 8 + away / size * 16 - 21).unseenByWearer();
    }

    static void willNotReach(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        ParticleShapes.clearModels(sl, caster, REACH_TAG);
        float yaw = Spells.yawOf(target.position().subtract(caster.position()));
        ParticleShapes.modelOn(sl, wall(1.3f, 1.7f).lifetime(44).fade(4, 26).tag(REACH_TAG)
                .key(0, ModelFx.pose().scale(0.5f).frame(0)).key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, 44, ModelFx.pose().frame(1)), caster, Vec3.ZERO, yaw, 0, 0);
        ParticleShapes.modelOn(sl, SpellFx.SHOCK_RING.scale(10f).color(0x70D8E2EE).lifetime(ticks).fade(6, 14).tag(REACH_TAG)
                .key(0, ModelFx.pose().scale(0.2f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), caster, new Vec3(0, 0.07, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, DROP_RING.scale(1.1f * tall(caster)).color(0xB0FFFFFF).lifetime(ticks).fade(10, 14).spin(1.2f).tag(REACH_TAG), caster,
                new Vec3(0, caster.getBbHeight() * 0.55, 0), 0, 0, 0);
    }

    /** The target slides off an unseen curve of threads between it and the caster. */
    static void slidOff(ServerLevel sl, LivingEntity caster, Vec3 at) {
        long now = sl.getGameTime();
        Long last = WALL_SHOWN.get(caster.getUUID());
        if (last != null && now - last < 7 && now >= last) return;                              // it may lean on it every tick
        WALL_SHOWN.put(caster.getUUID(), now);
        Vec3 way = at.subtract(caster.position());
        float away = Mth.clamp((float) Math.sqrt(way.x * way.x + way.z * way.z) - 0.5f, 1.2f, 6f), yaw = Spells.yawOf(way);
        ParticleShapes.modelOn(sl, wall(1.35f, away).seenByWearer().lifetime(16).fade(1, 12)
                .key(0, ModelFx.pose().frame(0)).key(16, ModelFx.pose().frame(1), ModelFx.Ease.OUT), caster, Vec3.ZERO, yaw, 0, 0);
        ParticleShapes.burst(sl, GLINT, at, 5, 0.02, 0.1);
        play(sl, at, "thread", 0.8f, 0.6f);
    }

    static void willLive(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        ParticleShapes.clearModels(sl, target, LIVE_TAG);
        float k = tall(target);
        ParticleShapes.modelOnTurning(sl, HEART_HOLD.scale(k).lifetime(ticks).fade(10, 12).tag(LIVE_TAG).unseenByWearer()
                .key(0, ModelFx.pose().up(1.4f * k)).key(16, ModelFx.pose().up(0), ModelFx.Ease.OUT), target, Vec3.ZERO, 0, 0, 0);       // it comes down over them
        ParticleShapes.modelOn(sl, WORD_SEAL_GROUND.scale(2.2f * wide(target)).color(0x80FFFFFF).lifetime(ticks).fade(16, 12).spin(0.7f).tag(LIVE_TAG), target,
                new Vec3(0, 0.05, 0), 0, 0, 0);                                                    // (this they see themselves)
        if (caster != target) thread(sl, caster, target, SILVER, 24);
        ParticleShapes.ring(sl, DROP, target.position().add(0, target.getBbHeight() + 0.6, 0), 0.5, 8, 0.01);
        play(sl, target.position(), "thread", 0.9f, 0.75f);
    }

    static void lived(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, LIVE_TAG);
        float k = tall(target);
        Vec3 feet = target.position();
        ParticleShapes.model(sl, DOUBLE.scale(0.95f * k).color(0xF0405070).lifetime(34).fade(0, 16)            // the death that was theirs falls without them
                .key(0, ModelFx.pose().pitch(0)).key(16, ModelFx.pose().pitch(-88), ModelFx.Ease.IN).key(34, ModelFx.pose().up(-0.2f)), feet, target.getYRot(), 0, 0);
        ParticleShapes.modelOnTurning(sl, HEART_HOLD.scale(k).lifetime(20).fade(0, 14).unseenByWearer()
                .key(3, ModelFx.pose().scale(0.95f)).key(6, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).key(20, ModelFx.pose().scale(1.3f).up(0.5f), ModelFx.Ease.OUT), target, Vec3.ZERO, 0, 0, 0);
        SpellFx.shockRing(sl, feet, 3.2 * k, SILVER, 12, 0);
        SpellFx.shockRing(sl, feet, 2.2 * k, RIVER, 12, 4);
        ParticleShapes.burst(sl, GLINT, chest(target), 24, 0.05, 0.22);
        ParticleShapes.burst(sl, SNIPPET, chest(target), 10, 0.05, 0.2);
        play(sl, feet, "lived", 1.4f, 1f);
    }

    // =========================
    // Passives
    // =========================

    /** Danger Premonition: a thread twitches at the edge of the screen's side the danger is on. */
    static void premonition(ServerPlayer player, Vec3 from) {
        float turn = Mth.wrapDegrees(Spells.yawOf(from.subtract(player.position())) - player.getYRot());
        boolean ahead = Math.abs(turn) < 25, behind = Math.abs(turn) > 155;                       // straight before or behind: on both sides
        for (int side = -1; side <= 1; side += 2) {
            if (!ahead && !behind && Math.signum(turn) != side) continue;
            beforeEyes(player, TWITCH.scale(0.4f).lifetime(16).fade(1, 7)
                    .during(0, 0, ModelFx.pose().forward(0.75f).right(side * (ahead ? 0.55f : 0.86f)))
                    .key(0, ModelFx.pose().frame(0)).key(2, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(4, ModelFx.pose().frame(2))
                    .key(6, ModelFx.pose().frame(1)).key(8, ModelFx.pose().frame(2)).key(11, ModelFx.pose().frame(0)));
        }
        playFor(player, player.getEyePosition().add(from.subtract(player.getEyePosition()).normalize().scale(2)), "premonition", 0.7f, SpellFx.wobble(1f));
    }

    /** What these looks remember of someone, forgotten (they left, died, or changed worlds). Safe to call at any time. */
    static void forget(Player player) {
        UUID id = player.getUUID();
        PLAYING.remove(id);
        COVERED.remove(id);
        GUESSING.remove(id);
        WALL_SHOWN.remove(id);
        EternalEdictFxHigher.forget(id);
        EternalEdictFxHighest.forget(id);
    }
}
