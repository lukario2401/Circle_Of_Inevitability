package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKey;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for The Last Hourglass's core (part 1): the item and its drop, awake and dormant, sealed and
 * unsealed, what a foe and a fight are, and onEnd. Run with -PonlyTests=last_hourglass (every part's tests).
 */
public final class LastHourglassGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_registered", () -> LastHourglassGameTests::registered);
        FUNCTIONS.register("last_hourglass_power", () -> LastHourglassGameTests::power);
        FUNCTIONS.register("last_hourglass_modes", () -> LastHourglassGameTests::modes);
        FUNCTIONS.register("last_hourglass_foes", () -> LastHourglassGameTests::foes);
        FUNCTIONS.register("last_hourglass_fight", () -> LastHourglassGameTests::fight);
        FUNCTIONS.register("last_hourglass_ends", () -> LastHourglassGameTests::ends);
    }
    private LastHourglassGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;

    private static final List<String> HEARD = new ArrayList<>();
    private static boolean listening;

    /** The item, its shape as a Uniqueness, its drop. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.LAST_HOURGLASS.get())), "ModItems.LAST_HOURGLASS is the hourglass");
        h.assertTrue(U.isPassive() && U.powers().isEmpty() && U.hasNoMeter(), "Nothing to cast, no meter");
        h.assertTrue(U.hasModes() && U.levels().size() == 2, "Two modes: sealed and unsealed");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == LastHourglass.CORE, "HourglassCore is its first boon");
        h.assertTrue(HourglassWiring.connected(), "The parts are joined");
        var drop = BeyonderMobRules.UNIQUENESSES.get(SecondLaw.PATHWAY);
        h.assertTrue(drop != null && drop.get() == ModItems.LAST_HOURGLASS.get(), "Second Law bosses drop it");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, "hourglass-test");
        h.assertTrue(UniquenessKey.candidates(p).isEmpty(), "R passes it by");
        h.succeed();
    }

    /** Full strength in either hand, half in the inventory, nothing without it. */
    private static void power(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "hourglass-test");
        h.assertTrue(LastHourglass.power(p) == 0 && !LastHourglass.carries(p), "Not on them: nothing");
        UniquenessTestKit.give(p, U, Hold.OFF_HAND, 0);
        h.assertTrue(LastHourglass.awake(p) && LastHourglass.power(p) == HourglassTuning.AWAKE_POWER, "Off hand: awake");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, new ItemStack(U.item()));
        h.assertTrue(!LastHourglass.awake(p) && LastHourglass.carries(p)
                && LastHourglass.power(p) == HourglassTuning.CARRIED_POWER, "In the bag: half");
        h.assertTrue(U.potency(p) == HourglassTuning.CARRIED_POWER, "Its downsides weigh as much");
        h.succeed();
    }

    /** Unsealed at once; sealed again only out of a fight. */
    private static void modes(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, "hourglass-test");
        ItemStack glass = p.getMainHandItem();
        UniquenessItem item = (UniquenessItem) glass.getItem();
        h.assertTrue(!LastHourglass.unsealed(p), "It starts sealed");
        HourglassFoes.fought(p);
        h.assertTrue(item.switchMode(h.getLevel(), p, glass, 1) && LastHourglass.unsealed(p), "Unsealed at once, in a fight too");
        U.state(p).remove("mode_ready");
        h.assertTrue(!item.switchMode(h.getLevel(), p, glass, 1) && LastHourglass.unsealed(p), "In a fight it will not close");
        h.assertTrue(HourglassModes.calmLeft(p) > 0, "It says how long");
        HourglassFoes.forget(p);
        h.assertTrue(item.switchMode(h.getLevel(), p, glass, 1) && !LastHourglass.unsealed(p), "Out of a fight it closes");
        h.succeed();
    }

    private static void foes(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, "hourglass-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 40);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 40);
        h.assertTrue(HourglassFoes.isFoe(p, husk) && !HourglassFoes.isFoe(p, cow) && !HourglassFoes.isFoe(p, p), "A husk is a foe, a cow is not");
        var near = HourglassFoes.near(p, 4);
        h.assertTrue(near.contains(husk) && !near.contains(cow) && !near.contains(p), "near() finds the foe alone");
        Mob great = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 500, 500);
        h.assertTrue(HourglassFoes.isBoss(great) && !HourglassFoes.isBoss(husk) && !HourglassFoes.isBoss(p), "Bosses by health, never a player");
        h.succeed();
    }

    /** A real blow starts the fight; hitting a cow does not. */
    private static void fight(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, "hourglass-test");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 40);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 40);
        cow.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1f);
        h.assertTrue(!HourglassFoes.inFight(p) && HourglassFoes.fightTicks(p) == 0, "A cow is no fight");
        husk.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1f);
        h.assertTrue(HourglassFoes.inFight(p) && HourglassFoes.sinceFight(p) == 0, "A blow given to a foe is");
        h.runAfterDelay(20, () -> {
            h.assertTrue(HourglassFoes.fightTicks(p) >= 20 && HourglassFoes.sinceFight(p) >= 20, "It counts from the first blow");
            HourglassFoes.fought(p);
            h.assertTrue(HourglassFoes.fightTicks(p) >= 20 && HourglassFoes.sinceFight(p) == 0, "Another blow keeps its beginning");
            h.succeed();
        });
    }

    /** onEnd: once when it is sealed, once when it is put away. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, LastHourglass.UNSEALED, "hourglass-test");
        if (!listening) {
            listening = true;
            LastHourglass.onEnd((player, why) -> HEARD.add(player.getUUID() + " " + why));
        }
        String me = p.getUUID() + " ";
        UniquenessTestKit.seconds(p, U, 1);
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        UniquenessTestKit.seconds(p, U, 2);
        h.assertTrue(HEARD.stream().filter((me + LastHourglass.End.SEALED)::equals).count() == 1, "Sealed: told once");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.seconds(p, U, 2);
        h.assertTrue(HEARD.stream().filter((me + LastHourglass.End.PUT_AWAY)::equals).count() == 1, "Put away: told once");
        HEARD.removeIf(heard -> heard.startsWith(me));
        h.succeed();
    }
}
