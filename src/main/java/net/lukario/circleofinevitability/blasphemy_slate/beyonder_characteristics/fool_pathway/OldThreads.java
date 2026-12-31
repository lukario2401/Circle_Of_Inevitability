package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Old Threads: whatever was alive once, within 8 blocks of where you look, gets its threads back. Bones get up, wood takes hold, leather holds its owner, a
 * field lets nobody through, and whoever eats the bread is yours. At Sequence 0 everybody who ever died there gets up.
 */
final class OldThreads {

    static final double REACH = 32, AROUND = 8, BATTLEFIELD = 48;
    static final int SERVES = 1200, WOOD = 60, LEATHER = 60, FIELD = 600, FIELD_NEEDS = 6, RISE = 20, REMEMBERS = 600;
    private static final String BREAD = "fool_old_threads";

    static final java.util.Map<ThreadsFx.Old, String> SAYS = java.util.Map.of(
            ThreadsFx.Old.BONES, "Bones on the ground: a Skeleton gets up and serves you for a minute.",
            ThreadsFx.Old.WOOD, "A tree, a fence, a wooden door: it takes hold of whoever stands next to it.",
            ThreadsFx.Old.LEATHER, "Leather armour, a bow, a wooden shield: it holds its owner for 3 seconds.",
            ThreadsFx.Old.FIELD, "A field of wheat, a meadow: nobody but your friends gets through for half a minute.",
            ThreadsFx.Old.FOOD, "Meat, bread, anything one can eat: whoever eats it becomes a puppet. Players are led for 3 seconds.");

    private record Death(ServerLevel sl, Vec3 at, EntityType<?> type) {}
    private static final List<Death> DEATHS = new ArrayList<>();

    private OldThreads() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        HitResult hit = player.pick(REACH, 1, false);
        LivingEntity aimed = Spells.aimEnemy(player, sl, REACH);
        Vec3 at = aimed != null ? aimed.position() : hit.getLocation();
        int many = wakes(player, sl, at);
        return many == 0 ? FoolPathway.refuse(player, "Nothing here was ever alive. Metal, stone and glass have no threads") : AbilityWheel.Result.DONE;
    }

    /** Returns how much there was. */
    static int wakes(LivingEntity you, ServerLevel sl, Vec3 at) {
        int many = 0;
        List<LivingEntity> foes = FoolPathway.foes(you, sl, at, AROUND);
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(AROUND), ItemEntity::isAlive)) {
            if (item.getItem().is(Items.BONE) || item.getItem().is(Items.BONE_BLOCK) || item.getItem().is(ItemTags.SKULLS)) {
                bones(you, sl, item);
                many++;
            } else if (item.getItem().has(DataComponents.FOOD)) {
                ItemStack food = item.getItem().copy();
                CustomData.update(DataComponents.CUSTOM_DATA, food, tag -> tag.putString(BREAD, you.getStringUUID()));
                item.setItem(food);
                ThreadsFx.breadThread(Eyes.all(sl), item, 1200, FoolPathway.tag("bread", item));
                many++;
            }
        }
        for (LivingEntity one : foes) {
            BlockPos wood = BlockPos.findClosestMatch(one.blockPosition(), 2, 2, pos -> wood(sl.getBlockState(pos))).orElse(null);
            int ticks = wood == null ? 0 : FoolPathway.hold(you, one, "old_wood", 1, WOOD);
            if (wood != null) many++;
            if (ticks > 0) {
                Later.run(sl, ThreadsFx.WOOD_HOLDS, () -> { if (one.isAlive()) Root.applyOwned(one, "fool_wood", ticks, Set.of(RootRestriction.MOVE)); });
                ThreadsFx.woodGrabs(Eyes.all(sl), one, Vec3.atCenterOf(wood), ticks + ThreadsFx.WOOD_HOLDS, FoolPathway.tag("wood", one));
            }
            if (!PullAThread.deadThreads(one)) continue;
            many++;
            int held = FoolPathway.hold(you, one, "old_leather", 1, LEATHER);
            if (held <= 0) continue;
            Root.applyOwned(one, "fool_leather", held, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK));
            one.stopUsingItem();
            ThreadsFx.leatherHolds(Eyes.all(sl), one, held, FoolPathway.tag("leather", one));
        }
        many += field(you, sl, at);
        if (FoolPathway.sequenceOf(you) == 0) many += everybody(you, sl, at);
        if (many > 0) ThreadsFx.oldThreads(Eyes.all(sl), at, (float) AROUND);
        return many;
    }

    static boolean wood(BlockState state) { return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOODEN_FENCES) || state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.PLANKS); }

    static boolean grows(BlockState state) { return state.getBlock() instanceof CropBlock || state.getBlock() instanceof BushBlock || state.is(BlockTags.FLOWERS); }

    private static void bones(LivingEntity you, ServerLevel sl, ItemEntity item) {
        Vec3 at = item.position();
        float yaw = you.getYRot();
        item.getItem().shrink(1);
        if (item.getItem().isEmpty()) item.discard();
        ThreadsFx.bonesRise(Eyes.all(sl), at, yaw);
        Later.run(sl, ThreadsFx.BONES_STAND, () -> { if (you.isAlive()) serves(you, sl, EntityTypes.SKELETON, at, yaw); });
    }

    @SuppressWarnings("unchecked")
    private static void serves(LivingEntity you, ServerLevel sl, EntityType<?> type, Vec3 at, float yaw) {
        Mob mob = Marionette.spawnSummon((EntityType<? extends Mob>) type, you, sl, at, yaw, SERVES);
        if (mob != null && type == EntityTypes.SKELETON) mob.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
    }

    // ---------- a field ----------

    /** Nobody but your friends gets through, for half a minute. */
    private static int field(LivingEntity you, ServerLevel sl, Vec3 at) {
        Set<BlockPos> field = new HashSet<>();
        BlockPos middle = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-8, -2, -8), middle.offset(8, 2, 8))) if (grows(sl.getBlockState(pos))) field.add(pos.immutable());
        if (field.size() < FIELD_NEEDS) return 0;
        Eyes all = Eyes.all(sl);
        int shown = 0, every = Math.max(1, field.size() / 48);
        for (BlockPos pos : field) if (shown++ % every == 0) ThreadsFx.fieldCloses(all, Vec3.atBottomCenterOf(pos), sl.getRandom().nextFloat() * 360, FIELD, "fool_field_" + pos.asLong());
        ThreadsFx.fieldRustles(all, at);
        Later.repeat(sl, 2, FIELD, tick -> {
            if (!you.isAlive()) return false;
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, 12)) {
                if (!field.contains(one.blockPosition()) || Spells.cannotBeMoved(one)) continue;
                Vec3 out = one.position().subtract(at).multiply(1, 0, 1);
                out = out.lengthSqr() < .01 ? new Vec3(1, 0, 0) : out.normalize();
                one.setDeltaMovement(out.x * .35, one.getDeltaMovement().y, out.z * .35);
                one.hurtMarked = true;
            }
            return true;
        });
        return 1;
    }

    // ---------- bread ----------

    /** Whoever eats it becomes a puppet. A player is led for three seconds. */
    static void eats(LivingEntity who, ItemStack food) {
        CustomData data = food.get(DataComponents.CUSTOM_DATA);
        String id = data == null ? "" : data.copyTag().getStringOr(BREAD, "");
        if (id.isEmpty() || !(who.level() instanceof ServerLevel sl)) return;
        LivingEntity you = sl.getServer().getPlayerList().getPlayer(UUID.fromString(id));
        if (you == null || you == who || !Spells.isEnemy(you, who) && who instanceof ServerPlayer) return;
        TakeThreads.now(you, who);
    }

    /** An animal eats what lies there as well: from the ground. */
    static void grazes(Mob mob, ServerLevel sl) {
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox().inflate(1), ItemEntity::isAlive)) if (item.getItem().has(DataComponents.CUSTOM_DATA) && item.getItem().get(DataComponents.CUSTOM_DATA).copyTag().contains(BREAD)) {
            ItemStack food = item.getItem().copy();
            item.getItem().shrink(1);
            if (item.getItem().isEmpty()) item.discard();
            eats(mob, food);
            return;
        }
    }

    // ---------- a battlefield ----------

    static void died(LivingEntity who, ServerLevel sl) {
        if (!(who instanceof Mob) || Spells.isBoss(who) || Marionette.diedSummoned(who) || Marionette.isSummoned(who)) return;
        DEATHS.add(new Death(sl, who.position(), who.getType()));
        if (DEATHS.size() > REMEMBERS) DEATHS.removeFirst();
    }

    private static int everybody(LivingEntity you, ServerLevel sl, Vec3 at) {
        int many = 0;
        for (Death one : List.copyOf(DEATHS)) {
            if (one.sl != sl || one.at.distanceTo(at) > BATTLEFIELD || many >= RISE) continue;
            DEATHS.remove(one);
            many++;
            ThreadsFx.oldThreads(Eyes.all(sl), one.at, 1);
            Later.run(sl, ThreadsFx.OLD_THREADS, () -> { if (you.isAlive()) serves(you, sl, one.type, one.at, you.getYRot()); });
        }
        return many;
    }

    static void stops() { DEATHS.clear(); }
}
