package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/** Key 6, what nobody can explain: Something Is Wrong, the worms, Go Unseen, Wishes and Miracles. The Curtain and the kingdom behind it are in KingdomFx. Visual only. */
public final class MysteriesFx {

    private MysteriesFx() {}

    // =========================
    // Something Is Wrong
    // =========================

    /** One round of small wrong things takes so long: call 'wrong' again after it, for as long as the place is wrong. */
    public static final int WRONG = 100;

    /** Nothing you could point at, for one round: a smear of gray that is not quite round, lamps nobody put there, steps that come too late. */
    public static void wrong(Eyes eyes, Vec3 at, double radius, String tag) {
        RandomSource random = eyes.level().getRandom();
        eyes.at(widened(SHELF.living("wrong_air", WRONG + 6, 7).fade(8, 8).tag(tag), (float) radius), at.add(0, .04, 0), random.nextInt(360));
        for (int i = 0; i < 3; i++) {
            Vec3 lamp = at.add(ahead(random.nextInt(360), radius * (.3 + .6 * random.nextDouble())));
            int late = i * 27 + random.nextInt(8);
            eyes.at(SHELF.turning("lamp_flickers", 46, 2).delay(late).fade(3, 3).tag(tag), lamp, random.nextInt(360));
            eyes.later(late, () -> FoolSounds.play(eyes, lamp, "lamp_flickers", .7f, 1f));
        }
        for (int i = 0; i < 2; i++) {
            int late = 12 + i * 46;
            float yaw = random.nextInt(360);
            Vec3 from = at.add(ahead(random.nextInt(360), radius * .6 * random.nextDouble()));
            eyes.later(late, () -> steps(eyes, from, yaw));
        }
        FoolSounds.play(eyes, at.add(0, 1, 0), "something_wrong", 1.4f, 1f);
    }

    /** Steps that come a little too late, and nobody makes them: 3 blocks along 'yaw'. */
    public static void steps(Eyes eyes, Vec3 from, float yaw) {
        eyes.at(SHELF.run("wrong_steps", 42).fade(1, 8), from.add(0, .02, 0), yaw);
        for (int i = 0; i < 6; i++) {
            Vec3 there = from.add(ahead(yaw, .5 * i));
            eyes.later(i * 7 + (i % 2) * 2, () -> FoolSounds.play(eyes, there, "wrong_step", .55f, 1f));
        }
    }

    /** A lamp of the place itself goes dim: a dark ball over it. */
    public static void lampWrong(Eyes eyes, Vec3 lamp, int ticks, String tag) {
        eyes.at(SHELF.living("light_wrong", ticks, 3).fade(4, 6).tag(tag), lamp, 0);
        FoolSounds.play(eyes, lamp, "lamp_flickers", .6f, .9f);
    }

    /** A door that was shut is open: call it when you open it. 'yaw' is the way its light falls. */
    public static void doorOpen(Eyes eyes, Vec3 door, float yaw) {
        eyes.at(SHELF.run("wrong_door", 40).fade(1, 10), door, yaw);
        FoolSounds.play(eyes, door.add(0, 1, 0), "door_by_itself", .9f, 1f);
    }

    /** A picture on the wall whose eyes follow. 'out' is the way the wall faces. */
    public static void pictureLooks(Eyes eyes, Vec3 at, Vec3 out, int ticks, String tag) {
        eyes.facing(SHELF.living("picture_looks", ticks, 9).fade(5, 5).tag(tag), at, out);
    }

    /** From Sequence 1 on the house is haunted, at 0 the whole village looks back: an eye opens between the stones, for 'ticks'. */
    public static void wallLooks(Eyes eyes, Vec3 at, Vec3 out, int ticks, String tag) {
        eyes.facing(SHELF.comes("haunted_eye", 18, ticks - 8).tag(tag).fade(1, 0), at, out);
        eyes.facing(SHELF.back("haunted_eye", 9).delay(ticks - 9).tag(tag), at, out);
        FoolSounds.play(eyes, at, "eye_opens", .7f, .6f);
    }

    // =========================
    // Let Them Out
    // =========================

    /** They have reached the end of the way at this tick. */
    public static final int WORMS_THERE = 12;

    /** Worms stream out of your sleeve, 'blocks' along your look: 8 at Sequence 4. */
    public static void outOfTheSleeve(Eyes eyes, LivingEntity who, Vec3 way, double blocks) {
        Vec3 hand = hand(who, eyes);
        eyes.facing(SHELF.of("worms_sleeve").lifetime(30).scale(1.6f, 1.6f, (float) blocks).fade(0, 8).key(0, pose().frame(0)).key(WORMS_THERE, pose().frame(7)).key(18, pose().frame(9)).key(24, pose().frame(6)).key(30, pose().frame(9)), hand, way);
        FoolSounds.play(eyes, hand, "worms", 1.2f, 1f);
    }

    /** From Sequence 3 on to all sides, 12 blocks. They cover the ground for a moment. */
    public static void allSides(Eyes eyes, LivingEntity who, double radius) {
        Vec3 at = who.position().add(0, .04, 0);
        eyes.at(widened(SHELF.run("worms_ring", WORMS_THERE + 6).fade(1, 5), (float) radius / 3.8f), at, who.yBodyRot);
        for (int i = 0; i < 12; i++) {
            float side = i * 137.5f;
            eyes.at(SHELF.living("worms_ground", 40, 3).scale(1.4f).delay(3 + i % 5 * 2).fade(4, 12), at.add(ahead(side, radius * (.2 + .7 * Math.sqrt((i + .5) / 12)))), side);
        }
        FoolSounds.play(eyes, chest(who), "worms", 1.8f, .9f);
    }

    /** They crawl over somebody and bite, for 'ticks'. */
    public static void bites(Eyes eyes, LivingEntity target, int ticks, String tag) {
        eyes.worn(SHELF.living("worm_bites", ticks, 3).scale(bodySize(target)).fade(3, 6).tag(tag), target, 0);
        eyes.burst(BLOOD, chest(target), 6, .03, .12);
        FoolSounds.play(eyes, chest(target), "worm_bites", 1f, 1f);
    }

    /** It holds them from this tick on. */
    public static final int TENTACLE_HOLDS = 9;

    /** From Sequence 2 on tentacles that nobody sees hold everybody they touch. For 'they' who may see it: Eyes.only(you), or whoever is past seeing. */
    public static void tentacleGrabs(Eyes they, LivingEntity target, int ticks, String tag) {
        they.worn(SHELF.comes("tentacle_grabs", TENTACLE_HOLDS + 2, ticks).scale(wideSize(target)).fade(1, 6).tag(tag), target, 0);
        FoolSounds.play(they, chest(target), "tentacles", 1.1f, 1f);
    }

    /** One that grows out of you and feels about, 'blocks' long. */
    public static void tentacle(Eyes they, LivingEntity who, float side, double blocks, int ticks, String tag) {
        they.on(SHELF.living("tentacle_out", ticks, 4).scale(1.8f, 1.8f, (float) blocks).fade(5, 5).tag(tag), who, new Vec3(0, who.getBbHeight() * .5, 0), side);
    }

    /** You stand there at this tick: move then. */
    public static final int YOU_STAND_UP = 12;

    /** At Sequence 0 you stand up in one of the places they reached: worms run together to a heap that falls away from you. */
    public static void youStandUp(Eyes eyes, LivingEntity who, Vec3 at) {
        FormsFx.fallsApart(eyes, who);
        eyes.at(SHELF.run("worms_stand_up", 22).scale(bodySize(who)).fade(1, 3), at, who.yBodyRot);
        FoolSounds.play(eyes, at, "you_stand_up", 1.2f, 1f);
    }

    // =========================
    // Go Unseen
    // =========================

    /** Nobody pays attention to you: the looks bend round you. The others see a closed eye turn away over their own, once. */
    public static void goesUnseen(Eyes eyes, LivingEntity who, Collection<? extends LivingEntity> watching, int ticks, String tag) {
        eyes.worn(SHELF.living("go_unseen", Math.min(ticks, 30), 2).scale(bodySize(who)).fade(3, 12), who, 0);
        for (LivingEntity one : watching) eyes.over(SHELF.run("unseen_shut", 20).fade(2, 5), one, .35, null);
        FoolSounds.play(eyes, chest(who), "unseen", .8f, 1f);
        if (who instanceof ServerPlayer you) {
            Eyes.only(you).worn(SHELF.living("go_unseen", ticks, 4).scale(bodySize(who)).fade(10, 8).tag(tag), who, 0);
            FoolHud.sign(you, FoolHud.Sign.UNSEEN, ticks);
        }
    }

    /** Your first blow ends it. */
    public static void seenAgain(Eyes eyes, LivingEntity who, String tag) {
        eyes.clear(who, tag);
        eyes.over(SHELF.back("eye_shuts", 12).scale(1.4f), who, .4, null);
        FoolSounds.play(eyes, chest(who), "seen_again", .8f, 1f);
        if (who instanceof ServerPlayer you) FoolHud.noSign(you, FoolHud.Sign.UNSEEN);
    }

    // =========================
    // Wishes of others
    // =========================

    /** Only you: a small star floats over somebody who wishes for something. */
    public static void wishSeen(ServerPlayer you, LivingEntity one, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        only.over(SHELF.living("wish_star", ticks, 5).fade(6, 6).tag(tag), one, .45, null);
        FoolSounds.play(only, top(one), "wish_seen", .6f, 1f);
    }

    /** It has come true: the star opens like a flower, and gold dust falls over them. */
    public static void wishGranted(Eyes eyes, LivingEntity one) {
        eyes.worn(SHELF.run("wish_granted", 26).scale(bodySize(one)).fade(0, 6), one, 0);
        eyes.later(8, () -> eyes.about(GILT, top(one).add(0, .3, 0), 1.2, .8, 20));
        FoolSounds.play(eyes, top(one), "wish_granted", 1f, 1f);
    }

    /** The Wishes you have earned circle round your hand; 'holds' is 9, 18 or 36, one ring for nine. */
    public static void wishesHeld(Eyes eyes, LivingEntity who, int earned, int holds, int ticks, String tag) {
        for (int ring = 0; ring * 9 < holds; ring++) {
            eyes.held(SHELF.still("wishes_held", Math.clamp(earned - ring * 9L, 0, 9), ticks).scale(.55f + .2f * ring).spin(ring % 2 == 0 ? 3 : -2.2f).fade(4, 5).tag(tag).key(0, pose().forward(.65f).right(.4f)), who, who.getBbHeight() * .6);
        }
    }

    // =========================
    // Your own Wishes
    // =========================

    /** What you can wish for, with its price in Wishes. The id is the last part of the icon wish_&lt;id&gt;. */
    public enum Wish {
        THERE("there", "I were there.", 1), WELL("well", "I were well.", 1), UNSAID("unsaid", "It had not been said.", 2), UNBROKEN("unbroken", "It had never been broken.", 2),
        NOT_ALONE("not_alone", "We were not alone.", 3), SMALLER("smaller", "This place were smaller.", 3), NO_GODS("no_gods", "There were no gods here.", 4), MORE("more", "I were more than I am.", 5),
        CITY("city", "There were a city here.", 9);

        public final String id, words;
        public final int price;

        Wish(String id, String words, int price) {
            this.id = id;
            this.words = words;
            this.price = price;
        }
    }

    /** It is said at this tick, and then it is so. */
    public static final int SAID = 16;

    /** You shut your eyes, and all of your stars fall into one before your breast; everything gets quiet. At SAID do what you wished for. */
    public static void wishes(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("wish", 25).scale(bodySize(who)).fade(1, 5), who, 0);
        eyes.later(SAID, () -> {
            eyes.at(SHELF.run("white_flash", 10), chest(who), 0);
            eyes.burst(GILT, chest(who), 30, .05, .3);
        });
        FoolSounds.play(eyes, chest(who), "wish_made", 1.4f, 1f);
    }

    /** One in three of the bigger ones comes out a little differently: the star turns over, and one of its points is black. */
    public static void twists(Eyes eyes, Vec3 at) {
        eyes.at(SHELF.run("wish_twists", 26).scale(1.6f).fade(1, 6), at, 0);
        eyes.about(GLOOM, at, 1, 1, 5);
        FoolSounds.play(eyes, at, "wish_twists", 1.2f, 1f);
    }

    /** I were there: you, and whoever holds your hand, come out of a light. Call it where you arrive. */
    public static void isThere(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("friends_come", 18).scale(bodySize(who)), who, 0);
        eyes.burst(GILT, chest(who), 14, .04, .16);
        FoolSounds.play(eyes, chest(who), "friends_come", 1f, 1.1f);
    }

    /** I were well: light washes down the body, and everything bad falls off as black scales. */
    public static void well(Eyes eyes, LivingEntity who) {
        eyes.worn(SHELF.run("well_again", 24).scale(bodySize(who)), who, 0);
        eyes.about(GLEAM, chest(who), .9, 1.8, 16);
        FoolSounds.play(eyes, chest(who), "well_again", 1.1f, 1f);
    }

    /** It had not been said: letter after letter runs back into the mouth of this enemy. */
    public static void unsaid(Eyes eyes, LivingEntity enemy, LivingEntity viewer) {
        eyes.over(SHELF.run("unsaid", 28).fade(1, 4), enemy, .6, viewer);
        FoolSounds.play(eyes, top(enemy), "unsaid", 1.1f, 1f);
    }

    /** It had never been broken: one block stands again. Call it for some of them, its sound once with mendedSound. */
    public static void mended(Eyes eyes, BlockPos block) {
        eyes.at(SHELF.run("mended", 18), Vec3.atBottomCenterOf(block), 0);
    }

    public static void mendedSound(Eyes eyes, Vec3 middle) {
        FoolSounds.play(eyes, middle, "mended", 1.8f, 1f);
    }

    /** We were not alone: they are there at this tick. */
    public static final int FRIENDS_THERE = 8;

    /** A point of light comes down, and a friend steps out of it. */
    public static void friendComes(Eyes eyes, LivingEntity friend) {
        isThere(eyes, friend);
    }

    /** It is a quarter as big at this tick. */
    public static final int SMALLER = 14;

    /** This place were smaller: a frame of thin light round something big draws itself together. */
    public static void smaller(Eyes eyes, LivingEntity big) {
        eyes.at(SHELF.run("smaller", 24).scale(wideSize(big) * .6f, big.getBbHeight() / 4, wideSize(big) * .6f).fade(1, 5), big.position(), big.yBodyRot);
        FoolSounds.play(eyes, chest(big), "smaller", 1.4f, 1f);
    }

    /** There were no gods here: an empty throne, crossed out, over everybody whose powers do not work now. */
    public static void noGods(Eyes eyes, LivingEntity one, int ticks, String tag) {
        eyes.over(SHELF.living("no_gods", ticks, 6).fade(6, 10).tag(tag), one, .5, null);
    }

    /** Its sound and its edge, once for the place. */
    public static void noGodsHere(Eyes eyes, Vec3 at, double radius, int ticks, String tag) {
        eyes.at(widened(SHELF.still("ring_reach", 0, ticks).fade(10, 16).tag(tag), (float) radius), at.add(0, .04, 0), 0);
        FoolSounds.play(eyes, at.add(0, 2, 0), "no_gods", 2.4f, 1f);
    }

    /** I were more than I am: a second, taller you of pale light stands round you. */
    public static void more(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.worn(SHELF.living("more_than_i_am", ticks, 5).scale(bodySize(who)).fade(10, 14).tag(tag), who, 0);
        eyes.ring(GLEAM, who.position().add(0, .2, 0), .8, 30, .16);
        FoolSounds.play(eyes, chest(who), "more", 1.4f, 1f);
    }

    /** The house stands at this tick: put its blocks there then. */
    public static final int CITY_STANDS = 50;

    /** There were a city here: a house pushes up out of the ground, plaster falls off it, its windows light one after the other. */
    public static void houseRises(Eyes eyes, Vec3 at, float yaw, float size) {
        eyes.at(SHELF.comes("city_rises", CITY_STANDS, CITY_STANDS + 16).scale(size).fade(1, 8), at, yaw);
        eyes.about(DUST_CLOUD, at.add(0, .4, 0), 3 * size, .8, 14);
        FoolSounds.play(eyes, at, "city_rises", 2f, 1f);
    }

    // =========================
    // Struck by a Miracle
    // =========================

    /** The most senseless thing of all. The id is the last part of the icon miracle_&lt;id&gt;, 'strikes' the tick at which it hits, counted from struck(...). */
    public enum Miracle {
        /** Drives 24 blocks through, whether there are rails or not. */
        TRAIN("train", "A train", 36),
        /** Falls and pins them for 2 seconds. */
        ANCHOR("anchor", "A ship's anchor", 28),
        /** Washes everybody 12 blocks away. */
        WAVE("wave", "A wave of the sea", 26),
        /** Twice as wide as the others. */
        WHALE("whale", "A whale", 34),
        /** From a clear sky; jumps on to three more: jumps(...). */
        LIGHTNING("bolt", "Lightning", 16),
        /** Comes down over them and rings for 2 seconds. */
        BELL("bell", "The bell of a church", 28),
        /** It closes the eyes of whoever hears it. */
        PIANO("piano", "A grand piano", 28),
        /** What they hold flies into seven pieces. */
        WEAPON("weapon", "Their own weapon", 16);

        public final String id, title;
        public final int strikes;

        Miracle(String id, String title, int strikes) {
            this.id = id;
            this.title = title;
            this.strikes = strikes;
        }

        public static Miracle any(RandomSource random) {
            return values()[random.nextInt(values().length)];
        }
    }

    /** One moment of white with no source, then it happens to them. 'yaw' is where the train and the wave are going. Hit them at miracle.strikes. */
    public static void struck(Eyes eyes, LivingEntity target, Miracle miracle, float yaw) {
        Vec3 at = target.position();
        eyes.at(SHELF.comes("miracle_here", 9, miracle.strikes + 4).fade(1, 6), at.add(0, .03, 0), yaw);
        eyes.later(8, () -> eyes.at(SHELF.run("white_flash", 8), chest(target), 0));
        if (target instanceof ServerPlayer victim) eyes.later(8, () -> FoolHud.veil(victim, FoolHud.Veil.FLASH, 8));
        FoolSounds.play(eyes, chest(target), "miracle", 1.6f, 1f);
        int late = miracle.strikes;
        switch (miracle) {
            case TRAIN -> {
                double begins = -13, ends = 15;
                Vec3 from = at.add(ahead(yaw, begins));
                int drives = 26, starts = late - 12;                                                             // its nose is at the target half way
                for (int i = 0; i < 10; i++) eyes.at(SHELF.comes("rails", 7, starts + drives - 4).delay(starts - 12 + i).fade(0, 8), from.add(ahead(yaw, i * 3 - 1)), yaw);
                eyes.at(SHELF.turning("train", drives, 1).delay(starts).fade(4, 5).key(drives, pose().forward((float) (ends - begins))), from, yaw);
                eyes.later(starts, () -> FoolSounds.play(eyes, at.add(0, 2, 0), "train", 3.4f, 1f));
                for (int t = 0; t < drives; t += 4) {
                    Vec3 funnel = from.add(ahead(yaw, (ends - begins) * t / drives + 2)).add(0, 4.4, 0);
                    eyes.later(starts + t, () -> eyes.about(GLOOM.size(.6f).endSize(1.6f), funnel, 1, .5, 5));
                }
            }
            case ANCHOR -> {
                falls(eyes, "anchor", at, yaw, late, 18, 40);
                eyes.later(late, () -> {
                    eyes.at(SHELF.run("anchor_lands", 20), at, yaw);
                    eyes.burst(ROCK, at.add(0, .5, 0), 24, .12, .4);
                    FoolSounds.play(eyes, at, "anchor", 2.6f, 1f);
                });
            }
            case WAVE -> {
                Vec3 from = at.add(ahead(yaw, -9));
                int rolls = 34, starts = late - 14;
                eyes.at(SHELF.turning("wave", rolls, 2).delay(starts).fade(5, 8).key(0, pose().up(-2.4f)).key(6, pose().up(0f)).key(rolls, pose().forward(21).up(-1.6f)), from, yaw);
                eyes.later(starts, () -> FoolSounds.play(eyes, at.add(0, 1, 0), "wave", 2.8f, 1f));
                eyes.later(late, () -> eyes.burst(DROP.size(.18f), chest(target), 40, .12, .45));
            }
            case WHALE -> {
                eyes.at(SHELF.living("whale", late + 26, 3).fade(8, 14).key(0, pose().up(26f)).key(late, pose().up(0f), Ease.IN).key(late + 4, pose().up(.5f), Ease.OUT).key(late + 9, pose().up(0f), Ease.IN), at, yaw);
                eyes.later(late, () -> {
                    eyes.at(SHELF.run("anchor_lands", 22).scale(2, 1.4f, 2), at, yaw);
                    eyes.ring(DUST_CLOUD, at.add(0, .5, 0), 4, 40, .3);
                    FoolSounds.play(eyes, at.add(0, 1, 0), "whale", 3f, 1f);
                });
            }
            case LIGHTNING -> eyes.later(late, () -> {
                eyes.at(SHELF.still("lightning", eyes.level().getRandom().nextInt(4), 7).fade(0, 4), at, yaw);
                eyes.at(SHELF.still("lightning", eyes.level().getRandom().nextInt(4), 5).delay(3).fade(0, 3).scale(1.1f), at, yaw + 120);
                eyes.burst(SPARK, chest(target), 26, .15, .5);
                FoolSounds.play(eyes, at.add(0, 2, 0), "clear_lightning", 3.4f, 1f);
            });
            case BELL -> {
                falls(eyes, "church_bell", at, yaw, late, 16, 40);
                eyes.later(late, () -> {
                    eyes.ring(DUST_CLOUD, at.add(0, .3, 0), 2, 30, .2);
                    FoolSounds.play(eyes, at.add(0, 1.5, 0), "church_bell", 3f, 1f);
                });
            }
            case PIANO -> {
                falls(eyes, "piano", at, yaw, late, 16, 1);
                eyes.later(late, () -> {
                    eyes.at(SHELF.run("piano_bursts", 30).fade(0, 8), at, yaw);
                    eyes.burst(NOTE.size(.2f), at.add(0, 1.5, 0), 24, .08, .3);
                    eyes.burst(SPLINTER, at.add(0, 1, 0), 20, .1, .4);
                    FoolSounds.play(eyes, at.add(0, 1, 0), "piano", 3f, 1f);
                });
            }
            case WEAPON -> eyes.later(late, () -> {
                Vec3 hand = hand(target, eyes);
                eyes.at(SHELF.run("weapon_bursts", 18).scale(1.2f), hand, target.yBodyRot);
                eyes.burst(SPARK, hand, 20, .1, .4);
                eyes.burst(GLASS, hand, 7, .15, .4);
                FoolSounds.play(eyes, hand, "weapon_bursts", 1.8f, 1f);
            });
        }
    }

    /** Something heavy comes out of a clear sky from 'high' blocks and is down at 'late'; it lies there for 'lies' ticks more. */
    private static void falls(Eyes eyes, String model, Vec3 at, float yaw, int late, float high, int lies) {
        int fall = 13;
        eyes.at((SHELF.entry(model).frames() > 1 ? SHELF.living(model, fall + lies, 1.5f) : SHELF.still(model, 0, fall + lies)).delay(late - fall).fade(2, Math.min(8, lies)).key(0, pose().up(high)).key(fall, pose().up(0f), Ease.IN), at, yaw);
    }

    /** The lightning goes on to the next one. */
    public static void jumps(Eyes eyes, LivingEntity from, LivingEntity to) {
        eyes.between(SHELF.living("lightning_jumps", 8, 1).scale(2, 2, 1).fade(0, 4), chest(from), chest(to));
        eyes.burst(SPARK, chest(to), 14, .1, .35);
        FoolSounds.play(eyes, chest(to), "clear_lightning", 1.2f, 1.4f);
    }
}
