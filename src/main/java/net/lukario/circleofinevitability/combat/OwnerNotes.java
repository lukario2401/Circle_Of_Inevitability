package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.UUID;

/**
 * What a world remembers about somebody, saved with the world and not with the player: it can be read and written while they are away, and it
 * outlives their death. For what stands somewhere and belongs to them (a room, a place in a globe).
 *
 *   CompoundTag room = OwnerNotes.of(server, "my_rooms", owner);       // a copy; empty when there is nothing yet
 *   room.putInt("size", 3);
 *   OwnerNotes.put(server, "my_rooms", owner, room);                   // an empty one is forgotten
 *
 * What only matters while they play belongs into their own persistent data. The guide: docs/SPELL_KIT.md
 */
public final class OwnerNotes extends SavedData {

    private static final SavedDataType<OwnerNotes> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "owner_notes"),
            OwnerNotes::new, CompoundTag.CODEC.xmap(OwnerNotes::read, one -> one.all.copy()), DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private CompoundTag all = new CompoundTag();

    private OwnerNotes() {}

    private static OwnerNotes read(CompoundTag from) {
        OwnerNotes out = new OwnerNotes();
        out.all = from.copy();
        return out;
    }

    private static OwnerNotes in(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

    public static CompoundTag of(MinecraftServer server, String book, UUID owner) { return in(server).all.getCompoundOrEmpty(book).getCompoundOrEmpty(owner.toString()).copy(); }

    public static void put(MinecraftServer server, String book, UUID owner, CompoundTag notes) {
        OwnerNotes in = in(server);
        CompoundTag pages = in.all.getCompoundOrEmpty(book);
        if (notes.isEmpty()) pages.remove(owner.toString());
        else pages.put(owner.toString(), notes.copy());
        in.all.put(book, pages);
        in.setDirty();
    }
}
