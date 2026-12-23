package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The scales must balance: from 'minLevel', every everySeconds[level] seconds the wielder pays back share[level] of the
 * damage they dealt since the last reckoning (JusticiarCourt's ledger), as damage nothing softens, never more than
 * 'capShare' of their maximum health at once. Below 'minLevel', or put away, the ledger is forgiven.
 */
public final class ScalesMustBalanceDrawback implements UniquenessDrawback {
    private static final String CLOCK = "scales_clock";

    private final int minLevel;
    private final String levelName;
    private final int[] everySeconds;
    private final float[] share;
    private final float capShare;

    public ScalesMustBalanceDrawback(int minLevel, String levelName, int[] everySeconds, float[] share, float capShare) {
        this.minLevel = minLevel;
        this.levelName = levelName;
        this.everySeconds = everySeconds;
        this.share = share;
        this.capShare = capShare;
    }

    @Override
    public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("The scales must balance (from " + levelName + "): every " + everySeconds[minLevel] + " s or less you take "
                + Math.round(share[minLevel] * 100) + "-" + Math.round(share[share.length - 1] * 100) + "% of the damage you dealt since, "
                + "at most " + Math.round(capShare * 100) + "% of your health.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w)) {
            w.state().putInt(CLOCK, 0);
            JusticiarCourt.forgive(w.player());
            return;
        }
        if (!w.every(CLOCK, w.at(everySeconds))) return;
        ServerPlayer player = w.player();
        float owed = Math.min(JusticiarCourt.collect(player) * w.at(share), player.getMaxHealth() * capShare);
        if (owed < 1f || !UniquenessItem.bites(this, w)) return;
        w.reveal(this);
        JusticiarPathwayFx.speak(w.level(), player, JusticiarPathwayFx.Word.BALANCE, 0.55f, false);
        Later.run(w.level(), 10, () -> {
            if (!player.isAlive()) return;
            w.hurt(owed);
            player.sendOverlayMessage(Component.literal("The scales balance: " + Math.round(owed) + " owed, " + Math.round(owed) + " paid.")
                    .withStyle(ChatFormatting.GOLD));
        });
    }

    @Override
    public void died(Wielder w) {
        w.state().putInt(CLOCK, 0);
        JusticiarCourt.forgive(w.player());
    }
}
