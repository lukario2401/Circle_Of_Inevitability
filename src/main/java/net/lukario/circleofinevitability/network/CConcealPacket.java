package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientConcealment;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: stop drawing this entity for a while (or draw it again).
 * Don't use this directly — use Concealment.hide / Concealment.reveal (or HiddenBody.hide / HiddenBody.show, which only
 * stops drawing the body and keeps its worn models).
 */
public class CConcealPacket {

    private final int entityId;
    private final int ticks; // how long it stays hidden; 0 = show it again now
    private final boolean bodyOnly; // HiddenBody: the body goes, the models worn on it stay

    public CConcealPacket(int entityId, int ticks) {
        this(entityId, ticks, false);
    }

    public CConcealPacket(int entityId, int ticks, boolean bodyOnly) {
        this.entityId = entityId;
        this.ticks = ticks;
        this.bodyOnly = bodyOnly;
    }

    public CConcealPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.ticks = buffer.readInt();
        this.bodyOnly = buffer.readBoolean();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(ticks);
        buffer.writeBoolean(bodyOnly);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) {
            if (bodyOnly) ClientConcealment.setBody(entityId, ticks);
            else ClientConcealment.set(entityId, ticks);
        }
    }
}
