package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.Sign;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFx.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxForms.thrownUp;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxRules.RAYS;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxRules.thing;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer.TailDevourerFxSky.*;

/**
 * Looks and sounds of The Third Layer (Sequence 0): a food box of old bronze as tall as a house opens before everyone, layer by layer, and out of the third one the
 * dark goes up. The sky over 64 blocks is a mouth. Before each of its six courses a dish is set before everybody inside and its cover is lifted, so they see
 * what goes next; then it goes. The mouth hangs in the world, the same for all; the box and the dishes are for each player themselves.
 *
 *   emotions and memories   masks and portraits whirl up out of the ground, pink and blue
 *   spirit, consciousness   pale ghosts leave everybody, and all colour with them
 *   flesh and blood         red threads run up from the earth, and the sky has a heartbeat, twice
 *   night and day           sun and moon are bitten out of the sky; then nobody but the caster sees anything
 *   good, evil, order...    a golden net over the world snaps, feathers and lightning fall upward
 *   the rules of the world  teeth come out of the ground to meet the mouth that comes down
 *
 * Models: tools/model_gen/tail_devourer/feast.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class TailDevourerFxLayer {
    private TailDevourerFxLayer() {}

    // =========================
    // The models (feast.py)
    // =========================
    private static final ModelFx MOUTH = solid("highest/sky_mouth").frames(4).smooth(), SKIN = lying("highest/sky_skin"), EYES = lying("highest/sky_eyes").frames(3).smooth();
    static final ModelFx DOME = solid("highest/teeth_dome").frames(5).smooth();
    private static final ModelFx LID = solid("highest/box_lid"), TIER = solid("highest/box_tier"), LOW = solid("highest/box_low");
    private static final ModelFx PLATTER = solid("platter"), CLOCHE = solid("cloche"), COURSES = solid("highest/courses").pivot(8, 16, 8).frames(6);

    // =========================
    // Numbers
    // =========================
    /** Half the width the mouth and the dome are made for (blocks), and how high over the ground a mouth of 64 blocks hangs. */
    static final float MADE_FOR = 1.5f;
    private static final double HIGH = 46;
    /** The frame at which its teeth meet; below it the lips would draw together to a knot. */
    private static final float SHUT = 0.72f;
    /** The skin of the sky is drawn along with the lips to this part of its width; the dark behind them is so wide then. */
    private static final float DRAWN = 0.62f, GAP = 3.3f;
    /** When the sky is a mouth (the sound was made for it), when it is all there, and when each course is bitten off. */
    private static final int OPENS = 30, BEGINS = 22, BITES = 6, SHUTS = 10;
    /** The first dish waits until the sky has opened. */
    private static final int FIRST_DISH = 40;
    private static final int COURSE_TICKS = 100, LIVES = 130, DARK_TICKS = 280;
    /** The teeth of the last course need so long to stand up. */
    private static final int TEETH_FIRST = 26;
    private static final double TEETH_RADIUS = 24;
    /** So near to the ground it comes for the last course: its teeth end just over their heads. */
    private static final double LOWEST = 21;
    /** The box: how large, how far off; the dish. */
    private static final float BOX = 4.6f, DISH = 7.8f;
    private static final double BOX_AWAY = 27;

    /** The night it brings, and how far one sees in it. */
    private static final int NIGHT = 0x2A0A18;
    private static final float CLEAR = 70, FAR = 210;
    private static final int[] COLOURS = {0xF29AC0, 0x9AC8F2, 0xE05A6A, 0xF2D27A, 0xC0A0F0, 0xF2EAD8};
    private static final List<List<String>> DISHES = List.of(List.of("emotions", "memories"), List.of("spirit", "consciousness"), List.of("flesh", "blood"), List.of("day_night"), List.of("good_evil", "order", "disaster"), List.of("world"));
    private static final List<String> THE_RULES = List.of("light", "fire", "gravity", "healing", "edges", "armour", "shots", "passage");

    /** One of them, open now. */
    private static final class Layer {
        final ServerLevel sl;
        final Vec3 at;
        final double radius, high;
        final float k, yaw;
        final long began;
        final int id;
        final LivingEntity caster;
        int skins;
        long lastCourse = Long.MIN_VALUE / 2, darkUntil;
        int course;
        List<Sign> dishes = List.of();

        Layer(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
            this.caster = caster;
            this.sl = sl;
            this.at = at;
            this.radius = radius;
            double free = TailDevourerFxSky.roof(sl, at, HIGH);
            high = Math.max(14, free);
            k = (float) (radius / MADE_FOR * Math.max(0.35, high / HIGH));
            yaw = caster.getYRot() + 180;
            began = sl.getGameTime();
            id = ++layers;
        }

        String tag(String part) { return "td_layer_" + id + part; }
        Vec3 mouth() { return at.add(0, high, 0); }
        boolean isOpen() { return OPEN.get(at) == this; }
    }

    /** Those that are open now, by the place they were opened at. */
    private static final Map<Vec3, Layer> OPEN = new HashMap<>();
    private static int layers;

    @SubscribeEvent
    public static void onTailDevourerFxLayerServerStops(ServerStoppingEvent event) {
        OPEN.clear();
    }

    // =========================
    // It opens
    // =========================

    static void opens(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        Layer layer = new Layer(caster, sl, at, radius);
        long now = sl.getGameTime();
        OPEN.values().removeIf(old -> now - old.began > ticks + 600L);
        OPEN.put(at, layer);
        play(sl, at, "layer_opens", 1f, 1f);
        for (ServerPlayer viewer : watching(sl, at, SEEN)) box(layer, viewer);
        dark(sl, at, 6, OPENS + 20, 4);
        Later.run(sl, BEGINS, () -> {
            if (layer.isOpen()) theSkyOpens(layer);
        });
        Later.repeat(sl, 20, ticks + 40, t -> {
            if (!layer.isOpen()) return false;
            if (t >= BEGINS - 2) veils(layer);
            return true;
        });
    }

    /** One player's box: it stands in the air before them. The lid goes, the first layer goes, the second; in the third there are only teeth. */
    private static void box(Layer layer, ServerPlayer viewer) {
        Vec3 way = layer.at.subtract(viewer.position()).multiply(1, 0, 1);
        way = way.length() < 12 ? Spells.flatLook(viewer) : way.normalize();
        Vec3 foot = viewer.position().add(way.scale(BOX_AWAY)).add(0, 1.2, 0);
        float yaw = Spells.yawOf(way.scale(-1)) + 24, tier = BOX * 10 / 16f;
        int gone = OPENS + 16;
        ModelFx part = LOW.scale(BOX).lifetime(gone).fade(2, 8).during(0, 0, ModelFx.pose().up(-6).scale(0.6f)).during(0, 5, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK).during(OPENS - 4, OPENS, ModelFx.pose().scale(1.12f), ModelFx.Ease.OUT)
                .during(OPENS, gone, ModelFx.pose().scale(0.5f).up(5), ModelFx.Ease.IN);
        ParticleShapes.modelFor(viewer, part, foot, yaw, 0, 0);
        for (int i = 1; i <= 3; i++) {                                                            // the second layer, the first, the lid: from below, and they leave from above
            boolean lid = i == 3;
            int leaves = lid ? 7 : i == 2 ? 13 : 19;
            float rest = i * tier, side = i == 2 ? -9 : 9;
            ModelFx above = (lid ? LID : TIER).scale(BOX).lifetime(leaves + 14).fade(2, 6).during(0, 0, ModelFx.pose().up(rest - 6).scale(0.6f)).during(0, 5, ModelFx.pose().up(rest).scale(1f), ModelFx.Ease.OUT_BACK);
            above = lid ? above.during(leaves, leaves + 8, ModelFx.pose().up(rest + 9).pitch(-50).forward(-5), ModelFx.Ease.OUT) : above.during(leaves, leaves + 3, ModelFx.pose().up(rest + 1.2f), ModelFx.Ease.OUT).during(leaves + 2, leaves + 12, ModelFx.pose().right(side).yaw(side * 4), ModelFx.Ease.IN_OUT);
            ParticleShapes.modelFor(viewer, above, foot, yaw, 0, 0);
        }
        Vec3 inside = foot.add(0, tier, 0);
        for (int i = 0; i < 9; i++) {                                                             // what was kept in it goes up
            Vec3 up = new Vec3((i % 3 - 1) * 5, 34, (i / 3 - 1) * 5);
            streakFor(viewer, inside.add(SpellFx.jitter(1.6)), up, i % 3 == 0 ? COPPER : i % 3 == 1 ? 0x5A1428 : 0x2A0C16, 3.6f, 13, 19 + i, (i % 2 == 0 ? 6 : -6), 3);
        }
        for (int i = 0; i < 3; i++) frontFor(viewer, inside.add(0, i * 2.4, 0), 2, 8 + 3 * i, tint(220, WINE), 0.8, 20 + 4 * i, 12);
        Later.run(layer.sl, 19, () -> farBurst(viewer, WISP.size(1.1f).endSize(2.4f).lifetime(26, 10), inside, 12, 2.6, 0.3));
    }

    private static void theSkyOpens(Layer layer) {
        int in = OPENS - BEGINS;
        Moves grows = (model, frames) -> {
            ModelFx m = model.during(0, 0, ModelFx.pose().scale(0.03f)).during(0, in, ModelFx.pose().scale(1.06f), ModelFx.Ease.OUT).during(in, in + 8, ModelFx.pose().scale(1f), ModelFx.Ease.IN_OUT);
            return frames == 0 ? m : m.during(0, in - 4, ModelFx.pose().frame(0.4f)).during(in - 4, in + 2, ModelFx.pose().frame(3), ModelFx.Ease.OUT);
        };
        show(layer, grows, in + 10, 8);
        waves(layer.sl, layer.at, layer.radius, tint(230, WINE), 24, 4, 4);
        Later.run(layer.sl, in, () -> {
            for (ServerPlayer viewer : watching(layer.sl, layer.at, layer.radius + 40)) for (int i = 0; i < 10; i++) falls(viewer, layer);
        });
    }

    /** Dust and dark come down from the lips. */
    private static void falls(ServerPlayer viewer, Layer layer) {
        Vec3 at = around(viewer, layer.sl, layer.at, layer.radius).add(0, 9, 0);
        far(viewer, WISP.size(0.7f).endSize(1.4f).lifetime(40, 16).gravity(0.06f), at, new Vec3(0, -0.12, 0));
    }

    // =========================
    // The mouth in the sky
    // =========================

    /** How the mouth moves for a while. frames: 0 when this part has none (the skin of the sky, the dark in the throat). */
    private interface Moves { ModelFx on(ModelFx model, int frames); }

    /** The mouth, anew, for whoever has come since; the one before is taken away as soon as it stands. from: the tick its steady breath begins. */
    private static void show(Layer layer, Moves moves, int from, int in) {
        ServerLevel sl = layer.sl;
        String tag = layer.tag("m" + layer.skins % 2), old = layer.tag("m" + (layer.skins + 1) % 2);
        layer.skins++;
        float k = layer.k;
        ModelFx mouth = moves.on(MOUTH.tag(tag).scale(k).lifetime(LIVES).fade(0, 4), 4);
        for (int t = from; t < LIVES; t += 26) mouth = mouth.during(t, t + 12, ModelFx.pose().frame(2.2f), ModelFx.Ease.IN_OUT).during(t + 13, t + 26, ModelFx.pose().frame(3), ModelFx.Ease.IN_OUT);
        ParticleShapes.model(sl, mouth, layer.mouth(), layer.yaw, 0, 0);
        ParticleShapes.model(sl, moves.on(SKIN.tag(tag).scale(k).lifetime(LIVES).fade(in, 4), 0), layer.mouth(), layer.yaw, 0, 0);
        ParticleShapes.model(sl, moves.on(HOLE.tag(tag).scale(k * 0.62f).lifetime(LIVES).fade(in, 4), 0).during(0, LIVES, ModelFx.pose().roll(-2 * LIVES)), layer.mouth().add(0, k * 1.15, 0), layer.yaw, 90, 0);
        ModelFx eyes = moves.on(EYES.tag(tag).scale(k).lifetime(LIVES).fade(in, 4), 3);
        for (int t = from + 30; t < LIVES - 6; t += 44) eyes = eyes.during(t, t + 3, ModelFx.pose().frame(0)).during(t + 3, t + 8, ModelFx.pose().frame(2), ModelFx.Ease.OUT);
        ParticleShapes.model(sl, eyes, layer.mouth(), layer.yaw, 0, 0);
        if (layer.skins > 1) Later.run(sl, 1, () -> ParticleShapes.clearModels(sl, layer.at, old));
    }

    /** It comes down, bites off, chews three times and goes back up. down: how far (blocks). */
    private static Moves chews(float down) {
        return (model, frames) -> {
            ModelFx m = model.during(0, 3, ModelFx.pose().up(down * 0.12f), ModelFx.Ease.OUT).during(3, BITES, ModelFx.pose().up(-down), ModelFx.Ease.IN).during(BITES + 5, BITES + 20, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT);
            if (frames == 0) return m.during(3, BITES, ModelFx.pose().scale(DRAWN), ModelFx.Ease.IN).during(BITES + 3, BITES + 8, ModelFx.pose().scale(0.86f), ModelFx.Ease.OUT).during(BITES + 9, BITES + 12, ModelFx.pose().scale(DRAWN + 0.03f), ModelFx.Ease.IN)      // the sky is pulled along
                    .during(BITES + 14, BITES + 18, ModelFx.pose().scale(0.86f), ModelFx.Ease.OUT).during(BITES + 19, BITES + 22, ModelFx.pose().scale(DRAWN + 0.03f), ModelFx.Ease.IN).during(BITES + 24, BITES + 34, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
            if (frames == 3) return m.during(0, 0, ModelFx.pose().frame(2)).during(BITES - 2, BITES, ModelFx.pose().frame(0.3f)).during(BITES + 6, BITES + 12, ModelFx.pose().frame(2), ModelFx.Ease.OUT);
            return m.during(0, 0, ModelFx.pose().frame(3)).during(3, BITES, ModelFx.pose().frame(SHUT), ModelFx.Ease.IN).during(BITES + 3, BITES + 8, ModelFx.pose().frame(1.5f), ModelFx.Ease.OUT).during(BITES + 9, BITES + 12, ModelFx.pose().frame(SHUT + 0.1f), ModelFx.Ease.IN)
                    .during(BITES + 14, BITES + 18, ModelFx.pose().frame(1.4f), ModelFx.Ease.OUT).during(BITES + 19, BITES + 22, ModelFx.pose().frame(SHUT + 0.1f), ModelFx.Ease.IN).during(BITES + 24, BITES + 34, ModelFx.pose().frame(3), ModelFx.Ease.OUT);
        };
    }

    /** Where the lips draw together there is no sky behind them, only the dark: it lies there from this tick until they are open again. */
    private static void behind(Layer layer, int shut, int until) {
        float k = layer.k;
        ParticleShapes.model(layer.sl, HOLE.scale(k * GAP).lifetime(until).fade(0, 9).during(0, 0, ModelFx.pose().scale(0.3f)).during(Math.max(0, shut - 3), shut, ModelFx.pose().scale(1f), ModelFx.Ease.IN).during(0, until, ModelFx.pose().roll(until * 0.6f)),
                layer.mouth().add(0, k * 0.22, 0), layer.yaw, 90, 0);
    }

    /** The colour of the air under it: wine, and a breath of what is eaten next. After the fourth course it is black for everyone but its caster. */
    private static void veils(Layer layer) {
        boolean black = layer.sl.getGameTime() < layer.darkUntil;
        int colour = blend(0.8f, blend(0.35f, NIGHT, COLOURS[Mth.clamp(layer.course - 1, 0, 5)]), NIGHT);
        for (ServerPlayer viewer : watching(layer.sl, layer.at, layer.radius + 24)) {
            if (black && viewer != layer.caster && viewer.distanceToSqr(layer.at) < layer.radius * layer.radius) FogVeil.show(viewer, 0x040206, 7, 34, 30);
            else FogVeil.show(viewer, colour, CLEAR, FAR, 34);
        }
    }

    // =========================
    // The next course is set before them
    // =========================

    static void next(ServerLevel sl, Vec3 at, int course) {
        Layer layer = OPEN.get(at);
        if (layer == null || course < 1 || course > COLOURS.length) return;
        layer.course = course;
        int wait = sl.getGameTime() - layer.began < 10 ? FIRST_DISH : BITES + 18;
        Later.run(sl, wait, () -> {
            if (!layer.isOpen() || layer.course != course) return;
            play(sl, at, "course_next", 1f, 1f);
            layer.dishes = before(sl, at, layer.radius + 40, DISH);
            for (Sign sign : layer.dishes) dish(layer, sign, course, COURSE_TICKS - wait + 3);
        });
        if (course == COLOURS.length) Later.run(sl, COURSE_TICKS - TEETH_FIRST, () -> {
            if (layer.isOpen()) teethStandUp(layer);
        });
    }

    /** A covered plate rises before them, its cover is lifted, and there it is. Under it: how far the meal has come. */
    private static void dish(Layer layer, Sign sign, int course, int ticks) {
        String tag = layer.tag("dish");
        float k = sign.size() / 1.5f;
        int rgb = COLOURS[course - 1], lifts = 7;
        Vec3 plate = sign.spot(0, -0.5, 0);
        float yaw = sign.yaw(), lean = 14;
        ParticleShapes.modelFor(sign.viewer(), PLATTER.tag(tag).scale(k * 1.05f).lifetime(ticks).fade(1, 6).during(0, 0, ModelFx.pose().up(-0.6f * sign.size()).scale(0.5f)).during(0, 5, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK), plate, yaw, lean, 0);
        ParticleShapes.modelFor(sign.viewer(), CLOCHE.tag(tag).scale(k * 1.3f).lifetime(lifts + 9).fade(1, 6).during(0, 0, ModelFx.pose().up(-0.6f * sign.size()).scale(0.5f)).during(0, 5, ModelFx.pose().up(0).scale(1f), ModelFx.Ease.OUT_BACK)
                .during(lifts, lifts + 9, ModelFx.pose().up(0.9f * sign.size()).right(0.45f * sign.size()).roll(36), ModelFx.Ease.OUT), plate, yaw, lean, 0);
        sign.show(RAYS.tag(tag).color(tint(200, rgb)).scale(sign.size() * 0.5f).delay(lifts + 1).lifetime(ticks - lifts - 1).fade(3, 8).key(0, ModelFx.pose().scale(0.3f).roll(0)).key(8, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(ticks - lifts, ModelFx.pose().roll(70)), sign.spot(0, 0.02, -0.3));
        List<String> things = DISHES.get(course - 1);
        for (int i = 0; i < things.size(); i++) {
            ModelFx one = thing(things.get(i)).tag(tag).scale(size(sign, things.size())).delay(lifts + i * 2).lifetime(ticks - lifts - i * 2).fade(0, 1).during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK);
            for (int t = 8 + 6 * i; t + 24 < ticks; t += 24) one = one.during(t, t + 12, ModelFx.pose().up(0.05f * sign.size()), ModelFx.Ease.IN_OUT).during(t + 12, t + 24, ModelFx.pose().up(0), ModelFx.Ease.IN_OUT);
            sign.show(one, spot(sign, things.size(), i));
        }
        if (course == COLOURS.length) for (int i = 0; i < THE_RULES.size(); i++) {
            double a = Math.TAU * i / THE_RULES.size();
            sign.show(thing(THE_RULES.get(i)).tag(tag).scale(sign.size() * 0.115f).delay(lifts + 4 + i).lifetime(ticks - lifts - 4 - i).fade(0, 1).during(0, 0, ModelFx.pose().scale(0.1f)).during(0, 5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK), sign.spot(Math.sin(a) * 0.56, 0.04 + Math.cos(a) * 0.42, 0.05));
        }
        sign.show(COURSES.tag(tag).scale(sign.size() * 0.4f).lifetime(ticks).fade(4, 6).key(0, ModelFx.pose().frame(course - 1)), sign.spot(0, -0.72, 0));
        Later.run(layer.sl, lifts, () -> farBurst(sign.viewer(), tinted(PUFF, 170, blend(0.4f, STEAM, rgb)).size(sign.size() * 0.07f).endSize(sign.size() * 0.16f), sign.spot(0, -0.2, 0.1), 7, sign.size() * 0.35, 0.05));
    }

    private static float size(Sign sign, int many) { return sign.size() * (many == 1 ? 0.42f : many == 2 ? 0.27f : 0.2f); }
    private static Vec3 spot(Sign sign, int many, int i) { return sign.spot((i - (many - 1) / 2.0) * (many == 2 ? 0.58 : 0.46), many == 1 ? 0.04 : -0.06, 0.02 * i); }

    // =========================
    // Eaten
    // =========================

    static void course(LivingEntity caster, ServerLevel sl, Vec3 at, int course) {
        Layer layer = OPEN.get(at);
        if (layer == null || course < 1 || course > COLOURS.length) return;
        layer.lastCourse = sl.getGameTime();
        int rgb = COLOURS[course - 1];
        play(sl, at, "course_" + course, 1f, 1f);
        show(layer, chews((float) (course == COLOURS.length ? layer.high - LOWEST : 9)), BITES + 36, 0);
        behind(layer, BITES, BITES + 33);
        for (Sign sign : layer.dishes) goesUp(layer, sign, course);
        List<ServerPlayer> all = watching(sl, at, layer.radius + 48);
        switch (course) {
            case 1 -> emotionsAndMemories(layer, all);
            case 2 -> spiritAndConsciousness(layer, all);
            case 3 -> fleshAndBlood(layer, caster, all);
            case 4 -> nightAndDay(layer);
            case 5 -> goodAndEvil(layer, all);
            default -> theWorld(layer);
        }
        Later.run(sl, BITES, () -> waves(sl, at, layer.radius, tint(170, rgb), 18, 3, 3.4));
    }

    /** The dish leaves the plate for the sky. */
    private static void goesUp(Layer layer, Sign sign, int course) {
        sign.clear(layer.tag("dish"));
        List<String> things = DISHES.get(course - 1);
        float high = (float) Math.max(10, layer.mouth().y - sign.at().y);
        for (int i = 0; i < things.size(); i++) {
            Vec3 spot = spot(sign, things.size(), i);
            ParticleShapes.modelFor(sign.viewer(), thing(things.get(i)).scale(size(sign, things.size())).lifetime(9).fade(0, 2).key(0, ModelFx.pose()).key(2, ModelFx.pose().up(-0.1f * sign.size()).scale(1.1f)).key(9, ModelFx.pose().up(high).scale(0.8f).roll(i % 2 == 0 ? 300 : -300), ModelFx.Ease.IN), spot, sign.yaw(), 0, 0);
            streakFor(sign.viewer(), spot, new Vec3(0, high, 0), COLOURS[course - 1], 1.6f, 9, 2, 0, 0);
        }
    }

    /** Small things leave the ground all round everybody and whirl up into the mouth. */
    private static void rises(Layer layer, String what, int argb, float size, int count, int ticks, float turns) {
        RandomSource random = layer.sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 spot = layer.at.add(Vec3.directionFromRotation(0, i * 137.5f + random.nextInt(30)).scale(layer.radius * 0.72 * Math.sqrt((i + 0.6) / count)));
            Vec3 from = Spells.groundAt(layer.caster, layer.sl, spot.add(0, 1, 0)).add(0, 0.6, 0);
            float high = (float) Math.max(8, layer.mouth().y - from.y - 4), in = (float) layer.at.subtract(from).horizontalDistance() * 0.45f;
            ParticleShapes.model(layer.sl, thing(what).color(argb).scale(size * (0.8f + 0.5f * random.nextFloat())).delay(random.nextInt(8)).lifetime(ticks).fade(2, 5).during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 6, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK)
                    .during(0, ticks, ModelFx.pose().up(high), ModelFx.Ease.IN).during(0, ticks, ModelFx.pose().forward(in), ModelFx.Ease.IN).during(0, ticks, ModelFx.pose().spin(turns * (i % 2 == 0 ? 1 : -1))), from, Spells.yawOf(layer.at.subtract(from).add(0.01, 0, 0)), 0, 0);
        }
    }

    /** The same close round each player, seen only by them: whatever is eaten is eaten out of their own hands as well. */
    private static void risesFrom(Layer layer, ServerPlayer viewer, String what, float size, int count, int ticks, float turns) {
        RandomSource random = layer.sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 from = beforeThem(viewer, layer.sl, layer.at, layer.radius, 5, 15).add(0, 0.7, 0);
            float high = (float) Math.max(8, layer.mouth().y - from.y - 4);
            ParticleShapes.modelFor(viewer, thing(what).scale(size * (0.8f + 0.4f * random.nextFloat())).delay(i * 2).lifetime(ticks).fade(2, 5).during(0, 0, ModelFx.pose().scale(0.2f)).during(0, 7, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(0, ticks, ModelFx.pose().up(high), ModelFx.Ease.IN)
                    .during(0, ticks, ModelFx.pose().spin(turns * (i % 2 == 0 ? 1 : -1)), ModelFx.Ease.IN), from, yawToward(viewer, from), 0, 0);
        }
    }

    private static void emotionsAndMemories(Layer layer, List<ServerPlayer> all) {
        rises(layer, "emotions", 0xFFFFFFFF, 0.9f, 8, 30, 560);
        rises(layer, "memories", 0xFFFFFFFF, 0.8f, 8, 34, 420);
        for (ServerPlayer viewer : all) {
            risesFrom(layer, viewer, "emotions", 0.8f, 4, 30, 200);
            risesFrom(layer, viewer, "memories", 0.75f, 4, 33, 160);
        }
        for (ServerPlayer viewer : all) for (int i = 0; i < 14; i++) {
            Vec3 from = around(viewer, layer.sl, layer.at, layer.radius).add(0, 0.5, 0);
            streakFor(viewer, from, new Vec3(0, 26, 0), i % 2 == 0 ? 0xF29AC0 : 0x8AC0F0, 1.1f, 14, i, i % 3 * 3 - 3, 2);
            if (i < 7) far(viewer, RAG.color(i % 2 == 0 ? 0xFFF2EAD8 : 0xFFF29AC0).size(0.3f).endSize(0.2f).gravity(-0.05f).lifetime(50, 14), from, new Vec3(0, 0.14, 0));
        }
    }

    /** Out of everyone who can see it goes something pale, and for a moment the world is grey. */
    private static void spiritAndConsciousness(Layer layer, List<ServerPlayer> all) {
        rises(layer, "spirit", 0xD8FFFFFF, 1.3f, 10, 40, 0);
        rises(layer, "consciousness", 0xFFFFFFFF, 0.8f, 5, 34, 200);
        for (int i = 0; i < 3; i++) front(layer.sl, layer.at, layer.radius * (1 - 0.1 * i), 2, tint(220, i == 1 ? 0xFFFFFF : 0x9AC8F2), 3, i * 6, 20);
        for (ServerPlayer viewer : all) {
            if (viewer != layer.caster) FogVeil.show(viewer, 0x9AA4B4, 6, 60, 12);
            risesFrom(layer, viewer, "spirit", 0.9f, 4, 40, 0);
            risesFrom(layer, viewer, "consciousness", 0.6f, 2, 34, 120);
            for (int i = 0; i < 12; i++) far(viewer, tinted(PUFF, 190, 0xCFE8FF).size(0.5f).endSize(1.1f).gravity(-0.05f).lifetime(44, 14), around(viewer, layer.sl, layer.at, layer.radius).add(0, 0.6, 0), new Vec3(0, 0.1, 0));
        }
    }

    /** Red threads hang from the sky to the ground, and it drinks: two beats of a heart. What it drinks, its caster has. */
    private static void fleshAndBlood(Layer layer, LivingEntity caster, List<ServerPlayer> all) {
        for (ServerPlayer viewer : all) {
            risesFrom(layer, viewer, "flesh", 0.75f, 3, 32, 40);
            risesFrom(layer, viewer, "blood", 0.7f, 2, 35, 40);
            RandomSource random = layer.sl.getRandom();
            for (int i = 0; i < 22; i++) {
                Vec3 foot = around(viewer, layer.sl, layer.at, layer.radius), top = layer.mouth().add((foot.x - layer.at.x) * 0.4, 0, (foot.z - layer.at.z) * 0.4);
                farLine(viewer, THREAD.color(tint(235, i % 4 == 0 ? 0xFF8A94 : 0xC02038)).width(0.16f + 0.2f * random.nextFloat()).delay(i / 3).lifetime(40).sweep(9), foot, top);
                if (i % 2 == 0) streakFor(viewer, foot, top.subtract(foot), 0xE05A6A, 1.2f, 14, 6 + i, 0, 0);
            }
        }
        for (int beat = 0; beat < 2; beat++) Later.run(layer.sl, BITES + beat * 12, () -> {
            for (ServerPlayer viewer : watching(layer.sl, layer.at, layer.radius)) if (viewer != caster) FogVeil.show(viewer, 0xA01828, 5, 58, 5);
            waves(layer.sl, layer.at, layer.radius, tint(230, 0xC02038), 11, 1, 5);
        });
        Later.times(layer.sl, BITES + 4, 2, 8, i -> {
            if (caster.isAlive() && caster.level() == layer.sl) streak(layer.sl, layer.mouth().add(SpellFx.jitter(8)), chest(caster).add(0, -0.4, 0).subtract(layer.mouth()), 0xE05A6A, 1.5f, 11, (i % 3 - 1) * 5, 2);
        });
    }

    /** A sun with a moon in it, as wide as a hill, is bitten three times, and it is dark. */
    private static void nightAndDay(Layer layer) {
        for (Sign sign : before(layer.sl, layer.at, layer.radius + 48, DISH * 2.2f)) {
            float k = sign.size() / 2;
            Vec3 spot = sign.spot(0, 0.1, -0.5);
            sign.show(RAYS.color(tint(220, 0xF2D27A)).scale(k * 1.15f).lifetime(20).fade(2, 4).key(0, ModelFx.pose().scale(0.4f)).key(4, ModelFx.pose().scale(1f), ModelFx.Ease.OUT).key(BITES + 2, ModelFx.pose().scale(0.8f).roll(12)).key(20, ModelFx.pose().scale(0.1f).roll(40), ModelFx.Ease.IN), sign.spot(0, 0.1, -0.7));
            sign.show(thing("day_night").scale(k).lifetime(26).fade(2, 3).during(0, 0, ModelFx.pose().scale(0.3f)).during(0, 5, ModelFx.pose().scale(1f), ModelFx.Ease.OUT_BACK).during(BITES, BITES, ModelFx.pose().frame(1)).during(BITES + 6, BITES + 6, ModelFx.pose().frame(2)).during(BITES + 12, BITES + 12, ModelFx.pose().frame(3))
                    .during(BITES, BITES + 2, ModelFx.pose().roll(9)).during(BITES + 6, BITES + 8, ModelFx.pose().roll(-8)).during(BITES + 12, 26, ModelFx.pose().roll(0).scale(0.2f), ModelFx.Ease.IN), spot);
            Vec3 way = sign.right().scale(-1).add(sign.up().scale(-0.6)).normalize();
            for (int i = 0; i < 3; i++) sign.along(snapping(sign.size() * 0.55f, 6, 5).delay(i * 6), sign.at().add(way.scale((-0.36 + 0.24 * i) * sign.size())), way);
        }
        layer.darkUntil = layer.sl.getGameTime() + DARK_TICKS;
        Later.run(layer.sl, BITES + 14, () -> {
            if (layer.isOpen()) veils(layer);
        });
    }

    /** A net of gold holds the world for a moment. Then its lines break one after another, and lightning falls upward. */
    private static void goodAndEvil(Layer layer, List<ServerPlayer> all) {
        RandomSource random = layer.sl.getRandom();
        for (ServerPlayer viewer : all) {
            Vec3 net = new Vec3(viewer.getX(), viewer.getY() + 12, viewer.getZ());
            TailDevourerFxRules.lattice(viewer, net, 30, 6, 0xE0E0C060, 0, 14);
            for (int i = 0; i < 4; i++) {                                                         // what falls from the sky falls into it
                Vec3 foot = beforeThem(viewer, layer.sl, layer.at, layer.radius, 9, 26);
                bolt(viewer, random, foot, foot.add(random.nextInt(9) - 4, layer.high, random.nextInt(9) - 4), i % 2 == 0 ? 0xFFF0E0FF : 0xE0B090FF, i == 0 ? 1f : 0.6f, BITES + i * 4, 7);
            }
            for (int i = 0; i < 12; i++) far(viewer, FEATHER.color(i % 2 == 0 ? 0xFFFFFFFF : 0xFF2A1A24).endColor(i % 2 == 0 ? 0x00FFFFFF : 0x002A1A24).size(0.42f).endSize(0.34f).gravity(-0.05f).lifetime(60, 16), beforeThem(viewer, layer.sl, layer.at, layer.radius, 4, 20).add(0, 1, 0), new Vec3(0, 0.12, 0));
            risesFrom(layer, viewer, "good_evil", 0.8f, 3, 32, 120);
            risesFrom(layer, viewer, "order", 0.75f, 2, 30, 90);
            risesFrom(layer, viewer, "disaster", 0.75f, 2, 34, 60);
            Later.run(layer.sl, BITES + 2, () -> {
                for (int i = 0; i < 12; i++) {                                                    // it snaps: ends of thread everywhere, and its pieces fall too, up
                    Vec3 from = net.add(random.nextInt(50) - 25, 0, random.nextInt(50) - 25), end = Vec3.directionFromRotation(random.nextInt(100) - 50, random.nextInt(360));
                    farLine(viewer, THREAD.color(0xF0F0D070).width(0.22f).delay(i % 4).lifetime(10).sweep(3), from, from.add(end.scale(3 + random.nextInt(4))));
                    streakFor(viewer, from, layer.mouth().subtract(from).normalize().scale(16).add(end.scale(4)), 0xE0C060, 1.2f, 12, i % 4, 1, 1);
                    farBurst(viewer, tinted(SPARK, 255, 0xE0C060).size(0.3f), from, 1, 0.3, 0.1);
                }
            });
        }
        rises(layer, "good_evil", 0xFFFFFFFF, 1.1f, 5, 32, 260);
        rises(layer, "order", 0xFFFFFFFF, 1.1f, 4, 30, 200);
    }

    /** Before the last course: teeth as high as houses stand up round the middle, for a second and more. */
    private static void teethStandUp(Layer layer) {
        float k = (float) TEETH_RADIUS / MADE_FOR;
        int bites = TEETH_FIRST + BITES;
        ParticleShapes.model(layer.sl, DOME.tag(layer.tag("teeth")).scale(k).lifetime(bites + 26).fade(0, 6).during(0, 0, ModelFx.pose().up(-1.7f * k)).during(0, 14, ModelFx.pose().up(0), ModelFx.Ease.OUT).during(14, TEETH_FIRST, ModelFx.pose().frame(1.2f), ModelFx.Ease.IN_OUT)
                .during(TEETH_FIRST, bites, ModelFx.pose().frame(3.4f), ModelFx.Ease.IN).during(bites + 8, bites + 26, ModelFx.pose().up(-1.9f * k), ModelFx.Ease.IN), layer.at.add(0, -0.4, 0), layer.yaw, 0, 0);
        front(layer.sl, layer.at, 4, TEETH_RADIUS, tint(230, WINE), 1.6, 0, 12);
        Later.times(layer.sl, 0, 3, 5, i -> {
            for (int n = 0; n < 4; n++) {
                Vec3 at = Spells.groundAt(layer.caster, layer.sl, layer.at.add(Vec3.directionFromRotation(0, i * 18 + n * 90).scale(TEETH_RADIUS)).add(0, 1, 0));
                thrownUp(layer.sl, at, 0.9f, TailDevourerFxHigher.groundColour(layer.sl, at), 0, 18);
            }
        });
    }

    /** The sky comes down on them, and takes the ground along. */
    private static void theWorld(Layer layer) {
        ServerLevel sl = layer.sl;
        Later.run(sl, BITES, () -> {
            BlockState state = sl.getBlockState(BlockPos.containing(layer.at.x + TEETH_RADIUS + 3, layer.at.y - 0.5, layer.at.z));
            BlockParticleOption crumbs = state.isAir() ? null : new BlockParticleOption(ParticleTypes.BLOCK, state);
            for (ServerPlayer viewer : watching(sl, layer.at, 128)) {
                for (int i = 0; i < 26; i++) {
                    Vec3 from = layer.at.add(Vec3.directionFromRotation(0, i * 137.5f).scale(TEETH_RADIUS * Math.sqrt((i + 0.5) / 26))).add(0, 2, 0);
                    if (crumbs != null) far(viewer, crumbs, from, new Vec3(0, 0.6, 0));
                    if (i % 2 == 0) streakFor(viewer, from, layer.mouth().subtract(from), i % 4 == 0 ? BONE : COPPER, 1.8f, 12, i / 3, (i % 3 - 1) * 5, 3);
                }
                farBurst(viewer, tinted(PUFF, 220, DUST).size(2.2f).endSize(5).lifetime(40, 20), layer.at.add(0, 3, 0), 16, TEETH_RADIUS * 0.8, 0.3);
            }
            waves(sl, layer.at, layer.radius, tint(255, BONE), 14, 2, 6);
        });
    }

    // =========================
    // It shuts
    // =========================

    static void shuts(ServerLevel sl, Vec3 at) {
        Layer layer = OPEN.get(at);
        if (layer == null) return;
        int wait = sl.getGameTime() - layer.lastCourse < 4 ? BITES + 22 : 0;                         // it finishes its mouthful first
        for (Sign sign : layer.dishes) if (wait == 0) sign.clear(layer.tag("dish"));
        if (wait == 0) ParticleShapes.clearModels(sl, at, layer.tag("teeth"));
        Later.run(sl, wait, () -> closes(layer));
    }

    /** The lips meet, the eyes shut, and it is a line in the sky, and it is the sky. */
    private static void closes(Layer layer) {
        OPEN.remove(layer.at, layer);
        ServerLevel sl = layer.sl;
        play(sl, layer.at, "layer_shuts", 1f, 1f);
        if (layer.skins == 0) return;
        String old = layer.tag("m" + (layer.skins + 1) % 2);
        int gone = SHUTS + 16;
        Moves shut = (model, frames) -> {
            ModelFx m = model.lifetime(gone).fade(0, 6).during(0, SHUTS, ModelFx.pose().scale(frames == 0 ? DRAWN : 0.95f), ModelFx.Ease.IN).during(SHUTS + 2, gone, ModelFx.pose().scale(0.02f).up(18).spin(70), ModelFx.Ease.IN);
            return frames == 0 ? m : m.during(0, 0, ModelFx.pose().frame(frames == 3 ? 2 : 3)).during(0, frames == 3 ? 7 : SHUTS, ModelFx.pose().frame(frames == 3 ? 0 : SHUT), ModelFx.Ease.IN);
        };
        float k = layer.k;
        ParticleShapes.model(sl, shut.on(MOUTH.scale(k), 4), layer.mouth(), layer.yaw, 0, 0);
        ParticleShapes.model(sl, shut.on(SKIN.scale(k), 0), layer.mouth(), layer.yaw, 0, 0);
        ParticleShapes.model(sl, shut.on(EYES.scale(k), 3), layer.mouth(), layer.yaw, 0, 0);
        behind(layer, SHUTS, SHUTS + 7);
        ParticleShapes.clearModels(sl, layer.at, old);
        Later.run(sl, SHUTS, () -> {
            for (ServerPlayer viewer : watching(sl, layer.at, layer.radius + 48)) {
                FogVeil.lift(viewer);
                for (int i = 0; i < 8; i++) falls(viewer, layer);
            }
            waves(sl, layer.at, layer.radius, tint(210, WINE), 20, 3, 3);
        });
    }
}
