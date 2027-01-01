package net.lukario.circleofinevitability.item.spirit_forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** What is left in a set of shurikens, and when an empty one is full again (game time; 0 while not reloading). */
public record Quiver(int left, long readyAt) {
    public static final Codec<Quiver> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("left").forGetter(Quiver::left),
            Codec.LONG.optionalFieldOf("ready_at", 0L).forGetter(Quiver::readyAt)).apply(i, Quiver::new));
    public static final StreamCodec<ByteBuf, Quiver> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Quiver::left, ByteBufCodecs.VAR_LONG, Quiver::readyAt, Quiver::new);
}
