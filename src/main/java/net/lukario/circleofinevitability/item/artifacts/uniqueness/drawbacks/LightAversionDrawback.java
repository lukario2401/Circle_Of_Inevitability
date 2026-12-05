package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/**
 * Light Aversion: in light of 'threshold' or more (by mode) the wielder's hunger drains ('exhaustion' a second), and
 * after 'burnAfter' seconds in it, it burns them ('damage' every 'burnEvery' seconds, worn only, never below 'floor'
 * health: 0 lets it kill). A light held in hand (a torch, a lantern...) scorches the hand and slips out of it. From
 * mode 'sunFrom' on, the sun sets them alight.
 */
public final class LightAversionDrawback implements UniquenessDrawback {
    static final String IN_LIGHT = "light_aversion_seconds";

    private final int[] threshold, burnAfter, burnEvery;
    private final float[] damage, floor;
    private final float exhaustion;
    private final int sunFrom;

    public LightAversionDrawback(int[] threshold, float exhaustion, int[] burnAfter, int[] burnEvery, float[] damage,
                                 float[] floor, int sunFrom) {
        this.threshold = threshold;
        this.exhaustion = exhaustion;
        this.burnAfter = burnAfter;
        this.burnEvery = burnEvery;
        this.damage = damage;
        this.floor = floor;
        this.sunFrom = sunFrom;
    }

    @Override
    public Component describe() {
        return Component.literal("Light Aversion: bright light (" + threshold[0] + "+, Active " + threshold[threshold.length - 1]
                + "+) drains your hunger, and after " + burnAfter[0] + " s it burns (asleep, never below " + (int) (floor[0] / 2)
                + " hearts). A light in your hand scorches you and slips from it. Active: it burns sooner, can kill, and the sun sets you alight.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.suffering()) return;
        var player = w.player();
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!(held.getItem() instanceof BlockItem block) || block.getBlock().defaultBlockState().getLightEmission() <= 0) continue;
            if (player.getHealth() > 2) player.hurtServer(w.level(), w.uniqueness().damage(w.level()), w.scaled(1));
            w.reveal(this);
            if (w.worn()) {
                player.drop(held.copy(), false, true);
                player.setItemInHand(hand, ItemStack.EMPTY);
                player.sendOverlayMessage(Component.literal("The light scalds your hand.").withStyle(ChatFormatting.GOLD));
            }
        }
        boolean bright = Darkness.lightAt(player) >= w.at(threshold);
        int seconds = bright ? w.state().getIntOr(IN_LIGHT, 0) + 1 : 0;
        w.state().putInt(IN_LIGHT, seconds);
        if (!bright) return;
        player.causeFoodExhaustion(w.scaled(exhaustion));
        if (w.worn() && w.corruptionLevel() >= sunFrom && Darkness.inSunlight(player)) {
            player.igniteForSeconds(3);
            w.reveal(this);
        }
        if (w.worn() && seconds >= w.at(burnAfter) && seconds % w.at(burnEvery) == 0
                && player.getHealth() - w.at(damage) >= w.at(floor)) {
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), w.at(damage));
            player.sendOverlayMessage(Component.literal("The light burns.").withStyle(ChatFormatting.GOLD));
            w.reveal(this);
        }
    }
}
