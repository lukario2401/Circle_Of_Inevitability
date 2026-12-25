package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import io.netty.buffer.Unpooled;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.network.SUniquenessKeyPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for KeyHold (R held and let go) and the packet that brings it. Run with -PonlyTests=fate_spindle_key_hold_*
 * (the Fate Spindle was the first to hold R).
 */
public final class KeyHoldGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_key_hold_press_and_release", () -> KeyHoldGameTests::pressAndRelease);
        FUNCTIONS.register("fate_spindle_key_hold_repeats", () -> KeyHoldGameTests::repeats);
        FUNCTIONS.register("fate_spindle_key_hold_late_packets", () -> KeyHoldGameTests::latePackets);
        FUNCTIONS.register("fate_spindle_key_hold_forgotten", () -> KeyHoldGameTests::forgotten);
        FUNCTIONS.register("fate_spindle_key_hold_packet", () -> KeyHoldGameTests::packet);
    }

    private KeyHoldGameTests() {}

    /** Who let go, and after how many ticks. */
    private record Heard(ServerPlayer player, int ticks) {}

    private static final List<Heard> HEARD = new ArrayList<>();
    private static boolean listening;

    private static ServerPlayer player(GameTestHelper h, String name) {
        if (!listening) {
            listening = true;
            KeyHold.onRelease((player, ticks) -> HEARD.add(new Heard(player, ticks)));
        }
        ServerPlayer p = TestKit.player(h, name);
        h.addCleanup(ok -> HEARD.removeIf(one -> one.player == p));
        return p;
    }

    private static List<Integer> heard(ServerPlayer p) {
        return HEARD.stream().filter(one -> one.player == p).map(Heard::ticks).toList();
    }

    /** Down, counted by the server's clock, up: told once, with how long it was. */
    private static void pressAndRelease(GameTestHelper h) {
        ServerPlayer p = player(h, "key-hold-test");
        h.assertTrue(!KeyHold.isDown(p) && KeyHold.ticksHeld(p) == 0 && !KeyHold.isDown(null), "Nothing is held to begin with");
        KeyHold.pressed(p);
        h.assertTrue(KeyHold.isDown(p) && KeyHold.ticksHeld(p) == 0 && !KeyHold.repeats(p), "Down at once, for no time yet");
        h.runAfterDelay(12, () -> {
            h.assertTrue(KeyHold.isDown(p) && KeyHold.ticksHeld(p) >= 12, "It counts by itself (" + KeyHold.ticksHeld(p) + ")");
            int held = KeyHold.ticksHeld(p);
            h.assertTrue(KeyHold.released(p) && !KeyHold.isDown(p) && KeyHold.ticksHeld(p) == 0, "Up again");
            h.assertTrue(heard(p).equals(List.of(held)), "Told once, with the ticks (" + heard(p) + ")");
            KeyHold.pressed(p);
            KeyHold.released(p);
            h.assertTrue(heard(p).equals(List.of(held, 0)), "A tap within one tick is a hold of none");
            h.succeed();
        });
    }

    /** The keyboard's own repeat neither starts the count again nor looks like a new press. */
    private static void repeats(GameTestHelper h) {
        ServerPlayer p = player(h, "key-hold-test");
        KeyHold.pressed(p);
        h.runAfterDelay(6, () -> {
            KeyHold.pressed(p);
            h.assertTrue(KeyHold.repeats(p) && KeyHold.ticksHeld(p) >= 6, "A repeat, and the first press still counts");
            KeyHold.released(p);
            KeyHold.pressed(p);
            h.assertTrue(!KeyHold.repeats(p) && KeyHold.ticksHeld(p) == 0, "After a release it is a new press");
            KeyHold.released(p);
            h.succeed();
        });
    }

    /** A release without a press, twice, or from the dead: nothing happens and nobody is told. */
    private static void latePackets(GameTestHelper h) {
        ServerPlayer p = player(h, "key-hold-test");
        h.assertTrue(!KeyHold.released(p) && heard(p).isEmpty(), "Let go of nothing");
        KeyHold.pressed(p);
        h.assertTrue(KeyHold.released(p) && !KeyHold.released(p) && heard(p).size() == 1, "Only the first release counts");
        p.setHealth(0);
        KeyHold.pressed(p);
        h.assertTrue(!KeyHold.isDown(p), "The dead hold no key");
        p.setHealth(p.getMaxHealth());
        h.succeed();
    }

    /** Death and logging out forget a hold without a word. */
    private static void forgotten(GameTestHelper h) {
        ServerPlayer dies = player(h, "key-hold-dies"), leaves = player(h, "key-hold-leaves");
        KeyHold.pressed(dies);
        KeyHold.pressed(leaves);
        dies.kill(h.getLevel());
        h.assertTrue(!KeyHold.isDown(dies), "A death lets go of it");
        h.getLevel().getServer().getPlayerList().remove(leaves);
        h.assertTrue(!KeyHold.isDown(leaves), "So does leaving");
        KeyHold.released(dies);
        KeyHold.released(leaves);
        h.assertTrue(heard(dies).isEmpty() && heard(leaves).isEmpty(), "And nobody is told, not even when the client says so later");
        h.succeed();
    }

    /** What travels: a press with and without sneak, and the release, told apart. */
    private static void packet(GameTestHelper h) {
        SUniquenessKeyPacket plain = sent(new SUniquenessKeyPacket(false)), sneak = sent(new SUniquenessKeyPacket(true)), up = sent(SUniquenessKeyPacket.letGo());
        h.assertTrue(!plain.isUp() && !plain.isSneak(), "R");
        h.assertTrue(!sneak.isUp() && sneak.isSneak(), "Sneak + R");
        h.assertTrue(up.isUp(), "Let go");
        h.succeed();
    }

    private static SUniquenessKeyPacket sent(SUniquenessKeyPacket packet) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buffer);
        return new SUniquenessKeyPacket(buffer);
    }
}
