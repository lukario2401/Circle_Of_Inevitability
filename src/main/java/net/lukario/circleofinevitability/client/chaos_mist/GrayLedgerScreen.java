package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMist;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistTuning;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedger.Action;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedger.Line;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedger.Section;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerActionPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedgerPacket;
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

/**
 * The Gray Ledger (sneak + R with the Mist Sphere and no enemy near): every open contract, favour owed to you, debt you
 * owe, guilty mark and brokered conflict, with the time each has left. It only shows GrayLedgerPacket and sends
 * GrayLedgerActionPacket; the server checks and does every change and sends the ledger again, so what you see is
 * always what is so. Same look as the Hanged Man's soul screen, in the mist's grays.
 *
 *   tabs           All, or one section (Tab / Shift + Tab steps through them)
 *   click a line   pick it (its buttons light up)       Up / Down, wheel   scroll
 *   End fairly     an open contract ends now, no breach and no Gray (click twice)
 *   Pay N Gray     a debt you owe is paid off with Gray
 *
 * Times count down here between refreshes; the screen asks for fresh lines every ChaosMistTuning.LEDGER_REFRESH_TICKS.
 */
public final class GrayLedgerScreen extends Screen {
    private static final int ROW = 26, HEADER = 44, TABS = 18, FOOTER = 30, SECTION_ROW = 14;
    private static final int TEXT = 0xFFEDEDED, DIM = 0xFFA6A6AE, LOCKED = 0xFF66666E, MIST = 0xFFD8DCE4;
    private static final int PANEL = 0xF2181A1E, ROW_BG = 0xFF24262B, ROW_HOVER = 0xFF33363D, PICKED = 0xFF3A3F48;
    private static final int ACCENT = 0xFF8A93A3, ACCENT_HOVER = 0xFFA9B2C2, BUTTON_OFF = 0xFF34363C, BAR_BG = 0xFF101114;

    private GrayLedgerPacket state;
    private long receivedAt, askedAt;
    private @Nullable Section tab;                               // null: All
    private @Nullable String pickedKey;
    private @Nullable Section pickedSection;
    private @Nullable String endAsked;                           // "End fairly" clicked once for this contract
    private int scroll;

    /** A clickable box drawn this frame. */
    private record Button(int x0, int y0, int x1, int y1, String label, boolean enabled, Runnable onClick) {
        boolean over(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    /** One row of the list: a section's heading, or a line. */
    private record Row(@Nullable Section heading, @Nullable Line line) {}

    private final List<Button> buttons = new ArrayList<>();

    private GrayLedgerScreen(GrayLedgerPacket state) {
        super(Component.literal("The Gray Ledger"));
        take(state);
    }

    /** From GrayLedgerPacket: opens the ledger, or (refresh) updates the open one. */
    public static void show(GrayLedgerPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof GrayLedgerScreen open) {
            open.take(packet);
            return;
        }
        if (packet.refresh()) {                                   // closed meanwhile: do not reopen, and stop the sends
            send(Action.CLOSE, "");
            return;
        }
        mc.gui.setScreen(new GrayLedgerScreen(packet));
    }

    private void take(GrayLedgerPacket packet) {
        state = packet;
        receivedAt = gameTime();
        askedAt = receivedAt;
        if (picked() == null) {
            pickedKey = null;
            pickedSection = null;
        }
    }

    private static long gameTime() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    private static void send(Action action, String key) {
        PacketHandler.sendToServer(new GrayLedgerActionPacket(action, key));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        send(Action.CLOSE, "");
        super.removed();
    }

    // ---------- data

    private int left(Line line) {
        if (line.ticksLeft() < 0) return -1;
        return (int) Math.max(0, line.ticksLeft() - (gameTime() - receivedAt));
    }

    private static String clock(int ticks) {
        if (ticks < 0) return "no end";
        int seconds = (ticks + 19) / 20;
        if (seconds >= 3600) return seconds / 3600 + "h " + (seconds % 3600) / 60 + "m";
        return seconds / 60 + ":" + String.format("%02d", seconds % 60);
    }

    private double gray() {
        double live = ClientGrayBar.get();
        return live > 0 || state.gray() <= 0 ? live : state.gray();
    }

    private int count(Section section) {
        int n = 0;
        for (Line line : state.lines()) if (line.section() == section) n++;
        return n;
    }

    private @Nullable Line picked() {
        if (pickedKey == null || state == null) return null;
        for (Line line : state.lines())
            if (line.section() == pickedSection && line.key().equals(pickedKey)) return line;
        return null;
    }

    /** The rows shown under the current tab: with headings in All, one section's lines alone otherwise. */
    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        for (Section section : Section.values()) {
            if (tab != null && tab != section) continue;
            boolean any = false;
            for (Line line : state.lines()) {
                if (line.section() != section) continue;
                if (!any && tab == null) rows.add(new Row(section, null));
                any = true;
                rows.add(new Row(null, line));
            }
        }
        return rows;
    }

    // ---------- layout

    private int panelWidth() { return Math.min(440, width - 24); }
    private int left() { return (width - panelWidth()) / 2; }
    private int listHeight() { return Math.max(3 * ROW, Math.min(9 * ROW, height - 24 - HEADER - TABS - FOOTER - 16)); }
    private int top() { return Math.max(8, (height - (HEADER + TABS + listHeight() + FOOTER + 8)) / 2); }
    private int tabsTop() { return top() + HEADER; }
    private int listTop() { return tabsTop() + TABS + 4; }
    private int listBottom() { return listTop() + listHeight(); }

    private static int rowHeight(Row row) { return row.heading() != null ? SECTION_ROW : ROW; }

    private int contentHeight(List<Row> rows) {
        int h = 0;
        for (Row row : rows) h += rowHeight(row);
        return h;
    }

    private void clamp(List<Row> rows) {
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight(rows) - listHeight()));
    }

    /** The line under (x, y) in the list, or null. */
    private @Nullable Line lineAt(List<Row> rows, double x, double y) {
        if (x < left() + 6 || x >= left() + panelWidth() - 6 || y < listTop() || y >= listBottom()) return null;
        int yy = listTop() - scroll;
        for (Row row : rows) {
            int h = rowHeight(row);
            if (y >= yy && y < yy + h) return row.line();
            yy += h;
        }
        return null;
    }

    // ---------- input

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll -= (int) Math.signum(dy) * ROW;
        clamp(rows());
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double x = event.x(), y = event.y();
        for (Button button : buttons) {
            if (button.over(x, y)) {
                if (button.enabled()) button.onClick().run();
                return true;
            }
        }
        Line line = lineAt(rows(), x, y);
        if (line != null) {
            boolean same = line.key().equals(pickedKey) && line.section() == pickedSection;
            pickedKey = same ? null : line.key();
            pickedSection = same ? null : line.section();
            endAsked = null;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_DOWN) { scroll += ROW; clamp(rows()); return true; }
        if (event.key() == GLFW.GLFW_KEY_UP) { scroll -= ROW; clamp(rows()); return true; }
        if (event.key() == GLFW.GLFW_KEY_TAB) {
            Section[] all = Section.values();
            int at = tab == null ? -1 : tab.ordinal();
            at += Minecraft.getInstance().hasShiftDown() ? -1 : 1;
            if (at < -1) at = all.length - 1;
            tab = at < 0 || at >= all.length ? null : all[at];
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);                          // Esc closes
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        long now = gameTime();
        if (now - askedAt >= Math.max(10, ChaosMistTuning.LEDGER_REFRESH_TICKS)) {
            askedAt = now;
            send(Action.REFRESH, "");
        }
        buttons.clear();
        List<Row> rows = rows();
        clamp(rows);
        int x = left(), w = panelWidth(), y = top();
        int panelBottom = listBottom() + FOOTER + 4;

        g.fillGradient(0, 0, width, height, 0x88000000, 0xAA000000);
        g.fill(x, y, x + w, panelBottom, PANEL);
        g.fill(x, y, x + w, y + 2, ACCENT);
        g.text(font, title.getString(), x + 10, y + 8, TEXT);

        // the Gray bar
        double gray = gray(), max = 100;
        String grayText = "Gray " + (int) Math.floor(gray) + " / " + (int) max;
        g.text(font, grayText, x + w - 10 - font.width(grayText), y + 8, MIST);
        int bx0 = x + 10, bx1 = x + w - 10, by = y + 21;
        g.fill(bx0, by, bx1, by + 4, BAR_BG);
        g.fill(bx0, by, bx0 + (int) Math.round((bx1 - bx0) * Math.clamp(gray / max, 0, 1)), by + 4, MIST);

        // the favour call, and a dormant sphere
        int cooldown = (int) Math.max(0, state.callCooldown() - (now - receivedAt));
        String call = cooldown > 0 ? "Favours answer again in " + clock(cooldown) : "Favours answer when you fall below "
                + Math.round(ChaosMistTuning.FAVOUR_CALL_BELOW * 100) + "% health";
        String reach = "within " + (int) (state.awake() ? ChaosMistTuning.FAVOUR_CALL_RADIUS : ChaosMistTuning.FAVOUR_CALL_RADIUS_DORMANT)
                + " blocks" + (state.awake() ? "" : " (sphere asleep)");
        g.text(font, font.plainSubstrByWidth(hasSphere() ? call + ", " + reach : "Whoever owes you comes when you Call In a Favour", w - 20), x + 10, y + 30, DIM);

        // the tabs
        int tx = x + 6, ty = tabsTop();
        tx = tab(g, mx, my, tx, ty, "All " + state.lines().size(), tab == null, () -> { tab = null; scroll = 0; });
        for (Section section : Section.values()) {
            String label = shortName(section) + " " + count(section);
            final Section s = section;
            tx = tab(g, mx, my, tx, ty, label, tab == section, () -> { tab = s; scroll = 0; });
        }

        // the list
        g.fill(x + 6, listTop(), x + w - 6, listBottom(), 0xFF141518);
        Line hovered = lineAt(rows, mx, my);
        Line picked = picked();
        int yy = listTop() - scroll;
        for (Row row : rows) {
            int h = rowHeight(row);
            if (yy >= listTop() && yy + h <= listBottom()) {         // only whole rows: nothing spills past the list
                if (row.heading() != null) {
                    Section s = row.heading();
                    g.text(font, s.title + " (" + count(s) + ")", x + 10, yy + 3, s.color);
                } else drawLine(g, row.line(), x, w, yy, row.line() == hovered, row.line() == picked);
            }
            yy += h;
        }
        if (rows.isEmpty()) g.centeredText(font, emptyText(), width / 2, listTop() + 10, DIM);
        int content = contentHeight(rows);
        if (content > listHeight()) {
            int track = listHeight(), thumb = Math.max(8, track * track / content);
            int sy = listTop() + (track - thumb) * scroll / Math.max(1, content - track);
            g.fill(x + w - 5, sy, x + w - 2, sy + thumb, ACCENT);
        }
        if (hovered != null)
            g.setTooltipForNextFrame(font, font.split(Component.literal(hovered.title() + "\n" + hovered.detail()
                    + "\n" + timeWord(hovered) + clock(left(hovered))), Math.min(280, width - 24)), mx, my);

        // the picked line's buttons
        int fy = listBottom() + 7, fx = x + 6;
        boolean contract = picked != null && picked.section() == Section.CONTRACTS && picked.endable();
        boolean asked = contract && picked.key().equals(endAsked);
        final Line chosen = picked;
        fx = button(g, mx, my, fx, fy, asked ? "Sure? End it" : "End fairly", contract, () -> {
            if (chosen.key().equals(endAsked)) {
                send(Action.END_CONTRACT, chosen.key());
                endAsked = null;
            } else endAsked = chosen.key();
        });
        boolean debt = picked != null && picked.section() == Section.DEBTS && picked.grayCost() >= 0;
        int cost = debt ? picked.grayCost() : 0;
        fx = button(g, mx, my, fx, fy, debt ? "Pay " + cost + " Gray" : "Pay with Gray", debt && gray >= cost,
                () -> send(Action.PAY_DEBT, chosen.key()));
        String hint = hint(picked, asked, debt && gray < cost);
        g.text(font, font.plainSubstrByWidth(hint, Math.max(10, x + w - 10 - fx)), fx + 4, fy + 5, DIM);
    }

    private void drawLine(GuiGraphicsExtractor g, Line line, int x, int w, int yy, boolean hover, boolean isPicked) {
        g.fill(x + 6, yy, x + w - 6, yy + ROW - 1, isPicked ? PICKED : hover ? ROW_HOVER : ROW_BG);
        g.fill(x + 6, yy, x + 8, yy + ROW - 1, line.section().color);
        int ticks = left(line);
        String time = clock(ticks);
        int timeX = x + w - 12 - font.width(time);
        g.text(font, font.plainSubstrByWidth(line.title(), timeX - x - 20), x + 12, yy + 3, line.section().color);
        g.text(font, font.plainSubstrByWidth(line.detail(), x + w - x - 26), x + 12, yy + 13, DIM);
        g.text(font, time, timeX, yy + 3, ticks >= 0 && ticks < 20 * 30 ? 0xFFE08060 : TEXT);
        if (ticks >= 0 && line.totalTicks() > 0) {                // a thin bar of the time left along the bottom
            int bx0 = x + 8, bx1 = x + w - 6;
            double share = Math.clamp(ticks / (double) line.totalTicks(), 0, 1);
            g.fill(bx0, yy + ROW - 3, bx1, yy + ROW - 2, BAR_BG);
            g.fill(bx0, yy + ROW - 3, bx0 + (int) Math.round((bx1 - bx0) * share), yy + ROW - 2, line.section().color);
        }
    }

    private static String shortName(Section section) {
        return switch (section) {
            case CONTRACTS -> "Contracts";
            case FAVOURS -> "Favours";
            case DEBTS -> "Debts";
            case GUILT -> "Guilty";
            case CONFLICTS -> "Conflicts";
        };
    }

    private static String timeWord(Line line) {
        return switch (line.section()) {
            case CONTRACTS -> "Ends in ";
            case FAVOURS -> "Fades in ";
            case DEBTS -> "Due in ";
            case GUILT -> "Guilt gone in ";
            case CONFLICTS -> "They fight for ";
        };
    }

    /** A Chaos Mist Beyonder reads this ledger without the Mist Sphere too: then its keys and its call do nothing. */
    private boolean hasSphere() {
        return this.minecraft.player != null && ChaosMist.onPlayer(this.minecraft.player);
    }

    private String emptyText() {
        if (!hasSphere() && (tab == null || tab == Section.CONFLICTS)) return "Nothing yet. What you arrange is written here.";
        if (tab == null) return "The ledger is empty. Strike a deal: R at a mob with an item in your other hand.";
        return switch (tab) {
            case CONTRACTS -> "No open contracts.";
            case FAVOURS -> "Nobody owes you. Pay a mob more than it asks.";
            case DEBTS -> "You owe nobody.";
            case GUILT -> "Nobody near is guilty. Whatever strikes you will be.";
            case CONFLICTS -> "No conflicts brokered. Double-tap R on one mob, then another.";
        };
    }

    private static String hint(@Nullable Line picked, boolean asked, boolean tooPoor) {
        if (picked == null) return "Pick a line";
        if (asked) return "No breach, no Gray: the deal simply ends";
        if (tooPoor) return "Not enough Gray";
        return switch (picked.section()) {
            case CONTRACTS -> picked.endable() ? "End it early, fairly" : "This one cannot be ended early";
            case FAVOURS -> "Comes to help when you fall low";
            case DEBTS -> "Or offer it an item: that pays first";
            case GUILT -> "Your hits on it do more";
            case CONFLICTS -> "They fight until it ends";
        };
    }

    /** Draws a tab at (x, y) and remembers it for clicks. Returns where the next one goes. */
    private int tab(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, boolean on, Runnable onClick) {
        int w = font.width(label) + 10;
        Button b = new Button(x, y, x + w, y + TABS - 2, label, true, onClick);
        buttons.add(b);
        boolean hover = b.over(mx, my);
        g.fill(x, y, x + w, y + TABS - 2, on ? ACCENT : hover ? ROW_HOVER : ROW_BG);
        g.centeredText(font, label, x + w / 2, y + 4, on ? 0xFF101114 : TEXT);
        return x + w + 3;
    }

    /** Draws a button at (x, y) and remembers it for clicks. Returns where the next one goes. */
    private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, boolean enabled, Runnable onClick) {
        int w = font.width(label) + 12;
        Button b = new Button(x, y, x + w, y + 16, label, enabled, onClick);
        buttons.add(b);
        boolean hover = enabled && b.over(mx, my);
        g.fill(x, y, x + w, y + 16, !enabled ? BUTTON_OFF : hover ? ACCENT_HOVER : ACCENT);
        g.centeredText(font, label, x + w / 2, y + 4, enabled ? 0xFF101114 : LOCKED);
        return x + w + 4;
    }
}
