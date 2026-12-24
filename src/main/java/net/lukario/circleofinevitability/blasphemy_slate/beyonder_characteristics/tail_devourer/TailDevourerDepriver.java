package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Key 5, Depriver (Sequence 5): swallow, spit, and take abilities from the living.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerDepriver implements TailDevourerPart {

    static final int SWALLOW_COST = 2500;
    static final int SPIT_COST = 1200;
    static final int DEPRIVE_COST = 4000;
    static final int CORRUPTION_COST = 3000;
    static final int DIGEST_COST = 0;
    static final int STOMACH_COST = 0;

    static AbilityWheel.Result swallow(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result spit(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result deprive(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result eatCorruption(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result digest(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    static AbilityWheel.Result theStomach(ServerPlayer player, ServerLevel sl) {
        return TailDevourer.refuse(player, "Not yet.");
    }

    /** A bite: whatever was Deprived of this one is now eaten (called by TailDevourerGlutton.bitten). */
    static void bitten(LivingEntity caster, LivingEntity target, ServerLevel sl) {
    }
}
