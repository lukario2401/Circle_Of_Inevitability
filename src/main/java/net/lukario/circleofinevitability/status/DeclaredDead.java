package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Declared dead: for a while the world treats a living creature as a dead one. Works on mobs and players.
 *
 *   DeclaredDead.apply(caster, target, 300);      // 15 seconds. False: it is immune, or dead already
 *   DeclaredDead.apply(target, 300);              // when nobody in particular says it
 *   DeclaredDead.isDeclared(target)
 *   DeclaredDead.ticksLeft(target)
 *   DeclaredDead.end(target);                     // the world remembers that it lives
 *   DeclaredDead.addListener((target, begins) -> ...);          // once, in a static block: it began (true) or ended (false)
 *   DeclaredDead.addImmunity(entity -> isEternal(entity));      // once, in a static block
 *
 * While it lasts:
 *   - nothing heals it, not even itself (every LivingHealEvent), and no help reaches it (combat/Support)
 *   - its beneficial potion effects end at once and no new ones take
 *   - its servants stand down: tamed animals, marionettes and summons, a Legion, mob friends and helping hands stop
 *     fighting, stop following and walk off. They are still its own, and come back to it afterwards
 *   - mobs on its side that were fighting for it leave the fight to it
 *   - no wild mob sees anything in it: those that hunt it lose it. Someone else's servants still attack it
 *   - its blows are WEAKER (30%) weaker (status/Enfeebled)
 *
 * On a boss it lasts half as long. Applying it again only makes it longer. Kept in memory: logging out does not end
 * it, its real death and a restart do.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeclaredDead {

    /** How much less it deals. */
    public static final float WEAKER = 0.3f;
    /** Servants and mobs of its side this close leave it. */
    public static final double REACH = 48;
    /** They walk off until they are this far from it. */
    private static final double WALKS_OFF = 10;
    private static final int BEAT = 10;
    private static final String NAME = "declared_dead";

    /** Told when it begins (true) and when it ends (false). */
    @FunctionalInterface
    public interface Listener {
        void changed(LivingEntity target, boolean begins);
    }

    private static final Map<UUID, Long> DECLARED = new HashMap<>();
    /** Servants that stand down now: whose they are, and until when unless they are looked at again. */
    private static final Map<UUID, Idle> IDLE = new HashMap<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final List<Predicate<LivingEntity>> IMMUNE = new ArrayList<>();

    private record Idle(UUID master, long until) {}

    static {
        Support.addBlocker((provider, receiver) -> isDeclared(receiver));
    }

    private DeclaredDead() {}

    // =========================
    // API
    // =========================

    public static boolean apply(LivingEntity target, int ticks) {
        return apply(null, target, ticks);
    }

    /** 'by' is who says it: mobs that fought them for the target leave them alone. */
    public static boolean apply(@Nullable LivingEntity by, LivingEntity target, int ticks) {
        if (ticks <= 0 || !target.isAlive() || !(target.level() instanceof ServerLevel sl)) return false;
        for (Predicate<LivingEntity> immune : IMMUNE) if (immune.test(target)) return false;
        int lasts = Spells.isBoss(target) ? Math.max(1, Math.round(ticks * Spells.BOSS_HOLD)) : ticks;
        boolean begins = !isDeclared(target);
        DECLARED.merge(target.getUUID(), sl.getGameTime() + lasts, Math::max);
        Dispel.boons(target);
        Enfeebled.apply(target, NAME, WEAKER, lasts);
        for (Mob mob : LoseTrack.chasing(target, REACH)) if (!isSentAgainst(mob, target)) LoseTrack.forget(mob, target);
        alliesLeave(sl, by, target, lasts);
        standDown(sl, target);
        if (begins) tell(target, true);
        return true;
    }

    public static boolean isDeclared(@Nullable Entity entity) {
        return ticksLeft(entity) > 0;
    }

    public static int ticksLeft(@Nullable Entity entity) {
        if (entity == null || DECLARED.isEmpty()) return 0;
        Long until = DECLARED.get(entity.getUUID());
        return until == null ? 0 : (int) Math.max(0, until - entity.level().getGameTime());
    }

    public static void end(LivingEntity target) {
        if (DECLARED.remove(target.getUUID()) == null) return;
        IDLE.values().removeIf(idle -> idle.master.equals(target.getUUID()));
        Enfeebled.remove(target, NAME);
        tell(target, false);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    public static void addImmunity(Predicate<LivingEntity> immune) {
        IMMUNE.add(immune);
    }

    /** True while this servant stands down because its master is declared dead. */
    public static boolean standsDown(@Nullable Entity servant) {
        if (servant == null || IDLE.isEmpty()) return false;
        Idle idle = IDLE.get(servant.getUUID());
        return idle != null && idle.until > servant.level().getGameTime();
    }

    private static void tell(LivingEntity target, boolean begins) {
        for (Listener listener : LISTENERS) {
            try {
                listener.changed(target, begins);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A DeclaredDead listener failed", e);
            }
        }
    }

    // =========================
    // Those on its side
    // =========================

    /** Whom this mob serves in any way the mod knows, or null. */
    private static @Nullable UUID masterOf(Mob mob) {
        if (MobFriends.isFriendMob(mob)) return MobFriends.ownerId(mob);
        if (HelpingHand.isHelping(mob)) return HelpingHand.ownerOf(mob);
        LivingEntity owner = Betrayal.ownerOf(mob);
        return owner == null ? null : owner.getUUID();
    }

    /** A servant of someone else: it still sees what it was sent against. */
    private static boolean isSentAgainst(Mob mob, LivingEntity target) {
        UUID master = masterOf(mob);
        return master != null && !master.equals(target.getUUID());
    }

    /** Wild mobs that fight for it (its pack, its patrol) let go of its enemies, until those strike them. */
    private static void alliesLeave(ServerLevel sl, @Nullable LivingEntity by, LivingEntity target, int ticks) {
        if (!(target instanceof Mob one)) return;
        List<LivingEntity> foes = new ArrayList<>();
        for (LivingEntity foe : new LivingEntity[]{by, one.getTarget(), one.getLastHurtByMob()}) if (foe != null && !foes.contains(foe)) foes.add(foe);
        for (Mob ally : sl.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(REACH), m -> m != target && m.isAlive())) {
            if (ally.getTarget() == null || !foes.contains(ally.getTarget()) || !MobSpells.isFriend(one, ally)) continue;
            LivingEntity foe = ally.getTarget();
            LoseTrack.forget(ally, foe);
            LoseTrack.ignore(ally, foe, ticks, 0);
        }
    }

    /** Every servant near it lets go of its fight, and walks off. */
    private static void standDown(ServerLevel sl, LivingEntity master) {
        long until = Math.min(sl.getGameTime() + BEAT * 2, DECLARED.getOrDefault(master.getUUID(), 0L));
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(REACH), m -> m != master && m.isAlive())) {
            if (!master.getUUID().equals(masterOf(mob))) continue;
            IDLE.put(mob.getUUID(), new Idle(master.getUUID(), until));
            dropTarget(mob);
            if (mob.distanceTo(master) >= WALKS_OFF || mob.isPassenger() || mob.isVehicle()) continue;
            Vec3 away = mob.position().subtract(master.position()).multiply(1, 0, 1);
            if (away.lengthSqr() < 1.0E-4) away = new Vec3(1, 0, 0);
            Vec3 to = mob.position().add(away.normalize().scale(WALKS_OFF));
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1);
        }
    }

    private static void dropTarget(Mob mob) {
        if (mob.getTarget() != null) mob.setTarget(null);
        if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDeclaredDeadLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (DECLARED.isEmpty() || !(event.level() instanceof ServerLevel sl) || sl.getGameTime() % BEAT != 0) return;
        long now = sl.getGameTime();
        for (UUID id : List.copyOf(DECLARED.keySet())) {
            if (sl.getEntity(id) instanceof LivingEntity target) {
                if (now >= DECLARED.get(id)) end(target);
                else standDown(sl, target);
            } else if (now >= DECLARED.get(id) + 200) DECLARED.remove(id);              // gone or unloaded since
        }
        IDLE.values().removeIf(idle -> idle.until <= now);
    }

    /** LOWEST: after Marionette and the rest have told their servants what to do. The game gives the flag back by itself. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeclaredDeadServantTick(LivingEvent.LivingTickEvent event) {
        if (IDLE.isEmpty() || !(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !standsDown(mob)) return;
        mob.goalSelector.disableControlFlag(Goal.Flag.MOVE);
        dropTarget(mob);
        Entity master = sl.getEntity(IDLE.get(mob.getUUID()).master);
        BlockPos to = mob.getNavigation().getTargetPos();
        if (master != null && to != null && to.distToCenterSqr(master.position()) < mob.distanceToSqr(master)) mob.getNavigation().stop();
    }

    @SubscribeEvent
    public static boolean onDeclaredDeadTarget(LivingChangeTargetEvent event) {
        LivingEntity wanted = event.getNewTarget();
        if (wanted == null || DECLARED.isEmpty() || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return false;
        return standsDown(mob) || isDeclared(wanted) && !isSentAgainst(mob, wanted);
    }

    /** A servant that stands down strikes nobody, however it was told to. */
    @SubscribeEvent
    public static boolean onDeclaredDeadServantStrikes(LivingAttackEvent event) {
        return !event.getEntity().level().isClientSide() && standsDown(event.getSource().getEntity());
    }

    @SubscribeEvent
    public static boolean onDeclaredDeadHeal(LivingHealEvent event) {
        return !event.getEntity().level().isClientSide() && isDeclared(event.getEntity());
    }

    @SubscribeEvent
    public static void onDeclaredDeadEffect(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect().value().isBeneficial() && !event.getEntity().level().isClientSide() && isDeclared(event.getEntity()))
            event.setResult(net.minecraftforge.common.util.Result.DENY);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onDeclaredDeadDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onDeclaredDeadServerStops(ServerStoppingEvent event) {
        DECLARED.clear();
        IDLE.clear();
    }
}
