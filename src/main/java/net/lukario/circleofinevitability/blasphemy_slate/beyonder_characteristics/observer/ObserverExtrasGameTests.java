package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * The Painting World's spirituality bonus and the Painted Face's hidden name (status/HiddenName).
 * Registered through ObserverGameTests.FUNCTIONS. Run: ./gradlew runGameTestServer -PobserverTests
 * Each test also needs its JSON in data/circle_of_inevitability/test_instance/ (copy observer_phase.json).
 */
final class ObserverExtrasGameTests {

    private ObserverExtrasGameTests() {}

    /** Called once from ObserverGameTests' static block. */
    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
    }
}
