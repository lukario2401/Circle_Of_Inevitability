package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.NightSlept;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for what The Last Hourglass takes (part 10): the four downsides and the four unsealed prices, held
 * and dormant, sealed and unsealed; what only a full night's sleep gives back; and the shared helpers made for them
 * (Rot.hold, MaxHealthDrain.last, NightSlept, Healing.isNatural). Numbers are read from HourglassTuning.
 * Run with -PonlyTests=last_hourglass.
 */
public final class LastHourglassDownsideGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_prices_listed", () -> LastHourglassDownsideGameTests::listed);
        FUNCTIONS.register("last_hourglass_one_way_for_you", () -> LastHourglassDownsideGameTests::oneWay);
        FUNCTIONS.register("last_hourglass_one_way_dormant", () -> LastHourglassDownsideGameTests::oneWayDormant);
        FUNCTIONS.register("last_hourglass_slow_start", () -> LastHourglassDownsideGameTests::slowStart);
        FUNCTIONS.register("last_hourglass_aging", () -> LastHourglassDownsideGameTests::aging);
        FUNCTIONS.register("last_hourglass_aging_dormant", () -> LastHourglassDownsideGameTests::agingDormant);
        FUNCTIONS.register("last_hourglass_aging_stays", () -> LastHourglassDownsideGameTests::agingStays);
        FUNCTIONS.register("last_hourglass_aging_stops", () -> LastHourglassDownsideGameTests::agingStops);
        FUNCTIONS.register("last_hourglass_food_rots", () -> LastHourglassDownsideGameTests::foodRots);
        FUNCTIONS.register("last_hourglass_food_spared", () -> LastHourglassDownsideGameTests::foodSpared);
        FUNCTIONS.register("last_hourglass_gear_wears", () -> LastHourglassDownsideGameTests::gearWears);
        FUNCTIONS.register("last_hourglass_gear_never_breaks", () -> LastHourglassDownsideGameTests::gearNeverBreaks);
        FUNCTIONS.register("last_hourglass_lost_for_good", () -> LastHourglassDownsideGameTests::lostForGood);
        FUNCTIONS.register("last_hourglass_lost_floor", () -> LastHourglassDownsideGameTests::lostFloor);
        FUNCTIONS.register("last_hourglass_no_healing", () -> LastHourglassDownsideGameTests::noHealing);
        FUNCTIONS.register("last_hourglass_golden_apple", () -> LastHourglassDownsideGameTests::goldenApple);
        FUNCTIONS.register("last_hourglass_spares_nobody", () -> LastHourglassDownsideGameTests::sparesNobody);
        FUNCTIONS.register("last_hourglass_bystanders", () -> LastHourglassDownsideGameTests::bystanders);
        FUNCTIONS.register("last_hourglass_hours_age", () -> LastHourglassDownsideGameTests::hoursAge);
        FUNCTIONS.register("last_hourglass_creative_pays_nothing", () -> LastHourglassDownsideGameTests::creative);
        FUNCTIONS.register("last_hourglass_not_carried_costs_nothing", () -> LastHourglassDownsideGameTests::notCarried);
        FUNCTIONS.register("last_hourglass_night_slept", () -> LastHourglassDownsideGameTests::nightSlept);
        FUNCTIONS.register("last_hourglass_rot_hold", () -> LastHourglassDownsideGameTests::rotHold);
        FUNCTIONS.register("last_hourglass_rot_hold_rest", () -> LastHourglassDownsideGameTests::rotHoldRest);
        FUNCTIONS.register("last_hourglass_rot_hold_death", () -> LastHourglassDownsideGameTests::rotHoldDeath);
        FUNCTIONS.register("last_hourglass_rot_hold_none", () -> LastHourglassDownsideGameTests::rotHoldNone);
        FUNCTIONS.register("last_hourglass_lasting_drain", () -> LastHourglassDownsideGameTests::lastingDrain);
    }
    private LastHourglassDownsideGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final int SEALED = LastHourglass.SEALED, UNSEALED = LastHourglass.UNSEALED;
    /** Inside the test's own cage, so that a neighbour's mobs do not count. */
    private static final double HERE = 2.4;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        return UniquenessTestKit.bearer(h, U, hold, mode, "hourglass-price");
    }

    /** Dormant: in the bag, not in the slot of the main hand (where Inventory.add would put it first). */
    private static ServerPlayer carrier(GameTestHelper h, int mode) {
        ServerPlayer p = TestKit.player(h, "hourglass-bag");
        carry(p, mode);
        return p;
    }

    private static void carry(ServerPlayer p, int mode) {
        ItemStack glass = new ItemStack(U.item());
        U.setMode(glass, mode);
        p.getInventory().setItem(20, glass);
    }

    private static Wielder wielder(ServerPlayer p) {
        return UniquenessTestKit.wielder(p, U);
    }

    /** This many seconds of one downside alone, in a fight. */
    private static void fighting(ServerPlayer p, UniquenessDrawback one, int seconds) {
        HourglassFoes.fought(p);
        for (int i = 0; i < seconds; i++) one.second(wielder(p));
    }

    private static Mob husk(GameTestHelper h) {
        return TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 40);
    }

    /** With NO_HEALING_RANGE inside the cage. */
    private static void near(Runnable body) {
        double range = HourglassTuning.NO_HEALING_RANGE;
        HourglassTuning.NO_HEALING_RANGE = HERE;
        try {
            body.run();
        } finally {
            HourglassTuning.NO_HEALING_RANGE = range;
        }
    }

    /** What ten real ticks on a full stomach heal. */
    private static float mends(ServerPlayer p) {
        p.setHealth(5);
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(20);
        for (int i = 0; i < 10; i++) p.doTick();
        return p.getHealth() - 5;
    }

    /** What is left of a blow of 10. */
    private static float blow(ServerPlayer p, LivingEntity victim) {
        LivingHurtEvent event = new LivingHurtEvent(victim, p.level().damageSources().playerAttack(p), 10);
        HourglassPrices.onHourglassSlowBlow(event);
        return event.getAmount();
    }

    private static int count(ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.is(item)) n += stack.getCount();
        }
        return n;
    }

    // =========================
    // The downsides
    // =========================

    private static void listed(GameTestHelper h) {
        List<UniquenessDrawback> all = List.of(HourglassPrices.ONE_WAY, HourglassPrices.SLOW_START, HourglassPrices.AGES, HourglassPrices.DECAYS,
                HourglassPrices.LOST_FOR_GOOD, HourglassPrices.NO_HEALING, HourglassPrices.SPARES_NOBODY, HourglassPrices.HOURS_AGE);
        for (int i = 0; i < all.size(); i++) {
            UniquenessDrawback one = all.get(i);
            String name = one.getClass().getSimpleName();
            h.assertTrue(U.drawbacks().contains(one), name + " is on the hourglass");
            h.assertTrue(!one.describe().getString().isBlank(), name + " has its line");
            h.assertTrue(one.appliesAt(UNSEALED) == (i != 0), name + " unsealed: " + (i != 0));
            h.assertTrue(one.appliesAt(SEALED) == (i < 4), name + " sealed: " + (i < 4));
        }
        h.succeed();
    }

    /** Sealed: with a foe near the body does not mend, a spell still heals; alone it mends. */
    private static void oneWay(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        near(() -> {
            h.assertTrue(mends(p) > 0, "Nobody near: a full stomach heals");
            Mob foe = husk(h);
            float mended = mends(p);
            h.assertTrue(TestKit.near(mended, 0), "A foe near: nothing, got " + mended);
            h.assertTrue(Healing.apply(p, 3) == 3, "A spell still heals");
            p.setHealth(5);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            for (int i = 0; i < 50; i++) p.doTick();
            h.assertTrue(p.getHealth() > 5, "So does a potion");
            p.removeEffect(MobEffects.REGENERATION);
            foe.discard();
            h.assertTrue(mends(p) > 0, "Gone: it heals again");
        });
        h.succeed();
    }

    private static void oneWayDormant(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-price");
        near(() -> {
            husk(h);
            float whole = mends(p);
            carry(p, SEALED);
            float half = mends(p);
            h.assertTrue(whole > 0 && TestKit.near(half, whole * (1 - HourglassTuning.CARRIED_POWER), .01),
                    "Dormant: " + whole + " becomes half, got " + half);
        });
        h.succeed();
    }

    /** The first blow and the first seconds are weak, later ones and blows at an animal are not. */
    private static void slowStart(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        Mob foe = husk(h), cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        float weak = 10 * (1 - HourglassTuning.SLOW_START_LESS);
        h.assertTrue(TestKit.near(blow(p, cow), 10), "A cow is no fight");
        h.assertTrue(TestKit.near(blow(p, foe), weak), "The blow that begins the fight is weak, got " + blow(p, foe));
        HourglassFoes.fought(p);
        h.assertTrue(TestKit.near(blow(p, foe), weak), "So are those after it");
        U.setMode(p.getMainHandItem(), UNSEALED);
        h.assertTrue(TestKit.near(blow(p, foe), weak), "Unsealed too");
        int seconds = HourglassTuning.SLOW_START_SECONDS;
        HourglassTuning.SLOW_START_SECONDS = 0;
        try {
            h.assertTrue(TestKit.near(blow(p, foe), 10), "Its first seconds over: whole");
        } finally {
            HourglassTuning.SLOW_START_SECONDS = seconds;
        }
        ServerPlayer carrier = carrier(h, SEALED);
        float half = 10 * (1 - HourglassTuning.SLOW_START_LESS * HourglassTuning.CARRIED_POWER);
        h.assertTrue(TestKit.near(blow(carrier, foe), half), "Dormant: half of it");
        h.succeed();
    }

    /** A minute of fighting, counted over fights, is AGING_PER_MINUTE Rot; peace costs nothing. */
    private static void aging(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        for (int i = 0; i < 90; i++) HourglassPrices.AGES.second(wielder(p));
        h.assertTrue(Rot.of(p) == 0, "No fight, no aging");
        fighting(p, HourglassPrices.AGES, 30);
        HourglassFoes.forget(p);
        HourglassPrices.AGES.second(wielder(p));
        fighting(p, HourglassPrices.AGES, 29);
        h.assertTrue(Rot.of(p) == 0, "59 seconds: not yet");
        fighting(p, HourglassPrices.AGES, 1);
        h.assertTrue(TestKit.near(Rot.of(p), HourglassTuning.AGING_PER_MINUTE), "A minute over two fights, got " + Rot.of(p));
        h.assertTrue(TestKit.near(Rot.held(p, HourglassPrices.AGING), HourglassTuning.AGING_PER_MINUTE), "All of it held");
        h.succeed();
    }

    private static void agingDormant(GameTestHelper h) {
        ServerPlayer p = carrier(h, SEALED);
        int needs = Math.round(60 / HourglassTuning.CARRIED_POWER);
        fighting(p, HourglassPrices.AGES, needs - 1);
        h.assertTrue(Rot.of(p) == 0, "Dormant: not before " + needs + " s");
        fighting(p, HourglassPrices.AGES, 1);
        h.assertTrue(TestKit.near(Rot.of(p), HourglassTuning.AGING_PER_MINUTE), "Then as much as held, got " + Rot.of(p));
        h.succeed();
    }

    /** Nothing but a full night's sleep takes it away, and that takes nothing else. */
    private static void agingStays(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        HourglassPrices.age(p, 5);
        Rot.addExactly(p, null, 10);
        Rot.purify(p, null);
        h.assertTrue(TestKit.near(Rot.of(p), 5), "Purified down to the aging, got " + Rot.of(p));
        Rot.clear(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.seconds(p, U, 5);
        h.assertTrue(TestKit.near(Rot.of(p), 5), "Not cleared, not put away");
        Rot.addExactly(p, null, 3);
        NightSlept.slept(p);
        h.assertTrue(TestKit.near(Rot.of(p), 3) && Rot.held(p) == 0, "Slept without the glass on them: only the aging goes, got " + Rot.of(p));
        h.succeed();
    }

    private static void agingStops(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        float stops = HourglassTuning.AGING_STOPS_AT;
        Rot.addExactly(p, null, stops - .5f);
        fighting(p, HourglassPrices.AGES, 180);
        HourglassPrices.HOURS_AGE.turned(p, Hours.Hour.NOON);
        h.assertTrue(TestKit.near(Rot.of(p), stops, .01), "It stops at " + stops + ", got " + Rot.of(p));
        Rot.addExactly(p, null, 10);
        HourglassPrices.age(p, 5);
        h.assertTrue(TestKit.near(Rot.of(p), stops + 10, .01), "What foes add on top is theirs alone, got " + Rot.of(p));
        HourglassPrices.age(p, 100);
        h.assertTrue(Rot.held(p) <= stops + .01 && TestKit.near(Rot.of(p), stops + 10, .01) && p.isAlive(), "Nor is more ever held");
        h.succeed();
    }

    // =========================
    // Everything decays
    // =========================

    /** One of a stack at a time, half as often dormant. */
    private static void foodRots(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        p.getInventory().add(new ItemStack(Items.BREAD, 5));
        for (int i = 0; i < HourglassTuning.FOOD_ROTS_SECONDS - 1; i++) HourglassPrices.DECAYS.second(wielder(p));
        h.assertTrue(count(p, Items.BREAD) == 5, "Not yet");
        HourglassPrices.DECAYS.second(wielder(p));
        h.assertTrue(count(p, Items.BREAD) == 4 && count(p, Items.ROTTEN_FLESH) == 1, "One of five has rotted");
        ServerPlayer carrier = carrier(h, SEALED);
        carrier.getInventory().add(new ItemStack(Items.APPLE));
        for (int i = 0; i < HourglassTuning.FOOD_ROTS_SECONDS; i++) HourglassPrices.DECAYS.second(wielder(carrier));
        h.assertTrue(count(carrier, Items.APPLE) == 1, "Dormant: not in the same time");
        for (int i = 0; i < Math.round(HourglassTuning.FOOD_ROTS_SECONDS / HourglassTuning.CARRIED_POWER) - HourglassTuning.FOOD_ROTS_SECONDS; i++)
            HourglassPrices.DECAYS.second(wielder(carrier));
        h.assertTrue(count(carrier, Items.APPLE) == 0 && count(carrier, Items.ROTTEN_FLESH) == 1, "But in twice the time");
        h.succeed();
    }

    private static void foodSpared(GameTestHelper h) {
        for (Item item : new Item[]{Items.BREAD, Items.COOKED_BEEF, Items.APPLE, Items.CARROT})
            h.assertTrue(EverythingDecaysDrawback.spoils(new ItemStack(item)), item + " can rot");
        for (Item item : new Item[]{Items.ROTTEN_FLESH, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.DIAMOND})
            h.assertTrue(!EverythingDecaysDrawback.spoils(new ItemStack(item)), item + " can not");
        ItemStack named = new ItemStack(Items.BREAD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Grandmother's bread"));
        h.assertTrue(!EverythingDecaysDrawback.spoils(named) && !EverythingDecaysDrawback.spoils(ItemStack.EMPTY), "Nor bread with a name, nor nothing");
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        p.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 3));
        p.getInventory().add(new ItemStack(Items.ROTTEN_FLESH, 2));
        h.assertTrue(!EverythingDecaysDrawback.rotFood(p) && count(p, Items.GOLDEN_APPLE) == 3 && count(p, Items.ROTTEN_FLESH) == 2, "Nothing left to rot");
        h.succeed();
    }

    /** What a fight wears off it wears off again; peace, another item and a repair do not count. */
    private static void gearWears(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.OFF_HAND, SEALED);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        HourglassFoes.forget(p);
        EverythingDecaysDrawback.wear(p, 1);
        sword.setDamageValue(4);
        EverythingDecaysDrawback.wear(p, 1);
        h.assertTrue(sword.getDamageValue() == 4, "Out of a fight: nothing more");
        HourglassFoes.fought(p);
        sword.setDamageValue(8);
        HourglassPrices.DECAYS.second(wielder(p));
        int twice = 8 + Math.round(4 * HourglassTuning.GEAR_WEARS_MORE);
        h.assertTrue(sword.getDamageValue() == twice, "4 worn in a fight cost as much again: " + twice + ", got " + sword.getDamageValue());
        HourglassPrices.DECAYS.second(wielder(p));
        h.assertTrue(sword.getDamageValue() == twice, "Counted once");
        ItemStack other = new ItemStack(Items.DIAMOND_SWORD);
        other.setDamageValue(500);
        p.setItemInHand(InteractionHand.MAIN_HAND, other);
        HourglassPrices.DECAYS.second(wielder(p));
        h.assertTrue(other.getDamageValue() == 500, "Another sword taken in hand has not been worn");
        other.setDamageValue(504);
        EverythingDecaysDrawback.wear(p, HourglassTuning.CARRIED_POWER);
        int half = 504 + Math.round(4 * HourglassTuning.CARRIED_POWER);
        h.assertTrue(other.getDamageValue() == half, "Dormant: half as much more, got " + other.getDamageValue());
        h.succeed();
    }

    private static void gearNeverBreaks(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.OFF_HAND, SEALED);
        ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
        p.setItemInHand(InteractionHand.MAIN_HAND, sword);
        int last = sword.getMaxDamage() - 1;
        HourglassFoes.fought(p);
        EverythingDecaysDrawback.wear(p, 1);
        sword.setDamageValue(last - 1);
        EverythingDecaysDrawback.wear(p, 1);
        h.assertTrue(sword.getDamageValue() == last && p.getMainHandItem() == sword, "It stops at its last point, got " + sword.getDamageValue());
        EverythingDecaysDrawback.wear(p, 1);
        h.assertTrue(!sword.isEmpty() && sword.getDamageValue() == last, "And stays there");
        h.succeed();
    }

    // =========================
    // The unsealed prices
    // =========================

    private static void lostForGood(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        float whole = p.getMaxHealth();
        SavedByTheGlass.tell(p, SavedByTheGlass.By.ONE_VIRUS);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole), "Sealed: a save costs no heart");
        U.setMode(p.getMainHandItem(), UNSEALED);
        SavedByTheGlass.tell(p, SavedByTheGlass.By.ONE_VIRUS);
        SavedByTheGlass.tell(p, SavedByTheGlass.By.SAND_SELF);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 2 * HourglassTuning.LOST_PER_SAVE), "Two saves, two hearts, got " + p.getMaxHealth());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        MaxHealthDrain.settle(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 2 * HourglassTuning.LOST_PER_SAVE), "Putting it away gives nothing back");
        NightSlept.slept(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole), "A full night's sleep does, got " + p.getMaxHealth());
        carry(p, UNSEALED);
        SavedByTheGlass.tell(p, SavedByTheGlass.By.ONE_VIRUS);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - HourglassTuning.LOST_PER_SAVE * HourglassTuning.CARRIED_POWER), "Dormant: half a loss");
        h.succeed();
    }

    private static void lostFloor(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        for (int i = 0; i < 40; i++) SavedByTheGlass.tell(p, SavedByTheGlass.By.SAND_SELF);
        h.assertTrue(TestKit.near(p.getMaxHealth(), HourglassTuning.LOST_LEAVES), "Never under " + HourglassTuning.LOST_LEAVES + ", got " + p.getMaxHealth());
        h.succeed();
    }

    /** Unsealed: no foe is needed, and a spell heals no better than food. Dormant: half of each. */
    private static void noHealing(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-price");
        near(() -> {
            float whole = mends(p);
            UniquenessTestKit.give(p, U, Hold.OFF_HAND, UNSEALED);
            float none = mends(p);
            h.assertTrue(whole > 0 && TestKit.near(none, 0), "Unsealed: no healing by food, got " + none);
            h.assertTrue(Healing.apply(p, 4) == 0, "Nor by a spell");
            p.setHealth(9);
            h.assertTrue(p.getHealth() == 9, "Health that is set is no healing");
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            carry(p, UNSEALED);
            float half = mends(p);
            h.assertTrue(TestKit.near(half, whole * (1 - HourglassTuning.CARRIED_POWER), .01), "Dormant: half, got " + half + " of " + whole);
            p.setHealth(5);
            h.assertTrue(TestKit.near(Healing.apply(p, 4), 4 * (1 - HourglassTuning.CARRIED_POWER)), "Of a spell too");
        });
        h.succeed();
    }

    /** Regeneration heals nothing, unless a golden apple gave it. */
    private static void goldenApple(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        p.setHealth(5);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        for (int i = 0; i < 50; i++) p.doTick();                    // Regeneration II heals 1 every 25 ticks
        h.assertTrue(TestKit.near(p.getHealth(), 5), "A potion of it: nothing, got " + p.getHealth());
        HourglassPrices.ateApple(p, false);
        for (int i = 0; i < 50; i++) p.doTick();
        h.assertTrue(TestKit.near(p.getHealth(), 5 + 2 * HourglassTuning.GOLDEN_APPLE_SHARE), "An apple's: half, got " + p.getHealth());
        h.assertTrue(Healing.apply(p, 4) == 0, "Spells do not hide behind the apple");
        h.succeed();
    }

    private static void sparesNobody(GameTestHelper h) {
        double range = HourglassTuning.SPARES_NOBODY_RANGE;
        HourglassTuning.SPARES_NOBODY_RANGE = HERE;
        try {
            ServerPlayer p = bearer(h, Hold.HAND, SEALED);
            Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2));
            for (int i = 0; i < 3 * HourglassTuning.SPARES_NOBODY_SECONDS; i++) HourglassPrices.SPARES_NOBODY.second(wielder(p));
            h.assertTrue(!LivingSand.isSick(p, cow), "Sealed: the cow is left alone");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            carry(p, UNSEALED);
            h.assertTrue(SparesNobodyPrice.near(wielder(p)).isEmpty(), "Dormant it reaches half as far");
            UniquenessTestKit.give(p, U, Hold.HAND, UNSEALED);
            h.assertTrue(SparesNobodyPrice.near(wielder(p)).contains(cow), "Awake it reaches the cow");
            for (int i = 0; i < 3 * HourglassTuning.SPARES_NOBODY_SECONDS; i++) HourglassPrices.SPARES_NOBODY.second(wielder(p));
            h.assertTrue(LivingSand.isSick(p, cow), "Unsealed: it catches the disease");
            h.assertTrue(HourglassPrices.isBystander(p, cow), "As a bystander");
        } finally {
            HourglassTuning.SPARES_NOBODY_RANGE = range;
        }
        h.succeed();
    }

    /** Who may catch it for standing near, and whose sickness counts for nothing. */
    private static void bystanders(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED), friend = TestKit.player(h, "hourglass-other");
        BlockPos at = new BlockPos(1, 1, 1);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, at), villager = TestKit.dummy(h, EntityTypes.VILLAGER, at), foe = husk(h);
        h.assertTrue(HourglassPrices.mayCatchIt(p, cow) && HourglassPrices.mayCatchIt(p, villager), "Animals and villagers may");
        h.assertTrue(!HourglassPrices.mayCatchIt(p, foe) && !HourglassPrices.mayCatchIt(p, friend) && !HourglassPrices.mayCatchIt(p, p), "Foes and players not");
        Mob named = TestKit.dummy(h, EntityTypes.COW, at);
        named.setCustomName(Component.literal("Bessie"));
        Wolf wolf = TestKit.dummy(h, EntityTypes.WOLF, at);
        h.assertTrue(HourglassPrices.mayCatchIt(p, wolf), "A wild wolf may");
        wolf.tame(friend);
        Mob great = TestKit.dummy(h, EntityTypes.COW, at, 500, 500);
        h.assertTrue(!HourglassPrices.mayCatchIt(p, named) && !HourglassPrices.mayCatchIt(p, wolf) && !HourglassPrices.mayCatchIt(p, great),
                "Not one with a name, somebody's wolf or a boss");
        h.assertTrue(HourglassPrices.isBystander(p, cow) && HourglassPrices.isBystander(p, villager) && !HourglassPrices.isBystander(p, foe)
                && !HourglassPrices.isBystander(p, null), "Bystanders are those who are nobody's enemy");
        h.succeed();
    }

    /** Each new Hour, by Hours itself and by the price alone. */
    private static void hoursAge(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        HourglassPrices.HOURS_AGE.turned(p, Hours.Hour.MORNING);
        h.assertTrue(Rot.of(p) == 0, "Morning costs nothing");
        Hours.skip(p, HourglassTuning.NOON_AT * 20);
        h.assertTrue(TestKit.near(Rot.held(p, HourglassPrices.AGING), HourglassTuning.AGING_PER_HOUR), "Noon ages them, got " + Rot.held(p));
        ServerPlayer sealed = bearer(h, Hold.HAND, SEALED), carrier = carrier(h, UNSEALED);
        HourglassPrices.HOURS_AGE.turned(sealed, Hours.Hour.DUSK);
        HourglassPrices.HOURS_AGE.turned(carrier, Hours.Hour.DUSK);
        h.assertTrue(Rot.of(sealed) == 0, "Sealed: no Hours, no price");
        h.assertTrue(TestKit.near(Rot.of(carrier), HourglassTuning.AGING_PER_HOUR * HourglassTuning.CARRIED_POWER), "Dormant: half");
        h.succeed();
    }

    // =========================
    // Who pays nothing
    // =========================

    private static void creative(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        p.setGameMode(GameType.CREATIVE);
        paysNothing(h, p, "Creative");
        h.succeed();
    }

    private static void notCarried(GameTestHelper h) {
        paysNothing(h, TestKit.player(h, "hourglass-price"), "Without it");
        h.succeed();
    }

    private static void paysNothing(GameTestHelper h, ServerPlayer p, String who) {
        Mob foe = husk(h);
        float whole = p.getMaxHealth();
        p.getInventory().add(new ItemStack(Items.BREAD, 5));
        h.assertTrue(TestKit.near(blow(p, foe), 10), who + ": no slow start");
        fighting(p, HourglassPrices.AGES, 130);
        fighting(p, HourglassPrices.DECAYS, 2 * HourglassTuning.FOOD_ROTS_SECONDS);
        HourglassPrices.HOURS_AGE.turned(p, Hours.Hour.NOON);
        SavedByTheGlass.tell(p, SavedByTheGlass.By.ONE_VIRUS);
        h.assertTrue(Rot.of(p) == 0 && Rot.held(p) == 0, who + ": no aging");
        h.assertTrue(count(p, Items.BREAD) == 5, who + ": no food rots");
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole), who + ": no heart lost");
        p.setHealth(5);
        h.assertTrue(TestKit.near(Healing.apply(p, 4), 4), who + ": healing works");
    }

    // =========================
    // The shared helpers
    // =========================

    /** Morning finds nobody rested who is not in a bed. */
    private static void nightSlept(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-price"), sleeper = TestKit.player(h, "hourglass-other");
        HourglassPrices.age(p, 5);
        HourglassPrices.age(sleeper, 5);
        sleeper.setSleepingPos(h.absolutePos(new BlockPos(1, 1, 1)));
        h.assertTrue(sleeper.isSleeping() && TestKit.near(Rot.of(sleeper), 5), "Lying down is not a night's sleep");
        NightSlept.onNightSleptThrough(new SleepFinishedTimeEvent(h.getLevel(), 0, 0));
        h.assertTrue(TestKit.near(Rot.of(p), 5), "Up all night: nothing");
        h.assertTrue(Rot.of(sleeper) == 0 && Rot.held(sleeper) == 0, "In bed when the morning came: rested");
        sleeper.stopSleeping();
        h.succeed();
    }

    /** Two holds add up, each lets go of its own, and nothing else goes below them. */
    private static void rotHold(GameTestHelper h) {
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        Rot.addExactly(cow, null, 10);
        h.assertTrue(Rot.hold(cow, "a", 5) == 5 && Rot.hold(cow, "b", 3) == 3 && TestKit.near(Rot.of(cow), 18), "Held Rot is Rot, got " + Rot.of(cow));
        Rot.lower(cow, 4);
        h.assertTrue(TestKit.near(Rot.of(cow), 14), "What is not held goes as always");
        Rot.lower(cow, 50);
        h.assertTrue(TestKit.near(Rot.of(cow), 8) && TestKit.near(Rot.held(cow), 8), "But no further than what is held");
        h.assertTrue(Rot.purify(cow, null) == 0, "Purifying takes nothing more, and says so");
        h.assertTrue(TestKit.near(Rot.release(cow, "a"), 5) && TestKit.near(Rot.of(cow), 3) && Rot.held(cow, "a") == 0, "One lets go of its own");
        h.assertTrue(Rot.release(cow, "a") == 0 && TestKit.near(Rot.of(cow), 3), "Once");
        h.assertTrue(TestKit.near(Rot.hold(cow, "b", 90, 20), 17) && TestKit.near(Rot.of(cow), 20), "Up to its limit, got " + Rot.of(cow));
        Rot.release(cow, "b");
        h.assertTrue(Rot.of(cow) == 0 && Rot.held(cow) == 0, "All gone");
        Rot.addExactly(cow, null, 40);
        h.assertTrue(TestKit.near(Rot.hold(cow, "a", 6, 30), 6) && TestKit.near(Rot.of(cow), 40), "Above the limit nothing is added");
        Rot.clear(cow);
        h.assertTrue(TestKit.near(Rot.of(cow), 6), "Yet that much is held");
        ServerPlayer p = TestKit.player(h, "hourglass-price");
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(Rot.hold(p, "a", 5) == 0 && Rot.held(p) == 0, "Not on a creative player");
        h.succeed();
    }

    /** Three quiet minutes take the rest away and stop at what is held. */
    private static void rotHoldRest(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-price");
        Rot.hold(p, "a", 4);
        Rot.addExactly(p, null, 2);
        int rest = Rot.PLAYER_REST;
        Rot.PLAYER_REST = -1;
        try {
            for (int i = 0; i < 100; i++) {
                p.tickCount = 20;
                p.doTick();
            }
        } finally {
            Rot.PLAYER_REST = rest;
        }
        h.assertTrue(TestKit.near(Rot.of(p), 4), "Rested down to what is held, got " + Rot.of(p));
        h.succeed();
    }

    /** A death takes the rest; the new body begins with what is held. A mob's goes with it. */
    private static void rotHoldDeath(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-price"), clone = TestKit.player(h, "hourglass-clone");
        Rot.hold(p, "a", 5);
        Rot.addExactly(p, null, 20);
        p.kill(h.getLevel());
        h.assertTrue(Rot.of(p) == 0 && TestKit.near(Rot.held(p), 5), "Dead: the rest is gone, that is not");
        Rot.onRotClone(new PlayerEvent.Clone(clone, p, true));
        h.assertTrue(TestKit.near(Rot.of(clone), 5) && TestKit.near(Rot.held(clone, "a"), 5), "The new body has it, got " + Rot.of(clone));
        h.assertTrue(TestKit.near(Rot.release(clone, "a"), 5) && Rot.of(clone) == 0, "And can be let go of it");
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        Rot.hold(cow, "a", 5);
        cow.kill(h.getLevel());
        h.assertTrue(Rot.held(cow) == 0 && Rot.of(cow) == 0, "A mob's ends with it");
        h.succeed();
    }

    /** With nothing held everything is as it was. */
    private static void rotHoldNone(GameTestHelper h) {
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        Rot.addExactly(cow, null, 40);
        h.assertTrue(TestKit.near(Rot.purify(cow, null), Rot.PURIFIED) && TestKit.near(Rot.of(cow), 40 - Rot.PURIFIED), "Purified as always");
        Rot.lower(cow, 5);
        h.assertTrue(TestKit.near(Rot.of(cow), 35 - Rot.PURIFIED) && Rot.release(cow, "a") == 0, "Lowered as always, nothing to let go");
        Rot.clear(cow);
        h.assertTrue(Rot.of(cow) == 0 && Rot.held(cow) == 0, "Cleared as always");
        ServerPlayer p = TestKit.player(h, "hourglass-price"), clone = TestKit.player(h, "hourglass-clone");
        Rot.addExactly(p, null, 20);
        Rot.onRotClone(new PlayerEvent.Clone(clone, p, true));
        h.assertTrue(Rot.of(clone) == 0, "A new body is clean");
        h.succeed();
    }

    /** Kept through death, gives way to other drains at its floor, comes back only when it is cleared. */
    private static void lastingDrain(GameTestHelper h) {
        Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "test_lasting"), other = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "test_other");
        ServerPlayer p = TestKit.player(h, "hourglass-price"), clone = TestKit.player(h, "hourglass-clone");
        float whole = p.getMaxHealth();
        h.assertTrue(MaxHealthDrain.last(p, id, 4, whole - 8) == 4 && TestKit.near(p.getMaxHealth(), whole - 4), "Four points gone, got " + p.getMaxHealth());
        MaxHealthDrain.drain(p, other, 6);
        MaxHealthDrain.settle(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 8, .01), "Another drain on top: it gives way at its floor, got " + p.getMaxHealth());
        h.assertTrue(MaxHealthDrain.last(p, id, 2, whole - 8) == 0 && MaxHealthDrain.lasting(p, id) == 4, "And takes no more there");
        MaxHealthDrain.clear(p, other);
        MaxHealthDrain.settle(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 4), "That one gone: all of it is back in force");
        MaxHealthDrain.Events.onLastingDrainClone(new PlayerEvent.Clone(clone, p, true));
        h.assertTrue(TestKit.near(clone.getMaxHealth(), whole - 4), "The new body has it too, got " + clone.getMaxHealth());
        MaxHealthDrain.clear(clone, id);
        MaxHealthDrain.settle(clone);
        h.assertTrue(TestKit.near(clone.getMaxHealth(), whole) && MaxHealthDrain.lasting(clone, id) == 0, "Until it is cleared");
        h.succeed();
    }
}
