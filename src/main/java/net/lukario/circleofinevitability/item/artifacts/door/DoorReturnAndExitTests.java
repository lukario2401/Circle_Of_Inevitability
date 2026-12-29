package net.lukario.circleofinevitability.item.artifacts.door;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Real-server checks for part 6 of the unsealed Door: Returned to Sender and Last Exit. Registered in
 * DoorUnsealedGameTests (the "6" lines); each has a test_instance JSON named after it.
 */
final class DoorReturnAndExitTests {

    private DoorReturnAndExitTests() {}

    // ---------- setting up

    /**
     * A survival player wearing the Door as leggings (PANTS form), standing on the test's floor, facing south (+z).
     * The form is set with DoorUnsealed.setForm, at once, with no change of form under way.
     */
    static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer p = DoorUnsealedGameTests.player(h);
        ItemStack key = DoorUnsealedGameTests.key();
        DoorUnsealed.setForm(key, DoorUnsealed.Form.PANTS);
        p.setItemSlot(EquipmentSlot.LEGS, key);
        p.setYRot(0f);
        p.setYHeadRot(0f);
        p.setXRot(0f);
        DoorLastExit.reset(p);
        return p;
    }

    /** Stone at y 0, air for three blocks above, over x0..x1, z0..z1 (relative); put back after the test. */
    static void floor(GameTestHelper h, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int y = 0; y <= 3; y++) set(h, new BlockPos(x, y, z), y == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }

    static void set(GameTestHelper h, BlockPos relative, BlockState state) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(relative);
        BlockState before = level.getBlockState(pos);
        level.setBlock(pos, state, 3);
        h.addCleanup(ok -> level.setBlock(pos, before, 3));
    }

    /** A still zombie 'south' blocks south of the bearer, removed after the test: someone to have shot. */
    static Mob shooter(GameTestHelper h, ServerPlayer bearer, double south) {
        Mob mob = (Mob) EntityTypes.ZOMBIE.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
        mob.setNoAi(true);
        mob.setPos(bearer.getX(), bearer.getY(), bearer.getZ() + south);
        h.getLevel().addFreshEntity(mob);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** A shot of 'type' from 'owner' (may be null) a block south of the bearer, flying north at them. */
    static Projectile shot(GameTestHelper h, EntityType<?> type, ServerPlayer bearer, Entity owner) {
        Projectile shot = (Projectile) type.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
        if (owner != null) shot.setOwner(owner);
        shot.setPos(bearer.getX(), bearer.getY() + 1.0, bearer.getZ() + 1.0);
        shot.setDeltaMovement(0, 0, -2.5);
        h.getLevel().addFreshEntity(shot);
        h.addCleanup(ok -> shot.discard());
        return shot;
    }

    /** The returned shots around a point (RETURNED set), removed after the test. */
    static List<Projectile> returned(GameTestHelper h, Vec3 around, double radius) {
        List<Projectile> found = h.getLevel().getEntitiesOfClass(Projectile.class, new AABB(around, around).inflate(radius),
                e -> e.isAlive() && e.getPersistentData().getBooleanOr(DoorReturnToSender.RETURNED, false));
        for (Projectile one : found) h.addCleanup(ok -> one.discard());
        return found;
    }

    static void clearReturned(GameTestHelper h, Vec3 around) {
        for (Projectile one : returned(h, around, 32)) one.discard();
    }

    /** An arrow's base damage (26.2 has a setter but no getter): read back from its saved data. */
    static double baseDamage(GameTestHelper h, AbstractArrow arrow) {
        net.minecraft.world.level.storage.TagValueOutput saved = net.minecraft.world.level.storage.TagValueOutput
                .createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess());
        arrow.saveWithoutId(saved);
        return saved.buildResult().getDoubleOr("damage", -1);
    }

    // ---------- Returned to Sender

    /** An arrow aimed at the bearer comes out of a Door in front of its shooter, theirs now, flying straight at them. */
    static void returnArrow(GameTestHelper h) {
        floor(h, -2, 4, -2, 10);
        ServerPlayer p = bearer(h);
        Mob zombie = shooter(h, p, 8);
        Projectile arrow = shot(h, EntityTypes.ARROW, p, zombie);
        if (arrow instanceof AbstractArrow a) a.setBaseDamage(7.5);
        float health = p.getHealth();
        h.assertTrue(DoorReturnToSender.active(p), "Leggings worn: the Door takes shots");
        h.assertTrue(DoorReturnToSender.handle(p, arrow) == DoorReturnToSender.Outcome.RETURNED, "The arrow goes into a Door");
        h.assertTrue(arrow.isRemoved(), "The arrow that was coming is gone");
        h.assertTrue(p.getHealth() == health, "The bearer is not hurt");
        List<Projectile> back = returned(h, zombie.position(), 12);
        h.assertTrue(back.size() == 1, "Exactly one copy comes back out: " + back.size());
        Projectile copy = back.get(0);
        h.assertTrue(copy.getType() == EntityTypes.ARROW && copy.getUUID() != arrow.getUUID() && !copy.getUUID().equals(arrow.getUUID()),
                "The copy is an arrow with its own id");
        h.assertTrue(copy.getOwner() == p, "The returned arrow is the bearer's (kill credit)");
        h.assertTrue(copy instanceof AbstractArrow a && Math.abs(baseDamage(h, a) - 7.5) < 1.0E-3, "It keeps its damage");
        Vec3 aim = DoorReturnToSender.aimAt(zombie);
        h.assertTrue(copy.position().distanceTo(zombie.position()) <= DoorReturnToSender.EXIT_GAP + 2.0,
                "It comes out in front of the shooter: " + copy.position());
        h.assertTrue(copy.getDeltaMovement().normalize().dot(aim.subtract(copy.position()).normalize()) > 0.95,
                "Flying straight at the shooter");
        h.assertTrue(copy.getDeltaMovement().length() >= DoorReturnToSender.MIN_SPEED - 1.0E-3, "At speed");
        clearReturned(h, zombie.position());
        h.succeed();
    }

    /** Fireballs come back too; a trident and an ender pearl keep their sender; a shulker bullet is swallowed. */
    static void returnKinds(GameTestHelper h) {
        floor(h, -2, 4, -2, 10);
        ServerPlayer p = bearer(h);
        Mob zombie = shooter(h, p, 8);
        Projectile fireball = shot(h, EntityTypes.FIREBALL, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, fireball) == DoorReturnToSender.Outcome.RETURNED, "A fireball goes back");
        List<Projectile> back = returned(h, zombie.position(), 12);
        h.assertTrue(back.size() == 1 && back.get(0).getType() == EntityTypes.FIREBALL && back.get(0).getOwner() == p,
                "As a fireball, the bearer's");
        clearReturned(h, zombie.position());

        Projectile trident = shot(h, EntityTypes.TRIDENT, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, trident) == DoorReturnToSender.Outcome.RETURNED, "A trident goes back");
        back = returned(h, zombie.position(), 12);
        h.assertTrue(back.size() == 1 && back.get(0).getOwner() == zombie, "A trident stays its thrower's (Loyalty, pickup)");
        clearReturned(h, zombie.position());

        Projectile pearl = shot(h, EntityTypes.ENDER_PEARL, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, pearl) == DoorReturnToSender.Outcome.RETURNED, "A pearl goes back");
        back = returned(h, zombie.position(), 12);
        h.assertTrue(back.size() == 1 && back.get(0).getOwner() == zombie, "A pearl stays its thrower's: it takes them nowhere");
        clearReturned(h, zombie.position());

        Projectile bullet = shot(h, EntityTypes.SHULKER_BULLET, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, bullet) == DoorReturnToSender.Outcome.SWALLOWED && bullet.isRemoved(),
                "A homing shulker bullet is swallowed");
        h.assertTrue(returned(h, zombie.position(), 12).isEmpty(), "And nothing comes back for it");
        h.succeed();
    }

    /** No loops: a returned shot is never sent back again. Own shots, sealed keys and a changing form take nothing. */
    static void returnNeverTwice(GameTestHelper h) {
        floor(h, -2, 4, -2, 10);
        ServerPlayer p = bearer(h);
        Mob zombie = shooter(h, p, 8);
        Projectile again = shot(h, EntityTypes.ARROW, p, zombie);
        again.getPersistentData().putBoolean(DoorReturnToSender.RETURNED, true);
        h.assertTrue(DoorReturnToSender.handle(p, again) == DoorReturnToSender.Outcome.NONE && !again.isRemoved(),
                "A shot a Door already sent back lands: two bearers cannot bounce it for ever");
        again.discard();

        Projectile own = shot(h, EntityTypes.ARROW, p, p);
        h.assertTrue(DoorReturnToSender.handle(p, own) == DoorReturnToSender.Outcome.NONE, "The bearer's own shot is left alone");

        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        long until = h.getLevel().getGameTime() + 40;
        CustomData.update(DataComponents.CUSTOM_DATA, legs, tag -> tag.putLong(DoorUnsealed.SWAP_UNTIL, until));
        Projectile during = shot(h, EntityTypes.ARROW, p, zombie);
        h.assertTrue(!DoorReturnToSender.active(p) && DoorReturnToSender.handle(p, during) == DoorReturnToSender.Outcome.NONE,
                "While the form changes, shots land");
        CustomData.update(DataComponents.CUSTOM_DATA, legs, tag -> tag.remove(DoorUnsealed.SWAP_UNTIL));

        DoorUnsealed.setForm(legs, DoorUnsealed.Form.SEALED);
        Projectile sealed = shot(h, EntityTypes.ARROW, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, sealed) == DoorReturnToSender.Outcome.NONE, "A sealed key returns nothing");
        h.assertTrue(returned(h, zombie.position(), 16).isEmpty(), "Nothing came back at all");
        h.succeed();
    }

    /** A friend's shot passes through; past PER_SECOND in one second the Door swallows the rest. */
    static void returnFriendsAndCap(GameTestHelper h) {
        floor(h, -2, 4, -2, 10);
        ServerPlayer p = bearer(h);
        TamableAnimal wolf = (TamableAnimal) EntityTypes.WOLF.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
        wolf.setNoAi(true);
        wolf.setPos(p.getX(), p.getY(), p.getZ() + 6);
        wolf.tame(p);
        h.getLevel().addFreshEntity(wolf);
        h.addCleanup(ok -> wolf.discard());
        Projectile friendly = shot(h, EntityTypes.SNOWBALL, p, wolf);
        h.assertTrue(DoorReturnToSender.handle(p, friendly) == DoorReturnToSender.Outcome.PASSED && !friendly.isRemoved(),
                "A friend's shot slips through and flies on");

        Mob zombie = shooter(h, p, 8);
        for (int i = 0; i < DoorReturnToSender.PER_SECOND; i++) {
            Projectile arrow = shot(h, EntityTypes.ARROW, p, zombie);
            h.assertTrue(DoorReturnToSender.handle(p, arrow) == DoorReturnToSender.Outcome.RETURNED, "Shot " + (i + 1) + " goes back");
        }
        Projectile extra = shot(h, EntityTypes.ARROW, p, zombie);
        h.assertTrue(DoorReturnToSender.handle(p, extra) == DoorReturnToSender.Outcome.SWALLOWED && extra.isRemoved(),
                "One more in the same second is swallowed: still no hit");
        clearReturned(h, zombie.position());
        h.succeed();
    }

    /** With no shooter to aim at, the shot comes out of a Door before the bearer and flies back the way it came. */
    static void returnNoSender(GameTestHelper h) {
        floor(h, -2, 4, -2, 10);
        ServerPlayer p = bearer(h);
        Projectile arrow = shot(h, EntityTypes.ARROW, p, null);
        Vec3 came = arrow.getDeltaMovement();
        h.assertTrue(DoorReturnToSender.handle(p, arrow) == DoorReturnToSender.Outcome.RETURNED, "Still sent back");
        List<Projectile> back = returned(h, p.position(), 6);
        h.assertTrue(back.size() == 1, "One copy, near the bearer");
        h.assertTrue(back.get(0).getDeltaMovement().normalize().dot(came.normalize()) < -0.95, "Flying back the way it came");
        h.assertTrue(back.get(0).getOwner() == p, "The bearer's now");
        clearReturned(h, p.position());
        h.succeed();
    }

    // ---------- Last Exit

    /** A killing hit: out through a Door about 20 blocks back with two hearts; then five minutes before it works again. */
    static void lastExitSaves(GameTestHelper h) {
        floor(h, -2, 4, -28, 2);
        ServerPlayer p = bearer(h);
        ServerLevel sl = h.getLevel();
        Vec3 start = p.position();
        var source = sl.damageSources().generic();
        h.assertTrue(DoorLastExit.cooldownLeft(p) == 0, "Ready");
        h.assertTrue(DoorLastExit.save(p, source), "The Door catches the killing hit");
        h.assertTrue(p.getHealth() == DoorLastExit.HEALTH, "Two hearts: " + p.getHealth());
        double way = p.position().distanceTo(start);
        h.assertTrue(way >= DoorLastExit.DISTANCE * 0.4 && way <= DoorLastExit.DISTANCE + 14, "About 20 blocks away: " + way);
        h.assertTrue(p.getZ() < start.z, "Behind them (they faced south, came out north)");
        h.assertTrue(sl.noCollision(p, p.getBoundingBox()) && DoorTeleport.safe(sl, p.position()), "On safe ground, not in a block");
        h.assertTrue(DoorLastExit.cooldownLeft(p) > DoorLastExit.COOLDOWN - 5, "Five minutes until the next");
        h.assertTrue(!DoorLastExit.save(p, source), "Not again while it waits");
        h.assertTrue(!p.hurtServer(sl, sl.damageSources().generic(), 2f) || p.getHealth() >= DoorLastExit.HEALTH,
                "A moment of grace right after");
        DoorLastExit.reset(p);
        h.assertTrue(DoorLastExit.cooldownLeft(p) == 0, "Reset: ready again");
        h.succeed();
    }

    /** /kill, a sealed key and a changing form are not saved. */
    static void lastExitRefuses(GameTestHelper h) {
        floor(h, -2, 4, -28, 2);
        ServerPlayer p = bearer(h);
        ServerLevel sl = h.getLevel();
        Vec3 start = p.position();
        h.assertTrue(!DoorLastExit.save(p, sl.damageSources().genericKill()), "/kill is never caught");
        ItemStack legs = p.getItemBySlot(EquipmentSlot.LEGS);
        long until = sl.getGameTime() + 40;
        CustomData.update(DataComponents.CUSTOM_DATA, legs, tag -> tag.putLong(DoorUnsealed.SWAP_UNTIL, until));
        h.assertTrue(!DoorLastExit.save(p, sl.damageSources().generic()), "Not while the form changes");
        CustomData.update(DataComponents.CUSTOM_DATA, legs, tag -> tag.remove(DoorUnsealed.SWAP_UNTIL));
        DoorUnsealed.setForm(legs, DoorUnsealed.Form.KEY);
        h.assertTrue(!DoorLastExit.save(p, sl.damageSources().generic()), "Only the leggings form has Last Exit");
        h.assertTrue(p.position().distanceTo(start) < 0.01 && DoorLastExit.cooldownLeft(p) == 0, "Nothing moved, nothing spent");
        h.succeed();
    }

    /** Straight back is a lava pool: the Door opens beside it, never on it. */
    static void lastExitAvoidsLava(GameTestHelper h) {
        floor(h, -2, 4, -28, 2);
        for (int x = -2; x <= 4; x++) for (int z = -24; z <= -15; z++) set(h, new BlockPos(x, 0, z), Blocks.LAVA.defaultBlockState());
        ServerPlayer p = bearer(h);
        ServerLevel sl = h.getLevel();
        Vec3 out = DoorLastExit.wayOut(p, sl, sl.damageSources().generic());
        h.assertTrue(out != null, "Somewhere safe is found");
        BlockPos at = BlockPos.containing(out);
        h.assertTrue(DoorTeleport.safe(sl, out) && !sl.getFluidState(at.below()).is(FluidTags.LAVA) && !sl.getFluidState(at).is(FluidTags.LAVA),
                "Not into the lava: " + out);
        h.succeed();
    }

    /** Falling out of the world: the Door opens on the last safe ground they stood on. */
    static void lastExitVoid(GameTestHelper h) {
        floor(h, -2, 4, -28, 2);
        ServerPlayer p = bearer(h);
        ServerLevel sl = h.getLevel();
        Vec3 ground = h.absoluteVec(new Vec3(3.5, 1, -6.5));
        DoorLastExit.remember(p, sl, ground);
        Vec3 out = DoorLastExit.wayOut(p, sl, sl.damageSources().fellOutOfWorld());
        h.assertTrue(out != null && out.distanceTo(ground) <= DoorTeleport.SEARCH + 1.5, "Back on the remembered ground: " + out);
        h.assertTrue(DoorLastExit.save(p, sl.damageSources().fellOutOfWorld()), "The void is the one deep fall a Door can catch");
        h.assertTrue(p.getHealth() == DoorLastExit.HEALTH && DoorTeleport.safe(sl, p.position()), "Standing safe with two hearts");
        DoorLastExit.reset(p);
        h.succeed();
    }
}
