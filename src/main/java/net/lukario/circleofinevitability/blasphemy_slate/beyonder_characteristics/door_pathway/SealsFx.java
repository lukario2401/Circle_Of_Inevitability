package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 7: Seals. The Spatial Cage, the Starlight Seal, the Space-Time Labyrinth, the Starry Sky, Seal Away and the Dark Sphere. Visual only.
 */
public final class SealsFx {

    private SealsFx() {}

    // =========================
    // Spatial Cage
    // =========================

    /** Its walls stand at this tick. */
    public static final int CAGE_STANDS = 8;
    /** A wall is so many blocks wide. */
    private static final float CAGE_WALL = 3;

    /**
     * The Spatial Cage: walls of shadow on three sides of a square of 'wide' blocks, the fourth open. 'open' is the yaw that leads out through the open side.
     * When it turns (towards you), call it again with the same tag: the old walls go.
     */
    public static void cage(Eyes eyes, Vec3 centre, float open, double wide, int ticks, String tag) {
        cageWalls(eyes, centre, open, wide, ticks, tag, true);
        eyes.burst(LINK, centre.add(0, 1, 0), 14, .08, .22);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "cage", 1.4f, 1f);
    }

    /** The open side has turned, or the walls have come closer: the walls anew, without the rising and the sound. */
    public static void cageTurns(Eyes eyes, Vec3 centre, float open, double wide, int left, String tag) {
        eyes.clear(centre, tag);
        cageWalls(eyes, centre, open, wide, left, tag, false);
    }

    private static void cageWalls(Eyes eyes, Vec3 centre, float open, double wide, int ticks, String tag, boolean rises) {
        float size = (float) wide / CAGE_WALL;
        for (int side = 1; side <= 3; side++) {
            float way = open + 90 * side;
            ModelFx wall = rises ? SHELF.comes("cage_wall", CAGE_STANDS, ticks) : SHELF.still("cage_wall", 3, ticks).fade(0, 6);
            eyes.at(wall.scale(size, 1, 1).tag(tag), centre.add(ahead(way, wide / 2)), way + 180f);
        }
        eyes.at(SHELF.living("cage_open", ticks, 10).scale(size, 1, 1).tag(tag), centre.add(ahead(open, wide / 2)), open + 180f);
    }

    /** Sequence 1: the walls close in. Again every second, with cageTurns. */
    public static void cageCreeps(Eyes eyes, Vec3 centre) {
        eyes.about(CRACK, centre.add(0, 1, 0), 2, 2, 6);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "cage_creeps", .8f, 1f);
    }

    /** Sequence 0: the way out opens in this wall for a second, then in another one. 'yaw' leads out through it. */
    public static void cageExit(Eyes eyes, Vec3 centre, float yaw, double wide, int ticks) {
        eyes.at(SHELF.of("cage_exit").lifetime(ticks).fade(1, 2).key(4, pose().frame(1)).key(Math.max(5, ticks - 5), pose().frame(2)).key(ticks, pose().frame(3)), centre.add(ahead(yaw, wide / 2 - .1)), yaw + 180f);
    }

    /** It is over. */
    public static void cageEnds(Eyes eyes, Vec3 centre, float open, double wide, String tag) {
        eyes.clear(centre, tag);
        for (int side = 1; side <= 3; side++) {
            float way = open + 90 * side;
            eyes.at(SHELF.back("cage_wall", 10).scale((float) wide / CAGE_WALL, 1, 1), centre.add(ahead(way, wide / 2)), way + 180f);
        }
        eyes.about(DUST, centre.add(0, 1, 0), wide, 2, 16);
    }

    // =========================
    // Starlight Seal
    // =========================

    /** What a Starlight Seal can shut in a body. The id is the last part of the model seal_ and of the icon seal_. */
    public enum BodySeal {
        SIGHT("sight", "Sight", true, -.25), HEARING("hearing", "Hearing", true, -.1), VOICE("voice", "Voice", true, -.27), HANDS("hands", "Hands", false, 0),
        FEET("feet", "Feet", false, 0), WOUNDS("wounds", "Wounds", false, 0), SOUL("soul", "Soul", true, .4);

        public final String id, title;
        /** Worn on the head (its height counts from the eyes) or round the body (from the feet). */
        private final boolean head;
        private final double above;

        BodySeal(String id, String title, boolean head, double above) {
            this.id = id;
            this.title = title;
            this.head = head;
            this.above = above;
        }
    }

    /** The door in it shuts at this tick after the drop has arrived; the drop needs starlightFlies(...) ticks. */
    public static final int SEALED = 10;

    /** How long the drop of starlight is on its way. */
    public static int starlightFlies(Vec3 from, Vec3 to) {
        return (int) Math.clamp(from.distanceTo(to) / 1.6, 4, 20);
    }

    /** Starlight Seal: a drop of starlight flies to them, becomes a small silver door, sinks in and shuts. The seal is seen on the body for 'ticks'. */
    public static void starlightSeal(Eyes eyes, LivingEntity caster, LivingEntity target, BodySeal seal, int ticks, String tag) {
        Vec3 from = hand(caster, eyes), to = chest(target);
        int flies = starlightFlies(from, to);
        eyes.facing(SHELF.living("drop", flies + 1, 2).fade(0, 1).key(flies, pose().forward((float) from.distanceTo(to))), from, to.subtract(from));
        DoorSounds.play(eyes, from, "seal_drop", 1f, 1f);
        eyes.later(flies, () -> sealSinks(eyes, target, caster, seal, ticks, tag));
    }

    /** The second half of it, for when nothing has to fly (every enemy at once at Sequence 0). */
    public static void sealSinks(Eyes eyes, LivingEntity target, Entity viewer, BodySeal seal, int ticks, String tag) {
        float size = bodySize(target);
        eyes.on(SHELF.run("small_door", SEALED + 8).scale(size), target, new Vec3(0, target.getBbHeight() * .6, 0), Eyes.facingYaw(target, viewer));
        eyes.later(SEALED, () -> {
            eyes.burst(stars(Authority.SEALS), chest(target), 10, .03, .12);
            sealLook(eyes, target, seal, ticks, tag);
        });
        DoorSounds.play(eyes, chest(target), "small_door", 1f, 1f);
    }

    /** Only the seal on the body. */
    public static void sealLook(Eyes eyes, LivingEntity target, BodySeal seal, int ticks, String tag) {
        ModelFx fx = SHELF.living("seal_" + seal.id, ticks, 6).tag(tag);
        if (seal.head) eyes.onHead(fx.scale(wideSize(target)), target, target.getEyeHeight() - target.getBbHeight() + seal.above * wideSize(target));
        else eyes.worn(fx.scale(bodySize(target)), target, 0);
    }

    /** The seal is lifted or over: links fall off. */
    public static void sealEnds(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.burst(LINK, chest(target), 8, .04, .12);
        DoorSounds.play(eyes, chest(target), "snap", .5f, 1.6f);
    }

    // =========================
    // Space-Time Labyrinth
    // =========================

    /** The walls stand at this tick. */
    public static final int MAZE_STANDS = 20;

    /** Space-Time Labyrinth: the ground is drawn with paths that turn back on themselves, and it closes over whoever is in it. */
    public static void labyrinth(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        eyes.at(SHELF.comes("maze_ground", MAZE_STANDS, ticks).scale((float) radius / 4, 1, (float) radius / 4).tag(tag), centre.add(0, .05, 0), 0);
        eyes.at(SHELF.run("labyrinth_falls", MAZE_STANDS + 6).scale((float) radius / 1.25f, (float) Math.clamp(radius / 5, 1.5, 4), (float) radius / 1.25f), centre, 0);
        eyes.ring(stars(Authority.SEALS), centre.add(0, .4, 0), radius, (int) Math.clamp(radius * 4, 20, 100), -.05);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "labyrinth", 2.4f, 1f);
    }

    /** One wall of it, two blocks wide and four high; the maze is a grid of such walls. */
    public static void mazeWall(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comes("maze_wall", MAZE_STANDS, ticks).tag(tag), at, yaw);
    }

    /** The same, 'wide' blocks wide. */
    public static void mazeWall(Eyes eyes, Vec3 at, float yaw, double wide, int ticks, String tag) {
        eyes.at(SHELF.comes("maze_wall", MAZE_STANDS, ticks).scale((float) wide / 2, 1, 1).tag(tag), at, yaw);
    }

    /** The post where walls meet. */
    public static void mazePost(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.comes("maze_post", MAZE_STANDS, ticks).tag(tag), at, 0);
    }

    /** The true way out: a door like all the others, but its keyhole shines. */
    public static void mazeDoor(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("maze_door", 0, ticks).delay(MAZE_STANDS).tag(tag), at, yaw);
    }

    /** A corner has led them back to where they began. */
    public static void loops(Eyes who, LivingEntity lost) {
        who.about(stars(Authority.SEALS), lost.position().add(0, 1, 0), 1.2, 1.8, 8);
        DoorSounds.play(who, chest(lost), "labyrinth_loops", .8f, 1f);
    }

    /** They have found the way out. */
    public static void mazeLeft(Eyes eyes, Vec3 door, float yaw) {
        eyes.at(SHELF.opens("maze_door", 6, 30), door, yaw);
        DoorSounds.play(eyes, door.add(0, 1, 0), "door_opens", 1f, .8f);
    }

    // =========================
    // Starry Sky
    // =========================

    /** The Starry Sky is over you at this tick. */
    public static final int SKY_STANDS = 16;

    /** Starry Sky: a dome of stars comes down over 'radius' blocks. Around somebody it goes where they go. */
    public static void starrySky(Eyes eyes, Entity around, Vec3 centre, double radius, int ticks, String tag) {
        ModelFx sky = SHELF.comes("starry_sky", SKY_STANDS, ticks).scale((float) radius / 4).fade(6, 12).spin(.04f).tag(tag);
        if (around != null) eyes.on(sky, around, Vec3.ZERO, 0);
        else eyes.at(sky, centre, 0);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "sky", 2.4f, 1f);
    }

    /** A blow or a shot lands on it. The less is left (1 to 0) of its 400, the bigger the crack, which stays for 'ticks'. */
    public static void skyStruck(Eyes eyes, Vec3 centre, Vec3 at, double left, int ticks, String tag) {
        eyes.facing(SHELF.comes("sky_crack", 4, ticks).scale((float) (2.6 - 1.8 * left)).tag(tag), at, centre.subtract(at));
        eyes.cone(STAR, at, centre.subtract(at), 60, 8, .05, .2);
        DoorSounds.play(eyes, at, "sky_cracks", 1f, (float) (.8 + .4 * left));
    }

    /** A shot turns into a falling star. */
    public static void shotFalls(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.living("drop", 14, 2).rotation(0, 90, 0).key(12, pose().up(-6f), Ease.IN), at, 0);
        eyes.burst(STAR, at, 4, .02, .08);
    }

    /** It tears, and shards of night rain down. */
    public static void skyTears(Eyes eyes, Entity around, Vec3 centre, double radius, String tag) {
        eyes.clear(centre, tag);
        if (around != null) eyes.clear(around, tag);
        eyes.at(SHELF.run("sky_tears", 36).scale((float) radius / 4.4f), centre, 0);
        eyes.about(STAR.size(.25f), centre.add(0, radius * .5, 0), radius, radius * .5, 40);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "sky_tears", 2.4f, 1f);
    }

    // =========================
    // Seal Away
    // =========================

    /** What can be sealed away. The id is the last part of the model away_ and of the icon away_ or law_. */
    public enum Away {
        ABILITY("ability", "An ability"), POSSIBILITY("possibility", "A possibility"), CONNECTION("connection", "A connection"), CONVERGENCE("convergence", "Your own convergence"),
        FIRE("law_fire", "Fire"), FALLING("law_falling", "Falling"), HEALING("law_healing", "Healing"), EXPLOSIONS("law_explosions", "Explosions"), FLIGHT("law_flight", "Flight"),
        DAYLIGHT("law_daylight", "Daylight");

        public final String id, title;
        /** The name of its icon in textures/gui/ability_menus/door_pathway/. */
        public final String icon;

        Away(String id, String title) {
            this.id = id;
            this.title = title;
            this.icon = id.startsWith("law_") ? id : "away_" + id;
        }

        /** A law of the world, and not something of one creature. */
        public boolean law() {
            return id.startsWith("law_");
        }
    }

    /** It is sealed at this tick: the padlock snaps shut. */
    public static final int LOCKED = 18;

    /** Seal Away: its sign appears before you in a ring of chain, the ring draws tight, and a padlock falls over it. 'facing' is who looks at it. */
    public static void sealAway(Eyes eyes, Vec3 at, Vec3 facing, Away what, float size) {
        float yaw = yaw(at, facing);
        eyes.at(SHELF.of("away_" + what.id).scale(size).lifetime(LOCKED + 14).fade(4, 8).key(6, pose().frame(0)).key(LOCKED, pose().frame(2), Ease.IN), at, yaw);
        eyes.later(LOCKED - 8, () -> eyes.at(SHELF.run("lock_shuts", 20).scale(.55f * size), at.add(0, -.7 * size, 0).add(ahead(yaw, .3 * size)), yaw));
        eyes.later(LOCKED, () -> eyes.burst(LINK, at, 14, .06, .2));
        DoorSounds.play(eyes, at, "seal_away", 1.2f, 1f);
    }

    /** ...on somebody: the sign hangs over their head. */
    public static void sealAway(Eyes eyes, LivingEntity target, Entity viewer, Away what) {
        sealAway(eyes, top(target).add(0, 1.1 * wideSize(target), 0), viewer.getEyePosition(), what, wideSize(target));
    }

    /** A law of the world is gone here for 'ticks': a ring of chain on the ground, its links dim, still air over it. */
    public static void lawGone(Eyes eyes, Vec3 centre, double radius, Away law, int ticks, String tag) {
        float size = (float) radius / 4;
        eyes.at(SHELF.comes("law_gone", LOCKED, ticks).scale(size, Math.min(3, size), size).fade(6, 12).tag(tag), centre.add(0, .05, 0), 0);
        sealAway(eyes, centre.add(0, 5, 0), centre.add(ahead(0, 1)), law, 2.4f);
        eyes.ring(stars(Authority.SEALS), centre.add(0, .4, 0), radius, (int) Math.clamp(radius * 3, 20, 100), -.08);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "law_gone", 3f, 1f);
    }

    /** It holds again. */
    public static void lawBack(Eyes eyes, Vec3 centre, double radius, String tag) {
        eyes.clear(centre, tag);
        eyes.at(SHELF.back("law_gone", 14).scale((float) radius / 4, 2, (float) radius / 4), centre.add(0, .05, 0), 0);
        eyes.ring(LINK, centre.add(0, .4, 0), radius * .5, 30, .2);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "law_back", 2.4f, 1f);
    }

    /** The deadly blow never happens: the possibility that was sealed away breaks instead. */
    public static void neverHappens(Eyes eyes, LivingEntity saved) {
        eyes.over(SHELF.through("away_possibility", 14, 2, 0).scale(wideSize(saved)), saved, .7, null);
        eyes.burst(LINK, chest(saved), 20, .08, .25);
        DoorSounds.play(eyes, chest(saved), "seals", 1.4f, .8f);
    }

    // =========================
    // Dark Sphere
    // =========================

    /** They are in the ball at this tick. */
    public static final int IN_THE_BALL = 24;

    /** Dark Sphere: all that the targets are collapses to a point, and the ball comes to your hand. */
    public static void darkSphere(Eyes eyes, LivingEntity caster, Collection<? extends LivingEntity> targets) {
        for (LivingEntity one : targets) {
            eyes.on(SHELF.of("closing_ball").scale(.6f * bodySize(one)).lifetime(IN_THE_BALL + 2).fade(4, 2).key(IN_THE_BALL, pose().frame(4), Ease.IN), one, new Vec3(0, one.getBbHeight() / 2, 0), 0);
            eyes.later(IN_THE_BALL, () -> {
                Vec3 from = chest(one), to = hand(caster, eyes);
                eyes.facing(SHELF.living("dark_sphere", 9, 3).scale(.7f).key(8, pose().forward((float) from.distanceTo(to)), Ease.IN), from, to.subtract(from));
            });
        }
        DoorSounds.play(eyes, chest(caster), "sphere", 1.6f, 1f);
    }

    /** The ball in your hand. */
    public static void sphereHeld(Eyes eyes, LivingEntity caster, int ticks, String tag) {
        eyes.held(SHELF.living("dark_sphere", ticks, 6).scale(.55f).tag(tag).key(0, pose().right(.42f).forward(.85f)), caster, caster.getBbHeight() * .7);
    }

    /** How long it flies. */
    public static int sphereFlies(Vec3 from, Vec3 to) {
        return (int) Math.clamp(from.distanceTo(to) / 1.1, 5, 40);
    }

    /** You throw it: it swells on its way. */
    public static void sphereThrown(Eyes eyes, Vec3 from, Vec3 to) {
        int flies = sphereFlies(from, to);
        eyes.facing(SHELF.run("sphere_grows", flies + 2).fade(0, 1).key(flies, pose().forward((float) from.distanceTo(to))), from, to.subtract(from));
        DoorSounds.play(eyes, from, "sphere_flies", 1.4f, 1f);
    }

    /** It bursts: 'radius' is how far it reaches. */
    public static void sphereBursts(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.run("sphere_bursts", 26).scale((float) radius / 4.6f), at, 0);
        eyes.burst(CRACK.size(.4f), at, 40, .2, .8);
        eyes.ring(STAR.size(.35f), at, 1, 50, .6);
        DoorSounds.play(eyes, at, "sphere_bursts", 3f, 1f);
    }
}
