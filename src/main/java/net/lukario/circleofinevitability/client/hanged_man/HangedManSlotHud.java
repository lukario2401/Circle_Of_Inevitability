package net.lukario.circleofinevitability.client.hanged_man;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedMan;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/**
 * The Hanged Man's three slots in the bottom-left corner, while the glove is anywhere on you: each slot's soul, the one R
 * uses marked, a soul out as a servant in soul blue. Reads HangedManClientSouls; drawn every frame by HudLayerHook.
 * Out of the way of the counters (left of the hotbar) and the timers (right of it), below where chat lines sit.
 */
public final class HangedManSlotHud {
    private static final int LINE = 11, PAD = 3, WIDTH = 110;
    private static final int GOLD = 0xFFD1A94B, TEXT = 0xFFF4EBD0, DIM = 0xFF8A8094, SOUL = 0xFF5FD3C8;

    private HangedManSlotHud() {}

    public static void render(GuiGraphicsExtractor g) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null || !carries(player)) return;
        Font font = minecraft.font;
        int selected = HangedManClientSouls.selected();
        int x = 4, y = g.guiHeight() - 3 * LINE - PAD * 2 - 2;
        g.fill(x, y, x + WIDTH, y + 3 * LINE + PAD * 2, 0x80000000);
        for (int i = 0; i < 3; i++) {
            HangedManSoulsPacket.Entry soul = HangedManClientSouls.slot(i);
            int yy = y + PAD + i * LINE + 1;
            boolean on = (selected >> i & 1) != 0;                      // its soul has an ability R fires
            g.text(font, (on ? "R " : "  ") + (i + 1), x + PAD, yy, on ? GOLD : DIM, true);
            String name = soul == null ? "empty" : soul.name();
            int color = soul == null ? DIM : soul.out() ? SOUL : TEXT;
            g.text(font, font.plainSubstrByWidth(name, WIDTH - 26), x + PAD + 20, yy, color, true);
        }
    }

    /** The glove is somewhere in the player's inventory (hands included). */
    private static boolean carries(Player player) {
        if (HangedMan.awake(player)) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (HangedMan.isGlove(inventory.getItem(i))) return true;
        return false;
    }
}
