package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** status/WallWalk on the client: leaving a world ends whatever walk the server had told of. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientWallWalk {

    private ClientWallWalk() {}

    @SubscribeEvent
    public static void onWallWalkLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WallWalk.setClient(false);
    }
}
