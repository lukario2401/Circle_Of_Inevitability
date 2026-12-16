package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Real-server checks for the unsealed Door's KEY form stats (DoorKeyStats) and Door Thrust (DoorThrust). Registered as
 * door_unsealed_key_* (DoorUnsealedGameTests), run with -PdoorTests. They pick the form through DoorKeyStats' seams
 * (FORM, SWAPPING, ROLL), so they don't depend on how the core unseals the key, and put the seams back when done.
 */
final class DoorKeyTests {
    private DoorKeyTests() {}

    /** A survival player holding the key, in the form given, with the seams put back when the test ends. */
    private static ServerPlayer bearer(GameTestHelper h, DoorUnsealed.Form form) {
        ServerPlayer p = DoorGameTests.player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, DoorGameTests.key());
        DoorKeyStats.FORM = who -> who == p ? form : DoorUnsealed.Form.SEALED;
        DoorKeyStats.SWAPPING = who -> false;
        DoorKeyStats.ROLL = () -> 1.0;                                             // no crits unless a test asks
        h.addCleanup(ok -> {
            DoorKeyStats.resetSeams();
            DoorKeyStats.clear(p);
            DoorKeyStats.forgetAll();
            DoorThrust.forgetAll();
        });
        return p;
    }

    private static Mob dummy(GameTestHelper h, BlockPos at) {
        Mob mob = h.spawn(EntityTypes.ZOMBIE, at);
        mob.setNoAi(true);
        mob.setSilent(true);
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));   // no armor, but no burning in daylight
        return mob;
    }

    private static boolean near(double a, double b, double within) {
        return Math.abs(a - b) <= within;
    }

    /** The stats are on only in KEY form with the key in the main hand, and come off cleanly otherwise. */
    static void statsOnlyInKeyForm(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        double damage = p.getAttributeValue(Attributes.ATTACK_DAMAGE), speed = p.getAttributeValue(Attributes.ATTACK_SPEED);
        DoorKeyStats.apply(p);
        h.assertTrue(DoorKeyStats.applied(p), "KEY form with the key in hand: the stats are on");
        h.assertTrue(near(p.getAttributeValue(Attributes.ATTACK_DAMAGE), damage + DoorKeyStats.ATTACK_DAMAGE, 1e-6),
                "+" + DoorKeyStats.ATTACK_DAMAGE + " attack damage, got " + p.getAttributeValue(Attributes.ATTACK_DAMAGE));
        h.assertTrue(near(p.getAttributeValue(Attributes.ATTACK_SPEED), speed + DoorKeyStats.ATTACK_SPEED, 1e-6),
                "+" + DoorKeyStats.ATTACK_SPEED + " attack speed, got " + p.getAttributeValue(Attributes.ATTACK_SPEED));
        DoorKeyStats.apply(p);
        h.assertTrue(near(p.getAttributeValue(Attributes.ATTACK_DAMAGE), damage + DoorKeyStats.ATTACK_DAMAGE, 1e-6),
                "Applying twice doesn't stack");

        // the key moves to the off hand: off
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        p.setItemInHand(InteractionHand.OFF_HAND, DoorGameTests.key());
        DoorKeyStats.apply(p);
        h.assertTrue(!DoorKeyStats.applied(p) && near(p.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, 1e-6),
                "Key out of the main hand: the stats are off");

        // back in the main hand, then PANTS form: off; SEALED: off
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, DoorGameTests.key());
        DoorKeyStats.apply(p);
        h.assertTrue(DoorKeyStats.applied(p), "Back in the main hand: on again");
        DoorKeyStats.FORM = who -> DoorUnsealed.Form.PANTS;
        DoorKeyStats.apply(p);
        h.assertTrue(!DoorKeyStats.applied(p) && near(p.getAttributeValue(Attributes.ATTACK_SPEED), speed, 1e-6),
                "PANTS form: the key's stats are off");
        DoorKeyStats.FORM = who -> DoorUnsealed.Form.SEALED;
        DoorKeyStats.apply(p);
        h.assertTrue(!DoorKeyStats.applied(p), "Sealed: neutral stats");
        h.succeed();
    }

    /** During the swap the modifiers stay (no flicker) but nothing else of the key works. */
    static void swapPauses(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        DoorKeyStats.SWAPPING = who -> true;
        DoorKeyStats.apply(p);
        h.assertTrue(DoorKeyStats.applied(p), "The stats stay on through the swap");
        h.assertTrue(!DoorKeyStats.active(p), "But the key isn't active while swapping");
        Mob z = dummy(h, new BlockPos(1, 1, 2));
        for (int i = 0; i < DoorThrust.EVERY + 1; i++)
            h.assertTrue(!DoorThrust.landed(p, z, 5f), "No Door Thrust while swapping");
        h.succeed();
    }

    /** The armor half: vanilla's formula, and half of what armor takes is given back. */
    static void armorMath(GameTestHelper h) {
        h.assertTrue(DoorKeyStats.afterArmor(10f, 0f, 0f) == 10f, "No armor: nothing taken");
        float armored = DoorKeyStats.afterArmor(10f, 20f, 8f);
        h.assertTrue(near(armored, 10f * (1f - Math.max(20f - 10f / 4f, 4f) / 25f), 1e-4), "Vanilla's armor rule, got " + armored);
        float pierced = DoorKeyStats.pierced(armored, 10f, 20f, 8f);
        h.assertTrue(near(pierced, (10f + armored) / 2f, 1e-4), "Half the blow goes round the armor, got " + pierced);
        h.assertTrue(DoorKeyStats.pierced(5f, 10f, 0f, 0f) == 5f, "No armor: unchanged");
        // Protection or Resistance halved the landed blow: still halved after the pierce
        float softened = DoorKeyStats.pierced(armored / 2f, 10f, 20f, 8f);
        h.assertTrue(near(softened, pierced / 2f, 1e-4), "Other defenses still count in full");
        h.assertTrue(DoorKeyStats.pierced(0f, 10f, 20f, 8f) == 0f, "A blow that came to nothing stays nothing");
        h.succeed();
    }

    /** On a real armored mob, a key swing loses about half as much to armor as a plain one. */
    static void armorPierceInGame(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.SEALED);
        Mob plain = armored(dummy(h, new BlockPos(0, 1, 2)));
        Mob keyed = armored(dummy(h, new BlockPos(2, 1, 2)));
        float before = 10f;

        float startPlain = plain.getHealth();
        plain.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), before);
        float lostPlain = startPlain - plain.getHealth();

        DoorKeyStats.FORM = who -> who == p ? DoorUnsealed.Form.KEY : DoorUnsealed.Form.SEALED;
        float startKeyed = keyed.getHealth();
        keyed.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), before);
        float lostKeyed = startKeyed - keyed.getHealth();

        h.assertTrue(lostPlain > 0f && lostPlain < before, "Armor takes part of a plain swing, lost " + lostPlain);
        h.assertTrue(lostKeyed > lostPlain, "A key swing goes partly round the armor: " + lostKeyed + " vs " + lostPlain);
        h.assertTrue(near(lostKeyed, (before + lostPlain) / 2f, 0.35f),
                "Half the blow ignores armor: expected about " + (before + lostPlain) / 2f + ", got " + lostKeyed);
        h.succeed();
    }

    private static Mob armored(Mob mob) {
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        return mob;
    }

    /** Abilities (Spells.strike) aren't swings: no pierce for them, no Door Thrust count either. */
    static void onlySwings(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob z = dummy(h, new BlockPos(1, 1, 2));
        for (int i = 0; i < DoorThrust.EVERY + 2; i++) {
            z.invulnerableTime = 0;
            net.lukario.circleofinevitability.combat.Spells.strike(p, z, 0.5f);
        }
        h.assertTrue(DoorThrust.hits(p) == 0, "Ability hits don't count toward Door Thrust, got " + DoorThrust.hits(p));
        h.succeed();
    }

    /** A vanilla falling crit is never rolled again; a player on the ground has none. */
    static void critRules(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        p.setOnGround(true);
        p.fallDistance = 0;
        h.assertTrue(!DoorKeyStats.vanillaCrit(p, 1f), "On the ground: no vanilla crit");
        h.assertTrue(DoorKeyStats.CRIT_CHANCE == 0.25f && DoorKeyStats.CRIT_MULTIPLIER == 1.5f, "25% for x1.5");
        h.succeed();
    }

    /** Every third landed swing opens a door; the count waits out GAP; the blow then lands from behind. */
    static void thrustEveryThird(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob z = dummy(h, new BlockPos(1, 1, 2));
        float start = z.getHealth();
        for (int i = 1; i < DoorThrust.EVERY; i++) {
            h.assertTrue(!DoorThrust.landed(p, z, 6f), "Swing " + i + " opens nothing");
            h.assertTrue(DoorThrust.hits(p) == i, "Counted " + i + ", got " + DoorThrust.hits(p));
        }
        h.assertTrue(DoorThrust.landed(p, z, 6f), "Swing " + DoorThrust.EVERY + " opens a door");
        h.assertTrue(DoorThrust.hits(p) == 0, "The count starts over");
        for (int i = 0; i < DoorThrust.EVERY; i++)
            h.assertTrue(!DoorThrust.landed(p, z, 6f), "No second door within " + DoorThrust.GAP + " ticks");

        Vec3 door = DoorThrust.doorAt(p, z);
        Vec3 bearerToTarget = z.position().subtract(p.position());
        h.assertTrue(door.subtract(z.position()).dot(bearerToTarget) > 0, "The door stands behind the target, away from the bearer");
        h.runAfterDelay(DoorThrust.DELAY + 2, () -> {
            h.assertTrue(z.getHealth() < start, "The blow came out of the door: " + z.getHealth() + " of " + start);
            h.succeed();
        });
    }

    /** The second blow lands on nothing if the target is gone, sealed away, or far from the door. */
    static void thrustMisses(GameTestHelper h) {
        ServerPlayer p = bearer(h, DoorUnsealed.Form.KEY);
        Mob z = dummy(h, new BlockPos(1, 1, 2));
        Vec3 door = DoorThrust.doorAt(p, z);
        float start = z.getHealth();

        z.setPos(z.getX(), z.getY() + DoorThrust.MISS_RANGE + 3, z.getZ());
        h.assertTrue(!DoorThrust.strike(p, z, 6f, door) && z.getHealth() == start, "Moved away from the door: the blow misses");
        z.setPos(door.x, door.y, door.z);

        DoorKeyStats.FORM = who -> DoorUnsealed.Form.PANTS;
        h.assertTrue(!DoorThrust.strike(p, z, 6f, door) && z.getHealth() == start, "Left KEY form: the blow misses");
        DoorKeyStats.FORM = who -> who == p ? DoorUnsealed.Form.KEY : DoorUnsealed.Form.SEALED;

        h.assertTrue(DoorThrust.strike(p, z, 6f, door) && z.getHealth() < start, "In reach and in KEY form: it lands");
        h.assertTrue(DoorThrust.hits(p) == 0, "The second blow doesn't count toward the next door");

        LivingEntity gone = dummy(h, new BlockPos(1, 1, 1));
        gone.discard();
        h.assertTrue(!DoorThrust.strike(p, gone, 6f, door), "A target that is gone: nothing");
        h.succeed();
    }
}
