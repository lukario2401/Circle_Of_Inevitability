package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for the Fated Hunter (part 10): when it comes and when it does not, what it is, when it goes, and what its death
 * pays. Its seconds are told what time it is, so nobody waits for minutes, and it is let stand up beside its prey instead of 16 blocks
 * away. Run with -PonlyTests=fate_spindle_price.
 */
public final class FateSpindleHunterGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_price_hunter_comes", () -> FateSpindleHunterGameTests::comes);
        FUNCTIONS.register("fate_spindle_price_hunter_wait", () -> FateSpindleHunterGameTests::waits);
        FUNCTIONS.register("fate_spindle_price_hunter_not_now", () -> FateSpindleHunterGameTests::notNow);
        FUNCTIONS.register("fate_spindle_price_hunter_boss", () -> FateSpindleHunterGameTests::boss);
        FUNCTIONS.register("fate_spindle_price_hunter_ends", () -> FateSpindleHunterGameTests::ends);
        FUNCTIONS.register("fate_spindle_price_hunter_loses", () -> FateSpindleHunterGameTests::loses);
        FUNCTIONS.register("fate_spindle_price_hunter_gives_up", () -> FateSpindleHunterGameTests::givesUp);
        FUNCTIONS.register("fate_spindle_price_hunter_pays", () -> FateSpindleHunterGameTests::pays);
        FUNCTIONS.register("fate_spindle_price_hunter_strength", () -> FateSpindleHunterGameTests::strength);
        FUNCTIONS.register("fate_spindle_price_hunter_stray", () -> FateSpindleHunterGameTests::stray);
    }
    private FateSpindleHunterGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final int SEALED = FateSpindle.SEALED, UNSEALED = FateSpindle.UNSEALED;
    private static final double FULL = FateDebt.FULL, HALF = FULL * SpindleTuning.HUNTER_FROM;

    /** On Peaceful no monster stands up at all. */
    private static boolean peaceful(GameTestHelper h) {
        if (FatedHunter.mayCome(h.getLevel().getDifficulty())) return false;
        h.succeed();
        return true;
    }

    /** A bearer who owes this much, on a floor of stone, with no fight behind them. */
    private static ServerPlayer debtor(GameTestHelper h, Hold hold, int mode, double debt) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(2, 0, 2)))
            if (!h.getBlockState(pos).is(Blocks.STONE)) TestKit.setBlock(h, pos.immutable(), Blocks.STONE.defaultBlockState());
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "spindle-hunted");
        h.addCleanup(ok -> FatedHunter.leaves(p));
        FateDebt.set(p, debt);
        SpindleFoes.forget(p);
        return p;
    }

    /** The hunter stands up beside them, and only a boss in the test's own cage counts. */
    private static void here(Runnable body) {
        double near = SpindleTuning.HUNTER_NEAR, far = SpindleTuning.HUNTER_FAR, reach = SpindleTuning.HUNTER_BOSS_REACH;
        SpindleTuning.HUNTER_NEAR = 1;
        SpindleTuning.HUNTER_FAR = 1.3;
        SpindleTuning.HUNTER_BOSS_REACH = 2.4;
        try {
            body.run();
        } finally {
            SpindleTuning.HUNTER_NEAR = near;
            SpindleTuning.HUNTER_FAR = far;
            SpindleTuning.HUNTER_BOSS_REACH = reach;
        }
    }

    /** One second of this price alone, 'after' seconds from now. */
    private static void second(ServerPlayer p, int after) {
        here(() -> FatedHunter.second(UniquenessTestKit.wielder(p, U), now(p) + after * 20L, p.getRandom()));
    }

    private static long now(ServerPlayer p) {
        return p.level().getGameTime();
    }

    private static double left(ServerPlayer p) {
        return U.state(p).getDoubleOr(FatedHunter.LEFT, -1);
    }

    private static void left(ServerPlayer p, double seconds) {
        U.state(p).putDouble(FatedHunter.LEFT, seconds);
    }

    /** Its wait is over: the next second brings it, unless something keeps it. */
    private static void due(ServerPlayer p) {
        left(p, .1);
    }

    /** Somebody with one after them. */
    private static ServerPlayer hunted(GameTestHelper h, double debt) {
        ServerPlayer p = debtor(h, Hold.HAND, UNSEALED, debt);
        due(p);
        for (int i = 0; i < 5 && FatedHunter.of(p) == null; i++) {                        // (a place beside them is a matter of luck)
            due(p);
            second(p, 0);
        }
        h.assertTrue(FatedHunter.of(p) != null, "It came");
        return p;
    }

    // =========================
    // It comes
    // =========================

    private static void comes(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerPlayer p = hunted(h, HALF);
        Mob hunter = FatedHunter.of(p);
        h.assertTrue(FatedHunter.isHunter(hunter) && FatedHunter.comesFor(hunter, p), "It is theirs");
        h.assertTrue(hunter.getTarget() == p, "It has their scent already");
        h.assertTrue(hunter.getCustomName() != null && FatedHunter.NAME.equals(hunter.getCustomName().getString()), "It is called " + FatedHunter.NAME);
        int sequence = FatedHunter.sequenceFor(p);
        h.assertTrue(EternalEdict.PATHWAY.equals(BeyonderMobs.pathway(hunter)) && BeyonderMobs.sequence(hunter) == sequence, "A Beyonder of the Pathway, Sequence " + sequence);
        h.assertTrue(TestKit.near(hunter.getMaxHealth(), FatedHunter.healthAt(sequence), .1) && hunter.getHealth() == hunter.getMaxHealth(), "Its health: " + hunter.getMaxHealth());
        h.assertTrue(SpindleFoes.isFoe(p, hunter) && !SpindleFoes.isBoss(hunter), "A real enemy, no boss");
        h.assertTrue(left(p) == -1, "The next one is still to be drawn");
        due(p);
        second(p, 1);
        h.assertTrue(FatedHunter.of(p) == hunter && left(p) == .1, "Never two at once");
        here(() -> h.assertTrue(FatedHunter.comes(UniquenessTestKit.wielder(p, U), now(p), p.getRandom()) == null, "Whoever asks"));
        h.succeed();
    }

    /** Minutes, within its numbers; half as fast dormant; and all over again once the debt was under half. */
    private static void waits(GameTestHelper h) {
        ServerPlayer p = debtor(h, Hold.HAND, UNSEALED, HALF), dormant = debtor(h, Hold.INVENTORY, UNSEALED, HALF);
        second(p, 0);
        h.assertTrue(left(p) >= SpindleTuning.HUNTER_LEAST_SECONDS && left(p) <= SpindleTuning.HUNTER_MOST_SECONDS, "Half the debt: the wait is drawn, got " + left(p));
        left(p, 100);
        second(p, 1);
        h.assertTrue(left(p) == 99, "It counts");
        FateDebt.set(p, HALF - 1);
        second(p, 2);
        h.assertTrue(left(p) == -1 && FatedHunter.of(p) == null, "Under half: nothing waits any more");
        left(dormant, 100);
        second(dormant, 1);
        h.assertTrue(TestKit.near(left(dormant), 100 - SpindleTuning.CARRIED_POWER), "Dormant: at half speed, got " + left(dormant));
        h.succeed();
    }

    private static void notNow(GameTestHelper h) {
        ServerPlayer poor = debtor(h, Hold.HAND, UNSEALED, HALF - 1), sealed = debtor(h, Hold.HAND, SEALED, FULL), creative = debtor(h, Hold.HAND, UNSEALED, FULL),
                none = debtor(h, Hold.NONE, UNSEALED, FULL);
        creative.setGameMode(GameType.CREATIVE);
        for (ServerPlayer p : new ServerPlayer[]{poor, sealed, creative, none}) {
            for (int i = 0; i < 5; i++) {
                due(p);
                second(p, i);
            }
            h.assertTrue(FatedHunter.of(p) == null, "Too little debt, sealed, creative or without the spindle: nobody comes");
        }
        h.assertTrue(!FatedHunter.mayCome(Difficulty.PEACEFUL) && FatedHunter.mayCome(Difficulty.EASY), "Not on Peaceful");
        ServerPlayer p = debtor(h, Hold.HAND, UNSEALED, HALF);
        due(p);
        FatedHunter.PRICE.modeSwitched(UniquenessTestKit.wielder(p, U), UNSEALED);
        h.assertTrue(left(p) == SpindleTuning.HUNTER_NOT_WITHIN_SECONDS, "Just unsealed: not right now, got " + left(p));
        h.succeed();
    }

    /** The first minute after a boss joined the fight is the boss's; then it comes, boss or no boss. */
    private static void boss(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerPlayer p = debtor(h, Hold.HAND, UNSEALED, HALF);
        TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 400, 400);
        SpindleFoes.fought(p);
        for (int s = 0; s < SpindleTuning.HUNTER_BOSS_SECONDS; s += 5) {
            due(p);
            second(p, s);
            h.assertTrue(FatedHunter.of(p) == null, "A boss since " + s + " s: not yet");
        }
        h.assertTrue(left(p) == 0, "Its wait is over all the same");
        for (int i = 0; i < 5 && FatedHunter.of(p) == null; i++) {
            due(p);
            second(p, SpindleTuning.HUNTER_BOSS_SECONDS + i);
        }
        h.assertTrue(FatedHunter.of(p) != null, "A minute later it comes");
        h.succeed();
    }

    // =========================
    // It goes
    // =========================

    private static void ends(GameTestHelper h) {
        if (peaceful(h)) return;
        for (FateSpindle.End why : FateSpindle.End.values()) {
            ServerPlayer p = hunted(h, HALF);
            Mob hunter = FatedHunter.of(p);
            due(p);
            FateSpindle.end(p, why);
            boolean stays = why == FateSpindle.End.PUT_AWAY;
            h.assertTrue(hunter.isRemoved() != stays && (FatedHunter.of(p) != null) == stays, why + ": it " + (stays ? "does not lose them at once" : "fades"));
            h.assertTrue(left(p) == SpindleTuning.HUNTER_NOT_WITHIN_SECONDS, why + ": and no other right after");
            FatedHunter.leaves(p);
        }
        h.succeed();
    }

    /** Put away it takes a while to lose them; taken up again in time, it has them still. */
    private static void loses(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerPlayer p = hunted(h, HALF);
        Mob hunter = FatedHunter.of(p);
        ItemStack spindle = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        second(p, 1);
        second(p, SpindleTuning.HUNTER_LOSES_SECONDS);
        h.assertTrue(FatedHunter.of(p) == hunter, "Nine seconds without the spindle: it still comes");
        p.getInventory().setItem(20, spindle);
        second(p, SpindleTuning.HUNTER_LOSES_SECONDS + 1);
        h.assertTrue(FatedHunter.of(p) == hunter, "Dormant: it comes");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        second(p, 20);
        second(p, 19 + SpindleTuning.HUNTER_LOSES_SECONDS);
        h.assertTrue(FatedHunter.of(p) == hunter, "The time starts over");
        second(p, 20 + SpindleTuning.HUNTER_LOSES_SECONDS);
        h.assertTrue(FatedHunter.of(p) == null && hunter.isRemoved(), "Ten seconds: it lost them");
        h.succeed();
    }

    /** After its three minutes, or when they hardly owe anything any more, or are spared. */
    private static void givesUp(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerPlayer late = hunted(h, HALF), paid = hunted(h, HALF), spared = hunted(h, HALF);
        second(late, SpindleTuning.HUNTER_STAYS_SECONDS - 1);
        h.assertTrue(FatedHunter.of(late) != null, "One second left");
        second(late, SpindleTuning.HUNTER_STAYS_SECONDS);
        h.assertTrue(FatedHunter.of(late) == null, "Its time is up");
        FateDebt.set(paid, FULL * SpindleTuning.HUNTER_LEAVES_UNDER);
        second(paid, 1);
        h.assertTrue(FatedHunter.of(paid) != null, "A quarter: it goes on");
        FateDebt.set(paid, FULL * SpindleTuning.HUNTER_LEAVES_UNDER - 1);
        second(paid, 2);
        h.assertTrue(FatedHunter.of(paid) == null, "Under a quarter: it leaves");
        spared.setGameMode(GameType.CREATIVE);
        second(spared, 1);
        h.assertTrue(FatedHunter.of(spared) == null, "Creative: it leaves");
        h.succeed();
    }

    // =========================
    // What its death is worth, and what it is
    // =========================

    /** Killed by its prey it pays the debt, and leaves nothing of a Beyonder behind. */
    private static void pays(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerLevel sl = h.getLevel();
        double debt = HALF + 10;
        ServerPlayer p = hunted(h, debt), other = debtor(h, Hold.HAND, UNSEALED, debt);
        Mob hunter = FatedHunter.of(p);
        h.assertTrue(FateDebt.worth(p, hunter) == SpindleTuning.HUNTER_PAYS && FateDebt.worth(other, hunter) == 0, "It pays for its prey and for nobody else");
        h.assertTrue(Fallen.leavesNoBody(hunter), "No body, no soul");
        hunter.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
        h.assertTrue(!hunter.isAlive() && TestKit.near(FateDebt.debt(p), debt - SpindleTuning.HUNTER_PAYS, .01), "It fell, and paid, got " + FateDebt.debt(p));
        h.assertTrue(sl.getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(2),
                item -> item.getItem().getItem() instanceof BeyonderCharacteristicItem).isEmpty(), "No characteristic to farm");
        second(p, 1);
        h.assertTrue(FatedHunter.of(p) == null && left(p) == -1, "It is over, and the next one is far off");
        h.succeed();
    }

    /** As strong as they are, but never one of the great. */
    private static void strength(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "spindle-weak");
        h.assertTrue(FatedHunter.sequenceFor(p) == 9, "Nobody of a Pathway, twenty health: 9, got " + FatedHunter.sequenceFor(p));
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(45);
        h.assertTrue(FatedHunter.sequenceFor(p) == 8, "More than forty: 8, got " + FatedHunter.sequenceFor(p));
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        h.assertTrue(FatedHunter.sequenceFor(p) == SpindleTuning.HUNTER_PLAIN_STRONGEST, "However much: no stronger than " + SpindleTuning.HUNTER_PLAIN_STRONGEST);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(10);
        h.assertTrue(FatedHunter.sequenceFor(p) == 9, "Torn to ten: 9 still");
        SoulCore.setPathway(p, "Justiciar");
        SoulCore.setSequence(p, 5);
        h.assertTrue(FatedHunter.sequenceFor(p) == 5, "A Beyonder: their own, got " + FatedHunter.sequenceFor(p));
        SoulCore.setSequence(p, 0);
        h.assertTrue(FatedHunter.sequenceFor(p) == SpindleTuning.HUNTER_STRONGEST, "Never past " + SpindleTuning.HUNTER_STRONGEST);
        h.assertTrue(FatedHunter.healthAt(SpindleTuning.HUNTER_STRONGEST) > FatedHunter.healthAt(9) && FatedHunter.healthAt(0) < 150, "Tougher with its Sequence, and never a boss");
        h.succeed();
    }

    /** One that nobody's hunt knows (a restart) does not stay. */
    private static void stray(GameTestHelper h) {
        if (peaceful(h)) return;
        ServerPlayer p = hunted(h, HALF);
        Mob hunter = FatedHunter.of(p);
        FatedHunter.forget(p);
        h.addCleanup(ok -> hunter.discard());
        h.runAfterDelay(30, () -> {
            h.assertTrue(hunter.isRemoved(), "It faded by itself");
            h.succeed();
        });
    }
}
