package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.ritual.Worship;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Patriarch: the Pathway of the Mother Tree of Desire (Lord of the Mysteries), Sequence 9 to 0, named after its Sequence 0.
 * It makes others want things. Keys 1 (Scrooge 9), 2 (Hedonist 8), 3 (Actor 7), 4 (Recipient 6), 5 (Fallen Tree Spirit 5) and 6 (Tree Supplicant 4,
 * Desire Priest 3) and 7 (Love 2, Envy and Reason 1, Blathering 0).
 *
 *   Craving, Desire            how badly somebody wants something, and what (a new desire: one entry in Desire)
 *   Bait                       what is thrown out to be wanted
 *   Debts                      "what was once yours": what others carry off, and how you find it again
 *   OwnDesire                  Satisfaction: your own desire, and the passives of Sequence 9 and 8
 *   PatriarchScrooge, PatriarchHedonist, Scent     keys 1 and 2
 *   PatriarchActor, Role, PatriarchRecipient       keys 3 and 4 (a new role: one entry in Role)
 *   HostTree, PatriarchSpirit, Cue                 key 5 (a new Cue trigger or result: one line in Cue)
 *   PatriarchPriest, PrayerTree, Treants, WoodenCastle   key 6 (a new tree: one entry in PrayerTree)
 *   TreePassives, PatriarchHigherEvents            the passives of 5 and 4 and what keys 5 and 6 listen to
 *   PatriarchCupid, Match                          key 7, Love (a new match: one entry in Match)
 *   PatriarchLeviathan, EnviousThing               key 7, Envy and Reason (a new envious thing: one entry in EnviousThing)
 *   PatriarchFather, PatriarchForms                key 7, Blathering, Another Patriarch, and the last three Mythical Forms
 *   PatriarchHighestEvents                         what Sequences 2 to 0 listen to
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a .description(...)
 * below and draw its icon in tools/model_gen/patriarch_icons.py. Design: docs/pathways/patriarch/PATRIARCH.md.
 */
public final class Patriarch {

    public static final String PATHWAY = "Patriarch";
    /** Blossom rose, the Pathway's colour. */
    public static final int ROSE = 0xFFE98BB0;

    static final int SCROOGE = 9, HEDONIST = 8, ACTOR = 7, RECIPIENT = 6, FALLEN_TREE = 5, SUPPLICANT = 4, PRIEST = 3, CUPID = 2, LEVIATHAN = 1, FATHER = 0;
    /** Every Sequence past the one an ability unlocks at makes its damage and Craving this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    static final AbilityWheel SCROOGE_KEY = wheel("patriarch_scrooge", "Scrooge").selectThenFire()
            .entry("toss_a_coin", icon("toss_a_coin"), "Toss a Coin", SCROOGE, LowSequenceCosts.SEQ9_LIGHT, 0, PatriarchScrooge::tossACoin)
            .description("Throw a coin where you look. The nearest enemy wants it and goes to pick it up. Hold an ingot, emerald, diamond or netherite in your other hand to throw that instead.")
            .entry("table_scraps", icon("table_scraps"), "Table Scraps", SCROOGE, LowSequenceCosts.SEQ9_LIGHT, 0, PatriarchScrooge::tableScraps)
            .description("Throw food from your other hand, or an old crust. The nearest enemy gets hungry and eats it, with whatever that food does.")
            .entry("that_is_mine", icon("that_is_mine"), "That Is Mine", SCROOGE, LowSequenceCosts.SEQ9_LIGHT, 0, PatriarchScrooge::thatIsMine)
            .description("See what you lost in the last 10 minutes through walls. Look at whoever carries it and it flies back with interest.")
            .entry("pay_up", icon("pay_up"), "Pay Up", SCROOGE, LowSequenceCosts.SEQ9_LIGHT, 0, PatriarchScrooge::payUp)
            .description("A close blow. Twice as hard on whoever carries something of yours, and it drops a piece of its loot.")
            .entry("tight_fist", icon("tight_fist"), "Tight Fist", SCROOGE, LowSequenceCosts.SEQ9_NORMAL, 0, PatriarchScrooge::tightFist)
            .description("For 4 seconds you give nothing away: less damage, and nobody can push or disarm you.");

    static final AbilityWheel HEDONIST_KEY = wheel("patriarch_hedonist", "Hedonist").selectThenFire()
            .entry("captivating_look", icon("captivating_look"), "Captivating Look", HEDONIST, 50, 0, PatriarchHedonist::captivatingLook)
            .description("Meet an enemy's eyes. It is taken with you, more for every second you hold its gaze.")
            .entry("sweet_talk", icon("sweet_talk"), "Sweet Talk", HEDONIST, 70, 0, PatriarchHedonist::sweetTalk)
            .description("Kind words to everyone in front of you. Villagers ask less until tomorrow.")
            .entry("head_over_heels", icon("head_over_heels"), "Head Over Heels", HEDONIST, 80, 0, PatriarchHedonist::headOverHeels)
            .description("A hand on the shoulder. If that makes it Lost, it forgets the fight and wanders about smiling.")
            .entry("scents", icon("scents"), "Scents", HEDONIST, PatriarchHedonist.SCENT_COST, 0, PatriarchHedonist::openScents)
            .description("A cloud made from a flower: sleep, waking, truth, perfume or nectar.")
            .entry("read_the_pulse", icon("read_the_pulse"), "Read the Pulse", HEDONIST, 50, 0, PatriarchHedonist::readThePulse)
            .description("Learn health, effects, mood and what somebody wants most. That desire grows faster in them for a minute.")
            .entry("let_down", icon("let_down"), "Let Down", HEDONIST, 70, 0, PatriarchHedonist::letDown)
            .description("It was never there. Every Craving around you turns into pain and is gone.");

    static final AbilityWheel SCENT_KEY = scentWheel();

    static final AbilityWheel ACTOR_KEY = wheel("patriarch_actor", "Actor").selectThenFire()
            .entry("take_a_role", icon("take_a_role"), "Take a Role", ACTOR, 0, 0, PatriarchActor::openRoles)
            .description("The list of roles, each with something it always does and one act. Changing costs 200 spirituality, nothing from Sequence 6.")
            .entry("in_character", icon("in_character"), "In Character", ACTOR, 150, 0, PatriarchActor::inCharacter)
            .description("The act of the role you play now.")
            .entry("spotlight", icon("spotlight"), "Spotlight", ACTOR, 250, 0, PatriarchActor::spotlight)
            .description("A light falls on an enemy. It wants applause: every third blow goes into the air, and it goes to perform in the light.")
            .entry("imitate", icon("imitate"), "Imitate", ACTOR, 300, 0, PatriarchActor::imitate)
            .description("Perform the last ability you saw a Beyonder cast. Theatre at first; after 20 sightings it is real, at 30% strength.")
            .entry("imitate_book", icon("imitate_book"), "The Book", ACTOR, 0, 0, (player, sl) -> openList(player, Patriarch.BOOK_KEY))
            .description("The abilities you have watched, 8 at most. Choose which one Imitate performs.").notCopyable()
            .entry("anothers_shadow", icon("anothers_shadow"), "Another's Shadow", ACTOR, 300, 0, PatriarchActor::anothersShadow)
            .description("Lie down as somebody's shadow for 10 seconds. Cast again to stand up behind them and strike.").free(PatriarchActor::inShadow)
            .entry("final_bow", icon("final_bow"), "Final Bow", ACTOR, 200, 0, PatriarchActor::finalBow)
            .description("Leave your role behind for enemies to attack, and slip away unseen. When it is struck down it bursts into flowers.");

    static final AbilityWheel RECIPIENT_KEY = wheel("patriarch_recipient", "Recipient").selectThenFire()
            .entry("adrenaline_rush", icon("adrenaline_rush"), "Adrenaline Rush", RECIPIENT, 800, 0, PatriarchRecipient::adrenalineRush)
            .description("15 seconds of more damage and speed, less harm, no slowing. Then 5 weak seconds; cast again in them for 3 hearts.")
            .entry("never_enough", icon("never_enough"), "Never Enough", RECIPIENT, 700, 0, PatriarchRecipient::neverEnough)
            .description("It has to finish what it has begun: it cannot change targets and does less damage until it has struck five times.")
            .entry("well_done", icon("well_done"), "Well Done", RECIPIENT, 900, 0, PatriarchRecipient::wellDone)
            .description("A friend (or you) feels they have made it: 6 hearts, spirituality, and 20 seconds with no fear or desire.")
            .entry("acclaim", icon("acclaim"), "Acclaim", RECIPIENT, 800, 0, PatriarchRecipient::acclaim)
            .description("Everybody looks at you for 12 seconds. Each one watching makes you stronger and tougher. Mobs come for you.")
            .entry("receive", icon("receive"), "Receive", RECIPIENT, 900, 0, PatriarchRecipient::receive)
            .description("For 8 seconds, every heal and good effect anyone near you gets, you get as well.");

    static final AbilityWheel ROLE_KEY = roleWheel();

    static final AbilityWheel TREE_KEY = wheel("patriarch_fallen_tree", "Fallen Tree Spirit").selectThenFire()
            .entry("host_tree", icon("host_tree"), "Host Tree", FALLEN_TREE, 5000, 0, HostTree::claim)
            .description("A living tree within 4 blocks takes you in. A killing blow brings you out of its trunk; near it you are one Sequence stronger. It can be cut down.")
            .entry("vines", icon("vines"), "Vines", FALLEN_TREE, 2500, 0, PatriarchSpirit::vines)
            .description("Hold up to 4 enemies where you look for 3 seconds, then drag them to your feet. With nobody there, a vine swings you across.")
            .entry("drink_deep", icon("drink_deep"), "Drink Deep", FALLEN_TREE, 3500, 0, PatriarchSpirit::drinkDeep)
            .description("Draw the strength out of every enemy near who is held, asleep or Lost. Half of it is yours as health.")
            .entry("branch_arrow", icon("branch_arrow"), "Branch Arrow", FALLEN_TREE, 1500, 0, PatriarchSpirit::branchArrow)
            .description("A branch shot like an arrow. The third in one body grows together with the others and pins it down.")
            .entry("mirage", icon("mirage"), "Mirage", FALLEN_TREE, 3000, 0, PatriarchSpirit::mirage)
            .description("What an enemy wants most stands where you look. Whoever arrives is closed up in a great flower.")
            .entry("dream_visit", icon("dream_visit"), "Dream Visit", FALLEN_TREE, PatriarchSpirit.DREAM_COST, 0, PatriarchSpirit::dreamVisit)
            .description("Step into the dream of an enemy who sleeps, is held or is Lost, and choose one of three dreams.").costBy((player, cost) -> 0)
            .entry("cue", icon("cue"), "Cue", FALLEN_TREE, 3500, 0, PatriarchSpirit::cue)
            .description(player -> "Plant in somebody: when " + Cue.when(player).text() + ", you will want " + Cue.then(player).text() + ". It waits 5 minutes and works three times.")
            .entry("cue_when", icon("cue_when"), "Cue: When", FALLEN_TREE, 0, 0, (player, sl) -> openList(player, Patriarch.CUE_WHEN_KEY))
            .description(player -> "Choose what sets your Cue off. Now: when " + Cue.when(player).text() + ".").notCopyable()
            .entry("cue_then", icon("cue_then"), "Cue: Will Want", FALLEN_TREE, 0, 0, (player, sl) -> openList(player, Patriarch.CUE_THEN_KEY))
            .description(player -> "Choose what they will want. Now: " + Cue.then(player).text() + ".").notCopyable()
            .entry("will_to_live", icon("will_to_live"), "Will to Live", FALLEN_TREE, 4500, 0, PatriarchSpirit::willToLive)
            .description("On a friend or yourself: the blow that should kill leaves half a heart. On an enemy: it wants above all to survive.");

    static final AbilityWheel DREAM_KEY = wheel("patriarch_dreams", "Dreams")
            .entry("true", icon("dream_true"), "The wish comes true", FALLEN_TREE, PatriarchSpirit.DREAM_COST, 0, (player, sl) -> PatriarchSpirit.dream(player, sl, "true"))
            .description("They do not want to wake up: longer sleep, and the first blows do not end it.").notCopyable()
            .entry("denied", icon("dream_denied"), "The wish is denied", FALLEN_TREE, PatriarchSpirit.DREAM_COST, 0, (player, sl) -> PatriarchSpirit.dream(player, sl, "denied"))
            .description("They wake at once with 20 damage and 100 of whatever they want most.").notCopyable()
            .entry("remembered", icon("dream_remembered"), "The wish is remembered", FALLEN_TREE, PatriarchSpirit.DREAM_COST, 0, (player, sl) -> PatriarchSpirit.dream(player, sl, "remembered"))
            .description("They wake knowing nothing, and carry the Cue you have chosen.").notCopyable();

    static final AbilityWheel CUE_WHEN_KEY = cueWhenWheel();
    static final AbilityWheel CUE_THEN_KEY = cueThenWheel();

    static final AbilityWheel PRIEST_KEY = wheel("patriarch_priest", "Desire Priest").selectThenFire()
            .entry("pray", icon("pray"), "Pray to a Tree", SUPPLICANT, 9000, 0, PatriarchPriest::pray)
            .description("A living tree within 8 blocks, or a sapling in your hand, answers for 60 seconds. Each kind of tree in its own way.")
            .entry("pray_mother", icon("pray_mother"), "The Mother Tree", SUPPLICANT, 9000, 0, PatriarchPriest::prayMother)
            .description("She needs no tree. For 20 seconds your blows are 40% stronger and every enemy near wants more and more.")
            .entry("call_treants", icon("call_treants"), "Call Treants", SUPPLICANT, 10000, 0, Treants::call)
            .description("The trees around you get up and fight for 60 seconds, each after its kind.")
            .entry("command_treants", icon("command_treants"), "Command Treants", SUPPLICANT, 0, 0, PatriarchPriest::openCommands)
            .description("Strike that one, stand as a wall, throw me, throw a rock, or go back to sleep.")
            .entry("wooden_castle", icon("wooden_castle"), "The Wooden Castle", SUPPLICANT, 15000, 0, WoodenCastle::build)
            .description("A hall of roots for 60 seconds. Enemies inside feed it, and a fed castle makes you stronger. Its gate can be broken.")
            .entry("page_of_light", icon("page_of_light"), "Page of Light", SUPPLICANT, 9000, 0, PatriarchPriest::pageOfLight)
            .description("Something nobody should read opens where you look. Everyone near it wants to know.")
            .entry("mythical_form", icon("mythical_form"), "Mythical Form", SUPPLICANT, 12000, 0, PatriarchPriest::mythicalForm)
            .description("The Unfinished Tree, or at Sequence 3 the Desire Priest: less damage, and vines hold whoever comes close.")
            .entry("pronounce_the_end", icon("pronounce_the_end"), "Pronounce the End", PRIEST, 22000, 0, PatriarchPriest::pronounce)
            .description("Every desire has an end. Look at somebody with 50 Craving or more, and it is carried out: half at 50, all at 100.")
            .entry("strip_reason", icon("strip_reason"), "Strip Reason", PRIEST, 20000, 0, PatriarchPriest::stripReason)
            .description("For 6 seconds somebody stands as if their soul had left. Every blow makes it shorter. Craving counts double.");

    static final AbilityWheel LOVE_KEY = wheel("patriarch_love", "Patriarch").selectThenFire()
            .entry("true_heart", icon("true_heart"), "Arrow of the True Heart", CUPID, 26000, 0, PatriarchCupid::arrow)
            .description(player -> "One arrow over 64 blocks, and its heart is yours. Look at nobody to open the shelf. " + PatriarchCupid.held(player))
            .entry("make_a_match", icon("make_a_match"), "Make a Match", CUPID, 28000, 0, PatriarchCupid::makeAMatch)
            .description(player -> "Whoever you look at falls in love with: " + PatriarchCupid.picked(player).name() + ". " + PatriarchCupid.picked(player).description())
            .entry("match_with", icon("match_with"), "Match: With What", CUPID, 0, 0, (player, sl) -> openList(player, Patriarch.MATCH_KEY))
            .description(player -> "Choose what they fall in love with. Now: " + PatriarchCupid.picked(player).name() + ".").notCopyable()
            .entry("love_me", icon("love_me"), "Love Me", CUPID, 25000, 0, PatriarchCupid::loveMe)
            .description("Somebody falls in love with you. An ordinary creature stays for good, 4 at most; a Beyonder fights for you for 30 seconds.")
            .entry("envy", icon("envy"), "Envy", LEVIATHAN, 40000, 0, PatriarchLeviathan::envy)
            .description("For 15 seconds nobody hostile can bear that another is better off. They go for whoever has most, and nobody heals.")
            .entry("what_you_have", icon("what_you_have"), "What You Have", LEVIATHAN, 42000, 0, PatriarchLeviathan::whatYouHave)
            .description("For 20 seconds you have the better of the two of you in health, armour, damage and speed, and its best blessing.")
            .entry("envious_things", icon("envious_things"), "Envious Things", LEVIATHAN, 0, 0, PatriarchLeviathan::openThings)
            .description("Things envy each other. A list of seven, 44000 each.").notCopyable()
            .entry("heartless", icon("heartless"), "Heartless", LEVIATHAN, 38000, 0, PatriarchLeviathan::heartless)
            .description("No more feeling. A friend ignores desire, fear and small blows; an enemy's armour counts half and nothing heals it.")
            .entry("dominate", icon("dominate"), "Dominate", LEVIATHAN, 46000, 0, PatriarchLeviathan::dominate)
            .description("Kneel. The weaker obey; with an equal or stronger one it is a contest of eyes, and whoever is struck first kneels.")
            .entry("father_of_all", icon("father_of_all"), "Father of All", FATHER, 56000, 0, PatriarchFather::fatherOfAll)
            .description("For 30 seconds everything that has a mind is your child. Beyonders do half to you and feel the other half.")
            .entry("the_blather", icon("the_blather"), "The Blather", FATHER, 60000, 0, PatriarchFather::blather)
            .description("For 40 seconds every sound speaks with your voice. Whoever hears it wants more, and at 100 goes mad.")
            .entry("illusory_pursuit", icon("illusory_pursuit"), "Illusory Pursuit", FATHER, 58000, 0, PatriarchFather::pursuit)
            .description("For 12 seconds every enemy sees what it wants, somewhere it is not. Whoever still runs at the end is worn out.")
            .entry("let_it_spread", icon("let_it_spread"), "Let It Spread", FATHER, 62000, 0, PatriarchFather::letItSpread)
            .description("For 20 seconds desires are catching: Cravings, Cues and Matches leap to those near, and the dead leave theirs behind.");

    static final AbilityWheel BOOK_KEY = wheel("patriarch_book", "The Book").asList(true).guests(PatriarchActor::book);
    static final AbilityWheel MATCH_KEY = matchWheel();
    static final AbilityWheel THING_KEY = thingWheel();

    static final AbilityWheel HEART_KEY = wheel("patriarch_hearts", "The Shelf")
            .entry("give_back", icon("heart_give"), "Give it back", CUPID, 0, 0, PatriarchCupid::give)
            .description(player -> "Its owner is grateful and loves you, twice as long. " + PatriarchCupid.held(player)).notCopyable()
            .entry("whisper", icon("heart_whisper"), "Whisper to it", CUPID, 0, 0, PatriarchCupid::whisper)
            .description(player -> "60 Craving, however far away its owner is. " + PatriarchCupid.held(player)).notCopyable()
            .entry("crush", icon("heart_crush"), "Crush it", CUPID, 0, 0, PatriarchCupid::crush)
            .description(player -> "80 damage to its owner; an ordinary creature dies. " + PatriarchCupid.held(player)).notCopyable()
            .entry("next", icon("heart_next"), "Another heart", CUPID, 0, 0, PatriarchCupid::nextHeart)
            .description(player -> "Take the next one off the shelf. A heart you keep goes home after 5 minutes. " + PatriarchCupid.held(player)).notCopyable();

    private static AbilityWheel matchWheel() {
        AbilityWheel wheel = wheel("patriarch_matches", "In love with...").asList(true);
        for (Match match : Match.ALL) wheel.entry(match.id(), icon("match_" + match.id()), match.name(), CUPID, 0, 0, (player, sl) -> {
            PatriarchCupid.pick(player, match);
            Spells.tell(player, Component.literal("In love with: " + match.name() + "."));
            return AbilityWheel.Result.FREE;
        }).description(match.description()).notCopyable();
        return wheel;
    }

    private static AbilityWheel thingWheel() {
        AbilityWheel wheel = wheel("patriarch_things", "Envious Things").asList(true);
        for (EnviousThing thing : EnviousThing.ALL)
            wheel.entry(thing.id(), icon("envy_" + thing.id()), thing.name(), LEVIATHAN, 44000, 0, (player, sl) -> PatriarchLeviathan.thing(player, sl, thing))
                    .description(thing.description());
        return wheel;
    }

    /** Every ability of the keys, for what Another Patriarch gets for nothing. */
    static List<AbilityWheel.Entry> abilities() {
        List<AbilityWheel.Entry> all = new ArrayList<>();
        for (AbilityWheel key : KEYS) for (AbilityWheel.Entry entry : key.entries()) if (entry.cost() > 0) all.add(entry);
        return all;
    }

    private static final List<AbilityWheel> KEYS = List.of(SCROOGE_KEY, HEDONIST_KEY, ACTOR_KEY, RECIPIENT_KEY, TREE_KEY, PRIEST_KEY, LOVE_KEY,
            SCENT_KEY, THING_KEY);

    static final AbilityWheel COMMAND_KEY = wheel("patriarch_treant_commands", "Treants")
            .entry("strike", icon("treant_strike"), "Strike that one", SUPPLICANT, 500, 0, Treants::strike)
            .description("All your treants go for whoever you look at.")
            .entry("wall", icon("treant_wall"), "Stand as a wall", SUPPLICANT, 500, 0, Treants::wall)
            .description("They stand side by side in front of you.")
            .entry("shoulder", icon("treant_shoulder"), "Throw me", SUPPLICANT, 500, 0, Treants::shoulder)
            .description("The nearest one takes you on its shoulder and throws you where you look.")
            .entry("rock", icon("treant_rock"), "Throw a rock", SUPPLICANT, 500, 0, Treants::rock)
            .description("Each throws a rock at whoever you look at.")
            .entry("sleep", icon("treant_sleep"), "Go back to sleep", SUPPLICANT, 500, 0, Treants::sleep)
            .description("They lie down, and give you 4 hearts each.");

    private static AbilityWheel.Result openList(ServerPlayer player, AbilityWheel list) {
        list.open(player);
        return AbilityWheel.Result.FREE;
    }

    private static AbilityWheel cueWhenWheel() {
        AbilityWheel wheel = wheel("patriarch_cue_when", "When...").asList(true);
        for (Cue.When when : Cue.WHEN) wheel.entry(when.id(), icon("cue_when"), "When " + when.text(), FALLEN_TREE, 0, 0, (player, sl) -> {
            Cue.pickWhen(player, when);
            return openList(player, CUE_THEN_KEY);
        }).description("Your Cue goes off when " + when.text() + ".").notCopyable();
        return wheel;
    }

    private static AbilityWheel cueThenWheel() {
        AbilityWheel wheel = wheel("patriarch_cue_then", "...you will want").asList(true);
        for (Cue.Then then : Cue.THEN) wheel.entry(then.id(), icon("cue_then"), then.text(), FALLEN_TREE, 0, 0, (player, sl) -> {
            Cue.pickThen(player, then);
            Spells.tell(player, Component.literal("When " + Cue.when(player).text() + ", they will want " + then.text() + "."));
            return AbilityWheel.Result.FREE;
        }).description("Then they want " + then.text() + ".").notCopyable();
        return wheel;
    }

    private static AbilityWheel roleWheel() {
        AbilityWheel wheel = wheel("patriarch_roles", "Roles").asList(true);
        for (Role role : Role.ALL) {
            wheel.entry(role.id(), icon("role_" + role.id()), role.name(), ACTOR, 0, 0, (player, sl) -> PatriarchActor.take(player, sl, role))
                    .description(player -> PatriarchActor.knows(player, role) ? role.description() : "Not learned. " + role.learn())
                    .notCopyable();
        }
        return wheel;
    }

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).noCooldowns().sequenceBy(Patriarch::boosted);
    }

    private static AbilityWheel scentWheel() {
        AbilityWheel wheel = wheel("patriarch_scents", "Scents").asList(true);
        for (Scent scent : Scent.ALL) {
            wheel.entry(scent.id(), icon("scent_" + scent.id()), scent.name(), HEDONIST, PatriarchHedonist.SCENT_COST, 0,
                    (player, sl) -> PatriarchHedonist.scent(player, sl, scent)).description(scent.description());
        }
        return wheel;
    }

    static {
        for (AbilityWheel key : KEYS) key.waivedWhen(PatriarchFather::free);
        Worship.onPrayer(PatriarchHighestEvents::prayed);
        OwnDesire.passives();
        PatriarchActor.init();
        PatriarchRecipient.init();
        PatriarchSpirit.init();
        Cue.init();
        Spells.addMoveImmunity(PatriarchScrooge::holdsTight);
    }

    private Patriarch() {}

    /** Key 1: the Scrooge wheel. */
    public static void patriarchScrooge(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SCROOGE)) SCROOGE_KEY.press(player);
    }

    /** Key 2: the Hedonist wheel. */
    public static void patriarchHedonist(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, HEDONIST)) HEDONIST_KEY.press(player);
    }

    /** Key 3: the Actor wheel. */
    public static void patriarchActor(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ACTOR)) ACTOR_KEY.press(player);
    }

    /** Key 4: the Recipient wheel. */
    public static void patriarchRecipient(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, RECIPIENT)) RECIPIENT_KEY.press(player);
    }

    /** Key 5: the Fallen Tree Spirit wheel. */
    public static void patriarchFallenTree(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FALLEN_TREE)) TREE_KEY.press(player);
    }

    /** Key 6: the Desire Priest wheel. */
    public static void patriarchPriest(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SUPPLICANT)) PRIEST_KEY.press(player);
    }

    /** Key 7: the Patriarch's last wheel. */
    public static void patriarchPatriarch(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, CUPID)) LOVE_KEY.press(player);
    }

    /** The Sequence an ability is judged by: one stronger near the Host Tree, one or two in a fed Wooden Castle. */
    static int boosted(Player player) {
        if (!SoulCore.getPathway(player).equals(PATHWAY)) return 10;
        int stronger = Math.max(HostTree.near(player) ? 1 : 0, WoodenCastle.strength(player));
        return Math.max(0, SoulCore.getSequence(player) - stronger);
    }

    static int sequenceOfAny(Player player) {
        return SoulCore.getPathway(player).equals(PATHWAY) ? sequenceOf(player) : SoulCore.getSequence(player);
    }

    private static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence) || boosted(player) <= sequence;
    }

    private static String icon(String name) {
        return "ability_menus/patriarch/" + name;
    }

    /** This Pathway, at this Sequence or stronger. */
    public static boolean isPatriarch(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { PatriarchPriest.mythicalForm(player, sl); }

    /** 9 to 0 (9 for someone who only borrows these powers). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < SCROOGE; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return SCROOGE;
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster. */
    static float growth(LivingEntity caster, int sequence) {
        int now = caster instanceof Player player && SoulCore.getPathway(player).equals(PATHWAY) ? Math.min(sequenceOf(caster), boosted(player)) : sequenceOf(caster);
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - now);
    }

    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }
}
