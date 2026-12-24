package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 7, The Third Layer (Sequence 0): the meal in six courses.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerThirdLayer implements TailDevourerPart {

    static final int LAYER_COST = 78400;

    static AbilityWheel.Result theThirdLayer(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }
}
