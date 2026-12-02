package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A guard that catches the next blow: while it is up, the next melee hit or projectile is cancelled, the guard is
 * spent, and your answer runs (a counter, a burst, a sound). Falls, fire and other hits with nobody behind them pass
 * through. Flame Parry is built on it.
 *
 *   Parry.arm(player, "my_parry", 30, (defender, source, sl) -> {     // up for 30 ticks
 *       if (source.getEntity() instanceof LivingEntity foe) Spells.strike(defender, foe, 20f);
 *   });
 *   if (Parry.armed(player, "my_parry")) ...                          // while it is up (to draw a guard, say)
 *   Parry.disarm(player, "my_parry");
 *
 * The name is saved on the entity (its time runs in game time, so it survives a relog); give each ability its own.
 * The answer belongs to the name: arm every guard of one name with the same answer. A projectile that is parried is
 * removed before the answer runs.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Parry {

    @FunctionalInterface
    public interface Answer {
        void answer(LivingEntity defender, DamageSource source, ServerLevel sl);
    }

    private static final Map<String, Answer> ANSWERS = new ConcurrentHashMap<>();

    private Parry() {}

    /** Raises the guard 'name' on 'who' for 'ticks'. */
    public static void arm(LivingEntity who, String name, int ticks, Answer answer) {
        ANSWERS.put(name, answer == null ? (d, s, l) -> {} : answer);
        who.getPersistentData().putLong(name, who.level().getGameTime() + Math.max(1, ticks));
    }

    /** True while the guard 'name' is up on 'who'. */
    public static boolean armed(LivingEntity who, String name) {
        return who.getPersistentData().getLongOr(name, 0L) > who.level().getGameTime();
    }

    public static void disarm(LivingEntity who, String name) {
        who.getPersistentData().remove(name);
    }

    /** True when 'source' is something a guard can catch: a blow or a shot with someone behind it. */
    public static boolean catchable(DamageSource source) {
        return source.getEntity() != null || source.getDirectEntity() instanceof Projectile;
    }

    @SubscribeEvent
    public static boolean onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !catchable(event.getSource())) return false;
        for (Map.Entry<String, Answer> guard : ANSWERS.entrySet()) {
            if (!armed(victim, guard.getKey())) continue;
            disarm(victim, guard.getKey());
            Entity direct = event.getSource().getDirectEntity();
            if (direct instanceof Projectile shot) shot.discard();
            guard.getValue().answer(victim, event.getSource(), sl);
            return true;
        }
        return false;
    }
}
