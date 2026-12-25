package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Small and Great Ragnarok. STUB from part 1: part 8 replaces this file. */
public final class HourglassRagnarok {
    private HourglassRagnarok() {}

    /** One of theirs is running now. */
    public static boolean running(@Nullable Player player) { return false; }

    /** Begins one round them. False if one runs already. The wait between two is the caller's (part 8's trigger). */
    public static boolean begin(ServerPlayer player, boolean great) { return false; }
}
