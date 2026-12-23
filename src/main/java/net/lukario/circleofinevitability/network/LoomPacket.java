package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.blade_of_fate.LoomScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;
import java.util.UUID;

/**
 * Server -> Client: open the Loom of the Eternal Edict Pathway, or show it anew: whose fates can be woven, what is woven
 * already, and what this weaver can do. The words, icons and prices of the halves are combat/FateWeave's own lists.
 *
 * times: how often a weave comes true (0: as often as it happens); seconds: how long it waits without threads;
 * costScale: what the weaver's prices are multiplied by now.
 */
public record LoomPacket(List<Fate> fates, List<Woven> woven, int sequence, int slots, int times, int seconds, float spirituality, float costScale) {
    /** Fate.side */
    public static final int YOU = 0, FRIEND = 1, ENEMY = 2;

    /** 'type' is the entity type's id, 'health' 0 to 1; web: how many are caught in the web it is part of (0: none). */
    public record Fate(String name, String type, int side, boolean person, float health, int maxHealth, int threads, int web) {}

    /** timesLeft: -1 as often as it happens. */
    public record Woven(UUID id, String name, String sentence, boolean good, int timesLeft, int seconds) {}

    public LoomPacket(FriendlyByteBuf buffer) {
        this(buffer.readList(b -> new Fate(b.readUtf(), b.readUtf(), b.readVarInt(), b.readBoolean(), b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt())),
                buffer.readList(b -> new Woven(b.readUUID(), b.readUtf(), b.readUtf(), b.readBoolean(), b.readVarInt(), b.readVarInt())),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readFloat(), buffer.readFloat());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeCollection(fates, (b, fate) -> {
            b.writeUtf(fate.name);
            b.writeUtf(fate.type);
            b.writeVarInt(fate.side);
            b.writeBoolean(fate.person);
            b.writeFloat(fate.health);
            b.writeVarInt(fate.maxHealth);
            b.writeVarInt(fate.threads);
            b.writeVarInt(fate.web);
        });
        buffer.writeCollection(woven, (b, one) -> {
            b.writeUUID(one.id);
            b.writeUtf(one.name);
            b.writeUtf(one.sentence);
            b.writeBoolean(one.good);
            b.writeVarInt(one.timesLeft);
            b.writeVarInt(one.seconds);
        });
        buffer.writeVarInt(sequence);
        buffer.writeVarInt(slots);
        buffer.writeVarInt(times);
        buffer.writeVarInt(seconds);
        buffer.writeFloat(spirituality);
        buffer.writeFloat(costScale);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) LoomScreen.open(this);
    }
}
