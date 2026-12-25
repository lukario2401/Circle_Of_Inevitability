package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sealed and unsealed (part 1). Sneak + right-click the hourglass in hand: the glass cracks open at once. The same again
 * seals it, but only SEAL_CALM_SECONDS after the last blow given or taken (HourglassFoes.sinceFight).
 */
public final class HourglassModes {
    private HourglassModes() {}

    /** Seconds still to wait before it can be sealed (0: now). */
    public static int calmLeft(ServerPlayer player) {
        int since = HourglassFoes.sinceFight(player);
        int need = HourglassTuning.SEAL_CALM_SECONDS * 20;
        return since >= need ? 0 : (need - since + 19) / 20;
    }

    /** Sealing it again: only out of a fight. */
    public static final class SealHold implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Unsealed, the glass closes again only after " + HourglassTuning.SEAL_CALM_SECONDS + " s out of a fight.");
        }

        @Override
        public Component refusesModeSwitch(Wielder w, int to) {
            if (to != LastHourglass.SEALED) return null;
            int left = calmLeft(w.player());
            return left <= 0 ? null : Component.literal("The glass will not close in a fight. " + left + " s more.")
                    .withStyle(ChatFormatting.GRAY);
        }
    }

    /** What a switch shows, to anyone (creative too), and the end of the unsealed half. */
    static final class Looks implements Uniqueness.Effects {
        @Override
        public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
            boolean open = reached.from() == LastHourglass.UNSEALED;
            if (open) HourglassFx.unsealed(player);
            else HourglassFx.sealed(player);
            player.sendSystemMessage(Component.literal(open
                    ? "The glass breaks, and the sand runs free. Nothing will turn it back."
                    : "The glass closes over the sand.").withStyle(ChatFormatting.GRAY));
            LastHourglass.watch(player);
        }
    }
}
