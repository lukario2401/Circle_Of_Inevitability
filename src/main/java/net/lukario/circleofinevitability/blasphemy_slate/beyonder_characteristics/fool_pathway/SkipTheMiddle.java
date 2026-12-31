package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Skip the Middle: the beginning of something is tied to its end. What can be skipped is a list: one more is one skip(...) below, asked from the top. */
final class SkipTheMiddle {

    static final double REACH = 24, FIELD = 4;
    static final int HUSH = 40;

    /** What it does with whatever they look at. False: it was not that. */
    interface Skip { boolean skips(ServerPlayer you, ServerLevel sl, int sequence, @Nullable LivingEntity one, @Nullable BlockPos block); }

    private static final Map<String, Skip> SKIPS = new LinkedHashMap<>();

    static {
        skip("life", (you, sl, sequence, one, block) -> {                                                 // it was born, and it is dead
            if (sequence > 0 || !(one instanceof Mob mob) || Spells.isBoss(one) || Beyonders.isBeyonder(one) || Spells.isFriend(you, one) || mob.isBaby()) return false;
            done(sl, one.position().add(0, one.getBbHeight() + .4, 0), () -> Spells.execute(you, one));
            return true;
        });
        skip("animal", (you, sl, sequence, one, block) -> {
            if (!(one instanceof AgeableMob young) || !young.isBaby()) return false;
            boolean whole = young.getAge() <= -23000;
            done(sl, one.position().add(0, 1.4, 0), () -> {
                young.setAge(0);
                if (whole) FoolDeeds.fooled(you, "time");
            });
            return true;
        });
        skip("cast", (you, sl, sequence, one, block) -> {
            if (one == null || !Spells.isEnemy(you, one)) return false;
            if (Intentions.preparing(one, sl) == null && !one.isUsingItem() && !(one instanceof Creeper creeper && creeper.getSwellDir() > 0)) return false;
            done(sl, one.position().add(0, one.getBbHeight() + .4, 0), () -> Intentions.breakOff(one, sl, FoolPathway.great(one) ? HUSH / 2 : HUSH));
            return true;
        });
        skip("fuse", (you, sl, sequence, one, block) -> {
            Entity fuse = FoolPathway.aimedThing(you, FoolPathway.grownReach(you, 1, REACH));
            if (!(fuse instanceof PrimedTnt)) return false;
            done(sl, fuse.position().add(0, 1.2, 0), fuse::discard);
            return true;
        });
        skip("curse", (you, sl, sequence, one, block) -> {
            LivingEntity sick = one != null && Spells.isFriend(you, one) ? one : you;
            if (Spells.harmfulEffects(sick).isEmpty() && Misfortune.level(sick) == 0 && !Root.isRooted(sick)) return false;
            done(sl, sick.position().add(0, sick.getBbHeight() + .4, 0), () -> {
                Spells.cleanse(sick);
                Cleansing.cleanseStatuses(sick);
                Misfortune.clear(sick);
                Root.remove(sick);
            });
            return true;
        });
        skip("furnace", (you, sl, sequence, one, block) -> {
            if (block == null || !(sl.getBlockEntity(block) instanceof AbstractFurnaceBlockEntity furnace) || furnace.getItem(0).isEmpty()) return false;
            done(sl, Vec3.atCenterOf(block).add(0, 1, 0), () -> {
                for (int tick = 0; tick < 12800 && !furnace.getItem(0).isEmpty() && !furnace.isRemoved(); tick++) AbstractFurnaceBlockEntity.serverTick(sl, block, sl.getBlockState(block), furnace);
            });
            return true;
        });
        skip("potion", (you, sl, sequence, one, block) -> {
            if (block == null || !(sl.getBlockEntity(block) instanceof BrewingStandBlockEntity stand) || stand.getItem(3).isEmpty()) return false;
            done(sl, Vec3.atCenterOf(block).add(0, 1, 0), () -> { for (int tick = 0; tick < 420 && !stand.isRemoved(); tick++) BrewingStandBlockEntity.serverTick(sl, block, sl.getBlockState(block), stand); });
            return true;
        });
        skip("bed", (you, sl, sequence, one, block) -> {                                                  // you have slept
            if (block == null || !(sl.getBlockState(block).getBlock() instanceof BedBlock)) return false;
            done(sl, Vec3.atCenterOf(block).add(0, 1, 0), () -> {
                you.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                Healing.apply(you, you.getMaxHealth());
                Spells.cleanse(you);
            });
            return true;
        });
        skip("field", (you, sl, sequence, one, block) -> {
            if (block == null) return false;
            List<BlockPos> grows = new ArrayList<>();
            boolean seeds = false;
            for (BlockPos pos : BlockPos.betweenClosed(block.offset(-(int) FIELD, -1, -(int) FIELD), block.offset((int) FIELD, 1, (int) FIELD))) if (sl.getBlockState(pos).getBlock() instanceof BonemealableBlock plant && !sl.getBlockState(pos).is(Blocks.GRASS_BLOCK) && plant.isValidBonemealTarget(sl, pos, sl.getBlockState(pos))) {
                grows.add(pos.immutable());
                seeds |= plantAge(sl.getBlockState(pos)) == 0;
            }
            if (grows.isEmpty()) return false;
            if (seeds) FoolDeeds.fooled(you, "time");                                                     // from the seed to the harvest takes more than a day
            done(sl, Vec3.atCenterOf(block).add(0, 1, 0), () -> { for (BlockPos pos : grows) for (int n = 0; n < 12; n++) {
                BlockState state = sl.getBlockState(pos);
                if (!(state.getBlock() instanceof BonemealableBlock plant) || !plant.isValidBonemealTarget(sl, pos, state)) break;
                plant.performBonemeal(sl, sl.getRandom(), pos, state);
            } });
            return true;
        });
        skip("meal", (you, sl, sequence, one, block) -> {
            ItemStack food = you.getMainHandItem();
            if (!food.has(DataComponents.FOOD) || !you.canEat(food.get(DataComponents.FOOD).canAlwaysEat())) return false;
            done(sl, you.position().add(0, 2.2, 0), () -> { if (you.getMainHandItem() == food) you.setItemInHand(InteractionHand.MAIN_HAND, food.finishUsingItem(sl, you)); });
            return true;
        });
    }

    private SkipTheMiddle() {}

    private static int plantAge(BlockState state) { return state.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop ? crop.getAge(state) : -1; }

    private static void skip(String id, Skip skip) { SKIPS.put(id, skip); }

    private static void done(ServerLevel sl, Vec3 over, Runnable then) {
        GraftFx.skips(Eyes.all(sl), over, 0);
        Later.run(sl, GraftFx.SKIPPED, then);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        double reach = FoolPathway.grownReach(player, 1, REACH);
        LivingEntity one = Spells.aimLiving(player, sl, reach, false, who -> who != player);
        BlockPos block = one == null && player.pick(reach, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS ? hit.getBlockPos() : null;
        int sequence = FoolPathway.sequenceOf(player);
        for (Skip skip : SKIPS.values()) if (skip.skips(player, sl, sequence, one, block)) return AbilityWheel.Result.DONE;
        return FoolPathway.refuse(player, "There is nothing here that has begun and not ended");
    }
}
