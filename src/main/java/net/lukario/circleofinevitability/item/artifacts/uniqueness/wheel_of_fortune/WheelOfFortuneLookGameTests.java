package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for how the die looks (WheelOfFortuneLook, part 7): it keeps the Luck and Hex it shows and its
 * two colours on the stack, rounded to steps of 10 and kept within 0..200, leaves the stack alone when nothing changed
 * and other items alone; Luck turns it gold, Hex a darker violet; and a player's dice (held or carried) take their bars'
 * colour, at once after a roll. Named wheel_of_fortune_*, run with -PonlyTests=wheel_of_fortune; each has a
 * test_instance JSON named after it. The model's geometry and motion are checked without the game by
 * tools/tests/WheelOfFortuneDieTest.
 */
public final class WheelOfFortuneLookGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_look_paint", () -> WheelOfFortuneLookGameTests::paint);
        FUNCTIONS.register("wheel_of_fortune_look_colours", () -> WheelOfFortuneLookGameTests::colours);
        FUNCTIONS.register("wheel_of_fortune_look_follows_bars", () -> WheelOfFortuneLookGameTests::followsBars);
    }

    private WheelOfFortuneLookGameTests() {}

    private static ItemStack die() {
        return new ItemStack(ModItems.WHEEL_OF_FORTUNE.get());
    }

    /** The stack keeps what it shows, rounded and kept in range; painting the same again changes nothing. */
    private static void paint(GameTestHelper h) {
        ItemStack die = die();
        h.assertTrue(WheelOfFortuneLook.isDie(die) && !WheelOfFortuneLook.isDie(new ItemStack(Items.BONE))
                && !WheelOfFortuneLook.isDie(ItemStack.EMPTY), "Only the die is the die");
        h.assertTrue(WheelOfFortuneLook.luck(die) == 0 && WheelOfFortuneLook.hex(die) == 0
                && WheelOfFortuneLook.shownBody(die) == WheelOfFortuneLook.IVORY
                && WheelOfFortuneLook.shownPips(die) == WheelOfFortuneLook.PIP_PLAIN, "A new die is plain ivory");

        WheelOfFortuneLook.paint(die, 37, 12);
        h.assertTrue(WheelOfFortuneLook.luck(die) == 40 && WheelOfFortuneLook.hex(die) == 10,
                "It shows the bars rounded to steps of " + WheelOfFortuneLook.STEP);
        h.assertTrue(WheelOfFortuneLook.shownBody(die) == WheelOfFortuneLook.bodyColour(40, 10)
                && WheelOfFortuneLook.shownPips(die) == WheelOfFortuneLook.pipColour(40, 10), "...and their colours");
        var before = die.get(DataComponents.CUSTOM_MODEL_DATA);
        WheelOfFortuneLook.paint(die, 41, 9);
        h.assertTrue(die.get(DataComponents.CUSTOM_MODEL_DATA) == before, "Bars that round the same leave the stack alone");

        WheelOfFortuneLook.paint(die, 999, -50);
        h.assertTrue(WheelOfFortuneLook.luck(die) == WheelOfFortuneLook.FULL && WheelOfFortuneLook.hex(die) == 0,
                "Never past 300, never below 0");
        WheelOfFortuneLook.paint(die, Double.NaN, 3);
        h.assertTrue(WheelOfFortuneLook.luck(die) == 0 && WheelOfFortuneLook.hex(die) == 0, "A broken number shows as 0");

        ItemStack bone = new ItemStack(Items.BONE);
        WheelOfFortuneLook.paint(bone, 100, 100);
        h.assertTrue(!bone.has(DataComponents.CUSTOM_MODEL_DATA), "Other items are not painted");
        h.succeed();
    }

    /** Luck turns the ivory gold, Hex turns it a darker violet; the pips follow the same way. */
    private static void colours(GameTestHelper h) {
        int plain = WheelOfFortuneLook.bodyColour(0, 0), lucky = WheelOfFortuneLook.bodyColour(300, 0),
                hexed = WheelOfFortuneLook.bodyColour(0, 300), mid = WheelOfFortuneLook.bodyColour(150, 0);
        h.assertTrue(plain == WheelOfFortuneLook.IVORY, "No bars: plain ivory");
        h.assertTrue(red(lucky) > blue(lucky) + 80 && red(lucky) >= green(lucky), "Full Luck: gold");
        h.assertTrue(blue(mid) < blue(plain) && blue(mid) > blue(lucky), "Half Luck: halfway to gold");
        h.assertTrue(blue(hexed) > green(hexed) && sum(hexed) < sum(plain) * 3 / 4, "Full Hex: a darker violet (kept light so the bone shows, luka 2026-12-19)");
        int both = WheelOfFortuneLook.bodyColour(300, 300);
        h.assertTrue(both != lucky && both != hexed && sum(both) < sum(lucky), "Both full: neither, and darker than gold");
        h.assertTrue(WheelOfFortuneLook.pipColour(0, 0) == WheelOfFortuneLook.PIP_PLAIN
                && WheelOfFortuneLook.pipColour(300, 0) == WheelOfFortuneLook.PIP_LUCK
                && WheelOfFortuneLook.pipColour(0, 300) == WheelOfFortuneLook.PIP_HEX, "Pips: blood red, crimson, dried blood");
        h.assertTrue(WheelOfFortuneLook.strength(0, 0) == 0 && WheelOfFortuneLook.strength(50, 300) == 1
                && WheelOfFortuneLook.strength(150, 0) == .5f, "Strength is the larger bar, of 300");
        h.succeed();
    }

    /** A player's dice take their bars, held or carried, on the once-a-second repaint and at once after a roll. */
    private static void followsBars(GameTestHelper h) {
        ServerPlayer held = UniquenessTestKit.bearer(h, WheelOfFortune.UNIQUENESS, Hold.HAND, "wof-look-held");
        for (FortuneBars.Bar bar : FortuneBars.Bar.values()) FortuneBars.set(held, bar, 0);
        FortuneBars.set(held, FortuneBars.Bar.LUCK, 120);
        FortuneBars.set(held, FortuneBars.Bar.HEX, 30);
        WheelOfFortuneLook.paintAll(held);
        ItemStack inHand = held.getMainHandItem();
        h.assertTrue(WheelOfFortuneLook.luck(inHand) == 120 && WheelOfFortuneLook.hex(inHand) == 30, "The held die shows the bars");

        ServerPlayer carried = UniquenessTestKit.bearer(h, WheelOfFortune.UNIQUENESS, Hold.INVENTORY, "wof-look-bag");
        for (FortuneBars.Bar bar : FortuneBars.Bar.values()) FortuneBars.set(carried, bar, 0);
        FortuneBars.set(carried, FortuneBars.Bar.HEX, 200);
        WheelOfFortuneLook.paintAll(carried);
        boolean found = false;
        var inventory = carried.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (WheelOfFortuneLook.isDie(stack)) found = WheelOfFortuneLook.hex(stack) == 200;
        }
        h.assertTrue(found, "A die in the inventory shows the bars too");

        // a roll repaints at once (WheelOfFortuneWiring, part 7): a 5 adds Luck and the die shows it
        FortuneBars.set(held, FortuneBars.Bar.LUCK, 0);
        FortuneBars.set(held, FortuneBars.Bar.HEX, 0);
        WheelOfFortuneLook.paintAll(held);
        WheelOfFortune.roll(held, 5, true);
        int expected = WheelOfFortuneLook.shown(FortuneBars.get(held, FortuneBars.Bar.LUCK));
        h.assertTrue(WheelOfFortuneLook.luck(held.getMainHandItem()) == expected,
                "After a roll the die shows its new Luck at once (" + expected + ")");
        h.succeed();
    }

    private static int red(int c) {
        return c >> 16 & 255;
    }

    private static int green(int c) {
        return c >> 8 & 255;
    }

    private static int blue(int c) {
        return c & 255;
    }

    private static int sum(int c) {
        return red(c) + green(c) + blue(c);
    }
}
