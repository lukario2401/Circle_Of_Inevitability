package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Real-server checks for "You cannot stand still" (DoorStillness). Registered in DoorGameTests (door_stillness_*).
 * They drive the clock directly with DoorStillness.second(player, active, bites), one call per second.
 */
final class DoorStillnessTests {
    private DoorStillnessTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "door-still-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        h.addCleanup(ok -> {
            p.getPersistentData().remove(DoorStillness.LOST);
            DoorStillness.reset(p);
            p.discard();
        });
        return p;
    }

    private static DoorStillness.Outcome tick(ServerPlayer p) {
        return DoorStillness.second(p, true, () -> true);
    }

    /** Still for the grace: the timer appears. Moving more than MOVE_RADIUS away puts the clock back to 0. */
    static void clock(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(tick(p) == DoorStillness.Outcome.STILL, "The first second sets where they stand");
        DoorStillness.Outcome last = null;
        boolean whispered = false;
        for (int s = 1; s <= DoorStillness.GRACE_SECONDS; s++) {
            last = tick(p);
            if (last == DoorStillness.Outcome.WHISPER) whispered = true;
        }
        h.assertTrue(whispered, "A quiet warning comes before the timer");
        h.assertTrue(last == DoorStillness.Outcome.TIMER_STARTED, "After the grace the timer starts, got " + last);
        h.assertTrue(DoorStillness.stillSeconds(p) == DoorStillness.GRACE_SECONDS, "Still seconds counted");
        h.assertTrue(tick(p) == DoorStillness.Outcome.TICKING, "Then it ticks");

        p.setPos(p.getX() + DoorStillness.MOVE_RADIUS + 1, p.getY(), p.getZ());
        h.assertTrue(tick(p) == DoorStillness.Outcome.MOVED, "Walking away counts as moving");
        h.assertTrue(DoorStillness.stillSeconds(p) == 0, "Moving resets the clock");
        h.assertTrue(!DoorStillness.isLost(p), "Nobody was dropped");
        h.succeed();
    }

    /** Shuffling back and forth on the same spot, jumping and spinning are still standing still. */
    static void jiggle(GameTestHelper h) {
        ServerPlayer p = player(h);
        Vec3 start = p.position();
        tick(p);
        for (int s = 1; s <= DoorStillness.GRACE_SECONDS - 1; s++) {
            double off = (s % 2 == 0 ? 1 : -1) * (DoorStillness.MOVE_RADIUS - 0.5);
            p.setPos(start.x + off, start.y + (s % 3 == 0 ? 1.2 : 0), start.z);
            p.setYRot(s * 47f);
            tick(p);
        }
        h.assertTrue(DoorStillness.stillSeconds(p) == DoorStillness.GRACE_SECONDS - 1,
                "Shuffling within " + DoorStillness.MOVE_RADIUS + " blocks keeps counting, got " + DoorStillness.stillSeconds(p));
        h.succeed();
    }

    /** Not carried, exempt (Unshadowed helmet) or creative: the clock never runs. */
    static void inactive(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (int s = 0; s < 5; s++) tick(p);
        h.assertTrue(DoorStillness.stillSeconds(p) > 0, "Carried: it counts");
        h.assertTrue(DoorStillness.second(p, false, () -> true) == DoorStillness.Outcome.RESET, "Put away: the clock resets");
        for (int s = 0; s <= DoorStillness.GRACE_SECONDS + DoorStillness.TIMER_SECONDS + 2; s++) DoorStillness.second(p, false, () -> true);
        h.assertTrue(DoorStillness.stillSeconds(p) == 0 && !DoorStillness.isLost(p), "Inactive: never dropped");
        h.succeed();
    }

    /** At the drop, a resisted bite (partial suppression) holds the Door shut and the clock starts over. */
    static void heldShut(GameTestHelper h) {
        ServerPlayer p = player(h);
        DoorStillness.Outcome last = null;
        for (int s = 0; s <= DoorStillness.GRACE_SECONDS + DoorStillness.TIMER_SECONDS; s++) last = DoorStillness.second(p, true, () -> false);
        h.assertTrue(last == DoorStillness.Outcome.HELD_SHUT, "Resisted: held shut, got " + last);
        h.assertTrue(!DoorStillness.isLost(p) && DoorStillness.stillSeconds(p) == 0, "Not dropped; the clock starts over");
        h.succeed();
    }

    /** Still to the end: dropped just under the world, held up, an exit Door; going through it brings them back. */
    static void dropAndEscape(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerLevel level = h.getLevel();
        Vec3 origin = p.position();
        DoorStillness.Outcome last = null;
        for (int s = 0; s <= DoorStillness.GRACE_SECONDS + DoorStillness.TIMER_SECONDS; s++) last = tick(p);
        h.assertTrue(last == DoorStillness.Outcome.DROPPED, "Still to the end: dropped, got " + last);
        h.assertTrue(DoorStillness.isLost(p), "Lost between Doors");
        h.assertTrue(p.getY() < level.getMinY() && p.getY() > level.getMinY() - 10,
                "Just under the bottom of the world, at y " + p.getY() + " (min " + level.getMinY() + ")");
        h.assertTrue(p.getAbilities().flying && p.getAbilities().mayfly, "Held up: they can move with no blocks");
        Vec3 exit = DoorStillness.exitOf(p);
        double flat = Math.hypot(exit.x - p.getX(), exit.z - p.getZ());
        h.assertTrue(flat >= DoorStillness.EXIT_MIN - 0.01 && flat <= DoorStillness.EXIT_MAX + 0.01, "The exit is " + flat + " blocks away");
        h.assertTrue(DoorStillness.second(p, true, () -> true) != DoorStillness.Outcome.DROPPED, "No second drop while lost");

        DoorStillness.lostTick(p);
        h.assertTrue(DoorStillness.lostTicksLeft(p) == DoorStillness.LOST_SECONDS * 20 - 1, "The time below runs");

        p.teleportTo(exit.x, exit.y, exit.z);
        DoorStillness.lostTick(p);
        h.assertTrue(!DoorStillness.isLost(p), "Through the exit: free");
        h.assertTrue(p.position().distanceTo(origin) < 1.0, "Back where they stood, " + p.position() + " vs " + origin);
        h.assertTrue(!p.getAbilities().mayfly && !p.getAbilities().flying, "Their own (lack of) flight is back");
        for (int s = 0; s < DoorStillness.RETURN_GRACE_SECONDS; s++) tick(p);
        h.assertTrue(DoorStillness.stillSeconds(p) == 0, "A moment's peace after coming back");
        h.succeed();
    }

    /** Out of time below the world: the hold breaks, slow falling as a last chance. */
    static void holdBreaks(GameTestHelper h) {
        ServerPlayer p = player(h);
        DoorStillness.drop(p);
        h.assertTrue(DoorStillness.isLost(p), "Dropped");
        var lost = p.getPersistentData().getCompoundOrEmpty(DoorStillness.LOST);
        lost.putInt("left", 1);
        p.getPersistentData().put(DoorStillness.LOST, lost);
        DoorStillness.lostTick(p);
        h.assertTrue(!DoorStillness.isLost(p), "The hold broke");
        h.assertTrue(!p.getAbilities().flying, "No longer held up");
        h.assertTrue(p.hasEffect(MobEffects.SLOW_FALLING), "A slow fall: a last chance to open a Door");
        h.succeed();
    }

    /** Any other way back into the world (their own Door, a pearl) frees them at once. */
    static void freedOtherwise(GameTestHelper h) {
        ServerPlayer p = player(h);
        Vec3 origin = p.position();
        DoorStillness.drop(p);
        DoorStillness.lostTick(p);
        h.assertTrue(DoorStillness.isLost(p), "Still below after a quiet tick");
        p.teleportTo(origin.x + 5, origin.y, origin.z);
        DoorStillness.lostTick(p);
        h.assertTrue(!DoorStillness.isLost(p), "Back in the world by another way: free");
        h.assertTrue(!p.getAbilities().flying, "And the hold is gone");
        h.succeed();
    }
}
