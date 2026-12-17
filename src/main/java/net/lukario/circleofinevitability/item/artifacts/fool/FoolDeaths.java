package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Whether the Fool's Miracle and Resurrection may turn this death away. It asks the shared rules in
 * {@link DeathSaves}: never against the mask's own price (losing control at the end of the Bizarreness countdown
 * kills you outright with the mask's damage), /kill, a blow that strikes through every protection
 * (Spells.isPiercing), damage that ignores every protection except the void (they come back somewhere safe instead),
 * or where a Decree forbids resurrection.
 */
final class FoolDeaths {
    private FoolDeaths() {}

    static boolean allowed(Wielder w, DamageSource source) {
        return DeathSaves.check(w.player(), source)
                .price(w.uniqueness())
                .voidToo()
                .rules(Decree.Rule.RESURRECTION)
                .ok();
    }
}
