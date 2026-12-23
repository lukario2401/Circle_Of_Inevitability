package net.lukario.circleofinevitability.client.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.StrainActionPacket;
import net.lukario.circleofinevitability.network.StrainPacket;
import net.lukario.circleofinevitability.network.StrainPacket.Row;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * My Strain of the Second Law Pathway: a patient's chart with a petri dish. On the left the dish, where what the disease is made of
 * grows, and what it can still carry; on the right everything it could be made of, scrolling. A click puts a thing in
 * the dish or takes it out, and the lines at the bottom say what the thing under the mouse does. Nothing is changed before
 * Save, and the server checks all of it (SecondLawStrainMenu). For Mutate exactly one symptom can be swapped.
 *
 * It knows only what StrainPacket tells it, so new symptoms, samples and ways to travel show by themselves.
 */
public final class StrainScreen extends Screen {
    private static final int MOST_W = 420, MOST_H = 236, SIDE = 96, HEAD = 24, FOOT = 45, GAP = 5;
    private static final int CELL_H = 20, FOOT_LINES = 4, CELL_LEAST = 98, OUTER = 7, TITLE_H = 13, DISH = 38, BUTTON_H = 15, NAME_LENGTH = 24;
    private static final int PAPER = 0xFFE9E0C8, SHADE = 0xFFD8CDAF, LINE = 0xFFB8AB88, INK = 0xFF2A3144, FAINT = 0xFF7C7768, RED = 0xFFA8322C;
    private static final int BOARD = 0xFF4A3B2A, CLIP = 0xFF8C9098, AGAR = 0xFFB7C23A, AGAR_DARK = 0xFF8E9A2C, GLASS = 0xFFDDE8E4, CHOSEN = 0xFFCBD07A;

    /** One thing in the list on the right. A switch has no row. */
    private record Cell(int x, int y, int w, @Nullable Row row, @Nullable Switch toggle) {}
    private record Title(int y, String text, String count, boolean full) {}

    private enum Switch {
        SPARES("Spare the harmless", "second_law/spares_harmless", "By itself your Strain leaves animals, villagers and other harmless creatures alone. What you infect on purpose still falls ill."),
        SUDDEN("Sudden Onset", "second_law/sudden_onset", "Your Strain skips Incubation: the symptoms start the moment someone catches it. It has no time to spread unseen.");

        final String name, icon, description;

        Switch(String name, String icon, String description) {
            this.name = name;
            this.icon = icon;
            this.description = description;
        }
    }

    private final Map<Identifier, Boolean> pictures = new HashMap<>();
    private final StrainPacket strain;
    private final Map<String, Row> rows = new HashMap<>();
    private final List<String> symptoms, carriers;
    private boolean sudden, spares, saved;
    private @Nullable EditBox name;
    private final List<Cell> cells = new ArrayList<>();
    private final List<Title> titles = new ArrayList<>();
    private int contentHeight, scroll;
    private boolean dragging;
    /** Why the last click did nothing, and until when that is said. */
    private String said = "";
    private long saidUntil;

    private StrainScreen(StrainPacket strain) {
        super(Component.literal(strain.mutate() ? "Mutate" : "My Strain"));
        this.strain = strain;
        for (Row row : strain.rows()) rows.put(row.id(), row);
        symptoms = new ArrayList<>(strain.symptoms());
        carriers = new ArrayList<>(strain.carriers());
        sudden = strain.sudden();
        spares = strain.sparesHarmless();
    }

    public static void open(StrainPacket packet) {
        Minecraft.getInstance().gui.setScreen(new StrainScreen(packet));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        String typed = name == null ? strain.name() : name.getValue();       // kept when the window is resized
        name = new EditBox(font, left() + 24, top() + 5, Math.min(170, w() - 130), 14, Component.literal("Name of your Strain"));
        name.setMaxLength(NAME_LENGTH);
        name.setValue(typed);
        name.setEditable(canEdit() && !strain.mutate());
        addRenderableWidget(name);
        layOut();
    }

    @Override
    public void removed() {
        if (!saved && minecraft.getConnection() != null) PacketHandler.sendToServer(StrainActionPacket.close());
        super.removed();
    }

    // ---------- layout

    private int w() { return Math.min(MOST_W, width - 8); }
    private int h() { return Math.min(MOST_H, height - 6); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int bodyTop() { return top() + HEAD; }
    private int bodyHeight() { return h() - HEAD - FOOT; }
    private int listX() { return left() + SIDE + 2 * GAP; }
    private int listW() { return w() - SIDE - 3 * GAP; }
    private int dishX() { return left() + GAP + SIDE / 2; }
    private int dishY() { return bodyTop() + DISH + 1; }
    private int saveY() { return bodyTop() + bodyHeight() - 2 * BUTTON_H - 2; }
    private int cancelY() { return bodyTop() + bodyHeight() - BUTTON_H; }

    /** Where everything in the list goes, counted from the top of the list. */
    private void layOut() {
        cells.clear();
        titles.clear();
        int y = 0;
        y = section(y, "Symptoms", StrainPacket.SYMPTOM, "");
        y = section(y, "Rare symptoms", StrainPacket.SAMPLE, count(rare(), strain.sampleSlots()));
        if (!strain.mutate()) {
            y = section(y, "Ways to travel, besides touch", StrainPacket.CARRIER, count(carriers.size(), strain.carrierSlots()));
            titles.add(new Title(y, "Habits", "", false));
            y += TITLE_H;
            int columns = columns(), cellW = (listW() - 6) / columns;
            for (Switch one : Switch.values()) {
                cells.add(new Cell(one.ordinal() % columns * cellW, y + one.ordinal() / columns * CELL_H, cellW, null, one));
            }
            y += (Switch.values().length + columns - 1) / columns * CELL_H;
        }
        contentHeight = y;
        scroll = Math.clamp(scroll, 0, mostScroll());
    }

    private int section(int y, String title, int kind, String count) {
        List<Row> all = strain.rows().stream().filter(row -> row.kind() == kind).toList();
        if (all.isEmpty()) return y;
        String counted = kind == StrainPacket.SYMPTOM ? count(symptoms.size(), strain.slots()) : count;
        boolean full = kind == StrainPacket.SYMPTOM ? symptoms.size() >= strain.slots()
                : kind == StrainPacket.SAMPLE ? rare() >= strain.sampleSlots() : carriers.size() >= strain.carrierSlots();
        titles.add(new Title(y, title, counted, full));
        y += TITLE_H;
        int columns = columns(), cellW = (listW() - 6) / columns;
        for (int i = 0; i < all.size(); i++) cells.add(new Cell(i % columns * cellW, y + i / columns * CELL_H, cellW, all.get(i), null));
        return y + (all.size() + columns - 1) / columns * CELL_H + 3;
    }

    private int columns() { return Math.max(1, (listW() - 6) / CELL_LEAST); }
    private int mostScroll() { return Math.max(0, contentHeight - bodyHeight()); }
    private static String count(int now, int most) { return now + " of " + most; }
    private int rare() { return (int) symptoms.stream().filter(id -> rows.containsKey(id) && rows.get(id).kind() == StrainPacket.SAMPLE).count(); }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private @Nullable Cell cellAt(double mx, double my) {
        if (!in(mx, my, listX(), bodyTop(), listW() - 6, bodyHeight())) return null;
        double x = mx - listX(), y = my - bodyTop() + scroll;
        for (Cell cell : cells) if (in(x, y, cell.x, cell.y, cell.w, CELL_H)) return cell;
        return null;
    }

    /** Where a symptom grows in the dish: one in the middle, up to five in a ring, more in a wide ring with the rest inside it. */
    private int[] spot(int index, int of) {
        if (of <= 5) return ring(index, of, of <= 1 ? 0 : 19);
        int outer = Math.min(OUTER, of - 1);
        return index < outer ? ring(index, outer, 25) : ring(index - outer, of - outer, of - outer == 1 ? 0 : 9);
    }

    private int[] ring(int index, int of, int radius) {
        double angle = -Math.PI / 2 + Math.PI * 2 * index / of;
        return new int[]{dishX() + (int) Math.round(Math.cos(angle) * radius), dishY() + (int) Math.round(Math.sin(angle) * radius)};
    }

    private int slotsShown() { return Math.max(strain.slots(), symptoms.size()); }
    /** Half the size of a spot in the dish: smaller when there are many. */
    private int spotSize() { return slotsShown() <= 5 ? 9 : 7; }

    private int dishAt(double mx, double my) {
        int slots = slotsShown(), half = spotSize();
        for (int i = 0; i < slots; i++) {
            int[] at = spot(i, slots);
            if (in(mx, my, at[0] - half, at[1] - half, half * 2, half * 2)) return i;
        }
        return -1;
    }

    // ---------- choosing

    private boolean canEdit() { return strain.readOnly().isEmpty(); }

    private void say(String text) {
        said = text;
        saidUntil = System.currentTimeMillis() + 3500;
    }

    private void click(Row row) {
        List<String> chosen = row.kind() == StrainPacket.CARRIER ? carriers : symptoms;
        if (chosen.contains(row.id())) takeOut(row, chosen);
        else putIn(row, chosen);
        layOut();
    }

    private void takeOut(Row row, List<String> chosen) {
        if (strain.mutate() && strain.symptoms().contains(row.id()) && strain.symptoms().stream().anyMatch(id -> !symptoms.contains(id))) {
            say("Only one symptom can be swapped.");
            return;
        }
        chosen.remove(row.id());
    }

    private void putIn(Row row, List<String> chosen) {
        if (!row.open()) {
            say(row.closed());
            return;
        }
        int slots = row.kind() == StrainPacket.CARRIER ? strain.carrierSlots() : strain.slots();
        if (slots == 0) say("From Sequence 8 it can travel in other ways than by touch.");
        else if (chosen.size() >= slots && slots > 1) say("It is full. Take something out first.");
        else {
            if (chosen.size() >= slots) chosen.clear();                      // only one fits: this one takes its place
            if (row.kind() == StrainPacket.SAMPLE && rare() >= strain.sampleSlots()) {
                say("It can carry " + strain.sampleSlots() + " rare " + (strain.sampleSlots() == 1 ? "symptom" : "symptoms") + " at most. Take one out first.");
                return;
            }
            chosen.add(row.id());
        }
    }

    private void click(Switch one) {
        if (one == Switch.SPARES) spares = !spares;
        else if (strain.canBeSudden()) sudden = !sudden;
        else say("From Sequence 3.");
    }

    /** Why it cannot be saved, or null. */
    private @Nullable String missing() {
        if (!canEdit()) return strain.readOnly();
        if (!strain.mutate()) return null;
        long swapped = symptoms.stream().filter(id -> !strain.symptoms().contains(id)).count();
        return swapped == 1 && symptoms.size() == strain.symptoms().size() ? null : "Take out one symptom and put in another.";
    }

    private void save() {
        String missing = missing();
        if (missing != null) {
            say(missing);
            return;
        }
        saved = true;
        PacketHandler.sendToServer(new StrainActionPacket(true, name == null ? "" : name.getValue(), List.copyOf(symptoms), List.copyOf(carriers), sudden, spares));
        onClose();
    }

    // ---------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        if (in(x, y, left() + GAP, cancelY(), SIDE, BUTTON_H)) {
            onClose();
            return true;
        }
        if (in(x, y, left() + GAP, saveY(), SIDE, BUTTON_H)) {
            save();
            return true;
        }
        if (mostScroll() > 0 && in(x, y, listX() + listW() - 6, bodyTop(), 7, bodyHeight())) {
            dragging = true;
            scrollTo(y);
            return true;
        }
        Cell cell = cellAt(x, y);
        int grown = dishAt(x, y);
        if (cell == null && (grown < 0 || grown >= symptoms.size())) return super.mouseClicked(event, doubleClick);
        setFocused(null);
        if (!canEdit()) say(strain.readOnly());
        else if (cell == null) {
            Row row = rows.get(symptoms.get(grown));
            if (row != null) click(row);
        } else if (cell.row != null) click(cell.row);
        else if (cell.toggle != null) click(cell.toggle);
        return true;
    }

    /** The middle of the bar follows the mouse. */
    private void scrollTo(double y) {
        double bar = barHeight(), room = bodyHeight() - bar;
        scroll = Math.clamp((int) Math.round((y - bodyTop() - bar / 2) / Math.max(1, room) * mostScroll()), 0, mostScroll());
    }

    private int barHeight() { return Math.max(12, bodyHeight() * bodyHeight() / Math.max(1, contentHeight)); }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        scrollTo(event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.round(dy * CELL_H), 0, mostScroll());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            save();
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
        int x = left(), y = top(), w = w(), h = h();
        g.fillGradient(0, 0, width, height, 0x88080A06, 0xB0080A06);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, BOARD);
        g.fill(x, y, x + w, y + h, PAPER);
        g.fill(x + w / 2 - 22, y - 3, x + w / 2 + 22, y + 2, CLIP);          // the clip that holds the chart
        g.fill(x, bodyTop() - 2, x + w, bodyTop() - 1, LINE);
        picture(g, "second_law/name", x + 5, y + 4, true);
        String right = "Sequence " + strain.sequence();
        g.text(font, right, x + w - GAP - font.width(right), y + 4, FAINT, false);
        String what = title.getString();
        g.text(font, what, x + w - GAP - font.width(what), y + 13, INK, false);

        dish(g, mx, my);
        list(g, mx, my);
        foot(g, mx, my);
        super.extractRenderState(g, mx, my, tick);
    }

    private void disc(GuiGraphicsExtractor g, int cx, int cy, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int half = (int) Math.round(Math.sqrt(radius * radius - row * row));
            g.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, color);
        }
    }

    private void dish(GuiGraphicsExtractor g, int mx, int my) {
        int cx = dishX(), cy = dishY();
        disc(g, cx, cy, DISH, INK);
        disc(g, cx, cy, DISH - 1, GLASS);
        disc(g, cx, cy, DISH - 4, AGAR_DARK);
        disc(g, cx, cy, DISH - 5, AGAR);
        int slots = slotsShown(), half = spotSize(), over = dishAt(mx, my);
        for (int i = 0; i < slots; i++) {
            int[] at = spot(i, slots);
            boolean grown = i < symptoms.size();
            disc(g, at[0], at[1], half + 1, i == over ? PAPER : AGAR_DARK);
            Row row = grown ? rows.get(symptoms.get(i)) : null;
            if (row != null) picture(g, row.icon(), at[0] - half + 1, at[1] - half + 1, half * 2 - 2, true);
            else disc(g, at[0], at[1], half - 1, AGAR);
        }
        int x = left() + GAP, y = cy + DISH + 4;
        line(g, x, y, "Symptoms", count(symptoms.size(), strain.slots()));
        line(g, x, y + 10, "Ways to travel", count(carriers.size(), strain.carrierSlots()));
        if (y + 30 <= saveY()) line(g, x, y + 20, "Colonies", count(strain.colonies(), strain.colonyCap()));
        button(g, "Save", saveY(), missing() == null, in(mx, my, x, saveY(), SIDE, BUTTON_H));
        button(g, "Cancel", cancelY(), true, in(mx, my, x, cancelY(), SIDE, BUTTON_H));
    }

    /** A word and, at the right edge, its count. The word is cut when both do not fit. */
    private void line(GuiGraphicsExtractor g, int x, int y, String word, String count) {
        g.text(font, cut(word, SIDE - font.width(count) - 3), x, y, FAINT, false);
        g.text(font, count, x + SIDE - font.width(count), y, INK, false);
    }

    private void button(GuiGraphicsExtractor g, String text, int y, boolean on, boolean over) {
        int x = left() + GAP;
        g.fill(x, y, x + SIDE, y + BUTTON_H, on ? INK : LINE);
        g.fill(x + 1, y + 1, x + SIDE - 1, y + BUTTON_H - 1, on && over ? CHOSEN : SHADE);
        g.text(font, text, x + SIDE / 2 - font.width(text) / 2, y + 4, on ? INK : FAINT, false);
    }

    private void list(GuiGraphicsExtractor g, int mx, int my) {
        int x = listX(), y = bodyTop(), w = listW(), h = bodyHeight();
        Cell over = cellAt(mx, my);
        g.enableScissor(x, y, x + w, y + h);
        for (Title title : titles) {
            int at = y + title.y - scroll;
            g.text(font, title.text, x + 1, at + 2, INK, false);
            g.text(font, title.count, x + w - 9 - font.width(title.count), at + 2, title.full ? RED : FAINT, false);
            g.fill(x, at + TITLE_H - 2, x + w - 8, at + TITLE_H - 1, LINE);
        }
        for (Cell cell : cells) {
            int at = y + cell.y - scroll;
            if (at + CELL_H > y && at < y + h) cell(g, cell, x + cell.x, at, cell == over);
        }
        g.disableScissor();
        if (mostScroll() > 0) {
            int bar = barHeight(), from = y + (h - bar) * scroll / mostScroll();
            g.fill(x + w - 4, y, x + w, y + h, SHADE);
            g.fill(x + w - 4, from, x + w, from + bar, dragging ? INK : FAINT);
        }
    }

    private void cell(GuiGraphicsExtractor g, Cell cell, int x, int y, boolean over) {
        boolean chosen = isOn(cell), open = isOpen(cell);
        if (chosen || over) g.fill(x, y, x + cell.w - 2, y + CELL_H - 1, chosen ? CHOSEN : SHADE);
        if (chosen) g.fill(x, y, x + 2, y + CELL_H - 1, AGAR_DARK);
        String icon = cell.row != null ? cell.row.icon() : cell.toggle != null ? cell.toggle.icon : "";
        // a sample that is not found yet is an empty jar
        if (cell.row != null && cell.row.kind() == StrainPacket.SAMPLE && !open && there(texture("second_law/sample_empty"))) icon = "second_law/sample_empty";
        picture(g, icon, x + 3, y + 1, open);
        String second = second(cell, chosen, open);
        int room = cell.w - 24;
        String name = cell.row != null ? cell.row.name() : cell.toggle != null ? cell.toggle.name : "";
        g.text(font, cut(name, room), x + 21, y + 1, open ? INK : FAINT, false);
        g.text(font, cut(second, room), x + 21, y + 10, !open ? RED : FAINT, false);
    }

    private static String second(Cell cell, boolean chosen, boolean open) {
        if (cell.toggle != null) return !open ? "Sequence 3" : chosen ? "On" : "Off";
        if (cell.row == null) return "";
        if (cell.row.kind() == StrainPacket.SAMPLE) return open ? "Found" : "Not found yet";
        return "Sequence " + cell.row.sequence();
    }

    private boolean isOn(Cell cell) {
        if (cell.row != null) return symptoms.contains(cell.row.id()) || carriers.contains(cell.row.id());
        return cell.toggle == Switch.SPARES ? spares : sudden && strain.canBeSudden();
    }

    private boolean isOpen(Cell cell) {
        if (cell.row != null) return cell.row.open();
        return cell.toggle == Switch.SPARES || strain.canBeSudden();
    }

    /** What the thing under the mouse does, or what to do here. What does not fit in the lines stands whole at the mouse. */
    private void foot(GuiGraphicsExtractor g, int mx, int my) {
        int x = left() + GAP, y = top() + h() - FOOT + 3, room = w() - 2 * GAP;
        g.fill(left(), y - 2, left() + w(), y - 1, LINE);
        boolean told = System.currentTimeMillis() < saidUntil;
        String text = told ? said : about(mx, my);
        int color = told || !canEdit() && text.equals(strain.readOnly()) ? RED : INK;
        List<FormattedCharSequence> lines = font.split(Component.literal(text), room);
        if (lines.size() > FOOT_LINES) g.setTooltipForNextFrame(font, font.split(Component.literal(text), Math.min(230, width - 30)), mx, my);
        for (int i = 0; i < Math.min(FOOT_LINES, lines.size()); i++) g.text(font, lines.get(i), x, y + 1 + i * 10, color, false);
    }

    private String about(int mx, int my) {
        Cell cell = cellAt(mx, my);
        if (cell != null && cell.toggle != null) return cell.toggle.name + ": " + cell.toggle.description + (isOpen(cell) ? "" : " From Sequence 3.");
        Row row = cell != null ? cell.row : null;
        int grown = dishAt(mx, my);
        if (row == null && grown >= 0) {
            if (grown >= symptoms.size()) return "Room for another symptom. Pick one on the right.";
            row = rows.get(symptoms.get(grown));
        }
        // why it is closed comes first: a long description must not push it out
        if (row != null) return row.name() + ": " + (row.open() ? "" : row.closed() + " ") + row.description();
        if (in(mx, my, left() + GAP, saveY(), SIDE, BUTTON_H)) {
            String missing = missing();
            if (missing != null) return missing;
            return strain.mutate() ? "Everyone who is ill gets the new symptom." : "Whoever is ill already keeps what they caught. New symptoms make it a new Strain, and nobody is immune to that.";
        }
        if (in(mx, my, left() + GAP, cancelY(), SIDE, BUTTON_H)) return "Close it and change nothing.";
        if (!canEdit()) return strain.readOnly();
        return strain.mutate() ? "Take out one symptom and put in another." : "Click what your disease should do, and how it travels. Touch always passes it on. At your Sequence it bites " + strain.strength() + " times as hard as the numbers here say.";
    }

    private String cut(String text, int room) {
        return font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width("..")) + "..";
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/" + name + ".png");
    }

    /** A picture that is missing is two letters in a box instead. */
    private void picture(GuiGraphicsExtractor g, String icon, int x, int y, boolean lit) {
        picture(g, icon, x, y, 16, lit);
    }

    private void picture(GuiGraphicsExtractor g, String icon, int x, int y, int size, boolean lit) {
        Identifier picture = texture(icon);
        if (there(picture)) {
            g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, size, size, 16, 16, 16, 16, lit ? 0xFFFFFFFF : 0x70808080);
            return;
        }
        g.fill(x, y, x + size, y + size, lit ? INK : LINE);
        String letters = icon.substring(Math.max(icon.lastIndexOf('/'), icon.indexOf("trait_") + 5) + 1);
        letters = letters.substring(0, Math.min(2, letters.length())).toUpperCase(Locale.ROOT);
        g.text(font, letters, x + size / 2 - font.width(letters) / 2, y + size / 2 - 4, PAPER, false);
    }

    private boolean there(Identifier picture) {
        return pictures.computeIfAbsent(picture, one -> minecraft.getResourceManager().getResource(one).isPresent());
    }
}
