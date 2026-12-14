package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Wrapped in Night: when something hurts the wielder, tentacles coil round them and take the blow, up to 'block'
 * damage in every 'windowTicks' (the window starts with the first blow they take). Once they have taken their fill a
 * timer by the hotbar shows when they are back. The void and /kill go through.
 */
public final class TentacleGuardBoon implements UniquenessBoon {
    static final String FROM = "tentacle_guard_from", USED = "tentacle_guard_used";

    private final float block;
    private final int windowTicks;

    public TentacleGuardBoon(float block, int windowTicks) {
        this.block = block;
        this.windowTicks = windowTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Wrapped in Night: when something hurts you, tentacles wrap round you and take the blow, up to "
                + NightTendrilsBoon.hearts(block) + " hearts of it every " + windowTicks / 20 + " s.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (amount <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        CompoundTag state = w.state();
        long now = w.level().getGameTime();
        long from = state.getLongOr(FROM, Long.MIN_VALUE / 2);
        float used = state.getFloatOr(USED, 0f);
        if (now - from >= windowTicks) {                                 // a new window starts with this blow
            from = now;
            used = 0f;
        }
        float left = block - used;
        if (left <= 0) return amount;
        float taken = Math.min(left, amount);
        used += taken;
        state.putLong(FROM, from);
        state.putFloat(USED, used);
        Tentacles.wrap(w.level(), w.player(), 16);
        if (used >= block)
            HudTimer.show(w.player(), w.key("tentacle_guard"), "Tentacles spent", (int) Math.max(1, from + windowTicks - now), 0x6A4AA0);
        return amount - taken;
    }
}
