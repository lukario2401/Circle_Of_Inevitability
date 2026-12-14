package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Fed Tentacles: every lash of the wielder's tentacles (boons/Tentacles.lash) feeds on them: 'exhaustion' food
 * exhaustion while they have food, and once they are starving 'starving' health of the uniqueness's own damage
 * instead. UnlitRoad wires lashed() to Tentacles.onLash.
 */
public final class FedTentaclesDrawback implements UniquenessDrawback {
    private final float exhaustion, starving;

    public FedTentaclesDrawback(float exhaustion, float starving) {
        this.exhaustion = exhaustion;
        this.starving = starving;
    }

    @Override
    public Component describe() {
        return Component.literal("Fed Tentacles: every lash of your tentacles feeds on your hunger, and once you are starving, on your health.");
    }

    /** One of the wielder's tentacles lashed 'target'. */
    public void lashed(Wielder w, LivingEntity target) {
        if (!UniquenessItem.bites(this, w)) return;
        ServerPlayer player = w.player();
        if (player.getFoodData().getFoodLevel() > 0) {
            player.causeFoodExhaustion(w.scaled(exhaustion));
        } else {
            player.invulnerableTime = 0;
            player.hurtServer(w.level(), w.uniqueness().damage(w.level()), w.scaled(starving));
            player.sendOverlayMessage(Component.literal("Starved, the tentacles feed on you.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
        w.reveal(this);
    }
}
