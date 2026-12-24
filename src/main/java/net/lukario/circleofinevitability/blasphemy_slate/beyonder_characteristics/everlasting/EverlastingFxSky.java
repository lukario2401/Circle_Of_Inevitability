package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FogVeil;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.EverlastingFx.*;

/**
 * The Inextinguishable Ravings (EverlastingFxHighest.doorInTheSky, ravingSentence, ravingTakes, ravingEnds): night falls, the Formless Door
 * stands over the field, fifty blocks high, three bolts fall off it and it opens. The mouth in it says each sentence in time with its sound
 * (SYLLABLES), writing falls like rain and the ground answers in rings. Then it closes, and it is quiet. The models: tools/model_gen/everlasting/doors.py.
 *
 * Everybody has a door of their own: it stands beyond the middle of the field as they see it, and its front looks at them. So nobody stands
 * under it and nobody sees it from behind, whoever and wherever they are when it is called.
 *
 * Shared with EverlastingFxCreeds: far, farArc, farLine, farWriting, farFronts: lines for one player that are seen from any distance (the
 * lines of EverlastingFx reach 32 blocks).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
final class EverlastingFxSky {

    private EverlastingFxSky() {}

    // =========================
    // The door (its measures: doors.py, 16 units a block at size 1)
    // =========================
    private static final ModelFx FRAME = solid("highest/door_frame"), LEAVES = solid("highest/door_leaves").frames(5).smooth(), BEYOND = solid("highest/door_beyond").unshaded(),
            LIPS = solid("highest/door_lips").pivot(8, 25, 8).unshaded().frames(4).smooth(), BOLT = middle("highest/door_bolt"), SHARDS = middle("highest/door_shards"),
            RING = middle("highest/door_ring"), STARS = middle("highest/door_stars").unshaded().frames(3).smooth();

    private static final float SIZE = 9f, UNIT = SIZE / 16;
    /** How far from whoever looks it stands at least, how high its sill hangs, and how far it leans toward them (degrees). */
    private static final double AWAY = 50, HIGH = 19;
    private static final float LEAN = 8;
    /** Players this near to the field get to see it. */
    private static final double SEEN = 190;
    /** The sound's third bolt falls at 20 ticks, the leaves begin to move at 30; when it ends they are shut after 28. */
    private static final int MOVES = 30, OPEN = 58, SHUT = 28, LINGERS = 70;

    /** When each syllable of a sentence begins, and when the last one is over (ticks; sounds_highest.py: raving). */
    private static final int[][] SYLLABLES = {{1, 6, 9, 13, 28}, {1, 5, 10, 13, 16, 30}, {1, 6, 9, 13, 18, 33}, {1, 4, 7, 11, 17, 21, 35}, {1, 7, 11, 16, 20, 44}};

    /** The night it brings, and how far one still sees in it (blocks). */
    private static final int NIGHT = 0x1D1548;
    private static final float CLEAR = 84, DARK = 230;

    /** Writing on a circle that is not laid on the ground: it is turned to the eye. */
    static final SlashFx STANDING = SlashFx.arc("fx/everlasting/line_script").core(0).width(0.4f).taper(SlashFx.Taper.UNIFORM).lifetime(10).sweep(3);

    /** One player's door. */
    private record Door(ServerPlayer viewer, Vec3 foot, float yaw) {
        Vec3 front() { return Vec3.directionFromRotation(LEAN, yaw); }
        Vec3 up() { return Vec3.directionFromRotation(LEAN - 90, yaw); }

        /** A place on it: units to the side and up from the middle of its sill, blocks before it. */
        Vec3 at(double side, double high, double before) {
            Vec3 right = Vec3.directionFromRotation(0, yaw).cross(Spells.UP);
            return foot.add(right.scale(side * UNIT)).add(up().scale(high * UNIT)).add(front().scale(before));
        }

        void show(ModelFx model, Vec3 at) { ParticleShapes.modelFor(viewer, model, at, yaw, LEAN, 0); }
        void clear(String tag) { far(viewer, ModelFx.clearingTag(tag), viewer.position(), Vec3.ZERO); }
    }

    private record Sky(int id, long began, int ticks, List<Door> doors) {
        String tag(String part) { return "ev_sky_" + id + part; }
    }

    /** Every door that stands open now, by the middle of its field. */
    private static final Map<Vec3, Sky> SKIES = new HashMap<>();
    private static int skies;

    @SubscribeEvent
    public static void onEverlastingFxSkyServerStops(ServerStoppingEvent event) {
        SKIES.clear();
    }

    private static Sky sky(ServerLevel sl, Vec3 centre, int ticks) {
        List<Door> doors = new ArrayList<>();
        for (ServerPlayer viewer : sl.players()) {
            if (viewer.distanceToSqr(centre) > SEEN * SEEN) continue;
            Vec3 way = centre.subtract(viewer.position()).multiply(1, 0, 1);
            double away = way.length();
            way = away < 12 ? Spells.flatLook(viewer) : way.scale(1 / away);
            Vec3 foot = viewer.position().add(way.scale(Math.max(AWAY, away)));
            doors.add(new Door(viewer, new Vec3(foot.x, Math.max(centre.y, viewer.getY()) + HIGH, foot.z), Spells.yawOf(way.scale(-1))));
        }
        return new Sky(++skies, sl.getGameTime(), ticks, doors);
    }

    // =========================
    // For one player, from any distance
    // =========================

    static void far(ServerPlayer viewer, ParticleOptions particle, Vec3 at, Vec3 speed) {
        if (viewer.level() instanceof ServerLevel sl) sl.sendParticles(viewer, particle, true, true, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1.0);
    }

    /** An arc whose plane is turned by these angles: pitch 0 lies on the ground, -90 stands. */
    static void farArc(ServerPlayer viewer, SlashFx arc, Vec3 at, float yaw, float pitch) {
        far(viewer, arc.rotated(yaw, pitch, 0), at, Vec3.ZERO);
    }

    static void farLine(ServerPlayer viewer, SlashFx line, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.01) return;
        Vec3 dir = way.scale(1 / length), forward = dir.cross(Math.abs(dir.y) < 0.99 ? Spells.UP : new Vec3(1, 0, 0)).normalize();
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(forward.y, -1, 1))), yaw = Spells.yawOf(forward);
        Vec3 right = new Vec3(-Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw))), up = right.cross(Vec3.directionFromRotation(pitch, yaw)).normalize();
        far(viewer, line.rotation(yaw, pitch, (float) Math.toDegrees(Math.atan2(dir.dot(up), dir.dot(right)))).radius((float) (length / 2)), from.add(to).scale(0.5), Vec3.ZERO);
    }

    /** A line of writing (its letters 1/16 as broad as it is long) that runs from one place to the other in 'takes' ticks and is wiped away behind itself. */
    static void farWriting(ServerPlayer viewer, Vec3 from, Vec3 to, int parts, int argb, int delay, int takes, int stays) {
        double each = from.distanceTo(to) / parts;
        for (int i = 0; i < parts; i++) {
            int part = Math.max(2, takes / parts);
            farLine(viewer, LINE_WORDS.color(argb).width((float) (each / 16)).delay(delay + i * part).sweep(part).lifetime(part * 2 + stays), from.lerp(to, (double) i / parts), from.lerp(to, (i + 1.0) / parts));
        }
    }

    /** Fronts of sound roll over the ground out to 'radius'. */
    static void farFronts(ServerPlayer viewer, Vec3 at, double radius, int argb, int ticks, int count, float width) {
        for (int i = 1; i <= count; i++) {
            SlashFx half = ARC_SOUND.color(tint((int) ((argb >>> 24) * (1 - 0.5 * i / count)), argb)).width(width * (0.55f + 0.45f * i / count)).delay(ticks * (i - 1) / count)
                    .lifetime(9 + ticks / count).radius((float) (radius * i / count)).endRadius((float) (radius * i / count)).arc(212f).sweep(1);
            for (int side = 0; side < 2; side++) farArc(viewer, half, at.add(0, 0.14, 0), side * 180 + i * 37, 0);
        }
    }

    // =========================
    // It opens
    // =========================

    static void doorInTheSky(ServerLevel sl, LivingEntity caster, Vec3 centre, int ticks) {
        long now = sl.getGameTime();
        SKIES.values().removeIf(old -> now - old.began > old.ticks + 400L);
        Sky sky = sky(sl, centre, ticks);
        SKIES.put(centre, sky);
        play(sl, centre, "sky_door", 1f, 1f);
        for (Door door : sky.doors) {
            FogVeil.show(door.viewer, NIGHT, CLEAR, DARK, ticks + 40);
            round(sky, door, 0, ticks + LINGERS, 24, 40);
            drawn(door);
            door.show(rises(FRAME).tag(sky.tag("a")).scale(SIZE).lifetime(ticks + LINGERS).fade(7, 26), door.foot);
            door.show(rises(LEAVES).tag(sky.tag("a")).scale(SIZE).lifetime(ticks + LINGERS).fade(7, 26).during(0, MOVES, ModelFx.pose().frame(0)).during(MOVES, 40, ModelFx.pose().frame(0.45f), ModelFx.Ease.IN)
                    .during(40, OPEN, ModelFx.pose().frame(4), ModelFx.Ease.OUT).during(OPEN, OPEN + 10, ModelFx.pose().frame(3.75f), ModelFx.Ease.IN_OUT), door.foot);
            door.show(BEYOND.tag(sky.tag("a")).scale(SIZE).delay(MOVES - 4).lifetime(ticks + LINGERS - MOVES).fade(3, 26), door.foot);
            for (int i = 0; i < 3; i++) falls(door, i);
            door.show(LIPS.tag(sky.tag("lips")).scale(SIZE * 0.72f).delay(46).lifetime(ticks).fade(4, 8).key(0, ModelFx.pose().scale(0.2f).forward(-0.4f)).key(16, ModelFx.pose().scale(1f).forward(0.4f), ModelFx.Ease.OUT_BACK), door.at(0, 25, 0));
        }
        Later.run(sl, MOVES + 4, () -> {
            for (Door door : sky.doors) if (door.viewer.level() == sl) lightFalls(sl, door, centre);
        });
    }

    /** All that stands on the ground of the sky comes up a little and settles. */
    private static ModelFx rises(ModelFx model) {
        return model.during(0, 0, ModelFx.pose().up(-5)).during(0, 14, ModelFx.pose().up(0), ModelFx.Ease.OUT);
    }

    /** The stars, the broken ring and the stones round it, as they stand 'age' ticks after it was called. */
    private static void round(Sky sky, Door door, int age, int ticks, int in, int out) {
        ModelFx stars = STARS.tag(sky.tag("b")).scale(SIZE).lifetime(ticks).fade(in, out);
        for (int t = 0, i = age / 34; t <= ticks; t += 34, i++) stars = stars.key(t, ModelFx.pose().frame(i % 4 == 3 ? 1 : i % 4), ModelFx.Ease.IN_OUT);
        door.show(age == 0 ? stars.during(0, 0, ModelFx.pose().scale(0.8f)).during(0, 40, ModelFx.pose().scale(1f), ModelFx.Ease.OUT) : stars, door.at(0, 27, -9));
        ModelFx ring = RING.tag(sky.tag("b")).scale(SIZE * 0.92f).lifetime(ticks).fade(in, out).key(0, ModelFx.pose().roll(age * 0.16f)).key(ticks, ModelFx.pose().roll((age + ticks) * 0.16f));
        ModelFx stones = SHARDS.tag(sky.tag("b")).scale(SIZE * 0.95f).lifetime(ticks).fade(in / 2, out).key(0, ModelFx.pose().roll(age * -0.11f)).key(ticks, ModelFx.pose().roll((age + ticks) * -0.11f));
        if (age == 0) {
            ring = ring.during(0, 0, ModelFx.pose().scale(1.35f)).during(0, 34, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
            stones = stones.during(0, 0, ModelFx.pose().scale(2f)).during(0, 22, ModelFx.pose().scale(1f), ModelFx.Ease.OUT);
        }
        door.show(ring, door.at(0, 27, -4));
        door.show(stones, door.at(0, 27, -1));
    }

    /** Before it is there somebody draws it: its outline in light, from both feet to the point of the arch. */
    private static void drawn(Door door) {
        double wide = 26, spring = 34, tip = 64;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 last = door.at(side * wide, 0, 2);
            for (int i = 1; i <= 7; i++) {
                double x = i <= 2 ? wide : wide * Math.pow(1 - (i - 2) / 5.0, 0.8), y = i <= 2 ? spring * i / 2 : spring + (tip - spring) * (1 - Math.pow(x / wide, 1.75));
                Vec3 next = door.at(side * x, y, 2);
                farLine(door.viewer, THREAD.color(tint(235, VOICE)).width(0.42f).delay(i * 2).sweep(3).lifetime(30), last, next);
                last = next;
            }
        }
    }

    /** One of its three bolts is drawn, and falls. */
    private static void falls(Door door, int which) {
        int at = which * 10, side = which % 2 == 0 ? 1 : -1;
        ModelFx bolt = BOLT.scale(SIZE * 0.94f).lifetime(at + 34).fade(6, 8).during(0, 0, ModelFx.pose().up(-5)).during(0, 12, ModelFx.pose().up(0), ModelFx.Ease.OUT).during(0, at + 2, ModelFx.pose().right(0).roll(0).forward(0))
                .during(at + 2, at + 9, ModelFx.pose().right(side * 9f).forward(1.6f), ModelFx.Ease.IN).during(at + 9, at + 34, ModelFx.pose().right(side * 17f).roll(side * 74), ModelFx.Ease.OUT)
                .during(at + 14, at + 34, ModelFx.pose().up(-34), ModelFx.Ease.IN);
        door.show(bolt, door.at(0, 44 - which * 15.5, 1.7));
    }

    /** What is behind it shines out over the field: light on the ground, letters, the first ring. */
    private static void lightFalls(ServerLevel sl, Door door, Vec3 centre) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < 9; i++) {
            double side = (i - 4) / 4.0;
            Vec3 from = door.at(side * 13, 14 + 26 * random.nextDouble(), 0.6), to = centre.add(door.front().multiply(1, 0, 1).normalize().scale(6 - 14 * Math.abs(side))).add(door.at(side * 60, 0, 0).subtract(door.at(0, 0, 0)));
            farLine(door.viewer, THREAD.color(tint(105 - (i % 3) * 25, i % 2 == 0 ? VOICE : LILAC)).taper(SlashFx.Taper.COMET).width(i % 2 == 0 ? 1.5f : 0.7f).delay(i % 4 * 2).sweep(9).lifetime(46), to, from);
        }
        for (int i = 0; i < 22; i++) {
            Vec3 from = door.at((random.nextDouble() - 0.5) * 26, 6 + 38 * random.nextDouble(), 0.5);
            far(door.viewer, GLYPHS.color(tint(255, i % 3 == 0 ? VOICE : LILAC)).size(0.75f).endSize(0.4f).lifetime(46, 20).friction(0.965f), from, door.front().scale(0.7 + random.nextDouble() * 0.5).add(SpellFx.jitter(0.3)));
        }
        farFronts(door.viewer, centre, 48, tint(190, LILAC), 24, 6, 1.1f);
    }

    // =========================
    // It speaks
    // =========================

    static void ravingSentence(ServerLevel sl, Vec3 centre, int sentence, double radius) {
        int n = Mth.clamp(sentence, 0, SYLLABLES.length - 1);
        Sky sky = SKIES.computeIfAbsent(centre, at -> sky(sl, at, 200));
        play(sl, centre, "ravings_" + (n + 1), 1f, 1f);
        for (Door door : sky.doors) {
            if (door.viewer.level() != sl) continue;
            says(sky, door, n);
            rains(sl, door.viewer, n);
            farFronts(door.viewer, centre, radius, tint(225, n % 2 == 0 ? LILAC : PATHWAY), 26, 7 + n, 1f + 0.28f * n);
            for (int i = 0; i < 2 + n / 3; i++) farStanding(door.viewer, centre, 14 + i * 13, 1.5f + 0.2f * n, tint(215, n == 4 && i == 1 ? RED_SCRIPT : i == 0 ? VOICE : LILAC), 34, 8 + i * 5);
            for (int i = 0; i <= n / 2; i++) farScript(door.viewer, centre.add(0, 0.05, 0), radius * (0.3 + 0.27 * i), 1.1f + 0.25f * n, tint(225, n == 4 ? RED_SCRIPT : VOICE), 44, 6 + i * 7);
            if (n >= 3) FogVeil.show(door.viewer, n == 4 ? 0x2B1038 : NIGHT, CLEAR - 14 * (n - 2), DARK - 45 * (n - 2), 140);
        }
    }

    /** Where a player reads what the mouth in their door says: just under it, but this near to them. Null: they see no door. */
    static @Nullable Vec3 underTheMouth(Vec3 centre, ServerPlayer viewer, double near) {
        Sky sky = SKIES.get(centre);
        if (sky == null) return null;
        for (Door door : sky.doors) {
            if (door.viewer != viewer) continue;
            Vec3 eye = viewer.getEyePosition();
            return eye.add(door.at(0, 11, 2).subtract(eye).normalize().scale(near));
        }
        return null;
    }

    /** A ring of writing on the ground, its letters as broad as 'width'. */
    static void farScript(ServerPlayer viewer, Vec3 at, double radius, float width, int argb, int ticks, int delay) {
        int parts = Mth.clamp((int) Math.round(Math.TAU * radius / (16 * width)), 2, 10);
        SlashFx arc = ARC_SCRIPT.color(argb).radius((float) radius).endRadius((float) radius).arc(360f / parts * 1.06f).width((float) (Math.TAU * radius / (16 * parts))).lifetime(ticks).sweep(8).delay(delay);
        for (int i = 0; i < parts; i++) farArc(viewer, arc, at.add(0, 0.12, 0), i * 360f / parts, 0);
    }

    /** The same, but the writing stands up: whoever looks along the ground can see it. */
    static void farStanding(ServerPlayer viewer, Vec3 centre, double radius, float high, int argb, int ticks, int delay) {
        if (Math.abs(viewer.position().subtract(centre).horizontalDistance() - radius) < 5) return;                              // not right before their eyes
        int parts = Mth.clamp((int) Math.round(Math.TAU * radius / (16 * high)), 2, 12);
        SlashFx arc = STANDING.color(argb).radius((float) radius).endRadius((float) radius).arc(360f / parts * 1.03f).width((float) (Math.TAU * radius / (16 * parts))).lifetime(ticks).sweep(7).delay(delay);
        for (int i = 0; i < parts; i++) farArc(viewer, arc, centre.add(0, high * 0.6, 0), i * 360f / parts, 0);
    }

    /** The mouth opens at each syllable, wider with each sentence, and comes further out of the door; rings of sound come down from it. */
    private static void says(Sky sky, Door door, int n) {
        int[] at = SYLLABLES[n];
        int last = at.length - 2, over = at[last + 1];
        float ahead = 0.4f + n * 0.9f;
        ModelFx lips = LIPS.scale(SIZE * (0.72f + 0.11f * n)).tag(sky.tag("lips")).lifetime(160).fade(0, 10).key(0, ModelFx.pose().forward(ahead).frame(0));
        for (int i = 0; i <= last; i++) {
            float open = i == last ? 3 : 1.5f + (i * 7 + n * 3) % 4 * 0.35f;
            lips = lips.key(at[i] + 2, ModelFx.pose().frame(open).scale(1f + 0.03f * open), ModelFx.Ease.OUT);
            if (i < last) lips = lips.key(at[i + 1], ModelFx.pose().frame(0.5f).scale(1f), ModelFx.Ease.IN_OUT);
        }
        for (int t = at[last] + 6, i = 0; t < over - 4; t += 4, i++) lips = lips.key(t, ModelFx.pose().frame(i % 2 == 0 ? 2.6f : 3).scale(i % 2 == 0 ? 1.05f : 1.1f), ModelFx.Ease.IN_OUT);     // the long vowel trembles
        lips = lips.key(over + 3, ModelFx.pose().frame(0).scale(1f), ModelFx.Ease.IN_OUT);
        door.clear(sky.tag("lips"));
        door.show(lips, door.at(0, 25, 0));

        Vec3 mouth = door.at(0, 25, ahead + 1);
        int rings = last + 2 + n;
        for (int i = 0; i < rings; i++) {
            boolean vowel = i >= last;
            int k = vowel ? i - last : 0, t = vowel ? at[last] + 2 + k * 4 : at[i];
            double radius = vowel ? 5.5 + k * (3 + 0.3 * n) : 3.6 + 0.5 * n + i * 0.4;
            SlashFx half = (vowel && k % 2 == 1 ? ARC_SCRIPT : ARC_SOUND).color(tint(235 - k * 20, vowel ? n == 4 && k % 2 == 1 ? RED_SCRIPT : VOICE : LILAC)).radius((float) radius).endRadius((float) radius)
                    .width((float) (vowel ? 1.2 + 0.22 * k + 0.12 * n : 0.9)).arc(vowel && k % 2 == 1 ? 180 : 200).sweep(2).delay(t).lifetime(vowel ? 20 : 12);
            for (int side = 0; side < 2; side++) farArc(door.viewer, half, mouth.add(door.front().scale(vowel ? 2 + k * 3.2 : 0.5)), door.yaw + 0, LEAN - 90 + side * 180);
        }
    }

    /** What it said comes down round them: columns of writing, letters, and a small ring where each lands. */
    private static void rains(ServerLevel sl, ServerPlayer viewer, int n) {
        RandomSource random = sl.getRandom();
        int columns = 18 + 5 * n;
        for (int i = 0; i < columns; i++) {
            double a = random.nextDouble() * Math.TAU, r = 6 + 24 * Math.sqrt(random.nextDouble());
            Vec3 foot = Spells.groundAt(viewer, sl, viewer.position().add(Math.cos(a) * r, 1, Math.sin(a) * r));
            int delay = 4 + random.nextInt(56), argb = tint(150 + random.nextInt(90), n == 4 && i % 3 == 0 ? RED_SCRIPT : i % 4 == 0 ? VOICE : LILAC);
            farWriting(viewer, foot.add(0, 24, 0), foot.add(0, 0.2, 0), 2, argb, delay, 14, 7);
            ParticleShapes.modelFor(viewer, RING_THIN_FLAT.color(argb).scale(1.8f).delay(delay + 13).lifetime(14).fade(0, 10).key(0, ModelFx.pose().scale(0.2f)).key(14, ModelFx.pose().scale(1f), ModelFx.Ease.OUT), foot.add(0, 0.06, 0), 0, 0, 0);
        }
        Later.times(sl, 4, 3, 20, t -> {
            if (viewer.level() != sl) return;
            for (int i = 0; i < 2 + n / 2; i++) {
                double a = random.nextDouble() * Math.TAU, r = 3 + 13 * Math.sqrt(random.nextDouble());
                far(viewer, GLYPHS.color(tint(235, i == 0 ? VOICE : LILAC)).size(0.2f).endSize(0.16f).lifetime(34, 10).gravity(0.02f).friction(1f), viewer.position().add(Math.cos(a) * r, 10 + 4 * random.nextDouble(), Math.sin(a) * r), new Vec3(0, -0.28, 0));
            }
        });
    }

    // =========================
    // The last word
    // =========================

    static void ravingTakes(ServerLevel sl, LivingEntity target, boolean ends) {
        Vec3 at = target.position();
        float size = signSize(target), wide = wide(target);
        double h = target.getBbHeight();
        play(sl, at, "ravings_takes", ends ? 1f : 0.7f, 1f);
        for (int i = 0; i < 3; i++) {                                                                                  // it is written down onto them
            Vec3 from = at.add(SpellFx.jitter(3.2)).add(0, 17, 0);
            for (ServerPlayer viewer : sl.players()) if (viewer.distanceToSqr(at) < SEEN * SEEN) farWriting(viewer, from, at.add(0, h * (0.35 + 0.3 * i), 0), 1, tint(240, i == 0 ? VOICE : LILAC), i, 7, 7);
        }
        showOn(sl, target, word(sl.getRandom().nextInt(3), VOICE).scale(1.9f * size).lifetime(ends ? 12 : 20).fade(1, 5).key(0, ModelFx.pose().up(13).scale(2.2f).roll(-20)).key(8, ModelFx.pose().up(0).scale(1f).roll(4), ModelFx.Ease.IN)
                .key(11, ModelFx.pose().scale(1.35f), ModelFx.Ease.OUT).key(20, ModelFx.pose().scale(0.4f).up(-0.4f), ModelFx.Ease.IN), new Vec3(0, h * 0.62, 0));
        Later.run(sl, 8, () -> {
            flatRing(sl, RING_SHOCK_FLAT.color(tint(235, VOICE)), at, 3.4 * wide, 14, 0);
            scriptRing(sl, at, 1.9 * wide, 0.45f, tint(230, ends ? RED_SCRIPT : LILAC), 26, 1);
            ParticleShapes.burst(sl, GLYPHS.color(tint(255, VOICE)).size(0.13f), at.add(0, h * 0.6, 0), 9, 0.08, 0.34);
        });
        if (!ends) return;
        // a mouth lies open under it, and what it was goes up into the other one
        float mouth = 2.1f * wide;
        ParticleShapes.model(sl, LIPS.scale(mouth).delay(4).lifetime(34).fade(1, 4).key(0, ModelFx.pose().scale(0.3f).frame(0)).key(6, ModelFx.pose().scale(1f).frame(3), ModelFx.Ease.OUT_BACK).key(20, ModelFx.pose().frame(2.7f))
                .key(26, ModelFx.pose().frame(0), ModelFx.Ease.IN).key(34, ModelFx.pose().scale(0.5f), ModelFx.Ease.IN), at.add(0, 0.05 + 1.1 / 16 * mouth, 0), target.yBodyRot, -90, 0);
        Later.run(sl, 9, () -> {
            for (ServerPlayer viewer : sl.players()) {
                if (viewer.distanceToSqr(at) > SEEN * SEEN) continue;
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.TAU / 4 + 0.4;
                    Vec3 foot = at.add(Math.cos(a) * 0.5 * wide, 0.3, Math.sin(a) * 0.5 * wide);
                    farWriting(viewer, foot, foot.add(0, 13, 0), 1, tint(230, i % 2 == 0 ? VOICE : LILAC), 2 + i * 2, 10, 4);
                }
            }
            ParticleShapes.model(sl, SOUL.scale(0.95f * tall(target)).lifetime(30).fade(2, 12).key(0, ModelFx.pose().up(0.1f).frame(0)).key(10, ModelFx.pose().up(1.4f).frame(2), ModelFx.Ease.IN).key(30, ModelFx.pose().up(15).frame(3).scale(0.7f), ModelFx.Ease.IN), at, target.yBodyRot, 0, 0);
        });
    }

    // =========================
    // It is quiet
    // =========================

    static void ravingEnds(ServerLevel sl, Vec3 centre, double radius) {
        Sky sky = SKIES.remove(centre);
        play(sl, centre, "ravings_ends", 1f, 1f);
        if (sky == null) return;
        int age = (int) (sl.getGameTime() - sky.began), stays = SHUT + 34;
        float open = age <= MOVES ? 0 : age >= OPEN ? 3.75f : 4f * (age - MOVES) / (OPEN - MOVES);
        for (Door door : sky.doors) {
            if (door.viewer.level() != sl) continue;
            for (String part : new String[]{"a", "b", "lips"}) door.clear(sky.tag(part));
            round(sky, door, Math.max(1, age), stays + 14, 0, 38);
            ModelFx.Pose away = ModelFx.pose().up(-2.4f);
            door.show(FRAME.scale(SIZE).lifetime(stays).fade(0, 26).key(SHUT + 6, ModelFx.pose().up(0)).key(stays, away, ModelFx.Ease.IN), door.foot);
            door.show(LEAVES.scale(SIZE).lifetime(stays).fade(0, 26).key(0, ModelFx.pose().frame(open)).key(SHUT - 5, ModelFx.pose().frame(open * 0.3f), ModelFx.Ease.IN_OUT).key(SHUT, ModelFx.pose().frame(0).up(0), ModelFx.Ease.IN)
                    .key(SHUT + 6, ModelFx.pose().up(0)).key(stays, away, ModelFx.Ease.IN), door.foot);
            if (age > MOVES) {
                door.show(BEYOND.scale(SIZE).lifetime(SHUT + 1).fade(0, 1), door.foot);
                door.show(LIPS.scale(SIZE * 0.72f).lifetime(16).fade(0, 5).key(0, ModelFx.pose().forward(1f).frame(0.6f)).key(6, ModelFx.pose().frame(0).forward(0), ModelFx.Ease.OUT).key(16, ModelFx.pose().scale(0.2f), ModelFx.Ease.IN), door.at(0, 25, 0));
            }
            FogVeil.show(door.viewer, NIGHT, CLEAR, DARK, SHUT + 24);
        }
        Later.run(sl, SHUT, () -> {
            for (Door door : sky.doors) {
                if (door.viewer.level() != sl) continue;
                farLine(door.viewer, THREAD.color(tint(240, VOICE)).width(0.5f).sweep(8).lifetime(20), door.at(0, 51, 1.6), door.at(0, 1, 1.6));                                      // the last of its light, between the leaves
                farFronts(door.viewer, centre, radius, tint(170, LILAC), 10, 5, 0.8f);
                for (int i = 0; i < 14; i++) far(door.viewer, MOTE.color(tint(230, i % 3 == 0 ? VOICE : LILAC)).size(0.42f).endSize(0.1f).lifetime(46, 30).gravity(0.02f), door.at((sl.getRandom().nextDouble() - 0.5) * 8, 4 + 46 * i / 14.0, 1.4), SpellFx.jitter(0.32));
            }
        });
    }
}
