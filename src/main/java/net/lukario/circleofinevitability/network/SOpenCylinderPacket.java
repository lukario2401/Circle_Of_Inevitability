package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: the revolver in this slot of the player's inventory was right clicked, open its cylinder. */
public record SOpenCylinderPacket(int slot) {

    public SOpenCylinderPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(slot);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || !player.isAlive() || player.isSpectator() || DetachedCamera.active(player)) return;
        RevolverItem.openCylinder(player, slot);
    }
}
