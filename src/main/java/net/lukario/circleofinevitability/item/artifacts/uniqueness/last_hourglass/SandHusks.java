package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** The sick dead that get up as husks of ash. STUB from part 1: part 7 replaces this file. */
public final class SandHusks {
    private SandHusks() {}

    /** How many follow this player now. */
    public static int count(@Nullable ServerPlayer player) { return 0; }

    /** 'fallen' gets up as a husk of theirs. False if it can't (too many, a boss, a player). */
    public static boolean raise(ServerPlayer player, LivingEntity fallen) { return false; }

    public static boolean isHusk(@Nullable Entity e) { return false; }
}
