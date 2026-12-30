package net.lukario.circleofinevitability.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Something the informant of a gathering knows: a file in data/NAMESPACE/circle_of_inevitability/rumor/.
 *   { "name": {"translate": "..."}, "text": {"translate": "..."}, "structures": ["circle_of_inevitability:catacombs_of_trier"] }
 * The paper that carries it is RumorItem. To sell it, add a trade to villager_trade/gathering/ (docs/STRUCTURES.md).
 *
 * @param structures  where it leads: the nearest of these. Structure ids, or tags with a '#'
 */
public record Rumor(Component name, Component text, List<String> structures) {

    public static final ResourceKey<Registry<Rumor>> REGISTRY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "rumor"));

    public static final Codec<Rumor> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(Rumor::name),
            ComponentSerialization.CODEC.fieldOf("text").forGetter(Rumor::text),
            Codec.STRING.listOf().fieldOf("structures").forGetter(Rumor::structures)
    ).apply(i, Rumor::new));

    /** The one a paper carries, or a random one for a blank paper. Null: there is no such rumor. */
    static @Nullable Rumor of(ServerLevel level, ItemStack paper) {
        Registry<Rumor> all = level.registryAccess().lookupOrThrow(REGISTRY);
        Identifier id = paper.get(net.lukario.circleofinevitability.item.ModDataComponents.RUMOR.get());
        if (id != null) return all.getValue(id);
        return all.getRandom(level.getRandom()).map(Holder.Reference::value).orElse(null);
    }
}
