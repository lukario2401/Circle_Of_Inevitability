package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 7: History. The you of yesterday, whoever steps out of a point of light, the gap in history, Fog and Frost, Old Wounds, and whole pieces of the past. Visual only. */
public final class HistoryFx {

    private HistoryFx() {}

    // =========================
    // Borrow from Yesterday
    // =========================

    /** Its strength is yours at this tick. */
    public static final int BORROWED = 16;

    /** The you of yesterday steps up behind you, gray, a hand on your shoulder, for 'ticks'. */
    public static void yesterday(Eyes eyes, LivingEntity who, int ticks, String tag) {
        float size = bodySize(who);
        eyes.worn(SHELF.run("yesterday_comes", BORROWED + 4).scale(size), who, 0);
        eyes.worn(SHELF.living("yesterday", ticks - BORROWED, 8).scale(size).delay(BORROWED).fade(6, 14).tag(tag), who, 0);
        eyes.later(BORROWED, () -> eyes.ring(GRAY_LIGHT, chest(who), .7, 24, .1));
        FoolSounds.play(eyes, chest(who), "yesterday", 1.4f, 1f);
        if (who instanceof ServerPlayer you) FoolHud.sign(you, FoolHud.Sign.YESTERDAY_LEFT, ticks);
    }

    /** At Sequence 0 from tomorrow as well: a you of pale light one step ahead looks back over its shoulder. */
    public static void tomorrow(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("tomorrow", ticks, 8).scale(bodySize(who)).fade(10, 14).tag(tag).key(0, pose().forward(2.6f)).key(12, pose().forward(1.3f), Ease.OUT), who, 0);
        eyes.later(10, () -> eyes.ring(GLEAM, chest(who), .7, 30, .12));
        FoolSounds.play(eyes, chest(who), "tomorrow", 1.4f, 1f);
    }

    /** What was borrowed has to be given back. */
    public static void givenBack(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.back("yesterday_comes", 14).scale(bodySize(who)), who, 0);
        FoolSounds.play(eyes, chest(who), "back_into_the_fog", .9f, 1f);
        if (who instanceof ServerPlayer you) FoolHud.noSign(you, FoolHud.Sign.YESTERDAY_LEFT);
    }

    // =========================
    // Call It Up
    // =========================

    /** Only you, while the list is open: forty points of light in the fog all round you. */
    public static void looksFor(ServerPlayer you, int ticks, String tag) {
        Eyes.only(you).at(SHELF.living("points_all_round", ticks, 7).fade(8, 8).tag(tag), you.position(), you.yBodyRot);
    }

    /** They stand there at this tick: spawn them then. */
    public static final int CALLED = 20;

    /** A point of light opens like a door, and somebody gray steps out. 'strong' for a boss, an angel, somebody stronger than you. */
    public static void calledUp(Eyes eyes, Vec3 at, float yaw, float size, boolean strong) {
        eyes.at(SHELF.run("steps_out", CALLED + 13).scale(size * (strong ? 1.25f : 1)).fade(2, 4), at, yaw);
        eyes.about(HAZE, at.add(0, size, 0), 2 * size, 1.6 * size, strong ? 16 : 8);
        if (strong) FoolSounds.play(eyes, at.add(0, size, 0), "called_strong", 2f, 1f);
        else FoolSounds.play(eyes, at.add(0, size, 0), "called_up", 1.3f, 1f);
    }

    /** A thing you once held comes into your hand: only the point of light, and it goes out. */
    public static void thingCalled(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.living("point_of_light", CALLED, 3).fade(3, 2).key(0, pose().forward(1.6f).up(.8f)).key(CALLED, pose().forward(.6f).right(.35f).up(0f), Ease.IN), who, who.getBbHeight() * .6);
        eyes.later(CALLED, () -> {
            eyes.held(SHELF.run("light_goes_out", 12).key(0, pose().forward(.6f).right(.35f)), who, who.getBbHeight() * .6);
            eyes.burst(GRAY_LIGHT, hand(who, eyes), 8, .03, .1);
        });
        FoolSounds.play(eyes, chest(who), "called_up", 1f, 1.25f);
    }

    /** What one knows them by: a veil of gray that runs up them, a point of light at the breast. */
    public static void grayMark(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.worn(SHELF.living("gray_mark", ticks, 5).scale(bodySize(one)).fade(6, 10).tag(tag), one, 0);
    }

    /** They are gone at this tick: remove them then. */
    public static final int GONE = 4;

    /** Their time is over: they come apart into fog from the feet up and are a point of light again, that goes out. */
    public static void goesBack(Eyes eyes, LivingEntity one) {
        Vec3 at = one.position();
        float size = bodySize(one);
        eyes.at(SHELF.run("goes_back", 26).scale(size), at, one.yBodyRot);
        eyes.later(24, () -> eyes.at(SHELF.run("light_goes_out", 14).scale(size), at.add(0, 1.9 * size, 0), one.yBodyRot));
        FoolSounds.play(eyes, chest(one), "back_into_the_fog", 1f, 1f);
    }

    // =========================
    // Hide in the Fog
    // =========================

    /** How deep one can hide. The id is the last part of the icon fog_&lt;id&gt;. */
    public enum Depth {
        LAST_WEEK("last_week", "Last week"), OLDEST_HOUSE("oldest_house", "When the oldest house here was new"), BEFORE_PEOPLE("before_people", "Before there were people");

        public final String id, title;

        Depth(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** You are in there at this tick: hide the body then. */
    public static final int INTO_THE_FOG = 12;

    /** A gap in history opens before you, and you step into it. */
    public static void intoTheFog(Eyes eyes, LivingEntity who, Depth depth, int ticks, String tag) {
        Vec3 before = who.position().add(ahead(who.yBodyRot, .6));
        eyes.at(SHELF.opens("fog_opens", 7, INTO_THE_FOG + 12).scale(bodySize(who)), before, who.yBodyRot + 180);
        eyes.at(SHELF.still("way_in_fog", depth.ordinal(), INTO_THE_FOG + 14).fade(4, 8), before.add(ahead(who.yBodyRot, .3)), who.yBodyRot);
        eyes.later(INTO_THE_FOG, () -> eyes.about(HAZE, chest(who), 1, 1.8, 12));
        FoolSounds.play(eyes, chest(who), "into_the_fog", 1.2f, 1f);
        if (who instanceof ServerPlayer you) {
            FoolHud.sign(you, FoolHud.Sign.IN_THE_FOG, ticks);
            FoolHud.veil(you, FoolHud.Veil.PAST, ticks);
            Eyes.only(you).at(SHELF.living("hidden_here", ticks, 5).fade(8, 4).tag(tag), who.position(), who.yBodyRot);
        }
    }

    /** Exactly where somebody went in there is a hair of gray light, for whoever knows. */
    public static void hiddenHere(ServerPlayer knows, Vec3 at, int ticks, String tag) {
        Eyes.only(knows).at(SHELF.living("hidden_here", ticks, 5).fade(8, 8).tag(tag), at, 0);
    }

    /** You stand there again at this tick. */
    public static final int OUT_OF_THE_FOG = 6;

    public static void outOfTheFog(Eyes eyes, LivingEntity who, String tag) {
        Vec3 at = who.position();
        eyes.clear(at, tag);
        eyes.at(SHELF.opens("fog_opens", 6, 18).scale(bodySize(who)), at.add(ahead(who.yBodyRot, -.3)), who.yBodyRot);
        eyes.about(HAZE, chest(who), 1.2, 1.8, 12);
        FoolSounds.play(eyes, chest(who), "out_of_the_fog", 1.2f, 1f);
        if (who instanceof ServerPlayer you) {
            FoolHud.noSign(you, FoolHud.Sign.IN_THE_FOG);
            FoolHud.noVeil(you, FoolHud.Veil.PAST);
        }
    }

    /** The fog is shut over them at this tick. */
    public static final int LEFT_IN_THERE = 16;

    /** At Sequence 0 you leave an enemy in there: a hand reaches out of the fog and is gone. */
    public static void leftInTheFog(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("left_in_fog", 24).scale(bodySize(target)).fade(1, 4), target.position(), target.yBodyRot);
        eyes.about(HAZE.size(.6f).endSize(1.4f), chest(target), 2, 2, 16);
        FoolSounds.play(eyes, chest(target), "left_in_the_fog", 1.6f, 1f);
    }

    // =========================
    // Fog and Frost
    // =========================

    /** The fog has reached its edge at this tick. */
    public static final int FOG_THERE = 26;

    /** Gray fog pours out of your hands and coat, 'radius' blocks to every side, and stays for 'ticks'. */
    public static void fogAndFrost(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(SHELF.run("fog_pours", FOG_THERE + 6).scale((float) radius / 5.2f, 1.4f, (float) radius / 5.2f).fade(1, 10).tag(tag), at, 0);
        eyes.at(widened(SHELF.still("fog_ground", 0, ticks).spin(.25f).fade(FOG_THERE, 30).tag(tag), (float) radius / 2), at.add(0, .1, 0), 0);
        for (int i = 0; i < 14; i++) {
            float side = i * 137.5f;
            double far = Math.sqrt((i + .3) / 14) * .9;
            eyes.at(SHELF.living("fog", ticks, 9).scale((float) Math.clamp(radius / 9, 1, 2.6)).delay((int) (FOG_THERE * far)).fade(12, 30).spin(i % 2 == 0 ? .2f : -.15f).tag(tag), at.add(ahead(side, radius * far)), side);
        }
        int pieces = (int) Math.clamp(radius * 2 * Math.PI / 5.4, 6, 30);
        for (int i = 0; i < pieces; i++) {
            float side = i * 360f / pieces;
            eyes.at(SHELF.living("fog_wall", ticks, 8).scale(1.3f).delay(FOG_THERE - 4 + i % 3 * 2).fade(12, 30).tag(tag), at.add(ahead(side, radius * .96)), side);
        }
        for (int i = 0; i < 10; i++) {
            float side = i * 137.5f + 60;
            eyes.at(SHELF.comes("fog_frost", 30, ticks).scale(1.8f).delay(8 + i * 3).fade(1, 20).tag(tag), at.add(ahead(side, radius * .85 * Math.sqrt((i + .6) / 10))).add(0, .03, 0), side);
        }
        FoolSounds.play(eyes, at.add(0, 1, 0), "fog", 3f, 1f);
    }

    /** Everybody else who stands in it: rime on shoulders, brow and hands, and they do not see farther than 3 blocks. Again after 'ticks'. */
    public static void cold(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.worn(SHELF.living("cold", ticks, 6).scale(bodySize(one)).fade(6, 8).tag(tag), one, 0);
        eyes.about(FROST, chest(one), 1, 1.6, 3);
        FoolSounds.play(eyes, chest(one), "cold", .7f, 1f);
        if (one instanceof ServerPlayer player) FoolHud.veil(player, FoolHud.Veil.FOG_THICK, ticks);
    }

    /** For yourself, and whoever sees through it: only a thin fog at the edges. */
    public static void thinFog(ServerPlayer you, int ticks) {
        FoolHud.veil(you, FoolHud.Veil.FOG, ticks);
    }

    /** From Sequence 2 on people walk through it whom you have fought: one of them, 'blocks' along 'yaw'. Whoever sees one closes an eye. */
    public static void grayPerson(Eyes eyes, Vec3 from, float yaw, double blocks, int ticks) {
        eyes.at(SHELF.turning("gray_people", ticks, 3).fade(14, 18).key(ticks, pose().forward((float) blocks)), from, yaw);
    }

    /** From Sequence 1 on whoever teleports out of it comes out in it. */
    public static void comesOutInIt(Eyes eyes, LivingEntity one) {
        eyes.at(SHELF.living("fog", 20, 3).scale(.8f).fade(3, 12), one.position(), 0);
        FoolSounds.play(eyes, chest(one), "out_of_the_fog", .8f, .8f);
    }

    /** A single bank of the gray fog. */
    public static void bank(Eyes eyes, Vec3 at, float size, int ticks, String tag) {
        eyes.at(SHELF.living("fog", ticks, 9).scale(size).fade(12, 20).tag(tag), at, eyes.level().getRandom().nextInt(360));
    }

    // =========================
    // Old Wounds
    // =========================

    /** You see every wound somebody ever had, as gray lines. */
    public static void woundsSeen(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.worn(SHELF.living("wounds_seen", ticks, 4).scale(personSize(one)).fade(4, 4).tag(tag), one, 0);
    }

    /** They are open at this tick. */
    public static final int WOUNDS_OPEN = 14;

    /** The gray lines glimmer, and then they tear, all at once. */
    public static void oldWounds(Eyes eyes, LivingEntity target) {
        woundsSeen(eyes, target, WOUNDS_OPEN + 1, "old_wounds");
        eyes.worn(SHELF.run("wounds_open", 17).scale(personSize(target)).delay(WOUNDS_OPEN - 4), target, 0);
        eyes.later(WOUNDS_OPEN, () -> eyes.burst(BLOOD, chest(target), 26, .06, .3));
        FoolSounds.play(eyes, chest(target), "wounds", 1.5f, 1f);
    }

    // =========================
    // A Scene from the Past
    // =========================

    /** Which piece of the past. The id is the last part of the icon scene_&lt;id&gt;. */
    public enum Scene {
        CONSULS("consuls", "The Hall of Consuls", "hall"), BATTLEFIELD("battlefield", "A battlefield of the Fourth Epoch", "battlefield"), SEA("sea", "Before the land rose", "place_sea"),
        SILVER("silver", "The City of Silver", "silver_city"), HARBOUR("harbour", "The harbour when the weather changed", "weather"), OWN("own", "Your own", "scene");

        public final String id, title;
        final String sound;

        Scene(String id, String title, String sound) {
            this.id = id;
            this.title = title;
            this.sound = sound;
        }
    }

    /** The ring of the other time has reached the edge at this tick, and the scene stands. */
    public static final int SCENE = 34;

    /** A ring of gray light runs outward, 'radius' blocks, and in it the ground turns to another time, for 'ticks'. The water, the dark and the dead that strike are yours. */
    public static void scene(Eyes eyes, Vec3 at, float yaw, Scene scene, double radius, int ticks, String tag) {
        eyes.at(SHELF.run("scene_opens", SCENE + 8).scale((float) radius, 3, (float) radius).fade(2, 8), at.add(0, .05, 0), yaw);
        FoolSounds.play(eyes, at.add(0, 1, 0), "scene", 3f, 1f);
        eyes.later(SCENE / 2, () -> {
            stands(eyes, at, yaw, scene, radius, ticks, tag);
            if (scene != Scene.OWN) FoolSounds.play(eyes, at.add(0, 2, 0), scene.sound, 2.6f, 1f);
        });
    }

    /** Only what stands there, for somebody who comes later. */
    public static void stands(Eyes eyes, Vec3 at, float yaw, Scene scene, double radius, int ticks, String tag) {
        RandomSource random = RandomSource.create(at.hashCode());
        switch (scene) {
            case CONSULS -> {
                eyes.at(SHELF.still("hall_table", 0, ticks).scale(1.8f).fade(12, 20).tag(tag), at.add(ahead(yaw, 2)), yaw);
                for (int i = 0; i < 7; i++) {
                    float side = yaw + (i - 3) * 26;
                    eyes.at(SHELF.living("hall_seat", ticks, 10).scale(1.3f).delay(i).fade(12, 20).tag(tag), at.add(ahead(side, radius * .6)), side + 180);
                }
                ring(eyes, SHELF.living("hall_column", ticks, 9).scale(1.6f), at, radius * .9, 14, tag);
            }
            case BATTLEFIELD -> {
                scattered(eyes, SHELF.living("war_dead", ticks, 5), at, radius, 9, 0, tag, random);
                scattered(eyes, SHELF.living("war_banner", ticks, 9), at, radius, 6, 40, tag, random);
                scattered(eyes, SHELF.still("war_wheel", 0, ticks), at, radius, 4, 95, tag, random);
            }
            case SEA -> {
                scattered(eyes, SHELF.living("sea_weed", ticks, 8), at, radius, 16, 0, tag, random);
                for (int i = 0; i < 3; i++) {
                    float side = yaw + i * 120;
                    Vec3 from = at.add(ahead(side, -radius * .8)).add(ahead(side + 90, (i - 1) * 4)).add(0, 4 + i, 0);
                    eyes.at(SHELF.living("old_sea", ticks, 6).scale(1.5f).delay(i * 10).fade(16, 20).tag(tag).key(ticks, pose().forward((float) radius * 1.6f)), from, side);
                }
            }
            case SILVER -> {
                for (int i = 0; i < 11; i++) {
                    float side = i * 360f / 11 + 8;
                    eyes.at(SHELF.still("silver_tower", i % 2, ticks).scale(1.5f).delay(i % 4 * 2).fade(12, 20).tag(tag), at.add(ahead(side, radius * (i % 2 == 0 ? .88 : .6))), side + 180);
                }
            }
            case HARBOUR -> {
                for (int i = 0; i < 6; i++) eyes.at(SHELF.still("harbour", 0, ticks).scale(1.2f).delay(i).fade(12, 20).tag(tag), at.add(ahead(yaw, (i - 2.5) * 3.5)), yaw);
                for (int i = 0; i < 4; i++) eyes.at(SHELF.still("harbour", 1, ticks).scale(1.2f).delay(i * 3).fade(12, 20).tag(tag), beside(at, yaw, (i - 1.5) * 7, (i % 2 * 2 - 1) * 7), yaw + 30 * i);
            }
            case OWN -> {
                // your own has its own blocks: only the ring and the small picture over your hand
            }
        }
    }

    private static void ring(Eyes eyes, ModelFx fx, Vec3 at, double radius, int count, String tag) {
        for (int i = 0; i < count; i++) {
            float side = i * 360f / count;
            eyes.at(fx.delay(i % 5).fade(12, 20).tag(tag), at.add(ahead(side, radius)), side + 180);
        }
    }

    private static void scattered(Eyes eyes, ModelFx fx, Vec3 at, double radius, int count, float turned, String tag, RandomSource random) {
        for (int i = 0; i < count; i++) eyes.at(fx.delay(i % 6).fade(12, 20).tag(tag), at.add(ahead(turned + i * 137.5f, radius * (.2 + .7 * Math.sqrt((i + .5) / count)))), random.nextInt(360));
    }

    /** In the Hall of Consuls: an ability has gone wrong and turns round. */
    public static void distorted(Eyes eyes, LivingEntity caster) {
        eyes.on(SHELF.living("distorted", 16, 2).scale(1.8f).fade(1, 5), caster, new Vec3(0, caster.getBbHeight() * .65, 0), caster.yHeadRot);
        FoolSounds.play(eyes, chest(caster), "hall", .8f, 1.3f);
    }

    /** What lives in the dark has them at this tick. */
    public static final int DARK_FINDS = 12;

    /** In the City of Silver: whoever stands in the dark for 3 seconds is found. */
    public static void darkFinds(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("dark_finds", 20).scale(bodySize(target)).fade(3, 3), target, 0);
        eyes.later(DARK_FINDS, () -> eyes.burst(BLOOD, chest(target), 14, .06, .25));
        FoolSounds.play(eyes, chest(target), "dark_finds", 1.5f, 1f);
    }

    /** It strikes at this tick. */
    public static final int WEATHER_STRIKES = 9;

    /** In the harbour: whoever is under the open sky is struck by something nobody has ever seen. */
    public static void weather(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("weather", 16).fade(1, 4), target.position(), eyes.level().getRandom().nextInt(360));
        eyes.later(WEATHER_STRIKES, () -> eyes.ring(DUST_CLOUD, target.position().add(0, .3, 0), 1.6, 20, .2));
        FoolSounds.play(eyes, chest(target), "weather", 1.3f, 1.15f);
    }

    /** It is kept at this tick. */
    public static final int KEPT = 40;

    /** You record a place of your own: a ring closes over it into a small picture in a drop of gray light over your hand. */
    public static void sceneKept(Eyes eyes, LivingEntity who, double radius) {
        eyes.at(SHELF.back("scene_opens", 30).scale((float) radius, 3, (float) radius), who.position().add(0, .05, 0), 0);
        eyes.held(SHELF.living("scene_kept", KEPT, 4).scale(.6f).delay(20).fade(8, 10).key(0, pose().forward(.8f)), who, who.getBbHeight() * .65);
        FoolSounds.play(eyes, chest(who), "scene_kept", 1.4f, 1f);
    }

    /** The forty seconds are over. */
    public static void sceneEnds(Eyes eyes, Vec3 at, double radius, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("scene_opens", 26).scale((float) radius, 3, (float) radius).fade(1, 4), at.add(0, .05, 0), 0);
        eyes.about(HAZE.size(.7f).endSize(1.8f), at.add(0, 1, 0), radius, 2, 30);
        FoolSounds.play(eyes, at.add(0, 1, 0), "scene_ends", 2.6f, 1f);
    }

    /** The sound of History, as a thing: a small music box that turns the wrong way round. */
    public static void musicBox(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.turning("music_box", ticks, 4).fade(4, 6).tag(tag), at, yaw);
        FoolSounds.play(eyes, at, "a_history", .8f, 1f);
    }
}
