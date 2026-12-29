package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.door.DoorDebuffs.Debuff;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Real-server checks for the unsealed Door's random debuffs and Lost Footing (DoorDebuffs, part 9). Registered in
 * DoorUnsealedGameTests (door_unsealed_debuff_* and door_unsealed_lost_footing_*), run with -PdoorUnsealedTests.
 */
final class DoorDebuffsTests {
    private DoorDebuffsTests() {}

    // =========================
    // Helpers
    // =========================

    private static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer p = DoorUnsealedGameTests.player(h);
        h.addCleanup(ok -> DoorDebuffs.reset(p));
        return p;
    }

    /** Gives the player a key in this form: in the main hand for KEY and SEALED, worn as leggings for PANTS. */
    private static ItemStack wear(ServerPlayer p, DoorUnsealed.Form form) {
        p.getInventory().clearContent();
        p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        ItemStack key = DoorUnsealedGameTests.key();
        CustomData.update(DataComponents.CUSTOM_DATA, key, tag -> tag.putInt(DoorUnsealed.FORM_TAG, form.ordinal()));
        if (form == DoorUnsealed.Form.PANTS) p.setItemSlot(EquipmentSlot.LEGS, key);
        else p.setItemInHand(InteractionHand.MAIN_HAND, key);
        return key;
    }

    private static Husk husk(GameTestHelper h, double x, double z) {
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(x, 1, z));
        husk.setSilent(true);
        h.addCleanup(ok -> husk.discard());
        return husk;
    }

    private static void set(GameTestHelper h, int x, int y, int z, BlockState state) {
        h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), state, 3);
    }

    /** A stone floor 'r' blocks round (x, z) at y 0, with air above it. */
    private static void floor(GameTestHelper h, int cx, int cz, int r) {
        for (int x = cx - r; x <= cx + r; x++)
            for (int z = cz - r; z <= cz + r; z++) {
                set(h, x, 0, z, Blocks.STONE.defaultBlockState());
                for (int y = 1; y <= 4; y++) set(h, x, y, z, Blocks.AIR.defaultBlockState());
            }
    }

    private static void makeBoss(Husk husk) {
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Spells.BOSS_HEALTH + 50);
        husk.setHealth(husk.getMaxHealth());
    }

    private static double flat(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    // =========================
    // The pool
    // =========================

    /**
     * The pool is the eight Luka approved; every draw is from it; each shows up over many draws; a boss is never lifted
     * or thrown and keeps a debuff half as long; skipped debuffs are never drawn.
     */
    static void pool(GameTestHelper h) {
        h.assertTrue(Debuff.values().length == 8, "Eight debuffs in the pool");
        for (Debuff d : Debuff.values()) {
            h.assertTrue((d == Debuff.LOST_FOOTING) == (d.effect == null), d + ": an effect, except Lost Footing");
            h.assertTrue(d.mobWeight > 0 && d.playerWeight > 0, d + ": can be drawn");
            if (d.effect != null) h.assertTrue(d.ticks >= 20 && d.ticks <= 200, d + ": lasts 1 to 10 s, got " + d.ticks);
        }
        Husk husk = husk(h, 1.5, 1.5);
        RandomSource random = RandomSource.create(42);
        Map<Debuff, Integer> seen = new EnumMap<>(Debuff.class);
        for (int i = 0; i < 2000; i++) seen.merge(DoorDebuffs.pick(husk, random, Set.of()), 1, Integer::sum);
        for (Debuff d : Debuff.values()) h.assertTrue(seen.getOrDefault(d, 0) > 20, d + " is drawn now and then: " + seen);

        Set<Debuff> allBut = EnumSet.allOf(Debuff.class);
        allBut.remove(Debuff.GLOWING);
        for (int i = 0; i < 20; i++) h.assertTrue(DoorDebuffs.pick(husk, random, allBut) == Debuff.GLOWING, "Skipped ones are never drawn");
        h.assertTrue(DoorDebuffs.pick(husk, random, EnumSet.allOf(Debuff.class)) == null, "Nothing left: nothing drawn");

        makeBoss(husk);
        h.assertTrue(Spells.isBoss(husk), "A husk with boss health counts as a boss");
        for (int i = 0; i < 500; i++) {
            Debuff d = DoorDebuffs.pick(husk, random, Set.of());
            h.assertTrue(d != Debuff.LEVITATION && d != Debuff.LOST_FOOTING, "A boss is never lifted or thrown, got " + d);
        }
        h.assertTrue(DoorDebuffs.ticksFor(Debuff.SLOWNESS, husk) == Debuff.SLOWNESS.ticks / 2, "A boss keeps it half as long");
        h.succeed();
    }

    /** Each effect lands with its own length and strength; a wither skeleton is never given Wither. */
    static void effects(GameTestHelper h) {
        ServerPlayer p = bearer(h);
        wear(p, DoorUnsealed.Form.KEY);
        Husk husk = husk(h, 1.5, 1.5);
        ServerLevel sl = h.getLevel();
        RandomSource random = RandomSource.create(3);
        for (Debuff d : Debuff.values()) {
            if (d.effect == null) continue;
            husk.removeAllEffects();
            h.assertTrue(DoorDebuffs.apply(d, p, husk, sl, random), d + " takes on a husk");
            MobEffectInstance on = husk.getEffect(d.effect);
            h.assertTrue(on != null && on.getAmplifier() == d.amplifier && on.getDuration() == DoorDebuffs.ticksFor(d, husk),
                    d + " lands at its strength and length: " + on);
        }
        Mob skeleton = h.spawnWithNoFreeWill(EntityTypes.WITHER_SKELETON, new Vec3(1.5, 1, 1.5));
        h.addCleanup(ok -> skeleton.discard());
        h.assertTrue(!DoorDebuffs.apply(Debuff.WITHER, p, skeleton, sl, random), "A wither skeleton shrugs off Wither");
        for (int i = 0; i < 40; i++) {
            skeleton.removeAllEffects();
            Debuff given = DoorDebuffs.give(p, skeleton, sl, random);
            h.assertTrue(given != null && given != Debuff.WITHER, "Something else is drawn in its place, got " + given);
        }
        h.succeed();
    }

    // =========================
    // Who and when
    // =========================

    /**
     * Sealed gives nothing; unsealed it does; then the bearer waits KEY_COOLDOWN and the victim VICTIM_GRACE; never on
     * the bearer, a creative player, or while the forms swap.
     */
    static void rules(GameTestHelper h) {
        floor(h, 1, 1, 8);
        ServerPlayer p = bearer(h);
        Husk husk = husk(h, 1.5, 1.5);
        h.addCleanup(ok -> DoorDebuffs.reset(husk));
        RandomSource random = RandomSource.create(11);

        wear(p, DoorUnsealed.Form.SEALED);
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "Sealed: no debuffs");

        wear(p, DoorUnsealed.Form.KEY);
        h.assertTrue(DoorDebuffs.form(p) == DoorUnsealed.Form.KEY, "The key in hand is in key form");
        h.assertTrue(DoorDebuffs.roll(p, husk, 0.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "A chance of nothing gives nothing");
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.KEY_COOLDOWN, random) != null, "Key form: a sure roll gives one");
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "Then the key waits");
        DoorDebuffs.reset(p);
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "And the victim has a moment's grace");
        DoorDebuffs.reset(p, husk);
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.KEY_COOLDOWN, random) != null, "Both waits over: it can come again");

        DoorDebuffs.reset(p, husk);
        h.assertTrue(DoorDebuffs.roll(p, p, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "Never on the bearer");
        ServerPlayer other = DoorUnsealedGameTests.player(h);
        other.setGameMode(GameType.CREATIVE);
        h.assertTrue(DoorDebuffs.roll(p, other, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "Never on a creative player");
        other.setGameMode(GameType.SPECTATOR);
        h.assertTrue(DoorDebuffs.roll(p, other, 1.0, DoorDebuffs.KEY_COOLDOWN, random) == null, "Never on a spectator");

        ItemStack key = wear(p, DoorUnsealed.Form.PANTS);
        h.assertTrue(DoorDebuffs.form(p) == DoorUnsealed.Form.PANTS, "Worn as leggings: pants form");
        CustomData.update(DataComponents.CUSTOM_DATA, key,
                tag -> tag.putLong(DoorUnsealed.SWAP_UNTIL, h.getLevel().getGameTime() + 100));
        h.assertTrue(DoorDebuffs.roll(p, husk, 1.0, DoorDebuffs.PANTS_COOLDOWN, random) == null, "Nothing while the forms swap");
        h.succeed();
    }

    /**
     * Through real hits: in key form the bearer's blows with the key in hand sometimes debuff the target, never with
     * the key put away; in pants form a husk hitting the bearer is sometimes debuffed itself.
     */
    static void hits(GameTestHelper h) {
        floor(h, 1, 1, 8);
        ServerLevel sl = h.getLevel();
        ServerPlayer p = bearer(h);
        Husk husk = husk(h, 2.5, 1.5);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);              // tough, but no boss
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        h.addCleanup(ok -> DoorDebuffs.reset(husk));

        wear(p, DoorUnsealed.Form.KEY);
        int keyProcs = 0;
        for (int i = 0; i < 80; i++) {
            DoorDebuffs.reset(p, husk);
            husk.setHealth(husk.getMaxHealth());
            husk.invulnerableTime = 0;
            husk.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
            if (p.getPersistentData().contains(DoorDebuffs.BEARER_READY)) keyProcs++;
        }
        h.assertTrue(keyProcs > 0 && keyProcs < 80, "Key form: some blows debuff, not every one, got " + keyProcs + "/80");

        ItemStack key = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, key);                                       // (add would put it back in the empty hand)
        int pocketProcs = 0;
        for (int i = 0; i < 40; i++) {
            DoorDebuffs.reset(p, husk);
            husk.setHealth(husk.getMaxHealth());
            husk.invulnerableTime = 0;
            husk.hurtServer(sl, sl.damageSources().playerAttack(p), 1f);
            if (p.getPersistentData().contains(DoorDebuffs.BEARER_READY)) pocketProcs++;
        }
        h.assertTrue(pocketProcs == 0, "A blow without the key in hand gives nothing, got " + pocketProcs);

        // a new player is untouchable for a few seconds after joining, so the bearer's side is fed its hits directly
        wear(p, DoorUnsealed.Form.PANTS);
        int pantsProcs = 0;
        for (int i = 0; i < 80; i++) {
            DoorDebuffs.reset(p, husk);
            DoorDebuffs.hit(p, sl.damageSources().mobAttack(husk), 1f);
            if (p.getPersistentData().contains(DoorDebuffs.BEARER_READY)) pantsProcs++;
        }
        h.assertTrue(pantsProcs > 0 && pantsProcs < 80, "Pants form: some hits debuff the attacker, got " + pantsProcs + "/80");
        int blocked = 0;
        for (int i = 0; i < 40; i++) {
            DoorDebuffs.reset(p, husk);
            DoorDebuffs.hit(p, sl.damageSources().mobAttack(husk), 0f);
            if (p.getPersistentData().contains(DoorDebuffs.BEARER_READY)) blocked++;
        }
        h.assertTrue(blocked == 0, "A hit that did no damage gives nothing, got " + blocked);
        int selfHits = 0;
        for (int i = 0; i < 40; i++) {
            DoorDebuffs.reset(p, husk);
            DoorDebuffs.hit(p, sl.damageSources().playerAttack(p), 1f);
            if (p.getPersistentData().contains(DoorDebuffs.BEARER_READY)) selfHits++;
        }
        h.assertTrue(selfHits == 0, "Hurting yourself gives yourself nothing, got " + selfHits);
        h.succeed();
    }

    // =========================
    // Lost Footing
    // =========================

    /**
     * Thrown again and again round an arena full of lava, fire, cactus, walls and holes, a husk always lands a few
     * blocks off on solid ground, never in or beside anything that hurts, with a clear way back to where it stood.
     */
    static void lostFootingSafe(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        int c = 8;
        floor(h, c, c, 9);
        RandomSource layout = RandomSource.create(5);
        for (int x = c - 9; x <= c + 9; x++)
            for (int z = c - 9; z <= c + 9; z++) {
                if (Math.abs(x - c) <= 1 && Math.abs(z - c) <= 1) continue;
                int roll = layout.nextInt(9);
                if (roll == 0) set(h, x, 1, z, Blocks.LAVA.defaultBlockState());
                else if (roll == 1) set(h, x, 1, z, Blocks.FIRE.defaultBlockState());
                else if (roll == 2) { set(h, x, 1, z, Blocks.STONE.defaultBlockState()); set(h, x, 2, z, Blocks.STONE.defaultBlockState()); }
                else if (roll == 3) set(h, x, 0, z, Blocks.AIR.defaultBlockState());
                else if (roll == 4) set(h, x, 1, z, Blocks.CACTUS.defaultBlockState());
            }
        Husk husk = husk(h, c + .5, c + .5);
        Vec3 home = h.absoluteVec(new Vec3(c + .5, 1, c + .5));
        int thrown = 0;
        for (int seed = 0; seed < 60; seed++) {
            husk.teleportTo(home.x, home.y, home.z);
            husk.setDeltaMovement(Vec3.ZERO);
            if (!DoorDebuffs.throwThroughDoor(husk, null, sl, RandomSource.create(seed), false)) continue;
            thrown++;
            Vec3 at = husk.position();
            BlockPos feet = BlockPos.containing(at);
            double way = flat(at, home);
            h.assertTrue(way >= DoorDebuffs.THROW_LEAST - 1.0E-6 && way <= DoorDebuffs.THROW_MAX + 0.01,
                    "Thrown a few blocks: " + way);
            h.assertTrue(DoorLostCoordinates.safe(husk, sl, feet, at, true), "Lands safe: " + at);
            h.assertTrue(!sl.getBlockState(feet).is(Blocks.LAVA) && !sl.getBlockState(feet.below()).is(Blocks.LAVA),
                    "Never in lava: " + feet);
            h.assertTrue(sl.noCollision(husk, husk.getBoundingBox()), "Never in a block: " + at);
            h.assertTrue(at.y >= home.y - DoorDebuffs.THROW_DOWN - 0.01 && at.y <= home.y + DoorDebuffs.THROW_UP + 0.01,
                    "Never far up or down: " + at);
        }
        h.assertTrue(thrown > 30, "Most throws find somewhere to land, got " + thrown);
        h.succeed();
    }

    /** Walled in, sealed in stone, or a boss: Lost Footing moves nothing, and the draw goes to another debuff. */
    static void lostFootingNowhere(GameTestHelper h) {
        ServerLevel sl = h.getLevel();
        int c = 8;                                                    // the box (2..14) stays clear of the bearer at x 1
        for (int x = c - 6; x <= c + 6; x++)
            for (int y = 0; y <= 6; y++)
                for (int z = c - 6; z <= c + 6; z++) set(h, x, y, z, Blocks.STONE.defaultBlockState());
        set(h, c, 1, c, Blocks.AIR.defaultBlockState());
        set(h, c, 2, c, Blocks.AIR.defaultBlockState());
        Husk husk = husk(h, c + .5, c + .5);
        Vec3 start = husk.position();
        for (int seed = 0; seed < 20; seed++) {
            h.assertTrue(!DoorDebuffs.throwThroughDoor(husk, null, sl, RandomSource.create(seed), false), "Nowhere to go: no throw");
        }
        DoorDebuffs.lostFooting(husk);
        h.assertTrue(husk.position().equals(start), "And it stays where it was");

        ServerPlayer p = bearer(h);
        wear(p, DoorUnsealed.Form.KEY);
        RandomSource random = RandomSource.create(9);
        for (int i = 0; i < 30; i++) {
            husk.removeAllEffects();
            Debuff given = DoorDebuffs.give(p, husk, sl, random);
            h.assertTrue(given != null && given != Debuff.LOST_FOOTING, "Another debuff is drawn instead, got " + given);
        }

        // an open floor, but a boss
        floor(h, c, c, 6);
        for (int x = c - 6; x <= c + 6; x++) for (int z = c - 6; z <= c + 6; z++) for (int y = 5; y <= 6; y++)
            set(h, x, y, z, Blocks.AIR.defaultBlockState());
        makeBoss(husk);
        h.assertTrue(!DoorDebuffs.throwThroughDoor(husk, null, sl, RandomSource.create(1), false), "A boss keeps its footing");
        h.assertTrue(husk.position().equals(start), "and stays put");
        h.succeed();
    }

    /** From inside a hit the throw waits a tick for the hit to finish, then the husk is gone through the Door. */
    static void lostFootingLater(GameTestHelper h) {
        floor(h, 1, 1, 8);
        ServerLevel sl = h.getLevel();
        Husk husk = husk(h, 1.5, 1.5);
        Vec3 start = husk.position();
        h.assertTrue(DoorDebuffs.throwThroughDoor(husk, null, sl, RandomSource.create(2), true), "A landing is found at once");
        h.assertTrue(husk.position().equals(start), "but nothing moves inside the hit");
        h.runAfterDelay(3, () -> {
            h.assertTrue(flat(husk.position(), start) >= DoorDebuffs.THROW_LEAST - 0.5, "A tick later it is gone: " + husk.position());
            h.succeed();
        });
    }
}
