package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawEnd;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.FiledDamage;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Real-server checks for part 5 of The Last Hourglass: Pending Approval and Passed Down (FiledHits, on
 * combat/FiledDamage.over), Equilibrium and Great Equilibrium (SecondLawEnd.evenOut, Healing.transfer).
 * Blows come from another player here: what a mob deals depends on the difficulty. The test players have 20 health and
 * no Pathway. Run with -PonlyTests=last_hourglass_filed or -PonlyTests=last_hourglass_equilibrium.
 */
public final class FiledHitsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_filed_late", () -> FiledHitsGameTests::late);
        FUNCTIONS.register("last_hourglass_filed_moved", () -> FiledHitsGameTests::moved);
        FUNCTIONS.register("last_hourglass_filed_dead_attacker", () -> FiledHitsGameTests::deadAttacker);
        FUNCTIONS.register("last_hourglass_filed_which", () -> FiledHitsGameTests::which);
        FUNCTIONS.register("last_hourglass_filed_dormant", () -> FiledHitsGameTests::dormant);
        FUNCTIONS.register("last_hourglass_filed_safety", () -> FiledHitsGameTests::safety);
        FUNCTIONS.register("last_hourglass_filed_several", () -> FiledHitsGameTests::several);
        FUNCTIONS.register("last_hourglass_filed_put_away", () -> FiledHitsGameTests::putAway);
        FUNCTIONS.register("last_hourglass_filed_can_kill", () -> FiledHitsGameTests::canKill);
        FUNCTIONS.register("last_hourglass_filed_one_virus", () -> FiledHitsGameTests::oneVirus);
        FUNCTIONS.register("last_hourglass_filed_cast_first", () -> FiledHitsGameTests::castFirst);
        FUNCTIONS.register("last_hourglass_filed_passed_down_share", () -> FiledHitsGameTests::passedDownShare);
        FUNCTIONS.register("last_hourglass_filed_passed_down", () -> FiledHitsGameTests::passedDown);
        FUNCTIONS.register("last_hourglass_equilibrium_evens", () -> FiledHitsGameTests::evens);
        FUNCTIONS.register("last_hourglass_equilibrium_dormant", () -> FiledHitsGameTests::evensDormant);
        FUNCTIONS.register("last_hourglass_equilibrium_waits", () -> FiledHitsGameTests::evenWaits);
        FUNCTIONS.register("last_hourglass_equilibrium_boss", () -> FiledHitsGameTests::evenBoss);
        FUNCTIONS.register("last_hourglass_equilibrium_no_healing", () -> FiledHitsGameTests::evenNoHealing);
        FUNCTIONS.register("last_hourglass_equilibrium_blow", () -> FiledHitsGameTests::evenBlow);
        FUNCTIONS.register("last_hourglass_equilibrium_great", () -> FiledHitsGameTests::great);
    }
    private FiledHitsGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    /** Equilibrium looks no further than this here: other tests have monsters next door. */
    private static final double SMALL = 2.5;
    private static final int DUE = HourglassTuning.FILED_TICKS;

    /** For evenNoHealing: whom an arrow of time holds. */
    private static final Set<UUID> HELD = new HashSet<>();
    private static boolean ruled;

    private static ServerPlayer bearer(GameTestHelper h, Hold hold, int mode) {
        return UniquenessTestKit.bearer(h, U, hold, mode, "hourglass-hits");
    }

    private static ServerPlayer foe(GameTestHelper h) {
        return TestKit.player(h, "hourglass-foe");
    }

    /** One who is no Beyonder, with so much health. */
    private static Mob mob(GameTestHelper h, float max, float health) {
        Mob mob = TestKit.dummy(h, EntityTypes.PILLAGER, new BlockPos(1, 1, 1));
        BeyonderMobs.roll(mob);                                 // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        return mob;
    }

    private static DamageSource from(ServerPlayer foe) {
        return foe.damageSources().playerAttack(foe);
    }

    /** A blow that nothing keeps off. */
    private static void blow(ServerPlayer foe, ServerPlayer victim, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer(victim.level(), from(foe), amount);
    }

    private static Wielder wielder(ServerPlayer p) {
        return UniquenessTestKit.wielder(p, U);
    }

    /** Equilibrium now, among those next to them only, and all of it at once. */
    private static boolean even(ServerPlayer p) {
        double before = HourglassTuning.EQUILIBRIUM_RADIUS;
        HourglassTuning.EQUILIBRIUM_RADIUS = SMALL;
        try {
            if (!Equilibrium.tryNow(wielder(p))) return false;
            SecondLawEnd.finishEven(p);
            return true;
        } finally {
            HourglassTuning.EQUILIBRIUM_RADIUS = before;
        }
    }

    // =========================
    // Pending Approval
    // =========================

    /** A big hit does nothing yet, a small one right after it lands, and three seconds later the big one does, once. */
    private static void late(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        wielder(p).cooldown(Equilibrium.READY, 1200);                 // it has tests of its own: it would raise them here
        blow(foe, p, 10);
        h.assertTrue(p.getHealth() == 20 && FiledDamage.waiting(p).size() == 1, "It is held back: " + p.getHealth());
        h.assertTrue(FiledHits.pending(p) == 10, "Ten are pending");
        h.assertTrue(HourglassFoes.inFight(p), "They were struck, so it is a fight");
        p.hurtServer(p.level(), from(foe), 3);
        h.assertTrue(TestKit.near(p.getHealth(), 17, .01), "A scratch in the moment after it lands: " + p.getHealth());
        h.runAfterDelay(DUE - 10, () -> h.assertTrue(TestKit.near(p.getHealth(), 17, .01), "Not yet"));
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 7, .01), "It came due whole: " + p.getHealth());
            h.assertTrue(FiledDamage.waiting(p).isEmpty() && FiledHits.pending(p) == 0, "And was not filed again");
        });
        h.runAfterDelay(2 * DUE + 10, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 7, .01), "It landed once");
            h.succeed();
        });
    }

    /** FILED_DODGE_BLOCKS away it never lands; a block less is not enough. */
    private static void moved(GameTestHelper h) {
        ServerPlayer far = bearer(h, Hold.HAND, LastHourglass.SEALED), near = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        blow(foe, far, 10);
        blow(foe, near, 10);
        far.setPos(far.getX(), far.getY() + HourglassTuning.FILED_DODGE_BLOCKS + .1, far.getZ());
        near.setPos(near.getX(), near.getY() + HourglassTuning.FILED_DODGE_BLOCKS - 1, near.getZ());
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(far.getHealth() == 20 && FiledDamage.waiting(far).isEmpty(), "Denied: " + far.getHealth());
            h.assertTrue(TestKit.near(near.getHealth(), 10, .01), "A block less does not deny it: " + near.getHealth());
            h.succeed();
        });
    }

    /** Only moving denies it. */
    private static void deadAttacker(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        blow(foe, p, 10);
        foe.kill(foe.level());
        h.assertTrue(!foe.isAlive(), "The attacker is dead");
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 10, .01), "Their last blow still lands: " + p.getHealth());
            h.succeed();
        });
    }

    /** Which blows are big and somebody's. */
    private static void which(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h), without = foe(h);
        var sources = p.level().damageSources();
        h.assertTrue(FiledHits.isFiled(p, from(foe), 8) && !FiledHits.isFiled(p, from(foe), 7.9f), "Eight is big for 20 health");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        h.assertTrue(!FiledHits.isFiled(p, from(foe), 29) && FiledHits.isFiled(p, from(foe), 30), "For 100 health it is thirty");
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        p.setHealth(20);
        h.assertTrue(!FiledHits.isFiled(p, from(p), 10), "Not their own blows");
        h.assertTrue(!FiledHits.isFiled(p, sources.thorns(foe), 10), "Not thorns");
        h.assertTrue(!FiledHits.isFiled(p, U.damage(p.level()), 10), "Not its own price");
        h.assertTrue(!FiledHits.isFiled(without, from(foe), 10), "Nobody's without the hourglass");
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), sources.generic(), 10);
        h.assertTrue(TestKit.near(p.getHealth(), 10, .01) && FiledDamage.waiting(p).isEmpty(), "What nobody dealt lands at once: " + p.getHealth());
        blow(foe, without, 10);
        h.assertTrue(without.getHealth() < 20, "And so does a blow at anyone else");
        h.succeed();
    }

    /** In the bag it waits half as long. */
    private static void dormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, LastHourglass.SEALED), foe = foe(h);
        blow(foe, p, 10);
        h.assertTrue(p.getHealth() == 20 && FiledDamage.waiting(p).size() == 1, "Dormant, it still files");
        h.assertTrue(FiledDamage.waiting(p).getFirst().ticksLeft() == DUE / 2, "For half as long");
        h.runAfterDelay(DUE / 2 + 5, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 10, .01), "It has landed: " + p.getHealth());
            h.succeed();
        });
    }

    /** The moment after a filed blow keeps off other big ones, as after any blow, and never the small ones. */
    private static void safety(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        blow(foe, p, 10);
        p.hurtServer(p.level(), from(foe), 9);
        h.assertTrue(FiledHits.pending(p) == 10, "A lighter big one in the same moment does not count");
        p.hurtServer(p.level(), from(foe), 14);
        h.assertTrue(FiledHits.pending(p) == 14, "Of a heavier one only what it is more: " + FiledHits.pending(p));
        p.hurtServer(p.level(), p.level().damageSources().generic(), 2);
        h.assertTrue(TestKit.near(p.getHealth(), 18, .01), "What nobody files hurts as ever: " + p.getHealth());
        blow(foe, p, 10);
        h.assertTrue(FiledHits.pending(p) == 24, "A strike that waits for nobody counts whole: " + FiledHits.pending(p));
        p.hurtServer(p.level(), p.level().damageSources().generic(), 2);
        h.assertTrue(TestKit.near(p.getHealth(), 16, .01), "And scratches hurt after that one too: " + p.getHealth());
        h.succeed();
    }

    /** Several wait side by side, and each lands in its turn. */
    private static void several(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        wielder(p).cooldown(Equilibrium.READY, 1200);                 // it has tests of its own: it would raise them here
        blow(foe, p, 8);
        h.runAfterDelay(20, () -> blow(foe, p, 9));
        h.runAfterDelay(25, () -> h.assertTrue(p.getHealth() == 20 && FiledHits.pending(p) == 17, "Two wait: " + FiledHits.pending(p)));
        h.runAfterDelay(DUE + 5, () -> h.assertTrue(TestKit.near(p.getHealth(), 12, .01) && FiledHits.pending(p) == 9, "The first landed: " + p.getHealth()));
        h.runAfterDelay(DUE + 27, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 3, .01) && FiledHits.pending(p) == 0, "And the second: " + p.getHealth());
            h.succeed();
        });
    }

    /** Putting it away files no more, and forgives nothing. */
    private static void putAway(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        blow(foe, p, 8);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        blow(foe, p, 9);
        h.assertTrue(TestKit.near(p.getHealth(), 11, .01) && FiledHits.pending(p) == 8, "The next lands at once: " + p.getHealth());
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(TestKit.near(p.getHealth(), 3, .01), "What was filed still comes due: " + p.getHealth());
            h.succeed();
        });
    }

    /** It lands as any blow does: it kills, and what saves from a killing blow saves from this one, only then. */
    private static void canKill(GameTestHelper h) {
        ServerPlayer dies = bearer(h, Hold.HAND, LastHourglass.SEALED), saved = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        saved.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        blow(foe, dies, 50);
        blow(foe, saved, 50);
        h.assertTrue(dies.isAlive() && saved.isAlive() && saved.getOffhandItem().is(Items.TOTEM_OF_UNDYING), "Nothing is spent when it is filed");
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(!dies.isAlive(), "A killing blow kills when it comes due");
            h.assertTrue(saved.isAlive() && saved.getOffhandItem().isEmpty(), "A totem answers it then");
            h.succeed();
        });
    }

    /** The hourglass's own save answers a killing blow when it comes due, and not when it is struck. */
    private static void oneVirus(GameTestHelper h) {
        for (int x = 0; x < 3; x++)
            for (int z = 0; z < 3; z++) TestKit.setBlock(h, new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        Mob host = mob(h, 40, 40);
        h.assertTrue(LivingSand.infect(p, host), "It is sick");
        blow(foe, p, 50);
        h.assertTrue(p.getHealth() == 20 && host.isAlive() && OneVirus.ready(p), "Nothing yet");
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(p.isAlive() && !OneVirus.ready(p) && !host.isAlive(), "They stand up out of the sick one: " + p.getHealth());
            h.assertTrue(FiledHits.pending(p) == 0, "And the blow is spent");
            h.succeed();
        });
    }

    /** A filing cast at the attacker comes before the hourglass's. */
    private static void castFirst(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        FiledHits.open(p);
        FiledDamage cast = FiledDamage.on(foe).against(victim -> victim == p).due(33).start();
        blow(foe, p, 10);
        h.assertTrue(FiledDamage.waiting(p).size() == 1 && FiledDamage.waiting(p).getFirst().ticksLeft() == 33, "One blow, one filing: the one that was cast");
        cast.drop();
        h.assertTrue(FiledDamage.waiting(p).isEmpty(), "Dropped");
        blow(foe, p, 10);
        h.assertTrue(FiledDamage.waiting(p).size() == 1 && FiledDamage.waiting(p).getFirst().ticksLeft() == DUE, "Then the hourglass's");
        h.succeed();
    }

    // =========================
    // Passed Down
    // =========================

    /** Half of it, a quarter dormant, and a boss loses 8% at most and never dies of it. */
    private static void passedDownShare(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED), bag = bearer(h, Hold.INVENTORY, LastHourglass.UNSEALED);
        Mob heir = mob(h, 100, 100), boss = mob(h, 1000, 1000), frail = mob(h, 10, 2);
        h.assertTrue(FiledHits.passDown(p, h.getLevel(), heir, 10) == 5 && heir.getHealth() < 100, "Half goes down");
        h.assertTrue(FiledHits.passDown(bag, h.getLevel(), heir, 10) == 2.5f, "A quarter, dormant");
        h.assertTrue(TestKit.near(FiledHits.passDown(p, h.getLevel(), boss, 1000), 80, .01) && TestKit.near(boss.getHealth(), 920, .01), "A boss: 8%: " + boss.getHealth());
        boss.setHealth(5);
        h.assertTrue(TestKit.near(FiledHits.passDown(p, h.getLevel(), boss, 1000), 4, .01) && boss.isAlive() && boss.getHealth() >= 1, "Never its last: " + boss.getHealth());
        h.assertTrue(FiledHits.passDown(p, h.getLevel(), boss, 1000) == 0, "Then it takes nothing");
        FiledHits.passDown(p, h.getLevel(), frail, 40);
        h.assertTrue(!frail.isAlive() && frail.getLastHurtByMob() == p, "Anyone else may die of it, and it is the holder's doing");
        h.assertTrue(!FiledHits.isPassingDown(), "It is over");
        h.succeed();
    }

    /** With somebody sick near and the glass broken, half of a filed hit is theirs. Sealed, or with nobody sick, none is. */
    private static void passedDown(GameTestHelper h) {
        ServerPlayer open = bearer(h, Hold.HAND, LastHourglass.UNSEALED), sealed = bearer(h, Hold.HAND, LastHourglass.SEALED),
                alone = bearer(h, Hold.HAND, LastHourglass.UNSEALED), foe = foe(h);
        Mob heir = mob(h, 100, 100);
        h.assertTrue(LivingSand.infect(open, heir) && LivingSand.infect(sealed, heir), "It is sick with both their sands");
        h.assertTrue(FiledHits.sickest(open) == heir && FiledHits.sickest(alone) == null, "The sickest near, of their own disease");
        for (ServerPlayer p : List.of(open, sealed, alone)) blow(foe, p, 10);
        h.runAfterDelay(DUE + 5, () -> {
            h.assertTrue(TestKit.near(open.getHealth(), 15, .1) && heir.getHealth() < 100, "Half each: " + open.getHealth() + ", " + heir.getHealth());
            h.assertTrue(TestKit.near(sealed.getHealth(), 10, .1), "Sealed, nothing goes down: " + sealed.getHealth());
            h.assertTrue(TestKit.near(alone.getHealth(), 10, .1), "Nobody sick: all of it: " + alone.getHealth());
            h.succeed();
        });
    }

    // =========================
    // Equilibrium
    // =========================

    /** To the share they have on average: who has more comes down, who has less stays, nobody dies; then not for a minute. */
    private static void evens(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        Mob full = mob(h, 100, 100), low = mob(h, 100, 5);
        p.setHealth(4);
        h.assertTrue(even(p), "It happens");
        float mean = (0.2f + 1 + 0.05f) / 3;
        h.assertTrue(TestKit.near(p.getHealth(), 20 * mean, .1), "The holder rises to it: " + p.getHealth());
        h.assertTrue(TestKit.near(full.getHealth(), 100 * mean, .5), "The full one comes down to it: " + full.getHealth());
        h.assertTrue(TestKit.near(low.getHealth(), 5), "Who is below the average is left as they are: " + low.getHealth());
        p.setHealth(1);
        full.setHealth(100);
        h.assertTrue(!even(p) && Equilibrium.waits(p) > 1100, "Not again for a minute: " + Equilibrium.waits(p));
        wielder(p).state().remove(Equilibrium.READY);
        low.setHealth(.5f);
        p.setHealth(.5f);
        h.assertTrue(even(p) && full.isAlive() && full.getHealth() >= 1 && low.isAlive() && low.getHealth() == .5f, "Nobody dies of it");
        h.succeed();
    }

    /** Dormant, everyone goes half the way. */
    private static void evensDormant(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.INVENTORY, LastHourglass.SEALED);
        Mob full = mob(h, 100, 100);
        p.setHealth(4);
        h.assertTrue(even(p), "It happens");
        h.assertTrue(TestKit.near(p.getHealth(), 8, .1) && TestKit.near(full.getHealth(), 80, .5), "Half the way to 60%: " + p.getHealth() + ", " + full.getHealth());
        h.succeed();
    }

    /** Nobody there, or nobody better off: it is not spent. It comes as soon as it helps, and not once they are above again. */
    private static void evenWaits(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        double before = HourglassTuning.EQUILIBRIUM_RADIUS;
        HourglassTuning.EQUILIBRIUM_RADIUS = SMALL;
        try {
            p.setHealth(6);
            Equilibrium.dropped(wielder(p));
            h.assertTrue(Equilibrium.waits(p) == 0 && p.getHealth() == 6, "Nobody to share with");
            Mob foe = mob(h, 100, 20);
            Equilibrium.BOON.second(wielder(p));
            h.assertTrue(Equilibrium.waits(p) == 0 && p.getHealth() == 6 && foe.getHealth() == 20, "It would only cost them: it waits");
            p.setHealth(12);
            Equilibrium.BOON.second(wielder(p));
            foe.setHealth(100);
            p.setHealth(6);
            Equilibrium.BOON.second(wielder(p));
            h.assertTrue(Equilibrium.waits(p) == 0, "They had recovered: it takes another blow");
            Equilibrium.dropped(wielder(p));
            SecondLawEnd.finishEven(p);
            h.assertTrue(Equilibrium.waits(p) > 0 && TestKit.near(p.getHealth(), 13, .1), "Now: " + p.getHealth());
        } finally {
            HourglassTuning.EQUILIBRIUM_RADIUS = before;
        }
        h.succeed();
    }

    /** A boss gives 8% at most; the holder gets their whole share all the same. */
    private static void evenBoss(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED);
        Mob boss = mob(h, 1000, 1000);
        h.assertTrue(HourglassFoes.isBoss(boss), "It is a boss");
        p.setHealth(4);
        h.assertTrue(even(p), "It happens");
        h.assertTrue(TestKit.near(boss.getHealth(), 920, 1), "A boss gives 8%: " + boss.getHealth());
        h.assertTrue(TestKit.near(p.getHealth(), 12, .1), "The holder rises to the middle: " + p.getHealth());
        h.succeed();
    }

    /** No ban on healing has a say in it: it is not healing. */
    private static void evenNoHealing(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob full = mob(h, 100, 100);
        if (!ruled) {
            ruled = true;
            OneWay.addRule(e -> HELD.contains(e.getUUID()));
        }
        HELD.add(p.getUUID());
        h.addCleanup(ok -> HELD.remove(p.getUUID()));
        NoHeal.apply(p, 200);
        Rot.addExactly(p, null, 60);
        p.setHealth(4);
        OneWay.check(p);
        p.heal(5);
        h.assertTrue(Healing.apply(p, 5) == 0 && p.getHealth() == 4, "Nothing heals them: " + p.getHealth());
        h.assertTrue(even(p), "It happens");
        OneWay.check(p);
        h.assertTrue(TestKit.near(p.getHealth(), 12, .1), "Moved health comes in and stays: " + p.getHealth());
        p.setHealth(18);
        OneWay.check(p);
        h.assertTrue(TestKit.near(p.getHealth(), 12, .1), "Health that is put back does not: " + p.getHealth());
        h.assertTrue(full.getHealth() < 100, "Somebody paid for it");
        h.succeed();
    }

    /** The whole way: a real blow takes them below 40%, and within two seconds they have risen. */
    private static void evenBlow(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.SEALED), foe = foe(h);
        Mob full = mob(h, 100, 100);
        p.setHealth(9);
        blow(foe, p, 3);
        h.assertTrue(TestKit.near(p.getHealth(), 6, .01), "Below 40%: " + p.getHealth());
        h.runAfterDelay(HourglassTuning.EQUILIBRIUM_TICKS + 15, () -> {
            h.assertTrue(p.getHealth() > 10 && full.getHealth() < 100, "Evened out: " + p.getHealth() + ", " + full.getHealth());
            h.assertTrue(Equilibrium.waits(p) > 0, "And spent");
            h.succeed();
        });
    }

    /** Unsealed: as many good effects as the one who has the most, of theirs, capped; the harmful ones stay where they are. */
    private static void great(GameTestHelper h) {
        ServerPlayer p = bearer(h, Hold.HAND, LastHourglass.UNSEALED), sealed = bearer(h, Hold.HAND, LastHourglass.SEALED);
        Mob rich = mob(h, 100, 100), poor = mob(h, 100, 100);
        rich.addEffect(new MobEffectInstance(MobEffects.STRENGTH, MobEffectInstance.INFINITE_DURATION, 3));
        rich.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 4000, 0));
        rich.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1));
        rich.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0));
        poor.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        p.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 0));
        h.assertTrue(Equilibrium.goodEffects(rich).size() == 3, "Three good ones");
        p.setHealth(4);
        h.assertTrue(even(p), "It happens");
        h.assertTrue(Equilibrium.goodEffects(p).size() == 3 && p.hasEffect(MobEffects.HASTE), "Never fewer than theirs");
        MobEffectInstance strength = p.getEffect(MobEffects.STRENGTH);
        h.assertTrue(strength != null && strength.getAmplifier() == HourglassTuning.GREAT_EFFECT_AMPLIFIER && !strength.isInfiniteDuration()
                && strength.getDuration() <= HourglassTuning.GREAT_EFFECT_SECONDS * 20, "The strongest first, but capped");
        h.assertTrue(p.hasEffect(MobEffects.SPEED) && p.getEffect(MobEffects.SPEED).getDuration() <= 100, "No longer than theirs");
        h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS) && rich.hasEffect(MobEffects.STRENGTH), "Only the good ones, and they keep theirs");
        List<LivingEntity> foes = List.of(rich, poor);
        h.assertTrue(Equilibrium.evenEffects(p, foes, 1) == 0, "Even is even");
        TestKit.health(rich, 100, 100);
        sealed.setHealth(4);
        h.assertTrue(even(sealed) && Equilibrium.goodEffects(sealed).isEmpty(), "Sealed, only health");
        h.succeed();
    }
}
