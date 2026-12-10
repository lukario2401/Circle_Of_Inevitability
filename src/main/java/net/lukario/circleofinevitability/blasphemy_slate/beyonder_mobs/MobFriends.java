package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A mob that added a player as its friend (docs/BEYONDER_MOBS.md, "Friends and the command menu"). For good: it
 * stays until it dies or is sent away, and is saved with the mob. It is made one by command only:
 *
 *   /beyondermob friend <mobs> [player]       /beyondermob unfriend <mobs>
 *   /beyondermob summon zombie "Hand Of Order" 7 ~ ~ ~ 1 friend
 *
 * From code:
 *   MobFriends.befriend(mob, player)     // false if it is another player's friend, or the player has MAX_FRIENDS around
 *   MobFriends.unfriend(mob)
 *   MobFriends.isFriendMob(mob) / ownerId(mob) / isFriendOf(mob, player) / of(player)
 *   MobFriends.order(mob) / setOrder(mob, Order.STAY)
 *
 * What a friend does:
 *   - it never targets or hurts its friend, nor anyone on its friend's side (Spells.isFriend of the player);
 *   - it fights what its friend hits, what hits its friend, what hits it, else the nearest monster; it never picks
 *     a fight of its own (other players are left alone unless they are one of those);
 *   - with nothing to fight it follows its friend (Order.FOLLOW; teleports to them past TELEPORT_DISTANCE) or holds
 *     the spot it was told to stay at (Order.STAY);
 *   - it is on its friend's Friends list (combat/Friends), so the player's own spells leave it alone;
 *   - it never despawns.
 * Sneak + right-click it with an empty hand to open its command menu (MobCommand). Locks (MobCommand) still apply:
 * a friend with its attacks locked fights nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class MobFriends {

    /** The most friends one player can have around (loaded) at once. */
    public static int MAX_FRIENDS = 5;
    /** Idle and further than this from its friend: it walks back. */
    public static double FOLLOW_DISTANCE = 6.0;
    /** Further than this from its friend (same dimension): it appears next to them. */
    public static double TELEPORT_DISTANCE = 32.0;
    /** How far from itself (or from its staying spot) it looks for something to fight. */
    public static double SEEK_RANGE = 16.0;

    public enum Order {
        FOLLOW("Follow", "Walks after you and fights what you fight."),
        GUARD("Guard", "Walks after you, but fights only what attacks you or it (and what you tell it to attack)."),
        STAY("Stay", "Holds this spot and only fights what comes near it.");

        public final String label, description;

        Order(String label, String description) {
            this.label = label;
            this.description = description;
        }
    }

    private static final String TAG = "circle_of_inevitability_mob_friend";
    private static final String OWNER = "Owner";
    private static final String ORDER = "Order";
    private static final String FOCUS = "Focus";
    /** How far a friend chases what it was told to attack. */
    public static double FOCUS_RANGE = 64.0;
    private static final String STAY_X = "StayX", STAY_Y = "StayY", STAY_Z = "StayZ";
    private static final int THINK = 10;

    private static final Map<UUID, Set<UUID>> OWNED = new HashMap<>();     // player -> their friends
    private static boolean aiming;                                          // true while WE set its target

    private MobFriends() {}

    // =========================
    // API
    // =========================

    /** It adds the player as its friend. False if it is someone else's, or the player already has MAX_FRIENDS around. */
    public static boolean befriend(Mob mob, Player owner) {
        if (mob == null || owner == null || !mob.isAlive() || !(mob.level() instanceof ServerLevel sl)) return false;
        UUID holder = ownerId(mob);
        if (holder != null) return holder.equals(owner.getUUID());
        if (of(owner).size() >= MAX_FRIENDS) return false;
        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, owner.getUUID());
        tag.putString(ORDER, Order.FOLLOW.name());
        mob.getPersistentData().put(TAG, tag);
        OWNED.computeIfAbsent(owner.getUUID(), id -> new LinkedHashSet<>()).add(mob.getUUID());
        Friends.add(owner, mob.getUUID(), mob.getDisplayName().getString(), false);
        mob.setPersistenceRequired();
        aim(mob, null);                                     // it forgets whoever it was hunting (often its new friend)
        sl.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 6, 0.4, 0.2, 0.4, 0.0);
        sl.playSound(null, mob.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1f, 1.2f);
        return true;
    }

    /** It is no one's friend any more (it is let go where it stands; a hostile mob is hostile again). */
    public static void unfriend(Mob mob) {
        UUID holder = ownerId(mob);
        if (holder == null) return;
        mob.getPersistentData().remove(TAG);
        Set<UUID> ids = OWNED.get(holder);
        if (ids != null) {
            ids.remove(mob.getUUID());
            if (ids.isEmpty()) OWNED.remove(holder);
        }
        if (mob.level() instanceof ServerLevel sl) {
            ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(holder);
            if (owner != null) Friends.remove(owner, mob.getUUID());
            if (mob.isAlive()) sl.sendParticles(ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 8, 0.3, 0.2, 0.3, 0.01);
        }
        aim(mob, null);
    }

    public static boolean isFriendMob(Entity entity) {
        return entity instanceof Mob && entity.getPersistentData().contains(TAG);
    }

    /** The player it befriended, or null. */
    public static UUID ownerId(Entity entity) {
        CompoundTag tag = tag(entity);
        return tag == null ? null : tag.read(OWNER, UUIDUtil.CODEC).orElse(null);
    }

    public static boolean isFriendOf(Entity entity, Entity player) {
        UUID holder = ownerId(entity);
        return holder != null && player != null && holder.equals(player.getUUID());
    }

    /** Its friend, if they are online and in its dimension; else null. */
    public static Player owner(Mob mob) {
        UUID holder = ownerId(mob);
        if (holder == null || !(mob.level() instanceof ServerLevel sl)) return null;
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(holder);
        return player != null && player.level() == sl ? player : null;
    }

    /** The friends of this player that are alive and loaded in any dimension. */
    public static List<Mob> of(Player owner) {
        List<Mob> result = new ArrayList<>();
        Set<UUID> ids = OWNED.get(owner.getUUID());
        if (ids == null || !(owner.level() instanceof ServerLevel here)) return result;
        for (UUID id : ids) {
            for (ServerLevel sl : here.getServer().getAllLevels()) {
                if (sl.getEntity(id) instanceof Mob mob && mob.isAlive() && isFriendOf(mob, owner)) {
                    result.add(mob);
                    break;
                }
            }
        }
        return result;
    }

    public static Order order(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null) return Order.FOLLOW;
        try {
            return Order.valueOf(tag.getStringOr(ORDER, Order.FOLLOW.name()));
        } catch (IllegalArgumentException e) {
            return Order.FOLLOW;
        }
    }

    /** STAY holds the spot it is standing on now. */
    public static void setOrder(Mob mob, Order order) {
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        tag.putString(ORDER, order.name());
        tag.putDouble(STAY_X, mob.getX());
        tag.putDouble(STAY_Y, mob.getY());
        tag.putDouble(STAY_Z, mob.getZ());
        if (order == Order.STAY) mob.getNavigation().stop();
    }

    /** It goes after this one (Attack in the friends list) until it dies, leaves or is out of FOCUS_RANGE. */
    public static boolean attack(Mob mob, LivingEntity target) {
        CompoundTag tag = tag(mob);
        if (tag != null && target == null) {                                 // let go
            tag.remove(FOCUS);
            return true;
        }
        if (tag == null || target == null || target == mob || onSideOf(mob, target) || MobCommand.attacksLocked(mob)) return false;
        tag.store(FOCUS, UUIDUtil.CODEC, target.getUUID());
        aim(mob, target);
        return true;
    }

    /** What it was told to attack, while that is still there; else null. */
    public static LivingEntity focus(Mob mob) {
        CompoundTag tag = tag(mob);
        if (tag == null || !(mob.level() instanceof ServerLevel sl)) return null;
        UUID id = tag.read(FOCUS, UUIDUtil.CODEC).orElse(null);
        if (id == null) return null;
        if (sl.getEntity(id) instanceof LivingEntity living && living.isAlive() && !onSideOf(mob, living)
                && living.distanceToSqr(mob) <= FOCUS_RANGE * FOCUS_RANGE) return living;
        tag.remove(FOCUS);
        return null;
    }

    /** It appears next to its friend (same dimension only). True if it moved. */
    public static boolean callTo(Mob mob, Player owner) {
        if (mob.level() != owner.level() || !(mob.level() instanceof ServerLevel sl)) return false;
        mob.getNavigation().stop();
        Vec3 behind = owner.position().add(owner.getLookAngle().multiply(-1.5, 0, -1.5));
        mob.teleportTo(behind.x, owner.getY(), behind.z);
        if (order(mob) == Order.STAY) setOrder(mob, Order.STAY);           // it stays here now
        sl.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), 20, 0.3, 0.5, 0.3, 0.2);
        return true;
    }

    /**
     * On its friend's side, so it must leave them alone and its helping abilities may reach them: its friend, the
     * friend's other friends and marionettes, and whatever Spells.isFriend says is on the friend's side.
     */
    public static boolean onSideOf(Mob friend, LivingEntity other) {
        if (other == null) return false;
        UUID holder = ownerId(friend);
        if (holder == null) return false;
        if (other.getUUID().equals(holder) || holder.equals(ownerId(other))) return true;
        Player owner = owner(friend);
        return owner != null && Spells.isFriend(owner, other);
    }

    /** For a friend casting (MobSpells.isEnemy): what it is fighting, what fights it or its friend, and monsters. */
    static boolean isEnemyOfFriend(Mob friend, LivingEntity other) {
        if (other == friend || onSideOf(friend, other)) return false;
        if (other == friend.getTarget() || other == friend.getLastHurtByMob()) return true;
        if (MobCommand.attacksLocked(other)) return false;                  // its spells spare training dummies
        if (other instanceof Mob hunter && (hunter.getTarget() == friend || onSideOf(friend, hunter.getTarget()))) return true;
        Player owner = owner(friend);
        if (owner != null && (other == owner.getLastHurtMob() || other == owner.getLastHurtByMob())) return true;
        return other instanceof Enemy && !(other instanceof Player);
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag tag(Entity entity) {
        if (entity == null) return null;
        CompoundTag data = entity.getPersistentData();
        return data.contains(TAG) ? data.getCompoundOrEmpty(TAG) : null;
    }

    /** Points it at a target (or at nothing), brains too. MobCommand uses it for ordered casts. */
    static void aim(Mob mob, LivingEntity target) {
        if (mob.getTarget() != target) {
            aiming = true;
            try {
                mob.setTarget(target);
            } finally {
                aiming = false;
            }
        }
        if (target != null) mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        else if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    static boolean isAiming() {
        return aiming;
    }

    private static boolean canFight(Mob mob, LivingEntity target, Vec3 around) {
        if (target == null || target == mob || !target.isAlive() || target.isSpectator() || target.level() != mob.level()) return false;
        if (onSideOf(mob, target) || Concealment.isHidden(target)) return false;
        if (MobCommand.attacksLocked(target)) return false;                  // a training dummy is no threat (Attack still sends it)
        if (target instanceof Player player && player.getAbilities().invulnerable) return false;
        double reach = SEEK_RANGE * 1.5;
        return target.position().distanceToSqr(around) <= reach * reach;
    }

    private static LivingEntity pickTarget(Mob mob, Player owner, ServerLevel sl, Vec3 around) {
        LivingEntity focus = focus(mob);
        if (focus != null) return focus;                                                              // what it was told to attack
        if (order(mob) == Order.GUARD) {
            if (owner != null && canFight(mob, owner.getLastHurtByMob(), around)) return owner.getLastHurtByMob();
            if (canFight(mob, mob.getLastHurtByMob(), around)) return mob.getLastHurtByMob();
            if (canFight(mob, mob.getTarget(), around) && mob.getTarget() instanceof Mob hunter
                    && (hunter.getTarget() == mob || hunter.getTarget() == owner)) return mob.getTarget();
            return null;
        }
        if (owner != null) {
            if (canFight(mob, owner.getLastHurtMob(), around)) return owner.getLastHurtMob();          // what its friend hit
            if (canFight(mob, owner.getLastHurtByMob(), around)) return owner.getLastHurtByMob();      // what hit its friend
        }
        if (canFight(mob, mob.getTarget(), around)) return mob.getTarget();                           // the fight it is in
        if (canFight(mob, mob.getLastHurtByMob(), around)) return mob.getLastHurtByMob();             // what hit it
        LivingEntity nearest = null;
        double best = SEEK_RANGE * SEEK_RANGE;
        for (LivingEntity other : sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(SEEK_RANGE),
                candidate -> candidate instanceof Enemy && !(candidate instanceof Player))) {
            double distance = other.position().distanceToSqr(around);
            if (distance <= best && canFight(mob, other, around)) {
                best = distance;
                nearest = other;
            }
        }
        return nearest;
    }

    private static void think(Mob mob, ServerLevel sl, CompoundTag tag) {
        Player owner = owner(mob);
        boolean staying = order(mob) == Order.STAY;
        Vec3 spot = new Vec3(tag.getDoubleOr(STAY_X, mob.getX()), tag.getDoubleOr(STAY_Y, mob.getY()), tag.getDoubleOr(STAY_Z, mob.getZ()));
        Vec3 around = staying ? spot : mob.position();

        LivingEntity target = MobCommand.attacksLocked(mob) ? null : pickTarget(mob, owner, sl, around);
        aim(mob, target);
        if (target != null || MobCommand.movementLocked(mob)) return;

        if (staying) {
            if (mob.position().distanceToSqr(spot) > 2.0 * 2.0) mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1);
            return;
        }
        if (owner == null) return;
        double distance = mob.distanceTo(owner);
        if (distance > TELEPORT_DISTANCE) {
            mob.getNavigation().stop();
            mob.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        } else if (distance > FOLLOW_DISTANCE) {
            mob.getNavigation().moveTo(owner, 1.2);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onMobFriendTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        CompoundTag tag = tag(mob);
        if (tag == null) return;
        UUID holder = ownerId(mob);
        if (holder == null) {
            mob.getPersistentData().remove(TAG);
            return;
        }
        OWNED.computeIfAbsent(holder, id -> new LinkedHashSet<>()).add(mob.getUUID());   // (again after a reload)
        if ((mob.tickCount + mob.getId()) % THINK == 0) think(mob, sl, tag);
    }

    // A friend does not choose who it fights: only the targets we hand it (aim) go through.
    @SubscribeEvent
    public static boolean onMobFriendTarget(LivingChangeTargetEvent event) {
        if (aiming || event.getNewTarget() == null) return false;
        return isFriendMob(event.getEntity());
    }

    // ...and never hurts its friend's side by accident (a stray arrow, a blast).
    @SubscribeEvent
    public static boolean onMobFriendHurtsFriend(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        return event.getSource().getEntity() instanceof Mob attacker && isFriendMob(attacker) && onSideOf(attacker, victim);
    }

    @SubscribeEvent
    public static void onMobFriendDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob mob && !mob.level().isClientSide() && isFriendMob(mob)) unfriend(mob);
    }
}
