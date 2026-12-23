package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.hanged_man.HangedManPathway;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Charges;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Real-server checks for Overseer's Protection and the Pacifying Aura (Chaos Mist part 3). The boons' hooks are
 * called directly on the Wielder the game would build, so they test the rules whether or not the Sphere is joined;
 * chaos_mist_protection_joined checks that part 1 put both boons on it. Run with -PonlyTests=chaos_mist_protection.
 */
public final class ChaosMistProtectionGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_protection_joined", () -> ChaosMistProtectionGameTests::joined);
        FUNCTIONS.register("chaos_mist_protection_bounce", () -> ChaosMistProtectionGameTests::bounce);
        FUNCTIONS.register("chaos_mist_protection_bounce_dormant", () -> ChaosMistProtectionGameTests::bounceDormant);
        FUNCTIONS.register("chaos_mist_protection_bounce_guilty", () -> ChaosMistProtectionGameTests::bounceGuilty);
        FUNCTIONS.register("chaos_mist_protection_no_loops", () -> ChaosMistProtectionGameTests::noLoops);
        FUNCTIONS.register("chaos_mist_protection_barrier", () -> ChaosMistProtectionGameTests::barrier);
        FUNCTIONS.register("chaos_mist_protection_barrier_graze", () -> ChaosMistProtectionGameTests::barrierGraze);
        FUNCTIONS.register("chaos_mist_protection_barrier_back", () -> ChaosMistProtectionGameTests::barrierBack);
        FUNCTIONS.register("chaos_mist_protection_aura_calm", () -> ChaosMistProtectionGameTests::auraCalm);
        FUNCTIONS.register("chaos_mist_protection_aura_strike_first", () -> ChaosMistProtectionGameTests::auraStrikeFirst);
        FUNCTIONS.register("chaos_mist_protection_aura_dormant", () -> ChaosMistProtectionGameTests::auraDormant);
        FUNCTIONS.register("chaos_mist_protection_aura_hit_back", () -> ChaosMistProtectionGameTests::auraHitBack);
        FUNCTIONS.register("chaos_mist_protection_aura_calms_chasers", () -> ChaosMistProtectionGameTests::auraCalmsChasers);
        FUNCTIONS.register("chaos_mist_protection_provoked_helper", () -> ChaosMistProtectionGameTests::provokedHelper);
    }
    private ChaosMistProtectionGameTests() {}

    private static final BlockPos AT = new BlockPos(1, 1, 1);

    private static Uniqueness u() {
        return ChaosMist.UNIQUENESS;
    }

    private static ServerPlayer bearer(GameTestHelper h, Hold hold) {
        ServerPlayer p = UniquenessTestKit.bearer(h, u(), hold, "chaos-mist-protection-test");
        ChaosMistProtection.refillBarrier(p);
        return p;
    }

    private static Wielder w(ServerPlayer p) {
        return UniquenessTestKit.wielder(p, u());
    }

    private static DamageSource hitBy(GameTestHelper h, LivingEntity attacker) {
        return h.getLevel().damageSources().mobAttack(attacker);
    }

    private static Mob beyonder(GameTestHelper h, int sequence) {
        Mob mob = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 60, 60);
        BeyonderMobs.make(mob, HangedManPathway.PATHWAY, sequence);
        return mob;
    }

    /** Both boons are on the Sphere (part 1's join). */
    private static void joined(GameTestHelper h) {
        h.assertTrue(u().boons().contains(ChaosMistProtection.BOON), "Overseer's Protection is one of the Sphere's boons");
        h.assertTrue(u().boons().contains(ChaosMistAura.BOON), "The Pacifying Aura is one of the Sphere's boons");
        h.succeed();
    }

    /** Held: half of an ordinary mob's blow goes back onto it, the bearer keeps the other half. */
    private static void bounce(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 40, 40);
        float kept = ChaosMistProtection.BOON.taken(w(p), hitBy(h, zombie), 10f);
        h.assertTrue(TestKit.near(kept, 5f), "The bearer keeps half: " + kept);
        h.assertTrue(zombie.getHealth() < 40f - 3f, "The zombie took the bounced half (after its armour): " + zombie.getHealth());
        h.assertTrue(ChaosMistProtection.barrierLeft(p) == ChaosMistTuning.PROTECTION_BARRIER_HITS, "No barrier charge spent on a plain mob");
        h.succeed();
    }

    /** Carried, not held: a quarter bounces. */
    private static void bounceDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 40, 40);
        h.assertTrue(TestKit.near(ChaosMistProtection.bounceShare(p, zombie), ChaosMistTuning.PROTECTION_BOUNCE_SHARE * .5f), "A quarter when dormant");
        float kept = ChaosMistProtection.BOON.taken(w(p), hitBy(h, zombie), 8f);
        h.assertTrue(TestKit.near(kept, 6f), "The bearer keeps three quarters: " + kept);
        h.succeed();
    }

    /** Each guilty stack laid by the bearer bounces 10% more, never past 80%. */
    private static void bounceGuilty(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 40, 40);
        Guilt.mark(zombie, p, 2);
        int stacks = Guilt.stacks(zombie, p);
        float expected = Math.min(ChaosMistTuning.PROTECTION_BOUNCE_MAX,
                ChaosMistTuning.PROTECTION_BOUNCE_SHARE + ChaosMistTuning.PROTECTION_BOUNCE_PER_GUILT * stacks);
        h.assertTrue(TestKit.near(ChaosMistProtection.bounceShare(p, zombie), expected), "Guilt adds to the bounce");
        Guilt.mark(zombie, p, 10);
        h.assertTrue(ChaosMistProtection.bounceShare(p, zombie) <= ChaosMistTuning.PROTECTION_BOUNCE_MAX + 1e-4f, "Capped");
        h.succeed();
    }

    /** A hit that was itself sent back (thorns), a fall, and the bearer's own damage are never bounced. */
    private static void noLoops(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, AT, 40, 40);
        h.assertTrue(TestKit.near(ChaosMistProtection.BOON.taken(w(p), h.getLevel().damageSources().thorns(zombie), 6f), 6f), "Thorns pass");
        h.assertTrue(TestKit.near(ChaosMistProtection.BOON.taken(w(p), h.getLevel().damageSources().fall(), 6f), 6f), "Falls pass");
        h.assertTrue(TestKit.near(zombie.getHealth(), 40f), "The zombie was not hurt");
        h.succeed();
    }

    /** A Beyonder's blows: the barrier stops two whole, punishes the attacker, then lets the third through. */
    private static void barrier(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = beyonder(h, 7);
        h.assertTrue(ChaosMistProtection.meetsBarrier(mob), "A Beyonder meets the barrier");
        for (int i = 0; i < ChaosMistTuning.PROTECTION_BARRIER_HITS; i++)
            h.assertTrue(ChaosMistProtection.BOON.taken(w(p), hitBy(h, mob), 12f) == 0f, "Hit " + (i + 1) + " is stopped whole");
        h.assertTrue(ChaosMistProtection.barrierLeft(p) == 0, "The barrier is down");
        h.assertTrue(TestKit.near(ChaosMistProtection.BOON.taken(w(p), hitBy(h, mob), 12f), 12f), "The next hit lands in full (no bounce on Beyonders)");
        h.assertTrue(mob.hasEffect(MobEffects.WEAKNESS), "The attacker is weakened");
        h.assertTrue(Guilt.stacks(mob, p) > 0, "And marked guilty by the bearer");
        h.succeed();
    }

    /** A graze under the line spends nothing. */
    private static void barrierGraze(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob mob = beyonder(h, 8);
        float small = ChaosMistTuning.PROTECTION_BARRIER_MIN_HIT * .5f;
        h.assertTrue(TestKit.near(ChaosMistProtection.BOON.taken(w(p), hitBy(h, mob), small), small), "A graze passes");
        h.assertTrue(ChaosMistProtection.barrierLeft(p) == ChaosMistTuning.PROTECTION_BARRIER_HITS, "No charge spent");
        h.succeed();
    }

    /** All charges come back together a minute after the last (two minutes when only carried). */
    private static void barrierBack(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        h.assertTrue(ChaosMistProtection.rechargeTicks(p) == ChaosMistTuning.PROTECTION_BARRIER_RECHARGE, "A minute held");
        Mob mob = beyonder(h, 7);
        for (int i = 0; i < ChaosMistTuning.PROTECTION_BARRIER_HITS; i++) ChaosMistProtection.BOON.taken(w(p), hitBy(h, mob), 10f);
        Charges now = ChaosMistProtection.barrier(w(p));
        h.assertTrue(now.left() == 0 && now.ticksToNext() > 0, "Down and waiting");
        long later = h.getLevel().getGameTime() + ChaosMistTuning.PROTECTION_BARRIER_RECHARGE;
        Charges then = Charges.of(w(p).state(), later, ChaosMistProtection.BARRIER, ChaosMistTuning.PROTECTION_BARRIER_HITS,
                ChaosMistTuning.PROTECTION_BARRIER_RECHARGE).allAtOnce();
        h.assertTrue(then.left() == ChaosMistTuning.PROTECTION_BARRIER_HITS, "Every charge back at once after the wait");

        ServerPlayer q = UniquenessTestKit.bearer(h, u(), Hold.INVENTORY, "chaos-mist-protection-carrier");
        h.assertTrue(ChaosMistProtection.rechargeTicks(q) == ChaosMistTuning.PROTECTION_BARRIER_RECHARGE * 2, "Two minutes when carried");
        h.succeed();
    }

    /** A spider (16 max health) is calm towards the bearer; a zombie (20) and a Beyonder spider are not. */
    private static void auraCalm(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        Mob zombie = TestKit.dummy(h, EntityTypes.ZOMBIE, AT);
        Mob beyonderSpider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        BeyonderMobs.make(beyonderSpider, HangedManPathway.PATHWAY, 9);
        h.assertTrue(ChaosMistAura.BOON.refusesTarget(w(p), spider), "The spider cannot pick the bearer");
        h.assertTrue(!ChaosMistAura.BOON.refusesTarget(w(p), zombie), "A zombie is not weak");
        h.assertTrue(!ChaosMistAura.BOON.refusesTarget(w(p), beyonderSpider), "A Beyonder is never calmed");
        spider.setPos(p.getX() + ChaosMistTuning.AURA_RADIUS + 2, p.getY(), p.getZ());
        h.assertTrue(!ChaosMistAura.calm(spider, p), "Out of reach: not calm");
        h.succeed();
    }

    /** Striking a calm spider provokes it and its kind nearby, not other kinds. */
    private static void auraStrikeFirst(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        Mob kin = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        Mob other = TestKit.dummy(h, EntityTypes.CAVE_SPIDER, AT);
        h.assertTrue(ChaosMistAura.calm(spider, p) && ChaosMistAura.calm(kin, p) && ChaosMistAura.calm(other, p), "All calm at first");
        ChaosMistAura.BOON.struck(w(p), spider);
        h.assertTrue(!ChaosMistAura.BOON.refusesTarget(w(p), spider), "The struck spider may now fight back");
        h.assertTrue(!ChaosMistAura.calm(kin, p), "Its kind saw it");
        h.assertTrue(ChaosMistAura.calm(other, p), "A cave spider is another kind: still calm");
        h.succeed();
    }

    /** Carried, the reach is halved. */
    private static void auraDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY);
        h.assertTrue(TestKit.near(ChaosMistAura.radius(p), ChaosMistTuning.AURA_RADIUS * .5), "Half reach");
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        h.assertTrue(ChaosMistAura.calm(spider, p), "Close by: calm");
        spider.setPos(p.getX() + ChaosMistTuning.AURA_RADIUS * .75, p.getY(), p.getZ());
        h.assertTrue(!ChaosMistAura.calm(spider, p), "Past half reach: not calm when carried");
        h.succeed();
    }

    /** A weak mob that hurts the bearer anyway is provoked, so the fight goes on. */
    private static void auraHitBack(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        ChaosMistAura.BOON.taken(w(p), hitBy(h, spider), 2f);
        h.assertTrue(ChaosMistAura.provoked(spider, p) && !ChaosMistAura.calm(spider, p), "It is in the fight now");
        h.succeed();
    }

    /** Once a second, calm mobs that were chasing the bearer forget them. */
    private static void auraCalmsChasers(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND);
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        spider.setTarget(p);
        if (spider.getTarget() != p) {                  // the joined aura already refused it: that is the point too
            h.succeed();
            return;
        }
        ChaosMistAura.BOON.second(w(p));
        h.assertTrue(spider.getTarget() == null, "The spider let the bearer go");
        h.succeed();
    }

    /** The shared helper: per striker, a window, spreading to kin, forgiving, and only the last 8 strikers kept. */
    private static void provokedHelper(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "chaos-mist-provoked-a");
        ServerPlayer q = TestKit.player(h, "chaos-mist-provoked-b");
        Mob spider = TestKit.dummy(h, EntityTypes.SPIDER, AT);
        h.assertTrue(!Provoked.within(spider, p, 100) && Provoked.since(spider, p) == Long.MAX_VALUE, "Never struck");
        Provoked.by(spider, p);
        h.assertTrue(Provoked.within(spider, p, 100), "Struck by p");
        h.assertTrue(!Provoked.within(spider, q, 100), "Not by q");
        Provoked.forgive(spider, p);
        h.assertTrue(!Provoked.within(spider, p, 100), "Forgiven");
        for (int i = 0; i < Provoked.MAX_STRIKERS + 3; i++) Provoked.by(spider, TestKit.player(h, "chaos-mist-provoked-" + i));
        h.assertTrue(spider.getPersistentData().getCompoundOrEmpty(Provoked.TAG).size() <= Provoked.MAX_STRIKERS, "Keeps at most 8");
        h.succeed();
    }
}
