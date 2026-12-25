package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Unsealed price 3, It spares nobody: every SPARES_NOBODY_SECONDS one animal or villager within SPARES_NOBODY_RANGE (half
 * that dormant) catches the disease. Never a friend, a pet, a named or leashed one, a boss or a player
 * (HourglassPrices.mayCatchIt). Their sickness is worth nothing to the holder: HourglassPrices.isBystander.
 */
public final class SparesNobodyPrice implements UniquenessDrawback {
    private static final String CLOCK = "last_hourglass/spares_nobody";

    @Override public int minLevel() { return LastHourglass.UNSEALED; }

    @Override
    public Component describe() {
        return Component.literal("It spares nobody: animals and villagers within " + Math.round(HourglassTuning.SPARES_NOBODY_RANGE)
                + " blocks of you catch the disease too, but not your friends, or animals that are tamed, named or on a lead.");
    }

    @Override
    public void second(Wielder w) {
        if (!UniquenessItem.active(this, w) || !w.every(CLOCK, HourglassTuning.SPARES_NOBODY_SECONDS)) return;
        List<LivingEntity> near = near(w);
        if (near.isEmpty()) return;
        LivingEntity one = near.get(w.player().getRandom().nextInt(near.size()));
        if (HourglassPrices.infectBystander(w.player(), one)) w.reveal(this);
    }

    /** Whoever could catch it now. */
    static List<LivingEntity> near(Wielder w) {
        double reach = HourglassTuning.SPARES_NOBODY_RANGE * w.strength();
        return w.level().getEntitiesOfClass(LivingEntity.class, new AABB(w.player().position(), w.player().position()).inflate(reach),
                e -> e.distanceToSqr(w.player()) <= reach * reach && HourglassPrices.mayCatchIt(w.player(), e));
    }
}
