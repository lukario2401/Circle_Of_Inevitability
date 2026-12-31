package net.lukario.circleofinevitability.combat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

import java.util.UUID;

/**
 * Moonless: nights without a moon. While they last Spells.isFullMoonNight is false everywhere (rituals, werewolves, whatever else asks it), also after a
 * restart. The moon in the sky is the game's own and is still drawn.
 *
 *   Moonless.forNights(server, 8);        Moonless.is(server)        Moonless.ends(server);
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Moonless {

    private static final String BOOK = "moonless";
    private static final UUID WORLD = new UUID(0, 0);

    private Moonless() {}

    private static void until(MinecraftServer server, long time) {
        CompoundTag note = new CompoundTag();
        if (time > 0) note.putLong("until", time);
        OwnerNotes.put(server, BOOK, WORLD, note);
    }

    /** A longer time that runs already stays. */
    public static void forNights(MinecraftServer server, int nights) {
        long time = server.overworld().getGameTime() + 24000L * nights;
        if (time > OwnerNotes.of(server, BOOK, WORLD).getLongOr("until", 0)) until(server, time);
    }

    public static boolean is(MinecraftServer server) { return OwnerNotes.of(server, BOOK, WORLD).getLongOr("until", 0) > server.overworld().getGameTime(); }

    public static void ends(MinecraftServer server) { until(server, 0); }
}
