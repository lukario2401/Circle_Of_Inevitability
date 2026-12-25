package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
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

/**
 * Looks and sounds of the systems and keys 1 to 4 of the Chaos Primogenitor Pathway. The abilities only call these. Chestnut, eggshell,
 * spring light, ink black with a green edge, old red. The motifs: what grows out of the ground, thread, glass, stone, and a light in it all.
 * Unsettling, never gory: a wound is a crack in glass, blood is thread, a child comes out of a fruit. The models are drawn by
 * tools/model_gen/chaos_primogenitor; /chaosprimogenitorfx shows every look (PrimogenitorFxPreview).
 *
 * Shared pieces for the other two Fx classes:
 *   claws(sl, ground, out, size, ticks, delay)     a bunch of roots breaks out of the ground, bends over and sinks back; clawRing: a circle of them
 *   thread(sl, from, to, rgb, width, ticks)        a twisted thread draws itself from here to there (BLOOD: blood; LIGHT: life)
 *   streak, drawn                                  a comet of light flies somewhere; life that flies into somebody (never into their own eyes)
 *   birthLight(sl, at, size, ticks, delay)         the light of what is being born: a star in a round of rays
 *   fruit(sl, at, yaw, size, shakes, stays)        the fruit in its nest of roots shakes, opens, its light stands in it, it withers
 *   burning(sl, one, FLAME_BLACK, tag, ticks)      a flame round a body: FLAME_BLACK, FLAME_LIFE
 *   blossom(sl, at, kind, size, ticks, delay)      a flower springs up, stands there, withers
 *   leaves, petals, feathery                       a handful of them in the air
 *   floor(sl, spot)                                the ground nearest to a spot: for what grows over uneven land
 *   keep(sl, one, tag, ticks, piece, height, look) what a body wears for a long time, in pieces that never blink; letGo: it ends now
 *   rounds(model, last, round, ticks)              a step, a flame: its frames over and over
 *   fitted, inView, worn, showOn, facing           made to somebody's measure; before their own eyes; on a body; to whoever looks
 *   play                                           a sound of the Pathway by its name (silent until it exists)
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFx {

    /** Wheel icons: textures/gui/ability_menus/chaos_primogenitor. Small pictures: textures/gui/chaos_primogenitor. */
    static final String WHEEL = "ability_menus/chaos_primogenitor/", SMALL = "chaos_primogenitor/";

    // =========================
    // Colors (0xRRGGBB: tint gives them their alpha)
    // =========================
    /** Chestnut (the Pathway's colour), eggshell, the light of what is being born, black flame and curses, blood. */
    static final int CHESTNUT = 0xA5673F, EGGSHELL = 0xF1E6CF, LIGHT = 0xD9EE7A, INK = 0x12180F, BLOOD = 0x8E1B2B;
    /** The green edge of the ink, dust, dark smoke, souls, steel, a pale rose. */
    static final int EDGE = 0x5FA02E, DUST = 0x8F7A5E, SMOKE = 0x2A2622, SOUL = 0xD6E8DC, STEEL = 0xDDE4E8, ROSE = 0xF2C0BC;

    // =========================
    // Particles (tools/model_gen/chaos_primogenitor/particles.py)
    // =========================
    static final ParticleFx LEAF = fx("leaf_0", "leaf_1", "leaf_2").fadeOut().size(0.1f).endSize(0.085f).sizeRandom(0.45f).lifetime(28, 18).gravity(0.09f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx IVY = fx("leaf_3", "leaf_1").fadeOut().size(0.1f).endSize(0.085f).sizeRandom(0.4f).lifetime(28, 18).gravity(0.09f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx DEAD_LEAF = fx("leaf_dead_0", "leaf_dead_1").fadeOut().size(0.1f).endSize(0.08f).sizeRandom(0.45f).lifetime(30, 20).gravity(0.11f).friction(0.9f).spin(8f).randomRotation();
    /** Petals: tint them. */
    static final ParticleFx PETAL = fx("petal_0", "petal_1").fadeOut().size(0.085f).endSize(0.075f).sizeRandom(0.4f).lifetime(32, 20).gravity(0.06f).friction(0.9f).spin(8f).randomRotation();
    static final ParticleFx FLUFF = fx("fluff").fadeOut().size(0.1f).endSize(0.09f).sizeRandom(0.35f).lifetime(44, 26).gravity(-0.012f).friction(0.92f).spin(2f);
    static final ParticleFx THORN = fx("thorn").size(0.085f).endSize(0.07f).sizeRandom(0.4f).lifetime(16, 10).gravity(0.6f).friction(0.94f).spin(24f).randomRotation().collide();
    static final ParticleFx TWIG = fx("twig").size(0.1f).endSize(0.085f).sizeRandom(0.5f).lifetime(20, 12).gravity(0.55f).friction(0.94f).spin(20f).randomRotation().collide();
    static final ParticleFx STALK = fx("stalk_0", "stalk_1", "stalk_2").fadeOut().size(0.17f).endSize(0.15f).sizeRandom(0.4f).lifetime(22, 12).gravity(0.34f).friction(0.92f).spin(15f).randomRotation();
    static final ParticleFx SOIL = fx("soil_0", "soil_1").size(0.07f).endSize(0.055f).sizeRandom(0.6f).lifetime(18, 12).gravity(0.7f).friction(0.94f).spin(16f).randomRotation().collide();
    static final ParticleFx CHIP = fx("chip_0", "chip_1").size(0.09f).endSize(0.075f).sizeRandom(0.6f).lifetime(20, 14).gravity(0.7f).friction(0.94f).spin(18f).randomRotation().collide();
    static final ParticleFx SHELL = fx("shell_0", "shell_1").size(0.09f).endSize(0.075f).sizeRandom(0.5f).lifetime(24, 14).gravity(0.4f).friction(0.93f).spin(16f).randomRotation().collide();
    static final ParticleFx SHARD = fx("shard_0", "shard_1").size(0.1f).endSize(0.08f).sizeRandom(0.5f).lifetime(18, 12).gravity(0.6f).friction(0.94f).spin(22f).randomRotation().glow().collide();
    static final ParticleFx CLEAR = fx("clear").size(0.1f).endSize(0.08f).sizeRandom(0.5f).lifetime(16, 10).gravity(0.6f).friction(0.94f).spin(22f).randomRotation().collide();
    static final ParticleFx BEAD = fx("bead").size(0.05f).endSize(0.045f).sizeRandom(0.4f).lifetime(18, 10).gravity(0.6f).friction(0.95f).glow().collide();
    static final ParticleFx COIN = fx("coin").size(0.08f).sizeRandom(0.2f).lifetime(22, 10).gravity(0.6f).friction(0.94f).spin(20f).glow().collide();
    /** Bits of thread, drops, grains of mould: tint them. */
    static final ParticleFx STRAND = fx("thread_0", "thread_1").fadeOut().size(0.12f).endSize(0.1f).sizeRandom(0.4f).lifetime(20, 12).gravity(0.14f).friction(0.9f).spin(9f).randomRotation();
    static final ParticleFx DROP = fx("drop").size(0.07f).endSize(0.05f).sizeRandom(0.5f).lifetime(16, 10).gravity(0.6f).friction(0.95f).collide();
    static final ParticleFx SPORE = fx("spore").fadeOut().size(0.035f).endSize(0.05f).sizeRandom(0.6f).lifetime(24, 16).gravity(-0.03f).friction(0.9f);
    /** Dust, smoke, steam: tint it. */
    static final ParticleFx PUFF = fx("puff_0", "puff_1", "puff_2").size(0.2f).endSize(0.5f).sizeRandom(0.35f).lifetime(22, 14).gravity(-0.03f).friction(0.9f).spin(2f).randomRotation();
    /** Sparks and flashes of light: tint them. */
    static final ParticleFx MOTE = fx("mote").size(0.07f).endSize(0.02f).sizeRandom(0.6f).lifetime(20, 14).gravity(-0.03f).friction(0.92f).glow();
    static final ParticleFx GLINT = fx("glint").size(0.2f).endSize(0.06f).sizeRandom(0.4f).lifetime(7, 4).friction(0.8f).glow();
    static final ParticleFx LICK = fx("lick_0", "lick_1", "lick_2", "lick_3").fadeOut().size(0.24f).endSize(0.12f).sizeRandom(0.5f).lifetime(13, 9).gravity(-0.07f).friction(0.88f).glow();
    static final ParticleFx SUN = fx("sun_0", "sun_1", "sun_2", "sun_3").fadeOut().size(0.17f).endSize(0.07f).sizeRandom(0.5f).lifetime(13, 9).gravity(-0.07f).friction(0.88f).glow();
    static final ParticleFx WISP = fx("ink_0", "ink_1", "ink_2").fadeOut().size(0.2f).endSize(0.38f).sizeRandom(0.4f).lifetime(18, 12).gravity(-0.02f).friction(0.88f).spin(5f).randomRotation();
    static final ParticleFx GHOST = fx("soul_0", "soul_1").size(0.16f).endSize(0.24f).sizeRandom(0.35f).lifetime(26, 14).gravity(-0.035f).friction(0.92f).glow();
    static final ParticleFx LETTER = fx("letter_0", "letter_1", "letter_2").fadeOut().size(0.16f).endSize(0.12f).sizeRandom(0.3f).lifetime(20, 10).gravity(-0.01f).friction(0.9f).glow();

    private static ParticleFx fx(String... names) {
        String[] paths = new String[names.length];
        for (int i = 0; i < names.length; i++) paths[i] = "fx/chaos_primogenitor/" + names[i];
        return ParticleFx.of(paths);
    }

    // =========================
    // Lines: the picture runs along them. ROUND_: the same bent into a circle on the ground, what is below in the picture is outside
    // =========================
    static final SlashFx THREAD = line("line_thread").translucent(), RAY = line("line_light").taper(SlashFx.Taper.COMET), WIND = line("line_wind"), ROOTS = line("line_roots").translucent(), GARLAND = line("line_leaves").translucent();
    static final SlashFx MOWN = round("line_mow").translucent().taper(SlashFx.Taper.CRESCENT), GLASS_CUT = SlashFx.arc("fx/chaos_primogenitor/line_blood").core(0).translucent().radius(1.5f).arc(150f).width(0.8f).taper(SlashFx.Taper.CRESCENT).lifetime(9).sweep(3);
    static final SlashFx ROUND_THREAD = round("line_thread").translucent(), ROUND_SMOKE = round("line_smoke").translucent(), ROUND_WORD = round("line_word").translucent(), ROUND_LEAVES = round("line_leaves").translucent(), ROUND_LIGHT = round("line_wind");

    private static SlashFx line(String name) {
        return SlashFx.line("fx/chaos_primogenitor/" + name).core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(3);
    }

    private static SlashFx round(String name) {
        return SlashFx.arc("fx/chaos_primogenitor/" + name).flat().core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(3);
    }

    // =========================
    // Models (tools/model_gen/chaos_primogenitor: villainy.py, garden.py, spells.py, seeds.py, giving.py say what each one is)
    // =========================
    static final ModelFx CLAW = solid("claw").frames(3).smooth(), FRUIT = solid("fruit").frames(3).smooth(), FRUIT_OPEN = solid("fruit_open").frames(4).smooth(), RAYS = light("fruit_light"), HALO = light("mist");
    static final ModelFx FLAME_BLACK = lying("flame_black").frames(5).smooth(), FLAME_LIFE = lying("flame_life").frames(5).smooth(), RIBBON = lying("ribbon"), RIPPLE = middle("ripple").unshaded().seeThrough();
    static final ModelFx MANTLE = solid("mantle"), BUD = solid("bud").frames(2).smooth(), HUSKS = solid("husks").frames(3).smooth(), THORN_CROWN = solid("thorn_crown"), SEED = middle("seed"), SHELL_SKIN = solid("shell_skin").frames(3).smooth();
    static final ModelFx GHOSTLY = light("soul").pivot(8, 16, 8).frames(5).smooth(), BLOW = light("blow"), CRACKS = solid("cracks").seeThrough();
    private static final ModelFx VILLAIN = solid("villain").frames(4).smooth(), LONG_SHADOW = lying("long_shadow"), COWED = light("cowed_eyes").frames(3).smooth(), FIST = middle("fist"), GRIP = solid("grip").pivot(8, 4, 8);
    private static final ModelFx HAND = solid("hand").frames(4).smooth(), PALE_HAND = solid("hand_pale").frames(4).smooth(), PURSE = middle("purse"), GOLD = middle("coin"), COAT = solid("coat").frames(4).smooth(), COAT_TAIL = solid("coat_tail").pivot(8, 14, 8).frames(3).smooth();
    private static final ModelFx SHEARS = solid("shears").frames(4).smooth(), TWIG_GOOD = solid("twig_good"), TWIG_FOUL = solid("twig_foul"), SCYTHE = solid("scythe"), SHEAF = middle("sheaf"), BED = solid("bed"), MORTAR = solid("mortar").pivot(8, 4, 8);
    private static final ModelFx STING = solid("sting").frames(3).smooth(), HEDGE_DEAD = solid("hedge_dead").frames(4).smooth();
    private static final ModelFx[] HEDGE = {solid("hedge_a").frames(4).smooth(), solid("hedge_b").frames(4).smooth()};
    private static final ModelFx CIRCLE = solid("circle").seeThrough(), CIRCLE_GLOW = lying("circle_glow"), CANDLE = solid("candle"), CANDLE_FLAME = lying("candle_flame").pivot(8, 10, 8), LOOPS = solid("thread_loops").frames(3).smooth(), SNARE = solid("snare").frames(2).smooth();
    private static final ModelFx PALE_FLOWER = solid("pale_flower").frames(3).smooth(), BLOOD_FIGURE = solid("blood_figure").frames(5).smooth().seeThrough(), BLOOD_DOUBLE = solid("blood_double").frames(5).smooth().seeThrough();
    private static final ModelFx BLOOD_KNOT = solid("blood_knot").frames(4).smooth().seeThrough(), SHARDS = middle("glass_shards").frames(3).smooth().seeThrough(), WOUND = middle("wound").seeThrough(), ARMOUR = solid("blood_armour").frames(3).smooth().seeThrough();
    private static final ModelFx VEINS = lying("veins"), GLYPH = light("glyph"), INK_RING = lying("ink_ring");
    private static final ModelFx STATUE = solid("statue").frames(4).smooth(), STATUE_LIGHT = lying("statue_light"), RUBBLE = solid("rubble");
    private static final ModelFx LEAF_EAR = solid("leaf_ear"), SPRIG = solid("sprig").frames(2).smooth(), SPRIG_GROWN = solid("sprig_grown").frames(2).smooth(), THORNLING = solid("thornling").frames(5).smooth(), TORN_ROOT = middle("torn_root");
    private static final ModelFx HEART = middle("heart_pod").frames(2).smooth(), HEART_YOUNG = middle("heart_young").frames(2).smooth(), EAR = middle("ear").frames(3).smooth(), NEST = solid("nest").frames(4).smooth(), NEST_LIGHT = light("nest_light");
    private static final ModelFx NEEDLE = middle("needle"), SCISSORS = middle("scissors").frames(2).smooth(), SPOOL = middle("spool"), SEAM = middle("seam").seeThrough(), TIE = lying("tie");
    private static final ModelFx DOOR = solid("door").pivot(8, 16, 8).frames(3).smooth(), DOOR_LIGHT = lying("door_light").pivot(8, 16, 8), KNOT_EYE = middle("knot_eye").frames(2).smooth(), YEAR_RINGS = middle("year_rings").seeThrough();
    private static final ModelFx MOULD = solid("mould").seeThrough(), CAPS = solid("caps").frames(3).smooth(), RAT = solid("rat").frames(5).smooth(), FLEA = solid("flea");
    /** What springs up in bloom, each with the colour of its petals. */
    static final List<Bloom> BLOOMS = List.of(new Bloom("dog_rose", ROSE), new Bloom("anemone", EGGSHELL), new Bloom("bluebell", 0xC49BD0), new Bloom("dandelion", 0xFFFFFF));

    record Bloom(ModelFx model, int petals) {
        Bloom(String name, int petals) { this(solid("bloom_" + name).frames(3).smooth(), petals); }
    }

    /** A bottle: its model, what is in it, the herb it is made of. */
    private record Brew(ModelFx glass, ModelFx drink, int rgb, String herb) {
        Brew(String id, int rgb, String herb) { this(middle("bottle_" + id).seeThrough(), middle("drink_" + id).unshaded(), rgb, herb); }
    }

    private static final Map<String, Brew> BREWS = Map.of(
            "scorpion_poison", new Brew("scorpion_poison", 0xD88A2E, "scorpionwort"),
            "healing_agent", new Brew("healing_agent", 0xF2A6B4, "motherwort"),
            "bark_agent", new Brew("bark_agent", 0xA5673F, "ironbark"),
            "berserk_agent", new Brew("berserk_agent", 0xE23A22, "red_poppy"),
            "nest_tonic", new Brew("nest_tonic", 0xF4EFA0, "motherwort"));

    /** The herbs in a bed, 0 just planted .. 3 ripe, and the colour of what falls off them. */
    private static final Map<String, Bloom> HERBS = Map.of(
            "scorpionwort", new Bloom(solid("scorpionwort").frames(4).smooth(), 0xD8A24A),
            "motherwort", new Bloom(solid("motherwort").frames(4).smooth(), 0xE2BCD6),
            "ironbark", new Bloom(solid("ironbark").frames(4).smooth(), 0xB8CCBE),
            "red_poppy", new Bloom(solid("red_poppy").frames(4).smooth(), 0xE4472C));

    /** The signs of the Evil Word, by its five ids. */
    private static final Map<String, ModelFx> WORDS = Map.of(
            "racing_heart", middle("word_racing_heart").frames(2).smooth(), "headache", middle("word_headache"), "blurred_eyes", middle("word_blurred_eyes"),
            "nosebleed", middle("word_nosebleed"), "spinning_head", middle("word_spinning_head"));

    /** Seen at night too, but lit from above like anything solid. Pivot: its foot. */
    static ModelFx solid(String name) {
        return ModelFx.of("chaos_primogenitor/" + name).glow();
    }

    /** Solid, and turned round its middle. */
    static ModelFx middle(String name) {
        return solid(name).pivot(8, 8, 8);
    }

    /** Light: the same brightness from every side, seen through. Pivot: its middle. */
    static ModelFx light(String name) {
        return middle(name).unshaded().seeThrough();
    }

    /** Light that lies or stands on the ground. */
    static ModelFx lying(String name) {
        return solid(name).unshaded().seeThrough();
    }

    static ModelFx.Pose pose() {
        return ModelFx.pose();
    }

    // =========================
    // What is there for a while
    // =========================
    /** What a body wears for long is sent in pieces of so many ticks: short ones for creatures (they walk or stand), long ones else. */
    private static final int WALKS = 40, WORN = 100;
    private static final String COWED_TAG = "cp_cowed", HELD_TAG = "cp_held", WORD_TAG = "cp_word", CROWN_TAG = "cp_crown", FIGURE_TAG = "cp_figure", LOOPS_TAG = "cp_loops", ARMOUR_TAG = "cp_armour", FLAME_TAG = "cp_flame", VEINS_TAG = "cp_veins",
            SELF_TAG = "cp_self", SHELL_TAG = "cp_shell", TIES_TAG = "cp_ties", SPRIG_TAG = "cp_sprig", CARRIED_TAG = "cp_carried";

    /** Who wears what, and which of the pieces is the newest one. */
    private static final Map<String, Object> KEPT = new HashMap<>();
    /** What stands somewhere under an id: which of its two tags it has now, how far it has grown, how a hedge stands, how wide a circle is. */
    private static final Map<UUID, Integer> TURNS = new HashMap<>();
    private static final Map<UUID, Float> GROWN = new HashMap<>();
    private static final Map<UUID, Row> HEDGES = new HashMap<>();
    private static final Map<UUID, Double> CIRCLES = new HashMap<>();

    private record Row(float yaw, double width, double height, long until) {}

    private PrimogenitorFx() {}

    @SubscribeEvent
    public static void onPrimogenitorFxServerStops(ServerStoppingEvent event) {
        KEPT.clear();
        TURNS.clear();
        GROWN.clear();
        HEDGES.clear();
        CIRCLES.clear();
    }

    // =========================
    // Shared: sounds, places, who sees it
    // =========================

    /** One of the Pathway's sounds (chaos_primogenitor.NAME) at a spot. Nothing is heard until that sound exists. */
    static void play(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "chaos_primogenitor." + name))
                .ifPresent(sound -> Spells.sound(sl, at, sound, volume, SpellFx.wobble(pitch)));
    }

    /** 0xRRGGBB with an alpha of 0 to 255. */
    static int tint(int alpha, int rgb) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Puffs, petals, motes in a colour, fading into nothing. */
    static ParticleFx tinted(ParticleFx particle, int alpha, int rgb) {
        return particle.color(tint(alpha, rgb)).endColor(tint(0, rgb));
    }

    static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.62, 0);
    }

    static Vec3 mouth(LivingEntity entity) {
        return entity.getEyePosition().add(0, -0.14 * tall(entity), 0).add(entity.getLookAngle().scale(entity.getBbWidth() * 0.55));
    }

    /** The right hand, a little before the body and under the view. */
    static Vec3 hand(LivingEntity one) {
        return one.getEyePosition().add(Spells.rightOf(one).scale(0.32)).add(Spells.flatLook(one).scale(0.35)).add(0, -0.5 * tall(one), 0);
    }

    /** Where life or light flies into somebody: the chest, for a player a little before it and under their view. */
    static Vec3 heart(LivingEntity one) {
        return one instanceof Player ? one.getEyePosition().add(one.getLookAngle().multiply(1, 0, 1).scale(0.55)).add(0, -0.8, 0) : chest(one);
    }

    /** Over the head, and over the name too where one is written there. */
    static Vec3 over(Entity entity, double more) {
        return new Vec3(0, entity.getBbHeight() + more + (entity.hasCustomName() || entity instanceof Player ? 0.3 : 0), 0);
    }

    /** How much bigger than a player it is, within reason. */
    static float tall(Entity entity) {
        return Mth.clamp(entity.getBbHeight() / 1.8f, 0.4f, 4f);
    }

    static float wide(Entity entity) {
        return Mth.clamp(entity.getBbWidth() / 0.6f, 0.7f, 5f);
    }

    /** How far before the middle of a body its head is: that of what goes on four legs is out in front. */
    static float headAhead(Entity entity) {
        return squat(entity) ? entity.getBbWidth() * 0.62f : 0;
    }

    /** A sign grows with the creature, but only a little. */
    static float signSize(Entity entity) {
        return Mth.clamp((float) Math.sqrt(tall(entity)), 0.75f, 1.8f);
    }

    /** On four legs: what others wear on their chest or their back lies on top of it. */
    static boolean squat(Entity entity) {
        return entity.getBbHeight() < entity.getBbWidth() * 1.7f;
    }

    /** From one to the other, never nothing. */
    static Vec3 toward(LivingEntity from, Vec3 to) {
        Vec3 way = to.subtract(from.getEyePosition());
        return way.lengthSqr() < 0.04 ? from.getLookAngle() : way.normalize();
    }

    /** Only left and right, never nothing. */
    private static Vec3 level(Vec3 way, Vec3 or) {
        Vec3 flat = way.multiply(1, 0, 1);
        return flat.lengthSqr() < 1.0E-4 ? or : flat.normalize();
    }

    /** The way something at 'spot' must look to face this player (the camera behind them, if it is they themselves). */
    static float yawToward(ServerPlayer viewer, Vec3 spot) {
        Vec3 way = viewer.position().subtract(spot).multiply(1, 0, 1);
        return way.lengthSqr() < 0.04 ? viewer.getYRot() + 180 : Spells.yawOf(way);
    }

    /** Nearer than this to somebody's eyes (squared) a sheet of light would fill their whole view: they do not get it. */
    private static final double IN_THE_EYES = 1.5;

    /** A sheet in the air: each player sees its face, on their own screen (but nobody one that hangs before their very eyes). */
    static void facing(ServerLevel sl, ModelFx model, Vec3 spot) {
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = viewer.getEyePosition().subtract(spot);
            if (way.lengthSqr() > IN_THE_EYES && way.lengthSqr() < 96 * 96) ParticleShapes.modelFor(viewer, model, spot, yawToward(viewer, spot), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), 0);
        }
    }

    /** A sign on a body, its face to everyone who looks. The one it is on does not see it before their eyes. */
    static void showOn(ServerLevel sl, Entity target, ModelFx model, Vec3 offset) {
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(target) < 96 * 96) ParticleShapes.modelOnFor(viewer, model.unseenByWearer(), target, offset, yawToward(viewer, target.position()), 0, 0);
        }
    }

    /** On a body, turning with it, for everyone but the one who wears it: that one has inView. Its keys count from this height. */
    static void worn(ServerLevel sl, LivingEntity one, ModelFx model, double height) {
        ParticleShapes.modelOnTurning(sl, model.unseenByWearer(), one, new Vec3(0, height, 0), 0, 0, 0);
    }

    /** Only the player themselves sees it, and it stays where they look: its keys say how far ahead, to the right and up of their eyes. Nothing for creatures. */
    static void inView(LivingEntity one, ModelFx model) {
        if (!(one instanceof ServerPlayer player)) return;
        ParticleShapes.spawnFor(player, model.firstPersonOnly().following(player, new Vec3(0, player.getEyeHeight() - player.getBbHeight(), 0)).turningWithHead(), player.position(), Vec3.ZERO);
    }

    /** Made for a body of a player's size (32 pixels high): so large for this one. */
    static ModelFx fitted(ModelFx model, Entity one, float more) {
        float w = 0.94f * wide(one) * more;
        return model.scale(w, Math.max(0.94f * tall(one) * more, w * 0.6f), w);
    }

    /** Pops up, stays and fades: how every sign comes and goes. */
    static ModelFx popping(ModelFx model, float size, int ticks) {
        return model.scale(size).lifetime(ticks).fade(1, Math.min(8, ticks / 3))
                .key(0, pose().scale(0.2f).up(-0.3f)).key(5, pose().scale(1f).up(0), Ease.OUT_BACK);
    }

    /** The frames 0 .. last over and over, a round in so many ticks: a step, a flame that sways. (Its last frame looks like its first.) */
    static ModelFx rounds(ModelFx model, int last, int round, int ticks) {
        ModelFx moving = model;
        for (int at = 0; at < ticks; at += round) moving = moving.during(at, at, pose().frame(0)).during(at, at + round, pose().frame(last));
        return moving;
    }

    private static Vec3 around(RandomSource random, double radius, double height) {
        double a = random.nextDouble() * Math.TAU;
        return new Vec3(Math.cos(a) * radius, height, Math.sin(a) * radius);
    }

    /** Somewhere on a disc, as likely far out as near its middle. */
    private static Vec3 within(RandomSource random, double radius) {
        return around(random, radius * Math.sqrt(random.nextDouble()), 0);
    }

    /** The ground nearest to a spot, up to 3 blocks over it and 5 below: for what grows over uneven land. */
    static Vec3 floor(ServerLevel sl, Vec3 spot) {
        BlockPos pos = BlockPos.containing(spot.x, spot.y + 0.1, spot.z);
        if (!sl.isLoaded(pos)) return spot;
        for (int up = 0; up <= 8; up++) {
            BlockPos here = pos.above(up <= 3 ? up : 3 - up);
            BlockPos below = here.below();
            if (sl.getBlockState(here).getCollisionShape(sl, here).isEmpty() && !sl.getBlockState(below).getCollisionShape(sl, below).isEmpty())
                return new Vec3(spot.x, below.getY() + sl.getBlockState(below).getCollisionShape(sl, below).max(Direction.Axis.Y), spot.z);
        }
        return spot;
    }

    // =========================
    // Shared: what is kept there for a while
    // =========================

    /** One piece of what is kept on a body: 'from' ticks after it began, for 'life' ticks. */
    @FunctionalInterface
    interface Piece {
        ModelFx look(int from, int life);
    }

    /**
     * What a body wears for a long time, for everyone but itself: sent in pieces, so whoever comes later sees it too. Each piece begins a moment
     * before the last one goes, so it never blinks. Worn again under the same tag, the new one takes over. It ends with its time, with the body or with letGo.
     */
    static void keep(ServerLevel sl, LivingEntity one, String tag, int ticks, int piece, double height, Piece look) {
        String key = one.getUUID() + tag;
        Object mine = new Object();
        KEPT.put(key, mine);
        Later.repeat(sl, piece, ticks, t -> {
            if (KEPT.get(key) != mine) return false;
            if (!one.isAlive() || one.level() != sl) {
                KEPT.remove(key);
                return false;
            }
            boolean last = t + piece >= ticks;
            int life = last ? ticks - t : piece, turn = t / piece % 2;
            worn(sl, one, look.look(t, life).tag(tag + turn).lifetime(life + (last ? 0 : 3)).fade(t == 0 ? 3 : 0, last ? 6 : 0), height);
            Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, one, tag + (1 - turn)));
            if (last) KEPT.remove(key);
            return !last;
        });
    }

    /** It takes that off now. */
    static void letGo(ServerLevel sl, LivingEntity one, String tag) {
        KEPT.remove(one.getUUID() + tag);
        ParticleShapes.clearModels(sl, one, tag + 0);
        ParticleShapes.clearModels(sl, one, tag + 1);
    }

    private static boolean wears(LivingEntity one, String tag) {
        return KEPT.containsKey(one.getUUID() + tag);
    }

    /** What is sent again and again under one id: the tag for the new one. What stood there goes a moment later, so it never blinks. */
    private static String relay(ServerLevel sl, Vec3 at, String kind, UUID id) {
        int turn = 1 - TURNS.getOrDefault(id, 1);
        TURNS.put(id, turn);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, at, kind + id + (1 - turn)));
        return kind + id + turn;
    }

    private static void relayEnds(ServerLevel sl, Vec3 at, String kind, UUID id) {
        TURNS.remove(id);
        GROWN.remove(id);
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, at, kind + id + turn);
    }

    /** Is it on its way somewhere? */
    private static boolean walks(LivingEntity one) {
        return one.getDeltaMovement().horizontalDistanceSqr() > 0.0006;
    }

    // =========================
    // Shared: roots, thread, light, fire, flowers
    // =========================

    /** A bunch of roots of 'size' blocks breaks out of the ground, bends over to 'out' and sinks back at the end. */
    static void claws(ServerLevel sl, Vec3 ground, Vec3 out, float size, int ticks, int delay) {
        int up = Math.min(7, ticks / 3);
        ParticleShapes.model(sl, CLAW.scale(size / 0.85f).delay(delay).lifetime(ticks).fade(0, 3).key(0, pose().frame(0).up(-0.25f * size)).key(up, pose().frame(2).up(0), Ease.OUT_BACK)
                .key(ticks - up, pose().frame(1.8f)).key(ticks, pose().frame(0).up(-0.4f * size), Ease.IN), ground, Spells.yawOf(level(out, new Vec3(0, 0, 1))), 0, 0);
    }

    /** A circle of them, bent outward (or, with a negative size, to its middle). */
    static void clawRing(ServerLevel sl, Vec3 ground, double radius, float size, int count, int ticks, int delay) {
        double start = sl.getRandom().nextDouble() * 360;
        for (int i = 0; i < count; i++) {
            Vec3 out = Vec3.directionFromRotation(0, (float) (start + 360.0 * i / count));
            claws(sl, floor(sl, ground.add(out.scale(radius))), size < 0 ? out.scale(-1) : out, Math.abs(size) * (0.75f + 0.5f * sl.getRandom().nextFloat()), ticks, delay + sl.getRandom().nextInt(3));
        }
    }

    /** A twisted thread draws itself from here to there: blood, life, what binds somebody. */
    static void thread(ServerLevel sl, Vec3 from, Vec3 to, int rgb, float width, int ticks) {
        ParticleShapes.slashBetween(sl, THREAD.color(tint(255, rgb)).width(width).lifetime(ticks).sweep(Math.max(2, ticks / 3)), from, to);
    }

    /** A comet of light from here along 'way', bent to its side by so much, thinner the nearer it comes. */
    static void streak(ServerLevel sl, Vec3 from, Vec3 way, int rgb, float width, int ticks, double side) {
        Vec3 across = level(way.cross(Spells.UP), new Vec3(1, 0, 0)).scale(side), middle = from.add(way.scale(0.5)).add(across).add(0, Math.abs(side) * 0.5, 0);
        SlashFx ray = RAY.color(tint(230, rgb)).width(width).sweep(Math.max(2, ticks / 3));
        ParticleShapes.slashBetween(sl, ray.lifetime(Math.max(4, ticks * 2 / 3)), from, middle);
        ParticleShapes.slashBetween(sl, ray.lifetime(Math.max(4, ticks * 2 / 3)).delay(ticks / 3), middle, from.add(way));
    }

    /** Life that flies into somebody: streaks in curves, one after another, and a mote where each goes in. A player takes them in under their own view. */
    static void drawn(ServerLevel sl, Vec3 from, LivingEntity to, int rgb, int count, float width, int ticks) {
        RandomSource random = sl.getRandom();
        Later.times(sl, 0, 2, Math.max(1, count), i -> {
            if (to.level() != sl || !to.isAlive()) return;
            Vec3 start = from.add(SpellFx.jitter(0.3)), way = heart(to).subtract(start);
            if (way.lengthSqr() < 1) ParticleShapes.spawn(sl, tinted(MOTE, 255, rgb).gravity(0), start, way.scale(0.1));
            else streak(sl, start, way, rgb, width, ticks, (random.nextDouble() - 0.5) * Math.min(3, way.length() * 0.5));
        });
        Later.run(sl, ticks, () -> { if (to.level() == sl) ParticleShapes.spawn(sl, tinted(MOTE, 230, rgb).size(0.12f), heart(to), new Vec3(0, 0.02, 0)); });
    }

    /** The light of what is being born: a star in a round of rays opens, turns a little and goes out. */
    static void birthLight(ServerLevel sl, Vec3 at, float size, int ticks, int delay) {
        facing(sl, RAYS.color(tint(225, LIGHT)).scale(size / 2.5f).delay(delay).lifetime(ticks).fade(2, ticks / 2).key(0, pose().scale(0.15f).roll(-14)).key(Math.min(8, ticks / 3), pose().scale(1f), Ease.OUT_BACK)
                .key(ticks, pose().scale(0.8f).roll(18), Ease.IN_OUT), at);
    }

    /** The fruit in its nest of roots: it shakes for a while, its husks fold back, light stands in it, then it withers. 'size' blocks high when it is closed. */
    static void fruit(ServerLevel sl, Vec3 at, float yaw, float size, int shakes, int stays) {
        float scale = size / 1.1f;
        ParticleShapes.model(sl, FRUIT.scale(scale).lifetime(shakes).key(0, pose().scale(0.7f)).key(shakes / 3, pose().scale(1f).frame(1).roll(5), Ease.OUT).key(shakes * 2 / 3, pose().frame(2).roll(-6), Ease.IN_OUT)
                .key(shakes, pose().scale(1.06f).frame(0).roll(0), Ease.IN_OUT), at, yaw, 0, 0);
        ParticleShapes.model(sl, FRUIT_OPEN.scale(scale).delay(shakes).lifetime(stays).fade(0, 8).key(0, pose().scale(1.06f).frame(0)).key(12, pose().scale(1f).frame(3), Ease.OUT_BACK)
                .key(stays - 12, pose().frame(2.8f)).key(stays, pose().scale(0.55f).frame(2), Ease.IN), at, yaw, 0, 0);
        birthLight(sl, at.add(0, 0.6 * size, 0), 2.2f * size, stays * 2 / 3, shakes + 1);
        Later.run(sl, shakes + 2, () -> {
            petals(sl, at.add(0, 0.6 * size, 0), LIGHT, 10, 0.16);
            ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), at.add(0, 0.5 * size, 0), 10, 0.05, 0.16);
        });
    }

    /** What of that light the one it comes out of sees: a glow from below, for half its time. */
    static void lightInView(LivingEntity one, int ticks) {
        inView(one, RAYS.color(tint(120, LIGHT)).scale(0.42f).lifetime(ticks).fade(3, ticks / 2).key(0, pose().forward(0.95f).up(-1.05f).scale(0.2f)).key(8, pose().scale(1f), Ease.OUT).key(ticks, pose().up(-1.15f).roll(16), Ease.IN_OUT));
    }

    /** A flame round a body for so long, kept there: FLAME_BLACK or FLAME_LIFE. */
    static void burning(ServerLevel sl, LivingEntity one, ModelFx flame, String tag, int ticks) {
        float w = one.getBbWidth() * (squat(one) ? 1.9f : 1.75f), h = one.getBbHeight() * 1.05f;
        keep(sl, one, tag, ticks, WORN, 0, (from, life) -> {
            ModelFx burns = rounds(flame.color(0xEEFFFFFF).scale(w, h, w), 4, 20, life);
            if (from == 0) burns = burns.key(0, pose().scale(0.4f)).key(6, pose().scale(1f), Ease.OUT_BACK);
            return from + life >= ticks ? burns.key(Math.max(7, life - 8), pose().scale(1f)).key(life, pose().scale(0.35f), Ease.IN) : burns;
        });
    }

    /** Two small tongues of it at the lower corners of one's own view. */
    private static void burningInView(LivingEntity one, ModelFx flame, int ticks) {
        for (int side = -1; side <= 1; side += 2)
            inView(one, rounds(flame.scale(0.17f, 0.36f, 0.17f).lifetime(ticks).fade(4, 8), 4, 20, Math.min(ticks, 400)).key(0, pose().forward(0.85f).right(0.86f * side).up(-0.8f)));
    }

    /** A flower springs up out of the ground, stands there and withers. */
    static void blossom(ServerLevel sl, Vec3 ground, ModelFx flower, float size, int ticks, int delay) {
        ParticleShapes.model(sl, flower.scale(size).delay(delay).lifetime(ticks).fade(0, 4).key(0, pose().scale(0.35f).frame(0)).key(7, pose().scale(1f).frame(1), Ease.OUT).key(12, pose().frame(2), Ease.OUT_BACK)
                .key(ticks - 10, pose().frame(2).roll(3)).key(ticks, pose().scale(0.3f).frame(0.4f).roll(16), Ease.IN), ground, sl.getRandom().nextFloat() * 360, 0, 0);
    }

    static void leaves(ServerLevel sl, Vec3 at, int count, double fast) {
        ParticleShapes.burst(sl, LEAF, at, count, fast * 0.4, fast);
    }

    static void petals(ServerLevel sl, Vec3 at, int rgb, int count, double fast) {
        ParticleShapes.burst(sl, PETAL.color(tint(255, rgb)).endColor(tint(0, rgb)), at, count, fast * 0.4, fast);
    }

    /** A flat ring of any width on the ground: one steady line, made of two arcs so it closes. */
    static void ring(ServerLevel sl, SlashFx arc, Vec3 at, double radius) {
        SlashFx half = arc.radius((float) radius).endRadius((float) radius).arc(212f).sweep(1);
        for (int i = 0; i < 2; i++) ParticleShapes.slash(sl, half, at.add(0, 0.12, 0), i * 180f, 0, 0);
    }

    /**
     * A ring that runs over the ground from one radius to the other (outward, or back in): one of the ROUND_ lines with its color, width, lifetime
     * and delay. A small one is a flat ring that grows; one wider than WIDEST_SHEET is drawn front after front, so its picture keeps its size.
     */
    static void spreading(ServerLevel sl, SlashFx arc, Vec3 at, double from, double to) {
        int ticks = arc.lifetimeTicks(), delay = arc.delayTicks();
        double most = Math.max(from, to);
        if (most <= WIDEST_SHEET) {
            String line = arc.texture().getPath();
            ParticleShapes.model(sl, lying("ring_" + line.substring(line.lastIndexOf('_') + 1)).color(arc.glowColor()).scale((float) most, 1, (float) most).delay(delay).lifetime(ticks).fade(1, ticks * 2 / 3)
                    .key(0, pose().scale((float) (from / most))).key(ticks, pose().scale((float) (to / most)), Ease.OUT), at.add(0, 0.08, 0), sl.getRandom().nextFloat() * 360, 0, 0);
            return;
        }
        int fronts = Mth.clamp((int) (Math.abs(to - from) / 2.2), 4, 9);
        for (int i = 1; i <= fronts; i++) ring(sl, arc.delay(delay + ticks * (i - 1) / fronts).lifetime(7 + ticks / fronts), at, from + (to - from) * i / fronts);
    }

    /** A ring wider than this is drawn with lines, never with one see-through sheet. */
    static final double WIDEST_SHEET = 7;

    /** Dust where something came down: a ring and a few puffs. */
    private static void dusty(ServerLevel sl, Vec3 ground, float size, int rgb) {
        spreading(sl, ROUND_SMOKE.color(tint(200, rgb)).width(0.55f * size).lifetime(11), ground, 0.3 * size, 1.25 * size);
        for (int i = 0; i < 6; i++) {
            Vec3 out = around(sl.getRandom(), 0.4 * size, 0.1);
            ParticleShapes.spawn(sl, tinted(PUFF, 170, rgb).size(0.16f * size).endSize(0.4f * size), ground.add(out), out.scale(0.16));
        }
    }

    /** On the chest of a body, or lying on the back of what goes on four legs: the pose for it, 'off' blocks before the skin. Its height is chestHigh. */
    private static ModelFx.Pose before(LivingEntity one, float off) {
        return squat(one) ? pose().up(off).pitch(-80) : pose().forward(one.getBbWidth() * 0.27f + off);
    }

    private static double chestHigh(LivingEntity one) {
        return one.getBbHeight() * (squat(one) ? 0.98 : 0.67);
    }

    /** Out of the skin there. */
    private static Vec3 outward(LivingEntity one) {
        return squat(one) ? Spells.UP : Spells.flatLook(one);
    }

    // =========================
    // Life
    // =========================

    /** Life runs out of a wound to whoever took it: a few threads of spring light. Called often: small. */
    static void lifeDrawn(ServerLevel sl, Vec3 from, LivingEntity to, int amount) {
        drawn(sl, from, to, LIGHT, Mth.clamp(1 + amount / 8, 1, 3), 0.15f + Math.min(0.09f, amount * 0.005f), 9);
        play(sl, from, "life_drawn", 0.25f, 1.1f);
    }

    /** The pool was empty: the caster pays with blood. Red threads wind off the body, snap, and glass falls. */
    static void bloodPays(LivingEntity caster, ServerLevel sl) {
        worn(sl, caster, fitted(LOOPS, caster, 0.9f).lifetime(14).fade(1, 6).key(0, pose().frame(2)).key(4, pose().frame(2).spin(30)).key(14, pose().frame(0).spin(130).scale(1.1f).up(0.15f), Ease.IN), 0);
        Later.run(sl, 5, () -> {
            ParticleShapes.burst(sl, SHARD, chest(caster), 5, 0.06, 0.18);
            ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), chest(caster), 4, 0.04, 0.12);
        });
        for (int i = 0; i < 3; i++)
            inView(caster, middle("blood_drop").pivot(8, 14, 8).scale(0.32f).delay(i * 2).lifetime(14).fade(1, 4).key(0, pose().forward(0.9f).right(0.28f + 0.17f * i).up(-0.32f - 0.05f * i).scale(0.3f)).key(4, pose().scale(1f), Ease.OUT_BACK).key(14, pose().up(-0.95f), Ease.IN));
        play(sl, chest(caster), "blood_pays", 0.7f, 1);
    }

    /** A wound stands open (Mow, a nosebleed): a crack like in glass, threads hanging out of it. Shown again every second while it does. */
    static void openWound(LivingEntity target, ServerLevel sl) {
        ModelFx.Pose there = before(target, 0.05f);
        worn(sl, target, WOUND.scale(0.62f * signSize(target)).lifetime(24).fade(3, 4).key(0, there).key(6, pose().scale(1.12f), Ease.OUT).key(16, pose().scale(1f), Ease.IN_OUT), chestHigh(target));
        Vec3 out = outward(target);
        ParticleShapes.spawn(sl, BEAD, target.position().add(0, chestHigh(target), 0).add(out.scale(squat(target) ? 0.1 : target.getBbWidth() / 2 + 0.08)), out.scale(0.03));
    }

    // =========================
    // Key 1: Villain
    // =========================

    /** The villain looks at everyone in a cone of so many blocks: their shadow stands up behind them, claws spread, and another one falls long over the ground. */
    static void intimidate(LivingEntity caster, ServerLevel sl, double reach) {
        Vec3 feet = caster.position(), look = Spells.flatLook(caster);
        worn(sl, caster, VILLAIN.scale(0.95f * tall(caster)).lifetime(42).fade(4, 9).key(0, pose().forward(-0.55f).up(-1.5f).scale(0.75f).frame(0)).key(5, pose().up(-0.2f).frame(0.6f), Ease.OUT)
                .key(11, pose().up(0.1f).scale(1f).frame(3), Ease.OUT_BACK).key(32, pose().up(0.16f).frame(2.7f), Ease.IN_OUT).key(42, pose().up(-1.2f).scale(0.8f).frame(0.5f), Ease.IN), 0);
        ParticleShapes.model(sl, LONG_SHADOW.color(0xD0FFFFFF).scale((float) reach * 0.62f, 1, (float) reach).lifetime(40).fade(2, 12).key(0, pose().scale(0.12f)).key(9, pose().scale(1f), Ease.OUT).key(40, pose().scale(1.04f)), feet.add(0, 0.05, 0), caster.getYRot(), 0, 0);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, WISP, feet.add(around(sl.getRandom(), 0.6, 0.15)), new Vec3(0, 0.03, 0));
        Later.run(sl, 9, () -> {
            spreading(sl, ROUND_SMOKE.color(tint(190, SMOKE)).width(0.8f).lifetime(12), feet, 0.5, 2.6);
            ParticleShapes.cone(sl, tinted(PUFF, 150, SMOKE), feet.add(look.scale(0.8)).add(0, 0.2, 0), look, 70, 8, 0.12, 0.34);
        });
        play(sl, caster.getEyePosition(), "intimidate", 1, 1);
    }

    /** This one is afraid of them now, for so long: two eyes over its head that do not let go of it. */
    static void cowed(LivingEntity target, ServerLevel sl, int ticks) {
        ParticleShapes.clearModels(sl, target, COWED_TAG);
        ModelFx eyes = COWED.tag(COWED_TAG).scale(0.62f * signSize(target)).lifetime(ticks).fade(3, 8).key(0, pose().frame(0).scale(0.7f)).key(4, pose().frame(0).scale(1f), Ease.OUT).key(8, pose().frame(2), Ease.OUT_BACK);
        for (int at = 44; at < Math.min(ticks - 12, 600); at += 46) eyes = eyes.key(at, pose().frame(2)).key(at + 2, pose().frame(0)).key(at + 5, pose().frame(2), Ease.OUT);
        showOn(sl, target, eyes, over(target, 0.42));
        inView(target, COWED.scale(0.34f).lifetime(30).fade(3, 9).key(0, pose().forward(1.15f).up(0.52f).yaw(180).frame(0)).key(6, pose().frame(2), Ease.OUT_BACK));
        Later.times(sl, 2, 3, 4, i -> ParticleShapes.spawn(sl, tinted(DROP, 220, 0xBFD8E8), target.position().add(0, target.getBbHeight() * 0.95, 0).add(around(sl.getRandom(), target.getBbWidth() * 0.5, 0)), around(sl.getRandom(), 0.05, 0.09)));
        play(sl, target.getEyePosition(), "cowed", 0.6f, 1);
    }

    /** The blow: a black glove. "hard" on someone Cowed: a much larger one that comes down on it. */
    static void merciless(LivingEntity caster, LivingEntity target, ServerLevel sl, boolean hard) {
        int hits = hard ? 5 : 4;
        Vec3 look = Spells.flatLook(caster), right = Spells.rightOf(caster), at = target.position().add(0, target.getBbHeight() * (hard ? 0.8 : 0.62), 0);
        Vec3 from = hard ? caster.position().add(0, caster.getBbHeight() + 1.5, 0).subtract(look.scale(0.4)).add(right.scale(0.6)) : caster.getEyePosition().add(right.scale(0.55)).add(look.scale(0.25)).add(0, -0.5, 0);
        Vec3 way = at.subtract(from);
        float far = (float) Math.max(0.6, way.length() - target.getBbWidth() * 0.45), size = hard ? 1.7f * signSize(target) : 0.8f;
        ParticleShapes.modelAlong(sl, FIST.scale(size).lifetime(hits + 9).fade(1, 6).key(0, pose().up(0).scale(0.6f)).key(hits - 2, pose().up(-0.45f).scale(0.9f), Ease.OUT).key(hits, pose().up(far).scale(1.1f), Ease.IN)
                .key(hits + 2, pose().up(far + 0.08f).scale(1f)).key(hits + 9, pose().up(far - 0.7f).scale(0.8f), Ease.IN_OUT), from, way);
        ParticleShapes.slashBetween(sl, WIND.color(tint(170, 0xE8E0D4)).width(0.7f * size).delay(hits - 2).lifetime(6).sweep(2), from, at);
        Later.run(sl, hits, () -> {
            facing(sl, BLOW.color(tint(255, hard ? 0xFFD9A8 : 0xFFF4E2)).scale(hard ? 2.6f : 1.5f).lifetime(6).fade(0, 4).key(0, pose().scale(0.3f)).key(3, pose().scale(1f).roll(20), Ease.OUT), at.subtract(way.normalize().scale(target.getBbWidth() * 0.5)));
            ParticleShapes.cone(sl, tinted(PUFF, 170, DUST).size(0.14f).endSize(0.36f), at, way, 120, hard ? 9 : 5, 0.1, 0.3);
            play(sl, at, hard ? "merciless_1" : "merciless_0", 1, 1);
            if (!hard) return;
            Vec3 ground = floor(sl, target.position());
            ParticleShapes.model(sl, CRACKS.scale(2.4f * signSize(target)).lifetime(46).fade(0, 18).key(0, pose().scale(0.35f)).key(4, pose().scale(1f), Ease.OUT), ground.add(0, 0.03, 0), sl.getRandom().nextFloat() * 360, 0, 0);
            dusty(sl, ground, 1.5f, DUST);
            ParticleShapes.burst(sl, CHIP, ground.add(0, 0.2, 0), 9, 0.12, 0.32);
        });
    }

    /** Grabbed by the collar, held before the caster for up to so long: a black fist in its nape. */
    static void shieldHeld(LivingEntity caster, LivingEntity held, ServerLevel sl, int ticks) {
        float nape = held.getBbHeight() * (squat(held) ? 0.95f : 0.8f);
        ParticleShapes.modelOnTurning(sl, GRIP.tag(HELD_TAG).scale(0.62f * signSize(held)).lifetime(ticks).fade(1, 4).key(0, pose().forward(-held.getBbWidth() * 0.8f - 0.5f).pitch(20).scale(0.7f)).key(3, pose().forward(-held.getBbWidth() * 0.32f).up(0.1f).scale(1.1f), Ease.IN)
                .key(6, pose().scale(1f).pitch(8), Ease.OUT).key(ticks, pose().pitch(12)), held, new Vec3(0, nape, 0), 0, 0, 0);
        Later.run(sl, 3, () -> {
            if (!held.isAlive()) return;
            ParticleShapes.burst(sl, tinted(PUFF, 130, DUST).size(0.12f).endSize(0.28f), held.position().add(0, nape, 0), 5, 0.04, 0.12);
            dusty(sl, held.position(), 0.8f, DUST);
        });
        play(sl, chest(held), "shield_held", 0.9f, 1);
    }

    /** A blow or shot lands on the held one instead. */
    static void shieldTakes(LivingEntity held, ServerLevel sl, Vec3 from) {
        Vec3 way = level(from.subtract(held.position()), Spells.flatLook(held)), at = chest(held).add(way.scale(held.getBbWidth() * 0.6));
        facing(sl, BLOW.color(tint(235, 0xFFE2C0)).scale(1.15f).lifetime(6).fade(0, 4).key(0, pose().scale(0.35f)).key(3, pose().scale(1f).roll(-18), Ease.OUT), at);
        ParticleShapes.cone(sl, tinted(PUFF, 150, DUST).size(0.12f).endSize(0.3f), at, way, 100, 4, 0.08, 0.2);
        ParticleShapes.cone(sl, CHIP, at, way, 90, 3, 0.1, 0.24);
        play(sl, at, "shield_takes", 0.9f, 1);
    }

    /** Thrown: the hand opens, wind goes with it. */
    static void shieldThrown(LivingEntity caster, LivingEntity held, ServerLevel sl) {
        ParticleShapes.clearModels(sl, held, HELD_TAG);
        Vec3 look = Spells.flatLook(caster), start = chest(held);
        worn(sl, caster, HAND.scale(0.7f * tall(caster)).lifetime(13).fade(0, 5).key(0, pose().forward(0.35f).right(0.2f).pitch(40).frame(3)).key(3, pose().forward(0.95f).pitch(76).frame(0), Ease.OUT_BACK).key(13, pose().forward(0.6f).up(-0.25f).pitch(50), Ease.IN_OUT), caster.getBbHeight() * 0.62);
        for (int i = 0; i < 3; i++) {
            Vec3 aside = SpellFx.jitter(0.5);
            ParticleShapes.slashBetween(sl, WIND.color(tint(190, 0xF0EAE0)).width(0.8f).delay(i).lifetime(9).sweep(3), start.add(aside).subtract(look.scale(0.5)), start.add(aside).add(look.scale(4.5)).add(0, 0.5, 0));
        }
        Later.repeat(sl, 1, 9, t -> {
            if (!held.isAlive() || held.level() != sl) return false;
            ParticleShapes.spawn(sl, tinted(PUFF, 140, DUST).size(0.14f).endSize(0.34f), chest(held), SpellFx.jitter(0.03));
            return true;
        });
        play(sl, start, "shield_thrown", 1, 1);
    }

    /** Lands there: dust, cracks. */
    static void shieldLands(ServerLevel sl, Vec3 at) {
        ParticleShapes.model(sl, CRACKS.scale(1.8f).lifetime(40).fade(0, 16).key(0, pose().scale(0.4f)).key(4, pose().scale(1f), Ease.OUT), at.add(0, 0.03, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        dusty(sl, at, 1.4f, DUST);
        ParticleShapes.burst(sl, CHIP, at.add(0, 0.2, 0), 7, 0.1, 0.28);
        play(sl, at, "shield_lands", 1, 1);
    }

    /** It hands over what it has: a purse is shaken out over its head, the coins fly into the caster's hand. */
    static void shakedown(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        double high = target.getBbHeight() + 0.85;
        ModelFx purse = PURSE.scale(0.85f).lifetime(32).fade(1, 6).key(0, pose().scale(0.3f).up(-0.5f)).key(4, pose().scale(1f).up(0), Ease.OUT_BACK).key(8, pose().roll(165), Ease.IN_OUT);
        for (int i = 0; i < 6; i++) purse = purse.key(10 + 2 * i, pose().roll(i % 2 == 0 ? 186 : 160).up(i % 2 == 0 ? 0.1f : -0.06f));
        showOn(sl, target, purse.key(26, pose().roll(180).up(0)).key(32, pose().scale(0.5f), Ease.IN), new Vec3(0, high, 0));
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 7; i++) {
            Vec3 start = target.position().add(0, high - 0.35, 0).add(SpellFx.jitter(0.12)), way = heart(caster).subtract(start);
            float far = (float) way.horizontalDistance(), down = (float) way.y, up = 0.3f + 0.5f * random.nextFloat();
            ParticleShapes.model(sl, GOLD.scale(0.42f).delay(10 + 2 * i).lifetime(12).fade(0, 2).key(0, pose().scale(0.5f)).key(6, pose().scale(1f).forward(far * 0.45f).up(up).right((random.nextFloat() - 0.5f) * 0.8f), Ease.OUT)
                    .key(12, pose().forward(far).up(down).right(0).scale(0.7f), Ease.IN).during(0, 12, pose().pitch(520 + 200 * random.nextFloat()).spin(300)), start, Spells.yawOf(level(way, new Vec3(0, 0, 1))), 0, 0);
        }
        Later.times(sl, 10, 3, 5, i -> ParticleShapes.spawn(sl, COIN, target.position().add(0, high - 0.4, 0).add(SpellFx.jitter(0.15)), around(random, 0.07, 0.02)));
        Later.run(sl, 24, () -> ParticleShapes.spawn(sl, GLINT.color(tint(255, 0xFFE9A0)).endColor(tint(0, 0xFFE9A0)), heart(caster), Vec3.ZERO));
        play(sl, target.getEyePosition(), "shakedown", 0.9f, 1);
    }

    /** Smoke where they stood and an empty coat that falls down in it, a coat-tail where they are. */
    static void exit(LivingEntity caster, ServerLevel sl, Vec3 from, Vec3 to) {
        Vec3 way = level(to.subtract(from), Spells.flatLook(caster));
        ParticleShapes.model(sl, COAT.scale(0.92f * tall(caster)).lifetime(34).fade(0, 8).key(0, pose().frame(0)).key(4, pose().frame(0.4f).up(0.12f), Ease.OUT).key(15, pose().frame(3).up(0), Ease.IN).key(18, pose().frame(2.8f), Ease.OUT).key(34, pose().frame(3)), from, caster.getYRot(), 0, 0);
        for (int i = 0; i < 9; i++) {
            Vec3 out = around(sl.getRandom(), 0.45, 0.2 + 0.18 * i);
            ParticleShapes.spawn(sl, tinted(PUFF, 215, SMOKE).size(0.3f).endSize(0.75f), from.add(out), out.multiply(0.05, 0, 0.05).add(0, 0.015, 0));
        }
        for (int i = 0; i < 5; i++) ParticleShapes.spawn(sl, WISP, from.add(around(sl.getRandom(), 0.5, 0.4 + 0.3 * i)), new Vec3(0, 0.03, 0));
        spreading(sl, ROUND_SMOKE.color(tint(200, SMOKE)).width(0.8f).lifetime(14), from, 0.3, 1.6);
        ParticleShapes.slashBetween(sl, WIND.color(tint(150, 0xD8D0C8)).width(0.9f).lifetime(8).sweep(3), from.add(0, 1.0, 0), to.add(0, 1.0, 0).subtract(way.scale(0.8)));
        worn(sl, caster, COAT_TAIL.scale(0.95f * tall(caster)).lifetime(22).fade(1, 7).key(0, pose().forward(-0.16f).frame(0).pitch(-24)).key(5, pose().frame(2).pitch(-12), Ease.OUT).key(10, pose().frame(1).pitch(-4), Ease.IN_OUT).key(16, pose().frame(0).pitch(0), Ease.IN_OUT).key(22, pose().frame(1), Ease.IN_OUT), caster.getBbHeight() * 0.5);
        ParticleShapes.burst(sl, tinted(PUFF, 150, SMOKE).size(0.16f).endSize(0.4f), to.add(0, 0.2, 0), 5, 0.04, 0.1);
        play(sl, from, "exit_0", 0.8f, 1);
        play(sl, to, "exit_1", 0.6f, 1);
    }

    // =========================
    // Key 2: Gardener
    // =========================

    /** Great shears close on the target and a twig in bloom falls off it. "friend": they cut something foul off a friend. */
    static void prune(LivingEntity caster, LivingEntity target, ServerLevel sl, boolean friend) {
        Vec3 at = chest(target).add(0, squat(target) ? 0 : -0.12 * tall(target), 0), way = level(at.subtract(caster.position()), Spells.flatLook(caster));
        float size = Mth.clamp(0.62f + 0.3f * target.getBbWidth(), 0.75f, 2.4f);
        int shut = 7;
        ParticleShapes.modelFacing(sl, SHEARS.scale(size).lifetime(20).fade(1, 7).key(0, pose().forward(-0.9f).frame(1).scale(0.8f)).key(4, pose().forward(-0.1f).frame(3).scale(1f), Ease.OUT).key(shut, pose().forward(0.05f).frame(0).scale(1.04f), Ease.IN)
                .key(shut + 2, pose().frame(0.35f).scale(1f), Ease.OUT).key(shut + 4, pose().frame(0)).key(20, pose().forward(-0.7f), Ease.IN), at.subtract(way.scale(1.15 * size)), way);
        Vec3 right = way.cross(Spells.UP);
        Later.run(sl, shut, () -> {
            float drop = (float) (at.y - target.getY());
            ParticleShapes.model(sl, (friend ? TWIG_FOUL : TWIG_GOOD).scale(0.8f).lifetime(28).fade(0, 8).key(0, pose().roll(-15)).key(6, pose().right(0.45f).up(0.35f).roll(70).pitch(40), Ease.OUT).key(15, pose().right(0.95f).up(0.12f - drop).roll(176).pitch(80), Ease.IN)
                    .key(18, pose().up(0.24f - drop).roll(168), Ease.OUT).key(21, pose().up(0.1f - drop), Ease.IN), at.add(right.scale(target.getBbWidth() * 0.4)), Spells.yawOf(way), 0, 0);
            facing(sl, BLOW.color(tint(230, STEEL)).scale(1.1f).lifetime(5).fade(0, 3).key(0, pose().scale(0.3f)).key(3, pose().scale(1f), Ease.OUT), at);
            ParticleShapes.cone(sl, friend ? DEAD_LEAF : LEAF, at, right, 120, 6, 0.06, 0.2);
            if (friend) {
                ParticleShapes.burst(sl, WISP, at, 4, 0.03, 0.08);
                Later.times(sl, 4, 3, 5, i -> ParticleShapes.spawn(sl, tinted(MOTE, 230, LIGHT), target.position().add(around(sl.getRandom(), target.getBbWidth() * 0.6, 0.2 + 0.3 * i)), new Vec3(0, 0.05, 0)));
            } else petals(sl, at, LIGHT, 5, 0.14);
        });
        play(sl, at, friend ? "prune_1" : "prune_0", 1, 1);
    }

    /** The scythe goes round in a half circle of so many blocks: a wind-up, the sweep, stalks and sheaves fly. */
    static void mow(LivingEntity caster, ServerLevel sl, double reach) {
        Vec3 feet = caster.position();
        float yaw = caster.getYRot(), size = (float) reach / 2.6f;
        ParticleShapes.model(sl, SCYTHE.scale(size, size * 0.46f, size).lifetime(16).fade(1, 5).key(0, pose().yaw(58).roll(-4)).key(3, pose().yaw(96).roll(-9), Ease.OUT).key(9, pose().yaw(-88).roll(3), Ease.IN_OUT).key(16, pose().yaw(-112).roll(0), Ease.OUT), feet.add(0, 0.12, 0), yaw, 0, 0);
        ParticleShapes.slash(sl, MOWN.radius((float) reach * 0.8f).endRadius((float) reach * 0.9f).arc(196).width((float) reach * 0.42f).lifetime(13).sweep(5).delay(4).mirrored(), feet.add(0, 0.32, 0), yaw, 0, 0);
        RandomSource random = sl.getRandom();
        Later.times(sl, 4, 1, 6, i -> {
            Vec3 out = Spells.turned(Spells.flatLook(caster), 75 - 30 * i), onward = out.cross(Spells.UP).scale(-0.16);
            for (int k = 0; k < 4; k++) {
                Vec3 spot = feet.add(out.scale(reach * (0.35 + 0.6 * random.nextDouble()))).add(0, 0.25, 0);
                ParticleShapes.spawn(sl, STALK, spot, onward.add(out.scale(0.05)).add(SpellFx.jitter(0.06)).add(0, 0.18 + 0.1 * random.nextDouble(), 0));
            }
            ParticleShapes.spawn(sl, LEAF, feet.add(out.scale(reach * 0.7)).add(0, 0.3, 0), onward.add(0, 0.14, 0));
            if (i % 2 == 0) return;
            float turn = 200 + 160 * random.nextFloat();
            ParticleShapes.model(sl, SHEAF.scale(0.7f).lifetime(20).fade(0, 6).key(0, pose().scale(0.4f)).key(7, pose().scale(1f).up(1.0f + 0.4f * random.nextFloat()).forward(0.7f), Ease.OUT).key(17, pose().up(-0.05f).forward(1.6f), Ease.IN)
                    .during(0, 17, pose().roll(turn).pitch(80)), feet.add(out.scale(reach * 0.62)).add(0, 0.4, 0), Spells.yawOf(onward), 0, 0);
        });
        play(sl, feet.add(0, 1, 0), "mow", 1, 1);
    }

    /** A ripe plant falls and is sown again. A whole field at once: small. */
    static void reaped(ServerLevel sl, BlockPos pos) {
        Vec3 at = Vec3.atBottomCenterOf(pos);
        for (int i = 0; i < 2; i++) ParticleShapes.spawn(sl, STALK, at.add(SpellFx.jitter(0.25)).add(0, 0.45, 0), SpellFx.jitter(0.06).add(0, 0.17, 0));
        ParticleShapes.spawn(sl, SOIL, at.add(0, 0.12, 0), SpellFx.jitter(0.05).add(0, 0.14, 0));
        ParticleShapes.model(sl, LEAF_EAR.scale(0.9f).delay(6).lifetime(22).fade(0, 6).key(0, pose().scale(0.1f)).key(8, pose().scale(1f), Ease.OUT_BACK), at.add(0, 0.02, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        play(sl, at, "reaped", 0.35f, 1);
    }

    /** Where the four herbs of a bed stand, and how each is turned. */
    private static final double[][] PLANTED = {{-0.5, -0.32, 20}, {0.46, -0.36, 140}, {-0.42, 0.36, 250}, {0.52, 0.3, 320}};

    /** A bed is dug and planted: four herbs of that kind (scorpionwort, motherwort, ironbark, red_poppy) stand there as long as the bed does. "grown" 0 to 1: sent again whenever it changed and every 5 seconds, replaces what stood there under this id. */
    static void bed(ServerLevel sl, Vec3 at, String herb, float grown, UUID id) {
        Bloom kind = HERBS.getOrDefault(herb, HERBS.get("red_poppy"));
        Float before = GROWN.put(id, grown);
        float from = 3 * (before == null ? 0 : before), to = 3 * grown;
        String tag = relay(sl, at, "cp_bed_", id);
        ModelFx bed = BED.tag(tag).lifetime(112).fade(0, 4);
        ParticleShapes.model(sl, before == null ? bed.key(0, pose().up(-0.25f)).key(9, pose().up(0), Ease.OUT_BACK) : bed, at.add(0, 0.01, 0), 0, 0, 0);
        for (int i = 0; i < PLANTED.length; i++) {
            double[] spot = PLANTED[i];
            ModelFx plant = kind.model.tag(tag).scale(0.8f + 0.07f * (i * 5 % 4)).lifetime(112).fade(0, 4).key(0, pose().frame(from).scale(before == null ? 0.1f : 1));
            plant = before == null ? plant.key(8 + 2 * i, pose().scale(0.1f)).key(16 + 2 * i, pose().scale(1f).frame(to), Ease.OUT_BACK) : from == to ? plant : plant.key(18 + 3 * i, pose().frame(to), Ease.OUT_BACK);
            plant = plant.key(55 + 4 * i, pose().roll(2.5f).pitch(-1.5f), Ease.IN_OUT).key(100, pose().roll(0).pitch(0), Ease.IN_OUT);
            ParticleShapes.model(sl, plant, at.add(spot[0], 0.14, spot[1]), (float) spot[2], 0, 0);
        }
        if (before == null) {
            ParticleShapes.burst(sl, SOIL, at.add(0, 0.2, 0), 14, 0.08, 0.24);
            for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(PUFF, 150, 0x6A4A30).size(0.16f), at.add(around(sl.getRandom(), 0.8, 0.15)), new Vec3(0, 0.02, 0));
            play(sl, at, "bed", 0.8f, 1);
        } else if (from != to) {
            Later.run(sl, 8, () -> {
                petals(sl, at.add(0, 0.6, 0), kind.petals, 3, 0.05);
                ParticleShapes.spawn(sl, LEAF, at.add(0, 0.6, 0), new Vec3(0, 0.06, 0));
            });
        }
    }

    /** The herbs are picked: they fly up out of the bed. */
    static void bedPicked(ServerLevel sl, Vec3 at, String herb) {
        Bloom kind = HERBS.getOrDefault(herb, HERBS.get("red_poppy"));
        for (int i = 0; i < PLANTED.length; i++)
            ParticleShapes.model(sl, kind.model.scale(0.8f).delay(2 * i).lifetime(17).fade(0, 6).key(0, pose().frame(3)).key(2, pose().scale(1.08f)).key(7, pose().up(0.75f).scale(0.9f), Ease.OUT).key(17, pose().up(1.2f).scale(0.35f).spin(160), Ease.IN), at.add(PLANTED[i][0], 0.14, PLANTED[i][1]), (float) PLANTED[i][2], 0, 0);
        Later.times(sl, 0, 2, PLANTED.length, i -> {
            Vec3 spot = at.add(PLANTED[i][0], 0.4, PLANTED[i][1]);
            petals(sl, spot, kind.petals, 3, 0.12);
            ParticleShapes.burst(sl, SOIL, spot, 2, 0.08, 0.16);
            ParticleShapes.spawn(sl, LEAF, spot, new Vec3(0, 0.12, 0));
        });
        play(sl, at, "bed_picked", 0.8f, 1);
    }

    /** The bed is gone: it sinks back into the ground. */
    static void bedEnds(ServerLevel sl, Vec3 at, UUID id) {
        relayEnds(sl, at, "cp_bed_", id);
        ParticleShapes.model(sl, BED.lifetime(18).fade(0, 8).key(0, pose().up(0)).key(18, pose().up(-0.3f), Ease.IN), at.add(0, 0.01, 0), 0, 0, 0);
        ParticleShapes.burst(sl, SOIL, at.add(0, 0.15, 0), 7, 0.05, 0.14);
        ParticleShapes.burst(sl, DEAD_LEAF, at.add(0, 0.3, 0), 4, 0.03, 0.1);
        play(sl, at, "bed_ends", 0.5f, 1);
    }

    /** Two herbs become a bottle in the hands (scorpion_poison, healing_agent, bark_agent, berserk_agent, nest_tonic). */
    static void concoct(LivingEntity caster, ServerLevel sl, String bottle) {
        Brew brew = BREWS.getOrDefault(bottle, BREWS.get("healing_agent"));
        Bloom herb = HERBS.get(brew.herb);
        double hands = caster.getBbHeight() * 0.6;
        float ahead = 0.42f + caster.getBbWidth() * 0.45f;
        worn(sl, caster, MORTAR.scale(0.62f).lifetime(26).fade(1, 5).key(0, pose().forward(ahead).scale(0.3f)).key(3, pose().scale(1f), Ease.OUT_BACK).key(15, pose().scale(1f).spin(200), Ease.IN_OUT).key(18, pose().scale(1.12f), Ease.OUT).key(26, pose().scale(0.5f).up(-0.3f), Ease.IN), hands);
        for (int side = -1; side <= 1; side += 2)
            worn(sl, caster, herb.model.scale(0.3f).delay(side < 0 ? 2 : 5).lifetime(8).fade(1, 1).key(0, pose().frame(3).forward(ahead).right(0.36f * side).up(0.6f).roll(-60 * side)).key(8, pose().right(0.04f * side).up(0.16f).roll(-150 * side).scale(0.4f), Ease.IN), hands);
        inView(caster, MORTAR.scale(0.3f).lifetime(20).fade(2, 4).key(0, pose().forward(0.85f).right(0.3f).up(-0.95f)).key(4, pose().up(-0.62f), Ease.OUT_BACK).key(16, pose().spin(200), Ease.IN_OUT).key(20, pose().up(-0.95f), Ease.IN));
        for (ModelFx part : List.of(brew.glass, brew.drink.color(tint(255, brew.rgb)))) {
            worn(sl, caster, part.scale(0.55f).delay(16).lifetime(22).fade(1, 5).key(0, pose().forward(ahead).up(0.1f).scale(0.2f)).key(6, pose().up(0.62f).scale(1f).spin(180), Ease.OUT_BACK).key(16, pose().up(0.66f).spin(240)).key(22, pose().up(0.35f).scale(0.4f), Ease.IN), hands);
            inView(caster, part.scale(0.24f).delay(16).lifetime(20).fade(1, 5).key(0, pose().forward(0.85f).right(0.3f).up(-0.75f)).key(6, pose().up(-0.36f).spin(180), Ease.OUT_BACK).key(20, pose().up(-0.42f).spin(250)));
        }
        Later.times(sl, 6, 3, 4, i -> {
            Vec3 bowl = caster.position().add(0, hands + 0.25, 0).add(Spells.flatLook(caster).scale(ahead));
            ParticleShapes.spawn(sl, tinted(PUFF, 130, brew.rgb).size(0.07f).endSize(0.2f), bowl, SpellFx.jitter(0.015).add(0, 0.045, 0));
            ParticleShapes.spawn(sl, PETAL.size(0.05f).color(tint(255, herb.petals)).endColor(tint(0, herb.petals)), bowl, SpellFx.jitter(0.05).add(0, 0.05, 0));
        });
        Later.run(sl, 22, () -> ParticleShapes.spawn(sl, GLINT.color(tint(255, 0xFFFFFF)).endColor(tint(0, brew.rgb)), caster.position().add(0, hands + 0.7, 0).add(Spells.flatLook(caster).scale(ahead)), Vec3.ZERO));
        play(sl, caster.position().add(0, hands, 0), "concoct", 0.8f, 1);
    }

    /** A bottle is drunk: it tilts, runs empty, and does its work on the body, each kind another way. */
    static void bottleDrunk(LivingEntity one, ServerLevel sl, String bottle) {
        Brew brew = BREWS.getOrDefault(bottle, BREWS.get("healing_agent"));
        float ahead = 0.22f + one.getBbWidth() * 0.45f;
        for (ModelFx part : List.of(brew.glass, brew.drink.color(tint(255, brew.rgb)))) {
            boolean drink = part != brew.glass;
            ModelFx tilts = part.lifetime(20).fade(1, 4), before = part.scale(0.42f).lifetime(20).fade(1, 4);
            worn(sl, one, tilts.scale(0.46f).key(0, pose().forward(ahead + 0.12f).up(-0.45f)).key(5, pose().forward(ahead).up(0.12f).pitch(-105), Ease.OUT).key(14, pose().pitch(-122).alpha(drink ? 0.15f : 1)).key(20, pose().up(-0.4f).pitch(-20), Ease.IN), one.getEyeHeight() - 0.12);
            inView(one, before.scale(0.24f).key(0, pose().forward(0.62f).right(0.24f).up(-0.75f)).key(5, pose().right(0.08f).up(-0.36f).pitch(-70), Ease.OUT).key(14, pose().pitch(-96).alpha(drink ? 0.15f : 1)).key(20, pose().up(-0.8f).right(0.25f), Ease.IN));
        }
        Later.run(sl, 12, () -> { if (one.isAlive() && one.level() == sl) works(one, sl, bottle, brew); });
        play(sl, one.getEyePosition(), "bottle_drunk", 0.8f, 1);
    }

    /** What a bottle does to a body, to be seen. */
    private static void works(LivingEntity one, ServerLevel sl, String bottle, Brew brew) {
        Vec3 feet = one.position();
        RandomSource random = sl.getRandom();
        switch (bottle) {
            case "bark_agent" -> {                                                             // plates of bark close over the skin and sink into it
                worn(sl, one, fitted(SHELL_SKIN.color(0xFFC08A5C), one, 1).lifetime(30).fade(1, 12).key(0, pose().frame(0)).key(9, pose().frame(2), Ease.IN).key(12, pose().scale(1.04f), Ease.OUT).key(30, pose().scale(0.97f)), 0);
                Later.run(sl, 9, () -> ParticleShapes.burst(sl, TWIG, chest(one), 6, 0.06, 0.18));
            }
            case "berserk_agent" -> {                                                          // it boils: red petals like sparks, steam out of the ears
                worn(sl, one, rounds(FLAME_LIFE.color(0xE0FF5030).scale(one.getBbWidth() * 1.9f, one.getBbHeight() * 0.9f, one.getBbWidth() * 1.9f).lifetime(26).fade(2, 10), 4, 13, 26).key(0, pose().scale(0.4f)).key(6, pose().scale(1f), Ease.OUT_BACK), 0);
                petals(sl, chest(one), brew.rgb, 12, 0.22);
                burningInView(one, FLAME_LIFE.color(0xE0FF5030), 24);
            }
            case "scorpion_poison" -> {                                                        // the tail lifts behind them: their blows sting now
                worn(sl, one, STING.scale(1.1f * tall(one)).lifetime(30).fade(2, 8).key(0, pose().forward(-0.25f).up(-0.6f).frame(0).scale(0.5f)).key(9, pose().up(0).scale(1f).frame(0), Ease.OUT_BACK).key(20, pose().frame(0.6f), Ease.IN_OUT).key(30, pose().up(-0.5f).frame(0), Ease.IN), 0);
                ParticleShapes.burst(sl, tinted(DROP, 255, brew.rgb), chest(one), 7, 0.06, 0.18);
            }
            case "nest_tonic" -> {                                                             // down and a warm light round them
                ring(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.4f).lifetime(26), feet, 0.85);
                for (int i = 0; i < 8; i++) ParticleShapes.spawn(sl, FLUFF, feet.add(around(random, 0.7, 0.2 + 0.2 * i)), new Vec3(0, 0.03, 0));
                worn(sl, one, fitted(RIBBON.color(tint(200, brew.rgb)), one, 1).lifetime(26).fade(3, 9).key(0, pose().up(-0.7f)).key(26, pose().up(0.25f).spin(200), Ease.OUT), 0);
            }
            default -> {                                                                       // petals rise round them: healed
                worn(sl, one, fitted(RIBBON.color(tint(200, brew.rgb)), one, 1).lifetime(26).fade(3, 9).key(0, pose().up(-0.7f)).key(26, pose().up(0.25f).spin(200), Ease.OUT), 0);
                for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, tinted(PETAL, 255, brew.rgb).gravity(-0.03f), feet.add(around(random, 0.65, 0.1 + 0.15 * i)), new Vec3(0, 0.045, 0));
            }
        }
        ParticleShapes.burst(sl, tinted(MOTE, 230, brew.rgb), chest(one), 6, 0.05, 0.14);
    }

    /** A thrown bottle breaks and does its work this far: glass, a splash, a cloud in its colour. */
    static void bottleBreaks(ServerLevel sl, Vec3 at, String bottle, double radius) {
        Brew brew = BREWS.getOrDefault(bottle, BREWS.get("healing_agent"));
        Vec3 ground = floor(sl, at);
        ParticleShapes.burst(sl, CLEAR, at.add(0, 0.15, 0), 10, 0.1, 0.3);
        ParticleShapes.burst(sl, tinted(DROP, 255, brew.rgb), at.add(0, 0.2, 0), 14, 0.1, 0.32);
        facing(sl, BLOW.color(tint(220, brew.rgb)).scale(1.4f).lifetime(5).fade(0, 3).key(0, pose().scale(0.3f)).key(3, pose().scale(1f), Ease.OUT), at.add(0, 0.2, 0));
        spreading(sl, ROUND_SMOKE.color(tint(220, brew.rgb)).width((float) (0.5 + 0.22 * radius)).lifetime(16), ground, 0.3, radius);
        spreading(sl, ROUND_LIGHT.color(tint(200, brew.rgb)).width(0.4f).lifetime(12), ground, 0.2, radius);
        int count = Mth.clamp((int) (6 * radius), 6, 24);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 out = within(random, radius * 0.7);
            ParticleShapes.spawn(sl, tinted(PUFF, 170, brew.rgb).size(0.26f).endSize(0.75f).lifetime(30, 20), ground.add(out.scale(0.4)).add(0, 0.2, 0), out.scale(0.09).add(0, 0.012, 0));
        }
        Bloom herb = HERBS.get(brew.herb);
        Later.times(sl, 4, 3, 5, i -> petals(sl, ground.add(within(random, radius * 0.7)).add(0, 0.3, 0), herb.petals, 2, 0.08));
        play(sl, at, "bottle_breaks", 1, 1);
    }

    /** Fifth blow with Scorpion Poison: the tail comes over the shoulder and strikes the throat, and the breath stops. */
    static void breathStops(LivingEntity target, ServerLevel sl) {
        int strikes = 9;
        worn(sl, target, STING.scale(1.15f * Math.max(squat(target) ? 0.8f : 0.6f, tall(target))).lifetime(26).fade(2, 8).key(0, pose().forward(headAhead(target) - 0.3f).up(-0.9f).scale(0.5f).frame(0)).key(6, pose().up(0).scale(1f).frame(0), Ease.OUT_BACK).key(strikes, pose().frame(2).forward(headAhead(target) - 0.15f), Ease.IN).key(strikes + 5, pose().frame(1.7f)).key(26, pose().frame(0).up(-0.8f), Ease.IN_OUT), squat(target) ? 0.4 : 0);
        Later.run(sl, strikes, () -> {
            if (!target.isAlive()) return;
            Vec3 mouth = mouth(target);
            facing(sl, BLOW.color(tint(235, 0xE8B04A)).scale(1.1f).lifetime(6).fade(0, 4).key(0, pose().scale(0.3f)).key(3, pose().scale(1f), Ease.OUT), target.getEyePosition().add(0, -0.25 * tall(target), 0).add(Spells.flatLook(target).scale(target.getBbWidth() * 0.6)));
            boolean player = target instanceof Player;                                          // their own breath must not blind them
            ParticleShapes.cone(sl, tinted(PUFF, player ? 130 : 200, 0xD9D2B8).size(player ? 0.07f : 0.12f).endSize(player ? 0.2f : 0.34f).friction(0.76f), mouth.add(0, player ? -0.12 : 0, 0), target.getLookAngle().add(0, player ? -0.35 : 0, 0).normalize(), 40, 6, 0.1, 0.26);
            ParticleShapes.burst(sl, tinted(DROP, 255, 0xD88A2E).size(0.06f), mouth.add(0, -0.12, 0), 4, 0.05, 0.14);
        });
        for (int side = -1; side <= 1; side += 2)
            inView(target, light("mist").color(tint(150, 0x2C2414)).scale(1.4f).delay(strikes).lifetime(34).fade(4, 20).key(0, pose().forward(0.8f).right(1.15f * side).up(-0.35f)).key(12, pose().right(0.92f * side), Ease.OUT));
        play(sl, target.getEyePosition(), "breath_stops", 1, 1);
    }

    /** One part of a hedge is as wide as this. */
    private static final double HEDGE_PART = 2.6;

    /** A hedge of thorns grows out of the ground: its middle on the ground, the way it faces, and how long it stands. It grows from its middle to both ends. */
    static void hedge(ServerLevel sl, Vec3 at, float yaw, double width, double height, int ticks, UUID id) {
        HEDGES.values().removeIf(row -> row.until < sl.getGameTime());
        HEDGES.put(id, new Row(yaw, width, height, sl.getGameTime() + ticks + 40));
        int parts = Math.max(1, (int) Math.round(width / HEDGE_PART));
        Vec3 right = Vec3.directionFromRotation(0, yaw + 90);
        for (int i = 0; i < parts; i++) {
            double aside = (i + 0.5 - parts / 2.0) * width / parts;
            int late = (int) Math.round(Math.abs(aside) * 1.6);
            Vec3 spot = floor(sl, at.add(right.scale(aside)));
            float high = (float) height / 3 * (0.94f + 0.12f * sl.getRandom().nextFloat());
            ParticleShapes.model(sl, HEDGE[i % 2].tag("cp_hedge_" + id).scale((float) (width / parts / 2.7), high, 1.05f).delay(late).lifetime(ticks + 8 - late).fade(0, 6).key(0, pose().frame(0).up(-0.35f * high)).key(6, pose().up(0).frame(1.2f), Ease.OUT)
                    .key(15, pose().frame(3), Ease.OUT_BACK).key(60, pose().frame(2.93f), Ease.IN_OUT).key(100, pose().frame(3), Ease.IN_OUT), spot, yaw + (i % 4 < 2 ? 0 : 180), 0, 0);
            Later.run(sl, late, () -> {
                ParticleShapes.burst(sl, SOIL, spot.add(0, 0.15, 0), 6, 0.08, 0.22);
                ParticleShapes.spawn(sl, tinted(PUFF, 150, 0x6A4A30), spot.add(0, 0.2, 0), new Vec3(0, 0.03, 0));
            });
            Later.run(sl, late + 11, () -> {
                leaves(sl, spot.add(0, height * 0.6, 0), 4, 0.12);
                petals(sl, spot.add(0, height * 0.7, 0), 0xA82A3A, 2, 0.08);
            });
        }
        play(sl, at, "hedge", 1, 1);
    }

    /** It pricks someone. */
    static void hedgePricks(LivingEntity target, ServerLevel sl) {
        Vec3 at = chest(target);
        ParticleShapes.burst(sl, THORN, at, 3, 0.08, 0.2);
        ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), at, 2, 0.05, 0.12);
        ParticleShapes.spawn(sl, BEAD, at, SpellFx.jitter(0.08));
        play(sl, at, "hedge_pricks", 0.6f, 1);
    }

    /** It withers before its time or at its end: brown at once, then it falls into itself. */
    static void hedgeEnds(ServerLevel sl, Vec3 at, UUID id) {
        ParticleShapes.clearModels(sl, at, "cp_hedge_" + id);
        Row row = HEDGES.remove(id);
        if (row == null) return;
        int parts = Math.max(1, (int) Math.round(row.width / HEDGE_PART));
        Vec3 right = Vec3.directionFromRotation(0, row.yaw + 90);
        for (int i = 0; i < parts; i++) {
            double aside = (i + 0.5 - parts / 2.0) * row.width / parts;
            Vec3 spot = floor(sl, at.add(right.scale(aside)));
            float high = (float) row.height / 3;
            int late = sl.getRandom().nextInt(6);
            ParticleShapes.model(sl, HEDGE_DEAD.scale((float) (row.width / parts / 2.7), high, 1.05f).lifetime(28 + late).fade(0, 8).key(0, pose().frame(3)).key(4 + late, pose().frame(2.8f)).key(28 + late, pose().frame(0).up(-0.4f * high), Ease.IN), spot, row.yaw + (i % 4 < 2 ? 0 : 180), 0, 0);
            Later.times(sl, late, 4, 4, k -> ParticleShapes.burst(sl, k % 2 == 0 ? DEAD_LEAF : TWIG, spot.add(SpellFx.jitter(0.6)).add(0, row.height * (0.8 - 0.18 * k), 0), 3, 0.03, 0.1));
        }
        play(sl, at, "hedge_ends", 0.8f, 1);
    }

    // =========================
    // Key 3: Heretic Spellmaster
    // =========================

    /** How far from the middle its candles stand, as a part of the circle's radius (the small rounds in its picture). */
    private static final double CANDLES_AT = 0.67;

    private static Vec3 candle(Vec3 middle, double radius, int i) {
        return middle.add(Vec3.directionFromRotation(0, i * 60).scale(radius * CANDLES_AT));
    }

    /** A magic circle is drawn: a red thread runs out of the hand and twice round, chalk follows it, signs come off it. (circle puts the candles there.) */
    static void circleDrawn(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        Vec3 hand = hand(caster);
        thread(sl, hand, at.add(0, 0.1, 0), BLOOD, 0.14f, 14);
        ParticleShapes.model(sl, CIRCLE.scale((float) radius).lifetime(12).fade(8, 2).key(0, pose().scale(0.9f).yaw(-60)).key(12, pose().scale(1f).yaw(0), Ease.OUT), at.add(0, 0.03, 0), 0, 0, 0);
        for (int i = 0; i < 2; i++)
            ParticleShapes.slash(sl, ROUND_THREAD.color(tint(255, i == 0 ? BLOOD : 0xE8E0D0)).radius((float) radius * (i == 0 ? 0.96f : 0.68f)).endRadius((float) radius * (i == 0 ? 0.96f : 0.68f)).arc(354).width(0.16f).delay(2 + 3 * i).lifetime(20).sweep(10), at.add(0, 0.12, 0), 180 * i, 0, 0);
        Later.times(sl, 3, 2, 8, i -> {
            Vec3 out = Vec3.directionFromRotation(0, i * 45);
            ParticleShapes.spawn(sl, LETTER, at.add(out.scale(radius * 0.92)).add(0, 0.15, 0), new Vec3(0, 0.055, 0));
            ParticleShapes.spawn(sl, tinted(PUFF, 120, 0xE8E0D0).size(0.09f).endSize(0.22f), at.add(out.scale(radius * 0.92)).add(0, 0.08, 0), out.scale(0.03));
        });
        play(sl, at, "circle_drawn", 1, 1);
    }

    /** It lies there: sent again every 5 seconds under its id; the more captives (0 to 6), the more of its candles burn and the brighter its lines are. */
    static void circle(ServerLevel sl, Vec3 at, double radius, int captives, UUID id) {
        boolean fresh = !TURNS.containsKey(id);
        Float before = GROWN.put(id, (float) captives);
        CIRCLES.put(id, radius);
        String tag = relay(sl, at, "cp_circle_", id);
        float glow = 0.18f + 0.13f * Mth.clamp(captives, 0, 6), was = before == null ? 0 : 0.18f + 0.13f * Mth.clamp(before, 0, 6);
        ParticleShapes.model(sl, CIRCLE.tag(tag).scale((float) radius).lifetime(112).fade(fresh ? 4 : 0, 4), at.add(0, 0.03, 0), 0, 0, 0);
        ParticleShapes.model(sl, CIRCLE_GLOW.color(tint(255, captives > 0 ? 0xE23A4A : 0xB04050)).tag(tag).scale((float) radius).lifetime(112).fade(0, 4).key(0, pose().alpha(was)).key(12, pose().alpha(Math.min(1, glow + 0.25f)), Ease.OUT)
                .key(30, pose().alpha(glow), Ease.IN_OUT).key(66, pose().alpha(glow * 0.6f), Ease.IN_OUT).key(108, pose().alpha(glow), Ease.IN_OUT), at.add(0, 0.045, 0), 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 stand = candle(at, radius, i);
            int late = fresh ? 4 + 2 * i : 0;
            ModelFx candle = CANDLE.tag(tag).scale(0.52f).delay(late).lifetime(112 - late).fade(0, 4);
            ParticleShapes.model(sl, fresh ? candle.key(0, pose().scale(0.2f)).key(6, pose().scale(1f), Ease.OUT_BACK) : candle, stand.add(0, 0.02, 0), i * 60 + 17 * i, 0, 0);
            if (i >= captives) continue;
            boolean lights = before == null || i >= before;
            ModelFx flame = CANDLE_FLAME.tag(tag).scale(0.52f).delay(late).lifetime(112 - late).fade(lights ? 4 : 0, 4);
            ParticleShapes.model(sl, lights ? flame.key(0, pose().scale(0.2f)).key(6, pose().scale(1.5f), Ease.OUT_BACK).key(12, pose().scale(1f), Ease.IN_OUT) : flame, stand.add(0, 0.345, 0), i * 47, 0, 0);
            Vec3 wick = stand.add(0, 0.42, 0);
            ParticleShapes.spawn(sl, tinted(MOTE, 200, LIGHT).gravity(-0.01f), wick, new Vec3(0, 0.02, 0));
            if (lights) thread(sl, wick, at.add(0, 0.12, 0), BLOOD, 0.1f, 40);
        }
        if (!fresh && before != null && captives > before) play(sl, at, "circle_lights", 0.7f, 0.9f + 0.05f * captives);
    }

    /** Someone wanted to walk out of it: threads pull tight round the feet. */
    static void circleKeeps(LivingEntity captive, ServerLevel sl) {
        worn(sl, captive, SNARE.scale(0.72f * wide(captive)).lifetime(24).fade(1, 7).key(0, pose().frame(0).scale(1.25f)).key(4, pose().frame(1).scale(1f), Ease.OUT_BACK).key(7, pose().scale(1.06f)).key(10, pose().scale(1f)).key(24, pose().frame(0.4f), Ease.IN), 0.03);
        ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), captive.position().add(0, 0.25, 0), 4, 0.05, 0.12);
        play(sl, captive.position(), "circle_keeps", 0.8f, 1);
    }

    /** It is gone: the candles go out in smoke, the lines fade. */
    static void circleEnds(ServerLevel sl, Vec3 at, UUID id) {
        relayEnds(sl, at, "cp_circle_", id);
        double radius = CIRCLES.getOrDefault(id, 2.0);
        CIRCLES.remove(id);
        ParticleShapes.model(sl, CIRCLE.scale((float) radius).lifetime(20).fade(0, 18).key(20, pose().yaw(24).scale(1.04f), Ease.IN), at.add(0, 0.03, 0), 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 stand = candle(at, radius, i);
            ParticleShapes.model(sl, CANDLE.scale(0.52f).lifetime(16).fade(0, 4).key(4, pose().scale(1f)).key(16, pose().scale(0.3f).up(-0.12f), Ease.IN), stand.add(0, 0.02, 0), i * 77, 0, 0);
            ParticleShapes.spawn(sl, tinted(PUFF, 150, SMOKE).size(0.06f).endSize(0.24f), stand.add(0, 0.42, 0), new Vec3(0, 0.05, 0));
        }
        play(sl, at, "circle_ends", 0.7f, 1);
    }

    /** The Undying Lands wake, from the middle outward: rings of pale light, flowers of the dead open where they pass, souls rise. */
    static void landsWake(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        int runs = Mth.clamp((int) (radius * 1.6), 14, 40);
        for (int i = 0; i < 4; i++) spreading(sl, (i % 2 == 0 ? ROUND_SMOKE : ROUND_LIGHT).color(tint(210 - 30 * i, i % 2 == 0 ? SOUL : LIGHT)).width(1.6f - 0.25f * i).delay(4 * i).lifetime(runs), at, 0.5, radius);
        RandomSource random = sl.getRandom();
        int flowers = Mth.clamp((int) (radius * 1.7), 12, 34);
        for (int i = 0; i < flowers; i++) {
            Vec3 out = within(random, radius * 0.95);
            blossom(sl, floor(sl, at.add(out)), PALE_FLOWER, 0.8f + 0.4f * random.nextFloat(), 90 + random.nextInt(50), (int) (runs * 0.7 * out.length() / radius) + 2);
        }
        Later.times(sl, 5, 3, 8, i -> soul(sl, floor(sl, at.add(within(random, radius * (0.3 + 0.08 * i)))), random.nextFloat() * 360, 64));
        worn(sl, caster, fitted(RIBBON.color(tint(190, SOUL)), caster, 1.1f).lifetime(26).fade(3, 9).key(0, pose().up(-0.7f)).key(26, pose().up(0.3f).spin(220), Ease.OUT), 0);
        play(sl, at, "lands_wake", 1.2f, 1);
    }

    /** A soul comes up out of the ground, drifts a little way and is gone. */
    static void soul(ServerLevel sl, Vec3 ground, float yaw, int ticks) {
        RandomSource random = sl.getRandom();
        float size = 0.72f + 0.3f * random.nextFloat();
        ParticleShapes.model(sl, rounds(GHOSTLY.color(tint(165, SOUL)).scale(size).lifetime(ticks).fade(ticks / 4, ticks / 3), 4, 32, ticks).key(0, pose().up(size - 0.7f).forward(0)).key(ticks / 2, pose().up(size + 0.25f).forward(1.1f).yaw(14), Ease.IN_OUT)
                .key(ticks, pose().up(size + 0.75f).forward(2.4f).yaw(-10), Ease.IN_OUT), ground, yaw, 0, 0);
    }

    /** Once a second while they are awake: souls drift, a few flowers open, the ground glimmers at its edge. */
    static void lands(ServerLevel sl, Vec3 at, double radius, int ticksLeft) {
        RandomSource random = sl.getRandom();
        int stay = Mth.clamp(ticksLeft, 24, 64);
        for (int i = 0; i < 2; i++) soul(sl, floor(sl, at.add(within(random, radius * 0.9))), random.nextFloat() * 360, stay);
        for (int i = 0; i < 2; i++) blossom(sl, floor(sl, at.add(within(random, radius * 0.95))), PALE_FLOWER, 0.7f + 0.4f * random.nextFloat(), Math.max(34, stay + 20), i * 7);
        ring(sl, ROUND_LIGHT.color(tint(110, LIGHT)).width(0.7f).lifetime(28).spin(0.5f), at, radius);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(MOTE, 220, i % 2 == 0 ? LIGHT : SOUL).lifetime(34, 14), floor(sl, at.add(around(random, radius * (i < 2 ? 1 : random.nextDouble()), 0))).add(0, 0.2, 0), new Vec3(0, 0.03, 0));
    }

    /** A captive's life runs into the caster, once a second. */
    static void captiveGives(LivingEntity captive, LivingEntity caster, ServerLevel sl) {
        thread(sl, chest(captive), heart(caster), LIGHT, 0.13f, 16);
        drawn(sl, chest(captive), caster, LIGHT, 1, 0.13f, 12);
        play(sl, chest(captive), "captive_gives", 0.3f, 1);
    }

    /** They fall asleep again: the light runs back to the middle, the last souls sink. */
    static void landsEnd(ServerLevel sl, Vec3 at, double radius) {
        spreading(sl, ROUND_SMOKE.color(tint(190, SOUL)).width(1.4f).lifetime(26), at, radius, 0.6);
        spreading(sl, ROUND_LIGHT.color(tint(200, LIGHT)).width(0.8f).delay(3).lifetime(24), at, radius, 0.4);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 5; i++) {
            Vec3 spot = floor(sl, at.add(within(random, radius * 0.7)));
            ParticleShapes.model(sl, rounds(GHOSTLY.color(tint(140, SOUL)).scale(0.8f).delay(2 * i).lifetime(26).fade(4, 12), 4, 32, 26).key(0, pose().up(0.9f)).key(26, pose().up(-0.7f), Ease.IN), spot, random.nextFloat() * 360, 0, 0);
            petals(sl, spot.add(0, 0.5, 0), EGGSHELL, 3, 0.07);
        }
        Later.run(sl, 24, () -> ParticleShapes.burst(sl, tinted(MOTE, 230, LIGHT), at.add(0, 0.3, 0), 8, 0.04, 0.12));
        play(sl, at, "lands_end", 1, 1);
    }

    /** Soul Traversal: gone among the souls. What they were stands there for a moment as a veil and is blown away. */
    static void soulGone(LivingEntity caster, ServerLevel sl) {
        Vec3 feet = caster.position();
        ParticleShapes.model(sl, rounds(GHOSTLY.color(tint(215, SOUL)).scale(0.95f * tall(caster)).lifetime(20).fade(1, 12), 4, 20, 20).key(0, pose().up(0.95f)).key(20, pose().up(1.9f).forward(-0.5f).scale(0.7f).spin(70), Ease.IN), feet, caster.getYRot(), 0, 0);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, tinted(GHOST, 190, SOUL), feet.add(around(sl.getRandom(), 0.6, 0.1 + 0.16 * i)), around(sl.getRandom(), 0.05, 0.03));
        spreading(sl, ROUND_SMOKE.color(tint(180, SOUL)).width(0.6f).lifetime(12), feet, 0.2, 1.5);
        veiled(caster);
        play(sl, chest(caster), "soul_gone", 0.9f, 1);
    }

    /** Grey veils draw in from both sides of their own view for a moment. */
    private static void veiled(LivingEntity one) {
        for (int side = -1; side <= 1; side += 2)
            inView(one, light("mist").color(tint(150, SOUL)).scale(1.4f).lifetime(22).fade(3, 14).key(0, pose().forward(0.8f).right(1.35f * side).up(-0.2f)).key(8, pose().right(0.95f * side), Ease.OUT).key(22, pose().right(1.15f * side).up(0.1f), Ease.IN_OUT));
    }

    /** And out again in the place of the other one: veils fold round both, the way between them is light for a moment. */
    static void soulComes(LivingEntity caster, LivingEntity other, ServerLevel sl) {
        for (LivingEntity one : List.of(caster, other)) {
            Vec3 feet = one.position();
            worn(sl, one, rounds(GHOSTLY.color(tint(200, SOUL)).scale(1.15f * tall(one)).lifetime(18).fade(1, 10), 4, 20, 18).key(0, pose().up(2.0f * tall(one)).scale(1.3f)).key(8, pose().up(0.95f * tall(one)).scale(1f), Ease.OUT).key(18, pose().scale(0.7f).spin(50), Ease.IN), 0);
            for (int i = 0; i < 6; i++) {
                Vec3 out = around(sl.getRandom(), 1.5, 0.15 + 0.14 * i);
                ParticleShapes.spawn(sl, tinted(GHOST, 190, SOUL).gravity(0), feet.add(out), out.multiply(-0.1, 0, -0.1));
            }
            spreading(sl, ROUND_LIGHT.color(tint(210, SOUL)).width(0.6f).lifetime(12), feet, 1.8, 0.3);
        }
        Vec3 way = caster.position().subtract(other.position());
        if (way.lengthSqr() > 9) streak(sl, other.position().add(0, 0.7, 0), way, SOUL, 0.3f, 12, 0.6);
        veiled(caster);
        play(sl, chest(caster), "soul_comes", 0.9f, 1);
    }

    /** Blood runs out of a wound (or the caster) and stands up at that spot: threads over the ground, then a knot of them that rises and takes splinters of glass with it. */
    static void bloodRises(LivingEntity from, ServerLevel sl, Vec3 at) {
        Vec3 start = from.position().add(0, 0.12, 0), way = at.subtract(start), side = level(way.cross(Spells.UP), new Vec3(1, 0, 0));
        ParticleShapes.slashBetween(sl, THREAD.color(tint(255, BLOOD)).width(0.12f).lifetime(12).sweep(3), chest(from), start);
        if (way.lengthSqr() > 1) for (int i = -1; i <= 1; i++) {
            Vec3 bend = start.add(way.scale(0.5)).add(side.scale(0.4 * i));
            ParticleShapes.slashBetween(sl, THREAD.color(tint(255, i == 0 ? 0x5A0E1A : BLOOD)).width(0.15f).delay(2).lifetime(12).sweep(3), start, bend);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(255, i == 0 ? 0x5A0E1A : BLOOD)).width(0.15f).delay(5).lifetime(13).sweep(3), bend, at.add(0, 0.08, 0));
        }
        ParticleShapes.model(sl, BLOOD_KNOT.scale(0.95f).delay(6).lifetime(20).fade(1, 7).key(0, pose().frame(0)).key(9, pose().frame(3).spin(110), Ease.OUT).key(20, pose().frame(2.9f).spin(190).scale(1.05f), Ease.OUT), at, 0, 0, 0);
        Later.run(sl, 8, () -> ParticleShapes.burst(sl, SHARD, at.add(0, 0.2, 0), 7, 0.06, 0.2));
        play(sl, at, "blood_rises", 0.9f, 1);
    }

    /** The body of a Blood Spirit: a thin red figure over an invisible mob, for that long. "own": the caster's red double. It steps out while its mob walks. */
    static void bloodFigure(LivingEntity figure, ServerLevel sl, int ticks, boolean own) {
        ModelFx look = (own ? BLOOD_DOUBLE.scale(0.94f * tall(figure)) : BLOOD_FIGURE.scale(0.8f * tall(figure))).shownWhileHidden();
        keep(sl, figure, FIGURE_TAG, ticks, WALKS, 0, (from, life) -> {
            ModelFx body = walks(figure) ? rounds(look, 4, 20, life) : look.key(0, pose().frame(0)).key(20, pose().frame(0.45f).roll(1.5f), Ease.IN_OUT).key(40, pose().frame(0).roll(0), Ease.IN_OUT);
            return from == 0 ? body.during(0, 0, pose().scale(0.6f)).during(8, 16, pose().scale(1f), Ease.OUT_BACK) : body;
        });
    }

    /** It strikes: its fingers are splinters. */
    static void bloodStrikes(LivingEntity figure, LivingEntity target, ServerLevel sl) {
        Vec3 way = level(target.position().subtract(figure.position()), Spells.flatLook(figure)), at = chest(target);
        for (int i = 0; i < 2; i++)
            ParticleShapes.slash(sl, GLASS_CUT.radius(1.15f).width(0.55f).delay(2 * i).lifetime(8), chest(figure).add(way.scale(0.35)), Spells.yawOf(way), 6, i == 0 ? 38 : -148);
        ParticleShapes.cone(sl, SHARD, at, way, 90, 4, 0.08, 0.22);
        play(sl, at, "blood_strikes", 0.7f, 1);
    }

    /** A corpse gets up, wrapped in threads of blood for that long: they come from above, pull it to its feet and stay round it. */
    static void corpseRises(LivingEntity corpse, ServerLevel sl, int ticks) {
        for (int i = 0; i < 4; i++) {
            Vec3 aside = Vec3.directionFromRotation(0, corpse.getYRot() + 45 + 90 * i).scale(corpse.getBbWidth() * 0.45);
            ParticleShapes.modelOn(sl, TIE.color(tint(255, BLOOD)).unseenByWearer().scale(1, 1.1f, 1).delay(i).lifetime(26).fade(3, 9).key(0, pose().up(-corpse.getBbHeight() * 0.7f)).key(12, pose().up(0.05f), Ease.IN_OUT).key(26, pose().up(0.9f), Ease.IN), corpse, aside.add(0, corpse.getBbHeight() * 0.8, 0), 0, 0, 0);
        }
        float w = corpse.getBbWidth() * 1.45f, h = corpse.getBbHeight() / 1.95f;
        keep(sl, corpse, LOOPS_TAG, ticks, WORN, 0, (from, life) -> {
            ModelFx loops = LOOPS.scale(w, h, w);
            return from == 0 ? loops.key(0, pose().frame(0).spin(-150)).key(14, pose().frame(2).spin(0), Ease.OUT).key(60, pose().frame(1.75f), Ease.IN_OUT).key(100, pose().frame(2), Ease.IN_OUT)
                    : loops.key(0, pose().frame(2)).key(50, pose().frame(1.75f), Ease.IN_OUT).key(100, pose().frame(2), Ease.IN_OUT);
        });
        ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), chest(corpse), 6, 0.05, 0.14);
        dusty(sl, corpse.position(), 0.9f, DUST);
        play(sl, chest(corpse), "corpse_rises", 0.9f, 1);
    }

    /** A figure or a corpse falls apart, like a pane. */
    static void bloodFalls(ServerLevel sl, Vec3 at) {
        ParticleShapes.model(sl, SHARDS.scale(1.25f).lifetime(17).fade(0, 7).key(0, pose().frame(0).up(0)).key(3, pose().frame(0.25f), Ease.OUT).key(17, pose().frame(2).up(-0.85f), Ease.IN), at.add(0, 1.0, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        for (int i = 0; i < 3; i++) ParticleShapes.burst(sl, SHARD, at.add(0, 0.4 + 0.5 * i, 0), 4, 0.05, 0.16);
        ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), at.add(0, 0.9, 0), 6, 0.04, 0.12);
        play(sl, at.add(0, 0.8, 0), "blood_falls", 0.8f, 1);
    }

    /** Armour of blood closes around the caster for that long: plates of red glass fly in and are sewn together. */
    static void armour(LivingEntity caster, ServerLevel sl, int ticks) {
        keep(sl, caster, ARMOUR_TAG, ticks, WORN, 0, (from, life) -> {
            ModelFx plates = fitted(ARMOUR, caster, 1);
            return from == 0 ? plates.key(0, pose().frame(0).spin(-24)).key(9, pose().frame(2).spin(0).scale(0.98f), Ease.IN).key(12, pose().scale(1.05f), Ease.OUT).key(16, pose().scale(1f), Ease.IN_OUT)
                    : plates.key(0, pose().frame(2)).key(50, pose().scale(1.012f), Ease.IN_OUT).key(100, pose().scale(1f), Ease.IN_OUT);
        });
        inView(caster, SHARDS.scale(0.42f).lifetime(13).fade(1, 4).key(0, pose().forward(1.0f).up(-0.62f).frame(2)).key(10, pose().frame(0.4f).up(-1.0f), Ease.IN).key(13, pose().up(-1.2f)));
        Later.run(sl, 9, () -> {
            ParticleShapes.burst(sl, tinted(GLINT, 255, 0xFFC4BE), chest(caster).add(0, -0.3, 0), 3, 0.05, 0.12);
            ParticleShapes.burst(sl, SHARD, caster.position().add(0, 0.7, 0), 5, 0.06, 0.16);
        });
        play(sl, chest(caster), "armour", 0.9f, 1);
    }

    /** It bursts: every plate flies outward. */
    static void armourBursts(LivingEntity caster, ServerLevel sl, double radius) {
        letGo(sl, caster, ARMOUR_TAG);
        Vec3 at = caster.position().add(0, caster.getBbHeight() * 0.5, 0);
        ParticleShapes.modelOn(sl, SHARDS.unseenByWearer().scale((float) radius * 0.9f).lifetime(12).fade(0, 6).key(0, pose().scale(0.45f).frame(0)).key(9, pose().scale(1f).frame(2), Ease.OUT).key(12, pose().up(-0.3f)), caster, new Vec3(0, caster.getBbHeight() * 0.5, 0), sl.getRandom().nextFloat() * 360, 0, 0);
        ParticleShapes.burst(sl, SHARD.size(0.15f), at, 22, 0.2, 0.55);
        spreading(sl, GLASS_CUT.width(0.9f).lifetime(10), at, 0.4, radius);
        spreading(sl, ROUND_SMOKE.color(tint(190, BLOOD)).width(0.7f).lifetime(12), caster.position(), 0.4, radius);
        play(sl, at, "armour_bursts", 1.1f, 1);
    }

    /** Life Burning in the veins of a target: they glow through its skin, from the heart outward. */
    static void lifeBurning(LivingEntity target, ServerLevel sl, int ticks) {
        float w = target.getBbWidth() * 1.34f, h = target.getBbHeight() / 2, d = target.getBbWidth() * (squat(target) ? 1.75f : 1.15f);
        keep(sl, target, VEINS_TAG, ticks, WORN, 0, (from, life) -> {
            ModelFx veins = VEINS.color(0xFFFFFFFF).scale(w, h * 1.02f, d);
            for (int at = 0; at < life; at += 20) veins = veins.during(at, at + 6, pose().alpha(1)).during(at + 6, at + 20, pose().alpha(0.5f), Ease.IN_OUT);
            return from == 0 ? veins.key(0, pose().scale(0.9f).alpha(0.2f)).key(8, pose().scale(1f), Ease.OUT) : veins;
        });
        Later.repeat(sl, 5, ticks, t -> {
            if (!target.isAlive() || target.level() != sl) return false;
            ParticleShapes.spawn(sl, SUN, target.position().add(around(sl.getRandom(), target.getBbWidth() * 0.55, target.getBbHeight() * (0.2 + 0.7 * sl.getRandom().nextDouble()))), new Vec3(0, 0.035, 0));
            return true;
        });
        if (target instanceof Player) burningInView(target, FLAME_LIFE, ticks);
        play(sl, chest(target), "life_burning", 0.8f, 1);
    }

    /** The caster burns their own life: a flame like the spring sun round their feet and out of their shoulders. */
    static void burnsItself(LivingEntity caster, ServerLevel sl, int ticks) {
        float w = caster.getBbWidth() * 2.3f, h = caster.getBbHeight() * 0.62f;
        keep(sl, caster, SELF_TAG, ticks, WORN, 0, (from, life) -> {
            ModelFx burns = rounds(FLAME_LIFE.color(0xE6FFFFFF).scale(w, h, w), 4, 20, life);
            if (from == 0) burns = burns.key(0, pose().scale(0.3f)).key(4, pose().scale(1.5f), Ease.OUT).key(12, pose().scale(1f), Ease.IN_OUT);
            return from + life >= ticks ? burns.key(Math.max(13, life - 10), pose().scale(1f)).key(life, pose().scale(0.3f), Ease.IN) : burns;
        });
        for (int side = -1; side <= 1; side += 2)
            worn(sl, caster, rounds(FLAME_LIFE.color(0xE6FFFFFF).scale(0.34f, 0.5f, 0.34f).lifetime(ticks).fade(5, 10), 4, 20, Math.min(ticks, 200)).key(0, pose().right(0.36f * side).scale(0.2f)).key(8, pose().scale(1f), Ease.OUT_BACK), caster.getBbHeight() * 0.78);
        birthLight(sl, chest(caster).add(0, -0.3, 0), 2.6f, 16, 0);
        lightInView(caster, 16);
        spreading(sl, ROUND_LIGHT.color(tint(230, LIGHT)).width(0.7f).lifetime(13), caster.position(), 0.3, 2.4);
        Later.repeat(sl, 8, ticks, t -> {
            if (!caster.isAlive() || caster.level() != sl) return false;
            ParticleShapes.spawn(sl, SUN, caster.position().add(around(sl.getRandom(), 0.55, 0.2)), new Vec3(0, 0.05, 0));
            return true;
        });
        burningInView(caster, FLAME_LIFE, ticks);
        play(sl, chest(caster), "burns_itself", 1, 1);
    }

    /** Evil Word is spoken: one letter of ink leaves the mouth, swells and breaks, and rings of script run over the ground. */
    static void evilWord(LivingEntity caster, ServerLevel sl, double radius) {
        Vec3 look = caster.getLookAngle(), start = mouth(caster).add(look.scale(0.5)).add(0, caster instanceof Player ? -0.3 : 0, 0), feet = caster.position();
        ParticleShapes.modelFacing(sl, GLYPH.scale(1.7f).lifetime(17).fade(1, 6).key(0, pose().scale(0.12f).forward(0)).key(4, pose().scale(0.3f).forward(0.7f), Ease.OUT).key(9, pose().scale(0.95f).forward(2.3f).roll(6), Ease.OUT_BACK).key(17, pose().scale(1.55f).forward(3.1f).roll(-4), Ease.IN), start, look);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, WISP, start.add(SpellFx.jitter(0.15)), look.scale(0.1 + 0.03 * i).add(SpellFx.jitter(0.03)));
        Later.run(sl, 10, () -> {
            for (int i = 0; i < 2; i++) spreading(sl, ROUND_WORD.color(tint(245, i == 1 ? EDGE : INK)).width(0.95f - 0.15f * i).delay(5 * i).lifetime(18), feet, 0.8, radius);
            spreading(sl, ROUND_SMOKE.color(tint(220, INK)).width(1.5f).lifetime(20), feet, 0.6, radius);
            ParticleShapes.burst(sl, LETTER, start.add(look.scale(2.6)), 9, 0.06, 0.22);
        });
        Later.times(sl, 12, 2, 6, i -> {
            Vec3 out = around(sl.getRandom(), radius * (0.25 + 0.12 * i), 0.3);
            ParticleShapes.spawn(sl, LETTER, feet.add(out), out.normalize().scale(0.06).add(0, 0.03, 0));
        });
        play(sl, caster.getEyePosition(), "evil_word", 1.1f, 1);
    }

    /** It takes hold of one: racing_heart, headache, blurred_eyes, nosebleed, spinning_head. The sign stands over the head and does what it says. */
    static void word(LivingEntity target, ServerLevel sl, String word) {
        ModelFx sign = WORDS.get(word);
        if (sign == null) return;
        ParticleShapes.clearModels(sl, target, WORD_TAG);
        int ticks = 46;
        showOn(sl, target, doing(popping(sign, 0.85f * signSize(target), ticks), word).tag(WORD_TAG), over(target, 0.55 * signSize(target)));
        inView(target, doing(sign.scale(0.2f).lifetime(ticks).fade(2, 8).key(0, pose().forward(1.0f).right(0.62f).up(0.42f).yaw(180).scale(0.2f)).key(5, pose().scale(1f), Ease.OUT_BACK), word));
        ParticleShapes.modelOn(sl, INK_RING.unseenByWearer().scale(1.9f * wide(target)).lifetime(22).fade(3, 9).key(0, pose().scale(1.5f)).key(9, pose().scale(1f).spin(-120), Ease.OUT).key(22, pose().scale(0.7f).spin(-200), Ease.IN), target, new Vec3(0, 0.05, 0), 0, 0, 0);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, i == 0 ? LETTER : WISP, target.position().add(around(sl.getRandom(), target.getBbWidth() * 0.7, target.getBbHeight() * (0.3 + 0.2 * i))), new Vec3(0, 0.03, 0));
        play(sl, target.getEyePosition(), "word_" + word, 0.8f, 1);
    }

    /** How a sign moves while it is there. */
    private static ModelFx doing(ModelFx sign, String word) {
        switch (word) {
            case "racing_heart" -> { for (int at = 7; at < 40; at += 7) sign = sign.during(at, at + 2, pose().frame(1), Ease.OUT).during(at + 2, at + 5, pose().frame(0), Ease.IN_OUT); }
            case "headache" -> { for (int at = 6; at < 40; at += 9) sign = sign.during(at, at + 1, pose().roll(-11).up(-0.06f)).during(at + 1, at + 7, pose().roll(0).up(0), Ease.OUT); }
            case "blurred_eyes" -> { for (int at = 6; at < 38; at += 16) sign = sign.during(at, at + 8, pose().right(0.1f).roll(6), Ease.IN_OUT).during(at + 8, at + 16, pose().right(-0.1f).roll(-6), Ease.IN_OUT); }
            case "nosebleed" -> sign = sign.during(6, 22, pose().pitch(-20), Ease.OUT).during(22, 40, pose().pitch(14), Ease.IN_OUT);
            default -> sign = sign.during(3, 46, pose().spin(1500)).during(5, 24, pose().roll(9), Ease.IN_OUT).during(24, 46, pose().roll(-20), Ease.IN);
        }
        return sign;
    }

    /** Black flame flies over and catches. */
    static void blackFlame(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {
        Vec3 look = Spells.flatLook(caster), hand = caster.getEyePosition().add(look.scale(0.5)).add(Spells.rightOf(caster).scale(0.42)).add(0, -0.55, 0);
        flameFlies(hand, target, sl, ticks);
        play(sl, hand, "black_flame", 1, 1);
    }

    /** It leaps from one who died in it to the next. */
    static void blackFlameLeaps(Vec3 from, LivingEntity to, ServerLevel sl, int ticks) {
        ParticleShapes.burst(sl, LICK, from, 6, 0.04, 0.12);
        flameFlies(from, to, sl, ticks);
        play(sl, from, "black_flame_leaps", 0.9f, 1);
    }

    /** A tongue of it, stretched out in flight, and what it leaves in the air; then it stands round the body for so long. */
    private static void flameFlies(Vec3 from, LivingEntity target, ServerLevel sl, int ticks) {
        Vec3 way = chest(target).subtract(from);
        int flies = Mth.clamp((int) (way.length() / 1.5), 3, 9);
        float far = (float) way.length();
        ParticleShapes.modelAlong(sl, rounds(FLAME_BLACK.scale(0.9f, 1.7f, 0.9f).pivot(8, 14, 8).lifetime(flies + 1).fade(1, 0), 4, 10, flies + 1).key(0, pose().up(0).scale(0.4f)).key(flies, pose().up(far).scale(1f), Ease.IN).during(0, flies, pose().spin(260)), from, way);
        Later.times(sl, 0, 1, flies, i -> {
            Vec3 at = from.add(way.scale(Math.pow((i + 0.6) / flies, 2)));
            for (int k = 0; k < (i == 0 ? 1 : 3); k++) ParticleShapes.spawn(sl, i == 0 ? LICK.size(0.12f) : LICK, at.add(SpellFx.jitter(0.16)).add(way.scale(0.4 * k / flies)), SpellFx.jitter(0.03));
        });
        Later.run(sl, flies, () -> {
            if (!target.isAlive() || target.level() != sl) return;
            ParticleShapes.burst(sl, LICK, chest(target), 8, 0.05, 0.18);
            burning(sl, target, FLAME_BLACK, FLAME_TAG, ticks);
            burningInView(target, FLAME_BLACK, ticks);
            Later.repeat(sl, 5, ticks, t -> {
                if (!target.isAlive() || target.level() != sl || !wears(target, FLAME_TAG)) return false;
                ParticleShapes.spawn(sl, LICK, target.position().add(around(sl.getRandom(), target.getBbWidth() * 0.6, target.getBbHeight() * (0.2 + 0.7 * sl.getRandom().nextDouble()))), new Vec3(0, 0.05, 0));
                if (t % 20 == 0) ParticleShapes.spawn(sl, WISP, target.position().add(0, target.getBbHeight() + 0.2, 0), new Vec3(0, 0.05, 0));
                return true;
            });
        });
    }

    /** The stone woman is so much larger than her model. */
    private static final float STATUE_SIZE = 0.85f;

    /** New Life Ritual: a woman of old stone rises out of the ground, spreads her arms, and her cloak is open with light in it; one steps in. */
    static void statue(LivingEntity one, ServerLevel sl, Vec3 at, float yaw, int ticks) {
        String tag = "cp_statue_" + one.getUUID();
        int up = Math.max(8, ticks / 4), open = ticks / 2;
        ParticleShapes.model(sl, STATUE.tag(tag).scale(STATUE_SIZE).lifetime(ticks + 20).fade(0, 8).key(0, pose().up(-3.1f).frame(0)).key(up, pose().up(0), Ease.OUT).key(up + 3, pose().frame(0)).key(open + 3, pose().frame(3), Ease.IN_OUT)
                .key(ticks - 6, pose().frame(3)).key(ticks + 3, pose().frame(0), Ease.IN_OUT), at, yaw, 0, 0);
        ParticleShapes.model(sl, STATUE_LIGHT.color(tint(230, LIGHT)).tag(tag).scale(STATUE_SIZE).delay(open - 5).lifetime(ticks - open + 8).fade(6, 6).key(0, pose().scale(0.8f)).key(8, pose().scale(1f), Ease.OUT), at, yaw, 0, 0);
        Later.times(sl, 0, 2, up / 2 + 1, i -> {
            ParticleShapes.burst(sl, CHIP, at.add(around(sl.getRandom(), 0.8, 0.15)), 3, 0.06, 0.18);
            ParticleShapes.spawn(sl, tinted(PUFF, 190, 0x9A9484).size(0.3f).endSize(0.7f), at.add(around(sl.getRandom(), 0.9, 0.2)), new Vec3(0, 0.02, 0));
        });
        ParticleShapes.model(sl, CRACKS.scale(2.6f).lifetime(ticks + 20).fade(0, 14).key(0, pose().scale(0.3f)).key(up, pose().scale(1f), Ease.OUT), at.add(0, 0.03, 0), yaw, 0, 0);
        Vec3 front = at.add(Vec3.directionFromRotation(0, yaw).scale(0.55)).add(0, 1.3, 0);
        Later.times(sl, open, 3, Math.max(2, (ticks - open) / 3), i -> {
            if (!one.isAlive() || one.level() != sl) return;
            ParticleShapes.spawn(sl, tinted(MOTE, 240, LIGHT).gravity(0), chest(one).add(SpellFx.jitter(0.4)), front.subtract(chest(one)).scale(0.07));
            ParticleShapes.spawn(sl, tinted(PETAL, 255, EGGSHELL), front.add(SpellFx.jitter(0.7)), new Vec3(0, 0.02, 0));
        });
        play(sl, at.add(0, 1.5, 0), "statue", 1.1f, 1);
    }

    /** Black flame burns her down and they step out, newborn: a shell falls off them, petals, light. */
    static void reborn(LivingEntity one, ServerLevel sl, Vec3 statue) {
        ParticleShapes.clearModels(sl, statue, "cp_statue_" + one.getUUID());
        float yaw = Spells.yawOf(level(one.position().subtract(statue), Spells.flatLook(one)));
        ParticleShapes.model(sl, STATUE.scale(STATUE_SIZE).lifetime(13).fade(0, 6).key(0, pose().frame(0)).key(13, pose().up(-0.9f).roll(4), Ease.IN), statue, yaw, 0, 0);
        ParticleShapes.model(sl, rounds(FLAME_BLACK.scale(2.5f, 3.2f, 2.5f).lifetime(28).fade(1, 8), 4, 14, 28).key(0, pose().scale(0.3f)).key(6, pose().scale(1f), Ease.OUT_BACK).key(16, pose().scale(0.95f)).key(28, pose().scale(0.35f), Ease.IN), statue, 0, 0, 0);
        ParticleShapes.model(sl, RUBBLE.scale(STATUE_SIZE).delay(9).lifetime(60).fade(0, 16).key(0, pose().up(0.35f).scale(0.85f)).key(6, pose().up(0).scale(1f), Ease.IN), statue, yaw, 0, 0);
        Later.run(sl, 9, () -> {
            ParticleShapes.burst(sl, CHIP, statue.add(0, 0.9, 0), 18, 0.1, 0.34);
            dusty(sl, statue, 1.8f, 0x9A9484);
        });
        Later.times(sl, 0, 2, 8, i -> ParticleShapes.spawn(sl, LICK.size(0.5f), statue.add(around(sl.getRandom(), 0.7, 0.4 + 0.3 * i)), new Vec3(0, 0.06, 0)));
        worn(sl, one, fitted(SHELL_SKIN, one, 1.03f).lifetime(22).fade(0, 9).key(0, pose().frame(2)).key(5, pose().frame(1.85f).scale(1.04f)).key(22, pose().frame(0).scale(1.15f).up(-0.25f), Ease.OUT), 0);
        ParticleShapes.burst(sl, SHELL, one.position().add(0, one.getBbHeight() * 0.4, 0), 10, 0.1, 0.28);
        lightInView(one, 34);
        birthLight(sl, chest(one).add(level(one.position().subtract(statue), new Vec3(0, 0, 1)).scale(-0.5)), 3.4f, 34, 2);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).lifetime(20), one.position(), 0.4, 2.2);
        petals(sl, one.position().add(0, one.getBbHeight() * 0.4, 0), EGGSHELL, 12, 0.2);
        play(sl, statue.add(0, 1.5, 0), "reborn_0", 1.1f, 1);
        play(sl, chest(one), "reborn_1", 1, 1);
    }

    /** It obeys now: a red thread catches it, and a crown of black thorns turns over its head for as long as it does. */
    static void command(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks) {
        Vec3 hand = hand(caster);
        ParticleShapes.slashBetween(sl, THREAD.color(tint(255, BLOOD)).width(0.17f).lifetime(18).sweep(4), hand, target.getEyePosition());
        float size = 0.62f * Mth.clamp(target.getBbWidth() / 0.6f, 0.9f, 3f);
        keep(sl, target, CROWN_TAG, ticks, WORN, target.getBbHeight(), (from, life) -> {
            ModelFx crown = THORN_CROWN.scale(size);
            return from == 0 ? crown.key(0, pose().forward(headAhead(target)).up(1.1f).scale(1.7f).spin(-200)).key(8, pose().up(0.05f).scale(0.95f).spin(0), Ease.IN).key(11, pose().up(0.12f).scale(1.05f), Ease.OUT).key(100, pose().up(0.1f).scale(1f).spin(90), Ease.IN_OUT)
                    : crown.key(0, pose().forward(headAhead(target)).up(0.1f).spin(90)).key(50, pose().up(0.16f)).key(100, pose().up(0.1f).spin(180));
        });
        inView(target, THORN_CROWN.scale(0.95f).lifetime(34).fade(2, 12).key(0, pose().up(0.9f).pitch(-8)).key(8, pose().up(0.5f), Ease.IN).key(34, pose().up(0.56f).spin(40)));
        Later.run(sl, 8, () -> {
            ParticleShapes.burst(sl, THORN, target.position().add(0, target.getBbHeight() + 0.1, 0), 5, 0.05, 0.14);
            for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, WISP, target.position().add(0, target.getBbHeight(), 0).add(around(sl.getRandom(), 0.4, 0)), new Vec3(0, 0.02, 0));
        });
        play(sl, target.getEyePosition(), "command", 0.9f, 1);
    }

    // =========================
    // Key 4: Sower
    // =========================

    /** A winged seed tumbles over in a bow, a thin light behind it. */
    private static void tumbles(ServerLevel sl, Vec3 from, Vec3 to, float size, int ticks) {
        Vec3 way = to.subtract(from);
        float far = (float) way.horizontalDistance(), down = (float) way.y, bow = Mth.clamp((float) way.length() * 0.16f, 0.3f, 2.2f);
        ParticleShapes.model(sl, SEED.scale(size).lifetime(ticks).fade(1, 1).key(0, pose().scale(0.5f)).key(ticks / 2, pose().scale(1f).forward(far * 0.5f).up(down * 0.5f + bow), Ease.LINEAR).key(ticks, pose().forward(far).up(down).scale(0.75f), Ease.LINEAR)
                .during(0, ticks, pose().spin(90 * ticks).pitch(22 * ticks)), from, Spells.yawOf(level(way, new Vec3(0, 0, 1))), 0, 0);
        Later.times(sl, 1, 1, ticks - 1, i -> {
            double t = (i + 1.0) / ticks, high = t < 0.5 ? (down * 0.5 + bow) * 2 * t : down * 0.5 + bow + (down * 0.5 - bow) * (2 * t - 1);
            ParticleShapes.spawn(sl, tinted(MOTE, 210, LIGHT).lifetime(12, 6), from.add(way.x * t, high, way.z * t), Vec3.ZERO);
        });
    }

    /** A seed is thrown. */
    static void seedFlies(LivingEntity caster, ServerLevel sl, Vec3 to, int ticks) {
        Vec3 hand = caster.getEyePosition().add(Spells.flatLook(caster).scale(0.45)).add(Spells.rightOf(caster).scale(0.35)).add(0, -0.4, 0);
        int flies = Math.max(3, ticks);
        tumbles(sl, hand, to, 0.75f, flies);
        Later.run(sl, flies, () -> {
            ParticleShapes.burst(sl, SOIL, to, 4, 0.05, 0.14);
            ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), to, 5, 0.03, 0.1);
            leaves(sl, to, 2, 0.08);
        });
        play(sl, hand, "seed_flies", 0.7f, 1);
    }

    /** What a host carries, sent again every second: stage 0 a leaf behind the ear, 1 a sprout with roots over the shoulders, 2 a ripe fruit that moves. */
    static void carries(LivingEntity host, ServerLevel sl, int stage) {
        boolean four = squat(host);
        float w = 0.94f * wide(host), h = host.getBbHeight();
        ModelFx.Pose nape = pose().forward(four ? -0.12f * host.getBbWidth() : -host.getBbWidth() * 0.3f);
        double shoulders = four ? h * 0.98 : h * 0.78;
        if (stage <= 0) {
            float size = Mth.clamp(host.getBbWidth() * 1.1f, 0.5f, 1.6f);
            ParticleShapes.modelOnHead(sl, LEAF_EAR.scale(size).lifetime(26).fade(2, 3).key(0, pose().right(four ? 0.3f * host.getBbWidth() : 0.27f * size * 1.5f).forward(headAhead(host) - 0.05f).roll(24)).key(12, pose().roll(33).pitch(-5), Ease.IN_OUT).key(26, pose().roll(24).pitch(0), Ease.IN_OUT), host, -0.17 * size * 1.5, 0, 0, 0);
            return;
        }
        worn(sl, host, MANTLE.scale(w, Math.max(0.6f, 0.94f * tall(host)), four ? w * 1.2f : w).lifetime(26).fade(3, 3).key(0, pose()).key(13, pose().scale(1.025f), Ease.IN_OUT).key(26, pose().scale(1f), Ease.IN_OUT), shoulders);
        if (stage == 1) {
            float size = 0.7f * signSize(host);
            worn(sl, host, BUD.scale(size).lifetime(26).fade(3, 3).key(0, nape.pitch(four ? 0 : -16).frame(0)).key(9, pose().frame(1).roll(3), Ease.OUT).key(26, pose().frame(0).roll(0), Ease.IN_OUT), shoulders + 0.1);
        } else {
            float size = 0.62f * Mth.clamp((float) Math.sqrt(wide(host) * tall(host)), 0.8f, 3f);
            ModelFx fruit = FRUIT.scale(size).lifetime(26).fade(3, 3).key(0, pose().forward(four ? -0.1f * host.getBbWidth() : -host.getBbWidth() * 0.3f - 0.34f * size).frame(0).pitch(four ? 0 : -9));
            worn(sl, host, fruit.key(4, pose().frame(0)).key(8, pose().frame(1).roll(2.5f), Ease.OUT_BACK).key(13, pose().frame(0.1f), Ease.IN_OUT).key(17, pose().frame(2).roll(-3), Ease.OUT_BACK).key(23, pose().frame(0).roll(0), Ease.IN_OUT), four ? h * 0.92 : h * 0.42);
            ParticleShapes.spawn(sl, tinted(MOTE, 210, LIGHT), host.position().add(0, shoulders * 0.9, 0).add(Spells.flatLook(host).scale(four ? 0 : -host.getBbWidth() * 0.75)).add(SpellFx.jitter(0.25)), new Vec3(0, 0.03, 0));
        }
        for (int side = -1; side <= 1; side += 2)                                              // before their own eyes only two roots, low at the sides
            inView(host, CLAW.scale(0.2f).lifetime(26).fade(3, 3).key(0, pose().forward(0.75f).right(0.74f * side).up(-0.62f).yaw(-40 * side).roll(-22 * side).frame(1.4f)).key(13, pose().frame(1.7f), Ease.IN_OUT).key(26, pose().frame(1.4f), Ease.IN_OUT));
    }

    /** A seed is burned or washed out: a shrivelled sprout lets go and falls. */
    static void seedDies(LivingEntity host, ServerLevel sl) {
        Vec3 at = host.position().add(0, host.getBbHeight() * 0.8, 0);
        ParticleShapes.model(sl, TORN_ROOT.color(0xFFA08870).scale(0.6f).lifetime(22).fade(0, 9).key(0, pose().roll(0)).key(6, pose().up(0.35f).right(0.4f).roll(60), Ease.OUT).key(20, pose().up(-host.getBbHeight() * 0.72f).right(0.75f).roll(220).scale(0.8f), Ease.IN), at, host.getYRot() + 180, 0, 0);
        ParticleShapes.burst(sl, DEAD_LEAF, at, 6, 0.04, 0.12);
        ParticleShapes.burst(sl, tinted(PUFF, 150, SMOKE).size(0.1f).endSize(0.3f), at, 4, 0.02, 0.06);
        play(sl, at, "seed_dies", 0.6f, 1);
    }

    /** A seed leaps over to somebody else. */
    static void seedLeaps(Vec3 from, LivingEntity to, ServerLevel sl) {
        Vec3 there = to.position().add(0, to.getBbHeight() * 0.8, 0);
        tumbles(sl, from, there, 0.65f, 9);
        ParticleShapes.burst(sl, tinted(MOTE, 230, LIGHT), from, 5, 0.03, 0.1);
        Later.run(sl, 9, () -> {
            leaves(sl, there, 3, 0.08);
            ParticleShapes.burst(sl, tinted(MOTE, 230, LIGHT), there, 4, 0.03, 0.08);
        });
        play(sl, from, "seed_leaps", 0.6f, 1);
    }

    /** The fruit opens and a child stands there, in its light. */
    static void born(LivingEntity child, ServerLevel sl, Vec3 from) {
        Vec3 ground = floor(sl, from);
        float size = Mth.clamp(Math.max(child.getBbHeight() * 1.1f, child.getBbWidth() * 1.6f), 1.2f, 4.5f);
        fruit(sl, ground, child.getYRot(), size, 9, 44);
        Later.run(sl, 10, () -> {
            spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).lifetime(20), ground, 0.4, 1.3 * size);
            spreading(sl, ROUND_LIGHT.color(tint(230, LIGHT)).width(0.6f).lifetime(16), ground, 0.3, 1.6 * size);
            petals(sl, ground.add(0, 0.7 * size, 0), ROSE, 8, 0.2);
            leaves(sl, ground.add(0, 0.6 * size, 0), 7, 0.2);
        });
        Later.times(sl, 14, 3, 6, i -> ParticleShapes.spawn(sl, FLUFF, ground.add(around(sl.getRandom(), 0.5 * size, 0.4)), new Vec3(0, 0.04, 0)));
        if (child.level() == sl) worn(sl, child, fitted(RIBBON.color(tint(210, LIGHT)), child, 1.05f).delay(12).lifetime(30).fade(4, 10).key(0, pose().up(-0.7f)).key(30, pose().up(0.3f).spin(240), Ease.OUT), 0);
        play(sl, ground.add(0, 0.6, 0), "born", 1.1f, 1);
    }

    /** The sprig of two leaves on a child's head, sent again every 5 seconds. */
    static void sprig(LivingEntity child, ServerLevel sl) {
        float size = Mth.clamp(child.getBbWidth() * 1.25f, 0.6f, 2.2f);
        int turn = (int) (sl.getGameTime() / 100 % 2);
        ParticleShapes.modelOnHead(sl, SPRIG.tag(SPRIG_TAG + turn).scale(size).lifetime(116).fade(0, 6).key(0, pose().forward(headAhead(child)).frame(0)).key(26, pose().frame(1).roll(4), Ease.IN_OUT).key(54, pose().frame(0).roll(-3), Ease.IN_OUT).key(82, pose().frame(0.8f).roll(3), Ease.IN_OUT).key(110, pose().frame(0).roll(0), Ease.IN_OUT), child, 0, 0, 0, 0);
        Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, child, SPRIG_TAG + (1 - turn)));
    }

    /** It is grown up: a blossom opens between the leaves, light winds round it. */
    static void grownUp(LivingEntity child, ServerLevel sl) {
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, child, SPRIG_TAG + turn);
        float size = Mth.clamp(child.getBbWidth() * 1.45f, 0.75f, 2.6f);
        ParticleShapes.modelOnHead(sl, SPRIG_GROWN.scale(size).lifetime(100).fade(0, 10).key(0, pose().forward(headAhead(child)).scale(0.6f).frame(0)).key(7, pose().scale(1.3f).frame(1), Ease.OUT_BACK).key(14, pose().scale(1f).frame(0.3f), Ease.IN_OUT).key(60, pose().frame(1), Ease.IN_OUT).key(100, pose().frame(0), Ease.IN_OUT), child, 0, 0, 0, 0);
        worn(sl, child, fitted(RIBBON.color(tint(215, LIGHT)), child, 1.1f).lifetime(28).fade(3, 9).key(0, pose().up(-0.7f)).key(28, pose().up(0.4f).spin(300), Ease.OUT), 0);
        birthLight(sl, child.position().add(0, child.getBbHeight() + 0.35, 0), 1.7f, 26, 5);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.45f).lifetime(18), child.position(), 0.3, 1.8);
        petals(sl, child.position().add(0, child.getBbHeight() + 0.3, 0), EGGSHELL, 9, 0.14);
        play(sl, chest(child), "grown_up", 0.9f, 1);
    }

    /** It falls: its leaves wither, and its life goes back to where it came from. */
    static void childFalls(LivingEntity child, LivingEntity parent, ServerLevel sl) {
        Vec3 at = child.position().add(0, child.getBbHeight() * 0.7, 0);
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, child, SPRIG_TAG + turn);
        ParticleShapes.model(sl, SPRIG.color(0xFFC8B088).scale(0.9f).lifetime(26).fade(0, 10).key(0, pose().up(0.25f)).key(8, pose().up(0.4f).roll(-20), Ease.OUT).key(24, pose().up(-child.getBbHeight() * 0.65f).roll(80).right(0.25f), Ease.IN), at, child.getYRot(), 0, 0);
        ParticleShapes.burst(sl, DEAD_LEAF, at, 8, 0.05, 0.15);
        ParticleShapes.burst(sl, SHELL, at, 5, 0.05, 0.16);
        for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, tinted(GHOST, 180, LIGHT), at.add(SpellFx.jitter(0.25)), new Vec3(0, 0.04, 0));
        if (parent != null && parent.level() == sl) Later.run(sl, 6, () -> drawn(sl, at, parent, LIGHT, 4, 0.2f, 12));
        play(sl, at, "child_falls", 0.9f, 1);
    }

    /** The body of a Thornling: a quick little thing of roots, over an invisible mob, for that long. */
    static void thornling(LivingEntity one, ServerLevel sl, int ticks) {
        float size = Math.max(0.5f, one.getBbWidth() * 1.15f);
        ModelFx look = THORNLING.scale(size).shownWhileHidden();
        keep(sl, one, FIGURE_TAG, ticks, WALKS, 0, (from, life) -> walks(one) ? rounds(look, 4, 10, life)
                : look.key(0, pose().frame(0)).key(6, pose().frame(0.5f).pitch(3), Ease.IN_OUT).key(18, pose().frame(0).pitch(-2), Ease.IN_OUT).key(26, pose().frame(0.35f).yaw(9), Ease.OUT).key(40, pose().frame(0).yaw(0).pitch(0), Ease.IN_OUT));
    }

    /** A second heart beats in a friend, once every 2 seconds: a pod in a wreath of leaves, light in its crack. "ripe": it is ready. */
    static void secondHeart(LivingEntity one, ServerLevel sl, boolean ripe) {
        float size = 0.46f * signSize(one);
        ModelFx pod = (ripe ? HEART : HEART_YOUNG).scale(size).lifetime(44).fade(3, 4).key(0, before(one, 0.06f).frame(0));
        for (int beat : new int[]{3, 9}) pod = pod.during(beat, beat + 2, pose().frame(1).scale(1.1f), Ease.OUT).during(beat + 2, beat + 6, pose().frame(0).scale(1f), Ease.IN_OUT);
        worn(sl, one, pod, chestHigh(one));
        if (ripe) {
            Vec3 out = outward(one).scale(squat(one) ? 0.15 : one.getBbWidth() / 2 + 0.12);
            Later.times(sl, 3, 6, 2, i -> ParticleShapes.spawn(sl, tinted(MOTE, 200, LIGHT).size(0.11f), one.position().add(0, chestHigh(one), 0).add(out), new Vec3(0, 0.03, 0)));
            inView(one, HEART.scale(0.12f).lifetime(20).fade(4, 7).key(0, pose().forward(0.9f).right(-0.78f).up(-0.46f).yaw(180).frame(0)).during(3, 5, pose().frame(1), Ease.OUT).during(5, 9, pose().frame(0)).during(9, 11, pose().frame(1), Ease.OUT).during(11, 15, pose().frame(0)));
        }
        play(sl, chest(one), "second_heart", 0.35f, ripe ? 1 : 1.15f);
    }

    /** It takes the killing blow for them: great leaves close over the body, light breaks out of them, they burst. */
    static void heartTakes(LivingEntity one, ServerLevel sl) {
        worn(sl, one, fitted(HUSKS, one, 1.05f).lifetime(32).fade(1, 6).key(0, pose().frame(0)).key(6, pose().frame(2), Ease.IN).key(9, pose().scale(0.95f), Ease.OUT).key(20, pose().scale(1.03f).frame(2), Ease.IN_OUT).key(24, pose().scale(0.97f)).key(32, pose().frame(0).scale(1.25f), Ease.OUT), 0);
        worn(sl, one, HEART.scale(0.8f * signSize(one)).lifetime(25).fade(1, 3).key(0, before(one, 0.35f).frame(0).scale(0.5f)).key(6, pose().scale(1.1f).frame(1), Ease.OUT_BACK).key(20, pose().scale(0.9f).frame(0), Ease.IN_OUT).key(25, pose().scale(1.7f).frame(1), Ease.IN), chestHigh(one));
        Later.run(sl, 24, () -> {
            Vec3 at = chest(one);
            birthLight(sl, at, 3.2f * signSize(one), 26, 0);
            lightInView(one, 26);
            Vec3 low = one.position().add(0, one.getBbHeight() * 0.42, 0);
            leaves(sl, low, 16, 0.32);
            petals(sl, low, LIGHT, 10, 0.26);
            ParticleShapes.burst(sl, SHELL, low, 8, 0.12, 0.3);
            spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.5f).lifetime(16), one.position(), 0.4, 2.6);
        });
        inView(one, HUSKS.scale(0.62f).lifetime(26).fade(3, 6).key(0, pose().up(-0.95f).frame(0)).key(6, pose().frame(0.8f), Ease.IN).key(26, pose().frame(0).scale(1.2f), Ease.IN_OUT));
        play(sl, chest(one), "heart_takes", 1.1f, 1);
    }

    // =========================
    // What is sown in wood and ground
    // =========================

    /** The two sides of a tree its ears are on: free ones, always the same for the same tree. */
    private static List<Direction> sides(ServerLevel sl, BlockPos pos) {
        List<Direction> free = Direction.Plane.HORIZONTAL.stream().filter(side -> sl.getBlockState(pos.relative(side)).getCollisionShape(sl, pos.relative(side)).isEmpty()).toList();
        if (free.size() < 2) return free;
        int first = (int) Math.floorMod(pos.asLong() * 31, (long) free.size());
        return List.of(free.get(first), free.get((first + free.size() / 2) % free.size()));
    }

    /** Where something hangs on the bark on that side: a little out of the middle, always the same for the same tree. */
    private static Vec3 bark(BlockPos pos, Direction side, double high) {
        return Vec3.atBottomCenterOf(pos).add(side.getStepX() * 0.5, high, side.getStepZ() * 0.5);
    }

    private static String earTag(BlockPos pos) {
        return "cp_ear_" + pos.asLong();
    }

    /** A tree listens: sent every 5 seconds. Ears stand in its bark, and turn a little. */
    static void treeListens(ServerLevel sl, BlockPos pos) {
        ParticleShapes.clearModels(sl, Vec3.atCenterOf(pos), earTag(pos));
        for (Direction side : sides(sl, pos))
            ParticleShapes.model(sl, EAR.tag(earTag(pos)).scale(0.74f).lifetime(104).fade(0, 3).key(0, pose().frame(0)).key(22, pose().frame(0)).key(30, pose().frame(0.8f).roll(4), Ease.OUT).key(48, pose().frame(0.6f)).key(62, pose().frame(0).roll(0), Ease.IN_OUT).key(80, pose().roll(-3), Ease.IN_OUT).key(100, pose().roll(0), Ease.IN_OUT),
                    bark(pos, side, 0.55), side.toYRot(), 0, 0);
    }

    /** It has heard someone: its ears prick up; the owner alone sees a trail of light to who it was, and an eye over them. */
    static void treeHears(ServerPlayer owner, ServerLevel sl, BlockPos pos, LivingEntity who) {
        ParticleShapes.clearModels(sl, Vec3.atCenterOf(pos), earTag(pos));
        for (Direction side : sides(sl, pos))
            ParticleShapes.model(sl, EAR.tag(earTag(pos)).scale(0.74f).lifetime(104).fade(0, 3).key(0, pose().frame(0)).key(3, pose().frame(2).scale(1.18f), Ease.OUT_BACK).key(7, pose().frame(1.4f).scale(1.05f)).key(10, pose().frame(2)).key(13, pose().frame(1.5f)).key(16, pose().frame(2)).key(60, pose().frame(1.8f).scale(1f), Ease.IN_OUT).key(80, pose().frame(0), Ease.IN_OUT),
                    bark(pos, side, 0.55), side.toYRot(), 0, 0);
        Vec3 from = Vec3.atCenterOf(pos), way = who.getEyePosition().subtract(from);
        int dots = Mth.clamp((int) way.length(), 4, 20);
        for (int i = 1; i <= dots; i++) ParticleShapes.spawnFor(owner, tinted(MOTE, 220, LIGHT).gravity(0).lifetime(12 + 2 * i), from.add(way.scale(i / (dots + 1.0))).add(0, Math.sin(Math.PI * i / dots) * 0.6, 0), way.normalize().scale(0.03));
        ParticleShapes.modelOnFor(owner, KNOT_EYE.scale(0.8f * signSize(who)).lifetime(50).fade(2, 8).key(0, pose().scale(0.3f).frame(1)).key(5, pose().scale(1f), Ease.OUT_BACK).key(9, pose().frame(0), Ease.OUT).key(28, pose().frame(0)).key(30, pose().frame(1)).key(33, pose().frame(0)), who, over(who, 0.5), yawToward(owner, who.position()), 0, 0);
        play(sl, from, "tree_hears", 0.6f, 1);
    }

    /** A nest grows in the ground, 0 to 1: sent every 2 seconds under its id. Roots break out, twigs are laid in, a light begins in it. */
    static void nest(ServerLevel sl, Vec3 at, float grown, UUID id) {
        Float before = GROWN.put(id, grown);
        String tag = relay(sl, at, "cp_nest_", id);
        float from = 3 * (before == null ? 0 : before), to = 3 * grown;
        ModelFx nest = NEST.tag(tag).scale(0.8f).lifetime(48).fade(0, 3).key(0, pose().frame(from)).key(30, pose().frame(to), Ease.IN_OUT);
        ParticleShapes.model(sl, before == null ? NEST.tag(tag).scale(0.8f).lifetime(48).fade(0, 3).key(0, pose().scale(0.3f).up(-0.2f)).key(9, pose().scale(1f).up(0), Ease.OUT_BACK) : nest, at, 0, 0, 0);
        if (before == null) {
            ParticleShapes.burst(sl, SOIL, at.add(0, 0.1, 0), 9, 0.06, 0.2);
            play(sl, at, "nest", 0.6f, 1);
        }
        if (grown > 0.35f) facing(sl, NEST_LIGHT.color(tint((int) (60 + 150 * grown), LIGHT)).tag(tag).scale(0.35f + 0.35f * grown).lifetime(46).fade(6, 6).key(0, pose().scale(0.85f)).key(20, pose().scale(1.08f), Ease.IN_OUT).key(44, pose().scale(0.85f), Ease.IN_OUT), at.add(0, 0.3, 0));
        ParticleShapes.spawn(sl, tinted(MOTE, 200, LIGHT), at.add(SpellFx.jitter(0.3)).add(0, 0.3, 0), new Vec3(0, 0.025, 0));
    }

    /** It is there to be taken: a star rises out of it, the nest shrinks to what one can carry. */
    static void nestReady(ServerLevel sl, Vec3 at, UUID id) {
        relayEnds(sl, at, "cp_nest_", id);
        ParticleShapes.model(sl, NEST.scale(0.8f).lifetime(30).fade(0, 8).key(0, pose().frame(3)).key(6, pose().scale(1.12f).frame(3), Ease.OUT_BACK).key(14, pose().scale(1f)).key(30, pose().scale(0.35f).up(0.1f), Ease.IN), at, 0, 0, 0);
        birthLight(sl, at.add(0, 0.55, 0), 2.2f, 30, 2);
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.4f).lifetime(18), at, 0.3, 1.5);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, FLUFF, at.add(around(sl.getRandom(), 0.3, 0.35)), around(sl.getRandom(), 0.04, 0.05));
        play(sl, at, "nest_ready", 0.9f, 1);
    }

    /** Harvest: a wave outward that calls on every seed. Roots break out of the ground where it passes. */
    static void harvest(LivingEntity caster, ServerLevel sl, double radius) {
        Vec3 feet = caster.position();
        int runs = Mth.clamp((int) (radius * 0.8), 16, 38), fronts = 4;
        for (int i = 0; i < 2; i++) spreading(sl, (i == 0 ? ROUND_LEAVES.color(0xFFFFFFFF) : ROUND_LIGHT.color(tint(230, LIGHT))).width(1.0f + 0.5f * i).delay(3 * i).lifetime(runs), feet, 0.8, radius);
        spreading(sl, ROUND_SMOKE.color(tint(170, 0x8F7A5E)).width(1.6f).lifetime(runs), feet, 0.6, radius);
        for (int i = 0; i < fronts; i++) {
            double r = 2 + 3.2 * i;
            if (r < radius) clawRing(sl, feet, r, 0.9f + 0.2f * i, 6 + 2 * i, 20, (int) (runs * r / radius * 0.55) + i);
        }
        RandomSource random = sl.getRandom();
        Later.times(sl, 6, 2, 10, i -> {                                                      // farther out only leaves and light: here and there
            Vec3 spot = floor(sl, feet.add(around(random, Math.min(radius, 6 + (radius - 6) * i / 10.0), 0)));
            leaves(sl, spot.add(0, 0.4, 0), 3, 0.16);
            ParticleShapes.spawn(sl, tinted(MOTE, 230, LIGHT), spot.add(0, 0.3, 0), new Vec3(0, 0.07, 0));
        });
        birthLight(sl, feet.add(0, 0.5, 0), 3f, 18, 0);
        play(sl, feet, "harvest", 1.2f, 1);
    }

    /** A seed is torn out of its host and dissolves in light. "sprout": it had roots already, they come out with it. */
    static void tornOut(LivingEntity host, ServerLevel sl, boolean sprout) {
        Vec3 at = host.position().add(0, host.getBbHeight() * 0.8, 0);
        ParticleShapes.model(sl, (sprout ? TORN_ROOT : SEED).scale(sprout ? 1.05f * signSize(host) : 0.75f).lifetime(24).fade(0, 7).key(0, pose().scale(0.5f).up(-0.3f)).key(5, pose().scale(0.95f).up(0.05f), Ease.IN).key(10, pose().up(0.9f).scale(1f).roll(14), Ease.OUT_BACK).key(16, pose().up(1.0f).roll(-8)).key(24, pose().up(1.35f).scale(0.4f).spin(200), Ease.IN), at, host.getYRot(), 0, 0);
        Later.run(sl, 5, () -> {
            ParticleShapes.burst(sl, sprout ? TWIG : SOIL, at, sprout ? 7 : 3, 0.08, 0.22);
            leaves(sl, at, sprout ? 5 : 2, 0.16);
        });
        birthLight(sl, at.add(0, 1.05, 0), sprout ? 1.9f : 1.2f, 16, 12);
        Later.run(sl, 20, () -> ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), at.add(0, 1.2, 0), 8, 0.04, 0.12));
        play(sl, at, sprout ? "torn_out_1" : "torn_out_0", 0.9f, 1);
    }

    // =========================
    // Life that is given
    // =========================

    /** Life is given to one (a friend, a child, the caster): light winds up round them and flowers spring up at their feet. */
    static void bestow(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        if (caster != one) drawn(sl, hand(caster), one, LIGHT, 4, 0.2f, 9);
        int comes = caster == one ? 0 : 7;
        worn(sl, one, fitted(RIBBON.color(tint(230, LIGHT)), one, 1.05f).delay(comes).lifetime(28).fade(3, 9).key(0, pose().up(-0.8f)).key(28, pose().up(0.35f).spin(300), Ease.OUT), 0);
        worn(sl, one, fitted(RIBBON.color(tint(190, EGGSHELL)), one, 1.2f).delay(comes + 3).lifetime(28).fade(3, 9).key(0, pose().up(-0.9f).spin(150)).key(28, pose().up(0.3f).spin(420), Ease.OUT), 0);
        for (int side = -1; side <= 1; side += 2)
            inView(one, BLOOMS.get(side < 0 ? 0 : 1).model.scale(0.3f).delay(comes + 2).lifetime(42).fade(2, 12).key(0, pose().forward(0.85f).right(0.84f * side).up(-0.95f).scale(0.3f).roll(-14 * side)).key(12, pose().up(-0.68f).scale(1f), Ease.OUT_BACK).key(42, pose().up(-0.72f).roll(-8 * side), Ease.IN_OUT)
                    .during(0, 14, pose().frame(3)));
        double wide = 0.55 + one.getBbWidth() * 0.6;
        for (int i = 0; i < 7; i++) {
            Bloom kind = BLOOMS.get(i % BLOOMS.size());
            blossom(sl, floor(sl, one.position().add(Vec3.directionFromRotation(0, i * 51 + 20).scale(wide * (0.9 + 0.2 * (i % 2))))), kind.model, 0.55f, 46 + 3 * i, comes + 2 + i);
        }
        Later.times(sl, comes + 4, 2, 7, i -> {
            ParticleShapes.spawn(sl, tinted(MOTE, 235, LIGHT), one.position().add(around(sl.getRandom(), wide * 0.8, 0.2 + 0.18 * i)), new Vec3(0, 0.05, 0));
            ParticleShapes.spawn(sl, tinted(PETAL, 255, BLOOMS.get(i % BLOOMS.size()).petals).gravity(-0.02f), one.position().add(around(sl.getRandom(), wide, 0.2)), new Vec3(0, 0.05, 0));
        });
        play(sl, chest(one), "bestow", 0.9f, 1);
    }

    /** It burns the undead: so much life is a fire to them. */
    static void bestowBurns(LivingEntity target, ServerLevel sl) {
        float w = target.getBbWidth() * 1.8f, h = target.getBbHeight();
        worn(sl, target, rounds(FLAME_LIFE.scale(w, h, w).lifetime(26).fade(1, 8), 4, 13, 26).key(0, pose().scale(0.3f)).key(5, pose().scale(1.12f), Ease.OUT_BACK).key(16, pose().scale(1f)).key(26, pose().scale(0.4f), Ease.IN), 0);
        birthLight(sl, chest(target), 2.4f * signSize(target), 18, 0);
        ParticleShapes.burst(sl, SUN, chest(target), 9, 0.06, 0.2);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, tinted(PUFF, 170, SMOKE).size(0.14f).endSize(0.4f), target.position().add(0, target.getBbHeight(), 0).add(SpellFx.jitter(0.3)), new Vec3(0, 0.05, 0));
        burningInView(target, FLAME_LIFE, 24);
        play(sl, chest(target), "bestow_burns", 1, 1);
    }

    /** Plants around stand in bloom: flowers of four kinds spring up, from the middle outward. */
    static void blooms(ServerLevel sl, Vec3 at, double radius) {
        RandomSource random = sl.getRandom();
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.6f).lifetime(18), at, 0.5, radius);
        spreading(sl, ROUND_LIGHT.color(tint(200, LIGHT)).width(0.7f).delay(2).lifetime(18), at, 0.4, radius);
        int count = Mth.clamp((int) (radius * 3), 8, 26);
        for (int i = 0; i < count; i++) {
            Vec3 out = within(random, radius);
            Bloom kind = BLOOMS.get(i % BLOOMS.size());
            int late = (int) (14 * out.length() / Math.max(1, radius));
            Vec3 spot = floor(sl, at.add(out));
            blossom(sl, spot, kind.model, 0.6f + 0.4f * random.nextFloat(), 70 + random.nextInt(40), late);
            if (i % 3 == 0) Later.run(sl, late + 10, () -> petals(sl, spot.add(0, 0.6, 0), kind.petals, 3, 0.07));
        }
        play(sl, at, "blooms", 0.8f, 1);
    }

    /** Surgery: steady hands, for that long. Two pale hands sew the air before the body; needle, scissors and a spool of light hang ready. A friend is closed, a foe is opened. */
    static void surgery(LivingEntity caster, LivingEntity target, ServerLevel sl, int ticks, boolean friend) {
        float yaw = Spells.yawOf(level(target.position().subtract(caster.position()), Spells.flatLook(caster))), size = 0.42f * signSize(target);
        boolean four = squat(target);                                                          // what goes on four legs is sewn over its back
        double high = four ? target.getBbHeight() + 0.32 : target.getBbHeight() * 0.62, skinAt = four ? 0.05 : target.getBbWidth() / 2 + 0.05;
        float near = four ? 0.42f : target.getBbWidth() / 2 + 0.42f;
        for (int side = -1; side <= 1; side += 2) {
            ModelFx hand = (side > 0 ? PALE_HAND.scale(size) : PALE_HAND.scale(-size, size, size)).unseenByWearer().lifetime(ticks).fade(4, 6).key(0, pose().forward(-near - 0.3f).right(0.34f * side).up(-0.45f).pitch(62).frame(1.4f)).key(6, pose().forward(-near).right(0.2f * side).up(-0.2f), Ease.OUT);
            for (int at = 6; at + 8 <= ticks - 4; at += 8) {
                boolean pulls = (at / 8 + (side > 0 ? 1 : 0)) % 2 == 0;
                hand = hand.key(at + 4, pose().up(pulls ? 0.12f : -0.24f).right((pulls ? 0.34f : 0.14f) * side).frame(pulls ? 2.4f : 1.5f), Ease.IN_OUT).key(at + 8, pose().up(-0.2f).right(0.2f * side).frame(1.6f), Ease.IN_OUT);
            }
            ParticleShapes.modelOn(sl, hand, target, new Vec3(0, high, 0), yaw, 0, 0);
        }
        ModelFx[] tools = {friend ? NEEDLE : SCISSORS, friend ? SPOOL : NEEDLE, friend ? SCISSORS : SPOOL};
        for (int i = 0; i < tools.length; i++) {
            float aside = (i - 1) * 0.6f;
            ModelFx tool = tools[i].unseenByWearer().scale(0.5f * signSize(target)).delay(2 * i).lifetime(ticks - 2 * i).fade(3, 6).key(0, pose().forward(-near + 0.1f).right(aside).up(0.75f).scale(0.3f)).key(6, pose().scale(1f).up(0.55f + (i == 1 ? 0.18f : 0)), Ease.OUT_BACK);
            ParticleShapes.modelOn(sl, i == 0 && !friend ? tool.during(8, 10, pose().frame(1)).during(12, 13, pose().frame(0)).during(18, 20, pose().frame(1)).during(22, 23, pose().frame(0)) : tool.during(6, ticks, pose().spin(70).up(0.62f), Ease.IN_OUT), target, new Vec3(0, high, 0), yaw, 0, 0);
        }
        Vec3 toCaster = Vec3.directionFromRotation(0, yaw + 180), right = Vec3.directionFromRotation(0, yaw + 90);
        Later.times(sl, 6, 6, Math.max(1, (ticks - 8) / 6), i -> {
            if (!target.isAlive() || target.level() != sl) return;
            Vec3 skin = target.position().add(0, high, 0).add(toCaster.scale(skinAt));
            double y = 0.22 - 0.09 * i;
            thread(sl, skin.add(right.scale(-0.14)).add(0, y, 0), skin.add(right.scale(0.14)).add(0, y - 0.1, 0), friend ? LIGHT : BLOOD, 0.07f, 16);
            thread(sl, skin.add(right.scale(0.14)).add(0, y - 0.1, 0), skin.add(toCaster.scale(0.4)).add(right.scale(i % 2 == 0 ? 0.3 : -0.3)).add(0, 0.25, 0), friend ? LIGHT : BLOOD, 0.05f, 9);
            ParticleShapes.spawn(sl, tinted(GLINT, 230, friend ? LIGHT : STEEL).size(0.12f), skin.add(0, y, 0), Vec3.ZERO);
        });
        play(sl, target.position().add(0, high, 0), "surgery", 0.8f, 1);
    }

    /** It is done: a seam of light closes on a friend; on a foe it tears open. */
    static void surgeryDone(LivingEntity target, ServerLevel sl, boolean friend) {
        ModelFx.Pose there = before(target, 0.05f);
        double high = chestHigh(target);
        ModelFx seam = SEAM.color(tint(255, friend ? 0xF4FFC4 : BLOOD)).scale(0.75f * signSize(target)).lifetime(friend ? 40 : 14).fade(1, friend ? 12 : 3);
        worn(sl, target, friend ? seam.key(0, there.scale(1.3f)).key(5, pose().scale(0.95f), Ease.IN).key(9, pose().scale(1f), Ease.OUT) : seam.key(0, there).key(6, pose().roll(8)).key(10, pose().roll(-10).scale(1.1f)).key(14, pose().scale(1.5f), Ease.IN), high);
        Later.run(sl, friend ? 5 : 12, () -> {
            Vec3 at = chest(target);
            if (friend) {
                ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), at, 9, 0.05, 0.14);
                petals(sl, at, EGGSHELL, 5, 0.12);
            } else {
                openWound(target, sl);
                ParticleShapes.burst(sl, STRAND.color(tint(255, BLOOD)).endColor(tint(0, BLOOD)), at, 7, 0.07, 0.2);
                ParticleShapes.burst(sl, SHARD, at, 6, 0.08, 0.22);
            }
        });
        play(sl, chest(target), friend ? "surgery_done_0" : "surgery_done_1", 0.9f, 1);
    }

    /** Someone who should be dead stands on for that long: threads from above hold them up by shoulders and hands. */
    static void standsOn(LivingEntity one, ServerLevel sl, int ticks) {
        float w = one.getBbWidth(), h = one.getBbHeight();
        for (int i = 0; i < 4; i++) {
            int k = i, side = i % 2 == 0 ? -1 : 1;
            boolean shoulder = i < 2;
            double high = h * (shoulder ? 0.8 : 0.5);
            keep(sl, one, TIES_TAG + k, ticks, WORN, high, (from, life) -> {
                ModelFx tie = TIE.color(0xFFFFFFFF).scale(1, 0.9f, 1);
                ModelFx.Pose at = pose().right(side * w * (shoulder ? 0.42f : 0.62f)).forward(shoulder ? 0 : 0.14f);
                return from == 0 ? tie.key(0, at.up(2.5f)).key(6 + k, pose().up(-0.05f), Ease.IN).key(10 + k, pose().up(0.12f), Ease.OUT).key(55, pose().up(0.05f).roll(side * 1.2f), Ease.IN_OUT).key(100, pose().up(0.12f).roll(0), Ease.IN_OUT)
                        : tie.key(0, at.up(0.12f)).key(50, pose().up(0.05f).roll(side * 1.2f), Ease.IN_OUT).key(100, pose().up(0.12f).roll(0), Ease.IN_OUT);
            });
            if (shoulder) inView(one, TIE.color(tint(220, 0xFFFFFF)).scale(0.4f).lifetime(ticks).fade(4, 10).key(0, pose().forward(0.95f).right(0.72f * side).up(0.95f)).key(8, pose().up(0.24f), Ease.OUT_BACK));
        }
        worn(sl, one, SEAM.color(tint(255, LIGHT)).scale(0.6f * signSize(one)).delay(6).lifetime(Math.max(10, ticks - 6)).fade(4, 10).key(0, before(one, 0.05f)), chestHigh(one));
        birthLight(sl, chest(one), 2.2f, 16, 4);
        play(sl, chest(one), "stands_on", 1, 1);
    }

    // =========================
    // Merge: into the wood and out of it
    // =========================

    /** The side of a block that somebody stands before. */
    private static Direction sideFor(LivingEntity one, BlockPos pos) {
        Vec3 way = one.position().subtract(Vec3.atBottomCenterOf(pos));
        return Math.abs(way.x) > Math.abs(way.z) ? way.x > 0 ? Direction.EAST : Direction.WEST : way.z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /** The bark rolls aside like two curtains, light behind it, and closes again; rings run through the wood. */
    private static void opens(LivingEntity caster, ServerLevel sl, BlockPos pos, boolean in) {
        Direction side = sideFor(caster, pos);
        Vec3 out = new Vec3(side.getStepX(), 0, side.getStepZ()), face = Vec3.atBottomCenterOf(pos).add(out.scale(0.52));
        double feet = Math.max(face.y - 1, Math.min(face.y, caster.getY())) + 1;
        Vec3 middle = new Vec3(face.x, feet, face.z);
        ParticleShapes.model(sl, DOOR.lifetime(20).fade(1, 6).key(0, pose().frame(0).scale(0.9f)).key(6, pose().frame(2).scale(1f), Ease.OUT_BACK).key(11, pose().frame(1.9f)).key(17, pose().frame(0), Ease.IN).key(20, pose().scale(0.97f)), middle, side.toYRot(), 0, 0);
        ParticleShapes.model(sl, DOOR_LIGHT.color(tint(230, LIGHT)).lifetime(17).fade(4, 5).key(0, pose().forward(0.03f).scale(0.6f)).key(6, pose().scale(1f), Ease.OUT), middle, side.toYRot(), 0, 0);
        for (int i = 0; i < 3; i++)
            ParticleShapes.model(sl, RIPPLE.color(tint(190 - 40 * i, 0xE8C48C)).scale(1.5f).delay((in ? 9 : 0) + 5 * i).lifetime(16).fade(2, 9).key(0, pose().forward(0.06f + 0.02f * i).scale(in ? 0.25f : 1.25f)).key(16, pose().scale(in ? 1.4f : 0.3f), Ease.OUT), middle, side.toYRot(), 0, 0);
        ParticleShapes.cone(sl, TWIG, middle, out, 110, 6, 0.06, 0.18);
        ParticleShapes.cone(sl, LEAF, middle, out, 120, 4, 0.05, 0.14);
    }

    /** They step into the wood. */
    static void mergeIn(LivingEntity caster, ServerLevel sl, BlockPos pos) {
        opens(caster, sl, pos, true);
        inView(caster, YEAR_RINGS.color(0x90FFFFFF).scale(1.05f).lifetime(26).fade(6, 8).key(0, pose().forward(1f).scale(1.7f)).key(12, pose().scale(1f).roll(8), Ease.OUT));
        play(sl, Vec3.atCenterOf(pos), "merge_in", 0.9f, 1);
    }

    /** They are in there: once a second. For themselves the rings of the trunk lie round their view; for all others there is a knot in the bark, and now and then it looks. */
    static void merged(LivingEntity caster, ServerLevel sl, BlockPos pos) {
        long now = sl.getGameTime() / 20;
        inView(caster, YEAR_RINGS.color(0x78FFFFFF).scale(1.05f).lifetime(27).fade(5, 5).key(0, pose().forward(1f).roll(now % 2 == 0 ? 8 : -4)).key(27, pose().roll(now % 2 == 0 ? -4 : 8).scale(1.03f), Ease.IN_OUT));
        if (now % 4 != 0) return;
        List<Direction> free = sides(sl, pos);
        if (free.isEmpty()) return;
        Direction side = free.get(sl.getRandom().nextInt(free.size()));
        ParticleShapes.model(sl, KNOT_EYE.unseenByWearer().scale(0.42f).lifetime(34).fade(6, 6).key(0, pose().frame(1)).key(8, pose().frame(1)).key(12, pose().frame(0), Ease.OUT).key(20, pose().frame(0)).key(23, pose().frame(1)).key(34, pose().frame(1)), bark(pos, side, 0.6), side.toYRot(), 0, 0);
    }

    /** Out of it again, their skin a shell for that long: plates of eggshell and bark that crack off at the end. */
    static void mergeOut(LivingEntity caster, ServerLevel sl, BlockPos pos, int ticks) {
        opens(caster, sl, pos, false);
        play(sl, Vec3.atCenterOf(pos), "merge_out", 0.9f, 1);
        if (ticks <= 0) return;
        keep(sl, caster, SHELL_TAG, ticks, WORN, 0, (from, life) -> {
            ModelFx shell = fitted(SHELL_SKIN, caster, 1.02f);
            if (from == 0) return shell.key(0, pose().frame(0.6f)).key(8, pose().frame(2), Ease.IN).key(11, pose().scale(1.03f), Ease.OUT).key(16, pose().scale(1f));
            return shell.key(0, pose().frame(2)).key(50, pose().scale(1.01f), Ease.IN_OUT).key(100, pose().scale(1f), Ease.IN_OUT);
        });
        Later.run(sl, ticks - 4, () -> {
            if (!caster.isAlive() || caster.level() != sl) return;
            for (int i = 0; i < 3; i++) ParticleShapes.burst(sl, i == 1 ? TWIG : SHELL, caster.position().add(0, caster.getBbHeight() * (0.25 + 0.3 * i), 0), 5, 0.06, 0.18);
        });
    }

    /** Vermin and mould boil up: once a second where it is, that wide. Patches swell, mushrooms shoot up, rats and fleas run through it. */
    static void teem(ServerLevel sl, Vec3 at, double radius) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 2; i++)
            ParticleShapes.model(sl, MOULD.color(tint(215, 0xFFFFFF)).scale((float) radius * (1.95f - 0.5f * i)).delay(6 * i).lifetime(34).fade(9, 12).key(0, pose().scale(0.86f).up(0)).key(34, pose().scale(1.04f), Ease.OUT), at.add(0, 0.03 + 0.012 * i, 0), random.nextFloat() * 360, 0, 0);
        for (int i = 0; i < 3 + (int) (radius / 2.5); i++) {
            Vec3 spot = floor(sl, at.add(within(random, radius * 0.85)));
            float size = 0.6f + 0.5f * random.nextFloat();
            ParticleShapes.model(sl, CAPS.scale(size).delay(3 * i).lifetime(30).fade(0, 5).key(0, pose().scale(0.3f).frame(0)).key(6, pose().scale(1f).frame(2), Ease.OUT_BACK).key(22, pose().frame(2)).key(30, pose().scale(0.5f).frame(1).roll(14), Ease.IN), spot, random.nextFloat() * 360, 0, 0);
            Later.run(sl, 3 * i + 8, () -> ParticleShapes.burst(sl, tinted(SPORE, 220, 0xB9C4A0), spot.add(0, 0.45 * size, 0), 3, 0.02, 0.06));
        }
        for (int i = 0; i < 2 + (int) (radius / 3); i++) {
            Vec3 start = around(random, radius * 0.95, 0), way = start.scale(-1).add(within(random, radius * 0.6));
            float far = (float) Math.min(way.length() * 1.6, radius * 1.8), size = 0.6f + 0.25f * random.nextFloat();
            ParticleShapes.model(sl, rounds(RAT.scale(size).delay(5 * i).lifetime(22).fade(2, 3), 4, 6, 22).key(0, pose().forward(0)).key(9, pose().forward(far * 0.4f).right(0.2f).yaw(10)).key(12, pose().forward(far * 0.46f).yaw(-8)).key(22, pose().forward(far).right(-0.15f)), floor(sl, at.add(start)), Spells.yawOf(level(way, new Vec3(0, 0, 1))), 0, 0);
        }
        for (int i = 0; i < 4; i++) {
            float leap = 0.35f + 0.5f * random.nextFloat(), far = 0.5f + 0.6f * random.nextFloat();
            ParticleShapes.model(sl, FLEA.scale(0.3f).delay(4 * i).lifetime(15).fade(1, 2).key(3, pose().forward(0)).key(8, pose().up(leap).forward(far * 0.5f).pitch(-20), Ease.OUT).key(13, pose().up(0).forward(far).pitch(15), Ease.IN).key(15, pose().pitch(0)), floor(sl, at.add(within(random, radius * 0.8))), random.nextFloat() * 360, 0, 0);
        }
        ParticleShapes.spawn(sl, tinted(PUFF, 90, 0x8E9A78).size(0.2f).endSize(0.6f), at.add(within(random, radius * 0.7)).add(0, 0.2, 0), new Vec3(0, 0.015, 0));
        play(sl, at, "teem", 0.5f, 1);
    }
}
