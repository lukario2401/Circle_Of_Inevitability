package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.item.spirit_forge.station.AnvilBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * Client -> Server: one press of the attack button at a Spirit Forge anvil with a billet on it. x and z: where the look meets the metal, in the
 * block turned to the north (0 to 1), or -1 when it does not. The server checks it.
 */
public record SAnvilStrikePacket(BlockPos anvil, float x, float z) {

    public SAnvilStrikePacket(FriendlyByteBuf buffer) {
        this(buffer.readBlockPos(), buffer.readFloat(), buffer.readFloat());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(anvil);
        buffer.writeFloat(x);
        buffer.writeFloat(z);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.isSpectator() || !player.isWithinBlockInteractionRange(anvil, 1) || !player.level().isLoaded(anvil)) return;
        if (player.level().getBlockEntity(anvil) instanceof AnvilBlockEntity station) station.pressed(player, x, z);
    }
}
