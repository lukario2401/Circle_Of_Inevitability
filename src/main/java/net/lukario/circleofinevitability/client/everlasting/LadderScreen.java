package net.lukario.circleofinevitability.client.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.LadderActionPacket;
import net.lukario.circleofinevitability.network.LadderPacket;
import net.lukario.circleofinevitability.network.LadderPacket.Gate;
import net.lukario.circleofinevitability.network.LadderPacket.Gift;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ladder of Midoro of the Everlasting Pathway: a night sky, and in it a ladder of light. The seven gates hang on it from lead at the
 * bottom to gold at the top, the Formless Door above them all. Open gates are lit, those that can be opened now glimmer, the others are
 * dim. The mouse (or the arrow keys) shows what a gate gives; a click (or Enter) opens it, and what lies behind it fades in: a picture and
 * two lines. With no room left, the click asks which gate closes for it.
 *
 * It knows only what LadderPacket tells it and changes nothing by itself: the server decides (EverlastingLadder) and sends the ladder
 * anew. A picture that is missing is drawn plainly instead.
 */
public final class LadderScreen extends Screen {
    private static final int MOST_W = 560, MOST_H = 316, PAD = 7, LADDER_LEAST = 138, LADDER_MOST = 208, LINE_H = 10, GIFT_H = 20, STARS = 90;
    private static final int VISION_W = 128, VISION_H = 80, PICTURE = 64;
    private static final int NIGHT = 0xFF0B0914, INDIGO = 0xFF1A1636, VIOLET = 0xFF4B3B8F, LILAC = 0xFFCDBBFF, VOICE = 0xFFFFF1C9, DIM = 0xFF8279A8, REFUSED = 0xFFFF9C8A;
    /** How a vision comes: the picture, then its first line, then the second (milliseconds). */
    private static final long PICTURE_FADES = 1400, FIRST_LINE = 1100, SECOND_LINE = 2300, LINE_FADES = 900, FLASH = 900, SAID_FOR = 4500;

    private final Map<Identifier, Boolean> pictures = new HashMap<>();
    private final long openedAt = now();
    private LadderPacket ladder;
    /** The gate that is looked at (it stays when the mouse moves on), the one whose vision is shown, and the one that waits for another to close. */
    private int looked;
    private @Nullable String vision, waiting;
    private long visionAt, flashAt, saidAt;
    private String said = "";
    private int overBefore = -1;
    private boolean shut;

    private LadderScreen(LadderPacket ladder) {
        super(Component.literal("The Ladder of Midoro"));
        this.ladder = ladder;
        for (int i = 0; i < ladder.gates().size(); i++) {
            if (ladder.gates().get(i).state() == LadderPacket.OFFERED) {
                looked = i;
                break;
            }
        }
    }

    /** The server's word: open it, change what it shows, or close it. */
    public static void take(LadderPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        LadderScreen open = minecraft.gui.screen() instanceof LadderScreen one ? one : null;
        if (packet.isShut()) {
            if (open == null) return;
            open.shut = true;
            open.onClose();
        } else if (open != null) {
            open.changed(packet);
        } else {
            minecraft.gui.setScreen(new LadderScreen(packet));
        }
    }

    private void changed(LadderPacket packet) {
        ladder = packet;
        looked = Math.clamp(looked, 0, packet.gates().size() - 1);
        waiting = null;
        if (!packet.said().isEmpty()) say(packet.said());
        if (packet.vision().isEmpty()) return;
        flashAt = now();
        see(packet.vision());
    }

    /** What is behind this gate fades in. */
    private void see(String gate) {
        vision = gate;
        visionAt = now();
        for (int i = 0; i < ladder.gates().size(); i++) if (ladder.gates().get(i).id().equals(gate)) looked = i;
        triggerImmediateNarration(false);
    }

    private void say(String text) {
        said = text;
        saidAt = now();
    }

    private static long now() { return System.currentTimeMillis(); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        if (!shut && minecraft.getConnection() != null) PacketHandler.sendToServer(LadderActionPacket.leave());
        shut = true;
        super.removed();
    }

    // ---------- layout

    private int w() { return Math.min(MOST_W, width - 8); }
    private int h() { return Math.min(MOST_H, height - 6); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int ladderW() { return Math.clamp(w() * 41L / 100, LADDER_LEAST, LADDER_MOST); }
    private int count() { return Math.max(1, ladder.gates().size()); }
    private int step() { return (h() - 2 * PAD) / count(); }
    private int icon() { return Math.min(40, step() - 3); }
    /** The middle of the ladder, and of the gate on this rung (0: the lowest). */
    private int ladderX() { return left() + PAD + 6 + Math.max(24, icon()); }
    private int gateY(int rung) { return top() + h() - PAD - step() * rung - step() / 2; }
    private int textX() { return left() + ladderW() + PAD; }
    private int textW() { return w() - ladderW() - 2 * PAD - 2; }
    private int footY() { return top() + h() - PAD - 2 * LINE_H; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    /** The rung under the mouse, name included, or -1. */
    private int rungAt(double mx, double my) {
        for (int i = 0; i < ladder.gates().size(); i++) if (in(mx, my, left() + PAD, gateY(i) - step() / 2, ladderW() - PAD, step())) return i;
        return -1;
    }

    private Gate gate() { return ladder.gates().get(looked); }

    private @Nullable Gate byId(@Nullable String id) {
        for (Gate gate : ladder.gates()) if (gate.id().equals(id)) return gate;
        return null;
    }

    private boolean showsVision() { return vision != null && vision.equals(gate().id()); }

    // ---------- choosing

    private void look(int rung) {
        if (rung == looked || rung < 0 || rung >= ladder.gates().size()) return;
        looked = rung;
        vision = null;
        triggerImmediateNarration(false);
    }

    /** The gate that is looked at is chosen: open it, close it for the waiting one, or see again what is behind it. */
    private void choose() {
        Gate gate = gate();
        if (gate.state() == LadderPacket.OPEN) {
            if (waiting == null) see(gate.id());
            else if (!gate.takesRoom()) say("Nobody closes that one.");
            else PacketHandler.sendToServer(new LadderActionPacket(waiting, gate.id()));
        } else if (gate.state() == LadderPacket.CLOSED) {
            say(gate.why());
        } else if (gate.id().equals(waiting)) {
            waiting = null;                                             // changed their mind
        } else if (gate.takesRoom() && ladder.roomLeft() <= 0) {
            waiting = gate.id();
            said = "";
            triggerImmediateNarration(false);
        } else {
            waiting = null;
            PacketHandler.sendToServer(new LadderActionPacket(gate.id(), ""));
        }
    }

    // ---------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int rung = event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT ? rungAt(event.x(), event.y()) : -1;
        if (rung < 0) return super.mouseClicked(event, doubleClick);
        look(rung);
        choose();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        look(looked + (int) Math.signum(dy));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        switch (event.key()) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> look(looked + 1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> look(looked - 1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> choose();
            default -> { return super.keyPressed(event); }
        }
        return true;
    }

    // ---------- narration

    @Override
    public Component getNarrationMessage() {
        Gate gate = gate();
        if (showsVision()) return Component.literal(gate.name() + ". " + String.join(" ", gate.vision()));
        return Component.literal(gate.name() + ", " + state(gate) + ". " + gate.insight() + " " + gate.word().name() + ", " + gate.melody().name() + ", " + gate.secret().name() + ". " + hint());
    }

    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getNarrationMessage());
        output.add(NarratedElementType.USAGE, "Up and down look at another gate, Enter chooses it, Escape climbs down.");
    }

    private static String state(Gate gate) {
        return gate.state() == LadderPacket.OPEN ? "open" : gate.state() == LadderPacket.OFFERED ? "it glimmers" : "closed";
    }

    /** What to do now, for the lines at the bottom. */
    private String hint() {
        Gate gate = gate(), next = byId(waiting);
        if (next != null) return gate == next ? "Now choose an open gate that closes for it." : gate.state() == LadderPacket.OPEN && gate.takesRoom() ? "Click: it closes, and " + next.name() + " opens." : "Choose an open gate that closes for " + next.name() + ".";
        if (gate.state() == LadderPacket.OPEN) return showsVision() ? "" : "Click to see again what is behind it.";
        if (gate.state() == LadderPacket.CLOSED) return gate.why();
        return gate.takesRoom() && ladder.roomLeft() <= 0 ? "Click to open it in the place of another." : "Click to open it, for good.";
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        int over = rungAt(mx, my);
        if (over != overBefore && over >= 0) look(over);                // only when it moves on to another, so the keys can lead too
        overBefore = over;

        float in = ease(openedAt, 500);
        g.fillGradient(0, 0, width, height, alpha(NIGHT, 0.62f * in), alpha(INDIGO, 0.72f * in));
        sky(g);
        ladder(g);
        for (int i = 0; i < ladder.gates().size(); i++) gate(g, i, i == looked);
        if (showsVision()) vision(g);
        else gifts(g, mx, my);
        foot(g);
        super.extractRenderState(g, mx, my, tick);
    }

    /** The panel is a piece of night: the picture of it, or a plain one, and stars that never stand quite still. */
    private void sky(GuiGraphicsExtractor g) {
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, alpha(VIOLET, 0.9f));
        g.fillGradient(x, y, x + w, y + h, NIGHT, INDIGO);
        Identifier picture = texture("everlasting/ladder");
        if (there(picture)) g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, w, h, 256, 256, 256, 256, 0xFFFFFFFF);
        g.fill(x + ladderW() + 1, y, x + w, y + h, alpha(NIGHT, 0.5f));     // darker where the text stands
        long seed = 91;
        for (int i = 0; i < STARS; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int sx = x + 2 + (int) Math.floorMod(seed >> 20, w - 4), sy = y + 2 + (int) Math.floorMod(seed >> 36, h - 4);
            double shine = 0.28 + 0.24 * Math.sin(now() / (700.0 + i * 13) + i);
            g.fill(sx, sy, sx + 1, sy + 1, alpha(i % 5 == 0 ? VOICE : LILAC, (float) shine));
        }
        g.fillGradient(x + ladderW(), y + PAD, x + ladderW() + 1, y + h / 2, alpha(LILAC, 0f), alpha(LILAC, 0.35f));
        g.fillGradient(x + ladderW(), y + h / 2, x + ladderW() + 1, y + h - PAD, alpha(LILAC, 0.35f), alpha(LILAC, 0f));
    }

    /** Two rails of light that draw closer the higher they reach, and a rung under every gate and between them. */
    private void ladder(GuiGraphicsExtractor g) {
        int bottom = top() + h() - 2, up = top() + 3, middle = ladderX();
        for (int y = up; y < bottom; y++) {
            float height = (bottom - y) / (float) (bottom - up);
            int half = halfWidth(y), color = alpha(mix(LILAC, VOICE, height), 0.35f + 0.4f * height);
            g.fill(middle - half - 1, y, middle - half + 1, y + 1, color);
            g.fill(middle + half - 1, y, middle + half + 1, y + 1, color);
        }
        for (int i = 0; i < count(); i++) {
            boolean lit = ladder.gates().get(i).state() == LadderPacket.OPEN;
            rung(g, gateY(i) + icon() / 2, lit ? 0.85f : 0.4f);
            rung(g, gateY(i) - step() / 2 + icon() / 2, 0.25f);
        }
    }

    private int halfWidth(int y) {
        float height = (top() + h() - y) / (float) h();
        return Math.round((icon() / 2f + 7) * (1 - 0.3f * height));
    }

    private void rung(GuiGraphicsExtractor g, int y, float strength) {
        if (y < top() + 3 || y >= top() + h() - 2) return;
        int half = halfWidth(y);
        g.fill(ladderX() - half, y, ladderX() + half, y + 1, alpha(VOICE, strength));
    }

    private void gate(GuiGraphicsExtractor g, int rung, boolean looked) {
        Gate gate = ladder.gates().get(rung);
        int cx = ladderX(), cy = gateY(rung), size = icon(), rgb = 0xFF000000 | gate.rgb();
        boolean open = gate.state() == LadderPacket.OPEN, offered = gate.state() == LadderPacket.OFFERED, waits = gate.id().equals(waiting);
        float pulse = (float) (0.5 + 0.5 * Math.sin(now() / 420.0 + rung * 1.7));
        if (open) glow(g, cx, cy, size * 0.72f, rgb, 0.10f);
        if (offered) glow(g, cx, cy, size * (0.66f + 0.12f * pulse), rgb, 0.06f + 0.10f * pulse);
        if (waits) glow(g, cx, cy, size * 0.8f, VOICE, 0.14f);
        if (gate.id().equals(ladder.vision())) {
            float flash = 1 - ease(flashAt, FLASH);
            if (flash > 0) glow(g, cx, cy, size * (1.6f - 0.8f * flash), VOICE, 0.3f * flash);
        }
        int tint = open ? 0xFFFFFFFF : offered ? mix(0xFFB8B0D8, 0xFFFFFFFF, pulse) : 0xFF6E6888;
        door(g, gate, open, cx - size / 2, cy - size / 2, size, tint);
        if (looked) g.outline(cx - size / 2 - 1, cy - size / 2 - 1, size + 2, size + 2, alpha(waiting != null && open ? REFUSED : VOICE, 0.8f));

        int x = cx + Math.max(size / 2 + 4, halfWidth(cy) + 5), room = left() + ladderW() - x - 3;
        String name = gate.name().startsWith("Gate of ") ? gate.name().substring(8) : gate.name().startsWith("The ") ? gate.name().substring(4) : gate.name();
        int color = open ? mix(rgb, VOICE, 0.45f) : offered ? mix(LILAC, VOICE, pulse) : DIM;
        boolean second = step() >= 24;
        g.text(font, cut(name, room), x, cy - (second ? 9 : 4), looked ? VOICE : color, true);
        if (second) g.text(font, cut(open ? "Open" : offered ? "It glimmers" : gate.planet(), room), x, cy + 1, alpha(open ? LILAC : DIM, 0.9f), false);
    }

    /** A gate, or a plain one in its colour when there is no picture. */
    private void door(GuiGraphicsExtractor g, Gate gate, boolean open, int x, int y, int size, int tint) {
        Identifier picture = texture(open ? gate.openPicture() : gate.closedPicture());
        if (there(picture)) {
            g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, size, size, PICTURE, PICTURE, PICTURE, PICTURE, tint);
            return;
        }
        int metal = mix(0xFF000000 | gate.rgb(), NIGHT, gate.state() == LadderPacket.CLOSED ? 0.6f : 0.1f), in = Math.max(2, size / 7);
        g.fill(x + in, y + in, x + size - in, y + size, metal);
        g.fill(x + 2 * in, y, x + size - 2 * in, y + in, metal);
        g.fill(x + 2 * in, y + 2 * in, x + size - 2 * in, y + size, open ? VOICE : NIGHT);
        if (!open) g.fill(x + size / 2, y + 2 * in, x + size / 2 + 1, y + size, metal);
    }

    /** What the gate that is looked at gives. */
    private void gifts(GuiGraphicsExtractor g, int mx, int my) {
        Gate gate = gate();
        int x = textX(), y = head(g, gate), room = textW();
        for (FormattedCharSequence line : font.split(Component.literal(gate.insight()), room)) {
            g.text(font, line, x, y, VOICE, false);
            y += LINE_H;
        }
        y += 4;
        for (Gift gift : List.of(gate.word(), gate.melody(), gate.secret())) {
            if (y + GIFT_H > footY() - LINE_H) break;
            boolean over = in(mx, my, x, y, room, GIFT_H);
            if (over) g.fill(x - 2, y - 1, x + room, y + GIFT_H - 2, alpha(VIOLET, 0.35f));
            icon(g, gift, x, y);
            g.text(font, cut(gift.name(), room - 20), x + 20, y, over ? VOICE : LILAC, false);
            g.text(font, cut(gift.kind(), room - 20), x + 20, y + 9, DIM, false);
            if (over && !gift.description().isEmpty()) g.setTooltipForNextFrame(font, font.split(Component.literal(gift.description()), Math.min(220, width - 30)), mx, my);
            y += GIFT_H;
        }
    }

    /** The name of the gate over a line of its metal; returns where the text below begins. */
    private int head(GuiGraphicsExtractor g, Gate gate) {
        int x = textX(), y = top() + PAD, rgb = 0xFF000000 | gate.rgb();
        String planet = font.width(gate.name()) + font.width(gate.planet()) + 8 <= textW() ? gate.planet() : "";
        g.text(font, cut(gate.name(), textW()), x, y, mix(rgb, VOICE, 0.35f), true);
        g.text(font, planet, x + textW() - font.width(planet), y, DIM, false);
        g.fillGradient(x, y + LINE_H, x + textW(), y + LINE_H + 1, alpha(rgb, 0.8f), alpha(rgb, 0.3f));
        return y + LINE_H + 5;
    }

    /** What lies behind the gate: a picture that comes out of the dark, then one line, then the other. */
    private void vision(GuiGraphicsExtractor g) {
        Gate gate = gate();
        int y = head(g, gate), room = textW();
        List<FormattedCharSequence> first = lines(gate, 0), second = lines(gate, 1);
        int text = (first.size() + second.size()) * LINE_H + 8, space = footY() - y - text;
        int h = Math.min(space, room * VISION_H / VISION_W), w = h * VISION_W / VISION_H, x = textX() + (room - w) / 2;
        if (h > 20) {
            float seen = ease(visionAt, PICTURE_FADES);
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, alpha(0xFF000000 | gate.rgb(), 0.5f * seen));
            g.fillGradient(x, y, x + w, y + h, NIGHT, mix(INDIGO, 0xFF000000 | gate.rgb(), 0.25f));
            Identifier picture = texture(gate.visionPicture());
            if (there(picture)) g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, w, h, VISION_W, VISION_H, VISION_W, VISION_H, alpha(0xFFFFFFFF, seen));
            else door(g, gate, true, x + w / 2 - h / 4, y + h / 4, h / 2, 0xFFFFFFFF);
            y += h + 5;
        }
        y = appears(g, first, y, FIRST_LINE);
        appears(g, second, y + 3, SECOND_LINE);
    }

    private List<FormattedCharSequence> lines(Gate gate, int index) {
        return index < gate.vision().size() ? font.split(Component.literal(gate.vision().get(index)), textW()) : List.of();
    }

    private int appears(GuiGraphicsExtractor g, List<FormattedCharSequence> lines, int y, long after) {
        float seen = ease(visionAt + after, LINE_FADES);
        for (FormattedCharSequence line : lines) {
            if (seen > 0.05f) g.text(font, line, textX(), y, alpha(VOICE, seen), false);
            y += LINE_H;
        }
        return y;
    }

    /** How much room there is, and what a click would do (or why the last one did nothing). */
    private void foot(GuiGraphicsExtractor g) {
        int x = textX(), y = footY(), open = (int) ladder.gates().stream().filter(gate -> gate.takesRoom() && gate.state() == LadderPacket.OPEN).count();
        boolean told = !said.isEmpty() && now() - saidAt < SAID_FOR;
        String text = told ? said : hint();
        List<FormattedCharSequence> lines = font.split(Component.literal(text), textW());
        for (int i = Math.min(2, lines.size()) - 1, at = y; i >= 0; i--, at -= LINE_H) {
            g.text(font, lines.get(i), x, at, told ? REFUSED : waiting != null ? VOICE : LILAC, false);
        }
        g.text(font, cut(open + " of " + ladder.room() + " open", textW()), x, y + LINE_H + 1, DIM, false);
        String away = "Esc: climb down";
        if (font.width(away) + font.width(open + " of " + ladder.room() + " open") + 10 <= textW()) g.text(font, away, x + textW() - font.width(away), y + LINE_H + 1, DIM, false);
    }

    // ---------- small things

    private void icon(GuiGraphicsExtractor g, Gift gift, int x, int y) {
        Identifier picture = texture(gift.icon());
        if (there(picture)) g.blit(RenderPipelines.GUI_TEXTURED, picture, x, y, 0f, 0f, 16, 16, 16, 16, 16, 16, 0xFFFFFFFF);
        else {
            g.fill(x, y, x + 16, y + 16, INDIGO);
            g.outline(x, y, 16, 16, VIOLET);
            String letter = gift.name().startsWith("The ") ? gift.name().substring(4, 5) : gift.name().substring(0, Math.min(1, gift.name().length()));
            g.text(font, letter, x + 8 - font.width(letter) / 2, y + 4, LILAC, false);
        }
    }

    /** A soft round light: thin discs, one in the other. */
    private static void glow(GuiGraphicsExtractor g, int cx, int cy, float radius, int color, float strength) {
        for (int ring = 1; ring <= 4; ring++) {
            int r = Math.round(radius * ring / 4f);
            for (int row = -r; row <= r; row++) {
                int half = (int) Math.round(Math.sqrt(r * r - row * row));
                g.fill(cx - half, cy + row, cx + half + 1, cy + row + 1, alpha(color, strength));
            }
        }
    }

    private String cut(String text, int room) {
        return font.width(text) <= room ? text : font.plainSubstrByWidth(text, Math.max(0, room - font.width(".."))) + "..";
    }

    /** 0 to 1 over this many milliseconds since then, slower at the end. */
    private static float ease(long since, long over) {
        float part = Math.clamp((now() - since) / (float) over, 0f, 1f);
        return 1 - (1 - part) * (1 - part);
    }

    private static int alpha(int argb, float share) {
        return Math.clamp(Math.round((argb >>> 24) * share), 0, 255) << 24 | argb & 0xFFFFFF;
    }

    private static int mix(int one, int other, float share) {
        int mixed = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = one >>> shift & 0xFF, b = other >>> shift & 0xFF;
            mixed |= Math.clamp(Math.round(a + (b - a) * share), 0, 255) << shift;
        }
        return mixed;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/" + name + ".png");
    }

    private boolean there(Identifier picture) {
        return pictures.computeIfAbsent(picture, one -> minecraft.getResourceManager().getResource(one).isPresent());
    }
}
