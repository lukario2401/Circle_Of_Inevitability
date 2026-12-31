package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Moonless;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Somebody becomes Darkness: it is night in every world for one minute, and for the next eight nights there is no moon. */
final class DarknessAscension {

    static final int LASTS = 1200, NIGHTS = 8;
    /** In ticks of the server. */
    private static int until;

    private DarknessAscension() {}

    static void init() { Digestion.addListener((player, sequence) -> { if (sequence == 0 && DarknessPathway.PATHWAY.equals(SoulCore.getPathway(player))) begins(player, player.level()); }); }

    static boolean isNow(MinecraftServer server) { return until > 0 && server.getTickCount() < until; }

    static void begins(ServerPlayer player, ServerLevel sl) {
        until = sl.getServer().getTickCount() + LASTS;
        FormsFx.ascension(Eyes.all(sl), player, DarknessPathway.tag("ascension", player));
        for (ServerLevel level : sl.getServer().getAllLevels()) Nocturnality.forceNight(level, player.position(), 1e8, LASTS);
        Moonless.forNights(sl.getServer(), NIGHTS);
        for (ServerPlayer one : sl.getServer().getPlayerList().getPlayers()) one.sendOverlayMessage(Component.literal("Somewhere somebody has become Darkness. The moon goes out."));
    }

    static void stops() { until = 0; }
}
