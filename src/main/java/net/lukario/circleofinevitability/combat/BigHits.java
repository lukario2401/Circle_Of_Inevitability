package net.lukario.circleofinevitability.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Telling a big blow from a small one, and showing where a blow went when it was passed on: for any power that answers
 * only heavy hits (the Fool's Damage Transfer, a ward that breaks only on a big hit, a "stagger" price).
 *
 *   if (BigHits.is(player, amount, 5f, .25f)) amount *= .5f;          // at least 5 and at least a quarter of max health
 *   BigHits.intoGround(sl, player, 24);                              // the blow cracks the ground under them
 *
 * is: a hit counts as big when it is at least 'floor' AND at least 'shareOfMax' of the target's maximum health, so a
 * weak mob's scratch never counts and a tank's fair blow still can. ground: the block someone stands on (or the one
 * just under them); intoGround: that block's dust bursts out, as if the blow went into it.
 */
public final class BigHits {

    private BigHits() {}

    /** True when 'amount' is at least 'floor' and at least 'shareOfMax' of 'target''s maximum health. */
    public static boolean is(LivingEntity target, float amount, float floor, float shareOfMax) {
        return amount >= floor && amount + 1.0E-3f >= target.getMaxHealth() * shareOfMax;   // 30% of 100 is 30.000002 in floats
    }

    /** The position of the block 'who' stands on (or the one under their feet when they are in the air). */
    public static BlockPos ground(LivingEntity who) {
        return BlockPos.containing(who.getX(), who.getY() - .2, who.getZ());
    }

    /** The block 'who' stands on; air when they are in the air. */
    public static BlockState groundState(ServerLevel sl, LivingEntity who) {
        return sl.getBlockState(ground(who));
    }

    /** 'count' bits of the block under 'who' burst out around their feet (nothing when it is air). */
    public static void intoGround(ServerLevel sl, LivingEntity who, int count) {
        BlockState state = groundState(sl, who);
        if (state.isAir()) return;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), who.getX(), who.getY() + .05, who.getZ(),
                count, .5, .05, .5, .15);
    }
}
