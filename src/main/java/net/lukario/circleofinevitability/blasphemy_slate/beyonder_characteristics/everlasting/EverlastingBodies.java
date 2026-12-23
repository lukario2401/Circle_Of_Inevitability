package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 7: Take a Body. */
final class EverlastingBodies implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int BODY_COST = 24000;

    static AbilityWheel.Result takeABody(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static boolean isInside(net.minecraft.world.entity.Entity who) { return false; }
}
