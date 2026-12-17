package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Client side of combat/Projection: the entities drawn see-through right now, the way the game draws an invisible
 * creature for a spectator (body faint, outline kept). The server repeats it every second while it lasts, so an entry
 * that stops being repeated runs out by itself. Use Projection.summon on the server; you shouldn't need this.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class ClientProjection {

    /** Without hearing from the server again, an entity is drawn as usual after this many ticks. */
    private static final int WITHOUT_REMINDER = 30;

    private static final Map<Integer, Long> FAINT_UNTIL = new HashMap<>(); // entity id -> game time it is drawn as usual

    /** ticks = how long it is drawn see-through; 0 = as usual now. */
    public static void set(int entityId, int ticks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (ticks <= 0 || minecraft.level == null) {
            FAINT_UNTIL.remove(entityId);
            return;
        }
        FAINT_UNTIL.put(entityId, minecraft.level.getGameTime() + Math.min(ticks, WITHOUT_REMINDER));
    }

    public static boolean isFaint(Entity entity) {
        Long until = FAINT_UNTIL.get(entity.getId());
        Minecraft minecraft = Minecraft.getInstance();
        return until != null && minecraft.level != null && minecraft.level.getGameTime() <= until;
    }

    // 26.2: the event carries only what will be drawn (no entity). The faint entity of the same type drawn between where
    // it was last tick and where it is now is the one being drawn (as in ClientConcealment). Marking the state invisible
    // but not invisible to this player makes the renderer draw it see-through, as for a spectator.
    @SubscribeEvent
    public static void onClientProjectionRender(RenderLivingEvent.Pre<?, ?, ?> event) {
        if (FAINT_UNTIL.isEmpty()) return;
        LivingEntityRenderState state = event.getState();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        long now = minecraft.level.getGameTime();
        for (Iterator<Map.Entry<Integer, Long>> it = FAINT_UNTIL.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Long> faint = it.next();
            if (now > faint.getValue()) {
                it.remove();
                continue;
            }
            Entity entity = minecraft.level.getEntity(faint.getKey());
            if (entity != null && entity.getType() == state.entityType
                    && between(state.x, entity.xOld, entity.getX())
                    && between(state.y, entity.yOld, entity.getY())
                    && between(state.z, entity.zOld, entity.getZ())) {
                state.isInvisible = true;
                state.isInvisibleToPlayer = false;
                return;
            }
        }
    }

    private static boolean between(double value, double a, double b) {
        return value >= Math.min(a, b) - 1.0E-4 && value <= Math.max(a, b) + 1.0E-4;
    }

    @SubscribeEvent
    public static void onClientProjectionTick(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) FAINT_UNTIL.clear(); // left the world
    }
}
