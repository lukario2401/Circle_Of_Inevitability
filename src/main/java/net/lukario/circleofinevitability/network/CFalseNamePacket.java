package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientFalseName;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: draw another name over this player's head for 'ticks' (0 = their own name again now).
 * Don't send it yourself: use combat/FalseName.show / FalseName.clear.
 */
public class CFalseNamePacket {

    /** The longest a name may be (longer ones are cut). */
    public static final int MAX_LENGTH = 64;

    private final int entityId;
    private final String name;
    private final int ticks;

    public CFalseNamePacket(int entityId, String name, int ticks) {
        this.entityId = entityId;
        this.name = name.length() > MAX_LENGTH ? name.substring(0, MAX_LENGTH) : name;
        this.ticks = ticks;
    }

    public CFalseNamePacket(FriendlyByteBuf buffer) {
        this.entityId = buffer.readInt();
        this.name = buffer.readUtf(MAX_LENGTH);
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeUtf(name, MAX_LENGTH);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientFalseName.set(entityId, name, ticks);
    }
}
