package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Real-server checks for the unsealed key's hand abilities: Ambush Door (DoorAmbush), Swap Places (DoorSwap) and
 * Sharpened Memory (DoorSharpenedMemory). Registered on DoorGameTests.FUNCTIONS (door_key_*), so -PdoorTests runs them
 * with the rest of the Door's. The key form is answered by DoorAmbush.testKeyForm, so they do not need core's form
 * switch to run.
 */
public final class DoorKeyAbilitiesTests {

    private DoorKeyAbilitiesTests() {}

    // =========================
    // Helpers
    // =========================

    /** A survival player at (1.5, 1, 1.5) facing +x, in the key form unless 'keyForm' is false. */
    private static ServerPlayer player(GameTestHelper h, boolean keyForm) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "door-key-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        face(p, -90f);                                          // facing +x (east)
        DoorAmbush.rested(p);
        DoorSwap.rested(p);
        java.util.UUID id = p.getUUID();
        DoorAmbush.testKeyForm = who -> keyForm && who.getUUID().equals(id);
        h.addCleanup(ok -> {
            DoorAmbush.testKeyForm = null;
            h.getLevel().getServer().getPlayerList().remove(p);
        });
        return p;
    }

    private static void face(LivingEntity e, float yaw) {
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.setYBodyRot(yaw);
        e.setXRot(0f);
    }

    /** A creature that stands still at the relative spot, facing 'yaw'. */
    private static <T extends Mob> T still(GameTestHelper h, net.minecraft.world.entity.EntityType<T> type, double x, double z, float yaw) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        face(mob, yaw);
        return mob;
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

    /** How much health p's melee swing of 'amount' takes from 'victim'. */
    private static float swing(ServerLevel sl, ServerPlayer p, LivingEntity victim, float amount) {
        float before = victim.getHealth();
        victim.invulnerableTime = 0;
        victim.hurtServer(sl, sl.damageSources().playerAttack(p), amount);
        return before - victim.getHealth();
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.05f;
    }

    // =========================
    // Ambush Door
    // =========================

    /** You come out right at the back of the creature you look at, facing it, rested and armed. */
    static void ambushBehind(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Mob husk = still(h, EntityTypes.HUSK, 8.5, 1.5, -90f);        // faces +x, its back to you
        h.assertTrue(DoorAmbush.cast(p), "the Ambush Door opens");
        Vec3 back = husk.position().subtract(1.2, 0, 0);
        h.assertTrue(p.position().multiply(1, 0, 1).distanceTo(back.multiply(1, 0, 1)) < 0.35,
                "at its back: " + p.position() + " wanted " + back);
        h.assertTrue(sl.noCollision(p, p.getBoundingBox()), "and not inside anything");
        h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() + 90f)) < 5f, "facing its back: " + p.getYRot());
        h.assertTrue(DoorAmbush.isArmed(p), "the next blow is armed");
        h.assertTrue(DoorAmbush.restLeft(p, DoorAmbush.REST_UNTIL) > 0, "and it rests");
        h.succeed();
    }

    /** The armed blow lands double once; an ability's hit neither doubles nor spends it. */
    static void ambushDoubleBlow(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Mob plain = still(h, EntityTypes.IRON_GOLEM, 6.5, -0.5, 90f);
        Mob struck = still(h, EntityTypes.IRON_GOLEM, 6.5, 3.5, 90f);
        float normal = swing(sl, p, plain, 5f);
        DoorAmbush.armed(p, struck);
        float before = struck.getHealth();
        struck.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 3f);
        h.assertTrue(DoorAmbush.isArmed(p) && near(before - struck.getHealth(), 3f), "magic does not spend it or double");
        float doubled = swing(sl, p, struck, 5f);
        h.assertTrue(near(doubled, normal * DoorAmbush.BLOW), "doubled: " + doubled + " against " + normal);
        h.assertTrue(!DoorAmbush.isArmed(p), "and spent");
        float after = swing(sl, p, struck, 5f);
        h.assertTrue(near(after, normal), "the blow after is normal: " + after);
        h.succeed();
    }

    /** Outside the key form, rooted or resting, it does nothing and costs nothing; an armed blow out of form is lost. */
    static void ambushRefused(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, false);
        ServerLevel sl = h.getLevel();
        still(h, EntityTypes.HUSK, 8.5, 1.5, -90f);
        Vec3 start = p.position();
        h.assertTrue(!DoorAmbush.cast(p) && p.position().distanceTo(start) < 0.01, "needs the key form");
        DoorAmbush.armed(p, null);
        Mob golem = still(h, EntityTypes.IRON_GOLEM, 4.5, -0.5, 90f);
        float plain = swing(sl, p, golem, 5f);
        h.assertTrue(near(plain, 5f) && !DoorAmbush.isArmed(p), "an armed blow out of the key form is lost, not doubled");
        java.util.UUID id = p.getUUID();
        DoorAmbush.testKeyForm = who -> who.getUUID().equals(id);
        p.getPersistentData().putLong(DoorAmbush.REST_UNTIL, sl.getGameTime() + 100);
        h.assertTrue(!DoorAmbush.cast(p) && p.position().distanceTo(start) < 0.01, "not while it rests");
        DoorAmbush.rested(p);
        Root.apply(p, 100, RootRestriction.TELEPORT);
        h.assertTrue(!DoorAmbush.cast(p) && p.position().distanceTo(start) < 0.01, "not while rooted");
        h.assertTrue(DoorAmbush.restLeft(p, DoorAmbush.REST_UNTIL) == 0, "and nothing was spent");
        h.succeed();
    }

    /** With a wall right at its back it comes out at its side, or not at all: never in or past the wall. */
    static void ambushWall(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Mob husk = still(h, EntityTypes.HUSK, 8.5, 1.5, 90f);         // faces you: its back is to the east
        for (int z = -2; z <= 4; z++) for (int y = 1; y <= 3; y++) set(h, new BlockPos(9, y, z), Blocks.STONE.defaultBlockState());
        Vec3 start = p.position();
        boolean went = DoorAmbush.cast(p);
        if (went) {
            h.assertTrue(sl.noCollision(p, p.getBoundingBox()), "not inside the wall: " + p.position());
            h.assertTrue(p.getBoundingBox().maxX <= h.absoluteVec(new Vec3(9, 1, 1)).x + 1.0E-3, "not past the wall: " + p.position());
            h.assertTrue(net.lukario.circleofinevitability.combat.Spells.distanceToBody(husk, p.position()) <= DoorAmbush.CLOSE_ENOUGH,
                    "close to it");
        } else {
            h.assertTrue(p.position().distanceTo(start) < 0.01, "refused: stays where it was");
        }
        h.succeed();
    }

    // =========================
    // Swap Places
    // =========================

    /** You and the creature you look at trade places; it is slowed, you face it. */
    static void swapTrades(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, true);
        Mob husk = still(h, EntityTypes.HUSK, 9.5, 1.5, 90f);
        Vec3 mine = p.position(), theirs = husk.position();
        h.assertTrue(DoorSwap.cast(p), "Swap Places works");
        h.assertTrue(p.position().distanceTo(theirs) < 0.6, "you are where it was: " + p.position());
        h.assertTrue(husk.position().distanceTo(mine) < 0.6, "it is where you were: " + husk.position());
        h.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "it comes out muddled");
        h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() - 90f)) < 10f, "you face it (back west): " + p.getYRot());
        h.assertTrue(DoorAmbush.restLeft(p, DoorSwap.REST_UNTIL) > 0, "and it rests");
        h.succeed();
    }

    /** Not with a rooted creature, not while rooted, resting or out of the key form, and not with one at your side. */
    static void swapRefused(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, false);
        ServerLevel sl = h.getLevel();
        Mob husk = still(h, EntityTypes.HUSK, 9.5, 1.5, 90f);
        Vec3 mine = p.position(), theirs = husk.position();
        h.assertTrue(!DoorSwap.cast(p), "needs the key form");
        java.util.UUID id = p.getUUID();
        DoorAmbush.testKeyForm = who -> who.getUUID().equals(id);
        Root.apply(husk, 100, RootRestriction.TELEPORT);
        h.assertTrue(!DoorSwap.cast(p), "a rooted creature will not swap");
        Root.apply(p, 100, RootRestriction.TELEPORT);
        h.assertTrue(!DoorSwap.cast(p), "nor a rooted you");
        h.assertTrue(p.position().distanceTo(mine) < 0.01 && husk.position().distanceTo(theirs) < 0.01, "nobody moved");
        h.assertTrue(DoorAmbush.restLeft(p, DoorSwap.REST_UNTIL) == 0, "and nothing was spent");
        Mob close = still(h, EntityTypes.HUSK, 2.5, 1.5, 90f);
        h.assertTrue(DoorSwap.refusal(p, close) != null, "one right beside you is no trade");
        h.assertTrue(DoorSwap.room(p, sl, h.absoluteVec(new Vec3(5.5, 1, 1.5))) != null, "an open floor has room");
        h.succeed();
    }

    // =========================
    // Sharpened Memory
    // =========================

    /** A hit inside a sharpened cast lands MULTIPLIER times as hard; outside the key form, or outside the cast, it does not. */
    static void sharpened(GameTestHelper h) {
        floor(h);
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Mob a = still(h, EntityTypes.IRON_GOLEM, 6.5, -0.5, 90f);
        Mob b = still(h, EntityTypes.IRON_GOLEM, 6.5, 3.5, 90f);
        Mob c = still(h, EntityTypes.IRON_GOLEM, 11.5, 1.5, 90f);
        float plain = swing(sl, p, a, 5f);
        float[] inside = new float[1];
        Echo.weaker(p, DoorSharpenedMemory.sharpen(1f), () -> {
            inside[0] = swing(sl, p, b, 5f);
            return true;
        });
        h.assertTrue(near(inside[0], plain * DoorSharpenedMemory.MULTIPLIER), "sharpened: " + inside[0] + " against " + plain);
        h.assertTrue(near(DoorSharpenedMemory.sharpen(0.5f), 0.7f), "a wild cast at half strength is sharpened to 0.7");
        h.assertTrue(DoorSharpenedMemory.multiplier(p) == DoorSharpenedMemory.MULTIPLIER, "the multiplier shows in the key form");
        DoorAmbush.testKeyForm = who -> false;
        float[] out = new float[1];
        Echo.weaker(p, DoorSharpenedMemory.sharpen(1f), () -> {
            out[0] = swing(sl, p, c, 5f);
            return true;
        });
        h.assertTrue(near(out[0], plain), "out of the key form nothing is sharpened: " + out[0]);
        h.assertTrue(DoorSharpenedMemory.multiplier(p) == 1f, "and the multiplier is 1");
        h.succeed();
    }
}
