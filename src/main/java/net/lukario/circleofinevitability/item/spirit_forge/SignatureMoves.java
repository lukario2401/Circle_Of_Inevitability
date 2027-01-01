package net.lukario.circleofinevitability.item.spirit_forge;

import net.minecraft.server.level.ServerPlayer;

/** One signature move for each weapon, on key B. Spirit Forge, part 3: STUB. */
public final class SignatureMoves {
    /** Ingots of this Sequence and stronger have one. */
    public static final int FROM_SEQUENCE = 5;
    /** Of a full bar of the ingot's Sequence. */
    public static final float COST_SHARE = .10f;
    public static final int COOLDOWN_TICKS = 160;

    private SignatureMoves() {}

    /** The move of the weapon in the main hand. False when it cannot be used right now. */
    public static boolean cast(ServerPlayer player) { return false; }
}
