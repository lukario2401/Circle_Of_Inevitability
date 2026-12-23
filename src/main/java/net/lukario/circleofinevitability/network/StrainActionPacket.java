package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawStrainMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Client -> Server: My Strain was saved as this, or closed without saving. SecondLawStrainMenu checks all of it. */
public record StrainActionPacket(boolean save, String name, List<String> symptoms, List<String> carriers, boolean sudden, boolean sparesHarmless) {
    /** Longest text and most entries that are read at all. */
    private static final int LONGEST = 64, MOST = 16;

    public static StrainActionPacket close() {
        return new StrainActionPacket(false, "", List.of(), List.of(), false, false);
    }

    public StrainActionPacket(FriendlyByteBuf buffer) {
        this(buffer.readBoolean(), buffer.readUtf(LONGEST), ids(buffer), ids(buffer), buffer.readBoolean(), buffer.readBoolean());
    }

    private static List<String> ids(FriendlyByteBuf buffer) {
        return buffer.readCollection(FriendlyByteBuf.limitValue(ArrayList::new, MOST), b -> b.readUtf(LONGEST));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(save);
        buffer.writeUtf(name, LONGEST);
        buffer.writeCollection(symptoms, (b, id) -> b.writeUtf(id, LONGEST));
        buffer.writeCollection(carriers, (b, id) -> b.writeUtf(id, LONGEST));
        buffer.writeBoolean(sudden);
        buffer.writeBoolean(sparesHarmless);
    }

    public void handle(CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null) return;
        if (save) SecondLawStrainMenu.saved(player, this);
        else SecondLawStrainMenu.closed(player);
    }
}
