package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.combat.History;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.StandardMeter;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKey;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Fool's Mask core (part 1): registration, the Sequence gate, worn-only powers, the
 * passive key rules, FoolState. Run with -PfoolTests (every fool_* test, the other parts' too).
 */
public final class FoolGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fool_registered", () -> FoolGameTests::registered);
        FUNCTIONS.register("fool_gate", () -> FoolGameTests::gate);
        FUNCTIONS.register("fool_worn_only", () -> FoolGameTests::wornOnly);
        FUNCTIONS.register("fool_passive_key", () -> FoolGameTests::passiveKey);
        FUNCTIONS.register("fool_wishes", () -> FoolGameTests::wishes);
        FUNCTIONS.register("fool_worn_streak", () -> FoolGameTests::wornStreak);
        FUNCTIONS.register("fool_bizarreness", () -> FoolGameTests::bizarreness);
        FUNCTIONS.register("fool_health_ago", () -> FoolGameTests::healthAgo);
    }
    private FoolGameTests() {}

    private static final Uniqueness U = Fool.UNIQUENESS;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, "fool-test");
        U.reset(p);
        FoolState.resetWorn(p);
        return p;
    }

    private static Wielder wielder(ServerPlayer p) { return UniquenessTestKit.wielder(p, U); }

    /** The item, its shape as a Uniqueness, its drop and the core boon first. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.FOOL.get())), "ModItems.FOOL is the Fool's Mask");
        h.assertTrue(Fool.ID.equals(U.id()), "Its id is 'fool' (the look finds it by that)");
        h.assertTrue(U.isPassive() && U.isWorn() && U.onlyWhenWorn(), "Passive, worn, works only when worn");
        h.assertTrue(U.wornSlot() == EquipmentSlot.HEAD, "Worn on the head");
        h.assertTrue(U.ownPowers().isEmpty() && U.pathways().isEmpty(), "It lends nothing to cast");
        h.assertTrue(U.levels().size() == 4 && "Bizarreness".equals(U.meter()), "Four Bizarreness levels");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == Fool.CORE, "FoolCore is its first boon");
        var drop = BeyonderMobRules.UNIQUENESSES.get("Attendant Of Mysteries");
        h.assertTrue(drop != null && drop.get() == ModItems.FOOL.get(), "Fool Pathway bosses drop it");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        h.succeed();
    }

    /** Sequence 9-7 at once, 6-3 Odd, 2-1 Bizarre, 0 Unravelling; requiredLevel reads the same gate. */
    private static void gate(GameTestHelper h) {
        int[][] expected = {{9, 0}, {8, 0}, {7, 0}, {6, 1}, {5, 1}, {4, 1}, {3, 1}, {2, 2}, {1, 2}, {0, 3}};
        for (int[] e : expected) {
            h.assertTrue(Fool.gate(e[0]) == e[1], "Sequence " + e[0] + " needs level " + e[1]);
            h.assertTrue(U.requiredLevel(e[0]) == e[1], "requiredLevel agrees for Sequence " + e[0]);
        }
        h.assertTrue(U.noReturnFrom() == Fool.UNRAVELLING, "No return from Unravelling");
        h.succeed();
    }

    /** Worn: powers and full prices. Carried: no powers, prices at INVENTORY_SHARE. has() follows the meter. */
    private static void wornOnly(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY);
        Wielder carried = wielder(p);
        h.assertTrue(carried.carried() && !carried.empowered(), "Carried, its powers sleep");
        h.assertTrue(TestKit.near(carried.strength(), Fool.INVENTORY_SHARE), "Carried, its prices are halved");
        h.assertTrue(!Fool.wearing(p) && !Fool.has(p, 9), "Not worn, not even Sequence 9");

        p.getInventory().clearContent();
        UniquenessTestKit.give(p, U, Hold.WORN, 0);
        Wielder worn = wielder(p);
        h.assertTrue(Fool.wearing(p) && worn.worn() && worn.empowered(), "Worn, its powers work");
        h.assertTrue(TestKit.near(worn.strength(), 1), "Worn, full strength");
        h.assertTrue(Fool.has(p, 9) && Fool.has(p, 7), "Sequence 9-7 from the start");
        h.assertTrue(!Fool.has(p, 5) && !Fool.has(p, 2), "Sequence 6 and up wait");
        U.setCorruption(p, StandardMeter.from(Fool.ODD));
        h.assertTrue(Fool.has(p, 5) && Fool.has(p, 3) && !Fool.has(p, 2), "Odd wakes Sequence 6-3");
        U.setCorruption(p, StandardMeter.from(Fool.BIZARRE));
        h.assertTrue(Fool.has(p, 2) && Fool.has(p, 1), "Bizarre wakes Sequence 2-1");
        U.reset(p);
        h.succeed();
    }

    /** R passes the mask by, worn or held; right-click in hand puts it on and the old helmet comes to the hand. */
    private static void passiveKey(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.WORN);
        h.assertTrue(UniquenessKey.candidates(p).stream().noneMatch(c -> c.uniqueness() == U), "Worn, R never picks it");
        h.assertTrue(!UniquenessKey.press(p.level(), p, false), "R does nothing with only the mask");

        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        ItemStack mask = new ItemStack(ModItems.FOOL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, mask);
        h.assertTrue(UniquenessKey.candidates(p).stream().noneMatch(c -> c.uniqueness() == U), "Held, R never picks it");
        ((SealedArtifactItem) mask.getItem()).useFrom(p.level(), p, mask, false);
        h.assertTrue(Fool.wearing(p), "Right-click in hand puts it on");
        h.assertTrue(p.getMainHandItem().is(Items.IRON_HELMET), "The helmet it replaced is in the hand");
        U.reset(p);
        h.succeed();
    }

    /** Wishes add up to the cap and are spent only when there are enough. */
    private static void wishes(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.WORN);
        FoolState.of(p).remove(FoolState.WISHES);
        h.assertTrue(FoolState.wishes(p) == 0, "No wishes at first");
        h.assertTrue(FoolState.addWishes(p, 3) == 3, "Three wishes");
        h.assertTrue(!FoolState.spendWishes(p, 4) && FoolState.wishes(p) == 3, "Cannot spend four of three");
        h.assertTrue(FoolState.spendWishes(p, 2) && FoolState.wishes(p) == 1, "Spends two");
        FoolState.addWishes(p, 1000);
        h.assertTrue(FoolState.wishes(p) == FoolState.MAX_WISHES, "Capped at MAX_WISHES");
        FoolState.addWishes(p, -1000);
        h.assertTrue(FoolState.wishes(p) == 0, "Never below zero");
        h.succeed();
    }

    /** The streak grows only while worn and starts over after a long break. */
    private static void wornStreak(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.WORN);
        UniquenessTestKit.seconds(p, U, 5);
        h.assertTrue(FoolState.wornSeconds(p) == 5, "Five seconds worn");

        ItemStack mask = p.getItemBySlot(EquipmentSlot.HEAD);
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.getInventory().add(mask);
        UniquenessTestKit.seconds(p, U, 3);
        h.assertTrue(FoolState.wornSeconds(p) == 5, "Merely carried, the streak waits");

        FoolState.of(p).putLong(FoolState.WORN_LAST, p.level().getGameTime() - FoolState.WORN_BREAK_TICKS - 1);
        h.assertTrue(FoolState.wornSeconds(p) == 0, "After a long break it starts over");
        U.reset(p);
        h.succeed();
    }

    /** bizarre() adds by the wielder's strength (half when carried) and takes away whole. */
    private static void bizarreness(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.WORN);
        FoolState.bizarre(p, 10);
        h.assertTrue(TestKit.near(FoolState.bizarreness(p), 10), "Worn: +10");
        FoolState.bizarre(p, -4);
        h.assertTrue(TestKit.near(FoolState.bizarreness(p), 6), "A negative amount takes away");

        ItemStack mask = p.getItemBySlot(EquipmentSlot.HEAD);
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.getInventory().add(mask);
        FoolState.bizarre(p, 10);
        h.assertTrue(TestKit.near(FoolState.bizarreness(p), 6 + 10 * Fool.INVENTORY_SHARE), "Carried: half");
        FoolState.bizarre(p, 1000);
        h.assertTrue(TestKit.near(FoolState.bizarreness(p), 100), "Never above 100");
        U.reset(p);
        h.succeed();
    }

    /** healthAgo reads History: as far back as it goes, the health now when it has nothing. */
    private static void healthAgo(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.WORN);
        History.forget(p);
        p.setHealth(15);
        h.assertTrue(TestKit.near(FoolState.healthAgo(p, 10), 15), "No record: the health now");
        p.setHealth(20);
        History.write(p);                                          // History writes on even ticks: one of these two is
        h.runAfterDelay(1, () -> {
            History.write(p);
            p.setHealth(6);
            h.assertTrue(TestKit.near(FoolState.healthAgo(p, 10), 20), "As far back as the record goes");
            History.forget(p);
            U.reset(p);
            h.succeed();
        });
    }
}
