package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawDoom;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawEnd;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Strain;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.Hours.Hour;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.MaxHealthDrain;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The Last Hourglass's parts working together (part 10's broad tests): the saves and what they cost, what still gives
 * health while healing is refused, a filed hit from the blow to the Self that dies of it, the dead who were sick, what
 * sealing ends and what it leaves, the half of everything while it is only carried, that nothing goes on without it, a
 * bearer full of Rot in their own Ragnarok, what a boss is spared, and that the numbers fit each other. Each part has its
 * own tests; these check the seams. Numbers are read from HourglassTuning. Run with -PonlyTests=last_hourglass_across.
 */
public final class LastHourglassAcrossGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_across_tuning_sane", () -> LastHourglassAcrossGameTests::tuningSane);
        FUNCTIONS.register("last_hourglass_across_listed", () -> LastHourglassAcrossGameTests::listed);
        FUNCTIONS.register("last_hourglass_across_saves", () -> LastHourglassAcrossGameTests::saves);
        FUNCTIONS.register("last_hourglass_across_no_healing", () -> LastHourglassAcrossGameTests::noHealing);
        FUNCTIONS.register("last_hourglass_across_filed", () -> LastHourglassAcrossGameTests::filed);
        FUNCTIONS.register("last_hourglass_across_sick_dead", () -> LastHourglassAcrossGameTests::sickDead);
        FUNCTIONS.register("last_hourglass_across_new_infections", () -> LastHourglassAcrossGameTests::newInfections);
        FUNCTIONS.register("last_hourglass_across_sealing", () -> LastHourglassAcrossGameTests::sealing);
        FUNCTIONS.register("last_hourglass_across_nothing_left", () -> LastHourglassAcrossGameTests::nothingLeft);
        FUNCTIONS.register("last_hourglass_across_dormant", () -> LastHourglassAcrossGameTests::dormant);
        FUNCTIONS.register("last_hourglass_across_aged_ragnarok", () -> LastHourglassAcrossGameTests::agedRagnarok);
        FUNCTIONS.register("last_hourglass_across_boss_symptoms", () -> LastHourglassAcrossGameTests::bossSymptoms);
        FUNCTIONS.register("last_hourglass_across_boss_touched", () -> LastHourglassAcrossGameTests::bossTouched);
    }
    private LastHourglassAcrossGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final int SEALED = LastHourglass.SEALED, UNSEALED = LastHourglass.UNSEALED;
    /** Inside the test's own cage, so that a neighbour's mobs do not count. */
    private static final double HERE = 2.5;
    private static final BlockPos NEAR = new BlockPos(1, 1, 1), FAR = new BlockPos(1, 1, 2);

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, int mode) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.HAND, mode, "glass-across");
        joins(h, p);
        return p;
    }

    /** Dormant: in the bag. */
    private static ServerPlayer carrier(GameTestHelper h, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, Hold.INVENTORY, mode, "glass-across-bag");
        joins(h, p);
        return p;
    }

    /** At full health and known to the glass, as after a second of carrying it; whatever the test leaves running ends with it. */
    private static void joins(GameTestHelper h, ServerPlayer p) {
        p.setHealth(p.getMaxHealth());
        LastHourglass.watch(p);
        h.addCleanup(ok -> {
            HourglassRagnarok.TEST_LINKS.remove(p.getUUID());
            LastHourglass.end(p, LastHourglass.End.DEATH);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
        });
    }

    /** A plain creature: no Beyonder, whatever the dice said. */
    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, BlockPos at, float health) {
        Mob mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        return mob;
    }

    /** One of the living that is a foe. */
    private static Mob pillager(GameTestHelper h, float health) {
        return mob(h, EntityTypes.PILLAGER, NEAR, health);
    }

    private static Case infect(GameTestHelper h, ServerPlayer p, LivingEntity victim) {
        h.assertTrue(LivingSand.infect(p, victim), "It falls ill");
        return LivingSand.caseOf(p, victim);
    }

    /** So many Sand Selves, of creatures that nobody ever sees. */
    private static void selves(ServerPlayer p, int many) {
        for (int i = 0; i < many * HourglassTuning.SELF_EVERY_INFECTIONS; i++)
            SandSelves.infected(p, EntityTypes.HUSK.create(p.level(), EntitySpawnReason.MOB_SUMMONED));
    }

    /** They die of a blow: the whole chain of saves is asked. */
    private static void kill(ServerPlayer p) {
        DeathSaves.endGrace(p);
        DeathSaves.noteBlow(p, p.getHealth(), 1000);
        p.setHealth(0);
        p.die(p.level().damageSources().generic());
    }

    private static double lost(ServerPlayer p) {
        return MaxHealthDrain.lasting(p, HourglassPrices.LOST);
    }

    /** Its Ragnarok and its Midnight reach no further than this test. */
    private static void onlyHere(ServerPlayer p, boolean midnight) {
        HourglassRagnarok.TEST_LINKS.put(p.getUUID(), new HourglassRagnarok.Links() {
            @Override boolean midnight(ServerPlayer player) { return midnight; }
            @Override List<LivingEntity> foes(ServerPlayer player, double radius) { return HourglassFoes.near(player, Math.min(radius, HERE)); }
        });
    }

    // =========================
    // The numbers and the lines
    // =========================

    private static void tuningSane(GameTestHelper h) {
        h.assertTrue(HourglassTuning.CARRIED_POWER > 0 && HourglassTuning.CARRIED_POWER < HourglassTuning.AWAKE_POWER, "Carried it is weaker, and not nothing");

        // the fight
        h.assertTrue(HourglassTuning.SLOW_START_SECONDS < HourglassTuning.NOON_AT && HourglassTuning.NOON_AT < HourglassTuning.DUSK_AT
                && HourglassTuning.DUSK_AT < HourglassTuning.MIDNIGHT_AT, "The slow start is over before Noon, then Dusk, then Midnight");
        h.assertTrue(HourglassTuning.LONG_SLOWS_AT < HourglassTuning.LONG_RUSTS_AT && HourglassTuning.LONG_RUSTS_AT < HourglassTuning.LONG_OLD_AGE_AT, "A long fight gets worse");
        h.assertTrue(HourglassTuning.HOURS_FORGET_SECONDS > HourglassTuning.FIGHT_MEMORY_SECONDS
                && HourglassTuning.SEAL_CALM_SECONDS > HourglassTuning.FIGHT_MEMORY_SECONDS, "Neither the Hours nor the seal end in the middle of a fight");

        // Rot: what it costs the bearer never ends them, and Ragnarok alone does not end the living
        h.assertTrue(HourglassTuning.AGING_STOPS_AT < HourglassTuning.RAGNAROK_ROT && HourglassTuning.AGING_STOPS_AT < Rot.Stage.FAILING.from, "Aging stops before anything ends or fails by it");
        float midnight = 3 * HourglassTuning.AGING_PER_HOUR + HourglassTuning.MIDNIGHT_AT / 60f * HourglassTuning.AGING_PER_MINUTE;
        h.assertTrue(midnight >= 10 && midnight <= HourglassTuning.AGING_STOPS_AT / 3, "A fight to Midnight is felt, and three of them can be borne: " + midnight);
        float small = 0, great = 0;
        for (int i = 0; i < HourglassTuning.SMALL_SECONDS; i++) small += HourglassRagnarok.rotIn(i, false);
        for (int i = 0; i < HourglassTuning.GREAT_SECONDS; i++) great += HourglassRagnarok.rotIn(i, true);
        h.assertTrue(small < great && great < HourglassTuning.RAGNAROK_ROT, "Whoever lives and has no Rot yet outlives either: " + small + ", " + great);
        h.assertTrue(great + HourglassTuning.ASH_ROT * HourglassTuning.GREAT_SECONDS >= HourglassTuning.RAGNAROK_ROT, "But not the great one on the ash");
        h.assertTrue(HourglassTuning.RAGNAROK_CALL_RANGE <= HourglassTuning.SMALL_RADIUS && HourglassTuning.SMALL_RADIUS < HourglassTuning.GREAT_RADIUS, "It reaches those who brought it");
        h.assertTrue(HourglassTuning.OUTBREAK_SICK <= HourglassTuning.RAGNAROK_FOES, "An Outbreak needs no more of them than Ragnarok");

        // staying alive
        h.assertTrue(HourglassTuning.RAGNAROK_BELOW < HourglassTuning.EQUILIBRIUM_BELOW, "Equilibrium first, then Ragnarok");
        float wait = HourglassTuning.FILED_TICKS / 20f;                 // sprinting is 5.6 blocks a second, 7.1 in jumps
        h.assertTrue(HourglassTuning.FILED_DODGE_BLOCKS / 5.6 < wait && HourglassTuning.FILED_DODGE_BLOCKS / 7.1 < wait * HourglassTuning.CARRIED_POWER,
                "A run gets away from a filed hit, dormant one in jumps");
        double all = HourglassTuning.LOST_PER_SAVE * (HourglassTuning.SELVES_MOST + 1);
        h.assertTrue(all <= 20 - HourglassTuning.LOST_LEAVES, "Every Self and One Virus are paid for by someone with ten hearts: " + all);
        h.assertTrue(HourglassTuning.SELVES_MOST * HourglassTuning.SELF_EVERY_INFECTIONS <= Cases.MOST, "All the Selves can be had at once");

        // bosses
        List<String> order = HourglassTuning.SAND_ORDER;
        h.assertTrue(HourglassTuning.SAND_SYMPTOMS < HourglassTuning.SAND_SYMPTOMS_UNSEALED && HourglassTuning.SAND_SYMPTOMS_UNSEALED + 3 <= order.size(), "There is a symptom for each Hour");
        h.assertTrue(order.subList(HourglassTuning.SAND_SYMPTOMS_UNSEALED, order.size()).containsAll(HourglassTuning.SAND_NOT_IN_BOSSES), "A boss is spared only what the Hours add");
        h.assertTrue(HourglassTuning.CERTAIN_DEATH_BOSS_EVERY_SECONDS >= 3 * HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS, "Certain Death is no way to kill a boss");
        h.assertTrue(HourglassTuning.PASSED_DOWN_BOSS <= .1f && HourglassTuning.RAGNAROK_BOSS_SHARE <= .5f, "Nor are the others");
        h.assertTrue(HourglassTuning.OBSOLETE_BOSS >= .2f && HourglassTuning.OBSOLETE_BOSS < 1, "And what is obsolete still hurts from one");
        h.assertTrue(HourglassTuning.HOLLOW_LEADER_SECONDS < HourglassTuning.HOLLOW_EVERY_LEAST, "A pack has its leader back for a while");
        h.succeed();
    }

    /** Every power and price of the plan is on the glass, each with a line of its own, on the right side of the seal. */
    private static void listed(GameTestHelper h) {
        List<String> boons = U.boons().stream().<String>map(one -> one.describe().getString()).toList();
        List<String> prices = U.drawbacks().stream().<String>map(one -> one.describe().getString()).toList();
        for (String name : List.of("The Last Hourglass", "Living Sand", "Entropy", "One Way", "Pending Approval", "Equilibrium", "One Virus", "Outbreak", "Collapse", "Small Ragnar", "Long Fight", "No Outcome"))
            h.assertTrue(level(boons, name) == SEALED, "Sealed: " + name);
        for (String name : List.of("Changing Sand", "Ash Desert", "Passed Down", "Great Equilibrium", "Sand Selves", "Hollow Leader", "Sand Husks", "Great Ragnar", "Certain Death", "River's Pace", "Obsolete"))
            h.assertTrue(level(boons, name) == UNSEALED, "Unsealed only: " + name);
        for (String name : List.of("One Way for you too", "Slow start", "Aging", "Everything decays", "Lost for good", "No healing at all", "It spares nobody", "Every Hour ages you", "Unsealed, the glass"))
            h.assertTrue(prices.stream().filter(line -> line.startsWith(name)).count() == 1, "A price: " + name);
        List<String> all = new ArrayList<>(boons);
        all.addAll(prices);
        for (String line : all) h.assertTrue(line.length() > 20 && !line.toLowerCase().contains("stub"), "It says what it does: " + line);
        Set<String> names = new HashSet<>();
        for (String line : all) h.assertTrue(names.add(line), "Told once: " + line);
        h.succeed();
    }

    /** From which mode on the boon whose line begins so works; -1: there is not exactly one. */
    private static int level(List<String> lines, String name) {
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).startsWith(name)) at.add(U.boons().get(i).minLevel());
        return at.size() == 1 ? at.getFirst() : -1;
    }

    // =========================
    // Staying alive, and its price (parts 5, 6 and 10)
    // =========================

    /** A Self, then One Virus, then nobody. Each save costs its heart once, and neither saves nor death touch what they have aged. */
    private static void saves(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        float whole = p.getMaxHealth(), heart = HourglassTuning.LOST_PER_SAVE;
        Mob host = pillager(h, 40);
        infect(h, p, host);
        selves(p, 1);
        HourglassPrices.age(p, 5);
        p.setHealth(7);
        kill(p);
        h.assertTrue(p.isAlive() && SandSelves.count(p) == 0 && OneVirus.ready(p) && host.isAlive(), "The Self died in their place");
        h.assertTrue(TestKit.near(p.getHealth(), 7) && TestKit.near(p.getMaxHealth(), whole - heart), "One heart for it: " + p.getMaxHealth());
        kill(p);
        h.assertTrue(p.isAlive() && !OneVirus.ready(p) && !host.isAlive(), "Then One Virus");
        h.assertTrue(TestKit.near(p.getHealth(), (whole - heart) * HourglassTuning.ONE_VIRUS_HEALTH), "Half of what health they have left: " + p.getHealth());
        h.assertTrue(TestKit.near(p.getMaxHealth(), whole - 2 * heart) && TestKit.near(lost(p), 2 * heart), "And one more heart: " + p.getMaxHealth());
        h.assertTrue(TestKit.near(Rot.of(p), 5), "Cleansed of everything but their years: " + Rot.of(p));
        kill(p);
        h.assertTrue(!p.isAlive() && TestKit.near(lost(p), 2 * heart), "Nobody is left to save them, and that costs nothing more");
        h.succeed();
    }

    /** Unsealed nothing heals them, and yet: Equilibrium moves health to them and One Virus sets it. */
    private static void noHealing(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob full = pillager(h, 100);
        infect(h, p, full);
        p.setHealth(4);
        p.heal(5);
        h.assertTrue(Healing.apply(p, 5) == 0 && TestKit.near(p.getHealth(), 4), "Nothing heals them: " + p.getHealth());
        double radius = HourglassTuning.EQUILIBRIUM_RADIUS;
        HourglassTuning.EQUILIBRIUM_RADIUS = HERE;
        try {
            h.assertTrue(Equilibrium.tryNow(UniquenessTestKit.wielder(p, U)), "Equilibrium comes");
        } finally {
            HourglassTuning.EQUILIBRIUM_RADIUS = radius;
        }
        SecondLawEnd.finishEven(p);
        float share = (4 / p.getMaxHealth() + 1) / 2;
        h.assertTrue(TestKit.near(p.getHealth(), p.getMaxHealth() * share, .1) && TestKit.near(full.getHealth(), 100 * share, .5),
                "They meet in the middle: " + p.getHealth() + ", " + full.getHealth());
        float whole = p.getMaxHealth();
        kill(p);
        h.assertTrue(p.isAlive() && TestKit.near(p.getHealth(), whole * HourglassTuning.ONE_VIRUS_HEALTH), "One Virus stands them up at half: " + p.getHealth());
        h.assertTrue(Healing.apply(p, 5) == 0, "And still nothing heals them");
        h.succeed();
    }

    /** A blow of 20: three seconds later half of it is the sick one's, whole, and the half that kills them kills a Self. */
    private static void filed(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED), foe = TestKit.player(h, "glass-across-foe");
        float whole = p.getMaxHealth(), half = 20 * HourglassTuning.PASSED_DOWN_SHARE;
        Mob heir = pillager(h, 100);
        infect(h, p, heir);
        selves(p, 1);
        p.setHealth(5);
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), foe.damageSources().playerAttack(foe), 20);
        h.assertTrue(TestKit.near(p.getHealth(), 5) && FiledHits.pending(p) == 20 && SandSelves.count(p) == 1, "It waits, and nothing is spent on it");
        h.runAfterDelay(HourglassTuning.FILED_TICKS + 5, () -> {
            h.assertTrue(heir.getHealth() <= 100 - half + .5 && heir.getHealth() > 100 - 2 * half, "Half of it went down, slow start or not: " + heir.getHealth());
            h.assertTrue(p.isAlive() && SandSelves.count(p) == 0 && OneVirus.ready(p), "The other half was a Self's death");
            h.assertTrue(TestKit.near(p.getHealth(), 5, .01) && TestKit.near(p.getMaxHealth(), whole - HourglassTuning.LOST_PER_SAVE), "One save, one heart: " + p.getMaxHealth());
            h.succeed();
        });
    }

    // =========================
    // The sick (parts 2, 3, 4, 6 and 7)
    // =========================

    /** At Noon a foe that dies sick gets up for them, a cow does not. The glass gives the husk no Rot. */
    private static void sickDead(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = h.getLevel();
        Mob early = mob(h, EntityTypes.HUSK, NEAR, 20);
        infect(h, p, early);
        early.kill(sl);
        Hours.skip(p, Hour.NOON.start());
        Mob victim = mob(h, EntityTypes.HUSK, FAR, 20), cow = mob(h, EntityTypes.COW, NEAR, 20);
        infect(h, p, victim);
        infect(h, p, cow);
        victim.kill(sl);
        cow.kill(sl);
        h.runAfterDelay(HourglassTuning.HUSK_RISES_AFTER + 6, () -> {
            List<Mob> husks = SandHusks.of(p);
            h.assertTrue(husks.size() == 1 && husks.getFirst().getType() == EntityTypes.HUSK, "The foe that died at Noon, neither the cow nor the one of the Morning: " + husks);
            h.assertTrue(HourglassRot.give(p, husks.getFirst(), HourglassTuning.ENTROPY_ROT) == 0, "It is theirs: the glass gives it no Rot");
            SandHusks.crumbleAll(p);
            h.succeed();
        });
    }

    /** What shapes a Self: a foe that falls ill, and not the herd beside it, by whichever way they caught it. */
    private static void newInfections(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        Mob cow = mob(h, EntityTypes.COW, FAR, 20), villager = mob(h, EntityTypes.VILLAGER, FAR, 20), foe = pillager(h, 40);
        int every = HourglassTuning.SELF_EVERY_INFECTIONS;
        HourglassTuning.SELF_EVERY_INFECTIONS = 1;
        try {
            ChangingSand.second(p);
            infect(h, p, cow);
            h.assertTrue(Cases.infect(villager, p, false), "The loose sand spares no villager");
            h.assertTrue(SandSelves.count(p) == 0, "The herd's sickness is worth nothing");
            infect(h, p, foe);
            h.assertTrue(SandSelves.count(p) == 1, "A foe's shapes a Self");
        } finally {
            HourglassTuning.SELF_EVERY_INFECTIONS = every;
        }
        h.succeed();
    }

    // =========================
    // When it ends (all parts)
    // =========================

    /** Sealed in the middle of everything: the unsealed half is over, the sealed one goes on, and what was paid stays paid. */
    private static void sealing(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        onlyHere(p, true);
        Mob foe = pillager(h, 100);
        Case c = infect(h, p, foe);
        Hours.skip(p, Hour.DUSK.start());
        selves(p, 1);
        AshDesert.open(p, 1);
        SavedByTheGlass.tell(p, SavedByTheGlass.By.SAND_SELF);
        h.assertTrue(HourglassRagnarok.begin(p, true), "The great Ragnarok runs");
        h.assertTrue(Hours.of(p) == Hour.DUSK && ChangingSand.hours(p) == 2 && SandSelves.count(p) == 1 && AshDesert.isOpen(p), "Everything is loose");

        U.setMode(p.getMainHandItem(), SEALED);
        LastHourglass.watch(p);
        h.assertTrue(Hours.of(p) == Hour.MORNING && !ChangingSand.isLoose(p) && SandSelves.count(p) == 0 && !AshDesert.isOpen(p) && !HourglassRagnarok.running(p),
                "Sealed: all of it is over");
        h.assertTrue(LivingSand.isSick(p, foe) && c.traits().size() == HourglassTuning.SAND_SYMPTOMS && Hours.inFight(p),
                "The foe is still ill, as the sealed glass has it, and the fight goes on");
        h.assertTrue(TestKit.near(Rot.held(p, HourglassPrices.AGING), 2 * HourglassTuning.AGING_PER_HOUR), "The two Hours have aged them for good: " + Rot.held(p));
        h.assertTrue(TestKit.near(lost(p), HourglassTuning.LOST_PER_SAVE), "And the heart is not given back");

        U.setMode(p.getMainHandItem(), UNSEALED);
        LastHourglass.watch(p);
        h.assertTrue(HourglassRagnarok.begin(p, false), "A small one");
        U.setMode(p.getMainHandItem(), SEALED);
        LastHourglass.watch(p);
        h.assertTrue(HourglassRagnarok.running(p), "Belongs to the sealed half too: it runs on");
        HourglassRagnarok.stop(p);
        h.succeed();
    }

    /** What of the glass is at work for this player now. */
    private static List<String> atWork(ServerPlayer p) {
        List<String> now = new ArrayList<>();
        if (Hours.inFight(p)) now.add("the Hours");
        if (ChangingSand.isLoose(p)) now.add("Changing Sand");
        if (!LivingSand.sick(p, 64).isEmpty()) now.add("Living Sand");
        if (SandSelves.count(p) > 0) now.add("a Sand Self");
        if (SandHusks.count(p) > 0) now.add("a husk");
        if (HollowLeader.of(p) != null) now.add("a hollow leader");
        if (AshDesert.isOpen(p)) now.add("the Ash Desert");
        if (HourglassRagnarok.running(p)) now.add("Ragnarok");
        if (HourglassHolders.all().stream().anyMatch(holder -> holder.player() == p)) now.add("One Way");
        return now;
    }

    /** Dead, gone, or without it: nothing goes on. */
    private static void nothingLeft(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        for (LastHourglass.End why : List.of(LastHourglass.End.DEATH, LastHourglass.End.LOGOUT, LastHourglass.End.DIMENSION, LastHourglass.End.PUT_AWAY)) {
            ServerPlayer p = bearer(h, UNSEALED);
            onlyHere(p, false);
            Mob leader = mob(h, EntityTypes.VINDICATOR, NEAR, 40), body = mob(h, EntityTypes.HUSK, FAR, 20);
            infect(h, p, pillager(h, 100));
            Hours.skip(p, Hour.NOON.start());
            selves(p, 1);
            body.kill(sl);
            h.assertTrue(SandHusks.raise(p, body) && HollowLeader.hollow(p, leader), "A husk and a hollow one serve them");
            AshDesert.open(p, 1);
            HourglassRagnarok.begin(p, false);
            HourglassHolders.look(p);
            h.assertTrue(atWork(p).size() == 9, "All of it at work: " + atWork(p));
            if (why == LastHourglass.End.PUT_AWAY) {
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                LastHourglass.watch(p);
                LivingSand.look(p, sl.getGameTime() + HourglassTuning.SAND_GRACE_TICKS);     // (the disease waits a moment for it to come back)
            } else LastHourglass.end(p, why);
            h.assertTrue(atWork(p).isEmpty(), why + ", and this goes on: " + atWork(p));
            h.assertTrue(leader.isAlive() && HourglassFoes.isFoe(p, leader), why + ": the leader is itself again");
            leader.discard();
        }
        h.succeed();
    }

    // =========================
    // Dormant (all parts)
    // =========================

    /** In the bag, unsealed: half of everything, and no Hours. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer held = bearer(h, UNSEALED), bag = carrier(h, UNSEALED);
        float half = HourglassTuning.CARRIED_POWER;
        h.assertTrue(!LastHourglass.awake(bag) && LastHourglass.unsealed(bag), "In the bag and broken");
        Mob one = pillager(h, 100), other = pillager(h, 100);
        float whole = HourglassRot.give(held, one, 4);
        h.assertTrue(whole > 0 && TestKit.near(HourglassRot.give(bag, other, 4), whole * half, .01), "Rot");
        h.assertTrue(TestKit.near(infect(h, bag, one).scale(), infect(h, held, one).scale() * half, .01), "The disease");
        h.assertTrue(HourglassPlague.ticks(bag, 10) == Math.round(200 * half) && SandHusks.most(bag) == Math.ceil(HourglassTuning.HUSKS_MOST * half), "How long the turned serve, and how many husks");
        bag.setHealth(5);
        h.assertTrue(TestKit.near(Healing.apply(bag, 4), 4 * (1 - half)), "Half of a heal comes through");
        SavedByTheGlass.tell(bag, SavedByTheGlass.By.ONE_VIRUS);
        h.assertTrue(TestKit.near(lost(bag), HourglassTuning.LOST_PER_SAVE * half), "Half a loss for a save");
        Hours.skip(bag, Hour.MIDNIGHT.start());
        selves(bag, 1);
        h.assertTrue(Hours.of(bag) == Hour.MORNING && Rot.held(bag) == 0 && !AshDesert.isDue(bag) && SandSelves.count(bag) == 0, "No Hours, so none that age them, no ash; and no Selves");
        h.succeed();
    }

    // =========================
    // Rot on both sides (parts 4, 8 and 10)
    // =========================

    /** Aged as far as it goes and more: their own Ragnarok, which ends whoever has less, is nothing to them. */
    private static void agedRagnarok(GameTestHelper h) {
        ServerPlayer p = bearer(h, SEALED);
        onlyHere(p, false);
        HourglassPrices.age(p, 1000);
        h.assertTrue(TestKit.near(Rot.of(p), HourglassTuning.AGING_STOPS_AT), "As old as it makes them: " + Rot.of(p));
        Rot.addExactly(p, null, HourglassTuning.RAGNAROK_ROT + 5 - Rot.of(p));                       // and an enemy's Rot on top
        float rot = Rot.of(p), health = p.getHealth();
        Mob foe = pillager(h, 100);
        Rot.addExactly(foe, p, HourglassTuning.RAGNAROK_ROT - 1);
        h.assertTrue(HourglassRagnarok.begin(p, false), "It begins");
        HourglassRagnarok.pass(p, HourglassTuning.SMALL_SECONDS);
        h.assertTrue(!HourglassRagnarok.running(p) && !foe.isAlive(), "The last horn takes the foe");
        h.assertTrue(p.isAlive() && TestKit.near(Rot.of(p), rot) && TestKit.near(p.getHealth(), health), "And not them: " + Rot.of(p) + " Rot, " + p.getHealth());
        h.succeed();
    }

    // =========================
    // Bosses (parts 2, 3 and 8, and the balance pass)
    // =========================

    /** What the Hours add shows in anyone but a boss. A Second Law player's own symptom shows in a boss too. */
    private static void bossSymptoms(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED), own = bearer(h, UNSEALED);
        Mob plain = pillager(h, 100), boss = mob(h, EntityTypes.PILLAGER, FAR, 400);
        h.assertTrue(HourglassFoes.isBoss(boss) && !HourglassFoes.isBoss(plain), "One of them is a boss");
        Case its = infect(h, p, boss), others = infect(h, p, plain);
        Hours.skip(p, Hour.MIDNIGHT.start());
        for (String id : HourglassTuning.SAND_NOT_IN_BOSSES) h.assertTrue(others.has(id) && !its.has(id), id + ": in the plain one alone");
        h.assertTrue(its.traits().size() == HourglassTuning.SAND_SYMPTOMS_UNSEALED, "The boss has the others: " + its.traits().size());
        h.assertTrue(LivingSand.toCrisis(p, boss) && LivingSand.toCrisis(p, plain), "Both in Crisis");
        h.assertTrue(AbilityLock.isLocked(plain) && !AbilityLock.isLocked(boss), "The mind that fails is not the boss's");

        SoulCore.setPathway(own, SecondLaw.PATHWAY);
        SoulCore.setSequence(own, 4);
        h.addCleanup(ok -> SoulCore.setPathway(own, "none"));
        Strain strain = Strain.own(own);
        strain.setSymptoms(List.of("brittle_blood"));
        strain.save(own);
        Hours.skip(own, Hour.MIDNIGHT.start());
        Case theirs = infect(h, own, boss);
        h.assertTrue(theirs.has("brittle_blood") && !theirs.has("degeneracy") && !theirs.has("failing_mind"), "What they raised themselves they keep");
        h.succeed();
    }

    /** Certain Death: 8% of a boss, then not of the same one for a minute. A blow at it is a plain one, and it stays ready for others. */
    private static void bossTouched(GameTestHelper h) {
        ServerPlayer p = bearer(h, UNSEALED);
        ServerLevel sl = h.getLevel();
        onlyHere(p, true);
        Mob boss = mob(h, EntityTypes.PILLAGER, FAR, 400);
        rests(p, sl);
        h.assertTrue(HourglassCertainDeath.isReady(p), "Ready");
        p.attack(boss);
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(boss.getHealth() < 400 * .93 && SecondLawDoom.isDying(boss) && HourglassCertainDeath.rests(boss), "It loses 8% and is Dying: " + boss.getHealth());
        rests(p, sl);
        float before = boss.getHealth();
        p.lookAt(EntityAnchorArgument.Anchor.EYES, boss.getBoundingBox().getCenter());
        HourglassCertainDeath.tick(p, sl, true);
        h.assertTrue(HourglassCertainDeath.isReady(p) && boss.getHealth() == before, "A swing at the air does not find it again so soon");
        boss.invulnerableTime = 0;
        p.attack(boss);
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(boss.getHealth() < before && boss.getHealth() > before - 400 * .04 && !HourglassCertainDeath.isReady(p), "A blow is a plain one: " + boss.getHealth());
        rests(p, sl);
        Mob weak = pillager(h, 40);
        p.attack(weak);
        HourglassCertainDeath.tick(p, sl, false);
        h.assertTrue(!weak.isAlive(), "Anyone else dies of it");
        h.succeed();
    }

    /** Long enough without a blow. */
    private static void rests(ServerPlayer p, ServerLevel sl) {
        HourglassCertainDeath.tick(p, sl, false);
        HourglassCertainDeath.rest(p, HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS * 20);
        HourglassCertainDeath.tick(p, sl, false);
    }
}
