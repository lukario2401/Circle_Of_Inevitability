package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** The second selves made of sand. STUB from part 1: part 6 replaces this file. */
public final class SandSelves {
    private SandSelves() {}

    /** How many stand by this player now. */
    public static int count(@Nullable ServerPlayer player) { return 0; }

    /** One of them dies in the player's place. False if there is none (or this blow is not one a save may catch). */
    public static boolean takeBlow(ServerPlayer player, DamageSource source) { return false; }

    public static boolean isSelf(@Nullable Entity e) { return false; }
}
