package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** The Strain of the Second Law Pathway: its course, its symptoms and the samples. Run: ./gradlew runGameTestServer -PsecondLawTests */
public final class SecondLawStrainGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    /** The Rot of one whole course: 16 seconds at half a point, 10 at one. */
    private static final float TOLL = 18;
    private static final int COURSE = Cases.SYMPTOMS + Cases.CRISIS;

    static {
        FUNCTIONS.register("second_law_strain_grows", () -> SecondLawStrainGameTests::grows);
        FUNCTIONS.register("second_law_strain_spares", () -> SecondLawStrainGameTests::spares);
        FUNCTIONS.register("second_law_strain_holds", () -> SecondLawStrainGameTests::holds);
        FUNCTIONS.register("second_law_strain_unlock", () -> SecondLawStrainGameTests::unlock);
        FUNCTIONS.register("second_law_strain_regrows", () -> SecondLawStrainGameTests::regrows);
        FUNCTIONS.register("second_law_course", () -> SecondLawStrainGameTests::course);
        FUNCTIONS.register("second_law_immunity", () -> SecondLawStrainGameTests::immunity);
        FUNCTIONS.register("second_law_cures", () -> SecondLawStrainGameTests::cures);
        FUNCTIONS.register("second_law_undead_carry", () -> SecondLawStrainGameTests::undeadCarry);
        FUNCTIONS.register("second_law_friends_spared", () -> SecondLawStrainGameTests::friendsSpared);
        FUNCTIONS.register("second_law_symptoms", () -> SecondLawStrainGameTests::symptoms);
        FUNCTIONS.register("second_law_tumours_burst", () -> SecondLawStrainGameTests::tumoursBurst);
        FUNCTIONS.register("second_law_short_course", () -> SecondLawStrainGameTests::shortCourse);
        FUNCTIONS.register("second_law_relapse", () -> SecondLawStrainGameTests::relapse);
        FUNCTIONS.register("second_law_vermin", () -> SecondLawStrainGameTests::vermin);
        FUNCTIONS.register("second_law_samples", () -> SecondLawStrainGameTests::samples);
    }

    private SecondLawStrainGameTests() {}

    public static void register(net.minecraftforge.eventbus.api.bus.BusGroup bus) {
        FUNCTIONS.register(bus);
    }

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("strain-").at(1.5, 1, z).leaveOnCleanup().spawn();
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.RELEASED);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    /** Its owner, with exactly these symptoms (samples among them count as found). */
    private static ServerPlayer owner(GameTestHelper h, int sequence, String... symptoms) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, sequence, 0.5);
        Strain strain = Strain.of(p);
        for (String id : symptoms) if (Trait.byId(id).kind == Trait.Kind.SAMPLE) strain.addSample(id);
        strain.setSymptoms(List.of(symptoms));
        strain.save(p);
        h.assertTrue(Strain.of(p).symptoms().equals(List.of(symptoms)), "It carries them: " + Strain.of(p).symptoms());
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, 100, 100);
        return mob;
    }

    private static Case infect(GameTestHelper h, Mob victim, ServerPlayer owner) {
        h.assertTrue(Cases.infect(victim, owner, true), "It catches it");
        return Cases.of(victim, owner);
    }

    private static boolean about(double is, double should, double off) {
        return Math.abs(is - should) <= off;
    }

    // =========================
    // The disease
    // =========================

    private static void course(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "fever");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Case c = infect(h, cow, p);
        h.assertTrue(c.stage() == Case.Stage.INCUBATION && Colonies.of(p) == 1, "Caught, and a Colony grown");
        Cases.pass(c, Cases.INCUBATION - 1);
        h.assertTrue(c.stage() == Case.Stage.INCUBATION && cow.getHealth() == 100 && Rot.of(cow) == 0, "It notices nothing");
        Cases.pass(c, 1);
        h.assertTrue(c.stage() == Case.Stage.SYMPTOMS && c.power() == 1, "Then it shows");
        Cases.pass(c, Cases.SYMPTOMS);
        h.assertTrue(c.stage() == Case.Stage.CRISIS && c.power() == 2, "Then the crisis");
        h.assertTrue(about(cow.getHealth(), 84, 1.1) && about(Rot.of(cow), 8, 0.6), "16 seconds of fever: " + cow.getHealth() + ", Rot " + Rot.of(cow));
        Cases.pass(c, Cases.CRISIS);
        h.assertTrue(!Cases.isIll(cow), "Then it is over");
        h.assertTrue(about(cow.getHealth(), 64, 2.1) && about(Rot.of(cow), TOLL, 1.1), "Twice the fever: " + cow.getHealth() + ", and the Rot stays: " + Rot.of(cow));
        h.succeed();
    }

    private static void immunity(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "cough");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Cases.pass(infect(h, cow, p), Cases.INCUBATION + COURSE);
        h.assertTrue(!Cases.isIll(cow) && !Cases.canCatch(cow, p), "Who had it is immune");
        Strain strain = Strain.of(p);
        strain.setSymptoms(List.of("sores"));
        strain.save(p);
        Case c = infect(h, cow, p);
        h.assertTrue(c.has("sores"), "Not to the changed Strain");
        Cases.toCrisis(c);
        strain.setSymptoms(List.of("fever"));
        strain.save(p);
        Cases.remake(p);
        h.assertTrue(c.has("fever") && !c.has("sores") && c.stage() == Case.Stage.CRISIS, "A mutation reaches those who are ill");
        h.succeed();
    }

    private static void cures(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "fever");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5), burning = mob(h, EntityTypes.COW, 0.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.pass(c, Cases.INCUBATION + 100);
        float rot = Rot.of(cow);
        Spells.cleanse(cow);
        h.assertTrue(!Cases.isIll(cow) && rot > 0 && Rot.of(cow) == rot, "A cleanse ends the disease, not the Rot");

        Case fire = infect(h, burning, p);
        burning.setRemainingFireTicks(1000);
        Cases.pass(fire, Cases.BURNS_OUT - 1);
        h.assertTrue(Cases.isIll(burning), "Not at once");
        Cases.pass(fire, 1);
        h.assertTrue(!Cases.isIll(burning), "3 seconds of fire burn it out");
        burning.clearFire();
        h.succeed();
    }

    private static void undeadCarry(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "fever");
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), other = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 1.5, 1.5);
        h.assertTrue(!Cases.infect(golem, p, false) && Cases.infect(golem, p, true) && Cases.of(golem, p).silent, "A golem is harmless, but can carry it");
        Cases.end(Cases.of(golem, p), Cases.End.RELEASED);
        golem.discard();
        Case c = infect(h, husk, p);
        Cases.pass(c, Cases.INCUBATION + Cases.SYMPTOMS);
        h.assertTrue(c.silent && c.stage() == Case.Stage.CRISIS && husk.getHealth() == 100, "The dead show nothing");
        h.assertTrue(about(Rot.of(husk), 16, 1.1), "They rot twice as fast: " + Rot.of(husk));
        h.assertTrue(Cases.of(other, p) != null, "They pass it on");

        SoulCore.setSequence(p, Cases.TAKES_ALL);
        Mob iron = mob(h, EntityTypes.IRON_GOLEM, 1.5, 1.5);
        Cases.end(c, Cases.End.RELEASED);
        for (Mob one : List.of(husk, iron)) {
            float before = one.getHealth();
            Case its = infect(h, one, p);
            Cases.pass(its, Cases.INCUBATION + 100);
            h.assertTrue(!its.silent && one.getHealth() < before, "A half god's plague takes the dead and the made too: " + one.getHealth());
        }
        iron.discard();
        h.succeed();
    }

    private static void friendsSpared(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "fever");
        Mob servant = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertTrue(Marionette.summon(servant, p, 600), "It serves them");
        h.assertTrue(!Cases.infect(servant, p, true) && !Cases.infect(p, p, true), "Neither they nor their servants catch it");
        Mob cow = mob(h, EntityTypes.COW, 0.5, 2.5);
        h.assertTrue(!Cases.infect(cow, p, false) && Cases.infect(cow, p, true), "By itself it leaves the harmless alone");
        servant.discard();
        h.succeed();
    }

    // =========================
    // Symptoms
    // =========================

    private static void symptoms(GameTestHelper h) {
        ServerPlayer p = owner(h, 1, "necrosis", "senescence", "deafness", "failing_mind");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.pass(c, Cases.INCUBATION);
        h.assertTrue(Deafened.isDeaf(cow), "It is deaf");
        cow.setHealth(50);
        cow.heal(10);
        h.assertTrue(about(cow.getHealth(), 50, 0.1), "Half of what heals it harms it: " + cow.getHealth());
        Cases.pass(c, COURSE);
        h.assertTrue(!Cases.isIll(cow) && !Deafened.isDeaf(cow), "It hears again");
        h.assertTrue(about(cow.getMaxHealth(), 100 - 36 * Strain.strength(1), 2.8), "What it aged does not come back: " + cow.getMaxHealth());

        ServerPlayer enemy = player(h, "none", 9, 2.5);
        KeySeal.pressed(enemy, 3);
        h.assertTrue(Cases.infect(enemy, p, true), "A player catches it too");
        Cases.pass(Cases.of(enemy, p), Cases.INCUBATION);
        h.assertTrue(KeySeal.isSealed(enemy, 3) && !KeySeal.isSealed(enemy, 1) && Deafened.isDeaf(enemy), "They forget the power they used last");
        Cases.cure(enemy);
        h.assertTrue(!Deafened.isDeaf(enemy), "And hear again");
        h.succeed();
    }

    private static void tumoursBurst(GameTestHelper h) {
        ServerPlayer p = owner(h, 5, "tumours");
        Strain strain = Strain.of(p);
        strain.sparesHarmless = false;
        strain.save(p);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5), other = mob(h, EntityTypes.COW, 0.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.pass(c, Cases.INCUBATION + COURSE);
        h.assertTrue(about(cow.getHealth(), 100 - 36 * Strain.strength(5), 2.5) && !Cases.isIll(cow), "It was eaten from: " + cow.getHealth());
        float before = other.getHealth();
        h.runAfterDelay(3, () -> {
            h.assertTrue(before - other.getHealth() > 30, "The growth bursts for what it ate: " + (before - other.getHealth()));
            h.succeed();
        });
    }

    private static void shortCourse(GameTestHelper h) {
        ServerPlayer p = owner(h, 2, "fever", "short_course");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.pass(c, Cases.INCUBATION);
        Cases.pass(c, COURSE / 3 - 5);
        h.assertTrue(Cases.isIll(cow), "Not over yet");
        Cases.pass(c, 10);
        h.assertTrue(!Cases.isIll(cow), "Over in a third of the time");
        h.assertTrue(about(Rot.of(cow), TOLL * Strain.strength(2), 3.7) && about(cow.getHealth(), 100 - 36 * Strain.strength(2), 7.2), "The same toll: Rot " + Rot.of(cow) + ", health " + cow.getHealth());
        h.succeed();
    }

    private static void relapse(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "relapse");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        infect(h, cow, p);
        Cases.cure(cow);
        h.assertTrue(!Cases.isIll(cow) && !Cases.canCatch(cow, p), "Cured, and immune");
        RareSymptoms.fallIllAgain(cow, p, 1);
        h.assertTrue(Cases.isIll(cow), "It comes back");
        h.assertTrue(Cases.of(cow, p).number("relapsed") == 1 && Cases.of(cow, p).stage() == Case.Stage.CRISIS, "It counts how often, and is in Crisis at once");
        h.succeed();
    }

    private static void vermin(GameTestHelper h) {
        ServerPlayer p = owner(h, 6, "fever");
        Strain strain = Strain.of(p);
        strain.setCarriers(List.of("vermin"));
        strain.save(p);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        infect(h, cow, p);
        Spells.strike(p, cow, 1000);
        List<Mob> out = Marionette.of(p);
        h.assertTrue(out.size() == Carriers.VERMIN && out.stream().allMatch(Carriers::isSickVermin), "Two silverfish crawl out: " + out.size());
        Mob other = mob(h, EntityTypes.COW, 0.5, 2.5);
        Spells.strike(out.getFirst(), other, 1);
        h.assertTrue(Cases.of(other, p) != null, "Their bite infects");
        out.forEach(Mob::discard);
        h.succeed();
    }

    // =========================
    // How it grows with the Sequence
    // =========================

    private static float fever(GameTestHelper h, ServerPlayer p, int sequence) {
        SoulCore.setSequence(p, sequence);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.pass(c, Cases.INCUBATION + 200);
        float lost = 100 - cow.getHealth();
        Cases.end(c, Cases.End.RELEASED);
        cow.discard();
        return lost;
    }

    /** Every step up carries more and bites harder. */
    private static void grows(GameTestHelper h) {
        for (int sequence = 9; sequence > 0; sequence--) {
            h.assertTrue(Strain.slots(sequence - 1) >= Strain.slots(sequence) && Strain.sampleSlots(sequence - 1) >= Strain.sampleSlots(sequence)
                    && Strain.carrierSlots(sequence - 1) >= Strain.carrierSlots(sequence) && Strain.strength(sequence - 1) >= Strain.strength(sequence)
                    && Colonies.growsEvery(sequence - 1) < Colonies.growsEvery(sequence)
                    && Strain.slots(sequence - 1) + Strain.carrierSlots(sequence - 1) > Strain.slots(sequence) + Strain.carrierSlots(sequence), "More at Sequence " + (sequence - 1));
        }
        ServerPlayer p = owner(h, 9, "fever");
        h.assertTrue(about(fever(h, p, 9), 10, 1.1) && about(fever(h, p, 4), 10 * Strain.strength(4), 1.7) && about(fever(h, p, 0), 10 * Strain.strength(0), 3.6), "The same fever, harder");
        h.succeed();
    }

    /** Before Sequence 4 it leaves whoever is as strong as its owner with a rest of their health; from 4 it kills. */
    private static void spares(GameTestHelper h) {
        ServerPlayer p = owner(h, 5, "fever", "tumours"), equal = player(h, SecondLaw.PATHWAY, 5, 2.5);
        SoulCore.setPathway(equal, "Sun");
        equal.setHealth(equal.getMaxHealth() * 0.5f);
        h.assertTrue(Cases.infect(equal, p, true), "They catch it");
        Case c = Cases.of(equal, p);
        Cases.toCrisis(c);
        Cases.pass(c, 180);
        h.assertTrue(equal.isAlive() && about(equal.getHealth(), equal.getMaxHealth() * Cases.SPARED, 0.1), "They are left with a share: " + equal.getHealth());
        SoulCore.setSequence(p, 4);
        SoulCore.setSequence(equal, 4);
        Cases.makePatientZero(c, 600);
        Cases.pass(c, 300);
        h.assertTrue(!equal.isAlive(), "A half god's plague kills: " + equal.getHealth());
        SoulCore.setSequence(p, 5);
        Mob weak = mob(h, EntityTypes.COW, 0.5, 2.5);
        TestKit.health(weak, 10, 10);
        h.assertTrue(Cases.canCatch(weak, p), "alive " + weak.isAlive() + ", ill " + Cases.isIll(weak) + ", immune " + Cases.isImmune(weak, p));
        Case its = infect(h, weak, p);
        Cases.toCrisis(its);
        Cases.pass(its, 190);
        h.assertTrue(!weak.isAlive(), "And the weak die of any");
        h.succeed();
    }

    /** However strong, a hold that comes back leaves time to act; a faster course does not chain them. */
    private static void holds(GameTestHelper h) {
        ServerPlayer p = owner(h, 0, "cough", "sleeping_sickness", "short_course");
        Mob cow = mob(h, EntityTypes.COW, 1.5, 2.5);
        Case c = infect(h, cow, p);
        Cases.toCrisis(c);
        Cases.pass(c, 1);
        h.assertTrue(c.pace == Symptoms.SHORT_COURSE_PACE && c.hold(60, 8) <= 160 * Case.HOLD_MOST / c.pace + 1 && c.hold(1, 8) < c.hold(60, 8), "Held " + c.hold(60, 8));
        h.succeed();
    }

    private static void unlock(GameTestHelper h) {
        ServerPlayer p = owner(h, 9, "fever");
        Strain strain = Strain.of(p);
        strain.unlockAll();
        strain.setSymptoms(List.of("senescence"));
        strain.save(p);
        h.assertTrue(Trait.all().stream().allMatch(trait -> trait.openTo(p)) && Strain.of(p).symptoms().equals(List.of("senescence")), "Everything can be chosen, and works");
        h.assertTrue(Strain.slots(9) == 1 && SecondLawStrainMenu.problem(p, List.of("fever", "deafness"), List.of()) != null, "But no more at once");
        strain = Strain.of(p);
        strain.lockAll();
        strain.save(p);
        h.assertTrue(Strain.of(p).symptoms().isEmpty() && Samples.found(p) == 0 && !Trait.byId("deafness").openTo(p) && Trait.byId("fever").openTo(p), "Locked again");
        h.succeed();
    }

    private static void regrows(GameTestHelper h) {
        ServerPlayer weak = owner(h, 9, "fever"), strong = player(h, SecondLaw.PATHWAY, 0, 2.5);
        Colonies.spendAll(weak);
        Colonies.spendAll(strong);
        for (int i = 0; i < 40; i++) {
            Colonies.second(weak);
            Colonies.second(strong);
        }
        h.assertTrue(Colonies.of(weak) == 2 && Colonies.of(strong) == 40, "Faster the higher: " + Colonies.of(weak) + " and " + Colonies.of(strong));
        h.succeed();
    }

    // =========================
    // Samples
    // =========================

    private static void samples(GameTestHelper h) {
        h.assertTrue(Samples.all().size() == 15 && Samples.all().stream().allMatch(sample -> sample.trait() != null && sample.trait().kind == Trait.Kind.SAMPLE)
                && Trait.all(Trait.Kind.SAMPLE).size() == 15 && Trait.all(Trait.Kind.SYMPTOM).size() == 14, "One sample for every rare symptom");
        ServerPlayer p = owner(h, 9, "fever");
        h.assertTrue(Samples.found(p) == 0, "None yet");
        Mob spider = mob(h, EntityTypes.CAVE_SPIDER, 1.5, 2.5);
        Case c = infect(h, spider, p);
        Cases.pass(c, Cases.INCUBATION + 20);
        h.assertTrue(Samples.found(p) == 0, "Not before the crisis");
        Cases.toCrisis(c);
        h.assertTrue(Strain.of(p).hasSample("black_blood") && Samples.found(p) == 1 && !Samples.giveFrom(p, spider), "A sample, once");
        Strain strain = Strain.of(p);
        strain.setSymptoms(List.of("deafness", "black_blood"));
        strain.save(p);
        h.assertTrue(Strain.of(p).symptoms().equals(List.of("black_blood")), "What is found works, what is not does not: " + Strain.of(p).symptoms());

        Mob phantom = mob(h, EntityTypes.PHANTOM, 0.5, 2.5);
        Rot.addExactly(phantom, p, Samples.ROT + 10);
        Spells.strike(p, phantom, 1000);
        h.assertTrue(!phantom.isAlive() && Strain.of(p).hasSample("sleeplessness"), "What cannot fall ill gives it when it dies rotten");
        h.succeed();
    }
}
