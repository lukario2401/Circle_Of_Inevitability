package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 7: The Inextinguishable Ravings. */
final class EverlastingRaving implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int RAVINGS_COST = 80000;

    static AbilityWheel.Result theInextinguishableRavings(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
}
