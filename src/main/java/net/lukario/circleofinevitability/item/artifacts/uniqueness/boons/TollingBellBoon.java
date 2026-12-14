package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Tolling Bell: in mode 'mode' (the End) a bell of redemption hangs over the wielder and tolls every
 * 'everySeconds': a crimson ring spreads 'radius' blocks and every foe in it (monsters, mobs hunting the wielder,
 * players not allied to them) takes 'damage' as the wielder's magic, is slowed and glows for 'effectTicks'.
 */
public final class TollingBellBoon implements UniquenessBoon {
    static final String CLOCK = "tolling_bell_clock";

    private final int mode, everySeconds, effectTicks;
    private final float damage;
    private final double radius;

    public TollingBellBoon(int mode, int everySeconds, float damage, double radius, int effectTicks) {
        this.mode = mode;
        this.everySeconds = everySeconds;
        this.damage = damage;
        this.radius = radius;
        this.effectTicks = effectTicks;
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("The Tolling Bell: a bell tolls over you every " + everySeconds + " s. Every foe within "
                + (int) radius + " blocks takes " + NightTendrilsBoon.hearts(damage) + " hearts, is slowed and glows for "
                + effectTicks / 20 + " s.");
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == mode) w.state().putInt(CLOCK, everySeconds - 1);         // the first toll as the End begins
    }

    @Override
    public void second(Wielder w) {
        if (w.corruptionLevel() != mode) return;
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        if (clock < everySeconds) {
            w.state().putInt(CLOCK, clock);
            return;
        }
        w.state().putInt(CLOCK, 0);
        toll(w);
    }

    /** One toll now. Returns how many were struck. */
    public int toll(Wielder w) {
        ServerPlayer player = w.player();
        ServerLevel level = w.level();
        Vec3 over = player.position().add(0, player.getBbHeight() + .9, 0);
        AngelOfRedemptionFx.flash(level, AngelOfRedemptionFx.REDEMPTION_BELL, over, player.getYRot(), AngelOfRedemptionFx.TULIP_CRIMSON, .9f, 22);
        AngelOfRedemptionFx.floor(level, AngelOfRedemptionFx.ERUPT_RING, player.position(), radius, AngelOfRedemptionFx.TULIP_CRIMSON, 16, 4f, null);
        AngelOfRedemptionFx.ripples(level, player.position().add(0, .1, 0), AngelOfRedemptionFx.TULIP_CRIMSON, 3);
        level.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.4f, .55f);
        AngelOfRedemptionFx.sound(level, player.position(), "the_end", .6f, 1f);
        int struck = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && e.distanceToSqr(player) <= radius * radius && PentUpPowerBoon.foe(player, e))) {
            e.invulnerableTime = 0;
            e.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, effectTicks, 1), player);
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, effectTicks, 0), player);
            AngelOfRedemptionFx.cracks(level, e.position().add(0, e.getBbHeight() * .5, 0), AngelOfRedemptionFx.TULIP_CRIMSON, 4, .4);
            struck++;
        }
        if (struck > 0) w.reveal(this);
        return struck;
    }
}
