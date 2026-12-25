package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chaos Primogenitor: the friends that died a moment ago, and how they stand again (Resurrection, the First Cry of Fate). Players, pets
 * and children, remembered for a minute whenever a Madame who calls them a friend is in the same world. Everybody else who died is in
 * combat/Fallen. Called by PrimogenitorMadame's events. Nothing is saved.
 */
final class PrimogenitorDead {

    /** How long a friend is remembered (ticks), and how near a Madame must be to have seen it. */
    static final int KEEPS = 1200;
    private static final double SEEN_WITHIN = 128;
    /** What a friend that came back may not still have: it lies where they died. */
    private static final List<String> DROPPED = List.of("equipment", "Items", "Inventory", "leash");
    /** What Offspring and Marionette write on a body: a child that comes back is given to its parent anew. */
    private static final List<String> OWNED = List.of("circle_of_inevitability_offspring", "circle_of_inevitability_marionette", "circle_of_inevitability_died_summoned");

    /** One who fell. 'body' is null for a player, 'child' is what a child of this Pathway was. */
    record Friend(UUID id, EntityType<?> type, ServerLevel level, Vec3 where, long time, @Nullable CompoundTag body, Offspring.@Nullable Nature nature,
                  Offspring.@Nullable Child child, List<UUID> friends) {
        long age() { return level.getGameTime() - time; }
    }

    private static final List<Friend> FELL = new ArrayList<>();
    /** Children about to die: by the time they are dead nobody knows any more whose they were. */
    private static final Map<UUID, Offspring.Child> DYING = new HashMap<>();

    private PrimogenitorDead() {}

    // =========================
    // Remembering
    // =========================

    static void dying(LivingEntity one) {
        if (PrimogenitorChildren.isChild(one) && !PrimogenitorChildren.isThornling(Offspring.get(one))) DYING.put(one.getUUID(), Offspring.get(one));
    }

    static void died(LivingEntity dead) {
        Offspring.Child child = DYING.remove(dead.getUUID());
        if (!(dead.level() instanceof ServerLevel sl)) return;
        FELL.removeIf(one -> one.id.equals(dead.getUUID()) || one.age() > KEEPS || one.age() < 0);
        if (child == null && (Marionette.diedSummoned(dead) || Offspring.wasOffspring(dead))) return;       // only called up for a while
        List<UUID> friends = new ArrayList<>();
        for (ServerPlayer near : sl.players()) {
            if (near == dead || !ChaosPrimogenitor.isPrimogenitor(near, ChaosPrimogenitor.MADAME) || near.distanceToSqr(dead) > SEEN_WITHIN * SEEN_WITHIN) continue;
            if (child == null ? Spells.isFriend(near, dead) : child.isChildOf(near)) friends.add(near.getUUID());
        }
        if (friends.isEmpty()) return;
        CompoundTag body = null;
        if (!(dead instanceof Player)) {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, dead.registryAccess());
            dead.saveWithoutId(out);
            body = out.buildResult();
        }
        FELL.add(new Friend(dead.getUUID(), dead.getType(), sl, dead.position(), sl.getGameTime(), body, Offspring.natureOf(dead), child, friends));
    }

    static void stops() {
        FELL.clear();
        DYING.clear();
    }

    /** Their friends that fell within so many blocks of that place in the last so many ticks, the nearest first. */
    static List<Friend> near(LivingEntity caster, ServerLevel sl, Vec3 at, double radius, int ticks) {
        return FELL.stream().filter(one -> one.level == sl && one.age() <= ticks && one.friends.contains(caster.getUUID()) && one.where.distanceTo(at) <= radius)
                .sorted(Comparator.comparingDouble(one -> one.where.distanceToSqr(at))).toList();
    }

    // =========================
    // Standing again
    // =========================

    /** They stand where they fell, with this share of their health. A player who has woken up somewhere else is brought back as they are. Null: they cannot. */
    static @Nullable LivingEntity stand(Friend one, LivingEntity by, float share) {
        LivingEntity back = one.body == null ? player(one, by, share) : body(one, by, share);
        if (back == null) return null;
        FELL.remove(one);
        for (Fallen.Body body : Fallen.near(one.level, one.where, 2, KEEPS)) if (body.id().equals(one.id)) Fallen.take(body);
        back.clearFire();
        back.resetFallDistance();
        DeathSaves.grace(back, DeathSaves.GRACE);
        return back;
    }

    private static @Nullable LivingEntity player(Friend one, LivingEntity by, float share) {
        ServerPlayer player = one.level.getServer().getPlayerList().getPlayer(one.id);
        if (player == null || player.isSpectator() || OneWay.stops(player, by)) return null;
        boolean dead = player.isDeadOrDying();
        Vec3 spot = Teleport.standNear(player, one.level, one.where, 3);
        player = PrimogenitorRisen.standsAgain(player, one.level, spot == null ? one.where : spot);
        if (player != null && dead) player.setHealth(player.getMaxHealth() * share);
        return player;
    }

    private static @Nullable LivingEntity body(Friend one, LivingEntity by, float share) {
        ServerLevel sl = one.level;
        Entity before = sl.getEntity(one.id);
        if (before instanceof LivingEntity living && (living.isAlive() || OneWay.stops(living, by))) return null;
        if (!(one.type.create(sl, EntitySpawnReason.TRIGGERED) instanceof Mob made)) return null;
        CompoundTag tag = one.body.copy();
        tag.putFloat("Health", 1);
        tag.putShort("DeathTime", (short) 0);
        if (one.child == null) DROPPED.forEach(tag::remove);
        made.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), tag));
        OWNED.forEach(made.getPersistentData()::remove);
        made.setUUID(one.id);
        made.setDeltaMovement(Vec3.ZERO);
        made.setPos(one.where);
        made.setAirSupply(made.getMaxAirSupply());
        if (one.nature != null) {
            BeyonderMobs.make(made, one.nature.pathway(), one.nature.sequence());
            if (one.child == null) BeyonderMobs.clear(made);                          // its characteristic lies where it fell
        }
        if (before != null) before.discard();
        if (!sl.addFreshEntity(made)) {
            made.setUUID(UUID.randomUUID());                                           // its old body is still being taken away
            if (!sl.addFreshEntity(made)) return null;
        }
        made.skipDropExperience();                                                     // it has given that already
        made.setHealth(made.getMaxHealth() * share);
        if (one.child != null && !comesHome(one.child, made, sl)) {
            made.discard();                                                            // no place for it in the family
            return null;
        }
        return made;
    }

    /** It is their child again, by its name, and in the Cradle if it lay there. */
    private static boolean comesHome(Offspring.Child was, Mob made, ServerLevel sl) {
        if (!(sl.getEntity(was.parent().getUUID()) instanceof LivingEntity parent) || !PrimogenitorChildren.adopt(parent, made, sl)) return false;
        Offspring.Child child = Offspring.get(made);
        if (!was.name().isEmpty()) Offspring.rename(child, was.name());
        if (was.isKept()) Offspring.keep(child, true);
        Offspring.order(child, was.order());
        return true;
    }
}
