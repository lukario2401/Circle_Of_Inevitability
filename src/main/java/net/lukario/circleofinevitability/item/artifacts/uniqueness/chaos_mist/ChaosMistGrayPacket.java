package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.client.chaos_mist.ClientGrayBar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the player's own Gray bar. Don't send it yourself: GrayBar sends it whenever it changes. Read it
 * with client/chaos_mist/ClientGrayBar. Registered in network/PacketHandler.
 */
public record ChaosMistGrayPacket(float gray) {

    public ChaosMistGrayPacket(FriendlyByteBuf buffer) {
        this(buffer.readFloat());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeFloat(gray);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientGrayBar.receive(gray);
    }
}
