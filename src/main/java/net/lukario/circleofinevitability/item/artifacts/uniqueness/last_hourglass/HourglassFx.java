package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.SandBody;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;

/**
 * Everything The Last Hourglass looks and sounds like in the world (part 9): one method for each moment, called on the
 * server by the part whose moment it is. All of it is looks: nothing here hurts, moves or changes anyone, and a call
 * with null or on the client does nothing.
 *
 * It belongs to the Second Law Pathway and looks like its relative, made of its own things: grey living sand, old glass, black
 * bronze, clock hands. Ember is kept for the end (Midnight, Ragnarok, Certain Death), the one warm light for rested().
 *
 *   - Frequent moments (entropy, infected, windCarries, oneWay, shotSinks, the ash) are a few grains each, and never more than
 *     so often for one creature (rarely) or so many in one tick (few).
 *   - Big ones (unsealed, hourTurns, outbreak, collapse, oneVirus, Ragnarok) come in layers over one to five seconds. No call
 *     sends more than 300 particles and 40 models, whatever it is handed (long lists are cut at MOST_SHOWN): the largest are
 *     outbreak on 16 creatures (240) and the end of a Great Ragnarok (about 290, over two seconds). What goes on (a Great
 *     Ragnarok's 30 seconds) is about 2 particles a tick for each viewer.
 *   - What is seen meets its sound: the moments in them are listed at the top of sounds.py.
 *   - Only the holder sees and hears: certainDeathReady, slowStart, slowStartOver, ages, noHealing, spoils.
 *   - The sky and the air are HourglassSky's, bodies of sand are combat/SandBody's.
 *
 * Models: tools/model_gen/last_hourglass/fx.py says what each one is. Sounds: ModSounds.LAST_HOURGLASS ("last_hourglass.<name>",
 * tools/model_gen/last_hourglass/sounds.py); a name that is not there plays nothing. /hourglassfx plays them all
 * (HourglassFxPreview). Documented in docs/SEALED_ARTIFACTS.md (The Last Hourglass, "Looks and sounds").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassFx {

    // =========================
    // Numbers (looks only; the balance is HourglassTuning's)
    // =========================

    /** Of a list (the sick, the pack, the foes) only so many are drawn. */
    public static final int MOST_SHOWN = 16;
    /** How far the tolls, the horn and Ragnarok are heard (blocks). */
    private static final double HEARD = 48, HORN_HEARD = 96;
    /** The great clock: its size (6 blocks from middle to rim), how long it lies there, when the toll moves its hand. */
    private static final float CLOCK = 4.2f;
    private static final int CLOCK_TICKS = 110, TOLL = 12;
    /** When the bell tolls in the sound of each Hour, in ticks (sounds.py): one, two and three times, slower and slower. */
    private static final int[][] TOLLS = {{}, {0}, {0, 34}, {0, 46, 98}};
    /** The horn stands so far from whoever looks, so high, and is so large. */
    private static final double HORN_AWAY = 44, HORN_HIGH = 25;
    private static final float HORN = 15f;
    /** Of a tick: so many of these at most, all together. */
    private static final int MOST_INFECTED = 6, MOST_ASH = 6, MOST_CRUMBLES = 4, MOST_TAKEN = 16;
    /** A pillar of sand is this tall (blocks, at size 1). */
    private static final float PILLAR = 1.94f;
    /** A player's model is drawn this much smaller than 16 pixels to the block. */
    private static final float PERSON = 0.9375f;

    private static final int RUST = 0xFFB0683A;

    // =========================
    // Particles
    // =========================

    /** A grain of the grey sand: it falls and lies. */
    static final ParticleFx GRAIN = SandBody.GRAIN;
    /** Sand in the wind: it goes where it is sent and thins out. */
    static final ParticleFx BLOWN = GRAIN.gravity(0.02f).friction(0.92f).endColor(0x008C8A84).lifetime(24, 14);
    /** The living glint in it, a sick green-yellow. */
    static final ParticleFx LIVING = ParticleFx.of("fx/second_law/germ").color(0xE09DA36A).endColor(0x009DA36A).size(0.05f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(20, 12).gravity(-0.004f).friction(0.9f).spin(4f).randomRotation();
    static final ParticleFx DUST = ParticleFx.of("fx/second_law/dust").color(0x90B4B0A5).endColor(0x008C8A84).size(0.22f).endSize(0.55f).sizeRandom(0.4f)
            .lifetime(28, 14).gravity(-0.004f).friction(0.86f).spin(2f).randomRotation();
    static final ParticleFx ASH = HourglassSky.FALLING_ASH, FLYING_EMBER = HourglassSky.FALLING_EMBER.gravity(-0.02f).lifetime(28, 16);
    static final ParticleFx GLASS = ParticleFx.of("fx/sliver").color(0xF0DCE8EE).endColor(0x00DCE8EE).size(0.08f).endSize(0.04f).sizeRandom(0.5f)
            .lifetime(20, 12).gravity(0.3f).friction(0.94f).spin(24f).randomRotation().glow();
    static final ParticleFx FLAKE_OF_RUST = GRAIN.color(RUST).endColor(0x906A3A20);
    static final ParticleFx DOWN = ParticleFx.of("fx/chevron").color(0xE0C9C5BA).endColor(0x004A4843).size(0.12f).endSize(0.09f).lifetime(14, 2).gravity(0.12f).friction(0.9f);
    static final ParticleFx SPOILED = GRAIN.color(0xFF7F8450).endColor(0x804A4843);
    static final ParticleFx WARM = ParticleFx.of("fx/glow").color(0xD0FFE3AE).endColor(0x00FFC880).size(0.07f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(34, 16).gravity(-0.02f).friction(0.92f).glow();

    // =========================
    // Lines
    // =========================

    /** Sand carried from one to the other. */
    private static final SlashFx CARRIED = SlashFx.line("slash/streaks").color(0xC0B8B4A8).core(0x90DEDACD).translucent().width(0.28f).taper(SlashFx.Taper.COMET).lifetime(12).sweep(7);
    /** A thread of it that ties two together. */
    private static final SlashFx THREAD = SlashFx.line("slash/dashed_fine").color(0xD0C9C5BA).core(0).translucent().width(0.07f).taper(SlashFx.Taper.UNIFORM).lifetime(16).sweep(6);
    /** They turn on each other. */
    private static final SlashFx FEUD = SlashFx.line("slash/streaks").color(0xD0C8552B).core(0xA04A4843).translucent().width(0.16f).taper(SlashFx.Taper.COMET).lifetime(12).sweep(5);

    // =========================
    // Models (tools/model_gen/last_hourglass/fx.py says what each one is)
    // =========================

    // things to be read glow, so that they are seen at night too; sand that only lies or falls is as dark as the place it is in
    private static final ModelFx SHARDS = middle("glass_shards").frames(4).smooth().glow().seeThrough();
    private static final ModelFx WAVE = made("sand_wave").frames(3).smooth().glow().seeThrough(), RING = made("dust_ring").glow().unshaded().seeThrough();
    private static final ModelFx CLOCK_FACE = made("clock_face").glow().seeThrough(), CLOCK_HAND = made("clock_hand").glow();
    private static final ModelFx DIAL = middle("dial").frames(3).smooth().glow().seeThrough(), DIAL_HAND = middle("dial_hand").glow();
    private static final ModelFx SAND_GLASS = middle("sand_glass").frames(5).smooth().glow().seeThrough(), SHEET = middle("filed_sheet").glow().seeThrough();
    private static final ModelFx OBSOLETE = middle("stamp_obsolete").glow().seeThrough(), VOID = middle("stamp_void").glow().seeThrough();
    private static final ModelFx ARMS = made("sand_arms").frames(4).smooth(), HEAP = made("sand_heap").frames(3).smooth();
    private static final ModelFx FIGURE = made("sand_figure").frames(6).smooth(), PILLARS = made("sand_pillar");
    private static final ModelFx STREAM = made("sand_stream").seeThrough(), RIBBON = made("sand_ribbon").glow().seeThrough(), CRUST = made("sand_crust").frames(3).smooth();
    private static final ModelFx HOLLOW = middle("hollow_breast").glow(), RIPPLE = made("time_ripple").frames(2).glow().unshaded().seeThrough();
    private static final ModelFx HEART = middle("heart_dust").frames(3).smooth().glow();
    private static final ModelFx BLACK_HAND = made("black_hand").glow(), DEATH_DIAL = made("death_dial").glow().unshaded().seeThrough();
    private static final ModelFx COAL = middle("ember_coal").glow(), GREAT_HORN = middle("great_horn").frames(3).smooth().glow();

    private static ModelFx made(String name) {
        return ModelFx.of("last_hourglass/" + name);
    }

    /** One that turns round its middle. */
    private static ModelFx middle(String name) {
        return made(name).pivot(8, 8, 8);
    }

    private static final String SEALING_TAG = "lh_sealing", HOLLOW_TAG = "lh_hollow", AGE_TAG = "lh_age", FILED_TAG = "lh_filed_", CLOCK_TAG = "lh_clock_";

    // =========================
    // What is being shown
    // =========================

    /** What goes on for as long as something lasts, by "kind + who": a number that ends the older loop when it changes. */
    private static final Map<String, Integer> GOING = new HashMap<>();
    /** When something was last shown on someone, so that many at once do not pile up. */
    private static final Map<String, Long> LATELY = new HashMap<>();
    /** How many of a kind there were in this tick. */
    private static final Map<String, long[]> IN_TICK = new HashMap<>();

    private record Filed(String tag, long until) {}

    /** The hits that hang over each player, the oldest first. */
    private static final Map<UUID, Deque<Filed>> FILED = new HashMap<>();
    private static int runs;

    private HourglassFx() {}

    // =========================
    // Shared pieces
    // =========================

    private static ServerLevel level(Entity entity) {
        return entity != null && entity.level() instanceof ServerLevel sl ? sl : null;
    }

    private static boolean here(ServerLevel sl, Entity one) {
        return one != null && one.isAlive() && !one.isRemoved() && one.level() == sl;
    }

    /** The middle of a body, also of one that is just dying. */
    private static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.55, 0);
    }

    /** How much larger than a player it is: across, and in height. */
    private static float wide(Entity entity) {
        return Mth.clamp(entity.getBbWidth() / 0.6f, 0.5f, 5f);
    }

    private static float tall(Entity entity) {
        return Mth.clamp(entity.getBbHeight() / 1.8f, 0.4f, 4f);
    }

    /** A sign over someone's head is this large: it grows with them, but slower. */
    private static float sign(Entity entity) {
        return Mth.clamp(0.75f + 0.25f * tall(entity), 0.7f, 1.6f);
    }

    private static float anyYaw(ServerLevel sl) {
        return sl.getRandom().nextFloat() * 360;
    }

    /** The yaw of a sign over 'at' that looks at this player. */
    private static float facing(Player player, Entity at) {
        Vec3 way = player.position().subtract(at.position());
        return way.multiply(1, 0, 1).lengthSqr() < 1e-4 ? player.getYRot() + 180 : Spells.yawOf(way);
    }

    private static Vec3 groundUnder(Player player, ServerLevel sl) {
        Vec3 ground = Spells.groundAt(player, sl, player.position().add(0, 0.2, 0));
        return player.getY() - ground.y > 4 ? player.position() : ground;                          // nothing under them: in the air where they are
    }

    /** True once in 'ticks' for this key. */
    private static boolean rarely(ServerLevel sl, String key, int ticks) {
        long now = sl.getGameTime(), last = LATELY.getOrDefault(key, Long.MIN_VALUE / 2);
        if (now >= last && now - last < ticks) return false;
        if (LATELY.size() > 500) LATELY.clear();
        LATELY.put(key, now);
        return true;
    }

    /** True for the first 'most' of this kind in a tick. */
    private static boolean few(ServerLevel sl, String kind, int most) {
        long now = sl.getGameTime();
        long[] seen = IN_TICK.computeIfAbsent(kind, k -> new long[2]);
        if (seen[0] != now) {
            seen[0] = now;
            seen[1] = 0;
        }
        return seen[1]++ < most;
    }

    /** Runs 'draw' every so many ticks until the time is up, stop(key), a newer one takes its place, or 'on' is gone. */
    private static void going(ServerLevel sl, String key, Entity on, int every, int ticks, IntConsumer draw) {
        int run = ++runs;
        GOING.put(key, run);
        Later.repeat(sl, every, Math.max(1, ticks), t -> {
            if (GOING.getOrDefault(key, 0) != run || !here(sl, on)) return false;
            draw.accept(t);
            return true;
        }, () -> GOING.remove(key, run));
    }

    private static void stop(String key) {
        GOING.remove(key);
    }

    /** Whoever of them can be seen here, at most MOST_SHOWN. */
    private static List<LivingEntity> shown(ServerLevel sl, List<? extends LivingEntity> all) {
        List<LivingEntity> some = new ArrayList<>();
        if (all != null) for (LivingEntity one : all) {
            if (one == null || one.level() != sl) continue;
            some.add(one);
            if (some.size() >= MOST_SHOWN) break;
        }
        return some;
    }

    /** Grains thrown about in a body's own size. */
    private static void scatter(ServerLevel sl, ParticleFx particle, Entity body, int count, double speed) {
        double w = body.getBbWidth() * 0.55, h = body.getBbHeight();
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++)
            ParticleShapes.spawn(sl, particle, body.position().add((random.nextDouble() - 0.5) * 2 * w, h * (0.15 + 0.8 * random.nextDouble()), (random.nextDouble() - 0.5) * 2 * w), SpellFx.jitter(speed));
    }

    /** A wave of sand that runs out over the ground to 'radius' blocks. */
    private static void wave(ServerLevel sl, Vec3 ground, double radius, float high, int ticks, int delay, int argb) {
        float size = (float) (radius / 1.2);
        ParticleShapes.model(sl, WAVE.color(argb).scale(size, high, size).delay(delay).lifetime(ticks).fade(1, ticks / 3)
                .key(0, ModelFx.pose().scale(0.12f).frame(0)).key(ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(0, ticks / 3, ModelFx.pose().frame(1), ModelFx.Ease.OUT).during(ticks / 3, ticks, ModelFx.pose().frame(2), ModelFx.Ease.IN), ground.add(0, 0.03, 0), anyYaw(sl), 0, 0);
    }

    /** A flat ring of blown sand from one radius to another (inward when the second is smaller). */
    private static void ring(ServerLevel sl, Vec3 at, double from, double to, int ticks, int delay, int argb) {
        float most = (float) Math.max(from, to), size = most / 1.36f;
        ParticleShapes.model(sl, RING.color(argb).scale(size, 1, size).delay(delay).lifetime(ticks).fade(2, ticks / 2)
                .key(0, ModelFx.pose().scale((float) from / most)).key(ticks, ModelFx.pose().scale((float) to / most), to > from ? ModelFx.Ease.OUT : ModelFx.Ease.IN), at.add(0, 0.09, 0), anyYaw(sl), 0, 0);
    }

    /** A heap of sand grows here and is blown away again. */
    private static void heap(ServerLevel sl, Vec3 at, float size, int stays, int delay) {
        ParticleShapes.model(sl, HEAP.scale(size).delay(delay).lifetime(stays).fade(0, Math.min(12, stays / 2)).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(1), ModelFx.Ease.OUT)
                .key(stays, ModelFx.pose().frame(2), ModelFx.Ease.IN), at, anyYaw(sl), 0, 0);
    }

    /** Sand pours down onto this spot from 'high' blocks. */
    private static void pours(ServerLevel sl, Vec3 at, float high, float broad, int ticks, int delay) {
        ParticleShapes.model(sl, STREAM.scale(broad, high / 2, broad).delay(delay).lifetime(ticks).fade(2, 5), at, anyYaw(sl), 0, 0);
    }

    /** Sand winds up round someone. */
    private static void winds(ServerLevel sl, Entity who, int ticks, float size, int argb) {
        ParticleShapes.modelOn(sl, RIBBON.color(argb).scale(size * wide(who), tall(who), size * wide(who)).lifetime(ticks).fade(3, 8).spin(13f)
                .key(0, ModelFx.pose().scale(1.5f).up(-0.6f)).key(ticks, ModelFx.pose().scale(0.8f).up(0.2f), ModelFx.Ease.OUT), who, Vec3.ZERO, anyYaw(sl), 0, 0);
    }

    // =========================
    // Sounds
    // =========================

    /** Plays the sound "last_hourglass.<name>" at 'at' for everyone near. Unknown names play nothing. */
    public static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (sl != null && at != null && event != null) Spells.sound(sl, at, event, volume, SpellFx.wobble(pitch));
    }

    /** Plays it so that only 'player' hears it. */
    public static void soundFor(ServerPlayer player, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (player != null && at != null && event != null) SpellFx.soundFor(player, at, event, volume, pitch);
    }

    /** Heard by everyone within 'reach' of this place as loud as if it were near, from the side where it is. */
    private static void everywhere(ServerLevel sl, Vec3 middle, double reach, String name, float volume) {
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = middle.subtract(viewer.getEyePosition());
            double far = way.length();
            if (far <= reach) soundFor(viewer, far < 8 ? middle : viewer.getEyePosition().add(way.scale(8 / far)), name, volume, 1f);
        }
    }

    /** The sound event "last_hourglass.<name>", or null. */
    public static SoundEvent soundEvent(String name) {
        RegistryObject<SoundEvent> sound = name == null ? null : ModSounds.LAST_HOURGLASS.get(name);
        return sound == null || !sound.isPresent() ? null : sound.get();
    }

    // =========================
    // The glass itself (parts 1 and 3)
    // =========================

    /** The glass cracks open: call once, the moment it is unsealed. */
    public static void unsealed(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        HourglassLook.hold(player, 8);                                                             // the one in the hand waits for the burst
        Vec3 ground = groundUnder(player, sl), middle = chest(player);
        sound(sl, middle, "glass_cracks", 1.4f, 1f);
        // it holds for a breath, then the bulbs fly apart
        ParticleShapes.model(sl, SHARDS.scale(1.6f).lifetime(46).fade(1, 14).spin(1.5f).key(0, ModelFx.pose().frame(0).scale(0.7f)).key(4, ModelFx.pose().frame(0.12f).scale(1f), ModelFx.Ease.OUT).key(8, ModelFx.pose().frame(0.2f))
                .key(12, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(23, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(46, ModelFx.pose().frame(3).scale(1.15f).up(-0.9f), ModelFx.Ease.IN), middle, player.getYRot(), 0, 0);
        Later.run(sl, 8, () -> {                                                                  // glass_cracks bursts
            if (!here(sl, player)) return;
            HourglassLook.mark(player);                                                           // the one in the hand with it
            ParticleShapes.burst(sl, GLASS, middle, 40, 0.12, 0.45);
            ParticleShapes.burst(sl, BLOWN, middle, 50, 0.1, 0.35);
            winds(sl, player, 40, 1.25f, 0xFFFFFFFF);
        });
        // and the sand runs free
        wave(sl, ground, 7, 1.5f, 30, 9, 0xFFFFFFFF);
        ring(sl, ground, 1, 11, 36, 12, 0xE0FFFFFF);
        for (int i = 0; i < 5; i++) {
            Vec3 spot = ground.add(Vec3.directionFromRotation(0, player.getYRot() + i * 72 + 36).scale(2.2));
            pours(sl, spot, 3.2f, 0.7f, 26, 10 + i * 2);
            heap(sl, spot, 0.8f, 56, 14 + i * 2);
        }
        ParticleShapes.ring(sl, DUST, ground.add(0, 0.3, 0), 1, 20, 0.2);
    }

    /** The holder starts sealing it again; the pieces drift back together over 'ticks'. */
    public static void sealingBegins(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(20, ticks);
        endSealing(sl, player);
        ParticleShapes.modelOn(sl, SHARDS.color(0xB0FFFFFF).scale(1.1f).lifetime(lasts + 10).fade(Math.min(20, lasts / 4), 8).spin(-1.2f).tag(SEALING_TAG).key(0, ModelFx.pose().frame(2)).key(lasts, ModelFx.pose().frame(0.6f), ModelFx.Ease.IN_OUT),
                player, new Vec3(0, player.getBbHeight() * 0.55, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, RIBBON.color(0x90FFFFFF).scale(1.1f, 0.9f, 1.1f).lifetime(lasts + 10).fade(Math.min(20, lasts / 4), 8).spin(-4f).tag(SEALING_TAG), player, Vec3.ZERO, 0, 0, 0);
        going(sl, SEALING_TAG + player.getUUID(), player, 10, lasts, t -> {                        // grains find their way back
            Vec3 middle = chest(player);
            for (int i = 0; i < 2; i++) {
                Vec3 out = Vec3.directionFromRotation(0, anyYaw(sl)).scale(1.7);
                ParticleShapes.spawn(sl, BLOWN.gravity(0).friction(1f).lifetime(18, 2), middle.add(out).add(0, sl.getRandom().nextDouble() - 0.6, 0), out.scale(-0.05));
            }
        });
        sound(sl, chest(player), "mending", 0.8f, lasts < 60 ? 1.6f : 1f);                          // (3.5 s long)
        HourglassLook.mark(player);
    }

    /** True while the pieces drift back together: the one in the hand still hangs open. */
    static boolean isSealing(Player player) {
        return player != null && GOING.containsKey(SEALING_TAG + player.getUUID());
    }

    private static void endSealing(ServerLevel sl, Player player) {
        stop(SEALING_TAG + player.getUUID());
        ParticleShapes.clearModels(sl, player, SEALING_TAG);
    }

    /** Sealing was broken off by a fight. */
    public static void sealingBroken(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        Vec3 middle = chest(player);
        ParticleShapes.model(sl, SHARDS.scale(1.1f).lifetime(22).fade(0, 10).key(0, ModelFx.pose().frame(0.8f)).key(8, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(22, ModelFx.pose().frame(3), ModelFx.Ease.IN), middle, player.getYRot(), 0, 0);
        ParticleShapes.burst(sl, GLASS, middle, 14, 0.08, 0.25);
        ParticleShapes.burst(sl, BLOWN, middle, 12, 0.04, 0.16);
        sound(sl, middle, "mending_breaks", 1f, 1f);
    }

    /** The glass is whole again. */
    public static void sealed(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        HourglassLook.mark(player);                                                                // it takes a moment to close
        HourglassSky.ends(player);
        Vec3 middle = chest(player), ground = groundUnder(player, sl);
        ParticleShapes.model(sl, SHARDS.scale(1.1f).lifetime(30).fade(1, 10).key(0, ModelFx.pose().frame(0.6f)).key(9, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(12, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).key(18, ModelFx.pose().scale(1f)), middle, player.getYRot(), 0, 0);
        ring(sl, ground, 6, 0.6, 14, 0, 0xD0FFFFFF);                                               // all the sand comes home
        Later.run(sl, 9, () -> {
            ParticleShapes.burst(sl, GLASS.gravity(0).size(0.05f), middle, 16, 0.02, 0.09);
        });
        sound(sl, middle, "glass_mends", 1f, 1f);
    }

    /** Where the hand points at each Hour, in degrees to the right of the front: morning on the left, noon ahead, dusk on the right, midnight behind. */
    static float handAt(int hour) {
        return -90 + 90 * Mth.clamp(hour, 0, 3);
    }

    /** A new Hour begins (Hours.Hour.ordinal(): 0 Morning, 1 Noon, 2 Dusk, 3 Midnight): toll, sky, a wave of sand. */
    public static void hourTurns(Player player, int hour) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int now = Mth.clamp(hour, 0, 3);
        boolean midnight = now == 3;
        HourglassSky.hour(player, now);
        Vec3 ground = groundUnder(player, sl);
        String tag = CLOCK_TAG + player.getUUID();
        ParticleShapes.clearModels(sl, ground, tag);
        float yaw = player.getYRot(), from = now == 0 ? handAt(0) : handAt(now - 1), to = handAt(now);
        int[] tolls = TOLLS[now];
        int stays = now == 0 ? CLOCK_TICKS / 2 : CLOCK_TICKS + tolls[now - 1] / 2;
        // the clock comes up out of the ground, its hand creeps and trembles, and the toll throws it to the new Hour
        ParticleShapes.model(sl, CLOCK_FACE.scale(CLOCK, 1.5f, CLOCK).color(midnight ? 0xFFB9ACA2 : 0xFFFFFFFF).lifetime(stays).fade(6, 26).tag(tag)
                .key(0, ModelFx.pose().scale(0.25f).up(-0.2f)).key(10, ModelFx.pose().scale(1f).up(0f), ModelFx.Ease.OUT), ground.add(0, 0.04, 0), yaw, 0, 0);
        ModelFx hand = CLOCK_HAND.scale(CLOCK * 0.92f, 1.8f, CLOCK * 0.92f).lifetime(stays).fade(6, 22).tag(tag).key(0, ModelFx.pose().yaw(from).scale(0.25f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        if (now > 0) hand = hand.key(TOLL, ModelFx.pose().yaw(from - 5)).key(TOLL + 8, ModelFx.pose().yaw(to), ModelFx.Ease.OUT_BACK).key(TOLL + 12, ModelFx.pose().yaw(to - 2)).key(TOLL + 15, ModelFx.pose().yaw(to));
        ParticleShapes.model(sl, hand, ground.add(0, 0.06, 0), yaw, 0, 0);
        if (now == 0) {                                                                            // the count begins: quietly
            ring(sl, ground, 1, 5, 24, 4, 0x90FFFFFF);
            return;
        }
        Later.run(sl, TOLL, () -> everywhere(sl, chest(player), HEARD, now == 1 ? "hour_noon" : now == 2 ? "hour_dusk" : "hour_midnight", 1.2f));
        int tint = now == 1 ? 0xFFFFFFFF : now == 2 ? 0xFFE6B48C : 0xFFA08C80;
        for (int toll = 0; toll < tolls.length; toll++) {                                          // one, two, three tolls, each a wave
            int at = TOLL + tolls[toll];
            wave(sl, ground, 9 + toll * 4, 1.1f + 0.35f * toll, 34, at, tint);
            ring(sl, ground, 2, 14 + toll * 5, 40, at + 3, tint);
        }
        Later.run(sl, TOLL + 2, () -> {
            ParticleShapes.ring(sl, DUST, ground.add(0, 0.3, 0), 2, 24, 0.24);
            ParticleShapes.ring(sl, BLOWN, ground.add(0, 0.5, 0), 1.5, 36, 0.3);
            // the way the hand points
            Vec3 way = Vec3.directionFromRotation(0, yaw + to);
            for (int i = 0; i < 8; i++) ParticleShapes.spawn(sl, midnight ? FLYING_EMBER : LIVING, ground.add(way.scale(5.2)).add(0, 0.3 + i * 0.05, 0), SpellFx.jitter(0.06).add(0, 0.03, 0));
        });
        if (midnight) coals(sl, player, ground, 7, 5, 9, TOLL + 6);
    }

    /** The fight is over, the count begins anew: the sky clears. */
    public static void hoursEnd(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        HourglassSky.ends(player);
        Vec3 ground = groundUnder(player, sl);
        ParticleShapes.clearModels(sl, ground, CLOCK_TAG + player.getUUID());
        ring(sl, ground, 7, 0.8, 22, 0, 0xB0FFFFFF);
        ParticleShapes.ring(sl, BLOWN.gravity(-0.01f), ground.add(0, 0.3, 0), 3, 14, -0.12);
        sound(sl, chest(player), "hours_end", 0.8f, 1f);
    }

    /** Burning pieces fall round this place, one after another. */
    private static void coals(ServerLevel sl, Player player, Vec3 middle, int count, double near, double far, int first) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 spot = middle.add(Vec3.directionFromRotation(0, random.nextFloat() * 360).scale(near + random.nextDouble() * (far - near)));
            Vec3 ground = Spells.groundNear(player, sl, spot, 6);
            if (ground == null) continue;
            int at = first + i * 4, falls = 14;
            ParticleShapes.model(sl, COAL.scale(0.7f + random.nextFloat() * 0.8f).delay(at).lifetime(falls + 30).fade(2, 14).key(0, ModelFx.pose().up(17).forward(-3)).key(falls, ModelFx.pose().up(0.12f).forward(0), ModelFx.Ease.IN)
                    .during(0, falls, ModelFx.pose().pitch(500).yaw(200)), ground, random.nextFloat() * 360, 0, 0);
            Later.run(sl, at + falls, () -> {
                ParticleShapes.burst(sl, FLYING_EMBER, ground.add(0, 0.2, 0), 4, 0.04, 0.14);
                ParticleShapes.burst(sl, DUST, ground.add(0, 0.2, 0), 2, 0.02, 0.06);
            });
        }
    }

    // =========================
    // The disease (parts 2 and 7)
    // =========================

    /** Living Sand takes hold of someone new. */
    public static void infected(Player player, LivingEntity victim) {
        ServerLevel sl = level(victim);
        if (sl == null || !rarely(sl, "infected" + victim.getUUID(), 10) || !few(sl, "infected", MOST_INFECTED)) return;
        Vec3 middle = chest(victim);
        ParticleShapes.ring(sl, BLOWN, middle, victim.getBbWidth() * 0.9 + 0.2, 6, -0.05);          // it closes on them
        scatter(sl, LIVING, victim, 2, 0.02);
        sound(sl, middle, "sand_catch", 0.5f, 1f);
    }

    /** Changing Sand: the wind carries the disease from one to the other. */
    public static void windCarries(LivingEntity from, LivingEntity to) {
        ServerLevel sl = level(from);
        if (sl == null || to == null || to.level() != sl || !rarely(sl, "wind" + from.getUUID(), 8) || !few(sl, "infected", MOST_INFECTED)) return;
        Vec3 a = chest(from), b = chest(to);
        ParticleShapes.slashBetween(sl, CARRIED, a, b);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, i == 0 ? LIVING.gravity(0) : BLOWN, a, b.subtract(a).scale(0.09).add(SpellFx.jitter(0.03)));
        sound(sl, a, "sand_wind", 0.5f, 1f);
    }

    /** Changing Sand grows a new symptom (a new Hour). */
    public static void sandChanges(Player player, LivingEntity victim) {
        ServerLevel sl = level(victim);
        if (sl == null || !rarely(sl, "changes" + victim.getUUID(), 20) || !few(sl, "changes", MOST_SHOWN)) return;
        winds(sl, victim, 28, 0.9f, 0xFFE4E6C4);
        scatter(sl, LIVING.size(0.07f), victim, 8, 0.03);
        sound(sl, chest(victim), "sand_changes", 0.6f, 1f);
    }

    /** Outbreak: all of them jump to Crisis. */
    public static void outbreak(Player player, List<? extends LivingEntity> sick) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        List<LivingEntity> all = shown(sl, sick);
        if (all.isEmpty()) return;
        Vec3 middle = Vec3.ZERO;
        for (LivingEntity one : all) middle = middle.add(chest(one).scale(1.0 / all.size()));
        Vec3 centre = middle, ground = Spells.groundAt(player, sl, middle);
        sound(sl, centre, "outbreak", 1.6f, 1f);
        // what is in each of them answers the others ...
        for (LivingEntity one : all) {
            ParticleShapes.slashBetween(sl, THREAD, chest(one), centre);
            float k = wide(one);
            ParticleShapes.modelOnTurning(sl, CRUST.scale(k, 0.95f * tall(one), k).lifetime(22).fade(1, 6).key(0, ModelFx.pose().frame(0)).key(10, ModelFx.pose().frame(2), ModelFx.Ease.IN).key(13, ModelFx.pose().scale(1.2f), ModelFx.Ease.OUT), one, Vec3.ZERO, 0, 0, 0);
        }
        // ... and all of them burst with it in the same moment
        Later.run(sl, 10, () -> {
            wave(sl, ground, 6, 1.2f, 24, 0, 0xFFDFE0C6);
            ring(sl, ground, 1, 10, 28, 2, 0xE0E4E6C4);
            for (LivingEntity one : all) {
                if (one.level() != sl) continue;
                scatter(sl, GRAIN, one, 9, 0.16);
                scatter(sl, LIVING.size(0.08f), one, 5, 0.09);
                ParticleShapes.spawn(sl, DUST, chest(one), new Vec3(0, 0.03, 0));
            }
        });
    }

    /** Collapse: the leader fell and the pack turns on itself. */
    public static void collapse(Player player, Vec3 leaderFell, List<? extends LivingEntity> pack) {
        ServerLevel sl = level(player);
        if (sl == null || leaderFell == null) return;
        List<LivingEntity> all = shown(sl, pack);
        // what held them together falls in ...
        ParticleShapes.model(sl, PILLARS.scale(1.2f).lifetime(34).fade(1, 10).key(0, ModelFx.pose().up(-2.3f)).key(6, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(12, ModelFx.pose().roll(4)).key(22, ModelFx.pose().roll(16).up(-2.6f), ModelFx.Ease.IN), leaderFell, anyYaw(sl), 0, 0);
        for (LivingEntity one : all) ParticleShapes.slashBetween(sl, THREAD.lifetime(14).sweep(3), leaderFell.add(0, 1.9, 0), chest(one));
        heap(sl, leaderFell, 1.3f, 60, 19);
        sound(sl, leaderFell, "collapse", 1.5f, 1f);
        Later.run(sl, 20, () -> {
            wave(sl, leaderFell, 5, 0.9f, 22, 0, 0xFFFFFFFF);
            ParticleShapes.burst(sl, GRAIN, leaderFell.add(0, 1.2, 0), 30, 0.08, 0.3);
            // ... and each looks at the next
            for (int i = 0; i < all.size(); i++) {
                LivingEntity a = all.get(i), b = all.get((i + 1) % all.size());
                if (!here(sl, a)) continue;
                if (a != b && here(sl, b)) ParticleShapes.slashBetween(sl, FEUD, chest(a), chest(b));
                scatter(sl, BLOWN, a, 4, 0.06);
            }
        });
    }

    /** Hollow Leader: it is hollowed out and fights for you for 'ticks'. */
    public static void hollowed(Player player, LivingEntity leader, int ticks) {
        ServerLevel sl = level(leader);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, leader, HOLLOW_TAG);
        int lasts = Math.max(20, ticks);
        float size = 0.6f * Math.min(wide(leader), 1.3f * tall(leader));
        Vec3 breast = new Vec3(0, leader.getBbHeight() * (tall(leader) > 0.8f * wide(leader) ? 0.62 : 0.5), 0);
        for (int side = 0; side < 2; side++)                                                      // a hole right through it
            ParticleShapes.modelOnTurning(sl, HOLLOW.scale(size).lifetime(lasts).fade(2, 10).tag(HOLLOW_TAG).unseenByWearer().key(0, ModelFx.pose().forward(leader.getBbWidth() * 0.27f + 0.06f).scale(0.1f)).key(7, ModelFx.pose().scale(1.15f), ModelFx.Ease.OUT).key(11, ModelFx.pose().scale(1f)),
                    leader, breast, side * 180, 0, 0);
        Vec3 middle = chest(leader);
        ParticleShapes.cone(sl, GRAIN, middle, Spells.flatLook(leader), 80, 22, 0.08, 0.3);
        ParticleShapes.cone(sl, GRAIN, middle, Spells.flatLook(leader).scale(-1), 80, 14, 0.08, 0.3);
        winds(sl, leader, 30, 1f, 0xFFB0ACA2);
        if (player != null && player.level() == sl) ParticleShapes.slashBetween(sl, THREAD.lifetime(22).sweep(12), middle, chest(player));
        going(sl, HOLLOW_TAG + leader.getUUID(), leader, 8, lasts, t -> ParticleShapes.spawn(sl, GRAIN, leader.position().add(breast).add(Spells.flatLook(leader).scale(leader.getBbWidth() * 0.5)), new Vec3(0, -0.03, 0)));
        sound(sl, middle, "hollowed", 1.1f, 1f);
    }

    /** ... and it comes back to itself. */
    public static void hollowEnds(LivingEntity leader) {
        ServerLevel sl = level(leader);
        if (sl == null) return;
        stop(HOLLOW_TAG + leader.getUUID());
        ParticleShapes.clearModels(sl, leader, HOLLOW_TAG);
        ParticleShapes.ring(sl, BLOWN, chest(leader), 1.1 * wide(leader), 12, -0.09);               // the hole closes
        sound(sl, chest(leader), "sand_changes", 0.6f, 0.8f);
    }

    /** A Sand Husk gets up out of the ash. Call once it is in the world; it is dressed in sand from then on. */
    public static void huskRises(Player player, LivingEntity husk) {
        ServerLevel sl = level(husk);
        if (sl == null) return;
        dress(husk, SandBody.Kind.HUSK);
        rises(sl, husk, 0xFFB8B2A8);
        sound(sl, chest(husk), "husk_rises", 0.9f, 1f);
    }

    /** Out of a heap somebody gets up. */
    private static void rises(ServerLevel sl, LivingEntity body, int argb) {
        float k = wide(body);
        ParticleShapes.model(sl, HEAP.color(argb).scale(1.2f * k, 1.6f * tall(body), 1.2f * k).lifetime(46).fade(0, 14).key(0, ModelFx.pose().frame(1).scale(1f)).key(10, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT).key(40, ModelFx.pose().frame(2), ModelFx.Ease.OUT), body.position(), anyYaw(sl), 0, 0);
        winds(sl, body, 26, 1f, argb);
        for (int i = 0; i < 12; i++) ParticleShapes.spawn(sl, GRAIN, body.position().add(SpellFx.jitter(0.5 * k).multiply(1, 0, 1)), new Vec3(0, 0.15 + 0.02 * i, 0).add(SpellFx.jitter(0.05)));
        ParticleShapes.ring(sl, DUST, body.position().add(0, 0.2, 0), 0.4 * k, 8, 0.06);
    }

    /** What everyone sees of it is sand from now on: the likeness it wears, if it wears one (combat/Likeness), else the body itself. */
    private static void dress(LivingEntity body, SandBody.Kind kind) {
        LivingEntity face = Likeness.faceOf(body);
        if (face != null) for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            face.setItemSlot(slot, ItemStack.EMPTY);                                              // only copies for the eye, and nobody of sand wears iron
        SandBody.wear(face != null ? face : body, kind);
    }

    private static void fallsIn(LivingEntity body, int ticks) {
        LivingEntity face = Likeness.faceOf(body);
        SandBody.crumble(face != null ? face : body, ticks);
    }

    /** A Sand Husk falls to ash (call just before it is removed). */
    public static void huskCrumbles(LivingEntity husk) {
        ServerLevel sl = level(husk);
        if (sl == null) return;
        fallsIn(husk, SandBody.CRUMBLE_TICKS);
        scatter(sl, DUST, husk, 3, 0.02);
        sound(sl, chest(husk), "husk_crumbles", 0.8f, 1f);
    }

    // =========================
    // Long fights and time (part 3)
    // =========================

    /** A small clock stands over it, its front to the player: the hand goes as 'hand' says. */
    private static void clockOver(ServerLevel sl, Player player, LivingEntity foe, ModelFx face, ModelFx hand) {
        float k = 0.62f * sign(foe), yaw = player == null ? foe.getYRot() : facing(player, foe);
        Vec3 over = new Vec3(0, foe.getBbHeight() + 0.75 * k + 0.15, 0);
        ParticleShapes.modelOn(sl, face.scale(k), foe, over, yaw, 0, 0);
        ParticleShapes.modelOn(sl, hand.scale(k), foe, over, yaw, 0, 0);
    }

    /** Long Fight, 20 s. */
    public static void longFightSlows(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ModelFx hand = DIAL_HAND.lifetime(48).fade(1, 10).key(0, ModelFx.pose().scale(0.4f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        int[] ticks = {3, 7, 13, 20, 30};                                                         // each tick comes later than the one before, as in long_slow
        for (int i = 0; i < ticks.length; i++) hand = hand.during(ticks[i], ticks[i] + 3, ModelFx.pose().roll(30f * (i + 1)), ModelFx.Ease.OUT_BACK);
        clockOver(sl, player, foe, DIAL.lifetime(48).fade(1, 10).key(0, ModelFx.pose().scale(0.4f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), hand);
        ParticleShapes.ring(sl, BLOWN, foe.position().add(0, 0.2, 0), 1.2 * wide(foe), 10, -0.05);
        sound(sl, chest(foe), "long_slow", 0.8f, 1f);
    }

    /** Long Fight, 40 s: its gear rusts. */
    public static void longFightRusts(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ModelFx hand = DIAL_HAND.color(RUST).lifetime(44).fade(2, 12).key(0, ModelFx.pose().roll(150));
        for (int i = 0; i < 7; i++) hand = hand.key(6 + i * 4, ModelFx.pose().roll(i % 2 == 0 ? 158 : 150));     // it is stuck
        clockOver(sl, player, foe, DIAL.color(0xFFE0A878).lifetime(44).fade(2, 12).key(0, ModelFx.pose().frame(0)).key(10, ModelFx.pose().frame(0.6f), ModelFx.Ease.OUT).key(40, ModelFx.pose().frame(1)), hand);
        scatter(sl, FLAKE_OF_RUST, foe, 18, 0.04);
        Later.times(sl, 8, 8, 3, i -> {
            if (here(sl, foe)) scatter(sl, FLAKE_OF_RUST, foe, 4, 0.02);
        });
        sound(sl, chest(foe), "long_rust", 0.9f, 1f);
    }

    /** Long Fight, 60 s: Old Age starts, for 'ticks'. */
    public static void longFightOldAge(Player player, LivingEntity foe, int ticks) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        int lasts = Math.max(40, ticks);
        clockOver(sl, player, foe, DIAL.lifetime(34).fade(1, 10).key(0, ModelFx.pose().frame(1)).key(12, ModelFx.pose().frame(1.1f)).key(34, ModelFx.pose().frame(2), ModelFx.Ease.IN),
                DIAL_HAND.lifetime(34).fade(1, 10).key(0, ModelFx.pose().roll(158)).key(12, ModelFx.pose().roll(180), ModelFx.Ease.IN).key(34, ModelFx.pose().up(-1.6f).roll(260), ModelFx.Ease.IN));
        ParticleShapes.clearModels(sl, foe, AGE_TAG);
        float k = wide(foe);
        ParticleShapes.modelOnTurning(sl, CRUST.scale(k, tall(foe), k).lifetime(lasts).fade(4, 20).tag(AGE_TAG).unseenByWearer().key(0, ModelFx.pose().frame(0).scale(0.9f)).key(Math.min(lasts, 60), ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.OUT)
                .key(lasts, ModelFx.pose().frame(2)), foe, Vec3.ZERO, 0, 0, 0);
        going(sl, AGE_TAG + foe.getUUID(), foe, 20, lasts, t -> scatter(sl, ASH.lifetime(30, 10), foe, 2, 0.01));
        scatter(sl, ASH.lifetime(30, 20), foe, 16, 0.04);
        sound(sl, chest(foe), "long_age", 1f, 1f);
    }

    /** No Outcome: an ability aimed at you comes to nothing. 'from' (its caster or its projectile) may be null. */
    public static void noOutcome(Player player, Entity from) {
        ServerLevel sl = level(player);
        if (sl == null || !rarely(sl, "nothing" + player.getUUID(), 4)) return;
        Vec3 eye = player.getEyePosition(), way = from == null || from.level() != sl ? player.getLookAngle() : chest(from).subtract(eye);
        double far = way.length();
        way = far < 1e-3 ? player.getLookAngle() : way.scale(1 / far);
        Vec3 at = eye.add(way.scale(from == null ? 1.8 : Math.min(2.2, Math.max(1, far * 0.6)))).add(0, -0.1, 0);
        // it is there, is struck out, and has never been
        ParticleShapes.model(sl, VOID.scale(0.7f).lifetime(17).key(0, ModelFx.pose().scale(1.7f).alpha(0.2f)).key(3, ModelFx.pose().scale(1f).alpha(1f), ModelFx.Ease.IN).key(11, ModelFx.pose().scale(1.04f)).key(17, ModelFx.pose().scale(0.02f), ModelFx.Ease.IN), at, Spells.yawOf(way), 0, 0);
        ParticleShapes.burst(sl, BLOWN, at, 8, 0.03, 0.1);
        Later.run(sl, 9, () -> {
            for (int i = 0; i < 10; i++) {
                Vec3 out = SpellFx.jitter(0.9);
                ParticleShapes.spawn(sl, BLOWN.gravity(0).friction(1f).lifetime(8, 0), at.add(out), out.scale(-1 / 8.0));
            }
        });
        sound(sl, at, "no_outcome", 0.9f, 1f);
    }

    /** River's Pace: time jumps and the foe stumbles. */
    public static void riverJumps(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null || !rarely(sl, "river" + foe.getUUID(), 10)) return;
        float k = 0.62f * wide(foe);
        double h = foe.getBbHeight();
        for (int i = 0; i < 3; i++)                                                               // the rings round it jump apart, not all at once
            ParticleShapes.modelOn(sl, RIPPLE.scale(k, 1, k).delay(i).lifetime(16).fade(1, 7).key(0, ModelFx.pose().frame(0)).key(4 + i, ModelFx.pose().frame(0)).key(5 + i, ModelFx.pose().frame(1).scale(1.12f)).key(16, ModelFx.pose().scale(1.3f)), foe, new Vec3(0, h * (0.15 + 0.35 * i), 0), i * 50, 0, 0);
        scatter(sl, GLASS.gravity(0).size(0.05f).spin(0), foe, 6, 0.01);
        sound(sl, chest(foe), "river_jump", 0.8f, 1f);
    }

    /** River's Pace: a shot slows in the air. Once per shot. */
    public static void shotSinks(Entity shot) {
        ServerLevel sl = level(shot);
        if (sl == null || !few(sl, "shots", 8)) return;
        Vec3 way = shot.getDeltaMovement(), at = shot.position();
        if (way.lengthSqr() < 1e-6) way = Spells.UP;
        ParticleShapes.modelAlong(sl, RIPPLE.scale(0.36f, 1, 0.36f).lifetime(14).fade(1, 8).key(0, ModelFx.pose().scale(0.4f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at, way);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, GRAIN, at.add(SpellFx.jitter(0.15)), way.scale(0.1));
        sound(sl, at, "shot_sinks", 0.6f, 1f);
    }

    /** Obsolete: what the foe used for the third time stops working. */
    public static void obsolete(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        float k = 0.75f * sign(foe);
        Vec3 over = new Vec3(0, foe.getBbHeight() + 0.65 * k, 0);
        ParticleShapes.modelOn(sl, OBSOLETE.scale(k).lifetime(46).fade(1, 12).key(0, ModelFx.pose().scale(2.4f).up(1.1f).roll(-24)).key(6, ModelFx.pose().scale(1f).up(0).roll(6), ModelFx.Ease.IN).key(9, ModelFx.pose().scale(1.08f)).key(12, ModelFx.pose().scale(1f))
                .key(32, ModelFx.pose().up(0)).key(46, ModelFx.pose().up(-0.35f).roll(16), ModelFx.Ease.IN), foe, over, player == null ? foe.getYRot() : facing(player, foe), 0, 0);
        Later.run(sl, 6, () -> {
            if (!here(sl, foe)) return;
            Vec3 at = foe.position().add(over);
            ParticleShapes.ring(sl, DUST, at, 0.4, 10, 0.08);
            ParticleShapes.burst(sl, GRAIN, at, 16, 0.05, 0.18);
        });
        sound(sl, foe.position().add(over), "obsolete", 1f, 1f);
    }

    /** ... and it is tried again, in vain. */
    public static void obsoleteHit(Player player, Entity foe) {
        ServerLevel sl = level(player);
        if (sl == null || !rarely(sl, "old" + player.getUUID(), 6)) return;
        Vec3 eye = player.getEyePosition(), way = foe == null || foe.level() != sl ? player.getLookAngle() : chest(foe).subtract(eye);
        way = way.lengthSqr() < 1e-6 ? player.getLookAngle() : way.normalize();
        Vec3 at = eye.add(way.scale(1.1)).add(0, -0.35, 0);
        ParticleShapes.model(sl, OBSOLETE.scale(0.42f).lifetime(12).fade(0, 7).key(0, ModelFx.pose().scale(0.7f)).key(3, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), at, Spells.yawOf(way), 0, 0);
        ParticleShapes.burst(sl, GRAIN, at, 6, 0.03, 0.1);
        sound(sl, at, "obsolete", 0.4f, 1.35f);
    }

    // =========================
    // Entropy, One Way, Ash Desert (part 4)
    // =========================

    /** A foe's blow or ability costs it Rot. Often: tiny. */
    public static void entropy(LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl != null && rarely(sl, "entropy" + foe.getUUID(), 8)) scatter(sl, GRAIN, foe, 2, 0.02);
    }

    /** One Way: a heal, a cleanse or a return from death is refused. */
    public static void oneWay(LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null || !rarely(sl, "way" + foe.getUUID(), 16) || !few(sl, "way", 8)) return;
        Vec3 top = foe.position().add(0, foe.getBbHeight() + 0.35, 0);
        ParticleShapes.spawn(sl, DOWN, top, new Vec3(0, -0.03, 0));                                // only that way
        scatter(sl, GRAIN, foe, 3, 0.01);
        sound(sl, top, "one_way", 0.45f, 1f);
    }

    /** Ash Desert: ground here just turned to ash. Many times a second: tiny. */
    public static void ashSpreads(ServerLevel sl, Vec3 at) {
        if (sl == null || at == null || !few(sl, "ash", MOST_ASH)) return;
        ParticleShapes.spawn(sl, ASH.lifetime(20, 14), at.add(SpellFx.jitter(0.4).multiply(1, 0.2, 1)).add(0, 0.12, 0), new Vec3(0, 0.03, 0));
        if (rarely(sl, "ash_step", 6)) sound(sl, at, "ash_step", 0.25f, 1f);
    }

    /** Fire goes out in the ash. */
    public static void ashFireDies(ServerLevel sl, Vec3 at) {
        if (sl == null || at == null || !few(sl, "fire", MOST_CRUMBLES)) return;
        ParticleShapes.burst(sl, DUST.color(0xA04A4843).gravity(-0.02f), at.add(0, 0.3, 0), 4, 0.01, 0.04);
        ParticleShapes.burst(sl, HourglassSky.FALLING_EMBER.lifetime(12, 8), at.add(0, 0.2, 0), 3, 0.03, 0.08);
        if (rarely(sl, "fire_sound", 3)) sound(sl, at, "ash_fire_out", 0.6f, 1f);
    }

    /** A conjured wall or a summon crumbles in it. */
    public static void ashCrumbles(ServerLevel sl, Vec3 at) {
        if (sl == null || at == null || !few(sl, "crumbles", MOST_CRUMBLES)) return;
        ParticleShapes.burst(sl, GRAIN, at.add(0, 0.5, 0), 12, 0.03, 0.14);
        ParticleShapes.burst(sl, DUST, at.add(0, 0.3, 0), 2, 0.01, 0.04);
        heap(sl, at, 0.55f, 40, 0);
        if (rarely(sl, "crumbles_sound", 3)) sound(sl, at, "ash_crumble", 0.8f, 1f);
    }

    // =========================
    // Filed hits and balance (part 5)
    // =========================

    /** Pending Approval: a big hit is filed and comes due in 'ticks'. */
    public static void filed(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(10, ticks);
        Deque<Filed> hanging = FILED.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        long now = sl.getGameTime();
        hanging.removeIf(old -> old.until < now);
        if (hanging.size() >= 4) ParticleShapes.clearModels(sl, player, hanging.poll().tag);
        String tag = FILED_TAG + ++runs;
        float aside = new float[]{0, 0.62f, -0.62f, 1.24f}[hanging.size()];
        hanging.add(new Filed(tag, now + lasts + 20));
        // the sheet is held up before you, and laid away overhead under a glass that runs
        ParticleShapes.modelOnTurning(sl, SHEET.scale(0.62f).lifetime(20).fade(1, 5).tag(tag).key(0, ModelFx.pose().forward(-1.15f).scale(0.4f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).key(10, ModelFx.pose().forward(-1.15f)).key(20, ModelFx.pose().forward(0).up(1.35f).right(aside).scale(0.35f), ModelFx.Ease.IN),
                player, new Vec3(0, player.getBbHeight() * 0.72, 0), 180, 0, 0);
        ParticleShapes.modelOnTurning(sl, SAND_GLASS.scale(0.5f).delay(8).lifetime(lasts + 6).fade(4, 4).tag(tag).during(0, 0, ModelFx.pose().right(-aside)).key(0, ModelFx.pose().frame(0)).key(Math.max(1, lasts - 8), ModelFx.pose().frame(4)),
                player, new Vec3(0, player.getBbHeight() + 0.62, 0), 0, 0, 0);
        ParticleShapes.burst(sl, BLOWN, chest(player).add(Spells.flatLook(player).scale(0.9)), 8, 0.02, 0.08);
        sound(sl, chest(player), "filed", 0.9f, 1f);
    }

    /** The oldest hit over this player is dealt with. */
    private static void dealtWith(ServerLevel sl, Player player) {
        Deque<Filed> hanging = FILED.get(player.getUUID());
        Filed oldest = hanging == null ? null : hanging.poll();
        if (oldest != null) ParticleShapes.clearModels(sl, player, oldest.tag);
        if (hanging != null && hanging.isEmpty()) FILED.remove(player.getUUID());
    }

    /** ... it lands after all. */
    public static void filedLands(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        dealtWith(sl, player);
        Vec3 over = player.position().add(0, player.getBbHeight() + 0.62, 0);
        ParticleShapes.model(sl, SHARDS.scale(0.5f).lifetime(18).fade(0, 8).key(0, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(1.4f), ModelFx.Ease.OUT).key(18, ModelFx.pose().frame(3).up(-1.2f), ModelFx.Ease.IN), over, player.getYRot(), 0, 0);
        pours(sl, player.position(), player.getBbHeight() + 0.6f, 0.9f, 9, 1);                      // all of it at once
        heap(sl, player.position(), 1f, 40, 5);
        ParticleShapes.burst(sl, GLASS, over, 12, 0.06, 0.2);
        ParticleShapes.burst(sl, GRAIN, over, 18, 0.04, 0.16);
        sound(sl, chest(player), "filed_lands", 1.1f, 1f);
    }

    /** ... it never comes: you had moved on. */
    public static void filedDropped(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        dealtWith(sl, player);
        Vec3 over = player.position().add(0, player.getBbHeight() + 0.5, 0);
        ParticleShapes.model(sl, SHEET.scale(0.45f).lifetime(26).fade(0, 14).key(0, ModelFx.pose().scale(0.7f)).key(26, ModelFx.pose().up(1.6f).forward(-1.6f).scale(1f), ModelFx.Ease.IN).during(0, 26, ModelFx.pose().pitch(-130).roll(70)), over, player.getYRot(), 0, 0);
        Vec3 away = Spells.flatLook(player).scale(-0.08).add(0, 0.05, 0);
        for (int i = 0; i < 14; i++) ParticleShapes.spawn(sl, BLOWN.gravity(-0.01f), over.add(SpellFx.jitter(0.35)), away.add(SpellFx.jitter(0.03)));
        sound(sl, over, "filed_dropped", 0.8f, 1f);
    }

    /** Passed Down: half of it lands on someone else. */
    public static void passedDown(Player player, LivingEntity to) {
        ServerLevel sl = level(player);
        if (sl == null || to == null || to.level() != sl) return;
        Vec3 a = chest(player).add(0, 0.4, 0), b = chest(to), way = b.subtract(a);
        double far = Math.max(0.1, way.length());
        int flies = (int) Mth.clamp(far / 1.4, 4, 14);
        ParticleShapes.modelFacing(sl, SHEET.scale(0.6f).lifetime(flies + 8).fade(1, 6).key(0, ModelFx.pose().scale(0.6f)).key(flies, ModelFx.pose().forward((float) far - 0.35f).scale(1f), ModelFx.Ease.IN).during(0, flies, ModelFx.pose().roll(360)), a, way);
        ParticleShapes.slashBetween(sl, CARRIED.sweep(flies).lifetime(flies + 6), a, b);
        Later.run(sl, flies, () -> {
            ParticleShapes.burst(sl, GRAIN, b, 14, 0.05, 0.18);
            ParticleShapes.burst(sl, DUST, b, 3, 0.02, 0.05);
        });
        sound(sl, b, "passed_down", 1f, 1f);
    }

    /**
     * Equilibrium evens health out (great: good effects too). Call it BEFORE the health changes: a pillar of sand beside everyone
     * stands as high as their health is and runs to the height all of them will have.
     */
    public static void equilibrium(Player player, List<? extends LivingEntity> foes, boolean great) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        List<LivingEntity> all = new ArrayList<>(List.of(player));
        for (LivingEntity foe : shown(sl, foes)) if (foe != player) all.add(foe);
        float even = 0;
        for (LivingEntity one : all) even += full(one) / all.size();
        int runsLevel = 28, stays = 58;
        for (LivingEntity one : all) {
            float now = full(one), size = 0.75f + 0.25f * Math.min(2, tall(one)), high = PILLAR * size;
            Vec3 beside = one.position().add(Spells.rightOf(player).scale(one.getBbWidth() * 0.5 + 0.55 * size)), ground = Spells.groundAt(one, sl, beside.add(0, 0.2, 0));
            Vec3 foot = one.getY() - ground.y > 3 ? beside : ground;
            ModelFx pillar = PILLARS.scale(size).color(great ? 0xFFF4F0D2 : 0xFFFFFFFF).glow().lifetime(stays).fade(0, 14).key(0, ModelFx.pose().up(-high)).key(8, ModelFx.pose().up(-high * (1 - now)), ModelFx.Ease.OUT)
                    .key(runsLevel, ModelFx.pose().up(-high * (1 - even)), ModelFx.Ease.IN_OUT).key(runsLevel + 6, ModelFx.pose().up(-high * (1 - even) + 0.06f)).key(runsLevel + 12, ModelFx.pose().up(-high * (1 - even)))
                    .key(stays, ModelFx.pose().up(-high), ModelFx.Ease.IN);
            ParticleShapes.model(sl, pillar, foot, anyYaw(sl), 0, 0);
            ring(sl, foot, 0.2, 1.3, 16, 2, 0xC0FFFFFF);
            if (one != player) {                                                                  // from the fuller to the emptier
                Vec3 a = chest(one), b = chest(player);
                boolean gives = now >= full(player);
                Later.run(sl, 10, () -> ParticleShapes.slashBetween(sl, CARRIED.lifetime(20).sweep(16), gives ? a : b, gives ? b : a));
            }
        }
        if (great) {
            winds(sl, player, 44, 1.1f, 0xFFF4F0D2);
            for (LivingEntity one : all) scatter(sl, WARM.size(0.05f), one, 4, 0.02);
        }
        ring(sl, groundUnder(player, sl), 1, great ? 13 : 9, 30, runsLevel, 0xD0FFFFFF);
        sound(sl, chest(player), great ? "great_equilibrium" : "equilibrium", 1.2f, 1f);
    }

    private static float full(LivingEntity one) {
        return Mth.clamp(one.getHealth() / Math.max(1f, one.getMaxHealth()), 0.05f, 1f);
    }

    // =========================
    // Saves (part 6)
    // =========================

    /** One Virus: you fell at 'from' and stand up out of 'host' (call before the host is removed). */
    public static void oneVirus(Player player, Vec3 from, LivingEntity host) {
        ServerLevel sl = level(player);
        if (sl == null || host == null || host.level() != sl) return;
        Vec3 fell = from == null ? player.position() : from, out = host.position();
        float k = wide(host), h = tall(host);
        // what you were falls in where you fell ...
        ParticleShapes.model(sl, FIGURE.scale(PERSON).lifetime(54).fade(0, 14).key(1, ModelFx.pose().frame(0)).key(20, ModelFx.pose().frame(5), ModelFx.Ease.IN), fell, player.yBodyRot, 0, 0);
        ParticleShapes.sphere(sl, GRAIN, fell.add(0, 1, 0), 0.7, 18);
        sound(sl, fell, "self_crumbles", 0.7f, 0.9f);
        // ... runs over the ground as sand ...
        Vec3 way = out.subtract(fell);
        double far = way.length();
        ParticleShapes.slashBetween(sl, CARRIED.width(0.5f).lifetime(20).sweep(14), fell.add(0, 0.2, 0), out.add(0, 0.2, 0));
        int steps = (int) Mth.clamp(far, 3, 14);
        Later.times(sl, 2, 1, steps, i -> {
            Vec3 at = fell.add(way.scale((i + 0.5) / steps));
            ParticleShapes.burst(sl, BLOWN, at.add(0, 0.2, 0), 3, 0.02, 0.07);
            ParticleShapes.spawn(sl, LIVING, at.add(0, 0.3, 0), new Vec3(0, 0.02, 0));
        });
        // ... and arms of sand open round the host, and it is you who stands there
        ParticleShapes.model(sl, ARMS.scale(1.15f * k, 0.95f * h, 1.15f * k).lifetime(58).fade(0, 14).key(0, ModelFx.pose().frame(0).up(-2f * h)).key(8, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(15, ModelFx.pose().frame(1).scale(1.05f))
                .key(23, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT_BACK).key(34, ModelFx.pose().frame(2.15f)).key(58, ModelFx.pose().frame(3), ModelFx.Ease.IN), out, host.yBodyRot, 0, 0);
        winds(sl, host, 22, 1.15f, 0xFFD4D8B4);
        Later.run(sl, 7, () -> sound(sl, out.add(0, 1, 0), "one_virus", 1.5f, 1f));               // it gives 9 ticks into its sound
        Later.run(sl, 16, () -> {
            wave(sl, out, 5, 1f, 24, 0, 0xFFFFFFFF);
            ring(sl, out, 1, 8, 28, 2, 0xE0E4E6C4);
            ParticleShapes.burst(sl, GRAIN, out.add(0, 1.1 * h, 0), 44, 0.1, 0.4);
            ParticleShapes.burst(sl, LIVING.size(0.09f), out.add(0, 1.1 * h, 0), 16, 0.05, 0.16);
            ParticleShapes.ring(sl, DUST, out.add(0, 0.3, 0), 0.8, 14, 0.14);
        });
    }

    /** A Sand Self takes shape. Call once it is in the world; it is dressed in sand from then on. */
    public static void selfRises(Player player, LivingEntity self) {
        ServerLevel sl = level(self);
        if (sl == null) return;
        dress(self, SandBody.Kind.SELF);
        rises(sl, self, 0xFFFFFFFF);
        pours(sl, self.position(), self.getBbHeight() + 1.6f, 1.1f, 16, 0);
        if (player != null && player.level() == sl) ParticleShapes.slashBetween(sl, THREAD, chest(player), chest(self));
        sound(sl, chest(self), "self_rises", 0.9f, 1f);
    }

    /** A Sand Self dies in your place. */
    public static void selfTakesBlow(Player player, LivingEntity self) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 you = chest(player);
        // for a blink it is you who is sand
        ParticleShapes.model(sl, FIGURE.scale(PERSON * 1.06f).color(0xD0FFFFFF).lifetime(9).fade(0, 6).key(0, ModelFx.pose().frame(0)).key(9, ModelFx.pose().frame(0.4f).scale(1.12f)), player.position(), player.yBodyRot, 0, 0);
        ParticleShapes.burst(sl, GRAIN, you, 24, 0.08, 0.28);
        if (self != null && self.level() == sl) {
            ParticleShapes.slashBetween(sl, CARRIED.width(0.4f).lifetime(14).sweep(5), you, chest(self));
            fallsIn(self, 14);
            ParticleShapes.burst(sl, GRAIN, chest(self), 26, 0.1, 0.34);
            ring(sl, self.position(), 0.4, 3.5, 18, 0, 0xE0FFFFFF);
        }
        sound(sl, self != null && self.level() == sl ? chest(self) : you, "self_blow", 1.1f, 1f);
    }

    /** A Sand Self falls to sand without having saved anyone. */
    public static void selfCrumbles(LivingEntity self) {
        ServerLevel sl = level(self);
        if (sl == null) return;
        fallsIn(self, SandBody.CRUMBLE_TICKS);
        sound(sl, chest(self), "self_crumbles", 0.8f, 1f);
    }

    /** Lost for good: a heart of max health is gone until you sleep. */
    public static void heartLost(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        ParticleShapes.modelOnTurning(sl, HEART.scale(0.55f).lifetime(44).fade(3, 12).key(0, ModelFx.pose().forward(0.55f).scale(0.3f).frame(0)).key(8, ModelFx.pose().forward(1.05f).scale(1f), ModelFx.Ease.OUT_BACK).key(12, ModelFx.pose().scale(1.12f)).key(16, ModelFx.pose().scale(1f))
                .key(18, ModelFx.pose().frame(1)).key(26, ModelFx.pose().frame(1.05f)).key(44, ModelFx.pose().frame(2).up(-0.35f), ModelFx.Ease.IN), player, new Vec3(0, player.getBbHeight() * 0.68, 0), 0, 0, 0);
        Later.run(sl, 26, () -> {
            if (here(sl, player)) ParticleShapes.burst(sl, GRAIN, chest(player).add(Spells.flatLook(player)), 12, 0.02, 0.08);
        });
        Later.run(sl, 13, () -> sound(sl, chest(player), "heart_lost", 1f, 1f));                   // its second beat is the crack
    }

    // =========================
    // The end (part 8)
    // =========================

    /** Small or Great Ragnarok begins: horn, sky, falling ash for 'ticks'. */
    public static void ragnarokBegins(Player player, double radius, int ticks, boolean great) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(20, ticks);
        HourglassSky.ragnarok(player, radius, lasts, great);
        Vec3 ground = groundUnder(player, sl);
        if (great) ragnarokHorn(player, 0);
        else everywhere(sl, chest(player), HEARD, "ragnarok_small", 1.3f);
        double wide = Mth.clamp(radius, 6, 48);
        wave(sl, ground, wide * 0.6, great ? 2.6f : 1.5f, 40, 6, 0xFFB49C8C);
        ring(sl, ground, 1, wide, 50, 8, 0xE0C09078);
        ParticleShapes.ring(sl, DUST.color(0xB04A4843), ground.add(0, 0.4, 0), 1.5, 26, 0.26);
        ParticleShapes.burst(sl, FLYING_EMBER, chest(player), great ? 40 : 20, 0.05, 0.25);
        coals(sl, player, ground, great ? 8 : 4, 4, Math.min(16, wide), 14);
        going(sl, "lh_ragnarok" + player.getUUID(), player, 20, lasts, t -> {                      // as long as it lasts things burn down round you
            if (t < 60) return;
            coals(sl, player, player.position(), great ? 2 : 1, 4, 15, 0);
            if (t % 100 == 0) ring(sl, groundUnder(player, sl), 1, great ? 18 : 11, 44, 0, 0xA0A08070);
        });
    }

    /** The Great Ragnarok's horn: 0 beginning, 1 middle, 2 end. ragnarokBegins blows the first and ragnarokEnds the last by themselves. */
    public static void ragnarokHorn(Player player, int which) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int call = Mth.clamp(which, 0, 2);
        Vec3 middle = player.position();
        everywhere(sl, player.getEyePosition(), HORN_HEARD, call == 0 ? "horn_begin" : call == 1 ? "horn_middle" : "horn_end", 1.6f);
        int blows = 104, breaks = 61;                                                             // horn_end gives way after 3 seconds
        for (ServerPlayer viewer : sl.players()) {                                                // everybody has it before them in the sky, on the far side of the holder
            if (viewer.distanceToSqr(middle) > HORN_HEARD * HORN_HEARD) continue;
            Vec3 way = middle.subtract(viewer.position()).multiply(1, 0, 1);
            way = way.length() < 10 ? Spells.flatLook(viewer) : way.normalize();
            Vec3 right = way.cross(Spells.UP), at = viewer.position().add(way.scale(HORN_AWAY)).add(right.scale(-6)).add(0, HORN_HIGH, 0);
            float yaw = Spells.yawOf(right);                                                      // from the side, its mouth to the right
            ModelFx horn = GREAT_HORN.scale(HORN).color(call == 0 ? 0xFFFFFFFF : call == 1 ? 0xFFE6CDBE : 0xFFE0B49C).lifetime(blows + 20).fade(16, 24).key(0, ModelFx.pose().frame(call == 2 ? 1 : 0.6f * call).up(-4).scale(0.9f)).key(14, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT);
            for (int t = 18, n = 0; t < (call == 2 ? breaks - 4 : blows - 8); t += 4, n++) horn = horn.key(t, ModelFx.pose().scale(n % 2 == 0 ? 1.02f : 1f));     // it shakes with its own voice
            if (call == 1) horn = horn.during(30, 44, ModelFx.pose().frame(1), ModelFx.Ease.OUT);
            if (call == 2) horn = horn.key(breaks, ModelFx.pose().frame(1.1f)).key(blows + 20, ModelFx.pose().frame(2).up(-9), ModelFx.Ease.IN);
            ParticleShapes.modelFor(viewer, horn, at, yaw, 0, 0);
            Vec3 mouth = at.add(right.scale(HORN * 0.45)).add(0, HORN * 0.95, 0);
            for (int i = 0; i < (call == 2 ? 2 : 4); i++)                                         // its breath goes out in rings
                ParticleShapes.modelFor(viewer, RING.color(0xB0C9A08A).scale(7, 1, 7).delay(16 + i * 20).lifetime(34).fade(4, 22).key(0, ModelFx.pose().scale(0.3f).up(0)).key(34, ModelFx.pose().scale(1.5f).up(12), ModelFx.Ease.OUT), mouth, yaw, 90, 0);
        }
    }

    /** It ends as it should: the reckoning. */
    public static void ragnarokEnds(Player player, double radius, boolean great) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stop("lh_ragnarok" + player.getUUID());
        if (great) ragnarokHorn(player, 2);
        Vec3 ground = groundUnder(player, sl);
        double wide = Mth.clamp(radius, 6, 48);
        everywhere(sl, chest(player), Math.max(HEARD, wide + 16), "ragnarok_ends", 1.5f);
        // everything is drawn in, there is a breath of nothing, and it goes out over the land
        ring(sl, ground, wide, 1, 14, 0, 0xF0C08A70);
        ring(sl, ground, wide * 0.6, 1, 12, 3, 0xE0A08070);
        ParticleShapes.sphere(sl, FLYING_EMBER.gravity(0).lifetime(10, 2), chest(player), 2.4, 24);
        for (int i = 0; i < 3; i++) wave(sl, ground, wide * (0.5 + 0.25 * i), great ? 3.4f - 0.5f * i : 2f, 44, 17 + i * 5, i == 0 ? 0xFFFFB48C : 0xFFB0988A);
        ring(sl, ground, 1, wide, 50, 18, 0xF0E09070);
        ring(sl, ground, 1, wide * 0.7, 60, 26, 0xD0C9C5BA);
        coals(sl, player, ground, great ? 10 : 5, 3, Math.min(18, wide), 20);
        Later.run(sl, 18, () -> {
            ParticleShapes.burst(sl, FLYING_EMBER, ground.add(0, 1, 0), great ? 70 : 36, 0.15, 0.6);
            ParticleShapes.burst(sl, BLOWN, ground.add(0, 1, 0), great ? 70 : 36, 0.15, 0.55);
            ParticleShapes.ring(sl, DUST.color(0xC04A4843), ground.add(0, 0.5, 0), 2, 30, 0.4);
        });
        for (ServerPlayer viewer : sl.players()) {                                                // then the ash comes down on everybody
            if (viewer.distanceToSqr(ground) > (wide + 16) * (wide + 16)) continue;
            Later.times(sl, 30, 5, 8, i -> {
                if (!here(sl, viewer)) return;
                for (int n = 0; n < 5; n++) ParticleShapes.spawnFor(viewer, ASH, viewer.position().add(SpellFx.jitter(8)).multiply(1, 0, 1).add(0, viewer.getY() + 5 + n * 0.5, 0), new Vec3(0, -0.06, 0));
            });
        }
        Later.run(sl, 40, () -> HourglassSky.ragnarokEnds(player));
    }

    /** ... and this one falls to it (a boss only loses health). */
    public static void ragnarokTakes(LivingEntity victim, boolean boss) {
        ServerLevel sl = level(victim);
        if (sl == null || !few(sl, "taken", MOST_TAKEN)) return;
        if (boss) {
            float k = wide(victim);
            ParticleShapes.modelOnTurning(sl, CRUST.color(0xFFC89A84).scale(k, tall(victim), k).lifetime(40).fade(1, 14).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(22, ModelFx.pose().frame(2)).key(40, ModelFx.pose().frame(0).up(-0.4f), ModelFx.Ease.IN), victim, Vec3.ZERO, 0, 0, 0);
            scatter(sl, GRAIN, victim, 14, 0.14);
        } else {
            SandBody.crumble(victim, 22, 0xFFA8968A);
        }
        scatter(sl, FLYING_EMBER, victim, 7, 0.05);
        if (rarely(sl, "taken_sound", 3)) sound(sl, chest(victim), "ragnarok_takes", 0.8f, 1f);
    }

    /** It ended for nothing. */
    public static void ragnarokStops(Player player, double radius) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stop("lh_ragnarok" + player.getUUID());
        HourglassSky.ragnarokEnds(player);
        Vec3 ground = groundUnder(player, sl);
        double wide = Mth.clamp(radius, 6, 48);
        ring(sl, ground, 1, wide * 0.5, 40, 0, 0x90C9C5BA);                                        // a sigh of dust, no wave
        ParticleShapes.burst(sl, ASH, player.position().add(0, 3, 0), 24, 0.03, 0.14);
        heap(sl, ground, 1.2f, 50, 4);
        everywhere(sl, player.getEyePosition(), Math.max(HEARD, wide + 16), "ragnarok_stops", 1.2f);
    }

    /** Certain Death is ready: your next blow can't miss. Only the holder sees it. */
    public static void certainDeathReady(Player player) {
        if (!(player instanceof ServerPlayer holder) || level(player) == null) return;
        ParticleShapes.modelOnFor(holder, DEATH_DIAL.scale(0.75f).lifetime(44).fade(4, 18).spin(-1.5f).key(0, ModelFx.pose().scale(1.8f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), holder, new Vec3(0, 0.06, 0), 0, 0, 0);
        Vec3 hand = SpellFx.handOf(holder, level(player));
        if (hand != null) for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(holder, FLYING_EMBER, hand.add(Spells.flatLook(holder).scale(0.5)).add(SpellFx.jitter(0.12)), new Vec3(0, 0.015, 0));
        soundFor(holder, holder.getEyePosition(), "certain_ready", 0.8f, 1f);
    }

    /** ... it lands and Dying starts. */
    public static void certainDeath(Player player, LivingEntity target) {
        ServerLevel sl = level(target);
        if (sl == null) return;
        float k = wide(target), h = tall(target);
        Vec3 feet = target.position();
        ParticleShapes.modelOn(sl, DEATH_DIAL.scale(1.15f * k, 1, 1.15f * k).lifetime(60).fade(1, 20).spin(1.2f).key(0, ModelFx.pose().scale(0.2f)).key(4, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT).key(8, ModelFx.pose().scale(1f)), target, new Vec3(0, 0.07, 0), 0, 0, 0);
        // the hand of the clock comes down on them, through and through
        float size = 1.15f * h;
        ParticleShapes.model(sl, BLACK_HAND.scale(size).lifetime(46).fade(0, 14).key(0, ModelFx.pose().up(5.5f * h).scale(1.1f)).key(3, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.IN).during(3, 6, ModelFx.pose().roll(5)).during(6, 9, ModelFx.pose().roll(-3)).during(9, 12, ModelFx.pose().roll(0))
                .key(30, ModelFx.pose().up(0)).key(46, ModelFx.pose().up(-1.2f * h), ModelFx.Ease.IN), feet, player == null ? target.getYRot() : facing(player, target), 0, 8);
        Later.run(sl, 3, () -> {
            sound(sl, chest(target), "certain_death", 1.5f, 1f);
            ring(sl, feet, 0.5, 5 * k, 20, 0, 0xF0C8703C);
            ParticleShapes.burst(sl, FLYING_EMBER, chest(target), 26, 0.06, 0.3);
            ParticleShapes.burst(sl, GRAIN.color(0xFF4A4843), chest(target), 24, 0.08, 0.3);
            ParticleShapes.ring(sl, DUST.color(0xC02A2623), feet.add(0, 0.2, 0), 0.6, 12, 0.14);
        });
    }

    // =========================
    // Prices (part 10)
    // =========================

    /** A few particles before the holder's eyes, low, for them alone. */
    private static void before(ServerPlayer holder, ParticleFx particle, int count, double up) {
        Vec3 look = Spells.flatLook(holder), at = holder.getEyePosition().add(look.scale(0.9)).add(0, -0.45, 0);
        for (int i = 0; i < count; i++) ParticleShapes.spawnFor(holder, particle, at.add(SpellFx.jitter(0.5).multiply(1, 0.3, 1)), new Vec3(0, up, 0).add(SpellFx.jitter(0.012)));
    }

    /** A fight begins and your blows are still weak. Only the holder. */
    public static void slowStart(Player player) {
        if (!(player instanceof ServerPlayer holder) || level(player) == null) return;
        before(holder, GRAIN, 10, -0.02);                                                         // the sand sits in your arms
        ParticleShapes.modelOnFor(holder, RING.color(0x80FFFFFF).scale(1.4f, 1, 1.4f).lifetime(26).fade(2, 14).key(0, ModelFx.pose().scale(1f)).key(26, ModelFx.pose().scale(0.35f), ModelFx.Ease.IN), holder, new Vec3(0, 0.08, 0), 0, 0, 0);
        soundFor(holder, holder.getEyePosition(), "slow_start", 0.5f, 1f);
    }

    /** ... they are no longer. */
    public static void slowStartOver(Player player) {
        if (!(player instanceof ServerPlayer holder) || level(player) == null) return;
        before(holder, BLOWN, 10, 0.03);
        ParticleShapes.modelOnFor(holder, RING.color(0x90FFFFFF).scale(2f, 1, 2f).lifetime(18).fade(1, 12).key(0, ModelFx.pose().scale(0.3f)).key(18, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), holder, new Vec3(0, 0.08, 0), 0, 0, 0);
        soundFor(holder, holder.getEyePosition(), "slow_over", 0.5f, 1f);
    }

    /** The hourglass ages its holder (downside 3, and each Hour). Only the holder. */
    public static void ages(Player player) {
        if (!(player instanceof ServerPlayer holder) || level(player) == null) return;
        before(holder, ASH.lifetime(40, 20), 9, 0.012);                                           // a little of you goes
        soundFor(holder, holder.getEyePosition(), "ages", 0.6f, 1f);
    }

    /** A heal of yours is refused. Only the holder. */
    public static void noHealing(Player player) {
        ServerLevel sl = level(player);
        if (!(player instanceof ServerPlayer holder) || sl == null || !rarely(sl, "noheal" + player.getUUID(), 30)) return;
        Vec3 at = holder.getEyePosition().add(Spells.flatLook(holder).scale(1.3)).add(0, -0.25, 0);
        ParticleShapes.spawnFor(holder, DOWN, at, new Vec3(0, -0.02, 0));
        before(holder, GRAIN, 4, -0.02);
        soundFor(holder, holder.getEyePosition(), "no_healing", 0.45f, 1f);
    }

    /** Food in your bags rots. Only the holder. */
    public static void spoils(Player player) {
        ServerLevel sl = level(player);
        if (!(player instanceof ServerPlayer holder) || sl == null || !rarely(sl, "spoils" + player.getUUID(), 40)) return;
        Vec3 hip = holder.position().add(0, holder.getBbHeight() * 0.5, 0).add(Spells.rightOf(holder).scale(0.35)).add(Spells.flatLook(holder).scale(0.35));
        for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(holder, SPOILED, hip.add(SpellFx.jitter(0.12)), new Vec3(0, 0.03, 0).add(SpellFx.jitter(0.02)));
        soundFor(holder, holder.getEyePosition(), "spoils", 0.45f, 1f);
    }

    /** A full night's sleep: the aging is gone, the hearts are back. */
    public static void rested(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        // the heart that fell to dust gathers again, in the only warm light this thing has
        ParticleShapes.modelOnTurning(sl, HEART.color(0xFFFFDCA8).unshaded().scale(0.5f).lifetime(50).fade(6, 16).key(0, ModelFx.pose().forward(1.05f).frame(2)).key(20, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(25, ModelFx.pose().scale(1.18f), ModelFx.Ease.OUT).key(32, ModelFx.pose().scale(1f))
                .key(50, ModelFx.pose().forward(0.3f).scale(0.6f), ModelFx.Ease.IN), player, new Vec3(0, player.getBbHeight() * 0.68, 0), 0, 0, 0);
        ParticleShapes.ring(sl, WARM, player.position().add(0, 0.2, 0), 0.8, 14, 0.02);
        scatter(sl, WARM, player, 12, 0.02);
        sound(sl, chest(player), "rested", 0.9f, 1f);
    }

    // =========================
    // Cleaning up
    // =========================

    /** The hourglass stopped working for this player (put away, sealed, dead, gone): whatever hangs on them is taken down. From HourglassWiring. */
    static void ended(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        stop("lh_ragnarok" + player.getUUID());
        Deque<Filed> hanging = FILED.remove(player.getUUID());
        if (hanging != null) for (Filed one : hanging) ParticleShapes.clearModels(sl, player, one.tag);
        HourglassSky.ends(player);
    }

    /** For tests: is something shown on this one for as long as it lasts? */
    static boolean isGoing(Entity one) {
        for (String key : GOING.keySet()) if (key.endsWith(one.getUUID().toString())) return true;
        return false;
    }

    @SubscribeEvent
    public static void onHourglassFxLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID who = event.getEntity().getUUID();
        FILED.remove(who);
        stop(SEALING_TAG + who);
        stop("lh_ragnarok" + who);
    }

    @SubscribeEvent
    public static void onHourglassFxServerStops(ServerStoppingEvent event) {
        GOING.clear();
        LATELY.clear();
        IN_TICK.clear();
        FILED.clear();
    }
}
