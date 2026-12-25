package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.fate_spindle.EdictScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> Client: the page an Edict of The Fate Spindle is written on (EdictDesk): open it, show it anew, or close it. What can be written
 * is Edicts' own lists; what stands, and what the bearer may do, is this.
 *
 * how: OPENS; CHANGED (only a page that is still open takes it); SPOKEN, as CHANGED, and what they wrote is law now; SHUT: the page is gone.
 * laws: theirs that stand, oldest first; most: how many can stand at once; cooldown of every: ticks until they can write again, of so many
 * between two laws; radius (blocks) and seconds: how far and how long a law holds; said: why the last click did nothing ("": it did).
 */
public record EdictDeskPacket(int how, List<Law> laws, int most, int cooldown, int every, int radius, int seconds, String said) {
    public static final int OPENS = 0, CHANGED = 1, SPOKEN = 2, SHUT = 3;
    /** No more than this is sent or read. */
    public static final int MOST_LAWS = 16, LONGEST = 256;

    /** key: Edict.key(); words: the whole sentence; breaches: how often anybody broke it. The client counts ticksLeft of ticks down itself. */
    public record Law(int id, int slot, String key, String words, int ticksLeft, int ticks, int breaches) {
        private Law(FriendlyByteBuf b) {
            this(b.readVarInt(), b.readVarInt(), b.readUtf(EdictActionPacket.LONGEST), b.readUtf(LONGEST), b.readVarInt(), b.readVarInt(), b.readVarInt());
        }

        private void encode(FriendlyByteBuf b) {
            b.writeVarInt(id);
            b.writeVarInt(slot);
            b.writeUtf(cut(key, EdictActionPacket.LONGEST), EdictActionPacket.LONGEST);
            b.writeUtf(cut(words, LONGEST), LONGEST);
            b.writeVarInt(ticksLeft);
            b.writeVarInt(ticks);
            b.writeVarInt(breaches);
        }
    }

    public static EdictDeskPacket shut() { return new EdictDeskPacket(SHUT, List.of(), 0, 0, 0, 0, 0, ""); }

    public EdictDeskPacket(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), laws(buffer), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(LONGEST));
    }

    private static List<Law> laws(FriendlyByteBuf buffer) {
        int count = Math.clamp(buffer.readVarInt(), 0, MOST_LAWS);
        List<Law> laws = new ArrayList<>(count);
        for (int i = 0; i < count; i++) laws.add(new Law(buffer));
        return laws;
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(how);
        int count = Math.min(laws.size(), MOST_LAWS);
        buffer.writeVarInt(count);
        for (int i = 0; i < count; i++) laws.get(i).encode(buffer);
        buffer.writeVarInt(most);
        buffer.writeVarInt(cooldown);
        buffer.writeVarInt(every);
        buffer.writeVarInt(radius);
        buffer.writeVarInt(seconds);
        buffer.writeUtf(cut(said, LONGEST), LONGEST);
    }

    static String cut(String text, int longest) { return text.length() > longest ? text.substring(0, longest) : text; }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) EdictScreen.take(this);
    }
}
