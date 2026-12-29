package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.sublunary_eye;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Smaller pieces of the Sublunary Eye that came later: the complete Painting World's faster spirituality (SublunaryEyeTerritory).
 * Registered through SublunaryEyeGameTests.FUNCTIONS. Run: ./gradlew runGameTestServer -PsublunaryEyeTests
 * Each test also needs its JSON in data/circle_of_inevitability/test_instance/ (copy observer_phase.json).
 */
final class SublunaryEyeExtrasGameTests {

    private SublunaryEyeExtrasGameTests() {}

    /** Called once from SublunaryEyeGameTests' static block. */
    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("observer_extras_world_regen", () -> SublunaryEyeExtrasGameTests::worldRegen);
    }

    private static AbilityWheel.Result openWorld(ServerPlayer p) {
        p.setXRot(90f);                                                         // at your feet
        return SublunaryEye.TERRITORY.cast(p, SublunaryEye.TERRITORY.entry("painting_world"));
    }

    /** What one second of the world's bonus should give this caster from empty (from Sequence 2 a bar refills each tick). */
    private static float bonus(ServerPlayer one) {
        return Math.min(Spells.maxSpiritualityOf(one), Spells.spiritualityRegenOf(one) * 20f * SublunaryEyeTerritory.WORLD_REGEN);
    }

    /**
     * In a complete Painting World (Dimensional Shadow, 2) you and your allies recover spirituality 50% faster; an enemy
     * inside gets nothing, and neither does anyone in an incomplete world.
     */
    private static void worldRegen(GameTestHelper h) {
        ServerPlayer p = SublunaryEyeGameTests.player(h, 2);
        ServerPlayer ally = SublunaryEyeGameTests.player(h, 5);
        ServerPlayer enemy = SublunaryEyeGameTests.player(h, 5);
        Friends.add(p, ally.getUUID(), ally.getName().getString(), true);
        h.addCleanup(ok -> Friends.remove(p, ally.getUUID()));
        h.assertTrue(openWorld(p) == AbilityWheel.Result.DONE && SublunaryEyeTerritory.inWorld(p, ally)
                && SublunaryEyeTerritory.inWorld(p, enemy), "The complete world stands round all three");
        for (ServerPlayer one : new ServerPlayer[]{p, ally, enemy}) SoulCore.setSpiritualityQuietly(one, 0f);
        SublunaryEyeTerritory.worldRegen(p, h.getLevel());
        h.assertTrue(bonus(p) > 0f && Math.abs(SoulCore.getSpirituality(p) - bonus(p)) < 0.01f,
                "Half again your own regen each second: " + SoulCore.getSpirituality(p) + " of " + bonus(p));
        h.assertTrue(bonus(ally) > 0f && Math.abs(SoulCore.getSpirituality(ally) - bonus(ally)) < 0.01f, "An ally inside too");
        h.assertTrue(SoulCore.getSpirituality(enemy) == 0f, "An enemy inside gets nothing");

        ServerPlayer pixie = SublunaryEyeGameTests.player(h, 5);
        h.assertTrue(openWorld(pixie) == AbilityWheel.Result.DONE && SublunaryEyeTerritory.inWorld(pixie, pixie), "An incomplete world");
        SoulCore.setSpiritualityQuietly(pixie, 0f);
        SublunaryEyeTerritory.worldRegen(pixie, h.getLevel());
        h.assertTrue(SoulCore.getSpirituality(pixie) == 0f, "Incomplete: no bonus");
        h.succeed();
    }
}
