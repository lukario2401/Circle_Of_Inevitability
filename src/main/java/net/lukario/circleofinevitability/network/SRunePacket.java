package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.spirit_forge.station.AltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client -> Server: a click on a rune above a Spirit Forge altar (they float in the air, where a click meets no block). The server checks it. */
public record SRunePacket(BlockPos altar, int rune) {

    public SRunePacket(FriendlyByteBuf buffer) {
        this(buffer.readBlockPos(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(altar);
        buffer.writeVarInt(rune);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.isSpectator() || !player.blockPosition().closerThan(altar, 8) || !player.level().isLoaded(altar)) return;
        if (player.level().getBlockEntity(altar) instanceof AltarBlockEntity station) station.clickedRune(player, rune);
    }
}
