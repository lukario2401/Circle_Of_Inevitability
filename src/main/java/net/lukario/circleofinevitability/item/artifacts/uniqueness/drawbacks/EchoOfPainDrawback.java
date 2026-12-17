package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The Echo of Pain (in mode 'mode', -1: any): every 'everySeconds' the last wound in the ledger
 *  (LedgerOfSufferingsBoon) happens again, at 'share' of its strength (at least half a heart, at most 'maxHearts').
 */
public final class EchoOfPainDrawback implements UniquenessDrawback, OnlyInMode.Bound {
    static final String CLOCK = "echo_of_pain";
    private final int mode, everySeconds;
    private final float share, maxHearts;

    public EchoOfPainDrawback(int mode, int everySeconds, float share, float maxHearts) {
        this.mode = mode;
        this.everySeconds = everySeconds;
        this.share = share;
        this.maxHearts = maxHearts;
    }

    @Override
    public boolean appliesAt(int level) { return OnlyInMode.at(level, mode); }

    @Override
    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("The Echo of Pain: " + (mode < 0 ? "in every phase" : "while the Circle is in its Process") + ", every " + everySeconds
                + " s your last wound happens again, at " + Math.round(share * 100) + "% (at most " + (int) maxHearts + " hearts).");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.bites(this, w)) return;
        if (!w.every(CLOCK, everySeconds)) return;
        float wound = LedgerOfSufferingsBoon.lastWound(w);
        if (wound <= 0) return;
        var player = w.player();
        w.hurt(Math.min(maxHearts * 2, Math.max(1f, wound * share * w.strength())));
        w.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 5, .3, .4, .3, .1);
        w.hear(SoundEvents.AMETHYST_BLOCK_CHIME, .8f, .5f);
        player.sendOverlayMessage(Component.literal("It happens again.").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
