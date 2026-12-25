package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.LivingEntity;

/** A shared heal entry point. LivingEntity.heal posts Forge's heal event, preserving NoHeal,
 * Decree, Inversion and other healing rules. Never replace this with setHealth. Health taken from others and given
 * to someone is no healing: transfer. */
public final class Healing {
    @FunctionalInterface public interface Scale { double factor(LivingEntity source,LivingEntity target); }
    private static final java.util.List<Scale> SCALES=new java.util.ArrayList<>();
    /** Register once at setup. Return 1 for unaffected targets; finite nonnegative values multiply. */
    public static void addScale(Scale rule) { SCALES.add(java.util.Objects.requireNonNull(rule)); }
    private static int spellDepth;
    /** True only during an attributed Healing.apply call; lets auras block natural recovery without blocking spells. */
    public static boolean isSpellHealing() { return spellDepth > 0; }
    private Healing() {}
    public static float apply(LivingEntity target, float amount) {
        return apply(target,target,amount);
    }
    public static float apply(LivingEntity source,LivingEntity target,float amount) {
        for(Scale rule:java.util.List.copyOf(SCALES)) {
            double factor=rule.factor(source,target);
            if(!Double.isFinite(factor)||factor<0)return 0;
            amount*=(float)factor;
        }
        if (!target.isAlive() || target.level().isClientSide() || !Float.isFinite(amount) || amount <= 0) return 0;
        float before = target.getHealth();
        spellDepth++;
        try { target.heal(amount); } finally { spellDepth--; }
        return Math.max(0, target.getHealth() - before);
    }

    /**
     * Health that others gave up and this one now has (The Last Hourglass's Equilibrium). It moves, it is not healing:
     * no heal event is posted and no scale applies, so whatever forbids, lessens or answers healing (NoHeal, Rot, a
     * Decree, OneWay, a uniqueness's own price) has no say in it. Only an Absence of healing still holds: there not even
     * health that is simply set comes in. Never for a heal that wants to get round a ban: somebody must have paid it.
     * Returns how much came in.
     */
    public static float transfer(LivingEntity target, float amount) {
        if (!target.isAlive() || target.level().isClientSide() || !Float.isFinite(amount) || amount <= 0) return 0;
        float before = target.getHealth();
        target.setHealth(Math.min(target.getMaxHealth(), before + amount));
        float came = Math.max(0, target.getHealth() - before);
        OneWay.moved(target, came);
        return came;
    }
}
