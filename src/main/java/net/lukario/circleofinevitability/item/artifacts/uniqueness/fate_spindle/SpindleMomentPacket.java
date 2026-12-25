package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindleBearers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: something happened just now to what stands round a bearer of The Fate Spindle (SpindleAround sends it,
 * client/fate_spindle/SpindleBearers shows it).
 *
 * @param bearer their entity id
 * @param entity whom it happened to, -1: nobody
 * @param number what else belongs to it: which woman, which round, which slot
 */
public record SpindleMomentPacket(int bearer, Kind kind, int entity, int number) {

    public enum Kind {
        /** A piece of this woman's work is done. */
        WORKS,
        /** All three have led once more. */
        TURNS,
        /** The river takes a thread out of this one; it heals this one. */
        TAKES, HEALS,
        /** This one broke the law in this slot (-1: one of them). The bearer themselves: their own. */
        STRUCK,
        /** A blow with the Judge's blade. */
        SWINGS;

        private static final Kind[] ALL = values();
    }

    public SpindleMomentPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), Kind.ALL[Math.clamp(buffer.readByte(), 0, Kind.ALL.length - 1)], buffer.readVarInt(), buffer.readByte());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(bearer);
        buffer.writeByte(kind.ordinal());
        buffer.writeVarInt(entity);
        buffer.writeByte(number);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) SpindleBearers.happens(this);
    }
}
