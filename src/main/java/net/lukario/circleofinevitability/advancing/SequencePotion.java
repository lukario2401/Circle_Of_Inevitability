package net.lukario.circleofinevitability.advancing;

import java.util.Optional;
import java.util.Collection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The recipe of one Sequence potion: a file in data/NAMESPACE/circle_of_inevitability/sequence_potion/. The Beyonder
 * Characteristic of that Sequence is always the main ingredient and is not written down.
 */
public record SequencePotion(String pathway, int sequence, List<Ingredient> ingredients) implements PathwayFiles.ForSequence {
    public static final ResourceKey<Registry<SequencePotion>> REGISTRY = PathwayFiles.registry("sequence_potion");

    /**
     * {"item": "minecraft:bone", "count": 3}, or anything of a kind: {"tag": "minecraft:skulls"}. With "different": true each one has to be another
     * item of that kind: {"tag": "minecraft:decorated_pot_sherds", "count": 4, "different": true}. "name" is what the player is told to look for.
     */
    public record Ingredient(Optional<Holder<Item>> item, Optional<TagKey<Item>> tag, int count, boolean different, String name) {
        static final Codec<Ingredient> CODEC = RecordCodecBuilder.<Ingredient>create(i -> i.group(
                Item.CODEC.optionalFieldOf("item").forGetter(Ingredient::item),
                TagKey.codec(Registries.ITEM).optionalFieldOf("tag").forGetter(Ingredient::tag),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Ingredient::count),
                Codec.BOOL.optionalFieldOf("different", false).forGetter(Ingredient::different),
                Codec.STRING.optionalFieldOf("name", "").forGetter(Ingredient::name)
        ).apply(i, Ingredient::new)).validate(one -> one.item.isPresent() != one.tag.isPresent() ? DataResult.success(one) : DataResult.error(() -> "An ingredient is either an \"item\" or a \"tag\""));

        public boolean is(ItemStack stack) { return item.isPresent() ? stack.is(item.get()) : tag.isPresent() && stack.is(tag.get()); }

        /** Whether all of it lies there. */
        public boolean isIn(Collection<ItemStack> stacks) {
            return (different ? stacks.stream().filter(this::is).map(ItemStack::getItem).distinct().count() : stacks.stream().filter(this::is).mapToInt(ItemStack::getCount).sum()) >= count;
        }

        public Component label() {
            if (item.isPresent() && name.isEmpty()) return Component.literal(count + " ").append(item.get().value().getDefaultInstance().getHoverName());
            return Component.literal(count + " " + (different ? "different " : "") + (name.isEmpty() ? tag.map(one -> one.location().getPath().replace('_', ' ')).orElse("") : name));
        }
    }

    public static final Codec<SequencePotion> CODEC = RecordCodecBuilder.create(i -> i.group(
            PathwayFiles.PATHWAY.optionalFieldOf("pathway", PathwayFiles.EVERY).forGetter(SequencePotion::pathway),
            PathwayFiles.TARGET.fieldOf("sequence").forGetter(SequencePotion::sequence),
            Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(SequencePotion::ingredients)
    ).apply(i, SequencePotion::new));

    public static @Nullable SequencePotion find(ServerLevel level, String pathway, int sequence) {
        return PathwayFiles.pick(level.registryAccess().lookupOrThrow(REGISTRY).stream(), pathway, sequence);
    }

    /** "4 Amethyst Shard, 2 Spider Eye" */
    public Component ingredientList() {
        MutableComponent text = Component.empty();
        for (int n = 0; n < ingredients.size(); n++) {
            if (n > 0) text.append(", ");
            text.append(ingredients.get(n).label());
        }
        return text;
    }
}
