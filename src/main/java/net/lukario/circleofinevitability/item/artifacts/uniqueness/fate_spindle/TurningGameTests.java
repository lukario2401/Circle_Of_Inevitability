package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictJudgement;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.FateWeave;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle.Turning.Lady;
import net.lukario.circleofinevitability.status.FateThreads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for the Turning of The Fate Spindle (part 4): who leads and what makes the next one step forward, the
 * rounds, the Gatherer's river, the Weaver's stitches and the Judge's hand. Run with -PonlyTests=fate_spindle_turning_*.
 *
 * All tests share one world and the river reaches 24 blocks, so whatever can make it rise runs in small(...). Nothing here
 * knows a number of another part: SpindleBlade.judge may do what it likes, and the most stitches are read where they stand.
 */
public final class TurningGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_turning_sealed", () -> TurningGameTests::sealed);
        FUNCTIONS.register("fate_spindle_turning_first", () -> TurningGameTests::first);
        FUNCTIONS.register("fate_spindle_turning_rounds", () -> TurningGameTests::rounds);
        FUNCTIONS.register("fate_spindle_turning_work", () -> TurningGameTests::work);
        FUNCTIONS.register("fate_spindle_turning_time", () -> TurningGameTests::time);
        FUNCTIONS.register("fate_spindle_turning_calm", () -> TurningGameTests::calm);
        FUNCTIONS.register("fate_spindle_turning_ends", () -> TurningGameTests::ends);
        FUNCTIONS.register("fate_spindle_turning_dormant", () -> TurningGameTests::dormant);
        FUNCTIONS.register("fate_spindle_turning_two_bearers", () -> TurningGameTests::twoBearers);
        FUNCTIONS.register("fate_spindle_turning_river", () -> TurningGameTests::river);
        FUNCTIONS.register("fate_spindle_turning_river_drift", () -> TurningGameTests::riverDrift);
        FUNCTIONS.register("fate_spindle_turning_river_heals", () -> TurningGameTests::riverHeals);
        FUNCTIONS.register("fate_spindle_turning_river_full_hold", () -> TurningGameTests::riverFullHold);
        FUNCTIONS.register("fate_spindle_turning_river_herd", () -> TurningGameTests::riverHerd);
        FUNCTIONS.register("fate_spindle_turning_river_rises_again", () -> TurningGameTests::riverRisesAgain);
        FUNCTIONS.register("fate_spindle_turning_threads", () -> TurningGameTests::threads);
        FUNCTIONS.register("fate_spindle_turning_sewn", () -> TurningGameTests::sewn);
        FUNCTIONS.register("fate_spindle_turning_sewing_blows", () -> TurningGameTests::sewingBlows);
        FUNCTIONS.register("fate_spindle_turning_came_true", () -> TurningGameTests::cameTrue);
        FUNCTIONS.register("fate_spindle_turning_kills", () -> TurningGameTests::kills);
        FUNCTIONS.register("fate_spindle_turning_boss", () -> TurningGameTests::boss);
        FUNCTIONS.register("fate_spindle_turning_blade", () -> TurningGameTests::blade);
    }
    private TurningGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;
    private static final double SMALL = 3;

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "turning-test");
        h.addCleanup(ok -> Turning.ended(p));
        return p;
    }

    /** Held and unsealed. */
    private static ServerPlayer bearer(GameTestHelper h) {
        return bearer(h, Hold.HAND, FateSpindle.UNSEALED);
    }

    /** No Beyonder, whatever the dice said, and with its feet on the ground, or a weave would see it leave it. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, BlockPos at, float health) {
        T mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setOnGround(true);
        return mob;
    }

    private static Mob husk(GameTestHelper h) {
        return mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 100);
    }

    private static Mob cow(GameTestHelper h) {
        return mob(h, EntityTypes.COW, new BlockPos(0, 1, 1), 100);
    }

    private static Wolf pet(GameTestHelper h, ServerPlayer p) {
        Wolf wolf = mob(h, EntityTypes.WOLF, new BlockPos(2, 1, 1), 100);
        wolf.tame(p);
        TestKit.health(wolf, 100, 100);
        return wolf;
    }

    /** With a river that reaches no other test. The number is back before anyone else reads it. */
    private static void small(Runnable action) {
        double radius = SpindleTuning.RIVER_RADIUS;
        SpindleTuning.RIVER_RADIUS = SMALL;
        try {
            action.run();
        } finally {
            SpindleTuning.RIVER_RADIUS = radius;
        }
    }

    /** With a needle that never misses. */
    private static void always(Runnable action) {
        float chance = SpindleTuning.SEW_CHANCE, most = SpindleTuning.SEW_CHANCE_MOST;
        SpindleTuning.SEW_CHANCE = 100;
        SpindleTuning.SEW_CHANCE_MOST = 1;
        try {
            action.run();
        } finally {
            SpindleTuning.SEW_CHANCE = chance;
            SpindleTuning.SEW_CHANCE_MOST = most;
        }
    }

    /** One of the spindle's own seconds. */
    private static void second(ServerPlayer p) {
        small(() -> UniquenessTestKit.seconds(p, U, 1));
    }

    private static void leads(ServerPlayer p, Lady lady, int round) {
        small(() -> Turning.set(p, lady, round));
    }

    private static void works(ServerPlayer p, Lady lady, float amount) {
        small(() -> Turning.worked(p, lady, amount));
    }

    private static boolean hasDone(ServerPlayer p, Lady lady, int done) {
        return Turning.leads(p) == lady && TestKit.near(Turning.done(p), (float) done / lady.work());
    }

    private static void strikes(LivingEntity victim, DamageSource source) {
        victim.invulnerableTime = 0;
        victim.hurtServer((ServerLevel) victim.level(), source, 1f);
    }

    private static DamageSource blow(ServerPlayer p) {
        return p.damageSources().playerAttack(p);
    }

    /** A weave of this weaver's that does nothing, and at once it comes true. */
    private static void comesTrue(GameTestHelper h, ServerPlayer weaver, LivingEntity on) {
        var when = new FateWeave.When("turning_test", "{it} is told", "I am told", "", "", 1, null);
        var then = new FateWeave.Then("turning_test", "nothing happens", "nothing happens", "", "", 1, false, 0, happening -> true);
        FateWeave.on(on).by(weaver).when(when).then(then).lay();
        h.assertTrue(FateWeave.tell(on, "turning_test", null), "It came true");
    }

    /** What the listeners said of this player, until the test ends: "WEAVER>JUDGE 2", "gone". A "?" when leads(...) said another. */
    private static List<String> heard(GameTestHelper h, ServerPlayer p) {
        List<String> heard = new ArrayList<>();
        Turning.TurnListener turns = (player, before, now, round) -> {
            if (player == p) heard.add(before + ">" + now + " " + round + (Turning.leads(player) == now && Turning.round(player) == round ? "" : "?"));
        };
        Consumer<ServerPlayer> gone = player -> { if (player == p) heard.add("gone"); };
        Turning.onTurn(turns);
        Turning.onGone(gone);
        h.addCleanup(ok -> {
            Turning.offTurn(turns);
            Turning.offGone(gone);
        });
        return heard;
    }

    // =========================
    // Who leads
    // =========================

    /** Sealed nobody leads, nothing counts, and there is no gift. So it is without the spindle, and for a spectator. */
    private static void sealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED);
        List<String> heard = heard(h, p);
        Mob husk = husk(h);
        second(p);
        for (Lady lady : Lady.values()) works(p, lady, 100);
        leads(p, Lady.JUDGE, 3);
        FateThreads.gather(p, husk, 2);
        h.assertTrue(Turning.leads(p) == null && Turning.round(p) == 0 && Turning.gift(p) == 0 && Turning.done(p) == 0, "Nobody leads");
        h.assertTrue(!GathererRiver.runs(p) && !JudgesHand.isBlow(p, husk, blow(p)) && heard.isEmpty(), "Nothing of theirs, and nothing told: " + heard);
        ServerPlayer none = UniquenessTestKit.bearer(h, U, Hold.NONE, "turning-none");
        h.assertTrue(Turning.leads(none) == null && Turning.leads(null) == null && Turning.gift(none) == 0, "Nor without the spindle");
        ServerPlayer watcher = bearer(h);
        second(watcher);
        watcher.setGameMode(GameType.SPECTATOR);
        second(watcher);
        h.assertTrue(Turning.leads(watcher) == null && !GathererRiver.runs(watcher), "Nor for a spectator, whose river runs dry");
        h.succeed();
    }

    /** Unsealed the Gatherer steps forward, and is told once, after nobody. */
    private static void first(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        h.assertTrue(Turning.leads(p) == Lady.GATHERER && Turning.leads(p, Lady.GATHERER) && !Turning.leads(p, Lady.WEAVER) && heard.isEmpty(),
                "She leads from the moment the eye is open");
        for (int i = 0; i < 3; i++) second(p);
        h.assertTrue(heard.equals(List.of("null>GATHERER 0")), "Told once, before: null. " + heard);
        h.assertTrue(hasDone(p, Lady.GATHERER, 0) && Turning.round(p) == 0 && TestKit.near(Turning.gift(p), FateSpindle.power(p)), "Nothing done, no round, her plain gift");

        ServerPlayer quick = bearer(h);
        List<String> earlier = heard(h, quick);
        works(quick, Lady.GATHERER, 1);
        h.assertTrue(earlier.equals(List.of("null>GATHERER 0")) && hasDone(quick, Lady.GATHERER, 1), "Work before the first second counts too: " + earlier);
        h.succeed();
    }

    /** Gatherer, Weaver, Judge, and again; each circle a round, each round 15% more, five at most. */
    private static void rounds(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p), expected = new ArrayList<>(List.of("null>GATHERER 0"));
        int most = SpindleTuning.ROUNDS_MOST;
        for (int circle = 0; circle < most + 2; circle++) {
            int round = Math.min(circle, most);
            for (Lady lady : Lady.values()) {
                h.assertTrue(Turning.leads(p) == lady && Turning.round(p) == round, lady + " leads in round " + round);
                h.assertTrue(TestKit.near(Turning.gift(p), FateSpindle.power(p) * (1 + SpindleTuning.ROUND_STRONGER * round)), "Her gift: " + Turning.gift(p));
                for (int i = 1; i < lady.work(); i++) works(p, lady, 1);
                h.assertTrue(hasDone(p, lady, lady.work() - 1), "One piece short she still leads: " + Turning.done(p));
                works(p, lady, 1);
                expected.add(lady + ">" + lady.next() + " " + (lady == Lady.JUDGE ? Math.min(circle + 1, most) : round));
            }
        }
        h.assertTrue(Lady.JUDGE.next() == Lady.GATHERER && heard.equals(expected), "Each told once and in order: " + heard);
        h.assertTrue(TestKit.near(Turning.gift(p), FateSpindle.power(p) * (1 + SpindleTuning.ROUND_STRONGER * most)), "And never stronger than after " + most);
        h.succeed();
    }

    /** Only her own work counts, and what is left over when she is done is lost. */
    private static void work(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        second(p);
        works(p, Lady.WEAVER, 100);
        works(p, Lady.JUDGE, 100);
        works(p, Lady.GATHERER, 0);
        works(p, Lady.GATHERER, -5);
        h.assertTrue(hasDone(p, Lady.GATHERER, 0), "The others' work is not hers, and nothing is nothing");
        works(p, Lady.GATHERER, 2);
        h.assertTrue(hasDone(p, Lady.GATHERER, 2), "Two pieces");
        works(p, Lady.GATHERER, 100);
        h.assertTrue(hasDone(p, Lady.WEAVER, 0) && heard.equals(List.of("null>GATHERER 0", "GATHERER>WEAVER 0")), "One step for however much, nothing carried: " + heard);
        works(p, Lady.GATHERER, 100);
        h.assertTrue(hasDone(p, Lady.WEAVER, 0), "And she who stepped back has no more work");
        h.succeed();
    }

    /** Time alone turns nothing, for none of the three. */
    private static void time(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        second(p);
        for (Lady lady : Lady.values()) {
            leads(p, lady, 0);
            works(p, lady, 1);
            Turning.rest(p, 100000);
            small(() -> { for (int i = 0; i < 200; i++) Turning.second(p); });
            h.assertTrue(hasDone(p, lady, 1), lady + " leads on, with what she has done");
        }
        h.assertTrue(heard.equals(List.of("null>GATHERER 0", "GATHERER>WEAVER 0", "WEAVER>JUDGE 0")), "Only what the test itself did: " + heard);
        h.succeed();
    }

    /** The rounds are over once nobody struck and nothing was done for long enough. Who leads, and her work, stay. */
    private static void calm(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        int kept = SpindleTuning.ROUNDS_KEPT_SECONDS * 20;
        second(p);
        leads(p, Lady.WEAVER, 3);
        works(p, Lady.WEAVER, 2);
        SpindleFoes.forget(p);
        Turning.rest(p, kept - 1);
        second(p);
        h.assertTrue(Turning.round(p) == 3, "A tick before that they hold");
        SpindleFoes.fought(p);
        Turning.rest(p, kept);
        second(p);
        h.assertTrue(Turning.round(p) == 3, "A blow keeps them without any work");
        SpindleFoes.forget(p);
        second(p);
        h.assertTrue(Turning.round(p) == 0 && TestKit.near(Turning.gift(p), FateSpindle.power(p)), "Then the fight is over");
        h.assertTrue(hasDone(p, Lady.WEAVER, 2) && heard.equals(List.of("null>GATHERER 0", "GATHERER>WEAVER 3")), "She leads on as she was: " + heard);
        h.succeed();
    }

    /** Sealed, put away, dead: all of it is gone and told once. Opened again it begins with the Gatherer. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        ItemStack spindle = p.getMainHandItem();
        second(p);
        leads(p, Lady.GATHERER, 2);
        works(p, Lady.GATHERER, 4);
        U.setMode(spindle, FateSpindle.SEALED);
        h.assertTrue(Turning.leads(p) == null && Turning.round(p) == 0, "Sealed: at once nobody leads");
        second(p);
        second(p);
        h.assertTrue(heard.equals(List.of("null>GATHERER 0", "gone")) && !GathererRiver.runs(p), "Told once, and her river is dry: " + heard);

        U.setMode(spindle, FateSpindle.UNSEALED);
        second(p);
        h.assertTrue(hasDone(p, Lady.GATHERER, 0) && Turning.round(p) == 0 && GathererRiver.runs(p), "Open again: from the start");
        works(p, Lady.GATHERER, 100);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(Turning.leads(p) == null, "Put away: at once nobody leads");
        second(p);
        second(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
        second(p);
        h.assertTrue(hasDone(p, Lady.GATHERER, 0) && GathererRiver.runs(p), "Taken up again: from the start");
        FateSpindle.end(p, FateSpindle.End.DEATH);
        FateSpindle.end(p, FateSpindle.End.LOGOUT);
        h.assertTrue(!GathererRiver.runs(p), "Dead, and the river with them");
        h.assertTrue(heard.equals(List.of("null>GATHERER 0", "gone", "null>GATHERER 0", "GATHERER>WEAVER 0", "gone", "null>GATHERER 0", "gone")), "Each told once: " + heard);
        h.succeed();
    }

    /** Asleep in the bag it turns all the same, at half strength. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, FateSpindle.UNSEALED);
        Mob husk = husk(h);
        second(p);
        h.assertTrue(!FateSpindle.awake(p) && Turning.leads(p) == Lady.GATHERER && GathererRiver.runs(p), "She leads, and the river runs");
        h.assertTrue(TestKit.near(Turning.gift(p), SpindleTuning.CARRIED_POWER), "At the strength of a carried spindle: " + Turning.gift(p));
        int asleep = GathererRiver.gathersEvery(p);
        h.assertTrue(asleep > SpindleTuning.RIVER_GATHER_TICKS, "Threads come later: " + asleep);
        works(p, Lady.GATHERER, 100);
        double chance = WeaverStitches.chance(p, husk);
        h.assertTrue(TestKit.near(chance, SpindleTuning.SEW_CHANCE * SpindleTuning.CARRIED_POWER), "Blows sew less often: " + chance);

        ItemStack spindle = UniquenessTestKit.carried(p, U);
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, spindle);
        h.assertTrue(hasDone(p, Lady.WEAVER, 0) && TestKit.near(Turning.gift(p), SpindleTuning.AWAKE_POWER), "Taken into the hand: the same woman, in full");
        leads(p, Lady.GATHERER, 0);
        h.assertTrue(GathererRiver.gathersEvery(p) == SpindleTuning.RIVER_GATHER_TICKS, "Every 2 seconds: " + GathererRiver.gathersEvery(p));
        leads(p, Lady.GATHERER, SpindleTuning.ROUNDS_MOST);
        int fastest = GathererRiver.gathersEvery(p);
        h.assertTrue(fastest < SpindleTuning.RIVER_GATHER_TICKS && fastest >= SpindleTuning.RIVER_GATHER_LEAST && fastest % 5 == 0, "Sooner with the rounds: " + fastest);
        h.succeed();
    }

    /** Two bearers side by side: each has their own. */
    private static void twoBearers(GameTestHelper h) {
        ServerPlayer p = bearer(h), q = TestKit.player(h).name("turning-other").at(.5, 1, 1.5).spawn();
        h.addCleanup(ok -> Turning.ended(q));
        UniquenessTestKit.give(q, U, Hold.HAND, FateSpindle.UNSEALED);
        List<String> ofP = heard(h, p), ofQ = heard(h, q);
        Mob husk = husk(h);
        second(p);
        second(q);
        FateThreads.gather(p, husk, 1);
        h.assertTrue(hasDone(p, Lady.GATHERER, 1) && hasDone(q, Lady.GATHERER, 0), "A thread is the work of whoever holds it");
        works(p, Lady.GATHERER, 100);
        h.assertTrue(Turning.leads(p) == Lady.WEAVER && !GathererRiver.runs(p) && Turning.leads(q) == Lady.GATHERER && GathererRiver.runs(q), "One turns, the other does not");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        second(p);
        h.assertTrue(ofP.equals(List.of("null>GATHERER 0", "GATHERER>WEAVER 0", "gone")) && ofQ.equals(List.of("null>GATHERER 0")) && GathererRiver.runs(q),
                "And one ends without the other: " + ofP + ", " + ofQ);
        h.succeed();
    }

    // =========================
    // The Gatherer
    // =========================

    /** Her river runs while she leads and takes a thread from each foe in it every 2 seconds. An animal it leaves alone. */
    private static void river(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), cow = cow(h);
        second(p);
        h.assertTrue(GathererRiver.runs(p) && FateThreads.count(p, husk) == 0, "It runs, and takes nothing at once");
        h.runAfterDelay(SpindleTuning.RIVER_GATHER_TICKS + 5, () -> {
            h.assertTrue(FateThreads.count(p, husk) == 1 && hasDone(p, Lady.GATHERER, 1), "One thread, one piece of her work: " + FateThreads.count(p, husk));
            h.assertTrue(FateThreads.count(p, cow) == 0, "None from a cow");
            works(p, Lady.GATHERER, 100);
            h.assertTrue(Turning.leads(p) == Lady.WEAVER && !GathererRiver.runs(p), "She steps back, and it runs dry");
            h.succeed();
        });
    }

    /** Foes drift where the bearer looks: a boss less, the strong less, an animal not at all. */
    private static void riverDrift(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        p.setYRot(90);                                          // toward -x
        Mob husk = husk(h), boss = mob(h, EntityTypes.HUSK, new BlockPos(2, 1, 1), 1000), cow = cow(h);
        Mob strong = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 40);
        BeyonderMobs.make(strong, "Justiciar", 5);
        second(p);
        double plain = -husk.getDeltaMovement().x, bosses = -boss.getDeltaMovement().x, strongs = -strong.getDeltaMovement().x;
        h.assertTrue(TestKit.near(plain, SpindleTuning.RIVER_DRIFT, .005), "A foe: " + plain);
        h.assertTrue(TestKit.near(bosses, SpindleTuning.RIVER_DRIFT_BOSS, .005), "A boss: " + bosses);
        h.assertTrue(SequenceGap.stronger(strong, p) && strongs > 0 && strongs < plain * .9, "One of a stronger Sequence: " + strongs);
        h.assertTrue(cow.getDeltaMovement().horizontalDistance() < .001, "A cow stands where it stood");
        h.assertTrue(WeaverStitches.chance(p, strong) < WeaverStitches.chance(p, husk) * .9, "And the strong are harder to sew");
        h.succeed();
    }

    /** It heals the bearer and whoever is on their side, nobody else. */
    private static void riverHeals(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), cow = cow(h), pet = pet(h, p);
        p.setHealth(10);
        for (Mob one : List.of(husk, cow, pet)) one.setHealth(50);
        second(p);
        float healed = SpindleTuning.RIVER_HEALS * Turning.gift(p);
        h.assertTrue(TestKit.near(p.getHealth(), 10 + healed, .01), "The bearer: " + p.getHealth());
        h.assertTrue(TestKit.near(pet.getHealth(), 50 + healed, .01), "Their dog: " + pet.getHealth());
        h.assertTrue(husk.getHealth() == 50 && cow.getHealth() == 50, "No foe, and no cow");
        h.assertTrue(pet.getDeltaMovement().horizontalDistance() < .001, "And no friend is carried off");
        h.succeed();
    }

    /** From a foe held in full it can take no more; it runs over, or a lone foe would keep her leading forever. */
    private static void riverFullHold(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        second(p);
        small(() -> FateThreads.gather(p, husk, 100));
        leads(p, Lady.GATHERER, 0);
        int full = FateThreads.count(p, husk);
        h.assertTrue(full == FateThreads.cap(p) && GathererRiver.runs(p) && hasDone(p, Lady.GATHERER, 0), "Held in full, nothing counted yet");
        h.runAfterDelay(SpindleTuning.RIVER_GATHER_TICKS + 5, () -> {
            h.assertTrue(FateThreads.count(p, husk) == full && hasDone(p, Lady.GATHERER, 1), "Not one thread more, but her work goes on: " + Turning.done(p));
            h.succeed();
        });
    }

    /** More foes than she has work: she steps back in the middle of the beat, and it takes nothing after that. */
    private static void riverHerd(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        List<String> heard = heard(h, p);
        List<Mob> herd = new ArrayList<>();
        for (int i = 0; i < SpindleTuning.GATHERER_WORK + 3; i++) herd.add(mob(h, EntityTypes.HUSK, new BlockPos(i % 3, 1, i / 3 % 3), 40));
        second(p);
        h.runAfterDelay(SpindleTuning.RIVER_GATHER_TICKS + 5, () -> {
            int taken = herd.stream().mapToInt(one -> FateThreads.count(p, one)).sum();
            h.assertTrue(taken == SpindleTuning.GATHERER_WORK, "As many as her work asks for: " + taken);
            h.assertTrue(hasDone(p, Lady.WEAVER, 0) && !GathererRiver.runs(p) && heard.equals(List.of("null>GATHERER 0", "GATHERER>WEAVER 0")), "One step: " + heard);
            h.succeed();
        });
    }

    /** What ends the fields of others ends it only for a moment. While a Goddess's own river runs it lies still. */
    private static void riverRisesAgain(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        second(p);
        Zone.close(p, GathererRiver.RIVER);
        h.assertTrue(!GathererRiver.runs(p) && Turning.leads(p) == Lady.GATHERER, "Ended by somebody");
        second(p);
        h.assertTrue(GathererRiver.runs(p), "It rises again");
        String great = "blade_of_fate_river";                   // EternalEdictJudgement.RIVER
        Zone.at(p.position(), 1).lasts(200).open(p, h.getLevel(), great);
        h.assertTrue(EternalEdictJudgement.greatRiverRuns(p), "The great river runs");
        second(p);
        h.assertTrue(!GathererRiver.runs(p), "Hers lies still");
        works(p, Lady.GATHERER, 100);
        leads(p, Lady.GATHERER, 0);
        h.assertTrue(!GathererRiver.runs(p), "Also when she steps forward meanwhile");
        Zone.close(p, great);
        second(p);
        h.assertTrue(GathererRiver.runs(p), "And after it hers runs again");
        h.succeed();
    }

    /** A thread of a foe is her work, whatever gathered it. One of a cow or a friend is not, and using them up takes nothing back. */
    private static void threads(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), cow = cow(h), pet = pet(h, p);
        second(p);
        FateThreads.gather(p, husk, 2);
        h.assertTrue(hasDone(p, Lady.GATHERER, 2), "Two at once are two: " + Turning.done(p));
        FateThreads.gather(p, cow, 2);
        FateThreads.gather(p, pet, 2);
        h.assertTrue(FateThreads.count(p, cow) == 2 && hasDone(p, Lady.GATHERER, 2), "Cattle and pets are no work");
        FateThreads.spend(p, husk, 1);
        h.assertTrue(hasDone(p, Lady.GATHERER, 2), "Used up they stay done");
        SpindleThreads.gather(p, husk, 1);
        h.assertTrue(hasDone(p, Lady.GATHERER, 3), "And another is another");
        h.succeed();
    }

    // =========================
    // The Weaver
    // =========================

    /** A stitch is a weave. A foe carries so many; one more takes the oldest out. When the women leave all of them come out. */
    private static void sewn(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), pet = pet(h, p);
        leads(p, Lady.WEAVER, 0);
        int most = SpindleTuning.SEWN_MOST;
        for (int i = 1; i <= most; i++) h.assertTrue(WeaverStitches.sew(p, husk) && FateWeave.count(husk) == i, "Stitch " + i);
        List<FateWeave.Weave> before = WeaverStitches.in(p, husk);
        h.assertTrue(before.size() == most && FateWeave.of(husk).equals(before), "All of them hers, oldest first");
        h.assertTrue(WeaverStitches.sew(p, husk), "One more goes in");
        List<FateWeave.Weave> now = WeaverStitches.in(p, husk);
        h.assertTrue(now.size() == most && before.getFirst().isOver() && now.subList(0, most - 1).equals(before.subList(1, most)), "In the place of the oldest");
        h.assertTrue(!WeaverStitches.sew(p, pet) && FateWeave.count(pet) == 0, "Never into a friend");
        works(p, Lady.WEAVER, 100);
        h.assertTrue(WeaverStitches.in(p, husk).size() == most, "She steps back: what she sewed waits on");
        Turning.ended(p);
        h.assertTrue(WeaverStitches.in(p, husk).isEmpty() && now.stream().allMatch(FateWeave.Weave::isOver) && FateWeave.count(husk) == 0, "They leave: it comes out");
        h.succeed();
    }

    /** Stitches in this foe, those that came true already too. */
    private static int stitches(ServerPlayer p, LivingEntity foe) {
        return WeaverStitches.in(p, foe).size() + Math.round(Turning.done(p) * SpindleTuning.WEAVER_WORK);
    }

    /** Blows sew while she leads; abilities and echoes do not. One use tries one foe once, also when two uses land mixed. */
    private static void sewingBlows(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h);
        second(p);
        DamageSource one = blow(p);
        always(() -> {
            strikes(husk, blow(p));                             // the Gatherer leads
            leads(p, Lady.WEAVER, 0);
            Spells.strike(p, husk, 1);
            PassedOn.run(() -> strikes(husk, blow(p)));
        });
        h.runAfterDelay(3, () -> {
            h.assertTrue(stitches(p, husk) == 0, "Another lady's blow, an ability, an echo: no stitch");
            always(() -> { for (int i = 0; i < 3; i++) strikes(husk, one); });
            h.assertTrue(stitches(p, husk) == 0, "It goes in after the blow, never while it lands");
            h.runAfterDelay(3, () -> {
                h.assertTrue(stitches(p, husk) == 1, "Three hits of one use, one stitch: " + stitches(p, husk));
                always(() -> {
                    strikes(husk, blow(p));
                    strikes(husk, one);
                });
                h.runAfterDelay(3, () -> {
                    h.assertTrue(stitches(p, husk) == 2, "The next use sews again, the first one had its turn: " + stitches(p, husk));
                    h.succeed();
                });
            });
        });
    }

    /** Whatever weave of the bearer's comes true on a foe is her work. On themself, a friend or a cow it is not, nor is another's. */
    private static void cameTrue(GameTestHelper h) {
        ServerPlayer p = bearer(h), other = TestKit.player(h).name("turning-other").at(.5, 1, 1.5).spawn();
        Mob husk = husk(h), cow = cow(h), pet = pet(h, p);
        comesTrue(h, p, husk);
        h.assertTrue(hasDone(p, Lady.GATHERER, 0), "Not while the Gatherer leads");
        leads(p, Lady.WEAVER, 0);
        comesTrue(h, p, husk);
        h.assertTrue(hasDone(p, Lady.WEAVER, 1), "On a foe: " + Turning.done(p));
        for (LivingEntity on : List.of(p, pet, cow)) comesTrue(h, p, on);
        comesTrue(h, other, husk);
        h.assertTrue(hasDone(p, Lady.WEAVER, 1), "On themself, their dog, a cow, and one of somebody else's: " + Turning.done(p));
        for (int i = 1; i < SpindleTuning.WEAVER_WORK; i++) comesTrue(h, p, husk);
        h.assertTrue(hasDone(p, Lady.JUDGE, 0), "The last of them, and the Judge steps forward");
        h.succeed();
    }

    // =========================
    // The Judge
    // =========================

    /** A foe killed by the bearer, or dead of what they had done to it, is one judged, and only once. */
    private static void kills(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        ServerLevel sl = h.getLevel();
        leads(p, Lady.JUDGE, 0);
        Mob first = husk(h), second = husk(h), third = husk(h);
        Spells.execute(p, first);
        h.assertTrue(!first.isAlive() && hasDone(p, Lady.JUDGE, 1), "One: " + Turning.done(p));
        first.die(blow(p));
        h.assertTrue(hasDone(p, Lady.JUDGE, 1), "Nobody is judged twice");
        Spells.execute(p, cow(h));
        third.hurtServer(sl, sl.damageSources().generic(), 10000);
        h.assertTrue(!third.isAlive() && hasDone(p, Lady.JUDGE, 1), "A cow is not judged, nor what died of something else");
        Spells.strike(p, second, 1);
        second.invulnerableTime = 0;
        second.hurtServer(sl, sl.damageSources().generic(), 10000);
        h.assertTrue(!second.isAlive() && hasDone(p, Lady.JUDGE, 2), "But whoever they had struck before it is: " + Turning.done(p));
        small(() -> Spells.execute(p, husk(h)));
        h.assertTrue(hasDone(p, Lady.GATHERER, 0) && Turning.round(p) == 1 && GathererRiver.runs(p), "The third: a round is full, and the Gatherer leads again");
        h.succeed();
    }

    /** Each 15% of a boss is one judged. Healing takes nothing back, and she counts from when she stepped forward. */
    private static void boss(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob boss = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 1000), plain = mob(h, EntityTypes.HUSK, new BlockPos(2, 1, 1), 140);
        float step = boss.getMaxHealth() * SpindleTuning.JUDGE_BOSS_SHARE;
        h.assertTrue(SpindleFoes.isBoss(boss) && !SpindleFoes.isBoss(plain), "One of them is a boss");
        JudgesHand.lost(p, boss, step);
        leads(p, Lady.JUDGE, 0);
        JudgesHand.lost(p, boss, step * .6f);
        h.assertTrue(hasDone(p, Lady.JUDGE, 0), "Not yet, and nothing from before she led");
        boss.setHealth(boss.getMaxHealth());
        JudgesHand.lost(p, boss, step * .6f);
        h.assertTrue(hasDone(p, Lady.JUDGE, 1), "Healed in between, it still lost that much: " + Turning.done(p));
        Spells.strike(p, plain, 60);
        h.assertTrue(plain.getHealth() < 100 && hasDone(p, Lady.JUDGE, 1), "Who is no boss has to die");
        Spells.strike(p, boss, step * 1.2f);
        h.assertTrue(hasDone(p, Lady.JUDGE, 2), "What is left over counts on, and a real blow is seen: " + Turning.done(p));
        leads(p, Lady.GATHERER, 0);
        leads(p, Lady.JUDGE, 0);
        JudgesHand.lost(p, boss, step * .97f);
        h.assertTrue(hasDone(p, Lady.JUDGE, 0), "She steps forward anew: a new count");
        small(() -> JudgesHand.lost(p, boss, step * 20));
        h.assertTrue(hasDone(p, Lady.GATHERER, 0), "All of it at once is still one step");
        h.succeed();
    }

    /** Only what is struck by hand or weapon, at a foe, while she leads, is a blow of the blade. */
    private static void blade(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        Mob husk = husk(h), cow = cow(h), pet = pet(h, p);
        leads(p, Lady.WEAVER, 0);
        h.assertTrue(!JudgesHand.isBlow(p, husk, blow(p)), "Not while another leads");
        leads(p, Lady.JUDGE, 0);
        h.assertTrue(JudgesHand.isBlow(p, husk, blow(p)), "A blow");
        Arrow arrow = new Arrow(EntityTypes.ARROW, h.getLevel());
        arrow.setOwner(p);
        h.assertTrue(!JudgesHand.isBlow(p, husk, p.damageSources().arrow(arrow, p)), "A shot is none");
        h.assertTrue(!JudgesHand.isBlow(p, husk, p.damageSources().indirectMagic(p, p)) && !JudgesHand.isBlow(p, husk, p.damageSources().thorns(p)), "Nor magic, nor thorns");
        h.assertTrue(!JudgesHand.isBlow(p, cow, blow(p)) && !JudgesHand.isBlow(p, pet, blow(p)), "Nor what lands on a cow or a friend");
        PassedOn.run(() -> h.assertTrue(!JudgesHand.isBlow(p, husk, blow(p)), "Nor an echo"));
        h.succeed();
    }
}
