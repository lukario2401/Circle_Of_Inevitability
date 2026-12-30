package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Blink: you are somewhere else. From Sequence 2 on you are in both places, and the image fights on. */
final class Blink {

    static final GrowthList.Numbers BLOCKS = GrowthList.from(5, 12, 20, 32, 48, 96, 256);
    static final int BANNED = 6, AFTER = 40, IMAGE = 40, BOTH = 120, LATELY = 300;
    static final float TEARS = 10, REPEATS = .3f, CHEAPER = .75f;
    static final double TEAR = 3;

    private static final Map<UUID, Long> SINCE = new HashMap<>();
    /** The last blow of each, to be done again by an image. */
    private static final Map<UUID, Casts.Cast> LAST = new HashMap<>();
    private static final Map<UUID, List<LivingEntity>> IMAGES = new HashMap<>();

    private Blink() {}

    static void init() {
        Spells.addCostScale(player -> justBlinked(player) && DoorPathway.isDoor(player, 4) ? CHEAPER : 1);
        Echo.addSkip(cast -> cast.entry() != null && cast.entry().key().equals("blink"));
        Casts.addListener((caster, sl, cast) -> { if (cast.copyable() && !Echo.isSkipped(cast) && DoorPathway.isDoor(caster, 2)) LAST.put(caster.getUUID(), cast); });
    }

    static boolean justBlinked(Player player) { return !SINCE.isEmpty() && player.level().getGameTime() - SINCE.getOrDefault(player.getUUID(), -1000L) < AFTER; }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        double range = Teleport.canGo(player) && !Teleport.isStopped(player) ? BLOCKS.at(sequence) : BANNED;
        LivingEntity target = Eye.of(player).enemy(player, range);
        Vec3 to = target == null ? aimed(player, sl, range) : behind(player, sl, target);
        if (to == null || to.distanceToSqr(player.position()) < .5) return DoorPathway.refuse(player, "There is no room to step into.");
        Vec3 from = player.position();
        Eyes eyes = Eyes.all(sl);
        blinks(player, sl, to);
        if (target != null) player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
        if (sequence == 0) SpaceFx.blinkOfMany(eyes, from, ring(from, 22, sl), 0);
        SpaceFx.blink(eyes, from, to);
        StandingDoors.leave(player, sl, from, player.getYRot());
        image(player, sl, from, sequence);
        if (sequence == 0) for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(from, from).inflate(24), mob -> mob.getTarget() == player)) mob.setTarget(null);
        SINCE.put(player.getUUID(), sl.getGameTime());
        if (sequence <= 4) for (int i = 0; i <= AFTER; i += 5) Later.run(sl, i, () -> { if (player.isAlive()) Unbound.breakControl(player); });
        if (sequence <= 3) {
            SpaceFx.blinkTears(eyes, to, TEAR);
            for (LivingEntity one : Spells.enemiesAround(player, sl, to, TEAR)) {
                DoorPathway.strike(player, one, Space.grown(player, 3, TEARS), false);
                DoorLocks.open(player, one, Authority.SPACE);
            }
        }
        return AbilityWheel.Result.DONE;
    }

    /** Past every ban, and nothing hits them while they go. */
    static void blinks(LivingEntity one, ServerLevel sl, Vec3 to) {
        Invulnerable.grant(one, 5);
        if (!Teleport.of(one).ignoringTeleportRoots().fallGuard(60).go(sl, to)) Scenes.through(one, sl, to);
    }

    static @Nullable Vec3 behind(LivingEntity who, ServerLevel sl, LivingEntity target) {
        Vec3 back = target.position().subtract(Spells.flatLook(target).scale(target.getBbWidth() / 2 + 1.2));
        return Teleport.fits(who, sl, back) ? back : Teleport.standNear(who, sl, target.position(), 3);
    }

    private static @Nullable Vec3 aimed(ServerPlayer player, ServerLevel sl, double range) {
        Eye eye = new Eye(sl, player.getEyePosition(), player.getLookAngle(), false);
        BlockHitResult hit = eye.block(player, range);
        Vec3 at = hit.getLocation();
        if (hit.getType() == HitResult.Type.MISS) at = at.subtract(0, player.getEyeHeight(), 0);
        else if (hit.getDirection() != Direction.UP) at = at.add(Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(.5)).subtract(0, hit.getDirection() == Direction.DOWN ? player.getBbHeight() : 0, 0);
        for (double back = 0; back < 2; back += .5) {
            Vec3 spot = at.subtract(eye.look().scale(back));
            if (Teleport.fits(player, sl, spot)) return spot;
        }
        return Teleport.standNear(player, sl, at, 3);
    }

    private static List<Vec3> ring(Vec3 middle, int many, ServerLevel sl) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < many; i++) out.add(middle.add(Vec3.directionFromRotation(0, i * 137.5f).scale(1.5 + 8 * Math.sqrt((i + .5) / many))));
        return out;
    }

    /** What stays behind. */
    private static void image(ServerPlayer player, ServerLevel sl, Vec3 at, int sequence) {
        int most = sequence <= 1 ? 6 : 3, lasts = sequence <= 2 ? BOTH : IMAGE;
        List<LivingEntity> all = IMAGES.computeIfAbsent(player.getUUID(), id -> new ArrayList<>());
        all.removeIf(one -> !one.isAlive());
        while (all.size() >= most) FalseBody.end(all.removeFirst());
        LivingEntity image = Tricks.image(player, sl, at, -1, lasts);
        if (image == null) return;
        all.add(image);
        if (lasts > IMAGE) Later.run(sl, 15, () -> repeats(player, sl, image));
    }

    private static void repeats(ServerPlayer player, ServerLevel sl, LivingEntity image) {
        Casts.Cast cast = LAST.get(player.getUUID());
        if (cast == null || cast.age(sl) > LATELY || !image.isAlive() || !Spells.casterStillHere(player, sl)) return;
        LivingEntity target = Spells.nearest(Spells.enemiesAround(player, sl, image.position(), 32), image.position());
        if (target == null) return;
        Vec3 look = target.getBoundingBox().getCenter().subtract(image.getEyePosition()).normalize();
        Echo.standing(player, image.position(), look, () -> Echo.weaker(player, REPEATS, () -> Casts.recast(player, cast)));
    }

    static void forget(UUID who) {
        SINCE.remove(who);
        LAST.remove(who);
        IMAGES.remove(who);
    }

    static void stops() {
        SINCE.clear();
        LAST.clear();
        IMAGES.clear();
    }
}
