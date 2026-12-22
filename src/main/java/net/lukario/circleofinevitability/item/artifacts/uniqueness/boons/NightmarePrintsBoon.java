package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Footprints of Nightmare (from mode 'fromMode'): the wielder's path on the ground stays black for 'keepSeconds'. An
 * enemy that walks along it is pulled into a nightmare: blinded, slowed, withering for a few seconds.
 */
public final class NightmarePrintsBoon implements UniquenessBoon {
    static final String PRINTS = "nightmare_prints";

    private final int fromMode, keepSeconds;

    public NightmarePrintsBoon(int fromMode, int keepSeconds) {
        this.fromMode = fromMode;
        this.keepSeconds = keepSeconds;
    }

    @Override
    public int minLevel() { return fromMode; }

    @Override
    public Component describe() {
        return Component.literal("Footprints of Nightmare: your path stays black for " + keepSeconds
                + " s; enemies that walk it are dragged into a nightmare (blind, slow, withering).");
    }

    @Override
    public void second(Wielder w) {
        var player = w.player();
        long now = w.level().getGameTime();
        ListTag prints = w.state().getListOrEmpty(PRINTS);
        prints.removeIf(tag -> tag instanceof CompoundTag c && now - c.getLongOr("t", 0L) > keepSeconds * 20L);
        if (player.onGround()) {
            CompoundTag at = new CompoundTag();
            at.putDouble("x", player.getX());
            at.putDouble("y", player.getY());
            at.putDouble("z", player.getZ());
            at.putLong("t", now);
            prints.add(at);
        }
        w.state().put(PRINTS, prints);
        // Each print joins the next one: a mob anywhere on that line stands on the path.
        Vec3 previous = null;
        for (int i = 0; i < prints.size(); i++) {
            CompoundTag c = prints.getCompoundOrEmpty(i);
            Vec3 at = new Vec3(c.getDoubleOr("x", 0), c.getDoubleOr("y", 0), c.getDoubleOr("z", 0));
            w.level().sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + .05, at.z, 2, .25, 0, .25, 0);
            Vec3 from = previous == null || previous.distanceTo(at) > 12 ? at : previous;
            for (LivingEntity enemy : Spells.enemiesOnLine(player, w.level(), from, at, 1.2)) {
                if (Math.abs(enemy.getY() - at.y) > 1.5 || net.lukario.circleofinevitability.status.Slumber.isImmune(enemy)) continue;
                enemy.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                enemy.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
            }
            previous = at;
        }
    }

    @Override
    public void idle(Wielder w) {
        w.state().remove(PRINTS);
    }
}
