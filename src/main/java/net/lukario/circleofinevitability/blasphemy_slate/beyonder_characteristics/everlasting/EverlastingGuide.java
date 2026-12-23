package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Everlasting Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. A new key is one line in KEYS, a new passive one line in
 * passives(), and a new gate shows by itself.
 */
public final class EverlastingGuide {

    /** One key: its sections' name, what it is about and its wheel. */
    private record Key(String name, int slot, int sequence, AbilityWheel wheel, String summary) {}

    private static final List<Key> KEYS = List.of(
            new Key("Initiation", 1, Everlasting.INITIATOR, Everlasting.INITIATION, "Climb the ladder, open the gates, and speak the Word each gate taught you."),
            new Key("Commentary", 2, Everlasting.COMMENTATOR, Everlasting.COMMENTARY, "See what they are about to do, and say something about it."),
            new Key("Oratory", 3, Everlasting.ORATOR, Everlasting.ORATORY, "Speak to a crowd: friends grow stronger, enemies start to listen."),
            new Key("Song", 4, Everlasting.SINGER, Everlasting.SONG, "One melody for each gate. It swells for as long as nobody makes you stop."),
            new Key("Secrets", 5, Everlasting.SECRET_TRANSMITTER, Everlasting.SECRETS, "Plant living Secrets in their hearts, then wake them with the Song or Word of the same gate."),
            new Key("Philosophy", 6, Everlasting.PHILOSOPHER, Everlasting.PHILOSOPHY, "Draw them into a question they cannot answer, or live by a doctrine for a while."),
            new Key("The Voice", 7, Everlasting.MESSENGER, Everlasting.THE_VOICE, "Carry the letters of the Great Old Ones, and in the end be the one who speaks."));

    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";

    private EverlastingGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        for (Key key : KEYS) key(cards, key);
        for (Key key : KEYS) for (var entry : key.wheel.entries()) {
            cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
        }
        return new AbilityGuide(Everlasting.PATHWAY, cards);
    }

    /** The numbers of an entry; "" when its hover text already says all. */
    static String details(String key) {
        return "";
    }

    private static void passive(List<Card> cards, String name, String icon, int sequence, String summary, String details) {
        card(cards, "Passives", name, icon, sequence, summary, details);
    }

    private static void card(List<Card> cards, String section, String name, String icon, int sequence, String summary, String details) {
        cards.add(new Card(section, name, icon, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void key(List<Card> cards, Key key) {
        String icon = key.wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", key.name, icon, "Fire your last " + key.name + " pick.", RECAST, key.sequence, Card.VARIABLE_COST, 0, PRESS, key.slot, 0));
        cards.add(new Card("Sneak", key.name + (key.wheel.showsAsList() ? " List" : " Wheel"), icon, key.summary,
                key.wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", key.sequence, 0, 0, SNEAK, key.slot, 0));
    }
}
