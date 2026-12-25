package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.minecraft.server.level.ServerPlayer;

/**
 * Fate's Backlash: what weaves and swaps cost their bearer.
 * STUB by part 1, so the other parts can build: part 10 owns this file.
 */
public final class Backlash {
    private Backlash() {}

    /**
     * Pays 'health' (half hearts) for a weave or a swap, leaves Wither, and unsealed tears half a heart of max health.
     * It never kills. False when they have too little health to pay: then nothing is taken and the power must not go off.
     */
    public static boolean pay(ServerPlayer player, float health) {
        return true;
    }
}
