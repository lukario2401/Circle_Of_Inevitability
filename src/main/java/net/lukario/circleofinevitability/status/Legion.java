package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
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
 * Legion: one roster of servants per owner, with a cap of its own (Marionette.MAX_PER_MASTER is not used for it). Every
 * servant is a marionette or summon of its owner (status/Marionette: Fallen.rise, Marionette.controlInGroup, a
 * Construct) and takes some slots (a skeleton 1, a Death Knight 2...). Over the cap, the servant with the least time
 * left is let go. Servants can be stowed away (out of the world, their time paused) and let out again, and can turn
 * on their owner for a while (rebellion). Works from any class/ability:
 *
 *   Legion.join(player, mob, 1)                    // mob must already be the player's marionette or summon
 *   Legion.count(player)  Legion.cap(player)  Legion.free(player)  Legion.members(player)  Legion.isServantOf(mob, player)
 *   Legion.stow(player, mob)                       // out of the world, kept by type, health, time and slots
 *   List<Mob> out = Legion.unleash(player, sl, spot, Legion.free(player))   // the oldest stowed first
 *   Legion.addCapRule((owner, cap) -> ...)         // once, in a static block: what an owner's cap is
 *   Legion.addRebellion((owner, servant) -> 0.2)   // once: the chance each second that it turns on its owner
 *   Legion.addListener(...)                        // the count changed / a servant rebelled: the look
 *   Legion.addRestorer("kind", (owner, sl, feet, yaw, health, ticks) -> mob)   // how a stowed kind comes back
 *   Legion.fallen(player, 200)                     // the servants that died in the last 10 s (kept FELL_KEEP ticks)
 *   Legion.raiseAgain(player, sl, fell, ticks)     // one of them up again where it fell, at full health, joined again
 *
 * The roster is kept while the server runs; stowed servants are saved with the owner. Dying empties both.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Legion {

    /** A rule for an owner's cap: (owner, cap so far) -> new cap. Rules run in the order they were added, from 0. */
    @FunctionalInterface
    public interface CapRule {
        int cap(LivingEntity owner, int cap);
    }

    /** The chance (0..1), checked each second, that this servant turns on this owner now. */
    @FunctionalInterface
    public interface Rebellion {
        double chance(LivingEntity owner, Mob servant);
    }

    public interface Listener {
        /** The count or the cap changed (a servant joined, left, died or was stowed). */
        default void changed(LivingEntity owner, int count, int cap) {}

        /** A servant joined. */
        default void joined(LivingEntity owner, Mob servant) {}

        /** A servant turned on its owner for 'ticks'. */
        default void rebelled(LivingEntity owner, Mob servant, int ticks) {}
    }

    /** Brings a stowed servant of a kind back: a new mob, already a summon of 'owner' for 'ticks', or null. */
    @FunctionalInterface
    public interface Restorer {
        Mob restore(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw, float health, int ticks);
    }

    /** One servant stowed away. */
    public record Stowed(String type, String kind, float health, int ticks, int slots) {}

    /** One servant that died: what it was, where it fell, and when (game time). */
    public record Fell(UUID id, String type, String kind, int slots, ResourceKey<Level> dimension, Vec3 where, float yaw, long tick) {}

    /** How long a fallen servant is remembered (ticks). */
    public static int FELL_KEEP = 600;

    /** How long a rebellion lasts. */
    public static int REBEL_TICKS = 120;

    private static final String SERVANT = "circle_of_inevitability_legion";     // on a servant: owner, slots, kind
    private static final String STOWED = "circle_of_inevitability_legion_stowed";   // on the owner: the stowed list

    private static final Map<UUID, Set<UUID>> ROSTER = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SHOWN = new HashMap<>();
    private static final List<CapRule> CAP_RULES = new ArrayList<>();
    private static final List<Rebellion> REBELLIONS = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final Map<String, Restorer> RESTORERS = new HashMap<>();
    private static final Map<UUID, List<Fell>> FELL = new HashMap<>();

    private Legion() {}

    // =========================
    // Rules
    // =========================

    public static void addCapRule(CapRule rule) {
        CAP_RULES.add(rule);
    }

    public static void addRebellion(Rebellion rule) {
        REBELLIONS.add(rule);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    public static void addRestorer(String kind, Restorer restorer) {
        RESTORERS.put(kind, restorer);
    }

    // =========================
    // The roster
    // =========================

    /** How many slots this owner may fill (0: no Legion). */
    public static int cap(LivingEntity owner) {
        int cap = 0;
        for (CapRule rule : CAP_RULES) cap = Math.max(0, rule.cap(owner, cap));
        return cap;
    }

    /**
     * 'servant' (already a marionette or summon of 'owner') joins, taking 'slots'. Over the cap, the ones with the least
     * time left are let go first (never the new one). False if it is not the owner's or the cap is 0.
     */
    public static boolean join(LivingEntity owner, Mob servant, int slots) {
        return join(owner, servant, slots, "");
    }

    /** The same, with a kind for stowing (see addRestorer; "" = it comes back as its own type). */
    public static boolean join(LivingEntity owner, Mob servant, int slots, String kind) {
        int cap = cap(owner);
        if (cap <= 0 || !servant.isAlive() || !Marionette.isMarionetteOf(servant, owner)) return false;
        CompoundTag tag = new CompoundTag();
        tag.putString("Owner", owner.getUUID().toString());
        tag.putInt("Slots", Math.max(1, slots));
        tag.putString("Kind", kind == null ? "" : kind);
        servant.getPersistentData().put(SERVANT, tag);
        ROSTER.computeIfAbsent(owner.getUUID(), id -> new LinkedHashSet<>()).add(servant.getUUID());
        makeRoom(owner, servant, cap);
        for (Listener listener : LISTENERS) listener.joined(owner, servant);
        changed(owner);
        return true;
    }

    /** The servants alive and loaded in the owner's dimension, oldest first. */
    public static List<Mob> members(LivingEntity owner) {
        List<Mob> result = new ArrayList<>();
        Set<UUID> ids = ROSTER.get(owner.getUUID());
        if (ids == null || !(owner.level() instanceof ServerLevel sl)) return result;
        ids.removeIf(id -> !(sl.getEntity(id) instanceof Mob mob) || !mob.isAlive() || !isServantOf(mob, owner));
        for (UUID id : ids) if (sl.getEntity(id) instanceof Mob mob) result.add(mob);
        return result;
    }

    /** The slots filled now. */
    public static int count(LivingEntity owner) {
        int count = 0;
        for (Mob servant : members(owner)) count += slotsOf(servant);
        return count;
    }

    public static int free(LivingEntity owner) {
        return Math.max(0, cap(owner) - count(owner));
    }

    public static int slotsOf(Entity servant) {
        return servant.getPersistentData().getCompoundOrEmpty(SERVANT).getIntOr("Slots", 1);
    }

    public static String kindOf(Entity servant) {
        return servant.getPersistentData().getCompoundOrEmpty(SERVANT).getStringOr("Kind", "");
    }

    public static boolean isServant(Entity entity) {
        return entity != null && entity.getPersistentData().contains(SERVANT) && Marionette.isMarionette(entity);
    }

    public static boolean isServantOf(Entity entity, LivingEntity owner) {
        return isServant(entity) && owner != null
                && owner.getUUID().toString().equals(entity.getPersistentData().getCompoundOrEmpty(SERVANT).getStringOr("Owner", ""))
                && Marionette.isMarionetteOf(entity, owner);
    }

    /** The nearest servant of 'owner' within 'range' of 'at', or null. */
    public static Mob nearest(LivingEntity owner, Vec3 at, double range) {
        Mob best = null;
        double bestDistance = range * range;
        for (Mob servant : members(owner)) {
            double distance = servant.distanceToSqr(at);
            if (distance <= bestDistance) {
                best = servant;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Lets it go (a summon vanishes, a taken mob is itself again). */
    public static void letGo(Mob servant) {
        LivingEntity owner = ownerIn(servant);
        servant.getPersistentData().remove(SERVANT);
        Marionette.release(servant);
        if (owner != null) changed(owner);
    }

    /** It turns on its owner for 'ticks' (status/Marionette.turnOn). */
    public static boolean rebel(Mob servant, int ticks) {
        LivingEntity owner = ownerIn(servant);
        if (owner == null || !Marionette.turnOn(servant, ticks)) return false;
        for (Listener listener : LISTENERS) listener.rebelled(owner, servant, ticks);
        return true;
    }

    // =========================
    // Stowed away
    // =========================

    /** Takes 'servant' out of the world into its owner (kept by type, health, time left and slots). False if not theirs. */
    public static boolean stow(LivingEntity owner, Mob servant) {
        if (!(owner instanceof Player keeper) || !isServantOf(servant, owner)) return false;
        Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(servant.getType());
        CompoundTag kept = new CompoundTag();
        kept.putString("Type", id.toString());
        kept.putString("Kind", kindOf(servant));
        kept.putFloat("Health", Math.max(1f, servant.getHealth()));
        kept.putInt("Ticks", Math.max(20, Marionette.ticksLeft(servant)));
        kept.putInt("Slots", slotsOf(servant));
        ListTag list = stowedList(keeper);
        list.add(kept);
        keeper.getPersistentData().put(STOWED, list);
        servant.getPersistentData().remove(SERVANT);
        Set<UUID> ids = ROSTER.get(owner.getUUID());
        if (ids != null) ids.remove(servant.getUUID());
        servant.discard();
        changed(owner);
        return true;
    }

    /** What is stowed, oldest first. */
    public static List<Stowed> stowed(Player owner) {
        List<Stowed> result = new ArrayList<>();
        for (Tag tag : stowedList(owner)) {
            if (tag instanceof CompoundTag kept) {
                result.add(new Stowed(kept.getStringOr("Type", ""), kept.getStringOr("Kind", ""), kept.getFloatOr("Health", 1f),
                        kept.getIntOr("Ticks", 20), kept.getIntOr("Slots", 1)));
            }
        }
        return result;
    }

    /** How many slots the stowed servants take. */
    public static int stowedSlots(Player owner) {
        int slots = 0;
        for (Stowed kept : stowed(owner)) slots += kept.slots();
        return slots;
    }

    /**
     * Lets the stowed out at 'feet', oldest first, while they fit in 'slots'; the rest stay in. Each comes back as
     * a summon of the owner with the time it had left and joins again. Returns those that came out.
     */
    public static List<Mob> unleash(Player owner, ServerLevel sl, Vec3 feet, int slots) {
        List<Mob> out = new ArrayList<>();
        ListTag list = stowedList(owner);
        ListTag stay = new ListTag();
        int room = slots;
        int i = 0;
        for (Tag tag : list) {
            if (!(tag instanceof CompoundTag kept)) continue;
            int need = kept.getIntOr("Slots", 1);
            if (need > room) {
                stay.add(kept);
                continue;
            }
            double angle = Math.toRadians(i++ * 137.5);
            Vec3 at = feet.add(Math.sin(angle) * Math.min(2.0, 0.6 * i), 0, Math.cos(angle) * Math.min(2.0, 0.6 * i));
            Mob mob = restore(owner, sl, kept, at);
            if (mob == null) {
                stay.add(kept);
                continue;
            }
            room -= need;
            join(owner, mob, need, kept.getStringOr("Kind", ""));
            out.add(mob);
        }
        if (stay.isEmpty()) owner.getPersistentData().remove(STOWED);
        else owner.getPersistentData().put(STOWED, stay);
        changed(owner);
        return out;
    }

    // =========================
    // Fallen servants
    // =========================

    /** The owner's servants that died in the last 'maxAgeTicks' (at most FELL_KEEP), newest first. */
    public static List<Fell> fallen(LivingEntity owner, int maxAgeTicks) {
        List<Fell> result = new ArrayList<>();
        List<Fell> list = FELL.get(owner.getUUID());
        if (list == null) return result;
        long now = owner.level().getGameTime();
        list.removeIf(fell -> now - fell.tick() > FELL_KEEP || fell.tick() > now);
        for (int i = list.size() - 1; i >= 0; i--) {
            Fell fell = list.get(i);
            if (now - fell.tick() <= maxAgeTicks && fell.dimension() == owner.level().dimension()) result.add(fell);
        }
        return result;
    }

    /** A fallen servant up again where it fell, at full health, serving 'ticks', joined again. Null if it cannot. */
    public static Mob raiseAgain(Player owner, ServerLevel sl, Fell fell, int ticks) {
        List<Fell> list = FELL.get(owner.getUUID());
        if (list == null || !list.remove(fell) || fell.dimension() != sl.dimension()) return null;
        CompoundTag kept = new CompoundTag();
        kept.putString("Type", fell.type());
        kept.putString("Kind", fell.kind());
        kept.putFloat("Health", Float.MAX_VALUE);
        kept.putInt("Ticks", ticks);
        Mob mob = restore(owner, sl, kept, fell.where());
        if (mob == null) return null;
        mob.setHealth(mob.getMaxHealth());
        join(owner, mob, fell.slots(), fell.kind());
        return mob;
    }

    public static void emptyStowed(Player owner) {
        owner.getPersistentData().remove(STOWED);
    }

    private static Mob restore(Player owner, ServerLevel sl, CompoundTag kept, Vec3 feet) {
        float health = kept.getFloatOr("Health", 1f);
        int ticks = kept.getIntOr("Ticks", 20);
        Restorer restorer = RESTORERS.get(kept.getStringOr("Kind", ""));
        if (restorer != null) return restorer.restore(owner, sl, feet, owner.getYRot(), health, ticks);
        Identifier id = Identifier.tryParse(kept.getStringOr("Type", ""));
        EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getValue(id);
        if (type == null) return null;
        @SuppressWarnings("unchecked")
        Mob mob = Marionette.spawnSummon((EntityType<? extends Mob>) type, owner, sl, feet, owner.getYRot(), ticks);
        if (mob != null) mob.setHealth(Math.min(mob.getMaxHealth(), health));
        return mob;
    }

    private static ListTag stowedList(Player owner) {
        return owner.getPersistentData().getListOrEmpty(STOWED).copy();
    }

    // =========================
    // Inside
    // =========================

    private static void makeRoom(LivingEntity owner, Mob keep, int cap) {
        List<Mob> servants = members(owner);
        int count = 0;
        for (Mob servant : servants) count += slotsOf(servant);
        while (count > cap) {
            Mob least = null;
            for (Mob servant : servants) {
                if (servant == keep) continue;
                if (least == null || Marionette.ticksLeft(servant) < Marionette.ticksLeft(least)) least = servant;
            }
            if (least == null) break;
            count -= slotsOf(least);
            servants.remove(least);
            least.getPersistentData().remove(SERVANT);
            Marionette.release(least);
        }
    }

    private static LivingEntity ownerIn(Mob servant) {
        if (!(servant.level() instanceof ServerLevel sl)) return null;
        try {
            UUID id = UUID.fromString(servant.getPersistentData().getCompoundOrEmpty(SERVANT).getStringOr("Owner", ""));
            return sl.getEntity(id) instanceof LivingEntity owner ? owner : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void changed(LivingEntity owner) {
        int count = count(owner);
        int cap = cap(owner);
        LAST_SHOWN.put(owner.getUUID(), count * 1000 + cap);
        for (Listener listener : LISTENERS) listener.changed(owner, count, cap);
    }

    // =========================
    // Events
    // =========================

    /** Once a second for every owner: the count (servants die without telling us), and the rebellion roll. */
    @SubscribeEvent
    public static void onLegionTick(TickEvent.PlayerTickEvent.Post event) {
        Player owner = event.player();
        if (owner.tickCount % 20 != 0 || !(owner.level() instanceof ServerLevel)) return;
        if (!ROSTER.containsKey(owner.getUUID()) && !LAST_SHOWN.containsKey(owner.getUUID())) return;
        List<Mob> servants = members(owner);
        int count = 0;
        for (Mob servant : servants) count += slotsOf(servant);
        Integer shown = LAST_SHOWN.get(owner.getUUID());
        if (shown == null || shown != count * 1000 + cap(owner)) changed(owner);
        if (REBELLIONS.isEmpty()) return;
        for (Mob servant : servants) {
            if (Marionette.isTurned(servant)) continue;
            double chance = 0;
            for (Rebellion rule : REBELLIONS) chance = Math.max(chance, rule.chance(owner, servant));
            if (chance > 0 && owner.getRandom().nextDouble() < chance) rebel(servant, REBEL_TICKS);
        }
    }

    /** HIGH: before Marionette lets the strings go on death, so it is still known as a servant. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onLegionServantDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Mob servant && servant.level() instanceof ServerLevel sl && isServant(servant)) {
            LivingEntity owner = ownerIn(servant);
            if (owner != null) {
                Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(servant.getType());
                List<Fell> list = FELL.computeIfAbsent(owner.getUUID(), key -> new ArrayList<>());
                list.add(new Fell(servant.getUUID(), id.toString(), kindOf(servant), slotsOf(servant), sl.dimension(),
                        servant.position(), servant.getYRot(), sl.getGameTime()));
                if (list.size() > 64) list.remove(0);
            }
        }
    }

    @SubscribeEvent
    public static void onLegionDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player owner) || owner.level().isClientSide()) return;
        emptyStowed(owner);
        forget(owner);
    }

    @SubscribeEvent
    public static void onLegionLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity());
    }

    /** The roster forgotten (the servants themselves end as marionettes do when their master leaves). */
    public static void forget(LivingEntity owner) {
        ROSTER.remove(owner.getUUID());
        FELL.remove(owner.getUUID());
        LAST_SHOWN.remove(owner.getUUID());
    }
}
