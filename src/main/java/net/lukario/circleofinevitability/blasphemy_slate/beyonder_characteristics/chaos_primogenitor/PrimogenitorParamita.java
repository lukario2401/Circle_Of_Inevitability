package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Paramita. */
final class PrimogenitorParamita implements PrimogenitorPart {

    static AbilityWheel.Result paramita(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Paramita is not written yet.");
    }

    /** Is that spot inside a Paramita of theirs? */
    static boolean covers(LivingEntity owner, net.minecraft.world.phys.Vec3 at) { return false; }
}
