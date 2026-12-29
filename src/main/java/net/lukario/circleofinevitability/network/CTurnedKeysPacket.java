package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientTurnedKeys;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Server to client: for so many ticks the walking keys mean another direction, turned by so many quarters (client/ClientTurnedKeys). */
public class CTurnedKeysPacket {

    private final int ticks, quarters;

    public CTurnedKeysPacket(int ticks, int quarters) {
        this.ticks = ticks;
        this.quarters = quarters;
    }

    public CTurnedKeysPacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), buffer.readInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(ticks);
        buffer.writeInt(quarters);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientTurnedKeys.turn(ticks, quarters);
    }
}
