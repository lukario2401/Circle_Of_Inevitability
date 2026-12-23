package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Key 6 of the Second Law Pathway, and blocks that age. Run: ./gradlew runGameTestServer -PonlyTests=second_law_doom_* */
public final class SecondLawDoomGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("second_law_doom_certain_death", () -> SecondLawDoomGameTests::certainDeath);
        FUNCTIONS.register("second_law_doom_sure_hit", () -> SecondLawDoomGameTests::sureHit);
        FUNCTIONS.register("second_law_doom_palm", () -> SecondLawDoomGameTests::palm);
        FUNCTIONS.register("second_law_doom_left_hand", () -> SecondLawDoomGameTests::leftHand);
        FUNCTIONS.register("second_law_doom_decline", () -> SecondLawDoomGameTests::decline);
        FUNCTIONS.register("second_law_doom_block_aging", () -> SecondLawDoomGameTests::blockAging);
    }

    private SecondLawDoomGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        SecondLaw.clearState(p);
        h.addCleanup(ok -> {
            SecondLaw.clearState(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            SoulCore.setPathway(p, "none");                     // saved with the test player: the next test starts clean
            p.discard();
        });
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static AbilityWheel.Result cast(ServerPlayer p, String key) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        return SecondLaw.DOOM.cast(p, SecondLaw.DOOM.entry(key), true);
    }

    /** The ordinary die, a stand-in dies for its master, the great are only Dying, and purity ends that. */
    private static void certainDeath(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 4, 1.5, 0.5);
        Mob plain = mob(h, EntityTypes.PIG, 0.5, 2.5, 20), saved = mob(h, EntityTypes.PIG, 1.5, 2.5, 20), boss = mob(h, EntityTypes.PIG, 2.5, 2.5, 200);
        SecondLawDoom.touchedByDeath(p, plain);
        h.assertFalse(plain.isAlive(), "It dies");
        boolean[] took = {false};
        Substitute.arm(saved, 200, 1, (who, source, amount, level) -> took[0] = true);
        SecondLawDoom.touchedByDeath(p, saved);
        h.assertTrue(saved.isAlive() && took[0] && !SecondLawDoom.isDying(saved), "The stand-in dies in its place");
        SecondLawDoom.touchedByDeath(p, boss);
        h.assertTrue(TestKit.near(boss.getHealth(), 200 * (1 - SecondLawDoom.DEATH_LOSS_BOSS), 0.1), "A boss loses 8%: " + boss.getHealth());
        h.assertTrue(TestKit.near(Rot.of(boss), SecondLawDoom.DEATH_ROT_BOSS, 0.01) && SecondLawDoom.isDying(boss), "15 Rot, and it is Dying: " + Rot.of(boss));
        Rot.purify(boss, null);
        h.assertFalse(SecondLawDoom.isDying(boss), "Purity takes it off");
        ServerPlayer great = player(h, "Fool", 4, 0.5, 0.5);
        great.setHealth(great.getMaxHealth());
        SecondLawDoom.touchedByDeath(p, great);
        float left = great.getHealth() / great.getMaxHealth();
        h.assertTrue(TestKit.near(left, 1 - SecondLawDoom.DEATH_LOSS, 0.01), "Sequence 4 loses 40%: " + left);
        h.assertTrue(SecondLawDoom.finishDying(great) && !SecondLawDoom.isDying(great), "All of it at once");
        left = great.getHealth() / great.getMaxHealth();
        h.assertTrue(TestKit.near(left, 1 - SecondLawDoom.DEATH_LOSS - SecondLawDoom.DYING_LOSS * SecondLawDoom.DYING_SECONDS, 0.01), "And that is 45% more: " + left);
        h.succeed();
    }

    /** No stand-in takes it, it carries the Strain, and the arm lashes out three times. */
    private static void sureHit(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 4, 1.5, 0.5);
        Mob pig = mob(h, EntityTypes.PIG, 1.5, 2.5, 100);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        Substitute.arm(pig, 200, 1, (who, source, amount, level) -> {});
        h.assertTrue(cast(p, "sure_hit") == AbilityWheel.Result.DONE, "Cast");
        h.assertTrue(TestKit.near(pig.getHealth(), 100 - SecondLawDoom.SURE_DAMAGE, 0.1), "It lands on the real one: " + pig.getHealth());
        h.assertTrue(Substitute.isArmed(pig) && Cases.of(pig, p) != null, "The stand-in was not asked, and it is ill");
        Substitute.disarm(pig);
        for (int i = 0; i < SecondLawDoom.ARM_BLOWS; i++) h.assertTrue(SecondLawDoom.whip(p, h.getLevel()), "Blow " + i);
        h.assertTrue(SecondLawDoom.armBlows(p) == 0 && !SecondLawDoom.whip(p, h.getLevel()), "Three, and no more");
        h.succeed();
    }

    /** What comes from the front withers and whoever strikes it rots; the back is open. */
    private static void palm(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 3, 1.5, 1.5);
        Mob front = mob(h, EntityTypes.PIG, 1.5, 2.7, 100), back = mob(h, EntityTypes.PIG, 1.5, 0.3, 100);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, front.getBoundingBox().getCenter().add(0, 1, 0));
        h.assertTrue(cast(p, "withering_palm") == AbilityWheel.Result.DONE && SecondLawDoom.isPalmOut(p), "Cast");
        float before = p.getHealth();
        p.hurt(p.damageSources().mobAttack(front), 5);
        h.assertTrue(p.getHealth() == before && Rot.of(front) >= SecondLawDoom.PALM_ROT, "Withered, and it rots: " + Rot.of(front));
        p.hurt(p.damageSources().mobAttack(back), 5);
        h.assertTrue(p.getHealth() < before && Rot.of(back) == 0, "The back is open");
        h.runAfterDelay(SecondLawDoom.PALM_TICKS + 3, () -> {
            h.assertFalse(SecondLawDoom.isPalmOut(p), "Three seconds");
            h.succeed();
        });
    }

    /** Whoever looks is held and rots; whoever has turned its back is not; nobody stays stuck. */
    private static void leftHand(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 3, 1.5, 0.5);
        Mob looks = mob(h, EntityTypes.PIG, 0.5, 2.7, 100), turned = mob(h, EntityTypes.PIG, 2.5, 2.7, 100);
        Consumer<ServerLevel> pose = sl -> {
            Spells.faceNow(looks, p.getEyePosition());
            Spells.faceNow(turned, turned.getEyePosition().scale(2).subtract(p.getEyePosition()));
        };
        pose.accept(h.getLevel());
        h.assertTrue(cast(p, "the_left_hand") == AbilityWheel.Result.DONE && SecondLawHand.isRaised(p), "Cast");
        h.assertFalse(Root.has(looks, RootRestriction.MOVE), "First a heartbeat");
        h.assertTrue(Silence.blocksKey(p, 1) && !Silence.blocksKey(p, 6), "They can do nothing but lower it");
        h.onEachTick(() -> {
            if (!Root.has(turned, RootRestriction.MOVE)) Spells.faceNow(turned, turned.getEyePosition().scale(2).subtract(p.getEyePosition()));
            if (!Root.has(looks, RootRestriction.MOVE)) Spells.faceNow(looks, p.getEyePosition());
        });
        h.runAfterDelay(SecondLawHand.HEARTBEAT + 25, () -> {
            h.assertTrue(Root.has(looks, RootRestriction.MOVE) && Silence.isSilenced(looks), "Held");
            h.assertTrue(Rot.of(looks) >= SecondLawHand.ROT_PER_SECOND, "And rotting: " + Rot.of(looks));
            h.assertTrue(!Root.has(turned, RootRestriction.MOVE) && Rot.of(turned) == 0, "Its back was turned");
            h.assertTrue(cast(p, "the_left_hand") == AbilityWheel.Result.FREE && !SecondLawHand.isRaised(p), "Lowered");
            h.assertFalse(Root.isRooted(looks) || Root.isRooted(p), "Nobody is left stuck");
            h.succeed();
        });
    }

    /** Enemies rot, their fields and summons run out sooner. */
    private static void decline(GameTestHelper h) {
        ServerPlayer p = player(h, SecondLaw.PATHWAY, 4, 1.5, 0.5);
        ServerLevel sl = h.getLevel();
        Mob enemy = mob(h, EntityTypes.CREEPER, 1.5, 2.5, 100);
        Mob summon = Marionette.spawnSummon(EntityTypes.HUSK, enemy, sl, h.absoluteVec(new Vec3(2.5, 1, 2.5)), 0, 400);
        h.assertTrue(summon != null, "It has a summon");
        BeyonderMobs.roll(summon);
        BeyonderMobs.clear(summon);
        summon.setNoAi(true);
        h.addCleanup(ok -> summon.discard());
        enemy.setAbsorptionAmount(0);
        Zone.at(enemy.position(), 2).lasts(400).open(enemy, sl, "second_law_test_zone");
        h.assertTrue(SecondLawDecline.open(p, sl, 100, 3), "Open");
        h.runAfterDelay(45, () -> {
            h.assertTrue(Rot.of(enemy) >= 2 * SecondLawDecline.ROT_NEAR, "It rots: " + Rot.of(enemy));
            int zone = Zone.ticksLeft(enemy, "second_law_test_zone"), its = Marionette.ticksLeft(summon);
            h.assertTrue(zone > 0 && zone <= 400 - 45 - 2 * 400 * SecondLawDecline.WEAR + 3, "Its field wears: " + zone);
            h.assertTrue(its > 0 && its <= 400 - 45 - 35, "Its summon too: " + its);
            SecondLawDecline.close(p);
            h.assertFalse(SecondLawDecline.isOpen(p), "Closed");
            h.succeed();
        });
    }

    /** Stage by stage, back to what it was first, and never under something that would fall. */
    private static void blockAging(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        BlockPos at = new BlockPos(1, 2, 1), pos = h.absolutePos(at), under = pos.below();
        TestKit.setBlock(h, at.below(), Blocks.AIR.defaultBlockState());
        TestKit.setBlock(h, at, Blocks.STONE.defaultBlockState());
        h.assertTrue(BlockAging.age(null, sl, pos, 40) && is(sl, pos, Blocks.COBBLESTONE), "Cobblestone");
        h.assertFalse(BlockAging.age(null, sl, pos, 40), "Gravel would fall");
        sl.setBlockAndUpdate(under, Blocks.OAK_PLANKS.defaultBlockState());
        h.assertTrue(BlockAging.age(null, sl, pos, 40) && is(sl, pos, Blocks.GRAVEL), "Gravel");
        sl.setBlockAndUpdate(under, Blocks.AIR.defaultBlockState());
        BlockPos chest = h.absolutePos(new BlockPos(0, 2, 0)), rock = h.absolutePos(new BlockPos(2, 2, 2));
        TestKit.setBlock(h, new BlockPos(0, 2, 0), Blocks.CHEST.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(2, 2, 2), Blocks.BEDROCK.defaultBlockState());
        h.assertFalse(BlockAging.age(null, sl, chest, 40) || BlockAging.age(null, sl, rock, 40), "Neither a chest nor bedrock");
        BlockPos iron = h.absolutePos(new BlockPos(2, 2, 0));
        TestKit.setBlock(h, new BlockPos(2, 2, 0), Blocks.IRON_BLOCK.defaultBlockState());
        h.assertTrue(BlockAging.age(null, sl, iron, 40) && BlockAging.original(sl, iron) == Blocks.IRON_BLOCK.defaultBlockState(), "Iron rusts");
        h.runAfterDelay(10, () -> h.assertTrue(is(sl, pos, Blocks.STONE), "The gravel lost its hold and is stone again, not lost"));
        h.runAfterDelay(65, () -> {
            h.assertTrue(is(sl, iron, Blocks.IRON_BLOCK) && !BlockAging.isAged(sl, iron), "And it is iron again");
            h.succeed();
        });
    }

    private static boolean is(ServerLevel sl, BlockPos pos, Block block) {
        return sl.getBlockState(pos).is(block);
    }
}
