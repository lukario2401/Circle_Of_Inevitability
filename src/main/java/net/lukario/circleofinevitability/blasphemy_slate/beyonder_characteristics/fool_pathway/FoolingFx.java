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
 * Key 2: Fooling. The Smile and its bill, the Somersault, everything one can paint, Hide a Thing, Reveal, False Thoughts, Blind Stupidity, and how time, history and fate
 * fall for it. What is made of paper is in PaperFx, the five eyes and the line round a Lie in FiveEyesFx. Visual only.
 */
public final class FoolingFx {

    private FoolingFx() {}

    // =========================
    // Smile
    // =========================

    /** You smile for 'ticks', and nothing hurts you: red lips over your mouth, a circle of small lamps round you. */
    public static void smiles(Eyes eyes, LivingEntity who, int ticks, String tag) {
        float size = bodySize(who);
        eyes.onFace(SHELF.living("smile", ticks, 7).tag(tag), who);
        eyes.worn(SHELF.living("smile_shines", ticks, 5).scale(size).spin(3f).tag(tag).fade(4, 6), who, 0);
        for (int i = 0; i < 10; i++) eyes.about(confetti(i), top(who).add(0, .4, 0), 1.2, .5, 1);
        FoolSounds.play(eyes, mouth(who), "smile", 1f, 1f);
    }

    /** Only you: the bill that waits behind it, 'part' of your full health (0 to 1). Again with every blow. */
    public static void billGrows(ServerPlayer you, double part, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(you, tag);
        only.held(SHELF.still("smile_bill", (int) Math.clamp(Math.round(part * 10), 0, 10), ticks).tag(tag).key(0, pose().forward(1.2f).right(.9f).yaw(180)), you, you.getBbHeight() * .5);
        FoolHud.bill(you, part);
    }

    /** A blow meets the Smile and does nothing: a small red smile opens where it landed, and laughs at the striker. */
    public static void smileTakes(Eyes eyes, LivingEntity who, Vec3 from) {
        eyes.on(SHELF.run("smile_blow", 12).scale(bodySize(who)).key(0, pose().forward(who.getBbWidth() * .7f)), who, new Vec3(0, who.getBbHeight() * .6, 0), yaw(who.position(), from));
        eyes.about(confetti(eyes.level().getRandom().nextInt(5)), chest(who), .8, .6, 4);
        FoolSounds.play(eyes, chest(who), "smile_blow", .9f, 1f);
    }

    /** The blow of the bill lands at this tick. */
    public static final int BILL_LANDS = 8;

    /** The show is over: the bill falls on whoever has to pay it. */
    public static void bill(Eyes eyes, LivingEntity pays, LivingEntity smiled) {
        if (pays != smiled) {
            eyes.between(SHELF.run("fate_strikes", 12), chest(smiled), chest(pays));
            FoolSounds.play(eyes, chest(smiled), "bill_passed_on", .9f, 1f);
        }
        eyes.worn(SHELF.run("bill_falls", 18).scale(bodySize(pays)), pays, 0);
        eyes.later(BILL_LANDS, () -> {
            eyes.burst(BLOOD, chest(pays), 12, .05, .2);
            eyes.burst(SCRAP, chest(pays), 8, .05, .18);
        });
        FoolSounds.play(eyes, chest(pays), "bill", 1.1f, 1f);
    }

    /** It is over early, or there is no bill (Sequence 0). */
    public static void smileEnds(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        if (who instanceof ServerPlayer you) FoolHud.hideBill(you);
    }

    // =========================
    // Somersault
    // =========================

    /** You turn over once while you fly: a wheel of coloured lines beside the body. */
    public static void somersault(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("somersault", 11).scale(bodySize(who)), who, 0);
        eyes.about(confetti(1), chest(who), 1, 1, 3);
        eyes.about(confetti(0), chest(who), 1, 1, 3);
        FoolSounds.play(eyes, chest(who), "somersault", .8f, 1f);
    }

    /** What the image you leave behind does: 'ha, ha, ha' hops out over its head. Every LAUGHS ticks. */
    public static final int LAUGHS = 26;

    public static void laughs(Eyes eyes, LivingEntity image) {
        eyes.over(SHELF.turning("laugh", LAUGHS, 2).fade(1, 4), image, 0, null);
        FoolSounds.play(eyes, top(image), "laugh", 1f, 1f);
    }

    /** An image for whoever has no skin of their own to show: a clown in a gray coat, bent with laughter. */
    public static void image(Eyes eyes, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.living("image", ticks, 3).scale(size).tag(tag), at, yaw);
        eyes.at(SHELF.turning("laugh", ticks, 2).tag(tag), at.add(0, 2 * size, 0), yaw);
        FoolSounds.play(eyes, at.add(0, 1.6 * size, 0), "laugh", 1f, 1f);
    }

    /** Somebody strikes it, and it was confetti: it goes into their eyes. */
    public static void imageBursts(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("image_bursts", 18).scale(size), at, yaw);
        eyes.later(2, () -> eyes.at(SHELF.run("confetti", 26).scale(size), at.add(0, 1.2 * size, 0), yaw));
        for (int i = 0; i < 25; i++) eyes.burst(confetti(i), at.add(0, size, 0), 1, .08, .35);
        PaperFx.scraps(eyes, at, 80, tag("fool_scraps"));
        FoolSounds.play(eyes, at.add(0, size, 0), "image_bursts", 1.1f, 1f);
        FoolSounds.play(eyes, at.add(0, size, 0), "confetti", .8f, 1f);
    }

    /** Confetti that falls quietly round somebody or over a stage. */
    public static void confettiFalls(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.turning("confetti_falls", ticks, 3).fade(6, 10).tag(tag), at, 0);
        FoolSounds.play(eyes, at.add(0, 2, 0), "confetti", .5f, .9f);
    }

    // =========================
    // Illusion
    // =========================

    /**
     * What can be painted. The id is the last part of the icon paint_&lt;id&gt;, 'from' the Sequence. The Crowd stands as strangers, the End of the World hangs over
     * everybody, and Somebody You Made Up is a person of their own: they have their own calls.
     */
    public enum Picture {
        FIRE("fire", "Fire", 7, "paint_fire", FiveEyesFx.Lie.THING), PIT("pit", "Pit", 7, "paint_pit", FiveEyesFx.Lie.PLACE), WALL("wall", "Wall", 7, "paint_wall", FiveEyesFx.Lie.THING),
        BEAST("beast", "Beast", 7, "paint_beast", FiveEyesFx.Lie.THING), THUNDER("thunder", "Thunder", 7, "paint_thunder", FiveEyesFx.Lie.THING), TREASURE("treasure", "Treasure", 7, "paint_treasure", FiveEyesFx.Lie.THING),
        CROWD("stranger", "A Crowd", 5, "paint_stranger", FiveEyesFx.Lie.PERSON), END_OF_THE_WORLD("falling_sky", "The End of the World", 2, "falling_sky", FiveEyesFx.Lie.PLACE),
        MADE_UP("made_up", "Somebody You Made Up", 0, "made_up", FiveEyesFx.Lie.PERSON);

        public final String id, title;
        public final int from;
        public final FiveEyesFx.Lie lie;
        final String model;

        Picture(String id, String title, int from, String model, FiveEyesFx.Lie lie) {
            this.id = id;
            this.title = title;
            this.from = from;
            this.model = model;
            this.lie = lie;
        }
    }

    /** The painted thing stands at this tick. */
    public static final int PAINTED = 12;

    /** A brush runs up and down in the air, and behind it one of the first six is there for 'ticks'. 'size' 1 is as large as it is described in MODELS.md. */
    public static void paints(Eyes eyes, Picture picture, Vec3 at, float yaw, float size, int ticks, String tag) {
        brush(eyes, at, yaw, size);
        eyes.later(PAINTED, () -> {
            painted(eyes, picture, at, yaw, size, ticks, tag);
            if (picture == Picture.FIRE) FoolSounds.play(eyes, at, "painted_fire", .9f, 1f);
            if (picture == Picture.BEAST) FoolSounds.play(eyes, at.add(0, 2, 0), "beast_roars", 1.4f * size, 1f);
            if (picture == Picture.THUNDER) FoolSounds.play(eyes, at.add(0, 3, 0), "painted_thunder", 1.6f * size, .9f);
        });
    }

    /** The brush in your hand, wet with old yellow, before you have decided what to paint. */
    public static void brushHeld(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.still("brush", 0, ticks).scale(.6f).fade(2, 3).tag(tag).key(0, pose().forward(.6f).right(.35f).pitch(25)), who, who.getBbHeight() * .58);
    }

    private static void brush(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("paint_comes", 20).scale(size), at, yaw);
        for (int i = 0; i < 12; i++) eyes.about(confetti(i).size(.07f), at.add(0, 1.5 * size, 0), 2.6 * size, 2.4 * size, 1);
        FoolSounds.play(eyes, at.add(0, 1, 0), "paints", 1f, 1f);
    }

    /** Only the picture, without the brush: for somebody who has just come, or when it moves. */
    public static void painted(Eyes eyes, Picture picture, Vec3 at, float yaw, float size, int ticks, String tag) {
        float pace = picture == Picture.FIRE ? 2 : picture == Picture.THUNDER ? 3 : 7;
        eyes.at((SHELF.entry(picture.model).frames() > 1 ? SHELF.living(picture.model, ticks, pace) : SHELF.still(picture.model, 0, ticks)).scale(size).fade(3, 6).tag(tag), at.add(0, picture == Picture.PIT ? .02 : 0, 0), yaw);
    }

    /** Ten strangers stand between you and them: number 'n' of them (from 0), who looks like one of five. */
    public static void stranger(Eyes eyes, Vec3 at, float yaw, int n, int ticks, String tag) {
        eyes.at(SHELF.still("paint_stranger", Math.floorMod(n, 5), ticks).delay(n).fade(6, 8).tag(tag), at, yaw);
        if (n == 0) FoolSounds.play(eyes, at.add(0, 1.6, 0), "crowd", 1f, 1f);
    }

    /** Somebody believes in the crowd: this one strikes, once. */
    public static void strangerStrikes(Eyes eyes, Vec3 at, float yaw, int n) {
        eyes.at(SHELF.still("stranger_strikes", Math.floorMod(n, 5), 9).fade(1, 3).key(4, pose().forward(.6f), Ease.OUT), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1, 0), "cane", .6f, 1.2f);
    }

    /** It lands at this tick. */
    public static final int SKY_LANDS = 48;

    /** The End of the World: the sky comes down on a place, 'radius' blocks wide. */
    public static void skyFalls(Eyes eyes, Vec3 at, double radius) {
        float size = (float) Math.max(1, radius / 3.4);
        eyes.at(SHELF.of("falling_sky").lifetime(SKY_LANDS + 1).scale(size, Math.min(size, 2), size).fade(8, 1).key(0, pose().up(26f).frame(0)).key(SKY_LANDS, pose().up(1.2f).frame(7), Ease.IN), at, 0);
        eyes.later(SKY_LANDS, () -> {
            eyes.at(widened(SHELF.run("sky_lands", 24), (float) radius / 2.5f), at, 0);
            eyes.ring(GLASS, at.add(0, .5, 0), radius * .4, 40, .4);
        });
        FoolSounds.play(eyes, at.add(0, 6, 0), "sky_falls", 3f, 1f);
    }

    /** They are alive at this tick: spawn them then, where the drawing stands. */
    public static final int MADE_UP = 44;

    /** Somebody you made up: lines, then colour, then a face. */
    public static void madeUp(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.comes("made_up", MADE_UP - 6, MADE_UP + 2).fade(2, 4), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1, 0), "made_up", 1f, 1f);
    }

    /** Nobody has believed it: it runs away like wet paint. */
    public static void runsAway(Eyes eyes, Vec3 at, float yaw, float size, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.run("paint_runs", 24).scale(size), at, yaw);
        FoolSounds.play(eyes, at, "paint_runs", .8f, 1f);
    }

    /** They believe the Fire: it leaps at them and burns on them. */
    public static void fireBurns(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("fire_burns", ticks, 3).scale(bodySize(target)).tag(tag).fade(3, 8), target, 0);
        eyes.burst(EMBER, chest(target), 10, .03, .1);
        FoolSounds.play(eyes, chest(target), "painted_fire", 1f, 1.1f);
    }

    /** They believe the Pit: its edge breaks away, and they fall. */
    public static void pitSwallows(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("pit_falls", 20).scale(size), at.add(0, .02, 0), 0);
        eyes.about(DUST_CLOUD, at.add(0, .3, 0), 2.6 * size, .4, 10);
        FoolSounds.play(eyes, at, "pit_falls", 1.1f, 1f);
    }

    /** They, or their shots, run into the Wall: 'at' is the place on it, 'out' the way it faces. */
    public static void wallStops(Eyes eyes, Vec3 at, Vec3 out) {
        eyes.facing(SHELF.run("wall_stops", 14), at, out);
        eyes.cone(DUST_CLOUD.size(.15f).endSize(.35f), at, out, 80, 6, .03, .1);
        FoolSounds.play(eyes, at, "wall_stops", 1f, 1f);
    }

    /** The Beast strikes at this tick. */
    public static final int BEAST_STRIKES = 7;

    /** They believe the Beast. Call 'painted' again afterwards for it to stand there as before. */
    public static void beastStrikes(Eyes eyes, Vec3 at, float yaw, float size, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.run("beast_strikes", 16).scale(size).fade(0, 3), at, yaw);
        FoolSounds.play(eyes, at.add(0, 2, 0), "beast_strikes", 1.3f, 1f);
        eyes.later(BEAST_STRIKES, () -> eyes.burst(DUST_CLOUD, at.add(ahead(yaw, 3 * size)), 8, .04, .12));
    }

    /** It comes nearer: 'blocks' along 'yaw' within 'ticks'. */
    public static void beastWalks(Eyes eyes, Vec3 at, float yaw, float size, double blocks, int ticks, String tag) {
        eyes.at(SHELF.living("beast_walks", ticks, 2).scale(size).tag(tag).fade(1, 1).key(ticks, pose().forward((float) blocks)), at, yaw);
    }

    /** They believe the Thunder: rings of pressed air burst out of their ears. */
    public static void thunderDeafens(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("thunder_deafens", 20).scale(bodySize(target)), target, 0);
        FoolSounds.play(eyes, top(target), "painted_thunder", .8f, 1.3f);
    }

    /** The lid is shut at this tick, and holds their hand. */
    public static final int LID_SHUTS = 5;

    /** They believe the Treasure: it had teeth. */
    public static void treasureShuts(Eyes eyes, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.comes("treasure_shuts", LID_SHUTS + 1, ticks).scale(size).tag(tag), at, yaw);
        eyes.later(LID_SHUTS, () -> eyes.burst(COIN, at.add(0, .8 * size, 0), 10, .05, .2));
        FoolSounds.play(eyes, at, "treasure_shuts", 1f, 1f);
    }

    // =========================
    // Hide a Thing
    // =========================

    /** There is nothing under the cloth from this tick on: hide it then. */
    public static final int HIDDEN = 14;

    /** A cloth of fog is drawn over a thing, 'size' blocks large with its foot at 'at', and there is nothing under it. */
    public static void hides(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("hide_cloth", 24).scale(size), at, 0);
        eyes.later(HIDDEN, () -> eyes.about(HAZE, at.add(0, size * .4, 0), size, size, 5));
        FoolSounds.play(eyes, at, "hides", .8f, 1f);
    }

    /** Only you: dashes of light run round where it is. */
    public static void hiddenLine(ServerPlayer you, Vec3 at, float size, int ticks, String tag) {
        Eyes.only(you).at(SHELF.living("hidden_line", ticks, 5).scale(size).tag(tag), at, 0);
    }

    /** It is there again. */
    public static void foundAgain(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.back("hide_cloth", 18).scale(size), at, 0);
        FoolSounds.play(eyes, at, "found_again", .8f, 1f);
    }

    // =========================
    // Reveal
    // =========================

    /** You bow for so long, and nothing hits you meanwhile; then you snap your fingers. */
    public static final int BOW = 10;

    /** You take your bow in a cone of light. At BOW call reveal(...). */
    public static void bows(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.living("reveal_light", 36, 5).fade(4, 10), who.position(), 0);
        eyes.later(BOW - 3, () -> eyes.held(SHELF.run("reveal_snap", 9).scale(.7f).key(0, pose().forward(.8f).right(.45f)), who, who.getBbHeight() * .68));
        FoolSounds.play(eyes, chest(who), "bow", .9f, 1f);
        eyes.later(BOW, () -> FoolSounds.play(eyes, hand(who, eyes), "snap", .9f, 1f));
    }

    /** They see through everything at this tick, counted from the snap. */
    public static final int SEES = 5;

    /** All of their eyes spring open at once, the red curtain is torn away: the harder, the more were shut. */
    public static void reveal(Eyes eyes, LivingEntity target, LivingEntity you, int shut) {
        float size = bodySize(target);
        eyes.on(SHELF.run("reveal_hits", 18).scale(size * (1 + .06f * shut)), target, new Vec3(0, target.getBbHeight() * .5, 0), Eyes.facingYaw(target, you));
        eyes.later(SEES, () -> {
            eyes.burst(GLEAM.size(.12f), chest(target), 10 + 6 * shut, .06, .3);
            for (int i = 0; i < 4 * shut; i++) eyes.burst(confetti(i), chest(target), 1, .08, .3);
        });
        FoolSounds.play(eyes, chest(target), "reveal", 1.2f + .16f * shut, 1f);
    }

    /** From Sequence 4 on everybody round it claps: white gloves without anybody in them, 'radius' blocks round the place. */
    public static void applause(Eyes eyes, Vec3 at, double radius, int ticks) {
        eyes.at(SHELF.living("applause", ticks, 1.5f).scale((float) Math.clamp(radius / 2.4, 1, 3), 1, (float) Math.clamp(radius / 2.4, 1, 3)).fade(3, 8), at, 0);
        FoolSounds.play(eyes, at.add(0, 1.4, 0), "applauded", 1.2f, 1f);
    }

    // =========================
    // False Thought
    // =========================

    /** What one can make them think. The id is the last part of the icon and of the model thought_&lt;id&gt;. */
    public enum Thought {
        ALREADY_DEAD("already_dead", "He is already dead."), TRAITOR("traitor", "My friend is a traitor."), BEHIND_ME("behind_me", "There is somebody behind me."), EMPTY_HANDS("empty_hands", "My hands are empty."),
        SAVE_MYSELF("save_myself", "I should save myself."), HAVE_WON("have_won", "I have won.");

        public final String id, words;

        Thought(String id, String words) {
            this.id = id;
            this.words = words;
        }
    }

    /** The thought is in their head at this tick. */
    public static final int THOUGHT_IN = 14;

    /** A thin yellow thread slips in at their temple, and a gray cloud over them shows what they think, for 'ticks'. */
    public static void thought(Eyes eyes, LivingEntity target, Thought thought, int ticks, String tag) {
        eyes.worn(SHELF.run("thought_in", THOUGHT_IN + 6).scale(bodySize(target)), target, 0);
        eyes.over(SHELF.living("thought_" + thought.id, ticks, 7).delay(THOUGHT_IN).fade(6, 8).tag(tag), target, .55, null);
        FoolSounds.play(eyes, top(target), "thought", .9f, 1f);
    }

    // =========================
    // Blind Stupidity, and how time, history and fate fall for it
    // =========================

    /** The great eye shuts at this tick, and all others with it. */
    public static final int BLIND = 26;

    /** Every eye in sight shuts at once: a great one without a pupil opens over you, looks round, and shuts. */
    public static void blindStupidity(Eyes eyes, LivingEntity who, List<? extends LivingEntity> targets) {
        eyes.over(SHELF.run("blind_stupidity", 46).scale(1.4f), who, .6, null);
        eyes.later(BLIND, () -> {
            eyes.at(widened(SHELF.run("permission", 26), 6), who.position(), 0);
            for (LivingEntity target : targets) FiveEyesFx.shuts(eyes, target, FiveEyesFx.ALL);
            for (int i = 0; i < 40; i++) eyes.burst(confetti(i).lifetime(50, 20), top(who).add(0, 2, 0), 1, .2, .8);
        });
        FoolSounds.play(eyes, top(who), "blind", 2.6f, 1f);
    }

    /** Fool Time: a clock without hands behind you whose marks run out of order, for 'ticks'. */
    public static void foolTime(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.turning("fool_time", ticks, 3).fade(6, 10).tag(tag).key(0, pose().forward(-.9f)), who, who.getBbHeight() * .45);
        eyes.ring(GILT, chest(who), 1.1, 24, .12);
        FoolSounds.play(eyes, chest(who), "time_fooled", 1.4f, 1f);
    }

    /** What they do lands where you stood two seconds ago: a pale you at that place. */
    public static void tooLate(Eyes eyes, Vec3 was, float yaw) {
        eyes.at(SHELF.living("moment_ahead", 12, 3).fade(1, 6), was, yaw);
        eyes.burst(GILT, was.add(0, 1, 0), 6, .02, .08);
    }

    /** You and the you of a moment ago have changed places at this tick. */
    public static final int HISTORY_CHANGES = 10;

    /** Fool History: the wounds, the curse, the cage happened to the other one. */
    public static void foolHistory(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("fool_history", 20).scale(bodySize(who)), who.position(), who.yBodyRot);
        eyes.about(HAZE, chest(who), 1.4, 1.6, 10);
        FoolSounds.play(eyes, chest(who), "history_fooled", 1.2f, 1f);
    }

    /** Fool Fate: the golden anchor over your head swings over and catches in them; it hangs there for 'ticks'. */
    public static void foolFate(Eyes eyes, LivingEntity you, LivingEntity target, int ticks, String tag) {
        eyes.between(SHELF.run("fate_strikes", 14), top(you).add(0, 1, 0), top(target).add(0, 1, 0));
        eyes.worn(SHELF.comes("fool_fate", 16, ticks).scale(bodySize(target)).fade(2, 12).tag(tag), target, 0);
        eyes.later(14, () -> eyes.burst(GILT, top(target), 14, .04, .16));
        FoolSounds.play(eyes, top(target), "fate_fooled", 1.4f, 1f);
    }

    /** What would have hit you happens to them. */
    public static void fateStrikes(Eyes eyes, LivingEntity you, LivingEntity target) {
        eyes.between(SHELF.run("fate_strikes", 10), chest(you), chest(target));
        eyes.burst(GILT, chest(target), 8, .04, .16);
        FoolSounds.play(eyes, chest(target), "bill_passed_on", .8f, .9f);
    }
}
