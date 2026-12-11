package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.observer;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Figures of fiction: status/Manifest and the Knight, Archer and Fantasy Double built on it.
 * Registered through ObserverGameTests.FUNCTIONS. Run: ./gradlew runGameTestServer -PobserverTests
 * Each test also needs its JSON in data/circle_of_inevitability/test_instance/ (copy observer_phase.json).
 */
final class ObserverManifestGameTests {

    private ObserverManifestGameTests() {}

    /** Called once from ObserverGameTests' static block. */
    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
    }
}
