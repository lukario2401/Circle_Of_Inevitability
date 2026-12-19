package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Real-server checks for the Wheel of Fortune's core (part 1): registration, awake / dormant, what each face gives at
 * each rate, the roll listeners and the joined wiring. Run with -PonlyTests=wheel_of_fortune (every part's tests).
 */
public final class WheelOfFortuneGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_registered", () -> WheelOfFortuneGameTests::registered);
        FUNCTIONS.register("wheel_of_fortune_awake", () -> WheelOfFortuneGameTests::awake);
        FUNCTIONS.register("wheel_of_fortune_faces", () -> WheelOfFortuneGameTests::faces);
        FUNCTIONS.register("wheel_of_fortune_dormant_rate", () -> WheelOfFortuneGameTests::dormantRate);
        FUNCTIONS.register("wheel_of_fortune_roll_listeners", () -> WheelOfFortuneGameTests::rollListeners);
        FUNCTIONS.register("wheel_of_fortune_joined", () -> WheelOfFortuneGameTests::joined);
    }
    private WheelOfFortuneGameTests() {}

    private static final Uniqueness U = WheelOfFortune.UNIQUENESS;
    private static final double EPS = 1e-6;

    /** A test player holding the die as 'hold', every bar at 0. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, "wheel-of-fortune-test");
        for (FortuneBars.Bar bar : FortuneBars.Bar.values()) FortuneBars.set(p, bar, 0);
        return p;
    }

    /** The item, its shape as a Uniqueness, its drop and the core boon first. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.WHEEL_OF_FORTUNE.get())), "ModItems.WHEEL_OF_FORTUNE is the die");
        h.assertTrue(WheelOfFortune.ID.equals(U.id()), "Its id is 'wheel_of_fortune'");
        h.assertTrue(U.hasNoMeter(), "No meter: its four bars are its meter");
        h.assertTrue(U.answersKeyFromInventory(), "R reaches it from anywhere on you");
        h.assertTrue(U.keyOnly(), "A plain right-click does nothing: only R");
        h.assertTrue(U.ownPowers().size() == 1 && U.ownPowers().getFirst() == WheelOfFortune.WHEEL, "One power on R: Turn the Wheel");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == WheelOfFortune.CORE, "WheelOfFortuneCore is its first boon");
        var drop = BeyonderMobRules.UNIQUENESSES.get(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.snake_of_mercury.SnakeOfMercury.PATHWAY);
        h.assertTrue(drop != null && drop.get() == ModItems.WHEEL_OF_FORTUNE.get(), "Snake Of Mercury bosses drop it");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        h.succeed();
    }

    /** Either hand wakes it; the inventory leaves it dormant; without it, nothing. */
    private static void awake(GameTestHelper h) {
        ServerPlayer main = bearer(h, Hold.HAND);
        h.assertTrue(WheelOfFortune.awake(main) && WheelOfFortune.power(main) == 1f && WheelOfFortune.rate(main) == 1f,
                "Main hand: awake, full power and rate");
        ServerPlayer off = bearer(h, Hold.OFF_HAND);
        h.assertTrue(WheelOfFortune.awake(off) && WheelOfFortune.hand(off) == net.minecraft.world.InteractionHand.OFF_HAND,
                "Off hand: awake too");
        ServerPlayer bag = bearer(h, Hold.INVENTORY);
        h.assertTrue(!WheelOfFortune.awake(bag) && WheelOfFortune.carries(bag) && WheelOfFortune.onPlayer(bag),
                "Inventory: carried but dormant");
        h.assertTrue(WheelOfFortune.power(bag) == .5f && WheelOfFortune.rate(bag) == .25f, "Dormant: half power, quarter rate");
        h.assertTrue(U.potency(bag) == .5f, "The Uniqueness's potency follows power");
        ServerPlayer none = bearer(h, Hold.NONE);
        h.assertTrue(WheelOfFortune.power(none) == 0f && WheelOfFortune.rate(none) == 0f && !WheelOfFortune.carries(none),
                "No die: nothing");
        h.succeed();
    }

    /** Held, each face adds its full gift to the right bar; a 3 adds nothing. */
    private static void faces(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        WheelOfFortune.roll(p, 4, true);
        WheelOfFortune.roll(p, 5, true);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.LUCK) - (WheelOfFortune.LUCK_ON_4 + WheelOfFortune.LUCK_ON_5)) < EPS,
                "4 and 5 fill Luck");
        WheelOfFortune.roll(p, 6, true);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) - WheelOfFortune.FORTUNE_ON_6) < EPS, "6 fills Fortune");
        WheelOfFortune.roll(p, 1, true);
        WheelOfFortune.roll(p, 2, true);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.HEX) - (WheelOfFortune.HEX_ON_1 + WheelOfFortune.HEX_ON_2)) < EPS,
                "1 and 2 fill Hex");
        double luck = FortuneBars.get(p, FortuneBars.Bar.LUCK), hex = FortuneBars.get(p, FortuneBars.Bar.HEX),
                fortune = FortuneBars.get(p, FortuneBars.Bar.FORTUNE);
        h.assertTrue(WheelOfFortune.roll(p, 3, true) == 3, "A 3 is still a roll");
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.LUCK) == luck && FortuneBars.get(p, FortuneBars.Bar.HEX) == hex
                && FortuneBars.get(p, FortuneBars.Bar.FORTUNE) == fortune, "A 3 changes no bar");
        h.assertTrue(WheelOfFortune.gift(3) == null && WheelOfFortune.gift(0) == null && WheelOfFortune.gift(7) == null,
                "Only faces 1, 2, 4, 5 and 6 give anything");
        h.succeed();
    }

    /** Dormant in the inventory: a quarter of each gift. Without a die: no roll at all. */
    private static void dormantRate(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY);
        WheelOfFortune.roll(p, 5, true);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.LUCK) - WheelOfFortune.LUCK_ON_5 * .25) < EPS,
                "In the inventory a 5 gives a quarter of its Luck");
        ServerPlayer none = bearer(h, Hold.NONE);
        h.assertTrue(WheelOfFortune.roll(none, 5, true) == 0 && FortuneBars.get(none, FortuneBars.Bar.LUCK) == 0,
                "No die, no roll");
        h.succeed();
    }

    /** Every roll reaches the listeners with its face and whether it was forced. */
    private static void rollListeners(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        AtomicInteger seen = new AtomicInteger();
        WheelOfFortune.onRoll((player, face, forced) -> {
            if (player == p && forced) seen.set(face);
        });
        int face = WheelOfFortune.roll(p, true);
        h.assertTrue(face >= 1 && face <= 6, "A random roll lands on 1 to 6");
        h.assertTrue(seen.get() == face, "The listener heard the face rolled");
        h.succeed();
    }

    /** The wiring ran when the item loaded. */
    private static void joined(GameTestHelper h) {
        h.assertTrue(WheelOfFortuneWiring.connected(), "WheelOfFortuneWiring.connect() ran");
        h.assertTrue(WheelOfFortune.Hooks.pressR != null, "R has a hook");
        h.succeed();
    }
}
