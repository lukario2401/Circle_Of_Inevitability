package net.lukario.circleofinevitability.client.spirit_forge.station;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.spirit_forge.station.AnvilBlockEntity;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.network.SAnvilStrikePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The attack button at an anvil with a billet on it: each press is one SAnvilStrikePacket, and the game never hears of the click, so nothing is
 * dug or broken (not in creative either). The event comes for the press and then again each tick the button is held: those do nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class AnvilClicks {
    private AnvilClicks() {}

    /** The button was down already, and whether this press was a strike. */
    private static boolean held, struck;

    @SubscribeEvent
    public static boolean onAnvilClicked(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || player.isSpectator() || !event.isAttack()) return false;
        boolean press = !held;
        held = true;
        AnvilBlockEntity anvil = game.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockEntity(hit.getBlockPos()) instanceof AnvilBlockEntity one && one.holdsOff(player.isShiftKeyDown()) ? one : null;
        if (!press) {
            if (anvil == null && !struck) return false;
            event.setSwingHand(false);                                                 // the same press goes on, whatever it looks at by now
            return true;
        }
        if (anvil == null) return false;
        struck = true;
        Vec3 at = anvil.meets(player.getEyePosition(), player.getLookAngle());
        PacketHandler.sendToServer(new SAnvilStrikePacket(anvil.getBlockPos(), at == null ? -1 : (float) at.x, at == null ? -1 : (float) at.z));
        return true;
    }

    @SubscribeEvent
    public static void onAnvilClickTick(TickEvent.ClientTickEvent.Post event) {
        held = Minecraft.getInstance().options.keyAttack.isDown();
        if (!held) struck = false;
    }
}
