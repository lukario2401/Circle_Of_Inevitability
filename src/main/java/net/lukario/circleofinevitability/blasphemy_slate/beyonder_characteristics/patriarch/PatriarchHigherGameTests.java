package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Keys 5 and 6. Run: ./gradlew runGameTestServer -PonlyTests=patriarch_* */
public final class PatriarchHigherGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("patriarch_tree_wheels", () -> PatriarchHigherGameTests::wheels);
        FUNCTIONS.register("patriarch_vines", () -> PatriarchHigherGameTests::vines);
        FUNCTIONS.register("patriarch_host_tree", () -> PatriarchHigherGameTests::hostTree);
        FUNCTIONS.register("patriarch_cue", () -> PatriarchHigherGameTests::cue);
        FUNCTIONS.register("patriarch_treants", () -> PatriarchHigherGameTests::treants);
        FUNCTIONS.register("patriarch_prayers", () -> PatriarchHigherGameTests::prayers);
        FUNCTIONS.register("patriarch_ends", () -> PatriarchHigherGameTests::ends);
        FUNCTIONS.register("patriarch_priest", () -> PatriarchHigherGameTests::priest);
    }

    private PatriarchHigherGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = TestKit.player(h).namePrefix("patrh-").at(1.5, 1, 0.5).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, Patriarch.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 1000000);
        h.addCleanup(ok -> {
            PatriarchSpirit.forget(p);
            PatriarchPriest.forget(p);
            HostTree.forget(p);
            WoodenCastle.fall(p.getUUID());
            for (Mob treant : Treants.of(p)) treant.discard();
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(1.5, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, 200, 200);
        h.addCleanup(ok -> {
            Craving.clear(mob);
            mob.discard();
        });
        return mob;
    }

    private static void wheels(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        h.assertTrue(Patriarch.TREE_KEY.showsAsList() && Patriarch.PRIEST_KEY.showsAsList(), "long wheels are lists");
        h.assertTrue(Patriarch.TREE_KEY.entriesFor(p).size() == 10, "key 5 has 10");
        h.assertTrue(Patriarch.PRIEST_KEY.entriesFor(p).size() == 9, "key 6 has 9");
        h.succeed();
    }

    private static void vines(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(35);
        h.assertTrue(PatriarchSpirit.vines(p, h.getLevel()) == AbilityWheel.Result.DONE, "vines");
        h.assertTrue(Statue.isHeld(pig, PatriarchSpirit.VINES), "held");
        h.assertTrue(PatriarchSpirit.drinkDeep(p, h.getLevel()) == AbilityWheel.Result.DONE, "drinks");
        h.runAfterDelay(70, () -> {
            h.assertTrue(pig.getHealth() < 185, "drunk from: " + pig.getHealth());
            h.succeed();
        });
    }

    private static void hostTree(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(2, y, 1), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(2, 4, 1), Blocks.OAK_LEAVES);
        h.assertTrue(HostTree.claim(p, h.getLevel()) == AbilityWheel.Result.DONE, "taken in");
        h.assertTrue(Patriarch.boosted(p) == 4, "one Sequence stronger beside it");
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 10000);
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), p.getMaxHealth() / 2), "out of the trunk: " + p.getHealth());
        h.assertTrue(HostTree.bare(p), "bare now");
        h.succeed();
    }

    private static void cue(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        Cue.pickWhen(p, Cue.WHEN.get(3));
        Cue.pickThen(p, Cue.THEN.get(1));
        h.assertTrue(Cue.plant(p, pig), "planted");
        h.runAfterDelay(25, () -> {
            pig.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 4);
            h.assertTrue(Statue.isHeld(pig, "patriarch_cue"), "hurt: it stops");
            h.succeed();
        });
    }

    private static void treants(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob treant = Treants.raise(p, h.getLevel(), PrayerTree.of("oak"), h.absoluteVec(new Vec3(1.5, 1, 1.5)), 3);
        Mob pale = Treants.raise(p, h.getLevel(), PrayerTree.of("pale_oak"), h.absoluteVec(new Vec3(1.5, 1, 2.5)), 3);
        h.assertTrue(treant != null && pale != null, "they get up");
        h.assertTrue(treant.getMaxHealth() > 200, "oak has twice the health: " + treant.getMaxHealth());
        h.assertTrue(Spells.isFriend(p, treant), "on your side");
        h.runAfterDelay(30, () -> {
            h.assertTrue(Treants.sleep(p, h.getLevel()) == AbilityWheel.Result.DONE, "asleep again");
            h.assertTrue(Treants.of(p).isEmpty(), "gone");
            h.succeed();
        });
    }

    private static void prayers(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        for (PrayerTree tree : PrayerTree.ALL) {
            h.assertTrue(PatriarchModels.entry("answer_" + tree.id) != null, "a sign for " + tree.id);
            PatriarchPriest.answer(p, h.getLevel(), tree, 100);
            h.assertTrue(PatriarchPriest.prayers(p).size() == 1, "one answer at Sequence 4");
            tree.second(p, h.getLevel());
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_SAPLING));
        h.assertTrue(PatriarchPriest.pray(p, h.getLevel()) == AbilityWheel.Result.DONE, "a sapling will do");
        h.assertTrue(PatriarchPriest.answered(p, "oak") && p.getMainHandItem().isEmpty(), "oak, and used up");
        float before = p.getHealth();
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 8);
        h.assertTrue(before - p.getHealth() < 7, "oak takes a quarter off: " + (before - p.getHealth()));
        h.succeed();
    }

    private static void ends(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob pig = mob(h, EntityTypes.PIG, 2.5), other = mob(h, EntityTypes.PIG, 1.5);
        for (Desire desire : Desire.ALL) {
            h.assertTrue(PatriarchModels.entry(PatriarchPriest.endPicture(desire)) != null, "a picture for the end of " + desire.id);
            h.assertTrue(PatriarchModels.entry("desire_" + desire.id) != null, "a picture for " + desire.id);
            Statue.releaseAll(pig);
            pig.invulnerableTime = 0;
            pig.setHealth(200);
            desire.end(p, pig, 1f, h.getLevel());
        }
        h.succeed();
    }

    private static void priest(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchPriest.pronounce(p, h.getLevel()) == AbilityWheel.Result.REFUSED, "nothing to end");
        Craving.add(p, pig, Desire.INFATUATION, 60, 8);
        h.assertTrue(PatriarchPriest.pronounce(p, h.getLevel()) == AbilityWheel.Result.DONE, "pronounced");
        h.assertTrue(pig.getHealth() <= 170 && Craving.of(pig, Desire.INFATUATION) == 0, "its heart broke: " + pig.getHealth());
        h.assertTrue(PatriarchPriest.stripReason(p, h.getLevel()) == AbilityWheel.Result.DONE, "stripped");
        h.assertTrue(Statue.isHeld(pig, PatriarchPriest.STRIPPED), "stands");
        h.assertTrue(PatriarchPriest.mythicalForm(p, h.getLevel()) == AbilityWheel.Result.DONE, "form");
        h.assertTrue(net.lukario.circleofinevitability.status.Form.isIn(p, "patriarch_priest_form"), "the Desire Priest");
        net.lukario.circleofinevitability.status.Form.end(p);
        h.assertTrue(PatriarchPriest.pageOfLight(p, h.getLevel()) == AbilityWheel.Result.DONE, "page");
        h.assertTrue(WoodenCastle.build(p, h.getLevel()) == AbilityWheel.Result.DONE, "castle");
        h.succeed();
    }
}
