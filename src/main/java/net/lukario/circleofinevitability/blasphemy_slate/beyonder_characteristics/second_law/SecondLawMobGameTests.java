package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * The Second Law Pathway's mobs. The casters are pigs: a pig has no enemy but its target, so a wide power leaves the tests next door alone.
 * Run: ./gradlew runGameTestServer -PonlyTests=second_law_mob_*
 */
public final class SecondLawMobGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    /** These would reach the tests next door: they end as soon as they have begun. */
    private static final Set<String> WIDE = Set.of("decline", "the_arrow", "equilibrium", "ragnarok", "the_years_fall", "the_rivers_pace");

    static {
        FUNCTIONS.register("second_law_mob_kit", () -> SecondLawMobGameTests::kit);
        FUNCTIONS.register("second_law_mob_comes_back", () -> SecondLawMobGameTests::comesBack);
        FUNCTIONS.register("second_law_mob_certain_death", () -> SecondLawMobGameTests::certainDeath);
        FUNCTIONS.register("second_law_mob_ragnarok", () -> SecondLawMobGameTests::ragnarok);
    }

    private SecondLawMobGameTests() {}

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setOnGround(true);
        mob.setNoGravity(true);                                  // the floor of the test is small
        h.addCleanup(ok -> {
            SecondLawEnd.endAll(mob);
            mob.discard();
        });
        return mob;
    }

    /** One of the Pathway at this Sequence, after 'target'. It casts nothing of its own accord. */
    private static Mob beyonder(GameTestHelper h, int sequence, LivingEntity target) {
        Mob mob = mob(h, EntityTypes.PIG, 0.5, 0.5, 200);
        BeyonderMobs.make(mob, SecondLaw.PATHWAY, sequence);
        TestKit.health(mob, 200, 200);
        mob.setTarget(target);
        AbilityLock.apply(mob, 1200);
        return mob;
    }

    private static MobAbility ability(String entry) {
        return MobAbilities.of(SecondLaw.PATHWAY).stream().filter(one -> entry.equals(one.entry())).findFirst().orElseThrow();
    }

    /** Every entry of every wheel has a mob version, every Sequence learns one, and each goes off without an error. */
    private static void kit(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        List<String> wrong = new ArrayList<>();
        List<Mob> spawned = new ArrayList<>();
        Set<Integer> sequences = new TreeSet<>();
        Set<String> entries = new TreeSet<>();
        for (MobAbility ability : MobAbilities.of(SecondLaw.PATHWAY)) {
            sequences.add(ability.sequence());
            if (!entries.add(ability.entry())) wrong.add("twice: " + ability.entry());
            if (AbilityCatalog.wheelFor(SecondLaw.PATHWAY, ability.entry()) == null) wrong.add(ability.name() + " is no entry of a wheel");
            Mob target = mob(h, EntityTypes.COW, 2.5, 2.5, 500), mob = beyonder(h, 0, target);
            try {
                if (ability.when() != null) ability.when().test(mob, target, sl);
                ability.cast().run(mob, target, sl);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A Second Law mob ability failed: {}", ability, e);
                wrong.add(ability + ": " + e);
            }
            if (WIDE.contains(ability.entry())) {
                SecondLawEnd.endAll(mob);
                SecondLawDecline.close(mob);
                mob.discard();
            }
            spawned.add(mob);
            spawned.add(target);
        }
        for (int sequence = 0; sequence <= 9; sequence++) if (!sequences.contains(sequence)) wrong.add("nothing for Sequence " + sequence);
        for (AbilityWheel wheel : SecondLaw.WHEELS) for (var entry : wheel.entries()) if (!entries.contains(entry.key())) wrong.add("no mob version: " + entry.key());
        h.assertTrue(wrong.isEmpty(), "Mob abilities: " + wrong);
        h.runAfterDelay(60, () -> {                              // what comes a second later has come too
            for (Mob one : spawned) one.discard();
            h.succeed();
        });
    }

    /** From Sequence 6: once, out of a sick mob, which dies of it. The second death is the last. */
    private static void comesBack(GameTestHelper h) {
        Mob killer = mob(h, EntityTypes.HUSK, 4.5, 0.5, 100), mob = beyonder(h, 6, killer);
        Mob host = mob(h, EntityTypes.COW, 4.5, 4.5, 20), other = mob(h, EntityTypes.COW, 0.5, 4.5, 20);
        h.assertTrue(SecondLawMobs.makeIll(mob, host) && mob.getLastHurtByMob() == null, "The cow falls ill, and it holds nothing against it");
        Vec3 there = host.position();
        Spells.strike(killer, mob, 100000);
        h.assertTrue(mob.isAlive() && !host.isAlive(), "It lives, the cow does not");
        h.assertTrue(TestKit.near(mob.getHealth(), mob.getMaxHealth() * SecondLawMobs.RETURN_HEALTH, 1), "Half its health: " + mob.getHealth());
        h.assertTrue(mob.position().distanceTo(there) < 4, "Where the cow was: " + mob.position().distanceTo(there));
        SecondLawMobs.makeIll(mob, other);
        h.runAfterDelay(DeathSaves.GRACE + 5, () -> {
            Spells.strike(killer, mob, 100000);
            h.assertTrue(!mob.isAlive() && other.isAlive(), "Not a second time: " + mob.getHealth() + ", the other " + other.getHealth());
            h.succeed();
        });
    }

    /** A whole second between the warning and the beam: whoever stepped aside lives. */
    private static void certainDeath(GameTestHelper h) {
        Mob target = mob(h, EntityTypes.COW, 1.6, 0.5, 20), slow = mob(h, EntityTypes.COW, 2.5, 0.5, 20), mob = beyonder(h, 4, target);
        slow.setTarget(mob);                                     // an enemy of its too
        ability("certain_death").cast().run(mob, target, h.getLevel());
        h.runAfterDelay(SecondLawDoom.DEATH_GATHERS - 5, () -> {
            h.assertTrue(target.isAlive() && slow.isAlive(), "Nothing yet");
            Vec3 aside = h.absoluteVec(new Vec3(1.6, 1, 2.5));
            target.setPos(aside.x, aside.y, aside.z);
        });
        h.runAfterDelay(SecondLawDoom.DEATH_GATHERS + 5, () -> {
            h.assertTrue(target.isAlive(), "It stepped aside");
            h.assertTrue(!slow.isAlive(), "The other did not: " + slow.getHealth() + ", an enemy " + Spells.isEnemy(mob, slow) + ", at " + slow.position().subtract(mob.position()));
            h.succeed();
        });
    }

    /** Below half its health, and only once. */
    private static void ragnarok(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Mob target = mob(h, EntityTypes.COW, 2.5, 2.5, 100), mob = beyonder(h, 0, target);
        MobAbility ability = ability("ragnarok");
        mob.setHealth(mob.getMaxHealth());
        h.assertTrue(!ability.when().test(mob, target, sl), "Not while it is well: " + mob.getHealth() + " of " + mob.getMaxHealth());
        mob.setHealth(mob.getMaxHealth() * 0.4f);
        h.assertTrue(ability.when().test(mob, target, sl) && ability.cast().run(mob, target, sl) && SecondLawRagnarok.isRunning(mob), "It begins");
        SecondLawRagnarok.stop(mob);
        h.assertTrue(!ability.when().test(mob, target, sl) && !ability.cast().run(mob, target, sl), "Never again");
        h.succeed();
    }
}
