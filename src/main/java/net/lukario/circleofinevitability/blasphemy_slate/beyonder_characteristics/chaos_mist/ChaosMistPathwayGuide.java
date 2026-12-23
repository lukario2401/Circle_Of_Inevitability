package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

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
public final class ChaosMistPathwayGuide {

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private ChaosMistPathwayGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        key(cards, "Brokering", 1, ChaosMistPathway.BROKER, ChaosMistPathway.BROKERING, "Read what creatures want, set them on each other, order goods, call in favours.");
        key(cards, "Shadows", 2, ChaosMistPathway.SHADOW_MERCHANT, ChaosMistPathway.SHADOWS, "Become a shadow, leave a false one, sign contracts, trade in the dark.");
        key(cards, "Prosecution", 3, ChaosMistPathway.PROSECUTOR, ChaosMistPathway.PROSECUTION, "See what creatures did and let the world punish them.");
        key(cards, "Ambition", 4, ChaosMistPathway.AMBITIONIST, ChaosMistPathway.AMBITION, "Want something enough, refuse to stop, and leave your body.");
        key(cards, "Under the Table", 5, ChaosMistPathway.UNDER_THE_TABLE, ChaosMistPathway.UNDER_TABLE, "Offers, sealed deals, third parties, and a cut of it all.");
        key(cards, "Overseer and Vortex", 6, ChaosMistPathway.OVERSEER, ChaosMistPathway.OVERSIGHT, "Claim an area under your Protection, and rewire who pays for what.");
        key(cards, "Truth and Chaos", 7, ChaosMistPathway.BLASPHEMER, ChaosMistPathway.TRUTH_AND_CHAOS, "Dissolve opposites, write what is true, and make certain things uncertain.");
        wheel(cards, "Brokering", 1, ChaosMistPathway.BROKERING);
        wheel(cards, "Shadows", 2, ChaosMistPathway.SHADOWS);
        wheel(cards, "Prosecution", 3, ChaosMistPathway.PROSECUTION);
        wheel(cards, "Ambition", 4, ChaosMistPathway.AMBITION);
        wheel(cards, "Table", 5, ChaosMistPathway.UNDER_TABLE);
        wheel(cards, "Overseer", 6, ChaosMistPathway.OVERSIGHT);
        wheel(cards, "Chaos", 7, ChaosMistPathway.TRUTH_AND_CHAOS);
        for (ChaosMistPathwayOpposites.Pair pair : ChaosMistPathwayOpposites.Pair.values())
            cards.add(new Card("Chaos", "Pair: " + pair.title, pair.icon(), pair.words, "One of the pairs of Deconstruct.", ChaosMistPathway.BLASPHEMER, 0, 0, SNEAK_WHEEL, 7, 0));

        passive(cards, "Growth", "size_up", ChaosMistPathway.BROKER, "Your powers grow as you advance.",
                "Every damaging ability is " + pct(ChaosMistPathway.GROWTH_PER_SEQUENCE) + " stronger for each Sequence past the one it unlocks at.");
        passive(cards, "Exceptional Eloquence", "silver_word", ChaosMistPathway.BROKER, "Villagers trade cheaper and piglins leave you alone.",
                "The mood of what you look at shows by the crosshair.");
        passive(cards, "Gray Perception", "size_up", ChaosMistPathway.BROKER, "Those who live in the gray show through walls.",
                "Creatures of Shade " + ChaosMistPathway.PERCEPTION_SHADE + " or more within " + b(ChaosMistPathway.PERCEPTION_RADIUS) + " blocks.");
        passive(cards, "Pacifying Aura", "introduce", ChaosMistPathway.SHADOW_MERCHANT, "Weak mobs do not attack you until you strike first.",
                "Within " + b(ChaosMistPathway.AURA_RADIUS) + " blocks, mobs with less than " + b(ChaosMistPathway.AURA_WEAK) + " health; a struck one remembers for a minute.");
        passive(cards, "Shadow Sense", "shadow_concealment", ChaosMistPathway.SHADOW_MERCHANT, "In the dark, hidden things show.", "Endermen and phantoms leave you alone.");
        passive(cards, "Case Book", "accuse", ChaosMistPathway.PROSECUTOR, "You hit creatures whose crimes you know 10% harder.", "Accuse remembers which punishments fell for which crime.");
        passive(cards, "Ambitious Drive", "name_your_ambition", ChaosMistPathway.AMBITIONIST, "Strength, no phantoms, and holds last a third as long.", "You do not need to sleep.");
        passive(cards, "Partial Godhood", "oversee", ChaosMistPathway.OVERSEER, "What binds and curses lesser beings does not bind you.", "While you oversee, the area's Protection covers you.");
        passive(cards, "Prayers in the Fog", "weave_the_vortex", ChaosMistPathway.VORTEX_WEAVER, "You hear prayers to the Uncertain Mist.",
                "Within " + b(ChaosMistPathwayVortex.HEARING) + " blocks of a Ritual Table. Answering costs " + ChaosMistPathwayVortex.PRAYER_COST + " spirituality.");
        passive(cards, "A Cut of Everything", "skim", ChaosMistPathway.BLASPHEMER, "A tenth of every healing, blessing and trade near you is yours.",
                "Within " + b(ChaosMistPathwayTable.CUT_RADIUS) + " blocks. Nobody loses anything by it.");
        passive(cards, "The Gray Is the Truth", "this_is_the_truth", ChaosMistPathway.TRUTH, "You are neither good nor evil, light nor dark.", "Bonuses against evil, undead or corrupted things never count against you.");
        passive(cards, "Uncertain Existence", "nothing_is_certain", ChaosMistPathway.CHAOS_MIST, "One hit in five on you never happened.",
                "When you die there is an even chance that you did not, once every " + ChaosMistPathwayUncertain.NOT_DEAD_AGAIN / 1200 + " minutes.");
        return new AbilityGuide("Chaos Mist", cards);
    }

    private static String details(String key) {
        return switch (key) {
            case "size_up" -> "Reach " + b(ChaosMistPathwayBrokering.SIZE_UP_RANGE) + " blocks. From Sequence 1 it also tells you its flaw.";
            case "introduce" -> "Reach " + b(ChaosMistPathwayBrokering.INTRODUCE_RANGE) + " blocks, " + s(ChaosMistPathwayBrokering.INTRODUCE_TICKS) + "s.";
            case "silver_word" -> "Reach " + b(ChaosMistPathwayBrokering.SILVER_RANGE) + " blocks, " + s(ChaosMistPathwayBrokering.SILVER_TICKS) + "s.";
            case "call_in_a_favour" -> "Up to " + ChaosMistPathwayBrokering.CALL_MOST + " at once, " + s(ChaosMistPathwayBrokering.CALL_TICKS) + "s.";
            case "shadow_form" -> ChaosMistPathwayShadows.FORM_DRAIN * 2 + " spirituality a second.";
            case "fake_shadow" -> s(ChaosMistPathwayShadows.FAKE_TICKS) + "s; mobs within " + b(ChaosMistPathwayShadows.FAKE_RADIUS) + " blocks hunt it.";
            case "shadow_concealment" -> "Up to " + s(ChaosMistPathwayShadows.HIDE_TICKS) + "s in light " + ChaosMistPathwayShadows.HIDE_LIGHT + " or less.";
            case "shadow_contract" -> "Reach " + b(ChaosMistPathwayShadows.CONTRACT_RANGE) + " blocks; up to " + ChaosMistPathwayShadows.CONTRACT_MOST + " contracts.";
            case "night_market" -> "Light " + ChaosMistPathwayNightMarket.LIGHT + " or less. It waits " + s(ChaosMistPathwayNightMarket.TICKS) + "s.";
            case "accuse" -> "Reach " + b(ChaosMistPathwayProsecution.ACCUSE_RANGE) + " blocks. A false charge costs you " + pct(ChaosMistPathwayProsecution.FALSE_WITNESS) + " of your health. "
                    + "From Sequence 4 the punishment returns at half strength every " + s(ChaosMistPathwayPunishments.SENTENCE_EVERY) + "s.";
            case "caught_in_the_act" -> "Reach " + b(ChaosMistPathwayProsecution.CAUGHT_RANGE) + " blocks, held " + s(ChaosMistPathwayProsecution.CAUGHT_TICKS) + "s.";
            case "let_the_victims_speak" -> b(ChaosMistPathwayProsecution.VICTIMS_DAMAGE) + " damage each, every " + s(ChaosMistPathwayProsecution.VICTIMS_EVERY) + "s.";
            case "refuse_to_rest" -> b(ChaosMistPathwayAmbition.REST_DAMAGE) + " damage within " + b(ChaosMistPathwayAmbition.REST_RADIUS) + " blocks.";
            case "mythical_form" -> pct(ChaosMistPathwayForm.PASS_THROUGH) + " of physical blows pass through. Below Sequence 0 it leaves " + ChaosMistPathwayForm.CORRUPTION + " corruption.";
            case "make_an_offer" -> "Reach " + b(ChaosMistPathwayTable.OFFER_RANGE) + " blocks.";
            case "oversee" -> ChaosMistPathwayOverseer.BARRIERS + " barriers; each comes back after " + s(ChaosMistPathwayOverseer.BARRIER_BACK) + "s.";
            case "weave_the_vortex" -> "Up to " + ChaosMistPathwayVortex.PARTIES + " parties. " + pct(ChaosMistPathwayVortex.MISS) + " of their blows pass through you.";
            case "deconstruct" -> b(ChaosMistPathwayOpposites.DECONSTRUCT_RADIUS) + " blocks, " + s(ChaosMistPathwayOpposites.DECONSTRUCT_TICKS) + "s. Different pairs can be dissolved at once.";
            case "profane_the_sacred" -> "Reach " + b(ChaosMistPathwayOpposites.PROFANE_RANGE) + " blocks, " + s(ChaosMistPathwayOpposites.PROFANE_TICKS) + "s.";
            case "this_is_the_truth" -> b(ChaosMistPathwaySentences.RADIUS) + " blocks, " + s(ChaosMistPathwaySentences.TICKS) + "s. " + sentences() + " sentences can be written.";
            case "the_flaw_in_everyone" -> "Shorter on bosses and players.";
            case "nothing_is_certain" -> "The coin is " + Math.round(ChaosMistPathwayUncertain.COIN * 100) + "%, " + Math.round(ChaosMistPathwayUncertain.COIN_PER_SEQUENCE * 100)
                    + "% more for each Sequence you stand above them and as much less below. Against It Is Inevitable it is always even.";
            case "settle_the_mist" -> String.join(", ", ChaosMistPathwayUncertain.OUTCOMES.stream().map(ChaosMistPathwayUncertain.Outcome::title).toList()) + ".";
            default -> "";
        };
    }

    private static int sentences() {
        int count = 0;
        for (var subject : ChaosMistPathwaySentences.Subject.values()) for (var predicate : ChaosMistPathwaySentences.Predicate.values()) if (ChaosMistPathwaySentences.sayable(subject, predicate)) count++;
        return count;
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card("Passives", name, ChaosMistPathwayFx.WHEEL + icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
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
