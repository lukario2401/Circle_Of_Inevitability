package net.lukario.circleofinevitability.client.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Client side of the die's fate sight (item/.../wheel_of_fortune/WheelOfFortuneSight): the four bars of creatures near
 * the local player while they hold the Wheel of Fortune, drawn as two lines above each creature's head (above its name
 * when it has one):
 *
 *        Luck 40   Hex 12
 *     Fortune 8   Misfortune 0
 *
 * In the bars' colours (Luck gold, Hex violet, Fortune pale green, Misfortune deep red, as on the R wheel), not through
 * walls. The server repeats the list every half second while the die is held; a creature it stops naming is forgotten
 * after FORGET_TICKS, so putting the die away clears the view.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientFortuneSight {

    /** Forgotten this many ticks after the server last named it. */
    private static final int FORGET_TICKS = 30;
    /** The bars' colours (RGB), as WheelOfFortuneScreen draws them. */
    private static final int LUCK = 0xE8C84A, HEX = 0xB37BEA, FORTUNE = 0x8FE3A2, MISFORTUNE = 0xE0505C, ZERO = 0x9A9A9A;

    /** What the server last said about one creature, and when (game time). */
    private record Seen(float luck, float hex, float fortune, float misfortune, long at) {}

    private static final Map<Integer, Seen> SEEN = new HashMap<>();

    private ClientFortuneSight() {}

    /** From WheelOfFortuneSightPacket. */
    public static void receive(int[] ids, float[] bars) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (int i = 0; i < ids.length && i * 4 + 3 < bars.length; i++)
            SEEN.put(ids[i], new Seen(bars[i * 4], bars[i * 4 + 1], bars[i * 4 + 2], bars[i * 4 + 3], now));
    }

    /** The bars the local player sees on this creature (Luck, Hex, Fortune, Misfortune), or null. For tests and HUDs. */
    public static float[] of(int entityId) {
        Seen s = SEEN.get(entityId);
        return s == null ? null : new float[]{s.luck, s.hex, s.fortune, s.misfortune};
    }

    @SubscribeEvent
    public static void onFortuneSightRender(RenderLivingEvent.Post<?, ?, ?> event) {
        if (SEEN.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        LivingEntityRenderState state = event.getState();
        if (state.isInvisible) return;
        Seen seen = null;
        for (Map.Entry<Integer, Seen> entry : SEEN.entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            if (entity == null || entity == mc.player || entity.getType() != state.entityType) continue;
            if (between(state.x, entity.xOld, entity.getX()) && between(state.y, entity.yOld, entity.getY())
                    && between(state.z, entity.zOld, entity.getZ())) {
                seen = entry.getValue();
                break;
            }
        }
        if (seen == null) return;

        // Above the name (and the score under a player's name) when there is one.
        int base = 0;
        if (state.nameTag != null) base -= 10;
        if (state.scoreText != null) base -= 10;
        Vec3 at = new Vec3(0, state.boundingBoxHeight, 0);
        Component top = line(Bar.LUCK, seen.luck, LUCK, Bar.HEX, seen.hex, HEX);
        Component bottom = line(Bar.FORTUNE, seen.fortune, FORTUNE, Bar.MISFORTUNE, seen.misfortune, MISFORTUNE);
        event.getNodeCollector().submitNameTag(event.getPoseStack(), at, base, bottom, false, state.lightCoords, event.getCameraState());
        event.getNodeCollector().submitNameTag(event.getPoseStack(), at, base - 10, top, false, state.lightCoords, event.getCameraState());
    }

    private static Component line(Bar a, float va, int ca, Bar b, float vb, int cb) {
        return part(a, va, ca).append(Component.literal("   ")).append(part(b, vb, cb));
    }

    private static MutableComponent part(Bar bar, float value, int colour) {
        String name = switch (bar) {
            case LUCK -> "Luck";
            case HEX -> "Hex";
            case FORTUNE -> "Fortune";
            case MISFORTUNE -> "Misfortune";
        };
        return Component.literal(name + " " + num(value)).withColor(value > 0 ? colour : ZERO);
    }

    private static String num(float value) {
        double r = Math.round(value * 10) / 10.0;
        return r == Math.rint(r) ? String.valueOf((long) r) : String.format(Locale.ROOT, "%.1f", r);
    }

    private static boolean between(double value, double a, double b) {
        return value >= Math.min(a, b) - 1.0E-4 && value <= Math.max(a, b) + 1.0E-4;
    }

    @SubscribeEvent
    public static void onFortuneSightTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SEEN.clear();
            return;
        }
        long now = mc.level.getGameTime();
        SEEN.values().removeIf(s -> now - s.at > FORGET_TICKS || now < s.at);
    }
}
