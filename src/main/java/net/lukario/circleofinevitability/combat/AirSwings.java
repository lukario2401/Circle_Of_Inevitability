package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A left click at nothing. Only the client sees it (LeftClickEmpty) and it tells the server (network/SDemandClickPacket). Once, in an init:
 *
 *   AirSwings.on(player -> ...);        // on the server, for every swing that hits neither a block nor somebody
 */
public final class AirSwings {

    private static final List<Consumer<ServerPlayer>> LISTENERS = new CopyOnWriteArrayList<>();

    private AirSwings() {}

    public static void on(Consumer<ServerPlayer> listener) { LISTENERS.add(listener); }

    /** This player has just struck at the air. */
    public static void swung(ServerPlayer player) {
        if (player.isAlive() && !player.isSpectator()) for (Consumer<ServerPlayer> listener : LISTENERS) listener.accept(player);
    }
}
