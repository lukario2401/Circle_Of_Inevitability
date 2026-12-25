package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Fate Debt: each weave and swap adds to it, strong kills pay it back, and when it is full Fate comes to collect.
 * STUB by part 1, so the other parts can build: part 10 owns this file.
 */
public final class FateDebt {
    private FateDebt() {}

    /** Adds to the debt (0 to 100 in all). Call it with the plain amount: unsealed it doubles here, not at the caller. */
    public static void add(ServerPlayer player, float amount) {
    }

    /** Pays back this much. */
    public static void pay(ServerPlayer player, float amount) {
    }

    /** How full it is, 0 to 1. */
    public static float fraction(Player player) {
        return 0f;
    }
}
