package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Hunger, Appetite, the Stomach, Tastes and the traits behind them. Run: ./gradlew runGameTestServer -PonlyTests=tail_devourer_* */
public final class TailDevourerHungerGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_hunger_states", () -> TailDevourerHungerGameTests::states);
        FUNCTIONS.register("tail_devourer_hunger_pays", () -> TailDevourerHungerGameTests::pays);
        FUNCTIONS.register("tail_devourer_hunger_bar", () -> TailDevourerHungerGameTests::bar);
        FUNCTIONS.register("tail_devourer_loses_itself", () -> TailDevourerHungerGameTests::losesItself);
        FUNCTIONS.register("tail_devourer_stomach", () -> TailDevourerHungerGameTests::stomach);
        FUNCTIONS.register("tail_devourer_traits", () -> TailDevourerHungerGameTests::traits);
        FUNCTIONS.register("tail_devourer_taste_blows", () -> TailDevourerHungerGameTests::tasteBlows);
    }

    private static final List<String> LOG = new ArrayList<>();

    /** Made when its test runs, so that no real Stomach ever knows of it. */
    private static final class Pebbles {
        static final Stomach.Kind PEBBLE = Stomach.kind("tail_devourer_test", "Pebble", 0xFFFFFFFF)
                .spit((owner, sl, morsel, target, at, strength) -> LOG.add((target == owner ? "self " : "spat ") + morsel.name + " " + strength))
                .digest((owner, sl, morsel) -> LOG.add("digested " + morsel.name));
    }

    private TailDevourerHungerGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence, int food) {
        ServerPlayer p = TestKit.player(h).namePrefix("hunger-").at(1.5, 1, 0.5).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, TailDevourer.PATHWAY);
        SoulCore.setSequence(p, sequence);
        TailDevourer.clearState(p);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(food);
        p.getFoodData().setSaturation(0);
        h.addCleanup(ok -> {
            Traits.takeIf(p, held -> true);
            Stomach.empty(p);
            TailDevourer.clearState(p);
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
        TestKit.health(mob, 100, 100);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    private static void states(GameTestHelper h) {
        ServerPlayer p = player(h, 9, 14);
        h.assertTrue(TailDevourerHunger.stateOf(p) == TailDevourerHunger.State.SATED, "14 is Sated");
        p.getFoodData().setFoodLevel(13);
        h.assertTrue(TailDevourerHunger.stateOf(p) == TailDevourerHunger.State.HUNGRY && TailDevourerHunger.fury(p) == 1, "13 is Hungry");
        p.getFoodData().setFoodLevel(6);
        h.assertTrue(TestKit.near(TailDevourerHunger.fury(p), 1.4) && TailDevourerHunger.longer(p) == 2, "6 is Ravenous");
        h.assertFalse(Fear.apply(p, mob(h, EntityTypes.ZOMBIE, 2.2), 100), "No fear takes hold of the Ravenous");
        SoulCore.setPathway(p, "none");
        h.assertTrue(TailDevourerHunger.fury(p) == 1, "Only a Tail Devourer grows stronger from it");
        h.succeed();
    }

    private static void pays(GameTestHelper h) {
        ServerPlayer p = player(h, 5, 2);
        float health = p.getHealth();
        TailDevourerHunger.pay(p, 4);
        h.assertTrue(p.getFoodData().getFoodLevel() == 0 && TestKit.near(p.getHealth(), health - 2), "Two points and two half hearts: " + p.getHealth());
        SoulCore.setSequence(p, 4);
        health = p.getHealth();
        TailDevourerHunger.pay(p, 3);
        h.assertTrue(TestKit.near(p.getHealth(), health - 6), "A whole heart a point from Sequence 4: " + p.getHealth());
        TailDevourerHunger.pay(p, 100);
        h.assertTrue(p.isAlive() && p.getHealth() >= 1, "Never the last half heart");
        TailDevourerHunger.feed(p, 1.5f);
        TailDevourerHunger.feed(p, 1.5f);
        h.assertTrue(p.getFoodData().getFoodLevel() == 3, "Halves add up, also at Sequence 4: " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    private static void bar(GameTestHelper h) {
        h.assertTrue(TailDevourerHunger.allowed(6, 5, true, false) == 6, "Outside a fight it stops at 6");
        h.assertTrue(TailDevourerHunger.allowed(4, 3, true, false) == 4, "And falls no further when it is lower");
        h.assertTrue(TailDevourerHunger.allowed(6, 5, true, true) == 5, "In a fight it goes on");
        h.assertTrue(TailDevourerHunger.allowed(8, 14, true, false) == 14 && TailDevourerHunger.allowed(8, 14, false, false) == 8, "Plain food fills until Sequence 4");
        h.assertTrue(TailDevourerHunger.pace(4) == 1 && TestKit.near(TailDevourerHunger.pace(10), 1.2) && TailDevourerHunger.pace(500) == 3, "10% for every 5 Appetite, three times at most");
        ServerPlayer p = player(h, 9, 10);
        Mob zombie = mob(h, EntityTypes.ZOMBIE, 2.2);
        zombie.hurt(p.damageSources().playerAttack(p), 1);
        h.assertTrue(TailDevourerHunger.isFighting(p), "A blow makes it a fight");
        TailDevourerHunger hunger = new TailDevourerHunger();
        for (int i = 0; i < 5; i++) hunger.second(p, h.getLevel());
        h.assertTrue(p.getFoodData().getFoodLevel() == 9, "A point in 5 seconds: " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    private static void losesItself(GameTestHelper h) {
        ServerPlayer p = player(h, 5, 0);
        Mob cow = mob(h, EntityTypes.COW, 1.8);
        h.addCleanup(ok -> TailDevourerHunger.addAppetite(p, -100));
        for (int i = 0; i < 6; i++) TailDevourerHunger.starve(p, h.getLevel());
        h.assertFalse(TailDevourerHunger.hasLostItself(p), "Without greed nothing happens");
        TailDevourerHunger.addAppetite(p, 10);
        TailDevourerHunger.starve(p, h.getLevel());
        h.assertTrue(TailDevourerHunger.hasLostItself(p) && cow.getHealth() < 100, "Whatever is nearest is bitten");
        h.assertTrue(p.getFoodData().getFoodLevel() >= TailDevourerHunger.MAD_FEEDS, "And feeds it");
        for (int i = 0; i < 3; i++) TailDevourerHunger.starve(p, h.getLevel());
        h.assertFalse(TailDevourerHunger.hasLostItself(p), "4 seconds later it is over");
        h.succeed();
    }

    private static void stomach(GameTestHelper h) {
        LOG.clear();
        ServerPlayer p = player(h, 6, 10);
        h.assertFalse(Stomach.swallow(p, Stomach.morsel(Pebbles.PEBBLE)), "No Stomach before Sequence 5");
        SoulCore.setSequence(p, 5);
        for (String name : List.of("a", "b", "c", "d")) h.assertTrue(Stomach.swallow(p, Stomach.morsel(Pebbles.PEBBLE).named(name)), "Down it goes");
        h.assertTrue(Stomach.of(p).size() == 3 && LOG.equals(List.of("self a 0.5")), "The fourth sets the oldest off inside: " + LOG);
        h.assertTrue(Stomach.spit(p, h.getLevel(), Stomach.newest(p), null, p.position(), 1.5f) && LOG.contains("spat d 1.5"), "The newest is spat: " + LOG);
        h.assertTrue(Stomach.digestAll(p, h.getLevel()) == 2 && Stomach.of(p).isEmpty() && LOG.contains("digested b"), "The rest is digested: " + LOG);
        h.succeed();
    }

    private static void traits(GameTestHelper h) {
        ServerPlayer p = player(h, 6, 10);
        double most = p.getMaxHealth();
        Traits.give(p, TasteTraits.STEADY, "test_bite", 2, 1);
        Traits.give(p, TasteTraits.STEADY, "test_dish", Traits.FOREVER, 1.5f);
        h.assertTrue(TestKit.near(p.getMaxHealth(), most + 6), "Two sources count once, the stronger one: " + p.getMaxHealth());
        Traits.comesBack(p);
        h.assertTrue(TestKit.near(p.getMaxHealth(), most + 6) && Traits.has(p, TasteTraits.STEADY), "Kept through a logout");
        h.runAfterDelay(5, () -> {
            h.assertTrue(Traits.of(p).size() == 1, "The short one wore off");
            Traits.take(p, TasteTraits.STEADY, "test_dish");
            h.assertTrue(TestKit.near(p.getMaxHealth(), most) && !Traits.has(p, TasteTraits.STEADY), "Taken, and its hearts with it");
            Traits.comesBack(p);
            h.assertFalse(Traits.has(p, TasteTraits.STEADY), "And not saved any more");
            h.succeed();
        });
    }

    private static void tasteBlows(GameTestHelper h) {
        ServerPlayer p = player(h, 8, 10);
        h.assertTrue(Tastes.all().size() == 15, "15 tastes");
        Mob bitten = mob(h, EntityTypes.WITHER_SKELETON, 1.6);
        h.assertTrue(Tastes.lend(p, bitten, 600) && Traits.has(p, TasteTraits.WITHERS) && !Traits.has(p, TasteTraits.UNMENDING), "A bite lends only the good part");
        Mob cow = mob(h, EntityTypes.COW, 2.2);
        cow.hurt(p.damageSources().playerAttack(p), 1);
        h.assertTrue(cow.hasEffect(MobEffects.WITHER), "Its blows wither");
        Traits.give(p, TasteTraits.FIREPROOF, "test", 100, 1);
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().lava(), 4);
        h.assertTrue(TestKit.near(p.getHealth(), health), "Lava does not burn it: " + p.getHealth());
        Traits.give(cow, TasteTraits.FLAMMABLE, "test", 100, 3);
        cow.invulnerableTime = 0;
        cow.setHealth(100);
        cow.hurt(cow.damageSources().inFire(), 4);
        h.assertTrue(TestKit.near(cow.getHealth(), 90), "Three times the aftertaste: " + cow.getHealth());
        h.assertTrue(Tastes.of(cow).id().equals("livestock"), "A cow is livestock");
        h.succeed();
    }
}
