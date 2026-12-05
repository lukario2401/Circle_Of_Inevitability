package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Eternal Slumber: every blow leaves a stack of Drowse (kept 'keepTicks'). At 'stacks' (by mode) an ordinary mob falls
 * into a sleep it never wakes from; a boss or a player takes 'bossShare' of its maximum health (at most 'bossCap')
 * instead, and the stacks start over. ENDED marks the victims (DreamHarvestBoon, DebtOfNightDrawback read it).
 */
public final class EternalSlumberBoon implements UniquenessBoon {
    public static final String STACKS = "circle_of_inevitability_drowse", AT = "circle_of_inevitability_drowse_at",
            ENDED = "circle_of_inevitability_eternal_slumber";

    private final int[] stacks;
    private final float bossShare, bossCap;
    private final int keepTicks;
    private boolean ending;                     // the ending blow is a hit too: it must not stack again

    public EternalSlumberBoon(int[] stacks, float bossShare, float bossCap, int keepTicks) {
        this.stacks = stacks;
        this.bossShare = bossShare;
        this.bossCap = bossCap;
        this.keepTicks = keepTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Eternal Slumber: each blow adds Drowse. At " + stacks[0] + " (Active " + stacks[stacks.length - 1]
                + ") an ordinary mob falls into a sleep it never wakes from; a boss or a player loses "
                + Math.round(bossShare * 100) + "% of its health instead.");
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        if (ending || victim == w.player() || !victim.isAlive()) return;
        ServerLevel level = w.level();
        var data = victim.getPersistentData();
        long now = level.getGameTime();
        int count = now - data.getLongOr(AT, 0L) > keepTicks ? 1 : data.getIntOr(STACKS, 0) + 1;
        data.putLong(AT, now);
        if (count < w.at(stacks)) {
            data.putInt(STACKS, count);
            level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getEyeY() + .3, victim.getZ(), count * 2, .2, .1, .2, 0);
            return;
        }
        data.putInt(STACKS, 0);
        boolean big = victim instanceof Player || Spells.isBoss(victim);
        float amount = big ? Math.min(bossCap, victim.getMaxHealth() * bossShare) : victim.getMaxHealth() * 4 + 1000;
        if (!big) data.putBoolean(ENDED, true);
        Spells.sound(level, victim.position(), SoundEvents.SOUL_ESCAPE.value(), 1f, .5f);
        level.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(), victim.getEyeY(), victim.getZ(), 12, .3, .4, .3, .02);
        // Later in the tick: this blow's own damage event is still running.
        level.getServer().execute(() -> {
            if (!victim.isAlive()) return;
            ending = true;
            try {
                victim.invulnerableTime = 0;
                victim.hurtServer(level, w.player().damageSources().playerAttack(w.player()), amount);
            } finally {
                ending = false;
            }
        });
    }

    /** True if this entity was taken by Eternal Slumber. */
    public static boolean ended(LivingEntity entity) {
        return entity.getPersistentData().getBooleanOr(ENDED, false);
    }
}
