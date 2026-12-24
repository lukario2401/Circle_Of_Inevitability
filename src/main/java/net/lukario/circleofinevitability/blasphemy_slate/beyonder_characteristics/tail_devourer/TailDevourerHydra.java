package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 6, the Hydra half (Sequence 3): heads from eaten characteristics, and seals are food.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerHydra implements TailDevourerPart {

    static final int SEAL_COST = 18000;
    static final int NINE_COST = 24000;

    static AbilityWheel.Result devourTheSeal(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result nineStrikes(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }
}
