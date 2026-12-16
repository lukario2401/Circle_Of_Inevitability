package net.lukario.circleofinevitability.client.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.door.DoorStillnessPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Door's stillness timer on the bearer's screen (item/artifacts/door/DoorStillness sends it with
 * DoorStillnessPacket). It has its own HUD layer, and it stays on screen with F1 too: it warns of a fall.
 *
 *   COUNTDOWN  above the crosshair, a little door in a starlit frame. Behind it is the void with a few stars; the door
 *              opens a little more every moment, so how far it stands open is the time left. Under it the seconds,
 *              big, and "KEEP MOVING". The edges of the screen darken towards the end; the last three seconds are red
 *              and the frame shakes.
 *   SHUT       they moved in time: the door swings shut and the picture fades.
 *   LOST       below the world: "Lost between Doors", the time left, an arrow that points at the exit Door from where
 *              they look, and how far it is; the screen's edges stay dark.
 *
 * It counts down by itself between the packets (the server sends one every second anyway).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DoorStillnessHud {

    private static final Identifier LAYER = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_stillness");

    private static final int STARLIGHT = 0x9DB4FF, STAR_WHITE = 0xE8EEFF, WARNING = 0xE05A6A, GOLD = 0xFFD98A,
            VOID = 0x0E0C2A, LEAF = 0x2A2A6E, LEAF_DARK = 0x1A1A48, TEXT_DIM = 0xB8C0E0;
    /** The door on screen: inner size in GUI pixels, frame width. */
    private static final int DOOR_W = 22, DOOR_H = 34, FRAME = 2;
    /** How long the SHUT picture lasts, ticks. */
    private static final int SHUT_TICKS = 14;

    private static byte phase = DoorStillnessPacket.HIDE;
    private static int ticks, total, shutTicks;
    private static double exitX, exitY, exitZ;

    private DoorStillnessHud() {}

    /** From DoorStillnessPacket. */
    public static void set(byte newPhase, int newTicks, int newTotal, double x, double y, double z) {
        if (newPhase == DoorStillnessPacket.SHUT) {
            if (phase == DoorStillnessPacket.COUNTDOWN) {
                phase = DoorStillnessPacket.SHUT;
                shutTicks = SHUT_TICKS;
            } else {
                phase = DoorStillnessPacket.HIDE;
            }
            return;
        }
        phase = newPhase;
        ticks = Math.max(0, newTicks);
        total = Math.max(1, newTotal);
        exitX = x;
        exitY = y;
        exitZ = z;
    }

    @SubscribeEvent
    public static void onDoorStillnessHudClientTick(TickEvent.ClientTickEvent.Post event) {
        if (phase == DoorStillnessPacket.HIDE) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {                         // left the world
            phase = DoorStillnessPacket.HIDE;
            return;
        }
        if (mc.isPaused()) return;
        if (phase == DoorStillnessPacket.SHUT) {
            if (--shutTicks <= 0) phase = DoorStillnessPacket.HIDE;
        } else if (ticks > 0) {
            ticks--;
        }
    }

    @SubscribeEvent
    public static void onDoorStillnessHudAddLayers(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().addWithCondition(LAYER, (graphics, deltaTracker) -> render(graphics),
                () -> phase != DoorStillnessPacket.HIDE);
    }

    // =====================================================================================
    // Drawing
    // =====================================================================================

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try {
            switch (phase) {
                case DoorStillnessPacket.COUNTDOWN -> countdown(g, mc);
                case DoorStillnessPacket.SHUT -> shut(g, mc);
                case DoorStillnessPacket.LOST -> lost(g, mc, mc.player);
                default -> { }
            }
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("Door stillness HUD failed to draw", e);
            phase = DoorStillnessPacket.HIDE;
        }
    }

    private static void countdown(GuiGraphicsExtractor g, Minecraft mc) {
        float left = Math.clamp((float) ticks / total, 0f, 1f);            // 1 = just started, 0 = the drop
        int seconds = (ticks + 19) / 20;
        boolean last = seconds <= 3;
        long now = System.currentTimeMillis();
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / (last ? 70.0 : 160.0)));

        vignette(g, (int) ((1f - left) * 150) + (last ? (int) (pulse * 40) : 0), last ? 0x3A0A14 : VOID);

        int shake = last ? (int) Math.round(Math.sin(now / 23.0) * 1.5) : 0;
        int cx = g.guiWidth() / 2 + shake;
        int top = g.guiHeight() / 2 - 30 - DOOR_H - 22;
        int frameColor = last ? mix(WARNING, 0xFFFFFF, pulse * 0.35f) : mix(STARLIGHT, STAR_WHITE, pulse * 0.3f);
        door(g, cx, top, 1f - left, frameColor, 255, now);

        // the seconds, big, under the door
        Font font = mc.font;
        String number = String.valueOf(seconds);
        g.pose().pushMatrix();
        try {
            g.pose().translate(cx, top + DOOR_H + FRAME * 2 + 4);
            g.pose().scale(2f, 2f);
            g.centeredText(font, number, 0, 0, argb(255, last ? WARNING : STAR_WHITE));
        } finally {
            g.pose().popMatrix();
        }
        int alpha = 150 + (int) (pulse * 105);
        g.centeredText(font, "KEEP MOVING", cx, top + DOOR_H + FRAME * 2 + 24, argb(alpha, last ? WARNING : TEXT_DIM));
    }

    private static void shut(GuiGraphicsExtractor g, Minecraft mc) {
        float t = (float) shutTicks / SHUT_TICKS;                           // 1 -> 0
        int alpha = (int) (255 * t);
        if (alpha < 8) return;
        int cx = g.guiWidth() / 2;
        int top = g.guiHeight() / 2 - 30 - DOOR_H - 22;
        float open = Math.max(0f, (t - 0.6f) / 0.4f) * 0.4f;                 // swings the rest of the way shut quickly
        door(g, cx, top, open, STARLIGHT, alpha, System.currentTimeMillis());
        g.centeredText(mc.font, "The Door holds", cx, top + DOOR_H + FRAME * 2 + 6, argb(alpha, TEXT_DIM));
    }

    private static void lost(GuiGraphicsExtractor g, Minecraft mc, Player player) {
        long now = System.currentTimeMillis();
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 200.0));
        int seconds = (ticks + 19) / 20;
        boolean closing = seconds <= 10;
        vignette(g, 120 + (int) (pulse * 30) + (closing ? 50 : 0), closing ? 0x3A0A14 : VOID);

        Font font = mc.font;
        int cx = g.guiWidth() / 2;
        int top = 18;
        g.centeredText(font, "Lost between Doors", cx, top, argb(255, GOLD));
        String time = seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        g.centeredText(font, time, cx, top + 11, argb(255, closing ? mix(WARNING, 0xFFFFFF, pulse * 0.4f) : STAR_WHITE));

        // how much time is left, as a thin bar
        int barW = 80;
        float share = Math.clamp((float) ticks / total, 0f, 1f);
        g.fill(cx - barW / 2 - 1, top + 22, cx + barW / 2 + 1, top + 25, argb(160, 0x000000));
        g.fill(cx - barW / 2, top + 23, cx - barW / 2 + Math.round(barW * share), top + 24, argb(255, closing ? WARNING : GOLD));

        // the arrow to the exit Door, from where they look
        double dx = exitX - player.getX(), dz = exitZ - player.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double relative = Math.toRadians(wrap(targetYaw - player.getYRot()));
        int ay = top + 48;
        arrow(g, cx, ay, relative, 12, argb(200 + (int) (pulse * 55), GOLD));
        String far = distance < 2.5 ? "Step through" : Math.round(distance) + " blocks";
        g.centeredText(font, far, cx, ay + 18, argb(255, distance < 2.5 ? GOLD : TEXT_DIM));
        if (Math.abs(player.getY() - exitY) > 2.5) {
            g.centeredText(font, player.getY() > exitY ? "lower" : "higher", cx, ay + 29, argb(200, TEXT_DIM));
        }
    }

    /**
     * The little door: a frame, the void behind it with a few twinkling stars, and the leaf on its hinge (left), as
     * wide as it is shut. open 0 = shut, 1 = wide open (the leaf is a thin edge).
     */
    private static void door(GuiGraphicsExtractor g, int cx, int top, float open, int frameColor, int alpha, long now) {
        int left = cx - DOOR_W / 2;
        int right = left + DOOR_W;
        int bottom = top + DOOR_H;
        // the frame (an arch would be nicer; a lintel a little wider than the posts reads as a door)
        g.fill(left - FRAME - 1, top - FRAME - 1, right + FRAME + 1, top, argb(alpha, frameColor));
        g.fill(left - FRAME, top, left, bottom + FRAME, argb(alpha, frameColor));
        g.fill(right, top, right + FRAME, bottom + FRAME, argb(alpha, frameColor));
        g.fill(left - FRAME - 2, bottom + FRAME, right + FRAME + 2, bottom + FRAME + 1, argb(alpha, frameColor));
        // behind it: the void
        g.fill(left, top, right, bottom, argb(alpha, VOID));
        for (int i = 0; i < 9; i++) {
            int sx = left + 2 + (int) ((i * 7919L + 13) % (DOOR_W - 4));
            int sy = top + 2 + (int) ((i * 104729L + 7) % (DOOR_H - 4));
            float twinkle = (float) (0.5 + 0.5 * Math.sin(now / 300.0 + i * 1.7));
            g.fill(sx, sy, sx + 1, sy + 1, argb((int) (alpha * twinkle), STAR_WHITE));
        }
        // the leaf, seen from the front as it swings away: narrower the more it is open
        int leafW = Math.max(2, Math.round(DOOR_W * (1f - Math.clamp(open, 0f, 1f) * 0.92f)));
        g.fill(left, top, left + leafW, bottom, argb(alpha, LEAF));
        if (leafW > 8) {                                                     // two panels
            g.fill(left + 3, top + 3, left + leafW - 3, top + DOOR_H / 2 - 2, argb(alpha, LEAF_DARK));
            g.fill(left + 3, top + DOOR_H / 2 + 1, left + leafW - 3, bottom - 3, argb(alpha, LEAF_DARK));
        }
        if (leafW > 5) {                                                     // the handle, on the side that swings
            g.fill(left + leafW - 4, top + DOOR_H / 2 - 1, left + leafW - 2, top + DOOR_H / 2 + 1, argb(alpha, GOLD));
        }
        g.fill(left + leafW - 1, top, left + leafW, bottom, argb(alpha / 2, STARLIGHT));   // its lit edge
    }

    /** An arrow made of dots, centred at (cx, cy), pointing 'angle' radians clockwise from up. */
    private static void arrow(GuiGraphicsExtractor g, int cx, int cy, double angle, int length, int color) {
        double ux = Math.sin(angle), uy = -Math.cos(angle);                 // the way it points (screen: y down)
        double px = -uy, py = ux;                                            // across it
        double tipX = cx + ux * length, tipY = cy + uy * length;
        for (double d = -length; d <= length; d += 1) dot(g, cx + ux * d, cy + uy * d, color);
        for (double d = 0; d <= length * 0.6; d += 1) {
            dot(g, tipX - ux * d + px * d * 0.8, tipY - uy * d + py * d * 0.8, color);
            dot(g, tipX - ux * d - px * d * 0.8, tipY - uy * d - py * d * 0.8, color);
        }
    }

    private static void dot(GuiGraphicsExtractor g, double x, double y, int color) {
        int ix = (int) Math.round(x), iy = (int) Math.round(y);
        g.fill(ix - 1, iy - 1, ix + 1, iy + 1, color);
    }

    /** The screen's edges darkened towards the middle; 'strength' 0..255 at the very edge. */
    private static void vignette(GuiGraphicsExtractor g, int strength, int rgb) {
        strength = Math.clamp(strength, 0, 255);
        if (strength <= 0) return;
        int w = g.guiWidth(), h = g.guiHeight();
        int steps = 12;
        int depthX = w / 6, depthY = h / 6;
        for (int i = 0; i < steps; i++) {
            int a = strength * (steps - i) / steps / 3;                      // stacked strips add up towards the edge
            if (a <= 0) continue;
            int sx = depthX * (i + 1) / steps, sy = depthY * (i + 1) / steps;
            int c = argb(a, rgb);
            g.fill(0, 0, w, sy, c);
            g.fill(0, h - sy, w, h, c);
            g.fill(0, sy, sx, h - sy, c);
            g.fill(w - sx, sy, w, h - sy, c);
        }
    }

    private static double wrap(double degrees) {
        degrees %= 360;
        if (degrees > 180) degrees -= 360;
        if (degrees < -180) degrees += 360;
        return degrees;
    }

    private static int argb(int alpha, int rgb) {
        return (Math.clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        t = Math.clamp(t, 0f, 1f);
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (gg << 8) | bl;
    }

    // ---------- for the game tests (and debugging): what the screen would show

    public static byte phase() { return phase; }

    public static int ticksLeft() { return ticks; }
}
