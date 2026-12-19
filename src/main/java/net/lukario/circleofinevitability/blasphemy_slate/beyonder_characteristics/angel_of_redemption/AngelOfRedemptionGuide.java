package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Angel Of Redemption's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. A new entry with no line there still gets a card.
 */
public final class AngelOfRedemptionGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private AngelOfRedemptionGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Dance", 1, AngelOfRedemption.DANCER, AngelOfRedemption.DANCE, "Ritual dances: borrow a spirit's power, appease the Circle, ward yourself.");
        key(cards, "Ritual Spells", 2, AngelOfRedemption.ALMS_MONK, AngelOfRedemption.RITUALS, "Prayers with tulips and resin: luck, prophecy, gifts, hides, stand-ins, exorcism.");
        cards.add(new Card("Abilities", "Contract Book", AngelOfRedemptionFx.icon("contract"), "Cast the Contract you readied.",
                "Sneak + key opens the book: sign the spirit possessing you, annul a Contract, or ready one. The key alone casts it. You hold "
                        + AngelOfRedemptionContracts.HELD_CONTRACTEE + " Contracts at Sequence 7, more as you advance.",
                AngelOfRedemption.CONTRACTEE, Card.VARIABLE_COST, 0, PRESS, 3, 0));
        key(cards, "Endurance", 4, AngelOfRedemption.ASCETIC, AngelOfRedemption.ENDURANCE, "Endure, store it as Pent-up, erupt; the Mythical Creature Form from Sequence 4.");
        key(cards, "River of Fate", 5, AngelOfRedemption.FATE_APPROPRIATOR, AngelOfRedemption.FATE, "Read a River of Fate, take and trade Fate Fragments, bend fates.");
        key(cards, "The Circle", 6, AngelOfRedemption.CIRCLE_INHABITANT, AngelOfRedemption.CIRCLE, "Loop yourself, a creature or a place until its Destined Fate arrives.");
        key(cards, "Past, Present, Future", 7, AngelOfRedemption.SUFFERER, AngelOfRedemption.TRINITY, "The trinity: give back sufferings, walk the past, fix the future, close the Cycle.");
        wheel(cards, "Dance", 1, AngelOfRedemption.DANCE);
        wheel(cards, "Ritual Spells", 2, AngelOfRedemption.RITUALS);
        wheel(cards, "Endurance", 4, AngelOfRedemption.ENDURANCE);
        wheel(cards, "River of Fate", 5, AngelOfRedemption.FATE);
        wheel(cards, "The Circle", 6, AngelOfRedemption.CIRCLE);
        wheel(cards, "Past, Present, Future", 7, AngelOfRedemption.TRINITY);
        passive(cards, "Beginning, Process, End", "the_great_cycle", "Every third cast within 20 seconds is the End.",
                "The End costs half and lands a third stronger. Three beads by the hotbar count them.", AngelOfRedemption.DANCER);
        passive(cards, "Rhythm Master", "rhythm_step", "8% faster, 30% less fall damage.", "While you dance you see the living through walls.", AngelOfRedemption.DANCER);
        passive(cards, "Endurance and Humility", "exorcism", "Cold, nausea and hunger trouble you less.",
                "Ritual Spells cost 25% less and last 25% longer while you wear nothing heavier than leather and carry 9 stacks or fewer. "
                        + "Luck Intuition shows a halo over what you look at.", AngelOfRedemption.ALMS_MONK);
        passive(cards, "Ascetic's Endurance", "endure", "Cold never slows you; fear lasts half as long.",
                "While you are transformed (Strength Compression's giant or the Mythical Form) every rite takes half as long.", AngelOfRedemption.ASCETIC);
        passive(cards, "Hurried Rites", "fate_ritual", "Your rites always take half as long.",
                "Exorcism, Animal Hide and the Fate Ritual, transformed or not.", AngelOfRedemption.SHORT_RITES_SEQUENCE);
        passive(cards, "River Sense", "fate_observation", "Creatures carrying a fragment worth taking trail a river ribbon.",
                "Only you see it, within " + (int) AngelOfRedemptionFate.RIVER_SENSE_RANGE + " blocks.", AngelOfRedemption.FATE_APPROPRIATOR);
        passive(cards, "The Present", "reenactment", "20% less damage; your great hurts are written down.",
                "From Sequence 3 every hit that takes 10% of your health or more and that you survive is kept as a Suffering (the 9 deepest).",
                AngelOfRedemption.SUFFERER);
        passive(cards, "Depraved Nature", "sins_come_due", "Sins Come Due and Reenactment hit 20% harder.",
                "White Angel and Hand Of God hits you 50% harder. Gone at Sequence 1, back while you wear a past self.", AngelOfRedemption.SINNER);
        passive(cards, "Redemption Instinct", "a_new_possibility", "Once every 5 minutes an ally who would die is redeemed.",
                "Within " + AngelOfRedemptionTrinity.REDEEM_RANGE + " blocks; back at 30% health.", AngelOfRedemption.ANGEL_OF_REDEMPTION);
        passive(cards, "Inevitability", "it_is_inevitable", "Once every 10 minutes, death turns you back 10 seconds.",
                "Your Circles have no cooldown.", AngelOfRedemption.ETERNAL_AEON);
        return new AbilityGuide("Angel Of Redemption", cards);
    }

    private static String details(String key) {
        return switch (key) {
            case "endure" -> s(AngelOfRedemptionEndurance.ENDURE_TICKS) + "s; " + AngelOfRedemptionEndurance.ENDURE_PENT + " Pent-up per damage taken.";
            case "mental_compression" -> "Fear or taunt +" + AngelOfRedemptionEndurance.MENTAL_PENT + " Pent-up, madness +" + AngelOfRedemptionEndurance.MENTAL_MADNESS_PENT
                    + "; snap after " + AngelOfRedemptionEndurance.SNAP_AFTER + "s at " + AngelOfRedemptionEndurance.PENT_MAX + ".";
            case "strength_compression" -> "Giant x" + AngelOfRedemptionEndurance.GIANT_SCALE + " for " + s(AngelOfRedemptionEndurance.GIANT_TICKS) + "s.";
            case "erupt" -> "Radius 4 + Pent-up/20; damage 4 + 0.3 x Pent-up.";
            case "fate_observation" -> "Reach " + (int) AngelOfRedemptionFate.OBSERVE_RANGE + " blocks.";
            case "fate_appropriation" -> "Reach " + (int) AngelOfRedemptionFate.TAKE_RANGE + " blocks; Fortune and Misfortune 2s, Youth and Flight 4s, Vigor 6s, doubled per Sequence above you. Stealing its Luck or Hex takes 2s and pours it all into your own bar.";
            case "fate_exchange" -> "Different kinds take " + AngelOfRedemptionFate.EXCHANGE_SECONDS + "s.";
            case "magnified_fate" -> "Reach " + (int) AngelOfRedemptionFate.MAGNIFY_RANGE + " blocks; within 10s.";
            case "fate_ritual" -> "Lasts " + s(AngelOfRedemptionFate.RITUAL_TICKS) + "s; connection within 30 minutes.";
            case "circle_of_self", "circle_of_another", "circle_of_place" -> "3, 6 or 9 loops (x1, x2, x3 cost); the same kind again after "
                    + s(AngelOfRedemptionCircle.COOLDOWN) + "s.";
            case "present_state" -> s(AngelOfRedemptionCircle.PRESENT_TICKS) + "s.";
            case "through_the_river" -> "Once every " + s(AngelOfRedemptionTrinity.RIVER_COOLDOWN) + "s.";
            case "it_is_inevitable" -> "Lands after " + s(AngelOfRedemptionTrinity.INEVITABLE_DELAY) + "s.";
            case "the_great_cycle" -> s(AngelOfRedemptionTrinity.GREAT_CYCLE_TICKS) + "s within " + (int) AngelOfRedemptionTrinity.GREAT_CYCLE_RANGE + " blocks.";
            default -> "";
        };
    }

    private static void key(List<Card> cards, String name, int key, int sequence, AbilityWheel wheel, String summary) {
        String icon = wheel.entries().get(0).icon();
        cards.add(new Card("Abilities", name, icon, "Fire your last " + name + " pick.", RECAST, sequence, Card.VARIABLE_COST, 0, PRESS, key, 0));
        cards.add(new Card("Sneak", name + " Wheel", icon, summary,
                wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", sequence, 0, 0, SNEAK, key, 0));
    }

    private static void wheel(List<Card> cards, String section, int key, AbilityWheel wheel) {
        for (var entry : wheel.entries()) cards.add(Card.wheel(section, key, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
    }

    private static void passive(List<Card> cards, String name, String icon, String summary, String details, int sequence) {
        cards.add(new Card("Passives", name, AngelOfRedemptionFx.icon(icon), summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static String s(int ticks) {
        return AbilityGuide.seconds(ticks);
    }
}
