package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifactItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Whom and what a Fool knows, kept with the player: the things they have held, the creatures they have killed (as strong as they were then), their friends as they saw
 * them last, themselves an hour ago, and whoever was stronger than they are. Call It Up pulls them out of the fog. The better one knows a kind, the longer it stays.
 *
 *   Acquaintances.slain(you, mob)      Acquaintances.of(you, CallItUp.What.CREATURE)      Acquaintances.met(you, known)
 */
final class Acquaintances {

    static final int HOUR = 72000, EVERY = 6000, SEES = 32, NEAR = 16;
    static final Map<CallItUp.What, Integer> KEEPS = new EnumMap<>(Map.of(CallItUp.What.THING, 24, CallItUp.What.CREATURE, 16, CallItUp.What.FRIEND, 12, CallItUp.What.YOURSELF, HOUR / EVERY + 1, CallItUp.What.STRONGER, 8));
    private static final String LIST = "fool_known_", MET = "fool_met", BOSSES = "fool_bosses";
    /** What of a creature's saved data does not come back with it. */
    private static final Set<String> NOT_IT = Set.of("UUID", "Pos", "Motion", "Rotation", "Health", "Passengers", "leash", "Brain", "ForgeData", "ForgeCaps", "active_effects", "Fire", "Air", "Inventory", "Items", "Offers", "NoAI", "Gossips",
            "home_pos", "home_radius", "HurtTime", "DeathTime", "fall_distance", "PortalCooldown", "sleeping_pos", "Tags", "last_hurt_by_mob", "last_hurt_by_player", "drop_chances", "angry_at", "Fuse", "ignited", "HurtByTimestamp", "Invulnerable",
            "Silent", "NoGravity", "LootTable", "DeathLootTable", "locator_bar_icon", "Sitting", "AbsorptionAmount", "PersistenceRequired");

    /** One of them. 'key' is the same for the same somebody. */
    record Known(CallItUp.What what, String key, String name, CompoundTag data) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("key", key);
            tag.putString("name", name);
            tag.put("data", data);
            return tag;
        }
        static Known load(CallItUp.What what, CompoundTag tag) { return new Known(what, tag.getStringOr("key", ""), tag.getStringOr("name", "?"), tag.getCompoundOrEmpty("data")); }
        boolean isBoss() { return data.getBooleanOr("boss", false); }
        boolean isPerson() { return data.contains("look"); }
        @Nullable EntityType<?> type() { return Identifier.tryParse(data.getStringOr("id", "")) instanceof Identifier id ? BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null) : null; }
    }

    private static final Map<UUID, Set<UUID>> SEEN = new HashMap<>();

    private Acquaintances() {}

    // ---------- the lists ----------

    /** The newest first. */
    static List<Known> of(Player you, CallItUp.What what) { return list(you, LIST + what.id, what); }

    private static List<Known> list(Player you, String kept, CallItUp.What what) {
        List<Known> all = new ArrayList<>();
        for (Tag one : Kept.of(you).getListOrEmpty(kept)) if (one instanceof CompoundTag tag) all.add(Known.load(what, tag));
        return all;
    }

    private static void keeps(Player you, String kept, Known known, int most) {
        ListTag all = new ListTag();
        all.add(known.save());
        for (Known one : list(you, kept, known.what)) if (!one.key.equals(known.key) && all.size() < most) all.add(one.save());
        Kept.of(you).put(kept, all);
    }

    static void remember(Player you, Known known) { keeps(you, LIST + known.what.id, known, KEEPS.get(known.what)); }

    // ---------- how well you know them ----------

    private static String kind(Known known) { return known.isPerson() ? known.key : known.data.getStringOr("id", ""); }

    /** How many of its kind you have met. */
    static int met(Player you, Known known) { return Kept.of(you).getCompoundOrEmpty(MET).getIntOr(kind(known), 0); }

    static void meets(Player you, String kind) {
        CompoundTag met = Kept.of(you).getCompoundOrEmpty(MET);
        met.putInt(kind, Math.min(10000, met.getIntOr(kind, 0) + 1));
        Kept.of(you).put(MET, met);
    }

    // ---------- learning them ----------

    private static @Nullable CompoundTag looks(Mob mob) {
        if (!mob.getType().canSerialize()) return null;
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.registryAccess());
        mob.saveWithoutId(out);
        CompoundTag all = out.buildResult();
        NOT_IT.forEach(all::remove);
        return all;
    }

    /** A creature as it is now, or null when it cannot be called back. */
    static @Nullable Known creature(CallItUp.What what, Mob mob) {
        CompoundTag looks = mob.is(CallItUp.NEVER) ? null : looks(mob);
        if (looks == null) return null;
        CompoundTag data = new CompoundTag();
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        data.putString("id", id);
        data.put("looks", looks);
        data.putBoolean("boss", Spells.isBoss(mob));
        if (mob instanceof OwnableEntity pet && pet.getOwnerReference() != null) data.putBoolean("pet", true);
        if (Offspring.natureOf(mob) instanceof Offspring.Nature nature) {
            data.putString("pathway", nature.pathway());
            data.putInt("sequence", nature.sequence());
        }
        String name = mob.getDisplayName().getString();
        return new Known(what, id + (mob.hasCustomName() ? "/" + name : ""), name, data);
    }

    /** A player as they are now. */
    static @Nullable Known person(CallItUp.What what, ServerPlayer who, String key) {
        Guise.Look look = Guise.Look.of(who);
        if (look == null) return null;
        CompoundTag data = new CompoundTag(), gear = new CompoundTag();
        data.put("look", look.save());
        data.putFloat("health", who.getMaxHealth());
        var ops = who.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (EquipmentSlot slot : EquipmentSlot.values()) if (!who.getItemBySlot(slot).isEmpty() && !SleightOfHand.isLent(who.getItemBySlot(slot))) gear.store(slot.getName(), ItemStack.CODEC, ops, who.getItemBySlot(slot).copyWithCount(1));
        data.put("gear", gear);
        if (Beyonders.isBeyonder(who)) {
            data.putString("pathway", Beyonders.pathwayOf(who));
            data.putInt("sequence", Beyonders.sequenceOf(who));
        }
        return new Known(what, key, who.getGameProfile().name(), data);
    }

    /** You have killed it: from now on you can call it up. Bosses count as somebody stronger than you. */
    static @Nullable Known slain(ServerPlayer you, Mob mob) {
        Known known = creature(Spells.isBoss(mob) ? CallItUp.What.STRONGER : CallItUp.What.CREATURE, mob);
        if (known != null) remember(you, known);
        return known;
    }

    /** Somebody has died. Bosses are kept for everybody: a Scholar of Yore calls them up against whoever has killed them. */
    static void died(LivingEntity who, @Nullable Entity killer) {
        if (!(who instanceof Mob mob) || CallItUp.is(mob) || Marionette.isSummoned(mob) || Projection.is(mob) || Puppets.is(mob) && !(mob instanceof OwnableEntity)) return;
        if (killer instanceof ServerPlayer you) {
            if (Spells.isBoss(mob) && creature(CallItUp.What.STRONGER, mob) instanceof Known boss) keeps(you, BOSSES, boss, 3);
            if (FoolPathway.isFool(you, 9)) slain(you, mob);
        }
        // a pet of yours that dies is lost, whoever has done it
        if (mob instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner && owner != killer && FoolPathway.isFool(owner, 9) && creature(CallItUp.What.CREATURE, mob) instanceof Known lost) remember(owner, lost);
    }

    /** The last three bosses this one has killed. */
    static List<Known> bosses(Player who) { return list(who, BOSSES, CallItUp.What.STRONGER); }

    /** You have fought: whoever is stronger than you, you will not forget. */
    static void fought(LivingEntity one, LivingEntity other) {
        if (one instanceof ServerPlayer you && FoolPathway.isFool(you, 9)) strong(you, other);
        if (other instanceof ServerPlayer you && FoolPathway.isFool(you, 9)) strong(you, one);
    }

    private static void strong(ServerPlayer you, LivingEntity other) {
        boolean stronger = Spells.isBoss(other) || Beyonders.isBeyonder(other) && Beyonders.sequenceOf(other) < FoolPathway.sequenceOf(you);
        if (!stronger || other instanceof Mob mob && (CallItUp.is(mob) || Marionette.isMarionette(mob) || Projection.is(mob)) || !SEEN.computeIfAbsent(you.getUUID(), id -> new HashSet<>()).add(other.getUUID())) return;
        Known known = other instanceof ServerPlayer player ? person(CallItUp.What.STRONGER, player, player.getStringUUID()) : other instanceof Mob mob ? creature(CallItUp.What.STRONGER, mob) : null;
        if (known != null) remember(you, known);
    }

    static void tick(ServerPlayer you, ServerLevel sl) {
        int time = you.tickCount;
        if (time % 20 == 7) held(you);
        if (time % 40 == 13) {
            Set<UUID> seen = SEEN.computeIfAbsent(you.getUUID(), id -> new HashSet<>());
            if (seen.size() > 2000) seen.clear();
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(NEAR), one -> one.isAlive() && !Marionette.isMarionette(one) && !Projection.is(one) && !seen.contains(one.getUUID())))
                if (you.hasLineOfSight(mob) && seen.add(mob.getUUID())) meets(you, BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
        }
        if (time % 200 == 31) for (ServerPlayer friend : sl.players()) if (friend != you && friend.isAlive() && !friend.isSpectator() && friend.distanceTo(you) <= SEES && Spells.isFriend(you, friend) && person(CallItUp.What.FRIEND, friend, friend.getStringUUID()) instanceof Known known) {
            remember(you, known);
            if (time % 1000 == 31) meets(you, known.key);
        }
        if (time % 100 == 47) yourself(you, sl.getServer().overworld().getGameTime());
    }

    private static void yourself(ServerPlayer you, long now) {
        List<Known> all = of(you, CallItUp.What.YOURSELF);
        if (!all.isEmpty() && now - all.getFirst().data.getLongOr("time", 0) < EVERY && now >= all.getFirst().data.getLongOr("time", 0)) return;
        if (!(person(CallItUp.What.YOURSELF, you, "at " + now) instanceof Known known)) return;
        known.data.putLong("time", now);
        remember(you, known);
    }

    /** You as you were an hour ago, or as long ago as you remember. */
    static @Nullable Known anHourAgo(ServerPlayer you) {
        long now = you.level().getServer().overworld().getGameTime();
        Known best = null;
        for (Known one : of(you, CallItUp.What.YOURSELF)) if (best == null || now - one.data.getLongOr("time", 0) <= HOUR) best = one;
        return best != null ? best : person(CallItUp.What.YOURSELF, you, "now");
    }

    // ---------- things ----------

    /** What of a thing comes back with it. What it holds inside, and what it has learnt, does not. */
    private static final List<DataComponentType<?>> COMES_BACK = List.of(DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.TRIM, DataComponents.DYED_COLOR);

    /** Tools, weapons, armour and sealed artifacts, but nothing that belongs to a uniqueness. */
    static boolean canComeBack(ItemStack stack) {
        if (stack.isEmpty() || SleightOfHand.isLent(stack) || stack.getItem() instanceof UniquenessItem) return false;
        if (BeyonderMobRules.BORROWED_UNIQUENESSES.values().stream().flatMap(List::stream).anyMatch(one -> one.get() == stack.getItem())) return false;
        return stack.isDamageableItem() || stack.getItem() instanceof SealedArtifactItem;
    }

    private static <T> void copies(ItemStack from, ItemStack to, DataComponentType<T> what) { if (from.get(what) instanceof Object) to.set(what, from.get(what)); }

    /** The same thing as it was made, with its enchantments. */
    static ItemStack again(ItemStack stack) {
        ItemStack again = new ItemStack(stack.getItem());
        for (DataComponentType<?> what : COMES_BACK) copies(stack, again, what);
        return again;
    }

    static void held(ServerPlayer you) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = you.getItemBySlot(slot);
            if (!canComeBack(stack)) continue;
            String key = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "/" + Integer.toHexString(stack.getEnchantments().toString().hashCode());
            if (Kept.of(you).getListOrEmpty(LIST + CallItUp.What.THING.id).stream().anyMatch(one -> one instanceof CompoundTag tag && tag.getStringOr("key", "").equals(key))) continue;
            CompoundTag data = new CompoundTag();
            data.store("thing", ItemStack.CODEC, you.registryAccess().createSerializationContext(NbtOps.INSTANCE), again(stack));
            remember(you, new Known(CallItUp.What.THING, key, stack.getHoverName().getString(), data));
        }
    }

    static ItemStack thing(ServerPlayer you, Known known) { return known.data.read("thing", ItemStack.CODEC, you.registryAccess().createSerializationContext(NbtOps.INSTANCE)).orElse(ItemStack.EMPTY); }

    // ---------- a body for one of them ----------

    /** They stand there, as strong as they were then. Not yet in the world, or null. */
    static @Nullable Mob body(Known known, ServerLevel sl, Vec3 at, float yaw) {
        EntityType<?> type = known.isPerson() ? EntityTypes.HUSK : known.type();
        if (type == null || !(type.create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Mob mob)) return null;
        CompoundTag data = known.data;
        if (known.isPerson()) {
            var ops = sl.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            for (EquipmentSlot slot : EquipmentSlot.values()) data.getCompoundOrEmpty("gear").read(slot.getName(), ItemStack.CODEC, ops).ifPresent(one -> mob.setItemSlot(slot, one));
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(data.getFloatOr("health", 20));
            mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(2);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.3);
            mob.setSilent(true);
            mob.setCustomName(Component.literal(known.name));
        } else {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
            mob.saveWithoutId(out);
            CompoundTag all = out.buildResult();
            all.merge(data.getCompoundOrEmpty("looks").copy());
            mob.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), all));
        }
        mob.snapTo(at.x, at.y, at.z, yaw, 0);
        mob.setYHeadRot(yaw);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0);
        mob.setCanPickUpLoot(false);
        if (data.contains("pathway")) BeyonderMobs.make(mob, data.getStringOr("pathway", ""), data.getIntOr("sequence", 9));
        if (known.isPerson()) ownHealth(mob, data.getFloatOr("health", 20));
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    /** A person has the health they had, whatever a creature of their Sequence would have. */
    private static void ownHealth(Mob mob, float health) {
        double now = mob.getMaxHealth();
        if (now > 0) mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue() * health / now);
    }

    static void forget(UUID who) { SEEN.remove(who); }

    static void stops() { SEEN.clear(); }
}
