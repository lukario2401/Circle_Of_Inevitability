package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 5: Space. Blink, Traveler's Doors and Coordinates, the Invisible Hand, Exile, Space Tearing, Wander, the nine planets, Collapse, Another World and
 * Everywhere. Visual only: nobody is moved, no block is touched.
 */
public final class SpaceFx {

    private SpaceFx() {}

    // =========================
    // Blink, Traveler's Door, Coordinate
    // =========================

    /** Blink: a tall thin tear of light snaps shut where you were, and one where you are. Move at once. */
    public static void blink(Eyes eyes, Vec3 from, Vec3 to) {
        float yaw = yaw(from, to);
        eyes.at(SHELF.run("blink", 10), from, yaw);
        eyes.at(SHELF.back("blink", 8), to, yaw);
        eyes.about(stars(Authority.SPACE), from.add(0, 1, 0), .5, 1.8, 6);
        eyes.about(stars(Authority.SPACE), to.add(0, 1, 0), .5, 1.8, 6);
        DoorSounds.play(eyes, from.add(0, 1, 0), "blink", .9f, 1f);
        DoorSounds.play(eyes, to.add(0, 1, 0), "blink", 1f, 1f);
    }

    /** Blink of Sequence 0: Doors open and shut round you at once, and nobody knows which one you took. */
    public static void blinkOfMany(Eyes eyes, Vec3 from, List<Vec3> doors, int sequence) {
        blink(eyes, from, doors.isEmpty() ? from : doors.getFirst());
        for (int i = 0; i < doors.size(); i++) {
            Vec3 door = doors.get(i);
            eyes.at(SHELF.opens(DoorsFx.standing(sequence, i * 31L), 5, 18).delay(i % 4), door, yaw(door, from));
        }
    }

    /** From Sequence 3 space tears where you arrive. */
    public static void blinkTears(Eyes eyes, Vec3 at, double radius) {
        for (int i = 0; i < 3; i++) eyes.at(SHELF.run("rift", 12).scale((float) radius / 3.2f), at.add(0, 1, 0), i * 60);
        eyes.burst(CRACK, at.add(0, 1, 0), 14, .06, .2);
        DoorSounds.play(eyes, at, "rift", .6f, 1.4f);
    }

    /** Friends can come along from this tick on. */
    public static final int WAY_OPEN = 8;

    /** Traveler's Door: a standing Door that stays wide open for 'ticks', the stars of the Spirit World before it. 'model' as in DoorsFx.standing. */
    public static void travelersDoor(Eyes eyes, String model, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.run("door_drawn", 10), at, yaw);
        eyes.at(SHELF.opens(model, WAY_OPEN, ticks).tag(tag), at, yaw);
        eyes.at(SHELF.living("door_glows", ticks, 8).tag(tag), at, yaw);
        eyes.about(stars(Authority.SPACE), at.add(0, 1.1, 0), 1.2, 2, 10);
        DoorSounds.play(eyes, at.add(0, 1, 0), "travelers_door", 1f, 1f);
    }

    /** Coordinate: a star with a long spike is pinned into the ground, a round of numbers without digits round it. It stays for 'ticks'. */
    public static void coordinate(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.still("coordinate", 0, ticks).spin(1.2f).tag(tag).during(0, 0, pose().up(2.4f)).during(0, 5, pose().up(0f), Ease.IN), at, 0);
        eyes.later(5, () -> {
            eyes.ring(stars(Authority.SPACE), at.add(0, .15, 0), .3, 16, .1);
            DoorSounds.play(eyes, at, "coordinate", 1f, 1f);
        });
    }

    /** Your Coordinates stand on the horizon as small stars, only for you: 'far' blocks off, whatever the real distance. Again every 20 ticks. */
    public static void coordinateFar(ServerPlayer you, Vec3 coordinate, double far) {
        Vec3 way = coordinate.subtract(you.getEyePosition());
        if (way.horizontalDistanceSqr() < far * far) return;
        Vec3 flat = new Vec3(way.x, 0, way.z).normalize();
        Eyes.only(you).at(SHELF.of("coordinate_far").lifetime(21).scale((float) far / 24), you.getEyePosition().add(flat.scale(far)).add(0, far * .06, 0), Spells.yawOf(flat.scale(-1)));
    }

    // =========================
    // Invisible Hand
    // =========================

    /** The hand has closed at this tick. */
    public static final int HAND_GRIPS = 6;

    /** The Invisible Hand comes down on 'target' and holds it for 'ticks'. Its arm: handArm, again for as long as it holds. */
    public static void hand(Eyes eyes, LivingEntity who, LivingEntity target, int ticks, String tag) {
        float size = .7f * bodySize(target);
        eyes.on(SHELF.of("hand").scale(size).lifetime(ticks).fade(2, 5).tag(tag).key(0, pose().frame(0).up(1.6f).alpha(.2f)).key(HAND_GRIPS, pose().frame(2).up(0f).alpha(1f), Ease.IN),
                target, new Vec3(0, target.getBbHeight() * .5, 0), Eyes.facingYaw(target, who));
        handArm(eyes, DoorLook.hand(who, eyes), chest(target), 10);
        eyes.later(HAND_GRIPS, () -> eyes.burst(dust(Authority.SPACE), chest(target), 12, .04, .14));
        DoorSounds.play(eyes, chest(target), "hand", 1f, 1f);
    }

    /** A thing comes to you: the hand closes round it and flies. */
    public static void handFetches(Eyes eyes, Vec3 thing, Vec3 to) {
        Vec3 way = to.subtract(thing);
        eyes.at(SHELF.of("hand").scale(.35f).lifetime(14).fade(1, 4).key(0, pose().frame(0)).key(3, pose().frame(2)).key(12, pose().forward((float) way.horizontalDistance()).up((float) way.y), Ease.IN_OUT), thing, yaw(thing, to));
        DoorSounds.play(eyes, thing, "hand", .6f, 1.4f);
    }

    public static void handArm(Eyes eyes, Vec3 from, Vec3 to, int ticks) {
        eyes.between(SHELF.still("hand_arm", 0, ticks), from, to);
    }

    /** It throws what it holds along 'way': five fingers of light rake forward. */
    public static void handThrows(Eyes eyes, LivingEntity target, Vec3 way, String tag) {
        eyes.clear(target, tag);
        eyes.facing(SHELF.run("hand_strikes", 10).scale(bodySize(target)), chest(target), way);
        eyes.cone(dust(Authority.SPACE), chest(target), way, 40, 12, .1, .35);
        DoorSounds.play(eyes, chest(target), "hand_throws", 1f, 1f);
    }

    // =========================
    // Exile
    // =========================

    /** The Doors of Exile. The id is the last part of the model exile_ and of the icon exile_. */
    public enum ExileDoor {
        STORM("storm", "The storm"), FROZEN_SEA("frozen_sea", "The frozen sea"), WAR("war", "The war"), DARKNESS("darkness", "The darkness"), MEADOW("meadow", "The meadow"), TREASURY("treasury", "The treasury");

        public final String id, title;

        ExileDoor(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** It falls through the Door at this tick: take it out of the world then. */
    public static final int EXILED = 26;
    /** The Door it went through stands this far behind it. */
    public static final double EXILE_BEHIND = 1.3;

    /** Exile: Doors of every kind stack up round the target, one of them opens behind it, and it falls in. 'yaw' is the way from you to it. */
    public static void exile(Eyes eyes, LivingEntity target, float yaw, ExileDoor door) {
        Vec3 at = target.position();
        float size = Math.max(1, bodySize(target));
        ExileDoor[] all = ExileDoor.values();
        for (int i = 0; i < all.length; i++) {
            if (all[i] == door) continue;
            float around = yaw + 60 * (i + 1);
            eyes.at(SHELF.still("exile_" + all[i].id, 0, EXILED - 4).scale(size * .85f).delay(i * 2).during(0, 0, pose().up(5f)).during(0, 5, pose().up(0f), Ease.OUT_BOUNCE), at.add(ahead(around, 2.6 * size)), around + 180f);
        }
        Vec3 behind = at.add(ahead(yaw, EXILE_BEHIND * size));
        eyes.at(SHELF.of("exile_" + door.id).scale(size).lifetime(EXILED + 18).fade(3, 6).key(0, pose().frame(0)).key(14, pose().frame(0)).key(20, pose().frame(3), Ease.OUT).key(EXILED + 4, pose().frame(3)).key(EXILED + 10, pose().frame(0), Ease.IN), behind, yaw + 180f);
        eyes.later(18, () -> eyes.at(SHELF.living("exile_throw", 10, 3).scale(size), behind.add(0, 1.1 * size, 0), yaw + 180f));
        eyes.later(EXILED, () -> eyes.burst(stars(Authority.SPACE), behind.add(0, 1.1 * size, 0), 16, .04, .16));
        DoorSounds.play(eyes, at.add(0, 1, 0), "exile", 1.4f, 1f);
    }

    /** Over the Door it went through: a dial of twelve small doors that shut one after the other while the time runs. */
    public static void exileClock(Eyes eyes, Vec3 door, float yaw, int ticks, String tag) {
        eyes.at(SHELF.of("exiled").lifetime(ticks).fade(4, 4).loops(ticks / 13f).tag(tag), door.add(0, 3.4, 0), yaw);
    }

    /** The same Door spits it out again. */
    public static void exileBack(Eyes eyes, Vec3 at, float yaw, ExileDoor door, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.opens("exile_" + door.id, 4, 24), at, yaw);
        eyes.cone(dust(Authority.SPACE), at.add(0, 1, 0), ahead(yaw, 1), 50, 16, .1, .3);
        if (door == ExileDoor.FROZEN_SEA) eyes.cone(FLAKE, at.add(0, 1, 0), ahead(yaw, 1), 60, 18, .06, .22);
        if (door == ExileDoor.TREASURY) eyes.cone(GOLD, at.add(0, 1, 0), ahead(yaw, 1), 60, 18, .06, .22);
        DoorSounds.play(eyes, at.add(0, 1, 0), "exile_back", 1.2f, 1f);
    }

    // =========================
    // Space Tearing
    // =========================

    /** It tears at this tick. */
    public static final int TEARS = 10;

    /** Space Tearing: space strains, then a rift gapes where the target is and drags in what is near, for 'ticks'. 'radius' is how far it drags. */
    public static void tears(Eyes eyes, Vec3 at, float yaw, double radius, int ticks, String tag) {
        eyes.at(SHELF.still("rift", 0, TEARS + 1), at, yaw);
        DoorSounds.play(eyes, at, "rift_strains", 1f, 1f);
        eyes.later(TEARS, () -> {
            eyes.at(riftOpen(ticks).scale((float) radius / 3.2f).tag(tag), at, yaw);
            eyes.burst(CRACK.size(.3f), at, 20, .1, .35);
            DoorSounds.play(eyes, at, "rift", 1.6f, 1f);
        });
    }

    private static ModelFx riftOpen(int ticks) {
        return SHELF.of("rift").lifetime(ticks).fade(0, 2).key(0, pose().frame(1)).key(4, pose().frame(2), Ease.OUT).key(Math.max(5, ticks - 8), pose().frame(2)).key(ticks, pose().frame(3), Ease.IN);
    }

    /** While it gapes: what is near is drawn in. Again every 4 ticks. */
    public static void riftDrags(Eyes eyes, Vec3 at, double radius) {
        for (int i = 0; i < 6; i++) {
            Vec3 from = at.add(ahead(eyes.level().getRandom().nextFloat() * 360, radius)).add(0, eyes.level().getRandom().nextDouble() * 2 - 1, 0);
            eyes.particle(CRACK, from, at.subtract(from).scale(.12));
        }
    }

    /** Sequence 0: a cut of 64 blocks through everything. The crescent flies, a chasm of stars opens in the ground behind it. */
    public static void cut(Eyes eyes, Vec3 from, Vec3 way, double length, int ticks, String tag) {
        Vec3 flat = new Vec3(way.x, 0, way.z).normalize();
        int fly = (int) Math.clamp(length / 5, 4, 14);
        eyes.facing(SHELF.living("rift_flies", fly + 4, 2).scale(2.4f).fade(0, 4).key(fly, pose().forward((float) length)), from.add(0, 1, 0), flat);
        int pieces = (int) Math.clamp(length / 4, 1, 16);
        for (int i = 0; i < pieces; i++) {
            Vec3 at = from.add(flat.scale(4 * i));
            eyes.at(SHELF.comes("rift_ground", 6, ticks).delay(i * fly / pieces).tag(tag), at, Spells.yawOf(flat));
        }
        DoorSounds.play(eyes, from, "rift", 2f, .8f);
        eyes.later(fly / 2, () -> DoorSounds.play(eyes, from.add(flat.scale(length / 2)), "rift", 2f, .9f));
    }

    // =========================
    // Wander
    // =========================

    /** Where a Door can lead. The id is the last part of the model wander_ and of the icon wander_. */
    public enum Way {
        NETHER("nether", "The Nether"), END("end", "The End"), OVERWORLD("overworld", "The Overworld"), ASTRAL("astral", "The Astral World"), MIRROR("mirror", "The Mirror World"),
        UNDERWORLD("underworld", "The Underworld"), DREAM("dream", "Dreams"), COSMOS("cosmos", "The Cosmos"), HIGHER("higher", "A higher dimension");

        public final String id, title;

        Way(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** The gate is open from this tick on. */
    public static final int GATE_OPEN = 10;

    /** Wander: a gate to another world opens and stays for 'ticks'. 'yaw' is its front. */
    public static void wander(Eyes eyes, Vec3 at, float yaw, Way way, int ticks, String tag) {
        eyes.at(SHELF.comesAlive("wander_" + way.id, GATE_OPEN, 2, ticks, 8).tag(tag), at, yaw);
        eyes.about(stars(Authority.SPACE), at.add(0, 1.2, 0), 1.8, 2.2, 14);
        DoorSounds.play(eyes, at.add(0, 1, 0), "wander", 1f, 1f);
    }

    /** It shuts; or somebody has come back through it. */
    public static void wanderEnds(Eyes eyes, Vec3 at, float yaw, Way way, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.through("wander_" + way.id, 8, 2, 0), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "wander_back", .9f, 1f);
    }

    /** In the Astral World you are a body of starlight joined by fine lines, a silver cord at your back. */
    public static void astralSelf(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("astral_self", ticks, 16).scale(bodySize(who)).tag(tag), who, 0);
    }

    /** The Mirror World: your shape goes by behind a pane. 'yaw' is the front of the pane. */
    public static void mirrorPane(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("mirror_pane", ticks, 6).tag(tag), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "position", .6f, 1.6f);
    }

    /** The Underworld shows through the ground, 'radius' blocks round. */
    public static void underworld(Eyes eyes, Vec3 centre, double radius, int ticks, String tag) {
        float size = (float) radius / 1.5f;
        eyes.at(SHELF.living("underworld_ground", ticks, 6).scale(size, Math.min(3, size), size).fade(10, 14).tag(tag), centre, 0);
        eyes.about(SMOKE, centre.add(0, .5, 0), radius * 1.5, .6, 16);
        DoorSounds.play(eyes, centre, "ground_gives", 1.2f, .7f);
    }

    /** Somebody dead goes home: it sinks into the ground. */
    public static void sinksAway(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("underworld_ground", 24).scale(.6f * wideSize(who)), who.position(), 0);
        eyes.about(SMOKE, who.position().add(0, .4, 0), .9, .6, 8);
    }

    /** Dreams: a bubble with clouds and a small moon over whoever sleeps. */
    public static void dream(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.over(SHELF.living("dream_bubble", ticks, 12).scale(.55f * wideSize(who)).tag(tag), who, .5, null);
        DoorSounds.play(eyes, top(who), "conceptualization", .7f, .7f);
    }

    /** It lands, burning, 40 blocks lower. */
    public static void cosmosLands(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.run("planet_breaks", 18).scale(.7f), at, 0);
        eyes.burst(EMBER.size(.14f), at.add(0, .5, 0), 30, .1, .4);
        DoorSounds.play(eyes, at, "planet_strikes", 1.4f, 1.2f);
    }

    /** Starlight falls on whoever is made to wander (from Sequence 2): strewn over 'radius' blocks. */
    public static void starlightFalls(Eyes eyes, Vec3 centre, double radius) {
        for (int i = 0; i < 20; i++) {
            float yaw = i * 137.5f;
            Vec3 at = centre.add(ahead(yaw, radius * Math.sqrt((i + .5) / 20)));
            eyes.later(i % 10, () -> eyes.at(SHELF.living("drop", 14, 2).rotation(0, 90, 0).key(12, pose().up(-9f), Ease.IN), at.add(0, 10, 0), yaw));
        }
        DoorSounds.play(eyes, centre, "sky", 1.2f, 1.2f);
    }

    /** The gate for a whole crowd rises out of the ground where they are to walk. */
    public static void crowdGate(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comes("crowd", 24, ticks).tag(tag), at, yaw);
        DoorSounds.play(eyes, at.add(0, 2, 0), "crowd_gate", 1.6f, 1f);
    }

    // =========================
    // Nine Planets, Collapse
    // =========================

    /** The nine, in their order. Number 8 has the ring: the real one of a Sequence 1 mob stands before it. */
    public static final List<String> PLANETS = SHELF.set("planets").parts().stream().map(part -> part.entry().name()).toList();

    /** Nine Planets: they circle you on three rings of light, 'radius' blocks wide, for 'ticks'. */
    public static void ninePlanets(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        eyes.on(SHELF.still("planet_orbit", 0, ticks).scale((float) radius / 4).spin(.5f).tag(tag), who, new Vec3(0, 1.4, 0), 0);
        for (int i = 0; i < PLANETS.size(); i++) {
            double far = radius * (i % 3 == 0 ? .55 : i % 3 == 1 ? .78 : 1);
            float begins = i * 40, round = (i % 3 == 0 ? 2.6f : i % 3 == 1 ? 1.9f : 1.4f) * ticks;
            eyes.circling(SHELF.still(PLANETS.get(i), 0, ticks).spin(4).scale((float) Math.clamp(radius / 5, 1, 3)).tag(tag).fade(8, 8), who, new Vec3(0, 1.4 + (i % 3 - 1) * .7, 0), begins, (float) far, round, ticks);
        }
        eyes.ring(stars(Authority.SPACE), who.position().add(0, 1, 0), 1, 30, .2);
        DoorSounds.play(eyes, chest(who), "planets", 1.6f, 1f);
    }

    /** One stands behind each of your images: a planet on somebody, over the shoulder. */
    public static void planetBehind(Eyes eyes, LivingEntity image, int which, int ticks, String tag) {
        eyes.worn(SHELF.still(PLANETS.get(Math.floorMod(which, 9)), 0, ticks).spin(4).scale(1.6f).tag(tag).key(0, pose().forward(-1.6f)), image, 2.2);
    }

    /** A blow destroys one of the nine. */
    public static void planetLost(Eyes eyes, LivingEntity image, String tag) {
        eyes.clear(image, tag);
        eyes.at(SHELF.run("planet_breaks", 16).scale(.35f), image.position().add(0, 1.6, 0), 0);
        eyes.burst(stars(Authority.SPACE), image.position().add(0, 1.6, 0), 14, .06, .22);
        DoorSounds.play(eyes, image.position(), "planet_strikes", .6f, 1.6f);
    }

    /** The planet strikes at this tick. */
    public static final int PLANET_STRIKES = 30;

    /** One of the planets falls on a spot, 'radius' blocks round. */
    public static void planetFalls(Eyes eyes, Vec3 at, int which, double radius) {
        float size = (float) radius / 2.6f;
        Vec3 from = at.add(-14, 42, -14);
        Vec3 way = at.subtract(from);
        eyes.at(SHELF.still(PLANETS.get(Math.floorMod(which, 9)), 0, PLANET_STRIKES + 1).spin(9).scale(size).fade(4, 0).key(PLANET_STRIKES, pose().forward((float) way.horizontalDistance()).up((float) way.y), Ease.IN), from, Spells.yawOf(way));
        eyes.at(SHELF.living("planet_falls", PLANET_STRIKES + 1, 2).scale(size).fade(4, 0).key(PLANET_STRIKES, pose().forward((float) way.horizontalDistance()).up((float) way.y), Ease.IN), from, Spells.yawOf(way));
        eyes.at(SHELF.still("arrival", 0, PLANET_STRIKES).scale((float) radius / 1.25f, 1, (float) radius / 1.25f), at.add(0, .05, 0), 0);
        DoorSounds.play(eyes, at, "planet_falls", 2f, 1f);
        eyes.later(PLANET_STRIKES, () -> {
            eyes.at(SHELF.run("planet_breaks", 30).scale((float) radius / 4), at, 0);
            eyes.burst(EMBER.size(.24f), at.add(0, 1, 0), 60, .15, .7);
            eyes.ring(SMOKE.size(1).endSize(2.4f), at.add(0, .4, 0), 2, 36, .4);
            DoorSounds.play(eyes, at, "planet_strikes", 3f, 1f);
        });
    }

    /** Two seconds after the gesture it falls in on itself: that is the blow. */
    public static final int COLLAPSES = 40;

    /** Collapse: a ball of space, 'radius' blocks round, closes over everything in it. */
    public static void collapse(Eyes eyes, Vec3 centre, double radius) {
        eyes.at(SHELF.of("closing_ball").scale((float) radius / 2.1f).lifetime(COLLAPSES + 6).fade(8, 4).spin(2f).key(0, pose().frame(0)).key(COLLAPSES, pose().frame(4), Ease.IN).key(COLLAPSES + 4, pose().frame(5), Ease.OUT), centre, 0);
        eyes.later(COLLAPSES - 21, () -> DoorSounds.play(eyes, centre, "collapse", 3f, 1f));
        for (int i = 0; i < 8; i++) eyes.later(i * 5, () -> riftDrags(eyes, centre, radius));
        eyes.later(COLLAPSES, () -> {
            eyes.burst(CRACK.size(.5f), centre, 40, .2, .8);
            eyes.ring(stars(Authority.SPACE).size(.3f), centre, .5, 40, .7);
        });
    }

    // =========================
    // Another World, Everywhere, Make Them Wander
    // =========================

    /** The rules. The id is the last part of the model rule_ and of the icon rule_. */
    public enum Rule {
        NO_WAY_OUT("No way out"), NO_DISTANCE("No distance"), NO_NAMES("No names"), NO_GROUND("No ground"), NO_HEALING("No healing"), NO_SECOND_TIME("No second time"), NO_LIGHT("No light"),
        NO_WEAPON("No weapon"), NO_HURRY("No hurry"), NO_END("No end");

        public final String id = name().toLowerCase(java.util.Locale.ROOT), title;

        Rule(String title) {
            this.title = title;
        }
    }

    /** The world stands at this tick. */
    public static final int WORLD_STANDS = 30;

    /** Another World: your kingdom's ring opens on the ground, night sky rises round it, its three rules hang over it, and one Door leads out. */
    public static void anotherWorld(Eyes eyes, Vec3 centre, double radius, List<Rule> rules, Vec3 wayOut, int ticks, String tag) {
        float size = (float) radius / 4.1f;
        eyes.at(SHELF.living("world_ring", ticks, 20).scale(size, 1, size).fade(16, 20).spin(.15f).tag(tag), centre.add(0, .04, 0), 0);
        eyes.ringOf(SHELF.comes("world_edge", WORLD_STANDS, ticks).scale(1, (float) Math.clamp(radius / 14, 1.2, 4), 1).tag(tag), centre, radius, 3 * (float) Math.max(1, radius / 20));
        for (int i = 0; i < rules.size(); i++) {
            Vec3 at = centre.add(ahead(120 * i, radius * .5)).add(0, 9 + radius * .1, 0);
            eyes.at(SHELF.living("rule_" + rules.get(i).id, ticks, 14).scale(4).delay(WORLD_STANDS + 10 * i).fade(12, 12).tag(tag), at, 120 * i + 180);
            eyes.later(WORLD_STANDS + 10 * i, () -> DoorSounds.play(eyes, at, "rule", 2f, 1f));
        }
        if (wayOut != null) eyes.at(SHELF.still("world_door", 0, ticks).delay(WORLD_STANDS).tag(tag), wayOut, yaw(wayOut, centre));
        eyes.ring(STAR.size(.4f), centre.add(0, 1, 0), radius * .3, 60, radius * .02);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "another_world", 4f, 1f);
    }

    /** Somebody has found the Door out. */
    public static void worldDoorOpens(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.opens("world_door", 6, 30), at, yaw);
        DoorSounds.play(eyes, at.add(0, 1, 0), "door_opens", 1f, .9f);
    }

    public static void worldEnds(Eyes eyes, Vec3 centre, double radius, String tag) {
        eyes.clear(centre, tag);
        eyes.at(SHELF.run("sky_tears", 36).scale((float) radius / 4.4f, (float) Math.min(5, radius / 4.4), (float) radius / 4.4f), centre, 0);
        eyes.about(STAR.size(.3f), centre.add(0, 5, 0), radius * 1.2, 9, 50);
        DoorSounds.play(eyes, centre.add(0, 2, 0), "world_ends", 3f, 1f);
    }

    /** Everywhere: you at every place at once, for 'ticks'. At your own body; and everywhereAt beside every enemy. */
    public static void everywhere(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.on(SHELF.comesAlive("everywhere", 10, 1, ticks, 12).spin(.8f).tag(tag), who, Vec3.ZERO, 0);
        eyes.ring(stars(Authority.SPACE), who.position().add(0, 1, 0), .6, 40, .5);
        DoorSounds.play(eyes, chest(who), "everywhere", 2f, 1f);
    }

    public static void everywhereAt(Eyes eyes, LivingEntity enemy, int ticks, String tag) {
        eyes.on(SHELF.living("twin", ticks, 14).tag(tag).key(0, pose().forward(-1.4f)), enemy, Vec3.ZERO, enemy.getYRot());
        eyes.about(stars(Authority.SPACE), enemy.position().add(0, 1, 0), 2, 1.8, 6);
    }
}
