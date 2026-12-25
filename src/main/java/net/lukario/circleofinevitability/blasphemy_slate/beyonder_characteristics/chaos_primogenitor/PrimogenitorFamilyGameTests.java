package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Likeness;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Reserve;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Life, seeds, children and the Cradle.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorFamilyGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_life", () -> PrimogenitorFamilyGameTests::life);
        FUNCTIONS.register("chaos_primogenitor_seed", () -> PrimogenitorFamilyGameTests::seed);
        FUNCTIONS.register("chaos_primogenitor_seed_ends", () -> PrimogenitorFamilyGameTests::seedEnds);
        FUNCTIONS.register("chaos_primogenitor_host_dies", () -> PrimogenitorFamilyGameTests::hostDies);
        FUNCTIONS.register("chaos_primogenitor_harvest", () -> PrimogenitorFamilyGameTests::harvest);
        FUNCTIONS.register("chaos_primogenitor_soils", () -> PrimogenitorFamilyGameTests::soils);
        FUNCTIONS.register("chaos_primogenitor_heart", () -> PrimogenitorFamilyGameTests::heart);
        FUNCTIONS.register("chaos_primogenitor_child_grows", () -> PrimogenitorFamilyGameTests::childGrows);
        FUNCTIONS.register("chaos_primogenitor_takes_after", () -> PrimogenitorFamilyGameTests::takesAfter);
        FUNCTIONS.register("chaos_primogenitor_child_eats", () -> PrimogenitorFamilyGameTests::childEats);
        FUNCTIONS.register("chaos_primogenitor_cradle", () -> PrimogenitorFamilyGameTests::cradle);
    }

    private PrimogenitorFamilyGameTests() {}

    private static ServerPlayer caster(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            Offspring.leave(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static Vec3 middle(GameTestHelper h) { return h.absoluteVec(new Vec3(1.5, 1, 1.5)); }

    private static void hurt(LivingEntity by, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        target.hurt(by.damageSources().indirectMagic(by, by), damage);
    }

    // =========================
    // Life
    // =========================

    /** Wounds fill it, golems do not, it does not overflow, and blood pays for what is missing but never the last two hearts. */
    private static void life(GameTestHelper h) {
        ServerPlayer p = caster(h, 7);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 1.5, 100), golem = mob(h, EntityTypes.IRON_GOLEM, 1.5, 2.5, 100);
        h.assertTrue(PrimogenitorLife.cap(p) == 60, "60 at Sequence 7: " + PrimogenitorLife.cap(p));
        PrimogenitorLife.pay(p, PrimogenitorLife.amount(p));
        PrimogenitorLife.taken(p, cow, 30);
        PrimogenitorLife.taken(p, golem, 30);
        h.assertTrue(PrimogenitorLife.amount(p) == 10, "A third of what the cow lost, nothing of the golem: " + PrimogenitorLife.amount(p));
        PrimogenitorLife.give(p, 500);
        h.assertTrue(PrimogenitorLife.amount(p) == 60, "No more than it holds");
        h.assertTrue(PrimogenitorLife.price(p, "blood_spirit") == 12 && PrimogenitorLife.price(p, "intimidate") == 0, "What the entries cost");

        p.setHealth(20);
        PrimogenitorLife.pay(p, 75);
        h.assertTrue(PrimogenitorLife.amount(p) == 0 && TestKit.near(p.getHealth(), 15, 0.05), "15 missing are 5 health: " + p.getHealth());
        h.assertTrue(PrimogenitorLife.lacks(p, 33).isEmpty() && !PrimogenitorLife.lacks(p, 36).isEmpty(), "Down to the last two hearts and no further");
        SoulCore.setSequence(p, 8);
        h.assertTrue(PrimogenitorLife.cap(p) == 0 && PrimogenitorLife.price(p, "blood_spirit") == 0, "None before Sequence 7");
        h.succeed();
    }

    // =========================
    // Seeds
    // =========================

    /** It sprouts, ripens, weighs its host down, and opens: a child, a wound, and nothing left in the host. */
    private static void seed(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = caster(h, 6);
        Mob cow = mob(h, EntityTypes.COW, 1.5, 1.5, 100), golem = mob(h, EntityTypes.IRON_GOLEM, 1.5, 2.5, 100);
        Implanted one = PrimogenitorSeeds.plant(p, cow);
        h.assertTrue(one != null && PrimogenitorSeeds.hasSeed(cow, p) && PrimogenitorSeeds.of(p).size() == 1, "It takes root");
        h.assertTrue(PrimogenitorSeeds.plant(p, cow) == null && PrimogenitorSeeds.plant(p, golem) == null, "One in each, and none in iron");
        h.assertTrue(PrimogenitorSeeds.secondsLeft(one) == 23, "23 seconds by itself: " + PrimogenitorSeeds.secondsLeft(one));
        hurt(p, cow, 30);
        h.assertTrue(cow.getHealth() < 100 && !one.isLiving(), "Three seconds closer, not yet a sprout");
        PrimogenitorSeeds.pass(one, 80);
        h.runAfterDelay(3, () -> h.assertTrue(one.isLiving() && !one.isRipe(), "Fed by the blow it is a sprout"));
        h.runAfterDelay(25, () -> {
            h.assertTrue(TestKit.near(Enfeebled.cut(cow), PrimogenitorSeeds.SPROUT_SAPS, 0.001), "A tenth weaker: " + Enfeebled.cut(cow));
            PrimogenitorSeeds.pass(one, PrimogenitorSeeds.RIPE);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(one.isRipe() && TestKit.near(Enfeebled.cut(cow), PrimogenitorSeeds.RIPE_SAPS, 0.001), "Ripe, a fifth weaker: " + Enfeebled.cut(cow));
            cow.setHealth(60);
            PrimogenitorSeeds.pass(one, PrimogenitorSeeds.BORN);
        });
        h.runAfterDelay(55, () -> {
            h.assertTrue(one.isOver() && !PrimogenitorSeeds.hasSeed(cow, p), "It is open");
            h.assertTrue(TestKit.near(cow.getHealth(), 60 - PrimogenitorSeeds.BORN_DAMAGE, 0.1), "A wound for the host: " + cow.getHealth());
            List<Mob> children = PrimogenitorChildren.of(p);
            h.assertTrue(children.size() == 1 && children.getFirst().getType() == EntityTypes.COW, "A small cow stands there: " + children);
            h.succeed();
        });
    }

    /** Milk washes it out, fire burns it out unless it is ripe, and three are all there can be at Sequence 6. */
    private static void seedEnds(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        Mob one = mob(h, EntityTypes.COW, 0.5, 1.5, 100), two = mob(h, EntityTypes.COW, 1.5, 1.5, 100), three = mob(h, EntityTypes.COW, 2.5, 1.5, 100), four = mob(h, EntityTypes.COW, 1.5, 2.5, 100);
        PrimogenitorSeeds.plant(p, one);
        PrimogenitorSeeds.plant(p, two);
        Implanted ripe = PrimogenitorSeeds.plant(p, three);
        h.assertTrue(PrimogenitorSeeds.plant(p, four) == null, "No fourth one");
        Cleansing.cleanseStatuses(one);
        h.assertFalse(PrimogenitorSeeds.hasSeed(one, p), "Washed out");
        ripe.ripen();
        for (Mob burning : List.of(two, three)) {
            burning.hurt(burning.damageSources().onFire(), 4);
            h.assertTrue(PrimogenitorSeeds.hasSeed(burning, p), "4 is not enough");
            burning.invulnerableTime = 0;
            burning.hurt(burning.damageSources().onFire(), 4);
        }
        h.assertTrue(!PrimogenitorSeeds.hasSeed(two, p) && PrimogenitorSeeds.hasSeed(three, p), "Burned out, but not when it is ripe");
        h.succeed();
    }

    /** A sprout is born out of the body, also out of a Beyonder's, two Sequences weaker. A seed leaps to somebody else. */
    private static void hostDies(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        Mob cow = mob(h, EntityTypes.COW, 0.5, 1.5, 20), wolf = mob(h, EntityTypes.WOLF, 1.5, 1.5, 20), pig = mob(h, EntityTypes.PIG, 2.5, 1.5, 100);
        BeyonderMobs.make(wolf, "Justiciar", 5);
        Implanted sprout = PrimogenitorSeeds.plant(p, wolf);
        sprout.ripen();
        hurt(p, wolf, 10000);
        Mob child = PrimogenitorChildren.of(p).isEmpty() ? null : PrimogenitorChildren.of(p).getFirst();
        h.assertTrue(child != null && child.getType() == EntityTypes.WOLF, "Born out of the body");
        h.assertTrue("Justiciar".equals(BeyonderMobs.pathway(child)) && BeyonderMobs.sequence(child) == 7, "The same Pathway, two weaker: " + BeyonderMobs.sequence(child));
        PrimogenitorSeeds.plant(p, cow);
        hurt(p, cow, 10000);
        h.assertTrue(PrimogenitorSeeds.hasSeed(pig, p) && PrimogenitorChildren.of(p).size() == 1, "The seed has leapt into the pig");
        h.succeed();
    }

    /** Ripe ones are born, the others torn out for damage and Life. Without any it refuses. */
    private static void harvest(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        ServerLevel sl = h.getLevel();
        h.assertFalse(PrimogenitorSower.reap(p, sl), "There is nothing");
        Mob seed = mob(h, EntityTypes.COW, 0.5, 1.5, 100), ripe = mob(h, EntityTypes.COW, 2.5, 1.5, 100);
        PrimogenitorSeeds.plant(p, seed);
        PrimogenitorSeeds.plant(p, ripe).ripen();
        PrimogenitorLife.pay(p, PrimogenitorLife.amount(p));
        h.assertTrue(PrimogenitorSower.reap(p, sl) && PrimogenitorSeeds.of(p).isEmpty(), "All of them answer");
        h.assertTrue(TestKit.near(seed.getHealth(), 94, 0.1) && TestKit.near(ripe.getHealth(), 92, 0.1), "6 for a seed, 8 for a birth: " + seed.getHealth() + ", " + ripe.getHealth());
        h.assertTrue(PrimogenitorChildren.of(p).size() == 1 && PrimogenitorLife.amount(p) >= PrimogenitorSower.LIFE_SEED, "One child, and Life: " + PrimogenitorLife.amount(p));
        h.succeed();
    }

    /** What it lands in decides, and what is not alive has to wait for a higher Sequence. */
    private static void soils(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.SKELETON_HORSE, 0.5, 1.5, 50), golem = mob(h, EntityTypes.IRON_GOLEM, 2.5, 1.5, 100);
        h.assertTrue(soil(p, sl, p).equals("friend") && soil(p, sl, golem).equals("enemy"), "Themselves, and somebody else");
        h.assertFalse(PrimogenitorSeeds.rootsIn(p, husk) || PrimogenitorSeeds.rootsIn(p, golem), "Neither bones nor iron at Sequence 6");
        SoulCore.setSequence(p, 4);
        h.assertTrue(PrimogenitorSeeds.rootsIn(p, husk) && !PrimogenitorSeeds.rootsIn(p, golem), "The dead from Sequence 4");
        SoulCore.setSequence(p, 2);
        h.assertTrue(PrimogenitorSeeds.rootsIn(p, golem), "Iron from Sequence 2");
        h.assertTrue(PrimogenitorSeeds.room(p) == 10 && PrimogenitorChildren.room(p) == 8, "Ten seeds and eight children at Sequence 2");
        h.succeed();
    }

    private static String soil(ServerPlayer p, ServerLevel sl, LivingEntity host) {
        return PrimogenitorSeeds.soilOf(new PrimogenitorSeeds.Sown(p, sl, host, host.blockPosition(), host.position())).id();
    }

    /** A second heart takes the killing blow once it is ripe, and only one. */
    private static void heart(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        ServerLevel sl = h.getLevel();
        PrimogenitorSeeds.giveHeart(p, p, sl);
        PrimogenitorSeeds.Heart heart = PrimogenitorSeeds.heartOf(p);
        h.assertTrue(heart != null && !heart.isRipe() && PrimogenitorSeeds.out(p) == 1, "It beats, and counts as one of the three");
        heart.grown = PrimogenitorSeeds.HEART_RIPE;
        p.setHealth(10);
        hurt(mob(h, EntityTypes.COW, 1.5, 1.5, 10), p, 1000);
        h.assertTrue(p.isAlive() && p.getHealth() > 0 && PrimogenitorSeeds.heartOf(p) == null, "It has stopped instead of them: " + p.getHealth());
        h.succeed();
    }

    // =========================
    // Children
    // =========================

    /** Born small, grown with three quarters of its host, never above the cap, two at once; it does not hurt its parent and gives Life back when it falls. */
    private static void childGrows(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        ServerLevel sl = h.getLevel();
        Mob host = mob(h, EntityTypes.COW, 1.5, 2.5, 40);
        Mob child = PrimogenitorChildren.born(p, host, sl, middle(h));
        h.assertTrue(child != null && PrimogenitorChildren.isChildOf(child, p) && Marionette.isMarionetteOf(child, p), "It is theirs");
        h.assertTrue(TestKit.near(child.getMaxHealth(), 12, 0.05) && TestKit.near(child.getAttributeValue(Attributes.SCALE), 0.4, 0.01),
                "40% of 30: " + child.getMaxHealth() + ", size " + child.getAttributeValue(Attributes.SCALE));
        PrimogenitorChildren.growUp(child, sl);
        h.assertTrue(TestKit.near(child.getMaxHealth(), 30, 0.05) && TestKit.near(child.getHealth(), 30, 0.05) && TestKit.near(child.getAttributeValue(Attributes.SCALE), 1, 0.01), "Grown: " + child.getMaxHealth());
        Mob big = mob(h, EntityTypes.PIG, 2.5, 2.5, 140);
        Mob second = PrimogenitorChildren.born(p, big, sl, middle(h));
        PrimogenitorChildren.growUp(second, sl);
        h.assertTrue(TestKit.near(second.getMaxHealth(), 40, 0.05), "No more than 40 at Sequence 6: " + second.getMaxHealth());
        h.assertTrue(PrimogenitorChildren.born(p, host, sl, middle(h)) == null, "No third one");
        PrimogenitorLife.pay(p, PrimogenitorLife.amount(p));
        hurt(host, child, 1000);
        h.assertTrue(PrimogenitorChildren.of(p).size() == 1 && PrimogenitorLife.amount(p) == PrimogenitorChildren.LIFE_BACK, "It fell, and its Life came back: " + PrimogenitorLife.amount(p));
        h.succeed();
    }

    /** A boss leaves three Thornlings in one place, a player a figure with their face, a strange creature can be taken in as it is. */
    private static void takesAfter(GameTestHelper h) {
        ServerPlayer p = caster(h, 4), other = caster(h, 5);
        ServerLevel sl = h.getLevel();
        Mob boss = mob(h, EntityTypes.COW, 1.5, 2.5, 900);
        Mob first = PrimogenitorChildren.born(p, boss, sl, middle(h));
        h.assertTrue(first != null && PrimogenitorChildren.of(p).size() == 3 && PrimogenitorChildren.taken(p) == 1, "Three in one place: " + PrimogenitorChildren.of(p).size());
        Mob figure = PrimogenitorChildren.born(p, other, sl, middle(h));
        h.assertTrue(figure != null && Likeness.faceOf(figure) != null, "It has their face");
        h.assertTrue(ChaosPrimogenitor.PATHWAY.equals(BeyonderMobs.pathway(figure)) && BeyonderMobs.sequence(figure) == 7, "And their Pathway: " + BeyonderMobs.sequence(figure));
        Mob pig = mob(h, EntityTypes.PIG, 2.5, 2.5, 150);
        h.assertTrue(PrimogenitorChildren.adopt(p, pig, sl) && PrimogenitorChildren.isChildOf(pig, p) && TestKit.near(pig.getMaxHealth(), 150, 0.05), "As it is");
        h.assertFalse(PrimogenitorChildren.adopt(other, pig, sl), "Nobody else's");
        h.succeed();
    }

    /** In a fight they take Life out of the pool, and out of their parent when there is none. */
    private static void childEats(GameTestHelper h) {
        ServerPlayer p = caster(h, 4);
        ServerLevel sl = h.getLevel();
        Mob host = mob(h, EntityTypes.COW, 1.5, 2.5, 40);
        for (int i = 0; i < 3; i++) PrimogenitorChildren.born(p, host, sl, middle(h));
        PrimogenitorLife.pay(p, PrimogenitorLife.amount(p));
        PrimogenitorLife.give(p, 6);
        p.setHealth(20);
        PrimogenitorChildren eats = new PrimogenitorChildren();
        for (int i = 0; i < 5; i++) eats.second(p, sl);
        h.assertTrue(PrimogenitorLife.amount(p) == 6, "Nothing in peace");
        Reserve.fights(p);
        for (int i = 0; i < 5; i++) eats.second(p, sl);
        h.assertTrue(PrimogenitorLife.amount(p) == 3 && p.getHealth() == 20, "One for each small one in five seconds: " + PrimogenitorLife.amount(p));
        PrimogenitorLife.pay(p, 3);
        for (int i = 0; i < 12; i++) eats.second(p, sl);
        h.assertTrue(p.getHealth() < 20 && p.getHealth() >= 17.9f, "Half a heart for three of them: " + p.getHealth());
        h.succeed();
    }

    /** One place at Sequence 6. Whoever lies in it is there again after they left, as old and by the same name. The other one is not. */
    private static void cradle(GameTestHelper h) {
        ServerPlayer p = caster(h, 6);
        ServerLevel sl = h.getLevel();
        Mob host = mob(h, EntityTypes.COW, 1.5, 2.5, 40);
        PrimogenitorChildren.born(p, host, sl, middle(h));
        PrimogenitorChildren.born(p, host, sl, middle(h));
        List<Offspring.Child> two = PrimogenitorChildren.family(p);
        h.assertTrue(PrimogenitorCradle.keep(p, two.get(0)) && !PrimogenitorCradle.keep(p, two.get(1)), "There is one place");
        Offspring.rename(two.get(0), "Pip");
        Offspring.age(two.get(0), 600);
        h.assertTrue(PrimogenitorCradle.lines(p).size() == 2 && PrimogenitorCradle.lines(p).getFirst().name().equals("Pip"), "Both are on the page");
        Mob before = two.get(0).body();
        Offspring.leave(p);
        h.assertTrue(before.isRemoved() && PrimogenitorChildren.family(p).isEmpty(), "They are gone");
        Offspring.load(p);
        List<Offspring.Child> back = PrimogenitorChildren.family(p);
        h.assertTrue(back.size() == 1 && back.getFirst().isKept() && back.getFirst().name().equals("Pip") && back.getFirst().age() >= 600, "One is remembered: " + back.size());
        Offspring.second(p);
        h.assertTrue(PrimogenitorChildren.of(p).size() == 1 && TestKit.near(back.getFirst().body().getMaxHealth(), back.getFirst().maxHealth(), 0.05), "And stands beside them");
        h.succeed();
    }
}
