package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Everlasting: the Initiator Pathway of the Inextinguishable Ravings (Lord of the Mysteries), Sequence 9 to 0, named after its
 * Sequence 0. It is the Pathway of the voice: it opens gates on a ladder into the heavens (Heaven, Gates), gets into heads by being
 * heard (status/Resonance, combat/Voice), plants living Secrets there (status/Implanted), wakes them with songs, and takes the
 * mind in the end. Its price is that somebody else speaks through it (EverlastingRavings). Every key is a wheel: sneak + key
 * chooses, the key alone fires the last pick. No entry has a cooldown: spirituality, Resonance and Ravings are the limits.
 *
 *   1 Initiation    Midoro's Worship 9                                                             EverlastingLadder
 *     (a list)      a Word for every gate 9 (the Formless Door 3)                                  EverlastingWords
 *   2 Commentary    Read the Heart, Remark, Praise, Critique, Running Commentary, Review 8         EverlastingCommentary
 *   3 Oratory       Address, Let Me Finish, Eyes on Me, Persuade, Mouthpiece, Sow Doubt 7          EverlastingOratory
 *   4 Song          a melody for every gate 6 (the Formless Door 3)                                EverlastingSongs
 *     (a list)
 *   5 Secrets       a living Secret for every gate 5 (the Formless Door 3), Share Knowledge 5,     EverlastingSecrets
 *     (a list)      Dangerous Knowledge 5, Open Secret 5
 *   6 Philosophy    The Question 4                                                                 EverlastingQuestion
 *     (a list)      I Think Therefore I Am There, You Are Only a Thought, Materialism, Zeno's      EverlastingPhilosophy
 *                   Paradox, Stoicism, Nihilism 4
 *                   Mythical Form 4                                                                EverlastingForms
 *   7 The Voice     Sealed Letter 3, Borrowed Thought 2                                            EverlastingLetters, GreatOldOnes
 *     (a list)      The True Name 3, Listen to Him 3, Voice of the Heart 1, Think of Me 1          EverlastingVoice
 *                   Take a Body 2                                                                  EverlastingBodies
 *                   Creed 0                                                                        EverlastingCreeds
 *                   The Inextinguishable Ravings 0                                                 EverlastingRaving
 *
 * Insights and passives: EverlastingInsights, EverlastingPassives. Looks: EverlastingFx, EverlastingFxHigher, EverlastingFxHighest.
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) below, draw its icon in tools/model_gen/everlasting. A new gate is one chain in Heaven, a new Great Old
 * One one in GreatOldOnes, a new question one line in Questions, a new creed one in EverlastingCreeds. Events: EverlastingPart.
 * Design: docs/pathways/everlasting/EVERLASTING.md.
 */
public final class Everlasting {

    public static final String PATHWAY = "Everlasting";

    // =========================
    // The Sequences
    // =========================
    static final int INITIATOR = 9;
    static final int COMMENTATOR = 8;
    static final int ORATOR = 7;
    static final int SINGER = 6;
    static final int SECRET_TRANSMITTER = 5;
    static final int PHILOSOPHER = 4;
    static final int MESSENGER = 3;
    static final int ATTENDANT = 2;
    static final int VOICE = 1;
    static final int EVERLASTING = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;
    /** What full Resonance, and full Ravings, add to what is done to a mind. */
    static final float SWAY = 0.5f, RAVING = 0.5f;

    /** What listens to the world, in this order. */
    static final List<EverlastingPart> PARTS = List.of(new EverlastingRavings(), new EverlastingGaze(), new EverlastingInsights(), new EverlastingPassives(), new EverlastingLadder(), new EverlastingWords(),
            new EverlastingCommentary(), new EverlastingOratory(), new EverlastingSongs(), new EverlastingSecrets(),
            new EverlastingQuestion(), new EverlastingPhilosophy(), new EverlastingForms(),
            new EverlastingLetters(), new EverlastingVoice(), new EverlastingBodies(), new EverlastingCreeds(), new EverlastingRaving());

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel INITIATION = initiation();

    static final AbilityWheel COMMENTARY = wheel("everlasting_commentary", "Commentary")
            .entry("read_the_heart", icon("read_the_heart"), "Read the Heart", COMMENTATOR, EverlastingCommentary.READ_COST, 0, EverlastingCommentary::readTheHeart)
            .description("For 15 seconds every creature near you shows what it is inclined to do, in red if you are the one it means. The one you look at also gets the most fitting answer, in words.")
            .entry("remark", icon("remark"), "Remark", COMMENTATOR, EverlastingCommentary.REMARK_COST, 0, EverlastingCommentary::remark)
            .description("Say the one thing that fits the enemy you look at best right now, and it hits home. A caster is interrupted, a wounded one bleeds, a lonely one is afraid, one in a crowd is turned upon.")
            .entry("praise", icon("praise"), "Praise", COMMENTATOR, EverlastingCommentary.PRAISE_COST, 0, EverlastingCommentary::praise)
            .description("The friend you look at, or you, gets better at what they are doing for 30 seconds: striking, shooting, running, digging or getting over a wound.")
            .entry("critique", icon("critique"), "Critique", COMMENTATOR, EverlastingCommentary.CRITIQUE_COST, 0, EverlastingCommentary::critique)
            .description("Take apart the last blow you or a friend near you took. For 30 seconds that kind of blow does 40% less to you and every friend who hears you. More kinds at once from Sequence 6 and 4.")
            .entry("running_commentary", icon("running_commentary"), "Running Commentary", COMMENTATOR, EverlastingCommentary.RUNNING_COST, 0, EverlastingCommentary::runningCommentary)
            .description("Talk through the whole fight, for a little spirituality every second. Your voice sinks into every enemy who hears it, you are told what is about to hit you, and whatever you were told of does 25% less. Pick it again to stop.")
            .free(player -> EverlastingCommentary.isCommenting(player))
            .notCopyable()
            .entry("review", icon("review"), "Review", COMMENTATOR, EverlastingCommentary.REVIEW_COST, 0, EverlastingCommentary::review)
            .description("Your final word on the enemy you look at. It uses up all your Resonance in it and does more damage the more there was. If it dies of it, every enemy who hears is impressed.");

    static final AbilityWheel ORATORY = wheel("everlasting_oratory", "Oratory")
            .entry("address", icon("address"), "Address", ORATOR, EverlastingOratory.ADDRESS_COST, 0, EverlastingOratory::address)
            .description("A speech of three sentences. Each makes your friends stronger, tougher or faster and sinks into your enemies. At the last word whoever is Moved lays down its arms. One heavy blow breaks it off.")
            .notCopyable()
            .entry("let_me_finish", icon("let_me_finish"), "Let Me Finish", ORATOR, EverlastingOratory.FINISH_COST, 0, EverlastingOratory::letMeFinish)
            .description("For 8 seconds your voice cuts in on every enemy near you the moment it starts to strike, shoot or cast. Twice for each, 3 times and longer from Sequence 4.")
            .notCopyable()
            .entry("eyes_on_me", icon("eyes_on_me"), "Eyes on Me", ORATOR, EverlastingOratory.EYES_COST, 0, EverlastingOratory::eyesOnMe)
            .description("Every enemy who hears you stops, turns to you and forgets the others for 6 seconds. If one of your Mouthpieces is near, they look at that one instead.")
            .entry("persuade", icon("persuade"), "Persuade", ORATOR, EverlastingOratory.PERSUADE_COST, 0, EverlastingOratory::persuade)
            .description("Ask something of an enemy who is Moved (50 Resonance), or of a villager: go away, drop that, lie down, tell me everything. Whoever is Convinced (75) can be asked to stand with you. It uses up 50 Resonance.")
            .notCopyable()
            .entry("mouthpiece", icon("mouthpiece"), "Mouthpiece", ORATOR, EverlastingOratory.MOUTHPIECE_COST, 0, EverlastingOratory::mouthpiece)
            .description(EverlastingOratory::mouthpieceDescription)
            .notCopyable()
            .entry("sow_doubt", icon("sow_doubt"), "Sow Doubt", ORATOR, EverlastingOratory.DOUBT_COST, 0, EverlastingOratory::sowDoubt)
            .description("For 8 seconds enemies who hear you hold back at the last moment, more often the deeper your voice sits in them, and nothing they do helps one another.");

    static final AbilityWheel SONG = song();
    static final AbilityWheel SECRETS = secrets();

    static final AbilityWheel PHILOSOPHY = wheel("everlasting_philosophy", "Philosophy")
            .group("The philosophical world")
            .entry("the_question", icon("the_question"), "The Question", PHILOSOPHER, EverlastingQuestion.QUESTION_COST, 0, EverlastingQuestion::theQuestion)
            .description("Draw an enemy and whoever listens beside it into a question without an answer. They stand like statues while they think. Whoever is Convinced (75 Resonance) never finds the way out: it turns to stone, goes mad or loses control. 10 Ravings.")
            .group("Doctrine")
            .entry("i_think", icon("i_think"), "I Think, Therefore I Am There", PHILOSOPHER, EverlastingPhilosophy.THERE_COST, 0, EverlastingPhilosophy::iThink)
            .costBy((player, cost) -> EverlastingPhilosophy.lookedAt(player, player.level()) != null ? EverlastingPhilosophy.TRADE_COST : cost)
            .description("Idealism: put a body of thought where you look, up to 64 blocks away, for a minute. It is hunted like you, speaks with your voice, and your Words can start from it. Look at it and pick this again to trade places (2000). From Sequence 3 it dies in your place.")
            .notCopyable()
            .entry("only_a_thought", icon("only_a_thought"), "You Are Only a Thought", PHILOSOPHER, EverlastingPhilosophy.THOUGHT_COST, 0, EverlastingPhilosophy::onlyAThought)
            .description("Idealism turned round: an enemy who is Moved (50 Resonance) doubts for 10 seconds that it exists. It fades, hits 60% weaker and loses health, and near the end it was never there. Every ally beside it who believes in it halves that.")
            .entry("materialism", icon("materialism"), "Materialism", PHILOSOPHER, EverlastingPhilosophy.MATERIALISM_COST, 0, EverlastingPhilosophy::materialism)
            .description(EverlastingPhilosophy::materialismDescription)
            .notCopyable()
            .entry("zenos_paradox", icon("zenos_paradox"), "Zeno's Paradox", PHILOSOPHER, EverlastingPhilosophy.ZENO_COST, 0, EverlastingPhilosophy::zenosParadox)
            .description("For 10 seconds whatever comes at you must first cover half the way, then half of the rest: shots and enemies slow down and never arrive. Whoever you strike has arrived.")
            .notCopyable()
            .entry("stoicism", icon("stoicism"), "Stoicism", PHILOSOPHER, EverlastingPhilosophy.STOICISM_COST, 0, EverlastingPhilosophy::stoicism)
            .description("For 12 seconds you, or the friend you look at, feel no blow, fear or madness. Afterwards half of it comes due over 6 seconds, but never kills. 30 Ravings fall silent.")
            .entry("nihilism", icon("nihilism"), "Nihilism", PHILOSOPHER, EverlastingPhilosophy.NIHILISM_COST, 0, EverlastingPhilosophy::nihilism)
            .description("Nothing means anything any more to enemies who hear you: their blessings, wards and shields are gone, they forget what they hunted, and for 8 seconds nothing heals them. 15 Ravings.")
            .group("Godhood")
            .entry("mythical_form", icon("mythical_form"), "Mythical Form", PHILOSOPHER, EverlastingForms.FORM_COST, 0, EverlastingForms::mythicalForm)
            .description(EverlastingForms::description)
            .free(player -> EverlastingForms.isIn(player))
            .notCopyable();

    static final AbilityWheel THE_VOICE = wheel("everlasting_the_voice", "The Voice")
            .group("Messenger of God")
            .entry("sealed_letter", icon("sealed_letter"), "Sealed Letter", MESSENGER, EverlastingLetters.LETTER_COST, 0, EverlastingLetters::sealedLetter)
            .description("Fold into a letter from one of the Great Old Ones and fly after the enemy you look at, or anyone in this world who has listened to you (25 Resonance). Nothing stops a letter. What it does when it is opened depends on who sent it.")
            .notCopyable()
            .entry("the_true_name", icon("the_true_name"), "The True Name", MESSENGER, EverlastingVoice.NAME_COST, 0, EverlastingVoice::theTrueName)
            .description("Say a name to one enemy that nobody should hear. Whoever is below an Angel cannot bear it: creatures and mobs of Sequence 9 to 5 die, stronger ones lose more than half. Those close by hear an echo. 30 Ravings.")
            .notCopyable()
            .entry("listen_to_him", icon("listen_to_him"), "Listen to Him", MESSENGER, EverlastingVoice.LISTEN_COST, 0, EverlastingVoice::listenToHim)
            .description("For 45 seconds your abilities cost no spirituality. Each puts Ravings on you instead, and everything you do to a mind is 25% stronger.")
            .notCopyable()
            .group("Great Old One Attendant")
            .entry("take_a_body", icon("take_a_body"), "Take a Body", ATTENDANT, EverlastingBodies.BODY_COST, 0, EverlastingBodies::takeABody)
            .description("Slip into the creature you look at and steer it for a minute, or hold a player for 3 seconds. Look at a block to hide inside it. Pick this again on something else to move on, hold sneak to step out.")
            .free(player -> EverlastingBodies.isInside(player))
            .notCopyable()
            .entry("borrowed_thought", icon("borrowed_thought"), "Borrowed Thought", ATTENDANT, EverlastingLetters.THOUGHT_COST, 0, EverlastingLetters::borrowedThought)
            .description("Let one facet of another Great Old One think in you for 30 seconds. Choose from ten. Never the same one twice in a row.")
            .notCopyable()
            .group("Voice of the Heart")
            .entry("voice_of_the_heart", icon("voice_of_the_heart"), "Voice of the Heart", VOICE, EverlastingVoice.HEART_COST, 0, EverlastingVoice::voiceOfTheHeart)
            .description("For 20 seconds every enemy that can think, within 128 blocks and wherever your voice already sits, hears you in its heart: it is worn down and its powers fail. No wall, ward or silence keeps it out.")
            .notCopyable()
            .entry("think_of_me", icon("think_of_me"), "Think of Me", VOICE, EverlastingVoice.THINK_COST, 0, EverlastingVoice::thinkOfMe)
            .description("Choose anyone your voice sits in, in any dimension: step out of its heart, or speak from its mouth.")
            .notCopyable()
            .group("Everlasting")
            .entry("creed", icon("creed"), "Creed", EVERLASTING, EverlastingCreeds.CREED_COST, 0, EverlastingCreeds::creed)
            .description("Decide what everyone within 96 blocks believes for a minute: Peace, Each for Himself, Devotion, Asceticism, Despair or Martyrdom. One creed at a time.")
            .notCopyable()
            .entry("the_inextinguishable_ravings", icon("the_inextinguishable_ravings"), "The Inextinguishable Ravings", EVERLASTING, EverlastingRaving.RAVINGS_COST, 0, EverlastingRaving::theInextinguishableRavings)
            .description("The Formless Door stands open in the sky and speaks five sentences over 64 blocks. Each wears down every enemy and leaves a Secret in it. After the last, whoever is Enthralled and badly hurt ends.")
            .notCopyable();

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(INITIATION, COMMENTARY, ORATORY, SONG, SECRETS, PHILOSOPHY, THE_VOICE);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns()
                .onCast((player, sl, entry) -> EverlastingRavings.casts(player));
    }

    private static String icon(String name) {
        return EverlastingFx.WHEEL + name;
    }

    private static AbilityWheel initiation() {
        AbilityWheel wheel = wheel("everlasting_initiation", "Initiation").asList(true).group("The ladder")
                .entry("midoros_worship", icon("midoros_worship"), "Midoro's Worship", INITIATOR, EverlastingLadder.WORSHIP_COST, 0, EverlastingLadder::midorosWorship)
                .description(EverlastingLadder::description)
                .notCopyable()
                .group("Words");
        for (Heaven heaven : Heaven.all()) {
            wheel.entry("word_" + heaven.id, icon("word_" + heaven.id), heaven.word(), heaven.sequenceOr(INITIATOR), EverlastingWords.cost(heaven), 0, (player, sl) -> EverlastingWords.word(player, sl, heaven))
                    .description(EverlastingWords.description(heaven));
            behind(wheel, heaven);
        }
        return wheel;
    }

    private static AbilityWheel song() {
        AbilityWheel wheel = wheel("everlasting_song", "Song").asList(true);
        for (Heaven heaven : Heaven.all()) {
            wheel.entry("song_" + heaven.id, icon("song_" + heaven.id), heaven.melody(), heaven.sequenceOr(SINGER), EverlastingSongs.cost(heaven), 0, (player, sl) -> EverlastingSongs.sing(player, sl, heaven))
                    .description(EverlastingSongs.description(heaven))
                    .free(player -> EverlastingSongs.isSinging(player))
                    .notCopyable();
            behind(wheel, heaven);
        }
        return wheel;
    }

    private static AbilityWheel secrets() {
        AbilityWheel wheel = wheel("everlasting_secrets", "Secrets").asList(true).group("Living Secret");
        for (Heaven heaven : Heaven.all()) {
            wheel.entry("secret_" + heaven.id, icon("secret_" + heaven.id), heaven.secret(), heaven.sequenceOr(SECRET_TRANSMITTER), EverlastingSecrets.cost(heaven), 0, (player, sl) -> EverlastingSecrets.plant(player, sl, heaven))
                    .description(EverlastingSecrets.description(heaven));
            behind(wheel, heaven);
        }
        return wheel.group("Knowledge")
                .entry("share_knowledge", icon("share_knowledge"), "Share Knowledge", SECRET_TRANSMITTER, EverlastingSecrets.SHARE_COST, 0, EverlastingSecrets::shareKnowledge)
                .description("The friend you look at, or every friend within 8 blocks, has all your insights for 3 minutes, hits whoever carries your Secrets 10% harder, and sees everyone your voice sits in through walls.")
                .entry("dangerous_knowledge", icon("dangerous_knowledge"), "Dangerous Knowledge", SECRET_TRANSMITTER, 0, 0, EverlastingSecrets::dangerousKnowledge)
                .description("Read what should not be read: 25 Ravings, a fifth of your spirituality back, and the next Secret you plant is ripe at once.")
                .notCopyable()
                .entry("open_secret", icon("open_secret"), "Open Secret", SECRET_TRANSMITTER, EverlastingSecrets.OPEN_COST, 0, EverlastingSecrets::openSecret)
                .description("Say all of it aloud: every Secret of yours within 48 blocks wakes at once.")
                .notCopyable();
    }

    /** What lies behind a gate is closed to a player of this Pathway until they have opened it. */
    private static void behind(AbilityWheel wheel, Heaven heaven) {
        wheel.needs(player -> Gates.isOpen(player, heaven) ? "" : heaven == Heaven.FORMLESS ? "The Formless Door is closed to you." : "The " + heaven.name + " is closed to you.");
    }

    static {
        PARTS.forEach(EverlastingPart::setUp);
        AbilityGuide.addNotes(PATHWAY, EverlastingGuide::notes);
    }

    private Everlasting() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Initiation list. */
    public static void everlastingInitiation(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, INITIATOR)) INITIATION.press(player);
    }

    /** Key 2: the Commentary wheel. */
    public static void everlastingCommentary(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, COMMENTATOR)) COMMENTARY.press(player);
    }

    /** Key 3: the Oratory wheel. */
    public static void everlastingOratory(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, ORATOR)) ORATORY.press(player);
    }

    /** Key 4: the Song list. */
    public static void everlastingSong(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SINGER)) SONG.press(player);
    }

    /** Key 5: the Secrets list. */
    public static void everlastingSecrets(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SECRET_TRANSMITTER)) SECRETS.press(player);
    }

    /** Key 6: the Philosophy list. */
    public static void everlastingPhilosophy(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PHILOSOPHER)) PHILOSOPHY.press(player);
    }

    /** Key 7: The Voice, a list. */
    public static void everlastingTheVoice(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, MESSENGER)) THE_VOICE.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class EverlastingEvents {
        private EverlastingEvents() {}

        @SubscribeEvent
        public static void onEverlastingTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (!isEverlasting(player, INITIATOR)) return;
            for (EverlastingPart part : PARTS) part.tick(player, sl);
            if (player.tickCount % 20 == 0) for (EverlastingPart part : PARTS) part.second(player, sl);
        }

        @SubscribeEvent
        public static void onEverlastingServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            for (EverlastingPart part : PARTS) part.serverTick(time);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onEverlastingAttacked(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (EverlastingPart part : PARTS) if (part.attacked(event)) return true;
            return false;
        }

        @SubscribeEvent
        public static void onEverlastingHurt(LivingHurtEvent event) {
            if (!event.getEntity().level().isClientSide()) for (EverlastingPart part : PARTS) part.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onEverlastingDamage(LivingDamageEvent event) {
            if (!event.getEntity().level().isClientSide()) for (EverlastingPart part : PARTS) part.damaged(event);
        }

        @SubscribeEvent
        public static boolean onEverlastingHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (EverlastingPart part : PARTS) if (part.healed(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onEverlastingDying(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (EverlastingPart part : PARTS) if (part.dying(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onEverlastingDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) for (EverlastingPart part : PARTS) part.died(event);
        }

        @SubscribeEvent
        public static void onEverlastingLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onEverlastingRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onEverlastingLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) for (EverlastingPart part : PARTS) part.leaves(player);
        }

        @SubscribeEvent
        public static void onEverlastingServerStops(ServerStoppingEvent event) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) for (EverlastingPart part : PARTS) part.leaves(player);
            PARTS.forEach(EverlastingPart::stops);
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isEverlasting(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { EverlastingForms.take(player, sl); }

    /** The Sequence of a wielder of this Pathway's powers, 9 to 0 (9 for someone who only borrows them and has none). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < INITIATOR; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return INITIATOR;
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /** How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). */
    static float growth(LivingEntity caster, int sequence) {
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - sequenceOf(caster));
    }

    /** What every blow of this Pathway is multiplied by: growth, how deep the voice sits in the target, and the caster's own Ravings. */
    static float might(LivingEntity caster, LivingEntity target, int sequence) {
        return growth(caster, sequence) * (1f + SWAY * Resonance.of(caster, target) / Resonance.MAX) * raving(caster);
    }

    /** What the caster's Ravings add to anything done to a mind: 1 to 1.5, more while they Listen to Him. */
    static float raving(LivingEntity caster) {
        return (1f + RAVING * EverlastingRavings.of(caster) / EverlastingRavings.MOST) * EverlastingVoice.listening(caster);
    }

    /** The voice sinks a little deeper into this one (status/Resonance). */
    static float resound(LivingEntity caster, LivingEntity target, float amount) {
        return Resonance.add(caster, target, amount);
    }

    /** How long a hold lasts on this one: shorter on bosses and players, unless it is Enthralled. */
    static int hold(LivingEntity caster, LivingEntity target, int ticks) {
        return Resonance.atLeast(caster, target, Resonance.Stage.ENTHRALLED) || EverlastingRavings.irresistible(caster) ? ticks : Spells.holdLength(target, ticks);
    }

    /** Says why, and refuses: nothing is paid. */
    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        for (EverlastingPart part : PARTS) part.clearState(player);
    }
}
