package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Scenery;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

/**
 * Paramita (key 6, from Sequence 4) of the Chaos Primogenitor Pathway: the wilderness they carry with them. Unfolded, everybody inside sees
 * another land (combat/Scenery, no block is touched) and the world outside is shut out (combat/Seclusion): nobody sees or reaches in, and
 * whoever wants out walks to the edge. Enemies near who carry a seed or a curse of theirs are pulled in. It is their own ground
 * (PrimogenitorLands). What it does by itself depends on where it is unfolded: KINDS. Folded, by hand or when its time is up, everybody in
 * it stands where they were. Rules and numbers: docs/pathways/chaos_primogenitor/CHAOS_PRIMOGENITOR.md.
 */
final class PrimogenitorParamita implements PrimogenitorPart {

    static final double RADIUS = 32, WIDE = 48, PULL = 48;
    static final int TICKS = 800, LONG = 1800;
    /** From Sequence 1 the root holds: larger and longer. */
    static final int ROOTED_FROM = ChaosPrimogenitor.VALLEY_GOD;
    /** It pulls from so far beyond its own edge at least. */
    private static final double BEYOND = 16;
    /** Pulled in, they stand this far from the caster (blocks). */
    private static final double PULLED_TO = 6, ROOM = 5;
    private static final int SOFT_LANDING = 60;
    static final String NAME = "chaos_primogenitor_paramita";
    private static final int TIMER_COLOUR = 0xD9EE7A;

    // The Wilderness
    static final int DEAD_EVERY = 100, DEAD_EACH = 2, MOST_DEAD = 8, KNIGHT_WITH = 3;
    static final float DEAD_HEALTH = 24, DEAD_DAMAGE = 5, KNIGHT_HEALTH = 100, KNIGHT_DAMAGE = 12;
    // The Orchard
    static final int EGG_EVERY = 80, EGG_FALLS = 16, MOST_BEASTS = 8;
    static final float BEAST_HEALTH = 16, BEAST_DAMAGE = 4, BEAST_SIZE = 0.75f, ORCHARD_HEALS = 1;
    // The Underworld
    static final int GETS_UP_AFTER = 15, MOST_RISEN = 12;
    // The Black Lake
    static final double WADES = -0.4, STILL = 0.4;
    static final int STILL_TICKS = 40, SINKS = 12, UNDER = 30, LET_BE = 80;
    static final float DRAGGED = 12;
    private static final Identifier WADING = Physique.id("chaos_primogenitor_black_lake");
    // The Eyrie
    static final int FEATHERS = 3;
    static final float FEATHER = 4;

    // =========================
    // The five kinds
    // =========================

    @FunctionalInterface
    interface Does {
        void on(Land land, List<LivingEntity> foes);
    }

    /**
     * One kind. where: is it this one there (the first of the list that says yes). every, does: what it does by itself, every so many ticks.
     * raises: whoever dies in it gets up on their side. starves: enemies cannot heal. To add a kind: one block, its biome (the sky and the
     * tint) in data/circle_of_inevitability/worldgen/biome, and its looks in PrimogenitorFxHigher.
     */
    record Kind(String id, String name, String says, BiPredicate<ServerLevel, BlockPos> where, Scenery.Look look, int every, Does does, boolean raises, boolean starves) {}

    static final Kind UNDERWORLD = new Kind("underworld", "The Underworld", "Whoever dies here gets up on your side.", PrimogenitorParamita::isUnderground,
            Scenery.look().ground(Blocks.SOUL_SOIL, Blocks.BLACKSTONE, Blocks.SOUL_SOIL).stone(Blocks.BLACKSTONE, Blocks.DEEPSLATE, Blocks.BASALT)
                    .wood(Blocks.CRIMSON_STEM).leaves(Blocks.NETHER_WART_BLOCK).plants(Blocks.CRIMSON_ROOTS, Blocks.AIR).grows(0.03f, Blocks.CRIMSON_ROOTS)
                    .biome("circle_of_inevitability:paramita_underworld").fog(0x1A0E12, 14, 52),
            20, (land, foes) -> {}, true, true);
    static final Kind BLACK_LAKE = new Kind("black_lake", "The Black Lake", "Whoever stands still is dragged under.", PrimogenitorParamita::isShore,
            Scenery.look().ground(Blocks.COAL_BLOCK, Blocks.BLACKSTONE, Blocks.DEEPSLATE).stone(Blocks.BLACKSTONE, Blocks.DEEPSLATE)
                    .wood(Blocks.DARK_OAK_LOG).leaves(Blocks.DARK_OAK_LEAVES).plants(Blocks.DEAD_BUSH, Blocks.AIR, Blocks.AIR)
                    .biome("circle_of_inevitability:paramita_black_lake").fog(0x0B1114, 12, 52),
            10, PrimogenitorParamita::lake, false, false);
    static final Kind EYRIE = new Kind("eyrie", "The Eyrie", "You and your friends fly, and feathers fall on your enemies.", PrimogenitorParamita::isHigh,
            Scenery.look().ground(Blocks.SNOW_BLOCK, Blocks.CALCITE, Blocks.SNOW_BLOCK).stone(Blocks.CALCITE, Blocks.DIORITE)
                    .wood(Blocks.SPRUCE_LOG).leaves(Blocks.SPRUCE_LEAVES).plants(Blocks.AIR)
                    .biome("circle_of_inevitability:paramita_eyrie").fog(0xDCE6EE, 24, 64),
            20, PrimogenitorParamita::eyrie, false, false);
    static final Kind ORCHARD = new Kind("orchard", "The Orchard", "Eggs hang in the trees, and your friends heal.", PrimogenitorParamita::isWooded,
            Scenery.look().ground(Blocks.MOSS_BLOCK, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK).stone(Blocks.MOSSY_COBBLESTONE)
                    .wood(Blocks.OAK_LOG).leaves(Blocks.FLOWERING_AZALEA_LEAVES, Blocks.AZALEA_LEAVES).plants(Blocks.OXEYE_DAISY, Blocks.SHORT_GRASS, Blocks.WHITE_TULIP)
                    .grows(0.05f, Blocks.OXEYE_DAISY, Blocks.SHORT_GRASS)
                    .biome("circle_of_inevitability:paramita_orchard").fog(0xE3EDB4, 24, 64),
            20, PrimogenitorParamita::orchard, false, false);
    static final Kind WILDERNESS = new Kind("wilderness", "The Wilderness", "The dead of an old battle get up.", (sl, at) -> true,
            Scenery.look().ground(Blocks.CALCITE, Blocks.DIORITE, Blocks.CALCITE, Blocks.PALE_MOSS_BLOCK).stone(Blocks.TUFF, Blocks.CALCITE)
                    .wood(Blocks.BONE_BLOCK).leaves(Blocks.PALE_OAK_LEAVES).plants(Blocks.DEAD_BUSH, Blocks.AIR, Blocks.AIR).grows(0.015f, Blocks.DEAD_BUSH)
                    .biome("circle_of_inevitability:paramita_wilderness").fog(0xC9C5BC, 18, 60),
            20, PrimogenitorParamita::wilderness, false, false);

    /** Asked from the first to the last: the last one takes whatever is left. */
    static final List<Kind> KINDS = new ArrayList<>(List.of(UNDERWORLD, BLACK_LAKE, EYRIE, ORCHARD, WILDERNESS));

    static Kind kindAt(ServerLevel sl, BlockPos at) {
        for (Kind kind : KINDS) if (kind.where.test(sl, at)) return kind;
        return WILDERNESS;
    }

    /** The Nether, or a cave: no sky, and more than 8 blocks of the world above. */
    private static boolean isUnderground(ServerLevel sl, BlockPos at) {
        return sl.getBiome(at).is(BiomeTags.IS_NETHER) || !sl.canSeeSky(at) && at.getY() < sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 8;
    }

    private static boolean isShore(ServerLevel sl, BlockPos at) {
        Holder<Biome> biome = sl.getBiome(at);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)) return true;
        int wet = 0, looked = 0;
        for (int around = 0; around < 360; around += 45) for (int far = 5; far <= 10; far += 5, looked++) {
            Vec3 there = Spells.spotAround(Vec3.atCenterOf(at), around, far);
            int x = Mth.floor(there.x), z = Mth.floor(there.z);
            if (sl.getFluidState(new BlockPos(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z)).is(FluidTags.WATER)) wet++;
        }
        return wet * 3 >= looked;
    }

    private static boolean isHigh(ServerLevel sl, BlockPos at) {
        Holder<Biome> biome = sl.getBiome(at);
        return biome.is(BiomeTags.IS_END) || biome.is(BiomeTags.IS_MOUNTAIN) || biome.value().getBaseTemperature() < 0.15f;
    }

    private static boolean isWooded(ServerLevel sl, BlockPos at) {
        Holder<Biome> biome = sl.getBiome(at);
        return biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_TAIGA) || biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP);
    }

    // =========================
    // One that is unfolded
    // =========================

    static final class Land {
        final LivingEntity owner;
        final ServerLevel sl;
        final Vec3 at;
        final double radius;
        final Kind kind;
        final long since, until;
        /** Where each of those inside was before: they are back there when it folds. */
        final Map<UUID, Vec3> before = new HashMap<>();
        /** Whatever got up or hatched here. */
        final List<Mob> own = new ArrayList<>();
        final Set<UUID> flying = new HashSet<>();
        final Set<LivingEntity> wading = new HashSet<>();
        final Map<UUID, Stands> stands = new HashMap<>();
        int pairs;
        boolean knight;

        Land(LivingEntity owner, ServerLevel sl, Vec3 at, double radius, Kind kind, int ticks) {
            this.owner = owner;
            this.sl = sl;
            this.at = at;
            this.radius = radius;
            this.kind = kind;
            this.since = sl.getGameTime();
            this.until = since + ticks;
        }

        int age() { return (int) (sl.getGameTime() - since); }
        int ticksLeft() { return (int) Math.max(1, until - sl.getGameTime()); }

        boolean covers(Vec3 spot) {
            double x = spot.x - at.x, z = spot.z - at.z;
            return x * x + z * z <= radius * radius && Math.abs(spot.y - at.y) <= radius;
        }

        int standing() {
            own.removeIf(one -> !one.isAlive() || one.isRemoved());
            return own.size();
        }
    }

    private record Stands(Vec3 at, long since) {}

    /** One for each owner. */
    private static final Map<UUID, Land> LANDS = new HashMap<>();
    /** Whom it pulls in: (owner, enemy). */
    private static final List<BiPredicate<LivingEntity, LivingEntity>> PULLS = new ArrayList<>();

    /** Something else of theirs on an enemy that pulls it in: once, in setUp. */
    static void addPull(BiPredicate<LivingEntity, LivingEntity> rule) { PULLS.add(rule); }

    @Override public void setUp() {
        PrimogenitorLands.addGround(PrimogenitorParamita::covers);
        addPull((owner, one) -> PrimogenitorSeeds.hasSeed(one, owner));
        addPull((owner, one) -> PrimogenitorCurses.laidOn(one).stream().anyMatch(laid -> laid.by().getUUID().equals(owner.getUUID())));
        addPull((owner, one) -> PrimogenitorBanshee.cursedBy(one) instanceof LivingEntity by && by.getUUID().equals(owner.getUUID()));
    }

    static AbilityWheel.Result paramita(ServerPlayer player, ServerLevel sl) {
        if (isUnfolded(player)) {
            fold(player);
            return AbilityWheel.Result.FREE;
        }
        unfold(player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Is one of theirs unfolded? */
    static boolean isUnfolded(LivingEntity owner) { return LANDS.containsKey(owner.getUUID()); }

    static @Nullable Land of(LivingEntity owner) { return LANDS.get(owner.getUUID()); }

    /** Is that spot, in the world they are in, inside a Paramita of theirs? */
    static boolean covers(LivingEntity owner, Vec3 at) {
        Land land = LANDS.isEmpty() ? null : LANDS.get(owner.getUUID());
        return land != null && land.sl == owner.level() && land.covers(at);
    }

    /** Paramita, for anyone. What it is like: the place says it for a player, a mob always has the Wilderness. */
    static void unfold(LivingEntity caster, ServerLevel sl) {
        unfold(caster, sl, caster instanceof Player ? kindAt(sl, caster.blockPosition()) : WILDERNESS);
    }

    static void unfold(LivingEntity caster, ServerLevel sl, Kind kind) {
        fold(caster);
        boolean rooted = ChaosPrimogenitor.sequenceOf(caster) <= ROOTED_FROM;
        Land land = new Land(caster, sl, caster.position(), rooted ? WIDE : RADIUS, kind, rooted ? LONG : TICKS);
        LANDS.put(caster.getUUID(), land);
        PrimogenitorFxHigher.unfolds(caster, sl, land.at, land.radius, kind.id);
        pull(land);
        for (LivingEntity one : inside(land)) land.before.putIfAbsent(one.getUUID(), one.position());
        int ticks = land.ticksLeft() + 20;                                          // folding closes both
        Scenery.at(kind.look, land.at, land.radius).lasts(ticks).open(caster, sl, NAME);
        Seclusion.at(land.at, land.radius).lasts(ticks).open(caster, sl, NAME);
        if (caster instanceof Player player) {
            HudTimer.show(player, NAME, kind.name, land.ticksLeft(), TIMER_COLOUR);
            Spells.tell(player, Component.literal(kind.name + ". " + kind.says));
        }
    }

    /** Enemies outside it who carry something of theirs stand before the caster. */
    private static void pull(Land land) {
        double reach = Math.max(PULL, land.radius + BEYOND);
        for (LivingEntity one : Spells.enemiesAround(land.owner, land.sl, land.at, reach)) {
            if (land.covers(one.position()) || !isTheirs(land.owner, one) || Spells.cannotBeMoved(one) || Teleport.isStopped(one)) continue;
            Vec3 spot = roomFor(one, land.sl, Spells.spotAround(land.at, land.sl.getRandom().nextFloat() * 360, PULLED_TO)), from = one.position();
            if (spot == null) spot = roomFor(one, land.sl, land.at);                // a narrow cave: right beside them
            if (spot == null) continue;
            one.stopRiding();
            if (!Teleport.of(one).ignoringTeleportRoots().fallGuard(SOFT_LANDING).go(land.sl, spot)) continue;
            land.before.put(one.getUUID(), from);
            PrimogenitorFxHigher.pulledIn(one, land.sl);
        }
    }

    private static boolean isTheirs(LivingEntity owner, LivingEntity one) {
        for (BiPredicate<LivingEntity, LivingEntity> rule : PULLS) if (rule.test(owner, one)) return true;
        return false;
    }

    private static @Nullable Vec3 roomFor(LivingEntity one, ServerLevel sl, Vec3 wanted) {
        return Teleport.fits(one, sl, wanted) ? wanted : Teleport.standNear(one, sl, wanted, ROOM);
    }

    /** Folds theirs up, if there is one: everybody still in it is back where they were. */
    static void fold(LivingEntity owner) {
        Land land = LANDS.remove(owner.getUUID());
        if (land == null) return;
        PrimogenitorFxHigher.folds(land.sl, land.at, land.radius, land.kind.id);
        Scenery.close(land.owner, NAME);
        Seclusion.close(land.owner, NAME);
        List.copyOf(land.wading).forEach(one -> climbsOut(land, one));
        for (Mob one : land.own) if (!one.isRemoved()) one.discard();
        land.before.forEach((id, spot) -> back(land, id, spot));
        for (UUID id : land.flying) lands(land, id);
        if (land.owner instanceof Player player) HudTimer.hide(player, NAME);
    }

    private static void back(Land land, UUID id, Vec3 spot) {
        if (!(land.sl.getEntity(id) instanceof LivingEntity one) || !one.isAlive() || !land.covers(one.position())) return;
        if (Burial.isBuried(one)) {                                                 // nobody is held under a lake that is gone
            Burial.release(one);
            Root.remove(one);
        }
        if (one.isPassenger() || one.position().distanceToSqr(spot) < 1) return;    // it goes with whatever carries it
        Vec3 room = roomFor(one, land.sl, spot);
        Teleport.of(one).ignoringTeleportRoots().fallGuard(SOFT_LANDING).go(land.sl, room == null ? spot : room);
    }

    private static List<LivingEntity> inside(Land land) {
        return land.sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(land.at, land.radius * 2, land.radius * 2, land.radius * 2),
                one -> one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand) && !land.own.contains(one) && land.covers(one.position()));
    }

    // =========================
    // Upkeep
    // =========================

    @Override public void serverTick(long time) {
        if (LANDS.isEmpty()) return;
        for (Land land : List.copyOf(LANDS.values())) {
            if (land.sl.getGameTime() >= land.until || !Spells.casterStillHere(land.owner, land.sl)) fold(land.owner);
            else tick(land);
        }
    }

    private static void tick(Land land) {
        int age = land.age();
        if (age % 20 == 0) {
            PrimogenitorFxHigher.paramita(land.sl, land.at, land.radius, land.kind.id, land.ticksLeft());
            whoIsInside(land);
        }
        if (age % land.kind.every == 0) land.kind.does.on(land, foes(land));
    }

    /** Whoever walked in is put back at the edge later; whoever walked out is out. */
    private static void whoIsInside(Land land) {
        Set<UUID> inside = new HashSet<>();
        for (LivingEntity one : inside(land)) {
            inside.add(one.getUUID());
            land.before.putIfAbsent(one.getUUID(), one.position());
        }
        land.before.keySet().retainAll(inside);
    }

    /** Whoever it turns on: what fights the owner, and whatever carries something of theirs. A cow is left alone. */
    static List<LivingEntity> foes(Land land) {
        List<LivingEntity> foes = Spells.enemiesAround(land.owner, land.sl, land.at, land.radius);
        Set<LivingEntity> fighting = land.owner instanceof Player player ? new HashSet<>(Spells.foesAround(player, land.sl, land.at, land.radius)) : null;
        foes.removeIf(one -> !land.covers(one.position()) || land.own.contains(one) || fighting != null && !fighting.contains(one) && one != land.owner.getLastHurtMob() && !isTheirs(land.owner, one));
        return foes;
    }

    /** Beings of this place: as strong as said, times how far their owner has come. */
    private static void stats(Mob one, LivingEntity owner, float health, float damage) {
        BeyonderMobs.clear(one);
        set(one, Attributes.MAX_HEALTH, health * ChaosPrimogenitor.growth(owner, ChaosPrimogenitor.MADAME));
        set(one, Attributes.ATTACK_DAMAGE, damage * ChaosPrimogenitor.might(owner, ChaosPrimogenitor.MADAME));
        set(one, Attributes.FOLLOW_RANGE, 32);
        one.setHealth(one.getMaxHealth());
    }

    private static void set(Mob one, Holder<Attribute> attribute, double value) {
        AttributeInstance its = one.getAttribute(attribute);
        if (its != null) its.setBaseValue(value);
    }

    /** Somewhere on the ground around a foe, or around their owner, where there is room for a body. */
    private static Vec3 somewhere(Land land, List<LivingEntity> foes, double near, double far) {
        LivingEntity around = foes.isEmpty() ? land.owner : foes.get(land.sl.getRandom().nextInt(foes.size()));
        Vec3 middle = land.covers(around.position()) ? around.position() : land.at;
        for (int tries = 0; tries < 8; tries++) {
            Vec3 spot = Spells.spotAround(middle, land.sl.getRandom().nextFloat() * 360, near + land.sl.getRandom().nextDouble() * (far - near));
            Vec3 ground = Spells.groundAt(land.owner, land.sl, spot);
            if (land.covers(ground) && land.sl.noCollision(AABB.ofSize(ground.add(0, 1.05, 0), 0.7, 2, 0.7))) return ground;
        }
        return Spells.groundAt(land.owner, land.sl, middle);
    }

    // =========================
    // The Wilderness
    // =========================

    /** One kind of old soldier: what it is, what it holds. */
    private record Soldier(EntityType<? extends Mob> type, Item weapon, Item helmet) {}

    private static final List<Soldier> SOLDIERS = List.of(new Soldier(EntityTypes.SKELETON, Items.BOW, Items.CHAINMAIL_HELMET),
            new Soldier(EntityTypes.ZOMBIE, Items.IRON_SWORD, Items.IRON_HELMET), new Soldier(EntityTypes.HUSK, Items.IRON_AXE, Items.CHAINMAIL_HELMET));

    private static void wilderness(Land land, List<LivingEntity> foes) {
        if (land.age() == 0 || land.age() % DEAD_EVERY != 0) return;
        land.pairs++;
        for (int i = 0; i < DEAD_EACH && land.standing() - (land.knight ? 1 : 0) < MOST_DEAD; i++) riseDead(land, foes);
        if (land.pairs == KNIGHT_WITH) riseKnight(land, foes);
    }

    private static @Nullable Mob riseDead(Land land, List<LivingEntity> foes) {
        Soldier soldier = SOLDIERS.get(land.sl.getRandom().nextInt(SOLDIERS.size()));
        Mob dead = comes(land, soldier.type, somewhere(land, foes, 3, 7), DEAD_HEALTH, DEAD_DAMAGE);
        if (dead == null) return null;
        dead.setBaby(false);
        arm(dead, soldier.weapon, soldier.helmet);
        PrimogenitorFxHigher.deadRise(land.sl, dead.position());
        return dead;
    }

    /** Nobody sees its own body, only the knight over it. */
    private static void riseKnight(Land land, List<LivingEntity> foes) {
        Mob knight = comes(land, EntityTypes.HUSK, somewhere(land, foes, 4, 7), KNIGHT_HEALTH, KNIGHT_DAMAGE);
        if (knight == null) return;
        land.knight = true;
        knight.setBaby(false);
        knight.setSilent(true);
        set(knight, Attributes.KNOCKBACK_RESISTANCE, 1);
        set(knight, Attributes.MOVEMENT_SPEED, 0.3);
        HiddenBody.hide(knight, land.ticksLeft() + 20);
        PrimogenitorFxHigher.deadRise(land.sl, knight.position());
        PrimogenitorFxHigher.deathKnight(knight, land.sl, land.ticksLeft());
    }

    private static void arm(Mob one, Item weapon, Item helmet) {
        one.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        one.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));                 // old soldiers do not mind the sun
        for (EquipmentSlot slot : EquipmentSlot.values()) one.setDropChance(slot, 0);
    }

    /** One more being of this place, for as long as it stands. */
    private static @Nullable Mob comes(Land land, EntityType<? extends Mob> type, Vec3 at, float health, float damage) {
        Mob one = Marionette.spawnSummon(type, land.owner, land.sl, at, land.sl.getRandom().nextFloat() * 360, land.ticksLeft() + 20);
        if (one == null) return null;
        stats(one, land.owner, health, damage);
        land.own.add(one);
        return one;
    }

    // =========================
    // The Orchard
    // =========================

    /** What may be in an egg. */
    private static final List<EntityType<? extends Mob>> BEASTS = List.of(EntityTypes.WOLF, EntityTypes.FOX, EntityTypes.OCELOT);

    private static void orchard(Land land, List<LivingEntity> foes) {
        if (land.covers(land.owner.position())) land.owner.heal(ORCHARD_HEALS);
        for (LivingEntity friend : Spells.alliesAround(land.owner, land.sl, land.at, land.radius)) if (friend != land.owner) friend.heal(ORCHARD_HEALS);
        if (land.age() == 0 || land.age() % EGG_EVERY != 0 || land.standing() >= MOST_BEASTS) return;
        Vec3 to = somewhere(land, foes, 2, 6), from = to.add(0, 6, 0);
        PrimogenitorFxHigher.orchardEgg(land.sl, from, to, EGG_FALLS);
        Later.run(land.sl, EGG_FALLS, () -> {
            if (LANDS.get(land.owner.getUUID()) == land) hatch(land, to);
        });
    }

    private static void hatch(Land land, Vec3 at) {
        Mob beast = comes(land, BEASTS.get(land.sl.getRandom().nextInt(BEASTS.size())), at, BEAST_HEALTH, BEAST_DAMAGE);
        if (beast != null) set(beast, Attributes.SCALE, BEAST_SIZE);
    }

    // =========================
    // The Underworld
    // =========================

    @Override public void died(LivingDeathEvent event) {
        if (LANDS.isEmpty() || !(event.getEntity() instanceof Mob dead) || Marionette.isSummoned(dead) || Marionette.diedSummoned(dead)) return;
        for (Land land : LANDS.values()) {
            if (!land.kind.raises || land.sl != dead.level() || !land.covers(dead.position())) continue;
            PrimogenitorFxHigher.underworldTakes(dead, land.sl);
            Later.run(land.sl, GETS_UP_AFTER, () -> getsUp(land, dead));
            return;
        }
    }

    /** As what it was, with the strength it had, until the place folds. A boss stays down (Fallen does not know it). */
    private static void getsUp(Land land, Mob dead) {
        if (LANDS.get(land.owner.getUUID()) != land || land.standing() >= MOST_RISEN) return;
        for (Fallen.Body body : Fallen.near(land.sl, dead.position(), 4, GETS_UP_AFTER * 2)) {
            if (!body.id().equals(dead.getUUID())) continue;
            Mob risen = Fallen.rise(body, land.owner, land.sl, land.ticksLeft() + 20);
            if (risen == null) return;
            set(risen, Attributes.MAX_HEALTH, body.maxHealth());
            risen.setHealth(risen.getMaxHealth());
            land.own.add(risen);
            return;
        }
    }

    @Override public boolean healed(LivingHealEvent event) {
        if (LANDS.isEmpty()) return false;
        LivingEntity one = event.getEntity();
        for (Land land : LANDS.values())
            if (land.kind.starves && land.sl == one.level() && one != land.owner && land.covers(one.position()) && Spells.isEnemy(land.owner, one)) return true;
        return false;
    }

    // =========================
    // The Black Lake
    // =========================

    private static void lake(Land land, List<LivingEntity> foes) {
        for (LivingEntity one : List.copyOf(land.wading)) if (!foes.contains(one)) climbsOut(land, one);
        long now = land.sl.getGameTime();
        for (LivingEntity one : foes) {
            if (land.wading.add(one)) Physique.keep(one, Attributes.MOVEMENT_SPEED, WADING, WADES, Operation.ADD_MULTIPLIED_TOTAL, true);
            Stands stood = land.stands.get(one.getUUID());
            if (stood == null || now >= stood.since && stood.at.distanceToSqr(one.position()) > STILL * STILL) land.stands.put(one.getUUID(), new Stands(one.position(), now));
            else if (now - stood.since >= STILL_TICKS) {
                land.stands.put(one.getUUID(), new Stands(one.position(), now + LET_BE));     // and is let be for a while
                drag(land, one);
            }
        }
    }

    private static void climbsOut(Land land, LivingEntity one) {
        land.wading.remove(one);
        land.stands.remove(one.getUUID());
        Physique.remove(one, Attributes.MOVEMENT_SPEED, WADING);
    }

    /** Something pulls it under. Whoever is too big for that is only hurt. */
    private static void drag(Land land, LivingEntity one) {
        PrimogenitorFxHigher.dragged(one, land.sl);
        if (!Spells.isBoss(one)) Burial.bury(one, SINKS, Spells.holdLength(one, UNDER));
        Later.run(land.sl, SINKS, () -> {
            if (one.isAlive() && one.level() == land.sl && Spells.casterStillHere(land.owner, land.sl))
                ChaosPrimogenitor.strike(land.owner, one, DRAGGED * ChaosPrimogenitor.might(land.owner, ChaosPrimogenitor.MADAME));
        });
    }

    // =========================
    // The Eyrie
    // =========================

    private static void eyrie(Land land, List<LivingEntity> foes) {
        Set<UUID> up = new HashSet<>();
        for (ServerPlayer player : land.sl.players()) {
            if (!player.isAlive() || !land.covers(player.position()) || player != land.owner && !Spells.isFriend(land.owner, player)) continue;
            up.add(player.getUUID());
            if (land.flying.contains(player.getUUID()) || Flight.has(player)) continue;
            Flight.grant(player, land.ticksLeft() + 20);
            land.flying.add(player.getUUID());
        }
        for (UUID id : List.copyOf(land.flying)) if (!up.contains(id)) {
            land.flying.remove(id);
            lands(land, id);
        }
        List<LivingEntity> struck = new ArrayList<>(foes);
        Collections.shuffle(struck, new java.util.Random(land.sl.getRandom().nextLong()));
        for (LivingEntity one : struck.subList(0, Math.min(FEATHERS, struck.size()))) {
            PrimogenitorFxHigher.eyrieFeather(land.sl, one.position().add(0, one.getBbHeight() + 7, 0), one);
            ChaosPrimogenitor.strike(land.owner, one, FEATHER * ChaosPrimogenitor.might(land.owner, ChaosPrimogenitor.MADAME));
        }
    }

    /** The flight this place gave ends. One that something else has made longer since stays. */
    private static void lands(Land land, UUID id) {
        Player player = land.sl.getServer().getPlayerList().getPlayer(id);
        if (player != null && Flight.ticksLeft(player) <= land.until - land.since + 20) Flight.end(player);
    }

    // =========================
    // Events
    // =========================

    // the carriage has no part of its own
    @Override public void clearState(Player player) {
        fold(player);
        PrimogenitorCarriage.forget(player);
    }

    @Override public void leaves(ServerPlayer player) {
        for (Land land : LANDS.values()) if (land.flying.remove(player.getUUID())) lands(land, player.getUUID());
        fold(player);
        PrimogenitorCarriage.forget(player);
    }

    @Override public void stops() {
        for (Land land : List.copyOf(LANDS.values())) fold(land.owner);
        LANDS.clear();
        PrimogenitorCarriage.stops();
    }
}
