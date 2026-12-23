package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.item.artifacts.JusticiarCourt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Due process: the wielder's hand will not strike the innocent (JusticiarCourt.innocent: not a monster, not Charged,
 * not hunting them). The blow simply does not happen. Charge them first (let them strike you, or Summon them).
 */
public final class DueProcessDrawback implements UniquenessDrawback {
    private static final String SHOWN = "due_process_shown";

    @Override
    public Component describe() {
        return Component.literal("Due process: you cannot strike the innocent (animals, villagers, players and neutral mobs "
                + "that have done nothing to you) until they are Charged.");
    }

    @Override
    public boolean swallows(Wielder w, Entity target) {
        if (!(target instanceof LivingEntity living) || !JusticiarCourt.innocent(w.player(), living)) return false;
        long now = w.level().getGameTime();
        if (now - w.state().getLongOr(SHOWN, Long.MIN_VALUE / 2) >= 20) {
            w.state().putLong(SHOWN, now);
            JusticiarPathwayFx.refused(w.level(), living);
            w.player().sendOverlayMessage(Component.literal("Due process: they have done nothing to you.")
                    .withStyle(ChatFormatting.GOLD));
            w.reveal(this);
        }
        return true;
    }
}
