package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorFx.*;

/**
 * The Mythical Forms of the Chaos Primogenitor Pathway. PrimogenitorForms only calls these. Models: tools/model_gen/chaos_primogenitor/forms.py,
 * which says what each frame is.
 *
 *   4  the Unfinished Mother    a winged figure of bark and nests, 8 blocks tall; one half of her is willow twigs and drifting leaves
 *   3  the Divine Mother        the same, whole: a veil of leaves for a face, a light in the hollow of her arms, a nest for a halo
 *   2  the Supreme              16 blocks of pale stone that hold up a piece of the sky; one looks through her middle into stars
 *   1  the Valley God           an oak of 40 blocks with a face asleep in its bark. It never turns
 *   0  the Chaos Primogenitor   something curled up asleep in a broken shell of stars, 12 blocks across. It breathes, and turns over
 *
 * How it stays: a form is a list of Parts, each with one Loop for standing, hovering and moving. They are sent for STEADY ticks at a time, under
 * two tags in turn, always going on from where the clock of the world is: whoever comes later sees it too, and nothing jumps. When the wearer
 * begins to move, every part glides from the pose it is in to the other loop. All lengths of loops go into STEADY (or are LINEAR).
 * Out of their own eyes the wearer sees only edges: wing tips, twigs, stone hands, pieces of shell; the oak also its boughs above and its roots.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class PrimogenitorFxForms {

    private PrimogenitorFxForms() {}

    // =========================
    // Numbers
    // =========================
    /** What is worn is sent anew this often (ticks) and overlaps so long; so long it takes to go over from one way of moving to another. */
    private static final int STEADY = 100, OVERLAP = 8, CHANGES = 10;
    /** By Sequence: how long each takes to come, and to go. */
    private static final int[] COMES = {60, 78, 66, 56, 56}, GOES = {34, 52, 40, 30, 30};
    /** The Primogenitor turns over this often, and it takes so long. */
    static final int TURNS_EVERY = 200, TURN_TICKS = 70;
    /** Slower than this (blocks a tick) is standing. More than TELEPORT in one tick is no step. */
    private static final double MOVES = 0.05, TELEPORT = 4;
    /** Without a beat for so long it is over; the body stays hidden this long each time. */
    private static final int FORGOTTEN = 200, HIDES = 30;
    /** The walk of the Supreme: two steps in so many ticks. The wings: a slow beat in the air, a quick one in flight. */
    private static final int WALK = 32, HOVER_BEAT = 50, FLIGHT_BEAT = 25;
    /** How far the Mothers lean into their flight (degrees). */
    private static final float LEAN = 15;
    /** Heights of what turns round its own middle (blocks): the galaxy in the Supreme, the middle of the shell. */
    private static final double HOLLOW = 143 / 16.0, HEART = 6;

    private static final String TAG = "cp_form_", EDGES = "cp_form_edge_";
    private static final int STANDS = 0, HOVERS = 1, GOES_ON = 2;

    // =========================
    // Loops: what goes round and round
    // =========================

    /** What a loop moves; the rest of a pose is left to others. */
    private static final int FRAME = 1, LIFT = 2, LEANS = 4, GLOW = 8, SPIN = 16, SLIDES = 32;

    private record Turn(int at, ModelFx.Pose to, Ease ease) {}

    /** So many ticks round, beginning at 'first', then turn after turn. It keeps time with the clock of the world, so all who wear the same move alike. */
    private record Loop(int what, int round, int late, ModelFx.Pose first, List<Turn> turns, ModelFx whole) {

        static Loop of(int what, int round, ModelFx.Pose first) {
            return new Loop(what, round, 0, first, List.of(), RAYS.noKeys().during(0, 0, first));
        }

        Loop to(int at, ModelFx.Pose pose, Ease ease) {
            List<Turn> more = new ArrayList<>(turns);
            more.add(new Turn(at, pose, ease));
            return new Loop(what, round, late, first, List.copyOf(more), whole.during(turns.isEmpty() ? 0 : turns.getLast().at, at, pose, ease));
        }

        Loop to(int at, ModelFx.Pose pose) { return to(at, pose, Ease.IN_OUT); }

        /** The same, so many ticks behind. */
        Loop after(int ticks) { return new Loop(what, round, Math.floorMod(-ticks, round), first, turns, whole); }

        ModelFx.Pose at(long time) { return only(whole.poseAt(Math.floorMod(time + late, round)), what); }

        /** Its keys from tick 'from' of a model that was sent at 'now' to its end. */
        ModelFx on(ModelFx model, long now, int from, int length) {
            ModelFx moving = model.during(from, from, at(now + from));
            int phase = (int) Math.floorMod(now + from + late, (long) round);
            for (int start = from - phase; start < length; start += round) {
                if (start > from) moving = moving.during(start, start, first);
                int before = 0;
                for (Turn turn : turns) {
                    int a = Math.max(from, start + before), b = start + turn.at;
                    before = turn.at;
                    if (b > from && a < length) moving = moving.during(a, b, turn.to, turn.ease);
                }
            }
            return moving;
        }
    }

    /** Of a whole pose only what a loop moves. */
    private static ModelFx.Pose only(ModelFx.Pose all, int what) {
        ModelFx.Pose some = pose();
        if ((what & FRAME) != 0) some = some.frame(all.frame());
        if ((what & LIFT) != 0) some = some.up(all.up());
        if ((what & LEANS) != 0) some = some.pitch(all.pitch()).roll(all.roll());
        if ((what & GLOW) != 0) some = some.alpha(all.alpha());
        if ((what & SPIN) != 0) some = some.spin(all.spin());
        if ((what & SLIDES) != 0) some = some.right(all.right()).forward(all.forward());
        return some;
    }

    private static ModelFx.Pose frame(double frame) { return pose().frame((float) frame); }

    private static Loop still(double frame) { return Loop.of(FRAME, STEADY, frame(frame)); }

    // =========================
    // Parts: what a form is made of
    // =========================

    /**
     * One model of a form. height: where its pivot is over their feet. own: the wearer sees it too in first person. loops: for each way of moving
     * the loops that run at the same time. comes, goes, turns: the keys it has while the form comes, goes, or turns over (null: it does nothing special).
     */
    private record Part(ModelFx model, double height, boolean own, List<List<Loop>> loops, UnaryOperator<ModelFx> comes, UnaryOperator<ModelFx> goes, UnaryOperator<ModelFx> turns) {

        static Part of(ModelFx model, double height, UnaryOperator<ModelFx> comes, UnaryOperator<ModelFx> goes) {
            return new Part(model, height, false, List.of(List.of(), List.of(), List.of()), comes, goes, null);
        }

        /** One more loop for each way of moving; they move the same things. */
        Part loops(Loop stands, Loop hovers, Loop goesOn) {
            List<List<Loop>> more = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                List<Loop> these = new ArrayList<>(loops.get(i));
                these.add(i == STANDS ? stands : i == HOVERS ? hovers : goesOn);
                more.add(List.copyOf(these));
            }
            return new Part(model, height, own, more, comes, goes, turns);
        }

        Part loop(Loop always) { return loops(always, always, always); }

        Part loops(Loop[] three) { return loops(three[0], three[1], three[2]); }

        Part seenByAll() { return new Part(model, height, true, loops, comes, goes, turns); }

        Part turns(UnaryOperator<ModelFx> keys) { return new Part(model, height, own, loops, comes, goes, keys); }
    }

    // =========================
    // 4 and 3: the Mothers
    // =========================
    private static final ModelFx MOTHER_BODY = solid("forms/mother_body").frames(6).smooth(), MOTHER_BUST = solid("forms/mother_bust").frames(2).smooth(), MOTHER_WING = solid("forms/mother_wing").frames(8).smooth(), MOTHER_GLOW = lying("forms/mother_glow");
    private static final ModelFx YOUNG_BODY = solid("forms/unfinished_body").frames(6).smooth(), YOUNG_BUST = solid("forms/unfinished_bust").frames(2).smooth(), YOUNG_WING = solid("forms/unfinished_wing").frames(8).smooth(),
            YOUNG_DRIFT = solid("forms/unfinished_drift").frames(5).smooth(), YOUNG_GLOW = lying("forms/unfinished_glow").frames(5).smooth();

    /** They sway a little where they stand, rise and sink with each beat in the air, and lean into their flight. */
    private static final Loop[] MOTHER_SWAYS = {
            Loop.of(LIFT | LEANS, 100, pose().up(0).pitch(0).roll(-0.5f)).to(50, pose().up(0.05f).roll(0.5f)).to(100, pose().up(0).roll(-0.5f)),
            Loop.of(LIFT | LEANS, HOVER_BEAT, pose().up(0).pitch(-4).roll(0)).to(20, pose().up(0.32f)).to(HOVER_BEAT, pose().up(0)),
            Loop.of(LIFT | LEANS, FLIGHT_BEAT, pose().up(0).pitch(-LEAN).roll(0)).to(10, pose().up(0.2f)).to(FLIGHT_BEAT, pose().up(0))};
    private static final Loop[] MOTHER_GOWN = {
            Loop.of(FRAME, 100, frame(1)).to(25, frame(2), Ease.LINEAR).to(50, frame(3), Ease.OUT).to(75, frame(2), Ease.LINEAR).to(100, frame(1), Ease.OUT),
            Loop.of(FRAME, HOVER_BEAT, frame(2)).to(20, frame(3.4)).to(HOVER_BEAT, frame(2)),
            Loop.of(FRAME, FLIGHT_BEAT, frame(4)).to(12, frame(5)).to(FLIGHT_BEAT, frame(4))};
    private static final Loop[] MOTHER_BEATS = {
            Loop.of(FRAME, 100, frame(1)).to(50, frame(1.2)).to(100, frame(1)),
            Loop.of(FRAME, HOVER_BEAT, frame(3)).to(20, frame(5)).to(HOVER_BEAT, frame(7)),
            Loop.of(FRAME, FLIGHT_BEAT, frame(3)).to(10, frame(5)).to(FLIGHT_BEAT, frame(7))};
    private static final Loop SHINES = Loop.of(GLOW, 50, pose().alpha(0.65f)).to(25, pose().alpha(1)).to(50, pose().alpha(0.65f)), DRIFTS = Loop.of(FRAME, 100, frame(0)).to(100, frame(4), Ease.LINEAR);

    private static List<Part> mothers(boolean whole) {
        UnaryOperator<ModelFx> bodyComes = whirlsIn(2, 28), bustComes = whirlsIn(8, 34), bodyGoes = whirlsOut(0), bustGoes = whirlsOut(3);
        UnaryOperator<ModelFx> wingComes = m -> m.fade(5, 0).during(0, 0, frame(0)).during(14, 34, frame(1), Ease.IN_OUT).during(35, 45, frame(3.3), Ease.OUT);
        UnaryOperator<ModelFx> wingGoes = m -> m.during(0, 18, frame(0), Ease.OUT).during(12, GOES[4], pose().up(-1.6f), Ease.IN).during(16, GOES[4], pose().alpha(0));
        UnaryOperator<ModelFx> lightComes = m -> m.during(0, 0, pose().alpha(0)).during(24, 34, pose().alpha(1), Ease.OUT), lightGoes = m -> m.during(0, 10, pose().alpha(0)).during(0, GOES[4], pose().up(3), Ease.IN);
        List<Part> parts = new ArrayList<>(List.of(
                Part.of(whole ? MOTHER_BODY : YOUNG_BODY, 0, bodyComes, bodyGoes).loops(MOTHER_GOWN).loops(MOTHER_SWAYS),
                Part.of(whole ? MOTHER_BUST : YOUNG_BUST, 0, bustComes, bustGoes).loop(still(1)).loops(MOTHER_SWAYS),
                Part.of(MOTHER_WING, 0, wingComes, wingGoes).loops(MOTHER_BEATS).loops(MOTHER_SWAYS),
                Part.of((whole ? MOTHER_WING : YOUNG_WING).mirrored(), 0, wingComes, wingGoes).loops(MOTHER_BEATS).loops(MOTHER_SWAYS)));
        if (whole) parts.add(Part.of(MOTHER_GLOW.color(tint(150, LIGHT)), 0, lightComes, lightGoes).loop(SHINES).loops(MOTHER_SWAYS));
        else {
            parts.add(Part.of(YOUNG_DRIFT, 0, lightComes, lightGoes).loop(DRIFTS).loops(MOTHER_SWAYS));
            parts.add(Part.of(YOUNG_GLOW.color(tint(200, LIGHT)), 0, lightComes, lightGoes).loop(DRIFTS).loop(SHINES).loops(MOTHER_SWAYS));
        }
        return parts;
    }

    /** Leaves and twigs whirl round nothing and are a figure. */
    private static UnaryOperator<ModelFx> whirlsIn(int from, int to) {
        return m -> m.fade(6, 0).during(0, 0, frame(0).spin(-150)).during(0, to, pose().spin(0), Ease.OUT).during(from, to, frame(1), Ease.IN_OUT);
    }

    private static UnaryOperator<ModelFx> whirlsOut(int from) {
        return m -> m.during(from, 22, frame(0), Ease.OUT).during(from, GOES[4], pose().spin(130), Ease.OUT).during(from, GOES[4], pose().up(1.2f), Ease.IN).during(14, GOES[4], pose().alpha(0));
    }

    // =========================
    // 2: the Supreme
    // =========================
    private static final ModelFx SUPREME_BODY = solid("forms/supreme_body").frames(8).smooth(), SUPREME_BUST = solid("forms/supreme_bust").frames(2).smooth(), SUPREME_ARMS = solid("forms/supreme_arms").frames(5).smooth(),
            SUPREME_VAULT = solid("forms/supreme_vault").frames(2).smooth(), SUPREME_HEAVEN = solid("forms/supreme_heaven").unshaded(), SUPREME_HOLLOW = solid("forms/supreme_hollow").unshaded(), SUPREME_DISC = light("forms/supreme_disc");

    private static final Loop[] STONE_LIFTS = stoneLifts(0, 0.08f), SKY_LIFTS = stoneLifts(-0.13f, 0.08f);

    /** Walking, she leans over the foot she stands on, as a heavy statue does that is walked across a floor. */
    private static final Loop UPRIGHT = Loop.of(LEANS, 100, pose().pitch(0).roll(0)), ROCKS = Loop.of(LEANS, WALK, pose().pitch(-1.2f).roll(-1.7f)).to(16, pose().roll(1.7f)).to(WALK, pose().roll(-1.7f)).after(7);
    /** What turns round its own middle instead goes along to the side. */
    private static final Loop IN_PLACE = Loop.of(SLIDES, 100, pose().right(0).forward(0)), SWINGS = Loop.of(SLIDES, WALK, pose().right(-0.26f).forward(0.18f)).to(16, pose().right(0.26f)).to(WALK, pose().right(-0.26f)).after(7);

    /** The sky weighs on her: she gives way a little and straightens again. When she walks she rises over each foot. */
    private static Loop[] stoneLifts(float strain, float step) {
        Loop bears = Loop.of(LIFT, 100, pose().up(0)).to(55, pose().up(strain - 0.03f)).to(100, pose().up(0));
        return new Loop[]{bears, bears, Loop.of(LIFT, WALK, pose().up(0)).to(8, pose().up(step), Ease.LINEAR).to(16, pose().up(0), Ease.LINEAR).to(24, pose().up(step), Ease.LINEAR).to(WALK, pose().up(0), Ease.LINEAR)};
    }

    private static List<Part> supreme() {
        Loop bends = Loop.of(FRAME, 100, frame(1)).to(55, frame(1.6)).to(100, frame(1)), holds = Loop.of(FRAME, 100, frame(3)).to(55, frame(4)).to(100, frame(3));
        Loop walks = Loop.of(FRAME, WALK, frame(3)).to(WALK, frame(7), Ease.LINEAR);
        Loop galaxy = Loop.of(LEANS, 600, pose().pitch(0).roll(0)).to(600, pose().roll(360), Ease.LINEAR);
        UnaryOperator<ModelFx> starsCome = m -> m.during(0, 0, pose().alpha(0)).during(40, 52, pose().alpha(1), Ease.OUT), starsGo = m -> m.during(0, 7, pose().alpha(0));
        return List.of(
                Part.of(SUPREME_BODY, 0, stoneRises(10, 36, 1), stoneFalls(12, 28)).loops(bends, bends, walks).loops(STONE_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS),
                Part.of(SUPREME_BUST, 0, stoneRises(16, 42, 1), stoneFalls(9, 26)).loop(still(1)).loops(STONE_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS),
                Part.of(SUPREME_ARMS, 0, m -> stoneRises(18, 42, 1).apply(m).during(44, 60, frame(3), Ease.IN_OUT), stoneFalls(6, 23)).loops(holds, holds, holds).loops(STONE_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS).seenByAll(),
                Part.of(SUPREME_VAULT, 0, stoneRises(32, 60, 1), stoneFalls(0, 18)).loop(still(1)).loops(SKY_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS).seenByAll(),
                Part.of(SUPREME_HEAVEN, 0, m -> m.during(0, 0, pose().alpha(0)).during(56, 64, pose().alpha(1), Ease.OUT), m -> m.during(0, 1, pose().alpha(0))).loops(SKY_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS).seenByAll(),
                Part.of(SUPREME_HOLLOW, 0, starsCome, starsGo).loops(STONE_LIFTS).loops(UPRIGHT, UPRIGHT, ROCKS),
                Part.of(SUPREME_DISC, HOLLOW, starsCome, starsGo).loop(galaxy).loops(STONE_LIFTS).loops(IN_PLACE, IN_PLACE, SWINGS));
    }

    /** Out of the ground comes a heap of stone, and the heap stands up. */
    private static UnaryOperator<ModelFx> stoneRises(int from, int to, double frame) {
        return m -> m.during(0, 0, frame(0).up(-1.8f)).during(0, 12, pose().up(0), Ease.OUT).during(from, to, frame(frame), Ease.IN_OUT);
    }

    /** She comes down in pieces, from above to below, and the pieces sink. */
    private static UnaryOperator<ModelFx> stoneFalls(int from, int to) {
        return m -> m.during(from, to, frame(0), Ease.IN).during(to + 2, GOES[2], pose().up(-1.6f), Ease.IN).during(GOES[2] - 6, GOES[2], pose().alpha(0));
    }

    // =========================
    // 1: the Valley God
    // =========================
    private static final ModelFx OAK_TRUNK = solid("forms/oak_trunk"), OAK_ROOTS = solid("forms/oak_roots").frames(3).smooth(), OAK_BOUGHS = solid("forms/oak_boughs"), OAK_FRUIT = solid("forms/oak_fruit").frames(5).smooth(),
            OAK_LAMPS = lying("forms/oak_lamps").frames(5).smooth(), OAK_CLOUD = middle("forms/oak_cloud"), YEARS = light("year_rings");
    private static final ModelFx[] LEAVES = {middle("forms/oak_mass_a"), middle("forms/oak_mass_b"), middle("forms/oak_mass_c")};
    /** The crown opens in this tick; how large a mass of leaves is before. */
    private static final int BURSTS = 58;
    private static final float BUDS = 0.5f;

    private static List<Part> oak() {
        List<Part> parts = new ArrayList<>(List.of(
                Part.of(OAK_TRUNK, 0, grows(0, 0, 0, 1, 1), sinks()),
                Part.of(OAK_BOUGHS, 0, grows(0, 0, 0, 1, 1), sinks()).seenByAll(),
                Part.of(OAK_ROOTS, 0, m -> grows(0, 0, 0, 1, 1).apply(m).during(0, 0, frame(0)).during(26, 66, frame(2), Ease.IN_OUT), m -> sinks().apply(m).during(6, 34, frame(0), Ease.IN_OUT)).loop(still(2)).seenByAll()));
        for (int i = 0; i < 9; i++) crown(parts, i % 2, 9.2 + 0.9 * (i % 3), i * 40 + 8, 23.5 + 1.6 * (i % 3 - 1), 2.3f + 0.18f * (i % 2), i * 67, 0xFFC4CDB8);      // the skirt of the crown, in its own shade
        for (int i = 0; i < 8; i++) crown(parts, 1 - i % 2, 7.6 + 0.8 * (i % 2), i * 45 + 30, 29.6 + (i % 3 - 1), 2.35f, i * 83, 0xFFE2E8DA);
        for (int i = 0; i < 6; i++) crown(parts, new int[]{2, 0, 1}[i % 3], 4.6 + 0.4 * (i % 2), i * 60 + 12, 34.6 + 0.5 * (i % 2), 2.15f, i * 59, 0xFFFFFFFF);
        crown(parts, 2, 0.4, 0, 37.2, 1.9f, 20, 0xFFFFFFFF);
        crown(parts, 0, 1, 90, 28.5, 2.6f, 20, 0xFF93A088);                                                  // two inside, so nobody looks through
        crown(parts, 1, 3, 270, 24.8, 2.1f, 70, 0xFF8A9880);
        UnaryOperator<ModelFx> hangs = m -> grows(0, 0, 0, 1, 1).apply(m).during(0, 0, pose().alpha(0)).during(BURSTS, BURSTS + 14, pose().alpha(1)), falls = m -> m.during(0, 16, pose().up(-9), Ease.IN).during(10, 16, pose().alpha(0));
        parts.add(Part.of(OAK_FRUIT, 0, hangs, falls).loop(DRIFTS).seenByAll());
        parts.add(Part.of(OAK_LAMPS, 0, hangs, m -> m.during(0, 30, pose().up(5), Ease.OUT).during(8, 30, pose().alpha(0))).loop(DRIFTS).loop(SHINES).seenByAll());
        for (int i = 0; i < 9; i++) cloud(parts, i);
        return parts;
    }

    /** So many blocks out from the trunk, that way (degrees), its middle so high, so large. It nods with its neighbours, as in one wind. */
    private static void crown(List<Part> parts, int leaves, double out, double way, double high, float size, float yaw, int color) {
        float right = (float) (Math.sin(Math.toRadians(way)) * out), forward = (float) (Math.cos(Math.toRadians(way)) * out), up = (float) high;
        Loop nods = Loop.of(LEANS | LIFT | SLIDES, 100, pose().pitch(-1.6f).roll(-2.2f).up(up).right(right).forward(forward))
                .to(50, pose().pitch(1.6f).roll(2.4f).up(up + 0.16f).right(right + 0.28f)).to(100, pose().pitch(-1.6f).roll(-2.2f).up(up).right(right)).after(25 * Math.floorMod(Math.round(way / 90 + high / 12), 4));
        parts.add(Part.of(LEAVES[leaves].scale(size).color(color).during(0, 0, pose().yaw(yaw)), 0, grows(right, up, forward, BUDS, 1),
                m -> m.during(0, 18, pose().scale(0.72f), Ease.IN).during(2, 18, pose().up(up - 1.4f), Ease.IN).during(8, 20, pose().alpha(0))).loop(nods).seenByAll());
    }

    private static void cloud(List<Part> parts, int i) {
        double way = Math.toRadians(i * 40 + 15 * (i % 2)), out = 11.5 + 2 * (i % 3);
        float right = (float) (Math.sin(way) * out), forward = (float) (Math.cos(way) * out), up = 35.5f + 2.1f * (i % 3);
        Loop passes = Loop.of(SLIDES | LIFT, 100, pose().right(right).forward(forward).up(up)).to(50, pose().right(right + 0.9f).up(up + 0.25f)).to(100, pose().right(right).up(up)).after(25 * (i % 4));
        parts.add(Part.of(OAK_CLOUD.scale(1.0f + 0.3f * (i % 2)).during(0, 0, pose().yaw(i * 40 + 20 * (i % 3 - 1))), 0,
                m -> m.during(0, 0, pose().alpha(0).right(right * 2.2f).forward(forward * 2.2f).up(up + 3)).during(34, 78, pose().alpha(1), Ease.OUT).during(34, 78, pose().right(right).forward(forward).up(up), Ease.OUT),
                m -> m.during(0, 40, pose().right(right * 2.4f).forward(forward * 2.4f).up(up - 1), Ease.IN_OUT).during(10, 40, pose().alpha(0))).loop(passes).seenByAll());
    }

    /** From a sprout to an oak: a moment of nothing much, then all of it at once. What stands out from the trunk goes out with it. */
    private static UnaryOperator<ModelFx> grows(float right, float up, float forward, float before, float last) {
        return m -> {
            ModelFx.Pose none = pose().scale(0.015f).right(right * 0.02f).up(up * 0.02f).forward(forward * 0.02f), sprout = pose().scale(0.05f).right(right * 0.055f).up(up * 0.055f).forward(forward * 0.055f);
            ModelFx growing = m.during(0, 0, none).during(0, 11, sprout, Ease.OUT_BACK).during(18, BURSTS, pose().right(right).up(up).forward(forward).scale(before), Ease.IN_OUT);
            return before == last ? growing : growing.during(BURSTS - 2, BURSTS + 12, pose().scale(last), Ease.OUT_BACK);
        };
    }

    private static UnaryOperator<ModelFx> sinks() {
        return m -> m.during(8, 46, pose().up(-9), Ease.IN).during(8, 46, pose().scale(0.3f), Ease.IN).during(40, 50, pose().alpha(0));
    }

    // =========================
    // 0: the Chaos Primogenitor
    // =========================
    private static final ModelFx SHELL_NIGHT = solid("forms/shell").pivot(8, 96, 8).frames(5).smooth(), SHELL_CAST = solid("forms/shell_cast").pivot(8, 96, 8).frames(2).smooth(), SHELL_LINES = lying("forms/shell_lines").pivot(8, 96, 8).frames(5).smooth(), SLEEPER = solid("forms/sleeper").pivot(8, 96, 8).frames(4).smooth(),
            SLEEPER_LIGHT = lying("forms/sleeper_light").pivot(8, 96, 8).frames(4).smooth();

    private static List<Part> primogenitor() {
        Loop floats = Loop.of(LIFT | LEANS, 100, pose().up(0).pitch(0).roll(0)).to(50, pose().up(0.22f)).to(100, pose().up(0));
        Loop rocks = Loop.of(LIFT | LEANS, 200, pose().up(0).pitch(0).roll(-5)).to(50, pose().up(0.22f)).to(100, pose().up(0).roll(5)).to(150, pose().up(0.22f)).to(200, pose().up(0).roll(-5));
        Loop opens = Loop.of(FRAME, 100, frame(1)).to(50, frame(2)).to(100, frame(1)), trails = Loop.of(FRAME, 50, frame(3)).to(25, frame(2.6)).to(50, frame(3));
        Loop breathes = Loop.of(FRAME, 100, frame(0)).to(42, frame(1)).to(100, frame(0)), turnsSlowly = Loop.of(SPIN, 200, pose().spin(-11)).to(100, pose().spin(11)).to(200, pose().spin(-11));
        UnaryOperator<ModelFx> shuts = m -> m.fade(8, 0).during(0, 0, frame(4).scale(1.9f).spin(-90)).during(0, 28, pose().scale(1).spin(0), Ease.IN_OUT).during(6, 28, frame(0), Ease.IN).during(40, 50, frame(1), Ease.OUT_BACK);
        UnaryOperator<ModelFx> appears = m -> m.during(0, 0, frame(0).scale(0.2f).alpha(0)).during(24, 28, pose().alpha(1)).during(24, 46, pose().scale(1), Ease.OUT_BACK);
        UnaryOperator<ModelFx> bursts = m -> m.during(0, 14, frame(4), Ease.OUT).during(0, GOES[0], pose().scale(1.7f).spin(60), Ease.OUT).during(12, GOES[0], pose().alpha(0));
        UnaryOperator<ModelFx> goes = m -> m.during(2, 24, pose().scale(0.08f).pitch(150), Ease.IN).during(18, 24, pose().alpha(0));
        UnaryOperator<ModelFx> rattles = m -> m.during(4, 26, frame(4), Ease.OUT_BACK).during(44, TURN_TICKS, frame(1), Ease.IN_OUT);
        UnaryOperator<ModelFx> rolls = m -> m.during(0, 18, frame(2), Ease.IN_OUT).during(18, 34, frame(3), Ease.OUT).during(44, TURN_TICKS, frame(0), Ease.IN_OUT).during(8, 60, pose().pitch(-360), Ease.IN_OUT).during(TURN_TICKS - 1, TURN_TICKS - 1, pose().pitch(0));
        return List.of(
                Part.of(SLEEPER, HEART, appears, goes).loop(breathes).loop(rocks).turns(rolls),
                Part.of(SLEEPER_LIGHT.color(tint(215, 0xFFE9A8)), HEART, appears, goes).loop(breathes).loop(rocks).loop(SHINES).turns(rolls),
                Part.of(SHELL_NIGHT, HEART, shuts, bursts).loops(opens, opens, trails).loop(floats).loop(turnsSlowly).turns(rattles),
                Part.of(SHELL_LINES.color(0xE0F4FFD8), HEART, shuts, bursts).loops(opens, opens, trails).loop(floats).loop(turnsSlowly).turns(rattles));
    }

    /** By Sequence, 0 first. */
    private static final List<List<Part>> FORMS = List.of(primogenitor(), oak(), supreme(), mothers(true), mothers(false));

    // =========================
    // The edges of their own view
    // =========================

    /** One thing at the edge: where (for a body of a player's size: ahead, to the right, up of the eyes), how it is turned, how large; how far it goes when it sways. */
    private record Edge(ModelFx model, float right, float up, float roll, float size, float sway) {}

    private static final ModelFx EDGE_WING = solid("forms/edge_wing").frames(3).smooth(), EDGE_TWIGS = solid("forms/edge_twigs").frames(2).smooth(), EDGE_OAK = solid("forms/edge_oak").frames(2).smooth(), EDGE_HAND = solid("forms/edge_hand"),
            EDGE_SHELL = solid("forms/edge_shell").frames(2).smooth();
    private static final float AHEAD = 0.85f;
    /** Each is there twice, left and right. Nothing comes nearer to the middle than a third of the view. */
    private static final List<List<Edge>> SEEN = List.of(
            List.of(new Edge(EDGE_SHELL, 1.0f, -0.56f, -16, 0.3f, 3), new Edge(EDGE_SHELL, 0.86f, 0.66f, -150, 0.22f, 4)),
            List.of(new Edge(EDGE_OAK, 0.98f, 0.68f, -132, 0.34f, 3)),
            List.of(new Edge(EDGE_HAND, 0.97f, 0.24f, -5, 0.4f, 1.2f)),
            List.of(new Edge(EDGE_WING, 1.24f, -0.52f, -30, 0.44f, 5), new Edge(EDGE_TWIGS, 0.92f, 0.68f, -146, 0.26f, 3)),
            List.of(new Edge(EDGE_WING, 1.24f, -0.52f, -30, 0.44f, 5), new Edge(EDGE_TWIGS, 0.92f, 0.68f, -146, 0.26f, 3)));

    /** What they see of themselves: as far away as they are large, so that it keeps its place when they look up and down. */
    private static void edges(Worn worn, long now, int length, int fadeIn) {
        if (!(worn.who instanceof ServerPlayer)) return;
        worn.tall = worn.who.getBbHeight();
        float large = worn.tall / 1.8f;
        String tag = EDGES + ++worn.views % 2, old = EDGES + (worn.views + 1) % 2;
        for (Edge edge : SEEN.get(worn.shape)) {
            for (int side = -1; side <= 1; side += 2) {
                Loop sways = Loop.of(LEANS | FRAME, 100, pose().pitch(0).roll(edge.roll * side).frame(0)).to(50, pose().roll((edge.roll + edge.sway) * side).frame(1)).to(100, pose().roll(edge.roll * side).frame(0)).after(side * 12 + 12);
                ModelFx model = (side < 0 ? edge.model.mirrored() : edge.model).tag(tag).lifetime(length).fade(fadeIn, 0).during(0, 0, pose().forward(AHEAD * large).right(edge.right * side * large).up(edge.up * large));
                ModelFx sized = model.scale(model.scaleX() * edge.size * large, edge.size * large, edge.size * large);
                inView(worn.who, sways.on(sized, now, 0, length));
            }
        }
        Later.run(worn.sl, 2, () -> ParticleShapes.clearModels(worn.sl, worn.who, old));
    }

    // =========================
    // Who wears what
    // =========================
    private static final class Worn {
        final LivingEntity who;
        final ServerLevel sl;
        final int shape;
        /** When it began; the way the oak looks for good. */
        final long begun;
        final float yaw;
        /** What was sent last, part by part, and when; when it is due again. */
        final ModelFx[] last;
        long sent, due, beat;
        /** Until then it turns over, and nothing else. */
        long busy;
        int mode, pieces, views;
        float tall;
        Vec3 was;
        double pace;

        Worn(LivingEntity who, ServerLevel sl, int shape, long begun) {
            this.who = who;
            this.sl = sl;
            this.shape = shape;
            this.begun = begun;
            this.yaw = who.yBodyRot;
            this.last = new ModelFx[FORMS.get(shape).size()];
            this.was = who.position();
            this.beat = sl.getGameTime();
        }

        boolean comes(long now) { return now < begun + COMES[shape]; }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();

    @SubscribeEvent
    public static void onPrimogenitorFxFormsServerStops(ServerStoppingEvent event) {
        WORN.clear();
    }

    // =========================
    // All forms
    // =========================

    /** They become it. */
    static void becomes(LivingEntity caster, ServerLevel sl, int sequence) {
        int shape = Math.clamp(sequence, 0, 4);
        long now = sl.getGameTime();
        WORN.values().removeIf(one -> now - one.beat > FORGOTTEN);
        takeOff(caster, sl);
        Worn worn = new Worn(caster, sl, shape, now);
        WORN.put(caster.getUUID(), worn);
        int length = COMES[shape] + untilDue(now + COMES[shape]) + OVERLAP;
        send(worn, now, length, (part, model, i) -> settles(part.comes.apply(model), part, worn, now, COMES[shape] - 8, COMES[shape], length));
        Later.run(sl, COMES[shape] / 2, () -> {
            if (WORN.get(caster.getUUID()) == worn) edges(worn, sl.getGameTime(), untilDue(sl.getGameTime()) + STEADY + OVERLAP, 10);
        });
        Vec3 ground = Spells.groundAt(caster, sl, caster.position().add(0, 0.5, 0));
        switch (shape) {
            case 4, 3 -> motherComes(caster, sl, ground, shape == 3);
            case 2 -> supremeComes(caster, sl, ground);
            case 1 -> oakComes(caster, sl, ground);
            default -> sleeperComes(caster, sl);
        }
        play(sl, caster.position().add(0, 2, 0), "form_" + shape, shape < 3 ? 2.2f : 1.6f, 1);
    }

    /** What they are now: every tick while it lasts. Their own body is hidden. It moves, breathes, walks or flies as they do. */
    static void form(LivingEntity caster, ServerLevel sl, int sequence, int age) {
        int shape = Math.clamp(sequence, 0, 4);
        long now = sl.getGameTime();
        Worn worn = WORN.get(caster.getUUID());
        if (worn == null || worn.shape != shape || worn.sl != sl) {                                   // someone who loads in: it is there without the flourish
            worn = new Worn(caster, sl, shape, now - COMES[shape]);
            WORN.put(caster.getUUID(), worn);
        }
        worn.beat = now;
        if (now % 10 == 0 && !GiantForm.isGiant(caster)) HiddenBody.hide(caster, HIDES);              // only a display: the form itself hides them already
        int mode = mode(worn);
        if (!worn.comes(now)) {
            if (shape == 0 && age > 0 && age % TURNS_EVERY == 0) turnsOver(worn, now);
            else if (now >= worn.due) wear(worn, now, mode, 0);
            else if (mode != worn.mode && now - worn.sent > CHANGES && now >= worn.busy) wear(worn, now, mode, CHANGES);
            if (caster instanceof ServerPlayer && Math.abs(caster.getBbHeight() - worn.tall) > 0.2f) edges(worn, now, untilDue(now) + OVERLAP, 0);
        }
        switch (shape) {
            case 4, 3 -> motherLives(worn, now, mode);
            case 2 -> supremeLives(worn, now, mode);
            case 1 -> oakLives(worn, now);
            default -> sleeperLives(worn, now);
        }
    }

    /** It lets them go. */
    static void formEnds(LivingEntity caster, ServerLevel sl, int sequence) {
        Worn worn = WORN.get(caster.getUUID());
        if (worn == null) return;
        long now = sl.getGameTime();
        int shape = worn.shape;
        takeOff(caster, sl);
        if (now - worn.beat > FORGOTTEN) return;
        List<Part> parts = FORMS.get(shape);
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (worn.last[i] == null) continue;
            ModelFx model = part.model.during(0, 0, worn.last[i].poseAt(now - worn.sent));             // from the pose it is in
            place(worn, part, part.goes.apply(model).lifetime(GOES[shape]).fade(0, 0).shownWhileHidden(), false);
        }
        Vec3 ground = Spells.groundAt(caster, sl, caster.position().add(0, 0.5, 0));
        switch (shape) {
            case 4, 3 -> motherGoes(caster, sl, shape == 3);
            case 2 -> supremeGoes(caster, sl, ground);
            case 1 -> oakGoes(sl, ground);
            default -> sleeperGoes(caster, sl);
        }
        play(sl, caster.position().add(0, 2, 0), "form_ends_" + shape, shape < 3 ? 2 : 1.4f, 1);
    }

    /** Off at once, without a farewell. */
    private static void takeOff(LivingEntity who, ServerLevel sl) {
        if (WORN.remove(who.getUUID()) == null) return;
        for (int i = 0; i < 2; i++) {
            ParticleShapes.clearModels(sl, who, TAG + i);
            ParticleShapes.clearModels(sl, who, EDGES + i);
        }
        if (!GiantForm.isGiant(who)) HiddenBody.show(who);
    }

    // =========================
    // Sending it
    // =========================

    /** Ticks until the next piece is due: all are sent when the clock is a multiple of STEADY, so every loop begins at one of its turns. */
    private static int untilDue(long time) {
        return STEADY - (int) Math.floorMod(time, (long) STEADY);
    }

    /** Standing, hovering or going somewhere, from how fast they really are. */
    private static int mode(Worn worn) {
        Vec3 at = worn.who.position();
        double step = at.distanceTo(worn.was);
        worn.was = at;
        if (step < TELEPORT) worn.pace += (step - worn.pace) * 0.3;
        boolean moves = worn.pace > (worn.mode == GOES_ON ? MOVES * 0.5 : MOVES);
        return worn.shape == 1 ? STANDS : moves ? GOES_ON : worn.who.onGround() ? STANDS : HOVERS;
    }

    @FunctionalInterface
    private interface Keys {
        ModelFx on(Part part, ModelFx model, int number);
    }

    /** One piece of all that is worn; the one before it goes when this one stands in its place. */
    private static void send(Worn worn, long now, int length, Keys keys) {
        String tag = TAG + ++worn.pieces % 2, old = TAG + (worn.pieces + 1) % 2;
        List<Part> parts = FORMS.get(worn.shape);
        ModelFx[] sent = new ModelFx[parts.size()];
        for (int i = 0; i < sent.length; i++) {
            sent[i] = keys.on(parts.get(i), parts.get(i).model, i).tag(tag).lifetime(length).shownWhileHidden();
            place(worn, parts.get(i), sent[i], true);
        }
        System.arraycopy(sent, 0, worn.last, 0, sent.length);
        worn.sent = now;
        worn.due = now + length - OVERLAP;
        if (worn.pieces > 1) Later.run(worn.sl, 2, () -> {
            if (WORN.get(worn.who.getUUID()) == worn && worn.sent == now) ParticleShapes.clearModels(worn.sl, worn.who, old);
        });
    }

    /** Onto the body (the oak: without ever turning), or, when it goes, onto the spot where they were. The wearer's own eyes are always spared then. */
    private static void place(Worn worn, Part part, ModelFx model, boolean stays) {
        Vec3 up = new Vec3(0, part.height, 0);
        float yaw = worn.shape == 1 ? worn.yaw : worn.who.yBodyRot;
        if (!stays) {
            for (ServerPlayer viewer : worn.sl.players()) {
                if (viewer == worn.who) ParticleShapes.modelOnFor(viewer, model.unseenByWearer(), viewer, up, yaw, 0, 0);
                else if (viewer.distanceToSqr(worn.who) < 256 * 256) ParticleShapes.modelFor(viewer, model, worn.who.position().add(up), yaw, 0, 0);
            }
            return;
        }
        ModelFx seen = part.own ? model : model.unseenByWearer();
        if (worn.shape == 1) ParticleShapes.modelOn(worn.sl, seen, worn.who, up, yaw, 0, 0);
        else ParticleShapes.modelOnTurning(worn.sl, seen, worn.who, up, 0, 0, 0);
    }

    /** From the pose it has at 'from' into its loops, which go on from 'until' on. */
    private static ModelFx settles(ModelFx model, Part part, Worn worn, long now, int from, int until, int length) {
        ModelFx moving = model;
        for (Loop loop : part.loops.get(worn.mode)) {
            if (until > from) moving = moving.during(from, until, loop.at(now + until), Ease.IN_OUT);
            moving = loop.on(moving, now, until, length);
        }
        return moving;
    }

    /** The loops of this way of moving. glides: over so many ticks out of the pose it is in now. */
    private static void wear(Worn worn, long now, int mode, int glides) {
        worn.mode = mode;
        int length = glides + untilDue(now + glides) + OVERLAP;
        boolean fresh = worn.pieces == 0;
        send(worn, now, length, (part, model, i) -> {
            ModelFx start = glides > 0 && worn.last[i] != null ? held(model, part, worn, now, i) : model;
            return settles(fresh ? start.fade(5, 0) : start, part, worn, now, 0, glides, length);
        });
        if (glides == 0) edges(worn, now, length, 0);
    }

    /** Where it is now, for all that its loops move. */
    private static ModelFx held(ModelFx model, Part part, Worn worn, long now, int number) {
        int what = 0;
        for (Loop loop : part.loops.get(worn.mode)) what |= loop.what;
        return model.during(0, 0, only(worn.last[number].poseAt(now - worn.sent), what));
    }

    // =========================
    // 4 and 3
    // =========================

    /** Roots break out of the ground, leaves fly in from all sides and are a gown; the wings open last. The whole one brings a light with her. */
    private static void motherComes(LivingEntity who, ServerLevel sl, Vec3 ground, boolean whole) {
        Vec3 feet = who.position();
        boolean stands = feet.y - ground.y < 3;
        if (stands) {
            clawRing(sl, ground, 2.5, 1.6f, 7, 46, 0);
            clawRing(sl, ground, 4.4, 0.9f, 9, 38, 5);
        }
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.9f).lifetime(20), stands ? ground : feet, 7, 1.2);
        Later.times(sl, 0, 2, 14, i -> whirls(sl, feet.add(0, 0.6 + 0.5 * i, 0), 4.4 - 0.2 * i, i, whole));
        Later.run(sl, 26, () -> {
            if (gone(who, sl)) return;
            shines(who, sl, at(who, 0, 5.8, 1.4), whole ? 7 : 4.5f, 28);
            spreading(sl, ROUND_LIGHT.color(tint(220, LIGHT)).width(1.2f).lifetime(18), who.position(), 1, whole ? 12 : 8);
            if (whole) petals(sl, at(who, 0, 6, 1), EGGSHELL, 22, 0.35);
        });
        Later.run(sl, 38, () -> { if (!gone(who, sl)) gust(who, sl, 1.2); });
        lightInView(who, 40);
    }

    /** A birth light on their own body: everyone sees it but they themselves, whose eyes are much too near. */
    private static void shines(LivingEntity who, ServerLevel sl, Vec3 at, float size, int ticks) {
        showOn(sl, who, RAYS.shownWhileHidden().color(tint(225, LIGHT)).scale(size / 2.5f).lifetime(ticks).fade(2, ticks / 2).key(0, pose().scale(0.15f).roll(-14)).key(8, pose().scale(1f), Ease.OUT_BACK)
                .key(ticks, pose().scale(0.8f).roll(18), Ease.IN_OUT), at.subtract(who.position()));
    }

    /** Leaves, twigs and feathers on their way round her and inward. */
    private static void whirls(ServerLevel sl, Vec3 middle, double radius, int turn, boolean whole) {
        for (int i = 0; i < 5; i++) {
            double a = turn * 0.5 + i * Math.TAU / 5;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), round = new Vec3(-out.z, 0.12, out.x);
            ParticleShapes.spawn(sl, (i % 3 == 0 ? DEAD_LEAF : i % 3 == 1 ? LEAF : whole ? PETAL.color(tint(255, EGGSHELL)) : TWIG).size(0.17f).gravity(0), middle.add(out.scale(Math.max(1, radius))), round.scale(0.3).subtract(out.scale(0.12)));
        }
    }

    /** The air under a beat of the wings. */
    private static void gust(LivingEntity who, ServerLevel sl, double strong) {
        Vec3 down = Spells.groundAt(who, sl, who.position().add(0, 0.5, 0));
        if (who.getY() - down.y < 9) spreading(sl, ROUND_SMOKE.color(tint((int) (120 * Math.min(1, strong)), DUST)).width(0.8f).lifetime(14), down, 1.5, 6.5);
        for (int side = -1; side <= 1; side += 2) ParticleShapes.spawn(sl, DEAD_LEAF.size(0.13f), at(who, side * 2.6, 5.4, -0.8), new Vec3(0, -0.12, 0).add(SpellFx.jitter(0.08)));
        play(sl, who.position().add(0, 5, 0), "wing_beat", (float) (0.55 * strong), 1);
    }

    private static void motherLives(Worn worn, long now, int mode) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (worn.comes(now)) return;
        int beat = mode == GOES_ON ? FLIGHT_BEAT : HOVER_BEAT;
        if (mode != STANDS && now % beat == 4 * beat / HOVER_BEAT) gust(who, sl, mode == GOES_ON ? 0.8 : 1);
        if (now % 7 == 0) ParticleShapes.spawn(sl, tinted(MOTE, 230, LIGHT).size(0.1f), at(who, 0, 5.4, 1.5).add(SpellFx.jitter(0.45)), new Vec3(0, 0.03, 0));      // the light she holds
        if (now % 16 == 0) ParticleShapes.spawn(sl, now % 32 == 0 ? LEAF.size(0.14f) : DEAD_LEAF.size(0.14f), at(who, 0, 4, 0).add(SpellFx.jitter(1.7)), new Vec3(0, -0.03, 0));
        if (worn.shape == 4 && now % 5 == 0) ParticleShapes.spawn(sl, tinted(MOTE, 200, LIGHT).size(0.09f), at(who, 0.4 + sl.getRandom().nextDouble() * 1.4, 0.6 + sl.getRandom().nextDouble() * 6.4, 0.7 * (sl.getRandom().nextDouble() - 0.5)), new Vec3(0, 0.035, 0));   // the outline of what will be
        if (now % 100 == 60) play(sl, at(who, 0, 5, 0), worn.shape == 4 ? "form_rustles" : "form_hums", 0.5f, 1);
    }

    private static void motherGoes(LivingEntity who, ServerLevel sl, boolean whole) {
        Vec3 feet = who.position();
        Later.times(sl, 0, 2, 7, i -> {
            leaves(sl, feet.add(0, 1 + i, 0), 5, 0.3);
            ParticleShapes.burst(sl, i % 2 == 0 ? TWIG : DEAD_LEAF.size(0.15f), feet.add(0, 0.8 + i, 0), 4, 0.08, 0.28);
        });
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(0.8f).lifetime(18), feet, 1, 7);
        if (!whole) return;
        birthLight(sl, feet.add(0, 6, 0), 5, 24, 4);
        Later.times(sl, 4, 3, 7, i -> ParticleShapes.spawn(sl, tinted(MOTE, 255, LIGHT).size(0.16f).lifetime(30, 10), feet.add(0, 6, 0).add(SpellFx.jitter(0.7)), new Vec3(0, 0.12, 0)));
    }

    /** Where the nests are that a seed can fall from: to her right, up, ahead (blocks). */
    private static final double[][] NESTS = {{-0.8, 6.3, 0.1}, {0, 5.4, 1.3}, {-0.9, 3.4, 1.0}};
    /** So long a seed falls, and how high it goes first. */
    private static final int SEED_FALLS = 13;

    /** Unfinished and Divine Mother: a seed falls from the nests on an enemy. */
    static void seedFalls(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        double[] nest = NESTS[sl.getRandom().nextInt(NESTS.length)];
        Vec3 from = caster.getBbHeight() < 3.5f ? caster.position().add(0, caster.getBbHeight(), 0) : at(caster, nest[0], nest[1], nest[2]), to = target.position().add(0, target.getBbHeight() * 0.8, 0), way = to.subtract(from);
        float far = (float) way.horizontalDistance(), down = (float) way.y, high = 0.8f + far * 0.06f, yaw = far < 0.01f ? caster.yBodyRot : Spells.yawOf(way);
        int up = SEED_FALLS / 3;
        for (ModelFx model : List.of(SEED.scale(1.25f).during(0, SEED_FALLS, pose().pitch(-420)), HALO.color(tint(150, LIGHT)).scale(0.5f)))
            ParticleShapes.model(sl, model.lifetime(SEED_FALLS + 1).fade(1, 0).during(0, 0, pose().scale(0.4f)).during(0, up, pose().scale(1), Ease.OUT).during(0, SEED_FALLS, pose().forward(far)).during(0, up, pose().up(high), Ease.OUT).during(up, SEED_FALLS, pose().up(down), Ease.IN), from, yaw, 0, 0);
        ParticleShapes.burst(sl, TWIG, from, 4, 0.04, 0.12);
        birthLight(sl, from.add(0, 0.3, 0), 1.6f, 12, 0);
        Later.times(sl, 2, 2, 5, i -> {
            float t = (2f + 2 * i) / SEED_FALLS, k = Math.max(0, (t * SEED_FALLS - up) / (SEED_FALLS - up));
            ParticleShapes.spawn(sl, tinted(MOTE, 240, LIGHT).size(0.1f).gravity(0), from.add(way.x * t, high + (down - high) * k * k * k, way.z * t), Vec3.ZERO);
        });
        Later.run(sl, SEED_FALLS, () -> {
            leaves(sl, to, 6, 0.16);
            ParticleShapes.burst(sl, tinted(MOTE, 240, LIGHT), to, 9, 0.05, 0.16);
            ring(sl, ROUND_LIGHT.color(tint(220, LIGHT)).width(0.35f).lifetime(9), target.position(), 0.6 + target.getBbWidth());
            clawRing(sl, floor(sl, target.position()), 0.5 + target.getBbWidth() * 0.6, -0.9f, 4, 18, 0);
            play(sl, to, "seed_lands", 0.7f, 1);
        });
        play(sl, from, "seed_falls", 0.8f, 1);
    }

    // =========================
    // 2
    // =========================

    /** The ground bulges, a heap of pale stone comes up and stands; she lifts both arms, and the pieces of the vault fly up into her hands. */
    private static void supremeComes(LivingEntity who, ServerLevel sl, Vec3 ground) {
        cracks(sl, ground, 6.5f, 90);
        Later.times(sl, 0, 4, 9, i -> {
            Vec3 out = Vec3.directionFromRotation(0, i * 137.5f).scale(1.5 + 0.3 * i);
            dust(sl, ground.add(out), 1.4f);
            ParticleShapes.burst(sl, i % 2 == 0 ? CHIP.size(0.2f) : SOIL.size(0.15f), ground.add(out).add(0, 0.4, 0), 6, 0.12, 0.42);
        });
        spreading(sl, ROUND_SMOKE.color(tint(220, DUST)).width(1.6f).lifetime(22), ground, 1, 13);
        Later.run(sl, 44, () -> { if (!gone(who, sl)) play(sl, who.position().add(0, 11, 0), "supreme_lifts", 2, 1); });
        Later.run(sl, 60, () -> {
            if (gone(who, sl)) return;
            spreading(sl, ROUND_LIGHT.color(tint(230, SOUL)).width(1.6f).lifetime(26), who.position(), 2, 24);
            Later.times(sl, 0, 2, 8, i -> ParticleShapes.spawn(sl, tinted(GLINT, 255, 0xFFFFFF).size(0.8f), at(who, 0, 15, 0).add(SpellFx.jitter(2.4)), Vec3.ZERO));
        });
    }

    private static void supremeLives(Worn worn, long now, int mode) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (worn.comes(now)) return;
        int step = (int) Math.floorMod(now, (long) WALK);
        if (mode == GOES_ON && worn.mode == GOES_ON && who.onGround() && step % (WALK / 2) == 0) {                    // a foot comes down: the left one first
            Vec3 foot = floor(sl, at(who, step == 0 ? -0.65 : 0.65, 0.2, 1.9));
            cracks(sl, foot, 2.4f, 50);
            dust(sl, foot, 0.9f);
            ParticleShapes.burst(sl, CHIP.size(0.13f), foot.add(0, 0.2, 0), 7, 0.1, 0.3);
            ParticleShapes.burst(sl, SOIL.size(0.11f), foot.add(0, 0.2, 0), 5, 0.1, 0.26);
        }
        if (now % 12 == 0) ParticleShapes.spawn(sl, tinted(GLINT, 230, 0xEFFFE0).size(0.42f), at(who, (sl.getRandom().nextDouble() - 0.5) * 1.1, HOLLOW + (sl.getRandom().nextDouble() - 0.5) * 1.6, now % 24 == 0 ? 0.9 : -0.9), Vec3.ZERO);
        if (now % 18 == 0) ParticleShapes.spawn(sl, now % 36 == 0 ? CHIP.size(0.1f) : tinted(PUFF, 110, 0xCFC8B4).size(0.2f).endSize(0.6f).gravity(0.06f), at(who, 0, 15.4, 0.6).add(SpellFx.jitter(2.6).multiply(1, 0.3, 0.4)), Vec3.ZERO);   // the vault crumbles, a little, for ever
        if (now % 100 == 55) play(sl, at(who, 0, 11, 0), "supreme_strains", 0.8f, 1);
    }

    private static void supremeGoes(LivingEntity who, ServerLevel sl, Vec3 ground) {
        Later.times(sl, 6, 3, 9, i -> {
            Vec3 out = Vec3.directionFromRotation(0, i * 137.5f).scale(0.8 + 0.4 * i);
            dust(sl, ground.add(out), 1.8f);
            ParticleShapes.burst(sl, CHIP.size(0.18f), ground.add(out).add(0, 0.5, 0), 6, 0.12, 0.4);
        });
        spreading(sl, ROUND_SMOKE.color(tint(230, 0xCFC8B4)).width(1.6f).lifetime(24).delay(16), ground, 2, 13);
        cracks(sl, ground, 5, 70);
        Vec3 heart = who.position().add(0, HOLLOW, 0);
        Later.times(sl, 0, 1, 12, i -> ParticleShapes.spawn(sl, tinted(GLINT, 255, 0xFFFFFF).size(0.5f).lifetime(18, 8), heart.add(SpellFx.jitter(0.7)), new Vec3(0, 0.1, 0).add(SpellFx.jitter(0.2))));        // the stars go home
    }

    /** The ground breaks: cracks that stay for a while. */
    private static void cracks(ServerLevel sl, Vec3 ground, float size, int ticks) {
        ParticleShapes.model(sl, CRACKS.scale(size).lifetime(ticks).fade(0, ticks / 3).key(0, pose().scale(0.35f)).key(5, pose().scale(1f), Ease.OUT), ground.add(0, 0.04, 0), sl.getRandom().nextFloat() * 360, 0, 0);
    }

    private static void dust(ServerLevel sl, Vec3 ground, float size) {
        for (int i = 0; i < 5; i++) {
            Vec3 out = Vec3.directionFromRotation(0, i * 72 + sl.getRandom().nextFloat() * 50);
            ParticleShapes.spawn(sl, tinted(PUFF, 170, i % 2 == 0 ? DUST : 0xCFC8B4).size(0.4f * size).endSize(1.1f * size), ground.add(out.scale(0.5 * size)).add(0, 0.3, 0), out.scale(0.07 * size).add(0, 0.03, 0));
        }
    }

    // =========================
    // 1
    // =========================

    /** A sprout with two leaves; then the ground lifts, roots run out under it, and in two seconds there is an oak whose crown bursts open among the clouds. */
    private static void oakComes(LivingEntity who, ServerLevel sl, Vec3 ground) {
        birthLight(sl, ground.add(0, 0.9, 0), 2.4f, 22, 0);
        leaves(sl, ground.add(0, 0.6, 0), 6, 0.1);
        for (int i = 0; i < 4; i++) {
            int from = 18 + 9 * i;
            double out = 4 + 3.6 * i;
            Later.run(sl, from, () -> clawRing(sl, ground, out, 1.5f + 0.3f * (float) out / 4, 7 + (int) out / 2, 46, 0));
            spreading(sl, ROUND_SMOKE.color(tint(200, DUST)).width(1.2f).lifetime(12).delay(from), ground, out - 2, out + 2.4);
        }
        Later.times(sl, 20, 4, 9, i -> dust(sl, ground.add(Vec3.directionFromRotation(0, i * 137.5f).scale(3.2)), 1.5f));
        Later.times(sl, 18, 3, 13, i -> ParticleShapes.burst(sl, SOIL.size(0.16f), ground.add(Vec3.directionFromRotation(0, i * 97f).scale(2.8 + 0.4 * i)).add(0, 0.4, 0), 6, 0.14, 0.45));
        Later.run(sl, BURSTS, () -> {
            if (gone(who, sl)) return;
            Vec3 crown = who.position().add(0, 29, 0);
            for (int i = 0; i < 44; i++) ParticleShapes.spawn(sl, (i % 4 == 0 ? DEAD_LEAF : LEAF).size(0.34f).lifetime(60, 40), crown.add(SpellFx.jitter(9)), SpellFx.jitter(0.5));
            spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(1.6f).lifetime(26), ground, 3, 22);
            spreading(sl, ROUND_LIGHT.color(tint(220, LIGHT)).width(1.8f).lifetime(30), ground, 3, 30);
            play(sl, crown, "oak_crown", 2.6f, 1);
        });
    }

    private static void oakLives(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (worn.comes(now)) return;
        RandomSource random = sl.getRandom();
        if (now % 6 == 0) ParticleShapes.spawn(sl, (now % 24 == 0 ? DEAD_LEAF : LEAF).size(0.24f).lifetime(110, 40).gravity(0.4f), who.position().add((random.nextDouble() - 0.5) * 22, 18 + random.nextDouble() * 4, (random.nextDouble() - 0.5) * 22), new Vec3(0.05, 0, 0.02));
        if (now % 5 == 0) ParticleShapes.spawn(sl, tinted(MOTE, 220, LIGHT).size(0.12f).lifetime(50, 30), who.position().add((random.nextDouble() - 0.5) * 18, 1 + random.nextDouble() * 14, (random.nextDouble() - 0.5) * 18), new Vec3(0, 0.02, 0));     // small lights in its shade
        if (now % 200 == 40) play(sl, who.position().add(0, 9, 0), "oak_creaks", 1.2f, 1);
        if (now % 100 == 70) play(sl, who.position().add(0, 24, 0), "oak_rustles", 1.4f, 1);
    }

    /** Every leaf lets go at once; what is left goes back into the ground, and there lies a slice of all its years. */
    private static void oakGoes(ServerLevel sl, Vec3 ground) {
        Later.times(sl, 4, 2, 9, i -> {
            for (int k = 0; k < 14; k++) ParticleShapes.spawn(sl, (k % 3 == 0 ? DEAD_LEAF : LEAF).size(0.34f).lifetime(90, 50).gravity(0.6f), ground.add(0, 27 - i, 0).add(SpellFx.jitter(11).multiply(1, 0.6, 1)), SpellFx.jitter(0.16));
        });
        Later.times(sl, 12, 4, 8, i -> dust(sl, ground.add(Vec3.directionFromRotation(0, i * 137.5f).scale(3)), 1.6f));
        spreading(sl, ROUND_LEAVES.color(0xFFFFFFFF).width(1.4f).lifetime(28).delay(10), ground, 18, 2);
        ParticleShapes.model(sl, YEARS.color(tint(235, EGGSHELL)).scale(5).delay(40).lifetime(60).fade(4, 26).key(0, pose().pitch(-90).scale(0.2f)).key(12, pose().scale(1f), Ease.OUT).key(60, pose().roll(24), Ease.IN_OUT), ground.add(0, 0.1, 0), 0, 0, 0);
    }

    // =========================
    // 0
    // =========================

    /** Stars fall in from all around, pieces of night close round them, and for a moment there is a whole egg with the sky on it. Then it cracks open. */
    private static void sleeperComes(LivingEntity who, ServerLevel sl) {
        Later.times(sl, 0, 1, 24, i -> {
            Vec3 middle = who.position().add(0, HEART, 0), out = SpellFx.jitter(1).normalize();
            streak(sl, middle.add(out.scale(17)), out.scale(-14), i % 3 == 0 ? LIGHT : 0xF4FFE8, 0.34f, 12, 2.5 * (i % 2 == 0 ? 1 : -1));
        });
        Later.run(sl, 28, () -> {
            if (gone(who, sl)) return;
            Vec3 middle = who.position().add(0, HEART, 0);
            shines(who, sl, middle, 15, 22);
            spreading(sl, ROUND_LIGHT.color(tint(240, 0xF4FFE8)).width(1.8f).lifetime(26), who.position(), 6, 30);
            play(sl, middle, "shell_closes", 2.2f, 1);
        });
        ParticleShapes.modelOnTurning(sl, SHELL_CAST.unseenByWearer().shownWhileHidden().delay(8).lifetime(48).during(0, 0, pose().scale(1.9f).spin(-70)).during(0, 20, pose().scale(1).spin(0), Ease.IN_OUT).during(0, 0, frame(0.9)).during(0, 20, frame(0), Ease.IN)
                .during(30, 48, frame(1), Ease.OUT).during(36, 48, pose().alpha(0)), who, new Vec3(0, HEART, 0), 0, 0, 0);          // the pieces it will lack: for a moment they are there
        Later.run(sl, 38, () -> {
            if (gone(who, sl)) return;
            for (int i = 0; i < 22; i++) {
                Vec3 out = SpellFx.jitter(1).normalize();
                ParticleShapes.spawn(sl, SHELL.size(0.24f), who.position().add(0, HEART, 0).add(out.scale(5.8)), out.scale(0.25));
            }
            play(sl, who.position().add(0, HEART, 0), "shell_cracks", 1.8f, 1);
        });
        lightInView(who, 50);
    }

    private static void sleeperLives(Worn worn, long now) {
        LivingEntity who = worn.who;
        ServerLevel sl = worn.sl;
        if (worn.comes(now)) return;
        Vec3 middle = who.position().add(0, HEART, 0);
        if (now % 4 == 0) {                                                                             // the dust of stars it lies in
            Vec3 out = SpellFx.jitter(1).normalize();
            ParticleShapes.spawn(sl, tinted(MOTE, 235, now % 12 == 0 ? LIGHT : 0xF4FFE8).size(0.14f).gravity(0).lifetime(34, 14), middle.add(out.scale(6.4)), out.cross(Spells.UP).scale(0.06));
        }
        if (now % 14 == 0) ParticleShapes.spawn(sl, tinted(GLINT, 255, 0xFFFFFF).size(0.6f), middle.add(SpellFx.jitter(1).normalize().scale(6.6)), Vec3.ZERO);
        if (now % 100 == 0) play(sl, middle, "sleeper_breathes", 1.3f, 1);                              // in; out again by itself
        if (now % 50 == 20) play(sl, middle, "sleeper_heart", 0.8f, 1);
    }

    /** It turns over in its sleep: the wings lift, it rolls once round itself, and the shell is thrown apart and drifts back. */
    private static void turnsOver(Worn worn, long now) {
        int length = TURN_TICKS + untilDue(now + TURN_TICKS) + OVERLAP;
        worn.busy = now + TURN_TICKS;
        send(worn, now, length, (part, model, i) -> settles(worn.last[i] == null || part.turns == null ? model : part.turns.apply(held(model, part, worn, now, i)), part, worn, now, TURN_TICKS - 1, TURN_TICKS, length));
        edges(worn, now, length, 0);
        ServerLevel sl = worn.sl;
        LivingEntity who = worn.who;
        play(sl, who.position().add(0, HEART, 0), "sleeper_turns", 2.2f, 1);
        Later.run(sl, 24, () -> {
            if (gone(who, sl)) return;
            Vec3 middle = who.position().add(0, HEART, 0);
            shines(who, sl, middle, 13, 30);
            for (int i = 0; i < 16; i++) {
                Vec3 out = SpellFx.jitter(1).normalize();
                ParticleShapes.spawn(sl, i % 3 == 0 ? SHELL.size(0.2f) : i % 3 == 1 ? LEAF.size(0.2f) : tinted(MOTE, 255, LIGHT).size(0.2f), middle.add(out.scale(4.5)), out.scale(0.32));
            }
        });
    }

    private static void sleeperGoes(LivingEntity who, ServerLevel sl) {
        Vec3 middle = who.position().add(0, HEART, 0);
        birthLight(sl, middle, 12, 34, 8);
        for (int i = 0; i < 26; i++) {
            Vec3 out = SpellFx.jitter(1).normalize();
            ParticleShapes.spawn(sl, i % 2 == 0 ? SHELL.size(0.24f) : tinted(GLINT, 255, 0xF4FFE8).size(0.5f).lifetime(24, 12), middle.add(out.scale(5.6)), out.scale(0.3));
        }
        spreading(sl, ROUND_LIGHT.color(tint(230, 0xF4FFE8)).width(1.6f).lifetime(28), who.position(), 4, 26);
    }

    // =========================
    // Small things
    // =========================

    /** A place on the body of a form: so far to its right, up, ahead (blocks). */
    private static Vec3 at(LivingEntity who, double right, double up, double ahead) {
        Vec3 front = Vec3.directionFromRotation(0, who.yBodyRot);
        return who.position().add(front.scale(ahead)).add(front.cross(Spells.UP).scale(right)).add(0, up, 0);
    }

    private static boolean gone(LivingEntity who, ServerLevel sl) {
        return who.isRemoved() || who.level() != sl || !WORN.containsKey(who.getUUID());
    }
}
