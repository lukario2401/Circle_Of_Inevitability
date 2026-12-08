package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Past selves: every Pathway and Sequence a player has held, written down (once a second) whenever theirs changes.
 *
 *   PastSelves.of(player)            // oldest first, the one they are now included
 *   PastSelves.record(player)        // write the one they are now, if it is new
 *
 * Saved with the player and kept through death.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PastSelves {

    public record Self(String pathway, int sequence) {
        public String describe() {
            return pathway + ", Sequence " + sequence;
        }
    }

    static final String KEY = "circle_of_inevitability_past_selves";
    /** Set while a player wears a past self: nothing is written then. */
    public static final String WEARING = "circle_of_inevitability_wearing_past_self";

    private PastSelves() {}

    public static List<Self> of(Player player) {
        List<Self> out = new ArrayList<>();
        for (String line : player.getPersistentData().getStringOr(KEY, "").split("\n")) {
            int bar = line.lastIndexOf('|');
            if (bar <= 0) continue;
            try {
                out.add(new Self(line.substring(0, bar), Integer.parseInt(line.substring(bar + 1))));
            } catch (NumberFormatException ignored) { }
        }
        return out;
    }

    public static void record(Player player) {
        if (player.getPersistentData().getBooleanOr(WEARING, false)) return;
        String pathway = SoulCore.getPathway(player);
        if (pathway == null || pathway.isEmpty() || pathway.equals("none")) return;
        Self now = new Self(pathway, SoulCore.getSequence(player));
        List<Self> all = of(player);
        if (all.contains(now)) return;
        String line = now.pathway() + "|" + now.sequence();
        String had = player.getPersistentData().getStringOr(KEY, "");
        player.getPersistentData().putString(KEY, had.isEmpty() ? line : had + "\n" + line);
    }

    @SubscribeEvent
    public static void onPastSelvesTick(TickEvent.PlayerTickEvent.Post event) {
        Player player = event.player();
        if (player.level().isClientSide() || player.tickCount % 20 != 7) return;
        record(player);
    }

    @SubscribeEvent
    public static void onPastSelvesClone(PlayerEvent.Clone event) {
        String had = event.getOriginal().getPersistentData().getStringOr(KEY, "");
        if (!had.isEmpty()) event.getEntity().getPersistentData().putString(KEY, had);
    }
}
