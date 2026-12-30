package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.client.Keybindings;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The accessory key (default I): uses what is worn in the accessory slots (opens the backpack). Polled in ClientForgeHandler. */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class AccessoryKeybindClient {
    public static KeyMapping ACCESSORY_KEY;

    private AccessoryKeybindClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ACCESSORY_KEY = new KeyMapping("key.circle_of_inevitability.accessory", GLFW.GLFW_KEY_I, Keybindings.CATEGORY);
        event.register(ACCESSORY_KEY);
    }
}
