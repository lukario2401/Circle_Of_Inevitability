package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientSandBody;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: this body is of sand for a while (combat/SandBody). Sent again every second while it lasts.
 * Don't use this directly: SandBody.wear sends it.
 */
public class CSandBodyPacket {

    private final int entityId;
    private final int kind;  // SandBody.Kind ordinal
    private final int ticks; // how long it stays sand without another word; 0 = drawn as usual again

    public CSandBodyPacket(int entityId, int kind, int ticks) {
        this.entityId = entityId;
        this.kind = kind;
        this.ticks = ticks;
    }

    public CSandBodyPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.kind = buffer.readByte();
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeByte(kind);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientSandBody.set(entityId, kind, ticks);
    }
}
