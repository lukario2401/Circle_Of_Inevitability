package net.lukario.circleofinevitability.item.artifacts.uniqueness;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Illusions;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.RedPriest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the helpers the Fool's downsides added: Spells.isMelee, Wielder.buildUp, Illusions
 * (darkened, flickerLights, footsteps, whisper) and FalseName. Run with -PartifactTests.
 */
public final class MadnessHelpersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_helpers_is_melee", () -> MadnessHelpersGameTests::isMelee);
        FUNCTIONS.register("artifact_helpers_build_up", () -> MadnessHelpersGameTests::buildUp);
        FUNCTIONS.register("artifact_helpers_darkened", () -> MadnessHelpersGameTests::darkened);
        FUNCTIONS.register("artifact_helpers_flicker_lights", () -> MadnessHelpersGameTests::flickerLights);
        FUNCTIONS.register("artifact_helpers_false_name", () -> MadnessHelpersGameTests::falseName);
    }
    private MadnessHelpersGameTests() {}

    /** A blow from a mob at arm's length is hand to hand; magic, and the same blow from far away, are not. */
    private static void isMelee(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "melee-test");
        Mob zombie = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1));
        h.assertTrue(Spells.isMelee(p.damageSources().mobAttack(zombie), p), "A husk's blow up close is melee");
        h.assertTrue(!Spells.isMelee(p.damageSources().magic(), p), "Magic is not melee");
        h.assertTrue(!Spells.isMelee(p.damageSources().mobAttack(p), p), "Hitting yourself is not melee");
        zombie.setPos(zombie.getX() + Spells.MELEE_REACH * 3, zombie.getY(), zombie.getZ());
        h.assertTrue(!Spells.isMelee(p.damageSources().mobAttack(zombie), p), "The same blow from far away is not melee");
        h.succeed();
    }

    /** It grows a step a call while growing, fades a step a call after, and stays between 0 and 1. */
    private static void buildUp(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, RedPriest.UNIQUENESS, UniquenessTestKit.Hold.INVENTORY, "build-up-test");
        Wielder w = UniquenessTestKit.wielder(p, RedPriest.UNIQUENESS);
        String key = "test_build_up";
        h.assertTrue(w.builtUp(key) == 0f, "It starts at nothing");
        for (int i = 0; i < 2; i++) w.buildUp(key, true, 4, 2);
        h.assertTrue(TestKit.near(w.builtUp(key), .5), "Half after two of four seconds");
        for (int i = 0; i < 5; i++) w.buildUp(key, true, 4, 2);
        h.assertTrue(TestKit.near(w.builtUp(key), 1), "Never past 1");
        h.assertTrue(TestKit.near(w.buildUp(key, false, 4, 2), .5), "Fades by half a step each second over two seconds");
        w.buildUp(key, false, 4, 2);
        w.buildUp(key, false, 4, 2);
        h.assertTrue(w.builtUp(key) == 0f, "Never under 0");
        w.buildUp(key, true, 4, 2);
        h.assertTrue(w.buildUp(key, false, 4, 0) == 0f, "A fade of 0 seconds drops it at once");
        w.state().remove(key);
        h.succeed();
    }

    /** Lit blocks look unlit, torches and lanterns look gone, glowstone and unlit blocks stay as they are. */
    private static void darkened(GameTestHelper h) {
        h.assertTrue(Illusions.darkened(Blocks.TORCH.defaultBlockState()).isAir(), "A torch looks gone");
        h.assertTrue(Illusions.darkened(Blocks.WALL_TORCH.defaultBlockState()).isAir(), "A wall torch looks gone");
        h.assertTrue(Illusions.darkened(Blocks.LANTERN.defaultBlockState()).isAir(), "A lantern looks gone");
        var candle = Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true);
        var dark = Illusions.darkened(candle);
        h.assertTrue(dark != null && dark.is(Blocks.CANDLE) && !dark.getValue(BlockStateProperties.LIT), "A lit candle looks unlit");
        h.assertTrue(Illusions.darkened(Blocks.CANDLE.defaultBlockState()) == null, "An unlit candle stays");
        h.assertTrue(Illusions.darkened(Blocks.GLOWSTONE.defaultBlockState()) == null, "Glowstone cannot look dark");
        h.assertTrue(Illusions.darkened(Blocks.STONE.defaultBlockState()) == null, "Stone has no light to lose");
        h.succeed();
    }

    /** A torch near the player flickers for them alone: the real block never changes. */
    private static void flickerLights(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "flicker-test");
        BlockPos torch = new BlockPos(1, 1, 1);
        TestKit.setBlock(h, torch, Blocks.TORCH.defaultBlockState());
        h.assertTrue(Illusions.flickerLights(p, 3, 0) == 0, "Max 0: nothing flickers");
        h.assertTrue(Illusions.lightsNear(h.getLevel(), p.blockPosition(), 3).contains(h.absolutePos(torch)), "The torch is found");
        h.assertTrue(Illusions.flickerLights(p, 3, 5) >= 1, "The torch flickers");
        Illusions.footsteps(p, 3);
        Illusions.whisper(p, net.minecraft.network.chat.Component.literal("test whisper"));
        h.runAfterDelay(20, () -> {
            h.assertTrue(h.getLevel().getBlockState(h.absolutePos(torch)).is(Blocks.TORCH), "The real torch is still there");
            h.succeed();
        });
    }

    /** Someone else's name is never their own, and showing and clearing one sends without trouble. */
    private static void falseName(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "false-name-test");
        String own = p.getName().getString();
        for (int i = 0; i < 20; i++) {
            String other = FalseName.someoneElse(p, new String[]{"Gehrman Sparrow"});
            h.assertTrue(!other.equals(own), "Never their own name");
        }
        h.assertTrue(!FalseName.someoneElse(p, null).isEmpty(), "Always some name");
        FalseName.show(p, "Gehrman Sparrow", 20);
        FalseName.clear(p);
        h.succeed();
    }
}
