package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.SparingWither;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for what the parts pay The Fate Spindle through (part 10): Fate Debt, its clock and its end, the
 * kills that pay it back; Fate's Backlash and the torn threads; and the shared SparingWither made for them. Numbers are
 * read from SpindleTuning. Run with -PonlyTests=fate_spindle_price.
 */
public final class FateSpindlePriceGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_price_listed", () -> FateSpindlePriceGameTests::listed);
        FUNCTIONS.register("fate_spindle_price_debt_grows", () -> FateSpindlePriceGameTests::debtGrows);
        FUNCTIONS.register("fate_spindle_price_debt_spares", () -> FateSpindlePriceGameTests::debtSpares);
        FUNCTIONS.register("fate_spindle_price_debt_stays", () -> FateSpindlePriceGameTests::debtStays);
        FUNCTIONS.register("fate_spindle_price_debt_clock", () -> FateSpindlePriceGameTests::debtClock);
        FUNCTIONS.register("fate_spindle_price_debt_hurries", () -> FateSpindlePriceGameTests::debtHurries);
        FUNCTIONS.register("fate_spindle_price_plain_minute", () -> FateSpindlePriceGameTests::plainMinute);
        FUNCTIONS.register("fate_spindle_price_fate_collects", () -> FateSpindlePriceGameTests::fateCollects);
        FUNCTIONS.register("fate_spindle_price_collects_survived", () -> FateSpindlePriceGameTests::collectsSurvived);
        FUNCTIONS.register("fate_spindle_price_kill_worth", () -> FateSpindlePriceGameTests::killWorth);
        FUNCTIONS.register("fate_spindle_price_kill_pays", () -> FateSpindlePriceGameTests::killPays);
        FUNCTIONS.register("fate_spindle_price_debt_death", () -> FateSpindlePriceGameTests::debtDeath);
        FUNCTIONS.register("fate_spindle_price_backlash_sealed", () -> FateSpindlePriceGameTests::backlashSealed);
        FUNCTIONS.register("fate_spindle_price_backlash_refuses", () -> FateSpindlePriceGameTests::backlashRefuses);
        FUNCTIONS.register("fate_spindle_price_backlash_spares", () -> FateSpindlePriceGameTests::backlashSpares);
        FUNCTIONS.register("fate_spindle_price_backlash_cost", () -> FateSpindlePriceGameTests::backlashCost);
        FUNCTIONS.register("fate_spindle_price_torn_threads", () -> FateSpindlePriceGameTests::tornThreads);
        FUNCTIONS.register("fate_spindle_price_torn_floor", () -> FateSpindlePriceGameTests::tornFloor);
        FUNCTIONS.register("fate_spindle_price_night", () -> FateSpindlePriceGameTests::night);
        FUNCTIONS.register("fate_spindle_price_sparing_wither", () -> FateSpindlePriceGameTests::sparingWither);
        FUNCTIONS.register("fate_spindle_price_other_wither", () -> FateSpindlePriceGameTests::otherWither);
    }
    private FateSpindlePriceGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;
    private static final double FULL = FateDebt.FULL;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        return UniquenessTestKit.bearer(h, U, hold, mode, "spindle-price");
    }

    /** A plain one: no Beyonder, whatever the dice said. */
    private static Mob husk(GameTestHelper h) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1));
        BeyonderMobs.roll(husk);
        BeyonderMobs.clear(husk);
        TestKit.health(husk, 20, 20);
        return husk;
    }

    /** So many seconds of the debt alone. */
    private static void seconds(ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) FateDebt.PRICE.second(UniquenessTestKit.wielder(p, U));
    }

    /** From the hand into the bag, and back. */
    private static void bag(ServerPlayer p) {
        p.getInventory().setItem(20, p.getMainHandItem().copy());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void inHand(ServerPlayer p) {
        ItemStack spindle = p.getInventory().getItem(20).copy();
        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
    }

    /** One tick of withering, as the effect deals it. */
    private static void wither(ServerPlayer p, float amount) {
        ServerLevel sl = p.level();
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().wither(), amount);
    }

    /** Two of them (a body holds none unless it is told so). */
    private static void goldenHearts(ServerPlayer p) {
        p.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(4);
        p.setAbsorptionAmount(4);
    }

    private static boolean owes(ServerPlayer p, double debt) {
        return TestKit.near(FateDebt.debt(p), debt, .01);
    }

    // =========================
    // Fate Debt
    // =========================

    private static void listed(GameTestHelper h) {
        for (UniquenessDrawback one : List.of(FateDebt.PRICE, Backlash.PRICE, Backlash.TORN)) {
            String name = one.getClass().getSimpleName();
            h.assertTrue(U.drawbacks().contains(one), name + " is on the spindle");
            h.assertTrue(!one.describe().getString().isBlank(), name + " has its line");
            h.assertTrue(one.appliesAt(UNSEALED), name + " acts unsealed");
            h.assertTrue(one.appliesAt(SEALED) == (one != Backlash.TORN), name + " sealed: " + (one != Backlash.TORN));
        }
        h.succeed();
    }

    /** The plain amount sealed, twice unsealed, half dormant, and never past full. */
    private static void debtGrows(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        FateDebt.add(p, 10);
        h.assertTrue(owes(p, 10) && TestKit.near(FateDebt.fraction(p), 10 / FULL), "Sealed: the plain amount, got " + FateDebt.debt(p));
        U.setMode(p.getMainHandItem(), UNSEALED);
        FateDebt.add(p, 10);
        double unsealed = 10 + 10 * SpindleTuning.DEBT_UNSEALED;
        h.assertTrue(owes(p, unsealed), "Unsealed: " + unsealed + ", got " + FateDebt.debt(p));
        bag(p);
        FateDebt.add(p, 10);
        double dormant = unsealed + 10 * SpindleTuning.DEBT_UNSEALED * SpindleTuning.CARRIED_POWER;
        h.assertTrue(owes(p, dormant), "Dormant: half, " + dormant + ", got " + FateDebt.debt(p));
        FateDebt.add(p, 1000);
        h.assertTrue(owes(p, FULL) && FateDebt.fraction(p) == 1, "Never more than full");
        FateDebt.pay(p, 30);
        h.assertTrue(owes(p, FULL - 30), "Paid back");
        FateDebt.pay(p, 1000);
        h.assertTrue(owes(p, 0), "Never less than nothing");
        h.succeed();
    }

    /** Nobody owes for a spindle that isn't theirs to suffer, and nonsense changes nothing. */
    private static void debtSpares(GameTestHelper h) {
        ServerPlayer none = TestKit.player(h, "spindle-none"), creative = bearer(h, Hold.HAND, UNSEALED), p = bearer(h, Hold.HAND, SEALED);
        FateDebt.add(none, 10);
        h.assertTrue(owes(none, 0) && FateDebt.fraction(none) == 0, "Without a spindle: nothing");
        creative.setGameMode(GameType.CREATIVE);
        FateDebt.add(creative, 10);
        h.assertTrue(owes(creative, 0), "Creative: nothing");
        FateDebt.add(p, -5);
        FateDebt.add(p, Float.NaN);
        FateDebt.pay(p, Float.NaN);
        h.assertTrue(owes(p, 0) && FateDebt.fraction(null) == 0, "Neither less than nothing nor no number");
        h.succeed();
    }

    /** It is theirs, not the spindle's. */
    private static void debtStays(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED), other = TestKit.player(h, "spindle-other");
        FateDebt.add(p, 40);
        ItemStack spindle = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        seconds(p, 600);
        h.assertTrue(owes(p, 40), "Put away for ten minutes: it does not fade");
        other.setItemInHand(InteractionHand.MAIN_HAND, spindle);
        h.assertTrue(owes(other, 0), "Whoever picks it up owes nothing");
        UniquenessTestKit.give(p, U, Hold.HAND, SEALED);
        h.assertTrue(owes(p, 40), "A new spindle in the old hand: the old debt");
        h.succeed();
    }

    /** It counts in the hand only, waits elsewhere and while a little is paid, and is gone when enough is. */
    private static void debtClock(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        int whole = SpindleTuning.COLLECTS_AFTER_SECONDS;
        FateDebt.set(p, FULL - 1);
        seconds(p, 5);
        h.assertTrue(FateDebt.collectsIn(p) == -1, "Not full: no clock");
        FateDebt.add(p, 1);
        seconds(p, 5);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 5, "Full: it counts, " + FateDebt.collectsIn(p) + " left");
        bag(p);
        seconds(p, 20);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 5, "Asleep in the bag: it keeps its place");
        ItemStack spindle = p.getInventory().getItem(20).copy();
        p.getInventory().setItem(20, ItemStack.EMPTY);
        seconds(p, 20);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 5, "Put away: so it does");
        p.getInventory().setItem(20, spindle);
        inHand(p);
        seconds(p, 1);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 6, "In the hand again: it goes on");
        FateDebt.pay(p, 1);
        seconds(p, 20);
        h.assertTrue(FateDebt.collectsIn(p) == -1, "Less than full: it does not count");
        FateDebt.add(p, 1);
        seconds(p, 1);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 7, "Full again: it has only waited, " + FateDebt.collectsIn(p) + " left");
        FateDebt.pay(p, (float) (FULL * (1 - SpindleTuning.COLLECTS_FORGOTTEN)) + 1);
        FateDebt.add(p, (float) FULL);
        seconds(p, 1);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 1, "Enough paid, and full once more: a whole clock");
        h.succeed();
    }

    /** What is asked of a full debt brings Fate nearer, also when the spindle is in hand for the press alone. It never comes inside the press. */
    private static void debtHurries(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        int whole = SpindleTuning.COLLECTS_AFTER_SECONDS;
        FateDebt.set(p, FULL);
        FateDebt.add(p, 10);
        int less = (int) Math.ceil(10 * SpindleTuning.COLLECTS_HURRIED);
        h.assertTrue(owes(p, FULL) && FateDebt.collectsIn(p) == whole - 1 - less, "Before its first second: " + FateDebt.collectsIn(p) + " left");
        U.setMode(p.getMainHandItem(), UNSEALED);
        FateDebt.add(p, 10);
        less += (int) Math.ceil(10 * SpindleTuning.DEBT_UNSEALED * SpindleTuning.COLLECTS_HURRIED);
        h.assertTrue(FateDebt.collectsIn(p) == whole - 1 - less, "Twice as much unsealed: " + FateDebt.collectsIn(p) + " left");
        float health = p.getHealth();
        FateDebt.add(p, 1000);
        h.assertTrue(FateDebt.collectsIn(p) == 1 && p.getHealth() == health, "At the most it comes with the next second");
        seconds(p, 1);
        h.assertTrue(p.getHealth() < health && owes(p, FULL * SpindleTuning.COLLECTED_DEBT_LEFT), "And then it does");
        BentFate.end(p);
        h.succeed();
    }

    /** Plain enemies pay only so much in a minute, all together; whoever is strong pays in full. */
    private static void plainMinute(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        float most = SpindleTuning.KILL_PAYS_PLAIN_MINUTE, paid = 0;
        for (int i = 0; i < 20; i++) paid += FateDebt.ofThisMinute(p, SpindleTuning.KILL_PAYS);
        h.assertTrue(TestKit.near(paid, most) && FateDebt.ofThisMinute(p, SpindleTuning.KILL_PAYS) == 0, "Twenty of them: " + most + ", got " + paid);
        FateDebt.set(p, FULL / 2);
        ServerLevel sl = h.getLevel();
        husk(h).hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(owes(p, FULL / 2), "One more pays nothing, " + FateDebt.debt(p));
        TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 400, 400).hurtServer(sl, sl.damageSources().playerAttack(p), 10000f);
        h.assertTrue(owes(p, Math.max(0, FULL / 2 - SpindleTuning.KILL_PAYS_BOSS)), "A boss pays all the same, " + FateDebt.debt(p));
        h.succeed();
    }

    private static void fateCollects(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        goldenHearts(p);
        Mob foe = husk(h);
        FateThreads.gather(p, foe, 3);
        h.assertTrue(FateThreads.count(p, foe) == 3, "Three threads held");
        FateDebt.set(p, FULL);
        seconds(p, SpindleTuning.COLLECTS_AFTER_SECONDS - 1);
        h.assertTrue(p.getHealth() == p.getMaxHealth() && FateDebt.collectsIn(p) == 1, "One second left: nothing yet");
        seconds(p, 1);
        float left = p.getMaxHealth() * (1 - SpindleTuning.COLLECTED_SHARE);
        h.assertTrue(TestKit.near(p.getHealth(), left, .01), "Past armour and golden hearts: " + left + " left, got " + p.getHealth());
        h.assertTrue(SparingWither.isOn(p) && BentFate.isWrong(p), "They wither, and nothing goes right");
        h.assertTrue(FateThreads.count(p, foe) == 0, "Every thread is cut");
        h.assertTrue(owes(p, FULL * SpindleTuning.COLLECTED_DEBT_LEFT) && FateDebt.collectsIn(p) == -1, "Some of the debt is left, and no clock");
        seconds(p, 5);
        h.assertTrue(TestKit.near(p.getHealth(), left, .01), "It collects once");
        BentFate.end(p);
        h.succeed();
    }

    /** Never the last heart, and what comes after it never the last half. */
    private static void collectsSurvived(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        p.setHealth(3);
        FateDebt.collect(UniquenessTestKit.wielder(p, U));
        h.assertTrue(TestKit.near(p.getHealth(), SpindleTuning.COLLECTED_LEAVES), "A heart is left, got " + p.getHealth());
        for (int i = 0; i < 10; i++) wither(p, 1);
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), SparingWither.LEAVES), "The withering stops too, at " + p.getHealth());
        FateDebt.collect(UniquenessTestKit.wielder(p, U));
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), SparingWither.LEAVES), "There is nothing more to take");
        BentFate.end(p);
        h.succeed();
    }

    /** Strong blood is worth the most; a herd, a servant and a summon nothing. */
    private static void killWorth(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        BlockPos at = new BlockPos(1, 1, 1);
        float plain = FateDebt.worth(p, husk(h));
        h.assertTrue(TestKit.near(plain, SpindleTuning.KILL_PAYS), "A plain enemy: a little, got " + plain);
        float tough = FateDebt.worth(p, TestKit.dummy(h, EntityTypes.HUSK, at, 140, 140));
        h.assertTrue(tough > plain && tough <= SpindleTuning.KILL_PAYS_MOST, "A tough one: more, got " + tough);
        float boss = FateDebt.worth(p, TestKit.dummy(h, EntityTypes.HUSK, at, 400, 400));
        h.assertTrue(boss == SpindleTuning.KILL_PAYS_BOSS, "A boss: the most, got " + boss);
        Mob beyonder = husk(h);
        h.assertTrue(BeyonderMobs.make(beyonder, "Justiciar", 7), "A Beyonder");
        float strong = FateDebt.worth(p, beyonder);
        h.assertTrue(strong >= SpindleTuning.KILL_PAYS_EQUAL && strong <= boss, "A Beyonder above them: a lot, got " + strong);
        h.assertTrue(FateDebt.worth(p, TestKit.dummy(h, EntityTypes.COW, at)) == 0, "No herd");
        h.assertTrue(FateDebt.worth(p, TestKit.dummy(h, EntityTypes.VILLAGER, at)) == 0, "Nor a villager");
        Mob mine = husk(h), called = husk(h);
        h.assertTrue(Marionette.control(mine, p, 600) && Marionette.summon(called, p, 600), "Two servants");
        h.assertTrue(FateDebt.worth(p, mine) == 0 && FateDebt.worth(p, called) == 0, "Nor their own servants");
        h.assertTrue(FateDebt.worth(p, p) == 0, "Nor they themselves");
        h.succeed();
    }

    /** A real kill, with the spindle on them. */
    private static void killPays(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        ServerLevel sl = h.getLevel();
        FateDebt.set(p, FULL);
        seconds(p, 3);
        Mob foe = husk(h);
        foe.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(!foe.isAlive() && owes(p, FULL - SpindleTuning.KILL_PAYS), "It fell, and paid, got " + FateDebt.debt(p));
        h.assertTrue(FateDebt.collectsIn(p) == -1, "The clock does not count any more");
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        cow.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(!cow.isAlive() && owes(p, FULL - SpindleTuning.KILL_PAYS), "A cow pays nothing");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        husk(h).hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(owes(p, FULL - SpindleTuning.KILL_PAYS), "Nor what they kill without the spindle");
        h.succeed();
    }

    private static void debtDeath(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        FateDebt.set(p, FULL);
        seconds(p, 10);
        FateSpindle.end(p, FateSpindle.End.SEALED);
        h.assertTrue(owes(p, FULL) && FateDebt.collectsIn(p) > 0, "Sealing it changes nothing");
        FateSpindle.end(p, FateSpindle.End.DEATH);
        h.assertTrue(owes(p, FULL * SpindleTuning.DEATH_LEAVES_DEBT) && FateDebt.collectsIn(p) == -1, "A death stops the clock and leaves some of the debt");
        h.succeed();
    }

    // =========================
    // Fate's Backlash
    // =========================

    /** Health past armour, a Wither, and no blow: no fight begins of it. */
    private static void backlashSealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        goldenHearts(p);
        SpindleFoes.forget(p);
        float whole = p.getMaxHealth();
        h.assertTrue(Backlash.canPay(p, 3) && Backlash.pay(p, 3), "They can pay");
        h.assertTrue(TestKit.near(p.getHealth(), whole - 3) && TestKit.near(p.getAbsorptionAmount(), 4), "Three health, golden hearts untouched, got " + p.getHealth());
        h.assertTrue(SparingWither.isOn(p), "And Wither");
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole), "Sealed: no thread is torn");
        h.assertTrue(!SpindleFoes.inFight(p) && p.getLastDamageSource() == null, "It was no blow");
        p.removeEffect(MobEffects.WITHER);
        float took = Backlash.take(p, 5, Backlash.Kind.HEALTH);
        h.assertTrue(TestKit.near(took, 5) && TestKit.near(p.getHealth(), whole - 8) && !p.hasEffect(MobEffects.WITHER), "Health alone, no Wither");
        bag(p);
        h.assertTrue(TestKit.near(Backlash.take(p, 4, Backlash.Kind.HEALTH), 4 * SpindleTuning.CARRIED_POWER), "Dormant: half");
        h.succeed();
    }

    /** Too little left: nothing is taken. Taken without asking, half a heart is left. */
    private static void backlashRefuses(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        float whole = p.getMaxHealth();
        p.setHealth(3);
        h.assertTrue(!Backlash.canPay(p, 3) && !Backlash.pay(p, 3), "Three of three: no");
        h.assertTrue(p.getHealth() == 3 && !p.hasEffect(MobEffects.WITHER) && TestKit.near(p.getMaxHealth(), whole), "Nothing was taken");
        h.assertTrue(TestKit.near(Backlash.take(p, 50, Backlash.Kind.HEALTH), 3 - SpindleTuning.BACKLASH_LEAVES), "Fifty of three: what there is");
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), SpindleTuning.BACKLASH_LEAVES), "Half a heart is left");
        p.setHealth(4);
        h.assertTrue(Backlash.pay(p, 3) && TestKit.near(p.getHealth(), 1), "Three of four: yes");
        h.succeed();
    }

    private static void backlashSpares(GameTestHelper h) {
        ServerPlayer none = TestKit.player(h, "spindle-none"), creative = bearer(h, Hold.HAND, UNSEALED);
        creative.setGameMode(GameType.CREATIVE);
        for (ServerPlayer p : List.of(none, creative)) {
            float whole = p.getMaxHealth();
            p.setHealth(3);
            h.assertTrue(Backlash.canPay(p, 10) && Backlash.pay(p, 10) && Backlash.take(p, 10, Backlash.Kind.WEAVE) == 0, "Spared: it goes off, for nothing");
            h.assertTrue(p.getHealth() == 3 && !p.hasEffect(MobEffects.WITHER) && TestKit.near(p.getMaxHealth(), whole), "And nothing is gone");
        }
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        h.assertTrue(Backlash.pay(p, 0) && !p.hasEffect(MobEffects.WITHER) && MaxHealthDrain.lasting(p, Backlash.TORN_HEARTS) == 0, "A price of nothing is no price");
        h.succeed();
    }

    private static void backlashCost(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        Mob near = husk(h), boss = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 400, 400);
        h.assertTrue(TestKit.near(Backlash.costFor(p, near, 3), 3) && Backlash.costFor(p, null, 3) == 3, "Near: the plain cost");
        h.assertTrue(TestKit.near(Backlash.costFor(p, boss, 3), 3 * SpindleTuning.BACKLASH_BOSS), "A boss: more");
        double from = SpindleTuning.BACKLASH_NEAR, to = SpindleTuning.BACKLASH_FAR;
        try {
            SpindleTuning.BACKLASH_NEAR = -1000;                                            // everything is far now
            SpindleTuning.BACKLASH_FAR = 0;
            h.assertTrue(TestKit.near(Backlash.costFor(p, near, 3), 3 * (1 + SpindleTuning.BACKLASH_FAR_MORE), .01), "Far off: more, got " + Backlash.costFor(p, near, 3));
        } finally {
            SpindleTuning.BACKLASH_NEAR = from;
            SpindleTuning.BACKLASH_FAR = to;
        }
        h.succeed();
    }

    /** Half a heart each, not given back by putting it away, nor by a night with it. */
    private static void tornThreads(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        float whole = p.getMaxHealth();
        Backlash.pay(p, 1);
        Backlash.pay(p, 1);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 2 * SpindleTuning.TORN_PER_PRICE), "Two prices, two halves, got " + p.getMaxHealth());
        Backlash.take(p, 1, Backlash.Kind.HEALTH);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 2 * SpindleTuning.TORN_PER_PRICE), "Health alone tears nothing");
        bag(p);
        Backlash.pay(p, 1);
        float torn = whole - (2 + SpindleTuning.CARRIED_POWER) * SpindleTuning.TORN_PER_PRICE;
        h.assertTrue(TestKit.near(p.getMaxHealth(), torn), "Dormant: half as much, got " + p.getMaxHealth());
        NightSlept.slept(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), torn), "A night with the spindle on them mends nothing");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        MaxHealthDrain.settle(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), torn), "Nor does putting it away");
        NightSlept.slept(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole), "A night far from it does, got " + p.getMaxHealth());
        h.succeed();
    }

    private static void tornFloor(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        for (int i = 0; i < 40; i++) {
            p.setHealth(p.getMaxHealth());
            Backlash.pay(p, 1);
        }
        h.assertTrue(TestKit.near(p.getMaxHealth(), SpindleTuning.TORN_LEAVES), "Never under " + SpindleTuning.TORN_LEAVES + ", got " + p.getMaxHealth());
        h.succeed();
    }

    /** A night far from the spindle forgives some of the debt, and stops the clock. */
    private static void night(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        FateDebt.set(p, FULL);
        seconds(p, 5);
        NightSlept.slept(p);
        h.assertTrue(owes(p, FULL) && FateDebt.collectsIn(p) > 0, "With it on them: nothing");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        NightSlept.slept(p);
        h.assertTrue(owes(p, FULL - SpindleTuning.NIGHT_PAYS) && FateDebt.collectsIn(p) == -1, "Far from it: some is forgiven, got " + FateDebt.debt(p));
        h.succeed();
    }

    // =========================
    // SparingWither (status/)
    // =========================

    private static void sparingWither(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-wither");
        h.assertTrue(!SparingWither.isOn(p) && SparingWither.apply(p, 200, 0) && SparingWither.isOn(p), "It withers");
        p.setHealth(3);
        wither(p, 1);
        h.assertTrue(TestKit.near(p.getHealth(), 2), "It hurts like any other, got " + p.getHealth());
        wither(p, 1);
        wither(p, 1);
        wither(p, 5);
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), SparingWither.LEAVES), "Never the last half heart, got " + p.getHealth());
        SparingWither.apply(p, 40, 0);
        MobEffectInstance on = p.getEffect(MobEffects.WITHER);
        h.assertTrue(on != null && on.getDuration() > 40, "A shorter one cuts nothing short");
        p.removeEffect(MobEffects.WITHER);
        h.assertTrue(!SparingWither.isOn(p), "Milk ends it");
        h.assertTrue(!SparingWither.apply(p, 0, 0) && !p.hasEffect(MobEffects.WITHER), "No time, no Wither");
        ServerPlayer quick = TestKit.player(h, "spindle-quick");
        UUID id = quick.getUUID();
        EffectDuration.addRule((one, effect) -> one.getUUID().equals(id) ? .5 : 1);
        h.assertTrue(SparingWither.apply(quick, 200, 0) && SparingWither.isOn(quick) && quick.getEffect(MobEffects.WITHER).getDuration() == 100, "Half as long on whoever shakes it off sooner, and as harmless");
        h.succeed();
    }

    /** Someone else's Wither is as deadly as ever, before ours and after it. */
    private static void otherWither(GameTestHelper h) {
        Mob before = husk(h), after = husk(h);
        before.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
        h.assertTrue(!SparingWither.apply(before, 200, 0) && !SparingWither.isOn(before), "One is on it already: that one stays what it is");
        MobEffectInstance on = before.getEffect(MobEffects.WITHER);
        h.assertTrue(on != null && on.getDuration() <= 100, "Nor does it last longer");
        h.assertTrue(SparingWither.apply(after, 100, 0), "Ours");
        after.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
        h.assertTrue(!SparingWither.isOn(after), "A real one takes over");
        ServerLevel sl = h.getLevel();
        after.setHealth(1);
        after.hurtServer(sl, sl.damageSources().wither(), 5);
        h.assertTrue(!after.isAlive(), "And kills");
        h.succeed();
    }
}
