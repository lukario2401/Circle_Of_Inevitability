package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the glove's soul glow (HangedManGlow): it knows the glove by its id, keeps the soul count and
 * the glow colour on the stack (dim when empty, brightest at 33, never past it), leaves the stack alone when nothing
 * changed and leaves other items alone. Named hanged_man_*, run with -PonlyTests=hanged_man_*; each has a test_instance
 * JSON named after it.
 */
public final class HangedManGlowGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("hanged_man_glow", () -> HangedManGlowGameTests::glow);
    }
    private HangedManGlowGameTests() {}

    private static void glow(GameTestHelper h) {
        ItemStack glove = new ItemStack(ModItems.HANGED_MAN.get());
        h.assertTrue(HangedManGlow.isGlove(glove), "The glove is known by its id");
        h.assertTrue(HangedMan.isGlove(glove), "...and by the Uniqueness");
        h.assertTrue(!HangedManGlow.isGlove(new ItemStack(Items.LEATHER)) && !HangedManGlow.isGlove(ItemStack.EMPTY),
                "Nothing else is the glove");
        h.assertTrue(HangedManGlow.souls(glove) == 0 && HangedManGlow.level(glove) == 0
                && HangedManGlow.shownColour(glove) == HangedManGlow.EMPTY_COLOUR, "A new glove is empty and dim");

        HangedManGlow.paint(glove, 11);
        h.assertTrue(HangedManGlow.souls(glove) == 11 && HangedManGlow.shownColour(glove) == HangedManGlow.colour(11),
                "Painting keeps the count and its colour on the stack");
        var before = glove.get(DataComponents.CUSTOM_MODEL_DATA);
        HangedManGlow.paint(glove, 11);
        h.assertTrue(glove.get(DataComponents.CUSTOM_MODEL_DATA) == before, "Painting the same count leaves the stack alone");

        HangedManGlow.paint(glove, 99);
        h.assertTrue(HangedManGlow.souls(glove) == HangedManGlow.FULL && HangedManGlow.level(glove) == 1
                && HangedManGlow.shownColour(glove) == HangedManGlow.FULL_COLOUR, "It glows brightest at 33, never past it");
        HangedManGlow.paint(glove, -4);
        h.assertTrue(HangedManGlow.souls(glove) == 0, "...and never below empty");

        int dim = HangedManGlow.colour(0), mid = HangedManGlow.colour(16), full = HangedManGlow.colour(33);
        h.assertTrue(dim == HangedManGlow.EMPTY_COLOUR && full == HangedManGlow.FULL_COLOUR
                && (mid & 0xFF00) > (dim & 0xFF00) && (mid & 0xFF00) < (full & 0xFF00), "More souls, brighter glow");

        ItemStack leather = new ItemStack(Items.LEATHER);
        HangedManGlow.paint(leather, 20);
        h.assertTrue(!leather.has(DataComponents.CUSTOM_MODEL_DATA), "Other items are not painted");
        h.succeed();
    }
}
