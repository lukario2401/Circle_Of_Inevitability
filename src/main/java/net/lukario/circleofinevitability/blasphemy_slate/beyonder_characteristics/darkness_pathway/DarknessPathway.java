package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.AgeableMob;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Provoked;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Darkness Pathway: the Night is yours and the Tide is theirs. Not the Servant Of Concealment, which is the old Pathway of that name. Here are key 1
 * Night (Sequence 9), key 2 Midnight Poems (8), key 3 Dreams (7), key 4 Spirits (6), key 5 Concealment (4), key 6 Misfortune (4) and key 7 Horror (3). The book: docs/pathways/darkness_pathway/DARKNESS.md.
 *
 *   Night                          how deep the night is for you, 0 to 10, and what that gives
 *   Tide, Moods, Sleepers          the water in an enemy, Calm and Horror, whoever sleeps because of you
 *   DarknessGrowth                 how everything grows: hover texts, the guide and the chat read it (menu/GrowthList)
 *   BlackCrescent, Lamps, AskTheNight, BlackHair, WolfsJaws, NightDomain, DemonicWolf, SwordOfDarkness, Endings       key 1
 *   Poems, CrimsonCry, SingleLine                                                       key 2 (one more poem: one block in Poems)
 *   Undertow, NightmareLimbs, Dreaming, DreamShapes, DreamWalk, NightmareWorld, OnlyADream      key 3 (one more dream: one line in DreamShapes)
 *   Spirits, Teeth, WildSpirits, TapTooth, Requiem, Knell, WildHunt, Bloodlines, Commander      key 4 (one more spirit or blood: one block)
 *   DarkMist, CutTheTies, CrossOut, Erase, ErasePart, Unwritten, Reveal, ConcealedWorld, Symbols, TenebrousHeaven      key 5
 *   Curse, IllFated, BlackCharge, MisfortuneIsMe, Nation, AddedUp, Broken      key 6 (one more disaster or catastrophe: one block)
 *   HorrorAura, TheLook, DeepestFear, InTheDark, DeadOfFright, NightLooksBack      key 7 (who fears what: one line in DeepestFear)
 *   DarknessPassives, DarknessEvents       what one has without doing anything, and everything that listens to the world
 *   DarknessMobs, DarknessGuide    the creatures of this Pathway; what /beyonder guide says
 *
 * To add an ability: write its cast (it returns AbilityWheel.Result), add a line to a key below and one to DarknessGrowth. Its icon is
 * ability_menus/darkness_pathway/<key>.
 */
public final class DarknessPathway {

    public static final String PATHWAY = "Darkness";
    static final float DAMAGE_GROWS = .15f, REACH_GROWS = .1f, TIME_GROWS = .1f;
    /** Ticks between two casts, and for how long the same hold does nothing to somebody after it has ended. */
    static final int PACE = 8, ONCE = 120;
    private static final Map<UUID, Long> CAST = new HashMap<>();

    /** What each entry does before it grows, for the guide. */
    static final Map<String, String> DOES = new LinkedHashMap<>();
    /** The direct attacks have a price for every Sequence: it is never raised to a share of the bar. */
    private static final Map<String, java.util.function.ToDoubleFunction<Player>> OWN_PRICE = new HashMap<>();

    static final AbilityWheel NIGHT_KEY = nightKey();
    static final AbilityWheel POEMS_KEY = poemsKey();
    static final AbilityWheel DREAMS_KEY = dreamsKey();
    static final AbilityWheel SPIRITS_KEY = spiritsKey();
    static final AbilityWheel CONCEALMENT_KEY = concealmentKey();
    static final AbilityWheel MISFORTUNE_KEY = misfortuneKey();
    static final AbilityWheel HORROR_KEY = horrorKey();

    static {
        Moods.init();
        Lamps.init();
        Poems.init();
        DreamWalk.init();
        DarknessPassives.init();
        DemonicWolf.init();
        WildSpirits.init();
        CutTheTies.init();
        Erase.init();
        Curse.init();
        IllFated.init();
        MisfortuneIsMe.init();
        NightLooksBack.init();
        DarknessPermissions.init();
        DarknessMatchups.init();
        OutOfTheDark.init();
        Presence.init();
        Prayers.init();
        DarknessAscension.init();
        DarknessRituals.init();
        net.lukario.circleofinevitability.combat.Unspoken.init();
    }

    private DarknessPathway() {}

    private static AbilityWheel nightKey() {
        AbilityWheel key = wheel("darkness_night", "Night");
        attack(key, "black_crescent", "Black Crescent", 9, player -> DarknessGrowth.CRESCENT_COST.at(sequenceOf(player)), BlackCrescent::cast,
                "A thin black moon flies out of your hand without a sound and goes through everybody in its way. The deeper the night, the wider it is. Each hit gives 1 Tide. Whoever has not noticed you takes double.");
        add(key, "lights_out", "Lights Out", 9, 30, Lamps::cast,
                "Look at a light within 24 blocks. It goes out, and so does everything that shines within 3 blocks of it. Every enemy within 4 blocks gets 1 Tide. After 60 seconds the light burns again by itself.");
        add(key, "ask_the_night", "Ask the Night", 9, 40, AskTheNight::cast,
                "For 8 seconds you see everybody who stands in the dark within 24 blocks, through walls too. Whoever is hunting you glows crimson.").free(player -> isDarkness(player, 0));
        add(key, "black_hair", "Black Hair", 4, 5000, BlackHair::cast,
                "Thousands of black hairs grow out of the dark around the enemy you look at, up to 24 blocks away, and hold it for 3 seconds. It is Calm, takes damage every second and gets 1 Tide every half second. Aimed at a block, they pull you there instead.")
                .free(BlackHair::letsGo);
        attack(key, "wolfs_jaws", "Wolf's Jaws", 4, player -> DarknessGrowth.JAWS_COST.at(sequenceOf(player)), WolfsJaws::cast,
                "The dark under an enemy opens, and the jaws of the demonic wolf come up and shut, up to 32 blocks away. Everybody within 2 blocks is bitten too. The one you looked at hangs between the teeth for one second. What dies in them feeds you.");
        add(key, "night_domain", "Night Domain", 4, 9000, NightDomain::cast,
                "Pure darkness fills 12 blocks around that spot for 30 seconds. Calm water guards you and your friends, black water drowns your enemies. While it stands, the key turns it over. In it your Night is 10 and no light burns.")
                .opens(NightDomain::choose).costBy(NightDomain::price).notCopyable();
        add(key, "demonic_wolf", "Demonic Wolf", 4, 12000, DemonicWolf::cast,
                "You let go of your human shape: a black wolf with eight legs, for 40 seconds. You run half as fast again, climb everything and take 25% less damage. Every bite is a small Wolf's Jaws, once every 2 seconds. It makes you a little mad, and you are weak for 20 seconds afterwards.")
                .free(DemonicWolf::is).notCopyable();
        add(key, "sword_of_darkness", "Sword of Darkness", 3, 22000, SwordOfDarkness::cast,
                "A bone sword, drawn from the depths of the darkness. It takes 1 second and everybody within 64 blocks hears it. For 60 seconds every swing is a wave of pure darkness that nobody can dodge: 4 Tide, Calm and Horror. Only a ward they put up before, or light of 12 and more, saves them.")
                .costBy(SwordOfDarkness::price).notCopyable();
        add(key, "nightfall", "Nightfall", 1, 36000, Endings::nightfall,
                "Night falls on 96 blocks around you, at any hour, for 2 minutes. Your Night is 10 everywhere in it, every lamp goes out, and the monsters of the night come out and leave you alone.").notCopyable();
        add(key, "eternal_rest", "Eternal Rest", 0, 60000, Endings::eternalRest,
                "Look at one enemy for 2 seconds, and it lies down. A creature sleeps until you wake it: use the key on it again. A player sleeps for 6 seconds and a boss for 10, and each second costs them 5% of their health.").free(Endings::wakes).notCopyable();
        add(key, "reap", "Reap", 0, 45000, Endings::reap,
                "You lift the scythe of the night for one second. Then it goes once around you, 48 blocks in a half circle, and everybody in it takes 250 damage. No totem, no return and no second life helps. Creatures left with less than a tenth of their health die as well.").notCopyable();
        add(key, "the_destination_of_all_things", "The Destination of All Things", 0, 78000, Endings::destination,
                "The darkness that everything ends in grows from 4 to 24 blocks around you for 6 seconds. It takes 50 health a second from every enemy in it, and lights, shots and wards vanish. Your friends are not hurt, but they sink like everybody else.").notCopyable();
        return key;
    }

    private static AbilityWheel poemsKey() {
        AbilityWheel key = wheel("darkness_poems", "Midnight Poems").castsWhileSilenced(player -> isDarkness(player, 7));
        attack(key, "crimson_cry", "Crimson Cry", 8, player -> DarknessGrowth.CRY_COST.at(sequenceOf(player)), CrimsonCry::cast,
                "\"Oh, the threat of horror, the hope of crimson cries!\" You begin with the last two words, and every Sequence gives you one more. They fly at the enemies in front of you like thrown knives, and whoever is hit is in Horror for 2 seconds.");
        add(key, "a_single_line", "A Single Line", 8, 45, SingleLine::cast,
                "One line for one enemy within 16 blocks. Whatever it is doing breaks off, a cast, a charge or a drawn bow, and it stands still for 1 second.");
        Poems.entries(key);
        return key;
    }

    private static AbilityWheel dreamsKey() {
        AbilityWheel key = wheel("darkness_dreams", "Dreams");
        attack(key, "undertow", "Undertow", 7, player -> DarknessGrowth.UNDERTOW_COST.at(sequenceOf(player)), Undertow::cast,
                "Look at a spot. The water drags everybody near it there and closes over it. The deeper they stood, the harder it hits, and armour does not help. Whoever stood at 8 or deeper goes under at once, for everybody else the water falls by 3. Whoever crouches is dragged only half as far, and light keeps it out.");
        attack(key, "nightmare_limbs", "Nightmare Limbs", 7, player -> DarknessGrowth.LIMBS_COST.at(sequenceOf(player)), NightmareLimbs::cast,
                "Four black limbs grow out of your back for 20 seconds. One of them strikes every second at an enemy within 5 blocks, and they carry you up any wall. Each has 15 health, and when one is torn off you lose 4 health yourself.").free(NightmareLimbs::takesBack);
        add(key, "pull_into_a_dream", "Pull into a Dream", 7, 220, Dreaming::cast,
                "Look at somebody within 16 blocks for 1.5 seconds, and they dream for 6 seconds without knowing it. If nobody has noticed you yet, you can also do it slowly: from 48 blocks away, 5 seconds, and they dream for 15. You cannot move while you pull.");
        add(key, "shape_the_dream", "Shape the Dream", 7, 200, DreamShapes::cast,
                "Look at somebody who dreams or sleeps within 64 blocks. You choose what happens in the dream.").opens(DreamShapes::choose);
        add(key, "walk_in_dreams", "Walk in Dreams", 7, 150, DreamWalk::cast,
                "You lie down and your soul leaves the body, for 45 spirituality a second. It flies through walls up to 96 blocks away, and nobody sees it. From there you can pull and shape. The first blow on your body brings you back, and so does the key. Afterwards you see things that are not there for 5 seconds.")
                .free(DreamWalk::walks).notCopyable();
        add(key, "nightmare_world", "Nightmare World", 3, 22000, NightmareWorld::cast,
                "Everybody within 40 blocks falls into one great dream for 30 seconds. You walk around in it freely and awake. Friends in it are safe: whoever would die only wakes up.").free(NightmareWorld::ends).notCopyable();
        add(key, "it_was_only_a_dream", "It Was Only a Dream", 0, 78000, OnlyADream::cast,
                "Everything of the last 30 seconds was a dream, but only for your side. You and your friends have the health, the effects and the things you had then, and whoever of you died stands there again. Once every 5 minutes.").needs(OnlyADream::waits).notCopyable();
        return key;
    }

    private static AbilityWheel spiritsKey() {
        AbilityWheel key = wheel("darkness_spirits", "Spirits");
        add(key, "requiem", "Requiem", 6, 700, Requiem::cast,
                "You hum. The enemy you look at within 24 blocks and everybody within 3 blocks of it are laid to rest for 4 seconds: they stand still, are Calm and sense nothing. Undead and spirits rest for 8 seconds, and afterwards they leave you alone until you strike them. On a friend it ends fear, rage and madness and heals 1 a second for 10 seconds.");
        attack(key, "knell", "Knell", 6, player -> DarknessGrowth.KNELL_COST.at(sequenceOf(player)), Knell::cast,
                "A bell nobody can see rings once beside the enemy you look at. It strikes the soul: armour and shields do not matter, and spirits and undead take double. It goes on to everybody within 4 blocks who is Calm, in Horror or asleep. What dies of it rests: it does not rise again, does not split and does not burst.");
        add(key, "seal_a_spirit", "Seal a Spirit", 5, 1500, TapTooth::seal,
                "A spirit that has less than a quarter of its health left, or that sleeps, goes into one of your teeth when you look at it. You have room for four, and for five once the potion is digested. A spirit above your own level breaks out again.");
        add(key, "tap_a_tooth", "Tap a Tooth", 5, 500, TapTooth::cast,
                "Tap a tooth, and its spirit comes out and does what it does. Two can be out at once. Sneak or choose it here to pick the tooth; each spirit has its own price.").opens(TapTooth::choose).costBy(TapTooth::price).free(TapTooth::comesBack);
        attack(key, "wild_hunt", "Wild Hunt", 5, player -> DarknessGrowth.HUNT_COST.at(sequenceOf(player)), WildHunt::cast,
                "All your spirits break out together, and two shades of your own with them. They ride down a lane 5 blocks wide and 20 long. Each strikes everybody in it once and leaves its own mark.").opens(WildHunt::choose);
        add(key, "break_a_tooth", "Break a Tooth", 4, 6000, TapTooth::breaks,
                "The spirit bursts where you look, up to 24 blocks away: 30 damage to everybody within 8 blocks, and all of them get its mark. The spirit is gone, and the tooth grows back empty.").opens(TapTooth::chooseBreak);
        add(key, "bloodline", "Bloodline", 4, 5000, Bloodlines::cast,
                "The power that came with the blood you advanced with. It works on spirits, on the undead and on everything without a body.").opens(Bloodlines::choose);
        add(key, "commander_of_spirits", "Commander of Spirits", 1, 36000, Commander::commands,
                "All natural spirits and undead within 64 blocks fall asleep on the spot. After 2 seconds they open their eyes and are yours for 5 minutes. Wandering spirits go into your teeth. Bosses among them only sleep for 6 seconds.").notCopyable();
        add(key, "call_the_spirit_out", "Call the Spirit Out", 0, 60000, Commander::callsOut,
                "You pull the Spirit Body out of one enemy within 32 blocks. For 6 seconds there are two of them: a body with nobody in it, which takes three times the damage, and a spirit beside it that can do nothing. If the body dies first, the spirit goes into your tooth. Players and bosses are only pulled out for 3 seconds.").notCopyable();
        return key;
    }

    private static AbilityWheel concealmentKey() {
        AbilityWheel key = wheel("darkness_concealment", "Concealment");
        add(key, "dark_mist", "Dark Mist", 4, 5000, DarkMist::cast,
                "A dreamy dark mist hides who you are and what you look like, for 12 seconds. No name, no outline, and creatures lose you. The first blow you strike out of the mist does double, gives 2 Tide and ends it. Look at a friend to put it around them.");
        add(key, "cut_the_ties", "Cut the Ties", 4, 6000, CutTheTies::cast,
                "You wrap yourself or the friend you look at in darkness, and every mystical tie to them breaks: curses that work from afar, marks, threads, control, trackers. For 2 minutes nobody can find or divine them, and no homing shot follows them.");
        attack(key, "cross_out", "Cross Out", 2, player -> DarknessGrowth.CROSS_COST.at(sequenceOf(player)), CrossOut::cast,
                "For one second a pencil follows your eyes. Everything the line crosses within 24 blocks is crossed out: armour does not help, and the pieces it crossed do not protect for 5 seconds. Blocks on the line are gone for 5 seconds.");
        add(key, "erase", "Erase", 2, 20000, Erase::cast,
                "You rub an enemy within 24 blocks out of the world for 8 seconds, players and bosses for 4. It cannot touch anything, and nothing touches it. Without anybody in front of you, you erase yourself: it costs 900 a second, and the first thing you do ends it.")
                .opens(Erase::choose).free(Erase::isErased).notCopyable();
        add(key, "erase_a_part", "Erase a Part", 2, 14000, ErasePart::cast,
                "You only rub out what you are aiming at, for 8 seconds, on players and bosses 4. The head: it sees and hears nothing. The arms: it cannot strike or use anything. The legs: it cannot move. The body: armour protects nothing. A shot never existed; if you look at nothing, that is the next one at you. The ground: a hole of 8 by 8 blocks, 12 deep. A chest, a door or a wall: hidden from everybody but you and your friends until you take it back.")
                .opens(ErasePart::choose).free(ErasePart::takesBack).notCopyable();
        add(key, "unwritten", "Unwritten", 2, 18000, Unwritten::cast,
                "You put your finger on whatever an enemy within 32 blocks is about to do. The next ability it uses within 10 seconds is rubbed out before it takes effect, and the price is gone. Laws and edicts count too.").notCopyable();
        add(key, "reveal", "Reveal", 2, 12000, Reveal::cast,
                "Within 48 blocks everything hidden comes out. Look down at the ground, and you see what happened here in the last 10 minutes. Look at a Beyonder creature with less than a fifth of its health, and its characteristic comes out of it, clean.").notCopyable();
        add(key, "concealed_world", "Concealed World", 2, 28000, ConcealedWorld::cast,
                "You pull all enemies within 8 blocks of the spot you look at into a monastery under a crimson moon, and go along if you like. Your Night is 10 there and the Tide does not fall. The key brings you back, and they stay sealed for 5 minutes, players and bosses for 60 seconds. There is a way out: the moon is reflected in the well.")
                .opens(ConcealedWorld::choose).free(ConcealedWorld::isOpen).notCopyable();
        add(key, "symbols_of_concealment_and_terror", "Symbols of Concealment and Terror", 0, 60000, Symbols::cast,
                "For 10 seconds you are hundreds of crimson signs in the dark, 48 blocks around. Nothing can hit a sign. Whoever is among them is silent and in Horror and sees neither the exit nor their friends. You drift among the signs, and where you are at the end you stand.").free(Symbols::is).notCopyable();
        add(key, "tenebrous_heaven", "Tenebrous Heaven", 0, 78000, TenebrousHeaven::cast,
                "Your Divine Kingdom. 128 blocks around you are not in the world any more: nobody finds them, no map shows them, and whoever walks in by chance comes out on the other side. Friends come in through any dark doorway. Whoever you throw in stays.")
                .opens(TenebrousHeaven::choose).costBy(TenebrousHeaven::price).free(TenebrousHeaven::isFree).notCopyable();
        return key;
    }

    private static AbilityWheel misfortuneKey() {
        AbilityWheel key = wheel("darkness_misfortune", "Misfortune");
        add(key, "curse_of_misfortune", "Curse of Misfortune", 4, 7000, Curse::cast,
                "A small black star appears over the head of the enemy you look at within 32 blocks, and it has 5 Misfortune more. As long as the star is there, for 30 seconds, its luck does not get better.").notCopyable();
        add(key, "let_it_happen", "Let It Happen", 4, 4000, Curse::letItHappen,
                "You close your hand. The next mishap of the enemy you look at happens now, one level worse than it would have been, and the black star falls on its head: 22 damage. It needs to have Misfortune.");
        add(key, "ill_fated_ground", "Ill-Fated Ground", 2, 22000, IllFated::cast,
                "For 30 seconds everything goes wrong within 16 blocks of the spot you look at. Enemies on it get 1 Misfortune every 2 seconds, up to 15. Their arrows miss, their potions are half as good, ladders give way under them, pearls land somewhere else, and nothing they eat fills them.").notCopyable();
        attack(key, "black_charge", "Black Charge", 1, player -> DarknessGrowth.CHARGE_COST.at(sequenceOf(player)), BlackCharge::cast,
                "The ground trembles for half a second. Then you ride 32 blocks straight ahead, over people, through walls and across open air, and nothing holds or hurts you. Everybody in your way is struck and thrown aside, and their next mishap happens at once.").free(BlackCharge::again).notCopyable();
        add(key, "your_misfortune_is_me", "Your Misfortune Is Me", 1, 40000, MisfortuneIsMe::cast,
                "For 30 seconds you are gone, and you are their bad luck in person. Whenever an enemy within 64 blocks has a mishap, you step out of the dark beside it and strike for 60, once a second at most. Nobody can touch you in between. The key brings you back.")
                .free(MisfortuneIsMe::is).notCopyable();
        add(key, "a_nations_misfortune", "A Nation's Misfortune", 1, 45000, Nation::cast,
                "Everything within 128 blocks declines for 3 minutes. The sky turns grey, fields wither, golems rust to half their health, traders leave, and every enemy has at least 10 Misfortune. Then the place has its disaster: a flood by the water, a quake in the mountains and underground, a drought where it is hot, a long winter where it is cold, and a storm everywhere else.").notCopyable();
        add(key, "catastrophe", "Catastrophe", 0, 70000, AddedUp::cast,
                "All the Misfortune of all enemies within 128 blocks is taken from them, added up, and comes back as one thing. Any at all: the Storm. 75: the Quake. 150: the Flood. 250: the Falling Moon, where you look.").notCopyable();
        return key;
    }

    private static AbilityWheel horrorKey() {
        AbilityWheel key = wheel("darkness_horror", "Horror");
        add(key, "horror_aura", "Horror Aura", 3, 0, HorrorAura::cast,
                "It is simply there. Whoever looks at you within 8 blocks, and whoever you strike, is in Horror for 2 seconds. Creatures with less than 20 health die of it when it lasts longer than 5 seconds, and Beyonders five Sequences below you lose control. Villagers and animals run away too. You can only hold it back once half of your potion is digested. It costs nothing.")
                .opens(HorrorAura::choose).costBy((player, now) -> 0).notCopyable();
        add(key, "the_look", "The Look", 3, 12000, TheLook::cast,
                "You look one enemy within 24 blocks in the eyes. Whatever it is doing breaks off, it is in Horror for 6 seconds, and it gets 3 Tide.");
        add(key, "your_deepest_fear", "Your Deepest Fear", 3, 16000, DeepestFear::cast,
                "What an enemy within 24 blocks fears most steps out of the dark in front of it and strikes once: 50 damage. It stays for 8 seconds, players and bosses 4, and whoever runs from it gets 1 Tide a second. Whoever stands still and looks at it for 2 seconds sees through it and is rid of it. Creatures only run.").notCopyable();
        add(key, "something_in_the_dark", "Something in the Dark", 3, 18000, InTheDark::cast,
                "For 20 seconds something is there, within 24 blocks of you, and nobody can see it, not even you. Whenever an enemy moves where the light is below 7, it touches them: 25 damage and 1 Tide, once every 2 seconds for each at most. In the light nothing happens.").notCopyable();
        add(key, "dead_of_fright", "Dead of Fright", 2, 24000, DeadOfFright::cast,
                "Every enemy within 16 blocks who is in Horror feels their heart stop. Creatures with less than a quarter of their health die. Everybody else takes 45 damage that no armour helps against.");
        add(key, "the_night_looks_back", "The Night Looks Back", 0, 70000, NightLooksBack::cast,
                "The sky opens one eye. For 5 seconds, within 96 blocks: whoever does anything is struck for 60, and every step, blow and cast counts, twice a second at most. Whoever keeps still gets 2 Tide a second. Whoever crouches closes their eyes: it does not see their steps, but they see nothing either.").notCopyable();
        return key;
    }

    /** One entry: its hover text says what it does, what it has learnt so far and what comes next, and its price follows the bar and the Night. */
    static AbilityWheel add(AbilityWheel wheel, String id, String name, int sequence, int cost, AbilityWheel.Cast cast, String does) {
        DOES.put(id, does);
        return wheel.entry(id, icon(id), name, sequence, cost, 0, cast)
                .description(player -> DarknessGrowth.GROWTH.describe(id, does, player == null ? sequence : sequenceOf(player)))
                .costBy((player, now) -> price(player, id, now));
    }

    /** One of the direct attacks: it has a price for every Sequence. */
    private static AbilityWheel attack(AbilityWheel wheel, String id, String name, int sequence, java.util.function.ToDoubleFunction<Player> cost, AbilityWheel.Cast cast, String does) {
        OWN_PRICE.put(id, cost);
        int first = (int) switch (id) {
            case "black_crescent" -> DarknessGrowth.CRESCENT_COST.at(9);
            case "wolfs_jaws" -> DarknessGrowth.JAWS_COST.at(4);
            case "crimson_cry" -> DarknessGrowth.CRY_COST.at(8);
            case "undertow" -> DarknessGrowth.UNDERTOW_COST.at(7);
            case "knell" -> DarknessGrowth.KNELL_COST.at(6);
            case "wild_hunt" -> DarknessGrowth.HUNT_COST.at(5);
            case "cross_out" -> DarknessGrowth.CROSS_COST.at(2);
            case "black_charge" -> DarknessGrowth.CHARGE_COST.at(1);
            default -> DarknessGrowth.LIMBS_COST.at(7);
        };
        return add(wheel, id, name, sequence, first, cast, does).costBy((player, now) -> (int) Math.round(cost.applyAsDouble(player) * now / first * cheaper(player)));
    }

    /** Nothing ever becomes free: a fiftieth of the whole bar at least, a twentieth once it has changed form. */
    static int price(Player player, String id, double price) {
        double least = Spells.maxSpiritualityOf(player) / (DarknessGrowth.GROWTH.hasForm(id, sequenceOf(player)) ? 20 : 50);
        return (int) Math.round(Math.max(price, least) * cheaper(player));
    }

    /** 2% less for each level of the Night. */
    static double cheaper(LivingEntity who) { return 1 - Night.PRICE * Night.of(who); }

    // ---------- the keys ----------

    /** Key 1: Night. */
    public static void darknessKeyOne(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 9)) NIGHT_KEY.press(player); }

    /** Key 2: Midnight Poems. */
    public static void darknessKeyTwo(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 8)) POEMS_KEY.press(player); }

    /** Key 3: Dreams. */
    public static void darknessKeyThree(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 7)) DREAMS_KEY.press(player); }

    /** Key 4: Spirits. */
    public static void darknessKeyFour(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 6)) SPIRITS_KEY.press(player); }

    /** Key 5: Concealment. */
    public static void darknessKeyFive(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 4)) CONCEALMENT_KEY.press(player); }

    /** Key 6: Misfortune. */
    public static void darknessKeySix(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 4)) MISFORTUNE_KEY.press(player); }

    /** Key 7: Horror. */
    public static void darknessKeySeven(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 3)) HORROR_KEY.press(player); }

    static AbilityWheel[] keys() { return new AbilityWheel[]{NIGHT_KEY, POEMS_KEY, DREAMS_KEY, SPIRITS_KEY, CONCEALMENT_KEY, MISFORTUNE_KEY, HORROR_KEY}; }

    /** Casts this entry now, as if its key had been pressed: for a list whose choice is the cast. */
    static void fire(ServerPlayer player, String id) {
        for (AbilityWheel wheel : keys()) if (wheel.entry(id) != null) wheel.cast(player, wheel.entry(id));
    }

    /** A cast takes about half a second: a key held down does not fire faster than that. */
    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY) || !Beyonder.hasSequence(player, sequence)) return false;
        if (player.isShiftKeyDown()) return true;
        long now = player.level().getGameTime(), last = CAST.getOrDefault(player.getUUID(), now - PACE);
        if (now >= last && now - last < PACE) return false;
        CAST.put(player.getUUID(), now);
        return true;
    }

    private static AbilityWheel wheel(String id, String title) { return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns().selectThenFire(); }

    static String icon(String name) { return "ability_menus/darkness_pathway/" + name; }

    // ---------- who ----------

    static String pathwayOf(LivingEntity entity) { return entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity); }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isDarkness(@Nullable LivingEntity entity, int sequence) { return entity != null && PATHWAY.equals(pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence); }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { DemonicWolf.grows(player, sl); }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < 9; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return 9;
    }

    /** Players and bosses: what holds them lasts half as long. */
    static boolean great(LivingEntity who) { return who instanceof Player || Spells.isBoss(who); }

    /** Cattle, fish and villagers only live here, as long as they have nothing against you: what strikes everybody around means them no harm. */
    static boolean onlyLivesHere(LivingEntity you, LivingEntity one) {
        if (!(one instanceof Mob mob) || one instanceof Enemy || !(one instanceof AgeableMob || one instanceof WaterAnimal || one instanceof AmbientCreature)) return false;
        return mob.getTarget() != you && !Provoked.within(mob, you, 600) && !BeyonderMobs.isBeyonder(mob);
    }

    // ---------- how everything grows ----------

    /** Damage of an ability that opened at 'opened'. Numbers that DarknessGrowth names count as they are. */
    static float grown(LivingEntity you, int opened, float damage) { return damage * (1 + DAMAGE_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static double grownReach(LivingEntity you, int opened, double blocks) { return blocks * (1 + REACH_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static int grownTime(LivingEntity you, int opened, int ticks) { return Math.round(ticks * (1 + TIME_GROWS * Math.max(0, opened - sequenceOf(you)))); }

    // ---------- blows and holds ----------

    /** The most one blow may do to them: half of a player's full health, three quarters from Sequence 2 on. */
    static float most(LivingEntity you, LivingEntity target) { return target instanceof Player ? target.getMaxHealth() * (sequenceOf(you) <= 2 ? .75f : .5f) : Float.MAX_VALUE; }

    /** PLAIN, through wards and shields, past all armour (and through wards), or half past armour. */
    enum How { PLAIN, THROUGH, TRUE, HALF_TRUE }

    /** While one of these blows lands: whose it is. DarknessEvents holds it to most(...). */
    static @Nullable LivingEntity striker;
    /** While it lands nobody wakes from it, and nobody loses their calm. */
    static boolean quiet;
    /** While it lands nobody learns who struck. */
    static boolean unseen;

    /** A blow of this Pathway: the Night gives it up to 40% more, and hidden wounds open with it. */
    static void strike(LivingEntity you, LivingEntity target, float damage, How how) {
        BlackCrescent.opens(you, target);
        strikeFlat(you, target, damage * Night.times(you), how);
    }

    /** The same for what already has the Night in its number (all that opens at Sequence 0) or must not have it. */
    static void strikeFlat(LivingEntity you, LivingEntity target, float damage, How how) {
        if (!target.isAlive()) return;
        LivingEntity before = striker;
        striker = you;
        try {
            float most = Math.min(damage, most(you, target));
            switch (how) {
                case PLAIN -> Spells.strike(you, target, most);
                case THROUGH -> Spells.strikeThrough(you, target, most);
                case TRUE -> Spells.strikeTrue(you, target, most);
                case HALF_TRUE -> {
                    Spells.strike(you, target, most / 2);
                    if (target.isAlive()) Spells.strikeTrue(you, target, most / 2);
                }
            }
        } finally {
            striker = before;
        }
        Tide.touched(you, target);
    }

    /** Nobody falls for the same hold twice in a row: how long it lasts on them now (half on players and bosses), or 0. Its time grows. */
    static int hold(LivingEntity you, LivingEntity who, String trick, int opened, int ticks) {
        int time = grownTime(you, opened, ticks);
        return holdFor(who, trick, great(who) ? Math.max(1, time / 2) : time);
    }

    /** The same for a time that is already right. */
    static int holdFor(LivingEntity who, String trick, int ticks) {
        String name = "darkness/" + trick;
        if (OnceBitten.safeFrom(who, name)) return 0;
        OnceBitten.bitten(who, name, ticks, ONCE);
        return ticks;
    }

    static AbilityWheel.Result refuse(LivingEntity you, String why) {
        Spells.tell(you, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    static String tag(String what, net.minecraft.world.entity.Entity who) { return "darkness_" + what + "_" + who.getId(); }

    static void forget(UUID who) { CAST.remove(who); }
}
