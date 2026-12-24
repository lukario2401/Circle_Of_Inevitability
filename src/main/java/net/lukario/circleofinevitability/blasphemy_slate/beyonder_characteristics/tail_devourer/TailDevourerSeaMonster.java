package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 6, the Sea Monster half (Sequence 4): solid ground is water, creatures are swallowed whole.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerSeaMonster implements TailDevourerPart {

    static final int MAELSTROM_COST = 11000;
    static final int WHOLE_COST = 9000;
    static final int BREACH_COST = 8000;

    static AbilityWheel.Result maelstrom(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result swallowWhole(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result breach(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }
}
