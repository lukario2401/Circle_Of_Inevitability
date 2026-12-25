package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Ray;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.CLeftHandPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawFxHigher.*;

/**
 * Looks and sounds of keys 6 and 7 of the Second Law Pathway. The abilities only call these. What the whole Pathway shares is in
 * SecondLawFx, its other colours in SecondLawFxHigher; the models are drawn by tools/model_gen/second_law/models_highest.py,
 * and scenes_highest.py shows them the way they stand here. /secondlawfxhighest plays them all (SecondLawFxHighestPreview).
 *
 * Wide fields (Decline, the years, the Arrow, Ragnarok) are never one large half clear model, which would lie over the whole
 * ground: their edge is a ring of pieces that stand on the land, and what fills them happens in small places.
 */
final class SecondLawFxHighest {

    // =========================
    // Particles
    // =========================
    private static final ParticleFx RUST_FLAKE = FLAKE.color(RUST).endColor(0x006A3A20), DEATH_MOTE = GERM.color(DEATH_LIGHT).endColor(0x0016301F).glow().size(0.09f).gravity(0).lifetime(18, 10);
    private static final ParticleFx DEATH_SMOKE = DUST_PUFF.color(0xC0101F16).endColor(0x0016301F).size(0.35f).endSize(1f).lifetime(30, 14);
    private static final ParticleFx SURE_SPARK = GERM.color(0xFFFFE9A0).endColor(0x00B8901F).glow().size(0.09f).gravity(0).lifetime(12, 8);
    private static final ParticleFx HAND_MOTE = GERM.color(0xFF6E86D8).endColor(0x002A3144).glow().size(0.1f).gravity(-0.01f).lifetime(30, 14);
    private static final ParticleFx EARTH = FLAKE.color(0xFF6B4A2E).endColor(0x803A281A).gravity(0.6f).friction(0.97f).collide();
    private static final ParticleFx TIME_DROP = DROP.color(0xE0D5EAEC).endColor(0x607FA5B4).size(0.09f).endSize(0.05f).gravity(0.25f).lifetime(22, 10);
    private static final ParticleFx EMBER = GERM.color(0xFFFFB060).endColor(0x00B4683A).glow().size(0.08f).gravity(-0.01f).lifetime(18, 8);
    private static final ParticleFx ASH = FLAKE.color(0xFF8A7F86).endColor(0x002C2344).size(0.1f).gravity(0.05f).lifetime(70, 30);

    // =========================
    // Lines
    // =========================
    private static final SlashFx YEARS_LINE = STRING.color(0xA0B5AB97).core(0x80E9E0C8).width(0.3f).lifetime(18).sweep(9);
    private static final SlashFx SURE_LINE = STRING.color(SURE).core(SURE_LIGHT).width(0.16f).lifetime(9).sweep(2);

    // =========================
    // Models (tools/model_gen/second_law/models_highest.py says what each one is)
    // =========================
    private static final ModelFx LEFT_HAND = highest("left_hand").frames(4).smooth().seeThrough(), LEFT_ARM = highest("left_arm").frames(3).smooth().seeThrough();
    private static final ModelFx HAND_HALO = light("hand_halo"), HAND_PRINT = light("hand_print");
    private static final ModelFx DEATH_BEAM = highest("death_beam").seeThrough(), DEATH_LINE = highest("death_line").unshaded().seeThrough(), DEATH_FLOOR = highest("death_floor").unshaded().seeThrough();
    private static final ModelFx DEATH_SEED = highest("death_seed").pivot(8, 8, 8).frames(3).smooth().seeThrough(), DEATH_RING = highest("death_ring").seeThrough();
    private static final ModelFx DEATH_STAR = highest("death_star").seeThrough(), DEATH_SPIKES = highest("death_spikes").frames(3).smooth().seeThrough();
    private static final ModelFx CANDLE = highest("dying_candle").frames(2).smooth().seeThrough(), VEINS = highest("dying_veins").seeThrough();
    private static final ModelFx SURE_BEAM = highest("sure_beam").unshaded().seeThrough(), SURE_JOINT = light("sure_joint"), SURE_HEAD = highest("sure_head").pivot(8, 8, 8).unshaded();
    private static final ModelFx SURE_STAR = light("sure_star"), SURE_ARM = highest("sure_arm").unshaded().seeThrough();
    private static final ModelFx DECLINE_RIM = highest("decline_rim").frames(2).seeThrough(), RUST_GROUND = highest("rust_ground").seeThrough(), DRIFT = highest("drift").pivot(8, 8, 8).seeThrough();
    private static final ModelFx WITHER_PALM = highest("wither_palm").frames(3).smooth(), PALM_SWIRL = light("palm_swirl"), ROT_BURST = highest("rot_burst").pivot(8, 8, 8).seeThrough();
    private static final ModelFx GRAVE_CLOD = highest("grave_clod").pivot(8, 8, 8), GRAVE_SHOT = highest("grave_shot").pivot(8, 8, 8), GRAVE_HOLE = highest("grave_hole");
    private static final ModelFx DIAL = highest("dial").unshaded().seeThrough(), HAND_LONG = highest("dial_hand_long"), HAND_SHORT = highest("dial_hand_short");
    private static final ModelFx RIM_WATER = highest("rim_water").unshaded().seeThrough(), RIM_SKY = highest("rim_sky").unshaded().seeThrough(), BIG_DROP = highest("time_drop").pivot(8, 8, 8).seeThrough();
    /** The three moments of an event, in their order. */
    private static final ModelFx[] MOMENTS = {highest("moment_begin").pivot(8, 8, 8), highest("moment_course").pivot(8, 8, 8), highest("moment_end").pivot(8, 8, 8)};
    private static final ModelFx MOMENT_LINK = highest("moment_link").pivot(8, 8, 8), MOMENT_BLADE = light("moment_blade");
    private static final ModelFx COBWEBS = highest("cobwebs").frames(4).smooth().seeThrough(), OLD_SUN = highest("old_sun").unshaded(), MOON = highest("moon");
    private static final ModelFx OLD_GEAR = highest("old_gear").pivot(8, 8, 8).frames(3).smooth();
    private static final ModelFx THE_ARROW = highest("the_arrow"), ARROW_MARK = highest("arrow_mark").unshaded().seeThrough(), LEVEL = highest("level").frames(2).smooth().seeThrough();
    private static final ModelFx WARMTH = highest("warmth").pivot(8, 8, 8).unshaded(), ONE_VIRUS = highest("one_virus").pivot(8, 8, 8).seeThrough();
    /** Without .seeThrough(): it is drawn before everything else and hides nothing that stands in it. */
    private static final ModelFx SKY = highest("sky").unshaded();
    private static final ModelFx ECLIPSE = highest("eclipse").unshaded(), NUMBER = highest("number").pivot(8, 8, 8).frames(10).unshaded(), GREAT_HORN = highest("great_horn").pivot(8, 8, 8);
    private static final ModelFx CRACKED_SKY = highest("cracked_sky").frames(3).smooth();

    private static ModelFx highest(String name) {
        return ModelFx.of("second_law/highest/" + name).glow();
    }

    /** One of light, turning round its middle. */
    private static ModelFx light(String name) {
        return highest(name).pivot(8, 8, 8).unshaded().seeThrough();
    }

    private static final String DYING_TAG = "sl_dying", GATHER_TAG = "sl_death_gathers", ARM_TAG = "sl_sure_arm", HAND_TAG = "sl_left_hand", PALM_TAG = "sl_palm";
    private static final String SCREEN = "sl_ragnarok_";
    /** A player's model is drawn this much smaller than 16 pixels to the block. */
    private static final float PERSON = 0.9375f / 16;

    /** What is being shown for as long as something lasts, by "kind + who": a number that ends the older loop when it changes. */
    private static final Map<String, Integer> SHOWN = new HashMap<>();
    /** When something was last shown on someone (or anyone), so that many at once do not pile up. */
    private static final Map<String, Long> LATELY = new HashMap<>();
    /** Whose hand is up, and whether it is the grown one. */
    private static final Map<UUID, Boolean> RAISED = new HashMap<>();
    /** Whose Certain Death is on its way with its sound. */
    private static final Map<UUID, Long> GATHERED = new HashMap<>();
    /** The Ragnaroks whose last horn already sounds. */
    private static final Map<BlockPos, Long> LAST_HORNS = new HashMap<>();
    private static int runs;

    private SecondLawFxHighest() {}

    // =========================
    // Shared pieces
    // =========================

    private static boolean here(ServerLevel sl, LivingEntity one) {
        return one.isAlive() && !one.isRemoved() && one.level() == sl;
    }

    private static float anyYaw(ServerLevel sl) {
        return sl.getRandom().nextFloat() * 360;
    }

    private static float between(RandomSource random, double least, double most) {
        return (float) (least + random.nextDouble() * (most - least));
    }

    private static @Nullable Vec3 flat(Vec3 way) {
        Vec3 flat = way.multiply(1, 0, 1);
        return flat.lengthSqr() < 1e-4 ? null : flat.normalize();
    }

    /** True once in 'ticks' for this key. */
    private static boolean rarely(ServerLevel sl, String key, int ticks) {
        long now = sl.getGameTime(), last = LATELY.getOrDefault(key, Long.MIN_VALUE / 2);
        if (now >= last && now - last < ticks) return false;
        if (LATELY.size() > 500) LATELY.clear();
        LATELY.put(key, now);
        return true;
    }

    /** Runs 'draw' every so many ticks for as long as it is shown: until stop(key), until a newer one takes its place, or until 'on' is gone. */
    private static void show(ServerLevel sl, String key, @Nullable LivingEntity on, int every, int ticks, IntConsumer draw) {
        int run = ++runs;
        SHOWN.put(key, run);
        Later.repeat(sl, every, Math.max(1, ticks - 1), t -> {
            if (SHOWN.getOrDefault(key, 0) != run) return false;
            if (on != null && !here(sl, on)) {
                SHOWN.remove(key);
                return false;
            }
            draw.accept(t);
            return true;
        }, () -> SHOWN.remove(key, run));
    }

    private static boolean stop(String key) {
        return SHOWN.remove(key) != null;
    }

    private static String fieldKey(LivingEntity caster, String kind) {
        return "sl_field_" + kind + "_" + caster.getUUID();
    }

    /** A field of time, the years, the Arrow or the balance is over before its time ("pace", "years", "arrow", "equilibrium"). */
    static void fieldEnds(ServerLevel sl, LivingEntity caster, String kind) {
        String key = fieldKey(caster, kind);
        if (stop(key)) ParticleShapes.clearModels(sl, caster.position(), key);
    }

    /**
     * Pieces of a line, a beam or a warning, set end to end from a to b, their tops the way it goes. 'piece' = how many blocks
     * long the model is; each is drawn about twice as long. perPiece: ticks that every next one comes later.
     */
    private static void along(ServerLevel sl, ModelFx model, double piece, float wide, Vec3 a, Vec3 b, double perPiece) {
        Vec3 way = b.subtract(a);
        double length = way.length();
        if (length < 0.05) return;
        int count = (int) Math.max(1, Math.round(length / (piece * 2)));
        for (int i = 0; i < count; i++) {
            ParticleShapes.modelAlong(sl, model.scale(wide, (float) (length / count / piece), wide).delay(model.delayTicks() + (int) (i * perPiece)), a.add(way.scale((double) i / count)), way);
        }
    }

    /** The most pieces an edge is made of. */
    private static final int MOST_PIECES = 40;

    /**
     * The edge of a wide field: pieces 8 blocks wide side by side, each standing on the land where it is. part/of: only every
     * so-manieth of them, for an edge that is renewed a bit at a time. opens: they run out from the middle first. Who is further
     * than 'seen' from a piece does not get it.
     */
    private static void edge(ServerLevel sl, LivingEntity caster, Vec3 middle, double radius, ModelFx piece, float high, int part, int of, boolean opens, double seen) {
        int count = Mth.clamp((int) Math.round(Math.TAU * radius / 9.6), 8, MOST_PIECES);
        float wide = (float) (2 * radius * Math.tan(Math.PI / count) / 8);
        for (int i = part; i < count; i += of) {
            Vec3 out = Vec3.directionFromRotation(0, i * 360f / count), spot = middle.add(out.scale(radius)), ground = Spells.groundNear(caster, sl, spot, 12);
            Vec3 at = (ground == null ? spot : ground).add(0, -0.05, 0);
            ModelFx model = piece.scale(wide, high, wide);
            if (piece.frameCount() > 1) model = model.during(0, 0, ModelFx.pose().frame(i % piece.frameCount()));
            if (opens) model = model.during(0, 0, ModelFx.pose().forward((float) radius * 0.93f).up((float) (middle.y - at.y)).scale(0.12f))
                    .during(0, OPENS, ModelFx.pose().forward(0).up(0).scale(1f), ModelFx.Ease.OUT);
            for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(at) < seen * seen) ParticleShapes.modelFor(viewer, model, at, Spells.yawOf(out.scale(-1)), 0, 0);
        }
    }

    /** How long the edge of a field runs outward (ticks). */
    private static final int OPENS = 26;

    /** A few particles in the air round everyone who stands in this field, for them alone. */
    private static void inTheAir(ServerLevel sl, Vec3 middle, double radius, ParticleFx particle, int each, Vec3 wind) {
        RandomSource random = sl.getRandom();
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(middle) > radius * radius) continue;
            for (int i = 0; i < each; i++) {
                Vec3 at = viewer.position().add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(2.5 + random.nextDouble() * 9)).add(0, 0.5 + random.nextDouble() * 4, 0);
                ParticleShapes.spawnFor(viewer, particle, at, wind.add(SpellFx.jitter(0.02)));
            }
        }
    }

    /** Heard by everyone within 'reach' of the field's middle as loud as if it were near, from the side where the middle is. */
    private static void everywhere(ServerLevel sl, Vec3 middle, double reach, String name, float volume, float pitch) {
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = middle.subtract(viewer.position());
            if (way.length() > reach) continue;
            SpellFx.soundFor(viewer, way.length() < 8 ? middle : viewer.position().add(way.normalize().scale(8)), ModSounds.secondLaw(name), volume, pitch);
        }
    }

    /** Heard by everyone near this line, from the point of it that is nearest to them. */
    private static void soundAlong(ServerLevel sl, Vec3 a, Vec3 b, String name, float volume, float pitch) {
        Vec3 way = b.subtract(a);
        double length = Math.max(1e-6, way.lengthSqr());
        for (ServerPlayer viewer : sl.players()) {
            Vec3 near = a.add(way.scale(Mth.clamp(viewer.getEyePosition().subtract(a).dot(way) / length, 0, 1)));
            if (viewer.distanceToSqr(near) < 48 * 48) SpellFx.soundFor(viewer, near, ModSounds.secondLaw(name), volume, pitch);
        }
    }

    /** The place of the open right hand, held out: beams come from there, not out of the eyes. */
    private static Vec3 rightHand(LivingEntity caster, Vec3 way) {
        float k = tall(caster);
        return caster.getEyePosition().add(way.scale(0.65 * k)).add(Spells.rightOf(caster).scale(0.34 * k)).add(0, -0.42 * k, 0);
    }

    /** The body that is falling over is not drawn: something else shows what became of it. (HiddenBody is for the living.) */
    private static void corpseGone(ServerLevel sl, LivingEntity target) {
        if (!target.isAlive()) PacketHandler.sendToAllClients(new CConcealPacket(target.getId(), 24, true));
    }

    // =========================
    // Key 6: Decline
    // =========================

    /** How far from someone a piece of its edge may be and still be shown to them. */
    private static final double RIM_SEEN = 144;
    private static final Vec3 WIND = new Vec3(0.05, 0.006, 0.03);
    private static final float WIND_YAW = Spells.yawOf(WIND);

    /** Decline opens. It follows the caster. */
    static void decline(ServerLevel sl, LivingEntity caster, double radius) {
        Vec3 feet = caster.position();
        edge(sl, caster, feet, radius, DECLINE_RIM.lifetime(OPENS + 34).fade(4, 14), rimHeight(radius), 0, 1, true, 512);
        for (int i = 0; i < 9; i++) rusts(sl, caster, i == 0 ? feet : feet.add(Vec3.directionFromRotation(0, i * 137f).scale(1.5 + i * 0.75)), i == 0 ? 1.7f : between(sl.getRandom(), 0.7, 1.2), i * 2);
        puff(sl, CLOUD_DARK.color(0xD0B5AB97), feet.add(0, 0.6, 0), 3.2f, 0.8f, 40);
        ParticleShapes.ring(sl, DUST_PUFF, feet.add(0, 0.3, 0), 1, 26, 0.24);
        ParticleShapes.ring(sl, RUST_FLAKE, feet.add(0, 0.6, 0), 0.8, 20, 0.2);
        sound(sl, feet, "decline", 3f, 1f);
    }

    private static float rimHeight(double radius) {
        return 0.8f + (float) radius * 0.008f;
    }

    /** A patch of ground cracks and rusts, and is itself again after a while. */
    private static void rusts(ServerLevel sl, LivingEntity caster, Vec3 spot, float size, int delay) {
        Vec3 ground = Spells.groundNear(caster, sl, spot, 4);
        if (ground == null) return;
        ParticleShapes.model(sl, RUST_GROUND.scale(size, 1, size).delay(delay).lifetime(100).fade(12, 40).key(0, ModelFx.pose().scale(0.35f)).key(24, ModelFx.pose().scale(1f), ModelFx.Ease.OUT),
                ground.add(0, 0.01 + 0.004 * (delay % 7), 0), anyYaw(sl), 0, 0);
    }

    /** Every second while it is open. */
    static void declineBreathes(ServerLevel sl, LivingEntity caster, double radius) {
        RandomSource random = sl.getRandom();
        Vec3 feet = caster.position();
        int turn = (int) (sl.getGameTime() / 20 % 2);                                              // half of its edge at a time, each half lasting over two seconds
        edge(sl, caster, feet, radius, DECLINE_RIM.lifetime(58).fade(16, 18).key(0, ModelFx.pose().scale(0.94f)).key(58, ModelFx.pose().scale(1.05f)), rimHeight(radius), turn, 2, false, RIM_SEEN);
        rusts(sl, caster, feet.add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(1 + random.nextDouble() * 9)), between(random, 0.7, 1.3), 0);
        for (int i = 0; i < 3; i++) {                                                             // dust blows past
            Vec3 at = feet.add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(2 + random.nextDouble() * 6)).add(0, 0.5 + random.nextDouble() * 2.2, 0);
            ParticleShapes.model(sl, DRIFT.scale(between(random, 0.8, 1.5)).delay(i * 6).lifetime(46).fade(12, 18).key(0, ModelFx.pose().forward(-2.2f)).key(46, ModelFx.pose().forward(2.6f).up(0.3f))
                    .during(0, 46, ModelFx.pose().roll(i % 2 == 0 ? 50 : -50)), at, WIND_YAW + between(random, -18, 18), 0, 0);
        }
        inTheAir(sl, feet, radius, RUST_FLAKE, 3, WIND);
        inTheAir(sl, feet, radius, FLAKE, 4, WIND);
        inTheAir(sl, feet, radius, DUST_PUFF, 2, WIND);
        if (random.nextInt(5) == 0) sound(sl, feet, random.nextBoolean() ? "bed_creak" : "rot", 0.5f, 0.6f);
    }

    /** One block has just aged. */
    static void declineAges(ServerLevel sl, BlockPos at) {                                        // dozens of times a second: hardly anything each
        Vec3 top = Vec3.atCenterOf(at).add(0, 0.6, 0);
        ParticleShapes.spawn(sl, sl.getRandom().nextBoolean() ? RUST_FLAKE : FLAKE, top.add(SpellFx.jitter(0.4)), WIND);
        if (sl.getRandom().nextInt(4) == 0) ParticleShapes.spawn(sl, DUST_PUFF, top, WIND);
    }

    /** At most so many of these in one tick. */
    private static final int MOST_WEARS = 6;
    private static long wearsTick;
    private static int wears;

    /** A power (shield, wall, field, shot) is wearing away here. */
    static void declineWears(ServerLevel sl, Vec3 at) {
        if (wearsTick != sl.getGameTime()) {
            wearsTick = sl.getGameTime();
            wears = 0;
        }
        if (++wears > MOST_WEARS) return;
        ParticleShapes.model(sl, ROT_BURST.scale(0.8f).lifetime(18).fade(1, 10).key(0, ModelFx.pose().scale(0.35f)).key(18, ModelFx.pose().scale(1.15f).up(-0.35f).roll(30), ModelFx.Ease.OUT), at, anyYaw(sl), 0, 0);
        ParticleShapes.burst(sl, RUST_FLAKE, at, 3, 0.02, 0.08);
    }

    /** Decline closes. */
    static void declineEnd(ServerLevel sl, LivingEntity caster, double radius) {
        Vec3 feet = caster.position();
        edge(sl, caster, feet, radius, DECLINE_RIM.lifetime(40).fade(4, 30).key(0, ModelFx.pose().up(0)).key(40, ModelFx.pose().up(-1.6f), ModelFx.Ease.IN), rimHeight(radius), 0, 2, false, RIM_SEEN);
        ParticleShapes.ring(sl, DUST_PUFF, feet.add(0, 0.3, 0), 2.5, 18, -0.08);
        inTheAir(sl, feet, radius, FLAKE.gravity(0.2f), 10, Vec3.ZERO);
        sound(sl, feet, "decline", 1.2f, 1.4f);
    }

    // =========================
    // Key 6: Certain Death
    // =========================

    /** How many ticks into its sound the beam strikes. */
    private static final int DEATH_SOUND_STRIKES = 20;
    private static final double DEATH_PIECE = 4, NEAR_HAND = 5;

    /** Between the hand and the true line it needs so many blocks; from there on it lies exactly where it strikes. */
    private static Vec3 joins(Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        return from.add(way.scale(Math.min(NEAR_HAND, length * 0.6) / Math.max(length, 1e-3)));
    }

    /** It gathers for so many ticks in the hand, along the line it will take: the warning. */
    static void certainDeathGathers(ServerLevel sl, LivingEntity caster, int ticks) {
        Vec3 from = caster.getEyePosition(), way = caster.getLookAngle(), to = Ray.from(from, way).range(SecondLawDoom.DEATH_RANGE).end(caster, sl);
        Vec3 hand = rightHand(caster, way), near = joins(from, to);
        float k = tall(caster);
        GATHERED.put(caster.getUUID(), sl.getGameTime() + ticks);
        ParticleShapes.clearModels(sl, caster, GATHER_TAG);
        ParticleShapes.modelOnTurning(sl, DEATH_SEED.scale(0.85f * k).lifetime(ticks + 1).fade(2, 0).spin(11f).tag(GATHER_TAG).key(0, ModelFx.pose().frame(0).scale(1.35f)).key(ticks, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.IN)
                .during(0, 0, ModelFx.pose().forward(0.62f * k).right(0.36f * k)), caster, new Vec3(0, caster.getEyeHeight() - 0.42 * k, 0), 0, 0, 0);
        // the line, very bright, throbbing faster and faster: whoever stands in it has this long to step out
        ModelFx line = DEATH_LINE.lifetime(ticks + 2).fade(2, 2).key(0, ModelFx.pose().alpha(1f));
        for (int at = 6, step = 5; at < ticks; at += step, step = Math.max(2, step - 1)) line = line.key(at, ModelFx.pose().alpha(0.45f)).key(at + 1, ModelFx.pose().alpha(1f));
        along(sl, line, DEATH_PIECE, 0.35f, hand, near, 0);
        along(sl, line, DEATH_PIECE, 0.55f, near, to, 0.75);
        Vec3 level = flat(way);
        if (level != null) {                                                                      // and the ground under it, wherever it runs low enough
            double length = to.subtract(from).multiply(1, 0, 1).length();
            for (int i = 0; i * 4 < length; i++) {
                Vec3 over = from.add(way.scale((i * 4 + 0.8) / Math.max(0.2, way.multiply(1, 0, 1).length())));
                Vec3 ground = Spells.groundAt(caster, sl, over);
                if (over.y - ground.y > 4 || over.y - ground.y < 0.05) continue;
                float left = (float) Math.min(4, length - i * 4) / 4;
                ParticleShapes.model(sl, DEATH_FLOOR.scale(0.8f, 1, left).delay(i / 3).lifetime(ticks + 2 - i / 3).fade(3, 3), ground.add(0, 0.04, 0), Spells.yawOf(level), 0, 0);
            }
        }
        Later.times(sl, 0, 2, Math.max(1, ticks / 2 - 1), i -> {                                  // everything near is drawn into it
            if (here(sl, caster)) ParticleShapes.sphere(sl, DEATH_MOTE.lifetime(8, 4), rightHand(caster, caster.getLookAngle()), 1.0 * k * (1.1 - i / (ticks / 2.0)), 4);
        });
        SpellFx.closingRing(sl, caster.position(), 4 * k, 0xC016301F, ticks, 0);
        Later.run(sl, Math.max(0, ticks - DEATH_SOUND_STRIKES), () -> soundAlong(sl, from, to, "certain_death", 1.8f, 1f));
    }

    /** The greenish-black beam. */
    static void certainDeath(ServerLevel sl, LivingEntity caster, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).normalize(), hand = rightHand(caster, way), near = joins(from, to);
        Long heard = GATHERED.remove(caster.getUUID());
        ParticleShapes.clearModels(sl, caster, GATHER_TAG);
        ModelFx beam = DEATH_BEAM.lifetime(9).fade(0, 6).spin(24f), core = DEATH_BEAM.lifetime(20).fade(1, 12).spin(-14f);
        along(sl, beam, DEATH_PIECE, 0.75f, hand, near, 0);
        along(sl, beam, DEATH_PIECE, 1.55f, near, to, 0.34);
        along(sl, core, DEATH_PIECE, 0.3f, hand, near, 0);
        along(sl, core, DEATH_PIECE, 0.6f, near, to, 0.34);                                       // what is left of it thins out behind
        double length = to.distanceTo(from);
        for (int i = 0; i < 5; i++) {
            double far = 3 + i * i * 3.2;
            if (far > length) break;
            ParticleShapes.modelAlong(sl, DEATH_RING.scale(1f + 0.12f * i).delay(i / 2).lifetime(15).fade(0, 9).spin(i % 2 == 0 ? 9 : -9).key(0, ModelFx.pose().scale(0.45f)).key(15, ModelFx.pose().scale(1.5f), ModelFx.Ease.OUT), from.add(way.scale(far)), way);
        }
        for (double far = 2; far < length; far += 3) ParticleShapes.spawnFar(sl, DEATH_SMOKE, from.add(way.scale(far)).add(SpellFx.jitter(0.4)), SpellFx.jitter(0.03));
        ParticleShapes.cone(sl, DEATH_MOTE, hand, way, 40, 14, 0.2, 0.7);
        ParticleShapes.modelAlong(sl, DEATH_SPIKES.scale(0.75f).delay(2).lifetime(26).fade(0, 14).key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(2), ModelFx.Ease.OUT), to, way.scale(-1));       // where it ends
        puff(sl, CLOUD_DARK.color(0xF016301F), to, 1.8f, 0.4f, 26);
        SpellFx.shockRing(sl, caster.position(), 4.5, 0xC016301F, 12, 0);
        if (heard == null || Math.abs(heard - sl.getGameTime()) > 5) {                            // no wind-up, so no sound that led up to it
            soundAlong(sl, from, to, "light_burst", 1.8f, 0.55f);
            soundAlong(sl, from, to, "wither", 1.6f, 0.6f);
        }
    }

    /** Dead on the spot. */
    static void certainlyDies(ServerLevel sl, LivingEntity target) {
        Vec3 feet = target.position();
        float w = 0.95f * wide(target), h = 0.95f * tall(target), yaw = target.yBodyRot;
        ParticleShapes.model(sl, DEATH_SPIKES.scale(w * 1.15f, h, w * 1.15f).lifetime(46).fade(0, 8).key(0, ModelFx.pose().frame(0)).key(4, ModelFx.pose().frame(1), ModelFx.Ease.OUT_BACK).key(26, ModelFx.pose().frame(1.2f))
                .key(46, ModelFx.pose().frame(0), ModelFx.Ease.IN), feet, yaw, 0, 0);
        ParticleShapes.model(sl, DEATH_STAR.scale(1.9f * w).lifetime(70).fade(0, 34).key(0, ModelFx.pose().scale(0.1f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.03, 0), yaw, 0, 0);
        ParticleShapes.burst(sl, DEATH_MOTE, chest(target), 14, 0.04, 0.2);
        puff(sl, CLOUD_DARK.color(0xF016301F), chest(target), 1.6f * w, 0.6f, 30);
        Later.run(sl, 1, () -> {                                                                  // unless something else died for it
            if (target.isAlive()) return;
            corpseGone(sl, target);
            ModelFx husk = upright(target) ? HUSK.scale(0.9375f * tall(target)) : HUSK.scale(target.getBbWidth() * 1.15f, target.getBbHeight() * 0.55f, target.getBbWidth() * 1.6f);
            ParticleShapes.model(sl, husk.color(0xFF35523F).lifetime(46).fade(0, 14).key(0, ModelFx.pose().frame(0)).key(14, ModelFx.pose().frame(0.25f)).key(34, ModelFx.pose().frame(4), ModelFx.Ease.IN), feet, yaw, 0, 0);
            ParticleShapes.ring(sl, DEATH_SMOKE, feet.add(0, 0.2, 0), 0.4 * w, 8, 0.05);
        });
        sound(sl, feet, "heartbeat", 1.6f, 0.55f);
        sound(sl, feet, "hollow", 1.4f, 0.6f);
    }

    /** One drawing of the look of Dying lasts so long before the next takes its place. */
    private static final int DYING_DRAWN = 100;

    /** Dying: seen on it for as long as it lasts. */
    static void dying(ServerLevel sl, LivingEntity target, int ticks) {
        String key = DYING_TAG + target.getUUID();
        boolean was = stop(key);
        ParticleShapes.clearModels(sl, target, DYING_TAG);
        Vec3 over = over(target, 0.12);
        float size = 0.6f * signSize(target);
        if (ticks <= 0) {                                                                         // it goes out
            if (!was || !here(sl, target)) return;
            ParticleShapes.modelOn(sl, CANDLE.scale(size).color(0xA0708078).lifetime(18).fade(0, 14).key(0, ModelFx.pose().frame(0.9f)).key(18, ModelFx.pose().up(0.35f)), target, over, 0, 0, 0);
            ParticleShapes.burst(sl, DEATH_SMOKE, target.position().add(over).add(0, 0.4 * size, 0), 4, 0.01, 0.04);
            return;
        }
        show(sl, key, target, DYING_DRAWN, ticks, t -> {
            int left = Math.min(DYING_DRAWN, ticks - t);
            boolean first = t == 0;
            ModelFx candle = CANDLE.scale(size).lifetime(left + 2).fade(first ? 6 : 0, 0).tag(DYING_TAG).key(0, ModelFx.pose().frame((float) t / ticks)).key(left, ModelFx.pose().frame((float) (t + left) / ticks));
            if (first) candle = candle.during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            ParticleShapes.modelOn(sl, candle.unseenByWearer(), target, over, 20, 0, 0);
            ModelFx skin = onSkin(target, VEINS, CRUST_BEAST.color(0xFF35523F)).lifetime(left + 2).fade(first ? 8 : 0, 0).tag(DYING_TAG).during(0, 0, ModelFx.pose().frame(upright(target) ? 0 : 2));
            for (int i = 0; i * 10 <= left; i++) skin = skin.key(i * 10, ModelFx.pose().scale(i % 2 == 0 ? 1f : 1.035f), ModelFx.Ease.IN_OUT);           // they pulse
            wear(sl, target, skin);
            Later.times(sl, 0, 20, Math.max(1, left / 20), i -> {
                if (!here(sl, target) || !SHOWN.containsKey(key)) return;
                ParticleShapes.spawn(sl, DROP.color(0xFF16301F).endColor(0x8016301F), chest(target).add(SpellFx.jitter(0.3)), Vec3.ZERO);
                ParticleShapes.burst(sl, DEATH_MOTE, chest(target), 2, 0.01, 0.05);
                if (i % 2 == 0) sound(sl, target.position(), "heartbeat", 0.5f, 0.7f);
            });
        });
        if (was) return;
        ParticleShapes.burst(sl, DEATH_SMOKE, chest(target), 8, 0.02, 0.09);
        sound(sl, target.position(), "wither", 1f, 0.6f);
    }

    // =========================
    // Key 6: Sure Hit
    // =========================

    private static final double SURE_PIECE = 2;

    /** The dark yellow beam along these points, round every corner, into the target. */
    static void sureHit(ServerLevel sl, LivingEntity caster, List<Vec3> path, LivingEntity target) {
        if (path.size() < 2) return;
        Vec3 start = rightHand(caster, path.get(1).subtract(path.getFirst()).normalize()), a = start;
        double gone = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 b = path.get(i);
            int delay = (int) (gone / 16);                                                        // it is there almost at once
            boolean last = i == path.size() - 1;
            along(sl, SURE_BEAM.delay(delay).lifetime(16).fade(0, 10).spin(20f), SURE_PIECE, 0.5f, a, b, 0.2);
            along(sl, SURE_BEAM.delay(delay + 3).lifetime(20).fade(0, 14).spin(-16f), SURE_PIECE, 0.2f, a, b, 0.2);
            if (!last) {
                ParticleShapes.model(sl, SURE_JOINT.scale(0.95f).delay(delay).lifetime(22).fade(0, 12).spin(16f).key(0, ModelFx.pose().scale(0.3f)).key(4, ModelFx.pose().scale(1.15f), ModelFx.Ease.OUT_BACK).key(22, ModelFx.pose().scale(0.5f)), b, 0, 0, 0);
                ParticleShapes.burst(sl, SURE_SPARK, b, 8, 0.05, 0.22);
            }
            gone += b.distanceTo(a);
            a = b;
        }
        Vec3 end = path.getLast(), into = end.subtract(path.get(path.size() - 2));
        if (into.lengthSqr() < 1e-4) into = caster.getLookAngle();
        ParticleShapes.modelAlong(sl, SURE_HEAD.scale(0.8f).delay((int) (gone / 16)).lifetime(12).fade(0, 7).spin(25f), end, into);
        glints(sl, target, end, 2.1f * signSize(target));
        ParticleShapes.cone(sl, SURE_SPARK, end, into, 90, 18, 0.12, 0.45);
        ParticleShapes.cone(sl, SURE_SPARK, start, caster.getLookAngle(), 50, 8, 0.05, 0.25);
        soundAlong(sl, start, end, "sure_hit", 1.5f, 1f);
    }

    /** A glint on whoever is struck, turned to each one who looks. */
    private static void glints(ServerLevel sl, LivingEntity target, Vec3 at, float size) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer == target || viewer.distanceToSqr(at) > 96 * 96) continue;
            Vec3 way = viewer.getEyePosition().subtract(at);
            Vec3 front = way.lengthSqr() < 0.1 ? at : at.add(way.normalize().scale(Math.min(way.length() * 0.5, 0.3 + target.getBbWidth() * 0.6)));
            ParticleShapes.modelFor(viewer, SURE_STAR.scale(size).lifetime(13).fade(0, 8).key(0, ModelFx.pose().scale(0.2f).roll(-40)).key(4, ModelFx.pose().scale(1f).roll(0), ModelFx.Ease.OUT_BACK).key(13, ModelFx.pose().scale(0.7f).roll(20)),
                    front, Spells.yawOf(way), 0, 0);
        }
    }

    /** The arm carries it for a while. */
    static void sureHitArm(ServerLevel sl, LivingEntity caster, int ticks) {
        String key = ARM_TAG + caster.getUUID();
        boolean[] carried = {false};
        ParticleShapes.clearModels(sl, caster, ARM_TAG);
        show(sl, key, caster, 10, ticks, t -> {
            boolean carries = SecondLawDoom.armBlows(caster) > 0;
            carried[0] |= carries;
            if (carried[0] && !carries) {                                                         // its last blow is struck
                stop(key);
                ParticleShapes.clearModels(sl, caster, ARM_TAG);
                return;
            }
            Vec3 arm = chest(caster).add(Spells.rightOf(caster).scale(0.36 * tall(caster)));
            ParticleShapes.spawn(sl, SURE_SPARK, arm.add(SpellFx.jitter(0.25)), SpellFx.jitter(0.02));
            if (t % 40 != 0) return;
            int left = Math.min(40, ticks - t);
            ModelFx coil = SURE_ARM.lifetime(left + 1).fade(t == 0 ? 5 : 0, t + left >= ticks ? 8 : 0).tag(ARM_TAG);
            for (int i = 0; i * 10 <= left; i++) coil = coil.key(i * 10, ModelFx.pose().alpha(i % 2 == 0 ? 1f : 0.7f), ModelFx.Ease.IN_OUT);
            if (upright(caster)) wear(sl, caster, coil.scale(0.9375f * tall(caster)));
        });
    }

    /** The arm lashes out like a whip. */
    static void sureHitWhip(ServerLevel sl, LivingEntity caster, LivingEntity target) {
        Vec3 look = Spells.flatLook(caster), right = Spells.rightOf(caster), end = target.getBoundingBox().getCenter();
        Vec3 from = chest(caster).add(right.scale(0.4 * tall(caster))).add(look.scale(0.4)), way = end.subtract(from);
        double bow = Math.min(2.6, way.length() * 0.3) * (sl.getRandom().nextBoolean() ? 1 : 0.6);
        Vec3 last = from;
        for (int i = 1; i <= 8; i++) {                                                            // out to the side, up, and down on it
            double t = i / 8.0, sway = Math.sin(t * Math.PI);
            Vec3 next = from.add(way.scale(t)).add(right.scale(sway * (1 - t) * bow * 1.5)).add(0, sway * bow * 0.7, 0);
            along(sl, SURE_BEAM.delay(i / 4).lifetime(9 + i / 3).fade(0, 6).spin(18f), SURE_PIECE, 0.4f - 0.03f * i, last, next, 0);
            last = next;
        }
        ParticleShapes.slashBetween(sl, SURE_LINE, from, end);
        glints(sl, target, end, 1.5f * signSize(target));
        ParticleShapes.cone(sl, SURE_SPARK, end, way, 110, 12, 0.08, 0.35);
        sound(sl, from, "sure_hit", 0.9f, 1.45f);
        sound(sl, end, "sure_hit", 1f, 1.3f);
    }

    // =========================
    // Key 6: the Left Hand
    // =========================

    /** Half a beat of the hand, ticks. */
    private static final int BEAT = 11;

    /** How the raised hand is worn: what a unit of the body is worth in blocks, how much further out and up its shoulder is than a person's, and how large the hand is. */
    private record Raised(float unit, float out, float up, float size) {
        static Raised of(LivingEntity caster, boolean grown) {
            float k = tall(caster);
            SecondLawForms.Shape shape = SecondLawForms.shapeOf(caster);
            if (grown || shape == SecondLawForms.Shape.HAND) return new Raised(1.82f / 16 * k, 3.4f, 2.6f, 2.2f * k);
            if (shape == null) return new Raised(PERSON * k, 0, 0, 1.05f * k);
            return switch (shape) {                                                               // on the shoulder of the shape they wear
                case TIME_GIANT -> new Raised(4f / 16, 1.5f, 0, 3.8f);
                case GOD_OF_DECAY -> new Raised(5.3f / 16, 2.4f, 7.4f, 4.4f);
                default -> new Raised(1.82f / 16 * k, 3.4f, 2.6f, 1.9f * k);
            };
        }

        ModelFx.Pose arm() {
            return ModelFx.pose().move(0, up * unit, -out * unit);
        }

        ModelFx.Pose wrist() {
            return ModelFx.pose().move(1.4f * unit, (33 + up) * unit, -(9.4f + out) * unit);
        }

        /** Its middle, for lights and motes. */
        Vec3 palm(LivingEntity caster) {
            Vec3 look = Vec3.directionFromRotation(0, caster.yBodyRot), right = new Vec3(-look.z, 0, look.x);
            return caster.position().add(right.scale(-(9.4 + out) * unit)).add(look.scale(2 * unit)).add(0, (33 + up) * unit + 0.6 * size, 0);
        }
    }

    private static void wearHand(ServerLevel sl, LivingEntity caster, ModelFx model) {
        ParticleShapes.modelOnTurning(sl, model.tag(HAND_TAG).unseenByWearer().shownWhileHidden(), caster, Vec3.ZERO, 0, 0, 0);
    }

    /** What its owner sees of it in first person: its back, up on the left. */
    private static void ownHand(LivingEntity caster, ModelFx model, float size) {
        if (!(caster instanceof ServerPlayer owner)) return;
        ParticleShapes.modelOnFor(owner, model.scale(size).tag(HAND_TAG).turningWithHead().firstPersonOnly().shownWhileHidden().during(0, 0, ModelFx.pose().move(0.95f, 0, -0.62f)), owner, new Vec3(0, -0.92, 0), 0, 0, 0);
    }

    /** One second before the hand opens, for everyone near. */
    static void heartbeat(ServerLevel sl, LivingEntity caster) {
        int ticks = SecondLawHand.HEARTBEAT;
        boolean grown = SecondLawForms.isHandGrown(caster);
        Raised way = Raised.of(caster, grown);
        ParticleShapes.clearModels(sl, caster, HAND_TAG);
        // the arm goes up with its fist closed, and swells with the beat
        wearHand(sl, caster, LEFT_ARM.scale(way.unit * 16).lifetime(ticks + 2).fade(5, 0).during(0, 0, way.arm()).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(8, ModelFx.pose().frame(0.3f))
                .key(11, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(ticks, ModelFx.pose().frame(1)));
        ModelFx fist = LEFT_HAND.lifetime(ticks + 2).fade(5, 0).key(0, ModelFx.pose().frame(0).scale(0.5f)).key(4, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).key(8, ModelFx.pose().scale(0.92f)).key(12, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT)
                .key(ticks, ModelFx.pose().scale(1f));
        wearHand(sl, caster, fist.scale(way.size).during(0, 0, way.wrist()));
        ownHand(caster, fist, grown ? 0.55f : 0.42f);
        for (int beat : new int[]{0, 8}) {
            SpellFx.shockRing(sl, caster.position(), beat == 0 ? 7 : 5, 0xD03A4C92, 14, beat);
            Later.run(sl, beat, () -> {
                if (here(sl, caster)) ParticleShapes.sphere(sl, HAND_MOTE, way.palm(caster), 0.9 * way.size, 12);
            });
        }
        everywhere(sl, caster.position(), SecondLawHand.REACH + 12, "heartbeat", 2f, 0.7f);          // as loud for the last one who could see it as for the first
    }

    /** The hand is up, for so long at most. As large as a door if grown. */
    static void handRises(ServerLevel sl, LivingEntity caster, int ticks, boolean grown) {
        Raised way = Raised.of(caster, grown);
        String key = HAND_TAG + caster.getUUID();
        RAISED.put(caster.getUUID(), grown);
        ParticleShapes.clearModels(sl, caster, HAND_TAG);
        ModelFx arm = LEFT_ARM.scale(way.unit * 16).lifetime(ticks + 4).fade(0, 4).during(0, 0, way.arm()).key(0, ModelFx.pose().frame(1));
        ModelFx hand = LEFT_HAND.lifetime(ticks + 4).fade(0, 4).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(0.15f)).key(9, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BACK);
        ModelFx halo = HAND_HALO.scale(3f * way.size).lifetime(ticks + 4).fade(6, 6).key(0, ModelFx.pose().scale(0.1f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        for (int at = 9 + BEAT, i = 1; at < ticks && i < 40; at += BEAT, i++) {                    // it opens, and then it beats
            arm = arm.key(at, ModelFx.pose().frame(i % 2 == 1 ? 2 : 1), ModelFx.Ease.IN_OUT);
            hand = hand.key(at, ModelFx.pose().frame(i % 2 == 1 ? 3 : 2), ModelFx.Ease.IN_OUT);
            halo = halo.key(at + 3, ModelFx.pose().scale(i % 2 == 1 ? 1.1f : 0.96f), ModelFx.Ease.IN_OUT);
        }
        wearHand(sl, caster, arm);
        wearHand(sl, caster, hand.scale(way.size).during(0, 0, way.wrist()));
        ModelFx.Pose wrist = way.wrist();
        wearHand(sl, caster, halo.during(0, 0, wrist.forward(-0.35f * way.size).up(wrist.up() + 0.62f * way.size)).during(0, ticks + 4, ModelFx.pose().roll(ticks * 0.6f)));
        ownHand(caster, hand, grown ? 0.55f : 0.42f);
        SpellFx.shockRing(sl, caster.position(), 8, 0xD03A4C92, 18, 6);
        ParticleShapes.burst(sl, HAND_MOTE, way.palm(caster), 26, 0.06, 0.32);
        sound(sl, caster.position(), "hand_opens", 3f, 1f);
        show(sl, key, caster, 5, ticks, t -> {
            Vec3 palm = way.palm(caster);
            ParticleShapes.sphere(sl, HAND_MOTE, palm, 0.8 * way.size, 3);
            if (t % 10 == 0) ParticleShapes.spawn(sl, DROP.color(0xFF5F7CC4).endColor(0x802A3144), palm.add(SpellFx.jitter(0.3 * way.size)), Vec3.ZERO);
            if (t > 0 && t % (2 * BEAT) < 5) sound(sl, caster.position(), "heartbeat", 1.6f, 0.8f);
        });
    }

    /** How long one call keeps the hand before their eyes: a little longer than the time between two. */
    private static final int FILLS = 7;

    /** What this player sees while the hand holds them: it fills the whole screen. Called every 5 ticks. */
    static void handFills(ServerPlayer viewer, LivingEntity caster) {
        if (viewer.connection == null) return;
        PacketHandler.sendToPlayer(new CLeftHandPacket(FILLS), viewer);
        if (viewer.level() instanceof ServerLevel sl && rarely(sl, "fills" + viewer.getUUID(), 20)) SpellFx.soundFor(viewer, viewer.getEyePosition(), ModSounds.secondLaw("heartbeat"), 0.9f, 0.9f);
    }

    /** It holds this one (seen by the others). Called every second. */
    static void handHolds(ServerLevel sl, LivingEntity target) {                                   // perhaps 40 of them: one model each
        float size = 0.75f * Mth.clamp(Math.min(tall(target), wide(target)), 0.6f, 3f);
        ParticleShapes.modelOnTurning(sl, HAND_PRINT.scale(size).lifetime(24).fade(4, 6).unseenByWearer().during(0, 0, ModelFx.pose().forward(target.getBbWidth() * (upright(target) ? 0.5f : 0.85f) + 0.12f))
                .key(0, ModelFx.pose().scale(0.9f)).key(6, ModelFx.pose().scale(1.08f), ModelFx.Ease.OUT).key(24, ModelFx.pose().scale(0.94f)), target, new Vec3(0, target.getBbHeight() * 0.82, 0), 0, 0, 0);
        ParticleShapes.burst(sl, HAND_MOTE, chest(target), 2, 0.01, 0.05);
    }

    /** It is lowered. */
    static void handFalls(ServerLevel sl, LivingEntity caster) {
        stop(HAND_TAG + caster.getUUID());
        Boolean grown = RAISED.remove(caster.getUUID());
        ParticleShapes.clearModels(sl, caster, HAND_TAG);
        if (!here(sl, caster)) return;
        boolean opened = grown != null;                                                           // else it was let go during the heartbeat
        Raised way = Raised.of(caster, opened ? grown : SecondLawForms.isHandGrown(caster));
        ModelFx fist = LEFT_HAND.lifetime(12).fade(0, 7).key(0, ModelFx.pose().frame(opened ? 2 : 0)).key(8, ModelFx.pose().frame(0).scale(0.7f), ModelFx.Ease.IN).key(12, ModelFx.pose().scale(0.4f));
        wearHand(sl, caster, LEFT_ARM.scale(way.unit * 16).lifetime(12).fade(0, 8).during(0, 0, way.arm()).key(0, ModelFx.pose().frame(1)).key(12, ModelFx.pose().frame(0)));
        wearHand(sl, caster, fist.scale(way.size).during(0, 0, way.wrist()));
        ownHand(caster, fist, 0.42f);
        ParticleShapes.burst(sl, HAND_MOTE, way.palm(caster), 12, 0.02, 0.1);
        if (opened) sound(sl, caster.position(), "hand_opens", 1f, 1.5f);
    }

    // =========================
    // Key 6: the Withering Palm
    // =========================

    /** The palm is held out in front, for so long. */
    static void witheringPalm(ServerLevel sl, LivingEntity caster, int ticks) {
        float k = tall(caster);
        ParticleShapes.clearModels(sl, caster, PALM_TAG);
        ModelFx palm = WITHER_PALM.lifetime(ticks).fade(4, 6).tag(PALM_TAG).key(0, ModelFx.pose().frame(0).scale(0.4f)).key(7, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.OUT_BACK);
        for (int at = 19, i = 0; at < ticks; at += 12, i++) palm = palm.key(at, ModelFx.pose().frame(i % 2 == 0 ? 2 : 1), ModelFx.Ease.IN_OUT);
        ModelFx swirl = PALM_SWIRL.lifetime(ticks).fade(5, 8).tag(PALM_TAG).key(0, ModelFx.pose().scale(0.2f)).key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, ticks, ModelFx.pose().roll(-ticks * 9f));
        float ahead = 1.35f * k;
        ParticleShapes.modelOnTurning(sl, palm.scale(1.75f * k).unseenByWearer().shownWhileHidden().during(0, 0, ModelFx.pose().forward(ahead)), caster, new Vec3(0, 0.1 * k, 0), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, swirl.scale(2.9f * k).unseenByWearer().shownWhileHidden().during(0, 0, ModelFx.pose().forward(ahead - 0.25f)), caster, new Vec3(0, 1.35 * k, 0), 0, 0, 0);
        if (caster instanceof ServerPlayer owner) {                                               // before their own eyes it is small and low, so that they still see who comes
            ParticleShapes.modelOnFor(owner, palm.scale(0.4f).turningWithHead().firstPersonOnly().during(0, 0, ModelFx.pose().move(0.95f, 0, 0.42f)), owner, new Vec3(0, -0.86, 0), 0, 0, 0);
            ParticleShapes.modelOnFor(owner, swirl.scale(1.9f).color(0x60FFFFFF).turningWithHead().firstPersonOnly().during(0, 0, ModelFx.pose().move(1.5f, 0, 0)), owner, new Vec3(0, -0.25, 0), 0, 0, 0);
        }
        boolean held = SecondLawDoom.isPalmOut(caster);                                             // (else it is only shown)
        Later.repeat(sl, 5, ticks - 5, t -> {
            if (!here(sl, caster) || held && !SecondLawDoom.isPalmOut(caster)) return false;
            Vec3 at = caster.getEyePosition().add(caster.getLookAngle().scale(ahead + 0.6));
            ParticleShapes.spawn(sl, FLAKE, at.add(SpellFx.jitter(0.9)), caster.getLookAngle().scale(-0.03));
            return true;
        });
        ParticleShapes.ring(sl, DUST_PUFF, caster.position().add(0, 0.2, 0), 0.8, 10, 0.08);
        sound(sl, caster.position(), "wither", 1.4f, 0.8f);
    }

    /** Something withers against it here. */
    static void palmWithers(ServerLevel sl, LivingEntity caster, Vec3 at) {
        if (!rarely(sl, "palm" + caster.getUUID() + BlockPos.containing(at), 3)) return;
        ParticleShapes.model(sl, ROT_BURST.scale(1.15f).lifetime(20).fade(0, 12).key(0, ModelFx.pose().scale(0.3f)).key(20, ModelFx.pose().scale(1.25f).roll(35).up(-0.5f), ModelFx.Ease.OUT), at, caster.getYRot(), 0, 0);
        ParticleShapes.burst(sl, FLAKE, at, 8, 0.03, 0.12);
        ParticleShapes.burst(sl, DUST_PUFF, at, 3, 0.01, 0.05);
        if (rarely(sl, "palm" + caster.getUUID(), 4)) sound(sl, at, "wither", 0.9f, 1.4f);
    }

    /** The palm is lowered. */
    static void palmEnd(ServerLevel sl, LivingEntity caster) {
        ParticleShapes.clearModels(sl, caster, PALM_TAG);
        if (!here(sl, caster)) return;
        float k = tall(caster);
        ParticleShapes.modelOnTurning(sl, WITHER_PALM.scale(1.75f * k).lifetime(13).fade(0, 9).unseenByWearer().shownWhileHidden().during(0, 0, ModelFx.pose().forward(1.35f * k)).key(0, ModelFx.pose().frame(1))
                .key(13, ModelFx.pose().frame(0).up(-0.6f).scale(0.8f), ModelFx.Ease.IN), caster, new Vec3(0, 0.1 * k, 0), 0, 0, 0);
        ParticleShapes.burst(sl, FLAKE, caster.getEyePosition().add(Spells.flatLook(caster).scale(1.4 * k)).add(0, -0.4, 0), 12, 0.02, 0.08);
    }

    // =========================
    // Key 6: Grave Dirt
    // =========================

    /** A fistful of ground is ripped up. */
    static void graveDirt(ServerLevel sl, LivingEntity caster) {
        float k = tall(caster);
        Vec3 look = Spells.flatLook(caster), spot = caster.position().add(look.scale(1.2 * k)), ground = Spells.groundNear(caster, sl, spot, 2.5);
        Vec3 hole = ground == null ? caster.position() : ground, hand = rightHand(caster, caster.getLookAngle());
        ParticleShapes.model(sl, GRAVE_HOLE.scale(1.1f * k).lifetime(90).fade(0, 30).key(0, ModelFx.pose().scale(0.3f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), hole.add(0, 0.02, 0), anyYaw(sl), 0, 0);
        ParticleShapes.model(sl, GRAVE_CLOD.scale(0.75f * k).lifetime(6).fade(0, 1).key(0, ModelFx.pose().up((float) (hole.y - hand.y)).scale(0.7f)).key(3, ModelFx.pose().up(0).scale(1.1f), ModelFx.Ease.OUT).key(6, ModelFx.pose().forward(0.8f).scale(1.6f)), hand, caster.getYRot(), 0, 0);
        ParticleShapes.cone(sl, EARTH, hole.add(0, 0.2, 0), new Vec3(0, 1, 0), 70, 22, 0.15, 0.5);
        ParticleShapes.cone(sl, EARTH, hand, caster.getLookAngle(), 26, 16, 0.4, 1.1);
        ParticleShapes.burst(sl, DUST_PUFF.color(0xA06B4A2E), hole.add(0, 0.3, 0), 6, 0.03, 0.09);
        sound(sl, caster.position(), "grave_dirt", 1.8f, 1f);
    }

    /** Blocks a tick that a piece flies. */
    private static final double DIRT_SPEED = 7;

    /** One piece flies, fast, from here to there. */
    static void graveDirtPiece(ServerLevel sl, Vec3 from, Vec3 to, boolean hit) {
        Vec3 way = to.subtract(from);
        if (way.lengthSqr() < 0.04) return;
        int ticks = Math.max(2, (int) Math.ceil(way.length() / DIRT_SPEED));
        ParticleShapes.modelAlong(sl, GRAVE_SHOT.scale(0.62f).lifetime(ticks).fade(0, 0).spin(30f).key(0, ModelFx.pose().forward(0))
                .key(ticks, ModelFx.pose().forward((float) way.multiply(1, 0, 1).length()).up((float) way.y)), from, way);
        Later.run(sl, ticks, () -> {
            ParticleShapes.cone(sl, EARTH, to, way.scale(-1), 100, hit ? 7 : 5, 0.08, 0.3);
            ParticleShapes.spawn(sl, DUST_PUFF.color(0xB06B4A2E), to, SpellFx.jitter(0.02));
            if (hit && rarely(sl, "dirt" + BlockPos.containing(to), 4)) sound(sl, to, "grave_dirt", 0.5f, 1.7f);
        });
    }

    // =========================
    // Key 7: time
    // =========================

    /** One drawing of a field lasts so long before the next fades over it: whoever comes later sees it too. */
    private static final int FIELD_DRAWN = 100, FIELD_OVER = 12;

    /** A drawing of something that lies or stands in a field from tick t on. */
    private static ModelFx drawn(ModelFx model, int t, int ticks, String key) {
        int left = Math.min(FIELD_DRAWN, ticks - t);
        return model.lifetime(left + FIELD_OVER).fade(t == 0 ? 8 : FIELD_OVER, FIELD_OVER).tag(key);
    }

    /** Where the long hand stands at tick t. */
    private static float handAt(SecondLawTime.Pace pace, int t) {
        return switch (pace) {
            case FASTER -> t * 26f;
            case SLOWER -> t * 0.6f;
            case BROKEN -> {                                                                      // it jumps on, sticks, and jumps again: never the same way
                int step = t / 8;
                yield step * 31f + (step * 7919 % 13 - 6) * 24f;
            }
        };
    }

    /** The clock on the ground, 'size' blocks across, its hands moving from tick t on. */
    private static void clock(ServerLevel sl, Vec3 at, float size, int t, int ticks, String key, float yaw, java.util.function.IntFunction<Float> hand, boolean jumps) {
        ModelFx face = drawn(DIAL.scale(size), t, ticks, key);
        if (t == 0) face = face.key(0, ModelFx.pose().scale(0.1f)).key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, face, at.add(0, 0.06, 0), yaw, 0, 0);
        int last = Math.min(FIELD_DRAWN, ticks - t) + FIELD_OVER, step = jumps ? 8 : 20;
        for (int i = 0; i < 2; i++) {
            float share = i == 0 ? 1f : 1 / 12f;
            ModelFx pointer = drawn((i == 0 ? HAND_LONG : HAND_SHORT).scale(size, Math.min(4, size), size), t, ticks, key).during(0, 0, ModelFx.pose().yaw(hand.apply(t) * share));
            for (int k = step; k <= last + step && k < 60 * step; k += step) {
                if (jumps) pointer = pointer.during(k, k + 2, ModelFx.pose().yaw(hand.apply(t + k) * share), ModelFx.Ease.OUT);
                else pointer = pointer.key(k, ModelFx.pose().yaw(hand.apply(t + k) * share));
            }
            if (t == 0) pointer = pointer.during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
            ParticleShapes.model(sl, pointer, at.add(0, 0.1 + 0.05 * i, 0), yaw + i * 100, 0, 0);
        }
    }

    /** The pace of time changes in this circle for so long. */
    static void pace(ServerLevel sl, LivingEntity caster, Vec3 at, double radius, int ticks, SecondLawTime.Pace pace) {
        String key = fieldKey(caster, "pace");
        fieldEnds(sl, caster, "pace");
        Vec3 ground = Spells.groundAt(caster, sl, at.add(0, 0.3, 0));
        float yaw = caster.getYRot(), size = (float) Math.min(13, radius * 0.6);
        edge(sl, caster, ground, radius, RIM_WATER.lifetime(OPENS + 20).fade(3, FIELD_OVER).tag(key), 1f, 0, 1, true, 200);
        show(sl, key, null, 2, ticks, t -> {
            if (t % FIELD_DRAWN == 0) {
                clock(sl, ground, size, t, ticks, key, yaw, now -> handAt(pace, now), pace == SecondLawTime.Pace.BROKEN);
                if (t > 0) edge(sl, caster, ground, radius, drawn(RIM_WATER, t, ticks, key), 1f, 0, 1, false, 200);
            }
            if (t == OPENS) edge(sl, caster, ground, radius, RIM_WATER.lifetime(Math.max(20, Math.min(ticks, FIELD_DRAWN) - OPENS + FIELD_OVER)).fade(FIELD_OVER, FIELD_OVER).tag(key), 1f, 0, 1, false, 200);
            int every = pace == SecondLawTime.Pace.SLOWER ? 10 : pace == SecondLawTime.Pace.FASTER ? 2 : 6;
            if (t % every == 0 && t < ticks - 20) falls(sl, caster, ground, radius * 0.9, pace, key);
            int ticking = switch (pace) { case FASTER -> 6; case SLOWER -> 50; case BROKEN -> 4; };       // water that keeps time
            if (t % ticking == 0 && (pace != SecondLawTime.Pace.BROKEN || sl.getRandom().nextInt(4) == 0))
                sound(sl, ground, "water_drop", 1.3f, pace == SecondLawTime.Pace.SLOWER ? 0.55f : pace == SecondLawTime.Pace.FASTER ? 1.5f : between(sl.getRandom(), 0.6, 1.7));
        });
        sound(sl, ground, "time_shift", 2.4f, pace == SecondLawTime.Pace.FASTER ? 1.35f : pace == SecondLawTime.Pace.SLOWER ? 0.7f : 1f);
    }

    /** A great drop falls the way time runs here: at once, hardly at all, or in two halves with a stop between. */
    private static void falls(ServerLevel sl, LivingEntity caster, Vec3 middle, double radius, SecondLawTime.Pace pace, String key) {
        RandomSource random = sl.getRandom();
        Vec3 ground = Spells.groundNear(caster, sl, middle.add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(Math.sqrt(random.nextDouble()) * radius)), 5);
        if (ground == null) return;
        float high = between(random, 4.5, 8), size = between(random, 0.35, 0.7);
        int ticks = switch (pace) { case FASTER -> 6; case SLOWER -> 90; case BROKEN -> 30; };
        ModelFx drop = BIG_DROP.scale(size).lifetime(ticks).fade(2, 1).tag(key).key(0, ModelFx.pose().up(high).scale(0.6f));
        if (pace == SecondLawTime.Pace.BROKEN) drop = drop.key(6, ModelFx.pose().up(high * 0.55f).scale(1f), ModelFx.Ease.IN).key(25, ModelFx.pose().up(high * 0.53f)).key(30, ModelFx.pose().up(0.2f), ModelFx.Ease.IN);
        else drop = drop.key(ticks, ModelFx.pose().up(0.2f).scale(1f), pace == SecondLawTime.Pace.SLOWER ? ModelFx.Ease.LINEAR : ModelFx.Ease.IN);
        ParticleShapes.model(sl, drop, ground, 0, 0, 0);
        Later.run(sl, ticks, () -> {
            if (SHOWN.containsKey(key)) ParticleShapes.ring(sl, TIME_DROP, ground.add(0, 0.15, 0), 0.1, 5, 0.07);
        });
    }

    /** Blocks between two of the three moments over a head. */
    private static final float MOMENT_GAP = 0.74f;

    /** Something is cut out of time: from the caster (No beginning) or from the target. */
    static void cut(ServerLevel sl, LivingEntity caster, LivingEntity target, SecondLawTime.Cut cut) {
        LivingEntity of = cut == SecondLawTime.Cut.NO_BEGINNING ? caster : target;
        if (of != caster) ParticleShapes.slashBetween(sl, YEARS_LINE.color(0xB0BFD8DC).core(0xE0FFFFFF).width(0.12f), chest(caster), of.position().add(over(of, 0.4)));
        moments(sl, of, cut, 1f, 16, 56);
        Later.run(sl, 16, () -> {
            if (!here(sl, of)) return;
            Vec3 at = of.position().add(over(of, 0.75));
            ParticleShapes.burst(sl, TIME_DROP, at, 18, 0.05, 0.25);
            SpellFx.shockRing(sl, of.position(), 3, 0xC0BFD8DC, 12, 0);
        });
        Later.run(sl, 4, () -> sound(sl, of.position(), "time_cut", 1.7f, 1f));
    }

    /** What this one did has led to nothing. */
    static void noOutcome(ServerLevel sl, LivingEntity target) {
        moments(sl, target, SecondLawTime.Cut.NO_OUTCOME, 0.7f, 0, 30);
        ParticleShapes.burst(sl, TIME_DROP, target.position().add(over(target, 0.5)), 8, 0.03, 0.14);
        sound(sl, target.position(), "time_cut", 0.7f, 1.5f);
    }

    /** The beginning, the course and the outcome in a row over a head, turned to everyone who looks. At 'cutAt' a blade parts one from them (0: it is off already), and it falls. */
    private static void moments(ServerLevel sl, LivingEntity of, SecondLawTime.Cut cut, float size, int cutAt, int ticks) {
        float k = size * signSize(of);
        int lost = cut.ordinal();
        double above = 0.75 * k;
        for (int i = 0; i < 3; i++) {
            float aside = (1 - i) * MOMENT_GAP * k;                                               // a reader's left is the row's own right
            ModelFx moment = MOMENTS[i].scale(0.6f * k).lifetime(ticks).fade(cutAt > 0 ? 3 : 1, 8).during(0, 0, ModelFx.pose().right(aside));
            if (cutAt > 0) moment = moment.during(0, 0, ModelFx.pose().scale(0.1f)).during(i * 2, i * 2 + 7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            if (i == lost) {
                int falls = Math.min(ticks, cutAt + 20);
                moment = moment.color(cutAt > 0 ? 0xFFFFFFFF : 0xFF98A4AC).lifetime(falls).fade(cutAt > 0 ? 3 : 0, 8).during(cutAt, falls, ModelFx.pose().up(-1.5f * k).roll(i == 0 ? 120 : -120).right(aside * 1.25f), ModelFx.Ease.IN);
            }
            showOver(sl, of, moment, above);
        }
        for (int i = 0; i < 2; i++) {                                                            // the thread between them
            boolean parts = i == lost || i + 1 == lost;
            if (parts && cutAt == 0) continue;
            showOver(sl, of, MOMENT_LINK.scale(0.42f * k, 0.6f * k, 0.6f * k).delay(6).lifetime(parts ? cutAt - 6 : ticks - 6).fade(3, parts ? 0 : 8).during(0, 0, ModelFx.pose().right((0.5f - i) * MOMENT_GAP * k)), above);
        }
        if (cutAt == 0) return;
        float aside = (1 - lost) * MOMENT_GAP * k;
        showOver(sl, of, MOMENT_BLADE.scale(1.1f * k).delay(cutAt - 3).lifetime(13).fade(0, 8).during(0, 0, ModelFx.pose().right(aside).forward(0.18f).up(1.3f * k).roll(-24)).key(0, ModelFx.pose().scale(1f))
                .key(4, ModelFx.pose().up(0), ModelFx.Ease.IN).key(13, ModelFx.pose().up(-0.25f * k).scale(1.2f), ModelFx.Ease.OUT), above);
    }

    // =========================
    // Key 7: senescence
    // =========================

    /** It grows old for so long. */
    static void oldAge(ServerLevel sl, LivingEntity caster, LivingEntity target, int ticks) {
        if (ticks <= 0) {
            oldAgeEnds(sl, target);
            return;
        }
        String key = "sl_old_age";
        float w = wide(target);
        ParticleShapes.slashBetween(sl, YEARS_LINE, chest(caster), chest(target));
        ParticleShapes.clearModels(sl, target, key);
        show(sl, key + target.getUUID(), target, 20, ticks, t -> {
            float old = (float) t / ticks;
            if (t % FIELD_DRAWN == 0) {
                int left = Math.min(FIELD_DRAWN, ticks - t);
                ModelFx webs = onSkin(target, COBWEBS, CRUST_BEAST).lifetime(left + 3).fade(t == 0 ? 10 : 0, 0).tag(key);
                if (upright(target)) webs = webs.key(0, ModelFx.pose().frame(3 * old)).key(left, ModelFx.pose().frame(3f * (t + left) / ticks));
                else webs = webs.key(0, ModelFx.pose().frame(Math.min(3, (int) (old * 4))));      // (the pictures of a beast's crust do not glide)
                wear(sl, target, webs);
                float size = Math.min(12, 2.6f * w);
                ModelFx face = DIAL.scale(size).lifetime(left + 8).fade(8, 8).tag(key);
                ParticleShapes.modelOn(sl, face, target, new Vec3(0, 0.05, 0), 0, 0, 0);
                ParticleShapes.modelOn(sl, HAND_LONG.scale(size, Math.min(3, size), size).lifetime(left + 8).fade(8, 8).tag(key).key(0, ModelFx.pose().yaw(t * 24f)).key(left + 8, ModelFx.pose().yaw((t + left + 8) * 24f)), target, new Vec3(0, 0.08, 0), 0, 0, 0);
                ParticleShapes.modelOn(sl, HAND_SHORT.scale(size, Math.min(3, size), size).lifetime(left + 8).fade(8, 8).tag(key).key(0, ModelFx.pose().yaw(t * 2f)).key(left + 8, ModelFx.pose().yaw((t + left + 8) * 2f)), target, new Vec3(0, 0.12, 0), 0, 0, 0);
            }
            ParticleShapes.burst(sl, FLAKE, chest(target), 2 + (int) (old * 5), 0.02, 0.07);
            ParticleShapes.spawn(sl, DUST_PUFF, chest(target).add(SpellFx.jitter(0.4 * w)), new Vec3(0, -0.02, 0));
            sound(sl, target.position(), "water_drop", 0.8f, 1.2f - 0.6f * old);                  // each second a little lower
            if (t % 60 == 40) sound(sl, target.position(), "bed_creak", 0.6f, 0.9f - 0.3f * old);
        });
        sound(sl, target.position(), "old_age", 1.8f, 1f);
    }

    /** It is over before it died of it (or it came to life again): the years fall off. */
    static void oldAgeEnds(ServerLevel sl, LivingEntity target) {
        if (!stop("sl_old_age" + target.getUUID())) return;
        ParticleShapes.clearModels(sl, target, "sl_old_age");
        if (here(sl, target)) ParticleShapes.burst(sl, FLAKE, chest(target), 14, 0.03, 0.12);
    }

    /** It has died of old age: dust. */
    static void turnsToDust(ServerLevel sl, LivingEntity target) {
        stop("sl_old_age" + target.getUUID());
        ParticleShapes.clearModels(sl, target, "sl_old_age");
        Vec3 feet = target.position();
        float w = target.getBbWidth(), h = target.getBbHeight();
        HiddenBody.hide(target, 3);
        Later.run(sl, 1, () -> corpseGone(sl, target));
        ModelFx husk = upright(target) ? HUSK.scale(0.9375f * tall(target)) : HUSK.scale(w * 1.15f, h * 0.55f, w * 1.6f);
        ParticleShapes.model(sl, husk.color(0xFFD8D0BE).lifetime(40).fade(0, 14).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(0.3f)).key(30, ModelFx.pose().frame(4).up(-0.1f), ModelFx.Ease.IN), feet, target.yBodyRot, 0, 0);
        ParticleShapes.model(sl, DUST_HEAP.scale(1.25f * wide(target)).delay(14).lifetime(130).fade(8, 50).key(0, ModelFx.pose().scale(0.3f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet, anyYaw(sl), 0, 0);
        Later.times(sl, 6, 4, 6, i -> {                                                           // from the head down
            Vec3 at = feet.add(0, h * (0.95 - 0.16 * i), 0);
            ParticleShapes.burst(sl, FLAKE, at, 5, 0.02, 0.09);
            ParticleShapes.spawn(sl, DUST_PUFF, at.add(SpellFx.jitter(w * 0.4)), WIND);
        });
        ParticleShapes.model(sl, DRIFT.scale(1.3f * tall(target)).delay(22).lifetime(50).fade(8, 26).key(0, ModelFx.pose().forward(0)).key(50, ModelFx.pose().forward(3).up(0.8f)), feet.add(0, 0.6, 0), WIND_YAW, 0, 0);
        if (rarely(sl, "dust" + BlockPos.containing(feet), 4)) sound(sl, feet, "old_age", 1.2f, 0.75f);
        sound(sl, feet, "rot", 0.8f, 0.8f);
    }

    /** The Years Fall opens here for so long. */
    static void yearsFall(ServerLevel sl, LivingEntity caster, Vec3 at, double radius, int ticks) {
        String key = fieldKey(caster, "years");
        fieldEnds(sl, caster, "years");
        Vec3 ground = Spells.groundAt(caster, sl, at.add(0, 0.3, 0));
        float yaw = caster.getYRot();
        ModelFx rim = DECLINE_RIM.color(0xFFE9E0C8);
        edge(sl, caster, ground, radius, rim.lifetime(OPENS + 20).fade(3, FIELD_OVER).tag(key), 0.9f, 0, 1, true, 256);
        show(sl, key, null, 2, ticks, t -> {
            if (t == OPENS) edge(sl, caster, ground, radius, rim.lifetime(Math.max(20, Math.min(ticks, FIELD_DRAWN) - OPENS + FIELD_OVER)).fade(FIELD_OVER, FIELD_OVER).tag(key), 0.9f, 0, 1, false, 200);
            if (t % FIELD_DRAWN != 0) return;
            clock(sl, ground, 13, t, ticks, key, yaw, now -> now * 18f, false);                    // once round in a second
            if (t > 0) edge(sl, caster, ground, radius, drawn(rim, t, ticks, key), 0.9f, 0, 1, false, 200);
        });
        sound(sl, ground, "time_shift", 2.4f, 0.6f);
        sound(sl, ground, "old_age", 2.2f, 0.7f);
    }

    /** How far over the ground the sun and the moon of a year pass, and how large they are. */
    private static final float SUN_PATH = 26, SUN_SIZE = 7;
    /** What lies in the air in each quarter of the years: blossom, leaf, dead leaf, snow. */
    private static final int[] SEASONS = {0xFFE7C9CF, 0xFF8FA63C, 0xFFB4683A, 0xFFF2F6F8};

    /** One year has passed (called every second). */
    static void yearPasses(ServerLevel sl, Vec3 at, double radius, int year) {
        ModelFx sun = OLD_SUN.scale(SUN_SIZE).pivot(8, 8 - 16 * SUN_PATH / SUN_SIZE, 8), moon = MOON.scale(SUN_SIZE * 0.8f).pivot(8, 8 - 16 * SUN_PATH / (SUN_SIZE * 0.8f), 8);
        ParticleShapes.model(sl, sun.lifetime(11).fade(2, 2).key(0, ModelFx.pose().roll(-86)).key(11, ModelFx.pose().roll(86)), at, 90, 0, 0);
        ParticleShapes.model(sl, moon.delay(10).lifetime(10).fade(2, 2).key(0, ModelFx.pose().roll(-86)).key(10, ModelFx.pose().roll(86)), at, 90, 0, 0);
        for (int i = 0; i < SEASONS.length; i++) {
            int color = SEASONS[i];
            Later.run(sl, i * 5, () -> inTheAir(sl, at, radius, FLAKE.color(color).endColor(color & 0xFFFFFF).size(0.09f).lifetime(16, 8), 5, WIND));
        }
        RandomSource random = sl.getRandom();
        Vec3 spot = at.add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(2 + random.nextDouble() * 9)).add(0, 1 + random.nextDouble() * 2, 0);
        ParticleShapes.model(sl, DRIFT.scale(1.5f).lifetime(30).fade(8, 12).key(0, ModelFx.pose().forward(-2)).key(30, ModelFx.pose().forward(3)), spot, WIND_YAW, 0, 0);
        everywhere(sl, at, radius + 8, "water_drop", 0.8f, year % 2 == 0 ? 0.8f : 0.95f);          // tick, tock
        if (year % 5 == 0) everywhere(sl, at, radius + 8, "bed_creak", 0.6f, 0.6f);
    }

    /** This is too old to work any more. */
    static void obsolete(ServerLevel sl, LivingEntity caster, Vec3 at, float size) {
        float k = Mth.clamp(size, 0.7f, 5f);
        ParticleShapes.slashBetween(sl, YEARS_LINE.width(0.14f), chest(caster), at);
        // it turns, jams, cracks, and is a heap of rust
        ParticleShapes.model(sl, OLD_GEAR.scale(1.3f * k).lifetime(70).fade(3, 22).key(0, ModelFx.pose().frame(0).scale(0.4f).roll(0)).key(8, ModelFx.pose().scale(1f).roll(290)).key(13, ModelFx.pose().roll(342), ModelFx.Ease.OUT).key(16, ModelFx.pose().roll(334))
                .key(19, ModelFx.pose().roll(360).frame(1), ModelFx.Ease.OUT).key(24, ModelFx.pose().frame(1.02f)).key(37, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BOUNCE), at, Spells.yawOf(caster.position().subtract(at)), 0, 0);
        Later.run(sl, 13, () -> ParticleShapes.burst(sl, RUST_FLAKE, at, 10, 0.03 * k, 0.12 * k));
        Later.run(sl, 24, () -> {
            ParticleShapes.model(sl, ROT_BURST.scale(1.6f * k).lifetime(20).fade(0, 12).key(0, ModelFx.pose().scale(0.3f)).key(20, ModelFx.pose().scale(1.2f).up(-0.4f), ModelFx.Ease.OUT), at, Spells.yawOf(caster.position().subtract(at)), 0, 0);
            ParticleShapes.burst(sl, RUST_FLAKE, at, 18, 0.05 * k, 0.2 * k);
            ParticleShapes.burst(sl, DUST_PUFF, at, 6, 0.02, 0.08 * k);
        });
        sound(sl, at, "obsolete", 1.7f, Mth.clamp(1.15f - 0.08f * k, 0.75f, 1.15f));
    }

    // =========================
    // Sequence 0: the Arrow
    // =========================

    private static final int ARROW_LANDS = 12;
    private static final float ARROW_SIZE = 2.2f;

    /** The Arrow opens here for so long. */
    static void arrow(ServerLevel sl, LivingEntity caster, Vec3 at, double radius, int ticks) {
        String key = fieldKey(caster, "arrow");
        fieldEnds(sl, caster, "arrow");
        Vec3 aside = at.distanceToSqr(caster.position()) < 9 ? at.add(Spells.flatLook(caster).scale(4)) : at, ground = Spells.groundAt(caster, sl, aside.add(0, 0.5, 0));     // not on the caster's own head
        float yaw = caster.getYRot();
        show(sl, key, null, 2, ticks, t -> {
            if (t % FIELD_DRAWN == 0) {
                ModelFx shaft = THE_ARROW.scale(ARROW_SIZE).tag(key).lifetime(Math.min(FIELD_DRAWN, ticks - t) + FIELD_OVER).fade(0, t + FIELD_DRAWN >= ticks ? FIELD_OVER : 0).during(0, 0, ModelFx.pose().roll(8));
                if (t == 0) shaft = shaft.key(0, ModelFx.pose().up(34)).key(ARROW_LANDS, ModelFx.pose().up(-0.7f), ModelFx.Ease.IN).during(ARROW_LANDS, ARROW_LANDS + 3, ModelFx.pose().roll(11)).during(ARROW_LANDS + 3, ARROW_LANDS + 7, ModelFx.pose().roll(7)).during(ARROW_LANDS + 7, ARROW_LANDS + 10, ModelFx.pose().roll(8));
                else shaft = shaft.during(0, 0, ModelFx.pose().up(-0.7f));
                ParticleShapes.model(sl, shaft, ground, yaw, 0, 0);
            }
            if (t < ARROW_LANDS) return;
            int since = t - ARROW_LANDS;
            if (since % FIELD_DRAWN == 0) clock(sl, ground, 12, since, ticks - ARROW_LANDS, key, yaw, now -> now * 1.5f, false);
            if (since == 0) edge(sl, caster, at, radius, RIM_WATER.lifetime(OPENS + 20).fade(3, FIELD_OVER).tag(key), 1.2f, 0, 1, true, 256);
            else if (since == OPENS) edge(sl, caster, at, radius, RIM_WATER.lifetime(FIELD_DRAWN - OPENS + FIELD_OVER).fade(FIELD_OVER, FIELD_OVER).tag(key), 1.2f, 0, 1, false, 200);
            else if (since % FIELD_DRAWN == 0) edge(sl, caster, at, radius, drawn(RIM_WATER, since, ticks - ARROW_LANDS, key), 1.2f, 0, 1, false, 200);
            if (since % 20 == 0) goesOneWay(sl, caster, at, radius, since / 20, key);
        });
        Later.run(sl, ARROW_LANDS, () -> {
            SpellFx.shockRing(sl, ground, 7, 0xD0BFD8DC, 16, 0);
            ParticleShapes.ring(sl, TIME_DROP, ground.add(0, 0.3, 0), 0.8, 26, 0.3);
            ParticleShapes.ring(sl, DUST_PUFF, ground.add(0, 0.2, 0), 0.6, 14, 0.2);
        });
        everywhere(sl, at, radius + 16, "arrow", 1.6f, 1f);
    }

    /** Along its edge, and near everyone in it, arrows slide past: all the same way round, for ever. */
    private static void goesOneWay(ServerLevel sl, LivingEntity caster, Vec3 middle, double radius, int second, String key) {
        for (int i = 0; i < 7; i++) {
            float around = (i + (second % 2) * 0.5f) * 360f / 7 + second * 11;
            Vec3 spot = Spells.groundNear(caster, sl, middle.add(Vec3.directionFromRotation(0, around).scale(radius - 2)), 8);
            if (spot != null) ParticleShapes.model(sl, slides(ARROW_MARK.scale(2.6f), key, 7), spot.add(0, 0.15, 0), around + 90, 0, 0);
        }
        for (ServerPlayer viewer : sl.players()) {
            Vec3 out = flat(viewer.position().subtract(middle));
            if (out == null || viewer.distanceToSqr(middle) > radius * radius) continue;
            float around = Spells.yawOf(out) + between(sl.getRandom(), -14, 14);
            double far = Math.max(4, viewer.position().subtract(middle).multiply(1, 0, 1).length() + between(sl.getRandom(), -5, 5));
            Vec3 spot = Spells.groundNear(viewer, sl, middle.add(Vec3.directionFromRotation(0, around).scale(far)).with(net.minecraft.core.Direction.Axis.Y, viewer.getY()), 3);
            if (spot != null) ParticleShapes.modelFor(viewer, slides(ARROW_MARK.scale(1.3f), key, 4), spot.add(0, 0.12, 0), around + 90, 0, 0);
        }
    }

    private static ModelFx slides(ModelFx mark, String key, float far) {
        return mark.lifetime(44).fade(10, 14).tag(key).key(0, ModelFx.pose().forward(-far / 2)).key(44, ModelFx.pose().forward(far / 2));
    }

    /** Something would have been undone, and is not. */
    static void arrowForbids(ServerLevel sl, LivingEntity target) {
        if (!rarely(sl, "arrow" + target.getUUID(), 16)) return;
        // it tries to turn round, and is snapped back
        showOver(sl, target, THE_ARROW.pivot(8, 40, 8).scale(0.3f * signSize(target)).lifetime(30).fade(2, 8).during(0, 0, ModelFx.pose().roll(90)).key(0, ModelFx.pose().scale(0.5f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                .key(12, ModelFx.pose().roll(20), ModelFx.Ease.OUT).key(16, ModelFx.pose().roll(90), ModelFx.Ease.IN).key(19, ModelFx.pose().roll(102)).key(22, ModelFx.pose().roll(90)), 0.6);
        Later.run(sl, 16, () -> {
            if (here(sl, target)) ParticleShapes.burst(sl, TIME_DROP, target.position().add(over(target, 0.6)), 7, 0.04, 0.16);
        });
        sound(sl, target.position(), "time_cut", 0.5f, 0.6f);
    }

    // =========================
    // Sequence 0: Equilibrium
    // =========================

    /** Equilibrium opens here for so long. */
    static void equilibrium(ServerLevel sl, LivingEntity caster, Vec3 at, double radius, int ticks) {
        String key = fieldKey(caster, "equilibrium");
        fieldEnds(sl, caster, "equilibrium");
        Vec3 ground = Spells.groundAt(caster, sl, at.add(0, 0.3, 0));
        ModelFx scales = LEVEL.scale(2.4f).lifetime(ticks + 24).fade(10, 16).tag(key).key(0, ModelFx.pose().frame(0).up(-0.8f)).key(12, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        float[] swings = {0.7f, 0.25f, 1.15f, 0.7f, 1.05f, 0.92f, 1f};                              // it swings, less and less, until it is level
        for (int i = 0; i < swings.length; i++) scales = scales.key(12 + Math.max(i + 1, (ticks - 12) * (i + 1) / swings.length), ModelFx.pose().frame(swings[i]), ModelFx.Ease.IN_OUT);
        ParticleShapes.model(sl, scales, ground.add(0, 3.2, 0), caster.getYRot(), 0, 0);
        show(sl, key, null, 10, ticks, t -> {
            float even = (float) t / ticks;
            if (t % 40 == 0) edge(sl, caster, ground, radius, RIM_WATER.color(even < 0.4f ? 0xFFFFC890 : even < 0.8f ? 0xFFF2DCC0 : 0xFFE6ECEA).lifetime(56).fade(t == 0 ? 4 : 14, 14).tag(key), 0.8f, 0, 1, t == 0, 200);
            inTheAir(sl, ground, radius, EMBER, Math.max(1, Math.round(5 * (1 - even))), new Vec3(0, 0.01, 0));
        });
        Later.run(sl, ticks, () -> SpellFx.shockRing(sl, ground, 8, 0xB0E9E0C8, 22, 0));
        everywhere(sl, ground, radius + 12, "equilibrium", 1.5f, 1f);
    }

    /** Warmth goes from the full to the empty. */
    static void warmthFlows(ServerLevel sl, LivingEntity from, LivingEntity to) {
        if (from == to || !here(sl, from) || !here(sl, to)) return;
        travels(sl, WARMTH.scale(0.55f).spin(6f).during(0, 0, ModelFx.pose().pitch(90)), from, to, 9 + (int) Math.min(14, from.distanceTo(to) / 3), 0.9f);
        ParticleShapes.burst(sl, EMBER, chest(from), 3, 0.02, 0.07);
    }

    // =========================
    // Sequence 0: One Virus
    // =========================

    /** The caster leaves this body behind (growsOutOf shows where they come out). */
    static void oneVirus(ServerLevel sl, LivingEntity caster) {
        Vec3 feet = caster.position(), middle = chest(caster);
        float k = tall(caster);
        ParticleShapes.model(sl, HUSK.scale(0.9375f * k).lifetime(90).fade(0, 30).key(0, ModelFx.pose().frame(0)).key(10, ModelFx.pose().frame(0.4f)).key(34, ModelFx.pose().frame(4), ModelFx.Ease.IN), feet, caster.yBodyRot, 0, 0);
        // all that they are goes into one, and it grows too small to see
        ParticleShapes.sphere(sl, GERM, middle, 1.4 * k, 26);
        ParticleShapes.model(sl, ONE_VIRUS.scale(1.1f * k).lifetime(34).fade(2, 0).key(0, ModelFx.pose().scale(0.2f).up(0)).key(8, ModelFx.pose().scale(1f).up(0.5f), ModelFx.Ease.OUT_BACK).key(16, ModelFx.pose().scale(0.95f).up(0.75f))
                .key(34, ModelFx.pose().scale(0.02f).up(1.1f), ModelFx.Ease.IN).during(0, 34, ModelFx.pose().yaw(300), ModelFx.Ease.IN), middle, caster.getYRot(), 0, 0);
        puff(sl, CLOUD, middle, 1.8f * k, 0.5f, 28);
        Later.run(sl, 33, () -> ParticleShapes.burst(sl, GERM, middle.add(0, 1.1, 0), 5, 0.01, 0.05));
        sound(sl, feet, "one_virus", 1.6f, 1f);
        sound(sl, feet, "dissolve", 1f, 1.1f);
    }

    // =========================
    // Sequence 0: Ragnarok
    // =========================

    /** One drawing of its sky lasts so long before the next lies over it; how long it takes to come up. */
    private static final int SKY_DRAWN = 200, SKY_COMES = 50;
    /** Degrees a tick that the sky turns; how high it is for its width; how many ticks into its sound everything falls. */
    private static final float SKY_TURNS = 0.06f, SKY_HIGH = 0.78f;
    private static final int LAST_HORN_FALLS = 25;

    private static String skyKey(Vec3 at) {
        return "sl_ragnarok_" + BlockPos.containing(at).toShortString();
    }

    /** The horn, and the bruised sky over this circle for so long. */
    static void ragnarok(ServerLevel sl, LivingEntity caster, Vec3 at, double radius, int ticks) {
        String key = skyKey(at);
        float wide = (float) radius * 2;
        LAST_HORNS.remove(BlockPos.containing(at));
        show(sl, key, null, SKY_DRAWN, ticks, t -> {
            int left = Math.min(SKY_DRAWN, ticks - t), over = 14;
            boolean first = t == 0;
            ModelFx.Pose from = ModelFx.pose().yaw(t * SKY_TURNS), to = ModelFx.pose().yaw((t + left + over) * SKY_TURNS);
            ModelFx sky = SKY.scale(wide, wide * SKY_HIGH, wide).lifetime(left + over).fade(first ? SKY_COMES : over, 0).tag(key).key(0, from).key(left + over, to);
            ParticleShapes.model(sl, sky, at.add(0, -4, 0), 0, 0, 0);
            float disc = wide * 0.18f;
            ParticleShapes.model(sl, ECLIPSE.scale(disc).lifetime(left + over).fade(first ? SKY_COMES : 0, 0).tag(key).key(0, from).key(left + over, to), at.add(0, radius * SKY_HIGH * 0.85, 0), 0, 0, 0);
            edge(sl, caster, at, radius * 0.93, RIM_SKY.lifetime(left + over).fade(first ? SKY_COMES : over, over).tag(key), 2.6f, 0, 1, false, 256);
        });
        blowsHorn(sl, at, caster.getYRot(), 118, key);
        Later.times(sl, 4, 14, 7, i -> SpellFx.shockRing(sl, at, 7.5, 0xA05C3A62, 24, 0));
        everywhere(sl, at, radius + 64, "horn", 2.5f, 1f);
    }

    /** The great horn over the middle of it, blown for so long. */
    private static void blowsHorn(ServerLevel sl, Vec3 at, float yaw, int ticks, String key) {
        ModelFx horn = GREAT_HORN.scale(3.4f).lifetime(ticks).fade(10, 18).tag(key).key(0, ModelFx.pose().scale(0.6f).up(-1.5f)).key(14, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK);
        for (int i = 14 + 4, n = 0; i < ticks - 12; i += 4, n++) horn = horn.key(i, ModelFx.pose().scale(n % 2 == 0 ? 1.03f : 1f));      // it shakes with its own voice
        ParticleShapes.model(sl, horn, at.add(0, 7.2, 0), yaw, -14, 0);
    }

    /** Every second, with how many are left. */
    static void ragnarokCounts(ServerLevel sl, Vec3 at, double radius, int secondsLeft) {
        if (secondsLeft < 0) return;
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(at) < (radius + 24) * (radius + 24)) counts(viewer, at, secondsLeft);
        }
        inTheAir(sl, at, radius, ASH, secondsLeft <= 10 ? 14 : 7, new Vec3(0.02, -0.03, 0.01));
        if (secondsLeft == 1) {                                                                   // the last horn, so that its end falls together with everything else
            LAST_HORNS.put(BlockPos.containing(at), sl.getGameTime());
            Later.run(sl, 0, () -> everywhere(sl, at, radius + 64, "ragnarok_end", 2.5f, 1f));
            blowsHorn(sl, at, anyYaw(sl), 40, skyKey(at));
        } else if (secondsLeft == 30) everywhere(sl, at, radius + 64, "horn", 1.2f, 0.8f);
        else if (secondsLeft <= 10) everywhere(sl, at, radius + 8, "heartbeat", 1.2f, 0.6f + 0.04f * (10 - secondsLeft));
        if (secondsLeft % 10 == 0 && secondsLeft > 0) everywhere(sl, at, radius + 8, "water_drop", 1.2f, 0.5f);
    }

    /** The ash that falls in it, 'each' flakes round everyone inside: for a Ragnarok that has no sky of its own to count in. */
    static void ashFalls(ServerLevel sl, Vec3 at, double radius, int each) {
        inTheAir(sl, at, radius, ASH, each, new Vec3(0.02, -0.03, 0.01));
    }

    /** The number stands in the sky before this player, and small at the top of the screen, for those under a roof. */
    private static void counts(ServerPlayer viewer, Vec3 at, int left) {
        String digits = Integer.toString(left);
        Vec3 way = at.subtract(viewer.position()).multiply(1, 0, 1), look = way.length() < 12 ? Spells.flatLook(viewer) : way.normalize();
        Vec3 middle = viewer.getEyePosition().add(look.scale(38)).add(0, left <= 10 ? 15 : 18, 0);
        float size = left <= 10 ? 11 : 7.5f;
        int small = left <= 10 ? 27 : 15, high = small * 4 / 3;
        for (int i = 0; i < 2; i++) {
            if (i >= digits.length()) {
                if (left == 9) ScreenImages.hide(viewer, SCREEN + i);
                continue;
            }
            int digit = digits.charAt(i) - '0';
            float place = i - (digits.length() - 1) / 2f;
            ParticleShapes.modelFor(viewer, NUMBER.scale(size).lifetime(20).fade(0, 3).during(0, 0, ModelFx.pose().frame(digit).right(-place * size * 0.76f)).key(0, ModelFx.pose().scale(1.25f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT),
                    middle, Spells.yawOf(look.scale(-1)), 0, 0);
            ScreenImages.show(viewer, SCREEN + i, CircleOfInevitability.MOD_ID + ":textures/model_fx/second_law/highest/number_" + digit + ".png", ScreenAnchor.TOP, Math.round(place * small), 34, small, high, 26);
        }
    }

    /** The sky as it was a moment ago, going. */
    private static void skyGoes(ServerLevel sl, Vec3 at, double radius, int ticks, int color) {
        String key = skyKey(at);
        stop(key);
        float wide = (float) radius * 2;
        ParticleShapes.model(sl, SKY.scale(wide * 0.995f, wide * SKY_HIGH, wide * 0.995f).color(color).lifetime(ticks).fade(0, ticks - 2).key(0, ModelFx.pose().yaw(0)).key(ticks, ModelFx.pose().yaw(12)), at.add(0, -4, 0), 0, 0, 0);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, at, key));
        for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(at) < (radius + 64) * (radius + 64)) ScreenImages.hide(viewer, SCREEN + "*");
    }

    /** The last horn: the end of everything in it. */
    static void ragnarokEnds(ServerLevel sl, Vec3 at, double radius) {
        Long horn = LAST_HORNS.remove(BlockPos.containing(at));
        long now = sl.getGameTime();
        boolean sounds = horn != null && now - horn <= LAST_HORN_FALLS + 15;
        if (!sounds) everywhere(sl, at, radius + 64, "ragnarok_end", 2.5f, 1f);
        int falls = sounds ? (int) Mth.clamp(LAST_HORN_FALLS - (now - horn), 0, 6) : 6;
        skyGoes(sl, at, radius, 46, 0xFFFFFFFF);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 7; i++) shards(sl, at.add(Vec3.directionFromRotation(0, i * 137f).scale(radius * 0.8 * Math.sqrt(i / 7.0))), 7 + random.nextFloat() * 4, falls);
        int seen = 0;
        for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(at) < radius * radius && seen++ < 8) shards(sl, viewer.position().add(Spells.flatLook(viewer).scale(10)), 6, falls);
        Later.run(sl, falls + 8, () -> {
            for (int i = 0; i < 24; i++) {                                                        // the dust of it runs out over the land
                Vec3 out = Vec3.directionFromRotation(0, i * 15);
                ParticleShapes.model(sl, DECLINE_RIM.color(0xFF6A5A72).scale(1.8f, 1.8f, 1.8f).lifetime(44).fade(3, 22).during(0, 0, ModelFx.pose().frame(i % 2)).key(0, ModelFx.pose().forward(0).scale(0.2f)).key(44, ModelFx.pose().forward((float) radius * 0.9f).scale(2f), ModelFx.Ease.OUT),
                        at, Spells.yawOf(out), 0, 0);
            }
            inTheAir(sl, at, radius, ASH, 40, new Vec3(0, -0.04, 0));
            inTheAir(sl, at, radius, DUST_PUFF.color(0xA06A5A72).size(0.6f).endSize(1.6f), 10, Vec3.ZERO);
        });
        Later.times(sl, falls + 24, 20, 5, i -> inTheAir(sl, at, radius, ASH, 16 - 3 * i, new Vec3(0, -0.03, 0)));
    }

    /** A piece of the sky, three of its own sizes wide, breaks and comes down here. */
    private static void shards(ServerLevel sl, Vec3 ground, float size, int falls) {
        ParticleShapes.model(sl, CRACKED_SKY.scale(size).lifetime(falls + 36).fade(3, 12).key(0, ModelFx.pose().frame(0)).key(Math.max(2, falls), ModelFx.pose().frame(1), ModelFx.Ease.OUT)
                .key(falls + 36, ModelFx.pose().frame(2).up(-12f), ModelFx.Ease.IN), ground.add(0, 32, 0), anyYaw(sl), 0, 0);
    }

    /** It was stopped before the end. */
    static void ragnarokStopped(ServerLevel sl, Vec3 at, double radius) {
        LAST_HORNS.remove(BlockPos.containing(at));
        skyGoes(sl, at, radius, 60, 0xFFB8B0C4);                                                  // it pales, and there is the old sky
        ParticleShapes.model(sl, GREAT_HORN.scale(3.4f).color(0xFF9A948C).lifetime(34).fade(3, 12).key(0, ModelFx.pose().roll(0)).key(8, ModelFx.pose().roll(-8)).key(34, ModelFx.pose().roll(70).up(-6.5f), ModelFx.Ease.IN), at.add(0, 7.2, 0), 0, -14, 0);
        Later.run(sl, 33, () -> {
            ParticleShapes.burst(sl, FLAKE, at.add(0, 0.8, 0), 24, 0.05, 0.25);
            ParticleShapes.ring(sl, DUST_PUFF, at.add(0, 0.2, 0), 0.8, 16, 0.14);
            sound(sl, at, "collapse", 1.2f, 1.2f);
        });
        everywhere(sl, at, radius + 64, "hollow", 2f, 0.6f);
        everywhere(sl, at, radius + 64, "cured", 1.6f, 0.7f);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
    public static final class Clears {
        private Clears() {}

        @SubscribeEvent
        public static void onSecondLawFxHighestStopping(ServerStoppingEvent event) {
            SHOWN.clear();
            LATELY.clear();
            RAISED.clear();
            GATHERED.clear();
            LAST_HORNS.clear();
        }
    }
}
