package net.lukario.circleofinevitability.advancing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.ritual.RitualTableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The ritual a potion has to be drunk in: a file in data/NAMESPACE/circle_of_inevitability/advancement_ritual/. A Sequence with
 * no file needs none. A Pathway's own file with an empty "conditions" frees it from the shared ritual.
 */
public record AdvancementRitual(String pathway, int sequence, List<RitualCondition> conditions) implements PathwayFiles.ForSequence {
    public static final ResourceKey<Registry<AdvancementRitual>> REGISTRY = PathwayFiles.registry("advancement_ritual");

    /** How near the Ritual Table has to be, in blocks: to the sides, and up or down. */
    public static final int REACH = 8, REACH_UP = 4;

    public static final Codec<AdvancementRitual> CODEC = RecordCodecBuilder.create(i -> i.group(
            PathwayFiles.PATHWAY.optionalFieldOf("pathway", PathwayFiles.EVERY).forGetter(AdvancementRitual::pathway),
            PathwayFiles.TARGET.fieldOf("sequence").forGetter(AdvancementRitual::sequence),
            RitualCondition.CODEC.listOf().fieldOf("conditions").forGetter(AdvancementRitual::conditions)
    ).apply(i, AdvancementRitual::new));

    public static @Nullable AdvancementRitual find(ServerLevel level, String pathway, int sequence) {
        return PathwayFiles.pick(level.registryAccess().lookupOrThrow(REGISTRY).stream(), pathway, sequence);
    }

    /** The nearest Ritual Table in reach, or null. */
    public static @Nullable BlockPos table(ServerPlayer player) {
        return BlockPos.findClosestMatch(player.blockPosition(), REACH, REACH_UP,
                pos -> player.level().getBlockState(pos).is(RitualTableBlock.TABLE.get())).orElse(null);
    }
}
