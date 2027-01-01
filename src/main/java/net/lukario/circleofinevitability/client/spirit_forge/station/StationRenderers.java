package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.spirit_forge.station.ForgeStations;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Tells the game what draws the minigames at the four stations of the Spirit Forge. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
public final class StationRenderers {
    private StationRenderers() {}

    @SubscribeEvent
    public static void onStationRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ForgeStations.CRUCIBLE_ENTITY.get(), CrucibleRenderer::new);
        event.registerBlockEntityRenderer(ForgeStations.ANVIL_ENTITY.get(), AnvilRenderer::new);
        event.registerBlockEntityRenderer(ForgeStations.BASIN_ENTITY.get(), BasinRenderer::new);
        event.registerBlockEntityRenderer(ForgeStations.ALTAR_ENTITY.get(), AltarRenderer::new);
    }
}
