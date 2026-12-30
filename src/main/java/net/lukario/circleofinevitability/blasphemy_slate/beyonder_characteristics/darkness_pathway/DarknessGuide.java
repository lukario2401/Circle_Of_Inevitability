package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL;

/** The Darkness Pathway's field guide (/beyonder opens it). Entries of the keys, how they grow and the dreams show by themselves. A new passive is one line in guide(). */
public final class DarknessGuide {

    private record Key(String name, int slot, AbilityWheel wheel) {}

    private DarknessGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        cards.add(card("The Night and the Tide", "The Night is yours", "ask_the_night", "The moon over your hearts has 11 levels. Each gives you 4% more damage and 10% faster spirituality, makes everything 2% cheaper and takes 2% off the damage you get.",
                "At 9 to 5 the hour counts: 10 from midnight on, and up to 4 and more by day where no daylight reaches. From 4 on any darkness counts, and in the midday sun you are a fifth weaker. At 0 it is always 10.", 9));
        cards.add(card("The Night and the Tide", "The Tide is theirs", "passive_the_tide", "Black water rises on your enemies: at 2 they cannot jump or run, at 4 they are slower, at 6 they strike weaker and creatures walk to the nearest light, at 8 they have no voice, and at 10 they are under and asleep.",
                "Light, fire and milk make it fall. " + DarknessGrowth.GROWTH.all("the_tide"), 9));
        cards.add(card("The Night and the Tide", "Calm and Horror", "passive_calm", "Calm: creatures do not attack, players strike 30% weaker, and the water rises while they rest. A blow ends it. Horror: they tremble and run, and the water rises while they struggle. Standing still for 3 seconds ends it.",
                "Each takes the place of the other. From Sequence 3 on some abilities give both at once.", 8));
        for (Key key : List.of(new Key("Night", 1, DarknessPathway.NIGHT_KEY), new Key("Midnight Poems", 2, DarknessPathway.POEMS_KEY), new Key("Dreams", 3, DarknessPathway.DREAMS_KEY), new Key("Spirits", 4, DarknessPathway.SPIRITS_KEY), new Key("Concealment", 5, DarknessPathway.CONCEALMENT_KEY)))
            for (AbilityWheel.Entry entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, DarknessPathway.DOES.getOrDefault(entry.key(), ""), DarknessGrowth.GROWTH.all(entry.key())));
        cards.add(card("Midnight Poems", "How a poem works", "lullaby", "Four lines, one a second. Each works at once on everybody in reach. Press the key again when they have heard enough: lines you do not speak are paid back.",
                "They can resist: 20% for each Sequence above yours, 40% more for whoever crouches or has a honeycomb in the ear. Each line they resist makes the next 20% surer. " + DarknessGrowth.GROWTH.all("poems"), 8));
        for (DreamsFx.Dream dream : DreamsFx.Dream.values()) cards.add(card("Shape the Dream", dream.title, dream.id, DreamShapes.says(dream), "", dream.from));
        for (Spirits.One one : Spirits.ALL.values()) cards.add(card("The ten spirits", one.look.title, one.look.id, one.does + " It costs " + one.cost + ".", "It wanders in " + one.where + (one.always ? "." : ", at night.") + " Its mark in the Wild Hunt: " + one.marks, one.look.from));
        for (Bloodlines.One one : Bloodlines.ALL.values()) cards.add(card("Bloodline", one.blood().title, "blood_" + one.blood().id, one.does(), "It comes with the characteristic of the " + one.pathway() + " Pathway.", 4));
        passive(cards, 9, "passive_sleepless", "Sleepless", "You never have to sleep, and Phantoms leave you alone. If you lie down anyway, 3 seconds count as a whole night.", "sleepless");
        passive(cards, 9, "passive_eyes_of_the_night", "Eyes of the night", "You see in the dark as if it were day.", "eyes_of_the_night");
        passive(cards, 9, "passive_feeling_for_danger", "Feeling for danger", "When something in the dark is hunting you, the edge of your screen turns crimson on that side, 16 blocks far.", "feeling_for_danger");
        passive(cards, 8, "passive_trained_by_night", "Trained by night", "Two more hearts, blows and shots 15% stronger, and you climb walls. In the deep night one blow breaks a door.", "trained_by_night");
        passive(cards, 6, "passive_you_see_spirits", "You see spirits", "The spirits that wander at night are there for you and for nobody else. They leave you alone if you leave them alone.", "you_see_spirits");
        return new AbilityGuide(DarknessPathway.PATHWAY, cards);
    }

    private static void passive(List<Card> cards, int sequence, String icon, String name, String does, String grows) { cards.add(card("Passives", name, icon, does, DarknessGrowth.GROWTH.all(grows), sequence)); }

    private static Card card(String section, String name, String icon, String summary, String details, int sequence) {
        return new Card(section, name, DarknessPathway.icon(icon), summary, details, sequence, 0, 0, PASSIVE, 0, 0);
    }
}
