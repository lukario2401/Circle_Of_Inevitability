package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.truth;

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
 *   1 Brokering     Size Up 9, Introduce 9, Silver Word 9, Contacts 9, Call In a Favour 8          TruthBrokering, TruthContacts
 *   2 Shadows       Shadow Form 8, Fake Shadow 8, Shadow Concealment 8, Shadow Contract 8,         TruthShadows, TruthNightMarket
 *                   Night Market 8
 *   3 Prosecution   Discern Crimes 7, Accuse 7, Caught in the Act 7, Turn the Charge 4,            TruthProsecution, TruthPunishments
 *                   Let the Victims Speak 4
 *
 *   4 Ambition      Name Your Ambition 6, Refuse to Rest 6, Reach for More 6, Mythical Form 4      TruthAmbition, TruthForm
 *   5 Under the     Make an Offer 5, The Sealed Table 5, Third Chair 5, Skim 2                     TruthTable, TruthSealedTable
 *     Table
 *   6 Overseer      Oversee 4, All Secrets 4, Words of Order 4, Look Through 4,                    TruthOverseer
 *     and Vortex    Weave the Vortex 3, Close the Vortex 3                                         TruthVortex
 *
 *   7 Truth and     Deconstruct 2, Profane the Sacred 2                                            TruthOpposites
 *     Chaos         This Is the Truth 1                                                            TruthSentences
 *                   The Flaw in Everyone 1, Gray Verdict 1                                         TruthFlaws
 *                   Nothing Is Certain 0, Chaos Mist 0, Settle the Mist 0                          TruthUncertain
 *
 * Passives: Eloquence 9 (villagers trade cheaper, piglins leave you alone, the mood of whoever you look at shows by the
 * crosshair), Gray Perception 9 (those who live in the gray show through walls), Pacifying Aura 8 (weak mobs stay calm
 * until you strike first), Shadow Sense 8 (hidden things show in the dark; endermen and phantoms leave you alone),
 * Case Book 7 (you hit creatures whose crimes you know 10% harder), A Cut of Everything 2 (TruthTable), The Gray Is the
 * Truth 1 (never evil, never holy: Spells.addNeitherCheck), Uncertain Existence 0 (TruthUncertain). The effects are in SequencePassives.
 *
 * Reusable parts live outside: status/Shade (how gray a creature is), status/Crimes (what it has done), status/SoulPact
 * (contracts that enforce themselves), combat/Wants (the item it wants), combat/SidePrompt (a question answered with two
 * keys), and the Mist Sphere's Contracts, Favours and Gray Ledger, which this Pathway shares.
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) below, draw its icon in tools/model_gen/truth/icons.py. A new item for Contacts, a new trade for the
 * Night Market or a new punishment is one line in that class. Design: docs/pathways/chaos_mist/CHAOS_MIST.md.
 */
public final class Truth {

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
            .entry("size_up", TruthFx.WHEEL + "size_up", "Size Up", BROKER, TruthBrokering.SIZE_UP_COST, 0, TruthBrokering::sizeUp)
            .description("Read the creature you look at: its mood, what it is about to do, how gray it is (its Shade), and the one item it wants most. That item is worth three times as much to it in any deal.")
            .entry("introduce", TruthFx.WHEEL + "introduce", "Introduce", BROKER, TruthBrokering.INTRODUCE_COST, 0, TruthBrokering::introduce)
            .description("Pick a creature, then a second one within 10 seconds, and choose: they fight each other, or leave each other alone, for 20 seconds. End a fight or arrange one, and they owe you a favour.")
            .notCopyable()
            .entry("silver_word", TruthFx.WHEEL + "silver_word", "Silver Word", BROKER, TruthBrokering.SILVER_COST, 0, TruthBrokering::silverWord)
            .description("Talk a creature down: a mob stops fighting for 6 seconds, a player's next hit on you is halved. Each listens once a minute.")
            .entry("contacts", TruthFx.WHEEL + "contacts", "Contacts", BROKER, TruthContacts.COST, 0, TruthContacts::contacts)
            .description(TruthContacts::description)
            .notCopyable()
            .entry("call_in_a_favour", TruthFx.WHEEL + "call_in_a_favour", "Call In a Favour", TruthBrokering.CALL_SEQUENCE, TruthBrokering.CALL_COST, 0, TruthBrokering::callInAFavour)
            .description(TruthBrokering::callDescription)
            .notCopyable();

    static final AbilityWheel SHADOWS = wheel("truth_shadows", "Shadows")
            .entry("shadow_form", TruthFx.WHEEL + "shadow_form", "Shadow Form", SHADOW_MERCHANT, TruthShadows.FORM_COST, 0, TruthShadows::shadowForm)
            .description("Sink into your shadow and slide fast along floors and up walls. Physical blows and falls pass over you; magic and fire do not. You cannot attack, and any other ability makes you rise. It takes 10 spirituality a second; pick it again to rise.")
            .free(TruthShadows::inForm)
            .notCopyable()
            .entry("fake_shadow", TruthFx.WHEEL + "fake_shadow", "Fake Shadow", SHADOW_MERCHANT, TruthShadows.FAKE_COST, 0, TruthShadows::fakeShadow)
            .description("Leave a shadow that looks and moves like you for 10 seconds. Mobs hunt it. Pick it again to swap places with it, once.")
            .free(TruthShadows::canSwap)
            .entry("shadow_concealment", TruthFx.WHEEL + "shadow_concealment", "Concealment", SHADOW_MERCHANT, TruthShadows.HIDE_COST, 0, TruthShadows::conceal)
            .description("Hide in shade or darkness (light 7 or less) for up to a minute. You stay unseen while you sneak or stand still, and your first hit out of it lands 50% harder and gives you away. Bright light ends it; so does picking it again.")
            .free(TruthShadows::isConcealed)
            .notCopyable()
            .entry("shadow_contract", TruthFx.WHEEL + "shadow_contract", "Shadow Contract", SHADOW_MERCHANT, TruthShadows.CONTRACT_COST, 0, TruthShadows::shadowContract)
            .description("Offer the creature you look at a contract tied to both souls, for one day: no harm, shared damage, a regular payment, or a kept secret. You may twist one clause as it is signed. Whoever breaks it loses 30% of their health and withers. A player is asked first.")
            .notCopyable()
            .entry("night_market", TruthFx.WHEEL + "night_market", "Night Market", SHADOW_MERCHANT, TruthNightMarket.COST, 0, TruthNightMarket::nightMarket)
            .description("In the dark, call out to what lives there. Something answers and offers three trades. Do not attack, and do not look straight at it for more than 3 seconds. A fight nearby hurts you both.")
            .free(TruthNightMarket::isOpen)
            .notCopyable();

    static final AbilityWheel PROSECUTION = wheel("truth_prosecution", "Prosecution")
            .entry("discern_crimes", TruthFx.WHEEL + "discern_crimes", "Discern Crimes", PROSECUTOR, TruthProsecution.DISCERN_COST, 0, TruthProsecution::discernCrimes)
            .description("For 20 seconds you see the crimes of everything within 24 blocks as marks above their heads: what they did, never how.")
            .notCopyable()
            .entry("accuse", TruthFx.WHEEL + "accuse", "Accuse", PROSECUTOR, TruthProsecution.ACCUSE_COST, 0, TruthProsecution::accuse)
            .description("Charge the enemy you look at with one crime. If it did it, the world punishes it for that crime, in one of three ways you do not choose. Each deed can be punished once. If it did not, the lie hurts you. From Sequence 4 the punishment comes back every 20 seconds at half strength, for an hour or until it is dead.")
            .notCopyable()
            .entry("caught_in_the_act", TruthFx.WHEEL + "caught_in_the_act", "Caught in the Act", PROSECUTOR, TruthProsecution.CAUGHT_COST, 0, TruthProsecution::caughtInTheAct)
            .description("Accuse an enemy in the middle of an attack or a cast. It is stopped at once and cannot move or use abilities for 3 seconds.")
            .entry("turn_the_charge", TruthFx.WHEEL + "turn_the_charge", "Turn the Charge", OVERSEER, TruthProsecution.TURN_COST, 0, TruthProsecution::turnTheCharge)
            .description("For 6 seconds every blow and spell a guilty creature lands on you goes back to it instead.")
            .entry("let_the_victims_speak", TruthFx.WHEEL + "let_the_victims_speak", "Let the Victims Speak", OVERSEER, TruthProsecution.VICTIMS_COST, 0, TruthProsecution::letTheVictimsSpeak)
            .description("The ghosts of what your target killed rise round it and strike it for 15 seconds, one for each of its last kills, up to 9.");

    static final AbilityWheel AMBITION = wheel("truth_ambition", "Ambition")
            .entry("name_your_ambition", TruthFx.WHEEL + "name_your_ambition", "Name Your Ambition", AMBITIONIST, TruthAmbition.NAME_COST, 0, TruthAmbition::name)
            .description("Choose an enemy worth having. Until it is dead, for 3 minutes at most, you gain 5% damage, speed and resistance for each Sequence it stands above you, and at least 10%.")
            .entry("refuse_to_rest", TruthFx.WHEEL + "refuse_to_rest", "Refuse to Rest", AMBITIONIST, TruthAmbition.REST_COST, 0, TruthAmbition::refuseToRest)
            .description("Break free at once from sleep, stun, fear, holds and forced dreams, and strike everything within 4 blocks. While it is your picked ability you can press the key even when you are held.")
            .entry("reach_for_more", TruthFx.WHEEL + "reach_for_more", "Reach for More", AMBITIONIST, TruthAmbition.REACH_COST, 0, TruthAmbition::reachForMore)
            .description("Three rushes, each with a blow. Every one that lands gives back a third of the cost, so a perfect rush is free.")
            .entry("mythical_form", TruthFx.WHEEL + "mythical_form", "Mythical Form", OVERSEER, TruthForm.COST, 0, TruthForm::mythicalForm)
            .description("Let go of your body and become fog for 30 seconds: half of all physical blows pass through you and you drift over gaps. From Sequence 3 it lasts 45 seconds, you fit through small gaps and step over fences, and enemies who touch you cannot use abilities for a second. From Sequence 2 you are a great fog 8 blocks wide for a minute: you fly, enemies inside are in disorder, and whoever looks at you too long is corrupted. At Sequence 0 you are 16 blocks wide until you end it, there is no price, and a double sneak puts you where you look. Before that you are weak and slow for 10 seconds afterwards and gain corruption. Pick it again to end it.")
            .free(TruthForm::isFog)
            .notCopyable()
            .castsWhileSilenced(TruthAmbition::castsWhileHeld);

    static final AbilityWheel UNDER_TABLE = wheel("truth_under_the_table", "Under the Table")
            .entry("make_an_offer", TruthFx.WHEEL + "make_an_offer", "Make an Offer", UNDER_THE_TABLE, TruthTable.OFFER_COST, 0, TruthTable::makeAnOffer)
            .description(TruthTable::offerDescription)
            .free(TruthTable::hasLent)
            .notCopyable()
            .entry("the_sealed_table", TruthFx.WHEEL + "the_sealed_table", "The Sealed Table", UNDER_THE_TABLE, TruthSealedTable.COST, 0, TruthSealedTable::sealedTable)
            .description("In a closed room, lay the item in your other hand on the table and make a request. After 10 seconds an unknown hand answers. From Sequence 4 you need no room: use a bundle, or look at a closed chest. One deal in seven hides a cost.")
            .notCopyable()
            .entry("third_chair", TruthFx.WHEEL + "third_chair", "Third Chair", UNDER_THE_TABLE, TruthTable.CHAIR_COST, 0, TruthTable::thirdChair)
            .description("Bring the creature you look at into your next offer, within a minute: whoever accepts is paid, and the one in the third chair complies. A player who must comply is asked.")
            .notCopyable()
            .entry("skim", TruthFx.WHEEL + "skim", "Skim", BLASPHEMER, TruthTable.SKIM_COST, 0, TruthTable::skim)
            .description("For 15 seconds you take a quarter of every healing, blessing, summon and absorbed power within 32 blocks, and a coin from every trade of others. Friends are left alone.");

    static final AbilityWheel OVERSIGHT = wheel("truth_oversight", "Overseer and Vortex")
            .entry("oversee", TruthFx.WHEEL + "oversee", "Oversee", OVERSEER, TruthOverseer.OVERSEE_COST, 0, TruthOverseer::oversee)
            .description("Claim everything within 100 blocks for 3 minutes (200 from Sequence 3, 400 from 2). You sense every creature, crime and deal in it. Inside it you are under Protection: nothing below Godhood can hurt you and gets its own blow back, and three barriers stop those who have it. Breaking a deal or striking an innocent first ends the Protection for a minute.")
            .notCopyable()
            .entry("all_secrets", TruthFx.WHEEL + "all_secrets", "All Secrets", OVERSEER, TruthOverseer.SECRETS_COST, 0, TruthOverseer::allSecrets)
            .description("Everything hidden in the area you oversee is revealed. Hidden spaces, disguises and illusions break.")
            .notCopyable()
            .entry("words_of_order", TruthFx.WHEEL + "words_of_order", "Words of Order", OVERSEER, TruthOverseer.WORDS_COST, 0, TruthOverseer::wordsOfOrder)
            .description("Speak one word to whoever you look at in your area, however far: Halt, Silence, Exile or Release.")
            .notCopyable()
            .entry("look_through", TruthFx.WHEEL + "look_through", "Look Through", OVERSEER, TruthOverseer.LOOK_COST, 0, TruthOverseer::lookThrough)
            .description("Move your sight to a creature or partner in your area for up to 20 seconds. Use what you see there to accuse it.")
            .notCopyable()
            .entry("weave_the_vortex", TruthFx.WHEEL + "weave_the_vortex", "Weave the Vortex", VORTEX_WEAVER, TruthVortex.COST, 0, TruthVortex::weave)
            .description("Tie creatures within 48 blocks, and anyone you have a deal with, into a web for 40 seconds and draw what flows between them: wounds, health, strength, speed, spirituality, afflictions. You are mist in it: most blows of the parties pass through you, and jumping while you look at one puts you beside it. With 5 or more parties a killing blow leaves you at 1 heart, once.")
            .notCopyable()
            .entry("close_the_vortex", TruthFx.WHEEL + "close_the_vortex", "Close the Vortex", VORTEX_WEAVER, 0, 0, TruthVortex::close)
            .description("Every flow stops. Nothing is given back.")
            .notCopyable();

    /** More than six entries: it opens as a list, in groups. */
    static final AbilityWheel TRUTH_AND_CHAOS = wheel("truth_and_chaos", "Truth and Chaos")
            .group("Blasphemy")
            .entry("deconstruct", TruthFx.WHEEL + "deconstruct", "Deconstruct", BLASPHEMER, TruthOpposites.DECONSTRUCT_COST, 0, TruthOpposites::deconstruct)
            .description("Pick a pair of opposites: Light and Shadow, Sacred and Profane, Friend and Foe, Attack and Defence, Order and Disorder. For 20 seconds, within 32 blocks, there is no difference between them for anyone, you too.")
            .notCopyable()
            .entry("profane_the_sacred", TruthFx.WHEEL + "profane_the_sacred", "Profane the Sacred", BLASPHEMER, TruthOpposites.PROFANE_COST, 0, TruthOpposites::profane)
            .description("Strip what holds a creature above you: its blessings, wards, form and domain end, and for 15 seconds it counts as no higher a Sequence than yours.")
            .group("Truth")
            .entry("this_is_the_truth", TruthFx.WHEEL + "this_is_the_truth", "This Is the Truth", TRUTH, TruthSentences.COST, 0, TruthSentences::thisIsTheTruth)
            .description("Write one sentence, \"A counts as B\", such as \"falling counts as healing\". For 30 seconds it is true for everyone within 48 blocks, you too. A new sentence replaces the last; the Chaos Mist keeps three at once.")
            .notCopyable()
            .entry("the_flaw_in_everyone", TruthFx.WHEEL + "the_flaw_in_everyone", "The Flaw in Everyone", TRUTH, TruthFlaws.FLAW_COST, 0, TruthFlaws::theFlawInEveryone)
            .description("For 10 seconds every enemy within 32 blocks is ruled by its one flaw: Greed, Wrath, Pride, Fear, Envy or Loyalty. Size Up tells you which flaw a creature has.")
            .entry("gray_verdict", TruthFx.WHEEL + "gray_verdict", "Gray Verdict", TRUTH, TruthFlaws.VERDICT_COST, 0, TruthFlaws::grayVerdict)
            .description("Every enemy in the area you oversee, or within 32 blocks of you, is guilty of the last thing it did, and is punished for it. The nearest 24 are judged.")
            .notCopyable()
            .group("Chaos")
            .entry("nothing_is_certain", TruthFx.WHEEL + "nothing_is_certain", "Nothing Is Certain", CHAOS_MIST, TruthUncertain.COST, 0, TruthUncertain::nothingIsCertain)
            .description("Pick something that happened within 48 blocks in the last 10 seconds, or that must happen: a death, a blow, an escape, a word, an end. It did not. What was done to you and yours is always undone; what an enemy did for itself is a coin toss.")
            .notCopyable()
            .entry("chaos_mist", TruthFx.WHEEL + "chaos_mist", "Chaos Mist", CHAOS_MIST, TruthUncertain.FOG_COST, 0, TruthUncertain::chaosMist)
            .description("Fog fills 48 blocks for 40 seconds. In it an enemy's blow happens 4 times in 10, happens to someone else 3 times in 10, or never happened. Only one blow in three finds you. Pick it again to be wherever you look.")
            .free(TruthUncertain::hasFog)
            .notCopyable()
            .entry("settle_the_mist", TruthFx.WHEEL + "settle_the_mist", "Settle the Mist", CHAOS_MIST, 0, 0, TruthUncertain::settleTheMist)
            .description("End the Chaos Mist and choose the one thing in it that was certain.")
            .notCopyable();

    /** Every wheel, key 1 first. */
    static final java.util.List<AbilityWheel> WHEELS = java.util.List.of(BROKERING, SHADOWS, PROSECUTION, AMBITION, UNDER_TABLE, OVERSIGHT, TRUTH_AND_CHAOS);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns();
    }

    private Truth() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Brokering wheel. */
    public static void truthBrokering(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, BROKER)) BROKERING.press(player);
    }

    /** Key 2: the Shadows wheel. */
    public static void truthShadows(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SHADOW_MERCHANT)) SHADOWS.press(player);
    }

    /** Key 3: the Prosecution wheel. */
    public static void truthProsecution(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PROSECUTOR)) PROSECUTION.press(player);
    }

    /** Key 4: the Ambition wheel. */
    public static void truthAmbition(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, AMBITIONIST)) AMBITION.press(player);
    }

    /** Key 5: the Under the Table wheel. */
    public static void truthUnderTheTable(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, UNDER_THE_TABLE)) UNDER_TABLE.press(player);
    }

    /** Key 6: the Overseer and Vortex wheel. */
    public static void truthOversight(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, OVERSEER)) OVERSIGHT.press(player);
    }

    /** Key 7: the Truth and Chaos list. */
    public static void truthChaos(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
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
        String mood = TruthBrokering.mood(player, looked);
        String icon = mood.startsWith("angry") ? "mood_angry" : mood.contains("afraid") ? "mood_afraid" : "mood_calm";
        ScreenImages.show(player, MOOD, TruthFx.SMALL + icon, ScreenAnchor.CENTER, 12, 8, 12, 22);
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
        if (mob instanceof AbstractPiglin) return isTruth(player, BROKER);
        if (!isTruth(player, SHADOW_MERCHANT)) return false;
        return mob instanceof EnderMan || mob instanceof Phantom
                || mob.getMaxHealth() < AURA_WEAK && mob.distanceToSqr(player) <= AURA_RADIUS * AURA_RADIUS;
    }

    // =========================
    // Deals of the Mist Sphere made by a Chaos Mist Beyonder
    // =========================

    /** What a creature wants most is worth this many times as much to it. */
    static final double WANTED_WORTH = 3;

    static {
        Spells.addNeitherCheck(entity -> isTruth(entity, TRUTH));                        // The Gray Is the Truth
        Contracts.addPriceRule((mob, player, price) -> player != null && isTruth(player, BROKER)
                ? price * Shade.priceScale(Shade.of(mob)) : price);
        Contracts.addWorthRule((player, mob, stack, worth) -> isTruth(player, BROKER) && Wants.is(mob, stack)
                ? worth * WANTED_WORTH : worth);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class TruthEvents {

        @SubscribeEvent
        public static void onTruthTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            TruthShadows.tick(player, sl);
            TruthNightMarket.tick(player, sl);
            TruthSealedTable.tick(player, sl);
            TruthVortex.tick(player, sl);
            TruthForm.tick(player);
            if (player.tickCount % 20 != 0) return;
            TruthContacts.secondTick(player, sl);
            TruthProsecution.secondTick(player, sl);
            TruthAmbition.secondTick(player, sl);
            TruthSealedTable.secondTick(player, sl);
            TruthOverseer.secondTick(player, sl);
            TruthUncertain.secondTick(player, sl);
        }

        @SubscribeEvent
        public static void onTruthServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            TruthOpposites.serverTick(time);
            TruthSentences.serverTick(time);
            TruthFlaws.serverTick(time);
            TruthUncertain.serverTick(time);
        }

        @SubscribeEvent
        public static void onTruthServerStops(ServerStoppingEvent event) {
            TruthOpposites.clear();
            TruthSentences.clear();
            TruthFlaws.clear();
            TruthUncertain.clear();
            event.getServer().getPlayerList().getPlayers().forEach(TruthEvents::leaves);
        }

        /** What they left with someone comes back to them, and nothing of theirs stays on others. */
        private static void leaves(ServerPlayer player) {
            TruthTable.gone(player);
            TruthSealedTable.gone(player);
            TruthVortex.end(player, false);
        }

        @SubscribeEvent
        public static void onTruthLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) leaves(player);
        }

        /** Before anything has changed the blow. */
        @SubscribeEvent(priority = Priority.HIGHEST)
        public static void onTruthPlainBlow(LivingAttackEvent event) {
            if (!event.getEntity().level().isClientSide()) TruthOpposites.attacked(event);
        }

        /** After everything has. */
        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onTruthDamage(LivingDamageEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            TruthOpposites.damaged(event);
            TruthUncertain.damaged(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onTruthDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) TruthUncertain.died(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onTruthDrops(LivingDropsEvent event) {
            if (!event.getEntity().level().isClientSide()) TruthUncertain.dropped(event);
        }

        @SubscribeEvent
        public static void onTruthEffectApplies(MobEffectEvent.Applicable event) {
            if (!event.getEntity().level().isClientSide()) TruthOpposites.applicable(event);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onTruthAttacked(LivingAttackEvent event) {
            return !event.getEntity().level().isClientSide()
                    && (TruthSentences.attacked(event) || TruthUncertain.attacked(event) || TruthShadows.attacked(event) || TruthProsecution.attacked(event) || TruthTable.attacked(event)
                    || TruthForm.attacked(event) || TruthVortex.attacked(event) || TruthOverseer.attacked(event));
        }

        @SubscribeEvent
        public static void onTruthHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            if (event.getSource().getEntity() instanceof Player attacker) Provoked.by(event.getEntity(), attacker);
            TruthBrokering.hurt(event);
            TruthShadows.hurt(event);
            TruthProsecution.hurt(event);
            TruthNightMarket.hurt(event);
            TruthAmbition.hurt(event);
            TruthTable.hurt(event);
            TruthOverseer.hurt(event);
            TruthVortex.hurt(event);
            TruthFlaws.hurt(event);
            TruthOpposites.hurt(event);
        }

        @SubscribeEvent
        public static boolean onTruthHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (TruthSentences.healed(event)) return true;
            TruthTable.healed(event);
            return false;
        }

        @SubscribeEvent
        public static void onTruthEffect(MobEffectEvent.Added event) {
            if (!event.getEntity().level().isClientSide()) TruthTable.blessed(event);
        }

        @SubscribeEvent
        public static void onTruthTrade(TradeWithVillagerEvent event) {
            if (!event.getAbstractVillager().level().isClientSide()) TruthTable.traded(event.getAbstractVillager(), event.getEntity());
        }

        @SubscribeEvent
        public static void onTruthJoin(EntityJoinLevelEvent event) {
            if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) TruthTable.joined(mob);
        }

        @SubscribeEvent
        public static void onTruthJump(LivingEvent.LivingJumpEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) TruthVortex.jumped(player);
        }

        @SubscribeEvent
        public static void onTruthChat(ServerChatEvent event) {
            TruthTable.said(event.getPlayer(), event.getRawText());
            TruthUncertain.said(event);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onTruthDeath(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            if (TruthVortex.died(event) || TruthUncertain.diedNot(event)) return true;
            TruthAmbition.died(event.getEntity());
            if (event.getEntity() instanceof ServerPlayer player) leaves(player);
            return false;
        }

        @SubscribeEvent
        public static boolean onTruthSwing(AttackEntityEvent event) {
            return event.getEntity() instanceof ServerPlayer player && TruthShadows.inForm(player);
        }

        @SubscribeEvent
        public static boolean onTruthTarget(LivingChangeTargetEvent event) {
            return event.getNewTarget() instanceof ServerPlayer player && leavesAlone(event.getEntity(), player);
        }

        @SubscribeEvent
        public static boolean onTruthGive(PlayerInteractEvent.EntityInteractSpecific event) {
            return TruthBrokering.give(event) || TruthTrader.interact(event);
        }

        @SubscribeEvent
        public static void onTruthLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onTruthRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isTruth(LivingEntity entity, int sequence) {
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
        TruthBrokering.clearState(player);
        TruthShadows.clearState(player);
        TruthNightMarket.clearState(player);
        TruthProsecution.clearState(player);
        TruthAmbition.clearState(player);
        TruthTable.clearState(player);
        TruthSealedTable.clearState(player);
        TruthOverseer.clearState(player);
        TruthVortex.clearState(player);
        TruthForm.clearState(player);
        TruthOpposites.clearState(player);
        TruthSentences.clearState(player);
        TruthFlaws.clearState(player);
        TruthUncertain.clearState(player);
    }
}
