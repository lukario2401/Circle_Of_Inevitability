package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The hollowed: members of an organisation who look the same as before and are not. A hollow one never harms whoever
 * hollowed it, counts as their staff (SecondLawOffice) and rots, 1 every 2 seconds while they are near. Only the one it
 * serves sees which they are.
 *
 *   Hollow.make(caster, victim)          // false: a player, one of the caster's own side, or already theirs
 *   Hollow.isHollow(entity)   Hollow.isHollowOf(entity, caster)
 *   Hollow.near(caster, 48)              // theirs that are loaded and this near, the nearest first
 *   Hollow.replace(caster, victim)       // a Parasitic Counterpart: hollow, and it hollows the others
 *
 * Saved with the creature. A creature serves one at a time: whoever hollows it last.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Hollow {

    /** Rot it gains every ROT_EVERY seconds while whoever hollowed it is within ROT_REACH. */
    static final float ROT = 1f;
    static final int ROT_EVERY = 2;
    static final double ROT_REACH = 64;
    /** A Counterpart hollows another member within SPREAD_REACH every SPREAD_EVERY seconds. */
    static final int SPREAD_EVERY = 8;
    static final double SPREAD_REACH = 16;

    private static final String TAG = "coi_second_law_hollow", BY = "by", COUNTERPART = "counterpart", SINCE = "since";

    /** The loaded ones, by whom they serve. */
    private static final Map<UUID, Map<UUID, LivingEntity>> LOADED = new HashMap<>();
    private static int seconds;

    private Hollow() {}

    // =========================
    // Asking
    // =========================

    private static CompoundTag tag(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(TAG);
    }

    static boolean isHollow(@Nullable Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    /** Whom it serves, or null: it is not hollow. */
    static @Nullable UUID servedBy(@Nullable Entity entity) {
        return isHollow(entity) ? tag(entity).read(BY, UUIDUtil.CODEC).orElse(null) : null;
    }

    static boolean isHollowOf(@Nullable Entity entity, @Nullable Entity caster) {
        return caster != null && caster.getUUID().equals(servedBy(entity));
    }

    static boolean isCounterpart(@Nullable Entity entity) {
        return isHollow(entity) && tag(entity).getBooleanOr(COUNTERPART, false);
    }

    /** Every one of theirs that is loaded, in any world. */
    static List<LivingEntity> all(LivingEntity caster) {
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity one : LOADED.getOrDefault(caster.getUUID(), Map.of()).values()) {
            if (one.isAlive() && !one.isRemoved() && isHollowOf(one, caster)) found.add(one);
        }
        return found;
    }

    static List<LivingEntity> near(LivingEntity caster, double radius) {
        List<LivingEntity> found = all(caster);
        found.removeIf(one -> one.level() != caster.level() || one.distanceToSqr(caster) > radius * radius);
        found.sort(Comparator.comparingDouble(caster::distanceToSqr));
        return found;
    }

    // =========================
    // Hollowing
    // =========================

    /** Whether it could be made theirs: never a player, never one of their own side. */
    static boolean canBe(LivingEntity caster, LivingEntity victim) {
        return victim instanceof Mob && victim.isAlive() && !victim.level().isClientSide() && victim != caster
                && !Spells.isFriend(caster, victim) && !isHollowOf(victim, caster);
    }

    static boolean make(LivingEntity caster, LivingEntity victim) {
        if (!canBe(caster, victim) || !(victim.level() instanceof ServerLevel sl)) return false;
        CompoundTag tag = new CompoundTag();
        tag.store(BY, UUIDUtil.CODEC, caster.getUUID());
        victim.getPersistentData().put(TAG, tag);
        LOADED.computeIfAbsent(caster.getUUID(), id -> new LinkedHashMap<>()).put(victim.getUUID(), victim);
        forget((Mob) victim, caster);
        SecondLawOffice.recount(caster);
        SecondLawFx.hollowed(sl, victim);
        return true;
    }

    /** Something else wears its face from now on. Past 'most' the oldest Counterpart stays only hollow. False if it cannot be. */
    static boolean replace(LivingEntity caster, LivingEntity victim, int most) {
        if (isCounterpart(victim) && isHollowOf(victim, caster)) return false;
        if (!isHollowOf(victim, caster) && !make(caster, victim)) return false;
        List<LivingEntity> others = counterparts(caster);
        for (int i = 0; i <= others.size() - most; i++) set(others.get(i), tag -> tag.remove(COUNTERPART));
        set(victim, tag -> {
            tag.putBoolean(COUNTERPART, true);
            tag.putLong(SINCE, victim.level().getGameTime());
        });
        return true;
    }

    /** Theirs, the oldest first. */
    static List<LivingEntity> counterparts(LivingEntity caster) {
        List<LivingEntity> found = all(caster);
        found.removeIf(one -> !isCounterpart(one));
        found.sort(Comparator.comparingLong(one -> tag(one).getLongOr(SINCE, 0L)));
        return found;
    }

    private static void set(LivingEntity one, java.util.function.Consumer<CompoundTag> change) {
        CompoundTag tag = tag(one);
        change.accept(tag);
        one.getPersistentData().put(TAG, tag);
    }

    /** It is itself again (a test, a command). */
    static void release(LivingEntity one) {
        UUID by = servedBy(one);
        one.getPersistentData().remove(TAG);
        if (by != null && LOADED.containsKey(by)) LOADED.get(by).remove(one.getUUID());
    }

    /** It no longer hunts this one. */
    static void forget(Mob mob, LivingEntity whom) {
        if (mob.getTarget() == whom) mob.setTarget(null);
        if (mob.getLastHurtByMob() == whom) mob.setLastHurtByMob(null);
        var brain = mob.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == whom) {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    // =========================
    // Its life
    // =========================

    /** Once a second, for all of them. */
    static void second() {
        seconds++;
        for (var served : List.copyOf(LOADED.entrySet())) {
            served.getValue().values().removeIf(one -> one.isRemoved() || !one.isAlive() || !served.getKey().equals(servedBy(one)));
            if (served.getValue().isEmpty()) {
                LOADED.remove(served.getKey());
                continue;
            }
            for (LivingEntity one : List.copyOf(served.getValue().values())) {
                if (one.level() instanceof ServerLevel sl && sl.getEntity(served.getKey()) instanceof LivingEntity caster && caster.isAlive()) live(caster, one, sl);
            }
        }
    }

    private static void live(LivingEntity caster, LivingEntity one, ServerLevel sl) {
        if (one.distanceToSqr(caster) > ROT_REACH * ROT_REACH) return;                // far from them it rests
        boolean counterpart = isCounterpart(one);
        if (caster instanceof ServerPlayer viewer) {
            if (counterpart) SecondLawFx.counterpartMark(viewer, one);
            else SecondLawFx.hollowMark(viewer, one);
        }
        if (counterpart && (sl.getGameTime() - tag(one).getLongOr(SINCE, 0L)) / 20 % SPREAD_EVERY == SPREAD_EVERY - 1) spread(caster, one);
        if (seconds % ROT_EVERY == 0) Rot.add(one, caster, ROT);
    }

    /** A Counterpart makes the nearest honest member of its organisation hollow too. */
    static boolean spread(LivingEntity caster, LivingEntity counterpart) {
        Organisations.Organisation its = Organisations.of(counterpart);
        if (its == null) return false;
        LivingEntity next = Spells.nearest(its.members().stream()
                .filter(one -> one != counterpart && !isHollow(one) && one.distanceToSqr(counterpart) <= SPREAD_REACH * SPREAD_REACH
                        && canBe(caster, one)).toList(), counterpart);
        return next != null && make(caster, next);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onHollowJoins(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity one)) return;
        UUID by = servedBy(one);
        if (by != null) LOADED.computeIfAbsent(by, id -> new LinkedHashMap<>()).put(one.getUUID(), one);
    }

    /** It never picks whom it serves; and a pack never picks the one who speaks for it (Take Office). */
    @SubscribeEvent
    public static boolean onHollowTarget(LivingChangeTargetEvent event) {
        LivingEntity mob = event.getEntity(), target = event.getNewTarget();
        if (target == null || mob.level().isClientSide()) return false;
        return isHollowOf(mob, target) || SecondLawOffice.takesForItsOwn(mob, target);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onHollowAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker instanceof Player) return false;
        return isHollowOf(attacker, victim) || SecondLawOffice.takesForItsOwn(attacker, victim);
    }

    static void stops() {
        LOADED.clear();
    }
}
