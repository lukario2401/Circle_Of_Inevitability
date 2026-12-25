package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Carriage, Pomelo Sago, Resurrection. */
final class PrimogenitorMadame implements PrimogenitorPart {

    static AbilityWheel.Result carriage(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Carriage is not written yet.");
    }

    static AbilityWheel.Result pomeloSago(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Pomelo Sago is not written yet.");
    }

    static AbilityWheel.Result resurrection(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Resurrection is not written yet.");
    }
}
