package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.Gait;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** The Mythical Forms, getting up from the dead, prayers, and what happens when somebody becomes the Fool. Visual only. */
public final class FormsFx {

    private FormsFx() {}

    // =========================
    // Mythical Forms
    // =========================

    /** The body can be hidden, and the form shows, at this tick. */
    public static final int CHANGES = 9;
    /** At Sequence 0 the cloak needs longer. */
    public static final int CLOAK_STANDS = 24;

    /** How high the form of a Sequence is, in blocks. */
    public static double height(int sequence) {
        return sequence >= 4 ? 2 : sequence == 3 ? 1.5 : sequence == 2 ? 3.2 : 4.4;
    }

    /** From this tick on the form is there. */
    public static int changes(int sequence) {
        return sequence <= 0 ? CLOAK_STANDS : CHANGES;
    }

    /** You show what you are: a body comes apart into worms, or gray fog gathers from all sides. The form stays for 'ticks'. */
    public static void form(Eyes eyes, LivingEntity who, int sequence, int ticks, String tag) {
        Vec3 middle = who.position().add(0, height(sequence) / 2, 0);
        FoolSounds.play(eyes, middle, "change", 1.8f, 1f);
        if (sequence <= 0) eyes.worn(SHELF.run("form_0_comes", CLOAK_STANDS + 8).fade(2, 4), who, 0);
        else fallsApart(eyes, who);
        eyes.about(HAZE.size(.5f).endSize(1.2f), middle, 3, height(sequence), 14);
        eyes.later(changes(sequence), () -> {
            formLook(eyes, who, sequence, ticks, tag);
            switch (Math.clamp(sequence, 0, 4)) {
                case 4 -> FoolSounds.play(eyes, middle, "form_4", 1.6f, 1f);
                case 3 -> FoolSounds.play(eyes, middle, "form_3", 1.8f, 1f);
                case 2 -> FoolSounds.play(eyes, middle, "form_2", 2.6f, 1f);
                case 1 -> FoolSounds.play(eyes, middle, "form_1", 3f, 1f);
                default -> FoolSounds.play(eyes, middle, "form_0", 4f, 1f);
            }
        });
    }

    /** Only a body that comes apart into worms, only worms from CHANGES on. */
    public static void fallsApart(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("falls_apart", 24).scale(bodySize(who)).fade(1, 4), who.position(), who.yBodyRot);
    }

    /** Only the form on the body, 'ticks' long: for somebody who has just come near, for an image, for a mob. It is built in its true size. At Sequence 3 it is one of the three heaps. */
    public static void formLook(Eyes eyes, LivingEntity who, int sequence, int ticks, String tag) {
        switch (Math.clamp(sequence, 0, 4)) {
            case 4 -> Gait.of(left -> SHELF.living("form_4", left, 6)).moves(left -> SHELF.turning("form_4_walks", left, 3)).fadeIn(3)
                    .step(11, worms -> FoolSounds.play(eyes, worms.position(), "crawls", .6f, 1.1f)).wear(eyes, who, ticks, tag);
            case 3 -> Gait.of(left -> SHELF.living("form_3", left, 6)).fadeIn(3).wear(eyes, who, ticks, tag);
            case 2 -> Gait.of(left -> SHELF.living("form_2", left, 5)).fadeIn(4).wear(eyes, who, ticks, tag);
            case 1 -> Gait.of(left -> SHELF.living("form_1", left, 7)).fadeIn(4).wear(eyes, who, ticks, tag);
            default -> Gait.of(left -> SHELF.living("form_0", left, 9)).moves(left -> SHELF.living("form_0_goes", left, 5)).fadeIn(4)
                    .step(16, cloak -> FoolSounds.play(eyes, cloak.position(), "crawls", .7f, .7f)).wear(eyes, who, ticks, tag);
        }
    }

    /** Sequence 3: one of the other two heaps you are at once, on the ground at 'at'. */
    public static void heap(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("form_3", ticks, 6).fade(6, 8).tag(tag), at, yaw);
    }

    /** You are there at this tick. */
    public static final int NEXT_HEAP = 7;

    /** And you go from one to the other as you like, or one body becomes three. */
    public static void toTheNext(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.between(SHELF.living("heaps_split", NEXT_HEAP + 7, 1.5f).scale(1.6f, 1.6f, 1).fade(1, 5), from.add(0, .05, 0), to.add(0, .05, 0));
        FoolSounds.play(eyes, to, "heaps", 1.1f, 1f);
    }

    /** Sequence 2 and below: the tentacles that nobody sees, only for whoever may see them. 'who' has to wear the form. */
    public static void arms(Eyes they, LivingEntity who, int ticks, String tag) {
        they.worn(SHELF.living("form_2_arms", ticks, 6).fade(8, 8).tag(tag), who, 0);
        FoolSounds.play(they, chest(who), "tentacles", .9f, .8f);
    }

    /** The hem does its trick at this tick: a card, an Air Bullet, a thread pulled. */
    public static final int HEM = 7;

    /** Sequence 0, every 3 seconds: a wet tentacle whips up out of the ground and points at 'target'. */
    public static void hem(Eyes eyes, LivingEntity who, Vec3 target) {
        float yaw = yaw(who.position(), target);
        eyes.at(SHELF.run("hem_strikes", 16), who.position().add(ahead(yaw, 1.2)), yaw);
        FoolSounds.play(eyes, who.position().add(ahead(yaw, 2)), "hem", 1.2f, 1f);
    }

    /** They have a body again: the worms gather. */
    public static void formEnds(Eyes eyes, LivingEntity who, int sequence, String tag) {
        Gait.end(eyes, who, tag);
        eyes.clear(who, tag);
        eyes.at(SHELF.back("falls_apart", 20).scale(bodySize(who)), who.position(), who.yBodyRot);
        eyes.about(HAZE, who.position().add(0, height(sequence) / 2, 0), 2, height(sequence), 12);
        FoolSounds.play(eyes, chest(who), "form_ends", 1.3f, 1f);
    }

    // =========================
    // Getting up from the dead
    // =========================

    /** You die: the body falls apart into worms, and a point of light goes away upward into the fog. */
    public static void dies(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("dies", 30).scale(bodySize(who)), who.position(), who.yBodyRot);
        FoolSounds.play(eyes, chest(who), "dies", 1.4f, 1f);
    }

    /** You are there at this tick: put them there, or show them, then. */
    public static final int RETURNED = 33;

    /** Out of fog worms run together from all sides, pile up into the shape of a person and are one. */
    public static void returns(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("returns", RETURNED + 12).scale(size).fade(4, 6), at, yaw);
        eyes.about(HAZE.size(.5f).endSize(1.3f), at.add(0, .6, 0), 4 * size, 1, 16);
        FoolSounds.play(eyes, at.add(0, 1, 0), "comes_back", 1.6f, 1f);
    }

    /** Only you: how often you can still get up, a ring of small sleeping worms over your hand. */
    public static void lives(ServerPlayer you, int left, int ticks, String tag) {
        Eyes.only(you).held(SHELF.still("four_lives", Math.clamp(left, 0, 6), ticks).spin(1.4f).scale(.7f).fade(5, 6).tag(tag).key(0, pose().forward(.8f)), you, you.getBbHeight() * .62);
        FoolHud.lives(you, left, 4);
    }

    // =========================
    // Becoming one, being prayed to
    // =========================

    /** The nine lines are all out at this tick. */
    public static final int ADVANCED = 45;

    /** You take a step up: the emblem of the Fool opens behind you, its nine lines run out from the eye one after the other. */
    public static void advance(Eyes eyes, LivingEntity who, LivingEntity viewer) {
        eyes.on(SHELF.comes("advance", ADVANCED, ADVANCED + 35).fade(4, 16), who, new Vec3(0, who.getBbHeight() + 1.6, 0), viewer == null ? who.yBodyRot : Eyes.facingYaw(who, viewer));
        eyes.at(SHELF.still("emblem_ground", 0, ADVANCED + 35).scale(1.4f, 1, 1.4f).spin(.6f).fade(12, 16), who.position().add(0, .04, 0), 0);
        for (int i = 0; i < 9; i++) {
            Authority authority = Authority.values()[i];
            eyes.later(6 + i * 4, () -> eyes.burst(dust(authority), top(who).add(0, 1.4, 0), 8, .04, .18));
        }
        FoolSounds.play(eyes, chest(who), "advance", 1.8f, 1f);
    }

    /** The whole emblem hangs over them, an eye without a pupil and nine twisted lines: they have received an authority, or somebody asks who they are. */
    public static void emblem(Eyes eyes, LivingEntity who, LivingEntity viewer, int ticks, String tag) {
        eyes.on(SHELF.living("emblem", ticks, 9).fade(10, 14).tag(tag).key(0, pose().scale(.3f)).key(14, pose().scale(1), ModelFx.Ease.OUT), who, new Vec3(0, who.getBbHeight() + 1.8, 0), viewer == null ? who.yBodyRot : Eyes.facingYaw(who, viewer));
        FoolSounds.play(eyes, top(who), "permission", 1.2f, 1f);
    }

    /** So long the whole world stands still. */
    public static final int FORGOTTEN = 24;

    /** Somebody has become the Fool: everybody forgets for one second what they were doing. 'all' of them, wherever they are near a player. */
    public static void worldForgets(Eyes eyes, Collection<? extends LivingEntity> all) {
        for (LivingEntity one : all) eyes.over(SHELF.run("world_forgets", FORGOTTEN).fade(1, 5), one, .4, null);
        FoolSounds.playFor(eyes, "world_forgets", 1f, 1f);
    }

    /** And then something stands in the chat that nobody wanted to write: in the book it was a love telegram. */
    public static void telegram(Eyes eyes, LivingEntity one) {
        eyes.over(SHELF.living("telegram", 70, 5).fade(3, 14).key(0, pose().up(1.8f)).key(50, pose().up(0f), ModelFx.Ease.OUT), one, .3, null);
        FoolSounds.play(eyes, top(one), "telegram", .9f, 1f);
    }

    /** Somebody prays to you: three lines of an honorific name rise out of folded hands. You hear it wherever you are. */
    public static void prays(Eyes eyes, LivingEntity one, ServerPlayer god) {
        eyes.worn(SHELF.living("prayer", 60, 5).scale(bodySize(one)).fade(8, 14), one, 0);
        if (god != null) FoolSounds.playFor(Eyes.only(god), "prayer", 1f, 1f);
    }

    /** The mask alone, cold and smooth, without eyes: for the last ritual, for a wall, for whoever looks into the hood. */
    public static void mask(Eyes eyes, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.living("mask_smooth", ticks, 8).scale(size).fade(8, 10).tag(tag), at, yaw);
    }
}
