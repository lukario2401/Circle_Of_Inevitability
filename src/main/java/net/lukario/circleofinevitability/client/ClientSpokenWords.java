package net.lukario.circleofinevitability.client;

import com.mojang.math.Transformation;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CSpokenWordsPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The words of combat/SpokenWords on this client: letter by letter over a mouth, pushed up by the next line, drifting and fading at
 * the end. Each line is a text display that only this client has (never in the world of the server). What the player says
 * themselves is written small at the lower edge of the screen while they look out of their own eyes.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientSpokenWords {

    /** Lines over one mouth, and in all. */
    private static final int LINES = 3, MOST = 96;
    /** Wider than this (in pixels of the font) and the words go on in a new row. */
    private static final int WIDTH = 180;
    /** Ticks a line takes to go, and the share of its time it is still being written in, at the most. */
    private static final int FADE = 10;
    private static final float WRITING = 0.4f;
    /** Letters a tick when there is time, above the head by so many blocks, and how far it drifts up while it is there. */
    private static final float LETTERS = 1.6f;
    private static final double GAP = 0.45, NAME_TAG = 0.3, DRIFT = 0.25;
    /** Blocks one row of letters is high. */
    private static final double ROW = 0.25;
    /** Below this the font draws a text in full instead of nearly unseen. */
    private static final int LEAST_ALPHA = 5;

    /** On the screen: how small, how far from the lower edge (over the hotbar's messages, also with three rows of hearts), and how many rows fit under the crosshair. */
    private static final float OWN_SIZE = 0.8f;
    private static final int OWN_ABOVE = 104, OWN_ROW = 10, OWN_ROWS = 2;
    private static final Identifier LAYER = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "own_words");

    /** By entity id; NOBODY's lines each hang at their own place. The newest line is the last. */
    private static final Map<Integer, List<Line>> SAID = new HashMap<>();
    private static int nextId = -1_700_000;
    /** The world all of it was said in. */
    private static ClientLevel world;

    private ClientSpokenWords() {}

    /** From CSpokenWordsPacket. */
    public static void say(int entityId, Vec3 at, String words, int rgb, int ticks, float size) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        if (minecraft.level != world) forget();
        world = minecraft.level;
        List<Line> lines = SAID.computeIfAbsent(entityId, id -> new ArrayList<>());
        int most = entityId == CSpokenWordsPacket.NOBODY ? MOST : LINES;
        while (lines.size() >= most) lines.removeFirst().hide();
        lines.add(new Line(minecraft.font, at, words, rgb, ticks, size));
    }

    /** Another world, or none: nothing of it is heard any more. */
    private static void forget() {
        SAID.values().forEach(lines -> lines.forEach(Line::hide));
        SAID.clear();
        world = null;
    }

    // =========================
    // One line
    // =========================

    private static final class Line {
        final List<String> rows = new ArrayList<>();
        final int rgb, ticks, letters;
        final float size;
        /** Where the mouth was last, and how high over it this line hangs now. */
        Vec3 mouth;
        double height;
        int age;
        Words display;

        Line(Font font, Vec3 at, String words, int rgb, int ticks, float size) {
            font.getSplitter().splitLines(words, WIDTH, Style.EMPTY).forEach(row -> rows.add(row.getString()));
            this.rgb = rgb & 0xFFFFFF;
            this.ticks = ticks;
            this.size = size;
            mouth = at;
            letters = rows.stream().mapToInt(String::length).sum();
        }

        double tall() { return rows.size() * ROW * size + 0.05; }

        /** What has been said so far of each row, filled up with spaces so that the letters stay where they are. */
        List<String> written(Font font) {
            float speed = Math.max(LETTERS, letters / Math.max(1f, ticks * WRITING));
            int left = Math.max(1, Math.round((age + 1) * speed));
            List<String> result = new ArrayList<>();
            for (String row : rows) {
                if (left >= row.length()) {
                    result.add(row);
                } else {
                    String now = row.substring(0, Math.max(0, left));
                    int missing = font.width(row) - font.width(now);
                    result.add(now + " ".repeat(Math.max(0, missing / Math.max(1, font.width(" ")))));
                }
                left -= row.length();
            }
            return result;
        }

        int alpha() { return Math.clamp(Math.round(255f * (ticks - age) / Math.min(FADE, ticks)), LEAST_ALPHA, 255); }

        void hide() {
            if (display != null) display.discard();
            display = null;
        }

        void show(ClientLevel level, Font font) {
            Vec3 at = mouth.add(0, height + DRIFT * age / ticks, 0);
            if (display == null || display.level() != level || display.isRemoved()) {
                display = new Words(level);
                display.setId(nextId--);
                display.setPos(at);
                display.setOldPosAndRot();
                level.addEntity(display);
            }
            display.setPos(at);
            display.write(written(font), rgb, alpha(), size, font);
        }
    }

    /**
     * A text display that is told what to draw instead of reading it from synced data (which only a server can write a text into).
     */
    private static final class Words extends Display.TextDisplay {
        private static final int BRIGHT = 15 << 20 | 15 << 4;
        private static final byte SHADOW = FLAG_SHADOW;

        private RenderState look;
        private TextRenderState text;
        private CachedInfo rows;

        Words(ClientLevel level) {
            super(EntityTypes.TEXT_DISPLAY, level);
        }

        void write(List<String> written, int rgb, int alpha, float size, Font font) {
            Transformation scale = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size), new Quaternionf());
            look = new RenderState(partial -> scale, BillboardConstraints.CENTER, BRIGHT, partial -> 0f, partial -> 0f, -1);
            text = new TextRenderState(Component.empty(), WIDTH, IntInterpolator.constant(alpha), IntInterpolator.constant(0), SHADOW);
            List<CachedLine> lines = new ArrayList<>();
            int width = 0;
            for (String row : written) {
                int wide = font.width(row);
                width = Math.max(width, wide);
                lines.add(new CachedLine(Component.literal(row).withColor(rgb).getVisualOrderText(), wide));
            }
            rows = new CachedInfo(lines, width);
        }

        @Override public RenderState renderState() { return look; }
        @Override public TextRenderState textRenderState() { return text; }
        @Override public CachedInfo cacheDisplay(LineSplitter splitter) { return rows; }
    }

    // =========================
    // Every tick
    // =========================

    @SubscribeEvent
    public static void onSpokenWordsClientTick(TickEvent.ClientTickEvent.Post event) {
        if (SAID.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || level != world || minecraft.player == null) {
            forget();
            return;
        }
        if (minecraft.isPaused()) return;
        for (Iterator<Map.Entry<Integer, List<Line>>> all = SAID.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<Integer, List<Line>> entry = all.next();
            List<Line> lines = entry.getValue();
            lines.removeIf(line -> {
                if (++line.age < line.ticks) return false;
                line.hide();
                return true;
            });
            if (lines.isEmpty()) all.remove();
            else if (entry.getKey() == CSpokenWordsPacket.NOBODY) lines.forEach(line -> line.show(level, minecraft.font));
            else over(level, minecraft, level.getEntity(entry.getKey()), lines);
        }
    }

    /** The lines over one mouth, the newest lowest. An entity that is gone leaves them where they are. */
    private static void over(ClientLevel level, Minecraft minecraft, Entity speaker, List<Line> lines) {
        boolean fromInside = speaker != null && isOwn(minecraft, speaker);
        double height = GAP + (speaker != null && speaker.hasCustomName() || speaker instanceof net.minecraft.world.entity.player.Player ? NAME_TAG : 0);
        for (int i = lines.size() - 1; i >= 0; i--) {
            Line line = lines.get(i);
            if (speaker != null && speaker.isAlive()) line.mouth = speaker.position().add(0, speaker.getBbHeight(), 0);
            line.height = line.height == 0 ? height : line.height + (height - line.height) * 0.4;      // slides up, does not jump
            height += line.tall();
            if (fromInside) line.hide();
            else line.show(level, minecraft.font);
        }
    }

    /** The player sees out of these eyes: the words over them would be out of sight. */
    private static boolean isOwn(Minecraft minecraft, Entity speaker) {
        return speaker == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    // =========================
    // Their own words, on the screen
    // =========================

    @SubscribeEvent
    public static void onSpokenWordsAddLayers(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().addWithCondition(LAYER, (graphics, deltaTracker) -> renderOwn(graphics),
                () -> !SAID.isEmpty() && !Minecraft.getInstance().gui.hud.isHidden());
    }

    private static void renderOwn(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity eyes = minecraft.getCameraEntity();
        List<Line> lines = eyes == null || !isOwn(minecraft, eyes) ? null : SAID.get(eyes.getId());
        if (lines == null) return;
        int y = 0, shown = 0;
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2f, graphics.guiHeight() - OWN_ABOVE);
        graphics.pose().scale(OWN_SIZE);
        for (int i = lines.size() - 1; i >= 0; i--) {
            Line line = lines.get(i);
            List<String> rows = line.written(minecraft.font);
            if (shown > 0 && shown + rows.size() > OWN_ROWS) break;
            shown += rows.size();
            for (int row = rows.size() - 1; row >= 0; row--) {
                String now = rows.get(row);
                graphics.text(minecraft.font, now, -minecraft.font.width(now) / 2, y, line.alpha() << 24 | line.rgb, true);
                y -= OWN_ROW;
            }
        }
        graphics.pose().popMatrix();
    }
}
