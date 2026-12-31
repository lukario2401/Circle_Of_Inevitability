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
 * Key 2, whatever is made of paper: the Paper Daggers and all they turn into, and the Paper Figurine. Visual only: nobody is hurt, nobody is moved.
 */
public final class PaperFx {

    private PaperFx() {}

    // =========================
    // Paper Daggers
    // =========================

    /** Blocks a tick. */
    public static final double SPEED = 2.2;
    /** They leave your hand one after the other, so many ticks apart. */
    public static final int APART = 2;

    public static int ticks(double blocks) {
        return Math.max(2, (int) Math.ceil(blocks / SPEED));
    }

    /** You pull 'count' of them out of your sleeve: a fan in your hand before they fly. */
    public static void outOfTheSleeve(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.run("daggers_sleeve", 9).scale(.8f).key(0, pose().forward(.6f).right(.35f)), who, who.getBbHeight() * .6);
        eyes.about(SCRAP, hand(who, eyes), .3, .3, 3);
    }

    /** One dagger flies 'blocks' far along 'way'. It is number 'n' of a throw, from 0: it is there after n * APART + ticks(blocks). */
    public static void dagger(Eyes eyes, Vec3 from, Vec3 way, double blocks, int n) {
        int ticks = ticks(blocks);
        eyes.facing(SHELF.turning("dagger_flies", ticks + 1, 1).scale(.8f).delay(n * APART).fade(0, 1).key(ticks, pose().forward((float) blocks)), from, way);
        eyes.later(n * APART, () -> FoolSounds.play(eyes, from, "dagger", .6f, 1f));
    }

    /** From Sequence 6 on it looks like a sheet of paper with somebody's handwriting on it, until it is nearly there. */
    public static void sheet(Eyes eyes, Vec3 from, Vec3 way, double blocks, int n) {
        int ticks = ticks(blocks), turns = Math.max(1, ticks * 2 / 3);
        float far = (float) blocks;
        eyes.facing(SHELF.living("sheet", turns + 1, 2).delay(n * APART).fade(0, 0).key(turns, pose().forward(far * turns / ticks)), from, way);
        eyes.facing(SHELF.run("sheet_turns", ticks - turns + 2).delay(n * APART + turns).fade(0, 1).during(0, 0, pose().forward(far * turns / ticks)).during(0, Math.max(1, ticks - turns), pose().forward(far)), from, way);
        eyes.later(n * APART, () -> FoolSounds.play(eyes, from, "dagger", .4f, .85f));
    }

    /** From Sequence 4 on they are alive: a handful of them falls apart into birds, and each looks for an enemy of its own. It is there after 'ticks'. */
    public static void birds(Eyes eyes, LivingEntity who, List<? extends LivingEntity> targets, int ticks) {
        Vec3 hand = hand(who, eyes);
        eyes.held(SHELF.run("birds_rise", 16).scale(.6f).key(0, pose().forward(.8f)), who, who.getBbHeight() * .6);
        for (int i = 0; i < targets.size(); i++) {
            LivingEntity target = targets.get(i);
            Vec3 from = hand.add((i % 3 - 1) * .5, .6 + .3 * (i % 2), (i % 2 * 2 - 1) * .4);
            eyes.homing(SHELF.living("bird", ticks + 1, 1).scale(.7f).fade(2, 1).during(ticks / 3, ticks / 3, pose().roll(i % 2 == 0 ? 25 : -25)).during(ticks / 2, ticks, pose().roll(0)), from, target, target.getBbHeight() * .6, ticks);
        }
        FoolSounds.play(eyes, hand, "paper_birds", .9f, 1f);
    }

    /** From Sequence 1 on they need no flight: they stand round somebody on all sides, points inward, and close. They are in at this tick. */
    public static final int CIRCLE_CLOSES = 9;

    public static void circle(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("daggers_circle", CIRCLE_CLOSES + 5).scale(wideSize(target)).fade(3, 3), target, 0);
        FoolSounds.play(eyes, chest(target), "dagger", 1f, .8f);
        eyes.later(CIRCLE_CLOSES, () -> cuts(eyes, target, target.position().add(ahead(target.yBodyRot, 3))));
    }

    /** One cuts. 'from' is where it came from. */
    public static void cuts(Eyes eyes, LivingEntity target, Vec3 from) {
        eyes.on(SHELF.run("dagger_hits", 11).scale(Math.min(2, bodySize(target))).key(0, pose().forward(target.getBbWidth() * .4f)), target, new Vec3(0, target.getBbHeight() * .6, 0), yaw(target.position(), from));
        eyes.burst(SCRAP, chest(target), 5, .04, .16);
        FoolSounds.play(eyes, chest(target), "dagger_cuts", .8f, 1f);
    }

    /** One sticks in stone, as a step, for 'ticks'. 'wall' is where its point went in, 'way' how it flew. 'you' alone sees how far up they go. */
    public static void sticks(Eyes eyes, ServerPlayer you, Vec3 wall, Vec3 way, int ticks, String tag) {
        eyes.facing(SHELF.comes("dagger_stuck", 7, ticks).tag(tag), wall, way);
        eyes.burst(DUST_CLOUD.size(.12f).endSize(.25f), wall, 4, .02, .06);
        if (you != null) Eyes.only(you).facing(SHELF.living("dagger_steps", ticks, 8).tag(tag), wall.subtract(way.normalize().scale(.5)), way);
        FoolSounds.play(eyes, wall, "dagger_sticks", .8f, 1f);
    }

    /** From Sequence 5 on they fly back into your sleeve on threads: there after ticks(...). */
    public static void back(Eyes eyes, Vec3 from, LivingEntity to) {
        Vec3 hand = hand(to, eyes), way = hand.subtract(from);
        int ticks = ticks(way.length());
        eyes.facing(SHELF.turning("dagger_flies", ticks + 1, 1).scale(.8f).fade(0, 1).key(ticks, pose().forward((float) way.length())), from, way);
        eyes.between(SHELF.living("dagger_thread", ticks + 2, 2).fade(1, 2), from, hand);
        eyes.later(ticks, () -> FoolSounds.play(eyes, chest(to), "daggers_back", .7f, 1f));
    }

    /** From Sequence 3 on every cut opens again three seconds later. */
    public static void opensAgain(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("cuts_open", 14).scale(bodySize(target)), target, 0);
        eyes.burst(BLOOD, chest(target), 8, .04, .14);
        eyes.about(HAZE, chest(target), .8, 1, 3);
        FoolSounds.play(eyes, chest(target), "cuts_open", 1f, 1f);
    }

    /** The cane strikes at this tick. */
    public static final int CANE_STRIKES = 4;

    /** Within 3 blocks they are a cane that knocks people back. */
    public static void cane(Eyes eyes, LivingEntity who, LivingEntity target) {
        eyes.held(SHELF.of("cane").lifetime(12).fade(1, 3).scale(.8f).key(0, pose().forward(.7f).right(.5f).yaw(-60).pitch(70)).key(CANE_STRIKES + 1, pose().yaw(70), Ease.IN).key(12, pose().yaw(80)), who, who.getBbHeight() * .55);
        eyes.at(SHELF.run("cane_swings", 10), who.position().add(0, who.getBbHeight() * .55, 0), who.yBodyRot);
        eyes.later(CANE_STRIKES, () -> {
            eyes.burst(SCRAP, chest(target), 8, .06, .2);
            FoolSounds.play(eyes, chest(target), "cane", 1f, 1f);
        });
    }

    /** The cane in a hand, for a pose. */
    public static void caneHeld(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.still("cane", 0, ticks).scale(.8f).tag(tag).key(0, pose().forward(.35f).right(.6f)), who, who.getBbHeight() * .55);
    }

    /** From above they are bricks: this one falls 'blocks' far onto a head and is there after 'ticks'. */
    public static void brick(Eyes eyes, LivingEntity target, double blocks, int ticks) {
        eyes.on(SHELF.still("brick", 0, ticks + 1).fade(1, 0).scale(.7f).spin(20f).key(0, pose().up((float) blocks)).key(ticks, pose().up(0f), Ease.IN), target, new Vec3(0, target.getBbHeight(), 0), 0);
        eyes.later(ticks, () -> {
            eyes.at(SHELF.run("brick_hits", 16).scale(Math.min(2, wideSize(target))), top(target), 0);
            eyes.burst(SCRAP, top(target), 8, .05, .18);
            FoolSounds.play(eyes, top(target), "brick", 1f, 1f);
        });
    }

    // =========================
    // Paper Figurine
    // =========================

    /** You fold it between both hands for so long. */
    public static final int FOLDED = 40;

    public static void folds(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.run("figurine_folds", FOLDED).scale(.6f).fade(2, 2).key(0, pose().forward(.65f).yaw(180)), who, who.getBbHeight() * .65);
        eyes.later(FOLDED - 4, () -> eyes.held(SHELF.still("figurine_folded", 0, 12).key(0, pose().forward(.6f)).key(12, pose().forward(.3f).right(.4f).up(-.2f), Ease.IN), who, who.getBbHeight() * .6));
        for (int t = 0; t < FOLDED; t += 13) eyes.later(t, () -> FoolSounds.play(eyes, chest(who), "figurine_folded", .5f, 1f));
    }

    /** A blow that would have cost you a third of your health hits paper: a figure of your size is torn where you stood, and you stand at 'now'. */
    public static void takesTheBlow(Eyes eyes, Vec3 was, float yaw, float size, LivingEntity now) {
        eyes.at(SHELF.run("figurine_takes", 20).scale(size), was, yaw);
        eyes.burst(SCRAP, was.add(0, size, 0), 22, .05, .25);
        eyes.at(SHELF.back("figurine_guise", 14).scale(bodySize(now)), now.position(), now.yBodyRot);
        FoolSounds.play(eyes, was.add(0, 1, 0), "figurine_takes_it", 1.2f, 1f);
    }

    /** The image takes over from the paper at this tick: spawn it then. */
    public static final int GETS_UP = 16;

    /** It is thrown to the ground and gets up as you. */
    public static void getsUp(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("figurine_grows", GETS_UP + 6), at, yaw);
        eyes.about(SCRAP, at.add(0, .8, 0), .8, 1.4, 8);
        FoolSounds.play(eyes, at, "figurine_grows", .9f, 1f);
    }

    /** It believes that it is you: light runs over it and leaves a person behind. */
    public static void guise(Eyes eyes, LivingEntity image) {
        eyes.worn(SHELF.run("figurine_guise", 16).scale(bodySize(image)), image, 0);
    }

    /** One that only stands there, one block high, and waves. */
    public static void figurine(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("figurine", ticks, 6).tag(tag), at, yaw);
    }

    /** Fire is the end of it. */
    public static void burns(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.run("figurine_burns", 26).scale(size), at, yaw);
        eyes.about(EMBER, at.add(0, size * .6, 0), size * .6, size, 12);
        FoolSounds.play(eyes, at, "figurine_burns", .8f, 1f);
    }

    /** From Sequence 3 on one sits in your chest in place of your heart: seen for a moment when something meant for the heart hits paper. */
    public static void heart(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.living("figurine_heart", 34, 5).scale(bodySize(who)).fade(4, 10).key(0, pose().forward(who.getBbWidth() * .6f)), who, who.getBbHeight() * .66);
        eyes.burst(SCRAP, chest(who), 12, .04, .16);
        FoolSounds.play(eyes, chest(who), "figurine_takes_it", 1f, .85f);
    }

    /** Torn paper stays on the ground when a show is over. */
    public static void scraps(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.still("scraps", 0, ticks).fade(4, 20).tag(tag), at.add(0, .02, 0), eyes.level().getRandom().nextInt(360));
    }
}
