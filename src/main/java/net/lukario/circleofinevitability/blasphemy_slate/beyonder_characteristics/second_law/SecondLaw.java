package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Second Law: the Patient Pathway of decay (Lord of the Mysteries), Sequence 9 to 0, named after its Sequence 0. It wins by
 * lasting: it raises one disease of its own (Strain, Cases), lives on what it costs others (Colonies), and whatever it
 * touches loses something it never gets back (status/Rot). Every key is a wheel: sneak + key chooses, the key alone fires
 * the last pick. No entry has a cooldown: spirituality and Colonies are the limits.
 *
 *   1 Patient       Open an Ulcer 9, Spit 9, Taint 9, Sickbed 9                                    SecondLawPatient
 *                   My Strain 9                                                                    SecondLawStrainMenu
 *   2 Office        Take Office 8, Pending Approval 8, Pass It Down 8, Loophole 8,                 SecondLawOffice
 *                   Read the Superior 8
 *   3 Corruption    Corrupt 7, Parasitic Counterpart 7, Live Off the Host 7, Collapse 7            SecondLawCorruption
 *   4 Disease       Release 6, Let It Sleep 6, Outbreak 6, Mutate 6, Patient Zero 6, Call It Back 6  SecondLawDisease
 *   5 Putrid Body   Rot Away 5, Dissolve 5                                                         SecondLawRotting
 *                   Divide 5, Reservoir 5, Burst 4                                                 SecondLawBodies
 *                   Mythical Form 4                                                                SecondLawForms
 *   6 Decay, Doom   Decline 4                                                                      SecondLawDecline
 *                   Certain Death 4, Sure Hit 4, Withering Palm 3, Grave Dirt 3                    SecondLawDoom
 *                   The Left Hand 3                                                                SecondLawHand
 *   7 Time and      The River's Pace 2, Cut the Moment 2                                           SecondLawTime
 *     the End       Old Age 1, The Years Fall 1, It Is Obsolete 1                                  SecondLawAges
 *     (a list)      The Arrow 0, Equilibrium 0, One Virus 0, Ragnarok 0                            SecondLawEnd
 *
 * The disease: Strain (what it is made of), Trait (one symptom or way to travel; the lists are Symptoms, RareSymptoms and
 * Carriers), Case (one creature ill with it), Cases (the course it runs), Samples (where the rare symptoms are found).
 * Reusable parts live outside: status/Rot, status/BodyKind, combat/Organisations, combat/FiledDamage.
 *
 * To add an ability: write its cast in the key's class (it returns AbilityWheel.Result), add an .entry(...) with a
 * .description(...) below, draw its icon in tools/model_gen/second_law. A new symptom, sample or way to travel is one
 * chain in its list. Events: SecondLawPart. Design: docs/pathways/second_law/SECOND_LAW.md.
 */
public final class SecondLaw {

    public static final String PATHWAY = "Second Law";

    // =========================
    // The Sequences
    // =========================
    static final int PATIENT = 9;
    static final int SECRETARY = 8;
    static final int VERMIN = 7;
    static final int DISEASE_ENVOY = 6;
    static final int CHILD_OF_DECAY = 5;
    static final int DOOMED_ONE = 4;
    static final int LEFT_HAND = 3;
    static final int TIME_GIANT = 2;
    static final int GOD_OF_DECAY = 1;
    static final int SECOND_LAW = 0;

    /** Every Sequence past the one an ability unlocks at makes its damage this much stronger. */
    static final float GROWTH_PER_SEQUENCE = 0.15f;

    /** What listens to the world, in this order. */
    static final List<SecondLawPart> PARTS = List.of(new SecondLawCore(), new SecondLawPassives(), new SecondLawPatient(), new SecondLawOffice(), new SecondLawCorruption(),
            new SecondLawDisease(), new SecondLawForms(), new SecondLawRotting(), new SecondLawBodies(),
            new SecondLawDecline(), new SecondLawDoom(), new SecondLawHand(),
            new SecondLawTime(), new SecondLawAges(), new SecondLawEnd());

    // =========================
    // The wheels
    // =========================

    static final AbilityWheel PATIENT_WHEEL = wheel("second_law_patient", "Patient")
            .entry("open_an_ulcer", SecondLawFx.WHEEL + "open_an_ulcer", "Open an Ulcer", PATIENT, SecondLawPatient.ULCER_COST, 0, SecondLawPatient::openAnUlcer)
            .description("Costs a heart. A sore on your body bursts: everything within 4 blocks catches your Strain, and for 6 seconds so does whoever comes within 2. Half a block wider each Sequence.")
            .entry("spit", SecondLawFx.WHEEL + "spit", "Spit", PATIENT, SecondLawPatient.SPIT_COST, 0, SecondLawPatient::spit)
            .description("Costs 1 Colony. A glob that flies 16 blocks, does 3 damage and infects. In the face it blinds for a second.")
            .entry("taint", SecondLawFx.WHEEL + "taint", "Taint", PATIENT, SecondLawPatient.TAINT_COST, 0, SecondLawPatient::taint)
            .description("Your next 5 hits infect and do 2 more damage. Look at a chest, at water or at food lying on the ground to taint that for 5 minutes instead.")
            .notCopyable()
            .entry("sickbed", SecondLawFx.WHEEL + "sickbed", "Sickbed", PATIENT, SecondLawPatient.SICKBED_COST, 0, SecondLawPatient::sickbed)
            .description("Lie down where you are for up to 5 seconds. You heal a heart and grow a Colony each second, and mobs you have not just hit lose interest in the dying. Moving ends it.")
            .free(SecondLawPatient::inBed)
            .notCopyable()
            .entry("my_strain", SecondLawFx.WHEEL + "my_strain", "My Strain", PATIENT, 0, 0, SecondLawStrainMenu::myStrain)
            .description("Open your Strain: name it, choose its symptoms and how it travels. You cannot change it in a fight.")
            .notCopyable();

    static final AbilityWheel OFFICE = wheel("second_law_office", "Office")
            .entry("take_office", SecondLawFx.WHEEL + "take_office", "Take Office", SECRETARY, SecondLawOffice.OFFICE_COST, 0, SecondLawOffice::takeOffice)
            .description(SecondLawOffice::officeDescription)
            .notCopyable()
            .entry("pending_approval", SecondLawFx.WHEEL + "pending_approval", "Pending Approval", SECRETARY, SecondLawOffice.PENDING_COST, 0, SecondLawOffice::pendingApproval)
            .description("For 8 seconds all damage the enemy you look at does to you and your staff is filed and arrives 3 seconds late. A filed blow is denied if whoever it hit has moved 6 blocks away by then, or if the attacker is dead, held or silenced.")
            .notCopyable()
            .entry("pass_it_down", SecondLawFx.WHEEL + "pass_it_down", "Pass It Down", SECRETARY, SecondLawOffice.PASS_COST, 0, SecondLawOffice::passItDown)
            .description("For 10 seconds half of every blow on you lands on the healthiest member of your staff instead. It never takes them below 1 heart.")
            .notCopyable()
            .entry("loophole", SecondLawFx.WHEEL + "loophole", "Loophole", SECRETARY, SecondLawOffice.LOOPHOLE_COST, 0, SecondLawOffice::loophole)
            .description("The next rule, hold, silence, contract or domain that would bind you in the next 20 seconds does not apply to you for 10 seconds.")
            .notCopyable()
            .entry("read_the_superior", SecondLawFx.WHEEL + "read_the_superior", "Read the Superior", SECRETARY, SecondLawOffice.READ_COST, 0, SecondLawOffice::readTheSuperior)
            .description("For 15 seconds you know the mind of the strongest creature within 48 blocks: whom it commands, whom it strikes next and what it is about to cast.")
            .notCopyable();

    static final AbilityWheel CORRUPTION = wheel("second_law_corruption", "Corruption")
            .entry("corrupt", SecondLawFx.WHEEL + "corrupt", "Corrupt", VERMIN, SecondLawCorruption.CORRUPT_COST, 0, SecondLawCorruption::corrupt)
            .description("The creature you look at gives up its principles for 15 seconds: it fights only for itself, ignores its master and grabs what it can. If it belongs to an organisation it is hollowed for good: it never harms you, counts as your staff and rots. A player's heals and buffs reach only themselves for 8 seconds.")
            .notCopyable()
            .entry("parasitic_counterpart", SecondLawFx.WHEEL + "parasitic_counterpart", "Counterpart", VERMIN, SecondLawCorruption.COUNTERPART_COST, 0, SecondLawCorruption::parasiticCounterpart)
            .description("Replace a creature, no boss and no stronger than you, with something that wears its face. Every 8 seconds it hollows another member of its organisation within 16 blocks. One at a time, 2 from Sequence 5, 3 from Sequence 3.")
            .notCopyable()
            .entry("live_off_the_host", SecondLawFx.WHEEL + "live_off_the_host", "Live Off the Host", VERMIN, SecondLawCorruption.HOST_COST, 0, SecondLawCorruption::liveOffTheHost)
            .description("Every 2 seconds each hollow member within 48 blocks, ten at most, feeds you a quarter of a heart and 0.5% of your spirituality and gains 1 Rot. It takes 20 spirituality a second. Pick it again to stop.")
            .free(SecondLawCorruption::isFeeding)
            .notCopyable()
            .entry("collapse", SecondLawFx.WHEEL + "collapse", "Collapse", VERMIN, SecondLawCorruption.COLLAPSE_COST, 0, SecondLawCorruption::collapse)
            .description("Push over an organisation that is at least half hollow. Its hollow members drop dead (bosses and Beyonders lose 30% of their health and gain 25 Rot), the honest ones panic and turn on each other for 10 seconds, and every death feeds you 2 Colonies and 3% of your spirituality.")
            .notCopyable();

    static final AbilityWheel DISEASE = wheel("second_law_disease", "Disease")
            .entry("release", SecondLawFx.WHEEL + "release", "Release", DISEASE_ENVOY, SecondLawDisease.RELEASE_COST, 0, SecondLawDisease::release)
            .description("Costs 3 Colonies. A breath of pathogens infects everything within 12 blocks of you, or of the spot you aim at. 18 blocks at Sequence 5, as wide as Decline from Sequence 4.")
            .entry("let_it_sleep", SecondLawFx.WHEEL + "let_it_sleep", "Let It Sleep", DISEASE_ENVOY, SecondLawDisease.SLEEP_COST, 0, SecondLawDisease::letItSleep)
            .description("For up to 5 minutes every case stays in Incubation. It spreads, nobody notices, nothing shows.")
            .notCopyable()
            .entry("outbreak", SecondLawFx.WHEEL + "outbreak", "Outbreak", DISEASE_ENVOY, SecondLawDisease.OUTBREAK_COST, 0, SecondLawDisease::outbreak)
            .description("Every case within 48 blocks jumps straight to Crisis, awake or asleep.")
            .notCopyable()
            .entry("mutate", SecondLawFx.WHEEL + "mutate", "Mutate", DISEASE_ENVOY, SecondLawDisease.MUTATE_COST, 0, SecondLawDisease::mutate)
            .description("Costs 2 Colonies. Swap one symptom in the middle of a fight. All current victims get the new one, and nobody is immune any more.")
            .notCopyable()
            .entry("patient_zero", SecondLawFx.WHEEL + "patient_zero", "Patient Zero", DISEASE_ENVOY, SecondLawDisease.PATIENT_ZERO_COST, 0, SecondLawDisease::patientZero)
            .description("Costs 3 Colonies. The enemy you look at stays in Crisis for 60 seconds and only purification can cure it. When it dies, it bursts and infects 8 blocks.")
            .notCopyable()
            .entry("call_it_back", SecondLawFx.WHEEL + "call_it_back", "Call It Back", DISEASE_ENVOY, SecondLawDisease.CALL_BACK_COST, 0, SecondLawDisease::callItBack)
            .description("Draw every disease, poison and wither out of the friend you look at, or out of yourself. Each one becomes 2 Colonies.")
            .notCopyable();

    static final AbilityWheel PUTRID_BODY = wheel("second_law_putrid_body", "Putrid Body")
            .entry("rot_away", SecondLawFx.WHEEL + "rot_away", "Rot Away", CHILD_OF_DECAY, SecondLawRotting.ROT_AWAY_COST, 0, SecondLawRotting::rotAway)
            .description("The enemy you look at, within 24 blocks, rots alive for 10 seconds: 4 damage a second, 1 more each second, and 20 Rot. Halfway through it drops what it holds. If it dies, the body bursts and infects 5 blocks.")
            .entry("dissolve", SecondLawFx.WHEEL + "dissolve", "Dissolve", CHILD_OF_DECAY, SecondLawRotting.DISSOLVE_COST, 0, SecondLawRotting::dissolve)
            .description("For 6 seconds you are a drifting cloud: you fly, slip through any gap, leave every hold behind and infect whom you pass through. Blows do nothing, fire does double. Pick it again to gather early.")
            .free(player -> SecondLawRotting.isDissolved(player))
            .notCopyable()
            .entry("divide", SecondLawFx.WHEEL + "divide", "Divide", CHILD_OF_DECAY, SecondLawBodies.DIVIDE_COST, 0, SecondLawBodies::divide)
            .description("Costs 10 Colonies. Tear off a limb that grows into a second you: at Sequence 5 a weak copy for a minute, from 4 a whole Avatar, more at every Sequence. Look at an Avatar and pick this again to trade places with it.")
            .notCopyable()
            .entry("reservoir", SecondLawFx.WHEEL + "reservoir", "Reservoir", CHILD_OF_DECAY, SecondLawBodies.RESERVOIR_COST, 0, SecondLawBodies::reservoir)
            .description("Costs 5 Colonies. Hide a part of yourself in the sick creature you look at. If you are killed you grow out of it at half health and it dies. A boss or player loses 20% of its health instead.")
            .notCopyable()
            .entry("burst", SecondLawFx.WHEEL + "burst", "Burst", DOOMED_ONE, SecondLawBodies.BURST_COST, 0, SecondLawBodies::burst)
            .description("Costs 15 Colonies. Come apart as lances of light and gather again up to 24 blocks away or at an Avatar. Choose the light: Certain Death strikes everything within 8 blocks, friends included. Sure Hit finds up to 12 enemies within 24 blocks.")
            .notCopyable()
            .entry("mythical_form", SecondLawFx.WHEEL + "mythical_form", "Mythical Form", DOOMED_ONE, SecondLawForms.FORM_COST, 0, SecondLawForms::mythicalForm)
            .description("Take the shape of what you are becoming. 4: a swollen body, blows do half and every one bursts a sore. 3: with the Left Hand grown. 2: a Time Giant, everything slows near you. 1: a God of Decay, whoever strikes you ages. 0: any of them. Pick it again to end it.")
            .free(player -> SecondLawForms.shapeOf(player) != null)
            .notCopyable();

    static final AbilityWheel DOOM = wheel("second_law_doom", "Decay and Doom")
            .entry("decline", SecondLawFx.WHEEL + "decline", "Decline", DOOMED_ONE, SecondLawDecline.DECLINE_COST, 0, SecondLawDecline::decline)
            .description("A field around you, 500 spirituality a second, in which everything declines: enemies gain Rot, their shields, walls and summons wear away, shots lose force, and the blocks themselves age for 5 minutes. Pick it again to close it.")
            .free(player -> SecondLawDecline.isOpen(player))
            .notCopyable()
            .entry("certain_death", SecondLawFx.WHEEL + "certain_death", "Certain Death", DOOMED_ONE, SecondLawDoom.CERTAIN_DEATH_COST, 0, SecondLawDoom::certainDeath)
            .description("A greenish-black beam, 64 blocks, straight ahead. It gathers for a second and can be dodged. Creatures and Sequences 9 to 5 die. Sequence 4 and stronger lose 40% of their health and are Dying for 30 seconds. Bosses lose 8%.")
            .notCopyable()
            .entry("sure_hit", SecondLawFx.WHEEL + "sure_hit", "Sure Hit", DOOMED_ONE, SecondLawDoom.SURE_HIT_COST, 0, SecondLawDoom::sureHit)
            .description("A dark yellow beam, 48 blocks, no warning. It turns corners and cannot miss: 30 damage and your Strain. For 10 seconds three blows of yours reach 16 blocks and cannot miss either.")
            .notCopyable()
            .entry("the_left_hand", SecondLawFx.WHEEL + "the_left_hand", "The Left Hand", LEFT_HAND, SecondLawHand.HAND_COST, 0, SecondLawHand::theLeftHand)
            .description("Raise your left hand for up to 6 seconds. Every enemy within 48 blocks who has you in view sees nothing but the hand: it cannot move, look away or act, and gains 20 Rot a second. Turning their back before it opens saves them. You can do nothing else.")
            .costBy(SecondLawHand::priceNow)
            .free(player -> SecondLawHand.isRaised(player))
            .notCopyable()
            .entry("withering_palm", SecondLawFx.WHEEL + "withering_palm", "Withering Palm", LEFT_HAND, SecondLawDoom.PALM_COST, 0, SecondLawDoom::witheringPalm)
            .description("Hold the palm before you for 3 seconds. Arrows, blows and abilities from the front wither to nothing, and whoever touches it gains 10 Rot.")
            .notCopyable()
            .entry("grave_dirt", SecondLawFx.WHEEL + "grave_dirt", "Grave Dirt", LEFT_HAND, SecondLawDoom.DIRT_COST, 0, SecondLawDoom::graveDirt)
            .description("Rip up a fistful of ground and throw it with the force of rifle bullets: 12 pieces, 40 blocks, 8 damage and 2 Rot each.")
            .notCopyable();

    static final AbilityWheel TIME_AND_THE_END = wheel("second_law_time_and_the_end", "Time and the End")
            .group("Time")
            .entry("the_rivers_pace", SecondLawFx.WHEEL + "the_rivers_pace", "The River's Pace", TIME_GIANT, SecondLawTime.PACE_COST, 0, SecondLawTime::theRiversPace)
            .description("Choose the pace of time within 24 blocks for 15 seconds. Faster: sickness, Rot, burning, shields, buffs and summons run three times as fast. Slower: enemies and shots move at a third of their speed. Broken: each enemy jumps between a third and double.")
            .notCopyable()
            .entry("cut_the_moment", SecondLawFx.WHEEL + "cut_the_moment", "Cut the Moment", TIME_GIANT, SecondLawTime.CUT_COST, 0, SecondLawTime::cutTheMoment)
            .description("Take away a beginning, a process or an outcome. Your next 3 abilities need no wind-up, or all that is under way on one creature lands at once, or the next 3 things one enemy does lead to nothing.")
            .notCopyable()
            .group("Senescence")
            .entry("old_age", SecondLawFx.WHEEL + "old_age", "Old Age", GOD_OF_DECAY, SecondLawAges.OLD_AGE_COST, 0, SecondLawAges::oldAge)
            .description("One enemy within 32 blocks grows old in 20 seconds: each second it loses 3% of its health, speed and damage and gains 4 Rot. At 100 Rot it dies of old age, and nothing that saves a life helps.")
            .notCopyable()
            .entry("the_years_fall", SecondLawFx.WHEEL + "the_years_fall", "The Years Fall", GOD_OF_DECAY, SecondLawAges.YEARS_COST, 0, SecondLawAges::theYearsFall)
            .description("For 20 seconds a year passes every second within 48 blocks: enemies gain 3 Rot a second, young ones grow up, crops ripen and rot, iron rusts, the undead crumble. What dies here is dust.")
            .notCopyable()
            .entry("it_is_obsolete", SecondLawFx.WHEEL + "it_is_obsolete", "It Is Obsolete", GOD_OF_DECAY, SecondLawAges.OBSOLETE_COST, 0, SecondLawAges::itIsObsolete)
            .description("Pick one thing in sight that is too old to work any more: a field, a summon, a conjured weapon, a sealed artifact, the last ability an enemy used, or a buff.")
            .notCopyable()
            .group("Second Law")
            .entry("the_arrow", SecondLawFx.WHEEL + "the_arrow", "The Arrow", SECOND_LAW, SecondLawEnd.ARROW_COST, 0, SecondLawEnd::theArrow)
            .description("For 40 seconds, within 64 blocks, nothing can be undone: nobody heals, is cleansed, rewinds, renews a shield or comes back from death, you and your friends included. All Rot rises by 1 a second.")
            .notCopyable()
            .entry("equilibrium", SecondLawFx.WHEEL + "equilibrium", "Equilibrium", SECOND_LAW, SecondLawEnd.EQUILIBRIUM_COST, 0, SecondLawEnd::equilibrium)
            .description("Over 5 seconds the health of everyone within 48 blocks, as a share of their maximum, flows from the full to the empty until it is equal. You count too.")
            .notCopyable()
            .entry("one_virus", SecondLawFx.WHEEL + "one_virus", "One Virus", SECOND_LAW, SecondLawEnd.ONE_VIRUS_COST, 0, SecondLawEnd::oneVirus)
            .description("Pick any creature that carries your Strain, in any dimension. You step out of it.")
            .notCopyable()
            .entry("ragnarok", SecondLawFx.WHEEL + "ragnarok", "Ragnar\u00f6k", SECOND_LAW, SecondLawEnd.RAGNAROK_COST, 0, SecondLawEnd::ragnarok)
            .description("The Twilight of the Gods, 96 blocks wide. For a minute every enemy inside gains Rot faster and faster, and you cannot leave. At the last horn all at 75 Rot or more end and the rest lose as much of their health as they have Rot. Then your Avatars, Reservoirs and Colonies die too.")
            .notCopyable();

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(PATIENT_WHEEL, OFFICE, CORRUPTION, DISEASE, PUTRID_BODY, DOOM, TIME_AND_THE_END);

    private static AbilityWheel wheel(String id, String title) {
        return AbilityWheel.create(id, title).pathway(PATHWAY).radius(72).selectThenFire().noCooldowns();
    }

    static {
        PARTS.forEach(SecondLawPart::setUp);
    }

    private SecondLaw() {}

    // =========================
    // The keys
    // =========================

    /** Key 1: the Patient wheel. */
    public static void secondLawPatient(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, PATIENT)) PATIENT_WHEEL.press(player);
    }

    /** Key 2: the Office wheel. */
    public static void secondLawOffice(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, SECRETARY)) OFFICE.press(player);
    }

    /** Key 3: the Corruption wheel. */
    public static void secondLawCorruption(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, VERMIN)) CORRUPTION.press(player);
    }

    /** Key 4: the Disease wheel. */
    public static void secondLawDisease(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DISEASE_ENVOY)) DISEASE.press(player);
    }

    /** Key 5: the Putrid Body wheel. */
    public static void secondLawPutridBody(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, CHILD_OF_DECAY)) PUTRID_BODY.press(player);
    }

    /** Key 6: the Decay and Doom wheel. */
    public static void secondLawDoom(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, DOOMED_ONE)) DOOM.press(player);
    }

    /** Key 7: the Time and the End list. */
    public static void secondLawTimeAndTheEnd(Player player, Level level, ServerLevel sl, boolean bypassClassCheck) {
        if (ready(player, bypassClassCheck, TIME_GIANT)) TIME_AND_THE_END.press(player);
    }

    // =========================
    // Events
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class SecondLawEvents {
        private SecondLawEvents() {}

        @SubscribeEvent
        public static void onSecondLawTick(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
            if (!isSecondLaw(player, PATIENT)) {
                if (player.tickCount % 20 == 0) Colonies.hide(player);
                return;
            }
            for (SecondLawPart part : PARTS) part.tick(player, sl);
            if (player.tickCount % 20 == 0) for (SecondLawPart part : PARTS) part.second(player, sl);
        }

        @SubscribeEvent
        public static void onSecondLawServerTick(TickEvent.ServerTickEvent.Post event) {
            long time = event.server().overworld().getGameTime();
            for (SecondLawPart part : PARTS) part.serverTick(time);
        }

        @SubscribeEvent(priority = Priority.HIGH)
        public static boolean onSecondLawAttacked(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (SecondLawPart part : PARTS) if (part.attacked(event)) return true;
            return false;
        }

        @SubscribeEvent
        public static void onSecondLawHurt(LivingHurtEvent event) {
            if (!event.getEntity().level().isClientSide()) for (SecondLawPart part : PARTS) part.hurt(event);
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSecondLawDamage(LivingDamageEvent event) {
            if (!event.getEntity().level().isClientSide()) for (SecondLawPart part : PARTS) part.damaged(event);
        }

        @SubscribeEvent
        public static boolean onSecondLawHeal(LivingHealEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (SecondLawPart part : PARTS) if (part.healed(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOW)
        public static boolean onSecondLawDying(LivingDeathEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            for (SecondLawPart part : PARTS) if (part.dying(event)) return true;
            return false;
        }

        @SubscribeEvent(priority = Priority.LOWEST)
        public static void onSecondLawDied(LivingDeathEvent event) {
            if (!event.getEntity().level().isClientSide()) for (SecondLawPart part : PARTS) part.died(event);
        }

        @SubscribeEvent
        public static void onSecondLawLogin(PlayerEvent.PlayerLoggedInEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onSecondLawRespawn(PlayerEvent.PlayerRespawnEvent event) {
            clearState(event.getEntity());
        }

        @SubscribeEvent
        public static void onSecondLawLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) for (SecondLawPart part : PARTS) part.leaves(player);
        }

        @SubscribeEvent
        public static void onSecondLawServerStops(ServerStoppingEvent event) {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) for (SecondLawPart part : PARTS) part.leaves(player);
            PARTS.forEach(SecondLawPart::stops);
        }
    }

    // =========================
    // Shared helpers
    // =========================

    /** This Pathway, at this Sequence or stronger: a player, or a Beyonder mob by its own Sequence. */
    public static boolean isSecondLaw(LivingEntity entity, int sequence) {
        String pathway = entity instanceof Player player ? SoulCore.getPathway(player) : Beyonders.pathwayOf(entity);
        return PATHWAY.equals(pathway) && Beyonder.hasSequence(entity, sequence);
    }

    /** For somebody who is not of this Pathway (status/LentForm). */
    public static void lendsForm(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel sl) { SecondLawForms.start(player, sl, SecondLawForms.ownShape(player)); }

    /** The Sequence of a wielder of this Pathway's powers, 9 to 0 (9 for someone who only borrows them and has none). */
    static int sequenceOf(LivingEntity entity) {
        for (int sequence = 0; sequence < PATIENT; sequence++) if (Beyonder.hasSequence(entity, sequence)) return sequence;
        return PATIENT;
    }

    /** Has this Pathway (or the check is skipped) and has reached the Sequence the key needs. */
    static boolean ready(Player player, boolean bypassClassCheck, int sequence) {
        if (!bypassClassCheck && !SoulCore.getPathway(player).equals(PATHWAY)) return false;
        return Beyonder.hasSequence(player, sequence);
    }

    /**
     * How much stronger an ability unlocked at 'sequence' is for this caster (1 at that Sequence). A Left Hand of Decay has
     * put all its growth into the hand: exactly at Sequence 3 everything older keeps its Sequence 4 strength.
     */
    static float growth(LivingEntity caster, int sequence) {
        int now = sequenceOf(caster);
        if (now == LEFT_HAND && sequence > LEFT_HAND) now = DOOMED_ONE;
        return 1f + GROWTH_PER_SEQUENCE * Math.max(0, sequence - now);
    }

    /** Says why, and refuses: nothing is paid. */
    static AbilityWheel.Result refuse(ServerPlayer player, String why) {
        Spells.tell(player, Component.literal(why));
        return AbilityWheel.Result.REFUSED;
    }

    /**
     * What stepping out of a carrier does, for a save outside this Pathway (The Last Hourglass's One Virus): this player
     * stands up at 'at', in the carrier's level (null: where they are), no hold keeps them back, and the carrier dies of it
     * (a boss or player loses 20% of its health, and a boss never dies of it). Costs nothing and shows nothing. False, and nothing happened, if they
     * can't get there or it is dead already.
     */
    public static boolean standUpOutOf(ServerPlayer one, LivingEntity carrier, @Nullable Vec3 at) {
        return SecondLawBodies.standUpOutOf(one, carrier, at);
    }

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        for (SecondLawPart part : PARTS) part.clearState(player);
    }
}
