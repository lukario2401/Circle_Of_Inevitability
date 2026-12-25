package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessKey;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Real-server checks for The Fate Spindle's core (part 1): the item and its drop, awake and dormant, its own Pathway, sealed
 * and unsealed, what R and its list do in each, and onEnd. Run with -PonlyTests=fate_spindle (every part's tests).
 */
public final class FateSpindleGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_registered", () -> FateSpindleGameTests::registered);
        FUNCTIONS.register("fate_spindle_power", () -> FateSpindleGameTests::power);
        FUNCTIONS.register("fate_spindle_own_pathway", () -> FateSpindleGameTests::ownPathway);
        FUNCTIONS.register("fate_spindle_modes", () -> FateSpindleGameTests::modes);
        FUNCTIONS.register("fate_spindle_key", () -> FateSpindleGameTests::key);
        FUNCTIONS.register("fate_spindle_picks", () -> FateSpindleGameTests::picks);
        FUNCTIONS.register("fate_spindle_ends", () -> FateSpindleGameTests::ends);
    }
    private FateSpindleGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final String NAME = "spindle-core";

    private static final List<String> HEARD = new ArrayList<>();
    private static boolean listening;

    /** The item, its shape as a Uniqueness, its drop, its list. */
    private static void registered(GameTestHelper h) {
        h.assertTrue(U.is(new ItemStack(ModItems.FATE_SPINDLE.get())), "ModItems.FATE_SPINDLE is the spindle");
        h.assertTrue(U.isCastInModes() && !U.isPassive() && U.hasNoMeter() && U.keyOnly(), "It casts from R alone, in two modes, with no meter");
        h.assertTrue(U.levels().size() == 2, "Two modes: sealed and unsealed");
        h.assertTrue(!U.boons().isEmpty() && U.boons().getFirst() == FateSpindle.CORE, "SpindleCore is its first boon");
        h.assertTrue(SpindleWiring.connected(), "The parts are joined");
        var drop = BeyonderMobRules.UNIQUENESSES.get(EternalEdict.PATHWAY);
        h.assertTrue(drop != null && drop.get() == ModItems.FATE_SPINDLE.get(), "Eternal Edict bosses drop it");
        h.assertTrue(U.tooltip() != null, "It has its tooltip");
        Set<String> ids = new HashSet<>();
        for (UniquePower power : U.powers()) {
            h.assertTrue(ids.add(power.id()) && power.id().startsWith(FateSpindle.ID + "/"), "One of a kind, under its own name: " + power.id());
            h.assertTrue(!power.description().isEmpty(), power.id() + " says what it does");
        }
        h.succeed();
    }

    /** Full strength in either hand, half in the bag (and no R there), nothing without it. */
    private static void power(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, NAME);
        h.assertTrue(FateSpindle.power(p) == 0 && !FateSpindle.carries(p), "Not on them: nothing");
        UniquenessTestKit.give(p, U, Hold.OFF_HAND, 0);
        h.assertTrue(FateSpindle.awake(p) && FateSpindle.power(p) == SpindleTuning.AWAKE_POWER, "Off hand: awake");
        h.assertTrue(UniquenessKey.candidates(p).size() == 1, "R reaches it there");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        UniquenessTestKit.give(p, U, Hold.INVENTORY, 0);
        h.assertTrue(!FateSpindle.awake(p) && FateSpindle.carries(p) && FateSpindle.power(p) == SpindleTuning.CARRIED_POWER, "In the bag: half");
        h.assertTrue(UniquenessKey.candidates(p).isEmpty(), "R does not reach it there");
        h.succeed();
    }

    /** Half again as strong for a Beyonder of the Eternal Edict; its downsides never weigh more for that. */
    private static void ownPathway(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, NAME);
        h.assertTrue(!FateSpindle.isOfItsPathway(p), "Nobody of the Pathway yet");
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        h.assertTrue(FateSpindle.power(p) == SpindleTuning.AWAKE_POWER * SpindleTuning.OWN_POWER, "The Pathway's own: half again");
        h.assertTrue(U.potency(p) == 1f, "Its downsides stay at full strength, no more");
        h.succeed();
    }

    /** Unsealed at once; sealed again only out of a fight. */
    private static void modes(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, NAME);
        ItemStack spindle = p.getMainHandItem();
        UniquenessItem item = (UniquenessItem) spindle.getItem();
        h.assertTrue(!FateSpindle.unsealed(p), "It starts sealed");
        SpindleFoes.fought(p);
        h.assertTrue(item.switchMode(h.getLevel(), p, spindle, 1) && FateSpindle.unsealed(p), "Unsealed at once, in a fight too");
        U.state(p).remove("mode_ready");
        h.assertTrue(!item.switchMode(h.getLevel(), p, spindle, 1) && FateSpindle.unsealed(p), "In a fight the eye will not close");
        h.assertTrue(SpindleModes.calmLeft(p) > 0, "It says how long");
        SpindleFoes.forget(p);
        h.assertTrue(item.switchMode(h.getLevel(), p, spindle, 1) && !FateSpindle.unsealed(p), "Out of a fight it closes");
        h.succeed();
    }

    /** Sneak + R opens its list and leaves the mode alone; R never switches it either. */
    private static void key(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, NAME);
        UniquenessItem.castFromKey(p.level(), p, true);
        AbilityList open = AbilityList.openFor(p);
        h.assertTrue(open != null && open.id().equals(U.id() + "_select"), "Sneak + R opens its list");
        AbilityList.handleChoice(p, open.id(), List.of());
        h.assertTrue(!FateSpindle.unsealed(p), "And leaves the eye closed");
        UniquenessItem.castFromKey(p.level(), p, false);
        h.assertTrue(!FateSpindle.unsealed(p), "R casts, it does not switch");
        h.assertTrue(UniquenessKey.hasOwnList(p, UniquenessKey.candidates(p).getFirst()), "The chooser opens its list too");
        h.succeed();
    }

    /** One pick for both modes, but an unsealed-only one is kept for the open eye alone. */
    private static void picks(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, NAME);
        UniquePower both = null, open = null;
        for (UniquePower power : U.powers()) {
            if (U.powerMode(power) < 0) both = power;
            else if (U.powerMode(power) == FateSpindle.UNSEALED) open = power;
        }
        h.assertTrue(both != null && open != null, "There are powers of both kinds");
        U.selectIn(p, FateSpindle.UNSEALED, both);
        h.assertTrue(U.selectedIn(p, FateSpindle.SEALED) == both && U.selectedIn(p, FateSpindle.UNSEALED) == both, "Picked once, picked for both");
        U.selectIn(p, FateSpindle.UNSEALED, open);
        h.assertTrue(U.selectedIn(p, FateSpindle.SEALED) == both && U.selectedIn(p, FateSpindle.UNSEALED) == open, "The unsealed one only where it works");
        h.assertTrue(!U.powersIn(FateSpindle.SEALED).contains(open) && U.powersIn(FateSpindle.UNSEALED).contains(both), "Unsealed, everything sealed still works");
        h.succeed();
    }

    /** onEnd: once when it is sealed, once when it is put away. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, FateSpindle.UNSEALED, NAME);
        if (!listening) {
            listening = true;
            FateSpindle.onEnd((player, why) -> HEARD.add(player.getUUID() + " " + why));
        }
        String me = p.getUUID() + " ";
        UniquenessTestKit.seconds(p, U, 1);
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        UniquenessTestKit.seconds(p, U, 2);
        h.assertTrue(HEARD.stream().filter((me + FateSpindle.End.SEALED)::equals).count() == 1, "Sealed: told once");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        UniquenessTestKit.seconds(p, U, 2);
        h.assertTrue(HEARD.stream().filter((me + FateSpindle.End.PUT_AWAY)::equals).count() == 1, "Put away: told once");
        HEARD.removeIf(heard -> heard.startsWith(me));
        h.succeed();
    }
}
