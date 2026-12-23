package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.second_law.StrainScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;

/**
 * Server -> Client: open My Strain of the Second Law Pathway: what the disease is now, what it could be made of and how
 * much it can carry. The screen knows nothing else, so a new Trait shows in it by itself.
 *
 * mutate: exactly one symptom may be swapped and nothing else. readOnly: why nothing can be changed now ("": it can).
 * strength: how many times as hard it bites as at Sequence 9.
 */
public record StrainPacket(boolean mutate, String readOnly, String name, int sequence, int slots, int sampleSlots, int carrierSlots,
                           List<String> symptoms, List<String> carriers, boolean sudden, boolean canBeSudden, boolean sparesHarmless,
                           String strength, int colonies, int colonyCap, List<Row> rows) {
    /** Row.kind */
    public static final int SYMPTOM = 0, SAMPLE = 1, CARRIER = 2;

    /** One thing it can be made of. 'icon' is under textures/gui; 'closed': why it cannot be chosen ("": it can). */
    public record Row(String id, int kind, String name, String icon, String description, int sequence, String closed) {
        public boolean open() { return closed.isEmpty(); }
    }

    public StrainPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readUtf(), buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readList(b -> b.readUtf()), buffer.readList(b -> b.readUtf()), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(),
                buffer.readUtf(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readList(b -> new Row(b.readUtf(), b.readVarInt(), b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readUtf())));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(mutate);
        buffer.writeUtf(readOnly);
        buffer.writeUtf(name);
        buffer.writeVarInt(sequence);
        buffer.writeVarInt(slots);
        buffer.writeVarInt(sampleSlots);
        buffer.writeVarInt(carrierSlots);
        buffer.writeCollection(symptoms, (b, id) -> b.writeUtf(id));
        buffer.writeCollection(carriers, (b, id) -> b.writeUtf(id));
        buffer.writeBoolean(sudden);
        buffer.writeBoolean(canBeSudden);
        buffer.writeBoolean(sparesHarmless);
        buffer.writeUtf(strength);
        buffer.writeVarInt(colonies);
        buffer.writeVarInt(colonyCap);
        buffer.writeCollection(rows, (b, row) -> {
            b.writeUtf(row.id);
            b.writeVarInt(row.kind);
            b.writeUtf(row.name);
            b.writeUtf(row.icon);
            b.writeUtf(row.description);
            b.writeVarInt(row.sequence);
            b.writeUtf(row.closed);
        });
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) StrainScreen.open(this);
    }
}
