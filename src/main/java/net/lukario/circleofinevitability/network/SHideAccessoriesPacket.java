package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: I want to see accessories or not, my own or those of others. The server only keeps the choice with the player. */
public record SHideAccessoriesPacket(boolean ofOthers, boolean hide) {

    public SHideAccessoriesPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(ofOthers);
        buffer.writeBoolean(hide);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) Accessories.of(player).hide(ofOthers, hide);
    }
}
