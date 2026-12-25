package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 4 of the Second Law Pathway: Disease (Sequence 6, Disease Envoy). The player conducts the plague they made: it is
 * released, kept asleep, woken all at once, changed on the way, and called back. Every cast has a form for any caster:
 * breathe, putToSleep, breakOut, mutateAtRandom, makeZero, drawOut.
 */
final class SecondLawDisease implements SecondLawPart {

    static final int RELEASE_COST = 1200, SLEEP_COST = 800, OUTBREAK_COST = 1500, MUTATE_COST = 600, PATIENT_ZERO_COST = 1800, CALL_BACK_COST = 500;

    // Release: around the caster, or around the spot they aim at if it is this near. From Sequence 4 as wide as Decline
    static final int RELEASE_COLONIES = 3;
    static final double RELEASE_RANGE = 32;
    static final double RELEASE_RADIUS = 12, RELEASE_RADIUS_5 = 18;

    // Let It Sleep: an Outbreak ends it early
    static final int SLEEP_TICKS = 6000;

    static final double OUTBREAK_REACH = 48;

    static final int MUTATE_COLONIES = 2;

    // Patient Zero
    static final int ZERO_COLONIES = 3;
    static final double ZERO_RANGE = 32, ZERO_BURST = 8;
    static final int ZERO_TICKS = 1200;

    // Call It Back
    static final double CALL_BACK_RANGE = 24;
    static final int CALL_BACK_COLONIES = 2;
    private static final List<Holder<MobEffect>> DRAWN = List.of(MobEffects.POISON, MobEffects.WITHER);

    private static final String SLEEP_TIMER = "second_law_sleep";
    private static final int RGB = 0xB7C23A;

    /** Whose Strain sleeps in everyone who catches it, and until when. */
    private static final Map<UUID, Long> ASLEEP = new HashMap<>();

    @Override public void setUp() {
        Cases.addListener(new Cases.Listener() {
            @Override public void caught(Case c) {
                int left = sleepLeft(c.owner, c.level());
                if (left > 0) Cases.sleep(c, left);
            }

            @Override public void stage(Case c, Case.Stage now) {
                if (now != Case.Stage.INCUBATION) c.asleep = 0;     // what shows is awake (Sudden Onset): it must not stay in this stage
            }

            @Override public void victimDied(Case c, DamageSource source) {
                LivingEntity owner = c.owner();
                if (!c.isPatientZero() || owner == null) return;
                Vec3 at = c.victim.position();
                SecondLawFxHigher.release(c.level(), owner, at, ZERO_BURST);
                Cases.infectAround(owner, c.level(), at, ZERO_BURST, true);
            }
        });
    }

    // =========================
    // Release
    // =========================

    static AbilityWheel.Result release(ServerPlayer player, ServerLevel sl) {
        if (!Colonies.has(player, RELEASE_COLONIES)) return SecondLaw.refuse(player, Colonies.tooFew(RELEASE_COLONIES));
        Vec3 at = releaseSpot(player, sl);
        if (canCatch(player, sl, at).isEmpty()) return SecondLaw.refuse(player, "There is nobody here who can catch it.");
        Colonies.spend(player, RELEASE_COLONIES);
        breathe(player, sl, at);
        return AbilityWheel.Result.DONE;
    }

    static double releaseRadius(LivingEntity caster) {
        int sequence = SecondLaw.sequenceOf(caster);
        if (sequence <= SecondLaw.DOOMED_ONE) return SecondLawDecline.radius(caster);
        return sequence == SecondLaw.CHILD_OF_DECAY ? RELEASE_RADIUS_5 : RELEASE_RADIUS;
    }

    /** The enemy or the block they look at, or themselves when they look into the distance. */
    private static Vec3 releaseSpot(LivingEntity caster, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(caster, sl, RELEASE_RANGE);
        if (target != null) return target.position();
        Vec3 spot = Spells.aimPoint(caster, sl, RELEASE_RANGE);
        return spot.distanceTo(caster.getEyePosition()) < RELEASE_RANGE - 0.1 ? spot : caster.position();
    }

    /** Everyone there who can fall ill, those who fight first: one Strain cannot be in more than Cases.MOST at once. */
    private static List<LivingEntity> canCatch(LivingEntity caster, ServerLevel sl, Vec3 at) {
        List<LivingEntity> found = Spells.livingAround(caster, sl, at, releaseRadius(caster));
        found.removeIf(one -> !Cases.canCatch(one, caster));
        found.sort(Comparator.<LivingEntity, Boolean>comparing(one -> Cases.isHarmless(one, caster)).thenComparingDouble(one -> one.distanceToSqr(at)));
        return found;
    }

    /** A breath of pathogens rolls out from here. Returns how many caught it. */
    static int breathe(LivingEntity caster, ServerLevel sl, Vec3 at) {
        SecondLawFxHigher.release(sl, caster, at, releaseRadius(caster));
        int caught = 0;
        for (LivingEntity one : canCatch(caster, sl, at)) if (Cases.infect(one, caster, true)) caught++;
        return caught;
    }

    // =========================
    // Let It Sleep
    // =========================

    static AbilityWheel.Result letItSleep(ServerPlayer player, ServerLevel sl) {
        putToSleep(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Whoever has not broken out yet does not, and neither does anyone who catches it while this lasts. */
    static void putToSleep(LivingEntity caster, ServerLevel sl) {
        ASLEEP.put(caster.getUUID(), now(sl) + SLEEP_TICKS);
        List<LivingEntity> sick = new ArrayList<>();
        for (Case c : Cases.all(caster)) {
            if (c.stage() != Case.Stage.INCUBATION) continue;
            Cases.sleep(c, SLEEP_TICKS);
            if (c.victim.level() == sl) sick.add(c.victim);
        }
        SecondLawFxHigher.letItSleep(sl, caster, sick, SLEEP_TICKS);
        if (caster instanceof Player player) HudTimer.show(player, SLEEP_TIMER, "Asleep", SLEEP_TICKS, RGB);
    }

    /** The overworld's clock: the sick may be in any dimension. */
    private static long now(ServerLevel sl) {
        return sl.getServer().overworld().getGameTime();
    }

    private static int sleepLeft(UUID owner, ServerLevel sl) {
        Long until = ASLEEP.get(owner);
        return until == null ? 0 : (int) Math.max(0, until - now(sl));
    }

    /** From now on it runs its course again in whoever catches it. */
    private static void stopSleeping(LivingEntity caster) {
        if (ASLEEP.remove(caster.getUUID()) != null && caster instanceof Player player) HudTimer.hide(player, SLEEP_TIMER);
    }

    // =========================
    // Outbreak
    // =========================

    static AbilityWheel.Result outbreak(ServerPlayer player, ServerLevel sl) {
        if (Cases.near(player, sl, player.position(), OUTBREAK_REACH).isEmpty()) return SecondLaw.refuse(player, "Nobody within " + (int) OUTBREAK_REACH + " blocks carries your Strain.");
        breakOut(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** One gesture, and every case near is in Crisis. Those further off sleep on. Returns how many there were. */
    static int breakOut(LivingEntity caster, ServerLevel sl) {
        stopSleeping(caster);                                       // before the Crisis infects others, or those would sleep
        List<Case> near = Cases.near(caster, sl, caster.position(), OUTBREAK_REACH);
        SecondLawFxHigher.outbreak(sl, caster, victims(near));
        near.forEach(Cases::toCrisis);
        return near.size();
    }

    private static List<LivingEntity> victims(List<Case> cases) {
        return cases.stream().map(c -> c.victim).toList();
    }

    // =========================
    // Mutate
    // =========================

    static AbilityWheel.Result mutate(ServerPlayer player, ServerLevel sl) {
        if (!Colonies.has(player, MUTATE_COLONIES)) return SecondLaw.refuse(player, Colonies.tooFew(MUTATE_COLONIES));
        List<String> before = Strain.own(player).symptoms();
        SecondLawStrainMenu.openMutate(player, strain -> mutated(player, strain, before));
        return AbilityWheel.Result.FREE;                            // paid when the symptom is swapped
    }

    /** The window has saved the swap. It is paid for now, or taken back. */
    private static void mutated(ServerPlayer player, Strain strain, List<String> before) {
        boolean enough = Colonies.has(player, MUTATE_COLONIES);
        if (!enough) SecondLaw.refuse(player, Colonies.tooFew(MUTATE_COLONIES));
        if (!enough || !Spells.paySpirituality(player, MUTATE_COST)) {
            strain.setSymptoms(before);
            strain.save(player);
            return;
        }
        Colonies.spend(player, MUTATE_COLONIES);
        spreadMutation(player);
        Spells.tell(player, Component.literal(strain.name + " has changed. Nobody is immune to it any more."));
    }

    private static void spreadMutation(LivingEntity caster) {
        Cases.remake(caster);
        if (!(caster.level() instanceof ServerLevel sl)) return;
        List<Case> here = Cases.all(caster);
        here.removeIf(c -> c.victim.level() != sl);
        SecondLawFxHigher.mutate(sl, caster, victims(here));
    }

    /** For a caster without a window (a Beyonder mob): one symptom gives way to another it could have. False if there is none. */
    static boolean mutateAtRandom(LivingEntity caster) {
        Strain strain = Strain.own(caster);
        List<String> symptoms = new ArrayList<>(strain.symptoms()), others = new ArrayList<>();
        for (Trait trait : Trait.all(Trait.Kind.SYMPTOM)) if (trait.openTo(caster) && !symptoms.contains(trait.id)) others.add(trait.id);
        if (symptoms.isEmpty() || others.isEmpty() || !Colonies.spend(caster, MUTATE_COLONIES)) return false;
        symptoms.set(caster.getRandom().nextInt(symptoms.size()), others.get(caster.getRandom().nextInt(others.size())));
        strain.setSymptoms(symptoms);
        strain.save(caster);
        spreadMutation(caster);
        return true;
    }

    // =========================
    // Patient Zero
    // =========================

    static AbilityWheel.Result patientZero(ServerPlayer player, ServerLevel sl) {
        if (!Colonies.has(player, ZERO_COLONIES)) return SecondLaw.refuse(player, Colonies.tooFew(ZERO_COLONIES));
        LivingEntity target = Spells.aimEnemy(player, sl, ZERO_RANGE);
        if (target == null) return SecondLaw.refuse(player, "Look at the enemy who is to be Patient Zero.");
        Case its = Cases.of(target, player);
        if (its != null && its.isPatientZero()) return SecondLaw.refuse(player, "That one is Patient Zero already.");
        if (!makeZero(player, target, sl)) return SecondLaw.refuse(player, "That one cannot fall ill.");
        Colonies.spend(player, ZERO_COLONIES);
        return AbilityWheel.Result.DONE;
    }

    /** The worst case there is, whether it was ill or immune before. False: it cannot catch it at all. */
    static boolean makeZero(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (Cases.of(target, caster) == null) {
            Cases.forgetImmunity(caster, target);
            if (!Cases.infect(target, caster, true)) return false;
        }
        SecondLawFxHigher.patientZero(sl, caster, target, ZERO_TICKS);
        Cases.makePatientZero(Cases.of(target, caster), ZERO_TICKS);
        return true;
    }

    // =========================
    // Call It Back
    // =========================

    static AbilityWheel.Result callItBack(ServerPlayer player, ServerLevel sl) {
        LivingEntity friend = Spells.aimAlly(player, sl, CALL_BACK_RANGE);
        LivingEntity from = friend == null ? player : friend;
        if (drawOut(player, from, sl) > 0) return AbilityWheel.Result.DONE;
        return SecondLaw.refuse(player, friend == null ? "There is no sickness in you. Look at a friend who is ill." : "There is no sickness in them.");
    }

    /** Every disease, poison and wither leaves them and feeds the caster. Returns how many there were. A Patient Zero stays ill. */
    static int drawOut(LivingEntity caster, LivingEntity from, ServerLevel sl) {
        int things = 0;
        for (Case c : List.copyOf(Cases.of(from))) {
            if (c.isPatientZero()) continue;
            Cases.end(c, Cases.End.CURED);
            things++;
        }
        for (Holder<MobEffect> effect : DRAWN) if (from.removeEffect(effect)) things++;
        if (things == 0) return 0;
        SecondLawFxHigher.callItBack(sl, caster, from, things);
        Colonies.add(caster, CALL_BACK_COLONIES * things);
        return things;
    }

    // =========================
    // State
    // =========================

    @Override public void clearState(Player player) {
        stopSleeping(player);
    }

    @Override public void leaves(ServerPlayer player) {
        ASLEEP.remove(player.getUUID());
    }

    @Override public void stops() {
        ASLEEP.clear();
    }
}
