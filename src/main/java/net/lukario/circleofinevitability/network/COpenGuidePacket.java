package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.client.AbilityGuideScreen;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityGuide.Note;
import net.lukario.circleofinevitability.menu.AbilityGuide.Notes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Server -> Client: open a Pathway's guide, with what it says to this player alone (AbilityGuide.addNotes). */
public record COpenGuidePacket(String pathway, int sequence, Notes notes) {

    public static COpenGuidePacket of(ServerPlayer player, String pathway) {
        return new COpenGuidePacket(pathway, SoulCore.getSequence(player), AbilityGuide.notes(pathway, player));
    }

    public COpenGuidePacket(FriendlyByteBuf buf) {
        this(buf.readUtf(), buf.readVarInt(), new Notes(
                buf.readMap(FriendlyByteBuf::readUtf, b -> new Note(b.readUtf(), b.readBoolean())),
                buf.readMap(FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf)));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(pathway);
        buf.writeVarInt(sequence);
        buf.writeMap(notes.cards(), FriendlyByteBuf::writeUtf, (b, note) -> {
            b.writeUtf(note.text());
            b.writeBoolean(note.missing());
        });
        buf.writeMap(notes.headlines(), FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeUtf);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) AbilityGuideScreen.open(pathway, sequence, notes);
    }
}
