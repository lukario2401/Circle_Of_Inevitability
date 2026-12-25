package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Chaos Primogenitor: Mythical Form. */
final class PrimogenitorForms implements PrimogenitorPart {

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        return ChaosPrimogenitor.refuse(player, "Mythical Form is not written yet.");
    }

    /** The hover text of the wheel: which form is theirs at this Sequence. */
    static String description(ServerPlayer player) {
        return "Show what you are becoming. It is another shape at every Sequence.";
    }

    /** Which form they wear now: 4 to 0, or -1. */
    static int current(LivingEntity one) { return -1; }
}
