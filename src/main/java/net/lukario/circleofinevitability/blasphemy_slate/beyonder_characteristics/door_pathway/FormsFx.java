package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * The five Mythical Forms, becoming the Door, and what the passives show. Visual only: how large a body really is, how it flies and whether its own shape is
 * hidden is the business of status/GiantForm (.hidesBody()).
 */
public final class FormsFx {

    private FormsFx() {}

    // =========================
    // Mythical Forms
    // =========================

    /** The form is there at this tick. */
    public static final int FORM_STANDS = 14;

    /** How high the form of a Sequence is, in blocks. */
    public static int height(int sequence) {
        return switch (Math.clamp(sequence, 0, 4)) {
            case 0 -> 20;
            case 1 -> 12;
            case 2 -> 8;
            case 3 -> 5;
            default -> 3;
        };
    }

    /** Somebody shows what they are: the change, its sound, and the form for 'ticks'. */
    public static void form(Eyes eyes, LivingEntity who, int sequence, int ticks, String tag) {
        Vec3 middle = who.position().add(0, height(sequence) * .5, 0);
        eyes.at(SHELF.run("everywhere", 20).scale(height(sequence) / 5f).spin(3), who.position(), who.getYRot());
        eyes.burst(WORM, middle, 20 + 4 * height(sequence), .08, .1 + height(sequence) * .03);
        eyes.about(STAR.size(.25f), middle, height(sequence) * .7, height(sequence) * .5, 30);
        eyes.later(FORM_STANDS / 2, () -> formLook(eyes, who, sequence, true, ticks, tag));
        switch (Math.clamp(sequence, 0, 4)) {
            case 4 -> DoorSounds.play(eyes, middle, "form_4", 1.6f, 1f);
            case 3 -> DoorSounds.play(eyes, middle, "form_3", 2f, 1f);
            case 2 -> DoorSounds.play(eyes, middle, "form_2", 2.4f, 1f);
            case 1 -> DoorSounds.play(eyes, middle, "form_1", 3f, 1f);
            default -> DoorSounds.play(eyes, middle, "form_0", 4f, 1f);
        }
    }

    /**
     * Only the form on the body, 'ticks' long: for somebody who has just come near, for an image, for a mob. 'real': at Sequence 1 one of the nine planets
     * wears a ring, and that is how the real one is told from the images. Whoever wears it does not have it before their eyes.
     */
    public static void formLook(Eyes eyes, LivingEntity who, int sequence, boolean real, int ticks, String tag) {
        // a body that has grown already (GiantForm) does not make the form larger: it is built in its true size
        switch (Math.clamp(sequence, 0, 4)) {
            case 4 -> wear(eyes, SHELF.turning("form_4", ticks, 9), who, tag);
            case 3 -> wear(eyes, SHELF.turning("form_3", ticks, 12), who, tag);
            case 2 -> wear(eyes, SHELF.laps("form_2", ticks, 45), who, tag);
            case 1 -> {
                wear(eyes, SHELF.turning("form_1", ticks, 14), who, tag);
                wear(eyes, SHELF.still(real ? "form_1_planets" : "form_1_planets_plain", 0, ticks).spin(.6f), who, tag);
            }
            default -> {
                wear(eyes, SHELF.living("form_0", ticks, 24), who, tag);
                wear(eyes, SHELF.comes("form_0_steps_out", 40, ticks), who, tag);
            }
        }
    }

    private static void wear(Eyes eyes, ModelFx form, LivingEntity who, String tag) {
        eyes.worn(form.fade(8, 10).tag(tag), who, 0);
    }

    /** The mantle's Door is wide open at this tick: send the Keyhole then, from mantleDoor(who). */
    public static final int MANTLE_OPEN = 8;

    /** Sequence 3: every four seconds one Door of the mantle opens. */
    public static void mantleOpens(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("form_3_door", 24), who, 0);
        DoorSounds.play(eyes, mantleDoor(who), "door_opens", 1f, 1.2f);
    }

    /** Where that Door stands: beside the left shoulder. */
    public static Vec3 mantleDoor(LivingEntity who) {
        return who.position().add(ahead(who.yBodyRot - 60, 1)).add(0, 3.6, 0);
    }

    /** They take their own shape again. */
    public static void formEnds(Eyes eyes, LivingEntity who, int sequence, String tag) {
        eyes.clear(who, tag);
        Vec3 middle = who.position().add(0, height(sequence) * .5, 0);
        eyes.ring(WORM, middle, height(sequence) * .5, 30, -.05 * height(sequence) * .5);
        eyes.about(STAR.size(.2f), middle, height(sequence) * .6, height(sequence) * .5, 30);
        DoorSounds.play(eyes, middle, "form_ends", 1.4f, 1f);
    }

    // =========================
    // Becoming the Door
    // =========================

    /** The stair of Doors is built at this tick. */
    public static final int ASCENDED = 70;

    /** Somebody becomes the Door: every Door stands open, a stair of small ones winds up to a star, and the sign hangs in the sky. */
    public static void ascension(Eyes eyes, LivingEntity who, String tag) {
        Vec3 at = who.position();
        eyes.at(SHELF.comes("ascension", ASCENDED, ASCENDED + 100).fade(4, 30).tag(tag), at, who.getYRot());
        eyes.later(ASCENDED - 20, () -> worldIsDoor(eyes, at.add(0, 60, 0), 200, tag));
        for (int i = 0; i < 7; i++) {
            Authority authority = Authority.values()[i];
            eyes.later(i * 10, () -> eyes.ring(stars(authority).size(.3f), at.add(0, 1 + authority.ordinal() * 1.4, 0), 2.6, 24, .06));
        }
        DoorSounds.playFor(eyes, "ascension", 1f, 1f);
    }

    /** The sign of the Door in the sky, over an ascension and in the Night of a Thousand Doors. */
    public static void worldIsDoor(Eyes eyes, Vec3 sky, int ticks, String tag) {
        for (int side = 0; side < 2; side++) eyes.at(SHELF.living("world_is_door", ticks, 20).scale(4).fade(30, 40).spin(.15f).tag(tag), sky, 90 * side);
    }

    // =========================
    // Passives
    // =========================

    /** Hard to keep: a hold on you has ended early. */
    public static void slipsFree(Eyes eyes, LivingEntity who) {
        eyes.burst(LINK, chest(who), 6, .04, .14);
        eyes.burst(stars(Authority.DOOR), chest(who), 4, .03, .1);
        DoorSounds.play(eyes, chest(who), "door", .5f, 1.5f);
    }

    /** Reader's eye: the sign of their Pathway over somebody you have looked at, only for you. Again every 20 ticks. 'pathway' is the id of a Pathway. */
    public static void readersEye(ServerPlayer you, LivingEntity who, String pathway) {
        if (SHELF.has("emblem_" + pathway)) Eyes.only(you).over(SHELF.still("emblem_" + pathway, 0, 21).scale(.45f), who, -.5, you); // it is built to hang over a Door
    }

    /** Whose power is this? The sign of an authority, small, over somebody or something. */
    public static void sign(Eyes eyes, Authority authority, LivingEntity over, LivingEntity viewer, int ticks) {
        eyes.over(SHELF.still("sign_" + authority.id, 0, ticks).fade(3, 6).during(0, 6, pose().up(.2f), Ease.OUT), over, .4, viewer);
    }

    /** Starry eyes: what is invisible glimmers, only for you. Again every 10 ticks. */
    public static void glimmers(ServerPlayer you, LivingEntity hidden) {
        Eyes.only(you).about(stars(Authority.CONCEALMENT), hidden.position().add(0, hidden.getBbHeight() / 2, 0), hidden.getBbWidth() * 1.2, hidden.getBbHeight(), 5);
    }

    /** Prayers: a friend in need calls, only you hear it, and a thread of stars shows the way for a moment. */
    public static void prayer(ServerPlayer you, LivingEntity friend) {
        Eyes only = Eyes.only(you);
        Vec3 way = friend.position().subtract(you.position());
        if (friend.level() == you.level() && way.lengthSqr() > 4) only.line(stars(Authority.SPACE), chest(you), chest(you).add(way.normalize().scale(Math.min(8, way.length()))), 3);
        DoorSounds.playFor(only, "prayer", 1f, 1f);
    }
}
