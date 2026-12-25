package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Real-server checks for part 4 of The Last Hourglass: HourglassRot, Entropy, One Way for enemies, and the Ash Desert. A test's
 * player never ticks, so each test names its holder (HourglassHolders.look) and spreads its own ash, on its own few blocks.
 * Run with -PonlyTests=last_hourglass_rot, _entropy, _one_way or _ash.
 */
public final class LastHourglassEntropyGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_rot_give", () -> LastHourglassEntropyGameTests::rotGive);
        FUNCTIONS.register("last_hourglass_entropy_once", () -> LastHourglassEntropyGameTests::entropyOnce);
        FUNCTIONS.register("last_hourglass_entropy_reach", () -> LastHourglassEntropyGameTests::entropyReach);
        FUNCTIONS.register("last_hourglass_entropy_adds_up", () -> LastHourglassEntropyGameTests::entropyAddsUp);
        FUNCTIONS.register("last_hourglass_one_way_foe", () -> LastHourglassEntropyGameTests::oneWayFoe);
        FUNCTIONS.register("last_hourglass_one_way_spares", () -> LastHourglassEntropyGameTests::oneWaySpares);
        FUNCTIONS.register("last_hourglass_one_way_yields", () -> LastHourglassEntropyGameTests::oneWayYields);
        FUNCTIONS.register("last_hourglass_ash_due", () -> LastHourglassEntropyGameTests::ashDue);
        FUNCTIONS.register("last_hourglass_ash_ground", () -> LastHourglassEntropyGameTests::ashGround);
        FUNCTIONS.register("last_hourglass_ash_powers", () -> LastHourglassEntropyGameTests::ashPowers);
        FUNCTIONS.register("last_hourglass_ash_block_turn", () -> LastHourglassEntropyGameTests::blockTurn);
    }
    private LastHourglassEntropyGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    /** Reaches everything in a test and nothing next door. */
    private static final double SMALL = 2.5;

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer holder(GameTestHelper h, Hold hold, int mode, Vec3 at) {
        ServerPlayer p = TestKit.player(h, "entropy-test", at);
        if (hold != Hold.INVENTORY) UniquenessTestKit.give(p, U, hold, mode);
        else p.getInventory().setItem(20, new ItemStack(U.item()));                  // in the bag, not in the hand's own slot
        HourglassHolders.look(p);
        h.addCleanup(ok -> HourglassHolders.drop(p));
        return p;
    }

    private static ServerPlayer holder(GameTestHelper h, Hold hold) {
        return holder(h, hold, LastHourglass.SEALED, new Vec3(1.5, 1, 0.5));
    }

    /** A plain creature that stays what it is. Pillagers are foes and rot like anything alive (a husk rots twice as fast). */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, BlockPos at, float max, float health) {
        T mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        return mob;
    }

    private static Mob foe(GameTestHelper h, BlockPos at) {
        return mob(h, EntityTypes.PILLAGER, at, 100, 100);
    }

    private static void strikes(Mob striker, LivingEntity victim) {
        ServerLevel sl = (ServerLevel) victim.level();
        victim.invulnerableTime = 0;
        victim.hurtServer(sl, sl.damageSources().mobAttack(striker), 1f);
    }

    private static void casts(Mob mob) {
        ServerLevel sl = (ServerLevel) mob.level();
        Casts.mobCast(mob, sl, Casts.madeUpFor(mob, sl, PathwayAbilities.of(SecondLaw.PATHWAY).getFirst(), false));
    }

    private static boolean has(LivingEntity one, double rot) {
        return TestKit.near(Rot.of(one), rot, 0.01);
    }

    // =========================
    // HourglassRot
    // =========================

    /** All of it held, half from the inventory, half again for a boss, nothing for who is no foe or without the glass. */
    private static void rotGive(GameTestHelper h) {
        ServerPlayer held = holder(h, Hold.HAND), carried = holder(h, Hold.INVENTORY), without = holder(h, Hold.NONE);
        BlockPos at = new BlockPos(1, 1, 1);
        Mob one = foe(h, at), two = foe(h, at), three = foe(h, at), boss = mob(h, EntityTypes.PILLAGER, at, 500, 500);
        Mob cow = mob(h, EntityTypes.COW, at, 100, 100);
        h.assertTrue(TestKit.near(HourglassRot.give(held, one, 10), 10, 0.01) && has(one, 10), "Held: " + Rot.of(one));
        h.assertTrue(TestKit.near(HourglassRot.give(carried, two, 10), 5, 0.01) && has(two, 5), "Carried: " + Rot.of(two));
        h.assertTrue(HourglassRot.give(without, three, 10) == 0 && has(three, 0), "No hourglass, no Rot");
        HourglassRot.give(held, boss, 10);
        h.assertTrue(has(boss, 5), "A boss half: " + Rot.of(boss));
        h.assertTrue(HourglassRot.give(held, cow, 10) == 0 && has(cow, 0), "A cow is no foe");
        h.assertTrue(HourglassRot.give(held, held, 10) == 0 && HourglassRot.give(held, null, 10) == 0, "Nor is the holder");
        h.succeed();
    }

    // =========================
    // Entropy
    // =========================

    /** A cast and the blow it lands are one act, the next one counts again, and thorns are none. */
    private static void entropyOnce(GameTestHelper h) {
        holder(h, Hold.HAND);
        Mob foe = foe(h, new BlockPos(1, 1, 1)), cow = mob(h, EntityTypes.COW, new BlockPos(2, 1, 1), 100, 100);
        casts(foe);
        h.assertTrue(has(foe, HourglassTuning.ENTROPY_ROT), "A cast: " + Rot.of(foe));
        strikes(foe, cow);
        strikes(foe, cow);
        h.assertTrue(has(foe, HourglassTuning.ENTROPY_ROT), "Its blows are the same act: " + Rot.of(foe));
        strikes(cow, foe);
        h.assertTrue(has(cow, 0), "A cow may do what it likes");
        h.runAfterDelay(HourglassTuning.ENTROPY_ONCE_IN + 2, () -> {
            float before = Rot.of(foe);
            cow.invulnerableTime = 0;
            cow.hurtServer(h.getLevel(), h.getLevel().damageSources().thorns(foe), 1f);
            h.assertTrue(has(foe, before), "Thorns are no blow");
            strikes(foe, cow);
            h.assertTrue(has(foe, before + HourglassTuning.ENTROPY_ROT), "A blow of its own: " + Rot.of(foe));
            h.succeed();
        });
    }

    /** Half from the inventory, nothing further off or when nobody holds it. */
    private static void entropyReach(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.INVENTORY);
        Mob near = foe(h, new BlockPos(1, 1, 1)), far = foe(h, new BlockPos(1, 1, 2)), cow = mob(h, EntityTypes.COW, new BlockPos(2, 1, 1), 100, 100);
        double range = HourglassTuning.ENTROPY_RANGE;
        HourglassTuning.ENTROPY_RANGE = 1.2;
        try {
            strikes(near, cow);
            strikes(far, cow);
            h.assertTrue(has(near, HourglassTuning.ENTROPY_ROT * HourglassTuning.CARRIED_POWER), "Carried: " + Rot.of(near));
            h.assertTrue(has(far, 0), "Too far: " + Rot.of(far));
            HourglassTuning.ENTROPY_RANGE = SMALL;
            p.getInventory().clearContent();
            HourglassHolders.look(p);
            strikes(far, cow);
            h.assertTrue(has(far, 0), "Nobody has it any more: " + Rot.of(far));
        } finally {
            HourglassTuning.ENTROPY_RANGE = range;
        }
        h.succeed();
    }

    /** A God of Decay's own Entropy (1 within 64 blocks) goes on beside the hourglass's: 3 near them, 1 further off. */
    private static void entropyAddsUp(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND);
        SoulCore.setPathway(p, SecondLaw.PATHWAY);
        SoulCore.setSequence(p, 0);
        h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
        Mob near = foe(h, new BlockPos(1, 1, 1)), far = foe(h, new BlockPos(1, 1, 2)), cow = mob(h, EntityTypes.COW, new BlockPos(2, 1, 1), 100, 100);
        double range = HourglassTuning.ENTROPY_RANGE;
        HourglassTuning.ENTROPY_RANGE = 1.2;
        try {
            strikes(near, cow);
            strikes(far, cow);
        } finally {
            HourglassTuning.ENTROPY_RANGE = range;
        }
        h.assertTrue(has(near, 3), "Both: " + Rot.of(near));
        h.assertTrue(has(far, 1), "The Pathway's alone: " + Rot.of(far));
        h.succeed();
    }

    // =========================
    // One Way
    // =========================

    /** A foe near them does not heal, is not purified or cleansed, and no totem saves it. Out of reach all of it works. */
    private static void oneWayFoe(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND);
        BlockPos at = new BlockPos(1, 1, 1);
        Mob foe = mob(h, EntityTypes.PILLAGER, at, 100, 50), totem = foe(h, at);
        double range = HourglassTuning.ONE_WAY_RANGE;
        HourglassTuning.ONE_WAY_RANGE = SMALL;
        try {
            Rot.addExactly(foe, null, 30);
            foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400));
            OneWay.check(foe);
            foe.heal(20);
            h.assertTrue(TestKit.near(foe.getHealth(), 50), "It does not heal: " + foe.getHealth());
            foe.setHealth(90);
            OneWay.check(foe);
            h.assertTrue(TestKit.near(foe.getHealth(), 50), "Not by any other way: " + foe.getHealth());
            Rot.purify(foe, null);
            h.assertTrue(has(foe, 30), "It is not purified: " + Rot.of(foe));
            foe.removeEffect(MobEffects.WEAKNESS);
            h.assertTrue(foe.hasEffect(MobEffects.WEAKNESS), "It is not cleansed");
            totem.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            Spells.strike(p, totem, 100000);
            h.assertTrue(!totem.isAlive(), "No totem");
            Vec3 away = foe.position().add(0, SMALL + 1, 0);
            foe.setPos(away.x, away.y, away.z);
            h.assertTrue(!HourglassOneWay.isHeld(foe), "Out of reach");
            foe.removeEffect(MobEffects.WEAKNESS);
            h.assertTrue(!foe.hasEffect(MobEffects.WEAKNESS), "There it can be cleansed");
            foe.heal(20);
            h.assertTrue(foe.getHealth() > 60, "And heals: " + foe.getHealth());
        } finally {
            HourglassTuning.ONE_WAY_RANGE = range;
        }
        h.succeed();
    }

    /** Nobody but foes: not the holder, a cow or a tamed wolf. Half the reach from the inventory, and none without it. */
    private static void oneWaySpares(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND);
        Mob cow = mob(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 20), near = foe(h, new BlockPos(1, 1, 1)), far = foe(h, new BlockPos(1, 1, 2));
        var wolf = mob(h, EntityTypes.WOLF, new BlockPos(1, 1, 1), 40, 20);
        wolf.tame(p);
        double range = HourglassTuning.ONE_WAY_RANGE;
        HourglassTuning.ONE_WAY_RANGE = SMALL;
        try {
            h.assertTrue(HourglassOneWay.isHeld(near) && HourglassOneWay.isHeld(far), "Held: both foes");
            h.assertTrue(!HourglassOneWay.isHeld(p) && !HourglassOneWay.isHeld(cow) && !HourglassOneWay.isHeld(wolf), "Nobody else");
            cow.heal(10);
            wolf.setHealth(20);
            wolf.heal(10);
            h.assertTrue(TestKit.near(cow.getHealth(), 30) && TestKit.near(wolf.getHealth(), 30), "They heal: " + cow.getHealth() + ", " + wolf.getHealth());
            ItemStack glass = p.getMainHandItem().copy();
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.getInventory().setItem(20, glass);
            HourglassHolders.look(p);
            h.assertTrue(HourglassOneWay.isHeld(near) && !HourglassOneWay.isHeld(far), "Carried: half as far");
            p.getInventory().setItem(20, ItemStack.EMPTY);
            HourglassHolders.look(p);
            h.assertTrue(!HourglassOneWay.isHeld(near), "Put away: nobody");
        } finally {
            HourglassTuning.ONE_WAY_RANGE = range;
        }
        h.succeed();
    }

    /** The hourglass counts as Sequence 1, whoever holds it: a 5 cannot cleanse a foe here, a 0 can. */
    private static void oneWayYields(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND);
        BlockPos at = new BlockPos(1, 1, 1);
        Mob foe = foe(h, at), five = foe(h, at), zero = foe(h, at);
        h.assertTrue(BeyonderMobs.make(five, SecondLaw.PATHWAY, 5) && BeyonderMobs.make(zero, SecondLaw.PATHWAY, 0), "Two Beyonders");
        Rot.addExactly(foe, null, 60);
        double range = HourglassTuning.ONE_WAY_RANGE;
        HourglassTuning.ONE_WAY_RANGE = SMALL;
        try {
            Rot.purify(foe, five);
            h.assertTrue(has(foe, 60), "Not by a 5: " + Rot.of(foe));
            Rot.purify(foe, zero);
            h.assertTrue(has(foe, 60 - Rot.PURIFIED), "By a 0: " + Rot.of(foe));
            SoulCore.setPathway(p, SecondLaw.PATHWAY);
            SoulCore.setSequence(p, 0);
            h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
            Rot.purify(foe, zero);
            h.assertTrue(has(foe, 60 - Rot.PURIFIED), "Not past a holder of Sequence 0: " + Rot.of(foe));
        } finally {
            HourglassTuning.ONE_WAY_RANGE = range;
        }
        h.succeed();
    }

    // =========================
    // Ash Desert
    // =========================

    /** From Noon on, unsealed and in hand. */
    private static void ashDue(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED, new Vec3(1.5, 1, 1.5));
        ItemStack glass = p.getMainHandItem();
        Hours.skip(p, 1);
        h.assertTrue(!AshDesert.isDue(p), "Not in the Morning");
        Hours.skip(p, Hours.Hour.NOON.start());
        h.assertTrue(AshDesert.isDue(p), "At Noon");
        U.setMode(glass, LastHourglass.SEALED);
        h.assertTrue(!AshDesert.isDue(p), "Never sealed");
        U.setMode(glass, LastHourglass.UNSEALED);
        AshDesert.open(p, 1);
        h.assertTrue(AshDesert.isOpen(p), "Open");
        LastHourglass.end(p, LastHourglass.End.SEALED);
        h.assertTrue(!AshDesert.isOpen(p), "Sealing ends it");
        h.succeed();
    }

    /**
     * Nine places on planks: natural ground turns with the plant or snow on it, an ore, planks, and ground under a sapling do
     * not. A foe on the ash rots, one beside it does not. Once nobody holds it, every block is exactly what it was.
     */
    private static void ashGround(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.OAK_PLANKS.defaultBlockState());
        ground(h, 0, 0, Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS);
        ground(h, 1, 0, Blocks.GRASS_BLOCK, Blocks.POPPY);
        ground(h, 2, 0, Blocks.SAND, null);
        ground(h, 0, 1, Blocks.STONE, null);
        ground(h, 1, 1, Blocks.COARSE_DIRT, Blocks.SNOW);
        ground(h, 2, 1, Blocks.DIAMOND_ORE, null);
        ground(h, 0, 2, Blocks.OAK_PLANKS, null);
        ground(h, 1, 2, Blocks.TUFF, null);
        ground(h, 2, 2, Blocks.GRASS_BLOCK, Blocks.OAK_SAPLING);
        Map<BlockPos, BlockState> before = new HashMap<>();
        for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) for (int z = 0; z < 3; z++) {
            BlockPos pos = h.absolutePos(new BlockPos(x, y, z));
            before.put(pos, sl.getBlockState(pos));
        }
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED, new Vec3(1.5, 2, 1.5));
        Mob on = foe(h, new BlockPos(0, 2, 1)), beside = foe(h, new BlockPos(0, 2, 2));
        int back = HourglassTuning.ASH_BACK;
        HourglassTuning.ASH_BACK = 20;
        try {
            AshDesert.Field field = AshDesert.open(p, 1.5);
            for (int i = 0; i < 3; i++) AshDesert.spread(field);
            for (int[] ash : new int[][]{{0, 0}, {1, 0}, {2, 0}, {0, 1}, {1, 1}, {1, 2}})
                h.assertTrue(AshDesert.isAsh(sl, h.absolutePos(new BlockPos(ash[0], 1, ash[1]))), "Ash at " + ash[0] + ", " + ash[1]);
            for (int[] bare : new int[][]{{0, 0}, {1, 0}, {1, 1}})
                h.assertTrue(sl.getBlockState(h.absolutePos(new BlockPos(bare[0], 2, bare[1]))).isAir(), "Bare at " + bare[0] + ", " + bare[1]);
            for (int[] left : new int[][]{{2, 1}, {0, 2}, {2, 2}}) for (int y = 1; y < 3; y++) {
                BlockPos pos = h.absolutePos(new BlockPos(left[0], y, left[1]));
                h.assertTrue(sl.getBlockState(pos) == before.get(pos), "Left alone at " + left[0] + ", " + y + ", " + left[1]);
            }
            AshDesert.second(field);
            h.assertTrue(has(on, HourglassTuning.ASH_ROT) && has(beside, 0), "It rots who stands on it: " + Rot.of(on) + ", " + Rot.of(beside));
        } finally {
            HourglassTuning.ASH_BACK = back;
        }
        AshDesert.close(p);
        h.runAfterDelay(60, () -> {
            before.forEach((pos, state) -> h.assertTrue(sl.getBlockState(pos) == state,
                    "It is " + sl.getBlockState(pos).getBlock() + " and was " + state.getBlock()));
            h.succeed();
        });
    }

    private static void ground(GameTestHelper h, int x, int z, Block ground, Block on) {
        TestKit.setBlock(h, new BlockPos(x, 1, z), ground.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(x, 2, z), on == null ? Blocks.AIR.defaultBlockState() : on.defaultBlockState());
    }

    /** Whoever burns and what burns goes out after three seconds, and an enemy's field wears. */
    private static void ashPowers(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED, new Vec3(1.5, 1, 1.5));
        Mob foe = foe(h, new BlockPos(1, 1, 1));
        TestKit.setBlock(h, new BlockPos(0, 0, 0), Blocks.OAK_PLANKS.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(0, 1, 0), Blocks.FIRE.defaultBlockState());
        BlockPos fire = h.absolutePos(new BlockPos(0, 1, 0));
        foe.igniteForSeconds(60);
        Zone.at(foe.position(), 1).lasts(400).open(foe, h.getLevel(), "last_hourglass_ash_test");
        AshDesert.Field field = AshDesert.open(p, SMALL);
        AshDesert.second(field);
        int left = Zone.ticksLeft(foe, "last_hourglass_ash_test");
        h.assertTrue(left > 0 && left <= 380, "Its field wears: " + left);
        h.assertTrue(foe.isOnFire() && h.getLevel().getBlockState(fire).is(Blocks.FIRE), "Not at once");
        AshDesert.second(field);
        AshDesert.second(field);
        h.assertTrue(!foe.isOnFire() && !h.getLevel().getBlockState(fire).is(Blocks.FIRE), "Both have gone out");
        AshDesert.close(p);
        h.succeed();
    }

    /** BlockAging.turn and keep: a plant comes back with its ground, whichever goes first, and what would fall is left alone. */
    private static void blockTurn(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos ground = h.absolutePos(new BlockPos(1, 1, 1)), plant = ground.above(), sand = h.absolutePos(new BlockPos(0, 2, 0));
        BlockState air = Blocks.AIR.defaultBlockState(), tuff = Blocks.TUFF.defaultBlockState();
        ground(h, 1, 1, Blocks.GRASS_BLOCK, Blocks.POPPY);
        h.assertTrue(BlockAging.turn(null, sl, plant, air, 20) && BlockAging.turn(null, sl, ground, tuff, 200), "Both turn");
        h.assertFalse(BlockAging.turn(null, sl, ground, tuff, 200), "It is tuff already");
        h.assertTrue(BlockAging.original(sl, ground) == Blocks.GRASS_BLOCK.defaultBlockState(), "It knows what it was");
        h.assertTrue(BlockAging.restore(sl, plant), "The plant comes back");
        h.assertTrue(sl.getBlockState(plant).is(Blocks.POPPY) && sl.getBlockState(ground).is(Blocks.GRASS_BLOCK), "And its ground with it");
        TestKit.setBlock(h, new BlockPos(0, 1, 0), air);
        TestKit.setBlock(h, new BlockPos(0, 2, 0), Blocks.STONE.defaultBlockState());
        sl.setBlock(sand, Blocks.SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertFalse(BlockAging.turn(null, sl, sand, tuff, 20), "Sand over nothing would fall when it comes back");
        sl.setBlock(sand, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.assertTrue(BlockAging.turn(null, sl, ground, tuff, 20) && BlockAging.keep(sl, ground, 100), "Turned and held");
        h.assertFalse(BlockAging.keep(sl, sand, 100), "There is nothing to hold here");
        h.runAfterDelay(60, () -> {
            h.assertTrue(BlockAging.isAged(sl, ground), "It is still held");
            BlockAging.restore(sl, ground);
            h.assertTrue(sl.getBlockState(ground).is(Blocks.GRASS_BLOCK), "And grass again");
            h.succeed();
        });
    }
}
