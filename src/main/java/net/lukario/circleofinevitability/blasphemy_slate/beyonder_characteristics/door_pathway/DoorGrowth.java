package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.menu.GrowthList;

import static net.lukario.circleofinevitability.menu.GrowthList.from;

/**
 * How everything a Door Beyonder has grows: one line for each ability, one .at(...) for each step. Hover texts, the guide and the chat
 * message on advancing read it from here (menu/GrowthList). What an ability does from a Sequence on is in the ability itself.
 */
final class DoorGrowth {

    static final GrowthList GROWTH = GrowthList.of(DoorPathway.PATHWAY);

    static final GrowthList.Numbers
            KEYHOLE = from(9, 4, 6, 8, 11, 15, 19, 25, 32, 40, 50),
            KEYHOLE_COST = from(9, 30, 45, 120, 320, 800, 1500, 2700, 4000, 5500, 7500),
            SLAM = from(7, 8, 10, 14, 18, 26, 36, 48, 64),
            SLAM_LOCK = from(7, 3, 4, 5, 7, 9, 12, 15, 20),
            SLAM_COST = from(7, 260, 800, 2200, 5000, 9000, 14000, 19000, 26000),
            /** Blocks Door Opening goes through, how far it reaches a thing, and how long that stays shut (ticks). */
            THROUGH = from(9, 4, 6, 8, 12, 16, 24, 32, 48, 64, 160),
            REACH = from(9, 5, 5, 5, 5, 16, 16, 16, 48),
            SHUT = from(9, 1200, 1200, 1200, 1200, 12000, 12000, 12000, Integer.MAX_VALUE / 2.0),
            WOUND = from(9, 5, 4, 3, 2, 0),
            OPEN_BODY = from(9, 20, 20, 20, 20, 30, 30, 30, 30, 50);

    static {
        replication();
        space();
        secrets();
        seals();
        // key 1
        GROWTH.grow("keyhole", "Keyhole")
                .at(8, "A trick from the last 4 seconds rides along: frost slows, fire burns, a shock jumps to one more.")
                .at(7, "It bends up to 45 degrees toward whoever's Position lock is open, around a corner too.")
                .at(6, "Every third ray comes twice.")
                .at(5, "It also comes out of up to four of your standing Doors near the target, for a third of the damage each.")
                .at(4, "Nobody sees it coming, no shield goes up, and creatures do not know who it was.")
                .at(3, "It pins for half a second, once every 3 seconds, and goes through barriers and one wall.")
                .at(2, "Three at once, each on another enemy.")
                .at(1, "No aim and no line of sight, anywhere within 64 blocks.")
                .at(0, "Every ray opens one more of the seven locks.");
        GROWTH.grow("door_opening", "Door Opening")
                .at(7, "Friends can follow you for 3 seconds.")
                .at(5, "You come out of any standing Door you look at, and it reaches 16 blocks.")
                .at(4, "It opens a ban on teleporting: 2 seconds of work. Aimed at nothing, it opens your Ender Chest in the air.")
                .at(3, "It opens nearly any cage, dome, wall or ward of somebody else: 1 second.")
                .at(2, "It stays as an open passage for as long as you like. Use it on the passage to close it.")
                .at(1, "It leads into places that somebody has hidden from the world.")
                .at(0, "No cast any more: walls open where you walk. Sneak to stay out.");
        GROWTH.grow("open_yourself", "Open Yourself")
                .at(8, "It wounds you for 4.").at(7, "It wounds you for 3.").at(6, "It wounds you for 2.")
                .at(5, "It does not wound you any more, and lasts 1.5 seconds.")
                .at(4, "What flies through you comes out of your nearest Door, at whoever sent it.")
                .at(3, "Poison, curses and fire fall out of you as well.")
                .at(2, "You can open a friend: look at them.")
                .at(1, "2.5 seconds, and you can strike meanwhile.")
                .at(0, "One blow in four goes through you without any cast.");
        GROWTH.grow("peephole", "Peephole")
                .at(5, "With no wall before you it looks out at one of your Coordinates.")
                .at(4, "You hear what is there, and nobody notices the hole.")
                .at(3, "Your hand fits through: use, take and place things there.")
                .at(2, "Use somebody through the hole, and you pull them out.")
                .at(0, "Use the key again, and you step to where you look from.");
        GROWTH.grow("wooden_door", "Wooden Door")
                .at(1, "Six of them, and they can lead into other worlds or to a friend.")
                .at(0, "Twelve, nobody can break them, and you decide where they lead your enemies.");
        // key 2
        GROWTH.grow("flash", "Flash")
                .at(7, "The blinded lose each other as well and strike whoever is nearest.")
                .at(1, "Starlight: for 6 more seconds they see you where you are not.");
        GROWTH.grow("loud_noise", "Loud Noise")
                .at(7, "It is any sound you choose from the list: creatures run after it, or from it.")
                .at(1, "Nobody can tell where a sound comes from, and powers that need a voice fail for 6 seconds.");
        GROWTH.grow("black_screen", "Black Screen")
                .at(4, "It swallows what flies into it and spits all of it out when it falls.")
                .at(0, "It falls over 32 blocks: a night that only your side sees through.");
        GROWTH.grow("fog", "Fog")
                .at(4, "Nobody in it can be aimed at.")
                .at(0, "Enemies in it forget what they came for and wander off.");
        GROWTH.grow("gas_transfer", "Gas Transfer")
                .at(5, "Aimed at somebody it takes the air out of their lungs: 3 damage a second for 5 seconds.")
                .at(2, "It moves whole fields: somebody else's zone goes where you want it, and is yours there.");
        GROWTH.grow("object_manipulation", "Object Manipulation")
                .at(5, "Blocks too, from 16 blocks away: pull one out from under somebody.")
                .at(2, "Ten things at once, 6 damage each.");
        GROWTH.grow("escape_trick", "Escape Trick")
                .at(7, "12 blocks.").at(5, "No other trick is needed first.").at(2, "Three images run off in three directions.");
        GROWTH.grow("freezing", "Freezing")
                .at(3, "Frozen solid for 1.5 seconds.")
                .at(1, "Frozen until you let go, 10 seconds at most, players and bosses 3.");
        GROWTH.grow("tumble", "Tumble")
                .at(3, "Whoever falls cannot get up for 3 seconds.")
                .at(1, "The ground itself gives way under everybody within 12 blocks.");
        GROWTH.grow("wind", "Wind")
                .at(4, "It tears doors open, and shields and weapons out of hands.")
                .at(0, "It comes from every side at once, 24 blocks around, and you are its eye.");
        GROWTH.grow("electric_shock", "Electric Shock")
                .at(4, "It needs no conductor and jumps to four more.")
                .at(0, "It runs through open locks: 10 more damage for each.");
        GROWTH.grow("ignition", "Ignition")
                .at(4, "Anything you can see burns, and water does not help.")
                .at(0, "One snap, and every enemy in sight burns.");
        GROWTH.grow("acts", "Acts")
                .at(6, "An Encore: the Act comes again a second later at half strength.")
                .at(2, "Acts play out of your standing Doors as well.");
        // key 3
        GROWTH.grow("slam_the_door", "Slam the Door")
                .at(6, "Whoever it kills leaves a page: the strongest power it had.")
                .at(5, "It stays as one of your standing Doors.")
                .at(4, "Only the one who stands in it sees or hears it.")
                .at(3, "The frame holds its target, players and bosses for half the time.")
                .at(2, "It slams a second time at 40%.")
                .at(1, "Anywhere within 64 blocks, through any wall.")
                .at(0, "It shuts on every enemy within 48 blocks that has a lock open.");
        GROWTH.grow("crystal_ball", "Crystal Ball")
                .at(5, "It finds people.")
                .at(4, "1 second, 10,000 blocks, and it knows what happened at a place.")
                .at(2, "No ball needed: the stars answer at once, for other worlds too.")
                .at(1, "It is never wrong, not even about secrets.")
                .at(0, "It answers for tomorrow: for 10 seconds you see everybody where they will stand 3 seconds from now.");
        GROWTH.grow("interference", "Interference")
                .at(5, "Friends within 8 blocks are covered too.")
                .at(4, "5 minutes, and whoever looks for you is led to where you looked when you cast it.")
                .at(2, "An image of you waits at the end of the false trail.")
                .at(1, "Whoever looks for you is found: you see them, and their Position lock opens however far away they are.");
        GROWTH.grow("dimension_sight", "Dimension Sight")
                .at(1, "It reaches into other worlds, and you can pull somebody out of the picture: strike them through it.")
                .at(0, "Three veils at once, and what flies into one comes out of another.");
        GROWTH.grow("star_key", "Star Key").at(0, "Turned the other way round, it brings the thing to you.");
        GROWTH.grow("exchange", "Exchange").at(0, "Whole groups: everybody within 6 blocks of one for everybody within 6 blocks of the other.");
        GROWTH.grow("same_place", "Same Place").at(0, "Up to six things in one place, and each takes 90 for every other one.");
        GROWTH.grow("lost", "Lost").at(0, "Everybody within 24 blocks at once.");
        // what works by itself
        GROWTH.grow("hard_to_keep", "Hard to keep").at(7, "Holds on you end a third sooner.").at(5, "They last half as long.").at(3, "None lasts longer than 2 seconds.");
        GROWTH.grow("audience", "Audience").at(5, "Each one who watches makes your tricks 3% stronger too.").at(2, "Your own images count as watchers.");
        GROWTH.grow("premonition", "Premonition").at(4, "1.5 seconds early.").at(2, "A line shows how the blow will go.").at(1, "Once every 30 seconds you are simply not there.");
    }

    private DoorGrowth() {}

    private static void replication() {
        GROWTH.grow("record", "Record")
                .at(5, "Two powers in one watch.")
                .at(4, "The powers of angels too, and what was used on you while you were not watching.")
                .at(3, "It looks back: what somebody used in the last 10 seconds counts.")
                .at(2, "It always works, and everything used near you writes itself down.");
        GROWTH.grow("read_a_page", "Read a Page")
                .at(5, "A demigod's page is nearly as strong as the original.")
                .at(4, "You can read while you Blink, run or fall, and twice as fast.")
                .at(3, "Look at one of your standing Doors, and the power comes out of it.")
                .at(2, "A page can be read three times.")
                .at(1, "Two different pages at once.")
                .at(0, "Pages never burn.");
        GROWTH.grow("copy_a_state", "Copy a State")
                .at(3, "Look at a friend beside you, and they get the state.")
                .at(2, "Two states at once.")
                .at(1, "Read it at an enemy, who gets only its bad side.")
                .at(0, "Three at once, without any bad side.");
        GROWTH.grow("replicate_a_power", "Replicate a Power")
                .at(1, "90% as strong as the original, and seeing it three times is enough.")
                .at(0, "As strong as the original, and seeing it once is enough.");
        GROWTH.grow("replicate_a_person", "Replicate a Person")
                .at(1, "They stay for three deeds.")
                .at(0, "Five people at once.");
        GROWTH.grow("replicate_a_scene", "Replicate a Scene")
                .at(1, "24 blocks for 45 seconds, anywhere you look within 64 blocks.")
                .at(0, "48 blocks, and you may leave it there for good.");
        // nothing above these
        GROWTH.grow("replicate_yourself", "Replicate Yourself");
        GROWTH.grow("replicate_an_authority", "Replicate an Authority");
    }

    private static void secrets() {
        GROWTH.grow("ritualistic_magic", "Ritualistic Magic").at(4, "You can hold a ritual under the open sky, without a table.");
        GROWTH.grow("at_home", "At home anywhere").at(2, "Lava too.").at(1, "Friends within 8 blocks as well.");
        GROWTH.grow("prayers", "Prayers").at(2, "Anywhere in this world.").at(0, "In every world.");
        GROWTH.grow("worms_of_star", "Worms of Star").at(3, "They rest for 8 minutes.").at(2, "6 minutes, and half of your health comes back.").at(1, "4 minutes.").at(0, "2 minutes, and all of your health.");
        GROWTH.grow("starry_eyes", "Starry eyes").at(2, "At once, and you see in every dark.");
        GROWTH.grow("conceal_a_place", "Conceal a Place")
                .at(3, "12 blocks, and your hidden half walks along with you.")
                .at(2, "You can hide a building: 24 blocks for 10 minutes.")
                .at(1, "Time runs twice as fast for your side inside it: wounds, bars and effects mend twice as fast.")
                .at(0, "64 blocks for as long as you like: maps are blank there.");
        GROWTH.grow("concealed_room", "Concealed Room")
                .at(3, "24 by 24, with windows that look out at your Coordinates.")
                .at(2, "A Hostel: a hall and eight rooms for friends. Sealed artifacts are quiet there.")
                .at(1, "48 by 48 under an open sky of stars. Crops grow there. You also find the Doors of other rooms.")
                .at(0, "128 by 128, a small world of its own. Another World can bring it out around you.");
        GROWTH.grow("keep_a_secret", "Keep a Secret")
                .at(3, "Up to five people or things at once.")
                .at(2, "A dome of dark glass closes around you for 15 seconds as well: no sound, no aura and no curse comes in.")
                .at(1, "Whoever tries to find out goes blind for 5 seconds, and you know who it was.")
                .at(0, "What happened can be a secret: nobody finds the chest, or whoever did it.");
        GROWTH.grow("transfiguration", "Transfiguration")
                .at(3, "12 Doors, and when one breaks while you sneak you slip 6 blocks away.")
                .at(2, "20 Doors, and you cast Keyhole and tricks out of them.")
                .at(1, "40 Doors, and a broken one slams on whoever broke it: 15 damage.")
                .at(0, "Doors without end, and you can do everything meanwhile.");
        GROWTH.grow("star_charm", "Star Charm")
                .at(3, "Brown pages too.")
                .at(2, "Two pages in one charm.")
                .at(1, "Black pages.")
                .at(0, "It costs no health.");
        GROWTH.grow("mythical_form", "Mythical Form")
                .at(3, "5 blocks tall, in a mantle of Doors. Every 4 seconds one of them sends a Keyhole at the nearest enemy, and you hear everything that moves within 64 blocks.")
                .at(2, "8 blocks tall. Three Keyholes at a time, and creatures that look at you flee or fight each other.")
                .at(1, "12 blocks tall, with nine planets. Nothing can jump or fly within 16 blocks of you, and shots curve away.")
                .at(0, "20 blocks tall. Every 5 seconds one more lock opens in every enemy within 48 blocks, and only every third blow finds a Door that is open.");
        GROWTH.grow("turn_into_a_toy", "Turn into a Toy")
                .at(1, "A toy you set down again fights for you for a minute.")
                .at(0, "64 blocks fit into a globe, and you can have three.");
        GROWTH.grow("symbolization", "Symbolization")
                .at(1, "Friends you touch come along.")
                .at(0, "You can cast meanwhile.");
        // nothing above these
        GROWTH.grow("strike_out_a_name", "Strike Out a Name");
        GROWTH.grow("conceptualize", "Conceptualize");
    }

    private static void seals() {
        GROWTH.grow("spatial_cage", "Spatial Cage")
                .at(2, "Three cages at once, and you choose the open side.")
                .at(1, "The walls close in: 15 damage a second.")
                .at(0, "Out of thin air around every enemy within 32 blocks, and the way out jumps from wall to wall every second.");
        GROWTH.grow("starlight_seal", "Starlight Seal")
                .at(1, "Two seals at once, and they mend themselves: whatever would lift one has to do it twice.")
                .at(0, "On every enemy within 24 blocks.");
        GROWTH.grow("labyrinth", "Space-Time Labyrinth").at(0, "48 blocks, and whoever gets out has walked for days: half of its health is gone, a quarter for players and bosses.");
        GROWTH.grow("starry_sky", "Starry Sky").at(0, "64 blocks, and it goes where you go.");
        GROWTH.grow("seal_away", "Seal Away").at(0, "A whole key of a Beyonder instead of one ability, and two laws at once.");
        // nothing above it
        GROWTH.grow("dark_sphere", "Dark Sphere");
    }

    private static void space() {
        GROWTH.grow("readers_eye", "Reader's eye").at(4, "At once, and through every disguise.").at(2, "Everybody within reach at the same time.");
        GROWTH.grow("never_lost", "Never lost").at(3, "Your friends see the stars too.").at(1, "No maze and no darkness confuses you.");
        GROWTH.grow("blink", "Blink")
                .at(4, "20 blocks. What you cast within 2 seconds costs a quarter less, and charms and attacks on the mind slip off.")
                .at(3, "32 blocks, and space tears where you arrive: 10 damage within 3 blocks.")
                .at(2, "48 blocks. You are in both places: the image fights on for 6 seconds and repeats your last attack at 30%. Three images at most.")
                .at(1, "96 blocks, and six images.")
                .at(0, "As far as you see. Twenty-two Doors open and shut at once, and nobody knows which one you took.");
        GROWTH.grow("travelers_door", "Traveler's Door")
                .at(4, "Twice as fast, and mounts, boats and animals on a lead come along.")
                .at(3, "Into other worlds.")
                .at(2, "At once, and also to anybody you found with the Crystal Ball.")
                .at(1, "Look at an enemy: it opens under them. They go, and you stay.")
                .at(0, "To any place you can name, whether you have been there or not.");
        GROWTH.grow("coordinate", "Coordinate")
                .at(4, "Eight. Look at a friend or an enemy to pin it on them for a minute: it walks with them.")
                .at(3, "Sixteen.")
                .at(2, "Thirty-two.")
                .at(1, "As many as you like.")
                .at(0, "It remembers you as you were: go back, and you have the health and effects of that moment.");
        GROWTH.grow("invisible_hand", "Invisible Hand")
                .at(4, "Two hands.")
                .at(3, "They catch shots in the air and throw them back.")
                .at(2, "They take the weapon and the shield out of somebody's hands. A player has them back after 5 seconds.")
                .at(1, "They reach through walls and hold on: 10 damage a second for 3 seconds.")
                .at(0, "A hand as big as a house, for everybody within 6 blocks.");
        GROWTH.grow("exile", "Exile")
                .at(3, "You see two Doors and take the one you like.")
                .at(2, "40 seconds, players and bosses 12, and you choose freely among all six.")
                .at(1, "Three enemies at once, and they come back where you look.")
                .at(0, "Ordinary creatures do not come back.");
        GROWTH.grow("space_tearing", "Space Tearing")
                .at(2, "Around any target within 32 blocks, 5 blocks wide.")
                .at(1, "The rift stays for 10 seconds and goes where you look.")
                .at(0, "A cut of 64 blocks through everything.");
        GROWTH.grow("wander", "Wander")
                .at(2, "Four new Doors: the Mirror World, the Underworld, Dreams and the Cosmos.")
                .at(1, "One more: a higher dimension.")
                .at(0, "Look at an enemy to send it to another world without going yourself.");
        GROWTH.grow("make_them_wander", "Make Them Wander")
                .at(1, "48 blocks, and they lay down what they carry at your feet.")
                .at(0, "Name a kind of creature, and all of it within 128 blocks sets out.");
        GROWTH.grow("nine_planets", "Nine Planets")
                .at(0, "When it ends, one of the planets falls where you look: 200 damage within 12 blocks.");
        // nothing above these
        GROWTH.grow("collapse", "Collapse");
        GROWTH.grow("another_world", "Another World");
        GROWTH.grow("everywhere", "Everywhere");
    }
}
