package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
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
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class PathwayNameUpdates {

    private PathwayNameUpdates() {}

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onPathwayNamesJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) return;
        if (!PathwayNames.migrate(living.getPersistentData())) return;
        if (!(living instanceof Player)) BeyonderMobs.rename(living);
    }
}
