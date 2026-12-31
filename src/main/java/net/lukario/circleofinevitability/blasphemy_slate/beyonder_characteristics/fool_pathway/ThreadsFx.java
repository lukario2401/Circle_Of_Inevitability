package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 5: Puppetry. The threads of the spirit body, puppets on their crossed sticks, orders, eyes that open, worms, and whatever was alive once. Visual only. */
public final class ThreadsFx {

    private ThreadsFx() {}

    /** All threads of a body. */
    public static final int ALL = 10;

    // =========================
    // Take the Threads
    // =========================

    /** Only you: the ten threads over somebody. Everybody hangs on them, and hardly anybody sees them. */
    public static void threads(ServerPlayer you, LivingEntity one, int ticks, String tag) {
        Eyes.only(you).worn(SHELF.living("threads_over", ticks, 5).scale(bodySize(one)).fade(5, 5).tag(tag), one, 0);
    }

    /** You reach for them: threads wound round your fingers for as long as you hold them. */
    public static void reaches(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.living("hand_threads", ticks, 4).scale(.8f).fade(3, 4).tag(tag).key(0, pose().forward(.55f).right(.35f)), who, who.getBbHeight() * .62);
        FoolSounds.play(eyes, hand(who, eyes), "threads_reached", .9f, 1f);
        if (who instanceof ServerPlayer you) FoolHud.sign(you, FoolHud.Sign.THREADS_HELD, ticks);
    }

    /** 'n' of ALL are in your hand. Call it whenever n changes, with one tag for the whole. */
    public static void held(Eyes eyes, LivingEntity target, LivingEntity you, int n, int ticks, String tag) {
        eyes.clear(target, tag);
        eyes.on(SHELF.still("threads_taken", Math.clamp(n, 0, ALL), ticks).scale(bodySize(target)).tag(tag), target, Vec3.ZERO, Eyes.facingYaw(target, you));
        Vec3 up = top(target).add(0, .9 * bodySize(target), 0);
        eyes.between(SHELF.run("thread", 8).scale(1.4f, 1.4f, 1).fade(1, 3), up, hand(you, eyes));
        FoolSounds.play(eyes, up, "thread_caught", .7f, .85f + .05f * n);
        if (target instanceof ServerPlayer victim && n > 2) FoolHud.veil(victim, FoolHud.Veil.STRINGS, ticks);
    }

    /** Pain tears them: you have to begin again. */
    public static void torn(Eyes eyes, LivingEntity target, LivingEntity you, String tag) {
        eyes.clear(target, tag);
        eyes.between(SHELF.run("thread_snaps", 12).scale(1.8f, 1.8f, 1), top(target).add(0, .6, 0), hand(you, eyes));
        eyes.about(THREAD_BIT, top(target).add(0, .5, 0), 1, 1, 10);
        FoolSounds.play(eyes, top(target), "threads_torn", 1f, 1f);
        if (target instanceof ServerPlayer victim) FoolHud.noVeil(victim, FoolHud.Veil.STRINGS);
    }

    /** It is yours at this tick. */
    public static final int YOURS = 14;

    /** The crossed sticks come down out of the dark over it and pull it up straight. */
    public static void rises(Eyes eyes, LivingEntity puppet, String tag) {
        eyes.clear(puppet, tag);
        eyes.worn(SHELF.run("puppet_rises", YOURS + 6).scale(bodySize(puppet)), puppet, 0);
        eyes.about(GLOOM, top(puppet).add(0, 1, 0), 1, 1, 6);
        FoolSounds.play(eyes, chest(puppet), "puppet_rises", 1.2f, 1f);
    }

    /** Only for whoever can see it: the sticks over a puppet, and its joints. Again every 'ticks'. */
    public static void puppet(ServerPlayer you, LivingEntity puppet, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.worn(SHELF.living("cross", ticks, 6).scale(bodySize(puppet)).tag(tag).fade(3, 3), puppet, 0);
        only.worn(SHELF.still("puppet_marks", 0, ticks).scale(personSize(puppet)).tag(tag).fade(3, 3), puppet, 0);
    }

    /** It is free, too far away, or dead: everything that held it goes slack. */
    public static void falls(Eyes eyes, LivingEntity puppet, String tag) {
        eyes.clear(puppet, tag);
        eyes.worn(SHELF.run("puppet_falls", 20).scale(bodySize(puppet)), puppet, 0);
        eyes.about(THREAD_BIT, top(puppet), 1, 1, 8);
        FoolSounds.play(eyes, chest(puppet), "puppet_falls", 1f, 1f);
    }

    // =========================
    // Pull a Thread
    // =========================

    /** What the one press does at a Sequence. */
    public enum Pull {
        /** Its own arm strikes itself. */
        ARM("arm", 5),
        /** Two of them are knotted together. */
        KNOT("knot", 4),
        /** They are thrown like a doll on a string. From 2 on eight at once, from 1 on the dead ones too. */
        THROW("throw", 3),
        /** The threads are cut: seat, armour, wings, everything that held them. */
        CUT("cut", 0);

        /** The last part of the icon pull_&lt;id&gt;. */
        public final String id;
        public final int from;

        Pull(String id, int from) {
            this.id = id;
            this.from = from;
        }

        public static Pull of(int sequence) {
            return sequence >= 5 ? ARM : sequence == 4 ? KNOT : sequence >= 1 ? THROW : CUT;
        }
    }

    /** The blow, the knot, the cut: at this tick. */
    public static final int PULLED = 6;
    /** They let go of somebody they throw at this tick: give them their push then. */
    public static final int THROWN = 9;

    /** A hand of dark gloves jerks a thread, and their own arm strikes their own face. */
    public static void pulls(Eyes eyes, LivingEntity target, LivingEntity you) {
        eyes.worn(SHELF.run("pull", 13).scale(bodySize(target)), target, 0);
        eyes.between(SHELF.living("thread_tight", 9, 2).scale(1.4f, 1.4f, 1).fade(1, 3), hand(you, eyes), top(target).add(0, .8, 0));
        eyes.later(PULLED, () -> eyes.burst(BLOOD, brow(target), 8, .05, .18));
        FoolSounds.play(eyes, top(target), "thread_pulled", 1.1f, 1f);
    }

    /** From Sequence 4 on: two are knotted together and run into each other. Both hit at PULLED. */
    public static void knots(Eyes eyes, LivingEntity one, LivingEntity other) {
        eyes.between(SHELF.run("pull_knot", 13).scale(2, 2, 1), top(one), top(other));
        eyes.later(PULLED, () -> eyes.burst(THREAD_BIT, chest(one).add(chest(other)).scale(.5), 10, .05, .2));
        FoolSounds.play(eyes, chest(one).add(chest(other)).scale(.5), "knot", 1.2f, 1f);
    }

    /** From Sequence 3 on: thrown along 'yaw'. */
    public static void throwsThem(Eyes eyes, LivingEntity target, float yaw) {
        eyes.on(SHELF.run("pull_throw", 15).scale(bodySize(target)), target, Vec3.ZERO, yaw);
        eyes.later(THROWN, () -> eyes.about(THREAD_BIT, top(target), 1.4, 1.4, 8));
        FoolSounds.play(eyes, chest(target), "thrown", 1.1f, 1f);
    }

    /** From Sequence 0 on: old black scissors close over their head, and everything that hung falls. */
    public static void cuts(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("pull_cut", 16).scale(bodySize(target)), target, 0);
        eyes.later(PULLED, () -> {
            eyes.about(THREAD_BIT, top(target).add(0, .8, 0), 1.6, 1.6, 22);
            eyes.burst(BLOOD, chest(target), 14, .06, .26);
        });
        FoolSounds.play(eyes, top(target), "cut_off", 1.5f, 1f);
    }

    // =========================
    // Give an Order
    // =========================

    /** What puppets can be told. The id is the last part of the icon order_&lt;id&gt;, 'from' the Sequence. */
    public enum Order {
        FIGHT("fight", "Fight", 5), GUARD("guard", "Guard", 5), LIVE("live", "Live", 5), CARRY("carry", "Carry", 5), SPEAK("speak", "Speak", 4), TAKE("take", "Take", 4), DRESS_UP("dress_up", "Dress up", 4),
        WORK("work", "Work", 2), BE_ME("be_me", "Be me", 1);

        public final String id, title;
        public final int from;

        Order(String id, String title, int from) {
            this.id = id;
            this.title = title;
            this.from = from;
        }
    }

    /** The order is understood at this tick. */
    public static final int UNDERSTOOD = 8;

    /** A jerk runs down the threads into its head. */
    public static void order(Eyes eyes, LivingEntity puppet) {
        eyes.worn(SHELF.run("order", 13).scale(bodySize(puppet)), puppet, 0);
        FoolSounds.play(eyes, top(puppet), "order", .8f, 1f);
    }

    /** Guard: the place they keep, a circle of thread with pegs. */
    public static void guards(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.turning("order_place", ticks, 5).fade(8, 12), (float) radius).tag(tag), at.add(0, .03, 0), 0);
    }

    // =========================
    // Through Its Eyes, Worm of Spirit
    // =========================

    /** You see with its eyes at this tick. */
    public static final int EYES_OPEN = 14;

    /** Your own body stands there with closed eyes, and the puppet's open in gray light. For 'ticks'; 'intoItsEyesEnds' ends it. */
    public static void intoItsEyes(Eyes eyes, LivingEntity you, LivingEntity puppet, int ticks, String tag) {
        eyes.onFace(SHELF.living("eyes_through", ticks, 9).fade(4, 4).tag(tag), you);
        eyes.onFace(SHELF.comes("eyes_opens", 10, ticks).delay(4).fade(1, 4).tag(tag), puppet);
        eyes.between(SHELF.living("thread_tight", EYES_OPEN, 2).scale(1.3f, 1.3f, 1).fade(2, 6), brow(you), brow(puppet));
        FoolSounds.play(eyes, brow(you), "into_its_eyes", 1f, 1f);
        if (you instanceof ServerPlayer player) {
            FoolHud.veil(player, FoolHud.Veil.EYELIDS, EYES_OPEN);
            FoolHud.sign(player, FoolHud.Sign.PUPPET, ticks);
        }
    }

    public static void intoItsEyesEnds(Eyes eyes, LivingEntity you, LivingEntity puppet, String tag) {
        eyes.clear(you, tag);
        eyes.clear(puppet, tag);
        FoolSounds.play(eyes, brow(you), "out_of_its_eyes", .9f, 1f);
        if (you instanceof ServerPlayer player) FoolHud.noSign(player, FoolHud.Sign.PUPPET);
    }

    /** One stands up on your palm and looks about, before you give it. */
    public static void wormInHand(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.living("worm_held", ticks, 4).fade(3, 3).tag(tag).key(0, pose().forward(.6f).right(.35f)), who, who.getBbHeight() * .58);
    }

    /** It is under its skin at this tick. */
    public static final int WORM_IN = 13;

    /** It leaps in an arc onto the neck of a puppet and goes in. */
    public static void wormGoesIn(Eyes eyes, LivingEntity who, LivingEntity puppet) {
        eyes.on(SHELF.run("worm_in", 18).scale(bodySize(puppet)), puppet, Vec3.ZERO, Eyes.facingYaw(puppet, who));
        eyes.later(WORM_IN, () -> eyes.worn(SHELF.living("worm_shines", 40, 3).scale(bodySize(puppet)).fade(3, 14), puppet, 0));
        FoolSounds.play(eyes, brow(puppet), "worm_goes_in", 1f, 1f);
    }

    /** Only for whoever may see it: a gray gleam under its skin. */
    public static void wormShines(ServerPlayer you, LivingEntity puppet, int ticks, String tag) {
        Eyes.only(you).worn(SHELF.living("worm_shines", ticks, 4).scale(bodySize(puppet)).fade(4, 6).tag(tag), puppet, 0);
    }

    /** The puppet is dead, and the worm with it. */
    public static void wormDies(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.run("worm_dies", 26), at.add(0, .05, 0), 0);
        eyes.about(HAZE, at.add(0, .2, 0), .4, .3, 3);
        FoolSounds.play(eyes, at, "worm_dies", .8f, 1f);
    }

    /** One worm on the ground or in the air, half a block long. */
    public static void worm(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("worm", ticks, 2).tag(tag), at, yaw);
    }

    // =========================
    // Change Places
    // =========================

    /** They change at this tick: move both then. */
    public static final int CHANGED = 5;

    /** Both fall apart into black threads, and out of the same threads the other one is there. */
    public static void swaps(Eyes eyes, LivingEntity one, LivingEntity other) {
        Vec3 here = one.position(), there = other.position();
        eyes.at(SHELF.run("swap", 12).scale(bodySize(one)), here, one.yBodyRot);
        eyes.at(SHELF.run("swap", 12).scale(bodySize(other)), there, other.yBodyRot);
        eyes.between(SHELF.run("swap_line", 8).scale(2, 2, 1), chest(one), chest(other));
        for (Vec3 at : new Vec3[]{here, there}) {
            eyes.about(THREAD_BIT, at.add(0, 1, 0), 1, 1.8, 8);
            FoolSounds.play(eyes, at.add(0, 1, 0), "places_change", 1.1f, 1f);
        }
    }

    /** From Sequence 1 on wounds and curses go along and stay there: call it at CHANGED on whoever keeps them. */
    public static void woundsStay(Eyes eyes, LivingEntity puppet) {
        eyes.on(SHELF.living("wound", 24, 3).scale(bodySize(puppet)).fade(2, 10).key(0, pose().forward(puppet.getBbWidth() * .55f)), puppet, new Vec3(0, puppet.getBbHeight() * .6, 0), puppet.yBodyRot);
    }

    // =========================
    // Old Threads
    // =========================

    /** What was alive once. Metal, stone and glass never had threads. The id is the last part of the icon old_&lt;id&gt;. */
    public enum Old {
        BONES("bones", "Bones"), WOOD("wood", "Wood"), LEATHER("leather", "Leather"), FIELD("field", "A field"), FOOD("food", "Food");

        public final String id, title;

        Old(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** Threads stand straight over it at this tick. */
    public static final int OLD_THREADS = 14;

    /** Black threads come up out of the ground under it and feel about. */
    public static void oldThreads(Eyes eyes, Vec3 at, float size) {
        eyes.at(SHELF.comes("old_threads", OLD_THREADS, OLD_THREADS + 12).scale(size).fade(1, 6), at, 0);
        eyes.about(GLOOM, at.add(0, .3, 0), size, .5, 4);
        FoolSounds.play(eyes, at, "threads_reached", 1f, .8f);
    }

    /** The skeleton stands there at this tick: spawn it then. */
    public static final int BONES_STAND = 20;

    public static void bonesRise(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.comes("bones_rise", BONES_STAND - 1, BONES_STAND + 1).fade(1, 1), at, yaw);
        eyes.about(DUST_CLOUD, at.add(0, .3, 0), 1, .5, 5);
        FoolSounds.play(eyes, at, "bones_rise", 1f, 1f);
    }

    /** It holds them from this tick on. */
    public static final int WOOD_HOLDS = 8;

    /** A tree, a fence, a door takes hold of whoever stands beside it. 'wood' is where it stands. */
    public static void woodGrabs(Eyes eyes, LivingEntity target, Vec3 wood, int ticks, String tag) {
        eyes.on(SHELF.comes("wood_grabs", WOOD_HOLDS + 3, ticks).scale(wideSize(target)).fade(1, 6).tag(tag), target, Vec3.ZERO, yaw(wood, target.position()));
        eyes.burst(SPLINTER, chest(target), 10, .04, .14);
        FoolSounds.play(eyes, chest(target), "wood_grabs", 1.2f, 1f);
    }

    /** Leather, a bow, a shield: what they wear holds its owner. */
    public static void leatherHolds(Eyes eyes, LivingEntity owner, int ticks, String tag) {
        eyes.worn(SHELF.living("threads_over", ticks, 3).scale(bodySize(owner)).fade(2, 5).tag(tag), owner, 0);
        eyes.about(THREAD_BIT, chest(owner), .9, 1.2, 8);
        FoolSounds.play(eyes, chest(owner), "wood_grabs", .9f, 1.35f);
    }

    /** One block of a field that lets nobody through but your friends. */
    public static void fieldCloses(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.living("field_closes", ticks, 6).fade(6, 10).tag(tag), at, yaw);
    }

    /** Its sound, once for the whole field. */
    public static void fieldRustles(Eyes eyes, Vec3 at) {
        FoolSounds.play(eyes, at, "field_closes", 1.2f, 1f);
    }

    /** A thread hangs out of a piece of bread, a stew, an apple: on an item that lies there. */
    public static void breadThread(Eyes eyes, Entity item, int ticks, String tag) {
        eyes.worn(SHELF.living("bread_thread", ticks, 5).fade(3, 5).tag(tag), item, .1);
    }

    // =========================
    // Threads of a Concept, One Word
    // =========================

    /** Even a storm has threads now: a crown of them, 'radius' blocks wide, over anything made of power. */
    public static void conceptThreads(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.living("concept_threads", ticks, 5).fade(6, 6), (float) radius).tag(tag), at, 0);
        FoolSounds.play(eyes, at.add(0, 1, 0), "threads_reached", 1.6f, .7f);
    }

    /** It is yours and turns at this tick. */
    public static final int CONCEPT_TURNS = 13;

    /** All of them are drawn together and pulled over: it turns on its maker. */
    public static void conceptTaken(Eyes eyes, Vec3 at, double radius, Vec3 maker, String tag) {
        eyes.clear(at, tag);
        eyes.at(widened(SHELF.run("concept_taken", 21), (float) radius), at, yaw(at, maker));
        eyes.later(CONCEPT_TURNS, () -> eyes.line(GRAY_LIGHT, at.add(0, radius, 0), maker.add(0, 1, 0), 3));
        FoolSounds.play(eyes, at.add(0, 1, 0), "concept_taken", 2.2f, 1f);
    }

    /** One word, and a creature that is not yours obeys. */
    public static void oneWord(Eyes eyes, LivingEntity target) {
        eyes.onFace(SHELF.run("word", 16), target);
        FoolSounds.play(eyes, top(target), "one_word", 1.1f, 1f);
    }

    /** One thread between any two things, for 'ticks'. */
    public static void thread(Eyes eyes, Vec3 from, Vec3 to, boolean tight, int ticks, String tag) {
        eyes.along(SHELF.living(tight ? "thread_tight" : "thread", ticks, tight ? 2 : 4).scale(1.3f, 1.3f, 6).fade(3, 5).tag(tag), 6, from, to);
    }

    /** A puppet is thrown away when nobody needs it any more: only the threads that go up. */
    public static void letsGo(Eyes eyes, LivingEntity puppet) {
        eyes.at(SHELF.living("cross", 24, 4).scale(bodySize(puppet)).fade(0, 10).key(24, pose().up(3), Ease.IN), puppet.position(), puppet.yBodyRot);
    }
}
