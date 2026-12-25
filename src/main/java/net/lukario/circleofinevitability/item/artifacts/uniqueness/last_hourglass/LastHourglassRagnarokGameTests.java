package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawDoom;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawRagnarok;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Small and Great Ragnarok and Certain Death of The Last Hourglass (part 8). The hourglass is real; who is an enemy, whether
 * it is Midnight and how Rot is given come from a stand-in of the test's own, so that nothing next door is drawn in.
 * Run with -PonlyTests=last_hourglass
 */
public final class LastHourglassRagnarokGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_ragnarok_comes", () -> LastHourglassRagnarokGameTests::comes);
        FUNCTIONS.register("last_hourglass_ragnarok_blow", () -> LastHourglassRagnarokGameTests::blow);
        FUNCTIONS.register("last_hourglass_ragnarok_end", () -> LastHourglassRagnarokGameTests::end);
        FUNCTIONS.register("last_hourglass_ragnarok_dormant", () -> LastHourglassRagnarokGameTests::dormant);
        FUNCTIONS.register("last_hourglass_ragnarok_great", () -> LastHourglassRagnarokGameTests::great);
        FUNCTIONS.register("last_hourglass_ragnarok_stops", () -> LastHourglassRagnarokGameTests::stops);
        FUNCTIONS.register("last_hourglass_ragnarok_one_at_a_time", () -> LastHourglassRagnarokGameTests::oneAtATime);
        FUNCTIONS.register("last_hourglass_certain_death_ready", () -> LastHourglassRagnarokGameTests::certainDeathReady);
        FUNCTIONS.register("last_hourglass_certain_death_air", () -> LastHourglassRagnarokGameTests::certainDeathAir);
        FUNCTIONS.register("last_hourglass_certain_death_boss", () -> LastHourglassRagnarokGameTests::certainDeathBoss);
    }

    private LastHourglassRagnarokGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;

    /** What the other parts would say. */
    private static final class Stand extends HourglassRagnarok.Links {
        final List<LivingEntity> foes = new ArrayList<>();
        boolean midnight;

        @Override boolean midnight(ServerPlayer player) { return midnight; }
        @Override List<LivingEntity> foes(ServerPlayer player, double radius) { return foes.stream().filter(LivingEntity::isAlive).toList(); }
        @Override boolean isFoe(ServerPlayer player, LivingEntity one) { return foes.contains(one); }
        @Override void rot(ServerPlayer player, LivingEntity foe, float amount) { Rot.addExactly(foe, player, amount * LastHourglass.power(player)); }
    }

    private static ServerPlayer holder(GameTestHelper h, Hold hold, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "ragnarok-test");
        h.addCleanup(ok -> {
            HourglassRagnarok.stop(p);
            SecondLawRagnarok.stop(p);
            HourglassRagnarok.TEST_LINKS.remove(p.getUUID());
        });
        return p;
    }

    private static Stand stand(ServerPlayer p) {
        Stand stand = new Stand();
        HourglassRagnarok.TEST_LINKS.put(p.getUUID(), stand);
        return stand;
    }

    /** A pig (living, so it rots at the plain pace) that is no Beyonder. Over 150 health it counts as a boss. */
    private static Mob pig(GameTestHelper h, int x, int z, float max, float health) {
        Mob pig = TestKit.dummy(h, EntityTypes.PIG, new BlockPos(x, 1, z));
        BeyonderMobs.roll(pig);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(pig);
        TestKit.health(pig, max, health);
        return pig;
    }

    /** It has exactly this much Rot now. */
    private static void rot(LivingEntity one, ServerPlayer by, float amount) {
        Rot.clear(one);
        Rot.addExactly(one, by, amount);
    }

    private static void fill(GameTestHelper h, Stand stand, int count) {
        for (int i = 0; i < count; i++) stand.foes.add(pig(h, i % 3, 1 + i / 3, 100, 100));
    }

    // =========================
    // Ragnarok
    // =========================

    /** Low enough and five of them; the fifth may come late; then not again for ten minutes. */
    private static void comes(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Stand stand = stand(p);
        fill(h, stand, HourglassTuning.RAGNAROK_FOES);
        p.setHealth(p.getMaxHealth() * HourglassTuning.RAGNAROK_BELOW + 1);
        h.assertTrue(!HourglassRagnarok.tryNow(p), "Not above a quarter of their health");
        p.setHealth(p.getMaxHealth() * HourglassTuning.RAGNAROK_BELOW - 1);
        LivingEntity fifth = stand.foes.removeLast();
        h.assertTrue(!HourglassRagnarok.tryNow(p) && !HourglassRagnarok.running(p), "Four are not enough");
        stand.foes.add(fifth);
        new HourglassRagnarok.SmallRagnarok().second(UniquenessTestKit.wielder(p, U));
        h.assertTrue(HourglassRagnarok.running(p) && !HourglassRagnarok.isGreat(p), "The fifth comes near: it begins, the small one");
        h.assertTrue(!HourglassRagnarok.begin(p, false), "Never two");
        HourglassRagnarok.stop(p);
        h.assertTrue(HourglassRagnarok.waitLeft(p) > 0 && !HourglassRagnarok.tryNow(p), "Then it has to wait");
        HourglassRagnarok.forgetWait(p);
        h.assertTrue(HourglassRagnarok.tryNow(p), "And comes again");
        h.succeed();
    }

    /** A real blow that takes them below a quarter brings it. */
    private static void blow(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        fill(h, stand(p), HourglassTuning.RAGNAROK_FOES);
        p.setHealth(p.getMaxHealth() * HourglassTuning.RAGNAROK_BELOW + .5f);
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().magic(), 2f);
        h.runAfterDelay(3, () -> {
            h.assertTrue(HourglassRagnarok.running(p), "The blow brought it, health " + p.getHealth());
            h.succeed();
        });
    }

    /** About 30 Rot in all, then 75 is the end and 74 is not, and a boss loses half its Rot in percent and lives. */
    private static void end(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Stand stand = stand(p);
        Mob rotten = pig(h, 0, 1, 100, 100), spared = pig(h, 1, 1, 100, 100), fresh = pig(h, 2, 1, 100, 100);
        Mob boss = pig(h, 0, 2, 1000, 1000), weakBoss = pig(h, 2, 2, 1000, 5);
        stand.foes.addAll(List.of(rotten, spared, fresh, boss, weakBoss));
        h.assertTrue(HourglassRagnarok.begin(p, false), "It begins");
        HourglassRagnarok.pass(p, HourglassTuning.SMALL_SECONDS - 1);
        float last = HourglassRagnarok.rotIn(HourglassTuning.SMALL_SECONDS - 1, false);
        h.assertTrue(HourglassRagnarok.running(p) && TestKit.near(Rot.of(fresh) + last, 30, .1), "30 Rot in all: " + Rot.of(fresh) + " + " + last);
        h.assertTrue(rotten.isAlive() && spared.isAlive(), "Nobody ends before the last horn");
        rot(rotten, p, HourglassTuning.RAGNAROK_ROT - last);
        rot(spared, p, HourglassTuning.RAGNAROK_ROT - 1 - last);
        rot(boss, p, 40 - last);
        rot(weakBoss, p, 90 - last);
        HourglassRagnarok.pass(p, 1);
        h.assertTrue(!HourglassRagnarok.running(p), "The last horn");
        h.assertTrue(!rotten.isAlive(), "75 Rot: the end");
        h.assertTrue(spared.isAlive() && TestKit.near(spared.getHealth(), 100), "74 Rot: nothing, " + spared.getHealth());
        h.assertTrue(TestKit.near(boss.getHealth(), 800, 1), "A boss with 40 Rot loses 20%: " + boss.getHealth());
        h.assertTrue(weakBoss.isAlive() && weakBoss.getHealth() >= 1, "And never dies of it: " + weakBoss.getHealth());
        h.succeed();
    }

    /** In the bag it works at half strength. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.NONE, 0);
        Stand stand = stand(p);
        fill(h, stand, HourglassTuning.RAGNAROK_FOES);
        p.setHealth(2);
        h.assertTrue(!HourglassRagnarok.tryNow(p) && !HourglassRagnarok.begin(p, false), "Without the hourglass: nothing");
        p.getInventory().setItem(20, new ItemStack(U.item()));
        Mob boss = pig(h, 1, 1, 1000, 1000);
        stand.foes.add(boss);
        h.assertTrue(HourglassRagnarok.tryNow(p), "Carried is enough");
        HourglassRagnarok.pass(p, HourglassTuning.SMALL_SECONDS - 1);
        rot(boss, p, 40 - HourglassRagnarok.rotIn(HourglassTuning.SMALL_SECONDS - 1, false) * HourglassTuning.CARRIED_POWER);
        HourglassRagnarok.pass(p, 1);
        h.assertTrue(TestKit.near(boss.getHealth(), 900, 1), "Half of what it takes awake: " + boss.getHealth());
        h.succeed();
    }

    /** Only unsealed and at Midnight; twice as long; sealing it ends it. */
    private static void great(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Stand stand = stand(p);
        fill(h, stand, HourglassTuning.RAGNAROK_FOES);
        p.setHealth(2);
        h.assertTrue(HourglassRagnarok.tryNow(p) && !HourglassRagnarok.isGreat(p), "Before Midnight the small one comes");
        HourglassRagnarok.stop(p);
        stand.midnight = true;
        h.assertTrue(!HourglassRagnarok.tryNow(p), "They share one wait");
        HourglassRagnarok.forgetWait(p);
        h.assertTrue(HourglassRagnarok.tryNow(p) && HourglassRagnarok.isGreat(p), "At Midnight the great one");
        HourglassRagnarok.pass(p, HourglassTuning.SMALL_SECONDS);
        h.assertTrue(HourglassRagnarok.running(p) && TestKit.near(HourglassRagnarok.progress(p), .5, .01), "Halfway: " + HourglassRagnarok.progress(p));
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        HourglassRagnarok.tick();
        h.assertTrue(!HourglassRagnarok.running(p), "Sealed: it ends for nothing");
        h.assertTrue(!HourglassRagnarok.begin(p, true) && HourglassRagnarok.begin(p, false), "Behind whole glass only the small one");
        h.succeed();
    }

    /** Their death, or the hourglass gone: nobody ends. It goes where they go. */
    private static void stops(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Stand stand = stand(p);
        Mob rotten = pig(h, 1, 1, 100, 100);
        stand.foes.add(rotten);
        rot(rotten, p, 80);
        h.assertTrue(HourglassRagnarok.begin(p, false), "It begins");
        p.setPos(p.getX() + 1, p.getY() + 1, p.getZ());
        HourglassRagnarok.tick();
        h.assertTrue(HourglassRagnarok.running(p), "It moves with them");
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        HourglassRagnarok.tick();
        h.assertTrue(!HourglassRagnarok.running(p) && rotten.isAlive(), "Put away: over, for nothing");
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        h.assertTrue(HourglassRagnarok.begin(p, false), "Again");
        p.setHealth(0);
        HourglassRagnarok.tick();
        h.assertTrue(!HourglassRagnarok.running(p) && rotten.isAlive(), "Dead: over, for nothing");
        h.succeed();
    }

    /** Theirs and the Second Law Pathway's never run at once. */
    private static void oneAtATime(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        ServerLevel sl = h.getLevel();
        stand(p);
        h.assertTrue(HourglassRagnarok.begin(p, false) && !SecondLawRagnarok.begin(p, sl, 3), "The Pathway's cannot begin in the hourglass's");
        HourglassRagnarok.stop(p);
        h.assertTrue(SecondLawRagnarok.begin(p, sl, 3) && !HourglassRagnarok.begin(p, false), "Nor the other way round");
        SecondLawRagnarok.stop(p);
        h.assertTrue(HourglassRagnarok.begin(p, false), "One after the other they may");
        h.succeed();
    }

    // =========================
    // Certain Death
    // =========================

    private static void restsLongEnough(ServerPlayer p, ServerLevel sl) {
        HourglassCertainDeath.tick(p, sl, false);
        HourglassCertainDeath.rest(p, HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS * 20);
        HourglassCertainDeath.tick(p, sl, false);
    }

    /** Ten seconds without a blow, a blow starts them again, and a blow made to miss lands all the same. */
    private static void certainDeathReady(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        ServerLevel sl = h.getLevel();
        Stand stand = stand(p);
        Mob tough = pig(h, 1, 1, 100, 100), weak = pig(h, 1, 2, 40, 40);
        stand.foes.addAll(List.of(tough, weak));
        restsLongEnough(p, sl);
        h.assertTrue(!HourglassCertainDeath.isReady(p), "Not before Midnight");
        stand.midnight = true;
        HourglassCertainDeath.tick(p, sl, false);
        HourglassCertainDeath.rest(p, HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS * 20);
        float before = tough.getHealth();
        p.attack(tough);
        h.assertTrue(tough.isAlive() && tough.getHealth() < before, "A plain blow: " + tough.getHealth());
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(!HourglassCertainDeath.isReady(p) && tough.isAlive(), "It landed, so the time starts again");
        restsLongEnough(p, sl);
        h.assertTrue(HourglassCertainDeath.isReady(p), "Ready");
        Falter.apply(p, "hourglass_test", 1f, 100);                 // every blow of theirs goes wide
        p.attack(weak);
        HourglassCertainDeath.tick(p, sl, false);
        Falter.remove(p, "hourglass_test");
        h.assertTrue(!weak.isAlive(), "It cannot miss, and the ordinary die: " + weak.getHealth());
        h.assertTrue(!HourglassCertainDeath.isReady(p), "Spent");
        restsLongEnough(p, sl);
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(!HourglassCertainDeath.isReady(p), "Sealed: gone");
        h.succeed();
    }

    /** A swing at the air finds the foe before them, not the one beside them, and is not wasted when there is none. */
    private static void certainDeathAir(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        ServerLevel sl = h.getLevel();
        Stand stand = stand(p);
        stand.midnight = true;
        Mob front = pig(h, 1, 2, 40, 40), beside = pig(h, 0, 0, 40, 40);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, front.getBoundingBox().getCenter());
        restsLongEnough(p, sl);
        HourglassCertainDeath.tick(p, sl, true);
        h.assertTrue(HourglassCertainDeath.isReady(p) && front.isAlive(), "No foe of theirs: nothing is spent");
        stand.foes.addAll(List.of(front, beside));
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(HourglassCertainDeath.isReady(p) && front.isAlive(), "Without a swing nothing happens");
        HourglassCertainDeath.tick(p, sl, true);
        h.assertTrue(!front.isAlive() && beside.isAlive() && TestKit.near(beside.getHealth(), 40), "The one in front, once");
        HourglassCertainDeath.tick(p, sl, true);
        h.assertTrue(!HourglassCertainDeath.isReady(p) && beside.isAlive(), "Then the time starts again");
        h.succeed();
    }

    /** The hourglass's leaves a boss its last point, now and while it is Dying. The Pathway's own still kills one, both ways. */
    private static void certainDeathBoss(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob boss = pig(h, 0, 1, 200, 200), weak = pig(h, 1, 1, 200, 10), its = pig(h, 2, 1, 200, 10), later = pig(h, 1, 2, 200, 18);
        SecondLawDoom.touchedByDeath(p, boss, true);
        h.assertTrue(TestKit.near(boss.getHealth(), 184, .1) && SecondLawDoom.isDying(boss), "8%, and it is Dying: " + boss.getHealth());
        SecondLawDoom.touchedByDeath(p, weak, true);
        h.assertTrue(weak.isAlive() && weak.getHealth() >= 1 && SecondLawDoom.isDying(weak), "Never its last point: " + weak.getHealth());
        SecondLawDoom.touchedByDeath(p, its);
        h.assertTrue(!its.isAlive(), "The Pathway's own takes it all");
        SecondLawDoom.touchedByDeath(p, later);
        h.assertTrue(later.isAlive() && TestKit.near(later.getHealth(), 2, .1), "18 less 16: " + later.getHealth());
        h.runAfterDelay(65, () -> {
            h.assertTrue(weak.isAlive() && weak.getHealth() >= 1, "Its Dying does not end a boss: " + weak.getHealth());
            h.assertTrue(boss.isAlive() && boss.getHealth() < 180, "But it goes on: " + boss.getHealth());
            h.assertTrue(!later.isAlive(), "The Pathway's Dying does");
            h.succeed();
        });
    }
}
