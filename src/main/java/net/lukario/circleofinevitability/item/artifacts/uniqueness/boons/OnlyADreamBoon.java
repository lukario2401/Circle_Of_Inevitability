package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.phys.Vec3;

/**
 * It Was Only a Dream: once every 'cooldownTicks' (by mode) a killing blow was only a dream. The wielder wakes where
 * they stood 'rewindSeconds' ago (if they were in this dimension) with half their health, every harm undone.
 */
public final class OnlyADreamBoon implements UniquenessBoon {
    static final String READY = "dream_ready", TRAIL = "dream_trail";

    private final int[] cooldownTicks;
    private final int rewindSeconds;

    public OnlyADreamBoon(int[] cooldownTicks, int rewindSeconds) {
        this.cooldownTicks = cooldownTicks;
        this.rewindSeconds = rewindSeconds;
    }

    @Override
    public Component describe() {
        return Component.literal("It Was Only a Dream: once every " + cooldownTicks[0] / 20 / 60 + " minutes (Active "
                + cooldownTicks[cooldownTicks.length - 1] / 20 + " s) a killing blow was only a dream: you wake where you stood "
                + rewindSeconds + " s ago, at half health, every harm undone.");
    }

    @Override
    public void second(Wielder w) {
        ListTag trail = w.state().getListOrEmpty(TRAIL);
        CompoundTag at = new CompoundTag();
        at.putDouble("x", w.player().getX());
        at.putDouble("y", w.player().getY());
        at.putDouble("z", w.player().getZ());
        at.putString("dim", w.level().dimension().identifier().toString());
        trail.add(at);
        while (trail.size() > rewindSeconds) trail.removeFirst();
        w.state().put(TRAIL, trail);
    }

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        if (w.level().getGameTime() < w.state().getLongOr(READY, 0L) || source.is(w.uniqueness().damageType())) return false;
        var player = w.player();
        w.state().putLong(READY, w.level().getGameTime() + w.at(cooldownTicks));
        player.setHealth(player.getMaxHealth() / 2);
        player.invulnerableTime = 30;
        player.clearFire();
        player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .map(e -> e.getEffect()).toList().forEach(player::removeEffect);
        w.level().sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1, player.getZ(), 40, .4, .8, .4, .05);
        ListTag trail = w.state().getListOrEmpty(TRAIL);
        if (!trail.isEmpty()) {
            CompoundTag at = trail.getCompoundOrEmpty(0);
            if (at.getStringOr("dim", "").equals(w.level().dimension().identifier().toString()))
                Teleport.of(player).go(w.level(), new Vec3(at.getDoubleOr("x", player.getX()), at.getDoubleOr("y", player.getY()),
                        at.getDoubleOr("z", player.getZ())));
        }
        w.hear(SoundEvents.AMETHYST_BLOCK_RESONATE, 1f, .5f);
        player.sendSystemMessage(Component.literal("You wake with a start. It was only a dream.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        return true;
    }
}
