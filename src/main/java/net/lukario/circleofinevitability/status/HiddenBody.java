package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * HiddenBody: nobody sees the entity's own body (skin, armor, held items, name), but the 3D models worn on it still
 * show. For a form whose look is a model (a Mythical Creature Form, a dragon's body): only the model is seen.
 * Purely a look: unlike Concealment it can still be seen by mobs, hit and targeted.
 *
 *   HiddenBody.hide(player, 200);     // 10 seconds; hiding again only makes it last longer
 *   HiddenBody.show(player);          // drawn again now
 *   HiddenBody.isHidden(entity)
 *
 * GiantForm.hidesBody() does this for as long as the giant lasts. Not saved: after a restart everyone is drawn again.
 * Client side: client/ClientConcealment (setBody).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HiddenBody {

    private static final String TICKS = "circle_of_inevitability_hidden_body";
    private static final int REFRESH = 10;              // ticks between reminders to the players' games

    private HiddenBody() {}

    /** The body isn't drawn for 'ticks' ticks (models worn on it still are). */
    public static void hide(LivingEntity entity, int ticks) {
        if (ticks <= 0 || !entity.isAlive() || !(entity.level() instanceof ServerLevel)) return;
        int left = entity.getPersistentData().getIntOr(TICKS, 0);
        if (ticks <= left) return;
        entity.getPersistentData().putInt(TICKS, ticks);
        PacketHandler.sendToAllClients(new CConcealPacket(entity.getId(), ticks, true));
    }

    public static boolean isHidden(Entity entity) {
        return entity != null && entity.getPersistentData().getIntOr(TICKS, 0) > 0;
    }

    /** Drawn again now. Does nothing if it isn't hidden. */
    public static void show(LivingEntity entity) {
        if (!entity.getPersistentData().contains(TICKS)) return;
        entity.getPersistentData().remove(TICKS);
        if (entity.level() instanceof ServerLevel) PacketHandler.sendToAllClients(new CConcealPacket(entity.getId(), 0, true));
    }

    @SubscribeEvent
    public static void onHiddenBodyLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel)) return;
        int left = entity.getPersistentData().getIntOr(TICKS, 0);
        if (left <= 0) return;
        if (--left <= 0) {
            show(entity);
            return;
        }
        entity.getPersistentData().putInt(TICKS, left);
        // told again now and then, so players who only just came near stop drawing it too
        if (left % REFRESH == 0) PacketHandler.sendToAllClients(new CConcealPacket(entity.getId(), left, true));
    }

    @SubscribeEvent
    public static void onHiddenBodyDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) show(event.getEntity());
    }
}
