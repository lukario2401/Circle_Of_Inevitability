package net.lukario.circleofinevitability.combat;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodData;
import org.jspecify.annotations.Nullable;

/** A shared heal entry point. LivingEntity.heal posts Forge's heal event, preserving NoHeal,
 * Decree, Inversion and other healing rules. Never replace this with setHealth. Health taken from others and given
 * to someone is no healing: transfer.
 *
 * Forge's heal event does not say where a heal comes from. A LivingHealEvent listener can ask here:
 *   Healing.isSpellHealing()                        an attributed Healing.apply call
 *   Healing.isNatural(entity)                       the body itself: a full stomach, peaceful, a creature's own regrowth
 *   Healing.isFrom(MobEffects.REGENERATION)         that effect, whoever or whatever gave it
 * isNatural and isFrom look at who called heal(...), so ask them only from inside the event, and only for whoever your
 * rule holds (the cheap checks first). */
public final class Healing {
    @FunctionalInterface public interface Scale { double factor(LivingEntity source,LivingEntity target); }
    private static final java.util.List<Scale> SCALES=new java.util.ArrayList<>();
    /** Register once at setup. Return 1 for unaffected targets; finite nonnegative values multiply. */
    public static void addScale(Scale rule) { SCALES.add(java.util.Objects.requireNonNull(rule)); }
    private static int spellDepth;
    /** True only during an attributed Healing.apply call; lets auras block natural recovery without blocking spells. */
    public static boolean isSpellHealing() { return spellDepth > 0; }
    private Healing() {}

    private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /** The class that called heal(...) for the heal going on now (null: none is). */
    private static @Nullable Class<?> healer() {
        return STACK.walk(frames -> frames.dropWhile(frame -> !(frame.getMethodName().equals("heal") && LivingEntity.class.isAssignableFrom(frame.getDeclaringClass())))
                .dropWhile(frame -> frame.getMethodName().equals("heal")).findFirst()
                .<Class<?>>map(StackWalker.StackFrame::getDeclaringClass).orElse(null));
    }

    /** From inside a LivingHealEvent: whether 'healed' mends by itself (the food bar, peaceful, a creature's own regrowth).
     *  Potions, effects, spells and golden apples are not natural. */
    public static boolean isNatural(LivingEntity healed) {
        Class<?> by = healer();
        return by != null && (by == FoodData.class || by.isInstance(healed));
    }

    /** From inside a LivingHealEvent: whether this effect does the healing (MobEffects.REGENERATION, INSTANT_HEALTH...). */
    public static boolean isFrom(Holder<MobEffect> effect) {
        return healer() == effect.value().getClass();
    }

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
