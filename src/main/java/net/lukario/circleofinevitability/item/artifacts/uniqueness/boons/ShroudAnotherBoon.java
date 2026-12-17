package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shroud Another: sneak + right-click a player, villager or tamed animal (RedeemAnotherBoon.redeemable) with an empty
 * main hand, and the darkness hides it (status/Concealment) for 'ticks'. Once every 'cooldownSeconds'.
 */
public final class ShroudAnotherBoon implements UniquenessBoon {
    static final String READY_AT = "shroud_another_ready";

    private final int ticks, cooldownSeconds;

    public ShroudAnotherBoon(int ticks, int cooldownSeconds) {
        this.ticks = ticks;
        this.cooldownSeconds = cooldownSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("Shroud Another: sneak + right-click a player, villager or tamed animal with an empty hand to hide it in the dark for "
                + ticks / 20 + " s. Once every " + cooldownSeconds + " s.");
    }

    @Override
    public boolean interact(Wielder w, Entity target, InteractionHand hand) {
        var player = w.player();
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || !(target instanceof LivingEntity other) || !other.isAlive() || !RedeemAnotherBoon.redeemable(other)) return false;
        if (!w.isReady(READY_AT)) {
            player.sendOverlayMessage(Component.literal("The dark is not ready to hide another. " + (w.cooldownLeft(READY_AT) + 19) / 20 + " s.")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return true;
        }
        Concealment.hide(other, ticks);
        if (!Concealment.isHidden(other)) return true;            // a Decree forbade it
        w.cooldown(READY_AT, cooldownSeconds * 20);
        Tentacles.wrap(w.level(), other, 20);
        w.hear(SoundEvents.SCULK_CLICKING, .8f, .6f);
        w.reveal(this);
        return true;
    }
}
