package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.spirit_forge.station.AltarBlockEntity;
import net.lukario.circleofinevitability.item.spirit_forge.station.BilletItem;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SRunePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The runes over the awakening altar hang in the air, where a click meets no block: this turns a left or right click of the
 * altar's own smith at one of them into an SRunePacket, and the click does nothing else. Holding the button is one press.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RuneClicks {
    private RuneClicks() {}

    /** An altar further off than this is not clicked. Blocks. */
    private static final int REACH = 4;
    private static boolean held;

    static {
        BilletItem.clock = () -> Minecraft.getInstance().level == null ? -1 : Minecraft.getInstance().level.getGameTime();
    }

    @SubscribeEvent
    public static boolean onRuneClicked(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !event.isAttack() && !event.isUseItem()) return false;
        if (held) {                                                                    // still the same press, whatever it looks at by now: it breaks nothing
            event.setSwingHand(false);
            return true;
        }
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockPos at = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-REACH, -2, -REACH), at.offset(REACH, 2, REACH))) {
            if (!(player.level().getBlockEntity(pos) instanceof AltarBlockEntity altar) || !altar.awakening() || !player.getUUID().equals(altar.smith())) continue;
            int rune = altar.aimed(eye, look);
            if (rune < 0) continue;
            PacketHandler.sendToServer(new SRunePacket(pos.immutable(), rune));
            held = true;
            event.setSwingHand(false);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onRuneClickTick(TickEvent.ClientTickEvent.Post event) {
        var options = Minecraft.getInstance().options;
        if (!options.keyAttack.isDown() && !options.keyUse.isDown()) held = false;
    }
}
