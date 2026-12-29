package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Worlds saved before a Pathway was renamed (PathwayNames): as a player or a Beyonder mob enters the world, whatever
 * it saved under an old Pathway name (its Pathway, studied and recorded abilities, souls, contracts...) moves to the
 * new one, before anything reads it. Items look after themselves: BeyonderCharacteristic's codec and StoredAbilities.
 *
 * Some names changed hands (PathwayNames.HANDED_OVER): "Second Law" was today's Left Hand Of Decay, "Black Emperor" was
 * today's Duke Of Entropy. Whoever was saved before that does not have the handover's mark yet, and moves over once.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PathwayNameUpdates {

    private PathwayNameUpdates() {}

    /** From here on every name in what this one saved means the Pathway that has it today. */
    public static void markCurrent(LivingEntity entity) {
        for (PathwayNames.HandedOver one : PathwayNames.HANDED_OVER) mark(entity, one.mark());
    }

    private static void mark(LivingEntity entity, String mark) {
        CompoundTag data = entity.getPersistentData();
        if (!(entity instanceof Player)) {
            data.putBoolean(mark, true);
            return;
        }
        CompoundTag kept = data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);        // the part a death does not wipe
        kept.putBoolean(mark, true);
        data.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static boolean isMarked(LivingEntity entity, String mark) {
        CompoundTag data = entity.getPersistentData();
        return (entity instanceof Player ? data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : data).getBooleanOr(mark, false);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onPathwayNamesJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) return;
        CompoundTag saved = living.getPersistentData();
        boolean changed = false;
        for (PathwayNames.HandedOver one : PathwayNames.HANDED_OVER) {
            if (isMarked(living, one.mark())) continue;
            boolean moved = PathwayNames.handOver(one, saved);
            if (moved || living instanceof Player) mark(living, one.mark());
            changed |= moved;
        }
        if (!(changed | PathwayNames.migrate(saved))) return;
        if (!(living instanceof Player)) BeyonderMobs.rename(living);
    }
}
