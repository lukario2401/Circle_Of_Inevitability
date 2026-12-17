package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Pent-up Power: every wound the wielder endures in mode 'storeMode' is held back inside them (after the protection;
 * at most 'maxStored' health points). Every 'everySeconds' of that mode (or once full) all of it bursts out:
 * a shockwave of 'radius' blocks dealing 'releaseShare' of it (as the wielder's blow, so their might counts) and
 * throwing everything back. It strikes monsters, mobs that hunt the wielder and players not allied to them; their pets,
 * villagers and peaceful animals are spared. Nothing endured: nothing released.
 */
public final class PentUpPowerBoon implements UniquenessBoon, OnlyInMode.Bound {
    public static final String STORED = "pent_up_power";

    static final String CLOCK = "pent_up_clock";
    private final int storeMode, everySeconds;
    private final float releaseShare, maxStored;
    private final double radius;

    /** Stores in 'storeMode' and bursts every 'everySeconds' of it (sooner when full). Only in that mode. */
    public PentUpPowerBoon(int storeMode, int everySeconds, float releaseShare, float maxStored, double radius) {
        this.storeMode = storeMode;
        this.everySeconds = Math.max(1, everySeconds);
        this.releaseShare = releaseShare;
        this.maxStored = maxStored;
        this.radius = radius;
    }

    /** The mode it stores wounds in (for tooltips). */
    public int storeMode() { return storeMode; }

    /** The mode its power belongs to (OnlyInMode.Bound): storeMode. */
    @Override public int mode() { return storeMode; }

    public static float stored(Wielder w) { return w.state().getFloatOr(STORED, 0f); }

    @Override
    public Component describe() {
        return Component.literal("Pent-up Power: what you endure in the Beginning is held inside you (up to " + Math.round(maxStored / 2)
                + " hearts) and bursts out every " + everySeconds + " s (at once when full): a " + (int) radius
                + "-block shockwave dealing " + Math.round(releaseShare * 100) + "% of it to your foes.");
    }

    @Override
    public float taken(Wielder w, DamageSource source, float amount) {
        if (OnlyInMode.in(w, storeMode) && amount > 0 && !source.is(w.uniqueness().damageType()))
            w.state().putFloat(STORED, Math.min(maxStored, stored(w) + amount));
        return amount;
    }

    @Override
    public void second(Wielder w) {
        if (!OnlyInMode.in(w, storeMode)) return;
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        if (clock < everySeconds && stored(w) < maxStored) {
            w.state().putInt(CLOCK, clock);
            return;
        }
        w.state().putInt(CLOCK, 0);
        release(w);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == storeMode) {                                              // a fresh start: nothing held from before
            w.state().remove(STORED);
            w.state().putInt(CLOCK, 0);
        }
    }

    /** Lets it all out now. Returns how many were struck. */
    public int release(Wielder w) {
        float stored = stored(w);
        w.state().remove(STORED);
        if (stored <= 0) return 0;
        var player = w.player();
        var level = w.level();
        float damage = stored * releaseShare;
        int struck = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && e.distanceToSqr(player) <= radius * radius && foe(player, e))) {
            e.invulnerableTime = 0;
            e.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
            net.minecraft.world.phys.Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.lengthSqr() > 1e-4) {
                away = away.normalize().scale(1.2 * (1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)));
                e.push(away.x, .4, away.z);
                e.hurtMarked = true;
            }
            struck++;
        }
        AngelOfRedemptionFx.floor(level, AngelOfRedemptionFx.ERUPT_RING, player.position(), radius, AngelOfRedemptionFx.TULIP_CRIMSON, 24, 6f, null);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX() + Math.cos(a) * radius * .6, player.getY() + .5,
                    player.getZ() + Math.sin(a) * radius * .6, 1, 0, 0, 0, 0);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, .7f);
        player.sendOverlayMessage(Component.literal("What you endured bursts out of you: " + Math.round(stored) / 2.0 + " hearts of pent-up power.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
        return struck;
    }

    /** Monsters, mobs hunting the wielder and players not allied to them. */
    static boolean foe(Player wielder, LivingEntity e) {
        if (e instanceof Player other) return !other.isAlliedTo(wielder) && !other.isSpectator() && !other.isCreative();
        if (e instanceof Mob mob && mob.getTarget() == wielder) return true;
        return e instanceof Enemy;
    }
}
