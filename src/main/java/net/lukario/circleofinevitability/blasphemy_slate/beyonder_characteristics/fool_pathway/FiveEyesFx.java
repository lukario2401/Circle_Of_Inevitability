package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * The rules of the Fool made visible: the five eyes over whoever is fooled, the thin yellow line round a Lie, believing and seeing through it, Permissions, and the
 * feeling for danger. Visual only: nobody is fooled by it.
 */
public final class FiveEyesFx {

    /** Everybody has this many eyes that can close. */
    public static final int ALL = 5;

    private FiveEyesFx() {}

    // =========================
    // The five eyes
    // =========================

    /** Only you: a small row of five eyes over somebody, 'shut' of them closed. Again whenever it changes, and before 'ticks' are over. */
    public static void shows(ServerPlayer you, LivingEntity one, int shut, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(one, tag);
        only.over(SHELF.still("eyes_row", Math.clamp(shut, 0, ALL), ticks).tag(tag), one, .45, you);
    }

    /** One more eye of theirs shuts, 'shut' of them now: a large one over their head closes, a yellow line runs round it. */
    public static void shuts(Eyes eyes, LivingEntity one, int shut) {
        eyes.over(SHELF.run("eye_shuts", 18).scale(1.8f), one, .8, null);
        eyes.over(SHELF.run("eye_shuts", 18).scale(1.8f), one, .8, one);
        eyes.about(GILT, top(one).add(0, .8, 0), .5, .3, 3 + shut);
        FoolSounds.play(eyes, top(one), "eye_shuts", .9f, 1.12f - .06f * shut);
    }

    /** One opens again: they have thought, or walked away. */
    public static void opens(Eyes eyes, LivingEntity one) {
        eyes.over(SHELF.back("eye_shuts", 16).scale(1.6f), one, .8, null);
        eyes.about(GLEAM, top(one).add(0, .8, 0), .4, .3, 4);
        FoolSounds.play(eyes, top(one), "eye_opens", .7f, 1f);
    }

    /** All five are shut: they stand there and stare for 'ticks', and the show turns over their head. */
    public static void stares(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.living("stares", ticks, 6).spin(3f).tag(tag).scale(Math.min(2.5f, wideSize(one))), one, .4, null);
        for (int i = 0; i < 12; i++) eyes.about(confetti(i), top(one).add(0, .6, 0), 1, .5, 1);
        FoolSounds.play(eyes, top(one), "all_eyes_shut", 1.4f, 1f);
    }

    /** They wake up from it, or it is over. */
    public static void staresEnds(Eyes eyes, LivingEntity one, String tag) {
        eyes.clear(one, tag);
        opens(eyes, one);
    }

    /** They stand still and think: an eye opens slowly over their head while a circle fills. It is full after 'ticks'; then call opens(...). */
    public static void thinks(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.comes("thinks", ticks, ticks + 4).tag(tag), one, .75, null);
        FoolSounds.play(eyes, top(one), "thinks", .6f, 1f);
    }

    /** They moved, or were hit: nothing has come of it. */
    public static void thinksNoMore(Eyes eyes, LivingEntity one, String tag) {
        eyes.clear(one, tag);
        eyes.about(HAZE.size(.12f).endSize(.25f), top(one).add(0, .75, 0), .3, .2, 3);
    }

    // =========================
    // Lies
    // =========================

    /** What a Lie looks like from outside: which line runs round it. */
    public enum Lie {
        /** In the shape of somebody. */
        PERSON("lie_line", "lie_believed"),
        /** A thing, one block large: scale it. */
        THING("lie_box", "lie_believed_ring"),
        /** A whole place, one block from its middle to its edge: scale it. */
        PLACE("lie_ring", "lie_believed_ring");

        final String line, believed;

        Lie(String line, String believed) {
            this.line = line;
            this.believed = believed;
        }
    }

    /** Only you: the thin yellow line round a Lie of yours that stands somewhere, 'size' blocks wide (PERSON: 1 is as large as a person; PLACE: from the middle to the edge). */
    public static void line(ServerPlayer you, Vec3 at, Lie lie, float size, int ticks, String tag) {
        Eyes.only(you).at(SHELF.living(lie.line, ticks, 8).scale(size).tag(tag), at, yaw(at, you.position()));
    }

    /** The same round somebody who is one: an image, a figurine, a puppet that lives, yourself behind another face. */
    public static void line(ServerPlayer you, LivingEntity one, int ticks, String tag) {
        Eyes.only(you).over(SHELF.living(Lie.PERSON.line, ticks, 8).scale(bodySize(one)).tag(tag), one, -one.getBbHeight(), you);
    }

    /** Somebody believes it, and it is true: the line turns red, runs together and is gone. */
    public static void believed(Eyes eyes, Vec3 at, Lie lie, float size) {
        eyes.at(SHELF.run(lie.believed, 16).scale(lie == Lie.PLACE ? size / 2 : size), at, 0);
        eyes.about(RED_LIGHT, at.add(0, size * .8, 0), size, size, 10);
        FoolSounds.play(eyes, at.add(0, 1, 0), "believed", 1.2f, 1f);
    }

    public static void believed(Eyes eyes, LivingEntity one) {
        eyes.worn(SHELF.run(Lie.PERSON.believed, 16).scale(bodySize(one)), one, 0);
        eyes.about(RED_LIGHT, chest(one), 1, 1.4, 8);
        FoolSounds.play(eyes, chest(one), "believed", 1.2f, 1f);
    }

    /** Fire or a blast has torn one that nobody believed yet: it was paper all the time. */
    public static void torn(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("lie_torn", 16).scale(size), at.add(0, size, 0), eyes.level().getRandom().nextInt(360));
        eyes.burst(SCRAP, at.add(0, size, 0), 14, .05, .2);
        FoolSounds.play(eyes, at.add(0, 1, 0), "lie_torn", 1f, 1f);
    }

    /** Only you: how far something of yours reaches, a thin golden circle on the ground. */
    public static void reach(ServerPlayer you, Vec3 at, double radius, int ticks, String tag) {
        Eyes.only(you).at(SHELF.still("ring_reach", 0, ticks).scale((float) radius, 1, (float) radius).fade(4, 8).tag(tag), at.add(0, .03, 0), 0);
    }

    // =========================
    // Permissions
    // =========================

    /** A Permission opens round its holder: a golden circle runs outward over the ground, and its sign stands over them for a moment. */
    public static void permission(Eyes eyes, LivingEntity holder, Authority authority) {
        eyes.at(widened(SHELF.run("permission", 26), 1.6f), holder.position(), holder.yBodyRot);
        eyes.over(SHELF.still("sign_" + authority.id, 3, 44).scale(1.5f).fade(8, 12).spin(2f), holder, 1.1, null);
        eyes.ring(dust(authority), holder.position().add(0, .3, 0), 1, 30, .22);
        FoolSounds.play(eyes, chest(holder), "permission", 1.4f, 1f);
        authority.sound(eyes, chest(holder), 1f);
    }

    /** Somebody tries what a Permission has taken from them: the eye of the emblem looks at them, and shuts. */
    public static void refused(Eyes eyes, LivingEntity one) {
        eyes.over(SHELF.run("refused", 22), one, .9, null);
        eyes.burst(GLOOM.size(.15f), top(one).add(0, .9, 0), 5, .02, .06);
        FoolSounds.play(eyes, top(one), "refused", 1f, 1f);
    }

    /** The sign of an authority at a spot, or beside what it works on: 0 dark, 1 pale, 2 half bright, 3 bright. */
    public static void sign(Eyes eyes, Vec3 at, float yaw, Authority authority, int bright, int ticks, String tag) {
        eyes.at(SHELF.still("sign_" + authority.id, Math.clamp(bright, 0, 3), ticks).tag(tag), at, yaw);
    }

    /** Its line comes to light: when its key opens for the first time, or you receive it. Out of the eye behind your head to its sign. */
    public static void comesToLight(Eyes eyes, LivingEntity who, Authority authority) {
        double turn = Math.toRadians(authority.ordinal() * 40);
        float back = who.yBodyRot + 180;
        Vec3 eye = top(who).add(0, .7, 0).add(ahead(back, .4)), way = ahead(who.yBodyRot + 90, Math.sin(turn)).add(0, Math.cos(turn), 0);
        eyes.at(SHELF.opens("emblem_eye", 10, 60).scale(.7f), eye, back);
        eyes.facing(SHELF.comes("line_grows", 20, 52).delay(6).scale(1.6f), eye, way);
        eyes.at(SHELF.still("sign_" + authority.id, 3, 34).delay(24).fade(4, 10), eye.add(way.scale(2.1)), back);
        eyes.later(24, () -> {
            eyes.burst(dust(authority), eye.add(way.scale(2)), 14, .02, .09);
            authority.sound(eyes, eye, 1f);
        });
    }

    // =========================
    // Feeling for danger
    // =========================

    /** Only you, from Sequence 5 on: three short yellow strokes beside you that point at whoever is about to do it. Together with FoolHud.danger. */
    public static void danger(ServerPlayer you, Vec3 from, int ticks) {
        Vec3 way = from.subtract(chest(you)).normalize();
        Eyes.only(you).facing(SHELF.living("danger", ticks, 3), chest(you).add(way.scale(1.1)), way);
    }

    /** Only you, from Sequence 2 on: a pale line in the air along which it will come, before it happens. */
    public static void danger(ServerPlayer you, Vec3 from, Vec3 to, int ticks) {
        Eyes.only(you).between(SHELF.living("danger_line", ticks, 4), from, to);
    }
}
