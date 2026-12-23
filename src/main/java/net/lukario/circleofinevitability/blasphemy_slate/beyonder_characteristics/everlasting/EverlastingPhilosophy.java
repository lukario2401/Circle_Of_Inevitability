package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 6: what the doctrines do. */
final class EverlastingPhilosophy implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int THERE_COST = 7000, THOUGHT_COST = 8000, MATERIALISM_COST = 6000, ZENO_COST = 8000, STOICISM_COST = 5000, NIHILISM_COST = 9000;

    static AbilityWheel.Result iThink(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result onlyAThought(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result materialism(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result zenosParadox(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result stoicism(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result nihilism(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static String materialismDescription(ServerPlayer player) { return ""; }
}
