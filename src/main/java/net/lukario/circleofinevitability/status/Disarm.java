package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Disarm: an entity lets go of what it holds and cannot pick anything up for a while. Works on players and mobs, from
 * any class or ability:
 *
 *   Disarm.apply(target, 200);      // drops both hands, 10 s without picking up
 *   Disarm.isDisarmed(entity)       Disarm.lift(entity)
 *
 * What falls lands a little in front of it (a player's things are theirs to pick up again once it ends). A mob that
 * could pick up loot gets the habit back when it ends. Applying again keeps the later end. Saved with the entity.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Disarm {
    private static final String UNTIL = "circle_of_inevitability_disarmed_until", LOOTER = "circle_of_inevitability_disarmed_looter";

    private Disarm() {}

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> IMMUNE = new java.util.ArrayList<>();

    /** Once, in a static block: nobody takes anything out of the hands of these. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { IMMUNE.add(rule); }

    public static boolean isImmune(LivingEntity one) { return IMMUNE.stream().anyMatch(rule -> rule.test(one)); }

    /** Drops what 'target' holds, and it cannot pick anything up for 'ticks'. Returns how many stacks fell. */
    public static int apply(LivingEntity target, int ticks) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || ticks <= 0 || isImmune(target)) return 0;
        int dropped = 0;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = target.getItemInHand(hand);
            if (held.isEmpty()) continue;
            target.setItemInHand(hand, ItemStack.EMPTY);
            Vec3 front = target.getEyePosition().add(target.getLookAngle().multiply(1, 0, 1).normalize().scale(.6)).add(0, -.4, 0);
            ItemEntity item = new ItemEntity(level, front.x, front.y, front.z, held);
            item.setDeltaMovement(target.getLookAngle().multiply(.25, 0, .25).add(0, .25, 0));
            item.setPickUpDelay(Math.min(ticks, 40));
            if (target instanceof ServerPlayer) item.setTarget(target.getUUID());     // only they may have it back
            level.addFreshEntity(item);
            dropped++;
        }
        var data = target.getPersistentData();
        long until = Math.max(data.getLongOr(UNTIL, 0L), level.getGameTime() + ticks);
        data.putLong(UNTIL, until);
        if (target instanceof Mob mob && mob.canPickUpLoot()) {
            data.putBoolean(LOOTER, true);
            mob.setCanPickUpLoot(false);
        }
        if (target instanceof ServerPlayer player) player.inventoryMenu.broadcastChanges();
        return dropped;
    }

    public static boolean isDisarmed(Entity entity) {
        if (entity == null) return false;
        long until = entity.getPersistentData().getLongOr(UNTIL, 0L);
        return until > 0 && entity.level().getGameTime() < until;
    }

    /** Ends it now. */
    public static void lift(LivingEntity entity) {
        var data = entity.getPersistentData();
        data.remove(UNTIL);
        if (data.getBooleanOr(LOOTER, false) && entity instanceof Mob mob) mob.setCanPickUpLoot(true);
        data.remove(LOOTER);
    }

    @SubscribeEvent
    public static boolean onDisarmedPickup(EntityItemPickupEvent event) {
        return isDisarmed(event.getEntity());
    }

    @SubscribeEvent
    public static void onDisarmTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || entity.tickCount % 20 != 0 || !entity.getPersistentData().contains(UNTIL)) return;
        if (!isDisarmed(entity)) lift(entity);
    }
}
