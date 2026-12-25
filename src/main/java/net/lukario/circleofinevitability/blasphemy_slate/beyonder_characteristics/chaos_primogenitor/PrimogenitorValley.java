package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Proliferate, Revoke Life, True Resurrection, Another Self. */
final class PrimogenitorValley implements PrimogenitorPart {

    static AbilityWheel.Result proliferate(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Proliferate is not written yet.");
    }

    static AbilityWheel.Result revokeLife(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Revoke Life is not written yet.");
    }

    static AbilityWheel.Result trueResurrection(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "True Resurrection is not written yet.");
    }

    static AbilityWheel.Result anotherSelf(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Another Self is not written yet.");
    }
}
