package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.surge.ClientSurge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: how far into a surge (combat/surge/Surge) an entity is, and how fast it flies.
 * Sent to the surging player (who steers by it) and everyone watching them (who see them dissolve).
 */
public class CSurgePacket {
    private final int entityId;
    private final float level, speed;   // speed: blocks a tick it flies at (0: not flying)
    private final int style;

    public CSurgePacket(int entityId, float level, float speed, int style) {
        this.entityId = entityId;
        this.level = level;
        this.speed = speed;
        this.style = style;
    }

    public CSurgePacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeFloat(level);
        buffer.writeFloat(speed);
        buffer.writeVarInt(style);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientSurge.set(entityId, level, speed, style);
    }
}
