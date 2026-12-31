package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.menu.GrowthList;

import static net.lukario.circleofinevitability.menu.GrowthList.from;

/**
 * How everything a Fool has grows: one line for each ability, one .at(...) for each step. Hover texts, the guide and the chat message on advancing read it from
 * here (menu/GrowthList). What an ability does from a Sequence on is in the ability itself.
 */
final class FoolGrowth {

    static final GrowthList GROWTH = GrowthList.of(FoolPathway.PATHWAY);

    static final GrowthList.Numbers
            LIES = from(8, 1, 2, 3, 4, 6, 8, 10, 12, 16),
            CARD = from(9, 4, 5.5, 8, 11, 15, 19, 25, 32, 40, 50),
            CARD_COST = from(9, 30, 45, 120, 320, 800, 1500, 2700, 4000, 5500, 7500),
            DAGGERS = from(8, 2, 3, 3, 4, 5, 6, 8, 9, 10),
            DAGGER = from(8, 5, 5, 8, 9, 10, 12, 12, 14, 16),
            DAGGERS_COST = from(8, 100, 250, 700, 1800, 3600, 6800, 10000, 14000, 18500),
            BULLET = from(7, 9, 14, 19, 30, 46, 62, 80, 104),
            BULLET_REACH = from(7, 40, 64, 64, 64, 128, 128, 128, 128),
            BULLET_COST = from(7, 150, 400, 900, 2600, 5200, 8000, 11000, 15000),
            REVEAL = from(7, 6, 8, 11, 15, 21, 29, 38, 50),
            REVEAL_EYE = from(7, 4, 5, 7, 10, 14, 19, 25, 35),
            REVEAL_COST = from(7, 260, 800, 2200, 5000, 9000, 14000, 19000, 26000),
            NO_DISTANCE = from(1, 85, 115),
            NO_DISTANCE_COST = from(1, 17000, 23000),
            STAR_COST = from(0, 70000),
            SLEEVE = from(7, 2, 3, 4, 6, 8, 10, 12, 16),
            JUMP = from(7, 30, 40, 50, 256, 1000, 1000, 100000, 100000),
            /** Which part of the bill behind a Smile is left. */
            BILL = from(8, .8, .7, .6, .5, .4, .3, .2, .1, 0);

    /** The direct attacks have a price for every Sequence: it is never raised to a share of the bar. */
    static final java.util.Map<String, GrowthList.Numbers> PRICES = java.util.Map.of("throw_a_card", CARD_COST, "paper_daggers", DAGGERS_COST, "air_bullet", BULLET_COST, "reveal", REVEAL_COST,
            "no_distance", NO_DISTANCE_COST, "the_star", STAR_COST);

    static {
        GROWTH.grow("lies", "Lies and eyes")
                .at(8, "Your first Lie. Your Smile closes eyes too.")
                .at(7, "All five eyes can close. Your Lies have colours, sounds and smells.")
                .at(6, "Three Lies at once.")
                .at(5, "Four Lies at once.")
                .at(4, "What one of them believes is true for every enemy who can see it. Six Lies at once.")
                .at(3, "Eight Lies at once.")
                .at(2, "The world believes along: a painted wall stops arrows, and your friends can stand on it. Ten at once.")
                .at(1, "Walking away from your Lies opens no eye any more. Twelve at once.")
                .at(0, "One eye of every enemy near you is always closed, and a Lie needs no believer if you pay three times the price. Sixteen at once.");
        // key 1
        GROWTH.grow("throw_a_card", "Throw a Card")
                .at(8, "It bends up to 30 degrees toward whoever you look at, around a shield too.")
                .at(7, "You see the next two cards: a tap throws the first, holding the key throws the second.")
                .at(6, "Whoever it hits believes that somebody else threw it.")
                .at(5, "It hangs on a thread and comes back into your hand, through everybody in the way, for half of the damage.")
                .at(4, "Every third card pulls a second one along, for free.")
                .at(3, "The card you threw before comes true once more, half as strong.")
                .at(2, "Once in every deck you say which card comes next: pick it in the list.")
                .at(1, "It leaves your hand and is in its target. No flight, no line of sight, 64 blocks.")
                .at(0, "It comes true for every enemy within 8 blocks of the target.");
        GROWTH.grow("spirit_vision", "Spirit Vision")
                .at(7, "It also shows what is magical, such as enchanted things and sealed artifacts, through the lid of a chest.")
                .at(5, "You see the threads of everybody, so nobody is invisible to you.")
                .at(4, "It never runs out: one press switches it on or off.")
                .at(2, "A pale image of everybody shows you where they will be a second from now.");
        GROWTH.grow("flip_a_coin", "Flip a Coin")
                .at(8, "It takes no time any more, so you can do it in the middle of a fight.")
                .at(7, "It knows two more questions: is this magical, and is this somebody a Beyonder?")
                .at(5, "It tells you whether you can win. When it stays on its edge, it will be close.")
                .at(4, "It says more than yes or no: who, what or where.")
                .at(3, "Has anybody been here today, and did somebody die here?")
                .at(2, "You can turn it over: use it again right after it has fallen, and the other answer is the right one. Each question once a day.")
                .at(0, "It always falls the way you say: it turns itself over whenever that is good for you.");
        GROWTH.grow("dowsing_rod", "Dowsing Rod")
                .at(8, "It pulls while you run, and harder the closer you get.")
                .at(7, "Say \"lost\", and it finds what you have lost.")
                .at(6, "It finds people.")
                .at(5, "A black thread leads you there.")
                .at(3, "Say \"was\" and a name, and it finds the place where one was that no longer exists.")
                .at(2, "It reaches through the whole world.")
                .at(1, "What lies in the open where it points comes to you.")
                .at(0, "What you name exists. If there is none, fate has put one where the stick points, as long as it is something that grows or lies around in the world.");
        GROWTH.grow("dream_divination", "Dream Divination")
                .at(6, "When you dream about somebody, you see through their eyes.")
                .at(4, "It takes no longer than a coin that falls.")
                .at(3, "It goes back a whole Minecraft day.")
                .at(2, "You dream with open eyes, about three things at once: the last three you picked.");
        GROWTH.grow("jam_fate", "Jam Fate")
                .at(1, "Two things at once, the last two you picked, and nothing cleanses it.")
                .at(0, "It takes everybody within 16 blocks of the target.");
        GROWTH.grow("walk_in_the_spirit_world", "Walk in the Spirit World")
                .at(1, "You walk with your body, and step out wherever you like.")
                .at(0, "You take everybody within 4 blocks along whether they like it or not, and in there everything you do is half as strong again.");
        // key 2
        GROWTH.grow("paper_daggers", "Paper Daggers")
                .at(7, "Any weapon: within 3 blocks they are a cane that knocks the enemy 4 blocks back, and thrown from above they are bricks that daze it for half a second.")
                .at(6, "Nobody raises a shield against a sheet of paper.")
                .at(5, "They fly back into your sleeve and cut whoever is in the way for half.")
                .at(4, "They turn into paper birds, and each looks for an enemy of its own.")
                .at(3, "3 seconds later every cut opens again, for a third.")
                .at(2, "One of them always gets through, whatever is in the way.")
                .at(1, "They leave your sleeve and arrive, from every side at once.")
                .at(0, "Every Lie of yours within 48 blocks throws one more, five at most.");
        GROWTH.grow("smile", "Smile")
                .at(7, "If your Reveal hits somebody before the show is over, they pay half of the bill.")
                .at(5, "A puppet pays the bill, if one is near you.")
                .at(3, "You can pay the bill 30 seconds later: sneak while the show ends.")
                .at(2, "Friends beside you smile along.")
                .at(1, "Whoever struck you last pays the bill.")
                .at(0, "There is no bill any more.");
        GROWTH.grow("somersault", "Somersault")
                .at(7, "When somebody strikes the image, it bursts into confetti and blinds them for a second.")
                .at(6, "The image wears the face of a creature you know: the last one you looked at.")
                .at(5, "It leaves two images.")
                .at(4, "12 blocks, and a second one in the air.")
                .at(3, "For 4 seconds you can go back to where you began: sneak in the air or use it again while you look at the ground.")
                .at(2, "You land wherever you look within 24 blocks.")
                .at(1, "Its end is tied to its beginning: look at an enemy, and you are there, strike, and never left.")
                .at(0, "It leaves an image for every enemy who saw it.");
        GROWTH.grow("paper_figurine", "Paper Figurine")
                .at(6, "It talks and behaves like you. Three fit into your sleeve.")
                .at(5, "It hangs on a thread: it goes where you look.")
                .at(4, "It can look like anybody: like the friend you look at.")
                .at(3, "It also takes what holds and curses you, and one sits in your chest in place of your heart: what kills others outright hits paper.")
                .at(2, "Your friends can carry one too: look at them.")
                .at(1, "Its death counts as yours: your enemies lose you for 30 seconds.")
                .at(0, "When you die, you get up as one that stands nearby, once a minute.");
        GROWTH.grow("illusion", "Illusion")
                .at(6, "The picture goes along with whoever it is meant for.")
                .at(5, "A Crowd: ten strangers stand between you and them, and each strikes once.")
                .at(4, "As large as a house and louder than thunder.")
                .at(2, "The End of the World: the sky comes down.")
                .at(1, "It can be tied to a creature: paint it on somebody, and it stays with them.")
                .at(0, "Somebody you made up. True at once for three times the price, and for five times it stays for good.");
        GROWTH.grow("hide_a_thing", "Hide a Thing")
                .at(6, "It hides a friend who stands still.")
                .at(5, "It hides your puppets.")
                .at(4, "A whole house.")
                .at(3, "No divination finds it.")
                .at(2, "It lasts until somebody touches it, or until you take it back.")
                .at(1, "What cannot be seen cannot be touched either.")
                .at(0, "Everybody forgets that it was ever there: creatures leave what you hide alone for good.");
        GROWTH.grow("reveal", "Reveal")
                .at(6, "The one who bows is a Lie, and you step out of another one of yours.")
                .at(5, "A creature that dies of it gets up once more and fights for you for 10 seconds.")
                .at(4, "Every enemy within 6 blocks of it that has a closed eye takes half.")
                .at(3, "Nobody remembers that it was you, and creatures do not turn on you for it.")
                .at(2, "No totem and no ward saves anybody from it.")
                .at(1, "No line of sight, anywhere within 64 blocks.")
                .at(0, "Only one eye opens again.");
        GROWTH.grow("false_thought", "False Thought")
                .at(3, "Everybody within 8 blocks of the target thinks the same.")
                .at(2, "It stays in a creature for a Minecraft day.")
                .at(1, "It can be laid on a thing: look at a block, and whoever touches it thinks it.")
                .at(0, "Everybody who can see you thinks it.");
        // key 3
        GROWTH.grow("air_bullet", "Air Bullet")
                .at(6, "A rifle: 64 blocks, and through the first enemy into the next.")
                .at(5, "A steam rifle: it breaks shields and throws whoever it hits 3 blocks back.")
                .at(4, "A cannon: it bursts and hits everybody within 3 blocks.")
                .at(3, "Coastal artillery: 128 blocks far, 5 blocks wide, and you choose how strong it is.")
                .at(2, "It bounces off walls twice, and each time it finds another enemy.")
                .at(1, "It starts one step away from its target, on the side it is not looking at.")
                .at(0, "One snap, and every enemy in sight gets a shot of its own.");
        GROWTH.grow("damage_transfer", "Damage Transfer")
                .at(6, "It brings back 60%.")
                .at(5, "The whole wound goes to a puppet, if you have one.")
                .at(4, "Or onto a paper figurine, and now sicknesses and poison go as well.")
                .at(3, "Curses go too, and a third of every blow before it lands.")
                .at(2, "It works on friends from 16 blocks away.")
                .at(1, "Half of the wound goes to an enemy.")
                .at(0, "All of it goes back to whoever did it, but a wound that took more than half of your health is too big for your hand.");
        GROWTH.grow("flaming_jump", "Flaming Jump")
                .at(6, "You can stay in the fire for 5 seconds before you come out.")
                .at(5, "You take a friend by the hand.")
                .at(4, "256 blocks, and any fire you lit yourself will do, seen or not.")
                .at(3, "1000 blocks, and it brings you things as well.")
                .at(2, "You strike out of the flame: your next blow does half as much again.")
                .at(1, "Any flame in this world that you have ever seen.")
                .at(0, "It is enough that a fire once burned there.");
        GROWTH.grow("control_flames", "Control Flames")
                .at(6, "You pull the fire out of somebody who burns and throw it on, 8 damage.")
                .at(5, "A ring of fire goes with you.")
                .at(4, "You need nothing that burns: flames come out of the air.")
                .at(3, "Where it has burned before, it burns again.")
                .at(2, "It burns only those you want to burn.")
                .at(1, "Fire and frost change places: your flames freeze, and water burns.")
                .at(0, "Every flame obeys you, whoever lit it.");
        GROWTH.grow("sleight_of_hand", "Sleight of Hand")
                .at(6, "What you hold and what an enemy holds change places for 10 seconds.")
                .at(5, "It reaches into closed chests, and nobody hears it.")
                .at(4, "Two enemies change what they are holding.")
                .at(3, "Whatever you once held is in your hand again for five minutes, even if it broke long ago.")
                .at(2, "You pull any ordinary thing out of your sleeve for five minutes.")
                .at(1, "Not the things change places but what they can do, for a minute.")
                .at(0, "What you exchange stays exchanged.");
        GROWTH.grow("two_places", "Two Places").at(0, "Five at once, into other worlds, until you untie them.");
        GROWTH.grow("no_way_out", "No Way Out").at(0, "Look at an enemy, and it is tied to them: all their ways lead to you.");
        GROWTH.grow("skip_the_middle", "Skip the Middle").at(0, "The life of an ordinary creature: it was born, and it is dead.");
        GROWTH.grow("another_target", "Another Target").at(0, "All enemies you can see at once.");
        GROWTH.grow("lend_a_concept", "Lend a Concept").at(0, "To a whole place too, when you look at the ground, and a stone in your hand takes somebody's Permission away.");
        GROWTH.grow("no_distance", "No Distance").at(0, "A second later it strikes once more for half, and then for a quarter.");
        // without doing anything
        GROWTH.grow("feeling_for_danger", "Feeling for danger")
                .at(8, "A whole second, and deep falls too.")
                .at(5, "You also feel who is about to do it.")
                .at(2, "You see it as a pale line in the air before it happens.")
                .at(0, "Nothing that means you harm comes as a surprise: from 32 blocks away, two seconds before.");
        GROWTH.grow("a_spark", "A spark between two fingers").at(7, "Control Flames takes over.");
        GROWTH.grow("acrobat", "Acrobat").at(7, "12 blocks.").at(6, "One more heart, and blows and shots 10% stronger.").at(5, "20 blocks.").at(4, "No fall hurts you.");
        GROWTH.grow("a_face_that_says_nothing", "A face that says nothing").at(1, "Not even a god knows what you think.");
        GROWTH.grow("the_air_pipe", "The air pipe").at(6, "20 blocks.").at(5, "60 blocks.").at(4, "As deep as you like.");
        GROWTH.grow("soft_bones", "Soft bones").at(5, "A quarter as long.").at(3, "Not at all.");
        GROWTH.grow("quick_hands", "Quick hands").at(4, "Nobody hears your steps when you walk either.").at(1, "Half as fast again.");
    }

    private FoolGrowth() {}
}
