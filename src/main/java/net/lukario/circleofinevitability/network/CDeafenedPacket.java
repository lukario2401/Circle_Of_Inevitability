package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientDeafened;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: this player hears nothing for a while.
 * Don't send it yourself: use status/Deafened.
 */
public class CDeafenedPacket {

    private final int ticks;        // 0 = they hear again

    public CDeafenedPacket(int ticks) {
        this.ticks = ticks;
    }

    public CDeafenedPacket(FriendlyByteBuf buffer) {
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) {
            ClientDeafened.set(ticks);
        }
    }
}
