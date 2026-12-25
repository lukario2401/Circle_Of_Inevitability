package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdict;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPassives;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictPrying;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.CertainDamage;
import net.lukario.circleofinevitability.combat.Dodge;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Escapes;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.combat.HitForecast.Kind;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.FateThreads;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for part 2 of The Fate Spindle: SpindleThreads, Fate Prying, Fate Sensation and Danger Premonition, Read Ahead,
 * Fated Meeting, and the helpers made for them (combat/HitForecast, combat/Escapes). Run with -PonlyTests=fate_spindle.
 * Blows come from another player: what a mob deals to one depends on the difficulty. In a peaceful world no mob can hunt a player either,
 * so whatever needs that is asked only where it can (hunts). Test players have no tick of their own: what runs in it is called here.
 */
public final class SpindleSightGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("fate_spindle_threads_cap", () -> SpindleSightGameTests::threadsCap);
        FUNCTIONS.register("fate_spindle_threads_spend", () -> SpindleSightGameTests::threadsSpend);
        FUNCTIONS.register("fate_spindle_threads_gone", () -> SpindleSightGameTests::threadsGone);
        FUNCTIONS.register("fate_spindle_prying", () -> SpindleSightGameTests::prying);
        FUNCTIONS.register("fate_spindle_prying_beside_the_pathway", () -> SpindleSightGameTests::pryingBesideThePathway);
        FUNCTIONS.register("fate_spindle_sensation", () -> SpindleSightGameTests::sensation);
        FUNCTIONS.register("fate_spindle_premonition", () -> SpindleSightGameTests::premonition);
        FUNCTIONS.register("fate_spindle_one_warning", () -> SpindleSightGameTests::oneWarning);
        FUNCTIONS.register("fate_spindle_read_ahead", () -> SpindleSightGameTests::readAhead);
        FUNCTIONS.register("fate_spindle_read_ahead_not", () -> SpindleSightGameTests::readAheadNot);
        FUNCTIONS.register("fate_spindle_read_ahead_shot", () -> SpindleSightGameTests::readAheadShot);
        FUNCTIONS.register("fate_spindle_read_ahead_pathway", () -> SpindleSightGameTests::readAheadPathway);
        FUNCTIONS.register("fate_spindle_read_ahead_filed", () -> SpindleSightGameTests::readAheadFiled);
        FUNCTIONS.register("fate_spindle_read_ahead_dormant", () -> SpindleSightGameTests::readAheadDormant);
        FUNCTIONS.register("fate_spindle_meeting", () -> SpindleSightGameTests::meeting);
        FUNCTIONS.register("fate_spindle_meeting_afraid", () -> SpindleSightGameTests::meetingAfraid);
        FUNCTIONS.register("fate_spindle_meeting_who", () -> SpindleSightGameTests::meetingWho);
        FUNCTIONS.register("fate_spindle_meeting_resisted", () -> SpindleSightGameTests::meetingResisted);
        FUNCTIONS.register("fate_spindle_sight_ends", () -> SpindleSightGameTests::ends);
        FUNCTIONS.register("fate_spindle_hit_forecast", () -> SpindleSightGameTests::hitForecast);
        FUNCTIONS.register("fate_spindle_escapes", () -> SpindleSightGameTests::escapes);
    }
    private SpindleSightGameTests() {}

    private static final Uniqueness U = FateSpindle.UNIQUENESS;

    /** What onGathered told, by bearer. */
    private static final Map<UUID, Integer> GATHERED = new HashMap<>();
    private static boolean listening;

    // =========================
    // Set-up
    // =========================

    /** Unsealed, the Judge leads: the Gatherer's river would take threads of its own meanwhile, and wash over the tests next door. */
    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "spindle-sight");
        Turning.set(p, Turning.Lady.JUDGE, 0);                  // (sealed nobody does)
        h.addCleanup(ok -> Turning.ended(p));
        return p;
    }

    /** A bearer who is an Eternal Edict Beyonder of this Sequence. */
    private static ServerPlayer ofThePathway(GameTestHelper h, Hold hold, int mode, int sequence) {
        ServerPlayer p = bearer(h, hold, mode);
        SoulCore.setPathway(p, EternalEdict.PATHWAY);
        SoulCore.setSequence(p, sequence);
        return p;
    }

    private static ServerPlayer foe(GameTestHelper h) {
        return TestKit.player(h, "spindle-foe", new Vec3(1.5, 1, 2.2));
    }

    /** No Beyonder, with bare hands, two blocks before the bearer. */
    private static Mob husk(GameTestHelper h) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100, 100);
        BeyonderMobs.roll(husk);                                // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        husk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return husk;
    }

    /** It hunts this one. False in a world where it cannot. */
    private static boolean hunts(Mob mob, LivingEntity prey) {
        mob.setTarget(prey);
        return LoseTrack.isTargeting(mob, prey);
    }

    /** A blow that nothing keeps off. True when it got through. */
    private static boolean blow(ServerPlayer by, ServerPlayer victim, float amount) {
        victim.invulnerableTime = 0;
        float before = victim.getHealth();
        victim.hurtServer(victim.level(), by.damageSources().playerAttack(by), amount);
        return victim.getHealth() < before;
    }

    private static HitForecast.Blow coming(Kind kind, Entity source, int ticks, float damage) {
        return new HitForecast.Blow(kind, source, source.position(), ticks, damage);
    }

    private static void floor(GameTestHelper h) {
        for (int x = -2; x <= 4; x++)
            for (int z = -2; z <= 6; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
    }

    /** So many blocks south of the bearer. */
    private static void putAway(LivingEntity one, ServerPlayer from, double blocks) {
        one.setPos(from.getX(), from.getY(), from.getZ() + blocks);
    }

    // =========================
    // Threads
    // =========================

    /** 5 sealed, 9 unsealed, half of it asleep, nothing without it; the Pathway's own where that is more. */
    private static void threadsCap(GameTestHelper h) {
        h.assertTrue(SpindleThreads.capOf(1, false, true) == SpindleThreads.CAP_SEALED && SpindleThreads.capOf(1, true, true) == SpindleThreads.CAP_UNSEALED, "Awake");
        h.assertTrue(SpindleThreads.capOf(.5f, false, false) == 3 && SpindleThreads.capOf(.5f, true, false) == 5 && SpindleThreads.capOf(0, true, false) == 0, "Asleep half of it, rounded up");
        Mob husk = husk(h);
        ServerPlayer p = TestKit.player(h, "spindle-sight");
        h.assertTrue(SpindleThreads.gather(p, husk, 2) == 0, "Without the spindle there are none to gather");
        ItemStack spindle = UniquenessTestKit.give(p, U, Hold.HAND, FateSpindle.SEALED);
        h.assertTrue(SpindleThreads.gather(p, husk, 20) == SpindleThreads.CAP_SEALED && SpindleThreads.cap(p) == SpindleThreads.CAP_SEALED, "Sealed: " + SpindleThreads.count(p, husk));
        U.setMode(spindle, FateSpindle.UNSEALED);
        h.assertTrue(SpindleThreads.gather(p, husk, 20) == SpindleThreads.CAP_UNSEALED, "Unsealed: " + SpindleThreads.count(p, husk));
        ServerPlayer asleep = bearer(h, Hold.INVENTORY, FateSpindle.SEALED);
        h.assertTrue(SpindleThreads.gather(asleep, husk, 20) == 3, "Dormant: " + SpindleThreads.count(asleep, husk));
        ServerPlayer own = ofThePathway(h, Hold.HAND, FateSpindle.SEALED, 4);
        h.assertTrue(SpindleThreads.gather(own, husk, 20) == 7, "A Fatebender's own hold is more: " + SpindleThreads.count(own, husk));
        h.succeed();
    }

    /** Up to so many, or all of them or none; most threads first; and only a real gain is told. */
    private static void threadsSpend(GameTestHelper h) {
        if (!listening) {
            listening = true;
            SpindleThreads.onGathered((player, foe, gained) -> GATHERED.merge(player.getUUID(), gained, Integer::sum));
        }
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED);
        Mob husk = husk(h), other = husk(h);
        h.addCleanup(ok -> GATHERED.remove(p.getUUID()));
        SpindleThreads.gather(p, husk, 3);
        SpindleThreads.gather(p, other, 1);
        h.assertTrue(GATHERED.getOrDefault(p.getUUID(), 0) == 4, "Four gained: " + GATHERED.get(p.getUUID()));
        h.assertTrue(SpindleThreads.held(p).equals(List.of(husk, other)), "Most threads first");
        h.assertTrue(!SpindleThreads.spendAll(p, husk, 4) && SpindleThreads.count(p, husk) == 3, "Not enough: none is used");
        h.assertTrue(SpindleThreads.spendAll(p, husk, 2) && SpindleThreads.count(p, husk) == 1, "Two of three");
        h.assertTrue(SpindleThreads.spend(p, husk, 5) == 1 && SpindleThreads.count(p, husk) == 0, "No more than there are");
        SpindleThreads.gather(p, other, 20);
        h.assertTrue(GATHERED.get(p.getUUID()) == 8, "Four more until it is full: " + GATHERED.get(p.getUUID()));
        SpindleThreads.gather(p, other, 1);
        h.assertTrue(GATHERED.get(p.getUUID()) == 8, "A full hold gains nothing");
        h.succeed();
    }

    /** Gone, and only the Pathway still holds; sealed again, and what is past the cap is let go. */
    private static void threadsGone(GameTestHelper h) {
        Mob husk = husk(h);
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), own = ofThePathway(h, Hold.HAND, FateSpindle.UNSEALED, 7);
        SpindleThreads.gather(p, husk, 9);
        SpindleThreads.gather(own, husk, 9);
        U.setMode(p.getMainHandItem(), FateSpindle.SEALED);
        SpindleThreads.fit(p);
        h.assertTrue(SpindleThreads.count(p, husk) == SpindleThreads.CAP_SEALED, "Sealed: " + SpindleThreads.count(p, husk));
        for (ServerPlayer one : List.of(p, own)) {
            one.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            SpindleThreads.gone(one);
        }
        h.assertTrue(SpindleThreads.count(p, husk) == 0, "Nothing holds them any more");
        h.assertTrue(SpindleThreads.count(own, husk) == 5, "A Fate Pryer keeps what they can hold: " + SpindleThreads.count(own, husk));
        h.succeed();
    }

    // =========================
    // Fate Prying
    // =========================

    /** Whom each mob hunts, for so long; a thread of who is in view; nothing of what hides. */
    private static void prying(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED);
        ServerLevel sl = h.getLevel();
        Mob hunter = husk(h), prey = husk(h), cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2));
        hunts(hunter, prey);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, hunter.getEyePosition());
        double range = SpindleTuning.PRYING_RANGE;
        SpindleTuning.PRYING_RANGE = 3;                         // other tests have monsters next door
        try {
            h.assertTrue(SpindlePowers.castNow(p, "fate_prying") && SpindlePrying.left(p) == SpindleTuning.PRYING_SECONDS * 20, "It begins: " + SpindlePrying.left(p));
            h.assertTrue(SpindleThreads.count(p, hunter) == 1 && SpindleThreads.count(p, prey) == 1 && SpindleThreads.count(p, cow) == 0, "A thread of each enemy in view");
            SpindlePrying.Look look = SpindlePrying.look(p, sl);
            h.assertTrue(look.equals(new SpindlePrying.Look(1, 0, 1)), "One hunts, not the bearer: " + look);
            if (hunts(hunter, p)) {
                look = SpindlePrying.look(p, sl);
                h.assertTrue(look.equals(new SpindlePrying.Look(1, 1, 1)) && EntitySight.left(p, hunter) > 0, "It hunts the bearer, and is outlined: " + look);
            }
            Concealment.hide(hunter, 100);
            h.assertTrue(SpindlePrying.look(p, sl).hunting() == 0, "What hides does not show");
            ServerPlayer own = ofThePathway(h, Hold.HAND, FateSpindle.SEALED, 7);
            SpindlePrying.cast(own, sl);
            h.assertTrue(SpindlePrying.left(own) == SpindleTuning.PRYING_SECONDS * 30, "Half again as long for the Pathway: " + SpindlePrying.left(own));
        } finally {
            SpindleTuning.PRYING_RANGE = range;
        }
        SpindlePrying.ended(p);
        h.assertTrue(!SpindlePrying.isPrying(p), "Over at once when it leaves them");
        h.succeed();
    }

    /** While Pry Into Fate shows them everything, this one draws no second line. */
    private static void pryingBesideThePathway(GameTestHelper h) {
        ServerPlayer p = ofThePathway(h, Hold.HAND, FateSpindle.SEALED, 7);
        Mob hunter = husk(h), prey = husk(h);
        hunts(hunter, prey);
        double range = SpindleTuning.PRYING_RANGE;
        SpindleTuning.PRYING_RANGE = 3;
        try {
            Timers.start(p, "blade_of_fate_pry", 100);
            h.assertTrue(EternalEdictPrying.isPrying(p), "The Pathway's own runs");
            SpindlePrying.Look look = SpindlePrying.look(p, h.getLevel());
            h.assertTrue(look.hunting() == 1 && look.lines() == 0, "Seen, but not drawn twice: " + look);
            Timers.clear(p, "blade_of_fate_pry");
            h.assertTrue(SpindlePrying.look(p, h.getLevel()).lines() == 1, "Then it takes over");
        } finally {
            SpindleTuning.PRYING_RANGE = range;
        }
        h.succeed();
    }

    // =========================
    // Fate Sensation, Danger Premonition
    // =========================

    /** Only a big hit, only when it is near, the hardest first, and never twice for one. */
    private static void sensation(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED), archer = foe(h);
        Mob one = husk(h), two = husk(h);
        HitForecast.Blow big = coming(Kind.STRIKE, one, 10, 8), bigger = coming(Kind.CAST, two, 10, 12);
        h.assertTrue(SpindleSenses.warn(p, List.of(coming(Kind.STRIKE, one, 10, 4)), 1) == null, "A fifth of their health is no big hit");
        h.assertTrue(SpindleSenses.warn(p, List.of(coming(Kind.STRIKE, one, 30, 8)), 1) == null, "Not yet");
        h.assertTrue(SpindleSenses.warn(p, List.of(coming(Kind.STRIKE, one, 15, 8)), .5f) == null, "Dormant it says so later");
        h.assertTrue(SpindleSenses.warn(p, List.of(big, bigger), 1) == bigger, "The hardest first");
        h.assertTrue(SpindleSenses.warn(p, List.of(big), 1) == null, "Not two at once");
        h.runAfterDelay(SpindleTuning.SENSATION_ANY + 1, () -> {
            h.assertTrue(SpindleSenses.warn(p, List.of(bigger), 1) == null, "Not again of the same one");
            h.assertTrue(SpindleSenses.warn(p, List.of(big, bigger), 1) == big, "The other one now");
            p.setHealth(8);
            h.runAfterDelay(SpindleTuning.SENSATION_ANY + 1, () -> {
                h.assertTrue(SpindleSenses.warn(p, List.of(coming(Kind.AIMED, archer, 10, 3)), 1) != null, "Hurt, a small one is a big one");
                var arrow = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
                h.addCleanup(ok -> arrow.discard());
                arrow.setNoGravity(true);
                arrow.setOwner(archer);
                h.runAfterDelay(SpindleTuning.SENSATION_ANY + 1, () -> {
                    h.assertTrue(SpindleSenses.warn(p, List.of(coming(Kind.SHOT, arrow, 3, 3)), 1) == null, "The bow and its arrow are one danger");
                    h.succeed();
                });
            });
        });
    }

    /** What is aimed at them glows, and again only when it goes out; half as far from the bag. */
    private static void premonition(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED), asleep = bearer(h, Hold.INVENTORY, FateSpindle.SEALED);
        Mob near = husk(h), far = husk(h), runs = husk(h);
        putAway(far, p, SpindleTuning.SENSES_RANGE * .7);
        List<HitForecast.Blow> all = List.of(coming(Kind.AIMED, near, 10, 3), coming(Kind.CAST, far, 10, 3), coming(Kind.STRIKE, runs, 10, 3));
        h.assertTrue(SpindleSenses.glow(p, all, 1).equals(List.of(near, far)), "Both that aim, not the one with bare hands");
        h.assertTrue(EntitySight.left(p, near) == SpindleTuning.PREMONITION_SHOWN && EntitySight.left(p, runs) == 0, "They glow for them");
        h.assertTrue(SpindleSenses.glow(p, all, 1).isEmpty(), "Lit already");
        h.assertTrue(SpindleSenses.glow(asleep, all, .5f).equals(List.of(near)), "Dormant, only the near one");
        putAway(far, p, 2);                                     // back to its own test
        h.runAfterDelay(SpindleTuning.PREMONITION_SHOWN - 3, () -> {
            h.assertTrue(SpindleSenses.glow(p, all, 1).equals(List.of(near, far)), "Going out: lit again");
            EntitySight.show(p, near, 200);
            EntitySight.extend(p, near, 20);
            h.assertTrue(EntitySight.left(p, near) == 200, "A longer glow of another power is never cut short: " + EntitySight.left(p, near));
            EntitySight.clear(p);
            EntitySight.clear(asleep);
            h.succeed();
        });
    }

    /** A Fate Pryer has a premonition of their own: whoever speaks first, the other keeps quiet, and the glow is added. */
    private static void oneWarning(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer first = ofThePathway(h, Hold.HAND, FateSpindle.SEALED, 7), second = ofThePathway(h, Hold.HAND, FateSpindle.SEALED, 7), none = bearer(h, Hold.HAND, FateSpindle.SEALED);
        h.assertTrue(EternalEdictPassives.hasPremonition(first) && !EternalEdictPassives.hasPremonition(none), "Only the Pathway's have one");
        var creeper = TestKit.dummy(h, EntityTypes.CREEPER, new BlockPos(1, 1, 2));
        creeper.setSwellDir(1);
        List<HitForecast.Blow> blast = HitForecast.coming(first, sl, 4, 40);
        h.assertTrue(blast.stream().anyMatch(b -> b.kind() == Kind.BURST && b.source() == creeper && b.share(first) >= SpindleTuning.SENSATION_BIG), "A big one: " + blast);
        blast = List.of(coming(Kind.BURST, creeper, 10, 30));

        tickOfThePathway(first);
        h.assertTrue(EternalEdictPassives.hasFelt(first, creeper), "Theirs has told them");
        h.assertTrue(SpindleSenses.warn(first, blast, 1.5f) == null, "So the spindle does not");
        h.assertTrue(SpindleSenses.glow(first, blast, 1.5f).equals(List.of(creeper)), "But it glows");

        h.assertTrue(SpindleSenses.warn(second, blast, 1.5f) != null, "Told by the spindle first");
        tickOfThePathway(second);
        h.assertTrue(!EternalEdictPassives.hasFelt(second, creeper), "Then theirs keeps quiet");

        h.assertTrue(SpindleSenses.warn(none, blast, 1) != null, "Everyone else hears it from the spindle");
        for (ServerPlayer one : List.of(first, second, none)) EntitySight.clear(one);
        creeper.discard();
        h.succeed();
    }

    /** What the Pathway does for them every tick (a test player has none of its own). */
    private static void tickOfThePathway(ServerPlayer p) {
        p.tickCount = 0;                                        // its premonition looks every fourth
        EternalEdict.EternalEdictEvents.onEternalEdictTick(new TickEvent.PlayerTickEvent.Post(p));
    }

    // =========================
    // Read Ahead
    // =========================

    /** One thread for one blow, and then it waits. */
    private static void readAhead(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), foe = foe(h);
        h.assertTrue(blow(foe, p, 2), "No thread, no miss");
        SpindleThreads.gather(p, foe, 3);
        h.assertTrue(!blow(foe, p, 2) && SpindleThreads.count(p, foe) == 2, "It misses, and a thread is used: " + SpindleThreads.count(p, foe));
        h.assertTrue(SpindleFoes.inFight(p), "It was a blow all the same");
        h.assertTrue(blow(foe, p, 2) && SpindleThreads.count(p, foe) == 2, "The next one lands and costs none");
        h.runAfterDelay(SpindleTuning.READ_AHEAD_EVERY + 1, () -> {
            h.assertTrue(!blow(foe, p, 2) && SpindleThreads.count(p, foe) == 1, "Read again after its wait: " + SpindleThreads.count(p, foe));
            h.succeed();
        });
    }

    /** Sealed, certain, piercing, an echo, or stopped by something else: no thread is spent on it. */
    private static void readAheadNot(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED), foe = foe(h);
        SpindleThreads.gather(p, foe, 3);
        h.assertTrue(blow(foe, p, 1), "Sealed it reads nothing");
        U.setMode(p.getMainHandItem(), FateSpindle.UNSEALED);
        float before = p.getHealth();
        Spells.strikeThrough(foe, p, 1);
        h.assertTrue(p.getHealth() < before, "What pierces everything lands");
        before = p.getHealth();
        CertainDamage.strike(foe, p, 1, null);
        h.assertTrue(p.getHealth() < before, "So does what is certain");
        boolean[] echo = {false};
        PassedOn.run(() -> echo[0] = blow(foe, p, 1));
        h.assertTrue(echo[0], "An echo is no blow");
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), foe.damageSources().playerAttack(foe), 0);
        Concealment.hide(p, 40);
        h.assertTrue(!blow(foe, p, 1), "Nobody hits what is hidden");
        Concealment.reveal(p);
        h.assertTrue(SpindleThreads.count(p, foe) == 3 && SpindleReadAhead.waits(p) == 0, "None of it cost a thread: " + SpindleThreads.count(p, foe));
        h.assertTrue(!blow(foe, p, 1) && SpindleThreads.count(p, foe) == 2, "A plain blow does");
        h.succeed();
    }

    /** A shot that was read touches them again on its way, for nothing. */
    private static void readAheadShot(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), foe = foe(h);
        SpindleThreads.gather(p, foe, 3);
        var arrow = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        h.addCleanup(ok -> arrow.discard());
        arrow.setOwner(foe);
        float before = p.getHealth();
        for (int i = 0; i < 3; i++) {
            p.invulnerableTime = 0;
            p.hurtServer(p.level(), foe.damageSources().arrow(arrow, foe), 4);
        }
        h.assertTrue(p.getHealth() == before && SpindleThreads.count(p, foe) == 2 && Dodge.dodged(p, arrow), "Read once: " + SpindleThreads.count(p, foe));
        h.succeed();
    }

    /** The Pathway's own Read Ahead answers while it runs: one blow, one thread. */
    private static void readAheadPathway(GameTestHelper h) {
        ServerPlayer p = ofThePathway(h, Hold.HAND, FateSpindle.UNSEALED, 7), foe = foe(h);
        FateThreads.gather(p, foe, 4);
        Timers.start(p, "blade_of_fate_ahead", 100);
        h.assertTrue(EternalEdictPrying.isReadingAhead(p), "Theirs runs");
        h.assertTrue(!blow(foe, p, 1) && FateThreads.count(p, foe) == 3 && SpindleReadAhead.waits(p) == 0, "Theirs took it, for one thread: " + FateThreads.count(p, foe));
        Timers.clear(p, "blade_of_fate_ahead");
        h.assertTrue(!blow(foe, p, 1) && FateThreads.count(p, foe) == 2 && SpindleReadAhead.waits(p) > 0, "Then the spindle's: " + FateThreads.count(p, foe));
        h.succeed();
    }

    /** A blow that would be held back is judged when it is struck, never when it lands. */
    private static void readAheadFiled(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), foe = foe(h);
        SpindleThreads.gather(p, foe, 3);
        FiledDamage filing = FiledDamage.over(p).lasts(200).due(SpindleTuning.READ_AHEAD_EVERY + 10).start();
        h.addCleanup(ok -> filing.drop());
        blow(foe, p, 2);
        h.assertTrue(FiledDamage.waiting(p).isEmpty() && SpindleThreads.count(p, foe) == 2, "Read as it was struck: nothing to file");
        p.invulnerableTime = 0;
        blow(foe, p, 2);
        float before = p.getHealth();
        h.assertTrue(FiledDamage.waiting(p).size() == 1 && SpindleThreads.count(p, foe) == 2, "Not read: filed");
        h.runAfterDelay(SpindleTuning.READ_AHEAD_EVERY + 15, () -> {
            h.assertTrue(p.getHealth() < before && SpindleReadAhead.waits(p) == 0 && SpindleThreads.count(p, foe) == 2, "It lands, though a thread was there for it: " + SpindleThreads.count(p, foe));
            h.succeed();
        });
    }

    private static void readAheadDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, FateSpindle.UNSEALED), foe = foe(h);
        SpindleThreads.gather(p, foe, 2);
        h.assertTrue(!blow(foe, p, 2) && SpindleReadAhead.waits(p) == SpindleTuning.READ_AHEAD_EVERY * 2, "It works, and waits twice as long: " + SpindleReadAhead.waits(p));
        h.succeed();
    }

    // =========================
    // Fated Meeting
    // =========================

    /** It was here, it is gone, it is back: held, for one thread, and not again at once. */
    private static void meeting(GameTestHelper h) {
        TestKit.room(h);
        floor(h);
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED);
        Mob husk = husk(h);
        SpindleThreads.gather(p, husk, 3);
        SpindleFoes.fought(p);
        h.assertTrue(SpindleMeeting.look(p) == null, "It stands before them");
        h.runAfterDelay(20, () -> {
            putAway(husk, p, 15);
            h.assertTrue(SpindleMeeting.look(p) == husk, "It vanished, and is brought back");
            h.assertTrue(husk.distanceTo(p) < 7 && SpindleThreads.count(p, husk) == 2, "Before them, for one thread: " + husk.distanceTo(p) + ", " + SpindleThreads.count(p, husk));
            h.assertTrue(Root.has(husk, RootRestriction.MOVE) && Root.has(husk, RootRestriction.TELEPORT), "And held");
            h.assertTrue(SpindleMeeting.look(p) == null && SpindleMeeting.waits(p, husk), "Now it is left alone for a while");
            h.runAfterDelay(20, () -> {
                SpindleMeeting.look(p);
                h.runAfterDelay(20, () -> {
                    putAway(husk, p, 15);
                    h.assertTrue(SpindleMeeting.look(p) == null && SpindleThreads.count(p, husk) == 2, "Too soon to be brought again");
                    h.succeed();
                });
            });
        });
    }

    /** Fear drives it off: it need not get far. Without the spindle in the hand nobody is brought, nor to one who hides. */
    private static void meetingAfraid(GameTestHelper h) {
        TestKit.room(h);
        floor(h);
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), asleep = bearer(h, Hold.INVENTORY, FateSpindle.UNSEALED), hides = bearer(h, Hold.HAND, FateSpindle.UNSEALED);
        Mob husk = husk(h);
        for (ServerPlayer one : List.of(p, asleep, hides)) SpindleThreads.gather(one, husk, 2);
        Fear.apply(husk, p, 200);
        SpindleFoes.fought(hides);
        for (ServerPlayer one : List.of(p, asleep, hides)) SpindleMeeting.look(one);
        Unnoticed.hide(hides, 100);
        h.runAfterDelay(20, () -> {
            putAway(husk, p, Escapes.AFRAID_FROM + 2);
            h.assertTrue(SpindleMeeting.look(asleep) == null, "Dormant it does nothing");
            h.assertTrue(SpindleMeeting.look(hides) == null && SpindleThreads.count(hides, husk) == 2, "It has lost one who walks away unseen, and does not flee from them");
            h.assertTrue(SpindleMeeting.look(p) == husk && husk.distanceTo(p) < 7, "Brought back: " + husk.distanceTo(p));
            h.succeed();
        });
    }

    /** No boss, no friend, nobody that is held, nobody who is no enemy. */
    private static void meetingWho(GameTestHelper h) {
        TestKit.room(h);
        floor(h);
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), friend = foe(h), stranger = foe(h);
        Mob husk = husk(h), boss = husk(h);
        TestKit.health(boss, Spells.BOSS_HEALTH * 3, Spells.BOSS_HEALTH * 3);
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1));
        Friends.add(p, friend.getUUID(), "friend", false);
        h.assertTrue(SpindleMeeting.canBring(p, husk) && SpindleMeeting.canBring(p, stranger), "A monster, and a player who is no friend");
        h.assertTrue(!SpindleMeeting.canBring(p, boss) && !SpindleMeeting.canBring(p, friend) && !SpindleMeeting.canBring(p, cow), "No boss, no friend, no cow");
        Root.apply(husk, 100, RootRestriction.TELEPORT);
        h.assertTrue(!SpindleMeeting.canBring(p, husk), "Something holds it");
        SpindleThreads.gather(p, boss, 3);
        SpindleThreads.gather(p, friend, 2);
        SpindleFoes.fought(p);
        SpindleMeeting.look(p);
        h.runAfterDelay(20, () -> {
            putAway(boss, p, 15);
            putAway(friend, p, 15);
            h.assertTrue(SpindleMeeting.look(p) == null && boss.distanceTo(p) > 14 && friend.distanceTo(p) > 14, "They stay where they are");
            h.assertTrue(SpindleThreads.count(p, boss) == 3 && SpindleThreads.count(p, friend) == 2, "For nothing");
            h.succeed();
        });
    }

    /** A stronger Sequence, or a player, may tear loose: no thread, but the wait. */
    private static void meetingResisted(GameTestHelper h) {
        TestKit.room(h);
        floor(h);
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.UNSEALED), foe = foe(h);
        Mob plain = husk(h), strong = husk(h);
        BeyonderMobs.make(strong, EternalEdict.PATHWAY, 5);
        h.assertTrue(SpindleMeeting.chance(p, plain) == 1 && SpindleMeeting.chance(p, strong) < 1, "Only the stronger may resist: " + SpindleMeeting.chance(p, strong));
        h.assertTrue(TestKit.near(SpindleMeeting.chance(p, foe), SpindleTuning.MEETING_PLAYER), "A player of the same standing: " + SpindleMeeting.chance(p, foe));
        SpindleThreads.gather(p, foe, 2);
        h.assertTrue(!SpindleMeeting.bring(p, foe, .99) && SpindleThreads.count(p, foe) == 2 && SpindleMeeting.waits(p, foe), "Torn loose");
        h.assertTrue(SpindleMeeting.bring(p, plain, .99) && Root.has(plain, RootRestriction.MOVE), "A plain husk comes");
        h.succeed();
    }

    // =========================
    // Ends
    // =========================

    /** Put away: no thread, no sight, nothing left running. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, FateSpindle.SEALED);
        Mob husk = husk(h);
        FateSpindle.watch(p);
        SpindlePrying.cast(p, h.getLevel());
        SpindleThreads.gather(p, husk, 3);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        FateSpindle.watch(p);
        h.assertTrue(!SpindlePrying.isPrying(p) && SpindleThreads.count(p, husk) == 0, "It left them, and took everything along");
        h.succeed();
    }

    // =========================
    // The helpers
    // =========================

    /** What comes, how soon and how hard: a shot, a drawn bow, armour in between, a blast. */
    private static void hitForecast(GameTestHelper h) {
        TestKit.room(h);
        ServerLevel sl = h.getLevel();
        ServerPlayer p = TestKit.player(h, "spindle-sight"), archer = foe(h);
        Vec3 body = p.getBoundingBox().getCenter();
        var arrow = h.spawn(EntityTypes.ARROW, new BlockPos(1, 2, 1));
        h.addCleanup(ok -> arrow.discard());
        arrow.setNoGravity(true);
        arrow.setOwner(archer);
        arrow.setPos(body.add(0, 0, 6));
        arrow.setDeltaMovement(0, 0, -3);
        HitForecast.Blow shot = find(HitForecast.coming(p, sl, 24, 20), arrow);
        h.assertTrue(shot != null && shot.kind() == Kind.SHOT && shot.ticks() == 2 && shot.by() == archer, "The arrow: " + shot);
        h.assertTrue(TestKit.near(shot.damage(), 6, .01) && TestKit.near(shot.share(p), .3, .01), "Twice its speed: " + shot.damage());
        p.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float armoured = HitForecast.damage(Kind.SHOT, arrow, p, sl);
        h.assertTrue(armoured > 0 && armoured < 3, "Armour takes most of it: " + armoured);
        p.getAttribute(Attributes.ARMOR).setBaseValue(0);
        arrow.setDeltaMovement(0, 0, 3);
        h.assertTrue(find(HitForecast.coming(p, sl, 24, 20), arrow) == null, "It flies away: nothing comes");

        archer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
        archer.lookAt(EntityAnchorArgument.Anchor.EYES, body);
        archer.startUsingItem(InteractionHand.MAIN_HAND);
        HitForecast.Blow aimed = find(HitForecast.coming(p, sl, 24, 20), archer);
        h.assertTrue(aimed != null && aimed.kind() == Kind.AIMED && aimed.damage() > 0, "A bow drawn at them: " + aimed);
        archer.stopUsingItem();
        h.assertTrue(find(HitForecast.coming(p, sl, 24, 20), archer) == null, "Lowered again");

        h.assertTrue(TestKit.near(HitForecast.blast(3, 0, true), 43) && HitForecast.blast(3, 6, true) == 0 && HitForecast.blast(3, 2, false) < HitForecast.blast(3, 2, true),
                "A blast: 43 in the middle, nothing at its edge, less behind a wall");
        Mob husk = husk(h);
        if (hunts(husk, p)) {
            HitForecast.Blow strike = find(HitForecast.coming(p, sl, 24, 20), husk);
            h.assertTrue(strike != null && strike.kind() == Kind.STRIKE, "It hunts them and is near enough: " + strike);
            Root.apply(husk, 40, RootRestriction.ATTACK);
            h.assertTrue(find(HitForecast.coming(p, sl, 24, 20), husk) == null, "It cannot strike now");
        }
        h.succeed();
    }

    private static HitForecast.Blow find(List<HitForecast.Blow> all, Entity source) {
        return all.stream().filter(blow -> blow.source() == source).findFirst().orElse(null);
    }

    /** Runs, vanishes, comes back; and who was never in the fight does not flee from it. */
    private static void escapes(GameTestHelper h) {
        TestKit.room(h);
        Escapes watch = new Escapes(6, 10, 64);
        ServerPlayer p = TestKit.player(h, "spindle-sight"), runner = foe(h);
        Mob gone = husk(h), passer = husk(h), thrown = husk(h);
        for (Mob one : List.of(gone, passer, thrown)) one.setNoGravity(true);
        h.assertTrue(watch.see(p, runner, true) == Escapes.How.NO && watch.see(p, gone, true) == Escapes.How.NO && watch.see(p, passer, false) == Escapes.How.NO, "All are close");
        watch.see(p, thrown, true);
        h.runAfterDelay(20, () -> {
            putAway(runner, p, 8);
            putAway(gone, p, 14);
            putAway(passer, p, 14);
            h.assertTrue(watch.see(p, runner, true) == Escapes.How.NO, "Not far enough yet");
            h.assertTrue(watch.see(p, gone, true) == Escapes.How.VANISHED, "Nobody walks that far in a second");
            h.assertTrue(watch.see(p, passer, true) == Escapes.How.NO, "It was never in the fight");
            putAway(thrown, p, 14);
            if (hunts(thrown, p)) h.assertTrue(watch.see(p, thrown, true) == Escapes.How.NO, "Thrown that far it still hunts them");
            h.runAfterDelay(20, () -> {
                putAway(runner, p, 13);
                h.assertTrue(watch.see(p, runner, true) == Escapes.How.RUNS, "Walked off");
                h.assertTrue(watch.see(p, gone, true) == Escapes.How.VANISHED, "Still gone");
                h.runAfterDelay(20, () -> {
                    putAway(gone, p, 11);
                    putAway(runner, p, 9);
                    h.assertTrue(watch.see(p, gone, true) == Escapes.How.NO && watch.see(p, runner, true) == Escapes.How.NO, "Both are on their way back");
                    watch.forget(p);
                    h.succeed();
                });
            });
        });
    }
}
