package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Who a player is fighting right now, for powers that strike "your current foe" by themselves (a shot fired now and
 * then, a curse that follows the fight):
 *
 *   LivingEntity foe = CurrentFoe.of(player, 24, 200);   // within 24 blocks, fought in the last 10 seconds
 *   if (CurrentFoe.inFight(player, 100)) ...              // hit something, or was hit, in the last 5 seconds
 *
 * In order: the one they last hurt, then the one that last hurt them (both only if it happened within 'recentTicks'),
 * then the nearest mob that has them as its target. It must be alive, in the same level, within 'range', a foe
 * (Spells.isFoe, so a friend they slapped by mistake is not) and in plain sight from their eyes.
 *
 * Different from Fleeing (whether they run from a fight) and Companion.LoyalTarget (whom a pet picks).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class CurrentFoe {
    private CurrentFoe() {}

    /** The foe 'player' is fighting, or null when they are not fighting anyone they can see within 'range'. */
    public static @Nullable LivingEntity of(Player player, double range, int recentTicks) {
        if (!(player.level() instanceof ServerLevel sl)) return null;
        LivingEntity hurt = player.getLastHurtMob();
        if (player.tickCount - player.getLastHurtMobTimestamp() <= recentTicks && fits(player, sl, hurt, range)) return hurt;
        LivingEntity hurtBy = player.getLastHurtByMob();
        if (player.tickCount - player.getLastHurtByMobTimestamp() <= recentTicks && fits(player, sl, hurtBy, range)) return hurtBy;
        double r2 = range * range;
        return Spells.nearest(sl.getEntitiesOfClass(Mob.class, new AABB(player.position(), player.position()).inflate(range),
                mob -> mob.getTarget() == player && mob.distanceToSqr(player) <= r2 && fits(player, sl, mob, range)), player);
    }

    /** True when they hurt someone, or someone hurt them, within the last 'recentTicks' ticks. */
    public static boolean inFight(Player player, int recentTicks) {
        boolean hit = player.getLastHurtMob() != null && player.tickCount - player.getLastHurtMobTimestamp() <= recentTicks;
        boolean wasHit = player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() <= recentTicks;
        return hit || wasHit;
    }

    private static boolean fits(Player player, ServerLevel sl, @Nullable LivingEntity one, double range) {
        return one != null && one != player && one.isAlive() && !one.isRemoved() && one.level() == sl
                && one.distanceToSqr(player) <= range * range && Spells.isFoe(player, one)
                && Spells.clearLine(player, sl, player.getEyePosition(), one.getBoundingBox().getCenter());
    }
}
