package net.lukario.circleofinevitability.advancing;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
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

    Map<String, MapCodec<? extends RitualCondition>> TYPES = Map.ofEntries(
            Map.entry("altar_rank", AltarRank.CODEC),
            Map.entry("time", Time.CODEC),
            Map.entry("weather", Weather.CODEC),
            Map.entry("present", Present.CODEC),
            Map.entry("offering", Offering.CODEC),
            Map.entry("signed_long_ago", SignedLongAgo.CODEC),
            Map.entry("coordinates", Coordinates.CODEC),
            Map.entry("visited", Visited.CODEC),
            Map.entry("legends", Legends.CODEC),
            Map.entry("place", Place.CODEC),
            Map.entry("sealed_in", SealedIn.CODEC),
            Map.entry("moon", Moon.CODEC),
            Map.entry("last_death", LastDeath.CODEC),
            Map.entry("characteristic", Characteristic.CODEC),
            Map.entry("done", Done.CODEC),
            Map.entry("now", Now.CODEC));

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
            return RitualAltar.rank(player, table) >= rank;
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

    /** {"type": "signed_long_ago", "days": 10}: a book you signed yourself so many Minecraft days ago, and nobody else has carried. It is taken when the ritual succeeds */
    record SignedLongAgo(int days) implements RitualCondition {
        static final MapCodec<SignedLongAgo> CODEC = Codec.intRange(0, 10000).optionalFieldOf("days", 10).xmap(SignedLongAgo::new, SignedLongAgo::days);
        public String type() { return "signed_long_ago"; }
        private ItemStack book(ServerPlayer player) {
            List<ItemStack> all = new java.util.ArrayList<>(player.getInventory().getNonEquipmentItems());
            all.add(player.getOffhandItem());
            for (ItemStack stack : all) if (Milestones.signedDaysAgo(player, stack) >= days) return stack;
            return ItemStack.EMPTY;
        }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return !book(player).isEmpty(); }
        public Component text() { return say("signed_long_ago", days); }
        @Override public void spend(ServerPlayer player) {
            book(player).shrink(1);
            player.getInventory().setChanged();
        }
    }

    /** {"type": "coordinates", "block": "minecraft:lodestone", "count": 4, "apart": 500}: blocks you have placed yourself and that still stand, that far from each other */
    record Coordinates(Holder<Block> block, int count, int apart) implements RitualCondition {
        static final MapCodec<Coordinates> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.BLOCK.holderByNameCodec().optionalFieldOf("block", Blocks.LODESTONE.builtInRegistryHolder()).forGetter(Coordinates::block),
                Codec.intRange(1, 16).optionalFieldOf("count", 4).forGetter(Coordinates::count),
                Codec.intRange(0, 100000).optionalFieldOf("apart", 500).forGetter(Coordinates::apart)
        ).apply(i, Coordinates::new));
        public String type() { return "coordinates"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return Milestones.farApart(Milestones.standing(player, Milestones.PLACED, at -> at.level().getBlockState(at.pos()).is(block)), apart) >= count;
        }
        public Component text() { return say("coordinates", count, block.value().getName(), apart); }
    }

    /** {"type": "visited", "structures": ["minecraft:end_city"]}: stood in each of them since the last potion */
    record Visited(List<Identifier> structures) implements RitualCondition {
        static final MapCodec<Visited> CODEC = Identifier.CODEC.listOf(1, 32).fieldOf("structures").xmap(Visited::new, Visited::structures);
        public String type() { return "visited"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return structures.stream().allMatch(one -> Milestones.visited(player, one.toString())); }
        public Component text() {
            List<String> names = structures.stream().map(one -> one.getPath().replace('_', ' ')).toList();
            return say("visited", String.join(", ", names));
        }
    }

    /** {"type": "legends", "count": 9, "apart": 200, "dimensions": ["minecraft:the_nether"]}: books you signed, on lecterns there */
    record Legends(int count, int apart, List<ResourceKey<Level>> dimensions) implements RitualCondition {
        static final MapCodec<Legends> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 16).optionalFieldOf("count", 9).forGetter(Legends::count),
                Codec.intRange(0, 100000).optionalFieldOf("apart", 200).forGetter(Legends::apart),
                ResourceKey.codec(Registries.DIMENSION).listOf().optionalFieldOf("dimensions", List.of()).forGetter(Legends::dimensions)
        ).apply(i, Legends::new));
        public String type() { return "legends"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return Milestones.farApart(Milestones.standing(player, Milestones.BOOKS, at -> (dimensions.isEmpty() || dimensions.contains(at.level().dimension())) && Milestones.isYourBook(player, at.level(), at.pos())), apart) >= count;
        }
        public Component text() { return say("legends", count, dimensions.isEmpty() ? "any world" : String.join(" / ", dimensions.stream().map(one -> one.identifier().getPath().replace('_', ' ')).toList()), apart); }
    }

    /** {"type": "place", "dimension": "minecraft:the_end", "from_middle": 1500, "lit_beacon": 16}: far enough from 0, 0 there, and a lit beacon within so many blocks (0: none needed) */
    record Place(ResourceKey<Level> dimension, int fromMiddle, int litBeacon) implements RitualCondition {
        static final MapCodec<Place> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(Place::dimension),
                Codec.intRange(0, 30000000).optionalFieldOf("from_middle", 0).forGetter(Place::fromMiddle),
                Codec.intRange(0, 32).optionalFieldOf("lit_beacon", 0).forGetter(Place::litBeacon)
        ).apply(i, Place::new));
        public String type() { return "place"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return player.level().dimension() == dimension && player.position().horizontalDistance() >= fromMiddle && (litBeacon == 0 || BlockPos.findClosestMatch(player.blockPosition(), litBeacon, litBeacon,
                    pos -> player.level().getBlockEntity(pos) instanceof BeaconBlockEntity beacon && !beacon.getBeamSections().isEmpty()).isPresent());
        }
        public Component text() { return say(litBeacon == 0 ? "place" : "place.beacon", dimension.identifier().getPath().replace('_', ' '), fromMiddle, litBeacon); }
    }

    /** {"type": "sealed_in", "blocks": ["minecraft:obsidian"], "most": 6000}: a closed box of these round you, with no more room than that */
    record SealedIn(List<Holder<Block>> blocks, int most) implements RitualCondition {
        static final MapCodec<SealedIn> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.BLOCK.holderByNameCodec().listOf(1, 16).fieldOf("blocks").forGetter(SealedIn::blocks),
                Codec.intRange(1, 32768).optionalFieldOf("most", 6000).forGetter(SealedIn::most)
        ).apply(i, SealedIn::new));
        public String type() { return "sealed_in"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            Set<BlockPos> room = new HashSet<>(Set.of(player.blockPosition()));
            ArrayDeque<BlockPos> next = new ArrayDeque<>(room);
            while (!next.isEmpty()) {
                BlockPos at = next.poll();
                for (Direction way : Direction.values()) {
                    BlockPos to = at.relative(way);
                    if (room.contains(to) || blocks.stream().anyMatch(player.level().getBlockState(to)::is)) continue;
                    if (room.size() >= most || !player.level().isInWorldBounds(to)) return false;
                    room.add(to);
                    next.add(to);
                }
            }
            return true;
        }
        public Component text() { return say("sealed_in", blocks.getFirst().value().getName()); }
    }

    /** {"type": "moon"}: a night with a full moon */
    record Moon() implements RitualCondition {
        static final MapCodec<Moon> CODEC = MapCodec.unit(new Moon());
        public String type() { return "moon"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return Spells.isFullMoonNight(player.level()); }
        public Component text() { return say("moon"); }
    }

    /** {"type": "last_death", "radius": 8, "or_biome": "minecraft:soul_sand_valley"}: where you last died; whoever never died stands in that biome instead */
    record LastDeath(int radius, ResourceKey<Biome> orBiome) implements RitualCondition {
        static final MapCodec<LastDeath> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, 128).optionalFieldOf("radius", 8).forGetter(LastDeath::radius),
                ResourceKey.codec(Registries.BIOME).optionalFieldOf("or_biome", Biomes.SOUL_SAND_VALLEY).forGetter(LastDeath::orBiome)
        ).apply(i, LastDeath::new));
        public String type() { return "last_death"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) {
            return player.getLastDeathLocation().map(at -> at.dimension() == player.level().dimension() && at.pos().distToCenterSqr(player.position()) <= radius * radius)
                    .orElseGet(() -> player.level().getBiome(player.blockPosition()).is(orBiome));
        }
        public Component text() { return say("last_death", radius, orBiome.identifier().getPath().replace('_', ' ')); }
    }

    /**
     * {"type": "characteristic", "pathways": ["Sun", "Death"], "most": 5}: one Beyonder characteristic of one of these Pathways, of any Sequence. Up to 'most'
     * of the same Pathway are taken; the one you carry most of is chosen. Code that wants to know which: Characteristic.addListener.
     */
    record Characteristic(List<String> pathways, int most) implements RitualCondition {
        static final MapCodec<Characteristic> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                PathwayFiles.PATHWAY.listOf(1, 64).fieldOf("pathways").forGetter(Characteristic::pathways),
                Codec.intRange(1, 64).optionalFieldOf("most", 1).forGetter(Characteristic::most)
        ).apply(i, Characteristic::new));

        /** Told what was offered, before the player is a Sequence further. */
        public interface Listener { void offered(ServerPlayer player, String pathway, int count); }
        static final List<Listener> LISTENERS = new java.util.ArrayList<>();
        public static void addListener(Listener listener) { LISTENERS.add(listener); }

        private static boolean is(ItemStack stack, String pathway) { return stack.get(ModDataComponents.CHARACTERISTIC.get()) instanceof BeyonderCharacteristic one && one.pathway().equals(pathway); }

        private static List<ItemStack> of(ServerPlayer player, String pathway) {
            List<ItemStack> all = new java.util.ArrayList<>(player.getInventory().getNonEquipmentItems());
            all.add(player.getOffhandItem());
            all.removeIf(stack -> !is(stack, pathway));
            return all;
        }

        private static int count(ServerPlayer player, String pathway) { return of(player, pathway).stream().mapToInt(ItemStack::getCount).sum(); }

        private @Nullable String offered(ServerPlayer player) {
            String best = null;
            for (String one : pathways) if (count(player, one) > (best == null ? 0 : count(player, best))) best = one;
            return best;
        }

        public String type() { return "characteristic"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return offered(player) != null; }
        public Component text() { return say(most > 1 ? "characteristic.most" : "characteristic", String.join(", ", pathways), most); }
        @Override public void spend(ServerPlayer player) {
            String pathway = offered(player);
            if (pathway == null) return;
            int left = most;
            for (ItemStack stack : of(player, pathway)) {
                int takes = Math.min(left, stack.getCount());
                stack.shrink(takes);
                left -= takes;
            }
            player.getInventory().setChanged();
            for (Listener listener : LISTENERS) listener.offered(player, pathway, most - left);
        }
    }

    /** {"type": "done", "deed": "my_deed", "text": "You have ..."}: the code has said Milestones.done(player, "my_deed") since the last potion */
    record Done(String deed, String says) implements RitualCondition {
        static final MapCodec<Done> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("deed").forGetter(Done::deed), Codec.STRING.fieldOf("text").forGetter(Done::says)).apply(i, Done::new));
        public String type() { return "done"; }
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return Milestones.has(player, deed); }
        public Component text() { return Component.literal(says); }
    }

    /** {"type": "now", "what": "god_asleep"}: something only the code of a Pathway can tell. It registers the name once: Now.register("god_asleep", (player, table) -> ..., () -> text) */
    record Now(String what) implements RitualCondition {
        public interface Test { boolean isMet(ServerPlayer player, @Nullable BlockPos table); }
        private record Entry(Test test, java.util.function.Supplier<Component> text) {}
        private static final Map<String, Entry> ALL = new java.util.concurrent.ConcurrentHashMap<>();
        static final MapCodec<Now> CODEC = Codec.STRING.fieldOf("what").xmap(Now::new, Now::what);

        public static void register(String what, Test test, java.util.function.Supplier<Component> text) { ALL.put(what, new Entry(test, text)); }

        public String type() { return "now"; }
        /** A name nobody has registered is never met: its text says so. */
        public boolean isMet(ServerPlayer player, @Nullable BlockPos table) { return ALL.containsKey(what) && ALL.get(what).test.isMet(player, table); }
        public Component text() { return ALL.containsKey(what) ? ALL.get(what).text.get() : Component.literal("Nobody has registered \"" + what + "\""); }
    }
}
