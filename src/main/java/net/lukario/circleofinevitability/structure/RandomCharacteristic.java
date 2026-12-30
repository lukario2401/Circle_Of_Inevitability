package net.lukario.circleofinevitability.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Map;

/**
 * Loot function: makes the item a Beyonder Characteristic of a random Pathway.
 *   { "function": "circle_of_inevitability:random_characteristic", "sequences": { "9": 60, "8": 40 } }     Sequence: weight
 *   "pathways": ["Fool", "Door"]                                                                          only these (any, if left out)
 */
public final class RandomCharacteristic extends LootItemConditionalFunction {

    private static final Codec<Integer> SEQUENCE = Codec.STRING.xmap(Integer::parseInt, String::valueOf);

    public static final MapCodec<RandomCharacteristic> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
            Codec.unboundedMap(SEQUENCE, Codec.INT).fieldOf("sequences").forGetter(f -> f.sequences),
            Codec.STRING.listOf().optionalFieldOf("pathways", List.of()).forGetter(f -> f.pathways)
    )).apply(i, RandomCharacteristic::new));

    private final Map<Integer, Integer> sequences;
    private final List<String> pathways;

    private RandomCharacteristic(List<LootItemCondition> conditions, Map<Integer, Integer> sequences, List<String> pathways) {
        super(conditions);
        this.sequences = sequences;
        this.pathways = pathways;
    }

    @Override
    public MapCodec<RandomCharacteristic> codec() {
        return CODEC;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return roll(sequences, pathways, context.getRandom());
    }

    /** One of these Sequences by weight, of one of these Pathways (empty: of any). */
    static ItemStack roll(Map<Integer, Integer> sequences, List<String> pathways, RandomSource random) {
        List<String> from = pathways.isEmpty() ? SequenceCommands.PATHWAYS : pathways;
        Map.Entry<Integer, Integer> sequence = Weighted.pick(sequences.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList(), Map.Entry::getValue, random::nextInt);
        return BeyonderCharacteristicItem.of(from.get(random.nextInt(from.size())), sequence == null ? Beyonder.WEAKEST_SEQUENCE : sequence.getKey());
    }
}
