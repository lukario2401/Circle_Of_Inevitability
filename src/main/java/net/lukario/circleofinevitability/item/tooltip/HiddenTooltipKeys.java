package net.lukario.circleofinevitability.item.tooltip;

import net.minecraft.client.Minecraft;

/** Client only: which tooltip keys are held right now (read by HiddenTooltip, never loaded on a server). */
final class HiddenTooltipKeys {
    private HiddenTooltipKeys() {}

    static boolean held(HiddenTooltip.Key key) {
        Minecraft minecraft = Minecraft.getInstance();
        return switch (key) {
            case SHIFT -> minecraft.hasShiftDown();
            case ALT -> minecraft.hasAltDown();
            case CTRL -> minecraft.hasControlDown();
        };
    }
}
