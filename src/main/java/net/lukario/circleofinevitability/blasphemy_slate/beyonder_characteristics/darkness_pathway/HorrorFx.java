package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 7: Horror. The Aura, the Look, Your Deepest Fear, Something in the Dark, Dead of Fright and the eye in the sky. Visual only.
 */
public final class HorrorFx {

    private HorrorFx() {}

    // =========================
    // Horror Aura
    // =========================

    /** You let it out: a wave of dark fingers over the ground, and long shadows point away from you for 'ticks'. */
    public static void auraOpens(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.run("aura_opens", 18), (float) radius / 4), who.position().add(0, .02, 0), who.yBodyRot);
        aura(eyes, who, radius, ticks, tag);
        DarknessSounds.play(eyes, who.position(), "aura", 1f, 1f);
    }

    /** Only the shadows. Again before the time is up, as long as it is switched on. */
    public static void aura(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        eyes.clear(who, tag);
        eyes.on(SHELF.living("aura", ticks, 9).scale((float) Math.min(5, radius / 3)).spin(.15f).tag(tag).fade(8, 10), who, new Vec3(0, .03, 0), 0);
    }

    /** Somebody has begun a fight before you, or looked at you: it runs at them. */
    public static void auraTouches(Eyes eyes, LivingEntity who, LivingEntity one) {
        eyes.at(SHELF.run("aura_opens", 14), one.position().add(0, .02, 0), yaw(who.position(), one.position()));
    }

    // =========================
    // The Look
    // =========================

    /** Your eyes are wide open at this tick: that is when it takes hold. */
    public static final int LOOKS = 6;

    /** Your eyes open in the dark before your face, calm as a lake and terrible, and look into theirs. */
    public static void look(Eyes eyes, LivingEntity who, LivingEntity target) {
        lookOpens(eyes, who);
        lookAt(eyes, who, target);
    }

    /** Your eyes alone: once, when you look at many (from Sequence 1). */
    public static void lookOpens(Eyes eyes, LivingEntity who) {
        eyes.onHead(SHELF.run("look_eyes", 22).scale(bodySize(who)).key(0, pose().forward(.55f * wideSize(who))).unseenByWearer(), who, -.25 * bodySize(who));
        DarknessSounds.play(eyes, brow(who), "look", 1.2f, 1f);
    }

    public static void lookAt(Eyes eyes, LivingEntity who, LivingEntity target) {
        eyes.later(LOOKS - 2, () -> eyes.between(SHELF.living("look_line", 10, 3).fade(1, 5), brow(who), brow(target)));
        eyes.later(LOOKS, () -> eyes.worn(SHELF.run("looked_at", 20).scale(bodySize(target)), target, 0));
    }

    // =========================
    // Your Deepest Fear
    // =========================

    /**
     * What somebody is afraid of. The id is the last part of the model fear_&lt;id&gt; and of the icon. A new one: a model in tools/model_gen/darkness_pathway/fears.py,
     * its line here, and who is afraid of it where the ability picks one.
     */
    public enum Fear {
        WARDEN("warden", "What kills people", 3.5f, true), LOST_CONTROL("lost_control", "What they would become", 2.7f, true), CAT("cat", "A cat", 3, true), WOLF("wolf", "A wolf", 2, true),
        ARMADILLO("armadillo", "An armadillo", 2, true), WATER("water", "A wall of water", 3, false), PIGLIN("piglin", "A piglin that carries its own face", 2, true),
        RAVAGER("ravager", "A Ravager", 2.3f, true), WITCH("witch", "A witch who gives orders", 2.2f, true), SUN("sun", "The sun", 3, false), SILENCE("silence", "Silence", 3, false),
        GODDESS("goddess", "You, as you will look one day", 3, true), OWN_CORPSE("own_corpse", "Themselves, dead", 2, true);

        public final String id, title;
        /** In blocks. */
        public final float high;
        /** It comes out through a mouth in the dark; the others come over them. */
        final boolean steps;

        Fear(String id, String title, float high, boolean steps) {
            this.id = id;
            this.title = title;
            this.high = high;
            this.steps = steps;
        }
    }

    /** It stands there at this tick... */
    public static final int FEAR_STANDS = 14;
    /** ...and strikes so long after it is told to. */
    public static final int FEAR_STRIKES = 6;
    /** ...and needs so long to step back. */
    private static final int FEAR_BACK = 9;

    /** Where it stands: before them, as far off as it is large. */
    public static Vec3 fearSpot(LivingEntity target, Fear fear) {
        return target.position().add(ahead(target instanceof net.minecraft.world.entity.player.Player ? target.getYRot() : target.yBodyRot, 1.4 + .55 * fear.high + target.getBbWidth() / 2));
    }

    /**
     * What somebody fears most steps out of the dark in front of them and stays for 'ticks'. It looks at them. From Sequence 2 on only they see it: Eyes.only.
     * It follows with eyes.move(tag, to, way).
     */
    public static void fearComes(Eyes eyes, LivingEntity target, Fear fear, int ticks, String tag) {
        Vec3 at = fearSpot(target, fear);
        float yaw = yaw(at, target.position());
        if (fear.steps) eyes.at(SHELF.of("fear_door").scale(Math.max(1, fear.high / 2.6f)).lifetime(34).fade(1, 3).key(0, pose().frame(0)).key(FEAR_STANDS, pose().frame(6), Ease.OUT).key(22, pose().frame(6)).key(34, pose().frame(0)), at.add(ahead(yaw, -.5)), yaw);
        ModelFx it = SHELF.living("fear_" + fear.id, ticks, 7).tag(tag).delay(FEAR_STANDS - 6).fade(6, 8);
        it = fear.steps ? it.during(0, 0, pose().forward(-1.4f)).during(0, 9, pose().forward(0f), Ease.OUT) : it.during(0, 0, pose().up(2f)).during(0, 12, pose().up(0f), Ease.OUT);
        eyes.at(it, at, yaw);
        eyes.later(FEAR_STANDS - 6, () -> eyes.about(GLOOM.size(.6f), at.add(0, fear.high * .4, 0), 2, fear.high * .8, 14));
        DarknessSounds.play(eyes, at.add(0, 1, 0), "fear_comes", 1.4f, 1f);
    }

    /** It strikes once: the one of this tag that stands at 'at' goes through them and is back where it stood. */
    public static void fearStrikes(Eyes eyes, Vec3 at, LivingEntity target, Fear fear, String tag) {
        Vec3 way = target.position().subtract(at);
        Vec3 blow = way.normalize().scale(Math.max(.4, way.length() - .3 * fear.high));
        for (int t = 1; t <= FEAR_STRIKES; t++) {
            double part = (double) t / FEAR_STRIKES;
            eyes.later(t, () -> eyes.move(tag, at.add(blow.scale(part * part)), way));
        }
        for (int t = 1; t <= FEAR_BACK; t++) {
            double part = (double) t / FEAR_BACK;
            eyes.later(FEAR_STRIKES + 3 + t, () -> eyes.move(tag, at.add(blow.scale((1 - part) * (1 - part))), way));
        }
        eyes.later(FEAR_STRIKES, () -> {
            eyes.at(SHELF.run("limb_blow", 9).scale(1.6f * bodySize(target)), chest(target), yaw(target.position(), at));
            eyes.burst(GLOOM, chest(target), 10, .06, .24);
            eyes.burst(GLEAM, chest(target), 10, .05, .22);
            DarknessSounds.play(eyes, chest(target), "fear_strikes", 1.3f, 1f);
        });
    }

    /** They stand still, look at it, and see through it: it cracks like a picture and falls to dust. 'yaw' is where it looked. */
    public static void seenThrough(Eyes eyes, Vec3 at, float yaw, Fear fear, String tag) {
        eyes.clear(at, tag);
        eyes.at(SHELF.run("fear_seen_through", 16).scale(fear.high / 2.2f), at, yaw);
        eyes.burst(SILVER_DUST, at.add(0, fear.high / 2, 0), 24, .04, .2);
        DarknessSounds.play(eyes, at, "seen_through", 1.1f, 1f);
    }

    /** Its time is over: the dark takes it back. */
    public static void fearGoes(Eyes eyes, Vec3 at, float yaw, Fear fear, String tag) {
        eyes.clear(at, tag);
        eyes.about(GLOOM.size(.6f), at.add(0, fear.high / 2, 0), 1.6, fear.high * .8, 16);
        eyes.at(SHELF.living("fear_" + fear.id, 12, 6).fade(0, 10).key(12, pose().forward(-1.6f)), at, yaw);
    }

    // =========================
    // Something in the Dark
    // =========================

    /** All that is ever seen of it: a print on the ground that nobody made, and now and then two eyes at the edge of a lit place. */
    public static void unseenStep(Eyes eyes, Vec3 ground, float yaw) {
        eyes.at(SHELF.comes("unseen_step", 5, 44).fade(1, 20), ground.add(0, .02, 0), yaw);
        eyes.about(DUST_CLOUD.size(.18f), ground.add(0, .1, 0), .6, .1, 3);
        DarknessSounds.play(eyes, ground, "unseen_step", .8f, 1f);
    }

    public static void unseenEyes(Eyes eyes, Vec3 at, LivingEntity seenBy) {
        eyes.at(SHELF.run("unseen_eyes", 34), at, yaw(at, seenBy.position()));
    }

    /** It touches somebody, from behind. */
    public static void unseenTouch(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("unseen_touch", 16).scale(bodySize(target)), chest(target), target.yBodyRot + 180);
        eyes.burst(GLOOM, chest(target), 6, .03, .1);
        DarknessSounds.play(eyes, chest(target), "unseen_touch", 1f, 1f);
    }

    /** They are gone at this tick. */
    public static final int CARRIED = 13;

    /** From Sequence 1: long black arms out of nothing close round them and pull them back into a slit of dark. */
    public static void carriesOff(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("unseen_carries", CARRIED + 4).scale(bodySize(target)), target.position(), target.yBodyRot);
        eyes.later(CARRIED, () -> eyes.about(GLOOM, chest(target), 1.2, 1.8, 14));
        DarknessSounds.play(eyes, chest(target), "carried_off", 1.2f, 1f);
    }

    // =========================
    // Dead of Fright
    // =========================

    /** Their heart stops at this tick. */
    public static final int HEART_STOPS = 20;

    public static void heartStops(Eyes eyes, LivingEntity target, LivingEntity you) {
        eyes.on(SHELF.of("heart").lifetime(HEART_STOPS + 16).fade(3, 6).scale(.7f * bodySize(target)).key(0, pose().frame(0)).key(9, pose().frame(2)).key(15, pose().frame(4)).key(HEART_STOPS, pose().frame(6)).key(HEART_STOPS + 14, pose().frame(9)),
                target, new Vec3(0, target.getBbHeight() * .66, 0).add(ahead(Eyes.facingYaw(target, you), .4 * wideSize(target))), Eyes.facingYaw(target, you));
        DarknessSounds.play(eyes, chest(target), "heart_stops", 1f, 1f);
    }

    /** Somebody dies of fright: what they were falls out of them. */
    public static void diesOfFright(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("dies_of_fright", 26).scale(bodySize(target)).fade(1, 10), target.position(), target.yBodyRot);
        eyes.burst(SOUL, chest(target), 14, .03, .12);
        DarknessSounds.play(eyes, chest(target), "horror", 1.1f, .8f);
    }

    // =========================
    // The Night Looks Back
    // =========================

    /** The eye is open at this tick, and shuts in its last EYE_SHUTS. */
    public static final int EYE_OPEN = 22, EYE_SHUTS = 18;

    /** The sky opens one eye over a spot, and looks for 'ticks' (all of it, with opening and shutting). */
    public static void skyLooks(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        int shuts = Math.max(EYE_OPEN + 4, ticks - EYE_SHUTS);
        eyes.at(SHELF.of("sky_eye").scale((float) Math.clamp(radius / 20, 1.5, 5)).lifetime(ticks).fade(4, 4).tag(tag).key(0, pose().frame(0)).key(EYE_OPEN, pose().frame(6), Ease.OUT)
                .key((EYE_OPEN + shuts) / 2, pose().frame(8)).key(shuts, pose().frame(10)).key(ticks - 2, pose().frame(14), Ease.IN), at.add(0, 46, 0), 0);
        DarknessSounds.playFor(eyes, "sky_opens", 1f, 1f);
        eyes.later(ticks - EYE_SHUTS, () -> DarknessSounds.playFor(eyes, "sky_shuts", .8f, 1f));
    }

    /** Somebody has moved: its gaze strikes them, at once. */
    public static void gaze(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("sky_gaze", 12).fade(0, 6).scale((float) Math.sqrt(wideSize(target))), target.position(), 0);
        eyes.burst(GLEAM.size(.12f), chest(target), 16, .06, .28);
        DarknessSounds.play(eyes, chest(target), "gaze", 1.4f, 1f);
    }

    /** Whoever keeps still under it: black water runs up them, a closed eye over their head. */
    public static void keepsStill(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.clear(target, tag);
        eyes.worn(SHELF.living("keep_still", ticks, 8).scale(bodySize(target)).tag(tag).fade(6, 6), target, 0);
    }

    /** Only for one player: at the edge of what they see a tall thin figure stands, and is gone when they look at it. The Permission of Horror. */
    public static void atTheEdge(ServerPlayer one, String tag) {
        Eyes only = Eyes.only(one);
        float yaw = one.getYRot() + (only.level().getRandom().nextBoolean() ? 48 : -48);
        Vec3 at = one.position().add(ahead(yaw, 9));
        only.at(SHELF.still("edge_figure", 0, 60).tag(tag).fade(12, 2), at, yaw + 180);
    }
}
