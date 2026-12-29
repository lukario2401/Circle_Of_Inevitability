package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorLook.*;

/**
 * Key 3: Position. The Crystal Ball and its answers, Interference, Dimension Sight, the Star Key, Exchange, Same Place, Lost, and position in Time, in
 * Destiny and of the Mind. (Slam the Door is in DoorsFx.) Visual only.
 */
public final class PositionFx {

    private PositionFx() {}

    // =========================
    // The Crystal Ball
    // =========================

    /** You ask: the ball hangs before you for as long as it takes. */
    public static void crystalBall(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.at(SHELF.living("crystal_ball", ticks, 6).scale(.6f).tag(tag).during(0, 6, pose().up(.12f), Ease.OUT), ballSpot(who), who.getYRot() + 180f);
        eyes.about(DUST, ballSpot(who).add(0, .4, 0), .8, .6, 8);
        DoorSounds.play(eyes, ballSpot(who), "ball", .9f, 1f);
    }

    private static Vec3 ballSpot(LivingEntity who) {
        return who.position().add(ahead(who.getYRot(), 1.5)).add(0, who.getBbHeight() * .42, 0);
    }

    /** It answers: a shaft of stars rises out of it and opens. */
    public static void ballAnswers(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("crystal_answers", 26).scale(.6f), ballSpot(who).add(0, .12, 0), who.getYRot() + 180f);
        eyes.burst(stars(Authority.POSITION), ballSpot(who).add(0, .8, 0), 10, .03, .12);
        DoorSounds.play(eyes, ballSpot(who), "ball_answers", 1f, 1f);
    }

    /** The stars show nothing, or what you ask for has a secret. */
    public static void ballSilent(Eyes eyes, LivingEntity who) {
        eyes.about(SMOKE.size(.12f).endSize(.4f), ballSpot(who).add(0, .4, 0), .5, .4, 8);
        DoorSounds.play(eyes, ballSpot(who), "ball_silent", .9f, 1f);
    }

    /** From Sequence 2 no ball is needed: the stars themselves stand round you and answer at once. */
    public static void skyAnswers(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.on(SHELF.living("sky_answers", ticks, 10).spin(.6f).tag(tag), who, Vec3.ZERO, 0);
        DoorSounds.play(eyes, chest(who), "ball_answers", 1f, .9f);
    }

    /** Where is it? A line of stars on the ground leads there, piece after piece (40 at most). Only for you: Eyes.only(you), again every 'ticks'. */
    public static void trail(Eyes eyes, Vec3 from, Vec3 to, int ticks, String tag) {
        eyes.along(SHELF.laps("star_trail", ticks, 4).fade(0, 4).tag(tag), 4, from, to);
    }

    /** Here it is. */
    public static void trailEnd(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.living("trail_end", ticks, 8).tag(tag), at, 0);
        eyes.ring(stars(Authority.POSITION), at.add(0, .3, 0), .4, 14, .08);
        DoorSounds.play(eyes, at, "position", 1f, 1f);
    }

    /** It shows through walls: a small pin over whoever's Position lock is open, only for you. Show it again every 20 ticks. */
    public static void pin(ServerPlayer you, Entity who) {
        Eyes.only(you).over(SHELF.of("pin").lifetime(21).spin(4f), who, .75, you);
    }

    /** Is it who it says it is? Two silhouettes slide over each other; where they do not fit red light stands out. 'yaw' is their front. */
    public static void silhouettes(Eyes eyes, Vec3 at, float yaw, boolean same) {
        eyes.at(SHELF.of("silhouettes").lifetime(same ? 44 : 24).fade(3, same ? 8 : 1).key(18, pose().frame(2), Ease.IN_OUT), at, yaw);
        eyes.later(18, () -> {
            if (!same) eyes.at(SHELF.still("silhouettes_differ", 0, 30).key(8, pose().frame(1), Ease.OUT), at, yaw);
            if (same) DoorSounds.play(eyes, at.add(0, 1, 0), "position", 1f, 1f);
            else DoorSounds.play(eyes, at.add(0, 1, 0), "found_out", 1f, .9f);
        });
    }

    /** What will it do next? The way its blow will go, one second early. Again for every blow. */
    public static void blowAhead(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("blow_ahead", 20).scale(bodySize(who)), who, 0);
    }

    /** ...and the way a shot will take, or a blow that Premonition feels (Sequence 2). */
    public static void shotAhead(Eyes eyes, Vec3 from, Vec3 to, int ticks) {
        eyes.along(SHELF.still("shot_ahead", 0, ticks), 1, from, to);
    }

    /** What happened here? A ring of dim signs that light up one after the other. */
    public static void happenedHere(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.comes("happened_here", 40, 80), at, 0);
        DoorSounds.play(eyes, at, "where_was", .9f, 1f);
    }

    // =========================
    // Interference
    // =========================

    /** Interference: stars on crossed orbits round the body, arrows that disagree. */
    public static void interference(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("interference", ticks, 10).scale(bodySize(who)).tag(tag), who, 0);
        DoorSounds.play(eyes, chest(who), "interference", 1f, 1f);
    }

    public static void interferenceEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.burst(stars(Authority.POSITION), chest(who), 8, .04, .12);
    }

    /** Somebody or something that asked the stars about you gets a wrong answer: they point somewhere else. */
    public static void misled(Eyes eyes, Vec3 at) {
        eyes.burst(stars(Authority.POSITION), at, 6, .06, .16);
        DoorSounds.play(eyes, at, "interference", .5f, 1.4f);
    }

    /** The false trail of Sequence 4: a signpost whose arms all point elsewhere. */
    public static void signpost(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("signpost", 0, ticks).tag(tag).key(0, pose().scale(.2f)).key(6, pose().scale(1f), Ease.OUT_BACK), at, yaw);
        DoorSounds.play(eyes, at, "coordinate", .8f, 1.2f);
    }

    /** Sequence 1: whoever looks for you is found. An eye opens over their head and a pin of light goes through it. */
    public static void foundOut(Eyes eyes, LivingEntity who, Entity viewer) {
        eyes.over(SHELF.run("found_out", 30).scale(wideSize(who)), who, .5, viewer);
        DoorSounds.play(eyes, top(who), "found_out", 1f, 1f);
    }

    // =========================
    // Dimension Sight, Star Key
    // =========================

    /** The veil is open from this tick on. */
    public static final int VEIL_OPEN = 12;

    /** Dimension Sight: a round veil opens on another place. 'yaw' is its front: towards you. */
    public static void veil(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.opens("veil", VEIL_OPEN, ticks).tag(tag), at, yaw);
        eyes.ring(stars(Authority.POSITION), at.add(0, 1.4, 0), .4, 16, .08);
        DoorSounds.play(eyes, at.add(0, 1.4, 0), "veil", 1f, 1f);
    }

    /** Something flies through it, or is pulled out of the picture. */
    public static void throughVeil(Eyes eyes, Vec3 at) {
        eyes.burst(stars(Authority.POSITION), at, 8, .04, .14);
        DoorSounds.play(eyes, at, "step_through", .8f, 1.2f);
    }

    /** The key is whole and points at this tick. */
    public static final int KEY_POINTS = 18;

    /** The Star Key: stars shift out of their places, join up to a key and point along 'way'. */
    public static void starKey(Eyes eyes, LivingEntity who, Vec3 way, int ticks, String tag) {
        Vec3 at = who.getEyePosition().add(who.getLookAngle().scale(2.2)).add(0, .2, 0);
        eyes.facing(SHELF.of("star_key").scale(.7f).lifetime(ticks).fade(3, 8).tag(tag).key(0, pose().frame(0).spin(-90f)).key(KEY_POINTS, pose().frame(3).spin(0f), Ease.IN_OUT), at, way);
        eyes.about(stars(Authority.POSITION), at, 3, 1.6, 12);
        DoorSounds.play(eyes, at, "star_key", 1.1f, 1f);
        eyes.later(KEY_POINTS, () -> DoorSounds.play(eyes, at, "star_key_strikes", .9f, 1f));
    }

    // =========================
    // Exchange, Same Place, Lost
    // =========================

    /** They change places at this tick. */
    public static final int EXCHANGED = 6;

    /** Exchange: two threads cross between the two and pull tight. */
    public static void exchange(Eyes eyes, Entity one, Entity other) {
        threads(eyes, one.position(), one.getBbHeight(), other.position(), other.getBbHeight());
        for (Entity body : List.of(one, other)) eyes.worn(mark(), body, 0);                          // whoever changes places does not have the ring before their eyes
    }

    public static void exchange(Eyes eyes, Vec3 one, double high, Vec3 other, double otherHigh) {
        threads(eyes, one, high, other, otherHigh);
        for (Vec3 at : List.of(one, other)) eyes.at(mark(), at, 0);
    }

    private static ModelFx mark() {
        return SHELF.still("exchange_mark", 0, 14).spin(14);
    }

    private static void threads(Eyes eyes, Vec3 one, double high, Vec3 other, double otherHigh) {
        eyes.between(SHELF.run("exchange_threads", 12), one.add(0, high * .5, 0), other.add(0, otherHigh * .5, 0));
        eyes.later(EXCHANGED, () -> {
            for (Vec3 at : List.of(one, other)) eyes.about(stars(Authority.POSITION), at.add(0, .9, 0), .9, 1.7, 8);
        });
        DoorSounds.play(eyes, one, "exchange", 1f, 1f);
        DoorSounds.play(eyes, other, "exchange", 1f, 1.05f);
    }

    /** They are in one place at this tick: that is the blow. */
    public static final int ONE_PLACE = 8;

    /** Same Place: two shapes run into each other at 'at', and light breaks out where both would be. 'yaw' is the way from the one to the other. */
    public static void samePlace(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.of("same_place").scale(.8f).lifetime(22).fade(1, 6).key(0, pose().frame(0)).key(ONE_PLACE, pose().frame(2), Ease.IN).key(18, pose().frame(4), Ease.OUT), at, yaw);
        eyes.later(ONE_PLACE, () -> eyes.burst(stars(Authority.POSITION), at.add(0, 1, 0), 24, .1, .4));
        DoorSounds.play(eyes, at.add(0, 1, 0), "same_place", 1.4f, 1f);
    }

    /** Lost: a compass without a north over the head; its needle turns and does not stop. */
    public static void lost(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.over(SHELF.turning("lost", ticks, 4).scale(wideSize(target)).tag(tag), target, .75, null);
        eyes.about(stars(Authority.POSITION), top(target), 1, .6, 6);
        DoorSounds.play(eyes, top(target), "lost", 1f, 1f);
    }

    // =========================
    // Time, Destiny, Mind
    // =========================

    /** How a shape of light stands: Somebody as they were or will be. */
    public enum Stance { STANDS, WALKS, STRIKES, FALLS }

    /** It is back where and how it was at this tick. */
    public static final int TURNED_BACK = 14;

    /** Where It Was: a dial round the body runs back, footsteps in the colour of old lamps lead to where it was ten seconds ago. */
    public static void whereItWas(Eyes eyes, LivingEntity who, Vec3 then, Stance stance) {
        Vec3 now = who.position();
        eyes.on(SHELF.run("turned_back", TURNED_BACK + 6).scale(bodySize(who)), who, new Vec3(0, who.getBbHeight() * .5, 0), who.getYRot());
        eyes.at(SHELF.still("self_yesterday", stance.ordinal(), TURNED_BACK + 8).scale(bodySize(who)), then, who.getYRot());
        if (now.distanceToSqr(then) > 1) eyes.along(SHELF.run("steps_yesterday", TURNED_BACK + 6), 4, then, now);
        eyes.later(TURNED_BACK, () -> eyes.burst(GOLD, then.add(0, 1, 0), 16, .04, .14));
        DoorSounds.play(eyes, now, "where_was", 1.2f, 1f);
        DoorSounds.play(eyes, then, "where_was", 1f, 1f);
    }

    /** Seconds until it stands there: at the last the ring of stars shuts. */
    public static final int ARRIVES_AFTER = 6;

    /** Where It Will Be: the mark on the spot where 'who' will stand in six seconds. One star goes out each second; steps of tomorrow lead there. */
    public static void whereItWillBe(Eyes eyes, LivingEntity who, Vec3 spot, float yaw, String tag) {
        eyes.at(SHELF.of("arrival").lifetime(ARRIVES_AFTER * 20 + 12).fade(4, 8).loops(20).tag(tag), spot, yaw);
        eyes.at(SHELF.still("self_tomorrow", 0, ARRIVES_AFTER * 20).scale(bodySize(who)).tag(tag).key(0, pose().alpha(.4f)).key(ARRIVES_AFTER * 20 - 10, pose().alpha(1f)), spot, yaw);
        if (who.distanceToSqr(spot) > 4) eyes.along(SHELF.living("steps_tomorrow", 60, 5).tag(tag), 4, spot, who.position());
        DoorSounds.play(eyes, spot, "where_will_be", 1.2f, 1f);
        for (int i = 1; i <= ARRIVES_AFTER; i++) eyes.later(i * 20, () -> DoorSounds.play(eyes, spot, "arrival_ticks", 1f, 1f));
    }

    /** It stands there. */
    public static void arrives(Eyes eyes, Vec3 spot, String tag) {
        eyes.clear(spot, tag);
        eyes.at(SHELF.still("arrival", 6, 14), spot, 0);
        eyes.ring(stars(Authority.POSITION), spot.add(0, .2, 0), 1.2, 20, -.08);
        DoorSounds.play(eyes, spot, "all_open", .8f, 1.2f);
    }

    /** The Crystal Ball of Sequence 0 answers for tomorrow: a shape of light where somebody will stand in three seconds. Again every 5 ticks, only for you. */
    public static void tomorrow(Eyes eyes, LivingEntity who, Vec3 then, float yaw, Stance stance) {
        eyes.at(SHELF.of("self_tomorrow").scale(bodySize(who)).lifetime(6).key(0, pose().frame(stance.ordinal())), then, yaw);
    }

    /** The mind has arrived at this tick. */
    public static final int MIND_THERE = 14;

    /** Where Its Mind Is: a star flies out of the head to 'to', and the body stands there empty for 'ticks'. */
    public static void whereItsMindIs(Eyes eyes, LivingEntity who, Vec3 to, int ticks, String tag) {
        Vec3 from = who.getEyePosition();
        float far = (float) Math.min(64, from.distanceTo(to));
        eyes.facing(SHELF.living("mind_star", MIND_THERE + 6, 3).key(MIND_THERE, pose().forward(far), Ease.IN), from, to.subtract(from));
        eyes.worn(SHELF.living("empty_body", ticks, 14).scale(bodySize(who)).tag(tag), who, 0);
        eyes.burst(DUST, from, 10, .03, .1);
        DoorSounds.play(eyes, from, "mind", 1.1f, 1f);
    }

    /** It is back in its body. */
    public static void mindReturns(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.burst(DUST, who.getEyePosition(), 10, .03, .1);
        DoorSounds.play(eyes, who.getEyePosition(), "mind", .7f, 1.3f);
    }
}
