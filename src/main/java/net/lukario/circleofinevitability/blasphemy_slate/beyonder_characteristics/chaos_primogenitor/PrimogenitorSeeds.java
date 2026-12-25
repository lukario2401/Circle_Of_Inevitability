package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Resonance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Chaos Primogenitor: the seeds, and what grows out of them. In an enemy a seed (status/Implanted) is a leaf behind the ear, then a
 * sprout that weighs it down, then a fruit that moves, and five seconds later a child stands beside it. It is fed by the fight: every
 * 10 damage its host deals or takes is a second. Milk, a cleanse and fire end it. In a friend it is a second heart, in a tree it
 * listens, in the ground it becomes a nest. What it does by what it is sown in is the list SOILS: one entry adds one more.
 */
final class PrimogenitorSeeds implements PrimogenitorPart {

    // =========================
    // Numbers
    // =========================

    /** How many they can have out in bodies (enemies and friends together), by Sequence (0 to 6). As many trees and as many nests besides. */
    private static final int[] ROOM = {24, 16, 10, 8, 6, 4, 3};

    /** A sprout after so long, ripe so long after that, born so long after that. */
    static final int SPROUT = 120, RIPE = 240, BORN = 100;
    static final float BORN_DAMAGE = 8;
    /** How much slower and weaker a sprout makes its host, and a ripe one. */
    static final float SPROUT_SAPS = 0.1f, RIPE_SAPS = 0.2f;
    /** Every point of damage its host deals or takes is worth so many ticks. On the owner's ground everything grows so much faster. */
    static final double FED = 2, GROUND_GROWS = 2;
    /** So much fire kills one that is not ripe. */
    static final float BURNS_AT = 6;
    /** From a dead host a seed goes this far. */
    static final double LEAPS = 8;
    /** What a birth gives back when there is no room for one more child. */
    static final int EMPTY_FRUIT = 20;

    /** From which Sequence on a seed takes root in a body of this kind. What was only summoned counts as made. */
    private static final Map<BodyKind, Integer> ROOTS_IN = Map.of(BodyKind.LIVING, ChaosPrimogenitor.SOWER, BodyKind.UNDEAD, ChaosPrimogenitor.MADAME,
            BodyKind.CONSTRUCT, ChaosPrimogenitor.SUPREME, BodyKind.SPIRIT, ChaosPrimogenitor.SUPREME);

    /** A second heart: how long it lasts, when it is ripe, and what it heals how often. */
    static final int HEART_LASTS = 3600, HEART_RIPE = SPROUT + RIPE, HEART_BEATS = 40;
    static final float HEART_HEALS = 1;

    /** A tree listens for so long, this far, and asks who is there every so often. */
    static final int TREE_LASTS = 12000, TREE_ASKS = 40;
    static final double TREE_HEARS = 16;

    static final int NEST_GROWS = 600, NEST_SHOWN = 40;

    private static final String SAPPED = "chaos_primogenitor_seed";
    private static final Identifier SLOWED = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "chaos_primogenitor_seed");
    private static final Identifier NEST = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "primogenitor_nest");

    // =========================
    // What it does by what it is sown in
    // =========================

    /** Where one is thrown: a body, or (host null) a block. 'at' is where it lands. */
    record Sown(LivingEntity owner, ServerLevel sl, @Nullable LivingEntity host, BlockPos block, Vec3 at) {
        BlockState state() { return sl.getBlockState(block); }
    }

    /** One soil: when it is this one, why nothing can grow there now ("" when it can), and what does. The first that fits counts. */
    record Soil(String id, Predicate<Sown> fits, Function<Sown, String> lacks, Consumer<Sown> grows) {}

    static final List<Soil> SOILS = new ArrayList<>(List.of(
            new Soil("friend", sown -> sown.host != null && Spells.isFriend(sown.owner, sown.host), PrimogenitorSeeds::heartLacks, PrimogenitorSeeds::growHeart),
            new Soil("enemy", sown -> sown.host != null, sown -> lacks(sown.owner, sown.host), sown -> plant(sown.owner, sown.host)),
            new Soil("tree", sown -> isTree(sown.state()), sown -> "", PrimogenitorSeeds::growEars),
            new Soil("ground", sown -> sown.state().isFaceSturdy(sown.sl, sown.block, Direction.UP), PrimogenitorSeeds::groundLacks, PrimogenitorSeeds::growNest)));

    static @Nullable Soil soilOf(Sown sown) {
        for (Soil soil : SOILS) if (soil.fits.test(sown)) return soil;
        return null;
    }

    // =========================
    // In an enemy
    // =========================

    private static final Implanted.Kind SEED = Implanted.kind("chaos_primogenitor_seed").grows(SPROUT, RIPE).lasts(12000)
            .onEnd(PrimogenitorSeeds::ended).register();

    /** What Implanted does not know of one. */
    private static final class Growing {
        /** Ticks it has grown, those it was fed and has not grown yet, and since when it is ripe. */
        double grown, fed, ripe;
        float burnt;
        boolean onGround;
    }

    private static final Map<Implanted, Growing> SEEDS = new IdentityHashMap<>();

    @Override public void setUp() {
        Implanted.pace(PrimogenitorSeeds::pace);
    }

    /** Asked once a tick: how much it grows in it. */
    private static double pace(Implanted one) {
        Growing growing = one.kind() == SEED ? SEEDS.get(one) : null;
        if (growing == null) return 1;
        double by = (growing.onGround ? GROUND_GROWS : 1) + growing.fed;
        growing.fed = 0;
        growing.grown += by;
        if (one.isRipe()) growing.ripe += by;
        return by;
    }

    /** Plants a seed that grows into a child; null if nothing takes root there now. Free of any price: the cast pays. */
    static @Nullable Implanted plant(LivingEntity owner, LivingEntity host) {
        if (!lacks(owner, host).isEmpty()) return null;
        Implanted one = Implanted.plant(owner, host, SEED);
        if (one == null) return null;
        SEEDS.put(one, new Growing());
        second(one, SEEDS.get(one));
        return one;
    }

    /** Why no seed of theirs takes root in it now, or "". */
    static String lacks(LivingEntity owner, LivingEntity host) {
        if (out(owner) >= room(owner)) return "You have as many seeds out as you can.";
        if (carries(host)) return "Something grows in it already.";
        if (!rootsIn(owner, host)) return "Nothing takes root in it. There is no life in it to live on.";
        return Implanted.canPlant(owner, host, SEED) ? "" : "No seed takes root in it.";
    }

    static boolean rootsIn(LivingEntity owner, LivingEntity host) {
        BodyKind kind = BodyKind.of(host);
        if (kind == BodyKind.LIVING && Marionette.isSummoned(host)) kind = BodyKind.CONSTRUCT;
        return ChaosPrimogenitor.sequenceOf(owner) <= ROOTS_IN.get(kind);
    }

    /** Somebody's seed is in it, or a second heart: there is no place for another. */
    static boolean carries(LivingEntity host) {
        return Implanted.find(host, null, SEED) != null || HEARTS.containsKey(host.getUUID());
    }

    static boolean hasSeed(LivingEntity host, LivingEntity owner) { return Implanted.find(host, owner, SEED) != null; }

    /** Every seed of theirs that is in an enemy. */
    static List<Implanted> of(LivingEntity owner) {
        if (SEEDS.isEmpty()) return List.of();
        return Implanted.of(owner).stream().filter(one -> one.kind() == SEED).toList();
    }

    /** How many they can have out at this Sequence. */
    static int room(LivingEntity owner) {
        return ChaosPrimogenitor.isPrimogenitor(owner, ChaosPrimogenitor.SOWER) ? ROOM[Math.min(ROOM.length - 1, ChaosPrimogenitor.sequenceOf(owner))] : 0;
    }

    /** How many bodies carry something of theirs. */
    static int out(LivingEntity owner) {
        return of(owner).size() + (int) HEARTS.values().stream().filter(heart -> isSame(heart.owner, owner)).count();
    }

    /** Seconds until this one is born, if nobody feeds it. */
    static int secondsLeft(Implanted one) {
        Growing growing = SEEDS.get(one);
        if (growing == null) return 0;
        double left = one.isRipe() ? BORN - growing.ripe : SPROUT + RIPE + BORN - growing.grown;
        return (int) Math.ceil(Math.max(0, left) / (growing.onGround ? GROUND_GROWS : 1) / 20);
    }

    /** Once a second: what everybody sees, and what it does to its host. */
    private static void second(Implanted one, Growing growing) {
        LivingEntity host = one.host();
        if (!host.isAlive() || host.isRemoved() || !(host.level() instanceof ServerLevel sl)) return;
        if (room(one.owner()) == 0) {
            one.remove();
            return;
        }
        growing.onGround = one.owner().level() == sl && PrimogenitorLands.isGround(one.owner(), host.position());
        PrimogenitorFx.carries(host, sl, one.stage().ordinal());
        if (!one.isLiving()) return;
        float saps = one.isRipe() ? RIPE_SAPS : SPROUT_SAPS;
        Enfeebled.apply(host, SAPPED, saps, 30);
        var speed = host.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(SLOWED, -saps, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void ended(Implanted one, Implanted.End how) {
        SEEDS.remove(one);
        LivingEntity host = one.host();
        Enfeebled.remove(host, SAPPED);
        var speed = host.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOWED);
        if ((how == Implanted.End.CLEANSED || how == Implanted.End.WITHERED) && host.level() instanceof ServerLevel sl) PrimogenitorFx.seedDies(host, sl);
    }

    /** The fight feeds it, and fire kills it. */
    @Override public void damaged(LivingDamageEvent event) {
        if (SEEDS.isEmpty() || event.getAmount() <= 0) return;
        LivingEntity struck = event.getEntity();
        float damage = Math.min(event.getAmount(), struck.getHealth());
        Implanted inside = Implanted.find(struck, null, SEED);
        if (inside != null) {
            feed(inside, damage);
            if (event.getSource().is(DamageTypeTags.IS_FIRE)) burn(inside, damage);
        }
        if (event.getSource().getEntity() instanceof LivingEntity by && by != struck && Implanted.find(by, null, SEED) instanceof Implanted its) feed(its, damage);
    }

    private static void feed(Implanted one, float damage) {
        Growing growing = SEEDS.get(one);
        if (growing != null) growing.fed += damage * FED;
    }

    private static void burn(Implanted one, float damage) {
        Growing growing = SEEDS.get(one);
        if (growing == null || one.isRipe()) return;
        growing.burnt += damage;
        if (growing.burnt < BURNS_AT || !(one.host().level() instanceof ServerLevel sl)) return;
        PrimogenitorFx.seedDies(one.host(), sl);
        one.remove();
    }

    // =========================
    // Being born
    // =========================

    /** The fruit opens: a child, a nest, and a wound for the host if it still lives. */
    static void open(Implanted one, ServerLevel sl) {
        LivingEntity owner = one.owner(), host = one.host();
        boolean dead = !host.isAlive();
        one.remove();
        Vec3 way = Vec3.directionFromRotation(0, host.getRandom().nextFloat() * 360);
        Vec3 beside = dead ? null : Spells.freeSpotNear(host, sl, host.position(), way, host.getBbWidth() / 2 + 1);
        Vec3 at = beside == null ? host.position() : beside;
        Mob child = PrimogenitorChildren.born(owner, host, sl, at);
        dropNest(sl, at);
        if (child == null) {
            PrimogenitorLife.give(owner, EMPTY_FRUIT);
            Spells.tell(owner, Component.literal("There is no room for another child. Its life is yours."));
        }
        if (!dead) ChaosPrimogenitor.strike(owner, host, BORN_DAMAGE * ChaosPrimogenitor.might(owner, ChaosPrimogenitor.SOWER));
    }

    /** The host dies: a sprout is born out of the body, a seed looks for somebody else. */
    private static void hostDies(LivingEntity host, ServerLevel sl) {
        Implanted one = Implanted.find(host, null, SEED);
        if (one == null || !one.owner().isAlive()) return;
        if (one.isLiving()) {
            open(one, sl);
            return;
        }
        LivingEntity owner = one.owner();
        Growing before = SEEDS.get(one);
        one.remove();
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(owner, sl, host.position(), LEAPS));
        near.removeIf(next -> next == host || !lacks(owner, next).isEmpty());
        LivingEntity next = Spells.nearest(near, host.position());
        Implanted leapt = next == null ? null : plant(owner, next);
        if (leapt == null) return;
        if (before != null) SEEDS.get(leapt).fed = before.grown + before.fed;
        PrimogenitorFx.seedLeaps(host.getBoundingBox().getCenter(), next, sl);
    }

    /** A nest falls there as an item. */
    static void dropNest(ServerLevel sl, Vec3 at) {
        Item nest = BuiltInRegistries.ITEM.getOptional(NEST).orElse(null);
        if (nest == null) return;
        ItemEntity item = new ItemEntity(sl, at.x, at.y + 0.3, at.z, new ItemStack(nest));
        item.setDefaultPickUpDelay();
        sl.addFreshEntity(item);
    }

    // =========================
    // In a friend: a second heart
    // =========================

    static final class Heart {
        LivingEntity owner;
        final LivingEntity host;
        double grown;
        int left = HEART_LASTS;

        Heart(LivingEntity owner, LivingEntity host) {
            this.owner = owner;
            this.host = host;
        }

        boolean isRipe() { return grown >= HEART_RIPE; }
    }

    private static final Map<UUID, Heart> HEARTS = new HashMap<>();

    /** Every second heart they have given. */
    static List<Heart> hearts(LivingEntity owner) { return HEARTS.values().stream().filter(heart -> isSame(heart.owner, owner)).toList(); }

    static @Nullable Heart heartOf(LivingEntity one) { return HEARTS.get(one.getUUID()); }

    private static String heartLacks(Sown sown) {
        if (out(sown.owner) >= room(sown.owner)) return "You have as many seeds out as you can.";
        return carries(sown.host) ? "Something grows in them already." : "";
    }

    private static void growHeart(Sown sown) { giveHeart(sown.owner, sown.host, sown.sl); }

    static void giveHeart(LivingEntity owner, LivingEntity one, ServerLevel sl) {
        HEARTS.put(one.getUUID(), new Heart(owner, one));
        PrimogenitorFx.secondHeart(one, sl, false);
    }

    private static void beat(Heart heart) {
        LivingEntity one = heart.host;
        heart.owner = now(heart.owner);
        if (one.isRemoved() || !one.isAlive() || (heart.left -= HEART_BEATS) <= 0 || room(heart.owner) == 0) {
            HEARTS.remove(one.getUUID());
            return;
        }
        if (!(one.level() instanceof ServerLevel sl)) return;
        boolean before = heart.isRipe();
        heart.grown += HEART_BEATS * (PrimogenitorLands.isGround(heart.owner, one.position()) && heart.owner.level() == sl ? GROUND_GROWS : 1);
        Support.heal(heart.owner, one, HEART_HEALS);
        PrimogenitorFx.secondHeart(one, sl, heart.isRipe());
        if (!before && heart.isRipe()) Spells.tell(one, Component.literal("Your second heart is ripe. It will take one killing blow for you."));
    }

    /** A ripe one takes the killing blow. */
    @Override public boolean dying(LivingDeathEvent event) {
        LivingEntity one = event.getEntity();
        Heart heart = HEARTS.get(one.getUUID());
        if (heart == null || !heart.isRipe() || !(one.level() instanceof ServerLevel sl)) return false;
        if (!DeathSaves.allowed(one, event.getSource(), false) || !DeathSaves.spend(one)) return false;
        HEARTS.remove(one.getUUID());
        DeathSaves.undoBlow(one);
        DeathSaves.grace(one, DeathSaves.GRACE);
        PrimogenitorFx.heartTakes(one, sl);
        Spells.tell(one, Component.literal("Your second heart has stopped instead of you."));
        return true;
    }

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        HEARTS.remove(dead.getUUID());
        if (!SEEDS.isEmpty() && dead.level() instanceof ServerLevel sl) hostDies(dead, sl);
    }

    // =========================
    // In a tree: ears
    // =========================

    /** A tree that listens for them. */
    static final class Ears {
        LivingEntity owner;
        final ServerLevel sl;
        final BlockPos pos;
        int left = TREE_LASTS;
        Set<UUID> heard = new HashSet<>();

        Ears(LivingEntity owner, ServerLevel sl, BlockPos pos) {
            this.owner = owner;
            this.sl = sl;
            this.pos = pos.immutable();
        }
    }

    private static final List<Ears> TREES = new ArrayList<>();

    static boolean isTree(BlockState state) { return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES); }

    /** The trees that listen for them, the oldest first. */
    static List<Ears> ears(LivingEntity owner) { return TREES.stream().filter(tree -> isSame(tree.owner, owner)).toList(); }

    /** Where in this world they are: Merge with Wood reaches them from anywhere. */
    static List<BlockPos> trees(LivingEntity owner, ServerLevel sl) { return ears(owner).stream().filter(tree -> tree.sl == sl).map(tree -> tree.pos).toList(); }

    /** One more: the oldest falls silent when there are too many. A tree that listens already only does so longer. */
    private static void growEars(Sown sown) {
        TREES.removeIf(tree -> isSame(tree.owner, sown.owner) && tree.sl == sown.sl && tree.pos.equals(sown.block));
        List<Ears> mine = ears(sown.owner);
        if (!mine.isEmpty() && mine.size() >= room(sown.owner)) TREES.remove(mine.getFirst());
        Ears tree = new Ears(sown.owner, sown.sl, sown.block);
        TREES.add(tree);
        PrimogenitorFx.treeListens(tree.sl, tree.pos);
    }

    private static void listen(Ears tree) {
        if (!tree.sl.isLoaded(tree.pos)) return;
        tree.owner = now(tree.owner);
        if (!isTree(tree.sl.getBlockState(tree.pos))) {
            TREES.remove(tree);
            return;
        }
        if (tree.left % SHOWN < TREE_ASKS) PrimogenitorFx.treeListens(tree.sl, tree.pos);
        Vec3 at = Vec3.atCenterOf(tree.pos);
        Set<UUID> here = new HashSet<>();
        List<LivingEntity> fresh = new ArrayList<>();
        for (LivingEntity one : tree.sl.getEntitiesOfClass(LivingEntity.class, new AABB(tree.pos).inflate(TREE_HEARS), one -> isWorthTelling(tree.owner, one))) {
            if (one.distanceToSqr(at) > TREE_HEARS * TREE_HEARS) continue;
            here.add(one.getUUID());
            if (!tree.heard.contains(one.getUUID())) fresh.add(one);
        }
        tree.heard = here;
        if (fresh.isEmpty() || !(tree.owner instanceof ServerPlayer owner)) return;
        PrimogenitorFx.treeHears(owner, tree.sl, tree.pos, fresh.getFirst());
        String others = fresh.size() == 1 ? "" : " and " + (fresh.size() - 1) + " more";
        Spells.tell(owner, Component.literal("Your tree at " + tree.pos.toShortString() + " hears " + fresh.getFirst().getName().getString() + others + "."));
    }

    /** People, monsters and Beyonders: not every sheep. */
    private static boolean isWorthTelling(LivingEntity owner, LivingEntity one) {
        return (one instanceof Player || one instanceof Enemy || Beyonders.isBeyonder(one)) && !Offspring.isOffspring(one) && Spells.isEnemy(owner, one);
    }

    private static final int SHOWN = 100;

    // =========================
    // In the ground: a nest
    // =========================

    static final class Nest {
        LivingEntity owner;
        final ServerLevel sl;
        final Vec3 at;
        final UUID id = UUID.randomUUID();
        double grown;

        Nest(LivingEntity owner, ServerLevel sl, Vec3 at) {
            this.owner = owner;
            this.sl = sl;
            this.at = at;
        }
    }

    private static final List<Nest> NESTS = new ArrayList<>();

    static List<Nest> nests(LivingEntity owner) { return NESTS.stream().filter(nest -> isSame(nest.owner, owner)).toList(); }

    private static String groundLacks(Sown sown) {
        return nests(sown.owner).size() >= room(sown.owner) ? "You have as many nests in the ground as you can." : "";
    }

    private static void growNest(Sown sown) {
        Nest nest = new Nest(sown.owner, sown.sl, sown.at);
        NESTS.add(nest);
        PrimogenitorFx.nest(nest.sl, nest.at, 0, nest.id);
    }

    private static void grow(Nest nest) {
        nest.owner = now(nest.owner);
        nest.grown += NEST_SHOWN * (nest.owner.level() == nest.sl && PrimogenitorLands.isGround(nest.owner, nest.at) ? GROUND_GROWS : 1);
        if (!nest.sl.isLoaded(BlockPos.containing(nest.at))) return;
        if (nest.grown < NEST_GROWS) {
            PrimogenitorFx.nest(nest.sl, nest.at, (float) (nest.grown / NEST_GROWS), nest.id);
            return;
        }
        NESTS.remove(nest);
        PrimogenitorFx.nestReady(nest.sl, nest.at, nest.id);
        dropNest(nest.sl, nest.at);
    }

    // =========================
    // Time
    // =========================

    @Override public void serverTick(long time) {
        if (!SEEDS.isEmpty()) for (Map.Entry<Implanted, Growing> entry : List.copyOf(SEEDS.entrySet())) tickSeed(entry.getKey(), entry.getValue(), time);
        if (!HEARTS.isEmpty() && time % HEART_BEATS == 0) List.copyOf(HEARTS.values()).forEach(PrimogenitorSeeds::beat);
        if (!NESTS.isEmpty() && time % NEST_SHOWN == 0) List.copyOf(NESTS).forEach(PrimogenitorSeeds::grow);
        if (!TREES.isEmpty() && time % TREE_ASKS == 0) for (Ears tree : List.copyOf(TREES)) {
            if ((tree.left -= TREE_ASKS) <= 0) TREES.remove(tree);
            else listen(tree);
        }
    }

    private static void tickSeed(Implanted one, Growing growing, long time) {
        if (one.isOver()) {
            SEEDS.remove(one);
            return;
        }
        LivingEntity host = one.host();
        if (!host.isAlive() || host.isRemoved() || !(host.level() instanceof ServerLevel sl)) return;
        if (one.isRipe() && host instanceof Player && host.isSprinting()) host.setSprinting(false);
        if (time % 20 == 0) second(one, growing);
        if (!one.isOver() && growing.ripe >= BORN && one.owner().isAlive()) open(one, sl);
    }

    /** For tests, which have no clock: so many ticks of this seed's life at once. */
    static void pass(Implanted one, int ticks) {
        Growing growing = SEEDS.get(one);
        if (growing == null) return;
        growing.fed += ticks;
    }

    /** Their body now: they may have died and come back since. */
    private static LivingEntity now(LivingEntity owner) {
        if (!owner.isRemoved() || !(owner.level() instanceof ServerLevel sl)) return owner;
        LivingEntity body = Resonance.find(sl.getServer(), owner.getUUID());
        return body == null ? owner : body;
    }

    private static boolean isSame(LivingEntity one, LivingEntity other) { return one.getUUID().equals(other.getUUID()); }

    @Override public void leaves(ServerPlayer player) {
        HEARTS.values().removeIf(heart -> isSame(heart.owner, player) || isSame(heart.host, player));
        TREES.removeIf(tree -> isSame(tree.owner, player));
        NESTS.removeIf(nest -> isSame(nest.owner, player));
    }

    @Override public void stops() {
        SEEDS.clear();
        HEARTS.clear();
        TREES.clear();
        NESTS.clear();
    }
}
