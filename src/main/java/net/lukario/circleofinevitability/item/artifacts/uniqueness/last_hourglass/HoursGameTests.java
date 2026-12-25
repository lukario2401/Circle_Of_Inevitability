package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.Hours.Hour;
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
 * Real-server checks for the Hours of The Last Hourglass (part 3): when each begins, what stops and resets them, whom a
 * holder is fighting and for how long. Run with -PonlyTests=last_hourglass_hours.
 */
public final class HoursGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_hours_turn", () -> HoursGameTests::turn);
        FUNCTIONS.register("last_hourglass_hours_sealed", () -> HoursGameTests::sealed);
        FUNCTIONS.register("last_hourglass_hours_unsealed_midway", () -> HoursGameTests::unsealedMidway);
        FUNCTIONS.register("last_hourglass_hours_calm", () -> HoursGameTests::calm);
        FUNCTIONS.register("last_hourglass_hours_each_foe", () -> HoursGameTests::eachFoe);
        FUNCTIONS.register("last_hourglass_hours_no_fight", () -> HoursGameTests::noFight);
        FUNCTIONS.register("last_hourglass_hours_run", () -> HoursGameTests::run);
        FUNCTIONS.register("last_hourglass_hours_hunted", () -> HoursGameTests::hunted);
        FUNCTIONS.register("last_hourglass_hours_end", () -> HoursGameTests::end);
    }
    private HoursGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final int NOON = Hour.NOON.start(), DUSK = Hour.DUSK.start(), MIDNIGHT = Hour.MIDNIGHT.start();

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer holder(GameTestHelper h, int mode) {
        return UniquenessTestKit.bearer(h, U, Hold.HAND, mode, "hours-test");
    }

    private static Mob husk(GameTestHelper h) {
        return TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 40, 40);
    }

    /** The player's own blow, for 1 damage. */
    private static void strikes(ServerPlayer p, LivingEntity victim) {
        ServerLevel sl = p.level();
        victim.invulnerableTime = 0;
        victim.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
    }

    /** What the listeners said of this player, until the test ends. */
    private static List<String> heard(GameTestHelper h, ServerPlayer p) {
        List<String> heard = new ArrayList<>();
        Hours.TurnListener turns = (player, hour) -> { if (player == p) heard.add(hour + (Hours.of(player) == hour ? "" : "?")); };
        Consumer<ServerPlayer> resets = player -> { if (player == p) heard.add("reset"); };
        Hours.onTurn(turns);
        Hours.onReset(resets);
        h.addCleanup(ok -> {
            Hours.offTurn(turns);
            Hours.offReset(resets);
        });
        return heard;
    }

    // =========================
    // The Hours
    // =========================

    /** Each Hour begins at its tick, is told once and in order, and never goes back. */
    private static void turn(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        List<String> heard = heard(h, p);
        h.assertTrue(Hours.of(p) == Hour.MORNING && !Hours.inFight(p), "Out of a fight it is Morning");
        strikes(p, husk(h));
        h.assertTrue(Hours.inFight(p) && Hours.of(p) == Hour.MORNING, "A blow begins a fight, at Morning");
        Hours.skip(p, NOON - 1);
        h.assertTrue(Hours.of(p) == Hour.MORNING && heard.isEmpty(), "A tick before Noon it is still Morning");
        Hours.skip(p, 1);
        h.assertTrue(Hours.of(p) == Hour.NOON && Hours.atLeast(p, Hour.NOON) && !Hours.atLeast(p, Hour.DUSK), "Noon at " + NOON);
        Hours.skip(p, MIDNIGHT - NOON);
        h.assertTrue(Hours.of(p) == Hour.MIDNIGHT && Hours.atLeast(p, Hour.DUSK), "Midnight at " + MIDNIGHT);
        Hours.skip(p, MIDNIGHT);
        h.assertTrue(heard.equals(List.of("NOON", "DUSK", "MIDNIGHT")), "Each told once, in order, none skipped: " + heard);
        h.succeed();
    }

    /** Sealed there are no Hours, but the fight and its foes are counted, dormant too. */
    private static void sealed(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED);
        List<String> heard = heard(h, p);
        Mob husk = husk(h);
        strikes(p, husk);
        Hours.skip(p, MIDNIGHT);
        h.assertTrue(Hours.of(p) == Hour.MORNING && Hours.atLeast(p, Hour.MORNING) && heard.isEmpty(), "Sealed it stays Morning");
        h.assertTrue(Hours.foughtFor(p, husk) == MIDNIGHT && Hours.fightTicks(p) == MIDNIGHT, "The fight is counted all the same");
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        Hours.skip(p, 100);
        h.assertTrue(Hours.foughtFor(p, husk) == MIDNIGHT + 100, "And dormant");
        h.succeed();
    }

    /** Unsealed in the middle of a fight the sand starts at Morning; dormant it stands still; sealed it is gone. */
    private static void unsealedMidway(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED);
        List<String> heard = heard(h, p);
        Mob husk = husk(h);
        strikes(p, husk);
        Hours.skip(p, DUSK);
        ItemStack glass = p.getMainHandItem();
        U.setMode(glass, LastHourglass.UNSEALED);
        LastHourglass.watch(p);
        h.assertTrue(Hours.of(p) == Hour.MORNING, "The Hours count from the unsealing");
        Hours.skip(p, NOON);
        h.assertTrue(Hours.of(p) == Hour.NOON && Hours.fightTicks(p) == DUSK + NOON, "Noon, " + NOON + " ticks after it");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        Hours.skip(p, MIDNIGHT);
        h.assertTrue(Hours.of(p) == Hour.MORNING, "Dormant: no Hour");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        h.assertTrue(Hours.of(p) == Hour.NOON, "Back in hand it is Noon again: the sand stood still");
        U.setMode(glass, LastHourglass.SEALED);
        LastHourglass.watch(p);
        U.setMode(glass, LastHourglass.UNSEALED);
        h.assertTrue(Hours.of(p) == Hour.MORNING && Hours.inFight(p) && Hours.foughtFor(p, husk) > 0, "Sealing it empties the Hours, not the fight");
        h.assertTrue(heard.equals(List.of("NOON", "reset")), "Told: " + heard);
        h.succeed();
    }

    /** The count begins anew once nobody has fought them for HOURS_FORGET_SECONDS, not before. */
    private static void calm(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        List<String> heard = heard(h, p);
        strikes(p, husk(h));
        Hours.skip(p, DUSK);
        int forget = HourglassTuning.HOURS_FORGET_SECONDS * 20;
        Hours.rest(p, forget - 1);
        h.assertTrue(Hours.of(p) == Hour.DUSK && Hours.calmFor(p) == forget - 1, "In the pause the Hour holds");
        Hours.rest(p, 1);
        h.assertTrue(Hours.of(p) == Hour.MORNING && !Hours.inFight(p) && Hours.fightTicks(p) == 0, "Then it is over");
        strikes(p, husk(h));
        Hours.skip(p, NOON);
        h.assertTrue(heard.equals(List.of("NOON", "DUSK", "reset", "NOON")), "And the next fight has its own Noon: " + heard);
        h.succeed();
    }

    // =========================
    // The fight
    // =========================

    /** Every foe has its own count, lost sooner than the fight, and at its death. */
    private static void eachFoe(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED);
        Mob first = husk(h), second = husk(h);
        strikes(p, first);
        Hours.skip(p, 200);
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.level().damageSources().mobAttack(second), 2f);
        h.assertTrue(Hours.foughtFor(p, second) == 0 && Hours.foes(p).size() == 2, "Whoever hurts them is a foe too, from now on");
        Hours.skip(p, 100);
        h.assertTrue(Hours.foughtFor(p, first) == 300 && Hours.foughtFor(p, second) == 100, "Each its own count");
        h.assertTrue(Hours.foes(p).equals(List.of(first, second)), "The one fought longest first");
        Hours.rest(p, HourglassTuning.FOE_FORGET_SECONDS * 20 - 1);
        strikes(p, second);
        Hours.rest(p, 1);
        h.assertTrue(Hours.foughtFor(p, first) == 0 && Hours.foughtFor(p, second) == 100 && Hours.inFight(p), "The one left alone is forgotten");
        second.discard();
        h.assertTrue(Hours.foes(p).isEmpty() && Hours.inFight(p), "Gone, but the fight is not over yet");
        h.succeed();
    }

    /** No fight: a cow, their own hand, a disease at work, someone too far away, no hourglass. */
    private static void noFight(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        ServerLevel sl = h.getLevel();
        strikes(p, TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 40));
        h.assertTrue(!Hours.inFight(p), "A cow");
        p.hurtServer(sl, sl.damageSources().magic(), 1f);
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 1f);
        h.assertTrue(!Hours.inFight(p), "Nobody, or themselves");
        Mob husk = husk(h);
        husk.hurtServer(sl, sl.damageSources().indirectMagic(husk, p), 1f);
        h.assertTrue(!Hours.inFight(p), "A disease of theirs at work in its body");
        double reach = HourglassTuning.HOURS_REACH;
        HourglassTuning.HOURS_REACH = 0;
        try {
            strikes(p, husk);
        } finally {
            HourglassTuning.HOURS_REACH = reach;
        }
        h.assertTrue(!Hours.inFight(p), "Out of reach");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        strikes(p, husk);
        Hours.skip(p, NOON);
        h.assertTrue(!Hours.inFight(p) && Hours.of(p) == Hour.MORNING && Hours.foughtFor(p, husk) == 0, "Without the hourglass");
        h.succeed();
    }

    /** Real time: it runs after a blow and stands still once the last contact is too long ago. */
    private static void run(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        Mob husk = husk(h);
        strikes(p, husk);
        h.runAfterDelay(20, () -> {
            int fought = Hours.foughtFor(p, husk);
            h.assertTrue(fought >= 18 && fought <= 22 && Hours.fightTicks(p) == fought, "20 ticks counted: " + fought);
            Hours.rest(p, HourglassTuning.FIGHT_MEMORY_SECONDS * 20);
            h.runAfterDelay(15, () -> {
                h.assertTrue(Hours.inFight(p) && Hours.foughtFor(p, husk) == fought && Hours.fightTicks(p) == fought, "In a pause it stands still");
                h.succeed();
            });
        });
    }

    /** A mob that hunts them begins no fight, but keeps one going without a blow. */
    private static void hunted(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        Mob husk = husk(h);
        husk.setTarget(p);
        h.runAfterDelay(15, () -> {
            h.assertTrue(!Hours.inFight(p), "Being looked at is no fight");
            strikes(p, husk);
            husk.setTarget(p);
            Hours.rest(p, HourglassTuning.FOE_FORGET_SECONDS * 20 - 20);
            h.runAfterDelay(15, () -> {
                h.assertTrue(Hours.calmFor(p) <= 12 && Hours.foes(p).contains(husk), "It hunts them: the fight goes on (" + Hours.calmFor(p) + ")");
                h.succeed();
            });
        });
    }

    /** Put away, and dead: all of it is gone, and told once. */
    private static void end(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED);
        List<String> heard = heard(h, p);
        Mob husk = husk(h);
        LastHourglass.watch(p);
        strikes(p, husk);
        Hours.skip(p, NOON);
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        LastHourglass.watch(p);
        h.assertTrue(!Hours.inFight(p) && Hours.foughtFor(p, husk) == 0, "Put away");
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        LastHourglass.watch(p);
        strikes(p, husk);
        Hours.skip(p, NOON);
        h.assertTrue(Hours.of(p) == Hour.NOON, "Taken up again it counts anew");
        LastHourglass.end(p, LastHourglass.End.DEATH);
        h.assertTrue(!Hours.inFight(p) && Hours.of(p) == Hour.MORNING, "Death ends it");
        h.assertTrue(heard.equals(List.of("NOON", "reset", "NOON", "reset")), "Told once each: " + heard);
        h.succeed();
    }
}
