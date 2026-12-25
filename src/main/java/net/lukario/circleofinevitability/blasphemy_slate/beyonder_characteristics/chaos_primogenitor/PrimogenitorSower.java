package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Implanted;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Chaos Primogenitor: Sow throws a seed at whatever is looked at, and at nothing it goes into the caster's own chest. What grows
 * depends on where it lands (PrimogenitorSeeds.SOILS). Harvest calls every seed in reach: ripe ones open, the others are torn out.
 */
final class PrimogenitorSower implements PrimogenitorPart {

    /** Sow: how far it is thrown, how far it flies in a tick, and how long that takes at least and at most. */
    static final double SOW_REACH = 24, SOW_FLIES = 1.5;
    static final int SOW_LEAST = 3, SOW_MOST = 16;

    /** Harvest: how far it is heard, and what a seed and a sprout that are torn out do to their host and give to the caster. */
    static final double HARVEST_REACH = 48;
    static final float TORN_SEED = 6, TORN_SPROUT = 14;
    static final int LIFE_SEED = 10, LIFE_SPROUT = 20;

    // =========================
    // Sow
    // =========================

    static AbilityWheel.Result sow(ServerPlayer player, ServerLevel sl) {
        PrimogenitorSeeds.Sown sown = aim(player, sl);
        PrimogenitorSeeds.Soil soil = PrimogenitorSeeds.soilOf(sown);
        if (soil == null) return ChaosPrimogenitor.refuse(player, "Nothing takes root there.");
        String lacks = soil.lacks().apply(sown);
        if (!lacks.isEmpty()) return ChaosPrimogenitor.refuse(player, lacks);
        fly(sown, soil);
        return AbilityWheel.Result.DONE;
    }

    /** Throws a seed at that creature, for anyone who can: a mob too. False: nothing would take root in it. */
    static boolean throwAt(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        PrimogenitorSeeds.Sown sown = new PrimogenitorSeeds.Sown(caster, sl, target, target.blockPosition(), target.getBoundingBox().getCenter());
        PrimogenitorSeeds.Soil soil = PrimogenitorSeeds.soilOf(sown);
        if (soil == null || !soil.lacks().apply(sown).isEmpty()) return false;
        fly(sown, soil);
        return true;
    }

    private static void fly(PrimogenitorSeeds.Sown sown, PrimogenitorSeeds.Soil soil) {
        LivingEntity caster = sown.owner();
        int ticks = sown.host() == caster ? SOW_LEAST : Mth.clamp((int) (caster.getEyePosition().distanceTo(sown.at()) / SOW_FLIES), SOW_LEAST, SOW_MOST);
        PrimogenitorFx.seedFlies(caster, sown.sl(), sown.at(), ticks);
        Later.run(sown.sl(), ticks, () -> {
            LivingEntity host = sown.host();
            if (!Spells.casterStillHere(caster, sown.sl()) || host != null && (!host.isAlive() || host.level() != sown.sl())) return;
            if (soil.lacks().apply(sown).isEmpty()) soil.grows().accept(sown);
        });
    }

    /** What the seed would hit: the nearer of the enemy and the friend in sight (a child does not stand in the way of an enemy), a block, or, in empty air, the caster. */
    private static PrimogenitorSeeds.Sown aim(LivingEntity caster, ServerLevel sl) {
        LivingEntity enemy = Spells.aimEnemy(caster, sl, SOW_REACH), friend = Spells.aimAlly(caster, sl, SOW_REACH);
        LivingEntity host = enemy == null ? friend : friend == null || PrimogenitorChildren.isChild(friend) ? enemy : Spells.nearest(List.of(enemy, friend), caster);
        if (host != null) return new PrimogenitorSeeds.Sown(caster, sl, host, host.blockPosition(), host.getBoundingBox().getCenter());
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(SOW_REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
        if (hit.getType() == HitResult.Type.BLOCK) return new PrimogenitorSeeds.Sown(caster, sl, null, hit.getBlockPos(), landsAt(sl, hit));
        return new PrimogenitorSeeds.Sown(caster, sl, caster, caster.blockPosition(), caster.getBoundingBox().getCenter());
    }

    /** On top of the block that was hit; on a tree or a wall where it was hit. */
    private static Vec3 landsAt(ServerLevel sl, BlockHitResult hit) {
        return PrimogenitorSeeds.isTree(sl.getBlockState(hit.getBlockPos())) ? hit.getLocation() : Vec3.atBottomCenterOf(hit.getBlockPos().above());
    }

    // =========================
    // Harvest
    // =========================

    static AbilityWheel.Result harvest(ServerPlayer player, ServerLevel sl) {
        return reap(player, sl) ? AbilityWheel.Result.DONE : ChaosPrimogenitor.refuse(player, "No seed of yours is near enough to hear you.");
    }

    /** Harvest, for anyone. False: there was nothing to harvest. */
    static boolean reap(LivingEntity caster, ServerLevel sl) {
        List<Implanted> near = PrimogenitorSeeds.of(caster).stream().filter(one -> one.host().isAlive() && one.host().level() == sl
                && one.host().distanceToSqr(caster) <= HARVEST_REACH * HARVEST_REACH).toList();
        if (near.isEmpty()) return false;
        PrimogenitorFx.harvest(caster, sl, HARVEST_REACH);
        for (Implanted one : near) {
            if (one.isOver()) continue;
            if (one.isRipe()) PrimogenitorSeeds.open(one, sl);
            else tearOut(caster, one, sl);
        }
        return true;
    }

    private static void tearOut(LivingEntity caster, Implanted one, ServerLevel sl) {
        boolean sprout = one.isLiving();
        LivingEntity host = one.host();
        one.remove();
        PrimogenitorFx.tornOut(host, sl, sprout);
        PrimogenitorLife.give(caster, sprout ? LIFE_SPROUT : LIFE_SEED);
        ChaosPrimogenitor.strike(caster, host, (sprout ? TORN_SPROUT : TORN_SEED) * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.SOWER));
    }
}
