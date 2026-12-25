package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: The Attack Lives, Original Sin, Unborn. */
final class PrimogenitorSin implements PrimogenitorPart {

    static AbilityWheel.Result theAttackLives(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "The Attack Lives is not written yet.");
    }

    static AbilityWheel.Result originalSin(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Original Sin is not written yet.");
    }

    static AbilityWheel.Result unborn(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Unborn is not written yet.");
    }

    /** The attack is born instead of landing: a shot hunts its sender, an element becomes a creature, a weapon bites the hand. False: nothing can be born of it, and it lands. The Attack Lives and the form of Sequence 0 use it. */
    static boolean bear(LivingEntity victim, net.minecraftforge.event.entity.living.LivingAttackEvent event, ServerLevel sl) { return false; }

    /** Do attacks against them live now (the ability, not the form)? */
    static boolean attacksLive(LivingEntity one) { return false; }
}
