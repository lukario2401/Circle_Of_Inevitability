package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.Gait;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * The five Mythical Forms, becoming Darkness, coming back out of the dark, and what the passives, the authorities and their Permissions show. Visual only: how
 * large a body really is, how fast it runs and whether its own shape is hidden is the business of status/GiantForm (.hidesBody()).
 */
public final class FormsFx {

    private FormsFx() {}

    // =========================
    // Mythical Forms
    // =========================

    /** Nobody sees what is inside the water from here on: change the body now. The form stands there a moment later. */
    public static final int CHANGES = 11;

    /** How high the form of a Sequence is, in blocks. */
    public static int height(int sequence) {
        return switch (Math.clamp(sequence, 0, 4)) {
            case 0 -> 8;
            case 1, 2 -> 6;
            case 3 -> 3;
            default -> 2;
        };
    }

    /** Somebody shows what they are: black water shoots up round them, and the form stands in it for 'ticks'. */
    public static void form(Eyes eyes, LivingEntity who, int sequence, int ticks, String tag) {
        Vec3 middle = who.position().add(0, height(sequence) * .5, 0);
        eyes.at(SHELF.run("change", 26).scale(changeSize(sequence)), who.position(), who.yBodyRot);
        eyes.later(CHANGES, () -> {
            formLook(eyes, who, sequence, ticks, tag);
            eyes.burst(DROP.size(.18f), middle, 30 + 6 * height(sequence), .1, .2 + height(sequence) * .04);
            eyes.burst(GLEAM.size(.14f), middle, 20 + 3 * height(sequence), .06, .2 + height(sequence) * .03);
        });
        DarknessSounds.play(eyes, middle, "change", 1.6f, 1f);
        eyes.later(CHANGES, () -> {
            switch (Math.clamp(sequence, 0, 4)) {
                case 4 -> DarknessSounds.play(eyes, middle, "form_4", 1.6f, 1f);
                case 3 -> DarknessSounds.play(eyes, middle, "form_3", 2f, 1f);
                case 2 -> DarknessSounds.play(eyes, middle, "form_2", 2.6f, 1f);
                case 1 -> DarknessSounds.play(eyes, middle, "form_1", 3f, 1f);
                default -> DarknessSounds.play(eyes, middle, "form_0", 4f, 1f);
            }
        });
    }

    private static float changeSize(int sequence) {
        return Math.max(1, height(sequence) / 2.8f);
    }

    /**
     * Only the form on the body, 'ticks' long: for somebody who has just come near, for an image, for a mob. It breathes while they stand and runs or strides when
     * they move, with its steps (particles/fx/Gait). Whoever wears it does not have it before their eyes.
     */
    public static void formLook(Eyes eyes, LivingEntity who, int sequence, int ticks, String tag) {
        // a body that has grown already (GiantForm) does not make the form larger: it is built in its true size
        switch (Math.clamp(sequence, 0, 4)) {
            case 4 -> Gait.of(left -> SHELF.living("form_4", left, 12)).moves(left -> SHELF.turning("form_4_runs", left, 1.3f)).fadeIn(3)
                    .step(5, wolf -> DarknessSounds.play(eyes, wolf.position(), "paws", .7f, 1f)).wear(eyes, who, ticks, tag);
            case 3 -> Gait.of(left -> SHELF.living("form_3", left, 14)).moves(left -> SHELF.turning("form_3_runs", left, 1.7f)).fadeIn(3)
                    .step(7, wolf -> {
                        DarknessSounds.play(eyes, wolf.position(), "paws", 1f, .8f);
                        greyGround(eyes, wolf.position(), 100);
                    }).wear(eyes, who, ticks, tag);
            case 2 -> Gait.of(left -> SHELF.living("form_2", left, 15)).moves(left -> SHELF.turning("form_2_walks", left, 3.2f)).fadeIn(3)
                    .step(13, giant -> DarknessSounds.play(eyes, giant.position(), "heavy_step", 1f, 1f)).wear(eyes, who, ticks, tag);
            case 1 -> Gait.of(left -> SHELF.living("form_1", left, 15)).moves(left -> SHELF.turning("form_1_walks", left, 3.2f)).fadeIn(3)
                    .step(13, giant -> DarknessSounds.play(eyes, giant.position(), "heavy_step", 1.1f, .85f)).wear(eyes, who, ticks, tag);
            default -> {
                eyes.worn(SHELF.living("form_0", ticks, 22).fade(4, 16).tag(tag), who, 0);
                eyes.worn(SHELF.living("crescent_behind", ticks, 18).fade(30, 16).tag(tag).key(0, pose().forward(-1.4f)), who, 4.6);
            }
        }
    }

    /** The wolf of Sequence 3 has walked here: the grass turns grey. */
    public static void greyGround(Eyes eyes, Vec3 ground, int ticks) {
        eyes.at(SHELF.comes("grey_ground", 8, ticks).fade(2, 40), ground.add(0, .02, 0), eyes.level().getRandom().nextInt(360));
    }

    /** The two that walk on four legs howl when they begin, from Sequence 3 on. */
    public static void formHowls(Eyes eyes, LivingEntity who, double radius) {
        NightFx.howl(eyes, who.getEyePosition(), radius);
    }

    /** The wave starts so long after the giant of Sequence 1 began to swing: call NightFx.swordWave then. */
    public static final int GIANT_SWINGS = 7;

    /** The giant of Sequence 1 swings the sword in its hand. It has to wear its form under this tag. */
    public static void giantSwings(LivingEntity who, String tag) {
        Gait.once(who, tag, SHELF.of("form_1_swings").key(0, pose().frame(0)).key(5, pose().frame(1), Ease.OUT).key(9, pose().frame(4), Ease.IN).key(16, pose().frame(6)), 16);
    }

    /** Darkness opens her eyes behind the veil: whoever sees them is at peace and afraid at once. */
    public static void eyesOpen(Eyes eyes, LivingEntity who, int ticks) {
        eyes.worn(SHELF.of("form_0_eyes").lifetime(ticks).fade(2, 4).key(0, pose().frame(0)).key(10, pose().frame(4)).key(Math.max(11, ticks - 8), pose().frame(4)).key(ticks, pose().frame(5)), who, 0);
        DarknessSounds.play(eyes, who.getEyePosition(), "look", 1.6f, .8f);
    }

    /** They take their own shape again: the water falls. */
    public static void formEnds(Eyes eyes, LivingEntity who, int sequence, String tag) {
        Vec3 middle = who.position().add(0, height(sequence) * .5, 0);
        eyes.at(SHELF.through("change", 14, 5, 8).scale(changeSize(sequence)), who.position(), who.yBodyRot);
        Gait.end(eyes, who, tag);
        eyes.clear(who, tag);
        eyes.burst(DROP.size(.16f), middle, 40, .08, .26);
        DarknessSounds.play(eyes, middle, "form_ends", 1.4f, 1f);
    }

    // =========================
    // Becoming Darkness, coming back
    // =========================

    /** Only a ring of the moon is left at this tick. */
    public static final int ASCENDED = 110;

    /** Somebody becomes Darkness: a crimson moon over them is eaten by black until only a ring of it is left, and the five signs of the emblem light up one by one. */
    public static void ascension(Eyes eyes, LivingEntity who, String tag) {
        Vec3 at = who.position();
        eyes.at(SHELF.comes("ascension", ASCENDED, ASCENDED + 90).scale(1.4f).fade(24, 40).tag(tag), at.add(0, 26, 0), who.getYRot() + 180);
        eyes.at(SHELF.still("emblem_ground", 0, ASCENDED + 90).scale(2.2f, 1, 2.2f).spin(.5f).fade(30, 40).tag(tag), at.add(0, .04, 0), 0);
        Authority[] all = Authority.values();
        for (int i = 0; i < all.length; i++) {
            Authority authority = all[i];
            Vec3 spot = beside(at, 72 * i, 4.2, 0);
            eyes.later(20 + i * 16, () -> {
                eyes.at(SHELF.of("sign_" + authority.id).lifetime(ASCENDED + 70 - 20).scale(1.4f).fade(6, 30).spin(1.5f).tag(tag).key(0, pose().frame(1)).key(14, pose().frame(3)).during(0, 60, pose().up(1.4f), Ease.OUT), spot.add(0, 1, 0), 72 * authority.ordinal());
                eyes.burst(dust(authority).size(.14f), spot.add(0, 1.4, 0), 18, .04, .18);
                authority.sound(eyes, spot, 1f);
            });
        }
        eyes.later(ASCENDED, () -> NightFx.surge(eyes, at, 60, 34));
        DarknessSounds.playFor(eyes, "ascension", 1f, 1f);
    }

    /** They stand there again at this tick: show the body then. */
    public static final int RETURNED = 34;

    /** Killed in the dark, a Knight comes back out of it: a black pool, a hand on its edge, a shoulder, then they stand. */
    public static void returns(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("knight_returns", RETURNED + 10).fade(4, 8), at, yaw);
        eyes.later(RETURNED, () -> TideFx.splash(eyes, at, 1.6f));
        DarknessSounds.play(eyes, at, "returns", 1.2f, 1f);
    }

    // =========================
    // Authorities and Permissions
    // =========================

    /** Whose power is this? The sign of an authority, small, over somebody or something. Bright if it is held in full. */
    public static void sign(Eyes eyes, Authority authority, LivingEntity over, LivingEntity viewer, boolean inFull, int ticks) {
        eyes.over(SHELF.still("sign_" + authority.id, inFull ? 3 : 2, ticks).fade(3, 6).scale(.7f).during(0, 6, pose().up(.2f), Ease.OUT), over, .4, viewer);
    }

    /** A Permission opens round its holder, 'radius' blocks wide, with the voice of its authority. */
    public static void permission(Eyes eyes, LivingEntity who, Authority authority, double radius) {
        eyes.at(widened(SHELF.run("permission", 30), (float) radius / 2.7f), who.position().add(0, .1, 0), who.yBodyRot);
        sign(eyes, authority, who, null, true, 40);
        authority.sound(eyes, chest(who), .8f);
        DarknessSounds.play(eyes, chest(who), "permission", 1.2f, 1f);
    }

    /** Something doesn't work here, because somebody holds the authority over it: its sign flickers on whoever tried. */
    public static void refused(Eyes eyes, Authority authority, LivingEntity who) {
        eyes.over(SHELF.of("sign_" + authority.id).lifetime(14).fade(0, 5).scale(.6f).key(0, pose().frame(3)).key(6, pose().frame(0)), who, .3, null);
        eyes.burst(dust(authority), top(who), 8, .03, .12);
        DarknessSounds.play(eyes, chest(who), "refused", .9f, 1f);
    }

    /** They receive an authority: the whole sacred emblem turns before them. */
    public static void emblem(Eyes eyes, LivingEntity who, int ticks) {
        eyes.on(SHELF.living("emblem", ticks, 9).fade(10, 14).spin(1.2f).during(0, 0, pose().scale(.3f)).during(0, 14, pose().scale(1f), Ease.OUT), who, new Vec3(0, who.getBbHeight() + 2, 0), who.getYRot() + 180);
        DarknessSounds.play(eyes, top(who), "permission", 1.2f, 1f);
    }

    // =========================
    // Passives
    // =========================

    /** The Night has risen by one: a thin moon goes up over a dark ring. Best for Eyes.only(you). */
    public static void nightRises(Eyes eyes, LivingEntity who) {
        eyes.over(SHELF.run("night_level", 22).scale(.7f), who, .2, null);
    }

    /** Feeling for danger: a claw of crimson light on the ground round you points at what hunts you, only for you. The edge of your screen: DarknessHud.danger. */
    public static void danger(Eyes you, LivingEntity who, Vec3 hunter) {
        float yaw = yaw(who.position(), hunter);
        you.on(SHELF.living("danger", 24, 4).fade(3, 6), who, ahead(yaw, 1.4).add(0, .15, 0), yaw);
    }

    /** Somebody prays to you, 'way' is where they are: only you hear it, and drops of light show the way for a moment. */
    public static void prayer(Eyes you, LivingEntity who, Vec3 where) {
        Vec3 way = where.subtract(who.position());
        if (way.lengthSqr() > 4) you.line(SOUL, chest(who), chest(who).add(way.normalize().scale(Math.min(8, way.length()))), 3);
        DarknessSounds.playFor(you, "prayer", 1f, 1f);
    }
}
