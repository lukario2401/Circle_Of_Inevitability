package net.lukario.circleofinevitability.client;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The deaf player's side of status/Deafened: what plays is stopped, and nothing new starts until they hear again. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientDeafened {

    private static int ticksLeft;

    private ClientDeafened() {}

    /** From CDeafenedPacket: 0 = they hear again. */
    public static void set(int ticks) {
        boolean heard = ticksLeft <= 0;
        ticksLeft = ticks;
        if (heard && ticks > 0) Minecraft.getInstance().getSoundManager().stop();
    }

    @SubscribeEvent
    public static void onDeafenedTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) ticksLeft = 0;                                   // left the world: the menu has its music
        else if (ticksLeft > 0 && !mc.isPaused()) ticksLeft--;
    }

    @SubscribeEvent
    public static void onDeafenedSound(PlaySoundEvent event) {
        if (ticksLeft > 0) event.setSound(null);
    }
}
