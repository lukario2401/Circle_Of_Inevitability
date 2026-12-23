package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CDeafenedPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Deafened: deafness that works on players and mobs alike. A disease of the ears, a blast, a silence laid on one mind.
 * Works from any class/ability:
 *
 *   Deafened.apply(target, 80);            // 4 seconds
 *   Deafened.apply(target, 80, 5.0);       // ...and a mob still notices what is within 5 blocks of it
 *   Deafened.isDeaf(entity)     Deafened.ticksLeft(entity)     Deafened.remove(target)
 *   Deafened.addImmunity(entity -> ...)    // some cannot be deafened
 *
 * A player hears nothing at all: every sound is cut off, music and their own steps too, and what was playing stops.
 * A mob loses what it was hunting further away than MOB_NOTICES blocks (or the distance you give), and cannot pick a
 * target beyond it until it hears again.
 *
 * Deafening something that is deaf already only makes it last longer; the newest distance counts. To keep it up for as
 * long as something lasts, apply it once a second for a little longer than that. Saved with the entity.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Deafened {

    /** How near something must be for a deaf mob to notice it, when apply(...) is not given a distance. */
    public static double MOB_NOTICES = 8.0;

    private static final String UNTIL = "circle_of_inevitability_deaf_until";        // game time
    private static final String NOTICES = "circle_of_inevitability_deaf_notices";    // blocks

    private static final List<Predicate<LivingEntity>> IMMUNE = new ArrayList<>();

    private Deafened() {}

    // =========================
    // API
    // =========================

    public static void addImmunity(Predicate<LivingEntity> immune) {
        IMMUNE.add(immune);
    }

    public static boolean apply(LivingEntity target, int ticks) {
        return apply(target, ticks, MOB_NOTICES);
    }

    /** False (and nothing happens) when it cannot be deafened. */
    public static boolean apply(LivingEntity target, int ticks, double mobNotices) {
        if (target.level().isClientSide() || ticks <= 0 || !target.isAlive()) return false;
        for (Predicate<LivingEntity> rule : IMMUNE) if (rule.test(target)) return false;
        long until = Math.max(target.level().getGameTime() + ticks, target.getPersistentData().getLongOr(UNTIL, 0L));
        target.getPersistentData().putLong(UNTIL, until);
        target.getPersistentData().putDouble(NOTICES, mobNotices);
        if (target instanceof ServerPlayer player) tell(player, ticksLeft(player));
        if (target instanceof Mob mob) loseTheFar(mob, mobNotices);
        return true;
    }

    public static boolean isDeaf(Entity entity) {
        return ticksLeft(entity) > 0;
    }

    public static int ticksLeft(Entity entity) {
        if (entity == null) return 0;
        return (int) Math.max(0, entity.getPersistentData().getLongOr(UNTIL, 0L) - entity.level().getGameTime());
    }

    public static void remove(LivingEntity target) {
        if (!target.getPersistentData().contains(UNTIL)) return;
        target.getPersistentData().remove(UNTIL);
        target.getPersistentData().remove(NOTICES);
        if (target instanceof ServerPlayer player) tell(player, 0);
    }

    // =========================
    // Internals
    // =========================

    private static void tell(ServerPlayer player, int ticks) {
        PacketHandler.sendToPlayer(new CDeafenedPacket(ticks), player);
    }

    private static void loseTheFar(Mob mob, double notices) {
        LivingEntity hunted = mob.getTarget();
        if (hunted != null && mob.distanceToSqr(hunted) > notices * notices) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        // mobs with a brain (piglins, wardens...) remember their target there
        var brain = mob.getBrain();
        if (!brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) return;
        brain.getMemory(MemoryModuleType.ATTACK_TARGET).ifPresent(target -> {
            if (mob.distanceToSqr(target) > notices * notices) brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        });
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static boolean onDeafenedTarget(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity(), target = event.getNewTarget();
        if (target == null || mob.level().isClientSide() || !isDeaf(mob)) return false;
        double notices = mob.getPersistentData().getDoubleOr(NOTICES, MOB_NOTICES);
        return mob.distanceToSqr(target) > notices * notices;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeafenedDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) remove(event.getEntity());
    }

    /** Still deaf from the last time they were here: their game has to hear of it again. */
    @SubscribeEvent
    public static void onDeafenedLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer one && isDeaf(one)) tell(one, ticksLeft(one));
    }
}
