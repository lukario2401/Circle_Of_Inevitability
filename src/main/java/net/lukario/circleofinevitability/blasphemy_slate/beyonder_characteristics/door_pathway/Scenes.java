package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Replicate a Scene: you are at a remembered place with everybody around you, or that place is here for a while (combat/BorrowedBlocks). */
final class Scenes {

    static final double WITH = 8, AIMS = 64;
    static final GrowthList.Numbers WIDE = GrowthList.from(2, 16, 24, 48), LASTS = GrowthList.from(2, 600, 900, 900);
    private static final List<String> HOW = List.of("go", "bring", "keep");

    private Scenes() {}

    static void choose(ServerPlayer player) {
        List<Coordinates.Coordinate> all = Coordinates.all(player);
        if (all.isEmpty()) {
            Spells.tell(player, Component.literal("It needs a Coordinate. Write one down with key 5."));
            return;
        }
        String now = Kept.chosen(player, "scene");
        List<String> rows = new ArrayList<>();
        AbilityList list = AbilityList.create("door_scene").title("Which place?");
        for (Coordinates.Coordinate one : all) for (String how : HOW) {
            if (!how.equals("go") && !Config.doorScenesMoveBlocks || how.equals("keep") && !DoorPathway.isDoor(player, 0)) continue;
            String row = how + "|" + one.name();
            list.row(DoorPathway.icon(how.equals("go") ? "scene_go_there" : "scene_bring_here"), one.name(), how.equals("go") ? "Go there" : how.equals("bring") ? "Bring it here" : "Bring it here for good").description(one.where()).marked(row.equals(now));
            rows.add(row);
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "scene", rows.get(picks.getFirst())); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        String[] chosen = Kept.chosen(player, "scene").split("\\|", 2);
        Coordinates.Coordinate place = chosen.length < 2 ? null : Coordinates.named(player, chosen[1]);
        ServerLevel to = place == null ? null : place.level(player);
        if (to == null) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        return chosen[0].equals("go") ? goes(player, sl, place, to) : brings(player, sl, place, to, chosen[0].equals("keep") && DoorPathway.isDoor(player, 0));
    }

    /** Everybody within 8 blocks, enemies too, and nothing can forbid it. */
    private static AbilityWheel.Result goes(ServerPlayer player, ServerLevel sl, Coordinates.Coordinate place, ServerLevel to) {
        SafeSpots.load(to, place.at(), 12);
        Eyes eyes = Eyes.all(sl);
        String tag = "door_scene_" + player.getId();
        ReplicationFx.sceneGo(eyes, player.position().add(Spells.flatLook(player).scale(2)), player.getYRot() + 180, 40, tag);
        Later.run(sl, ReplicationFx.SCENE_ENTERED, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            Vec3 from = player.position();
            List<LivingEntity> all = new ArrayList<>(sl.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(WITH), one -> one != player && one.isAlive() && !one.isSpectator() && !one.isPassenger() && one.distanceTo(player) <= WITH && !(Spells.isBoss(one) && Spells.cannotBeMoved(one))));
            all.add(player);
            for (LivingEntity one : all) {
                Vec3 there = place.at().add(one.position().subtract(from)), spot = Teleport.fits(one, to, there) ? there : Teleport.standNear(one, to, there, 6);
                through(one, to, spot == null ? place.at() : spot);
            }
            DoorsFx.comesOut(Eyes.all(to), place.at());
        });
        return AbilityWheel.Result.DONE;
    }

    /** Through every ban, wall and distance. */
    static void through(LivingEntity one, ServerLevel to, Vec3 there) {
        if (one.level() == to) one.teleportTo(there.x, there.y, there.z);
        else one.teleport(new TeleportTransition(to, there, Vec3.ZERO, one.getYRot(), one.getXRot(), TeleportTransition.DO_NOTHING));
        FallGuard.protect(one, 60);
    }

    private static AbilityWheel.Result brings(ServerPlayer player, ServerLevel sl, Coordinates.Coordinate place, ServerLevel to, boolean forGood) {
        if (!Config.doorScenesMoveBlocks) return DoorPathway.refuse(player, "Scenes cannot be brought here on this server. You can still go there.");
        int sequence = DoorPathway.sequenceOf(player), ticks = LASTS.intAt(sequence);
        double radius = WIDE.at(sequence);
        Vec3 aimed = sequence <= 1 ? Eye.of(player).ground(player, AIMS) : null, centre = aimed == null || aimed.distanceTo(player.position()) < 3 ? player.position() : aimed;
        if (to == sl && place.at().distanceTo(centre) < 1) return DoorPathway.refuse(player, "That place is here already.");
        String tag = "door_scene_" + player.getId();
        Eyes eyes = Eyes.all(sl);
        if (BorrowedBlocks.lend(player, sl, centre, radius, to, place.at(), forGood ? BorrowedBlocks.FOR_GOOD : ticks) == 0) return DoorPathway.refuse(player, "Nothing here can be another place.");
        ReplicationFx.sceneBring(eyes, centre, radius, forGood ? 60 : ticks, tag);
        // it is your memory: it does not harm you and yours
        for (LivingEntity one : Spells.alliesAround(player, sl, centre, radius)) shelters(one, ticks);
        shelters(player, ticks);
        for (LivingEntity one : Spells.enemiesAround(player, sl, centre, radius)) DoorLocks.open(player, one, Authority.REPLICATION);
        net.lukario.circleofinevitability.advancing.Acting.did(player, "scene_brought");
        if (!forGood) Later.run(sl, ticks, () -> ReplicationFx.sceneEnds(eyes, centre, radius, tag));
        return AbilityWheel.Result.DONE;
    }

    private static void shelters(LivingEntity one, int ticks) {
        one.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, ticks, 0, true, false, true));
        one.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ticks, 0, true, false, true));
        FallGuard.protect(one, ticks);
    }
}
