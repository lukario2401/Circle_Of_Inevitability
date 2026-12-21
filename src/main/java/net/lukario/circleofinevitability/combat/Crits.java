package net.lukario.circleofinevitability.combat;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * Vanilla's melee critical hit, asked before the swing lands. The game decides a crit inside Player.attack, after
 * AttackEntityEvent and before the hurt, and tells no one; a power that cares (a crit that fizzles, a crit that heals)
 * asks this rule at AttackEntityEvent, notes the target for that tick, and matches it when that target is hurt by that
 * player's own hand in the same tick:
 *
 *   if (Crits.wouldCrit(player)) noted.put(player.getUUID(), new Swing(target.getUUID(), gameTime));
 *   ...at the hurt: same tick, same target, source.getDirectEntity() == player -> it was the crit
 *   float plain = amount / Crits.MULTIPLIER;          // what it would have been without the crit
 *
 * The rule: a charged swing (attack strength over 0.9) while falling, not on the ground, a ladder or a vine, not in
 * water, not blind, not riding and not sprinting. A mod that changes the multiplier (Forge's CriticalHitEvent) is not
 * seen. Used by the Mist Sphere's crit fizzle (CritFizzle) and the Wheel of Fortune's Luck (WheelOfFortuneLuck).
 */
public final class Crits {

    /** Vanilla's crit damage multiplier. */
    public static final float MULTIPLIER = 1.5f;

    private Crits() {}

    /** The game's own rule for a melee crit, asked before the swing lands (AttackEntityEvent). */
    public static boolean wouldCrit(Player player) {
        return player.getAttackStrengthScale(.5f) > .9f && player.fallDistance > 0 && !player.onGround()
                && !player.onClimbable() && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.isPassenger() && !player.isSprinting();
    }
}
