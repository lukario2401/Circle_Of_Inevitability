package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.menu.GrowthList;

import static net.lukario.circleofinevitability.menu.GrowthList.from;

/**
 * How everything a Darkness Beyonder has grows: one line for each ability, one .at(...) for each step. Hover texts, the guide and the chat
 * message on advancing read it from here (menu/GrowthList). What an ability does from a Sequence on is in the ability itself.
 * All damage is for a Night of 0: DarknessPathway.strike adds what the Night gives.
 */
final class DarknessGrowth {

    static final GrowthList GROWTH = GrowthList.of(DarknessPathway.PATHWAY);

    static final GrowthList.Numbers
            CRESCENT = from(9, 3.5, 5, 7, 10, 13, 16, 21, 27, 34, 42),
            CRESCENT_COST = from(9, 30, 45, 120, 320, 800, 1500, 2700, 4000, 5500, 7500),
            /** How far around a light Lights Out reaches. */
            LIGHTS = from(9, 3, 5, 5, 5, 5, 16, 16, 16, 16, 128),
            HAIR = from(4, 10, 13, 17, 22, 29),
            JAWS = from(4, 34, 46, 62, 84, 113),
            JAWS_COST = from(4, 4200, 7500, 11000, 15000, 20000),
            DOMAIN = from(4, 12, 16, 24, 40, 64),
            SWORD = from(3, 50, 68, 92, 124),
            SWORD_DRAW = from(3, 22000, 28000, 34000, 40000),
            SWORD_WAVE = from(3, 6000, 8500, 11000, 14000),
            CRY = from(8, 5, 5, 6, 7, 8, 10, 12, 14, 16),
            CRY_COST = from(8, 110, 260, 750, 1900, 3800, 7000, 10500, 14000, 18500),
            POEMS = from(8, 12, 14, 16, 20, 28, 64, 80, 100, 128),
            LULLABY = from(8, 6, 6, 7, 7, 8, 8, 9, 10, 10),
            UNDERTOW = from(7, 6, 8, 11, 15, 21, 29, 38, 50),
            UNDERTOW_TIDE = from(7, 1.5, 2, 2.5, 4, 5.5, 7.5, 10, 14),
            UNDERTOW_REACH = from(7, 10, 11, 12, 13, 14, 16, 18, 48),
            UNDERTOW_COST = from(7, 260, 800, 2200, 5000, 9000, 14000, 19000, 26000),
            LIMBS = from(7, 3, 4, 5, 7, 9, 12, 16, 21),
            LIMBS_COST = from(7, 240, 500, 900, 2400, 3400, 5000, 6500, 8000),
            KNELL = from(6, 14, 19, 26, 35, 47, 62, 82),
            KNELL_COST = from(6, 650, 1500, 3200, 5800, 8500, 11500, 15000),
            HUNT_RIDERS = from(5, 5, 8, 10, 12, 14, 16),
            HUNT = from(5, 6, 6, 7, 8, 9, 11),
            HUNT_COST = from(5, 2200, 5000, 9000, 14000, 19000, 26000),
            TOOTH = from(4, 30, 40, 54, 73, 98),
            CROSS = from(2, 48, 65, 88),
            CROSS_COST = from(2, 13000, 18000, 24000),
            PULL = from(7, 16, 24, 32, 40, 48, 56, 64, 100000),
            PULL_SLOWLY = from(7, 48, 72, 96, 160, 192, 224, 256, 100000),
            SOUL = from(7, 96, 128, 160, 512, 640, 768, 1000, 1000),
            WORLD = from(3, 40, 64, 96, 128),
            CURSE = from(4, 5, 8, 12, 25, 40),
            HAPPENS = from(4, 22, 30, 40, 54, 73),
            CHARGE = from(1, 75, 100),
            CHARGE_COST = from(1, 18000, 24000),
            IS_ME = from(1, 60, 80),
            AURA = from(3, 8, 12, 24, 48),
            FEAR = from(3, 50, 68, 92, 124),
            UNSEEN = from(3, 25, 34, 46, 62),
            FRIGHT = from(2, 45, 60, 80);

    static {
        GROWTH.grow("the_tide", "The Tide")
                .at(8, "Calm and Horror raise it by themselves.")
                .at(7, "Whoever is under dreams, and only a blow that takes a fifth of their health wakes them.")
                .at(6, "Spirits and everything else without a body sink as well, and the undead sink twice as fast.")
                .at(5, "Your spirits hit whoever stands in it 30% harder.")
                .at(4, "It rises without your touch, because your Night Domain is made of it.")
                .at(3, "Whoever goes under does not come up again: a creature melts, and everybody within 5 blocks gets 3 more. Players lose a quarter of their health, bosses a tenth.")
                .at(2, "Nobody misses whoever went under.")
                .at(1, "No totem, no ward and no second life brings anybody back out of it.")
                .at(0, "It has no shore: within 48 blocks of you light does not make it fall any more, unless it is the Sun's.");
        // key 1
        GROWTH.grow("black_crescent", "Black Crescent")
                .at(8, "At the end of its way it turns around and comes back through everybody for half.")
                .at(7, "Whoever sleeps takes double and sleeps on.")
                .at(6, "Half of its damage ignores armour, and it hits what has no body.")
                .at(5, "One of your spirits steers it: it bends up to 45 degrees toward the next enemy.")
                .at(4, "It rises from any dark spot within 6 blocks of the enemy you look at, behind its shield if you like.")
                .at(3, "Whoever it hits is in Horror for 2 seconds.")
                .at(2, "The hit does not show and nobody knows they were struck. All hidden wounds open together at your next other attack, or after 8 seconds, and do a quarter more.")
                .at(1, "No shield, no dodge and no lucky escape helps against it, and it leaves 1 Misfortune.")
                .at(0, "Every enemy you can see is struck by one out of its own shadow.");
        GROWTH.grow("lights_out", "Lights Out")
                .at(8, "Everything within 5 blocks of the light goes out.")
                .at(7, "Torches in hands go out too, and burning creatures and Blazes take 10 damage.")
                .at(6, "Where the light was, a patch of pitch darkness stays for 10 seconds, and in it your Night is 10 even at noon.")
                .at(5, "A spirit keeps watch: whatever is lit within 24 blocks in the next 30 seconds goes out again.")
                .at(4, "A whole house: 16 blocks, and through walls.")
                .at(3, "Whoever stood in that light is in Horror for 3 seconds.")
                .at(2, "Nobody notices that it got dark.")
                .at(1, "Each light that goes out leaves 1 Misfortune with whoever stood next to it, 3 at most.")
                .at(0, "A whole town: 128 blocks, and the light of other Pathways goes out as well.");
        GROWTH.grow("ask_the_night", "Ask the Night")
                .at(8, "You see how much health they have left.")
                .at(7, "You see who is asleep, and what they dream about.")
                .at(6, "It shows spirits, those that wander at night too, and whoever is close to losing control.")
                .at(5, "A spirit stays with the one you look at for 2 minutes, wherever they go.")
                .at(4, "A thin line runs from each enemy to the one it wants to strike next.")
                .at(3, "They feel that something looks at them, and are in Horror for 2 seconds.")
                .at(2, "Nothing stays hidden: not the invisible, not the concealed.")
                .at(1, "You see how much Misfortune each of them has.")
                .at(0, "No cast any more: it is always there, 128 blocks. The key switches it off and on.");
        GROWTH.grow("black_hair", "Black Hair")
                .at(3, "It takes three enemies at once, and they are in Horror as well as Calm.")
                .at(2, "Nobody can see the hair, not even the one it holds.")
                .at(1, "It holds what cannot be held: mist, shadows, giants, and whoever tries to teleport away.")
                .at(0, "Eight enemies, and creatures hang until you let go.");
        GROWTH.grow("wolfs_jaws", "Wolf's Jaws")
                .at(3, "They howl: everybody within 8 blocks is in Horror for 2 seconds.")
                .at(2, "A second head comes up under another enemy.")
                .at(1, "They leave a bad wound: for 10 seconds nothing heals it.")
                .at(0, "One pair of jaws for every enemy within 48 blocks who is in Horror or has 6 Tide.");
        GROWTH.grow("night_domain", "Night Domain")
                .at(3, "16 blocks. It comes with you, and the key takes you to any other spot in it for 2000.")
                .at(2, "24 blocks. From outside nobody sees or hears who is in it.")
                .at(1, "40 blocks, and both waters at once.")
                .at(0, "64 blocks, and it stays until you take it back.");
        GROWTH.grow("demonic_wolf", "Demonic Wolf")
                .at(3, "Three blocks tall, for 60 seconds. It howls when you begin: Horror for 4 seconds within 24 blocks. Whoever looks at it trembles for as long as they look.")
                .at(2, "Complete: a giant wolf on two legs with six hands, for 90 seconds. No madness any more, and four hands throw a Black Crescent each, every 4 seconds.")
                .at(1, "In black armour, for 2 minutes. Drawing the sword is free, every swing costs half, and killed in this form you only lose the form.")
                .at(0, "Darkness herself, for as long as you like. The scythe reaps every 10 seconds for a third of its damage, and whoever sees your eyes is Calm and in Horror at once.");
        GROWTH.grow("sword_of_darkness", "Sword of Darkness")
                .at(2, "You draw it without a sound, and from Concealment the first wave does half as much again.")
                .at(1, "Three swings, three meanings: asleep for 2 seconds, every good effect ends, half as much again and wards break.")
                .at(0, "The wave is a ring that runs 48 blocks in every direction.");
        GROWTH.grow("nightfall", "Nightfall").at(0, "The whole world, for 10 minutes.");
        // key 2
        GROWTH.grow("poems", "Every poem")
                .at(7, "14 blocks. You need no throat: no silence, no water and no blow stops you.")
                .at(6, "16 blocks. You sing: it goes on for 4 seconds after you stopped, and spirits and undead hear it too.")
                .at(5, "20 blocks. You do something else meanwhile, and a spirit recites a second poem for you at half strength.")
                .at(4, "28 blocks, and all of your Night Domain. Stuffed ears do not help any more.")
                .at(3, "64 blocks, a whole village. The light gets dim.")
                .at(2, "80 blocks. Whoever comes within 8 blocks of you and has not struck you yet is Calm.")
                .at(1, "100 blocks. Whoever resists a line gets 1 Misfortune for it.")
                .at(0, "128 blocks. Two poems at once, and nobody resists the fourth line.");
        GROWTH.grow("crimson_cry", "Crimson Cry")
                .at(7, "A third word. It needs no throat: no silence and no blow stops you.")
                .at(6, "A fourth word. They go through shields, and hit spirits and undead half as hard again.")
                .at(5, "A fifth word. The words fly by themselves while you already do something else.")
                .at(4, "A sixth word. In your Night Domain they come from every side.")
                .at(3, "A seventh word. Whoever was in Horror before you opened your mouth takes half as much again.")
                .at(2, "An eighth word. Only the one who is hit can hear you.")
                .at(1, "A ninth word. Every word leaves 1 Misfortune.")
                .at(0, "The whole line. The last word strikes everybody within 48 blocks at once.");
        GROWTH.grow("a_single_line", "A Single Line")
                .at(7, "24 blocks.")
                .at(6, "It also wakes a friend from charm, sleep or fear.")
                .at(5, "A spirit says it for you when somebody aims at you, once every 20 seconds.")
                .at(4, "Three enemies.")
                .at(3, "They are in Horror for 2 seconds.")
                .at(2, "What it breaks off is spent: they can begin no power for 6 seconds.")
                .at(1, "What it breaks off goes wrong and hits the one who began it.")
                .at(0, "Everybody within 48 blocks.");
        GROWTH.grow("tranquilize", "Tranquilize")
                .at(6, "Friends are healed by 2 with every line, and by 1 more with every Sequence.")
                .at(4, "It lowers madness by a step.")
                .at(3, "For 20 seconds nothing can put your friends to sleep or frighten them.")
                .at(1, "It washes off Misfortune.")
                .at(0, "It brings somebody back who has already lost control.");
        GROWTH.grow("lullaby", "Lullaby")
                .at(7, "Whoever goes under dreams what you want, without a cast of Shape the Dream.")
                .at(6, "All four lines give 7 Tide.").at(4, "All four lines give 8 Tide.")
                .at(3, "A village falls asleep, and nobody wakes from noise.")
                .at(2, "All four lines give 9 Tide.").at(1, "All four lines give 10 Tide.")
                .at(0, "They sleep until you say otherwise, players for 6 seconds.");
        GROWTH.grow("pacify", "Pacify")
                .at(6, "Spirits and undead sit down.")
                .at(5, "20% weaker and slower with each line.")
                .at(4, "A creature with less than a fifth of its health lies down and dies.")
                .at(3, "They stop healing.")
                .at(2, "25% weaker and slower with each line.")
                .at(1, "Bosses do not call for help any more.")
                .at(0, "Whoever lies limp has given up: your next blow does double.");
        GROWTH.grow("the_threat_of_horror", "The Threat of Horror")
                .at(6, "It goes through helmets and walls.")
                .at(5, "The Banshee in your teeth sings along: Horror for 1 more second.")
                .at(4, "What they run into in the dark hurts them for 10.")
                .at(3, "Those five Sequences below you, and creatures with less than 20 health, can die of it.")
                .at(2, "Each of them believes they are the only one who hears it.")
                .at(1, "Each line in Horror leaves 1 Misfortune, 3 at most.")
                .at(0, "They cannot look away from you.");
        GROWTH.grow("agitate", "Agitate")
                .at(5, "4 seconds for each line.")
                .at(4, "A blow that hits the crack does a third more.")
                .at(3, "They also strike themselves for a fifth of their damage.")
                .at(2, "They do not know that somebody sang.")
                .at(1, "A mishap for each of them at the end.")
                .at(0, "A blow that hits the crack does half as much again.");
        // key 3
        GROWTH.grow("undertow", "Undertow")
                .at(6, "Ghosts and people who turned into mist come along.")
                .at(5, "Your spirits keep them down at that spot for one second more.")
                .at(4, "It takes everybody in your Night Domain, however far away.")
                .at(3, "Whoever dies in it becomes water, and everybody near gets 3 Tide.")
                .at(2, "Nobody sees or hears it, and it spits them out wherever you look within 32 blocks, high up in the air too.")
                .at(1, "No totem and no ward saves anybody in it, and it leaves 2 Misfortune.")
                .at(0, "Bottomless: whoever has less than half of their health left after it never comes up again. For players it is a quarter, for bosses a tenth.");
        GROWTH.grow("nightmare_limbs", "Nightmare Limbs")
                .at(6, "They strike spirits too, and every third strike gives 1 Tide.")
                .at(5, "One of them can carry something: use somebody with an empty hand while you sneak.")
                .at(4, "The legs of a wolf: they reach eight blocks, have twice the health, and you run a third faster on them.")
                .at(3, "Whoever is struck by them is in Horror. A torn limb no longer hurts you.")
                .at(2, "Four arms in short black fur. Each holds a copy of the weapon in your hand and strikes with 40% of its damage on top.")
                .at(1, "They catch one arrow, bolt or thrown thing every second and throw it back.")
                .at(0, "They stay as long as you like, and one of them holds the scythe.");
        GROWTH.grow("pull_into_a_dream", "Pull into a Dream")
                .at(6, "24 blocks, 72 slowly. Three at once, if they stand together.")
                .at(5, "32 blocks, 96 slowly. You can move while you pull.")
                .at(4, "40 blocks, 160 slowly. Up to eight, all in the same dream.")
                .at(3, "That you stand in their dream at all is enough for Horror, and 40 damage for those two Sequences below you or more.")
                .at(2, "When they wake up they do not find out: for 2 seconds they still see the dream.")
                .at(1, "Each dream leaves 3 Misfortune.")
                .at(0, "With nobody before you, anybody you have ever met, at any distance.");
        GROWTH.grow("shape_the_dream", "Shape the Dream")
                .at(6, "A friend who dreams of Home gets 3 a second.")
                .at(5, "A second shape, one after the other, in the same dream.")
                .at(4, "One shape for everybody who shares a dream.")
                .at(3, "What they dreamed of follows them out and stands beside them for 10 seconds, one blow for 20.")
                .at(2, "The dream is locked: nobody else can wake them.")
                .at(1, "No ward helps against a dream.")
                .at(0, "Two shapes at once: the last two you chose.");
        GROWTH.grow("walk_in_dreams", "Walk in Dreams")
                .at(6, "128 blocks. You can sing out there: Requiem and Knell work from your soul.")
                .at(5, "160 blocks. Two of your spirits guard your body and strike whoever comes within 6 blocks of it, and you see nothing false afterwards.")
                .at(4, "512 blocks. Sneak while you go back, and you wake up where your soul is.")
                .at(3, "640 blocks. Sleepers you come past are in Horror.")
                .at(2, "768 blocks. Nobody finds your body meanwhile.")
                .at(1, "1000 blocks. If your body dies, you wake up out of the dark beside it, once.")
                .at(0, "You do not have to lie down: your body goes on fighting while you walk.");
        GROWTH.grow("nightmare_world", "Nightmare World")
                .at(2, "64 blocks. What you chose in Shape the Dream happens to everybody in it: The Chase, The Fall or Home.")
                .at(1, "96 blocks. What goes wrong in it goes wrong outside too: everybody leaves it with 2 Misfortune.")
                .at(0, "128 blocks, and it stays until you end it.");
        // key 4
        GROWTH.grow("requiem", "Requiem")
                .at(5, "Your spirits hum along: 1 more second for each that is out.")
                .at(4, "You put out a point of light, and for 8 seconds a ball of the deepest darkness stands there, 8 blocks around, in which voices recite. Whoever is in it gets 1 Tide a second. Spirits are at peace for good.")
                .at(3, "16 blocks.")
                .at(2, "Your presence is enough: whoever comes within 8 blocks and has not struck you is laid to rest.")
                .at(1, "Their bad luck stays awake: 1 Misfortune for every second they rest, 4 at most.")
                .at(0, "48 blocks around you, at a glance.");
        GROWTH.grow("knell", "Knell")
                .at(5, "Whoever dies of it leaves its spirit standing there for 10 seconds, and you can seal it.")
                .at(4, "It puts out the light of the soul: the strongest good effect on them ends.")
                .at(3, "Whoever survives it is in Horror for 3 seconds.")
                .at(2, "It hits what nobody can hit: the invisible, people of mist, and those in other worlds next to this one.")
                .at(1, "It rings 10% harder for each spirit and undead that serves you, up to 50%.")
                .at(0, "It rings for everybody within 48 blocks who is Calm, in Horror or asleep.");
        GROWTH.grow("seal_a_spirit", "Seal a Spirit")
                .at(4, "One spirit for every tooth you have, and that is 32.")
                .at(3, "No limit any more, and half of its health left is enough.")
                .at(2, "You pull spirits out of others: look at a friend who is controlled and they are free, look at a master of servants and it loses one.")
                .at(1, "The undead count as spirits.")
                .at(0, "Any spirit that is not above you comes when you call it, from 48 blocks.");
        GROWTH.grow("tap_a_tooth", "Tap a Tooth")
                .at(4, "Three can be out at once, and each stays half as long again.")
                .at(3, "Four at once. A second tap while it is out makes it do it again, for half the price.")
                .at(2, "Six at once, and nobody sees them but you.")
                .at(1, "Eight at once. They come by themselves when you need them.")
                .at(0, "All at once. What is in your teeth works without a tap: with a Feather Spirit you fly, with a Mud Spirit you sink into the ground when you sneak and look down, and with a Shapeshifting Spirit no creature strikes you first.");
        GROWTH.grow("wild_hunt", "Wild Hunt")
                .at(4, "24 blocks and 8 riders. You ride along if you like: you cross the whole lane, and nothing can hit you until you arrive.")
                .at(3, "28 blocks and 10 riders. They ride through walls, and whoever runs away from them is struck twice.")
                .at(2, "32 blocks and 12 riders. Nobody sees it coming, it is only a cold wind.")
                .at(1, "36 blocks and 14 riders. Spirits that wander near by join in, and at the end it turns around and comes back for half.")
                .at(0, "40 blocks and 16 riders. It hunts by itself for 20 seconds: every 5 seconds it rides to the next enemy within 48 blocks.");
        GROWTH.grow("break_a_tooth", "Break a Tooth")
                .at(3, "They are in Horror for 3 seconds as well.")
                .at(2, "The spirit is not lost: at the next dusk it is back.")
                .at(1, "Two teeth at once.")
                .at(0, "Four teeth at once.");
        GROWTH.grow("bloodline", "Bloodline")
                .at(3, "Half as strong and half as long again.")
                .at(2, "It also works on people who have turned into mist, shadow or light.")
                .at(1, "It works on everybody who has a spirit, at half strength.")
                .at(0, "It works on everybody.");
        GROWTH.grow("commander_of_spirits", "Commander of Spirits").at(0, "128 blocks, bosses sleep for 60 seconds, and what serves you stays with you.");
        // key 6
        GROWTH.grow("curse_of_misfortune", "Curse of Misfortune")
                .at(3, "8 Misfortune, and it is catching: whoever comes within 3 blocks of the star gets 2, once.")
                .at(2, "12 Misfortune, and nobody sees the star but you, not even the one who has it.")
                .at(1, "25 Misfortune, and the fate Pathways cannot turn away any Misfortune of yours: Wheel Of Fortune, Eternal Aeon and Eternal Edict.")
                .at(0, "40 Misfortune, for everybody you can see.");
        GROWTH.grow("let_it_happen", "Let It Happen")
                .at(3, "30 damage, and it is loud: everybody within 6 blocks of the star is in Horror for 2 seconds.")
                .at(2, "40 damage, and nobody knows that it was you.")
                .at(1, "54 damage, and the next three mishaps come one after the other.")
                .at(0, "73 damage, for every enemy with Misfortune within 64 blocks.");
        GROWTH.grow("ill_fated_ground", "Ill-Fated Ground")
                .at(1, "24 blocks, and it follows whoever has the most Misfortune.")
                .at(0, "48 blocks, and it stays until dawn.");
        GROWTH.grow("black_charge", "Black Charge").at(0, "100 damage, and three charges for one price, each where you look.");
        GROWTH.grow("your_misfortune_is_me", "Your Misfortune Is Me").at(0, "80 damage, twice a second, within 128 blocks.");
        GROWTH.grow("a_nations_misfortune", "A Nation's Misfortune").at(0, "As far as anybody can see, at least 20 Misfortune, and two disasters at once.");
        // key 5
        GROWTH.grow("dark_mist", "Dark Mist")
                .at(3, "Whoever walks into it is in Horror.")
                .at(2, "You are not in the mist any more: it stays behind as a lure, you are erased, and the blow out of it does three times as much.")
                .at(1, "Whoever strikes at the mist gets 2 Misfortune.")
                .at(0, "For you and all friends within 32 blocks.");
        GROWTH.grow("cut_the_ties", "Cut the Ties")
                .at(3, "Whoever held the other end is in Horror for 4 seconds.")
                .at(2, "You follow the tie back and see who held it, and where.")
                .at(1, "Whoever tries to find you gets 2 Misfortune each time.")
                .at(0, "Nothing can be tied to you any more.");
        GROWTH.grow("cross_out", "Cross Out")
                .at(1, "Wards, barriers and domes on the line are gone, and cannot be put up again for 30 seconds.")
                .at(0, "Draw a second line within 3 seconds: whoever both have crossed takes three times as much.");
        GROWTH.grow("erase", "Erase")
                .at(1, "They come back where you look at that moment, up to 32 blocks away, and bring 3 Misfortune with them.")
                .at(0, "Everybody your eyes meet for one second. Creatures do not come back at all if you do not want them to.");
        GROWTH.grow("erase_a_part", "Erase a Part")
                .at(1, "Two parts at once, and 128 blocks of a wall.")
                .at(0, "A whole house, 32 blocks of ground, or one effect: cross out Regeneration, and nobody near you regenerates for a minute.");
        GROWTH.grow("unwritten", "Unwritten")
                .at(1, "The next two abilities, and whoever tried pays double.")
                .at(0, "For 30 seconds more, nothing it has already used in this fight works a second time.");
        GROWTH.grow("reveal", "Reveal")
                .at(1, "What happened here goes back a whole day, and everybody near you sees it.")
                .at(0, "128 blocks, and what you revealed cannot be hidden again for 5 minutes.");
        GROWTH.grow("concealed_world", "Concealed World")
                .at(1, "They are sealed twice as long, and the well moves once.")
                .at(0, "All enemies you see within 48 blocks.");
        // key 7
        GROWTH.grow("horror_aura", "Horror Aura")
                .at(2, "12 blocks, and you choose who feels it. Whoever looks into your eyes is Calm and in Horror at once, so they sink whatever they do.")
                .at(1, "24 blocks, and every time somebody trembles they get 1 Misfortune, 5 at most.")
                .at(0, "48 blocks, and the first thing anybody does when they see you breaks off.");
        GROWTH.grow("the_look", "The Look")
                .at(2, "Calm and Horror together, and through walls.")
                .at(1, "Everybody you see in front of you, for half the time.")
                .at(0, "Everybody who sees you, whether you look or not.");
        GROWTH.grow("your_deepest_fear", "Your Deepest Fear")
                .at(2, "68 damage, and nobody else can see it, so nobody can help.")
                .at(1, "92 damage, and it cannot be seen through any more, only outrun.")
                .at(0, "124 damage, and it stays until one of you is dead: it goes after them and strikes again every 8 seconds.");
        GROWTH.grow("something_in_the_dark", "Something in the Dark")
                .at(2, "34 damage, and it puts out one light every 2 seconds, so the light does not stay safe.")
                .at(1, "46 damage, and it carries off whoever it touches three times, about 16 blocks away, alone.")
                .at(0, "62 damage, and there are as many as there are enemies.");
        GROWTH.grow("dead_of_fright", "Dead of Fright")
                .at(1, "60 damage, and creatures with less than a third of their health die.")
                .at(0, "80 damage, creatures with less than half of their health die, and it reaches 48 blocks.");
        // passives
        GROWTH.grow("sleepless", "Sleepless")
                .at(6, "A nap fills half of your bar, once a night.")
                .at(3, "Friends within 16 blocks do not have to sleep either.")
                .at(0, "You do not sleep, others do: whoever tries to put you to sleep falls asleep for 3 seconds.");
        GROWTH.grow("eyes_of_the_night", "Eyes of the night")
                .at(7, "No fog and no smoke hides anything from you.")
                .at(4, "Blindness and darkness do nothing to you.")
                .at(2, "Whoever hides within 32 blocks is a faint outline for you.");
        GROWTH.grow("feeling_for_danger", "Feeling for danger")
                .at(8, "24 blocks.")
                .at(6, "Spirits too.")
                .at(4, "You smell danger: 1.5 seconds before a blast, a shot or an ability hits you. And you notice when somebody touches your luck.")
                .at(2, "Anybody of Sequence 2 or above who hides within 128 blocks.")
                .at(0, "128 blocks, in the light too, and whoever means you harm does not stay hidden.");
        GROWTH.grow("you_see_spirits", "You see spirits")
                .at(4, "They tell you when something lies hidden near by.")
                .at(1, "They bow before you.");
        GROWTH.grow("trained_by_night", "Trained by night")
                .at(7, "One more heart, and 5% stronger.").at(6, "One more heart, and 5% stronger.").at(5, "One more heart, and 5% stronger.");
        GROWTH.grow("two_things_at_once", "Two things at once").at(4, "Three.").at(1, "Four.").at(0, "As many as you like.");
        GROWTH.grow("half_a_god", "Half a god").at(3, "Two more hearts.").at(2, "Two more hearts.").at(1, "Two more hearts.").at(0, "Two more hearts.");
        GROWTH.grow("prayers", "Prayers").at(2, "From every world.").at(0, "You can answer all of them at once.");
        GROWTH.grow("peace", "Peace").at(1, "Beyonder creatures below Sequence 4 do not begin either.").at(0, "In the village where you have your bed no monster appears by itself.");
        GROWTH.grow("nobody_copies_you", "Nobody copies you").at(0, "The image fights for you at once.");
        GROWTH.grow("body_of_a_knight", "Body of a Knight").at(0, "Nothing made of darkness hurts you at all.");
        GROWTH.grow("servant_of_darkness", "Servant of Darkness").at(0, "You cannot die in the dark at all. Whoever wants to kill you has to bring light.");
    }

    private DarknessGrowth() {}
}
