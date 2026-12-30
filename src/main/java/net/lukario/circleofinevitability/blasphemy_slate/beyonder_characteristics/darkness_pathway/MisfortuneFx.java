package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 6: Misfortune. The black star, Let It Happen, Ill-Fated Ground, Black Charge, Your Misfortune Is Me, the five disasters of a Nation's Misfortune and the
 * four Catastrophes. Visual only.
 */
public final class MisfortuneFx {

    private MisfortuneFx() {}

    // =========================
    // Curse of Misfortune, Let It Happen
    // =========================

    /** A small crooked black star unfolds over somebody's head and stays for 'ticks'. From Sequence 2 only for Eyes.only(you). */
    public static void star(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.clear(target, tag);
        eyes.over(SHELF.run("star_comes", 14).scale(wideSize(target)).fade(1, 2), target, .35, null);
        eyes.over(SHELF.living("black_star", ticks, 8).scale(wideSize(target)).spin(1.4f).delay(12).tag(tag).fade(2, 6), target, .35, null);
        eyes.burst(CRACK, top(target).add(0, .8, 0), 8, .03, .1);
        DarknessSounds.play(eyes, top(target), "curse", 1f, 1f);
    }

    /** From Sequence 3 it is catching: a small one jumps over to somebody near. */
    public static void starCatches(Eyes eyes, LivingEntity from, LivingEntity to) {
        eyes.over(SHELF.run("star_catching", 14).scale(wideSize(from)), from, .4, to);
        eyes.homing(SHELF.living("black_star", 13, 3).scale(.45f).spin(12), top(from).add(0, .7, 0), to, to.getBbHeight() + .3, 10);
        DarknessSounds.play(eyes, top(to), "curse", .6f, 1.4f);
    }

    /** It strikes their head at this tick. */
    public static final int STAR_STRIKES = 11;

    /** You close your hand, and it happens: the black star falls on their head. */
    public static void happens(Eyes eyes, LivingEntity who, LivingEntity target, String starTag) {
        closesHand(eyes, who);
        starFalls(eyes, target, starTag);
    }

    /** Your hand alone, once for all of them at Sequence 0. */
    public static void closesHand(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.run("hand_closes", 16).scale(.6f).key(0, pose().forward(.8f).right(.35f)), who, who.getBbHeight() * .62);
        DarknessSounds.play(eyes, hand(who, eyes), "hand_closes", .9f, 1f);
    }

    public static void starFalls(Eyes eyes, LivingEntity target, String starTag) {
        eyes.clear(target, starTag);
        eyes.on(SHELF.run("star_falls", 20).scale(wideSize(target)), target, new Vec3(0, target.getBbHeight(), 0), target.yBodyRot);
        eyes.later(STAR_STRIKES, () -> {
            eyes.burst(BAD_LUCK, top(target), 14, .06, .24);
            eyes.burst(CRACK, top(target), 8, .04, .14);
            DarknessSounds.play(eyes, top(target), "star_falls", 1.2f, 1f);
        });
    }

    /** A mishap for somebody: small black strokes jump up over them, their thread of luck snaps. */
    public static void mishap(Eyes eyes, LivingEntity target) {
        eyes.over(SHELF.of("mishap").lifetime(16).fade(0, 4).scale(wideSize(target)).loops(4), target, .15, null);
        eyes.over(SHELF.run("thread_snaps", 12).scale(wideSize(target)), target, .5, null);
        eyes.burst(BAD_LUCK, top(target), 6, .04, .16);
        DarknessSounds.play(eyes, top(target), "goes_wrong", .9f, 1f);
    }

    // =========================
    // Ill-Fated Ground
    // =========================

    /** Everything goes wrong within 'radius' of a spot for 'ticks': a dull stain, a crooked star that leans over its middle. */
    public static void illGround(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        illGroundStands(eyes, at, radius, ticks, tag);
        eyes.ring(BAD_LUCK, at.add(0, .3, 0), 2, 30, radius / 28);
        DarknessSounds.play(eyes, at, "ill_ground", 1.6f, 1f);
    }

    /** Without its sound: when it follows somebody. */
    public static void illGroundStands(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.clear(at, tag);
        float size = (float) radius / 4;
        eyes.at(SHELF.still("ill_ground", 0, ticks).scale(size, 1, size).tag(tag).fade(12, 16), at.add(0, .03, 0), 0);
        eyes.at(SHELF.living("ill_star", ticks, 10).scale((float) Math.sqrt(size)).tag(tag).fade(10, 12), at, 0);
    }

    /** What goes wrong over it: the frame of goes_wrong. */
    public enum Wrong {
        ARROW_BENDS, POTION_RUNS_OUT, PEARL_CRACKS, RUNG_BREAKS
    }

    public static void goesWrong(Eyes eyes, Vec3 what, Vec3 way, Wrong wrong) {
        eyes.at(SHELF.still("goes_wrong", wrong.ordinal(), 20).fade(1, 8).during(0, 20, pose().up(.4f)), what, Spells.yawOf(way));
        eyes.burst(BAD_LUCK, what, 5, .03, .12);
        DarknessSounds.play(eyes, what, "goes_wrong", .8f, 1.1f);
    }

    // =========================
    // Black Charge
    // =========================

    /** You ride from this tick on. */
    public static final int CHARGES = 10;
    /** Blocks a tick. */
    public static final double CHARGE_SPEED = 3.2;

    public static int chargeTicks(double blocks) {
        return Math.max(1, (int) Math.ceil(blocks / CHARGE_SPEED));
    }

    /** For half a second the ground trembles... */
    public static void trembles(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.turning("trembles", CHARGES + 4, 2).scale(1.6f), who.position(), 0);
        eyes.worn(SHELF.living("knight", CHARGES + 2, 5).fade(8, 2), who, 0);
        DarknessSounds.play(eyes, who.position(), "charge_rumble", 1.8f, 1f);
    }

    /** ...then a Knight rides from here to there on a horse of darkness. Hide the body, move it chargeTicks later. */
    public static void charge(Eyes eyes, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        int ticks = chargeTicks(far);
        eyes.facing(SHELF.turning("knight", ticks + 4, 1).fade(0, 4).key(ticks, pose().forward((float) far)), from, way);
        for (int i = 0; i < far; i += 4) {
            Vec3 at = from.add(way.normalize().scale(i));
            eyes.later(chargeTicks(i), () -> {
                eyes.facing(SHELF.run("charge_trail", 26), at, way);
                eyes.facing(SHELF.still("hoof_marks", 0, 60).fade(0, 30), at.add(0, .02, 0), way);
                eyes.about(GLOOM.size(.5f), at.add(0, 1, 0), 2, 1.6, 4);
            });
        }
        DarknessSounds.play(eyes, from.add(way.scale(.5)), "charge", 2.4f, 1f);
    }

    /** Somebody in the lane is ridden down. */
    public static void riddenDown(Eyes eyes, LivingEntity target, Vec3 way) {
        eyes.at(SHELF.run("ridden_down", 13).scale(bodySize(target)), target.position(), Spells.yawOf(way));
        eyes.burst(DUST_CLOUD, target.position().add(0, .3, 0), 10, .06, .22);
        DarknessSounds.play(eyes, target.position(), "ridden_down", 1.2f, 1f);
    }

    // =========================
    // Your Misfortune Is Me
    // =========================

    /** You are gone, and you are their bad luck in person: hide the body at ARE_GONE. */
    public static void becomesMisfortune(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("dark_mist_comes", 16), who, 0);
        eyes.later(ARE_GONE, () -> {
            eyes.burst(BAD_LUCK.size(.18f), chest(who), 40, .1, .4);
            eyes.burst(GLOOM, chest(who), 16, .05, .2);
        });
        DarknessSounds.play(eyes, chest(who), "becomes_misfortune", 1.4f, 1f);
    }

    public static final int ARE_GONE = 12;

    /** The blow lands at this tick. */
    public static final int STEPS_OUT_HITS = 10;

    /** Beside somebody who has a mishap the dark tears open: half of a black knight leans out of it and strikes. */
    public static void stepsOut(Eyes eyes, LivingEntity target) {
        float yaw = target.yBodyRot + (eyes.level().getRandom().nextBoolean() ? 90 : -90);
        Vec3 spot = target.position().add(ahead(yaw, 1.9 * wideSize(target)));
        eyes.at(SHELF.run("steps_out", 20).scale((float) Math.sqrt(bodySize(target))), spot, yaw + 180);
        eyes.later(STEPS_OUT_HITS, () -> {
            NightFx.crescentHits(eyes, target, ahead(yaw + 180, 1));
            eyes.burst(BAD_LUCK, chest(target), 8, .05, .2);
        });
        DarknessSounds.play(eyes, spot, "steps_out", 1.2f, 1f);
    }

    // =========================
    // A Nation's Misfortune
    // =========================

    /** What a place has. The id is its icon. */
    public enum Disaster {
        FLOOD("flood", "The Flood"), QUAKE("quake", "The Quake"), DROUGHT("drought", "The Drought"), LONG_WINTER("long_winter", "The long winter"), STORM("storm", "The Storm");

        public final String id, title;

        Disaster(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** Everything within 'radius' begins to decline: a lid of grey cloud slides over the sky and stays for 'ticks'. */
    public static void nation(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        float size = (float) radius / 5;
        eyes.at(SHELF.living("grey_sky", ticks, 40).scale(size, 2, size).tag(tag).fade(60, 60), at.add(0, 60, 0), 0);
        eyes.at(widened(SHELF.run("ill_ground", 60), (float) Math.min(16, radius / 6)).fade(6, 40), at.add(0, .04, 0), 0);
        eyes.ring(DUST_CLOUD.size(.8f), at.add(0, .6, 0), 2, 60, 1.1);
        DarknessSounds.playFor(eyes, "nation", 1f, 1f);
    }

    public static void nationEnds(Eyes eyes, Vec3 at, String tag) {
        eyes.clear(at, tag);
    }

    /** Dead grass where something grew. */
    public static void withered(Eyes eyes, Vec3 ground, int ticks, String tag) {
        eyes.at(SHELF.still("withered", 0, ticks).tag(tag).fade(10, 20), ground, eyes.level().getRandom().nextInt(360));
        eyes.about(DUST_CLOUD.size(.2f), ground.add(0, .4, 0), .8, .5, 2);
    }

    /** Blocks a tick, of both floods. */
    public static final double FLOOD_SPEED = .45;

    /** The Flood of a grey nation: a brown wave two blocks high and 'wide' blocks wide runs 'far' blocks along 'yaw'. */
    public static void flood(Eyes eyes, Vec3 from, float yaw, double wide, double far) {
        flows(eyes, "flood", from, yaw, wide, far, 6, 1);
        DarknessSounds.play(eyes, from, "flood", 2.4f, 1f);
    }

    private static void flows(Eyes eyes, String model, Vec3 from, float yaw, double wide, double far, float width, float size) {
        int ticks = Math.max(1, (int) Math.ceil(far / FLOOD_SPEED)), pieces = Math.clamp(Math.round(wide / (width * size)), 1, 12);
        float stretch = (float) (wide / pieces / width);
        for (int i = 0; i < pieces; i++) {
            double right = (i - (pieces - 1) / 2.0) * wide / pieces;
            eyes.at(SHELF.turning(model, ticks + 14, 4).scale(stretch * 1.05f, size, size).fade(8, 12).key(ticks, pose().forward((float) far)), beside(from, yaw, -.4 * (i % 2), right), yaw);
        }
    }

    /** The ground is open at this tick. */
    public static final int QUAKE_OPEN = 9;

    /** The Quake: the ground breaks open in a long crack, 'long' blocks. */
    public static void quake(Eyes eyes, Vec3 at, float yaw, double length) {
        int pieces = Math.clamp(Math.round(length / 5), 1, 12);
        for (int i = 0; i < pieces; i++) {
            Vec3 spot = beside(at, yaw, (i - (pieces - 1) / 2.0) * 5, (i % 2 == 0 ? .5 : -.5));
            eyes.at(SHELF.of("quake").delay(i).lifetime(70).fade(1, 20).key(0, pose().frame(0)).key(QUAKE_OPEN, pose().frame(3), Ease.OUT).key(40, pose().frame(4)).key(70, pose().frame(6)), spot, yaw + (i % 2 == 0 ? 8 : -8));
            eyes.later(QUAKE_OPEN, () -> eyes.burst(ROCK.size(.2f), spot.add(0, .3, 0), 10, .1, .34));
        }
        eyes.at(SHELF.turning("trembles", 30, 2).scale((float) Math.min(5, length / 5)), at, 0);
        DarknessSounds.play(eyes, at, "quake", 2.4f, 1f);
    }

    /** The Drought: ground that has torn into plates, air that shimmers over it. */
    public static void drought(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.living("drought", ticks, 8), (float) radius / 3).tag(tag).fade(30, 30), at, 0);
        DarknessSounds.play(eyes, at, "drought", 1.4f, 1f);
    }

    /** The long winter: snow in long rags on the wind. Again every 20 ticks or so round whoever is in it. */
    public static void winterWind(Eyes eyes, Vec3 at, float yaw) {
        for (int i = 0; i < 3; i++) {
            Vec3 spot = beside(at, yaw, -6, (i - 1) * 5).add(0, eyes.level().getRandom().nextDouble() * 2, 0);
            eyes.at(SHELF.living("snow_wind", 26, 3).delay(i * 3).scale(1.6f).fade(6, 8).key(26, pose().forward(12)), spot, yaw);
        }
        eyes.about(SNOW, at.add(0, 2, 0), 14, 4, 24);
    }

    /** ...and whoever stands still freezes. */
    public static void freezes(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.comes("winter", 20, ticks).scale(bodySize(target)).tag(tag), target, 0);
        eyes.about(SNOW, chest(target), 1.2, 1.6, 10);
        DarknessSounds.play(eyes, chest(target), "winter", .9f, 1f);
    }

    /** The Storm: a heavy black cloud over a spot. */
    public static void stormCloud(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(SHELF.living("storm_cloud", ticks, 7).loopFrom(0, 0, 2).scale((float) Math.max(1.5, radius / 6)).tag(tag).fade(20, 20), at.add(0, BOLT_HIGH + 4, 0), 0);
        DarknessSounds.play(eyes, at, "storm", 2.4f, 1f);
    }

    private static final int BOLT_HIGH = 16;

    /** Crimson lightning out of the sky, on whoever has the most Misfortune. It strikes at once. */
    public static void bolt(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.turning("storm_bolt", 9, 2).fade(0, 5), at, eyes.level().getRandom().nextInt(360));
        eyes.at(SHELF.still("storm_cloud", 3, 10).scale(1.4f).fade(1, 6), at.add(0, BOLT_HIGH + 1, 0), 0);
        eyes.burst(SPARK.size(.14f), at.add(0, .3, 0), 26, .12, .5);
        eyes.ring(EMBER, at.add(0, .1, 0), .6, 16, .12);
        DarknessSounds.play(eyes, at, "bolt", 2.4f, 1f);
    }

    // =========================
    // Catastrophe
    // =========================

    /** What comes when all of it is added up. The id is its icon. */
    public enum Catastrophe {
        THE_STORM("the_storm", "The Storm", 1), THE_QUAKE("the_quake", "The Quake", 75), THE_FLOOD("the_flood", "The Flood", 150), THE_FALLING_MOON("the_falling_moon", "The Falling Moon", 250);

        public final String id, title;
        /** From so much Misfortune on. */
        public final int from;

        Catastrophe(String id, String title, int from) {
            this.id = id;
            this.title = title;
            this.from = from;
        }

        /** The worst one that so much is enough for; null for nothing at all. */
        public static Catastrophe of(double misfortune) {
            Catastrophe found = null;
            for (Catastrophe one : values()) if (misfortune >= one.from) found = one;
            return found;
        }
    }

    /** It has been added up at this tick: let it come then. */
    public static final int ADDED_UP = 40;

    /** All their Misfortune is taken from them, runs together over you and adds up to one huge crooked star. */
    public static void addsUp(Eyes eyes, LivingEntity who, Collection<? extends Entity> from) {
        Vec3 over = who.position().add(0, who.getBbHeight() + 4.5, 0);
        eyes.at(SHELF.run("catastrophe", ADDED_UP + 16).fade(2, 12), over.subtract(0, 4, 0), who.getYRot() + 180);
        for (Entity one : from.stream().limit(40).toList()) {
            Vec3 at = top(one).add(0, .6, 0), way = over.subtract(at);
            eyes.at(SHELF.living("black_star", 26, 4).scale(.8f).spin(10).fade(1, 4).key(8, pose().up(1f)).key(26, pose().forward((float) way.horizontalDistance()).up((float) way.y), Ease.IN), at, Spells.yawOf(way));
        }
        DarknessSounds.playFor(eyes, "catastrophe", 1f, 1f);
    }

    /** It is shut at this tick, and they are buried. */
    public static final int MAW_SHUTS = 14;

    /** The Quake: a round mouth of stone teeth opens under somebody and shuts, and they are buried up to the neck for 'ticks'. */
    public static void maw(Eyes eyes, LivingEntity target, int ticks, String tag) {
        float size = Math.max(1, wideSize(target) * .7f);
        eyes.at(SHELF.run("ground_maw", 22).scale(size), target.position(), eyes.level().getRandom().nextInt(360));
        eyes.on(SHELF.comes("buried", 6, ticks).delay(MAW_SHUTS).scale(bodySize(target)).tag(tag).fade(1, 6), target, Vec3.ZERO, target.yBodyRot);
        eyes.later(MAW_SHUTS, () -> eyes.burst(ROCK.size(.22f), target.position().add(0, .4, 0), 26, .1, .4));
        DarknessSounds.play(eyes, target.position(), "maw", 2f, 1f);
    }

    /** The Flood: black water ten blocks high rolls 'far' blocks along 'yaw', 'wide' blocks wide. */
    public static void blackFlood(Eyes eyes, Vec3 from, float yaw, double wide, double far) {
        flows(eyes, "black_flood", from, yaw, wide, far, 8, 1);
        DarknessSounds.play(eyes, from.add(ahead(yaw, far / 2)), "black_flood", 4f, 1f);
    }

    /** So many blocks both floods have come after some ticks. */
    public static double floodAt(int ticks) {
        return ticks * FLOOD_SPEED;
    }

    /** The moon strikes the ground at this tick. */
    public static final int MOON_STRIKES = 70;

    /** The Falling Moon: the crimson moon itself comes down out of the sky behind 'at', toward whoever stands at 'seenFrom', and strikes 'radius' blocks wide. */
    public static void fallingMoon(Eyes eyes, Vec3 at, Vec3 seenFrom, double radius) {
        float size = (float) Math.clamp(radius / 14, .8, 2.4);
        eyes.at(SHELF.living("falling_moon", MOON_STRIKES + 4, 4).scale(size).fade(16, 3).during(0, 0, pose().up(48f).forward(64f)).during(0, MOON_STRIKES, pose().up(-2f).forward(0f), Ease.IN), at, yaw(seenFrom, at));
        eyes.at(SHELF.still("ring_reach", 0, MOON_STRIKES).scale((float) radius, 1, (float) radius).fade(10, 2), at.add(0, .06, 0), 0);
        eyes.later(MOON_STRIKES, () -> moonStrikes(eyes, at, radius));
        DarknessSounds.playFor(eyes, "moon_falls", 1f, 1f);
    }

    /** Only the blow. */
    public static void moonStrikes(Eyes eyes, Vec3 at, double radius) {
        eyes.at(widened(SHELF.run("moon_impact", 34), (float) radius / 5).fade(0, 14), at, 0);
        eyes.at(widened(SHELF.run("domain_surge", 26), (float) radius * 1.6f), at, 0);
        eyes.burst(EMBER.size(.3f).lifetime(40, 20), at.add(0, 2, 0), 90, .3, 1.6);
        eyes.burst(ROCK.size(.4f).lifetime(40, 20), at.add(0, 1, 0), 60, .3, 1.1);
        eyes.ring(DUST_CLOUD.size(1.4f).lifetime(50, 20), at.add(0, 1, 0), radius * .3, 60, .9);
        DarknessSounds.play(eyes, at, "moon_strikes", 5f, 1f);
        DarknessSounds.playFor(eyes, "moon_strikes", .5f, .9f);
    }
}
