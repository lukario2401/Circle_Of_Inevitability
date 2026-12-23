package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayVortex;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayVortex.Flow;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexActionPacket;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexActionPacket.Line;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexPacket;
import net.lukario.circleofinevitability.network.ChaosMistPathwayVortexPacket.Party;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The Vortex screen of the Chaos Mist Pathway: the parties stand in a ring, you among them. Pick a flow at the bottom (or 1
 * to 6), then drag from the one who gives to the one who gets. Right-click a line to take it away. The buttons on the
 * right draw a whole pattern at once. Enter or "Weave" sends the lines; the server checks them (ChaosMistPathwayVortex.drawn).
 */
public final class ChaosMistPathwayVortexScreen extends Screen {
    private static final int WIDTH = 256, HEIGHT = 160, SIDE = 92, NODE = 11, FLOW = 22;
    private static final int TEXT = 0xFFEDEDED, DIM = 0xFFA6A6AE, LOCKED = 0xFF66666E, GOLD = 0xFFE0B04A;
    private static final int PANEL = 0xF2181A1E, BUTTON = 0xFF2E3138, BUTTON_HOVER = 0xFF454A54, NODE_BG = 0xE0202228;
    /** Ring colour by Party.side: you, a partner, a friend, anyone else. */
    private static final int[] SIDES = {0xFFE4E4E8, 0xFFE0B04A, 0xFF70C080, 0xFFB05050};
    private static final Identifier BACKGROUND = texture("vortex_background");

    private record Spot(int x, int y) {}

    private record Button(int x, int y, int w, int h, String label, String icon, String tip, boolean on, Runnable click) {
        boolean over(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Party> parties;
    private final int most;
    private final List<Line> last, lines = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private Flow flow = Flow.WOUNDS;
    private int from = -1;                                      // the party a line is dragged from

    private ChaosMistPathwayVortexScreen(ChaosMistPathwayVortexPacket packet) {
        super(Component.literal("Weave the Vortex"));
        parties = packet.parties();
        most = packet.lines();
        last = packet.last();
    }

    /** From ChaosMistPathwayVortexPacket. */
    public static void open(ChaosMistPathwayVortexPacket packet) {
        Minecraft.getInstance().gui.setScreen(new ChaosMistPathwayVortexScreen(packet));
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/truth/" + name + ".png");
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------- layout

    private int left() { return (width - WIDTH - SIDE - 6) / 2; }
    private int top() { return Math.max(20, (height - HEIGHT - FLOW - 26) / 2); }

    /** The parties stand on two rings when one is too full. The first (you) is at the bottom. */
    private Spot spot(int index) {
        int inner = parties.size() > 12 ? 7 : 0, outer = parties.size() - inner;
        boolean in = index >= outer;
        double angle = in ? Math.PI * 2 * (index - outer) / inner : Math.PI * 2 * index / Math.max(1, outer);
        double rx = in ? 58 : 108, ry = in ? 32 : parties.size() <= 8 ? 58 : 62;
        double names = parties.size() <= 12 ? 5 : 0;            // room for the name under the lowest
        return new Spot((int) Math.round(left() + WIDTH / 2.0 - Math.sin(angle) * rx), (int) Math.round(top() + HEIGHT / 2.0 - names + Math.cos(angle) * ry));
    }

    private int nodeAt(double x, double y) {
        for (int i = 0; i < parties.size(); i++) {
            Spot spot = spot(i);
            if (Math.abs(x - spot.x) <= NODE && Math.abs(y - spot.y) <= NODE) return i;
        }
        return -1;
    }

    /** Lines between the same two lie beside each other. */
    private double[] ends(int index) {
        Line line = lines.get(index);
        Spot a = spot(line.from()), b = spot(line.to());
        int beside = 0;
        for (int i = 0; i < index; i++) {
            Line other = lines.get(i);
            if (other.from() == line.from() && other.to() == line.to() || other.from() == line.to() && other.to() == line.from()) beside++;
        }
        double dx = b.x - a.x, dy = b.y - a.y, length = Math.max(1, Math.hypot(dx, dy));
        double shift = (beside + 1) / 2 * 5 * (beside % 2 == 0 ? 1 : -1);
        double sx = -dy / length * shift, sy = dx / length * shift, cut = Math.min(NODE + 2, length / 3);
        return new double[]{a.x + sx + dx / length * cut, a.y + sy + dy / length * cut, b.x + sx - dx / length * cut, b.y + sy - dy / length * cut};
    }

    private int lineAt(double x, double y) {
        for (int i = 0; i < lines.size(); i++) {
            double[] e = ends(i);
            double dx = e[2] - e[0], dy = e[3] - e[1];
            double t = Math.clamp(((x - e[0]) * dx + (y - e[1]) * dy) / Math.max(1, dx * dx + dy * dy), 0, 1);
            if (Math.hypot(x - e[0] - dx * t, y - e[1] - dy * t) < 4) return i;
        }
        return -1;
    }

    // ---------- lines and patterns

    private void add(int a, int b, Flow what) {
        Line line = new Line(a, b, what.ordinal());
        if (a != b && a >= 0 && b >= 0 && lines.size() < most && !lines.contains(line)) lines.add(line);
    }

    private void fill(Runnable pattern) {
        lines.clear();
        pattern.run();
    }

    /** Everyone who is not you or yours, the strongest first. */
    private List<Integer> others() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < parties.size(); i++) if (parties.get(i).side() == ChaosMistPathwayVortexPacket.OTHER) out.add(i);
        out.sort((a, b) -> Integer.compare(parties.get(b).maxHealth(), parties.get(a).maxHealth()));
        return out;
    }

    /** Your wounds go to them, and with a line to spare your afflictions too. */
    private void scapegoat() {
        List<Integer> others = others();
        if (others.isEmpty()) return;
        add(0, others.getFirst(), Flow.WOUNDS);
        add(0, others.getFirst(), Flow.AFFLICTIONS);
        for (int i = 1; i < others.size(); i++) add(0, others.get(i), Flow.WOUNDS);
    }

    /** Their health goes to you. */
    private void feast() {
        for (int one : others()) add(one, 0, Flow.HEALTH);
    }

    /** The strongest feeds everyone else. */
    private void leveller() {
        int strongest = 0;
        for (int i = 1; i < parties.size(); i++) if (parties.get(i).maxHealth() > parties.get(strongest).maxHealth()) strongest = i;
        for (int i = 0; i < parties.size(); i++) if (parties.get(i).side() != ChaosMistPathwayVortexPacket.OTHER) add(strongest, i, Flow.STRENGTH);
        for (int i = 0; i < parties.size(); i++) add(strongest, i, Flow.HEALTH);
    }

    private void weave() {
        if (lines.isEmpty()) return;
        PacketHandler.sendToServer(new ChaosMistPathwayVortexActionPacket(List.copyOf(lines)));
        onClose();
    }

    // ---------- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            int line = lineAt(x, y);
            if (line >= 0) lines.remove(line);
            return true;
        }
        for (Button button : buttons) {
            if (!button.over(x, y)) continue;
            if (button.on) button.click.run();
            return true;
        }
        from = nodeAt(x, y);
        return from >= 0 || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (from >= 0) {
            int to = nodeAt(event.x(), event.y());
            if (to >= 0) add(from, to, flow);
            from = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int number = event.key() - GLFW.GLFW_KEY_1;
        if (number >= 0 && number < Flow.values().length) {
            flow = Flow.values()[number];
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            weave();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
            if (!lines.isEmpty()) lines.removeLast();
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
        buttons.clear();
        g.fillGradient(0, 0, width, height, 0x88000000, 0xAA000000);
        g.fill(x - 4, y - 16, x + WIDTH + SIDE + 10, y + HEIGHT + FLOW + 10, PANEL);
        g.text(font, title.getString(), x, y - 11, TEXT);
        String count = lines.size() + " of " + most + " lines";
        g.text(font, count, x + WIDTH - font.width(count), y - 11, lines.size() >= most ? GOLD : DIM);
        g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0f, 0f, WIDTH, HEIGHT, WIDTH, HEIGHT);

        int line = from >= 0 ? -1 : lineAt(mx, my), node = nodeAt(mx, my);
        for (int i = 0; i < lines.size(); i++) {
            double[] e = ends(i);
            thread(g, e[0], e[1], e[2], e[3], Flow.values()[lines.get(i).flow()].color, i == line && node < 0 ? 2 : 1);
        }
        if (from >= 0) thread(g, spot(from).x, spot(from).y, mx, my, flow.color, 1);
        for (int i = 0; i < parties.size(); i++) node(g, i, i == node || i == from);

        flows(g, mx, my, x, y + HEIGHT + 5);
        side(g, x + WIDTH + 6, y);
        for (Button button : buttons) button(g, button, mx, my);

        if (node >= 0) {
            Party party = parties.get(node);
            tip(g, party.name() + "\n" + Math.round(party.health() * 100) + "% of " + party.maxHealth() + " health\n"
                    + switch (party.side()) {
                        case ChaosMistPathwayVortexPacket.YOU -> "You";
                        case ChaosMistPathwayVortexPacket.PARTNER -> "You have a deal with it";
                        case ChaosMistPathwayVortexPacket.FRIEND -> "Yours";
                        default -> "Drag a line from it, or to it";
                    }, mx, my);
        } else if (line >= 0) {
            Line one = lines.get(line);
            Flow what = Flow.values()[one.flow()];
            tip(g, parties.get(one.from()).name() + " to " + parties.get(one.to()).name() + "\n" + what.title + ": " + what.words + "\nRight-click takes it away", mx, my);
        }
    }

    private void tip(GuiGraphicsExtractor g, String text, int mx, int my) {
        g.setTooltipForNextFrame(font, font.split(Component.literal(text), 200), mx, my);
    }

    /** Dots along the way, and brighter ones that run the way it flows. */
    private void thread(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int color, int thick) {
        double length = Math.hypot(x1 - x0, y1 - y0);
        double run = (System.currentTimeMillis() % 900) / 900.0 * 12;
        for (double at = 0; at < length; at++) {
            int px = (int) Math.round(x0 + (x1 - x0) * at / length), py = (int) Math.round(y0 + (y1 - y0) * at / length);
            boolean spark = (at - run + 1200) % 12 < 2.5;
            g.fill(px, py, px + thick, py + thick, spark ? 0xFFFFFFFF : color);
        }
        double angle = Math.atan2(y1 - y0, x1 - x0);            // the arrow head
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 6; i++) {
            int px = (int) Math.round(x1 - Math.cos(angle + side * 0.5) * i), py = (int) Math.round(y1 - Math.sin(angle + side * 0.5) * i);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    private void node(GuiGraphicsExtractor g, int index, boolean lit) {
        Party party = parties.get(index);
        Spot spot = spot(index);
        int color = SIDES[Math.clamp(party.side(), 0, SIDES.length - 1)];
        g.fill(spot.x - NODE, spot.y - NODE, spot.x + NODE, spot.y + NODE, lit ? 0xFFFFFFFF : color);
        g.fill(spot.x - NODE + 1, spot.y - NODE + 1, spot.x + NODE - 1, spot.y + NODE - 1, NODE_BG);
        g.fakeItem(face(party), spot.x - 8, spot.y - 9);
        int bar = Math.round((NODE * 2 - 4) * Math.clamp(party.health(), 0f, 1f));
        g.fill(spot.x - NODE + 2, spot.y + NODE - 3, spot.x - NODE + 2 + bar, spot.y + NODE - 2, 0xFFC03030);
        String name = font.plainSubstrByWidth(party.name(), 52);
        if (parties.size() <= 12) g.text(font, name, spot.x - font.width(name) / 2, spot.y + NODE + 1, party.side() == ChaosMistPathwayVortexPacket.YOU ? TEXT : DIM);
    }

    /** Its spawn egg, a head for a player, a name tag for what has neither. */
    private static ItemStack face(Party party) {
        if (party.type().equals("minecraft:player")) return new ItemStack(Items.PLAYER_HEAD);
        Identifier egg = Identifier.tryParse(party.type() + "_spawn_egg");
        return egg == null ? new ItemStack(Items.NAME_TAG)
                : BuiltInRegistries.ITEM.getOptional(egg).map(ItemStack::new).orElseGet(() -> new ItemStack(Items.NAME_TAG));
    }

    private void flows(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        for (Flow one : Flow.values()) {
            int fx = x + one.ordinal() * (FLOW + 3);
            if (one == flow) g.fill(fx - 1, y - 1, fx + FLOW + 1, y + FLOW + 1, one.color);
            buttons.add(new Button(fx, y, FLOW, FLOW, "", one.icon(), one.title + "\n" + one.words, true, () -> flow = one));
        }
        g.text(font, flow.title, x + Flow.values().length * (FLOW + 3) + 4, y + 2, flow.color);
        g.text(font, "Drag: giver to taker", x + Flow.values().length * (FLOW + 3) + 4, y + 12, DIM);
    }

    private void side(GuiGraphicsExtractor g, int x, int y) {
        boolean others = !others().isEmpty();
        int w = SIDE - 4;
        g.text(font, "Patterns", x, y, DIM);
        buttons.add(new Button(x, y + 12, w, 20, "Scapegoat", "pattern_scapegoat", "Your wounds go to them", others, () -> fill(this::scapegoat)));
        buttons.add(new Button(x, y + 34, w, 20, "Feast", "pattern_feast", "Their health goes to you", others, () -> fill(this::feast)));
        buttons.add(new Button(x, y + 56, w, 20, "Leveller", "pattern_leveller", "The strongest feeds everyone else", parties.size() > 1, () -> fill(this::leveller)));
        buttons.add(new Button(x, y + 78, w, 20, "Last", "pattern_last", "What you wove last, as far as they are still here", !last.isEmpty(),
                () -> fill(() -> last.forEach(one -> add(one.from(), one.to(), Flow.values()[Math.clamp(one.flow(), 0, Flow.values().length - 1)])))));
        buttons.add(new Button(x, y + 104, w, 20, "Clear", "pattern_draw", "Start over", !lines.isEmpty(), lines::clear));
        long tied = lines.stream().flatMapToInt(line -> java.util.stream.IntStream.of(line.from(), line.to())).distinct().count();
        String mist = tied >= ChaosMistPathwayVortex.MIST_PARTIES ? "\n" + tied + " tied: one killing blow leaves you at 1 heart"
                : "\n" + tied + " tied. From " + ChaosMistPathwayVortex.MIST_PARTIES + " on, one killing blow leaves you at 1 heart";
        buttons.add(new Button(x, y + HEIGHT - 24, w, 24, "Weave", "", ChaosMistPathwayVortex.COST + " spirituality, " + ChaosMistPathwayVortex.TICKS / 20 + " seconds (Enter)" + mist, !lines.isEmpty(), this::weave));
    }

    private void button(GuiGraphicsExtractor g, Button button, int mx, int my) {
        boolean over = button.over(mx, my);
        g.fill(button.x, button.y, button.x + button.w, button.y + button.h, over && button.on ? BUTTON_HOVER : BUTTON);
        int tx = button.x + 5;
        if (!button.icon.isEmpty()) {
            g.blit(RenderPipelines.GUI_TEXTURED, texture(button.icon), button.x + 2, button.y + (button.h - 18) / 2, 0f, 0f, 18, 18, 18, 18, 18, 18, button.on ? 0xFFFFFFFF : 0xFF606060);
            tx += 18;
        }
        if (!button.label.isEmpty()) g.text(font, button.label, tx, button.y + (button.h - 8) / 2, button.on ? button.label.equals("Weave") ? GOLD : TEXT : LOCKED);
        if (over) tip(g, button.tip, mx, my);
    }
}
