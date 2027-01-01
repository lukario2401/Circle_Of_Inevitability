package net.lukario.circleofinevitability.item.spirit_forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * The piece on its way through the four steps, with its scores (0 to 100, -1: not done yet). Spirit Forge, part 4 owns it: STUB
 * (its data component and item are part 4's to add).
 */
public record Billet(String type, int sequence, int smelt, int hammer, int quench, int awaken, Optional<ForgedWeapon.Temper> temper, String maker) {
    public static final Codec<Billet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("type", "").forGetter(Billet::type),
            Codec.intRange(0, 9).fieldOf("sequence").forGetter(Billet::sequence),
            Codec.INT.optionalFieldOf("smelt", -1).forGetter(Billet::smelt),
            Codec.INT.optionalFieldOf("hammer", -1).forGetter(Billet::hammer),
            Codec.INT.optionalFieldOf("quench", -1).forGetter(Billet::quench),
            Codec.INT.optionalFieldOf("awaken", -1).forGetter(Billet::awaken),
            ForgedWeapon.Temper.CODEC.optionalFieldOf("temper").forGetter(Billet::temper),
            Codec.STRING.optionalFieldOf("maker", "").forGetter(Billet::maker)
    ).apply(instance, Billet::new));
}
