package net.lukario.circleofinevitability.advancing;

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

    public record Ingredient(Holder<Item> item, int count) {
        static final Codec<Ingredient> CODEC = RecordCodecBuilder.create(i -> i.group(
                Item.CODEC.fieldOf("item").forGetter(Ingredient::item),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Ingredient::count)
        ).apply(i, Ingredient::new));

        public Component label() {
            return Component.literal(count + " ").append(item.value().getDefaultInstance().getHoverName());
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
