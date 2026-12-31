package net.lukario.circleofinevitability.advancing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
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
     * "item" is one item, a list of items or a "#tag": any of them will do. "different": no two of the same kind. "name" is what the player reads
     * when it is not one item ("mob head of any kind").
     */
    public record Ingredient(HolderSet<Item> item, int count, boolean different, String name) {
        static final Codec<Ingredient> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryCodecs.homogeneousList(Registries.ITEM).fieldOf("item").forGetter(Ingredient::item),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Ingredient::count),
                Codec.BOOL.optionalFieldOf("different", false).forGetter(Ingredient::different),
                Codec.STRING.optionalFieldOf("name", "").forGetter(Ingredient::name)
        ).apply(i, Ingredient::new));

        public boolean is(ItemStack stack) { return !stack.isEmpty() && item.contains(stack.typeHolder()); }

        /** How many of these stacks count toward it. */
        public int in(List<ItemStack> stacks) {
            if (different) return (int) stacks.stream().filter(this::is).map(ItemStack::getItem).distinct().count();
            return stacks.stream().filter(this::is).mapToInt(ItemStack::getCount).sum();
        }

        public Component label() {
            MutableComponent text = Component.literal(count + (different ? " different " : " "));
            if (!name.isEmpty()) return text.append(name);
            for (int n = 0; n < item.size(); n++) text.append(n > 0 ? " / " : "").append(item.get(n).value().getDefaultInstance().getHoverName());
            return text;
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
