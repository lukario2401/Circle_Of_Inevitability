package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.phys.Vec3;

/**
 * Return to the Beginning: each time a turning uniqueness (Uniqueness.turns) turns into mode 'beginMode', it marks
 * where and how the wielder stands. Once per circle, a killing blow does not kill: the wielder is back at that mark,
 * with the health they had then (at least 'minHealthShare' of their maximum), every harm undone.
 */
public final class ReturnToBeginningBoon implements UniquenessBoon {
    static final String MARK = "beginning_mark", USED = "beginning_used";

    private final int beginMode;
    private final float minHealthShare;

    public ReturnToBeginningBoon(int beginMode, float minHealthShare) {
        this.beginMode = beginMode;
        this.minHealthShare = minHealthShare;
    }

    @Override
    public Component describe() {
        return Component.literal("Return to the Beginning: once in every circle, a killing blow sends you back to where you stood when "
                + "the circle began, with the health you had then (at least " + Math.round(minHealthShare * 100) + "%), every harm undone.");
    }

    @Override
    public void second(Wielder w) {
        if (!w.state().contains(MARK)) mark(w);
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == beginMode) mark(w);
    }

    private static void mark(Wielder w) {
        var player = w.player();
        CompoundTag at = new CompoundTag();
        at.putDouble("x", player.getX());
        at.putDouble("y", player.getY());
        at.putDouble("z", player.getZ());
        at.putFloat("health", player.getHealth());
        at.putString("dim", w.level().dimension().identifier().toString());
        w.state().put(MARK, at);
        w.state().putBoolean(USED, false);
    }

    /** True if the return is still unspent in this circle. */
    public static boolean ready(Wielder w) { return !w.state().getBooleanOr(USED, false); }

    @Override
    public boolean savesFromDeath(Wielder w, DamageSource source) {
        if (!ready(w) || source.is(w.uniqueness().damageType())) return false;
        var player = w.player();
        CompoundTag at = w.state().getCompoundOrEmpty(MARK);
        w.state().putBoolean(USED, true);
        player.setHealth(Math.max(at.getFloatOr("health", 0f), player.getMaxHealth() * minHealthShare));
        player.invulnerableTime = 30;
        player.clearFire();
        player.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                .map(e -> e.getEffect()).toList().forEach(player::removeEffect);
        w.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, .4, .8, .4, .05);
        if (at.getStringOr("dim", "").equals(w.level().dimension().identifier().toString()))
            Teleport.of(player).go(w.level(), new Vec3(at.getDoubleOr("x", player.getX()), at.getDoubleOr("y", player.getY()),
                    at.getDoubleOr("z", player.getZ())));
        w.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, .4, .8, .4, .05);
        w.hear(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 1f, .7f);
        player.sendSystemMessage(Component.literal("Everything returns to its beginning. So do you.").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
        return true;
    }

    /** Debug/tests: how many circles the wielder has closed with it. */
    public static int circles(Wielder w) { return w.state().getIntOr(Uniqueness.CIRCLES, 0); }
}
