package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * The Night Will Not Let Go (from mode 'fromMode'): once awake, it cannot be lulled back to mode 'lullTo' while it is
 * night. Only by day.
 */
public final class NightWontLetGoDrawback implements UniquenessDrawback {
    private final int fromMode, lullTo;

    public NightWontLetGoDrawback(int fromMode, int lullTo) {
        this.fromMode = fromMode;
        this.lullTo = lullTo;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("The Night Will Not Let Go: once awake, it can only be lulled back to sleep by day.");
    }

    @Override
    public Component refusesModeSwitch(Wielder w, int to) {
        if (to != lullTo || !w.level().isDarkOutside()) return null;
        w.reveal(this);
        return Component.literal("It is night. It will not sleep now.").withStyle(ChatFormatting.DARK_PURPLE);
    }
}
