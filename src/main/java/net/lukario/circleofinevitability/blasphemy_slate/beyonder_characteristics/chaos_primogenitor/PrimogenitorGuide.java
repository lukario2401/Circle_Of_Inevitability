package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Card;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.lukario.circleofinevitability.menu.AbilityGuide.Gesture.*;

/**
 * The Chaos Primogenitor Pathway's field guide (/sequence opens it). A wheel entry's summary is its .description(...) hover text; its
 * details are its price in Life and details(key), built from the classes' constants. What belongs to one entry (bottles, words, soils,
 * summons, kinds of Paramita, natures, laws, sins, forms) stands as more cards in the section of its key.
 *
 * A new bottle, summon, nature and kind of Paramita show by themselves: give them their line in bottle(...), nature(...) or land(...),
 * else the card says only what the game says of them. A new key is one line in KEYS, a new entry of a wheel one line in details(...),
 * a new word, soil, law or sin one line in the section of its key, a new passive one line in passives(...).
 */
public final class PrimogenitorGuide {

    /** One key: its section's name, what it is about and its wheel. */
    private record Key(String name, int slot, int sequence, AbilityWheel wheel, String summary) {}

    private static final List<Key> KEYS = List.of(
            new Key("Villain", 1, ChaosPrimogenitor.VILLAIN, ChaosPrimogenitor.VILLAIN_KEY, "Fight dirty. Frighten them first, then everything else on this key hits harder."),
            new Key("Gardener", 2, ChaosPrimogenitor.GARDENER, ChaosPrimogenitor.GARDENER_KEY, "Shears, a scythe and four herbs. Grow them, bottle them, drink or throw them."),
            new Key("Heretic Spellmaster", 3, ChaosPrimogenitor.SPELLMASTER, ChaosPrimogenitor.SPELLMASTER_KEY, "Blood and curses, paid with Life. Make the ground yours before you begin."),
            new Key("Sower", 4, ChaosPrimogenitor.SOWER, ChaosPrimogenitor.SOWER_KEY, "Sow into enemies, friends, trees and the ground. What comes up is your family."),
            new Key("Banshee", 5, ChaosPrimogenitor.BANSHEE, ChaosPrimogenitor.BANSHEE_KEY, "Wings, a scream that kills the cursed, and an egg to come back from."),
            new Key("Madame and Divine Mother", 6, ChaosPrimogenitor.MADAME, ChaosPrimogenitor.MADAME_KEY, "A wilderness of your own, the dead at your side, and later a little god in your arms."),
            new Key("Reality, Life, Original Sin", 7, ChaosPrimogenitor.SUPREME, ChaosPrimogenitor.ORIGIN_KEY, "Only what is real counts, whoever lives owes it to you, and in the end even attacks are born."));

    static final String HOW = "How it works", PASSIVES = "Passives", AGAINST = "Fighting against it";
    /** Cards a player's notes are written on. */
    static final String LIFE = "Life", GROUND = "Your ground", CHILDREN = "Children", CRADLE = "The Cradle keeps them", STAGES = "A seed in an enemy", HEART = "Sown in a friend", CIRCLES = "Captives", GOD = "The little god";
    private static final String RECAST = "Fire your last pick from this wheel without opening it. With no pick yet, the wheel opens.";
    /** What a hover text says about its price when nobody is there to pay it. */
    private static final String NO_PRICE = " Costs 0 Life.";

    private PrimogenitorGuide() {}

    public static AbilityGuide guide() {
        List<Card> cards = new ArrayList<>();
        for (Key key : KEYS) key(cards, key);
        howItWorks(cards);
        for (Key key : KEYS) {
            for (var entry : key.wheel.entries()) cards.add(Card.wheel(key.name, key.slot, SNEAK_WHEEL, entry, entry.description(null).replace(NO_PRICE, ""), life(entry.key()) + details(entry.key())));
            more(cards, key);
        }
        passives(cards);
        against(cards);
        return new AbilityGuide(ChaosPrimogenitor.PATHWAY, cards);
    }

    // =========================
    // What is true for one player
    // =========================

    /** How much Life they have, how large their family is, and what they carry and wear right now. */
    static Notes notes(ServerPlayer player) {
        Notes notes = new Notes();
        if (!ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.VILLAIN)) return notes;
        int cap = PrimogenitorLife.cap(player);
        if (cap > 0) {
            notes.card(LIFE, PrimogenitorLife.amount(player) + " of " + cap);
            notes.headline(HOW, "You have " + PrimogenitorLife.amount(player) + " of " + cap + " Life" + (PrimogenitorLife.growth(player) > 0 ? ", and " + n(PrimogenitorLife.growth(player)) + " more every second" : "") + (PrimogenitorLands.onGround(player) ? ", and you stand on your own ground." : "."));
            if (PrimogenitorLands.onGround(player)) notes.card(GROUND, "You stand on it");
            else notes.missing(GROUND, "Not here");
            notes.card(CIRCLES, PrimogenitorLands.captives(player) + " near you");
        }
        if (PrimogenitorChildren.room(player) > 0) {
            notes.card(CHILDREN, PrimogenitorChildren.taken(player) + " of " + PrimogenitorChildren.room(player));
            notes.card(CRADLE, PrimogenitorChildren.inCradle(player) + " of " + PrimogenitorChildren.cradle(player));
            notes.card(STAGES, PrimogenitorSeeds.out(player) + " of " + PrimogenitorSeeds.room(player) + " out");
        }
        String nature = PrimogenitorConception.nature(player);
        if (nature != null && !nature.isEmpty())
            for (PrimogenitorNatures.Nature one : PrimogenitorNatures.ALL) if (one.id.equals(nature)) notes.card(nameOf(one), "In your arms");
        int form = PrimogenitorForms.current(player);
        if (form != PrimogenitorForms.NONE) notes.card(nameOf(form), "You wear it now");
        return notes;
    }

    /** "0.5, 1, 1.5, 2.5 and 4": the Life that comes by itself, from Sequence 4 to 0. */
    private static String growth() {
        return n(PrimogenitorLife.growthAt(4)) + ", " + n(PrimogenitorLife.growthAt(3)) + ", " + n(PrimogenitorLife.growthAt(2)) + ", " + n(PrimogenitorLife.growthAt(1))
                + " and " + n(PrimogenitorLife.growthAt(0));
    }

    /** "1, 1.5, 2 and 3": ticks in minutes, from Sequence 3 to 0. */
    private static String bySequence(java.util.function.IntUnaryOperator ticks) {
        return n(ticks.applyAsInt(3) / 1200.0) + ", " + n(ticks.applyAsInt(2) / 1200.0) + ", " + n(ticks.applyAsInt(1) / 1200.0) + " and " + n(ticks.applyAsInt(0) / 1200.0);
    }

    private static String nameOf(PrimogenitorNatures.Nature nature) { return "Nature: " + nature.name; }

    private static String nameOf(int form) { return "Form: " + PrimogenitorForms.SHAPES[form].name().replace("the ", ""); }

    // =========================
    // How it works
    // =========================

    private static void howItWorks(List<Card> cards) {
        rule(cards, LIFE, "life", ChaosPrimogenitor.SPELLMASTER, "Your second resource. Wounds you deal fill it. Spells, summons and children empty it.",
                "It holds 60 at Sequence 7, then 90, 120, 160, 200, 260, 340 and 440. A third of the damage your abilities do to something alive flows in, and " + PrimogenitorLife.DEATH + " for whatever dies within "
                        + n(PrimogenitorLife.DEATH_REACH) + " blocks (" + PrimogenitorLife.DEATH_BEYONDER + " for a Beyonder). Golems, the undead, spirits, summons and your children give none. Out of a fight it settles at half, until Sequence 4. From then on it never falls, and grows by itself: "
                        + growth() + " a second at Sequence 4, 3, 2, 1 and 0.");
        rule(cards, "When it is empty", "life_low", ChaosPrimogenitor.SPELLMASTER, "Your blood pays: 1 health for every " + n(PrimogenitorLife.BLOOD_WORTH) + " Life you lack.",
                "It never takes your last " + n(PrimogenitorLife.BLOOD_LEAVES / 2) + " hearts. Then the entry is refused and costs nothing. Only True Resurrection takes no blood. Good ways to fill up: captives, Harvest, Surgery on an enemy, a nest.");
        rule(cards, "Getting stronger", "life_full", ChaosPrimogenitor.VILLAIN, "Every Sequence past the one an ability unlocks at makes it " + pct(ChaosPrimogenitor.GROWTH_PER_SEQUENCE) + " stronger.",
                "This goes for damage and for much of the healing. The numbers in this guide are the ones at the Sequence that unlocks it. Life Burning on yourself adds " + pct(PrimogenitorBlood.SELF_MIGHT - 1) + ". No ability has a cooldown: spirituality and Life are the limit.");
        rule(cards, GROUND, "lands", ChaosPrimogenitor.SPELLMASTER, "The Undying Lands and Paramita are yours. On them key 3 costs no Life and is " + pct(PrimogenitorLands.ON_GROUND - 1) + " stronger.",
                "Away from it key 3 is " + pct(1 - PrimogenitorLands.AWAY) + " weaker until Sequence " + ChaosPrimogenitor.MADAME + ", and Soul Traversal does not work at all. Death Shriek goes to all sides there. Seeds in enemies who stand on it grow twice as fast.");
        rule(cards, STAGES, "seed", ChaosPrimogenitor.SOWER, "Seed, sprout, ripe, born. The fight feeds it: every point of damage its bearer deals or takes is time.",
                "A sprout after " + s(PrimogenitorSeeds.SPROUT) + "s, ripe " + s(PrimogenitorSeeds.RIPE) + "s later, born " + s(PrimogenitorSeeds.BORN) + "s after that for " + n(PrimogenitorSeeds.BORN_DAMAGE) + " damage. 10 damage is worth a second. A sprout takes " + pct(PrimogenitorSeeds.SPROUT_SAPS)
                        + " of its strength, a ripe one " + pct(PrimogenitorSeeds.RIPE_SAPS) + ". If the bearer dies, a sprout is born at once, and a seed leaps to an enemy within " + n(PrimogenitorSeeds.LEAPS) + " blocks. You can have 3 out at Sequence 6, then 4, 6, 8, 10, 16 and 24.");
        rule(cards, "What a seed takes root in", "sprout", ChaosPrimogenitor.SOWER, "Living things. The undead from Sequence " + ChaosPrimogenitor.MADAME + ", golems, spirits and summons from " + ChaosPrimogenitor.SUPREME + ".",
                "Fire of " + n(PrimogenitorSeeds.BURNS_AT) + " damage or more kills a seed that is not ripe yet. Milk takes out any. Nobody carries two, also not of two Primogenitors: whoever sows first has the place.");
        rule(cards, CHILDREN, "child", ChaosPrimogenitor.SOWER, "Whoever is born takes after the one that carried it, and fights for you.",
                pct(PrimogenitorChildren.GROWN_SHARE) + " of its health and damage when grown, at most 40 health at Sequence 6, up to 400 at 0. It is born at " + pct(PrimogenitorChildren.SMALL) + " of that and grown after " + s(PrimogenitorChildren.GROWS)
                        + "s. A player's child has their face. A Beyonder's child casts, " + PrimogenitorChildren.WEAKER + " Sequences weaker. A boss gives " + PrimogenitorChildren.THORNLINGS + " Thornlings instead, which count as one. Room for 2 at Sequence 6, then 3, 4, 6, 8, 12 and 16.");
        rule(cards, "Children eat", "child_small", ChaosPrimogenitor.SOWER, "Every child eats Life: 1 every " + PrimogenitorChildren.EATS_IN + "s, every " + PrimogenitorChildren.SMALL_EATS_IN + "s while it is small.",
                "With an empty pool they eat you: every " + PrimogenitorChildren.BLOOD_IN + "s 1 health for each " + PrimogenitorChildren.BLOOD_FEEDS + " of them. They only eat while you fight, and never your last 2 hearts. When one falls you get " + PrimogenitorChildren.LIFE_BACK + " Life, and see whoever did it through walls for " + s(PrimogenitorChildren.KILLER_SEEN) + "s.");
        rule(cards, CRADLE, "child_cradle", ChaosPrimogenitor.SOWER, "The Cradle is a page with your whole family. Only a child you lay in it stays for good.",
                "Those are there again after your death and after you leave the game. All others are gone when you die or log out. Room for 1 at Sequence 6 and 5, then 2, 3, 4, 6 and 8. On the same page: orders (fight, guard, stay), names, and what is left of your seeds, circles, trees, nests and eggs.");
        rule(cards, "No place left", "ripe", ChaosPrimogenitor.SOWER, "A fruit that opens when you have no room for another child gives " + PrimogenitorSeeds.EMPTY_FRUIT + " Life instead.",
                "It always leaves a nest, too. Second hearts take a place among your seeds. Trees and nests have a count of their own, as many as you can have seeds. Send a child away in the Cradle to make room.");
        rule(cards, "What saves your life", "second_heart", ChaosPrimogenitor.SOWER, "One answer for each killing blow, in this order: a second heart, a child, the egg.",
                "A ripe second heart takes the blow. From Sequence " + ChaosPrimogenitor.MADAME + " you go on in a child nearby. Then the egg of Rebirth. While your Next Universe has just been born, nothing of yours can die at all.");
    }

    // =========================
    // More cards for some keys
    // =========================

    private static void more(List<Card> cards, Key key) {
        switch (key.slot) {
            case 1 -> card(cards, key, "Cowed", "cowed", ChaosPrimogenitor.VILLAIN, "Somebody afraid of you: it does " + pct(1 - PrimogenitorVillain.COWED_DAMAGE) + " less damage to you for " + s(PrimogenitorVillain.COWED_TICKS) + "s.",
                    "A boss gets over it in half the time. Merciless strikes twice as hard, Shakedown needs it, and plants are always on your side from Sequence " + ChaosPrimogenitor.GARDENER + ". Intimidate does it to many at once, a kill with Merciless to everyone who sees it.");
            case 2 -> garden(cards, key);
            case 3 -> spells(cards, key);
            case 4 -> soils(cards, key);
            case 5 -> banshee(cards, key);
            case 6 -> madame(cards, key);
            default -> origin(cards, key);
        }
    }

    private static void garden(List<Card> cards, Key key) {
        card(cards, key, "The herbs", "herb_scorpionwort", ChaosPrimogenitor.GARDENER, "Scorpionwort, Motherwort, Ironbark and Red Poppy. They only grow in your Garden Beds.",
                "Two of a kind make one bottle. Your beds go when you leave the game, the herbs in your bag stay. From Sequence " + ChaosPrimogenitor.SPELLMASTER + " Concoct takes " + PrimogenitorGardener.HERB_IN_LIFE + " Life for each herb you lack.");
        card(cards, key, "Nest", "herb_nest", ChaosPrimogenitor.SOWER, "Left behind by every fruit that opens, by a seed in the ground, and by the Beyonders of this Pathway.",
                "Use it from Sequence " + ChaosPrimogenitor.SPELLMASTER + " for " + Herbs.NEST_LIFE + " Life, or make a Nest Tonic of it.");
        for (Herbs.Bottle bottle : Herbs.BOTTLES)
            card(cards, key, bottle.name(), "bottle_" + bottle.id(), bottle.from(), bottle.text(), "Made with Concoct from " + bottle.needs() + " " + (bottle.herb().equals(Herbs.NEST) ? "nest" : Herbs.herb(bottle.herb()).name())
                    + ". Use it to drink it, sneak and use it to throw it: it breaks " + n(Herbs.RADIUS) + " blocks wide" + (bottle.isGood() ? " and does the same for every friend there." : ".") + bottle(bottle.id()));
    }

    /** What is worth knowing about a bottle besides what stands on it. */
    private static String bottle(String id) {
        return switch (id) {
            case "scorpion_poison" -> " Drinking it puts it on your weapon for " + n(Herbs.POISON_ON_THE_BLADE / 1200.0) + " minutes. Thrown at enemies: Poison II for " + s(Herbs.CLOUD_TICKS) + "s.";
            case "healing_agent" -> " The best answer to a wound that does not close.";
            case "bark_agent" -> " Never before a fight with someone who burns.";
            case "berserk_agent" -> " Drink it just before you strike: the weakness after it is as real as the strength.";
            case "nest_tonic" -> " Good to take before a long fight on foreign ground.";
            default -> "";
        };
    }

    private static void spells(List<Card> cards, Key key) {
        card(cards, key, CIRCLES, "circle", ChaosPrimogenitor.SPELLMASTER, "What stands in your circles feeds the Undying Lands: " + PrimogenitorLands.CAPTIVE_LIFE + " Life a second from each, for up to " + PrimogenitorLands.DRAINED_AFTER + "s.",
                "Then it is empty and falls. Animals, monsters and villagers all count, no boss and no player. Drive them in, or lead them with food. For villagers the village holds a grudge, and its golems come for you.");
        card(cards, key, "Open wounds", "open_wound", ChaosPrimogenitor.SPELLMASTER, "Two of your spells need blood that is already running. Mow and a nosebleed open a wound, and anything else that makes bleed will do.",
                "Blood Spirit draws a spirit out of it, and Life Burning lights it. Heretic Sight shows you who has one. Whoever has no blood has no wound.");
        word(cards, key, "racing_heart", "Racing Heart", "For " + s(PrimogenitorCurses.RACES) + "s it hurts to move.", n(PrimogenitorCurses.RACING) + " damage for every second they moved in. Whoever stands still has nothing from it, and is easy to hit.");
        word(cards, key, "headache", "Headache", "Within " + s(PrimogenitorCurses.ACHES) + "s it breaks their next " + PrimogenitorCurses.BREAKS + " casts or drawn bows.", "The ability does not go off, and is not paid. Cheap ones are good for getting rid of it.");
        word(cards, key, "blurred_eyes", "Blurred Eyes", "They see next to nothing for " + s(PrimogenitorCurses.BLURRED) + "s.", "Mobs lose sight of you as well.");
        word(cards, key, "nosebleed", "Nosebleed", "An open wound for " + s(PrimogenitorCurses.NOSE_BLEEDS) + "s.", "Blood Spirit and Life Burning can use it at once.");
        word(cards, key, "spinning_head", "Spinning Head", "For " + s(PrimogenitorCurses.SPINS) + "s they reel, and " + pct(PrimogenitorCurses.WIDE) + " of their blows go wide.", "Their view sways from side to side, and a mob does not walk straight.");
    }

    private static void word(List<Card> cards, Key key, String id, String name, String summary, String details) {
        card(cards, key, "Word: " + name, "word_" + id, ChaosPrimogenitor.SPELLMASTER, summary, details);
    }

    private static void soils(List<Card> cards, Key key) {
        card(cards, key, HEART, "second_heart", ChaosPrimogenitor.SOWER, "A second heart. Once ripe, it takes the blow that should kill them.",
                "Ripe after " + s(PrimogenitorSeeds.HEART_RIPE) + "s, and gone after " + n(PrimogenitorSeeds.HEART_LASTS / 1200.0) + " minutes. Meanwhile it heals " + n(PrimogenitorSeeds.HEART_HEALS) + " health every " + s(PrimogenitorSeeds.HEART_BEATS) + "s. Look at nobody (sky or far away) and Sow gives it to yourself.");
        card(cards, key, "Sown in a tree", "herb_ironbark", ChaosPrimogenitor.SOWER, "The tree listens. It tells you who comes within " + n(PrimogenitorSeeds.TREE_HEARS) + " blocks.",
                "For " + n(PrimogenitorSeeds.TREE_LASTS / 1200.0) + " minutes. Merge with Wood takes you into it from anywhere in the same world: look in its direction.");
        card(cards, key, "Sown in the ground", "nest", ChaosPrimogenitor.SOWER, "A nest grows there within " + s(PrimogenitorSeeds.NEST_GROWS) + "s. Pick it up.",
                "Plain ground with room above it. The quiet way to nests, between two fights.");
    }

    private static void banshee(List<Card> cards, Key key) {
        card(cards, key, "Three curses", "weakening_" + PrimogenitorBanshee.CURSES, ChaosPrimogenitor.BANSHEE, "Weakening Curse goes on top of itself. Each one is worth " + pct(PrimogenitorBanshee.WEAKENS) + " of their damage and armour.",
                "Under three of them Death Shriek does " + pct(1 + PrimogenitorBanshee.CURSES * PrimogenitorBanshee.PER_CURSE) + " of its damage, and whoever is then below " + pct(PrimogenitorBanshee.DIES_BELOW) + " health dies of it (a player below " + pct(PrimogenitorBanshee.PLAYER_DIES_BELOW)
                        + ", a boss never). Feathers do not miss the cursed, and Paramita pulls them in.");
        for (PrimogenitorSummons.Kind kind : PrimogenitorSummons.KINDS)
            card(cards, key, "Summon: " + kind.name(), "summon_" + kind.id(), kind.from(), kind.text(), "Stays " + s(PrimogenitorSummons.SUMMON_TICKS) + "s. " + PrimogenitorSummons.ONE + " summoning at a time, " + PrimogenitorSummons.TWO + " from Sequence " + ChaosPrimogenitor.MADAME + ", "
                    + PrimogenitorSummons.THREE + " from " + ChaosPrimogenitor.SUPREME + ". It grows with you, eats no Life and does not count as a child.");
    }

    private static void madame(List<Card> cards, Key key) {
        for (PrimogenitorParamita.Kind kind : PrimogenitorParamita.KINDS)
            card(cards, key, "Paramita: " + capital(kind.name().replace("The ", "")), "paramita_" + kind.id(), ChaosPrimogenitor.MADAME, kind.says(), land(kind.id()));
        for (int shape = ChaosPrimogenitor.MADAME; shape >= ChaosPrimogenitor.PRIMOGENITOR; shape--) form(cards, key, shape);
        card(cards, key, GOD, "nature_sun", ChaosPrimogenitor.MOTHER, "Divine Conception takes " + pct(PrimogenitorConception.EATEN) + " of what abilities, shots, fire and bolts do to you, and eats it.",
                n(PrimogenitorConception.FULL) + " damage and it is full. Then you carry it for " + bySequence(PrimogenitorConception::carriedAt) + " minutes at Sequence 3, 2, 1 and 0. What fed it most gives it its nature: the Pathway of whoever struck you counts first, then the kind of damage. Swords, fists, thorns and falls feed nothing. The light waits " + bySequence(PrimogenitorConception::waitsAt)
                        + " minutes for that. When it is not full by then, you get up to half of the Life back.");
        for (PrimogenitorNatures.Nature nature : PrimogenitorNatures.ALL)
            card(cards, key, nameOf(nature), "nature_" + nature.id, ChaosPrimogenitor.MOTHER, "While you carry it: " + nature.gives, nature(nature.id));
    }

    /** Where a kind of Paramita unfolds, and its numbers. */
    private static String land(String id) {
        return switch (id) {
            case "underworld" -> "Unfolds under the ground and in the Nether. Whoever dies in it gets up on your side after " + s(PrimogenitorParamita.GETS_UP_AFTER) + "s, up to " + PrimogenitorParamita.MOST_RISEN + " of them. Your enemies cannot heal in there.";
            case "black_lake" -> "Unfolds at water. Enemies are " + pct((float) -PrimogenitorParamita.WADES) + " slower. Whoever stands still for " + s(PrimogenitorParamita.STILL_TICKS) + "s is dragged under: " + n(PrimogenitorParamita.DRAGGED) + " damage, and held there for a moment. Then it lets them be for " + s(PrimogenitorParamita.LET_BE) + "s.";
            case "eyrie" -> "Unfolds high up. You and your friends fly in it, and every second " + PrimogenitorParamita.FEATHERS + " feathers fall on your enemies for " + n(PrimogenitorParamita.FEATHER) + " each.";
            case "orchard" -> "Unfolds in woods. An egg falls every " + s(PrimogenitorParamita.EGG_EVERY) + "s, and a small beast comes out (" + n(PrimogenitorParamita.BEAST_HEALTH) + " health, " + n(PrimogenitorParamita.BEAST_DAMAGE) + " damage), up to " + PrimogenitorParamita.MOST_BEASTS + ". Friends heal " + n(PrimogenitorParamita.ORCHARD_HEALS) + " a second.";
            case "wilderness" -> "Unfolds everywhere else. " + PrimogenitorParamita.DEAD_EACH + " of the dead get up every " + s(PrimogenitorParamita.DEAD_EVERY) + "s (" + n(PrimogenitorParamita.DEAD_HEALTH) + " health, " + n(PrimogenitorParamita.DEAD_DAMAGE) + " damage), up to " + PrimogenitorParamita.MOST_DEAD
                    + ", and once a knight of " + n(PrimogenitorParamita.KNIGHT_HEALTH) + " health that strikes for " + n(PrimogenitorParamita.KNIGHT_DAMAGE) + ".";
            default -> "Unfolds where the ground suits it.";
        };
    }

    private static void form(List<Card> cards, Key key, int shape) {
        PrimogenitorForms.Shape form = PrimogenitorForms.SHAPES[shape];
        String seeds = "You fly and take " + pct(form.cut()) + " less damage. Every " + s(PrimogenitorForms.SEED_EVERY) + "s a seed falls on the nearest enemy within " + n(PrimogenitorForms.SEED_REACH) + " blocks, for free.";
        String summary = switch (shape) {
            case ChaosPrimogenitor.MADAME, ChaosPrimogenitor.MOTHER -> seeds;
            case ChaosPrimogenitor.SUPREME -> "16 blocks of pale stone. No blow takes more than " + pct(PrimogenitorForms.SUPREME_MOST) + " of your health, and friends within " + n(PrimogenitorForms.COVERS) + " blocks take " + pct(PrimogenitorForms.COVERED_CUT) + " less.";
            case ChaosPrimogenitor.VALLEY_GOD -> "An oak of 40 blocks. Every " + s(PrimogenitorForms.ROOTS_EVERY) + "s roots strike " + PrimogenitorForms.ROOTS_AT_ONCE + " enemies within " + n(PrimogenitorForms.ROOTS_REACH) + " blocks for " + n(PrimogenitorForms.ROOTS_DAMAGE) + ".";
            default -> "Asleep in a shell of stars, you float slowly, and whatever strikes you is born instead of landing.";
        };
        String details = switch (shape) {
            case ChaosPrimogenitor.MADAME -> "Half of her is not there yet.";
            case ChaosPrimogenitor.MOTHER -> "Whatever hits you feeds your little god twice as well.";
            case ChaosPrimogenitor.SUPREME -> "Every step breaks the ground for " + n(PrimogenitorForms.STEP_DAMAGE) + " within " + n(PrimogenitorForms.STEP_REACH) + " blocks. You walk, you do not fly. The body that can be hit is " + n(form.height()) + " blocks tall. Many small blows still hurt: only the size of each one is capped.";
            case ChaosPrimogenitor.VALLEY_GOD -> "You need ground under you, and you do not move. Friends within " + n(PrimogenitorForms.SHADE) + " blocks heal " + n(PrimogenitorForms.SHADE_HEALS) + " a second. Every " + s(PrimogenitorForms.FRUIT_EVERY) + "s a fruit falls and is a child: a wolf, a spider, a polar bear or a panda.";
            default -> "Every " + s(PrimogenitorForms.TURNS_EVERY) + "s you turn over: every enemy within " + n(PrimogenitorForms.TURNS_REACH) + " blocks loses " + pct(PrimogenitorForms.TURN_TAKES) + " of its health (a boss " + pct(PrimogenitorForms.TURN_TAKES_BOSS) + ") and forgets you for " + s(PrimogenitorForms.FORGETS) + "s.";
        };
        cards.add(new Card(key.name, nameOf(shape), PrimogenitorFx.WHEEL + "mythical_form", summary, details + (form.ticks() > 0 ? " It lasts " + s(form.ticks()) + "s." : " It lasts until you end it."), shape, 0, 0, PASSIVE, 0, 0));
    }

    /** What a nature's cry does, and its numbers. */
    private static String nature(String id) {
        return "First Cry: " + switch (id) {
            case "sun" -> "noon for " + s(PrimogenitorNatures.NOON_TICKS) + "s within " + n(PrimogenitorNatures.NOON_REACH) + " blocks. The undead and evil lose " + n(PrimogenitorNatures.NOON_BURNS) + " a second, friends heal " + n(PrimogenitorNatures.NOON_HEALS) + ". Carried, it burns enemies within " + n(PrimogenitorNatures.SUN_NEAR) + " blocks for " + n(PrimogenitorNatures.SUN_BURNS) + " a second.";
            case "storm" -> n(PrimogenitorNatures.LIGHTNING) + " damage to each of the " + PrimogenitorNatures.LIGHTNINGS + " nearest enemies within 32 blocks, as lightning.";
            case "winter" -> "every enemy within 32 blocks takes " + n(PrimogenitorNatures.WINTER) + " and is frozen for " + s(PrimogenitorNatures.FROZEN) + "s.";
            case "night" -> "every enemy within 32 blocks sleeps for " + s(PrimogenitorNatures.SLEEPS) + "s, until somebody strikes it.";
            case "grave" -> "whoever is below " + pct(PrimogenitorNatures.GRAVE_LINE) + " health within 32 blocks dies (a player below " + pct(PrimogenitorNatures.GRAVE_LINE_PLAYERS) + "). The others lose " + pct(PrimogenitorNatures.GRAVE_TAKES) + " of their health, a boss " + pct(PrimogenitorNatures.GRAVE_TAKES_BOSS) + ".";
            case "fate" -> "for you and your friends within " + n(PrimogenitorNatures.FATE_REACH) + " blocks the last " + s(PrimogenitorNatures.FATE_BACK) + "s never happened. All of you are where and how you were, and whoever died in that time lives. Enemies keep what you did to them.";
            case "mind" -> "every enemy within 32 blocks weeps for " + s(PrimogenitorNatures.WEEPS) + "s and can do nothing else.";
            case "war" -> n(PrimogenitorNatures.WAR) + " damage within 32 blocks, and their weapons are gone for " + s(PrimogenitorNatures.WEAPON_GONE) + "s. A player keeps the weapon, but the hand does nothing.";
            case "stars" -> "every enemy within 32 blocks falls up into the sky and comes down again for " + n(PrimogenitorNatures.FALL) + ".";
            default -> "the world does as it says.";
        };
    }

    private static void origin(List<Card> cards, Key key) {
        law(cards, key, "weight", "Weight", "Its weapon is as heavy as it looks.", "Its blows come " + pct((float) PrimogenitorWorld.HEAVY) + " as fast for " + s(PrimogenitorWorld.HEAVY_TICKS) + "s.");
        law(cards, key, "ground", "Ground", "The ground closes around its feet.", "It cannot walk or jump for " + s(PrimogenitorWorld.GROUND_TICKS) + "s. Whoever flies is out of its reach.");
        law(cards, key, "distance", "Distance", "It is suddenly far away.", "It stands " + n(PrimogenitorWorld.AWAY) + " blocks from you. Not a boss, and nobody who cannot be moved.");
        law(cards, key, "air", "Air", "For it there is none.", n(PrimogenitorWorld.AIR_DAMAGE) + " damage a second for " + s(PrimogenitorWorld.AIR_TICKS) + "s, and it cannot run. Only what breathes.");
        law(cards, key, "edges", "Edges", "They are blunt.", "It does " + pct(PrimogenitorWorld.BLUNT) + " less damage for " + s(PrimogenitorWorld.EDGES_TICKS) + "s.");
        law(cards, key, "stone", "Stone", "A spike comes out of the ground.", n(PrimogenitorWorld.SPIKE) + " damage.");
        card(cards, key, "What gets up", "stands_on", ChaosPrimogenitor.SUPREME, "All Things Have Spirit asks what you look at. A block is a giant, a weapon fights, armour closes.",
                "Wood 140 health, 18 damage. Ice 80, 20, and it freezes. Metal 160, 24. Earth 90, 16, and it blinds. Stone 120, 22. " + PrimogenitorReality.GIANTS + " giants at most, " + s(PrimogenitorReality.GIANT_TICKS) + "s each. An enemy's weapon is out of its hand for " + s(PrimogenitorArms.OUT_TICKS) + "s and strikes it. With none, its armour closes for "
                        + s(PrimogenitorArms.CLOSES_TICKS) + "s. Yours, or a friend's, fights beside you for " + s(PrimogenitorArms.LEARNT_TICKS) + "s.");
        sin(cards, key, "body", "The body", "The first two sins.", "Each takes " + pct(PrimogenitorSin.BODY) + " of its health (a boss " + pct(PrimogenitorSin.BODY_BOSS) + "), and it takes " + pct(PrimogenitorSin.BODY_OPEN) + " more damage for every sin so far.");
        sin(cards, key, "mind", "The mind", "From the " + (PrimogenitorSin.MIND_FROM == 3 ? "third" : "next") + " sin on.", "One blow in " + PrimogenitorSin.MIND_ONE_IN + " goes to somebody on its own side within " + n(PrimogenitorSin.OWN_SIDE) + " blocks.");
        sin(cards, key, "spirit", "The spirit", "From the " + (PrimogenitorSin.SPIRIT_FROM == 5 ? "fifth" : "next") + " sin on.", "Whatever it casts costs it " + (PrimogenitorSin.SPIRIT_COST == 2 ? "twice" : n(PrimogenitorSin.SPIRIT_COST) + " times") + " as much. A mob casts only half of the time.");
        sin(cards, key, "all", "All of it", "The " + (PrimogenitorSin.SINS.size() == 7 ? "seventh" : "last") + " sin.", "An ordinary creature is your child from now on, if you have room. Anybody else fights their own side for " + s(PrimogenitorSin.TURNED_TICKS) + "s and begins again at no sin. A boss loses " + pct(PrimogenitorSin.ALL_BOSS) + " of its health.");
    }

    private static void law(List<Card> cards, Key key, String id, String name, String summary, String details) {
        card(cards, key, "Law: " + name, "world_" + id, ChaosPrimogenitor.SUPREME, summary, details + " Part of The World Strikes Back: whoever strikes you meets " + PrimogenitorWorld.LAWS_AT_ONCE + " law every " + s(PrimogenitorWorld.EVERY) + "s, " + PrimogenitorWorld.LAWS_AT_ZERO + " at Sequence 0.");
    }

    private static void sin(List<Card> cards, Key key, String id, String name, String summary, String details) {
        card(cards, key, "Sin: " + name, "sin_" + id, ChaosPrimogenitor.PRIMOGENITOR, summary, details);
    }

    // =========================
    // Passives
    // =========================

    private static void passives(List<Card> cards) {
        passive(cards, "Robust", "merciless", ChaosPrimogenitor.VILLAIN, n(PrimogenitorPassives.ROBUST_HEALTH / 2.0) + " more hearts, and blows push you " + pct((float) PrimogenitorPassives.ROBUST_FOOTING) + " less.", "What you strike by hand hurts " + pct(PrimogenitorPassives.ROBUST_BLOWS - 1) + " more.");
        passive(cards, "Garden tools", "mow", ChaosPrimogenitor.GARDENER, "Shears, hoes, shovels, axes and maces do " + pct(PrimogenitorPassives.TOOL_BLOWS - 1) + " more damage in your hands.", "They still count as your own blows. A good shovel is a weapon now.");
        passive(cards, "Plants know you", "hedge", ChaosPrimogenitor.GARDENER, "Creatures born of plants are Cowed at the sight of you. A Creaking stands still.", "Within " + n(PrimogenitorVillain.PLANTS_SEE) + " blocks. Cactus, berry bushes and thorns do nothing to you either.");
        passive(cards, "Heretic Sight", "evil_word", ChaosPrimogenitor.SPELLMASTER, "Whoever is cursed, sick, has an open wound or a seed within " + n(PrimogenitorPassives.SIGHT) + " blocks shows through walls.", "You are also told what others have laid on you, and who it was.");
        passive(cards, "Green hands", "garden_bed", ChaosPrimogenitor.SOWER, "Crops within " + PrimogenitorPassives.GREEN + " blocks grow by themselves, and animals follow you.", "Sneak, and they stay where they are. An easy way to fill a Magic Circle.");
        passive(cards, "Regeneration", "bestow_life", ChaosPrimogenitor.BANSHEE, "You heal " + n(PrimogenitorPassives.REGENERATES) + " health a second, " + s(PrimogenitorPassives.REGENERATION_WAITS) + "s after the last blow.", "It does not ask how hungry you are.");
        passive(cards, "Beauty", "feathers", ChaosPrimogenitor.BANSHEE, "Villagers ask " + pct((float) PrimogenitorPassives.BEAUTY) + " less.", "It adds to what a Nest Tonic does.");
        passive(cards, "Partial Godhood", "mythical_form", ChaosPrimogenitor.MADAME, n(PrimogenitorPassives.GODHOOD_HEALTH / 2.0) + " more hearts and Resistance I, always.", "Seeds take root in the undead now, and key 3 is no longer weaker away from your ground.");
        passive(cards, "Nothing escapes new life", "new_life_ritual", ChaosPrimogenitor.MADAME, "Whatever is foul on you is shed like a skin after " + PrimogenitorDivinity.SHEDS_AFTER + "s.", "Curses, diseases, bad luck, harmful effects, and being turned into something else. It does not ward anything off, it ends it.");
        passive(cards, "Carried on", "rebirth", ChaosPrimogenitor.MADAME, "Killed, you go on where your child stands, with " + pct(PrimogenitorDivinity.CARRIED_HEALTH) + " of your health. The child is gone.", "A child within " + n(PrimogenitorDivinity.CARRIES) + " blocks, once every " + s(PrimogenitorDivinity.CARRIES_EVERY) + "s. A ripe second heart goes first.");
        passive(cards, "Prayers", "bestow_life", ChaosPrimogenitor.MOTHER, "You hear who prays to the Mother Goddess of Depravity at a Ritual Table within " + n(PrimogenitorDivinity.PRAYER_HEARING) + " blocks.",
                "Answer, and they are healed and cleansed and have a second heart, for " + PrimogenitorDivinity.PRAYER_COST + " spirituality. You get " + PrimogenitorDivinity.PRAYER_LEVELS + " levels and " + PrimogenitorDivinity.PRAYER_LIFE + " Life for it.");
        passive(cards, "The World Strikes Back", "broken_pillar", ChaosPrimogenitor.SUPREME, "Whoever strikes you meets a law of the world. There are " + PrimogenitorWorld.LAWS.size() + ", and each has a card.", "One law every " + s(PrimogenitorWorld.EVERY) + "s for each attacker, " + PrimogenitorWorld.LAWS_AT_ZERO + " at Sequence 0. Which one is chance, but never one that would mean nothing to it.");
        passive(cards, "Hard to be rid of", "all_things_have_spirit", ChaosPrimogenitor.SUPREME, "No blow takes more than " + pct(PrimogenitorDivinity.MOST_OF_A_BLOW) + " of your health.", "Whatever holds, seals or silences you ends after " + s(PrimogenitorDivinity.HOLDS_END) + "s.");
        passive(cards, "Endless", "proliferate", ChaosPrimogenitor.VALLEY_GOD, "When a child of yours kills something alive, the next enemy within " + n(PrimogenitorDivinity.NEXT_ENEMY) + " blocks carries a seed.", "At no cost, as long as you have room for seeds.");
        passive(cards, "The root holds", "paramita", PrimogenitorParamita.ROOTED_FROM, "Your Paramita is " + n(PrimogenitorParamita.WIDE) + " blocks wide to each side and stays for " + s(PrimogenitorParamita.LONG) + "s.", "Before: " + n(PrimogenitorParamita.RADIUS) + " blocks and " + s(PrimogenitorParamita.TICKS) + "s.");
        passive(cards, "Whatever touches you bears", "the_attack_lives", ChaosPrimogenitor.PRIMOGENITOR, "Whoever strikes you carries your seed from that moment.", "Also from afar, and at no cost, as long as you have room for seeds.");
    }

    // =========================
    // How to fight against it
    // =========================

    private static void against(List<Card> cards) {
        foe(cards, "Kill the children first", "order_fight", "They are what it fights with, what it comes back in, and what it feeds its Next Universe.", "It gets " + PrimogenitorChildren.LIFE_BACK + " Life for each and sees you through walls for a while. Strike a child, and a Beyonder mob of this Pathway forgets everything else and comes for you.");
        foe(cards, "Burn the seeds", "sprout", "Fire kills a seed that is not ripe yet. Milk takes out any.", "You have about " + s(PrimogenitorSeeds.SPROUT + PrimogenitorSeeds.RIPE) + "s, less if you hit and are hit a lot. A hit of " + n(PrimogenitorSeeds.BURNS_AT) + " by fire is enough: also your own.");
        foe(cards, "Leave its ground", "lands", "Walk out of the Undying Lands and to the edge of Paramita.", "Until Sequence " + ChaosPrimogenitor.MADAME + " a Spellmaster away from its ground does less than half of what it does on it. Paramita does not hold you: only the way out is " + n(PrimogenitorParamita.RADIUS) + " blocks, " + n(PrimogenitorParamita.WIDE) + " from Sequence " + PrimogenitorParamita.ROOTED_FROM + ".");
        foe(cards, "Bring what is not alive", "order_guard", "Golems, the undead and summons give no Life, and take no seed until very late.", "The undead take one from Sequence " + ChaosPrimogenitor.MADAME + ", golems and spirits from " + ChaosPrimogenitor.SUPREME + ".");
        foe(cards, "Look for the egg", "egg", n(PrimogenitorBanshee.EGG_HEALTH) + " health, somewhere near. Broken, it saves nobody.", "It hatches " + s(PrimogenitorBanshee.HATCHES_IN) + "s after its owner falls. Break it in that time and they are really dead.");
        foe(cards, "Use steel", "nature_war", "Against the Divine Mother swords, fists and falls feed nothing. Fire, bolts and spells do.", "Choose what you feed it: what struck most decides what it cries. From Sequence " + ChaosPrimogenitor.SUPREME + " strike rarely and hard: every blow is answered, no more often than every " + s(PrimogenitorWorld.EVERY) + "s.");
        foe(cards, "Stand behind something", "weakening_3", "Walls stop Death Shriek. The deep breath before it is your warning.", n(PrimogenitorBanshee.SHRIEK_REACH) + " blocks away you are safe. Three Weakening Curses on you mean the next one can kill.");
        foe(cards, "Do no harm", "sin_all", "Original Sin counts harm. Whoever does none is not touched.", "It lasts " + s(PrimogenitorSin.SIN_TICKS) + "s within " + n(PrimogenitorSin.SIN_RADIUS) + " blocks. Wait, or leave. The one thing worth striking at the end is The Next Universe over its head: " + n(PrimogenitorUniverse.HEALTH) + " health.");
    }

    // =========================
    // Entries of the wheels: how each works, besides its hover text
    // =========================

    /** What an entry costs in Life, as a sentence, or "". */
    private static String life(String key) {
        int life = ChaosPrimogenitor.LIFE.getOrDefault(key, 0);
        return life == 0 ? "" : "Also " + life + " Life. ";
    }

    static String details(String key) {
        return switch (key) {
            // Villain
            case "intimidate" -> "Reach " + n(PrimogenitorVillain.INTIMIDATE_RANGE) + " blocks, " + n(PrimogenitorVillain.INTIMIDATE_ANGLE) + " degrees to each side. Cowed for " + s(PrimogenitorVillain.COWED_TICKS) + "s. A mob with less than half of your health runs for " + s(PrimogenitorVillain.RUN_TICKS) + "s.";
            case "merciless" -> n(PrimogenitorVillain.MERCILESS) + " damage, " + n(PrimogenitorVillain.MERCILESS_HARD) + " to someone Cowed. Reach " + n(PrimogenitorVillain.LUNGE) + " blocks: you lunge the rest of the way. Down for " + s(PrimogenitorVillain.DOWN_TICKS) + "s. A kill is seen " + n(PrimogenitorVillain.WITNESSES) + " blocks around.";
            case "human_shield" -> "Reach " + n(PrimogenitorVillain.GRAB) + " blocks, " + s(PrimogenitorVillain.SHIELD_TICKS) + "s. A player tears free after " + s(PrimogenitorVillain.PLAYER_TEARS_FREE) + ". No boss. The throw is free and goes " + n(PrimogenitorVillain.THROWN) + " blocks: " + n(PrimogenitorVillain.THROWN_DAMAGE) + " damage to it and to whoever it lands on. What pierces shields still hits you, and so does what comes from behind.";
            case "shakedown" -> "Reach " + n(PrimogenitorVillain.SHAKEDOWN_RANGE) + " blocks. The same mob or villager pays once a day, a player once a minute. A villager has " + PrimogenitorVillain.EMERALDS_LEAST + " to " + PrimogenitorVillain.EMERALDS_MOST + " emeralds. Intimidate first.";
            case "exit" -> "It needs room behind you, and never drops you off a cliff. The free hit waits for " + s(PrimogenitorVillain.EXIT_BONUS) + "s.";
            // Gardener
            case "prune" -> "Reach " + n(PrimogenitorGardener.PRUNE_RANGE) + " blocks, " + n(PrimogenitorGardener.PRUNE) + " damage. On a friend it does no harm at all. Look at nobody and it does nothing and costs nothing.";
            case "mow" -> n(PrimogenitorGardener.MOW) + " damage within " + n(PrimogenitorGardener.MOW_REACH) + " blocks in front of you. The wounds stay open for " + s(PrimogenitorGardener.MOW_WOUND) + "s, long enough for Blood Spirit and Life Burning.";
            case "garden_bed" -> "Reach " + n(PrimogenitorGardener.BED_RANGE) + " blocks. A menu asks which herb. Walk over it to pick what is ripe: " + PrimogenitorGardener.BED_HERBS + " herbs every " + s(PrimogenitorGardener.BED_RIPENS) + "s. You have 1 bed, 2 from Sequence " + ChaosPrimogenitor.SOWER + ", 3 from " + ChaosPrimogenitor.MADAME + ". One too many, and the oldest goes.";
            case "concoct" -> "It takes " + s(PrimogenitorGardener.CONCOCT_TICKS) + "s. If you could make more than one kind, a menu asks. A herb you lack costs " + PrimogenitorGardener.HERB_IN_LIFE + " Life from Sequence " + ChaosPrimogenitor.SPELLMASTER + ". Nothing stands in for a nest.";
            case "hedge" -> "Up to " + n(PrimogenitorGardener.HEDGE_RANGE) + " blocks away, " + n(PrimogenitorGardener.HEDGE_HEIGHT) + " high. It pricks enemies that touch it for " + n(PrimogenitorGardener.PRICKS) + " a second. One hedge at a time. You can Merge with it.";
            // Heretic Spellmaster
            case "magic_circle" -> "Reach " + n(PrimogenitorLands.CIRCLE_REACH) + " blocks. " + PrimogenitorLands.CIRCLES + " circles of " + PrimogenitorLands.CAPTIVES + " captives, for " + n(PrimogenitorLands.CIRCLE_TICKS / 1200.0) + " minutes or until you leave the game. No bosses. Draw over one of yours to wipe it out, for free.";
            case "undying_lands" -> n(PrimogenitorLands.LANDS_RADIUS) + " blocks for " + s(PrimogenitorLands.LANDS_TICKS) + "s, and " + s(PrimogenitorLands.CAPTIVE_TICKS) + "s more for each captive in a circle within " + n(PrimogenitorLands.CAPTIVES_NEAR) + " blocks. Without captives: " + n(PrimogenitorLands.SMALL_RADIUS) + " blocks for " + s(PrimogenitorLands.SMALL_TICKS)
                    + "s, for " + n(PrimogenitorLands.SMALL_BLOOD) + " health, and you need " + n(PrimogenitorLands.SMALL_BLOOD + PrimogenitorLands.LAST_HEARTS) + ".";
            case "soul_traversal" -> "Reach " + n(PrimogenitorLands.TRAVERSAL_REACH) + " blocks, and it has to stand on your ground too. For " + s(PrimogenitorLands.AMONG_SOULS) + "s nothing reaches you. A friend will do as well as an enemy. Not whoever cannot be moved.";
            case "blood_spirit" -> "Reach " + n(PrimogenitorBlood.REACH) + " blocks. From a wound: " + n(PrimogenitorBlood.WOUND_SPIRIT) + " damage a second for " + s(PrimogenitorBlood.WOUND_TICKS) + "s, " + pct(PrimogenitorBlood.STRONGER) + " more with each hit, up to twice. A body dead for less than " + s(PrimogenitorBlood.FRESH) + "s fights for " + s(PrimogenitorBlood.BODY_TICKS)
                    + "s. Your own double: " + n(PrimogenitorBlood.OWN_SPIRIT) + " damage, " + s(PrimogenitorBlood.OWN_TICKS) + "s, " + PrimogenitorBlood.DOUBLES + " at most. They have " + n(PrimogenitorBlood.FIGURE_HEALTH) + " health, and fire dries them.";
            case "blood_armour" -> pct(PrimogenitorBlood.ARMOUR_CUT) + " off everything while the extra hearts hold. The burst does " + n(PrimogenitorBlood.BURST) + " within " + n(PrimogenitorBlood.BURST_RADIUS) + " blocks, whether it breaks or runs out.";
            case "life_burning" -> n(PrimogenitorBlood.BURNS) + " damage a second for " + s(PrimogenitorBlood.BURN_TICKS) + "s. On yourself: " + s(PrimogenitorBlood.SELF_TICKS) + "s of " + pct(PrimogenitorBlood.SELF_MIGHT - 1) + " more on every ability here, " + pct((float) PrimogenitorBlood.SELF_SPEED) + " faster, and " + n(PrimogenitorBlood.SELF_PRICE) + " health a second. Without an open wound in sight it is always yourself.";
            case "evil_word" -> "Within " + n(PrimogenitorCurses.WORD_RADIUS) + " blocks, " + PrimogenitorCurses.WORD_TARGETS + " enemies at most, the nearest first. Which " + PrimogenitorCurses.WORDS_EACH + " it is chance decides. They have to hear it: the deaf get none. Each word has a card.";
            case "black_flame" -> "Reach " + n(PrimogenitorCurses.FLAME_REACH) + " blocks, " + s(PrimogenitorCurses.FLAME_TICKS) + "s. " + n(PrimogenitorCurses.FLAME) + " damage a second, and each second " + pct(PrimogenitorCurses.EATS) + " less damage and speed, up to " + pct(PrimogenitorCurses.EATS_MOST) + ". The strength comes back " + s(PrimogenitorCurses.FADES) + "s after it goes out. From Sequence "
                    + PrimogenitorCurses.LEAPS_FROM + " a death gives " + PrimogenitorCurses.FLAME_LIFE + " Life and it leaps to " + PrimogenitorCurses.LEAPS_TO + " more.";
            case "new_life_ritual" -> "It takes " + s(PrimogenitorCurses.RITUAL_TICKS) + "s, and nothing reaches whoever is inside. A friend within " + n(PrimogenitorCurses.RITUAL_REACH) + " blocks, or yourself. Harmful effects, bad luck, disease, parasites, marionette threads, marks and seals. It does not heal wounds.";
            case "command_evil" -> "Reach " + n(PrimogenitorCurses.COMMAND_REACH) + " blocks, " + s(PrimogenitorCurses.COMMAND_TICKS) + "s. " + PrimogenitorCurses.COMMANDED + " at once, " + PrimogenitorCurses.COMMANDED_MORE + " from Sequence " + PrimogenitorCurses.MORE_FROM + ". Until Sequence " + PrimogenitorCurses.STRONG_FROM + " only what has " + n(PrimogenitorCurses.ORDINARY_HEALTH)
                    + " health or less, and no blaze, ghast, wither skeleton, magma cube or vex. Never a boss or a Beyonder of a stronger Sequence.";
            // Sower
            case "sow" -> "Reach " + n(PrimogenitorSower.SOW_REACH) + " blocks. It asks what you look at: a friend, an enemy, a tree, the ground. Look at nothing, and the seed goes into yourself. Each has a card.";
            case "harvest" -> "Within " + n(PrimogenitorSower.HARVEST_REACH) + " blocks. Torn out, a seed does " + n(PrimogenitorSower.TORN_SEED) + " damage and gives " + PrimogenitorSower.LIFE_SEED + " Life, a sprout " + n(PrimogenitorSower.TORN_SPROUT) + " and " + PrimogenitorSower.LIFE_SPROUT + ". Hearts in friends, trees and nests are left alone. Good when your Life is low.";
            case "the_cradle" -> "Free. Click a child for its orders. To fight it goes for your enemies, to guard it stays within a few steps of you, to stay it waits where it is. You can open it out of a tree.";
            case "bestow_life" -> "Reach " + n(PrimogenitorBestow.BESTOW_RANGE) + " blocks. " + n(PrimogenitorBestow.BESTOW_HEAL / 2) + " hearts, or " + n(PrimogenitorBestow.BESTOW_BURN) + " damage to the undead. A child is grown at once. Up to " + PrimogenitorBestow.YOUNG_MOST + " animals within " + n(PrimogenitorBestow.YOUNG_REACH) + " blocks have young. Look at nobody and it is for you, and things bloom within " + PrimogenitorBestow.BLOOM_REACH + " blocks.";
            case "surgery" -> "Reach " + n(PrimogenitorBestow.SURGERY_RANGE) + " blocks. If you are struck or it steps away, it was for nothing, and it is paid. Within " + s(PrimogenitorBestow.ORGANLESS_TICKS) + "s a friend who should die stands for " + s(PrimogenitorBestow.STANDS_TICKS) + "s more, and lives if somebody heals them. An enemy loses " + pct(PrimogenitorBestow.LOSS) + " (a boss " + pct(PrimogenitorBestow.LOSS_BOSS) + "), and you get "
                    + PrimogenitorBestow.SURGERY_LIFE + " Life.";
            case "merge_with_wood" -> "Reach " + n(PrimogenitorBestow.MERGE_RANGE) + " blocks to get in, " + n(PrimogenitorBestow.HOP_RANGE) + " from wood to wood, any distance to a tree with your seed. Moving on is free. " + n(PrimogenitorBestow.MERGE_HEAL) + " health a second. Jump, or press again looking elsewhere, to step out: " + pct(PrimogenitorBestow.SHELL_CUT) + " less damage for " + s(PrimogenitorBestow.SHELL_TICKS)
                    + "s. Whoever breaks the block has you.";
            case "teem" -> "Reach " + n(PrimogenitorBestow.TEEM_RANGE) + " blocks, " + s(PrimogenitorBestow.TEEM_TICKS) + "s, " + n(PrimogenitorBestow.TEEM_DAMAGE) + " damage a second. " + n(PrimogenitorBestow.TEEM_RADIUS) + " blocks, " + n(PrimogenitorBestow.TEEM_GROWS) + " more for each death, up to " + n(PrimogenitorBestow.TEEM_MOST) + ". It crawls after them, slower than a man runs.";
            // Banshee
            case "death_shriek" -> n(PrimogenitorBanshee.SHRIEK) + " damage within " + n(PrimogenitorBanshee.SHRIEK_REACH) + " blocks, " + n(PrimogenitorBanshee.SHRIEK_ANGLE) + " degrees to each side, dazed for " + s(PrimogenitorBanshee.DAZES) + "s. On your own ground to all sides, and " + pct(PrimogenitorLands.ON_GROUND - 1) + " stronger. Walls stop it, glass does not: it breaks, and is back after "
                    + s(PrimogenitorBanshee.GLASS_BACK) + "s. Wards and domes lose half of their time.";
            case "weakening_curse" -> "Reach " + n(PrimogenitorBanshee.CURSE_REACH) + " blocks, and " + n(PrimogenitorBanshee.CURSE_RADIUS) + " around the one you look at. " + pct(PrimogenitorBanshee.WEAKENS) + " each, " + s(PrimogenitorBanshee.CURSE_TICKS) + "s, and every new one starts the time again.";
            case "wings" -> "In a fight they are free for " + PrimogenitorBanshee.FREE_SECONDS + "s, then " + PrimogenitorBanshee.WINGS_LIFE + " Life a second, or blood. The gust reaches " + n(PrimogenitorBanshee.GUST) + " blocks. Folding them is free.";
            case "feathers" -> PrimogenitorBanshee.FEATHERS + " of them, " + n(PrimogenitorBanshee.FEATHER) + " damage each, up to " + n(PrimogenitorBanshee.FEATHERS_REACH) + " blocks. Whoever is not cursed can step aside. Curse them first.";
            case "evil_summoning" -> "Up to " + n(PrimogenitorSummons.AIM) + " blocks away, for " + s(PrimogenitorSummons.SUMMON_TICKS) + "s. A menu asks which, and each has a card. When you have no room left, the oldest goes.";
            case "rebirth" -> n(PrimogenitorBanshee.EGG_HEALTH) + " health. It hatches " + s(PrimogenitorBanshee.HATCHES_IN) + "s after the death, with " + pct(PrimogenitorBanshee.REBORN_WITH) + " health, from any distance. One egg for each person: a new one replaces it. Hide it. A friend within " + n(PrimogenitorBanshee.FRIEND_REACH) + " blocks can have one too.";
            // Madame and Divine Mother
            case "paramita" -> n(PrimogenitorParamita.RADIUS) + " blocks for " + s(PrimogenitorParamita.TICKS) + "s, " + n(PrimogenitorParamita.WIDE) + " for " + s(PrimogenitorParamita.LONG) + "s from Sequence " + PrimogenitorParamita.ROOTED_FROM + ". It pulls in from " + n(PrimogenitorParamita.PULL) + " blocks. Who is outside neither sees nor strikes who is inside, but anybody can walk over the edge. When it folds, whoever is still inside stands where they stood before. Each kind has a card.";
            case "carriage" -> "You drive with your eyes, friends get in with a right-click. It does " + n(PrimogenitorCarriage.RUNS_OVER) + " damage to whoever it runs over, floats, climbs walls and saves you from falls. 100 health. Empty for " + s(PrimogenitorCarriage.WAITS) + "s, it drives off.";
            case "pomelo_sago" -> "Within " + n(PrimogenitorMadame.DEW_RADIUS) + " blocks, and it stays where you shook it. " + n(PrimogenitorMadame.DEW_HEAL) + " health a second, and " + pct(PrimogenitorMadame.DEW_SPIRITUALITY) + " of their spirituality in all, for whoever stays in it the whole time. You too.";
            case "resurrection" -> "Up to " + n(PrimogenitorMadame.GRAVE_RANGE) + " blocks away, dead for less than " + n(PrimogenitorMadame.DEAD_FOR / 1200.0) + " minutes. At least " + n(PrimogenitorMadame.LEAST_HEALTH) + " health and " + n(PrimogenitorMadame.LEAST_DAMAGE) + " damage. " + PrimogenitorMadame.SERVANTS + " servants at most, then the oldest lies down. A friend dead for less than "
                    + s(PrimogenitorMadame.FRIEND_DEAD_FOR) + "s comes first, with " + pct(PrimogenitorMadame.FRIEND_HEALTH) + " health.";
            case "mythical_form" -> "Another form for every Sequence, each with a card below. Ending it is free. A death, a relog or another dimension ends it too.";
            case "divine_conception" -> "It eats " + pct(PrimogenitorConception.EATEN) + " of the damage, so you are hurt less while it is hungry. Full after " + n(PrimogenitorConception.FULL) + ". Steel is no food. Choose who strikes you: there are " + PrimogenitorNatures.ALL.size() + " natures, each with a card.";
            case "first_cry" -> "Only while you carry a little god. What happens depends on its nature. Until you do it, you keep what it gives you: do not cry too early.";
            // Reality, Life, Original Sin
            case "broken_pillar" -> "Up to " + n(PrimogenitorReality.PILLAR_REACH) + " blocks away. It falls for " + s(PrimogenitorReality.PILLAR_FALLS) + "s, does " + n(PrimogenitorReality.PILLAR_DAMAGE) + " damage within " + n(PrimogenitorReality.PILLAR_HITS) + " blocks and stands for " + s(PrimogenitorReality.PILLAR_STANDS) + "s. Within " + n(PrimogenitorReality.REAL) + " blocks enemy abilities do "
                    + pct(PrimogenitorReality.ABILITIES) + " of their damage. Steel is as sharp as ever.";
            case "all_things_have_spirit" -> "Reach " + n(PrimogenitorReality.SPIRIT_REACH) + " blocks. An enemy comes before the block behind it, a friend's weapon before anything. Sky: your own weapon. What each becomes stands on the card What gets up.";
            case "proliferate" -> "Within " + n(PrimogenitorValley.REACH) + " blocks, " + s(PrimogenitorTwins.LASTS) + "s. Children, summons, servants, giants. The second ones eat nothing and take no place. On an enemy: " + pct(PrimogenitorValley.GROWS_SHARE) + " of its health a second for " + s(PrimogenitorValley.GROWS) + "s (a boss " + pct(PrimogenitorValley.GROWS_BOSS) + "), slower each second, and in the end a child of yours.";
            case "revoke_life" -> "Within " + n(PrimogenitorValley.REACH) + " blocks. Ordinary creatures, weaker Beyonder mobs and players of Sequence 9 to 5 die. All others lose " + pct(PrimogenitorValley.REVOKED) + " of their health, a boss " + pct(PrimogenitorValley.REVOKED_BOSS) + ".";
            case "true_resurrection" -> "Aim within " + n(PrimogenitorValley.RISEN_REACH) + " blocks, at most " + n(PrimogenitorValley.RISEN_NEAR) + " from where they fell. Full health, and no second set of their things: what they dropped lies where it fell. You need the whole price in your pool.";
            case "another_self" -> "Within " + n(PrimogenitorValley.REACH) + " blocks. For good up to " + n(PrimogenitorValley.FOR_GOOD) + " health, if you have room for a child. Others for " + s(PrimogenitorValley.SELF_TICKS) + "s, a player for " + s(PrimogenitorValley.SELF_PLAYER) + "s. No boss.";
            case "the_attack_lives" -> s(PrimogenitorSin.LIVES_TICKS) + "s. The creatures stay for " + s(PrimogenitorSin.CREATURE_TICKS) + "s, " + PrimogenitorSin.CREATURES + " at most. Falls, poison and what pierces every ward still land.";
            case "original_sin" -> "The field goes with you. One blow, one shot or one cast is one sin, also one that did not land. The sins are " + PrimogenitorSin.SINS.size() + ", and what they do stands on the cards below. Good together with The Attack Lives.";
            case "unborn" -> "Reach " + n(PrimogenitorUnborn.RANGE) + " blocks. " + PrimogenitorUnborn.STEPS + " steps of " + s(PrimogenitorUnborn.STEP_TICKS) + "s, " + pct(PrimogenitorUnborn.WEAKER) + " weaker each, a Beyonder loses a Sequence's abilities each. " + n(PrimogenitorUnborn.BREAKS_AT) + " damage to you, or " + n(PrimogenitorUnborn.AWAY) + " blocks between you, break it off. A player is an egg for " + s(PrimogenitorUnborn.EGG_TICKS)
                    + "s and loses " + pct(PrimogenitorUnborn.PLAYER_LOSES) + " of their health, a boss " + pct(PrimogenitorUnborn.BOSS_LOSES) + ".";
            case "the_next_universe" -> s(PrimogenitorUniverse.GROWS_TICKS) + "s, or when you pick it again. " + n(PrimogenitorUniverse.DAMAGE) + " damage within " + n(PrimogenitorUniverse.REACH) + " blocks, 1 more for every " + PrimogenitorUniverse.FED_FOR_ONE + " fed, up to " + n(PrimogenitorUniverse.DAMAGE_MOST) + ", a boss half. It has " + n(PrimogenitorUniverse.HEALTH) + " health: broken, it takes "
                    + pct(PrimogenitorUniverse.BROKEN_LOSES) + " of yours. Hold sneak and it eats a child and " + PrimogenitorUniverse.LIFE_A_SECOND + " Life each second, never one from the Cradle. Afterwards nothing of yours can die for " + s(PrimogenitorUniverse.NEWBORN_TICKS) + "s.";
            default -> "";
        };
    }

    // =========================
    // Words and numbers
    // =========================

    private static void key(List<Card> cards, Key key) {
        String icon = key.wheel.entries().getFirst().icon();
        cards.add(new Card("Abilities", key.name, icon, "Fire your last " + key.name + " pick.", RECAST, key.sequence, Card.VARIABLE_COST, 0, PRESS, key.slot, 0));
        cards.add(new Card("Sneak", key.name + (key.wheel.showsAsList() ? " List" : " Wheel"), icon, key.summary, key.wheel.entries().size() + " entries. Opening is free; pay the picked entry's cost.", key.sequence, 0, 0, SNEAK, key.slot, 0));
    }

    private static void rule(List<Card> cards, String name, String picture, int sequence, String summary, String details) {
        cards.add(new Card(HOW, name, PrimogenitorFx.SMALL + picture, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    /** One more card in the section of a key: what belongs to one of its entries. */
    private static void card(List<Card> cards, Key key, String name, String picture, int sequence, String summary, String details) {
        cards.add(new Card(key.name, name, PrimogenitorFx.SMALL + picture, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void passive(List<Card> cards, String name, String picture, int sequence, String summary, String details) {
        cards.add(new Card(PASSIVES, name, PrimogenitorFx.WHEEL + picture, summary, details, sequence, 0, 0, PASSIVE, 0, 0));
    }

    private static void foe(List<Card> cards, String name, String picture, String summary, String details) {
        cards.add(new Card(AGAINST, name, PrimogenitorFx.SMALL + picture, summary, details, ChaosPrimogenitor.VILLAIN, 0, 0, PASSIVE, 0, 0));
    }

    private static String capital(String word) { return word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1); }

    static String s(int ticks) { return AbilityGuide.seconds(ticks); }

    /** 3 or 0.8, without the noise of a float. */
    static String n(double value) {
        double round = Math.round(value * 100) / 100.0;
        return round == Math.rint(round) ? Long.toString(Math.round(round)) : Double.toString(round);
    }

    static String pct(float share) { return n(Math.round(share * 1000f) / 10.0) + "%"; }
}
