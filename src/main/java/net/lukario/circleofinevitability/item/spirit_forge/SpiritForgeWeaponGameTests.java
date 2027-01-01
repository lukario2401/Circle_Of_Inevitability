package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Spirit Forge, part 1: stats, awakening, drain, cost. Run with -PonlyTests=spirit_forge_weapon_* (names start with that). */
public final class SpiritForgeWeaponGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    private SpiritForgeWeaponGameTests() {}
}
