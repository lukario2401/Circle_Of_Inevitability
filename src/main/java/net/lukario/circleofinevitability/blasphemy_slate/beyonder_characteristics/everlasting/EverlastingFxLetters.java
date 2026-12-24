package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * Sealed Letter and Borrowed Thought (EverlastingFxHighest.letter..., aspect...). The models are drawn by tools/model_gen/everlasting/letters.py
 * (the door by doors.py). What each of the ten sends:
 *
 *   circle      a silver snake that bites its tail lies round it, and the hands of a clock run backward on the ground
 *   depravity   a great red bud opens behind it, somebody pale gets up in it; two small ones open at its sides
 *   desire      a heart on a golden hook hangs before its eyes like a bait; pink roots let go of its feet
 *   mist        fog round it, and three who are not there, each time in another place
 *   hunger      a mouth without a face opens in the ground under it, all teeth, and shuts
 *   supernova   a star swallows itself at its breast for a second and a half, and goes off
 *   decay       a rotting hand, taller than it is, comes out of the ground behind it and closes
 *   overseer    a box of glass folds flat round it, and what turns there now is a drawing; an eye looks at it
 *   fate        a wheel of gold and silver spins behind it and breaks; a red thread stays wound round it
 *   ravings     the Formless Door stands behind it, opens, speaks, and three words go into its heart
 *
 * Nothing opaque comes before the eyes of the one it happens to: what stands there in first person is a small copy, low and further away.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxLetters {

    private EverlastingFxLetters() {}

    // =========================
    // The models (their sizes and frames: letters.py, doors.py)
    // =========================
    private static final ModelFx PAGE = solid("highest/letter_fold").pivot(8, 15, 8).frames(17).smooth(), WINGED = solid("highest/letter_winged").seeThrough().frames(5).smooth(),
            OPENS = solid("highest/letter_opens").frames(6).smooth(), HALO_FIRE = light("highest/halo_fire");
    private static final ModelFx SNAKE = middle("highest/snake_ring"), HANDS = middle("highest/time_hands"), BUD = solid("highest/bud_born").seeThrough().frames(4).smooth();
    private static final ModelFx HOOK = middle("highest/heart_hook"), ROOTS = solid("highest/roots_pink").seeThrough().frames(3).smooth();
    private static final ModelFx NOBODY = lying("highest/nobody").frames(3), FOG = lying("highest/fog_ring"), MAW = solid("highest/maw_teeth").frames(5).smooth();
    private static final ModelFx STAR = middle("highest/star_ball").unshaded(), DISC = light("highest/star_disc"), SPIKES = middle("highest/star_spikes").unshaded(), SHARDS = middle("highest/star_shards").unshaded();
    private static final ModelFx ROT_HAND = solid("highest/hand_rot").frames(4).smooth(), BOX = solid("highest/box_folds").seeThrough().frames(4).smooth(),
            DRAWING = solid("highest/picture_flat").unshaded(), DRAWING_BEAST = solid("highest/picture_flat_beast").unshaded(), EYE_GLASS = middle("highest/eye_glass").seeThrough();
    private static final ModelFx WHEEL = middle("highest/wheel_fate").frames(3).smooth(), WOUND = solid("highest/thread_wound").frames(2).smooth(), NEEDLE = middle("highest/loop_golden");
    private static final ModelFx DOOR_FRAME = solid("highest/door_frame"), DOOR_LEAVES = solid("highest/door_leaves").frames(5).smooth(), DOOR_BEYOND = solid("highest/door_beyond").unshaded(),
            DOOR_LIPS = solid("highest/door_lips").unshaded().frames(4).smooth();

    private static final String TAG = "ev_letter_", HALO_TAG = "ev_aspect_";
    private static int runs;

    private static ModelFx seal(GreatOldOne one) { return solid("highest/seal_" + one.id()).frames(3).smooth(); }
    private static ModelFx sigil(GreatOldOne one) { return middle("highest/halo_" + one.id()).unshaded(); }

    @SubscribeEvent
    public static void onEverlastingFxLettersServerStops(ServerStoppingEvent event) {
        FLIGHTS.clear();
        WORN.clear();
        LATELY.clear();
    }

    // =========================
    // Shared
    // =========================

    private static ModelFx.Pose pose() { return ModelFx.pose(); }

    private static boolean here(ServerLevel sl, LivingEntity one) { return one.isAlive() && one.level() == sl; }

    /** What was made round a player, stretched to go round this one. */
    private static ModelFx round(LivingEntity body, ModelFx model, float size) {
        return model.scale(size * Mth.clamp(wide(body), 0.8f, 4), size * tall(body), size * Mth.clamp(wide(body), 0.8f, 4));
    }

    /** Stuck to a body and turned with it, 'up' blocks over its feet. */
    private static void wears(ServerLevel sl, LivingEntity on, ModelFx model, double up) {
        ParticleShapes.modelOnTurning(sl, model.unseenByWearer(), on, new Vec3(0, up, 0), 0, 0, 0);
    }

    /** In first person, before the eyes of the one it happens to: its keys count from their eyes. */
    private static void before(ServerLevel sl, LivingEntity who, ModelFx model) {
        if (who instanceof ServerPlayer) ParticleShapes.modelOnTurning(sl, model.firstPersonOnly(), who, new Vec3(0, who.getEyeHeight(), 0), 0, 0, 0);
    }

    /** At a spot, for everyone but this one, who would have it in their own face. */
    private static void toOthers(ServerLevel sl, @Nullable LivingEntity but, ModelFx model, Vec3 at, float yaw) {
        for (ServerPlayer viewer : sl.players()) if (viewer != but && viewer.distanceToSqr(at) < 96 * 96) ParticleShapes.modelFor(viewer, model, at, yaw, 0, 0);
    }

    /** The same, its face to whoever looks. */
    private static void facesOthers(ServerLevel sl, @Nullable LivingEntity but, ModelFx model, Vec3 at) {
        for (ServerPlayer viewer : sl.players()) if (viewer != but && viewer.distanceToSqr(at) < 96 * 96) ParticleShapes.modelFor(viewer, model, at, yawToward(viewer, at), 0, 0);
    }

    /** Something flies from a spot into somebody and arrives after 'ticks', however they move, its face to whoever looks. */
    private static void fliesInto(ServerLevel sl, ModelFx model, Vec3 from, LivingEntity target, int delay, int ticks) {
        Vec3 to = chest(target), back = from.subtract(to);
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(from) > 96 * 96) continue;
            float yaw = yawToward(viewer, from.lerp(to, 0.5));
            Vec3 front = Vec3.directionFromRotation(0, yaw), right = front.cross(new Vec3(0, 1, 0));
            ParticleShapes.modelOnFor(viewer, model.unseenByWearer().delay(delay).lifetime(ticks + 3).fade(1, 3)
                    .key(0, pose().forward((float) back.dot(front)).right((float) back.dot(right)).up((float) back.y).scale(0.5f).roll(-14))
                    .key(ticks, pose().forward(0).right(0).up(0).scale(1f).roll(8), ModelFx.Ease.IN).key(ticks + 3, pose().scale(0.4f)), target, to.subtract(target.position()), yaw, 0, 0);
        }
    }

    private static final Map<String, Long> LATELY = new HashMap<>();

    /** True once in so many ticks for this one: blows come faster than a look lasts. */
    private static boolean may(ServerLevel sl, LivingEntity who, String what, int every) {
        long now = sl.getGameTime();
        if (LATELY.size() > 300) LATELY.values().removeIf(then -> Math.abs(now - then) > 200);
        String key = what + who.getUUID();
        Long then = LATELY.get(key);
        if (then != null && now >= then && now - then < every) return false;
        LATELY.put(key, now);
        return true;
    }

    /** Swings between two frames for so long, a stroke every 'step' ticks. */
    private static ModelFx swings(ModelFx model, int ticks, int step, float a, float b) {
        model = model.key(0, pose().frame(a));
        for (int i = 1; i * step <= ticks; i++) model = model.key(i * step, pose().frame(i % 2 == 0 ? a : b), ModelFx.Ease.IN_OUT);
        return model;
    }

    // =========================
    // The letter: folded, on its way, opened
    // =========================

    /** One letter in the air. Nobody says when one is lost, so it is looked after until its last tick. */
    private static final class Flight {
        final ServerLevel sl;
        final GreatOldOne sender;
        final @Nullable LivingEntity who;
        final String tag = TAG + ++runs;
        Vec3 at;
        long seen;
        boolean flies;

        Flight(ServerLevel sl, GreatOldOne sender, @Nullable LivingEntity who, Vec3 at) {
            this.sl = sl;
            this.sender = sender;
            this.who = who;
            this.at = at;
            this.seen = sl.getGameTime();
        }
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();
    /** Longer than any flight (ticks). */
    private static final int LONGEST = 100;

    static void folds(ServerLevel sl, LivingEntity caster, GreatOldOne sender) {
        FLIGHTS.removeIf(old -> old.who == caster || Math.abs(sl.getGameTime() - old.seen) > LONGEST);
        FLIGHTS.add(new Flight(sl, sender, caster, caster.position().add(0, caster.getBbHeight() * 0.5, 0)));
        float size = 0.98f * tall(caster);
        Vec3 middle = caster.position().add(0, caster.getBbHeight() * 0.52, 0);
        ModelFx folds = PAGE.scale(size).lifetime(20).fade(0, 3).aura(tint(70, VOICE), 0.04f, 3)
                .key(0, pose().frame(0)).key(11, pose().frame(16), ModelFx.Ease.IN_OUT).during(0, 11, pose().up(0.16f * size)).key(14, pose().scale(0.92f), ModelFx.Ease.OUT)
                .key(20, pose().forward(3.4f).up(0.9f).scale(0.25f), ModelFx.Ease.IN);
        toOthers(sl, caster, folds, middle, caster.yBodyRot);
        toOthers(sl, caster, seal(sender).scale(size).delay(11).lifetime(9).fade(0, 3).key(0, pose().forward(0.8f).up(0.16f * size).scale(2.2f)).key(3, pose().forward(0.09f).scale(0.92f), ModelFx.Ease.IN)
                .key(9, pose().forward(3.5f).up(0.9f).scale(0.25f), ModelFx.Ease.IN), middle, caster.yBodyRot);
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(220, LILAC)), caster.position(), 1.5 * wide(caster), 16, 0);
        for (int i = 0; i < 6; i++) {
            Vec3 side = SpellFx.jitter(1).normalize();
            for (ServerPlayer viewer : sl.players()) if (viewer != caster) ParticleShapes.spawnFor(viewer, i % 2 == 0 ? EverlastingFxForms.LETTER : GLYPHS.color(tint(255, sender.rgb())), middle.add(side.scale(0.7)), side.scale(0.09).add(0, 0.05, 0));
        }
        play(sl, caster.position(), "letter_folds", 1.2f, 1f);
    }

    /** The flight this call belongs to: the nearest that was here a moment ago, or one that has only been folded. */
    private static Flight flightOf(ServerLevel sl, Vec3 at, GreatOldOne sender) {
        long now = sl.getGameTime();
        Flight best = null;
        for (Flight one : FLIGHTS) {
            if (one.sl != sl || one.sender != sender || now - one.seen > LONGEST || one.flies && (one.seen == now || one.at.distanceToSqr(at) > 100)) continue;
            if (best == null || one.at.distanceToSqr(at) < best.at.distanceToSqr(at)) best = one;
        }
        if (best == null) FLIGHTS.add(best = new Flight(sl, sender, null, at));
        return best;
    }

    static void flies(ServerLevel sl, Vec3 at, Vec3 direction, GreatOldOne sender) {
        Flight flight = flightOf(sl, at, sender);
        Vec3 before = flight.at.distanceToSqr(at) > 100 ? at : flight.at;
        long now = sl.getGameTime();
        if (!flight.flies) takesOff(flight, at, direction);
        ParticleShapes.moveModelFacing(sl, flight.tag, at, direction);
        if (now % 3 == 0) ParticleShapes.spawn(sl, EverlastingFxForms.LETTER.size(0.1f), at.add(SpellFx.jitter(0.4)), direction.scale(-0.06).add(SpellFx.jitter(0.03)));
        ParticleShapes.spawn(sl, GLYPHS.color(tint(255, now % 2 == 0 ? sender.rgb() : LILAC)).size(0.12f), at.add(SpellFx.jitter(0.5)), SpellFx.jitter(0.02));
        if (before.distanceToSqr(at) > 0.25) ParticleShapes.slashBetween(sl, LINE_WORDS.color(tint(190, sender.rgb())).width(0.34f).lifetime(12).sweep(2), before, at);          // the line it leaves in the air
        flight.at = at;
        flight.seen = now;
    }

    private static void takesOff(Flight flight, Vec3 at, Vec3 direction) {
        flight.flies = true;
        ServerLevel sl = flight.sl;
        ModelFx letter = WINGED.tag(flight.tag).lifetime(LONGEST).fade(1, 4).aura(tint(60, flight.sender.rgb()), 0.05f, 3).during(0, 0, pose().scale(0.35f)).during(0, 5, pose().scale(1f), ModelFx.Ease.OUT_BACK);
        ModelFx sealed = solid("highest/letter_seal_" + flight.sender.id()).tag(flight.tag).lifetime(LONGEST).fade(1, 4).during(0, 0, pose().scale(0.35f)).during(0, 5, pose().scale(1f), ModelFx.Ease.OUT_BACK);
        float yaw = Spells.yawOf(direction), pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(direction.normalize().y, -1, 1)));
        for (ServerPlayer viewer : sl.players()) {
            if (viewer == flight.who || viewer.distanceToSqr(at) > 160 * 160) continue;
            ParticleShapes.modelFor(viewer, swings(letter, LONGEST - 4, 4, 0, 2), at, yaw, pitch, 0);
            ParticleShapes.modelFor(viewer, sealed, at, yaw, pitch, 0);
        }
        if (flight.who != null) {                                                                 // to themselves they are what flies there under them
            ModelFx own = WINGED.scale(0.42f).shownWhileHidden().tag(flight.tag).lifetime(LONGEST).fade(3, 3).during(0, 0, pose().forward(1.5f).up(-0.62f));
            before(sl, flight.who, swings(own, LONGEST - 4, 4, 0, 2));
            before(sl, flight.who, solid("highest/letter_seal_" + flight.sender.id()).scale(0.42f).shownWhileHidden().tag(flight.tag).lifetime(LONGEST).fade(3, 3).during(0, 0, pose().forward(1.5f).up(-0.62f)));
        }
        play(sl, at, "letter_flies", 1.3f, 1f);
        Later.repeat(sl, 1, LONGEST + 20, t -> {
            if (sl.getGameTime() - flight.seen > 1) return false;
            if (t > 0 && t % 20 == 0) play(sl, flight.at, "letter_flies", 1.3f, 1f);
            return true;
        }, () -> lands(flight));
    }

    /** It is opened, or lost: there is no letter any more. */
    private static void lands(Flight flight) {
        FLIGHTS.remove(flight);
        ParticleShapes.clearModels(flight.sl, flight.at, flight.tag);
        if (flight.who != null) ParticleShapes.clearModels(flight.sl, flight.who, flight.tag);
    }

    static void arrives(ServerLevel sl, LivingEntity target, GreatOldOne sender) {
        for (Flight one : List.copyOf(FLIGHTS)) if (one.sl == sl && one.sender == sender && one.flies && one.at.distanceToSqr(target.position()) < 64) lands(one);
        int rgb = sender.rgb();
        float size = 0.98f * signSize(target), half = Math.max(0.42f, target.getBbWidth() * 0.6f) + 0.3f;
        Vec3 breast = new Vec3(0, target.getBbHeight() * 0.66, 0);
        showOn(sl, target, OPENS.scale(size).lifetime(32).fade(0, 5).aura(tint(80, rgb), 0.04f, 3)
                .during(0, 0, pose().forward(half + 0.7f).scale(0.6f).roll(-16)).during(0, 4, pose().forward(half).scale(1f).roll(4), ModelFx.Ease.OUT_BACK)
                .during(5, 11, pose().frame(3), ModelFx.Ease.OUT).during(11, 18, pose().frame(5), ModelFx.Ease.IN_OUT).during(25, 32, pose().up(-0.5f).scale(0.4f).roll(24), ModelFx.Ease.IN), breast);
        showOn(sl, target, seal(sender).scale(size * 1.05f).lifetime(18).fade(0, 7)
                .during(0, 0, pose().forward(half + 0.78f).scale(0.6f).roll(-16)).during(0, 4, pose().forward(half + 0.08f).scale(1f).roll(4), ModelFx.Ease.OUT_BACK)
                .during(4, 6, pose().frame(1)).during(6, 18, pose().frame(2).up(-0.25f), ModelFx.Ease.OUT), breast);
        // the sign of who wrote it goes up out of it and burns over the head for a moment
        float over = (float) (over(target, 0.62 * size).y - breast.y);
        ModelFx sign = sigil(sender).scale(0.56f * size).delay(9).lifetime(46).fade(2, 12);
        showOn(sl, target, rising(sign.aura(tint(110, rgb), 0.05f, 3), half, over), breast);
        showOn(sl, target, rising(HALO_FIRE.color(tint(235, rgb)).scale(0.58f * size).delay(9).lifetime(46).fade(2, 12), half, over).during(0, 46, pose().roll(80)), breast);
        before(sl, target, OPENS.scale(0.5f).lifetime(30).fade(2, 5).during(0, 0, pose().forward(1.4f).up(-1.2f).yaw(180)).during(0, 5, pose().forward(1.6f).up(-0.76f), ModelFx.Ease.OUT)
                .during(5, 10, pose().frame(3), ModelFx.Ease.OUT).during(10, 17, pose().frame(5), ModelFx.Ease.IN_OUT).during(24, 30, pose().up(-1.4f), ModelFx.Ease.IN));
        Later.run(sl, 5, () -> {
            if (!here(sl, target)) return;
            ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)).size(0.13f), brow(target), 9, 0.05, 0.2);
            for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, EverlastingFxForms.LETTER, brow(target).add(SpellFx.jitter(0.5)), SpellFx.jitter(0.12).add(0, 0.06, 0));
            flatRing(sl, RING_SCRIPT_FLAT.color(tint(230, rgb)), target.position(), 1.9 * wide(target), 18, 0);
        });
        play(sl, target.position(), "letter_opens", 1.3f, 1f);
    }

    private static ModelFx rising(ModelFx sign, float ahead, float over) {
        return sign.during(0, 0, pose().forward(ahead).scale(0.15f)).during(0, 11, pose().forward(0).up(over).scale(1f), ModelFx.Ease.OUT_BACK).during(36, 46, pose().scale(0.6f).up(over + 0.5f), ModelFx.Ease.IN);
    }

    // =========================
    // What was in it
    // =========================

    static void works(ServerLevel sl, LivingEntity target, GreatOldOne sender, int ticks) {
        if (ticks <= 0) switch (sender.id()) {
            case "circle" -> {
                again(sl, target);
                return;
            }
            case "mist" -> {
                notThisOne(sl, target);
                return;
            }
            case "supernova" -> {
                goesOff(sl, target);
                return;
            }
            default -> {}
        }
        if (!sender.id().equals("ravings")) play(sl, target.position(), "letter_" + (1 + GreatOldOnes.all().indexOf(sender)), 1.4f, 1f);
        switch (sender.id()) {
            case "circle" -> circles(sl, target, ticks);
            case "depravity" -> givesBirth(sl, target);
            case "desire" -> baits(sl, target, ticks);
            case "mist" -> fogs(sl, target, ticks);
            case "hunger" -> bites(sl, target);
            case "supernova" -> swallowsItself(sl, target, ticks);
            case "decay" -> grasps(sl, target);
            case "overseer" -> flattens(sl, target, Math.max(ticks, 30));
            case "fate" -> breaksTheWheel(sl, target, Math.max(ticks, 40));
            default -> speaksFromTheDoor(sl, target);
        }
    }

    /** One at a time of what stays on a body. */
    private static String only(ServerLevel sl, LivingEntity target, String what) {
        ParticleShapes.clearModels(sl, target, TAG + what);
        return TAG + what;
    }

    // --- 1 Circle of Inevitability

    private static final int SILVER = 0xDCE4F2;

    private static void circles(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "circle");
        int stays = ticks + 8;
        double h = target.getBbHeight();
        float w = Mth.clamp(wide(target), 0.8f, 4);
        ModelFx snake = SNAKE.tag(tag).scale(1.06f * w).lifetime(stays).fade(2, 8).spin(-4.5f).aura(tint(60, SILVER), 0.05f, 3)
                .during(0, 0, pose().up((float) (h * 0.9)).scale(2f)).during(0, 9, pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK);
        for (int t = 12; t + 20 <= ticks; t += 20) snake = snake.during(t, t + 20, pose().up(t / 20 % 2 == 0 ? 0.1f : -0.06f), ModelFx.Ease.IN_OUT);
        wears(sl, target, snake, h * 0.52);
        before(sl, target, SNAKE.tag(tag).scale(1.25f * w).lifetime(stays).fade(2, 8).spin(-4.5f).during(0, 0, pose().up(-0.95f)));                    // low round their hips
        ModelFx hands = HANDS.tag(tag).scale(1.75f * w).lifetime(stays).fade(3, 8).unshaded();
        for (int t = 8; t + 5 <= ticks; t += 10) hands = hands.during(t, t + 5, pose().yaw(-33f * ((t - 8) / 10 + 1)), ModelFx.Ease.OUT_BACK);                                    // it goes back, second by second
        ParticleShapes.modelOnTurning(sl, hands, target, new Vec3(0, 0.12, 0), 0, 0, 0);
        ParticleShapes.modelOnTurning(sl, RING_SCRIPT_FLAT.tag(tag).color(tint(235, SILVER)).scale(3.4f * w).lifetime(stays).fade(5, 8).spin(1.6f), target, new Vec3(0, 0.05, 0), 0, 0, 0);
        ParticleShapes.burst(sl, sparkOf(Heaven.SILVER), brow(target), 8, 0.05, 0.16);
    }

    /** What it has suffered already comes back: the snake shuts once more. */
    private static void again(ServerLevel sl, LivingEntity target) {
        if (!may(sl, target, "circle", 7)) return;
        float w = Mth.clamp(wide(target), 0.8f, 4);
        double h = target.getBbHeight();
        for (int i = 0; i < 2; i++) {
            wears(sl, target, SNAKE.scale(1.06f * w).delay(i * 5).lifetime(15).fade(1, 6).aura(tint(90, SILVER), 0.06f, 3).key(0, pose().scale(1.9f).yaw(150 - i * 60)).key(7, pose().scale(0.92f).yaw(0), ModelFx.Ease.IN).key(15, pose().scale(1f)), h * (0.34 + 0.32 * i));
            showOn(sl, target, RING_THIN.color(tint(230, SILVER)).scale(2.6f * w).delay(i * 5).lifetime(9).fade(1, 3).key(0, pose().scale(1f)).key(8, pose().scale(0.25f), ModelFx.Ease.IN), chest(target).subtract(target.position()));
        }
        ParticleShapes.burst(sl, sparkOf(Heaven.SILVER), brow(target), 5, 0.05, 0.2);
        if (may(sl, target, "circle_heard", 30)) play(sl, target.position(), "letter_1", 0.45f, 1.35f);
    }

    // --- 2 Mother Goddess of Depravity

    private static final int BLOOD = 0xD0444E;

    private static void givesBirth(ServerLevel sl, LivingEntity target) {
        float k = Mth.clamp((float) Math.sqrt(tall(target) * wide(target)), 0.8f, 2.6f);
        Vec3 look = Vec3.directionFromRotation(0, target.yBodyRot), feet = target.position(), right = look.cross(new Vec3(0, 1, 0));
        ModelFx great = BUD.scale(2.05f * k).lifetime(66).fade(0, 8).aura(tint(50, BLOOD), 0.06f, 3)
                .key(0, pose().scale(0.2f).frame(0)).key(9, pose().scale(1f).frame(1), ModelFx.Ease.OUT_BACK).key(13, pose().scale(1.08f), ModelFx.Ease.IN_OUT).key(17, pose().scale(1f), ModelFx.Ease.IN_OUT)
                .key(24, pose().frame(2), ModelFx.Ease.OUT).key(38, pose().frame(3), ModelFx.Ease.IN_OUT).key(46, pose().pitch(8), ModelFx.Ease.IN_OUT).key(54, pose().pitch(0)).key(66, pose().up(-1.2f).scale(0.55f).frame(1.6f), ModelFx.Ease.IN);
        toOthers(sl, target, great, feet.subtract(look.scale(1.35 * k)), target.yBodyRot);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 at = feet.add(right.scale(side * (0.55 + 0.75 * k)));
            ParticleShapes.model(sl, BUD.scale(1.05f * k).delay(3).lifetime(46).fade(0, 10).key(0, pose().scale(0.2f).frame(0)).key(6, pose().scale(1f).frame(1), ModelFx.Ease.OUT_BACK)
                    .key(9, pose()).key(16, pose().frame(2.2f), ModelFx.Ease.OUT).key(36, pose()).key(46, pose().scale(0.7f).up(-0.4f), ModelFx.Ease.IN), at, target.yBodyRot - side * 38, 0, 0);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(255, BLOOD)).width(0.09f).lifetime(18).sweep(5), chest(target), at.add(0, 0.5 * k, 0));                              // it was all one body a moment ago
        }
        ParticleShapes.model(sl, RING_VOID_FLAT.color(tint(230, 0x94202E)).scale(5.2f * k).lifetime(60).fade(3, 16).key(0, pose().scale(0.2f)).key(12, pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.05, 0), 0, 0, 0);
        Later.times(sl, 8, 7, 4, i -> {
            for (int n = 0; n < 3; n++) ParticleShapes.spawn(sl, PETAL.color(0xFFE0505A).endColor(0x00701420).size(0.12f), feet.add(SpellFx.jitter(1.5 * k)).add(0, 1.5 * k, 0), SpellFx.jitter(0.06).add(0, 0.05, 0));
        });
        before(sl, target, BUD.scale(0.42f).lifetime(34).fade(2, 8).during(0, 0, pose().forward(1.9f).up(-1.25f).scale(0.3f)).during(0, 8, pose().scale(1f).frame(1), ModelFx.Ease.OUT_BACK).during(12, 22, pose().frame(2.3f), ModelFx.Ease.OUT));
    }

    // --- 3 Mother Tree of Desire

    private static final int ROSE = 0xE88AD0;

    private static void baits(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "desire");
        int stays = Math.max(ticks, 24);
        float size = 0.66f * signSize(target), ahead = (float) (target.getBbWidth() * (upright(target) ? 0.5 : 0.95)) + 0.62f * size + 0.35f;
        ModelFx bait = HOOK.tag(tag).scale(size).lifetime(stays).fade(3, 8).aura(tint(110, ROSE), 0.05f, 3);
        ModelFx own = HOOK.tag(tag).scale(0.3f).lifetime(stays).fade(3, 8);
        wears(sl, target, dangles(bait, ahead, 0, 0, stays, 0.3f), target.getEyeHeight());
        before(sl, target, dangles(own, 1.9f, 0.62f, 0.06f, stays, 0.25f));
        toOthers(sl, target, round(target, ROOTS, 1.05f).lifetime(44).fade(1, 8).key(0, pose().frame(0)).key(9, pose().frame(2), ModelFx.Ease.OUT).key(30, pose()).key(42, pose().frame(0.4f).up(-0.2f), ModelFx.Ease.IN), target.position(), target.yBodyRot);
        Later.repeat(sl, 20, stays, t -> {
            if (!here(sl, target)) return false;
            ParticleShapes.spawn(sl, RIPPLE.color(tint(230, ROSE)).endColor(tint(0, ROSE)), chest(target).add(SpellFx.jitter(0.1)));
            for (int i = 0; i < 2; i++) ParticleShapes.spawn(sl, PETAL.color(0xFFFFB4E6), head(target).add(SpellFx.jitter(0.6)).add(0, 0.7, 0), SpellFx.jitter(0.03));
            return true;
        });
    }

    /** It swings on its line, and once a second somebody pulls. */
    private static ModelFx dangles(ModelFx bait, float ahead, float right, float up, int ticks, float pull) {
        bait = bait.during(0, 0, pose().forward(ahead).right(right).up(up + 2.4f)).during(0, 9, pose().up(up), ModelFx.Ease.OUT_BACK);
        for (int t = 9, n = 0; t + 20 <= ticks && n < 14; t += 20, n++) {
            bait = bait.during(t, t + 10, pose().roll(n % 2 == 0 ? 9 : -9), ModelFx.Ease.IN_OUT)
                    .during(t + 10, t + 14, pose().forward(ahead + pull).up(up + pull * 0.7f), ModelFx.Ease.OUT).during(t + 14, t + 20, pose().forward(ahead).up(up), ModelFx.Ease.IN_OUT);
        }
        return bait.during(ticks - 8, ticks, pose().up(up + 2.4f), ModelFx.Ease.IN);
    }

    // --- 4 Uncertain Mist

    private static final int GREY = 0xC4CAD2;

    private static void fogs(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "mist");
        float w = Mth.clamp(wide(target), 0.8f, 4);
        ParticleShapes.modelOnTurning(sl, FOG.tag(tag).color(tint(225, 0xE6EAF0)).scale(1.15f * w).lifetime(ticks).fade(8, 16).spin(0.9f), target, Vec3.ZERO, 0, 0, 0);
        for (int one = 0; one < 3; one++) {
            float size = 0.98f * tall(target);
            double far = 1.25 + 0.55 * w;
            ModelFx nobody = NOBODY.tag(tag).pivot(8, 0, (float) (8 - far * 16 / size)).scale(size).color(tint(235, 0xE8ECF2)).lifetime(ticks).fade(6, 10).spin(0.5f);
            for (int t = one * 13, n = 0; t < ticks && n < 12; t += 40, n++) {                                                     // each time it is looked at again it is another one, elsewhere
                nobody = nobody.during(t, t + 4, pose().alpha(0)).during(t + 5, t + 5, pose().yaw(one * 120 + n * 77).frame((one + n) % 3)).during(t + 7, t + 14, pose().alpha(1f));
            }
            ParticleShapes.modelOnTurning(sl, nobody.key(0, pose().yaw(one * 120).frame(one)), target, Vec3.ZERO, 0, 0, 0);
        }
        ParticleShapes.burst(sl, RIPPLE.color(tint(200, GREY)).endColor(tint(0, GREY)).endSize(0.7f), chest(target), 6, 0.05, 0.12);
    }

    /** Whoever that was, it was not the one: somebody of fog steps out of them and is gone. */
    private static void notThisOne(ServerLevel sl, LivingEntity from) {
        if (!may(sl, from, "mist", 6)) return;
        Vec3 look = Vec3.directionFromRotation(0, from.yBodyRot), right = look.cross(new Vec3(0, 1, 0));
        int side = sl.getRandom().nextBoolean() ? 1 : -1;
        toOthers(sl, from, NOBODY.scale(1.02f * tall(from)).lifetime(18).fade(0, 9).color(0xFFE8ECF2).key(0, pose().frame(1)).key(18, pose().right(side * 1.9f * wide(from)).forward(0.5f).roll(side * 14).up(0.25f), ModelFx.Ease.OUT), from.position(), from.yBodyRot);
        before(sl, from, NOBODY.scale(0.9f).lifetime(14).fade(1, 8).during(0, 0, pose().forward(1.7f).up(-1.45f).right(side * 0.5f)).during(0, 14, pose().forward(2.8f).right(side * 2.4f), ModelFx.Ease.OUT));
        for (int i = 0; i < 3; i++) ParticleShapes.spawn(sl, RIPPLE.color(tint(210, GREY)).endColor(tint(0, GREY)).endSize(0.6f), chest(from).add(right.scale(side * 0.5 * i)), SpellFx.jitter(0.02));
        if (may(sl, from, "mist_heard", 24)) play(sl, from.position(), "letter_4", 0.4f, 1.3f);
    }

    // --- 5 Primordial Hunger

    private static final int EMBER = 0xD07A4A;

    private static void bites(ServerLevel sl, LivingEntity target) {
        double h = target.getBbHeight();
        float w = 1.12f * Mth.clamp(wide(target), 0.8f, 4);
        ModelFx maw = MAW.scale(w, 1.55f * Math.max(tall(target), 0.75f * wide(target)), w).lifetime(44).fade(0, 8)
                .key(0, pose().frame(0).up(-0.35f)).key(4, pose().frame(2).up(0), ModelFx.Ease.OUT).key(7, pose()).key(10, pose().frame(4), ModelFx.Ease.IN).key(12, pose().scale(1.1f), ModelFx.Ease.OUT)
                .key(16, pose().scale(1f)).key(20, pose().frame(2.9f), ModelFx.Ease.OUT).key(23, pose().frame(4), ModelFx.Ease.IN).key(27, pose().frame(3f), ModelFx.Ease.OUT).key(30, pose().frame(4), ModelFx.Ease.IN)
                .key(33, pose()).key(44, pose().up((float) (-h * 1.1)).scale(0.8f), ModelFx.Ease.IN);
        toOthers(sl, target, maw, target.position(), sl.getRandom().nextFloat() * 360);
        before(sl, target, MAW.scale(2.7f, 1.05f, 2.7f).lifetime(20).fade(1, 6).during(0, 0, pose().up(-2.4f).frame(0)).during(0, 5, pose().up(-1.75f).frame(2), ModelFx.Ease.OUT).during(7, 10, pose().frame(2.8f), ModelFx.Ease.IN).during(12, 20, pose().up(-3.4f), ModelFx.Ease.IN));
        ParticleShapes.model(sl, RING_VOID_FLAT.color(tint(235, 0xA0441C)).scale(4.4f * wide(target)).lifetime(44).fade(2, 12).key(0, pose().scale(0.2f)).key(6, pose().scale(1f), ModelFx.Ease.OUT), target.position().add(0, 0.04, 0), 0, 0, 0);
        for (int bite : new int[]{10, 23, 30}) Later.run(sl, bite, () -> {
            if (target.level() != sl) return;
            Vec3 at = target.position();
            if (bite == 10) flatRing(sl, RING_SHOCK_FLAT.color(tint(235, EMBER)), at, 2.8 * wide(target), 12, 0);
            for (int i = 0; i < 5; i++) ParticleShapes.spawn(sl, sparkOf(Heaven.MIXED).color(0xFFFFB070).size(0.12f), at.add(0, h * (0.8 + 0.1 * i), 0).add(SpellFx.jitter(0.5)), SpellFx.jitter(0.12).add(0, 0.22, 0));
        });
    }

    // --- 6 Supernova Dominator

    private static final int FLARE = 0xFFC050;
    private static final double STAR_REACHES = GreatOldOnes.STAR_WITHIN;

    private static void swallowsItself(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "supernova");
        float k = signSize(target);
        Vec3 breast = new Vec3(0, target.getBbHeight() * 0.62, 0);
        int swells = ticks * 2 / 3, falls = ticks - 4;
        float ahead = Math.max(0.42f, target.getBbWidth() * 0.6f) + 0.75f * k;                       // it comes out of the envelope, so it burns before it
        showOn(sl, target, STAR.tag(tag).scale(1.05f * k).lifetime(ticks + 1).spin(11f).aura(tint(140, FLARE), 0.12f, 4).during(0, 0, pose().forward(ahead))
                .key(0, pose().scale(0.1f)).key(7, pose().scale(0.62f), ModelFx.Ease.OUT_BACK).key(swells, pose().scale(1f), ModelFx.Ease.IN_OUT).key(falls, pose().scale(0.22f), ModelFx.Ease.IN).key(ticks, pose().scale(0.3f)), breast);
        for (int i = 0; i < 2; i++)
            showOn(sl, target, DISC.tag(tag).scale((1.9f - 0.5f * i) * k).lifetime(ticks + 1).fade(4, 1).spin(i == 0 ? 15f : -11f).during(0, 0, pose().forward(ahead)).key(0, pose().scale(1.5f).roll(i == 0 ? 20 : -34).pitch(14)).key(swells, pose().scale(1f), ModelFx.Ease.OUT)
                    .key(ticks, pose().scale(0.1f), ModelFx.Ease.IN), breast);
        ParticleShapes.modelOn(sl, RING_SHOCK_FLAT.tag(tag).color(tint(225, FLARE)).scale((float) STAR_REACHES * 2).lifetime(ticks + 1).fade(3, 1).spin(1.5f).key(0, pose()).key(ticks, pose().scale(0.08f), ModelFx.Ease.IN_OUT), target, new Vec3(0, 0.06, 0), 0, 0, 0);      // so far it will reach
        ParticleShapes.modelOn(sl, RING_THIN_FLAT.tag(tag).color(tint(200, 0xFFE9A0)).scale((float) STAR_REACHES * 2).lifetime(ticks + 1).fade(3, 1), target, new Vec3(0, 0.05, 0), 0, 0, 0);
        before(sl, target, STAR.tag(tag).scale(0.16f).lifetime(ticks).spin(11f).during(0, 0, pose().forward(1.4f).up(-0.62f).scale(0.2f)).during(0, swells, pose().scale(1f), ModelFx.Ease.OUT).during(swells, falls, pose().scale(0.3f), ModelFx.Ease.IN));
        Later.times(sl, 2, 4, Math.max(1, (ticks - 4) / 4), i -> {
            if (!here(sl, target)) return;
            Vec3 at = chest(target);
            for (int n = 0; n < 2; n++) {                                                         // light falls into it
                Vec3 from = at.add(SpellFx.jitter(1).normalize().multiply(3.2 * k, 1.6 * k, 3.2 * k));
                ParticleShapes.slashBetween(sl, THREAD.color(n == 0 ? 0xFFFFE9A0 : 0xFFE08AFF).width(0.07f).lifetime(6).sweep(4), from, at);
            }
        });
    }

    private static void goesOff(ServerLevel sl, LivingEntity target) {
        ParticleShapes.clearModels(sl, target, TAG + "supernova");
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0), feet = target.position();
        float far = (float) STAR_REACHES;
        toOthers(sl, target, STAR.scale(1f).lifetime(13).fade(0, 6).spin(20f).aura(0x90FFE9A0, 0.3f, 4).key(0, pose().scale(0.6f)).key(4, pose().scale(3.4f), ModelFx.Ease.OUT).key(13, pose().scale(1.2f), ModelFx.Ease.IN), at, 0);
        for (int i = 0; i < 2; i++)
            toOthers(sl, target, SPIKES.scale(1f).delay(i * 2).lifetime(14 - i * 3).fade(0, 6).spin(i == 0 ? 3f : -5f).key(0, pose().scale(0.5f).roll(i * 47)).key(6, pose().scale(i == 0 ? 3.3f : 2.4f), ModelFx.Ease.OUT).key(14, pose().scale(i == 0 ? 3.7f : 2.7f)), at, i * 80);
        facesOthers(sl, target, CORONA.color(0xFFFFE0A0).scale(3.3f).lifetime(18).fade(0, 10).key(0, pose().scale(0.2f)).key(5, pose().scale(1f).roll(14), ModelFx.Ease.OUT).key(18, pose().scale(1.15f).roll(26)), at);
        for (int i = 0; i < 2; i++) ParticleShapes.model(sl, SHARDS.scale(1f).delay(i).lifetime(26).fade(0, 12).spin(i == 0 ? 7f : -5f).key(0, pose().scale(0.3f).pitch(i * 26)).key(20, pose().scale(i == 0 ? 4.4f : 3f), ModelFx.Ease.OUT), at, i * 11, 0, 0);
        toOthers(sl, target, DISC.scale(1f).lifetime(30).fade(1, 20).spin(6f).key(0, pose().scale(0.6f)).key(26, pose().scale(5.6f), ModelFx.Ease.OUT), at, 0);
        flatRing(sl, RING_SHOCK_FLAT.color(tint(250, FLARE)), feet, far, 14, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(240, 0xFFFFFF)), feet, far, 11, 2);
        ParticleShapes.burst(sl, sparkOf(Heaven.GOLD).size(0.2f), at, 18, 0.2, 0.75);
        ParticleShapes.burst(sl, MOTE.color(0xFFE0A0FF).endColor(0x00603090).size(0.16f), at, 10, 0.1, 0.45);
    }

    // --- 7 Monarch of Decay

    private static final int MOULD = 0xAEB44E;

    private static void grasps(ServerLevel sl, LivingEntity target) {
        float w = Mth.clamp(wide(target), 0.8f, 4), h = Math.max(tall(target), 0.7f * w), high = 38 / 16f * h;
        wears(sl, target, closes(ROT_HAND.scale(1.6f * w, 1.42f * h, 1.6f * w).lifetime(58).fade(0, 6), -1.5f * high, 0.12f * w, 0), 0);
        before(sl, target, closes(ROT_HAND.scale(0.62f).lifetime(26).fade(1, 6), -2.6f, 2.2f, -1.7f).during(0, 0, pose().yaw(180)));
        Vec3 feet = target.position();
        ParticleShapes.model(sl, RING_VOID_FLAT.color(tint(235, 0x6E741E)).scale(4.8f * w).lifetime(64).fade(2, 18).key(0, pose().scale(0.2f)).key(14, pose().scale(1f), ModelFx.Ease.OUT), feet.add(0, 0.04, 0), 0, 0, 0);
        for (int i = 0; i < 6; i++) ParticleShapes.spawn(sl, EverlastingFxForms.CHIP.color(0xFF7A6A3C).endColor(0xFF3C3416), feet.add(SpellFx.jitter(0.7 * w)).add(0, 0.2, 0), SpellFx.jitter(0.12).add(0, 0.3, 0));
        Later.times(sl, 15, 6, 6, i -> {
            if (!here(sl, target)) return;
            for (int n = 0; n < 2; n++) ParticleShapes.spawn(sl, MOTE.color(tint(255, MOULD)).endColor(0x00505A18).size(0.13f), chest(target).add(SpellFx.jitter(0.9 * w)), SpellFx.jitter(0.02).add(0, 0.03, 0));
        });
    }

    /** Up out of the ground, open; round it; tighter; and down again. */
    private static ModelFx closes(ModelFx hand, float under, float ahead, float up) {
        return hand.during(0, 0, pose().forward(ahead).up(under)).during(0, 8, pose().up(up), ModelFx.Ease.OUT).during(10, 16, pose().frame(2), ModelFx.Ease.IN).during(22, 26, pose().frame(3).scale(0.96f), ModelFx.Ease.OUT)
                .during(30, 34, pose().frame(2.3f), ModelFx.Ease.IN_OUT).during(36, 39, pose().frame(3), ModelFx.Ease.IN).during(46, 58, pose().up(under), ModelFx.Ease.IN);
    }

    // --- 8 High-Dimensional Overseer

    private static final int GLASS = 0xA0E4F4;

    private static void flattens(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "overseer");
        boolean stands = upright(target);
        float size = 1.08f, turns = 4.5f;
        int flat = 13, back = ticks - 8;
        ModelFx box = round(target, BOX, size).tag(tag).lifetime(ticks + 4).fade(1, 4).aura(tint(70, GLASS), 0.04f, 3)
                .during(0, 0, pose().scale(1.7f)).during(0, 5, pose().scale(1f), ModelFx.Ease.OUT).during(5, flat, pose().frame(3), ModelFx.Ease.IN).during(back, ticks + 2, pose().frame(0), ModelFx.Ease.OUT)
                .during(flat, back, pose().yaw(turns * (back - flat)));
        wears(sl, target, box, 0);
        float high = target.getBbHeight() / (stands ? 1.95f : 1.18f) * 0.98f;
        wears(sl, target, (stands ? DRAWING : DRAWING_BEAST).tag(tag).scale(stands ? 1.08f * Mth.clamp(wide(target), 0.8f, 4) : high * 1.1f, high, 1f).delay(flat - 2).lifetime(Math.max(2, back - flat + 4)).fade(2, 2)
                .during(2, back - flat + 2, pose().yaw(turns * (back - flat))), 0.02);
        if (!HiddenBody.isHidden(target)) Later.run(sl, flat - 1, () -> {                               // there is only the drawing now
            if (here(sl, target) && !HiddenBody.isHidden(target)) HiddenBody.hide(target, Math.max(1, back - flat + 2));
        });
        float eye = 0.95f * signSize(target);
        ModelFx looks = EYE_GLASS.tag(tag).scale(eye).lifetime(ticks).fade(3, 6).aura(tint(80, GLASS), 0.04f, 3).during(0, 0, pose().up(1.6f).scale(0.3f)).during(0, 8, pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK);
        for (int t = 14; t + 20 < ticks; t += 20) looks = looks.during(t, t + 20, pose().up(t / 20 % 2 == 0 ? 0.12f : 0), ModelFx.Ease.IN_OUT);
        showOn(sl, target, looks, over(target, 0.62 * eye));
        before(sl, target, EYE_GLASS.tag(tag).scale(3.3f).lifetime(ticks).fade(4, 6).during(0, 0, pose().forward(8f).up(3.4f)).during(0, 10, pose().forward(5f).up(2.1f), ModelFx.Ease.OUT));
        flatRing(sl, RING_THIN_FLAT.color(tint(230, GLASS)), target.position(), 2 * wide(target), 12, 0);
        for (int i = 0; i < 3; i++) {                                                             // length, breadth, depth: lines that are drawn through it
            Vec3 way = i == 0 ? new Vec3(1, 0, 0) : i == 1 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0), at = chest(target);
            ParticleShapes.slashBetween(sl, THREAD.color(tint(255, GLASS)).width(0.08f).delay(2 + i * 4).lifetime(10).sweep(3), at.subtract(way.scale(2.4)), at.add(way.scale(2.4)));
        }
    }

    // --- 9 Goddess of Fate

    private static final int FORTUNE = 0xF4DC90, FATE_RED = 0xC23A48;

    private static void breaksTheWheel(ServerLevel sl, LivingEntity target, int ticks) {
        String tag = only(sl, target, "fate");
        float k = Mth.clamp((float) Math.sqrt(tall(target) * wide(target)), 0.8f, 2.6f);
        wears(sl, target, WHEEL.scale(1.35f * k).lifetime(54).fade(2, 10).aura(tint(70, FORTUNE), 0.05f, 3)
                .during(0, 0, pose().forward(-0.85f * k).up(1f).scale(0.3f)).during(0, 7, pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK).during(2, 24, pose().roll(-600), ModelFx.Ease.OUT)
                .during(24, 26, pose().frame(1).roll(-592)).during(28, 34, pose().frame(2), ModelFx.Ease.OUT_BACK).during(28, 34, pose().roll(-612), ModelFx.Ease.OUT).during(42, 54, pose().up(-1.6f), ModelFx.Ease.IN), target.getBbHeight() * 0.86);
        ModelFx thread = round(target, WOUND, 1.04f).tag(tag).delay(18).lifetime(Math.max(20, ticks - 18)).fade(3, 10).aura(tint(60, FATE_RED), 0.03f, 2)
                .during(0, 0, pose().yaw(-260).up(0.5f)).during(0, 12, pose().yaw(0).up(0), ModelFx.Ease.OUT).during(8, 14, pose().frame(1), ModelFx.Ease.IN);
        wears(sl, target, thread, 0.05);
        float small = 0.44f * signSize(target);
        ModelFx sign = WHEEL.tag(tag).scale(small).delay(44).lifetime(Math.max(10, ticks - 44)).fade(4, 10).key(0, pose().frame(2).roll(12));                                  // what is left of it hangs over the head and swings
        for (int i = 1; i * 25 + 44 < ticks && i < 16; i++) sign = sign.key(i * 25, pose().roll(i % 2 == 0 ? 14 : -26), ModelFx.Ease.IN_OUT);
        showOn(sl, target, sign, over(target, 1.1 * small));
        before(sl, target, WHEEL.scale(0.5f).lifetime(44).fade(3, 8).during(0, 0, pose().forward(2.4f).up(0.9f)).during(0, 24, pose().roll(-600), ModelFx.Ease.OUT).during(28, 34, pose().frame(2), ModelFx.Ease.OUT_BACK));
        Later.run(sl, 28, () -> {
            if (!here(sl, target)) return;
            Vec3 at = target.position().add(0, target.getBbHeight() * 0.86, 0).subtract(Vec3.directionFromRotation(0, target.yBodyRot).scale(0.85 * k));
            ParticleShapes.burst(sl, sparkOf(Heaven.GOLD).color(tint(255, FORTUNE)).size(0.14f), at, 8, 0.15, 0.35);
            ParticleShapes.burst(sl, sparkOf(Heaven.SILVER).size(0.14f), at, 8, 0.15, 0.35);
        });
    }

    // --- 10 Inextinguishable Ravings

    private static void speaksFromTheDoor(ServerLevel sl, LivingEntity target) {
        float k = 0.82f * Mth.clamp((float) Math.sqrt(tall(target) * wide(target)), 0.8f, 2.6f);
        int stays = 68;
        Vec3 look = Vec3.directionFromRotation(0, target.yBodyRot), at = target.position().subtract(look.scale(target.getBbWidth() / 2 + 1.05 * k)).add(0, 0.85 * k, 0);                       // it stands on nothing
        float yaw = target.yBodyRot;
        for (ModelFx piece : new ModelFx[]{DOOR_FRAME.aura(tint(50, LILAC), 0.05f, 3), DOOR_BEYOND, DOOR_LEAVES}) {
            piece = piece.scale(k).lifetime(stays).fade(4, 10).key(0, pose().up(-3.2f * k)).key(10, pose().up(0), ModelFx.Ease.OUT);
            if (piece.isSmooth()) piece = piece.key(12, pose()).key(24, pose().frame(3.4f), ModelFx.Ease.OUT_BACK).key(stays - 14, pose()).key(stays - 4, pose().frame(0), ModelFx.Ease.IN);
            toOthers(sl, target, piece, at, yaw);
        }
        ModelFx lips = DOOR_LIPS.scale(k).delay(19).lifetime(stays - 30).fade(4, 5).key(0, pose().frame(0));
        for (int t = 3, n = 0; t < stays - 34; t += 4, n++) lips = lips.key(t, pose().frame(n % 2 == 0 ? 2.8f - n % 3 * 0.6f : 0.5f), ModelFx.Ease.IN_OUT);
        toOthers(sl, target, lips, at, yaw);
        Vec3 mouth = at.add(0, 25 / 16.0 * k, 0).add(look.scale(0.3 * k));
        for (int i = 0; i < 3; i++) {                                                             // three things move in
            fliesInto(sl, word(i, i == 1 ? VOICE : LILAC).scale(0.62f * signSize(target)), mouth.add(SpellFx.jitter(0.25)), target, 26 + i * 8, 7);
            int knock = i;
            Later.run(sl, 33 + i * 8, () -> {
                if (!here(sl, target)) return;
                flatRing(sl, RING_SOUND_FLAT.color(tint(230, knock == 1 ? VOICE : LILAC)), target.position(), (1.6 + 0.7 * knock) * wide(target), 14, 0);
                ParticleShapes.burst(sl, GLYPHS.color(knock == 1 ? VOICE : LILAC).size(0.12f), brow(target), 5, 0.04, 0.14);
            });
        }
        scriptRing(sl, target.position(), 2.4 * wide(target), 0.4f, tint(230, LILAC), 46, 8);
        before(sl, target, MOUTH.color(tint(235, LILAC)).scale(1.1f).delay(16).lifetime(40).fade(5, 8).during(0, 0, pose().forward(3.6f).up(0.5f)).during(2, 7, pose().frame(2.6f)).during(8, 13, pose().frame(0.4f)).during(14, 19, pose().frame(3)).during(22, 30, pose().frame(0)));
        play(sl, target.position(), "letter_10", 1.5f, 1f);
    }

    // =========================
    // Borrowed Thought
    // =========================

    /** What is worn is sent anew every so many ticks, each piece going on where the last one is by then. */
    private static final int STEADY = 100, OVERLAP = 5;
    private static final float FIRE_TURNS = 1.4f;

    private record Worn(GreatOldOne of, int run) {}

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    static void aspect(ServerLevel sl, LivingEntity caster, GreatOldOne of, int ticks) {
        int run = ++runs, rgb = of.rgb();
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, caster, HALO_TAG + turn);
        WORN.put(caster.getUUID(), new Worn(of, run));
        play(sl, caster.position(), "aspect", 1.2f, 1f);
        flatRing(sl, RING_SCRIPT_FLAT.color(tint(235, rgb)), caster.position(), 2.6 * wide(caster), 20, 0);
        flatRing(sl, RING_THIN_FLAT.color(tint(220, rgb)), caster.position(), 3.4 * wide(caster), 24, 5);
        ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)).size(0.13f), brow(caster), 10, 0.05, 0.18);
        before(sl, caster, sigil(of).scale(1.5f).lifetime(18).fade(3, 8).during(0, 0, pose().forward(7f).up(0.4f)).during(0, 18, pose().forward(3.2f).scale(1.4f), ModelFx.Ease.IN));      // it comes at them, and is in their head
        Later.repeat(sl, 20, ticks, t -> {
            Worn worn = WORN.get(caster.getUUID());
            if (worn == null || worn.run != run) return false;
            if (!caster.isAlive() || !(caster.level() instanceof ServerLevel here)) {
                WORN.remove(caster.getUUID());
                return false;
            }
            if (t % STEADY == 0) {
                int turn = t / STEADY % 2;
                halo(here, caster, of, HALO_TAG + turn, t, Math.min(STEADY, ticks - t) + OVERLAP);
                Later.run(here, 1, () -> ParticleShapes.clearModels(here, caster, HALO_TAG + (1 - turn)));
            }
            breathes(here, caster, of, t);
            return true;
        });
    }

    /** The sigil behind the head, its fire, and what else of that mind shows on them. */
    private static void halo(ServerLevel sl, LivingEntity who, GreatOldOne of, String tag, int since, int ticks) {
        boolean first = since == 0;
        float size = 0.86f * (upright(who) ? tall(who) : signSize(who)), back = -0.4f * tall(who);
        double low = -0.2 * tall(who);
        ModelFx sigil = sigil(of).tag(tag).scale(size).lifetime(ticks).fade(first ? 4 : 0, 4).aura(tint(120, of.rgb()), 0.05f, 3).during(0, 0, pose().forward(back));
        ModelFx fire = HALO_FIRE.color(tint(235, of.rgb())).tag(tag).scale(size * 1.04f).lifetime(ticks).fade(first ? 4 : 0, 4).during(0, 0, pose().forward(back - 0.03f).roll(since * FIRE_TURNS)).during(0, ticks, pose().roll((since + ticks) * FIRE_TURNS));
        if (first) {
            sigil = sigil.during(0, 0, pose().scale(2.6f).forward(back - 1.6f)).during(0, 12, pose().scale(1f).forward(back), ModelFx.Ease.OUT_BACK);
            fire = fire.during(8, 8, pose().scale(0.6f)).during(8, 18, pose().scale(1f), ModelFx.Ease.OUT_BACK);
        }
        for (ModelFx piece : new ModelFx[]{sigil, fire}) {
            if (upright(who)) ParticleShapes.modelOnHead(sl, piece, who, low, 0, 0, 0);
            else wears(sl, who, piece.during(0, 0, pose().forward(0)), who.getBbHeight() + 0.55 * size);
        }
        body(sl, who, of, tag, since, ticks, first);
    }

    private static ModelFx stays(ModelFx model, String tag, int ticks, boolean first) { return model.tag(tag).lifetime(ticks).fade(first ? 8 : 0, 4); }

    /** What each of the ten does to the body it thinks with. All of it stands low or behind: they have to see where they go. */
    private static void body(ServerLevel sl, LivingEntity who, GreatOldOne of, String tag, int since, int ticks, boolean first) {
        float w = Mth.clamp(wide(who), 0.8f, 4);
        double h = who.getBbHeight();
        switch (of.id()) {
            case "circle" -> {
                ParticleShapes.modelOnTurning(sl, stays(SNAKE, tag, ticks, first).scale(0.98f * w).spin(-3f), who, new Vec3(0, h * 0.13, 0), since * -3f, 0, 0);
                ParticleShapes.modelOnTurning(sl, stays(RING_SCRIPT_FLAT, tag, ticks, first).color(tint(190, SILVER)).scale(3f * w).spin(1.5f), who, new Vec3(0, 0.05, 0), since * 1.5f, 0, 0);
            }
            case "depravity" -> {
                for (int i = 0; i < 3; i++) {                                                     // they grow where its bearer stands, and breathe
                    ModelFx bud = swings(stays(BUD, tag, ticks, first).scale(0.62f * w), ticks, 25, 0.35f + 0.1f * i, 1f).during(0, 0, pose().forward(i == 0 ? -0.78f * w : 0.36f * w).right((i == 0 ? 0 : i == 1 ? 0.78f : -0.78f) * w));
                    ParticleShapes.modelOnTurning(sl, bud, who, Vec3.ZERO, 0, 0, 0);
                }
            }
            case "desire" -> {
                ParticleShapes.modelOnTurning(sl, swings(stays(round(who, ROOTS, 0.86f), tag, ticks, first), ticks, 25, 1.75f, 2f), who, Vec3.ZERO, 0, 0, 0);
                ParticleShapes.modelOnTurning(sl, BLOSSOM.color(0xFFF0A0DC).tag(tag).scale(1.15f * w).lifetime(ticks).fade(first ? 8 : 0, 4).key(0, pose().frame(2.4f)).key(ticks / 2, pose().frame(3), ModelFx.Ease.IN_OUT).key(ticks, pose().frame(2.4f), ModelFx.Ease.IN_OUT), who, new Vec3(0, 0.03, 0), 0, 0, 0);
            }
            case "mist" -> {
                ParticleShapes.modelOnTurning(sl, stays(FOG, tag, ticks, first).color(tint(200, 0xE6EAF0)).scale(0.95f * w).spin(0.9f), who, Vec3.ZERO, since * 0.9f, 0, 0);
                wears(sl, who, stays(NOBODY, tag, ticks, first).color(tint(170, 0xE8ECF2)).scale(1.08f * tall(who)).during(0, 0, pose().forward(-0.42f * w)).during(0, ticks / 2, pose().right(0.22f).roll(3), ModelFx.Ease.IN_OUT)
                        .during(ticks / 2, ticks, pose().right(0).roll(0), ModelFx.Ease.IN_OUT), 0.05);
            }
            case "hunger" -> ParticleShapes.modelOnTurning(sl, swings(stays(MAW, tag, ticks, first).scale(0.95f * w, 0.5f * tall(who), 0.95f * w), ticks, 10, 1.1f, 2.2f), who, new Vec3(0, -0.02, 0), 0, 0, 0);
            case "supernova" -> {
                ParticleShapes.modelOnTurning(sl, stays(DISC, tag, ticks, first).scale(1.7f * w).spin(6f), who, new Vec3(0, h * 0.1, 0), since * 6f, 0, 0);
                ParticleShapes.modelOnTurning(sl, stays(SHARDS, tag, ticks, first).scale(0.95f * w).spin(-4f), who, new Vec3(0, h * 0.3, 0), since * -4f, 0, 0);
            }
            case "decay" -> {
                for (int side = -1; side <= 1; side += 2) {                                       // two hands hold the ground open for them
                    ModelFx hand = stays(ROT_HAND, tag, ticks, first).scale(0.58f * w).key(0, pose().right(side * 1.0f * w).forward(-0.25f).yaw(side * 74).frame(0.2f)).key(ticks / 2, pose().frame(1.1f), ModelFx.Ease.IN_OUT).key(ticks, pose().frame(0.2f), ModelFx.Ease.IN_OUT);
                    ParticleShapes.modelOnTurning(sl, side > 0 ? hand : hand.mirrored(), who, new Vec3(0, -0.1, 0), 0, 0, 0);
                }
                ParticleShapes.modelOnTurning(sl, stays(RING_VOID_FLAT, tag, ticks, first).color(tint(215, 0x6E741E)).scale(3.2f * w), who, new Vec3(0, 0.04, 0), 0, 0, 0);
            }
            case "overseer" -> wears(sl, who, stays(round(who, BOX, 1.1f), tag, ticks, first).key(0, pose().frame(0)).key(ticks / 2, pose().frame(1.3f), ModelFx.Ease.IN_OUT).key(ticks, pose().frame(0), ModelFx.Ease.IN_OUT).spin(1.8f).rotated(since * 1.8f, 0, 0), 0);
            case "fate" -> {
                for (int i = 0; i < 3; i++) {
                    float turned = i * 120 + since * 3.6f;
                    ModelFx needle = stays(NEEDLE, tag, ticks, first).scale(0.95f * signSize(who)).aura(tint(110, FORTUNE), 0.04f, 3).pivot(8, 8, 8 + 0.95f * w * 16 / (0.95f * signSize(who))).spin(3.6f);
                    ParticleShapes.modelOnTurning(sl, needle.key(0, pose().up(0.12f * (i - 1))).key(ticks / 2, pose().up(-0.12f * (i - 1)), ModelFx.Ease.IN_OUT).key(ticks, pose().up(0.12f * (i - 1)), ModelFx.Ease.IN_OUT), who, new Vec3(0, h * 0.36, 0), turned, 0, 0);
                }
                ParticleShapes.modelOnTurning(sl, stays(RING_THIN_FLAT, tag, ticks, first).color(tint(200, FATE_RED)).scale(2 * 0.98f * w), who, new Vec3(0, h * 0.36, 0), 0, 0, 0);       // the thread they draw round them
            }
            default -> {
                for (int side = -1; side <= 1; side += 2) {                                       // a second and a third mouth, at both ears
                    ModelFx mouth = talks(MOUTH.color(tint(240, side < 0 ? VOICE : LILAC)).tag(tag).scale(0.5f * signSize(who)), sl.getRandom(), ticks, first).during(0, 0, pose().right(side * 0.62f * tall(who)).forward(0.12f).yaw(side * 24));
                    if (upright(who)) ParticleShapes.modelOnHead(sl, mouth, who, -0.42 * tall(who), 0, 0, 0);
                    else wears(sl, who, mouth, h * 0.9);
                }
            }
        }
    }

    /** Once a second while it lasts. */
    private static void breathes(ServerLevel sl, LivingEntity who, GreatOldOne of, int t) {
        int rgb = of.rgb();
        Vec3 look = Vec3.directionFromRotation(0, who.yBodyRot);
        ParticleShapes.spawn(sl, GLYPHS.color(tint(255, rgb)).size(0.1f), head(who).subtract(look.scale(0.7)).add(SpellFx.jitter(0.7)), new Vec3(0, 0.03, 0));
        switch (of.id()) {
            case "depravity" -> flatRing(sl, RING_THIN_FLAT.color(tint(170, BLOOD)), who.position(), 3.2, 18, 0);
            case "desire" -> ParticleShapes.spawn(sl, PETAL.color(0xFFFFB4E6), who.position().add(SpellFx.jitter(1)).add(0, 1.6, 0), SpellFx.jitter(0.03));
            case "supernova" -> flatRing(sl, RING_SHOCK_FLAT.color(tint(170, FLARE)), who.position(), GreatOldOnes.CORONA_WITHIN, 16, 0);
            case "decay" -> ParticleShapes.spawn(sl, MOTE.color(tint(255, MOULD)).endColor(0x00505A18).size(0.12f), who.position().add(SpellFx.jitter(1.2)).add(0, 0.4, 0), new Vec3(0, 0.03, 0));
            case "ravings" -> {
                if (t % 40 == 0) flatRing(sl, RING_SOUND_FLAT.color(tint(150, LILAC)), who.position(), 2.2, 18, 0);
            }
            default -> {}
        }
    }

    static void acts(ServerLevel sl, LivingEntity caster, LivingEntity on, GreatOldOne of) {
        int rgb = of.rgb();
        switch (of.id()) {
            case "circle" -> undone(sl, caster);
            case "depravity" -> {                                                                 // a small flower under each of them, and warmth
                ParticleShapes.model(sl, BLOSSOM.color(0xFFFF9A94).scale(1.05f * wide(on)).lifetime(20).fade(1, 8).key(0, pose().frame(0.5f).scale(0.3f)).key(8, pose().frame(3).scale(1f), ModelFx.Ease.OUT), on.position().add(0, 0.04, 0), sl.getRandom().nextFloat() * 360, 0, 0);
                if (on != caster) ParticleShapes.slashBetween(sl, THREAD.color(tint(200, BLOOD)).width(0.06f).lifetime(12).sweep(6), chest(caster).add(0, -0.3, 0), chest(on));
                ParticleShapes.spawn(sl, PETAL.color(0xFFFF7A74), brow(on), new Vec3(0, 0.05, 0));
            }
            case "desire" -> {
                float small = 0.3f * signSize(on);
                ParticleShapes.slashBetween(sl, THREAD.color(tint(235, ROSE)).width(0.08f).lifetime(14).sweep(6), chest(on), chest(caster).add(0, -0.35, 0));                          // the line it hangs on
                showOn(sl, on, HOOK.scale(small).lifetime(19).fade(2, 5).key(0, pose().up(0.9f).roll(-10)).key(7, pose().up(0).roll(8), ModelFx.Ease.OUT_BACK).key(14, pose().roll(-6), ModelFx.Ease.IN_OUT).key(19, pose().up(0.5f), ModelFx.Ease.IN), over(on, 0.3));
                ParticleShapes.spawn(sl, RIPPLE.color(tint(220, ROSE)).endColor(tint(0, ROSE)), chest(on));
            }
            case "mist" -> notThisOne(sl, caster);
            case "hunger" -> {
                if (!may(sl, on, "hunger", 8)) return;
                float k = 0.62f * signSize(on);
                wears(sl, on, MAW.scale(k * Mth.clamp(wide(on), 0.8f, 3), k, k * Mth.clamp(wide(on), 0.8f, 3)).lifetime(18).fade(1, 4).key(0, pose().frame(0.6f).pitch(180).up(1.1f)).key(5, pose().frame(2).up(0.45f), ModelFx.Ease.OUT)
                        .key(8, pose().frame(4).up(0.05f), ModelFx.Ease.IN).key(10, pose().scale(1.1f)).key(12, pose().scale(1f)).key(18, pose().up(1.5f).scale(0.6f), ModelFx.Ease.IN), on.getBbHeight() + 0.3 * k);                                   // from above, over the head
                Later.run(sl, 8, () -> {
                    if (!here(sl, on) || !here(sl, caster)) return;
                    ParticleShapes.burst(sl, sparkOf(Heaven.MIXED).color(0xFFFFB070).size(0.12f), brow(on), 6, 0.06, 0.24);
                    ParticleShapes.slashBetween(sl, THREAD.color(tint(235, EMBER)).width(0.12f).taper(SlashFx.Taper.COMET).lifetime(12).sweep(6), chest(on), chest(caster).add(0, -0.3, 0));
                });
            }
            case "supernova" -> {
                Vec3 from = chest(caster).add(0, -0.25, 0), to = chest(on);
                Vec3 way = to.subtract(from).normalize();
                ParticleShapes.slashBetween(sl, LINE_THUNDER.color(tint(235, FLARE)).width(0.42f).lifetime(9).sweep(3), from.add(way.scale(0.9)), to);
                showOn(sl, on, SPIKES.scale(0.42f * signSize(on)).delay(2).lifetime(11).fade(0, 5).spin(6f).key(0, pose().scale(0.2f).forward(0.4f * wide(on))).key(4, pose().scale(1f), ModelFx.Ease.OUT), to.subtract(on.position()));
                ParticleShapes.burst(sl, sparkOf(Heaven.GOLD).size(0.12f), brow(on), 3, 0.05, 0.18);
            }
            case "decay" -> {
                if (!may(sl, on, "decay", 12)) return;
                float w = Mth.clamp(wide(on), 0.8f, 4), h = Math.max(tall(on), 0.7f * w);
                wears(sl, on, closes(ROT_HAND.scale(0.72f * w, 0.62f * h, 0.72f * w).lifetime(40).fade(0, 10), -1.5f * h, -0.1f, 0), 0);                                     // whoever touched them is touched
                for (int i = 0; i < 4; i++) ParticleShapes.spawn(sl, MOTE.color(tint(255, MOULD)).endColor(0x00505A18).size(0.13f), chest(on).add(SpellFx.jitter(0.5)), SpellFx.jitter(0.04).add(0, 0.04, 0));
                if (may(sl, on, "decay_heard", 30)) play(sl, on.position(), "letter_7", 0.4f, 1.25f);
            }
            case "ravings" -> {                                                                   // what they said comes out of them once more
                voiceRings(sl, caster, LILAC & 0xFFFFFF, false);
                float yaw = caster.getYRot();
                for (int side = -1; side <= 1; side += 2)
                    toOthers(sl, caster, RING_SOUND.color(tint(210, side < 0 ? VOICE : LILAC)).scale(1.4f).delay(2).lifetime(12).fade(1, 7).key(0, pose().right(side * 0.62f).scale(0.2f).yaw(side * 24)).key(12, pose().forward(1.7f).right(side * 1.3f).scale(1f), ModelFx.Ease.OUT), mouth(caster), yaw);
            }
            default -> showOn(sl, on, (of.id().equals("fate") ? NEEDLE : EYE_GLASS).scale(0.6f).lifetime(18).fade(2, 6).aura(tint(110, rgb), 0.05f, 3).key(0, pose().scale(0.3f)).key(6, pose().scale(1f), ModelFx.Ease.OUT_BACK), over(on, 0.4));
        }
    }

    /** That blow never was: everything runs backward for a moment, and they stand there as they were. */
    private static void undone(ServerLevel sl, LivingEntity caster) {
        float w = Mth.clamp(wide(caster), 0.8f, 4);
        double h = caster.getBbHeight();
        Vec3 feet = caster.position();
        for (int i = 0; i < 3; i++)
            wears(sl, caster, SNAKE.aura(tint(90, SILVER), 0.06f, 3).scale(1.1f * w).delay(i * 3).lifetime(22).fade(1, 7).key(0, pose().scale(1.7f - 0.2f * i).yaw(420)).key(14, pose().scale(1f).yaw(0), ModelFx.Ease.IN).key(22, pose().scale(1.15f)), h * (0.15 + 0.35 * i));
        ParticleShapes.model(sl, HANDS.unshaded().scale(3.4f * w).lifetime(34).fade(2, 10).key(0, pose()).key(22, pose().yaw(-900), ModelFx.Ease.IN_OUT), feet.add(0, 0.14, 0), 0, 0, 0);
        ParticleShapes.model(sl, RING_SCRIPT_FLAT.color(tint(245, SILVER)).scale(6.4f * w).lifetime(34).fade(1, 10).key(0, pose()).key(22, pose().yaw(-400), ModelFx.Ease.IN_OUT), feet.add(0, 0.06, 0), 0, 0, 0);
        flatRing(sl, RING_THIN_FLAT.color(0xFFFFFFFF), feet, 4.2 * w, 16, 18);
        for (int i = 0; i < 10; i++) {                                                            // the sparks come back too
            Vec3 way = SpellFx.jitter(1).normalize().multiply(1, 0.4, 1);
            ParticleShapes.spawn(sl, sparkOf(Heaven.SILVER).friction(0.96f).lifetime(14, 4), feet.add(way.scale(2.6 * w)).add(0, 1, 0), way.scale(-0.2));
        }
        play(sl, feet, "letter_1", 1f, 1.1f);
    }

    static void ends(ServerLevel sl, LivingEntity caster) {
        Worn worn = WORN.remove(caster.getUUID());
        for (int turn = 0; turn < 2; turn++) ParticleShapes.clearModels(sl, caster, HALO_TAG + turn);
        if (worn == null || !here(sl, caster)) return;
        int rgb = worn.of.rgb();
        float size = 0.86f * (upright(caster) ? tall(caster) : signSize(caster)), back = -0.4f * tall(caster);
        ModelFx sigil = sigil(worn.of).scale(size).lifetime(22).fade(0, 9).during(0, 0, pose().forward(back)).during(0, 22, pose().forward(back - 1.1f).up(-0.55f).pitch(-70).scale(0.75f), ModelFx.Ease.IN);
        ModelFx fire = HALO_FIRE.color(tint(235, rgb)).scale(size * 1.04f).lifetime(12).fade(0, 8).during(0, 0, pose().forward(back - 0.03f)).during(0, 12, pose().scale(1.7f), ModelFx.Ease.OUT);
        for (ModelFx piece : new ModelFx[]{sigil, fire}) {
            if (upright(caster)) ParticleShapes.modelOnHead(sl, piece, caster, -0.2 * tall(caster), 0, 0, 0);
            else wears(sl, caster, piece.during(0, 0, pose().forward(0)), caster.getBbHeight() + 0.55 * size);
        }
        ParticleShapes.burst(sl, GLYPHS.color(tint(255, rgb)), brow(caster), 7, 0.04, 0.12);
        play(sl, caster.position(), "aspect", 0.6f, 0.75f);
    }
}
