package net.lukario.circleofinevitability.client;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The Beyonder mob Friends list key (default U), polled in ClientForgeHandler. */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class MobFriendsKeybindClient {
    public static KeyMapping FRIENDS_KEY;

    private MobFriendsKeybindClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        FRIENDS_KEY = new KeyMapping("key.circle_of_inevitability.mob_friends", GLFW.GLFW_KEY_U, Keybindings.CATEGORY);
        event.register(FRIENDS_KEY);
    }
}
