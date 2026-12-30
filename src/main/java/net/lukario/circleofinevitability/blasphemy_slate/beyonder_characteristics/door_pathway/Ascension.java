package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Somebody becomes the Door: for one minute every door, hatch, gate and lid in every world swings open, and all seals are half as strong. */
final class Ascension {

    static final int LASTS = 1200, AROUND = 12, HIGH = 5;
    static final float HALF = .5f;
    /** In ticks of the server. */
    private static int until;

    private Ascension() {}

    static void init() {
        Digestion.addListener((player, sequence) -> { if (sequence == 0 && DoorPathway.PATHWAY.equals(SoulCore.getPathway(player))) begins(player, player.level()); });
        Root.addDurationScale((one, restriction) -> isNow(one.level().getServer()) ? HALF : 1);
    }

    static boolean isNow(MinecraftServer server) { return until > 0 && server != null && server.getTickCount() < until; }

    static void begins(ServerPlayer player, ServerLevel sl) {
        until = sl.getServer().getTickCount() + LASTS;
        FormsFx.ascension(Eyes.all(sl), player, Space.tag("ascension", player));
        for (ServerPlayer one : sl.getServer().getPlayerList().getPlayers()) one.sendOverlayMessage(Component.literal("Somewhere somebody has become the Door. Everything stands open."));
    }

    static void tick(MinecraftServer server) {
        if (!isNow(server)) {
            until = 0;
            return;
        }
        if (server.getTickCount() % 10 == 0) for (ServerPlayer one : server.getPlayerList().getPlayers()) Everything.around(one.level(), one.blockPosition(), AROUND, HIGH, true);
    }

    static void stops() { until = 0; }
}
