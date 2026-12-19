package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Real-server checks for the fortuitous encounters (part 5): the pool and what fits whom, Fortune at 100 firing one
 * and emptying (by the bars' own hook and by checkFull), half strength from a dormant die, and what each encounter
 * gives at full and at half strength. Named wheel_of_fortune_encounter_*, run with -PonlyTests=wheel_of_fortune.
 */
public final class FortuneEncountersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_encounter_pool", () -> FortuneEncountersGameTests::pool);
        FUNCTIONS.register("wheel_of_fortune_encounter_full", () -> FortuneEncountersGameTests::full);
        FUNCTIONS.register("wheel_of_fortune_encounter_from_bar", () -> FortuneEncountersGameTests::fromBar);
        FUNCTIONS.register("wheel_of_fortune_encounter_blessing", () -> FortuneEncountersGameTests::blessing);
        FUNCTIONS.register("wheel_of_fortune_encounter_treasure", () -> FortuneEncountersGameTests::treasure);
        FUNCTIONS.register("wheel_of_fortune_encounter_lightning", () -> FortuneEncountersGameTests::lightning);
        FUNCTIONS.register("wheel_of_fortune_encounter_xp", () -> FortuneEncountersGameTests::experience);
        FUNCTIONS.register("wheel_of_fortune_encounter_gifts", () -> FortuneEncountersGameTests::gifts);
        FUNCTIONS.register("wheel_of_fortune_encounter_helper", () -> FortuneEncountersGameTests::helper);
    }
    private FortuneEncountersGameTests() {}

    private static final double EPS = 1e-6;

    /** A test player with the die as 'hold' (or none) and every bar at 0. */
    private static ServerPlayer player(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, WheelOfFortune.UNIQUENESS, hold, name);
        for (FortuneBars.Bar bar : FortuneBars.Bar.values()) FortuneBars.set(p, bar, 0);
        return p;
    }

    private static Set<String> ids(List<FortuneEncounters.Encounter> list) {
        Set<String> out = new HashSet<>();
        for (FortuneEncounters.Encounter e : list) out.add(e.id());
        return out;
    }

    /** At least 8, each with its own id and a weight; what fits a player, a player near a foe, a mob. */
    private static void pool(GameTestHelper h) {
        List<FortuneEncounters.Encounter> pool = FortuneEncounters.pool();
        h.assertTrue(pool.size() >= 8, "At least 8 encounters in the pool");
        h.assertTrue(ids(pool).size() == pool.size(), "Every encounter has its own id");
        for (FortuneEncounters.Encounter e : pool)
            h.assertTrue(e.weight(1.0) > 0 && e.name() != null && !e.name().isBlank(), e.id() + " has a weight and a name");
        h.assertTrue(FortuneEncounters.byId("ingredient").weight(0.5) < FortuneEncounters.byId("ingredient").weight(1.0),
                "A smaller encounter gives an ingredient less often");

        ServerLevel sl = h.getLevel();
        ServerPlayer bare = player(h, Hold.NONE, "wof-enc-pool");
        Set<String> alone = ids(FortuneEncounters.fitting(bare, sl, 1));
        h.assertTrue(alone.containsAll(List.of("treasure", "blessing", "xp", "find", "streak", "helper", "ingredient")),
                "A player alone gets the everyday ones");
        h.assertTrue(!alone.contains("lightning"), "No foe near: no lightning");
        h.assertTrue(!alone.contains("free_cast"), "No die: no loaded roll");
        h.assertTrue(!alone.contains("mending"), "Nothing worn out: no mending");

        Zombie foe = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 200, 200);
        h.assertTrue(ids(FortuneEncounters.fitting(bare, sl, 1)).contains("lightning"), "A foe near: lightning can come");
        Set<String> mob = ids(FortuneEncounters.fitting(foe, sl, 1));
        h.assertTrue(mob.contains("blessing") && mob.contains("streak") && !mob.contains("treasure") && !mob.contains("xp"),
                "A mob only gets what a mob can use");

        ServerPlayer holder = player(h, Hold.HAND, "wof-enc-pool2");
        h.assertTrue(ids(FortuneEncounters.fitting(holder, sl, 1)).contains("free_cast"), "Holding the die: the loaded roll can come");

        FortuneEncounters.Encounter first = FortuneEncounters.pick(bare, sl, 1, 0.0);
        h.assertTrue(first != null && first == FortuneEncounters.fitting(bare, sl, 1).getFirst(),
                "A roll of 0 picks the first fitting encounter");
        h.assertTrue(FortuneEncounters.pick(bare, sl, 1, 0.999) == FortuneEncounters.fitting(bare, sl, 1).getLast(),
                "A roll near 1 picks the last");
        h.succeed();
    }

    /** checkFull: nothing below 100; at 100 one encounter and Fortune back to 0; half strength from a dormant die. */
    private static void full(GameTestHelper h) {
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-full");
        AtomicInteger fired = new AtomicInteger();
        AtomicReference<Double> strength = new AtomicReference<>(0.0);
        FortuneEncounters.addListener((who, e, s) -> {
            if (who == p) { fired.incrementAndGet(); strength.set(s); }
        });
        // Since 2026-12-19 (luka) Fortune mirrors Misfortune: a level that brings good events, each using up a little.
        FortuneBars.set(p, FortuneBars.Bar.FORTUNE, 100);
        h.assertTrue(!FortuneEncounters.checkFull(p) && Math.abs(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) - 100) < EPS,
                "A full Fortune bar no longer goes off all at once");
        FortuneBars.set(p, FortuneBars.Bar.FORTUNE, 10);
        net.lukario.circleofinevitability.status.GoodFortune.befall(p, net.lukario.circleofinevitability.status.GoodFortune.Boon.ENCOUNTER);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) - (10 - net.lukario.circleofinevitability.status.GoodFortune.Boon.ENCOUNTER.cost)) < EPS,
                "A good event uses up only its own share of Fortune; left " + FortuneBars.get(p, FortuneBars.Bar.FORTUNE));
        h.assertTrue(Math.abs(FortuneEncounters.strengthFor(p) - 1.0) < EPS, "Without the die: full strength");

        ServerPlayer bag = player(h, Hold.INVENTORY, "wof-enc-full2");
        h.assertTrue(Math.abs(FortuneEncounters.strengthFor(bag) - 0.5) < EPS, "Die dormant in the inventory: half strength");
        ServerPlayer held = player(h, Hold.HAND, "wof-enc-full3");
        h.assertTrue(Math.abs(FortuneEncounters.strengthFor(held) - 1.0) < EPS, "Die held: full strength");

        h.runAfterDelay(4, () -> {
            h.assertTrue(fired.get() == 1, "Exactly one encounter, from the good event");
            h.assertTrue(Math.abs(strength.get() - 1.0) < EPS, "Fortune 10 (the old full bar) gives full strength; got " + strength.get());
            h.succeed();
        });
    }

    /** Fortune filled to 100 any way (here the die's 6s) fires by itself through the bars' hook. */
    private static void fromBar(GameTestHelper h) {
        ServerPlayer p = player(h, Hold.HAND, "wof-enc-bar");
        h.assertTrue(WheelOfFortuneWiring.connected(), "The parts are joined");
        AtomicInteger fired = new AtomicInteger();
        FortuneEncounters.addListener((who, e, s) -> {
            if (who == p) fired.incrementAndGet();
        });
        FortuneBars.set(p, FortuneBars.Bar.FORTUNE, 99.9);
        WheelOfFortune.roll(p, 6, true);
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) >= 99.9, "A 6 adds Fortune");
        // Frenzy: the die rolls Fortune (6) and Misfortune (1) straight into its bars (luka 2026-12-19)
        WheelOfFortuneFrenzy.set(p.getMainHandItem(), true);
        FortuneBars.set(p, FortuneBars.Bar.FORTUNE, 0);
        FortuneBars.set(p, FortuneBars.Bar.MISFORTUNE, 0);
        WheelOfFortune.roll(p, 6, true);
        WheelOfFortune.roll(p, 1, true);
        h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) > 0 && FortuneBars.get(p, FortuneBars.Bar.MISFORTUNE) > 0,
                "In Frenzy a 6 rolls Fortune and a 1 rolls Misfortune directly");
        h.assertTrue(WheelOfFortune.gift(1, false) == null || WheelOfFortune.gift(1, false).bar() != FortuneBars.Bar.MISFORTUNE,
                "Outside Frenzy a 1 gives no Misfortune");
        h.runAfterDelay(4, () -> {
            h.assertTrue(fired.get() == 0, "The holder is spared their own Fortune: no encounter goes off on them");
            h.assertTrue(FortuneBars.get(p, FortuneBars.Bar.FORTUNE) > 0, "...and it stays theirs");
            h.succeed();
        });
    }

    /** Healed fully at strength 1 (half the missing health at 0.5), with Absorption, Regeneration, Luck. */
    private static void blessing(GameTestHelper h) {
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-bless");
        float max = p.getMaxHealth();
        p.setHealth(4);
        h.assertTrue(FortuneEncounters.run(p, "blessing", 1), "The blessing fits anyone");
        h.assertTrue(Math.abs(p.getHealth() - max) < 0.01, "Fully healed");
        h.assertTrue(p.hasEffect(MobEffects.ABSORPTION) && p.hasEffect(MobEffects.REGENERATION) && p.hasEffect(MobEffects.LUCK),
                "Absorption, Regeneration and Luck");
        p.setHealth(4);
        FortuneEncounters.run(p, "blessing", 0.5);
        h.assertTrue(Math.abs(p.getHealth() - (4 + (max - 4) * 0.5f)) < 0.01, "Half strength heals half the missing health");
        h.succeed();
    }

    /** A chest in front on solid ground with 3 + 5 x strength stacks. */
    private static void treasure(GameTestHelper h) {
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-chest");
        p.setYRot(0f);
        p.setXRot(0f);
        TestKit.setBlock(h, new BlockPos(1, 0, 2), Blocks.STONE.defaultBlockState());
        BlockPos chestAt = h.absolutePos(new BlockPos(1, 1, 2));
        ServerLevel sl = h.getLevel();
        h.addCleanup(ok -> {
            if (sl.getBlockEntity(chestAt) instanceof ChestBlockEntity box) box.clearContent();
            sl.setBlockAndUpdate(chestAt, Blocks.AIR.defaultBlockState());
        });
        h.assertTrue(FortuneEncounters.run(p, "treasure", 1), "Treasure fits a player");
        h.assertTrue(sl.getBlockEntity(chestAt) instanceof ChestBlockEntity, "A chest two blocks in front, on the stone");
        ChestBlockEntity box = (ChestBlockEntity) sl.getBlockEntity(chestAt);
        int stacks = 0;
        for (int i = 0; i < box.getContainerSize(); i++) if (!box.getItem(i).isEmpty()) stacks++;
        h.assertTrue(stacks == FortuneEncounters.TREASURE_BASE_STACKS + FortuneEncounters.TREASURE_EXTRA_STACKS,
                "3 + 5 stacks of loot at full strength (got " + stacks + ")");
        h.succeed();
    }

    /** Golden lightning finds the nearest foe and hurts it. */
    private static void lightning(GameTestHelper h) {
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-bolt");
        Zombie foe = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 200, 200);
        h.assertTrue(FortuneEncounters.run(p, "lightning", 1), "Lightning fits with a foe near");
        h.runAfterDelay(15, () -> {
            h.assertTrue(foe.getHealth() < 200, "The foe was struck");
            h.succeed();
        });
    }

    /** 30 + 70 x strength experience over 2 seconds. */
    private static void experience(GameTestHelper h) {
        ServerPlayer full = player(h, Hold.NONE, "wof-enc-xp");
        ServerPlayer half = player(h, Hold.NONE, "wof-enc-xp2");
        int fullBefore = full.totalExperience, halfBefore = half.totalExperience;
        FortuneEncounters.run(full, "xp", 1);
        FortuneEncounters.run(half, "xp", 0.5);
        h.runAfterDelay(FortuneEncounters.XP_GAP * FortuneEncounters.XP_DROPS + 5, () -> {
            h.assertTrue(full.totalExperience - fullBefore == FortuneEncounters.XP_BASE + FortuneEncounters.XP_EXTRA,
                    "100 experience at full strength (got " + (full.totalExperience - fullBefore) + ")");
            h.assertTrue(half.totalExperience - halfBefore == 65, "65 at half strength");
            h.succeed();
        });
    }

    /** The smaller gifts: a lucky streak, mending, an ingredient, a lucky find, a loaded roll. */
    private static void gifts(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-gift");

        double want = FortuneEncounters.STREAK_LUCK * FortuneBars.fillMultiplier(p, FortuneBars.Bar.LUCK, FortuneEncounters.STREAK_LUCK);
        FortuneEncounters.run(p, "streak", 1);
        h.assertTrue(Math.abs(FortuneBars.get(p, FortuneBars.Bar.LUCK) - want) < 0.01, "A lucky streak: +40 Luck");
        h.assertTrue(p.hasEffect(MobEffects.SPEED) && p.hasEffect(MobEffects.HASTE), "...with Speed and Haste");

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(100);
        p.setItemSlot(EquipmentSlot.MAINHAND, sword);
        h.assertTrue(FortuneEncounters.run(p, "mending", 0.5), "Mending fits a worn-out sword");
        h.assertTrue(p.getMainHandItem().getDamageValue() == 50, "Half strength mends half");
        FortuneEncounters.run(p, "mending", 1);
        h.assertTrue(p.getMainHandItem().getDamageValue() == 0, "Full strength mends it all");
        h.assertTrue(!FortuneEncounters.run(p, "mending", 1), "Nothing worn out: mending does not fit");

        p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        FortuneEncounters.run(p, "ingredient", 1);
        boolean found = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(ModItems.BEYONDER_CHARACTERISTIC.get())) found = true;
        h.assertTrue(found, "An ingredient: a Beyonder characteristic in the inventory");

        AABB around = p.getBoundingBox().inflate(6);
        int before = sl.getEntitiesOfClass(ItemEntity.class, around).size();
        FortuneEncounters.run(p, "find", 1);
        List<ItemEntity> after = sl.getEntitiesOfClass(ItemEntity.class, around);
        h.addCleanup(ok -> after.forEach(ItemEntity::discard));
        h.assertTrue(after.size() - before == FortuneEncounters.FIND_BASE + FortuneEncounters.FIND_EXTRA,
                "A lucky find: 2 + 3 handfuls burst out");

        ServerPlayer holder = player(h, Hold.HAND, "wof-enc-gift2");
        h.assertTrue(FortuneEncounters.run(holder, "free_cast", 1), "The loaded roll fits a die holder");
        h.assertTrue(FortuneBars.get(holder, FortuneBars.Bar.LUCK) > 0 || FortuneBars.get(holder, FortuneBars.Bar.FORTUNE) > 0,
                "...and rolls a lucky face");
        h.succeed();
    }

    /** A friendly stranger: an iron golem at full strength, wolves at half, summoned for the player. */
    private static void helper(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = player(h, Hold.NONE, "wof-enc-help");
        AABB around = p.getBoundingBox().inflate(8);
        FortuneEncounters.run(p, "helper", 1);
        List<Mob> golems = sl.getEntitiesOfClass(Mob.class, around, m -> m.getType() == EntityTypes.IRON_GOLEM && Marionette.isSummoned(m));
        FortuneEncounters.run(p, "helper", 0.5);
        List<Mob> wolves = sl.getEntitiesOfClass(Mob.class, around, m -> m.getType() == EntityTypes.WOLF && Marionette.isSummoned(m));
        h.addCleanup(ok -> {
            golems.forEach(LivingEntity::discard);
            wolves.forEach(LivingEntity::discard);
        });
        h.assertTrue(golems.size() == 1, "Full strength: an iron golem fights for you");
        h.assertTrue(wolves.size() == 2, "Half strength: two wolves");
        h.succeed();
    }
}
