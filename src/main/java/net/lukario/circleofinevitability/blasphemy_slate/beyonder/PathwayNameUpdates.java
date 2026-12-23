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
 * One name changed hands on 2026-12-23: for a few hours "Second Law" was today's Left Hand Of Decay, and since then it is
 * a Pathway of its own. Whoever was saved in between has no SPLIT mark yet, and becomes a Left Hand Of Decay once.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PathwayNameUpdates {

    private static final String SPLIT = "coi_second_law_split";

    private PathwayNameUpdates() {}

    /** From here on "Second Law" in what this one saved means the Pathway of today. */
    public static void markSplit(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (!(entity instanceof Player)) {
            data.putBoolean(SPLIT, true);
            return;
        }
        CompoundTag kept = data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);        // the part a death does not wipe
        kept.putBoolean(SPLIT, true);
        data.put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    private static boolean isSplit(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        return (entity instanceof Player ? data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : data).getBooleanOr(SPLIT, false);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onPathwayNamesJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) return;
        CompoundTag saved = living.getPersistentData();
        boolean changed = false;
        if (!isSplit(living)) {
            changed = PathwayNames.splitSecondLaw(saved);
            if (changed || living instanceof Player) markSplit(living);
        }
        if (!(changed | PathwayNames.migrate(saved))) return;
        if (!(living instanceof Player)) BeyonderMobs.rename(living);
    }
}
