package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.accessory.Belt;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: the belt key was pressed. */
public record SBeltPacket() {

    public SBeltPacket(FriendlyByteBuf buffer) {
        this();
    }

    public void encode(FriendlyByteBuf buffer) {}

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) Belt.use(player);
    }
}
