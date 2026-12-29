package net.lukario.circleofinevitability.advancing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.ritual.RitualAltar;
import net.lukario.circleofinevitability.ritual.RitualDeity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One condition in a ritual file, or in the "while" of an acting rule. Its "type" is a key of {@link #TYPES}.
 *
 * <p>A new kind: a record like the ones below, one line in TYPES, and its text in en_us.json. Every file can then use it.
 */
public interface RitualCondition {

    Map<String, MapCodec<? extends RitualCondition>> TYPES = Map.of(
            "altar_rank", AltarRank.CODEC,
            "time", Time.CODEC,
            "weather", Weather.CODEC,
            "present", Present.CODEC,
            "offering", Offering.CODEC);

    Codec<RitualCondition> CODEC = Codec.STRING.validate(type -> TYPES.containsKey(type) ? DataResult.success(type)
            : DataResult.error(() -> "Unknown condition \"" + type + "\", use one of " + TYPES.keySet()))
            .dispatch("type", RitualCondition::type, TYPES::get);

    /** Its key in TYPES. */
    String type();

    /** 'table' is the Ritual Table of the rite, null when there is none near (always null for acting). */
    boolean isMet(ServerPlayer player, @Nullable BlockPos table);

    /** What the player is told to do. */
    Component text();

    /** Takes what the condition costs, once everything is met. */
    default void spend(ServerPlayer player) {}

    private static MutableComponent say(String key, Object... args) {
        return Component.translatable("ritual_condition.circle_of_inevitability." + key, args);
    }

    /** {"type": "altar_rank", "rank": 1 to 3} (docs/RITUAL_TABLE.md) */
    record AltarRank(int rank) implements RitualCondition {
        static final MapCodec<AltarRank> CODEC = Codec.intRange(1, 3).fieldOf("rank").xmap(AltarRank::new, AltarRank::rank);
        public String type() { return "altar_rank"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return table != null && RitualAltar.inspect(player.level(), table).rank() >= rank;
        }
        public Component text() { return say("altar_rank", rank); }
    }

    /** {"type": "time", "is": "night" or "day"} */
    record Time(When is) implements RitualCondition {
        enum When implements StringRepresentable {
            NIGHT, DAY;
            public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        }
        static final MapCodec<Time> CODEC = StringRepresentable.fromEnum(When::values).fieldOf("is").xmap(Time::new, Time::is);
        public String type() { return "time"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return is == When.NIGHT ? player.level().isDarkOutside() : player.level().isBrightOutside();
        }
        public Component text() { return say("time." + is.getSerializedName()); }
    }

    /** {"type": "weather", "is": "clear", "rain" or "thunder"} (a thunderstorm is rain too) */
    record Weather(Sky is) implements RitualCondition {
        enum Sky implements StringRepresentable {
            CLEAR, RAIN, THUNDER;
            public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        }
        static final MapCodec<Weather> CODEC = StringRepresentable.fromEnum(Sky::values).fieldOf("is").xmap(Weather::new, Weather::is);
        public String type() { return "weather"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return switch (is) {
                case CLEAR -> !player.level().isRaining();
                case RAIN -> player.level().isRaining();
                case THUNDER -> player.level().isThundering();
            };
        }
        public Component text() { return say("weather." + is.getSerializedName()); }
    }

    /** {"type": "present", "entities": ["minecraft:villager"], "count": 5, "radius": 16}: that many alive around the table */
    record Present(List<EntityType<?>> entities, int count, int radius) implements RitualCondition {
        static final MapCodec<Present> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                EntityType.CODEC.listOf(1, 64).fieldOf("entities").forGetter(Present::entities),
                Codec.intRange(1, 100).optionalFieldOf("count", 1).forGetter(Present::count),
                Codec.intRange(1, 64).optionalFieldOf("radius", 16).forGetter(Present::radius)
        ).apply(i, Present::new));
        public String type() { return "present"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            BlockPos center = table == null ? player.blockPosition() : table;
            return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(radius),
                    one -> one != player && one.isAlive() && entities.contains(one.getType())).size() >= count;
        }
        public Component text() {
            MutableComponent names = Component.empty();
            for (int n = 0; n < entities.size(); n++) {
                if (n > 0) names.append(" / ");
                names.append(entities.get(n).getDescription());
            }
            return say("present", count, names, radius);
        }
    }

    /** {"type": "offering", "item": "minecraft:gold_ingot", "count": 8}: taken out of the inventory when the ritual succeeds */
    record Offering(Holder<Item> item, int count) implements RitualCondition {
        static final MapCodec<Offering> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Item.CODEC.fieldOf("item").forGetter(Offering::item),
                Codec.intRange(1, 2304).optionalFieldOf("count", 1).forGetter(Offering::count)
        ).apply(i, Offering::new));
        public String type() { return "offering"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return RitualDeity.stock(player, item) >= count; }
        public Component text() { return say("offering", count, item.value().getDefaultInstance().getHoverName()); }
        @Override public void spend(ServerPlayer player) { RitualDeity.pay(player, item, count); }
    }
}
