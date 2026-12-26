package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

/**
 * Chaos Primogenitor, True Resurrection: who died in the last 10 minutes, with everything that made them who they were, and how they come
 * back. Players, pets (tamed, or with a name) and villagers are written down; what was only called up for a while is not. Nothing is
 * doubled by it: what a pet wore, and its characteristic, is its own again only if it still lies where it fell, and a donkey comes back without its chest.
 * Kept in memory only.
 */
final class PrimogenitorRisen {

    static final int REMEMBERED = 12000;
    private static final int MOST = 256;
    private static final double THINGS_NEAR = 8;
    /** What falls off somebody who dies: it lies there, or somebody has it. */
    private static final List<String> FELL = List.of("leash", "Items", "ChestedHorse");

    /** One who died. type, body: null for a player. 'owner' is whose pet it was. 'points' is a player's experience. */
    record Dead(UUID id, String name, ResourceKey<Level> dimension, Vec3 at, long tick, @Nullable EntityType<?> type, @Nullable CompoundTag body, Offspring.@Nullable Nature nature,
                @Nullable UUID owner, int points) {
        boolean isPlayer() { return type == null; }
    }

    private static final LinkedList<Dead> DEAD = new LinkedList<>();

    /** Somebody has died: written down, if anyone would ask for them. */
    static void writeDown(LivingEntity one, ServerLevel sl) {
        DEAD.removeIf(dead -> dead.id.equals(one.getUUID()) || sl.getServer().overworld().getGameTime() - dead.tick > REMEMBERED);
        long now = sl.getServer().overworld().getGameTime();
        if (one instanceof ServerPlayer player) {
            DEAD.add(new Dead(player.getUUID(), player.getName().getString(), sl.dimension(), player.position(), now, null, null, null, null, player.totalExperience));
        } else if (one instanceof Mob mob && isMissed(mob)) {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
            mob.saveWithoutId(out);
            Dead dead = new Dead(mob.getUUID(), mob.getName().getString(), sl.dimension(), mob.position(), now, mob.getType(), out.buildResult(), Offspring.natureOf(mob), ownerOf(mob), 0);
            DEAD.add(dead);
            Later.run(sl, 2, () -> {                                                // a villager that is a zombie now has not left
                if (mob instanceof AbstractVillager && mob.getRemovalReason() == Entity.RemovalReason.DISCARDED) DEAD.remove(dead);
            });
        }
        while (DEAD.size() > MOST) DEAD.removeFirst();
    }

    private static boolean isMissed(Mob one) {
        if (Offspring.wasOffspring(one) || Marionette.isMarionette(one) || Marionette.diedSummoned(one)) return false;
        return one instanceof AbstractVillager || ownerOf(one) != null || one.hasCustomName() && !(one instanceof Enemy);
    }

    private static @Nullable UUID ownerOf(Mob one) {
        return one instanceof OwnableEntity owned && owned.getOwnerReference() != null ? owned.getOwnerReference().getUUID() : null;
    }

    /** Whoever of theirs died nearest to that spot in the last 10 minutes and is not back yet, or null. Friends come before pets, pets before villagers. */
    static @Nullable Dead near(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        long now = sl.getServer().overworld().getGameTime();
        return DEAD.stream().filter(dead -> dead.dimension == sl.dimension() && now - dead.tick <= REMEMBERED && dead.at.distanceTo(at) <= radius && isWanted(caster, dead, sl))
                .min(Comparator.comparingInt((Dead dead) -> dead.isPlayer() ? 0 : dead.owner != null ? 1 : 2).thenComparingDouble(dead -> dead.at.distanceToSqr(at))).orElse(null);
    }

    private static boolean isWanted(LivingEntity caster, Dead dead, ServerLevel sl) {
        if (dead.id.equals(caster.getUUID())) return false;
        if (dead.isPlayer()) return sl.getServer().getPlayerList().getPlayer(dead.id) instanceof ServerPlayer player && Spells.isFriend(caster, player);
        if (isAlive(dead, sl)) return false;                                        // somebody was faster, or it never really died
        if (dead.owner == null || dead.owner.equals(caster.getUUID())) return true;
        return sl.getServer().getPlayerList().getPlayer(dead.owner) instanceof ServerPlayer owner && Spells.isFriend(caster, owner);
    }

    private static boolean isAlive(Dead dead, ServerLevel sl) {
        for (ServerLevel level : sl.getServer().getAllLevels()) if (level.getEntity(dead.id) instanceof LivingEntity one && one.isAlive()) return true;
        return false;
    }

    /** They are back where they died, whole. Null: they could not be. Off the list then. */
    static @Nullable LivingEntity rise(Dead dead, ServerLevel sl) {
        LivingEntity one = dead.isPlayer() ? player(dead, sl) : creature(dead, sl);
        if (one == null) return null;
        DEAD.remove(dead);
        Spells.cleanse(one);
        one.clearFire();
        one.setHealth(one.getMaxHealth());
        one.setAirSupply(one.getMaxAirSupply());
        DeathSaves.grace(one, DeathSaves.GRACE);
        return one;
    }

    private static @Nullable LivingEntity player(Dead dead, ServerLevel sl) {
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(dead.id);
        if (player == null) return null;
        player = standsAgain(player, sl, dead.at);
        if (player == null) return null;
        if (dead.points > player.totalExperience) player.giveExperiencePoints(dead.points - player.totalExperience);
        player.getFoodData().setFoodLevel(20);
        Spells.giveSpirituality(player, Spells.maxSpiritualityOf(player));
        return player;
    }

    /** A dead player gets up at that spot, one who has already come back somewhere else is there again. Null: they cannot get there. */
    static @Nullable ServerPlayer standsAgain(ServerPlayer player, ServerLevel sl, Vec3 at) {
        if (player.isDeadOrDying()) {
            var connection = player.connection;
            player = sl.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
            connection.player = player;
            connection.resetPosition();
        }
        return Teleport.of(player).ignoringTeleportRoots().fallGuard(100).goTo(sl, at) ? player : null;
    }

    private static @Nullable LivingEntity creature(Dead dead, ServerLevel sl) {
        if (!(dead.type.create(sl, EntitySpawnReason.TRIGGERED) instanceof Mob one)) return null;
        CompoundTag body = dead.body.copy();
        body.putFloat("Health", 1);
        body.putShort("DeathTime", (short) 0);
        FELL.forEach(body::remove);
        one.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), body));
        one.setUUID(dead.id);
        one.setDeltaMovement(Vec3.ZERO);
        one.setPos(dead.at);
        one.resetFallDistance();
        takeBack(one, sl, dead.at);
        if (dead.nature != null) {
            BeyonderMobs.make(one, dead.nature.pathway(), dead.nature.sequence());
            if (!takesBack(dead.nature, sl, dead.at)) BeyonderMobs.clear(one);
        }
        if (sl.getEntity(dead.id) instanceof Entity old) old.discard();             // it is still falling over
        if (sl.addFreshEntity(one)) return one;
        one.setUUID(UUID.randomUUID());                                             // its old body is still being taken away
        return sl.addFreshEntity(one) ? one : null;
    }

    /** What it wore is on it again if it still lies there. What somebody took is theirs. */
    private static void takeBack(Mob one, ServerLevel sl, Vec3 at) {
        List<ItemEntity> lying = sl.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(THINGS_NEAR), Entity::isAlive);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = one.getItemBySlot(slot);
            if (worn.isEmpty()) continue;
            ItemEntity its = lying.stream().filter(item -> item.isAlive() && ItemStack.matches(item.getItem(), worn)).findFirst().orElse(null);
            if (its != null) its.discard();
            else one.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    /** Its characteristic goes back into it if it still lies there. Else it is a Beyonder no more, and there are never two of one. */
    private static boolean takesBack(Offspring.Nature nature, ServerLevel sl, Vec3 at) {
        BeyonderCharacteristic its = new BeyonderCharacteristic(nature.pathway(), nature.sequence());
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(THINGS_NEAR), Entity::isAlive)) {
            if (!its.equals(item.getItem().get(ModDataComponents.CHARACTERISTIC.get()))) continue;
            ItemStack left = item.getItem().copy();
            left.shrink(1);
            if (left.isEmpty()) item.discard();
            else item.setItem(left);
            return true;
        }
        return false;
    }

    static void stops() { DEAD.clear(); }

    private PrimogenitorRisen() {}
}
