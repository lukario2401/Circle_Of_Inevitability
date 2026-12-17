package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Underwater Breathing (Sequence 7): the wearer breathes underwater. A short, quiet Water Breathing (no particles) is
 * kept on them while it works and topped up each second; when it stops, only that quiet one is taken off (a potion of
 * Water Breathing they drank stays), and their air is full again when they come up.
 */
public final class FoolUnderwaterBreathing extends FoolPassive {
    public static final int SEQUENCE = 7;
    /** How long each top-up of Water Breathing lasts; renewed once a second, below half of it. */
    public static final int EFFECT_TICKS = 60;

    FoolUnderwaterBreathing() {
        super(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Underwater Breathing: you breathe underwater.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        MobEffectInstance has = player.getEffect(MobEffects.WATER_BREATHING);
        if (has == null || (!has.isInfiniteDuration() && has.getDuration() < EFFECT_TICKS / 2))
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, EFFECT_TICKS, 0, true, false, true));
        if (player.getAirSupply() < player.getMaxAirSupply()) player.setAirSupply(player.getMaxAirSupply());
    }

    @Override
    public void idle(Wielder w) {
        ServerPlayer player = w.player();
        MobEffectInstance has = player.getEffect(MobEffects.WATER_BREATHING);
        if (ours(has)) player.removeEffect(MobEffects.WATER_BREATHING);
    }

    /** True for the quiet top-up this power gives (ambient, no particles, never longer than EFFECT_TICKS). */
    static boolean ours(MobEffectInstance effect) {
        return effect != null && effect.isAmbient() && !effect.isVisible() && !effect.isInfiniteDuration()
                && effect.getDuration() <= EFFECT_TICKS && effect.getAmplifier() == 0;
    }
}
