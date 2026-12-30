package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.camera.CameraInteractions;
import net.lukario.circleofinevitability.camera.DetachedCamera;
import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Peephole: a tiny Door in a wall, a floor or a ceiling. Your eye goes to the other side while your body stays. The view is a detached camera
 * (preset door_peephole); Eye.of(player) hands it to Keyhole, Slam and the tricks, so they come out of the hole.
 */
final class Peephole {

    static final int DEEP = 16, LOOKS = 600, SAYS = 40;
    static final double NEAR = 5, HAND = 5, HEARS = 16;

    private record Hole(DetachedCamera.Handle view, ServerLevel sl, Vec3 at, Vec3 stood, String tag) {}

    private static final Map<UUID, Hole> HOLES = new HashMap<>();

    private Peephole() {}

    static void init() {
        Eye.addFrom(player -> {
            Hole hole = HOLES.get(player.getUUID());
            return hole == null ? null : hole.view.view().map(view -> new Eye(hole.sl, view.position(), view.direction(), true)).orElse(null);
        });
    }

    static boolean looks(LivingEntity who) { return HOLES.containsKey(who.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        Hole open = HOLES.get(player.getUUID());
        if (open != null) {
            if (sequence == 0) steps(player, open);
            close(player);
            return AbilityWheel.Result.FREE;
        }
        if (Elsewhere.isAway(player)) {
            Elsewhere.back(player);
            return AbilityWheel.Result.FREE;
        }
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult wall = sl.clip(new ClipContext(eye, eye.add(look.scale(NEAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.BLOCK) {
            if (sequence <= 5 && Coordinates.choose(player, "Look out where?", one -> true, one -> looksOut(player, one))) return AbilityWheel.Result.FREE;
            return DoorPathway.refuse(player, "There is no wall here to look through.");
        }
        Direction in = wall.getDirection().getOpposite();
        BlockPos pos = wall.getBlockPos();
        int deep = 0;
        while (deep < DEEP && !sl.getBlockState(pos).getCollisionShape(sl, pos).isEmpty()) {
            pos = pos.relative(in);
            deep++;
        }
        if (!sl.getBlockState(pos).getCollisionShape(sl, pos).isEmpty()) return DoorPathway.refuse(player, "This is thicker than " + DEEP + " blocks.");
        Vec3 step = new Vec3(in.getStepX(), in.getStepY(), in.getStepZ()), out = Vec3.atCenterOf(pos).subtract(step.scale(.35));
        String tag = "door_peephole_" + player.getId();
        var view = DetachedCamera.atHandle(player, "door_peephole", out, (you, seen) -> reaches(you, sl));
        if (view.isEmpty()) return DoorPathway.refuse(player, "The Door does not open here.");
        view.get().letsCast();
        HOLES.put(player.getUUID(), new Hole(view.get(), sl, out, player.position(), tag));
        Eyes eyes = sequence <= 4 ? Eyes.only(player) : Eyes.all(sl);           // from 4 on nobody notices the hole
        DoorsFx.peephole(eyes, wall.getLocation(), wall.getDirection(), LOOKS, tag);
        if (sequence > 4) DoorsFx.peephole(Eyes.allBut(sl, player), Vec3.atCenterOf(pos).subtract(step.scale(.49)), in, LOOKS, tag + "_out");
        return AbilityWheel.Result.DONE;
    }

    /** From Sequence 5 on: out of a Coordinate. It is paid for here, because the list came first. */
    private static void looksOut(ServerPlayer player, Coordinates.Coordinate at) {
        ServerLevel to = at.level(player);
        AbilityWheel.Entry entry = DoorPathway.entry("peephole");
        if (to == null || entry == null || Elsewhere.isAway(player) || !Spells.paySpirituality(player, entry.costFor(player, 1))) return;
        Elsewhere.look(player, to, at.at()).lasts(400).endsOn(Peephole::moves).go();
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Moving brings you back."));
    }

    static boolean moves(ServerPlayer player) {
        var keys = player.getLastClientInput();
        return keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump();
    }

    static void tick(ServerPlayer player) {
        Hole hole = HOLES.get(player.getUUID());
        if (hole == null) return;
        boolean gone = hole.view.view().isEmpty() || hole.view.moves() || player.level() != hole.sl || player.position().distanceToSqr(hole.stood) > 1;
        if (gone) close(player);
    }

    static void close(ServerPlayer player) {
        Hole hole = HOLES.remove(player.getUUID());
        if (hole == null) return;
        hole.view.stop();
        for (String tag : new String[]{hole.tag, hole.tag + "_out"}) {
            Eyes.all(hole.sl).clear(hole.stood, tag);
            Eyes.all(hole.sl).clear(hole.at, tag);
        }
    }

    private static void steps(ServerPlayer player, Hole hole) {
        Eye eye = Eye.of(player);
        Vec3 spot = Teleport.standNear(player, hole.sl, eye.ground(player, 8), 3);
        if (spot != null && Teleport.of(player).ignoringTeleportRoots().fallGuard(100).go(hole.sl, spot)) DoorsFx.comesOut(Eyes.all(hole.sl), spot);
    }

    /** The use key, from Sequence 3 on: your hand on the other side. From 2 on it brings out whoever you take hold of. */
    private static void reaches(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        if (sequence > 3) return;
        Eye eye = Eye.of(player);
        LivingEntity one = eye.anybody(player, HAND);
        if (one != null && sequence <= 2 && !Spells.isBoss(one)) {
            Vec3 spot = Teleport.standNear(one, sl, player.position().add(Spells.flatLook(player).scale(-1.5)), 3);
            if (spot != null && Teleport.of(one).fallGuard(40).go(sl, spot)) DoorsFx.comesOut(Eyes.all(sl), spot);
            return;
        }
        BlockHitResult hit = sl.clip(new ClipContext(eye.at(), eye.at().add(eye.look().scale(HAND)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        DoorsFx.peepholeHand(sequence <= 4 ? Eyes.only(player) : Eyes.all(sl), eye.at(), Direction.getApproximateNearest(eye.look()));
        ItemEntity thing = Spells.nearest(sl.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(hit.getLocation(), hit.getLocation()).inflate(1.5)), hit.getLocation());
        if (thing != null) {
            ItemStack stack = thing.getItem().copy();
            if (player.getInventory().add(stack)) thing.discard();
            else thing.setItem(stack);
            return;
        }
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (Openables.holds(sl, pos, player)) return;
        if (Openables.at(sl, pos, 9) != null && Openables.at(sl, pos, 9).id().equals("chest")) {
            Openables.openChest(player, sl, pos);
            return;
        }
        CameraInteractions.during(player, () -> player.gameMode.useItemOn(player, sl, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit));
    }

    /** From Sequence 4 on you hear what is there: the sound comes to your ear from the same side and as far away. */
    static void hears(PlayLevelSoundEvent.AtPosition event) {
        if (HOLES.isEmpty() || !(event.getLevel() instanceof ServerLevel sl) || event.getSound() == null) return;
        HOLES.forEach((id, hole) -> {
            if (hole.sl != sl || !(sl.getPlayerByUUID(id) instanceof ServerPlayer player) || !DoorPathway.isDoor(player, 4)) return;
            Vec3 from = event.getPosition().subtract(hole.at);
            if (from.length() > HEARS || event.getPosition().distanceTo(player.position()) < HEARS) return;
            Vec3 ear = player.getEyePosition().add(from);
            player.connection.send(new ClientboundSoundPacket(event.getSound(), event.getSource(), ear.x, ear.y, ear.z, event.getNewVolume(), event.getNewPitch(), sl.getRandom().nextLong()));
        });
    }

    static void stops() { HOLES.clear(); }
}
