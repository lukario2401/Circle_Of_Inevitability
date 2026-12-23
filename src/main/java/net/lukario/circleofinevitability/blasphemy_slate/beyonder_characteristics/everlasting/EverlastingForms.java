package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 6: the Mythical Form. */
final class EverlastingForms implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int FORM_COST = 12000;

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static String description(ServerPlayer player) { return ""; }
    static boolean isIn(net.minecraft.world.entity.Entity who) { return false; }
}
