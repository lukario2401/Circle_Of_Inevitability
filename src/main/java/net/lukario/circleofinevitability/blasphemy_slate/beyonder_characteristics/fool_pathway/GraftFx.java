package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 3: Grafting. The Air Bullet, a wound moved to an arm, every flame, quick hands, and from Sequence 1 on whatever is sewn together that never belonged together.
 * The sign of it is a seam: twine, stitches, a knot. The Star has its own class, StarFx. Visual only.
 */
public final class GraftFx {

    private GraftFx() {}

    // =========================
    // Air Bullet
    // =========================

    /** What the bullet is at a Sequence, with its speed in blocks a tick. */
    public enum Shot {
        BULLET("air_bullet", "air_bullet", 1f, 3.2), RIFLE("air_bullet", "air_bullet", 1.25f, 4.2), STEAM("air_bullet", "air_steam", 1.5f, 4.6), CANNON("air_bullet", "air_cannon", 2.4f, 4),
        ARTILLERY("air_shell", "air_artillery", 1f, 3.4);

        final String model, sound;
        final float size;
        public final double speed;

        Shot(String model, String sound, float size, double speed) {
            this.model = model;
            this.sound = sound;
            this.size = size;
            this.speed = speed;
        }

        public static Shot of(int sequence) {
            return sequence >= 7 ? BULLET : sequence == 6 ? RIFLE : sequence == 5 ? STEAM : sequence == 4 ? CANNON : ARTILLERY;
        }

        /** It is there after so many ticks. */
        public int ticks(double blocks) {
            return Math.max(1, (int) Math.ceil(blocks / speed));
        }
    }

    /** You snap your fingers: a ring of air bursts forward at 'from'. From Sequence 1 on that is one step beside the target. */
    public static void snap(Eyes eyes, Vec3 from, Vec3 way) {
        eyes.facing(SHELF.run("air_snap", 7).scale(.8f), from, way);
        FoolSounds.play(eyes, from, "snap", 1f, 1f);
    }

    /** It flies 'blocks' far: there after shot.ticks(blocks), and then hits(...), bounces(...) or nothing. */
    public static void shoots(Eyes eyes, Vec3 from, Vec3 way, double blocks, Shot shot) {
        int ticks = shot.ticks(blocks);
        eyes.facing(SHELF.turning(shot.model, ticks + 1, 1).scale(shot.size).fade(0, 1).key(ticks, pose().forward((float) blocks)), from, way);
        Vec3 step = way.normalize();
        eyes.line(shot == Shot.STEAM ? STEAM : HAZE.color(0x40E8ECF0).size(.12f).endSize(.35f), from.add(step), from.add(step.scale(Math.max(1, blocks))), shot == Shot.STEAM ? 1.4 : .5);
        FoolSounds.play(eyes, from, shot.sound, shot == Shot.ARTILLERY ? 2.4f : shot == Shot.CANNON ? 1.8f : 1.2f, 1f);
    }

    /** It goes through somebody or something. 'way' is how it flew. A cannon and the artillery burst as well. */
    public static void hits(Eyes eyes, Vec3 at, Vec3 way, Shot shot) {
        eyes.facing(SHELF.run("air_hits", 10).scale(Math.min(2, shot.size)), at, way.scale(-1));
        if (shot == Shot.CANNON || shot == Shot.ARTILLERY) {
            eyes.at(SHELF.run("air_cannon", 13).scale(shot == Shot.CANNON ? 1.6f : 2.2f), at, 0);
            eyes.about(DUST_CLOUD, at, 4, 1, 12);
            eyes.burst(ROCK, at, 10, .1, .35);
        }
        eyes.cone(DUST_CLOUD.size(.16f).endSize(.4f), at, way, 40, 7, .05, .2);
        FoolSounds.play(eyes, at, "air_hits", 1.1f, shot == Shot.CANNON || shot == Shot.ARTILLERY ? .75f : 1f);
    }

    /** From Sequence 2 on a wall turns it round. 'out' is the way the wall faces. Then shoots(...) again from there. */
    public static void bounces(Eyes eyes, Vec3 at, Vec3 out) {
        eyes.facing(SHELF.run("air_bounce", 8), at, out);
        eyes.cone(DUST_CLOUD.size(.14f).endSize(.3f), at, out, 70, 5, .04, .12);
        FoolSounds.play(eyes, at, "air_bounces", 1f, 1f);
    }

    // =========================
    // Damage Transfer
    // =========================

    /** The wound is where it shall be at this tick. */
    public static final int WOUND_MOVED = 9;

    /** You put your hand on a wound of 'one' and it slides along a thread to an arm (or a leg), where a band of stitches is left. */
    public static void woundMoves(Eyes eyes, LivingEntity one, boolean leg) {
        float size = bodySize(one), high = one.getBbHeight();
        Vec3 breast = beside(one, one.yBodyRot, one.getBbWidth() * .55, 0).add(0, high * .68, 0), limb = beside(one, one.yBodyRot, .05, one.getBbWidth() * (leg ? .2 : .62)).add(0, high * (leg ? .22 : .55), 0);
        eyes.facing(SHELF.living("wound", 8, 3).scale(size).fade(1, 3), breast, ahead(one.yBodyRot, 1));
        eyes.between(SHELF.run("wound_moves", WOUND_MOVED + 2).scale(size), breast, limb);
        eyes.later(WOUND_MOVED, () -> eyes.on(SHELF.comes("wound_sewn", 8, 50).scale(size).fade(0, 14).key(0, pose().right(one.getBbWidth() * (leg ? .2f : .62f))), one, new Vec3(0, high * (leg ? .22 : .55), 0), one.yBodyRot));
        eyes.about(TWINE, limb, .3, .4, 4);
        FoolSounds.play(eyes, breast, "wound_moves", .9f, 1f);
    }

    /** It goes to somebody else: a puppet, a figurine, or from Sequence 1 on whoever did it. It hits them at WOUND_MOVED. */
    public static void woundGiven(Eyes eyes, LivingEntity from, LivingEntity to) {
        eyes.between(SHELF.run("wound_moves", WOUND_MOVED + 3).scale(1.4f, 1.4f, 1), chest(from), chest(to));
        eyes.later(WOUND_MOVED, () -> {
            eyes.on(SHELF.living("wound", 16, 3).scale(bodySize(to)).fade(0, 6).key(0, pose().forward(to.getBbWidth() * .55f)), to, new Vec3(0, to.getBbHeight() * .65, 0), to.yBodyRot);
            eyes.burst(BLOOD, chest(to), 9, .05, .18);
        });
        FoolSounds.play(eyes, chest(from), "wound_given", 1f, 1f);
    }

    // =========================
    // Flames
    // =========================

    /** You are gone at the first and there at the second: move somebody at FLAME_GONE, call outOfTheFlame there. */
    public static final int FLAME_GONE = 7;

    /** Flaming Jump: 'who' steps into a fire. */
    public static void intoTheFlame(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("flame_in", 12).scale(bodySize(who)), who.position(), who.yBodyRot);
        eyes.about(FLAME, chest(who), 1, 1.6, 16);
        FoolSounds.play(eyes, chest(who), "into_the_flame", 1f, 1f);
    }

    /** And out of another one. */
    public static void outOfTheFlame(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("flame_out", 14).scale(bodySize(who)), who.position(), who.yBodyRot);
        eyes.burst(EMBER, chest(who), 18, .05, .2);
        FoolSounds.play(eyes, chest(who), "out_of_the_flame", 1f, 1f);
    }

    /** Only you: the thread that burns between two fires you could go through. */
    public static void flameWay(ServerPlayer you, Vec3 from, Vec3 to, int ticks, String tag) {
        Eyes.only(you).along(SHELF.living("flame_way", ticks, 3).scale(1.6f, 1.6f, 4).tag(tag), 4, from, to);
    }

    /** A flame rises where you point: from Sequence 4 on it comes out of a seam in the air ('fromTheAir'). */
    public static void flameRises(Eyes eyes, Vec3 at, float size, boolean fromTheAir) {
        if (fromTheAir) eyes.at(SHELF.living("flame_air", 18, 2).scale(size).fade(3, 6), at.add(0, 1.6 * size, 0), 0);
        eyes.about(FLAME, at.add(0, .4 * size, 0), size, .8 * size, (int) (10 * size));
        FoolSounds.play(eyes, at, "flames_rise", 1f, 1f);
    }

    /** It is put out. */
    public static void flameDies(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.run("flame_dies", 16).scale(size), at, 0);
        FoolSounds.play(eyes, at, "flames_sink", .8f, 1f);
    }

    /** The whip snaps at this tick, at its end. */
    public static final int WHIP_SNAPS = 6;

    public static void whip(Eyes eyes, LivingEntity who, Vec3 end) {
        Vec3 hand = hand(who, eyes);
        float far = (float) end.distanceTo(hand);
        eyes.facing(SHELF.run("whip", 11).scale(Math.max(1.4f, far * .35f), Math.max(1.4f, far * .35f), far), hand, end.subtract(hand));
        eyes.later(WHIP_SNAPS, () -> {
            eyes.burst(SPARK, end, 10, .1, .35);
            eyes.burst(FLAME, end, 8, .03, .12);
        });
        FoolSounds.play(eyes, end, "fire_whip", 1.2f, 1f);
    }

    /** A flame in the shape of a ball flies on: there after 'ticks'. For the fire you pulled out of somebody, too. */
    public static void flameBall(Eyes eyes, Vec3 from, Vec3 to, int ticks) {
        Vec3 way = to.subtract(from);
        eyes.facing(SHELF.turning("flame_ball", ticks + 1, 1.5f).fade(1, 0).key(ticks, pose().forward((float) way.length())), from, way);
        FoolSounds.play(eyes, from, "flames_rise", .9f, 1.2f);
        eyes.later(ticks, () -> {
            eyes.burst(FLAME, to, 18, .06, .22);
            eyes.burst(EMBER, to, 10, .08, .25);
        });
    }

    /** It is in your hand at this tick. */
    public static final int FIRE_PULLED = 10;

    /** From Sequence 6 on: the fire of somebody who burns comes to your hand in one piece. */
    public static void flamePulled(Eyes eyes, LivingEntity burning, LivingEntity to) {
        eyes.on(SHELF.run("flame_pulled", 14).scale(bodySize(burning)), burning, Vec3.ZERO, yaw(burning.position(), to.position()));
        eyes.later(4, () -> eyes.homing(SHELF.turning("flame_ball", 7, 1.5f).scale(.7f), chest(burning), to, to.getBbHeight() * .6, 6));
        FoolSounds.play(eyes, chest(burning), "flames_sink", 1f, 1.15f);
    }

    /** From Sequence 5 on: flames go round with you. */
    public static void flameRing(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.turning("flame_ring", ticks, 2).tag(tag).fade(6, 8), who, 0);
        FoolSounds.play(eyes, chest(who), "flames_rise", 1f, .9f);
    }

    /** A fireball, a blast, a flash that waits: a ball of fire that stands still, tied with twine. It goes off, or not, after 'ticks'. */
    public static void flameWaits(Eyes eyes, Vec3 at, float size, int ticks, String tag) {
        eyes.at(SHELF.living("flame_waits", ticks, 3).scale(size).tag(tag).fade(2, 2), at, 0);
        eyes.burst(TWINE, at, 5, .03, .1);
        FoolSounds.play(eyes, at, "flame_waits", 1f, 1f);
    }

    /** From Sequence 1 on fire and frost have changed places: pale cold flames. */
    public static void coldFlames(Eyes eyes, Vec3 at, float size, int ticks, String tag) {
        eyes.at(SHELF.living("frost_flame", ticks, 4).scale(size).tag(tag).fade(4, 8), at, 0);
        eyes.about(FROST, at.add(0, .5 * size, 0), size, size, 6);
        FoolSounds.play(eyes, at, "cold_flame", 1f, 1f);
    }

    // =========================
    // Sleight of Hand
    // =========================

    /** The glove has it at this tick: take the thing then. */
    public static final int GLOVE_CLOSES = 6;

    /** Something at 'at' is in your sleeve. Up to Sequence 6 it can be heard; from 5 on call it with 'quiet'. */
    public static void takes(Eyes eyes, LivingEntity who, Vec3 at, boolean quiet) {
        eyes.at(SHELF.run("sleight", 12), at, yaw(at, who.position()));
        eyes.later(GLOVE_CLOSES, () -> eyes.burst(TWINE, at, 3, .02, .07));
        if (!quiet) FoolSounds.play(eyes, at, "in_the_sleeve", .7f, 1f);
    }

    /** What they hold has changed places at this tick. */
    public static final int HANDS_CHANGED = 6;

    public static void handsChange(Eyes eyes, LivingEntity one, LivingEntity other) {
        eyes.between(SHELF.run("hands_swap", 13).scale(1.5f, 1.5f, 1), hand(one, eyes), hand(other, eyes));
        FoolSounds.play(eyes, hand(one, eyes), "hands_change", 1f, 1f);
        FoolSounds.play(eyes, hand(other, eyes), "hands_change", 1f, 1.1f);
    }

    /** Give the thing at this tick. */
    public static final int OUT_OF_THE_HAT = 16;

    /** From Sequence 2 on you pull any ordinary thing out of nowhere: a hat, two ears, and a rabbit looks out. */
    public static void outOfTheHat(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.comes("out_of_the_hat", OUT_OF_THE_HAT, OUT_OF_THE_HAT + 16).scale(.6f).fade(2, 6).key(0, pose().forward(.9f).right(.2f).yaw(180)), who, who.getBbHeight() * .5);
        eyes.later(OUT_OF_THE_HAT, () -> eyes.burst(confetti(1), chest(who).add(ahead(who.yBodyRot, .9)), 5, .04, .12));
        FoolSounds.play(eyes, chest(who), "out_of_the_hat", 1f, 1f);
    }

    // =========================
    // Two Places
    // =========================

    /** One can walk through from this tick on. */
    public static final int SEAM_OPEN = 22;

    /** The air is cut open, 3 blocks wide and high, for 'ticks'. 'at' is the middle of its threshold; its middle stays empty for a Passage. Call it at both ends. */
    public static void twoPlaces(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.run("two_places_opens", SEAM_OPEN).tag(tag), at, yaw);
        eyes.at(SHELF.living("two_places", ticks - SEAM_OPEN + 1, 7).delay(SEAM_OPEN - 1).fade(1, 12).tag(tag), at, yaw);
        for (int i = 0; i < 5; i++) {
            double high = .5 + i * .55;
            eyes.later(i * 4, () -> eyes.about(TWINE, at.add(0, high, 0), 2.4, .3, 4));
        }
        FoolSounds.play(eyes, at.add(0, 1.5, 0), "seam", 1.4f, 1f);
    }

    /** Somebody walks through it. */
    public static void goesThrough(Eyes eyes, LivingEntity who) {
        eyes.about(HAZE, chest(who), .8, 1.4, 5);
        eyes.about(TWINE, chest(who), .8, 1.4, 3);
        FoolSounds.play(eyes, chest(who), "goes_through", .9f, 1f);
    }

    /** It is sewn up again. */
    public static void seamCloses(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("two_places_opens", 16), at, yaw);
        FoolSounds.play(eyes, at.add(0, 1.5, 0), "seam", 1f, .85f);
    }

    /** Somebody unpicks it, or it runs out by itself: the stitches jump. */
    public static void seamBreaks(Eyes eyes, Vec3 at, float yaw, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.run("knot_breaks", 14).scale(1.6f), at.add(0, 1.5, 0), yaw);
        eyes.about(TWINE, at.add(0, 1.5, 0), 3, 2.6, 16);
        FoolSounds.play(eyes, at.add(0, 1.5, 0), "seam_opens_again", 1.2f, 1f);
    }

    /** The sign that something is tied to something: a seam of stitches along the way between the two. */
    public static void tied(Eyes eyes, Vec3 from, Vec3 to, int ticks, String tag) {
        eyes.along(SHELF.living("seam_ray", ticks, 5).fade(4, 8).tag(tag), 1, from, to);
    }

    /** A single upright seam in the air, one block high. */
    public static void seam(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("seam", ticks, 6).fade(4, 8).tag(tag), at, yaw);
    }

    // =========================
    // No Way Out
    // =========================

    /** For 'ticks' the end of every way in this circle is sewn to its beginning. */
    public static void noWayOut(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        float wide = (float) radius;
        eyes.at(SHELF.still("no_way_out", 0, ticks).scale(1, 1, 1).fade(4, 20).tag(tag).key(0, pose().scale(.05f)).key(14, pose().scale(wide), Ease.OUT), at.add(0, .03, 0), 0);
        for (int i = 0; i < 6; i++) {
            Vec3 there = at.add(ahead(i * 60, radius - .6));
            float yaw = i * 60;
            eyes.at(SHELF.turning("way_turns", ticks, 2).scale(1.6f).delay(10).fade(8, 16).tag(tag), there.add(0, .1, 0), yaw);
        }
        eyes.at(SHELF.run("knot_ties", 16).scale(2.2f).fade(1, 6), at.add(0, 2.6, 0), 0);
        eyes.ring(TWINE, at.add(0, .3, 0), radius, 60, 0);
        FoolSounds.play(eyes, at.add(0, 1, 0), "no_way_out", 2f, 1f);
    }

    /** Somebody leaves it and comes back in on the other side: call it at both places. Shots do too. */
    public static void wayTurns(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.living("way_turns", 16, 2).scale(1.4f).fade(1, 6), at.add(0, .1, 0), yaw);
        eyes.about(TWINE, at.add(0, 1, 0), .8, 1.4, 6);
        FoolSounds.play(eyes, at.add(0, 1, 0), "way_turns", 1f, 1f);
    }

    // =========================
    // Skip the Middle, Another Target
    // =========================

    /** The two ends are sewn together at this tick: it is done, ripe, over, or it has passed. */
    public static final int SKIPPED = 11;

    /** The middle doesn't happen. 'over' is the place over the thing. */
    public static void skips(Eyes eyes, Vec3 over, float yaw) {
        eyes.at(SHELF.run("skip", 22), over.add(0, 1.4, 0), yaw);
        eyes.later(SKIPPED, () -> eyes.burst(TWINE, over.add(0, .6, 0), 8, .04, .14));
        FoolSounds.play(eyes, over, "skipped", 1.1f, 1f);
    }

    /** What everything will be aimed at from now on: an enemy, itself ('one'). */
    public static void otherTarget(Eyes eyes, LivingEntity aims, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.living("target_mark", ticks, 4).fade(5, 10).tag(tag), one, .7, null);
        aimTurned(eyes, aims, one == aims ? aims.position().add(0, 6, 0) : chest(one), ticks, tag);
    }

    /** The same for a stone. */
    public static void otherTarget(Eyes eyes, LivingEntity aims, Vec3 stone, int ticks, String tag) {
        eyes.at(SHELF.living("target_mark", ticks, 4).fade(5, 10).tag(tag), stone.add(0, 1.2, 0), yaw(stone, aims.position()));
        aimTurned(eyes, aims, stone, ticks, tag);
    }

    private static void aimTurned(Eyes eyes, LivingEntity aims, Vec3 at, int ticks, String tag) {
        eyes.on(SHELF.living("other_target", ticks, 3).scale(1.4f).fade(4, 8).tag(tag).key(0, pose().forward(aims.getBbWidth() * .5f)), aims, new Vec3(0, aims.getBbHeight() * .75, 0), yaw(aims.position(), at));
        FoolSounds.play(eyes, chest(aims), "other_target", 1.2f, 1f);
    }

    // =========================
    // Lend a Concept
    // =========================

    /** What a thing in your hand can lend. The id is the last part of the icon and of the model idea_&lt;id&gt;. One more: one line here, its model and its icon. */
    public enum Idea {
        LIGHT("light", "Light", Items.FEATHER), HEAVY("heavy", "Heavy", Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL), SLIPPERY("slippery", "Slippery", Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE),
        BURNING("burning", "Burning", Items.TORCH, Items.SOUL_TORCH), BRITTLE("brittle", "Brittle", Items.GLASS, Items.GLASS_PANE), DRY("dry", "Dry", Items.SPONGE), LOUD("loud", "Loud", Items.BELL),
        SOFT("soft", "Soft"), PRICKLY("prickly", "Prickly", Items.CACTUS), STICKY("sticky", "Sticky", Items.HONEY_BOTTLE, Items.HONEY_BLOCK), SLOW("slow", "Slow", Items.CLOCK),
        TARGET("target", "A target", Items.ARROW), DELICIOUS("delicious", "Delicious", Items.BREAD), YOUNG("young", "Young", Items.WHEAT_SEEDS), OPEN("open", "Open", Items.BOOK);

        public final String id, title;
        private final Set<Item> things;

        Idea(String id, String title, Item... things) {
            this.id = id;
            this.title = title;
            this.things = Set.of(things);
        }

        /** The idea of what somebody holds, or null. Every wool is soft, every kind of glass brittle. */
        public static Idea of(ItemStack held) {
            for (Idea idea : values()) if (idea.things.contains(held.getItem())) return idea;
            if (held.is(net.minecraft.tags.ItemTags.WOOL)) return SOFT;
            if (held.is(net.minecraftforge.common.Tags.Items.GLASS_BLOCKS) || held.is(net.minecraftforge.common.Tags.Items.GLASS_PANES)) return BRITTLE;
            return held.is(net.minecraftforge.common.Tags.Items.SEEDS) ? YOUNG : null;
        }
    }

    /** The idea is in them at this tick. */
    public static final int IDEA_THERE = 10;

    /** An idea goes over from the thing in your hand into somebody, and hangs over their head in a ring of twine. */
    public static void lends(Eyes eyes, LivingEntity who, LivingEntity target, Idea idea, int ticks, String tag) {
        if (who != target) eyes.between(SHELF.run("idea_moves", IDEA_THERE + 2).scale(1.6f, 1.6f, 1), hand(who, eyes), chest(target));
        eyes.later(who == target ? 0 : IDEA_THERE, () -> has(eyes, target, idea, ticks, tag));
        FoolSounds.play(eyes, chest(target), "idea_lent", 1.1f, 1f);
    }

    /** Only the sign over their head. */
    public static void has(Eyes eyes, LivingEntity target, Idea idea, int ticks, String tag) {
        eyes.over(SHELF.living("idea_" + idea.id, ticks, 6).fade(5, 8).tag(tag), target, .5, null);
    }

    /** It goes back, or from Sequence 0 on is taken out of a thing. */
    public static void ideaGoes(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.over(SHELF.run("knot_breaks", 12).scale(.6f), target, .6, null);
        FoolSounds.play(eyes, top(target), "idea_goes", .9f, 1f);
    }

    /** From Sequence 0 on it can be tied to a whole place. */
    public static void lendsToAPlace(Eyes eyes, Vec3 at, double radius, Idea idea, int ticks, String tag) {
        eyes.at(widened(SHELF.turning("idea_ground", ticks, 4).fade(6, 12), (float) radius).tag(tag), at.add(0, .03, 0), 0);
        eyes.at(SHELF.living("idea_" + idea.id, ticks, 6).scale(2).fade(6, 12).tag(tag), at.add(0, 2.4, 0), 0);
        FoolSounds.play(eyes, at.add(0, 1, 0), "idea_lent", 1.4f, .8f);
    }

    /** It belongs to the stone at this tick. */
    public static final int AUTHORITY_TIED = 14;

    /** From Sequence 0 on: their Permission belongs to a stone in your hand now, and the stone does nothing with it. */
    public static void authorityTied(Eyes eyes, LivingEntity who, LivingEntity holder, int ticks, String tag) {
        eyes.between(SHELF.run("idea_moves", AUTHORITY_TIED).scale(2, 2, 1), top(holder), hand(who, eyes));
        eyes.held(SHELF.living("authority_stone", ticks, 8).delay(AUTHORITY_TIED).scale(.7f).fade(4, 10).tag(tag).key(0, pose().forward(.7f).right(.45f)), who, who.getBbHeight() * .6);
        eyes.over(SHELF.run("knot_ties", 18).fade(1, 6), holder, .6, null);
        FoolSounds.play(eyes, chest(who), "authority_tied", 1.3f, 1f);
    }

    /** The Permission of Grafting, or somebody who can untie: the knot jumps open. */
    public static void unties(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("knot_breaks", 14), at, yaw);
        eyes.burst(TWINE, at, 10, .05, .18);
        FoolSounds.play(eyes, at, "seam_opens_again", .9f, 1.1f);
    }

    /** Two ends are tied together, one block wide in the air. */
    public static void ties(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.comes("knot_ties", 12, ticks).fade(1, 8).tag(tag), at, yaw);
    }

    // =========================
    // No Distance
    // =========================

    /** The blow arrives at this tick. */
    public static final int NO_DISTANCE = 3;

    /** Your hand is gone up to the wrist, and a fist comes out of their chest. 'n' from 0: from Sequence 0 on there are three, five ticks apart. */
    public static void noDistance(Eyes eyes, LivingEntity who, LivingEntity target, int n) {
        eyes.later(n * 5, () -> {
            eyes.held(SHELF.run("no_distance_from", 14).scale(.6f).key(0, pose().forward(.9f).right(.3f)), who, who.getBbHeight() * .65);
            eyes.on(SHELF.run("no_distance", 16).scale(bodySize(target)), target, Vec3.ZERO, target.yBodyRot + n * 70);
            eyes.later(NO_DISTANCE, () -> {
                eyes.burst(BLOOD, chest(target), 14, .08, .3);
                eyes.burst(TWINE, chest(target), 6, .05, .2);
            });
            FoolSounds.play(eyes, chest(target), "no_distance", 1.5f, 1f - n * .06f);
        });
    }
}
