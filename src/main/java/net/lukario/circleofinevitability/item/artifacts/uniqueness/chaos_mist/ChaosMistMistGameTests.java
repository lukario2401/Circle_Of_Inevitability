package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.NoPush;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for part 5 of the Mist Sphere: White Mist form (MistForm, WhiteMist), Uncertainty (the uncertain
 * blow and uncertain arrows), the crit fizzle (downside 3) and the shared helpers it added (status/NoPush,
 * SafeSpots.safest). Run with -PonlyTests=chaos_mist_mist (these) or -PonlyTests=chaos_mist (every part).
 */
public final class ChaosMistMistGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("chaos_mist_mist_attached", () -> ChaosMistMistGameTests::attached);
        FUNCTIONS.register("chaos_mist_mist_untouchable", () -> ChaosMistMistGameTests::untouchable);
        FUNCTIONS.register("chaos_mist_mist_look_only", () -> ChaosMistMistGameTests::lookOnly);
        FUNCTIONS.register("chaos_mist_mist_layers", () -> ChaosMistMistGameTests::layers);
        FUNCTIONS.register("chaos_mist_mist_runs_out", () -> ChaosMistMistGameTests::runsOut);
        FUNCTIONS.register("chaos_mist_mist_no_push", () -> ChaosMistMistGameTests::noPush);
        FUNCTIONS.register("chaos_mist_mist_low_health", () -> ChaosMistMistGameTests::lowHealth);
        FUNCTIONS.register("chaos_mist_mist_not_above", () -> ChaosMistMistGameTests::notAbove);
        FUNCTIONS.register("chaos_mist_mist_cooldown", () -> ChaosMistMistGameTests::cooldown);
        FUNCTIONS.register("chaos_mist_mist_needs_sphere", () -> ChaosMistMistGameTests::needsSphere);
        FUNCTIONS.register("chaos_mist_mist_triggers", () -> ChaosMistMistGameTests::triggers);
        FUNCTIONS.register("chaos_mist_mist_lethal_caught", () -> ChaosMistMistGameTests::lethalCaught);
        FUNCTIONS.register("chaos_mist_mist_reform_within", () -> ChaosMistMistGameTests::reformWithin);
        FUNCTIONS.register("chaos_mist_mist_safest", () -> ChaosMistMistGameTests::safest);
        FUNCTIONS.register("chaos_mist_mist_vortex_look", () -> ChaosMistMistGameTests::vortexLook);
        FUNCTIONS.register("chaos_mist_mist_hunger_hook", () -> ChaosMistMistGameTests::hungerHook);
        FUNCTIONS.register("chaos_mist_mist_uncertain_never", () -> ChaosMistMistGameTests::uncertainNever);
        FUNCTIONS.register("chaos_mist_mist_uncertain_landed", () -> ChaosMistMistGameTests::uncertainLanded);
        FUNCTIONS.register("chaos_mist_mist_uncertain_shift", () -> ChaosMistMistGameTests::uncertainShift);
        FUNCTIONS.register("chaos_mist_mist_uncertain_small", () -> ChaosMistMistGameTests::uncertainSmall);
        FUNCTIONS.register("chaos_mist_mist_uncertain_dormant", () -> ChaosMistMistGameTests::uncertainDormant);
        FUNCTIONS.register("chaos_mist_mist_uncertain_real_blow", () -> ChaosMistMistGameTests::uncertainRealBlow);
        FUNCTIONS.register("chaos_mist_mist_arrow_turn", () -> ChaosMistMistGameTests::arrowTurn);
        FUNCTIONS.register("chaos_mist_mist_crit_rule", () -> ChaosMistMistGameTests::critRule);
        FUNCTIONS.register("chaos_mist_mist_crit_fizzle", () -> ChaosMistMistGameTests::critFizzle);
        FUNCTIONS.register("chaos_mist_mist_crit_spares_creative", () -> ChaosMistMistGameTests::critSparesCreative);
    }
    private ChaosMistMistGameTests() {}

    private static final Uniqueness U = ChaosMist.UNIQUENESS;

    /**
     * A test player holding the sphere as 'hold', with 20 max health and full health, the White Mist ready. Uncertainty's
     * minute is spent, so a blow in a White Mist test is never cancelled by the coin; the Uncertainty tests use
     * uncertain(...) instead, which leaves it ready.
     */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, name);
        var max = p.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(20);
        p.setHealth(20);
        Cooldowns.reset(p, WhiteMist.COOLDOWN);
        Cooldowns.start(p, Uncertainty.COOLDOWN, 20 * 600);
        h.addCleanup(ok -> MistForm.leave(p, MistForm.End.LOGOUT));
        return p;
    }

    /** As bearer, with Uncertainty ready (and White Mist spent, so a blow never turns them to mist). */
    private static ServerPlayer uncertain(GameTestHelper h, Hold hold, String name) {
        ServerPlayer p = bearer(h, hold, name);
        Cooldowns.reset(p, Uncertainty.COOLDOWN);
        Cooldowns.start(p, WhiteMist.COOLDOWN, 20 * 600);
        return p;
    }

    /**
     * A plain blow with no attacker: White Mist counts it, while Uncertainty, Overseer's Protection and the guilt of
     * other parts leave it alone (no one is behind it). The sphere's own protection may still soften it, so the White
     * Mist tests leave room for a blow that lands at half.
     */
    private static DamageSource plain(GameTestHelper h) {
        return h.getLevel().damageSources().generic();
    }

    private static Zombie zombie(GameTestHelper h) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
    }

    private static DamageSource blow(GameTestHelper h, Zombie zombie) {
        return h.getLevel().damageSources().mobAttack(zombie);
    }

    /** A blow landing now (the hurt flash from the last one forgotten first). */
    private static boolean hit(GameTestHelper h, ServerPlayer p, DamageSource source, float amount) {
        p.invulnerableTime = 0;
        return p.hurtServer(h.getLevel(), source, amount);
    }

    /** A stone floor 11 x 11 at y 0 (test coordinates -4..6), open air above it. */
    private static void floor(GameTestHelper h) {
        TestKit.room(h);
        for (int x = -4; x <= 6; x++)
            for (int z = -4; z <= 6; z++) {
                TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                TestKit.setBlock(h, new BlockPos(x, 1, z), Blocks.AIR.defaultBlockState());
                TestKit.setBlock(h, new BlockPos(x, 2, z), Blocks.AIR.defaultBlockState());
            }
    }

    // =========================
    // The pieces are on the sphere
    // =========================

    private static void attached(GameTestHelper h) {
        h.assertTrue(U.boons().stream().anyMatch(b -> b instanceof WhiteMistBoon), "White Mist is a boon of the sphere");
        h.assertTrue(U.boons().stream().anyMatch(b -> b instanceof UncertaintyBoon), "Uncertainty is a boon of the sphere");
        h.assertTrue(U.drawbacks().stream().anyMatch(d -> d instanceof CritFizzle), "The crit fizzle is a downside of the sphere");
        h.assertTrue(!new WhiteMistBoon().describe().getString().isBlank() && !new UncertaintyBoon().describe().getString().isBlank(),
                "Both boons have a tooltip line");
        for (UniquenessDrawback d : U.drawbacks())
            h.assertTrue(d.describe() != null && !d.describe().getString().isBlank(), "Every downside has a tooltip line");
        h.succeed();
    }

    // =========================
    // MistForm
    // =========================

    private static void untouchable(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-untouch");
        Zombie z = zombie(h);
        h.assertTrue(MistForm.enter(p, 60, MistForm.Options.of("test_mist")), "Into mist");
        h.assertTrue(MistForm.isMist(p) && MistForm.untouchable(p), "Mist, and it shelters");
        h.assertTrue("test_mist".equals(MistForm.source(p)) && MistForm.ticksLeft(p) > 50, "Its source and time");
        hit(h, p, blow(h, z), 6);
        h.assertTrue(TestKit.near(p.getHealth(), 20), "A zombie's blow passes through mist: " + p.getHealth());
        hit(h, p, plain(h), 6);
        h.assertTrue(TestKit.near(p.getHealth(), 20), "So does a blow from nowhere: " + p.getHealth());
        hit(h, p, h.getLevel().damageSources().genericKill(), 1);
        h.assertTrue(p.getHealth() < 20 || !p.isAlive(), "/kill still reaches mist");
        p.setHealth(20);
        MistForm.leave(p);
        h.assertTrue(!MistForm.isMist(p), "Out of mist");
        hit(h, p, plain(h), 6);
        h.assertTrue(p.getHealth() < 20, "Out of mist, the blow lands: " + p.getHealth());
        h.succeed();
    }

    private static void lookOnly(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-look");
        h.assertTrue(MistForm.enter(p, 60, MistForm.Options.of(MistForm.VORTEX).lookOnly()), "Into look-only mist");
        h.assertTrue(MistForm.isMist(p) && !MistForm.untouchable(p), "It looks like mist but shelters nothing");
        hit(h, p, plain(h), 4);
        h.assertTrue(p.getHealth() < 20, "Look-only mist lets a blow land (the Vortex decides what passes): " + p.getHealth());
        MistForm.Options o = MistForm.options(p);
        h.assertTrue(o != null && o.canStrike() && !o.reformAtEnd() && !o.shelters(), "Look-only: swings land, no reform");
        h.succeed();
    }

    private static void layers(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-layers");
        MistForm.enter(p, 200, MistForm.Options.of(MistForm.VORTEX).lookOnly());
        MistForm.enter(p, 30, MistForm.Options.of(WhiteMist.SOURCE).reformWithin(4));
        h.assertTrue(MistForm.untouchable(p) && WhiteMist.SOURCE.equals(MistForm.source(p)), "White mist goes on top");
        h.assertTrue(MistForm.has(p, MistForm.VORTEX) && MistForm.has(p, WhiteMist.SOURCE), "The Vortex's mist waits under it");
        MistForm.leave(p);
        h.assertTrue(MistForm.isMist(p) && MistForm.VORTEX.equals(MistForm.source(p)) && !MistForm.untouchable(p),
                "When the white mist ends, the Vortex's mist carries on: " + MistForm.source(p));
        h.assertTrue(MistForm.end(p, MistForm.VORTEX) && !MistForm.isMist(p), "Ending the Vortex's mist ends the mist");

        // the other way round: a look-only form started under a sheltering one
        MistForm.enter(p, 30, MistForm.Options.of(WhiteMist.SOURCE).reformWithin(4));
        MistForm.enter(p, 200, MistForm.Options.of(MistForm.VORTEX).lookOnly());
        h.assertTrue(WhiteMist.SOURCE.equals(MistForm.source(p)) && MistForm.has(p, MistForm.VORTEX),
                "A look-only form waits under a sheltering one");
        h.assertTrue(MistForm.end(p, MistForm.VORTEX) && MistForm.untouchable(p) && !MistForm.has(p, MistForm.VORTEX),
                "Ending the form underneath leaves the one on top");
        h.succeed();
    }

    private static void runsOut(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-runs-out");
        List<MistForm.End> ends = new ArrayList<>();
        MistForm.addListener(new MistForm.Listener() {
            @Override
            public void left(ServerPlayer player, String source, MistForm.End why, Vec3 at) {
                if (player == p && "test_runs_out".equals(source)) ends.add(why);
            }
        });
        MistForm.enter(p, 5, MistForm.Options.of("test_runs_out"));
        h.runAfterDelay(8, () -> {
            for (int i = 0; i < 2; i++) MistForm.tick(p);               // in case the player tick did not run for a fake player
            h.assertTrue(!MistForm.isMist(p), "Mist runs out by itself");
            h.assertTrue(ends.contains(MistForm.End.TIME), "Its listeners hear it ran out: " + ends);
            h.succeed();
        });
    }

    private static void noPush(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-no-push");
        h.assertTrue(!NoPush.applies(p), "A body pushes as usual");
        MistForm.enter(p, 40, MistForm.Options.of("test_push"));
        h.assertTrue(NoPush.applies(p), "Mist passes through bodies");
        MistForm.leave(p);
        h.assertTrue(!NoPush.applies(p), "And pushes again once it reforms");
        h.succeed();
    }

    // =========================
    // White Mist
    // =========================

    private static void lowHealth(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-low");
        p.setHealth(7);
        hit(h, p, plain(h), 4);                                         // 7 - 4 = 3 (5 at half), below 30% of 20 (6)
        h.assertTrue(p.isAlive() && p.getHealth() < 6, "The blow landed: " + p.getHealth());
        h.assertTrue(MistForm.untouchable(p) && WhiteMist.SOURCE.equals(MistForm.source(p)), "Below 30% they turn to white mist");
        h.assertTrue(WhiteMist.cooldownLeft(p) > 0, "And the wait starts");
        h.assertTrue(MistForm.ticksLeft(p) <= (int) Math.round(ChaosMistTuning.WHITE_MIST_SECONDS * 20), "For 3 s");
        h.succeed();
    }

    private static void notAbove(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-above");
        hit(h, p, plain(h), 5);                                         // 20 - 5 = 15, well above
        h.assertTrue(!MistForm.isMist(p) && WhiteMist.cooldownLeft(p) == 0, "Above 30% nothing happens");
        h.succeed();
    }

    private static void cooldown(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-cooldown");
        p.setHealth(7);
        hit(h, p, plain(h), 4);
        h.assertTrue(MistForm.isMist(p), "First time: mist");
        MistForm.leave(p);
        p.setHealth(7);
        hit(h, p, plain(h), 4);
        h.assertTrue(!MistForm.isMist(p), "Inside the 90 s wait: no mist");
        h.assertTrue(WhiteMist.cooldownTicks(p) == (int) Math.round(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS * 20), "Held: 90 s");

        ServerPlayer carried = bearer(h, Hold.INVENTORY, "mist-cool-dorm");
        h.assertTrue(WhiteMist.cooldownTicks(carried) == (int) Math.round(ChaosMistTuning.WHITE_MIST_COOLDOWN_SECONDS
                * ChaosMistTuning.WHITE_MIST_DORMANT_COOLDOWN_SCALE * 20), "Carried: twice as long");
        h.succeed();
    }

    private static void needsSphere(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.NONE, "mist-no-sphere");
        p.setHealth(7);
        hit(h, p, plain(h), 4);
        h.assertTrue(!MistForm.isMist(p) && !WhiteMist.ready(p), "Without the sphere there is no mist");

        ServerPlayer carried = bearer(h, Hold.INVENTORY, "mist-carried");
        carried.setHealth(7);
        hit(h, carried, plain(h), 4);
        h.assertTrue(MistForm.isMist(carried), "Carried (dormant) still turns to mist");
        h.succeed();
    }

    private static void triggers(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        Zombie z = zombie(h);
        h.assertTrue(WhiteMist.triggers(blow(h, z)), "A mob's blow sets it off");
        h.assertTrue(!WhiteMist.triggers(sl.damageSources().starve()), "Starving does not (the mist eats hunger)");
        h.assertTrue(!WhiteMist.triggers(sl.damageSources().genericKill()), "/kill does not");
        h.assertTrue(!WhiteMist.triggers(sl.damageSources().fellOutOfWorld()), "The void does not");
        h.succeed();
    }

    private static void lethalCaught(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-lethal");
        p.setHealth(4);
        hit(h, p, plain(h), 50);
        h.assertTrue(p.isAlive(), "A killing blow finds only mist");
        h.assertTrue(MistForm.untouchable(p), "They are white mist");
        h.assertTrue(WhiteMist.cooldownLeft(p) > 0, "And the wait starts");

        ServerPlayer again = bearer(h, Hold.HAND, "mist-lethal-2");
        Cooldowns.start(again, WhiteMist.COOLDOWN, 200);
        again.setHealth(4);
        hit(h, again, plain(h), 50);
        h.assertTrue(!again.isAlive() || again.getHealth() <= 0 || !MistForm.isMist(again), "Inside the wait nothing catches it");
        h.succeed();
    }

    private static void reformWithin(GameTestHelper h) {
        floor(h);
        ServerPlayer p = bearer(h, Hold.HAND, "mist-reform");
        p.setXRot(90);                                                   // looking straight down at the floor
        Vec3 start = p.position();
        MistForm.enter(p, 20, MistForm.Options.of("test_reform").reformWithin(4));
        MistForm.leave(p);
        double dx = p.getX() - start.x, dz = p.getZ() - start.z;
        h.assertTrue(dx * dx + dz * dz <= 4.5 * 4.5, "They reform within the radius: " + p.position() + " from " + start);
        h.assertTrue(!MistForm.isMist(p), "And are no longer mist");
        h.succeed();
    }

    private static void safest(GameTestHelper h) {
        floor(h);
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "mist-safest");
        Zombie z = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(-3, 1, 1));
        Vec3 center = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        Vec3 spot = SafeSpots.safest(p, sl, center, 4, List.of(z));
        h.assertTrue(spot != null, "There is a safe spot on the floor");
        h.assertTrue(spot.distanceToSqr(z.position()) > center.distanceToSqr(z.position()),
                "It is further from the zombie than the centre: " + spot);
        double dx = spot.x - center.x, dz = spot.z - center.z;
        h.assertTrue(dx * dx + dz * dz <= 4.01 * 4.01, "Within the radius");
        Vec3 none = SafeSpots.safest(p, sl, center, 4, List.of());
        h.assertTrue(none != null && none.distanceTo(center) < 1.5, "With no threats: the landing nearest the centre: " + none);
        h.succeed();
    }

    private static void vortexLook(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-vortex");
        ChaosMistWiring.connect();
        ChaosMistVortex.Hooks.mistOn.accept(p, 100);
        h.assertTrue(MistForm.isMist(p) && !MistForm.untouchable(p) && MistForm.has(p, MistForm.VORTEX),
                "The Vortex's hook gives the mist look, no shelter");
        ChaosMistVortex.Hooks.mistOff.accept(p);
        h.assertTrue(!MistForm.isMist(p), "And takes it off");
        h.succeed();
    }

    private static void hungerHook(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "mist-hunger");
        ChaosMistWiring.connect();
        h.assertTrue(!ChaosMistHunger.Hooks.inMist.test(p), "Not mist: no Hungry Mist");
        MistForm.enter(p, 100, MistForm.Options.of(MistForm.VORTEX).lookOnly());
        h.assertTrue(!ChaosMistHunger.Hooks.inMist.test(p), "The Vortex's mist look is not White Mist (the Vortex eats its own)");
        WhiteMist.turn(p);
        h.assertTrue(ChaosMistHunger.Hooks.inMist.test(p), "White Mist feeds the Hungry Mist");
        h.succeed();
    }

    // =========================
    // Uncertainty: the uncertain blow
    // =========================

    private static void uncertainNever(GameTestHelper h) {
        ServerPlayer p = uncertain(h, Hold.HAND, "unc-never");
        Zombie z = zombie(h);
        h.assertTrue(Uncertainty.ready(p), "Ready at first");
        Uncertainty.Outcome o = Uncertainty.decide(p, blow(h, z), 12, 0);
        h.assertTrue(o == Uncertainty.Outcome.NEVER_HAPPENED, "A low coin: it never happened: " + o);
        h.assertTrue(!Uncertainty.ready(p) && Uncertainty.cooldownLeft(p) > 0, "The minute is spent");
        h.assertTrue(Uncertainty.decide(p, blow(h, z), 12, 0) == null, "The next big blow inside the minute is not uncertain");
        h.succeed();
    }

    private static void uncertainLanded(GameTestHelper h) {
        ServerPlayer p = uncertain(h, Hold.HAND, "unc-landed");
        Zombie z = zombie(h);
        Uncertainty.Outcome o = Uncertainty.decide(p, blow(h, z), 12, .99);
        h.assertTrue(o == Uncertainty.Outcome.LANDED, "A high coin: it happened after all: " + o);
        h.assertTrue(!Uncertainty.ready(p), "The minute is spent either way");
        h.succeed();
    }

    private static void uncertainShift(GameTestHelper h) {
        ServerPlayer p = uncertain(h, Hold.HAND, "unc-shift");
        Zombie z = zombie(h);
        Uncertainty.Shift before = Uncertainty.Hooks.shift;
        Uncertainty.Hooks.shift = (player, source, amount) -> player == p;
        try {
            h.assertTrue(Uncertainty.decide(p, blow(h, z), 12, .99) == Uncertainty.Outcome.SHIFTED, "Hooks.shift may take a blow that happened");
        } finally {
            Uncertainty.Hooks.shift = before;
        }
        h.succeed();
    }

    private static void uncertainSmall(GameTestHelper h) {
        ServerPlayer p = uncertain(h, Hold.HAND, "unc-small");
        Zombie z = zombie(h);
        h.assertTrue(Uncertainty.decide(p, blow(h, z), 3, 0) == null, "A blow under half their health is not uncertain");
        h.assertTrue(Uncertainty.ready(p), "And does not spend the minute");
        p.setHealth(2);
        h.assertTrue(!Uncertainty.big(p, 1.5f), "A scratch below the floor is not big, even at low health");
        h.assertTrue(Uncertainty.big(p, 2f), "At the floor and half their health it is");
        h.succeed();
    }

    private static void uncertainDormant(GameTestHelper h) {
        ServerPlayer held = uncertain(h, Hold.HAND, "unc-held");
        ServerPlayer carried = uncertain(h, Hold.INVENTORY, "unc-carried");
        ServerPlayer none = uncertain(h, Hold.NONE, "unc-none");
        h.assertTrue(TestKit.near(Uncertainty.neverChance(held), ChaosMistTuning.UNCERTAIN_NEVER_CHANCE), "Held: the full coin");
        h.assertTrue(TestKit.near(Uncertainty.neverChance(carried), ChaosMistTuning.UNCERTAIN_NEVER_CHANCE * ChaosMistTuning.CARRIED_POWER),
                "Carried: times the dormant power");
        h.assertTrue(!Uncertainty.ready(none), "No sphere: no Uncertainty");
        h.assertTrue(TestKit.near(Uncertainty.arrowChance(carried), ChaosMistTuning.UNCERTAIN_ARROW_CHANCE * ChaosMistTuning.CARRIED_POWER),
                "Arrows too");
        h.succeed();
    }

    private static void uncertainRealBlow(GameTestHelper h) {
        ServerPlayer p = uncertain(h, Hold.HAND, "unc-real");
        // an explosion with no one behind it: a real hit to Uncertainty, untouched by the parts that judge mobs' blows
        DamageSource boom = h.getLevel().damageSources().explosion(null, null);
        List<Uncertainty.Outcome> seen = new ArrayList<>();
        Uncertainty.onOutcome((player, outcome, source, amount) -> {
            if (player == p) seen.add(outcome);
        });
        hit(h, p, boom, 12);                                            // 12 of 20: big enough
        h.assertTrue(seen.size() == 1, "A real big blow went through Uncertainty once: " + seen);
        if (seen.get(0) == Uncertainty.Outcome.NEVER_HAPPENED)
            h.assertTrue(TestKit.near(p.getHealth(), 20), "It never happened: no damage");
        else h.assertTrue(p.getHealth() < 20, "It happened: it landed");
        h.assertTrue(!Uncertainty.ready(p), "The minute is spent");
        h.succeed();
    }

    // =========================
    // Uncertainty: arrows
    // =========================

    private static void arrowTurn(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h, Hold.HAND, "unc-arrow");
        var made = EntityTypes.ARROW.create(sl, EntitySpawnReason.TRIGGERED);
        h.assertTrue(made instanceof AbstractArrow, "An arrow");
        AbstractArrow arrow = (AbstractArrow) made;
        Vec3 body = p.position().add(0, p.getBbHeight() * .5, 0);
        arrow.setPos(body.x + 3, body.y, body.z);
        arrow.setDeltaMovement(-1.5, 0, 0);                             // flying at them from the east
        sl.addFreshEntity(arrow);
        h.addCleanup(ok -> arrow.discard());
        h.assertTrue(Uncertainty.turnArrow(arrow, p), "It takes a new path");
        Vec3 out = arrow.position().subtract(body);
        h.assertTrue(out.dot(arrow.getDeltaMovement()) > 0, "It flies away from them, not through them again");
        h.assertTrue(p.getUUID().toString().equals(arrow.getPersistentData().getStringOr(Uncertainty.TURNED_FROM, "")),
                "Marked: it never hits them afterwards");
        h.assertTrue(arrow.getDeltaMovement().length() > 1.2, "At its old speed: " + arrow.getDeltaMovement().length());
        h.succeed();
    }

    // =========================
    // Downside 3: the crit fizzle
    // =========================

    private static void critRule(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "crit-rule");
        p.setOnGround(true);
        p.resetFallDistance();
        h.assertTrue(!CritFizzle.wouldCrit(p), "On the ground: no crit");
        h.assertTrue(TestKit.near(CritFizzle.fizzled(15f), 10f), "A fizzled crit of 15 is a normal 10");
        h.succeed();
    }

    private static void critFizzle(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "crit-fizzle");
        Zombie z = zombie(h);
        h.assertTrue(TestKit.near(CritFizzle.decide(p, z, 15, 0), 15), "No crit noted: nothing changes");
        CritFizzle.note(p, z);
        h.assertTrue(TestKit.near(CritFizzle.decide(p, z, 15, .5), 15), "A crit with a high roll lands whole");
        CritFizzle.note(p, z);
        h.assertTrue(TestKit.near(CritFizzle.decide(p, z, 15, 0), 10), "A crit with a low roll fizzles to normal damage");
        h.assertTrue(TestKit.near(CritFizzle.decide(p, z, 15, 0), 15), "The note is used up");

        ServerPlayer none = bearer(h, Hold.NONE, "crit-none");
        CritFizzle.note(none, z);
        h.assertTrue(TestKit.near(CritFizzle.decide(none, z, 15, 0), 15), "No sphere: crits never fizzle");
        ServerPlayer carried = bearer(h, Hold.INVENTORY, "crit-carried");
        CritFizzle.note(carried, z);
        h.assertTrue(TestKit.near(CritFizzle.decide(carried, z, 15, 0), 10), "Carried: the downside bites all the same");
        h.succeed();
    }

    private static void critSparesCreative(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, "crit-creative");
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(!CritFizzle.suffers(p), "Creative players are spared");
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(CritFizzle.suffers(p), "Survival players carrying it are not");
        h.succeed();
    }
}
