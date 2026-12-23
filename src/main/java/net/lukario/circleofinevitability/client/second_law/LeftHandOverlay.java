package net.lukario.circleofinevitability.client.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a player sees while the Left Hand of Decay holds them (network/CLeftHandPacket): the hand and nothing else. It comes at
 * them out of the dark until it is larger than the screen, swells with its heartbeat, and its veins light up with every beat.
 * It lies over the world but under the hearts and the hotbar, and stays with F1 too. The server says "still held" again and
 * again; when it stops saying so, the hand fades within a second. The pictures: tools/model_gen/second_law/hand_overlay.py.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LeftHandOverlay {

    private static final Identifier LAYER = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "left_hand");
    private static final Identifier HAND = picture("left_hand"), VEINS = picture("left_hand_veins");
    /** The pictures' own shape, width to height. They cover the screen, whatever shape it has. */
    private static final float SHAPE = 768f / 432f;
    /** Ticks: until nothing but the hand is seen, until it has come all the way, and until it has faded. */
    private static final int DARKENS = 3, ARRIVES = 9, FADES = 8;
    /** How large it is when it comes out of the dark and when it is there (1 = just as large as the screen), and what a beat adds. */
    private static final float FROM = 0.7f, THERE = 1.05f, BEAT = 0.045f;
    private static final int BEAT_TICKS = 22, DARK = 0x04050B;

    private static int ticksLeft, age;

    private LeftHandOverlay() {}

    private static Identifier picture(String name) {
        return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "textures/gui/second_law/" + name + ".png");
    }

    /** From CLeftHandPacket: held for so many ticks more. */
    public static void hold(int ticks) {
        if (ticksLeft <= 0) age = 0;
        ticksLeft = ticks <= 0 ? Math.min(ticksLeft, FADES) : Math.max(ticksLeft, ticks + FADES);
    }

    @SubscribeEvent
    public static void onLeftHandTick(TickEvent.ClientTickEvent.Post event) {
        if (ticksLeft <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) {                           // left the world, or it is over
            ticksLeft = 0;
            return;
        }
        if (mc.isPaused()) return;
        ticksLeft--;
        age++;
    }

    @SubscribeEvent
    public static void onLeftHandAddLayers(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().addBelow(LAYER, ForgeLayeredDraw.PRE_SLEEP_STACK, (graphics, deltaTracker) -> render(graphics));
    }

    private static void render(GuiGraphicsExtractor g) {
        if (ticksLeft <= 0) return;
        float part = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), time = age + part;
        float shown = Math.min(Mth.clamp(time / DARKENS, 0f, 1f), Mth.clamp((ticksLeft - part) / FADES, 0f, 1f));
        if (shown <= 0f) return;
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), ARGB.color(shown, DARK));
        float come = 1f - (float) Math.pow(1f - Mth.clamp(time / ARRIVES, 0f, 1f), 3), beat = beat(time);
        float size = Mth.lerp(come, FROM, THERE) + BEAT * beat;
        picture(g, HAND, size, time, ARGB.white(shown));
        picture(g, VEINS, size, time, ARGB.white(shown * come * (0.12f + 0.75f * beat)));
    }

    /** Lub, dub: 0 at rest, 1 at the height of the first beat. */
    private static float beat(float time) {
        float t = time % BEAT_TICKS;
        return hill(t, 3f, 2f) + 0.65f * hill(t, 8f, 2.6f);
    }

    private static float hill(float t, float at, float wide) {
        float d = (t - at) / wide;
        return (float) Math.exp(-d * d);
    }

    /** One picture over the whole screen, 'size' times as large as it must be to cover it, swaying a little. */
    private static void picture(GuiGraphicsExtractor g, Identifier texture, float size, float time, int color) {
        int w = g.guiWidth(), h = g.guiHeight(), wide = Math.max(w, Math.round(h * SHAPE)), high = Math.max(h, Math.round(w / SHAPE));
        g.pose().pushMatrix();
        try {
            g.pose().translate(w / 2f, h / 2f);
            g.pose().rotate((float) Math.sin(time * 0.05f) * 0.014f);
            g.pose().scale(size, size);
            g.pose().translate(-wide / 2f, -high / 2f);
            g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0f, 0f, wide, high, wide, high, wide, high, color);
        } finally {
            g.pose().popMatrix();
        }
    }
}
