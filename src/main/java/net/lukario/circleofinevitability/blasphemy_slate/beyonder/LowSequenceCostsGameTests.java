package net.lukario.circleofinevitability.blasphemy_slate.beyonder;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Every Sequence 9 and 8 ability must be payable from its own Sequence's pool, also after the pools are rebalanced. */
public final class LowSequenceCostsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("low_sequence_costs", () -> LowSequenceCostsGameTests::costsFitThePools);
    }

    private LowSequenceCostsGameTests() {}

    private static void costsFitThePools(GameTestHelper h) {
        h.assertTrue(LowSequenceCosts.SEQ9_NORMAL * 4 <= Beyonder.maxSpirituality(9), "Four usual casts at Sequence 9");
        h.assertTrue(LowSequenceCosts.SEQ9_GREAT <= Beyonder.maxSpirituality(9), "The strongest fits Sequence 9");
        h.assertTrue(LowSequenceCosts.SEQ8_NORMAL * 4 <= Beyonder.maxSpirituality(8), "Four usual casts at Sequence 8");
        h.assertTrue(LowSequenceCosts.SEQ8_GREAT <= Beyonder.maxSpirituality(8), "The strongest fits Sequence 8");

        h.assertTrue(!PathwayAbilities.ALL.isEmpty(), "The abilities are listed");
        List<String> tooDear = new ArrayList<>();
        int checked = 0;
        for (AbilityWheel wheel : AbilityWheel.registered()) {
            for (AbilityWheel.Entry entry : wheel.entries()) {
                if (entry.sequence() < 8 || entry.sequence() > 9) continue;
                checked++;
                if (entry.cost() * 2 > Beyonder.maxSpirituality(entry.sequence())) {
                    tooDear.add(wheel.id() + "/" + entry.key() + " (" + entry.cost() + ")");
                }
            }
        }
        h.assertTrue(checked > 0, "There are Sequence 9 and 8 wheel entries");
        h.assertTrue(tooDear.isEmpty(), "Cost more than half of their own pool: " + tooDear);
        h.succeed();
    }
}
