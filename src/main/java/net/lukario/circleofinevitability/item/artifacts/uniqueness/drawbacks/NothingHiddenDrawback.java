package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.justiciar.JusticiarPathwayFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Nothing is hidden from the law, the wielder least of all: from 'minLevel' they glow for everyone to see, and
 * invisibility will not take on them.
 */
public final class NothingHiddenDrawback implements UniquenessDrawback {
    private final int minLevel;
    private final String levelName;

    public NothingHiddenDrawback(int minLevel, String levelName) {
        this.minLevel = minLevel;
        this.levelName = levelName;
    }

    @Override
    public int minLevel() { return minLevel; }

    @Override
    public Component describe() {
        return Component.literal("Nothing hidden from the law (from " + levelName + "): you glow for everyone to see, and invisibility "
                + "will not take on you.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.bites(this, w)) return;
        var player = w.player();
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
        if (player.hasEffect(MobEffects.INVISIBILITY)) {
            player.removeEffect(MobEffects.INVISIBILITY);
            JusticiarPathwayFx.revealed(w.level(), player);
            player.sendOverlayMessage(Component.literal("The law sees you. It always will.").withStyle(ChatFormatting.GOLD));
            w.reveal(this);
        }
    }
}
