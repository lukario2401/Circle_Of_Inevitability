package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.spirit_forge.SignatureMoves;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: the signature move key was pressed with a forged weapon in hand. The server decides everything else. */
public record SForgedMovePacket() {

    public SForgedMovePacket(FriendlyByteBuf buffer) {
        this();
    }

    public void encode(FriendlyByteBuf buffer) {}

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) SignatureMoves.cast(player);
    }
}
