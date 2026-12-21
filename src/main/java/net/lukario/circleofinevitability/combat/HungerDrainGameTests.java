package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the shared HungerDrain helper (first used by the Chaos Mist's downside 4, so the tests carry
 * its name and run with -PonlyTests=chaos_mist*): saturation first, then food, the fraction as exhaustion, what is
 * missing on an empty stomach, peaceful and creative spared.
 */
public final class HungerDrainGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_hunger_drain_saturation_first", () -> HungerDrainGameTests::saturationFirst);
        FUNCTIONS.register("chaos_mist_hunger_drain_then_food", () -> HungerDrainGameTests::thenFood);
        FUNCTIONS.register("chaos_mist_hunger_drain_fraction", () -> HungerDrainGameTests::fraction);
        FUNCTIONS.register("chaos_mist_hunger_drain_missing", () -> HungerDrainGameTests::missing);
        FUNCTIONS.register("chaos_mist_hunger_drain_spares_creative", () -> HungerDrainGameTests::sparesCreative);
    }
    private HungerDrainGameTests() {}

    private static boolean peaceful(GameTestHelper h) {
        return h.getLevel().getDifficulty() == Difficulty.PEACEFUL;
    }

    private static ServerPlayer fed(GameTestHelper h, String name, int food, float saturation) {
        ServerPlayer p = TestKit.player(h, name);
        p.getFoodData().setFoodLevel(food);
        p.getFoodData().setSaturation(saturation);
        return p;
    }

    /** Saturation goes before a single point of food. */
    private static void saturationFirst(GameTestHelper h) {
        ServerPlayer p = fed(h, "hd-sat", 20, 5);
        double missing = HungerDrain.take(p, 3);
        h.assertTrue(missing == 0, "Nothing missing with a full bar");
        h.assertTrue(TestKit.near(p.getFoodData().getSaturationLevel(), 2), "5 saturation - 3 = 2, got " + p.getFoodData().getSaturationLevel());
        h.assertTrue(p.getFoodData().getFoodLevel() == 20, "Food untouched while saturation lasts");
        h.succeed();
    }

    /** Past saturation, whole points come off the food bar at once. */
    private static void thenFood(GameTestHelper h) {
        ServerPlayer p = fed(h, "hd-food", 20, 2);
        HungerDrain.take(p, 6);
        h.assertTrue(p.getFoodData().getSaturationLevel() <= TestKit.EPS, "Saturation emptied first");
        int want = peaceful(h) ? 20 : 16;
        h.assertTrue(p.getFoodData().getFoodLevel() == want, "6 points: 2 saturation then 4 food -> " + want + ", got " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    /** A fraction of a point is left to vanilla as exhaustion (it lands over the next ticks), not taken as a whole point. */
    private static void fraction(GameTestHelper h) {
        ServerPlayer p = fed(h, "hd-frac", 20, 0);
        double missing = HungerDrain.take(p, 1.5);
        h.assertTrue(missing == 0, "Nothing missing with food left");
        if (!peaceful(h)) h.assertTrue(p.getFoodData().getFoodLevel() == 19, "One whole point now, the half as exhaustion: 19, got " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    /** An empty stomach: what could not be taken comes back, so the caller can make them pay for it. */
    private static void missing(GameTestHelper h) {
        ServerPlayer p = fed(h, "hd-miss", 2, 0);
        double missing = HungerDrain.take(p, 5);
        if (peaceful(h)) {
            h.assertTrue(missing == 0, "Peaceful never starves anyone");
        } else {
            h.assertTrue(TestKit.near(missing, 3), "2 food, 5 asked: 3 missing, got " + missing);
            h.assertTrue(HungerDrain.starving(p), "The food bar is empty now");
            h.assertTrue(TestKit.near(HungerDrain.take(p, .5), .5), "Starving: even a fraction is missing");
        }
        h.succeed();
    }

    /** Creative and spectator players keep their hunger. */
    private static void sparesCreative(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("hd-creative").mode(GameType.CREATIVE).spawn();
        p.getFoodData().setFoodLevel(10);
        p.getFoodData().setSaturation(3);
        h.assertTrue(HungerDrain.take(p, 8) == 0, "Nothing missing for a creative player");
        h.assertTrue(p.getFoodData().getFoodLevel() == 10 && TestKit.near(p.getFoodData().getSaturationLevel(), 3), "Their hunger did not move");
        h.succeed();
    }
}
