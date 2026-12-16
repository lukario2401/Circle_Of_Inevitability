package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Real-server checks for the Door's teleport (DoorTeleport, DoorTeleportPlaces, DoorTeleportCoordinates). They are
 * registered on DoorGameTests.FUNCTIONS (door_teleport_*), so -PdoorTests runs them with the rest of the Door's.
 */
public final class DoorTeleportGameTests {

    private DoorTeleportGameTests() {}

    // =========================
    // Helpers
    // =========================

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "door-teleport-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        p.setYRot(-90f);                                        // facing +x (east)
        p.setXRot(0f);
        DoorTeleport.rested(p);
        DoorTeleportPlaces.clear(p);
        h.addCleanup(ok -> h.getLevel().getServer().getPlayerList().remove(p));
        return p;
    }

    /** A strip of stone floor from x = -2 to 14 (z -2 to 4) with three blocks of air over it. */
    private static void floor(GameTestHelper h) {
        for (int x = -2; x <= 14; x++)
            for (int z = -2; z <= 4; z++)
                for (int y = 0; y <= 3; y++) set(h, new BlockPos(x, y, z), y == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }

    private static void set(GameTestHelper h, BlockPos relative, BlockState state) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(relative);
        BlockState before = level.getBlockState(pos);
        level.setBlock(pos, state, 3);
        h.addCleanup(ok -> level.setBlock(pos, before, 3));
    }

    // =========================
    // Tests
    // =========================

    /** Typed coordinates: absolute, relative, a column, another dimension, names and mistakes. */
    static void coordinates(GameTestHelper h) {
        Vec3 here = new Vec3(10.5, 64, -20.5);
        var a = DoorTeleportCoordinates.parse("120 64 -300", here);
        h.assertTrue(!a.isError() && a.x() == 120.5 && a.y() == 64 && a.z() == -299.5 && a.dimension() == null,
                "x y z lands in the middle of the block, feet at y: " + a);
        var b = DoorTeleportCoordinates.parse("~ ~10 ~-5", here);
        h.assertTrue(b.x() == 10.5 && b.y() == 74 && b.z() == -25.5, "~ is relative: " + b);
        var c = DoorTeleportCoordinates.parse("100, -40", here);
        h.assertTrue(c.surface() && c.x() == 100.5 && c.z() == -39.5, "x z is the top of the ground there: " + c);
        var d = DoorTeleportCoordinates.parse("the nether 8 70 8", here);
        h.assertTrue("minecraft:the_nether".equals(d.dimension()) && d.y() == 70, "another dimension: " + d);
        var e = DoorTeleportCoordinates.parse("end", here);
        h.assertTrue(e.sameSpotElsewhere() && "minecraft:the_end".equals(e.dimension()), "a dimension alone: " + e);
        h.assertTrue(DoorTeleportCoordinates.parse("Mine", here).isName(), "a word is a name");
        h.assertTrue(DoorTeleportCoordinates.parse("1 2 3 4", here).isError(), "four numbers are a mistake");
        h.assertTrue(DoorTeleportCoordinates.parse("nether hello 5", here).isError(), "a stray word with numbers is a mistake");
        h.assertTrue(DoorTeleportCoordinates.parse("40000000 64 0", here).isError(), "beyond the world's edge");
        Vec3 nether = DoorTeleportCoordinates.scaled(new Vec3(800, 70, -160), "ResourceKey[minecraft:dimension / minecraft:overworld]",
                "ResourceKey[minecraft:dimension / minecraft:the_nether]");
        h.assertTrue(nether.x == 100 && nether.z == -20 && nether.y == 70, "the Nether is 8 times smaller: " + nether);
        h.succeed();
    }

    /** Marked places: named, replaced by name, forgotten, Back, the limit and aiming at one. */
    static void places(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Vec3 east = p.position().add(30, 0, 0);
        h.assertTrue(DoorTeleportPlaces.mark(p, "Home", sl, east, 0f), "marks a place");
        h.assertTrue(DoorTeleportPlaces.mark(p, "  Mine  ", sl, p.position().add(0, 0, 30), 0f), "marks another");
        h.assertTrue(DoorTeleportPlaces.list(p).size() == 2 && DoorTeleportPlaces.named(p, "mine") != null, "names are trimmed and matched without case");
        DoorTeleportPlaces.mark(p, "home", sl, east.add(1, 0, 0), 0f);
        h.assertTrue(DoorTeleportPlaces.list(p).size() == 2 && DoorTeleportPlaces.named(p, "Home").at().x == east.x + 1,
                "the same name moves the place");
        h.assertTrue(DoorTeleportPlaces.aimed(p, DoorTeleport.MARK_AIM) != null
                && DoorTeleportPlaces.aimed(p, DoorTeleport.MARK_AIM).name().equalsIgnoreCase("home"), "aimed at the one to the east");
        h.assertTrue(DoorTeleportPlaces.forget(p, "Mine") != null && DoorTeleportPlaces.list(p).size() == 1, "forgets by name");
        DoorTeleportPlaces.setBack(p, sl, p.position(), 12f);
        h.assertTrue(DoorTeleportPlaces.back(p) != null && DoorTeleportPlaces.back(p).isIn(sl), "Back is kept");
        for (int i = 0; i < DoorTeleportPlaces.MAX; i++) DoorTeleportPlaces.mark(p, "", sl, p.position(), 0f);
        h.assertTrue(DoorTeleportPlaces.list(p).size() == DoorTeleportPlaces.MAX, "fills up to the limit");
        h.assertTrue(!DoorTeleportPlaces.mark(p, "One too many", sl, p.position(), 0f), "no more than the limit");
        h.assertTrue(DoorTeleportPlaces.dimensionName("ResourceKey[minecraft:dimension / minecraft:the_nether]").equals("Nether"),
                "dimension names read well");
        h.succeed();
    }

    /** The shared helper: at once, ignoring roots, no ground snap, and never inside a block. */
    static void to(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Vec3 target = h.absoluteVec(new Vec3(8.5, 2.5, 1.5));                 // in the air, a block and a half up
        Root.apply(p, 100, RootRestriction.TELEPORT);
        h.assertTrue(DoorTeleport.to(p, sl, target, false), "goes");
        h.assertTrue(p.position().distanceTo(target) < 0.01, "exactly there, even rooted and in the air: " + p.position());
        set(h, new BlockPos(4, 1, 1), Blocks.STONE.defaultBlockState());
        set(h, new BlockPos(4, 2, 1), Blocks.STONE.defaultBlockState());
        Vec3 inRock = h.absoluteVec(new Vec3(4.5, 1, 1.5));
        h.assertTrue(DoorTeleport.to(p, sl, inRock, false), "goes next to a wall it was aimed into");
        h.assertTrue(sl.noCollision(p, p.getBoundingBox()) && p.position().distanceTo(inRock) <= DoorTeleport.SEARCH + 1.5,
                "never inside the wall: " + p.position());
        h.succeed();
    }

    /** A landing is never in lava, and a Door aimed at water opens on top of it. */
    static void safeLanding(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        set(h, new BlockPos(8, 1, 1), Blocks.LAVA.defaultBlockState());
        Vec3 lava = h.absoluteVec(new Vec3(8.5, 1, 1.5));
        Vec3 landing = DoorTeleport.safeLanding(p, sl, lava, true);
        h.assertTrue(landing != null && !BlockPos.containing(landing).equals(BlockPos.containing(lava)), "moved off the lava: " + landing);
        h.assertTrue(DoorTeleport.safe(sl, landing), "and the spot is safe");
        for (int x = 10; x <= 12; x++) for (int z = 0; z <= 2; z++) set(h, new BlockPos(x, 0, z), Blocks.WATER.defaultBlockState());
        Vec3 over = h.absoluteVec(new Vec3(11.5, 3, 1.5));
        Vec3 surface = DoorTeleport.groundUnder(sl, over, 24);
        h.assertTrue(surface != null && Math.abs(surface.y - h.absoluteVec(new Vec3(0, 1, 0)).y) < 0.01,
                "on top of the water, not its bed: " + surface);
        h.succeed();
    }

    /** A Door the bearer opens: they step out there after a moment, the place they left is Back, and it rests. */
    static void go(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Vec3 start = p.position();
        Vec3 target = h.absoluteVec(new Vec3(10.5, 1, 1.5));
        h.assertTrue(DoorTeleport.go(p, sl, target, -90f, "the test spot"), "the Door opens");
        h.assertTrue(DoorTeleport.restLeft(p) > 0 && DoorTeleport.inside(p), "it rests, and they are inside");
        h.assertTrue(!DoorTeleport.go(p, sl, start, 0f, null), "no second Door while it rests");
        h.assertTrue(DoorTeleportPlaces.back(p) != null && DoorTeleportPlaces.back(p).at().distanceTo(start) < 0.01, "Back is where they left");
        h.runAfterDelay(DoorTeleportFx.ENTERED + 4, () -> {
            // Lost Coordinates may open the Door off target, so only check they came out somewhere else, with room
            h.assertTrue(p.position().distanceTo(start) > DoorTeleport.MIN_TRIP && sl.noCollision(p, p.getBoundingBox()),
                    "stepped out through the Door: " + p.position());
            DoorTeleport.rested(p);
            h.assertTrue(!DoorTeleport.go(p, sl, p.position().add(0.5, 0, 0), 0f, null), "no Door to where you already are");
            h.succeed();
        });
    }

    /** A Teleport root stops a Door the bearer opens (the shared helper ignores it: see 'to'). */
    static void rooted(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h);
        ServerLevel sl = h.getLevel();
        Vec3 start = p.position();
        Root.apply(p, 100, RootRestriction.TELEPORT);
        h.assertTrue(!DoorTeleport.go(p, sl, h.absoluteVec(new Vec3(10.5, 1, 1.5)), 0f, null), "rooted: the Door does not open");
        h.assertTrue(DoorTeleport.restLeft(p) == 0 && p.position().distanceTo(start) < 0.01, "and costs nothing");
        h.succeed();
    }
}
