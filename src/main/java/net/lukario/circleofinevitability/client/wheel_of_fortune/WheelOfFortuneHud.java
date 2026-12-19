package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudModel;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudModel.Mode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudModel.*;

/**
 * The Wheel of Fortune's four bars in the bottom-right corner: Luck, Hex, Fortune and Misfortune, each with its value.
 * Bright while the die is in either hand, dimmed while it is only carried (dormant), gone without it. A bar flashes
 * and says why when it goes up past a mark (Luck 100 / 150 / 200, Hex 100 / 200, Fortune and Misfortune 100) or when
 * Fortune or Misfortune goes off. Each roll of the die pops up above the bars: a die face tumbles for half a second,
 * settles on the face rolled and says what it gave ("Rolled 5: Luck").
 *
 * Values come from client/ClientFortuneBars (FortuneBars' sync), rolls from WheelRollPacket. The decisions live in
 * WheelHudModel so game tests can check them. Drawn every frame by HudLayerHook.
 * Out of the way of the counters (left of the hotbar), the timers (right of it) and the Hanged Man slots (bottom left).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WheelOfFortuneHud {

    private static final int EDGE = 4, PAD = 3, ROW = 10, BAR_WIDTH = 64, BAR_HEIGHT = 5, GAP = 4;
    private static final int PANEL = 0x90000000, TRACK = 0xFF2A2233, BORDER = 0xFF120E18, MARK = 0xFFF4EBD0;
    private static final int LABEL = 0xFFE8E0D0, NUMBER = 0xFFF4EBD0;
    private static final int DIE_SIZE = 18, DIE_FACE = 0xFFF0ECE0, DIE_RIM = 0xFF161414, PIP = 0xFF9A0A10;   // bone white, black edges, blood red pips

    /** Our own clock: client ticks while not paused. */
    private static long ticks;
    /** Last values seen, to spot marks crossed. NaN until the first look after joining or picking the die up. */
    private static final double[] seen = {Double.NaN, Double.NaN, Double.NaN, Double.NaN};
    /** Per bar: tick the flash started, and what it says. */
    private static final long[] flashStart = {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2};
    private static final String[] flashText = new String[BARS];

    private WheelOfFortuneHud() {}

    static long ticks() {
        return ticks;
    }

    /** A bar's current value, from the synced client copy of FortuneBars. The one place the HUD reads the bars. */
    static double value(int bar) {
        return net.lukario.circleofinevitability.client.ClientFortuneBars.get(
                net.lukario.circleofinevitability.fate.FortuneBars.Bar.values()[bar]);
    }

    @SubscribeEvent
    public static void onWheelOfFortuneHudClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {                                              // left the world
            java.util.Arrays.fill(seen, Double.NaN);
            ClientWheelRolls.clear();
            return;
        }
        if (minecraft.isPaused()) return;
        ticks++;
        if (WheelHudModel.mode(player) == Mode.HIDDEN) {
            java.util.Arrays.fill(seen, Double.NaN);                       // no flashes for what changed while it was away
            return;
        }
        for (int bar = 0; bar < BARS; bar++) {
            double now = value(bar), before = seen[bar];
            seen[bar] = now;
            if (Double.isNaN(before)) continue;
            boolean spent = WheelHudModel.spent(bar, before, now);
            double mark = WheelHudModel.crossed(bar, before, now);
            if (spent || mark >= 0) {
                flashStart[bar] = ticks;
                flashText[bar] = WheelHudModel.flashText(bar, mark, spent);
            }
        }
    }

    // Called every frame by HudLayerHook.
    public static void render(GuiGraphicsExtractor g) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null) return;
        Mode mode = WheelHudModel.mode(player);
        if (mode == Mode.HIDDEN) return;

        Font font = minecraft.font;
        int labelWidth = 0;
        for (String label : LABELS) labelWidth = Math.max(labelWidth, font.width(label));
        int numberWidth = font.width("200");
        int width = PAD + labelWidth + GAP + BAR_WIDTH + GAP + numberWidth + PAD;
        int height = PAD * 2 + BARS * ROW - 1;
        int right = g.guiWidth() - EDGE, x = right - width;
        int y = g.guiHeight() - EDGE - height;

        g.fill(x, y, right, y + height, shade(PANEL, mode));
        for (int bar = 0; bar < BARS; bar++) {
            int rowY = y + PAD + bar * ROW;
            double value = value(bar);
            float flash = WheelHudModel.flash((int) Math.min(Integer.MAX_VALUE, ticks - flashStart[bar]));

            g.text(font, LABELS[bar], x + PAD, rowY, shade(brighten(LABEL, flash), mode), true);

            int barX = x + PAD + labelWidth + GAP, barY = rowY + 2;
            g.fill(barX - 1, barY - 1, barX + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1, shade(BORDER, mode));
            g.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, shade(TRACK, mode));
            int filled = WheelHudModel.fill(bar, value, BAR_WIDTH);
            if (filled > 0) g.fillGradient(barX, barY, barX + filled, barY + BAR_HEIGHT,
                    shade(brighten(HIGHLIGHTS[bar], flash), mode), shade(brighten(COLOURS[bar], flash), mode));
            for (double mark : MARKS[bar]) {                               // tick marks inside the bar (not at its end)
                int at = WheelHudModel.markAt(bar, mark, BAR_WIDTH);
                if (at > 0 && at < BAR_WIDTH) g.fill(barX + at, barY - 1, barX + at + 1, barY + BAR_HEIGHT + 1,
                        shade(withAlpha(MARK, 0.55f), mode));
            }
            if (flash > 0) g.fill(barX - 1, barY - 1, barX + BAR_WIDTH + 1, barY + BAR_HEIGHT + 1,
                    withAlpha(0xFFFFFFFF, flash * 0.35f));

            String number = String.valueOf((int) Math.floor(value));
            g.text(font, number, right - PAD - font.width(number), rowY, shade(brighten(NUMBER, flash), mode), true);

            if (flash > 0 && flashText[bar] != null) {                     // why it flashed, just left of the panel
                String why = flashText[bar];
                g.text(font, why, x - 3 - font.width(why), rowY, withAlpha(brighten(COLOURS[bar], 0.3f), Math.min(1f, flash * 2)), true);
            }
        }
        renderRoll(g, font, right, y, mode);
    }

    /** The last roll above the panel: a tumbling die face, then the face rolled and what it gave. */
    private static void renderRoll(GuiGraphicsExtractor g, Font font, int right, int panelTop, Mode mode) {
        int face = ClientWheelRolls.lastFace(), age = ClientWheelRolls.age();
        if (face < 1 || !WheelHudModel.popupShown(age)) return;
        float alpha = WheelHudModel.popupAlpha(age);
        int shown = WheelHudModel.shownFace(face, age, ClientWheelRolls.seed());
        boolean settled = age >= TUMBLE_TICKS;

        int dieX = right - DIE_SIZE, dieY = panelTop - 3 - DIE_SIZE;
        if (!settled) dieY -= (age % 4 < 2 ? 2 : 0);                       // a small hop while it tumbles
        drawFace(g, dieX, dieY, shown, alpha, mode);

        String text = settled ? WheelHudModel.faceText(face) + (ClientWheelRolls.lastForced() ? " (Cast)" : "") : "Rolling...";
        int colour = settled ? WheelHudModel.faceColour(face) : LABEL;
        g.text(font, text, dieX - 4 - font.width(text), dieY + (DIE_SIZE - 8) / 2, shade(withAlpha(colour, alpha), mode), true);
    }

    /** One die face: ivory square with a gold rim and dark pips. */
    private static void drawFace(GuiGraphicsExtractor g, int x, int y, int face, float alpha, Mode mode) {
        g.fill(x, y, x + DIE_SIZE, y + DIE_SIZE, shade(withAlpha(DIE_RIM, alpha), mode));
        g.fill(x + 1, y + 1, x + DIE_SIZE - 1, y + DIE_SIZE - 1, shade(withAlpha(DIE_FACE, alpha), mode));
        int cell = (DIE_SIZE - 2) / 3, pip = 3;                            // 16 / 3 = 5 px cells, 3 px pips
        for (int spot : WheelHudModel.pips(face)) {
            int px = x + 1 + (spot % 3) * cell + (cell - pip) / 2 + 1;
            int py = y + 1 + (spot / 3) * cell + (cell - pip) / 2 + 1;
            g.fill(px, py, px + pip, py + pip, shade(withAlpha(PIP, alpha), mode));
        }
    }
}
