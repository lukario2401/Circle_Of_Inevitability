package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 7: Creed. */
final class EverlastingCreeds implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int CREED_COST = 65000;

    static AbilityWheel.Result creed(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
}
