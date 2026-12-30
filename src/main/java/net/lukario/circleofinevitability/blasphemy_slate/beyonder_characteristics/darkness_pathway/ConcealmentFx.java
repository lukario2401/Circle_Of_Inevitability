package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 5: Concealment. Dark Mist, Cut the Ties, Cross Out, Erase, Erase a Part, Unwritten, Reveal, the Concealed World, the Symbols and the Tenebrous Heaven.
 * Visual only: nobody is hidden, no block is touched.
 */
public final class ConcealmentFx {

    private ConcealmentFx() {}

    // =========================
    // Dark Mist
    // =========================

    /** The mist closes round somebody and stays for 'ticks'. */
    public static void mist(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.run("dark_mist_comes", 14).scale(bodySize(who)).fade(2, 4), who, 0);
        mistStands(eyes, who, ticks, 10, tag);
        eyes.about(MIST, chest(who), 2, 2, 12);
        DarknessSounds.play(eyes, chest(who), "mist", 1f, 1f);
    }

    /** Only the mist: again for somebody who has just come near; or on whatever stays behind as a lure from Sequence 2 on. */
    public static void mistStands(Eyes eyes, Entity who, int ticks, int delay, String tag) {
        eyes.worn(SHELF.living("dark_mist", ticks, 9).scale(bodySize(who)).spin(.7f).delay(delay).tag(tag).fade(5, 8), who, 0);
    }

    /** It lifts. */
    public static void mistLifts(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.worn(SHELF.back("dark_mist_comes", 12).scale(bodySize(who)), who, 0);
    }

    /** The first blow out of the mist tears it open. */
    public static void mistStrikes(Eyes eyes, LivingEntity who, LivingEntity target, String tag) {
        mistLifts(eyes, who, tag);
        eyes.at(SHELF.run("mist_strikes", 11).scale(1.1f * bodySize(who)), who.position(), yaw(who.position(), target.position()));
        NightFx.crescentHits(eyes, target, target.position().subtract(who.position()));
        eyes.burst(MIST, chest(who), 14, .08, .3);
        DarknessSounds.play(eyes, chest(who), "mist_strikes", 1.2f, 1f);
    }

    // =========================
    // Cut the Ties
    // =========================

    /** The threads that led to them are cut at this tick. */
    public static final int TIES_CUT = 9;

    public static void cutsTies(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("ties_cut", 24).scale(bodySize(who)), who, 0);
        eyes.later(TIES_CUT, () -> {
            eyes.burst(GLEAM, chest(who), 18, .08, .26);
            eyes.about(GLOOM, chest(who), 1.4, 1.8, 8);
            DarknessSounds.play(eyes, chest(who), "ties_cut", 1.1f, 1f);
        });
    }

    /** A mystical tie made visible: for you, when you follow it back to who held it. Again every 10 ticks. */
    public static void tie(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.between(SHELF.living("tie", 11, 4).fade(1, 1), from, to);
    }

    // =========================
    // Cross Out
    // =========================

    /** While you draw with your eyes: the pencil at the end of the line. Call it with each new point; again every tick or two. */
    public static void draws(Eyes eyes, Vec3 last, Vec3 now, String tag) {
        if (last.distanceTo(now) > .05) eyes.between(SHELF.turning("cross_line", 30, 3).fade(0, 14).tag(tag), last, now);
        eyes.at(SHELF.turning("pencil", 3, 1).scale(1.6f).fade(0, 1), now, yaw(last, now));
        eyes.about(LEAD, now, .2, .2, 2);
        DarknessSounds.play(eyes, now, "pencil_line", .7f, 1f);
    }

    /** Something the line crossed is crossed out. */
    public static void crossedOut(Eyes eyes, LivingEntity target, LivingEntity you) {
        eyes.on(SHELF.of("cross_cut").lifetime(22).fade(0, 6).scale(bodySize(target)).key(0, pose().frame(0)).during(2, 2, pose().frame(1)).during(4, 4, pose().frame(2)).during(15, 15, pose().frame(3)),
                target, new Vec3(0, target.getBbHeight() * .5, 0), Eyes.facingYaw(target, you));
        crossesOut(eyes, chest(target));
    }

    /** ...a block, a ward, whatever has no body. */
    public static void crossedOut(Eyes eyes, Vec3 what, float yaw, float size) {
        eyes.at(SHELF.of("cross_cut").lifetime(20).fade(0, 6).scale(size).key(0, pose().frame(1)).during(4, 4, pose().frame(2)).during(14, 14, pose().frame(3)), what, yaw);
        crossesOut(eyes, what);
    }

    private static void crossesOut(Eyes eyes, Vec3 at) {
        eyes.burst(LEAD, at, 12, .04, .16);
        DarknessSounds.play(eyes, at, "crossed_out", 1f, 1f);
    }

    /** Sequence 0: whoever stands where two lines meet. */
    public static void crossedTwice(Eyes eyes, LivingEntity target, LivingEntity you) {
        eyes.on(SHELF.run("cross_twice", 18).scale(1.3f * bodySize(target)), target, new Vec3(0, target.getBbHeight() * .5, 0), Eyes.facingYaw(target, you));
        eyes.burst(LEAD.size(.1f), chest(target), 30, .08, .35);
        DarknessSounds.play(eyes, chest(target), "crossed_out", 1.8f, .7f);
    }

    // =========================
    // Erase
    // =========================

    /** Nothing of them is left at this tick: hide the body at DRAWN, when they have become a drawing. */
    public static final int ERASED = 20, DRAWN = 2;

    /** Somebody turns into a drawing of themselves and is rubbed out from the feet up. */
    public static void erase(Eyes eyes, LivingEntity target) {
        float size = bodySize(target);
        eyes.at(SHELF.run("erased", ERASED + 2).fade(0, 1).scale(size), target.position(), target.yBodyRot);
        for (int i = 0; i < 4; i++) {
            Vec3 at = target.position().add(0, target.getBbHeight() * (.15 + .23 * i), 0).add(ahead(target.yBodyRot, .35 * size));
            eyes.later(i * ERASED / 4, () -> {
                eyes.at(SHELF.turning("eraser", 7, 1).scale(.6f * size).fade(1, 2), at, target.yBodyRot);
                eyes.about(CRUMB, at, .7 * size, .2, 6);
            });
        }
        DarknessSounds.play(eyes, chest(target), "erased", 1.2f, 1f);
    }

    /** Only you see it: a few lines the eraser missed, where they were, for as long as they are gone. */
    public static void erasedRest(ServerPlayer you, Vec3 at, float yaw, float size, int ticks, String tag) {
        Eyes.only(you).at(SHELF.still("erased_rest", 0, ticks).scale(size).tag(tag), at, yaw);
    }

    /** They are drawn again, from the head down; show the body at ERASED - DRAWN. */
    public static void erasedBack(Eyes eyes, Vec3 at, float yaw, float size, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("erased", ERASED).scale(size).fade(0, 1), at, yaw);
        eyes.about(LEAD, at.add(0, size, 0), .8 * size, 1.6 * size, 14);
        DarknessSounds.play(eyes, at, "erased_back", 1f, 1f);
    }

    // =========================
    // Erase a Part
    // =========================

    /** What can be rubbed out of a body. The id is the last part of the model erase_&lt;id&gt; and of the icon erase_the_&lt;id&gt;. */
    public enum Part {
        HEAD("head", "The head"), ARMS("arms", "The arms"), LEGS("legs", "The legs"), BODY("body", "The body");

        public final String id, title;

        Part(String id, String title) {
            this.id = id;
            this.title = title;
        }

        /** What somebody aims at on a body: 'height' 0 at the feet to 1 at the crown, 'aside' how far from its middle in half widths. */
        public static Part at(double height, double aside) {
            if (height > .8) return HEAD;
            if (height < .42) return LEGS;
            return Math.abs(aside) > .55 ? ARMS : BODY;
        }
    }

    /** It is a drawing that is rubbed out, and it stays gone for 'ticks'. */
    public static void erasePart(Eyes eyes, LivingEntity target, Part part, int ticks, String tag) {
        eyes.worn(SHELF.comes("erase_" + part.id, 14, ticks).fade(1, 6).scale(1.12f * bodySize(target)).tag(tag), target, 0);
        eyes.later(3, () -> eyes.about(CRUMB, target.position().add(0, target.getBbHeight() * (part == Part.HEAD ? .9 : part == Part.LEGS ? .25 : .6), 0), .8, .3, 12));
        DarknessSounds.play(eyes, chest(target), "part_erased", 1.1f, 1f);
    }

    /** A shot: it becomes a drawing of itself in the air and never existed. */
    public static void eraseShot(Eyes eyes, Vec3 shot, Vec3 way) {
        eyes.facing(SHELF.run("erase_shot", 12), shot, way);
        eyes.about(CRUMB, shot, .5, .2, 7);
        DarknessSounds.play(eyes, shot, "part_erased", .9f, 1.3f);
    }

    /** The ground: a hole of 8 by 8 blocks, 12 deep, as if it were only drawn on paper. 'corner middle' is the middle of its rim. */
    public static void eraseGround(Eyes eyes, Vec3 middle, int ticks, String tag) {
        eyes.at(SHELF.still("hole", 0, ticks).tag(tag).fade(4, 6), middle, 0);
        for (int i = 0; i < 4; i++) eyes.about(CRUMB.size(.1f), beside(middle, 90 * i, 3.6, 0).add(0, .3, 0), 5, .3, 10);
        DarknessSounds.play(eyes, middle, "ground_gone", 1.4f, 1f);
    }

    public static void groundBack(Eyes eyes, Vec3 middle, String tag) {
        eyes.clear(middle, tag);
        eyes.about(LEAD.size(.1f), middle.add(0, .2, 0), 8, .2, 40);
        DarknessSounds.play(eyes, middle, "erased_back", 1.2f, .8f);
    }

    /** Only you and your friends: a dashed outline round each block you have hidden. Again every 'ticks'. */
    public static void hiddenBlocks(Eyes friends, Collection<BlockPos> blocks, int ticks, String tag) {
        for (BlockPos block : blocks) friends.at(SHELF.turning("hidden_block", ticks, 5).tag(tag).fade(0, 1), Vec3.atBottomCenterOf(block), 0);
    }

    // =========================
    // Unwritten
    // =========================

    /** It is crossed out at this tick: nothing happens then. */
    public static final int CROSSED = 9;

    /** What they are about to do stands before them for a moment, in three lines, and the middle one is rubbed away. */
    public static void unwritten(Eyes eyes, LivingEntity target, LivingEntity you) {
        eyes.on(SHELF.run("unwritten", 22).scale(Math.min(2, wideSize(target))), target, new Vec3(0, target.getBbHeight() * .75, 0).add(ahead(Eyes.facingYaw(target, you), .75 * wideSize(target))), Eyes.facingYaw(target, you));
        eyes.later(CROSSED, () -> eyes.about(CRUMB, chest(target).add(0, .3, 0), .9, .3, 10));
        DarknessSounds.play(eyes, chest(target), "unwritten", 1.2f, 1f);
    }

    /** You have put your finger on it: a small mark that waits over them, only for you. */
    public static void unwrittenWaits(ServerPlayer you, LivingEntity target, int ticks, String tag) {
        Eyes.only(you).over(SHELF.turning("pencil", ticks, 4).scale(.7f).tag(tag), target, .35, you);
    }

    // =========================
    // Reveal
    // =========================

    /** The silver line has run over somebody 'far' blocks away at this tick. */
    public static int revealed(double radius, double far) {
        return 6 + (int) Math.ceil(REVEALS * Math.clamp(far / Math.max(1, radius), 0, 1));
    }

    private static final int REVEALS = 16;

    public static void reveal(Eyes eyes, LivingEntity who, double radius) {
        eyes.held(SHELF.run("reveal_eye", 26).key(0, pose().forward(.8f).right(.3f)), who, who.getBbHeight() * .72);
        eyes.at(widened(SHELF.run("reveal_sweep", REVEALS + 6), (float) radius / 6).delay(6), who.position().add(0, .05, 0), 0);
        eyes.ring(SILVER_DUST.size(.12f), who.position().add(0, .4, 0), 1.5, 48, Math.min(1.4, radius / 24));
        DarknessSounds.play(eyes, chest(who), "reveal", 1.4f, 1f);
    }

    /** Somebody hidden stands there in an outline of silver pencil, for 'ticks'. */
    public static void isRevealed(Eyes eyes, Entity one, int ticks, String tag) {
        eyes.worn(SHELF.turning("revealed", ticks, 4).scale(bodySize(one)).tag(tag), one, 0);
        eyes.about(SILVER_DUST, chest(one), one.getBbWidth() * 1.6, one.getBbHeight(), 10);
        DarknessSounds.play(eyes, chest(one), "erased_back", .7f, 1.3f);
    }

    /** What happened here, as a drawing that stands up out of a sheet of paper. */
    public static void scene(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.turning("scene", ticks, 7).tag(tag).fade(8, 12), at, yaw);
        DarknessSounds.play(eyes, at, "scene", 1f, 1f);
    }

    /** The characteristic has come out at this tick. */
    public static final int CHARACTERISTIC_OUT = 30;

    /** It is pulled out of a Beyonder, clean, toward you. */
    public static void characteristic(Eyes eyes, LivingEntity from, LivingEntity you) {
        eyes.at(SHELF.run("characteristic_drawn", CHARACTERISTIC_OUT + 4).during(CHARACTERISTIC_OUT / 2, CHARACTERISTIC_OUT + 4, pose().forward(1.2f), Ease.OUT), chest(from), yaw(from.position(), you.position()));
        eyes.about(SILVER_DUST, chest(from), 1.2, 1.2, 16);
        DarknessSounds.play(eyes, chest(from), "characteristic", 1.2f, 1f);
    }

    // =========================
    // Concealed World
    // =========================

    /** They are gone at this tick: move them then. */
    public static final int WORLD_TAKES = 26;

    /** Round whoever is pulled in, the walls of a monastery draw themselves, line by line. */
    public static void worldOpens(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.run("world_opens", WORLD_TAKES + 4).scale((float) Math.max(1, radius / 4)), at, 0);
        eyes.later(WORLD_TAKES, () -> eyes.about(LEAD.size(.1f), at.add(0, 1.5, 0), radius, 3, 40));
        DarknessSounds.play(eyes, at, "world_opens", 1.6f, 1f);
    }

    /**
     * What a monastery is made of. The builder of the world picks and turns the pieces (the monastery is another one every time) and shows them with {@link #builds};
     * 'width' and 'depth' are the ground each covers, in blocks.
     */
    public enum Building {
        GATE("monastery_gate", 6, 2), TOWER("monastery_tower", 3, 3), HALL("monastery_hall", 7, 10), WALL("monastery_wall_piece", 4, 1), CLOISTER("monastery_cloister", 5, 2),
        TREE("monastery_tree", 3, 3), WELL("monastery_well", 2, 2), GRAVES("monastery_grave", 3, 2);

        public final String model;
        public final int width, depth;

        Building(String model, int width, int depth) {
            this.model = model;
            this.width = width;
            this.depth = depth;
        }
    }

    /** One building of it, for 'ticks'. The well's water shines: it is the way out. */
    public static void builds(Eyes eyes, Building building, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living(building.model, ticks, 14).tag(tag).fade(10, 10), at, yaw);
    }

    /** The whole of it as it was first built, 22 by 26 blocks, its floor at the height of 'at'; and the moon over it. */
    public static void monastery(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("monastery", 0, ticks).tag(tag).fade(20, 20), at, yaw);
        NightFx.nightMoon(eyes, beside(at, yaw, 30, 14).add(0, 34, 0), at, ticks, tag);
    }

    /** Somebody jumps into the moon in the well, and is free. */
    public static void intoTheWell(Eyes eyes, Vec3 well) {
        TideFx.splash(eyes, well.add(0, .8, 0), 1.6f);
        eyes.burst(GLEAM.size(.14f), well.add(0, 1, 0), 26, .06, .3);
        DarknessSounds.play(eyes, well, "well", 1.2f, 1f);
    }

    /** The world is rubbed out. */
    public static void worldEnds(Eyes eyes, Vec3 at, String tag) {
        eyes.clear(at, tag);
        eyes.about(CRUMB.size(.12f), at.add(0, 3, 0), 20, 6, 60);
        DarknessSounds.play(eyes, at, "world_ends", 1.6f, 1f);
    }

    // =========================
    // Symbols of Concealment and Terror
    // =========================

    /** You are signs at this tick: hide the body then. */
    public static final int ARE_SIGNS = 14;
    /** So many different signs there are: symbol_0 to symbol_11. */
    public static final int SIGNS = 12;

    /** You fall apart into hundreds of crimson signs in the dark, 'radius' blocks around, for 'ticks'. */
    public static void symbols(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        Vec3 at = who.position();
        eyes.at(SHELF.back("symbols_gather", ARE_SIGNS + 2).scale(bodySize(who)), at, who.yBodyRot);
        eyes.at(SHELF.still("symbols_ground", 0, 40).fade(4, 20).spin(1).key(0, pose().scale(.3f)).key(40, pose().scale((float) radius / 5)), at.add(0, .05, 0), 0);
        eyes.later(ARE_SIGNS, () -> symbolsStand(eyes, at, radius, ticks, tag));
        DarknessSounds.play(eyes, chest(who), "symbols", 2f, 1f);
    }

    /** Only the signs: clouds of them one inside the other, and single ones near the ground where people are. */
    public static void symbolsStand(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        RandomSource random = eyes.level().getRandom();
        Vec3 middle = at.add(0, Math.min(6, radius * .25), 0);
        for (float size : new float[]{(float) radius / 3, (float) radius / 5, (float) radius / 10}) {
            eyes.at(SHELF.living("symbols_cloud", ticks, 20).scale(size, size * .55f, size).spin(4f / size).tag(tag).fade(8, 14), middle, random.nextInt(360));
        }
        for (int i = 0; i < 40; i++) {
            Vec3 spot = Spells.spotAround(at, random.nextInt(360), Math.sqrt(random.nextDouble()) * radius).add(0, .8 + random.nextDouble() * 5, 0);
            eyes.at(SHELF.still("symbol_" + random.nextInt(SIGNS), 0, ticks).scale(.7f + random.nextFloat()).spin(random.nextFloat() * 3 - 1.5f).tag(tag).fade(10, 14)
                    .during(0, ticks, pose().up(random.nextFloat() * 3 - 1.5f)), spot, random.nextInt(360));
        }
    }

    /** At the end they come together where you choose to stand and become you: show the body at ARE_SIGNS. */
    public static void symbolsGather(Eyes eyes, Vec3 old, Vec3 at, float yaw, String tag) {
        eyes.clear(old, tag);
        eyes.at(SHELF.run("symbols_gather", ARE_SIGNS + 4), at, yaw);
        eyes.ring(GLEAM.size(.14f), at.add(0, 1, 0), 3, 40, -.16);
        DarknessSounds.play(eyes, at, "symbols", 1.2f, 1.5f);
    }

    // =========================
    // Tenebrous Heaven
    // =========================

    /** You name a place, and it isn't in the world any more: darkness rises at its edge and shuts over it. */
    public static void heavenTakes(Eyes eyes, Vec3 at, double radius) {
        NightFx.surge(eyes, at, radius, 40);
        eyes.ringOf(SHELF.still("domain_wall", 0, 90).scale(1, 4, 1).fade(20, 30).during(0, 0, pose().up(-16f)).during(0, 50, pose().up(0f), Ease.IN_OUT), at, radius, 4);
        heavenPalace(eyes, at.add(0, 40, radius), at, 120, "");
        DarknessSounds.playFor(eyes, "heaven", 1f, 1f);
    }

    /** The black palace on its rock in the sky of your Kingdom, turned to 'seenFrom'. */
    public static void heavenPalace(Eyes eyes, Vec3 sky, Vec3 seenFrom, int ticks, String tag) {
        eyes.at(SHELF.still("heaven_palace", 0, ticks).scale(3).tag(tag).fade(30, 30).during(0, ticks, pose().up(1.5f)), sky, yaw(sky, seenFrom));
    }

    /** The throne in the middle of it. */
    public static void heavenThrone(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("heaven_throne", 0, ticks).tag(tag), at, yaw);
    }

    /** It is open at this tick. */
    public static final int GATE_OPEN = 14;

    /** A dark doorway leads into it for whoever is invited, for 'ticks'. */
    public static void heavenGate(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comesAlive("heaven_gate", GATE_OPEN, 5, ticks, 10).tag(tag), at, yaw);
        DarknessSounds.play(eyes, at, "world_opens", .8f, 1.2f);
    }

    /** Whoever is thrown in stays: three black rings turn round them, a crescent lock over them. */
    public static void heavenSeal(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.worn(SHELF.living("heaven_seal", ticks, 10).scale(bodySize(one)).tag(tag).fade(10, 10), one, 0);
        DarknessSounds.play(eyes, chest(one), "goes_under", .9f, .7f);
    }
}
