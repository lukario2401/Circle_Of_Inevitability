package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientFogVeil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: fog over this player's view.
 * Don't send it yourself: use combat/FogVeil.
 */
public class CFogVeilPacket {

    private final String name;      // which veil: the same name again replaces it
    private final int color;
    private final float near;
    private final float far;
    private final int ticks;        // 0 = it lifts

    public CFogVeilPacket(String name, int color, float near, float far, int ticks) {
        this.name = name;
        this.color = color;
        this.near = near;
        this.far = far;
        this.ticks = ticks;
    }

    public CFogVeilPacket(FriendlyByteBuf buffer) {
        this.name = buffer.readUtf();
        this.color = buffer.readInt();
        this.near = buffer.readFloat();
        this.far = buffer.readFloat();
        this.ticks = buffer.readInt();
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeUtf(name);
        buffer.writeInt(color);
        buffer.writeFloat(near);
        buffer.writeFloat(far);
        buffer.writeInt(ticks);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) {
            ClientFogVeil.show(name, color, near, far, ticks);
        }
    }
}
