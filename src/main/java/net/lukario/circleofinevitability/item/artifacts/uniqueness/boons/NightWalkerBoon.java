package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Walker of the Night: sprinting in the dark (at least 'minDark') the wielder becomes a shadow: 'speed' faster (by
 * mode, a share of their speed), and silent. And sleepless eyes: they see in the dark (Night Vision) while it works.
 * The speed is a transient modifier, taken off the second they leave the dark, stop sprinting or take it off.
 */
public final class NightWalkerBoon implements UniquenessBoon {
    private static final Identifier SPEED = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "night_walker_speed");
    static final String SHADOW = "night_walker_shadow";

    private final float[] speed;
    private final float minDark;

    public NightWalkerBoon(float[] speed, float minDark) {
        this.speed = speed;
        this.minDark = minDark;
    }

    @Override
    public Component describe() {
        return Component.literal("Walker of the Night: sprinting in the dark you become a silent shadow, "
                + Math.round(speed[0] * 100) + "% faster (Active " + Math.round(speed[speed.length - 1] * 100)
                + "%). Your sleepless eyes see in the dark.");
    }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 15, 0, false, false, false));
        var attribute = player.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean shadow = player.isSprinting() && Darkness.of(player) >= minDark;
        if (attribute != null) {
            if (shadow) attribute.addOrUpdateTransientModifier(new AttributeModifier(SPEED, w.at(speed),
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            else attribute.removeModifier(SPEED);
        }
        boolean was = w.state().getBooleanOr(SHADOW, false);
        if (shadow != was) {
            player.setSilent(shadow);
            w.state().putBoolean(SHADOW, shadow);
        }
        if (shadow) w.level().sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + .9, player.getZ(), 8, .3, .5, .3, 0);
    }

    @Override
    public void idle(Wielder w) {
        var attribute = w.player().getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute != null) attribute.removeModifier(SPEED);
        if (w.state().getBooleanOr(SHADOW, false)) {
            w.player().setSilent(false);
            w.state().putBoolean(SHADOW, false);
        }
    }
}
