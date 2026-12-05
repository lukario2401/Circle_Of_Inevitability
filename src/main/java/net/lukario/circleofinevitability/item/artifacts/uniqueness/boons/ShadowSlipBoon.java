package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Shadow Slip: a blow in melee (from mode 'fromMode' on) misses with 'chance' (scaled by the dark): the wielder
 * dissolves into shadow and stands behind whoever swung.
 */
public final class ShadowSlipBoon implements UniquenessBoon {
    private final int fromMode;
    private final float chance;

    public ShadowSlipBoon(int fromMode, float chance) {
        this.fromMode = fromMode;
        this.chance = chance;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Shadow Slip: " + Math.round(chance * 100) + "% of blows in melee meet only shadow; you stand behind whoever swung.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker != source.getEntity() || amount <= 0) return amount;
        var player = w.player();
        if (player.getRandom().nextFloat() >= chance * Darkness.of(player)) return amount;
        Vec3 behind = attacker.position().subtract(attacker.getLookAngle().multiply(1.6, 0, 1.6));
        w.level().sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 20, .3, .6, .3, .02);
        if (Teleport.fits(player, w.level(), behind)) {
            Teleport.of(player).go(w.level(), behind);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, attacker.getEyePosition());
        }
        w.hear(SoundEvents.ENDERMAN_TELEPORT, .4f, .5f);
        return 0;
    }
}
