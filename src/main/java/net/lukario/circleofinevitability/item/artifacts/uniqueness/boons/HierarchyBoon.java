package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Hierarchy: a mob with less maximum health than the wielder cannot pick them as its target, unless the wielder struck
 * it within the last provokedTicks (then it may answer).
 */
public final class HierarchyBoon implements UniquenessBoon {
    public static final String STRUCK = "circle_of_inevitability_hierarchy_struck";
    private static final String SHOWN = "circle_of_inevitability_hierarchy_shown";

    private final int provokedTicks;

    public HierarchyBoon(int provokedTicks) {
        this.provokedTicks = provokedTicks;
    }

    @Override
    public Component describe() {
        return Component.literal("Hierarchy: mobs weaker than you (less maximum health) cannot target you unless you strike them first.");
    }

    @Override
    public void struck(Wielder w, LivingEntity victim) {
        victim.getPersistentData().putLong(STRUCK, w.level().getGameTime());
    }

    @Override
    public boolean refusesTarget(Wielder w, Mob mob) {
        if (mob.getMaxHealth() >= w.player().getMaxHealth()) return false;
        long struck = mob.getPersistentData().getLongOr(STRUCK, Long.MIN_VALUE / 2);
        if (w.level().getGameTime() - struck <= provokedTicks) return false;
        long shown = mob.getPersistentData().getLongOr(SHOWN, 0L);
        if (w.level().getGameTime() - shown >= 20) {
            mob.getPersistentData().putLong(SHOWN, w.level().getGameTime());
            w.uniqueness().effects().refusedTarget(w.level(), w.player(), mob);
        }
        return true;
    }
}
