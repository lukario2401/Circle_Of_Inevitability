package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxHeads.ROUND;

/**
 * The five Mythical Forms (TailDevourerFxHigher.form...), worn in place of the wearer's own body. Models: tools/model_gen/tail_devourer,
 * beasts.py and forms.py. The shape is the Sequence it belongs to:
 *
 *   4  Sea Monster             a shark-skinned serpent 14 blocks long, a third of it mouth. Its body follows its head piece by piece
 *   3  Hydra                   coils ten blocks wide and nine necks up to 14 blocks tall (TailDevourerFxHeads)
 *   2  Angel of Devouring      a whirl of darkness full of white teeth that looks where its wearer looks, eight heads round it like a crown
 *   1  Chaos Gastric Juices    a shape of liquid in every colour at once; mouths open in it wherever it likes
 *   0  Tail Devourer           a dragon eleven blocks across that bites its own tail, turning round a face that is all mouth
 *
 * How it stays: what is worn is sent for STEADY ticks at a time, under two tags in turn, always going on from where the clock is, so that
 * whoever comes later sees it too. The Sea Monster's body is made of free models that are moved every tick. Out of their own eyes the
 * wearer sees only what is not in their way: necks far above, tendrils, coils and the pool at their feet, a smaller ring.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxForms {

    private TailDevourerFxForms() {}

    // =========================
    // The models
    // =========================
    private static final ModelFx SEA_HEAD = solid("higher/sea_head").frames(4).smooth(), SEA_EYES = lying("higher/sea_eyes").frames(4).smooth(), SEA_SEGMENT = solid("higher/sea_segment"), SEA_FIN = solid("higher/sea_segment_fin"),
            SEA_TAIL = solid("higher/sea_tail").frames(3).smooth();
    private static final ModelFx HYDRA_BODY = solid("higher/hydra_body").frames(5).smooth(), HYDRA_GLOW = lying("higher/hydra_body_glow").frames(5).smooth();
    private static final ModelFx ANGEL_MAW = solid("higher/angel_maw").seeThrough().frames(3).smooth(), SHELL_A = solid("higher/angel_shell_a").seeThrough(), SHELL_B = solid("higher/angel_shell_b").seeThrough(), ARMS = solid("higher/angel_whirl").seeThrough(),
            TENDRIL = solid("higher/angel_tendril").seeThrough().frames(5).smooth(), CROWN_NECK = solid("higher/angel_neck").frames(5).smooth();
    private static final ModelFx JUICE = lying("higher/juice_body").frames(5).smooth(), JUICE_MOUTHS = solid("higher/juice_mouths").seeThrough().frames(5).smooth(), JUICE_POOL = lying("higher/juice_pool");
    private static final ModelFx RING_BODY = solid("higher/ring_body"), RING_GLOW = lying("higher/ring_glow"), RING_HEAD = solid("higher/ring_head").frames(3).smooth(), RING_EYES = lying("higher/ring_eyes").frames(3).smooth(),
            RING_FACE = solid("higher/ring_face").frames(4).smooth(), RING_HORNS = solid("higher/ring_horns"), RING_SHROUD = solid("higher/ring_shroud").seeThrough().frames(5).smooth();
    static final ModelFx CROWN = solid("higher/crown").seeThrough().frames(3).smooth(), GULLET = solid("higher/gullet").seeThrough();

    // =========================
    // Numbers
    // =========================
    /** What is worn is sent anew this often (ticks), and overlaps so long. Without a beat for FORGOTTEN ticks it is over. */
    private static final int STEADY = 100, OVERLAP = 8, FORGOTTEN = 12, HIDES = 30;
    /** How long each shape takes to come, by Sequence. */
    private static final int[] COMES = {40, 26, 24, 34, 16};

    // --- 4: from the middle of the head, in blocks
    /** Its neck is this far behind the wearer and this high; so the skull is round them, not before them. */
    private static final double SEA_BACK = 1.9, SEA_UP = 1.15;
    private static final float SEA_SIZE = 1f;
    /** The thickness of each piece of its body from the neck on, how far apart they are, and which ones have fins. */
    private static final float[] SEA_BODY = {1.12f, 1.1f, 1.04f, 0.97f, 0.88f, 0.78f, 0.67f, 0.55f};
    private static final double SEA_GAP = 1.04, SEA_FIRST = 0.55;
    /** How far a piece may bend from the one before it (cosine), how it winds, how fast. */
    private static final double SEA_BEND = 0.80, SEA_WINDS = 0.38, SEA_WAVE = 0.75, SEA_PACE = 0.17;
    /** Every tick it straightens out a little, and levels out a little. */
    private static final double SEA_STIFF = 0.035, SEA_LEVEL = 0.97;
    private static final int SEA_LIVES = 220, GAPES_EVERY = 90;
    private static final double SEES_PREY = 3.4;
    private static final int SEA_LIGHT = 0xFFFF9A40;

    // --- 2
    private static final double ANGEL_UP = 2.8;
    private static final float ANGEL_SIZE = 0.92f, MAW_TURNS = 1.8f, SHELL_TURNS = 1.2f, SHELL_IN_TURNS = 2.4f;
    /** The crown: where the necks stand on the rim, how far apart (degrees), how large. */
    private static final float CROWN_FROM = 1.72f, CROWN_BACK = 0.42f, CROWN_STEP = 28, CROWN_SIZE = 0.6f, CROWN_HEADS = 0.9f;
    private static final int TENDRILS = 8;

    // --- 0
    private static final double RING_UP = 3.2, FACE_UP = 4.3, SHROUD_UP = 3.35, OWN_RING_UP = 0.05;
    private static final float RING_TILT = 24, RING_TURNS = 1.2f, FACE_SIZE = 1.6f, SHROUD_SIZE = 1.32f, OWN_RING = 0.7f;
    /** The bite of the ring: the teeth meet at this tick. */
    private static final int SHUTS = 10;
    private static final int GOLD = 0xFFFFC060;

    private static final String TAG = "td_form_";

    // =========================
    // Who wears what
    // =========================
    private static final class Worn {
        final LivingEntity who;
        final ServerLevel sl;
        final int shape;
        final long begun;
        long asked, drawn = Long.MIN_VALUE / 2;
        int pieces;
        // the Sea Monster's body: its places, the tag they have now, and the way its neck goes
        final Vec3[] body = new Vec3[SEA_BODY.length + 1];
        long gapes, laid = Long.MIN_VALUE / 2;
        int skins;
        double wave;
        /** Sequence 0: when the ring last closed. */
        long closed = Long.MIN_VALUE / 2;
        Vec3 was;

        Worn(LivingEntity who, ServerLevel sl, int shape) {
            this.who = who;
            this.sl = sl;
            this.shape = shape;
            this.begun = sl.getGameTime();
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    @SubscribeEvent
    public static void onTailDevourerFxFormsServerStops(ServerStoppingEvent event) {
        WORN.clear();
    }

    /** The shape whose looks it wears now, -1: none. */
    static int shapeOf(LivingEntity who) {
        Worn worn = WORN.get(who.getUUID());
        return worn == null ? -1 : worn.shape;
    }

    static void begins(LivingEntity who, ServerLevel sl, int shape) {
        if (WORN.containsKey(who.getUUID())) over(WORN.get(who.getUUID()), false);
        TailDevourerFxHeads.ends(who, sl);
        Worn worn = new Worn(who, sl, shape);
        worn.asked = sl.getGameTime();
        WORN.put(who.getUUID(), worn);
        Vec3 ground = Spells.groundAt(who, sl, who.position().add(0, 0.5, 0));
        switch (shape) {
            case TailDevourer.SEA_MONSTER -> breaksTheSurface(who, sl, ground);
            case TailDevourer.HYDRA -> risesOutOfTheEarth(who, sl, ground);
            case TailDevourer.ANGEL -> everythingFallsIn(who, sl);
            case TailDevourer.JUICES -> dissolves(who, sl, ground);
            default -> closesTheRing(who, sl, ground);
        }
    }

    /** Every tick it is worn. Someone who loads in, or a server that forgot, begins it again without the flourish. */
    static void beats(LivingEntity who, ServerLevel sl, int shape) {
        Worn worn = WORN.get(who.getUUID());
        if (worn == null || worn.shape != shape || worn.sl != sl) {
            worn = new Worn(who, sl, shape);
            WORN.put(who.getUUID(), worn);
        }
        long now = worn.asked = sl.getGameTime();
        if (now % 10 == 0 && !GiantForm.isGiant(who)) HiddenBody.hide(who, HIDES);                 // only a display: the form itself hides them already
        if (now - worn.drawn >= STEADY) steady(worn, now);
        switch (shape) {
            case TailDevourer.SEA_MONSTER -> swims(worn, now);
            case TailDevourer.HYDRA -> hydra(worn, now);
            case TailDevourer.ANGEL -> angel(worn, now);
            case TailDevourer.JUICES -> juices(worn, now);
            default -> glows(worn, now);
        }
    }

    static void ends(LivingEntity who, ServerLevel sl) {
        Worn worn = WORN.get(who.getUUID());
        if (worn != null) over(worn, true);
    }

    private static void over(Worn worn, boolean seen) {
        WORN.remove(worn.who.getUUID());
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        for (int i = 0; i < 2; i++) ParticleShapes.clearModels(sl, who, TAG + i);
        TailDevourerFxHeads.ends(who, sl);
        if (worn.shape == TailDevourer.SEA_MONSTER) for (int i = 0; i < 2; i++) clearBody(worn, i);
        if (!GiantForm.isGiant(who)) HiddenBody.show(who);
        if (!seen) return;
        Vec3 feet = who.position(), middle = feet.add(0, 1.6, 0);
        leaves(worn);
        switch (worn.shape) {
            case TailDevourer.SEA_MONSTER -> {
                for (Vec3 at : worn.body) if (at != null) ParticleShapes.burst(sl, tinted(DROP, 240, 0x4A6078).size(0.12f), at, 5, 0.05, 0.16);
            }
            case TailDevourer.JUICES -> sheen(sl, feet, 3.4, 22, 0);
            case TailDevourer.HYDRA -> {
                for (int i = 0; i < 10; i++) ParticleShapes.spawn(sl, tinted(PUFF, 200, DUST).size(0.5f).endSize(1.3f), feet.add(SpellFx.jitter(3.4).multiply(1, 0, 1)).add(0, 0.4, 0), new Vec3(0, 0.03, 0));
            }
            default -> {
                leak(sl, middle, 1.2, 16);
                swirl(sl, middle, 2.2, WINE, 200);
            }
        }
        ring(sl, ROUND_STEAM.color(tint(180, WINE)).width(0.6f).lifetime(16), feet, 2.4);
    }

    // =========================
    // Sending it
    // =========================

    /** What one part does when the shape comes (or goes: t runs back), on top of its own keys. */
    private static ModelFx comes(Worn worn, ModelFx model, long now, boolean goes) {
        int ticks = COMES[worn.shape], since = (int) (now - worn.begun);
        if (goes) return model.during(0, 12, ModelFx.pose().scale(0.05f), ModelFx.Ease.IN);
        if (since >= ticks) return model;
        return model.during(0, 0, ModelFx.pose().scale(0.05f)).during(0, ticks - since, ModelFx.pose().scale(1f), worn.shape == TailDevourer.TAIL_DEVOURER ? ModelFx.Ease.OUT : ModelFx.Ease.OUT_BACK);
    }

    private static final int WORN_BY_OTHERS = 0, SEEN_BY_ALL = 1, OWN_VIEW = 2;

    /** For whom: others, everyone, or only the wearer in first person. */
    private static ModelFx dressed(ModelFx model, String tag, int length, int seen) {
        ModelFx shown = model.tag(tag).shownWhileHidden().lifetime(length).fade(0, tag.isEmpty() ? 4 : 0);
        return seen == WORN_BY_OTHERS ? shown.unseenByWearer() : seen == SEEN_BY_ALL ? shown.seenByWearer() : shown.firstPersonOnly();
    }

    /** One piece of STEADY ticks of all that is worn; the one before it goes when this one stands in its place. */
    private static void steady(Worn worn, long now) {
        boolean first = worn.pieces == 0;
        worn.drawn = now;
        String tag = TAG + ++worn.pieces % 2, old = TAG + (worn.pieces + 1) % 2;
        wears(worn, now, tag, STEADY + OVERLAP, false);
        if (!first) Later.run(worn.sl, 2, () -> {
            if (WORN.get(worn.who.getUUID()) == worn && worn.drawn == now) ParticleShapes.clearModels(worn.sl, worn.who, old);
        });
    }

    /** It ends: the same once more, shrinking into nothing. */
    private static void leaves(Worn worn) {
        wears(worn, worn.sl.getGameTime(), "", 13, true);
    }

    private static void wears(Worn worn, long now, String tag, int length, boolean goes) {
        switch (worn.shape) {
            case TailDevourer.SEA_MONSTER -> seaHead(worn, now, tag, length, goes, false);
            case TailDevourer.HYDRA -> hydraWears(worn, now, tag, length, goes);
            case TailDevourer.ANGEL -> angelWears(worn, now, tag, length, goes);
            case TailDevourer.JUICES -> juicesWears(worn, now, tag, length, goes);
            default -> ringWears(worn, now, tag, length, goes);
        }
    }

    private static TailDevourerFxHeads.Track track(long now, int length) {
        return new TailDevourerFxHeads.Track(now, length, false);
    }

    /** A steady turn round the front axis that goes on from the clock. */
    private static ModelFx rolls(ModelFx model, long now, float turns, int length) {
        float from = (float) (now % 3600 * (double) turns % 360);
        return model.during(0, 0, ModelFx.pose().roll(from)).during(0, length, ModelFx.pose().roll(from + turns * length));
    }

    /** The same round its own up axis. */
    private static ModelFx turns(ModelFx model, long now, float turns) {
        return model.spin(turns).during(0, 0, ModelFx.pose().spin((float) (now % 3600 * (double) turns % 360)));
    }

    // =========================
    // 4: the Sea Monster
    // =========================

    /** The head looks where they look; its middle is round their own. */
    private static void seaHead(Worn worn, long now, String tag, int length, boolean goes, boolean gapes) {
        LivingEntity who = worn.who;
        ModelFx.Pose rest = ModelFx.pose().forward((float) -SEA_BACK);
        double above = SEA_UP - who.getBbHeight();
        for (ModelFx part : List.of(SEA_HEAD, SEA_EYES.color(SEA_LIGHT))) {
            ModelFx model = comes(worn, part, now, goes).during(0, 0, rest);
            model = gapes ? model.during(0, 0, ModelFx.pose().frame(1)).during(0, 4, ModelFx.pose().frame(3), ModelFx.Ease.OUT).during(4, 7, ModelFx.pose().frame(0), ModelFx.Ease.IN).during(7, 11, ModelFx.pose().frame(0.5f)).during(11, 13, ModelFx.pose().frame(0)).during(13, 30, ModelFx.pose().frame(1), ModelFx.Ease.IN_OUT)
                    : model;
            model = breathing(model, now, gapes ? 30 : 0, length);
            ParticleShapes.modelOnHead(worn.sl, dressed(model.scale(SEA_SIZE), tag, length, WORN_BY_OTHERS), who, above, 0, 0, 0);
        }
    }

    /** The mouth never quite shuts; now and then it opens all the way by itself. */
    private static ModelFx breathing(ModelFx model, long now, int from, int length) {
        if (from == 0) model = model.during(0, 0, ModelFx.pose().frame(1));
        int before = from;
        for (int t = from + 1; t <= length; t++) {
            int phase = (int) ((now + t) % GAPES_EVERY);
            float open = switch (phase) {
                case 0 -> 1f;
                case 22 -> 0.55f;
                case 44 -> 1.15f;
                case 62 -> 0.6f;
                case 70 -> 2.6f;
                case 80 -> 2.5f;
                case 84 -> 0f;
                default -> -1;
            };
            if (open < 0) continue;
            model = model.during(before, t, ModelFx.pose().frame(open), ModelFx.Ease.IN_OUT);
            before = t;
        }
        return model;
    }

    private static String bodyTag(Worn worn, int skin, int piece) {
        return "td_sea_" + worn.who.getUUID() + "_" + skin % 2 + "_" + piece;
    }

    private static void clearBody(Worn worn, int skin) {
        for (int i = 0; i <= SEA_BODY.length; i++) ParticleShapes.clearModels(worn.sl, worn.who.position(), bodyTag(worn, skin, i));
    }

    private static ModelFx bodyPiece(int piece) {
        return piece == SEA_BODY.length ? SEA_TAIL.scale(0.5f) : (piece == 1 || piece == 4 ? SEA_FIN : SEA_SEGMENT).scale(SEA_BODY[piece]);
    }

    /** Every piece follows the one before it, as a rope follows a hand, and the whole of it winds from side to side. */
    private static void swims(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        Vec3 look = who.getLookAngle(), eyes = who.position().add(0, SEA_UP, 0), neck = eyes.subtract(look.scale(SEA_BACK + SEA_FIRST));
        boolean fresh = worn.body[0] == null || worn.body[0].distanceToSqr(neck) > 64, anew = now - worn.laid >= SEA_LIVES - 12;
        Vec3 before = eyes, way = look.scale(-1);
        worn.wave += SEA_PACE * (0.6 + Math.min(1.4, worn.was == null ? 0 : who.position().distanceTo(worn.was) * 3));     // the faster it goes, the harder it swims
        worn.was = who.position();
        Vec3[] shown = new Vec3[worn.body.length];
        for (int i = 0; i < worn.body.length; i++) {
            double gap = i == 0 ? SEA_BACK + SEA_FIRST : SEA_GAP * (i == SEA_BODY.length ? SEA_BODY[i - 1] * 0.62 : (SEA_BODY[i] + SEA_BODY[i - 1]) / 2);
            Vec3 pulled = fresh || i == 0 ? way : worn.body[i].subtract(before);
            pulled = pulled.lengthSqr() < 1.0E-4 ? way : pulled.normalize().add(way.scale(SEA_STIFF)).multiply(1, SEA_LEVEL, 1).normalize();
            if (pulled.dot(way) < SEA_BEND) pulled = way.scale(0.62).add(pulled.scale(0.5)).normalize();
            worn.body[i] = before.add(pulled.scale(gap));
            Vec3 side = way.cross(Spells.UP).lengthSqr() < 0.01 ? Spells.rightOf(who) : way.cross(Spells.UP).normalize();
            double k = (double) i / SEA_BODY.length, turn = worn.wave - i * SEA_WAVE;
            shown[i] = worn.body[i].add(side.scale(SEA_WINDS * Math.sin(turn) * k)).add(0, 0.16 * Math.sin(turn * 0.6 + 1) * k, 0);
            before = worn.body[i];
            way = pulled;
        }
        if (anew) {
            worn.skins++;
            worn.laid = now;
        }
        Vec3 front = eyes.subtract(look.scale(SEA_BACK - 0.4));
        for (int i = 0; i < shown.length; i++) {
            Vec3 heads = front.subtract(shown[i]);
            String tag = bodyTag(worn, worn.skins, i);
            if (anew) {
                ModelFx piece = bodyPiece(i).tag(tag).lifetime(SEA_LIVES).fade(0, 0).shownWhileHidden();
                if (now - worn.begun < 20) piece = piece.delay(i).key(0, ModelFx.pose().scale(0.1f)).key(7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
                if (i == SEA_BODY.length) for (int t = 0, f = 0; t < SEA_LIVES; t += 7, f++) piece = piece.during(Math.max(0, t - 7), t, ModelFx.pose().frame(f % 4 == 3 ? 1 : f % 4), ModelFx.Ease.IN_OUT);
                ParticleShapes.modelFacing(sl, piece, shown[i], heads);
                String old = bodyTag(worn, worn.skins + 1, i);
                ParticleShapes.moveModelFacing(sl, old, shown[i], heads);
                Later.run(sl, 2, () -> ParticleShapes.clearModels(sl, worn.who.position(), old));
            } else ParticleShapes.moveModelFacing(sl, tag, shown[i], heads);
            front = shown[i];
        }
        if (now >= worn.gapes && now % 4 == 0 && worn.drawn < now && preyBefore(worn)) {              // it snaps at whatever is near its teeth
            worn.gapes = now + 16;
            worn.drawn = now;
            String tag = TAG + ++worn.pieces % 2, old = TAG + (worn.pieces + 1) % 2;
            seaHead(worn, now, tag, STEADY + OVERLAP, false, true);
            Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, who, old));
        }
        if (now % 9 == 0) ParticleShapes.spawn(sl, tinted(DROP, 220, 0x4A6078).size(0.1f), shown[(int) (now / 9 % 6)].add(SpellFx.jitter(0.5)), new Vec3(0, -0.02, 0));
    }

    /** The head alone, for the Devouring Breach: sent with its front up. It comes up, shuts after 8 ticks, and sinks back. k 1: as large as the form. */
    static ModelFx seaHeadRises(float k) {
        return rises(SEA_HEAD, k);
    }

    static ModelFx seaEyesRise(float k) {
        return rises(SEA_EYES.color(SEA_LIGHT), k);
    }

    private static ModelFx rises(ModelFx part, float k) {
        return part.scale(1.25f * k).lifetime(26).fade(0, 0).key(0, ModelFx.pose().forward(-6.8f * k).frame(2)).key(5, ModelFx.pose().forward(-1.2f * k).frame(3).roll(14), ModelFx.Ease.OUT).key(8, ModelFx.pose().forward(-0.4f * k).frame(0).roll(20), ModelFx.Ease.IN)
                .key(10, ModelFx.pose().frame(0.4f)).key(12, ModelFx.pose().forward(-0.5f * k).frame(0)).key(26, ModelFx.pose().forward(-7.6f * k).roll(60), ModelFx.Ease.IN);
    }

    private static boolean preyBefore(Worn worn) {
        Vec3 mouth = worn.who.getEyePosition().add(worn.who.getLookAngle().scale(1.8));
        return !worn.sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(mouth, mouth).inflate(SEES_PREY / 2), one -> one != worn.who && one.isAlive() && !one.isSpectator()).isEmpty();
    }

    /** The ground opens like water, and something far too large comes up through it. */
    private static void breaksTheSurface(LivingEntity who, ServerLevel sl, Vec3 ground) {
        int earth = TailDevourerFxHigher.groundColour(sl, ground);
        thrownUp(sl, ground, 1.05f, earth, 0, 22);
        dark(sl, ground, 2.6, 24, 0);
        for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(220 - 50 * i, 0x8FB4C8)).width(0.7f).lifetime(16).delay(i * 4), ground, 3 + 2 * i);
        teethRing(sl, ground, 3.6, 0.9f, 26, 2);
        inView(who, mouthAround(26, 3.2f, 1.2f));
    }

    /** Ground or water thrown up in a crown; k 1 = five blocks wide, four tall. */
    static void thrownUp(ServerLevel sl, Vec3 ground, float k, int rgb, int delay, int ticks) {
        thrownUp(sl, ground, k, rgb, delay, ticks, null);
    }

    /** The same, unseen by the one it is thrown up around. */
    private static void thrownUp(ServerLevel sl, Vec3 ground, float k, int rgb, int delay, int ticks, LivingEntity round) {
        float turn = sl.getRandom().nextFloat() * 360;
        ModelFx crown = CROWN.color(tint(255, rgb)).scale(k).delay(delay).lifetime(ticks).fade(0, ticks / 2).key(0, ModelFx.pose().frame(0).scale(0.6f)).key(ticks / 3, ModelFx.pose().frame(2).scale(1f), ModelFx.Ease.OUT)
                .key(ticks, ModelFx.pose().up(-2.2f * k).scale(1.15f), ModelFx.Ease.IN);
        for (ServerPlayer viewer : sl.players()) {                                               // whoever stands in it would see nothing else
            double far = viewer.distanceToSqr(ground);
            if (viewer != round && far > 9 * k * k + 1 && far < 128 * 128) ParticleShapes.modelFor(viewer, crown, ground.add(0, 0.02, 0), turn, 0, 0);
        }
        Later.run(sl, delay + 1, () -> {
            TailDevourerFxHigher.grounds(sl, ground, 1.6 * k, (int) (34 * k), 0.3);
            ParticleShapes.burst(sl, tinted(PUFF, 210, rgb).size(0.4f * k).endSize(1.1f * k), ground.add(0, 0.3, 0), (int) (12 * k) + 3, 0.1, 0.3);
        });
    }

    // =========================
    // 3: the Hydra
    // =========================

    private static void hydraWears(Worn worn, long now, String tag, int length, boolean goes) {
        int since = (int) (now - worn.begun), left = COMES[worn.shape] - since;
        for (ModelFx part : List.of(HYDRA_BODY, TailDevourerFxHeads.glimmers(HYDRA_GLOW.color(0xFFE8A0B0), now, 9, length))) {
            ModelFx model = track(now, length).sways(part);
            if (goes) model = model.during(0, 12, ModelFx.pose().up(-7.5f), ModelFx.Ease.IN);
            else if (left > 0) model = model.during(0, 0, ModelFx.pose().up(-7.5f)).during(0, left, ModelFx.pose().up(0), ModelFx.Ease.OUT);
            ParticleShapes.modelOnTurning(worn.sl, dressed(model, tag, length, WORN_BY_OTHERS), worn.who, Vec3.ZERO, 0, 0, 0);
        }
        // the old mask on its breast, where all the necks begin: it blinks
        ModelFx sign = TAOTIE.scale(1.5f).during(0, 0, ModelFx.pose().frame(2));
        for (int t = (int) (60 - now % 60); t + 9 < length; t += 60) sign = sign.during(t, t + 3, ModelFx.pose().frame(0)).during(t + 5, t + 9, ModelFx.pose().frame(2));
        if (goes || left > 0) sign = goes ? sign.during(0, 12, ModelFx.pose().up(-7.5f)) : sign.during(0, 0, ModelFx.pose().up(-7.5f)).during(0, left, ModelFx.pose().up(0), ModelFx.Ease.OUT);
        ParticleShapes.modelOnTurning(worn.sl, dressed(sign.during(0, 0, ModelFx.pose().forward(1.95f).pitch(12)), tag, length, WORN_BY_OTHERS), worn.who, new Vec3(0, 3.7, 0), 0, 0, 0);
    }

    private static void hydra(Worn worn, long now) {
        TailDevourerFxHeads.shows(worn.who, worn.sl, TailDevourerFxHeads.Row.HYDRA, colours(worn.who));
        if (now % 12 == 0) {
            Vec3 at = worn.who.position().add(Vec3.directionFromRotation(0, worn.sl.getRandom().nextFloat() * 360).scale(4.2)).add(0, 0.2, 0);
            ParticleShapes.burst(worn.sl, tinted(PUFF, 130, DUST).size(0.25f).endSize(0.7f), at, 2, 0.02, 0.06);
        }
    }

    /** The colours of its eyes: of what it has eaten, wine red where that slot is still empty. Fallen: 0. A mere display shows all of them. */
    private static List<Integer> colours(LivingEntity who) {
        List<TailDevourerHydra.Head> heads = TailDevourerHydra.heads(who);
        boolean display = heads.isEmpty() && !TailDevourerForms.isIn(who);
        return IntStream.range(0, TailDevourerFxHeads.OWN).mapToObj(slot -> display ? TailDevourerFxHeads.SHOWN[slot] : slot >= heads.size() ? WINE : heads.get(slot).fallenFor() > 0 ? 0 : heads.get(slot).rgb()).toList();
    }

    /** The earth bulges, breaks into teeth, and coils and necks come up out of it. */
    private static void risesOutOfTheEarth(LivingEntity who, ServerLevel sl, Vec3 ground) {
        int earth = TailDevourerFxHigher.groundColour(sl, ground);
        dark(sl, ground, 5.4, 44, 0);
        teeth(sl, ground, 5.6, 1.7f, 40, 1, "");
        for (int i = 0; i < 4; i++) {
            Vec3 at = ground.add(Vec3.directionFromRotation(0, i * 90 + 30).scale(3.6));
            thrownUp(sl, at, 0.8f, earth, 3 + i * 4, 20, who);
        }
        thrownUp(sl, ground, 1.6f, earth, 8, 26);
        for (int i = 0; i < 4; i++) ring(sl, ROUND_WAVE.color(tint(220 - 40 * i, WINE)).width(0.9f).lifetime(18).delay(8 + i * 5), ground, 5 + 3 * i);
        mask(sl, who, 1.6f, 30, 0);
    }

    // =========================
    // 2: the Angel of Devouring
    // =========================

    private static void angelWears(Worn worn, long now, String tag, int length, boolean goes) {
        LivingEntity who = worn.who;
        double above = ANGEL_UP - who.getBbHeight();
        float k = ANGEL_SIZE;
        onHead(worn, comes(worn, opens(rolls(ANGEL_MAW.scale(k), now, MAW_TURNS, length), now, length), now, goes), tag, length, above);
        onHead(worn, comes(worn, rolls(ARMS.scale(k), now, 2 * MAW_TURNS, length), now, goes), tag, length, above);
        onHead(worn, comes(worn, rolls(SHELL_A.scale(k), now, -SHELL_TURNS, length), now, goes), tag, length, above);
        onHead(worn, comes(worn, rolls(SHELL_B.scale(k), now, SHELL_IN_TURNS, length), now, goes), tag, length, above);
        for (int slot = 0; slot < TailDevourerFxHeads.OWN; slot++) crown(worn, now, tag, length, goes, above, slot);
        for (int i = 0; i < TENDRILS; i++) {
            float around = 360f * i / TENDRILS + 22;
            Vec3 out = Vec3.directionFromRotation(0, around);
            ModelFx arm = track(now + i * 23L, length).sways(TENDRIL.scale(k * (0.85f + 0.12f * (i * 5 % 4))));
            // modelOnTurning counts the offset in the world, so the place is a part of the pose: it turns with the body
            arm = comes(worn, arm, now, goes).during(0, 0, ModelFx.pose().right((float) -out.x * 1.05f).up(0.3f * Mth.abs((float) out.x)).forward((float) out.z * 0.7f - 0.95f).yaw(around));
            ParticleShapes.modelOnTurning(worn.sl, dressed(arm, tag, length, SEEN_BY_ALL), who, new Vec3(0, ANGEL_UP - 1.7, 0), 0, 0, 0);
        }
    }

    private static void onHead(Worn worn, ModelFx model, String tag, int length, double above) {
        ParticleShapes.modelOnHead(worn.sl, dressed(model, tag, length, WORN_BY_OTHERS), worn.who, above, 0, 0, 0);
    }

    /** The teeth lean in and out as it breathes; every few seconds it opens all the way. */
    private static ModelFx opens(ModelFx model, long now, int length) {
        int beat = 75;
        float[] open = {0.5f, 0.1f, 0.9f, 2f, 1.9f, 0f};
        int before = 0;
        model = model.during(0, 0, ModelFx.pose().frame(open[(int) (now % beat / 15)]));
        for (int t = 1; t <= length; t++) {
            if ((now + t) % 15 != 0) continue;
            model = model.during(before, t, ModelFx.pose().frame(open[(int) ((now + t) % beat / 15)]), ModelFx.Ease.IN_OUT);
            before = t;
        }
        return model;
    }

    /** One head of the crown: its neck stands on the rim of the mouth like a ray of a halo. */
    private static void crown(Worn worn, long now, String tag, int length, boolean goes, double above, int slot) {
        float roll = (slot - 3.5f) * CROWN_STEP, n = CROWN_SIZE;
        double a = Math.toRadians(roll);
        float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
        TailDevourerFxHeads.Kind kind = TailDevourerFxHeads.kind(slot);
        long own = now + slot * 17L;
        ModelFx neck = track(own, length).sways(CROWN_NECK.scale(n)).during(0, 0, ModelFx.pose().right(sin * CROWN_FROM).up(cos * CROWN_FROM).forward(-CROWN_BACK).roll(roll));
        onHead(worn, comes(worn, neck, now, goes), tag, length, above);
        List<ModelFx> parts = List.of(kind.head, kind.eyes.color(TailDevourerFxHeads.SHOWN[slot]));
        for (ModelFx part : parts) {
            ModelFx head = track(own, length).keys(part.scale(kind.size * n * CROWN_HEADS), t -> {
                float[] tip = TailDevourerFxHeads.between(TailDevourerFxHeads.CROWN, own + t);
                float right = tip[0] * n, up = CROWN_FROM + tip[1] * n;
                return ModelFx.pose().right(right * cos + up * sin).up(up * cos - right * sin).forward(tip[2] * n - CROWN_BACK).yaw(tip[3]).pitch(tip[4]).roll(roll);
            });
            onHead(worn, comes(worn, TailDevourerFxHeads.jaws(head, now, slot, length), now, goes), tag, length, above);
        }
    }

    /** Everything near is drawn in: threads of light and dust from all round, and the dark drips off it. */
    private static void angel(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        Vec3 middle = who.position().add(0, ANGEL_UP, 0), mouth = middle.add(who.getLookAngle().scale(0.6));
        if (now % 3 == 0) {
            Vec3 from = middle.add(Vec3.directionFromRotation(sl.getRandom().nextFloat() * 90 - 45, who.getYHeadRot() + sl.getRandom().nextFloat() * 170 - 85).scale(4.5 + 4 * sl.getRandom().nextDouble()));
            streak(sl, from, mouth.subtract(from), now % 2 == 0 ? BONE : WINE, 0.34f, 9, sl.getRandom().nextFloat() * 3 - 1.5f, sl.getRandom().nextFloat());
        }
        if (now % 5 == 0) leak(sl, middle.subtract(who.getLookAngle().scale(1.6)).add(0, -0.6, 0), 1.1, 2);
        if (now % 24 == 0) ringFacing(sl, ROUND_STEAM.color(tint(120, WINE)).width(0.5f).lifetime(12), middle.subtract(who.getLookAngle().scale(0.3)), who.getLookAngle(), 2.5);
    }

    /** Light, dust and sound fall together into one point; the point opens, and it has teeth. */
    private static void everythingFallsIn(LivingEntity who, ServerLevel sl) {
        Vec3 middle = who.position().add(0, ANGEL_UP, 0);
        for (int i = 0; i < 18; i++) {
            Vec3 from = middle.add(Vec3.directionFromRotation(i * 47 % 140 - 70, i * 61).scale(5 + i % 4));
            streak(sl, from, middle.subtract(from), i % 3 == 0 ? BONE : WINE, 0.6f, 8 + i % 5, 2, 1);
        }
        for (int i = 0; i < 3; i++) swirl(sl, middle, 4.5 - i, i == 1 ? 0xF2EAD8 : 0xA8324A, 220);
        Later.run(sl, 10, () -> {
            struck(sl, middle, 5f, BONE);
            leak(sl, middle, 2.2, 26);
            for (int i = 0; i < 3; i++) ring(sl, ROUND_WAVE.color(tint(210 - 50 * i, WINE)).width(0.8f).lifetime(14).delay(i * 3), Spells.groundAt(who, sl, who.position().add(0, 0.5, 0)), 4 + 3 * i);
        });
        inView(who, mouthAround(26, 3.4f, 1.6f));
    }

    // =========================
    // 1: Chaos Gastric Juices
    // =========================

    private static void juicesWears(Worn worn, long now, String tag, int length, boolean goes) {
        for (ModelFx part : List.of(JUICE, JUICE_MOUTHS)) {
            ModelFx model = track(now, length).sways(part);
            int left = COMES[worn.shape] - (int) (now - worn.begun);                              // it runs together out of the pool, and back into it
            if (goes) model = model.during(0, 12, ModelFx.pose().up(-4.2f), ModelFx.Ease.IN);
            else if (left > 0) model = model.during(0, 0, ModelFx.pose().up(-4.2f)).during(0, left, ModelFx.pose().up(0), ModelFx.Ease.OUT_BACK);
            ParticleShapes.modelOnTurning(worn.sl, dressed(model, tag, length, WORN_BY_OTHERS), worn.who, Vec3.ZERO, 0, 0, 0);
        }
        ModelFx pool = turns(JUICE_POOL, now, 0.7f);
        ParticleShapes.modelOn(worn.sl, dressed(comes(worn, pool, now, goes), tag, length, SEEN_BY_ALL), worn.who, new Vec3(0, 0.03 + 0.012 * (worn.pieces % 2), 0), 0, 0, 0);
    }

    /** Drops leap from it and fall back; bubbles; something half dissolved comes up and is gone again. */
    private static void juices(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (now - worn.begun < 12) return;
        if (now % 7 == 0) {
            float yaw = sl.getRandom().nextFloat() * 360, far = 1.6f + sl.getRandom().nextFloat() * 1.6f, high = 1.2f + sl.getRandom().nextFloat() * 1.4f;
            ModelFx drop = SHEEN_DROP.scale(0.22f + 0.16f * sl.getRandom().nextFloat()).lifetime(17).fade(1, 3).during(0, 17, ModelFx.pose().forward(far)).during(0, 7, ModelFx.pose().up(high), ModelFx.Ease.OUT).during(7, 17, ModelFx.pose().up(-1.5f), ModelFx.Ease.IN)
                    .key(0, ModelFx.pose().frame(0)).key(8, ModelFx.pose().frame(2)).key(17, ModelFx.pose().frame(0));
            ParticleShapes.model(sl, drop, who.position().add(0, 1.6, 0).add(Vec3.directionFromRotation(0, yaw).scale(0.7)), yaw, 0, 0);
        }
        if (now % 5 == 0) {
            Vec3 at = who.position().add(Vec3.directionFromRotation(0, sl.getRandom().nextFloat() * 360).scale(1.1 + sl.getRandom().nextDouble())).add(0, 0.1, 0);
            ParticleShapes.spawn(sl, tinted(BUBBLE, 220, Mth.hsvToRgb(now % 97 / 97f, 0.5f, 1f)), at, new Vec3(0, 0.02, 0));
        }
        if (now % 40 == 0) sheen(sl, who.position(), 3.2, 24, 0);
    }

    /** Their body gives way like wax and runs out over the ground; then it stands up, and it is not a body. */
    private static void dissolves(LivingEntity who, ServerLevel sl, Vec3 ground) {
        Vec3 middle = who.position().add(0, 1.0, 0);
        sheen(sl, ground, 4.2, 26, 0);
        sheen(sl, ground, 2.8, 20, 8);
        for (int i = 0; i < 12; i++) {
            float yaw = i * 30 + 9, far = 1.2f + 0.5f * (i % 4), high = 1.0f + 0.5f * (i % 3);
            ParticleShapes.model(sl, SHEEN_DROP.scale(0.3f + 0.1f * (i % 3)).delay(i % 5).lifetime(16).fade(1, 3).during(0, 16, ModelFx.pose().forward(far)).during(0, 6, ModelFx.pose().up(high), ModelFx.Ease.OUT).during(6, 16, ModelFx.pose().up(-1f), ModelFx.Ease.IN), middle, yaw, 0, 0);
        }
        for (int i = 0; i < 6; i++) oily(sl, middle.add(SpellFx.jitter(0.4)), ground.add(Vec3.directionFromRotation(0, i * 60).scale(2.4)).add(0, 0.1, 0), 0.5f, 14);
        ParticleShapes.model(sl, SHEEN.scale(1.4f).lifetime(20).fade(2, 8).key(0, ModelFx.pose().scale(0.4f)).key(20, ModelFx.pose().scale(1.5f), ModelFx.Ease.OUT), middle, 0, 0, 0);
    }

    // =========================
    // 0: the Tail Devourer
    // =========================

    private static void ringWears(Worn worn, long now, String tag, int length, boolean goes) {
        LivingEntity who = worn.who;
        for (boolean mine : new boolean[]{false, true}) {                                        // their own lies low round them
            float k = mine ? OWN_RING : 1;
            Vec3 at = new Vec3(0, mine ? OWN_RING_UP : RING_UP, 0);
            for (ModelFx part : List.of(RING_BODY, TailDevourerFxHeads.glimmers(RING_GLOW.color(GOLD), now, 0, length), bites(worn, RING_HEAD, now, length), bites(worn, RING_EYES.color(0xFFFFD050), now, length))) {
                ModelFx turning = now == worn.closed && !goes ? tightens(turns(part.scale(k), now, RING_TURNS)) : comes(worn, turns(part.scale(k), now, RING_TURNS), now, goes);
                ParticleShapes.modelOn(worn.sl, dressed(turning, tag, length, mine ? OWN_VIEW : WORN_BY_OTHERS), who, at, 0, mine ? 0 : RING_TILT, 0);
            }
        }
        hangs(worn, comes(worn, chews(RING_FACE.scale(FACE_SIZE), now, length), now, goes), tag, length, FACE_UP);
        hangs(worn, comes(worn, RING_HORNS.scale(FACE_SIZE), now, goes), tag, length, FACE_UP);
        hangs(worn, comes(worn, track(now, length).sways(RING_SHROUD.scale(SHROUD_SIZE)), now, goes), tag, length, SHROUD_UP);
    }

    private static void hangs(Worn worn, ModelFx model, String tag, int length, double height) {
        ParticleShapes.modelOnTurning(worn.sl, dressed(model, tag, length, WORN_BY_OTHERS), worn.who, new Vec3(0, height, 0), 0, 0, 0);
    }

    /** The dragon's jaws work on its own tail. */
    private static ModelFx bites(Worn worn, ModelFx model, long now, int length) {
        if (now == worn.closed) return model.during(0, 0, ModelFx.pose().frame(1)).during(0, 7, ModelFx.pose().frame(2), ModelFx.Ease.OUT).during(7, SHUTS, ModelFx.pose().frame(0), ModelFx.Ease.IN).during(24, 40, ModelFx.pose().frame(0.7f), ModelFx.Ease.IN_OUT);
        return pulse(model, now, length, 46, new int[]{0, 20, 26, 30, 36}, new float[]{0.7f, 0.9f, 1.5f, 0f, 0.6f});
    }

    /** The whole ring draws together as it bites, and gives way again. */
    private static ModelFx tightens(ModelFx model) {
        return model.during(0, 0, ModelFx.pose().scale(1f)).during(0, 5, ModelFx.pose().scale(1.08f), ModelFx.Ease.OUT).during(5, SHUTS, ModelFx.pose().scale(0.72f), ModelFx.Ease.IN).during(SHUTS + 5, SHUTS + 22, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
    }

    /** The face opens and shuts, and never says anything. */
    private static ModelFx chews(ModelFx model, long now, int length) {
        return pulse(model, now, length, 64, new int[]{0, 18, 36, 46, 52}, new float[]{0.8f, 1.6f, 3f, 2.8f, 0.4f});
    }

    /** Frames that come back every 'beat' ticks: at these ticks these frames. */
    private static ModelFx pulse(ModelFx model, long now, int length, int beat, int[] at, float[] frames) {
        int before = 0;
        boolean first = true;
        for (int t = 0; t <= length + beat; t++) {
            int phase = (int) ((now + t) % beat);
            for (int i = 0; i < at.length; i++) {
                if (phase != at[i]) continue;
                if (first) model = model.during(0, 0, ModelFx.pose().frame(frames[(i + at.length - 1) % at.length]));
                first = false;
                model = model.during(before, Math.max(before, t), ModelFx.pose().frame(frames[i]), ModelFx.Ease.IN_OUT);
                before = t;
                if (t >= length) return model;
            }
        }
        return model;
    }

    private static void glows(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (now % 6 == 0) {                                                                      // sparks of old gold where its scales grind along
            double a = Math.toRadians(sl.getRandom().nextFloat() * 360);
            Vec3 at = who.position().add(Math.sin(a) * 4.8, RING_UP + 0.6, Math.cos(a) * 4.8);
            ParticleShapes.spawn(sl, tinted(SPARK, 230, GOLD), at, new Vec3(Math.cos(a) * 0.05, 0.02, -Math.sin(a) * 0.05));
        }
        if (now % 14 == 0) leak(sl, who.position().add(0, 0.3, 0), 1.4, 2);
        if (now % 50 == 0) teethRing(sl, Spells.groundAt(who, sl, who.position().add(0, 0.5, 0)), 4.8, 0.8f, 44, 0);
    }

    /** A serpent of light runs round them once, twice, and where it finds its own tail there is flesh and gold; everything hears the bronze. */
    private static void closesTheRing(LivingEntity who, ServerLevel sl, Vec3 ground) {
        Vec3 middle = who.position().add(0, RING_UP, 0);
        mask(sl, who, 2.4f, 40, 0);
        dark(sl, ground, 5.2, 46, 0);
        teethRing(sl, ground, 5.6, 1.2f, 60, 4);
        for (int i = 0; i < 20; i++) {
            int n = i;
            Later.run(sl, i, () -> {
                double a = Math.toRadians(-n * 32), r = 1.5 + 0.17 * n;
                Vec3 at = middle.add(Math.sin(a) * r, 0.6 * Math.sin(n * 0.5), Math.cos(a) * r);
                ParticleShapes.burst(sl, tinted(FLAME, 255, GOLD).size(0.4f), at, 4, 0.02, 0.08);
                ParticleShapes.burst(sl, tinted(SPARK, 255, WINE), at, 4, 0.03, 0.12);
            });
        }
        for (int i = 0; i < 5; i++) ring(sl, ROUND_WAVE.color(tint(225 - 30 * i, i % 2 == 0 ? WINE : COPPER)).width(1f).lifetime(18).delay(20 + i * 4), ground, 6 + 4 * i);
        Later.run(sl, 20, () -> struck(sl, middle.add(0, 1, 0), 6f, GOLD));
        inView(who, mouthAround(30, 3.4f, 1.4f));
    }

    /** It bites: the head of the ring snaps shut, light runs once round its body, and teeth close from as far as it reaches. */
    static void closes(LivingEntity who, ServerLevel sl, double radius) {
        Vec3 ground = Spells.groundAt(who, sl, who.position().add(0, 0.5, 0)), middle = who.position().add(0, RING_UP, 0);
        long now = sl.getGameTime();
        Worn worn = WORN.get(who.getUUID());
        if (worn != null && worn.shape == TailDevourer.TAIL_DEVOURER) {
            worn.closed = now;
            steady(worn, now);
        }
        for (int i = 0; i < 3; i++) {
            ModelFx flash = turns(RING_GLOW.color(i == 0 ? 0xFFFFF0C0 : GOLD), now, RING_TURNS).delay(SHUTS + i * 4).lifetime(14).fade(1, 9).during(0, 0, ModelFx.pose().scale(0.75f)).during(0, 14, ModelFx.pose().scale(1.15f + 0.12f * i), ModelFx.Ease.OUT);
            ParticleShapes.modelOn(sl, flash.shownWhileHidden().unseenByWearer(), who, new Vec3(0, RING_UP, 0), 0, RING_TILT, 0);
        }
        int fronts = 6;
        for (int i = 0; i < fronts; i++) {                                                       // from the edge of what it reaches to its own mouth
            double r = radius * (1 - (double) i / fronts);
            teethRing(sl, ground, r, (float) (1.4 + 0.05 * r), 12, i * 2);
            ring(sl, ROUND_WAVE.color(tint(130 + 20 * i, i % 2 == 0 ? WINE : COPPER)).width((float) (0.6 + 0.02 * r)).lifetime(9).delay(i * 2), ground, r);
        }
        Later.run(sl, 10, () -> {
            struck(sl, middle.add(0, 1.1, 0), 5f, GOLD);
            teethRing(sl, ground, 5, 1.6f, 14, 0);
            for (int i = 0; i < 12; i++) {
                Vec3 from = ground.add(Vec3.directionFromRotation(0, i * 30).scale(6 + i % 3)).add(0, 0.6, 0);
                streak(sl, from, middle.subtract(from), i % 2 == 0 ? WINE : GOLD, 0.7f, 9 + i % 4, 1.5f, 1.2f);
            }
            leak(sl, middle, 1.6, 12);
        });
    }
}
