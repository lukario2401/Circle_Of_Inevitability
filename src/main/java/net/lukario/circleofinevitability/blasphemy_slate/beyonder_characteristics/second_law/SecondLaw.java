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
    static final List<SecondLawPart> PARTS = List.of(new SecondLawCore(), new SecondLawPassives(), new SecondLawPatient(), new SecondLawOffice(), new SecondLawCorruption());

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

    /** Every wheel, key 1 first. */
    static final List<AbilityWheel> WHEELS = List.of(PATIENT_WHEEL, OFFICE, CORRUPTION);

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

    /** After a relog or a death: nothing of the timed casts is left over. */
    static void clearState(Player player) {
        for (SecondLawPart part : PARTS) part.clearState(player);
    }
}
