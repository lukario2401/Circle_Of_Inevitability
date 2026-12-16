package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: this player walks in the Door's Spirit World for 'ticks' more ticks (0 = they stepped out).
 * Sent to the walker (their own game draws the Spirit World) and to everyone who can see them (so bodies don't push
 * them, and fellow walkers see their wisps). Repeated while it lasts, so it runs out by itself if the reminders stop.
 * Don't send it yourself: DoorHidden does.
 */
public class DoorHiddenPacket {

    private final int entityId;
    private final int ticks;

    public DoorHiddenPacket(int entityId, int ticks) {
        this.entityId = entityId;
        this.ticks = ticks;
    }

    public DoorHiddenPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) DoorHidden.clientSet(entityId, ticks);
    }
}
