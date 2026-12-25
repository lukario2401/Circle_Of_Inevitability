package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobFriends;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Organisations: who belongs together. A village, a pack, a master's court, a player's team. For powers that work on a
 * group as a whole: speak for it, share a wound among it, corrupt it, make it fall apart.
 *
 *   Organisations.Organisation its = Organisations.of(entity);     // null: it belongs to nobody
 *   its.name()   its.kind()   its.members()   its.leader()         // everyone of it that is loaded and near; the leader may be null
 *   Organisations.together(a, b)
 *   Organisations.isIn(entity, its)
 *   Organisations.masterOf(entity)                                 // whom it serves, or null
 *   Organisations.villageAt(sl, pos, null)                         // the village at a place, asked without a villager
 *   Organisations.leftBy(dead)                                     // what it belonged to a moment ago, itself still in it (for a death handler)
 *   Organisations.packLeftBy(dead)                                 // the same, but its raid or pack, whatever servants it had
 *
 * Everyone belongs to one at most, and these are asked in this order:
 *   Court     a mob and everything that serves it: marionettes, summons, constructs. A servant is always of its master's
 *             court; a mob that has servants leads its own. A player's court and team are one: the team
 *   Team      a player, their friends nearby and what serves them (pets, summons, companions, befriended Beyonder mobs)
 *   Raid      the raiders of one raid
 *   Village   villagers, iron golems and stray cats in a village
 *   Pack      three or more hostile mobs of one kind, each within PACK_RANGE of another; piglins of every sort are one kind
 *
 * One more kind, once, in a static block (asked before the built-in ones; null: not mine):
 *   Organisations.add((entity, sl) -> isCultist(entity) ? new Organisation("cult", "cult:" + id, "Cult", members, leader) : null);
 *
 * Worked out anew each time it is asked, so ask once for a cast, or once a second, and not for every entity every tick.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Organisations {

    /** How far members may be from the one that is asked about. */
    public static double RANGE = 48;
    /** Two of a pack stand this near each other, and it takes so many. */
    public static double PACK_RANGE = 24;
    public static int PACK_LEAST = 3;

    public static final String COURT = "court", TEAM = "team", RAID = "raid", VILLAGE = "village", PACK = "pack";

    /** 'id' is the same for every member, and for as long as the group exists. */
    public record Organisation(String kind, String id, String name, List<LivingEntity> members, @Nullable LivingEntity leader) {}

    @FunctionalInterface
    public interface Finder {
        @Nullable Organisation find(LivingEntity entity, ServerLevel sl);
    }

    private static final List<Finder> FINDERS = new ArrayList<>(List.of(Organisations::court, Organisations::team,
            Organisations::raid, Organisations::village, Organisations::pack));

    private Organisations() {}

    public static void add(Finder finder) {
        FINDERS.addFirst(finder);
    }

    public static @Nullable Organisation of(@Nullable LivingEntity entity) {
        if (entity == null || !(entity.level() instanceof ServerLevel sl)) return null;
        for (Finder finder : FINDERS) {
            Organisation found = finder.find(entity, sl);
            if (found != null) return found;
        }
        return null;
    }

    /** The one that is counted although it is dead (leftBy). Server thread only. */
    private static @Nullable LivingEntity fallen;

    /**
     * What this dead one belonged to, with itself still in it and still its leader if it was: for whoever kills a leader.
     * Ask while its death is being handled (LivingDeathEvent, UniquenessBoon.killed), before the body is gone.
     */
    public static @Nullable Organisation leftBy(LivingEntity dead) {
        LivingEntity before = fallen;
        fallen = dead;
        try {
            return of(dead);
        } finally {
            fallen = before;
        }
    }

    /** As leftBy, but the raid or pack it was in even if it had a court of its own (a leader with a summon beside it). */
    public static @Nullable Organisation packLeftBy(LivingEntity dead) {
        if (!(dead.level() instanceof ServerLevel sl)) return null;
        LivingEntity before = fallen;
        fallen = dead;
        try {
            Organisation its = raid(dead, sl);
            return its != null ? its : pack(dead, sl);
        } finally {
            fallen = before;
        }
    }

    public static boolean together(LivingEntity one, LivingEntity other) {
        Organisation its = of(one);
        return its != null && isIn(other, its);
    }

    public static boolean isIn(LivingEntity entity, Organisation organisation) {
        if (organisation.members.contains(entity)) return true;
        Organisation its = of(entity);
        return its != null && its.id.equals(organisation.id);
    }

    /** Whom it serves: the owner of a pet, a marionette, a summon, a construct, a companion, or the player it befriended. Null: nobody who is here. */
    public static @Nullable LivingEntity masterOf(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel sl)) return null;
        UUID id = Marionette.masterId(entity);
        if (id == null) id = Construct.ownerOf(entity);
        if (id == null) id = MobFriends.ownerId(entity);
        if (id == null) id = Companion.ownerOf(entity);
        if (id == null && entity instanceof OwnableEntity owned && owned.getOwnerReference() != null) id = owned.getOwnerReference().getUUID();
        return id != null && !id.equals(entity.getUUID()) && sl.getEntity(id) instanceof LivingEntity master ? master : null;
    }

    // =========================
    // The kinds
    // =========================

    private static List<LivingEntity> around(LivingEntity entity, ServerLevel sl, double range, Predicate<LivingEntity> which) {
        return sl.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(range),
                one -> (one.isAlive() || one == fallen) && !one.isSpectator() && (one == entity || which.test(one)));
    }

    private static @Nullable Organisation court(LivingEntity entity, ServerLevel sl) {
        LivingEntity master = masterOf(entity);
        if (master instanceof Player player) return team(player, sl);              // a player's court and team are one
        if (master == null) master = entity;
        if (master instanceof Player) return null;
        LivingEntity leader = master;
        List<LivingEntity> members = around(leader, sl, RANGE, one -> masterOf(one) == leader);
        if (members.size() < 2) return null;
        return new Organisation(COURT, "court:" + leader.getUUID(), leader.getDisplayName().getString() + "'s court", members, leader);
    }

    private static @Nullable Organisation team(LivingEntity entity, ServerLevel sl) {
        if (!(entity instanceof Player player)) return null;
        List<LivingEntity> members = around(player, sl, RANGE, one -> one instanceof Player || one instanceof Mob ? Spells.isFriend(player, one) : false);
        return new Organisation(TEAM, "team:" + player.getUUID(), player.getDisplayName().getString() + "'s team", members, player);
    }

    private static @Nullable Organisation raid(LivingEntity entity, ServerLevel sl) {
        if (!(entity instanceof Raider raider) || raider.getCurrentRaid() == null) return null;
        var raid = raider.getCurrentRaid();
        List<LivingEntity> members = around(entity, sl, RANGE * 2, one -> one instanceof Raider other && other.getCurrentRaid() == raid);
        LivingEntity leader = members.stream().filter(one -> one instanceof Raider other && other.isPatrolLeader()).findFirst().orElse(null);
        return new Organisation(RAID, "raid:" + raid.getCenter().asLong(), "Raid", members, leader);
    }

    private static boolean isVillageFolk(LivingEntity entity) {
        return entity instanceof AbstractVillager || entity instanceof IronGolem golem && !golem.isPlayerCreated()
                || entity instanceof Cat cat && cat.getOwnerReference() == null;
    }

    private static @Nullable Organisation village(LivingEntity entity, ServerLevel sl) {
        return isVillageFolk(entity) ? villageAt(sl, entity.blockPosition(), entity) : null;
    }

    /** The village at a place (null: none there, or nobody lives in it). 'asked' may be null. */
    public static @Nullable Organisation villageAt(ServerLevel sl, BlockPos pos, @Nullable LivingEntity asked) {
        if (!sl.isVillage(pos)) return null;
        // its bell is the same for everyone in it; without one, whoever is near counts as one village
        Optional<BlockPos> bell = sl.getPoiManager().findClosest(type -> type.is(PoiTypes.MEETING), pos, (int) RANGE * 2, PoiManager.Occupancy.ANY);
        BlockPos middle = bell.orElse(new BlockPos(pos.getX() >> 7 << 7, 0, pos.getZ() >> 7 << 7));
        List<LivingEntity> members = sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(RANGE),
                one -> one.isAlive() && (one == asked || isVillageFolk(one)));
        return members.isEmpty() ? null : new Organisation(VILLAGE, "village:" + middle.asLong(), "Village", members, null);
    }

    private static boolean ofOneKind(LivingEntity one, LivingEntity other) {
        return one.getType() == other.getType() || one instanceof AbstractPiglin && other instanceof AbstractPiglin
                || one instanceof Raider && other instanceof Raider;
    }

    private static @Nullable Organisation pack(LivingEntity entity, ServerLevel sl) {
        if (!(entity instanceof Enemy)) return null;
        List<LivingEntity> kind = around(entity, sl, RANGE, one -> one instanceof Enemy && ofOneKind(entity, one) && masterOf(one) == null);
        if (kind.size() < PACK_LEAST) return null;
        // whoever stands near one of them is one of them: so every member finds the same pack, however far it is drawn out
        List<LivingEntity> members = new ArrayList<>(List.of(entity));
        kind.remove(entity);
        for (int i = 0; i < members.size() && !kind.isEmpty(); i++) {
            LivingEntity one = members.get(i);
            for (var left = kind.iterator(); left.hasNext(); ) {
                LivingEntity other = left.next();
                if (other.distanceToSqr(one) > PACK_RANGE * PACK_RANGE) continue;
                members.add(other);
                left.remove();
            }
        }
        if (members.size() < PACK_LEAST) return null;
        // the strongest leads, and gives the pack its name for as long as it lives
        LivingEntity leader = members.getFirst();
        for (LivingEntity one : members) {
            int stronger = Float.compare(one.getMaxHealth(), leader.getMaxHealth());
            if (stronger > 0 || stronger == 0 && one.getUUID().compareTo(leader.getUUID()) < 0) leader = one;
        }
        String name = entity instanceof AbstractPiglin ? "Piglins" : entity instanceof Raider ? "Patrol" : entity.getType().getDescription().getString() + " pack";
        return new Organisation(PACK, "pack:" + leader.getUUID(), name, members, leader);
    }
}
