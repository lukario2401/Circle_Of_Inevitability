package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Divine Conception, First Cry. */
final class PrimogenitorConception implements PrimogenitorPart {

    static AbilityWheel.Result divineConception(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Divine Conception is not written yet.");
    }

    static AbilityWheel.Result firstCry(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "First Cry is not written yet.");
    }

    /** The nature they have now (sun storm winter night grave war stars fate mind), or "". */
    static String nature(LivingEntity one) { return ""; }
}
