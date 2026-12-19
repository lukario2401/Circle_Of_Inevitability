package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.client.wheel_of_fortune.ClientFortuneSight;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: the four bars of the creatures near a die holder (WheelOfFortuneSight). 'bars' holds four floats a
 * creature (Luck, Hex, Fortune, Misfortune) in the order of 'ids'. Registered in network/PacketHandler.
 */
public record WheelOfFortuneSightPacket(int[] ids, float[] bars) {
    /** No more than this many creatures in one packet, whatever the tuning says. */
    private static final int MAX = 256;

    public WheelOfFortuneSightPacket(FriendlyByteBuf buffer) {
        this(read(buffer));
    }

    private WheelOfFortuneSightPacket(Object[] read) {
        this((int[]) read[0], (float[]) read[1]);
    }

    private static Object[] read(FriendlyByteBuf buffer) {
        int n = Math.min(MAX, Math.max(0, buffer.readVarInt()));
        int[] ids = new int[n];
        float[] bars = new float[n * 4];
        for (int i = 0; i < n; i++) {
            ids[i] = buffer.readVarInt();
            for (int b = 0; b < 4; b++) bars[i * 4 + b] = buffer.readFloat();
        }
        return new Object[]{ids, bars};
    }

    public void encode(FriendlyByteBuf buffer) {
        int n = Math.min(MAX, Math.min(ids.length, bars.length / 4));
        buffer.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buffer.writeVarInt(ids[i]);
            for (int b = 0; b < 4; b++) buffer.writeFloat(bars[i * 4 + b]);
        }
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientFortuneSight.receive(ids, bars);
    }
}
