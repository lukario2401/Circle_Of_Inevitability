package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Black Emperor Pathway: everybody keeps to the rules, and you are the only one who has read them. Not the Duke Of Entropy, which is the
 * old pathway of that name, and not the crown (item/artifacts/BlackEmperor). Keys 1 (Lawyer 9), 2 (Barbarian 8), 3 (Briber 7),
 * 4 (Baron of Corruption 6), 5 (Mentor of Disorder 5), 6 (Earl of the Fallen 4, Frenzied Mage 3) and 7 (Duke of Entropy 2, Prince of Abolition 1, Black Emperor 0).
 *
 *   DisorderMeter, EntropyMeter    the two meters anybody can have (a new stage of Entropy: EntropyMeter.stage)
 *   Misfires                       what goes wrong at which Disorder (a new misfire: Misfires.add)
 *   Loopholes, OnGuard             what a misfire leaves behind, and why the same trick does not work twice in a row
 *   Lawyer, Turns, Timing          key 1; whose turn it is; when somebody is about to strike
 *   Barbarian, Trial               key 2; the ring of Trial by Combat
 *   Briber, Bribes, Wishes         key 3; what a bribe does (a new bribe: Bribes.KINDS); who likes what (a new wish: Wishes.add)
 *   Distortions                    key 4: Distort (a new way to distort: Distortions.add)
 *   TwistedWords, Doors, Baron     key 4: what is heard (a new pair of words: TwistedWords.add), what is closed, and the rest
 *   Mentor, Burdens                key 5; what Wrong Address can pass on (one more: Burdens.add)
 *   Frenzy                         key 5: its seven uses (one more: Frenzy.USES) and the die (one more side: Frenzy.side)
 *   Exploits                       key 6: what there is to get more out of (one more: Exploits.add)
 *   Magnify                        key 6: every deed that can be magnified
 *   Moods, OldLaws                 key 6: Bestow (one more state of mind: Moods.add), Demarcate (one more law: OldLaws.add)
 *   Forms, Rank                    key 6: the Mythical Forms; Have a Seat and Stature
 *   Ruin                           key 7: Let It Fall Apart, Twist the Rule, To the Moon
 *   Definitions, Bonds             key 7: Define (one more: Definitions.add), Strike It Out (one more line: Bonds.add)
 *   WorldTwists, Autocracy         key 7: Distort the World (one more: WorldTwists.add), One Rule for Everyone and Out of All Order
 *   LawPairs                       key 7: Order Hell (one more pair of laws: LawPairs.add)
 *   Mausoleums, Resurrection       key 7: the nine buildings, and what they are for; Oddities (one more: Oddities.add)
 *   BlackEmperorMobs, -Guide       the creatures of this Pathway; what /beyonder guide says
 *   Lent                           what goes on working for whoever wears the crown (item/artifacts/BlackEmperor)
 *   Strata, Demigod                what one has from Sequence 4 without doing anything
 *   WorldLaw, WorldLoopholes       the loopholes in the world's law, each with its switch in the config
 *   Standing                       weight: how much more somebody is than somebody else
 *   BlackEmperorPassives           what one has without doing anything
 *   BlackEmperorEvents             everything that listens to the world
 *   BlackEmperorModels             all the pictures
 *
 * To add an ability: write its cast (it returns AbilityWheel.Result), add an .entry(...) with a .description(...) below and draw its icon in
 * tools/model_gen/black_emperor_icons.py. More than six entries turn a wheel into a list by itself. Guide: docs/pathways/black_emperor/BLACK_EMPEROR.md.
 */
public final class BlackEmperorPathway {

    public static final String PATHWAY = "Black Emperor";
    /** Tarnished gold, the Pathway's colour. */
    public static final int GOLD = 0xFF9C7A2E;

    static final int LAWYER = 9, BARBARIAN = 8, BRIBER = 7, BARON = 6, MENTOR = 5, EARL = 4, MAGE = 3, DUKE = 2, PRINCE = 1, EMPEROR = 0;
    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    static final AbilityWheel LAWYER_KEY = wheel("black_emperor_lawyer", "Lawyer")
            .entry("cross_examine", icon("cross_examine"), "Cross-Examine", LAWYER, LowSequenceCosts.SEQ9_LIGHT, 0, Magnify.word(Lawyer::crossExamine, true))
            .description("Keep looking at an enemy for a second. You see their Disorder, Entropy and loopholes for a minute, and plant a seed of Disorder.")
            .entry("objection", icon("objection"), "Objection!", LAWYER, LowSequenceCosts.SEQ9_NORMAL, 0, Magnify.word(Lawyer::objection, false))
            .description("Say it in the half second before an enemy near you strikes, shoots or casts: their move is lost and a loophole opens. Said at any other time, you are the one who is speechless.")
            .entry("precedent", icon("precedent"), "Precedent", LAWYER, LowSequenceCosts.SEQ9_NORMAL, 0, Magnify.word(Lawyer::precedent, false))
            .description(player -> "Your next blow within 8 seconds is as hard as the hardest you took in the last 10. Now: "
                    + Math.round(Lawyer.hardest(player)) + " of at most " + Math.round(Lawyer.cap(player)) + ".")
            .entry("after_you", icon("after_you"), "After You", LAWYER, LowSequenceCosts.SEQ9_HEAVY, 0, Magnify.word(Lawyer::afterYou, false))
            .description("For 12 seconds you and one enemy take turns, and they go first. Nobody can strike, shoot or cast out of turn. Objection! always may.")
            .costBy((player, cost) -> Lawyer.callsAll(player) ? Lawyer.QUEUE_COST : cost)
            .entry("reasonable_doubt", icon("reasonable_doubt"), "Reasonable Doubt", LAWYER, LowSequenceCosts.SEQ9_LIGHT, 0, Magnify.word(Lawyer::reasonableDoubt, true))
            .description("Were you even there? A creature forgets you and goes for whoever else struck it, or stands and thinks. A player cannot pick you for 4 seconds.");

    static final AbilityWheel BARBARIAN_KEY = wheel("black_emperor_barbarian", "Barbarian")
            .entry("head_on", icon("head_on"), "Head-On", BARBARIAN, 50, 0, Barbarian::headOn)
            .description("Run 10 blocks straight ahead: 8 damage and a push to everyone in the way. Blows from the front do half meanwhile. From Sequence 6 also through glass, leaves, fences and wooden doors.")
            .entry("thrown_out", icon("thrown_out"), "Thrown Out", BARBARIAN, 60, 0, Barbarian::thrownOut)
            .description("Take hold of somebody within 3 blocks and throw them 10 blocks to where you look. 8 damage to them, and to whoever they hit.")
            .entry("break_it_down", icon("break_it_down"), "Break It Down", BARBARIAN, 60, 0, Barbarian::breakItDown)
            .description("One blow for 12. Shields are gone for 5 seconds, conjured walls take three times as much, a locked door flies open, and whoever stands behind it takes 10.")
            .entry("contempt", icon("contempt"), "Contempt", BARBARIAN, 70, 0, Barbarian::contempt)
            .description("For 6 seconds nothing slows, holds, pushes, frightens or charms you, and every blow you take makes your next one a quarter stronger, up to double. You do not block and do not heal.")
            .entry("trial_by_combat", icon("trial_by_combat"), "Trial by Combat", BARBARIAN, 90, 0, Trial::call)
            .description("A ring around you and one enemy for 15 seconds. Whoever did less damage takes the difference once more, up to 20, and the winner heals as much. Whoever leaves has lost.");

    static final AbilityWheel BRIBER_KEY = briberWheel();

    private static AbilityWheel briberWheel() {
        AbilityWheel wheel = wheel("black_emperor_briber", "Briber");
        for (Bribes.Kind kind : Bribes.KINDS)
            wheel.entry(kind.id(), icon(kind.id()), kind.name(), BRIBER, kind.cost(), 0, (player, sl) -> Briber.give(player, sl, kind)).description(kind.description());
        return wheel
                .entry("one_hand_washes_the_other", icon("one_hand_washes_the_other"), "One Hand Washes the Other", BRIBER, 250, 0, Briber::oneHandWashesTheOther)
                .description("For 10 seconds every blow meant for you lands on somebody you have bought within 16 blocks. Each takes one, and another only after a new gift.")
                .entry("everyone_has_a_price", icon("everyone_has_a_price"), "Everyone Has a Price", BRIBER, 300, 0, Briber::everyoneHasAPrice)
                .description(player -> "One gift goes from hand to hand to everyone within 6 blocks. It carries " + Briber.last(player).name() + ", the bribe you used last, for half the time.");
    }

    static final AbilityWheel BARON_KEY = wheel("black_emperor_distortion", "Distortion")
            .entry("turn_it_aside", icon("turn_it_aside"), "Turn It Aside", BARON, 700, 0, (player, sl) -> Baron.turnItAside(player, sl))
            .description("The next 3 attacks on you within 10 seconds become something else: a shot flies on to one of its own side, a blow is only a push, an ability lands beside you. From 10 Disorder on it goes straight back to them.")
            .entry("distort", icon("distort"), "Distort", BARON, 800, 0, Distortions::distort)
            .description("A misfire now, and for 4 seconds in all they do. Their Disorder decides how: from 0 it fails and they walk where you look, from 5 it strikes their neighbour or themselves, from 10 something else comes out, from 15 they turn on themselves.")
            .costBy(Baron::costOnBought)
            .entry("twist_its_words", icon("twist_its_words"), "Twist Its Words", BARON, 800, 0, TwistedWords::twist)
            .description("Servants, summoned creatures and raids hear \"protect him\" and guard you for 10 seconds. A pack scatters, and none helps another. A few words in a player's chat arrive as their opposite.")
            .costBy(Baron::costOnBought)
            .entry("open_and_shut", icon("open_and_shut"), "Open and Shut", BARON, 900, 0, Doors::openAndShut)
            .description(player -> "Look at an open door: it shuts, and the room behind it is sealed for a minute for everyone but you. Look at anything closed, a door, a dome, a cage: it stands open for 5 seconds."
                    + (isBlackEmperor(player, EARL) ? " With no door in sight a wall closes in thin air." : "") + (isBlackEmperor(player, 1) ? " While sneaking, 32 blocks around you are cut off from the world." : ""))
            .entry("pass_it_on", icon("pass_it_on"), "Pass It On", BARON, 700, 0, Baron::passItOn)
            .description("Half of one enemy's Disorder is copied to up to 3 others within 8 blocks of it.")
            .costBy(Baron::costOnBought)
            .entry("fifty_fifty", icon("fifty_fifty"), "Fifty-Fifty", MENTOR, 3500, 0, Baron::fiftyFifty)
            .description("For 15 seconds you share everything that hurts you with one enemy, half and half: damage, poison, sickness. What hurts them is not in the contract.")
            .costBy(Baron::costOnBought)
            .entry("straight_ahead", icon("straight_ahead"), "Straight Ahead", MAGE, 20000, 0, Baron::straightAhead)
            .description("For 5 seconds there is only forward. You: nothing stops you, and 45 damage to everyone you walk into. An enemy on the move: it cannot stop either, over the edge or into the lava, 20 damage for every wall.")
            .costBy(Baron::costOnBought);

    /** What Frenzy opens. Every use is paid for by itself. */
    static final AbilityWheel FRENZY_LIST = frenzyList();

    static final AbilityWheel MENTOR_KEY = wheel("black_emperor_majesty", "Disorder and Majesty")
            .entry("out_of_order", icon("out_of_order"), "Out of Order", MENTOR, 2500, 0, Mentor::outOfOrder)
            .description("4 Disorder at once on an enemy within 32 blocks.")
            .entry("general_disorder", icon("general_disorder"), "General Disorder", MENTOR, 4500, 0, Mentor::generalDisorder)
            .description("A place 10 blocks around, up to 24 blocks away, for 10 seconds. Every enemy gets 2 Disorder on walking in, and 1 more every 2 seconds.")
            .entry("a_few_steps", icon("a_few_steps"), "A Few Steps", MENTOR, 2000, 0, Mentor::aFewSteps)
            .description("Within 5 seconds each of your next eight steps covers 6 blocks, over gaps too. Look at an enemy instead, and for 5 seconds it needs eight steps for one.")
            .entry("wrong_address", icon("wrong_address"), "Wrong Address", MENTOR, 3000, 0, Mentor::wrongAddress)
            .description("Every hold, curse, poison and sickness on you, or on the friend you look at, goes over to the nearest enemy within 24 blocks. You can use it while you are held, asleep or possessed.")
            .entry("lesson", icon("lesson"), "Lesson", MENTOR, 3000, 0, Mentor::lesson)
            .description("Teach a friend, or somebody you have bought. For 20 seconds every fourth blow of theirs gives 1 Disorder. The bought practise on their own side.")
            .entry("majesty", icon("majesty"), "Majesty", MENTOR, 3500, 0, Mentor::majesty)
            .description("Every enemy within 12 blocks goes down on one knee, 0.75 seconds for each point of your weight: 1 for each Sequence you are above them, 1 for each 5 of your Disorder, 4 at most.")
            .entry("bring_the_house_down", icon("bring_the_house_down"), "Bring the House Down", EARL, 10000, 0, Mentor::bringTheHouseDown)
            .description("Ground and walls within 10 blocks of where you look fall in: 40 damage, 3 Disorder, and whoever stood there is buried for 3 seconds. Chests and beds stay, and the blocks are back after 5 minutes.")
            .entry("frenzy", icon("frenzy"), "Frenzy", MAGE, 0, 0, (player, sl) -> {
                FRENZY_LIST.open(player);
                return AbilityWheel.Result.FREE;
            })
            .description("Chaos in one of seven ways. It opens its own list, and each of them costs " + Frenzy.COST + ".").notCopyable()
            .castsWhileSilenced(Mentor::goesThrough);

    static final AbilityWheel EARL_KEY = wheel("black_emperor_exploit", "Exploit and Rank")
            .entry("exploit", icon("exploit"), "Exploit", EARL, 8000, 0, Exploits::exploit)
            .description("Get more out of whatever is there on yourself, a friend or an enemy within 24 blocks: a state, a meter, a loophole, a distortion. The key alone picks what helps you most. Picked here, it shows you everything there is. The same thing on the same one only once in 20 seconds.")
            .opens(Exploits::open)
            .entry("magnify", icon("magnify"), "Magnify", EARL, 7000, 0, Magnify::magnify)
            .description("The next thing you do within 8 seconds is magnified: a blow, a grab, a jump, a swing at nothing, a gift, a word of key 1, a shot, a raised shield, a meal, a sealed artifact. Never the same deed twice in a row, and one every 5 seconds.").notCopyable()
            .entry("bestow", icon("bestow"), "Bestow", EARL, 9000, 0, Moods::bestow)
            .description(player -> "Grant somebody within 32 blocks a state of mind for 10 seconds: Money, Impatience, Despair or Sloth. It takes no gift. Chosen: " + Moods.chosenName(player) + ". Pick it here to choose another.")
            .opens(Moods::open).notCopyable()
            .entry("demarcate", icon("demarcate"), "Demarcate", EARL, 13000, 0, OldLaws::demarcate)
            .description(player -> "Draw a border 24 blocks around you for a minute and choose " + OldLaws.most(player) + " of nine old laws. In here they are read your way. The key alone draws it with the laws you chose last.")
            .opens(OldLaws::open).notCopyable()
            .entry("mythical_form", icon("mythical_form"), "Mythical Form", EARL, 12000, 0, Forms::mythicalForm)
            .description(Forms::describes)
            .opens(Forms::open).notCopyable()
            .entry("have_a_seat", icon("have_a_seat"), "Have a Seat", MAGE, 20000, 0, Rank::haveASeat)
            .description("Every enemy within 24 blocks over whom you have any weight sits down for 3 seconds and takes 15 damage for each point of weight. The undead take double.")
            .entry("stature", icon("stature"), "Stature", MAGE, 22000, 0, Rank::stature)
            .description("Dignity takes up room. For 40 seconds you are two and a half times your size, reach 3 blocks further, hit 40% harder, and your weight is 1 higher.").notCopyable();

    static final AbilityWheel EMPEROR_KEY = wheel("black_emperor_autocracy", "Entropy, Definition, Autocracy")
            .entry("let_it_fall_apart", icon("let_it_fall_apart"), "Let It Fall Apart", DUKE, 26000, 0, Ruin::letItFallApart)
            .description("Look at an enemy: 1 Disorder and 3 Entropy a second for 20 seconds. At the ground: 24 blocks where things wear out ten times as fast, walls crumble and everyone rots. At a field, a dome, a law or a cage: it falls on whoever made it, for 80.")
            .entry("twist_the_rule", icon("twist_the_rule"), "Twist the Rule", DUKE, 28000, 0, Ruin::twistTheRule)
            .description("A field, domain, decree, creed or law of somebody up to your Sequence stays where it is, but reads in your favour from now on. Of a stronger one only you are excepted.").notCopyable()
            .entry("to_the_moon", icon("to_the_moon"), "To the Moon", DUKE, 24000, 0, Ruin::toTheMoon)
            .description("One jump to wherever you look within 256 blocks, and 80 damage within 8 blocks. Look at the moon instead, and you stand on it for up to 20 seconds and choose from above where you come down.").notCopyable()
            .free(Ruin::isUp)
            .entry("define", icon("define"), "Define", PRINCE, 42000, 0, Definitions::define)
            .description(player -> "For 40 seconds a thing is what you say it is. " + (Definitions.most(player) == 1 ? "One definition" : "Three definitions") + " at a time. The key says: " + Definitions.chosenName(player) + ". Pick it here to choose another.")
            .costBy((player, cost) -> Forms.wears(player) ? cost / 2 : cost)
            .opens(Definitions::open).notCopyable()
            .entry("strike_it_out", icon("strike_it_out"), "Strike It Out", PRINCE, Bonds.STRIKE_COST, 0, Bonds::strikeItOut)
            .description("Cross out the line between two things that belong together, for 30 seconds, players and bosses 10. A list shows what can be struck out on whoever you look at.").notCopyable()
            .entry("distort_the_world", icon("distort_the_world"), "Distort the World", EMPEROR, 56000, 0, WorldTwists::distort)
            .description(player -> "For 45 seconds, within 96 blocks, one thing about the world is not what it was. The key distorts: " + WorldTwists.chosenName(player) + ". Pick it here to choose another.")
            .opens(WorldTwists::open).notCopyable()
            .entry("one_rule_for_everyone", icon("one_rule_for_everyone"), "One Rule for Everyone", EMPEROR, 60000, 0, Autocracy::oneRule)
            .description("For 20 seconds whatever you do to one enemy with keys 3 to 6 happens to all of them within 48 blocks.").notCopyable()
            .entry("out_of_all_order", icon("out_of_all_order"), "Out of All Order", EMPEROR, 66000, 0, Autocracy::outOfAllOrder)
            .description("For 15 seconds every enemy within 64 blocks goes to 15 Disorder and gains 30 Entropy. Every field, law, creed and contract in there ends, on every side. Yours too, except your mausoleums.").notCopyable()
            .entry("order_hell", icon("order_hell"), "Order Hell", EMPEROR, 72000, 0, LawPairs::orderHell)
            .description("For 60 seconds your law is in force 64 blocks around you, and it contradicts itself. Every 15 seconds the next pair is read out. Whoever breaks one takes 25 a second, players 8, bosses 5, and your side heals from it. Every pair has a loophole.").notCopyable()
            .entry("raise_a_mausoleum", icon("raise_a_mausoleum"), "Raise a Mausoleum", EMPEROR, Mausoleums.COST, 0, Mausoleums::raise)
            .description("One of nine, 128 blocks apart. A black step pyramid grows here for 5 minutes, or a hidden chamber under the ground if you sneak. It holds an old law, is a way to the others, and you rise from it when you are killed. Beside one of yours: take it down again.").notCopyable();

    private static AbilityWheel frenzyList() {
        AbilityWheel wheel = AbilityWheel.create("black_emperor_frenzy", "Frenzy").pathway(PATHWAY).noCooldowns().asList(true);
        for (Frenzy.Use use : Frenzy.USES) wheel.entry(use.id(), icon(use.id()), use.name(), MAGE, Frenzy.COST, 0, use.cast()).description(use.description());
        return wheel;
    }

    static {
        for (AbilityWheel key : java.util.List.of(LAWYER_KEY, BARBARIAN_KEY, BRIBER_KEY, BARON_KEY, MENTOR_KEY, EARL_KEY, FRENZY_LIST, EMPEROR_KEY))
            key.onCast((player, sl, entry) -> {
                if (isBlackEmperor(player, LAWYER) && !entry.key().equals("spill")) DisorderMeter.add(null, player, 1);
                if (key != LAWYER_KEY && key != BARBARIAN_KEY && key != EMPEROR_KEY) Autocracy.casts(player, sl, key, entry);
            });     // each of yours feeds your own meter
        Misfires.init();
        BlackEmperorPassives.init();
        Lawyer.init();
        Turns.init();
        Barbarian.init();
        Bribes.init();
        Distortions.init();
        Baron.init();
        Doors.init();
        Frenzy.init();
        Strata.init();
        Exploits.init();
        Moods.init();
        OldLaws.init();
        Demigod.init();
        WorldLoopholes.init();
        BlackEmperorPassives.initHigher();
        Definitions.init();
        Bonds.init();
        WorldTwists.init();
        LawPairs.init();
        Resurrection.init();
        Oddities.init();
        net.lukario.circleofinevitability.combat.AirSwings.on(player -> { if (Lent.rules(player, EARL)) Magnify.atTheAir(player, (ServerLevel) player.level()); });
        net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem.addCooldownRule((player, stack) -> Magnify.uses(player) ? 2 : 1);
        net.lukario.circleofinevitability.status.Silence.addCastsThrough((player, key) -> key == 5 && Mentor.goesThrough(player));
        net.lukario.circleofinevitability.status.Cleansing.addListener(one -> {
            DisorderMeter.take(one, 5);
            EntropyMeter.take(one, 20);
        });
    }

    private BlackEmperorPathway() {}

    /** Key 1: the Lawyer wheel. */
    public static void blackEmperorLawyer(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, LAWYER)) LAWYER_KEY.press(player);
    }

    /** Key 2: the Barbarian wheel. */
    public static void blackEmperorBarbarian(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BARBARIAN)) BARBARIAN_KEY.press(player);
    }

    /** Key 3: the Briber wheel. */
    public static void blackEmperorBriber(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BRIBER)) BRIBER_KEY.press(player);
    }

    /** Key 4: the Distortion list. */
    public static void blackEmperorDistortion(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BARON)) BARON_KEY.press(player);
    }

    /** Key 5: the list of Disorder and Majesty. */
    public static void blackEmperorMajesty(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, MENTOR)) MENTOR_KEY.press(player);
    }

    /** Key 6: the list of Exploit and Rank. */
    public static void blackEmperorExploit(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, EARL)) EARL_KEY.press(player);
    }

    /** Key 7: the list of Entropy, Definition, Autocracy. */
    public static void blackEmperorAutocracy(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DUKE)) EMPEROR_KEY.press(player);
    }

    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        return (bypassClassCheck || SoulCore.getPathway(player).equals(PATHWAY)) && Beyonder.hasSequence(player, sequence);
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns().selectThenFire();
    }

    static String icon(String name) {
        return "ability_menus/black_emperor/" + name;
    }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isBlackEmperor(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { Forms.grows(player, sl); }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < LAWYER; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return LAWYER;
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster. */
    static float growth(LivingEntity caster, int sequence) {
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - Lent.sequenceOf(caster));
    }

    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }
}
