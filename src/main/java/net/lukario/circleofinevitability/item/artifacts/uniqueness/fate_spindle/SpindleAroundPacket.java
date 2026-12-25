package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.client.fate_spindle.SpindleBearers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> Client: how all of The Fate Spindle's looks that stay stand round one bearer now (SpindleAround sends it, only when it changed and to who
 * comes into sight; client/fate_spindle/SpindleBearers draws it). Whatever it does not name is gone and fades.
 *
 * @param bearer their entity id
 * @param stands the three women stand behind them; lead: who leads (Turning.Lady.ordinal(), -1 nobody), round 0..5, done: what she has done of 'of'
 * @param river  the small river runs round them, this far; flow: the yaw it runs to, NaN: where they look
 * @param blade  the Judge's blade is in the hand they strike with
 * @param day    the sun is up where they are (a game doesn't know that surely by itself)
 * @param unseen they walk about unseen: all of it is there, and none of it is shown
 */
public record SpindleAroundPacket(int bearer, boolean stands, boolean river, boolean blade, boolean day, boolean unseen, int lead, int round, int done, int of, float radius,
                                  float flow, List<Law> laws) {

    /** Letters a law has at the most. */
    static final int LONGEST = 160;

    /** A law that hangs over them. number: which one it is; radius: who is nearer hears it spoken; age and left in ticks. */
    public record Law(int number, int slot, String words, boolean everyone, float radius, int age, int left) {}

    static SpindleAroundPacket nothing(int bearer) {
        return new SpindleAroundPacket(bearer, false, false, false, false, false, -1, 0, 0, 1, 0, Float.NaN, List.of());
    }

    public static SpindleAroundPacket read(FriendlyByteBuf buffer) {
        int bearer = buffer.readVarInt(), flags = buffer.readByte();
        boolean stands = (flags & 1) != 0, river = (flags & 2) != 0;
        int lead = -1, round = 0, done = 0, of = 1;
        if (stands) {
            lead = buffer.readByte();
            round = buffer.readByte();
            done = buffer.readVarInt();
            of = buffer.readVarInt();
        }
        float radius = river ? buffer.readFloat() : 0, flow = river ? buffer.readFloat() : Float.NaN;
        int count = Math.clamp(buffer.readByte(), 0, SpindleAround.SLOTS);
        List<Law> laws = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            laws.add(new Law(buffer.readVarInt(), buffer.readByte(), buffer.readUtf(), buffer.readBoolean(), buffer.readFloat(), buffer.readVarInt(), buffer.readVarInt()));
        return new SpindleAroundPacket(bearer, stands, river, (flags & 4) != 0, (flags & 8) != 0, (flags & 16) != 0, lead, round, done, of, radius, flow, laws);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(bearer);
        buffer.writeByte((stands ? 1 : 0) | (river ? 2 : 0) | (blade ? 4 : 0) | (day ? 8 : 0) | (unseen ? 16 : 0));
        if (stands) {
            buffer.writeByte(lead);
            buffer.writeByte(round);
            buffer.writeVarInt(done);
            buffer.writeVarInt(of);
        }
        if (river) {
            buffer.writeFloat(radius);
            buffer.writeFloat(flow);
        }
        buffer.writeByte(laws.size());
        for (Law law : laws) {
            buffer.writeVarInt(law.number);
            buffer.writeByte(law.slot);
            buffer.writeUtf(law.words);
            buffer.writeBoolean(law.everyone);
            buffer.writeFloat(law.radius);
            buffer.writeVarInt(law.age);
            buffer.writeVarInt(law.left);
        }
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) SpindleBearers.stands(this);
    }
}
