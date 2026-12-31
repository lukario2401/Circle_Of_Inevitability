package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Intentions;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The Look: you look somebody in the eyes. Whatever they are doing breaks off, they are in Horror, and the water rises. */
final class TheLook {

    static final double REACH = 24, WIDE = 55;
    static final int HORROR = 120, HUSH = 10, TIDE = 3;

    private TheLook() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        double reach = DarknessPathway.grownReach(player, 3, REACH);
        Set<LivingEntity> targets = new LinkedHashSet<>();
        if (sequence <= 1) targets.addAll(Spells.enemiesInSight(player, sl, reach, WIDE));
        if (sequence == 0) for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), reach)) if (HorrorAura.looksAt(one, player, reach)) targets.add(one);
        LivingEntity aimed = Spells.aimEnemy(player, sl, reach);
        if (aimed == null && sequence <= 2) aimed = Spells.aimLiving(player, sl, reach, true, one -> Spells.isEnemy(player, one) && Spells.canBeChosen(player, one));
        if (aimed != null) targets.add(aimed);
        if (sequence <= 1) targets.removeIf(one -> one != player.getLastHurtMob() && DarknessPathway.onlyLivesHere(player, one) && targets.size() > 1);
        if (targets.isEmpty()) return DarknessPathway.refuse(player, sequence <= 1 ? "Nobody is there to meet your eyes." : "Look at an enemy within " + (int) reach + " blocks.");
        looks(player, sl, targets);
        return AbilityWheel.Result.DONE;
    }

    static void looks(LivingEntity you, ServerLevel sl, Collection<LivingEntity> targets) {
        int sequence = DarknessPathway.sequenceOf(you), ticks = DarknessPathway.grownTime(you, 3, sequence <= 1 ? HORROR / 2 : HORROR);
        HorrorFx.lookOpens(Eyes.all(sl), you);
        for (LivingEntity one : List.copyOf(targets)) {
            HorrorFx.lookAt(Eyes.all(sl), you, one);
            Later.run(sl, HorrorFx.LOOKS, () -> {
                if (!you.isAlive() || !one.isAlive() || one.level() != sl) return;
                Intentions.breakOff(one, sl, HUSH);
                if (sequence <= 2) Moods.both(you, one, ticks);
                else Moods.horror(you, one, ticks);
                Tide.raise(you, one, TIDE);
            });
        }
    }
}
