package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 7: The True Name, Listen to Him, Voice of the Heart, Think of Me. */
final class EverlastingVoice implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int NAME_COST = 22000, LISTEN_COST = 1000, HEART_COST = 38000, THINK_COST = 30000;

    static AbilityWheel.Result theTrueName(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result listenToHim(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result voiceOfTheHeart(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result thinkOfMe(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    /** 1, or 1.25 while this one Listens to Him. */
    static float listening(net.minecraft.world.entity.Entity who) { return 1f; }
}
