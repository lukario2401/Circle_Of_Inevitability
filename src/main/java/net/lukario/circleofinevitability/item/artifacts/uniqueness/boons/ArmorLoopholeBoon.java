package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A Loophole in Their Armor: every 'every'-th blow the wielder lands with their own hand (not an ability, not a shot)
 * finds the gap: it hits as if the victim wore no armor at all. Reusable by any uniqueness.
 */
public final class ArmorLoopholeBoon implements UniquenessBoon {
    public static final String COUNT = "armor_loophole_count";
    private final int every;

    public ArmorLoopholeBoon(int every) {
        this.every = Math.max(1, every);
    }

    @Override
    public Component describe() {
        return Component.literal("A Loophole in Their Armor: every " + ordinal(every) + " blow you land with your own hand ignores armor.");
    }

    private static String ordinal(int n) {
        return n + (n % 100 / 10 == 1 ? "th" : switch (n % 10) { case 1 -> "st"; case 2 -> "nd"; case 3 -> "rd"; default -> "th"; });
    }

    /** True if this is one of the wielder's own blows (a swing), not an ability or a shot. */
    public static boolean ownBlow(Wielder w, LivingEntity victim, DamageSource source) {
        return source.getDirectEntity() == w.player() && source.getEntity() == w.player() && !Spells.isSpellHit(victim);
    }

    /** The damage that, after 'victim's armor, comes to what 'amount' would without it. */
    public static float throughArmor(LivingEntity victim, DamageSource source, float amount) {
        float armor = victim.getArmorValue();
        if (armor <= 0 || amount <= 0) return amount;
        float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float after = CombatRules.getDamageAfterAbsorb(victim, amount, source, armor, toughness);
        return after <= 0 ? amount : amount * amount / after;
    }

    @Override
    public float dealt(Wielder w, LivingEntity victim, DamageSource source, float amount) {
        if (!ownBlow(w, victim, source)) return amount;
        int count = w.state().getIntOr(COUNT, 0) + 1;
        if (count < every) {
            w.state().putInt(COUNT, count);
            return amount;
        }
        w.state().putInt(COUNT, 0);
        w.uniqueness().effects().armorLoophole(w.level(), w.player(), victim);
        return throughArmor(victim, source, amount);
    }
}
