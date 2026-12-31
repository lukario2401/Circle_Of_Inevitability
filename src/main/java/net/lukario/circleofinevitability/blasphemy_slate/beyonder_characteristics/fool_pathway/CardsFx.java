package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolLook.*;
import static net.lukario.circleofinevitability.particles.fx.FxPlaces.*;

/**
 * Key 1, Throw a Card: the invisible deck, a card in flight and all it learns, and the 22 Major Arcana that come true. Visual only: nobody is hurt.
 */
public final class CardsFx {

    private CardsFx() {}

    /** Where a card shows itself when it comes true. */
    private enum Place {
        /** At the feet of the target, turned like them. */
        ON_TARGET,
        /** Over the head of the target. */
        OVER_TARGET,
        /** The same, on whoever threw it. */
        ON_YOU,
        /** In the thrower's hand. */
        IN_HAND,
        /** Stretched between the target and somebody else. */
        BETWEEN
    }

    /**
     * The Major Arcana in their old order. The id is the last part of all names that belong to a card: the icon and the sound card_&lt;id&gt;, the models card_&lt;id&gt; (upright),
     * flies_&lt;id&gt; and true_&lt;id&gt;. 'from' is the Sequence at which it comes into the deck.
     */
    public enum Card {
        THE_FOOL(0, 40, Place.OVER_TARGET), THE_MAGICIAN(9, 24, Place.IN_HAND), THE_HIGH_PRIESTESS(6, 34, Place.ON_TARGET), THE_EMPRESS(3, 40, Place.ON_TARGET), THE_EMPEROR(2, 34, Place.ON_TARGET),
        THE_HIEROPHANT(1, 30, Place.ON_TARGET), THE_LOVERS(6, 20, Place.BETWEEN), THE_CHARIOT(8, 80, Place.ON_YOU), STRENGTH(8, 16, Place.ON_TARGET), THE_HERMIT(7, 30, Place.ON_YOU),
        WHEEL_OF_FORTUNE(5, 40, Place.OVER_TARGET), JUSTICE(3, 28, Place.ON_TARGET), THE_HANGED_MAN(5, 30, Place.ON_TARGET), DEATH(2, 26, Place.ON_TARGET), TEMPERANCE(7, 30, Place.ON_YOU),
        THE_DEVIL(4, 80, Place.ON_TARGET), THE_TOWER(4, 40, Place.ON_TARGET), THE_STAR(9, 160, Place.OVER_TARGET), THE_MOON(9, 30, Place.OVER_TARGET), THE_SUN(9, 80, Place.ON_TARGET),
        JUDGEMENT(1, 34, Place.ON_TARGET), THE_WORLD(0, 34, Place.ON_YOU);

        public final String id, title;
        public final int from;
        /** How long it is seen when it comes true. */
        public final int ticks;
        final Place place;

        Card(int from, int ticks, Place place) {
            this.id = name().toLowerCase(java.util.Locale.ROOT);
            this.title = Arrays.stream(id.split("_")).map(word -> word.equals("of") ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1)).collect(java.util.stream.Collectors.joining(" "));
            this.from = from;
            this.ticks = ticks;
            this.place = place;
        }

        /** Its picture for lists and the screen, 32 x 32. */
        public String icon() {
            return "ability_menus/fool_pathway/card_" + id;
        }

        /** All that are in the deck at a Sequence: 4 at 9, two more with each, 22 at 0. */
        public static List<Card> deck(int sequence) {
            return Arrays.stream(values()).filter(card -> card.from >= sequence).toList();
        }
    }

    // =========================
    // The deck
    // =========================

    /** Only you: from Sequence 7 on the next two cards, side by side before you; from 2 on any two you may name. */
    public static void choice(ServerPlayer you, Card first, Card second, int ticks, String tag) {
        Eyes only = Eyes.only(you);
        ModelFx.Pose before = pose().forward(1.5f).up(-.15f).yaw(180);
        only.held(SHELF.living("two_cards", ticks, 6).tag(tag).key(0, before.forward(1.56f)), you, you.getEyeHeight());
        only.held(SHELF.living("card_" + first.id, ticks, 7).tag(tag).scale(.8f).key(0, before.right(-.4f)), you, you.getEyeHeight());
        only.held(SHELF.living("card_" + second.id, ticks, 7).tag(tag).scale(.8f).key(0, before.right(.4f)), you, you.getEyeHeight());
        FoolSounds.playFor(only, "next_card", .7f, 1f);
    }

    /** A card is held up in a hand or stands over somebody, its picture to the front. */
    public static void shows(Eyes eyes, Card card, Vec3 at, float yaw, float size, int ticks, String tag) {
        eyes.at(SHELF.living("card_" + card.id, ticks, 7).tag(tag).scale(size), at, yaw);
    }

    /** You throw a card at the ground: it goes under the deck and does nothing. */
    public static void under(Eyes eyes, LivingEntity who) {
        eyes.at(SHELF.run("deck_under", 14), beside(who, who.yBodyRot, 1, 0), who.yBodyRot + 180);
        FoolSounds.play(eyes, who.position(), "card_under", .8f, 1f);
    }

    /** The deck was empty and is full again at this tick. */
    public static final int SHUFFLED = 24;

    /** All cards come back out of the air and fall into each other in your hands. */
    public static void shuffles(Eyes eyes, LivingEntity who) {
        eyes.held(SHELF.run("deck_shuffles", SHUFFLED + 6).scale(.55f).key(0, pose().forward(.7f)), who, who.getBbHeight() * .6);
        FoolSounds.play(eyes, chest(who), "deck_empty", .7f, 1f);
        eyes.later(6, () -> FoolSounds.play(eyes, chest(who), "deck_shuffled", .8f, 1f));
    }

    /** The whole deck, spread like a fan in a hand: for a list that is open, a pose, a stage. */
    public static void fan(Eyes eyes, LivingEntity who, int ticks, String tag) {
        eyes.held(SHELF.opens("deck_fan", 8, ticks).tag(tag).scale(.6f).key(0, pose().forward(.7f).yaw(180)), who, who.getBbHeight() * .62);
        FoolSounds.play(eyes, chest(who), "next_card", .8f, .9f);
    }

    /** The pile itself, on a table or on the ground. */
    public static void deck(Eyes eyes, Vec3 at, float yaw, int ticks, String tag) {
        eyes.at(SHELF.still("deck", 0, ticks).scale(.6f).tag(tag), at, yaw);
    }

    // =========================
    // A card flies
    // =========================

    /** Blocks a tick. */
    public static final double SPEED = 1.8;

    public static int ticks(double blocks) {
        return Math.max(2, (int) Math.ceil(blocks / SPEED));
    }

    /** It leaves your hand and flies 'blocks' far along 'way', as good as silent. It is so far after ticks(...). */
    public static void flies(Eyes eyes, Card card, Vec3 from, Vec3 way, double blocks) {
        fly(eyes, card, from, way, blocks, 0);
        FoolSounds.play(eyes, from, "card", .6f, 1f);
    }

    private static void fly(Eyes eyes, Card card, Vec3 from, Vec3 way, double blocks, int delay) {
        int ticks = ticks(blocks);
        eyes.facing(SHELF.turning("flies_" + card.id, ticks + 1, 1).delay(delay).fade(0, 1).key(ticks, pose().forward((float) blocks)), from, way);
        eyes.facing(SHELF.living("card_trail", ticks + 4, 3).delay(delay + 1).scale(1, 1, 1.6f).fade(1, 4).key(ticks, pose().forward((float) Math.max(0, blocks - 1.6))), from, way);
    }

    /** From Sequence 8 on it bends, toward whoever you look at or round a shield: from one spot of 'path' to the next. It is at spot i after the ticks(...) of all stretches before it. */
    public static void bends(Eyes eyes, Card card, List<Vec3> path) {
        int delay = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 way = path.get(i).subtract(path.get(i - 1));
            if (way.lengthSqr() < 1e-4) continue;
            fly(eyes, card, path.get(i - 1), way, way.length(), delay);
            delay += ticks(way.length());
        }
        if (!path.isEmpty()) FoolSounds.play(eyes, path.getFirst(), "card", .6f, .95f);
    }

    /** It is already sure of its target: it moves along when they run, and is there after 'ticks'. */
    public static void homes(Eyes eyes, Card card, Vec3 from, LivingEntity target, int ticks) {
        eyes.homing(SHELF.turning("flies_" + card.id, ticks + 1, 1).fade(0, 1), from, target, target.getBbHeight() * .6, ticks);
        FoolSounds.play(eyes, from, "card", .6f, 1.05f);
    }

    /** From Sequence 5 on it hangs on a thread and comes back into your hand, through everybody in the way: there after ticks(...). */
    public static void back(Eyes eyes, Card card, Vec3 from, LivingEntity to) {
        Vec3 hand = hand(to, eyes), way = hand.subtract(from);
        fly(eyes, card, from, way, way.length(), 0);
        eyes.between(SHELF.living("card_thread", ticks(way.length()) + 2, 3).fade(1, 3), from, hand);
        FoolSounds.play(eyes, from, "card", .5f, .85f);
        eyes.later(ticks(way.length()), () -> FoolSounds.play(eyes, chest(to), "next_card", .6f, 1.1f));
    }

    /** From Sequence 1 on it leaves your hand and is in its target: nothing flies. */
    public static void arrives(Eyes eyes, Card card, LivingEntity who, LivingEntity target) {
        eyes.burst(SCRAP, hand(who, eyes), 3, .02, .08);
        hits(eyes, card, target, who.getEyePosition());
        FoolSounds.play(eyes, hand(who, eyes), "card", .5f, 1.3f);
    }

    // =========================
    // It cuts, and comes true
    // =========================

    /** It stands in the target and its picture bursts out of the frame. 'from' is where it came from. Then comesTrue(...). */
    public static void hits(Eyes eyes, Card card, LivingEntity target, Vec3 from) {
        float back = yaw(target.position(), from);
        eyes.on(SHELF.run("card_hits", 12).scale(Math.min(2, bodySize(target))).key(0, pose().forward(target.getBbWidth() * .5f)), target, new Vec3(0, target.getBbHeight() * .6, 0), back);
        eyes.on(SHELF.still("card_" + card.id, 0, 9).scale(.55f).fade(0, 3).key(0, pose().forward(target.getBbWidth() * .5f + .15f).roll(18)), target, new Vec3(0, target.getBbHeight() * .6, 0), back);
        eyes.burst(SCRAP, chest(target), 5, .04, .15);
        FoolSounds.play(eyes, chest(target), "card_hits", .9f, 1f);
    }

    /** Lightning strikes so long after The Tower came true. */
    public static final int TOWER_STRIKES = 20;
    /** The other cards act at this tick. */
    public static final int COMES_TRUE = 6;

    /**
     * The card does what it shows. 'you' threw it, 'other' is the second one it concerns: whoever stands nearest for The Lovers, otherwise null.
     * 'turn' matters for the Wheel of Fortune alone: how many twelfths it has gone when it stops, 0 nothing, 11 three times as much.
     */
    public static void comesTrue(Eyes eyes, Card card, LivingEntity you, LivingEntity target, LivingEntity other, int turn) {
        LivingEntity on = card.place == Place.ON_YOU || card.place == Place.IN_HAND ? you : target;
        eyes.over(SHELF.run("comes_true", 18), on, .5, null);
        ModelFx fx = model(card, turn).scale(card.place == Place.ON_YOU && card != Card.THE_WORLD || card.place == Place.ON_TARGET ? bodySize(on) : 1);
        float away = you == target ? target.yBodyRot : Eyes.facingYaw(target, you) + 180;
        switch (card.place) {
            case OVER_TARGET -> eyes.over(fx, target, 1.2, you == target ? null : you);
            case ON_YOU -> eyes.worn(fx, you, 0);
            case IN_HAND -> eyes.held(fx.key(0, pose().forward(.9f).right(.3f)), you, you.getBbHeight() * .7);
            case BETWEEN -> {
                if (other != null) eyes.between(fx, chest(target), chest(other));
            }
            case ON_TARGET -> {
                if (card == Card.STRENGTH || card == Card.DEATH) eyes.on(fx, target, new Vec3(0, card == Card.STRENGTH ? target.getBbHeight() * .5 : 0, 0), away);
                else eyes.worn(fx, target, 0);
            }
        }
        eyes.about(GILT, chest(on), 1.1, 1.4, 8);
        FoolSounds.play(eyes, chest(on), "card_true", .5f, 1f);
        FoolSounds.play(eyes, chest(on), "card_" + card.id, 1f, 1f);
        if (card == Card.THE_TOWER) eyes.later(TOWER_STRIKES, () -> eyes.burst(ROCK, target.position().add(0, .4, 0), 16, .08, .3));
    }

    private static ModelFx model(Card card, int turn) {
        String model = "true_" + card.id;
        return switch (card) {
            case WHEEL_OF_FORTUNE -> SHELF.of(model).lifetime(card.ticks).fade(2, 8).during(0, 5, pose().frame(11)).during(5, 5, pose().frame(0)).during(5, 13, pose().frame(11)).during(13, 13, pose().frame(0))
                    .during(13, 24, pose().frame(Math.clamp(turn, 0, 11)), ModelFx.Ease.OUT);
            case THE_EMPRESS -> SHELF.comes(model, 12, card.ticks);
            case THE_CHARIOT, TEMPERANCE -> SHELF.turning(model, card.ticks, 2).fade(3, 8);
            case THE_STAR, THE_SUN, THE_DEVIL, THE_HANGED_MAN, THE_LOVERS -> SHELF.living(model, card.ticks, 4);
            default -> SHELF.run(model, card.ticks);
        };
    }

    /** From Sequence 3 on the card before it comes true once more, half as strong: a pale echo of it, a little later. */
    public static void remembers(Eyes eyes, Card before, LivingEntity you, LivingEntity target, LivingEntity other) {
        eyes.later(8, () -> {
            eyes.over(SHELF.living("card_" + before.id, 16, 4).scale(.7f).seeThrough().color(0x90FFFFFF), target, 1.6, you);
            comesTrue(eyes, before, you, target, other, 5);
        });
    }

    /** From Sequence 6 on whoever it hits believes that somebody else has thrown it: a yellow line runs from them to that one. */
    public static void somebodyElseDidIt(Eyes eyes, LivingEntity target, LivingEntity blamed) {
        eyes.between(SHELF.run("card_trail", 14), chest(blamed), chest(target));
        eyes.burst(GILT, top(blamed), 6, .02, .08);
    }

    /** At Sequence 0 it comes true for everybody within 'radius' blocks of the target. */
    public static void forEverybody(Eyes eyes, Vec3 at, double radius) {
        eyes.at(widened(SHELF.run("true_the_world", 20), (float) radius / 3), at.add(0, .1, 0), 0);
    }
}
