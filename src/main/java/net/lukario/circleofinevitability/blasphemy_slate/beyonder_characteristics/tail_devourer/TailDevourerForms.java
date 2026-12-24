package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Key 6, Mythical Form (Sequence 4 to 0).
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerForms implements TailDevourerPart {

    static final int FORM_COST = 12000;

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    /** The hover text, by Sequence. */
    static String description(ServerPlayer player) {
        return "Become what you are at your Sequence.";
    }
}
