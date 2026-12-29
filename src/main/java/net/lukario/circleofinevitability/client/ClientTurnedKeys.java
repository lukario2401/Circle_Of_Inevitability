package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The walking keys turned by a quarter, a half or three quarters for a moment (Config.blackEmperorScreenTricks turns it off). */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientTurnedKeys {
    private static int left, quarters;

    private ClientTurnedKeys() {}

    public static void turn(int ticks, int by) {
        if (!Config.blackEmperorScreenTricks) return;
        left = ticks;
        quarters = Math.floorMod(by, 4);
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static void onTurnedKeysMove(MovementInputUpdateEvent event) {
        if (left <= 0) return;
        for (int i = 0; i < quarters; i++) {
            Input was = event.getInput().keyPresses;
            Vec2 way = event.getInput().moveVector;
            event.getInput().keyPresses = new Input(was.right(), was.left(), was.forward(), was.backward(), was.jump(), was.shift(), was.sprint());
            event.getInput().moveVector = new Vec2(way.y, -way.x);
        }
    }

    @SubscribeEvent
    public static void onTurnedKeysTick(TickEvent.ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) left = 0;
        else if (left > 0) left--;
    }
}
