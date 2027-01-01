package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.client.spirit_forge.station.ForgeStationParts;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeaponItem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Tells the weapons' tooltips who reads them, for the line on resonance, and gives the stations their moving parts. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpiritForgeClient {
    private SpiritForgeClient() {}

    @SubscribeEvent
    public static void onSpiritForgeClientSetup(FMLClientSetupEvent event) {
        SpiritWeaponItem.viewer = () -> Minecraft.getInstance().player;
        ForgeStationParts.register();
    }
}
