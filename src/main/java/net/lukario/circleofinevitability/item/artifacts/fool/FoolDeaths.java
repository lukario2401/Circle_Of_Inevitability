package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * Whether the Fool's Miracle and Resurrection may turn this death away: never against the mask's own price (losing
 * control at the end of the Bizarreness countdown kills you outright with the mask's damage), /kill, a blow that strikes
 * through every protection (Spells.isPiercing), or damage that ignores every protection, except the void (they come
 * back somewhere safe instead). Part 5's DeathSaves.allowed holds the shared rules for every save; this asks it as soon
 * as it is on main, and adds the mask's own price.
 */
final class FoolDeaths {
    private FoolDeaths() {}

    static boolean allowed(Wielder w, DamageSource source) {
        if (source.is(w.uniqueness().damageType())) return false;          // the mask's own price is never cheated
        if (source.is(DamageTypes.GENERIC_KILL)) return false;              // /kill
        if (Spells.isPiercing(w.player())) return false;                    // struck through every protection
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.FELL_OUT_OF_WORLD);
    }
}
