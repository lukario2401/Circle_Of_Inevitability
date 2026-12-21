package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntBiFunction;

/**
 * Round 2 part B of the Chaos Mist: Disorder, Scrambled Powers, Both Outcomes, Loophole, Chaotic Collapse, Indictment,
 * Guilty Conscience, Accomplices, and how the Sequence gap weighs on each (MistOdds). Each test makes its own holder
 * through MistOdds.Hooks (no sphere needed), fixes the gap, its scale and the dice, and puts every hook back when it ends.
 * Run them with -PonlyTests=chaos_mist_chaos.
 */
public final class ChaosMistChaosGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_chaos_odds_scale", () -> ChaosMistChaosGameTests::oddsScale);
        FUNCTIONS.register("chaos_mist_chaos_disorder_sow", () -> ChaosMistChaosGameTests::disorderSow);
        FUNCTIONS.register("chaos_mist_chaos_disorder_pulse", () -> ChaosMistChaosGameTests::disorderPulse);
        FUNCTIONS.register("chaos_mist_chaos_disorder_resisted", () -> ChaosMistChaosGameTests::disorderResisted);
        FUNCTIONS.register("chaos_mist_chaos_scramble", () -> ChaosMistChaosGameTests::scramble);
        FUNCTIONS.register("chaos_mist_chaos_echo", () -> ChaosMistChaosGameTests::echo);
        FUNCTIONS.register("chaos_mist_chaos_loophole", () -> ChaosMistChaosGameTests::loophole);
        FUNCTIONS.register("chaos_mist_chaos_loophole_no_sender", () -> ChaosMistChaosGameTests::loopholeNoSender);
        FUNCTIONS.register("chaos_mist_chaos_collapse", () -> ChaosMistChaosGameTests::collapse);
        FUNCTIONS.register("chaos_mist_chaos_indictment", () -> ChaosMistChaosGameTests::indictment);
        FUNCTIONS.register("chaos_mist_chaos_conscience", () -> ChaosMistChaosGameTests::conscience);
        FUNCTIONS.register("chaos_mist_chaos_accomplices", () -> ChaosMistChaosGameTests::accomplices);
    }

    private ChaosMistChaosGameTests() {}

    // =========================
    // Set-up
    // =========================

    private static final class Gray {
        double total;
    }

    /**
     * 'holder' holds the sphere (power 1) for this test; the gap to every target is 'gap' and a gap's scale is
     * 1 + gap / 4 (0 at -4 or lower); every roll comes up as 'always' says. Gray goes to the returned counter.
     */
    private static Gray setUp(GameTestHelper h, ServerPlayer holder, int gap, boolean always) {
        ToIntBiFunction<Player, LivingEntity> oldGap = MistOdds.Hooks.gap;
        IntToDoubleFunction oldScale = MistOdds.Hooks.scale;
        Predicate<ServerPlayer> oldHolds = MistOdds.Hooks.holds;
        ToDoubleFunction<Player> oldPower = MistOdds.Hooks.power;
        BiConsumer<ServerPlayer, Double> oldGray = MistOdds.Hooks.gray;
        DoublePredicate oldRoll = MistOdds.Hooks.roll;
        Gray got = new Gray();
        MistOdds.Hooks.gap = (p, t) -> p == holder ? gap : safeGap(oldGap, p, t);
        MistOdds.Hooks.scale = g -> Math.max(0, 1 + g / 4.0);
        MistOdds.Hooks.holds = p -> p == holder;
        MistOdds.Hooks.power = p -> p == holder ? 1 : 0;
        MistOdds.Hooks.gray = (p, amount) -> {
            if (p == holder) got.total += amount;
        };
        MistOdds.Hooks.roll = c -> always && c > 0;
        h.addCleanup(ok -> {
            MistOdds.Hooks.gap = oldGap;
            MistOdds.Hooks.scale = oldScale;
            MistOdds.Hooks.holds = oldHolds;
            MistOdds.Hooks.power = oldPower;
            MistOdds.Hooks.gray = oldGray;
            MistOdds.Hooks.roll = oldRoll;
        });
        return got;
    }

    private static int safeGap(ToIntBiFunction<Player, LivingEntity> gap, Player p, LivingEntity t) {
        try {
            return gap.applyAsInt(p, t);
        } catch (RuntimeException | LinkageError e) {
            return 0;
        }
    }

    private static Mob zombie(GameTestHelper h, int x, int z) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(x, 1, z), 40f, 40f);
    }

    private static void kind(GameTestHelper h, DisorderAura.Kind kind) {
        Function<LivingEntity, DisorderAura.Kind> old = DisorderAura.Hooks.kind;
        DisorderAura.Hooks.kind = e -> kind;
        h.addCleanup(ok -> DisorderAura.Hooks.kind = old);
    }

    // =========================
    // MistOdds
    // =========================

    /** A lower target gives way more, a higher one less, and far enough above it resists outright. */
    private static void oddsScale(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-odds");
        Mob z = zombie(h, 1, 1);
        setUp(h, p, 0, true);
        double even = MistOdds.chance(.2, p, z);
        int evenTicks = MistOdds.ticks(4, p, z);
        h.assertTrue(TestKit.near(even, .2) && evenTicks == 80, "Even gap: the base (" + even + ", " + evenTicks + ")");

        MistOdds.Hooks.gap = (pl, t) -> 4;
        h.assertTrue(MistOdds.chance(.2, p, z) > even && MistOdds.ticks(4, p, z) > evenTicks, "Four Sequences above it: more and longer");
        h.assertTrue(MistOdds.chance(.8, p, z) <= ChaosMistTuning.ODDS_CHANCE_CAP + TestKit.EPS, "Never above the cap");

        MistOdds.Hooks.gap = (pl, t) -> -2;
        h.assertTrue(MistOdds.chance(.2, p, z) < even && MistOdds.ticks(4, p, z) < evenTicks, "Two Sequences below it: less and shorter");

        MistOdds.Hooks.gap = (pl, t) -> -6;
        h.assertTrue(MistOdds.resists(p, z) && MistOdds.chance(.2, p, z) == 0 && MistOdds.ticks(4, p, z) == 0, "Far above you: it resists");
        h.succeed();
    }

    // =========================
    // Disorder
    // =========================

    /** Each kind does its own thing, lays the shared mark and pays Gray. */
    private static void disorderSow(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmc-sow");
        Mob a = zombie(h, 1, 2), b = zombie(h, 2, 2), c = zombie(h, 0, 2);
        Gray gray = setUp(h, p, 0, true);

        h.assertTrue(DisorderAura.sow(p, a, DisorderAura.Kind.TURNED), "Turned laid");
        h.assertTrue(Disordered.isDisordered(a) && "turned".equals(Disordered.kind(a)) && Disordered.sownBy(a, p), "The shared mark, by the holder");
        LivingEntity onto = Taunt.targetOf(a);
        h.assertTrue(onto == b || onto == c, "It turned on another of your enemies, not on you");

        h.assertTrue(DisorderAura.sow(p, b, DisorderAura.Kind.STUMBLE) && b.hasEffect(MobEffects.SLOWNESS), "Stumbling: slowed");
        h.assertTrue(DisorderAura.sow(p, c, DisorderAura.Kind.FALTER) && net.lukario.circleofinevitability.status.Falter.chance(c) > 0, "Faltering: blows go wide");
        h.assertTrue(gray.total > 0, "Disorder pays Gray");
        h.succeed();
    }

    /** One pulse takes the nearest up to the limit; the disordered and the resting are left alone after. */
    private static void disorderPulse(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmc-pulse");
        Mob a = zombie(h, 1, 2), b = zombie(h, 2, 2);
        setUp(h, p, 0, true);
        kind(h, DisorderAura.Kind.FALTER);
        int first = DisorderAura.pulse(p);
        h.assertTrue(first == 2 && Disordered.isDisordered(a) && Disordered.isDisordered(b), "Both fell into disorder (" + first + ")");
        h.assertTrue(DisorderAura.pulse(p) == 0, "Already in disorder: left alone");
        Disordered.clear(a);
        h.assertTrue(DisorderAura.pulse(p) == 0, "Resting after its disorder: left alone");
        h.succeed();
    }

    /** A target far above the holder never falls into disorder, even when the dice say yes. */
    private static void disorderResisted(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-resist");
        Mob a = zombie(h, 1, 2);
        setUp(h, p, -6, true);
        h.assertFalse(DisorderAura.sow(p, a, DisorderAura.Kind.FALTER) || Disordered.isDisordered(a), "Resisted");
        h.assertTrue(DisorderAura.pulse(p) == 0, "The pulse finds no one it can touch");
        h.succeed();
    }

    // =========================
    // Scrambled Powers
    // =========================

    /** A Beyonder's powers lock and its spirituality scatters; it then rests; an ordinary mob is never scrambled. */
    private static void scramble(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-scr");
        Mob z = zombie(h, 1, 2), plain = zombie(h, 2, 2);
        BeyonderMobs.make(z, "Hand Of Order", 7);
        Gray gray = setUp(h, p, 0, true);
        h.assertTrue(ScrambledPowers.isBeyonder(z) && !ScrambledPowers.isBeyonder(plain), "Who counts as a Beyonder");
        h.assertTrue(ScrambledPowers.tryScramble(p, z) && AbilityLock.isLocked(z), "Its powers are locked");
        h.assertTrue(gray.total > 0, "Pays Gray");
        AbilityLock.lift(z);
        h.assertFalse(ScrambledPowers.tryScramble(p, z), "Rests after a scramble");
        h.assertFalse(ScrambledPowers.tryScramble(p, plain), "An ordinary mob has no powers to scramble");
        h.succeed();
    }

    // =========================
    // Both Outcomes
    // =========================

    /** The hit that also happened lands as the holder's magic; it never echoes itself. */
    private static void echo(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-echo");
        Mob z = zombie(h, 1, 2);
        Gray gray = setUp(h, p, 0, true);
        float before = z.getHealth();
        h.assertTrue(BothOutcomes.echo(p, z, 4f), "The echo landed");
        h.assertTrue(z.getHealth() < before && !BothOutcomes.echoing(), "It took damage, and the echo is over");
        h.assertTrue(gray.total > 0, "Pays Gray");
        h.succeed();
    }

    // =========================
    // Loophole
    // =========================

    /** A harmful effect right after a foe's blow is spared the holder and lands on that foe. */
    private static void loophole(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-loop");
        Mob z = zombie(h, 1, 2);
        Gray gray = setUp(h, p, 0, true);
        Loophole.resetCooldown(p);
        ServerLevel sl = h.getLevel();
        p.invulnerableTime = 0;
        p.hurtServer(sl, sl.damageSources().mobAttack(z), 1f);
        h.assertTrue(Loophole.sender(p) == z, "The zombie sent it");
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        h.assertFalse(p.hasEffect(MobEffects.WEAKNESS), "The holder is spared it");
        h.runAfterDelay(3, () -> {
            h.assertTrue(z.hasEffect(MobEffects.WEAKNESS), "The zombie has its own Weakness");
            h.assertTrue(Loophole.coolingDown(p) && gray.total > 0, "Cooling down, and Gray paid");
            h.succeed();
        });
    }

    /** With no foe behind it (no recent blow), there is no loophole. */
    private static void loopholeNoSender(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-loop2");
        setUp(h, p, 0, true);
        Loophole.resetCooldown(p);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        h.assertTrue(p.hasEffect(MobEffects.WEAKNESS), "Nobody sent it: it stays");
        h.succeed();
    }

    // =========================
    // Chaotic Collapse
    // =========================

    /** A disordered foe's death bursts for its sower and puts its neighbours into disorder. */
    private static void collapse(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmc-col");
        Mob dying = zombie(h, 1, 2), near = zombie(h, 2, 2);
        Gray gray = setUp(h, p, 0, true);
        Disordered.apply(dying, p, 100, "falter");
        h.assertTrue(ChaoticCollapse.holderFor(dying) == p, "It bursts for the one who sowed its disorder");
        int sown = ChaoticCollapse.burst(p, dying, dying.position());
        h.assertTrue(sown == 1 && Disordered.isDisordered(near), "The one beside it fell into disorder (" + sown + ")");
        h.assertTrue(gray.total > 0, "Pays Gray");
        h.succeed();
    }

    // =========================
    // Indictment
    // =========================

    /** Full guilt indicts: it glows, takes more damage, the crowd turns on it; it is not indicted twice. */
    private static void indictment(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmc-ind");
        Mob accused = zombie(h, 1, 2), crowd = zombie(h, 2, 2);
        Gray gray = setUp(h, p, 0, true);
        Indictment.connect();
        Guilt.clear(accused);
        Guilt.mark(accused, p, Guilt.maxStacks());
        h.assertTrue(Indictment.indicted(accused) && Indictment.indictedBy(accused, p), "Indicted by the holder");
        h.assertTrue(accused.hasEffect(MobEffects.GLOWING) && Vulnerable.extra(accused) > 0, "It glows and takes more damage");
        h.assertTrue(Taunt.targetOf(crowd) == accused, "The crowd turned on it");
        h.assertTrue(gray.total > 0, "Pays Gray");
        Indictment.clear(accused);
        h.assertFalse(Indictment.indict(p, accused), "Once is enough for a while");
        h.succeed();
    }

    // =========================
    // Guilty Conscience
    // =========================

    /** Two stacks cut its healing in half (scale 1, power 1); the innocent heal as usual. */
    private static void conscience(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "cmc-con");
        Mob guilty = zombie(h, 1, 2), innocent = zombie(h, 2, 2);
        setUp(h, p, 0, true);
        Guilt.clear(guilty);
        Guilt.mark(guilty, p, 2);
        h.assertTrue(TestKit.near(GuiltyConscience.healCut(guilty), .5), "Half its healing taken (" + GuiltyConscience.healCut(guilty) + ")");
        TestKit.health(guilty, 40f, 20f);
        TestKit.health(innocent, 40f, 20f);
        guilty.heal(4f);
        innocent.heal(4f);
        h.assertTrue(TestKit.near(guilty.getHealth(), 22f, .01) && TestKit.near(innocent.getHealth(), 24f, .01),
                "The guilty healed 2, the innocent 4 (" + guilty.getHealth() + ", " + innocent.getHealth() + ")");
        h.succeed();
    }

    // =========================
    // Accomplices
    // =========================

    /** The dead one's guilt passes on, one stack lighter. */
    private static void accomplices(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "cmc-acc");
        Mob dead = zombie(h, 1, 2), next = zombie(h, 2, 2);
        Gray gray = setUp(h, p, 0, true);
        Guilt.clear(next);
        int named = Accomplices.pass(p, dead, 3, dead.position());
        h.assertTrue(named == 1 && Guilt.stacks(next, p) == 2, "Named an accomplice with 2 stacks (" + named + ", " + Guilt.stacks(next, p) + ")");
        h.assertTrue(gray.total > 0, "Pays Gray");
        h.succeed();
    }
}
