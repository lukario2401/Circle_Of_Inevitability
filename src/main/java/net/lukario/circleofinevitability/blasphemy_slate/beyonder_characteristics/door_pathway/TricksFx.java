package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 2: the Magician's twelve tricks in all their forms, and the ten Acts. Visual only: nobody is blinded, burnt or moved by it.
 */
public final class TricksFx {

    private TricksFx() {}

    // =========================
    // Flash, Loud Noise
    // =========================

    /** Flash: white light bursts out of the hand. */
    public static void flash(Eyes eyes, LivingEntity who) {
        Vec3 at = hand(who, eyes).add(who.getLookAngle().scale(2.4));                               // far enough off not to blind who does it
        eyes.facing(SHELF.run("flash", 12).scale(1.2f), at, who.getLookAngle());
        eyes.cone(STAR.size(.2f), at, who.getLookAngle(), 80, 20, .15, .6);
        DoorSounds.play(eyes, at, "flash", 1f, 1f);
    }

    /** Blinded by it: a band of white light over the eyes, for 'ticks'. */
    public static void blinded(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.onHead(SHELF.still("blinded", 0, ticks).scale(wideSize(target)).spin(5f).tag(tag), target, -.38 * wideSize(target));
    }

    /** Loud Noise: a cracked bell that nobody hung there, and rings of sound that shove the air. */
    public static void loudNoise(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.run("noise", 16).scale(1.2f), at.add(0, .4, 0), 0);
        eyes.ring(WIND, at.add(0, .5, 0), .6, 18, .5);
        DoorSounds.play(eyes, at, "loud_noise", 2f, 1f);
    }

    /** Deaf for a moment. */
    public static void deafened(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.onHead(SHELF.still("deafened", 0, ticks).scale(wideSize(target)).tag(tag), target, -.5 * wideSize(target));
    }

    // =========================
    // Black Screen, Fog
    // =========================

    /** The curtain hangs from this tick on. */
    public static final int CURTAIN_DOWN = 8;

    /** Black Screen: a dark curtain, 5 wide and 4 high, falls at 'at' (the middle of its lower edge) and hangs for 'ticks'. */
    public static void blackScreen(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comes("curtain", CURTAIN_DOWN, ticks).tag(tag), at, yaw);
        eyes.later(CURTAIN_DOWN, () -> eyes.line(CURTAIN_SMOKE, at.add(ahead(yaw + 90, 2.4)), at.add(ahead(yaw - 90, 2.4)), 1.5));
        DoorSounds.play(eyes, at.add(0, 2, 0), "curtain", 1f, 1f);
    }

    /** Something flies into the curtain and is swallowed. 'way' is where it came from, seen from the curtain. */
    public static void curtainSwallows(Eyes eyes, Vec3 at, Vec3 way) {
        eyes.facing(SHELF.run("curtain_ripple", 12), at.add(way.normalize().scale(.12)), way);
        DoorSounds.play(eyes, at, "curtain", .5f, 1.6f);
    }

    /** It falls down and is gone (and from Sequence 4 spits out what it has swallowed). */
    public static void blackScreenEnd(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.still("curtain", 3, 10).fade(0, 6).key(8, pose().up(-2.4f), Ease.IN), at, yaw);
        eyes.about(CURTAIN_SMOKE, at.add(0, 1, 0), 4, 2, 10);
    }

    /** The Black Screen of Sequence 0: a wall of night in folds round everything within 'radius'. */
    public static void nightFalls(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        float size = (float) radius / 8;
        eyes.at(SHELF.comes("night_falls", 16, ticks).scale(size, Math.min(size, 3), size).tag(tag), centre, 0);
        DoorSounds.play(eyes, centre.add(0, 4, 0), "curtain", 2f, .7f);
        DoorSounds.play(eyes, centre.add(0, 4, 0), "conceal", 1.4f, .8f);
    }

    /** Fog: a jar, its cork jumps, and it pours out for 'radius' blocks round, for 'ticks'. */
    public static void fog(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        eyes.at(SHELF.comes("fog_jar", 10, 40), centre, 0);
        int banks = Math.clamp(Math.round(radius * .8), 5, 16);
        for (int i = 0; i < banks; i++) {
            float yaw = i * 137.5f;                                                                 // the golden angle: evenly strewn
            double out = radius * Math.sqrt((i + .5) / banks) * .9;
            Vec3 at = centre.add(ahead(yaw, out)).add(0, .1 + (i % 3) * .5, 0);
            eyes.at(SHELF.living("fog_bank", ticks, 26).scale(1.35f, 1.3f, 1.35f).color(0xB0FFFFFF).delay(3 + i).fade(16, 24).tag(tag), at, yaw);
        }
        DoorSounds.play(eyes, centre, "fog", 1.2f, 1f);
    }

    // =========================
    // Gas Transfer, Object Manipulation, Escape Trick
    // =========================

    /** The bad air is put down at this tick. */
    public static final int GAS_ARRIVES = 12;

    /** Gas Transfer: the air is taken at 'from', carried in a bubble, and put down at 'to' for 'ticks'. */
    public static void gas(Eyes eyes, Vec3 from, Vec3 to, double radius, int ticks, String tag) {
        float far = (float) from.distanceTo(to);
        eyes.at(SHELF.of("gas_carried").lifetime(GAS_ARRIVES + 1).swings(3).key(GAS_ARRIVES, pose().forward(far).up((float) (to.y - from.y)), Ease.IN_OUT), from, yaw(from, to));
        eyes.later(GAS_ARRIVES, () -> {
            eyes.at(SHELF.comesAlive("gas_cloud", 8, 2, ticks, 12).scale((float) radius / 1.4f).spin(.6f).tag(tag), to, 0);
            DoorSounds.play(eyes, to, "gas", 1f, 1f);
        });
        eyes.about(WIND, from, .8, .8, 6);
    }

    /** Sequence 5: the air goes out of somebody's lungs. Show it once a second. */
    public static void lungsEmpty(Eyes eyes, LivingEntity target) {
        eyes.onHead(SHELF.run("breathless", 18).scale(wideSize(target)), target, -.42 * wideSize(target));
        DoorSounds.play(eyes, target.getEyePosition(), "lungs_empty", .8f, 1f);
    }

    /** Object Manipulation: a puppeteer's cross in the air, threads run down to the thing it moves. 'way' is where it goes. */
    public static void strings(Eyes eyes, Vec3 thing, Vec3 way) {
        eyes.at(SHELF.living("strings", 22, 4).key(4, pose().up(.15f)).key(18, pose().forward((float) Math.min(6, way.horizontalDistance())).up((float) Math.clamp(way.y, -4, 4)), Ease.IN_OUT),
                thing, way.horizontalDistanceSqr() < .01 ? 0 : (float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        DoorSounds.play(eyes, thing, "strings", .8f, 1f);
    }

    /** Escape Trick: smoke, playing cards and a white glove where you were. The image that stays is the ability's to show (combat/Likeness). */
    public static void escape(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.at(SHELF.run("escape", 24), from, yaw(from, to));
        eyes.about(SMOKE, from.add(0, 1, 0), .8, 1.6, 8);
        eyes.about(DUST, to.add(0, 1, 0), .8, 1.6, 8);
        DoorSounds.play(eyes, from.add(0, 1, 0), "escape", 1f, 1f);
    }

    /** Somebody struck what was only an image: it goes up in smoke. */
    public static void imageStruck(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.still("hat", 0, 24).key(4, pose().up(.6f).roll(20f), Ease.OUT).key(18, pose().up(0f).roll(180f), Ease.IN), at.add(0, .9, 0), 0);
        eyes.about(SMOKE, at.add(0, 1, 0), .7, 1.6, 10);
        DoorSounds.play(eyes, at.add(0, 1, 0), "vanishes", .8f, 1.2f);
    }

    // =========================
    // Freezing, Tumble
    // =========================

    /** Freezing: a ray of frost, and crystals where it strikes. By touch: from and to are the same hand's breadth. */
    public static void freezing(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.between(SHELF.still("ice_ray", 0, 9).fade(0, 6), from, to);
        eyes.facing(SHELF.comes("ice_touch", 4, 24), to, from.subtract(to));
        eyes.line(FLAKE, from, to, 2);
        eyes.burst(FLAKE, to, 10, .04, .12);
        DoorSounds.play(eyes, to, "freezing", 1f, 1f);
    }

    /** Half as fast: ice has grown over the feet, for 'ticks'. */
    public static void frozenFeet(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.still("ice_feet", 0, ticks).scale(.72f * wideSize(target)).tag(tag), target, 0);
    }

    /** Frozen solid (Sequence 3): a block of ice round the whole body. */
    public static void frozenSolid(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.on(SHELF.comes("ice_block", 6, ticks).scale(Math.max(target.getBbWidth() / .78f, .6f), Math.max(target.getBbHeight() / 1.95f, .5f), Math.max(target.getBbWidth() / .78f, .6f)).tag(tag), target, Vec3.ZERO, target.getYRot());
        eyes.about(FLAKE, chest(target), target.getBbWidth() + .6, target.getBbHeight(), 12);
        DoorSounds.play(eyes, chest(target), "frozen_solid", 1f, 1f);
    }

    /** The ice lets go. */
    public static void thaws(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.about(FLAKE, chest(target), target.getBbWidth() + .4, target.getBbHeight(), 10);
    }

    /** Tumble: somebody slips and lies for 'ticks'. */
    public static void slips(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.on(SHELF.still("slips", 0, ticks).spin(11).scale(wideSize(target)).tag(tag), target, Vec3.ZERO, target.getYRot());
        eyes.burst(DUST, target.position().add(0, .2, 0), 6, .05, .12);
        DoorSounds.play(eyes, target.position(), "slips", 1f, 1f);
    }

    /** Tumble at the ground: a slick of grease, 'radius' blocks round. */
    public static void grease(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        eyes.at(SHELF.comes("grease", 10, ticks).scale((float) radius / 2.4f, 1, (float) radius / 2.4f).tag(tag), centre.add(0, .03, 0), 0);
        DoorSounds.play(eyes, centre, "slips", .9f, .8f);
    }

    /** Sequence 1: the ground itself gives way under everybody within 'radius'. */
    public static void groundGives(Eyes eyes, Vec3 centre, double radius) {
        float size = (float) radius / 3f;
        eyes.at(SHELF.run("ground_gives", 34).scale(size, Math.min(2.4f, size), size), centre, 0);
        eyes.ring(SMOKE.size(.6f), centre.add(0, .3, 0), radius * .5, 24, .12);
        DoorSounds.play(eyes, centre, "ground_gives", 1.6f, 1f);
    }

    // =========================
    // Wind, Electric Shock, Ignition
    // =========================

    /** Wind: a gale 'length' blocks long from the chest. */
    public static void wind(Eyes eyes, LivingEntity who, double length) {
        Vec3 at = chest(who).add(who.getLookAngle().scale(.6));
        float size = (float) length / 5;
        eyes.facing(SHELF.living("gust", 14, 2).scale(size * .8f, size * .8f, size).fade(2, 8).key(14, pose().forward((float) length * .35f)), at, who.getLookAngle());
        eyes.cone(WIND, at, who.getLookAngle(), 40, 24, length * .04, length * .08);
        DoorSounds.play(eyes, at, "wind", 1.2f, 1f);
    }

    /** Wind of Sequence 0: from every side at once, 'radius' blocks round, and you are its eye. */
    public static void galeEye(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        eyes.on(SHELF.living("gale_eye", ticks, 6).scale((float) radius / 4.2f, (float) Math.min(3, radius / 5), (float) radius / 4.2f).spin(12f).tag(tag), who, Vec3.ZERO, 0);
        eyes.ring(WIND.size(.6f).endSize(1.4f), who.position().add(0, 1, 0), 2, 30, radius * .06);
        DoorSounds.play(eyes, chest(who), "wind", 2f, .8f);
    }

    /** Electric Shock: a bolt from here to there. */
    public static void shock(Eyes eyes, Vec3 from, Vec3 to) {
        float wide = (float) Math.clamp(from.distanceTo(to) / 4, 1, 3);
        eyes.between(SHELF.of("shock_arc").scale(wide, wide, 1).lifetime(8).fade(0, 3).loops(2), from, to);
        eyes.burst(SPARK, to, 10, .06, .24);
        DoorSounds.play(eyes, to, "shock", 1f, 1f);
    }

    /** Stunned by it: bolts run round the body. */
    public static void shocked(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.on(SHELF.of("shocked").lifetime(ticks).loops(2).scale(bodySize(target)).tag(tag), target, Vec3.ZERO, target.getYRot());
    }

    /** The fingers have snapped at this tick: that is when it burns. */
    public static final int SNAPS = 4;

    /** Ignition: you snap your fingers. */
    public static void snap(Eyes eyes, LivingEntity who) {
        Vec3 at = hand(who, eyes).add(who.getLookAngle().scale(.45)).add(0, .1, 0);
        eyes.facing(SHELF.of("snap").scale(.6f).lifetime(14).fade(1, 4).key(SNAPS - 1, pose().frame(0)).key(SNAPS, pose().frame(1)).key(SNAPS + 5, pose().frame(2)), at, who.getLookAngle());
        eyes.later(SNAPS, () -> {
            eyes.burst(EMBER, at, 6, .03, .1);
            DoorSounds.play(eyes, at, "snap", .9f, 1f);
        });
    }

    /** ...and what you look at burns: flames leap up round it. */
    public static void ignites(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.of("ignites").scale(size).lifetime(22).fade(2, 8).loops(3), at, 0);
        eyes.burst(EMBER, at.add(0, .6 * size, 0), 12, .04, .14);
        DoorSounds.play(eyes, at.add(0, .5, 0), "ignites", 1f, 1f);
    }

    // =========================
    // Acts
    // =========================

    /** Two tricks within four seconds. The id is the last part of its bill, its icon and (mostly) its model. */
    public enum Act {
        SHATTER("shatter", "Shatter"), BURNING_MIST("burning_mist", "Burning mist"), STORM_IN_A_JAR("storm_in_a_jar", "Storm in a jar"), FIREDAMP("firedamp", "Firedamp"),
        FIRE_BREATH("fire_breath", "Fire breath"), GREASE_FIRE("grease_fire", "Grease fire"), GRAPESHOT("grapeshot", "Grapeshot"), CURTAIN_CALL("curtain_call", "Curtain call"),
        VANISHING_ACT("vanishing_act", "Vanishing act"), ENCORE("encore", "Encore");

        public final String id, title;

        Act(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** The bill of an Act unrolls over it, turned to 'viewer', with a roll of the drum. */
    public static void bill(Eyes eyes, Vec3 at, float yaw, Act act) {
        eyes.at(SHELF.comes("bill_" + act.id, 6, 44).scale(1.1f), at.add(0, 2.4, 0), yaw);
        DoorSounds.play(eyes, at.add(0, 2, 0), "bill", .9f, 1f);
    }

    /** Freezing, then Loud Noise: the ice bursts. */
    public static void shatter(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("act_shatter", 14).scale(size), at, 0);
        eyes.burst(FLAKE.size(.14f), at.add(0, size, 0), 26, .1, .4);
        DoorSounds.play(eyes, at, "shatter", 1.4f, 1f);
    }

    /** Fog, then Ignition: all of the fog goes up at once. */
    public static void burningMist(Eyes eyes, Vec3 centre, double radius) {
        float size = (float) radius / 5;
        for (int i = 0; i < 7; i++) {
            Vec3 at = i == 0 ? centre : centre.add(ahead(i * 60, radius * .6));
            eyes.at(SHELF.run("act_burning_mist", 26).scale(size * 1.3f, size, size * 1.3f).delay(i == 0 ? 0 : 3), at, i * 47);
        }
        eyes.about(EMBER, centre.add(0, 1, 0), radius * 1.6, 2, 40);
        DoorSounds.play(eyes, centre, "ignites", 2f, .7f);
        DoorSounds.play(eyes, centre, "fire_breath", 1.2f, .8f);
    }

    /** Fog, then Electric Shock: bolts jump through all of the fog. */
    public static void stormInAJar(Eyes eyes, Vec3 centre, double radius) {
        float size = (float) radius / 2.2f;
        eyes.at(SHELF.of("act_storm_in_a_jar").scale(size, Math.min(size, 2.4f), size).lifetime(20).fade(0, 6).loops(2), centre, 0);
        eyes.about(SPARK, centre.add(0, 1, 0), radius * 1.6, 2, 30);
        for (int i = 0; i < 3; i++) eyes.later(i * 6, () -> DoorSounds.play(eyes, centre.add(0, 1, 0), "shock", 1.4f, .9f));
    }

    /** Gas Transfer, then Ignition: the gas goes off. */
    public static void firedamp(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.run("act_firedamp", 18).scale((float) radius / 3.2f), at, 0);
        eyes.burst(EMBER.size(.12f), at, 34, .1, .4);
        eyes.burst(SMOKE, at, 14, .06, .2);
        DoorSounds.play(eyes, at, "firedamp", 2f, 1f);
    }

    /** Wind, then Ignition: a flame 'length' blocks long. */
    public static void fireBreath(Eyes eyes, LivingEntity who, double length) {
        Vec3 at = who.getEyePosition().add(who.getLookAngle().scale(.7)).add(0, -.25, 0);
        eyes.facing(SHELF.run("act_fire_breath", 22).scale((float) length / 8), at, who.getLookAngle());
        eyes.cone(EMBER.size(.12f), at, who.getLookAngle(), 24, 30, length * .03, length * .07);
        DoorSounds.play(eyes, at, "fire_breath", 1.4f, 1f);
    }

    /** Tumble, then Ignition: the slick burns for 'ticks'. */
    public static void greaseFire(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        float size = (float) radius / 2.3f;
        eyes.at(SHELF.turning("act_grease_fire", ticks, 4).scale(size, Math.min(2, size), size).tag(tag), centre, 0);
        eyes.about(EMBER, centre.add(0, .4, 0), radius * 1.6, .6, 20);
        DoorSounds.play(eyes, centre, "ignites", 1.4f, .8f);
    }

    /** Object Manipulation, then Wind: gravel, sand and whatever lay about flies in a line of 'length' blocks. */
    public static void grapeshot(Eyes eyes, LivingEntity who, double length) {
        Vec3 at = chest(who).add(who.getLookAngle().scale(.8));
        eyes.facing(SHELF.of("act_grapeshot").scale(1.4f, 1.4f, (float) length / 6).lifetime(12).fade(0, 4).key(9, pose().frame(2).forward((float) length * .3f), Ease.OUT), at, who.getLookAngle());
        eyes.cone(WIND, at, who.getLookAngle(), 20, 14, length * .06, length * .1);
        DoorSounds.play(eyes, at, "grapeshot", 1.3f, 1f);
    }

    /** Flash, then Black Screen: a small stage, everybody stares at it for 'ticks'. */
    public static void curtainCall(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.opens("act_curtain_call", 10, ticks).tag(tag), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1.5, 0), "curtain_call", 1.3f, 1f);
    }

    /** Black Screen, then Escape Trick: the cloth drops over somebody, and the hat falls onto nothing. */
    public static void vanishingAct(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("act_vanishing", 24), at, yaw);
        eyes.later(16, () -> eyes.about(STAR, at.add(0, .6, 0), 1, 1, 8));
        DoorSounds.play(eyes, at.add(0, 1, 0), "vanishes", 1f, 1f);
    }

    /** Encore: roses and brass stars, and the Act comes again a second later. */
    public static void encore(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("act_encore", 30), at, yaw);
        bill(eyes, at, yaw, Act.ENCORE);
        DoorSounds.play(eyes, at, "encore", 1f, 1f);
    }

    /** Audience: a small opera glass over the head of whoever looks at you, only for you. Show it again every 20 ticks. */
    public static void audience(ServerPlayer you, Entity watcher) {
        Eyes.only(you).over(SHELF.of("audience").lifetime(21), watcher, .35, you);
    }
}
