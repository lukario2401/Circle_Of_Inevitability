package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.HeldShield;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/**
 * Keys 1 and 2 and the passives of Sequence 9 to 5: Cowed, Merciless, the held body, Shakedown, Exit, the shears and the scythe, the bed,
 * the bottles, the hedge. Run: ./gradlew runGameTestServer -PonlyTests=chaos_primogenitor_*
 */
public final class PrimogenitorGardenGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_cowed", () -> PrimogenitorGardenGameTests::cowed);
        FUNCTIONS.register("chaos_primogenitor_merciless", () -> PrimogenitorGardenGameTests::merciless);
        FUNCTIONS.register("chaos_primogenitor_human_shield", () -> PrimogenitorGardenGameTests::humanShield);
        FUNCTIONS.register("chaos_primogenitor_shakedown_exit", () -> PrimogenitorGardenGameTests::shakedownAndExit);
        FUNCTIONS.register("chaos_primogenitor_prune_mow", () -> PrimogenitorGardenGameTests::pruneAndMow);
        FUNCTIONS.register("chaos_primogenitor_bed_concoct", () -> PrimogenitorGardenGameTests::bedAndConcoct);
        FUNCTIONS.register("chaos_primogenitor_bottles", () -> PrimogenitorGardenGameTests::bottles);
        FUNCTIONS.register("chaos_primogenitor_hedge", () -> PrimogenitorGardenGameTests::hedge);
        FUNCTIONS.register("chaos_primogenitor_passives", () -> PrimogenitorGardenGameTests::passives);
    }

    private static final float NEAR = 0.05f;

    private PrimogenitorGardenGameTests() {}

    // =========================
    // Who is in them
    // =========================

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double z) {
        ServerPlayer p = TestKit.player(h).namePrefix("garden-").at(1.5, 1, z).spawn();
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getAbilities().instabuild = false;
        p.getInventory().clearContent();
        look(p, 0);
        h.addCleanup(ok -> {
            Herbs.sober(p);
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static ServerPlayer villain(GameTestHelper h, int sequence) {
        return player(h, ChaosPrimogenitor.PATHWAY, sequence, .5);
    }

    private static void look(ServerPlayer p, float yaw) {
        p.setYRot(yaw);
        p.setXRot(0);
        p.setYHeadRot(yaw);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z, float health) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, health, health);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    /** What a blow of so much from that one takes off this one. */
    private static float blow(LivingEntity by, LivingEntity on, float damage) {
        float before = on.getHealth();
        on.invulnerableTime = 0;
        on.hurtServer((net.minecraft.server.level.ServerLevel) on.level(),
                by instanceof ServerPlayer player ? by.damageSources().playerAttack(player) : by.damageSources().mobAttack(by), damage);
        return before - on.getHealth();
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < NEAR;
    }

    // =========================
    // Key 1
    // =========================

    /** The glare: everyone is Cowed, a boss for half as long, the weak run, and whoever is afraid hits a quarter less hard. */
    private static void cowed(GameTestHelper h) {
        ServerPlayer p = villain(h, 9), other = player(h, "none", 9, 2.5);
        Mob boss = mob(h, EntityTypes.PIG, .7, 1.8, 200), weak = mob(h, EntityTypes.PIG, 2.3, 1.8, 5);
        h.assertTrue(near(blow(other, p, 8), 8), "Nobody is afraid yet");
        p.setHealth(p.getMaxHealth());
        h.assertTrue(PrimogenitorVillain.frighten(p, h.getLevel()), "Somebody is there");
        h.assertTrue(PrimogenitorVillain.isCowed(other, p) && PrimogenitorVillain.isCowed(boss, p) && !PrimogenitorVillain.isCowed(p, other), "They are afraid of the villain, not the other way round");
        h.assertTrue(near(blow(other, p, 8), 6), "A quarter less");
        h.assertTrue(Fear.isAfraid(weak) && !Fear.isAfraid(boss) && !Fear.isAfraid(other), "Only the weak creature runs");
        h.runAfterDelay(PrimogenitorVillain.COWED_TICKS / 2 + 5, () -> {
            h.assertTrue(!PrimogenitorVillain.isCowed(boss, p) && PrimogenitorVillain.isCowed(other, p), "A boss is over it after half the time");
            h.succeed();
        });
    }

    /** 4, and 8 on someone Cowed, who goes down. Whoever sees a kill is Cowed. */
    private static void merciless(GameTestHelper h) {
        ServerPlayer p = villain(h, 9);
        Mob target = mob(h, EntityTypes.PIG, 1.5, 2, 40), witness = mob(h, EntityTypes.PIG, .7, 2.3, 40);
        h.assertTrue(PrimogenitorVillain.strikeAt(p, target, h.getLevel()) && near(target.getHealth(), 36) && !Root.isRooted(target), "4: " + target.getHealth());
        PrimogenitorVillain.cow(p, target, h.getLevel(), 100);
        h.assertTrue(PrimogenitorVillain.strikeAt(p, target, h.getLevel()) && near(target.getHealth(), 28) && Root.has(target, RootRestriction.ATTACK), "8, and down: " + target.getHealth());
        h.assertTrue(!PrimogenitorVillain.isCowed(witness, p), "Nobody has died");
        target.setHealth(1);
        PrimogenitorVillain.strikeAt(p, target, h.getLevel());
        h.assertTrue(!target.isAlive() && PrimogenitorVillain.isCowed(witness, p), "It saw that");
        h.succeed();
    }

    /** The held body takes what comes from the front and nothing from behind, gets thrown, and a boss is not held at all. */
    private static void humanShield(GameTestHelper h) {
        ServerPlayer p = villain(h, 9), other = player(h, "none", 9, 2.5);
        Mob held = mob(h, EntityTypes.PIG, 1.5, 1.5, 40), boss = mob(h, EntityTypes.PIG, .6, 2.3, 200);
        h.assertTrue(!PrimogenitorVillain.grab(p, boss, h.getLevel()), "Not a boss");
        h.assertTrue(PrimogenitorVillain.grab(p, held, h.getLevel()) && HeldShield.heldBy(p) == held && HeldShield.holderOf(held) == p, "By the collar");
        h.assertTrue(near(blow(other, p, 6), 0) && near(held.getHealth(), 34), "It takes the blow: " + held.getHealth());
        Vec3 behind = p.position().add(0, 0, -1.5);
        other.setPos(behind);
        h.assertTrue(near(blow(other, p, 6), 6) && near(held.getHealth(), 34), "Not from behind");
        other.setPos(p.position().add(0, 5, 0));
        h.assertTrue(PrimogenitorVillain.throwShield(p, h.getLevel()) && HeldShield.heldBy(p) == null, "Away with it");
        h.runAfterDelay(20, () -> {
            h.assertTrue(near(held.getHealth(), 29) && !Root.has(held, RootRestriction.MOVE), "5 when it lands: " + held.getHealth());
            h.assertTrue(PrimogenitorVillain.grab(p, other, h.getLevel()) && HeldShield.ticksLeft(p) == PrimogenitorVillain.PLAYER_TEARS_FREE, "A player is loose after 2 seconds");
            HeldShield.release(p);
            h.succeed();
        });
    }

    /** Only the frightened pay, and once a day. Smoke: unseen, a step away, and the next blow is a hard one. */
    private static void shakedownAndExit(GameTestHelper h) {
        ServerPlayer p = villain(h, 9);
        Mob villager = mob(h, EntityTypes.VILLAGER, 1.5, 2.3, 40);
        h.assertTrue(!PrimogenitorVillain.shakeDown(p, villager, h.getLevel()).isEmpty(), "It is not afraid");
        PrimogenitorVillain.cow(p, villager, h.getLevel(), 100);
        h.assertTrue(PrimogenitorVillain.shakeDown(p, villager, h.getLevel()).isEmpty(), "Now it is");
        int emeralds = h.getLevel().getEntitiesOfClass(ItemEntity.class, villager.getBoundingBox().inflate(3), one -> one.getItem().is(Items.EMERALD)).stream().mapToInt(one -> one.getItem().getCount()).sum();
        h.assertTrue(emeralds >= PrimogenitorVillain.EMERALDS_LEAST && emeralds <= PrimogenitorVillain.EMERALDS_MOST, "Some emeralds: " + emeralds);
        h.assertTrue(!PrimogenitorVillain.shakeDown(p, villager, h.getLevel()).isEmpty(), "Once a day");
        villager.discard();

        Vec3 from = p.position();
        look(p, 180);
        h.assertTrue(PrimogenitorVillain.leave(p, h.getLevel()) && Concealment.isHidden(p) && p.getZ() > from.z + 1, "Backwards, unseen: " + p.position().subtract(from));
        Mob target = mob(h, EntityTypes.PIG, 1.5, .5, 40);
        PrimogenitorVillain.strikeAt(p, target, h.getLevel());
        h.assertTrue(near(target.getHealth(), 32) && !Concealment.isHidden(p), "As if it were Cowed");
        PrimogenitorVillain.strikeAt(p, target, h.getLevel());
        h.assertTrue(near(target.getHealth(), 28), "Only the first one");
        h.succeed();
    }

    // =========================
    // Key 2
    // =========================

    /** The best good effect of an enemy, the worst bad one of a friend; ripe wheat is cut and sown again. */
    private static void pruneAndMow(GameTestHelper h) {
        ServerPlayer p = villain(h, 8);
        Mob target = mob(h, EntityTypes.PIG, 1.5, 2.3, 40);
        target.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 2));
        target.addEffect(new MobEffectInstance(MobEffects.SPEED, 4000, 0));
        h.assertTrue(PrimogenitorGardener.pruneOne(p, target, h.getLevel()) && near(target.getHealth(), 33), "7: " + target.getHealth());
        h.assertTrue(!target.hasEffect(MobEffects.STRENGTH) && target.hasEffect(MobEffects.SPEED), "The strongest one goes");
        h.assertTrue(!PrimogenitorGardener.pruneOne(p, p, h.getLevel()), "Nothing foul on them");
        p.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 1));
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 400, 0));
        h.assertTrue(PrimogenitorGardener.pruneOne(p, p, h.getLevel()) && !p.hasEffect(MobEffects.WITHER) && p.hasEffect(MobEffects.SLOWNESS), "The worst one goes");

        BlockPos ground = new BlockPos(0, 1, 1), crop = new BlockPos(0, 2, 1);
        h.setBlock(ground, Blocks.FARMLAND);
        h.setBlock(crop, ((CropBlock) Blocks.WHEAT).getStateForAge(CropBlock.MAX_AGE));
        h.assertTrue(PrimogenitorGardener.swing(p, h.getLevel()) && near(target.getHealth(), 26), "The scythe: " + target.getHealth());
        h.assertTrue(h.getBlockState(crop).getBlock() instanceof CropBlock wheat && wheat.getAge(h.getBlockState(crop)) == 0, "Sown again");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(3), one -> one.getItem().is(Items.WHEAT)).isEmpty(), "And harvested");
        h.succeed();
    }

    /** Four herbs when it is ripe, over and over; the oldest bed makes room; two herbs are a bottle, a second later. */
    private static void bedAndConcoct(GameTestHelper h) {
        ServerPlayer p = villain(h, 8);
        h.setBlock(new BlockPos(1, 0, 0), Blocks.DIRT);                    // a bed without ground is over
        Herbs.Bottle bark = Herbs.bottle("bark_agent"), tonic = Herbs.bottle("nest_tonic");
        h.assertTrue(!PrimogenitorGardener.lacksFor(p, bark).isEmpty(), "No herbs, no bottle");
        PrimogenitorGardener.Bed first = PrimogenitorGardener.plant(p, p.position(), "motherwort", h.getLevel());
        PrimogenitorGardener.Bed bed = PrimogenitorGardener.plant(p, p.position(), "ironbark", h.getLevel());
        h.assertTrue(PrimogenitorGardener.beds(p.getUUID()).equals(java.util.List.of(bed)) && first != bed, "One bed at Sequence 8");
        PrimogenitorGardener.tend(bed);
        h.assertTrue(Herbs.count(p, "ironbark") == 0 && !bed.isRipe(), "Not ripe");
        bed.sown -= PrimogenitorGardener.BED_RIPENS;
        PrimogenitorGardener.tend(bed);
        h.assertTrue(Herbs.count(p, "ironbark") == PrimogenitorGardener.BED_HERBS && !bed.isRipe(), "Picked, and it grows again");

        h.assertTrue(PrimogenitorGardener.lacksFor(p, bark).isEmpty() && !PrimogenitorGardener.lacksFor(p, tonic).isEmpty(), "Bark, but no tonic yet");
        PrimogenitorGardener.brew(p, bark, h.getLevel());
        h.assertTrue(Herbs.count(p, "ironbark") == 2, "Two of them");
        SoulCore.setSequence(p, 6);
        h.assertTrue(PrimogenitorGardener.lacksFor(p, Herbs.bottle("healing_agent")).isEmpty(), "Life stands in for herbs");
        h.assertTrue(!PrimogenitorGardener.lacksFor(p, tonic).isEmpty(), "But not for a nest");
        p.getInventory().add(new ItemStack(ModItems.PRIMOGENITOR_NEST.get()));
        h.assertTrue(PrimogenitorGardener.lacksFor(p, tonic).isEmpty() && PrimogenitorGardener.bedsOf(p) == 2, "With a nest");
        h.runAfterDelay(PrimogenitorGardener.CONCOCT_TICKS + 2, () -> {
            h.assertTrue(p.getInventory().contains(stack -> Herbs.bottleIn(stack) == bark), "The bottle");
            h.succeed();
        });
    }

    /** Healing, bark, and five poisoned blows of which the last takes the breath; thrown, each finds its side. */
    private static void bottles(GameTestHelper h) {
        ServerPlayer p = villain(h, 8);
        Mob drinker = mob(h, EntityTypes.PIG, .7, 1.5, 40), target = mob(h, EntityTypes.PIG, 1.7, 1.5, 100);
        Herbs.drink(target, "bark_agent", h.getLevel());
        h.assertTrue(near(blow(drinker, target, 10), 7), "Bark: 30% less");
        target.invulnerableTime = 0;
        float before = target.getHealth();
        target.hurtServer(h.getLevel(), target.damageSources().inFire(), 4);
        h.assertTrue(near(before - target.getHealth(), 5), "But fire: " + (before - target.getHealth()));
        Herbs.sober(target);

        Herbs.drink(drinker, "scorpion_poison", h.getLevel());
        for (int blow = 1; blow < Herbs.POISONED_BLOWS; blow++) h.assertTrue(near(blow(drinker, target, 2), 2), "Blow " + blow);
        h.assertTrue(target.hasEffect(MobEffects.POISON) && !Root.has(target, RootRestriction.ATTACK) && Herbs.poisonedBlows(drinker) == 1, "Poisoned, still breathing");
        h.assertTrue(near(blow(drinker, target, 2), 12) && Root.has(target, RootRestriction.ATTACK) && Herbs.poisonedBlows(drinker) == 0, "The fifth");
        target.removeEffect(MobEffects.POISON);

        p.setHealth(4);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400));
        Herbs.breaks(p, p.position(), "scorpion_poison", h.getLevel());
        h.assertTrue(target.hasEffect(MobEffects.POISON), "Enemies get the poison");
        Herbs.breaks(p, p.position(), "healing_agent", h.getLevel());
        h.assertTrue(!p.hasEffect(MobEffects.POISON) && target.hasEffect(MobEffects.POISON), "Friends the cure");
        h.runAfterDelay(Herbs.HEAL_BEATS * Herbs.HEAL_EVERY + 5, () -> {
            h.assertTrue(p.getHealth() >= 4 + Herbs.HEALS - NEAR, "6 hearts: " + p.getHealth());
            h.succeed();
        });
    }

    /** It stands, it pricks whoever touches it, and it goes when it is called off. */
    private static void hedge(GameTestHelper h) {
        ServerPlayer p = villain(h, 8);
        Mob touches = mob(h, EntityTypes.PIG, 1.5, 1.5, 40);
        h.assertTrue(PrimogenitorGardener.raiseHedge(p, touches.position(), 0, h.getLevel()) && Wall.isRaised(p, PrimogenitorGardener.HEDGE), "A hedge");
        h.assertTrue(near(touches.getHealth(), 38) && near(p.getHealth(), p.getMaxHealth()), "2 a second, not to its Gardener: " + touches.getHealth());
        Wall.close(p, PrimogenitorGardener.HEDGE);
        h.runAfterDelay(25, () -> {
            h.assertTrue(near(touches.getHealth(), 38), "Nothing pricks where nothing stands");
            h.succeed();
        });
    }

    // =========================
    // Passives
    // =========================

    private static void passives(GameTestHelper h) {
        ServerPlayer p = villain(h, 8);
        Mob target = mob(h, EntityTypes.PIG, 1.5, 1.8, 100);
        PrimogenitorPassives.keepBody(p);
        h.assertTrue(p.getMaxHealth() >= 20 + PrimogenitorPassives.ROBUST_HEALTH - NEAR, "Two more hearts: " + p.getMaxHealth());
        h.assertTrue(PrimogenitorPassives.healthOf(9) == 4 && PrimogenitorPassives.healthOf(4) == 12, "Two hearts, then six");
        h.assertTrue(near(blow(p, target, 10), 11), "10% more with bare hands");
        p.getInventory().setItem(p.getInventory().getSelectedSlot(), new ItemStack(Items.SHEARS));
        h.assertTrue(near(blow(p, target, 10), 14.3f), "And 30% on top with shears");
        float before = p.getHealth();
        p.hurtServer(h.getLevel(), p.damageSources().cactus(), 4);
        h.assertTrue(near(p.getHealth(), before), "No thorn hurts a Gardener");
        h.assertTrue(!PrimogenitorPassives.isCursed(target), "Nothing is wrong with it");
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        h.assertTrue(PrimogenitorPassives.isCursed(target), "Now there is");
        h.assertTrue(PrimogenitorPassives.cheaper(p) == 0, "No discount yet");
        SoulCore.setSequence(p, 5);
        Herbs.drink(p, "nest_tonic", h.getLevel());
        h.assertTrue(near((float) PrimogenitorPassives.cheaper(p), 0.3f) && PrimogenitorPassives.off(20, 0.3) == 6 && PrimogenitorPassives.off(1, 0.1) == 1, "Beauty and the tonic");
        h.succeed();
    }
}
