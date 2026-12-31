package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.particles.fx.FxPlaces;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.MisfortuneFx.Disaster;

/**
 * A Nation's Misfortune: a whole country declines for three minutes, and then the place has the disaster that belongs there.
 *
 * Another disaster is one name in MisfortuneFx.Disaster and one block here: disaster(look, where, every, beat). The first one whose place it is comes, at Sequence 0
 * the first two. 'beat' runs every so many ticks; nation.enemies() are all it can reach.
 */
final class Nation {

    static final double WIDE = 128;
    static final int LASTS = 3600, LEVELS = 10, WAITS = 100;
    static final int QUAKE_LONG = 10, QUAKE_DEEP = 5, QUAKE_STAYS = 160, MANY = 12, STILL = 3, FROZEN = 60;
    static final float QUAKE = 20, BOLT = 30;
    static final double WAVE_WIDE = 36, WAVE_FAR = 48;

    @FunctionalInterface
    interface Beat {
        void beat(Nation nation, ServerLevel sl, int age);
    }

    record Kind(Disaster look, BiPredicate<ServerLevel, BlockPos> where, int every, Beat beat) {}

    static final Map<Disaster, Kind> KINDS = new java.util.LinkedHashMap<>();
    private static final Map<UUID, Nation> ALL = new HashMap<>();

    static {
        disaster(Disaster.FLOOD, Nation::isByWater, 20, Nation::flood);
        disaster(Disaster.QUAKE, Nation::isMountain, 100, Nation::quake);
        disaster(Disaster.DROUGHT, (sl, at) -> sl.getBiome(at).value().getBaseTemperature() >= 1, 20, Nation::drought);
        disaster(Disaster.LONG_WINTER, (sl, at) -> sl.getBiome(at).value().getBaseTemperature() < .3f, 20, Nation::winter);
        disaster(Disaster.STORM, (sl, at) -> true, 60, Nation::storm);
    }

    final LivingEntity you;
    final ServerLevel sl;
    final Vec3 at;
    final double radius;
    final long begun, until;
    final int levels;
    final List<Kind> disasters;
    final String tag;
    private final Set<UUID> rusted = new HashSet<>();
    private final Map<UUID, Vec3> stood = new HashMap<>();
    private final Map<UUID, Integer> still = new HashMap<>();

    private Nation(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks, int levels, List<Kind> disasters) {
        this.you = you;
        this.sl = sl;
        this.at = at;
        this.radius = radius;
        this.levels = levels;
        this.disasters = disasters;
        begun = sl.getGameTime();
        until = begun + ticks;
        tag = DarknessPathway.tag("nation", you);
    }

    private static void disaster(Disaster look, BiPredicate<ServerLevel, BlockPos> where, int every, Beat beat) { KINDS.put(look, new Kind(look, where, every, beat)); }

    // ---------- the cast ----------

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        boolean god = DarknessPathway.sequenceOf(player) == 0;
        double radius = god ? Math.max(WIDE, sl.getServer().getPlayerList().getViewDistance() * 16) : WIDE;
        List<Disaster> comes = of(sl, player.blockPosition(), god ? 2 : 1);
        begins(player, sl, player.position(), radius, LASTS, comes);
        player.sendOverlayMessage(Component.literal(String.join(", ", comes.stream().map(one -> one.title).toList())));
        return AbilityWheel.Result.DONE;
    }

    /** The disasters that belong to this place, as many as may come. */
    static List<Disaster> of(ServerLevel sl, BlockPos at, int many) {
        List<Disaster> comes = new ArrayList<>(KINDS.values().stream().filter(kind -> kind.where.test(sl, at)).limit(many).map(Kind::look).toList());
        if (comes.size() < many) comes.add(Disaster.QUAKE);                                                               // there is ground everywhere
        return comes;
    }

    static void begins(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks, List<Disaster> disasters) {
        ends(you);
        Nation nation = new Nation(you, sl, at, radius, ticks, DarknessPathway.sequenceOf(you) == 0 ? LEVELS * 2 : LEVELS, disasters.stream().map(KINDS::get).toList());
        ALL.put(you.getUUID(), nation);
        MisfortuneFx.nation(Eyes.all(sl), at, radius, ticks, nation.tag);
    }

    static void ends(LivingEntity you) {
        Nation nation = ALL.remove(you.getUUID());
        if (nation != null) MisfortuneFx.nationEnds(Eyes.all(nation.sl), nation.at, nation.tag);
    }

    /** Everybody it means: cattle, fish and villagers only live here, as long as they have nothing against you. */
    List<LivingEntity> enemies() {
        List<LivingEntity> all = new ArrayList<>(Spells.enemiesAround(you, sl, at, radius));
        all.removeIf(this::onlyLivesHere);
        return all;
    }

    private boolean onlyLivesHere(LivingEntity one) {
        if (!(one instanceof Mob mob) || one instanceof Enemy || !(one instanceof AgeableMob || one instanceof WaterAnimal || one instanceof AmbientCreature)) return false;
        return mob.getTarget() != you && !Provoked.within(mob, you, 600) && !BeyonderMobs.isBeyonder(mob);
    }

    boolean has(Entity one) { return one.level() == sl && one.position().distanceTo(at) <= radius; }

    private static boolean suffers(LivingEntity one, @Nullable Disaster from) {
        if (ALL.isEmpty()) return false;
        for (Nation nation : ALL.values()) if (nation.has(one) && Spells.isEnemy(nation.you, one) && (from == null || nation.brings(from))) return true;
        return false;
    }

    private boolean brings(Disaster one) {
        for (Kind kind : disasters) if (kind.look == one) return sl.getGameTime() - begun >= WAITS;
        return false;
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Nation nation : List.copyOf(ALL.values())) {
            long now = nation.sl.getGameTime();
            if (now >= nation.until || !nation.you.isAlive() || nation.you.isRemoved()) {
                ends(nation.you);
                continue;
            }
            int age = (int) (now - nation.begun);
            if (age % 20 == 0) nation.declines(age);
            // first it declines, then the disaster comes
            if (age >= WAITS) for (Kind kind : nation.disasters) if ((age - WAITS) % kind.every == 0) kind.beat.beat(nation, nation.sl, age - WAITS);
        }
    }

    // ---------- it declines ----------

    private void declines(int age) {
        for (ServerPlayer one : sl.players()) if (has(one)) DarknessHud.grey(one, 40);
        for (LivingEntity one : enemies()) {
            if (Misfortune.level(one) < levels) Curse.gives(you, one, levels - Misfortune.level(one), levels);
            if (one.getType() == EntityTypes.IRON_GOLEM || one.getType() == EntityTypes.COPPER_GOLEM) rusts(one);
        }
        if (age > 0) for (LivingEntity one : Spells.enemiesAround(you, sl, at, radius)) if (one.getType() == EntityTypes.WANDERING_TRADER) leaves(one);
        Broken.withers(you, sl, at, Math.min(radius, WIDE), 8, 90, (int) (until - sl.getGameTime()) + 200, Nation::grows, pos -> {
            if (sl.getRandom().nextInt(3) == 0) MisfortuneFx.withered(Eyes.all(sl), Vec3.atBottomCenterOf(pos), 400, tag);
        });
    }

    private static boolean grows(BlockState state) { return state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock || state.getBlock() instanceof VegetationBlock || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.FARMLAND) || state.is(BlockTags.LEAVES); }

    private void rusts(LivingEntity golem) {
        if (!rusted.add(golem.getUUID())) return;
        golem.setHealth(Math.min(golem.getHealth(), golem.getMaxHealth() / 2));
        MisfortuneFx.mishap(Eyes.all(sl), golem);
    }

    private void leaves(LivingEntity trader) {
        sl.sendParticles(ParticleTypes.POOF, trader.getX(), trader.getY() + 1, trader.getZ(), 16, .3, .6, .3, .02);
        trader.discard();
    }

    /** Nobody trades in a country that goes under, except with you and yours. */
    static boolean refusesTrade(ServerPlayer player, Entity with) {
        if (!(with instanceof AbstractVillager villager) || !suffers(player, null)) return false;
        for (Nation nation : ALL.values()) if (nation.has(villager)) {
            player.sendOverlayMessage(Component.literal("Nobody trades here any more."));
            return true;
        }
        return false;
    }

    // ---------- where ----------

    private static boolean isByWater(ServerLevel sl, BlockPos at) {
        Holder<Biome> biome = sl.getBiome(at);
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)) return true;
        int wet = 0, looked = 0;
        for (int around = 0; around < 360; around += 45) for (int far = 8; far <= 24; far += 8, looked++) {
            Vec3 there = Spells.spotAround(Vec3.atCenterOf(at), around, far);
            int x = Mth.floor(there.x), z = Mth.floor(there.z);
            if (sl.getFluidState(new BlockPos(x, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z)).is(FluidTags.WATER)) wet++;
        }
        return wet * 4 >= looked;
    }

    private static boolean isMountain(ServerLevel sl, BlockPos at) {
        Holder<Biome> biome = sl.getBiome(at);
        boolean underground = !sl.canSeeSky(at) && at.getY() < sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 8;
        return underground || biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL) || biome.is(BiomeTags.IS_NETHER) || biome.is(BiomeTags.IS_END);
    }

    // ---------- the disasters ----------

    /** The water stands two blocks high: whoever is higher up is safe. Every few seconds a wave runs through it. */
    private void flood(ServerLevel sl, int age) {
        List<LivingEntity> all = enemies();
        for (LivingEntity one : all) if (one.getY() < at.y + 2.5 || one.isInWater()) Tide.raise(you, one, 1);
        if (age % 160 != 0 || all.isEmpty()) return;
        LivingEntity one = all.get(sl.getRandom().nextInt(all.size()));
        float yaw = sl.getRandom().nextInt(360);
        MisfortuneFx.flood(Eyes.all(sl), FxPlaces.beside(one, yaw, -WAVE_FAR / 2, 0), yaw, WAVE_WIDE, WAVE_FAR);
    }

    /** The ground opens under a dozen of them. */
    private void quake(ServerLevel sl, int age) {
        List<LivingEntity> all = new ArrayList<>(enemies());
        java.util.Collections.shuffle(all);
        Set<UUID> met = new HashSet<>();
        for (LivingEntity one : all.subList(0, Math.min(MANY, all.size()))) {
            Vec3 ground = Spells.groundNear(you, sl, one.position(), 3);
            if (ground != null && !met.contains(one.getUUID())) opens(ground, sl.getRandom().nextInt(360), met);
        }
    }

    private void opens(Vec3 ground, float yaw, Set<UUID> met) {
        MisfortuneFx.quake(Eyes.all(sl), ground, yaw, QUAKE_LONG);
        Vec3 along = FxPlaces.ahead(yaw, 1);
        Later.run(sl, MisfortuneFx.QUAKE_OPEN, () -> {
            if (!you.isAlive()) return;
            List<BlockPos> crack = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(ground).offset(-QUAKE_LONG, -QUAKE_DEEP, -QUAKE_LONG), BlockPos.containing(ground).offset(QUAKE_LONG, 0, QUAKE_LONG)))
                if (inCrack(Vec3.atCenterOf(pos), ground, along, 1)) crack.add(pos.immutable());
            Broken.goes(you, sl, crack, ground, QUAKE_STAYS);
            for (LivingEntity one : Spells.enemiesAround(you, sl, ground, QUAKE_LONG)) {
                if (!inCrack(one.position(), ground, along, 1.6) || Math.abs(one.getY() - ground.y) > 2 || !met.add(one.getUUID())) continue;
                DarknessPathway.strike(you, one, QUAKE, DarknessPathway.How.PLAIN);
                one.setDeltaMovement(0, -.4, 0);
                one.hurtMarked = true;
            }
        });
    }

    private static boolean inCrack(Vec3 spot, Vec3 ground, Vec3 along, double wide) {
        Vec3 to = spot.subtract(ground).multiply(1, 0, 1);
        double far = to.dot(along);
        return Math.abs(far) <= QUAKE_LONG / 2.0 && to.subtract(along.scale(far)).length() <= wide;
    }

    /** Nothing heals, nothing can be drunk (drinks), and fire goes from one to the next and does not go out. */
    private void drought(ServerLevel sl, int age) {
        if (age == 0) MisfortuneFx.drought(Eyes.all(sl), at, Math.min(radius, 48), (int) (until - sl.getGameTime()), tag);
        List<LivingEntity> burning = new ArrayList<>();
        for (LivingEntity one : enemies()) {
            NoHeal.apply(one, 40);
            if (one.isOnFire() && !one.fireImmune()) burning.add(one);
        }
        for (LivingEntity one : burning.subList(0, Math.min(MANY * 2, burning.size()))) {
            one.igniteForSeconds(3);
            for (LivingEntity near : Spells.enemiesAround(you, sl, one.position(), 4)) near.igniteForSeconds(3);
            BlockPos feet = one.blockPosition();
            if (Config.darknessDisasters == Config.DisasterBlocks.STAY_BROKEN && sl.getBlockState(feet).isAir() && BaseFireBlock.canBePlacedAt(sl, feet, one.getDirection())
                    && net.lukario.circleofinevitability.combat.BlockAging.mayAge(you, sl) && !(you instanceof ServerPlayer player && !sl.mayInteract(player, feet))) sl.setBlockAndUpdate(feet, BaseFireBlock.getState(sl, feet));
        }
    }

    static boolean isDry(LivingEntity who, ItemStack what) { return !ALL.isEmpty() && what.getUseAnimation() == ItemUseAnimation.DRINK && !who.level().isClientSide() && suffers(who, Disaster.DROUGHT); }

    /** Whoever has not moved for three seconds freezes. */
    private void winter(ServerLevel sl, int age) {
        Set<UUID> here = new HashSet<>();
        int many = 0;
        for (LivingEntity one : enemies()) {
            UUID id = one.getUUID();
            here.add(id);
            Vec3 before = stood.put(id, one.position());
            int seconds = before != null && before.distanceTo(one.position()) < .6 && !Freeze.isFrozen(one) ? still.merge(id, 1, Integer::sum) : 0;
            if (seconds == 0) still.remove(id);
            if (seconds < STILL || many++ >= MANY * 2) continue;
            still.remove(id);
            int ticks = DarknessPathway.holdFor(one, "winter", DarknessPathway.great(one) ? FROZEN / 2 : FROZEN);
            if (ticks == 0) continue;
            MisfortuneFx.freezes(Eyes.all(sl), one, ticks, DarknessPathway.tag("winter", one));
            Freeze.apply(one, ticks);
        }
        stood.keySet().retainAll(here);
        still.keySet().retainAll(here);
        for (ServerPlayer one : sl.players()) if (has(one)) MisfortuneFx.winterWind(Eyes.only(one), one.position(), 40);
    }

    /** Lightning looks for whoever has the most Misfortune. */
    private void storm(ServerLevel sl, int age) {
        if (age == 0) MisfortuneFx.stormCloud(Eyes.all(sl), at, Math.min(radius, 48), (int) (until - sl.getGameTime()), tag);
        enemies().stream().max(Comparator.comparingDouble(Misfortune::amount)).ifPresent(one -> {
            MisfortuneFx.bolt(Eyes.all(sl), one.position());
            DarknessPathway.strike(you, one, BOLT, DarknessPathway.How.PLAIN);
        });
    }

    static void stops() { ALL.clear(); }
}
