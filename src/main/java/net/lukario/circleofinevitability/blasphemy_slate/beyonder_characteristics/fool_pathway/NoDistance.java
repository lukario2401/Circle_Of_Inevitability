package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** No Distance: you strike into the empty air, and the blow has already arrived. */
final class NoDistance {

    static final double REACH = 64;

    private NoDistance() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, REACH, true, one -> Spells.isEnemy(player, one));
        if (target == null) return FoolPathway.refuse(player, "There is nobody there");
        strikes(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    static void strikes(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = FoolPathway.sequenceOf(you);
        float damage = FoolGrowth.NO_DISTANCE.floatAt(sequence) + (float) (you.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? you.getAttributeValue(Attributes.ATTACK_DAMAGE) : 0);
        for (int n = 0; n < (sequence == 0 ? 3 : 1); n++) {                                               // at Sequence 0 a second later for half, and then for a quarter
            int number = n;
            Later.run(sl, 1 + 20 * n, () -> {
                if (!you.isAlive() || !target.isAlive() || target.level() != sl) return;
                GraftFx.noDistance(Eyes.all(sl), you, target, number);
                Later.run(sl, GraftFx.NO_DISTANCE, () -> {
                    if (!target.isAlive()) return;
                    target.invulnerableTime = 0;
                    FoolPathway.strike(you, target, damage / (1 << number), FoolPathway.How.TRUE);
                });
            });
        }
    }
}
