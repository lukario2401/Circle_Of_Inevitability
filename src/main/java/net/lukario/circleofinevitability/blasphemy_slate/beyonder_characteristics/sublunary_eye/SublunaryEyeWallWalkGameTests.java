package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Walking through blocks in the complete Shadow Form (SublunaryEyeDimension, status/WallWalk).
 * Registered through SublunaryEyeGameTests.FUNCTIONS. Run: ./gradlew runGameTestServer -PsublunaryEyeTests
 * Each test also needs its JSON in data/circle_of_inevitability/test_instance/ (copy observer_phase.json).
 */
final class SublunaryEyeWallWalkGameTests {

    private SublunaryEyeWallWalkGameTests() {}

    /** Called once from SublunaryEyeGameTests' static block. */
    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("observer_wall_walk_shadow", () -> SublunaryEyeWallWalkGameTests::shadow);
        functions.register("observer_wall_walk_blocks", () -> SublunaryEyeWallWalkGameTests::blocks);
    }

    private static AbilityWheel.Result dimension(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return SublunaryEye.DIMENSION.cast(p, SublunaryEye.DIMENSION.entry(key));
    }

    /** Phased in the complete Shadow Form (Dimensional Shadow, 2) walls give way; leaving either ends it. */
    private static void shadow(GameTestHelper h) {
        ServerPlayer p = SublunaryEyeGameTests.player(h, 2);
        h.addCleanup(ok -> WallWalk.stop(p));
        h.assertTrue(dimension(p, "shadow_form") == AbilityWheel.Result.DONE && !WallWalk.isOn(p), "The form alone: walls hold");
        h.assertTrue(dimension(p, "phase") == AbilityWheel.Result.DONE && WallWalk.isOn(p)
                && SublunaryEyeDimension.WALL_WALK.equals(WallWalk.source(p)), "Phased in the complete form: walls give way");
        h.assertTrue(dimension(p, "phase") == AbilityWheel.Result.FREE && !Phase.isPhased(p) && !WallWalk.isOn(p),
                "Out of the Phase: walls hold again");
        h.assertTrue(dimension(p, "phase") == AbilityWheel.Result.DONE && WallWalk.isOn(p), "Phased again");
        Form.end(p);
        h.assertTrue(!WallWalk.isOn(p), "The form ends: walls hold again");

        ServerPlayer visitor = SublunaryEyeGameTests.player(h, 4);
        h.addCleanup(ok -> WallWalk.stop(visitor));
        h.assertTrue(dimension(visitor, "shadow_form") == AbilityWheel.Result.DONE
                && dimension(visitor, "phase") == AbilityWheel.Result.DONE && !WallWalk.isOn(visitor),
                "The incomplete form (Visitor, 4) does not pass walls");
        h.succeed();
    }

    /**
     * The walk itself: inside blocks it flies through (flight lent, nothing smothers); in the open on lent flight it
     * comes down safely; when the walk ends inside blocks it is put out beside them. Never below the world.
     */
    private static void blocks(GameTestHelper h) {
        ServerPlayer p = SublunaryEyeGameTests.player(h, 9);
        h.addCleanup(ok -> WallWalk.stop(p));
        BlockPos feet = new BlockPos(1, 1, 1);
        Vec3 stood = p.position();
        h.setBlock(feet, Blocks.STONE);
        h.setBlock(feet.above(), Blocks.STONE);
        h.assertTrue(WallWalk.insideBlocks(p) && !p.getAbilities().mayfly, "Standing in stone, with no flight of its own");

        WallWalk.start(p, "observer_test_walk");
        WallWalk.tick(p);
        h.assertTrue(p.noPhysics && p.getAbilities().flying && !p.isInWall(), "Inside: it flies through and nothing smothers it");

        h.setBlock(feet, Blocks.AIR);
        h.setBlock(feet.above(), Blocks.AIR);
        WallWalk.tick(p);
        h.assertTrue(!p.noPhysics && !p.getAbilities().mayfly && FallGuard.isProtected(p),
                "Out in the open the lent flight is taken back, and the fall is safe");

        h.setBlock(feet, Blocks.STONE);
        h.setBlock(feet.above(), Blocks.STONE);
        WallWalk.tick(p);
        FallGuard.remove(p);
        WallWalk.stop(p);
        h.assertTrue(!WallWalk.isOn(p) && !WallWalk.insideBlocks(p), "Put out of the stone when the walk ends");
        h.assertTrue(p.position().distanceTo(stood) <= 1.01, "Right beside it: " + p.position().subtract(stood));
        h.assertTrue(!p.getAbilities().mayfly && FallGuard.isProtected(p), "Its lent flight is gone, the fall is safe");

        WallWalk.start(p, "observer_test_walk");
        p.getAbilities().flying = true;
        p.setPos(p.getX(), h.getLevel().getMinY() - 6, p.getZ());
        WallWalk.tick(p);
        h.assertTrue(p.getY() >= h.getLevel().getMinY(), "Never below the world: " + p.getY());
        h.succeed();
    }
}
