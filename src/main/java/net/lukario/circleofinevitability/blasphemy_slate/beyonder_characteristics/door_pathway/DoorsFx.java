package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 1 and everything that is a Door: the standing Doors, Door Opening, the Keyhole, Open Yourself, the Peephole, the Wooden Door, Open and Close
 * Everything, and the Slam of key 3. Visual only: nothing here opens, moves or hurts anybody. The ticks in capitals say when to do that.
 */
public final class DoorsFx {

    private DoorsFx() {}

    // =========================
    // Standing Doors
    // =========================

    /** A standing Door is there after so many ticks (starlight draws it first). */
    public static final int STANDS = 8;
    /** Its leaf is wide open after so many ticks: step through. */
    public static final int OPEN = 5;
    /** An opened Door shuts by itself and is shut after so many ticks. */
    public static final int SHUT_AGAIN = 24;

    /** What Doors look like at a Sequence: plain wood, nails, patterns, golems, stars, Doors without end. Two seeds seldom give the same one. */
    public static String standing(int sequence, long seed) {
        String kind = sequence >= 8 ? "plain" : sequence >= 6 ? "nail" : sequence == 5 ? "pattern" : sequence >= 3 ? "golem" : sequence >= 1 ? "star" : "nested";
        return "door_" + kind + "_" + (1 + Math.floorMod(seed ^ seed >>> 17, 3));
    }

    /**
     * A Door is drawn by starlight and stands there for 'ticks'. 'model' comes from standing(sequence, seed): keep it, it is the look of this one Door.
     * 'tag' names it, and swings, glows, breaks and ends want the same one.
     */
    public static void stands(Eyes eyes, String model, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.run("door_drawn", STANDS + 4), at, yaw);
        eyes.at(shut(model, ticks).delay(STANDS - 2).fade(4, 8).tag(tag), at, yaw);
        eyes.about(DUST, at.add(0, 1, 0), 1, 2, 10);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door", .7f, 1.1f);
    }

    /** A standing Door of this look ("door_golem_2") in pieces. */
    static ModelFx broken(String model, int ticks) {
        return SHELF.run("door_breaks_" + model.split("_")[1], ticks);
    }

    private static ModelFx shut(String model, int ticks) {
        return SHELF.of(model).lifetime(ticks).key(0, pose().frame(0));
    }

    /** Somebody goes through: it swings open (OPEN) and shuts again (SHUT_AGAIN). 'left' is how long it will still stand there after now. */
    public static void swings(Eyes eyes, String model, Vec3 at, float yaw, int left, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.of(model).lifetime(Math.max(SHUT_AGAIN + 1, left)).fade(0, 8).tag(tag).key(0, pose().frame(0)).key(OPEN, pose().frame(4), Ease.OUT)
                .key(SHUT_AGAIN - 8, pose().frame(4)).key(SHUT_AGAIN, pose().frame(0), Ease.IN), at, yaw);
        eyes.burst(DUST, at.add(0, 1, 0), 8, .02, .07);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door_opens", .8f, 1f);
        eyes.later(SHUT_AGAIN - 2, () -> DoorSounds.play(eyes, at.add(0, 1, 0), "door_shuts", .7f, 1f));
    }

    /** The Door you would come out of glows. Show it again every 10 ticks, only for the one who is about to go. */
    public static void glows(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.of("door_glows").lifetime(11).swings(5), at, yaw);
    }

    /** Sequence 0: the sign of the Pathway whose Door it is hangs over it (the model is that much too high, put it where the Door stands). 'pathway' is a Pathway's id (black_emperor, nature_walker ...). */
    public static void emblem(Eyes eyes, String pathway, Vec3 at, float yaw, int ticks, String tag) {
        if (SHELF.has("emblem_" + pathway)) eyes.at(SHELF.still("emblem_" + pathway, 0, ticks).fade(8, 8).tag(tag), at, yaw);
    }

    /** Its time is up: it fades. */
    public static void ends(Eyes eyes, String model, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(shut(model, 10).fade(0, 10), at, yaw);
        eyes.about(DUST, at.add(0, 1, 0), 1, 2, 8);
    }

    /** Somebody breaks it: it comes apart in pieces of what it was made of. */
    public static void breaks(Eyes eyes, String model, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(broken(model, 20), at, yaw);
        eyes.burst(SPLINTER, at.add(0, 1.1, 0), 16, .05, .2);
        eyes.burst(STAR, at.add(0, 1.1, 0), 8, .04, .14);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door_breaks", 1f, 1f);
    }

    // =========================
    // Door Opening
    // =========================

    /** You step through at this tick. */
    public static final int PASSES = 8;

    /** Door Opening: a Door opens in the wall at 'from', another at 'to' on the far side. 'yaw' is the way you walk. */
    public static void opening(Eyes eyes, String model, Vec3 from, Vec3 to, float yaw) {
        doorInWall(eyes, model, from, yaw + 180f, 0);
        eyes.later(PASSES - 4, () -> doorInWall(eyes, model, to, yaw, 2));
        eyes.later(PASSES, () -> comesOut(eyes, to));
    }

    private static void doorInWall(Eyes eyes, String model, Vec3 at, float yaw, int from) {
        eyes.at(SHELF.of(model).lifetime(34).fade(2, 8).key(0, pose().frame(from).scale(.9f)).key(3, pose().scale(1f), Ease.OUT_BACK).key(PASSES - 1, pose().frame(4), Ease.OUT)
                .key(20, pose().frame(4)).key(27, pose().frame(0), Ease.IN), at, yaw);
        eyes.burst(DUST, at.add(0, 1, 0), 8, .02, .06);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door_opens", .9f, 1f);
    }

    /** Somebody comes out of a Door. */
    public static void comesOut(Eyes eyes, Vec3 at) {
        eyes.about(DUST, at.add(0, 1, 0), .8, 1.8, 10);
        eyes.burst(STAR, at.add(0, 1, 0), 4, .03, .09);
        DoorSounds.play(eyes, at.add(0, 1, 0), "step_through", .8f, 1f);
    }

    /** Sequence 2: the way stays open for as long as you like. A frame of light without a leaf, on both sides of the wall. */
    public static void passage(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("passage", 0, ticks).tag(tag), at, yaw);
    }

    /** Sequence 0: the wall opens where you walk, no cast any more. */
    public static void wallOpens(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.opens("opened_wall", 5, 26), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door_opens", .4f, 1.3f);
    }

    /** A real thing opens that was shut (a chest, a hatch, a spawner ...): a key of starlight turns, and what held it springs off. 'yaw' is its front. */
    public static void thingOpens(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.still("starlight_key", 0, 12).key(4, pose().forward(-.5f)).key(9, pose().roll(90f), Ease.OUT_BACK), at.add(ahead(yaw, .9)), yaw + 180f);
        eyes.later(8, () -> {
            eyes.at(SHELF.run("springs_open", 14), at.add(ahead(yaw, .55)), yaw);
            eyes.burst(GOLD, at, 6, .03, .08);
        });
        DoorSounds.play(eyes, at, "door", .9f, 1f);
    }

    /** What you shut stays shut: a chain of starlight round it for 'ticks'. 'at' is the middle of its bottom, 'tall' for a door of two blocks. */
    public static void thingShut(Eyes eyes, Vec3 at, float yaw, boolean tall, int ticks, String tag) {
        eyes.at(SHELF.comes(tall ? "shut_door" : "shut_block", 6, ticks).tag(tag), at, yaw);
        eyes.burst(LINK, at.add(0, tall ? 1 : .5, 0), 6, .04, .1);
        DoorSounds.play(eyes, at, "seals", .9f, 1f);
    }

    /** It is locked, and not for you to open. */
    public static void refused(Eyes eyes, Vec3 at) {
        eyes.burst(LINK, at, 3, .03, .08);
        DoorSounds.play(eyes, at, "refused", .9f, 1f);
    }

    /** The rusty door of a ban on teleporting is open at this tick (two seconds of work). */
    public static final int BAN_OPEN = 40;

    /** You see a ban as a rusty, heavy door in chains, and open it. */
    public static void banOpens(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.at(SHELF.of("ban_door").lifetime(BAN_OPEN + 16).fade(4, 8).tag(tag).key(0, pose().frame(0)).key(18, pose().frame(0)).key(24, pose().frame(1), Ease.OUT)
                .key(BAN_OPEN, pose().frame(4), Ease.IN), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "ban", 1f, .9f);
        eyes.later(20, () -> {
            eyes.burst(LINK, at.add(0, 1.2, 0), 14, .06, .18);
            DoorSounds.play(eyes, at.add(0, 1, 0), "door", 1f, .8f);
        });
        eyes.later(BAN_OPEN - 12, () -> DoorSounds.play(eyes, at.add(0, 1, 0), "door_opens", 1f, .7f));
    }

    /** The key has turned at this tick (one second of work). */
    public static final int KEY_TURNED = 20;

    /** A cage, a dome, a wall or a ward of somebody else is opened: a key as long as an arm turns in it. 'yaw' is the way you look. */
    public static void greatKey(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.of("great_key").lifetime(KEY_TURNED + 14).fade(4, 8).key(0, pose().frame(0)).key(6, pose().frame(1)).key(KEY_TURNED - 2, pose().frame(3), Ease.IN_OUT)
                .key(KEY_TURNED + 2, pose().frame(4), Ease.OUT), at, yaw);
        eyes.about(DUST, at, 2, 2, 10);
        DoorSounds.play(eyes, at, "great_key", 1.2f, 1f);
        eyes.later(KEY_TURNED, () -> eyes.burst(STAR, at, 14, .06, .22));
    }

    // =========================
    // Keyhole
    // =========================

    /** What rides along on the ray: nothing, or the last trick. */
    public enum Rides {
        NOTHING("keyhole_ray", DUST), FROST("ray_frost", FLAKE), FIRE("ray_fire", EMBER), SHOCK("ray_shock", SPARK);

        final String ray;
        final ParticleFx dust;

        Rides(String ray, ParticleFx dust) {
            this.ray = ray;
            this.dust = dust;
        }
    }

    /**
     * The Keyhole: it opens in the air at 'from' (before the hand, or before one of your Doors), and the ray is at 'to' at once. Call keyholeHits
     * for whoever it struck. From Sequence 4 on nobody sees it coming: then only keyholeHits.
     */
    public static void keyhole(Eyes eyes, Vec3 from, Vec3 to, Rides rides) {
        Vec3 way = to.subtract(from);
        eyes.facing(SHELF.run("keyhole_opens", 12).scale(.55f).during(0, 0, pose().scale(.3f)).during(0, 3, pose().scale(1f), Ease.OUT_BACK), from, way);
        eyes.between(SHELF.of(rides.ray).lifetime(6).fade(0, 5).during(1, 6, pose().alpha(.2f)), from, to);
        eyes.line(rides.dust, from, to, .7);
        DoorSounds.play(eyes, from, "keyhole", .9f, 1f);
    }

    /** Where it strikes: a small keyhole is left in the air, light springs out of it. */
    public static void keyholeHits(Eyes eyes, Vec3 at, Vec3 from, Rides rides) {
        eyes.facing(SHELF.run("keyhole_hit", 12).scale(.8f), at, from.subtract(at));
        eyes.burst(STAR, at, 5, .05, .14);
        eyes.burst(rides.dust, at, 6, .03, .1);
        DoorSounds.play(eyes, at, "keyhole_hit", .9f, 1f);
    }

    /** From Sequence 0 on, and for whoever likes it: the keyhole stays on the body for as long as its Door lock is open. */
    public static void keyholeMark(Eyes eyes, Entity who, Entity viewer, int ticks, String tag) {
        eyes.on(SHELF.still("keyhole_mark", 0, ticks).tag(tag).key(0, pose().forward(who.getBbWidth() * .5f + .06f)), who, new Vec3(0, who.getBbHeight() * .62, 0), Eyes.facingYaw(who, viewer));
    }

    // =========================
    // Open Yourself, Peephole, Wooden Door
    // =========================

    /** Open Yourself: a small Door in the chest and one in the back, for 'ticks'. What flies in on one side leaves on the other. */
    public static void openYourself(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.opens("body_door", 4, ticks).scale(.62f * bodySize(who)).tag(tag), who, who.getBbHeight() * .62);
        eyes.burst(DUST, chest(who), 8, .03, .08);
        DoorSounds.play(eyes, chest(who), "door_opens", .8f, 1.4f);
    }

    /** Something goes right through the open body: it goes in at 'in' and leaves at 'out'. */
    public static void goesThrough(Eyes eyes, Vec3 in, Vec3 out) {
        eyes.line(DUST, in, out, 5);
        eyes.burst(STAR, out, 4, .04, .1);
        DoorSounds.play(eyes, out, "step_through", .7f, 1.4f);
    }

    /** What holds the body falls out of it: webs, chains, ice; from Sequence 3 poison and curses too. */
    public static void fallsOut(Eyes eyes, LivingEntity who) {
        eyes.cone(LINK, chest(who), new Vec3(0, -1, 0), 120, 8, .05, .12);
        eyes.cone(SMOKE, chest(who), new Vec3(0, -1, 0), 120, 6, .03, .08);
        DoorSounds.play(eyes, chest(who), "door", .7f, 1.3f);
    }

    /** The Peephole: a tiny round Door in a wall, a floor or a ceiling. 'side' is the way it looks out of the block, 'at' a point on that side. */
    public static void peephole(Eyes eyes, Vec3 at, Direction side, int ticks, String tag) {
        eyes.facing(SHELF.opens("peephole", 6, ticks).scale(.7f).tag(tag), at, Vec3.atLowerCornerOf(side.getUnitVec3i()));
        eyes.burst(GOLD, at, 4, .01, .04);
        DoorSounds.play(eyes, at, "peephole", .7f, 1f);
    }

    /** From Sequence 3 a hand fits through it. It has gripped at tick 6. */
    public static void peepholeHand(Eyes eyes, Vec3 at, Direction side) {
        eyes.facing(SHELF.of("peephole_hand").lifetime(18).fade(1, 4).key(0, pose().frame(0)).key(3, pose().frame(1)).key(6, pose().frame(2)).key(12, pose().frame(2)).key(17, pose().frame(0)), at, Vec3.atLowerCornerOf(side.getUnitVec3i()));
        DoorSounds.play(eyes, at, "peephole", .5f, 1.3f);
    }

    /** The Wooden Door: a real one, out of three Worms of Star. It stands there for as long as the block does, so show it again before 'ticks' are over. */
    public static void woodenDoor(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("wooden_door", 0, ticks).tag(tag), at, yaw);
    }

    /** It is made: three Worms of Star wind into the wood. */
    public static void woodenDoorMade(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        for (int i = 0; i < 3; i++) eyes.at(SHELF.living("star_worm", 24, 3).key(20, pose().forward(1.6f).up(.9f).scale(.4f)), at.add(ahead(yaw + 120 * i, 1.8)).add(0, .2 + .5 * i, 0), yaw + 120 * i + 180f);
        eyes.later(18, () -> {
            woodenDoor(eyes, at, yaw, ticks, tag);
            eyes.burst(WORM, at.add(0, 1, 0), 10, .03, .1);
            DoorSounds.play(eyes, at.add(0, 1, 0), "wooden_door", 1f, 1f);
        });
        DoorSounds.play(eyes, at, "worms", .8f, 1f);
    }

    /** Somebody opens it: behind it stand the stars. */
    public static void woodenDoorOpens(Eyes eyes, Vec3 at, float yaw, int left, String tag) {
        swings(eyes, "wooden_door", at, yaw, left, tag);
    }

    // =========================
    // Open or Close Everything
    // =========================

    /** Every door of the world stands open from this tick on. */
    public static final int EVERYTHING_OPEN = 24;
    /** The one lock has fallen shut at this tick. */
    public static final int EVERYTHING_SHUT = 21;

    /** Where the sign of it hangs in the sky: before you, so that you see it as well. */
    private static Vec3 inTheSky(LivingEntity who) {
        return who.position().add(ahead(who.getYRot(), 16)).add(0, 9, 0);
    }

    /** Open Everything: in the sky before you a wheel of twenty-four Doors swings open, and a thousand hinges are heard in the whole world. */
    public static void openEverything(Eyes eyes, LivingEntity who) {
        Vec3 over = inTheSky(who);
        eyes.at(SHELF.of("world_opens").lifetime(110).fade(6, 16).spin(1.2f).key(0, pose().frame(0).scale(.3f)).key(10, pose().scale(1f), Ease.OUT_BACK)
                .key(EVERYTHING_OPEN + 6, pose().frame(4), Ease.IN_OUT), over, who.getYRot() + 180f);
        eyes.later(EVERYTHING_OPEN, () -> {
            eyes.ring(STAR.size(.3f), over, 2, 40, .5);
            eyes.burst(GOLD.size(.2f), over, 40, .1, .5);
        });
        DoorSounds.playFor(eyes, "thousand_hinges", 1f, 1f);
    }

    /** Close Everything: one single lock hangs over the world and falls shut. */
    public static void closeEverything(Eyes eyes, LivingEntity who) {
        Vec3 over = inTheSky(who);
        eyes.at(SHELF.of("world_shuts").lifetime(80).fade(6, 14).key(0, pose().frame(0).up(3f)).key(12, pose().up(0f), Ease.OUT).key(EVERYTHING_SHUT - 3, pose().frame(0))
                .key(EVERYTHING_SHUT, pose().frame(3), Ease.IN), over, who.getYRot() + 180f);
        eyes.later(EVERYTHING_SHUT, () -> eyes.ring(LINK.size(.3f), over, 3, 30, .3));
        DoorSounds.playFor(eyes, "one_lock", 1f, 1f);
    }

    // =========================
    // Slam the Door
    // =========================

    /** 0.8 seconds after the frame appears it is shut: that is the blow. The hinge is heard for twelve ticks, then a fifth of a second of nothing. */
    public static final int SLAM_SHUTS = 16;

    /**
     * Slam the Door: a tall Door opens where the enemy stands, both wings wide, and shuts at SLAM_SHUTS. At a spot (step out of it and it misses).
     * 'yaw' is the way its front looks: towards you. From Sequence 4 on only its target sees and hears it: Eyes.only(target).
     */
    public static void slam(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(warning(size), at, yaw);
        eyes.at(wings(size), at, yaw);
        slamHeard(eyes, () -> at, yaw, size);
    }

    /** The same with an open Position lock: the Door goes along with its target. */
    public static void slamOn(Eyes eyes, Entity target, float yaw, float size) {
        eyes.on(warning(size), target, Vec3.ZERO, yaw);
        eyes.on(wings(size), target, Vec3.ZERO, yaw);
        slamHeard(eyes, target::position, yaw, size);
    }

    /** How large the Slam has to be for this target. */
    public static float slamSize(Entity target) {
        return Math.clamp(Math.max(target.getBbHeight() / 2.4f, target.getBbWidth() / 1.2f), 1f, 5f) * .82f;
    }

    private static ModelFx warning(float size) {
        return SHELF.run("slam_warning", 14).scale(size);
    }

    private static ModelFx wings(float size) {
        return SHELF.of("slam").scale(size).lifetime(SLAM_SHUTS + 12).fade(3, 6).key(0, pose().frame(0)).key(12, pose().frame(1), Ease.IN).key(SLAM_SHUTS, pose().frame(5), Ease.IN);
    }

    private static void slamHeard(Eyes eyes, java.util.function.Supplier<Vec3> where, float yaw, float size) {
        DoorSounds.play(eyes, where.get().add(0, 1.5, 0), "slam_hinge", 1f, 1f);
        eyes.later(SLAM_SHUTS, () -> {
            Vec3 at = where.get();
            eyes.at(SHELF.run("slam_bang", 12).scale(size), at, yaw);
            eyes.ring(DUST.size(.14f), at.add(0, .2, 0), .6, 28, .4);
            eyes.burst(SPLINTER, at.add(0, 1.4, 0), 12, .08, .3);
            DoorSounds.play(eyes, at.add(0, 1.5, 0), "slam", 2f, 1f);
        });
    }

    /** Sequence 5: it stays as one of your Doors, both wings ajar, starlight between them. */
    public static void slamStays(Eyes eyes, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.still("slam_stays", 0, ticks).scale(size).tag(tag), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "slam_stays", .7f, 1f);
    }

    /** Sequence 2: it slams a second time, by itself. */
    public static void slamAgain(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.of("slam").scale(size).color(0xC0FFFFFF).lifetime(14).fade(2, 6).key(0, pose().frame(1)).key(5, pose().frame(5), Ease.IN), at, yaw);
        eyes.later(5, () -> {
            eyes.at(SHELF.run("slam_bang", 9).scale(size * .8f), at, yaw);
            DoorSounds.play(eyes, at.add(0, 1.5, 0), "slam", 1.2f, 1.2f);
        });
    }
}
