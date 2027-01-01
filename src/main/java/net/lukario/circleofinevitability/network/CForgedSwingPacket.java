package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.animation.SwingPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: a player began this step of a forged weapon's chain (item/spirit_forge/AttackChains), so everyone sees the
 * same swing. To those who see them and to themselves.
 */
public class CForgedSwingPacket {
    private final int entityId;
    private final int type;  // WeaponType ordinal
    private final int step;  // from 0

    public CForgedSwingPacket(int entityId, int type, int step) {
        this.entityId = entityId;
        this.type = type;
        this.step = step;
    }

    public CForgedSwingPacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.type = buffer.readByte();
        this.step = buffer.readByte();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeByte(type);
        buffer.writeByte(step);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) SwingPlayer.serverStep(entityId, type, step);
    }
}
