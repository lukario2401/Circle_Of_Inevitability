package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.network.CHudBlackoutPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.network.chat.Component;

/**
 * Hidden From Yourself: every 'minSeconds'..'maxSeconds' the darkness hides the wielder's own state from them: their
 * whole HUD (health, hunger, hotbar and the rest) is gone for 'ticks' (by mode). Done on their screen only
 * (client/ClientHudBlackout); nothing about them changes.
 */
public final class HiddenFromYourselfDrawback implements UniquenessDrawback {
    static final String NEXT = "hidden_from_yourself_next";

    private final int minSeconds, maxSeconds;
    private final int[] ticks;

    public HiddenFromYourselfDrawback(int minSeconds, int maxSeconds, int[] ticks) {
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.ticks = ticks;
    }

    @Override
    public Component describe() {
        return Component.literal("Hidden From Yourself: every couple of minutes the dark hides your own health and hunger from you: "
                + "your HUD is gone for a few seconds.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        long now = w.level().getGameTime();
        long next = w.state().getLongOr(NEXT, 0L);
        if (next == 0L || now >= next) {
            int seconds = minSeconds + w.player().getRandom().nextInt(Math.max(1, maxSeconds - minSeconds + 1));
            w.state().putLong(NEXT, now + seconds * 20L);
            if (next == 0L || !UniquenessItem.bites(this, w)) return;
            int blackout = Math.round(w.scaled(w.at(ticks)));
            if (blackout <= 0) return;
            PacketHandler.sendToPlayer(new CHudBlackoutPacket(blackout), w.player());
            w.reveal(this);
        }
    }
}
