package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.lukario.circleofinevitability.client.ClientFortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneActionPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneFrenzy;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneOpenPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneTuning;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelOfFortuneWheel.Action;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The die's R wheel (Wheel of Fortune part 9). Three choices around the four bars:
 *
 *    1  Give away    4  Frenzy        click (or 1 / 2 / 3 / 4) a choice
 *       [Luck  Hex  Fortune  Misfortune]
 *   2  Cash in        3  Cast         Cast rolls the die at once and closes the wheel
 *
 *   Give away   pick a bar (1-4), set how much (- / + / Half / All, or the mouse wheel), Give. Stays open to give more.
 *   Cash in     Fortune into a smaller encounter now, or Misfortune dropped on the creature you aimed at. Closes.
 *   Frenzy      switches the die's Frenzy on or off (WheelOfFortuneFrenzy): 5x the rolls, Cast with no wait. Stays open.
 *
 * It only shows and asks: the bars come live from ClientFortuneBars, the aimed creature and the numbers from
 * WheelOfFortuneOpenPacket, and every choice goes to the server as WheelOfFortuneActionPacket (WheelOfFortuneWheel.act
 * checks it all again). Esc on a page goes back to the wheel; Esc on the wheel closes it.
 */
public final class WheelOfFortuneScreen extends Screen {
    private static final int GOLD = 0xFFE3C15A, TEXT = 0xFFF4EBD0, DIM = 0xFFB4A7BD, LOCKED = 0xFF6E6676;
    private static final int PANEL = 0xF21A1712, ROW_BG = 0xFF2A251C, ROW_HOVER = 0xFF3D3526, PICKED = 0xFF4A3D1E;
    private static final int ACCENT = 0xFF9C7A2A, ACCENT_HOVER = 0xFFC29A3A, BUTTON_OFF = 0xFF3A3340, WARN = 0xFFE0896A;
    /** Bar colours: Luck gold, Hex violet, Fortune pale green, Misfortune deep red. */
    private static final int[] BAR_RGB = {0xFFE8C84A, 0xFF9A5BD6, 0xFF8FE3A2, 0xFFB8333F};
    private static final String[] BAR_NAME = {"Luck", "Hex", "Fortune", "Misfortune"};
    private static final Bar[] BARS = {Bar.LUCK, Bar.HEX, Bar.FORTUNE, Bar.MISFORTUNE};

    private enum Page { WHEEL, GIVE, CASH, EXCHANGE }

    private WheelOfFortuneOpenPacket state;
    private long receivedAt;
    private Page page = Page.WHEEL;
    private int giveBar = 0;
    private double giveAmount = -1, fortuneAmount = -1, misfortuneAmount = -1;    // -1: not set yet
    private double luckAmount = -1, hexAmount = -1;                               // the Exchange page, -1: not set yet

    /** A clickable box drawn this frame. */
    private record Button(int x0, int y0, int x1, int y1, boolean enabled, Runnable onClick) {
        boolean over(double x, double y) { return x >= x0 && x < x1 && y >= y0 && y < y1; }
    }

    private final List<Button> buttons = new ArrayList<>();

    private WheelOfFortuneScreen(WheelOfFortuneOpenPacket state) {
        super(Component.literal("The Wheel of Fortune"));
        take(state);
    }

    /** From WheelOfFortuneOpenPacket: opens the wheel, or (refresh) updates the open one. */
    public static void show(WheelOfFortuneOpenPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof WheelOfFortuneScreen open) {
            open.take(packet);
            return;
        }
        if (packet.refresh()) return;                           // it was closed meanwhile: do not reopen
        mc.gui.setScreen(new WheelOfFortuneScreen(packet));
    }

    private void take(WheelOfFortuneOpenPacket packet) {
        state = packet;
        receivedAt = gameTime();
    }

    private static long gameTime() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime();
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------- data

    private static double have(int bar) {
        return ClientFortuneBars.get(BARS[bar]);
    }

    private static double max(int bar) {
        return BARS[bar].max;
    }

    private int castLeft() {
        if (frenzy()) return 0;
        return (int) Math.max(0, state.castLeft() - (gameTime() - receivedAt));
    }

    private boolean hasTarget() {
        return state.targetId() >= 0;
    }

    private double power() {
        return state.awake() ? 1 : .5;
    }

    private double fortuneStrength(double spend) {
        if (spend < state.minFortune()) return 0;
        double span = Math.max(1e-6, state.encounterAt() - state.minFortune());
        double t = Math.clamp((spend - state.minFortune()) / span, 0, 20);
        return Math.min(WheelOfFortuneTuning.ENCOUNTER_MAX_STRENGTH, state.cashLow() + (state.cashTop() - state.cashLow()) * t) * power();
    }

    private double misfortuneStrength(double spend) {
        return Math.min(10, spend / Math.max(1e-6, WheelOfFortuneTuning.DISASTER_AT) * state.dropStrength()) * power();
    }

    /** Keeps an amount between 'min' and what they have; -1 (unset) starts at 'start'. */
    private static double fit(double amount, double start, double min, double have) {
        if (amount < 0) amount = start;
        return Math.clamp(Math.min(amount, have), Math.min(min, have), Math.max(0, have));
    }

    /** How far one click or scroll moves 'bar': Luck / Hex in giveStep, Fortune / Misfortune (0..100 levels) by GIVE_STEP_LEVELS. */
    private double step(int bar) {
        return bar >= 2 ? Math.max(.1, WheelOfFortuneTuning.GIVE_STEP_LEVELS) : Math.max(1, state.giveStep());
    }

    private void fitAmounts() {
        giveAmount = fit(giveAmount, step(giveBar), 0, have(giveBar));
        fortuneAmount = fit(fortuneAmount, have(2), state.minFortune(), have(2));
        misfortuneAmount = fit(misfortuneAmount, have(3), state.minMisfortune(), have(3));
        luckAmount = fit(luckAmount, exchangeable(0), 0, exchangeable(0));
        hexAmount = fit(hexAmount, exchangeable(1), 0, exchangeable(1));
    }

    private static double rate() {
        return Math.max(1e-6, WheelOfFortuneTuning.EXCHANGE_RATE);
    }

    /** The most Luck (0) or Hex (1) that can be cashed in now: what you have, up to the room in Fortune / Misfortune. */
    private static double exchangeable(int from) {
        int to = from == 0 ? 2 : 3;
        return Math.max(0, Math.min(have(from), (max(to) - have(to)) * rate()));
    }

    private static String num(double value) {
        double r = Math.round(value * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.format(Locale.ROOT, "%.1f", r);
    }

    private static String percent(double share) {
        return Math.round(share * 100) + "%";
    }

    private static String seconds(int ticks) {
        return (ticks + 19) / 20 + " s";
    }

    // ---------- sending

    private void send(Action action, int bar, double amount) {
        PacketHandler.sendToServer(new WheelOfFortuneActionPacket(action, bar, (float) amount, state.targetId()));
    }

    private void give() {
        if (!hasTarget() || giveAmount <= 0) return;
        send(Action.GIVE, giveBar, giveAmount);                 // stays open; the server sends a refresh
        giveAmount = -1;
    }

    private void cashFortune() {
        send(Action.CASH_FORTUNE, 2, fortuneAmount);
        onClose();
    }

    private void dropMisfortune() {
        send(Action.CASH_MISFORTUNE, 3, misfortuneAmount);
        onClose();
    }

    private void cast() {
        if (castLeft() > 0) return;
        send(Action.CAST, 0, 0);
        onClose();
    }

    private void choose(int option) {
        switch (option) {
            case 0 -> page = Page.GIVE;
            case 1 -> page = Page.CASH;
            case 2 -> cast();
            case 3 -> send(Action.FRENZY, 0, 0);                // the die's stack changes: frenzy() reads it live
            default -> { }
        }
    }

    /** True while the player's die is in Frenzy (read from the stack, so it follows the switch at once). */
    private boolean frenzy() {
        return WheelOfFortuneFrenzy.on(Minecraft.getInstance().player);
    }

    // ---------- layout of the wheel page

    private static final int TILE_W = 104, TILE_H = 36, RING_X = 100, RING_Y = 64;

    private static final int TILES = 4;

    /** Where option 'i' sits (centre): Give away top-left, Frenzy top-right, Cash in bottom-left, Cast bottom-right. */
    private int[] tileCentre(int i) {
        int cx = width / 2, cy = height / 2 + 8;
        return switch (i) {
            case 0 -> new int[]{cx - 62, cy - RING_Y};
            case 1 -> new int[]{cx - 80, cy + 52};
            case 2 -> new int[]{cx + 80, cy + 52};
            default -> new int[]{cx + 62, cy - RING_Y};
        };
    }

    private int tileAt(double x, double y) {
        for (int i = 0; i < TILES; i++) {
            int[] c = tileCentre(i);
            if (Math.abs(x - c[0]) <= TILE_W / 2.0 && Math.abs(y - c[1]) <= TILE_H / 2.0) return i;
        }
        return -1;
    }

    // ---------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double x = event.x(), y = event.y();
        if (page == Page.WHEEL) {
            int tile = tileAt(x, y);
            if (tile >= 0) choose(tile);
            return true;
        }
        for (Button button : buttons) {
            if (button.over(x, y)) {
                if (button.enabled()) button.onClick().run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        double sign = Math.signum(dy);
        if (page == Page.GIVE) giveAmount = Math.max(0, giveAmount + step(giveBar) * sign);
        else if (page == Page.EXCHANGE) {
            if (y < height / 2.0) luckAmount = Math.max(0, luckAmount + step(2) * rate() * sign);
            else hexAmount = Math.max(0, hexAmount + step(3) * rate() * sign);
        } else if (page == Page.CASH) {
            if (y < height / 2.0) fortuneAmount = Math.max(0, fortuneAmount + step(2) * sign);
            else misfortuneAmount = Math.max(0, misfortuneAmount + step(3) * sign);
        }
        fitAmounts();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == GLFW.GLFW_KEY_ESCAPE && page != Page.WHEEL) {
            page = page == Page.EXCHANGE ? Page.CASH : Page.WHEEL;
            return true;
        }
        int number = key - GLFW.GLFW_KEY_1;
        if (page == Page.WHEEL && number >= 0 && number < TILES) {
            choose(number);
            return true;
        }
        if (page == Page.GIVE && number >= 0 && number < 4) {
            giveBar = number;
            giveAmount = -1;
            return true;
        }
        if (page == Page.GIVE && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            give();
            return true;
        }
        return super.keyPressed(event);                         // Esc closes the wheel
    }

    // ---------- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.minecraft.gui.hud.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
        buttons.clear();
        fitAmounts();
        g.fillGradient(0, 0, width, height, 0x70000000, 0xA0000000);
        switch (page) {
            case WHEEL -> drawWheel(g, mx, my);
            case GIVE -> drawGive(g, mx, my);
            case CASH -> drawCash(g, mx, my);
            case EXCHANGE -> drawExchange(g, mx, my);
        }
    }

    private void drawWheel(GuiGraphicsExtractor g, int mx, int my) {
        int cx = width / 2, cy = height / 2 + 8;
        // the rim: a ring of gold studs
        for (int i = 0; i < 48; i++) {
            double a = Math.toRadians(i * 7.5);
            int x = cx + (int) Math.round(Math.cos(a) * RING_X), y = cy + (int) Math.round(Math.sin(a) * RING_Y);
            g.fill(x - 1, y - 1, x + 1, y + 1, i % 4 == 0 ? GOLD : 0x99E3C15A);
        }
        g.centeredText(font, title.getString() + (state.awake() ? "" : "  (dormant: half strength)"), cx,
                cy - RING_Y - 46, GOLD);
        g.centeredText(font, aimedLine(), cx, cy - RING_Y - 34, hasTarget() ? TEXT : DIM);

        // the four bars in the hub
        int bw = 132, bx = cx - bw / 2, by = cy - 26;
        for (int i = 0; i < 4; i++) drawBar(g, bx, by + i * 13, bw, i);

        // the three choices
        int hovered = tileAt(mx, my);
        boolean frenzy = frenzy();
        String[] labels = {"1  Give away", "2  Cash in", "3  Cast", frenzy ? "4  Frenzy: ON" : "4  Frenzy: off"};
        int left = castLeft();
        String[] details = {
                hasTarget() ? "to " + state.targetName() : "aim at a creature first",
                "Fortune " + num(have(2)) + "   Misfortune " + num(have(3)),
                left > 0 ? "ready in " + seconds(left) : frenzy ? "roll now, no wait" : "roll the die now",
                frenzy ? "click to calm it" : "spin " + WheelOfFortuneTuning.FRENZY_SPEED + "x faster"};
        for (int i = 0; i < TILES; i++) {
            int[] c = tileCentre(i);
            boolean locked = i == 2 && left > 0;
            int x0 = c[0] - TILE_W / 2, y0 = c[1] - TILE_H / 2;
            g.fill(x0, y0, x0 + TILE_W, y0 + TILE_H, i == hovered && !locked ? ROW_HOVER : ROW_BG);
            g.fill(x0, y0, x0 + TILE_W, y0 + 1, locked ? LOCKED : i == 3 && frenzy ? WARN : GOLD);
            g.fill(x0, y0 + TILE_H - 1, x0 + TILE_W, y0 + TILE_H, locked ? LOCKED : ACCENT);
            g.centeredText(font, labels[i], c[0], y0 + 7, locked ? LOCKED : i == hovered ? GOLD : TEXT);
            g.centeredText(font, font.plainSubstrByWidth(details[i], TILE_W - 6), c[0], y0 + 21, locked ? LOCKED : DIM);
        }
        if (hovered >= 0) {
            String tip = switch (hovered) {
                case 0 -> "Pass Luck, Hex, Fortune or Misfortune to the creature you aimed at.\nEnemies: Hex and Misfortune. "
                        + "Allies: Luck and Fortune.\nGambler's debt: you take Hex equal to " + percent(state.debtShare())
                        + " of what you give.";
                case 1 -> "Spend Fortune (at least " + num(state.minFortune()) + ") on a smaller encounter now, or drop "
                        + "Misfortune (at least " + num(state.minMisfortune()) + ") on the creature you aimed at.\nOr turn Luck into "
                        + "Fortune and Hex into Misfortune (" + num(rate()) + " for 1).";
                case 2 -> "Force a roll of the die now: 4-5 Luck, 6 Fortune, 1-2 Hex, 3 nothing.\n"
                        + (frenzy ? "Frenzy: no wait." : "Then it waits " + seconds(state.castTotal()) + ".");
                default -> "Frenzy: the die rolls itself " + WheelOfFortuneTuning.FRENZY_SPEED + "x as fast (every "
                        + WheelOfFortuneTuning.rollEverySeconds(true) + " s) and Cast has no wait.\nCan't Stop Rolling's"
                        + " Hex creeps in with every roll, so " + WheelOfFortuneTuning.FRENZY_SPEED + "x as fast too.";
            };
            g.setTooltipForNextFrame(font, font.split(Component.literal(tip), Math.min(260, width - 24)), mx, my);
        }
        g.centeredText(font, "Click a choice or press 1, 2, 3, 4. Esc closes.", cx, cy + 80, DIM);
    }

    private String aimedLine() {
        if (!hasTarget()) return "Nobody aimed at. Look at a creature when you press R.";
        return "Aimed at " + state.targetName() + ", " + num(state.targetDistance()) + " m"
                + (state.targetFriendly() ? " (ally)" : " (not an ally)");
    }

    /** One bar: its name, a filled strip, and value / max. */
    private void drawBar(GuiGraphicsExtractor g, int x, int y, int w, int bar) {
        double value = have(bar), max = max(bar);
        int nameW = 58, stripW = w - nameW - 44;
        g.text(font, BAR_NAME[bar], x, y + 1, BAR_RGB[bar]);
        g.fill(x + nameW, y + 2, x + nameW + stripW, y + 8, 0xFF2A2630);
        int filled = (int) Math.round(stripW * Math.clamp(value / max, 0, 1));
        g.fill(x + nameW, y + 2, x + nameW + filled, y + 8, BAR_RGB[bar]);
        String text = num(value) + "/" + num(max);
        g.text(font, text, x + w - font.width(text), y + 1, TEXT);
    }

    // ---------- the Give away page

    private int panelWidth() { return Math.min(300, width - 24); }

    private void drawGive(GuiGraphicsExtractor g, int mx, int my) {
        int w = panelWidth(), x = (width - w) / 2, h = 196, y = Math.max(8, (height - h) / 2);
        panel(g, x, y, w, h, "Give away");
        g.text(font, font.plainSubstrByWidth(aimedLine(), w - 20), x + 10, y + 22, hasTarget() ? TEXT : DIM);

        // the bars to pick from
        int ry = y + 38;
        for (int i = 0; i < 4; i++) {
            final int bar = i;
            int yy = ry + i * 20;
            boolean on = giveBar == i, hover = mx >= x + 8 && mx < x + w - 8 && my >= yy && my < yy + 18;
            g.fill(x + 8, yy, x + w - 8, yy + 18, on ? PICKED : hover ? ROW_HOVER : ROW_BG);
            if (on) g.fill(x + 8, yy, x + 10, yy + 18, BAR_RGB[i]);
            drawBar(g, x + 14, yy + 4, w - 28, i);
            buttons.add(new Button(x + 8, yy, x + w - 8, yy + 18, true, () -> { giveBar = bar; giveAmount = -1; }));
        }

        // how much
        double have = have(giveBar), step = step(giveBar);
        int ay = ry + 4 * 20 + 6;
        g.text(font, "How much:", x + 10, ay + 4, DIM);
        int bx = x + 70;
        bx = button(g, mx, my, bx, ay, "-", giveAmount > 0, () -> giveAmount = Math.max(0, giveAmount - step));
        String amount = num(giveAmount) + " " + BAR_NAME[giveBar];
        g.text(font, amount, bx + 2, ay + 4, BAR_RGB[giveBar]);
        bx += Math.max(70, font.width(amount) + 8);
        bx = button(g, mx, my, bx, ay, "+", giveAmount < have, () -> giveAmount = giveAmount + step);
        bx = button(g, mx, my, bx + 4, ay, "Half", have > 0, () -> giveAmount = Math.floor(have / 2));
        button(g, mx, my, bx, ay, "All", have > 0, () -> giveAmount = have);

        // what it means
        int ly = ay + 22;
        double debt = giveAmount * state.debtShare();
        g.text(font, "Gambler's debt: you take +" + num(debt) + " Hex.", x + 10, ly, DIM);
        String warn = sideWarning();
        if (!warn.isEmpty()) g.text(font, font.plainSubstrByWidth(warn, w - 20), x + 10, ly + 11, WARN);

        // Give / Back
        int fy = y + h - 24;
        String label = hasTarget() ? "Give " + num(giveAmount) + " " + BAR_NAME[giveBar] : "Nobody to give to";
        int fx = button(g, mx, my, x + 8, fy, label, hasTarget() && giveAmount > 0, this::give);
        button(g, mx, my, fx + 4, fy, "Back", true, () -> page = Page.WHEEL);
        String keys = "1-4 bar, wheel amount, Enter give";
        g.text(font, keys, x + w - 10 - font.width(keys), fy + 4, LOCKED);
    }

    /** A word when the bar picked helps an enemy or hurts an ally. */
    private String sideWarning() {
        if (!hasTarget()) return "";
        boolean good = giveBar == 0 || giveBar == 2;
        if (good && !state.targetFriendly()) return state.targetName() + " is not your ally: " + BAR_NAME[giveBar] + " helps it.";
        if (!good && state.targetFriendly()) return state.targetName() + " is your ally: " + BAR_NAME[giveBar] + " hurts it.";
        return "";
    }

    // ---------- the Cash in page

    private void drawCash(GuiGraphicsExtractor g, int mx, int my) {
        int w = panelWidth(), x = (width - w) / 2, h = 190, y = Math.max(8, (height - h) / 2);
        panel(g, x, y, w, h, "Cash in");
        double step = step(2);

        // Fortune into an encounter (top half)
        int fy = y + 24;
        g.fill(x + 8, fy, x + w - 8, fy + 70, ROW_BG);
        drawBar(g, x + 14, fy + 5, w - 28, 2);
        double fortune = have(2);
        boolean canFortune = fortune >= state.minFortune();
        int bx = button(g, mx, my, x + 14, fy + 20, "-", fortuneAmount > state.minFortune(),
                () -> fortuneAmount = fortuneAmount - step);
        String amount = num(fortuneAmount) + " Fortune";
        g.text(font, amount, bx + 2, fy + 24, BAR_RGB[2]);
        bx += Math.max(80, font.width(amount) + 8);
        bx = button(g, mx, my, bx, fy + 20, "+", fortuneAmount < fortune, () -> fortuneAmount = fortuneAmount + step);
        button(g, mx, my, bx + 4, fy + 20, "All", canFortune, () -> fortuneAmount = fortune);
        g.text(font, canFortune ? "A smaller encounter now, " + percent(fortuneStrength(fortuneAmount)) + " as strong as a full one."
                : "Needs at least " + num(state.minFortune()) + " Fortune.", x + 14, fy + 41, canFortune ? DIM : LOCKED);
        button(g, mx, my, x + 14, fy + 52 - 1, "Cash in " + num(fortuneAmount) + " Fortune", canFortune, this::cashFortune);

        // Misfortune onto the aimed creature (bottom half)
        int my0 = fy + 78;
        g.fill(x + 8, my0, x + w - 8, my0 + 70, ROW_BG);
        drawBar(g, x + 14, my0 + 5, w - 28, 3);
        double misfortune = have(3);
        boolean canDrop = misfortune >= state.minMisfortune() && hasTarget();
        bx = button(g, mx, my, x + 14, my0 + 20, "-", misfortuneAmount > state.minMisfortune(),
                () -> misfortuneAmount = misfortuneAmount - step);
        amount = num(misfortuneAmount) + " Misfortune";
        g.text(font, amount, bx + 2, my0 + 24, BAR_RGB[3]);
        bx += Math.max(80, font.width(amount) + 8);
        bx = button(g, mx, my, bx, my0 + 20, "+", misfortuneAmount < misfortune, () -> misfortuneAmount = misfortuneAmount + step);
        button(g, mx, my, bx + 4, my0 + 20, "All", misfortune >= state.minMisfortune(), () -> misfortuneAmount = misfortune);
        String why = !hasTarget() ? "Aim at a creature when you press R to drop it on one."
                : misfortune < state.minMisfortune() ? "Needs at least " + num(state.minMisfortune()) + " Misfortune."
                : "A disaster on " + state.targetName() + ", " + percent(misfortuneStrength(misfortuneAmount)) + " strength.";
        g.text(font, font.plainSubstrByWidth(why, w - 28), x + 14, my0 + 41, canDrop ? DIM : LOCKED);
        button(g, mx, my, x + 14, my0 + 51, hasTarget() ? "Drop on " + state.targetName() : "Drop Misfortune", canDrop,
                this::dropMisfortune);

        int bx2 = button(g, mx, my, x + 8, y + h - 22, "Back", true, () -> page = Page.WHEEL);
        bx2 = button(g, mx, my, bx2, y + h - 22, "Luck / Hex", true, () -> page = Page.EXCHANGE);
        if (!state.awake()) g.text(font, "Dormant: half strength.", bx2 + 2, y + h - 18, LOCKED);
    }

    // ---------- the Exchange page: Luck into Fortune, Hex into Misfortune (luka 2026-12-19)

    private void drawExchange(GuiGraphicsExtractor g, int mx, int my) {
        int w = panelWidth(), x = (width - w) / 2, h = 190, y = Math.max(8, (height - h) / 2);
        panel(g, x, y, w, h, "Cash in Luck / Hex");
        exchangeBlock(g, mx, my, x, y + 24, w, 0);
        exchangeBlock(g, mx, my, x, y + 102, w, 1);
        button(g, mx, my, x + 8, y + h - 22, "Back", true, () -> page = Page.CASH);
        String rateText = num(rate()) + " for 1";
        g.text(font, rateText, x + w - 10 - font.width(rateText), y + h - 18, LOCKED);
    }

    /** One half of the Exchange page: 'from' 0 = Luck into Fortune, 1 = Hex into Misfortune. */
    private void exchangeBlock(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int from) {
        int to = from == 0 ? 2 : 3;
        double step = step(to) * rate();
        double most = exchangeable(from);
        g.fill(x + 8, y, x + w - 8, y + 70, ROW_BG);
        drawBar(g, x + 14, y + 5, w - 28, from);
        boolean luck = from == 0;
        double amount = luck ? luckAmount : hexAmount;
        int bx = button(g, mx, my, x + 14, y + 20, "-", amount > 0, () -> setExchange(from, (luck ? luckAmount : hexAmount) - step));
        String text = num(amount) + " " + BAR_NAME[from];
        g.text(font, text, bx + 2, y + 24, BAR_RGB[from]);
        bx += Math.max(80, font.width(text) + 8);
        bx = button(g, mx, my, bx, y + 20, "+", amount < most, () -> setExchange(from, (luck ? luckAmount : hexAmount) + step));
        button(g, mx, my, bx + 4, y + 20, "All", most > 0, () -> setExchange(from, most));
        String why = most <= 0 ? (have(from) <= 0 ? "You have no " + BAR_NAME[from] + "." : "Your " + BAR_NAME[to] + " is full.")
                : "Becomes " + num(amount / rate()) + " " + BAR_NAME[to] + (to == 3 && have(to) + amount / rate() > 10 ? " (past 10: worse than the old worst curse)." : ".");
        g.text(font, font.plainSubstrByWidth(why, w - 28), x + 14, y + 41, most > 0 ? DIM : LOCKED);
        drawBar(g, x + 14, y + 41 + 11, w - 28, to);
        button(g, mx, my, x + w - 14 - font.width("Cash in") - 12, y + 20, "Cash in", most > 0 && amount > 0, () -> {
            send(Action.EXCHANGE, from, luck ? luckAmount : hexAmount);   // stays open; the server sends a refresh
            setExchange(from, -1);
        });
    }

    private void setExchange(int from, double amount) {
        if (from == 0) luckAmount = amount;
        else hexAmount = amount;
    }

    // ---------- pieces

    private void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, String heading) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 2, GOLD);
        g.text(font, heading, x + 10, y + 8, GOLD);
        String name = title.getString();
        g.text(font, name, x + w - 10 - font.width(name), y + 8, DIM);
    }

    /** Draws a button at (x, y) and remembers it for clicks. Returns where the next one goes. */
    private int button(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, boolean enabled, Runnable onClick) {
        int w = font.width(label) + 12;
        Button b = new Button(x, y, x + w, y + 16, enabled, () -> { onClick.run(); fitAmounts(); });
        buttons.add(0, b);                                      // drawn last, so it wins over a row under it
        boolean hover = enabled && b.over(mx, my);
        g.fill(x, y, x + w, y + 16, !enabled ? BUTTON_OFF : hover ? ACCENT_HOVER : ACCENT);
        g.centeredText(font, label, x + w / 2, y + 4, enabled ? TEXT : LOCKED);
        return x + w + 4;
    }
}
