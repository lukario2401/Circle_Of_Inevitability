package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityWheel;

import java.util.ArrayList;
import java.util.List;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.PASSIVE;
import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.SNEAK_WHEEL;

/** The Fool Pathway's field guide (/beyonder opens it). Entries of the keys, how they grow, the cards, dreams, pictures, thoughts and ideas show by themselves. A new passive is one line in guide(). */
public final class FoolGuide {

    private record Key(String name, int slot, AbilityWheel wheel) {}

    private FoolGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        cards.add(card("Fooling somebody", "Five Eyes", "fool_time", "Whoever falls for you closes an eye: 1 a quarter of their blows misses, 2 they lose what they were doing, 3 your direct attacks do a quarter more, 4 every fourth thing they begin comes to nothing, 5 they stare for three seconds, and every Lie near them is true.",
                "Thinking opens them again: standing still for three seconds, or a friend who strikes them. Beasts have three, machines one. The same trick works once in 30 seconds.", 8));
        cards.add(card("Fooling somebody", "Lies", "illusion", "What you paint, fold or leave behind is a Lie. Whoever strikes it, flees from it or steps aside believes it, closes an eye, and for them it is true.",
                "A blast tears it, whoever believes it. " + FoolGrowth.GROWTH.all("lies"), 8));
        cards.add(card("Puppets", "Your puppets", "take_the_threads", "Whoever you hold all threads of is your puppet for good: with its health, its strength, its abilities and its own spirituality. It does not drown, and nothing that works on the mind works on it.",
                FoolGrowth.GROWTH.all("puppets"), 5));
        for (Key key : List.of(new Key("Destiny and the Spirit World", 1, FoolPathway.DESTINY_KEY), new Key("Fooling", 2, FoolPathway.FOOLING_KEY), new Key("Grafting", 3, FoolPathway.GRAFTING_KEY),
                new Key("Shapeshifting", 4, FoolPathway.SHAPES_KEY), new Key("Puppetry", 5, FoolPathway.PUPPETS_KEY), new Key("Miracles and Mysteries", 6, FoolPathway.MYSTERIES_KEY), new Key("History", 7, FoolPathway.HISTORY_KEY)))
            for (AbilityWheel.Entry entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, FoolPathway.DOES.getOrDefault(entry.key(), ""), FoolGrowth.GROWTH.all(entry.key())));
        for (CardsFx.Card one : CardsFx.Card.values()) cards.add(card("The tarot deck", one.title, "card_" + one.id, Deck.says(one), "", 9));
        for (Coin.Question one : Coin.QUESTIONS.values()) cards.add(card("Questions for the coin", one.words(), one.icon(), one.turn() == null ? "The coin only answers." : "From Sequence 6 on you can turn the coin over, and the answer changes.", "", one.from()));
        for (Dreams.Dream one : Dreams.DREAMS.values()) cards.add(card("Dreams", one.name(), "dream_" + one.id(), one.does(), "", 9));
        for (FateFx.Jam one : FateFx.Jam.values()) cards.add(card("Jam Fate", one.title, "jam_" + one.id, JamFate.SAYS.get(one), "", 2));
        for (FateFx.Light one : FateFx.Light.values()) cards.add(card("The Seven Lights", one.title, "light_" + one.id, SevenLights.SAYS.get(one), "", 0));
        for (FateFx.Sentence one : FateFx.Sentence.values()) cards.add(card("Speak the Future", one.words, "say_" + one.id, Sentences.SAYS.get(one), "You can also type it in the chat.", 0));
        for (FoolingFx.Picture one : FoolingFx.Picture.values()) cards.add(card("Illusion", one.title, "paint_" + one.id, Painting.PAINTS.get(one).says(), "", one.from));
        for (FoolingFx.Thought one : FoolingFx.Thought.values()) cards.add(card("False Thought", one.words, "thought_" + one.id, "A creature: " + FalseThought.THOUGHTS.get(one).creature(), "A player: " + FalseThought.THOUGHTS.get(one).player(), 4));
        for (AirBullet.Strength one : AirBullet.STRENGTHS) cards.add(card("Air Bullet", one.name(), "air_bullet", one.says(), "", 5));
        for (ControlFlames.Way one : ControlFlames.WAYS.values()) cards.add(card("Control Flames", one.name(), one.icon(), one.says(), "", one.from()));
        for (SleightOfHand.Trick one : SleightOfHand.TRICKS.values()) cards.add(card("Sleight of Hand", one.name(), one.icon(), one.says(), "", one.from()));
        for (GraftFx.Idea one : GraftFx.Idea.values()) cards.add(card("Ideas you can lend", one.title, "idea_" + one.id, LendAConcept.SAYS.get(one), "", 1));
        for (TakeAFace.Gift one : TakeAFace.GIFTS) cards.add(card("What a face is good for", one.says(), "take_a_face", "From Sequence " + one.from() + " on, with the face of a creature that can do it.", "", one.from()));
        for (FacesFx.Place one : FacesFx.Place.values()) cards.add(card("Change the Place", one.title, "place_" + one.id, ChangeThePlace.PLACES.get(one).says(), "", 0));
        for (ThreadsFx.Order one : ThreadsFx.Order.values()) cards.add(card("Orders", one.title, "order_" + one.id, Orders.ORDERS.get(one).says(), "", one.from));
        for (GiveAnOrder.Word one : GiveAnOrder.WORDS) cards.add(card("One word", one.word(), "one_word", one.says(), "", 0));
        for (ThreadsFx.Old one : ThreadsFx.Old.values()) cards.add(card("Old Threads", one.title, "old_" + one.id, OldThreads.SAYS.get(one), "", 1));
        for (GrantAWish.Want one : GrantAWish.WANTS.values()) if (!one.words().isEmpty()) cards.add(card("What others wish for", one.words(), one.icon(), "Worth " + one.worth() + (one.worth() == 1 ? " Wish." : " Wishes."), "", 2));
        for (MysteriesFx.Wish one : MysteriesFx.Wish.values()) cards.add(card("Make a Wish", one.words, "wish_" + one.id, MakeAWish.WISHES.get(one).says(), "Costs " + one.price + (one.price == 1 ? " Wish." : " Wishes, 1 less from Sequence 1 on.") + (MakeAWish.WISHES.get(one).twists().isEmpty() ? "" : " When it twists: " + MakeAWish.WISHES.get(one).twists()), 2));
        for (MysteriesFx.Miracle one : MysteriesFx.Miracle.values()) cards.add(card("Struck by a Miracle", one.title, "miracle_" + one.id, StruckByAMiracle.MIRACLES.get(one).says(), "", 2));
        for (KingdomFx.Door one : KingdomFx.Door.values()) cards.add(card("Your kingdom", one.title, "door_" + one.id, Kingdom.BEHIND.get(one).says(), "The right one is the only one that throws no shadow. Whoever breaks a door gets everything behind it at once: 80 damage and two closed eyes.", 0));
        for (CallItUp.What one : CallItUp.What.values()) cards.add(card("Call It Up", one.title, "call_" + one.id, one.says, one == CallItUp.What.THING ? "" : "Up to twice as long the more of its kind you have met.", 3));
        for (HistoryFx.Depth one : HistoryFx.Depth.values()) cards.add(card("How deep you can hide", one.title, "fog_" + one.id, HideInTheFog.DEPTHS.get(one).says(), HideInTheFog.DEPTHS.get(one).price() + " a second.", 3));
        for (HistoryFx.Scene one : HistoryFx.Scene.values()) cards.add(card("A Scene from the Past", one.title, "scene_" + one.id, Scenes.SCENES.get(one).says(), "", 2));
        for (Authority one : Authority.values()) cards.add(card("What nobody does without your leave", "The Permission of " + one.title, "permission_" + one.id, FoolPermissions.of(one).text(),
                "32 blocks around you at Sequence 2, 64 at 1, 128 at 0. Nobody stronger than you is bound. /beyonder permission switches it off and on.", one.heldFrom()));
        for (GoodMemory.Kind one : GoodMemory.Kind.values()) cards.add(card("A good memory", one.title, "a_good_memory", "What you remember. The newest first.", "", one.from));
        passive(cards, 9, "a_good_memory", "A good memory", "You remember what lies in which chest, every sign you have read and every place you have been to. It is written in this guide.", "a_good_memory");
        passive(cards, 9, "feeling_for_danger", "Feeling for danger", "Half a second before something hits you, the edge of your screen turns yellow on that side.", "feeling_for_danger");
        passive(cards, 9, "a_spark", "A spark between two fingers", "Touch a candle or a campfire with an empty hand, and it burns. Paper in your hand burns where you put it.", "a_spark");
        passive(cards, 8, "acrobat", "Acrobat", "Two more hearts, a quarter faster on your feet, and you fall 8 blocks without a scratch.", "acrobat");
        passive(cards, 8, "a_face_that_says_nothing", "A face that says nothing", "Nobody can read you: no health, no mood, no Sequence, no thoughts. Only somebody of Sequence 0 can.", "a_face_that_says_nothing");
        passive(cards, 8, "who_is_behind_the_door", "Who is behind the door", "Stand in front of a door or a wall, and you see who is behind it, 4 blocks deep.", "who_is_behind_the_door");
        passive(cards, 7, "the_air_pipe", "The air pipe", "You breathe under water, down to 5 blocks deep.", "the_air_pipe");
        passive(cards, 7, "soft_bones", "Soft bones", "Webs, ropes, chains and cages hold you half as long.", "soft_bones");
        passive(cards, 7, "quick_hands", "Quick hands", "You strike, draw, load and eat a quarter faster, and when you sneak nothing hears your steps.", "quick_hands");
        passive(cards, 6, "you_know_everybody", "You know everybody", "No disguise works on you: look at somebody, and you read who it really is.", "you_know_everybody");
        passive(cards, 4, "half_a_god", "Half a god", "Four more hearts, and a fifth of all damage doesn't get through.", "half_a_god");
        passive(cards, 4, "fifty_heads", "Fifty heads", "Your mind is spread over your worms: fear, sleep, charm and madness last a fifth as long.", "fifty_heads");
        passive(cards, 3, "prayers", "Prayers", "Whoever writes these three lines in the chat is heard by you: " + String.join(" / ", Prayers.LINES) + ". Friends only write your name. You see where they are, and you can send them the thing in your hand, a card, or yourself for 8000.", "prayers");
        passive(cards, 2, "getting_up_from_the_dead", "Getting up from the dead", "You die, and five seconds later you stand up within 32 blocks of your body with half of your health. Four times, and one comes back every Minecraft day.", "getting_up_from_the_dead");
        passive(cards, 2, "everything_grows_back", "Everything grows back", "2% of your health comes back every second, whatever is happening to you.", "everything_grows_back");
        cards.add(card("Passives", "A weak body", "a_weak_body", "Blasts, lightning and storms that hit everything at once do a quarter more to you.", "", 0));
        cards.add(card("Passives", "Careful what you say", "careful_what_you_say", "Small things you mention in the chat simply happen, without a price: rain, sunshine, thunder, flowers, somebody's luck, somebody who should get well, or that you are hungry.", "/beyonder permission switches it off and on.", 0));
        return new AbilityGuide(FoolPathway.PATHWAY, cards);
    }

    private static void passive(List<Card> cards, int sequence, String icon, String name, String does, String grows) { cards.add(card("Passives", name, icon, does, FoolGrowth.GROWTH.all(grows), sequence)); }

    private static Card card(String section, String name, String icon, String summary, String details, int sequence) { return new Card(section, name, FoolPathway.icon(icon), summary, details, sequence, 0, 0, PASSIVE, 0, 0); }
}
