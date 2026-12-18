package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;

import java.util.List;

/**
 * Game test bodies for Revolving Door (DoorRevolving). Registered as door_unsealed_revolving_* lines in
 * DoorUnsealedGameTests' static block, with test_instance JSONs of the same names. Run with the Door's test flag.
 *
 * The sweep itself (DoorRevolving.sweep) is tested directly, so these need no unsealed key: cast() only adds the form,
 * spirit-world and rest checks in front of it, and those are tested on their own (refuses, rest).
 */
public final class DoorRevolvingTests {
    private DoorRevolvingTests() {}

    /** A husk with no mind of its own, 'dx' / 'dz' blocks from the player, 100 health, removed when the test ends. */
    private static Mob husk(GameTestHelper h, ServerPlayer p, double dx, double dz) {
        Mob mob = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 1), 100, 100);
        mob.setNoGravity(true);
        mob.setPos(p.getX() + dx, p.getY(), p.getZ() + dz);
        return mob;
    }

    /** The doors open on what is within 4 blocks, nearest first, and on nothing further out. */
    static void targets(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        Mob near = husk(h, p, 2.0, 0), nearer = husk(h, p, 0, -1.2), far = husk(h, p, -7.0, 0);
        List<LivingEntity> found = DoorRevolving.targets(p, h.getLevel(), p.position());
        h.assertTrue(found.contains(near) && found.contains(nearer), "Both husks within 4 blocks are in the ring");
        h.assertTrue(!found.contains(far), "The husk 7 blocks away is not");
        h.assertTrue(!found.contains(p), "Never the bearer");
        h.assertTrue(found.indexOf(nearer) < found.indexOf(near), "Nearest first");
        h.succeed();
    }

    /** The sweep strikes each creature in the ring once, when it reaches it, and leaves the rest alone. */
    static void strikes(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        p.setYRot(0f);
        Mob ahead = husk(h, p, 0, 2.0), behind = husk(h, p, 0, -2.5), far = husk(h, p, 7.0, 0);
        List<LivingEntity> ring = DoorRevolving.targets(p, h.getLevel(), p.position());
        DoorRevolving.sweep(p, h.getLevel(), ring);
        h.assertTrue(ahead.getHealth() == 100 && behind.getHealth() == 100, "Nothing is struck before the sweep starts");
        int end = DoorRevolving.SWEEP_START + DoorRevolving.SWEEP_TICKS + 2;
        h.runAfterDelay(end, () -> {
            h.assertTrue(ahead.getHealth() < 100, "The husk ahead was struck");
            h.assertTrue(behind.getHealth() < 100, "The husk behind was struck");
            h.assertTrue(far.getHealth() == 100, "The husk outside the ring was not");
            float lost = 100 - ahead.getHealth();
            h.assertTrue(lost <= DoorRevolving.damage(p) + .01f, "Struck once, not more than one sweep's damage");
            h.succeed();
        });
    }

    /** The sweep turns with rising yaw from where the bearer faces: what is ahead is struck first, what is behind halfway round. */
    static void timing(GameTestHelper h) {
        int full = DoorRevolving.SWEEP_TICKS;
        h.assertTrue(DoorRevolving.hitTick(0f, 0f) == 0, "Straight ahead: at once");
        h.assertTrue(DoorRevolving.hitTick(0f, 180f) == full / 2 && DoorRevolving.hitTick(0f, -180f) == full / 2, "Behind: halfway round");
        h.assertTrue(DoorRevolving.hitTick(0f, 90f) == Math.round(full / 4f), "A quarter turn on");
        h.assertTrue(DoorRevolving.hitTick(0f, -90f) == Math.round(full * 3 / 4f), "A quarter turn back is three quarters on");
        h.assertTrue(DoorRevolving.hitTick(350f, 10f) == Math.round(full * 20 / 360f), "Wraps round 360");
        for (int b = -720; b <= 720; b += 15) {
            int t = DoorRevolving.hitTick(37f, b);
            h.assertTrue(t >= 0 && t <= full, "Every bearing lands inside the sweep: " + b);
        }
        h.assertTrue(DoorRevolvingFx.keyTicks().size() <= 64, "A ring door fits the keyframe limit");
        h.assertTrue(DoorRevolvingFx.swing(0, 6) == 0 && DoorRevolvingFx.swing(10, 6) == 100
                && DoorRevolvingFx.swing(DoorRevolvingFx.LIFE, 6) == 0, "A door is shut, then open, then shut again");
        h.assertTrue(DoorRevolvingFx.SHUT > DoorRevolving.SWEEP_START + DoorRevolving.SWEEP_TICKS + 3,
                "The doors stay open until the last one has opened");
        h.succeed();
    }

    /** Damage: a base plus half the bearer's attack damage, so the key form's +20 counts; never past the cap. */
    static void damage(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        float bare = DoorRevolving.damage(p);
        h.assertTrue(Math.abs(bare - (DoorRevolving.BASE_DAMAGE + DoorRevolving.ATTACK_SHARE * 1f)) < .01f, "Bare hand: base + half of 1");
        Identifier id = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "test_revolving_attack");
        var attack = p.getAttribute(Attributes.ATTACK_DAMAGE);
        attack.addTransientModifier(new AttributeModifier(id, 20, AttributeModifier.Operation.ADD_VALUE));
        h.assertTrue(Math.abs(DoorRevolving.damage(p) - (bare + 10f)) < .01f, "+20 attack damage: +10 per creature");
        attack.removeModifier(id);
        attack.addTransientModifier(new AttributeModifier(id, 500, AttributeModifier.Operation.ADD_VALUE));
        h.assertTrue(DoorRevolving.damage(p) == DoorRevolving.MAX_DAMAGE, "Never past the cap");
        attack.removeModifier(id);
        h.succeed();
    }

    /** It will not turn for the sealed key, nor in the spirit world, and a refusal costs no wait. */
    static void refuses(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        p.getInventory().add(DoorGameTests.key());
        husk(h, p, 2.0, 0);
        h.assertTrue(DoorUnsealed.form(p) != DoorUnsealed.Form.KEY, "A fresh key is not in its key form");
        h.assertTrue(!DoorRevolving.cast(p), "Not in key form: no doors");
        h.assertTrue(DoorRevolving.restLeft(p) == 0, "A refusal costs no wait");
        DoorHidden.toggle(p);
        if (DoorHidden.isHidden(p)) {
            h.assertTrue(!DoorRevolving.cast(p), "In the spirit world: no doors");
            DoorHidden.forceExit(p);
        }
        h.assertTrue(DoorRevolving.restLeft(p) == 0, "Still no wait");
        h.succeed();
    }

    /** Its own wait counts down and can be cleared; the R entry adds none of its own. */
    static void rest(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        p.getPersistentData().putLong(DoorRevolving.REST_UNTIL, h.getLevel().getGameTime() + DoorRevolving.REST);
        h.assertTrue(DoorRevolving.restLeft(p) > DoorRevolving.REST - 2, "Resting after a sweep");
        DoorRevolving.rested(p);
        h.assertTrue(DoorRevolving.restLeft(p) == 0, "Rested at once");
        h.assertTrue(DoorRevolving.POWER.ownCooldown() == 0 && DoorRevolving.POWER.id().equals(DoorRevolving.ID),
                "The R entry's only wait is the Revolving Door's own");
        h.assertTrue(!DoorRests.ON || DoorRevolving.REST >= 100 && DoorRevolving.REST <= 300, "A sensible wait: 5 to 15 s");
        h.succeed();
    }

    /** A key in the hand, turned to its key form (straight on its stack, as DoorUnsealed keeps it). */
    private static ItemStack keyForm(ServerPlayer p) {
        ItemStack key = DoorGameTests.key();
        var tag = DoorUnsealed.tag(key);
        tag.putInt(DoorUnsealed.FORM_TAG, DoorUnsealed.Form.KEY.ordinal());
        key.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        return key;
    }

    /** From R in key form: the ring opens, the wait starts, and it will not turn again until rested; not while changing form. */
    static void casts(GameTestHelper h) {
        ServerPlayer p = DoorGameTests.player(h);
        ItemStack key = keyForm(p);
        h.assertTrue(DoorUnsealed.form(p) == DoorUnsealed.Form.KEY, "The key is in its key form");
        h.assertTrue(!DoorRevolving.cast(p), "Nothing within 4 blocks: no doors, and no wait");
        h.assertTrue(DoorRevolving.restLeft(p) == 0, "A refusal costs no wait");
        Mob husk = husk(h, p, 1.5, 1.5);
        h.assertTrue(DoorRevolving.cast(p), "A husk in the ring: the doors open");
        h.assertTrue((DoorRevolving.restLeft(p) > 0) == DoorRests.ON, "Then it rests (when waits are on)");
        h.assertTrue(DoorRevolving.cast(p) != DoorRests.ON, DoorRests.ON ? "And will not turn again while it rests" : "No wait: it turns again at once");
        DoorRevolving.rested(p);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(DoorRevolving.cast(p) && DoorRevolving.restLeft(p) == 0, "Creative: no wait");
        p.setGameMode(GameType.SURVIVAL);
        var tag = DoorUnsealed.tag(key);
        tag.putLong(DoorUnsealed.SWAP_UNTIL, h.getLevel().getGameTime() + 20);
        key.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (DoorUnsealed.swapping(p)) h.assertTrue(!DoorRevolving.cast(p), "Not while the key changes its form");
        h.runAfterDelay(DoorRevolving.SWEEP_START + DoorRevolving.SWEEP_TICKS + 2, () -> {
            h.assertTrue(husk.getHealth() < 100, "The husk was struck");
            h.succeed();
        });
    }
}
