package net.lukario.circleofinevitability.client.spirit_forge;

import net.lukario.circleofinevitability.client.Keybindings;
import net.lukario.circleofinevitability.client.MonocleKeybindClient;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SForgedMovePacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * The signature move key (default B): the move of the forged weapon in the main hand (item/spirit_forge/SignatureMoves). Polled in ClientForgeHandler.
 *
 * It shares B with the Monocle's gaze. While both are on the same key, a press with a forged weapon in the main hand is the move's alone, also
 * when the server refuses the move; every other press is the gaze's. On two different keys neither knows of the other.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class SignatureMoveKeyClient {
    public static KeyMapping MOVE_KEY;

    /** It was down last tick: the keyboard's repeats are no new press. */
    private static boolean down;
    /** This press was the move's: until the key is up the gaze does not hear it. */
    private static boolean ours;

    private SignatureMoveKeyClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        MOVE_KEY = new KeyMapping("key.circle_of_inevitability.signature_move", GLFW.GLFW_KEY_B, Keybindings.CATEGORY);
        event.register(MOVE_KEY);
    }

    /** Once a tick. True: the gaze must not see its press this tick. */
    public static boolean poll(LocalPlayer player, boolean active, boolean clicked, boolean isDown) {
        if (clicked && !down && active && SpiritWeapons.isForged(player.getMainHandItem())) {
            PacketHandler.sendToServer(new SForgedMovePacket());
            ours = true;
        }
        boolean hide = ours && MOVE_KEY.same(MonocleKeybindClient.GAZE_KEY);
        down = isDown;
        if (!isDown) ours = false;
        return hide;
    }
}
