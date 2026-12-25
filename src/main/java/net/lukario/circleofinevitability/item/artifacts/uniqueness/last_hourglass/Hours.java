package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The four Hours of a fight while unsealed, the one source of it. STUB from part 1: part 3 replaces this file. */
public final class Hours {
    public enum Hour { MORNING, NOON, DUSK, MIDNIGHT }

    @FunctionalInterface
    public interface TurnListener {
        void turned(ServerPlayer player, Hour hour);
    }

    static final List<TurnListener> LISTENERS = new CopyOnWriteArrayList<>();

    private Hours() {}

    /** The Hour of their fight now (MORNING when sealed, out of a fight or without the hourglass). */
    public static Hour of(@Nullable Player player) { return Hour.MORNING; }

    public static boolean atLeast(@Nullable Player player, Hour hour) { return of(player).compareTo(hour) >= 0; }

    /** Told each time a new Hour begins (NOON, DUSK, MIDNIGHT). Add it once, in HourglassWiring. */
    public static void onTurn(TurnListener listener) { LISTENERS.add(listener); }

    /** How long this player has fought this foe, in ticks (0: not at all, or long ago). */
    public static int foughtFor(@Nullable Player player, @Nullable LivingEntity foe) { return 0; }
}
