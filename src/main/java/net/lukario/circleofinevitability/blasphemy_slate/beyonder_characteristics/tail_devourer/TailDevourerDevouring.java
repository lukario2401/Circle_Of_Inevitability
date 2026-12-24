package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 7, The Vortex (2) and what Chaos Gastric Juices erases (1).
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerDevouring implements TailDevourerPart {

    static final int VORTEX_COST = 24000;
    static final int PLACE_COST = 48000;
    static final int JUICES_COST = 42000;
    static final int MIND_COST = 20000;

    static AbilityWheel.Result theVortex(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result devourThePlace(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result chaosGastricJuices(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result digestYourOwnMind(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }
}
