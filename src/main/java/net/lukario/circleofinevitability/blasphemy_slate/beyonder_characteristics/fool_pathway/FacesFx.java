package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.Gait;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 4: Shapeshifting. Faces that run like wax and set again, no face at all, Wipe the Face, the bookmark, body and spirit, and the land as you say it is. Visual only. */
public final class FacesFx {

    private FacesFx() {}

    // =========================
    // Take a Face
    // =========================

    /** You have to look at somebody for so long, and then you remember them for good. */
    public static final int LEARNT = 60;

    /** A pale copy of their face lifts off toward you. Clear 'tag' when you look away. */
    public static void learns(Eyes eyes, LivingEntity target, LivingEntity you, String tag) {
        eyes.on(SHELF.run("face_learnt", LEARNT).scale(bodySize(target)).fade(4, 4).tag(tag), target, Vec3.ZERO, Eyes.facingYaw(target, you));
        FoolSounds.play(eyes, brow(target), "face_learnt", .8f, 1f);
    }

    /** They are somebody else from this tick on: change the look then. */
    public static final int FACE_CHANGED = 12;

    /** The face runs like wax and sets again into another one; a ring of wax takes the body along. Backwards, too: taking off a face looks the same. */
    public static void changes(Eyes eyes, LivingEntity who) {
        float size = bodySize(who);
        eyes.onFace(SHELF.run("wax_runs", FACE_CHANGED).fade(1, 0), who);
        eyes.onFace(SHELF.run("wax_sets", 16).delay(FACE_CHANGED).fade(0, 3), who);
        eyes.worn(SHELF.run("wax_body", 22).scale(size).delay(3), who, 0);
        eyes.later(4, () -> eyes.about(WAX, brow(who), .5, .4, 6));
        FoolSounds.play(eyes, chest(who), "face_changes", 1f, 1f);
    }

    /** A disguise falls off: somebody saw through it, or holds the Permission of Shapeshifting. */
    public static void faceFalls(Eyes eyes, LivingEntity who) {
        eyes.onFace(SHELF.run("mask_falls", 18), who);
        eyes.burst(WAX, brow(who), 10, .04, .16);
        FoolSounds.play(eyes, brow(who), "face_falls", 1.1f, 1f);
    }

    /** A mask from your list in the air: over somebody whose face it was, on a table, in a shop of masks. */
    public static void mask(Eyes eyes, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.living("mask", ticks, 6).scale(size).fade(4, 6).tag(tag), at, yaw);
    }

    // =========================
    // No Face
    // =========================

    /** Nobody can name you from this tick on. */
    public static final int FACELESS = 10;

    /** Eyes, nose and mouth slide together under the skin; smooth skin for 'ticks'. From Sequence 5 on with 'falseEyes' that look about on their own. */
    public static void noFace(Eyes eyes, LivingEntity who, boolean falseEyes, int ticks, String tag) {
        float size = bodySize(who);
        eyes.onFace(SHELF.run("no_face_comes", FACELESS + 1).tag(tag), who);
        eyes.onFace(SHELF.living("no_face", ticks - FACELESS, 9).delay(FACELESS).fade(1, 6).tag(tag), who);
        if (falseEyes) eyes.worn(SHELF.living("false_eyes", ticks - FACELESS, 7).scale(size).delay(FACELESS).fade(6, 6).tag(tag), who, 0);
        FoolSounds.play(eyes, brow(who), "no_face", 1f, 1f);
    }

    /** From Sequence 2 on you give yourself new limbs: an arm grows. 'left' for the other side. */
    public static void limbGrows(Eyes eyes, LivingEntity who, boolean left) {
        float size = bodySize(who);
        eyes.worn(SHELF.run("new_limb", 24).scale(left ? -size : size, size, size).fade(1, 6), who, 0);
        eyes.about(WAX, chest(who), .9, .5, 5);
        FoolSounds.play(eyes, chest(who), "limb_grows", 1f, 1f);
    }

    // =========================
    // Wipe the Face
    // =========================

    /** What is gone after one press at a Sequence: everything up to there as well. */
    public enum Wiped {
        EYES("eyes", 6), MOUTH("mouth", 5), NAME("name", 4), SHAPE("shape", 3), HANDS("hands", 2), NEIGHBOUR("neighbour", 1), ITSELF("itself", 0);

        /** The last part of the icon wipe_&lt;id&gt;. */
        public final String id;
        public final int from;

        Wiped(String id, int from) {
            this.id = id;
            this.from = from;
        }

        public static Wiped of(int sequence) {
            for (Wiped wiped : values()) if (sequence >= wiped.from) return wiped;
            return ITSELF;
        }
    }

    /** The face is gone at this tick. */
    public static final int WIPED = 5;

    /** Your flat hand passes before their face as over a blackboard, and what it wiped is gone for 'ticks'. */
    public static void wipes(Eyes eyes, LivingEntity target, LivingEntity you, Wiped what, int ticks, String tag) {
        float size = bodySize(target);
        eyes.clear(target, tag);
        eyes.on(SHELF.run("wipe_hand", 10).scale(size), target, Vec3.ZERO, Eyes.facingYaw(target, you));
        eyes.worn(SHELF.still("wiped", what.ordinal(), Math.max(2, ticks - WIPED)).scale(personSize(target)).delay(WIPED).fade(0, 8).tag(tag), target, 0);
        eyes.later(WIPED, () -> {
            Vec3 face = brow(target).add(ahead(target.yHeadRot, target.getBbWidth() * .6));
            eyes.facing(SHELF.run("wipe_dust", 22).scale(size), face, you.getEyePosition().subtract(face));
            eyes.about(CHALK, face, .8 * size, .5 * size, 6);
        });
        FoolSounds.play(eyes, brow(target), "wiped", 1.1f, 1f);
        if (what.from <= 1) eyes.later(WIPED, () -> FoolSounds.play(eyes, brow(target), "wiped_away", 1.2f, 1f));
        if (target instanceof ServerPlayer blind) eyes.later(WIPED, () -> FoolHud.veil(blind, FoolHud.Veil.BLANK, Math.min(ticks, 60)));
    }

    // =========================
    // Give a Face
    // =========================

    /** It is on at this tick: change the look then. */
    public static final int FACE_ON = 12;

    /** A mask comes toward their face and sinks into it. */
    public static void gives(Eyes eyes, LivingEntity you, LivingEntity to) {
        eyes.between(SHELF.run("idea_moves", 8).scale(1.2f, 1.2f, 1), hand(you, eyes), brow(to));
        eyes.onFace(SHELF.run("give_face", 18), to);
        eyes.later(FACE_ON, () -> {
            eyes.worn(SHELF.run("wax_body", 18).scale(bodySize(to)), to, 0);
            FoolSounds.play(eyes, brow(to), "mask_put_on", .9f, 1f);
        });
        FoolSounds.play(eyes, brow(to), "face_given", 1f, 1f);
    }

    /** From Sequence 1 on things get one as well: a chest looks like a stone. 'size' is how large the thing is. */
    public static void givesToAThing(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("wax_body", 20).scale(size, size * .6f, size), at, 0);
        eyes.about(WAX, at.add(0, size * .5, 0), size, size, 6);
        FoolSounds.play(eyes, at, "face_given", .9f, .8f);
    }

    // =========================
    // Small as a Bookmark
    // =========================

    /** You are a bookmark from this tick on, and a body again this long after 'growsBack'. */
    public static final int SMALL = 14;

    public static void shrinks(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.at(SHELF.run("bookmark_shrinks", SMALL + 1).scale(bodySize(who)).fade(1, 0), who.position(), who.yBodyRot);
        eyes.worn(SHELF.living("bookmark", ticks, 5).delay(SMALL).fade(1, 1).tag(tag), who, .6);
        FoolSounds.play(eyes, chest(who), "shrinks", 1f, 1f);
    }

    /** One that lies in a picture frame, on a page, in a pocket: only the flat piece of flesh with its eye. */
    public static void bookmark(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("bookmark", ticks, 5).tag(tag), at, yaw);
    }

    /** From Sequence 1 on: a shadow on a wall. 'out' is the way the wall faces. */
    public static void shadow(Eyes eyes, Vec3 at, Vec3 out, int ticks, String tag) {
        eyes.facing(SHELF.living("bookmark_shadow", ticks, 8).fade(6, 6).tag(tag), at, out);
    }

    public static void growsBack(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.at(SHELF.back("bookmark_shrinks", SMALL).scale(bodySize(who)).fade(0, 1), who.position(), who.yBodyRot);
        eyes.about(CHALK, chest(who), .8, 1.2, 5);
        FoolSounds.play(eyes, chest(who), "grows_back", 1f, 1f);
    }

    /** The book is shut at this tick: they are between its pages. */
    public static final int BOOK_SHUT = 14;

    /** From Sequence 0 on you do it to an enemy: a book as high as they are shuts round them for 'ticks'. */
    public static void bookShuts(Eyes eyes, LivingEntity target, int ticks, String tag) {
        Vec3 at = target.position();
        eyes.at(SHELF.comes("book_shuts", BOOK_SHUT + 4, ticks).scale(Math.max(1, bodySize(target))).fade(2, 4).tag(tag), at, target.yBodyRot);
        eyes.later(BOOK_SHUT, () -> {
            eyes.about(CHALK, at.add(0, 1, 0), 2, 1.6, 10);
            eyes.burst(SCRAP, at.add(0, 1, 0), 8, .05, .15);
        });
        FoolSounds.play(eyes, at.add(0, 1, 0), "book_shuts", 1.3f, 1f);
    }

    /** And lets them out again. */
    public static void bookOpens(Eyes eyes, Vec3 at, float yaw, float size, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("book_shuts", 12).scale(size).fade(0, 3), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1, 0), "book_shuts", .9f, 1.3f);
    }

    // =========================
    // Body and Spirit
    // =========================

    /** You are all spirit at this tick, or all body again. */
    public static final int SPIRIT = 10;

    /** The body becomes glass from its feet upward and walks on as a clear one, for 'ticks'. */
    public static void allSpirit(Eyes eyes, LivingEntity who, int ticks, String tag) {
        float size = bodySize(who);
        eyes.worn(SHELF.run("body_to_spirit", SPIRIT + 1).scale(size), who, 0);
        eyes.later(SPIRIT, () -> Gait.of(left -> SHELF.still("spirit_walks", 0, left).scale(size)).moves(left -> SHELF.turning("spirit_walks", left, 2).scale(size)).wear(eyes, who, ticks, tag));
        eyes.about(GRAY_LIGHT, chest(who), .8, 1.8, 14);
        FoolSounds.play(eyes, chest(who), "all_spirit", 1.1f, 1f);
    }

    public static void allBody(Eyes eyes, LivingEntity who, String tag) {
        Gait.end(eyes, who, tag);
        eyes.worn(SHELF.back("body_to_spirit", SPIRIT).scale(bodySize(who)), who, 0);
        FoolSounds.play(eyes, chest(who), "all_body", 1f, 1f);
    }

    /** From Sequence 0 on your hand is a body while the rest of you is a spirit. */
    public static void spiritStrikes(Eyes eyes, LivingEntity who, LivingEntity target) {
        Vec3 hand = hand(who, eyes), way = chest(target).subtract(hand);
        eyes.facing(SHELF.living("spirit_hand", 8, 2).fade(1, 2).key(4, pose().forward((float) Math.max(0, Math.min(1.2, way.length() - .7))), Ease.IN), hand, way);
        eyes.later(4, () -> eyes.burst(GRAY_LIGHT, chest(target), 8, .06, .2));
        FoolSounds.play(eyes, chest(target), "all_body", .8f, 1.3f);
    }

    // =========================
    // Change the Place
    // =========================

    /** What a place can be turned into. The id is the last part of the icon place_&lt;id&gt;. */
    public enum Place {
        SEA("sea", "The sea", "place_sea"), SKY("sky", "The sky", "place_sky"), DESERT("desert", "A desert at noon", "place_heat"), STAGE("stage", "A stage", "place_stage"),
        LIBRARY("library", "A library", "place_library"), CITY("city", "A city", "place_city");

        public final String id, title;
        final String sound;

        Place(String id, String title, String sound) {
            this.id = id;
            this.title = title;
            this.sound = sound;
        }
    }

    /** The land has its other shape everywhere at this tick; the wave is 'radius * t / PLACE_CHANGED' blocks out at tick t. */
    public static final int PLACE_CHANGED = 30;

    /** A wave of stones runs outward, and after it everything within 'radius' blocks is what you say, for 'ticks'. The blocks themselves are not touched. */
    public static void placeChanges(Eyes eyes, Vec3 at, float yaw, Place place, double radius, int ticks, String tag) {
        wave(eyes, at, radius);
        eyes.later(PLACE_CHANGED / 2, () -> {
            FoolSounds.play(eyes, at.add(0, 2, 0), place.sound, 3f, 1f);
            place(eyes, at, yaw, place, radius, ticks, tag);
        });
    }

    private static void wave(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.run("place_changes", PLACE_CHANGED).scale((float) radius, (float) Math.min(6, radius / 5), (float) radius), at.add(0, .1, 0), 0);
        for (int t = 5; t < PLACE_CHANGED; t += 5) {
            double far = radius * t / PLACE_CHANGED;
            eyes.later(t, () -> eyes.ring(DUST_CLOUD, at.add(0, .5, 0), far, (int) Math.min(60, 8 + far * 3), .12));
        }
        FoolSounds.play(eyes, at.add(0, 1, 0), "place_kneaded", 3f, 1f);
    }

    /** Only what stands there afterwards, for somebody who comes later. */
    public static void place(Eyes eyes, Vec3 at, float yaw, Place place, double radius, int ticks, String tag) {
        switch (place) {
            case SEA -> tiles(eyes, SHELF.living("place_sea", ticks, 5), 3, at.add(0, .1, 0), radius, tag);
            case SKY -> tiles(eyes, SHELF.living("place_sky", ticks, 7), 3, at.add(0, -4, 0), radius, tag);
            case DESERT -> {
                eyes.at(SHELF.living("place_sun", ticks, 4).scale(2.4f).fade(14, 20).tag(tag), at.add(ahead(yaw, radius * .35)).add(0, 22, 0), yaw, 60, 0);
                around(eyes, SHELF.living("place_heat", ticks, 4).scale(1.8f), at, radius, 14, tag);
            }
            case STAGE -> {
                Vec3 back = at.add(ahead(yaw, -7));
                eyes.at(SHELF.comes("stage_curtain", 30, ticks).scale(2.2f).fade(4, 20).tag(tag), back, yaw);
                for (int i = 0; i < 9; i++) eyes.at(SHELF.living("stage_boards", ticks, 6).scale(1.5f, 1, 1.5f).fade(6, 20).tag(tag), beside(at, yaw, (i / 3 - 1) * 4.5, (i % 3 - 1) * 4.5), yaw);
            }
            case LIBRARY -> around(eyes, SHELF.still("place_library", 0, ticks).scale(1.4f), at, radius, 26, tag);
            case CITY -> {
                int houses = (int) Math.clamp(radius * 2 * Math.PI / 6.8, 6, 46);
                for (int i = 0; i < houses; i++) {
                    float side = i * 360f / houses;
                    eyes.at(SHELF.still("place_city", i * 7 % 3, ticks).scale(2.1f).delay(i % 5 * 2).fade(10, 20).tag(tag), at.add(ahead(side, radius * .94)), side + 180);
                }
            }
        }
    }

    /** One surface out of pieces 'wide' blocks large, made as large as it takes to need 40 at most. */
    private static void tiles(Eyes eyes, ModelFx fx, float wide, Vec3 at, double radius, String tag) {
        float times = (float) Math.max(1, radius * 2 / 7 / wide);
        double step = wide * times;
        int half = (int) Math.ceil(radius / step);
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                Vec3 there = at.add(x * step, 0, z * step);
                if (there.distanceTo(at) < radius + step * .3) eyes.at(widened(fx, times).fade(10, 20).tag(tag), there, 0);
            }
        }
    }

    /** 'count' things scattered over a circle, each looking at its middle, none in the inner third. */
    private static void around(Eyes eyes, ModelFx fx, Vec3 at, double radius, int count, String tag) {
        for (int i = 0; i < count; i++) {
            float side = i * 137.5f;
            eyes.at(fx.delay(i % 7).fade(10, 20).tag(tag), at.add(ahead(side, radius * (.3 + .66 * Math.sqrt((i + .5) / count)))), side + 180);
        }
    }

    /** The shelf lands at this tick. */
    public static final int SHELF_LANDS = 11;

    /** In the library: somebody struck, cast or spoke, and a bookshelf falls on them. */
    public static void shelfFalls(Eyes eyes, LivingEntity on) {
        eyes.at(SHELF.run("shelf_falls", 34).fade(2, 8), on.position(), on.yBodyRot);
        eyes.later(SHELF_LANDS, () -> {
            eyes.about(DUST_CLOUD, on.position().add(0, .4, 0), 3, .6, 12);
            eyes.burst(SCRAP, chest(on), 12, .06, .22);
        });
        FoolSounds.play(eyes, on.position(), "shelf_falls", 1.6f, 1f);
    }

    /** In the city: pairs of pale eyes in the dark round an enemy, all turned to it. */
    public static void cityLooks(Eyes eyes, LivingEntity at, int ticks, String tag) {
        eyes.worn(SHELF.living("city_looks", ticks, 7).scale(wideSize(at)).fade(8, 10).tag(tag), at, 0);
    }

    /** The minute is over: the land remembers what it was. */
    public static void placeEnds(Eyes eyes, Vec3 at, double radius, String tag) {
        eyes.clear(at, tag);
        wave(eyes, at, radius);
    }
}
