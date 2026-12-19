package net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.fate.FortuneBars;
import net.lukario.circleofinevitability.fate.FortuneBars.Bar;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.wheel_of_fortune.FortuneDisasters.Disaster;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Wheel of Fortune's Misfortune disasters (part 6, FortuneDisasters): the numbers, the full
 * bar striking and emptying, Hex over 100 filling Misfortune (and a dormant die filling it slower), Luck 150+ doubling
 * Misfortune gains, a disaster never killing a player while mobs take the curse's full numbers, Turn of the wheel and a
 * disaster dropped on someone else (Cash in). Named wheel_of_fortune_*, run with -PonlyTests=wheel_of_fortune; each has
 * a test_instance JSON named after it.
 */
public final class FortuneDisastersGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("wheel_of_fortune_disaster_numbers", () -> FortuneDisastersGameTests::numbers);
        FUNCTIONS.register("wheel_of_fortune_disaster_full_bar", () -> FortuneDisastersGameTests::fullBar);
        FUNCTIONS.register("wheel_of_fortune_disaster_hex_fills", () -> FortuneDisastersGameTests::hexFills);
        FUNCTIONS.register("wheel_of_fortune_disaster_envy", () -> FortuneDisastersGameTests::envy);
        FUNCTIONS.register("wheel_of_fortune_disaster_spares_players", () -> FortuneDisastersGameTests::sparesPlayers);
        FUNCTIONS.register("wheel_of_fortune_disaster_on_target", () -> FortuneDisastersGameTests::onTarget);
    }
    private FortuneDisastersGameTests() {}

    private static void numbers(GameTestHelper h) {
        h.assertTrue(FortuneDisasters.levelFor(0) == WheelOfFortuneTuning.DISASTER_MIN_LEVEL, "The weakest strikes at the lowest level");
        h.assertTrue(FortuneDisasters.levelFor(1) == Misfortune.MAX_LEVEL && FortuneDisasters.levelFor(9) == Misfortune.MAX_LEVEL,
                "A full bar strikes at level 10, never past it");
        h.assertTrue(FortuneDisasters.levelFor(.5) == 7 && FortuneDisasters.levelFor(-3) == WheelOfFortuneTuning.DISASTER_MIN_LEVEL
                && FortuneDisasters.levelFor(Double.NaN) == WheelOfFortuneTuning.DISASTER_MIN_LEVEL, "Half a bar = level 7; nonsense = weakest");

        double full = WheelOfFortuneTuning.MISFORTUNE_PER_SECOND_AT_FULL_HEX;
        h.assertTrue(FortuneDisasters.hexFill(100) == 0 && FortuneDisasters.hexFill(40) == 0, "Hex 100 or less fills nothing");
        h.assertTrue(TestKit.near(FortuneDisasters.hexFill(300), full) && TestKit.near(FortuneDisasters.hexFill(200), full / 2)
                && TestKit.near(FortuneDisasters.hexFill(500), full), "Hex over 100 fills in a straight line up to Hex 300");
        h.assertTrue(FortuneDisasters.envy(149) == 1 && FortuneDisasters.envy(150) == WheelOfFortuneTuning.ENVY_MULTIPLIER
                && FortuneDisasters.envy(200) == WheelOfFortuneTuning.ENVY_MULTIPLIER, "Luck 150+ draws envy");

        var low = FortuneDisasters.allowed(WheelOfFortuneTuning.DISASTER_MIN_LEVEL);
        h.assertTrue(low.contains(Disaster.ROCKFALL) && low.contains(Disaster.TURN_OF_THE_WHEEL)
                && !low.contains(Disaster.DOOM) && !low.contains(Disaster.METEOR_STORM), "A weak disaster cannot be Doom");
        h.assertTrue(FortuneDisasters.allowed(10).size() == Disaster.values().length, "A full bar can be any of them");
        h.assertTrue(FortuneDisasters.trigger(null, 1, null) == null, "No target, no disaster");
        h.succeed();
    }

    private static void fullBar(GameTestHelper h) {
        FortuneDisasters.hookIntoBars();
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 400, 400);
        FortuneBars.set(zombie, Bar.MISFORTUNE, 99);
        h.assertTrue(FortuneDisasters.strikeIfFull(zombie) == null, "99 is not full");
        FortuneBars.set(zombie, Bar.MISFORTUNE, 100);
        Disaster struck = FortuneDisasters.strikeIfFull(zombie);
        h.assertTrue(struck != null, "A full bar strikes");
        h.assertTrue(FortuneBars.get(zombie, Bar.MISFORTUNE) == 0, "...and empties");
        h.assertTrue(FortuneDisasters.strikeIfFull(zombie) == null, "...so a second ask does nothing");
        // The bar's own listener asks again a tick later: by then it is empty, so nothing more strikes.
        h.runAfterDelay(3, () -> {
            h.assertTrue(FortuneBars.get(zombie, Bar.MISFORTUNE) == 0, "The listener's late ask found it empty");
            h.succeed();
        });
    }

    private static void hexFills(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "wof-hex");
        FortuneBars.set(p, Bar.HEX, 200);
        FortuneBars.set(p, Bar.LUCK, 0);
        FortuneBars.set(p, Bar.MISFORTUNE, 0);
        FortuneDisasters.tick(p, 10);
        double held = FortuneBars.get(p, Bar.MISFORTUNE);
        h.assertTrue(TestKit.near(held, FortuneDisasters.hexFill(200) * 10), "Hex 200 fills Misfortune; got " + held);

        FortuneBars.set(p, Bar.HEX, 100);
        FortuneBars.set(p, Bar.MISFORTUNE, 0);
        FortuneDisasters.tick(p, 10);
        h.assertTrue(FortuneBars.get(p, Bar.MISFORTUNE) == 0, "Hex 100 fills nothing");

        // The die in the inventory, not in a hand: dormant, a quarter as fast.
        p.getInventory().setItem(9, new ItemStack(ModItems.WHEEL_OF_FORTUNE.get()));
        h.assertTrue(FortuneDisasters.dormant(p), "Carried, not held = dormant");
        FortuneBars.set(p, Bar.HEX, 200);
        FortuneDisasters.tick(p, 10);
        double dormant = FortuneBars.get(p, Bar.MISFORTUNE);
        h.assertTrue(TestKit.near(dormant, held * WheelOfFortune.DORMANT_RATE), "Dormant fills a quarter; got " + dormant);
        h.succeed();
    }

    private static void envy(GameTestHelper h) {
        FortuneDisasters.hookIntoBars();
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 400, 400);
        FortuneBars.set(zombie, Bar.LUCK, 0);
        FortuneBars.set(zombie, Bar.MISFORTUNE, 0);
        FortuneBars.add(zombie, Bar.MISFORTUNE, 10);
        double plain = FortuneBars.get(zombie, Bar.MISFORTUNE);
        FortuneBars.set(zombie, Bar.MISFORTUNE, 0);
        FortuneBars.set(zombie, Bar.LUCK, 160);
        FortuneBars.add(zombie, Bar.MISFORTUNE, 10);
        double envied = FortuneBars.get(zombie, Bar.MISFORTUNE);
        h.assertTrue(TestKit.near(envied, plain * WheelOfFortuneTuning.ENVY_MULTIPLIER),
                "Luck 150+ fills Misfortune twice as fast: " + plain + " then " + envied);

        FortuneBars.set(zombie, Bar.HEX, 200);
        FortuneBars.set(zombie, Bar.MISFORTUNE, 0);
        FortuneDisasters.tick(zombie, 10);
        h.assertTrue(TestKit.near(FortuneBars.get(zombie, Bar.MISFORTUNE), FortuneDisasters.hexFill(200) * 10 * WheelOfFortuneTuning.ENVY_MULTIPLIER),
                "Hex fills twice as fast at Luck 150+ too");
        h.succeed();
    }

    private static void sparesPlayers(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "wof-spared");
        p.setHealth(p.getMaxHealth());
        FortuneDisasters.trigger(p, Disaster.CRUSHING_WEIGHT, 1, null);
        float cap = p.getMaxHealth() * WheelOfFortuneTuning.DISASTER_PLAYER_HIT_SHARE;
        h.assertTrue(p.getHealth() < p.getMaxHealth(), "A disaster hurts");
        h.assertTrue(p.getHealth() >= p.getMaxHealth() - cap - .01f, "...but one hit is held to its share; health " + p.getHealth());

        p.setHealth(3);
        p.invulnerableTime = 0;
        FortuneDisasters.trigger(p, Disaster.DOOM, 1, null);
        h.assertTrue(p.isAlive() && p.getHealth() >= WheelOfFortuneTuning.DISASTER_PLAYER_FLOOR - .01f,
                "Doom never kills a player; health " + p.getHealth());
        var wither = p.getEffect(MobEffects.WITHER);
        h.assertTrue(wither == null || wither.getAmplifier() == 0 && wither.getDuration() <= WheelOfFortuneTuning.DISASTER_SOFT_WITHER_TICKS,
                "...and its wither is softened");

        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 1), 400, 400);
        FortuneDisasters.trigger(zombie, Disaster.CRUSHING_WEIGHT, 1, null);
        h.assertTrue(zombie.getHealth() <= 400 - 20, "A mob takes the curse's full numbers (8 + 2 per level); health " + zombie.getHealth());
        h.assertTrue(Misfortune.level(zombie) == 0, "...without being left cursed");
        h.succeed();
    }

    private static void onTarget(GameTestHelper h) {
        ServerPlayer holder = TestKit.player(h, "wof-cash");
        Zombie zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 400, 400);
        h.assertTrue(FortuneDisasters.trigger(zombie, 0, holder) == null, "Nothing to drop, no disaster");
        Disaster dropped = FortuneDisasters.trigger(zombie, .5, holder);
        h.assertTrue(dropped != null && dropped.allowedAt(7), "Half a bar dropped on a foe strikes it at level 7");
        h.assertTrue(FortuneBars.get(holder, Bar.MISFORTUNE) == 0, "Dropping it never fills the holder's own bar");

        FortuneBars.set(holder, Bar.LUCK, 100);
        FortuneBars.set(holder, Bar.HEX, 0);
        FortuneBars.set(holder, Bar.FORTUNE, 50);
        FortuneDisasters.trigger(holder, Disaster.TURN_OF_THE_WHEEL, 1, null);
        h.assertTrue(TestKit.near(FortuneBars.get(holder, Bar.LUCK), 100 * (1 - WheelOfFortuneTuning.DISASTER_TURN_SHARE))
                && TestKit.near(FortuneBars.get(holder, Bar.HEX), 100 * WheelOfFortuneTuning.DISASTER_TURN_SHARE),
                "Turn of the wheel: a quarter of the Luck turns to Hex");
        h.assertTrue(FortuneBars.get(holder, Bar.FORTUNE) == 0, "...and Fortune is lost");
        h.succeed();
    }
}
