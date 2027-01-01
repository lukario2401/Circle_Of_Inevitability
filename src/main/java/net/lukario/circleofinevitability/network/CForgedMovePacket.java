package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.animation.SwingPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Server -> Client: a player's signature move (item/spirit_forge/SignatureMoves) began, its lance is back in the hand, or it was broken off. */
public record CForgedMovePacket(int entityId, int type, int phase) {
    public static final int CAST = 0, LANCE_BACK = 1, OVER = 2;

    public CForgedMovePacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), buffer.readByte(), buffer.readByte());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeByte(type);         // WeaponType ordinal
        buffer.writeByte(phase);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) SwingPlayer.move(entityId, type, phase);
    }
}
