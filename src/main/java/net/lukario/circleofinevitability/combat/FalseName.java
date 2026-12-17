package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.network.CFalseNamePacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Another name over a player's head, seen by everyone near them (themselves too, in third person), for a while.
 * Only the drawn name tag changes: chat, the tab list, death messages and the server keep the real name, so nothing
 * that reads getName() is fooled. Sent to whoever tracks the player at that moment; someone who walks up later sees the
 * real name. Drawn by client/ClientFalseName.
 *
 *   FalseName.show(player, "Gehrman Sparrow", 20 * 5);           // five seconds under another name
 *   FalseName.show(player, FalseName.someoneElse(player, ALIASES), 20 * 5);   // another player's name, or an alias
 *   FalseName.clear(player);                                    // their own name again, now
 *
 * The Fool's Losing Yourself uses it; anything that disguises, possesses or replaces someone can too.
 */
public final class FalseName {

    private FalseName() {}

    /** Everyone who sees 'player' now reads 'name' over their head for 'ticks'. */
    public static void show(ServerPlayer player, String name, int ticks) {
        PacketHandler.sendToTrackingAndSelf(new CFalseNamePacket(player.getId(), name, Math.max(1, ticks)), player);
    }

    /** Their own name again, now, for everyone who sees them. */
    public static void clear(ServerPlayer player) {
        PacketHandler.sendToTrackingAndSelf(new CFalseNamePacket(player.getId(), "", 0), player);
    }

    /**
     * A name that is not theirs: another player's on the same server (picked at random), or, when they are alone, one
     * of 'fallback' (null or empty: their own name spelt backwards).
     */
    public static String someoneElse(ServerPlayer player, String[] fallback) {
        List<String> others = new ArrayList<>();
        UUID self = player.getUUID();
        if (player.level().getServer() != null)
            for (ServerPlayer other : player.level().getServer().getPlayerList().getPlayers())
                if (!other.getUUID().equals(self)) others.add(other.getName().getString());
        var random = player.getRandom();
        if (!others.isEmpty() && (fallback == null || fallback.length == 0 || random.nextBoolean()))
            return others.get(random.nextInt(others.size()));
        if (fallback != null && fallback.length > 0) return fallback[random.nextInt(fallback.length)];
        return new StringBuilder(player.getName().getString()).reverse().toString();
    }
}
