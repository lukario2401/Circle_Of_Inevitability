package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL;

/**
 * The Black Emperor Pathway's field guide (/beyonder opens it). Wheel entries, moods, old laws, exploits, definitions, lines, distortions
 * of the world and pairs of laws show by themselves. A new entry whose description depends on the player needs a line in summary(...); a new
 * passive is one line in passives().
 */
public final class BlackEmperorGuide {

    private record Key(String name, int slot, AbilityWheel wheel) {}

    private BlackEmperorGuide() {}

    public static AbilityGuide guide() {
        List<Key> keys = List.of(
                new Key("Lawyer", 1, BlackEmperorPathway.LAWYER_KEY), new Key("Barbarian", 2, BlackEmperorPathway.BARBARIAN_KEY),
                new Key("Briber", 3, BlackEmperorPathway.BRIBER_KEY), new Key("Distortion", 4, BlackEmperorPathway.BARON_KEY),
                new Key("Disorder and Majesty", 5, BlackEmperorPathway.MENTOR_KEY), new Key("Frenzy", 5, BlackEmperorPathway.FRENZY_LIST),
                new Key("Exploit and Rank", 6, BlackEmperorPathway.EARL_KEY), new Key("Entropy, Definition, Autocracy", 7, BlackEmperorPathway.EMPEROR_KEY));
        List<Card> cards = new ArrayList<>();
        rules(cards);
        for (Key key : keys)
            for (AbilityWheel.Entry entry : key.wheel.entries())
                cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, summary(entry), details(entry.key())));
        for (Moods.Mood mood : Moods.all())
            cards.add(card("Bestow", mood.name, "bestow_" + mood.id, mood.description, "Chosen with Bestow.", BlackEmperorPathway.EARL));
        for (OldLaws.Law law : OldLaws.laws())
            cards.add(card("The old laws", law.text, "law_" + law.id, law.reading, "Chosen with Demarcate, and one is written over the door of every mausoleum.", BlackEmperorPathway.EARL));
        for (Definitions.Kind kind : Definitions.all())
            cards.add(card("Define", kind.name, "define_" + kind.id, kind.text, "Chosen with Define.", BlackEmperorPathway.PRINCE));
        for (Bonds.Line line : Bonds.all())
            cards.add(card("Strike It Out", line.name, "bond_" + line.id, line.text, "Offered when there is such a line on whoever you look at.", BlackEmperorPathway.PRINCE));
        for (WorldTwists.Kind kind : WorldTwists.all())
            cards.add(card("Distort the World", kind.name, "world_" + kind.id, kind.text, "Chosen with Distort the World.", BlackEmperorPathway.EMPEROR));
        for (LawPairs.Pair pair : LawPairs.all())
            cards.add(card("Order Hell", pair.first() + ". " + pair.second(), "order_hell", "Whoever keeps neither, or only one of them, is broken by it.",
                    "Every pair has a loophole. Whoever finds it is spared.", BlackEmperorPathway.EMPEROR));
        mausoleums(cards);
        forms(cards);
        passives(cards);
        return new AbilityGuide(BlackEmperorPathway.PATHWAY, cards);
    }

    private static Card card(String section, String name, String icon, String summary, String details, int sequence) {
        return new Card(section, name, BlackEmperorPathway.icon(icon), summary, details, sequence, 0, 0, PASSIVE, 0, 0);
    }

    /** What stands under an entry's name. Those that read the player have their own words here. */
    private static String summary(AbilityWheel.Entry entry) {
        return switch (entry.key()) {
            case "precedent" -> "Your next blow within 8 seconds is as hard as the hardest you took in the last 10.";
            case "everyone_has_a_price" -> "One gift goes from hand to hand to everyone within 6 blocks. It carries the bribe you used last, for half the time.";
            case "open_and_shut" -> "Look at an open door: it shuts, and the room behind it is sealed for a minute for everyone but you. Look at anything closed: it stands open for 5 seconds.";
            case "bestow" -> "Grant somebody within 32 blocks a state of mind for 10 seconds. It takes no gift.";
            case "demarcate" -> "Draw a border 24 blocks around you for a minute and choose among the old laws. In here they are read your way.";
            case "mythical_form" -> "The baboon: larger with every Sequence, nine arms from 2, and at 0 the Emperor or the Shadow of Order.";
            case "define" -> "For 40 seconds a thing is what you say it is. One definition at a time, three at Sequence 0.";
            case "distort_the_world" -> "For 45 seconds, within 96 blocks, one thing about the world is not what it was.";
            default -> entry.description(null);
        };
    }

    private static String details(String key) {
        return switch (key) {
            case "objection" -> "The line over their head shows when they are about to move.";
            case "weaken", "charm", "arrogance", "connection" -> "Hold a gift in your off hand. The better it is, the longer the bribe, and what a creature wishes for counts double. They are free of it when they throw something better at your feet.";
            case "open_and_shut" -> "From Sequence 4 a wall closes in thin air. At Sequence 1, sneaking, 32 blocks around you are cut off from the world.";
            case "distort" -> "Look at the meter first, then decide.";
            case "frenzy" -> "A die is thrown for everything anybody casts in it. Yours fall kindly more often than theirs.";
            case "mythical_form" -> "Pressed again it changes what the arms do. Sneak and press to end it.";
            case "to_the_moon" -> "On the moon you cannot be reached. Nobody can stay there.";
            case "strike_it_out" -> "The list opens for the enemy you look at, and the price is paid when you pick.";
            case "raise_a_mausoleum" -> "A village nearby carries stones: three times as fast.";
            case "out_of_all_order" -> "It ends your own works too.";
            default -> "";
        };
    }

    private static void rule(List<Card> cards, String name, String icon, String summary, String details) {
        cards.add(card("How it works", name, icon, summary, details, BlackEmperorPathway.LAWYER));
    }

    private static void rules(List<Card> cards) {
        rule(cards, "Disorder", "distort", "From 0 to 20, for everybody. The higher it is, the more often what they do goes wrong: a blow misses, a spell fizzles, a shot turns round.",
                "Your own meter makes you stronger: your blows, your bribes and your weight grow with it. It fades when nobody feeds it for a while. Cleansing takes some of it away.");
        rule(cards, "Entropy", "let_it_fall_apart", "From 0 to 100, from Sequence 2 on. Things wear out, healing halves, laws and fields of theirs collapse, and at 100 a creature is dust.",
                "It never fades by itself. Players and bosses are not destroyed at 100, but nothing of theirs holds.");
        rule(cards, "Loopholes", "define_loophole", "A crack opens in whoever loses their move, misfires or is caught out. Your next blow goes through it: armour counts half, from Sequence 6 not at all.",
                "Up to three at a time. Sneak while you strike to use them all at once.");
        rule(cards, "Weight", "have_a_seat", "How much more you are than somebody: 1 for each Sequence above them, 1 for each 5 of your Disorder, 1 while Stature lasts, 4 at most.",
                "Whoever you have weight over kneels, sits down, or does not dare to strike first.");
        rule(cards, "On guard", "reasonable_doubt", "Whoever has just fallen for a trick does not fall for the same one again for a while.", "Use another one.");
    }

    private static void mausoleums(List<Card> cards) {
        String section = "The nine mausoleums";
        cards.add(card(section, "Nine of them", "raise_a_mausoleum", "Real buildings, 128 blocks apart. Each holds one old law within 32 blocks, and strangers inside lose their way.",
                "A row of nine small pyramids over your hotbar shows how many stand and which are spent.", BlackEmperorPathway.EMPEROR));
        cards.add(card(section, "The way between them", "a_few_steps", "Use the sarcophagus of one, and step out of another.", "Only you can.", BlackEmperorPathway.EMPEROR));
        cards.add(card(section, "Resurrection", "form_shadow", "When nothing else saves you, you fall to shadow, and after ten seconds rise from the mausoleum you choose. That one is spent for ten minutes.",
                "A dark crown hangs where you fell. Whoever strikes it makes you come back with half your health. With no mausoleum left, somebody who still carries a gift of yours will do, once.", BlackEmperorPathway.EMPEROR));
        cards.add(card(section, "How it ends", "mausoleum_down", "Break the sarcophagus, and it will not give him back. And there is only one Emperor: while another one stands in the same world, nobody rises.",
                "It takes ten seconds with a good pickaxe, and he hears it.", BlackEmperorPathway.EMPEROR));
    }

    private static void forms(List<Card> cards) {
        String section = "The nine arms";
        for (Forms.Stance stance : Forms.Stance.values())
            cards.add(card(section, stance.says, "stance_" + stance.name().toLowerCase(java.util.Locale.ROOT), stance.text(), "An arm that caught a blow hangs limp for ten seconds.", BlackEmperorPathway.DUKE));
        cards.add(card(section, "The Shadow of Order", "form_shadow", "The other shape of Sequence 0: it can be wherever it looks, up to 64 blocks away, only abilities hurt it, and whoever aims at it misses every second time.",
                "Chosen by picking Mythical Form in the list.", BlackEmperorPathway.EMPEROR));
    }

    private static void passive(List<Card> cards, int sequence, String icon, String name, String summary) {
        cards.add(card("Passives", name, icon, summary, "", sequence));
    }

    private static void passives(List<Card> cards) {
        passive(cards, 9, "after_you", "Eloquence", "Villagers ask a tenth less. Whoever is about to strike you for the first time thinks about it for a second.");
        passive(cards, 9, "reasonable_doubt", "No Comment", "Whoever reads, reveals or divines you gets it wrong the first time.");
        passive(cards, 9, "strike_it_out", "Too Expensive!", "An anvil never refuses you, and never asks for more than 30 levels.");
        passive(cards, 8, "head_on", "A strong body", "2 more hearts, 15% stronger blows, half the knockback. Fear, charm, sleep and commands last half as long.");
        passive(cards, 8, "break_it_down", "A fist is a tool", "It counts as iron, from Sequence 5 as diamond.");
        passive(cards, 7, "charm", "An eye for wishes", "You see what a creature would like. A trader always has one more for you.");
        passive(cards, 6, "thrown_out", "Fists like cannonballs", "2 more hearts. A bare-handed blow does 6 more damage and throws somebody 5 blocks.");
        passive(cards, 6, "connection", "Corrosion", "Whoever stays within 10 blocks of you for 5 seconds gets greedy, and bribes hold twice as long. Your own misfires come half as often.");
        passive(cards, 6, "define_above", "Exclusive enchantments", "They do not exclude each other on your things.");
        passive(cards, 5, "majesty", "Commanding Presence", "Everybody does 5% less damage to you for each point of weight, and at 3 points they never strike first. Doors open by themselves.");
        passive(cards, 5, "stance_throne", "Any bed, any time", "You sleep whenever and wherever you like, in the Nether too.");
        passive(cards, 4, "define_above", "Strata", "Abilities of the weak are cut down or do not reach you.");
        passive(cards, 4, "contempt", "Not Quite Fatal", "Once every 60 seconds a blow that would kill you is only a bad one. 4 more hearts, Resistance I.");
        passive(cards, 4, "stature", "Above it all", "Hold jump and you stay in the air, for 500 spirituality a second. A fall ends one step early.");
        passive(cards, 3, "world_faith", "Prayers", "You hear those within 256 blocks who pray to The Anarchy at a Ritual Table, and can answer. A Totem works from any pocket.");
        passive(cards, 2, "let_it_fall_apart", "Entropy", "Every enemy who fights you gets 1 Entropy every 2 seconds and 1 Disorder every 6, 5 at Sequence 1, 4 at 0. You keep your things when you die.");
        passive(cards, 1, "define_mine", "Nobody rules me", "Nothing can possess, command or copy you, and no contract holds you. Fire, water, cold, hunger and the void do not mean you.");
        passive(cards, 0, "world_sight", "A world of his own rules", "You see everyone within 64 blocks through walls. Stopped, turned back or looping time goes on for you. No law of anybody holds for you.");
    }
}
