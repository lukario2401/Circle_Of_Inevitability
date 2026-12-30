package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL;

/**
 * The Door Pathway's field guide (/beyonder opens it). Entries of the keys, how they grow, the Acts, the questions of the Crystal Ball and the
 * locks show by themselves. A new passive is one line in guide().
 */
public final class DoorGuide {

    private record Key(String name, int slot, AbilityWheel wheel) {}

    private DoorGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        lock(cards, Authority.DOOR, "Keyhole, Wind, Electric Shock, Ignition", "Armour and shields count a third less against you.");
        lock(cards, Authority.POSITION, "The Crystal Ball, Flash, Loud Noise, Lost, Same Place", "It shows through walls, your Keyhole bends to it, and the Slam goes along with it.");
        lock(cards, Authority.REPLICATION, "Key 4", "The next power it uses writes itself into your book.");
        lock(cards, Authority.SPACE, "Gas Transfer, Object Manipulation, or striking an image of you", "It cannot teleport, dash or leap.");
        lock(cards, Authority.CONCEALMENT, "Black Screen, Fog", "Nobody can heal, shield or strengthen it.");
        lock(cards, Authority.CONCEPTUALIZATION, "Key 6", "A fifth of its blows go through you like smoke.");
        lock(cards, Authority.SEALS, "Freezing, Tumble", "It moves and strikes a fifth slower.");
        cards.add(card("The seven locks", "All of them", "slam_the_door", "Each open lock makes everything you do 6% stronger. Three are control. Seven leave it helpless for a moment.",
                "Slam the Door bangs them all shut at once, and that is where the damage is. On you they work the same way: a bucket of milk shuts them.", 9));
        for (Key key : List.of(new Key("Door", 1, DoorPathway.DOOR_KEY), new Key("The Magician's tricks", 2, DoorPathway.TRICKS_KEY), new Key("Position", 3, DoorPathway.POSITION_KEY)))
            for (AbilityWheel.Entry entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, DoorPathway.DOES.getOrDefault(entry.key(), ""), DoorGrowth.GROWTH.all(entry.key())));
        for (Acts.Pair pair : Acts.PAIRS)
            cards.add(card("Acts", pair.act().title, "act_" + pair.act().id, Tricks.named(pair.first()).name() + ", then " + Tricks.named(pair.then()).name() + " within 4 seconds. " + pair.text(), "The second one costs half. " + DoorGrowth.GROWTH.all("acts"), 8));
        for (CrystalBall.Ask ask : CrystalBall.ASKS) cards.add(card("Crystal Ball", ask.text(), "ask_" + ask.id(), ask.answer(), "Whoever keeps a secret gives a wrong answer, until you hold Position at Sequence 1.", ask.from()));
        passive(cards, 9, "open_yourself", "Hard to keep", "Webs, roots and every other hold on you end a quarter sooner.", "hard_to_keep");
        passive(cards, 9, "door_opening", "Doors that stay", "Door Opening leaves a Door on each side for 20 seconds. Step into one and you come out of the one you look at. Friends too; an enemy comes out farthest from you, with its Space lock open.", "");
        passive(cards, 8, "act_encore", "Audience", "Every creature within 16 blocks that looks at you makes your tricks 5% cheaper, 40% at most.", "audience");
        passive(cards, 7, "ask_what_next", "Premonition", "A star glints on the side a blow will come from, one second early.", "premonition");
        return new AbilityGuide("Door", cards);
    }

    private static void lock(List<Card> cards, Authority lock, String opened, String does) {
        cards.add(card("The seven locks", lock.title, "authority_" + lock.id, does, "Opened by: " + opened + ". It stays open for 15 seconds, 10 in players and bosses.", 9));
    }

    private static void passive(List<Card> cards, int sequence, String icon, String name, String does, String grows) { cards.add(card("Passives", name, icon, does, grows.isEmpty() ? "" : DoorGrowth.GROWTH.all(grows), sequence)); }

    private static Card card(String section, String name, String icon, String summary, String details, int sequence) {
        return new Card(section, name, DoorPathway.icon(icon), summary, details, sequence, 0, 0, PASSIVE, 0, 0);
    }
}
