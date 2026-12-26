package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * How the Beyonder mobs of Sequence 5 to 0 fight: a warning before what kills, one such thing at a time, and an answer to each.
 * Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorMobsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_mob_shriek", () -> PrimogenitorMobsGameTests::shriek);
        FUNCTIONS.register("chaos_primogenitor_mob_open_arms", () -> PrimogenitorMobsGameTests::openArms);
        FUNCTIONS.register("chaos_primogenitor_mob_grip", () -> PrimogenitorMobsGameTests::grip);
        FUNCTIONS.register("chaos_primogenitor_mob_universe", () -> PrimogenitorMobsGameTests::universe);
    }

    private PrimogenitorMobsGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float max, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, max, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** One of this Pathway and what it fights. */
    private static Mob primogenitor(GameTestHelper h, int sequence, float health, Mob target) {
        Mob mob = mob(h, EntityTypes.HUSK, 0.5, 0.5, 100, 100);
        BeyonderMobs.make(mob, ChaosPrimogenitor.PATHWAY, sequence);
        TestKit.health(mob, 100 * 100 / mob.getMaxHealth(), health);                                 // a Beyonder has more: 100 with that
        mob.setNoAi(true);                                                                           // else it casts what it likes in between
        mob.setTarget(target);
        return mob;
    }

    private static MobAbility ability(int key, String entry) {
        return MobAbilities.byId(ChaosPrimogenitor.PATHWAY + "/" + key + "/" + entry);
    }

    private static boolean wants(GameTestHelper h, Mob mob, Mob target, int key, String entry) {
        return ability(key, entry).when().test(mob, target, h.getLevel());
    }

    private static boolean casts(GameTestHelper h, Mob mob, Mob target, int key, String entry) {
        return ability(key, entry).cast().run(mob, target, h.getLevel());
    }

    // =========================
    // The tests
    // =========================

    /** Three curses, a deep breath in which it does nothing else, the shriek, and then it is on the ground. */
    private static void shriek(GameTestHelper h) {
        Mob target = mob(h, EntityTypes.CAVE_SPIDER, 2.5, 2.5, 140, 140);
        Mob mob = primogenitor(h, ChaosPrimogenitor.BANSHEE, 100, target);
        h.addCleanup(ok -> PrimogenitorBanshee.lift(target));
        for (int i = 0; i < PrimogenitorBanshee.CURSES; i++) {
            h.assertFalse(wants(h, mob, target, 5, "death_shriek"), "Not before three curses");
            h.assertTrue(wants(h, mob, target, 5, "weakening_curse") && casts(h, mob, target, 5, "weakening_curse"), "It curses");
        }
        h.assertFalse(wants(h, mob, target, 5, "weakening_curse"), "Three are enough");
        PrimogenitorBanshee.unfold(mob, h.getLevel());
        h.assertTrue(wants(h, mob, target, 5, "death_shriek") && casts(h, mob, target, 5, "death_shriek"), "It breathes in");
        h.assertTrue(MobCasting.whyNot(mob, ability(5, "feathers")) == MobCasting.Refusal.BLOCKED, "And does nothing else, but " + MobCasting.whyNot(mob, ability(5, "feathers")));
        h.assertTrue(target.getHealth() == 140, "Nothing is heard yet");
        h.runAfterDelay(PrimogenitorBanshee.BREATH + 2, () -> h.assertTrue(target.getHealth() < 140, "Now it is"));
        h.runAfterDelay(PrimogenitorBanshee.BREATH + PrimogenitorHigherMobs.LANDS_AFTER + 2, () -> {
            h.assertFalse(PrimogenitorBanshee.hasWings(mob), "It comes down");
            mob.setOnGround(true);
            h.assertFalse(wants(h, mob, target, 5, "wings"), "And is out of breath");
            h.succeed();
        });
    }

    /** It lets itself be struck, and the cry with what it was fed comes three seconds after its warning. */
    private static void openArms(GameTestHelper h) {
        var sl = h.getLevel();
        Mob target = mob(h, EntityTypes.CAVE_SPIDER, 2.5, 2.5, 140, 140);
        Mob mob = primogenitor(h, ChaosPrimogenitor.MOTHER, 100, target);
        h.assertFalse(wants(h, mob, target, 6, "first_cry"), "Nothing to cry with");
        h.assertTrue(wants(h, mob, target, 6, "divine_conception") && casts(h, mob, target, 6, "divine_conception"), "It holds out its arms");
        h.assertTrue(PrimogenitorConception.isWaiting(mob) && Root.has(mob, RootRestriction.MOVE) && PrimogenitorHigherMobs.isWindingUp(mob), "And stands there");
        PrimogenitorMobs.childStruck(mob, target);
        h.assertFalse(PrimogenitorHigherMobs.isWindingUp(mob) || Root.has(mob, RootRestriction.MOVE), "Until a child of its is struck");
        PrimogenitorConception.carry(mob, "winter", sl);
        h.assertTrue(wants(h, mob, target, 6, "first_cry") && casts(h, mob, target, 6, "first_cry"), "It takes a breath");
        h.runAfterDelay(PrimogenitorHigherMobs.CRY_WARNING - 5, () -> h.assertTrue(target.getHealth() == 140 && PrimogenitorConception.nature(mob).equals("winter"), "Three seconds to get ready"));
        h.runAfterDelay(PrimogenitorHigherMobs.CRY_WARNING + 3, () -> {
            h.assertTrue(target.getHealth() < 140 && PrimogenitorConception.nature(mob).isEmpty(), "Then it cries");
            h.succeed();
        });
    }

    /** The hand on a life lets go when a child is struck. Left alone, it pulls after three seconds. */
    private static void grip(GameTestHelper h) {
        Mob target = mob(h, EntityTypes.CAVE_SPIDER, 2.5, 2.5, 100, 100);
        Mob mob = primogenitor(h, ChaosPrimogenitor.VALLEY_GOD, 100, target);
        h.assertFalse(wants(h, mob, target, 7, "revoke_life"), "Whoever would die of it has to be hurt first");
        target.setHealth(40);
        h.assertTrue(wants(h, mob, target, 7, "revoke_life") && casts(h, mob, target, 7, "revoke_life"), "It takes hold");
        h.assertFalse(wants(h, mob, target, 7, "broken_pillar"), "One thing that kills at a time");
        h.runAfterDelay(20, () -> {
            PrimogenitorMobs.childStruck(mob, target);
            h.assertFalse(PrimogenitorHigherMobs.isBusy(mob), "It lets go");
        });
        h.runAfterDelay(PrimogenitorHigherMobs.GRIP + 5, () -> {
            h.assertTrue(target.isAlive() && target.getHealth() == 40, "Nothing happens, has " + target.getHealth());
            PrimogenitorHigherMobs.takesHold(mob, target, h.getLevel());
        });
        h.runAfterDelay(PrimogenitorHigherMobs.GRIP * 2, () -> h.assertTrue(target.isAlive(), "Again three seconds"));
        h.runAfterDelay(PrimogenitorHigherMobs.GRIP * 2 + 8, () -> {
            h.assertFalse(target.isAlive(), "And it is taken back");
            h.succeed();
        });
    }

    /** Below half health, once in its life, and nothing else that kills or turns harm back while it grows. */
    private static void universe(GameTestHelper h) {
        Mob target = mob(h, EntityTypes.CAVE_SPIDER, 2.5, 2.5, 140, 140);
        Mob mob = primogenitor(h, ChaosPrimogenitor.PRIMOGENITOR, 100, target);
        h.assertFalse(wants(h, mob, target, 7, "the_next_universe"), "Not while it is well");
        mob.setHealth(40);
        h.assertTrue(wants(h, mob, target, 7, "the_next_universe") && casts(h, mob, target, 7, "the_next_universe"), "It begins to grow");
        h.assertTrue(PrimogenitorUniverse.isUp(mob) && PrimogenitorHigherMobs.isBusy(mob), "It is there");
        for (String entry : new String[]{"broken_pillar", "revoke_life", "unborn", "the_attack_lives", "original_sin"})
            h.assertFalse(wants(h, mob, target, 7, entry), "Not beside it: " + entry);
        PrimogenitorMobs.moves(mob, h.getLevel());
        h.assertTrue(Root.has(mob, RootRestriction.MOVE), "It stands still under it");
        PrimogenitorUniverse.bodyOf(mob).setHealth(0);
        h.runAfterDelay(5, () -> {
            h.assertFalse(PrimogenitorUniverse.isUp(mob), "Put out");
            h.assertTrue(mob.getHealth() <= 21, "Half of its health is gone, has " + mob.getHealth());
            h.assertFalse(wants(h, mob, target, 7, "the_next_universe") || casts(h, mob, target, 7, "the_next_universe"), "And never again");
            h.succeed();
        });
    }
}
