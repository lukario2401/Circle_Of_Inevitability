package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.KillMemory;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Part 7 of The Last Hourglass: Outbreak, Collapse, Hollow Leader and Sand Husks. The disease and the Hours are stood in
 * for, for each test's own player (Plague), so nothing waits for a real case or for Noon; outbreak_real_sand asks the real
 * Living Sand. Each pack is of a kind of its own, so tests that run side by side never share one.
 * Run with -PonlyTests=last_hourglass.
 */
public final class HourglassHusksGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_outbreak_four", () -> HourglassHusksGameTests::outbreakFour);
        FUNCTIONS.register("last_hourglass_outbreak_dormant", () -> HourglassHusksGameTests::outbreakDormant);
        FUNCTIONS.register("last_hourglass_outbreak_real_sand", () -> HourglassHusksGameTests::outbreakRealSand);
        FUNCTIONS.register("last_hourglass_collapse_leader", () -> HourglassHusksGameTests::collapseLeader);
        FUNCTIONS.register("last_hourglass_collapse_not", () -> HourglassHusksGameTests::collapseNot);
        FUNCTIONS.register("last_hourglass_collapse_dormant", () -> HourglassHusksGameTests::collapseDormant);
        FUNCTIONS.register("last_hourglass_hollow_leader", () -> HourglassHusksGameTests::hollowLeader);
        FUNCTIONS.register("last_hourglass_hollow_never", () -> HourglassHusksGameTests::hollowNever);
        FUNCTIONS.register("last_hourglass_hollow_dormant", () -> HourglassHusksGameTests::hollowDormant);
        FUNCTIONS.register("last_hourglass_hollow_now_and_then", () -> HourglassHusksGameTests::hollowNowAndThen);
        FUNCTIONS.register("last_hourglass_husk_rises", () -> HourglassHusksGameTests::huskRises);
        FUNCTIONS.register("last_hourglass_husk_most", () -> HourglassHusksGameTests::huskMost);
        FUNCTIONS.register("last_hourglass_husk_never", () -> HourglassHusksGameTests::huskNever);
        FUNCTIONS.register("last_hourglass_husk_dormant", () -> HourglassHusksGameTests::huskDormant);
        FUNCTIONS.register("last_hourglass_husk_ends", () -> HourglassHusksGameTests::huskEnds);
        FUNCTIONS.register("last_hourglass_plague_gap", () -> HourglassHusksGameTests::plagueGap);
    }
    private HourglassHusksGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    /** A little after a husk would have risen. */
    private static final int RISEN = HourglassTuning.HUSK_RISES_AFTER + 6;

    // =========================
    // Set-up
    // =========================

    /** The disease and the Hours of one player, as the test says. */
    private static final class Plague implements HourglassPlague.StandIn {
        final Set<LivingEntity> sick = new HashSet<>(), crisis = new HashSet<>();
        boolean noon = true;

        @Override public boolean isSick(LivingEntity e) { return sick.contains(e); }
        @Override public boolean infect(LivingEntity e) { return sick.add(e); }
        @Override public boolean toCrisis(LivingEntity e) { return sick.contains(e) && crisis.add(e); }
        @Override public boolean isNoon() { return noon; }
    }

    private static Plague plague(GameTestHelper h, ServerPlayer p) {
        Plague plague = new Plague();
        HourglassPlague.standIn(p, plague);
        h.addCleanup(ok -> HourglassPlague.standIn(p, null));
        return plague;
    }

    /** Holds it in this mode, and is known to (LastHourglass.watch, as a second of carrying it does). */
    private static ServerPlayer holder(GameTestHelper h, int mode, String name) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, mode, name);
        LastHourglass.watch(p);
        return p;
    }

    /** Has it in the bag, not in hand. */
    private static ServerPlayer carrier(GameTestHelper h, int mode, String name) {
        ServerPlayer p = TestKit.player(h, name);
        ItemStack stack = new ItemStack(U.item());
        if (mode != LastHourglass.SEALED) U.setMode(stack, mode);
        p.getInventory().setItem(20, stack);
        LastHourglass.watch(p);
        return p;
    }

    /** 'count' of a kind round the player. The first has the most health, so it leads. */
    private static List<Mob> pack(GameTestHelper h, EntityType<? extends Mob> type, int count) {
        List<Mob> pack = new ArrayList<>();
        for (int i = 0; i < count; i++)
            pack.add(TestKit.dummy(h, type, new BlockPos(i % 3, 1, 1 + i / 3 % 2), i == 0 ? 60f : 20f, i == 0 ? 60f : 20f));
        return pack;
    }

    private static void killedBy(ServerPlayer killer, LivingEntity victim) {
        ServerLevel sl = killer.level();
        victim.hurtServer(sl, sl.damageSources().playerAttack(killer), 10000f);
    }

    private static boolean noneTurned(List<Mob> pack) {
        return pack.stream().noneMatch(Taunt::isTaunted);
    }

    /** One dies of nothing in particular, and lies there for whoever wants it. */
    private static Mob dead(GameTestHelper h, EntityType<? extends Mob> type) {
        Mob mob = TestKit.dummy(h, type, new BlockPos(1, 1, 2), 20f, 20f);
        mob.kill(h.getLevel());
        return mob;
    }

    /** The holder's husks, held still so that they fight nobody in the test next door. */
    private static List<Mob> husks(ServerPlayer p) {
        List<Mob> husks = SandHusks.of(p);
        for (Mob husk : husks) husk.setNoAi(true);
        return husks;
    }

    // =========================
    // Outbreak
    // =========================

    /** Not at three; at four all of them, once; then it rests, and with all in Crisis it keeps for later. */
    private static void outbreakFour(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED, "glass-outbreak");
        Plague plague = plague(h, p);
        List<Mob> foes = pack(h, EntityTypes.ZOMBIE, 5);
        plague.sick.addAll(foes.subList(0, 3));
        h.assertTrue(!Outbreak.tryNow(p) && plague.crisis.isEmpty(), "Three sick: nothing");
        plague.sick.add(foes.get(3));
        h.assertTrue(Outbreak.tryNow(p), "Four sick: it breaks out");
        h.assertTrue(plague.crisis.size() == 4 && !plague.crisis.contains(foes.get(4)), "All four are in Crisis, the healthy one is not");
        h.assertTrue(Timers.left(p, Outbreak.READY_AT) == HourglassTuning.OUTBREAK_EVERY_SECONDS * 20, "Every 30 s");
        plague.crisis.clear();
        h.assertTrue(!Outbreak.tryNow(p), "Not again so soon");
        Timers.clear(p, Outbreak.READY_AT);
        plague.crisis.addAll(plague.sick);
        h.assertTrue(!Outbreak.tryNow(p) && !Timers.active(p, Outbreak.READY_AT), "All in Crisis already: it is not spent on them");

        ServerPlayer none = TestKit.player(h, "glass-none");
        Plague theirs = plague(h, none);
        theirs.sick.addAll(foes);
        h.assertTrue(!Outbreak.tryNow(none), "Without the hourglass: nothing");
        h.succeed();
    }

    /** Dormant it breaks out half as often. A sick cow is nobody's enemy and does not count. */
    private static void outbreakDormant(GameTestHelper h) {
        ServerPlayer p = carrier(h, LastHourglass.SEALED, "glass-outdorm");
        Plague plague = plague(h, p);
        plague.sick.addAll(pack(h, EntityTypes.ZOMBIE, 3));
        plague.sick.add(TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2)));
        h.assertTrue(!Outbreak.tryNow(p), "Three enemies and a cow: nothing");
        plague.sick.add(TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(2, 1, 2)));
        h.assertTrue(Outbreak.tryNow(p) && plague.crisis.size() == 4, "Four enemies: it breaks out");
        h.assertTrue(Timers.left(p, Outbreak.READY_AT) == HourglassTuning.OUTBREAK_EVERY_SECONDS * 40, "Every 60 s");
        h.succeed();
    }

    /** With the real disease (part 2). */
    private static void outbreakRealSand(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED, "glass-realsand");
        List<Mob> foes = pack(h, EntityTypes.HUSK, 4);
        for (Mob foe : foes) h.assertTrue(LivingSand.infect(p, foe) && LivingSand.isSick(p, foe), "Living Sand takes it");
        h.assertTrue(Outbreak.tryNow(p), "Four sick: it breaks out");
        for (Mob foe : foes) h.assertTrue(!LivingSand.toCrisis(p, foe), "It is in Crisis already");
        h.succeed();
    }

    // =========================
    // Collapse
    // =========================

    /** The holder kills the leader of a sick pack: the rest go for each other, never for the holder. */
    private static void collapseLeader(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED, "glass-collapse");
        Plague plague = plague(h, p);
        List<Mob> pack = pack(h, EntityTypes.BOGGED, 5);
        List<Mob> rest = pack.subList(1, 5);
        plague.sick.add(rest.get(0));
        plague.sick.add(rest.get(1));                                   // two of the four that are left: half
        killedBy(p, pack.get(0));
        h.assertTrue(!pack.get(0).isAlive(), "The leader is dead");
        for (Mob one : rest) {
            LivingEntity at = Taunt.targetOf(one);
            h.assertTrue(Taunt.isTaunted(one) && at != one && at instanceof Mob mob && rest.contains(mob), "Each goes for another of the pack");
            h.assertTrue(Taunt.ticksLeft(one) == HourglassTuning.COLLAPSE_SECONDS * 20, "For 15 s");
        }
        h.succeed();
    }

    /** Not when too few are sick, not when it was no leader, not when somebody else killed it. */
    private static void collapseNot(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED, "glass-collnot");
        Plague plague = plague(h, p);
        List<Mob> healthy = pack(h, EntityTypes.STRAY, 5);
        plague.sick.add(healthy.get(1));                                // one of four
        killedBy(p, healthy.get(0));
        h.assertTrue(noneTurned(healthy.subList(1, 5)), "One sick of four: the pack holds");

        List<Mob> sick = pack(h, EntityTypes.CAVE_SPIDER, 5);
        plague.sick.addAll(sick);
        killedBy(p, sick.get(4));
        h.assertTrue(noneTurned(sick.subList(0, 4)), "It was no leader");
        ServerPlayer other = TestKit.player(h, "glass-other");
        killedBy(other, sick.get(0));
        h.assertTrue(!sick.get(0).isAlive() && noneTurned(sick.subList(1, 4)), "Somebody else killed it");
        h.succeed();
    }

    /** Dormant: half as long. */
    private static void collapseDormant(GameTestHelper h) {
        ServerPlayer p = carrier(h, LastHourglass.SEALED, "glass-colldorm");
        Plague plague = plague(h, p);
        List<Mob> pack = pack(h, EntityTypes.WITHER_SKELETON, 4);
        plague.sick.addAll(pack);
        killedBy(p, pack.get(0));
        h.assertTrue(Taunt.ticksLeft(pack.get(1)) == HourglassTuning.COLLAPSE_SECONDS * 10, "7.5 s");
        h.succeed();
    }

    // =========================
    // Hollow Leader
    // =========================

    /** The leader serves the holder for 15 s, no longer their foe, and is released alive. Sealing ends it at once. */
    private static void hollowLeader(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-hollow");
        Mob leader = pack(h, EntityTypes.VINDICATOR, 4).get(0);
        h.assertTrue(HollowLeader.hollowSomeone(p), "Someone is hollowed");
        h.assertTrue(HollowLeader.of(p) == leader && HollowLeader.isHollow(leader), "It is the leader");
        h.assertTrue(Marionette.isMarionetteOf(leader, p) && !HourglassFoes.isFoe(p, leader), "It is on the holder's side");
        h.assertTrue(Timers.left(leader, HollowLeader.UNTIL) == HourglassTuning.HOLLOW_LEADER_SECONDS * 20, "For 15 s");
        h.assertTrue(!HollowLeader.hollowSomeone(p), "One at a time");
        Timers.start(leader, HollowLeader.UNTIL, 3);
        h.runAfterDelay(8, () -> {
            h.assertTrue(leader.isAlive() && leader.getHealth() == leader.getMaxHealth(), "Its time is up: it lives, unharmed");
            h.assertTrue(HollowLeader.of(p) == null && !Marionette.isMarionette(leader) && HourglassFoes.isFoe(p, leader), "And is itself again");
            h.assertTrue(HollowLeader.hollow(p, leader), "Hollow once more");
            U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
            LastHourglass.watch(p);
            h.assertTrue(leader.isAlive() && !Marionette.isMarionette(leader), "The glass is sealed: it is let go");
            h.succeed();
        });
    }

    /** Never a boss, never a player, never while sealed; and one that dies hollow led nobody. */
    private static void hollowNever(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-hollno");
        List<Mob> pack = pack(h, EntityTypes.SILVERFISH, 4);
        TestKit.health(pack.get(0), 400f, 400f);
        h.assertTrue(!HollowLeader.hollowSomeone(p) && HollowLeader.of(p) == null, "Its leader is a boss: nobody");
        ServerPlayer other = TestKit.player(h, "glass-hollpl");
        h.assertTrue(!HollowLeader.hollow(p, other), "Never a player");

        ServerPlayer sealed = holder(h, LastHourglass.SEALED, "glass-hollse");
        TestKit.health(pack.get(0), 60f, 60f);
        h.assertTrue(!HollowLeader.hollow(sealed, pack.get(0)), "Not while sealed");

        Plague plague = plague(h, p);
        plague.sick.addAll(pack);
        h.assertTrue(HollowLeader.hollow(p, pack.get(0)), "Now it can be");
        pack.get(0).kill(h.getLevel());
        h.assertTrue(Collapse.of(p, pack.get(0)) == 0 && noneTurned(pack.subList(1, 4)), "It was the holder's when it fell: no Collapse");
        h.succeed();
    }

    /** Dormant: half as long. Putting it away ends it. */
    private static void hollowDormant(GameTestHelper h) {
        ServerPlayer p = carrier(h, LastHourglass.UNSEALED, "glass-holldo");
        Mob leader = pack(h, EntityTypes.SPIDER, 3).get(0);
        h.assertTrue(HollowLeader.hollow(p, leader), "Hollow");
        h.assertTrue(Timers.left(leader, HollowLeader.UNTIL) == HourglassTuning.HOLLOW_LEADER_SECONDS * 10, "7.5 s");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        LastHourglass.watch(p);
        h.assertTrue(leader.isAlive() && !Marionette.isMarionette(leader), "The hourglass is gone: it is let go");
        h.succeed();
    }

    /** By itself: nobody out of a fight, and in one only after a wait. */
    private static void hollowNowAndThen(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-hollnow");
        pack(h, EntityTypes.SKELETON, 3);
        for (int i = 0; i < 3; i++) HollowLeader.BOON.second(UniquenessTestKit.wielder(p, U));
        h.assertTrue(HollowLeader.of(p) == null, "No fight: nobody");
        HourglassFoes.fought(p);
        for (int i = 0; i < 3; i++) HollowLeader.BOON.second(UniquenessTestKit.wielder(p, U));
        h.assertTrue(HollowLeader.of(p) == null, "The wait has only begun");
        h.succeed();
    }

    // =========================
    // Sand Husks
    // =========================

    /** It gets up, fights for the holder and infects; what it infected leaves no husk; killed, it leaves nothing at all. */
    private static void huskRises(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-husk"), other = TestKit.player(h, "glass-huskfoe");
        Plague plague = plague(h, p);
        Mob victim = dead(h, EntityTypes.HUSK);
        SandHusks.sickDeath(p, victim, null);
        h.assertTrue(SandHusks.count(p) == 0, "Not at once");
        Mob prey = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 2), 20f, 20f);
        h.runAfterDelay(RISEN, () -> {
            List<Mob> husks = husks(p);
            h.assertTrue(husks.size() == 1 && husks.get(0).getType() == EntityTypes.HUSK, "It gets up as what it was");
            Mob husk = husks.get(0);
            h.addCleanup(ok -> husk.discard());
            h.assertTrue(SandHusks.isHusk(husk) && SandHusks.ownerOf(husk) == p && !SandHusks.isHusk(prey), "It is a husk, and theirs");
            h.assertTrue(Spells.isFriend(p, husk) && !HourglassFoes.isFoe(p, husk), "No foe of the holder's");
            h.assertTrue(TestKit.near(husk.getMaxHealth(), victim.getMaxHealth() * HourglassTuning.HUSK_HEALTH, .01) && husk.getHealth() == husk.getMaxHealth(),
                    "60% of the health it had");
            h.assertTrue(!Cases.canCatch(husk, other), "Ash falls ill with nothing");
            h.assertTrue(!SandHusks.canBecome(husk), "A husk never becomes one");

            prey.invulnerableTime = 0;                                // it burns in the sun, and a blow right after that is no blow
            prey.hurtServer(sl, sl.damageSources().mobAttack(husk), 1f);
            h.assertTrue(plague.sick.contains(prey), "What it hits falls ill");
            prey.kill(sl);
            SandHusks.sickDeath(p, prey, null);

            h.runAfterDelay(RISEN, () -> {
                h.assertTrue(SandHusks.count(p) == 1, "What a husk infected leaves no husk");
                var around = husk.getBoundingBox().inflate(6);
                sl.getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
                sl.getEntitiesOfClass(ExperienceOrb.class, around).forEach(ExperienceOrb::discard);
                KillMemory.forget(other);
                killedBy(other, husk);
                h.assertTrue(!husk.isAlive(), "Another player kills it");
                h.runAfterDelay(4, () -> {
                    h.assertTrue(husk.isRemoved() && SandHusks.count(p) == 0, "It falls to ash");
                    h.assertTrue(sl.getEntitiesOfClass(ItemEntity.class, around).isEmpty(), "No drops");
                    h.assertTrue(sl.getEntitiesOfClass(ExperienceOrb.class, around).isEmpty(), "No experience");
                    h.assertTrue(Fallen.near(sl, husk.position(), 6, 400).stream().noneMatch(body -> body.id().equals(husk.getUUID())),
                            "No body for anyone to raise");
                    h.assertTrue(KillMemory.recent(other).isEmpty(), "No kill to call back");
                    h.succeed();
                });
            });
        });
    }

    /** Six at most; each crumbles when its time is up; and all of them when the glass is sealed. */
    private static void huskMost(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-huskmost");
        for (int i = 0; i < HourglassTuning.HUSKS_MOST; i++) h.assertTrue(SandHusks.raise(p, dead(h, EntityTypes.HUSK)), "One more");
        h.assertTrue(!SandHusks.raise(p, dead(h, EntityTypes.HUSK)), "Six is enough");
        List<Mob> husks = husks(p);
        h.assertTrue(husks.size() == HourglassTuning.HUSKS_MOST && SandHusks.count(p) == HourglassTuning.HUSKS_MOST, "Six stand");
        Mob first = husks.get(0);
        int left = Marionette.ticksLeft(first);
        h.assertTrue(left == HourglassTuning.HUSK_SECONDS * 20, "For 60 s");
        Marionette.ageSummon(first, left - 6);
        h.runAfterDelay(12, () -> {
            h.assertTrue(first.isRemoved() && SandHusks.count(p) == HourglassTuning.HUSKS_MOST - 1, "Its time is up");
            U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
            LastHourglass.watch(p);
            h.assertTrue(SandHusks.count(p) == 0 && husks.stream().allMatch(Mob::isRemoved), "The glass is sealed: all of them fall");
            h.succeed();
        });
    }

    /** Sealed, before Noon, a boss, a cow, a slime, a player, a claimed soul, a taken body, a husk's kill, a summon: none gets up. */
    private static void huskNever(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        ServerPlayer p = holder(h, LastHourglass.UNSEALED, "glass-huskno");
        plague(h, p);
        h.assertTrue(SandHusks.raise(p, dead(h, EntityTypes.HUSK)), "One stands already");
        Mob standing = husks(p).get(0);
        h.addCleanup(ok -> standing.discard());

        ServerPlayer sealed = holder(h, LastHourglass.SEALED, "glass-husksea"), early = holder(h, LastHourglass.UNSEALED, "glass-huskear");
        plague(h, sealed);
        plague(h, early).noon = false;
        SandHusks.sickDeath(sealed, dead(h, EntityTypes.HUSK), null);
        SandHusks.sickDeath(early, dead(h, EntityTypes.HUSK), null);
        h.assertTrue(!SandHusks.raise(sealed, dead(h, EntityTypes.HUSK)), "Not while sealed, whoever asks");

        Mob boss = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 400f, 400f);
        boss.kill(sl);
        SandHusks.sickDeath(p, boss, null);
        h.assertTrue(!SandHusks.canBecome(boss) && !SandHusks.canBecome(sealed), "Never a boss, never a player");
        SandHusks.sickDeath(p, dead(h, EntityTypes.COW), null);
        Mob slime = TestKit.dummy(h, EntityTypes.SLIME, new BlockPos(1, 1, 1));
        h.assertTrue(!SandHusks.canBecome(slime), "Never a slime");
        slime.discard();

        Mob claimed = dead(h, EntityTypes.HUSK);
        SandHusks.sickDeath(p, claimed, null);
        Fallen.claim(claimed);                                          // its soul went into the glove or the lantern
        Mob taken = dead(h, EntityTypes.HUSK);
        SandHusks.sickDeath(p, taken, null);
        for (Fallen.Body body : Fallen.near(sl, taken.position(), 4, 40)) if (body.id().equals(taken.getUUID())) Fallen.take(body);
        SandHusks.sickDeath(p, dead(h, EntityTypes.HUSK), sl.damageSources().mobAttack(standing));

        Mob summon = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 1));
        h.assertTrue(Marionette.summon(summon, early, 200), "Somebody's summon");
        summon.kill(sl);
        h.assertTrue(!Marionette.isSummoned(summon) && Marionette.diedSummoned(summon) && !SandHusks.canBecome(summon), "Never a summon");
        SandHusks.sickDeath(p, summon, null);

        h.runAfterDelay(RISEN, () -> {
            h.assertTrue(SandHusks.count(p) == 1 && SandHusks.of(p).get(0) == standing, "Nobody else got up");
            h.assertTrue(SandHusks.count(sealed) == 0 && SandHusks.count(early) == 0, "Sealed, or before Noon: nobody");
            h.succeed();
        });
    }

    /** Dormant: three, for 30 s. */
    private static void huskDormant(GameTestHelper h) {
        ServerPlayer p = carrier(h, LastHourglass.UNSEALED, "glass-huskdorm");
        int half = HourglassTuning.HUSKS_MOST / 2;
        for (int i = 0; i < half; i++) h.assertTrue(SandHusks.raise(p, dead(h, EntityTypes.HUSK)), "One more");
        h.assertTrue(!SandHusks.raise(p, dead(h, EntityTypes.HUSK)), "Three is enough");
        for (Mob husk : husks(p)) {
            h.addCleanup(ok -> husk.discard());
            h.assertTrue(Marionette.ticksLeft(husk) == HourglassTuning.HUSK_SECONDS * 10, "For 30 s");
        }
        h.succeed();
    }

    /** They fall when the hourglass is put away, and when the holder dies. */
    private static void huskEnds(GameTestHelper h) {
        ServerPlayer p = carrier(h, LastHourglass.UNSEALED, "glass-huskaway"), dies = holder(h, LastHourglass.UNSEALED, "glass-huskdies");
        h.assertTrue(SandHusks.raise(p, dead(h, EntityTypes.HUSK)) && SandHusks.raise(dies, dead(h, EntityTypes.HUSK)), "One each");
        Mob a = husks(p).get(0), b = husks(dies).get(0);
        p.getInventory().setItem(20, ItemStack.EMPTY);
        LastHourglass.watch(p);
        h.assertTrue(a.isRemoved(), "Put away");
        LastHourglass.end(dies, LastHourglass.End.DEATH);
        h.assertTrue(b.isRemoved(), "Dead");

        h.assertTrue(SandHusks.raise(dies, dead(h, EntityTypes.HUSK)), "Another");
        Mob c = husks(dies).get(0);
        dies.discard();                                                 // gone without a word: it finds nobody to serve
        h.runAfterDelay(15, () -> {
            h.assertTrue(c.isRemoved(), "Its holder is gone");
            h.succeed();
        });
    }

    // =========================
    // Together
    // =========================

    /** A plain mob never resists; one far above the holder sometimes does, and sometimes does not. */
    private static void plagueGap(GameTestHelper h) {
        ServerPlayer p = holder(h, LastHourglass.SEALED, "glass-gap");
        Mob plain = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(0, 1, 1)), strong = TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(2, 1, 1));
        BeyonderMobs.clear(plain);
        BeyonderMobs.make(strong, "Justiciar", 1);
        int took = 0;
        for (int i = 0; i < 400; i++) {
            h.assertTrue(HourglassPlague.takes(p, plain), "A plain mob never resists");
            if (HourglassPlague.takes(p, strong)) took++;
        }
        h.assertTrue(took > 0 && took < 400, "A stronger Sequence sometimes does (" + took + " of 400 took)");
        h.succeed();
    }
}
