package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sealed and unsealed (part 1). Sneak + right-click the spindle in hand: the eye opens at once. The same again closes
 * it, but only SEAL_CALM_SECONDS after the last blow given or taken (SpindleFoes.sinceFight).
 */
public final class SpindleModes {
    private SpindleModes() {}

    /** The eye takes this long to close (only a look: it is sealed at once). Less than the 3 s before it can be switched again. */
    private static final int CLOSES = 56;
    /** Who last saw the eye refuse to close. */
    private static final PlayerMap<Long> TRIED = PlayerMap.untilLogout();

    /** Seconds still to wait before it can be sealed (0: now). */
    public static int calmLeft(ServerPlayer player) {
        int since = SpindleFoes.sinceFight(player);
        int need = SpindleTuning.SEAL_CALM_SECONDS * 20;
        return since >= need ? 0 : (need - since + 19) / 20;
    }

    /** Sealing it again: only out of a fight. */
    public static final class SealHold implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Unsealed, the eye closes again only after " + SpindleTuning.SEAL_CALM_SECONDS + " s out of a fight.");
        }

        @Override
        public Component refusesModeSwitch(Wielder w, int to) {
            if (to != FateSpindle.SEALED) return null;
            int left = calmLeft(w.player());
            if (left <= 0) return null;
            long now = w.level().getGameTime();
            if (now - TRIED.getOrDefault(w.player().getUUID(), -1000L) > 40) {          // (a held click asks again and again)
                TRIED.put(w.player(), now);
                FateSpindleFx.sealingBroken(w.player());
            }
            return Component.literal("The eye will not close in a fight. " + left + " s more.").withStyle(ChatFormatting.GRAY);
        }
    }

    /** What a switch shows, to anyone (creative too), and the end of the unsealed half. */
    static final class Looks implements Uniqueness.Effects {
        @Override
        public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
            boolean open = reached.from() == FateSpindle.UNSEALED;
            if (open) FateSpindleFx.unsealed(player);
            else {
                FateSpindleFx.sealingBegins(player, CLOSES);
                Later.run(level, CLOSES, () -> {
                    if (Spells.casterStillHere(player, level) && FateSpindle.carries(player) && !FateSpindle.unsealed(player)) FateSpindleFx.sealed(player);
                });
            }
            player.sendSystemMessage(Component.literal(open
                    ? "The eye opens. Three women stand behind you, and one of them steps forward."
                    : "The eye closes, and the threads wind themselves up again.").withStyle(ChatFormatting.GRAY));
            FateSpindle.watch(player);
        }

        @Override
        public void picked(ServerLevel level, ServerPlayer player, UniquePower power) {
            FateSpindleFx.picked(player);
        }
    }
}
