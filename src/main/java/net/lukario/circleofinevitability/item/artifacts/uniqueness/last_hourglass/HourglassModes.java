package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Later;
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

    /** The pieces drift back together for so long (only a look: it is sealed at once). Less than the 3 s before it can be switched again. */
    private static final int MENDS = 30;
    /** Who last saw the glass refuse to close. */
    private static final PlayerMap<Long> TRIED = PlayerMap.untilLogout();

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
            if (left <= 0) return null;
            long now = w.level().getGameTime();
            if (now - TRIED.getOrDefault(w.player().getUUID(), -1000L) > 40) {          // (a held click asks again and again)
                TRIED.put(w.player(), now);
                HourglassFx.sealingBroken(w.player());
            }
            return Component.literal("The glass will not close in a fight. " + left + " s more.")
                    .withStyle(ChatFormatting.GRAY);
        }
    }

    /** What a switch shows, to anyone (creative too), and the end of the unsealed half. */
    static final class Looks implements Uniqueness.Effects {
        @Override
        public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
            boolean open = reached.from() == LastHourglass.UNSEALED;
            if (open) HourglassFx.unsealed(player);
            else {
                HourglassFx.sealingBegins(player, MENDS);
                Later.run(level, MENDS, () -> {
                    if (Spells.casterStillHere(player, level) && LastHourglass.carries(player) && !LastHourglass.unsealed(player)) HourglassFx.sealed(player);
                });
            }
            player.sendSystemMessage(Component.literal(open
                    ? "The glass breaks, and the sand runs free. Nothing will turn it back."
                    : "The glass closes over the sand.").withStyle(ChatFormatting.GRAY));
            LastHourglass.watch(player);
        }
    }
}
