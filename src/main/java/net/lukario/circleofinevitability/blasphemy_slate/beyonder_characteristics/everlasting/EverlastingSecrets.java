package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 5, Secrets. */
final class EverlastingSecrets implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int SECRET_COST = 3500, DOOR_COST = 12000, SHARE_COST = 3000, OPEN_COST = 6000;

    static AbilityWheel.Result plant(ServerPlayer player, ServerLevel sl, Heaven heaven) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result shareKnowledge(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result dangerousKnowledge(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result openSecret(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static int cost(Heaven heaven) { return heaven == Heaven.FORMLESS ? DOOR_COST : SECRET_COST; }
    static String description(Heaven heaven) { return ""; }
}
