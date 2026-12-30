package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * The Tide: black water that climbs up on a body, closes over it and lets it go again; Calm and Horror, which make it rise. Visual only. What whoever sinks sees
 * on their own screen is in DarknessHud.
 */
public final class TideFx {

    /** Where the water stands. The model is worn, each of them holds the water of those below it too. */
    public enum Level {
        FEET(2, "tide_feet"), KNEES(4, "tide_knees"), HANDS(6, "tide_hands"), MOUTH(8, "tide_mouth"), EYES(10, "tide_eyes");

        /** It stands there from this Tide on. */
        public final int from;
        public final String model;

        Level(int from, String model) {
            this.from = from;
            this.model = model;
        }

        /** null below 2. */
        public static Level of(double tide) {
            Level level = null;
            for (Level one : values()) if (tide >= one.from) level = one;
            return level;
        }
    }

    private TideFx() {}

    // =========================
    // On a body
    // =========================

    /**
     * The water stands on somebody for 'ticks'. Call it when the level has changed, and again before the time is up: what stood there under this tag before goes.
     */
    public static void stands(Eyes eyes, LivingEntity who, Level level, int ticks, String tag) {
        for (Level one : Level.values()) if (one != level) eyes.clear(who, tag + one.from);
        if (level == null) return;
        String now = tag + level.from;
        eyes.clear(who, now);
        eyes.worn(SHELF.turning(level.model, ticks, 7).scale(bodySize(who)).fade(4, 8).tag(now), who, 0);
    }

    /** No water on them any more, without a word. */
    public static void dries(Eyes eyes, LivingEntity who, String tag) {
        stands(eyes, who, null, 0, tag);
    }

    /** It climbs by a step. 'tide' is where it stands now: the deeper, the lower the sound. */
    public static void rises(Eyes eyes, LivingEntity who, int tide) {
        eyes.worn(SHELF.run("tide_rises", 16).scale(bodySize(who)), who, 0);
        eyes.about(DROP, who.position().add(0, who.getBbHeight() * Math.min(1, tide / 10.0), 0), who.getBbWidth() * 1.6, .3, 6);
        DarknessSounds.play(eyes, chest(who), "tide_rises", .7f, 1.25f - tide * .05f);
    }

    /** It runs off them: in light, after milk. */
    public static void falls(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("tide_falls", 14).scale(bodySize(who)), who, 0);
        eyes.burst(DROP, chest(who), 14, .05, .16);
    }

    /** How long the gauge stays: show it again this often. */
    public static final int GAUGE = 10;

    /** The water level beside the enemy you look at, only for you, 0 to 10. Again every GAUGE ticks. */
    public static void gauge(ServerPlayer you, LivingEntity enemy, int tide) {
        Eyes.only(you).beside(SHELF.still("tide_gauge", Math.clamp(tide, 0, 10), GAUGE + 1).fade(0, 0).scale(.8f * Math.min(2.5f, wideSize(enemy))), enemy, you, .45, enemy.getBbHeight() * .35);
    }

    // =========================
    // Under
    // =========================

    /** The water has closed over their head at this tick. */
    public static final int CLOSED = 10;

    /** They go under, and stay there for 'ticks': a black drop with their face against it from inside. */
    public static void goesUnder(Eyes eyes, LivingEntity who, int ticks, String tag) {
        float size = bodySize(who);
        eyes.worn(SHELF.run("under_closes", 16).scale(size), who, 0);
        eyes.worn(SHELF.living("under", Math.max(20, ticks - CLOSED), 10).scale(size).delay(CLOSED).tag(tag), who, 0);
        eyes.later(CLOSED, () -> {
            eyes.burst(DROP, top(who), 18, .06, .2);
            eyes.ring(GLEAM, top(who), .4 * size, 10, .03);
        });
        DarknessSounds.play(eyes, chest(who), "goes_under", 1.2f, 1f);
    }

    /** They come up again. */
    public static void comesUp(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.run("under_opens", 14).scale(bodySize(who)), who, 0);
        eyes.burst(DROP, chest(who), 30, .08, .3);
        DarknessSounds.play(eyes, chest(who), "wakes", 1f, 1f);
    }

    /** They have become water at this tick: take the body away before, at MELT_HIDES. */
    public static final int MELTS = 22, MELT_HIDES = 4;

    /** Nobody woke them: the shape sinks together, and a pool stays for a while. Works without the body, 'size' is its bodySize. */
    public static void melts(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("melt", MELTS + 4).scale(size), at, yaw);
        eyes.at(SHELF.still("puddle", 0, 160).scale(size).delay(MELTS - 6).during(0, 0, pose().scale(.4f)).during(0, 10, pose().scale(1f), Ease.OUT).fade(4, 40), at.add(0, .01, 0), yaw);
        eyes.later(MELTS - 6, () -> eyes.burst(DROP, at.add(0, .2, 0), 16, .05, .16));
        DarknessSounds.play(eyes, at, "melts", 1.1f, 1f);
    }

    /** ...and part of it runs over to somebody near, whose water rises. It arrives after RUNS_OVER ticks. */
    public static void runsOver(Eyes eyes, Vec3 from, LivingEntity to) {
        for (int i = 0; i < 4; i++) {
            Vec3 at = from.lerp(to.position(), (i + .5) / 4);
            eyes.at(SHELF.run("ripple", 12).delay(i * RUNS_OVER / 4), at.add(0, .02, 0), i * 77);
        }
        eyes.homing(SHELF.of("splash").lifetime(RUNS_OVER + 6).fade(2, 4).scale(.6f), from, to, 0, RUNS_OVER);
    }

    public static final int RUNS_OVER = 12;

    /** Wet footprints: one step of somebody who walks out of the dark. Call it with left and right in turn. */
    public static void footprint(Eyes eyes, LivingEntity who, boolean left) {
        eyes.at(SHELF.still("footprint", left ? 0 : 1, 40).scale(wideSize(who)).fade(0, 25), beside(who, who.yBodyRot, 0, left ? -.14 : .14).add(0, .01, 0), who.yBodyRot);
    }

    /** A heavy black drop falls and bursts: beside whoever is wet, from a ceiling. */
    public static void drip(Eyes eyes, Vec3 ground) {
        eyes.at(SHELF.run("drip", 14), ground, eyes.level().getRandom().nextInt(360));
    }

    /** A ring over the ground where water is touched. */
    public static void ripple(Eyes eyes, Vec3 ground, float size) {
        eyes.at(SHELF.run("ripple", 12).scale(size), ground.add(0, .02, 0), eyes.level().getRandom().nextInt(360));
    }

    public static void splash(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("splash", 12).scale(size), at, eyes.level().getRandom().nextInt(360));
        eyes.burst(DROP, at, Math.round(8 * size), .05, .18);
    }

    // =========================
    // Calm and Horror
    // =========================

    /** Which of the two somebody is in. From Sequence 3 on it can be both. */
    public enum Mood {
        CALM("mark_calm"), HORROR("mark_horror"), BOTH("mark_both");

        public final String model;

        Mood(String model) {
            this.model = model;
        }
    }

    /** Somebody gets Calm or in Horror for 'ticks': the sign over their head, and they tremble. A new mood takes the place of the old one of this tag. */
    public static void mood(Eyes eyes, LivingEntity who, Mood mood, int ticks, String tag) {
        moodLook(eyes, who, mood, ticks, tag);
        if (mood != Mood.HORROR) {
            eyes.ring(SILVER_DUST, chest(who), .5 * wideSize(who), 12, .02);
            DarknessSounds.play(eyes, chest(who), "calm", .7f, 1f);
        }
        if (mood != Mood.CALM) {
            eyes.burst(GLEAM, top(who), 8, .03, .1);
            DarknessSounds.play(eyes, chest(who), "horror", .8f, 1f);
        }
    }

    /** The same without a sound. */
    public static void moodLook(Eyes eyes, LivingEntity who, Mood mood, int ticks, String tag) {
        moodEnds(eyes, who, tag);
        eyes.over(SHELF.living(mood.model, ticks, 5).scale(Math.min(2.5f, wideSize(who))).fade(4, 5).tag(tag), who, .35, null);
        if (mood != Mood.CALM) eyes.worn(SHELF.turning("trembling", ticks, 2).scale(bodySize(who)).fade(2, 5).tag(tag), who, 0);
    }

    public static void moodEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
    }
}
