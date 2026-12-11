package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the player now walks through walls (or no longer). Their own client moves them, so it has to know.
 * Don't use this directly: use WallWalk.start / WallWalk.stop.
 */
public class CWallWalkPacket {

    private final boolean on;

    public CWallWalkPacket(boolean on) {
        this.on = on;
    }

    public CWallWalkPacket(FriendlyByteBuf buffer) {
        this.on = buffer.readBoolean();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(on);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) WallWalk.setClient(on);
    }
}
