package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.AbilityCharge;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.OnceBitten;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Fool Pathway: what you say becomes true as soon as somebody believes it. Not the Miracle Invoker, which is the old Fool. Here are key 1 Destiny and the
 * Spirit World (Sequence 9), key 2 Fooling (8), key 3 Grafting (7), key 4 Shapeshifting (6), key 5 Puppetry (5), key 6 Miracles and Mysteries (4) and key 7 History (3). The book: docs/pathways/fool_pathway/FOOL.md.
 *
 *   FiveEyes                       what a mind that is fooled cannot answer any more, 0 to 5
 *   Lies                           something false that comes true for whoever believes it
 *   FoolGrowth                     how everything grows: hover texts, the guide and the chat read it (menu/GrowthList)
 *   Deck, SpiritVision, Coin, Dowsing, Dreams, JamFate, SpiritWalk, SevenLights, Sentences      key 1 (one more card, question, dream, jam, light or sentence: one block)
 *   PaperDaggers, Smile, Somersault, Figurines, Painting, HideAThing, Reveal, FalseThought, FoolTheWorld      key 2 (one more picture or thought: one block)
 *   AirBullet, DamageTransfer, FlamingJump, ControlFlames, SleightOfHand, TwoPlaces, NoWayOut, SkipTheMiddle, AnotherTarget, LendAConcept, NoDistance, TheStar      key 3
 *   TakeAFace, NoFace, WipeTheFace, GiveAFace, Bookmark, BodyAndSpirit, ChangeThePlace      key 4 (one more gift of a creature or place: one block)
 *   Puppets, Orders, PuppetPowers      the puppets, what they do all day, and which of your abilities they can use (one more: one block)
 *   TakeThreads, PullAThread, GiveAnOrder, ThroughItsEyes, WormOfSpirit, ChangePlaces, OldThreads, ThreadsOfAConcept      key 5
 *   SomethingIsWrong, LetThemOut, GoUnseen, GrantAWish, MakeAWish, StruckByAMiracle, TheCurtain      key 6 (one more wish, miracle or door: one block)
 *   Yesterday, CallItUp, HideInTheFog, FogAndFrost, OldWounds, Scenes      key 7 (one more scene, depth or question: one block)
 *   Wishes, City, Kingdom          what has been earned, the city one can wish for, and the palace behind the Curtain
 *   FoolPassives, FoolEvents       what one has without doing anything, and everything that listens to the world
 *   FoolPermissions, Authority, FoolForms      what nobody near you does without your leave, and the Mythical Form
 *   GoodMemory, Seeing, Prayers, Returns, CarefulWhatYouSay      the passives that are more than a line
 *   FoolRituals, FoolAscension, FoolMatchups      how one advances, the second in which the world forgets, and how this Pathway meets the others
 *   FoolMobs, FoolGuide            the creatures of this Pathway; what /beyonder guide says
 *
 * To add an ability: write its cast (it returns AbilityWheel.Result), add a line to a key below and one to FoolGrowth. Its icon is ability_menus/fool_pathway/<id>.
 */
public final class FoolPathway {

    public static final String PATHWAY = "Fool";
    static final float DAMAGE_GROWS = .15f, REACH_GROWS = .1f, TIME_GROWS = .1f, SHUT = 1.25f, IN_THERE = 1.5f;
    /** Ticks between two casts, for how long the same hold does nothing to somebody after it has ended, and from when on a press counts as holding the key. */
    static final int PACE = 8, ONCE = 120, HELD = 6;
    /** How long key 1 can be held (network/AbilityKeys): it fires when it is let go. */
    public static final int HOLD = 40;
    private static final Map<UUID, Long> CAST = new HashMap<>();

    /** What each entry does before it grows, for the guide. */
    static final Map<String, String> DOES = new LinkedHashMap<>();

    static final AbilityWheel DESTINY_KEY = destinyKey();
    static final AbilityWheel FOOLING_KEY = foolingKey();
    static final AbilityWheel GRAFTING_KEY = graftingKey();
    static final AbilityWheel SHAPES_KEY = shapesKey();
    static final AbilityWheel PUPPETS_KEY = puppetsKey();
    static final AbilityWheel MYSTERIES_KEY = mysteriesKey();
    static final AbilityWheel HISTORY_KEY = historyKey();

    static {
        FiveEyes.init();
        Smile.init();
        JamFate.init();
        SevenLights.init();
        Sentences.init();
        HideAThing.init();
        FalseThought.init();
        FoolTheWorld.init();
        SpiritWalk.init();
        TwoPlaces.init();
        LendAConcept.init();
        Reveal.init();
        FoolPassives.init();
        TakeAFace.init();
        NoFace.init();
        Bookmark.init();
        BodyAndSpirit.init();
        ChangeThePlace.init();
        Puppets.init();
        ThroughItsEyes.init();
        SomethingIsWrong.init();
        GoUnseen.init();
        GrantAWish.init();
        MakeAWish.init();
        TheCurtain.init();
        Yesterday.init();
        CallItUp.init();
        HideInTheFog.init();
        FogAndFrost.init();
        Scenes.init();
        FoolPermissions.init();
        FoolForms.init();
        Returns.init();
        Prayers.init();
        CarefulWhatYouSay.init();
        GoodMemory.init();
        FoolRituals.init();
        FoolAscension.init();
        FoolMatchups.init();
    }

    private FoolPathway() {}

    private static AbilityWheel destinyKey() {
        AbilityWheel key = wheel("fool_destiny", "Destiny and the Spirit World");
        add(key, "throw_a_card", "Throw a Card", 9, 30, Deck::cast,
                "You carry an invisible tarot deck, and the next card lies face up in the corner of your screen. It flies straight and silent, cuts like a knife, and then it comes true. Thrown at the ground it goes under the deck and does nothing.")
                .opens(Deck::choose).costBy(Deck::price);
        add(key, "spirit_vision", "Spirit Vision", 9, 40, SpiritVision::cast,
                "For a minute you see ghosts and spirits, how healthy everybody is by the colour around them, and their mood: red is angry, yellow is afraid, blue is calm. In the dark you can make out the step under your feet.")
                .free(SpiritVision::isOn);
        add(key, "flip_a_coin", "Flip a Coin", 9, 30, Coin::cast,
                "Ask a question that has a yes or a no. Heads is yes, and the coin does not lie.").opens(Coin::choose);
        add(key, "dowsing_rod", "Dowsing Rod", 9, 60, Dowsing::cast,
                "Say the name of a thing, and the stick in your hand pulls toward the nearest one: a block, an item in a chest, a creature, a village, a biome. 64 blocks far, twice as far with every Sequence.").free(Dowsing::holds);
        add(key, "dream_divination", "Dream Divination", 9, 90, Dreams::cast,
                "Close your eyes for five seconds and dream about one thing: a place, the other side of a wall, a thing, somebody, or yourself.").opens(Dreams::choose);
        add(key, "jam_fate", "Jam Fate", 2, 14000, JamFate::cast,
                "For 20 seconds something becomes far more or far less likely for somebody within 32 blocks.").opens(JamFate::choose).notCopyable();
        add(key, "walk_in_the_spirit_world", "Walk in the Spirit World", 2, 12000, SpiritWalk::cast,
                "Your spirit leaves your body and walks where all colours are too bright and no direction is certain. It is eight times as fast, walls mean nothing, and only those who see spirits can see you. Stay at a place for five seconds and your body comes after you. Until then it can be hurt.")
                .free(SpiritWalk::walks).notCopyable();
        add(key, "the_seven_lights", "The Seven Lights", 0, 50000, SevenLights::cast,
                "Call one of the seven pure Lights of the Spirit World. It stays for 30 seconds, and only one comes at a time.").opens(SevenLights::choose).notCopyable();
        add(key, "speak_the_future", "Speak the Future", 0, 60000, Sentences::cast,
                "Say a sentence in the chat, where everybody can read it. It comes true, and something else comes true with it. Each sentence works once in ten minutes. You can also type it yourself.").opens(Sentences::choose).notCopyable();
        return key;
    }

    private static AbilityWheel foolingKey() {
        AbilityWheel key = wheel("fool_fooling", "Fooling");
        add(key, "paper_daggers", "Paper Daggers", 8, 100, PaperDaggers::cast,
                "Sheets of paper as hard as steel. You pull them out of your sleeve and they fly one after the other. They stick in stone and stay for 10 seconds, as steps for you to climb.");
        add(key, "smile", "Smile", 8, 100, Smile::cast,
                "You smile, and for 4 seconds nothing hurts you. Whoever strikes you meanwhile closes an eye. Then the show is over and you get the bill: 80% of the damage at once, 10% less with every Sequence, and it can kill you. Your face needs ten seconds of rest afterwards.")
                .needs(Smile::waits).notCopyable();
        add(key, "somersault", "Somersault", 8, 60, Somersault::cast,
                "You turn over in the air, up to 6 blocks in any direction or over somebody's head, and nothing hits you while you turn. Where you stood an image of you stays for 2 seconds and laughs. It is a Lie.").free(Somersault::goesBack);
        add(key, "paper_figurine", "Paper Figurine", 7, 400, Figurines::cast,
                "Sneak while you use it, or look away from the ground, and you fold a small figure: 2 seconds. In your sleeve it takes the next blow that would cost you a third of your health, and you stand 8 blocks away. Look at the ground, and one gets up there and looks like you. Once somebody believes it, it fights half as hard as you do.")
                .free(Figurines::places).notCopyable();
        add(key, "illusion", "Illusion", 7, 200, Painting::cast,
                "Paint something into the world, up to 24 blocks away and 5 blocks wide, with colours, sounds and smells.").opens(Painting::choose).costBy(Painting::price);
        add(key, "hide_a_thing", "Hide a Thing", 7, 150, HideAThing::cast,
                "For a minute nobody can see a block, a chest, a door, something on the ground, or, when you look at nothing, the clothes you wear.").free(HideAThing::takesBack);
        add(key, "reveal", "Reveal", 7, 260, Reveal::cast,
                "You bow and snap your fingers, and an enemy within 24 blocks sees through everything at once. That is what hurts: the more of its eyes were closed, the harder. Then all of them are open again. Whoever else watches within 16 blocks closes one. No armour and no shield helps, and nothing hits you while you bow.");
        add(key, "false_thought", "False Thought", 4, 6000, FalseThought::cast,
                "Lay a thought into somebody's head within 24 blocks, and they take it for their own. It works on whoever has an eye closed already. Whoever does what it says closes another.").opens(FalseThought::choose);
        add(key, "blind_stupidity", "Blind Stupidity", 0, 60000, FoolTheWorld::blind,
                "All five eyes of every enemy in sight close at once. Rank does not count here, not even for gods.").notCopyable();
        add(key, "fool_time", "Fool Time", 0, 55000, FoolTheWorld::time,
                "For 6 seconds time is not sure what comes first. Whatever your enemies do lands where you stood two seconds ago, what you begin is finished at once, and where time stands still you walk on.").needs(player -> FoolTheWorld.waits(player, "time")).notCopyable();
        add(key, "fool_history", "Fool History", 0, 55000, FoolTheWorld::history,
                "You and the you of ten seconds ago change places. The wounds, the curse, the cage: all of that happened to the other one. An image of you stays in your place and goes on taking it.").needs(player -> FoolTheWorld.waits(player, "history")).notCopyable();
        add(key, "fool_fate", "Fool Fate", 0, 55000, FoolTheWorld::fate,
                "Choose an enemy within 48 blocks. For 30 seconds fate takes it for you, and whatever would happen to you happens to it.").needs(player -> FoolTheWorld.waits(player, "fate")).notCopyable();
        return key;
    }

    private static AbilityWheel graftingKey() {
        AbilityWheel key = wheel("fool_grafting", "Grafting");
        add(key, "air_bullet", "Air Bullet", 7, 150, AirBullet::cast,
                "You snap your fingers, and the air does the rest. It flies 40 blocks, and nobody can see air.").opens(AirBullet::choose).costBy(AirBullet::price);
        add(key, "damage_transfer", "Damage Transfer", 7, 180, DamageTransfer::cast,
                "Put your hand on the wound you have just got and move it to an arm or a leg. Half of the health it cost you comes back. Each wound can be moved once, and you can move one every 2 seconds. It works for a friend you look at as well.").needs(DamageTransfer::waits);
        add(key, "flaming_jump", "Flaming Jump", 7, 120, FlamingJump::cast,
                "Step into a fire and out of another one that you look at within 30 blocks: a campfire, a torch, somebody who is burning. No flame burns you while you do it.");
        add(key, "control_flames", "Control Flames", 7, 130, ControlFlames::cast,
                "Light, put out, whip or hold back every flame within 30 blocks. As a whip it does 4 damage and sets on fire. A fireball or a blast that is about to go off waits for 2 seconds.").opens(ControlFlames::choose);
        add(key, "sleight_of_hand", "Sleight of Hand", 7, 120, SleightOfHand::cast,
                "Something within 6 blocks, on the ground, on a wall or in an open chest, is in your pocket now, and nobody noticed.").opens(SleightOfHand::choose);
        add(key, "two_places", "Two Places", 1, 28000, TwoPlaces::cast,
                "Tie the place you look at to a place you have been to. For 2 minutes there is an opening three blocks wide, and whoever walks through it is there.").opens(TwoPlaces::choose).free(TwoPlaces::unties).notCopyable();
        add(key, "no_way_out", "No Way Out", 1, 30000, NoWayOut::cast,
                "Tie the end of every way to its beginning. For 30 seconds whichever enemy leaves a circle of 16 blocks comes back in on the other side, and so does every shot.").notCopyable();
        add(key, "skip_the_middle", "Skip the Middle", 1, 26000, SkipTheMiddle::cast,
                "Tie the beginning of something to its end. A furnace, a potion, a field, a young animal: it is done. A long cast, a drawn bow, a fuse: it is over before it did anything. A curse or a sickness on you or a friend has passed. Your own meal, or your own sleep in bed: you have had it.")
                .notCopyable();
        add(key, "another_target", "Another Target", 1, 28000, AnotherTarget::cast,
                "For 20 seconds everything this enemy aims at you is aimed at something else. Look at the enemy, then at what it shall be: another enemy, a stone, or itself.").free(AnotherTarget::picks).notCopyable();
        add(key, "lend_a_concept", "Lend a Concept", 1, 24000, LendAConcept::cast,
                "Tie an idea to somebody within 32 blocks for 30 seconds, or to yourself when you look at nobody. It comes from the thing in your hand: a feather is light, an anvil is heavy, a clock is slow.").notCopyable();
        add(key, "no_distance", "No Distance", 1, 17000, NoDistance::cast,
                "You strike into the empty air, and the blow has already arrived, within 64 blocks. No way, no wall, no shield, no armour and no moment in which one could step aside. The damage of the weapon in your hand comes on top.");
        add(key, "the_star", "The Star", 0, 70000, TheStar::cast,
                "For 3 seconds you are a star. Everybody within 32 blocks is drawn to you and takes 20 damage every second. Then it goes out: 250 to all of them, and the ground glows for 10 seconds. One blow that takes a quarter of your health meanwhile puts it out in your own hands, and you lose half of your health.")
                .notCopyable();
        return key;
    }

    private static AbilityWheel shapesKey() {
        AbilityWheel key = wheel("fool_shapeshifting", "Shapeshifting");
        add(key, "take_a_face", "Take a Face", 6, 500, TakeAFace::cast,
                "Look at somebody for three seconds, and you remember them for good. Choose a face from your list and you have it, with the body, the voice, the clothes and the smell. A head taller or shorter than you are, no more. It is a Lie.")
                .opens(TakeAFace::choose).free(TakeAFace::wears).notCopyable();
        add(key, "no_face", "No Face", 6, 600, NoFace::cast,
                "Your face is smooth: no eyes, no nose, no mouth. For 30 seconds nobody can name, describe or remember you. Stares do not find you, no blow is critical, and creatures that lose sight of you do not look for you.");
        add(key, "wipe_the_face", "Wipe the Face", 6, 650, WipeTheFace::cast,
                "You pass your hand over somebody's face within 16 blocks, and it is gone for three seconds, with everything that belongs to it. First of all its eyes: it sees nothing but what stands right in front of it.");
        add(key, "give_a_face", "Give a Face", 4, 5000, GiveAFace::cast,
                "A friend or a puppet gets a face from your list for two minutes.").opens(GiveAFace::choose).notCopyable();
        add(key, "small_as_a_bookmark", "Small as a Bookmark", 3, 8000, Bookmark::cast,
                "You shrink into a piece of flesh no larger than a bookmark, for two minutes at most. You slip through keyholes, lie in a picture frame or travel in the pocket of whoever picks you up, and you see and hear everything.")
                .free(Bookmark::is).notCopyable();
        add(key, "body_and_spirit", "Body and Spirit", 1, 18000, BodyAndSpirit::cast,
                "There is no border any more between your body and your spirit. One press, and you are all spirit: walls, blades and chains go through you, but you can neither strike nor cast. One more, and you stand there again. 2000 a second.")
                .free(BodyAndSpirit::is).notCopyable();
        add(key, "change_the_place", "Change the Place", 0, 65000, ChangeThePlace::cast,
                "Tie an idea to the land. For a minute everything within 48 blocks is what you say it is. Afterwards every block is back.").opens(ChangeThePlace::choose).free(ChangeThePlace::endsHere).notCopyable();
        return key;
    }

    private static AbilityWheel puppetsKey() {
        AbilityWheel key = wheel("fool_puppetry", "Puppetry");
        add(key, "take_the_threads", "Take the Threads", 5, 900, TakeThreads::cast,
                "Look at somebody and pull their threads into your hand, one after the other. First they get a third slower and weaker, then they belong to you. Every closed eye makes it faster. Pain tears threads: after a blow that takes a tenth of its health you have to begin again. A player is led for 3 seconds, a boss stands still.")
                .notCopyable();
        add(key, "pull_a_thread", "Pull a Thread", 5, 1600, PullAThread::cast,
                "You take hold of one of the black threads that rise from everything alive, up to 24 blocks away, and pull. Its own arm strikes it as hard as it can. Armour does not help, because the blow comes from inside. It never tears the threads you are taking.");
        add(key, "give_an_order", "Give an Order", 5, 300, GiveAnOrder::cast,
                "Tell the puppet you look at what to do, or all of them.").opens(GiveAnOrder::choose).notCopyable();
        add(key, "through_its_eyes", "Through Its Eyes", 5, 500, ThroughItsEyes::cast,
                "Slip into one of your puppets within 64 blocks. You see, hear and feel what it does, and you steer it. Your own body stands there with closed eyes meanwhile. The same key brings you back.")
                .opens(ThroughItsEyes::choose).free(player -> ThroughItsEyes.in(player) != null).notCopyable();
        add(key, "worm_of_spirit", "Worm of Spirit", 4, 2500, WormOfSpirit::cast,
                "Put one of your worms into a puppet. Now it can use your own abilities from Sequence 9 to 5, half as strong and for your spirituality. You have 4 worms to give. When it dies you lose a twentieth of your health, and when more than six die within a minute you lose your mind as well.")
                .notCopyable();
        add(key, "change_places", "Change Places", 4, 2000, ChangePlaces::cast,
                "You and a puppet within 256 blocks change places in the blink of an eye, with or without what you wear.").opens(ChangePlaces::choose).notCopyable();
        add(key, "old_threads", "Old Threads", 1, 24000, OldThreads::cast,
                "Whatever was alive once gets its threads back, gets up and obeys: bones, wood, leather, a field, bread. Everything within 8 blocks of where you look.").notCopyable();
        add(key, "threads_of_a_concept", "Threads of a Concept", 0, 60000, ThreadsOfAConcept::cast,
                "Even a storm has threads now. Whatever an enemy's power has made within your reach is yours and turns on its maker: a storm, a field of ice, a barrier, a curse, a falling star, or somebody who has turned into an idea.").notCopyable();
        return key;
    }

    private static AbilityWheel mysteriesKey() {
        AbilityWheel key = wheel("fool_mysteries", "Miracles and Mysteries");
        add(key, "something_is_wrong", "Something Is Wrong", 4, 7000, SomethingIsWrong::cast,
                "It is nothing you could point at. For 20 seconds the lamps within 16 blocks go dim and bright, a door that was shut is open, and steps come a little too late. Every enemy in there closes an eye every 4 seconds, and one blow in four is meant for the wrong person.")
                .notCopyable();
        add(key, "let_them_out", "Let Them Out", 4, 4500, LetThemOut::cast,
                "You open your sleeve, and there they are: small transparent worms that nobody should look at for long. They pour over everybody in front of you, 8 blocks far, bite, and crawl back into you. A third of the damage heals you, and everybody they touch closes an eye.")
                .free(LetThemOut::standsUp);
        add(key, "go_unseen", "Go Unseen", 4, 5000, GoUnseen::cast,
                "For 30 seconds nobody pays attention to you. Creatures look past you, and nobody can tell your Sequence. Your first blow ends it.").notCopyable();
        add(key, "grant_a_wish", "Grant a Wish", 2, 4000, GrantAWish::cast,
                "A small star floats over everybody who wishes for something. Read it, fulfil it in any way you like, and you have earned Wishes. Or let it come true on the spot, for 1 Wish of your own. Another player you ask. The same one has the same wish once in three days.")
                .free(GrantAWish::reads).notCopyable();
        add(key, "make_a_wish", "Make a Wish", 2, 12000, MakeAWish::cast,
                "Spend what you have earned on a miracle for yourself. The bigger the wish, the more it twists: of those worth 3 and more, one in three comes out a little differently. With a limit it is half as strong and never twists.").opens(MakeAWish::choose).notCopyable();
        add(key, "struck_by_a_miracle", "Struck by a Miracle", 2, 16000, StruckByAMiracle::cast,
                "The least likely thing that can happen to somebody happens to the enemy you look at, within 32 blocks, and to everybody within 4 blocks of it. No shield and no dodge. You don't know what it will be, and neither does any prophet, because there is no reason for it.");
        add(key, "the_curtain", "The Curtain", 1, 36000, TheCurtain::cast,
                "A thin shadow falls around you like a curtain, 24 blocks wide, for 40 seconds. Nobody gets in or out, and nobody outside sees, hears or divines anything. Inside you do a fifth more damage, and every enemy closes an eye every 6 seconds. The same key opens it.")
                .free(TheCurtain::open).notCopyable();
        add(key, "mythical_form", "Mythical Form", 4, 13000, FoolForms::cast,
                "You fall apart into fifty small transparent worms that nobody should look at, held together by black threads in the shape of a person. For 40 seconds blows go through you and do 40% less, everything within 12 blocks is wrong, and the worms bite whoever is nearest. It costs you your mind a little, and when it ends you are weak for 20 seconds. The same key ends it.")
                .free(FoolForms::is).notCopyable();
        return key;
    }

    private static AbilityWheel historyKey() {
        AbilityWheel key = wheel("fool_past", "History");
        add(key, "borrow_from_yesterday", "Borrow from Yesterday", 3, 12000, Yesterday::cast,
                "The you of yesterday stands behind you. For 30 seconds you have their full health on top of yours, do 30% more damage, and nothing bad sticks to you. Yesterday has only so much: ten times in a Minecraft day.")
                .opens(Yesterday::choose).needs(Yesterday::lacks).notCopyable();
        add(key, "call_it_up", "Call It Up", 3, 14000, CallItUp::cast,
                "Pull somebody or something out of the fog that you know: a thing you once held, a creature you have killed, a friend, yourself an hour ago, somebody stronger than you. They are gray, they are as strong as they were then, and they are on your side. 3 at the same time.")
                .opens(CallItUp::choose).notCopyable();
        add(key, "hide_in_the_fog", "Hide in the Fog", 3, 9000, HideInTheFog::cast,
                "Step into a gap in history. Nobody reaches you there, and you come out exactly where you went in. It costs from 1000 a second, and more the deeper you hide. You can call somebody up from in there.")
                .opens(HideInTheFog::choose).free(HideInTheFog::is).notCopyable();
        add(key, "fog_and_frost", "Fog and Frost", 3, 12000, FogAndFrost::cast,
                "Gray fog pours out, 24 blocks wide, for 30 seconds. Nobody but you sees farther than 3 blocks in it. Every enemy in there gets a third slower and loses 3 health a second, no eye opens, and every Lie is believed on sight.").notCopyable();
        add(key, "old_wounds", "Old Wounds", 3, 9000, OldWounds::cast,
                "Every wound somebody ever had is still somewhere in the fog. You reach in, up to 32 blocks away, and the last ones open again: on top of its own damage comes a part of everything the target has suffered in the last 20 seconds, whoever did it, but never more than twice the first number.");
        add(key, "a_scene_from_the_past", "A Scene from the Past", 2, 28000, Scenes::cast,
                "Not a person this time. A whole piece of the past comes back, 32 blocks wide, for 40 seconds: a hall, a battlefield, a sea, a city without a sun, a harbour, or a place you have recorded yourself.").opens(Scenes::choose).notCopyable();
        return key;
    }

    /** One entry: its hover text says what it does, what it has learnt so far and what comes next. Its price follows the bar, or its own table (FoolGrowth.PRICES). */
    static AbilityWheel add(AbilityWheel wheel, String id, String name, int sequence, int cost, AbilityWheel.Cast cast, String does) {
        DOES.put(id, does);
        return wheel.entry(id, icon(id), name, sequence, cost, 0, cast)
                .description(player -> FoolGrowth.GROWTH.describe(id, does, player == null ? sequence : sequenceOf(player)))
                .costBy((player, now) -> price(player, id, now));
    }

    /** Nothing ever becomes free: a fiftieth of the whole bar at least, a twentieth once it has changed form. A direct attack has a price for every Sequence instead. */
    static int price(Player player, String id, double price) {
        if (Yesterday.free(player, id)) return 0;
        return (int) Math.round(priceOf(player, id, price) * FoolRituals.price(player, id));
    }

    private static int priceOf(Player player, String id, double price) {
        GrowthOwn own = own(id);
        if (own != null) return (int) Math.round(own.now(player) * price / own.first());
        double least = Spells.maxSpiritualityOf(player) / (FoolGrowth.GROWTH.hasForm(id, sequenceOf(player)) ? 20 : 50);
        return (int) Math.round(Math.max(price, least));
    }

    private record GrowthOwn(net.lukario.circleofinevitability.menu.GrowthList.Numbers each) {
        double first() { return each.at(each.opens()); }
        double now(Player player) { return each.at(sequenceOf(player)); }
    }

    private static @Nullable GrowthOwn own(String id) { return FoolGrowth.PRICES.containsKey(id) ? new GrowthOwn(FoolGrowth.PRICES.get(id)) : null; }

    // ---------- the keys ----------

    /** Key 1: Destiny and the Spirit World. */
    public static void foolKeyOne(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { foolKeyOne(player, level, sl, bypassClassCheck, AbilityCharge.NONE); }

    /** The same, with how long it was held: from Sequence 7 on a tap throws the first card and holding the key throws the second. */
    public static void foolKeyOne(Player player, Level level, ServerLevel sl, boolean bypassClassCheck, AbilityCharge charge) {
        if (!ready(player, bypassClassCheck, 9)) return;
        Deck.second = charge.ticks() >= HELD;
        try {
            DESTINY_KEY.press(player);
        } finally {
            Deck.second = false;
        }
    }

    /** Key 2: Fooling. */
    public static void foolKeyTwo(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 8)) FOOLING_KEY.press(player); }

    /** Key 3: Grafting. */
    public static void foolKeyThree(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 7)) GRAFTING_KEY.press(player); }

    /** Key 4: Shapeshifting. */
    public static void foolKeyFour(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 6)) SHAPES_KEY.press(player); }

    /** Key 5: Puppetry. */
    public static void foolKeyFive(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 5)) PUPPETS_KEY.press(player); }

    /** Key 6: Miracles and Mysteries. */
    public static void foolKeySix(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { foolKeySix(player, level, sl, bypassClassCheck, AbilityCharge.NONE); }

    /** The same, with how long it was held: from Sequence 1 on a tap takes the first of two miracles, and holding the key the second. */
    public static void foolKeySix(Player player, Level level, ServerLevel sl, boolean bypassClassCheck, AbilityCharge charge) {
        if (!ready(player, bypassClassCheck, 4)) return;
        StruckByAMiracle.second = charge.ticks() >= HELD;
        try {
            MYSTERIES_KEY.press(player);
        } finally {
            StruckByAMiracle.second = false;
        }
    }

    /** Somebody else wears the form of the Fool for a while (status/LentForm). */
    public static void lendsForm(ServerPlayer player, ServerLevel sl) { FoolForms.grows(player, sl); }

    /** Key 7: History. */
    public static void foolKeySeven(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) { if (ready(player, bypassClassCheck, 3)) HISTORY_KEY.press(player); }

    static AbilityWheel[] keys() { return new AbilityWheel[]{DESTINY_KEY, FOOLING_KEY, GRAFTING_KEY, SHAPES_KEY, PUPPETS_KEY, MYSTERIES_KEY, HISTORY_KEY}; }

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

    static String icon(String name) { return "ability_menus/fool_pathway/" + name; }

    // ---------- who ----------

    static String pathwayOf(LivingEntity entity) { return entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity); }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isFool(@Nullable LivingEntity entity, int sequence) { return entity != null && PATHWAY.equals(pathwayOf(entity)) && Beyonder.hasSequence(entity, sequence); }

    /** Sequence 0 of any Pathway: only they see through some things. */
    static boolean isGod(@Nullable LivingEntity entity) { return entity != null && !pathwayOf(entity).isEmpty() && Beyonder.hasSequence(entity, 0); }

    /** 9 to 0 (9 for someone who only borrows these powers). A puppet with something of yours in it acts at your Sequence. */
    static int sequenceOf(LivingEntity entity) {
        if (PuppetPowers.borrows(entity) && Puppets.master(entity) instanceof LivingEntity master && master != entity) return sequenceOf(master);
        for (int sequence = 0; sequence < 9; sequence++) if (Beyonder.hasSequence(entity, sequence)) return MakeAWish.counts(entity, sequence);
        return 9;
    }

    /** Players and bosses: what holds them lasts half as long. */
    static boolean great(LivingEntity who) { return who instanceof Player || Spells.isBoss(who); }

    /** Cattle, fish and villagers only live here, as long as they have nothing against you: what goes to everybody around means them no harm. */
    static boolean onlyLivesHere(LivingEntity you, LivingEntity one) {
        if (!(one instanceof Mob mob) || one instanceof Enemy || !(one instanceof AgeableMob || one instanceof WaterAnimal || one instanceof AmbientCreature)) return false;
        return mob.getTarget() != you && !Provoked.within(mob, you, 600) && !BeyonderMobs.isBeyonder(mob);
    }

    /** Enemies around a spot, without those who only live here. */
    static List<LivingEntity> foes(LivingEntity you, ServerLevel sl, net.minecraft.world.phys.Vec3 at, double radius) {
        List<LivingEntity> all = new java.util.ArrayList<>(Spells.enemiesAround(you, sl, at, radius));
        all.removeIf(one -> onlyLivesHere(you, one));
        return all;
    }

    /** Whatever they look at that is not a block: a creature, somebody, a thing on the ground. */
    static @Nullable Entity aimedThing(LivingEntity you, double range) {
        net.minecraft.world.phys.HitResult wall = you.pick(range, 1, false);
        net.minecraft.world.phys.Vec3 from = you.getEyePosition(), to = wall.getLocation();
        net.minecraft.world.phys.EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(you, from, to, new net.minecraft.world.phys.AABB(from, to).inflate(1), one -> one != you && one.isAlive() && !one.isSpectator(), range * range);
        return hit == null ? null : hit.getEntity();
    }

    /** Where something that starts at 'from' ends when it flies to what they look at: at a wall, or at the end of its reach. */
    static Vec3 aimedEnd(LivingEntity you, ServerLevel sl, Vec3 from, double range) {
        Vec3 end = from.add(Spells.aimFrom(you, sl, from, range).scale(range));
        return sl.clip(new net.minecraft.world.level.ClipContext(from, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, you)).getLocation();
    }

    /** The nearest enemy to somebody, but not them. */
    static @Nullable LivingEntity nextTo(LivingEntity you, LivingEntity one, ServerLevel sl, double radius) {
        List<LivingEntity> all = foes(you, sl, one.position(), radius);
        all.remove(one);
        return Spells.nearest(all, one.position());
    }

    // ---------- how everything grows ----------

    /** Damage of an ability that opened at 'opened'. Numbers that FoolGrowth names count as they are. */
    static float grown(LivingEntity you, int opened, float damage) { return damage * (1 + DAMAGE_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static double grownReach(LivingEntity you, int opened, double blocks) { return blocks * (1 + REACH_GROWS * Math.max(0, opened - sequenceOf(you))); }

    static int grownTime(LivingEntity you, int opened, int ticks) { return Math.round(ticks * (1 + TIME_GROWS * Math.max(0, opened - sequenceOf(you)))); }

    // ---------- blows and holds ----------

    /** The most one blow may do to them: half of a player's full health, three quarters from Sequence 2 on. */
    static float most(LivingEntity you, LivingEntity target) { return target instanceof Player ? target.getMaxHealth() * (sequenceOf(you) <= 2 ? .75f : .5f) : Float.MAX_VALUE; }

    /** PLAIN, past wards and shields, or past armour as well; STILL is plain and does not push (what hurts by the second in a place). */
    enum How { PLAIN, THROUGH, TRUE, STILL }

    /** While one of these blows lands: whose it is. FoolEvents holds it to most(...). */
    static @Nullable LivingEntity striker;
    /** While it lands the target does not learn who struck: it blames this one (or nobody, when it is the target itself). */
    static @Nullable LivingEntity blamed;
    /** What the last blow really did. */
    static float landed;

    /** A direct attack: a quarter more from three closed eyes on, and whatever else is waiting for the next one. Returns what it did. */
    static float strike(LivingEntity you, LivingEntity target, float damage, How how) {
        if (FiveEyes.of(target, you) >= 3) damage *= SHUT;
        return strikeFlat(you, target, damage * Deck.next(you), how);
    }

    /** Everything else that hurts. */
    static float strikeFlat(LivingEntity you, LivingEntity target, float damage, How how) {
        if (!target.isAlive() || damage <= 0) return 0;
        if (SpiritWalk.inFull(you)) damage *= IN_THERE;
        damage *= PuppetPowers.share(you);
        LivingEntity before = striker;
        striker = you;
        landed = 0;
        try {
            float most = Math.min(damage, most(you, target));
            switch (how) {
                case PLAIN -> Spells.strike(you, target, most);
                case THROUGH -> Spells.strikeThrough(you, target, most);
                case TRUE -> Spells.strikeTrue(you, target, most);
                case STILL -> Spells.strikeStill(you, target, most);
            }
        } finally {
            striker = before;
        }
        return landed;
    }

    /** Whatever happens in it is somebody else's doing: creatures turn on whoever is blamed, or on nobody (the target itself). */
    static void blaming(LivingEntity who, Runnable action) {
        LivingEntity before = blamed;
        blamed = who;
        try {
            action.run();
        } finally {
            blamed = before;
        }
    }

    /** Nobody falls for the same hold twice in a row: how long it lasts on them now (half on players and bosses), or 0. Its time grows. */
    static int hold(LivingEntity you, LivingEntity who, String trick, int opened, int ticks) {
        int time = grownTime(you, opened, ticks);
        return holdFor(who, trick, great(who) ? Math.max(1, time / 2) : time);
    }

    /** The same for a time that is already right. */
    static int holdFor(LivingEntity who, String trick, int ticks) {
        String name = "fool/" + trick;
        if (OnceBitten.safeFrom(who, name)) return 0;
        OnceBitten.bitten(who, name, ticks, ONCE);
        return ticks;
    }

    static AbilityWheel.Result refuse(LivingEntity you, String why) {
        Spells.tell(you, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /** For other Pathways: something that takes a whole person takes a paper figurine out of their sleeve instead. True: it did, and they are still there. */
    public static boolean paperTakesIt(LivingEntity who) {
        if (!(who instanceof Player player) || !isFool(who, 7) || Figurines.inSleeve(player) <= 0) return false;
        Figurines.setSleeve(player, Figurines.inSleeve(player) - 1);
        PaperFx.takesTheBlow(net.lukario.circleofinevitability.particles.fx.Eyes.all((ServerLevel) who.level()), who.position(), who.getYRot(), 1, who);
        Spells.tell(who, Component.literal("A paper figurine went in your place."));
        return true;
    }

    /** For the Demoness: a figurine catches the curse of a weaker one, and in the fog that of a strong one as well. */
    public static boolean catchesCurse(LivingEntity by, LivingEntity who) { return FoolMatchups.catchesCurse(by, who); }

    /** For the Visionary: a false thought and a suggestion cancel each other. True: there was one, and now there is none. */
    public static boolean cancelsThought(LivingEntity who) { return FalseThought.cancels(who); }

    static String tag(String what, Entity who) { return "fool_" + what + "_" + who.getId(); }

    static void forget(UUID who) { CAST.remove(who); }
}
