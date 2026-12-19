package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.WheelHudModel.*;

/**
 * Real-server checks for the Wheel of Fortune HUD's decisions (WheelHudModel): when the bars show and how bright,
 * how full they are drawn, which marks flash them, what a rolled face says and how the roll popup tumbles and fades.
 * Named wheel_of_fortune_hud_*, run with -PonlyTests=wheel_of_fortune; each has a test_instance JSON named after it.
 */
public final class WheelHudGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_hud_bars", () -> WheelHudGameTests::bars);
        FUNCTIONS.register("wheel_of_fortune_hud_popup", () -> WheelHudGameTests::popup);
        FUNCTIONS.register("wheel_of_fortune_hud_shown", () -> WheelHudGameTests::shown);
    }
    private WheelHudGameTests() {}

    private static void bars(GameTestHelper h) {
        h.assertTrue(BARS == 4 && LABELS.length == 4 && MAX.length == 4 && COLOURS.length == 4 && MARKS.length == 4,
                "Four bars, each with a label, a top, a colour and marks");
        h.assertTrue(LABELS[LUCK].equals("Luck") && LABELS[HEX].equals("Hex") && LABELS[FORTUNE].equals("Fortune")
                && LABELS[MISFORTUNE].equals("Misfortune"), "Luck, Hex, Fortune, Misfortune in that order");
        for (net.lukario.circleofinevitability.fate.FortuneBars.Bar bar : net.lukario.circleofinevitability.fate.FortuneBars.Bar.values())
            h.assertTrue(MAX[index(bar)] == bar.max && LABELS[index(bar)].equalsIgnoreCase(bar.key()), "The HUD draws " + bar.key() + " in its place");
        h.assertTrue(MAX[LUCK] == 300 && MAX[HEX] == 300 && MAX[FORTUNE] == 100 && MAX[MISFORTUNE] == 100,
                "Luck and Hex go to 300, Fortune and Misfortune to 100");

        h.assertTrue(fill(LUCK, 0, 64) == 0 && fill(LUCK, 150, 64) == 32 && fill(LUCK, 300, 64) == 64,
                "Luck fills by its 300 top");
        h.assertTrue(fill(FORTUNE, 50, 64) == 32 && fill(FORTUNE, 100, 64) == 64, "Fortune fills by its 100 top");
        h.assertTrue(fill(HEX, 999, 64) == 64 && fill(HEX, -5, 64) == 0, "A bar never draws past its ends");
        h.assertTrue(fill(MISFORTUNE, 0.2, 64) == 1, "Anything above 0 shows at least a sliver");

        h.assertTrue(markAt(LUCK, 150, 64) == 32 && markAt(LUCK, 300, 64) == 64 && markAt(FORTUNE, 100, 64) == 64,
                "Marks sit where their value is");

        h.assertTrue(crossed(LUCK, 90, 110) == 100, "Luck flashes going past 100");
        h.assertTrue(crossed(LUCK, 140, 155) == 150, "...and past 150 (envy)");
        h.assertTrue(crossed(LUCK, 90, 300) == 300, "A big jump flashes for the highest mark passed");
        h.assertTrue(crossed(LUCK, 110, 140) == -1 && crossed(LUCK, 160, 90) == -1, "No mark passed upward, no flash");
        h.assertTrue(crossed(HEX, 99.5, 100) == 100 && crossed(HEX, 150, 120) == -1, "Hex flashes at 100, not when falling");
        h.assertTrue(crossed(FORTUNE, 9, 10) == 10 && crossed(MISFORTUNE, 40, 100) == 100 && crossed(MISFORTUNE, 40, 60) == 50,
                "Fortune and Misfortune flash at 10 (the old worst), 50 and 100");

        h.assertTrue(spent(FORTUNE, 10, 0) && spent(MISFORTUNE, 30, 20), "Giving or cashing in Fortune or Misfortune flashes");
        h.assertTrue(!spent(FORTUNE, 3, 2) && !spent(LUCK, 200, 0) && !spent(HEX, 200, 0),
                "A small drop, or Luck and Hex dropping, does not");

        h.assertTrue(flashText(LUCK, 100, false).equals("Blessed") && flashText(LUCK, 150, false).equals("Envy")
                && flashText(HEX, 100, false).equals("Spreading") && flashText(FORTUNE, -1, true).equals("Spent")
                && flashText(MISFORTUNE, 10, false).equals("Very bad") && flashText(MISFORTUNE, 100, false).equals("Annihilation"),
                "Each flash says why");

        h.assertTrue(flash(-1) == 0 && flash(0) == 0 && flash(FLASH_TICKS) == 0, "No glow before, at the start, or after a flash");
        float peak = 0;
        for (int t = 0; t < FLASH_TICKS; t++) {
            float f = flash(t);
            h.assertTrue(f >= 0 && f <= 1, "A flash stays between dark and white");
            peak = Math.max(peak, f);
        }
        h.assertTrue(peak > 0.5f, "A flash gets bright");

        h.assertTrue(shade(0xFFFFFFFF, Mode.FULL) == 0xFFFFFFFF, "Held: full colour");
        int dim = shade(0xFFFFFFFF, Mode.DIM);
        h.assertTrue((dim & 0xFF) < 0xFF && (dim >>> 24) < 0xFF, "Carried: darker and more see-through");
        h.assertTrue(withAlpha(0xFF123456, 0) == 0x00123456 && withAlpha(0x80123456, 1) == 0x80123456, "Alpha scales");
        h.assertTrue(brighten(0xFF000000, 1) == 0xFFFFFFFF && brighten(0xFF102030, 0) == 0xFF102030, "Brighten goes toward white");
        h.succeed();
    }

    private static void popup(GameTestHelper h) {
        h.assertTrue(faceBar(4) == LUCK && faceBar(5) == LUCK && faceBar(6) == FORTUNE && faceBar(1) == HEX
                && faceBar(2) == HEX && faceBar(3) == -1, "4-5 Luck, 6 Fortune, 1-2 Hex, 3 nothing");
        h.assertTrue(faceText(5).equals("Rolled 5: Luck") && faceText(3).equals("Rolled 3: nothing")
                && faceText(6).equals("Rolled 6: Fortune") && faceText(1).equals("Rolled 1: Hex"), "The popup says what a face gave");
        h.assertTrue(faceColour(6) == COLOURS[FORTUNE] && faceColour(2) == COLOURS[HEX], "...in that bar's colour");

        for (int face = 1; face <= 6; face++) {
            h.assertTrue(pips(face).length == face, "Face " + face + " has " + face + " pips");
            Set<Integer> spots = new HashSet<>();
            for (int spot : pips(face)) {
                h.assertTrue(spot >= 0 && spot < 9, "Pips sit on the 3 x 3 grid");
                spots.add(spot);
            }
            h.assertTrue(spots.size() == face, "No two pips on one spot");
            for (long seed = 0; seed < 20; seed++) {
                for (int age = 0; age < TUMBLE_TICKS; age++) {
                    int tumbling = shownFace(face, age, seed);
                    h.assertTrue(tumbling >= 1 && tumbling <= 6 && tumbling != face, "While it tumbles it shows other faces");
                }
                h.assertTrue(shownFace(face, TUMBLE_TICKS, seed) == face && shownFace(face, POPUP_TICKS - 1, seed) == face,
                        "Then it settles on the face rolled");
            }
        }
        h.assertTrue(shownFace(3, 0, 7) == shownFace(3, 1, 7), "A tumbling face holds for 2 ticks (no flicker)");

        h.assertTrue(!popupShown(-1) && popupShown(0) && popupShown(POPUP_TICKS - 1) && !popupShown(POPUP_TICKS),
                "The popup shows for POPUP_TICKS after a roll");
        h.assertTrue(popupAlpha(0) == 1 && popupAlpha(POPUP_TICKS - FADE_TICKS) == 1, "Fully visible until it fades");
        h.assertTrue(popupAlpha(POPUP_TICKS - 1) > 0 && popupAlpha(POPUP_TICKS - 1) < popupAlpha(POPUP_TICKS - 5)
                && popupAlpha(POPUP_TICKS) == 0, "It fades out over the last FADE_TICKS");
        h.succeed();
    }

    private static void shown(GameTestHelper h) {
        h.assertTrue(mode(true, true) == Mode.FULL && mode(true, false) == Mode.FULL, "In hand: bright");
        h.assertTrue(mode(false, true) == Mode.DIM, "Only carried: dimmed (dormant)");
        h.assertTrue(mode(false, false) == Mode.HIDDEN, "Without the die: no bars");
        h.assertTrue(!isDie(ItemStack.EMPTY) && !isDie(new ItemStack(Items.EMERALD)), "Nothing else is the die");

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        h.assertTrue(mode(player) == Mode.HIDDEN, "A player without the die sees no bars");

        {
            ItemStack die = new ItemStack(net.lukario.circleofinevitability.item.ModItems.WHEEL_OF_FORTUNE.get());
            h.assertTrue(isDie(die), "The die is known");

            player.getInventory().setItem(20, die.copy());               // somewhere in the backpack
            h.assertTrue(carried(player) && !held(player) && mode(player) == Mode.DIM, "In the inventory: dimmed");

            player.getInventory().setItem(20, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, die.copy());
            h.assertTrue(held(player) && mode(player) == Mode.FULL, "In the off hand: bright");

            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, die.copy());
            h.assertTrue(held(player) && mode(player) == Mode.FULL, "In the main hand: bright");
        }
        h.succeed();
    }
}
