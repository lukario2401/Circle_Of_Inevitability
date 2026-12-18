package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.network.COpenAbilityListPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SAbilityListChoicePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Generic scrollable pick list used by every menu/AbilityList. Define lists on the server; edit here only to change
 * how all of them look. One pick: a click sends it. Several: clicks toggle rows, the button or Enter sends them.
 */
public final class AbilityListScreen extends Screen {
    private static final int ROW = 26;
    private static final int HEADER = 30;
    private static final int FOOTER = 34;
    private static final int GOLD = 0xFFD1A94B;
    private static final int TEXT = 0xFFF4EBD0;
    private static final int DIM = 0xFFB4A7BD;
    private static final int LOCKED = 0xFF6E6676;

    private final COpenAbilityListPacket list;
    private final List<Integer> picks = new ArrayList<>();
    private final Map<String, Optional<Identifier>> icons = new HashMap<>();
    private int scroll;
    private int sideScroll;
    private boolean answered;

    private AbilityListScreen(COpenAbilityListPacket list) {
        super(Component.literal(list.title()));
        this.list = list;
        if (list.keepPicks() && list.maxPicks() > 1)                       // a standing selection: its rows start ticked
            for (int i = 0; i < list.rows().size() && picks.size() < list.maxPicks(); i++)
                if (list.rows().get(i).marked() && !list.rows().get(i).locked()) picks.add(i);
    }

    /** Sends the ticked rows; with none ticked, a keepPicks list sends "none" (clear), any other sends nothing. */
    private void confirm() {
        if (!picks.isEmpty()) send(List.copyOf(picks));
        else if (list.keepPicks()) send(List.of(net.lukario.circleofinevitability.menu.AbilityList.NONE_PICK));
    }

    public static void open(COpenAbilityListPacket list) {
        Minecraft.getInstance().gui.setScreen(new AbilityListScreen(list));
    }

    @Override public boolean isPauseScreen() { return false; }

    private boolean multi() { return list.maxPicks() > 1; }
    private static final int SIDE_WIDTH = 140;
    private static final int GAP = 8;

    private boolean hasSide() { return !list.sideTitle().isEmpty(); }
    private int panelWidth() { return Math.min(380, width - 24 - (hasSide() ? SIDE_WIDTH + GAP : 0)); }
    private int left() { return (width - panelWidth() - (hasSide() ? SIDE_WIDTH + GAP : 0)) / 2; }
    private int sideLeft() { return left() + panelWidth() + GAP; }
    private int visible() {
        int rows = Math.max(list.rows().size(), hasSide() ? Math.max(3, list.sideRows().size()) : 0);
        return Math.max(1, Math.min(rows, (height - 40 - HEADER - FOOTER) / ROW));
    }

    private int sideAt(double x, double y) {
        if (!hasSide() || x < sideLeft() + 6 || x >= sideLeft() + SIDE_WIDTH - 6 || y < rowsTop() || y >= bottom()) return -1;
        int index = sideScroll + (int) ((y - rowsTop()) / ROW);
        return index < list.sideRows().size() ? index : -1;
    }
    private int top() { return Math.max(12, (height - (HEADER + visible() * ROW + FOOTER)) / 2); }
    private int rowsTop() { return top() + HEADER; }
    private int bottom() { return rowsTop() + visible() * ROW; }
    private void clamp() {
        scroll = Math.clamp(scroll, 0, Math.max(0, list.rows().size() - visible()));
        sideScroll = Math.clamp(sideScroll, 0, Math.max(0, list.sideRows().size() - visible()));
    }

    /** The confirm button: x0, y0, x1, y1. */
    private int[] button() {
        int w = Math.max(70, font.width(buttonLabel()) + 16);
        int x1 = left() + panelWidth() - 8, y0 = bottom() + 8;
        return new int[]{x1 - w, y0, x1, y0 + 18};
    }

    private String buttonLabel() {
        return list.confirmLabel() + " (" + picks.size() + "/" + list.maxPicks() + ")";
    }

    private int rowAt(double x, double y) {
        if (x < left() + 6 || x >= left() + panelWidth() - 6 || y < rowsTop() || y >= bottom()) return -1;
        int index = scroll + (int) ((y - rowsTop()) / ROW);
        return index < list.rows().size() ? index : -1;
    }

    private void send(List<Integer> chosen) {
        answered = true;
        PacketHandler.sendToServer(new SAbilityListChoicePacket(list.listId(), chosen));
        onClose();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (hasSide() && x >= sideLeft()) sideScroll -= (int) Math.signum(dy) * 2;
        else scroll -= (int) Math.signum(dy) * 2;
        clamp();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && list.altPick()) {
            int index = rowAt(event.x(), event.y());
            if (index >= 0) send(List.of(net.lukario.circleofinevitability.menu.AbilityList.ALT_PICK, index));
            return true;
        }
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        int side = sideAt(event.x(), event.y());
        if (side >= 0) {
            send(List.of(net.lukario.circleofinevitability.menu.AbilityList.SIDE_PICK, side));
            return true;
        }
        int[] b = button();
        if (multi() && event.x() >= b[0] && event.x() < b[2] && event.y() >= b[1] && event.y() < b[3]) {
            confirm();
            return true;
        }
        int index = rowAt(event.x(), event.y());
        if (index < 0 || list.rows().get(index).locked()) return true;
        if (!multi()) {
            send(List.of(index));
        } else if (picks.contains(index)) {
            picks.remove(Integer.valueOf(index));
        } else if (picks.size() < list.maxPicks()) {
            picks.add(index);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (multi() && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)
                && (!picks.isEmpty() || list.keepPicks())) {
            confirm();
            return true;
        }
        int number = event.key() - GLFW.GLFW_KEY_1;                          // 1..9 pick a row, as on a ring
        if (!multi() && number >= 0 && number < 9 && number < list.rows().size()) {
            if (!list.rows().get(number).locked()) send(List.of(number));
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_DOWN || event.key() == GLFW.GLFW_KEY_PAGE_DOWN) { scroll += event.key() == GLFW.GLFW_KEY_DOWN ? 1 : visible(); clamp(); return true; }
        if (event.key() == GLFW.GLFW_KEY_UP || event.key() == GLFW.GLFW_KEY_PAGE_UP) { scroll -= event.key() == GLFW.GLFW_KEY_UP ? 1 : visible(); clamp(); return true; }
        return super.keyPressed(event);                                       // Esc closes
    }

    @Override
    public void removed() {
        if (!answered) {
            answered = true;
            PacketHandler.sendToServer(new SAbilityListChoicePacket(list.listId(), List.of()));
        }
        super.removed();
    }

    private Optional<Identifier> icon(String texture) {
        if (texture.isEmpty()) return Optional.empty();
        return icons.computeIfAbsent(texture, t -> {
            Identifier id = Identifier.tryParse(t);
            return id != null && minecraft.getResourceManager().getResource(id).isPresent() ? Optional.of(id) : Optional.empty();
        });
    }

    /** The enchanting table's glyphs (the "alt" font), for lists in a mystical language. */
    private static final net.minecraft.network.chat.FontDescription GLYPHS =
            new net.minecraft.network.chat.FontDescription.Resource(Identifier.withDefaultNamespace("alt"));

    private void line(GuiGraphicsExtractor g, String text, boolean glyph, int x, int y, int color) {
        if (!glyph) g.text(font, text, x, y, color);
        else g.text(font, Component.literal(text).withStyle(style -> style.withFont(GLYPHS)), x, y, color);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        clamp();
        int x = left(), w = panelWidth(), y = top(), rowsTop = rowsTop(), bottom = bottom();
        g.fillGradient(0, 0, width, height, 0x88000000, 0xAA000000);
        g.fill(x, y, x + w, bottom + FOOTER, 0xF21C1820);
        g.fill(x, y, x + w, y + 2, 0xFF8A1C2C);
        g.text(font, font.plainSubstrByWidth(title.getString(), w - 20), x + 10, y + 10, TEXT);
        int hovered = rowAt(mx, my);
        for (int n = 0; n < visible() && scroll + n < list.rows().size(); n++) {
            int index = scroll + n;
            COpenAbilityListPacket.Row row = list.rows().get(index);
            int yy = rowsTop + n * ROW;
            boolean picked = picks.contains(index);
            int bg = picked ? 0xFF5A2430 : row.marked() ? 0xFF4C4028 : index == hovered && !row.locked() ? 0xFF38313F : 0xFF25212B;
            g.fill(x + 6, yy, x + w - 6, yy + ROW - 1, bg);
            if (picked) g.fill(x + 6, yy, x + 8, yy + ROW - 1, GOLD);
            int tx = x + 12;
            Optional<Identifier> icon = icon(row.icon());
            if (icon.isPresent()) {
                float shade = row.locked() ? .35f : 1f;
                g.blit(RenderPipelines.GUI_TEXTURED, icon.get(), tx, yy + 4, 0f, 0f, 18, 18, 18, 18, 18, 18,
                        ARGB.colorFromFloat(1f, shade, shade, shade));
                tx += 24;
            }
            int right = x + w - (multi() ? 28 : 12);
            boolean glyph = list.glyphs() && index != hovered;
            line(g, font.plainSubstrByWidth(row.name(), Math.max(20, right - tx)), glyph, tx, yy + 4, row.locked() ? LOCKED : TEXT);
            if (!row.detail().isEmpty())
                line(g, font.plainSubstrByWidth(row.detail(), Math.max(20, right - tx)), glyph, tx, yy + 14,
                        row.locked() ? LOCKED : row.marked() ? GOLD : DIM);
            if (multi() && !row.locked()) g.text(font, picked ? "☑" : "☐", x + w - 22, yy + 9, picked ? GOLD : DIM);
            if (index == hovered) {
                String tip = row.name() + (row.detail().isEmpty() ? "" : "\n" + row.detail())
                        + (row.description().isEmpty() ? "" : "\n" + row.description());
                g.setTooltipForNextFrame(font, font.split(Component.literal(tip), Math.min(280, width - 24)), mx, my);
            }
        }
        if (list.rows().isEmpty()) g.centeredText(font, "Nothing here.", width / 2, rowsTop + 8, DIM);
        if (list.rows().size() > visible()) {
            int track = visible() * ROW, thumb = Math.max(8, track * visible() / list.rows().size());
            int sy = rowsTop + (track - thumb) * scroll / Math.max(1, list.rows().size() - visible());
            g.fill(x + w - 4, sy, x + w - 1, sy + thumb, GOLD);
        }
        if (hasSide()) {
            int sx = sideLeft();
            g.fill(sx, y, sx + SIDE_WIDTH, bottom + FOOTER, 0xF21C1820);
            g.fill(sx, y, sx + SIDE_WIDTH, y + 2, GOLD);
            g.text(font, font.plainSubstrByWidth(list.sideTitle(), SIDE_WIDTH - 16), sx + 8, y + 10, GOLD);
            int sideHover = sideAt(mx, my);
            for (int n = 0; n < visible() && sideScroll + n < list.sideRows().size(); n++) {
                int index = sideScroll + n;
                COpenAbilityListPacket.Row row = list.sideRows().get(index);
                int yy = rowsTop + n * ROW;
                g.fill(sx + 6, yy, sx + SIDE_WIDTH - 6, yy + ROW - 1,
                        row.marked() ? 0xFF4C4028 : index == sideHover ? 0xFF38313F : 0xFF25212B);
                if (row.marked()) g.fill(sx + 6, yy, sx + 8, yy + ROW - 1, GOLD);
                int tx = sx + 10;
                Optional<Identifier> icon = icon(row.icon());
                if (icon.isPresent()) {
                    g.blit(RenderPipelines.GUI_TEXTURED, icon.get(), tx, yy + 4, 0f, 0f, 18, 18, 18, 18, 18, 18, 0xFFFFFFFF);
                    tx += 22;
                }
                g.text(font, font.plainSubstrByWidth(row.name(), sx + SIDE_WIDTH - 10 - tx), tx, yy + 4, TEXT);
                if (!row.detail().isEmpty())
                    g.text(font, font.plainSubstrByWidth(row.detail(), sx + SIDE_WIDTH - 10 - tx), tx, yy + 14, row.marked() ? GOLD : DIM);
                if (index == sideHover)
                    g.setTooltipForNextFrame(font, font.split(Component.literal(row.name()
                            + (row.detail().isEmpty() ? "" : "\n" + row.detail())
                            + (row.description().isEmpty() ? "" : "\n" + row.description())), Math.min(280, width - 24)), mx, my);
            }
            if (list.sideRows().isEmpty()) g.text(font, "None yet", sx + 10, rowsTop + 6, DIM);
            else if (list.sideRows().size() > visible()) {
                int track = visible() * ROW, thumb = Math.max(8, track * visible() / list.sideRows().size());
                int sy = rowsTop + (track - thumb) * sideScroll / Math.max(1, list.sideRows().size() - visible());
                g.fill(sx + SIDE_WIDTH - 4, sy, sx + SIDE_WIDTH - 1, sy + thumb, GOLD);
                int below = list.sideRows().size() - visible() - sideScroll;
                if (below > 0) g.text(font, "+" + below + " more (scroll)", sx + 10, bottom + 13, DIM);
            }
        }
        String hint = !list.hint().isEmpty() ? list.hint()
                : multi() ? "Click to pick up to " + list.maxPicks() + "   Scroll: browse   Esc: none"
                : "Click or 1-9 to pick   Scroll: browse   Esc: none";
        int hintWidth = multi() ? button()[0] - x - 16 : w - 20;
        g.text(font, font.plainSubstrByWidth(hint, Math.max(20, hintWidth)), x + 10, bottom + 13, DIM);
        if (multi()) {
            int[] b = button();
            boolean ready = !picks.isEmpty() || list.keepPicks();
            boolean hover = mx >= b[0] && mx < b[2] && my >= b[1] && my < b[3];
            g.fill(b[0], b[1], b[2], b[3], ready ? (hover ? 0xFFA0283C : 0xFF7E1F30) : 0xFF3A3340);
            g.centeredText(font, buttonLabel(), (b[0] + b[2]) / 2, b[1] + 5, ready ? TEXT : LOCKED);
        }
    }
}
