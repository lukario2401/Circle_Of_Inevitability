package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.accessory.Accessories;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: hide what I wear in the accessory slots, or show it again; for others, or only in my own view. */
public record SHideAccessoriesPacket(boolean fromOthers, boolean hide) {

    public SHideAccessoriesPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readBoolean());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(fromOthers);
        buffer.writeBoolean(hide);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null) Accessories.of(player).hide(fromOthers, hide);      // AccessoryEvents tells the others
    }
}
