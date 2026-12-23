package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Key 7: Sealed Letter and Borrowed Thought, both by the list of GreatOldOnes. */
final class EverlastingLetters implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int LETTER_COST = 20000, THOUGHT_COST = 28000;

    static AbilityWheel.Result sealedLetter(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
    static AbilityWheel.Result borrowedThought(ServerPlayer player, ServerLevel sl) { return Everlasting.refuse(player, "Not built yet."); }
}
