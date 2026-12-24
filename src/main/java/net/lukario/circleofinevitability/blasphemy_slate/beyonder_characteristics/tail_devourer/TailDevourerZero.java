package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 7, Sequence 0: Convergence, Hunger, Swallow Your Own Tail.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerZero implements TailDevourerPart {

    static final int CONVERGENCE_COST = 62000;
    static final int HUNGER_COST = 58000;
    static final int TAIL_COST = 30000;

    static AbilityWheel.Result convergence(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result hunger(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result swallowYourOwnTail(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }
}
