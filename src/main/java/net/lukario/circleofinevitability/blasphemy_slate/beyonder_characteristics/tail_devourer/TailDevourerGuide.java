package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Tail Devourer Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details come from details(key), built from the classes' constants. The dishes are the tab of Cookbook. What belongs to one entry
 * (spices, pairings, places, forms, rules, courses) stands as more cards in the section of its key.
 *
 * A new taste, dish and form show by themselves. A new key is one line in KEYS, a new passive one line in passives(...), a new
 * entry of a wheel one line in details(...), a new pairing or spice of Season one line in gourmet(...).
 */
public final class TailDevourerGuide {

    /** One key: its section's name, what it is about and its wheel. */
    private record Key(String name, int slot, int sequence, AbilityWheel wheel, String summary) {}

    private static final List<Key> KEYS = List.of(
            new Key("Tramp", 1, TailDevourer.TRAMP, TailDevourer.TRAMP_KEY, "Fight dirty, live anywhere, and find something to eat in every bush."),
            new Key("Glutton", 2, TailDevourer.GLUTTON, TailDevourer.GLUTTON_KEY, "Teeth that go through anything. Every bite heals, feeds and lends you a taste."),
            new Key("Gourmet", 3, TailDevourer.GOURMET, TailDevourer.GOURMET_KEY, "Know what everything is made of, and what goes with it."),
            new Key("Chef", 4, TailDevourer.CHEF, TailDevourer.CHEF_KEY, "Carve, cook and serve. A dish can change somebody for good."),
            new Key("Depriver", 5, TailDevourer.DEPRIVER, TailDevourer.DEPRIVER_KEY, "Swallow what is thrown at you, spit it back stronger, and eat abilities off the living."),
            new Key("Sea Monster and Hydra", 6, TailDevourer.SEA_MONSTER, TailDevourer.HYDRA_KEY, "Swim through the ground, swallow whole creatures, and later strike with nine heads."),
            new Key("Devouring", 7, TailDevourer.ANGEL, TailDevourer.DEVOURING_KEY, "Eat the rules of the world, the ground they stand on, and in the end yourself."));

    static final String HOW = "How it works", TASTES = "Tastes", PASSIVES = "Passives";
    /** Cards a player's notes are written on. */
    static final String STATES = "How hungry you are", APPETITE = "Appetite", ROOM = "Your Stomach", EATEN = "Eaten abilities", MEAL = "Eating a characteristic", HEADS = "Heads", STARVING = "At zero";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";
    private static final String PLAIN_DISH = TailDevourerFx.SMALL + "dish_field";

    private TailDevourerGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        for (Key key : KEYS) key(cards, key);
        howItWorks(cards);
        for (Key key : KEYS) {
            for (var entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, entry.description(null), details(entry.key())));
            more(cards, key);
        }
        for (Tastes.Taste taste : Tastes.all()) cards.add(taste(taste));
        cookbook(cards);
        passives(cards);
        return new AbilityGuide(TailDevourer.PATHWAY, cards);
    }

    /** The tab of Cookbook. A seasoning with the picture of its item shows the dish instead: the guide draws only what is in textures/gui. */
    private static void cookbook(List<Card> cards) {
        List<Card> dishes = new ArrayList<>();
        Cookbook.cards(dishes);
        for (Card card : dishes) cards.add(new Card(card.section(), card.name().replace(": A morsel", ": morsel"), card.icon().contains(":") ? PLAIN_DISH : card.icon(), card.summary(), card.details(),
                card.sequence(), card.baseCost(), card.cooldown(), card.gesture(), card.first(), card.second()));
    }

    /** One of everything a cook can hold: a cut of every kind, a plain field dish of every taste and the signature dishes. For the creative tab. */
    public static List<ItemStack> samples() {
        List<ItemStack> all = new ArrayList<>();
        for (Tastes.Taste taste : Tastes.all()) all.add(Cuts.of(taste, 1));
        for (Cuts.Meat meat : Cuts.FOR_DISHES) all.add(Cuts.ofId(meat.id(), 1));
        for (Tastes.Taste taste : Tastes.all()) all.add(Dishes.field(taste.id(), List.of()));
        for (Signatures.Signature signature : Signatures.all()) all.add(Dishes.signature(signature));
        for (BeyonderDishes.Course course : BeyonderDishes.all()) all.add(Dishes.beyonder(course.pathway()));
        return all;
    }

    // =========================
    // What is true for one player
    // =========================

    /** How hungry they are, what is in them, what they are used to and what they can do with it. Registered beside Cookbook::notes. */
    static Notes notes(ServerPlayer player) {
        Notes notes = new Notes();
        int sequence = TailDevourer.sequenceOf(player), food = player.getFoodData().getFoodLevel(), appetite = TailDevourerHunger.appetite(player);
        String state = capital(TailDevourerHunger.stateOf(player).name());
        notes.card(STATES, state).card(APPETITE, "You have " + appetite);
        notes.headline(HOW, "You are " + state + ": " + food + " of " + TailDevourerHunger.FULL + " food. In a fight you lose a point every "
                + n(TailDevourerHunger.POINT_SECONDS / TailDevourerHunger.pace(player)) + " seconds.");
        notes.card(STARVING, sequence <= TailDevourerHunger.LOSES_NEVER_FROM || appetite < TailDevourerHunger.LOSES_AT ? "Cannot happen to you" : "Can happen to you");

        for (TailDevourerTramp.Place place : TailDevourerTramp.Place.values()) {
            if (TailDevourerTramp.isUsedTo(player, place)) notes.card(nameOf(place), "You are used to it");
            else notes.missing(nameOf(place), "Not yet");
        }
        int room = Stomach.room(player);
        if (room > 0) notes.card(ROOM, Stomach.of(player).size() + " of " + room + " morsels");
        int eaten = Devoured.of(player).size();
        if (eaten > 0 || sequence <= TailDevourer.DEPRIVER) notes.card(EATEN, "You have " + eaten);
        if (Eating.isDigesting(player)) notes.card(MEAL, "Done in " + Devoured.clock(Eating.left(player)));
        if (sequence <= TailDevourer.HYDRA) notes.card(HEADS, Heads.of(player).size() + " of " + Heads.ROOM + ", and your own");
        for (Tastes.Taste taste : Tastes.all()) if (Traits.has(player, taste.gift())) notes.card(nameOf(taste), "Yours right now");
        int form = TailDevourerForms.shapeOf(player);
        if (form != TailDevourerForms.NONE) notes.card(nameOf(TailDevourerForms.SHAPES[form]), "You wear it now");
        return notes;
    }

    private static String nameOf(TailDevourerTramp.Place place) { return "Used to " + place.words; }

    private static String nameOf(Tastes.Taste taste) { return "Taste: " + taste.name(); }

    private static String nameOf(TailDevourerForms.Shape form) { return "Form: " + form.name(); }

    // =========================
    // How it works
    // =========================

    private static void howItWorks(List<Card> cards) {
        rule(cards, STATES, "hunger_ravenous", TailDevourer.TRAMP, "Your food bar is your second resource. A full bar is safe, an empty one is strong.",
                "Sated from " + TailDevourerHunger.SATED_FROM + " food: you heal by yourself, and your Stomach digests twice as fast.\nHungry from " + TailDevourerHunger.HUNGRY_FROM + ": nothing special.\nRavenous from 1: all you do is " + pct(TailDevourerHunger.FURY - 1)
                        + " stronger, your bites and grabs reach " + n(TailDevourerHunger.LONGER) + " blocks further, you can always sprint, and no fear or persuasion takes hold.\nStarving at 0: like Ravenous, but whatever costs food takes your health.");
        rule(cards, "Hunger in a fight", "hunger_hungry", TailDevourer.TRAMP, "In a fight you get hungry fast. Outside of one you keep enough.",
                "A blow between you and an enemy makes it a fight for " + s(TailDevourerHunger.FIGHT) + "s. In it you lose 1 food every " + TailDevourerHunger.POINT_SECONDS + "s. Outside a fight the bar never falls under "
                        + TailDevourerHunger.RESTS_AT + " by itself, so an idle Tail Devourer is Ravenous and ready.");
        rule(cards, "What fills you", "hunger_sated", TailDevourer.TRAMP, "Bites, kills, morsels, dishes and scraps. From Sequence " + TailDevourer.SEA_MONSTER + " plain food does nothing for your bar.",
                "Bite " + n(TailDevourerGlutton.BITE_FOOD) + ", Gnaw " + n(TailDevourerTramp.GNAW_FOOD) + ", a dish " + Dishes.FOOD + ", a digested creature 6, Finish the Plate everything. Plain food keeps its effects from Sequence " + TailDevourer.SEA_MONSTER
                        + ", and Binge still makes extra hearts of it.");
        rule(cards, "Paying in flesh", "hunger_starving", TailDevourer.TRAMP, "What your bar cannot pay, your body pays.",
                "The higher abilities cost " + TailDevourer.FOOD.get("deprive") + " to " + TailDevourer.FOOD.get("the_third_layer") + " food besides their spirituality, once they went off. Each missing point takes half a heart, a whole heart from Sequence " + TailDevourer.SEA_MONSTER
                        + ". It never takes the last half heart.");
        rule(cards, APPETITE, "appetite", TailDevourer.CHEF, "How much of you is somebody else. Every ability and dish you keep for good adds 1.",
                "Every " + TailDevourerHunger.APPETITE_STEP + " points make hunger in a fight " + pct((float) TailDevourerHunger.FASTER) + " faster, up to " + n(TailDevourerHunger.FASTEST) + " times. Let an eaten ability go in The Stomach and its point goes too. There is no other limit to what you keep.");
        rule(cards, STARVING, "hunger_starving", TailDevourer.TRAMP, "With " + TailDevourerHunger.LOSES_AT + " Appetite, never stay at zero food for long. The hunger takes over.",
                "After " + TailDevourerHunger.LOSES_AFTER + "s at 0 food you cannot use abilities or items for " + TailDevourerHunger.LOSES_SECONDS + "s, and bite whatever is nearest within " + n(TailDevourerHunger.MAD_REACH) + " blocks once a second, friends too: "
                        + n(TailDevourerHunger.MAD_BITE) + " damage, half of it heals you, and " + TailDevourerHunger.MAD_FEEDS + " food. It ends sooner if you eat. From Sequence " + TailDevourerHunger.LOSES_NEVER_FROM + " it never happens.");
        rule(cards, ROOM, "morsel_shot", TailDevourer.DEPRIVER, "What you Swallow waits there as morsels. Spit each one, digest it, or cook with it.",
                "Room at Sequence 5 to 0: " + "3, 5, 7, 9, 12, 15" + ". A morsel digests by itself after 60s, 30s while you are Sated. Living creatures dissolve at their own pace. You see them all by your hotbar. A relog or a death empties it.");
        rule(cards, "Eating too much", "morsel_energy", TailDevourer.DEPRIVER, "When there is no room, the oldest morsel goes off inside you.",
                "It hurts you with half of its strength, and the new one takes its place. Look at the row by your hotbar, and Spit or Digest before you Swallow again.");
        morsels(cards);
        rule(cards, EATEN, "morsel_ability", TailDevourer.DEPRIVER, "Abilities you bit out of others stand on your own wheels, on the same key they had.",
                "From a mob it is yours for good, from a player for " + n(TailDevourerDepriver.BORROWED_TICKS / 1200.0) + " minutes, and the player has it back after that. A creature's trick stands on key " + Devoured.TRICK_KEY
                        + ". It costs what it cost its owner. Never the powers of a Sequence 0, a Uniqueness, or an ability that was itself borrowed. A key with an eaten ability opens before its Sequence. Let one go in The Stomach.");
        rule(cards, MEAL, "morsel_seal", TailDevourer.SEA_MONSTER, "Sneak + right-click with a characteristic in your hand and swallow it. What you could never drink, you can eat.",
                "One at a time, digested after " + n(Eating.DIGESTS / 1200.0) + " minutes, for " + TailDevourer.PATHWAY + "s of Sequence " + TailDevourer.SEA_MONSTER + " and stronger. Then choose one of its Pathway's abilities, up to the Sequence of the characteristic. It is yours for good for 1 Appetite, and grows a head. "
                        + "A Uniqueness is too much for any stomach.");
        rule(cards, "Eating an artifact", "eaten_sun_brooch", TailDevourer.SEA_MONSTER, "Sealed Artifacts can be eaten the same way. The artifact is gone, its power is yours.",
                "Sun Brooch: Purification (" + Eating.BROOCH_COST + "), light burns evil and undead within 6 blocks and clears poison and wither from you.\nMonocle: its long gaze (" + Eating.MONOCLE_COST
                        + ").\nCreeping Hunger and others that store abilities: every ability in it.\nEach costs 1 Appetite. You are asked first.");
        rule(cards, HEADS, "head", TailDevourer.SEA_MONSTER, "Every characteristic you eat grows a head: " + Heads.ROOM + " at most, and your own makes nine.",
                "It wears its Pathway's colour and holds the ability you chose. They show from Sequence " + TailDevourer.HYDRA + ". A new one asks which old one gives way, and you keep that one's ability. Heads of the Hanged Man, Demoness, Red Priest and Chaos Mist are delicacies: "
                        + pct(TailDevourerHydra.DELICACY - 1) + " more damage. When you are killed, one falls off as a characteristic, all of them if another Tail Devourer did it.");
        rule(cards, "Heads take the blow", "head_fallen", TailDevourer.HYDRA, "What would kill you takes your youngest head instead.",
                "Once every " + s(TailDevourerHydra.FALLS_EVERY) + "s. You keep at least " + pct(TailDevourerHydra.LEAST_LEFT) + " of your health. For " + s(Heads.TWINS) + "s two heads grow from the stump, and Nine Strikes hits twice there, each for " + pct(TailDevourerHydra.TWIN)
                        + ". After " + n(Heads.REGROWS / 1200.0) + " minutes it is whole again. A new characteristic heals all of them at once.");
        rule(cards, "Growth", "head_own", TailDevourer.TRAMP, "Your powers grow as you advance, and nothing here has a cooldown.",
                "Damage in points is " + pct(TailDevourer.GROWTH_PER_SEQUENCE) + " higher for each Sequence past the one the ability unlocks at. Being Ravenous multiplies on top. Shares of health do not grow. Spirituality, food and room in your Stomach are your only limits.");
        rule(cards, "Holds", "morsel_creature", TailDevourer.TRAMP, "Stuns, sleep and other holds are shorter on the great.",
                "Bosses " + pct(Spells.BOSS_HOLD) + " as long, players " + pct(Spells.PLAYER_HOLD) + ". What takes a share of health takes a much smaller one from a boss.");
    }

    /** Every kind of morsel: what goes in, what comes out, and what it is worth digested. */
    private static void morsels(List<Card> cards) {
        rule(cards, "Morsel: a shot", "morsel_shot", TailDevourer.DEPRIVER, "Arrows, bullets, fireballs, wind charges and bolts.",
                "Spat: the same shot, " + n(Morsels.STRONGER) + " times as strong. Digested: 1 food.");
        rule(cards, "Morsel: energy", "morsel_energy", TailDevourer.DEPRIVER, "Flames, lightning, sonic booms, blasts and beams.",
                "Spat: a bolt of the same element for what it would have done, " + n(Morsels.STRONGER) + " times, bursting " + n(Morsels.BLAST) + " blocks wide. Digested: 3 food and 3% spirituality. Fire and lightning are seasonings too.");
        rule(cards, "Morsel: an ability", "morsel_ability", TailDevourer.DEPRIVER, "An ability that was aimed at you and reached your open mouth.",
                "Spat: you cast it, once, for free. Digested: 3 food and 5% spirituality. Every ability of the mod can be swallowed.");
        rule(cards, "Morsel: corruption", "morsel_corruption", TailDevourer.DEPRIVER, "All that Eat Corruption drew out of somebody.",
                "Spat: whoever it hits gets all of it. Digested: 2 food and 2 hearts, though Rot stays with you if it was digested before Sequence " + TailDevourer.JUICES + ". Cooked: the dish never wears off.");
        rule(cards, "Morsel: a creature", "morsel_creature", TailDevourer.SEA_MONSTER, "Somebody you Swallowed Whole. It dissolves inside.",
                "Spat: it flies up to " + n(Morsels.THROWN) + " blocks and hurts itself and whoever it hits by the health it had left, up to " + n(Morsels.THROWN_MOST) + ". Digested: 6 food, 4 hearts and its taste.");
        rule(cards, "Morsel: a seal", "morsel_seal", TailDevourer.HYDRA, "A ward, dome, wall, field or domain you ate.",
                "Spat: it stands again for " + s(Seals.STANDS) + "s as yours, against your enemies. A ward or dome stops shots and takes " + pct(Seals.SHELTERS) + " off damage, a field does " + n(Seals.FIELD_DAMAGE) + " a second, a hold holds for " + s(Seals.SEALS)
                        + "s. Digested: 6 food and 10% spirituality.");
        rule(cards, "Morsel: a rule", "morsel_rule", TailDevourer.ANGEL, "A rule of the world, or later a concept, that nobody else has now.",
                "Spat: served back, once, and the world has it again. Digest leaves it alone. When its time in your Stomach is up it is digested: the world waits twice as long for it, and it cannot be served any more.");
        rule(cards, "Morsel: a place", "morsel_place", TailDevourer.JUICES, "A whole piece of ground with everything that stood on it.",
                "Spat: it falls on the enemy, " + n(Morsels.PLACE_DAMAGE) + " damage within " + n(Morsels.PLACE_RADIUS) + " blocks. Digested: your food bar and your health are full.");
    }

    private static void rule(List<Card> cards, String name, String picture, int sequence, String summary, String details) {
        cards.add(new Card(HOW, name, TailDevourerFx.SMALL + picture, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    // =========================
    // More cards for some keys
    // =========================

    private static void more(List<Card> cards, Key key) {
        switch (key.slot) {
            case 1 -> places(cards);
            case 3 -> gourmet(cards);
            case 6 -> forms(cards);
            case 7 -> devouring(cards);
            default -> {}
        }
    }

    private static void places(List<Card> cards) {
        for (TailDevourerTramp.Place place : TailDevourerTramp.Place.values()) {
            cards.add(new Card("Tramp", nameOf(place), TailDevourerFx.WHEEL + "adapt", switch (place) {
                case WATER -> "You breathe three times as long and swim 40% faster.";
                case HEAT -> "Fire on you burns half as long. Magma and campfires do nothing.";
                case COLD -> "Powder snow and frost do nothing to you.";
                case HEIGHTS -> "You fall 4 blocks further unhurt.";
                case DARK -> "You see in the dark.";
            }, "Adapt here: " + switch (place) {
                case WATER -> "in water.";
                case HEAT -> "in a hot land, in the Nether, on magma or while you burn.";
                case COLD -> "in a snowy land, in snow or while you freeze.";
                case HEIGHTS -> "beside a drop of " + TailDevourerTramp.DROP + " blocks, or " + TailDevourerTramp.MOUNTAIN + " blocks above the sea.";
                case DARK -> "where the light is " + TailDevourerTramp.DARK_LIGHT + " or less.";
            } + " It outlives your death.", TailDevourer.TRAMP, TailDevourerTramp.ADAPT_COST, 0, SNEAK_WHEEL, 1, 0));
        }
    }

    private static void gourmet(List<Card> cards) {
        String lasts = " It lasts " + s(TailDevourerGourmet.SEASON_TICKS) + "s. A new pinch takes the place of the old one.";
        spice(cards, "Salt", "salt", "The undead and spirits.", "They cannot heal." + lasts);
        spice(cards, "Pepper", "pepper", "Everyone nothing else fits. Best on a caster.", "It sneezes every " + s(TailDevourerGourmet.SNEEZE_EVERY) + "s, and each sneeze breaks off whatever it is casting." + lasts);
        spice(cards, "Ice", "ice", "What burns: blazes, ghasts, Red Priests, or anyone on fire.", pct((float) -TailDevourerGourmet.ICE_SLOW) + " slower, and its fire does nothing." + lasts);
        spice(cards, "Chili", "chili", "What is cold or wet.", "It burns for " + n(TailDevourerGourmet.CHILI_DAMAGE) + " a second, and water does not put it out. It counts as fire for Pairing." + lasts);
        spice(cards, "Vinegar", "vinegar", "Armour of 12 or more, and golems.", "Its armour is worth half." + lasts);
        pairing(cards, "Fire and wet, or fire and cold", "Steam: " + n(Pairings.STEAM) + " damage within " + n(Pairings.STEAM_RADIUS) + " blocks, and blind for " + s(Pairings.STEAM_BLIND) + "s.", "Season with chili what is wet or cold, or use Flamb\u00e9 on it.");
        pairing(cards, "Fire and poison", "Fumes: everyone within " + n(Pairings.FUMES_RADIUS) + " blocks is poisoned as well.", "The fire is used up, the poison stays. For at least " + s(Pairings.FUMES_LEAST) + "s.");
        pairing(cards, "Poison and bleeding", "They drain " + pct(Pairings.DRAIN) + " of its health over " + Pairings.DRAIN_SECONDS + "s.", "A boss " + pct(Pairings.DRAIN_BOSS) + ".");
        pairing(cards, "Slow and weak", "It falls asleep for " + s(Pairings.SLEEP_TICKS) + "s.", "Belch makes them weak, a Dirty Blow to the knee makes them slow.");
        pairing(cards, "Blind and afraid", "It turns on its own side for " + s(Pairings.TURNED_TICKS) + "s.", "On somebody of its own within " + n(Pairings.OWN_SIDE) + " blocks. A player, or one who is alone, misses half of their blows instead.");
        pairing(cards, "Any other two", n(Pairings.PLAIN) + " damage for each harmful effect it has.", "Both effects are used up.");
        pairing(cards, "On a friend", "Two good effects go up a level for " + s(Pairings.FRIEND_TICKS) + "s.", "The two that last longest. Effects without levels, like Night Vision, do not count.");
        cards.add(new Card("Gourmet", "What they remember", TailDevourerFx.WHEEL + "taste_of_memory", "Every creature knows a place, and you can taste it.",
                "Pillagers an outpost, vindicators and evokers a mansion, drowned and squid a wreck, dolphins treasure, guardians a monument, blazes a fortress, piglins a bastion, endermen a stronghold, wardens an ancient city, breezes trial chambers, "
                        + "witches a hut, husks a pyramid, spiders and creepers a mineshaft. All others know the nearest village, in the Nether a fortress or bastion, in the End a city.",
                TailDevourer.GOURMET, TailDevourerGourmet.MEMORY_COST, 0, SNEAK_WHEEL, 3, 0));
    }

    private static void spice(List<Card> cards, String name, String id, String summary, String details) {
        cards.add(new Card("Gourmet", "Season: " + name, TailDevourerFx.SMALL + "spice_" + id, "For: " + Character.toLowerCase(summary.charAt(0)) + summary.substring(1), details,
                TailDevourer.GOURMET, TailDevourerGourmet.SEASON_COST, 0, SNEAK_WHEEL, 3, 0));
    }

    private static void pairing(List<Card> cards, String name, String summary, String details) {
        cards.add(new Card("Gourmet", name, TailDevourerFx.WHEEL + "pairing", summary, "Pairing. " + details, TailDevourer.GOURMET, TailDevourerGourmet.PAIRING_COST, 0, SNEAK_WHEEL, 3, 0));
    }

    private static void forms(List<Card> cards) {
        for (int sequence = TailDevourer.SEA_MONSTER; sequence >= TailDevourer.TAIL_DEVOURER; sequence--) {
            TailDevourerForms.Shape form = TailDevourerForms.SHAPES[sequence];
            cards.add(new Card("Sea Monster and Hydra", nameOf(form), TailDevourerFx.WHEEL + "mythical_form", does(sequence),
                    "Your Mythical Form at Sequence " + sequence + ". It lasts " + (form.ticks() > 0 ? s(form.ticks()) + "s" : "until you end it") + " and takes " + pct(form.cut()) + " off all damage."
                            + (form.size() > 1 ? " You are " + times(form.size()) + " as large and reach " + n(form.reach()) + " blocks further." : "") + also(sequence),
                    sequence, TailDevourerForms.FORM_COST, 0, SNEAK_WHEEL, 6, 0));
        }
    }

    private static String does(int sequence) {
        return switch (sequence) {
            case TailDevourer.TAIL_DEVOURER -> "The wine-red serpent of vortexes, a ring of flesh around you. Again and again it eats you, and gives back more.";
            case TailDevourer.JUICES -> "Flowing liquid with no shape, in every colour of oil. Blows by hand and shots sink into you.";
            case TailDevourer.ANGEL -> "A silhouette against the sky, full of vortexes. You fly, and everything falls toward you.";
            case TailDevourer.HYDRA -> "All of your heads, on necks of their own. They strike by themselves.";
            default -> "You swim through the ground like water. Only your fin shows.";
        };
    }

    private static String also(int sequence) {
        return switch (sequence) {
            case TailDevourer.TAIL_DEVOURER -> " Every " + s(TailDevourerForms.RING_EVERY) + "s the ring closes: it eats " + pct(TailDevourerForms.RING_EATS) + " of your health, gives back " + pct(TailDevourerForms.RING_GIVES) + ", and takes " + pct(TailDevourerForms.RING_TAKES)
                    + " from every enemy within " + n(TailDevourerForms.RING) + " blocks, " + pct(TailDevourerForms.RING_TAKES_BOSS) + " from a boss.";
            case TailDevourer.JUICES -> " What sinks in is worth 1 food, at most once a second. Abilities still hurt.";
            case TailDevourer.ANGEL -> " Enemies within " + n(TailDevourerForms.DRAWS) + " blocks are drawn in, and shots end " + n(TailDevourerForms.SHOTS_END) + " blocks away from you.";
            case TailDevourer.HYDRA -> " Every " + s(TailDevourerForms.HEAD_EVERY) + "s one head strikes an enemy within " + n(TailDevourerForms.HEAD_REACH) + " blocks, at " + pct(TailDevourerForms.HEAD_STRENGTH) + " of what it does in Nine Strikes.";
            default -> " Sneak to dive. Whoever you pass within " + n(TailDevourerForms.PASSES) + " blocks takes " + n(TailDevourerForms.PASS_BITE) + " damage once a second, and gives 1 food. From inside the ground you feel enemies within " + n(TailDevourerForms.FEELS)
                    + " blocks. At the end your food bar is empty.";
        };
    }

    /** The rules, the concepts and the courses. */
    private static void devouring(List<Card> cards) {
        for (EatenRule rule : TailDevourerRules.ALL) {
            cards.add(new Card("Devouring", (rule.concept ? "Concept: " : "Rule: ") + rule.name, rule.icon(), "Eaten: " + rule.eaten, "Served back, once: " + rule.back,
                    rule.sequence(), TailDevourerRules.RULE_COST, 0, SNEAK_WHEEL, 7, 0));
        }
        for (int i = 0; i < COURSES.size(); i++) {
            cards.add(new Card("Devouring", "Course " + (i + 1) + " of 6", TailDevourerFx.WHEEL + "the_third_layer", COURSES.get(i), course(i + 1), TailDevourer.TAIL_DEVOURER, TailDevourerThirdLayer.LAYER_COST, 0, SNEAK_WHEEL, 7, 0));
        }
    }

    /** What each course is about, in the order of TailDevourerThirdLayer.COURSES. */
    private static final List<String> COURSES = List.of("Emotions and memories are eaten.", "Spirit and consciousness are eaten.", "Flesh and blood are eaten.", "Night and day are eaten.", "Good and evil, order and disaster are eaten.", "The rules of the world are eaten, and the ground with them.");

    private static String course(int course) {
        return switch (course) {
            case 1 -> "Every blessing on your enemies is gone. Mobs forget whom they were fighting for " + s(TailDevourerThirdLayer.FORGETS) + "s.";
            case 2 -> "An enemy player's spirituality is gone. All of them stand empty for " + s(TailDevourerThirdLayer.EMPTY) + "s.";
            case 3 -> pct(TailDevourerThirdLayer.FLESH) + " of their health, " + pct(TailDevourerThirdLayer.FLESH_BOSS) + " of a boss. You are healed for all of it.";
            case 4 -> "It is night for " + s(TailDevourerThirdLayer.COURSE_TICKS * 2) + "s, and they see nothing. You do.";
            case 5 -> "Every domain, rule, dome, wall, field and ward of theirs ends, and what was conjured is gone.";
            default -> "The ground within " + n(TailDevourerThirdLayer.GROUND_RADIUS) + " blocks is gone. Whoever is under " + pct(TailDevourerDevouring.DIGESTS_UNDER) + " health is digested, all others take " + n(TailDevourerThirdLayer.WORLD) + " damage, a boss loses " + pct(TailDevourerThirdLayer.WORLD_BOSS) + ".";
        };
    }

    // =========================
    // Tastes and passives
    // =========================

    private static Card taste(Tastes.Taste taste) {
        String from = taste.creatures().stream().map(type -> type.getDescription().getString().toLowerCase(Locale.ROOT)).collect(Collectors.joining(", "));
        return new Card(TASTES, nameOf(taste), TailDevourerFx.SMALL + "taste_" + taste.id(), taste.gift().text,
                "From: " + from + (taste.id().equals("livestock") ? " and every other animal" : "") + ".\nBite one and it is yours for " + s(TailDevourerGlutton.TASTE_TICKS) + "s, without an aftertaste. Eat its dish and it is yours for "
                        + n(Dishes.FIELD_TICKS / 1200.0) + " minutes or longer.\n" + (taste.aftertaste() == null ? "No aftertaste." : "Aftertaste of the dish: " + taste.aftertaste().text),
                TailDevourer.GLUTTON, 0, 0, PASSIVE, 0, 0);
    }

    private static void passives(List<Card> cards) {
        passive(cards, "Iron Stomach", "scrounge", TailDevourer.TRAMP, "Raw, rotten and poisonous food is just food to you.", "Rotten flesh, raw chicken, spider eyes, poisonous potatoes, pufferfish: none of it makes you sick. Belch keeps count of it for " + s(TailDevourerGlutton.FOUL_TICKS) + "s. A potion is no food and works as ever.");
        passive(cards, "One Desire", "hungry_look", TailDevourer.TRAMP, "There is room for one feeling in you. Fear lasts half as long and persuasion works half as well.", "The Resonance of an Everlasting sinks in half as deep. While you are Ravenous neither fear nor persuasion takes hold at all.");
        passive(cards, "Strong Teeth", "crunch", TailDevourer.GLUTTON, "2 more hearts. Sneak + right-click to eat bones, coal, iron, gold and diamonds.",
                "Each for " + s(TailDevourerPassives.TEETH_TICKS) + "s: a bone 1 more heart, coal or charcoal your blows burn for " + n(TailDevourerPassives.COAL_BURNS_SECONDS) + "s, iron " + n(TailDevourerPassives.IRON_ARMOUR) + " armour, gold 2 extra hearts, a diamond " + n(TailDevourerPassives.DIAMOND_ARMOUR) + " armour. All five work together.");
        passive(cards, "Refined Palate", "read_the_menu", TailDevourer.GOURMET, "Food fills you " + pct(TailDevourerPassives.PALATE) + " more, and dishes last " + pct(Dishes.PALATE - 1) + " longer on you.", "Only the food counts, not the bites. From Sequence " + TailDevourer.SEA_MONSTER + " plain food no longer fills you, but dishes do.");
        passive(cards, "Leftovers", "carve", TailDevourer.GOURMET, "One kill in " + Cuts.ONE_KILL_IN + " leaves a cut of the creature.", "Any kill of yours, if the creature has a taste. Carve always gives " + Cuts.CARVED + ", Finish the Plate 1. Summoned and built bodies leave none. Cuts are for the Field Kitchen.");
        passive(cards, "Knife Skills", "carve", TailDevourer.CHEF, "You know where the joints are. " + pct(1 - TailDevourerPassives.ARMOUR_LEFT) + " of all armour does not count against you.", "For everything you do that armour would stop, abilities too.");
        passive(cards, "Sense of Danger", "swallow", TailDevourer.DEPRIVER, "The most dangerous enemy within " + n(TailDevourerPassives.DANGER) + " blocks glows for you, through walls.", "Over its head stands its worst ability: the one Deprive would take. The strongest Beyonder comes first, then whoever is after you.");
        passive(cards, "Partial Godhood", "breach", TailDevourer.SEA_MONSTER, "4 more hearts, and water is your home.", "You never run out of breath, swim 80% faster and walk through water as over land. Plain food no longer fills you.");
        passive(cards, "Nothing Lives in Me", "digest", TailDevourer.SEA_MONSTER, "A parasite, a planted Secret or a disease is food after " + s(TailDevourerPassives.DIGESTS_GUESTS) + "s.", "Each one feeds you " + n(TailDevourerPassives.GUEST_FEEDS) + ". An Amon in you is thrown out.");
        passive(cards, "Prayers", "serve", TailDevourer.HYDRA, "You hear prayers to the Primordial Hunger from " + n(TailDevourerPassives.PRAYER_HEARING) + " blocks away, and may answer.",
                "You pay " + TailDevourerPassives.PRAYER_COST + " spirituality and get " + TailDevourerPassives.PRAYER_LEVELS + " of their levels and " + n(TailDevourerPassives.PRAYER_FEEDS) + " food. They are fed, what is foul on them is gone, and they have some creature's taste for " + n(TailDevourerPassives.PRAYER_GIFT / 1200.0) + " minutes.");
        passive(cards, "Crumbs", "the_vortex", TailDevourer.ANGEL, "Shots and energy of less than " + n(TailDevourerPassives.CRUMB) + " damage vanish within " + n(TailDevourerPassives.CRUMBS_WITHIN) + " blocks of you.", "Each feeds you 1. What is heavier you must Swallow.");
        passive(cards, "Cleanser", "chaos_gastric_juices", TailDevourer.JUICES, "Corruption, disease, curses and poison on you are gone after " + s(TailDevourerPassives.CLEANSED_AFTER) + "s.", "Everything Eat Corruption could draw out of you. So a morsel of Corruption leaves nothing behind in you either.");
        passive(cards, "Nothing Is Left", "devour_the_place", TailDevourer.JUICES, "What you kill leaves nothing, unless you want it to.", "No body to raise, no ghost, no second life, and nothing that would save them at the last moment.");
        passive(cards, "Everything Comes to You", "convergence", TailDevourer.TAIL_DEVOURER, "Whenever chance decides between you and an enemy, it is rolled twice and you get the better one.", "For every ability of the mod that asks the shared dice, on both sides: what might miss you misses more often, what might hit them hits.");
    }

    private static void passive(List<Card> cards, String name, String picture, int sequence, String summary, String details) {
        cards.add(new Card(PASSIVES, name, TailDevourerFx.WHEEL + picture, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    // =========================
    // Entries of the wheels: how each works, besides its hover text
    // =========================

    static String details(String key) {
        String food = TailDevourer.FOOD.containsKey(key) ? "Also " + TailDevourer.FOOD.get(key) + " food. " : "";
        return food + switch (key) {
            // Tramp
            case "dirty_blow" -> "Leaps " + n(TailDevourerTramp.BLOW_LEAP) + " blocks. " + n(TailDevourerTramp.BLOW) + " damage, " + n(TailDevourerTramp.EMPTY_HANDS) + " more with empty hands. 1: slow for " + s(TailDevourerTramp.KNEE_TICKS) + "s. 2: blind for " + s(TailDevourerTramp.SAND_TICKS) + "s. 3: "
                    + n(TailDevourerTramp.HEADBUTT) + " damage and stunned for " + s(TailDevourerTramp.STUNNED) + "s. Wait more than " + s(TailDevourerTramp.IN_A_ROW) + "s and it begins again with the knee.";
            case "hungry_look" -> "Reach " + n(TailDevourerTramp.LOOK_RANGE) + " blocks. Small is " + n(TailDevourerTramp.SMALL_HEALTH) + " health or less, or no taller than " + n(TailDevourerTramp.SMALL_HEIGHT) + " block. It runs for " + s(TailDevourerTramp.LOOK_FLEE) + "s. The " + pct(TailDevourerTramp.LOOK_BONUS) + " counts for everything you do to it.";
            case "adapt" -> "Stay within " + n(TailDevourerTramp.ADAPT_STRAY) + " blocks. The five places have cards below. When you get used to one too many, you lose the oldest. It outlives your death.";
            case "scrounge" -> "Reach " + n(TailDevourerTramp.SCROUNGE_REACH) + " blocks. Barrels, chests, composters, cauldrons, bushes, leaves, crops, sand, clay, gravel, dirt and snow. One search in " + TailDevourerTramp.INGREDIENT_ONE_IN + " also finds a kitchen ingredient. A spot is 2 blocks wide. What is really in the barrel stays there.";
            case "gnaw" -> "Not with a full bar. It cannot kill you. Good before something that costs food, bad while Ravenous is what you want.";
            // Glutton
            case "bite" -> n(TailDevourerGlutton.BITE) + " damage, leaps " + n(TailDevourerGlutton.BITE_LEAP) + " blocks, " + n(TailDevourerGlutton.BITE_FOOD) + " food. The tastes have a tab of their own. Whoever bites the sick catches it, until nothing lives in you at Sequence " + TailDevourer.SEA_MONSTER + ".";
            case "crunch" -> "What it held it has back after " + s(TailDevourerGlutton.CRUNCH_TICKS / 2) + "s, and a boss or a player sooner. Whoever holds nothing and wears nothing is not worth it. Blocks up to the hardness of obsidian, and they drop like mined ones.";
            case "finish_the_plate" -> "The body is gone, and it drops what it would have dropped. From Sequence " + TailDevourer.GOURMET + " it always leaves a cut. Nobody of a stronger Sequence than yours.";
            case "binge" -> "One thing every " + n(TailDevourerGlutton.BINGE_EVERY / 20.0) + "s, up to " + n(TailDevourerGlutton.BINGE_HEARTS / 2) + " extra hearts. It never touches golden apples, golden carrots, chorus fruit, honey, stews, dishes or cuts. From Sequence " + TailDevourer.SEA_MONSTER + " all of it becomes hearts.";
            case "belch" -> n(TailDevourerGlutton.BELCH_RANGE) + " blocks. " + n(TailDevourerGlutton.BELCH) + " damage, " + n(TailDevourerGlutton.BELCH_FOUL) + " more for each foul thing you ate, up to " + TailDevourerGlutton.FOUL_MOST + ". Sick for " + s(TailDevourerGlutton.SICK_TICKS)
                    + "s. Rotten flesh makes weak, spider eyes and pufferfish poison, raw chicken makes hungry. Eat some first.";
            // Gourmet
            case "read_the_menu" -> "Reach " + n(TailDevourerGourmet.MENU_RANGE) + " blocks. The " + pct(TailDevourerGourmet.READ_BONUS) + " stay for " + s(TailDevourerGourmet.READ_TICKS) + "s after your last look. On the card: health, what hurts it most, the spice it needs, its taste, the dishes it belongs in, and a Beyonder's Pathway and Sequence.";
            case "taste_of_memory" -> "Within " + s(Memories.LASTS) + "s of the bite or kill. A Beyonder tells its Pathway, Sequence, every ability and whom it serves. An ordinary creature tells the way and how far, to about 10 blocks. What each remembers stands on a card below.";
            case "season" -> "Reach " + n(TailDevourerGourmet.SEASON_RANGE) + " blocks, " + s(TailDevourerGourmet.SEASON_TICKS) + "s. You need no spice in your bag: the right one comes by itself, and the five have cards below. What is Seasoned takes double from Flamb\u00e9.";
            case "pairing" -> "Reach " + n(TailDevourerGourmet.PAIRING_RANGE) + " blocks. Both effects are used up. Any effect counts, also one a friend put there. The pairs have cards below, and Season already gives you one of the two.";
            case "send_it_back" -> "Reach " + n(TailDevourerGourmet.BACK_RANGE) + " blocks. Poison and other effects, fire, frost, bleeding, corrosion, blindness, fear, bad luck and seasoning. They go on for as long as they had left on you.";
            // Chef
            case "field_kitchen" -> "Within " + n(TailDevourerChef.KITCHEN_RANGE) + " blocks. Right-click it to cook, look inside from up to " + n(Kitchen.REACH) + " blocks. A field dish needs one cut and up to " + Dishes.SPICES_MOST + " seasonings, a signature dish the things on its card, a Beyonder dish a whole characteristic. All are in the Cookbook.";
            case "carve" -> n(TailDevourerChef.CUT_DAMAGE) + " damage a cut, one every " + n(TailDevourerChef.CUT_EVERY / 20.0) + "s, " + n(TailDevourerChef.CARVE_RANGE) + " blocks. Stay close, or the rest miss. Shots within " + n(TailDevourerChef.SPLITS_WITHIN) + " blocks fall in two halves.";
            case "flambe" -> n(TailDevourerChef.FLAMBE_DAMAGE) + " damage within " + n(TailDevourerChef.FLAMBE_RANGE) + " blocks, and they burn for " + n(TailDevourerChef.FLAMBE_BURNS) + "s. " + times(TailDevourerChef.FLAMBE_SEASONED).replaceFirst("^t", "T") + " the damage on the Seasoned. Afterwards they burn, so a Pairing is ready.";
            case "serve" -> "Reach " + n(TailDevourerChef.SERVE_RANGE) + " blocks. It takes the first field dish that wears off. A dish that would stay for good is never served by accident: eat it by hand, or give it to your friend.";
            case "cocktail" -> "Up to " + n(TailDevourerChef.COCKTAIL_RANGE) + " blocks, and it breaks " + n(TailDevourerChef.COCKTAIL_RADIUS) + " wide. Friends have the dish for as long as if they had eaten it, enemies the aftertaste for a tenth of the time. With a Fermented Spider Eye in it there is only the aftertaste.";
            case "bait" -> "Up to " + n(TailDevourerChef.BAIT_RANGE) + " blocks away. It calls mobs within " + n(TailDevourerChef.BAIT_REACH) + ", but no bosses and no players. The first to eat has Poison II for " + s(TailDevourerChef.BAIT_POISON) + "s, the undead Wither instead.";
            // Depriver
            case "swallow" -> "Pay once, and whatever arrives in those " + s(TailDevourerDepriver.SWALLOW_TICKS) + "s goes in, as long as you have room. You may walk and turn. A melee blow still lands. The kinds of morsels have cards under " + HOW + ".";
            case "spit" -> "Reach " + n(Morsels.SPIT_RANGE) + " blocks. Shots and energy " + n(Morsels.STRONGER) + " times as strong, and " + pct(TailDevourerHunger.FURY - 1) + " more while you are Ravenous. Choose another morsel in The Stomach: it is spat for the same price.";
            case "deprive" -> "Reach " + n(TailDevourerDepriver.RANGE) + " blocks. 1 ability, 2 from Sequence " + TailDevourer.SEA_MONSTER + ", 3 from " + TailDevourer.HYDRA + ". Nobody stronger than you; from Sequence " + TailDevourer.SEA_MONSTER + " also one Sequence above. Bite, and choose which one to keep. Without a bite they all go back. "
                    + "Creatures without a Pathway have tricks: a creeper its blast, an enderman its step.";
            case "eat_corruption" -> "Reach " + n(TailDevourerDepriver.RANGE) + " blocks, yourself if you look at nobody. Everything foul counts: poison, wither, disease, curses, Corruption, Rot and more. Then spit it at somebody who deserves it.";
            case "digest" -> "Free. It pays best when your bar is low. Creatures and rules stay. For a seal you get 6 food and a tenth of your spirituality, for a place a full bar.";
            case "the_stomach" -> "Free. Click a morsel to spit it for " + TailDevourerDepriver.SPIT_COST + ". Right-click an eaten ability to let it go: 1 Appetite less. Dishes and heads are listed as well.";
            // Sea Monster and Hydra
            case "maelstrom" -> n(TailDevourerSeaMonster.MAELSTROM_RADIUS) + " blocks wide, " + n(TailDevourerSeaMonster.MAELSTROM_IN_SEA) + " in water. " + n(TailDevourerSeaMonster.MAELSTROM) + " damage a second, " + n(TailDevourerSeaMonster.MAELSTROM_MOUTH) + " at your mouth. It moves with you. Each one digested gives "
                    + n(TailDevourerSeaMonster.MAELSTROM_FOOD) + " food and " + n(TailDevourerSeaMonster.MAELSTROM_HEALS / 2) + " heart.";
            case "swallow_whole" -> "Reach " + n(TailDevourerSeaMonster.WHOLE_RANGE) + " blocks. No bosses, and it needs room. It loses " + n(TailDevourerSeaMonster.DISSOLVES) + " and " + pct(TailDevourerSeaMonster.DISSOLVES_SHARE) + " of its health a second. A player is out after " + s(TailDevourerSeaMonster.PLAYER_INSIDE)
                    + "s, or after " + n(TailDevourerSeaMonster.CUTS_FREE) + " damage to you from inside.";
            case "breach" -> n(TailDevourerSeaMonster.BREACH) + " damage within " + n(TailDevourerSeaMonster.BREACH_RADIUS) + " blocks, and they fly 4 blocks high. Nothing reaches you on the way, and no wall stops you. It works as an escape too.";
            case "mythical_form" -> "Another form for every Sequence, each with a card below. Its damage cut works on top of your armour. A death, a relog or another dimension ends it. Ending it is free.";
            case "devour_the_seal" -> "Reach " + n(TailDevourerHydra.SEAL_RANGE) + " blocks, and yours or a friend's is never eaten. Wards, domes, walls, laid fields, prisons, Bans, Songs, creeds and more, up to " + n(Seals.LARGEST) + " blocks wide when it stands again. With nothing standing there: a stun, a root, a silence or a sleep on your friend.";
            case "nine_strikes" -> "Reach " + n(TailDevourerHydra.NINE_RANGE) + " blocks. Your own head " + n(TailDevourerHydra.OWN_HEAD) + " damage. Others cast their ability at " + pct(TailDevourerHydra.CASTS_AT) + ", or breathe for " + n(TailDevourerHydra.BREATH) + " if it cannot be cast like that. With fewer enemies than heads, every further head on the same one does half.";
            // Devouring
            case "eat_a_rule" -> "Opening the menu is free. " + n(TailDevourerRules.RADIUS) + " blocks round the spot you look at, up to " + n(TailDevourerRules.RANGE) + " away. It comes back after 1 minute at Sequence " + TailDevourer.ANGEL + ", 2 at " + TailDevourer.JUICES + ", 3 at " + TailDevourer.TAIL_DEVOURER
                    + ". You can hold several rules, one morsel each. Spit serves it back and ends it. Digested after its minute in the Stomach, it stays away twice as long, but you cannot serve it any more. Your death gives everything back.";
            case "the_vortex" -> "A cone of " + n(TailDevourerDevouring.VORTEX_ANGLE) + " degrees to each side, and it follows your eyes. You walk slowly. At your mouth ordinary creatures are gone, others lose " + pct(TailDevourerDevouring.VORTEX_SHARE) + " of their health a second, players "
                    + pct(TailDevourerDevouring.VORTEX_PLAYER) + ", bosses " + pct(TailDevourerDevouring.VORTEX_BOSS) + ". Walls between you hide them. Each second of eating gives " + n(TailDevourerDevouring.VORTEX_FEEDS) + " food, each shot 1. Pick it again to shut your mouth.";
            case "devour_the_place" -> "Up to " + n(TailDevourerDevouring.PLACE_RANGE) + " blocks away, " + n(TailDevourerDevouring.PLACE_RADIUS) + " blocks to each side. " + n(TailDevourerDevouring.PLACE) + " damage, and whoever is under " + pct(TailDevourerDevouring.DIGESTS_UNDER)
                    + " health is digested, but no boss and nobody stronger than you. Chests stay. The place lies in your Stomach as a morsel: throw it at somebody.";
            case "chaos_gastric_juices" -> "It stays where you poured it. Each second " + pct(TailDevourerDevouring.JUICES_SHARE) + " of their health, a boss " + pct(TailDevourerDevouring.JUICES_BOSS) + ", and one good effect, then extra hearts and wards, then " + pct(TailDevourerDevouring.ARMOUR_EACH)
                    + " of their armour, up to " + pct(TailDevourerDevouring.ARMOUR_MOST) + ". What is foul on you and your friends dissolves too. No ghost, no body and no second life for what dies in it.";
            case "digest_your_own_mind" -> "Each second " + n(TailDevourerDevouring.MIND_BITE) + " damage to every enemy you see within " + n(TailDevourerDevouring.MIND_REACH) + " blocks. " + pct(TailDevourerDevouring.MIND_HEALS) + " of it heals you, and you get up to "
                    + n(TailDevourerDevouring.MIND_FEEDS_MOST) + " food. No fear, sleep, madness, voice, hold or harmful effect. It frees you from whatever holds you as you cast it. You can walk and strike by hand.";
            case "convergence" -> "You choose the spot, up to " + n(TailDevourerZero.CONVERGENCE_RANGE) + " blocks away. " + pct(TailDevourerZero.ONE_BODY) + " of what is done to one is done to the others, up to " + TailDevourerZero.BODIES
                    + " of them, the nearest first. No root and no wall keeps anyone: they come out on the other side. Bosses that cannot be moved stay. Items and experience in there come to you.";
            case "hunger" -> "Mobs that are not stronger than you hunt the nearest other. A player's bar is empty after " + TailDevourerZero.EMPTIES_IN + "s, and no Saturation helps. The starving lose " + n(TailDevourerZero.STARVES) + " a second and give you "
                    + n(TailDevourerZero.STARVED_FEEDS) + " food and half a heart. Whoever eats or bites something has " + s(TailDevourerZero.FED) + "s of peace. Another " + TailDevourer.PATHWAY + " knows this already.";
            case "swallow_your_own_tail" -> "Each morsel, harmful effect, head and blow that struck the ring (up to " + TailDevourerZero.STRUCK_MOST + ") bursts out for " + n(TailDevourerZero.BURST) + " damage within 24 blocks. Then: full health, all heads, an empty Stomach. The first time each day 1 more heart for good, up to "
                    + TailDevourerZero.HEARTS_MOST + ". It starts by itself when a blow would kill you and no head can fall, once every " + n(TailDevourerZero.BY_ITSELF_EVERY / 1200.0) + " minutes.";
            case "the_third_layer" -> n(TailDevourerThirdLayer.RADIUS) + " blocks around where you open it, a course every " + s(TailDevourerThirdLayer.COURSE_TICKS) + "s, each with a card below. Everyone inside reads which one is next. You may walk and fight, and only your death stops it. The price can kill you: "
                    + "Swallow Your Own Tail during the sixth course, and it costs you nothing.";
            default -> "";
        };
    }

    // =========================
    // Words and numbers
    // =========================

    private static void key(List<Card> cards, Key key) {
        String icon = key.wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", key.name, icon, "Fire your last " + key.name + " pick.", RECAST, key.sequence, Card.VARIABLE_COST, 0, PRESS, key.slot, 0));
        cards.add(new Card("Sneak", key.name + (key.wheel.showsAsList() ? " List" : " Wheel"), icon, key.summary,
                key.wheel.entries().size() + " entries, and the abilities you ate from others that were on this key. Opening is free; pay the picked entry's cost.", key.sequence, 0, 0, SNEAK, key.slot, 0));
    }

    private static String capital(String word) { return word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT); }

    static String s(int ticks) { return AbilityGuide.seconds(ticks); }

    /** 3 or 0.8, without the noise of a float. */
    static String n(double value) {
        double round = Math.round(value * 100) / 100.0;
        return round == Math.rint(round) ? Long.toString(Math.round(round)) : Double.toString(round);
    }

    private static String times(double value) { return value == 2 ? "twice" : n(value) + " times"; }

    static String pct(float share) { return n(Math.round(share * 1000f) / 10.0) + "%"; }
}
