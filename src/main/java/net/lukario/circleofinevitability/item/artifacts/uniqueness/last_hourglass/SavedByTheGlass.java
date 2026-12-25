package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The hourglass keeps its holder from dying: a Sand Self dies for them, else One Virus. One killing blow, one save.
 *
 *   SavedByTheGlass.onSaved((player, by) -> ...)     // told once, after the save, when they stand again
 *
 * It listens by itself and not as a UniquenessBoon, so that its place among the mod's saves is certain: a cancelled death
 * reaches nobody further down, and two listeners of the same priority have no order. HIGHEST: Death Wards and the like;
 * HIGH: the other Uniquenesses and the Door; then this one; NORMAL and LOW: the Pathways, Second Law among them.
 * The whole list: docs/LAST_HOURGLASS_SAVES.md.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SavedByTheGlass {
    /** What saved them. */
    public enum By { SAND_SELF, ONE_VIRUS }

    @FunctionalInterface
    public interface SavedListener {
        void saved(ServerPlayer player, By by);
    }

    private static final List<SavedListener> LISTENERS = new CopyOnWriteArrayList<>();

    private SavedByTheGlass() {}

    /** Add it once, in HourglassWiring. */
    public static void onSaved(SavedListener listener) { LISTENERS.add(listener); }

    /** For tests: no longer told. */
    static void forget(SavedListener listener) { LISTENERS.remove(listener); }

    /** Each save calls it last. One listener that fails keeps nobody else from hearing of it. */
    static void tell(ServerPlayer player, By by) {
        for (SavedListener listener : LISTENERS) {
            try {
                listener.saved(player, by);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("The Last Hourglass: a part failed after a save ({})", by, e);
            }
        }
    }

    /** The first save that may catch this blow does. False: they die, and nothing was spent. */
    public static boolean save(ServerPlayer player, DamageSource source) {
        return SandSelves.takeBlow(player, source) || OneVirus.save(player, source);
    }

    /** Between HIGH and NORMAL: see the class comment. */
    @SubscribeEvent(priority = Priority.HIGH - 32)
    public static boolean onHourglassLethal(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        try {
            return save(player, event.getSource());
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("The Last Hourglass: a save failed", e);
            return player.getHealth() > 0;                                      // it failed after they stood up, or before
        }
    }
}
