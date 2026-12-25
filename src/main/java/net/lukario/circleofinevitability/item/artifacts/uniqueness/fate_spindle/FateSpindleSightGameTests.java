package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.combat.SightLimit;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Turning.Lady;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for what the spindle takes from its bearer's nights and eyes (part 10): Dreamless, Blind Musician, Eyeless, and the
 * shared SightLimit behind the last two. The fog itself is the client's; here is asked how far they see. Run with
 * -PonlyTests=fate_spindle_price.
 */
public final class FateSpindleSightGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_price_dreamless", () -> FateSpindleSightGameTests::dreamless);
        FUNCTIONS.register("fate_spindle_price_blind_wait", () -> FateSpindleSightGameTests::blindWait);
        FUNCTIONS.register("fate_spindle_price_blind_short", () -> FateSpindleSightGameTests::blindShort);
        FUNCTIONS.register("fate_spindle_price_blind_not_now", () -> FateSpindleSightGameTests::blindNotNow);
        FUNCTIONS.register("fate_spindle_price_blind_spares_nobody", () -> FateSpindleSightGameTests::blindSparesNobody);
        FUNCTIONS.register("fate_spindle_price_eyeless", () -> FateSpindleSightGameTests::eyeless);
        FUNCTIONS.register("fate_spindle_price_eyeless_ends", () -> FateSpindleSightGameTests::eyelessEnds);
        FUNCTIONS.register("fate_spindle_price_eyeless_and_blind", () -> FateSpindleSightGameTests::eyelessAndBlind);
        FUNCTIONS.register("fate_spindle_price_sight_limit", () -> FateSpindleSightGameTests::sightLimit);
        FUNCTIONS.register("fate_spindle_price_sight_outlines", () -> FateSpindleSightGameTests::sightOutlines);
    }
    private FateSpindleSightGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;
    private static final double NO_LIMIT = Double.MAX_VALUE;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        return UniquenessTestKit.bearer(h, U, hold, mode, "spindle-sight");
    }

    private static Wielder wielder(ServerPlayer p) {
        return UniquenessTestKit.wielder(p, U);
    }

    /** One second of the Blind Musician alone: whether the note fell. */
    private static boolean note(ServerPlayer p) {
        return BlindMusician.second(wielder(p), RandomSource.create(7));
    }

    private static double left(ServerPlayer p) {
        return U.state(p).getDoubleOr(BlindMusician.LEFT, -1);
    }

    private static void left(ServerPlayer p, double seconds) {
        U.state(p).putDouble(BlindMusician.LEFT, seconds);
    }

    private static boolean seesTo(ServerPlayer p, double blocks) {
        return blocks == NO_LIMIT ? SightLimit.of(p) == NO_LIMIT : TestKit.near(SightLimit.of(p), blocks);
    }

    /** As the bed asks (Uniquenesses.onUniquenessSleep). */
    private static boolean bedRefuses(ServerPlayer p) {
        for (Wielder w : Uniquenesses.suffering(p))
            for (UniquenessDrawback one : w.uniqueness().drawbacks())
                if (UniquenessItem.bites(one, w) && one.refusesSleep(w) != null) return true;
        return false;
    }

    // =========================
    // Dreamless
    // =========================

    private static void dreamless(GameTestHelper h) {
        for (UniquenessDrawback one : List.of(Dreamless.PRICE, BlindMusician.PRICE, Eyeless.PRICE, FatedHunter.PRICE)) {
            String name = one.getClass().getSimpleName();
            boolean sealed = one == Dreamless.PRICE || one == BlindMusician.PRICE;
            h.assertTrue(U.drawbacks().contains(one) && !one.describe().getString().isBlank(), name + " is on the spindle, with its line");
            h.assertTrue(one.appliesAt(UNSEALED) && one.appliesAt(SEALED) == sealed, name + " sealed: " + sealed);
        }
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        h.assertTrue(bedRefuses(p), "In the hand: no bed takes them");
        U.setMode(p.getMainHandItem(), UNSEALED);
        h.assertTrue(bedRefuses(p), "Unsealed neither");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(!bedRefuses(p), "Put away: they sleep");
        UniquenessTestKit.give(p, U, Hold.INVENTORY, SEALED);
        h.assertTrue(bedRefuses(p), "Dormant is no better than awake");
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(!bedRefuses(p), "Creative: spared");
        h.succeed();
    }

    // =========================
    // Blind Musician
    // =========================

    /** A wait within its numbers, counted down once a second in the hand and half as fast in the bag. */
    private static void blindWait(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED), dormant = bearer(h, Hold.INVENTORY, SEALED);
        h.assertTrue(!note(p) && left(p) >= SpindleTuning.BLIND_LEAST_SECONDS && left(p) <= SpindleTuning.BLIND_MOST_SECONDS, "The first second draws the wait, got " + left(p));
        left(p, 3);
        h.assertTrue(!note(p) && !note(p) && note(p), "Three seconds later the note falls");
        h.assertTrue(left(p) == -1 && seesTo(p, NO_LIMIT), "Not dark yet, and the next one is still to be drawn");
        left(dormant, 1);
        h.assertTrue(!note(dormant) && TestKit.near(left(dormant), 1 - SpindleTuning.CARRIED_POWER), "Dormant: at half speed, got " + left(dormant));
        h.assertTrue(note(dormant), "But it falls there too");
        dormant.getInventory().clearContent();
        left(dormant, 1);
        for (int i = 0; i < 5; i++) h.assertTrue(!note(dormant), "Put away: never");
        h.assertTrue(left(dormant) == 1, "It does not even count");
        h.succeed();
    }

    /** The note, a second, the dark, and light again: in real time. */
    private static void blindShort(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        left(p, 1);
        h.assertTrue(note(p) && seesTo(p, NO_LIMIT), "The note falls, and they still see");
        h.runAfterDelay(BlindMusician.WARNS + 5, () -> h.assertTrue(seesTo(p, SpindleTuning.BLIND_SEES), "A second later it is dark, they see " + SightLimit.of(p)));
        h.runAfterDelay(BlindMusician.WARNS + SpindleTuning.BLIND_SECONDS * 20 + 10, () -> {
            h.assertTrue(seesTo(p, NO_LIMIT), "And light again soon, they see " + SightLimit.of(p));
            h.succeed();
        });
    }

    /** Not in creative, not on top of another darkness, not right after a switch or a pick-up; and it ends with the spindle. */
    private static void blindNotNow(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        p.setGameMode(GameType.CREATIVE);
        left(p, 1);
        h.assertTrue(!note(p) && !BlindMusician.falls(p) && left(p) == 1, "Creative: never");
        p.setGameMode(GameType.SURVIVAL);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 0));
        h.assertTrue(!note(p) && left(p) > 0 && !BlindMusician.falls(p), "Blind already: later");
        p.removeEffect(MobEffects.BLINDNESS);
        left(p, 1);
        U.setMode(p.getMainHandItem(), UNSEALED);
        BlindMusician.PRICE.modeSwitched(wielder(p), UNSEALED);
        h.assertTrue(left(p) == SpindleTuning.BLIND_NOT_WITHIN_SECONDS, "Just unsealed: not for a while, got " + left(p));
        h.assertTrue(BlindMusician.falls(p) && seesTo(p, SpindleTuning.BLIND_SEES), "Dark");
        h.assertTrue(!BlindMusician.falls(p), "Never twice at once");
        FateSpindle.end(p, FateSpindle.End.SEALED);
        h.assertTrue(seesTo(p, SpindleTuning.BLIND_SEES), "Sealing it is no way out");
        left(p, 1);
        FateSpindle.end(p, FateSpindle.End.PUT_AWAY);
        h.assertTrue(seesTo(p, NO_LIMIT) && left(p) == SpindleTuning.BLIND_NOT_WITHIN_SECONDS, "Put away: light, and not again right after they pick it up");
        h.succeed();
    }

    /** No potion effect: nothing cures it, and whom nothing blinds pays it too. */
    private static void blindSparesNobody(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, SEALED);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, 2);                             // the Web Weaver, whom nothing blinds
        h.assertTrue(BlindMusician.falls(p) && seesTo(p, SpindleTuning.BLIND_SEES), "A Web Weaver: dark all the same");
        h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS) && !p.hasEffect(MobEffects.DARKNESS), "It is no effect");
        p.removeAllEffects();
        h.assertTrue(seesTo(p, SpindleTuning.BLIND_SEES), "Milk washes nothing off");
        h.succeed();
    }

    // =========================
    // Eyeless
    // =========================

    /** Only the Weaver, only unsealed, twice as far dormant, never in creative. */
    private static void eyeless(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED), dormant = bearer(h, Hold.INVENTORY, UNSEALED), creative = bearer(h, Hold.HAND, UNSEALED);
        Turning.set(p, Lady.GATHERER, 0);
        Eyeless.PRICE.second(wielder(p));
        h.assertTrue(seesTo(p, NO_LIMIT), "The Gatherer has eyes");
        Turning.set(p, Lady.WEAVER, 0);
        h.assertTrue(seesTo(p, SpindleTuning.EYELESS_SEES), "The Weaver steps forward: at once, they see " + SightLimit.of(p));
        Eyeless.PRICE.second(wielder(p));
        h.assertTrue(seesTo(p, SpindleTuning.EYELESS_SEES), "And as long as she leads");
        Turning.set(p, Lady.JUDGE, 0);
        h.assertTrue(seesTo(p, NO_LIMIT), "The Judge has no head, but she lets them see");
        Turning.set(dormant, Lady.WEAVER, 0);
        h.assertTrue(seesTo(dormant, SpindleTuning.EYELESS_SEES / SpindleTuning.CARRIED_POWER), "Dormant: twice as far, got " + SightLimit.of(dormant));
        creative.setGameMode(GameType.CREATIVE);
        Turning.set(creative, Lady.WEAVER, 0);
        Eyeless.PRICE.second(wielder(creative));
        h.assertTrue(seesTo(creative, NO_LIMIT), "Creative: spared");
        h.succeed();
    }

    private static void eyelessEnds(GameTestHelper h) {
        for (FateSpindle.End why : FateSpindle.End.values()) {
            ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
            Turning.set(p, Lady.WEAVER, 0);
            h.assertTrue(seesTo(p, SpindleTuning.EYELESS_SEES), "She leads");
            if (why == FateSpindle.End.SEALED) U.setMode(p.getMainHandItem(), SEALED);
            if (why == FateSpindle.End.PUT_AWAY) p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            FateSpindle.end(p, why);
            h.assertTrue(seesTo(p, NO_LIMIT), why + ": their own eyes again, they see " + SightLimit.of(p));
        }
        h.succeed();
    }

    /** The darkness holds while it lasts, and takes nothing of the other with it. */
    private static void eyelessAndBlind(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, UNSEALED);
        Turning.set(p, Lady.WEAVER, 0);
        h.assertTrue(BlindMusician.falls(p) && seesTo(p, SpindleTuning.BLIND_SEES), "Darker than eyeless");
        Eyeless.PRICE.second(wielder(p));
        h.assertTrue(seesTo(p, SpindleTuning.BLIND_SEES), "The wider limit does not lift the nearer");
        SightLimit.lift(p, BlindMusician.DARK);
        h.assertTrue(seesTo(p, SpindleTuning.EYELESS_SEES), "It ends: eyeless still, they see " + SightLimit.of(p));
        h.succeed();
    }

    // =========================
    // SightLimit (combat/)
    // =========================

    private static void sightLimit(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "sight-limit");
        h.assertTrue(seesTo(p, NO_LIMIT) && !SightLimit.isOn(p, "far"), "No limit");
        SightLimit.set(p, "far", 20, 0x101010, 30);
        SightLimit.set(p, "near", 4, 0, 10);
        h.assertTrue(seesTo(p, 4) && SightLimit.isOn(p, "far") && SightLimit.isOn(p, "near"), "Two of them: the nearer holds");
        SightLimit.lift(p, "nobody's");
        SightLimit.set(p, "far", 12, 0x101010, 30);
        h.assertTrue(seesTo(p, 4), "Set again: still the nearer");
        h.runAfterDelay(15, () -> h.assertTrue(seesTo(p, 12) && !SightLimit.isOn(p, "near"), "It ran out: the other one, they see " + SightLimit.of(p)));
        h.runAfterDelay(35, () -> {
            h.assertTrue(seesTo(p, NO_LIMIT) && !SightLimit.isOn(p, "far"), "Both ran out");
            SightLimit.set(p, "far", 12, 0, 100);
            SightLimit.set(p, "far", 12, 0, 0);
            h.assertTrue(seesTo(p, NO_LIMIT), "No time: lifted");
            h.succeed();
        });
    }

    /** Whoever is past it shows, but nobody that open eyes would not have seen. */
    private static void sightOutlines(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "sight-outline");
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1));
        h.assertTrue(SightLimit.outlined(p).isEmpty(), "No limit, no outlines");
        SightLimit.set(p, "eyes", .5, 0, 100, 2.4);
        h.assertTrue(SightLimit.outlined(p).contains(husk), "Past the limit: an outline");
        husk.setInvisible(true);
        h.assertTrue(!SightLimit.outlined(p).contains(husk), "The invisible gives itself away to nobody");
        husk.setInvisible(false);
        SightLimit.set(p, "eyes", 2.4, 0, 100, 48);
        h.assertTrue(!SightLimit.outlined(p).contains(husk), "Within it they see it as it is");
        SightLimit.set(p, "eyes", .5, 0, 100, 2.4);
        SightLimit.set(p, "dark", .3, 0, 100);
        h.assertTrue(SightLimit.outlined(p).isEmpty(), "A nearer limit without outlines: nothing at all");
        h.succeed();
    }
}
