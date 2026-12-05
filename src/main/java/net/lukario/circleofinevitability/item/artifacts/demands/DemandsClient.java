package net.lukario.circleofinevitability.item.artifacts.demands;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SDemandClickPacket;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Clicks at the air happen on the client only: tell the server, for the running Demand (attack, use). */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DemandsClient {
    private DemandsClient() {}

    @SubscribeEvent
    public static void onDemandClickAir(PlayerInteractEvent.LeftClickEmpty event) {
        PacketHandler.sendToServer(new SDemandClickPacket(true));
    }

    @SubscribeEvent
    public static void onDemandUseAir(PlayerInteractEvent.RightClickEmpty event) {
        if (event.getHand() == InteractionHand.MAIN_HAND) PacketHandler.sendToServer(new SDemandClickPacket(false));
    }
}
