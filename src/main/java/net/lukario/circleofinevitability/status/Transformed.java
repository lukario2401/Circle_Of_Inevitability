package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Transformed: a creature made into another creature for a while, mute and powerless, then put back (the Eternal Aeon Pathway's
 * Animal Hide; any curse that turns someone into a pig).
 *
 *   Transformed.into(target, EntityType.PIG, 400);       // true if it took
 *   Transformed.isTransformed(entity)   Transformed.ticksLeft(entity)   Transformed.end(entity)
 *
 * A mob is hidden (invisible, no AI, untouchable) and carried along inside a real animal: hit the animal, not the mob.
 * When the animal dies, so does the mob; when the time is up the mob comes back where the animal stands.
 * A player keeps their body and their health but wears the animal: invisible, Silenced, unable to chat, with a
 * harmless animal that follows them for everyone else to see.
 * into(player, animal, ticks, false) is a disguise instead: the player keeps their abilities and voice.
 * Bosses and other transformed things refuse. Not saved: after a restart a hidden mob shows itself again and a
 * left-over animal body vanishes (both carry a tag).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Transformed {

    private static final String HIDDEN = "coi_transformed_hidden";          // on a hidden mob
    private static final String BODY = "coi_transformed_body";              // on the animal it wears

    private record State(UUID original, UUID body, ServerLevel level, long until, boolean player, boolean powerless) {}

    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final java.util.Set<UUID> PENDING = new java.util.HashSet<>();   // bodies being added right now

    private Transformed() {}

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> IMMUNE = new java.util.ArrayList<>();

    /** Once, in a static block: while it says true nobody else gives this one another shape (animal or status/Toy). A disguise of their own still works. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { IMMUNE.add(rule); }

    static boolean isImmune(LivingEntity target) {
        for (var rule : IMMUNE) if (rule.test(target)) return true;
        return false;
    }

    /** Turns 'target' into an 'animal' for 'ticks'. False if it cannot be (a boss, already transformed, no room). */
    public static boolean into(LivingEntity target, EntityType<? extends Mob> animal, int ticks) {
        return into(target, animal, ticks, true);
    }

    /**
     * powerless false (a player only): a disguise. They keep their abilities and their voice; the animal still follows
     * them and they are still invisible under it.
     */
    public static boolean into(LivingEntity target, EntityType<? extends Mob> animal, int ticks, boolean powerless) {
        if (!(target.level() instanceof ServerLevel sl) || ticks <= 0 || isTransformed(target)) return false;
        if (Spells.isBoss(target) || target.getType() == animal || powerless && isImmune(target)) return false;
        Mob body = animal.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (body == null) return false;
        body.snapTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), 0f);
        body.getPersistentData().putBoolean(BODY, true);
        body.setPersistenceRequired();
        boolean player = target instanceof Player;
        if (player) {
            body.setNoAi(true);
            body.setInvulnerable(true);
            body.setSilent(true);
            body.noPhysics = true;
        }
        // Marked before it joins the level: onTransformedJoin throws away animal bodies nobody is wearing, and a body
        // thrown away while it joins stays on everyone's screen for good (a cow that never leaves)
        PENDING.add(body.getUUID());
        boolean added;
        try {
            added = sl.addFreshEntity(body);
        } finally {
            PENDING.remove(body.getUUID());
        }
        if (!added) return false;
        if (target instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setInvisible(true);
            mob.setInvulnerable(true);
            mob.setSilent(true);
            mob.getPersistentData().putBoolean(HIDDEN, true);
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false));
            if (powerless) Silence.apply(target, ticks);
        }
        ACTIVE.put(target.getUUID(), new State(target.getUUID(), body.getUUID(), sl, sl.getGameTime() + ticks, player, powerless || !player));
        return true;
    }

    public static boolean isTransformed(Entity entity) {
        return entity != null && ACTIVE.containsKey(entity.getUUID());
    }

    /** The animal body standing in for this entity, or null. */
    public static Entity bodyOf(Entity entity) {
        State state = entity == null ? null : ACTIVE.get(entity.getUUID());
        return state == null ? null : state.level().getEntity(state.body());
    }

    public static int ticksLeft(Entity entity) {
        State state = entity == null ? null : ACTIVE.get(entity.getUUID());
        return state == null ? 0 : (int) Math.max(0, state.until() - state.level().getGameTime());
    }

    /** Puts it back now. */
    public static void end(Entity entity) {
        State state = entity == null ? null : ACTIVE.remove(entity.getUUID());
        if (state != null) restore(state, false);
    }

    private static void restore(State state, boolean bodyDied) {
        Entity original = state.level().getEntity(state.original());
        if (original == null && state.player()) original = state.level().getServer().getPlayerList().getPlayer(state.original());
        Entity body = state.level().getEntity(state.body());
        if (original instanceof Mob mob) {
            if (body != null) mob.snapTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), 0f);
            unhide(mob);
            if (bodyDied) mob.kill(state.level());
        } else if (original instanceof LivingEntity living) {
            living.removeEffect(MobEffects.INVISIBILITY);
            if (state.powerless()) Silence.lift(living);
        }
        if (body != null && body.isAlive()) body.discard();
    }

    private static void unhide(Mob mob) {
        mob.setNoAi(false);
        mob.setInvisible(false);
        mob.setInvulnerable(false);
        mob.setSilent(false);
        mob.getPersistentData().remove(HIDDEN);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onTransformedLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (ACTIVE.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (State state : new ArrayList<>(ACTIVE.values())) {
            if (state.level() != sl) continue;
            Entity original = sl.getEntity(state.original());
            Entity body = sl.getEntity(state.body());
            boolean gone = original == null || !original.isAlive();
            boolean bodyDied = body == null || !body.isAlive();
            if (gone || bodyDied || sl.getGameTime() >= state.until()) {
                ACTIVE.remove(state.original());
                restore(state, bodyDied && !state.player());
                continue;
            }
            if (state.player()) {                                   // the animal walks where the player walks
                body.snapTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), 0f);
                body.setYHeadRot(original.getYHeadRot());
            } else {                                                // the hidden mob goes where its animal goes
                original.snapTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), 0f);
                original.setDeltaMovement(0, 0, 0);
            }
        }
    }

    @SubscribeEvent
    public static void onTransformedJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide() || isTransformed(entity)) return;
        if (entity instanceof Mob mob && mob.getPersistentData().getBooleanOr(HIDDEN, false)) unhide(mob);
        if (entity.getPersistentData().getBooleanOr(BODY, false)) {
            if (PENDING.contains(entity.getUUID())) return;
            for (State state : ACTIVE.values()) if (state.body().equals(entity.getUUID())) return;
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onTransformedDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        end(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onTransformedChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        State state = player == null ? null : ACTIVE.get(player.getUUID());
        return state != null && state.powerless();                         // an animal has no words
    }

    @SubscribeEvent
    public static void onTransformedLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }
}
