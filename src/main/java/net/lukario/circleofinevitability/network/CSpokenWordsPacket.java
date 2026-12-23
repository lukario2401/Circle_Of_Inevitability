package net.lukario.circleofinevitability.network;

import net.lukario.circleofinevitability.client.ClientSpokenWords;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Server -> Client: words appear over this entity's head, or over 'at' when it is NOBODY or not known to this client.
 * Don't send it yourself: use combat/SpokenWords.
 */
public record CSpokenWordsPacket(int entityId, Vec3 at, String words, int rgb, int ticks, float size) {

    /** The entity id of words that nobody says. */
    public static final int NOBODY = -1;

    public CSpokenWordsPacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
                buffer.readUtf(SpokenWords.MAX_LENGTH), buffer.readInt(), buffer.readVarInt(), buffer.readFloat());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeDouble(at.x);
        buffer.writeDouble(at.y);
        buffer.writeDouble(at.z);
        buffer.writeUtf(words, SpokenWords.MAX_LENGTH);
        buffer.writeInt(rgb);
        buffer.writeVarInt(ticks);
        buffer.writeFloat(size);
    }

    public void handle(CustomPayloadEvent.Context context) {
        if (FMLEnvironment.dist.isClient()) ClientSpokenWords.say(entityId, at, words, rgb, ticks, size);
    }
}
