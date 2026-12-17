package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CurrentFoe;
import net.lukario.circleofinevitability.combat.FireSpots;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Supplies;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's four fight tricks (Paper Daggers, Air Bullet, Flaming Jump, Illusion) and the
 * shared helpers they brought (FireSpots, Supplies, CurrentFoe, Lure). The chance rolls are left out: each test calls
 * what a roll would set off. The helpers are named artifact_helpers_* (-PartifactTests), the tricks fool_* (-PfoolTests).
 */
public final class FoolFightGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_fire_spots", () -> FoolFightGameTests::fireSpots);
        FUNCTIONS.register("artifact_helpers_supplies", () -> FoolFightGameTests::supplies);
        FUNCTIONS.register("artifact_helpers_current_foe", () -> FoolFightGameTests::currentFoe);
        FUNCTIONS.register("artifact_helpers_lure", () -> FoolFightGameTests::lure);
        FUNCTIONS.register("fool_paper_daggers", () -> FoolFightGameTests::paperDaggers);
        FUNCTIONS.register("fool_air_bullet", () -> FoolFightGameTests::airBullet);
        FUNCTIONS.register("fool_flaming_jump", () -> FoolFightGameTests::flamingJump);
        FUNCTIONS.register("fool_illusion", () -> FoolFightGameTests::illusion);
    }
    private FoolFightGameTests() {}

    private static boolean near(Vec3 a, Vec3 b, double eps) {
        return a.distanceTo(b) <= eps;
    }

    /** Lit campfires are found nearest first and stood on top of; an unlit one is not a flame. */
    private static void fireSpots(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        TestKit.setBlock(h, new BlockPos(4, 1, 1), Blocks.CAMPFIRE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(7, 1, 1), Blocks.CAMPFIRE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(1, 1, 4), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        Vec3 centre = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        Vec3 nearSpot = h.absoluteVec(new Vec3(4.5, 1.5, 1.5)), farSpot = h.absoluteVec(new Vec3(7.5, 1.5, 1.5));
        Vec3 unlitSpot = h.absoluteVec(new Vec3(1.5, 1.5, 4.5));
        List<Vec3> found = FireSpots.around(sl, centre, 10, 3);
        int nearAt = -1, farAt = -1;
        for (int i = 0; i < found.size(); i++) {
            if (near(found.get(i), nearSpot, .01)) nearAt = i;
            if (near(found.get(i), farSpot, .01)) farAt = i;
            h.assertFalse(near(found.get(i), unlitSpot, .01), "An unlit campfire is not a flame");
        }
        h.assertTrue(nearAt >= 0 && farAt >= 0, "Both lit campfires are found, as the spot on top of them");
        h.assertTrue(nearAt < farAt, "Nearest first");
        h.assertTrue(FireSpots.isFlame(Blocks.FIRE.defaultBlockState()) && FireSpots.isFlame(Blocks.SOUL_FIRE.defaultBlockState()),
                "Fire and soul fire are flames");
        h.assertTrue(FireSpots.standSpot(new BlockPos(0, 5, 0), Blocks.FIRE.defaultBlockState()).y == 5.0,
                "In a fire block the feet go on its floor");
        h.succeed();
    }

    /** count adds every slot; take takes what there is; a creative player keeps theirs. */
    private static void supplies(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "supplies-test");
        p.getInventory().setItem(0, new ItemStack(Items.PAPER, 2));
        p.getInventory().setItem(5, new ItemStack(Items.PAPER, 3));
        h.assertTrue(Supplies.count(p, Items.PAPER) == 5 && Supplies.has(p, Items.PAPER, 5) && !Supplies.has(p, Items.PAPER, 6),
                "Five sheets in two stacks");
        h.assertTrue(Supplies.take(p, Items.PAPER, 4) == 4 && Supplies.count(p, Items.PAPER) == 1, "Four taken, one left");
        h.assertTrue(Supplies.take(p, Items.PAPER, 3) == 1 && Supplies.count(p, Items.PAPER) == 0, "Only what is left can be taken");
        h.assertTrue(Supplies.take(p, Items.PAPER, 1) == 0, "Nothing to take: 0");

        ServerPlayer c = TestKit.player(h).name("supplies-creative").mode(GameType.CREATIVE).spawn();
        c.getInventory().setItem(0, new ItemStack(Items.PAPER, 1));
        h.assertTrue(Supplies.has(c, Items.PAPER, 10) && Supplies.take(c, Items.PAPER, 3) == 3 && Supplies.count(c, Items.PAPER) == 1,
                "A creative player spends without losing anything");
        h.succeed();
    }

    /** The mob last hurt counts first; with no blows, a mob hunting them; a cow they slapped does not. */
    private static void currentFoe(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerPlayer p = TestKit.player(h, "foe-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3), 100, 100);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(2, 1, 2), 100, 100);
        h.assertTrue(CurrentFoe.of(p, 16, 100) == null && !CurrentFoe.inFight(p, 100), "No fight yet");
        Spells.strike(p, cow, 1f);
        h.assertTrue(CurrentFoe.of(p, 16, 100) == null, "A cow they hit is no foe");
        h.assertTrue(CurrentFoe.inFight(p, 100), "But they did hit something");
        cow.setTarget(p);
        h.assertTrue(CurrentFoe.of(p, 16, 100) == cow, "A mob hunting them is a foe");
        Spells.strike(p, husk, 1f);
        h.assertTrue(CurrentFoe.of(p, 16, 100) == husk, "The one they last hurt comes first");
        h.assertTrue(CurrentFoe.of(p, 1.5, 100) == null, "Out of range: none");
        h.succeed();
    }

    /** A lure draws the mob that hunts its owner, and lets go of it when it ends. */
    private static void lure(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "lure-test");
        ServerLevel sl = h.getLevel();
        Mob hunter = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3), 100, 100);
        Mob bystander = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2), 100, 100);
        hunter.setTarget(p);
        Mob made = Lure.of(EntityTypes.HUSK).health(10).lasts(60).radius(8).group("fool_test_lure", 1)
                .spawn(p, sl, h.absoluteVec(new Vec3(0.5, 1, 1.5)), 0f);
        h.assertTrue(made != null && Lure.isLure(made) && Construct.isBuilt(made), "The lure stands");
        h.assertTrue(made.isNoAi() && made.hasEffect(MobEffects.INVISIBILITY), "It stands still and its body cannot be seen");
        h.assertTrue(Taunt.targetOf(hunter) == made && Lure.drawn(made).contains(hunter), "The mob that hunted its owner goes after it");
        h.assertFalse(Taunt.isTaunted(bystander), "A mob that was not after them is left alone");
        Construct.end(made);
        h.assertFalse(Lure.isLure(made), "Ended: no longer a lure");
        h.assertFalse(Taunt.isTaunted(hunter), "Its taunt is let go");
        h.succeed();
    }

    /** A volley of paper daggers flies at the attacker and hurts it. */
    private static void paperDaggers(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerPlayer p = TestKit.player(h, "daggers-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 5), 100, 100);
        FoolPaperDaggers.volley(p, h.getLevel(), husk, 2);
        h.runAfterDelay(30, () -> {
            h.assertTrue(husk.getHealth() <= 100 - FoolPaperDaggers.DAMAGE + .01, "At least one dagger struck");
            h.succeed();
        });
    }

    /** An air bullet strikes the foe. */
    private static void airBullet(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerPlayer p = TestKit.player(h, "air-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 5), 100, 100);
        h.assertTrue(FoolAirBullet.shoot(p, h.getLevel(), husk), "There is a clear line, so it fires");
        h.runAfterDelay(20, () -> {
            h.assertTrue(TestKit.near(husk.getHealth(), 100 - FoolAirBullet.DAMAGE, .3), "It struck once, for its damage less a husk's armor (" + husk.getHealth() + ")");
            h.succeed();
        });
    }

    /** Burning, they step out of a fire further off, put out and unburnable; the fire beside them is no jump. */
    private static void flamingJump(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerPlayer p = TestKit.player(h, "jump-test");
        ServerLevel sl = h.getLevel();
        BlockPos besidePos = new BlockPos(3, 1, 0);
        TestKit.setBlock(h, besidePos, Blocks.CAMPFIRE.defaultBlockState());
        Vec3 beside = h.absoluteVec(new Vec3(3.5, 1.5, 0.5));
        Vec3 first = FoolFlamingJump.pickFlame(p, sl);
        h.assertTrue(first == null || !near(first, beside, .01), "A fire within " + FoolFlamingJump.MIN_DISTANCE + " blocks is not jumped to");

        TestKit.setBlock(h, new BlockPos(9, 1, 0), Blocks.CAMPFIRE.defaultBlockState());
        Vec3 there = FoolFlamingJump.pickFlame(p, sl);
        h.assertTrue(there != null, "A fire further off is found");
        p.setRemainingFireTicks(100);
        h.assertTrue(FoolFlamingJump.jump(p, sl, there), "They jump");
        h.assertTrue(near(p.position(), there, .05), "They stand in that fire");
        h.assertTrue(FireSpots.isFlame(sl.getBlockState(BlockPos.containing(p.position()))), "It is a flame they stand in");
        h.assertTrue(!p.isOnFire() && p.hasEffect(MobEffects.FIRE_RESISTANCE), "Put out and unburnable for a while");
        h.succeed();
    }

    /** At low health with a mob after them, a copy appears and the mob goes after it; when it ends, the mob is let go. */
    private static void illusion(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "illusion-test");
        ServerLevel sl = h.getLevel();
        Mob hunter = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 4), 100, 100);
        hunter.setTarget(p);
        h.assertFalse(FoolIllusion.low(p), "Full health is not low");
        p.setHealth(p.getMaxHealth() * FoolIllusion.HEALTH_SHARE - 1);
        h.assertTrue(FoolIllusion.low(p) && FoolIllusion.hunted(p, sl), "Low, and hunted");
        Mob copy = FoolIllusion.appear(p, sl);
        h.assertTrue(copy != null && Lure.isLure(copy), "The copy appears");
        h.assertTrue(copy.distanceTo(p) <= FoolIllusion.DISTANCE + 1, "Beside them");
        h.assertTrue(Taunt.targetOf(hunter) == copy, "The mob goes after the copy");
        Construct.end(copy);
        h.assertFalse(Taunt.isTaunted(hunter), "When it is gone, the mob is let go");
        h.succeed();
    }
}
