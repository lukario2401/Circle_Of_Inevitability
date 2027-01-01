package net.lukario.circleofinevitability.item.spirit_forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.PathwayNames;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

/**
 * What one forged spirit weapon is: the data component "forged_weapon" on its stack (ModDataComponents.FORGED_WEAPON).
 * Make one with SpiritWeapons.make; read it with SpiritWeapons.of(stack).
 *
 * @param type     WeaponType id
 * @param sequence of its ingot, 9 (weakest) .. 0
 * @param temper   the Beyonder Characteristic it was quenched with, if any
 * @param maker    who forged it, "" when nobody did
 * @param name     the name a masterwork was given, "" when none
 * @param awake    drains its holder and hits much harder
 */
public record ForgedWeapon(WeaponType type, int sequence, Quality quality, Optional<Temper> temper, Hilt hilt,
                           String maker, String name, boolean awake) {

    /** The Pathway (exact name, as in SequenceCommands.PATHWAYS) and Sequence of the Characteristic in it. */
    public record Temper(String pathway, int sequence) {
        public static final Codec<Temper> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.xmap(PathwayNames::current, name -> name).fieldOf("pathway").forGetter(Temper::pathway),
                Codec.intRange(0, 9).fieldOf("sequence").forGetter(Temper::sequence)
        ).apply(instance, Temper::new));
    }

    private static WeaponType typeOf(String id) {
        WeaponType type = WeaponType.byId(id);
        return type == null ? WeaponType.SWORD : type;
    }

    public static final Codec<ForgedWeapon> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(ForgedWeapon::typeOf, WeaponType::id).fieldOf("type").forGetter(ForgedWeapon::type),
            Codec.intRange(0, 9).fieldOf("sequence").forGetter(ForgedWeapon::sequence),
            Codec.STRING.xmap(Quality::byId, Quality::id).optionalFieldOf("quality", Quality.SOUND).forGetter(ForgedWeapon::quality),
            Temper.CODEC.optionalFieldOf("temper").forGetter(ForgedWeapon::temper),
            Codec.STRING.xmap(Hilt::byId, Hilt::id).optionalFieldOf("hilt", Hilt.LEATHER).forGetter(ForgedWeapon::hilt),
            Codec.STRING.optionalFieldOf("maker", "").forGetter(ForgedWeapon::maker),
            Codec.STRING.optionalFieldOf("name", "").forGetter(ForgedWeapon::name),
            Codec.BOOL.optionalFieldOf("awake", false).forGetter(ForgedWeapon::awake)
    ).apply(instance, ForgedWeapon::new));

    public static final StreamCodec<FriendlyByteBuf, ForgedWeapon> STREAM_CODEC = StreamCodec.of((buf, weapon) -> {
        buf.writeUtf(weapon.type.id());
        buf.writeVarInt(weapon.sequence);
        buf.writeUtf(weapon.quality.id());
        buf.writeBoolean(weapon.temper.isPresent());
        if (weapon.temper.isPresent()) {
            buf.writeUtf(weapon.temper.get().pathway());
            buf.writeVarInt(weapon.temper.get().sequence());
        }
        buf.writeUtf(weapon.hilt.id());
        buf.writeUtf(weapon.maker);
        buf.writeUtf(weapon.name);
        buf.writeBoolean(weapon.awake);
    }, buf -> new ForgedWeapon(typeOf(buf.readUtf()), buf.readVarInt(), Quality.byId(buf.readUtf()),
            buf.readBoolean() ? Optional.of(new Temper(buf.readUtf(), buf.readVarInt())) : Optional.empty(),
            Hilt.byId(buf.readUtf()), buf.readUtf(), buf.readUtf(), buf.readBoolean()));

    public IngotTier tier() { return IngotTier.of(sequence); }
    public boolean is(WeaponType other) { return type == other; }
    public ForgedWeapon withAwake(boolean now) { return new ForgedWeapon(type, sequence, quality, temper, hilt, maker, name, now); }
    public ForgedWeapon withName(String given) { return new ForgedWeapon(type, sequence, quality, temper, hilt, maker, given, awake); }
}
