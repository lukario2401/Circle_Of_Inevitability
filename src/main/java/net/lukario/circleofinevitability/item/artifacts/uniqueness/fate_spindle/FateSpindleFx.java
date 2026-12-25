package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLooks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Showing;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLooks.*;

/**
 * Everything The Fate Spindle looks and sounds like in the world (part 9): one method for each moment, called on the server by
 * the part whose moment it is. All of it is looks: nothing here hurts, moves or changes anyone, and a call with null or on
 * the client does nothing.
 *
 * It belongs to the Eternal Edict Pathway: moonlit silver, river blue, white linen, dark violin wood; what is done to an enemy is
 * nearly black with a silver edge, and red only where something is cut. Where a moment is one of the pathway's own (a false death,
 * a weave, three fates, an end that is named...) it is the pathway's look (EternalEdictLooks) with something of the spindle's
 * laid over it: its carved eye that opens or shuts, a thread that runs off it, one of the three women.
 *
 *   - Frequent moments (threads, weaves, shares, the river, knots) are a line and a few drops, never more than so often for one
 *     creature or so many in one tick (Showing.rarely, few).
 *   - Big ones (unsealed, a law spoken, a broken law punished, Fate that collects, the Grand Symphony) come in layers. Lists are cut
 *     at MOST_SHOWN. The largest is the Grand Symphony with 68 models and about 160 particles in all its 17 seconds, at most 17
 *     models in one tick; everything else stays under 35 models and 80 particles for a whole moment (what is held for long, like the
 *     threads of a web, is drawn again every few ticks).
 *   - What is seen meets its sound: when each strikes is listed at the top of sounds.py, and named here where it is used.
 *   - Only the bearer sees and hears: picked, fails, sensation, premonition, pryingLine, anchorBeat (its viewer), debtGrows, debtPaid
 *     (all but the hand that lets go), debtTick (all but the hand), heartTorn, heartsMended, dreamless, blind, and eyeless apart from the
 *     cloth.
 *   - The bearer has to see where they are going: what is wound round them they do not see (unseenByWearer), what happens in their
 *     hand is small (HAND_...), and what stands over their head they get to see once more, small and far before them (inOwnSight).
 *   - Music goes with whoever plays it (music) and stops when it is broken off (hush).
 *   - The three women, the river, the words of an Edict and the blade in the hand are drawn by SpindleLadies, SpindleRiver,
 *     SpindleEdictWords and SpindleBladeLook; their moments pass through here for their sounds. The women take a moment to stand up:
 *     whoever is to lead before that waits (ladiesStand and ladyLeads may be called in the same tick as unsealed).
 *   - What goes on for a while ends by itself, with its own last moment (webEnds, tangleEnds, forkFades...), with ended(), at
 *     logout and when the server stops.
 *
 * Models and the pictures on the screen: tools/model_gen/fate_spindle/fx.py says what each one is. Sounds: ModSounds.FATE_SPINDLE
 * ("fate_spindle.<name>", tools/model_gen/fate_spindle/sounds.py); a name that is not there plays nothing. /spindlefx plays them all
 * (FateSpindleFxPreview). The names are final: a moment that has no method gets a new one.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FateSpindleFx {

    /** The three women, as Turning.Lady.ordinal(). */
    public static final int GATHERER = 0, WEAVER = 1, JUDGE = 2;

    // =========================
    // Numbers (looks only; the balance is SpindleTuning's)
    // =========================

    /** Of a list (the caught, whoever a blow is shared with) only so many are drawn. */
    public static final int MOST_SHOWN = 12;
    /** How far the great moments are heard as if they were near (blocks). */
    private static final double HEARD = 48;
    /** Of a tick: so many of these at most, all together. */
    private static final int MOST_THREADS = 8, MOST_WEAVES = 8, MOST_LINES = 40, MOST_RIVER = 6;
    /** One movement of the Grand Symphony, and all of it with its beginning and its last chord (sounds.py). */
    private static final int MOVEMENT = 100, GRAND = 520;
    /** The women stand up so many ticks after the eye began to open, and one steps forward as long after that. */
    private static final int STANDS_UP = 13;
    /** Blade of Fate: so many ticks after it is raised it comes down (sounds.py), and SpindleBlade cuts with it. */
    static final int GREAT_BLADE_LANDS = 8;
    /** Ticks until the blade of edictPunishes comes down: the stroke waits for it (EdictRules). */
    static final int LAW_BLADE_LANDS = 8;
    /** The hand of Fate: its size, how high it waits, how low it has come when the time is up. */
    private static final float HAND_SIZE = 2.15f, HAND_WAITS = 14f, HAND_NEAR = 5f;
    /** The colour of each woman; the last is nobody's. */
    private static final int[] HERS = {0xFF8FB4D8, 0xFFE9DDBE, 0xFFB9A2AC, 0xFFE6EEF8};
    /** Of what is done to an enemy: a ring on the ground. */
    private static final int NEARLY_BLACK = 0xE0303648;
    /** How the staves of the Grand Symphony grow with each movement (0: the taps before the first). */
    private static final float[] STAVES = {1.1f, 1.35f, 1.6f, 1.9f};
    /** Its sounds, one after the other: whoever breaks it off silences them. */
    private static final List<String> GRAND_PARTS = List.of("grand_begins", "grand_movement_1", "grand_movement_2", "grand_movement_3", "grand_crescendo");

    // =========================
    // Particles and lines of its own (the rest are the pathway's)
    // =========================

    /** What an enemy loses: threads that have gone dark. */
    private static final ParticleFx DARK_SNIPPET = SNIPPET.color(0xF0303648).endColor(0x00101219);
    /** Gold is for what is given back. */
    private static final ParticleFx MENDING = GLINT.color(0xFFFFF3D6).endColor(0x00E0C070);
    /** The same things in the bearer's own hand: half a block from their eyes, where the others would fill the sight. */
    private static final ParticleFx HAND_GLINT = small(GLINT), HAND_SNIPPET = small(SNIPPET), HAND_CUT = small(CUT_SNIPPET), HAND_NOTE = small(NOTES);
    private static final ParticleFx COLD_FIRE = ParticleFx.of("fx/wisp").color(0xD0FFEFC4).endColor(0x008FB4D8).size(0.12f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(18, 10).gravity(-0.05f).friction(0.92f).glow();
    /** Near-black with a pale heart: a thread that does harm. */
    private static final SlashFx DARK_THREAD = SlashFx.line("slash/smooth").color(0xE0141620).core(0xD0C8D4E6).translucent().width(0.11f).taper(SlashFx.Taper.UNIFORM).lifetime(12).sweep(5);
    private static final SlashFx RED_TIP = SlashFx.line("slash/smooth").color(0xE0B03A4A).core(0xF0FFD0D6).translucent().width(0.09f).taper(SlashFx.Taper.COMET).lifetime(10).sweep(4);

    // =========================
    // Models (tools/model_gen/fate_spindle/fx.py says what each one is)
    // =========================

    private static final ModelFx EYE = middle("eye").frames(5).smooth().glow().seeThrough();
    private static final ModelFx LOOSENED = lit(middle("loosened")).frames(4).smooth(), SKEIN = lit(made("skein")).frames(2).smooth();
    private static final ModelFx FORK = lit(made("fork")).frames(4).smooth(), ANCHOR = made("anchor").glow().seeThrough(), ANCHOR_LINE = lit(made("anchor_line")).frames(3).smooth();
    private static final ModelFx SCAR = middle("scar").frames(3).smooth().glow().seeThrough(), TANGLE = middle("tangle").frames(3).smooth().glow().seeThrough();
    private static final ModelFx WEB_NODE = lit(middle("web_node")), CORD = middle("debt_cord").frames(9).smooth().glow().seeThrough();
    private static final ModelFx HAND = made("hand").pivot(8, 14, 8).frames(4).smooth().glow().seeThrough(), LAW_BLADE = made("law_blade").glow().seeThrough();
    private static final ModelFx RIFT = made("rift").frames(3).smooth().glow().seeThrough(), GASH = middle("gash").frames(3).smooth().glow().seeThrough();
    private static final ModelFx BLESSING = middle("blessing").frames(3).smooth().glow().seeThrough(), BALANCE = middle("balance").frames(3).smooth().glow().seeThrough();
    private static final ModelFx HEART = middle("thread_heart").frames(4).smooth().glow().seeThrough(), FAN = lit(made("fan")).frames(4).smooth();
    private static final ModelFx STAVE = lit(made("grand_stave")), PAGE = middle("page").frames(3).smooth().glow().seeThrough(), NEEDLE = middle("needle").glow().seeThrough();
    private static final ModelFx FLAME = lit(made("pale_flame")).frames(3);
    // the pathway's, where one of them is a part of something new
    private static final ModelFx COCOON = shining("cocoon"), CUT_STRAND = shining("cut_strand").frames(5).smooth(), CLEFT = shining("cleft"), SEAL = shining("word_seal_ground");
    private static final ModelFx LETTERS = shining("letter_ring").pivot(8, 8, 8).frames(2).smooth(), RIBBON = shining("stave_ribbon").pivot(8, -16, 8), WOUND = shining("wound_threads").pivot(8, -16, 8);
    private static final ModelFx TIMER = shining("timer").pivot(8, 8, 8).frames(9), WEB = shining("web"), PANE = ModelFx.of("blade_of_fate/past_pane").pivot(8, 8, 8).frames(8).glow().seeThrough();
    private static final ModelFx OWN_LIPS = ModelFx.of("blade_of_fate/sewn_lips").pivot(8, 8, 8).frames(7).smooth().glow().seeThrough();
    private static final ModelFx GREAT_BLADE = ModelFx.of("blade_of_fate/fate_blade").pivot(8, 3.4f, 8).frames(5).smooth().glow().seeThrough();

    private static ParticleFx small(ParticleFx fx) {
        float size = fx.startSize(), end = fx.finalSize();
        return fx.size(size * 0.45f).endSize(end * 0.4f);
    }

    private static ModelFx made(String name) {
        return ModelFx.of("fate_spindle/moments/" + name);
    }

    /** One that turns round its middle. */
    private static ModelFx middle(String name) {
        return made(name).pivot(8, 8, 8);
    }

    /** Made of light: as bright by night, whichever way it faces. */
    private static ModelFx lit(ModelFx model) {
        return model.glow().unshaded().seeThrough();
    }

    private static final String SEALING = "fs_sealing", PLAYING = "fs_playing", GRANDLY = "fs_grand", OPENING = "fs_opening", PRYING = "fs_prying", FORKED = "fs_fork_", ENDING = "fs_end", CARRIED = "fs_river", RESTING = "fs_rest_", AIMS = "fs_aims", LIVED = "fs_lived", RISING = "fs_rising";
    private static final String WEB_TAG = "fs_web", TIE_TAG = "fs_tie", DEATH_TIE_TAG = "fs_death_tie", SCAR_TAG = "fs_scar", BROKEN_TAG = "fs_broken", FEAR_TAG = "fs_fear", LIPS_TAG = "fs_lips", CLOTH_TAG = "fs_cloth", UNHEALED_TAG = "fs_unhealed",
            HAND_TAG = "fs_hand", CORD_TAG = "fs_cord";

    // =========================
    // What is being shown
    // =========================

    private static final Showing SHOWN = new Showing();

    /** Those who hang in one web, and the key its lines go on under. */
    private record Web(String key, List<LivingEntity> caught) {}

    /** Two who are tied by this bearer, or one alone who waits for a death ('other' is null). */
    private record Tie(String key, @Nullable UUID by, LivingEntity one, @Nullable LivingEntity other) {}

    /** Where a fork is marked, and until when. */
    private record Mark(ServerLevel sl, Vec3 at, long until) {}

    /** Fate counts for this bearer: of so many ticks so many are left, told at this time. */
    private record Clock(int of, int left, long told) {}

    private static final Map<UUID, Web> WEBS = new HashMap<>();
    private static final Map<UUID, Tie> TIES = new HashMap<>();
    /** Those tied to the next death: one can be in a knot with another as well. */
    private static final Map<UUID, Tie> DEATH_TIES = new HashMap<>();
    private static final Map<UUID, Mark> STANDING = new HashMap<>();
    /** Who leads first (-1: not told yet) and in which round, for those behind whom the women are still to stand up. */
    private static final Map<UUID, int[]> FIRST = new HashMap<>();
    private static final Map<UUID, Clock> CLOCKS = new HashMap<>();
    /** How much of the ledger each bearer saw last (0..1). */
    private static final Map<UUID, Float> OWED = new HashMap<>();
    private static int websMade;

    private FateSpindleFx() {}

    // =========================
    // Shared pieces
    // =========================

    private static @Nullable ServerLevel level(@Nullable Entity entity) {
        return entity != null && entity.level() instanceof ServerLevel sl ? sl : null;
    }

    private static @Nullable UUID idOf(@Nullable Entity entity) {
        return entity == null ? null : entity.getUUID();
    }

    private static boolean here(ServerLevel sl, @Nullable Entity one) {
        return Showing.here(sl, one);
    }

    /** Still in this world, also when it is just dying of what is shown. */
    private static boolean inWorld(ServerLevel sl, @Nullable Entity one) {
        return one != null && one.level() == sl;
    }

    /** The middle of a body. */
    private static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.58, 0);
    }

    /** The same, counted from the feet (what is stuck to someone). */
    private static Vec3 chestHigh(Entity entity) {
        return new Vec3(0, entity.getBbHeight() * 0.58, 0);
    }

    /** How much larger than a player it is: across, and in height. */
    private static float wide(Entity entity) {
        return Mth.clamp(entity.getBbWidth() / 0.6f, 0.6f, 5f);
    }

    private static float tall(Entity entity) {
        return Mth.clamp(entity.getBbHeight() / 1.8f, 0.4f, 4f);
    }

    /** What hangs over a head or before a breast grows with its bearer, but slower. */
    private static float sign(Entity entity) {
        return Mth.clamp(0.75f + 0.25f * tall(entity), 0.7f, 1.6f);
    }

    private static float anyYaw(ServerLevel sl) {
        return sl.getRandom().nextFloat() * 360;
    }

    /** The yaw of something at 'at' that looks at this player. */
    private static float facing(@Nullable Player player, Entity at) {
        if (player == null) return at.getYRot();
        Vec3 way = player.position().subtract(at.position());
        return way.multiply(1, 0, 1).lengthSqr() < 1e-4 ? player.getYRot() + 180 : Spells.yawOf(way);
    }

    private static Vec3 groundUnder(LivingEntity one, ServerLevel sl) {
        Vec3 ground = Spells.groundAt(one, sl, one.position().add(0, 0.2, 0));
        return one.getY() - ground.y > 4 ? one.position() : ground;                                // nothing under them: in the air where they are
    }

    private static int colorOf(int lady) {
        return HERS[lady >= 0 && lady < 3 ? lady : 3];
    }

    /** 1 when the spindle is in the hand on the player's right, -1 when it is in the one on the left. */
    private static int spindleSide(Player player) {
        boolean off = FateSpindle.isSpindle(player.getOffhandItem()) && !FateSpindle.isSpindle(player.getMainHandItem());
        return off == (player.getMainArm() == HumanoidArm.RIGHT) ? -1 : 1;
    }

    /** Where threads come off the spindle: before the hand that holds it. */
    private static Vec3 spindle(Player player) {
        return player.position().add(0, player.getBbHeight() * 0.62, 0).add(Spells.flatLook(player).scale(0.5)).add(Spells.rightOf(player).scale(0.36 * spindleSide(player)));
    }

    /** A place before this player's own eyes: blocks ahead, to the right, up, however they look. */
    private static Vec3 inSight(Player player, double ahead, double right, double up) {
        Vec3 look = player.getLookAngle(), aside = Spells.rightOf(player);
        return player.getEyePosition().add(look.scale(ahead)).add(aside.scale(right)).add(aside.cross(look).scale(up));
    }

    /** One thread runs off the spindle to there, a light along it. */
    private static void runs(ServerLevel sl, Player player, Vec3 to, int ticks) {
        Vec3 from = spindle(player);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(ticks + 6).sweep(ticks), from, to);
        ParticleShapes.slashBetween(sl, SHINE.lifetime(ticks + 4).sweep(ticks), from, to);
    }

    /** An eye that opens, looks for so long, blinks now and then, and shuts. */
    private static ModelFx looking(float scale, int ticks) {
        int lasts = Math.max(24, ticks);
        ModelFx eye = EYE.scale(scale).lifetime(lasts).fade(3, 5).key(0, ModelFx.pose().frame(0).scale(0.6f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(9, ModelFx.pose().frame(3), ModelFx.Ease.OUT);
        for (int t = 50, n = 0; t + 14 < lasts && n < 14; t += 37 + n % 3 * 16 + lasts / 40, n++)
            eye = eye.key(t, ModelFx.pose().frame(3)).key(t + 2, ModelFx.pose().frame(0.4f)).key(t + 5, ModelFx.pose().frame(3));
        return eye.key(lasts - 9, ModelFx.pose().frame(3)).key(lasts - 3, ModelFx.pose().frame(0), ModelFx.Ease.IN);
    }

    /** The spindle's eye before the bearer's own: so far ahead, so high. For the great moments, when what stands over their head is out of their sight. */
    private static void inOwnSight(@Nullable Player player, ModelFx eye, float ahead, float high) {
        if (player instanceof ServerPlayer bearer) beforeEyes(bearer, eye.firstPersonOnly().shownWhileHidden().during(0, 0, ModelFx.pose().forward(ahead).up(high).yaw(180)));
    }

    /** One that stands open, shuts at 'at' and is gone 'after' ticks later. */
    private static ModelFx shutting(float scale, int at, int after) {
        return EYE.scale(scale).lifetime(at + after).fade(3, Math.min(8, after)).key(0, ModelFx.pose().frame(3)).key(Math.max(1, at - 5), ModelFx.pose().frame(3)).key(at, ModelFx.pose().frame(0), ModelFx.Ease.IN);
    }

    /** One thread winds round someone's body, from slack to tight. (They themselves do not see it: it would go across their eyes.) */
    private static ModelFx winding(Entity who, int ticks, float spin) {
        float w = wide(who);
        return SKEIN.unseenByWearer().scale(w, 1.1f * tall(who), w).lifetime(ticks).fade(3, Math.min(8, ticks / 3)).spin(spin);
    }

    /** Bits of thread in a body's own size. (Round a player they are finer and stay below the eyes: they have to see.) */
    private static void scatter(ServerLevel sl, ParticleFx fx, Entity body, int count, double speed) {
        boolean sees = body instanceof Player;
        ParticleFx particle = sees ? small(fx) : fx;
        double w = body.getBbWidth() * (sees ? 0.75 : 0.55), h = body.getBbHeight() * (sees ? 0.75 : 1);
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++)
            ParticleShapes.spawn(sl, particle, body.position().add((random.nextDouble() - 0.5) * 2 * w, h * (0.15 + 0.8 * random.nextDouble()), (random.nextDouble() - 0.5) * 2 * w), SpellFx.jitter(speed));
    }

    /** Whoever of them can be seen here, at most MOST_SHOWN, nobody twice. */
    private static List<LivingEntity> shown(ServerLevel sl, @Nullable List<? extends LivingEntity> all) {
        List<LivingEntity> some = new ArrayList<>();
        if (all != null) for (LivingEntity one : all) {
            if (!inWorld(sl, one) || some.contains(one)) continue;
            some.add(one);
            if (some.size() >= MOST_SHOWN) break;
        }
        return some;
    }

    private static void screen(ServerPlayer player, String picture, int ticks) {
        ScreenImages.showFullScreen(player, "fs_" + picture, "fate_spindle/fx_" + picture, ticks);
    }

    // =========================
    // Sounds
    // =========================

    /** Plays the sound "fate_spindle.<name>" at 'at' for everyone near. Unknown names play nothing. */
    public static void sound(ServerLevel sl, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (sl != null && at != null && event != null) Spells.sound(sl, at, event, volume, SpellFx.wobble(pitch));
    }

    /** Plays it so that only 'player' hears it, at exactly this pitch. */
    public static void soundFor(ServerPlayer player, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = soundEvent(name);
        if (player != null && at != null && event != null) SpellFx.soundFor(player, at, event, volume, pitch);
    }

    /** Heard by everyone within 'reach' of this place as loud as if it were near, from the side where it is, at exactly pitch 1 (music). */
    private static void everywhere(ServerLevel sl, Vec3 middle, double reach, String name, float volume) {
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = middle.subtract(viewer.getEyePosition());
            double far = way.length();
            if (far <= reach) soundFor(viewer, far < 8 ? middle : viewer.getEyePosition().add(way.scale(8 / far)), name, volume, 1f);
        }
    }

    /** Music: it goes with the bearer. Whoever is far from them hears it from their side, as loud as if they were near. */
    private static void music(ServerLevel sl, Player player, double reach, String name, float volume) {
        SoundEvent event = soundEvent(name);
        if (event == null) return;
        for (ServerPlayer viewer : sl.players()) {
            Vec3 way = chest(player).subtract(viewer.getEyePosition());
            double far = way.length();
            if (far > reach) continue;
            if (far < 12) SpellFx.soundFrom(viewer, player, event, volume, 1f);
            else SpellFx.soundFor(viewer, viewer.getEyePosition().add(way.scale(8 / far)), event, volume, 1f);
        }
    }

    /** Whoever still hears this one hears it no longer. */
    private static void hush(ServerLevel sl, Vec3 middle, String name) {
        SoundEvent event = soundEvent(name);
        if (event == null) return;
        for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(middle) < 96 * 96) SpellFx.stopSoundFor(viewer, event);
    }

    /** The sound event "fate_spindle.<name>", or null. */
    public static @Nullable SoundEvent soundEvent(@Nullable String name) {
        RegistryObject<SoundEvent> sound = name == null ? null : ModSounds.FATE_SPINDLE.get(name);
        return sound == null || !sound.isPresent() ? null : sound.get();
    }

    // =========================
    // The spindle itself: unsealing and sealing (part 1)
    // =========================

    /** The eye opens and the threads come loose. The three women step out behind the bearer (ladiesStand follows by itself). */
    public static void unsealed(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        nobodyRises(player);
        float k = tall(player);
        Vec3 ground = groundUnder(player, sl);
        everywhere(sl, chest(player), HEARD, "unsealed", 1.2f);                                    // 9: the eye opens, 20: the women's voices
        // it comes up over the bearer, asleep; it trembles, and opens
        ParticleShapes.modelOnTurning(sl, EYE.scale(1.35f * k).lifetime(74).fade(2, 14).key(0, ModelFx.pose().frame(0).scale(0.2f).up(-0.8f)).key(5, ModelFx.pose().scale(1f).up(0), ModelFx.Ease.OUT_BACK).key(7, ModelFx.pose().frame(0.25f)).key(9, ModelFx.pose().frame(0.05f))
                        .key(13, ModelFx.pose().frame(4).scale(1.12f), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.IN_OUT).key(42, ModelFx.pose().frame(3)).key(44, ModelFx.pose().frame(0.6f)).key(47, ModelFx.pose().frame(3)).key(74, ModelFx.pose().up(0.5f).scale(0.8f), ModelFx.Ease.IN),
                player, new Vec3(0, player.getBbHeight() + 1.15 * k, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, LOOSENED.scale(0.5f * k).lifetime(52).fade(2, 16).spin(2f).unseenByWearer().key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(0.35f)).key(11, ModelFx.pose().frame(1).scale(2.2f)).key(20, ModelFx.pose().frame(2).scale(3.4f), ModelFx.Ease.OUT)
                .key(52, ModelFx.pose().frame(3).scale(3.7f).up(-0.6f), ModelFx.Ease.IN), player, chestHigh(player), player.getYRot(), 0, 0);
        // the bearer sees it before them, small and far, and what flies off it goes past
        inOwnSight(player, EYE.scale(0.62f).lifetime(46).fade(4, 16).key(0, ModelFx.pose().frame(0).scale(0.7f)).key(7, ModelFx.pose().frame(0.25f).scale(0.9f)).key(9, ModelFx.pose().frame(0.05f))
                .key(13, ModelFx.pose().frame(4).scale(1.12f), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(3).scale(1f), ModelFx.Ease.IN_OUT).key(46, ModelFx.pose().up(1.3f).scale(0.9f), ModelFx.Ease.IN), 2.8f, 0.95f);
        ParticleShapes.model(sl, SEAL.scale(5.5f * k).delay(8).lifetime(54).fade(3, 26).spin(1.2f).key(0, ModelFx.pose().scale(0.2f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), ground.add(0, 0.06, 0), player.getYRot(), 0, 0);
        SpellFx.shockRing(sl, ground, 9, SILVER, 14, 9);
        ripple(sl, ground, 7, RIVER, 26, 12);
        Later.run(sl, 9, () -> {
            if (!here(sl, player)) return;
            Vec3 middle = chest(player);
            ParticleShapes.burst(sl, HAND_SNIPPET, middle, 28, 0.08, 0.34);
            ParticleShapes.ring(sl, GLINT, middle, 1.1, 22, 0.16);
            ParticleShapes.ring(sl, DROP, middle, 0.7, 14, 0.14);
            if (player instanceof ServerPlayer bearer) screen(bearer, "shiver", 16);
        });
        // three threads go down behind the bearer, and each is a woman who steps out
        for (int i = 0; i < 3; i++) {
            Vec3 foot = ground.add(Spells.flatLook(player).scale(-1.5 * k)).add(Spells.rightOf(player).scale((1 - i) * 0.9 * k));
            ParticleShapes.slashBetween(sl, DRAWN.color(HERS[i] & 0xD0FFFFFF).delay(12 + i * 3).lifetime(24).sweep(6), foot.add(0, 4.2 * k, 0), foot);
        }
        SHOWN.going(sl, OPENING + player.getUUID(), player, STANDS_UP, STANDS_UP, t -> {}, () -> {
            if (here(sl, player) && FIRST.containsKey(player.getUUID())) standUp(sl, player);
        });
    }

    /** The three come up behind the bearer; whoever leads steps forward once all of them stand. */
    private static void standUp(ServerLevel sl, Player player) {
        SpindleLadies.stand(player);
        SHOWN.going(sl, RISING + player.getUUID(), player, STANDS_UP, STANDS_UP, t -> {}, () -> {
            int[] first = FIRST.remove(player.getUUID());
            if (first != null && first[0] >= GATHERER && here(sl, player)) ladyLeads(player, first[0], first[1]);
        });
    }

    /** Nobody stands up any more: they leave, or the eye closes again. */
    private static void nobodyRises(Player player) {
        SHOWN.stop(OPENING + player.getUUID());
        SHOWN.stop(RISING + player.getUUID());
        FIRST.remove(player.getUUID());
    }

    /** It is being sealed: the threads wind back on and the eye closes for so long. */
    public static void sealingBegins(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(20, ticks), fades = Math.min(16, lasts / 4);
        endSealing(sl, player);
        nobodyRises(player);
        float k = tall(player);
        ParticleShapes.modelOnTurning(sl, EYE.scale(0.9f * k).lifetime(lasts + 8).fade(fades, 6).tag(SEALING).key(0, ModelFx.pose().frame(3)).key(lasts, ModelFx.pose().frame(0.7f), ModelFx.Ease.IN_OUT), player, new Vec3(0, player.getBbHeight() + 0.95 * k, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, LOOSENED.scale(k).lifetime(lasts + 8).fade(fades, 6).spin(-7f).tag(SEALING).unseenByWearer().key(0, ModelFx.pose().frame(2).scale(1.3f)).key(lasts / 2, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.IN_OUT).key(lasts, ModelFx.pose().frame(0.4f).scale(0.6f), ModelFx.Ease.IN_OUT),
                player, new Vec3(0, player.getBbHeight() * 0.6, 0), 0, 0, 0);
        SHOWN.going(sl, SEALING + player.getUUID(), player, 8, lasts, t -> {                        // thread by thread it comes home
            Vec3 out = chest(player).add(Vec3.directionFromRotation(sl.getRandom().nextFloat() * 50 - 25, anyYaw(sl)).scale(2.6));
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(11).sweep(7), out, spindle(player));
            ParticleShapes.spawn(sl, HAND_GLINT, out, spindle(player).subtract(out).scale(0.09));
        }, () -> FateSpindleLook.mark(player));
        sound(sl, chest(player), "sealing", 0.8f, lasts < 40 ? 1.4f : 1f);                          // 60 ticks long
        FateSpindleLook.mark(player);
    }

    /** True while the threads wind back on. */
    static boolean isSealing(Player player) {
        return player != null && SHOWN.isGoing(SEALING + player.getUUID());
    }

    /** True while music comes off the spindle (Fate Symphony, Grand Symphony). */
    static boolean isPlaying(Player player) {
        return player != null && (SHOWN.isGoing(PLAYING + player.getUUID()) || isGrand(player));
    }

    private static void endSealing(ServerLevel sl, Player player) {
        boolean was = SHOWN.stop(SEALING + player.getUUID());
        ParticleShapes.clearModels(sl, player, SEALING);
        if (was) hush(sl, chest(player), "sealing");
        FateSpindleLook.mark(player);
    }

    /** It would not be sealed: a fight is still on. */
    public static void sealingBroken(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        float k = tall(player);
        // it springs open again, and what was wound flies off
        ParticleShapes.modelOnTurning(sl, EYE.scale(0.9f * k).lifetime(26).fade(0, 10).key(0, ModelFx.pose().frame(0.9f)).key(4, ModelFx.pose().frame(4).scale(1.15f), ModelFx.Ease.OUT).key(12, ModelFx.pose().frame(3).scale(1f)), player, new Vec3(0, player.getBbHeight() + 0.95 * k, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, LOOSENED.scale(k).lifetime(24).fade(0, 11).unseenByWearer().key(0, ModelFx.pose().frame(0.7f).scale(0.7f)).key(4, ModelFx.pose().frame(0.9f)).key(10, ModelFx.pose().frame(2).scale(1.2f), ModelFx.Ease.OUT).key(24, ModelFx.pose().frame(3).up(-0.4f), ModelFx.Ease.IN), player, chestHigh(player), player.getYRot(), 0, 0);
        ParticleShapes.burst(sl, HAND_SNIPPET, spindle(player), 12, 0.05, 0.2);
        sound(sl, chest(player), "sealing_broken", 1f, 1f);                                        // 4
    }

    /** The eye is closed; the women are gone. */
    public static void sealed(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        endSealing(sl, player);
        nobodyRises(player);
        SpindleLadies.leave(player);
        float k = tall(player);
        ParticleShapes.modelOnTurning(sl, EYE.scale(0.9f * k).lifetime(28).fade(1, 9).key(0, ModelFx.pose().frame(1.4f)).key(6, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(9, ModelFx.pose().scale(1.08f), ModelFx.Ease.OUT).key(28, ModelFx.pose().scale(0.5f).up(-0.7f * k), ModelFx.Ease.IN),
                player, new Vec3(0, player.getBbHeight() + 0.95 * k, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, LOOSENED.scale(k).lifetime(18).fade(1, 6).spin(-16f).unseenByWearer().key(0, ModelFx.pose().frame(1)).key(6, ModelFx.pose().frame(0).scale(0.5f), ModelFx.Ease.IN).key(18, ModelFx.pose().scale(0.3f)), player, chestHigh(player), 0, 0, 0);
        SpellFx.closingRing(sl, groundUnder(player, sl), 5, SILVER, 8, 0);
        Later.run(sl, 6, () -> {
            if (here(sl, player)) ParticleShapes.burst(sl, HAND_GLINT, spindle(player), 12, 0.01, 0.08);
        });
        sound(sl, chest(player), "sealed", 1f, 1f);                                                // 6
    }

    /** Another power was picked in the list: a thread runs once round the spindle. Only the bearer. */
    public static void picked(Player player) {
        ServerLevel sl = level(player);
        if (!(player instanceof ServerPlayer bearer) || sl == null || !SHOWN.rarely(sl, "picked" + player.getUUID(), 2)) return;
        Vec3 at = inSight(player, 0.75, 0.42 * spindleSide(player), -0.3);
        for (int i = 0; i < 2; i++)
            ParticleShapes.spawnFor(bearer, SlashFx.arc("slash/smooth").color(0xD0D8E2EE).core(0xF0FFFFFF).translucent().radius(0.1f + 0.02f * i).arc(340).width(0.018f).taper(SlashFx.Taper.COMET).lifetime(11).sweep(7).delay(i * 2).rotation(bearer.getYRot(), 0, 0), at.add(0, 0.05 * i, 0), Vec3.ZERO);
        soundFor(bearer, bearer.getEyePosition(), "picked", 0.5f, 1f);
    }

    /** A power that could not be cast (no target, cooldown, silenced): a slack thread. Only the bearer. */
    public static void fails(Player player) {
        ServerLevel sl = level(player);
        if (!(player instanceof ServerPlayer bearer) || sl == null || !SHOWN.rarely(sl, "fails" + player.getUUID(), 6)) return;
        int side = spindleSide(player);
        Vec3 a = inSight(player, 0.75, 0.42 * side, -0.26), b = inSight(player, 0.85, 0.2 * side, -0.4), c = inSight(player, 0.95, 0.02, -0.34);
        SlashFx slack = THREAD.width(0.02f).lifetime(12).sweep(4);
        lineFor(bearer, slack, a, b);
        lineFor(bearer, slack.delay(3), b, c);
        for (int i = 0; i < 3; i++) ParticleShapes.spawnFor(bearer, SNIPPET.size(0.05f).color(0xFF8A92A4), b.add(SpellFx.jitter(0.06)), new Vec3(0, -0.02, 0));
        soundFor(bearer, bearer.getEyePosition(), "fails", 0.5f, 1f);
    }

    // =========================
    // Threads and sight (part 2)
    // =========================

    /** A thread of this foe was drawn onto the spindle; the bearer now holds 'now' of at most 'max'. */
    public static void threadGathered(Player player, LivingEntity foe, int now, int max) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl) return;
        if (player instanceof ServerPlayer bearer) strands(bearer, foe, Math.max(0, now), Math.max(1, max));
        if (!SHOWN.rarely(sl, "gathered" + foe.getUUID(), 3) || !SHOWN.few(sl, "threads", MOST_THREADS)) return;
        EternalEdictLooks.threadGathered(sl, player, foe, now);
        ParticleShapes.slash(sl, CUTTING.color(0xD0D8E2EE).core(0xF0FFFFFF).radius(0.2f).arc(330).width(0.04f).lifetime(12).sweep(7).delay(5), spindle(player), player.getYRot(), 90, 0);        // once round the spindle
        if (now >= max) scatter(sl, GLINT, foe, 4, 0.02);                                          // all it can give
        sound(sl, spindle(player), "thread_gathered", 0.6f, 0.88f + 0.06f * Mth.clamp(now, 0, 9));  // each one a little higher
    }

    /** So many threads of this foe were used up. */
    public static void threadsSpent(Player player, LivingEntity foe, int used) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl || used <= 0 || !SHOWN.rarely(sl, "spent" + foe.getUUID(), 3) || !SHOWN.few(sl, "threads", MOST_THREADS)) return;
        EternalEdictLooks.threadsSpent(sl, player, foe, used);
        ParticleShapes.slashBetween(sl, DARK_THREAD.lifetime(9).sweep(3), chest(foe), spindle(player));                                       // the one that led to it goes dark
        sound(sl, chest(foe), "threads_spent", 0.5f + 0.05f * Math.min(used, 9), 1.08f - 0.03f * Math.min(used, 9));
    }

    /** Fate Prying: the bearer looks along every thread near. */
    public static void pryingBegins(Player player, double radius, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(24, ticks);
        pry(sl, player, Mth.clamp(radius, 4, 48));
        ParticleShapes.clearModels(sl, player, PRYING);
        float k = tall(player);                                                                    // the spindle's eye over their own, for as long as they look
        ParticleShapes.modelOnHead(sl, looking(0.5f * k, lasts).tag(PRYING), player, 0.45 * k, 0, 0, 0);
        sound(sl, chest(player), "prying", 1f, 1f);
    }

    /** One line of it, only for this viewer: from a hunter to what it goes after (red when that is the viewer, silver otherwise). */
    public static void pryingLine(ServerPlayer viewer, LivingEntity hunter, Entity prey, int ticks) {
        ServerLevel sl = level(viewer);
        if (sl == null || hunter == null || prey == null || hunter == prey || !SHOWN.few(sl, "lines" + viewer.getUUID(), MOST_LINES)) return;
        boolean hunted = prey == viewer;
        SHOWN.going(sl, "fs_line" + hunter.getUUID() + viewer.getUUID(), viewer, 4, Math.max(1, ticks), t -> {
            if (!here(sl, hunter) || !here(sl, prey) || viewer.hasDisconnected()) {
                SHOWN.stop("fs_line" + hunter.getUUID() + viewer.getUUID());
                return;
            }
            Vec3 from = chest(hunter), to = chest(prey);
            if (from.distanceToSqr(to) < 1) return;                                                // it is there already
            lineFor(viewer, hunted ? THREAD.color(0xC0B03A4A).core(0xE0FFD0D6).lifetime(7) : THREAD.lifetime(7), from, hunted ? to.add(0, -0.5, 0) : to);
            if (t % 24 == 0) lineFor(viewer, SHINE.color(hunted ? 0xB0D86A76 : 0x90A8C8E8).lifetime(14).sweep(10), from, hunted ? to.add(0, -0.5, 0) : to);             // and which way it goes
        });
    }

    /** Fate Sensation: a shiver before a big hit (danger 0..1) from there. Only the bearer. */
    public static void sensation(ServerPlayer player, @Nullable Vec3 from, float danger) {
        ServerLevel sl = level(player);
        if (sl == null || !SHOWN.rarely(sl, "senses" + player.getUUID(), 8)) return;
        float strong = Mth.clamp(danger, 0f, 1f);
        EternalEdictLooks.premonition(player, from == null ? player.getEyePosition().add(player.getLookAngle().scale(4)) : from);
        if (strong >= 0.4f) screen(player, "shiver", 6 + (int) (12 * strong));
        Vec3 side = from == null ? player.getEyePosition() : player.getEyePosition().add(from.subtract(player.getEyePosition()).normalize().scale(1.5));
        soundFor(player, side, "sensation", 0.45f + 0.5f * strong, 1.1f - 0.25f * strong);
    }

    /** Danger Premonition: this one, or this shot, is aimed at the bearer: the eye opens over it, for the bearer alone (its outline is the caller's). */
    public static void premonition(ServerPlayer player, Entity aimer, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null || aimer == null || aimer.level() != sl || aimer == player) return;
        String key = AIMS + aimer.getUUID() + player.getUUID();
        boolean still = SHOWN.isGoing(key);                                                        // told again every second while it aims: the eye stays open
        if (!still && !SHOWN.few(sl, "aims" + player.getUUID(), 4)) return;
        int lasts = Mth.clamp(ticks, 10, 100) + 5;                                                 // a little longer than the way to the next call
        boolean shot = !(aimer instanceof LivingEntity);
        float size = shot ? 0.22f : 0.36f * sign(aimer);
        ModelFx eye = EYE.scale(size).lifetime(lasts + 4).tag(AIMS);
        eye = still ? eye.key(0, ModelFx.pose().frame(3)) : eye.fade(2, 0).key(0, ModelFx.pose().frame(0).scale(0.6f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(8, ModelFx.pose().frame(4), ModelFx.Ease.OUT).key(13, ModelFx.pose().frame(3));
        overAimer(player, aimer, eye);
        SHOWN.going(sl, key, player, lasts, lasts, t -> {}, () -> {
            if (here(sl, aimer)) overAimer(player, aimer, shutting(size, 5, 6));
        });
        if (still || !SHOWN.rarely(sl, "aimed" + player.getUUID(), 10)) return;
        soundFor(player, aimer.position().distanceToSqr(player.position()) < 100 ? chest(aimer) : player.getEyePosition().add(chest(aimer).subtract(player.getEyePosition()).normalize().scale(8)), "premonition", 0.6f, 1f);
    }

    /** The eye over whoever aims at this viewer, for the viewer alone; the one that was there is gone. */
    private static void overAimer(ServerPlayer viewer, Entity aimer, ModelFx eye) {
        ParticleShapes.spawnFor(viewer, ModelFx.clearing(aimer, AIMS), aimer.position(), Vec3.ZERO);
        double above = aimer.getBbHeight() + (aimer instanceof LivingEntity ? 0.55 * sign(aimer) : 0.3);
        ParticleShapes.modelOnFor(viewer, eye, aimer, new Vec3(0, above, 0), facing(viewer, aimer), 0, 0);
    }

    /** Read Ahead: the blow misses, one thread of the striker is used up. */
    public static void readAhead(Player player, LivingEntity striker) {
        ServerLevel sl = level(player);
        if (sl == null || !SHOWN.rarely(sl, "ahead" + player.getUUID(), 3)) return;
        float k = tall(player);
        if (striker != null && striker.level() == sl && striker != player) {
            turnedAside(sl, player, striker);
            Vec3 way = chest(striker).subtract(chest(player));
            Vec3 at = chest(player).add(way.lengthSqr() < 1e-4 ? Spells.flatLook(player) : way.normalize().scale(0.9));
            ParticleShapes.model(sl, EYE.scale(0.42f * k).lifetime(16).fade(0, 6).key(0, ModelFx.pose().frame(1).scale(0.7f)).key(3, ModelFx.pose().frame(4).scale(1f), ModelFx.Ease.OUT).key(11, ModelFx.pose().frame(3)).key(15, ModelFx.pose().frame(0), ModelFx.Ease.IN), at, Spells.yawOf(way), 0, 0);        // it had seen that already
        }
        ParticleShapes.model(sl, pale(player, 12).color(0x90FFFFFF).fade(0, 10).key(12, ModelFx.pose().right(0.45f * spindleSide(player)).scale(1.04f), ModelFx.Ease.OUT), player.position(), player.yBodyRot, 0, 0);          // where they would have been hit
        sound(sl, chest(player), "read_ahead", 0.9f, 1f);
    }

    /** A way through the dark opens here for a moment. */
    private static void opens(ServerLevel sl, Vec3 ground, float yaw, float size, int from, int stands) {
        ParticleShapes.model(sl, RIFT.scale(size).delay(from).lifetime(stands + 18).fade(1, 7).key(0, ModelFx.pose().frame(0).scale(0.7f)).key(8, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT).key(stands + 6, ModelFx.pose().frame(1.9f)).key(stands + 15, ModelFx.pose().frame(0), ModelFx.Ease.IN), ground, yaw, 0, 0);
    }

    /** Fated Meeting: a foe that fled is brought back. */
    public static void fatedMeeting(Player player, LivingEntity foe, Vec3 from, Vec3 to) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl || from == null || to == null) return;
        meeting(sl, foe, from, to);
        float size = Math.max(0.8f, 0.95f * Math.max(tall(foe), 0.6f * wide(foe)));
        opens(sl, from, Spells.yawOf(to.subtract(from)), size, 0, 6);                               // it goes in there, and comes out before you
        opens(sl, to, Spells.yawOf(player.position().subtract(to)), size, 4, 10);
        Vec3 middle = to.add(0, foe.getBbHeight() * 0.55, 0);
        runs(sl, player, middle, 6);
        Later.run(sl, 12, () -> ParticleShapes.burst(sl, DARK_SNIPPET, middle, 10, 0.03, 0.14));
        sound(sl, to, "fated_meeting", 1f, 1f);                                                    // 12
    }

    // =========================
    // Weaving (part 3)
    // =========================

    /** Fate Weaving: a fate is woven into it, on the spindle and round the foe. */
    public static void weavingBegins(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl) return;
        int knot = 24;                                                                             // weaving
        SpellFx.tether(sl, THREAD.width(0.07f), () -> here(sl, player) ? spindle(player) : null, () -> here(sl, foe) ? chest(foe) : null, knot);
        ParticleShapes.modelOnTurning(sl, LOOSENED.scale(0.34f * tall(player)).lifetime(knot + 6).fade(3, 6).spin(22f).unseenByWearer().during(0, 0, ModelFx.pose().forward(0.5f).right(0.36f * spindleSide(player))).key(0, ModelFx.pose().frame(0.8f)).key(knot, ModelFx.pose().frame(0), ModelFx.Ease.IN),
                player, new Vec3(0, player.getBbHeight() * 0.62, 0), 0, 0, 0);
        ParticleShapes.modelOn(sl, winding(foe, knot + 18, 13f).key(0, ModelFx.pose().frame(0).scale(1.25f)).key(knot, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.IN_OUT).key(knot + 18, ModelFx.pose().scale(0.8f)), foe, Vec3.ZERO, anyYaw(sl), 0, 0);
        Later.times(sl, 2, 5, 4, i -> {
            if (here(sl, foe) && here(sl, player)) ParticleShapes.slashBetween(sl, SHINE, spindle(player), chest(foe));
        });
        Later.run(sl, knot, () -> {
            if (!here(sl, foe)) return;
            ParticleShapes.ring(sl, GLINT, chest(foe), 0.5 * wide(foe), 10, 0.05);
            scatter(sl, DARK_SNIPPET, foe, 8, 0.05);
        });
        sound(sl, chest(foe), "weaving", 1f, 1f);
    }

    /** A When + Then was laid on someone (also by the Weaver's sewing blows). */
    public static void weaveLaid(Player player, LivingEntity on, boolean good) {
        ServerLevel sl = level(on);
        if (sl == null || !SHOWN.rarely(sl, "laid" + on.getUUID(), 5) || !SHOWN.few(sl, "weaves", MOST_WEAVES)) return;
        woven(sl, player == null || player.level() != sl ? on : player, on, good);
        if (player != null && player.level() == sl && player != on) runs(sl, player, chest(on), 7);
        sound(sl, chest(on), "weave_laid", 0.7f, good ? 1.08f : 0.94f);
    }

    /** A weave came true. */
    public static void weaveCameTrue(Player player, LivingEntity on, boolean good) {
        ServerLevel sl = level(on);
        if (sl == null || !SHOWN.rarely(sl, "true" + on.getUUID(), 4) || !SHOWN.few(sl, "weaves", MOST_WEAVES)) return;
        cameTrue(sl, on, good);
        if (player != null && here(sl, player) && player != on) {                                  // the thread it hung on is let go: it runs home
            ParticleShapes.slashBetween(sl, SHINE.lifetime(10).sweep(6), chest(on), spindle(player));
            if (player instanceof ServerPlayer bearer) ParticleShapes.spawnFor(bearer, HAND_GLINT, spindle(player), Vec3.ZERO);
        }
        sound(sl, chest(on), good ? "weave_true_good" : "weave_true", 0.9f, 1f);
    }

    /** The fate that falls from the sky: a warning on the ground, then the blow after so many ticks. */
    public static void skyFalls(Player player, Vec3 ground, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null || ground == null) return;
        int lands = Math.max(4, ticks);
        EternalEdictLooks.skyFalls(sl, ground, lands);
        // out of the hole in the sky the eye looks down, and sees who is under it
        ModelFx eye = EYE.scale(2.4f).lifetime(lands + 24).fade(3, 12).key(0, ModelFx.pose().frame(0).scale(0.5f)).key(Math.min(8, lands), ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.OUT)
                .key(Math.max(9, lands), ModelFx.pose().frame(4), ModelFx.Ease.IN_OUT).key(lands + 14, ModelFx.pose().frame(3)).key(lands + 22, ModelFx.pose().frame(0), ModelFx.Ease.IN);
        ParticleShapes.model(sl, eye, ground.add(0, SKY_HOLE_AT - 0.9, 0), player.getYRot(), 90, 0);
        if (lands > 14) sound(sl, ground, "sky_warning", 0.9f, 1f);
        Later.run(sl, lands - 10, () -> everywhere(sl, ground, 40, "sky_falls", 1.2f));             // it lands 10 ticks into it
    }

    /** The fate that burns. */
    public static void catchesFire(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        if (player != null && player.level() == sl && player != foe) {                             // the thread that leads to it is the fuse
            ParticleShapes.slashBetween(sl, THREAD.lifetime(5), spindle(player), chest(foe));
            ParticleShapes.slashBetween(sl, SHINE.color(0xC0E0C070).core(0xF0FFF6DC).width(0.3f).lifetime(8).sweep(4), spindle(player), chest(foe));
        }
        float w = 1.75f * wide(foe), h = foe.getBbHeight() / 1.62f * 1.2f;
        ModelFx flame = FLAME.scale(w, h, w).unseenByWearer().delay(3).lifetime(38).fade(2, 12).key(0, ModelFx.pose().scale(0.3f)).key(6, ModelFx.pose().scale(1.1f), ModelFx.Ease.OUT).key(38, ModelFx.pose().scale(0.85f));
        for (int t = 0; t < 36; t += 3) flame = flame.during(t, t, ModelFx.pose().frame(t / 3 % 3));           // three pictures, one after the other
        ParticleShapes.modelOn(sl, flame, foe, new Vec3(0, 0.02, 0), anyYaw(sl), 0, 0);
        Later.times(sl, 3, 5, 6, i -> {
            if (here(sl, foe)) scatter(sl, COLD_FIRE, foe, 4, 0.03);
        });
        sound(sl, chest(foe), "catches_fire", 1f, 1f);                                             // 3
    }

    /** The fate that strikes from the sky (the bolt itself is the caller's). */
    public static void lightning(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        // the thread it hangs from is the way the bolt takes: one straight line, and round it what leaps from side to side
        Vec3 foot = foe.position(), top = foot.add(0, 15, 0), last = top;
        ParticleShapes.slashBetween(sl, THREAD.width(0.16f).lifetime(12).sweep(1), top, foot);
        for (int i = 1; i <= 7; i++) {
            Vec3 next = i == 7 ? foot.add(0, 0.1, 0) : foot.add(0, 15 - i * 2.1, 0).add(SpellFx.jitter(1.1).multiply(1, 0.3, 1));
            ParticleShapes.slashBetween(sl, SHINE.color(0xD0B8D0F0).core(0xFFFFFFFF).width(0.34f).lifetime(7 + i % 3).sweep(1).delay(i / 4), last, next);
            last = next;
        }
        SpellFx.shockRing(sl, foot, 3.4 * Math.min(2, wide(foe)), SILVER, 8, 0);
        ParticleShapes.model(sl, CLEFT.scale(3.4f).lifetime(30).fade(0, 18), foot.add(0, 0.08, 0), anyYaw(sl), 0, 0);
        scatter(sl, GLINT, foe, 12, 0.14);
        sound(sl, chest(foe), "lightning_fate", 1.1f, 1f);
    }

    /** Web of Fate: these share their damage for so long. */
    public static void web(Player player, List<? extends LivingEntity> caught, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        List<LivingEntity> all = shown(sl, caught);
        if (all.isEmpty()) return;
        int lasts = Math.max(20, ticks);
        for (LivingEntity one : all) leaveWeb(one);                                            // one web for each
        Vec3 sum = Vec3.ZERO;
        for (LivingEntity one : all) sum = sum.add(one.position().scale(1.0 / all.size()));
        Vec3 middle = sum;
        all.sort((a, b) -> Double.compare(Math.atan2(a.getZ() - middle.z, a.getX() - middle.x), Math.atan2(b.getZ() - middle.z, b.getX() - middle.x)));         // round the middle, so that no line crosses another
        Web made = new Web("fs_web_" + ++websMade + "_" + player.getUUID(), all);
        // the web lies on the ground for a breath, then each hangs in a small one of its own
        double reach = 1.5;
        for (LivingEntity one : all) reach = Math.max(reach, Math.sqrt(one.distanceToSqr(middle)) + 0.8);
        ParticleShapes.model(sl, WEB.scale((float) Math.min(reach, 14) * 2).lifetime(38).fade(2, 20).spin(0.6f).key(0, ModelFx.pose().scale(0.1f)).key(10, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), Spells.groundAt(player, sl, middle.add(0, 0.4, 0)).add(0, 0.09, 0), player.getYRot(), 0, 0);
        for (LivingEntity one : all) {
            WEBS.put(one.getUUID(), made);
            runs(sl, player, chest(one), 8);
            float k = sign(one), w = 0.92f * wide(one);
            ParticleShapes.modelOnTurning(sl, WEB_NODE.scale(0.85f * k).delay(4).lifetime(Math.max(16, lasts - 4)).fade(2, 10).tag(WEB_TAG).unseenByWearer().during(0, 0, ModelFx.pose().forward(one.getBbWidth() * 0.5f + 0.75f).scale(2.2f).roll(-70)).during(0, 6, ModelFx.pose().forward(one.getBbWidth() * 0.5f + 0.12f).scale(1f).roll(0), ModelFx.Ease.IN),
                    one, new Vec3(0, one.getBbHeight() * 0.6, 0), 0, 0, 0);
            ParticleShapes.modelOn(sl, COCOON.scale(w, one.getBbHeight() * 0.36f, w).color(0xB0FFFFFF).delay(4).lifetime(Math.max(16, lasts - 4)).fade(3, 12).spin(0.7f).tag(WEB_TAG).unseenByWearer().key(0, ModelFx.pose().scale(1.8f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.IN), one, new Vec3(0, 0.03, 0), 0, 0, 0);
        }
        Later.run(sl, 10, () -> {                                                                  // web: it closes
            for (LivingEntity one : made.caught) if (here(sl, one)) scatter(sl, SNIPPET, one, 4, 0.05);
        });
        SHOWN.going(sl, made.key, player, 4, lasts, t -> {
            List<LivingEntity> now = made.caught;
            for (int i = 0; i < now.size() && now.size() > 1 && !(now.size() == 2 && i == 1); i++) {
                LivingEntity a = now.get(i), b = now.get((i + 1) % now.size());
                if (here(sl, a) && here(sl, b)) ParticleShapes.slashBetween(sl, THREAD.lifetime(7).width(0.06f), chest(a), chest(b));
            }
        }, () -> {
            for (LivingEntity one : List.copyOf(made.caught)) leaveWeb(one);
        });
        sound(sl, middle.add(0, 1, 0), "web", 1.1f, 1f);
    }

    /** This one hangs in its web no longer. */
    private static boolean leaveWeb(LivingEntity one) {
        Web web = WEBS.remove(one.getUUID());
        if (web == null) return false;
        web.caught.remove(one);
        ParticleShapes.clearModels(one.level(), one, WEB_TAG);
        if (web.caught.isEmpty()) SHOWN.stop(web.key);
        return true;
    }

    /** A blow on one ran along the web to the others. */
    public static void webShares(LivingEntity from, List<? extends LivingEntity> to) {
        ServerLevel sl = level(from);
        if (sl == null || !SHOWN.rarely(sl, "shares" + from.getUUID(), 4) || !SHOWN.few(sl, "shares", 4)) return;
        Vec3 a = chest(from);
        for (LivingEntity one : shown(sl, to)) {
            if (one == from) continue;
            Vec3 b = chest(one);
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.14f).lifetime(10).sweep(4), a, b);
            ParticleShapes.slashBetween(sl, RED_TIP.delay(3), a.add(b.subtract(a).scale(0.6)), b);     // it is felt at the other end
            Later.run(sl, 4, () -> scatter(sl, DARK_SNIPPET, one, 3, 0.06));
        }
        sound(sl, a, "web_shares", 0.8f, 1f);
    }

    /** This one is no longer in the web. */
    public static void webEnds(LivingEntity one) {
        ServerLevel sl = level(one);
        if (sl != null && leaveWeb(one)) scatter(sl, SNIPPET, one, 5, 0.04);
    }

    /** What ties this one to another, or to a death, is taken off both. */
    private static @Nullable Tie untie(LivingEntity one) {
        return untie(TIES, TIE_TAG, one);
    }

    private static @Nullable Tie untie(Map<UUID, Tie> ties, String tag, LivingEntity one) {
        Tie tie = ties.get(one.getUUID());
        if (tie == null) return null;
        SHOWN.stop(tie.key);
        for (LivingEntity end : tie.other == null ? List.of(tie.one) : List.of(tie.one, tie.other)) {
            ties.remove(end.getUUID(), tie);
            ParticleShapes.clearModels(end.level(), end, tag);
        }
        return tie;
    }

    /** A knot before the breast of someone who is tied. */
    private static void knotOn(ServerLevel sl, LivingEntity one, String tag, int ticks, int color, int tightens) {
        ParticleShapes.modelOnTurning(sl, TANGLE.scale(0.68f * sign(one)).color(color).lifetime(ticks).fade(2, 10).tag(tag).unseenByWearer().during(0, 0, ModelFx.pose().forward(one.getBbWidth() * 0.5f + 0.6f).scale(1.7f).frame(0))
                        .key(tightens, ModelFx.pose().frame(1).scale(1f).forward(one.getBbWidth() * 0.5f + 0.1f), ModelFx.Ease.IN),
                one, new Vec3(0, one.getBbHeight() * 0.6, 0), 0, 0, 0);
    }

    /** Tangle: what one does the other suffers. */
    public static void tangled(Player player, LivingEntity one, LivingEntity other, int ticks) {
        ServerLevel sl = level(one);
        if (sl == null || other == null || other.level() != sl || one == other) return;
        untie(one);
        untie(other);
        int lasts = Math.max(24, ticks);
        Tie tie = new Tie("fs_tie_" + one.getUUID(), idOf(player), one, other);
        TIES.put(one.getUUID(), tie);
        TIES.put(other.getUUID(), tie);
        if (player != null && player.level() == sl) {
            runs(sl, player, chest(one), 6);
            runs(sl, player, chest(other), 6);
        }
        knotOn(sl, one, TIE_TAG, lasts, 0xFFFFFFFF, 12);                                                     // tangled: the knot
        knotOn(sl, other, TIE_TAG, lasts, 0xFFFFFFFF, 12);
        SHOWN.going(sl, tie.key, one, 3, lasts, t -> {
            if (!here(sl, other)) {
                untie(one);
                return;
            }
            Vec3 a = chest(one), b = chest(other), sway = new Vec3(0, 0.1 * Math.sin(t * 0.5), 0);
            ParticleShapes.slashBetween(sl, THREAD.lifetime(6).width(0.06f), a.add(sway), b.subtract(sway));             // two threads, his and hers, one round the other
            ParticleShapes.slashBetween(sl, THREAD.color(0xB08FB4D8).lifetime(6).width(0.06f), a.subtract(sway), b.add(sway));
        }, () -> untie(one));
        sound(sl, chest(one), "tangled", 1f, 1f);
        if (one.distanceToSqr(other) > 100) sound(sl, chest(other), "tangled", 0.7f, 1f);
    }

    /** The knot pulled: one did something and the other suffered it. */
    public static void tangleTells(LivingEntity one, LivingEntity other) {
        ServerLevel sl = level(one);
        if (sl == null || other == null || other.level() != sl || one == other || !SHOWN.rarely(sl, "tells" + other.getUUID(), 4) || !SHOWN.few(sl, "ties", 6)) return;
        Vec3 a = chest(one), b = chest(other), way = b.subtract(a);
        ParticleShapes.slashBetween(sl, DARK_THREAD.lifetime(9).sweep(3), a, b);
        ParticleShapes.slashBetween(sl, SHINE.lifetime(8).sweep(3), a, b);
        ParticleShapes.model(sl, TANGLE.scale(0.7f).lifetime(11).fade(0, 7).key(0, ModelFx.pose().frame(1)).key(2, ModelFx.pose().frame(2).scale(1.2f), ModelFx.Ease.OUT).key(11, ModelFx.pose().frame(1).scale(0.9f)), a.add(way.scale(0.5)), Spells.yawOf(way.lengthSqr() < 1e-4 ? Spells.flatLook(one) : way) + 90, 0, 0);
        Later.run(sl, 3, () -> scatter(sl, DARK_SNIPPET, other, 5, 0.07));
        sound(sl, b, "tangle_tells", 0.7f, 1f);
    }

    /** Tangle: the next death near is tied to this foe. */
    public static void tangledToDeath(Player player, LivingEntity foe, int ticks) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        untie(DEATH_TIES, DEATH_TIE_TAG, foe);
        int lasts = Math.max(24, ticks);
        Tie tie = new Tie("fs_death_tie_" + foe.getUUID(), idOf(player), foe, null);
        DEATH_TIES.put(foe.getUUID(), tie);
        if (player != null && player.level() == sl) runs(sl, player, chest(foe), 6);
        knotOn(sl, foe, DEATH_TIE_TAG, lasts, 0xFF77809A, 8);
        SHOWN.going(sl, tie.key, foe, 14, lasts, t -> {                                             // its other end feels about on the ground for a death to hold on to
            Vec3 foot = foe.position().add(0, 0.12, 0), end = foot.add(Vec3.directionFromRotation(0, t * 11.3f).scale(1.4 + 0.5 * wide(foe)));
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.08f).lifetime(17).sweep(8), chest(foe), foot.add(end.subtract(foot).scale(0.35)));
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.08f).delay(4).lifetime(15).sweep(8), foot.add(end.subtract(foot).scale(0.35)), end);
            if (t % 28 == 0) ripple(sl, end, 1.1, 0xFF77809A, 16, 10);
        }, () -> untie(DEATH_TIES, DEATH_TIE_TAG, foe));
        sound(sl, chest(foe), "tangled_to_death", 1f, 1f);                                         // 8, 20
    }

    /** That death came: it runs along the thread. */
    public static void tangledDeathComes(LivingEntity died, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        untie(DEATH_TIES, DEATH_TIE_TAG, foe);
        if (inWorld(sl, died) && died != foe) {
            Vec3 a = chest(died), b = chest(foe);
            SpellFx.homing(sl, pale(died, 11).color(0xD0485068).fade(0, 4), died.position(), foe, 6);     // what it was is drawn along the thread, dark
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.2f).lifetime(13).sweep(6), a, b);
            ParticleShapes.slashBetween(sl, SHINE.lifetime(11).sweep(6), a, b);
        }
        Later.run(sl, 6, () -> {                                                                   // tangled_death
            if (!inWorld(sl, foe)) return;
            Vec3 at = chest(foe);
            float k = sign(foe);
            ParticleShapes.model(sl, GASH.scale(0.62f * k).lifetime(20).fade(0, 9).key(0, ModelFx.pose().frame(0).roll(24)).key(3, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(2)), at, foe.getYRot(), 0, 0);
            scatter(sl, DARK_SNIPPET, foe, 14, 0.12);
            ParticleShapes.burst(sl, CUT_SNIPPET, at, 6, 0.04, 0.16);
            SpellFx.shockRing(sl, foe.position(), 2.4 * wide(foe), NEARLY_BLACK, 12, 0);
        });
        sound(sl, chest(foe), "tangled_death", 1.1f, 1f);
    }

    /** A tangle came undone. */
    public static void tangleEnds(LivingEntity one) {
        ServerLevel sl = level(one);
        if (sl == null) return;
        Tie tie = untie(one);
        if (tie == null) return;
        scatter(sl, SNIPPET, tie.one, 6, 0.04);
        if (tie.other != null && tie.other.level() == sl) scatter(sl, SNIPPET, tie.other, 6, 0.04);
        sound(sl, chest(one), "tangle_ends", 0.7f, 1f);
    }

    /** The next death did not come in time, or the bearer let go. */
    public static void tangledToDeathEnds(LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null || untie(DEATH_TIES, DEATH_TIE_TAG, foe) == null) return;
        scatter(sl, SNIPPET, foe, 6, 0.04);
        sound(sl, chest(foe), "tangle_ends", 0.7f, 1f);
    }

    /** Where a scar sits: on the back. */
    private static float behind(LivingEntity foe) {
        return foe.getBbWidth() * 0.27f + 0.09f;
    }

    private static float scarSize(LivingEntity foe) {
        return Mth.clamp(0.62f * Math.min(wide(foe), 1.25f * tall(foe)), 0.4f, 2.4f);
    }

    /** Scar the Past: an old wound opens in it. */
    public static void scarred(Player player, LivingEntity foe, int ticks) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, foe, SCAR_TAG);
        int lasts = Math.max(60, ticks);
        float size = scarSize(foe), back = behind(foe);
        Vec3 high = new Vec3(0, foe.getBbHeight() * 0.62, 0);
        // a pane of another past turns in out of the air and is a part of it now ...
        ParticleShapes.modelOnTurning(sl, PANE.scale(1.1f * size).lifetime(13).fade(2, 4).during(0, 0, ModelFx.pose().frame(4).forward(back + 1.6f).scale(1.3f)).key(11, ModelFx.pose().forward(back).scale(0.4f).yaw(360), ModelFx.Ease.IN), foe, high, 180, 0, 0);
        // ... there was a wound: it opens, and a needle sews it up, but it has been there ever since
        ParticleShapes.modelOnTurning(sl, SCAR.scale(size).delay(8).lifetime(lasts - 8).fade(1, 16).tag(SCAR_TAG).during(0, 0, ModelFx.pose().forward(back).frame(2).scale(0.5f)).key(3, ModelFx.pose().frame(0).scale(1.15f), ModelFx.Ease.OUT).key(16, ModelFx.pose().scale(1f))
                .key(32, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(Math.max(33, lasts - 40), ModelFx.pose().frame(1)).key(Math.max(34, lasts - 10), ModelFx.pose().frame(2)), foe, high, 180, 0, 0);
        ModelFx needle = NEEDLE.scale(0.55f * size).delay(24).lifetime(20).fade(2, 4).during(0, 0, ModelFx.pose().forward(back + 0.3f).roll(80).up(0.6f * size).right(-0.4f * size));
        for (int i = 0; i < 5; i++) needle = needle.key(4 * i + 3, ModelFx.pose().right((i % 2 == 0 ? 0.42f : -0.42f) * size).up((0.45f - 0.24f * i) * size).roll(i % 2 == 0 ? 80 : -80), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOnTurning(sl, needle, foe, high, 180, 0, 0);
        if (player != null && player.level() == sl) runs(sl, player, foe.position().add(high), 7);
        Later.run(sl, 10, () -> {                                                                  // scarred
            if (here(sl, foe)) ParticleShapes.burst(sl, CUT_SNIPPET, backOf(foe), 10, 0.03, 0.14);
        });
        sound(sl, chest(foe), "scarred", 1f, 1f);
    }

    private static Vec3 backOf(LivingEntity foe) {
        return foe.position().add(0, foe.getBbHeight() * 0.62, 0).subtract(Vec3.directionFromRotation(0, foe.yBodyRot).scale(foe.getBbWidth() * 0.5 + 0.1));
    }

    /** It was hit from behind, into the scar. */
    public static void scarStruck(Player player, LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null || !SHOWN.rarely(sl, "scar" + foe.getUUID(), 4)) return;
        Vec3 at = backOf(foe);
        float size = scarSize(foe);
        ParticleShapes.modelOnTurning(sl, SCAR.scale(1.12f * size).lifetime(12).fade(0, 7).during(0, 0, ModelFx.pose().forward(behind(foe) + 0.05f).frame(1)).key(2, ModelFx.pose().frame(0).scale(1.15f), ModelFx.Ease.OUT).key(12, ModelFx.pose().frame(1).scale(1f)),
                foe, new Vec3(0, foe.getBbHeight() * 0.62, 0), 180, 0, 0);                         // the stitches give
        ParticleShapes.slash(sl, CUTTING.radius(0.9f * size + 0.3f), at.subtract(Spells.flatLook(foe).scale(0.4)), foe.yBodyRot, 0, sl.getRandom().nextFloat() * 80 - 40);
        ParticleShapes.burst(sl, CUT_SNIPPET, at, 7, 0.05, 0.18);
        sound(sl, at, "scar_struck", 0.9f, 1f);
    }

    /** The scar is gone. */
    public static void scarFades(LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, foe, SCAR_TAG);
        ParticleShapes.modelOnTurning(sl, SCAR.scale(scarSize(foe)).color(0xA0FFFFFF).lifetime(18).fade(0, 14).during(0, 0, ModelFx.pose().forward(behind(foe)).frame(1.6f)).key(18, ModelFx.pose().frame(2).scale(0.9f)), foe, new Vec3(0, foe.getBbHeight() * 0.62, 0), 180, 0, 0);
        for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, SNIPPET, backOf(foe).add(SpellFx.jitter(0.2)), new Vec3(0, -0.02, 0));
    }

    // =========================
    // The Turning (part 4): SpindleLadies and SpindleRiver draw it
    // =========================

    /** The three women stand behind the bearer (call it when the spindle is unsealed in hand; it goes on until ladiesLeave). */
    public static void ladiesStand(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        if (SHOWN.isGoing(OPENING + player.getUUID())) {                                            // they come up with the eye, and are heard in its sound
            FIRST.putIfAbsent(player.getUUID(), new int[]{-1, 0});
            return;
        }
        standUp(sl, player);
        if (SHOWN.rarely(sl, "stand" + player.getUUID(), 40)) sound(sl, chest(player), "ladies_stand", 0.8f, 1f);          // 4, 12, 20
    }

    /** They fade. */
    public static void ladiesLeave(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        nobodyRises(player);
        SpindleLadies.leave(player);
        if (SHOWN.rarely(sl, "leave" + player.getUUID(), 40)) sound(sl, chest(player), "ladies_leave", 0.7f, 1f);
    }

    /** This woman steps forward and is lit: GATHERER, WEAVER or JUDGE (Turning.Lady.ordinal()); round 0..5. */
    public static void ladyLeads(Player player, int lady, int round) {
        ServerLevel sl = level(player);
        if (sl == null || lady < GATHERER || lady > JUDGE) return;
        if (SHOWN.isGoing(OPENING + player.getUUID()) || SHOWN.isGoing(RISING + player.getUUID())) {   // first all three have to stand
            FIRST.put(player.getUUID(), new int[]{lady, round});
            return;
        }
        SpindleLadies.leads(player, lady, round);
        Vec3 ground = groundUnder(player, sl);
        SpellFx.shockRing(sl, ground, 3.5 + 0.4 * Mth.clamp(round, 0, 5), HERS[lady], 14, 6);
        for (int i = 0; i < 3; i++)                                                                // the spindle's threads take her colour
            ParticleShapes.slashBetween(sl, DRAWN.color(HERS[lady] & 0xD0FFFFFF).delay(i * 2).lifetime(16).sweep(6), ground.add(Vec3.directionFromRotation(0, player.getYRot() + 180 + (i - 1) * 32).scale(1.7)).add(0, 0.2, 0), spindle(player));
        sound(sl, chest(player), lady == GATHERER ? "gatherer_leads" : lady == WEAVER ? "weaver_leads" : "judge_leads", 1f, 1f);
    }

    /** A piece of her work is done, 'done' of 'of'. */
    public static void ladyWorks(Player player, int lady, int done, int of) {
        ServerLevel sl = level(player);
        if (sl == null || lady < GATHERER || lady > JUDGE) return;
        SpindleLadies.works(player, lady, done, of);
        if (!SHOWN.rarely(sl, "works" + player.getUUID(), 4)) return;
        ParticleShapes.burst(sl, HAND_GLINT.color(HERS[lady]), spindle(player), 3, 0.01, 0.05);
        sound(sl, spindle(player), "lady_works", 0.45f, 0.85f + 0.4f * Mth.clamp(done / (float) Math.max(1, of), 0f, 1f));             // higher the nearer it is to its end
    }

    /** A full round: every gift is stronger now. */
    public static void roundTurns(Player player, int round) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleLadies.roundTurns(player, round);
        int which = Mth.clamp(round, 1, 5);
        float k = tall(player);
        Vec3 ground = groundUnder(player, sl);
        for (int i = 0; i < 3; i++) SpellFx.shockRing(sl, ground.add(0, 0.02 * i, 0), 4 + 0.6 * which + i, HERS[i], 16, i * 5);
        ParticleShapes.modelOn(sl, winding(player, 40, 14f).key(0, ModelFx.pose().frame(1).scale(0.7f)).key(20, ModelFx.pose().frame(1).scale(1.05f), ModelFx.Ease.OUT).key(40, ModelFx.pose().frame(0).scale(1.7f).up(0.4f), ModelFx.Ease.IN), player, Vec3.ZERO, 0, 0, 0);
        ParticleShapes.modelOn(sl, LETTERS.scale(0.95f * k).lifetime(44).fade(6, 14).spin(5f).key(0, ModelFx.pose().frame(1).up(-0.6f)).key(24, ModelFx.pose().frame(0.25f).up(0.5f), ModelFx.Ease.OUT), player, new Vec3(0, 1.05 * k, 0), 0, 0, 0);
        Later.run(sl, 20, () -> {                                                                  // round_turns
            if (!here(sl, player)) return;
            ParticleShapes.ring(sl, GLINT, chest(player), 0.6, 10 + 3 * which, 0.12);
            SpellFx.shockRing(sl, groundUnder(player, sl), 7 + which, SILVER, 14, 0);
        });
        sound(sl, chest(player), "round_turns", 1.1f, 0.96f + 0.04f * which);
    }

    /** The small River of Fate runs round the bearer; call it when it starts, it follows them until riverEnds. */
    public static void river(Player player, double radius) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleRiver.begin(player, radius);
        sound(sl, player.position(), "river_begins", 1f, 1f);
        SHOWN.going(sl, CARRIED + player.getUUID(), player, 80, 72000, t -> {                       // river_flows is 80 ticks long and joins with itself
            music(sl, player, 11, "river_flows", 0.45f);
        });
    }

    /** Where it drifts now (the bearer's look). Any time; cheap. */
    public static void riverFlow(Player player, Vec3 flow) {
        if (level(player) != null && flow != null) SpindleRiver.flow(player, flow);
    }

    /** The river pulled a thread out of a foe. */
    public static void riverTakes(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl || !SHOWN.few(sl, "river", MOST_RIVER)) return;
        SpindleRiver.takes(player, foe);
        if (SHOWN.rarely(sl, "takes" + player.getUUID(), 5)) sound(sl, foe.position(), "river_takes", 0.5f, 1f);
    }

    /** The river healed a friend. */
    public static void riverHeals(Player player, LivingEntity friend) {
        ServerLevel sl = level(player);
        if (sl == null || friend == null || friend.level() != sl || !SHOWN.few(sl, "river", MOST_RIVER)) return;
        SpindleRiver.heals(player, friend);
        if (SHOWN.rarely(sl, "heals" + friend.getUUID(), 20)) sound(sl, friend.position(), "river_heals", 0.35f, 1f);
    }

    /** It runs dry. */
    public static void riverEnds(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleRiver.end(player);
        if (!SHOWN.stop(CARRIED + player.getUUID())) return;
        hush(sl, player.position(), "river_flows");
        sound(sl, player.position(), "river_ends", 0.9f, 1f);
    }

    /** A blow sewed a random weave into the foe (weaveLaid is called too). */
    public static void blowSews(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl || !SHOWN.rarely(sl, "sews" + foe.getUUID(), 4)) return;
        Vec3 from = spindle(player), way = chest(foe).subtract(from);
        double far = Math.max(0.3, way.length());
        Vec3 dir = way.lengthSqr() < 1e-4 ? Spells.flatLook(player) : way.scale(1 / far);
        ParticleShapes.modelAlong(sl, NEEDLE.scale(0.6f).lifetime(10).fade(0, 4).key(0, ModelFx.pose().up(0)).key(4, ModelFx.pose().up((float) far + 0.4f)).key(10, ModelFx.pose().up((float) far + 1.5f), ModelFx.Ease.OUT), from, dir);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(14).sweep(5), from, from.add(dir.scale(far + 1.2)));
        Vec3 aside = Spells.rightOf(player).scale(0.22 * wide(foe)), front = chest(foe).subtract(dir.scale(foe.getBbWidth() * 0.5 + 0.08));
        for (int i = 0; i < 3; i++) {                                                              // three stitches stay in it for a moment
            Vec3 at = front.add(0, (i - 1) * 0.2 * sign(foe), 0);
            ParticleShapes.slashBetween(sl, THREAD.width(0.05f).delay(4 + i).lifetime(16).sweep(2), at.add(aside).add(0, 0.08, 0), at.subtract(aside).add(0, -0.08, 0));
        }
        sound(sl, chest(foe), "blow_sews", 0.7f, 1f);
    }

    // =========================
    // The Edicts (part 5): SpindleEdictWords draws the words
    // =========================

    /** The bearer opens the page an Edict is written on. */
    public static void edictOpens(Player player) {
        ServerLevel sl = level(player);
        if (sl == null || !SHOWN.rarely(sl, "page" + player.getUUID(), 20)) return;
        float k = tall(player);                                                                    // (the bearer has the page itself before them)
        ParticleShapes.modelOnTurning(sl, PAGE.scale(0.62f * k).lifetime(52).fade(3, 12).unseenByWearer().during(0, 0, ModelFx.pose().forward(0.95f * k).yaw(180).up(0.45f)).key(0, ModelFx.pose().frame(0)).key(6, ModelFx.pose().up(0.1f), ModelFx.Ease.OUT).key(17, ModelFx.pose().frame(2), ModelFx.Ease.OUT_BOUNCE).key(52, ModelFx.pose().up(0.2f)),
                player, new Vec3(0, 1.3 * k, 0), 0, 0, 0);
        sound(sl, chest(player), "edict_opens", 0.8f, 1f);
    }

    /** The Edict is law: the words are spoken to everyone in range and hang as threads over the bearer (slot 0..2) for so long. */
    public static void edictSpoken(Player player, int slot, String words, double radius, int ticks, boolean everyone) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        double wide = Mth.clamp(radius, 4, 64);
        SpindleEdictWords.speak(player, slot, words, radius, ticks, everyone);
        float k = tall(player);
        Vec3 ground = groundUnder(player, sl);
        everywhere(sl, chest(player), Math.max(HEARD, wide), everyone ? "edict_everyone" : "edict_spoken", 1.2f);
        for (int i = 0; i < 3; i++) {                                                              // three words: at each a ring of letters closes round the speaker
            int at = i * 8;
            ParticleShapes.modelOn(sl, LETTERS.scale(1.15f * k).color(HERS[i]).delay(at).lifetime(40 - at).fade(2, 10).spin(i % 2 == 0 ? 3f : -3f).key(0, ModelFx.pose().frame(0).scale(1.3f)).key(7, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.IN), player, new Vec3(0, (0.45 + 0.55 * i) * k, 0), i * 50, 0, 0);
        }
        ParticleShapes.model(sl, SEAL.scale(4.6f * k).lifetime(64).fade(6, 22).spin(-0.8f).key(0, ModelFx.pose().scale(1.8f)).key(24, ModelFx.pose().scale(1f), ModelFx.Ease.IN), ground.add(0, 0.07, 0), player.getYRot(), 0, 0);
        // and it is law, as far as it goes; one that holds for everyone comes back to whoever spoke it
        SpellFx.steadyRing(sl, ground, wide, SILVER, 24, 24);
        SpellFx.steadyRing(sl, ground, wide * 0.94, everyone ? NEARLY_BLACK : RIVER, 24, 27);
        if (everyone) SpellFx.closingRing(sl, ground, wide, SILVER, 24, 50);
        Later.run(sl, 24, () -> {
            if (!here(sl, player)) return;
            ParticleShapes.ring(sl, GLINT, chest(player), 0.9, 18, 0.18);
            ParticleShapes.burst(sl, HAND_SNIPPET, chest(player), 16, 0.05, 0.2);
        });
    }

    /** Someone broke it for the 'times'-th time of 'of' and the law answers with this Then (its id). */
    public static void edictStruck(Player player, LivingEntity breaker, String then, int times, int of) {
        ServerLevel sl = level(breaker);
        if (sl == null) return;
        // so many knots stand over whoever broke it
        SpellFx.overHead(sl, breaker, TANGLE.scale(0.32f * sign(breaker)).color(0xFFB4BFD4).lifetime(120).fade(2, 16).spin(3f).key(0, ModelFx.pose().frame(0).scale(1.9f)).key(6, ModelFx.pose().frame(1).scale(1f), ModelFx.Ease.IN), Mth.clamp(times, 0, 5), BROKEN_TAG);
        if (!SHOWN.rarely(sl, "breaks" + breaker.getUUID(), 4) || !SHOWN.few(sl, "breaks", 6)) return;
        if (player != null && player.level() == sl) SpindleEdictWords.struck(player, breaker);
        Vec3 at = chest(breaker);
        ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.16f).lifetime(12).sweep(2), at.add(0, 7, 0), at);                                       // the law answers from above
        ParticleShapes.slashBetween(sl, THREAD.width(0.05f).lifetime(16).sweep(2), at.add(0, 7, 0), at);
        SpellFx.closingRing(sl, breaker.position(), 1.8 * wide(breaker), NEARLY_BLACK, 8, 0);
        scatter(sl, DARK_SNIPPET, breaker, 9, 0.09);
        sound(sl, at, "edict_struck", 0.9f, 0.96f + 0.05f * Mth.clamp(times, 0, 5));
    }

    /** Broken three times: the Judge's blade comes down on the breaker. */
    public static void edictPunishes(Player player, LivingEntity breaker) {
        ServerLevel sl = level(breaker);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, breaker, BROKEN_TAG);
        int lands = LAW_BLADE_LANDS;                                                                             // edict_punishes
        float k = Mth.clamp(tall(breaker), 0.8f, 2.4f), size = 1.45f * k, yaw = facing(player, breaker);
        Vec3 feet = breaker.position(), toBearer = Vec3.directionFromRotation(0, yaw);
        // she stands behind them, twice as tall as they are, and it is her blade
        ParticleShapes.model(sl, woman(JUDGE).scale(1.9f * k).color(0xE8FFFFFF).lifetime(50).fade(3, 24).key(0, ModelFx.pose().up(-0.5f).frame(0)).key(6, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(50, ModelFx.pose().frame(2)), feet.subtract(toBearer.scale(1.7 * k)), yaw, 0, 0);
        ParticleShapes.model(sl, LAW_BLADE.scale(size).lifetime(46).fade(1, 16).key(0, ModelFx.pose().up(13).scale(0.85f)).key(lands, ModelFx.pose().up(-0.35f * size).scale(1f), ModelFx.Ease.IN).during(lands, lands + 2, ModelFx.pose().roll(4)).during(lands + 2, lands + 5, ModelFx.pose().roll(-2)).during(lands + 5, lands + 8, ModelFx.pose().roll(0)), feet, yaw, 0, 7);
        ParticleShapes.model(sl, SEAL.scale(3.4f * wide(breaker)).color(0xFF6A7488).lifetime(40).fade(2, 18).key(0, ModelFx.pose().scale(2f).spin(-90)).key(lands, ModelFx.pose().scale(1f).spin(0), ModelFx.Ease.IN), feet.add(0, 0.07, 0), yaw, 0, 0);
        Later.run(sl, lands, () -> {
            Vec3 middle = feet.add(0, breaker.getBbHeight() * 0.5, 0);
            ParticleShapes.model(sl, CLEFT.scale(5.4f * k).lifetime(56).fade(0, 30), feet.add(0, 0.09, 0), anyYaw(sl), 0, 0);
            SpellFx.shockRing(sl, feet, 5.5 * k, SILVER, 10, 0);
            SpellFx.shockRing(sl, feet, 4 * k, NEARLY_BLACK, 14, 2);
            ParticleShapes.burst(sl, CUT_SNIPPET, middle, 14, 0.08, 0.3);
            ParticleShapes.burst(sl, DARK_SNIPPET, middle, 18, 0.08, 0.34);
            ParticleShapes.burst(sl, SNIPPET, feet.add(0, 3 * k, 0), 10, 0.03, 0.14);
        });
        sound(sl, feet, "edict_punishes", 1.5f, 1f);
    }

    /** A law that blesses came true on this one (the bearer or a friend, or a foe under a law for everyone), with this Then (its id). */
    public static void edictBlesses(Player player, LivingEntity blessed, String then) {
        ServerLevel sl = level(blessed);
        if (sl == null || !SHOWN.rarely(sl, "blesses" + blessed.getUUID(), 10) || !SHOWN.few(sl, "blesses", 6)) return;
        ParticleShapes.slashBetween(sl, SHINE.lifetime(14).sweep(3), chest(blessed).add(0, 5, 0), chest(blessed));                              // the law answers from above, and kindly
        SpellFx.closingRing(sl, blessed.position(), 1.6 * wide(blessed), SILVER, 10, 0);
        scatter(sl, MENDING, blessed, 10, 0.03);
        sound(sl, chest(blessed), "weave_true_good", 0.6f, 1.12f);
    }

    /** This Edict no longer stands. */
    public static void edictEnds(Player player, int slot) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleEdictWords.ends(player, slot);
        Vec3 over = player.position().add(0, player.getBbHeight() + 1.1, 0);
        for (int i = 0; i < 7; i++) ParticleShapes.spawn(sl, SNIPPET, over.add(SpellFx.jitter(0.7).multiply(1, 0.35, 1)), new Vec3(0, -0.02, 0));
        if (SHOWN.rarely(sl, "ends" + player.getUUID(), 4)) sound(sl, over, "edict_ends", 0.7f, 1f);
    }

    /** The bearer broke their own Edict. */
    public static void edictBindsWriter(Player player) {
        ServerLevel sl = level(player);
        if (sl == null || !SHOWN.rarely(sl, "binds" + player.getUUID(), 6)) return;
        SpindleEdictWords.binds(player);
        int shut = 8;                                                                              // edict_binds
        ParticleShapes.modelOn(sl, winding(player, 26, 0f).color(0xFF8A93AA).key(0, ModelFx.pose().frame(0).scale(1.6f).spin(-120)).key(shut, ModelFx.pose().frame(1).scale(0.92f).spin(0), ModelFx.Ease.IN).key(26, ModelFx.pose().scale(0.96f)), player, Vec3.ZERO, 0, 0, 0);
        Later.run(sl, shut, () -> {
            if (!here(sl, player)) return;
            ParticleShapes.slash(sl, CUTTING.radius(1.1f), chest(player), player.getYRot(), 0, -30);
            ParticleShapes.burst(sl, HAND_CUT, chest(player), 14, 0.04, 0.18);
            if (player instanceof ServerPlayer bearer) screen(bearer, "backlash", 14);
        });
        sound(sl, chest(player), "edict_binds", 1f, 1f);
    }

    // =========================
    // Escaping death (part 6)
    // =========================

    /** False Death: the bearer drops dead there and is gone. */
    public static void falseDeath(Player player, Vec3 body) {
        ServerLevel sl = level(player);
        if (sl == null || body == null) return;
        float k = tall(player);
        EternalEdictLooks.falseDeath(sl, player, body);
        ParticleShapes.model(sl, shutting(0.75f * k, 9, 16).key(25, ModelFx.pose().up(-1.6f * k).scale(0.7f), ModelFx.Ease.IN), body.add(0, 2.7 * k, 0), player.yBodyRot, 0, 0);          // false_death: 4 the knees, 9 the body, and its eye is shut
        inOwnSight(player, shutting(0.62f, 9, 20), 2.8f, 0.5f);
        Vec3 up = body.add(0, 0.6, 0);
        ParticleShapes.slashBetween(sl, DARK_THREAD.lifetime(16).sweep(2), up.add(0, 5, 0), up);
        sound(sl, body, "false_death", 1f, 1f);
    }

    /** They are seen again. */
    public static void falseDeathEnds(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        ParticleShapes.model(sl, pale(player, 18).fade(3, 9).key(0, ModelFx.pose().scale(1.25f)).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), player.position(), player.yBodyRot, 0, 0);
        ParticleShapes.modelOn(sl, winding(player, 24, -10f).key(0, ModelFx.pose().frame(1)).key(7, ModelFx.pose().frame(1)).key(24, ModelFx.pose().frame(0).scale(1.5f), ModelFx.Ease.OUT), player, Vec3.ZERO, 0, 0, 0);       // what hid them is unwound
        Later.run(sl, 7, () -> {
            if (here(sl, player)) scatter(sl, SNIPPET, player, 10, 0.05);
        });
        sound(sl, chest(player), "false_death_ends", 0.8f, 1f);
    }

    /** Prepared Death: the killing blow took a false one; the bearer stands elsewhere. */
    public static void preparedDeath(Player player, Vec3 died, Vec3 stands) {
        ServerLevel sl = level(player);
        if (sl == null || died == null || stands == null) return;
        deathArranged(sl, player, died, stands);
        float k = tall(player);
        Vec3 way = stands.subtract(died);
        // the Weaver, who had it ready, stands behind the false one with its thread in her hands
        float yaw = way.multiply(1, 0, 1).lengthSqr() < 0.01 ? player.yBodyRot : Spells.yawOf(way);
        ParticleShapes.model(sl, woman(WEAVER).scale(1.15f * k).color(0xD8FFFFFF).lifetime(40).fade(5, 20).key(0, ModelFx.pose().up(-0.3f)).key(8, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(40, ModelFx.pose().frame(3)), died.subtract(Vec3.directionFromRotation(0, yaw).scale(1.1 * k)), yaw, 0, 0);
        opens(sl, stands, player.yBodyRot, 0.9f * k, 3, 8);                                         // prepared_death: 12 you stand elsewhere
        sound(sl, died, "prepared_death", 1.1f, 1f);
        if (way.lengthSqr() > 200) sound(sl, stands, "prepared_death", 0.7f, 1f);
    }

    private static String forkTag(Player player) {
        return FORKED + player.getUUID();
    }

    /** The mark is taken down; one whose time is up anyway fades by itself. */
    private static void unmark(Player player) {
        SHOWN.stop(forkTag(player));
        Mark mark = STANDING.remove(player.getUUID());
        if (mark != null && mark.until > mark.sl.getGameTime()) ParticleShapes.clearModels(mark.sl, mark.at, forkTag(player));
    }

    /** The Fork: this moment is marked for so long. */
    public static void forkMarked(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        unmark(player);
        int lasts = Math.max(20, ticks);
        String tag = forkTag(player);
        float k = tall(player);
        Vec3 here = player.position();
        // one thread stands up behind where they were, and at 6 it splits; what they were stays there, pale
        Vec3 stem = here.subtract(Vec3.directionFromRotation(0, player.yBodyRot).scale(0.55 * k));
        ParticleShapes.model(sl, FORK.scale(1.35f * k).lifetime(lasts + 6).fade(2, 6).tag(tag).key(0, ModelFx.pose().frame(0).up(-1.2f)).key(5, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(6, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(1.2f), ModelFx.Ease.OUT)
                .key(Math.max(13, lasts - 20), ModelFx.pose().frame(2)).key(Math.max(14, lasts), ModelFx.pose().frame(1.6f)), stem, player.yBodyRot, 0, 0);
        ParticleShapes.model(sl, pale(player, lasts + 6).color(0x70FFFFFF).fade(6, 10).tag(tag), here, player.yBodyRot, 0, 0);
        ParticleShapes.model(sl, TIMER.scale(1.5f * k).lifetime(lasts + 4).fade(4, 4).tag(tag).key(0, ModelFx.pose().pitch(90).frame(0)).key(lasts, ModelFx.pose().frame(8)), here.add(0, 0.08, 0), player.yBodyRot, 0, 0);           // it runs out round their feet
        ripple(sl, here, 3, RIVER, 20, 6);
        STANDING.put(player.getUUID(), new Mark(sl, here, sl.getGameTime() + lasts - 1));
        SHOWN.going(sl, tag, player, 20, lasts, t -> {
            if (t > 0) ParticleShapes.slashBetween(sl, SHINE.lifetime(12).sweep(8), stem.add(0, 0.2, 0), stem.add(Spells.rightOf(player).scale(t % 40 == 0 ? 0.95 : -0.95)).add(0, 2.7 * k, 0));          // now this way, now that
        });
        sound(sl, here, "fork_marked", 1f, 1f);
    }

    /** Time forks back: from here to there. byDeath: a killing blow took it. */
    public static void forkTaken(Player player, Vec3 from, Vec3 to, boolean byDeath) {
        ServerLevel sl = level(player);
        if (sl == null || from == null || to == null) return;
        unmark(player);
        float k = tall(player), yaw = player.yBodyRot;
        Vec3 way = to.subtract(from), up = new Vec3(0, player.getBbHeight() * 0.55, 0);
        // everything they did since runs back: shapes of them all along the way, the last one first
        int steps = (int) Mth.clamp(way.length() / 1.5, 2, 7);
        for (int i = 0; i <= steps; i++)
            ParticleShapes.model(sl, pale(player, 9).color(i == 0 && byDeath ? 0xE0485068 : 0x90FFFFFF).delay(i * 8 / steps).fade(1, 7), from.add(way.scale(i / (double) steps)), yaw, 0, 0);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(20).sweep(10), from.add(up), to.add(up));
        ParticleShapes.slashBetween(sl, SHINE.width(0.4f).lifetime(14).sweep(10), from.add(up), to.add(up));
        SpellFx.closingRing(sl, from, 2.4 * k, byDeath ? NEARLY_BLACK : RIVER, 9, 0);
        // the other future is let go: it falls beside the one they have
        ParticleShapes.model(sl, FORK.scale(1.35f * k).lifetime(44).fade(0, 20).key(0, ModelFx.pose().frame(2)).key(10, ModelFx.pose().frame(2)).key(26, ModelFx.pose().frame(3), ModelFx.Ease.IN), to.subtract(Vec3.directionFromRotation(0, yaw).scale(0.55 * k)), yaw, 0, 0);
        if (byDeath) {
            ParticleShapes.slash(sl, CUTTING.radius(1.2f * k), from.add(up), yaw, 0, -28);
            ParticleShapes.burst(sl, CUT_SNIPPET, from.add(up), 12, 0.05, 0.2);
            ParticleShapes.model(sl, CUT_STRAND.scale(0.9f * k).lifetime(34).fade(1, 16).key(0, ModelFx.pose().frame(0)).key(34, ModelFx.pose().frame(3).up(-0.3f)), from.add(0, player.getBbHeight() + 0.2, 0), yaw + 180, 0, 0);
        }
        Later.run(sl, 10, () -> {                                                                  // fork_taken: you are back
            SpellFx.shockRing(sl, to, 4 * k, SILVER, 12, 0);
            ripple(sl, to, 3, RIVER, 20, 2);
            ParticleShapes.ring(sl, GLINT, to.add(up), 0.6, 14, 0.1);
        });
        sound(sl, to, "fork_taken", 1.1f, 1f);
        if (way.lengthSqr() > 200) sound(sl, from, "fork_taken", 0.6f, 1f);
    }

    /** The mark went unused. */
    public static void forkFades(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        unmark(player);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, HAND_SNIPPET, spindle(player).add(SpellFx.jitter(0.15)), new Vec3(0, -0.02, 0));
        sound(sl, chest(player), "fork_fades", 0.5f, 1f);
    }

    /** One yaw for each place, so that the anchor stands the same whenever it is drawn. */
    private static float yawAt(Vec3 at) {
        return Math.floorMod(Mth.floor(at.x) * 73 + Mth.floor(at.z) * 151, 360);
    }

    /** The fate anchor is set here. */
    public static void anchorSet(Player player, Vec3 at) {
        ServerLevel sl = level(player);
        if (sl == null || at == null) return;
        float yaw = yawAt(at);
        // the whorl comes down turning and is pinned at 6; then its thread is drawn up
        ParticleShapes.model(sl, ANCHOR.lifetime(76).fade(1, 20).key(0, ModelFx.pose().up(2.6f).spin(-900).scale(0.7f)).key(6, ModelFx.pose().up(0).spin(0).scale(1f), ModelFx.Ease.IN).key(8, ModelFx.pose().up(0.06f), ModelFx.Ease.OUT).key(10, ModelFx.pose().up(0), ModelFx.Ease.IN), at, yaw, 0, 0);
        ModelFx line = ANCHOR_LINE.delay(7).lifetime(69).fade(2, 24).key(0, ModelFx.pose().up(-4f).frame(0)).key(6, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        for (int i = 0; i < 6; i++) line = line.key(8 + i * 3, ModelFx.pose().frame(i == 5 ? 0 : 1 + i % 2));                                                        // it sounds
        ParticleShapes.model(sl, line, at, yaw, 0, 0);
        ParticleShapes.slashBetween(sl, DRAWN.lifetime(12).sweep(5), spindle(player), at.add(0, 0.6, 0));
        Later.run(sl, 6, () -> {
            SpellFx.shockRing(sl, at, 3.2, SILVER, 10, 0);
            ripple(sl, at, 2.4, RIVER, 18, 2);
            ParticleShapes.ring(sl, SNIPPET, at.add(0, 0.25, 0), 0.7, 10, 0.08);
        });
        sound(sl, at, "anchor_set", 1f, 1f);
    }

    /** It shows itself to its owner for a second (call it once a second while they are near). */
    public static void anchorBeat(ServerPlayer viewer, Vec3 at) {
        ServerLevel sl = level(viewer);
        if (sl == null || at == null) return;
        long beat = sl.getGameTime() / 20;
        int ticks = 24;                                                                            // a little longer than the way to the next one
        ParticleShapes.modelFor(viewer, ANCHOR.lifetime(ticks), at, yawAt(at), 0, 0);
        ParticleShapes.modelFor(viewer, ANCHOR_LINE.color(0xC0FFFFFF).lifetime(ticks).fade(4, 4).key(0, ModelFx.pose().frame(0)).key(5, ModelFx.pose().frame(beat % 2 == 0 ? 0.5f : 1.2f), ModelFx.Ease.IN_OUT).key(14, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT), at, yawAt(at), 0, 0);
        if (beat % 3 == 0) ParticleShapes.spawnFor(viewer, GLINT, at.add(0, 1.4 + 0.3 * (beat % 4), 0), new Vec3(0, 0.03, 0));
    }

    /** Eternal Life: they died, and return after so long. */
    public static void eternalLifeBegins(Player player, Vec3 died, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 where = died == null ? player.position() : died;
        float k = tall(player);
        intoTheRiver(sl, player, where, ticks);
        ParticleShapes.model(sl, shutting(1.1f * k, 12, 20).key(32, ModelFx.pose().up(-1.6f * k).scale(0.7f), ModelFx.Ease.IN), where.add(0, 2.5 * k, 0), player.yBodyRot, 0, 0);          // eternal_life: 12 the water shuts
        ParticleShapes.model(sl, woman(GATHERER).scale(1.25f * k).color(0xD0FFFFFF).delay(8).lifetime(Mth.clamp(ticks, 40, 90)).fade(10, 26).key(0, ModelFx.pose().up(-0.5f)).key(16, ModelFx.pose().up(0), ModelFx.Ease.OUT).key(60, ModelFx.pose().frame(3)), where.subtract(Vec3.directionFromRotation(0, player.yBodyRot).scale(1.3 * k)), player.yBodyRot, 0, 0);          // she has them now
        inOwnSight(player, shutting(0.7f, 12, 24), 2.8f, 0.4f);
        sound(sl, where, "eternal_life", 1.1f, 1f);
    }

    /** They step out of the river at the anchor. */
    public static void eternalLifeReturns(Player player, Vec3 at) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Vec3 where = at == null ? player.position() : at;
        float k = tall(player);
        outOfTheRiver(sl, player, where);
        ModelFx line = ANCHOR_LINE.scale(1.1f).lifetime(50).fade(1, 20);                             // the thread they came back along is drawn tight behind them
        for (int i = 0; i < 9; i++) line = line.key(2 + i * 2, ModelFx.pose().frame(i == 8 ? 0 : 1 + i % 2));
        ParticleShapes.model(sl, line.during(0, 0, ModelFx.pose().up(-0.9f)), where, yawAt(where), 0, 0);
        ParticleShapes.modelOnTurning(sl, EYE.scale(1.1f * k).delay(10).lifetime(44).fade(3, 12).key(0, ModelFx.pose().frame(0).scale(0.7f)).key(8, ModelFx.pose().frame(0).scale(1f)).key(12, ModelFx.pose().frame(4), ModelFx.Ease.OUT).key(20, ModelFx.pose().frame(3)).key(44, ModelFx.pose().up(0.4f)), player, new Vec3(0, player.getBbHeight() + 1.05 * k, 0), 0, 0, 0);          // eternal_return: 18 you step out
        inOwnSight(player, EYE.scale(0.62f).delay(8).lifetime(40).fade(4, 16).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(0)).key(12, ModelFx.pose().frame(3.6f), ModelFx.Ease.OUT).key(40, ModelFx.pose().up(1.2f), ModelFx.Ease.IN), 2.8f, 0.8f);
        sound(sl, where, "eternal_return", 1.2f, 1f);
    }

    // =========================
    // Music and bending (part 7)
    // =========================

    /** The strings fan out from the spindle: beside the body for everyone else, low on that side of the sight for the bearer. */
    private static void fan(ServerLevel sl, Player player, ModelFx fan) {
        float k = tall(player);
        int side = spindleSide(player);
        ParticleShapes.modelOnTurning(sl, fan.scale(0.78f * k).unseenByWearer().during(0, 0, ModelFx.pose().forward(0.62f * k).right(0.2f * side * k)), player, new Vec3(0, player.getBbHeight() * 0.56, 0), 0, 0, 0);
        if (player instanceof ServerPlayer bearer) beforeEyes(bearer, fan.scale(0.34f).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.15f).right(0.62f * side).up(-0.62f)));
    }

    private static void stopsPlaying(ServerLevel sl, Player player) {
        SHOWN.stop(PLAYING + player.getUUID());
        ParticleShapes.clearModels(sl, player, PLAYING);
        FateSpindleLook.mark(player);
    }

    /** Fate Symphony: R is held, the music rises for so long. */
    public static void symphonyBegins(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stopsPlaying(sl, player);
        int lasts = Math.max(10, ticks), step = Math.max(3, lasts / 44);
        ModelFx strings = FAN.lifetime(lasts + 14).fade(2, 6).tag(PLAYING).key(0, ModelFx.pose().frame(0).scale(0.2f)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
        for (int t = 10, n = 0; t < lasts; t += step, n++) strings = strings.key(t, ModelFx.pose().frame(1 + n % 2));      // they swing, all of them
        fan(sl, player, strings);
        float k = tall(player);
        ParticleShapes.modelOn(sl, STAVE.scale(0.6f * k).lifetime(lasts + 14).fade(8, 8).spin(2.4f).tag(PLAYING).key(0, ModelFx.pose().scale(0.4f)).key(lasts, ModelFx.pose().scale(1.25f), ModelFx.Ease.IN), player, new Vec3(0, 0.25 * k, 0), player.getYRot(), 0, 0);
        SHOWN.going(sl, PLAYING + player.getUUID(), player, 5, lasts + 10, t -> {
            Vec3 at = spindle(player);
            ParticleShapes.spawn(sl, HAND_NOTE, at.add(Spells.flatLook(player).scale(0.35)).add(SpellFx.jitter(0.25)), new Vec3(0, 0.04 + 0.03 * t / lasts, 0).add(Spells.flatLook(player).scale(0.03)).add(SpellFx.jitter(0.03)));
            if (t % 10 == 0) {                                                                     // what is near gives it its notes
                Vec3 out = chest(player).add(Vec3.directionFromRotation(sl.getRandom().nextFloat() * 40 - 25, anyYaw(sl)).scale(3.2));
                ParticleShapes.slashBetween(sl, SHINE.width(0.14f).lifetime(12).sweep(7), out, at);
            }
        }, () -> stopsPlaying(sl, player));
        music(sl, player, 40, "symphony_rises", 1.1f);                                              // 60 ticks of one rise
        FateSpindleLook.mark(player);
    }

    /** It is played back at the foe. */
    public static void symphonyPlays(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stopsPlaying(sl, player);
        fan(sl, player, FAN.lifetime(18).fade(0, 9).key(0, ModelFx.pose().frame(1)).key(2, ModelFx.pose().frame(2)).key(4, ModelFx.pose().frame(1)).key(6, ModelFx.pose().frame(2)).key(9, ModelFx.pose().frame(1)).key(18, ModelFx.pose().frame(0).scale(1.2f)));
        if (foe == null || foe.level() != sl) return;
        Vec3 from = spindle(player).add(0, 0.5, 0), way = chest(foe).subtract(from);
        float far = (float) way.length();
        if (far > 0.5f) ParticleShapes.modelAlong(sl, RIBBON.scale(1.1f, far / 3, 1.1f).lifetime(26).fade(2, 12).spin(8f).key(0, ModelFx.pose().scale(0.1f)).key(6, ModelFx.pose().scale(1f), ModelFx.Ease.IN), from, way);
        for (int i = 0; i < 3; i++) {                                                              // symphony_plays: three notes, at 0, 3 and 6 ...
            Vec3 aside = Spells.rightOf(player).scale((i - 1) * 0.5).add(0, 0.25 * i, 0);
            ParticleShapes.slashBetween(sl, SHINE.width(0.3f).delay(i * 3).lifetime(11).sweep(6), from.add(aside), chest(foe));
            Later.run(sl, i * 3 + 5, () -> {
                if (inWorld(sl, foe)) ParticleShapes.burst(sl, NOTES, chest(foe), 4, 0.04, 0.16);
            });
        }
        Later.run(sl, 5, () -> {
            if (here(sl, foe)) stringsUnder(sl, foe);
        });
        Later.run(sl, 12, () -> {                                                                  // ... and at 12 the one it is about
            if (!inWorld(sl, foe)) return;
            Vec3 at = chest(foe);
            float k = Math.min(3, wide(foe));
            ParticleShapes.slash(sl, BLACK_CUT.radius(1.2f * k), at.subtract(Spells.flatLook(player).scale(0.9 * k)), player.getYRot(), 0, -32);
            ParticleShapes.slash(sl, SILVER_CUT.radius(1.26f * k), at.subtract(Spells.flatLook(player).scale(0.9 * k)), player.getYRot(), 0, -32);
            scatter(sl, DARK_SNIPPET, foe, 12, 0.12);
            SpellFx.shockRing(sl, foe.position(), 2.8 * k, SILVER, 10, 0);
        });
        sound(sl, chest(foe), "symphony_plays", 1.1f, 1f);
        hush(sl, chest(player), "symphony_rises");
    }

    /** Let go too early. */
    public static void symphonyBroken(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stopsPlaying(sl, player);
        hush(sl, chest(player), "symphony_rises");
        fan(sl, player, FAN.lifetime(22).fade(0, 10).key(0, ModelFx.pose().frame(2)).key(2, ModelFx.pose().frame(2)).key(9, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(22, ModelFx.pose().up(-0.35f), ModelFx.Ease.IN));          // the strings snap
        ParticleShapes.burst(sl, HAND_SNIPPET, spindle(player).add(Spells.flatLook(player).scale(0.4)), 10, 0.04, 0.16);
        ParticleShapes.burst(sl, HAND_NOTE.gravity(0.05f).color(0xFF8A92A4), spindle(player).add(Spells.flatLook(player).scale(0.5)), 6, 0.03, 0.1);                                               // they fall, gray
        sound(sl, chest(player), "symphony_broken", 1f, 1f);
    }

    /** The staves of the Grand Symphony round the bearer, in this woman's colour, until the next movement takes their place. */
    private static void staves(ServerLevel sl, Player player, int movement, int lady, int ticks) {
        float k = tall(player), size = STAVES[movement];
        ParticleShapes.clearModels(sl, player, GRANDLY);
        ParticleShapes.modelOn(sl, STAVE.scale(size * k).color(colorOf(lady)).lifetime(ticks).fade(5, 14).spin(1.1f + 0.7f * movement).tag(GRANDLY).key(0, ModelFx.pose().scale(movement == 0 ? 0.15f : 0.8f)).key(16, ModelFx.pose().scale(1f), ModelFx.Ease.OUT)
                .during(0, ticks, ModelFx.pose().up(0.12f * movement), ModelFx.Ease.IN_OUT), player, new Vec3(0, 0.2, 0), player.getYRot(), 0, 0);
        ParticleShapes.modelOn(sl, SEAL.scale(3.4f * size * k).color(colorOf(lady) & 0xB0FFFFFF).lifetime(ticks).fade(8, 14).spin(-1f).tag(GRANDLY), player, new Vec3(0, 0.07, 0), player.getYRot(), 0, 0);
    }

    private static boolean isGrand(Player player) {
        return SHOWN.isGoing(GRANDLY + player.getUUID()) || SHOWN.isGoing(RESTING + player.getUUID());
    }

    private static void stopsGrand(ServerLevel sl, Player player) {
        SHOWN.stop(GRANDLY + player.getUUID());
        SHOWN.stop(RESTING + player.getUUID());
        ParticleShapes.clearModels(sl, player, GRANDLY);
        FateSpindleLook.mark(player);
    }

    /** What is heard of it stops: each movement is written longer than it may last, and the next one takes its place on a beat. */
    private static void hushGrand(ServerLevel sl, Player player) {
        for (String part : GRAND_PARTS) hush(sl, chest(player), part);
    }

    /** Grand Symphony: it begins and goes with the bearer. */
    public static void grandBegins(Player player, double radius) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        stopsPlaying(sl, player);
        if (isGrand(player)) hushGrand(sl, player);
        SHOWN.stop(RESTING + player.getUUID());
        staves(sl, player, 0, -1, MOVEMENT);
        for (int i = 0; i < 3; i++) {                                                              // grand_begins: three taps, at 0, 10 and 20
            int at = i * 10;
            Later.run(sl, at, () -> {
                if (!here(sl, player)) return;
                SpellFx.shockRing(sl, groundUnder(player, sl), 2.5 + at * 0.1, SILVER, 9, 0);
                ParticleShapes.ring(sl, HAND_NOTE, spindle(player), 0.2, 4, 0.06);
            });
        }
        double wide = Mth.clamp(radius, 4, 40);
        ripple(sl, groundUnder(player, sl), wide, 0xC0D8E2EE, 40, 24);                              // so far it will be heard
        SHOWN.going(sl, GRANDLY + player.getUUID(), player, 8, GRAND, t -> {
            Vec3 at = player.position().add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(1 + 3.5 * sl.getRandom().nextDouble()));
            ParticleShapes.spawn(sl, NOTES, at.add(0, 0.6 + sl.getRandom().nextDouble(), 0), new Vec3(0, 0.05, 0));
        }, () -> stopsGrand(sl, player));
        music(sl, player, HEARD, "grand_begins", 1.2f);
        FateSpindleLook.mark(player);
    }

    /** Movement 1, 2 or 3 in the colour of the leading woman (-1: none). */
    public static void grandMovement(Player player, int movement, double radius, int lady) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int which = Mth.clamp(movement, 1, 3);
        double wide = Mth.clamp(radius, 4, 40);
        staves(sl, player, which, lady, MOVEMENT + 40);
        movement(sl, player, which - 1, wide);
        Vec3 ground = groundUnder(player, sl);
        SpellFx.shockRing(sl, ground, wide * 0.96, colorOf(lady), 22, 3);
        for (int i = 0; i < 3 + which; i++) {                                                      // and strings run up round the bearer
            Vec3 foot = ground.add(Vec3.directionFromRotation(0, player.getYRot() + i * 360f / (3 + which)).scale(1.3));
            ParticleShapes.slashBetween(sl, DRAWN.color(colorOf(lady) & 0xD0FFFFFF).delay(i).lifetime(18).sweep(7), foot, foot.add(0, 2.2 + 0.4 * which, 0));
        }
        hushGrand(sl, player);
        music(sl, player, HEARD, "grand_movement_" + which, 1.2f);
    }

    /** The last movement. It rings out by itself: grandEnds may be called at once. */
    public static void grandCrescendo(Player player, double radius, int lady) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        double wide = Mth.clamp(radius, 4, 40);
        float k = tall(player);
        crescendo(sl, player, wide);
        ParticleShapes.clearModels(sl, player, GRANDLY);
        // the staves are flung as wide as it reaches, and over all of it the eye stands open
        ParticleShapes.modelOn(sl, STAVE.scale(STAVES[3] * k).color(colorOf(lady)).lifetime(66).fade(0, 26).spin(4f).tag(GRANDLY).key(0, ModelFx.pose().scale(1f)).key(12, ModelFx.pose().scale((float) Mth.clamp(wide / (STAVES[3] * 3.1), 1.2, 3.6)), ModelFx.Ease.OUT).key(66, ModelFx.pose().up(1.4f), ModelFx.Ease.IN), player, new Vec3(0, 0.3, 0), player.getYRot(), 0, 0);
        ParticleShapes.modelOnTurning(sl, EYE.scale(1.5f * k).lifetime(70).fade(2, 14).tag(GRANDLY).key(0, ModelFx.pose().frame(2).scale(0.6f)).key(6, ModelFx.pose().frame(4).scale(1.1f), ModelFx.Ease.OUT).key(48, ModelFx.pose().frame(3).scale(1f)).key(53, ModelFx.pose().frame(4).scale(1.15f), ModelFx.Ease.OUT).key(70, ModelFx.pose().frame(1), ModelFx.Ease.IN), player, new Vec3(0, player.getBbHeight() + 1.3 * k, 0), 0, 0, 0);
        Vec3 ground = groundUnder(player, sl);
        SpellFx.shockRing(sl, ground, wide, colorOf(lady), 18, 4);
        Later.run(sl, 50, () -> {                                                                  // the last chord
            if (!here(sl, player)) return;
            Vec3 now = groundUnder(player, sl);
            for (int i = 0; i < 3; i++) SpellFx.shockRing(sl, now, wide * (1 - 0.22 * i), HERS[i], 20, i * 3);
            ParticleShapes.modelOn(sl, LOOSENED.scale(2.4f * k).color(colorOf(lady)).lifetime(30).fade(0, 14).unseenByWearer().key(0, ModelFx.pose().frame(1).scale(0.4f)).key(9, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT).key(30, ModelFx.pose().frame(3)), player, chestHigh(player), player.getYRot(), 0, 0);
            ParticleShapes.ring(sl, NOTES, chest(player), 1.8, 26, 0.3);                             // (not out of the breast: they would fly into the bearer's eyes)
        });
        SHOWN.stop(GRANDLY + player.getUUID());
        SHOWN.going(sl, RESTING + player.getUUID(), player, 9, MOVEMENT, t -> {
            Vec3 at = player.position().add(Vec3.directionFromRotation(0, anyYaw(sl)).scale(1.5 + 4 * sl.getRandom().nextDouble()));
            ParticleShapes.spawn(sl, NOTES, at.add(0, 0.6 + sl.getRandom().nextDouble(), 0), new Vec3(0, 0.06, 0));
        }, () -> comesToRest(sl, player));
        hushGrand(sl, player);
        music(sl, player, HEARD, "grand_crescendo", 1.4f);
    }

    /** The strings are wound up again. */
    private static void comesToRest(ServerLevel sl, Player player) {
        stopsGrand(sl, player);
        if (!here(sl, player)) return;
        ParticleShapes.modelOn(sl, winding(player, 26, 9f).key(0, ModelFx.pose().frame(0).scale(1.8f)).key(20, ModelFx.pose().frame(1).scale(0.9f), ModelFx.Ease.IN_OUT), player, Vec3.ZERO, 0, 0, 0);
        ParticleShapes.ring(sl, GLINT, chest(player), 0.8, 10, -0.03);
        music(sl, player, HEARD, "grand_ends", 1f);
    }

    /** It is over: played to its end, stopped, or broken off. */
    public static void grandEnds(Player player, boolean broken) {
        ServerLevel sl = level(player);
        if (sl == null || !broken && SHOWN.isGoing(RESTING + player.getUUID())) return;           // the crescendo still rings
        boolean was = isGrand(player);
        stopsGrand(sl, player);
        hushGrand(sl, player);
        if (!broken) {
            comesToRest(sl, player);
            return;
        }
        float k = tall(player);
        if (was) ParticleShapes.modelOn(sl, STAVE.scale(STAVES[1] * k).color(0xFF8A92A4).lifetime(20).fade(0, 14).spin(-3f).key(20, ModelFx.pose().scale(1.3f).up(-0.8f), ModelFx.Ease.IN), player, new Vec3(0, 0.3, 0), player.getYRot(), 0, 0);        // the staves come down, gray
        ParticleShapes.burst(sl, HAND_SNIPPET, chest(player), 14, 0.05, 0.2);
        sound(sl, chest(player), "symphony_broken", 1.2f, 0.92f);
    }

    /** Words of Fate: it freezes in fear for so long. */
    public static void wordOfFate(Player player, LivingEntity foe, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl) return;
        int shut = 8, lasts = Math.max(30, ticks);                                                 // word_of_fate: fear shuts at 8
        word(sl, player, foe);
        ParticleShapes.clearModels(sl, foe, FEAR_TAG);
        float k = sign(foe), yaw = facing(player, foe);
        // Fate looks at it, for as long as it cannot move, and one dark thread holds it upright
        ParticleShapes.modelOn(sl, looking(0.85f * k, lasts - 6).delay(6).tag(FEAR_TAG), foe, new Vec3(0, foe.getBbHeight() + 0.85 * k, 0), yaw, 12, 0);
        ParticleShapes.modelOn(sl, winding(foe, lasts, 0f).color(0xFF7A8398).tag(FEAR_TAG).unseenByWearer().key(0, ModelFx.pose().frame(0).scale(1.8f).spin(-160)).key(shut, ModelFx.pose().frame(1).scale(0.95f).spin(0), ModelFx.Ease.IN), foe, Vec3.ZERO, yaw, 0, 0);
        Later.run(sl, shut, () -> {
            if (!here(sl, foe)) return;
            scatter(sl, DARK_SNIPPET, foe, 10, 0.04);
            SpellFx.closingRing(sl, foe.position(), 2 * wide(foe), NEARLY_BLACK, 8, 0);
        });
        sound(sl, chest(player), "word_of_fate", 1.2f, 1f);
    }

    /** What is done to their own mouth the bearer sees low before their eyes. */
    private static void ownLips(Player player, ModelFx lips) {
        if (player instanceof ServerPlayer bearer) beforeEyes(bearer, lips.scale(0.42f).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.5f).up(-0.62f).yaw(180)));
    }

    /** The bearer is silenced for it. */
    public static void silenced(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, player, LIPS_TAG);
        sewnLips(sl, player, new ModelFx.Pose[]{ModelFx.pose().frame(0), ModelFx.pose().frame(2), ModelFx.pose().frame(4), ModelFx.pose().frame(6)}, new int[]{0, 3, 7, 11}, Math.max(30, ticks), 6, LIPS_TAG);          // silenced: three stitches
        ownLips(player, OWN_LIPS.lifetime(46).fade(2, 14).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(2)).key(7, ModelFx.pose().frame(4)).key(11, ModelFx.pose().frame(6)));
        sound(sl, player.getEyePosition(), "silenced", 0.8f, 1f);
    }

    /** They can speak again. */
    public static void silenceEnds(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, player, LIPS_TAG);
        sewnLips(sl, player, new ModelFx.Pose[]{ModelFx.pose().frame(6), ModelFx.pose().frame(0)}, new int[]{0, 12}, 16, 8, "fs_lips_open");
        Vec3 lips = player.getEyePosition().add(player.getLookAngle().scale(0.35)).add(0, -0.12, 0);
        ParticleShapes.burst(sl, HAND_SNIPPET.size(0.03f), lips, 5, 0.02, 0.05);
        ownLips(player, OWN_LIPS.lifetime(22).fade(3, 9).key(0, ModelFx.pose().frame(6)).key(12, ModelFx.pose().frame(0)));
        sound(sl, lips, "silence_ends", 0.7f, 1f);
    }

    /** Fatebender: the two fates changed places. */
    public static void fatesSwapped(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null || foe == null || foe.level() != sl || foe == player) return;
        int cross = 10;                                                                            // fates_swapped
        Vec3 a = chest(player), b = chest(foe), way = b.subtract(a);
        double far = way.length();
        // what each of them was goes over to the other, and in the middle they pass
        SpellFx.homing(sl, pale(player, cross + 7).color(0xD0FFFFFF).fade(1, 6), player.position(), foe, cross);
        SpellFx.homing(sl, pale(foe, cross + 7).color(0xD08FB4D8).fade(1, 6), foe.position(), player, cross);
        if (far > 0.6) ParticleShapes.modelAlong(sl, WOUND.scale(1.6f, (float) far / 3, 1.6f).lifetime(26).fade(3, 12).spin(16f), a, way);
        Vec3 aside = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.cross(Spells.UP).normalize().scale(0.5);
        Vec3 half = a.add(way.scale(0.5));
        for (int s = -1; s <= 1; s += 2) {                                                         // two threads that cross
            ParticleShapes.slashBetween(sl, SHINE.width(0.3f).lifetime(12).sweep(5), a.add(aside.scale(s)), half);
            ParticleShapes.slashBetween(sl, SHINE.width(0.3f).delay(5).lifetime(12).sweep(5), half, b.subtract(aside.scale(s)));
        }
        Later.run(sl, cross, () -> {
            for (LivingEntity one : new LivingEntity[]{player, foe}) {
                if (!here(sl, one)) continue;
                SpellFx.shockRing(sl, one.position(), 2.4 * wide(one), one == player ? RIVER : SILVER, 11, 0);
                ParticleShapes.modelOn(sl, winding(one, 22, one == player ? 12f : -12f).color(one == player ? 0xFFFFFFFF : 0xFF9AA6BE).key(0, ModelFx.pose().frame(1).scale(1.2f)).key(8, ModelFx.pose().scale(0.95f), ModelFx.Ease.OUT).key(22, ModelFx.pose().frame(0).scale(1.3f)), one, Vec3.ZERO, 0, 0, 0);
                scatter(sl, one == player ? GLINT : DARK_SNIPPET, one, 10, 0.06);
            }
        });
        sound(sl, half, "fates_swapped", 1.1f, 1f);
    }

    /** New Fate: three futures lie open. */
    public static void threeFates(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        EternalEdictLooks.threeFates(sl, player);
        float k = tall(player);
        Vec3 before = player.position().add(Spells.flatLook(player).scale(1.1 * k)), right = Spells.rightOf(player);
        for (int i = 0; i < 3; i++) {                                                              // three_fates: 0, 7, 14, each let down by one of the women
            Vec3 at = before.add(right.scale((i - 1) * 0.55 * k)).add(0, 1.7 * k, 0);
            ParticleShapes.slashBetween(sl, DRAWN.color(HERS[i] & 0xD0FFFFFF).delay(i * 7).lifetime(26).sweep(5), at.add(0, 2.6, 0), at);
        }
        sound(sl, chest(player), "three_fates", 0.9f, 1f);
    }

    /** One was taken (its name). */
    public static void newFate(Player player, String fate, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(40, ticks);
        fateTaken(sl, player, lasts);
        SHOWN.going(sl, LIVED + player.getUUID(), player, lasts, lasts, t -> {});                  // (the card at the hip is the spindle's, not one they drew themselves)
        float k = tall(player);
        ParticleShapes.modelOn(sl, LOOSENED.scale(0.9f * k).delay(6).lifetime(26).fade(1, 12).unseenByWearer().key(0, ModelFx.pose().frame(1).scale(0.4f)).key(8, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT).key(26, ModelFx.pose().frame(3)), player, chestHigh(player), player.getYRot(), 0, 0);          // new_fate: 6 it opens
        ParticleShapes.modelOn(sl, winding(player, 40, 8f).key(0, ModelFx.pose().frame(0).scale(1.6f)).key(32, ModelFx.pose().frame(1).scale(0.95f), ModelFx.Ease.IN_OUT), player, Vec3.ZERO, 0, 0, 0);
        sound(sl, chest(player), "new_fate", 1f, 1f);
    }

    /** It has been lived. */
    public static void newFateEnds(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SHOWN.stop(LIVED + player.getUUID());
        fateLaidDown(sl, player);
        Vec3 hip = player.position().add(0, player.getBbHeight() * 0.42, 0).subtract(Spells.rightOf(player).scale(0.38));
        for (int i = 0; i < 9; i++) ParticleShapes.spawn(sl, i % 3 == 0 ? SCRAP : SNIPPET, hip.add(SpellFx.jitter(0.12)), new Vec3(0, 0.02, 0).add(SpellFx.jitter(0.03)));
        ParticleShapes.modelOn(sl, winding(player, 22, -6f).color(0xC0FFFFFF).key(0, ModelFx.pose().frame(1).scale(0.95f)).key(22, ModelFx.pose().frame(0).scale(1.6f).up(-0.3f), ModelFx.Ease.IN), player, Vec3.ZERO, 0, 0, 0);
        sound(sl, chest(player), "new_fate_ends", 0.8f, 1f);
    }

    // =========================
    // Judgement (part 8)
    // =========================

    /** Blade of Fate, the sealed power: one huge cut. */
    public static void bladeOfFate(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int cuts = GREAT_BLADE_LANDS;
        Vec3 look = Spells.flatLook(player), shoulder = player.position().add(0, player.getBbHeight() * 0.72, 0).add(look.scale(0.35)).add(Spells.rightOf(player).scale(0.55 * spindleSide(player)));       // (beside their own eyes)
        boolean there = foe != null && foe.level() == sl;
        Vec3 at = there ? chest(foe) : shoulder.add(look.scale(2.6));
        Vec3 way = at.subtract(shoulder).multiply(1, 0, 1);
        float yaw = way.lengthSqr() < 0.01 ? player.getYRot() : Spells.yawOf(way);
        float size = (float) Mth.clamp((way.length() + 0.8) / 1.65, 1.5, 4.2), k = there ? Mth.clamp(sign(foe) * 1.1f, 0.9f, 2f) : 1f;
        // a blade twice as long as they are: up over the shoulder, and down through it
        ParticleShapes.model(sl, GREAT_BLADE.scale(size).lifetime(24).fade(2, 11).during(0, 0, ModelFx.pose().frame(0).spin(-90).pitch(-60).scale(0.3f)).key(4, ModelFx.pose().pitch(-105).scale(1f), ModelFx.Ease.OUT).key(cuts, ModelFx.pose().pitch(88), ModelFx.Ease.IN).key(11, ModelFx.pose().pitch(104), ModelFx.Ease.OUT).key(24, ModelFx.pose().pitch(108).frame(2)),
                shoulder, yaw, 0, 14);
        for (int i = 0; i < 4; i++) {                                                              // threads run together to be it
            Vec3 out = shoulder.add(Vec3.directionFromRotation(-40, yaw + 90 + i * 60).scale(2.2));
            ParticleShapes.slashBetween(sl, DRAWN.lifetime(9).sweep(4), out, shoulder.add(0, 1.2, 0));
        }
        Later.run(sl, cuts - 1, () -> {                                                            // it cuts wherever the foe is by then (SpindleBlade)
            if (!here(sl, player)) return;                                                         // who raised it is gone: it never cuts
            Vec3 before = (there && inWorld(sl, foe) ? chest(foe) : at).subtract(Vec3.directionFromRotation(0, yaw).scale(1.7 * k));
            ParticleShapes.slash(sl, BLACK_CUT.radius(2.4f * k).arc(165).width(0.36f * k).lifetime(14), before, yaw, 0, 82);
            ParticleShapes.slash(sl, SILVER_CUT.radius(2.5f * k).arc(165).width(0.1f), before, yaw, 0, 82);
        });
        Later.run(sl, cuts, () -> {
            if (!here(sl, player)) return;
            boolean still = there && inWorld(sl, foe);
            Vec3 middle = still ? chest(foe) : at, foot = still ? foe.position() : Spells.groundAt(player, sl, at);
            ParticleShapes.model(sl, GASH.scale(1.15f * k).lifetime(34).fade(0, 13).during(0, 0, ModelFx.pose().roll(12).frame(0)).key(3, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(14, ModelFx.pose().frame(1)).key(34, ModelFx.pose().frame(2), ModelFx.Ease.IN_OUT), middle, yaw + 180, 0, 0);
            ParticleShapes.model(sl, CLEFT.scale(5f * k).lifetime(50).fade(0, 28), foot.add(0, 0.09, 0), yaw, 0, 0);
            SpellFx.shockRing(sl, foot, 5 * k, SILVER, 10, 0);
            SpellFx.shockRing(sl, foot, 3.4 * k, NEARLY_BLACK, 13, 2);
            ParticleShapes.burst(sl, CUT_SNIPPET, middle, 16, 0.08, 0.34);
            ParticleShapes.burst(sl, SNIPPET, middle, 18, 0.08, 0.36);
        });
        sound(sl, at, "blade_of_fate", 1.5f, 1f);
    }

    /** So many blessings were cut from it. */
    public static void blessingsCut(LivingEntity foe, int count) {
        ServerLevel sl = level(foe);
        if (sl == null || count <= 0 || !SHOWN.rarely(sl, "blessings" + foe.getUUID(), 3)) return;
        int rings = Math.min(count, 4);
        float w = 0.95f * wide(foe);
        for (int i = 0; i < rings; i++) {                                                          // each was a ribbon round it
            float yaw = foe.yBodyRot + (i % 2 == 0 ? 20 : -35) + i * 15;
            ParticleShapes.model(sl, BLESSING.scale(w).delay(i * 2).lifetime(30).fade(2, 12).key(0, ModelFx.pose().frame(0)).key(3, ModelFx.pose().frame(0)).key(6, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(30, ModelFx.pose().frame(2).up(-0.35f * foe.getBbHeight()), ModelFx.Ease.IN),
                    foe.position().add(0, foe.getBbHeight() * (rings == 1 ? 0.6 : 0.32 + 0.45 * i / (rings - 1)), 0), yaw, 0, i % 2 == 0 ? 7 : -7);
        }
        Later.run(sl, 3, () -> {
            if (!inWorld(sl, foe)) return;
            ParticleShapes.burst(sl, CUT_SNIPPET, chest(foe), 3 + rings, 0.04, 0.14);
            ParticleShapes.burst(sl, GLINT, chest(foe), 4 + 2 * rings, 0.04, 0.16);
        });
        sound(sl, chest(foe), "blessing_cut", 0.7f + 0.08f * rings, 1f);
    }

    /** Nothing heals it for so long. */
    public static void noHealing(LivingEntity foe, int ticks) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        int lasts = Math.max(30, ticks);
        float k = sign(foe);
        ParticleShapes.clearModels(sl, foe, UNHEALED_TAG);
        // half a heart hangs over it by a thread that has been cut, and will not grow together
        ModelFx heart = HEART.scale(0.5f * k).color(0xFF8E97AC).lifetime(lasts).fade(3, 10).tag(UNHEALED_TAG).key(0, ModelFx.pose().frame(0).scale(0.6f)).key(5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(9, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(16, ModelFx.pose().frame(2), ModelFx.Ease.IN);
        int step = Math.max(24, lasts / 40);
        for (int t = 16 + step, n = 0; t < lasts; t += step, n++) heart = heart.key(t, ModelFx.pose().roll(n % 2 == 0 ? 9 : -9), ModelFx.Ease.IN_OUT);
        ParticleShapes.modelOn(sl, heart, foe, new Vec3(0, foe.getBbHeight() + 0.55 * k, 0), foe.getYRot(), 0, 0);
        scatter(sl, DARK_SNIPPET, foe, 6, 0.03);
        sound(sl, chest(foe), "no_healing", 0.8f, 1f);
    }

    /** While the Judge leads: her blade is in the bearer's hand until bladeAway. */
    public static void bladeInHand(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleBladeLook.inHand(player);
        if (!SHOWN.rarely(sl, "drawn" + player.getUUID(), 20)) return;
        ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.12f).lifetime(14).sweep(5), spindle(player).add(0, -0.9, 0), spindle(player).add(0, 0.9, 0).add(Spells.flatLook(player).scale(0.5)));                // it is drawn out of the dark
        Later.run(sl, 11, () -> {                                                                  // blade_drawn
            if (here(sl, player)) ParticleShapes.burst(sl, HAND_GLINT, spindle(player).add(Spells.flatLook(player).scale(0.4)), 7, 0.02, 0.08);
        });
        sound(sl, chest(player), "blade_drawn", 1f, 1f);
    }

    /** A blow with it. */
    public static void bladeSwings(Player player, LivingEntity foe) {
        ServerLevel sl = level(player);
        if (sl == null || !SHOWN.rarely(sl, "swings" + player.getUUID(), 3)) return;
        SpindleBladeLook.swings(player, foe);
        sound(sl, foe == null || foe.level() != sl ? spindle(player) : chest(foe), "blade_swing", 0.8f, 1f);                                                           // 2
    }

    /** It is gone from the hand. */
    public static void bladeAway(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        SpindleBladeLook.away(player);
        ParticleShapes.burst(sl, HAND_SNIPPET, spindle(player).add(0, 0.4, 0), 8, 0.02, 0.08);
        if (SHOWN.rarely(sl, "away" + player.getUUID(), 10)) sound(sl, spindle(player), "blade_away", 0.7f, 1f);
    }

    /** A judgement: 'ends' when it was the end of the foe. */
    public static void judged(Player player, LivingEntity foe, boolean ends) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        int falls = ends ? 8 : 2;                                                                  // judged, judged_end
        float k = sign(foe), yaw = facing(player, foe);
        Vec3 over = foe.position().add(0, foe.getBbHeight() + 0.95 * k, 0);
        ModelFx balance = BALANCE.scale(0.78f * k).lifetime(ends ? 40 : 28).fade(1, 12).key(0, ModelFx.pose().frame(0).up(0.25f)).key(falls, ModelFx.pose().frame(1).up(0), ModelFx.Ease.IN).key(falls + 4, ModelFx.pose().frame(0.8f)).key(falls + 7, ModelFx.pose().frame(1));
        if (ends) balance = balance.key(18, ModelFx.pose().frame(1)).key(21, ModelFx.pose().frame(2), ModelFx.Ease.OUT).key(40, ModelFx.pose().up(-1.1f * k).roll(-14), ModelFx.Ease.IN);          // its thread is cut
        ParticleShapes.model(sl, balance, over, yaw, 0, 0);
        if (player != null && player.level() == sl && player != foe) EternalEdictLooks.judged(sl, player, foe);
        if (ends) Later.run(sl, falls, () -> {
            Vec3 middle = over.add(0, -0.95 * k - foe.getBbHeight() * 0.45, 0);
            SpellFx.shockRing(sl, middle.add(0, -foe.getBbHeight() * 0.5, 0), 3.8 * k, SILVER, 11, 0);
            ParticleShapes.model(sl, pale(foe, 24).color(0xC0FFFFFF).fade(1, 18).key(24, ModelFx.pose().up(1.5f).scale(0.8f), ModelFx.Ease.IN), middle.add(0, -foe.getBbHeight() * 0.5, 0), foe.yBodyRot, 0, 0);
            ParticleShapes.burst(sl, DARK_SNIPPET, middle, 16, 0.06, 0.26);
            ParticleShapes.burst(sl, CUT_SNIPPET, middle, 8, 0.05, 0.2);
        });
        sound(sl, chest(foe), ends ? "judged_end" : "judged", ends ? 1.2f : 0.9f, 1f);
    }

    /** How large what stands over a creature whose end is named is (the pathway's hourglass is as large). */
    private static float judgedSize(LivingEntity foe) {
        return Mth.clamp(tall(foe), 0.8f, 2.2f);
    }

    /** The place over that hourglass and its sign. */
    private static double overTheGlass(LivingEntity foe) {
        return foe.getBbHeight() + 0.6 + 2.95 * judgedSize(foe);
    }

    /**
     * The Last Edict: its end is named (dies, sleeps, leaves, serves, forgiven) and comes after so long. The hourglass over it, the sign and
     * what then becomes of it are the pathway's and drawn by EternalEdictVoice; here and in the next two is what the spindle adds.
     */
    public static void lastEdictNamed(Player player, LivingEntity foe, String end, int ticks) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        int lasts = Math.max(40, ticks);
        float k = judgedSize(foe), yaw = facing(player, foe);
        ParticleShapes.clearModels(sl, foe, ENDING);
        // over the glass that runs out the eye looks on: as it empties, the eye shuts
        ParticleShapes.modelOn(sl, EYE.scale(0.62f * k).delay(10).lifetime(lasts - 6).fade(6, 6).tag(ENDING).key(0, ModelFx.pose().frame(0)).key(14, ModelFx.pose().frame(3.6f), ModelFx.Ease.OUT).key(Math.max(16, lasts - 24), ModelFx.pose().frame(0.9f)).key(Math.max(17, lasts - 16), ModelFx.pose().frame(0), ModelFx.Ease.IN),
                foe, new Vec3(0, overTheGlass(foe), 0), yaw, 0, 0);
        // last_edict_named: three voices, at 0, 10 and 20; each of the women gives a thread of her own colour to it ...
        boolean there = player != null && player.level() == sl && player != foe && player.distanceToSqr(foe) < 64 * 64;
        for (int i = 0; i < 3; i++) {
            Vec3 mouth = there ? player.position().subtract(Spells.flatLook(player).scale(1.3)).add(Spells.rightOf(player).scale((1 - i) * 0.9)).add(0, 1.7, 0)
                    : chest(foe).add(Vec3.directionFromRotation(-20, yaw + (i - 1) * 50).scale(5));
            ParticleShapes.slashBetween(sl, DRAWN.color(HERS[i]).delay(i * 10).lifetime(40 - i * 10).sweep(8), mouth, chest(foe));
            ParticleShapes.slashBetween(sl, SHINE.color(HERS[i]).width(0.3f).delay(i * 10).lifetime(14).sweep(8), mouth, chest(foe));
            ParticleShapes.modelOn(sl, winding(foe, 40 - i * 6, i == 1 ? -9f : 9f).color(HERS[i]).delay(i * 10 + 6).key(0, ModelFx.pose().frame(0).scale(1.7f)).key(26 - i * 6, ModelFx.pose().frame(1).scale(1f + 0.08f * i), ModelFx.Ease.IN), foe, Vec3.ZERO, i * 120, 0, 0);
        }
        Later.run(sl, 32, () -> {                                                                  // ... and it is named
            if (!here(sl, foe)) return;
            SpellFx.shockRing(sl, foe.position(), 4 * k, SILVER, 14, 0);
            scatter(sl, GLINT, foe, 12, 0.08);
        });
        sound(sl, chest(foe), "last_edict_named", 1.1f, 1f);
        if (player != null && player.level() == sl && player.distanceToSqr(foe) > 40 * 40) sound(sl, chest(player), "last_edict_named", 0.8f, 1f);
    }

    /** It comes. */
    public static void lastEdictComes(Player player, LivingEntity foe, String end) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, foe, ENDING);
        float k = judgedSize(foe), yaw = facing(player, foe);
        Vec3 feet = foe.position(), middle = chest(foe), over = feet.add(0, overTheGlass(foe), 0);
        switch (end == null ? "" : end) {
            case "sleeps" -> {                                                                     // the eye shuts slowly, and what winds round it is soft
                ParticleShapes.model(sl, shutting(0.9f * k, 18, 22).key(40, ModelFx.pose().up(-1f * k), ModelFx.Ease.IN), over, yaw, 0, 0);
                ParticleShapes.modelOn(sl, winding(foe, 44, 2f).color(0xE0F2F0EA).key(0, ModelFx.pose().frame(0).scale(1.6f)).key(26, ModelFx.pose().frame(1).scale(0.95f), ModelFx.Ease.OUT), foe, Vec3.ZERO, 0, 0, 0);
                for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, SNIPPET.lifetime(50, 10), over.add(SpellFx.jitter(0.8 * k)), new Vec3(0, -0.015, 0));
                sound(sl, middle, "last_edict_sleeps", 1f, 1f);
            }
            case "leaves" -> {                                                                     // last_edict_leaves: at 16 the door shuts behind it
                float size = Math.max(0.9f, 1.05f * Math.max(tall(foe), 0.6f * wide(foe)));
                opens(sl, feet.subtract(Vec3.directionFromRotation(0, yaw).scale(0.7 * wide(foe))), yaw, size, 0, 1);
                Later.run(sl, 16, () -> {
                    ParticleShapes.burst(sl, DARK_SNIPPET, middle, 12, 0.02, 0.1);
                    SpellFx.closingRing(sl, feet, 2.4 * k, NEARLY_BLACK, 8, 0);
                });
                sound(sl, middle, "last_edict_leaves", 1f, 1f);
            }
            case "serves" -> {                                                                     // last_edict_serves: 6 and 14 its knees, 24 the knot
                if (player != null && player.level() == sl && player != foe) {
                    SpellFx.tether(sl, THREAD.width(0.08f), () -> here(sl, player) ? spindle(player) : null, () -> here(sl, foe) ? chest(foe) : null, 44);
                    ParticleShapes.model(sl, woman(GATHERER).scale(1.2f * tall(player)).color(0xC8FFFFFF).lifetime(48).fade(8, 22), player.position().subtract(Spells.flatLook(player).scale(1.2)), player.getYRot(), 0, 0);
                }
                for (int i = 0; i < 2; i++) SpellFx.shockRing(sl, feet, 1.6 * wide(foe), NEARLY_BLACK, 8, i == 0 ? 6 : 14);
                float front = foe.getBbWidth() * 0.5f;
                ParticleShapes.modelOnTurning(sl, TANGLE.scale(0.55f * sign(foe)).lifetime(46).fade(4, 14).during(0, 0, ModelFx.pose().forward(front + 0.8f).frame(0).scale(1.8f)).key(24, ModelFx.pose().forward(front + 0.1f).frame(1).scale(1f), ModelFx.Ease.IN).key(28, ModelFx.pose().frame(1.6f)).key(33, ModelFx.pose().frame(1)),
                        foe, new Vec3(0, foe.getBbHeight() * 0.62, 0), 0, 0, 0);
                sound(sl, middle, "last_edict_serves", 1f, 1f);
            }
            case "forgiven" -> {                                                                   // last_edict_forgiven: at 8 what was cut from it closes round it again
                for (int i = 0; i < 3; i++)
                    ParticleShapes.modelOn(sl, BLESSING.scale(0.95f * wide(foe)).delay(i * 3).lifetime(44 - i * 3).fade(4, 14).spin(1.5f).key(0, ModelFx.pose().frame(2).up(-0.2f)).key(8, ModelFx.pose().frame(0).up(0), ModelFx.Ease.OUT).key(44 - i * 3, ModelFx.pose().up(0.5f)), foe, new Vec3(0, foe.getBbHeight() * (0.3 + 0.27 * i), 0), i * 70, 0, 0);
                ParticleShapes.model(sl, EYE.scale(0.75f * k).lifetime(40).fade(3, 16).key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(40, ModelFx.pose().up(0.8f)), over, yaw, 0, 0);          // the only one that opens it
                Later.run(sl, 8, () -> {
                    if (here(sl, foe)) scatter(sl, MENDING, foe, 18, 0.04);
                });
                sound(sl, middle, "last_edict_forgiven", 1f, 1f);
            }
            default -> {                                                                           // last_edict_dies: 8
                ParticleShapes.model(sl, shutting(0.9f * k, 8, 16), over, yaw, 0, 0);
                ParticleShapes.model(sl, woman(JUDGE).scale(1.7f * k).color(0xE0FFFFFF).lifetime(44).fade(4, 24).key(0, ModelFx.pose().up(-0.4f)).key(8, ModelFx.pose().up(0), ModelFx.Ease.OUT), feet.subtract(Vec3.directionFromRotation(0, yaw).scale(1.5 * k)), yaw, 0, 0);
                Later.run(sl, 8, () -> {
                    ParticleShapes.model(sl, GASH.scale(0.9f * k).lifetime(30).fade(0, 12).during(0, 0, ModelFx.pose().roll(-18).frame(0)).key(3, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(30, ModelFx.pose().frame(2)), middle, yaw, 0, 0);
                    ParticleShapes.burst(sl, DARK_SNIPPET, middle, 20, 0.07, 0.3);
                    SpellFx.shockRing(sl, feet, 5 * k, NEARLY_BLACK, 14, 0);
                });
                sound(sl, middle, "last_edict_dies", 1.2f, 1f);
            }
        }
    }

    /** It will not come. */
    public static void lastEdictUndone(LivingEntity foe) {
        ServerLevel sl = level(foe);
        if (sl == null) return;
        ParticleShapes.clearModels(sl, foe, ENDING);
        float k = judgedSize(foe);
        ParticleShapes.model(sl, EYE.scale(0.62f * k).lifetime(22).fade(0, 10).key(0, ModelFx.pose().frame(1)).key(4, ModelFx.pose().frame(4), ModelFx.Ease.OUT).key(22, ModelFx.pose().up(0.6f)), foe.position().add(0, overTheGlass(foe), 0), foe.getYRot(), 0, 0);
        ParticleShapes.modelOn(sl, winding(foe, 24, -12f).key(0, ModelFx.pose().frame(1).scale(1f)).key(4, ModelFx.pose().frame(1)).key(24, ModelFx.pose().frame(0).scale(1.8f).up(-0.3f), ModelFx.Ease.OUT), foe, Vec3.ZERO, 0, 0, 0);          // last_edict_undone: 4 the thread is let go
        sound(sl, chest(foe), "last_edict_undone", 0.9f, 1f);
    }

    // =========================
    // Prices (part 10). Most of these only the bearer sees and hears
    // =========================

    /** The ledger comes into the bearer's sight for a moment: from so many knots to so many (0..8). */
    private static void ledger(ServerLevel sl, ServerPlayer bearer, float from, float to, boolean paid) {
        ParticleShapes.clearModels(sl, bearer, CORD_TAG);
        ModelFx cord = CORD.scale(0.42f).lifetime(46).fade(4, 12).tag(CORD_TAG).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.55f).up(0.72f).yaw(180)).key(0, ModelFx.pose().frame(from).up(0.95f)).key(7, ModelFx.pose().up(0.72f), ModelFx.Ease.OUT)
                .key(12, ModelFx.pose().frame(from)).key(20, ModelFx.pose().frame(to), paid ? ModelFx.Ease.OUT : ModelFx.Ease.OUT_BACK);
        if (!paid) cord = cord.during(20, 22, ModelFx.pose().scale(1.08f)).during(22, 28, ModelFx.pose().scale(1f));
        beforeEyes(bearer, cord);
    }

    /** Fate Debt grew to this fraction (0..1) of full. */
    public static void debtGrows(Player player, float fraction) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        float now = Mth.clamp(fraction, 0f, 1f), before = Math.min(now, OWED.getOrDefault(player.getUUID(), 0f));
        if (!(player instanceof ServerPlayer bearer) || !SHOWN.rarely(sl, "owes" + player.getUUID(), 10)) return;              // (what it grows meanwhile is shown the next time)
        OWED.put(player.getUUID(), now);
        ledger(sl, bearer, before * 8, now * 8, false);
        soundFor(bearer, bearer.getEyePosition(), "debt_grows", 0.5f + 0.3f * now, 1.05f - 0.15f * now);
    }

    /** A strong kill paid some of it back. */
    public static void debtPaid(Player player, float fraction) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        float now = Mth.clamp(fraction, 0f, 1f), before = Math.max(now, OWED.getOrDefault(player.getUUID(), now));
        OWED.put(player.getUUID(), now);
        if (now < 1f) handLetsGo(sl, player);
        if (!(player instanceof ServerPlayer bearer)) return;
        ledger(sl, bearer, before * 8, now * 8, true);
        for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(bearer, small(MENDING), inSight(bearer, 1.4, (i - 3.5) * 0.12, 0.45), SpellFx.jitter(0.015).add(0, 0.01, 0));
        soundFor(bearer, bearer.getEyePosition(), "debt_paid", 0.7f, 1f);
    }

    private static float handAt(int left, int of) {
        return HAND_NEAR + (HAND_WAITS - HAND_NEAR) * Mth.clamp(left / (float) Math.max(1, of), 0f, 1f);
    }

    /** The hand of Fate hangs over the bearer, lower with every second, for as long as it counts (debtTick): dormant, it is gone, and comes back with the clock. */
    private static void handWaits(ServerLevel sl, Player player, int of, int left, int fadeIn) {
        UUID id = player.getUUID();
        CLOCKS.put(id, new Clock(of, left, sl.getGameTime()));
        if (SHOWN.isGoing(HAND_TAG + id)) return;
        ParticleShapes.clearModels(sl, player, HAND_TAG);
        float k = tall(player), from = handAt(left, of);
        ModelFx hand = HAND.scale(HAND_SIZE * k).lifetime(left + 40).fade(fadeIn, 10).tag(HAND_TAG).key(0, ModelFx.pose().frame(0).up(from * k));
        int step = Math.max(26, left / 30);
        for (int t = step, n = 0; t < left; t += step, n++) {                                      // it comes down by itself; its fingers feel for them
            float part = t / (float) left;
            hand = hand.key(t, ModelFx.pose().up((from + (HAND_NEAR - from) * part) * k).frame(0.75f * part + (n % 2 == 0 ? 0.22f : 0f)).roll(n % 2 == 0 ? 3f : -3f), ModelFx.Ease.IN_OUT);
        }
        ParticleShapes.modelOn(sl, hand.key(left, ModelFx.pose().up(HAND_NEAR * k).frame(0.9f).roll(0)), player, Vec3.ZERO, player.getYRot(), 0, 0);
        SHOWN.going(sl, HAND_TAG + id, player, 10, left + 40, t -> {
            Clock clock = CLOCKS.get(id);
            if (clock == null || sl.getGameTime() - clock.told > 45) handLetsGo(sl, player);          // nobody counts any more
        }, () -> CLOCKS.remove(id));
    }

    /** It opens, and goes up without them. */
    private static void handLetsGo(ServerLevel sl, Player player) {
        Clock clock = CLOCKS.remove(player.getUUID());
        if (!SHOWN.stop(HAND_TAG + player.getUUID())) return;
        ParticleShapes.clearModels(sl, player, HAND_TAG);
        float k = tall(player), at = clock == null ? HAND_WAITS : handAt(clock.left, clock.of);
        ParticleShapes.modelOn(sl, HAND.scale(HAND_SIZE * k).lifetime(34).fade(0, 20).key(0, ModelFx.pose().frame(0.6f).up(at * k)).key(8, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(34, ModelFx.pose().up((at + 7) * k), ModelFx.Ease.IN), player, Vec3.ZERO, player.getYRot(), 0, 0);
    }

    /** It is full: Fate collects after so long. Everyone hears it. */
    public static void debtCalls(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        int lasts = Math.max(20, ticks);
        float k = tall(player);
        handLetsGo(sl, player);
        handWaits(sl, player, lasts, lasts, 40);
        for (int i = 0; i < 3; i++) {                                                              // debt_calls: three knocks, at 0, 16 and 32
            int knock = i;
            Later.run(sl, i * 16, () -> {
                if (!here(sl, player)) return;
                Vec3 ground = groundUnder(player, sl), over = chest(player).add(0, HAND_WAITS * 0.8 * k, 0);
                SpellFx.shockRing(sl, ground, 5 + 1.5 * knock, NEARLY_BLACK, 12, 0);
                SpellFx.shockRing(sl, over, 3 + knock, SILVER, 12, 0);                                // where it was knocked
                Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 60 + knock * 120).scale(0.5 * k);       // (never straight before their eyes)
                ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.14f).lifetime(46 - knock * 12).sweep(4), over.add(side.scale(3)), chest(player).add(side));          // and a thread from there to them
                ParticleShapes.burst(sl, DARK_SNIPPET, over, 8, 0.05, 0.2);
                if (player instanceof ServerPlayer bearer) screen(bearer, "debt", 14);
            });
        }
        if (player instanceof ServerPlayer bearer) {
            OWED.put(player.getUUID(), 1f);
            ledger(sl, bearer, 8, 8, false);
        }
        everywhere(sl, chest(player), HEARD, "debt_calls", 1.3f);
    }

    /** One second of that countdown. */
    public static void debtTick(Player player, int secondsLeft) {
        ServerLevel sl = level(player);
        if (sl == null || secondsLeft < 0) return;
        Clock clock = CLOCKS.get(player.getUUID());
        handWaits(sl, player, clock == null ? Math.max(1200, secondsLeft * 20) : Math.max(clock.of, secondsLeft * 20), Math.max(20, secondsLeft * 20), 16);
        if (!(player instanceof ServerPlayer bearer)) return;
        boolean soon = secondsLeft <= 10;
        if (soon || secondsLeft % 10 == 0) screen(bearer, "debt", soon ? 30 : 12);
        if (soon || secondsLeft % 5 == 0) {                                                        // a finger's thread touches them
            Vec3 at = chest(player), from = at.add(Vec3.directionFromRotation(-62, secondsLeft * 77f).scale(5));
            lineFor(bearer, DARK_THREAD.width(0.07f).lifetime(15).sweep(7), from, at);
            if (soon) lineFor(bearer, RED_TIP.width(0.05f).delay(4).lifetime(12), at.add(from.subtract(at).scale(0.4)), at);
        }
        soundFor(bearer, bearer.getEyePosition(), "debt_tick", soon ? 0.9f - 0.04f * secondsLeft : 0.35f, soon ? 1f + 0.02f * (10 - secondsLeft) : 1f);
    }

    /** Fate collects. */
    public static void debtCollected(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        Clock clock = CLOCKS.remove(player.getUUID());
        OWED.remove(player.getUUID());
        SHOWN.stop(HAND_TAG + player.getUUID());
        ParticleShapes.clearModels(sl, player, HAND_TAG);
        int shuts = 40;                                                                            // debt_collected: 0 the door gives, 40 it shuts
        float k = tall(player), from = clock == null ? HAND_NEAR : Math.min(HAND_NEAR + 1, handAt(clock.left, clock.of));
        // it comes down and closes round them; what it takes goes up with it. (The bearer sees the fingers shut before their own eyes)
        ParticleShapes.modelOn(sl, HAND.scale(HAND_SIZE * k).lifetime(shuts + 26).fade(2, 18).key(0, ModelFx.pose().frame(0.6f).up(from * k)).key(3, ModelFx.pose().frame(0.2f)).key(6, ModelFx.pose().up(0).frame(1), ModelFx.Ease.IN).key(10, ModelFx.pose().frame(3), ModelFx.Ease.IN)
                        .key(14, ModelFx.pose().scale(0.97f)).key(18, ModelFx.pose().scale(1f)).key(22, ModelFx.pose().up(0)).key(shuts, ModelFx.pose().up(4.5f * k).frame(2.8f), ModelFx.Ease.IN_OUT).key(shuts + 26, ModelFx.pose().up(17f * k), ModelFx.Ease.IN),
                player, Vec3.ZERO, player.getYRot(), 0, 0);
        ParticleShapes.model(sl, pale(player, shuts + 6).color(0xD0485068).delay(20).fade(3, 14).key(0, ModelFx.pose().up(0)).key(shuts - 20, ModelFx.pose().up(4.5f * k), ModelFx.Ease.IN_OUT).key(shuts + 6, ModelFx.pose().up(17f * k), ModelFx.Ease.IN), player.position(), player.yBodyRot, 0, 0);
        Vec3 ground = groundUnder(player, sl);
        SpellFx.closingRing(sl, ground, 7 * k, NEARLY_BLACK, 9, 0);
        Later.run(sl, 10, () -> {                                                                  // it has them
            if (!inWorld(sl, player)) return;
            SpellFx.shockRing(sl, ground, 6 * k, NEARLY_BLACK, 14, 0);
            SpellFx.shockRing(sl, ground, 4 * k, SILVER, 12, 2);
            ParticleShapes.model(sl, CLEFT.scale(5f * k).lifetime(60).fade(0, 34), ground.add(0, 0.08, 0), anyYaw(sl), 0, 0);
            scatter(sl, DARK_SNIPPET, player, 24, 0.14);
            scatter(sl, CUT_SNIPPET, player, 10, 0.1);
            if (player instanceof ServerPlayer bearer) screen(bearer, "backlash", 20);
        });
        for (int i = 0; i < 5; i++) {                                                              // every thread they held is pulled off the spindle
            Vec3 up = chest(player).add(Vec3.directionFromRotation(-58, i * 72f).scale(6 * k));
            ParticleShapes.slashBetween(sl, DARK_THREAD.delay(18 + i * 2).lifetime(24).sweep(8), spindle(player), up);
        }
        Later.run(sl, shuts, () -> {
            if (here(sl, player)) SpellFx.closingRing(sl, chest(player).add(0, 7 * k, 0), 4, NEARLY_BLACK, 8, 0);
        });
        if (player instanceof ServerPlayer bearer) screen(bearer, "debt", shuts + 6);
        everywhere(sl, chest(player), HEARD, "debt_collected", 1.4f);
    }

    /** Fate's Backlash took so much health. */
    public static void backlash(Player player, float health) {
        ServerLevel sl = level(player);
        if (sl == null || health <= 0 || !SHOWN.rarely(sl, "backlash" + player.getUUID(), 3)) return;
        float hard = Mth.clamp(health / Math.max(1f, player.getMaxHealth() * 0.3f), 0.25f, 1f);
        Vec3 hand = spindle(player);
        for (int i = 0; i < 2 + Math.round(3 * hard); i++) {                                         // the thread that was pulled at whips back into the hand
            Vec3 out = hand.add(Vec3.directionFromRotation(sl.getRandom().nextFloat() * 70 - 45, player.getYRot() + sl.getRandom().nextFloat() * 130 - 65).scale(1.3 + 1.2 * hard));
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.08f).delay(i).lifetime(10).sweep(2), out, hand);
            ParticleShapes.slashBetween(sl, RED_TIP.delay(i + 1), hand.add(out.subtract(hand).scale(0.35)), hand);
        }
        ParticleShapes.burst(sl, HAND_CUT, hand, 3 + Math.round(11 * hard), 0.04, 0.12 + 0.12 * hard);
        if (player instanceof ServerPlayer bearer) screen(bearer, "backlash", 8 + Math.round(14 * hard));
        sound(sl, hand, "backlash", 0.6f + 0.6f * hard, 1.1f - 0.15f * hard);
    }

    /** Half a heart of max health is torn away. */
    public static void heartTorn(Player player) {
        ServerLevel sl = level(player);
        if (sl == null || !(player instanceof ServerPlayer bearer)) return;
        beforeEyes(bearer, HEART.scale(0.42f).lifetime(48).fade(3, 14).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.7f).up(0.34f).yaw(180)).key(0, ModelFx.pose().frame(0).scale(0.8f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(5, ModelFx.pose().frame(0))
                .key(8, ModelFx.pose().frame(1), ModelFx.Ease.OUT).key(18, ModelFx.pose().frame(2)).key(48, ModelFx.pose().frame(3), ModelFx.Ease.IN));          // heart_torn: 6
        Later.run(sl, 6, () -> {
            if (!here(sl, player)) return;
            for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(bearer, CUT_SNIPPET.size(0.05f), inSight(bearer, 1.5, SpellFx.jitter(0.14).x, 0.32), SpellFx.jitter(0.03));
            screen(bearer, "backlash", 10);
        });
        soundFor(bearer, bearer.getEyePosition(), "heart_torn", 0.9f, 1f);
    }

    /** Slept without the spindle: they are back. */
    public static void heartsMended(Player player) {
        ServerLevel sl = level(player);
        if (sl == null || !(player instanceof ServerPlayer bearer)) return;
        int beats = 17;                                                                            // hearts_mended: the first beat
        beforeEyes(bearer, HEART.scale(0.42f).lifetime(54).fade(5, 14).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.7f).up(0.34f).yaw(180)).key(0, ModelFx.pose().frame(3)).key(beats - 2, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.IN_OUT)
                .key(beats, ModelFx.pose().scale(1.16f), ModelFx.Ease.OUT).key(beats + 6, ModelFx.pose().scale(1f)).key(beats + 14, ModelFx.pose().scale(1f)).key(beats + 16, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT).key(beats + 22, ModelFx.pose().scale(1f)));
        Later.run(sl, beats, () -> {
            if (!here(sl, player)) return;
            for (int i = 0; i < 12; i++) ParticleShapes.spawnFor(bearer, small(MENDING), inSight(bearer, 1.5, 0.27 * Math.cos(i * Math.PI / 6), 0.32 + 0.27 * Math.sin(i * Math.PI / 6)), new Vec3(0, 0.008, 0));
        });
        soundFor(bearer, bearer.getEyePosition(), "hearts_mended", 0.9f, 1f);
    }

    /** The bearer tried to sleep. */
    public static void dreamless(Player player) {
        ServerLevel sl = level(player);
        if (sl == null || !(player instanceof ServerPlayer bearer) || !SHOWN.rarely(sl, "sleepless" + player.getUUID(), 40)) return;
        int opens = 28;                                                                            // dreamless: the eye
        beforeEyes(bearer, EYE.scale(0.6f).lifetime(58).fade(6, 12).firstPersonOnly().during(0, 0, ModelFx.pose().forward(1.9f).up(0.25f).yaw(180)).key(0, ModelFx.pose().frame(2.2f)).key(16, ModelFx.pose().frame(0.7f), ModelFx.Ease.IN_OUT).key(20, ModelFx.pose().frame(1.1f))
                .key(opens - 2, ModelFx.pose().frame(0.15f), ModelFx.Ease.IN_OUT).key(opens + 1, ModelFx.pose().frame(4).scale(1.18f), ModelFx.Ease.OUT).key(opens + 12, ModelFx.pose().scale(1f)).key(58, ModelFx.pose().frame(3.4f)));          // it all but shuts, and will not
        Later.run(sl, opens, () -> {
            if (here(sl, player)) screen(bearer, "shiver", 12);
        });
        soundFor(bearer, bearer.getEyePosition(), "dreamless", 0.8f, 1f);
    }

    /** Blind Musician: dark for so long. */
    public static void blind(Player player, int ticks) {
        ServerLevel sl = level(player);
        if (sl == null || !(player instanceof ServerPlayer bearer)) return;
        Later.run(sl, 6, () -> {                                                                   // blind: it is dark at 10 (a picture takes 5 to come)
            if (here(sl, player)) screen(bearer, "blind", Math.max(20, ticks - 6));
        });
        if (SHOWN.rarely(sl, "blind" + player.getUUID(), 20)) soundFor(bearer, bearer.getEyePosition(), "blind", 0.8f, 1f);
    }

    /** The Weaver leads: only outlines far away, on or off. */
    public static void eyeless(Player player, boolean on) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        String key = CLOTH_TAG + player.getUUID();
        boolean was = SHOWN.stop(key);
        ParticleShapes.clearModels(sl, player, CLOTH_TAG);
        if (!on) {
            if (was) clothFalls(sl, player);
            if (player instanceof ServerPlayer bearer) ScreenImages.hide(bearer, "fs_eyeless");
            return;
        }
        // her cloth lies over their eyes too, for as long as she leads; put on again now and then, for whoever came near since
        SHOWN.going(sl, key, player, 600, 72000, t -> {
            ParticleShapes.clearModels(sl, player, CLOTH_TAG);
            cloth(sl, player, 604, t == 0 ? 8 : 0, CLOTH_TAG);
        });
        if (was || !(player instanceof ServerPlayer bearer)) return;
        screen(bearer, "eyeless", 50);                                                             // they see it come down; after that only the far away is gone
        soundFor(bearer, bearer.getEyePosition(), "eyeless", 0.8f, 1f);                            // 14 the knot
    }

    /** A Fated Hunter comes for the bearer. */
    public static void hunterComes(Player player, LivingEntity hunter) {
        ServerLevel sl = level(hunter);
        if (sl == null) return;
        float yaw = facing(player, hunter), size = Math.max(0.9f, 1.15f * Math.max(tall(hunter), 0.6f * wide(hunter)));
        Vec3 feet = hunter.position(), way = Vec3.directionFromRotation(0, yaw);
        opens(sl, feet.subtract(way.scale(1.1 * wide(hunter))), yaw, size, 0, 36);
        // what steps out of it is only a dark shape at first
        ParticleShapes.model(sl, pale(hunter, 26).color(0xF0202432).fade(2, 14).key(0, ModelFx.pose().forward(-1.1f * wide(hunter)).scale(0.9f)).key(11, ModelFx.pose().forward(0).scale(1.04f), ModelFx.Ease.OUT), feet, yaw, 0, 0);
        ParticleShapes.modelOn(sl, winding(hunter, 60, 3f).color(0xFF6A7084).unseenByWearer().key(0, ModelFx.pose().frame(1).scale(1.1f)).key(60, ModelFx.pose().frame(0).scale(1.5f), ModelFx.Ease.IN), hunter, Vec3.ZERO, yaw, 0, 0);
        int[] steps = {0, 11, 21, 30, 38};                                                         // hunter_comes: its steps, faster and faster, and the horn at 48
        for (int step : steps) Later.run(sl, step, () -> {
            if (here(sl, hunter)) SpellFx.shockRing(sl, groundUnder(hunter, sl), 1.8 * wide(hunter), NEARLY_BLACK, 8, 0);
        });
        ParticleShapes.burst(sl, DARK_SNIPPET, chest(hunter), 14, 0.04, 0.16);
        Later.run(sl, 48, () -> {
            if (!here(sl, hunter)) return;
            ParticleShapes.modelOn(sl, looking(0.5f * sign(hunter), 40).color(0xFFFFC4CC).unseenByWearer(), hunter, new Vec3(0, hunter.getBbHeight() + 0.7 * sign(hunter), 0), facing(player, hunter), 0, 0);
            if (!(player instanceof ServerPlayer bearer) || !here(sl, player)) return;                // only they see whose thread it holds
            lineFor(bearer, THREAD.color(0xC0B03A4A).core(0xE0FFD0D6).lifetime(36).width(0.08f), chest(hunter), chest(player).add(0, -0.3, 0));
            lineFor(bearer, SHINE.color(0xB0D86A76).lifetime(20).sweep(14), chest(hunter), chest(player).add(0, -0.3, 0));
        });
        sound(sl, chest(hunter), "hunter_comes", 1.4f, 1f);
        if (player != null && player.level() == sl && player != hunter && player.distanceToSqr(hunter) > 24 * 24 && player instanceof ServerPlayer bearer)
            soundFor(bearer, bearer.getEyePosition().add(chest(hunter).subtract(bearer.getEyePosition()).normalize().scale(10)), "hunter_comes", 0.8f, 1f);
    }

    /** A Fated Hunter's time is up, or it lost its prey: it fades where it stands (it is gone right after). */
    public static void hunterLeaves(LivingEntity hunter) {
        ServerLevel sl = level(hunter);
        if (sl == null) return;
        // nothing may hang on it: it is taken out of the world in this very tick, so all of it stands where it stood
        float yaw = hunter.yBodyRot, k = tall(hunter), size = Math.max(0.9f, 1.15f * Math.max(k, 0.6f * wide(hunter)));
        Vec3 feet = hunter.position(), back = Vec3.directionFromRotation(0, yaw).scale(-1);
        opens(sl, feet.add(back.scale(1.0 * wide(hunter))), yaw, size, 0, 10);
        // what is left of it is drawn backwards into the dark it came out of, by the thread it held
        ParticleShapes.model(sl, pale(hunter, 22).color(0xE0202432).fade(0, 9).key(6, ModelFx.pose().forward(0)).key(20, ModelFx.pose().forward(-1.2f * wide(hunter)).scale(0.8f), ModelFx.Ease.IN), feet, yaw, 0, 0);
        Vec3 middle = chest(hunter), through = middle.add(back.scale(1.4 * wide(hunter)));
        for (int i = 0; i < 3; i++)
            ParticleShapes.slashBetween(sl, DARK_THREAD.width(0.09f).delay(3 + 2 * i).lifetime(13).sweep(5), middle.add(0, (i - 1) * 0.35 * k, 0), through);
        scatter(sl, DARK_SNIPPET, hunter, 12, 0.03);
        Later.run(sl, 20, () -> {
            SpellFx.closingRing(sl, feet, 1.8 * k, NEARLY_BLACK, 8, 0);
            ParticleShapes.burst(sl, SNIPPET, through, 6, 0.02, 0.08);
        });
        sound(sl, middle, "hunter_leaves", 1f, 1f);
    }

    // =========================
    // The end of all of it
    // =========================

    /** It stopped working for this player (put away, death, logout, another world): everything of it ends at once. */
    public static void ended(Player player) {
        ServerLevel sl = level(player);
        if (sl == null) return;
        UUID id = player.getUUID();
        if (SHOWN.isGoing(SEALING + id)) hush(sl, chest(player), "sealing");
        if (SHOWN.isGoing(PLAYING + id)) hush(sl, chest(player), "symphony_rises");
        if (SHOWN.isGoing(CARRIED + id)) hush(sl, chest(player), "river_flows");
        if (isGrand(player)) hushGrand(sl, player);
        if (SHOWN.isGoing(LIVED + id)) fateLaidDown(sl, player);
        clean(sl, player);
        for (String tag : List.of(SEALING, PLAYING, GRANDLY, PRYING, LIPS_TAG, CLOTH_TAG, CORD_TAG, HAND_TAG)) ParticleShapes.clearModels(sl, player, tag);
        ScreenImages.hide(player, "fs_*");
        SpindleLadies.clear(player);
        SpindleRiver.end(player);
        for (int slot = 0; slot < 3; slot++) SpindleEdictWords.ends(player, slot);
        SpindleBladeLook.away(player);
        FateSpindleLook.mark(player);
    }

    /** What goes on for this bearer stops: their loops, webs, knots and marks. */
    private static void clean(ServerLevel sl, Player player) {
        UUID id = player.getUUID();
        unmark(player);
        for (Web web : List.copyOf(WEBS.values())) if (web.key.endsWith(id.toString())) for (LivingEntity one : List.copyOf(web.caught)) leaveWeb(one);
        for (Tie tie : List.copyOf(TIES.values())) if (id.equals(tie.by)) untie(tie.one);
        for (Tie tie : List.copyOf(DEATH_TIES.values())) if (id.equals(tie.by)) untie(DEATH_TIES, DEATH_TIE_TAG, tie.one);
        FIRST.remove(id);
        CLOCKS.remove(id);
        SHOWN.forget(id);
    }

    /** Something of this is still going on for them, or on them. For the tests. */
    static boolean isGoing(Entity one) {
        return one != null && (SHOWN.isGoingOn(one) || WEBS.containsKey(one.getUUID()) || TIES.containsKey(one.getUUID()) || DEATH_TIES.containsKey(one.getUUID()) || CLOCKS.containsKey(one.getUUID()));
    }

    @SubscribeEvent
    public static void onFateSpindleFxLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerLevel sl = level(event.getEntity());
        if (sl == null) return;
        LivingEntity one = event.getEntity();
        clean(sl, event.getEntity());
        leaveWeb(one);                                                                         // and those another bearer has on them
        untie(one);
        untie(DEATH_TIES, DEATH_TIE_TAG, one);
        OWED.remove(one.getUUID());
    }

    @SubscribeEvent
    public static void onFateSpindleFxServerStops(ServerStoppingEvent event) {
        SHOWN.clear();
        WEBS.clear();
        TIES.clear();
        DEATH_TIES.clear();
        OWED.clear();
        CLOCKS.clear();
        STANDING.clear();
        FIRST.clear();
    }
}
