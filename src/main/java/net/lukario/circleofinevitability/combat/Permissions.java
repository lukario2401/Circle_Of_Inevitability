package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntToDoubleFunction;

/**
 * Permissions: things nobody near you does unless you let them. An authority is two things together, an ability and the permission over it: the
 * ability is on a key, the permission is this. Any Pathway can have some. One is declared once, in a static block, and then asked wherever the
 * forbidden thing happens:
 *
 *   static final Permission RAIN = Permissions.of("Tyrant", "rain", "Rain").heldFrom(2).says("Nobody else calls the rain.");
 *   LivingEntity holder = RAIN.over(caster);            // whose permission this one would need here, or null: then it may
 *   RAIN.over(caster, spot)                             // the same, when what it does ends somewhere else (a teleport)
 *   RAIN.holds(player)                                  // it is theirs, and switched on
 *   RAIN.shelters(one)                                  // whose it is, or a friend beside a holder of Sequence 0 (a god lends an authority)
 *   RAIN.shelters(one, true)                            // the same with friends of any holder
 *   RAIN.underOf(one)                                   // ...and that holder
 *   for (LivingEntity enemy : RAIN.bound(player, sl))   // everybody it binds now, in reach
 *
 * WHO IS BOUND: enemies in reach (32 blocks at Sequence 2, 64 at 1, 128 at 0; reach(...) changes it): hostile creatures, players who are no friends,
 * and whatever hunts the holder. Not a Beyonder of a stronger Sequence, not another holder of the same Pathway and Sequence (they cancel each other
 * out), nobody in creative mode.
 *
 * SWITCHES. /beyonder permission lists what a player holds, /beyonder permission &lt;id> off switches one off for them (saved with the player).
 * allowed(...) is the server's own switch: hand it a config value.
 *
 * creatures(): Beyonder mobs hold this one as well. Players always do.
 *
 *   Permissions.takeAway(holder, 600)       // for 30 seconds none of theirs works, whatever they switch on (a stone has it: the Fool's Lend a Concept)
 */
public final class Permissions {

    private static final String OFF = "circle_of_inevitability_permissions_off";
    private static final List<Permission> ALL = new ArrayList<>();

    private Permissions() {}

    /** One Permission. Build it once. */
    public static final class Permission {
        private final String pathway, id, title;
        private int heldFrom = 2;
        private String says = "";
        private java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> look = holder -> {};
        private IntToDoubleFunction reach = sequence -> sequence <= 0 ? 128 : sequence == 1 ? 64 : 32;
        private BooleanSupplier allowed = () -> true;
        private boolean creatures;

        private Permission(String pathway, String id, String title) {
            this.pathway = pathway;
            this.id = id;
            this.title = title;
        }

        public Permission heldFrom(int sequence) { heldFrom = sequence; return this; }
        public Permission says(String text) { says = text; return this; }
        public Permission reach(IntToDoubleFunction bySequence) { reach = bySequence; return this; }
        public Permission allowed(BooleanSupplier serverSwitch) { allowed = serverSwitch; return this; }
        public Permission creatures() { creatures = true; return this; }

        public String pathway() { return pathway; }
        public String id() { return id; }
        public String title() { return title; }
        public String text() { return says; }
        public int heldFrom() { return heldFrom; }
        public boolean isAllowed() { return allowed.getAsBoolean(); }
        /** Shown to the holder when they look at the list of their Permissions: a ring on the ground as wide as it reaches, for example. */
        public Permission shows(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> look) { this.look = look; return this; }
        public void show(net.minecraft.server.level.ServerPlayer holder) { look.accept(holder); }

        public double reach(LivingEntity holder) { return reach.applyAsDouble(Beyonders.sequenceOf(holder)); }

        /** Their Pathway and Sequence give it to them, switched off or not. */
        public boolean isTheirs(LivingEntity who) {
            return (who instanceof Player || creatures) && Beyonders.sequenceOf(who) <= heldFrom && pathway.equals(Beyonders.pathwayOf(who));
        }

        public boolean holds(LivingEntity who) { return holds(who, heldFrom); }

        /** The same from a stronger Sequence on: for what a Permission does only later. */
        public boolean holds(LivingEntity who, int from) {
            return who != null && !who.level().isClientSide() && who.isAlive() && !who.isSpectator() && Beyonders.sequenceOf(who) <= from && isTheirs(who) && isAllowed() && isOn(who, this);
        }

        /** Does this holder's Permission bind that one, however far away it is? */
        public boolean binds(LivingEntity holder, LivingEntity one) {
            if (holder == one || !foe(holder, one) || one instanceof Player player && (player.isCreative() || player.isSpectator())) return false;
            int theirs = Beyonders.sequenceOf(one), yours = Beyonders.sequenceOf(holder);
            return theirs > yours || theirs == yours && !(pathway.equals(Beyonders.pathwayOf(one)) && isTheirs(one));
        }

        public @Nullable LivingEntity over(LivingEntity one) { return over(one, one.position(), heldFrom); }

        public @Nullable LivingEntity over(LivingEntity one, @Nullable Vec3 there) { return over(one, there, heldFrom); }

        /** Whose permission this one would need for something here or at 'there': the nearest holder that binds it, or null. */
        public @Nullable LivingEntity over(LivingEntity one, @Nullable Vec3 there, int from) {
            if (!(one.level() instanceof ServerLevel sl)) return null;
            LivingEntity best = null;
            for (LivingEntity holder : holders(sl, one.position(), from)) {
                double far = Math.min(holder.distanceTo(one), there == null ? Double.MAX_VALUE : holder.position().distanceTo(there));
                if (holder == one || far > reach(holder) || !binds(holder, one)) continue;
                if (best == null || holder.distanceTo(one) < best.distanceTo(one)) best = holder;
            }
            return best;
        }

        private List<LivingEntity> holders(ServerLevel sl, Vec3 near, int from) {
            List<LivingEntity> out = new ArrayList<>();
            for (ServerPlayer player : sl.players()) if (holds(player, from)) out.add(player);
            if (creatures) out.addAll(sl.getEntitiesOfClass(Mob.class, new AABB(near, near).inflate(64), mob -> holds(mob, from)));
            return out;
        }

        public boolean shelters(LivingEntity one) { return underOf(one, false) != null; }

        public boolean shelters(LivingEntity one, boolean friendsOfAny) { return underOf(one, friendsOfAny) != null; }

        public @Nullable LivingEntity underOf(LivingEntity one) { return underOf(one, false); }

        /** Themselves, or the holder in reach they are a friend of (of Sequence 0, or of any). null: they stand under nobody's. */
        public @Nullable LivingEntity underOf(LivingEntity one, boolean friendsOfAny) {
            if (holds(one)) return one;
            if (!(one.level() instanceof ServerLevel sl)) return null;
            for (ServerPlayer holder : sl.players())
                if (holder != one && holds(holder, friendsOfAny ? heldFrom : Math.min(heldFrom, 0)) && holder.distanceTo(one) <= reach(holder) && Spells.isFriend(holder, one)) return holder;
            return null;
        }

        /** Whatever 'by' does to somebody under this Permission: is it kept off? No, when 'by' is a friend, stronger, or nobody known (null: yes). */
        public boolean keepsOff(LivingEntity one, @Nullable LivingEntity by) {
            LivingEntity holder = underOf(one);
            return holder != null && by != one && (by == null || by != holder && binds(holder, by));
        }

        /** Everybody it binds now, in reach (at most 'most' blocks). */
        public List<LivingEntity> bound(LivingEntity holder, ServerLevel sl, double most) {
            double far = Math.min(most, reach(holder));
            return sl.getEntitiesOfClass(LivingEntity.class, holder.getBoundingBox().inflate(far), one -> one.isAlive() && one.distanceTo(holder) <= far && binds(holder, one));
        }

        public List<LivingEntity> bound(LivingEntity holder, ServerLevel sl) { return bound(holder, sl, Double.MAX_VALUE); }
    }

    /** One more. The id is what /beyonder permission takes. */
    public static Permission of(String pathway, String id, String title) {
        Permission one = new Permission(pathway, id, title);
        ALL.add(one);
        return one;
    }

    public static List<Permission> all() { return List.copyOf(ALL); }

    /** What this player's Pathway and Sequence give them, switched off or not. */
    public static List<Permission> of(LivingEntity who) { return ALL.stream().filter(one -> one.isTheirs(who)).toList(); }

    /** Somebody a Permission may bind: a player who is no friend, a hostile creature, another Beyonder, or whatever hunts you. No sheep, no villager. */
    // (somebody who is dying this very moment has no health left and still counts: that is when a Permission over second lives is asked)
    public static boolean foe(LivingEntity holder, LivingEntity one) {
        if (holder instanceof Mob mob) return mob.getTarget() == one || one instanceof Player && !Spells.isFriend(holder, one);
        if (Spells.areSeparated(holder, one)) return false;
        if (Spells.isFriend(holder, one) || one.isRemoved() || one instanceof net.minecraft.world.entity.decoration.ArmorStand) return false;
        return one instanceof Player || one instanceof Enemy || one instanceof Mob mob && mob.getTarget() == holder || Beyonders.isBeyonder(one);
    }

    // ---------- their own switch ----------

    private static CompoundTag off(Player player, boolean toChange) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG), off = kept.getCompoundOrEmpty(OFF);
        if (toChange) {
            kept.put(OFF, off);
            player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        }
        return off;
    }

    private static final java.util.Map<java.util.UUID, Long> TAKEN = new java.util.HashMap<>();

    /** None of this one's Permissions works for so many ticks. Not saved. */
    public static void takeAway(LivingEntity who, int ticks) { TAKEN.merge(who.getUUID(), who.level().getGameTime() + ticks, Math::max); }

    public static boolean isTakenAway(LivingEntity who) {
        if (TAKEN.isEmpty() || !(TAKEN.get(who.getUUID()) instanceof Long until)) return false;
        if (until > who.level().getGameTime()) return true;
        TAKEN.remove(who.getUUID());
        return false;
    }

    public static boolean isOn(LivingEntity who, Permission one) { return !isTakenAway(who) && isSwitchedOn(who, one); }

    /** Their own switch, whether or not somebody has taken it from them for now. */
    public static boolean isSwitchedOn(LivingEntity who, Permission one) { return !(who instanceof Player player) || !off(player, false).getBooleanOr(one.pathway + "/" + one.id, false); }

    public static void turn(Player player, Permission one, boolean on) {
        CompoundTag off = off(player, true);
        if (on) off.remove(one.pathway + "/" + one.id);
        else off.putBoolean(one.pathway + "/" + one.id, true);
    }
}
