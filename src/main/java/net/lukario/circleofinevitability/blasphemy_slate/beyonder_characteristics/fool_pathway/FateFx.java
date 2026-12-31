package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 1: Destiny and the Spirit World. Spirit Vision, the coin, the dowsing rod, Dream Divination, Jam Fate, the walk in the Spirit World, the Seven Lights and what is
 * said about the future. Visual only: no weather changes, nothing is found, nobody falls.
 */
public final class FateFx {

    private FateFx() {}

    // =========================
    // Spirit Vision
    // =========================

    /** Two taps on the brow, and a second pair of lids opens there. */
    public static void spiritVision(Eyes eyes, LivingEntity who) {
        eyes.onHead(SHELF.opens("spirit_vision", 8, 34).scale(.5f).key(0, pose().forward(who.getBbWidth() * .6f)), who, -.25 * bodySize(who));
        eyes.about(dust(Authority.SPIRIT_WORLD), brow(who), .5, .3, 6);
        FoolSounds.play(eyes, brow(who), "spirit_vision", .7f, 1f);
    }

    /** The colour round somebody. */
    public enum Aura {
        WELL, HURT, BADLY_HURT, NEAR_DEATH, MAGICAL, DEAD;

        /** By what part of their health is left, 0 to 1. */
        public static Aura of(double health) {
            return health > .75 ? WELL : health > .4 ? HURT : health > .15 ? BADLY_HURT : NEAR_DEATH;
        }
    }

    /** Only you: how healthy somebody is, as a thin skin of light. Again whenever it changes. */
    public static void aura(ServerPlayer you, LivingEntity one, Aura aura, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(one, tag);
        only.worn(SHELF.still("aura", aura.ordinal(), ticks).scale(bodySize(one)).tag(tag), one, 0);
    }

    /** What somebody feels. */
    public enum Mood { ANGRY, AFRAID, CALM }

    /** Only you: it stands over their head. */
    public static void mood(ServerPlayer you, LivingEntity one, Mood mood, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(one, tag);
        only.over(SHELF.still("mood", mood.ordinal(), ticks).tag(tag).spin(2f), one, .5, you);
    }

    /** Only you, from Sequence 2 on: the pale image of what somebody will do a second from now, where they will be then. */
    public static void momentAhead(ServerPlayer you, LivingEntity one, Vec3 where, float yaw, int ticks) {
        Eyes.only(you).at(SHELF.living("moment_ahead", ticks, 4).scale(bodySize(one)).fade(4, 4), where, yaw);
    }

    // =========================
    // Flip a Coin
    // =========================

    /** It has fallen at this tick: give the answer then. */
    public static final int COIN_FALLS = 24;

    /** How a coin can fall: yes, no, or it stays on its edge because it will be close. */
    public enum Side { HEADS, TAILS, EDGE }

    /** It is flicked from your thumb, turns over and over, and lies on the back of your hand. */
    public static void coin(Eyes eyes, LivingEntity who, Side side) {
        float at = who.getBbHeight() * .62f;
        eyes.held(SHELF.through("coin_flips", COIN_FALLS, 0, 11).fade(0, 0).scale(.5f).key(0, pose().forward(.75f).right(.25f)), who, at);
        eyes.held(SHELF.still("coin_falls", side.ordinal(), 34).delay(COIN_FALLS).fade(0, 6).scale(.6f).key(0, pose().forward(.75f).right(.25f)), who, at);
        FoolSounds.play(eyes, chest(who), "coin_flicked", .7f, 1f);
        eyes.later(COIN_FALLS, () -> {
            eyes.about(GILT, hand(who, eyes), .3, .2, 5);
            FoolSounds.play(eyes, hand(who, eyes), side == Side.EDGE ? "coin_edge" : "coin_lands", .7f, 1f);
        });
    }

    /** From Sequence 8 on it takes no time any more: it is only there for a moment, already fallen. */
    public static void coinAtOnce(Eyes eyes, LivingEntity who, Side side) {
        eyes.held(SHELF.still("coin_falls", side.ordinal(), 22).fade(1, 6).scale(.6f).key(0, pose().forward(.75f).right(.25f)), who, who.getBbHeight() * .62);
        FoolSounds.play(eyes, chest(who), "coin_lands", .7f, 1f);
    }

    /** Somewhere a coin spins and doesn't fall: beside whatever is not decided yet. */
    public static void coinSpins(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.turning("coin", ticks, 1).tag(tag), at, 0);
        FoolSounds.play(eyes, at, "a_destiny", .6f, 1f);
    }

    /** The other side is up at this tick: change the world then. */
    public static final int COIN_TURNED = 14;

    /** From Sequence 2 on you turn it over, and the world has to follow: golden cracks run out of the coin over the ground. */
    public static void coinTurned(Eyes eyes, LivingEntity who) {
        Vec3 at = beside(who, who.yBodyRot, 1.2, 0);
        eyes.at(SHELF.run("coin_turned", 26), at, who.yBodyRot);
        eyes.later(COIN_TURNED, () -> {
            eyes.at(widened(SHELF.run("permission", 22), 2), at, 0);
            eyes.ring(GILT, at.add(0, .2, 0), 1, 30, .3);
        });
        FoolSounds.play(eyes, at, "coin_turned", 1.4f, 1f);
    }

    // =========================
    // Dowsing Rod
    // =========================

    /** The forked stick in both hands: it only trembles while there is nothing. */
    public static void rod(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.living("rod", ticks, 3).tag(tag).key(0, pose().forward(.75f)), who, who.getBbHeight() * .6);
    }

    /** It has found something and pulls you there; 'yaw' points to it. Again when the direction changes; the pull gets faster the closer you are ('near' 0 to 1). */
    public static void rodPulls(Eyes eyes, LivingEntity who, float yaw, double near, int ticks, String tag) {
        eyes.clear(who, tag);
        Vec3 out = ahead(yaw, .75);
        eyes.on(SHELF.living("rod_pulls", ticks, (float) (4 - 2.5 * Math.clamp(near, 0, 1))).tag(tag), who, new Vec3(out.x, who.getBbHeight() * .6, out.z), yaw);
        FoolSounds.play(eyes, chest(who), "rod_pulls", .5f, (float) (.9 + .3 * near));
    }

    /** Only you: small golden marks run along the ground toward it, 'blocks' far at most. From Sequence 5 on a black thread lies between them. */
    public static void rodWay(ServerPlayer you, Vec3 from, Vec3 to, double blocks, int ticks) {
        Vec3 way = to.subtract(from);
        Vec3 end = way.length() <= blocks ? to : from.add(way.normalize().scale(blocks));
        Eyes.only(you).along(SHELF.turning("rod_way", ticks, 2).fade(3, 5), 1, from, end);
    }

    /** Only you: here it is. Seen through walls. 'size' is how large the thing is, in blocks. */
    public static void rodFound(ServerPlayer you, Vec3 at, float size, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.at(SHELF.living("rod_found", ticks, 6).scale(size).tag(tag).aura(OLD_YELLOW, .03f), at, 0);
        FoolSounds.play(only, you.getEyePosition(), "rod_found", .8f, 1f);
    }

    // =========================
    // Dream Divination
    // =========================

    /** You close your eyes and dream for 'ticks': a cloud with a clear middle over your head. The picture stands in it: see DREAM_PICTURE. */
    public static void dreams(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.over(SHELF.living("dream", ticks, 8).fade(10, 10).tag(tag), who, .5, null);
        eyes.about(HAZE, top(who).add(0, .8, 0), 1.4, .8, 6);
        FoolSounds.play(eyes, top(who), "dream", .8f, 1f);
    }

    /** The middle of the cloud, so far over the head: whatever is dreamt of can be shown there, half a block large. */
    public static final double DREAM_PICTURE = 1.37;

    public static void dreamEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.burst(HAZE, top(who).add(0, .8, 0), 8, .02, .08);
        FoolSounds.play(eyes, top(who), "dream_ends", .7f, 1f);
    }

    /** What a shape without a face does. */
    public enum Shape { STANDS, WALKS, STRIKES, TALKS, KNEELS, FALLS, RUNS }

    /** Only you: what happened at a place, as a gray shape where it happened. */
    public static void shape(ServerPlayer you, Vec3 at, float yaw, Shape shape, int ticks) {
        Eyes only = Eyes.only(you);
        only.at(SHELF.still("dream_shape", shape.ordinal(), ticks).fade(6, 8), at, yaw);
        only.about(HAZE, at.add(0, 1, 0), .8, 1.4, 3);
    }

    /** Whoever looks out from the other side of a wall: a pale eye, half in the stone. 'wall' is where, 'out' away from it. */
    public static void looksOut(Eyes eyes, Vec3 wall, Vec3 out, int ticks, String tag) {
        eyes.facing(SHELF.living("dream_eyes", ticks, 6).tag(tag).fade(6, 6), wall, out);
    }

    // =========================
    // Jam Fate
    // =========================

    /** What becomes far more or far less likely. The id is the last part of the icon and of the model jam_&lt;id&gt;. */
    public enum Jam {
        HITS("hits", "Whether it hits"), WORKS("works", "Whether it works"), HOLDS("holds", "Whether it holds"), ENDS_WELL("ends_well", "Whether it ends well"),
        WORTH_IT("worth_it", "Whether it was worth it"), STRUCK("struck", "Whether it is struck");

        public final String id, title;

        Jam(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** Two wheels over somebody that cannot turn, for 'ticks'. A piece of the river of fate lies under them for a moment. */
    public static void jams(Eyes eyes, LivingEntity target, Jam jam, int ticks, String tag) {
        eyes.over(SHELF.living("jam_" + jam.id, ticks, 3).tag(tag).fade(6, 10), target, .95, null);
        river(eyes, beside(target, target.yBodyRot, -2, 0), target.yBodyRot, 4, 1.6f, 50, tag);
        eyes.burst(GILT, top(target).add(0, 1, 0), 12, .03, .12);
        FoolSounds.play(eyes, top(target), "fate_jams", 1.2f, 1f);
    }

    /** It has done its work once more: a blow that misses, an ability that fails, an accident. */
    public static void jammed(Eyes eyes, LivingEntity target) {
        eyes.about(SPARK, top(target).add(0, 1, 0), .7, .4, 6);
        FoolSounds.play(eyes, top(target), "accident", .7f, 1.1f);
    }

    /** The river of fate over the ground, 'long' blocks along 'yaw' and 'wide' blocks wide: threads of old gold in dark water. */
    public static void river(Eyes eyes, Vec3 from, float yaw, int length, float wide, int ticks, String tag) {
        for (int i = 0; i < length; i++) eyes.at(SHELF.still("fate_river", 0, ticks).scale(wide, 1, 1).fade(12, 16).tag(tag), from.add(ahead(yaw, i)).add(0, .02, 0), yaw);
        FoolSounds.play(eyes, from, "fate_flows", .7f, 1f);
    }

    // =========================
    // Walk in the Spirit World
    // =========================

    /** You have left your body at this tick. */
    public static final int SPIRIT_LEAVES = 14;

    /** The way in opens before you, and your spirit walks through it. Your body stays where it is until Sequence 1. */
    public static void leaves(Eyes eyes, LivingEntity who) {
        float yaw = who.yBodyRot;
        Vec3 gate = beside(who, yaw, 1.8, 0);
        eyes.at(SHELF.living("spirit_gate", 46, 6).fade(6, 10), gate, yaw + 180);
        eyes.at(SHELF.still("spirit_ground", 0, 60).fade(10, 20), gate.add(0, .02, 0), yaw);
        eyes.at(SHELF.living("spirit_self", 26, 5).scale(bodySize(who)).fade(4, 8).key(4, pose()).key(24, pose().forward(1.8f), Ease.IN_OUT), who.position(), yaw);
        eyes.about(dust(Authority.SPIRIT_WORLD), chest(who), 1.2, 1.6, 12);
        FoolSounds.play(eyes, chest(who), "spirit_leaves", 1f, 1f);
    }

    /** Your spirit, for whoever can see spirits: where it is now. Again every 10 ticks, or tag it and eyes.move(...) it. */
    public static void spirit(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("spirit_self", ticks, 6).tag(tag).fade(3, 3), at, yaw);
    }

    /** One step in there is eight out here: a stroke of seven colours from where you were to where you are. */
    public static void spiritStep(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.between(SHELF.run("spirit_steps", 14), from.add(0, .9, 0), to.add(0, .9, 0));
        FoolSounds.play(eyes, to, "spirit_step", .5f, 1f);
    }

    /** What the ground is painted with while you walk in there. */
    public static void spiritGround(Eyes eyes, Vec3 at, float size, int ticks, String tag) {
        eyes.at(SHELF.still("spirit_ground", 0, ticks).scale(size, 1, size).fade(8, 12).tag(tag), at.add(0, .02, 0), 0);
    }

    /** Your body has come after you: you stand there. */
    public static void comesAfter(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.living("spirit_gate", 24, 5).fade(3, 8), beside(who, who.yBodyRot, -.5, 0), who.yBodyRot);
        eyes.about(dust(Authority.SPIRIT_WORLD), chest(who), 1.2, 1.6, 14);
        FoolSounds.play(eyes, chest(who), "spirit_comes_back", 1f, 1f);
    }

    // =========================
    // The Seven Lights
    // =========================

    /** The seven pure Lights of the Spirit World. The id is the last part of the icon, the sound and the model light_&lt;id&gt;. */
    public enum Light {
        RED("red", "Aiur Moria", 0xFFE0483E), ORANGE("orange", "Hilarion", 0xFFE88A3A), YELLOW("yellow", "Venithan", 0xFFF0CC48), GREEN("green", "Serapis", 0xFF62B862), BLUE("blue", "Kuthumi", 0xFF4A8EDC),
        INDIGO("indigo", "Iesus", 0xFF5A58C4), VIOLET("violet", "Saint Germain", 0xFFA45CC8);

        public final String id, title;
        public final int argb;

        Light(String id, String title, int argb) {
            this.id = id;
            this.title = title;
            this.argb = argb;
        }
    }

    /** It is there at this tick: its gift begins. */
    public static final int LIGHT_THERE = 12;

    /** A slit of too many colours opens from the sky to the ground, and one of the Lights stands beside you for 'ticks'. 'at' is where. */
    public static void light(Eyes eyes, Light light, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.run("light_comes", 26).scale(1.4f), at, yaw);
        eyes.at(SHELF.living("light_" + light.id, ticks, 8).delay(LIGHT_THERE).fade(6, 14).tag(tag).key(0, pose().up(.3f)), at, yaw);
        eyes.later(LIGHT_THERE, () -> {
            eyes.ring(GILT.color(light.argb).endColor(light.argb & 0xFFFFFF).size(.14f), at.add(0, .3, 0), .8, 36, .3);
            eyes.burst(GLEAM, at.add(0, 1.3, 0), 16, .03, .14);
        });
        FoolSounds.play(eyes, at.add(0, 1, 0), "light_" + light.id, 1.6f, 1f);
    }

    /** It gives you what it knows: its colour runs over somebody. Again as often as it does something. */
    public static void lightGives(Eyes eyes, Light light, Vec3 from, LivingEntity to) {
        eyes.line(GILT.color(light.argb).endColor(light.argb & 0xFFFFFF), from.add(0, 1.3, 0), chest(to), 2);
        eyes.about(GILT.color(light.argb).endColor(light.argb & 0xFFFFFF), chest(to), 1.1, 1.6, 10);
    }

    /** One of Venithan's seven stars strikes at this tick. */
    public static final int STAR_STRIKES = 11;

    public static void lightStar(Eyes eyes, LivingEntity target) {
        eyes.on(SHELF.living("light_star", STAR_STRIKES + 3, 2).scale(1.4f).fade(1, 2).key(0, pose().up(18f)).key(STAR_STRIKES, pose().up(0f), Ease.IN), target, new Vec3(0, target.getBbHeight() * .5, 0), 0);
        eyes.later(STAR_STRIKES, () -> {
            eyes.burst(GILT.size(.13f), chest(target), 18, .06, .3);
            eyes.at(SHELF.run("permission", 14).scale(.6f), target.position(), 0);
        });
        FoolSounds.play(eyes, top(target), "light_strikes", 1.3f, 1f);
    }

    /** It turns away. */
    public static void lightGoes(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("light_comes", 20).scale(1.4f), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1, 0), "light_goes", 1f, 1f);
    }

    // =========================
    // Speak the Future
    // =========================

    /** The sentences that come true. The id is the last part of the icon say_&lt;id&gt;. */
    public enum Sentence {
        YOU_WILL_FALL("you_will_fall", "You will fall."), NOBODY_LEAVES("nobody_leaves", "Nobody leaves."), NOBODY_DIES("nobody_dies", "Today nobody dies."), HELP_COMES("help_comes", "Help is coming."),
        ENDS_BADLY("ends_badly", "This will end badly."), MY_FRIEND("my_friend", "You will be my friend."), WILL_BE_BACK("will_be_back", "I will be back.");

        public final String id, words;

        Sentence(String id, String words) {
            this.id = id;
            this.words = words;
        }
    }

    /** You say it: a thin golden line draws itself under your words, and everybody in this world hears that something has been said. */
    public static void spoken(Eyes eyes, LivingEntity who) {
        eyes.over(SHELF.opens("spoken_line", 14, 70), who, .8, null);
        river(eyes, beside(who, who.yBodyRot, 1, 0), who.yBodyRot, 7, 2.4f, 60, tag("fool_river"));
        eyes.ring(GILT, who.position().add(0, .3, 0), 1, 36, .35);
        FoolSounds.play(eyes, mouth(who), "future_spoken", 2f, 1f);
    }

    /** The ground is gone at this tick. */
    public static final int GROUND_GONE = 14;

    /** "You will fall.": the ground opens under somebody, 'size' times two blocks wide, and stays open for 'ticks'. */
    public static void falls(Eyes eyes, Vec3 at, float size, int ticks, String tag) {
        eyes.at(SHELF.comes("hole_opens", GROUND_GONE + 4, ticks).scale(size).tag(tag), at, eyes.level().getRandom().nextInt(4) * 90);
        eyes.ring(ROCK, at.add(0, .2, 0), size, 18, .06);
        eyes.about(DUST_CLOUD, at.add(0, .4, 0), 2.4 * size, .5, 12);
        FoolSounds.play(eyes, at, "ground_opens", 1.6f, 1f);
    }

    /** "Nobody leaves.": the border, 'radius' blocks away on all sides, a small shut door in each piece. 48 pieces at most, stretched. */
    public static void nobodyLeaves(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        float high = (float) Math.clamp(radius / 8, 1.5, 4);
        eyes.ringOf(SHELF.living("nobody_leaves", ticks, 8).scale(1, high, 1).fade(16, 16).tag(tag), at, radius, 1);
        eyes.at(widened(SHELF.run("permission", 34), (float) Math.min(24, radius / 2.7)), at, 0);
        FoolSounds.play(eyes, at.add(0, 1, 0), "nobody_leaves", 2f, 1f);
    }

    /** Whoever wants out anyway: a piece of it lights up before them. */
    public static void nobodyLeavesStops(Eyes eyes, LivingEntity one, Vec3 middle) {
        eyes.at(SHELF.living("nobody_leaves", 16, 3).scale(1.6f), beside(one, yaw(middle, one.position()), .8, 0), yaw(one.position(), middle));
        eyes.burst(GILT, chest(one), 10, .03, .12);
        FoolSounds.play(eyes, chest(one), "refused", .7f, 1.1f);
    }

    /** "Today nobody dies.": half a heart beats on over somebody who should be dead. */
    public static void nobodyDies(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.living("nobody_dies", ticks, 4).tag(tag), one, .7, null);
        eyes.about(GILT, chest(one), 1, 1.5, 10);
        FoolSounds.play(eyes, chest(one), "nobody_dies", 1f, 1f);
    }

    /** Who comes when help is coming. */
    public enum Help { WOLVES, GOLEMS, HERO }

    /** They are there at this tick. */
    public static final int HELP_THERE = 16;

    /** "Help is coming.": somebody walks out of golden dust. */
    public static void helpComes(Eyes eyes, Help help, Vec3 at, float yaw) {
        eyes.at(SHELF.still("help_comes", help.ordinal(), 40).fade(HELP_THERE, 14), at, yaw);
        eyes.about(GILT, at.add(0, 1, 0), 2, 2, 24);
        eyes.about(DUST_CLOUD, at.add(0, .4, 0), 2, .6, 8);
        FoolSounds.play(eyes, at.add(0, 1, 0), "help_comes", 2f, 1f);
    }

    /** "This will end badly.": what hangs over somebody by a crooked thread, for 'ticks'. */
    public static void endsBadly(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("ends_badly", ticks, 5).scale(bodySize(target)).fade(6, 6).tag(tag), target, 0);
    }

    /** One accident after the other: this one happens now. */
    public static void accident(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("brick_hits", 14).scale(Math.min(2, bodySize(target))), top(target), eyes.level().getRandom().nextInt(360));
        eyes.burst(SPLINTER, top(target), 10, .05, .2);
        FoolSounds.play(eyes, top(target), "accident", 1f, 1f);
    }

    /** "You will be my friend.": a golden thread round their wrist, a small smile over it, as long as it lasts. */
    public static void myFriend(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("my_friend", ticks, 8).scale(bodySize(target)).tag(tag), target, 0);
        eyes.about(GILT, chest(target), 1, 1.4, 14);
        FoolSounds.play(eyes, chest(target), "my_friend", 1f, 1f);
    }

    /** "I will be back.": a card stuck in the ground where you will get up, for 'ticks'. */
    public static void willBeBack(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("will_be_back", ticks, 10).tag(tag), at, yaw);
        eyes.about(GILT, at.add(0, 1, 0), .6, 2, 8);
    }

    /** ...and there you are: the card is gone, and you stand where it was. */
    public static void isBack(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who.position(), tag);
        FormsFx.returns(eyes, who.position(), who.yBodyRot, bodySize(who));
        eyes.ring(GILT, who.position().add(0, .3, 0), .8, 30, .25);
        FoolSounds.play(eyes, chest(who), "i_am_back", 1.4f, 1f);
    }

    /** All over: what a sentence left standing at some places goes. */
    public static void ends(Eyes eyes, List<Vec3> places, String tag) {
        for (Vec3 at : places) eyes.clear(at, tag);
    }
}
