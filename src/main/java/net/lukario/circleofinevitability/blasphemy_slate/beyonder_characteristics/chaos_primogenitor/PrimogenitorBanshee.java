package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Death Shriek, Weakening Curse, Wings, Feathers, Rebirth. */
final class PrimogenitorBanshee implements PrimogenitorPart {

    static AbilityWheel.Result deathShriek(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Death Shriek is not written yet.");
    }

    static AbilityWheel.Result weakeningCurse(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Weakening Curse is not written yet.");
    }

    static AbilityWheel.Result wings(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Wings is not written yet.");
    }

    static AbilityWheel.Result feathers(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Feathers is not written yet.");
    }

    static AbilityWheel.Result rebirth(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Rebirth is not written yet.");
    }
}
