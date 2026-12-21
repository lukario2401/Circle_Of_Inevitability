package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: this player is white mist for 'ticks' more ticks (0 = they reformed). Sent to the mist body and to
 * everyone who can see them (so bodies pass through them, and part 9 draws the mist). Repeated while it lasts, so it
 * runs out by itself if the reminders stop. Don't send it yourself: MistForm does.
 */
public class MistFormPacket {

    private final int entityId;
    private final int ticks;

    public MistFormPacket(int entityId, int ticks) {
        this.entityId = entityId;
        this.ticks = ticks;
    }

    public MistFormPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) MistForm.clientSet(entityId, ticks);
    }
}
