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
        lock(cards, Authority.REPLICATION, "Record, reading a page or using a power on it, the people and scenes you bring", "The next power it uses writes itself into your book.");
        lock(cards, Authority.SPACE, "Gas Transfer, Object Manipulation, the Invisible Hand, most of key 5, or striking an image of you", "It cannot teleport, dash or leap.");
        lock(cards, Authority.CONCEALMENT, "Black Screen, Fog, Conceal a Place, Strike Out a Name", "Nobody can heal, shield or strengthen it.");
        lock(cards, Authority.CONCEPTUALIZATION, "Transfiguration, Turn into a Toy, Conceptualize, or striking your Mythical Form", "A fifth of its blows go through you like smoke.");
        lock(cards, Authority.SEALS, "Freezing, Tumble, Spatial Cage, Starlight Seal, Space-Time Labyrinth", "It moves and strikes a fifth slower.");
        cards.add(card("The seven locks", "All of them", "slam_the_door", "Each open lock makes everything you do 6% stronger. Three are control. Seven leave it helpless for a moment.",
                "Slam the Door bangs them all shut at once, and that is where the damage is. On you they work the same way: a bucket of milk shuts them.", 9));
        for (Key key : List.of(new Key("Door", 1, DoorPathway.DOOR_KEY), new Key("The Magician's tricks", 2, DoorPathway.TRICKS_KEY), new Key("Position", 3, DoorPathway.POSITION_KEY),
                new Key("Replication", 4, DoorPathway.REPLICATION_KEY), new Key("Space", 5, Space.KEY), new Key("Concealment and Conceptualization", 6, Secrets.KEY),
                new Key("Seals", 7, Seals.KEY)))
            for (AbilityWheel.Entry entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, DoorPathway.DOES.getOrDefault(entry.key(), ""), DoorGrowth.GROWTH.all(entry.key())));
        for (Acts.Pair pair : Acts.PAIRS)
            cards.add(card("Acts", pair.act().title, "act_" + pair.act().id, Tricks.named(pair.first()).name() + ", then " + Tricks.named(pair.then()).name() + " within 4 seconds. " + pair.text(), "The second one costs half. " + DoorGrowth.GROWTH.all("acts"), 8));
        for (CrystalBall.Ask ask : CrystalBall.ASKS) cards.add(card("Crystal Ball", ask.text(), "ask_" + ask.id(), ask.answer(), "Whoever keeps a secret gives a wrong answer, until you hold Position at Sequence 1.", ask.from()));
        for (ReplicationFx.Page page : ReplicationFx.Page.values()) cards.add(card("The book", page.title + " page", "read_a_page", Book.says(page), "The Sequences 6 to 0 hold " + Book.holdsHowMany(page) + ".", page == ReplicationFx.Page.BLACK ? 4 : 6));
        for (States.One one : States.ALL) cards.add(card("States", one.state().title, "state_" + one.state().id, one.text(), "Copy a State, and read the page: for 60 seconds.", 4));
        for (SpaceFx.ExileDoor door : SpaceFx.ExileDoor.values()) cards.add(card("The Doors of Exile", door.title, "exile_" + door.id, ExileDoors.says(door), "It takes 40 damage behind any of them.", 4));
        for (SpaceFx.Way way : SpaceFx.Way.values()) cards.add(card("Wander", way.title, "wander_" + way.id, Wander.says(way), "", Wander.opens(way)));
        for (SpaceFx.Rule rule : SpaceFx.Rule.values()) cards.add(card("Rules for Another World", rule.title, "rule_" + rule.id, AnotherWorld.says(rule), "You choose three.", 0));
        for (SealsFx.BodySeal seal : SealsFx.BodySeal.values()) cards.add(card("Starlight Seal", seal.title, "seal_" + seal.id, "In an enemy: " + BodySeals.says(seal, false), "In a friend: " + BodySeals.says(seal, true), 2));
        for (SealsFx.Away away : SealsFx.Away.values()) cards.add(card("Seal Away", away.law() ? "Law: " + away.title : away.title, away.icon, SealAway.says(away), away.law() ? "Within 48 blocks, for 30 seconds and for nobody, you included." : "", 1));
        passive(cards, 9, "open_yourself", "Hard to keep", "Webs, roots and every other hold on you end a quarter sooner.", "hard_to_keep");
        passive(cards, 9, "door_opening", "Doors that stay", "Door Opening leaves a Door on each side for 20 seconds. Step into one and you come out of the one you look at. Friends too; an enemy comes out farthest from you, with its Space lock open.", "");
        passive(cards, 8, "act_encore", "Audience", "Every creature within 16 blocks that looks at you makes your tricks 5% cheaper, 40% at most.", "audience");
        passive(cards, 7, "ask_what_next", "Premonition", "A star glints on the side a blow will come from, one second early.", "premonition");
        passive(cards, 6, "read_a_page", "Reader's eye", "Look at a Beyonder for 2 seconds, and you know their Pathway, their Sequence, how full their bar is, and which of their powers your book lacks.", "readers_eye");
        passive(cards, 5, "coordinate", "Never lost", "Your Coordinates stand on the horizon as small stars. Stepping out of a Door never hurts, however deep you were falling.", "never_lost");
        passive(cards, 4, "ask_what_next", "Starry eyes", "Blindness, darkness, nausea and illusions break after 1 second, and what is invisible glimmers.", "starry_eyes");
        passive(cards, 4, "star_charm", "Worms of Star", "Your body is made of them. Only a quarter of an attack on your mind is left. A blow that would kill you scatters them, and they gather at your nearest standing Door with 30% of your health. Without a Door there is no return. Then they rest for 10 minutes.", "worms_of_star");
        passive(cards, 9, "door_opening", "Ritualistic Magic", "A Ritual Table counts as one rank higher for you, 3 at most.", "ritualistic_magic");
        passive(cards, 3, "travelers_door", "At home anywhere", "Water, cold, hot ground, thin air and the void do nothing to you. If you fall out of the world, you step out of a Door above it. Stand still for 2 seconds, and creatures do not see you.", "at_home");
        passive(cards, 3, "coordinate", "Prayers", "You hear a friend within 128 blocks who has less than 30% health, and for 10 seconds your Traveler's Door leads to them.", "prayers");
        for (Authority one : Authority.values()) if (DoorPermissions.of(one) != null) cards.add(card("The Permissions", "The Permission of " + one.title, "permission_" + one.id, DoorPermissions.of(one).text(),
                "It reaches 32 blocks at Sequence 2, 64 at 1 and 128 at 0. /beyonder permission switches it off and on.", one.heldFrom));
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
