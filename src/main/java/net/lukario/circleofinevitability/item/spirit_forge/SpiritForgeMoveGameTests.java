package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Spirit Forge, part 3: the signature moves (SignatureMoves). Run with -PonlyTests=spirit_forge_move_*. Nothing ticks a test player, so an awake
 * weapon drains nothing between two looks and what is gone is what the move took; only the dash ticks them, to be carried along.
 */
public final class SpiritForgeMoveGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        add("table_sane", SpiritForgeMoveGameTests::tableSane);
        add("refusals", SpiritForgeMoveGameTests::refusals);
        add("cooldown", SpiritForgeMoveGameTests::cooldown);
        add("creative", SpiritForgeMoveGameTests::creative);
        add("drops_blow", SpiritForgeMoveGameTests::dropsBlow);
        add("shadow_step", SpiritForgeMoveGameTests::shadowStep);
        add("shadow_step_walled", SpiritForgeMoveGameTests::shadowStepWalled);
        add("crescent", SpiritForgeMoveGameTests::crescent);
        add("crescent_wall", SpiritForgeMoveGameTests::crescentWall);
        add("thousand_points", SpiritForgeMoveGameTests::thousandPoints);
        add("star_ring", SpiritForgeMoveGameTests::starRing);
        add("severing_line", SpiritForgeMoveGameTests::severingLine);
        add("severing_wall", SpiritForgeMoveGameTests::severingWall);
        add("reaping", SpiritForgeMoveGameTests::reaping);
        add("lance", SpiritForgeMoveGameTests::lance);
        add("lance_swap", SpiritForgeMoveGameTests::lanceSwap);
    }

    private SpiritForgeMoveGameTests() {}

    private static void add(String name, Consumer<GameTestHelper> test) { FUNCTIONS.register("spirit_forge_move_" + name, () -> test); }

    // =========================
    // Helpers
    // =========================

    /** Somebody of Sequence 1 with a full bar at the middle of the test, looking along +z, this weapon in hand. */
    private static ServerPlayer wielder(GameTestHelper h, WeaponType type, int sequence, boolean awake) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h).namePrefix("mover-").at(1.5, 1, 1.5).spawn();
        SoulCore.setSequence(p, 1);
        p.setYRot(0);
        p.setYHeadRot(0);
        p.setXRot(0);
        hold(p, type, sequence, awake);
        p.doTick();                                 // the weapon's damage and reach are theirs from now on
        fill(p);
        return p;
    }

    private static ItemStack hold(ServerPlayer p, WeaponType type, int sequence, boolean awake) {
        ItemStack stack = SpiritWeapons.make(type, sequence, Quality.SOUND, null, Hilt.LEATHER, "");
        SpiritWeapons.setAwake(stack, awake);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    /** Ring of Stars: everybody around is hit, once by each ring, and the set keeps its nine. */
    private static void starRing(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SHURIKEN, 5, true);
        Mob front = cow(h, p, 0, 3), back = cow(h, p, 0, -3), side = cow(h, p, 3, 0);
        h.assertTrue(SignatureMoves.cast(p), "It is cast");
        h.runAfterDelay(30, () -> {
            for (Mob one : new Mob[]{front, back, side}) near(h, lost(one), full(WeaponType.SHURIKEN) * Shurikens.RING_SHARE * 2, "Both rings");
            near(h, spent(p), SignatureMoves.cost(5), "Paid once, by the cast");
            h.assertTrue(Shurikens.left(p.getMainHandItem(), h.getLevel().getGameTime()) == Shurikens.SIZE, "The set is untouched");
            h.succeed();
        });
    }

    /** A cow (no armor) that stands still, looking at them. */
    private static Mob cow(GameTestHelper h, ServerPlayer p, double right, double ahead) {
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2), 1000, 1000);
        cow.setNoGravity(true);
        cow.setPos(p.getX() - right, p.getY(), p.getZ() + ahead);
        turn(cow, 180);
        return cow;
    }

    private static void turn(Mob one, float yaw) { one.setYRot(yaw); one.setYBodyRot(yaw); one.setYHeadRot(yaw); }

    private static void fill(ServerPlayer p) { SoulCore.setSpiritualityQuietly(p, Beyonder.maxSpirituality(p)); }

    private static float spent(ServerPlayer p) { return Beyonder.maxSpirituality(p) - SoulCore.getSpirituality(p); }

    private static float lost(Mob one) { return one.getMaxHealth() - one.getHealth(); }

    /** A full awake hit of a Sequence 5 weapon. */
    private static float full(WeaponType type) { return (IngotTier.of(5).asleep() + IngotTier.of(5).spirit()) * type.damage(); }

    private static void near(GameTestHelper h, double is, double should, String what) {
        h.assertTrue(TestKit.near(is, should, .05 + Math.abs(should) * .002), what + ": " + is + ", not " + should);
    }

    /** Stone across the way, its near side at z = 5 of the test: 3.5 blocks before them. */
    private static void wall(GameTestHelper h) {
        for (int x = -1; x <= 3; x++) for (int y = 0; y <= 4; y++) TestKit.setBlock(h, new BlockPos(x, y, 5), Blocks.STONE.defaultBlockState());
    }

    private static void paid(GameTestHelper h, ServerPlayer p) {
        near(h, spent(p), Beyonder.maxSpirituality(5) * .1, "A tenth of the ingot's bar, whatever it hits");
    }

    // =========================
    // The cast
    // =========================

    private static void tableSane(GameTestHelper h) {
        Set<String> swings = new HashSet<>();
        for (WeaponType type : WeaponType.values()) {
            SignatureMoves.Move move = SignatureMoves.MOVES.get(type);
            h.assertTrue(move != null && swings.add(move.swing()) && move.ticks() > 0 && move.busy() > 0, type + " has a move with a swing of its own");
            h.assertTrue(move.busy() <= move.ticks() && move.busy() < SignatureMoves.COOLDOWN_TICKS, type + ": the hands are free before its swing is over");
        }
        h.succeed();
    }

    private static void refusals(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SWORD, 5, false);
        h.assertTrue(!SignatureMoves.cast(p) && spent(p) == 0, "Asleep: nothing, for nothing");
        hold(p, WeaponType.SWORD, 6, true);
        h.assertTrue(!SignatureMoves.cast(p) && spent(p) == 0, "An ingot of Sequence 6 has no move");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!SignatureMoves.cast(p), "An empty hand has none");
        for (WeaponType type : new WeaponType[]{WeaponType.DAGGER, WeaponType.RAPIER}) {
            hold(p, type, 5, true);
            h.assertTrue(!SignatureMoves.cast(p) && spent(p) == 0, type + " needs somebody to aim at");
        }
        ItemStack sword = hold(p, WeaponType.SWORD, 5, true);
        Silence.apply(p, 100);
        h.assertTrue(!SignatureMoves.cast(p) && spent(p) == 0, "Silenced");
        Silence.lift(p);
        float little = SignatureMoves.cost(5) - 1;
        SoulCore.setSpiritualityQuietly(p, little);
        h.assertTrue(!SignatureMoves.cast(p) && SoulCore.getSpirituality(p) == little && SpiritWeapons.awake(sword), "Too little: it stays theirs, and the weapon awake");
        fill(p);
        h.assertTrue(SignatureMoves.cast(p), "None of that began the cooldown");
        paid(h, p);
        h.succeed();
    }

    private static void cooldown(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SCYTHE, 5, true);
        h.assertTrue(SignatureMoves.cast(p) && SignatureMoves.busy(p), "It swings with nobody near");
        h.assertTrue(!SignatureMoves.cast(p), "One at a time");
        h.runAfterDelay(25, () -> {
            h.assertTrue(!SignatureMoves.busy(p), "The hands are free");
            h.assertTrue(!SignatureMoves.cast(p), "Not again so soon");
            paid(h, p);
        });
        h.runAfterDelay(SignatureMoves.COOLDOWN_TICKS + 2, () -> {
            h.assertTrue(SignatureMoves.cast(p), "After 8 seconds");
            h.succeed();
        });
    }

    private static void creative(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SWORD, 0, true);
        p.setGameMode(GameType.CREATIVE);
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(SignatureMoves.cast(p) && SoulCore.getSpirituality(p) == before, "In creative it takes nothing");
        h.succeed();
    }

    private static void dropsBlow(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SCYTHE, 5, true);
        Mob cow = cow(h, p, 0, 2);
        AirSwings.swung(p);
        h.runAfterDelay(30, () -> {
            p.attack(cow);
            h.assertTrue(AttackChains.pending(p) && AttackChains.step(p) == 1, "A blow is on its way");
        });
        h.runAfterDelay(32, () -> {
            h.assertTrue(SignatureMoves.cast(p) && !AttackChains.pending(p), "The move takes its place");
            p.attack(cow);
            h.assertTrue(!AttackChains.pending(p), "And no click counts meanwhile");
        });
        h.runAfterDelay(43, () -> h.assertTrue(lost(cow) == 0, "It never lands: " + lost(cow)));
        h.runAfterDelay(53, () -> {
            near(h, lost(cow), full(WeaponType.SCYTHE) * 1.25, "Only the move did");
            AirSwings.swung(p);
            h.assertTrue(AttackChains.pending(p) && AttackChains.step(p) == 0, "The chain begins anew: " + AttackChains.step(p));
            h.succeed();
        });
    }

    // =========================
    // Each move
    // =========================

    private static void shadowStep(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.DAGGER, 5, true);
        Mob cow = cow(h, p, 0, 6);
        Vec3 from = p.position();
        h.assertTrue(SignatureMoves.cast(p) && p.position().equals(from), "Not at once");
        h.runAfterDelay(6, () -> {
            Vec3 off = p.position().subtract(cow.position());
            h.assertTrue(off.z > .9 && off.z < 1.8 && Math.abs(off.x) < .2, "At its back: " + off);
            h.assertTrue(p.getLookAngle().z < -.8, "Looking at it: " + p.getLookAngle());
            h.assertTrue(lost(cow) == 0, "The step itself does not hurt");
            paid(h, p);
            turn(cow, 0);                                                    // it turns round: still the step's hit
            SpiritWeapons.strikeFree(p, cow, p.getMainHandItem(), 1);
            near(h, lost(cow), full(WeaponType.DAGGER) * 1.5, "The next hit is from behind");
            SpiritWeapons.strikeFree(p, cow, p.getMainHandItem(), 1);
            near(h, lost(cow), full(WeaponType.DAGGER) * 2.5, "Only that one");
            paid(h, p);
            h.succeed();
        });
    }

    private static void shadowStepWalled(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.DAGGER, 5, true);
        Mob cow = cow(h, p, 0, 5);                                            // in a cell of stone, open to them alone
        for (int x = -1; x <= 3; x++) for (int y = -2; y <= 4; y++) for (int z = 5; z <= 8; z++) {
            if (x == 1 && (y == 1 || y == 2) && z <= 6) continue;
            TestKit.setBlock(h, new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
        }
        h.assertTrue(!SignatureMoves.cast(p) && spent(p) == 0, "No room behind it: refused, for nothing");
        h.succeed();
    }

    private static void crescent(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SWORD, 5, true);
        Mob close = cow(h, p, 0, 3), far = cow(h, p, 0, 8), edge = cow(h, p, 1.5, 5), beside = cow(h, p, 2.4, 5), behind = cow(h, p, 0, -2), beyond = cow(h, p, 0, 13);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(4, () -> h.assertTrue(lost(close) == 0, "Not yet"));
        h.runAfterDelay(10, () -> h.assertTrue(lost(close) > 0 && lost(far) == 0, "It flies"));
        h.runAfterDelay(20, () -> {
            for (Mob one : new Mob[]{close, far, edge}) near(h, lost(one), full(WeaponType.SWORD) * 1.5, "Each once, half again");
            h.assertTrue(lost(beside) == 0 && lost(behind) == 0 && lost(beyond) == 0, "Nobody beside, behind or beyond");
            paid(h, p);
            h.succeed();
        });
    }

    private static void crescentWall(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SWORD, 5, true);
        wall(h);
        Mob before = cow(h, p, 0, 2), after = cow(h, p, 0, 6);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(20, () -> {
            h.assertTrue(lost(before) > 0 && lost(after) == 0, "It ends at the wall");
            h.succeed();
        });
    }

    private static void thousandPoints(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.RAPIER, 5, true);
        Mob cow = cow(h, p, 0, 3), beside = cow(h, p, 1.2, 3);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(6, () -> {
            near(h, lost(cow), full(WeaponType.RAPIER) * .9, "Two thrusts so far");
            h.assertTrue(cow.hasEffect(MobEffects.SLOWNESS), "It is slowed");
        });
        h.runAfterDelay(16, () -> {
            near(h, lost(cow), full(WeaponType.RAPIER) * 2.7, "All five");
            h.assertTrue(lost(beside) == 0, "Into one target");
            paid(h, p);
            h.succeed();
        });
    }

    private static void severingLine(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.KATANA, 5, true);
        Mob on = cow(h, p, 0, 4), near = cow(h, p, 1.3, 6), far = cow(h, p, 3, 4), behind = cow(h, p, 0, -3);
        Vec3 from = p.position();
        h.onEachTick(() -> { if (p.isAlive() && !p.isRemoved()) p.doTick(); });             // nothing ticks a player without a connection
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(9, () -> {
            double way = p.getZ() - from.z;
            h.assertTrue(way > 7 && way < 9.5, "Eight blocks on: " + way);
            h.assertTrue(lost(on) == 0, "The cut comes after");
        });
        h.runAfterDelay(15, () -> {
            near(h, lost(on), full(WeaponType.KATANA) * 1.5, "On the line");
            near(h, lost(near), full(WeaponType.KATANA) * 1.5, "Close to it");
            h.assertTrue(lost(far) == 0 && lost(behind) == 0, "Nobody else");
            h.assertTrue(p.fallDistance == 0, "And no fall");
            h.succeed();
        });
    }

    private static void severingWall(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.KATANA, 5, true);
        wall(h);
        Mob after = cow(h, p, 0, 6);
        double side = h.absoluteVec(new Vec3(1.5, 1, 5)).z;
        h.onEachTick(() -> { if (p.isAlive() && !p.isRemoved()) p.doTick(); });
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(15, () -> {
            h.assertTrue(p.getZ() < side && p.getZ() > side - 1.2, "It stops before the wall: " + (side - p.getZ()));
            h.assertTrue(lost(after) == 0, "And cuts nobody behind it");
            h.succeed();
        });
    }

    private static void reaping(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SCYTHE, 5, true);
        TestKit.ticking(h, 12);
        Mob pulled = cow(h, p, 0, 5.5), heavy = cow(h, p, 0, -5.5), away = cow(h, p, 9, 0);
        for (Mob one : new Mob[]{pulled, heavy, away}) {                      // only a body with a mind of its own is carried by its speed
            one.setNoAi(false);
            one.goalSelector.removeAllGoals(goal -> true);
        }
        heavy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(13, () -> {
            h.assertTrue(pulled.distanceTo(p) < 2.8, "Drawn in: " + pulled.distanceTo(p));
            h.assertTrue(heavy.distanceTo(p) > 5 && away.distanceTo(p) > 8, "Not what nothing moves, nor what is too far");
            h.assertTrue(lost(pulled) == 0, "Then the sweep");
        });
        h.runAfterDelay(17, () -> {
            near(h, lost(pulled), full(WeaponType.SCYTHE) * 1.25, "Swept");
            h.assertTrue(lost(heavy) == 0 && lost(away) == 0, "Out of reach of it");
            paid(h, p);
            h.succeed();
        });
    }

    private static void lance(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SPEAR, 5, true);
        Mob close = cow(h, p, 0, 4), far = cow(h, p, 0, 12), beside = cow(h, p, 2.5, 6);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(10, () -> {
            near(h, lost(close), full(WeaponType.SPEAR) * 1.2, "On the way out");
            h.assertTrue(SignatureMoves.lanceAway(p), "It is gone");
            AirSwings.swung(p);
            p.attack(beside);
            h.assertTrue(!AttackChains.pending(p) && lost(beside) == 0, "An empty hand does not stab");
        });
        h.runAfterDelay(18, () -> {
            AirSwings.swung(p);
            h.assertTrue(SignatureMoves.lanceAway(p) && !AttackChains.pending(p), "Nor later, until it is back");
        });
        h.runAfterDelay(34, () -> {
            h.assertTrue(!SignatureMoves.lanceAway(p) && SpiritWeapons.isForged(p.getMainHandItem()), "Back in the hand");
            near(h, lost(close), full(WeaponType.SPEAR) * 2, "Once each way");
            near(h, lost(far), full(WeaponType.SPEAR) * 2, "Through the first one");
            h.assertTrue(lost(beside) == 0, "Nobody beside its way");
            paid(h, p);
            AirSwings.swung(p);
            h.assertTrue(AttackChains.pending(p), "And it stabs again");
            h.succeed();
        });
    }

    private static void lanceSwap(GameTestHelper h) {
        ServerPlayer p = wielder(h, WeaponType.SPEAR, 5, true);
        Mob far = cow(h, p, 0, 14);
        h.assertTrue(SignatureMoves.cast(p), "Cast");
        h.runAfterDelay(8, () -> {
            h.assertTrue(SignatureMoves.lanceAway(p), "It flies");
            hold(p, WeaponType.SWORD, 5, true);
            AirSwings.swung(p);
            h.assertTrue(AttackChains.pending(p), "Another weapon is there to be used at once");
        });
        h.runAfterDelay(10, () -> h.assertTrue(!SignatureMoves.lanceAway(p), "The lance is gone"));
        h.runAfterDelay(30, () -> {
            h.assertTrue(lost(far) == 0, "It hits nobody any more");
            h.succeed();
        });
    }
}
