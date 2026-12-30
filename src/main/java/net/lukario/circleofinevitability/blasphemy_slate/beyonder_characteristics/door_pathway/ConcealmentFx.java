package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 6: Concealment and Conceptualization. Whatever only some may see takes Eyes.only(...): the seam of a hidden place, its Door, the mark on a secret, the
 * shell of a transfigured body. Visual only.
 */
public final class ConcealmentFx {

    private ConcealmentFx() {}

    // =========================
    // Conceal a Place
    // =========================

    /** The place is gone for everybody else at this tick. */
    public static final int CONCEALED = 16;

    /** A dome of gauze comes down over the place and an eye shuts at its top. After it only those who know see anything: placeEdge, hiddenDoor. */
    public static void concealPlace(Eyes eyes, Vec3 centre, double radius) {
        float size = (float) radius / 2.1f;
        eyes.at(SHELF.run("veil_falls", CONCEALED + 6).scale(size), centre, 0);
        eyes.later(CONCEALED - 6, () -> shuts(eyes, centre.add(0, Math.max(2.6, radius * .6), 0), Math.clamp((float) radius / 5, 1, 4)));
        eyes.ring(dust(Authority.CONCEALMENT), centre.add(0, .3, 0), radius, (int) Math.clamp(radius * 5, 16, 80), -.06);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "conceal", 1.4f, 1f);
    }

    /** A great closed eye shuts over whatever is hidden from now on; it is seen from every side. */
    public static void shuts(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("shut_eye", 16).scale(size).spin(7), at, 0);
        eyes.burst(stars(Authority.CONCEALMENT), at, 8, .03, .1);
    }

    /** The edge of the hidden half, sewn with silver thread, only for those who know. Again before 'ticks' are over, or once for all of it. */
    public static void placeEdge(Eyes who, Vec3 centre, double radius, int ticks, String tag) {
        for (int row = 0; row < 3; row++) who.ringOf(SHELF.living("seam", ticks, 12).tag(tag), centre.add(0, .7 + row * 1.1, 0), radius, 2);
    }

    /** The one Door that leads in and out, only for those who know: half a Door that belongs to no wall. */
    public static void hiddenDoor(Eyes who, Vec3 at, float yaw, int ticks, String tag) {
        who.at(SHELF.still("half_door", 0, ticks).fade(8, 8).tag(tag), at, yaw);
        DoorSounds.play(who, at.add(0, 1, 0), "concealment", .8f, 1f);
    }

    /** It opens (step through at tick 6) and shuts again. */
    public static void hiddenDoorOpens(Eyes who, Vec3 at, float yaw, int left, String tag) {
        who.clear(at, tag);
        who.at(SHELF.of("half_door").lifetime(Math.max(26, left)).fade(0, 8).tag(tag).key(6, pose().frame(3), Ease.OUT).key(16, pose().frame(3)).key(24, pose().frame(0), Ease.IN), at, yaw);
        DoorSounds.play(who, at.add(0, 1, 0), "door_opens", .6f, 1.2f);
    }

    /** Somebody has seen through it, or the time is up: the hidden half shatters like a ball of dark glass. */
    public static void revealed(Eyes eyes, Vec3 centre, double radius) {
        eyes.at(SHELF.run("room_breaks", 26).scale((float) radius / 1.5f * .8f), centre, 0);
        eyes.burst(CRACK.size(.3f).color(0xFF8A8CE8), centre.add(0, 1.5, 0), 30, .12, .4);
        DoorSounds.play(eyes, centre.add(0, 1, 0), "revealed", 1.4f, 1f);
    }

    // =========================
    // Concealed Room, Keep a Secret, Strike Out a Name
    // =========================

    /** A round window in the wall of the Concealed Room (from Sequence 3): behind it the picture of what is out there is the ability's own. */
    public static void window(Eyes who, Vec3 at, float yaw, int ticks, String tag) {
        who.at(SHELF.still("window", 0, ticks).tag(tag), at, yaw);
    }

    /** Keep a Secret: a crystal ball shatters in your hand, an eye shuts over whoever is a secret now. */
    public static void secret(Eyes eyes, LivingEntity caster, Entity kept) {
        eyes.at(SHELF.run("room_breaks", 14).scale(.12f), hand(caster, eyes), caster.getYRot());
        eyes.over(SHELF.run("shut_eye", 24).scale(.9f * wideSize(kept)), kept, .7, null);
        eyes.about(dust(Authority.CONCEALMENT), chest(kept), .8, 1, 14);
        DoorSounds.play(eyes, chest(caster), "secret", 1f, 1f);
    }

    /** The mark over a secret of yours, which only you see: again every 20 ticks. */
    public static void secretMark(ServerPlayer owner, Entity kept) {
        Eyes.only(owner).over(SHELF.still("secret", 0, 21).swings(10).scale(.7f), kept, .5, owner);
    }

    /** From Sequence 2 a dome of dark glass stands round you. */
    public static void secretDome(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.on(SHELF.still("room_breaks", 0, ticks).scale(1.1f * bodySize(who)).tag(tag), who, Vec3.ZERO, 0);
    }

    /** The name is gone at this tick. */
    public static final int NAME_GONE = 14;

    /** Strike Out a Name: a line of ink goes through a name over its head, and the letters fall to dust. */
    public static void strikeName(Eyes eyes, LivingEntity target, Entity caster, int ticks, String tag) {
        eyes.over(SHELF.run("name_struck", 24).scale(1.3f * wideSize(target)), target, .5, caster);
        eyes.later(NAME_GONE, () -> {
            eyes.burst(INK_DROP, top(target).add(0, .7, 0), 16, .04, .14);
            eyes.onHead(SHELF.living("forgotten", ticks, 10).tag(tag), target, -.5);
        });
        DoorSounds.play(eyes, top(target), "name_struck", 1.2f, 1f);
    }

    // =========================
    // Transfiguration
    // =========================

    /** The Doors have shut round the body: change what stands there at this tick. */
    public static final int CHANGED = 9;

    /** Transfiguration: two Doors shut round the body from both sides, and when they open somebody else stands there. */
    public static void transfiguration(Eyes eyes, LivingEntity who) {
        float size = bodySize(who);
        eyes.worn(SHELF.run("transfigures", 22).scale(size), who, 0);
        eyes.later(CHANGED, () -> eyes.burst(stars(Authority.CONCEPTUALIZATION), chest(who), 16, .05, .18));
        DoorSounds.play(eyes, chest(who), "transfigure", 1f, 1f);
    }

    /** The second skin round a true shape, for those who see through it. */
    public static void shell(Eyes who, LivingEntity target, int ticks, String tag) {
        who.worn(SHELF.living("shell", ticks, 8).scale(bodySize(target)).tag(tag), target, 0);
    }

    /** You are a Door, and behind it is another one: 'left' of them stand round you, one within the other (6 are drawn at most). */
    public static void doorsWithinDoors(Eyes eyes, LivingEntity who, int sequence, int left, int ticks, String tag) {
        eyes.clear(who, tag);
        int drawn = Math.clamp(left, 0, 6);
        for (int i = 0; i < drawn; i++) {
            float around = 360f * i / drawn;
            eyes.on(SHELF.still(DoorsFx.standing(sequence, i), 0, ticks).fade(2, 2).scale(.8f * bodySize(who)).tag(tag).key(0, pose().forward(.55f + .12f * i)), who, Vec3.ZERO, around);
        }
    }

    /** One of them breaks instead of you. 'from' is where the blow came from. */
    public static void layerBreaks(Eyes eyes, LivingEntity who, int sequence, Vec3 from) {
        float yaw = yaw(who.position(), from);
        eyes.at(DoorsFx.broken(DoorsFx.standing(sequence, 0), 16).scale(.8f * bodySize(who)), who.position().add(ahead(yaw, .8)), yaw);
        eyes.cone(SPLINTER, chest(who), ahead(yaw, 1), 70, 12, .08, .25);
        DoorSounds.play(eyes, chest(who), "layer_breaks", 1f, 1f);
    }

    // =========================
    // Worms of Star, Star Charm
    // =========================

    /** A blow that would kill you scatters your worms. */
    public static void worms(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("worm_swarm", 34).scale(bodySize(who)), who.position(), who.getYRot());
        eyes.burst(WORM, chest(who), 26, .06, .22);
        DoorSounds.play(eyes, chest(who), "worms", 1.2f, 1f);
    }

    /** You stand again at this tick after wormsGather. */
    public static final int GATHERED = 24;

    /** They crawl together at a standing Door and are you again. */
    public static void wormsGather(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.back("worm_swarm", GATHERED + 4), at, yaw);
        eyes.ring(WORM, at.add(0, .3, 0), 2.4, 18, -.09);
        DoorSounds.play(eyes, at.add(0, 1, 0), "worms_gather", 1.2f, 1f);
    }

    /** One worm crawls off from a spot, towards 'to'. */
    public static void worm(Eyes eyes, Vec3 from, Vec3 to, int ticks) {
        double far = to.subtract(from).horizontalDistance();
        eyes.at(SHELF.turning("star_worm", ticks, 3).key(ticks, pose().forward((float) far).up((float) (to.y - from.y))), from, yaw(from, to));
    }

    /** Star Charm: two of your worms go into a drop of glass, and the page with them. */
    public static void charmMade(Eyes eyes, LivingEntity who) {
        Vec3 at = who.position().add(who.getLookAngle().multiply(1, 0, 1).normalize().scale(1)).add(0, who.getBbHeight() * .62, 0);
        eyes.at(SHELF.still("charm", 0, 34).scale(.6f).during(0, 0, pose().scale(.1f)).during(4, 14, pose().scale(1f), Ease.OUT_BACK), at, who.getYRot() + 180f);
        for (int side = -1; side <= 1; side += 2) worm(eyes, at.add(ahead(who.getYRot() + 90 * side, 1)).add(0, -.3, 0), at, 12);
        eyes.later(12, () -> eyes.burst(WORM, at, 8, .03, .1));
        DoorSounds.play(eyes, at, "charm", 1f, 1f);
    }

    /** It is spent: the drop bursts and its light lifts whoever used it. Let the power loose at tick 6. */
    public static void charmBurns(Eyes eyes, LivingEntity who) {
        eyes.on(SHELF.run("charm_burns", 18), who, Vec3.ZERO, who.getYRot());
        eyes.burst(GOLD, chest(who), 16, .05, .18);
        DoorSounds.play(eyes, chest(who), "conceptualization", 1f, 1.4f);
    }

    /** A star arrow lands: its light breaks open there. */
    public static void flownThroughAt(Eyes eyes, Vec3 at) {
        eyes.burst(GOLD, at, 16, .05, .2);
        eyes.burst(stars(Authority.CONCEPTUALIZATION), at, 12, .05, .2);
        DoorSounds.play(eyes, at, "charm", 1f, 1.3f);
    }

    // =========================
    // Turn into a Toy
    // =========================

    /** It is small at this tick. */
    public static final int TOY = 14;

    /** Turn into a Toy: rings of tin close round it from above and below, a burst of coloured light. */
    public static void toy(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("turned_toy", 22).scale(bodySize(target)), target.position(), target.getYRot());
        eyes.later(TOY, () -> eyes.burst(stars(Authority.CONCEPTUALIZATION), chest(target), 20, .06, .24));
        DoorSounds.play(eyes, chest(target), "toy", 1.2f, 1f);
    }

    /** The seams of a toy round a body, and the key that turns at its back. Show it when it already is small. */
    public static void toyLook(Eyes eyes, LivingEntity target, int ticks, String tag) {
        float size = target.getBbHeight() / 1.8f;
        eyes.worn(SHELF.still("toy_seams", 0, ticks).scale(size).tag(tag), target, 0);
        eyes.worn(SHELF.laps("toy_key", ticks, 5).scale(size * 1.3f).tag(tag).key(0, pose().forward(-.27f * size)), target, target.getBbHeight() * .62);
    }

    /** It is wound up and fights for you. */
    public static void toyWinds(Eyes eyes, LivingEntity toy) {
        eyes.burst(GOLD, chest(toy), 8, .02, .08);
        DoorSounds.play(eyes, chest(toy), "toy_winds", .8f, 1f);
    }

    /** A place goes into a snow globe at this tick after placeIntoGlobe. */
    public static final int INTO_GLOBE = 20;

    /** Everything within 'radius' shrinks into a snow globe that comes to your hand. */
    public static void placeIntoGlobe(Eyes eyes, Vec3 centre, double radius, LivingEntity caster) {
        eyes.at(SHELF.of("closing_ball").scale((float) radius / 2.1f).lifetime(INTO_GLOBE + 4).fade(4, 4).key(INTO_GLOBE, pose().frame(4), Ease.IN), centre, 0);
        eyes.ring(FLAKE.size(.2f), centre.add(0, 1, 0), radius, (int) Math.clamp(radius * 4, 16, 80), -radius * .03);
        eyes.later(INTO_GLOBE, () -> globe(eyes, hand(caster, eyes).add(0, -.1, 0), 30, null));
        DoorSounds.play(eyes, centre, "snow_globe", 1.6f, 1f);
    }

    /** The snow globe, standing somewhere. */
    public static void globe(Eyes eyes, Vec3 at, int ticks, String tag) {
        var fx = SHELF.living("snow_globe", ticks, 14).scale(.6f).fade(4, 6);
        eyes.at(tag == null ? fx : fx.tag(tag), at, 0);
    }

    // =========================
    // Symbolization, Conceptualize
    // =========================

    /** The four symbols. The id is the last part of the model symbol_ and of the icon symbol_. */
    public enum Symbol {
        WANDERING("wandering", "Wandering"), PASSAGE("passage", "Astral Passage"), KEY("key", "Key"), DOOR("door", "Door");

        public final String id, title;

        Symbol(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** Symbolization: for 'ticks' this symbol is what is seen of you. Call it again with the next one, it takes the last one away. */
    public static void symbolization(Eyes eyes, LivingEntity who, Symbol symbol, int ticks, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.living("symbol_" + symbol.id, ticks, 6).scale(bodySize(who)).fade(3, 4).tag(tag), who, 0);
        eyes.burst(stars(Authority.CONCEPTUALIZATION), chest(who), 10, .03, .12);
        DoorSounds.play(eyes, chest(who), "symbol", 1f, 1f);
    }

    /** You have flown through an enemy. */
    public static void flownThrough(Eyes eyes, LivingEntity enemy, Vec3 way) {
        eyes.cone(stars(Authority.CONCEPTUALIZATION), chest(enemy), way, 40, 10, .08, .25);
        DoorSounds.play(eyes, chest(enemy), "conceptualization", .7f, 1.2f);
    }

    /** Conceptualize yourself: a Door of seven stars stands where you were. */
    public static void conceptSelf(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("concept_self", ticks, 10).scale(bodySize(who)).fade(8, 10).tag(tag), who, 0);
        eyes.ring(stars(Authority.CONCEPTUALIZATION), chest(who), .5, 30, .16);
        DoorSounds.play(eyes, chest(who), "concept", 1.4f, 1f);
    }

    /** They are only signs at this tick. */
    public static final int CONCEPTS = 12;

    /** Conceptualize them: the lines between the stars of every body are cut, and what is left of all of them drifts together into one cluster. */
    public static void conceptThem(Eyes eyes, Collection<? extends LivingEntity> targets, Vec3 cluster, int ticks, String tag) {
        for (LivingEntity one : targets) {
            Vec3 at = one.position();
            Vec3 way = cluster.subtract(at);
            eyes.at(SHELF.run("concept_strikes", 18).scale(bodySize(one)), at, one.getYRot());
            eyes.at(SHELF.living("concept", 34, 8).delay(CONCEPTS).fade(3, 6).scale(.8f * bodySize(one)).key(30, pose().forward((float) way.horizontalDistance()).up((float) way.y), Ease.IN_OUT), at, yaw(at, cluster));
            DoorSounds.play(eyes, chest(one), "conceptualization", 1f, 1f);
        }
        eyes.at(SHELF.living("concept", ticks, 10).delay(CONCEPTS + 24).scale(1.6f).spin(1).fade(10, 8).tag(tag), cluster, 0);
        eyes.later(CONCEPTS + 24, () -> DoorSounds.play(eyes, cluster, "concept", 1.2f, .8f));
    }

    /** Whoever cannot be spoken of: a word about them falls apart in the air. */
    public static void unspeakable(Eyes eyes, LivingEntity speaker) {
        Vec3 mouth = speaker.getEyePosition().add(speaker.getLookAngle().scale(.7));
        eyes.facing(SHELF.run("name_struck", 20).scale(.4f), mouth, speaker.getLookAngle().scale(-1));
        DoorSounds.play(eyes, mouth, "concealment", 1f, 1.1f);
    }
}
