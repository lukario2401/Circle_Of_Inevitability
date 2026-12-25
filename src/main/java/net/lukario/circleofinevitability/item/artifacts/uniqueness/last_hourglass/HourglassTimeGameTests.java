package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawGlass;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.HeldActions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.UseWard;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.Hours.Hour;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for Long Fight, No Outcome, River's Pace and Obsolete (part 3), and for what they stand on:
 * combat/WhatHit and combat/UseWard. Run with -PonlyTests=last_hourglass_time.
 */
public final class HourglassTimeGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_time_one_use", () -> HourglassTimeGameTests::oneUse);
        FUNCTIONS.register("last_hourglass_time_long_fight", () -> HourglassTimeGameTests::longFight);
        FUNCTIONS.register("last_hourglass_time_long_fight_asleep", () -> HourglassTimeGameTests::longFightAsleep);
        FUNCTIONS.register("last_hourglass_time_no_outcome", () -> HourglassTimeGameTests::noOutcome);
        FUNCTIONS.register("last_hourglass_time_no_outcome_others", () -> HourglassTimeGameTests::noOutcomeOthers);
        FUNCTIONS.register("last_hourglass_time_no_outcome_chance", () -> HourglassTimeGameTests::noOutcomeChance);
        FUNCTIONS.register("last_hourglass_time_obsolete", () -> HourglassTimeGameTests::obsolete);
        FUNCTIONS.register("last_hourglass_time_obsolete_boss", () -> HourglassTimeGameTests::obsoleteBoss);
        FUNCTIONS.register("last_hourglass_time_obsolete_ends", () -> HourglassTimeGameTests::obsoleteEnds);
        FUNCTIONS.register("last_hourglass_time_obsolete_filed", () -> HourglassTimeGameTests::obsoleteFiled);
        FUNCTIONS.register("last_hourglass_time_river", () -> HourglassTimeGameTests::river);
    }
    private HourglassTimeGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final int DUSK = Hour.DUSK.start();
    private static final String UNARMED = "blow/unarmed";

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer holder(GameTestHelper h, Hold hold, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "glass-time-test");
        h.addCleanup(ok -> {
            LongFight.end(p);
            RiversPace.end(p);
            Obsolete.forget(p);
        });
        return p;
    }

    /** Unsealed, and Dusk has come in the fight with this one. */
    private static void dusk(ServerPlayer p, LivingEntity foe) {
        Hours.engage(p, foe);
        Hours.skip(p, DUSK);
    }

    /** Bare-handed, no Beyonder. */
    private static Mob husk(GameTestHelper h, float health) {
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), health, health);
        BeyonderMobs.roll(husk);                                                        // now, not on its first tick: then it stays what it is
        BeyonderMobs.clear(husk);
        husk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return husk;
    }

    private static <T extends UniquenessBoon> void second(ServerPlayer p, Class<T> boon) {
        UniquenessTestKit.boon(U, boon).second(UniquenessTestKit.wielder(p, U));
    }

    /** What one blow of its hands takes from them. */
    private static float blow(Mob by, ServerPlayer p) {
        float before = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.level().damageSources().mobAttack(by), 1f);
        float lost = before - p.getHealth();
        p.setHealth(p.getMaxHealth());
        return lost;
    }

    /** An ability that strikes, in 'cast'; the mob is made a Beyonder who has it. */
    private static boolean casts(Mob mob, LivingEntity target, MobAbility.Cast cast) {
        BeyonderMobs.make(mob, "Justiciar", 7);
        MobAbility ability = MobAbility.of("Justiciar", 1, MobAbility.NORMAL).named("Test Bolt").entry("hourglass_test").sequence(9).cost(0).range(16).cast(cast);
        return MobCasting.forceCast(mob, ability, target, (ServerLevel) mob.level()) == MobCasting.Refusal.NONE;
    }

    /** With this chance, whatever the Sequences: 10 is certain, 0 never. */
    private static void chance(float chance, Runnable run) {
        float before = HourglassTuning.NO_OUTCOME_CHANCE;
        HourglassTuning.NO_OUTCOME_CHANCE = chance;
        try {
            run.run();
        } finally {
            HourglassTuning.NO_OUTCOME_CHANCE = before;
        }
    }

    // =========================
    // What hit
    // =========================

    /** Everything a cast does, later too, is one use of it; a blow is another thing. */
    private static void oneUse(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "what-hit-test");
        Mob husk = husk(h, 40);
        List<WhatHit.Use> reached = new ArrayList<>();
        List<Integer> asked = new ArrayList<>();
        UseWard.Ward ward = new UseWard.Ward() {
            @Override public boolean guards(LivingEntity victim) { return victim == p; }
            @Override public float through(LivingEntity victim, LivingEntity by, WhatHit.Use use) {
                asked.add(1);
                return use.isAbility() ? .5f : 1;
            }
            @Override public void reached(LivingEntity victim, LivingEntity by, WhatHit.Use use, float through) { reached.add(use); }
        };
        UseWard.add(ward);
        h.addCleanup(ok -> UseWard.remove(ward));
        h.assertTrue(blow(husk, p) > 0 && reached.size() == 1 && reached.getFirst().id().equals(UNARMED), "A blow of bare hands: " + reached);
        h.assertTrue(casts(husk, p, (mob, target, sl) -> {
            Spells.strike(mob, target, 1);
            Spells.strike(mob, target, 1);
            Later.run(sl, 5, () -> Spells.strike(mob, target, 1));
            return true;
        }), "It went off");
        h.assertTrue(WhatHit.now() == null && reached.size() == 2 && reached.get(1).kind() == WhatHit.Kind.ABILITY && reached.get(1).name().equals("Test Bolt"), "One cast: " + reached);
        h.runAfterDelay(8, () -> {
            h.assertTrue(reached.size() == 2 && asked.size() == 2, "Its later strike is still that cast: " + reached);
            h.succeed();
        });
    }

    // =========================
    // Long Fight
    // =========================

    /** Slow, rust, Old Age, each at its time; and all of it back when the fight with that foe is over. Sealed. */
    private static void longFight(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Mob husk = husk(h, 60), fresh = husk(h, 60);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        husk.setItemInHand(InteractionHand.MAIN_HAND, axe);
        int armor = husk.getArmorValue();
        Hours.engage(p, husk);
        Hours.skip(p, HourglassTuning.LONG_SLOWS_AT * 20 - 1);
        second(p, LongFight.class);
        h.assertTrue(Tempo.of(husk) == 1, "Not yet");
        Hours.skip(p, 1);
        Hours.engage(p, fresh);
        second(p, LongFight.class);
        h.assertTrue(TestKit.near(Tempo.of(husk), HourglassTuning.LONG_SLOW) && Tempo.of(fresh) == 1, "It slows, the new one does not: " + Tempo.of(husk));
        Hours.skip(p, (HourglassTuning.LONG_RUSTS_AT - HourglassTuning.LONG_SLOWS_AT) * 20);
        for (int i = 0; i < HourglassTuning.RUST_FULL_SECONDS; i++) second(p, LongFight.class);
        ItemStack held = husk.getMainHandItem();
        h.assertTrue(held.getDamageValue() > 0 && held.getDamageValue() < held.getMaxDamage(), "Its axe rusts: " + held.getDamageValue());
        h.assertTrue(TestKit.near(Enfeebled.cut(husk), HourglassTuning.RUST_BLOWS) && (armor < 2 || husk.getArmorValue() < armor), "Its blows and armour are weaker");
        h.assertTrue(!SecondLawGlass.isAging(husk), "Still young");
        Hours.skip(p, (HourglassTuning.LONG_OLD_AGE_AT - HourglassTuning.LONG_RUSTS_AT) * 20);
        second(p, LongFight.class);
        h.assertTrue(SecondLawGlass.isAging(husk), "Old Age");
        Hours.rest(p, HourglassTuning.FOE_FORGET_SECONDS * 20);
        second(p, LongFight.class);
        h.assertTrue(!SecondLawGlass.isAging(husk) && Tempo.of(husk) == 1 && Enfeebled.ticksLeft(husk, LongFight.NAME) == 0
                && husk.getMainHandItem().getDamageValue() == 0 && husk.getArmorValue() == armor, "The fight is over: all of it is back");
        Hours.engage(p, husk);
        Hours.skip(p, HourglassTuning.LONG_OLD_AGE_AT * 20);
        second(p, LongFight.class);
        h.assertTrue(Tempo.of(husk) < 1 && !SecondLawGlass.isAging(husk), "Old Age does not come again so soon");
        LastHourglass.end(p, LastHourglass.End.SEALED);
        h.assertTrue(Tempo.of(husk) < 1, "Sealing is not the end of it");
        LastHourglass.end(p, LastHourglass.End.PUT_AWAY);
        h.assertTrue(Tempo.of(husk) == 1, "Putting it away is");
        h.succeed();
    }

    /** Asleep every step takes twice as long; a boss is slowed half as much. */
    private static void longFightAsleep(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.INVENTORY, LastHourglass.SEALED);
        Mob husk = husk(h, 60), boss = husk(h, 500);
        Hours.engage(p, husk);
        Hours.engage(p, boss);
        Hours.skip(p, HourglassTuning.LONG_SLOWS_AT * 20);
        second(p, LongFight.class);
        h.assertTrue(Tempo.of(husk) == 1, "Asleep it takes longer");
        Hours.skip(p, HourglassTuning.LONG_SLOWS_AT * 20);
        second(p, LongFight.class);
        h.assertTrue(TestKit.near(Tempo.of(husk), HourglassTuning.LONG_SLOW), "Twice as long");
        h.assertTrue(TestKit.near(Tempo.of(boss), (1 + HourglassTuning.LONG_SLOW) / 2), "A boss half as much: " + Tempo.of(boss));
        h.succeed();
    }

    // =========================
    // No Outcome
    // =========================

    /** A cast at the holder alone does not happen; blows always do, arrows too; and what bears no chance lands. */
    private static void noOutcome(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Mob husk = husk(h, 40);
        List<String> ran = new ArrayList<>();
        MobAbility.Cast bolt = (mob, target, sl) -> {
            ran.add("bolt");
            Spells.strike(mob, target, 2);
            Root.apply(target, 40, RootRestriction.MOVE);
            return true;
        };
        double alone = UseWard.ALONE;
        UseWard.ALONE = 1;                                                              // the next test's creatures are none of ours
        try {
            chance(10, () -> {
                h.assertTrue(blow(husk, p) > 0, "A blow is no ability");
                float before = p.getHealth();
                h.assertTrue(casts(husk, p, bolt) && p.getHealth() == before && !Root.isRooted(p), "The cast came to nothing");
                h.assertTrue(ran.isEmpty(), "It never happened");
                CastContext.run(p, "test/own", () -> {
                    p.invulnerableTime = 0;
                    p.hurtServer(p.level(), p.level().damageSources().magic(), 1f);
                    return true;
                });
                h.assertTrue(p.getHealth() < before, "Their own harm stays theirs");
                p.setHealth(p.getMaxHealth());
            });
            chance(0, () -> {
                float before = p.getHealth();
                h.assertTrue(casts(husk, p, bolt) && ran.size() == 1 && p.getHealth() < before && Root.has(p, RootRestriction.MOVE), "Without luck all of it lands");
            });
        } finally {
            UseWard.ALONE = alone;
        }
        Root.remove(p);
        h.succeed();
    }

    /** With others in it the cast happens: to them whole, to the holder nothing. A player's cast too. */
    private static void noOutcomeOthers(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        ServerPlayer caster = TestKit.player(h, "glass-caster", new Vec3(1.5, 1, 2.5));
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 1), 40, 40);
        chance(10, () -> {
            float before = p.getHealth();
            CastContext.run(caster, "test/wave", () -> {
                for (int i = 0; i < 3; i++) {
                    Spells.strike(caster, p, 2);
                    Spells.strike(caster, cow, 2);
                }
                Root.apply(p, 100, RootRestriction.MOVE);
                Root.apply(cow, 100, RootRestriction.MOVE);
                return true;
            });
            h.assertTrue(p.getHealth() == before && Root.ticksLeft(p, RootRestriction.MOVE) <= 1, "Nothing of it for the holder");
            h.assertTrue(cow.getHealth() < 40 && Root.ticksLeft(cow, RootRestriction.MOVE) == 100, "All of it for the cow");
            Root.apply(p, 100, RootRestriction.MOVE);
            h.assertTrue(Root.ticksLeft(p, RootRestriction.MOVE) == 100, "Outside that cast a root takes");
        });
        Root.remove(p);
        h.succeed();
    }

    /** Whole in hand, half asleep, less for a caster of a higher Sequence. */
    private static void noOutcomeChance(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.SEALED);
        Mob husk = husk(h, 40);
        h.assertTrue(TestKit.near(NoOutcome.chance(p, husk), HourglassTuning.NO_OUTCOME_CHANCE), "In hand");
        BeyonderMobs.make(husk, "Justiciar", 5);
        double higher = NoOutcome.chance(p, husk);
        h.assertTrue(higher > 0 && higher < HourglassTuning.NO_OUTCOME_CHANCE, "A higher Sequence: " + higher);
        BeyonderMobs.clear(husk);
        ItemStack glass = p.getMainHandItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        h.assertTrue(TestKit.near(NoOutcome.chance(p, husk), HourglassTuning.NO_OUTCOME_CHANCE * HourglassTuning.CARRIED_POWER), "Asleep");
        h.succeed();
    }

    // =========================
    // Obsolete
    // =========================

    /** Three uses, then nothing: of that foe and that weapon alone, for its time; then anew. */
    private static void obsolete(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = husk(h, 40), other = husk(h, 40);
        chance(0, () -> {
            Hours.engage(p, husk);
            Hours.skip(p, Hour.NOON.start());
            blow(husk, p);
            h.assertTrue(Obsolete.uses(p, husk, UNARMED) == 0, "Before Dusk nothing is counted");
        });
        Hours.skip(p, DUSK - Hour.NOON.start());
        for (int i = 0; i < HourglassTuning.OBSOLETE_AFTER; i++) {
            int n = i + 1;
            h.runAfterDelay(n * 2L, () -> {
                h.assertTrue(blow(husk, p) > 0, "Use " + n + " lands");
                blow(husk, p);                                                          // the same tick: the same blow
                h.assertTrue(Obsolete.uses(p, husk, UNARMED) == n, "Counted once: " + Obsolete.uses(p, husk, UNARMED));
            });
        }
        h.runAfterDelay(HourglassTuning.OBSOLETE_AFTER * 2L + 2, () -> {
            h.assertTrue(Obsolete.isObsolete(p, husk, UNARMED) && blow(husk, p) == 0, "Then its hands do nothing");
            h.assertTrue(blow(other, p) > 0, "Another's do");
            husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            h.assertTrue(blow(husk, p) > 0, "So does an axe");
            husk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Obsolete.pass(p, HourglassTuning.OBSOLETE_SECONDS * 20);
        });
        h.runAfterDelay(HourglassTuning.OBSOLETE_AFTER * 2L + 4, () -> {
            h.assertTrue(blow(husk, p) > 0 && Obsolete.uses(p, husk, UNARMED) == 1, "After its time it counts anew");
            h.succeed();
        });
    }

    /** A boss still does some of it. */
    private static void obsoleteBoss(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob boss = husk(h, 500);
        dusk(p, boss);
        float[] whole = {0};
        for (int i = 1; i <= HourglassTuning.OBSOLETE_AFTER; i++) h.runAfterDelay(i * 2L, () -> whole[0] = blow(boss, p));
        h.runAfterDelay(HourglassTuning.OBSOLETE_AFTER * 2L + 2, () -> {
            float now = blow(boss, p);
            h.assertTrue(TestKit.near(Obsolete.leaves(p, boss), HourglassTuning.OBSOLETE_BOSS), "A share is left");
            h.assertTrue(whole[0] > 0 && now > 0 && TestKit.near(now, whole[0] * HourglassTuning.OBSOLETE_BOSS, .05), now + " of " + whole[0]);
            h.succeed();
        });
    }

    /** A big hit that Pending Approval holds back is one use: judged when it strikes, not again when it lands. */
    private static void obsoleteFiled(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = husk(h, 40);
        dusk(p, husk);
        p.hurtServer(p.level(), p.level().damageSources().mobAttack(husk), 10f);
        h.assertTrue(FiledHits.pending(p) > 0 && Obsolete.uses(p, husk, UNARMED) == 1, "Held back, and counted once");
        h.runAfterDelay(HourglassTuning.FILED_TICKS + 5, () -> {
            h.assertTrue(FiledHits.pending(p) == 0 && p.getHealth() < p.getMaxHealth(), "It landed");
            h.assertTrue(Obsolete.uses(p, husk, UNARMED) == 1, "Still one use: " + Obsolete.uses(p, husk, UNARMED));
            h.succeed();
        });
    }

    /** Abilities too; and all is forgotten when the glass is sealed or the fight is over. */
    private static void obsoleteEnds(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = husk(h, 40);
        dusk(p, husk);
        chance(0, () -> {
            for (int i = 0; i < HourglassTuning.OBSOLETE_AFTER; i++) casts(husk, p, (mob, target, sl) -> true);
        });
        String id = "cast/Justiciar/1/hourglass_test";
        h.assertTrue(Obsolete.isObsolete(p, husk, id), "Three casts at them are three uses, whatever they do");
        h.assertTrue(Obsolete.leaves(p, husk) > 0 && Obsolete.leaves(p, husk) <= HourglassTuning.OBSOLETE_GAP_MOST, "A higher Sequence still gets some through");
        LastHourglass.end(p, LastHourglass.End.SEALED);
        h.assertTrue(!Obsolete.isObsolete(p, husk, id) && Obsolete.uses(p, husk, id) == 0, "Sealed: forgotten");
        h.succeed();
    }

    // =========================
    // River's Pace
    // =========================

    /** From Dusk on time jumps for the enemies near and their shots at the holder sink; before and after it does not. */
    private static void river(GameTestHelper h) {
        ServerPlayer p = holder(h, Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = husk(h, 40);
        ServerLevel sl = h.getLevel();
        double radius = HourglassTuning.RIVER_RADIUS;
        HourglassTuning.RIVER_RADIUS = 5;                                               // not as far as the next test
        try {
            Arrow at = new Arrow(sl, husk, new ItemStack(Items.ARROW), null), away = new Arrow(sl, husk, new ItemStack(Items.ARROW), null),
                    own = new Arrow(sl, p, new ItemStack(Items.ARROW), null);
            Vec3 middle = p.getBoundingBox().getCenter();
            for (Arrow arrow : List.of(at, away, own)) arrow.setPos(middle.x, middle.y, middle.z + 4);
            at.setDeltaMovement(0, 0, -1);
            away.setDeltaMovement(0, 0, 1);
            own.setDeltaMovement(0, 0, -1);
            Hours.engage(p, husk);
            Hours.skip(p, DUSK - 1);
            second(p, RiversPace.class);
            h.assertTrue(!RiversPace.carries(husk) && !RiversPace.sinks(at) && Tempo.of(husk) == 1, "Before Dusk time runs as ever");
            Hours.skip(p, 1);
            second(p, RiversPace.class);
            h.assertTrue(RiversPace.carries(husk) && !RiversPace.carries(p) && HeldActions.delay(p) == 0, "The husk's time jumps, the holder's does not");
            h.assertTrue(Tempo.of(husk) != 1 && Tempo.of(p) == 1, "Another speed: " + Tempo.of(husk));
            h.assertTrue(RiversPace.sinks(at) && !RiversPace.sinks(away) && !RiversPace.sinks(own), "Only an enemy's shot at them sinks");
            Hours.rest(p, HourglassTuning.HOURS_FORGET_SECONDS * 20);
            h.assertTrue(!RiversPace.carries(husk) && !RiversPace.sinks(at) && Tempo.of(husk) == 1, "Over with the fight");
        } finally {
            HourglassTuning.RIVER_RADIUS = radius;
        }
        h.succeed();
    }
}
