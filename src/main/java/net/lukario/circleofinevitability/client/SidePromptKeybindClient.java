package net.lukario.circleofinevitability.client;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The two keys that answer a question at the side of the screen (combat/SidePrompt), polled in ClientForgeHandler. */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class SidePromptKeybindClient {
    public static KeyMapping ACCEPT_KEY, REFUSE_KEY;

    private SidePromptKeybindClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        ACCEPT_KEY = new KeyMapping("key.circle_of_inevitability.prompt_accept", GLFW.GLFW_KEY_Y, Keybindings.CATEGORY);
        REFUSE_KEY = new KeyMapping("key.circle_of_inevitability.prompt_refuse", GLFW.GLFW_KEY_X, Keybindings.CATEGORY);
        event.register(ACCEPT_KEY);
        event.register(REFUSE_KEY);
    }
}
