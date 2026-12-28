package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL;

/**
 * The Patriarch Pathway's field guide (/sequence opens it). Wheel entries, desires, roles, trees, scents, matches and envious things
 * show by themselves: a card's summary is the entry's description. A new entry whose description depends on the player needs a line in
 * summary(...); a new passive is one line in passives().
 */
public final class PatriarchGuide {

    private record Key(String name, int slot, AbilityWheel wheel) {}

    private PatriarchGuide() {}

    public static AbilityGuide guide() {
        List<Key> keys = List.of(
                new Key("Scrooge", 1, Patriarch.SCROOGE_KEY), new Key("Hedonist", 2, Patriarch.HEDONIST_KEY),
                new Key("Actor", 3, Patriarch.ACTOR_KEY), new Key("Recipient", 4, Patriarch.RECIPIENT_KEY),
                new Key("Fallen Tree Spirit", 5, Patriarch.TREE_KEY), new Key("Tree Supplicant and Desire Priest", 6, Patriarch.PRIEST_KEY),
                new Key("Love, Envy and Blathering", 7, Patriarch.LOVE_KEY), new Key("Scents", 2, Patriarch.SCENT_KEY),
                new Key("Treant commands", 6, Patriarch.COMMAND_KEY), new Key("Dreams", 5, Patriarch.DREAM_KEY),
                new Key("Envious things", 7, Patriarch.THING_KEY), new Key("The shelf of hearts", 7, Patriarch.HEART_KEY));
        List<Card> cards = new ArrayList<>();
        rules(cards);
        for (Key key : keys)
            for (AbilityWheel.Entry entry : key.wheel.entries())
                cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, summary(entry), details(entry.key())));
        for (Role role : Role.ALL)
            cards.add(card("Roles", role.name(), "role_" + role.id(), role.description(), "How to learn it: " + role.learn(), Patriarch.ACTOR));
        for (PrayerTree tree : PrayerTree.ALL)
            cards.add(card("The trees", tree.name, "pray", tree.description,
                    "Its treant and its answer to Pray to a Tree are its own.", Patriarch.SUPPLICANT));
        for (Match match : Match.ALL)
            cards.add(card("Matches", match.name(), "match_" + match.id(), match.description(), "Chosen with Match: With What.", Patriarch.CUPID));
        passives(cards);
        return new AbilityGuide(Patriarch.PATHWAY, cards);
    }

    private static Card card(String section, String name, String icon, String summary, String details, int sequence) {
        return new Card(section, name, "ability_menus/patriarch/" + icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0);
    }

    /** What stands under an entry's name. Those that read the player have their own words here. */
    private static String summary(AbilityWheel.Entry entry) {
        return switch (entry.key()) {
            case "true_heart" -> "One arrow over 64 blocks, and its heart is yours. Look at nobody to open the shelf.";
            case "make_a_match" -> "Whoever you look at falls in love with what you chose.";
            case "match_with" -> "Choose what your Match falls in love with.";
            case "cue" -> "Plant in somebody: when one thing happens, they want another. It waits 5 minutes and works three times.";
            case "cue_when" -> "Choose what sets your Cue off.";
            case "cue_then" -> "Choose what they will want.";
            case "give_back" -> "Its owner is grateful and loves you, twice as long.";
            case "whisper" -> "60 Craving, however far away its owner is.";
            case "crush" -> "80 damage to its owner; an ordinary creature dies.";
            case "next" -> "Take the next one off the shelf. A heart you keep goes home after 5 minutes.";
            default -> entry.description(null);
        };
    }

    private static String details(String key) {
        return switch (key) {
            case "toss_a_coin", "table_scraps" -> "Bait: whoever wants it walks to it. That is how you get them out of cover.";
            case "take_a_role" -> "The roles you have learned stand in their own section.";
            case "host_tree" -> "Anybody can cut the face down, and fire beside it for 10 seconds fells the tree.";
            case "pronounce_the_end" -> "Somebody who gives in before it lands has nothing left to end.";
            case "true_heart" -> "A boss loses its heart for 10 seconds, a player for 8, anything else for 30.";
            case "the_blather" -> "Sneak and keep still, and you are not heard.";
            default -> "";
        };
    }

    private static void rules(List<Card> cards) {
        card(cards, "Craving", "toss_a_coin", "From 0 to 100, for each thing somebody wants. 25 they are wanting it, 50 it pulls them, 100 they are Lost.",
                "Whoever is wanting can give in and pay the price of it, which ends the Craving. Two Patriarchs cancel each other's Cravings.");
        card(cards, "What can be wanted", "sweet_talk", "Greed, gluttony, infatuation, applause, fulfilment, possession, survival and knowledge.",
                "One desire at a time up to Sequence 6, two from 5, three from 2. The undead know only hunger until Sequence 3, constructs nothing until 2.");
        card(cards, "Your own desire", "tight_fist", "Satisfaction, from 0 to 100. From 60 your Cravings are a fifth stronger; under 20 your Sequence's desire pulls at you.",
                "The pull is weaker the further the Sequence is digested, and gone when it is fully digested.");
    }

    private static void card(List<Card> cards, String name, String icon, String summary, String details) {
        cards.add(card("How it works", name, icon, summary, details, Patriarch.SCROOGE));
    }

    private static void passives(List<Card> cards) {
        passive(cards, "Nothing is wasted", "tight_fist", 9, "One more heart, and what you eat beyond full becomes up to 3 more until you sleep.");
        passive(cards, "Wide awake", "sweet_talk", 8, "A tenth more speed and damage. Cravings on you are a quarter stronger.");
        passive(cards, "Tree spirit", "host_tree", 5, "On earth in daylight you heal. Thorns, berries and cactus do nothing to you. You may choose one creature as yours.");
        passive(cards, "Godhood", "call_treants", 4, "Four more hearts, less damage, and among leaves you are not found from far off.");
        passive(cards, "Prayers", "pray_mother", 3, "You hear those who pray to the Mother Tree at a Ritual Table, and can answer within a minute.");
        passive(cards, "A warning", "page_of_light", 3, "A moment before a blow that would kill you, you know.");
        passive(cards, "Beautiful", "true_heart", 2, "The first time somebody would strike you, they hesitate.");
        passive(cards, "Cold scales", "envy", 1, "Nobody can make you want anything. Blades and arrows do 30% less.");
        passive(cards, "Domination", "dominate", 1, "Moved on at Sequence 0: weaker creatures do not strike you first.");
        passive(cards, "Perpetual Blatherer", "the_blather", 0, "Whoever is within 32 blocks wants a little more every second.");
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary) {
        cards.add(card("Passives", name, icon, summary, "", sequence));
    }
}
