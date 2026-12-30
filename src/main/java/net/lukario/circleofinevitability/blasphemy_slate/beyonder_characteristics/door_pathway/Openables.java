package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * What counts as a Door. Door Opening, Open Everything and Close Everything work on all of these. A new one is one line:
 *
 *   Openables.add("lodestone", 4, state -> state.is(Blocks.LODESTONE), (you, sl, pos, shut) -> ..., (you, sl, pos, shut) -> ...);
 *
 * the Sequence it begins at, which blocks, what opening does and what shutting does. Opening returns false when there is nothing to open (then
 * it costs nothing). What is shut stays shut for everybody but whoever shut it and their friends: SHUT keeps that, and the events ask holds(...).
 */
public final class Openables {

    @FunctionalInterface
    public interface Does { boolean at(ServerPlayer you, ServerLevel sl, BlockPos pos); }

    /** 'open': is it open now (then Door Opening shuts it). */
    public record Thing(String id, int from, Predicate<BlockState> is, Predicate<BlockState> open, Does opens, Does shuts) {}

    /** Somebody has shut it. */
    record Shut(UUID owner, ServerLevel sl, BlockPos pos, long until, boolean everything) {}

    private static final List<Thing> THINGS = new ArrayList<>();
    private static final Map<ServerLevel, Map<BlockPos, Shut>> SHUT = new HashMap<>();
    /** The chest somebody opened last: the same key again within ten seconds locks it. */
    private static final Map<UUID, Shut> LAST = new HashMap<>();

    private Openables() {}

    public static void add(String id, int from, Predicate<BlockState> is, Predicate<BlockState> open, Does opens, Does shuts) { THINGS.add(new Thing(id, from, is, open, opens, shuts)); }

    static {
        add("door", 9, state -> state.hasProperty(BlockStateProperties.OPEN) && (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)),
                state -> state.getValue(BlockStateProperties.OPEN), (you, sl, pos) -> swing(sl, pos, true), (you, sl, pos) -> swing(sl, pos, false));
        add("chest", 9, state -> state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock || state.getBlock() instanceof ShulkerBoxBlock,
                state -> false, Openables::openChest, (you, sl, pos) -> true);
        add("nether_portal", 5, state -> state.is(Blocks.NETHER_PORTAL), state -> false, (you, sl, pos) -> Portals.leads(you, sl, pos, false), (you, sl, pos) -> true);
        add("end_portal", 3, state -> state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY), state -> false, (you, sl, pos) -> Portals.leads(you, sl, pos, true), (you, sl, pos) -> true);
        add("spawner", 2, state -> state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER), state -> false, Openables::emptySpawner, (you, sl, pos) -> true);
        add("vault", 2, state -> state.is(Blocks.VAULT), state -> false, Openables::openVault, (you, sl, pos) -> true);
        add("shrieker", 1, state -> state.is(Blocks.SCULK_SHRIEKER), state -> false, Openables::callWarden, (you, sl, pos) -> canSummon(sl, pos, false));
    }

    public static @Nullable Thing at(ServerLevel sl, BlockPos pos, int sequence) {
        BlockState state = sl.getBlockState(pos);
        for (Thing one : THINGS) if (sequence <= one.from && one.is.test(state)) return one;
        return null;
    }

    static List<Thing> things() { return THINGS; }

    /** The lower half of a tall door; everything else is where it is. */
    static BlockPos foot(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        return state.hasProperty(DoorBlock.HALF) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos.immutable();
    }

    /** The first of them on the line of sight. An open door is met where its frame is. */
    static @Nullable BlockPos aimed(Eye eye, LivingEntity you, double reach) {
        int sequence = DoorPathway.sequenceOf(you);
        for (double far = 0; far <= reach; far += .15) {
            BlockPos pos = BlockPos.containing(eye.at().add(eye.look().scale(far)));
            if (at(eye.level(), pos, sequence) != null) return foot(eye.level(), pos);
            if (!Keyhole.gap(eye.level().getBlockState(pos)) && !eye.level().getBlockState(pos).getCollisionShape(eye.level(), pos).isEmpty()) return null;
        }
        return null;
    }

    /** What is shut opens, and what is open shuts. False: nothing happened. */
    static boolean turn(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        Thing thing = at(sl, pos, DoorPathway.sequenceOf(you));
        if (thing == null) return false;
        Shut shut = shutAt(sl, pos);
        if (shut != null) {
            if (!mayOpen(shut, you)) {
                DoorsFx.refused(Eyes.all(sl), Vec3.atCenterOf(pos));
                Spells.tell(you, net.minecraft.network.chat.Component.literal("Somebody stronger keeps this shut."));
                return false;
            }
            unlock(sl, pos);
            return open(you, sl, pos, thing);
        }
        Shut last = LAST.remove(you.getUUID());
        boolean again = last != null && last.sl == sl && last.pos.equals(pos) && last.until > sl.getGameTime();
        if (thing.open.test(sl.getBlockState(pos)) || again) return shut(you, sl, pos, thing, DoorGrowth.SHUT.intAt(DoorPathway.sequenceOf(you)));
        return open(you, sl, pos, thing);
    }

    static boolean open(ServerPlayer you, ServerLevel sl, BlockPos pos, Thing thing) {
        if (!thing.opens.at(you, sl, pos)) return false;
        DoorsFx.thingOpens(Eyes.all(sl), Vec3.atBottomCenterOf(pos), front(sl, pos, you));
        first(you, sl, pos);
        LAST.put(you.getUUID(), new Shut(you.getUUID(), sl, pos, sl.getGameTime() + 200, false));
        return true;
    }

    /** Acting: a kind of door, lid or gate they never opened before. */
    static void first(ServerPlayer you, ServerLevel sl, BlockPos pos) { if (at(sl, pos, 0) != null) net.lukario.circleofinevitability.advancing.Acting.first(you, "new_door", net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(sl.getBlockState(pos).getBlock()).toString()); }

    static boolean shut(ServerPlayer you, ServerLevel sl, BlockPos pos, Thing thing, int ticks) {
        if (!thing.shuts.at(you, sl, pos)) return false;
        for (BlockPos part : parts(sl, pos)) SHUT.computeIfAbsent(sl, l -> new HashMap<>()).put(part, new Shut(you.getUUID(), sl, part, sl.getGameTime() + ticks, false));
        DoorsFx.thingShut(Eyes.all(sl), Vec3.atBottomCenterOf(pos), front(sl, pos, you), tall(sl, pos), Math.min(ticks, 200), chain(pos));
        you.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It stays shut, for everybody but you and your friends."));
        return true;
    }

    private static String chain(BlockPos pos) { return "door_chain_" + pos.asLong(); }

    static void unlock(ServerLevel sl, BlockPos pos) {
        Map<BlockPos, Shut> here = SHUT.get(sl);
        if (here == null) return;
        for (BlockPos part : parts(sl, pos)) here.remove(part);
        Eyes.all(sl).clear(Vec3.atCenterOf(pos), chain(pos));
        if (sl.getBlockState(pos).is(Blocks.SCULK_SHRIEKER)) canSummon(sl, pos, true);
    }

    /** Everything that belongs to it: both halves of a door or a chest, all of a portal. */
    private static List<BlockPos> parts(ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        List<BlockPos> out = new ArrayList<>(List.of(pos));
        if (tall(sl, pos)) out.add(pos.above());
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE)
            out.add(pos.relative(ChestBlock.getConnectedDirection(state)));
        if (state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL))
            for (int i = 0; i < out.size() && out.size() < 512; i++) for (Direction way : Direction.values()) {
                BlockPos next = out.get(i).relative(way);
                if (!out.contains(next) && sl.getBlockState(next).is(state.getBlock())) out.add(next);
            }
        return out;
    }

    private static boolean tall(ServerLevel sl, BlockPos pos) { return sl.getBlockState(pos).hasProperty(DoorBlock.HALF); }

    private static float front(ServerLevel sl, BlockPos pos, LivingEntity you) {
        BlockState state = sl.getBlockState(pos);
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot() : you.getYRot() + 180;
    }

    // ---------- what is shut ----------

    static @Nullable Shut shutAt(ServerLevel sl, BlockPos pos) {
        Map<BlockPos, Shut> here = SHUT.get(sl);
        Shut one = here == null ? null : here.get(pos);
        return one == null || one.until <= sl.getGameTime() ? null : one;
    }

    private static boolean mayOpen(Shut shut, LivingEntity who) {
        if (shut.owner.equals(who.getUUID())) return true;
        ServerPlayer owner = shut.sl.getServer().getPlayerList().getPlayer(shut.owner);
        if (owner == null) return DoorPathway.isDoor(who, 0);
        return Spells.isFriend(owner, who) || DoorPathway.isDoor(who, 9) && DoorPathway.sequenceOf(who) < DoorPathway.sequenceOf(owner);
    }

    /** This one may not open, use, pass or break it. */
    static boolean holds(ServerLevel sl, BlockPos pos, @Nullable Entity who) {
        Shut one = shutAt(sl, pos);
        if (one == null) return false;
        if (who instanceof Player && !Config.doorOpensOthers) return false;
        return !(who instanceof LivingEntity body) || !mayOpen(one, body);
    }

    static void tick(ServerLevel sl) {
        Map<BlockPos, Shut> here = SHUT.get(sl);
        if (here == null || here.isEmpty()) return;
        long now = sl.getGameTime();
        here.values().removeIf(one -> one.until <= now || sl.isLoaded(one.pos) && at(sl, one.pos, 0) == null);
        for (Shut one : here.values()) {
            if (!sl.isLoaded(one.pos)) continue;
            BlockState state = sl.getBlockState(one.pos);
            // redstone, a villager: it falls shut again
            if (state.hasProperty(BlockStateProperties.OPEN) && state.getBlock() instanceof DoorBlock != state.is(Blocks.BARREL) && state.getValue(BlockStateProperties.OPEN)) swing(sl, one.pos, false);
            if (now % 100 == 0 && state.is(Blocks.SPAWNER)) rest(sl, one.pos, 400);
            if (now % 200 == 0 && foot(sl, one.pos).equals(one.pos)) DoorsFx.thingShut(Eyes.all(sl), Vec3.atBottomCenterOf(one.pos), front(sl, one.pos, sl.players().isEmpty() ? null : sl.players().getFirst()), tall(sl, one.pos), 200, chain(one.pos));
        }
    }

    static void stops() {
        SHUT.clear();
        LAST.clear();
    }

    // ---------- what each of them does ----------

    static boolean swing(ServerLevel sl, BlockPos pos, boolean open) {
        BlockState state = sl.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.OPEN) || state.getValue(BlockStateProperties.OPEN) == open) return false;
        sl.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), 3);
        Spells.sound(sl, Vec3.atCenterOf(pos), open ? net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN : net.minecraft.sounds.SoundEvents.WOODEN_DOOR_CLOSE, 1f, 1f);
        return true;
    }

    /** Whatever locks or blocks it: a stone on top, a cat, a key. */
    static boolean openChest(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        if (!(sl.getBlockEntity(pos) instanceof BaseContainerBlockEntity chest)) return false;
        if (!Config.doorOpensOthers && !chest.canOpen(you)) return false;
        if (chest instanceof RandomizableContainerBlockEntity random) random.unpackLootTable(you);
        Container inside = state.getBlock() instanceof ChestBlock block ? ChestBlock.getContainer(block, state, sl, pos, true) : chest;
        if (inside == null) return false;
        Container far = new FarBox(inside, chest);
        if (inside.getContainerSize() == 27 && state.getBlock() instanceof ShulkerBoxBlock)
            you.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ShulkerBoxMenu(id, inventory, far), chest.getDisplayName()));
        else if (inside.getContainerSize() == 54)
            you.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x6, id, inventory, far, 6), chest.getDisplayName()));
        else if (inside.getContainerSize() == 27)
            you.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x3, id, inventory, far, 3), chest.getDisplayName()));
        else return false;
        return true;
    }

    /** A box that stays open however far away it is, for as long as it stands. */
    record FarBox(Container box, BlockEntity stands) implements Container {
        @Override public int getContainerSize() { return box.getContainerSize(); }
        @Override public boolean isEmpty() { return box.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return box.getItem(slot); }
        @Override public ItemStack removeItem(int slot, int count) { return box.removeItem(slot, count); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return box.removeItemNoUpdate(slot); }
        @Override public void setItem(int slot, ItemStack stack) { box.setItem(slot, stack); }
        @Override public void setChanged() { box.setChanged(); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return box.canPlaceItem(slot, stack); }
        @Override public void startOpen(net.minecraft.world.entity.ContainerUser who) { box.startOpen(who); }
        @Override public void stopOpen(net.minecraft.world.entity.ContainerUser who) { box.stopOpen(who); }
        @Override public boolean stillValid(Player player) { return !stands.isRemoved() && player.level() == stands.getLevel(); }
        @Override public void clearContent() { box.clearContent(); }
    }

    static final int RESTS = 12000, OUT = 8;

    /** Everything in them comes out at once, then they rest. */
    static boolean emptySpawner(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        BlockEntity spawner = sl.getBlockEntity(pos);
        if (spawner == null) return false;
        long rests = you.getPersistentData().getLongOr("door_spawner_" + pos.asLong(), 0L);
        if (rests > sl.getGameTime()) {
            Spells.tell(you, net.minecraft.network.chat.Component.literal("Nothing is left in it for now."));
            return false;
        }
        CompoundTag kept = spawner.saveWithoutMetadata(sl.registryAccess());
        CompoundTag inside = kept.getCompoundOrEmpty(kept.contains("SpawnData") ? "SpawnData" : "spawn_data").getCompoundOrEmpty("entity");
        if (inside.getStringOr("id", "").isEmpty()) return false;
        int out = 0;
        for (int i = 0; i < OUT; i++) {
            Vec3 spot = net.lukario.circleofinevitability.combat.SafeSpots.randomStandSpot(sl, Vec3.atBottomCenterOf(pos), 1, 5, sl.getRandom());
            Entity one = EntityType.loadEntityRecursive(inside.copy(), sl, new net.minecraft.world.entity.EntitySpawnRequest(EntitySpawnReason.SPAWNER, false), made -> made);
            if (one == null) return false;
            Vec3 at = spot == null ? Vec3.atBottomCenterOf(pos.above()) : spot;
            one.snapTo(at.x, at.y, at.z, sl.getRandom().nextFloat() * 360, 0);
            one.setUUID(UUID.randomUUID());
            if (one instanceof Mob mob) mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), EntitySpawnReason.SPAWNER, null);
            if (sl.addFreshEntity(one)) out++;
        }
        rest(sl, pos, RESTS);
        you.getPersistentData().putLong("door_spawner_" + pos.asLong(), sl.getGameTime() + RESTS);
        return out > 0;
    }

    /** Nothing comes out of it for so long. */
    static void rest(ServerLevel sl, BlockPos pos, int ticks) {
        BlockEntity spawner = sl.getBlockEntity(pos);
        if (spawner == null) return;
        CompoundTag kept = spawner.saveWithoutMetadata(sl.registryAccess());
        if (sl.getBlockState(pos).is(Blocks.SPAWNER)) kept.putShort("Delay", (short) Math.min(ticks, Short.MAX_VALUE));
        else kept.putLong("cooldown_ends_at", sl.getGameTime() + ticks);
        spawner.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, sl.registryAccess(), kept));
        if (sl.getBlockState(pos).is(Blocks.TRIAL_SPAWNER))
            sl.setBlock(pos, sl.getBlockState(pos).setValue(BlockStateProperties.TRIAL_SPAWNER_STATE, net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState.COOLDOWN), 3);
        spawner.setChanged();
    }

    /** Without a key, once for each player, as always. */
    static boolean openVault(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        BlockState state = sl.getBlockState(pos);
        if (!(sl.getBlockEntity(pos) instanceof VaultBlockEntity vault)) return false;
        ItemStack key = vault.getConfig().keyItem().copy();
        int had = key.getCount();
        VaultBlockEntity.Server.tryInsertKey(sl, pos, state, vault.getConfig(), vault.getServerData(), vault.getSharedData(), you, key);
        return key.getCount() < had || you.hasInfiniteMaterials();
    }

    static boolean callWarden(ServerPlayer you, ServerLevel sl, BlockPos pos) {
        Vec3 spot = net.lukario.circleofinevitability.combat.SafeSpots.randomStandSpot(sl, Vec3.atCenterOf(pos), 2, 6, sl.getRandom());
        var warden = EntityTypes.WARDEN.spawn(sl, BlockPos.containing(spot == null ? Vec3.atBottomCenterOf(pos.above()) : spot), EntitySpawnReason.TRIGGERED);
        if (warden == null) return false;
        LivingEntity foe = Spells.nearest(Spells.enemiesAround(you, sl, Vec3.atCenterOf(pos), 32).stream().filter(one -> one != warden).toList(), warden);
        if (foe != null) warden.increaseAngerAt(foe, 100, false);
        return true;
    }

    static boolean canSummon(ServerLevel sl, BlockPos pos, boolean can) {
        BlockState state = sl.getBlockState(pos);
        if (!state.is(Blocks.SCULK_SHRIEKER)) return false;
        sl.setBlock(pos, state.setValue(BlockStateProperties.CAN_SUMMON, can), 3);
        return true;
    }
}
