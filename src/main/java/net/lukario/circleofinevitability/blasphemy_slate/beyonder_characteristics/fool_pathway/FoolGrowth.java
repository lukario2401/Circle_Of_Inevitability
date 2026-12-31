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
            WIPES = from(6, 15, 20, 27, 37, 50, 66, 88),
            WIPES_COST = from(6, 650, 1500, 3200, 5800, 8500, 11500, 15000),
            PULLS = from(5, 22, 30, 41, 56, 76, 102),
            PULLS_COST = from(5, 1600, 3400, 6200, 9500, 13000, 17000),
            WORMS_BITE = from(4, 36, 50, 68, 92, 124),
            WORMS_BITE_COST = from(4, 4500, 8000, 12000, 16000, 21000),
            MIRACLE = from(2, 90, 120, 160),
            MIRACLE_COST = from(2, 16000, 22000, 30000),
            SLEEVE = from(7, 2, 3, 4, 6, 8, 10, 12, 16),
            JUMP = from(7, 30, 40, 50, 256, 1000, 1000, 100000, 100000),
            WOUNDS = from(3, 45, 61, 83, 112),
            WOUNDS_SHARE = from(3, .3, .35, .4, .5),
            WOUNDS_COST = from(3, 9000, 13000, 18000, 24000),
            YESTERDAYS = from(3, 10, 12, 15, 20),
            /** Which part of the bill behind a Smile is left. */
            BILL = from(8, .8, .7, .6, .5, .4, .3, .2, .1, 0);

    /** The direct attacks have a price for every Sequence: it is never raised to a share of the bar. */
    static final java.util.Map<String, GrowthList.Numbers> PRICES = java.util.Map.ofEntries(java.util.Map.entry("throw_a_card", CARD_COST), java.util.Map.entry("let_them_out", WORMS_BITE_COST), java.util.Map.entry("struck_by_a_miracle", MIRACLE_COST), java.util.Map.entry("paper_daggers", DAGGERS_COST), java.util.Map.entry("air_bullet", BULLET_COST), java.util.Map.entry("reveal", REVEAL_COST), java.util.Map.entry("no_distance", NO_DISTANCE_COST), java.util.Map.entry("the_star", STAR_COST), java.util.Map.entry("wipe_the_face", WIPES_COST), java.util.Map.entry("pull_a_thread", PULLS_COST), java.util.Map.entry("old_wounds", WOUNDS_COST));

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
        // key 4
        GROWTH.grow("take_a_face", "Take a Face")
                .at(5, "You move and behave like them, so pets, golems and guards do not notice a thing.")
                .at(4, "Any beast that is about your size, and you can do what it does: you smell like a wolf, fall like a cat and run like a horse.")
                .at(3, "Any creature at all, and about half of what it has works: the wings of a Phantom, the gills of a fish.")
                .at(2, "For 3 Wishes even the Mythical Form of another Pathway, for 30 seconds.")
                .at(1, "Also something that never lived, such as a statue or a door: look at a block while you open the list.")
                .at(0, "The world believes it too, and the pets and beds of the other one are yours.");
        GROWTH.grow("no_face", "No Face")
                .at(5, "You grow false eyes where there were none. Nobody gets behind you, and whoever aims at your eyes hits nothing.")
                .at(4, "Your bones go as well, and you fit through a gap half a block wide.")
                .at(3, "Divination finds nobody either.")
                .at(2, "You give yourself new limbs, and every second a tenth of your health comes back.")
                .at(1, "You have no weight, no smell and no shadow, and nobody hears you.")
                .at(0, "Nobody remembers that they ever fought you.");
        GROWTH.grow("wipe_the_face", "Wipe the Face")
                .at(5, "Its mouth goes too: it says and casts nothing.")
                .at(4, "Its name: its own friends do not know it any more.")
                .at(3, "Its shape: disguises fall off, and so does the Mythical Form of anybody who is not stronger than you.")
                .at(2, "Its hands: it strikes half as hard, and neither draws, blocks nor eats.")
                .at(1, "The one beside it as well.")
                .at(0, "Itself: it forgets who it is, and its strongest ability is gone for 10 seconds.");
        GROWTH.grow("give_a_face", "Give a Face")
                .at(3, "It works on enemies too, and their friends strike at them.")
                .at(2, "A whole group at once.")
                .at(1, "To things as well: a chest looks like a stone, and a stone like a guard.")
                .at(0, "It stays, and a creature that wears it for a minute becomes what it looks like.");
        GROWTH.grow("small_as_a_bookmark", "Small as a Bookmark")
                .at(2, "You leap out of a pocket, and your next blow does twice as much.")
                .at(1, "As flat as a shadow on the wall, for as long as you like.")
                .at(0, "You can do it to an enemy, who spends 5 seconds between the pages of your book.");
        GROWTH.grow("body_and_spirit", "Body and Spirit").at(0, "Your hand is a body while the rest of you is a spirit, so you can strike.");
        GROWTH.grow("mythical_form", "Mythical Form")
                .at(3, "Six hundred worms, for a minute. You are three heaps at once: sneak to go to the one you look at. As long as one of them is left you don't die.")
                .at(2, "Complete, for 90 seconds: three blocks tall, and no madness. Tentacles that nobody sees drag every enemy within 10 blocks to you and take threads by themselves.")
                .at(1, "Two minutes. The Curtain goes along with you: nobody farther than 8 blocks away can aim at you, and inside your blows do a fifth more.")
                .at(0, "A cloak of fog with nobody in it, for as long as you like. Every 3 seconds one of its hems throws a card, snaps an Air Bullet or pulls a thread. All your Lies are you: sneak to go to the one you look at. Whoever looks at you loses an eye every 2 seconds.");
        // key 5
        GROWTH.grow("puppets", "Your puppets")
                .at(5, "One, and three once the potion is digested. Up to 100 blocks away: after ten minutes farther than that they fall over dead.")
                .at(4, "8, up to 256 blocks away. They get 15% stronger with every Sequence.")
                .at(3, "12, up to 1000 blocks away.")
                .at(2, "20, anywhere in this world.")
                .at(1, "30, in other worlds too.")
                .at(0, "40, anywhere.");
        GROWTH.grow("take_the_threads", "Take the Threads")
                .at(5, "8 blocks. In your hand after 5 seconds, yours after 30.")
                .at(4, "24 blocks, 3 and 15 seconds, from three enemies at the same time.")
                .at(3, "32 blocks, 2 and 10 seconds, through walls.")
                .at(2, "48 blocks, 1.5 and 5 seconds, from eight at once.")
                .at(1, "64 blocks, 1 and 3.5 seconds, and pain does not tear them any more.")
                .at(0, "96 blocks. It is enough that you look at them.");
        GROWTH.grow("pull_a_thread", "Pull a Thread")
                .at(4, "You tie a knot: the next enemy within 6 blocks takes the same, and for 4 seconds the two cannot get more than 4 blocks apart.")
                .at(3, "It flies where you look, up to 16 blocks.")
                .at(2, "Eight enemies at once.")
                .at(1, "Leather, wood, bone and string were alive once: its own boots, bow and shield turn on it, for a third on top.")
                .at(0, "You cut: an ordinary creature falls over dead, players and bosses cannot lift their arms for 2 seconds.");
        GROWTH.grow("give_an_order", "Give an Order")
                .at(4, "Three new ones: Speak, Take, Dress up.")
                .at(2, "Work: each gets a trade, a bed and a day like everybody else's.")
                .at(1, "Be me: they use your abilities without a worm.")
                .at(0, "You can say one word to a creature that is not yours, and it obeys for 5 seconds.");
        GROWTH.grow("through_its_eyes", "Through Its Eyes")
                .at(4, "It tells you what it knows, such as where its camp is and who sent it.")
                .at(3, "From any distance.")
                .at(2, "All of them at once, as lights in the dark.")
                .at(1, "What happens to the puppet no longer hurts you.")
                .at(0, "You are all of them at once, and cast from every one.");
        GROWTH.grow("worm_of_spirit", "Worm of Spirit")
                .at(3, "8 worms, and they bring your abilities of Sequence 4 too.")
                .at(2, "20 worms, and a puppet that has one gets up again once.")
                .at(1, "No puppet needs one now, so a worm makes it twice as strong instead.")
                .at(0, "A puppet that has one uses your abilities as well as you do.");
        GROWTH.grow("change_places", "Change Places")
                .at(3, "It happens by itself when a blow would kill you, for three times the price.")
                .at(2, "With any of your Lies as well.")
                .at(1, "It takes wounds and curses along, and leaves them there.")
                .at(0, "With whoever you look at, or two enemies change with each other.");
        GROWTH.grow("old_threads", "Old Threads").at(0, "On a battlefield everybody gets up who ever died there.");
        // key 6
        GROWTH.grow("something_is_wrong", "Something Is Wrong")
                .at(3, "Whoever runs away from it takes it along.")
                .at(2, "Every fourth ability in there goes wrong as well.")
                .at(1, "It stays at a place for a whole Minecraft day, and then the house is haunted. Three places at once.")
                .at(0, "It takes a whole village, and it looks back.");
        GROWTH.grow("let_them_out", "Let Them Out")
                .at(3, "Six hundred of them come out on all sides at once, 12 blocks far.")
                .at(2, "They have arms. Tentacles that nobody sees drag everybody to you and hold them for a second.")
                .at(1, "They lay threads. A creature that dies of them gets up as your puppet, if you have room for one.")
                .at(0, "You are in every one of them: use it once more within 3 seconds, look at the ground up to 32 blocks away, and you stand up there.");
        GROWTH.grow("go_unseen", "Go Unseen")
                .at(3, "It lasts until your third blow.")
                .at(2, "It covers friends beside you.")
                .at(1, "Nobody but your friends hears what you say either, not even gods whose name you speak.")
                .at(0, "Look at the ground, and you hide the place instead: 5 minutes, 16 blocks around, and nobody finds the way there.");
        GROWTH.grow("grant_a_wish", "Grant a Wish")
                .at(1, "You can hold 18 Wishes. Your puppets see wishes too, and fulfil them for you.")
                .at(0, "You can hold 36. You hear the wishes of everybody who prays to you, however far away.");
        GROWTH.grow("make_a_wish", "Make a Wish")
                .at(1, "Everything costs 1 Wish less, but at least 1.")
                .at(0, "Two at once, and when one twists, it twists against your enemies.");
        GROWTH.grow("struck_by_a_miracle", "Struck by a Miracle")
                .at(1, "You are shown two and take one: a tap takes the first, holding the key the second.")
                .at(0, "Somebody who saw it will tell the story, and that is worth a Wish to you.");
        GROWTH.grow("the_curtain", "The Curtain")
                .at(0, "It opens into your kingdom: a palace in the gray fog with nothing in it but rooms and doors, for two minutes. Everybody within 32 blocks is inside, and they have to find you.");
        // key 7
        GROWTH.grow("borrow_from_yesterday", "Borrow from Yesterday")
                .at(2, "12 times a day, and a friend you look at can borrow from their own.")
                .at(1, "15 times a day, and the next ability you have already used today is free.")
                .at(0, "20 times a day, and from tomorrow as well. That is twice as much, but tomorrow you will have a tenth less.");
        GROWTH.grow("call_it_up", "Call It Up")
                .at(2, "9 at once, 3 of them bosses or angels.")
                .at(1, "They come with a mind of their own, fight cleverly and answer one question: touch them.")
                .at(0, "For 60000 one of them stays for good, as if it had never died: look at it and use this once more. A dog that you lost comes home.");
        GROWTH.grow("hide_in_the_fog", "Hide in the Fog")
                .at(2, "Curses lose you in there.")
                .at(1, "You come out wherever you look, within 64 blocks.")
                .at(0, "You can leave an enemy in there for 10 seconds.");
        GROWTH.grow("fog_and_frost", "Fog and Frost")
                .at(2, "People walk through it whom you have fought, and whoever sees one closes an eye.")
                .at(1, "Whoever teleports out of the fog comes out in it.")
                .at(0, "It covers a village, and whoever dies in it can be called up at once.");
        GROWTH.grow("old_wounds", "Old Wounds")
                .at(2, "They remember how. The fire burns again, the poison poisons again, the broken leg is broken again.")
                .at(1, "They can be given away: the wounds of whoever has suffered most open on the one you look at.")
                .at(0, "All the way back. It counts everything since the fight began, and what has healed opens too.");
        GROWTH.grow("a_scene_from_the_past", "A Scene from the Past")
                .at(1, "The people of that time are there too, and they are on your side.")
                .at(0, "Two at the same time.");
        // without doing anything
        GROWTH.grow("feeling_for_danger", "Feeling for danger")
                .at(8, "A whole second, and deep falls too.")
                .at(5, "You also feel who is about to do it.")
                .at(2, "You see it as a pale line in the air before it happens.")
                .at(0, "Nothing that means you harm comes as a surprise: from 32 blocks away, two seconds before.");
        GROWTH.grow("a_good_memory", "A good memory").at(6, "Every face too.").at(3, "Every creature you have ever met, so that you can call it up.");
        GROWTH.grow("who_is_behind_the_door", "Who is behind the door").at(5, "16 blocks deep.").at(3, "You also learn who was there last.");
        GROWTH.grow("you_know_everybody", "You know everybody").at(5, "Puppets and parasites too.").at(2, "And things that are not what they look like.");
        GROWTH.grow("half_a_god", "Half a god").at(3, "Six more hearts.").at(2, "Eight.").at(1, "Ten.").at(0, "None: the body of a Fool is the weakest among the gods. A fifth of all damage still does not get through.");
        GROWTH.grow("fifty_heads", "Fifty heads").at(3, "Six hundred: a tenth as long.").at(2, "Five thousand: nothing takes hold of all of them.");
        GROWTH.grow("prayers", "Prayers").at(2, "In every world, and you hear what they wish for.").at(0, "You can answer all of them at once.");
        GROWTH.grow("getting_up_from_the_dead", "Getting up from the dead").at(1, "All of them are back on the day you advance.").at(0, "Six times.");
        GROWTH.grow("everything_grows_back", "Everything grows back").at(1, "3%.").at(0, "4%.");
        GROWTH.grow("a_spark", "A spark between two fingers").at(7, "Control Flames takes over.");
        GROWTH.grow("acrobat", "Acrobat").at(7, "12 blocks.").at(6, "One more heart, and blows and shots 10% stronger.").at(5, "20 blocks.").at(4, "No fall hurts you.");
        GROWTH.grow("a_face_that_says_nothing", "A face that says nothing").at(1, "Not even a god knows what you think.");
        GROWTH.grow("the_air_pipe", "The air pipe").at(6, "20 blocks.").at(5, "60 blocks.").at(4, "As deep as you like.");
        GROWTH.grow("soft_bones", "Soft bones").at(5, "A quarter as long.").at(3, "Not at all.");
        GROWTH.grow("quick_hands", "Quick hands").at(4, "Nobody hears your steps when you walk either.").at(1, "Half as fast again.");
    }

    private FoolGrowth() {}
}
