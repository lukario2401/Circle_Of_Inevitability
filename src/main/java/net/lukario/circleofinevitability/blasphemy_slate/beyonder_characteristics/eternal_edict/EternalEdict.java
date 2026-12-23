package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * The Eternal Edict Pathway of the Goddess of Fate (Lord of the Mysteries), Sequence 9 to 0, named after
 * its Sequence 0. It gathers threads of a creature's fate, weaves with them, and judges by cutting them. Every key is a
 * wheel: sneak + key chooses, the key alone fires the last pick. No entry has a cooldown: spirituality, the threads you
 * hold and the Vow of Silence are the limits.
 *
 *   1 Fate Sensation   Feel the Flow 9, Pluck a Thread 9, Follow the Thread 9, Feel the Change 9     EternalEdictSensation
 *   2 Fate Symphony    Fate Symphony 8, A Phrase for One 8, Gentle Movement 8, Prepare a Score 8,    EternalEdictSymphony
 *                      Close Your Eyes 8
 *   3 Fate Prying      Pry Into Fate 7, Read One Thread 7, Read Ahead 7, Foretell 7                  EternalEdictPrying
 *   4 Words of Fate    It Cannot Be Avoided 6, You Will Fall Here 6, You Will Not Reach Me 6,        EternalEdictWords
 *                      You Will Live 6
 *   5 False Death      False Death 5, Prepared Death 5, Rise Again 5, Declared Dead 5                EternalEdictDeath
 *   6 Fatebending      Bend Fate 4, Tie Fates 4, Fated Meeting 4, Mythical Form 4,                   EternalEdictBending, EternalEdictForm
 *                      Destiny Thread 3                                                              DestinyThread
 *   7 Weave, Judge,    The Loom 3, The Web 3                                                         EternalEdictLoom
 *     Gather           Woven Past 2, A New Fate 2                                                    EternalEdictPast
 *                      The Blade of Fate 1, Sever 1                                                  EternalEdictBlade
 *                      Final Judgement 0, The River of Fate 0, The Eternal Edict 0                   EternalEdictJudgement
 *
 * Passives are in EternalEdictPassives (9 to 1) and EternalEdictJudgement (Eternal Life, 0).
 *
 * Reusable parts live outside: status/FateThreads (threads one creature holds of another's fate) and combat/LatentFates
 * (what already waits in a creature, made to happen).
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) below, draw its icon in tools/model_gen/blade_of_fate/icons.py. Design:
 * docs/pathways/eternal_edict/ETERNAL_EDICT.md.
 */
public final class EternalEdict {

    public static final String PATHWAY = "Eternal Edict";

    // =========================
    // The Sequences
    // =========================
    static final int DREAMLESS = 9;
    static final int MUSICIAN = 8;
    static final int FATE_PRYER = 7;
    static final int MUTE = 6;
    static final int DECEASED = 5;
    static final int FATEBENDER = 4;
    static final int FATES_ATTENDANT = 3;
    static final int WEB_WEAVER = 2;
    static final int BLADE = 1;
    static final int ETERNAL_EDICT = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;
    /** Every thread held of a target makes what you do to it this much stronger. */
    static final float GRIP_PER_THREAD = 0.1f;

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel SENSATION = wheel("blade_of_fate_sensation", "Fate Sensation")
            .entry("feel_the_flow", EternalEdictFx.WHEEL + "feel_the_flow", "Feel the Flow", DREAMLESS, EternalEdictSensation.FLOW_COST, 0, EternalEdictSensation::feelTheFlow)
            .description("Feel every life within 24 blocks through walls for 10 seconds, and which of them hunt you. You gather a thread of the fate of whoever you look at. Every thread you hold of a creature makes what you do to it 10% stronger.")
            .entry("pluck_a_thread", EternalEdictFx.WHEEL + "pluck_a_thread", "Pluck a Thread", DREAMLESS, EternalEdictSensation.PLUCK_COST, 0, EternalEdictSensation::pluck)
            .description("Pluck the fate of the enemy you look at: a small wound, whatever it was preparing is interrupted, and you gather a thread of it.")
            .entry("follow_the_thread", EternalEdictFx.WHEEL + "follow_the_thread", "Follow the Thread", DREAMLESS, EternalEdictSensation.FOLLOW_COST, 0, EternalEdictSensation::follow)
            .description("Choose something your fate is tied to: a creature you hold threads of, what hunts you, your bed, or the place you last died. For a minute a thread only you see leads there.")
            .notCopyable()
            .entry("feel_the_change", EternalEdictFx.WHEEL + "feel_the_change", "Feel the Change", DREAMLESS, EternalEdictSensation.CHANGE_COST, 0, EternalEdictSensation::feelTheChange)
            .description(EternalEdictSensation::changeDescription);

    static final AbilityWheel SYMPHONY = wheel("blade_of_fate_symphony", "Fate Symphony")
            .entry("fate_symphony", EternalEdictFx.WHEEL + "fate_symphony", "Fate Symphony", MUSICIAN, EternalEdictSymphony.SYMPHONY_COST, 0, EternalEdictSymphony::symphony)
            .description("Play the violin. Every 2 seconds one thing that already waits in each enemy within 16 blocks is made to happen: old wounds open, ill luck strikes, an unsteady mind breaks, sickness spreads. After three movements the crescendo calls up all of it at once. You can walk while you play; a heavy blow ends it. Pick it again to end on a last chord.")
            .free(EternalEdictSymphony::isPlaying)
            .notCopyable()
            .entry("phrase_for_one", EternalEdictFx.WHEEL + "phrase_for_one", "A Phrase for One", MUSICIAN, EternalEdictSymphony.PHRASE_COST, 0, EternalEdictSymphony::phrase)
            .description("A few notes for the enemy you look at: a cut of sound, and two of the things that wait in it happen now.")
            .entry("gentle_movement", EternalEdictFx.WHEEL + "gentle_movement", "Gentle Movement", MUSICIAN, EternalEdictSymphony.GENTLE_COST, 0, EternalEdictSymphony::gentle)
            .description("A soft piece for you and your friends within 12 blocks: it heals, makes the good things already on them last twice as long, and brings good luck.")
            .entry("prepare_a_score", EternalEdictFx.WHEEL + "prepare_a_score", "Prepare a Score", MUSICIAN, EternalEdictSymphony.SCORE_COST, 0, EternalEdictSymphony::prepareScore)
            .description(EternalEdictSymphony::scoreDescription)
            .notCopyable()
            .entry("close_your_eyes", EternalEdictFx.WHEEL + "close_your_eyes", "Close Your Eyes", MUSICIAN, 0, 0, EternalEdictSymphony::closeYourEyes)
            .description("Give up your sight and hear instead: everything alive within 32 blocks shows through walls, hidden or not, nothing can blind you, and your music is 30% stronger. Pick it again to open your eyes.")
            .notCopyable();

    static final AbilityWheel PRYING = wheel("blade_of_fate_prying", "Fate Prying")
            .entry("pry_into_fate", EternalEdictFx.WHEEL + "pry_into_fate", "Pry Into Fate", FATE_PRYER, EternalEdictPrying.PRY_COST, 0, EternalEdictPrying::pry)
            .description("For 20 seconds you see the threads between creatures within 32 blocks: red hunts, gold belongs to, white is kin, violet has a death between them. You gather a thread of every enemy in view, five at most.")
            .notCopyable()
            .entry("read_one_thread", EternalEdictFx.WHEEL + "read_one_thread", "Read One Thread", FATE_PRYER, EternalEdictPrying.READ_COST, 0, EternalEdictPrying::readOne)
            .description("Read the creature you look at: what it wants, why, where it comes from, and what it will do next. You gather two threads of it.")
            .notCopyable()
            .entry("read_ahead", EternalEdictFx.WHEEL + "read_ahead", "Read Ahead", FATE_PRYER, EternalEdictPrying.AHEAD_COST, 0, EternalEdictPrying::readAhead)
            .description("For 10 seconds you have already read what your enemies do: each blow from a creature you hold threads of uses up one thread and misses you. From Sequence 4 it lands on that creature's nearest enemy, or itself.")
            .entry("foretell", EternalEdictFx.WHEEL + "foretell", "Foretell", FATE_PRYER, EternalEdictPrying.FORETELL_COST, 0, EternalEdictPrying::foretell)
            .description("Say what the enemy you look at will do in the next 10 seconds: strike, run, use a power, or bleed. If you are right its fate is settled: it is wounded, held for 2 seconds, and you gather two threads. If not, nothing.")
            .notCopyable();

    static final AbilityWheel WORDS = wheel("blade_of_fate_words", "Words of Fate")
            .entry("it_cannot_be_avoided", EternalEdictFx.WHEEL + "it_cannot_be_avoided", "It Cannot Be Avoided", MUTE, EternalEdictWords.AVOIDED_COST, 0, EternalEdictWords::itCannotBeAvoided)
            .description(EternalEdictWords.described("The enemy you look at lives through its worst moment again: it is hurt by a share of all it has ever suffered, held for 2 seconds and afraid for 6."))
            .entry("you_will_fall_here", EternalEdictFx.WHEEL + "you_will_fall_here", "You Will Fall Here", MUTE, EternalEdictWords.FALL_COST, 0, EternalEdictWords::youWillFallHere)
            .description(EternalEdictWords.described("Name the place where the enemy you look at stands. For 20 seconds it takes 25% more damage, more for each thread, and it cannot go further than 12 blocks from there (shorter for bosses and players). If it falls there, half the price returns to you."))
            .entry("you_will_not_reach_me", EternalEdictFx.WHEEL + "you_will_not_reach_me", "You Will Not Reach Me", MUTE, EternalEdictWords.REACH_COST, 0, EternalEdictWords::youWillNotReachMe)
            .description(EternalEdictWords.described("For 10 seconds (less for bosses and players) the enemy you look at cannot come within 5 blocks of you, and what it throws falls short."))
            .entry("you_will_live", EternalEdictFx.WHEEL + "you_will_live", "You Will Live", MUTE, EternalEdictWords.LIVE_COST, 0, EternalEdictWords::youWillLive)
            .description(EternalEdictWords.described("Say it to the friend you look at, or to yourself. For 20 seconds a deadly blow leaves them on one heart, and nothing can hurt them for the 2 seconds after."));

    static final AbilityWheel FALSE_DEATH = wheel("blade_of_fate_false_death", "False Death")
            .entry("false_death", EternalEdictFx.WHEEL + "false_death", "False Death", DECEASED, EternalEdictDeath.FALSE_COST, 0, EternalEdictDeath::falseDeath)
            .description("Drop dead. A body that looks like you falls where you stand: whatever hunts you hunts it, and your harmful effects, curses, marks and ill luck fall onto it. You walk away unseen and quick for 10 seconds, or until you strike. Whoever destroys the body believes you dead and forgets you for 30 seconds.")
            .notCopyable()
            .entry("prepared_death", EternalEdictFx.WHEEL + "prepared_death", "Prepared Death", DECEASED, EternalEdictDeath.PREPARED_COST, 0, EternalEdictDeath::preparedDeath)
            .description("For 5 minutes your next death is already arranged: the killing blow kills a false you, and you stand up to 10 blocks away with a third of your health, unseen for 6 seconds.")
            .notCopyable()
            .entry("rise_again", EternalEdictFx.WHEEL + "rise_again", "Rise Again", DECEASED, EternalEdictDeath.RISE_COST, 0, EternalEdictDeath::riseAgain)
            .description("Go back into your false body from up to 64 blocks away. It sits up: enemies within 6 blocks are wounded and flee, and you are free of whatever clung to you.")
            .notCopyable()
            .entry("declared_dead", EternalEdictFx.WHEEL + "declared_dead", "Declared Dead", DECEASED, EternalEdictDeath.DECLARED_COST, 0, EternalEdictDeath::declaredDead)
            .description("For 15 seconds (half as long for a boss) the world treats the enemy you look at as dead. It cannot be healed or helped, its blessings end, its servants and friends leave it, and its blows are 30% weaker.");

    static final AbilityWheel FATEBENDING = wheel("blade_of_fate_bending", "Fatebending")
            .entry("bend_fate", EternalEdictFx.WHEEL + "bend_fate", "Bend Fate", FATEBENDER, EternalEdictBending.BEND_COST, 0, EternalEdictBending::bendFate)
            .description("Look at an enemy: for 20 seconds everything goes wrong for it. Its blows miss, its shots curve away, it stumbles, and ill luck finds it. Look at a friend, or at nobody for yourself: everything goes right. A quarter of all blows miss them, theirs land hard, their shots curve in, and good luck follows.")
            .entry("tie_fates", EternalEdictFx.WHEEL + "tie_fates", "Tie Fates", FATEBENDER, EternalEdictBending.TIE_COST, 0, EternalEdictBending::tieFates)
            .description("Choose: the enemy you look at and up to four others within 12 blocks of it share half of what any of them suffers for 15 seconds; or its fate is tied to yours, and it suffers 40% of what is done to you.")
            .entry("fated_meeting", EternalEdictFx.WHEEL + "fated_meeting", "Fated Meeting", FATEBENDER, EternalEdictBending.MEETING_COST, 0, EternalEdictBending::fatedMeeting)
            .description("Choose the creature you look at, or any you hold threads of in this world, however far. It comes to you, you go to it, or it meets another of them.")
            .notCopyable()
            .entry("mythical_form", EternalEdictFx.WHEEL + "mythical_form", "Mythical Form", FATEBENDER, EternalEdictForm.COST, 0, EternalEdictForm::mythicalForm)
            .description(EternalEdictForm::description)
            .free(EternalEdictForm::isInForm)
            .notCopyable()
            .entry("destiny_thread", EternalEdictFx.WHEEL + "destiny_thread", "Destiny Thread", FATES_ATTENDANT, DestinyThread.COST, 0, DestinyThread::spin)
            .description("Draw the destiny of the creature you look at out as a thread you can hold. Whoever holds it knows where that creature is, how it fares and what it does, in any world. Use it to follow it; it snaps when the creature dies.")
            .notCopyable();

    /** More than six entries: it opens as a list, in groups. */
    static final AbilityWheel EDICT = wheel("blade_of_fate_edict", "Weave, Judge, Gather")
            .group("Weave")
            .entry("the_loom", EternalEdictFx.WHEEL + "the_loom", "The Loom", FATES_ATTENDANT, 0, 0, EternalEdictLoom::openLoom)
            .description(EternalEdictLoom::description)
            .notCopyable()
            .entry("the_web", EternalEdictFx.WHEEL + "the_web", "The Web", FATES_ATTENDANT, EternalEdictLoom.WEB_COST, 0, EternalEdictLoom::theWeb)
            .description(EternalEdictLoom::webDescription)
            .notCopyable()
            .entry("woven_past", EternalEdictFx.WHEEL + "woven_past", "Woven Past", WEB_WEAVER, EternalEdictPast.COST, 0, EternalEdictPast::wovenPast)
            .description("Weave something into a past that never had it. An enemy was wounded long ago, never learnt its powers, always feared you, lost someone dear, or was your friend. You or your friend rested well, trained for this, or has survived worse. What really happened stays as it was; everyone only lives with the other.")
            .notCopyable()
            .entry("a_new_fate", EternalEdictFx.WHEEL + "a_new_fate", "A New Fate", WEB_WEAVER, EternalEdictPast.FATE_COST, 0, EternalEdictPast::aNewFate)
            .description("Draw three possible futures for yourself, or for the friend you look at, and choose one. Each is a gift and a price, and lasts 3 minutes. Choosing none costs nothing.")
            .notCopyable()
            .group("Judge")
            .entry("the_blade", EternalEdictFx.WHEEL + "the_blade", "The Blade of Fate", BLADE, EternalEdictBlade.COST, 0, EternalEdictBlade::theBlade)
            .description("Take the silver-black blade in your hand for a minute. Every blow cuts one branch from the target's fate: a blessing ends, you gather a thread, and half the blow goes past armour. What is left below a tenth of its health ends. Pick it again to put it away.")
            .free(EternalEdictBlade::isDrawn)
            .notCopyable()
            .entry("sever", EternalEdictFx.WHEEL + "sever", "Sever", BLADE, EternalEdictBlade.SEVER_COST, 0, EternalEdictBlade::sever)
            .description("Cut one thing out of the enemy you look at, with every thread you hold of it: its Future (it cannot act on what it plans), its Power (it counts as lower Sequences), its Fortune (every blessing, and its luck), its Bonds (servants and friends are gone), or its Life. The more threads, the deeper the cut.")
            .entry("final_judgement", EternalEdictFx.WHEEL + "final_judgement", "Final Judgement", ETERNAL_EDICT, EternalEdictJudgement.JUDGEMENT_COST, 0, EternalEdictJudgement::finalJudgement)
            .description("The blade falls on everything within 64 blocks you hold threads of, one after another, harder for each thread. Whoever you hold completely and is already below a third of its health simply ends.")
            .group("Gather")
            .entry("river_of_fate", EternalEdictFx.WHEEL + "river_of_fate", "The River of Fate", ETERNAL_EDICT, EternalEdictJudgement.RIVER_COST, 0, EternalEdictJudgement::river)
            .description("For 30 seconds the river runs through everything within 48 blocks. You gather a thread of every enemy in it every 2 seconds and the current carries them where you look. You and your friends are healed in it, and none of you can die there.")
            .free(EternalEdictJudgement::riverRuns)
            .notCopyable()
            .entry("eternal_edict", EternalEdictFx.WHEEL + "eternal_edict", "The Eternal Edict", ETERNAL_EDICT, EternalEdictJudgement.EDICT_COST, 0, EternalEdictJudgement::eternalEdict)
            .description("Name the end of one creature you hold threads of, however far in this world. After 30 seconds it comes: it dies, sleeps, leaves the world for a minute, serves you for three, or is forgiven and healed. Only your death, or your word, undoes it.")
            .notCopyable();

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(SENSATION, SYMPHONY, PRYING, WORDS, FALSE_DEATH, FATEBENDING, EDICT);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns();
    }

    private EternalEdict() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Fate Sensation wheel. */
    public static void fateSensation(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DREAMLESS)) SENSATION.press(player);
    }

    /** Key 2: the Fate Symphony wheel. */
    public static void fateSymphony(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, MUSICIAN)) SYMPHONY.press(player);
    }

    /** Key 3: the Fate Prying wheel. */
    public static void fatePrying(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FATE_PRYER)) PRYING.press(player);
    }

    /** Key 4: the Words of Fate wheel. */
    public static void wordsOfFate(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, MUTE)) WORDS.press(player);
    }

    /** Key 5: the False Death wheel. */
    public static void falseDeath(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DECEASED)) FALSE_DEATH.press(player);
    }

    /** Key 6: the Fatebending wheel. */
    public static void fatebending(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FATEBENDER)) FATEBENDING.press(player);
    }

    /** Key 7: the Weave, Judge, Gather list. */
    public static void weaveJudgeGather(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, FATES_ATTENDANT)) EDICT.press(player);
    }

    // =========================
    // Threads
    // =========================

    static {
        FateThreads.addCapRule(who -> {
            if (!isEternalEdict(who, DREAMLESS)) return 0;
            return isEternalEdict(who, BLADE) ? 9 : isEternalEdict(who, FATEBENDER) ? 7 : isEternalEdict(who, FATE_PRYER) ? 5 : 3;
        });
    }

    /** Gathers threads and shows it. Returns how many are held now. */
    static int gather(LivingEntity caster, LivingEntity target, int amount) {
        int before = FateThreads.count(caster, target), now = FateThreads.gather(caster, target, amount);
        if (now > before && caster.level() instanceof ServerLevel sl) EternalEdictFx.threadGathered(sl, caster, target, now);
        return now;
    }

    /** How much stronger the threads held of this target make what is done to it (1 with none). */
    static float grip(LivingEntity caster, LivingEntity target) {
        return 1f + GRIP_PER_THREAD * FateThreads.count(caster, target);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class EternalEdictEvents {

        @SubscribeEvent
        public static void onEternalEdictTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            EternalEdictSensation.tick(player, sl);
            EternalEdictSymphony.tick(player, sl);
            EternalEdictPrying.tick(player, sl);
            EternalEdictWords.tick(player, sl);
            EternalEdictPassives.tick(player, sl);
            EternalEdictDeath.tick(player, sl);
            EternalEdictBending.tick(player, sl);
            EternalEdictForm.tick(player, sl);
            EternalEdictLoom.tick(player, sl);
            EternalEdictPast.tick(player, sl);
            EternalEdictBlade.tick(player, sl);
            EternalEdictJudgement.tick(player, sl);
        }

        /** A blow about to land: true stops it. */
        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onEternalEdictAttacked(LivingAttackEvent event) {
            return !event.getEntity().level().isClientSide()
                    && (EternalEdictSensation.attacked(event) || EternalEdictPrying.attacked(event) || EternalEdictWords.attacked(event)
                    || EternalEdictDeath.attacked(event) || EternalEdictBending.attacked(event) || EternalEdictForm.attacked(event)
                    || EternalEdictPast.attacked(event) || EternalEdictJudgement.attacked(event));
        }

        @SubscribeEvent
        public static void onEternalEdictHurt(LivingHurtEvent event) {
            if (event.getEntity().level().isClientSide()) return;
            EternalEdictSymphony.hurt(event);
            EternalEdictPrying.hurt(event);
            EternalEdictWords.hurt(event);
            EternalEdictPassives.hurt(event);
            EternalEdictDeath.hurt(event);
            EternalEdictBending.hurt(event);
            EternalEdictForm.hurt(event);
            EternalEdictLoom.hurt(event);
            EternalEdictPast.hurt(event);
            EternalEdictBlade.hurt(event);
            EternalEdictJudgement.hurt(event);
        }

        /** Eternal Life: true, and they are not dead. */
        @SubscribeEvent(priority = Priority.NORMAL)
        public static boolean onEternalEdictNotDead(LivingDeathEvent event) {
            return !event.getEntity().level().isClientSide() && EternalEdictJudgement.diedNot(event);
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static void onEternalEdictDeath(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide() && event.getEntity() instanceof ServerPlayer player) clearState(player);
        }

        @SubscribeEvent
        public static void onEternalEdictLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onEternalEdictRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onEternalEdictLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            clearState(event.getEntity());
            FateThreads.drop(event.getEntity());
            EternalEdictFx.forget(event.getEntity());
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isEternalEdict(LivingEntity entity, int sequence) {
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
        EternalEdictSensation.clearState(player);
        EternalEdictSymphony.clearState(player);
        EternalEdictPrying.clearState(player);
        EternalEdictWords.clearState(player);
        EternalEdictPassives.clearState(player);
        EternalEdictDeath.clearState(player);
        EternalEdictBending.clearState(player);
        EternalEdictForm.clearState(player);
        EternalEdictLoom.clearState(player);
        EternalEdictPast.clearState(player);
        EternalEdictBlade.clearState(player);
        EternalEdictJudgement.clearState(player);
    }
}
