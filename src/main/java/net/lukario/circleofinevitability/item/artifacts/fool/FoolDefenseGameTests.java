package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Threats;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for Danger Intuition and Damage Transfer (part 4 of the Fool). The boons' own logic is tested
 * through package hooks that take the dice roll, so nothing here depends on luck. The wielder wears the Fool's mask.
 * Named fool_*, so -PfoolTests runs them.
 */
public final class FoolDefenseGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_danger_warning", () -> FoolDefenseGameTests::warning);
        FUNCTIONS.register("fool_danger_dodge", () -> FoolDefenseGameTests::dodge);
        FUNCTIONS.register("fool_damage_transfer", () -> FoolDefenseGameTests::transfer);
    }

    private FoolDefenseGameTests() {}

    /** The uniqueness the test wielders carry (any will do: the boons read only the wielder). */
    private static final Uniqueness MASK = Fool.UNIQUENESS;

    private static Wielder wielder(GameTestHelper h, String name, double x, double z) {
        ServerPlayer p = UniquenessTestKit.bearer(h, MASK, UniquenessTestKit.Hold.WORN, name);
        p.setPos(h.absoluteVec(new Vec3(x, 1, z)));
        p.setYRot(0f);                                                  // facing south (+z)
        p.setYHeadRot(0f);
        p.invulnerableTime = 0;
        return UniquenessTestKit.wielder(p, MASK);
    }

    private static void floor(GameTestHelper h) {
        for (int x = -3; x <= 6; x++)
            for (int z = -4; z <= 4; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
    }

    /** A lit fuse is felt and warned of once; the guard stays up after it. */
    private static void warning(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerLevel sl = h.getLevel();
        Wielder w = wielder(h, "fool-warning", 1.5, .5);
        FoolDangerIntuition di = FoolDangerIntuition.BOON;
        h.assertTrue(di.sense(w, sl) == null && !di.warned(w), "Nothing near: no warning");

        Creeper creeper = TestKit.dummy(h, EntityTypes.CREEPER, new BlockPos(1, 1, 3));
        creeper.setSwellDir(1);
        Threats.Threat felt = di.sense(w, sl);
        h.assertTrue(felt != null && felt.kind() == Threats.Kind.FUSE && felt.source() == creeper, "A burning fuse is warned of (" + felt + " at " + sl.getGameTime() + ")");
        h.assertTrue(di.warned(w), "and they are on guard after it");
        h.assertTrue(di.sense(w, sl) == null, "The same fuse is not warned of again straight away");
        h.assertTrue(di.warned(w), "but the guard stays up while it burns");
        creeper.setSwellDir(-1);
        creeper.discard();
        h.succeed();
    }

    /** Rolls under the chance flip them back from the blow; then it rests; a warning raises the chance; /kill is never dodged. */
    private static void dodge(GameTestHelper h) {
        TestKit.room(h);                                           // it reaches past the 3x3x3 cage
        ServerLevel sl = h.getLevel();
        floor(h);
        FoolDangerIntuition di = FoolDangerIntuition.BOON;

        Wielder w = wielder(h, "fool-dodge", 1.5, .5);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3));          // south of them
        DamageSource blow = sl.damageSources().mobAttack(husk);
        w.player().setDeltaMovement(Vec3.ZERO);
        h.assertTrue(!di.dodgeBlow(w, sl, blow, .99f), "A high roll does not dodge");
        h.assertTrue(di.dodgeBlow(w, sl, blow, 0f), "A roll of 0 dodges");
        h.assertTrue(w.player().getDeltaMovement().z < 0, "They flip back, away from the husk: " + w.player().getDeltaMovement());
        h.assertTrue(!w.isReady(FoolDangerIntuition.DODGE_READY), "Then it rests");
        h.assertTrue(!di.dodgeBlow(w, sl, blow, 0f), "and the next blow lands");
        h.assertTrue(!di.dodgeBlow(wielder(h, "fool-dodge-kill", 4.5, .5), sl, sl.damageSources().genericKill(), 0f),
                "/kill is never dodged");

        float between = (FoolDangerIntuition.BASE_DODGE_CHANCE + FoolDangerIntuition.WARNED_DODGE_CHANCE) / 2;
        Wielder calm = wielder(h, "fool-dodge-calm", 4.5, -2.5);
        h.assertTrue(!di.dodgeBlow(calm, sl, sl.damageSources().mobAttack(husk), between), "Unwarned, a middling roll misses");
        Wielder warned = wielder(h, "fool-dodge-warned", -1.5, -1.5);
        Husk north = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(-2, 1, -4));      // north of them: they flip south, onto the floor
        warned.state().putLong(FoolDangerIntuition.WARNED_UNTIL, sl.getGameTime() + 20);
        h.assertTrue(di.dodgeBlow(warned, sl, sl.damageSources().mobAttack(north), between), "Warned, the same roll dodges");
        h.succeed();
    }

    /** A big hit halves on a low roll, then it rests; small hits and /kill pass whole. */
    private static void transfer(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        FoolDamageTransfer dt = FoolDamageTransfer.BOON;
        Wielder w = wielder(h, "fool-transfer", 1.5, .5);
        Husk husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3));
        DamageSource blow = sl.damageSources().mobAttack(husk);

        h.assertTrue(TestKit.near(dt.transfer(w, blow, 10f, .99f), 10f), "A high roll changes nothing");
        h.assertTrue(TestKit.near(dt.transfer(w, blow, 10f, 0f), 10f * (1 - FoolDamageTransfer.TRANSFERRED_SHARE)),
                "A big hit with a low roll is cut in half");
        h.assertTrue(TestKit.near(dt.transfer(w, blow, 10f, 0f), 10f), "Then it rests: the next big hit lands whole");

        Wielder fresh = wielder(h, "fool-transfer-small", 4.5, .5);
        h.assertTrue(TestKit.near(dt.transfer(fresh, blow, 3f, 0f), 3f), "A small hit is never transferred");
        h.assertTrue(TestKit.near(dt.transfer(fresh, sl.damageSources().genericKill(), 50f, 0f), 50f), "/kill is never transferred");
        h.assertTrue(w.isReady("nothing") && !w.isReady(FoolDamageTransfer.TRANSFER_READY), "Its rest is kept in the wielder's state");
        h.succeed();
    }
}
