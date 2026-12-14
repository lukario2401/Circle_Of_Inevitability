package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * The Circle Must Close: taking a turning uniqueness (Uniqueness.turns) off while it is in mode 'lockedMode' breaks the
 * circle: 'hearts' hearts of damage that nothing softens, the ledger (LedgerOfSufferingsBoon) is lost, and the circle
 * starts again from mode 0. lockedMode -1: every mode (taking it off at any time breaks the circle).
 */
public final class UnclosedCircleDrawback implements UniquenessDrawback {
    static final String WORN_IN_LOCK = "circle_worn_in_lock";
    private final int lockedMode;
    private final float hearts;

    public UnclosedCircleDrawback(int lockedMode, float hearts) {
        this.lockedMode = lockedMode;
        this.hearts = hearts;
    }

    @Override
    public Component describe() {
        return Component.literal("The Circle Must Close: take it off " + (lockedMode < 0 ? "before the circle closes" : "during the End")
                + " and the circle breaks: " + (int) hearts
                + " hearts of damage, the ledger is lost and the circle starts again.");
    }

    @Override
    public void second(Wielder w) {
        boolean locked = w.worn() && (lockedMode < 0 || w.corruptionLevel() == lockedMode);
        if (locked) {
            w.state().putBoolean(WORN_IN_LOCK, true);
            return;
        }
        if (!w.state().getBooleanOr(WORN_IN_LOCK, false)) return;
        w.state().putBoolean(WORN_IN_LOCK, false);
        if (w.worn()) return;                                       // it turned on while worn: the circle closed properly
        if (w.exempt()) return;                                     // spared: nothing breaks
        var player = w.player();
        LedgerOfSufferingsBoon.clear(w);
        if (!w.stack().isEmpty()) {
            w.uniqueness().setMode(w.stack(), 0);
            w.state().putInt(Uniqueness.TURN_LEFT, w.uniqueness().turnSeconds(0));
        }
        // Not w.suffering(): put away in a chest or dropped, it is no longer carried, and that breaks the circle too.
        player.invulnerableTime = 0;
        player.hurtServer(w.level(), w.uniqueness().damage(w.level()), hearts * 2);
        w.level().sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1, player.getZ(), 30, .4, .6, .4, .3);
        w.hear(SoundEvents.ANVIL_BREAK, .7f, .6f);
        player.sendSystemMessage(Component.literal("You broke the Circle before it closed. It begins again, and it remembers.")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        w.reveal(this);
    }

    /** Dying in the End is not taking it off: the respawned wielder is not struck for the stack they dropped. */
    @Override
    public void died(Wielder w) {
        w.state().putBoolean(WORN_IN_LOCK, false);
    }
}
