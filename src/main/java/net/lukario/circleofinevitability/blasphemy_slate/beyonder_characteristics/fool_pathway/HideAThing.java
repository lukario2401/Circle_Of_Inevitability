package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import com.mojang.datafixers.util.Pair;
import net.lukario.circleofinevitability.combat.HiddenBlocks;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Hide a Thing: nobody can see it. Blocks (combat/HiddenBlocks), somebody (a friend, your puppets), something on the ground, or the clothes you wear. */
final class HideAThing {

    static final int TICKS = 1200, HOUSE = 6000;
    static final double REACH = 8;

    private static final class Hidden {
        final ServerPlayer you;
        final ServerLevel sl;
        final long until;
        final Vec3 at;
        /** Somebody or something; for an item what lay there. */
        final @Nullable Entity one;
        final boolean blocks;
        Vec3 stood;
        Hidden(ServerPlayer you, ServerLevel sl, long until, Vec3 at, @Nullable Entity one, boolean blocks) { this.you = you; this.sl = sl; this.until = until; this.at = at; this.one = one; this.blocks = blocks; stood = at; }
    }

    private static final List<Hidden> ALL = new ArrayList<>();
    /** What has been hidden by a Fool of Sequence 0: no creature ever remembers it. */
    private static final Set<UUID> FORGOTTEN = new HashSet<>();

    static {
        Information.addHidden(who -> { for (Hidden one : ALL) if (one.one == who && FoolPathway.sequenceOf(one.you) <= 3) return true; return false; });
        Spells.addUnchoosableCheck((chooser, target) -> { for (Hidden one : ALL) if (one.one == target && chooser != one.you && !Spells.isFriend(one.you, chooser) && !Phase.seenBy(chooser, target)) return true; return false; });
    }

    private HideAThing() {}

    static void init() {}

    /** You look at something you have hidden. */
    static boolean takesBack(ServerPlayer player) { return aimed(player) != null; }

    private static @Nullable Hidden aimed(ServerPlayer you) {
        BlockHitResult hit = you.pick(REACH, 1, false) instanceof BlockHitResult block && block.getType() != HitResult.Type.MISS ? block : null;
        Entity thing = FoolPathway.aimedThing(you, REACH);
        for (Hidden one : ALL) if (one.you == you && one.sl == you.level()) {
            if (one.one == you && hit == null && thing == null) return one;
            if (one.one != null && one.one != you && one.one == thing) return one;
            if (one.blocks && hit != null && HiddenBlocks.of(you).contains(hit.getBlockPos())) return one;
        }
        return null;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Hidden back = aimed(player);
        if (back != null) {
            shows(back);
            return AbilityWheel.Result.FREE;
        }
        int sequence = FoolPathway.sequenceOf(player);
        long until = sequence <= 2 ? Long.MAX_VALUE : sl.getGameTime() + FoolPathway.grownTime(player, 7, TICKS);
        double reach = FoolPathway.grownReach(player, 7, REACH);
        Eyes all = Eyes.all(sl);
        Entity thing = FoolPathway.aimedThing(player, reach);
        if (thing instanceof ItemEntity || thing instanceof LivingEntity one && (sequence <= 6 && Spells.isFriend(player, one) || sequence <= 5 && Marionette.isMarionetteOf(one, player))) {
            List<Entity> those = new ArrayList<>(List.of(thing));
            if (thing instanceof Mob puppet && Marionette.isMarionetteOf(puppet, player)) for (Mob other : Marionette.of(player)) if (other != puppet && other.level() == sl && other.distanceTo(player) < 32) those.add(other);
            for (Entity one : those) {
                FoolingFx.hides(all, one.position(), Math.max(1, one.getBbHeight()));
                Hidden hidden = new Hidden(player, sl, until, one.position(), one, false);
                Later.run(sl, FoolingFx.HIDDEN, () -> {
                    if (one.isRemoved()) return;
                    ALL.add(hidden);
                    keeps(hidden);
                    if (one instanceof Mob mob) forgets(player, mob);
                });
            }
            return AbilityWheel.Result.DONE;
        }
        if (player.pick(reach, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS) {
            BlockPos at = hit.getBlockPos();
            BlockState state = sl.getBlockState(at);
            Set<BlockPos> blocks = new HashSet<>(List.of(at));
            if (sequence <= 4 && player.isShiftKeyDown()) blocks = HiddenBlocks.connected(sl, at, HOUSE, pos -> built(sl.getBlockState(pos)));
            else for (Direction side : Direction.values()) if (sl.getBlockState(at.relative(side)).getBlock() == state.getBlock() && (state.getBlock() instanceof DoorBlock && side.getAxis().isVertical() || state.getBlock() instanceof ChestBlock && side.getAxis().isHorizontal() && joined(sl, at, at.relative(side)))) blocks.add(at.relative(side));
            Set<BlockPos> those = blocks;
            FoolingFx.hides(all, Vec3.atBottomCenterOf(at), those.size() > 8 ? 6 : 1.2f);
            Hidden hidden = new Hidden(player, sl, until, Vec3.atCenterOf(at), null, true);
            Later.run(sl, FoolingFx.HIDDEN, () -> {
                HiddenBlocks.hide(player, sl, those, one -> one == player || Spells.isFriend(player, one));
                ALL.add(hidden);
                forgets(player, null);
            });
            return AbilityWheel.Result.DONE;
        }
        FoolingFx.hides(all, player.position(), 2);
        ALL.removeIf(one -> one.one == player);
        Hidden hidden = new Hidden(player, sl, until, player.position(), player, false);
        ALL.add(hidden);
        keeps(hidden);
        return AbilityWheel.Result.DONE;
    }

    private static boolean joined(ServerLevel sl, BlockPos one, BlockPos other) { return sl.getBlockState(one).hasProperty(ChestBlock.TYPE) && sl.getBlockState(one).getValue(ChestBlock.TYPE) != ChestType.SINGLE && one.relative(ChestBlock.getConnectedDirection(sl.getBlockState(one))).equals(other); }

    /** Somebody has built it: no earth, no rock, nothing that grows. */
    static boolean built(BlockState state) {
        return !state.isAir() && !state.is(BlockTags.DIRT) && !state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.BASE_STONE_NETHER) && !state.is(BlockTags.SAND) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.REPLACEABLE) && state.getFluidState().isEmpty() && !state.is(Blocks.GRASS_BLOCK) && !state.is(Blocks.GRAVEL) && !state.is(Blocks.BEDROCK);
    }

    private static void forgets(ServerPlayer you, @Nullable Mob hidden) {
        if (FoolPathway.sequenceOf(you) > 0 || hidden == null) return;
        FORGOTTEN.add(hidden.getUUID());
        for (Mob mob : you.level().getEntitiesOfClass(Mob.class, hidden.getBoundingBox().inflate(48), mob -> mob.getTarget() == hidden)) mob.setTarget(null);
    }

    static boolean forgotten(@Nullable LivingEntity who) { return who != null && !FORGOTTEN.isEmpty() && FORGOTTEN.contains(who.getUUID()); }

    /** Nobody but you sees what is hidden: again every second, for whoever has just come. */
    private static void keeps(Hidden one) {
        if (one.one == null) return;
        if (one.one == one.you) {                                                                          // your clothes: your own face and hands stay
            List<Pair<EquipmentSlot, ItemStack>> none = new ArrayList<>();
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) none.add(Pair.of(slot, ItemStack.EMPTY));
            one.sl.getChunkSource().sendToTrackingPlayers(one.you, new ClientboundSetEquipmentPacket(one.you.getId(), none));
        } else if (one.one instanceof LivingEntity body) {
            HiddenBody.hide(body, 30);
            Unnoticed.hide(body, 30);
        } else for (ServerPlayer player : one.sl.players()) if (player != one.you && !Spells.isFriend(one.you, player)) player.connection.send(new ClientboundRemoveEntitiesPacket(one.one.getId()));
        FoolingFx.hiddenLine(one.you, one.one.position(), Math.max(.6f, one.one.getBbHeight()), 24, FoolPathway.tag("hidden", one.one));
    }

    static void shows(Hidden one) {
        ALL.remove(one);
        if (one.blocks) {
            HiddenBlocks.show(one.you);
            ALL.removeIf(other -> other.blocks && other.you == one.you);
        } else if (one.one == one.you) {
            List<Pair<EquipmentSlot, ItemStack>> again = new ArrayList<>();
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) again.add(Pair.of(slot, one.you.getItemBySlot(slot).copy()));
            one.sl.getChunkSource().sendToTrackingPlayers(one.you, new ClientboundSetEquipmentPacket(one.you.getId(), again));
        } else if (one.one instanceof LivingEntity body) {
            HiddenBody.show(body);
            Unnoticed.end(body);
        } else if (one.one instanceof ItemEntity item && item.isAlive()) {                                 // a new one lies there: everybody is told of that
            ItemEntity again = new ItemEntity(one.sl, item.getX(), item.getY(), item.getZ(), item.getItem().copy());
            item.discard();
            one.sl.addFreshEntity(again);
        }
        FoolingFx.foundAgain(Eyes.all(one.sl), one.at, 1);
    }

    static void tick(long time) {
        if (ALL.isEmpty()) return;
        for (Hidden one : List.copyOf(ALL)) {
            boolean gone = one.one != null && (one.one.isRemoved() || one.one instanceof LivingEntity body && !body.isAlive());
            if (gone || one.you.isRemoved()) {
                ALL.remove(one);
                continue;
            }
            if (one.sl.getGameTime() >= one.until || one.one instanceof Player player && player != one.you && player.position().distanceTo(one.stood) > 1.5) shows(one);
            else if (one.one != null && time % 20 == 0) keeps(one);
        }
    }

    /** Somebody touches what is hidden from them: from Sequence 1 on they cannot, before that a blow finds it. True: the blow goes through. */
    static boolean touched(LivingEntity by, Entity what) {
        for (Hidden one : List.copyOf(ALL)) if (one.one == what && what != one.you && by != one.you && !Spells.isFriend(one.you, by)) {
            if (FoolPathway.sequenceOf(one.you) <= 1) return true;
            shows(one);
        }
        return false;
    }

    /** Nobody picks up what they cannot see. */
    static boolean hidesFrom(Player who, ItemEntity item) {
        for (Hidden one : ALL) if (one.one == item) return who != one.you && !Spells.isFriend(one.you, who);
        return false;
    }

    static int many(LivingEntity you) { return (int) ALL.stream().filter(one -> one.you == you).count(); }

    static void forget(LivingEntity who) { for (Hidden one : List.copyOf(ALL)) if (one.you == who) shows(one); }

    static void stops() {
        ALL.clear();
        FORGOTTEN.clear();
    }
}
