package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Own Time: some live in a time of their own. When somebody else stops time around them or draws a loop around them, it goes on for them.
 *
 *   OwnTime.add(one -> isMine(one))        // once, in a static block
 *   if (OwnTime.has(one)) continue;        // whatever stops, turns back or loops the time of others asks this about each of them
 */
public final class OwnTime {

    private static final List<Predicate<LivingEntity>> RULES = new ArrayList<>();

    private OwnTime() {}

    public static void add(Predicate<LivingEntity> rule) { RULES.add(rule); }

    public static boolean has(LivingEntity one) {
        for (Predicate<LivingEntity> rule : RULES) if (rule.test(one)) return true;
        return false;
    }
}
