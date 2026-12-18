package net.lukario.circleofinevitability.client.hanged_man;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManActionPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManControls.Action;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.HangedManSoulsPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Hanged Man's soul screen (sneak + right-click the glove): the three slots on top, every soul below, and buttons for the soul you pick.
 * It only shows HangedManClientSouls and sends HangedManActionPacket; the server does the change and syncs back, so
 * what you see is always what the glove holds. Same look as AbilityListScreen.
 *
 *   click a slot          R uses that slot             right-click a slot   empty it
 *   click a soul          pick it (its buttons light)   1 / 2 / 3            put the picked soul in that slot
 *   Release / Recall      let it out / send it back     Attack / Guard       its servant hunts / stays by you
 *   Recall all, Release slotted (the footer)
 */
public final class HangedManScreen extends Screen {
    private static final int ROW = 24, HEADER = 26, SLOT_H = 34, BAR = 26, FOOTER = 30;
    private static final int GOLD = 0xFFD1A94B, TEXT = 0xFFF4EBD0, DIM = 0xFFB4A7BD, LOCKED = 0xFF6E6676;
    private static final int SOUL = 0xFF5FD3C8, PANEL = 0xF21C1820, ROW_BG = 0xFF25212B, ROW_HOVER = 0xFF38313F;
    private static final int PICKED = 0xFF2E4A4C, ACCENT = 0xFF2A7F86;

    private @Nullable UUID picked;
    private @Nullable UUID discardAsked;                        // Discard was clicked once for this soul: the next click does it
    private int scroll;

    /** A clickable box drawn this frame. */
    private record Button(int x0, int y0, int x1, int y1, String label, boolean enabled, Runnable onClick) {
        boolean over(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    private final List<Button> buttons = new ArrayList<>();

    private HangedManScreen() {
        super(Component.literal("The Hanged Man"));
    }

    public static void open() {
        Minecraft.getInstance().gui.setScreen(new HangedManScreen());
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------- layout

    private int panelWidth() { return Math.min(400, width - 24); }
    private int left() { return (width - panelWidth()) / 2; }
    private int visible() {
        int souls = Math.max(3, HangedManClientSouls.count());
        return Math.max(2, Math.min(souls, (height - 24 - HEADER - SLOT_H - BAR - FOOTER - 12) / ROW));
    }
    private int top() { return Math.max(8, (height - (HEADER + SLOT_H + 6 + visible() * ROW + BAR + FOOTER)) / 2); }
    private int slotsTop() { return top() + HEADER; }
    private int rowsTop() { return slotsTop() + SLOT_H + 6; }
    private int rowsBottom() { return rowsTop() + visible() * ROW; }
    private void clamp() { scroll = Math.clamp(scroll, 0, Math.max(0, HangedManClientSouls.count() - visible())); }

    private int slotWidth() { return (panelWidth() - 12 - 2 * 6) / 3; }
    private int slotLeft(int slot) { return left() + 6 + slot * (slotWidth() + 6); }

    private int slotAt(double x, double y) {
        if (y < slotsTop() || y >= slotsTop() + SLOT_H) return -1;
        for (int i = 0; i < 3; i++) if (x >= slotLeft(i) && x < slotLeft(i) + slotWidth()) return i;
        return -1;
    }

    private int rowAt(double x, double y) {
        if (x < left() + 6 || x >= left() + panelWidth() - 6 || y < rowsTop() || y >= rowsBottom()) return -1;
        int index = scroll + (int) ((y - rowsTop()) / ROW);
        return index < HangedManClientSouls.count() ? index : -1;
    }

    // ---------- data

    private HangedManSoulsPacket.@Nullable Entry pickedSoul() {
        if (picked == null) return null;
        for (HangedManSoulsPacket.Entry soul : HangedManClientSouls.souls()) if (soul.id().equals(picked)) return soul;
        picked = null;                                         // lost meanwhile
        return null;
    }

    /** True if slot 'slot' holds this soul (one soul may fill several slots). */
    private static boolean holds(int slot, UUID id) {
        HangedManSoulsPacket.Entry soul = HangedManClientSouls.slot(slot);
        return soul != null && soul.id().equals(id);
    }

    /** "Slot 1", "Slots 1, 3" or "" for the slots this soul fills. */
    private static String slotsTag(UUID id) {
        StringBuilder in = new StringBuilder();
        int n = 0;
        for (int i = 0; i < 3; i++) if (holds(i, id)) { in.append(n++ == 0 ? "" : ", ").append(i + 1); }
        return n == 0 ? "" : (n == 1 ? "Slot " : "Slots ") + in;
    }

    private static void send(Action action, @Nullable UUID soul, int arg) {
        PacketHandler.sendToServer(new HangedManActionPacket(action, soul, arg));
    }

    private static String detail(HangedManSoulsPacket.Entry soul) {
        String where = soul.out() ? "Out, " + (soul.guard() ? "guarding" : "attacking") : "In the glove";
        String pathway = soul.pathway().isEmpty() ? "" : soul.pathway() + " " + soul.sequence() + "  ";
        return pathway + where;
    }

    // ---------- input

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll -= (int) Math.signum(dy) * 2;
        clamp();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        int slot = slotAt(x, y);
        if (slot >= 0) {
            if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) send(Action.CLEAR_SLOT, null, slot);
            else if (picked != null && !holds(slot, picked) && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT)
                send(Action.SLOT, picked, slot);
            return true;
        }
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        for (Button button : buttons) {
            if (button.over(x, y)) {
                if (button.enabled()) button.onClick().run();
                return true;
            }
        }
        int row = rowAt(x, y);
        if (row >= 0) {
            UUID id = HangedManClientSouls.souls().get(row).id();
            picked = id.equals(picked) ? null : id;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - GLFW.GLFW_KEY_1;
        if (number >= 0 && number < 3 && picked != null) {
            send(Action.SLOT, picked, number);
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_DOWN) { scroll++; clamp(); return true; }
        if (event.key() == GLFW.GLFW_KEY_UP) { scroll--; clamp(); return true; }
        return super.keyPressed(event);                        // Esc closes
    }

    private static boolean hasShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        clamp();
        buttons.clear();
        int x = left(), w = panelWidth(), y = top();
        List<HangedManSoulsPacket.Entry> souls = HangedManClientSouls.souls();
        int panelBottom = rowsBottom() + BAR + FOOTER;

        g.fillGradient(0, 0, width, height, 0x88000000, 0xAA000000);
        g.fill(x, y, x + w, panelBottom, PANEL);
        g.fill(x, y, x + w, y + 2, ACCENT);
        g.text(font, title.getString(), x + 10, y + 9, TEXT);
        String count = souls.size() + " / 33 souls";
        g.text(font, count, x + w - 10 - font.width(count), y + 9, DIM);

        // the three slots
        int selected = HangedManClientSouls.selected();
        int hoverSlot = slotAt(mx, my);
        for (int i = 0; i < 3; i++) {
            int sx = slotLeft(i), sy = slotsTop(), sw = slotWidth();
            HangedManSoulsPacket.Entry soul = HangedManClientSouls.slot(i);
            g.fill(sx, sy, sx + sw, sy + SLOT_H, i == hoverSlot ? ROW_HOVER : ROW_BG);
            if ((selected >> i & 1) != 0) {
                g.fill(sx, sy, sx + sw, sy + 1, GOLD);
                g.fill(sx, sy + SLOT_H - 1, sx + sw, sy + SLOT_H, GOLD);
                g.fill(sx, sy, sx + 1, sy + SLOT_H, GOLD);
                g.fill(sx + sw - 1, sy, sx + sw, sy + SLOT_H, GOLD);
            }
            boolean fires = (selected >> i & 1) != 0;
            g.text(font, "Slot " + (i + 1) + (fires ? "  (R)" : ""), sx + 5, sy + 4, fires ? GOLD : DIM);
            g.text(font, font.plainSubstrByWidth(soul == null ? "Empty" : soul.name(), sw - 10), sx + 5, sy + 17,
                    soul == null ? LOCKED : soul.out() ? SOUL : TEXT);
            if (i == hoverSlot) {
                String tip = (soul == null ? "Empty" : soul.name() + "\n" + detail(soul))
                        + "\nClick: put the picked soul here\nRight-click: empty it";
                g.setTooltipForNextFrame(font, font.split(Component.literal(tip), Math.min(260, width - 24)), mx, my);
            }
        }

        // the souls
        int hovered = rowAt(mx, my);
        for (int n = 0; n < visible() && scroll + n < souls.size(); n++) {
            int index = scroll + n;
            HangedManSoulsPacket.Entry soul = souls.get(index);
            int yy = rowsTop() + n * ROW;
            boolean isPicked = soul.id().equals(picked);
            g.fill(x + 6, yy, x + w - 6, yy + ROW - 1, isPicked ? PICKED : index == hovered ? ROW_HOVER : ROW_BG);
            if (isPicked) g.fill(x + 6, yy, x + 8, yy + ROW - 1, SOUL);
            String tag = slotsTag(soul.id());
            int right = x + w - 12 - (tag.isEmpty() ? 0 : font.width(tag) + 6);
            g.text(font, font.plainSubstrByWidth(soul.name() + (soul.baby() ? " (young)" : ""), right - x - 14), x + 12, yy + 3, soul.out() ? SOUL : TEXT);
            g.text(font, font.plainSubstrByWidth(detail(soul), right - x - 14), x + 12, yy + 13, DIM);
            if (!tag.isEmpty()) g.text(font, tag, x + w - 12 - font.width(tag), yy + 8, GOLD);
        }
        if (souls.isEmpty())
            g.centeredText(font, "No souls yet. Kill a Beyonder with the glove in hand.", width / 2, rowsTop() + 8, DIM);
        if (souls.size() > visible()) {
            int track = visible() * ROW, thumb = Math.max(8, track * visible() / souls.size());
            int sy = rowsTop() + (track - thumb) * scroll / Math.max(1, souls.size() - visible());
            g.fill(x + w - 4, sy, x + w - 1, sy + thumb, SOUL);
        }

        // the picked soul's buttons
        HangedManSoulsPacket.Entry soul = pickedSoul();
        int by = rowsBottom() + 5, bx = x + 6;
        boolean has = soul != null;
        UUID id = has ? soul.id() : null;
        for (int i = 0; i < 3; i++) {
            final int slot = i;
            bx = button(g, mx, my, bx, by, "Slot " + (i + 1), has && !holds(i, id), () -> send(Action.SLOT, id, slot));
        }
        bx += 6;
        if (has && soul.out()) bx = button(g, mx, my, bx, by, "Recall", true, () -> send(Action.RECALL, id, 0));
        else bx = button(g, mx, my, bx, by, "Release", has, () -> send(Action.RELEASE, id, 0));
        boolean guard = has && soul.guard();
        button(g, mx, my, bx, by, guard ? "Guard" : "Attack", has, () -> send(Action.GUARD, id, guard ? 0 : 1));

        // the footer
        int fy = rowsBottom() + BAR + 6;
        boolean anyOut = false, slottedIn = false;
        for (HangedManSoulsPacket.Entry one : souls) anyOut |= one.out();
        for (int i = 0; i < 3; i++) {
            HangedManSoulsPacket.Entry one = HangedManClientSouls.slot(i);
            slottedIn |= one != null && !one.out();
        }
        int fx = button(g, mx, my, x + 6, fy, "Recall all", anyOut, () -> send(Action.RECALL_ALL, null, 0));
        fx = button(g, mx, my, fx, fy, "Release slotted", slottedIn, () -> send(Action.RELEASE_SLOTTED, null, 0));
        boolean asked = has && id.equals(discardAsked);
        fx = button(g, mx, my, fx + 6, fy, asked ? "Sure? Discard" : "Discard", has, () -> {
            if (id.equals(discardAsked)) {
                send(Action.DISCARD, id, 0);
                discardAsked = null;
                picked = null;
            } else discardAsked = id;
        });
        String hint = has ? (asked ? "Gone for good: you get its characteristic" : "1-3: slot it") : "Pick a soul";
        g.text(font, font.plainSubstrByWidth(hint, Math.max(10, x + w - 10 - fx)), fx + 4, fy + 5, DIM);

        for (Button b : buttons) {
            if (b.over(mx, my) && b.label().equals("Attack")) g.setTooltipForNextFrame(font,
                    font.split(Component.literal("Attack: it hunts your foes.\nClick for Guard: it stays by you and fights only what threatens you."), 260), mx, my);
            if (b.over(mx, my) && b.label().equals("Guard")) g.setTooltipForNextFrame(font,
                    font.split(Component.literal("Guard: it stays by you and fights only what threatens you.\nClick for Attack: it hunts your foes."), 260), mx, my);
        }
    }

    /** Draws a button at (x, y) and remembers it for clicks. Returns where the next one goes. */
    private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, boolean enabled, Runnable onClick) {
        int w = font.width(label) + 12;
        Button b = new Button(x, y, x + w, y + 16, label, enabled, onClick);
        buttons.add(b);
        boolean hover = enabled && b.over(mx, my);
        g.fill(x, y, x + w, y + 16, !enabled ? 0xFF3A3340 : hover ? 0xFF3A9AA2 : ACCENT);
        g.centeredText(font, label, x + w / 2, y + 4, enabled ? TEXT : LOCKED);
        return x + w + 4;
    }
}
