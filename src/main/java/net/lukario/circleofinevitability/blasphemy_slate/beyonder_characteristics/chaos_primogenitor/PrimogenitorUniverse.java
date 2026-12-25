package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: The Next Universe. */
final class PrimogenitorUniverse implements PrimogenitorPart {

    static AbilityWheel.Result theNextUniverse(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "The Next Universe is not written yet.");
    }
}
