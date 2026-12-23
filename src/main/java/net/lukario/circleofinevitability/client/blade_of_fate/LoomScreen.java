package net.lukario.circleofinevitability.client.blade_of_fate;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictLoom;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.network.LoomActionPacket;
import net.lukario.circleofinevitability.network.LoomPacket;
import net.lukario.circleofinevitability.network.LoomPacket.Fate;
import net.lukario.circleofinevitability.network.LoomPacket.Woven;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Loom of the Eternal Edict Pathway. On the left whose fate it is, in the middle the loom with a silver drop for each
 * "when" and each "then", on the right what is woven already. Pick one of each: the drops light up, a thread ties them,
 * and the sentence is written underneath with its price. Weave (or Enter) sends it; the small x unpicks something woven.
 * The wheel goes through the choices under the mouse. The server checks everything (EternalEdictLoom).
 *
 * New halves (FateWeave.addWhen, addThen) show here by themselves; past what fits, a grid scrolls with the pick.
 */
public final class LoomScreen extends Screen {
    private static final int W = 420, H = 226, SIDE = 98, LOOM_W = 208, COLUMN_H = 150, ROW = 17, HELD_ROW = 26, CELL_H = 25;
    private static final int WHEN_COLUMNS = 5, WHEN_ROWS = 3, THEN_COLUMNS = 6, THEN_ROWS = 2;
    private static final int TEXT = 0xFFF2F0EA, DIM = 0xFF9AA4B4, LOCKED = 0xFF5C6270, SILVER = 0xFFD8E2EE, RIVER = 0xFF8FB4D8, CUT = 0xFFD06070;
    private static final int PANEL = 0xF412141C, COLUMN = 0xFF1A1C26, BUTTON = 0xFF2A3040, BUTTON_HOVER = 0xFF3E4A60, EDGE = 0xFF465064;
    /** By Fate.side: you, a friend, an enemy. */
    private static final int[] SIDES = {SILVER, 0xFF80C8A0, 0xFFB03A4A};

    private final Map<Identifier, Boolean> pictures = new HashMap<>();
    private LoomPacket loom;
    private long shownAt;
    private int fate, whenRow, thenRow, wovenRow, fateRow;
    private FateWeave.@Nullable When when;
    private FateWeave.@Nullable Then then;

    private LoomScreen(LoomPacket packet) {
        super(Component.literal("The Loom"));
        take(packet);
    }

    /** From LoomPacket: opens it, or shows an open one what has changed. */
    public static void open(LoomPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.screen() instanceof LoomScreen open) open.take(packet);
        else minecraft.gui.setScreen(new LoomScreen(packet));
    }

    private void take(LoomPacket packet) {
        String picked = loom != null && fate < loom.fates().size() ? loom.fates().get(fate).name() : null;
        loom = packet;
        shownAt = System.currentTimeMillis();
        if (picked == null || fate >= packet.fates().size() || !packet.fates().get(fate).name().equals(picked)) {
            fate = 0;                                           // someone has left the list: the same one may stand elsewhere in it
            for (int i = packet.fates().size() - 1; i >= 0; i--) if (packet.fates().get(i).name().equals(picked)) fate = i;
        }
        dropWhatDoesNotFit();
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        if (minecraft.getConnection() != null) PacketHandler.sendToServer(LoomActionPacket.close());
        super.removed();
    }

    // ---------- what can be picked

    private Fate whose() { return loom.fates().get(Math.clamp(fate, 0, loom.fates().size() - 1)); }
    private boolean self() { return whose().side() == LoomPacket.YOU; }

    private List<FateWeave.When> whens() {
        return FateWeave.whens().stream().filter(one -> !self() || one.selfWords() != null).toList();
    }

    private List<FateWeave.Then> thens() {
        return FateWeave.thens().stream().filter(one -> one.good() == (whose().side() != LoomPacket.ENEMY) && (!self() || one.selfWords() != null)).toList();
    }

    private boolean open(FateWeave.Then one) { return one.sequence() >= loom.sequence(); }

    private void dropWhatDoesNotFit() {
        if (when != null && !whens().contains(when)) when = null;
        if (then != null && (!thens().contains(then) || !open(then))) then = null;
        whenRow = thenRow = 0;
    }

    private float price() { return when == null || then == null ? 0 : EternalEdictLoom.price(when, then, whose().web() > 0) * loom.costScale(); }

    /** Why the button is grey, or null. */
    private @Nullable String missing() {
        if (when == null) return "Pick a \"when\"";
        if (then == null) return "Pick a \"then\"";
        if (loom.woven().size() >= loom.slots()) return "You hold " + loom.slots() + " already";
        return price() > loom.spirituality() ? "Not enough spirituality" : null;
    }

    private void weave() {
        if (missing() != null || when == null || then == null) return;
        PacketHandler.sendToServer(LoomActionPacket.weave(fate, when.id(), then.id()));
        onClose();
    }

    // ---------- layout

    private int left() { return (width - W) / 2; }
    private int top() { return Math.max(0, (height - H) / 2); }
    private int columnTop() { return top() + 16; }
    private int loomX() { return left() + 4 + SIDE + 4; }
    private int wovenX() { return loomX() + LOOM_W + 4; }
    private int whenY() { return columnTop() + 12; }
    private int thenY() { return whenY() + WHEN_ROWS * CELL_H + 11; }
    private int fateRows() { return (COLUMN_H - 13) / ROW; }
    private int wovenRows() { return (COLUMN_H - 13) / HELD_ROW; }
    private int buttonX() { return left() + W - 100; }
    private int buttonY() { return top() + H - 28; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    /** The number of the drop under the mouse in a grid, or -1. */
    private int cell(double mx, double my, int y, int columns, int rows, int first, int size) {
        if (!in(mx, my, loomX(), y, LOOM_W, rows * CELL_H)) return -1;
        int column = (int) (mx - loomX()) / (LOOM_W / columns);
        int at = (first + (int) (my - y) / CELL_H) * columns + column;
        return column < columns && at < size ? at : -1;
    }

    private int whenAt(double mx, double my) { return cell(mx, my, whenY(), WHEN_COLUMNS, WHEN_ROWS, whenRow, whens().size()); }
    private int thenAt(double mx, double my) { return cell(mx, my, thenY(), THEN_COLUMNS, THEN_ROWS, thenRow, thens().size()); }

    private int fateAt(double mx, double my) {
        if (!in(mx, my, left() + 4, columnTop() + 13, SIDE, fateRows() * ROW)) return -1;
        int at = fateRow + (int) (my - columnTop() - 13) / ROW;
        return at < loom.fates().size() ? at : -1;
    }

    private int wovenAt(double mx, double my) {
        if (!in(mx, my, wovenX(), columnTop() + 13, SIDE, wovenRows() * HELD_ROW)) return -1;
        int at = wovenRow + (int) (my - columnTop() - 13) / HELD_ROW;
        return at < loom.woven().size() ? at : -1;
    }

    private boolean onCross(double mx, double my, int woven) {
        return in(mx, my, wovenX() + SIDE - 13, columnTop() + 13 + (woven - wovenRow) * HELD_ROW, 13, 13);
    }

    // ---------- input

    private void pickFate(int index) {
        fate = Math.clamp(index, 0, loom.fates().size() - 1);
        fateRow = Math.clamp(fateRow, Math.max(0, fate - fateRows() + 1), fate);
        dropWhatDoesNotFit();
    }

    private void pickWhen(int index) {
        when = whens().get(Math.clamp(index, 0, whens().size() - 1));
        whenRow = shown(whenRow, index / WHEN_COLUMNS, WHEN_ROWS);
    }

    private void pickThen(int index) {
        FateWeave.Then one = thens().get(Math.clamp(index, 0, thens().size() - 1));
        if (open(one)) then = one;
        thenRow = shown(thenRow, index / THEN_COLUMNS, THEN_ROWS);
    }

    /** The first row to draw so that 'row' can be seen. */
    private static int shown(int first, int row, int rows) { return Math.clamp(first, Math.max(0, row - rows + 1), Math.max(0, row)); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        int f = fateAt(x, y), w = whenAt(x, y), t = thenAt(x, y), held = wovenAt(x, y);
        if (f >= 0) pickFate(f);
        else if (w >= 0) pickWhen(w);
        else if (t >= 0) pickThen(t);
        else if (held >= 0 && onCross(x, y, held)) PacketHandler.sendToServer(LoomActionPacket.unpick(loom.woven().get(held).id()));
        else if (in(x, y, buttonX(), buttonY(), 96, 24)) weave();
        else return super.mouseClicked(event, doubleClick);
        return true;
    }

    /** Through the choices under the mouse, one at a time. */
    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int step = -(int) Math.signum(dy);
        if (step == 0) return false;
        if (x < loomX()) pickFate(fate + step);
        else if (x >= wovenX()) wovenRow = Math.clamp(wovenRow + step, 0, Math.max(0, loom.woven().size() - wovenRows()));
        else if (y < thenY() - 6) pickWhen(Math.clamp(when == null ? 0 : whens().indexOf(when) + step, 0, whens().size() - 1));
        else {
            List<FateWeave.Then> all = thens();
            int at = then == null ? step > 0 ? -1 : all.size() : all.indexOf(then);
            for (at += step; at >= 0 && at < all.size(); at += step) if (open(all.get(at))) {
                pickThen(at);
                break;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            weave();
            return true;
        }
        return super.keyPressed(event);
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        int x = left(), y = top();
        g.fillGradient(0, 0, width, height, 0x88060810, 0xB0060810);
        g.fill(x, y, x + W, y + H, EDGE);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, PANEL);
        g.text(font, title.getString(), x + 6, y + 5, TEXT);
        String how = "Whose fate, when, then";
        g.text(font, how, x + W - 6 - font.width(how), y + 5, DIM);

        fates(g, mx, my);
        loom(g, mx, my);
        woven(g, mx, my);
        sentence(g, x, y + 169);
        button(g, mx, my);
        tooltips(g, mx, my);
    }

    private void column(GuiGraphicsExtractor g, int x, String title, String right) {
        g.fill(x, columnTop(), x + SIDE, columnTop() + COLUMN_H, COLUMN);
        g.text(font, title, x + 3, columnTop() + 3, RIVER);
        g.text(font, right, x + SIDE - 3 - font.width(right), columnTop() + 3, DIM);
    }

    private String cut(String text, int room) {
        return font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width("..")) + "..";
    }

    private void fates(GuiGraphicsExtractor g, int mx, int my) {
        int x = left() + 4;
        column(g, x, "Whose fate", "");
        int over = fateAt(mx, my);
        for (int i = fateRow; i < Math.min(loom.fates().size(), fateRow + fateRows()); i++) {
            Fate one = loom.fates().get(i);
            int y = columnTop() + 13 + (i - fateRow) * ROW;
            if (i == fate || i == over) g.fill(x + 1, y, x + SIDE - 1, y + ROW - 1, i == fate ? BUTTON_HOVER : BUTTON);
            g.fill(x + 1, y, x + 3, y + ROW - 1, SIDES[Math.clamp(one.side(), 0, SIDES.length - 1)]);
            g.fakeItem(face(one), x + 4, y);
            int room = SIDE - 24;
            if (one.threads() > 0) {
                String threads = String.valueOf(one.threads());
                room -= font.width(threads) + 4;
                g.text(font, threads, x + SIDE - 3 - font.width(threads), y + 4, RIVER);
            }
            String name = one.web() > 1 ? "Web: " + one.web() : one.side() == LoomPacket.YOU ? "You" : plain(one.name());
            g.text(font, cut(name, room), x + 22, y + 4, i == fate ? TEXT : DIM);
        }
    }

    private static String plain(String name) {
        return name.startsWith("the ") ? name.substring(4) : name;
    }

    /** Its spawn egg, a head for a player, a name tag for what has neither. */
    private static ItemStack face(Fate one) {
        if (one.person()) return new ItemStack(Items.PLAYER_HEAD);
        Identifier egg = Identifier.tryParse(one.type() + "_spawn_egg");
        return egg == null ? new ItemStack(Items.NAME_TAG)
                : BuiltInRegistries.ITEM.getOptional(egg).map(ItemStack::new).orElseGet(() -> new ItemStack(Items.NAME_TAG));
    }

    private void loom(GuiGraphicsExtractor g, int mx, int my) {
        int x = loomX(), y = columnTop();
        g.fill(x, y, x + LOOM_W, y + COLUMN_H, COLUMN);
        Identifier frame = texture("blade_of_fate/loom_frame");
        if (there(frame)) g.blit(RenderPipelines.GUI_TEXTURED, frame, x, y, 0f, 0f, LOOM_W, COLUMN_H, 256, 192, 256, 192, 0xB0FFFFFF);
        List<FateWeave.When> whens = whens();
        List<FateWeave.Then> thens = thens();
        int whenAt = when == null ? -1 : whens.indexOf(when), thenAt = then == null ? -1 : thens.indexOf(then);
        // the warp: a faint thread down to every drop
        warp(g, y + 1, whenY(), WHEN_COLUMNS, WHEN_ROWS, whens.size());
        warp(g, thenY() - 11, thenY(), THEN_COLUMNS, THEN_ROWS, thens.size());
        tie(g, whenAt, thenAt);

        label(g, "When...", x + 4, y + 2);
        for (int i = whenRow * WHEN_COLUMNS; i < Math.min(whens.size(), (whenRow + WHEN_ROWS) * WHEN_COLUMNS); i++)
            drop(g, i, whenY(), WHEN_COLUMNS, whenRow, whens.get(i).icon(), i == whenAt, true, whenAt(mx, my) == i);
        more(g, whenY(), whenRow, WHEN_ROWS, (whens.size() + WHEN_COLUMNS - 1) / WHEN_COLUMNS);
        label(g, "Then...", x + 4, thenY() - 10);
        for (int i = thenRow * THEN_COLUMNS; i < Math.min(thens.size(), (thenRow + THEN_ROWS) * THEN_COLUMNS); i++)
            drop(g, i, thenY(), THEN_COLUMNS, thenRow, thens.get(i).icon(), i == thenAt, open(thens.get(i)), thenAt(mx, my) == i);
        more(g, thenY(), thenRow, THEN_ROWS, (thens.size() + THEN_COLUMNS - 1) / THEN_COLUMNS);
    }

    private void label(GuiGraphicsExtractor g, String text, int x, int y) {
        g.fill(x - 2, y - 1, x + font.width(text) + 2, y + 9, 0xC01A1C26);
        g.text(font, text, x, y, RIVER);
    }

    private void more(GuiGraphicsExtractor g, int y, int first, int rows, int all) {
        if (all <= rows) return;
        int x = loomX() + LOOM_W - 2, h = rows * CELL_H;
        g.fill(x, y + h * first / all, x + 1, y + h * (first + rows) / all, SILVER);
    }

    private int dropX(int index, int columns) { return loomX() + 3 + index % columns * (LOOM_W / columns); }
    private int dropY(int index, int y, int columns, int first) { return y + (index / columns - first) * CELL_H; }

    private void warp(GuiGraphicsExtractor g, int from, int y, int columns, int rows, int size) {
        for (int i = 0; i < Math.min(columns, size); i++) {
            int x = dropX(i, columns) + 7, last = Math.min(rows, (size - i + columns - 1) / columns) - 1;
            g.fill(x, from, x + 1, y + last * CELL_H + 3, 0x50D8E2EE);
        }
    }

    /** One hanging drop with its picture beside it. */
    private void drop(GuiGraphicsExtractor g, int index, int gridY, int columns, int first, String icon, boolean lit, boolean open, boolean over) {
        int x = dropX(index, columns), y = dropY(index, gridY, columns, first);
        if (lit || over) g.fill(x - 2, y, x + 34 - 1, y + CELL_H - 1, lit ? 0x708FB4D8 : 0x408FB4D8);
        Identifier drop = texture(lit ? "blade_of_fate/loom_drop_lit" : "blade_of_fate/loom_drop");
        int tint = open ? 0xFFFFFFFF : 0xFF50545E;
        if (there(drop)) g.blit(RenderPipelines.GUI_TEXTURED, drop, x - 1, y, 0f, 0f, 16, 24, 16, 24, 16, 24, tint);
        else {
            int color = !open ? LOCKED : lit ? 0xFFFFFFFF : 0xFF9FB0C4;
            for (int row = 0; row < 12; row++) {                // a drop: thin above, round below
                int half = row < 6 ? row * 2 / 3 : (int) Math.round(Math.sqrt(Math.max(0, 16 - (row - 7) * (row - 7))));
                g.fill(x + 7 - half, y + 8 + row, x + 8 + half, y + 9 + row, color);
            }
        }
        Identifier picture = texture(icon);
        if (there(picture)) g.blit(RenderPipelines.GUI_TEXTURED, picture, x + 16, y + 5, 0f, 0f, 16, 16, 16, 16, 16, 16, tint);
        else {
            g.fill(x + 16, y + 5, x + 32, y + 21, EDGE);
            String letters = icon.substring(icon.lastIndexOf('_') + 1);
            letters = letters.substring(0, Math.min(2, letters.length())).toUpperCase(Locale.ROOT);
            g.text(font, letters, x + 24 - font.width(letters) / 2, y + 9, open ? TEXT : LOCKED);
        }
    }

    /** From the one whose fate it is, through the two halves, to the button: one thread, with light running along it. */
    private void tie(GuiGraphicsExtractor g, int whenAt, int thenAt) {
        List<int[]> way = new ArrayList<>();
        way.add(new int[]{left() + 4 + SIDE, columnTop() + 13 + Math.clamp(fate - fateRow, 0, fateRows() - 1) * ROW + ROW / 2});
        if (whenAt >= 0 && in(whenAt / WHEN_COLUMNS, 0, whenRow, 0, WHEN_ROWS, 1)) way.add(new int[]{dropX(whenAt, WHEN_COLUMNS) + 7, dropY(whenAt, whenY(), WHEN_COLUMNS, whenRow) + 14});
        if (thenAt >= 0 && in(thenAt / THEN_COLUMNS, 0, thenRow, 0, THEN_ROWS, 1)) way.add(new int[]{dropX(thenAt, THEN_COLUMNS) + 7, dropY(thenAt, thenY(), THEN_COLUMNS, thenRow) + 14});
        if (whenAt >= 0 && thenAt >= 0) way.add(new int[]{loomX() + LOOM_W, columnTop() + COLUMN_H});
        for (int i = 1; i < way.size(); i++) thread(g, way.get(i - 1), way.get(i));
    }

    private void thread(GuiGraphicsExtractor g, int[] a, int[] b) {
        double length = Math.max(1, Math.hypot(b[0] - a[0], b[1] - a[1])), run = System.currentTimeMillis() % 1200 / 1200.0 * 24;
        for (double at = 0; at < length; at++) {
            int x = (int) Math.round(a[0] + (b[0] - a[0]) * at / length), y = (int) Math.round(a[1] + (b[1] - a[1]) * at / length);
            boolean light = (at - run + 2400) % 24 < 4;
            g.fill(x, y, x + 1, y + (light ? 2 : 1), light ? 0xFFFFFFFF : 0xFFA8BCD4);
        }
    }

    private void woven(GuiGraphicsExtractor g, int mx, int my) {
        int x = wovenX();
        wovenRow = Math.clamp(wovenRow, 0, Math.max(0, loom.woven().size() - wovenRows()));
        column(g, x, "Woven", loom.woven().size() + "/" + loom.slots());
        if (loom.woven().isEmpty()) g.text(font, "Nothing yet", x + 4, columnTop() + 18, LOCKED);
        for (int i = wovenRow; i < Math.min(loom.woven().size(), wovenRow + wovenRows()); i++) {
            Woven one = loom.woven().get(i);
            int y = columnTop() + 13 + (i - wovenRow) * HELD_ROW;
            boolean cross = onCross(mx, my, i);
            g.fill(x + 1, y, x + SIDE - 1, y + HELD_ROW - 1, wovenAt(mx, my) == i ? BUTTON_HOVER : BUTTON);
            g.fill(x + 1, y, x + 3, y + HELD_ROW - 1, one.good() ? RIVER : SIDES[LoomPacket.ENEMY]);
            g.text(font, cut(plain(one.name()), SIDE - 20), x + 6, y + 3, TEXT);
            g.text(font, "x", x + SIDE - 10, y + 2, cross ? 0xFFFFFFFF : CUT);
            long seconds = Math.max(0, one.seconds() - (System.currentTimeMillis() - shownAt) / 1000);
            g.text(font, (one.timesLeft() < 0 ? "" : one.timesLeft() + " x, ") + seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60), x + 6, y + 14, DIM);
        }
        int all = loom.woven().size();
        if (all > wovenRows()) {
            int h = wovenRows() * HELD_ROW, y = columnTop() + 13;
            g.fill(x + SIDE - 1, y + h * wovenRow / all, x + SIDE, y + h * (wovenRow + wovenRows()) / all, SILVER);
        }
    }

    private String written() {
        Fate one = whose();
        String name = one.web() > 1 ? "each of them" : one.name();
        if (when != null && then != null) return FateWeave.sentence(when, then, name, self(), one.person() && one.web() <= 1);
        if (when != null) return "When " + (self() ? when.selfWords() : FateWeave.named(when.words(), name)) + ", ...";
        if (then != null) return "When ..., " + (self() ? then.selfWords() : FateWeave.named(then.words(), name)) + ".";
        return "When ..., then ...";
    }

    private void sentence(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 4, y, x + W - 4, y + 25, COLUMN);
        List<FormattedCharSequence> lines = font.split(Component.literal(written()), W - 20);
        int color = when != null && then != null ? 0xFFFFFFFF : DIM;
        for (int i = 0; i < Math.min(2, lines.size()); i++)
            g.text(font, lines.get(i), x + W / 2 - font.width(lines.get(i)) / 2, y + (lines.size() == 1 ? 8 : 3 + i * 10), color);

        int room = W - 116;
        float grip = 1 + 0.1f * whose().threads();
        String wait = "It waits " + clock(Math.round(loom.seconds() * grip)) + ", and comes true " + switch (loom.times()) {
            case 0 -> "as often as it happens";
            case 1 -> "once";
            case 2 -> "twice";
            default -> loom.times() + " times";
        } + ".";
        g.text(font, cut(wait, room), x + 6, y + 30, DIM);
        String second = whose().threads() > 0 ? "Your threads make it " + whose().threads() * 10 + "% stronger and longer." : "Holding threads of someone makes it stronger and longer.";
        int secondColor = DIM;
        if (great()) {
            second = "Too great for you: 15% of your health is gone for a minute.";
            secondColor = CUT;
        } else if (whose().web() > 1) second = "Laid on all " + whose().web() + " in your web, for half as much again.";
        g.text(font, cut(second, room), x + 6, y + 42, secondColor);
    }

    private boolean great() {
        return when != null && then != null && loom.sequence() == 3 && EternalEdictLoom.price(when, then, whose().web() > 0) >= EternalEdictLoom.GREAT;
    }

    private static String clock(int seconds) {
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }

    private void button(GuiGraphicsExtractor g, int mx, int my) {
        int x = buttonX(), y = buttonY();
        String missing = missing();
        boolean over = in(mx, my, x, y, 96, 24);
        g.fill(x, y, x + 96, y + 24, missing == null ? SILVER : EDGE);
        g.fill(x + 1, y + 1, x + 95, y + 23, over && missing == null ? BUTTON_HOVER : BUTTON);
        Identifier shuttle = texture("blade_of_fate/loom_shuttle");
        boolean picture = there(shuttle);
        if (picture) g.blit(RenderPipelines.GUI_TEXTURED, shuttle, x + 3, y + 4, 0f, 0f, 32, 16, 32, 16, 32, 16, missing == null ? 0xFFFFFFFF : 0xFF606470);
        int middle = picture ? x + 65 : x + 48;
        g.text(font, "Weave", middle - font.width("Weave") / 2, y + 3, missing == null ? 0xFFFFFFFF : LOCKED);
        float price = price();
        String cost = price <= 0 ? "-" : String.format(Locale.ROOT, "%,d", Math.round(price));
        g.text(font, cost, middle - font.width(cost) / 2, y + 13, price > loom.spirituality() ? CUT : missing == null ? RIVER : DIM);
    }

    private void tooltips(GuiGraphicsExtractor g, int mx, int my) {
        int f = fateAt(mx, my), w = whenAt(mx, my), t = thenAt(mx, my), held = wovenAt(mx, my);
        if (f >= 0) {
            Fate one = loom.fates().get(f);
            tip(g, capital(one.side() == LoomPacket.YOU ? "you" : one.name()) + "\n" + Math.round(one.health() * 100) + "% of " + one.maxHealth() + " health"
                    + (one.threads() > 0 ? "\nYou hold " + one.threads() + (one.threads() == 1 ? " thread" : " threads") + " of its fate" : "")
                    + (one.web() > 1 ? "\nIn your web: what you weave is laid on all " + one.web() : ""), mx, my);
        } else if (w >= 0) {
            FateWeave.When one = whens().get(w);
            tip(g, "When " + (self() ? one.selfWords() : FateWeave.named(one.words(), "it").replace("it's", "its")) + "\n" + one.tip(), mx, my);
        } else if (t >= 0) {
            FateWeave.Then one = thens().get(t);
            tip(g, capital(self() ? one.selfWords() : one.words().replace("{it}", "it").replace("{its}", "its")) + "\n" + one.tip()
                    + (open(one) ? "\n" + String.format(Locale.ROOT, "Up to %,d spirituality", Math.round(Math.min(EternalEdictLoom.MOST, one.price()) * loom.costScale())) : "\nFrom Sequence " + one.sequence()), mx, my);
        } else if (held >= 0) tip(g, onCross(mx, my, held) ? "Unpick it. Nothing comes back." : loom.woven().get(held).sentence(), mx, my);
        else if (in(mx, my, buttonX(), buttonY(), 96, 24)) {
            String missing = missing();
            tip(g, missing != null ? missing : "Weave it (Enter)", mx, my);
        }
    }

    private static String capital(@Nullable String text) {
        return text == null || text.isEmpty() ? "" : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private void tip(GuiGraphicsExtractor g, String text, int mx, int my) {
        g.setTooltipForNextFrame(font, font.split(Component.literal(text), 180), mx, my);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/" + name + ".png");
    }

    /** A picture that is missing is drawn as plain shapes instead. */
    private boolean there(Identifier picture) {
        return pictures.computeIfAbsent(picture, one -> minecraft.getResourceManager().getResource(one).isPresent());
    }
}
