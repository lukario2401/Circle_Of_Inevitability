package net.lukario.circleofinevitability.client.mount;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.mount.Coach;
import net.lukario.circleofinevitability.mount.Mounts;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Vehicles with seats (mount/Coach) have no body: only the models that are put on them are drawn. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, value = Dist.CLIENT)
public final class CoachRenderers {
    private CoachRenderers() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        for (Coach.Make make : Mounts.coaches()) event.registerEntityRenderer(make.type().get(), NoopRenderer::new);
    }
}
