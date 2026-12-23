package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Chaos Mist Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. A new entry with no line there still gets a card.
 */
public final class TruthGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private TruthGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Brokering", 1, Truth.BROKER, Truth.BROKERING, "Read what creatures want, set them on each other, order goods, call in favours.");
        key(cards, "Shadows", 2, Truth.SHADOW_MERCHANT, Truth.SHADOWS, "Become a shadow, leave a false one, sign contracts, trade in the dark.");
        key(cards, "Prosecution", 3, Truth.PROSECUTOR, Truth.PROSECUTION, "See what creatures did and let the world punish them.");
        key(cards, "Ambition", 4, Truth.AMBITIONIST, Truth.AMBITION, "Want something enough, refuse to stop, and leave your body.");
        key(cards, "Under the Table", 5, Truth.UNDER_THE_TABLE, Truth.UNDER_TABLE, "Offers, sealed deals, third parties, and a cut of it all.");
        key(cards, "Overseer and Vortex", 6, Truth.OVERSEER, Truth.OVERSIGHT, "Claim an area under your Protection, and rewire who pays for what.");
        key(cards, "Truth and Chaos", 7, Truth.BLASPHEMER, Truth.TRUTH_AND_CHAOS, "Dissolve opposites, write what is true, and make certain things uncertain.");
        wheel(cards, "Brokering", 1, Truth.BROKERING);
        wheel(cards, "Shadows", 2, Truth.SHADOWS);
        wheel(cards, "Prosecution", 3, Truth.PROSECUTION);
        wheel(cards, "Ambition", 4, Truth.AMBITION);
        wheel(cards, "Table", 5, Truth.UNDER_TABLE);
        wheel(cards, "Overseer", 6, Truth.OVERSIGHT);
        wheel(cards, "Chaos", 7, Truth.TRUTH_AND_CHAOS);
        for (TruthOpposites.Pair pair : TruthOpposites.Pair.values())
            cards.add(new Card("Chaos", "Pair: " + pair.title, pair.icon(), pair.words, "One of the pairs of Deconstruct.", Truth.BLASPHEMER, 0, 0, SNEAK_WHEEL, 7, 0));

        passive(cards, "Growth", "size_up", Truth.BROKER, "Your powers grow as you advance.",
                "Every damaging ability is " + pct(Truth.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.");
        passive(cards, "Exceptional Eloquence", "silver_word", Truth.BROKER, "Villagers trade cheaper and piglins leave you alone.",
                "The mood of what you look at shows by the crosshair.");
        passive(cards, "Gray Perception", "size_up", Truth.BROKER, "Those who live in the gray show through walls.",
                "Creatures of Shade " + Truth.PERCEPTION_SHADE + " or more within " + b(Truth.PERCEPTION_RADIUS) + " blocks.");
        passive(cards, "Pacifying Aura", "introduce", Truth.SHADOW_MERCHANT, "Weak mobs do not attack you until you strike first.",
                "Within " + b(Truth.AURA_RADIUS) + " blocks, mobs with less than " + b(Truth.AURA_WEAK) + " health; a struck one remembers for a minute.");
        passive(cards, "Shadow Sense", "shadow_concealment", Truth.SHADOW_MERCHANT, "In the dark, hidden things show.", "Endermen and phantoms leave you alone.");
        passive(cards, "Case Book", "accuse", Truth.PROSECUTOR, "You hit creatures whose crimes you know 10% harder.", "Accuse remembers which punishments fell for which crime.");
        passive(cards, "Ambitious Drive", "name_your_ambition", Truth.AMBITIONIST, "Strength, no phantoms, and holds last a third as long.", "You do not need to sleep.");
        passive(cards, "Partial Godhood", "oversee", Truth.OVERSEER, "What binds and curses lesser beings does not bind you.", "While you oversee, the area's Protection covers you.");
        passive(cards, "Prayers in the Fog", "weave_the_vortex", Truth.VORTEX_WEAVER, "You hear prayers to the Uncertain Mist.",
                "Within " + b(TruthVortex.HEARING) + " blocks of a Ritual Table. Answering costs " + TruthVortex.PRAYER_COST + " spirituality.");
        passive(cards, "A Cut of Everything", "skim", Truth.BLASPHEMER, "A tenth of every healing, blessing and trade near you is yours.",
                "Within " + b(TruthTable.CUT_RADIUS) + " blocks. Nobody loses anything by it.");
        passive(cards, "The Gray Is the Truth", "this_is_the_truth", Truth.TRUTH, "You are neither good nor evil, light nor dark.", "Bonuses against evil, undead or corrupted things never count against you.");
        passive(cards, "Uncertain Existence", "nothing_is_certain", Truth.CHAOS_MIST, "One hit in five on you never happened.",
                "When you die there is an even chance that you did not, once every " + TruthUncertain.NOT_DEAD_AGAIN / 1200 + " minutes.");
        return new AbilityGuide("Chaos Mist", cards);
    }

    private static String details(String key) {
        return switch (key) {
            case "size_up" -> "Reach " + b(TruthBrokering.SIZE_UP_RANGE) + " blocks. From Sequence 1 it also tells you its flaw.";
            case "introduce" -> "Reach " + b(TruthBrokering.INTRODUCE_RANGE) + " blocks, " + s(TruthBrokering.INTRODUCE_TICKS) + "s.";
            case "silver_word" -> "Reach " + b(TruthBrokering.SILVER_RANGE) + " blocks, " + s(TruthBrokering.SILVER_TICKS) + "s.";
            case "call_in_a_favour" -> "Up to " + TruthBrokering.CALL_MOST + " at once, " + s(TruthBrokering.CALL_TICKS) + "s.";
            case "shadow_form" -> TruthShadows.FORM_DRAIN * 2 + " spirituality a second.";
            case "fake_shadow" -> s(TruthShadows.FAKE_TICKS) + "s; mobs within " + b(TruthShadows.FAKE_RADIUS) + " blocks hunt it.";
            case "shadow_concealment" -> "Up to " + s(TruthShadows.HIDE_TICKS) + "s in light " + TruthShadows.HIDE_LIGHT + " or less.";
            case "shadow_contract" -> "Reach " + b(TruthShadows.CONTRACT_RANGE) + " blocks; up to " + TruthShadows.CONTRACT_MOST + " contracts.";
            case "night_market" -> "Light " + TruthNightMarket.LIGHT + " or less. It waits " + s(TruthNightMarket.TICKS) + "s.";
            case "accuse" -> "Reach " + b(TruthProsecution.ACCUSE_RANGE) + " blocks. A false charge costs you " + pct(TruthProsecution.FALSE_WITNESS) + " of your health. "
                    + "From Sequence 4 the punishment returns at half strength every " + s(TruthPunishments.SENTENCE_EVERY) + "s.";
            case "caught_in_the_act" -> "Reach " + b(TruthProsecution.CAUGHT_RANGE) + " blocks, held " + s(TruthProsecution.CAUGHT_TICKS) + "s.";
            case "let_the_victims_speak" -> b(TruthProsecution.VICTIMS_DAMAGE) + " damage each, every " + s(TruthProsecution.VICTIMS_EVERY) + "s.";
            case "refuse_to_rest" -> b(TruthAmbition.REST_DAMAGE) + " damage within " + b(TruthAmbition.REST_RADIUS) + " blocks.";
            case "mythical_form" -> pct(TruthForm.PASS_THROUGH) + " of physical blows pass through. Below Sequence 0 it leaves " + TruthForm.CORRUPTION + " corruption.";
            case "make_an_offer" -> "Reach " + b(TruthTable.OFFER_RANGE) + " blocks.";
            case "oversee" -> TruthOverseer.BARRIERS + " barriers; each comes back after " + s(TruthOverseer.BARRIER_BACK) + "s.";
            case "weave_the_vortex" -> "Up to " + TruthVortex.PARTIES + " parties. " + pct(TruthVortex.MISS) + " of their blows pass through you.";
            case "deconstruct" -> b(TruthOpposites.DECONSTRUCT_RADIUS) + " blocks, " + s(TruthOpposites.DECONSTRUCT_TICKS) + "s. Different pairs can be dissolved at once.";
            case "profane_the_sacred" -> "Reach " + b(TruthOpposites.PROFANE_RANGE) + " blocks, " + s(TruthOpposites.PROFANE_TICKS) + "s.";
            case "this_is_the_truth" -> b(TruthSentences.RADIUS) + " blocks, " + s(TruthSentences.TICKS) + "s. " + sentences() + " sentences can be written.";
            case "the_flaw_in_everyone" -> "Shorter on bosses and players.";
            case "nothing_is_certain" -> "The coin is " + Math.round(TruthUncertain.COIN * 100) + "%, " + Math.round(TruthUncertain.COIN_PER_SEQUENCE * 100)
                    + "% more for each Sequence you stand above them and as much less below. Against It Is Inevitable it is always even.";
            case "settle_the_mist" -> String.join(", ", TruthUncertain.OUTCOMES.stream().map(TruthUncertain.Outcome::title).toList()) + ".";
            default -> "";
        };
    }

    private static int sentences() {
        int count = 0;
        for (var subject : TruthSentences.Subject.values()) for (var predicate : TruthSentences.Predicate.values()) if (TruthSentences.sayable(subject, predicate)) count++;
        return count;
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card("Passives", name, TruthFx.WHEEL + icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void key(List<Card> cards, String name, int key, int sequence, AbilityWheel wheel, String summary) {
        String icon = wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", name, icon, "Fire your last " + name + " pick.", RECAST, sequence, Card.VARIABLE_COST, 0, PRESS, key, 0));
        cards.add(new Card("Sneak", name + (wheel.showsAsList() ? " List" : " Wheel"), icon, summary,
                wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", sequence, 0, 0, SNEAK, key, 0));
    }

    private static void wheel(List<Card> cards, String section, int key, AbilityWheel wheel) {
        for (var entry : wheel.entries()) cards.add(Card.wheel(section, key, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
    }

    private static String s(int ticks) {
        return AbilityGuide.seconds(ticks);
    }

    private static String b(double value) {
        return value == Math.rint(value) ? Long.toString(Math.round(value)) : Double.toString(value);
    }

    private static String pct(float share) {
        return Math.round(share * 100f) + "%";
    }
}
