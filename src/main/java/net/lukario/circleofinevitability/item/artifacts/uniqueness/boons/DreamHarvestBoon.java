package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/**
 * Dream Harvest (from mode 'fromMode'): whatever dies asleep or of Eternal Slumber leaves its last dream to the
 * wielder: 'healShare' of their maximum health back, and 'absorption' hearts of golden health (refreshed, not stacked).
 */
public final class DreamHarvestBoon implements UniquenessBoon {
    private final int fromMode;
    private final float healShare, absorption;

    public DreamHarvestBoon(int fromMode, float healShare, float absorption) {
        this.fromMode = fromMode;
        this.healShare = healShare;
        this.absorption = absorption;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Dream Harvest: what dies asleep or of Eternal Slumber gives you its last dream: "
                + Math.round(healShare * 100) + "% of your health and " + (int) absorption + " golden hearts.");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        boolean lulled = Timers.of(victim.getPersistentData(), w.level().getGameTime()).active(AllThingsRestBoon.LULLED);
        if (!lulled && !Slumber.isAsleep(victim) && !EternalSlumberBoon.ended(victim)) return;
        var player = w.player();
        Healing.apply(player, player.getMaxHealth() * healShare);
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), absorption * 2));
        w.level().sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(), victim.getEyeY(), victim.getZ(), 8, .2, .3, .2, .03);
    }
}
