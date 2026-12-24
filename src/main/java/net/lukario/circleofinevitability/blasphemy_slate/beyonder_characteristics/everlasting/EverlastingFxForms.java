package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * The five Mythical Forms (EverlastingFxHigher.form...). The models are drawn by tools/model_gen/everlasting/forms.py and worn in place of the
 * wearer's own body, which is not drawn. The shape is the Sequence it belongs to:
 *
 *   4  The Unfinished Thought   a thinker of cracked marble with words shining out of the cracks. It walks, heavily
 *   3  The Envoy                a robe of sealed letters, a sealed envelope for a face, wings of pages. They fold on the ground and beat in the air
 *   2  The Attendant            an empty black robe that hangs in the air; many arms move under it
 *   1  Voice of the Heart       nobody. Now and then the shadow of a ripple
 *   0  Everlasting              a towering empty robe over a starry void, a Formless Door for a face, seven gates turning slowly round it
 *
 * What moves (robe, limbs, wings) is sent piece by piece, each going on from the frame the one before it is in. What only hangs there (hoods,
 * halo, gates) is sent anew every STEADY ticks. The wearer sees none of it in first person but the gates and the pool at their feet.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxForms {

    private EverlastingFxForms() {}

    // =========================
    // The models (their frames: forms.py)
    // =========================
    private static final ModelFx THINKER = solid("higher/thinker").frames(7).smooth(), THINKER_LIGHT = lying("higher/thinker_light").frames(7).smooth();
    private static final ModelFx ENVOY = solid("higher/envoy_robe").frames(6).smooth(), ENVOY_WINGS = solid("higher/envoy_wings").frames(4).smooth(), ENVOY_HEAD = solid("higher/envoy_head"),
            ENVOY_DOOR = solid("higher/envoy_door").pivot(8, 8, 3).frames(2).smooth(), ENVOY_HALO = light("higher/envoy_halo").pivot(8, 8, 3);
    private static final ModelFx ATTENDANT = solid("higher/attendant_robe").frames(6).smooth(), LIMBS = solid("higher/attendant_limbs").frames(7).smooth(), ATTENDANT_HOOD = solid("higher/attendant_hood");
    private static final ModelFx EVER = solid("higher/ever_robe").frames(6).smooth(), EVER_VOID = solid("higher/ever_void").unshaded().frames(6).smooth(), EVER_HOOD = solid("higher/ever_hood"),
            EVER_FACE = lying("higher/ever_face"), EVER_GATES = solid("higher/ever_gates").seeThrough(), VOID_POOL = lying("higher/void_pool");
    static final ModelFx LETTER_ONE = middle("higher/letter_one"), CHUNK = middle("higher/marble_chunk");
    private static final ModelFx HOLDS = solid("higher/tentacle_reach").frames(4).smooth(), STRETCHES = solid("higher/tentacle_long").frames(5).smooth();

    /** Marble that chips off, letters that come loose, void that drips. */
    static final ParticleFx CHIP = ParticleFx.of("fx/everlasting/chip").color(0xFFF1ECFF).endColor(0xC08F88B0).size(0.07f).endSize(0.045f).sizeRandom(0.6f).lifetime(22, 14).gravity(0.7f).friction(0.95f).collide().spin(14f).randomRotation();
    static final ParticleFx LETTER = ParticleFx.of("fx/everlasting/letter").color(0xFFFFFFFF).endColor(0x00E6DAC2).size(0.12f).endSize(0.1f).sizeRandom(0.4f).lifetime(34, 18).gravity(0.05f).friction(0.92f).spin(9f).randomRotation();
    private static final ParticleFx VOID_DROP = ParticleFx.of("fx/everlasting/ink_dot").color(0xFF2B2358).endColor(0x000B0820).size(0.1f).endSize(0.05f).sizeRandom(0.5f).lifetime(20, 12).gravity(0.12f).friction(0.93f);

    // =========================
    // How they move
    // =========================

    /** The thinker's frames: 0 stands, 1 has breathed in, 2 to 6 one round of its walk (6 = 2). The robes': 0 to 2 a slow sway, 3 to 5 blown back. */
    private static final float STANDS = 0, LEFT_DOWN = 2, ROUND_OVER = 6, BLOWN = 3;
    /** Faster than this (blocks a tick) stone walks, and cloth is blown back. */
    private static final double WALKS = 0.035, BLOWS = 0.09;
    /** One round of the walk: blocks, and the fewest and most ticks. */
    private static final double STRIDE = 2.2;
    private static final int QUICKEST = 14, SLOWEST = 36, BREATH = 34, SWAY = 18, FLUTTER = 5, LIMBS_ROUND = 64, LIMBS_KEYS = 6;
    /** The attendant touches no ground (blocks), and what only hangs there is sent anew this often (ticks). */
    private static final float FLOATS = 0.45f;
    private static final int STEADY = 100, OVERLAP = 6;
    /** How long each takes to come, by shape. */
    private static final int[] COMES = {34, 20, 24, 20, 16};
    /** How much of it is there at first, where it grows. */
    private static final float SMALL_ENVOY = 0.12f, SMALL_EVER = 0.1f;
    /** Nobody asked for it for so long: it is gone. */
    private static final int FORGOTTEN = 40, HIDES = 30;
    private static final float GATES_TURN = 0.6f, GATES_TILT = 14, HALO_TURNS = 1.2f;
    /** Out of their own eyes the gates are smaller and lie flat: low enough that nobody they look at hides behind one. */
    private static final float OWN_GATES = 0.65f;
    private static final String TAG = "ev_form_", STEADY_TAG = "ev_form_still_";

    /** One who wears a shape now, and the piece of its movement that is being shown. */
    private static final class Worn {
        final LivingEntity who;
        final int shape;
        final ServerLevel sl;
        final Vec3[] was = new Vec3[6];
        int at, pieces, stills, length;
        long asked, drawn, stillDrawn, spoke;
        boolean moves, flies, first = true;
        @Nullable ModelFx body, wings;

        Worn(LivingEntity who, int shape, ServerLevel sl) {
            this.who = who;
            this.shape = shape;
            this.sl = sl;
            this.asked = sl.getGameTime();
        }

        /** How fast it really goes, whoever or whatever moves it (blocks a tick, over the last ticks). */
        double speed() {
            Vec3 now = who.position(), old = was[at];
            was[at] = now;
            at = (at + 1) % was.length;
            if (old == null) return 0;
            double far = now.subtract(old).multiply(1, shape == Everlasting.PHILOSOPHER ? 0 : 1, 1).length() / was.length;
            return far > 2 ? 0 : far;                                                             // a teleport is not a step
        }

        /** How much larger than a player. A worn model does not grow with its wearer. */
        float size() {
            return Mth.clamp((who instanceof Player ? 1.8f : who.getType().getHeight()) / 1.8f * who.getScale(), 0.4f, 6f);
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    @SubscribeEvent
    public static void onEverlastingFxFormsServerStops(ServerStoppingEvent event) {
        WORN.clear();
    }

    // =========================
    // Taking it, wearing it, ending it
    // =========================

    static void taken(ServerLevel sl, LivingEntity who, int shape) {
        play(sl, who.position(), "form_" + shape, shape == Everlasting.EVERLASTING ? 3f : 1.6f, 1f);
        switch (shape) {
            case Everlasting.PHILOSOPHER -> turnsToStone(sl, who);
            case Everlasting.MESSENGER -> lettersComeTogether(sl, who);
            case Everlasting.ATTENDANT -> climbsOutOfTheDark(sl, who);
            case Everlasting.VOICE -> becomesSound(sl, who);
            default -> isEverlasting(sl, who);
        }
        if (shape != Everlasting.VOICE) begin(sl, who, shape);
    }

    private static Worn begin(ServerLevel sl, LivingEntity who, int shape) {
        if (WORN.containsKey(who.getUUID())) clear(sl, who);
        Worn worn = new Worn(who, shape, sl);
        WORN.put(who.getUUID(), worn);
        HiddenBody.hide(who, HIDES);
        Later.repeat(sl, 1, Integer.MAX_VALUE, t -> goesOn(worn));
        return worn;
    }

    /** Every 10 ticks: it is still worn. Draws it if it is not shown yet, and lets a little fall off it. */
    static void lives(ServerLevel sl, LivingEntity who, int shape) {
        if (shape == Everlasting.VOICE) return;
        Worn worn = WORN.get(who.getUUID());
        if (worn == null || worn.shape != shape || worn.sl != sl) worn = begin(sl, who, shape);
        worn.asked = sl.getGameTime();
        HiddenBody.hide(who, HIDES);
        float k = worn.size();
        Vec3 feet = who.position(), at = feet.add(Vec3.directionFromRotation(0, who.yBodyRot + 70 + sl.getRandom().nextFloat() * 220).scale(0.55 * k));   // beside or behind it, never before its own eyes
        int turn = (int) (sl.getGameTime() / 10);
        switch (shape) {
            case Everlasting.PHILOSOPHER -> {
                if (turn % 2 == 0) ParticleShapes.spawn(sl, CHIP, at.add(0, (0.7 + sl.getRandom().nextDouble()) * k, 0), SpellFx.jitter(0.04));
                ParticleShapes.spawn(sl, GLYPHS.color(turn % 3 == 0 ? RED_SCRIPT : VOICE).size(0.08f), at.add(0, 1.0 * k, 0), new Vec3(0, 0.05, 0).add(SpellFx.jitter(0.04)));
            }
            case Everlasting.MESSENGER -> {
                for (int i = worn.moves ? 0 : 1; i < 2; i++) ParticleShapes.spawn(sl, LETTER, at.add(SpellFx.jitter(0.4)).add(0, (0.5 + sl.getRandom().nextDouble()) * k, 0), SpellFx.jitter(0.06));
            }
            case Everlasting.ATTENDANT -> {
                ParticleShapes.spawn(sl, VOID_DROP, at.add(0, 0.5 * k, 0), SpellFx.jitter(0.03));
                if (turn % 6 == 0) flatRing(sl, RING_VOID_FLAT.color(tint(150, VIOLET)), Spells.groundAt(who, sl, feet), 1.4 * k, 30, 0);
            }
            default -> {
                ParticleShapes.spawn(sl, MOTE.size(0.07f), at.add(SpellFx.jitter(0.5)).add(0, 0.2 * k, 0), new Vec3(0, 0.02, 0).add(SpellFx.jitter(0.03)));
                if (turn % 8 == 0) flatRing(sl, RING_THIN_FLAT.color(tint(120, LILAC)), Spells.groundAt(who, sl, feet), 3.4 * k, 40, 0);
            }
        }
    }

    static void ends(ServerLevel sl, LivingEntity who, int shape) {
        Worn worn = WORN.remove(who.getUUID());
        clear(sl, who);
        if (shape != Everlasting.VOICE) HiddenBody.show(who);
        float k = worn == null ? 1 : worn.size();
        Vec3 feet = who.position(), middle = feet.add(0, 1.0 * k, 0);
        play(sl, feet, "form_ends", 1.3f, shape == Everlasting.EVERLASTING ? 0.8f : 1f);
        switch (shape) {
            case Everlasting.PHILOSOPHER -> {
                thrown(sl, who, CHUNK, 7, 0.5f * k, 1.6f, 22, true);
                ParticleShapes.burst(sl, CHIP, middle, 22, 0.1, 0.3);
                flatRing(sl, RING_SHOCK_FLAT.color(tint(200, LILAC)), feet, 2.6 * k, 14, 0);
            }
            case Everlasting.MESSENGER -> {
                thrown(sl, who, LETTER_ONE, 9, 0.7f * k, 2.4f, 26, true);
                ParticleShapes.burst(sl, LETTER, middle, 20, 0.08, 0.3);
            }
            case Everlasting.ATTENDANT -> {
                fallsAway(sl, who, ATTENDANT, LIMBS, k, FLOATS);
                ParticleShapes.model(sl, VOID_POOL.scale(1.4f * k).lifetime(26).fade(2, 8).spin(5).key(0, ModelFx.pose().scale(1f)).key(26, ModelFx.pose().scale(0.1f), ModelFx.Ease.IN), feet.add(0, 0.04, 0), 0, 0, 0);
                ParticleShapes.burst(sl, VOID_DROP, middle, 12, 0.05, 0.16);
            }
            case Everlasting.VOICE -> {
                for (int i = 0; i < 3; i++) showOn(sl, who, RING_SOUND.color(tint(150, LILAC)).scale(2.6f).delay(i * 4).lifetime(12).fade(3, 3).key(0, ModelFx.pose().scale(1f)).key(12, ModelFx.pose().scale(0.15f), ModelFx.Ease.IN), new Vec3(0, 1, 0));
                ParticleShapes.burst(sl, GLYPHS, middle, 8, 0.02, 0.06);
            }
            default -> {
                fallsAway(sl, who, EVER, EVER_VOID, k, 0);
                ParticleShapes.model(sl, EVER_GATES.scale(k).lifetime(24).fade(0, 6).rotation(0, GATES_TILT, 0).key(0, ModelFx.pose().scale(1f)).key(24, ModelFx.pose().scale(0.12f).spin(300).up(1.2f), ModelFx.Ease.IN), feet.add(0, 0.62 * k, 0), 0, 0, 0);
                fronts(sl, feet, 14, tint(220, LILAC), 26, 5, 0.6f);
                Later.run(sl, 22, () -> sun(sl, feet.add(0, 1.6 * k, 0), 0.8f, 12));
                ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).size(0.14f), middle, 24, 0.1, 0.4);
            }
        }
    }

    /** The robe, with nothing in it any more, falls to the ground. */
    private static void fallsAway(ServerLevel sl, LivingEntity who, ModelFx robe, ModelFx under, float k, float floats) {
        for (ModelFx part : new ModelFx[]{robe, under}) {
            ParticleShapes.model(sl, part.scale(k).lifetime(18).fade(0, 6).key(0, ModelFx.pose().frame(0)).key(18, ModelFx.pose().up(-2f * k).frame(2), ModelFx.Ease.IN), who.position().add(0, floats * k, 0), who.yBodyRot, 0, 0);
        }
    }

    private static void clear(ServerLevel sl, LivingEntity who) {
        for (String tag : new String[]{TAG, STEADY_TAG}) for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, who, tag + turn);
    }

    // =========================
    // Drawing it
    // =========================

    /** Every tick: it stands, walks or flies as its wearer does. False ends it. */
    private static boolean goesOn(Worn worn) {
        LivingEntity who = worn.who;
        long now = worn.sl.getGameTime();
        if (WORN.get(who.getUUID()) != worn) return false;
        if (who.level() != worn.sl || !who.isAlive() || who.isRemoved() || now - worn.asked > FORGOTTEN) {
            WORN.remove(who.getUUID());
            clear(worn.sl, who);
            if (who.isAlive()) HiddenBody.show(who);
            return false;
        }
        boolean stone = worn.shape == Everlasting.PHILOSOPHER, flies = !who.onGround();
        double speed = worn.speed();
        boolean moves = stone ? speed > WALKS && !flies : speed > (worn.moves ? BLOWS * 0.6 : BLOWS);
        if (worn.body == null || now - worn.stillDrawn >= STEADY) stills(worn, now);
        if (worn.body == null) {
            piece(worn, now, false, flies, 0);
            return true;
        }
        long age = now - worn.drawn;
        if (worn.first && age < COMES[worn.shape]) return true;
        boolean ends = age >= worn.length, changes = age >= 5 && (moves != worn.moves || worn.shape == Everlasting.MESSENGER && flies != worn.flies);
        if (stone && changes && !moves && !ends && frameNow(worn.body, age) > 4.4f) changes = false;             // it still sets that foot down
        if (ends || changes) piece(worn, now, moves, flies, speed);
        return true;
    }

    private static float frameNow(@Nullable ModelFx track, long age) {
        return track == null ? STANDS : track.poseAt(age).frame();
    }

    /** The next piece of its movement, from the frame it is in now. */
    private static void piece(Worn worn, long now, boolean moves, boolean flies, double speed) {
        long age = now - worn.drawn;
        boolean first = worn.body == null, stone = worn.shape == Everlasting.PHILOSOPHER;
        ModelFx empty = THINKER.noKeys();                                                         // only its keys are used
        ModelFx body = stone ? steps(empty, frameNow(worn.body, age), moves, speed / worn.size()) : cloth(empty, frameNow(worn.body, age), moves);
        List<ModelFx.Key> keys = body.keys();
        worn.length = keys.get(keys.size() - 1).tick();
        worn.wings = worn.shape != Everlasting.MESSENGER ? null : first ? opensWings(empty) : beats(empty, frameNow(worn.wings, age), flies, moves, worn.length);
        worn.body = body;
        worn.moves = moves;
        worn.flies = flies;
        worn.first = first;
        worn.drawn = now;
        int pieces = ++worn.pieces;
        String tag = TAG + pieces % 2, old = TAG + (pieces + 1) % 2;
        switch (worn.shape) {
            case Everlasting.PHILOSOPHER -> {
                part(worn, THINKER, tag, body, 0);
                part(worn, THINKER_LIGHT, tag, body, 0);
                if (moves) footfalls(worn, pieces);
            }
            case Everlasting.MESSENGER -> {
                part(worn, ENVOY, tag, body, 0);
                part(worn, ENVOY_WINGS, tag, worn.wings, 0);
                if (moves && flies) play(worn.sl, worn.who.position(), "letter_folds", 0.3f, 0.8f);
            }
            case Everlasting.ATTENDANT -> {
                part(worn, ATTENDANT, tag, body, FLOATS);
                part(worn, LIMBS, tag, round(empty, now, worn.length), FLOATS);
            }
            default -> {
                part(worn, EVER, tag, body, 0);
                part(worn, EVER_VOID, tag, body, 0);
            }
        }
        if (first) return;
        Later.run(worn.sl, 2, () -> {                                                            // the old piece goes when the new one stands in its place
            if (WORN.get(worn.who.getUUID()) == worn && worn.pieces == pieces) ParticleShapes.clearModels(worn.sl, worn.who, old);
        });
    }

    private static void part(Worn worn, ModelFx model, String tag, ModelFx track, float floats) {
        float k = worn.size();
        ModelFx shown = worn.first ? comes(model, worn.shape, k) : model;
        for (ModelFx.Key key : track.keys()) shown = shown.during(Math.max(0, before(track, key)), key.tick(), key.pose(), key.ease());
        ParticleShapes.modelOnTurning(worn.sl, shown.scale(k).tag(tag).unseenByWearer().shownWhileHidden().lifetime(worn.length + 14).fade(0, 0), worn.who, new Vec3(0, floats * k, 0), 0, 0, 0);
    }

    /** The tick of the key before this one: the keys of a track become spans, so that what comes can go on beside them. */
    private static int before(ModelFx track, ModelFx.Key key) {
        int i = track.keys().indexOf(key);
        return i <= 0 ? 0 : track.keys().get(i - 1).tick();
    }

    /** What only hangs there or turns: hoods, the halo, the gates. */
    private static void stills(Worn worn, long now) {
        boolean first = worn.body == null;
        String tag = STEADY_TAG + ++worn.stills % 2, old = STEADY_TAG + (worn.stills + 1) % 2;
        worn.stillDrawn = now;
        switch (worn.shape) {
            case Everlasting.MESSENGER -> {
                onHead(worn, ENVOY_HEAD, tag, first, 0);
                onHead(worn, ENVOY_HALO.color(tint(215, 0xFFE7B0)).spin(0).key(0, ModelFx.pose().roll(0)).key(STEADY, ModelFx.pose().roll(HALO_TURNS * STEADY)), tag, first, 0.06f);
                ModelFx door = ENVOY_DOOR.key(0, ModelFx.pose().frame(0));
                for (int t = 20; t + 24 <= STEADY; t += 40) door = door.key(t, ModelFx.pose().frame(0)).key(t + 10, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT).key(t + 24, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT);
                onHead(worn, door, tag, first, 0.06f);
            }
            case Everlasting.ATTENDANT -> onHead(worn, ATTENDANT_HOOD, tag, first, FLOATS);
            case Everlasting.EVERLASTING -> {
                onHead(worn, EVER_HOOD, tag, first, 0);
                onHead(worn, EVER_FACE, tag, first, 0);
                float k = worn.size(), turned = now % 600 * GATES_TURN;                           // 600 ticks are one round: they go on where the ones before them are
                ModelFx gates = (first ? comes(EVER_GATES, worn.shape, k) : EVER_GATES).spin(GATES_TURN).during(0, 0, ModelFx.pose().spin(turned)).tag(tag).shownWhileHidden().lifetime(STEADY + OVERLAP).fade(0, 0);
                ModelFx pool = (first ? VOID_POOL.key(0, ModelFx.pose().scale(0.1f)).key(COMES[worn.shape], ModelFx.pose().scale(1f), ModelFx.Ease.OUT) : VOID_POOL).scale(1.6f * k).spin(-0.4f).fade(first ? 2 : OVERLAP, OVERLAP);
                ParticleShapes.modelOn(worn.sl, gates.scale(k).unseenByWearer(), worn.who, new Vec3(0, 0.62 * k, 0), 0, GATES_TILT, 0);
                ParticleShapes.modelOn(worn.sl, gates.scale(OWN_GATES * k).firstPersonOnly(), worn.who, new Vec3(0, 0.62 * OWN_GATES * k, 0), 0, 0, 0);
                ParticleShapes.modelOn(worn.sl, pool.tag(tag).shownWhileHidden().lifetime(STEADY + OVERLAP), worn.who, new Vec3(0, 0.03 + 0.01 * (worn.stills % 2), 0), (float) (-(now % 900) * 0.4), 0, 0);
            }
            default -> {}
        }
        if (!first) Later.run(worn.sl, 2, () -> {
            if (WORN.get(worn.who.getUUID()) == worn) ParticleShapes.clearModels(worn.sl, worn.who, old);
        });
    }

    private static void onHead(Worn worn, ModelFx model, String tag, boolean first, float above) {
        float k = worn.size();
        float from = worn.shape == Everlasting.MESSENGER ? SMALL_ENVOY : SMALL_EVER, neck = worn.size() * 1.8f;
        if (first && worn.shape != Everlasting.ATTENDANT) {                                       // it grows with the robe, so its neck stays on it
            model = model.during(0, 0, ModelFx.pose().up((from - 1) * neck)).during(0, COMES[worn.shape], ModelFx.pose().up(0), ModelFx.Ease.OUT);
        }
        ModelFx shown = (first ? comes(model, worn.shape, k) : model).scale(k).tag(tag).unseenByWearer().shownWhileHidden().lifetime(STEADY + OVERLAP).fade(0, 0);
        ParticleShapes.modelOnHead(worn.sl, shown, worn.who, above * k, 0, 0, 0);
    }

    /** How it comes into being: stone closes round them, letters whirl together, a robe rises from the ground, or grows into the sky. */
    private static ModelFx comes(ModelFx model, int shape, float k) {
        int ticks = COMES[shape];
        return switch (shape) {
            case Everlasting.PHILOSOPHER -> model.during(0, 0, ModelFx.pose().scale(0.35f)).during(0, ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            case Everlasting.MESSENGER -> model.during(0, 0, ModelFx.pose().scale(SMALL_ENVOY).yaw(-540)).during(0, ticks, ModelFx.pose().scale(1f).yaw(0), ModelFx.Ease.OUT);
            case Everlasting.ATTENDANT -> model.during(0, 0, ModelFx.pose().up(-2.6f * k)).during(4, ticks, ModelFx.pose().up(0), ModelFx.Ease.OUT);
            default -> model.during(0, 0, ModelFx.pose().scale(SMALL_EVER)).during(0, ticks, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        };
    }

    // --- the movements, as keys

    /** Stone: breathes, or walks. */
    private static ModelFx steps(ModelFx track, float from, boolean walks, double speed) {
        if (from >= ROUND_OVER - 0.05f) from = LEFT_DOWN;
        track = track.key(0, ModelFx.pose().frame(from));
        int at = 0;
        if (walks) {
            int round = Mth.clamp((int) Math.round(STRIDE / Math.max(0.02, speed)), QUICKEST, SLOWEST) / 4 * 4;
            if (from < LEFT_DOWN) track = track.key(at += Math.max(3, round / 5), ModelFx.pose().frame(LEFT_DOWN), ModelFx.Ease.IN_OUT);
            for (float next = (float) Math.floor(Math.max(from, LEFT_DOWN)) + 1, last = Math.max(LEFT_DOWN, from); next <= ROUND_OVER; last = next, next++) {
                track = track.key(at += Math.max(1, Math.round((next - last) * round / 4)), ModelFx.pose().frame(next));
            }
            return track;
        }
        if (from > 0.02f) track = track.key(at += from > 1 ? 7 : Math.max(3, (int) (from * BREATH * 0.5f)), ModelFx.pose().frame(STANDS), ModelFx.Ease.OUT);
        track = track.key(at += BREATH, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT);
        return track.key(at + BREATH, ModelFx.pose().frame(STANDS), ModelFx.Ease.IN_OUT);
    }

    /** Cloth: sways, or is blown back and flutters. */
    private static ModelFx cloth(ModelFx track, float from, boolean blown) {
        track = track.key(0, ModelFx.pose().frame(from));
        int at = 0;
        float[] round = blown ? new float[]{BLOWN, 4, 5, 4} : new float[]{0, 1, 2, 1};
        int step = blown ? FLUTTER : SWAY, goes = blown == from >= BLOWN - 0.5f ? 4 : 9;                     // from one into the other takes a little longer
        track = track.key(at += goes, ModelFx.pose().frame(round[0]), ModelFx.Ease.OUT);
        for (int i = 1; i <= (blown ? 12 : 4); i++) track = track.key(at += step, ModelFx.pose().frame(round[i % 4]), blown ? ModelFx.Ease.LINEAR : ModelFx.Ease.IN_OUT);
        return track;
    }

    /** The arms under the robe: one round after another, on from where the clock is. */
    private static ModelFx round(ModelFx track, long now, int length) {
        double step = LIMBS_ROUND / (double) LIMBS_KEYS, at = now % LIMBS_ROUND;
        track = track.key(0, ModelFx.pose().frame((float) (at / step)));
        for (int i = (int) (at / step) + 1; i * step - at < length + step; i++) {
            int t = (int) Math.round(i * step - at);
            track = track.key(t, ModelFx.pose().frame(i % LIMBS_KEYS == 0 ? LIMBS_KEYS : i % LIMBS_KEYS));
            if (i % LIMBS_KEYS == 0) track = track.key(t, ModelFx.pose().frame(0));
        }
        return track;
    }

    /** Wings: folded on the ground, slow strokes while it hangs in the air, quick ones on its way. */
    private static ModelFx beats(ModelFx track, float from, boolean flies, boolean fast, int length) {
        track = track.key(0, ModelFx.pose().frame(from));
        if (!flies) return track.key(9, ModelFx.pose().frame(0), ModelFx.Ease.OUT).key(length, ModelFx.pose().frame(0.12f), ModelFx.Ease.IN_OUT);
        float[] stroke = {1, 2, 3, 2};
        int step = fast ? 4 : 6, at = 0;
        for (int i = 0; at < length; i++) track = track.key(at += step, ModelFx.pose().frame(stroke[i % 4]), i % 2 == 1 ? ModelFx.Ease.IN : ModelFx.Ease.OUT);
        return track;
    }

    private static ModelFx opensWings(ModelFx track) {
        return track.key(0, ModelFx.pose().frame(0)).key(13, ModelFx.pose().frame(0)).key(19, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK).key(27, ModelFx.pose().frame(2)).key(33, ModelFx.pose().frame(3), ModelFx.Ease.OUT).key(48, ModelFx.pose().frame(0), ModelFx.Ease.IN_OUT);
    }

    /** Each foot of stone as it comes down. */
    private static void footfalls(Worn worn, int pieces) {
        int half = Math.max(4, worn.length / 2);
        for (int side = 0; side < 2; side++) {
            float right = side == 0 ? 0.2f : -0.2f;
            Later.run(worn.sl, half * (side + 1) - 1, () -> {
                if (WORN.get(worn.who.getUUID()) != worn || worn.pieces > pieces + 1 || !worn.moves) return;
                Vec3 look = Vec3.directionFromRotation(0, worn.who.yBodyRot), foot = worn.who.position().add(look.scale(0.3)).add(-look.z * right, 0.06, look.x * right);
                ParticleShapes.burst(worn.sl, CHIP.size(0.045f), foot, 2, 0.03, 0.08);
                play(worn.sl, foot, "question_stone", 0.16f, 1.5f);
            });
        }
    }

    // =========================
    // How each one comes
    // =========================

    /** Things fly out of a body, or in from all round, turning over and over. Lies about on a circle this many blocks wide. */
    private static void thrown(ServerLevel sl, LivingEntity who, ModelFx thing, int count, float size, float far, int ticks, boolean out) {
        float turn = sl.getRandom().nextFloat() * 360;
        double middle = who.getBbHeight() * 0.55;
        for (int i = 0; i < count; i++) {
            float high = (i % 3 - 1) * 0.55f, reach = far * (0.75f + 0.5f * sl.getRandom().nextFloat()), tumble = i % 2 == 0 ? 260 : -310;
            ModelFx one = thing.scale(size * (0.7f + 0.6f * sl.getRandom().nextFloat())).lifetime(ticks).fade(out ? 0 : 3, out ? 6 : 0).delay(out ? 0 : i % 4);
            if (out) one = one.during(0, 0, ModelFx.pose().up(high).forward(0.2f)).during(0, ticks, ModelFx.pose().forward(reach), ModelFx.Ease.OUT).during(0, ticks, ModelFx.pose().pitch(tumble).roll(tumble * 0.4f))
                    .during(0, ticks / 3, ModelFx.pose().up(high + 0.5f), ModelFx.Ease.OUT).during(ticks / 3, ticks, ModelFx.pose().up((float) -middle + 0.1f), ModelFx.Ease.IN);
            else one = one.during(0, 0, ModelFx.pose().up(high - 0.6f).forward(reach).yaw(-150).pitch(tumble)).during(0, ticks, ModelFx.pose().up(high * 0.8f).forward(0.15f).pitch(0), ModelFx.Ease.IN).during(0, ticks, ModelFx.pose().yaw(0).scale(0.6f), ModelFx.Ease.OUT);
            ParticleShapes.modelOn(sl, one.unseenByWearer().shownWhileHidden(), who, new Vec3(0, middle, 0), turn + i * 360f / count, 0, 0);
        }
    }

    /** 4: broken marble flies at them from every side and closes; the cracks light up. */
    private static void turnsToStone(ServerLevel sl, LivingEntity who) {
        Vec3 feet = who.position();
        thrown(sl, who, CHUNK, 10, 0.55f, 2.6f, 9, false);
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(225, RED_SCRIPT)), feet, 2.4, 26, 4);
        Later.run(sl, 10, () -> {
            Vec3 at = who.position();
            flatRing(sl, RING_SHOCK_FLAT.color(tint(230, LILAC)), at, 3.4, 14, 0);
            ParticleShapes.burst(sl, CHIP, at.add(0, 1.1, 0), 18, 0.1, 0.32);
            showOn(sl, who, RING_SOUND.color(tint(220, VOICE)).scale(2.6f).lifetime(12).fade(0, 8).key(0, ModelFx.pose().scale(0.2f)).key(12, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), new Vec3(0, 1.2, 0));
            ParticleShapes.burst(sl, GLYPHS.color(VOICE), brow(who), 7, 0.03, 0.12);
        });
    }

    /** 3: letters whirl together until somebody stands in them; the wings snap open. */
    private static void lettersComeTogether(ServerLevel sl, LivingEntity who) {
        thrown(sl, who, LETTER_ONE, 14, 0.8f, 3.4f, 14, false);
        scriptRing(sl, who.position(), 2.2, 0.36f, tint(225, VOICE), 26, 0);
        Later.run(sl, 17, () -> {
            Vec3 at = who.position().add(0, 1.2, 0);
            ParticleShapes.burst(sl, LETTER, at, 16, 0.1, 0.34);
            flatRing(sl, RING_SOUND_FLAT.color(tint(220, VOICE)), who.position(), 3.6, 16, 0);
            play(sl, at, "letter_opens", 0.8f, 0.8f);
        });
    }

    /** 2: the ground goes dark and deep, and an empty robe climbs out of it. */
    private static void climbsOutOfTheDark(ServerLevel sl, LivingEntity who) {
        Vec3 feet = Spells.groundAt(who, sl, who.position());
        ParticleShapes.model(sl, VOID_POOL.scale(2f).lifetime(44).fade(2, 14).spin(-3).key(0, ModelFx.pose().scale(0.1f)).key(9, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(44, ModelFx.pose().scale(0.8f)), feet.add(0, 0.04, 0), 0, 0, 0);
        flatRing(sl, RING_VOID_FLAT.color(tint(235, VIOLET)), feet, 3.4, 34, 0);
        for (int i = 0; i < 5; i++) {
            Vec3 way = Vec3.directionFromRotation(-62, i * 72 + 20);
            ParticleShapes.modelAlong(sl, STRETCHES.scale(0.8f, 0.62f, 0.8f).delay(i * 2).lifetime(26).fade(0, 4).key(0, ModelFx.pose().up(-1.8f).frame(0)).key(9, ModelFx.pose().up(0).frame(1.5f), ModelFx.Ease.OUT).key(17, ModelFx.pose().frame(3)).key(26, ModelFx.pose().up(-1.9f).frame(4), ModelFx.Ease.IN),
                    feet.add(way.multiply(0.8, 0, 0.8)), way);
        }
        Later.times(sl, 4, 5, 4, i -> ParticleShapes.burst(sl, VOID_DROP.gravity(-0.02f), who.position().add(0, 0.5, 0), 5, 0.04, 0.14));
    }

    /** 1: they come apart into ripples, from the head down, and there is nobody. */
    private static void becomesSound(ServerLevel sl, LivingEntity who) {
        Vec3 feet = who.position();
        double h = who.getBbHeight();
        for (int i = 0; i < 5; i++) {
            double up = h * (0.95 - 0.21 * i);
            ParticleShapes.model(sl, RING_SOUND_FLAT.color(tint(230 - i * 20, i % 2 == 0 ? VOICE : LILAC)).delay(i * 3).lifetime(20).fade(1, 13).scale(3.4f + i * 0.5f)
                    .key(0, ModelFx.pose().scale(0.14f)).key(20, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, up, 0), i * 50, 0, 0);
            Later.run(sl, i * 3, () -> ParticleShapes.ring(sl, GLYPHS.color(LILAC).size(0.09f), feet.add(0, up, 0), 0.3, 5, 0.06));
        }
        Later.run(sl, 15, () -> fronts(sl, feet, 10, tint(120, LILAC), 26, 5, 0.4f));
    }

    /** 0: the seven gates and the robe grow out of one white point; a Formless Door opens in the hood, and it is heard far away. */
    private static void isEverlasting(ServerLevel sl, LivingEntity who) {
        Vec3 feet = who.position();
        sun(sl, feet.add(0, 2, 0), 1.5f, 16);
        scriptRing(sl, feet, 4.4, 0.7f, tint(235, VOICE), 60, 2);
        scriptRing(sl, feet, 6.4, 0.5f, tint(215, LILAC), 60, 8);
        fronts(sl, feet, 26, tint(235, VOICE), 40, 9, 1f);
        Later.times(sl, 4, 5, 7, i -> {                                                          // one after another, each in the light of its gate
            Heaven heaven = Heaven.all().get(i);
            double a = i * Math.TAU / 7;
            Vec3 foot = feet.add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
            ParticleShapes.slashBetween(sl, LINE_THUNDER.color(tint(230, glowOf(heaven))).width(0.7f).lifetime(12).sweep(3), foot.add(0, 9, 0), foot);
            ParticleShapes.burst(sl, sparkOf(heaven).size(0.14f), foot.add(0, 0.4, 0), 5, 0.05, 0.25);
        });
        Later.run(sl, COMES[0], () -> {
            flatRing(sl, RING_SHOCK_FLAT.color(tint(240, 0xFFFFFF)), who.position(), 7, 16, 0);
            ParticleShapes.burst(sl, sparkOf(Heaven.FORMLESS).size(0.16f), who.position().add(0, 3.2, 0), 22, 0.1, 0.42);
        });
    }

    // =========================
    // What it does to others
    // =========================

    /** Its voice sinks into an enemy: a thin line of its writing, and a ripple where it goes in. */
    static void reaches(ServerLevel sl, LivingEntity who, LivingEntity enemy, int shape) {
        long now = sl.getGameTime();
        Vec3 from = who.position().add(0, who.getBbHeight() * (shape == Everlasting.PHILOSOPHER ? 0.62 : 0.85), 0), to = head(enemy);
        int rgb = switch (shape) {
            case Everlasting.PHILOSOPHER -> RED_SCRIPT;
            case Everlasting.ATTENDANT -> 0x7A5CD6;
            case Everlasting.EVERLASTING, Everlasting.MESSENGER -> VOICE;
            default -> LILAC;
        };
        double far = from.distanceTo(to);
        if (shape != Everlasting.VOICE) written(sl, LINE_WORDS, from, to, (float) Mth.clamp(far / 40, 0.2, 0.55), tint(shape == Everlasting.EVERLASTING ? 210 : 165, rgb), Math.max(1.6, far / 9), 5);
        ParticleShapes.spawn(sl, RIPPLE.color(tint(200, rgb)).endColor(tint(0, rgb)).endSize(0.34f), enemy instanceof Player ? brow(enemy) : to);
        Worn worn = WORN.get(who.getUUID());
        if (worn != null && worn.spoke == now) return;                                           // one voice, however many hear it
        if (worn != null) worn.spoke = now;
        play(sl, shape == Everlasting.VOICE ? enemy.position() : from, "form_voice", shape == Everlasting.EVERLASTING ? 0.8f : 0.35f, 1f);
    }

    /** 2: a tentacle shoots out from under the robe, another breaks out of the ground and winds round the enemy. */
    static void seizes(ServerLevel sl, LivingEntity who, LivingEntity enemy, int ticks) {
        float tall = Mth.clamp(enemy.getBbHeight() / 1.8f, 0.4f, 4f), broad = Mth.clamp(enemy.getBbWidth() / 0.6f, 0.6f, 4f);
        int stays = Math.max(14, ticks + 6);
        ParticleShapes.modelOn(sl, HOLDS.scale(broad, tall, broad).unseenByWearer().lifetime(stays).fade(0, 3).key(0, ModelFx.pose().frame(0)).key(6, ModelFx.pose().frame(3), ModelFx.Ease.OUT_BACK).key(stays - 7, ModelFx.pose().frame(2.8f), ModelFx.Ease.IN_OUT).key(stays, ModelFx.pose().frame(0), ModelFx.Ease.IN),
                enemy, Vec3.ZERO, sl.getRandom().nextFloat() * 360, 0, 0);
        Later.repeat(sl, 3, stays - 2, t -> stretches(sl, who, enemy, t, stays));
        flatRing(sl, RING_VOID_FLAT.color(tint(210, VIOLET)), enemy.position(), 1.5 * wide(enemy), stays, 0);
        ParticleShapes.burst(sl, VOID_DROP, chest(enemy), 7, 0.05, 0.2);
        play(sl, enemy.position(), "tentacle", 1f, 1f);
    }

    /** The arm between them, drawn anew every 3 ticks because both may move: out at once, back at the end. */
    private static boolean stretches(ServerLevel sl, LivingEntity who, LivingEntity enemy, int t, int stays) {
        if (who.level() != sl || enemy.level() != sl || !who.isAlive()) return false;
        Vec3 from = who.position().add(0, 0.55, 0), way = enemy.position().add(0, enemy.getBbHeight() * 0.4, 0).subtract(from);
        double far = way.length();
        if (far < 1 || far > 24) return true;
        float now = Math.min(1f, Math.min((t + 2) / 5f, (stays - t) / 6f));
        if (now <= 0.05f) return false;
        float wave = t % 24 / 6f;
        ParticleShapes.modelAlong(sl, STRETCHES.scale(0.75f, (float) far * now / 3f, 0.75f).lifetime(4).fade(0, 0).key(0, ModelFx.pose().frame(wave)).key(4, ModelFx.pose().frame(Math.min(4, wave + 0.66f))), from, way);
        return true;
    }

    /** 1: the shadow of a ripple on the ground under it, and very rarely one in the air. No light, no words. */
    static void whispers(ServerLevel sl, LivingEntity who) {
        Vec3 ground = Spells.groundAt(who, sl, who.position());
        for (int i = 0; i < 2; i++) flatRing(sl, RING_THIN_FLAT.color(tint(95 - i * 30, INDIGO)), ground, 1.5 + i * 0.8, 36, i * 9);
        if (sl.getRandom().nextInt(3) != 0) return;
        showOn(sl, who, RING_THIN.color(tint(70, INDIGO)).shownWhileHidden().scale(1.8f).lifetime(30).fade(6, 20).key(0, ModelFx.pose().scale(0.2f)).key(30, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), new Vec3(0, who.getBbHeight() * 0.7, 0));
        play(sl, who.position(), "form_voice", 0.15f, 0.7f);
    }
}
