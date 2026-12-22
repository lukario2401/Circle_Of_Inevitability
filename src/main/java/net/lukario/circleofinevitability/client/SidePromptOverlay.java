package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SSidePromptPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * The question at the side of the screen (combat/SidePrompt): a slim panel on the right edge, its time running out as a
 * line along its foot, and the two keys that answer it. Drawn by HudLayerHook, so F1 hides it (the keys still answer).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SidePromptOverlay {

    private static final int WIDTH = 150, PAD = 6, LINE = 10;
    private static final int BACK = 0xD0141418, EDGE = 0xFFA6A6A6, TITLE = 0xFFF0F0F0, TEXT = 0xFFC8C8C8;
    private static final int YES = 0xFF8FD08F, NO = 0xFFE08A8A, LAST = 0xFFE05555;

    private static String title = "";
    private static List<String> lines = List.of();
    private static ItemStack item = ItemStack.EMPTY;
    private static int left, total = 1;

    private SidePromptOverlay() {}

    public static void show(String newTitle, List<String> newLines, ItemStack newItem, int ticks) {
        title = newTitle;
        lines = newLines;
        item = newItem;
        left = ticks;
        total = Math.max(1, ticks);
    }

    public static boolean isShown() {
        return left > 0;
    }

    /** Polled each client tick by ClientForgeHandler. 'gameplay': no screen is open. */
    public static void pollKeys(boolean gameplay) {
        boolean yes = CameraChordInput.click(SidePromptKeybindClient.ACCEPT_KEY);
        boolean no = CameraChordInput.click(SidePromptKeybindClient.REFUSE_KEY);
        if (!gameplay || !isShown() || yes == no) return;
        PacketHandler.sendToServer(new SSidePromptPacket(yes));
        left = 0;
    }

    @SubscribeEvent
    public static void onSidePromptClientTick(TickEvent.ClientTickEvent.Post event) {
        if (left <= 0) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) left = 0;
        else if (!minecraft.isPaused()) left--;
    }

    public static void render(GuiGraphicsExtractor graphics) {
        if (left <= 0) return;
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> text = new ArrayList<>();
        for (String line : lines) text.addAll(font.split(Component.literal(line), WIDTH - PAD * 2));
        int height = PAD * 2 + 20 + text.size() * LINE + LINE + 6;
        int x = graphics.guiWidth() - WIDTH - 4, y = Math.max(4, (graphics.guiHeight() - height) / 2);

        graphics.fill(x, y, x + WIDTH, y + height, BACK);
        graphics.fill(x, y, x + 2, y + height, EDGE);
        int titleX = x + PAD + 2;
        if (!item.isEmpty()) {
            graphics.fakeItem(item, titleX, y + PAD - 2);
            graphics.itemDecorations(font, item, titleX, y + PAD - 2);
            titleX += 20;
        }
        graphics.text(font, title, titleX, y + PAD + 2, TITLE, true);
        int row = y + PAD + 20;
        for (FormattedCharSequence line : text) {
            graphics.text(font, line, x + PAD + 2, row, TEXT, false);
            row += LINE;
        }
        row += 4;
        String yes = "[" + SidePromptKeybindClient.ACCEPT_KEY.getTranslatedKeyMessage().getString() + "] Accept";
        String no = "[" + SidePromptKeybindClient.REFUSE_KEY.getTranslatedKeyMessage().getString() + "] Refuse";
        graphics.text(font, yes, x + PAD + 2, row, YES, true);
        graphics.text(font, no, x + WIDTH - PAD - font.width(no), row, NO, true);
        int bar = (int) ((WIDTH - 2) * (left / (float) total));
        graphics.fill(x + 2, y + height - 2, x + 2 + bar, y + height, left < total / 4 ? LAST : EDGE);
    }
}
