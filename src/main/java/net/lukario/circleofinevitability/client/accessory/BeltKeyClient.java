package net.lukario.circleofinevitability.client.accessory;

import net.lukario.circleofinevitability.client.Keybindings;
import net.lukario.circleofinevitability.client.UniquenessKeybindClient;
import net.lukario.circleofinevitability.item.accessory.Belt;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKey;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SBeltPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * The belt key (default R): draws the revolver from the belt and puts it back (item/accessory/Belt). Polled in ClientForgeHandler.
 *
 * It shares R with the Uniqueness key. While both are on the same key, a press that moves the revolver does only that, and every other
 * press is the Uniqueness's: the hand holds something else, the belt is empty, or sneak is held with a Uniqueness on you (its list).
 * On two different keys neither knows of the other.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability", value = Dist.CLIENT)
public final class BeltKeyClient {
    public static KeyMapping BELT_KEY;

    /** It was down last tick: the keyboard's repeats are no new press. */
    private static boolean down;
    /** This press moved the revolver: until the key is up the Uniqueness key does not hear it. */
    private static boolean ours;

    private BeltKeyClient() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        BELT_KEY = new KeyMapping("key.circle_of_inevitability.belt", GLFW.GLFW_KEY_R, Keybindings.CATEGORY);
        event.register(BELT_KEY);
    }

    /** Once a tick. True: the Uniqueness key must not see its press this tick. */
    public static boolean poll(LocalPlayer player, boolean active, boolean clicked, boolean isDown) {
        boolean shared = BELT_KEY.same(UniquenessKeybindClient.UNIQUENESS_KEY);
        if (clicked && !down && active) {
            boolean list = shared && player.isShiftKeyDown() && !UniquenessKey.candidates(player).isEmpty();
            if (!list && (Belt.canDraw(player) || Belt.canPutBack(player))) {
                PacketHandler.sendToServer(new SBeltPacket());
                ours = true;
            }
        }
        boolean hide = ours && shared;
        down = isDown;
        if (!isDown) ours = false;
        return hide;
    }
}
