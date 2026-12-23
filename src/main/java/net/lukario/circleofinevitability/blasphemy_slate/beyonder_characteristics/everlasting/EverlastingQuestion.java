package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 6: The Question. */
final class EverlastingQuestion implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int QUESTION_COST = 9000;

    static AbilityWheel.Result theQuestion(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
}
