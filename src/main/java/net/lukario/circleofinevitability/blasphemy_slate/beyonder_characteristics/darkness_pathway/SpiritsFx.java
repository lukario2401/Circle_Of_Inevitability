package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 4: Spirits. The ten spirits and what each does out of its tooth, Requiem, Knell, Seal a Spirit, Break a Tooth, Wild Hunt, the eight Bloodlines, Commander
 * of Spirits and Call the Spirit Out. Visual only.
 */
public final class SpiritsFx {

    private SpiritsFx() {}

    // =========================
    // The spirits themselves
    // =========================

    /** The ten that sit in teeth. The id is the last part of the model spirit_&lt;id&gt;, its icon and its sound. */
    public enum Spirit {
        SEVERED_HANDS("severed_hands", "Severed Hands", 5), MUD_SPIRIT("mud_spirit", "Mud Spirit", 5), FEATHER_SPIRIT("feather_spirit", "Feather Spirit", 5),
        SHAPESHIFTING_SPIRIT("shapeshifting_spirit", "Shapeshifting Spirit", 5), TERROR_BANSHEE("terror_banshee", "Terror Banshee", 5), SHADOW("shadow", "Shadow", 5),
        WRAITH("wraith", "Wraith", 5), LAMPLIGHTER("lamplighter", "Lamplighter", 5), EVIL_SPIRIT("evil_spirit", "Evil Spirit", 4), INTANGIBLE_SPIRIT("intangible_spirit", "Intangible Spirit", 3);

        public final String id, title;
        /** To be met from this Sequence on. */
        public final int from;

        Spirit(String id, String title, int from) {
            this.id = id;
            this.title = title;
            this.from = from;
        }

        /** So many ticks a frame. */
        float pace() {
            return switch (this) {
                case FEATHER_SPIRIT, TERROR_BANSHEE -> 3;
                case SHAPESHIFTING_SPIRIT -> 5;
                case INTANGIBLE_SPIRIT -> 14;
                default -> 8;
            };
        }

        /** Its model for 'ticks'. */
        public ModelFx fx(int ticks) {
            return SHELF.living("spirit_" + id, ticks, pace());
        }
    }

    /** A shade: what rides in the Wild Hunt for an empty tooth, and the nameless spirits. */
    public static ModelFx shade(int ticks) {
        return SHELF.living("spirit_shade", ticks, 8);
    }

    /** A spirit on the body of a creature that is not drawn itself: it turns and walks with it. For everybody, or only for those who see spirits. */
    public static void spirit(Eyes seers, Entity body, Spirit spirit, int ticks, String tag) {
        seers.worn(spirit.fx(ticks).tag(tag).fade(8, 12), body, 0);
    }

    /** A spirit that stands at a spot for a while: a wandering one, one that has come out to do something. Move it with eyes.move(tag, to, way). */
    public static void spiritAt(Eyes seers, Vec3 at, float yaw, Spirit spirit, int ticks, String tag) {
        seers.at(spirit.fx(ticks).tag(tag).fade(8, 12), at, yaw);
    }

    /** Its voice. */
    public static void spiritSounds(Eyes eyes, Vec3 at, Spirit spirit, float volume) {
        switch (spirit) {
            case SEVERED_HANDS -> DarknessSounds.play(eyes, at, "severed_hands", volume, 1f);
            case MUD_SPIRIT -> DarknessSounds.play(eyes, at, "mud_spirit", volume, 1f);
            case FEATHER_SPIRIT -> DarknessSounds.play(eyes, at, "feather_spirit", volume, 1f);
            case SHAPESHIFTING_SPIRIT -> DarknessSounds.play(eyes, at, "shapeshifting_spirit", volume, 1f);
            case TERROR_BANSHEE -> DarknessSounds.play(eyes, at, "terror_banshee", volume, 1f);
            case SHADOW -> DarknessSounds.play(eyes, at, "shadow", volume, 1f);
            case WRAITH -> DarknessSounds.play(eyes, at, "wraith", volume, 1f);
            case LAMPLIGHTER -> DarknessSounds.play(eyes, at, "lamplighter", volume, 1f);
            case EVIL_SPIRIT -> DarknessSounds.play(eyes, at, "evil_spirit", volume, 1f);
            case INTANGIBLE_SPIRIT -> DarknessSounds.play(eyes, at, "intangible_spirit", volume, 1f);
        }
    }

    /** It fades and is gone: after its work, or because somebody struck it. */
    public static void spiritFades(Eyes eyes, Vec3 at) {
        eyes.about(SOUL, at.add(0, 1, 0), 1, 1.6, 18);
        eyes.about(GLOOM, at.add(0, .8, 0), .8, 1.2, 6);
        DarknessSounds.play(eyes, at, "spirit_fades", .8f, 1f);
    }

    // =========================
    // Teeth
    // =========================

    /** The spirit is out at this tick. */
    public static final int TOOTH_ANSWERS = 8;

    /** You tap a tooth: a ring runs out of it, and the spirit in it answers with a light that shoots out to where it is to work. */
    public static void taps(Eyes eyes, LivingEntity who, Spirit spirit, Vec3 to) {
        eyes.held(SHELF.run("tooth_tap", 12).scale(.35f).key(0, pose().forward(.55f)), who, who.getEyeHeight() - .22);
        Vec3 way = to.subtract(mouth(who));
        eyes.later(3, () -> {
            for (int i = 0; i < 6; i++) eyes.particle(SOUL.gravity(0f).friction(1f).lifetime(5, 1), mouth(who), way.scale((.16 + i * .012)));
        });
        eyes.later(TOOTH_ANSWERS, () -> spiritSounds(eyes, to, spirit, 1f));
        DarknessSounds.play(eyes, mouth(who), "tooth_taps", .8f, 1f);
    }

    /** Only you: a row of your teeth in the air before you while you choose. */
    public static void showsTeeth(ServerPlayer you, int ticks, String tag) {
        Eyes.only(you).held(SHELF.still("teeth_row", 0, ticks).scale(.28f).tag(tag).key(0, pose().yaw(180).forward(1.4f)), you, you.getEyeHeight() - .55);
    }

    /** Seal a Spirit: it is drawn out into a spiral that runs into your mouth. Again every 4 ticks; when it is done, sealed. */
    public static void drawsIn(Eyes eyes, LivingEntity you, Vec3 spirit) {
        eyes.between(SHELF.turning("seal_spirit", 5, 2).fade(0, 1), mouth(you), spirit);
    }

    /** ...and it is in the tooth. */
    public static void sealed(Eyes eyes, LivingEntity you, Vec3 spirit) {
        drawsIn(eyes, you, spirit);
        eyes.burst(SOUL, spirit, 14, .03, .12);
        eyes.held(SHELF.comes("tooth", 14, 34).scale(.4f).spin(3).key(0, pose().forward(.7f)), you, you.getEyeHeight() - .25);
        DarknessSounds.play(eyes, mouth(you), "spirit_sealed", 1f, 1f);
    }

    /** The spirit bursts at this tick. */
    public static final int TOOTH_BURSTS = 9;

    /** Break a Tooth: the tooth cracks, and the spirit bursts where it stands, 'radius' blocks wide. */
    public static void breaksTooth(Eyes eyes, LivingEntity you, Vec3 spirit, double radius) {
        eyes.held(SHELF.run("tooth_breaks", 14).scale(.35f).key(0, pose().forward(.7f)), you, you.getEyeHeight() - .25);
        DarknessSounds.play(eyes, mouth(you), "tooth_breaks", 1.2f, 1f);
        eyes.later(TOOTH_BURSTS, () -> {
            eyes.at(SHELF.run("spirit_bursts", 18).scale((float) radius / 3), spirit.add(0, .4, 0), 0);
            eyes.burst(GLOOM.size(.7f), spirit.add(0, 1, 0), 24, .1, .4);
            eyes.burst(SOUL.size(.14f), spirit.add(0, 1, 0), 40, .15, .6);
            DarknessSounds.play(eyes, spirit, "tooth_breaks", 2f, .6f);
        });
    }

    // =========================
    // What they do when you tap
    // =========================

    /** The hands are built round a person's chest, this high. */
    private static final double HANDS = 1.1;

    /** Severed Hands: two pale hands hold somebody. */
    public static void handsHold(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("hands_hold", ticks, 9).scale(bodySize(target)).tag(tag).fade(3, 6).during(0, 0, pose().scale(1.7f)).during(0, 5, pose().scale(1f), Ease.IN), target, 0);
    }

    /** ...or a thing: a door, a portal, a falling block. 'size' 1 is for something a block wide. */
    public static void handsHold(Eyes eyes, Vec3 thing, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.living("hands_hold", ticks, 9).scale(size).tag(tag).fade(3, 6).during(0, 0, pose().scale(1.7f)).during(0, 5, pose().scale(1f), Ease.IN), thing.add(0, -HANDS * size, 0), yaw);
    }

    /** ...or bring something to you: they fly with it. */
    public static void handsBring(Eyes eyes, Vec3 from, Vec3 to, int ticks) {
        eyes.at(SHELF.living("hands_hold", ticks, 5).scale(.7f).key(ticks, pose().forward((float) to.subtract(from).horizontalDistance()).up((float) (to.y - from.y)), Ease.IN_OUT), from.add(0, -HANDS * .7, 0), yaw(from, to));
    }

    /** Mud Spirit: a collar of wet mud carries you through the ground. */
    public static void mudCarries(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("spirit_mud_wrap", ticks, 7).tag(tag).scale(bodySize(who)), who, 0);
    }

    /** You go into the ground, or come out of it. */
    public static void mudCloses(Eyes eyes, Vec3 ground) {
        eyes.burst(DROP.color(0xF0503F33).endColor(0x90503F33).size(.16f), ground.add(0, .2, 0), 26, .06, .26);
        TideFx.ripple(eyes, ground, 1.3f);
        DarknessSounds.play(eyes, ground, "mud_spirit", 1f, 1f);
    }

    /** Feather Spirit: pale wings at your back. */
    public static void wings(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("spirit_wings", ticks, 3).tag(tag).scale(bodySize(who)).fade(6, 8), who, 0);
        eyes.about(FEATHER, chest(who), 2, 1.4, 10);
    }

    /** Shapeshifting Spirit: it has your shape. Over the likeness that stands in your place. */
    public static void shapeshifts(Eyes eyes, LivingEntity who) {
        eyes.at(Spirit.SHAPESHIFTING_SPIRIT.fx(20).fade(1, 14).scale(bodySize(who)), who.position(), who.yBodyRot);
        eyes.about(SOUL, chest(who), .9, 1.6, 12);
    }

    /** ...and somebody has struck it: it turns transparent and fades. */
    public static void shapeshifterFades(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(Spirit.SHAPESHIFTING_SPIRIT.fx(26).fade(0, 22).scale(size).key(26, pose().up(.5f)), at, yaw);
        spiritFades(eyes, at);
    }

    /** Terror Banshee: she drinks an enemy's mind. A thread from it to her, again every 10 ticks. */
    public static void bansheeDrinks(Eyes eyes, Vec3 banshee, LivingEntity target) {
        Vec3 way = banshee.subtract(top(target));
        for (int i = 0; i < 8; i++) eyes.particle(GLEAM.gravity(0f).friction(1f).lifetime(14, 4), top(target).add(way.scale(i * .03)), way.scale(1 / 16.0));
        eyes.worn(SHELF.turning("trembling", 10, 2).scale(bodySize(target)), target, 0);
    }

    /** Shadow: it lies down over your own. */
    public static void shadowLies(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("shadow_lies", ticks, 10).tag(tag).fade(10, 12), who, .02);
    }

    /** Wraith: it is in somebody. */
    public static void wraithIn(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.at(Spirit.WRAITH.fx(12).fade(1, 6).during(0, 10, pose().forward(1.4f).scale(.6f), Ease.IN), beside(target, target.yBodyRot, -1.4, 0), target.yBodyRot);
        eyes.worn(SHELF.living("wraith_inside", ticks, 8).scale(bodySize(target)).tag(tag).delay(8), target, 0);
    }

    /** Lamplighter: it collects a light. */
    public static void lampCollected(Eyes eyes, Vec3 lamp, Vec3 lamplighter) {
        Vec3 way = lamplighter.subtract(lamp);
        for (int i = 0; i < 4; i++) eyes.particle(EMBER.gravity(0f).friction(1f).lifetime(10, 2).size(.12f), lamp, way.scale(.08 + i * .012));
    }

    /** ...and throws them all at one enemy. They arrive after lampsFly ticks. */
    public static void lampsThrown(Eyes eyes, Vec3 from, LivingEntity target, int lights) {
        int ticks = lampsFly(from.distanceTo(target.position()));
        eyes.homing(SHELF.turning("lights_thrown", ticks + 2, 2).scale(.7f + lights * .06f), from, target, target.getBbHeight() * .6, ticks);
        eyes.later(ticks, () -> {
            eyes.burst(EMBER.size(.12f), chest(target), 10 + 3 * lights, .08, .35);
            DarknessSounds.play(eyes, chest(target), "lamps_thrown", 1.3f, 1f);
        });
    }

    public static int lampsFly(double far) {
        return Math.clamp((long) Math.ceil(far / 1.4), 4, 24);
    }

    /** You are gone at this tick. */
    public static final int MIRROR_TAKES = 14;

    /** Intangible Spirit: a sheet of clear ice opens behind you and it carries you off; the same where you come out again. */
    public static void mirrorOpens(Eyes eyes, Vec3 at, float yaw) {
        eyes.at(SHELF.run("mirror_opens", 26).fade(1, 8), at.add(ahead(yaw, -.6)), yaw);
        eyes.at(Spirit.INTANGIBLE_SPIRIT.fx(22).fade(4, 8).during(0, 0, pose().scale(.4f)).during(0, 14, pose().scale(1f), Ease.OUT), at.add(ahead(yaw, -1)), yaw);
        eyes.about(SNOW, at.add(0, 1.2, 0), 2, 2.4, 16);
        DarknessSounds.play(eyes, at, "intangible_spirit", 1.2f, 1f);
    }

    // =========================
    // Requiem
    // =========================

    /** You hum, and within 'radius' of the target everybody is laid to rest. For each of them: atRest. */
    public static void requiem(Eyes eyes, LivingEntity who, LivingEntity target, double radius) {
        eyes.onHead(SHELF.living("hum", 30, 4).key(0, pose().forward(.5f)), who, -.4);
        PoemsFx.wave(eyes, target.position(), PoemsFx.Wave.DEATH, radius, false);
        DarknessSounds.play(eyes, mouth(who), "requiem", 1.2f, 1f);
    }

    /** Five candles whose flames are dark stand round their feet, a grey veil hangs from above, for 'ticks'. */
    public static void atRest(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("requiem_rest", ticks, 10).scale(bodySize(target)).tag(tag).fade(8, 10), target, 0);
        eyes.about(SOUL, chest(target), 1.2 * wideSize(target), target.getBbHeight(), 5);
    }

    /** You put out the point of light at this tick, and the ball stands. */
    public static final int POINT_OUT = 10;

    /** From Sequence 4: you put out a point of light, and a ball of the deepest darkness stands there for 'ticks', in which voices recite. */
    public static void requiemBall(Eyes eyes, LivingEntity who, Vec3 middle, double radius, int ticks, String tag) {
        eyes.at(SHELF.run("requiem_point", 20), hand(who, eyes).add(who.getLookAngle().scale(.6)), who.getYRot());
        eyes.later(POINT_OUT, () -> {
            eyes.at(SHELF.living("requiem_ball", ticks, 9).scale((float) radius / 2).spin(.5f).tag(tag).fade(3, 12).during(0, 0, pose().scale(.05f)).during(0, 8, pose().scale(1f), Ease.OUT), middle, 0);
            DarknessSounds.play(eyes, middle, "point_goes_out", 1.8f, 1f);
        });
    }

    // =========================
    // Knell
    // =========================

    /** The bell strikes at this tick. */
    public static final int KNELL_STRIKES = 8;

    /** A bell that nobody can see rings once beside somebody, and its toll runs 'radius' blocks through everything. */
    public static void knell(Eyes eyes, LivingEntity target, double radius) {
        float size = Math.clamp(wideSize(target), .8f, 3f);
        float yaw = target.yBodyRot + 90;
        Vec3 bell = target.position().add(ahead(yaw, 1.3 * size)).add(0, target.getBbHeight() + 1.1 * size, 0);
        eyes.at(SHELF.run("knell_bell", 22).scale(size).fade(4, 7), bell, yaw - 90);
        eyes.later(KNELL_STRIKES, () -> {
            eyes.at(widened(SHELF.run("knell_toll", 14), (float) radius / 2.5f), target.position().add(0, target.getBbHeight() * .5, 0), 0);
            soulStruck(eyes, target);
            DarknessSounds.play(eyes, bell, "knell", 1.8f, 1f);
        });
    }

    /** Where it strikes a soul: a pale copy is knocked half out of the body and snaps back. */
    public static void soulStruck(Eyes eyes, LivingEntity target) {
        eyes.worn(SHELF.run("soul_struck", 14).scale(bodySize(target)), target, 0);
        eyes.burst(SOUL, chest(target), 14, .05, .2);
    }

    /** ...and everybody else it goes on to, after KNELL_GOES_ON ticks. */
    public static void knellAnswers(Eyes eyes, LivingEntity other) {
        eyes.later(KNELL_GOES_ON, () -> {
            soulStruck(eyes, other);
            DarknessSounds.play(eyes, chest(other), "knell_answers", .8f, 1f);
        });
    }

    public static final int KNELL_GOES_ON = 4;

    /** From Sequence 4 it puts out a light in the soul: their strongest good effect. */
    public static void soulLightOut(Eyes eyes, LivingEntity target) {
        eyes.on(SHELF.run("soul_light_out", 14).scale(bodySize(target)), target, new Vec3(0, target.getBbHeight() * .6, 0), target.yBodyRot);
        DarknessSounds.play(eyes, chest(target), "lights_out", .5f, 1.4f);
    }

    // =========================
    // Wild Hunt
    // =========================

    /** Blocks a tick. */
    public static final double HUNT_SPEED = 1.4;
    /** The first of them sets off at this tick. */
    public static final int HUNT_STARTS = 10;

    /** Rider number 'n' has come 'far' blocks down the lane at this tick. */
    public static int huntAt(int n, double far) {
        return HUNT_STARTS + 2 * n + (int) Math.ceil(far / HUNT_SPEED);
    }

    /**
     * The Wild Hunt rides 'length' blocks from a spot along 'yaw', in a lane 'wide' blocks wide. 'riders': who comes out of your teeth; null is a shade of your
     * own. Every other one rides, the rest are hounds, and each spirit flies along beside its rider.
     */
    public static void hunt(Eyes eyes, Vec3 from, float yaw, double length, double wide, List<Spirit> riders) {
        eyes.at(SHELF.run("hunt_horn", 20).scale(1.4f), from.add(0, 1.6, 0), yaw);
        int rides = (int) Math.ceil(length / HUNT_SPEED);
        for (int i = 0; i < 3; i++) eyes.at(moves(SHELF.turning("hunt_wind", rides + 6, 2).delay(4 + i * 5).scale((float) wide / 5), rides, length), from, yaw);
        for (int n = 0; n < riders.size(); n++) {
            Spirit spirit = riders.get(n);
            double right = ((n * 5) % 9 - 4) / 9.0 * (wide - 1);
            Vec3 at = beside(from, yaw, -1.5 * (n % 3), right);
            int delay = HUNT_STARTS + 2 * n;
            eyes.at(moves(SHELF.turning(n % 2 == 0 ? "hunt_rider" : "hunt_hound", rides + 6, 1.6f).delay(delay), rides, length + 2), at, yaw);
            if (spirit == null) eyes.at(moves(shade(rides + 6).delay(delay), rides, length + 1), at.add(0, 1.7, 0), yaw);
            else eyes.at(moves(spirit.fx(rides + 6).delay(delay).scale(spirit == Spirit.EVIL_SPIRIT || spirit == Spirit.INTANGIBLE_SPIRIT ? .7f : .85f), rides, length + 1), at.add(0, n % 2 == 0 ? 1.3 : .5, 0), yaw);
        }
        DarknessSounds.play(eyes, from.add(0, 1, 0), "hunt", 2.4f, 1f);
    }

    private static ModelFx moves(ModelFx fx, int ticks, double length) {
        return fx.fade(3, 6).key(ticks, pose().forward((float) length));
    }

    /** One of them strikes somebody. */
    public static void riderStrikes(Eyes eyes, LivingEntity target, float yaw) {
        eyes.at(SHELF.run("limb_blow", 8).scale(1.2f * bodySize(target)), chest(target), yaw + 180, 0, eyes.level().getRandom().nextInt(120) - 60);
        eyes.burst(GLOOM, chest(target), 5, .04, .16);
        eyes.burst(GLEAM, chest(target), 5, .05, .2);
        DarknessSounds.play(eyes, chest(target), "rider", .9f, 1f);
    }

    // =========================
    // Bloodline
    // =========================

    /** Whose blood it is. The id is the last part of the model blood_&lt;id&gt; (its sign) and of the icon. */
    public enum Blood {
        EVERNIGHT("evernight", "Evernight"), DEATH("death", "Death"), ETERNAL_BLAZING_SUN("eternal_blazing_sun", "Eternal Blazing Sun"), LORD_OF_STORMS("lord_of_storms", "Lord of Storms"),
        GOD_OF_KNOWLEDGE("god_of_knowledge", "God of Knowledge"), GOD_OF_STEAM("god_of_steam", "God of Steam"), EARTH_MOTHER("earth_mother", "Earth Mother"), GOD_OF_COMBAT("god_of_combat", "God of Combat");

        public final String id, title;

        Blood(String id, String title) {
            this.id = id;
            this.title = title;
        }
    }

    /** You use your Bloodline: the sign of the god hangs over your hand. */
    public static void blood(Eyes eyes, LivingEntity who, Blood blood) {
        eyes.held(SHELF.still("blood_" + blood.id, 0, 34).fade(5, 8).spin(5).key(0, pose().forward(.7f).right(.45f)).key(10, pose().up(.35f), Ease.OUT), who, who.getBbHeight() * .62);
        eyes.burst(GLEAM, hand(who, eyes), 10, .03, .12);
        DarknessSounds.play(eyes, hand(who, eyes), "blood", 1f, 1f);
    }

    /** Evernight: whoever sees you lies down. A wave of sleep. */
    public static void bloodOfEvernight(Eyes eyes, LivingEntity who, double radius) {
        PoemsFx.wave(eyes, who.position(), PoemsFx.Wave.CALM, radius, true);
    }

    /** Death: a collar of small bones round the neck of the spirit that serves you. */
    public static void bloodCollar(Eyes eyes, LivingEntity spirit, int ticks, String tag) {
        eyes.worn(SHELF.living("blood_collar", ticks, 9).scale(bodySize(spirit)).tag(tag).fade(4, 8), spirit, 0);
    }

    /** Eternal Blazing Sun: one beam of clean light, from your hand to where it ends. */
    public static void bloodBeam(Eyes eyes, LivingEntity who, Vec3 to) {
        Vec3 from = hand(who, eyes);
        eyes.between(SHELF.living("blood_beam", 14, 2).fade(1, 8).scale(1.4f, 1.4f, 1), from, to);
        eyes.burst(EMBER.color(0xFFFFF4D0).endColor(0x00FFD070), to, 24, .06, .3);
        DarknessSounds.play(eyes, from, "blood_beam", 1.6f, 1f);
    }

    /** Lord of Storms: lightning that jumps from one spirit to the next. The first is you. Jump number n strikes at n * BOLT_JUMPS. */
    public static void bloodBolts(Eyes eyes, List<Vec3> way) {
        for (int i = 1; i < way.size(); i++) {
            Vec3 from = way.get(i - 1), to = way.get(i);
            eyes.later((i - 1) * BOLT_JUMPS, () -> {
                eyes.between(SHELF.turning("blood_bolt", 8, 2).fade(0, 4), from, to);
                eyes.burst(SPARK, to, 10, .08, .3);
            });
        }
        if (!way.isEmpty()) DarknessSounds.play(eyes, way.getFirst(), "blood_bolt", 1.6f, 1f);
    }

    public static final int BOLT_JUMPS = 2;

    /** God of Knowledge: its name is read, on a strip of parchment over it, for 'ticks'. */
    public static void bloodName(Eyes eyes, LivingEntity spirit, LivingEntity you, int ticks, String tag) {
        eyes.over(SHELF.comes("blood_name", 14, ticks).scale(Math.min(2, wideSize(spirit))).tag(tag), spirit, .45, you);
    }

    /** God of Steam: an iron nail with a spirit in it goes into the thing in your hand. The blow at NAILED. */
    public static void bloodNail(Eyes eyes, LivingEntity who, Vec3 spirit) {
        Vec3 way = hand(who, eyes).subtract(spirit);
        for (int i = 0; i < 10; i++) eyes.particle(SOUL.gravity(0f).friction(1f).lifetime(NAILED, 1), spirit, way.scale((.8 + .04 * i) / NAILED));
        eyes.held(SHELF.run("blood_nail", 20).scale(.6f).key(0, pose().forward(.7f).right(.4f)), who, who.getBbHeight() * .5);
        eyes.later(NAILED, () -> eyes.burst(SPARK, hand(who, eyes), 14, .06, .24));
    }

    public static final int NAILED = 8;

    /** Earth Mother: roots hold something that has no body. */
    public static void bloodRoots(Eyes eyes, LivingEntity spirit, int ticks, String tag) {
        eyes.worn(SHELF.comesAlive("blood_roots", 12, 5, ticks, 8).scale(bodySize(spirit)).tag(tag), spirit, 0);
        DarknessSounds.play(eyes, spirit.position(), "blood_roots", .9f, 1f);
    }

    /** God of Combat: dusk light round your fist and your weapon. */
    public static void bloodHand(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.living("blood_hand", ticks, 4).tag(tag).key(0, pose().right(.36f).forward(.28f)), who, who.getBbHeight() * .42);
    }

    // =========================
    // Commander of Spirits, Call the Spirit Out
    // =========================

    /** They open their eyes at this tick and are yours. */
    public static final int COMMANDED = 40;

    /** All spirits and undead within 'radius' fall asleep on the spot; after two seconds a ring of eyes opens round you, and theirs too. */
    public static void commander(Eyes eyes, LivingEntity who, double radius) {
        Vec3 at = who.position();
        eyes.at(SHELF.of("commander").lifetime(COMMANDED + 26).fade(8, 10).key(0, pose().frame(0)).key(COMMANDED - 4, pose().frame(1)).key(COMMANDED + 2, pose().frame(5), Ease.OUT).key(COMMANDED + 24, pose().frame(8)), at, who.yBodyRot);
        PoemsFx.wave(eyes, at, PoemsFx.Wave.DEATH, radius, true);
        eyes.later(COMMANDED, () -> PoemsFx.wave(eyes, at, PoemsFx.Wave.HORROR, radius, false));
        DarknessSounds.play(eyes, chest(who), "commander", 2.4f, 1f);
    }

    /** Over each of them: a crown of shadow, whose eye sleeps for COMMANDED ticks and is awake from then on. */
    public static void commanded(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.of("commanded").lifetime(ticks).fade(6, 10).scale(wideSize(one)).tag(tag).key(0, pose().frame(0)).key(COMMANDED, pose().frame(0)).key(COMMANDED + 5, pose().frame(1)).swings(8).loopFrom(COMMANDED + 5, 1, 4), one, .2, null);
    }

    /** The Spirit Body stands beside its body at this tick. */
    public static final int SPIRIT_IS_OUT = 20;

    /** You pull the Spirit Body out of somebody, 'yaw' is the way it comes: toward you. It stands beside its body for 'ticks', and the body is empty. */
    public static void spiritOut(Eyes eyes, LivingEntity target, float yaw, int ticks, String tag) {
        float size = bodySize(target);
        eyes.on(SHELF.run("spirit_out", SPIRIT_IS_OUT + 3).scale(size).fade(1, 2), target, Vec3.ZERO, yaw);
        eyes.at(SHELF.living("spirit_alone", ticks, 4).scale(size).delay(SPIRIT_IS_OUT).tag(tag).fade(2, 8), spiritSpot(target, yaw), yaw);
        eyes.worn(SHELF.living("empty_body", ticks, 10).scale(size).delay(SPIRIT_IS_OUT).tag(tag).fade(4, 8), target, 0);
        eyes.about(SOUL, chest(target), 1.2 * size, 1.6 * size, 16);
        DarknessSounds.play(eyes, chest(target), "spirit_out", 1.4f, 1f);
    }

    /** Where it stands. */
    public static Vec3 spiritSpot(LivingEntity target, float yaw) {
        return target.position().add(ahead(yaw, 1.5 * bodySize(target)));
    }

    /** It goes back into its body, or the body has died and it goes into your tooth (then call sealed too). */
    public static void spiritReturns(Eyes eyes, LivingEntity target, Vec3 spirit, String tag) {
        eyes.clear(spirit, tag);
        eyes.clear(target, tag);
        soulStruck(eyes, target);
        DarknessSounds.play(eyes, chest(target), "soul_returns", .9f, 1f);
    }
}
