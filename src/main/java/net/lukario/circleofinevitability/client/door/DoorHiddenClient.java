package net.lukario.circleofinevitability.client.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.door.DoorHidden;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a walker in the Door's Spirit World sees (item/artifacts/door/DoorHidden): the world washed in a cold indigo
 * light with a slow pulse and darkened edges, pale motes drifting up around them, a wider, dreamier view, the hush of
 * the threshold when they step in and out, and the wisps of anyone else walking the Spirit World nearby.
 * Only the walker's own game draws any of this; everyone else sees nothing at all.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DoorHiddenClient {

    private static final Identifier LAYER = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "door_spirit_world");

    private static final int WASH = 0x7C8CFF;        // the cold light over everything
    private static final int EDGE = 0x120A34;        // the deep indigo at the edges
    private static final int LABEL = 0xB9C2FF;
    private static final float FADE_STEP = 0.08f;    // about half a second in or out
    private static final float FOV_WIDEN = 0.06f;

    private static float fade, fadeBefore;           // 0 = material world, 1 = fully in the Spirit World
    private static boolean wasHidden;
    private static int nextAmbient;

    private DoorHiddenClient() {}

    // =========================
    // Ticking: fade, motes, wisps, sounds
    // =========================

    @SubscribeEvent
    public static void onDoorHiddenClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        boolean hidden = DoorHidden.isHidden(player);
        if (hidden != wasHidden) {
            threshold(level, player, hidden);
            wasHidden = hidden;
            nextAmbient = 100;
        }
        fadeBefore = fade;
        fade = Mth.clamp(fade + (hidden ? FADE_STEP : -FADE_STEP), 0f, 1f);
        if (!hidden || mc.isPaused()) return;

        RandomSource random = level.getRandom();
        motes(level, player, random);
        wisps(level, player, random);
        if (--nextAmbient <= 0) {
            nextAmbient = 140 + random.nextInt(120);
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(),
                    SoundSource.AMBIENT, .35f, .4f + random.nextFloat() * .2f, false);
        }
    }

    /** The hush when they cross: a low glassy sweep in, a brighter one out. Only they hear it. */
    private static void threshold(ClientLevel level, LocalPlayer player, boolean entering) {
        level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS, .7f, entering ? .5f : 1.1f, false);
        level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, .4f, entering ? .6f : 1.4f, false);
    }

    /** Pale motes rising slowly around the walker, the spirit world's dust. */
    private static void motes(ClientLevel level, LocalPlayer player, RandomSource random) {
        for (int i = 0; i < 2; i++) {
            double x = player.getX() + (random.nextDouble() - .5) * 10;
            double y = player.getY() + random.nextDouble() * 4 - .5;
            double z = player.getZ() + (random.nextDouble() - .5) * 10;
            level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, 0, .01, 0);
        }
        if (random.nextInt(6) == 0) {
            double x = player.getX() + (random.nextDouble() - .5) * 8;
            double y = player.getY() + random.nextDouble() * 3;
            double z = player.getZ() + (random.nextDouble() - .5) * 8;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, .015, 0);
        }
        if (random.nextInt(20) == 0) {
            level.addParticle(ParticleTypes.SOUL, player.getX() + (random.nextDouble() - .5) * 6, player.getY() + .2,
                    player.getZ() + (random.nextDouble() - .5) * 6, 0, .03, 0);
        }
    }

    /** Other walkers this game knows of glow faintly with blue soul-flame, so walkers see one another. */
    private static void wisps(ClientLevel level, LocalPlayer player, RandomSource random) {
        if (level.getGameTime() % 3 != 0) return;
        for (Integer id : DoorHidden.clientWalkers()) {
            if (id == player.getId()) continue;
            Entity other = level.getEntity(id);
            if (other == null || !DoorHidden.isHidden(other) || other.distanceToSqr(player) > 64 * 64) continue;
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    other.getX() + (random.nextDouble() - .5) * .8, other.getY() + random.nextDouble() * other.getBbHeight(),
                    other.getZ() + (random.nextDouble() - .5) * .8, 0, .01, 0);
        }
    }

    private static void reset() {
        fade = fadeBefore = 0f;
        wasHidden = false;
        DoorHidden.clientClear();
    }

    @SubscribeEvent
    public static void onDoorHiddenClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    // =========================
    // Drawing: the wash and the edges
    // =========================

    @SubscribeEvent
    public static void onDoorHiddenAddLayers(AddGuiOverlayLayersEvent event) {
        // beneath the HUD, like the corruption tint: it colours the world, and stays even with F1
        event.getLayeredDraw().addBelow(LAYER, ForgeLayeredDraw.PRE_SLEEP_STACK,
                (graphics, deltaTracker) -> render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false)));
    }

    static void render(GuiGraphicsExtractor g, float partial) {
        float f = Mth.lerp(partial, fadeBefore, fade);
        Minecraft mc = Minecraft.getInstance();
        if (f <= 0f || mc.player == null || mc.level == null) return;
        int w = g.guiWidth(), h = g.guiHeight();

        float time = (mc.level.getGameTime() + partial) / 20f;
        float pulse = .85f + .15f * Mth.sin(time * 1.3f);          // a slow breath

        // the cold wash over everything
        g.fill(0, 0, w, h, ARGB.color(.13f * f * pulse, WASH));

        // the edges darken toward deep indigo: top and bottom with gradients, the sides in thin strips
        int band = Math.max(1, h / 4);
        int dark = ARGB.color(.55f * f, EDGE);
        int clear = ARGB.color(0f, EDGE);
        g.fillGradient(0, 0, w, band, dark, clear);
        g.fillGradient(0, h - band, w, h, clear, dark);
        int side = Math.max(1, w / 5);
        int strips = 20;
        for (int i = 0; i < strips; i++) {
            float a = .55f * f * (1f - i / (float) strips);
            a *= a / Math.max(.0001f, .55f * f);                   // eases off quickly toward the middle
            int color = ARGB.color(a, EDGE);
            int x0 = side * i / strips, x1 = side * (i + 1) / strips;
            g.fill(x0, 0, x1, h, color);
            g.fill(w - x1, 0, w - x0, h, color);
        }

        // a quiet word at the top, so they never forget where they are walking
        if (!mc.gui.hud.isHidden() && f > .5f) {
            int alpha = (int) (Mth.clamp((f - .5f) * 2f, 0f, 1f) * (150 + 60 * Mth.sin(time * .8f)));
            g.centeredText(mc.font, Component.translatable("circle_of_inevitability.door.hidden.hud"),
                    w / 2, 6, ARGB.color(Mth.clamp(alpha, 0, 255), LABEL));
        }
    }

    // =========================
    // A wider, dreamier view
    // =========================

    @SubscribeEvent
    public static void onDoorHiddenFov(ViewportEvent.ComputeFov event) {
        if (fade <= 0f || !event.usedConfiguredFov()) return;
        float f = Mth.lerp((float) event.getPartialTick(), fadeBefore, fade);
        event.setFOV((float) (event.getFOV() * (1f + FOV_WIDEN * f)));
    }
}
