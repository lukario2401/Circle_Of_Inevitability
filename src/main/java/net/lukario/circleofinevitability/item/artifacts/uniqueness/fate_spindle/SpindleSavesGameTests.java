package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.SpindleSaves.Save;
import net.lukario.circleofinevitability.status.Anchors;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.SparingWither;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * What answers a killing blow (part 6 of The Fate Spindle): the order of the saves, The Fork, Prepared Death, Eternal Life and every
 * place it can bring them back to, False Death and the anchor. Most of them let the player really die, so the whole chain of the mod's
 * saves is asked. A test player does not tick by itself: tick() is called where time has to pass. Run with -PonlyTests=fate_spindle.
 */
public final class SpindleSavesGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_saves_order", () -> SpindleSavesGameTests::order);
        FUNCTIONS.register("fate_spindle_saves_sealed", () -> SpindleSavesGameTests::sealed);
        FUNCTIONS.register("fate_spindle_saves_not_from_kill", () -> SpindleSavesGameTests::notFromKill);
        FUNCTIONS.register("fate_spindle_saves_decrees", () -> SpindleSavesGameTests::decrees);
        FUNCTIONS.register("fate_spindle_saves_void", () -> SpindleSavesGameTests::fromTheVoid);
        FUNCTIONS.register("fate_spindle_fork", () -> SpindleSavesGameTests::fork);
        FUNCTIONS.register("fate_spindle_fork_items", () -> SpindleSavesGameTests::forkItems);
        FUNCTIONS.register("fate_spindle_fork_built_over", () -> SpindleSavesGameTests::forkBuiltOver);
        FUNCTIONS.register("fate_spindle_fork_ends", () -> SpindleSavesGameTests::forkEnds);
        FUNCTIONS.register("fate_spindle_fork_expires", () -> SpindleSavesGameTests::forkExpires);
        FUNCTIONS.register("fate_spindle_eternal_life", () -> SpindleSavesGameTests::eternalLife);
        FUNCTIONS.register("fate_spindle_eternal_life_waits", () -> SpindleSavesGameTests::waits);
        FUNCTIONS.register("fate_spindle_eternal_life_restart", () -> SpindleSavesGameTests::restart);
        FUNCTIONS.register("fate_spindle_eternal_life_places", () -> SpindleSavesGameTests::places);
        FUNCTIONS.register("fate_spindle_eternal_life_other_world", () -> SpindleSavesGameTests::otherWorld);
        FUNCTIONS.register("fate_spindle_eternal_life_kill", () -> SpindleSavesGameTests::killedOnTheWay);
        FUNCTIONS.register("fate_spindle_eternal_life_steps_aside", () -> SpindleSavesGameTests::stepsAside);
        FUNCTIONS.register("fate_spindle_false_death", () -> SpindleSavesGameTests::falseDeath);
        FUNCTIONS.register("fate_spindle_prepared_death", () -> SpindleSavesGameTests::preparedDeath);
        FUNCTIONS.register("fate_spindle_anchor", () -> SpindleSavesGameTests::anchor);
    }
    private SpindleSavesGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;

    // =========================
    // Pieces
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "spindle-saves");
        p.setHealth(p.getMaxHealth());
        FateSpindle.watch(p);                                                       // its first second: onEnd knows what it was
        h.addCleanup(ok -> {
            TheFork.end(p);
            FalseBody.endAll(p);
        });
        return p;
    }

    /** They die of it: the whole chain of saves is asked. */
    private static void kill(ServerPlayer p, DamageSource source) {
        DeathSaves.endGrace(p);
        DeathSaves.noteBlow(p, p.getHealth(), 1000);
        p.setHealth(0);
        p.die(source);
    }

    private static void kill(GameTestHelper h, ServerPlayer p) {
        kill(p, h.getLevel().damageSources().generic());
    }

    private static void at(GameTestHelper h, ServerPlayer p, double x, double y, double z) {
        Vec3 to = h.absoluteVec(new Vec3(x, y, z));
        p.setPos(to.x, to.y, to.z);
    }

    private static boolean isAt(ServerPlayer p, Vec3 place) {
        return p.position().distanceTo(place) < .1;
    }

    /** R twice in one tick: the pause between two presses is only there for a key that is held. */
    private static boolean press(ServerPlayer p) {
        int least = SpindleTuning.FORK_LEAST_TICKS;
        SpindleTuning.FORK_LEAST_TICKS = 0;
        try {
            return SpindlePowers.castNow(p, "the_fork");
        } finally {
            SpindleTuning.FORK_LEAST_TICKS = least;
        }
    }

    private static CompoundTag away(ServerPlayer p) {
        return p.getPersistentData().getCompoundOrEmpty(EternalLife.AWAY);
    }

    /** The ten seconds are over. */
    private static void tenSeconds(ServerPlayer p) {
        away(p).putLong("Due", p.level().getGameTime());
        EternalLife.tick(p);
    }

    /** Everything on them, one by one. */
    private static int items(ServerPlayer p) {
        int items = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) items += p.getInventory().getItem(i).getCount();
        return items;
    }

    private static void pack(ServerPlayer p) {
        p.getInventory().add(new ItemStack(Items.DIAMOND, 5));
        p.getInventory().add(new ItemStack(Items.BREAD, 3));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        p.giveExperienceLevels(7);
    }

    private static List<Save> listen(GameTestHelper h, ServerPlayer p) {
        List<Save> told = new ArrayList<>();
        SpindleSaves.SavedListener fails = (player, how, from) -> {
            if (player == p) throw new IllegalStateException("On purpose: a listener that fails (test)");
        };
        SpindleSaves.SavedListener listens = (player, how, from) -> {
            if (player == p) told.add(how);
        };
        SpindleSaves.onSaved(fails);
        SpindleSaves.onSaved(listens);
        h.addCleanup(ok -> {
            SpindleSaves.forget(fails);
            SpindleSaves.forget(listens);
        });
        return told;
    }

    // =========================
    // Which one saves
    // =========================

    /** The Fork, Prepared Death, Eternal Life: one for each blow, each told once, and then they die. */
    private static void order(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        List<Save> told = listen(h, p);
        Vec3 marked = p.position();
        h.assertTrue(press(p) && TheFork.isMarked(p), "A moment is marked");
        at(h, p, .5, 1, 2.5);
        kill(h, p);
        h.assertTrue(p.isAlive() && isAt(p, marked) && TestKit.near(p.getHealth(), p.getMaxHealth()), "Time forked: " + p.getHealth());
        h.assertTrue(DeathSaves.inGrace(p), "The rest of the volley misses");
        h.assertTrue(told.equals(List.of(Save.THE_FORK)) && FalseDeaths.ready(p) && EternalLife.ready(p), "And nothing else was spent: " + told);

        SpindleSaves.timer(p).clear("the_fork_ready");
        h.assertTrue(press(p), "Marked again");
        kill(h, p);
        h.assertTrue(told.equals(List.of(Save.THE_FORK, Save.PREPARED_DEATH)), "The Fork takes a blow by itself once in five minutes: " + told);
        h.assertTrue(p.isAlive() && FalseBody.of(p).size() == 1 && TestKit.near(p.getHealth(), p.getMaxHealth() / 3, .01), "A false them died: " + p.getHealth());
        h.assertTrue(TheFork.isMarked(p) && !FalseDeaths.ready(p) && EternalLife.ready(p), "The mark is still theirs to take");

        kill(h, p);
        h.assertTrue(told.equals(List.of(Save.THE_FORK, Save.PREPARED_DEATH, Save.ETERNAL_LIFE)), "Then Eternal Life, told although another listener fails: " + told);
        h.assertTrue(p.isAlive() && EternalLife.isAway(p) && !TheFork.isMarked(p), "They are on their way");
        tenSeconds(p);
        h.assertTrue(!EternalLife.isAway(p), "And back");

        p.setHealth(0);
        h.assertFalse(SpindleSaves.save(p, h.getLevel().damageSources().generic()), "The fourth blow finds nothing left");
        h.assertTrue(p.getHealth() == 0 && told.size() == 3, "They die of it");
        h.succeed();
    }

    /** Sealed: Eternal Life alone. */
    private static void sealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        List<Save> told = listen(h, p);
        kill(h, p);
        h.assertTrue(told.equals(List.of(Save.ETERNAL_LIFE)) && FalseBody.of(p).isEmpty() && FalseDeaths.ready(p), "Nothing unsealed: " + told);
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * .5, .01), "Half their health: " + p.getHealth());
        h.succeed();
    }

    private static void notFromKill(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        ServerLevel sl = h.getLevel();
        press(p);
        p.setHealth(0);
        h.assertFalse(SpindleSaves.save(p, sl.damageSources().genericKill()), "/kill is /kill");
        h.assertFalse(SpindleSaves.save(p, U.damage(sl)), "Nor does it spare them its own price");
        h.assertTrue(p.getHealth() == 0 && TheFork.isMarked(p) && FalseDeaths.ready(p) && EternalLife.ready(p), "Nothing spent");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertFalse(SpindleSaves.save(p, sl.damageSources().generic()), "Nor without the spindle");
        h.succeed();
    }

    /** Against resurrection: none. Against stand-ins: no false body. Against passage: they stand up where they fell. */
    private static void decrees(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        ServerLevel sl = h.getLevel();
        List<Save> told = listen(h, p);
        Husk judge = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(.5, 1, 2.5));
        h.addCleanup(ok -> {
            Decree.close(judge, "fate_spindle_test");
            judge.discard();
        });
        Vec3 marked = p.position();
        press(p);
        at(h, p, 2.5, 1, 2.5);
        Vec3 fell = p.position();

        forbid(judge, p, sl, Decree.Rule.RESURRECTION);
        p.setHealth(0);
        h.assertFalse(SpindleSaves.save(p, sl.damageSources().generic()), "Nobody comes back here");
        h.assertTrue(TheFork.isMarked(p) && FalseDeaths.ready(p) && EternalLife.ready(p), "Nothing spent");

        forbid(judge, p, sl, Decree.Rule.PASSAGE);
        kill(h, p);
        h.assertTrue(p.isAlive() && isAt(p, fell) && !isAt(p, marked) && told.equals(List.of(Save.THE_FORK)), "Time forks, but they stay: " + told);

        forbid(judge, p, sl, Decree.Rule.STAND_INS);
        kill(h, p);
        h.assertTrue(told.equals(List.of(Save.THE_FORK, Save.ETERNAL_LIFE)) && FalseDeaths.ready(p), "No false body here: " + told);
        Vec3 on = p.position();
        Anchors.add(p, FateAnchor.NAME, sl, marked, 1000, 1);
        away(p).put("Anchor", spot(sl, marked));
        forbid(judge, p, sl, Decree.Rule.PASSAGE);
        tenSeconds(p);
        h.assertTrue(!EternalLife.isAway(p) && !Exile.isExiled(p) && isAt(p, on), "Held: they stand up where they fell");
        h.succeed();
    }

    private static void forbid(Husk judge, ServerPlayer p, ServerLevel sl, Decree.Rule rule) {
        Decree.at(p.position(), 6).forbid(rule).lasts(200).write(judge, sl, "fate_spindle_test");
    }

    private static CompoundTag spot(ServerLevel sl, Vec3 at) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dim", Anchors.dimensionOf(sl));
        tag.putDouble("X", at.x);
        tag.putDouble("Y", at.y);
        tag.putDouble("Z", at.z);
        return tag;
    }

    /** Out of the void: The Fork to its mark, Eternal Life to safe ground, and the void does nothing to them there. */
    private static void fromTheVoid(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        ServerLevel sl = h.getLevel();
        List<Save> told = listen(h, p);
        Vec3 stood = p.position();
        press(p);
        p.setPos(stood.x, sl.getMinY() - 70, stood.z);
        kill(p, sl.damageSources().fellOutOfWorld());
        h.assertTrue(p.isAlive() && isAt(p, stood), "Back where it was marked");
        p.setPos(stood.x, sl.getMinY() - 70, stood.z);
        kill(p, sl.damageSources().fellOutOfWorld());
        h.assertTrue(told.equals(List.of(Save.THE_FORK, Save.ETERNAL_LIFE)) && FalseDeaths.ready(p), "No false body falls out of the world: " + told);
        h.assertTrue(p.getY() >= sl.getMinY() && SafeSpots.overGround(sl, p.position()), "They wait on firm ground: " + p.getY());
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().fellOutOfWorld(), 50);
        h.assertTrue(p.getHealth() == health && EternalLife.isAway(p), "Not even the void gets to them");
        h.succeed();
    }

    // =========================
    // The Fork
    // =========================

    /** Place, look, health, effects and fire as they were; what was done to others stays. */
    private static void fork(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        Husk foe = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 40, 40);
        p.setHealth(15);
        p.setYRot(40);
        p.getFoodData().setFoodLevel(12);
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 1));
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 0));
        p.setAbsorptionAmount(1);
        SparingWither.apply(p, 200, 0);
        Vec3 marked = p.position();
        h.assertTrue(press(p), "Marked");

        at(h, p, .5, 1, 1.5);
        p.setYRot(170);
        p.setHealth(4);
        p.getFoodData().setFoodLevel(9);
        p.removeAllEffects();
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        foe.setHealth(11);
        h.assertTrue(press(p), "And back");
        h.assertTrue(isAt(p, marked) && TestKit.near(p.getYRot(), 40, .1), "The place and the look: " + p.getYRot());
        h.assertTrue(TestKit.near(p.getHealth(), 15) && p.hasEffect(MobEffects.SPEED) && !p.hasEffect(MobEffects.POISON), "Health and effects: " + p.getHealth());
        h.assertTrue(TestKit.near(p.getAbsorptionAmount(), 1), "Absorption hearts are not filled up on the way: " + p.getAbsorptionAmount());
        h.assertTrue(SparingWither.isOn(p), "A Wither that never kills comes back as one");
        h.assertTrue(p.getFoodData().getFoodLevel() == 9, "Nobody is fed by going back: " + p.getFoodData().getFoodLevel());
        h.assertTrue(foe.getHealth() == 11, "What was done to others stays done");
        h.assertTrue(!TheFork.isMarked(p) && !press(p) && !TheFork.isMarked(p), "The next moment waits a minute");

        TheFork.refresh(p);
        h.assertTrue(SpindlePowers.castNow(p, "the_fork") && !SpindlePowers.castNow(p, "the_fork") && TheFork.isMarked(p), "A held key does not take it at once");
        h.succeed();
    }

    /** What was eaten stays eaten, what was thrown stays thrown: nothing is doubled, nothing is lost. */
    private static void forkItems(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        p.getFoodData().setFoodLevel(10);
        ItemStack bread = new ItemStack(Items.BREAD, 5);
        p.getInventory().setItem(20, bread);
        p.giveExperienceLevels(3);
        int before = items(p);
        press(p);
        bread.shrink(1);
        p.getFoodData().setFoodLevel(15);
        ItemEntity thrown = p.drop(bread.split(2), false);
        h.addCleanup(ok -> {
            if (thrown != null) thrown.discard();
        });
        p.giveExperienceLevels(2);
        kill(h, p);
        h.assertTrue(p.isAlive() && FalseDeaths.ready(p), "The Fork");
        h.assertTrue(items(p) == before - 3 && p.getInventory().getItem(20).getCount() == 2, "One eaten, two thrown: " + items(p) + " of " + before);
        h.assertTrue(thrown != null && thrown.isAlive() && thrown.getItem().getCount() == 2, "They still lie there");
        h.assertTrue(p.getFoodData().getFoodLevel() == 10 && p.experienceLevel == 5, "Hungry as they were; what they learnt stays: " + p.experienceLevel);
        h.succeed();
    }

    /** Something stands there now: the nearest safe spot. */
    private static void forkBuiltOver(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        Vec3 marked = p.position();
        press(p);
        at(h, p, .5, 1, 2.5);
        TestKit.setBlock(h, new BlockPos(1, 1, 0), Blocks.STONE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(1, 2, 0), Blocks.STONE.defaultBlockState());
        h.assertTrue(press(p), "It goes back all the same");
        h.assertTrue(!isAt(p, marked) && p.position().distanceTo(marked) <= StandBack.SEARCH + 4 && StandBack.safeHere(p), "Beside it: " + p.position().distanceTo(marked));
        h.succeed();
    }

    /** Sealed, put away, another world: the mark goes unused. */
    private static void forkEnds(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        ItemStack spindle = p.getMainHandItem();
        press(p);
        U.setMode(spindle, SEALED);
        FateSpindle.watch(p);
        h.assertTrue(!TheFork.isMarked(p), "Sealed");

        U.setMode(spindle, UNSEALED);
        FateSpindle.watch(p);
        TheFork.refresh(p);
        h.assertTrue(press(p), "Marked again");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        FateSpindle.watch(p);
        h.assertTrue(!TheFork.isMarked(p), "Put away");

        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
        FateSpindle.watch(p);
        TheFork.refresh(p);
        h.assertTrue(press(p), "And again");
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        p.teleport(new TeleportTransition(nether, new Vec3(.5, 100, .5), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
        h.assertTrue(p.level() == nether && !TheFork.isMarked(p), "Another world");
        p.teleport(new TeleportTransition(h.getLevel(), h.absoluteVec(new Vec3(1.5, 1, .5)), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
        h.assertTrue(!TheFork.isMarked(p), "And it does not wait for them");
        h.succeed();
    }

    private static void forkExpires(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        List<Save> told = listen(h, p);
        press(p);
        h.runAfterDelay(SpindleTuning.FORK_SECONDS * 20 + 2, () -> {
            h.assertTrue(!TheFork.isMarked(p), "Ten seconds are over");
            TheFork.tick(p);
            h.assertTrue(!press(p), "And the minute is not");
            kill(h, p);
            h.assertTrue(told.equals(List.of(Save.PREPARED_DEATH)), "So another save answers: " + told);
            h.succeed();
        });
    }

    // =========================
    // Eternal Life
    // =========================

    /** Out of the world with everything they have, and back at the anchor, once. */
    private static void eternalLife(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel sl = h.getLevel();
        pack(p);
        at(h, p, .5, 1, .5);
        h.assertTrue(SpindlePowers.castNow(p, "set_the_anchor"), "Anchored");
        Vec3 anchor = p.position();
        at(h, p, 2.5, 1, 2.5);
        Vec3 died = p.position();
        int before = items(p);
        kill(h, p);
        h.assertTrue(p.isAlive() && EternalLife.isAway(p) && Exile.isExiled(p) && !EternalLife.ready(p), "On the way");
        h.assertTrue(isAt(p, died) && TestKit.near(p.getHealth(), p.getMaxHealth() * .5, .01), "Half their health: " + p.getHealth());
        h.assertTrue(items(p) == before && p.experienceLevel == 7 && !p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "Nothing left them: " + items(p) + " of " + before);

        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(Items.DIAMOND)) p.drop(p.getInventory().getItem(i).split(2), false);
        h.assertTrue(items(p) == before, "Nor can they throw it away: " + items(p) + " of " + before);
        EternalLife.tick(p);
        h.assertTrue(EternalLife.isAway(p) && isAt(p, died), "Not before the time");
        Exile.bringBack(p);
        EternalLife.tick(p);
        h.assertTrue(Exile.isExiled(p), "Whoever lets them out too early changes nothing");

        tenSeconds(p);
        h.assertTrue(!EternalLife.isAway(p) && !Exile.isExiled(p) && isAt(p, anchor), "At the anchor: " + p.position().distanceTo(anchor));
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * .5, .01) && DeathSaves.inGrace(p), "Half their health, and a moment's peace");
        h.assertTrue(items(p) == before && p.experienceLevel == 7 && FateSpindle.awake(p), "Everything is still theirs: " + items(p) + " of " + before);
        at(h, p, 1.5, 1, 1.5);
        Vec3 now = p.position();
        EternalLife.tick(p);
        EternalLife.resume(p);
        h.assertTrue(isAt(p, now) && !Exile.isExiled(p), "Once");
        h.succeed();
    }

    /** Twenty minutes, whichever spindle it is. */
    private static void waits(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, SEALED);
        kill(h, p);
        h.assertTrue(EternalLife.isAway(p) && TestKit.near(p.getHealth(), p.getMaxHealth() * .25, .01), "Carried, a quarter: " + p.getHealth());
        tenSeconds(p);
        p.getInventory().clearContent();
        UniquenessTestKit.give(p, U, Hold.HAND, SEALED);
        p.setHealth(0);
        h.assertFalse(SpindleSaves.save(p, h.getLevel().damageSources().generic()), "Not again so soon, nor by another spindle");
        h.assertTrue(p.getHealth() == 0 && !EternalLife.isAway(p), "They die");
        h.succeed();
    }

    /** All that is left of the way is what was saved with them: it goes on, or ends if it is over, and never twice. */
    private static void restart(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        at(h, p, .5, 1, .5);
        SpindlePowers.castNow(p, "set_the_anchor");
        Vec3 anchor = p.position();
        at(h, p, 2.5, 1, 2.5);
        kill(h, p);
        CompoundTag saved = p.getPersistentData().copy();

        ServerPlayer q = again(h, saved);
        long now = q.level().getGameTime();
        away(q).putLong("Due", now + 1_000_000);                                    // the world went back in time
        EternalLife.resume(q);
        int whole = SpindleTuning.ETERNAL_LIFE_AWAY_SECONDS * 20;
        h.assertTrue(EternalLife.isAway(q) && away(q).getLongOr("Due", 0) == now + whole, "Never longer than the whole way");
        h.assertTrue(Exile.isExiled(q) && Exile.ticksLeft(q) > whole, "Held until then");
        tenSeconds(q);
        h.assertTrue(!EternalLife.isAway(q) && isAt(q, anchor) && !Exile.isExiled(q), "Back at the anchor");

        ServerPlayer late = again(h, saved);
        away(late).putLong("Due", now - 100_000);                                   // they stayed away for a day
        EternalLife.resume(late);
        h.assertTrue(EternalLife.isAway(late) && away(late).getLongOr("Due", 0) <= now + 20, "Long over: a moment, and they are back");
        tenSeconds(late);
        h.assertTrue(!EternalLife.isAway(late) && isAt(late, anchor), "At the anchor too");
        at(h, late, 1.5, 1, 1.5);
        EternalLife.resume(late);
        EternalLife.tick(late);
        h.assertTrue(!isAt(late, anchor), "Only once");

        ServerPlayer dead = again(h, saved);
        dead.setHealth(0);
        EternalLife.resume(dead);
        h.assertTrue(!EternalLife.isAway(dead) && dead.getHealth() == 0, "Who was dead before they left stays dead");
        h.succeed();
    }

    /** The same player after a restart: a new body with what was saved. */
    private static ServerPlayer again(GameTestHelper h, CompoundTag saved) {
        ServerPlayer q = TestKit.player(h, "spindle-again", new Vec3(2.5, 1, 2.5));
        q.getPersistentData().merge(saved.copy());
        return q;
    }

    /** The anchor; beside it; where they died; and when nothing is left, where the world begins. */
    private static void places(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel sl = h.getLevel();
        MinecraftServer server = sl.getServer();
        String here = Anchors.dimensionOf(sl), end = Anchors.dimensionOf(server.getLevel(Level.END));
        Vec3 anchor = h.absoluteVec(new Vec3(.5, 1, .5));
        EternalLife.Spot anchored = new EternalLife.Spot(here, anchor), died = new EternalLife.Spot(here, p.position()),
                nothing = new EternalLife.Spot(end, new Vec3(500.5, 100, 500.5));         // between the islands of the End

        EternalLife.Place place = EternalLife.whereTo(p, server, anchored, died);
        h.assertTrue(place.where() == EternalLife.Where.ANCHOR && place.level() == sl && place.at().equals(anchor), "The anchor itself: " + place);

        TestKit.setBlock(h, new BlockPos(0, 1, 0), Blocks.STONE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(0, 2, 0), Blocks.STONE.defaultBlockState());
        place = EternalLife.whereTo(p, server, anchored, died);
        h.assertTrue(place.where() == EternalLife.Where.BESIDE_IT && place.level() == sl && place.at().distanceTo(anchor) <= StandBack.SEARCH
                && !place.at().equals(anchor), "Built over, beside it: " + place);

        place = EternalLife.whereTo(p, server, nothing, died);
        h.assertTrue(place.where() == EternalLife.Where.WHERE_THEY_DIED && place.at().distanceTo(p.position()) < 1, "Nothing left there, where they died: " + place);
        place = EternalLife.whereTo(p, server, new EternalLife.Spot("ResourceKey[minecraft:dimension / nowhere:at_all]", anchor), died);
        h.assertTrue(place.where() == EternalLife.Where.WHERE_THEY_DIED && place.words().contains("gone"), "Its world is gone, where they died: " + place);
        place = EternalLife.whereTo(p, server, null, died);
        h.assertTrue(place.where() == EternalLife.Where.WHERE_THEY_DIED && place.words().contains("never"), "No anchor, where they died: " + place);

        place = EternalLife.whereTo(p, server, null, nothing);
        h.assertTrue(place.where() == EternalLife.Where.WORLD_SPAWN && place.level() == server.overworld(), "Died in the void with no bed: " + place);
        h.assertTrue(SafeSpots.overGround(place.level(), place.at()), "And there is ground there");
        h.succeed();
    }

    /** An anchor in the Nether: they come out there, with everything. */
    private static void otherWorld(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos feet = new BlockPos(2008, 100, 2008);
        SafeSpots.load(nether, Vec3.atBottomCenterOf(feet), StandBack.SEARCH);
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 3, 2))) {
            BlockPos one = pos.immutable();
            BlockState before = nether.getBlockState(one);
            nether.setBlockAndUpdate(one, (one.getY() < feet.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            h.addCleanup(ok -> nether.setBlockAndUpdate(one, before));
        }
        Vec3 anchor = Vec3.atBottomCenterOf(feet);
        Anchors.add(p, FateAnchor.NAME, nether, anchor, 100_000, 1);
        pack(p);
        int before = items(p);
        kill(h, p);
        h.assertTrue(EternalLife.isAway(p) && p.level() == h.getLevel(), "On the way, still in this world");
        tenSeconds(p);
        h.assertTrue(p.level() == nether && isAt(p, anchor), "Out in the Nether: " + p.position());
        h.assertTrue(!EternalLife.isAway(p) && !Exile.isExiled(p) && p.isAlive(), "And in the world again");
        h.assertTrue(items(p) == before && p.experienceLevel == 7, "With everything they had: " + items(p) + " of " + before);
        h.succeed();
    }

    /** /kill on the way is a real death, and nothing brings them back from that one. */
    private static void killedOnTheWay(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        kill(h, p);
        h.assertTrue(EternalLife.isAway(p), "On the way");
        p.getInventory().clearContent();
        p.kill(h.getLevel());
        h.assertTrue(!p.isAlive() && !EternalLife.isAway(p), "Dead, and forgotten by the river");
        EternalLife.tick(p);
        EternalLife.resume(p);
        h.assertTrue(!p.isAlive(), "For good");
        h.succeed();
    }

    /** The Goddess has an Eternal Life of her own: while that one would catch the blow, the spindle's is not spent. */
    private static void stepsAside(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        List<Save> told = listen(h, p);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, 0);
        h.addCleanup(ok -> SoulCore.setPathway(p, "none"));
        DamageSource blow = h.getLevel().damageSources().generic();
        for (int i = 0; i < 4; i++) TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(i % 2 * 2, 1, 1 + i / 2), 40, 40);
        h.assertTrue(EternalEdictJudgement.wouldNotDie(p, blow), "Enough others live near");
        h.assertFalse(EternalEdictJudgement.wouldNotDie(p, h.getLevel().damageSources().genericKill()), "/kill is /kill for her too");
        kill(p, blow);
        h.assertTrue(p.isAlive() && Exile.isExiled(p) && !EternalLife.isAway(p), "Her own river has her");
        h.assertTrue(EternalLife.ready(p) && told.isEmpty(), "The spindle's is still there: " + told);
        SoulCore.setPathway(p, "none");
        Exile.bringBack(p);
        kill(p, blow);
        h.assertTrue(EternalLife.isAway(p) && told.equals(List.of(Save.ETERNAL_LIFE)), "And for anyone else it answers: " + told);
        h.succeed();
    }

    // =========================
    // False bodies and the anchor
    // =========================

    /** For a bearer of no Pathway at all: the body, the hunter, the harm, unseen until they strike, and all of it gone with the spindle. */
    private static void falseDeath(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel sl = h.getLevel();
        Husk enemy = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        h.addCleanup(ok -> enemy.discard());
        Taunt.apply(enemy, p, 400);
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 1));
        h.assertTrue(SpindlePowers.castNow(p, "false_death") && FalseBody.of(p).size() == 1, "They drop dead");
        LivingEntity body = FalseBody.of(p).getFirst();
        h.assertTrue(!p.hasEffect(MobEffects.SLOWNESS) && body.hasEffect(MobEffects.SLOWNESS), "The harm falls onto the body");
        h.assertTrue(Taunt.targetOf(enemy) == body, "And so does the hunter");
        h.assertTrue(Unnoticed.ticksLeft(p) == SpindleTuning.FALSE_DEATH_SECONDS * 20 && p.hasEffect(MobEffects.SPEED), "Unseen and quick for 15 s: " + Unnoticed.ticksLeft(p));
        enemy.hurt(sl.damageSources().playerAttack(p), 1);
        h.assertTrue(!Unnoticed.isUnnoticed(p), "Until they strike");

        h.assertTrue(SpindlePowers.castNow(p, "false_death") && FalseBody.of(p).size() == 1 && body.isRemoved(), "A new body takes the place of the old one");
        LivingEntity second = FalseBody.of(p).getFirst();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        FateSpindle.watch(p);
        h.assertTrue(second.isRemoved() && FalseBody.of(p).isEmpty() && !Unnoticed.isUnnoticed(p) && !p.hasEffect(MobEffects.SPEED), "Without the spindle it is over");
        h.succeed();
    }

    /** From the bag: half as strong. Sealed: not at all (sealed). It ends with the seal. */
    private static void preparedDeath(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, UNSEALED);
        List<Save> told = listen(h, p);
        Husk killer = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 40, 40);
        pack(p);
        int before = items(p);
        kill(p, h.getLevel().damageSources().mobAttack(killer));
        h.assertTrue(told.equals(List.of(Save.PREPARED_DEATH)) && FalseBody.of(p).size() == 1, "A false them died: " + told);
        h.assertTrue(TestKit.near(p.getHealth(), Math.max(1, p.getMaxHealth() / 6), .01), "A sixth of their health: " + p.getHealth());
        h.assertTrue(Unnoticed.ticksLeft(p) == SpindleTuning.PREPARED_DEATH_UNSEEN_SECONDS * 10, "Unseen half as long: " + Unnoticed.ticksLeft(p));
        h.assertTrue(items(p) == before && p.experienceLevel == 7, "Everything is still on the one who lives");
        U.setMode(FateSpindle.stack(p), SEALED);
        FateSpindle.watch(p);
        h.assertTrue(FalseBody.of(p).isEmpty() && !Unnoticed.isUnnoticed(p), "Sealed: over");
        h.succeed();
    }

    /** One, on firm safe ground; setting it again moves it. */
    private static void anchor(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel sl = h.getLevel();
        h.assertTrue(FateAnchor.of(p) == null, "None yet");
        at(h, p, 1.5, 1, 1.5);
        h.assertTrue(SpindlePowers.castNow(p, "set_the_anchor"), "Set");
        Anchors.Anchor first = FateAnchor.of(p);
        h.assertTrue(first != null && first.isIn(sl) && first.at().distanceTo(p.position()) < .01 && first.until() > sl.getGameTime() + 2_000_000_000L, "Here, and for good");
        h.assertFalse(SpindlePowers.castNow(p, "set_the_anchor"), "It is here already");
        at(h, p, .5, 1.4, .5);
        h.assertTrue(SpindlePowers.castNow(p, "set_the_anchor"), "In a jump: where it began");
        h.assertTrue(Anchors.list(p, FateAnchor.NAME).size() == 1 && FateAnchor.of(p).at().distanceTo(h.absoluteVec(new Vec3(.5, 1, .5))) < .01, "It moved");

        Vec3 stays = FateAnchor.of(p).at();
        at(h, p, 1.5, 2.6, 1.5);
        h.assertFalse(SpindlePowers.castNow(p, "set_the_anchor"), "Not in the air");
        at(h, p, 1.5, 1, 1.5);
        TestKit.setBlock(h, new BlockPos(1, 0, 1), Blocks.MAGMA_BLOCK.defaultBlockState());
        h.assertFalse(SpindlePowers.castNow(p, "set_the_anchor"), "Not on what burns");
        h.assertTrue(FateAnchor.of(p).at().equals(stays), "The old one stays");
        h.succeed();
    }
}
