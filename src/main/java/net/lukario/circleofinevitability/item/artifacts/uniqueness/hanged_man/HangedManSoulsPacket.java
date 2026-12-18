package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.client.hanged_man.HangedManClientSouls;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server -> Client: the player's own Hanged Man souls, slots and selected slot, sent by HangedManSouls.sync after
 * every change and on login. The client keeps them in client/hanged_man/HangedManClientSouls (the soul screen, the
 * slot HUD and the glove's glow read it). The saved bodies never leave the server. Registered in network/PacketHandler.
 *
 * slots holds each slot's index into souls (-1: empty).
 */
public record HangedManSoulsPacket(List<Entry> souls, int[] slots, int selected) {

    /** What the client knows of one soul. */
    public record Entry(UUID id, String type, String name, float maxHealth, boolean baby, String pathway, int sequence,
                        boolean out, boolean guard) {}

    /** The packet for these souls and slots. */
    public static HangedManSoulsPacket of(List<HangedManSoul> souls, HangedManSoul[] slots, int selected) {
        List<Entry> entries = new ArrayList<>(souls.size());
        for (HangedManSoul soul : souls)
            entries.add(new Entry(soul.id(), soul.type(), soul.name(), soul.maxHealth(), soul.baby(), soul.pathway(),
                    soul.sequence(), soul.out(), soul.guard()));
        int[] indices = new int[slots.length];
        for (int i = 0; i < slots.length; i++) {
            indices[i] = -1;
            if (slots[i] == null) continue;
            for (int j = 0; j < souls.size(); j++) if (souls.get(j).id().equals(slots[i].id())) indices[i] = j;
        }
        return new HangedManSoulsPacket(entries, indices, selected);
    }

    public HangedManSoulsPacket(FriendlyByteBuf buffer) {
        this(readSouls(buffer), readSlots(buffer), buffer.readVarInt());
    }

    private static List<Entry> readSouls(FriendlyByteBuf buffer) {
        int count = Math.min(buffer.readVarInt(), HangedManSouls.MAX_SOULS * 2);
        List<Entry> souls = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            souls.add(new Entry(buffer.readUUID(), buffer.readUtf(256), buffer.readUtf(256), buffer.readFloat(),
                    buffer.readBoolean(), buffer.readUtf(128), buffer.readVarInt(), buffer.readBoolean(), buffer.readBoolean()));
        return souls;
    }

    private static int[] readSlots(FriendlyByteBuf buffer) {
        int count = Math.min(buffer.readVarInt(), 16);
        int[] slots = new int[count];
        for (int i = 0; i < count; i++) slots[i] = buffer.readVarInt();
        return slots;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(souls.size());
        for (Entry soul : souls) {
            buffer.writeUUID(soul.id());
            buffer.writeUtf(soul.type(), 256);
            buffer.writeUtf(soul.name().length() > 256 ? soul.name().substring(0, 256) : soul.name(), 256);
            buffer.writeFloat(soul.maxHealth());
            buffer.writeBoolean(soul.baby());
            buffer.writeUtf(soul.pathway(), 128);
            buffer.writeVarInt(soul.sequence());
            buffer.writeBoolean(soul.out());
            buffer.writeBoolean(soul.guard());
        }
        buffer.writeVarInt(slots.length);
        for (int slot : slots) buffer.writeVarInt(slot);       // -1 encodes fine as a VarInt
        buffer.writeVarInt(selected);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) HangedManClientSouls.set(souls, slots, selected);
    }
}
