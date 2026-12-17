package net.lukario.circleofinevitability.client;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** The Uniqueness key (default R): casts with a worn or held Uniqueness, sneak + key chooses (with more than one, which one R uses: UniquenessKey). Polled in ClientForgeHandler. */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class UniquenessKeybindClient {
    public static KeyMapping UNIQUENESS_KEY;

    private UniquenessKeybindClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        UNIQUENESS_KEY = new KeyMapping("key.circle_of_inevitability.uniqueness", GLFW.GLFW_KEY_R, Keybindings.CATEGORY);
        event.register(UNIQUENESS_KEY);
    }
}
