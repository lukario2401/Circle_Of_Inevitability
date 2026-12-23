package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.everlasting.LadderScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * Server -> Client: the ladder of Midoro of the Everlasting Pathway as it stands for this player now. Opens the screen, or changes the
 * one that is open; without gates it closes it (shut). The screen knows nothing else, so a new gate shows in it by itself.
 *
 * vision: the id of the gate that has just opened, whose vision is shown ("": none). said: what the server has to say about the last
 * click ("": nothing). room: how many of the seven can stand open, roomLeft: how many more.
 */
public record LadderPacket(int sequence, int room, int roomLeft, String vision, String said, List<Gate> gates) {

    /** Gate.state */
    public static final int CLOSED = 0, OFFERED = 1, OPEN = 2;

    /** One gate, the lowest rung first. 'why': what keeps it closed. 'takesRoom': false for the Formless Door. Pictures and icons are under textures/gui. */
    public record Gate(String id, String name, String planet, int rgb, int state, boolean takesRoom, String why, String insight,
                       Gift word, Gift melody, Gift secret, String closedPicture, String openPicture, String visionPicture, List<String> vision) {
        Gate(FriendlyByteBuf b) {
            this(b.readUtf(), b.readUtf(), b.readUtf(), b.readInt(), b.readVarInt(), b.readBoolean(), b.readUtf(), b.readUtf(),
                    new Gift(b), new Gift(b), new Gift(b), b.readUtf(), b.readUtf(), b.readUtf(), b.readList(one -> one.readUtf()));
        }

        void encode(FriendlyByteBuf b) {
            b.writeUtf(id);
            b.writeUtf(name);
            b.writeUtf(planet);
            b.writeInt(rgb);
            b.writeVarInt(state);
            b.writeBoolean(takesRoom);
            b.writeUtf(why);
            b.writeUtf(insight);
            word.encode(b);
            melody.encode(b);
            secret.encode(b);
            b.writeUtf(closedPicture);
            b.writeUtf(openPicture);
            b.writeUtf(visionPicture);
            b.writeCollection(vision, (one, line) -> one.writeUtf(line));
        }
    }

    /** What a gate gives: a Word, a melody or a Secret. 'kind': "Word", "Melody, from Sequence 6". */
    public record Gift(String icon, String name, String kind, String description) {
        Gift(FriendlyByteBuf b) {
            this(b.readUtf(), b.readUtf(), b.readUtf(), b.readUtf());
        }

        void encode(FriendlyByteBuf b) {
            b.writeUtf(icon);
            b.writeUtf(name);
            b.writeUtf(kind);
            b.writeUtf(description);
        }
    }

    /** The ladder is gone. */
    public static LadderPacket shut() {
        return new LadderPacket(9, 0, 0, "", "", List.of());
    }

    public boolean isShut() { return gates.isEmpty(); }

    public LadderPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(), buffer.readUtf(), buffer.readList(Gate::new));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(sequence);
        buffer.writeVarInt(room);
        buffer.writeVarInt(roomLeft);
        buffer.writeUtf(vision);
        buffer.writeUtf(said);
        buffer.writeCollection(gates, (b, gate) -> gate.encode(b));
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) LadderScreen.take(this);
    }
}
