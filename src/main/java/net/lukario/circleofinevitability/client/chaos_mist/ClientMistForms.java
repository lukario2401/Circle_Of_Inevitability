package net.lukario.circleofinevitability.client.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ChaosMistFxPacket;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.MistForm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;


/**
 * The Chaos Mist on this client (ChaosMistFxPacket):
 *
 *   - White mist form: a holder who has turned to mist is not drawn at all (body, armour, what they hold, the
 *     sphere), on every client that sees them; ChaosMistFx sends the white cloud that takes their place. In your own
 *     first-person view your hands are gone too, a pale wash breathes over the world and mist curls round your feet.
 *   - Uncertainty: when a hit on you never happened, your view shivers for half a second, pale bands sliding across
 *     it as if it could not decide.
 *   - A blink inside the Vortex: a white flash that fades.
 *
 * Who is mist comes from MistForm's own sync (MistFormPacket: MistForm.isMist works on the client and runs out by
 * itself if the reminders stop, so a lost packet never leaves anyone invisible); the shiver and the flash come from
 * ChaosMistFxPacket.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientMistForms {

    private static final Identifier LAYER = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "chaos_mist_view");

    /** How long the uncertain shiver and the blink flash last (ticks). */
    public static final int SHIVER_TICKS = 10, FLASH_TICKS = 8;
    /** The pale wash over your own view while you are mist: its strength, and how fast it fades in and out (a tick). */
    public static final float WASH = .2f, WASH_STEP = .12f;
    /** Mist round your own feet while you are mist: particles a tick. */
    public static final float OWN_MIST_PER_TICK = 1.2f;

    private static final int WASH_RGB = 0xEEF1F8, EDGE_RGB = 0xC8CEDC, SHIVER_RGB = 0xFFFFFF;

    private static long shiverAt = Long.MIN_VALUE / 2, flashAt = Long.MIN_VALUE / 2;
    private static float wash, washBefore;

    private ClientMistForms() {}

    /** From ChaosMistFxPacket. */
    public static void handle(int entityId, ChaosMistFxPacket.Kind kind, int ticks) {
        long now = now();
        switch (kind) {
            case UNCERTAIN -> shiverAt = now;
            case BLINK -> flashAt = now;
        }
    }

    /** True while the creature with this id is white mist (as this client was told by MistForm). */
    public static boolean isMist(int entityId) {
        if (MistForm.clientMist().isEmpty()) return false;
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && MistForm.isMist(minecraft.level.getEntity(entityId));
    }

    private static long now() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0 : minecraft.level.getGameTime();
    }

    // ---- hiding the body (26.2: returning true cancels; the state carries the entity's id for players)

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onChaosMistHideBody(RenderLivingEvent.Pre<?, ?, ?> event) {
        return event.getState() instanceof AvatarRenderState state && isMist(state.id);
    }

    // before HandGear (HIGH), which would otherwise draw the sphere in a hand that is not there
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onChaosMistHideHands(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && isMist(player.getId());
    }

    // ---- your own view

    @SubscribeEvent
    public static void onChaosMistViewTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            reset();
            return;
        }
        if (minecraft.isPaused()) return;
        boolean mist = isMist(player.getId());
        washBefore = wash;
        wash = Mth.clamp(wash + (mist ? WASH_STEP : -WASH_STEP), 0, 1);
        if (!mist || !minecraft.options.getCameraType().isFirstPerson()) return;
        RandomSource random = player.getRandom();
        float wanted = OWN_MIST_PER_TICK;
        int count = (int) wanted + (random.nextFloat() < wanted - (int) wanted ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2, r = .5 + random.nextDouble() * .7;
            minecraft.level.addParticle(ChaosMistFx.WHITE_MIST, player.getX() + Math.cos(angle) * r,
                    player.getY() + .05 + random.nextDouble() * .4, player.getZ() + Math.sin(angle) * r,
                    -Math.sin(angle) * .03, .004, Math.cos(angle) * .03);
        }
    }

    @SubscribeEvent
    public static void onChaosMistViewLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    private static void reset() {
        MistForm.clientClear();
        wash = washBefore = 0;
        shiverAt = flashAt = Long.MIN_VALUE / 2;
    }

    @SubscribeEvent
    public static void onChaosMistViewLayers(AddGuiOverlayLayersEvent event) {
        // beneath the HUD, like the corruption tint: it colours the world, and stays with F1
        event.getLayeredDraw().addBelow(LAYER, ForgeLayeredDraw.PRE_SLEEP_STACK,
                (graphics, deltaTracker) -> render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
    }

    static void render(GuiGraphicsExtractor g, float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        float time = minecraft.level.getGameTime() + partial;

        // white mist: a pale breathing wash and soft pale edges
        float f = Mth.lerp(partial, washBefore, wash);
        if (f > 0) {
            float breath = .85f + .15f * Mth.sin(time * .15f);
            g.fill(0, 0, w, h, ARGB.color(WASH * f * breath, WASH_RGB));
            int band = Math.max(1, h / 3);
            g.fillGradient(0, 0, w, band, ARGB.color(.5f * f, EDGE_RGB), ARGB.color(0f, EDGE_RGB));
            g.fillGradient(0, h - band, w, h, ARGB.color(0f, EDGE_RGB), ARGB.color(.5f * f, EDGE_RGB));
        }

        // uncertainty: pale bands sliding across, fading
        float shiver = 1 - (time - shiverAt) / SHIVER_TICKS;
        if (shiver > 0 && shiver <= 1) {
            int bands = 6;
            for (int i = 0; i < bands; i++) {
                float y = ((i + .5f) / bands + .07f * Mth.sin(time * 1.7f + i * 2.1f)) * h;
                int height = Math.max(2, h / 40);
                int shift = Math.round(w * .02f * Mth.sin(time * 2.3f + i));
                g.fill(shift, (int) y, w + shift, (int) y + height, ARGB.color(.22f * shiver, SHIVER_RGB));
            }
            g.fill(0, 0, w, h, ARGB.color(.08f * shiver, WASH_RGB));
        }

        // a blink: a white flash that fades
        float flash = 1 - (time - flashAt) / FLASH_TICKS;
        if (flash > 0 && flash <= 1) g.fill(0, 0, w, h, ARGB.color(.55f * flash * flash, SHIVER_RGB));
    }
}
