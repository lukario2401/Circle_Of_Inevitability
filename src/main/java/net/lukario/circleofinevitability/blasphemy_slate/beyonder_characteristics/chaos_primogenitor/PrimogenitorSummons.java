package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Evil Summoning. */
final class PrimogenitorSummons implements PrimogenitorPart {

    static AbilityWheel.Result evilSummoning(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Evil Summoning is not written yet.");
    }

    /** Every summoned evil that serves them now. */
    static java.util.List<net.minecraft.world.entity.Mob> of(LivingEntity caster) { return java.util.List.of(); }
}
