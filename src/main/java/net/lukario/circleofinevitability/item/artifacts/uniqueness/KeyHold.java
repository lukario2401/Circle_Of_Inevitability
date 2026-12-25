package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * KeyHold: whether the Uniqueness key (default R) is held down, on the server, for a power that lasts as long as the key does:
 * a note held, a bow of light drawn, a mark that grows. A press still casts exactly as it always did; this only adds that
 * the server hears when the key is let go again.
 *
 *   KeyHold.isDown(player)                         // R is down now (true already while the press itself is being cast)
 *   KeyHold.ticksHeld(player)                      // for so long, by the server's own clock (0: it is not)
 *   KeyHold.repeats(player)                        // the press being cast is only the keyboard repeating a key that is held
 *   KeyHold.onRelease((player, ticks) -> ...)      // once, in a static block: told each time a key is let go, after so many ticks
 *
 * A power that has to be held begins in its cast and hears the end:
 *
 *   static { KeyHold.onRelease((player, ticks) -> { if (isDrawing(player)) shoot(player, ticks); }); }
 *   static boolean draw(ServerPlayer player, ServerLevel sl) {
 *       if (isDrawing(player)) return CastCheck.refuseQuietly(player);      // R held sends more presses: see repeats
 *       ...
 *   }
 *
 * REPEATS: a key held for half a second sends press after press (the keyboard's own repeat), and always did. Anything that a
 * second press ends or undoes must ask repeats(player) first, or holding R would switch it on and off again.
 *
 * WHEN IT COUNTS AS LET GO: the key comes up, a screen opens, the window loses the focus, or the camera leaves the body. A quick
 * tap is a press and then a release, in that order. Death, another dimension and logging out forget a hold without telling
 * anyone (PlayerMap): what was built on it has to end by itself then, as a Performance does.
 *
 * TRUST: the client says only "pressed" and "let go". How long it was is counted here, a release of a key that is not down is
 * ignored, and so is a press by the dead. A client that never lets go holds its key for ever: nothing may get better without end.
 *
 * Only the server knows. The client's half is pollUniquenessKey in handler/ClientForgeHandler, both words travel in
 * network/SUniquenessKeyPacket. (KeyTaps is the other one: one key, a tap and a double tap.)
 * Its tests: KeyHoldGameTests. The guide with examples for all of these tools: docs/SPELL_KIT.md ("KeyHold").
 */
public final class KeyHold {

    /** Told when a player lets go of the key. */
    @FunctionalInterface
    public interface Listener {
        /** 'ticks': how long it was held (0 for a tap within one tick). */
        void letGo(ServerPlayer player, int ticks);
    }

    private static final class Hold {
        final long since;
        boolean repeats;

        Hold(long since) {
            this.since = since;
        }
    }

    private static final PlayerMap<Hold> DOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH,
            PlayerMap.Clear.CLONE, PlayerMap.Clear.DIMENSION);
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private KeyHold() {}

    // =========================
    // Asking
    // =========================

    /** True while the player holds the Uniqueness key down. */
    public static boolean isDown(@Nullable Player player) {
        return player != null && DOWN.has(player);
    }

    /** How long it has been down (0: it is not, or since this tick). */
    public static int ticksHeld(@Nullable Player player) {
        Hold hold = player == null ? null : DOWN.get(player);
        return hold == null ? 0 : (int) Math.clamp(player.level().getGameTime() - hold.since, 0, Integer.MAX_VALUE);
    }

    /** True when the last press was no new one: the key was down already, and the keyboard repeats it. */
    public static boolean repeats(@Nullable Player player) {
        Hold hold = player == null ? null : DOWN.get(player);
        return hold != null && hold.repeats;
    }

    /** Once, in a static block: this is told each time a player lets go of the key. */
    public static void onRelease(Listener listener) {
        LISTENERS.add(listener);
    }

    // =========================
    // What the client says (SUniquenessKeyPacket), and tests
    // =========================

    /** The key went down, or the keyboard repeats it. Called before the press is cast. */
    public static void pressed(ServerPlayer player) {
        if (!player.isAlive() || player.hasDisconnected()) return;
        Hold hold = DOWN.get(player);
        if (hold == null) DOWN.put(player, new Hold(player.level().getGameTime()));
        else hold.repeats = true;
    }

    /** The key is up again. False when it was not down: nobody is told. */
    public static boolean released(ServerPlayer player) {
        int ticks = ticksHeld(player);
        if (DOWN.remove(player) == null) return false;
        if (!player.isAlive()) return true;
        for (Listener listener : LISTENERS) {
            try {
                listener.letGo(player, ticks);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A listener for the Uniqueness key failed", e);
            }
        }
        return true;
    }
}
