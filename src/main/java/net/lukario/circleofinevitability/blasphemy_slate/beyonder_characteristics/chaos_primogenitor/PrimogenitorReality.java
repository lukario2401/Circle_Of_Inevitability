package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Broken Pillar, All Things Have Spirit. */
final class PrimogenitorReality implements PrimogenitorPart {

    static AbilityWheel.Result brokenPillar(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Broken Pillar is not written yet.");
    }

    static AbilityWheel.Result allThingsHaveSpirit(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "All Things Have Spirit is not written yet.");
    }
}
