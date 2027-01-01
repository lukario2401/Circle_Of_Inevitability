package net.lukario.circleofinevitability.combat;

import com.mojang.authlib.GameProfile;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Guise: anybody, player or creature, looks like somebody or something else to everyone: another player, any creature, a block, or a person who has never
 * existed. The look can be kept (it is a small tag) and put on much later, also when the one it was taken from is long gone.
 *
 *   Guise.Look look = Guise.Look.of(entity);            // a player with skin and clothes, a creature with its colour, its trade and what it wears
 *   Guise.Look.of(blockState)      Guise.Look.nobody("Ada")      // a thing; somebody who does not exist
 *   look.save()      Guise.Look.load(tag)               // for a list of faces
 *   Guise.wear(who, look);                              // from now on. False: it cannot be shown. Again: the new look replaces the old
 *   Guise.wear(who, look, 2400)                         // for two minutes
 *   Guise.of(who)                                       // what they look like now, or null
 *   Guise.takeOff(who)
 *   Guise.figure(sl, at, yaw, look, 600)                // only the look stands there, on its own: a guard, a statue
 *   Guise.addListener(who -> ...)                       // once, in a static block: this one has put on a look, or has lost it
 *
 * It is only a look: the wearer keeps health, size, name in the chat and powers. What a guise is good for (who lets them pass, who takes them for a friend) is
 * the ability's own business: ask Guise.of(...). The body is hidden (status/HiddenBody) and the look walks, turns, swings, flinches and calls in its place. It can
 * be neither chosen nor hurt, shots pass through it, and a player's blow at it lands on the wearer. The wearer does not see it over their own eyes.
 * It goes along into another world. It ends with death, logout and takeOff, and it is not saved.
 *
 * For a creature that shall look like a player who stands there now, combat/Likeness is enough. status/Transformed really makes an animal of somebody.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Guise {

    public enum Kind { PERSON, CREATURE, THING }

    private static final String FACE = "circle_of_inevitability_guise";
    private static final int HIDE_EVERY = 10, HIDE_TICKS = 30, CALLS = 240;
    /** What of a creature's saved data is not how it looks. */
    private static final Set<String> NOT_LOOKS = Set.of("UUID", "Pos", "Motion", "Rotation", "Health", "Passengers", "leash", "Brain", "ForgeData", "ForgeCaps", "attributes", "active_effects", "Fire", "Air", "Inventory", "Offers",
            "NoAI", "Gossips", "Owner", "home_pos", "home_radius", "bound_pos", "HurtTime", "DeathTime", "fall_distance", "PortalCooldown", "sleeping_pos", "Tags", "last_hurt_by_mob", "last_hurt_by_player", "drop_chances", "AngerTime", "anger_end_time",
            "angry_at", "hive_pos", "flower_pos", "Items", "SaddleItem", "Fuse", "ignited", "HurtByTimestamp", "Invulnerable", "Silent", "NoGravity", "LootTable", "DeathLootTable", "locator_bar_icon");

    /** How somebody looks. 'key' is the same for the same somebody: a player's id, a creature's kind and name, a block's name. */
    public record Look(Kind kind, String key, String name, CompoundTag data) {

        /** Null for what has no look of its own: a boss, something that cannot be saved. Somebody in a guise looks like their guise. */
        public static @Nullable Look of(LivingEntity who) {
            if (Guise.of(who) instanceof Look worn) return worn;
            CompoundTag data = new CompoundTag();
            if (who instanceof ServerPlayer player) {
                data.store("profile", ResolvableProfile.CODEC, ResolvableProfile.createResolved(player.getGameProfile()));
                data.putByte("shows", Person.shown(player));
                var ops = player.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
                CompoundTag gear = new CompoundTag();
                for (EquipmentSlot slot : EquipmentSlot.values()) if (slot.isArmor() && !player.getItemBySlot(slot).isEmpty()) gear.store(slot.getName(), ItemStack.CODEC, ops, player.getItemBySlot(slot).copy());
                data.put("gear", gear);
                return new Look(Kind.PERSON, player.getUUID().toString(), player.getGameProfile().name(), data);
            }
            if (!(who instanceof Mob mob) || Spells.isNaturalBoss(mob) || !mob.getType().canSerialize()) return null;
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.registryAccess());
            mob.saveWithoutId(out);
            CompoundTag all = out.buildResult();
            NOT_LOOKS.forEach(all::remove);
            data.putString("id", id.toString());
            data.put("looks", all);
            String name = mob.getDisplayName().getString();
            return new Look(Kind.CREATURE, id + (mob.hasCustomName() ? "/" + name : ""), name, data);
        }

        public static Look of(BlockState state) {
            CompoundTag data = new CompoundTag();
            data.put("block", NbtUtils.writeBlockState(state));
            return new Look(Kind.THING, BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), state.getBlock().getName().getString(), data);
        }

        /** Somebody who has never existed. */
        public static Look nobody(String name) {
            CompoundTag data = new CompoundTag();
            UUID id = UUID.randomUUID();
            data.store("profile", ResolvableProfile.CODEC, ResolvableProfile.createResolved(new GameProfile(id, name)));
            data.putBoolean("nobody", true);
            return new Look(Kind.PERSON, id.toString(), name, data);
        }

        public boolean isNobody() { return data.getBooleanOr("nobody", false); }

        /** The player it is, or null. */
        public @Nullable UUID person() { return kind == Kind.PERSON && !isNobody() ? UUID.fromString(key) : null; }

        /** What kind of creature it is, or null. */
        public @Nullable EntityType<?> type() {
            Identifier id = kind == Kind.CREATURE ? Identifier.tryParse(data.getStringOr("id", "")) : null;
            return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        }

        public @Nullable BlockState block(ServerLevel sl) { return kind == Kind.THING ? NbtUtils.readBlockState(sl.holderLookup(net.minecraft.core.registries.Registries.BLOCK), data.getCompoundOrEmpty("block")) : null; }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("kind", kind.name());
            tag.putString("key", key);
            tag.putString("name", name);
            tag.put("data", data.copy());
            return tag;
        }

        public static @Nullable Look load(CompoundTag tag) {
            for (Kind kind : Kind.values()) if (kind.name().equals(tag.getStringOr("kind", ""))) return new Look(kind, tag.getStringOr("key", ""), tag.getStringOr("name", "?"), tag.getCompoundOrEmpty("data"));
            return null;
        }

        private static net.minecraft.nbt.ListTag floats(float... all) {
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            for (float one : all) list.add(net.minecraft.nbt.FloatTag.valueOf(one));
            return list;
        }

        /** The body it is seen as, not yet in the world. */
        private @Nullable Entity body(ServerLevel sl) {
            switch (kind) {
                case PERSON -> {
                    Person person = new Person(sl);
                    CompoundTag plain = new CompoundTag();
                    plain.putBoolean("hide_description", true);
                    person.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), plain));
                    data.read("profile", ResolvableProfile.CODEC).ifPresent(profile -> person.setComponent(DataComponents.PROFILE, profile));
                    person.shows(data.getByteOr("shows", (byte) 127));
                    person.setCustomName(Component.literal(name));
                    var ops = sl.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
                    CompoundTag gear = data.getCompoundOrEmpty("gear");
                    for (EquipmentSlot slot : EquipmentSlot.values()) gear.read(slot.getName(), ItemStack.CODEC, ops).ifPresent(item -> person.setItemSlot(slot, item));
                    return person;
                }
                case CREATURE -> {
                    EntityType<?> type = type();
                    if (type == null || !(type.create(sl, EntitySpawnReason.LOAD) instanceof Mob mob)) return null;
                    mob.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), data.getCompoundOrEmpty("looks").copy()));
                    mob.setUUID(UUID.randomUUID());
                    mob.setNoAi(true);
                    mob.setPersistenceRequired();
                    for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0);
                    return mob;
                }
                default -> {
                    Display.BlockDisplay thing = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, sl);
                    CompoundTag is = new CompoundTag();
                    is.put("block_state", data.getCompoundOrEmpty("block").copy());
                    is.putInt("teleport_duration", 2);
                    CompoundTag shape = new CompoundTag();                                       // a hair larger than a block, so that it covers one
                    shape.put("translation", floats(-.004f, -.004f, -.004f));
                    shape.put("left_rotation", floats(0, 0, 0, 1));
                    shape.put("scale", floats(1.008f, 1.008f, 1.008f));
                    shape.put("right_rotation", floats(0, 0, 0, 1));
                    is.put("transformation", shape);
                    thing.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), is));
                    return thing;
                }
            }
        }
    }

    private static final class Person extends Mannequin {
        Person(ServerLevel sl) { super(EntityTypes.MANNEQUIN, sl); }
        /** Which parts of the skin's second layer are seen. */
        static byte shown(ServerPlayer player) { return player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION); }
        void shows(byte parts) { getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, parts); }
        @Override public boolean isPushable() { return false; }
        @Override protected void pushEntities() {}
    }

    private static final class Worn {
        final LivingEntity who;
        final Look look;
        final long until;
        @Nullable Entity face;
        int hurt;

        Worn(LivingEntity who, Look look, long until) {
            this.who = who;
            this.look = look;
            this.until = until;
        }
    }

    private static final Map<UUID, Worn> WORN = new HashMap<>();
    /** The looks that stand somewhere now, and for figures how long. */
    private static final Map<UUID, Long> FACES = new HashMap<>();
    private static final Map<UUID, Entity> FIGURES = new HashMap<>();
    private static final List<Consumer<LivingEntity>> LISTENERS = new ArrayList<>();

    static {
        Spells.addSeparationCheck((caster, other) -> isFace(other));
        Spells.addUnchoosableCheck((chooser, target) -> isFace(target));
        Support.addBlocker((provider, receiver) -> isFace(receiver));
    }

    private Guise() {}

    // =========================
    // API
    // =========================

    public static boolean wear(LivingEntity who, Look look) { return wear(who, look, 0); }

    /** 0 ticks: until it is taken off. */
    public static boolean wear(LivingEntity who, Look look, int ticks) {
        if (!who.isAlive() || !(who.level() instanceof ServerLevel sl) || isFace(who)) return false;
        for (var rule : NEVER) if (rule.test(who)) return false;
        Worn before = WORN.remove(who.getUUID());
        if (before != null) drops(before);
        if (who instanceof Mob mob) Likeness.takeOff(mob);
        Worn worn = new Worn(who, look, ticks <= 0 ? Long.MAX_VALUE : now(sl) + ticks);
        if (!appears(worn, sl)) {
            HiddenBody.show(who);
            return false;
        }
        WORN.put(who.getUUID(), worn);
        for (var listener : LISTENERS) listener.accept(who);
        return true;
    }

    public static @Nullable Look of(@Nullable Entity who) { return who != null && WORN.get(who.getUUID()) instanceof Worn worn ? worn.look : null; }

    public static void takeOff(@Nullable Entity who) {
        Worn worn = who == null ? null : WORN.remove(who.getUUID());
        if (worn == null) return;
        drops(worn);
        HiddenBody.show(worn.who);
        for (var listener : LISTENERS) listener.accept(worn.who);
    }

    /** What everybody sees in their place, or null. */
    public static @Nullable Entity faceOf(@Nullable Entity who) { return who != null && WORN.get(who.getUUID()) instanceof Worn worn ? worn.face : null; }

    /** Who is behind this look, or null: it is none, or a figure with nobody behind it. */
    public static @Nullable LivingEntity bodyOf(@Nullable Entity face) {
        if (isFace(face)) for (Worn worn : WORN.values()) if (worn.face == face) return worn.who;
        return null;
    }

    /** This is no body but only a look. */
    public static boolean isFace(@Nullable Entity one) { return one != null && one.getPersistentData().contains(FACE); }

    /** Only a look: it stands there and does nothing. */
    public static @Nullable Entity figure(ServerLevel sl, Vec3 at, float yaw, Look look, int ticks) {
        Entity face = look.body(sl);
        if (face == null || !joins(sl, face, at, yaw, now(sl) + ticks)) return null;
        FIGURES.put(face.getUUID(), face);
        return face;
    }

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> NEVER = new java.util.ArrayList<>();

    /** Once, in a static block: while it says true, this one cannot put on any face. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { NEVER.add(rule); }

    public static void addListener(Consumer<LivingEntity> listener) { LISTENERS.add(listener); }

    // =========================
    // The look
    // =========================

    private static long now(ServerLevel sl) { return sl.getServer().getTickCount(); }

    private static boolean appears(Worn worn, ServerLevel sl) {
        Entity face = worn.look.body(sl);
        if (face == null) return false;
        if (!joins(sl, face, worn.who.position(), worn.who.getYRot(), Long.MAX_VALUE)) return false;
        worn.face = face;
        HiddenBody.hide(worn.who, HIDE_TICKS);
        follows(worn);
        return true;
    }

    private static boolean joins(ServerLevel sl, Entity face, Vec3 at, float yaw, long until) {
        face.getPersistentData().putBoolean(FACE, true);
        face.setInvulnerable(true);
        face.setSilent(true);
        face.setNoGravity(true);
        face.noPhysics = true;
        if (face instanceof Display) at = at.subtract(.5, 0, .5);
        face.snapTo(at.x, at.y, at.z, face instanceof Display ? 0 : yaw, 0);
        if (face instanceof LivingEntity living) {
            living.setYBodyRot(yaw);
            living.setYHeadRot(yaw);
        }
        FACES.put(face.getUUID(), until);
        if (sl.addFreshEntity(face)) return true;
        FACES.remove(face.getUUID());
        return false;
    }

    private static void drops(Worn worn) {
        if (worn.face == null) return;
        FACES.remove(worn.face.getUUID());
        worn.face.discard();
        worn.face = null;
    }

    private static void follows(Worn worn) {
        LivingEntity who = worn.who;
        Entity face = worn.face;
        if (face instanceof Display) {
            face.setPos(who.getX() - .5, who.getY(), who.getZ() - .5);
            return;
        }
        face.snapTo(who.getX(), who.getY(), who.getZ(), who.getYRot(), who.getXRot());
        if (!(face instanceof LivingEntity body)) return;
        body.setYBodyRot(who.yBodyRot);
        body.setYHeadRot(who.getYHeadRot());
        body.setPose(who.getPose());
        body.setSprinting(who.isSprinting());
        body.setSharedFlagOnFire(who.isOnFire());
        if (who.swinging && who.swingTime == 0) body.swing(InteractionHand.MAIN_HAND);
        if (who.hurtTime > worn.hurt && body.level() instanceof ServerLevel sl) sl.broadcastDamageEvent(body, sl.damageSources().generic());
        worn.hurt = who.hurtTime;
        if (who.tickCount % HIDE_EVERY != 0) return;
        if (body instanceof Mannequin) for (InteractionHand hand : InteractionHand.values()) if (!ItemStack.matches(body.getItemInHand(hand), who.getItemInHand(hand))) body.setItemInHand(hand, who.getItemInHand(hand).copy());
        var mine = body.getAttribute(Attributes.SCALE);
        var theirs = who.getAttribute(Attributes.SCALE);
        if (mine != null && theirs != null && mine.getBaseValue() != theirs.getValue()) mine.setBaseValue(theirs.getValue());
        if (body instanceof Mob mob && who.getRandom().nextInt(CALLS / HIDE_EVERY) == 0) {                   // its voice
            mob.setSilent(false);
            mob.playAmbientSound();
            mob.setSilent(true);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onGuiseTick(TickEvent.ServerTickEvent.Post event) {
        long now = event.server().getTickCount();
        if (!FIGURES.isEmpty()) for (Entity figure : List.copyOf(FIGURES.values())) if (figure.isRemoved() || FACES.getOrDefault(figure.getUUID(), 0L) <= now) {
            FIGURES.remove(figure.getUUID());
            FACES.remove(figure.getUUID());
            figure.discard();
        }
        if (WORN.isEmpty()) return;
        for (Worn worn : List.copyOf(WORN.values())) {
            if (!worn.who.isAlive() || worn.who.isRemoved() || worn.until <= now) {
                takeOff(worn.who);
                continue;
            }
            if (worn.face == null || worn.face.isRemoved() || worn.face.level() != worn.who.level()) {
                drops(worn);
                if (!appears(worn, (ServerLevel) worn.who.level())) takeOff(worn.who);
                continue;
            }
            follows(worn);
            if (now % HIDE_EVERY == 0) HiddenBody.hide(worn.who, HIDE_TICKS);
        }
    }

    /** It would stand in front of the wearer's own eyes. */
    @SubscribeEvent
    public static void onGuiseSeen(PlayerEvent.StartTracking event) {
        if (!isFace(event.getTarget()) || !(event.getEntity() instanceof ServerPlayer viewer) || !(viewer.level() instanceof ServerLevel sl)) return;
        Entity face = event.getTarget();
        Later.run(sl, 1, () -> { if (faceOf(viewer) == face) viewer.connection.send(new ClientboundRemoveEntitiesPacket(face.getId())); });
    }

    @SubscribeEvent
    public static boolean onGuiseStruck(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide() || !isFace(event.getTarget())) return false;
        LivingEntity behind = bodyOf(event.getTarget());
        if (behind != null && behind.isAlive() && behind != event.getEntity()) event.getEntity().attack(behind);
        return true;
    }

    @SubscribeEvent
    public static boolean onGuiseTouched(PlayerInteractEvent.EntityInteractSpecific event) { return !event.getLevel().isClientSide() && isFace(event.getTarget()); }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onGuiseHurt(LivingAttackEvent event) { return !event.getEntity().level().isClientSide() && isFace(event.getEntity()); }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onGuiseSought(LivingChangeTargetEvent event) { return !event.getEntity().level().isClientSide() && isFace(event.getNewTarget()); }

    @SubscribeEvent
    public static void onGuiseShot(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && !event.getProjectile().level().isClientSide() && isFace(hit.getEntity())) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /** One left over from before a restart. */
    @SubscribeEvent
    public static boolean onGuiseJoins(EntityJoinLevelEvent event) { return !event.getLevel().isClientSide() && isFace(event.getEntity()) && !FACES.containsKey(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onGuiseLogout(PlayerEvent.PlayerLoggedOutEvent event) { takeOff(event.getEntity()); }

    @SubscribeEvent
    public static void onGuiseStopping(ServerStoppingEvent event) { ends(event.getServer()); }

    private static void ends(MinecraftServer server) {
        for (Worn worn : List.copyOf(WORN.values())) takeOff(worn.who);
        FIGURES.values().forEach(Entity::discard);
        FIGURES.clear();
    }

    @SubscribeEvent
    public static void onGuiseStopped(ServerStoppedEvent event) {
        WORN.clear();
        FACES.clear();
        FIGURES.clear();
    }
}
