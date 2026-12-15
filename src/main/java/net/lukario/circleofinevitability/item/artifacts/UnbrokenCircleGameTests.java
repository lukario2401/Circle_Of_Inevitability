package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionLent;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.LedgerOfSufferingsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ReturnToBeginningBoon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.BEGINNING;
import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.END;
import static net.lukario.circleofinevitability.item.artifacts.UnbrokenCircle.PROCESS;

/**
 * Real-server checks for The Unbroken Circle. Run with -PunbrokenCircleTests. Test players never tick: each test
 * runs the uniqueness's seconds itself (Uniqueness.second) or turns it (Uniqueness.turnTo).
 */
public final class UnbrokenCircleGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("unbroken_circle_turning", () -> UnbrokenCircleGameTests::turning);
        FUNCTIONS.register("unbroken_circle_right_click", () -> UnbrokenCircleGameTests::rightClick);
        FUNCTIONS.register("unbroken_circle_ledger", () -> UnbrokenCircleGameTests::ledger);
        FUNCTIONS.register("unbroken_circle_return", () -> UnbrokenCircleGameTests::returnToBeginning);
        FUNCTIONS.register("unbroken_circle_repetition", () -> UnbrokenCircleGameTests::repetition);
        FUNCTIONS.register("unbroken_circle_destined_end", () -> UnbrokenCircleGameTests::destinedEnd);
        FUNCTIONS.register("unbroken_circle_unclosed", () -> UnbrokenCircleGameTests::unclosed);
        FUNCTIONS.register("unbroken_circle_every_circle_ends", () -> UnbrokenCircleGameTests::everyCircleEnds);
        FUNCTIONS.register("unbroken_circle_endurance", () -> UnbrokenCircleGameTests::endurance);
        FUNCTIONS.register("unbroken_circle_twelve_hours", () -> UnbrokenCircleGameTests::twelveHours);
        FUNCTIONS.register("unbroken_circle_tolling_bell", () -> UnbrokenCircleGameTests::tollingBell);
        FUNCTIONS.register("unbroken_circle_what_was_undone", () -> UnbrokenCircleGameTests::whatWasUndone);
        FUNCTIONS.register("unbroken_circle_death_foretold", () -> UnbrokenCircleGameTests::deathForetold);
        FUNCTIONS.register("unbroken_circle_states", () -> UnbrokenCircleGameTests::states);
    }
    private UnbrokenCircleGameTests() {}

    private static final Uniqueness U = UnbrokenCircle.UNIQUENESS;

    /** A survival test player with the Circle in phase 'mode', worn on the chest ('worn') or in the inventory. */
    private static ServerPlayer player(GameTestHelper h, boolean worn, int mode) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "unbroken-circle-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, .5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        ItemStack circle = new ItemStack(U.item());
        U.setMode(circle, mode);
        if (worn) p.setItemSlot(EquipmentSlot.CHEST, circle);
        else p.getInventory().add(circle);
        h.addCleanup(ok -> p.discard());
        return p;
    }

    private static ItemStack circle(ServerPlayer p) {
        return SealedArtifacts.carried(p, U.id());
    }

    private static Wielder wielder(ServerPlayer p) {
        return U.wielder(p.level(), p, circle(p));
    }

    /** 'n' seconds of the Circle, as the carrying tick would run them. */
    private static void seconds(ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) U.second(p.level(), p, circle(p));
    }

    private static void turnTo(ServerPlayer p, int to) {
        U.turnTo(p.level(), p, circle(p), to);
    }

    /** A still husk (no sunburn) with 'max' health, of which it has 'health'. */
    private static Mob husk(GameTestHelper h, float max, float health) {
        Mob husk = h.spawn(EntityTypes.HUSK, new BlockPos(1, 1, 1));
        husk.setNoAi(true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(max);
        husk.setHealth(health);
        return husk;
    }

    private static void strike(ServerPlayer p, Mob victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer(p.level(), p.damageSources().playerAttack(p), amount);
    }

    private static void turning(GameTestHelper h) {
        ServerPlayer p = player(h, true, BEGINNING);
        h.assertTrue(U.turnsByItself() && U.wornSlot() == EquipmentSlot.CHEST, "It turns by itself, worn on the chest");
        seconds(p, UnbrokenCircle.PHASE_SECONDS[0] - 1);
        h.assertTrue(U.mode(circle(p)) == BEGINNING && U.state(p).getIntOr(Uniqueness.TURN_LEFT, -1) == 1,
                "One second before the turn it is still the Beginning (left " + U.state(p).getIntOr(Uniqueness.TURN_LEFT, -1) + ")");
        seconds(p, 1);
        h.assertTrue(U.mode(circle(p)) == PROCESS, "Then the Process");
        seconds(p, UnbrokenCircle.PHASE_SECONDS[1]);
        h.assertTrue(U.mode(circle(p)) == END, "Then the End");
        h.assertTrue(U.state(p).getIntOr(Uniqueness.CIRCLES, 0) == 0, "No circle closed yet");
        seconds(p, UnbrokenCircle.PHASE_SECONDS[2]);
        h.assertTrue(U.mode(circle(p)) == BEGINNING && U.state(p).getIntOr(Uniqueness.CIRCLES, 0) == 1,
                "Then the Beginning again: one whole circle");

        ServerPlayer carried = player(h, false, BEGINNING);
        seconds(carried, 300);
        h.assertTrue(U.mode(circle(carried)) == BEGINNING && !wielder(carried).empowered(),
                "Only carried, it never turns");
        h.succeed();
    }

    private static void rightClick(GameTestHelper h) {
        ServerPlayer p = player(h, false, BEGINNING);
        ItemStack held = circle(p).copy();
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.MAINHAND, held);
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
        ItemStack inHand = p.getMainHandItem();
        SealedArtifactItem item = (SealedArtifactItem) inHand.getItem();
        item.useFrom(p.level(), p, inHand, false);
        h.runAfterDelay(3, () -> {                                  // the swap happens a tick later
            ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
            h.assertTrue(chest.is(U.item()) && U.mode(chest) == BEGINNING, "Right-click in hand puts it on, its phase unchanged");
            h.assertTrue(p.getMainHandItem().is(net.minecraft.world.item.Items.IRON_CHESTPLATE), "...and what was worn goes to the hand");
            h.succeed();
        });
    }

    private static void ledger(GameTestHelper h) {
        ServerPlayer p = player(h, true, PROCESS);
        Mob husk = husk(h, 200, 200);
        husk.setPos(p.getX() + 1, p.getY(), p.getZ());
        U.state(p).putLong(net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.FatedStepBoon.READY, Long.MAX_VALUE);   // no lucky miss
        p.hurtServer(p.level(), p.damageSources().mobAttack(husk), 10);
        float written = LedgerOfSufferingsBoon.total(wielder(p));
        h.assertTrue(written > 9.9f && written < 10.1f, "The wound is written whole (the Process softens nothing): " + written);
        h.assertTrue(LedgerOfSufferingsBoon.lastWound(wielder(p)) == written, "...as the last wound too");
        p.setHealth(5);
        turnTo(p, END);
        h.assertTrue(p.getHealth() > 5 + written * .8f - .1f, "Turning into the End heals 80% of it: " + p.getHealth());
        h.assertTrue(husk.getHealth() <= 200 - written * 1.5f + .1f, "...and the author pays it back 150%: " + husk.getHealth());
        h.assertTrue(LedgerOfSufferingsBoon.total(wielder(p)) == 0, "The ledger is clean");
        float health = p.getHealth();
        turnTo(p, BEGINNING);
        turnTo(p, PROCESS);
        h.assertTrue(p.getHealth() <= health, "Only the End redeems");
        h.succeed();
    }

    private static void returnToBeginning(GameTestHelper h) {
        ServerPlayer p = player(h, true, BEGINNING);
        seconds(p, 1);                                                   // it marks where the circle began
        h.assertTrue(ReturnToBeginningBoon.ready(wielder(p)), "The return waits");
        Vec3 mark = p.position();
        p.setPos(mark.x + 1, mark.y, mark.z);
        p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 1000);
        h.assertTrue(p.isAlive() && p.getHealth() >= p.getMaxHealth() / 2 - .01f, "A killing blow sends them back (" + p.getHealth() + ")");
        h.assertTrue(p.position().distanceTo(mark) < .5, "...to where the circle began: " + p.position() + " vs " + mark);
        h.assertTrue(!ReturnToBeginningBoon.ready(wielder(p)), "Spent for this circle");
        turnTo(p, END);
        turnTo(p, BEGINNING);
        h.assertTrue(ReturnToBeginningBoon.ready(wielder(p)), "A new circle, a new return");
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 1000);
        h.assertTrue(p.isAlive(), "Saved again in the new circle");
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 1000);
        h.assertTrue(!p.isAlive(), "...but only once in it");
        h.succeed();
    }

    private static void repetition(GameTestHelper h) {
        ServerPlayer p = player(h, true, PROCESS);
        Mob husk = husk(h, 500, 500);
        strike(p, husk, 4);
        strike(p, husk, 4);
        float afterTwo = husk.getHealth();
        h.runAfterDelay(15, () -> {
            h.assertTrue(husk.getHealth() == afterTwo, "Two blows: nothing repeats (" + husk.getHealth() + " vs " + afterTwo + ")");
            strike(p, husk, 4);
            float afterThree = husk.getHealth();
            h.runAfterDelay(15, () -> {
                h.assertTrue(husk.getHealth() < afterThree - 1, "The 3rd blow happens again (" + husk.getHealth() + " vs " + afterThree + ")");
                h.succeed();
            });
        });
    }

    private static void destinedEnd(GameTestHelper h) {
        ServerPlayer end = player(h, true, END);
        Mob doomed = husk(h, 100, 30);
        strike(end, doomed, 10);                                         // 30 - 10 x 1.3 x 1.15 = 15: under 30%
        h.assertTrue(!doomed.isAlive(), "In the End, a blow that leaves it under 30% ends it (" + doomed.getHealth() + ")");
        Mob healthy = husk(h, 100, 100);
        strike(end, healthy, 10);
        h.assertTrue(healthy.isAlive() && healthy.getHealth() > 80, "A blow that leaves more is only a blow");
        ServerPlayer process = player(h, true, PROCESS);
        Mob spared = husk(h, 100, 30);
        strike(process, spared, 10);
        h.assertTrue(spared.isAlive(), "Outside the End there is no destined end (" + spared.getHealth() + ")");
        h.succeed();
    }

    private static void unclosed(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // Taken off into the inventory during the End.
        ServerPlayer off = player(h, true, END);
        off.hurtServer(level, off.damageSources().generic(), 4);         // something in the ledger
        h.assertTrue(LedgerOfSufferingsBoon.total(wielder(off)) > 0, "A wound is written");
        seconds(off, 1);
        off.setHealth(20);
        ItemStack chest = off.getItemBySlot(EquipmentSlot.CHEST);
        off.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        off.getInventory().add(chest);
        seconds(off, 1);
        h.assertTrue(off.getHealth() <= 20 - 7.9f, "Taken off in the End: 4 hearts (" + off.getHealth() + ")");
        h.assertTrue(U.mode(circle(off)) == BEGINNING, "...and the circle begins again");
        h.assertTrue(LedgerOfSufferingsBoon.total(wielder(off)) == 0, "...and the ledger is lost");
        seconds(off, 1);
        h.assertTrue(off.getHealth() <= 20 - 7.9f && off.getHealth() > 20 - 8.1f, "Once");

        // The End closing on its own, worn: no harm.
        ServerPlayer kept = player(h, true, END);
        seconds(kept, 1);
        kept.setHealth(20);
        U.setMode(circle(kept), PROCESS);                                // as if another phase began (no circle closes)
        seconds(kept, 1);
        h.assertTrue(kept.getHealth() == 20, "Worn through the End's turn: no break (" + kept.getHealth() + ")");

        // Put away altogether (a chest, the ground), and in the Process: that breaks it too, in every phase.
        ServerPlayer away = player(h, true, PROCESS);
        seconds(away, 1);
        away.setHealth(20);
        away.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        seconds(away, 1);
        h.assertTrue(away.getHealth() <= 20 - 7.9f, "Put away in the Process: 4 hearts as well (" + away.getHealth() + ")");
        h.succeed();
    }

    private static void everyCircleEnds(GameTestHelper h) {
        ServerPlayer p = player(h, true, END);
        turnTo(p, BEGINNING);
        h.assertTrue(p.getHealth() <= 20 - 3.9f && p.getHealth() >= 20 - 4.1f, "An empty circle: 2 hearts (" + p.getHealth() + ")");
        h.assertTrue(U.state(p).getIntOr(Uniqueness.CIRCLES, 0) == 1, "One circle closed");
        p.setHealth(20);
        U.setMode(circle(p), END);
        turnTo(p, BEGINNING);
        h.assertTrue(p.getHealth() <= 20 - 7.9f && p.getHealth() >= 20 - 8.1f, "Two in a row: 4 hearts (" + p.getHealth() + ")");
        p.setHealth(20);
        U.setMode(circle(p), PROCESS);
        turnTo(p, BEGINNING);                                   // /uniqueness mode 0 from the Process: no circle closed
        h.assertTrue(p.getHealth() == 20, "Only a circle closing from the End costs (" + p.getHealth() + ")");

        // A fresh wielder (every 3rd circle is a Destined Fate that nothing touches: DestinedFateBoon).
        p = player(h, true, END);
        Mob prey = husk(h, 20, 20);
        strike(p, prey, 1000);
        h.assertTrue(!prey.isAlive(), "A life ends");
        p.setHealth(20);
        U.setMode(circle(p), END);
        turnTo(p, BEGINNING);
        h.assertTrue(p.getHealth() == 20, "A circle that ended something costs nothing (" + p.getHealth() + ")");
        p.setHealth(20);
        U.setMode(circle(p), END);
        turnTo(p, BEGINNING);
        h.assertTrue(p.getHealth() <= 20 - 3.9f && p.getHealth() >= 20 - 4.1f, "...and the count starts over (" + p.getHealth() + ") " + U.state(p) + " inv " + p.invulnerableTime + " alive " + p.isAlive());
        h.succeed();
    }

    private static void endurance(GameTestHelper h) {
        ServerPlayer begin = player(h, true, BEGINNING);
        begin.setHealth(4);
        begin.heal(4);
        h.assertTrue(Math.abs(begin.getHealth() - 6) < .01f, "In the Beginning healing reaches you at half (" + begin.getHealth() + ")");
        ServerPlayer end = player(h, true, END);
        end.setHealth(4);
        end.heal(4);
        h.assertTrue(Math.abs(end.getHealth() - 6) < .01f, "In the End too: every price in every phase (" + end.getHealth() + ")");
        ServerPlayer carried = player(h, false, BEGINNING);
        carried.setHealth(4);
        carried.heal(4);
        h.assertTrue(Math.abs(carried.getHealth() - 7.2f) < .01f, "Only carried, 40% of the loss (" + carried.getHealth() + ")");
        h.succeed();
    }

    private static void twelveHours(GameTestHelper h) {
        ServerPlayer p = player(h, true, BEGINNING);
        turnTo(p, BEGINNING);                                            // the hours are full as the Beginning begins
        Mob husk = husk(h, 200, 200);
        husk.setPos(p.getX() + 1, p.getY(), p.getZ());
        p.hurtServer(p.level(), p.damageSources().mobAttack(husk), 10);
        float written = LedgerOfSufferingsBoon.total(wielder(p));
        h.assertTrue(written > 2.9f && written < 3.1f, "An hour halves the blow, and the Beginning lets 60% land: " + written);
        h.assertTrue(U.state(p).getIntOr(net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TwelveHoursBoon.HOURS, -1) == 11,
                "...and one hour is spent");
        h.succeed();
    }

    private static void tollingBell(GameTestHelper h) {
        ServerPlayer p = player(h, true, PROCESS);
        Mob husk = husk(h, 100, 100);
        turnTo(p, END);                                                  // the first toll comes a second into the End
        seconds(p, 1);
        h.assertTrue(husk.getHealth() < 100, "The bell strikes a monster near you (" + husk.getHealth() + ")");
        h.assertTrue(husk.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "...and slows it");
        h.succeed();
    }

    private static void whatWasUndone(GameTestHelper h) {
        ServerPlayer p = player(h, true, BEGINNING);
        turnTo(p, BEGINNING);
        seconds(p, 11);                                                  // whole for 11 s
        p.setHealth(8);
        seconds(p, 1);                                                   // the 12th second turns the wound back
        h.assertTrue(p.getHealth() > 19.9f, "What was done is undone (" + p.getHealth() + ")");
        ServerPlayer present = player(h, true, PROCESS);
        seconds(present, 11);
        present.setHealth(8);
        seconds(present, 1);
        h.assertTrue(present.getHealth() < 9, "Only in the past (" + present.getHealth() + ")");
        h.succeed();
    }

    private static void deathForetold(GameTestHelper h) {
        ServerPlayer p = player(h, true, END);
        Mob next = husk(h, 100, 100);
        Mob prey = husk(h, 20, 20);
        strike(p, prey, 1000);
        h.assertTrue(!prey.isAlive(), "A life ends in the End");
        h.runAfterDelay(10, () -> {
            h.assertTrue(next.getHealth() <= 66, "...and its death leaps to the next foe (" + next.getHealth() + ")");
            h.succeed();
        });
    }

    /** Each phase lends one state's abilities: the key casts only those, each phase keeps its own pick, and the
     *  Present State and the Redemption Instinct hold only in theirs. */
    private static void states(GameTestHelper h) {
        h.assertTrue(U.powersIn(UnbrokenCircle.SINNER_PHASE).equals(java.util.List.of(UnbrokenCircle.RETURN_TO_THE_PAST,
                UnbrokenCircle.SINS_COME_DUE, UnbrokenCircle.FALSE_CAUSE)), "The past lends the Sinner's three");
        h.assertTrue(U.powersIn(UnbrokenCircle.SUFFERER_PHASE).equals(java.util.List.of(UnbrokenCircle.REENACTMENT)),
                "The present lends Reenactment");
        h.assertTrue(U.powersIn(UnbrokenCircle.ANGEL_PHASE).equals(java.util.List.of(UnbrokenCircle.FIXED_FATE,
                UnbrokenCircle.A_NEW_POSSIBILITY, UnbrokenCircle.THROUGH_THE_RIVER)), "The future lends the Angel's three");

        ServerPlayer p = player(h, true, UnbrokenCircle.SINNER_PHASE);
        h.assertTrue(U.selectedIn(p, UnbrokenCircle.SINNER_PHASE) == UnbrokenCircle.RETURN_TO_THE_PAST, "Unpicked, the first answers");
        U.selectIn(p, UnbrokenCircle.SINNER_PHASE, UnbrokenCircle.FALSE_CAUSE);
        h.assertTrue(U.selectedIn(p, UnbrokenCircle.SINNER_PHASE) == UnbrokenCircle.FALSE_CAUSE
                && U.selectedIn(p, UnbrokenCircle.ANGEL_PHASE) == UnbrokenCircle.FIXED_FATE, "Each phase keeps its own pick");
        U.selectIn(p, UnbrokenCircle.ANGEL_PHASE, UnbrokenCircle.REENACTMENT);
        h.assertTrue(U.selectedIn(p, UnbrokenCircle.ANGEL_PHASE) == UnbrokenCircle.FIXED_FATE, "A pick from another phase is ignored");

        seconds(p, 1);
        h.assertFalse(AngelOfRedemptionLent.inPresentState(p),
                "No Present State in the past");
        turnTo(p, UnbrokenCircle.SUFFERER_PHASE);
        seconds(p, 1);
        h.assertTrue(AngelOfRedemptionLent.inPresentState(p),
                "The Present State holds in the present");
        h.succeed();
    }
}
