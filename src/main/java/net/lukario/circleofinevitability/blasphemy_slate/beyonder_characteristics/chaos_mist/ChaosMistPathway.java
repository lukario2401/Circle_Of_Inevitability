package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wants;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.screen.ScreenAnchor;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Shade;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Chaos Mist: the Broker Pathway of the Uncertain Mist (Lord of the Mysteries), Sequence 9 to 0, named after its Sequence 0.
 * It wins by dealing: it learns what a creature wants and what it has done, then buys it, charges it with its own
 * crimes, or rewires who pays for what. Every key is a wheel: sneak + key chooses, the key alone fires the last pick.
 * No entry has a cooldown: spirituality, prices and "no double jeopardy" are the limits.
 *
 *   1 Brokering     Size Up 9, Introduce 9, Silver Word 9, Contacts 9, Call In a Favour 8          ChaosMistPathwayBrokering, ChaosMistPathwayContacts
 *   2 Shadows       Shadow Form 8, Fake Shadow 8, Shadow Concealment 8, Shadow Contract 8,         ChaosMistPathwayShadows, ChaosMistPathwayNightMarket
 *                   Night Market 8
 *   3 Prosecution   Discern Crimes 7, Accuse 7, Caught in the Act 7, Turn the Charge 4,            ChaosMistPathwayProsecution, ChaosMistPathwayPunishments
 *                   Let the Victims Speak 4
 *
 *   4 Ambition      Name Your Ambition 6, Refuse to Rest 6, Reach for More 6, Mythical Form 4      ChaosMistPathwayAmbition, ChaosMistPathwayForm
 *   5 Under the     Make an Offer 5, The Sealed Table 5, Third Chair 5, Skim 2                     ChaosMistPathwayTable, ChaosMistPathwaySealedTable
 *     Table
 *   6 Overseer      Oversee 4, All Secrets 4, Words of Order 4, Look Through 4,                    ChaosMistPathwayOverseer
 *     and Vortex    Weave the Vortex 3, Close the Vortex 3                                         ChaosMistPathwayVortex
 *
 *   7 Truth and     Deconstruct 2, Profane the Sacred 2                                            ChaosMistPathwayOpposites
 *     Chaos         This Is the Truth 1                                                            ChaosMistPathwaySentences
 *                   The Flaw in Everyone 1, Gray Verdict 1                                         ChaosMistPathwayFlaws
 *                   Nothing Is Certain 0, Chaos Mist 0, Settle the Mist 0                          ChaosMistPathwayUncertain
 *
 * Passives: Eloquence 9 (villagers trade cheaper, piglins leave you alone, the mood of whoever you look at shows by the
 * crosshair), Gray Perception 9 (those who live in the gray show through walls), Pacifying Aura 8 (weak mobs stay calm
 * until you strike first), Shadow Sense 8 (hidden things show in the dark; endermen and phantoms leave you alone),
 * Case Book 7 (you hit creatures whose crimes you know 10% harder), A Cut of Everything 2 (ChaosMistPathwayTable), The Gray Is the
 * Truth 1 (never evil, never holy: Spells.addNeitherCheck), Uncertain Existence 0 (ChaosMistPathwayUncertain). The effects are in SequencePassives.
 *
 * Reusable parts live outside: status/Shade (how gray a creature is), status/Crimes (what it has done), status/SoulPact
 * (contracts that enforce themselves), combat/Wants (the item it wants), combat/SidePrompt (a question answered with two
 * keys), and the Mist Sphere's Contracts, Favours and Gray Ledger, which this Pathway shares.
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) below, draw its icon in tools/model_gen/truth/icons.py. A new item for Contacts, a new trade for the
 * Night Market or a new punishment is one line in that class. Design: docs/pathways/chaos_mist/CHAOS_MIST.md.
 */
public final class ChaosMistPathway {

    public static final String PATHWAY = "Chaos Mist";

    // =========================
    // The Sequences
    // =========================
    static final int BROKER = 9;
    static final int SHADOW_MERCHANT = 8;
    static final int PROSECUTOR = 7;
    static final int AMBITIONIST = 6;
    static final int UNDER_THE_TABLE = 5;
    static final int OVERSEER = 4;
    static final int VORTEX_WEAVER = 3;
    static final int BLASPHEMER = 2;
    static final int TRUTH = 1;
    static final int CHAOS_MIST = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel BROKERING = wheel("truth_brokering", "Brokering")
            .entry("size_up", ChaosMistPathwayFx.WHEEL + "size_up", "Size Up", BROKER, ChaosMistPathwayBrokering.SIZE_UP_COST, 0, ChaosMistPathwayBrokering::sizeUp)
            .description("Read the creature you look at: its mood, what it is about to do, how gray it is (its Shade), and the one item it wants most. That item is worth three times as much to it in any deal.")
            .entry("introduce", ChaosMistPathwayFx.WHEEL + "introduce", "Introduce", BROKER, ChaosMistPathwayBrokering.INTRODUCE_COST, 0, ChaosMistPathwayBrokering::introduce)
            .description("Pick a creature, then a second one within 10 seconds, and choose: they fight each other, or leave each other alone, for 20 seconds. End a fight or arrange one, and they owe you a favour.")
            .notCopyable()
            .entry("silver_word", ChaosMistPathwayFx.WHEEL + "silver_word", "Silver Word", BROKER, ChaosMistPathwayBrokering.SILVER_COST, 0, ChaosMistPathwayBrokering::silverWord)
            .description("Talk a creature down: a mob stops fighting for 6 seconds, a player's next hit on you is halved. Each listens once a minute.")
            .entry("contacts", ChaosMistPathwayFx.WHEEL + "contacts", "Contacts", BROKER, ChaosMistPathwayContacts.COST, 0, ChaosMistPathwayContacts::contacts)
            .description(ChaosMistPathwayContacts::description)
            .notCopyable()
            .entry("call_in_a_favour", ChaosMistPathwayFx.WHEEL + "call_in_a_favour", "Call In a Favour", ChaosMistPathwayBrokering.CALL_SEQUENCE, ChaosMistPathwayBrokering.CALL_COST, 0, ChaosMistPathwayBrokering::callInAFavour)
            .description(ChaosMistPathwayBrokering::callDescription)
            .notCopyable();

    static final AbilityWheel SHADOWS = wheel("truth_shadows", "Shadows")
            .entry("shadow_form", ChaosMistPathwayFx.WHEEL + "shadow_form", "Shadow Form", SHADOW_MERCHANT, ChaosMistPathwayShadows.FORM_COST, 0, ChaosMistPathwayShadows::shadowForm)
            .description("Sink into your shadow and slide fast along floors and up walls. Physical blows and falls pass over you; magic and fire do not. You cannot attack, and any other ability makes you rise. It takes 10 spirituality a second; pick it again to rise.")
            .free(ChaosMistPathwayShadows::inForm)
            .notCopyable()
            .entry("fake_shadow", ChaosMistPathwayFx.WHEEL + "fake_shadow", "Fake Shadow", SHADOW_MERCHANT, ChaosMistPathwayShadows.FAKE_COST, 0, ChaosMistPathwayShadows::fakeShadow)
            .description("Leave a shadow that looks and moves like you for 10 seconds. Mobs hunt it. Pick it again to swap places with it, once.")
            .free(ChaosMistPathwayShadows::canSwap)
            .entry("shadow_concealment", ChaosMistPathwayFx.WHEEL + "shadow_concealment", "Concealment", SHADOW_MERCHANT, ChaosMistPathwayShadows.HIDE_COST, 0, ChaosMistPathwayShadows::conceal)
            .description("Hide in shade or darkness (light 7 or less) for up to a minute. You stay unseen while you sneak or stand still, and your first hit out of it lands 50% harder and gives you away. Bright light ends it; so does picking it again.")
            .free(ChaosMistPathwayShadows::isConcealed)
            .notCopyable()
            .entry("shadow_contract", ChaosMistPathwayFx.WHEEL + "shadow_contract", "Shadow Contract", SHADOW_MERCHANT, ChaosMistPathwayShadows.CONTRACT_COST, 0, ChaosMistPathwayShadows::shadowContract)
            .description("Offer the creature you look at a contract tied to both souls, for one day: no harm, shared damage, a regular payment, or a kept secret. You may twist one clause as it is signed. Whoever breaks it loses 30% of their health and withers. A player is asked first.")
            .notCopyable()
            .entry("night_market", ChaosMistPathwayFx.WHEEL + "night_market", "Night Market", SHADOW_MERCHANT, ChaosMistPathwayNightMarket.COST, 0, ChaosMistPathwayNightMarket::nightMarket)
            .description("In the dark, call out to what lives there. Something answers and offers three trades. Do not attack, and do not look straight at it for more than 3 seconds. A fight nearby hurts you both.")
            .free(ChaosMistPathwayNightMarket::isOpen)
            .notCopyable();

    static final AbilityWheel PROSECUTION = wheel("truth_prosecution", "Prosecution")
            .entry("discern_crimes", ChaosMistPathwayFx.WHEEL + "discern_crimes", "Discern Crimes", PROSECUTOR, ChaosMistPathwayProsecution.DISCERN_COST, 0, ChaosMistPathwayProsecution::discernCrimes)
            .description("For 20 seconds you see the crimes of everything within 24 blocks as marks above their heads: what they did, never how.")
            .notCopyable()
            .entry("accuse", ChaosMistPathwayFx.WHEEL + "accuse", "Accuse", PROSECUTOR, ChaosMistPathwayProsecution.ACCUSE_COST, 0, ChaosMistPathwayProsecution::accuse)
            .description("Charge the enemy you look at with one crime. If it did it, the world punishes it for that crime, in one of three ways you do not choose. Each deed can be punished once. If it did not, the lie hurts you. From Sequence 4 the punishment comes back every 20 seconds at half strength, for an hour or until it is dead.")
            .notCopyable()
            .entry("caught_in_the_act", ChaosMistPathwayFx.WHEEL + "caught_in_the_act", "Caught in the Act", PROSECUTOR, ChaosMistPathwayProsecution.CAUGHT_COST, 0, ChaosMistPathwayProsecution::caughtInTheAct)
            .description("Accuse an enemy in the middle of an attack or a cast. It is stopped at once and cannot move or use abilities for 3 seconds.")
            .entry("turn_the_charge", ChaosMistPathwayFx.WHEEL + "turn_the_charge", "Turn the Charge", OVERSEER, ChaosMistPathwayProsecution.TURN_COST, 0, ChaosMistPathwayProsecution::turnTheCharge)
            .description("For 6 seconds every blow and spell a guilty creature lands on you goes back to it instead.")
            .entry("let_the_victims_speak", ChaosMistPathwayFx.WHEEL + "let_the_victims_speak", "Let the Victims Speak", OVERSEER, ChaosMistPathwayProsecution.VICTIMS_COST, 0, ChaosMistPathwayProsecution::letTheVictimsSpeak)
            .description("The ghosts of what your target killed rise round it and strike it for 15 seconds, one for each of its last kills, up to 9.");

    static final AbilityWheel AMBITION = wheel("truth_ambition", "Ambition")
            .entry("name_your_ambition", ChaosMistPathwayFx.WHEEL + "name_your_ambition", "Name Your Ambition", AMBITIONIST, ChaosMistPathwayAmbition.NAME_COST, 0, ChaosMistPathwayAmbition::name)
            .description("Choose an enemy worth having. Until it is dead, for 3 minutes at most, you gain 5% damage, speed and resistance for each Sequence it stands above you, and at least 10%.")
            .entry("refuse_to_rest", ChaosMistPathwayFx.WHEEL + "refuse_to_rest", "Refuse to Rest", AMBITIONIST, ChaosMistPathwayAmbition.REST_COST, 0, ChaosMistPathwayAmbition::refuseToRest)
            .description("Break free at once from sleep, stun, fear, holds and forced dreams, and strike everything within 4 blocks. While it is your picked ability you can press the key even when you are held.")
            .entry("reach_for_more", ChaosMistPathwayFx.WHEEL + "reach_for_more", "Reach for More", AMBITIONIST, ChaosMistPathwayAmbition.REACH_COST, 0, ChaosMistPathwayAmbition::reachForMore)
            .description("Three rushes, each with a blow. Every one that lands gives back a third of the cost, so a perfect rush is free.")
            .entry("mythical_form", ChaosMistPathwayFx.WHEEL + "mythical_form", "Mythical Form", OVERSEER, ChaosMistPathwayForm.COST, 0, ChaosMistPathwayForm::mythicalForm)
            .description("Let go of your body and become fog for 30 seconds: half of all physical blows pass through you and you drift over gaps. From Sequence 3 it lasts 45 seconds, you fit through small gaps and step over fences, and enemies who touch you cannot use abilities for a second. From Sequence 2 you are a great fog 8 blocks wide for a minute: you fly, enemies inside are in disorder, and whoever looks at you too long is corrupted. At Sequence 0 you are 16 blocks wide until you end it, there is no price, and a double sneak puts you where you look. Before that you are weak and slow for 10 seconds afterwards and gain corruption. Pick it again to end it.")
            .free(ChaosMistPathwayForm::isFog)
            .notCopyable()
            .castsWhileSilenced(ChaosMistPathwayAmbition::castsWhileHeld);

    static final AbilityWheel UNDER_TABLE = wheel("truth_under_the_table", "Under the Table")
            .entry("make_an_offer", ChaosMistPathwayFx.WHEEL + "make_an_offer", "Make an Offer", UNDER_THE_TABLE, ChaosMistPathwayTable.OFFER_COST, 0, ChaosMistPathwayTable::makeAnOffer)
            .description(ChaosMistPathwayTable::offerDescription)
            .free(ChaosMistPathwayTable::hasLent)
            .notCopyable()
            .entry("the_sealed_table", ChaosMistPathwayFx.WHEEL + "the_sealed_table", "The Sealed Table", UNDER_THE_TABLE, ChaosMistPathwaySealedTable.COST, 0, ChaosMistPathwaySealedTable::sealedTable)
            .description("In a closed room, lay the item in your other hand on the table and make a request. After 10 seconds an unknown hand answers. From Sequence 4 you need no room: use a bundle, or look at a closed chest. One deal in seven hides a cost.")
            .notCopyable()
            .entry("third_chair", ChaosMistPathwayFx.WHEEL + "third_chair", "Third Chair", UNDER_THE_TABLE, ChaosMistPathwayTable.CHAIR_COST, 0, ChaosMistPathwayTable::thirdChair)
            .description("Bring the creature you look at into your next offer, within a minute: whoever accepts is paid, and the one in the third chair complies. A player who must comply is asked.")
            .notCopyable()
            .entry("skim", ChaosMistPathwayFx.WHEEL + "skim", "Skim", BLASPHEMER, ChaosMistPathwayTable.SKIM_COST, 0, ChaosMistPathwayTable::skim)
            .description("For 15 seconds you take a quarter of every healing, blessing, summon and absorbed power within 32 blocks, and a coin from every trade of others. Friends are left alone.");

    static final AbilityWheel OVERSIGHT = wheel("truth_oversight", "Overseer and Vortex")
            .entry("oversee", ChaosMistPathwayFx.WHEEL + "oversee", "Oversee", OVERSEER, ChaosMistPathwayOverseer.OVERSEE_COST, 0, ChaosMistPathwayOverseer::oversee)
            .description("Claim everything within 100 blocks for 3 minutes (200 from Sequence 3, 400 from 2). You sense every creature, crime and deal in it. Inside it you are under Protection: nothing below Godhood can hurt you and gets its own blow back, and three barriers stop those who have it. Breaking a deal or striking an innocent first ends the Protection for a minute.")
            .notCopyable()
            .entry("all_secrets", ChaosMistPathwayFx.WHEEL + "all_secrets", "All Secrets", OVERSEER, ChaosMistPathwayOverseer.SECRETS_COST, 0, ChaosMistPathwayOverseer::allSecrets)
            .description("Everything hidden in the area you oversee is revealed. Hidden spaces, disguises and illusions break.")
            .notCopyable()
            .entry("words_of_order", ChaosMistPathwayFx.WHEEL + "words_of_order", "Words of Order", OVERSEER, ChaosMistPathwayOverseer.WORDS_COST, 0, ChaosMistPathwayOverseer::wordsOfOrder)
            .description("Speak one word to whoever you look at in your area, however far: Halt, Silence, Exile or Release.")
            .notCopyable()
            .entry("look_through", ChaosMistPathwayFx.WHEEL + "look_through", "Look Through", OVERSEER, ChaosMistPathwayOverseer.LOOK_COST, 0, ChaosMistPathwayOverseer::lookThrough)
            .description("Move your sight to a creature or partner in your area for up to 20 seconds. Use what you see there to accuse it.")
            .notCopyable()
            .entry("weave_the_vortex", ChaosMistPathwayFx.WHEEL + "weave_the_vortex", "Weave the Vortex", VORTEX_WEAVER, ChaosMistPathwayVortex.COST, 0, ChaosMistPathwayVortex::weave)
            .description("Tie creatures within 48 blocks, and anyone you have a deal with, into a web for 40 seconds and draw what flows between them: wounds, health, strength, speed, spirituality, afflictions. You are mist in it: most blows of the parties pass through you, and jumping while you look at one puts you beside it. With 5 or more parties a killing blow leaves you at 1 heart, once.")
            .notCopyable()
            .entry("close_the_vortex", ChaosMistPathwayFx.WHEEL + "close_the_vortex", "Close the Vortex", VORTEX_WEAVER, 0, 0, ChaosMistPathwayVortex::close)
            .description("Every flow stops. Nothing is given back.")
            .notCopyable();

    /** More than six entries: it opens as a list, in groups. */
    static final AbilityWheel TRUTH_AND_CHAOS = wheel("truth_and_chaos", "Truth and Chaos")
            .group("Blasphemy")
            .entry("deconstruct", ChaosMistPathwayFx.WHEEL + "deconstruct", "Deconstruct", BLASPHEMER, ChaosMistPathwayOpposites.DECONSTRUCT_COST, 0, ChaosMistPathwayOpposites::deconstruct)
            .description("Pick a pair of opposites: Light and Shadow, Sacred and Profane, Friend and Foe, Attack and Defence, Order and Disorder. For 20 seconds, within 32 blocks, there is no difference between them for anyone, you too.")
            .notCopyable()
            .entry("profane_the_sacred", ChaosMistPathwayFx.WHEEL + "profane_the_sacred", "Profane the Sacred", BLASPHEMER, ChaosMistPathwayOpposites.PROFANE_COST, 0, ChaosMistPathwayOpposites::profane)
            .description("Strip what holds a creature above you: its blessings, wards, form and domain end, and for 15 seconds it counts as no higher a Sequence than yours.")
            .group("Truth")
            .entry("this_is_the_truth", ChaosMistPathwayFx.WHEEL + "this_is_the_truth", "This Is the Truth", TRUTH, ChaosMistPathwaySentences.COST, 0, ChaosMistPathwaySentences::thisIsTheTruth)
            .description("Write one sentence, \"A counts as B\", such as \"falling counts as healing\". For 30 seconds it is true for everyone within 48 blocks, you too. A new sentence replaces the last; the Chaos Mist keeps three at once.")
            .notCopyable()
            .entry("the_flaw_in_everyone", ChaosMistPathwayFx.WHEEL + "the_flaw_in_everyone", "The Flaw in Everyone", TRUTH, ChaosMistPathwayFlaws.FLAW_COST, 0, ChaosMistPathwayFlaws::theFlawInEveryone)
            .description("For 10 seconds every enemy within 32 blocks is ruled by its one flaw: Greed, Wrath, Pride, Fear, Envy or Loyalty. Size Up tells you which flaw a creature has.")
            .entry("gray_verdict", ChaosMistPathwayFx.WHEEL + "gray_verdict", "Gray Verdict", TRUTH, ChaosMistPathwayFlaws.VERDICT_COST, 0, ChaosMistPathwayFlaws::grayVerdict)
            .description("Every enemy in the area you oversee, or within 32 blocks of you, is guilty of the last thing it did, and is punished for it. The nearest 24 are judged.")
            .notCopyable()
            .group("Chaos")
            .entry("nothing_is_certain", ChaosMistPathwayFx.WHEEL + "nothing_is_certain", "Nothing Is Certain", CHAOS_MIST, ChaosMistPathwayUncertain.COST, 0, ChaosMistPathwayUncertain::nothingIsCertain)
            .description("Pick something that happened within 48 blocks in the last 10 seconds, or that must happen: a death, a blow, an escape, a word, an end. It did not. What was done to you and yours is always undone; what an enemy did for itself is a coin toss.")
            .notCopyable()
            .entry("chaos_mist", ChaosMistPathwayFx.WHEEL + "chaos_mist", "Chaos Mist", CHAOS_MIST, ChaosMistPathwayUncertain.FOG_COST, 0, ChaosMistPathwayUncertain::chaosMist)
            .description("Fog fills 48 blocks for 40 seconds. In it an enemy's blow happens 4 times in 10, happens to someone else 3 times in 10, or never happened. Only one blow in three finds you. Pick it again to be wherever you look.")
            .free(ChaosMistPathwayUncertain::hasFog)
            .notCopyable()
            .entry("settle_the_mist", ChaosMistPathwayFx.WHEEL + "settle_the_mist", "Settle the Mist", CHAOS_MIST, 0, 0, ChaosMistPathwayUncertain::settleTheMist)
            .description("End the Chaos Mist and choose the one thing in it that was certain.")
            .notCopyable();

    /** Every wheel, key 1 first. */
    static final java.util.List<AbilityWheel> WHEELS = java.util.List.of(BROKERING, SHADOWS, PROSECUTION, AMBITION, UNDER_TABLE, OVERSIGHT, TRUTH_AND_CHAOS);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns();
    }

    private ChaosMistPathway() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Brokering wheel. */
    public static void chaosMistPathwayBrokering(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BROKER)) BROKERING.press(player);
    }

    /** Key 2: the Shadows wheel. */
    public static void chaosMistPathwayShadows(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHADOW_MERCHANT)) SHADOWS.press(player);
    }

    /** Key 3: the Prosecution wheel. */
    public static void chaosMistPathwayProsecution(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PROSECUTOR)) PROSECUTION.press(player);
    }

    /** Key 4: the Ambition wheel. */
    public static void chaosMistPathwayAmbition(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, AMBITIONIST)) AMBITION.press(player);
    }

    /** Key 5: the Under the Table wheel. */
    public static void chaosMistPathwayUnderTheTable(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, UNDER_THE_TABLE)) UNDER_TABLE.press(player);
    }

    /** Key 6: the Overseer and Vortex wheel. */
    public static void chaosMistPathwayOversight(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, OVERSEER)) OVERSIGHT.press(player);
    }

    /** Key 7: the Truth and Chaos list. */
    public static void chaosMistPathwayChaos(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BLASPHEMER)) TRUTH_AND_CHAOS.press(player);
    }

    // =========================
    // Passives (registered in SequencePassives, once a second)
    // =========================

    static final double PERCEPTION_RADIUS = 24;
    static final int PERCEPTION_SHADE = 60;
    static final double AURA_RADIUS = 12;
    static final float AURA_WEAK = 20f;                     // less max health than this counts as weak
    static final int AURA_PROVOKED = 1200;                  // a minute after your blow it may fight back
    static final int DARK_LIGHT = 7;
    private static final String MOOD = "truth_mood";

    /** Eloquence and Gray Perception (Sequence 9): moods by the crosshair, and those who live in the gray. */
    public static void grayPerception(Player who) {
        if (!(who instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        for (LivingEntity one : Spells.livingAround(player, sl, player.position(), PERCEPTION_RADIUS)) {
            if (one != player && Shade.of(one) >= PERCEPTION_SHADE) EntitySight.show(player, one, 30);
        }
        LivingEntity looked = AimCreature.pick(player, sl, 16, 4);
        if (looked == null) return;
        String mood = ChaosMistPathwayBrokering.mood(player, looked);
        String icon = mood.startsWith("angry") ? "mood_angry" : mood.contains("afraid") ? "mood_afraid" : "mood_calm";
        ScreenImages.show(player, MOOD, ChaosMistPathwayFx.SMALL + icon, ScreenAnchor.CENTER, 12, 8, 12, 22);
    }

    /** Pacifying Aura and Shadow Sense (Sequence 8). */
    public static void shadowSense(Player who) {
        if (!(who instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        for (Mob mob : LoseTrack.chasing(player, AURA_RADIUS)) if (leavesAlone(mob, player)) LoseTrack.forget(mob, player);
        if (Darkness.lightAt(player) > DARK_LIGHT) return;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PERCEPTION_RADIUS),
                e -> e != player && e.isAlive() && !e.isSpectator()
                        && (e.isInvisible() || Concealment.isHidden(e) || e instanceof EnderMan || e instanceof Phantom)))
            EntitySight.show(player, one, 30);
    }

    /** Whether it has no wish to fight this player: Eloquence, the aura, the creatures of shadow. */
    static boolean leavesAlone(LivingEntity mob, Player player) {
        if (Provoked.within(mob, player, AURA_PROVOKED) || Beyonders.isBeyonder(mob)) return false;
        if (mob instanceof AbstractPiglin) return isChaosMistPathway(player, BROKER);
        if (!isChaosMistPathway(player, SHADOW_MERCHANT)) return false;
        return mob instanceof EnderMan || mob instanceof Phantom
                || mob.getMaxHealth() < AURA_WEAK && mob.distanceToSqr(player) <= AURA_RADIUS * AURA_RADIUS;
    }

    // =========================
    // Deals of the Mist Sphere made by a Chaos Mist Beyonder
    // =========================

    /** What a creature wants most is worth this many times as much to it. */
    static final double WANTED_WORTH = 3;

    static {
        Spells.addNeitherCheck(entity -> isChaosMistPathway(entity, TRUTH));                        // The Gray Is the Truth
        Contracts.addPriceRule((mob, player, price) -> player != null && isChaosMistPathway(player, BROKER)
                ? price * Shade.priceScale(Shade.of(mob)) : price);
        Contracts.addWorthRule((player, mob, stack, worth) -> isChaosMistPathway(player, BROKER) && Wants.is(mob, stack)
                ? worth * WANTED_WORTH : worth);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ChaosMistPathwayEvents {

        @SubscribeEvent
        public static void onChaosMistPathwayTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            ChaosMistPathwayShadows.tick(player, sl);
            ChaosMistPathwayNightMarket.tick(player, sl);
            ChaosMistPathwaySealedTable.tick(player, sl);
            ChaosMistPathwayVortex.tick(player, sl);
            ChaosMistPathwayForm.tick(player);
            if (player.tickCount % 20 != 0) return;
            ChaosMistPathwayContacts.secondTick(player, sl);
            ChaosMistPathwayProsecution.secondTick(player, sl);
            ChaosMistPathwayAmbition.secondTick(player, sl);
            ChaosMistPathwaySealedTable.secondTick(player, sl);
            ChaosMistPathwayOverseer.secondTick(player, sl);
            ChaosMistPathwayUncertain.secondTick(player, sl);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            ChaosMistPathwayOpposites.serverTick(time);
            ChaosMistPathwaySentences.serverTick(time);
            ChaosMistPathwayFlaws.serverTick(time);
            ChaosMistPathwayUncertain.serverTick(time);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayServerStops(ServerStoppingEvent event) {
            ChaosMistPathwayOpposites.clear();
            ChaosMistPathwaySentences.clear();
            ChaosMistPathwayFlaws.clear();
            ChaosMistPathwayUncertain.clear();
            event.getServer().getPlayerList().getPlayers().forEach(ChaosMistPathwayEvents::leaves);
        }

        /** What they left with someone comes back to them, and nothing of theirs stays on others. */
        private static void leaves(ServerPlayer player) {
            ChaosMistPathwayTable.gone(player);
            ChaosMistPathwaySealedTable.gone(player);
            ChaosMistPathwayVortex.end(player, false);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) leaves(player);
        }

        /** Before anything has changed the blow. */
        @SubscribeEvent(priority = Priority.HIGHEST)
        public static void onChaosMistPathwayPlainBlow(LivingAttackEvent event) {
            if (!event.getEntity().level().isClientSide()) ChaosMistPathwayOpposites.attacked(event);
        }

        /** After everything has. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onChaosMistPathwayDamage(LivingDamageEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            ChaosMistPathwayOpposites.damaged(event);
            ChaosMistPathwayUncertain.damaged(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onChaosMistPathwayDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) ChaosMistPathwayUncertain.died(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onChaosMistPathwayDrops(LivingDropsEvent event) {
            if (!event.getEntity().level().isClientSide()) ChaosMistPathwayUncertain.dropped(event);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayEffectApplies(MobEffectEvent.Applicable event) {
            if (!event.getEntity().level().isClientSide()) ChaosMistPathwayOpposites.applicable(event);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onChaosMistPathwayAttacked(LivingAttackEvent event) {
            return !event.getEntity().level().isClientSide()
                    && (ChaosMistPathwaySentences.attacked(event) || ChaosMistPathwayUncertain.attacked(event) || ChaosMistPathwayShadows.attacked(event) || ChaosMistPathwayProsecution.attacked(event) || ChaosMistPathwayTable.attacked(event)
                    || ChaosMistPathwayForm.attacked(event) || ChaosMistPathwayVortex.attacked(event) || ChaosMistPathwayOverseer.attacked(event));
        }

        @SubscribeEvent
        public static void onChaosMistPathwayHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            if (event.getSource().getEntity() instanceof Player attacker) Provoked.by(event.getEntity(), attacker);
            ChaosMistPathwayBrokering.hurt(event);
            ChaosMistPathwayShadows.hurt(event);
            ChaosMistPathwayProsecution.hurt(event);
            ChaosMistPathwayNightMarket.hurt(event);
            ChaosMistPathwayAmbition.hurt(event);
            ChaosMistPathwayTable.hurt(event);
            ChaosMistPathwayOverseer.hurt(event);
            ChaosMistPathwayVortex.hurt(event);
            ChaosMistPathwayFlaws.hurt(event);
            ChaosMistPathwayOpposites.hurt(event);
        }

        @SubscribeEvent
        public static boolean onChaosMistPathwayHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (ChaosMistPathwaySentences.healed(event)) return true;
            ChaosMistPathwayTable.healed(event);
            return false;
        }

        @SubscribeEvent
        public static void onChaosMistPathwayEffect(MobEffectEvent.Added event) {
            if (!event.getEntity().level().isClientSide()) ChaosMistPathwayTable.blessed(event);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayTrade(TradeWithVillagerEvent event) {
            if (!event.getAbstractVillager().level().isClientSide()) ChaosMistPathwayTable.traded(event.getAbstractVillager(), event.getEntity());
        }

        @SubscribeEvent
        public static void onChaosMistPathwayJoin(EntityJoinLevelEvent event) {
            if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) ChaosMistPathwayTable.joined(mob);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayJump(LivingEvent.LivingJumpEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) ChaosMistPathwayVortex.jumped(player);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayChat(ServerChatEvent event) {
            ChaosMistPathwayTable.said(event.getPlayer(), event.getRawText());
            ChaosMistPathwayUncertain.said(event);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onChaosMistPathwayDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (ChaosMistPathwayVortex.died(event) || ChaosMistPathwayUncertain.diedNot(event)) return true;
            ChaosMistPathwayAmbition.died(event.getEntity());
            if (event.getEntity() instanceof ServerPlayer player) leaves(player);
            return false;
        }

        @SubscribeEvent
        public static boolean onChaosMistPathwaySwing(AttackEntityEvent event) {
            return event.getEntity() instanceof ServerPlayer player && ChaosMistPathwayShadows.inForm(player);
        }

        @SubscribeEvent
        public static boolean onChaosMistPathwayTarget(LivingChangeTargetEvent event) {
            return event.getNewTarget() instanceof ServerPlayer player && leavesAlone(event.getEntity(), player);
        }

        @SubscribeEvent
        public static boolean onChaosMistPathwayGive(PlayerInteractEvent.EntityInteractSpecific event) {
            return ChaosMistPathwayBrokering.give(event) || ChaosMistPathwayTrader.interact(event);
        }

        @SubscribeEvent
        public static void onChaosMistPathwayLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onChaosMistPathwayRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isChaosMistPathway(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). */
    static float growth(LivingEntity caster, int sequence) {
        int past = 0;
        for (int s = sequence - 1; s >= 0; s--) if (Beyonder.hasSequence(caster, s)) past++;
        return 1f + GROWTH_PER_SEQUENCE * past;
    }

    /** Says why, and refuses: nothing is paid. */
    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        ChaosMistPathwayBrokering.clearState(player);
        ChaosMistPathwayShadows.clearState(player);
        ChaosMistPathwayNightMarket.clearState(player);
        ChaosMistPathwayProsecution.clearState(player);
        ChaosMistPathwayAmbition.clearState(player);
        ChaosMistPathwayTable.clearState(player);
        ChaosMistPathwaySealedTable.clearState(player);
        ChaosMistPathwayOverseer.clearState(player);
        ChaosMistPathwayVortex.clearState(player);
        ChaosMistPathwayForm.clearState(player);
        ChaosMistPathwayOpposites.clearState(player);
        ChaosMistPathwaySentences.clearState(player);
        ChaosMistPathwayFlaws.clearState(player);
        ChaosMistPathwayUncertain.clearState(player);
    }
}
