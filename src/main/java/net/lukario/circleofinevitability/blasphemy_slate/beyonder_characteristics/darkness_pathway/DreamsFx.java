package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.Gait;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 3: Dreams. Undertow, Nightmare Limbs, Pull into a Dream, the nine dreams of Shape the Dream, Walk in Dreams, the Nightmare World and It Was Only a Dream.
 * Visual only.
 */
public final class DreamsFx {

    private DreamsFx() {}

    // =========================
    // Undertow
    // =========================

    /** The water shuts over the spot at this tick: that is the blow. */
    public static final int SHUTS = 14;

    /** The water in everybody near a spot begins to pull, and shuts over it. 'dragged' are those it has got hold of. */
    public static void undertow(Eyes eyes, Vec3 spot, double radius, List<? extends LivingEntity> dragged) {
        float size = (float) Math.clamp(radius / 5, .8, 6);
        eyes.at(SHELF.run("undertow", SHUTS + 2).scale(size, 1, size).spin(-6), spot, 0);
        eyes.at(SHELF.run("undertow_closes", 26).delay(SHUTS - 7).scale(size, Math.min(2, size), size), spot, 0);
        for (LivingEntity one : dragged.subList(0, Math.min(24, dragged.size()))) dragged(eyes, spot, one);
        eyes.later(SHUTS, () -> {
            eyes.burst(DROP.size(.16f), spot.add(0, .6, 0), 34, .1, .4);
            eyes.ring(GLEAM, spot.add(0, .3, 0), 1.5 * size, 24, .05);
        });
        DarknessSounds.play(eyes, spot, "undertow", 1.6f, 1f);
        eyes.later(SHUTS - 1, () -> DarknessSounds.play(eyes, spot, "undertow_shuts", 1.8f, 1f));
    }

    /** Only one of them: a hand at their legs and a rope of water to the spot. */
    public static void dragged(Eyes eyes, Vec3 spot, LivingEntity one) {
        eyes.on(SHELF.run("undertow_hand", SHUTS).scale(bodySize(one)), one, Vec3.ZERO, yaw(one.position(), spot));
        eyes.later(2, () -> eyes.between(SHELF.living("undertow_rope", 6, 2), spot.add(0, .2, 0), one.position().add(0, .4, 0)));
        eyes.later(7, () -> eyes.between(SHELF.living("undertow_rope", 6, 2), spot.add(0, .2, 0), one.position().add(0, .4, 0)));
    }

    /** From Sequence 2 it spits them out wherever you look: at this tick they are in the air. */
    public static final int SPITS = 6;

    public static void spitsOut(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.run("undertow_spits", 18), at, eyes.level().getRandom().nextInt(360));
        eyes.later(SPITS, () -> eyes.burst(DROP.size(.14f), at.add(0, 4, 0), 24, .08, .3));
        DarknessSounds.play(eyes, at, "wakes", 1.2f, .7f);
    }

    // =========================
    // Nightmare Limbs
    // =========================

    /** What the limbs are, by Sequence. The id is the last part of limbs_&lt;id&gt; and limb_&lt;id&gt;. */
    public enum Limbs {
        FLESH("flesh", 7), WOLF("wolf", 4), ARM("arm", 2), SCYTHE("scythe", 0);

        public final String id;
        /** They look like this from this Sequence on. */
        public final int from;

        Limbs(String id, int from) {
            this.id = id;
            this.from = from;
        }

        public static Limbs at(int sequence) {
            Limbs found = FLESH;
            for (Limbs one : values()) if (sequence <= one.from) found = one;
            return found;
        }

        /** As a line from your back to something. */
        String line() {
            return "limb_" + (this == SCYTHE ? "arm" : id);
        }
    }

    private static final int BREATHES = 10, GROWS = 12, CARRIES = 15;

    /** Four black limbs grow out of your back and stay for 'ticks'. */
    public static void limbs(Eyes eyes, LivingEntity who, Limbs kind, int ticks, String tag) {
        limbsLook(eyes, who, kind, ticks, tag);
        Gait.once(who, tag, SHELF.of("limbs_" + kind.id).scale(bodySize(who)).key(0, pose().frame(GROWS)).key(12, pose().frame(GROWS + 2)), 12);
        eyes.burst(DROP, chest(who).add(ahead(who.yBodyRot, -.4)), 22, .06, .24);
        DarknessSounds.play(eyes, chest(who), "limbs_grow", 1f, 1f);
    }

    /** Only the limbs, without the growing. */
    public static void limbsLook(Eyes eyes, LivingEntity who, Limbs kind, int ticks, String tag) {
        Gait.of(left -> SHELF.of("limbs_" + kind.id).lifetime(left).scale(bodySize(who)).swings(BREATHES).loopFrom(0, 0, 3)).wear(eyes, who, ticks, tag);
    }

    /** The blow lands at this tick. */
    public static final int LIMB_HITS = 5;

    /** Limb 0 to 3 strikes at somebody. The limbs have to be there (limbs, limbsLook) under the same tag. */
    public static void limbStrikes(Eyes eyes, LivingEntity who, Limbs kind, int limb, LivingEntity target, String tag) {
        int back = 4 + 2 * Math.floorMod(limb, 4);
        Gait.once(who, tag, SHELF.of("limbs_" + kind.id).scale(bodySize(who)).key(0, pose().frame(back)).key(3, pose().frame(back)).key(LIMB_HITS, pose().frame(back + 1), Ease.IN).key(9, pose().frame(back + 1)), 11);
        Vec3 from = limbRoot(who, limb);
        eyes.later(LIMB_HITS - 1, () -> eyes.between(SHELF.living(kind.line(), 5, 2).fade(0, 2), from, chest(target)));
        eyes.later(LIMB_HITS, () -> {
            eyes.at(SHELF.run("limb_blow", 8).scale(bodySize(target)), chest(target), yaw(who.position(), target.position()) + 180f, 0, limb * 40 - 60);
            eyes.burst(GLEAM, chest(target), 5, .04, .14);
            DarknessSounds.play(eyes, chest(target), "limb_strikes", .9f, 1f);
        });
    }

    /** Where limb 0 to 3 grows out of a back. */
    public static Vec3 limbRoot(LivingEntity who, int limb) {
        int n = Math.floorMod(limb, 4);
        return beside(who, who.yBodyRot, -.3, n % 2 == 0 ? .3 : -.3).add(0, who.getBbHeight() * (n < 2 ? .8 : .6), 0);
    }

    /** One of them holds or carries something. Again every 4 ticks while it does. */
    public static void limbHolds(Eyes eyes, LivingEntity who, Limbs kind, int limb, Vec3 what) {
        eyes.between(SHELF.living(kind.line(), 6, 3).fade(0, 1), limbRoot(who, limb), what);
    }

    /** Two of them carry something before you, for 'ticks'. */
    public static void limbsCarry(LivingEntity who, Limbs kind, int ticks, String tag) {
        Gait.once(who, tag, SHELF.of("limbs_" + kind.id).scale(bodySize(who)).key(0, pose().frame(CARRIES)), ticks);
    }

    /** One is torn off: it lies there and becomes black water. */
    public static void limbTorn(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("limb_torn", 60), beside(who, who.yBodyRot, -1.2, eyes.level().getRandom().nextBoolean() ? 1 : -1), eyes.level().getRandom().nextInt(360));
        eyes.burst(DROP, chest(who), 14, .06, .22);
        DarknessSounds.play(eyes, chest(who), "limb_tears", 1f, 1f);
    }

    public static void limbsEnd(Eyes eyes, LivingEntity who, String tag) {
        Gait.end(eyes, who, tag);
        eyes.burst(GLOOM, chest(who).add(ahead(who.yBodyRot, -.5)), 10, .03, .1);
        DarknessSounds.play(eyes, chest(who), "limb_tears", .5f, .7f);
    }

    // =========================
    // Pull into a Dream
    // =========================

    /** So long you have to look at them, near by. */
    public static final int PULLS = 30;

    /** While you pull: a thread from their brow to your hand. Again every 4 ticks. */
    public static void pulls(Eyes eyes, LivingEntity who, LivingEntity target) {
        eyes.between(SHELF.turning("pull_thread", 5, 2).fade(0, 1), hand(who, eyes), brow(target));
        eyes.about(SILVER_DUST, brow(target), .5, .3, 1);
    }

    /** They dream now. Over their brow a great eye grows heavy and shuts, and mist lies over their eyes for 'ticks'. */
    public static void fallsAsleep(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.onHead(SHELF.run("eyelids", 22).scale(.8f * bodySize(target)).key(0, pose().forward(.45f * wideSize(target))), target, .2);
        eyes.onHead(SHELF.living("dream_mist", ticks, 7).scale(wideSize(target)).tag(tag).delay(12).fade(8, 8), target, -(target.getBbHeight() - target.getEyeHeight()));
        DarknessSounds.play(eyes, top(target), "falls_asleep", .9f, 1f);
    }

    public static void wakesUp(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.onHead(SHELF.back("eyelids", 12).scale(.8f * bodySize(target)).key(0, pose().forward(.45f * wideSize(target))), target, .2);
    }

    // =========================
    // Shape the Dream
    // =========================

    /** What somebody dreams. The id is the last part of the model dream_&lt;id&gt; and the name of its icon. */
    public enum Dream {
        THE_CHASE("the_chase", "The Chase", 7, "chased"), THE_FALL("the_fall", "The Fall", 7, "falling"), CONFESSION("confession", "Confession", 7, "confesses"), HOME("home", "Home", 7, "home"),
        AN_OLD_FRIEND("an_old_friend", "An Old Friend", 7, "old_friend"), SLEEPWALK("sleepwalk", "Sleepwalk", 7, "sleepwalks"), NEVER_WOKE_UP("never_woke_up", "Never Woke Up", 4, "dream_begins"),
        THEIR_OWN_DEATH("their_own_death", "Their Own Death", 3, "own_death"), NO_MORNING("no_morning", "No Morning", 0, "no_morning");

        public final String id, title;
        /** Yours from this Sequence on. */
        public final int from;
        final String sound;

        Dream(String id, String title, int from, String sound) {
            this.id = id;
            this.title = title;
            this.from = from;
            this.sound = sound;
        }
    }

    /**
     * The oval light over a sleeper, which only a Nightmare sees: Eyes.only(you, ...). 'dream' null: nobody has looked into it yet. 'viewer' is where it is turned to;
     * show it again every 20 ticks or so while they walk round it.
     */
    public static void dreamLight(Eyes nightmares, LivingEntity sleeper, Dream dream, LivingEntity viewer, int ticks, String tag) {
        nightmares.clear(sleeper, tag);
        nightmares.over(SHELF.living(dream == null ? "dream_empty" : "dream_" + dream.id, ticks, 8).tag(tag), sleeper, .35, viewer);
    }

    /** You shape somebody's dream: what happens in it shows round them for 'ticks'. */
    public static void shaped(Eyes eyes, LivingEntity target, Dream dream, int ticks, String tag) {
        eyes.about(SILVER_DUST, top(target), 1.2 * wideSize(target), .8, 10);
        DarknessSounds.play(eyes, top(target), "dream_shaped", .8f, 1f);
        eyes.later(8, () -> dreamPlays(eyes, target, dream, ticks, tag));
    }

    /** Only what is to be seen of a dream. */
    public static void dreamPlays(Eyes eyes, LivingEntity target, Dream dream, int ticks, String tag) {
        float size = bodySize(target), wide = wideSize(target);
        switch (dream) {
            case THE_CHASE -> eyes.circling(SHELF.turning("chaser", ticks, 2).scale(.8f * size).tag(tag).fade(4, 8), target, Vec3.ZERO, target.yBodyRot + 180, 2.2f * wide, 1.8f * ticks, ticks);
            case THE_FALL -> eyes.worn(SHELF.turning("the_fall", ticks, 2).scale(size).tag(tag), target, 0);
            case CONFESSION -> eyes.onHead(SHELF.living("confession", ticks, 4).scale(size).tag(tag).key(0, pose().forward(.7f * wide)), target, -.4 * size);
            case HOME -> eyes.over(SHELF.living("home", ticks, 10).scale(wide).tag(tag), target, .3, null);
            case AN_OLD_FRIEND -> eyes.over(SHELF.living("old_friend", ticks, 9).scale(wide).tag(tag), target, .2, null);
            case SLEEPWALK -> eyes.onHead(SHELF.living("lantern_moon", ticks, 7).scale(.7f).tag(tag).key(0, pose().forward(1.2f * wide)), target, -.1);
            case NEVER_WOKE_UP -> eyes.over(SHELF.comes("dream_in_dream", 24, ticks).scale(wide).tag(tag), target, .3, null);
            case THEIR_OWN_DEATH -> eyes.at(SHELF.run("own_death", 40).scale(size).fade(4, 10), target.position().add(ahead(target.yBodyRot, .3)), target.yBodyRot);
            case NO_MORNING -> eyes.over(SHELF.living("no_morning", ticks, 9).scale(1.3f * wide).tag(tag), target, .4, null);
        }
        DarknessSounds.play(eyes, top(target), dream.sound, dream == Dream.HOME ? .8f : 1f, 1f);
    }

    /** The dream ends and falls apart. */
    public static void dreamBreaks(Eyes eyes, LivingEntity target, LivingEntity viewer, String tag) {
        eyes.clear(target, tag);
        eyes.over(SHELF.run("dream_breaks", 14), target, .3, viewer);
        eyes.burst(SILVER_DUST, top(target).add(0, 1, 0), 12, .03, .12);
        DarknessSounds.play(eyes, top(target), "wakes", .7f, 1.2f);
    }

    /** From Sequence 3 what they dreamed of follows them out and stands beside them. It strikes at FOLLOWER_HITS. */
    public static void followsOut(Eyes eyes, LivingEntity target, int ticks, String tag) {
        float yaw = target.yBodyRot;
        eyes.on(SHELF.turning("chaser", ticks, 4).scale(bodySize(target)).tag(tag).fade(10, 10), target, beside(Vec3.ZERO, yaw, -.8, 1.1 * wideSize(target)), yaw);
        DarknessSounds.play(eyes, target.position(), "fear_comes", .8f, 1.3f);
    }

    public static final int FOLLOWER_HITS = 5;

    public static void followerStrikes(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.at(SHELF.run("chaser", 12).scale(bodySize(target)).key(FOLLOWER_HITS, pose().forward(1f), Ease.IN).key(12, pose().forward(2.2f)), beside(target, target.yBodyRot, -.8, 1.1), yaw(beside(target, target.yBodyRot, -.8, 1.1), target.position()));
        eyes.later(FOLLOWER_HITS, () -> {
            eyes.at(SHELF.run("limb_blow", 8).scale(bodySize(target)), chest(target), target.yBodyRot);
            DarknessSounds.play(eyes, chest(target), "limb_strikes", 1f, .8f);
        });
    }

    // =========================
    // Walk in Dreams
    // =========================

    /** Your soul has left at this tick. */
    public static final int SOUL_OUT = 14;

    /** You lie down, your soul leaves, and a ring of mist stays round your body for 'ticks'. */
    public static void soulLeaves(Eyes eyes, LivingEntity body, int ticks, String tag) {
        eyes.at(SHELF.living("body_left", ticks, 9).tag(tag).fade(14, 14), body.position().add(0, .02, 0), body.yBodyRot);
        eyes.at(SHELF.living("soul_walker", 24, 6).fade(6, 10).during(0, 24, pose().up(2.6f).forward(1.2f), Ease.IN), chest(body), body.yBodyRot, 55, 0);
        DarknessSounds.play(eyes, chest(body), "soul_leaves", 1f, 1f);
    }

    /** Your soul on its way, for the Nightmares who can see it. Move it with eyes.move(tag, to, way) every tick or two. */
    public static void soul(Eyes nightmares, Vec3 at, Vec3 way, int ticks, String tag) {
        nightmares.facing(SHELF.living("soul_walker", ticks, 8).tag(tag), at, way);
    }

    /** The silver cord to your body. Again every 5 ticks; only the first 24 blocks of it are to be seen. */
    public static void soulCord(Eyes nightmares, Vec3 soul, Vec3 body) {
        Vec3 way = body.subtract(soul);
        nightmares.between(SHELF.living("soul_cord", 6, 3).fade(0, 1), soul, way.length() > 24 ? soul.add(way.normalize().scale(24)) : body);
    }

    /** You are back. */
    public static void soulReturns(Eyes eyes, LivingEntity body, String tag) {
        eyes.clear(body.position(), tag);
        eyes.burst(SOUL, chest(body), 16, .04, .14);
        DarknessSounds.play(eyes, chest(body), "soul_returns", 1f, 1f);
    }

    /** The price of dreams, only for you: something that is not there, a door that opens a hand's breadth, within a few blocks. */
    public static void notThere(ServerPlayer you) {
        Eyes only = Eyes.only(you);
        float yaw = you.getYRot() + only.level().getRandom().nextInt(120) - 60;
        Vec3 at = you.position().add(ahead(yaw, 4 + only.level().getRandom().nextInt(4)));
        if (only.level().getRandom().nextBoolean()) only.at(SHELF.run("unreal_door", 50).fade(8, 12), at, yaw + 180);
        else only.at(SHELF.still("edge_figure", 0, 40).fade(6, 4), at, yaw + 180);
        DarknessSounds.play(only, at, "aura", .7f, 1f);
    }

    // =========================
    // Nightmare World, It Was Only a Dream
    // =========================

    /** Everybody has fallen into the great dream at this tick. */
    public static final int WORLD_FOLDED = 24;

    /** The ground lifts like a sheet and closes overhead; then a black sun with a pale rim stands in the sky and grey cloth hangs at the edge, for 'ticks'. */
    public static void nightmareWorld(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(SHELF.run("world_folds", WORLD_FOLDED + 8).scale((float) Math.min(6, radius / 2.5)), at, 0);
        eyes.later(WORLD_FOLDED, () -> {
            eyes.at(SHELF.living("wrong_sun", ticks, 14).scale(3).tag(tag).fade(16, 20), at.add(0, Math.min(60, radius), -radius * .7), 0, 50, 0);
            eyes.ringOf(SHELF.living("nightmare_edge", ticks, 10).scale(4, 2.5f, 1).tag(tag).fade(16, 16), at, radius, 4);
        });
        DarknessSounds.playFor(eyes, "nightmare_world", 1f, 1f);
    }

    public static void worldUnfolds(Eyes eyes, Vec3 at, double radius, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.back("world_folds", 20).scale((float) Math.min(6, radius / 2.5)), at, 0);
        DarknessSounds.playFor(eyes, "world_unfolds", 1f, 1f);
    }

    /** The last thirty seconds run backward: they are undone at this tick. */
    public static final int UNDONE = 30;

    /** Everything of the last 30 seconds was a dream, for each of your side: the pieces of it come together over them. */
    public static void onlyADream(Eyes eyes, List<? extends LivingEntity> yours) {
        if (yours.isEmpty()) return;
        for (LivingEntity one : yours) {
            eyes.over(SHELF.back("dream_breaks", UNDONE).scale(1.2f), one, .2, null);
            eyes.ring(SILVER_DUST, chest(one), 2.4, 24, -.09);
            eyes.later(UNDONE, () -> eyes.burst(SOUL, chest(one), 20, .05, .2));
        }
        eyes.at(SHELF.back("world_folds", UNDONE).scale(2), yours.getFirst().position(), 0);
        DarknessSounds.play(eyes, chest(yours.getFirst()), "only_a_dream", 2f, 1f);
    }
}
