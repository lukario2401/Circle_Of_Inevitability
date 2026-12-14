package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientHudBlackout;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: hide the player's HUD for a while (the Unlit Road's Hidden From Yourself). 0 = show it again now.
 */
public class CHudBlackoutPacket {

    private final int ticks;

    public CHudBlackoutPacket(int ticks) {
        this.ticks = ticks;
    }

    public CHudBlackoutPacket(FriendlyByteBuf buffer) {
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientHudBlackout.set(ticks);
    }
}
