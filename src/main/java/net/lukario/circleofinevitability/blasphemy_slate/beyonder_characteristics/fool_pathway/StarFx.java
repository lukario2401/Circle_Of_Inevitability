package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 3, Sequence 0: The Star. You take the idea of a star out of a real one, tie it to yourself, and tell this place that you are one. For three seconds it is true. Visual only. */
public final class StarFx {

    private StarFx() {}

    /** From this tick on you are a star. */
    public static final int STAR = 26;
    /** How long you are one. */
    public static final int BURNS = 60;

    /** The idea comes down on a golden thread into your hands, and a yellow line with eight points runs round you. At STAR call burns(...). */
    public static void begins(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("star_idea", STAR + 4), who, 0);
        eyes.at(SHELF.comes("star_lie", 20, STAR + 6).delay(4).fade(1, 5), who.position().add(0, .03, 0), who.yBodyRot);
        eyes.later(STAR - 6, () -> eyes.ring(GILT, who.position().add(0, .2, 0), 2.4, 40, .03));
        FoolSounds.play(eyes, chest(who), "star_taken", 1.8f, 1f);
    }

    /** You are a star for 'ticks', and everybody within 'radius' blocks is drawn to it. */
    public static void burns(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        eyes.worn(SHELF.living("star", ticks, 2).tag(tag).fade(0, 1).key(0, pose().scale(.2f)).key(6, pose().scale(1), Ease.OUT_BACK), who, 0);
        eyes.worn(SHELF.living("star_corona", ticks, 4).tag(tag).fade(4, 2), who, 0);
        eyes.at(widened(SHELF.turning("star_pull", ticks, 2), (float) radius).tag(tag).fade(6, 6), who.position().add(0, .05, 0), 0);
        for (int t = 0; t < ticks; t += 10) eyes.later(t, () -> eyes.ring(EMBER, middle(who), 2.2, 16, .06));
        FoolSounds.play(eyes, middle(who), "star_burns", 3f, 1f);
    }

    /** The middle of the star. */
    public static Vec3 middle(LivingEntity who) {
        return who.position().add(0, 1.5, 0);
    }

    /** Somebody who is too near to it burns on the side that looks at the star. */
    public static void burnsThem(Eyes eyes, LivingEntity one, LivingEntity star, int ticks, String tag) {
        eyes.on(SHELF.living("star_burns", ticks, 2).scale(bodySize(one)).fade(3, 6).tag(tag), one, Vec3.ZERO, yaw(one.position(), star.position()));
    }

    /** It strikes at this tick, counted from goesOut(...). */
    public static final int GOES_OUT = 9;
    /** So long the ground glows afterwards. */
    public static final int GROUND_GLOWS = 200;

    /** Then you go out: it draws itself together, for a moment there is nothing, and all of its light leaves at once, 'radius' blocks wide. */
    public static void goesOut(Eyes eyes, LivingEntity who, double radius, String tag) {
        Vec3 at = who.position();
        eyes.clear(who, tag);
        eyes.clear(at, tag);
        eyes.at(widened(SHELF.run("star_goes_out", 24), (float) Math.max(1, radius / 6)), at.add(0, 1.5 - 1.5 * Math.sqrt(Math.max(1, radius / 6)), 0), 0);
        FoolSounds.play(eyes, middle(who), "star_goes_out", 4f, 1f);
        eyes.later(GOES_OUT, () -> {
            eyes.burst(GLEAM.size(.2f), at.add(0, 1.5, 0), 60, .3, 1.1);
            eyes.ring(DUST_CLOUD, at.add(0, .4, 0), radius * .3, 48, .6);
        });
    }

    /** The ground fell for it too: it glows and still burns whoever stands on it. */
    public static void groundGlows(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.still("star_ground", 0, ticks), (float) radius / 2).fade(4, 60).tag(tag), at.add(0, .03, 0), 0);
        for (int i = 0; i < 7; i++) {
            Vec3 there = i == 0 ? at : at.add(ahead(i * 60 + 17, radius * (i % 2 == 0 ? .42 : .7)));
            eyes.at(SHELF.living("star_ground_burns", ticks, 3).delay(i).fade(4, 40).tag(tag), there.add(0, .03, 0), i * 51);
        }
    }

    /** A blow puts the star out in your own hands: it doesn't go off, and it is your own fire. */
    public static void breaks(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.clear(who.position(), tag);
        eyes.worn(SHELF.run("star_breaks", 26), who, 0);
        eyes.burst(EMBER, middle(who), 24, .08, .3);
        eyes.about(GLOOM, middle(who), 2.4, 2.4, 14);
        FoolSounds.play(eyes, middle(who), "star_breaks", 2.4f, 1f);
    }
}
