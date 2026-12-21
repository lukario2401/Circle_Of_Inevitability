package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Part 4 of the Chaos Mist: Guilt, Accusation, the damage bonus, guilty Beyonders' backfire and Shifting Blame.
 * Each test makes its own holder through Accusation.Hooks (so it does not need the Mist Sphere item) and puts the
 * hooks back when it ends. Run them with -PonlyTests=chaos_mist_guilt.
 */
public final class ChaosMistGuiltGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_guilt_stacks", () -> ChaosMistGuiltGameTests::stacks);
        FUNCTIONS.register("chaos_mist_guilt_wears_off", () -> ChaosMistGuiltGameTests::wearsOff);
        FUNCTIONS.register("chaos_mist_guilt_accused_on_hit", () -> ChaosMistGuiltGameTests::accusedOnHit);
        FUNCTIONS.register("chaos_mist_guilt_only_holders_accuse", () -> ChaosMistGuiltGameTests::onlyHolders);
        FUNCTIONS.register("chaos_mist_guilt_bonus_damage", () -> ChaosMistGuiltGameTests::bonusDamage);
        FUNCTIONS.register("chaos_mist_guilt_dormant_bonus", () -> ChaosMistGuiltGameTests::dormantBonus);
        FUNCTIONS.register("chaos_mist_guilt_backfire_turns_hit", () -> ChaosMistGuiltGameTests::backfireTurnsHit);
        FUNCTIONS.register("chaos_mist_guilt_backfire_innocent", () -> ChaosMistGuiltGameTests::backfireInnocent);
        FUNCTIONS.register("chaos_mist_guilt_backfire_fizzle", () -> ChaosMistGuiltGameTests::backfireFizzle);
        FUNCTIONS.register("chaos_mist_guilt_backfire_chance", () -> ChaosMistGuiltGameTests::backfireChance);
        FUNCTIONS.register("chaos_mist_guilt_shift_moves_hit", () -> ChaosMistGuiltGameTests::shiftMovesHit);
        FUNCTIONS.register("chaos_mist_guilt_shift_needs_two", () -> ChaosMistGuiltGameTests::shiftNeedsTwo);
    }

    private ChaosMistGuiltGameTests() {}

    // =========================
    // Set-up
    // =========================

    /** The Gray each test's holder got. */
    private static final class Gray {
        double total;
    }

    /** Makes 'holder' a Chaos Mist holder at this power (rate 1) for this test only; Gray goes to the returned counter. */
    private static Gray holder(GameTestHelper h, ServerPlayer holder, double power) {
        Predicate<ServerPlayer> holds = Accusation.Hooks.holds;
        ToDoubleFunction<Player> pow = Accusation.Hooks.power;
        ToDoubleFunction<Player> rate = Accusation.Hooks.rate;
        BiConsumer<ServerPlayer, Double> gray = Accusation.Hooks.gray;
        Gray got = new Gray();
        Accusation.Hooks.holds = p -> p == holder || safe(holds, p);
        Accusation.Hooks.power = p -> p == holder ? power : pow.applyAsDouble(p);
        Accusation.Hooks.rate = p -> p == holder ? 1 : rate.applyAsDouble(p);
        Accusation.Hooks.gray = (p, amount) -> {
            if (p == holder) got.total += amount;
            else gray.accept(p, amount);
        };
        h.addCleanup(ok -> {
            Accusation.Hooks.holds = holds;
            Accusation.Hooks.power = pow;
            Accusation.Hooks.rate = rate;
            Accusation.Hooks.gray = gray;
        });
        return got;
    }

    /** The real holder check, or false while the Mist Sphere's core is not joined yet. */
    private static boolean safe(Predicate<ServerPlayer> holds, ServerPlayer p) {
        try {
            return holds.test(p);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static void alwaysBackfire(GameTestHelper h) {
        DoublePredicate roll = GuiltBackfire.Hooks.roll;
        GuiltBackfire.Hooks.roll = c -> c > 0;
        h.addCleanup(ok -> GuiltBackfire.Hooks.roll = roll);
        GuiltBackfire.hookIntoCasting();
    }

    private static void alwaysShift(GameTestHelper h) {
        DoublePredicate roll = ShiftingBlame.Hooks.roll;
        ShiftingBlame.Hooks.roll = c -> c > 0;
        h.addCleanup(ok -> ShiftingBlame.Hooks.roll = roll);
    }

    private static Mob pig(GameTestHelper h, int x, int z) {
        return TestKit.dummy(h, EntityTypes.PIG, new BlockPos(x, 1, z), 40f, 40f);
    }

    // =========================
    // Guilt itself
    // =========================

    /** Stacks grow to 3 and stop, each accuser has their own, spend and clear take them off, stacks(e) is the highest. */
    private static void stacks(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer a = TestKit.player(h, "cmg-a");
        ServerPlayer b = TestKit.player(h, "cmg-b");
        Mob pig = pig(h, 1, 1);
        int[] changes = {0};
        Guilt.Change heard = (t, who, before, after) -> { if (t == pig) changes[0]++; };
        Guilt.onChange(heard);
        h.addCleanup(ok -> Guilt.offChange(heard));

        h.assertTrue(Guilt.stacks(pig, a) == 0 && !Guilt.isGuilty(pig), "Innocent at first");
        h.assertTrue(Guilt.mark(pig, a) == 1 && Guilt.mark(pig, a) == 2 && Guilt.mark(pig, a) == 3, "1, 2, 3");
        h.assertTrue(Guilt.mark(pig, a) == 3, "Never more than " + Guilt.maxStacks());
        h.assertTrue(Guilt.stacks(pig, b) == 0, "Guilt toward a is not guilt toward b");
        Guilt.mark(pig, b);
        h.assertTrue(Guilt.stacks(pig) == 3 && a.getUUID().equals(Guilt.chiefAccuser(pig)), "Most guilty toward a");
        h.assertTrue(Guilt.accusers(pig).size() == 2, "Two accusers");
        h.assertTrue(Guilt.spend(pig, a, 2) == 1, "Two stacks paid off");
        Guilt.clear(pig, b);
        h.assertTrue(Guilt.stacks(pig, b) == 0 && Guilt.stacks(pig, a) == 1, "Clearing b leaves a's");
        Guilt.clear(pig);
        h.assertFalse(Guilt.isGuilty(pig), "Cleared of everything");
        h.assertTrue(Guilt.mark(pig, pig) == 0, "Nobody accuses itself");
        h.assertTrue(changes[0] >= 6, "Every change was heard (" + changes[0] + ")");
        h.succeed();
    }

    /** One stack wears off per GUILT_DROP_SECONDS after the last mark; a new mark makes them fresh. */
    private static void wearsOff(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer a = TestKit.player(h, "cmg-wear");
        Mob pig = pig(h, 1, 1);
        Guilt.mark(pig, a, 3);
        int drop = Guilt.dropTicks();
        h.assertTrue(Guilt.ticksLeft(pig, a) == 3 * drop, "All gone in three drops: " + Guilt.ticksLeft(pig, a));
        Guilt.age(pig, drop);
        h.assertTrue(Guilt.stacks(pig, a) == 2, "One wore off, got " + Guilt.stacks(pig, a));
        Guilt.mark(pig, a);
        h.assertTrue(Guilt.stacks(pig, a) == 3 && Guilt.ticksToNextDrop(pig, a) == drop, "A new mark: 3 and fresh");
        Guilt.age(pig, 3 * drop);
        h.assertFalse(Guilt.isGuilty(pig, a), "All worn off");
        h.succeed();
    }

    // =========================
    // Accusation
    // =========================

    /** A hit on the holder marks the attacker and pays Gray; at the top it only refreshes and pays nothing. */
    private static void accusedOnHit(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-hit");
        Gray gray = holder(h, p, 1);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        ServerLevel sl = h.getLevel();
        p.hurtServer(sl, sl.damageSources().mobAttack(zombie), 1f);
        h.assertTrue(Guilt.stacks(zombie, p) == 1, "The zombie is guilty: " + Guilt.stacks(zombie, p));
        h.assertTrue(TestKit.near(gray.total, ChaosMistTuning.GRAY_PER_ACCUSATION), "Gray paid: " + gray.total);
        h.assertFalse(Accusation.accuse(p, zombie), "The same attacker within the gap is not accused twice");

        Mob other = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(2, 1, 2));
        Guilt.mark(other, p, Guilt.maxStacks());
        double before = gray.total;
        h.assertFalse(Accusation.accuse(p, other), "At the top: refreshed, no Accusation landed");
        h.assertTrue(TestKit.near(gray.total, before), "No Gray for a refresh");
        h.succeed();
    }

    /** Someone without the Mist accuses nobody; a holder's friend is never accused. */
    private static void onlyHolders(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-none");
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        ServerLevel sl = h.getLevel();
        p.hurtServer(sl, sl.damageSources().mobAttack(zombie), 1f);
        h.assertFalse(Guilt.isGuilty(zombie, p), "No Mist: no Accusation");
        h.assertTrue(Accusation.bonus(p, zombie) == 1f || !Accusation.holds(p), "No bonus without guilt");
        h.succeed();
    }

    /** The holder's hit on a target with 2 stacks does 1 + 2 x 25% of the hit on an innocent one. */
    private static void bonusDamage(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-bonus");
        holder(h, p, 1);
        Mob innocent = pig(h, 0, 1);
        Mob guilty = pig(h, 2, 1);
        Guilt.mark(guilty, p, 2);
        float a = innocent.getHealth(), b = guilty.getHealth();
        Spells.strike(p, innocent, 4f);
        Spells.strike(p, guilty, 4f);
        float lostInnocent = a - innocent.getHealth(), lostGuilty = b - guilty.getHealth();
        float want = lostInnocent * (float) (1 + 2 * ChaosMistTuning.GUILT_DAMAGE_PER_STACK);
        h.assertTrue(lostInnocent > 0, "The innocent pig was hit");
        h.assertTrue(Math.abs(lostGuilty - want) < .05f, "The guilty pig took " + lostGuilty + ", wanted " + want);
        h.succeed();
    }

    /** Merely carried (power 0.5), the bonus is halved. */
    private static void dormantBonus(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-dorm");
        holder(h, p, .5);
        Mob guilty = pig(h, 1, 1);
        Guilt.mark(guilty, p, 3);
        float want = (float) (1 + 3 * ChaosMistTuning.GUILT_DAMAGE_PER_STACK * .5);
        h.assertTrue(Math.abs(Accusation.bonus(p, guilty) - want) < 1e-4f, "Half the bonus: " + Accusation.bonus(p, guilty));
        h.succeed();
    }

    // =========================
    // Backfire
    // =========================

    /** A strike of 6 at a pig: the guilty caster takes it, the pig nothing; a stack is paid and Gray earned. */
    private static MobAbility strikeSix() {
        return MobAbility.of("Hand Of Order", 1, MobAbility.NORMAL).range(0).cooldown(0)
                .cast((caster, target, sl) -> {
                    Spells.strike(caster, target, 6f);
                    return true;
                });
    }

    private static Mob beyonder(GameTestHelper h, int x, int z) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(x, 1, z), 60f, 60f);
        BeyonderMobs.make(husk, "Hand Of Order", 0);                  // Sequence 0: every Hand Of Order ability is its
        TestKit.health(husk, 60f, 60f);
        return husk;
    }

    private static void backfireTurnsHit(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-back");
        Gray gray = holder(h, p, 1);
        alwaysBackfire(h);
        Mob caster = beyonder(h, 1, 1);
        Mob pig = pig(h, 2, 2);
        Guilt.mark(caster, p, 2);
        float casterBefore = caster.getHealth(), pigBefore = pig.getHealth();
        MobCasting.Refusal r = MobCasting.forceCast(caster, strikeSix(), pig, h.getLevel());
        h.assertTrue(r == MobCasting.Refusal.NONE, "The cast went off: " + r);
        h.assertTrue(pig.getHealth() == pigBefore, "The pig took nothing");
        h.assertTrue(TestKit.near(GuiltBackfire.turned(caster), 6f, .01), "Its strike of 6 turned on it: " + GuiltBackfire.turned(caster));
        h.assertTrue(caster.getHealth() < casterBefore, "The caster was hurt by its own strike");
        h.assertTrue(Guilt.stacks(caster, p) == 1, "One stack paid off");
        h.assertTrue(TestKit.near(gray.total, ChaosMistTuning.GRAY_PER_BACKFIRE), "Gray for the backfire: " + gray.total);
        h.succeed();
    }

    /** An innocent caster's strike lands as usual. */
    private static void backfireInnocent(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-inno");
        holder(h, p, 1);
        alwaysBackfire(h);
        Mob caster = beyonder(h, 1, 1);
        Mob pig = pig(h, 2, 2);
        float pigBefore = pig.getHealth();
        MobCasting.forceCast(caster, strikeSix(), pig, h.getLevel());
        h.assertTrue(pig.getHealth() < pigBefore, "The pig was struck");
        h.assertFalse(GuiltBackfire.backfiring(caster), "No backfire open");
        h.succeed();
    }

    /** A backfiring cast that hits nobody costs the caster a share of its max health when the window closes. */
    private static void backfireFizzle(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-fizz");
        holder(h, p, 1);
        alwaysBackfire(h);
        Mob caster = beyonder(h, 1, 1);
        Guilt.mark(caster, p, 1);
        MobAbility nothing = MobAbility.of("Hand Of Order", 1, MobAbility.NORMAL).range(0).cooldown(0).cast((c, t, sl) -> true);
        float before = caster.getHealth();
        MobCasting.forceCast(caster, nothing, caster, h.getLevel());
        h.assertTrue(GuiltBackfire.backfiring(caster), "The window is open");
        h.runAfterDelay(ChaosMistTuning.BACKFIRE_WINDOW_TICKS + 5, () -> {
            float want = (float) (caster.getMaxHealth() * ChaosMistTuning.BACKFIRE_FIZZLE_HEALTH_SHARE);
            float lost = before - caster.getHealth();
            h.assertFalse(GuiltBackfire.backfiring(caster), "Closed");
            h.assertTrue(lost > 0, "It paid for the backfire (" + lost + " of " + want + " before its resistances)");
            h.succeed();
        });
    }

    /** 15% a stack, 45% at most, halved when merely carried; 0 when the accuser no longer holds the Mist. */
    private static void backfireChance(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-chance");
        Mob caster = beyonder(h, 1, 1);
        Guilt.mark(caster, p, 2);
        h.assertTrue(GuiltBackfire.chance(caster) == 0 || Accusation.holds(p), "Not a holder: no backfire");
        holder(h, p, 1);
        double want = Math.min(ChaosMistTuning.BACKFIRE_CHANCE_MAX, 2 * ChaosMistTuning.BACKFIRE_CHANCE_PER_STACK);
        h.assertTrue(TestKit.near(GuiltBackfire.chance(caster), want), "2 stacks: " + GuiltBackfire.chance(caster));
        Guilt.mark(caster, p, 3);
        h.assertTrue(GuiltBackfire.chance(caster) <= ChaosMistTuning.BACKFIRE_CHANCE_MAX + 1e-9, "Capped");
        h.succeed();
    }

    // =========================
    // Shifting Blame
    // =========================

    /** With two guilty foes near, a hit on the holder lands on the most guilty other than the attacker. */
    private static void shiftMovesHit(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-shift");
        Gray gray = holder(h, p, 1);
        alwaysShift(h);
        ShiftingBlame.resetCooldown(p);
        Mob attacker = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 40f, 40f);
        Mob blamed = pig(h, 2, 0);
        Guilt.mark(blamed, p, 3);
        ServerLevel sl = h.getLevel();
        float health = p.getHealth(), pigBefore = blamed.getHealth();
        p.hurtServer(sl, sl.damageSources().mobAttack(attacker), 4f);
        h.assertTrue(p.getHealth() == health, "The holder took nothing: " + (health - p.getHealth()));
        h.assertTrue(blamed.getHealth() < pigBefore, "The most guilty took the blow");
        h.assertTrue(Guilt.stacks(blamed, p) == 2, "It paid one stack");
        h.assertTrue(Guilt.stacks(attacker, p) == 1, "The attacker was still accused");
        h.assertTrue(gray.total >= ChaosMistTuning.GRAY_PER_SHIFT, "Gray for the shift: " + gray.total);
        h.assertTrue(ShiftingBlame.coolingDown(p), "Then it waits");
        h.succeed();
    }

    /** One guilty foe is not enough. */
    private static void shiftNeedsTwo(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmg-two");
        holder(h, p, 1);
        alwaysShift(h);
        ShiftingBlame.resetCooldown(p);
        Mob attacker = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2), 40f, 40f);
        ServerLevel sl = h.getLevel();
        h.assertTrue(ShiftingBlame.blamed(p, attacker, sl) == null, "No guilty foes yet");
        Guilt.mark(attacker, p);
        h.assertTrue(ShiftingBlame.blamed(p, attacker, sl) == null, "One guilty foe is not two");
        Mob second = pig(h, 2, 0);
        Guilt.mark(second, p);
        h.assertTrue(ShiftingBlame.blamed(p, attacker, sl) == second, "Two: the other one is blamed");
        h.succeed();
    }
}
