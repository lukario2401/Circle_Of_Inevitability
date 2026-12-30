package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Whereabouts;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The Star Key: name anything, and the stars point at it. Press again, and a Door opens there. */
final class StarKey {

    static final int POINTS = 1200;

    private record Pointed(Whereabouts.Found found, long until) {}

    private static final Map<UUID, Pointed> POINTED = new HashMap<>();

    private StarKey() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        Pointed last = POINTED.get(player.getUUID());
        if (last != null && last.until > sl.getGameTime()) {
            if (DoorPathway.sequenceOf(player) > 0 || last.found.kind() == Whereabouts.Kind.BIOME || last.found.kind() == Whereabouts.Kind.STRUCTURE) goesThere(player, last.found);
            else AbilityList.create("door_star_key").title(last.found.name())
                    .row(DoorPathway.icon("star_key"), "A Door to it", "for you and your friends")
                    .row(DoorPathway.icon("object_manipulation"), "Bring it here", "the key turned the other way round")
                    .row(DoorPathway.icon("crystal_ball"), "Look for something else", "")
                    .onPick((you, picks) -> {
                        if (picks.isEmpty()) return;
                        if (picks.getFirst() == 0) goesThere(you, last.found);
                        else if (picks.getFirst() == 1) comesHere(you, last.found);
                        else asks(you);
                    }).open(player);
            return AbilityWheel.Result.FREE;
        }
        asks(player);
        return AbilityWheel.Result.FREE;
    }

    private static void asks(ServerPlayer player) {
        AbilityTextPrompt.create("door_star_key_name").title("What are the stars to point at?").hint("a player, a creature, a block, a thing you lost").otherwise((you, level, text) -> finds(you, text)).open(player);
    }

    static void finds(ServerPlayer player, String name) {
        AbilityWheel.Entry entry = DoorPathway.entry("star_key");
        if (entry == null || !DoorPathway.isDoor(player, 1)) return;
        Whereabouts.find(player, name, 1.0E7, true, Whereabouts.EVERYTHING, found -> {
            if (found == null) {
                Spells.tell(player, Component.literal("The stars point nowhere: there is no " + name + "."));
                return;
            }
            if (!Spells.paySpirituality(player, entry.costFor(player, 1))) return;
            ServerLevel sl = player.level();
            Vec3 way = found.level() == sl ? found.at().subtract(player.getEyePosition()) : new Vec3(0, 1, 0);
            PositionFx.starKey(Eyes.all(sl), player, way.normalize(), 80, "door_star_key_" + player.getId());
            POINTED.put(player.getUUID(), new Pointed(found, sl.getGameTime() + POINTS));
            Trails.leads(player, found.level(), found.at());
            Spells.tell(player, Component.literal(found.name() + ": " + (found.distance() < 0 ? "in " + found.level().dimension().identifier().getPath().replace('_', ' ') + ", " : Math.round(found.distance()) + " blocks away, ")
                    + BlockPos.containing(found.at()).toShortString() + ". Use the key again for a Door."));
        });
    }

    private static Vec3 now(Whereabouts.Found found) { return found.entity() != null && found.entity().isAlive() ? found.entity().position() : found.at(); }

    private static void goesThere(ServerPlayer player, Whereabouts.Found found) {
        ServerLevel to = found.entity() != null && found.entity().isAlive() ? (ServerLevel) found.entity().level() : found.level();
        Vec3 there = now(found);
        SafeSpots.load(to, there);
        if (found.kind() == Whereabouts.Kind.BIOME || found.kind() == Whereabouts.Kind.STRUCTURE)
            there = Vec3.atBottomCenterOf(to.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(there)));
        Vec3 spot = SafeSpots.nearest(player, to, there, 6, true);
        if (spot == null) spot = Teleport.standNear(player, to, there, 6);
        if (spot == null) {
            Spells.tell(player, Component.literal("There is no room for a Door there."));
            return;
        }
        Passages.Passage door = StandingDoors.far(player, player.level(), player.position().add(Spells.flatLook(player).scale(2)), player.getYRot() + 180, to, spot);
        DoorsFx.stands(Eyes.all(player.level()), DoorsFx.standing(DoorPathway.sequenceOf(player), door.at.hashCode()), door.at, door.yaw, door.ticksLeft(), door.tag);
        POINTED.remove(player.getUUID());
    }

    /** Sequence 0: the key turned round. */
    private static void comesHere(ServerPlayer player, Whereabouts.Found found) {
        ServerLevel sl = player.level();
        Vec3 here = player.position().add(Spells.flatLook(player).scale(2.5));
        POINTED.remove(player.getUUID());
        Entity one = found.entity();
        if (one instanceof ItemEntity item && item.isAlive()) {
            ItemStack stack = item.getItem().copy();
            item.discard();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        } else if (one instanceof LivingEntity body && body.isAlive()) {
            Vec3 spot = Teleport.standNear(body, sl, here, 4);
            if (spot != null) DoorLocks.moves(body, () -> Teleport.of(body).ignoringTeleportRoots().fallGuard(40).goTo(sl, spot));
        } else {
            BlockPos pos = BlockPos.containing(found.at());
            var state = found.level().getBlockState(pos);
            if (state.isAir() || state.getDestroySpeed(found.level(), pos) < 0 || !found.level().mayInteract(player, pos) || !player.mayBuild()) {
                Spells.tell(player, Component.literal("It does not come."));
                return;
            }
            for (ItemStack drop : net.minecraft.world.level.block.Block.getDrops(state, found.level(), pos, found.level().getBlockEntity(pos), player, new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE)))
                if (!player.getInventory().add(drop)) player.drop(drop, false);
            found.level().destroyBlock(pos, false);
        }
        DoorsFx.comesOut(Eyes.all(sl), here);
    }

    static void forget(UUID who) { POINTED.remove(who); }
}
