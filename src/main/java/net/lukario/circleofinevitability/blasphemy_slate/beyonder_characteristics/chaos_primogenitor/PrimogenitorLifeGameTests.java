package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.StandsOn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Key 4, the group Life: Bestow Life, Surgery, Merge with Wood, Teem, and how the mobs of Sequence 9 to 6 pour bottles and avenge a child.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorLifeGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_bestow", () -> PrimogenitorLifeGameTests::bestow);
        FUNCTIONS.register("chaos_primogenitor_surgery", () -> PrimogenitorLifeGameTests::surgery);
        FUNCTIONS.register("chaos_primogenitor_organless", () -> PrimogenitorLifeGameTests::organless);
        FUNCTIONS.register("chaos_primogenitor_merge", () -> PrimogenitorLifeGameTests::merge);
        FUNCTIONS.register("chaos_primogenitor_teem", () -> PrimogenitorLifeGameTests::teem);
        FUNCTIONS.register("chaos_primogenitor_mob_bottle", () -> PrimogenitorLifeGameTests::mobBottle);
        FUNCTIONS.register("chaos_primogenitor_mob_wrath", () -> PrimogenitorLifeGameTests::mobWrath);
    }

    private PrimogenitorLifeGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, double x, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("sower-").at(x, 1, z).spawn();
        SoulCore.setPathway(p, ChaosPrimogenitor.PATHWAY);
        SoulCore.setSequence(p, ChaosPrimogenitor.SOWER);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAbilities().instabuild = false;
        h.addCleanup(ok -> {
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float max, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static boolean has(LivingEntity one, float health) {
        return TestKit.near(one.getHealth(), health, 0.01);
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        return ChaosPrimogenitor.SOWER_KEY.cast(p, ChaosPrimogenitor.SOWER_KEY.entry(key));
    }

    // =========================
    // The tests
    // =========================

    /** A friend is healed for 16, the undead burn for 16, animals have young, wheat grows, and with nobody there it is for the caster. */
    private static void bestow(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 0.5);
        TestKit.setBlock(h, new BlockPos(1, 0, 1), Blocks.FARMLAND.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(1, 1, 1), Blocks.WHEAT.defaultBlockState());
        Wolf pet = mob(h, EntityTypes.WOLF, 2.5, 0.5, 60, 10);
        pet.tame(p);
        TestKit.health(pet, 60, 10);
        h.assertTrue(PrimogenitorBestow.bestowOn(p, pet, sl) && has(pet, 26), "A friend gets 8 hearts, has " + pet.getHealth());
        h.assertTrue(sl.getBlockState(h.absolutePos(new BlockPos(1, 1, 1))).getValue(CropBlock.AGE) > 0, "And the wheat grows");
        pet.discard();

        Mob zombie = mob(h, EntityTypes.ZOMBIE, 2.5, 0.5, 60, 60);
        h.assertTrue(PrimogenitorBestow.bestowOn(p, zombie, sl) && zombie.getHealth() < 45 && zombie.isOnFire(), "The undead burn, has " + zombie.getHealth());
        zombie.discard();

        Animal cow = mob(h, EntityTypes.COW, 2.5, 0.5, 10, 10);
        PrimogenitorBestow.bestowOn(p, cow, sl);
        var calves = sl.getEntitiesOfClass(Animal.class, cow.getBoundingBox().inflate(1), one -> one != cow && one.getType() == EntityTypes.COW && one.isBaby());
        h.assertTrue(calves.size() == 1, "A calf");
        calves.forEach(Mob::discard);
        cow.discard();

        Mob spider = mob(h, EntityTypes.SPIDER, 2.5, 0.5, 60, 30);
        h.assertFalse(PrimogenitorBestow.bestowOn(p, spider, sl), "Nothing for an enemy that is alive");
        p.setHealth(2);
        Spells.faceNow(p, spider.getEyePosition());
        h.assertTrue(PrimogenitorBestow.bestowLife(p, sl) == AbilityWheel.Result.DONE && has(p, 18) && has(spider, 30), "Then it is for the caster");
        h.succeed();
    }

    /** Two seconds within 3 blocks, then a fifth of its health is missing. A boss loses a twentieth, and walking off ends it. */
    private static void surgery(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 0.5);
        Mob spider = mob(h, EntityTypes.SPIDER, 2.5, 0.5, 100, 100), boss = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 400, 400);
        PrimogenitorBestow.takeOut(p, boss);
        h.assertTrue(TestKit.near(boss.getMaxHealth(), 380, 0.1), "A boss loses 5%, has " + boss.getMaxHealth());
        Spells.faceNow(p, spider.getBoundingBox().getCenter());
        h.assertTrue(PrimogenitorBestow.surgery(p, sl) == AbilityWheel.Result.DONE && Root.has(p, RootRestriction.MOVE), "Steady hands");
        h.assertTrue(PrimogenitorBestow.surgery(p, sl) == AbilityWheel.Result.REFUSED && spider.getMaxHealth() == 100, "One at a time, and nothing yet");
        h.runAfterDelay(30, () -> h.assertTrue(spider.getMaxHealth() == 100, "It takes two seconds"));
        h.runAfterDelay(45, () -> {
            h.assertTrue(TestKit.near(spider.getMaxHealth(), 80, 0.1) && spider.getHealth() <= 80.1f, "A fifth is missing, has " + spider.getMaxHealth());
            h.assertFalse(Root.has(p, RootRestriction.MOVE), "And the hands are free");
            h.assertTrue(PrimogenitorBestow.operate(p, spider, sl), "Again");
            spider.setPos(spider.position().add(0, 9, 0));
        });
        h.runAfterDelay(50, () -> {
            h.assertFalse(Root.has(p, RootRestriction.MOVE), "It slipped away");
            h.succeed();
        });
    }

    /** Whoever should be dead stands for 5 seconds at half a heart. A real healing saves them, a little regeneration does not. */
    private static void organless(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 0.5);
        Mob saved = mob(h, EntityTypes.PIG, 2.5, 0.5, 20, 5), lost = mob(h, EntityTypes.PIG, 2.5, 2.5, 20, 5);
        for (Mob one : new Mob[]{saved, lost}) {
            PrimogenitorBestow.makeWhole(p, one, sl);
            h.assertTrue(has(one, 20) && StandsOn.isReady(one), "Healed completely");
            one.hurtServer(sl, one.damageSources().magic(), 50);
            h.assertTrue(one.isAlive() && StandsOn.isStanding(one) && has(one, StandsOn.HEALTH), "On its feet at half a heart");
            one.invulnerableTime = 0;
            one.hurtServer(sl, one.damageSources().magic(), 50);
            one.heal(1);
            h.assertTrue(one.isAlive() && has(one, StandsOn.HEALTH), "Nothing brings it down, and a little healing does nothing");
        }
        Healing.apply(p, saved, 6);
        h.runAfterDelay(90, () -> h.assertTrue(StandsOn.isStanding(lost) && !StandsOn.isStanding(saved), "One of them lives"));
        h.runAfterDelay(110, () -> {
            h.assertTrue(saved.isAlive() && has(saved, 7) && !lost.isAlive(), "And nobody came for the other");
            h.succeed();
        });
    }

    /** Into the trunk, unseen. Out of it with a shell. Whoever fells the tree has them without one. */
    private static void merge(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 1.5);
        BlockPos trunk = new BlockPos(2, 1, 1);
        TestKit.setBlock(h, trunk, Blocks.OAK_LOG.defaultBlockState());
        TestKit.setBlock(h, trunk.above(), Blocks.OAK_LOG.defaultBlockState());
        Spells.faceNow(p, Vec3.atCenterOf(h.absolutePos(trunk.above())));
        h.assertTrue(PrimogenitorBestow.mergeWithWood(p, sl) == AbilityWheel.Result.DONE && PrimogenitorBestow.isMerged(p) && Concealment.isHidden(p), "In the wood");
        h.assertTrue(PrimogenitorBestow.mergeWithWood(p, sl) == AbilityWheel.Result.FREE && !PrimogenitorBestow.isMerged(p) && !Concealment.isHidden(p), "The same wood: out again, for nothing");
        h.assertTrue(PrimogenitorBestow.hasShell(p), "Their skin is a shell");
        p.setHealth(20);
        p.invulnerableTime = 0;
        p.hurtServer(sl, p.damageSources().magic(), 10);
        h.assertTrue(has(p, 14), "40% less, has " + p.getHealth());
        ChaosPrimogenitor.clearState(p);
        h.assertTrue(!PrimogenitorBestow.hasShell(p) && PrimogenitorBestow.mergeWithWood(p, sl) == AbilityWheel.Result.DONE, "In again");
        h.runAfterDelay(25, () -> {
            h.assertTrue(PrimogenitorBestow.isMerged(p) && p.getHealth() >= 16 - 0.01f, "It heals, has " + p.getHealth());
            TestKit.setBlock(h, trunk, Blocks.AIR.defaultBlockState());
            TestKit.setBlock(h, trunk.above(), Blocks.AIR.defaultBlockState());
        });
        h.runAfterDelay(28, () -> {
            h.assertTrue(!PrimogenitorBestow.isMerged(p) && !Concealment.isHidden(p) && !PrimogenitorBestow.hasShell(p), "Felled");
            h.succeed();
        });
    }

    /** It bites once a second, nothing heals in it, and each death makes it larger and sends it to the next one. */
    private static void teem(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 0.5);
        Mob first = mob(h, EntityTypes.SPIDER, 1.5, 1.5, 100, 100), second = mob(h, EntityTypes.SPIDER, 2.5, 2.5, 100, 100);
        PrimogenitorBestow.teemUnder(p, first, sl);
        h.runAfterDelay(30, () -> {
            h.assertTrue(first.getHealth() <= 92.01f && NoHeal.isApplied(first), "Bitten, has " + first.getHealth());
            first.setHealth(1);
            Spells.strike(p, first, 50);
            var vermin = PrimogenitorBestow.verminOf(p);
            h.assertTrue(!first.isAlive() && vermin != null && vermin.radius > PrimogenitorBestow.TEEM_RADIUS, "It has grown");
        });
        h.runAfterDelay(35, () -> {
            var vermin = PrimogenitorBestow.verminOf(p);
            h.assertTrue(vermin != null && vermin.prey == second, "And goes for the next one");
            ChaosPrimogenitor.clearState(p);
            h.assertTrue(PrimogenitorBestow.verminOf(p) == null, "Gone with its caster");
            h.succeed();
        });
    }

    /** Hit in time, the bottle breaks in its hands. Left alone, it is emptied after a second and a half. */
    private static void mobBottle(GameTestHelper h) {
        var sl = h.getLevel();
        ServerPlayer p = player(h, 0.5, 0.5);
        Mob hit = mob(h, EntityTypes.HUSK, 2.5, 0.5, 60, 60), left = mob(h, EntityTypes.HUSK, 2.5, 2.5, 60, 60);
        for (Mob one : new Mob[]{hit, left}) {
            BeyonderMobs.make(one, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.GARDENER);
            h.assertTrue(PrimogenitorMobs.uncorks(one, p, "healing_agent", one, sl) && PrimogenitorMobs.isPouring(one), "It uncorks a bottle");
            h.assertFalse(PrimogenitorMobs.uncorks(one, p, "healing_agent", one, sl), "One at a time");
        }
        Spells.strike(p, hit, 5);
        h.assertTrue(!PrimogenitorMobs.isPouring(hit) && !Root.has(hit, RootRestriction.MOVE) && PrimogenitorMobs.isPouring(left), "It breaks");
        h.runAfterDelay(PrimogenitorMobs.UNCORKS + 2, () -> {
            h.assertFalse(PrimogenitorMobs.isPouring(left), "It was emptied");
            h.succeed();
        });
    }

    /** Strike a child, and the parent goes for whoever did it. */
    private static void mobWrath(GameTestHelper h) {
        Mob parent = mob(h, EntityTypes.HUSK, 0.5, 0.5, 60, 60);
        BeyonderMobs.make(parent, ChaosPrimogenitor.PATHWAY, ChaosPrimogenitor.SOWER);
        Wolf wolf = mob(h, EntityTypes.WOLF, 2.5, 2.5, 40, 40);
        PrimogenitorMobs.childStruck(parent, parent);
        h.assertFalse(PrimogenitorMobs.isAngry(parent), "Not at itself");
        PrimogenitorMobs.childStruck(parent, wolf);
        h.assertTrue(PrimogenitorMobs.isAngry(parent) && parent.getTarget() == wolf, "It goes for the wolf");
        parent.setTarget(null);
        PrimogenitorMobs.moves(parent, h.getLevel());
        h.assertTrue(parent.getTarget() == wolf, "And forgets everything else");
        h.succeed();
    }
}
