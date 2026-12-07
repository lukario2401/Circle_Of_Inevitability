package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.prince_of_abolition.PrinceOfAbolitionFallen;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.raid.Raider;

import java.util.function.Predicate;

/**
 * Kneel: the wielder's subjects (by default villagers and the illagers' raiders) kneel when they first come within
 * 'radius', for kneelTicks, and not again for againTicks. A raider will not target the wielder unless the wielder
 * struck it in the last provokedTicks (HierarchyBoon's mark). It stops at 'untilLevel' (the subjects revolt).
 * Reusable: 'subjects' decides who kneels.
 */
public final class KneelBoon implements UniquenessBoon {
    public static final String KNELT = "circle_of_inevitability_knelt";
    public static final Predicate<LivingEntity> VILLAGERS_AND_RAIDERS = e -> e instanceof AbstractVillager || e instanceof Raider;

    private final double radius;
    private final int kneelTicks, againTicks, provokedTicks, untilLevel;
    private final Predicate<LivingEntity> subjects;
    private final String untilName;

    public KneelBoon(double radius, int kneelTicks, int againTicks, int provokedTicks, int untilLevel, String untilName,
                     Predicate<LivingEntity> subjects) {
        this.radius = radius;
        this.kneelTicks = kneelTicks;
        this.againTicks = againTicks;
        this.provokedTicks = provokedTicks;
        this.untilLevel = untilLevel;
        this.untilName = untilName;
        this.subjects = subjects;
    }

    @Override
    public Component describe() {
        return Component.literal("Kneel: villagers and illagers within " + (int) radius + " blocks kneel before you, and illagers "
                + "will not attack you unless you strike first. Not at " + untilName + ".");
    }

    @Override
    public boolean worksFor(Wielder w) {
        return UniquenessBoon.super.worksFor(w) && w.corruptionLevel() < untilLevel;
    }

    @Override
    public void second(Wielder w) {
        long now = w.level().getGameTime();
        for (LivingEntity subject : w.level().getEntitiesOfClass(LivingEntity.class, w.player().getBoundingBox().inflate(radius),
                e -> e.isAlive() && subjects.test(e))) {
            if (now < subject.getPersistentData().getLongOr(KNELT, 0L)) continue;
            subject.getPersistentData().putLong(KNELT, now + againTicks);
            PrinceOfAbolitionFallen.kneel(w.player(), w.level(), subject, kneelTicks);
        }
    }

    @Override
    public boolean refusesTarget(Wielder w, Mob mob) {
        if (!(mob instanceof Raider) || !subjects.test(mob)) return false;
        long struck = mob.getPersistentData().getLongOr(HierarchyBoon.STRUCK, Long.MIN_VALUE / 2);
        return w.level().getGameTime() - struck > provokedTicks;
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        victim.getPersistentData().putLong(HierarchyBoon.STRUCK, w.level().getGameTime());
    }
}
