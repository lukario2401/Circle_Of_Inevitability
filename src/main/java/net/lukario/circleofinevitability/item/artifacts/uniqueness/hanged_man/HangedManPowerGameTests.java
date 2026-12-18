package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Cooldowns;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man.SoulPower.Soul;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** The Hanged Man's soul powers (part 4): what a Beyonder soul lends, R's wait, and the passives of slotted souls. */
public final class HangedManPowerGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("hanged_man_powers_abilities", () -> HangedManPowerGameTests::abilities);
        FUNCTIONS.register("hanged_man_powers_no_pathway", () -> HangedManPowerGameTests::noPathway);
        FUNCTIONS.register("hanged_man_powers_cooldown", () -> HangedManPowerGameTests::cooldown);
        FUNCTIONS.register("hanged_man_powers_passives", () -> HangedManPowerGameTests::passives);
        FUNCTIONS.register("hanged_man_powers_from_mob", () -> HangedManPowerGameTests::fromMob);
        FUNCTIONS.register("hanged_man_powers_core_hooks", () -> HangedManPowerGameTests::coreHooks);
    }

    private HangedManPowerGameTests() {}

    /** A Key Of Stars soul lends its whole soul (every key form and wheel entry it reaches); a stronger one more; R takes its best. */
    private static void abilities(GameTestHelper h) {
        TestKit.room(h);
        Soul weak = Soul.of(EntityTypes.HUSK, 25f, "Key Of Stars", 9, 0);
        Soul strong = Soul.of(EntityTypes.HUSK, 60f, "Key Of Stars", 4, 0);
        List<AbilityCatalog.Power> few = HangedManPowers.abilitiesOf(weak);
        List<AbilityCatalog.Power> many = HangedManPowers.abilitiesOf(strong);
        h.assertTrue(!few.isEmpty(), "A Sequence 9 Key Of Stars soul lends at least Door Opening");
        h.assertTrue(many.equals(AbilityCatalog.soulPowers("Key Of Stars", 4)), "The same powers Grazing takes from such a soul");
        for (AbilityCatalog.Power a : many) {
            h.assertTrue("Key Of Stars".equals(a.cast().pathway()), "Only its own Pathway: " + a.name());
            h.assertTrue(a.sequence() >= 4, "Only what Sequence 4 reaches: " + a.name());
        }
        h.assertTrue(many.size() >= few.size() && many.containsAll(few), "A stronger soul lends everything a weaker one does");
        AbilityCatalog.Power best = HangedManPowers.abilityOf(strong);
        for (AbilityCatalog.Power a : many) h.assertTrue(best.sequence() <= a.sequence(), "R casts its strongest by default");
        AbilityCatalog.Power first = HangedManPowers.abilityOf(strong.choosing(0));
        h.assertTrue(first.id().equals(many.get(0).id()), "A choice picks that ability");
        h.assertTrue(HangedManPowers.of(strong).castable(), "Its power can be cast with R");
        ServerPlayer viewer = TestKit.player(h, "hm-describe");
        boolean described = false;
        for (AbilityCatalog.Power a : many) described |= a.cast().entry() != null && !HangedManPowers.describe(viewer, a).isEmpty();
        h.assertTrue(described, "Wheel abilities show their own description on hover");
        h.succeed();
    }

    /** A soul with no Pathway gives nothing and R refuses it. */
    private static void noPathway(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "hm-nopath");
        Soul plain = new Soul(EntityTypes.ZOMBIE, 20f, null, -1, -1, 0);
        h.assertFalse(plain.isBeyonder(), "A plain soul is no Beyonder");
        h.assertTrue(HangedManPowers.abilitiesOf(plain).isEmpty(), "It lends no ability");
        h.assertTrue(HangedManPowers.passivesOf(plain).isEmpty(), "It gives no passive");
        h.assertFalse(HangedManPowers.of(plain).castable(), "Nothing to cast");
        h.assertFalse(HangedManPowers.cast(p, plain), "R refuses it");
        h.succeed();
    }

    /** No waits (luka, 2026-12-18): a soul casts even with an old wait under its key. Turned back on, waits grow with the Sequence. */
    private static void cooldown(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "hm-cooldown");
        Soul nine = Soul.of(EntityTypes.HUSK, 25f, "Hand Of Order", 9, 1);
        Soul zero = Soul.of(EntityTypes.WITHER, 600f, "Hand Of Order", 0, 1);
        h.assertTrue(HangedManPowers.cooldownOf(nine) == HangedManPowers.COOLDOWN_BASE, "Sequence 9 waits the base time");
        h.assertTrue(HangedManPowers.cooldownOf(zero) == HangedManPowers.COOLDOWN_BASE + 9 * HangedManPowers.COOLDOWN_PER_SEQUENCE,
                "Sequence 0 waits the longest");
        h.assertTrue(HangedManPowers.cooldownOf(zero) == 0, "No cooldowns by default");
        String key = HangedManPowers.cooldownKey(nine);
        h.assertTrue(key.equals("hanged_man_soul_1"), "One wait per slot");
        int base = HangedManPowers.COOLDOWN_BASE;
        HangedManPowers.COOLDOWN_BASE = 100;
        try {
            Cooldowns.start(p, key, 200);
            h.assertFalse(HangedManPowers.cast(p, nine), "With waits on, a soul still waiting does not cast");
        } finally {
            HangedManPowers.COOLDOWN_BASE = base;
            Cooldowns.reset(p, key);
        }
        h.succeed();
    }

    /** A slotted Hand Of God soul gives its Strength I (its Sequence 9 passive) to a player of no Pathway. */
    private static void passives(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h, "hm-passives");
        Soul soul = Soul.of(EntityTypes.HUSK, 25f, "Hand Of God", 9, 0);
        h.assertTrue(HangedManPowers.of(soul).hasPassives(), "A Hand Of God soul gives passives");
        Function<ServerPlayer, List<Soul>> real = HangedManPowers.slottedSource();
        HangedManPowers.setSlotted(who -> who == p ? List.of(soul) : real.apply(who));
        h.addCleanup(ok -> HangedManPowers.setSlotted(real));
        h.assertTrue(HangedManPowers.slotted(p).size() == 1, "The test soul is slotted");
        HangedManPowerEvents.tickSlotted(p, h.getLevel());
        h.assertTrue(p.hasEffect(MobEffects.STRENGTH), "Its Strength I is on the wielder");
        h.succeed();
    }

    /** Soul.of(mob) reads a Beyonder mob's Pathway and Sequence, and a plain mob's soul has none. */
    private static void fromMob(GameTestHelper h) {
        TestKit.room(h);
        Mob plain = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1));
        BeyonderMobs.clear(plain);
        h.assertFalse(Soul.of(plain, 0).isBeyonder(), "A plain husk's soul has no Pathway");
        Mob beyonder = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2));
        BeyonderMobs.make(beyonder, "Star Dragon", 7);
        Soul soul = Soul.of(beyonder, 2);
        h.assertTrue(soul.isBeyonder() && "Star Dragon".equals(soul.pathway()) && soul.sequence() == 7, "It keeps Star Dragon 7");
        h.assertTrue(soul.slot() == 2 && soul.type() == EntityTypes.HUSK, "And its slot and kind");
        h.succeed();
    }

    /** The glove's R goes through the powers: a Key Of Stars soul is an active, a soul with no Pathway is not. */
    private static void coreHooks(GameTestHelper h) {
        TestKit.room(h);
        HangedManPowers.hookIntoCore();
        HangedManSoul stars = new HangedManSoul(java.util.UUID.randomUUID(), "minecraft:husk", "Husk", 25f, false,
                "Key Of Stars", 9, HangedManSoul.State.IN, null, false, 0L, new net.minecraft.nbt.CompoundTag());
        HangedManSoul plain = new HangedManSoul(java.util.UUID.randomUUID(), "minecraft:husk", "Husk", 20f, false,
                "", -1, HangedManSoul.State.IN, null, false, 0L, new net.minecraft.nbt.CompoundTag());
        h.assertTrue(HangedManSouls.Hooks.isActive.test(stars), "A Key Of Stars soul's power goes on R");
        h.assertFalse(HangedManSouls.Hooks.isActive.test(plain), "A soul with no Pathway has nothing for R");
        Soul as = HangedManPowers.toSoul(stars, 1);
        h.assertTrue("Key Of Stars".equals(as.pathway()) && as.sequence() == 9 && as.slot() == 1
                && as.type() == EntityTypes.HUSK, "The core's soul keeps its Pathway, Sequence, kind and slot");
        h.succeed();
    }
}
