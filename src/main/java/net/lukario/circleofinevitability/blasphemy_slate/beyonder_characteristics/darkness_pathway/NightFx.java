package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 1: Night. Black Crescent, Lights Out, Ask the Night, Black Hair, Wolf's Jaws, Night Domain, Sword of Darkness, Nightfall, Eternal Rest, Reap and the
 * Destination of All Things. Visual only: nobody is hurt, no block and no light is touched.
 */
public final class NightFx {

    private NightFx() {}

    // =========================
    // Black Crescent
    // =========================

    /** Blocks a tick. */
    public static final double CRESCENT_SPEED = 1.7;

    public static int crescentTicks(double blocks) {
        return Math.max(2, (int) Math.ceil(blocks / CRESCENT_SPEED));
    }

    /** As wide as the night is deep: 1 block at 0, 4 at 10. */
    public static float crescentWidth(int night) {
        return 1 + .3f * Math.clamp(night, 0, 10);
    }

    /** A thin black moon flies 'blocks' far along 'way', without a sound for whoever it is meant for. It is so far after crescentTicks. */
    public static void crescent(Eyes eyes, Vec3 from, Vec3 way, double blocks, int night) {
        fly(eyes, from, way, blocks, night, 0);
        DarknessSounds.play(eyes, from, "crescent", .8f, 1.2f - night * .04f);
    }

    private static void fly(Eyes eyes, Vec3 from, Vec3 way, double blocks, int night, int delay) {
        int ticks = crescentTicks(blocks);
        eyes.facing(SHELF.turning("black_crescent", ticks + 3, 2).delay(delay).scale(crescentWidth(night)).fade(1, 3).key(ticks, pose().forward((float) blocks)), from.add(0, -.5 * crescentWidth(night), 0), way);
        for (int i = 0; i < blocks; i += 2) {
            Vec3 at = from.add(way.normalize().scale(i));
            eyes.later(delay + crescentTicks(i), () -> eyes.about(GLOOM.size(.2f), at, .6 * crescentWidth(night), .1, 1));
        }
    }

    /** From Sequence 8 it turns round at the end of its way and comes back. 'end' is where it turned, 'to' where it was thrown from. */
    public static void crescentBack(Eyes eyes, Vec3 end, Vec3 to, int night) {
        fly(eyes, end, to.subtract(end), end.distanceTo(to), night, 0);
        DarknessSounds.play(eyes, end, "crescent_back", .7f, 1f);
    }

    /** From Sequence 5 a spirit steers it: from one spot of 'path' to the next. It is at spot i after the crescentTicks of all stretches before it. */
    public static void crescentLed(Eyes eyes, List<Vec3> path, int night) {
        int delay = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 way = path.get(i).subtract(path.get(i - 1));
            if (way.lengthSqr() < 1e-4) continue;
            fly(eyes, path.get(i - 1), way, way.length(), night, delay);
            delay += crescentTicks(way.length());
        }
        if (!path.isEmpty()) DarknessSounds.play(eyes, path.getFirst(), "crescent", .8f, .95f);
    }

    /** It goes through somebody. */
    public static void crescentHits(Eyes eyes, LivingEntity target, Vec3 way) {
        eyes.at(SHELF.run("crescent_cut", 9).scale(bodySize(target)), chest(target), Spells.yawOf(way) + 180f, 0, eyes.level().getRandom().nextInt(50) - 25);
        eyes.burst(DROP, chest(target), 8, .05, .16);
        eyes.burst(GLEAM, chest(target), 5, .03, .12);
        DarknessSounds.play(eyes, chest(target), "crescent_hit", .8f, 1f);
    }

    /** From Sequence 4 it can come from anywhere: it strikes at this tick. */
    public static final int CRESCENT_RISES = 7;

    /** It rises out of a dark spot, behind somebody's shield if you like, and falls on them. */
    public static void crescentRises(Eyes eyes, Vec3 spot, LivingEntity target, int night) {
        float yaw = yaw(spot, target.position());
        eyes.at(SHELF.run("crescent_rises", 14).scale(.6f * crescentWidth(night)), spot, yaw);
        eyes.about(GLOOM, spot.add(0, .2, 0), 1, .3, 5);
        eyes.later(CRESCENT_RISES, () -> crescentHits(eyes, target, ahead(yaw, 1)));
        DarknessSounds.play(eyes, spot, "crescent", .7f, .8f);
    }

    /** Sequence 0: out of the shadow of every one of them. */
    public static void crescentsEverywhere(Eyes eyes, List<? extends LivingEntity> targets) {
        for (LivingEntity target : targets) crescentRises(eyes, beside(target, target.yBodyRot, -1.1 * wideSize(target), 0), target, 6);
    }

    /** Sequence 2: the hit does not show. Only you see the thin line, wider with every wound. 'wounds' from 1. */
    public static void hiddenWound(ServerPlayer you, LivingEntity target, int wounds, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(target, tag);
        only.on(SHELF.still("hidden_wound", Math.min(2, wounds / 2), ticks).scale(.7f * bodySize(target) * (1 + .12f * Math.min(wounds, 6))).tag(tag).key(0, pose().forward(target.getBbWidth() * .6f)), target, new Vec3(0, target.getBbHeight() * .6, 0), Eyes.facingYaw(target, you));
    }

    /** ...and all of them open together. */
    public static void woundsOpen(Eyes eyes, LivingEntity target, LivingEntity you, int wounds) {
        for (int i = 0; i < Math.clamp(wounds, 1, 6); i++) {
            eyes.on(SHELF.run("hidden_wound", 10).scale(bodySize(target)).delay(i).key(0, pose().forward(target.getBbWidth() * .4f)), target, new Vec3(0, target.getBbHeight() * (.35 + .12 * i), 0), Eyes.facingYaw(target, you) + (i % 2 == 0 ? 20 : -20) * i);
        }
        eyes.burst(DROP, chest(target), 6 + 4 * wounds, .06, .22);
        eyes.burst(GLEAM, chest(target), 6 + 3 * wounds, .04, .18);
        DarknessSounds.play(eyes, chest(target), "wound_opens", 1f, 1f);
    }

    // =========================
    // Lights Out
    // =========================

    /** The flame is gone at this tick: put the light out then. */
    public static final int LIGHT_GONE = 7;

    /** One light goes out: the flame bends, shrinks to a crimson spark and leaves a thread of smoke. 'lamp' is the middle of its flame. */
    public static void lightOut(Eyes eyes, Vec3 lamp) {
        eyes.at(SHELF.run("light_out", 18), lamp.add(0, -.15, 0), eyes.level().getRandom().nextInt(360));
        eyes.later(LIGHT_GONE, () -> eyes.about(GLOOM, lamp, .5, .4, 4));
        DarknessSounds.play(eyes, lamp, "lights_out", .9f, 1f);
    }

    /** Many of them, one after the other from the middle outward, 64 at most to be seen. Light number i goes out at lightDelay(...) + LIGHT_GONE. */
    public static void lightsOut(Eyes eyes, Vec3 middle, List<Vec3> lamps) {
        for (Vec3 lamp : lamps.subList(0, Math.min(64, lamps.size()))) {
            int delay = lightDelay(middle, lamp);
            eyes.later(delay, () -> {
                eyes.at(SHELF.run("light_out", 18), lamp.add(0, -.15, 0), 0);
                eyes.later(LIGHT_GONE, () -> eyes.about(GLOOM, lamp, .5, .4, 3));
            });
        }
        DarknessSounds.play(eyes, middle, "lights_out", 1.4f, .9f);
    }

    public static int lightDelay(Vec3 middle, Vec3 lamp) {
        return (int) Math.min(20, middle.distanceTo(lamp) * .8);
    }

    /** From Sequence 6 a patch of pitch darkness stays where it was. */
    public static void darkPatch(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.living("dark_patch", ticks, 9).tag(tag).fade(8, 12).spin(.8f), at, eyes.level().getRandom().nextInt(360));
    }

    /** From Sequence 5 a spirit keeps watch there. */
    public static void lightWatch(Eyes eyes, Vec3 at, int ticks, String tag) {
        eyes.at(SHELF.living("light_watch", ticks, 7).loopFrom(0, 0, 2).fade(6, 10).tag(tag), at, eyes.level().getRandom().nextInt(360));
    }

    /** Somebody has lit a light near it: it opens its eye and looks that way. The light goes out like the others. */
    public static void lightWatchLooks(Eyes eyes, Vec3 at, Vec3 lamp) {
        eyes.at(SHELF.still("light_watch", 3, 20).scale(1.4f), at, yaw(at, lamp));
        eyes.line(GLEAM, at.add(0, .3, 0), lamp, 3);
        DarknessSounds.play(eyes, at, "ask_the_night", .5f, 1.5f);
    }

    /** A light burns again by itself. */
    public static void lightReturns(Eyes eyes, Vec3 lamp) {
        eyes.at(SHELF.through("light_out", 10, 3, 0), lamp.add(0, -.15, 0), 0);
        DarknessSounds.play(eyes, lamp, "light_returns", .7f, 1f);
    }

    // =========================
    // Ask the Night
    // =========================

    /** A wide black eye opens over you and looks once round. */
    public static void asksTheNight(Eyes eyes, LivingEntity who) {
        eyes.over(SHELF.run("night_answers", 34), who, 1.1, null);
        eyes.at(widened(SHELF.run("domain_surge", 24), 3), who.position(), 0);
        DarknessSounds.play(eyes, top(who), "ask_the_night", 1f, 1f);
    }

    /** Only you: a small silver moon over somebody the night shows you, crimson and pointed at you if they hunt you. */
    public static void shows(ServerPlayer you, LivingEntity one, boolean huntsYou, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.clear(one, tag);
        only.over(SHELF.still("seen_mark", huntsYou ? 1 : 0, ticks).tag(tag), one, .55, you);
    }

    /** Sequence 4, only you: a thin line from an enemy to the one it wants to strike next. Again every 10 ticks. */
    public static void intent(ServerPlayer you, LivingEntity enemy, LivingEntity next) {
        Eyes.only(you).between(SHELF.living("intent_line", 11, 4).fade(1, 1), chest(enemy), chest(next));
    }

    // =========================
    // Black Hair
    // =========================

    /** The hair holds them from this tick on. */
    public static final int HAIR_HOLDS = 12;

    /** Thousands of black hairs grow out of the dark round somebody and hold them for 'ticks'. */
    public static void hair(Eyes eyes, LivingEntity target, int ticks, String tag) {
        float size = bodySize(target);
        eyes.worn(SHELF.run("hair_grows", 18).scale(size).fade(1, 3), target, 0);
        eyes.worn(SHELF.turning("hair_holds", ticks, 6).scale(size).delay(HAIR_HOLDS + 2).fade(2, 8).tag(tag), target, 0);
        eyes.about(STRAND, chest(target), 1.8 * size, 1.6 * size, 14);
        eyes.later(HAIR_HOLDS, () -> DarknessSounds.play(eyes, chest(target), "hair_holds", .9f, 1f));
        DarknessSounds.play(eyes, chest(target), "hair_grows", 1f, 1f);
    }

    /** It pulls tighter: with every second of its damage. */
    public static void hairTightens(Eyes eyes, LivingEntity target) {
        eyes.about(STRAND, chest(target), 1.4 * bodySize(target), 1.4 * bodySize(target), 6);
        eyes.burst(GLEAM, chest(target), 4, .03, .1);
        DarknessSounds.play(eyes, chest(target), "hair_holds", .6f, 1.1f);
    }

    public static void hairLetsGo(Eyes eyes, LivingEntity target, String tag) {
        eyes.clear(target, tag);
        eyes.worn(SHELF.back("hair_grows", 12).scale(bodySize(target)), target, 0);
    }

    /** A plait of hair from you to a wall that pulls you there, or from the hair to whoever it fetches. Again every 3 ticks while it pulls. */
    public static void hairPulls(Eyes eyes, Vec3 from, Vec3 to) {
        eyes.between(SHELF.living("hair_rope", 5, 3).fade(0, 1), from, to);
    }

    // =========================
    // Wolf's Jaws
    // =========================

    /** They shut at this tick: that is the bite. */
    public static final int JAWS_SHUT = 13;

    /** How large the jaws are for somebody: 1 is four blocks wide, enough for everybody within 2. */
    public static float jawsSize(LivingEntity target) {
        return Math.clamp(wideSize(target) * .75f, .8f, 3f);
    }

    /** The dark under somebody opens, the jaws of the demonic wolf come up and shut, and hold them for a second. */
    public static void jaws(Eyes eyes, LivingEntity target, float size, int holds, String tag) {
        Vec3 at = target.position();
        float yaw = eyes.level().getRandom().nextInt(360);
        eyes.at(SHELF.of("wolf_jaws").scale(size).lifetime(JAWS_SHUT + holds).fade(1, 1).tag(tag).key(0, pose().frame(0)).key(9, pose().frame(3), Ease.OUT)
                .key(JAWS_SHUT, pose().frame(5), Ease.IN).key(JAWS_SHUT + 4, pose().frame(7)), at, yaw);
        eyes.at(SHELF.run("wolf_jaws_eat", 14).scale(size).delay(JAWS_SHUT + holds), at, yaw);
        DarknessSounds.play(eyes, at, "jaws_open", 1.1f, 1f);
        eyes.later(JAWS_SHUT, () -> {
            eyes.burst(GLEAM.size(.12f), at.add(0, 1.2 * size, 0), 16, .08, .3);
            eyes.burst(GLOOM, at.add(0, .6, 0), 10, .05, .18);
            eyes.ring(ROCK, at.add(0, .2, 0), 1.6 * size, 16, .06);
            DarknessSounds.play(eyes, at.add(0, 1, 0), "jaws_shut", 1.6f, 1f);
        });
    }

    /** What died in them feeds you: what is left runs to you. */
    public static void jawsFeed(Eyes eyes, Vec3 at, LivingEntity you) {
        Vec3 way = chest(you).subtract(at);
        for (int i = 0; i < 14; i++) eyes.particle(GLEAM.gravity(0f).friction(1f).lifetime(12, 4), at.add((i % 5 - 2) * .2, .4 + i * .08, (i % 3 - 1) * .3), way.scale(1 / 12.0));
        DarknessSounds.play(eyes, at, "jaws_eat", 1f, 1f);
    }

    /** From Sequence 3 the jaws howl, and so does the wolf: rings of dark and crimson as wide as it can be heard. */
    public static void howl(Eyes eyes, Vec3 at, double radius) {
        eyes.at(SHELF.run("wolf_howl", 20).scale((float) Math.min(4, radius / 3.8)), at, 0);
        DarknessSounds.play(eyes, at, "wolf_howl", (float) Math.clamp(radius / 8, 1.2, 4), 1f);
    }

    // =========================
    // Night Domain
    // =========================

    /** Which water fills it. */
    public enum Water {
        CALM("calm", "Calm water"), BLACK("black", "Black water");

        /** Of the icon domain_&lt;id&gt; and of the floor domain_&lt;id&gt;. */
        public final String id, title;

        Water(String id, String title) {
            this.id = id;
            this.title = title;
        }

        public Water other() {
            return this == CALM ? BLACK : CALM;
        }
    }

    /** The darkness has reached the edge at this tick. */
    public static final int DOMAIN_FULL = 20;

    /** Pure darkness surges out of a spot and fills it for 'ticks'. */
    public static void domainOpens(Eyes eyes, Vec3 at, double radius, Water water, int ticks, String tag) {
        surge(eyes, at, radius, DOMAIN_FULL);
        eyes.later(DOMAIN_FULL / 2, () -> eyes.burst(DROP.size(.16f), at.add(0, .4, 0), 40, .1, .45));
        domainStands(eyes, at, radius, water, ticks, tag);
        DarknessSounds.play(eyes, at.add(0, 1, 0), "domain_opens", 2f, 1f);
    }

    /** Only the floor and the edge, 'ticks' long: for a Domain that has moved, whose water was turned, or for somebody who has just come. */
    public static void domainStands(Eyes eyes, Vec3 at, double radius, Water water, int ticks, String tag) {
        eyes.clear(at, tag);
        float half = (float) radius;
        eyes.at(SHELF.still("domain_" + water.id, 0, ticks).scale(half, 1, half).spin(water == Water.CALM ? .08f : -.35f).tag(tag).fade(14, 14), at.add(0, .03, 0), 0);
        eyes.ringOf(SHELF.still("domain_wall", 0, ticks).tag(tag).fade(18, 14).scale(1, (float) Math.clamp(radius / 14, 1, 2.6), 1).during(0, 0, pose().up(-3.5f)).during(0, 18, pose().up(0f), Ease.OUT), at, radius, 4);
    }

    /** You turn the water over: a wave of the other one runs over the old. */
    public static void domainTurns(Eyes eyes, Vec3 at, double radius, Water now, int ticks, String tag) {
        surge(eyes, at, radius, 14);
        eyes.ring(now == Water.CALM ? SILVER_DUST : GLEAM, at.add(0, .3, 0), 1.5, 40, radius / 30);
        eyes.later(6, () -> domainStands(eyes, at, radius, now, ticks, tag));
        DarknessSounds.play(eyes, at.add(0, 1, 0), "domain_turns", 1.4f, 1f);
    }

    public static void domainEnds(Eyes eyes, Vec3 at, double radius, String tag) {
        eyes.clear(at, tag);
        eyes.at(widened(SHELF.back("domain_surge", 18), (float) radius), at, 0);
        DarknessSounds.play(eyes, at.add(0, 1, 0), "domain_ends", 1.4f, 1f);
    }

    /** Darkness runs outward over the ground, 'radius' blocks in 'ticks'. */
    public static void surge(Eyes eyes, Vec3 at, double radius, int ticks) {
        eyes.at(widened(SHELF.run("domain_surge", ticks + 4), (float) radius).fade(0, 4).key(0, pose().scale(.12f)).key(ticks, pose().scale(1f), Ease.OUT), at, 0);
    }

    /** They are gone at this tick, and there at the other end just as long after they began to rise. */
    public static final int SUNK = 12;

    /** Sequence 3: you sink into your own Domain... */
    public static void sinks(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("domain_sink", SUNK + 6).scale(bodySize(who)), who.position(), who.yBodyRot);
        DarknessSounds.play(eyes, who.position(), "undertow", .7f, 1.2f);
    }

    /** ...and rise anywhere else in it. */
    public static void surfaces(Eyes eyes, LivingEntity who, Vec3 at) {
        eyes.at(SHELF.back("domain_sink", SUNK + 4).scale(bodySize(who)), at, who.yBodyRot);
        eyes.later(SUNK / 2, () -> TideFx.splash(eyes, at, 1.4f));
        DarknessSounds.play(eyes, at, "tide_rises", 1f, .9f);
    }

    /** Calm water swallows a shot, or a bolt of lightning, at its edge. */
    public static void swallows(Eyes eyes, Vec3 shot, Vec3 way) {
        eyes.facing(SHELF.run("destination_eats", 9), shot, way);
        TideFx.ripple(eyes, shot, .8f);
        DarknessSounds.play(eyes, shot, "tide_rises", .5f, 1.5f);
    }

    // =========================
    // Sword of Darkness
    // =========================

    /** It is in your hand at this tick. */
    public static final int SWORD_DRAWN = 20;

    /** The bone sword is drawn from the depths of the darkness. From Sequence 2 without a sound. */
    public static void swordDrawn(Eyes eyes, LivingEntity who, boolean silent) {
        eyes.held(SHELF.run("sword_drawn", SWORD_DRAWN + 6).fade(1, 3).key(0, pose().forward(.9f).right(.45f).up(.1f)), who, who.getBbHeight() * .5);
        eyes.later(SWORD_DRAWN, () -> eyes.burst(GLEAM, chest(who).add(ahead(who.yBodyRot, .9)), 16, .04, .16));
        if (!silent) DarknessSounds.play(eyes, chest(who), "sword_drawn", 3f, 1f);
    }

    /** It floats at your shoulder, point up, as long as you hold it. */
    public static void swordHeld(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.still("sword", 0, ticks).tag(tag).scale(.8f * bodySize(who)).key(0, pose().right(.75f).forward(-.25f).roll(-14).frame(0)), who, who.getBbHeight() * .55);
    }

    /** What the three swings of Sequence 1 mean. */
    public enum Meaning {
        ETERNAL_REST("sword_rest", "eternal_rest"), DESPAIR("sword_despair", "despair"), DESTRUCTION("sword_destruction", "breaks_off");

        final String model, sound;

        Meaning(String model, String sound) {
            this.model = model;
            this.sound = sound;
        }
    }

    /** The wave starts this long after the swing began, and runs so many blocks a tick. */
    public static final int WAVE_STARTS = 4;
    public static final double WAVE_SPEED = 2.4;

    public static int waveTicks(double blocks) {
        return Math.max(1, (int) Math.ceil(blocks / WAVE_SPEED));
    }

    /** A swing: a wave of pure darkness, 'wide' blocks wide, runs 'far' blocks along 'way'. It is 'n' blocks away after WAVE_STARTS + waveTicks(n). */
    public static void swordWave(Eyes eyes, LivingEntity who, Vec3 way, double wide, double far) {
        Vec3 flat = new Vec3(way.x, way.y * .6, way.z);
        eyes.at(SHELF.run("sword_swing", 9).scale(1.2f * bodySize(who)), who.position(), Spells.yawOf(way));
        int ticks = waveTicks(far);
        eyes.facing(SHELF.turning("sword_wave", ticks + 5, 2).delay(WAVE_STARTS).scale((float) wide / 12, (float) Math.min(1.6, wide / 12), 1).fade(1, 5).key(ticks, pose().forward((float) far)), who.position(), flat);
        for (int i = 2; i < far; i += 3) {
            Vec3 at = who.position().add(flat.normalize().scale(i));
            eyes.later(WAVE_STARTS + waveTicks(i), () -> eyes.about(DROP.size(.14f), at.add(0, .5, 0), wide * .8, .8, 5));
        }
        DarknessSounds.play(eyes, chest(who), "sword_wave", 2f, 1f);
    }

    /** Sequence 0: it runs in every direction. */
    public static void swordRing(Eyes eyes, LivingEntity who, double radius) {
        int ticks = waveTicks(radius);
        eyes.at(SHELF.run("sword_swing", 9).scale(1.2f * bodySize(who)).key(9, pose().yaw(360)), who.position(), who.yBodyRot);
        for (int i = 0; i < 16; i++) {
            // each piece stands three blocks from the middle: it runs outward by growing
            eyes.at(SHELF.turning("sword_ring", ticks + 5, 2).delay(WAVE_STARTS).scale(1, .32f, 1).fade(1, 5).key(0, pose().scale(1f)).key(ticks, pose().scale((float) radius / 3)), who.position(), i * 22.5f);
        }
        DarknessSounds.play(eyes, chest(who), "sword_ring", 3f, 1f);
    }

    /** What a wave of Sequence 1 does to somebody shows over them. */
    public static void swordMeans(Eyes eyes, LivingEntity target, Meaning meaning) {
        eyes.on(SHELF.run(meaning.model, 22).scale(bodySize(target)), target, new Vec3(0, target.getBbHeight() * (meaning == Meaning.ETERNAL_REST ? 1.2 : .55), 0), target.yBodyRot);
        DarknessSounds.play(eyes, chest(target), meaning.sound, .8f, meaning == Meaning.ETERNAL_REST ? 1.3f : 1f);
    }

    // =========================
    // Nightfall
    // =========================

    /** It is night at this tick: change the sky then. */
    public static final int NIGHT_FALLS = 34;

    /** Night falls on everything within 'radius': the crimson moon goes up over you while the sky folds down, and stays for 'ticks'. */
    public static void nightfall(Eyes eyes, LivingEntity who, double radius, int ticks, String tag) {
        Vec3 at = who.position();
        eyes.at(SHELF.run("nightfall", NIGHT_FALLS + 10).fade(2, 8), at, who.yBodyRot);
        eyes.later(NIGHT_FALLS / 2, () -> surge(eyes, at, radius, NIGHT_FALLS));
        eyes.later(NIGHT_FALLS, () -> nightMoon(eyes, at.add(ahead(who.yBodyRot, 60)).add(0, 55, 0), at, ticks, tag));
        DarknessSounds.playFor(eyes, "nightfall", 1f, 1f);
    }

    /** Only the moon, 15 blocks across, hung up at a spot and turned to 'seenFrom'. */
    public static void nightMoon(Eyes eyes, Vec3 sky, Vec3 seenFrom, int ticks, String tag) {
        eyes.facing(SHELF.still("night_moon", 0, ticks).scale(2f).fade(40, 40).tag(tag), sky, seenFrom.subtract(sky));
    }

    /** What a lamp is while night has fallen: a crimson spark in a cage of shadow. */
    public static void lampSpark(Eyes eyes, Vec3 lamp, int ticks, String tag) {
        eyes.at(SHELF.living("lamp_spark", ticks, 6).tag(tag), lamp.add(0, -.2, 0), eyes.level().getRandom().nextInt(4) * 90);
    }

    public static void nightEnds(Eyes eyes, Vec3 moon, String tag) {
        eyes.clear(moon, tag);
        DarknessSounds.playFor(eyes, "night_ends", .8f, 1f);
    }

    // =========================
    // Eternal Rest
    // =========================

    /** They lie down on a black bier among pale lilies, for 'ticks'. 'yaw' is where their head points. Their body has to lie there by then: at RESTS. */
    public static void eternalRest(Eyes eyes, LivingEntity target, float yaw, int ticks, String tag) {
        float size = bodySize(target);
        eyes.at(SHELF.comes("rest_bed", RESTS + 14, ticks).scale(size).tag(tag), target.position(), yaw);
        eyes.at(SHELF.living("rest_moon", ticks - RESTS, 14).delay(RESTS).scale(size).tag(tag).fade(16, 12), target.position().add(0, 2 * size, 0), yaw);
        eyes.about(PETAL, target.position().add(0, 1.2 * size, 0), 3 * size, 1, 14);
        DarknessSounds.play(eyes, target.position(), "eternal_rest", 1.4f, 1f);
    }

    public static final int RESTS = 16;

    /** The mark over them while you still look: 2 seconds until they lie down. 'part' 0 to 1. */
    public static void restComes(Eyes eyes, LivingEntity target, double part) {
        eyes.about(PETAL, top(target), 1.6 * wideSize(target), .6, 1 + (int) (part * 4));
        eyes.about(SILVER_DUST, chest(target), 1.2 * wideSize(target), target.getBbHeight(), 2);
    }

    /** You wake them, or they woke by themselves. */
    public static void restEnds(Eyes eyes, Vec3 at, String tag) {
        eyes.clear(at, tag);
        eyes.burst(PETAL, at.add(0, .5, 0), 16, .04, .16);
        DarknessSounds.play(eyes, at, "wakes", .7f, 1f);
    }

    // =========================
    // Reap
    // =========================

    /** You have lifted the scythe for a second: it swings. */
    public static final int REAP_SWINGS = 20;
    /** The blade is in front of you so long after the swing began: that is the blow. */
    public static final int REAPS = 5;

    public static void reapWindup(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.comes("reap_windup", REAP_SWINGS - 2, REAP_SWINGS + 1).fade(2, 1).scale(bodySize(who)), who, 0);
        DarknessSounds.play(eyes, chest(who), "reap_windup", 3f, 1f);
    }

    /** It goes once round you, in a half circle of 'radius' blocks to the front. */
    public static void reap(Eyes eyes, LivingEntity who, double radius) {
        Vec3 at = who.position().add(0, who.getBbHeight() * .1, 0);
        float yaw = who.getYRot();
        // near you one sees the blade, further off the dark it throws
        for (float size : new float[]{1f, (float) radius / 9, (float) radius / 3}) {
            eyes.at(SHELF.run("reap", 12).scale(size, (float) Math.sqrt(size) * 2, size).fade(0, 5), at.add(0, .7 - .7 * Math.sqrt(size) * 2, 0), yaw);
        }
        eyes.later(REAPS, () -> eyes.cone(GLEAM.size(.2f).lifetime(26, 10), chest(who), ahead(yaw, 1), 170, 70, .4, 1.6));
        DarknessSounds.play(eyes, chest(who), "reap", 5f, 1f);
    }

    /** On somebody it took. */
    public static void reaped(Eyes eyes, LivingEntity target) {
        eyes.at(SHELF.run("reaped", 16).scale(bodySize(target)), target.position(), target.yBodyRot);
        eyes.burst(GLEAM, chest(target), 14, .05, .25);
        eyes.burst(GLOOM, chest(target), 8, .03, .12);
    }

    /** The scythe itself, upright in a hand: 'right' and 'forward' of the body in blocks. */
    public static void scytheHeld(Eyes eyes, LivingEntity who, float right, float forward, int ticks, String tag) {
        eyes.worn(SHELF.living("night_scythe", ticks, 9).tag(tag).scale(bodySize(who)).key(0, pose().right(right).forward(forward)), who, who.getBbHeight() * .6);
    }

    // =========================
    // The Destination of All Things
    // =========================

    /** The darkness that everything ends in: it grows from 'from' to 'to' blocks round a spot within 'ticks'. How large it is: destinationRadius. */
    public static void destination(Eyes eyes, Vec3 middle, double from, double to, int ticks, String tag) {
        ModelFx ball = SHELF.living("destination", ticks + 8, 6).fade(6, 8).tag(tag);
        eyes.at(ball.key(0, pose().scale((float) from / 4 * .3f)).key(8, pose().scale((float) from / 4), Ease.OUT).key(ticks, pose().scale((float) to / 4)), middle, 0);
        DarknessSounds.play(eyes, middle, "destination", 3f, 1f);
    }

    public static double destinationRadius(double from, double to, int ticks, int now) {
        return from + (to - from) * Math.clamp((now - 8.0) / Math.max(1, ticks - 8), 0, 1);
    }

    /** Something vanishes into it: a light, a shot, a ward. */
    public static void destinationEats(Eyes eyes, Vec3 thing, Vec3 middle) {
        eyes.facing(SHELF.run("destination_eats", 10).key(10, pose().forward(2f), Ease.IN), thing, middle.subtract(thing));
    }

    /** It lets go. */
    public static void destinationEnds(Eyes eyes, Vec3 middle, double radius, String tag) {
        eyes.clear(middle, tag);
        eyes.at(SHELF.of("destination").lifetime(9).fade(0, 2).key(0, pose().scale((float) radius / 4)).key(8, pose().scale(.05f), Ease.IN), middle, 0);
        eyes.later(8, () -> eyes.burst(GLEAM.size(.16f), middle, 40, .1, .6));
        DarknessSounds.play(eyes, middle, "destination_ends", 1.6f, 1f);
    }
}
