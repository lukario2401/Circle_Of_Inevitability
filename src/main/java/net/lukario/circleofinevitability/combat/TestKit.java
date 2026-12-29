package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ready-made pieces for real-server game tests, so a test file needs no copy of its own.
 *
 *   ServerPlayer p = TestKit.player(h, "red-priest-test");            // the usual test player
 *   ServerPlayer q = TestKit.player(h).name("friend-").at(1.5, 1, 1.5).gravity().leaveOnCleanup().spawn();
 *   Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 20);
 *   TestKit.setBlock(h, new BlockPos(2, 0, 2), Blocks.STONE.defaultBlockState());   // put back when the test ends
 *   TestKit.room(h);                       // no barrier cage round the 3x3x3 structure (give the test a "padding")
 *
 * For a uniqueness (wielder, seconds of carrying, its boons and downsides) see uniqueness/UniquenessTestKit.
 */
public final class TestKit {

    private TestKit() {}

    /** The tolerance near(a, b) uses. */
    public static final double EPS = 1.0E-4;

    // =========================
    // Players
    // =========================

    /**
     * The usual test player: a real survival ServerPlayer named 'name' on the test's level, joined through a fake
     * connection, standing still in the air at (1.5, 1, 0.5) of the test, removed (discarded) when the test ends.
     */
    public static ServerPlayer player(GameTestHelper h, String name) {
        return player(h).name(name).spawn();
    }

    /** The usual test player at 'relative' (test coordinates). */
    public static ServerPlayer player(GameTestHelper h, String name, Vec3 relative) {
        return player(h).name(name).at(relative).spawn();
    }

    /** A test player to set up before spawn(): every setting starts as the usual one. */
    public static PlayerBuilder player(GameTestHelper h) {
        return new PlayerBuilder(h);
    }

    public static final class PlayerBuilder {
        private final GameTestHelper h;
        private String name = "test-player";
        private boolean randomSuffix;
        private Vec3 at = new Vec3(1.5, 1, .5);
        private boolean noGravity = true;
        private boolean clientAuthoritative;
        private boolean leaveOnCleanup;
        private GameType mode = GameType.SURVIVAL;

        private PlayerBuilder(GameTestHelper h) {
            this.h = h;
        }

        /** Its name (a game profile name: at most 16 characters). */
        public PlayerBuilder name(String name) {
            this.name = name;
            this.randomSuffix = false;
            return this;
        }

        /** Its name: 'prefix' and six random characters, for tests that make many players. */
        public PlayerBuilder namePrefix(String prefix) {
            this.name = prefix;
            this.randomSuffix = true;
            return this;
        }

        /** Where it stands, in test coordinates. */
        public PlayerBuilder at(double x, double y, double z) {
            return at(new Vec3(x, y, z));
        }

        public PlayerBuilder at(Vec3 relative) {
            this.at = relative;
            return this;
        }

        /** It falls like any player (the usual test player floats where it is put). */
        public PlayerBuilder gravity() {
            this.noGravity = false;
            return this;
        }

        /** It keeps the plain ServerPlayer's isClientAuthoritative (the usual test player answers false). */
        public PlayerBuilder clientAuthoritative() {
            this.clientAuthoritative = true;
            return this;
        }

        /** It leaves through the player list when the test ends (the usual test player is only discarded). */
        public PlayerBuilder leaveOnCleanup() {
            this.leaveOnCleanup = true;
            return this;
        }

        /** Its game mode (survival unless set). */
        public PlayerBuilder mode(GameType mode) {
            this.mode = mode;
            return this;
        }

        public ServerPlayer spawn() {
            ServerLevel level = h.getLevel();
            String full = randomSuffix ? name + java.util.UUID.randomUUID().toString().substring(0, 6) : name;
            var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), full), false);
            ServerPlayer p = clientAuthoritative
                    ? new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation())
                    : new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
                        @Override public boolean isClientAuthoritative() { return false; }
                    };
            joinAndPlace(h, p, cookie, at, mode, noGravity);
            if (leaveOnCleanup) h.addCleanup(ok -> level.getServer().getPlayerList().remove(p));
            else h.addCleanup(ok -> p.discard());
            return p;
        }
    }

    /**
     * Joins a player made by the test itself (a subclass of ServerPlayer with its own hooks) through a fake
     * connection, sets its game mode and puts it at 'relative' (floating if 'noGravity'). Its cleanup is the caller's.
     */
    public static void joinAndPlace(GameTestHelper h, ServerPlayer p, net.minecraft.server.network.CommonListenerCookie cookie,
                                    Vec3 relative, GameType mode, boolean noGravity) {
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(mode);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 abs = h.absoluteVec(relative);
        p.setPos(abs.x, abs.y, abs.z);
        p.setNoGravity(noGravity);
    }

    // =========================
    // Mobs and blocks
    // =========================

    /** A mob with no AI at 'relative' (test coordinates), discarded when the test ends. */
    public static <T extends Mob> T dummy(GameTestHelper h, EntityType<T> type, BlockPos relative) {
        T mob = h.spawn(type, relative);
        mob.setNoAi(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** As dummy(h, type, at), with 'max' maximum health of which it has 'health'. */
    public static <T extends Mob> T dummy(GameTestHelper h, EntityType<T> type, BlockPos relative, float max, float health) {
        T mob = dummy(h, type, relative);
        health(mob, max, health);
        return mob;
    }

    /** Sets a mob's maximum health and its health now. */
    public static void health(Mob mob, float max, float health) {
        var attribute = mob.getAttribute(Attributes.MAX_HEALTH);
        if (attribute != null) attribute.setBaseValue(max);
        mob.setHealth(health);
    }

    /** Sets a block at 'relative' (test coordinates) and puts the old one back when the test ends. */
    public static void setBlock(GameTestHelper h, BlockPos relative, BlockState state) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(relative);
        BlockState before = level.getBlockState(pos);
        level.setBlockAndUpdate(pos, state);
        h.addCleanup(ok -> level.setBlockAndUpdate(pos, before));
    }

    /**
     * Takes down the barrier cage the test server builds round a test's structure (its walls and roof), for a test
     * that needs more room than the structure: mobs a few blocks off, a leap backwards, a line of sight out. Give its
     * test instance a "padding" (blocks of room on every side, and of distance from the tests beside it) as large as
     * the room it uses. The test area is cleared when the test ends.
     */
    public static void room(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        AABB bounds = h.getBounds();
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ).offset(-1, -1, -1);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(min, max))
            if (level.getBlockState(pos).is(Blocks.BARRIER)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }

    /**
     * Keeps the world 'radius' blocks round the test ticking. The server only ticks the chunk or two its structure is in: a
     * creature further off stands still for ever, unless another test happens to be there.
     */
    public static void ticking(GameTestHelper h, int radius) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO);
        net.minecraft.world.level.ChunkPos.rangeClosed(net.minecraft.world.level.ChunkPos.containing(at), (radius + 15) / 16 + 1)
                .forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true));       // (let go of when the batch ends)
    }

    /** True when a and b differ by less than EPS. */
    public static boolean near(double a, double b) {
        return Math.abs(a - b) < EPS;
    }

    /** True when a and b differ by less than 'eps'. */
    public static boolean near(double a, double b, double eps) {
        return Math.abs(a - b) < eps;
    }
}
