package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientProjection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: draw this entity see-through for a while (a Projection). Sent again every second while it lasts.
 * Don't use this directly: Projection.summon sends it.
 */
public class CProjectionPacket {

    private final int entityId;
    private final int ticks; // how long it stays see-through; 0 = draw it as usual again

    public CProjectionPacket(int entityId, int ticks) {
        this.entityId = entityId;
        this.ticks = ticks;
    }

    public CProjectionPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientProjection.set(entityId, ticks);
    }
}
