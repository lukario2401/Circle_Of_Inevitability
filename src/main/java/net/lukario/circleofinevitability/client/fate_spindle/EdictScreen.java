package net.lukario.circleofinevitability.client.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Edict;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Edicts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.FateSpindle;
import net.lukario.circleofinevitability.network.EdictActionPacket;
import net.lukario.circleofinevitability.network.EdictDeskPacket;
import net.lukario.circleofinevitability.network.EdictDeskPacket.Law;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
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
 * The page on which an Edict of The Fate Spindle is written, the Loom's sister. It reads as the sentence does, from above: WHO, WHEN, THEN.
 * One of each is always picked; a thread runs through the three and into the sentence, which stands under them in large letters. The
 * laws that stand hang on the right, each with its time, how often it was broken, and a small x that takes it back.
 *
 *   mouse     over a choice: how the sentence would read with it. Click: picked. Over a law: its words. The wheel goes through a row.
 *   keys      arrows move the pick, Tab goes on to the next row and then to the laws (Delete takes the marked one back)
 *   Speak it  or Enter: the server judges (EdictDesk). Law: the page closes, or stays with Shift held. Refused: it says why, and all stays picked.
 *
 * It fits a GUI of 320 x 240. A new When or Then (Edicts.addWhen, addThen) shows here by itself; past two rows a grid scrolls with the pick. The
 * last sentence is remembered until the game is closed.
 */
public final class EdictScreen extends Screen {
    private static final int MOST_W = 420, LEAST_W = 316, H = 232, HEAD = 15, DESK_H = 157, CELL_H = 27, LABEL_H = 9, WORDS_H = 32, CARD_H = 48;
    private static final int BUTTON_W = 96, BUTTON_H = 20, COLUMNS = 5, CELL_LEAST = 48;
    private static final int WHO = 0, WHEN = 1, THEN = 2, LAWS = 3;
    private static final String[] TITLES = {"Who", "When", "Then"};
    /** Rows that are seen at once, and where the first begins, from the top of the desk. */
    private static final int[] ROWS = {1, 2, 2}, BAND = {2, 2 + CELL_H + LABEL_H, 2 + 3 * CELL_H + 2 * LABEL_H + 1};
    private static final float[] SIZES = {2f, 1.75f, 1.5f, 1.25f, 1f};

    private static final int TEXT = 0xFFF2F0EA, DIM = 0xFF9AA4B4, LOCKED = 0xFF5C6270, SILVER = 0xFFD8E2EE, RIVER = 0xFF8FB4D8, CUT = 0xFFD06070, GOLD = 0xFFE0C070;
    private static final int PANEL = 0xF412141C, COLUMN = 0xFF1A1C26, DEEP = 0xFF141825, BUTTON = 0xFF2A3040, BUTTON_HOVER = 0xFF3E4A60, EDGE = 0xFF465064;
    private static final int HARMS = 0xFFC8969E, BLESSES = 0xFF96C8AC;
    /** How long a refusal stays, how long an answer is waited for, how long the thread runs through a new pick (milliseconds). */
    private static final long SAID_FOR = 6000, ANSWER = 1500, RUNS = 260;

    /** One thing that can be picked. 'words' are its few letters under the picture; its id, so that a new one needs none of its own. */
    private record Choice(String id, String words, String icon, int color) {
        Choice(String id, String icon, int color) { this(id, id.replace('_', ' '), icon, color); }
    }

    private record Notice(String text, int color) {}

    /** A sentence as it stands under the desk. */
    private record Written(String text, int room, float size, List<FormattedCharSequence> lines) {}

    /** What was picked last, here or on an earlier page. */
    private static Edict picked = new Edict(Edict.Who.ENEMIES, "strikes", "lightning");

    private final List<List<Choice>> bands;
    private final int[] first = new int[4];                         // the first row that is seen, of each band and of the laws
    private final Map<Identifier, Boolean> pictures = new HashMap<>();
    private EdictDeskPacket desk;
    private @Nullable Written written;
    private long takenAt, askedAt, saidAt, pickedAt;
    private String said = "";
    private int band = WHEN, marked;                                // what the keys move: a band, or among the laws the marked one
    private boolean keys, stays, shut;

    private EdictScreen(EdictDeskPacket packet) {
        super(Component.literal("The Edicts"));
        List<Choice> who = new ArrayList<>(), when = new ArrayList<>(), then = new ArrayList<>();
        for (Edict.Who one : Edict.Who.values()) who.add(new Choice(one.id(), one.icon(), DIM));
        for (Edicts.When one : Edicts.whens()) when.add(new Choice(one.id(), one.icon(), DIM));
        for (Edicts.Then one : Edicts.thens()) then.add(new Choice(one.id(), one.icon(), one.harm() ? HARMS : BLESSES));
        bands = List.of(who, when, then);
        if (Edicts.when(picked.when()) == null) picked = with(WHEN, when.getFirst().id);
        if (Edicts.then(picked.then()) == null) picked = with(THEN, then.getFirst().id);
        take(packet, true);
    }

    /** The server's word: open it, change what it shows, or close it. */
    public static void take(EdictDeskPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        EdictScreen open = minecraft.gui.screen() instanceof EdictScreen one ? one : null;
        if (packet.how() == EdictDeskPacket.SHUT) {
            if (open == null) return;
            open.shut = true;
            open.onClose();
        } else if (open != null) {
            open.take(packet, false);
            if (packet.how() == EdictDeskPacket.SPOKEN && !open.stays) open.onClose();          // the words hang in the air now: that is where to look
        } else if (packet.how() == EdictDeskPacket.OPENS) minecraft.gui.setScreen(new EdictScreen(packet));
        // (else: it was closed while this was on its way)
    }

    private void take(EdictDeskPacket packet, boolean fresh) {
        desk = packet;
        takenAt = gameTime();
        askedAt = 0;
        if (fresh) for (int i = WHO; i <= THEN; i++) show(i);
        if (!packet.said().isEmpty()) say(packet.said());
        if (packet.laws().isEmpty() && band == LAWS) band = THEN;
        marked = Math.clamp(marked, 0, Math.max(0, packet.laws().size() - 1));
    }

    private static long gameTime() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0 : minecraft.level.getGameTime();
    }

    private static long now() { return System.currentTimeMillis(); }

    private void say(String text) {
        said = text;
        saidAt = now();
        triggerImmediateNarration(false);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        if (!shut && minecraft.getConnection() != null) PacketHandler.sendToServer(EdictActionPacket.close());
        shut = true;
        super.removed();
    }

    // ---------- what is picked, and what can be

    private static Edict with(int band, String id) {
        return switch (band) {
            case WHO -> new Edict(Edict.Who.of(id), picked.when(), picked.then());
            case WHEN -> new Edict(picked.who(), id, picked.then());
            default -> new Edict(picked.who(), picked.when(), id);
        };
    }

    /** The number of what is picked in this band. */
    private int at(int band) {
        String id = band == WHO ? picked.who().id() : band == WHEN ? picked.when() : picked.then();
        List<Choice> all = bands.get(band);
        for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(id)) return i;
        return 0;
    }

    /** Why this one can't be picked now, or null. A Who or a When only when no Then at all goes with it: the Then can still be changed. */
    private @Nullable String closed(int band, int index) {
        Edict edict = with(band, bands.get(band).get(index).id);
        String why = Edicts.whyNot(edict);
        if (why == null || band == THEN) return why;
        for (Choice then : bands.get(THEN)) if (Edicts.whyNot(new Edict(edict.who(), edict.when(), then.id)) == null) return null;
        return why;
    }

    private void pick(int band, int index) {
        String why = closed(band, index);
        if (why != null) {
            say(why);
            return;
        }
        Edict next = with(band, bands.get(band).get(index).id);
        this.band = band;
        if (!next.equals(picked)) {
            picked = next;
            pickedAt = now();
            said = "";
            triggerImmediateNarration(false);
        }
        show(band);
    }

    /** The next one in this direction that can be picked; none: all stays. */
    private void step(int band, int by) {
        for (int i = at(band) + by; i >= 0 && i < bands.get(band).size(); i += by) if (closed(band, i) == null) {
            pick(band, i);
            return;
        }
    }

    /** Scrolls a band so that its pick can be seen. */
    private void show(int band) {
        int row = at(band) / columns(band);
        first[band] = Math.clamp(first[band], Math.max(0, row - ROWS[band] + 1), row);
    }

    // ---------- the laws that stand

    /** What the server counted when it sent this, less what has passed since. */
    private int still(int ticks) { return (int) Math.max(0, ticks - (gameTime() - takenAt)); }

    /** How many places hang on the right: as many as can stand at once. */
    private int places() {
        int places = Math.max(1, desk.most());
        for (Law law : desk.laws()) places = Math.max(places, Math.min(EdictDeskPacket.MOST_LAWS, law.slot() + 1));
        return places;
    }

    private @Nullable Law lawAt(int place) {
        for (Law law : desk.laws()) if (law.slot() == place) return law;
        return null;
    }

    private @Nullable Law markedLaw() { return keys && band == LAWS && marked < desk.laws().size() ? desk.laws().get(marked) : null; }

    /** The same words stand already: spoken again they take the old ones' place. */
    private boolean standsAlready() {
        for (Law law : desk.laws()) if (law.key().equals(picked.key())) return true;
        return false;
    }

    private boolean isFull() { return desk.laws().size() >= desk.most() && !standsAlready(); }

    /** Why the button is grey, or null. */
    private @Nullable String missing() {
        String why = Edicts.whyNot(picked);
        if (why != null) return why;
        if (isFull()) return (desk.most() == 1 ? "A law stands" : desk.most() + " laws stand") + " already. Take one back, or wait until one ends.";
        int wait = still(desk.cooldown());
        return wait > 0 ? "You can speak the next law in " + seconds(wait) + " s." : null;
    }

    private void speak() {
        if (missing() != null || askedAt != 0 && now() - askedAt < ANSWER) return;
        askedAt = now();
        said = "";
        stays = minecraft.hasShiftDown();
        PacketHandler.sendToServer(EdictActionPacket.write(picked.key()));
    }

    private static void takeBack(Law law) { PacketHandler.sendToServer(EdictActionPacket.strikeOut(law.id())); }

    // ---------- layout

    private int w() { return Math.max(LEAST_W, Math.min(MOST_W, width - 4)); }
    private int left() { return Math.max(0, (width - w()) / 2); }
    private int top() { return Math.max(0, (height - H) / 2); }
    private int lawsW() { return Math.clamp(w() / 5, 62, 84); }
    private int deskX() { return left() + 4; }
    private int deskY() { return top() + HEAD; }
    private int deskW() { return w() - 12 - lawsW(); }
    private int lawsX() { return left() + w() - 4 - lawsW(); }
    private int cardsY() { return deskY() + 12; }
    private int cards() { return (DESK_H - 12) / CARD_H; }
    private int wordsY() { return deskY() + DESK_H + 2; }
    private int footY() { return wordsY() + WORDS_H + 3; }
    private int buttonX() { return left() + w() - 4 - BUTTON_W; }

    /** The first place of Who's row is its title's. */
    private int columns(int band) {
        int size = bands.get(band).size();
        return band == WHO ? size : size <= COLUMNS * ROWS[band] ? COLUMNS : Math.max(COLUMNS, deskW() / CELL_LEAST);
    }
    private int cellW(int band) { return deskW() / (band == WHO ? columns(WHO) + 1 : columns(band)); }
    private int cellX(int band, int index) {
        int own = band == WHO ? 1 : 0, across = columns(band) + own;
        return deskX() + (deskW() - across * cellW(band)) / 2 + (index % columns(band) + own) * cellW(band);
    }
    private int cellY(int band, int index) { return deskY() + BAND[band] + (index / columns(band) - first[band]) * CELL_H; }
    /** Where the thread meets a choice: its drop. */
    private int dropX(int band, int index) { return cellX(band, index) + (cellW(band) - 26) / 2; }

    private boolean isSeen(int band, int index) {
        int row = index / columns(band);
        return row >= first[band] && row < first[band] + ROWS[band];
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    /** The number of the choice under the mouse in this band, or -1. */
    private int over(int band, double mx, double my) {
        for (int i = 0; i < bands.get(band).size(); i++) if (isSeen(band, i) && in(mx, my, cellX(band, i), cellY(band, i), cellW(band), CELL_H)) return i;
        return -1;
    }

    /** The band whose rows are at this height. */
    private int bandAt(double my) { return my < deskY() + BAND[WHEN] - LABEL_H ? WHO : my < deskY() + BAND[THEN] - LABEL_H ? WHEN : THEN; }

    private int placeAt(double mx, double my) {
        if (!in(mx, my, lawsX(), cardsY(), lawsW(), cards() * CARD_H)) return -1;
        int place = first[LAWS] + (int) (my - cardsY()) / CARD_H;
        return place < places() ? place : -1;
    }

    private int cardY(int place) { return cardsY() + (place - first[LAWS]) * CARD_H; }
    private boolean onCross(double mx, double my, int place) { return in(mx, my, lawsX() + lawsW() - 12, cardY(place), 12, 12); }
    private boolean onButton(double mx, double my) { return in(mx, my, buttonX(), footY(), BUTTON_W, BUTTON_H); }

    // ---------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        keys = false;
        for (int i = WHO; i <= THEN; i++) {
            int over = over(i, x, y);
            if (over < 0) continue;
            pick(i, over);
            return true;
        }
        int place = placeAt(x, y);
        Law law = place < 0 ? null : lawAt(place);
        if (law != null && onCross(x, y, place)) takeBack(law);
        else if (onButton(x, y)) speak();
        else return super.mouseClicked(event, doubleClick);
        return true;
    }

    /** Through the choices under the mouse, one at a time; over the laws, through them when they don't all fit. */
    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        int by = -(int) Math.signum(dy);
        if (by == 0) return false;
        if (in(x, y, lawsX(), deskY(), lawsW(), DESK_H)) first[LAWS] = Math.clamp(first[LAWS] + by, 0, Math.max(0, places() - cards()));
        else if (in(x, y, deskX(), deskY(), deskW(), DESK_H)) step(bandAt(y), by);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        switch (event.key()) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> speak();
            case GLFW.GLFW_KEY_TAB -> tab(minecraft.hasShiftDown() ? -1 : 1);
            case GLFW.GLFW_KEY_LEFT -> move(-1, 0);
            case GLFW.GLFW_KEY_RIGHT -> move(1, 0);
            case GLFW.GLFW_KEY_UP -> move(0, -1);
            case GLFW.GLFW_KEY_DOWN -> move(0, 1);
            case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
                Law law = markedLaw();
                if (law != null) takeBack(law);
            }
            default -> { return super.keyPressed(event); }
        }
        return true;
    }

    /** On to the next band, and to the laws when there are any. */
    private void tab(int by) {
        int all = desk.laws().isEmpty() ? 3 : 4;
        if (keys) band = Math.floorMod(band + by, all);
        keys = true;                                                // the first Tab only shows where they are
        if (band == LAWS) mark(marked);
    }

    private void move(int across, int down) {
        keys = true;
        if (band == LAWS) {
            mark(marked + across + down);
            return;
        }
        if (across != 0) {
            step(band, across);
            return;
        }
        int size = bands.get(band).size(), columns = columns(band);
        for (int i = at(band) + down * columns; i >= 0 && i < size; i += down * columns) if (closed(band, i) == null) {
            pick(band, i);
            return;
        }
        band = Math.clamp(band + down, WHO, THEN);                  // past the last row: the next band, where its pick is
    }

    private void mark(int index) {
        marked = Math.clamp(index, 0, Math.max(0, desk.laws().size() - 1));
        if (marked >= desk.laws().size()) return;
        int place = desk.laws().get(marked).slot();
        first[LAWS] = Math.clamp(first[LAWS], Math.max(0, place - cards() + 1), Math.max(0, place));
        triggerImmediateNarration(false);
    }

    // ---------- narration

    @Override
    public Component getNarrationMessage() {
        Law law = markedLaw();
        if (law != null) return Component.literal("A law that stands: " + law.words() + " " + seconds(still(law.ticksLeft())) + " seconds left.");
        List<Notice> notices = notices();
        return Component.literal(Edicts.sentence(picked) + (notices.isEmpty() ? "" : " " + notices.getFirst().text));
    }

    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getNarrationMessage());
        output.add(NarratedElementType.USAGE, "Arrows change the sentence, Tab goes from who to when to then and to the laws that stand, Enter speaks it, Delete takes a law back.");
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        int x = left(), y = top(), w = w();
        first[LAWS] = Math.clamp(first[LAWS], 0, Math.max(0, places() - cards()));
        for (int i = WHO; i <= THEN; i++) first[i] = Math.clamp(first[i], 0, Math.max(0, rows(i) - ROWS[i]));        // the window may have changed
        g.fillGradient(0, 0, width, height, 0x88060810, 0xB0060810);
        g.fill(x, y, x + w, y + H, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + H - 1, PANEL);
        g.text(font, title.getString(), x + 6, y + 4, TEXT);
        String holds = "A law holds for " + desk.seconds() + " s, " + desk.radius() + " blocks round you";
        g.text(font, holds, x + w - 6 - font.width(holds), y + 4, DIM);

        desk(g, mx, my);
        laws(g, mx, my);
        sentence(g, mx, my);
        foot(g, mx, my);
        tooltips(g, mx, my);
    }

    /** The three bands. Each hangs from a beam of its own, and one thread ties what is picked. */
    private void desk(GuiGraphicsExtractor g, int mx, int my) {
        int x = deskX(), y = deskY(), w = deskW();
        g.fillGradient(x, y, x + w, y + DESK_H, DEEP, COLUMN);
        corners(g);
        for (int band = WHO; band <= THEN; band++) {
            int beam = band == WHO ? y + 1 : y + BAND[band] - 5, seen = Math.min(columns(band), bands.get(band).size());
            int from = band == WHO ? cellX(WHO, 0) : x + 7 + font.width(TITLES[band]);
            g.fill(from, beam, x + w - 3, beam + 1, 0x608FB4D8);
            for (int i = 0; i < seen; i++) {
                int thread = dropX(band, i) + 4;
                g.fill(thread, beam + 1, thread + 1, y + BAND[band] + (rows(band) > 1 ? CELL_H : 0), 0x30D8E2EE);
            }
        }
        tie(g);
        for (int band = WHO; band <= THEN; band++) {
            boolean here = keys && this.band == band;
            int tx = x + 4, ty = band == WHO ? y + BAND[WHO] + 9 : y + BAND[band] - LABEL_H;
            if (band != WHO) g.fill(tx - 1, ty, tx + font.width(TITLES[band]) + 1, ty + 8, DEEP);
            g.text(font, TITLES[band], tx, ty, here ? 0xFFFFFFFF : RIVER);
            if (here) g.fill(tx, ty + 8, tx + font.width(TITLES[band]) - 1, ty + 9, 0xFFFFFFFF);
            int over = over(band, mx, my), at = at(band);
            for (int i = 0; i < bands.get(band).size(); i++) if (isSeen(band, i)) cell(g, band, i, i == at, i == over);
            if (rows(band) > ROWS[band]) {
                int all = rows(band), h = ROWS[band] * CELL_H, by = y + BAND[band];
                g.fill(x + w - 2, by + h * first[band] / all, x + w - 1, by + h * (first[band] + ROWS[band]) / all, SILVER);
            }
        }
    }

    private int rows(int band) { return (bands.get(band).size() + columns(band) - 1) / columns(band); }

    /** A drop, its picture beside it, its word below. */
    private void cell(GuiGraphicsExtractor g, int band, int index, boolean lit, boolean over) {
        Choice one = bands.get(band).get(index);
        int x = cellX(band, index), y = cellY(band, index), w = cellW(band), dx = dropX(band, index);
        boolean open = closed(band, index) == null;
        if (lit) {
            g.fill(x + 1, y, x + w - 1, y + CELL_H, open ? 0x608FB4D8 : 0x40D06070);
            g.fill(x + 1, y, x + w - 1, y + 1, open ? 0xC0D8E2EE : 0xA0D06070);
            g.fill(x + 1, y + CELL_H - 1, x + w - 1, y + CELL_H, open ? 0xC0D8E2EE : 0xA0D06070);
        } else if (over) g.fill(x + 1, y, x + w - 1, y + CELL_H, open ? 0x388FB4D8 : 0x20FFFFFF);
        int tint = open ? 0xFFFFFFFF : 0xFF50545E;
        Identifier drop = texture(FateSpindle.ID + (lit && open ? "/edict_drop_lit" : "/edict_drop"));
        if (there(drop)) g.blit(RenderPipelines.GUI_TEXTURED, drop, dx, y, 0f, 0f, 9, 14, 9, 14, 9, 14, tint);
        else g.fill(dx + 3, y + 4, dx + 6, y + 10, !open ? LOCKED : lit ? 0xFFFFFFFF : 0xFF9FB0C4);
        picture(g, one.icon, dx + 10, y + 1, tint);
        String words = cut(one.words, w - 1);
        g.text(font, words, x + (w - font.width(words) + 1) / 2, y + 18, !open ? LOCKED : lit ? 0xFFFFFFFF : over ? TEXT : one.color);
    }

    private void picture(GuiGraphicsExtractor g, String icon, int x, int y, int tint) {
        Identifier picture = texture(icon);
        if (there(picture)) {
            g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, 16, 16, 16, 16, 16, 16, tint);
            return;
        }
        g.fill(x, y, x + 16, y + 16, EDGE);
        String letters = icon.substring(icon.lastIndexOf('_') + 1);
        letters = letters.substring(0, Math.min(2, letters.length())).toUpperCase(Locale.ROOT);
        g.text(font, letters, x + 8 - font.width(letters) / 2, y + 4, tint == 0xFFFFFFFF ? TEXT : LOCKED);
    }

    /** The beads the beam of the first band hangs between. */
    private void corners(GuiGraphicsExtractor g) {
        Identifier corners = texture(FateSpindle.ID + "/edict_corners");
        if (!there(corners)) return;
        g.blit(RenderPipelines.GUI_TEXTURED, corners, deskX(), deskY(), 0f, 0f, 16, 16, 16, 16, 32, 16, 0xB0FFFFFF);
        g.blit(RenderPipelines.GUI_TEXTURED, corners, deskX() + deskW() - 16, deskY(), 16f, 0f, 16, 16, 16, 16, 32, 16, 0xB0FFFFFF);
    }

    /** From drop to drop and down into the sentence: one thread, with light running along it. After a new pick it is drawn anew. */
    private void tie(GuiGraphicsExtractor g) {
        List<int[]> way = new ArrayList<>();
        for (int band = WHO; band <= THEN; band++) if (isSeen(band, at(band))) way.add(new int[]{dropX(band, at(band)) + 4, cellY(band, at(band)) + 9});
        way.add(new int[]{deskX() + deskW() / 2, wordsY()});
        double all = 0, done = 0;
        for (int i = 1; i < way.size(); i++) all += far(way.get(i - 1), way.get(i));
        double shown = all * Math.min(1, (now() - pickedAt) / (double) RUNS), run = now() % 1200 / 1200.0 * 24;
        boolean whole = Edicts.whyNot(picked) == null;
        for (int i = 1; i < way.size(); i++) {
            int[] a = way.get(i - 1), b = way.get(i);
            double length = far(a, b);
            for (double at = 0; at < length && done + at < shown; at++) {
                int x = (int) Math.round(a[0] + (b[0] - a[0]) * at / length), y = (int) Math.round(a[1] + (b[1] - a[1]) * at / length);
                boolean light = whole && (done + at - run + 2400) % 24 < 4;
                g.fill(x, y, x + 1, y + (light ? 2 : 1), light ? 0xE0FFFFFF : whole ? 0xA0A8BCD4 : 0xB08A4450);
            }
            done += length;
        }
    }

    private static double far(int[] a, int[] b) { return Math.max(1, Math.hypot(b[0] - a[0], b[1] - a[1])); }

    // ---- the laws

    private void laws(GuiGraphicsExtractor g, int mx, int my) {
        int x = lawsX(), y = deskY(), w = lawsW();
        g.fill(x, y, x + w, y + DESK_H, COLUMN);
        g.text(font, "Laws", x + 3, y + 2, keys && band == LAWS ? 0xFFFFFFFF : RIVER);
        String count = desk.laws().size() + "/" + desk.most();
        g.text(font, count, x + w - 3 - font.width(count), y + 2, isFull() ? CUT : DIM);
        int over = placeAt(mx, my);
        for (int place = first[LAWS]; place < Math.min(places(), first[LAWS] + cards()); place++) {
            Law law = lawAt(place);
            if (law == null) empty(g, place);
            else card(g, law, place, place == over, over == place && onCross(mx, my, place));
        }
        if (places() > cards()) {
            int h = cards() * CARD_H, all = places();
            g.fill(x + w - 1, cardsY() + h * first[LAWS] / all, x + w, cardsY() + h * (first[LAWS] + cards()) / all, SILVER);
        }
    }

    /** Nothing stands here yet: only the thread it would hang on. */
    private void empty(GuiGraphicsExtractor g, int place) {
        int x = lawsX(), y = cardY(place), w = lawsW();
        g.outline(x + 2, y, w - 4, CARD_H - 2, 0x30D8E2EE);
        Identifier drop = texture(FateSpindle.ID + "/edict_drop");
        if (there(drop)) g.blit(RenderPipelines.GUI_TEXTURED, drop, x + w / 2 - 5, y + 14, 0f, 0f, 9, 14, 9, 14, 9, 14, 0x50FFFFFF);
    }

    /** Its three pictures on a thread, its two words, how long it still holds, how often it was broken. */
    private void card(GuiGraphicsExtractor g, Law law, int place, boolean over, boolean cross) {
        int x = lawsX(), y = cardY(place), w = lawsW();
        Edict edict = Edict.of(law.key());
        Edicts.Then then = edict == null ? null : Edicts.then(edict.then());
        boolean harm = then == null || then.harm(), same = law.key().equals(picked.key());
        g.fill(x + 1, y, x + w - 1, y + CARD_H - 1, over ? BUTTON_HOVER : BUTTON);
        g.fill(x + 1, y, x + 2, y + CARD_H - 1, harm ? 0xFFB03A4A : BLESSES);
        if (law == markedLaw() || same) g.outline(x + 1, y, w - 2, CARD_H - 1, law == markedLaw() ? 0xFFFFFFFF : 0x90D8E2EE);
        int apart = (w - 13 - 48) / 2;
        if (edict != null) {
            if (apart > 1) g.fill(x + 3, y + 9, x + 3 + 48 + 2 * apart, y + 10, 0x80D8E2EE);
            for (int i = WHO; i <= THEN; i++) picture(g, iconOf(i, edict), x + 3 + i * (16 + apart), y + 1, 0xFFFFFFFF);
            g.text(font, cut(edict.when().replace('_', ' '), w - 6), x + 4, y + 18, TEXT);
            g.text(font, cut(edict.then().replace('_', ' '), w - 6), x + 4, y + 27, harm ? HARMS : BLESSES);
        }
        g.text(font, "x", x + w - 8, y + 1, cross ? 0xFFFFFFFF : CUT);
        int left = still(law.ticksLeft()), room = w - 6;
        boolean ends = left <= 200 && now() / 400 % 2 == 0;
        g.text(font, clock(left), x + 4, y + 36, ends ? GOLD : DIM);
        if (law.breaches() > 0) {
            String broken = "broken " + law.breaches();
            if (font.width(broken) + font.width(clock(left)) + 6 > room) broken = law.breaches() + "x";
            g.text(font, broken, x + w - 4 - font.width(broken), y + 36, CUT);
        }
        int bar = Math.clamp((long) room * left / Math.max(1, law.ticks()), 0, room);
        g.fill(x + 3, y + CARD_H - 3, x + 3 + room, y + CARD_H - 2, DEEP);
        g.fill(x + 3, y + CARD_H - 3, x + 3 + bar, y + CARD_H - 2, left <= 200 ? GOLD : RIVER);
    }

    private String iconOf(int band, Edict edict) {
        String id = band == WHO ? edict.who().id() : band == WHEN ? edict.when() : edict.then();
        for (Choice one : bands.get(band)) if (one.id.equals(id)) return one.icon;
        return id;
    }

    // ---- the sentence

    /** What the mouse is over, picked in place of what is; null when it is over nothing that can be picked, or over the pick itself. */
    private @Nullable Edict wouldBe(int mx, int my) {
        for (int band = WHO; band <= THEN; band++) {
            int over = over(band, mx, my);
            if (over >= 0) return over == at(band) || closed(band, over) != null ? null : with(band, bands.get(band).get(over).id);
        }
        return null;
    }

    private void sentence(GuiGraphicsExtractor g, int mx, int my) {
        int x = deskX(), y = wordsY(), w = w() - 8;
        g.fill(x, y, x + w, y + WORDS_H, COLUMN);
        g.fill(x, y, x + w, y + 1, 0x808FB4D8);
        int place = placeAt(mx, my);
        Law law = place < 0 ? markedLaw() : lawAt(place);
        Edict other = wouldBe(mx, my);
        String text = law != null ? law.words() : Edicts.sentence(other != null ? other : picked);
        int color = law != null ? SILVER : other != null ? RIVER : Edicts.whyNot(picked) != null ? CUT : 0xFFFFFFFF;
        Written now = written(text, w - 12);
        float high = high(now.lines.size(), now.size);
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2f, y + 1 + (WORDS_H - high) / 2f);
        g.pose().scale(now.size, now.size);
        for (int i = 0; i < Math.min(3, now.lines.size()); i++) g.text(font, now.lines.get(i), -font.width(now.lines.get(i)) / 2, i * 10, color);
        g.pose().popMatrix();
    }

    private static float high(int lines, float size) { return (lines * 10 - 2) * size; }

    /** In the largest letters in which all of it fits, and its lines about as long as each other. */
    private Written written(String text, int room) {
        if (written != null && written.room == room && written.text.equals(text)) return written;
        Component words = Component.literal(text);
        float size = 1;
        for (float one : SIZES) if (one > size && high(font.split(words, (int) (room / one)).size(), one) <= WORDS_H - 4) size = one;
        int wide = (int) (room / size);
        List<FormattedCharSequence> lines = font.split(words, wide);
        for (int less = wide - 4; lines.size() > 1 && less > wide / 2; less -= 4) {
            List<FormattedCharSequence> closer = font.split(words, less);
            if (closer.size() > lines.size()) break;
            lines = closer;
        }
        written = new Written(text, room, size, lines);
        return written;
    }

    // ---- the foot: what there is to know, and the button

    /** The most important first. */
    private List<Notice> notices() {
        List<Notice> all = new ArrayList<>();
        if (!said.isEmpty() && now() - saidAt < SAID_FOR) all.add(new Notice(said, CUT));
        String why = Edicts.whyNot(picked);
        if (why != null && all.isEmpty()) all.add(new Notice(why, CUT));
        else if (why != null) return all;
        else if (isFull()) all.add(new Notice(missing(), CUT));
        else if (standsAlready()) all.add(new Notice("It stands already. Spoken again, its time starts anew.", GOLD));
        Edicts.Then then = Edicts.then(picked.then());
        if (picked.who() == Edict.Who.EVERYONE) all.add(new Notice("Binds you too, and a third stronger.", GOLD));
        if (then != null && why == null) all.add(new Notice(!then.harm() ? "A blessing. Nobody can break it."
                : picked.who() == Edict.Who.FRIENDS ? "Broken three times, it strikes harder." : "Broken three times: the Judge's blade.", DIM));
        return all;
    }

    private void foot(GuiGraphicsExtractor g, int mx, int my) {
        int room = w() - 14 - BUTTON_W, line = 0;
        for (Notice notice : notices()) {
            List<FormattedCharSequence> lines = font.split(Component.literal(notice.text), room);
            if (line + lines.size() > 2 && line > 0) continue;      // no room for this one: a shorter one may still fit
            for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), deskX() + 2, footY() + 1 + 10 * line++, notice.color);
            if (line >= 2) break;
        }
        button(g, mx, my);
    }

    private void button(GuiGraphicsExtractor g, int mx, int my) {
        int x = buttonX(), y = footY(), wait = still(desk.cooldown());
        boolean ready = missing() == null, over = onButton(mx, my);
        g.fill(x, y, x + BUTTON_W, y + BUTTON_H, ready ? SILVER : EDGE);
        g.fill(x + 1, y + 1, x + BUTTON_W - 1, y + BUTTON_H - 1, over && ready ? BUTTON_HOVER : BUTTON);
        if (wait > 0) {                                             // it fills up again
            int full = BUTTON_W - 2, done = Math.clamp(full - (long) full * wait / Math.max(wait, Math.max(1, desk.every())), 0, full);
            g.fill(x + 1, y + 1, x + 1 + done, y + BUTTON_H - 1, 0xFF343E54);
        }
        Identifier quill = texture(FateSpindle.ID + "/edict_quill");
        boolean picture = there(quill);
        if (picture) g.blit(RenderPipelines.GUI_TEXTURED, quill, x + 4, y + 2, 0f, 0f, 16, 16, 16, 16, 16, 16, ready ? 0xFFFFFFFF : 0xFF606470);
        String words = wait > 0 ? "Again in " + seconds(wait) + " s" : "Speak it";
        g.text(font, words, x + (picture ? 58 : 48) - font.width(words) / 2, y + 6, ready ? 0xFFFFFFFF : wait > 0 ? DIM : LOCKED);
    }

    // ---- tooltips

    private void tooltips(GuiGraphicsExtractor g, int mx, int my) {
        for (int band = WHO; band <= THEN; band++) {
            int over = over(band, mx, my);
            if (over < 0) continue;
            String why = closed(band, over);
            tip(g, about(band, bands.get(band).get(over).id) + (why == null ? "" : "\n" + why), mx, my);
            return;
        }
        int place = placeAt(mx, my);
        if (place >= 0) {
            Law law = lawAt(place);
            tip(g, law == null ? "Room for another law." : onCross(mx, my, place) ? "Take it back. It ends at once; what you owe Fate for it stays."
                    : law.words() + "\n" + clock(still(law.ticksLeft())) + " left of " + clock(law.ticks())
                    + (law.breaches() == 0 ? "" : "\nBroken " + (law.breaches() == 1 ? "once" : law.breaches() + " times")), mx, my);
        } else if (onButton(mx, my)) {
            String missing = missing();
            tip(g, missing != null ? missing : "Speak it (Enter). It adds to what you owe Fate.\nWith Shift the page stays open.", mx, my);
        }
    }

    /** What one choice means, in the words the sentence would have. */
    private static String about(int band, String id) {
        if (band == WHO) {
            Edict.Who who = Edict.Who.of(id);
            return who == null ? id : capital(who.words) + "\n" + who.tip;
        }
        if (band == WHEN) {
            Edicts.When when = Edicts.when(id);
            return when == null ? id : (picked.who() == Edict.Who.ME ? "When I " + when.i() : "Whoever " + when.they()) + "\n" + when.tip();
        }
        Edicts.Then then = Edicts.then(id);
        if (then == null) return id;
        String whole = Edicts.sentence(with(THEN, id)), shall = " shall ";
        return capital(whole.substring(whole.indexOf(shall) + shall.length())) + "\n" + then.tip();
    }

    private void tip(GuiGraphicsExtractor g, String text, int mx, int my) {
        g.setTooltipForNextFrame(font, font.split(Component.literal(text), 180), mx, my);
    }

    // ---------- small things

    private static int seconds(int ticks) { return (ticks + 19) / 20; }

    private static String clock(int ticks) {
        int seconds = seconds(ticks);
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }

    private static String capital(String text) { return text.isEmpty() ? "" : Character.toUpperCase(text.charAt(0)) + text.substring(1); }

    private String cut(String text, int room) {
        return font.width(text) - 1 <= room ? text : font.plainSubstrByWidth(text, room - font.width("..")) + "..";
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/" + name + ".png");
    }

    /** A picture that is missing is drawn as plain shapes instead. */
    private boolean there(Identifier picture) {
        return pictures.computeIfAbsent(picture, one -> minecraft.getResourceManager().getResource(one).isPresent());
    }
}
