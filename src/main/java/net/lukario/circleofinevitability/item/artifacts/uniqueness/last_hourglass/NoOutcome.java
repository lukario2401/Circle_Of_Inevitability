package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.UseWard;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * No Outcome (part 3): now and then an enemy's ability begins, happens, and leads to nothing for the hourglass's holder. Always
 * on, sealed too; half the chance while it sleeps in the inventory.
 *
 * An ability is whatever is no plain weapon (combat/WhatHit): the cast of a Beyonder, mob or player, and all it leaves behind,
 * a fireball, a beam, a boom, a thrown potion. Never a blow or an arrow. One roll for each cast, and what it says holds for
 * all of that cast: every shot of its volley, every second in its field. Only the holder is spared (combat/UseWard); a mob's
 * cast at them alone does not happen at all, though it is paid for. The further its caster's Sequence stands above the
 * holder's, the smaller the chance. Harm that nobody is behind and the hourglass's own prices are never rolled for.
 */
public final class NoOutcome implements UniquenessBoon, UseWard.Ward {

    @Override
    public Component describe() {
        return Component.literal("No Outcome: an enemy ability aimed at you has a " + Math.round(HourglassTuning.NO_OUTCOME_CHANCE * 100)
                + "% chance to do nothing.");
    }

    @Override
    public boolean guards(LivingEntity victim) {
        return victim instanceof ServerPlayer player && LastHourglass.power(player) > 0;
    }

    @Override
    public float through(LivingEntity victim, LivingEntity by, WhatHit.Use use) {
        if (!use.isAbility() || !(victim instanceof ServerPlayer player) || !HourglassFoes.isFoe(player, by)
                || !Leaning.comes(player.getRandom(), chance(player, by), player, by)) return 1;
        HourglassFx.noOutcome(player, by);
        return 0;
    }

    /** The chance that an ability of this one comes to nothing for them. */
    static double chance(ServerPlayer player, LivingEntity by) {
        return SequenceGap.chance(HourglassTuning.NO_OUTCOME_CHANCE * LastHourglass.power(player), Math.min(0, SequenceGap.of(player, by)));
    }
}
