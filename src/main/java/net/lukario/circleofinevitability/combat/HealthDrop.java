package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * "When a hit takes someone below a share of their health": the moment a blow carries a living thing from at or above
 * 'share' of its max health to below it, without killing it. A favour called in below 40%, a mist form below 30%, a
 * last stand below 20%: each is one line, and the crossing is worked out in one place.
 *
 *   HealthDrop.below(.4, (victim, source, attacker) -> { if (victim instanceof ServerPlayer p) ... });
 *   HealthDrop.crosses(victim, .4, 12f)        // would 12 damage carry it below 40% now (and leave it alive)?
 *
 * Heard at LivingDamageEvent LOWEST, after every armour, ward and boon has changed the amount (the same moment
 * DeathSaves notes a blow), and called one tick later, once the damage is in, and only if the victim still lives and
 * is still below the share then (a heal or a save in between calls nothing). The attacker is the source's entity
 * (the shooter for an arrow), or null. A blow that already finds it below the share calls nothing: only the crossing.
 *
 * Listeners run on the server thread. Added once (a static block, or a part's wiring); they are never removed.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class HealthDrop {

    private HealthDrop() {}

    /** Told that a blow took 'victim' below its share. 'attacker' may be null (fall, fire, magic with no owner). */
    @FunctionalInterface
    public interface Listener {
        void dropped(LivingEntity victim, DamageSource source, @Nullable LivingEntity attacker);
    }

    private record Watch(double share, Listener listener) {}

    private static final List<Watch> WATCHES = new CopyOnWriteArrayList<>();

    /** Calls 'listener' each time a blow carries something from at or above 'share' (0..1) of its max health to below it. */
    public static void below(double share, Listener listener) {
        if (listener == null || !(share > 0 && share < 1)) return;
        WATCHES.add(new Watch(share, listener));
    }

    /** True if 'amount' damage now would carry 'victim' from at or above 'share' of its max health to below it, alive. */
    public static boolean crosses(LivingEntity victim, double share, float amount) {
        float max = victim.getMaxHealth(), before = victim.getHealth(), after = before - Math.max(0f, amount);
        if (max <= 0 || !(amount > 0)) return false;
        double line = max * share;
        return before >= line && after < line && after > 0;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHealthDropDamage(LivingDamageEvent event) {
        if (WATCHES.isEmpty()) return;
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || !victim.isAlive()) return;
        float amount = event.getAmount();
        DamageSource source = event.getSource();
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living && living != victim ? living : null;
        for (Watch watch : WATCHES) {
            if (!crosses(victim, watch.share(), amount)) continue;
            Later.run(sl, 1, () -> {
                if (!victim.isAlive() || victim.isRemoved()) return;
                if (victim.getHealth() >= victim.getMaxHealth() * watch.share()) return;   // healed or saved meanwhile
                watch.listener().dropped(victim, source, attacker);
            });
        }
    }
}
