package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Offspring: a creature that takes after another one, serves whoever is its parent, and grows up. Born of a wolf it is a wolf, small
 * and weak at first; of a Beyonder mob it has the same Pathway some Sequences weaker, and casts; of a player it is a figure with their
 * face. For children, clones that have to ripen, homunculi, a brood. What it is like is said once:
 *
 *   static final Offspring.Kind CHILD = Offspring.kind("my_pathway_child")
 *           .born(0.4f, 1200)                          // at 40% of its size, health and strength, grown up after 60 seconds
 *           .takes(0.75f, 0.75f)                       // grown: this share of the health and the damage of the one it takes after
 *           .most(parent -> 60)                        // and no more health than this
 *           .weaker(2)                                 // Sequences below it (never under 9)
 *           .pace(child -> 1)                          // how fast it grows
 *           .belongs(parent -> isMine(parent))         // when this stops being true they go; those that are kept wait
 *           .every(100, (child, sl) -> ...)            // a look, again and again
 *           .onStand(...) .onGrown(...) .onFall((child, by, sl) -> ...) .onStruck((child, by, sl) -> ...)
 *           .register();
 *
 *   Mob one = Offspring.born(parent, host, sl, feet, CHILD);          // null: nothing can take after that, or it could not stand there
 *   Mob one = Offspring.born(parent, EntityTypes.WOLF, 20, 5, "Thornling", sl, feet, CHILD)    // of nobody: a type and its grown numbers
 *   Offspring.adopt(parent, mob, CHILD)                               // a creature that is there already, as it is, grown up
 *   Offspring.of(parent, CHILD)     Offspring.get(mob)                // Offspring.Child: body(), share(), age(), order(), name() ...
 *   Offspring.growUp(child)   Offspring.order(child, Order.STAY)   Offspring.rename(child, "Pip")   Offspring.letGo(child)
 *   Offspring.keep(child, true)                                       // for good: it outlasts its parent's death and logging out
 *
 * It serves as a summon does (status/Marionette): it fights what its parent fights, never drops anything, and vanishes when its parent
 * dies or leaves. One that is kept stands beside them again when they are back. All of them come along into another dimension, and
 * catch up when they are left far behind (not one that was told to stay). How many somebody may have is the ability's to say.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Offspring {

    public enum Order { FIGHT, GUARD, STAY }

    /** Farther from its parent than this it is beside them again. */
    public static final double CATCHES_UP = 32;
    /** Guarding: it stays this near. */
    public static final double GUARDS = 6;

    /** On the body: whose it is. One that is loaded with a chunk and that nobody knows any more does not come back. */
    private static final String TAG = "circle_of_inevitability_offspring";
    /** On a player, kept through death: those that are theirs for good, by kind. */
    private static final String KEPT = "circle_of_inevitability_offspring_kept";
    private static final String STAYS = "offspring_stays";
    private static final Identifier SIZE = id("offspring_size"), HEALTH = id("offspring_health"), DAMAGE = id("offspring_damage");
    /** What it has of the other one's looks: the parts of the save data that only say how a creature looks. */
    private static final List<String> LOOKS = List.of("variant", "Variant", "Color", "Size", "Type", "VillagerData", "CollarColor", "MainGene", "HiddenGene",
            "RabbitType", "sound_variant", "puffState");
    private static final int SAVES_EVERY = 200;
    /** A body this fresh is measured again: what it holds has come into its hands a tick late. */
    private static final int FRESH = 60;

    @FunctionalInterface public interface Act { void run(Child child, ServerLevel sl); }
    /** 'by' is null when nobody did it. */
    @FunctionalInterface public interface Struck { void run(Child child, @Nullable LivingEntity by, ServerLevel sl); }

    // =========================
    // Kinds
    // =========================

    /** What these children are like; made once. */
    public static final class Kind {
        public final String id;
        private float small = 0.4f, health = 0.75f, damage = 0.75f;
        private int grows = 1200, weaker = 2, every = 100;
        private ToDoubleFunction<LivingEntity> most = parent -> 1024;
        private ToDoubleFunction<Child> pace = child -> 1;
        private Predicate<LivingEntity> belongs = parent -> true;
        private EntityType<? extends Mob> figure = EntityTypes.PIGLIN_BRUTE;
        private BiConsumer<Child, LivingEntity> dress = (child, face) -> {};
        private Act act = (child, sl) -> {}, onStand = (child, sl) -> {}, onGrown = (child, sl) -> {};
        private Struck onFall = (child, by, sl) -> {}, onStruck = (child, by, sl) -> {};

        private Kind(String id) { this.id = id; }

        /** The share of its size, health and strength it is born with, and after how many ticks it has all of them. */
        public Kind born(float share, int ticks) {
            small = Mth.clamp(share, 0.05f, 1);
            grows = Math.max(1, ticks);
            return this;
        }
        /** The share of the other one's health and damage it has when it is grown. */
        public Kind takes(float health, float damage) {
            this.health = health;
            this.damage = damage;
            return this;
        }
        /** The most health one can have, by its parent. */
        public Kind most(ToDoubleFunction<LivingEntity> rule) { most = rule; return this; }
        /** So many Sequences weaker than the one it takes after, 9 at the weakest. */
        public Kind weaker(int sequences) { weaker = sequences; return this; }
        public Kind pace(ToDoubleFunction<Child> rule) { pace = rule; return this; }
        /** Who can have such children (their Pathway). Without it theirs go, and those that are kept wait until it is true again. */
        public Kind belongs(Predicate<LivingEntity> rule) { belongs = rule; return this; }
        /** The creature under a player's likeness, and what the likeness wears: it has the player's own things on until 'dress' changes them. */
        public Kind figure(EntityType<? extends Mob> type, BiConsumer<Child, LivingEntity> dress) {
            figure = type;
            this.dress = dress;
            return this;
        }
        /** Again and again while it is out, and at once when it stands somewhere (steps of 20 ticks). */
        public Kind every(int ticks, Act act) {
            every = Math.max(20, ticks);
            this.act = act;
            return this;
        }
        /** Its body has just been put into the world: when it is born, and again when it follows its parent somewhere. */
        public Kind onStand(Act act) { onStand = act; return this; }
        public Kind onGrown(Act act) { onGrown = act; return this; }
        /** It was killed. It is nobody's child any more by then. */
        public Kind onFall(Struck act) { onFall = act; return this; }
        /** A blow lands on it. */
        public Kind onStruck(Struck act) { onStruck = act; return this; }

        public Kind register() {
            if (KINDS.put(id, this) != null) CircleOfInevitability.LOGGER.warn("Two kinds of Offspring are called {}", id);
            return this;
        }
    }

    // =========================
    // One of them
    // =========================

    public static final class Child {
        private final Kind kind;
        private LivingEntity parent;
        private @Nullable Mob body;
        private UUID bodyId = UUID.randomUUID();
        private @Nullable ResourceKey<Level> where;
        private Identifier type = Identifier.withDefaultNamespace("pig");
        private String mark = "", name = "", after = "", pathway = "";
        private int sequence = -1, out;
        private double age;
        /** Its numbers when grown, and what its body has by nature. */
        private float fullHealth, fullDamage, naturalHealth;
        private float share = 1;
        private Order order = Order.FIGHT;
        private boolean kept, asItIs;
        private @Nullable ResolvableProfile face;
        private CompoundTag looks = new CompoundTag();
        private final Map<EquipmentSlot, ItemStack> wears = new EnumMap<>(EquipmentSlot.class);

        private Child(Kind kind, LivingEntity parent) {
            this.kind = kind;
            this.parent = parent;
        }

        public Kind kind() { return kind; }
        /** The parent's body when they were last seen. */
        public LivingEntity parent() { return parent; }
        /** Its body, or null while it is not in the world. */
        public @Nullable Mob body() { return body != null && !body.isRemoved() ? body : null; }
        /** What born(...) was told it is ("" else). */
        public String mark() { return mark; }
        /** The name its parent gave it, or "". */
        public String name() { return name; }
        /** What to call it: its name, or the name of what it takes after. */
        public String label() { return name.isEmpty() ? after : name; }
        /** Its Pathway ("" for none) and Sequence. */
        public String pathway() { return pathway; }
        public int sequence() { return sequence; }
        public Order order() { return order; }
        public boolean isKept() { return kept; }
        /** Ticks it has grown. */
        public int age() { return (int) age; }
        public boolean isGrown() { return age >= kind.grows; }
        /** How much of itself it is: 0.4 when it is born so small, 1 when it is grown. */
        public float strength() { return isGrown() ? 1 : kind.small + (1 - kind.small) * (float) (age / kind.grows); }
        public float maxHealth() { return Math.max(1, fullHealth * strength()); }
        public float health() { return body() == null ? share * maxHealth() : body.getHealth(); }
        /** The player whose face it has. */
        public boolean hasFace() { return face != null; }
        public boolean isChildOf(Entity one) { return parent.getUUID().equals(one.getUUID()); }
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();
    /** By parent. */
    private static final Map<UUID, List<Child>> FAMILIES = new HashMap<>();
    private static final Map<UUID, Child> BODIES = new HashMap<>();
    private static int time;

    static {
        // the children of a friend are friends
        Spells.addAllyCheck((player, other) -> get(other) instanceof Child child && !child.isChildOf(player) && Spells.isFriend(player, child.parent));
    }

    private Offspring() {}

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, path); }

    public static Kind kind(String id) { return new Kind(id); }

    // =========================
    // Being born
    // =========================

    /** A child of 'parent' that takes after 'host' (alive or just dead) stands there. Null: nothing can take after that, or it has no room. */
    public static @Nullable Mob born(LivingEntity parent, LivingEntity host, ServerLevel sl, Vec3 feet, Kind kind) {
        Child child = new Child(kind, parent);
        if (host instanceof ServerPlayer player) {
            child.type = BuiltInRegistries.ENTITY_TYPE.getKey(kind.figure);
            child.face = ResolvableProfile.createResolved(player.getGameProfile());
            child.after = player.getName().getString();
        } else if (host instanceof Mob mob) {
            looksOf(child, mob);
        } else return null;
        Nature nature = natureOf(host);
        if (nature != null) {
            child.pathway = nature.pathway;
            child.sequence = Math.min(Beyonder.WEAKEST_SEQUENCE, nature.sequence + kind.weaker);
        }
        child.fullHealth = (float) Math.min(kind.most.applyAsDouble(parent), host.getMaxHealth() * kind.health);
        child.fullDamage = damageOf(host) * kind.damage;
        return enter(child, sl, feet);
    }

    /** One that takes after nobody: this creature, with this health and damage when it is grown. 'mark' ("" for none) is what it is called, and tells yours apart (Child.mark()). */
    public static @Nullable Mob born(LivingEntity parent, EntityType<? extends Mob> type, float health, float damage, String mark, ServerLevel sl, Vec3 feet, Kind kind) {
        Child child = new Child(kind, parent);
        child.type = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        child.after = mark.isEmpty() ? type.getDescription().getString() : mark;
        child.mark = mark;
        child.fullHealth = (float) Math.min(kind.most.applyAsDouble(parent), health);
        child.fullDamage = damage;
        return enter(child, sl, feet);
    }

    /** It becomes their child as it stands there: its own size, health and Pathway. False: it obeys somebody else, or is a child already. */
    public static boolean adopt(LivingEntity parent, Mob one, Kind kind) {
        if (!(one.level() instanceof ServerLevel sl) || isOffspring(one)) return false;
        if (Marionette.isMarionette(one) && !Marionette.isMarionetteOf(one, parent)) return false;
        Child child = new Child(kind, parent);
        looksOf(child, one);
        if (Beyonders.isBeyonder(one)) {
            child.pathway = Beyonders.pathwayOf(one);
            child.sequence = Beyonders.sequenceOf(one);
        }
        child.asItIs = true;
        child.age = kind.grows;
        child.fullHealth = child.naturalHealth = one.getMaxHealth();
        child.fullDamage = damageOf(one);
        if (!Marionette.summon(one, parent, Integer.MAX_VALUE)) return false;
        mark(child, one);
        join(child);
        run(() -> kind.onStand.run(child, sl));
        run(() -> kind.act.run(child, sl));
        return true;
    }

    private static @Nullable Mob enter(Child child, ServerLevel sl, Vec3 feet) {
        Mob body = stand(child, sl, feet);
        if (body != null) join(child);
        return body;
    }

    private static void join(Child child) {
        FAMILIES.computeIfAbsent(child.parent.getUUID(), id -> new ArrayList<>()).add(child);
    }

    private static void looksOf(Child child, Mob one) {
        child.type = BuiltInRegistries.ENTITY_TYPE.getKey(one.getType());
        child.after = one.getType().getDescription().getString();
        CompoundTag all = dataOf(one);
        for (String key : LOOKS) if (all.get(key) != null) child.looks.put(key, all.get(key).copy());
        for (EquipmentSlot slot : EquipmentSlot.values()) if (!one.getItemBySlot(slot).isEmpty()) child.wears.put(slot, one.getItemBySlot(slot).copy());
    }

    private static CompoundTag dataOf(Entity one) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, one.registryAccess());
        one.saveWithoutId(out);
        return out.buildResult();
    }

    private static float damageOf(LivingEntity one) {
        return one.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 0 : (float) one.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** What Beyonder somebody is. */
    public record Nature(String pathway, int sequence) {}

    /** Beyonder mobs that have just been struck dead: they lose their characteristic before anybody hears of their death. */
    private static final Map<UUID, Nature> DYING = new HashMap<>();

    /** The Pathway and Sequence of this one, also when it is a Beyonder mob that is dying right now. Null: it has none. */
    public static @Nullable Nature natureOf(LivingEntity one) {
        if (Beyonders.isBeyonder(one)) return new Nature(Beyonders.pathwayOf(one), Beyonders.sequenceOf(one));
        return one.isDeadOrDying() ? DYING.get(one.getUUID()) : null;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onOffspringHostDamage(LivingDamageEvent event) {
        LivingEntity one = event.getEntity();
        if (one.level().isClientSide() || event.getAmount() < one.getHealth() || !BeyonderMobs.isBeyonder(one)) return;
        DYING.put(one.getUUID(), natureOf(one));
    }

    // =========================
    // Its body
    // =========================

    /** Puts a new body of it into the world, serving its parent. */
    private static @Nullable Mob stand(Child child, ServerLevel sl, Vec3 feet) {
        if (child.parent.level() != sl) return null;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(child.type);
        Entity made = type == null ? null : type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (!(made instanceof Mob body)) {
            if (made != null) made.discard();
            return null;
        }
        if (!child.looks.isEmpty()) {
            CompoundTag data = dataOf(body);
            data.merge(child.looks.copy());
            body.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), data));
        }
        body.snapTo(feet.x, feet.y, feet.z, child.parent.getYRot(), 0);
        body.setYHeadRot(child.parent.getYRot());
        child.wears.forEach((slot, stack) -> {
            body.setItemSlot(slot, stack.copy());
            body.setDropChance(slot, 0);
        });
        body.setCanPickUpLoot(false);
        if (body.is(EntityTypeTags.UNDEAD) && body.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            body.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.OAK_BUTTON));       // a little cap: it does not burn in the sun
            body.setDropChance(EquipmentSlot.HEAD, 0);
        }
        if (body instanceof AbstractPiglin piglin) piglin.setImmuneToZombification(true);
        if (child.face != null) body.setSilent(true);                                     // it has a player's face, not a piglin's voice
        if (!child.name.isEmpty()) body.setCustomName(Component.literal(child.name));
        if (!child.pathway.isEmpty()) BeyonderMobs.make(body, child.pathway, child.sequence);
        child.naturalHealth = body.getMaxHealth();
        forgetBody(child);
        mark(child, body);
        if (!sl.addFreshEntity(body) || !Marionette.summon(body, child.parent, Integer.MAX_VALUE)) {
            body.discard();
            forgetBody(child);
            return null;
        }
        fit(child);
        body.setHealth(Math.max(1, child.share * body.getMaxHealth()));
        wearFace(child);
        obey(child);
        run(() -> child.kind.onStand.run(child, sl));
        run(() -> child.kind.act.run(child, sl));
        return body;
    }

    private static void mark(Child child, Mob body) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", child.kind.id);
        body.getPersistentData().put(TAG, tag);
        child.body = body;
        child.bodyId = body.getUUID();
        child.where = body.level().dimension();
        child.out = 0;
        BODIES.put(child.bodyId, child);
    }

    private static void forgetBody(Child child) {
        BODIES.remove(child.bodyId);
        child.body = null;
    }

    /** Its size, health and strength are what its age makes them. Its wounds stay as deep as they were. */
    private static void fit(Child child) {
        Mob body = child.body();
        if (body == null) return;
        float strength = child.strength(), share = body.getHealth() / Math.max(1, body.getMaxHealth());
        if (!child.asItIs) scale(body, Attributes.SCALE, SIZE, strength);
        if (Likeness.faceOf(body) instanceof LivingEntity face) scale(face, Attributes.SCALE, SIZE, strength);
        scale(body, Attributes.MAX_HEALTH, HEALTH, child.maxHealth() / Math.max(1, child.naturalHealth));
        body.setHealth(share * body.getMaxHealth());
        AttributeInstance damage = body.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage == null || child.fullDamage <= 0) return;
        damage.removeModifier(DAMAGE);
        if (damage.getValue() > 0) scale(body, Attributes.ATTACK_DAMAGE, DAMAGE, child.fullDamage * strength / damage.getValue());
    }

    private static void scale(LivingEntity one, Holder<Attribute> attribute, Identifier id, double times) {
        AttributeInstance instance = one.getAttribute(attribute);
        if (instance != null) instance.addOrReplacePermanentModifier(new AttributeModifier(id, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Everyone sees the player it takes after, though they may have left the game. */
    private static void wearFace(Child child) {
        if (child.face == null || child.body() == null || Likeness.faceOf(child.body) != null) return;
        ServerPlayer model = child.parent instanceof ServerPlayer parent ? parent : child.parent.level().getNearestPlayer(child.parent, 128) instanceof ServerPlayer near ? near : null;
        LivingEntity face = model == null ? null : Likeness.wear(child.body, model);
        if (face == null) return;
        face.setComponent(DataComponents.PROFILE, child.face);
        face.setCustomName(Component.literal(child.label()));
        for (EquipmentSlot slot : EquipmentSlot.values()) face.setItemSlot(slot, ItemStack.EMPTY);
        run(() -> child.kind.dress.accept(child, face));
        scale(face, Attributes.SCALE, SIZE, child.strength());
    }

    // =========================
    // Asking and telling
    // =========================

    public static boolean isOffspring(@Nullable Entity one) {
        return one != null && !BODIES.isEmpty() && BODIES.containsKey(one.getUUID());
    }

    /** The same, and also for the body of one that has just died and is on no list any more. */
    public static boolean wasOffspring(Entity one) { return one.getPersistentData().contains(TAG); }

    /** The child this body belongs to, or null. */
    public static @Nullable Child get(@Nullable Entity body) { return body == null ? null : BODIES.get(body.getUUID()); }

    public static boolean isChildOf(@Nullable Entity one, @Nullable Entity parent) {
        Child child = get(one);
        return child != null && parent != null && child.isChildOf(parent);
    }

    /** Their children of this kind, the oldest first, also those that are not in the world right now (body() is null). */
    public static List<Child> of(Entity parent, Kind kind) {
        List<Child> all = FAMILIES.get(parent.getUUID());
        if (all == null) return List.of();
        return all.stream().filter(child -> child.kind == kind).toList();
    }

    /** It is grown up now, and whole. */
    public static void growUp(Child child) {
        if (child.isGrown()) return;
        child.age = child.kind.grows;
        fit(child);
        Mob body = child.body();
        if (body == null || !(body.level() instanceof ServerLevel sl)) return;
        body.setHealth(body.getMaxHealth());
        run(() -> child.kind.onGrown.run(child, sl));
    }

    /** It is so many ticks older. */
    public static void age(Child child, int ticks) {
        if (child.isGrown()) return;
        child.age = Math.min(child.kind.grows, child.age + ticks);
        fit(child);
        if (child.isGrown() && child.body() != null && child.body.level() instanceof ServerLevel sl) run(() -> child.kind.onGrown.run(child, sl));
    }

    /** FIGHT: what its parent fights. GUARD: only what threatens them, near them. STAY: it stands where it is and strikes who comes in reach. */
    public static void order(Child child, Order order) {
        child.order = order;
        obey(child);
        save(child.parent);
    }

    private static void obey(Child child) {
        Mob body = child.body();
        if (body == null) return;
        Marionette.guard(body, child.order == Order.GUARD ? GUARDS : 0);
        if (child.order == Order.STAY) Root.applyOwned(body, STAYS, 40, java.util.Set.of(RootRestriction.MOVE));
        else Root.removeOwned(body, STAYS);
    }

    /** "" takes its name away. */
    public static void rename(Child child, String name) {
        child.name = name.strip();
        Mob body = child.body();
        Component shown = child.name.isEmpty() ? null : Component.literal(child.name);
        if (body != null) {
            body.setCustomName(shown);
            if (Likeness.faceOf(body) instanceof LivingEntity face) face.setCustomName(Component.literal(child.label()));
        }
        save(child.parent);
    }

    /** For good: it is there again after its parent's death and when they come back into the game. For players only. */
    public static void keep(Child child, boolean kept) {
        child.kept = kept && child.parent instanceof ServerPlayer;
        save(child.parent);
    }

    /** It goes, and is nobody's child any more. */
    public static void letGo(Child child) {
        Mob body = child.body();
        forget(child);
        if (body != null) Marionette.release(body);
    }

    /** Every one of theirs of this kind that the rule names goes. */
    public static void letGo(Entity parent, Kind kind, Predicate<Child> which) {
        for (Child child : of(parent, kind)) if (which.test(child)) letGo(child);
    }

    /** It is on no list any more. Its body is left alone. */
    private static void forget(Child child) {
        BODIES.remove(child.bodyId);
        List<Child> family = FAMILIES.get(child.parent.getUUID());
        if (family == null) return;
        family.remove(child);
        if (child.kept) save(child.parent);
        if (family.isEmpty()) FAMILIES.remove(child.parent.getUUID());
    }

    // =========================
    // Its life
    // =========================

    private static void secondOf(UUID id, List<Child> family, net.minecraft.server.MinecraftServer server) {
        LivingEntity parent = family.getFirst().parent;
        if (parent.isRemoved()) {
            LivingEntity now = Resonance.find(server, id);
            if (now != null) for (Child child : family) child.parent = now;
            else if (parent instanceof Player) return;                          // between two bodies: they respawn, or the logout tells
            parent = now;
        }
        if (parent == null || !parent.isAlive()) {
            for (Child child : family) if (parent == null || !child.kept) letGo(child);
            return;
        }
        for (Child child : family) if (parent.level() instanceof ServerLevel sl) run(() -> second(child, sl));
        if (time % SAVES_EVERY == 0) save(parent);
    }

    private static void second(Child child, ServerLevel sl) {
        if (!child.kind.belongs.test(child.parent)) {
            remember(child);
            if (!child.kept) letGo(child);
            else if (child.body != null) vanish(child);
            return;
        }
        Mob body = child.body();
        if (body == null && !comesBack(child, sl)) return;
        body = child.body();
        if (body == null || body.isDeadOrDying()) return;
        if (body.level() != sl) {                                               // through a portal of its own
            body.discard();
            standBeside(child, sl);
            return;
        }
        child.share = body.getHealth() / Math.max(1, body.getMaxHealth());
        child.out += 20;
        if (child.order == Order.STAY) obey(child);
        else if (body.distanceToSqr(child.parent) > CATCHES_UP * CATCHES_UP) catchUp(child, sl);
        wearFace(child);
        grow(child, sl);
        if (child.out % (child.kind.every / 20 * 20) == 0) child.kind.act.run(child, sl);
    }

    private static void grow(Child child, ServerLevel sl) {
        boolean grown = child.isGrown();
        if (!grown) child.age = Math.min(child.kind.grows, child.age + 20 * Math.max(0, child.kind.pace.applyAsDouble(child)));
        if (!child.asItIs && (!grown || child.out <= FRESH)) fit(child);
        if (!grown && child.isGrown()) child.kind.onGrown.run(child, sl);
    }

    /** Its body is gone. True: it has one again. False: not yet, or somebody took it for good. */
    private static boolean comesBack(Child child, ServerLevel sl) {
        Mob before = child.body;
        if (before != null) {
            if (sl.getEntity(child.bodyId) instanceof Mob same) {               // its chunk is loaded again
                child.body = same;
                obey(child);
                return true;
            }
            boolean here = sl.dimension().equals(child.where);
            Entity.RemovalReason why = before.getRemovalReason();
            if (here && why != null && why.shouldDestroy()) {                   // devoured, bottled, turned into something else
                forget(child);
                return false;
            }
            if (here && child.order == Order.STAY) return false;                // it waits where it was told to
        }
        return standBeside(child, sl);
    }

    private static boolean standBeside(Child child, ServerLevel sl) {
        Vec3 spot = besideParent(child, sl);
        return spot != null && stand(child, sl, spot) != null;
    }

    private static @Nullable Vec3 besideParent(Child child, ServerLevel sl) {
        LivingEntity parent = child.parent;
        Vec3 way = Vec3.directionFromRotation(0, parent.getRandom().nextFloat() * 360);
        Vec3 spot = Spells.freeSpotNear(parent, sl, parent.position(), way, 2);
        return spot != null || !parent.onGround() ? spot : parent.position();
    }

    private static void catchUp(Child child, ServerLevel sl) {
        Vec3 spot = besideParent(child, sl);
        if (spot == null) return;
        child.body.getNavigation().stop();
        child.body.teleportTo(spot.x, spot.y, spot.z);
    }

    private static void run(Runnable what) {
        try {
            what.run();
        } catch (RuntimeException error) {
            CircleOfInevitability.LOGGER.error("An Offspring failed", error);
        }
    }

    // =========================
    // For good
    // =========================

    private static void save(LivingEntity parent) {
        if (!(parent instanceof ServerPlayer player)) return;
        List<Child> family = FAMILIES.getOrDefault(player.getUUID(), List.of());
        ListTag all = new ListTag();
        for (Child child : family) if (child.kept) all.add(write(child));
        CompoundTag persisted = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        if (all.isEmpty() && !persisted.contains(KEPT)) return;
        if (all.isEmpty()) persisted.remove(KEPT);
        else persisted.put(KEPT, all);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, persisted);
    }

    private static CompoundTag write(Child child) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", child.kind.id);
        tag.putString("Type", child.type.toString());
        tag.putString("Mark", child.mark);
        tag.putString("Name", child.name);
        tag.putString("After", child.after);
        tag.putString("Pathway", child.pathway);
        tag.putInt("Sequence", child.sequence);
        tag.putDouble("Age", child.age);
        tag.putFloat("Health", child.fullHealth);
        tag.putFloat("Damage", child.fullDamage);
        tag.putFloat("Share", child.share);
        tag.putString("Order", child.order.name());
        tag.putBoolean("AsItIs", child.asItIs);
        tag.put("Looks", child.looks.copy());
        if (child.face != null) tag.store("Face", ResolvableProfile.CODEC, child.face);
        var items = child.parent.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        CompoundTag wears = new CompoundTag();
        child.wears.forEach((slot, stack) -> ItemStack.CODEC.encodeStart(items, stack).result().ifPresent(one -> wears.put(slot.getName(), one)));
        tag.put("Wears", wears);
        return tag;
    }

    private static @Nullable Child read(CompoundTag tag, LivingEntity parent) {
        Kind kind = KINDS.get(tag.getStringOr("Kind", ""));
        Identifier type = Identifier.tryParse(tag.getStringOr("Type", ""));
        if (kind == null || type == null) return null;
        Child child = new Child(kind, parent);
        child.kept = true;
        child.type = type;
        child.mark = tag.getStringOr("Mark", "");
        child.name = tag.getStringOr("Name", "");
        child.after = tag.getStringOr("After", "");
        child.pathway = tag.getStringOr("Pathway", "");
        child.sequence = tag.getIntOr("Sequence", -1);
        child.age = tag.getDoubleOr("Age", 0);
        child.fullHealth = tag.getFloatOr("Health", 10);
        child.fullDamage = tag.getFloatOr("Damage", 0);
        child.share = Mth.clamp(tag.getFloatOr("Share", 1), 0.05f, 1);
        for (Order order : Order.values()) if (order.name().equals(tag.getStringOr("Order", ""))) child.order = order;
        child.asItIs = tag.getBooleanOr("AsItIs", false);
        child.looks = tag.getCompoundOrEmpty("Looks").copy();
        child.face = tag.read("Face", ResolvableProfile.CODEC).orElse(null);
        var items = parent.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        CompoundTag wears = tag.getCompoundOrEmpty("Wears");
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            Tag one = wears.get(slot.getName());
            if (one != null) ItemStack.CODEC.parse(items, one).result().ifPresent(stack -> child.wears.put(slot, stack));
        }
        return child;
    }

    /** They come into the game: whoever they keep stands beside them within a second. (Called by itself.) */
    public static void load(ServerPlayer player) {
        if (FAMILIES.containsKey(player.getUUID())) return;
        ListTag all = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getListOrEmpty(KEPT);
        for (Tag one : all) {
            Child child = one instanceof CompoundTag tag ? read(tag, player) : null;
            if (child != null) join(child);
        }
    }

    /** They leave the game: what they keep is written down, and everyone is gone. (Called by itself.) */
    public static void leave(ServerPlayer player) {
        List<Child> family = FAMILIES.get(player.getUUID());
        if (family == null) return;
        family.forEach(Offspring::remember);
        save(player);
        FAMILIES.remove(player.getUUID());
        family.forEach(Offspring::vanish);
    }

    private static void remember(Child child) {
        Mob body = child.body();
        if (body != null && body.isAlive()) child.share = body.getHealth() / Math.max(1, body.getMaxHealth());
    }

    private static void vanish(Child child) {
        Mob body = child.body();
        forgetBody(child);
        if (body != null) Marionette.release(body);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onOffspringServerTick(TickEvent.ServerTickEvent.Post event) {
        time++;
        if (time % 100 == 0) DYING.clear();
        if (FAMILIES.isEmpty() || time % 20 != 0) return;
        for (UUID id : List.copyOf(FAMILIES.keySet())) {
            List<Child> family = FAMILIES.get(id);
            if (family != null && !family.isEmpty()) secondOf(id, List.copyOf(family), event.server());
        }
    }

    /** One second of this family's life at once (for tests). */
    public static void second(LivingEntity parent) {
        List<Child> family = FAMILIES.get(parent.getUUID());
        if (family != null && parent.level() instanceof ServerLevel sl) secondOf(parent.getUUID(), List.copyOf(family), sl.getServer());
    }

    /** The shots, spells and fists of a child are as strong as it is. (What it strikes with by its attributes is so already.) */
    @SubscribeEvent
    public static void onOffspringHurt(LivingHurtEvent event) {
        if (BODIES.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        Entity from = event.getSource().getEntity();
        Child by = get(from);
        if (by != null && !by.asItIs) {
            boolean spell = Spells.isSpellHit(event.getEntity());
            boolean fist = !spell && event.getSource().getDirectEntity() == from && ((LivingEntity) from).getAttribute(Attributes.ATTACK_DAMAGE) != null;
            if (!fist) event.setAmount(event.getAmount() * by.strength() * (spell ? 1 : by.kind.damage));
        }
        Child struck = get(event.getEntity());
        if (struck != null) run(() -> struck.kind.onStruck.run(struck, from instanceof LivingEntity living ? living : null, sl));
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onOffspringDeath(LivingDeathEvent event) {
        if (FAMILIES.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        LivingEntity dead = event.getEntity();
        Child child = get(dead);
        if (child != null) {
            LivingEntity by = event.getSource().getEntity() instanceof LivingEntity living ? living : null;
            forget(child);
            run(() -> child.kind.onFall.run(child, by, sl));
        }
        List<Child> family = FAMILIES.get(dead.getUUID());
        if (family == null) return;
        for (Child one : List.copyOf(family)) {
            remember(one);
            if (one.kept) vanish(one);
            else letGo(one);
        }
        save(dead);
    }

    @SubscribeEvent
    public static void onOffspringDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().contains(TAG)) event.getDrops().clear();
    }

    @SubscribeEvent
    public static void onOffspringExperience(LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().contains(TAG)) event.setDroppedExperience(0);
    }

    /** One that comes back with its chunk, and nobody waits for it: it has another body by now, or its parent is gone. True: it does not. */
    @SubscribeEvent
    public static boolean onOffspringJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !event.loadedFromDisk() || !event.getEntity().getPersistentData().contains(TAG)) return false;
        return !BODIES.containsKey(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onOffspringLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) load(player);
    }

    @SubscribeEvent
    public static void onOffspringLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player);
    }

    @SubscribeEvent
    public static void onOffspringServerStops(ServerStoppingEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) leave(player);
        FAMILIES.clear();
        BODIES.clear();
        DYING.clear();
        time = 0;
    }
}
