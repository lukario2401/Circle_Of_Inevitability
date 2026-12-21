package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayHudModel;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayHudModel.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Mist Sphere's Gray bar in the bottom-right corner (above the Wheel of Fortune's panel when that shows too):
 * "Gray", the bar with a mark at 15 (a paid brokering), and its value. Bright while the sphere is in either hand,
 * dimmed while it is only carried, gone without it. At the top it glows white and says "Vortex ready"; a big drop
 * flashes "Gray spent". Values from ClientGrayBar (GrayBar's sync); the decisions live in GrayHudModel.
 * Drawn every frame by HudLayerHook.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GrayBarHud {

    private static final int EDGE = 4, PAD = 3, BAR_WIDTH = 80, BAR_HEIGHT = 5, GAP = 4;
    private static final int PANEL = 0x90000000, TRACK = 0xFF23252B, BORDER = 0xFF0E0F12, MARK = 0xFFE6E8EE;
    private static final int LABEL = 0xFFD8DAE0, NUMBER = 0xFFF0F2F8;

    private static long ticks;
    private static double seen = Double.NaN;
    private static long flashStart = Long.MIN_VALUE / 2;
    private static String flashText = "";

    private GrayBarHud() {}

    @SubscribeEvent
    public static void onGrayBarHudClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            seen = Double.NaN;
            return;
        }
        if (minecraft.isPaused()) return;
        ticks++;
        if (GrayHudModel.mode(player) == Mode.HIDDEN) {
            seen = Double.NaN;
            return;
        }
        double now = ClientGrayBar.get(), before = seen;
        seen = now;
        if (Double.isNaN(before)) return;
        boolean spent = GrayHudModel.spent(before, now);
        double mark = GrayHudModel.crossed(before, now);
        if (spent || mark >= 0) {
            flashStart = ticks;
            flashText = GrayHudModel.flashText(mark, spent);
        }
    }

    // Called every frame by HudLayerHook.
    public static void render(GuiGraphicsExtractor g) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null) return;
        Mode mode = GrayHudModel.mode(player);
        if (mode == Mode.HIDDEN) return;

        Font font = minecraft.font;
        String label = "Gray";
        int numberWidth = font.width("100");
        int width = PAD + font.width(label) + GAP + BAR_WIDTH + GAP + numberWidth + PAD;
        int height = PAD * 2 + 9;
        int right = g.guiWidth() - EDGE, x = right - width;
        int y = g.guiHeight() - EDGE - height - GrayHudModel.liftAboveWheel(player);

        double value = ClientGrayBar.get();
        boolean ready = GrayHudModel.ready(value);
        float flash = GrayHudModel.flash((int) Math.min(Integer.MAX_VALUE, ticks - flashStart));
        if (ready) flash = Math.max(flash, 0.15f + 0.15f * (float) Math.sin(ticks * 0.15));   // a slow glow while full

        g.fill(x, y, right, y + height, GrayHudModel.shade(PANEL, mode));
        int rowY = y + PAD;
        g.text(font, label, x + PAD, rowY, GrayHudModel.shade(GrayHudModel.brighten(LABEL, flash), mode), true);

        int barX = x + PAD + font.width(label) + GAP, barY = rowY + 2;
        g.fill(barX - 1, barY - 1, barX + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1, GrayHudModel.shade(BORDER, mode));
        g.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, GrayHudModel.shade(TRACK, mode));
        int filled = GrayHudModel.fill(value, BAR_WIDTH);
        int colour = ready ? GrayHudModel.FULL_COLOUR : GrayHudModel.COLOUR;
        if (filled > 0) g.fillGradient(barX, barY, barX + filled, barY + BAR_HEIGHT,
                GrayHudModel.shade(GrayHudModel.brighten(GrayHudModel.HIGHLIGHT, flash), mode),
                GrayHudModel.shade(GrayHudModel.brighten(colour, flash), mode));
        for (double mark : GrayHudModel.MARKS) {
            int at = (int) Math.round(Math.max(0, Math.min(1, mark / Math.max(1, ChaosMistTuning.GRAY_MAX))) * BAR_WIDTH);
            if (at > 0 && at < BAR_WIDTH) g.fill(barX + at, barY - 1, barX + at + 1, barY + BAR_HEIGHT + 1,
                    GrayHudModel.shade(GrayHudModel.withAlpha(MARK, 0.55f), mode));
        }
        if (flash > 0) g.fill(barX - 1, barY - 1, barX + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1,
                GrayHudModel.withAlpha(0xFFFFFFFF, flash * 0.35f));

        String number = String.valueOf((int) Math.floor(value));
        g.text(font, number, right - PAD - font.width(number), rowY, GrayHudModel.shade(GrayHudModel.brighten(NUMBER, flash), mode), true);

        String side = ticks - flashStart < 30 ? flashText : ready ? "Vortex ready" : "";   // just left of the panel
        if (!side.isEmpty()) g.text(font, side, x - 3 - font.width(side), rowY,
                GrayHudModel.withAlpha(GrayHudModel.brighten(colour, 0.3f), mode == Mode.DIM ? .6f : 1f), true);
    }
}
