package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Game test bodies for Seal Away (DoorSeal). Registered as door_unsealed_seal_* lines in DoorUnsealedGameTests' static
 * block, with test_instance JSONs of the same names.
 *
 * The bearer is a test player listed in DoorSeal.TEST_FORM (it bears the Door in that form without a key), so the
 * seal itself is tested apart from unsealing. Each test uses its own player, so they can run side by side.
 */
public final class DoorSealTests {
    private DoorSealTests() {}

    /** A test player bearing the Door in this form; everything it sealed comes back when the test ends. */
    private static ServerPlayer bearer(GameTestHelper h, DoorUnsealed.Form form) {
        ServerPlayer p = DoorGameTests.player(h);
        DoorSeal.TEST_FORM.put(p.getUUID(), form);
        h.addCleanup(ok -> {
            DoorSeal.releaseAll(p);
            DoorSeal.TEST_FORM.remove(p.getUUID());
            DoorSeal.TEST_SWAPPING.remove(p.getUUID());
        });
        return p;
    }

    /** A husk with no mind of its own, 3 blocks in front of the player, with this much health. */
    private static Mob husk(GameTestHelper h, ServerPlayer p, float health) {
        Mob mob = h.spawn(EntityTypes.HUSK, new BlockPos(1, 1, 1));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setPos(p.getX(), p.getY(), p.getZ() + 3);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(health);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** Sealed, it is out of the world and counted; let go, it is back where it was, unharmed in pants form. */
    static void sealAndRelease(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.PANTS);
        Mob mob = husk(h, p, 40);
        double x = mob.getX(), z = mob.getZ();
        h.assertTrue(DoorSeal.seal(p, mob), "The door takes the husk");
        h.assertTrue(DoorSeal.isSealed(mob) && Exile.isExiled(mob), "Sealed: out of the world");
        h.assertTrue(DoorSeal.count(p) == 1, "The bearer holds one");
        h.assertTrue(p.getUUID().equals(DoorSeal.sealedBy(mob)), "It knows who sealed it");
        h.assertTrue(Math.abs(DoorSeal.ticksLeft(mob) - DoorSeal.PANTS_TICKS) <= 1, "Pants form: the long seal");
        h.assertTrue(!DoorSeal.sealable(p, mob), "It can't be sealed twice");
        h.runAfterDelay(25, () -> {
            h.assertTrue(mob.getHealth() == 40, "Pants form: the shelter does not hurt it");
            DoorSeal.releaseAll(p);
            h.assertTrue(!DoorSeal.isSealed(mob) && !Exile.isExiled(mob), "Let go: back in the world");
            h.assertTrue(mob.isAlive() && Math.abs(mob.getX() - x) < 1.5 && Math.abs(mob.getZ() - z) < 1.5, "On its own spot");
            h.assertTrue(DoorSeal.count(p) == 0, "The bearer holds none");
            h.succeed();
        });
    }

    /** Key form: the cell bites once a second, by the formula. */
    static void keyBites(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob mob = husk(h, p, 100);
        float bite = DoorSeal.damagePerSecond(mob);
        h.assertTrue(Math.abs(bite - Math.min(DoorSeal.DAMAGE_CAP, DoorSeal.DAMAGE_FLAT + 100 * DoorSeal.DAMAGE_SHARE)) < .01f,
                "Flat plus a share of its health");
        h.assertTrue(DoorSeal.seal(p, mob), "Sealed");
        h.assertTrue(Math.abs(DoorSeal.ticksLeft(mob) - DoorSeal.KEY_TICKS) <= 1, "Key form: the shorter seal");
        h.runAfterDelay(45, () -> {
            float lost = 100 - mob.getHealth();
            h.assertTrue(lost >= bite * 2 - .01f && lost <= bite * 3 + .01f, "Two or three bites in 45 ticks, lost " + lost);
            h.assertTrue(DoorSeal.isSealed(mob), "Still behind the door");
            h.succeed();
        });
    }

    /** Key form: if it runs out behind the door it dies, out in the world (its drops land where players can reach them). */
    static void keyKills(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob mob = husk(h, p, 5);
        h.assertTrue(DoorSeal.seal(p, mob), "Sealed");
        h.runAfterDelay(70, () -> {
            h.assertTrue(!mob.isAlive(), "Five health and 2.25 a second: dead within three seconds");
            h.assertTrue(!DoorSeal.isSealed(mob) && !Exile.isExiled(mob), "It died out of the door, not behind it");
            h.assertTrue(DoorSeal.count(p) == 0, "The bearer holds none");
            h.succeed();
        });
    }

    /** Pants form: Resistance while anything is sealed, stronger with two; none once they are back. */
    static void pantsResistance(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.PANTS);
        Mob one = husk(h, p, 40), two = husk(h, p, 40);
        two.setPos(p.getX() + 2, p.getY(), p.getZ() + 3);
        DoorSeal.seal(p, one);
        DoorSeal.tickBearer(p);
        MobEffectInstance r = p.getEffect(MobEffects.RESISTANCE);
        h.assertTrue(r != null && r.getAmplifier() == DoorSeal.RESISTANCE_AMPLIFIER, "One sealed: Resistance");
        DoorSeal.seal(p, two);
        DoorSeal.tickBearer(p);
        r = p.getEffect(MobEffects.RESISTANCE);
        h.assertTrue(r != null && r.getAmplifier() == DoorSeal.RESISTANCE_AMPLIFIER + 1, "Two sealed: one level more");
        DoorSeal.TEST_SWAPPING.add(p.getUUID());
        p.removeEffect(MobEffects.RESISTANCE);
        DoorSeal.tickBearer(p);
        h.assertTrue(!p.hasEffect(MobEffects.RESISTANCE), "Mid-change: no Resistance");
        DoorSeal.TEST_SWAPPING.remove(p.getUUID());
        DoorSeal.releaseAll(p);
        p.removeEffect(MobEffects.RESISTANCE);
        DoorSeal.tickBearer(p);
        h.assertTrue(!p.hasEffect(MobEffects.RESISTANCE), "Nothing sealed: none");
        h.succeed();
    }

    /** Bosses stay out for less and take smaller bites. */
    static void bosses(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob boss = husk(h, p, 400);
        h.assertTrue(DoorSeal.duration(boss, true) == DoorSeal.KEY_BOSS_TICKS, "Key form: a boss's seal is short");
        h.assertTrue(DoorSeal.duration(boss, false) == DoorSeal.PANTS_BOSS_TICKS, "Pants form: a boss's seal is short");
        h.assertTrue(DoorSeal.KEY_BOSS_TICKS < DoorSeal.KEY_TICKS && DoorSeal.PANTS_BOSS_TICKS < DoorSeal.PANTS_TICKS, "Shorter than anyone else's");
        h.assertTrue(DoorSeal.damagePerSecond(boss) <= DoorSeal.BOSS_DAMAGE_CAP, "A boss's bite is capped lower");
        h.assertTrue(DoorSeal.seal(p, boss) && Math.abs(DoorSeal.ticksLeft(boss) - DoorSeal.KEY_BOSS_TICKS) <= 1, "Sealed for the boss time");
        h.succeed();
    }

    /** Its time runs out: it comes back on its own. */
    static void timeRunsOut(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.PANTS);
        Mob mob = husk(h, p, 40);
        int was = DoorSeal.PANTS_TICKS;
        DoorSeal.PANTS_TICKS = 30;
        try {
            h.assertTrue(DoorSeal.seal(p, mob), "Sealed for a second and a half");
        } finally {
            DoorSeal.PANTS_TICKS = was;
        }
        h.runAfterDelay(45, () -> {
            h.assertTrue(!DoorSeal.isSealed(mob) && !Exile.isExiled(mob) && mob.isAlive(), "Back on its own");
            h.succeed();
        });
    }

    /** It comes back when the bearer seals the key again, and when the bearer is gone. */
    static void letGo(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob mob = husk(h, p, 40);
        DoorSeal.seal(p, mob);
        DoorSeal.TEST_FORM.put(p.getUUID(), DoorUnsealed.Form.SEALED);
        DoorSeal.tickBearer(p);
        h.assertTrue(!DoorSeal.isSealed(mob) && !Exile.isExiled(mob), "Sealed again: every door opens");

        ServerPlayer q = bearer(h, DoorUnsealed.Form.PANTS);
        Mob other = husk(h, q, 40);
        DoorSeal.seal(q, other);
        q.discard();
        DoorSeal.tickSealed(other, h.getLevel());
        h.assertTrue(!DoorSeal.isSealed(other) && !Exile.isExiled(other), "Bearer gone: it comes back");
        h.succeed();
    }

    /** Players, the sealed key, mid-change and the cap all refuse, and a refusal costs no wait. */
    static void refuses(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        ServerPlayer other = DoorGameTests.player(h);
        h.assertTrue(!DoorSeal.sealable(p, other), "Players can't be sealed");
        h.assertTrue(!DoorSeal.sealable(p, p), "Nor the bearer");
        h.assertTrue(!DoorSeal.seal(p, other), "seal() refuses a player too");

        ServerPlayer plain = DoorGameTests.player(h);
        husk(h, plain, 40);
        h.assertTrue(!DoorSeal.cast(plain), "No unsealed key: no door");

        DoorSeal.TEST_SWAPPING.add(p.getUUID());
        h.assertTrue(!DoorSeal.cast(p), "Mid-change: no door");
        DoorSeal.TEST_SWAPPING.remove(p.getUUID());

        for (int i = 0; i < DoorSeal.MAX_SEALED; i++) {
            Mob mob = husk(h, p, 40);
            mob.setPos(p.getX() + i * 2 - 2, p.getY(), p.getZ() + 6);
            DoorSeal.seal(p, mob);
        }
        h.assertTrue(DoorSeal.count(p) == DoorSeal.MAX_SEALED, "Full");
        husk(h, p, 40);
        h.assertTrue(!DoorSeal.cast(p), "Full: no more doors");
        h.assertTrue(net.lukario.circleofinevitability.combat.Cooldowns.left(p, DoorSeal.COOLDOWN_KEY) == 0, "A refusal costs no wait");
        h.succeed();
    }
}
