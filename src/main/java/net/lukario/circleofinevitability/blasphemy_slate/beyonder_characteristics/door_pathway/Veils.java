package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Elsewhere;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Dimension Sight: a round veil that shows another place. Whoever looks through it casts as if they stood there (combat/Elsewhere). */
final class Veils {

    static final int LASTS = 600, MOST = 3;
    static final String KIND = "door_veil";
    /** Whoever looks through one now. */
    private static final Map<UUID, Boolean> LOOKS = new HashMap<>();

    /** What flies into a veil comes out where it leads. Nobody walks through it. */
    private static final Passages.Kind VEIL = Passages.kind(KIND).lasts(LASTS).most(owner -> DoorPathway.isDoor(owner, 0) ? MOST : 1).staysWithoutOwner()
            .carries((door, one) -> one instanceof Projectile).turnsEnemyShots(owner -> DoorPathway.isDoor(owner, 0))
            .onPass((door, one, exit) -> PositionFx.throughVeil(Eyes.all((ServerLevel) one.level()), one.position()))
            .look(new Passages.Look() {
                @Override public void ends(Passages.Passage door) { Eyes.all(door.level).clear(door.at, door.tag); }
            });

    private Veils() {}

    static void choose(ServerPlayer player) {
        boolean worlds = DoorPathway.isDoor(player, 1);
        List<String> names = new ArrayList<>();
        AbilityList list = AbilityList.create("door_veil").title("Where does the veil look?");
        String now = player.getPersistentData().getStringOr("door_veil", "");
        for (var one : Coordinates.all(player)) if (worlds || one.isIn(player.level())) {
            list.row(DoorPathway.icon("coordinate"), one.name(), one.where()).marked(one.name().equals(now));
            names.add(one.name());
        }
        Entity found = CrystalBall.found(player);
        if (found != null && (worlds || found.level() == player.level())) {
            list.row(DoorPathway.icon("ask_where_are_they"), found.getName().getString(), "found with the Crystal Ball").marked(now.equals("@"));
            names.add("@");
        }
        if (names.isEmpty()) {
            Spells.tell(player, Component.literal("It needs a Coordinate, or somebody the Crystal Ball has found."));
            return;
        }
        list.onPick((you, picks) -> { if (!picks.isEmpty()) you.getPersistentData().putString("door_veil", names.get(picks.getFirst())); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (Elsewhere.isAway(player)) {
            Elsewhere.back(player);
            return AbilityWheel.Result.FREE;
        }
        boolean worlds = DoorPathway.isDoor(player, 1);
        String name = player.getPersistentData().getStringOr("door_veil", "");
        Entity found = name.equals("@") ? CrystalBall.found(player) : null;
        Coordinates.Coordinate place = Coordinates.all(player).stream().filter(one -> one.name().equals(name)).findFirst().orElse(null);
        ServerLevel to = found != null ? (ServerLevel) found.level() : place == null ? null : place.level(player);
        if (to == null || to != sl && !worlds) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        Vec3 there = found != null ? found.position().add(Spells.flatLook(found).scale(-3)) : place.at();
        Vec3 at = player.position().add(Spells.flatLook(player).scale(2.2));
        float yaw = player.getYRot() + 180;
        int ticks = DoorPathway.grownTime(player, 2, LASTS);
        Passages.Passage veil = VEIL.open(player, sl, at, yaw, ticks).leadsTo(to, there);
        PositionFx.veil(Eyes.all(sl), at, yaw, ticks, veil.tag);
        Later.run(sl, PositionFx.VEIL_OPEN, () -> { if (Spells.casterStillHere(player, sl) && veil.stands()) looks(player, to, there, veil); });
        Later.repeat(sl, 5, ticks, tick -> {
            if (!veil.stands()) return false;
            for (LivingEntity one : Spells.alliesAround(player, sl, at, 1.4)) if (one instanceof ServerPlayer friend && !Elsewhere.isAway(friend)) looks(friend, to, there, veil);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    private static void looks(ServerPlayer one, ServerLevel to, Vec3 there, Passages.Passage veil) {
        LOOKS.put(one.getUUID(), true);
        if (!Elsewhere.look(one, to, there).lasts(veil.ticksLeft()).endsOn(Peephole::moves).onBack(() -> LOOKS.remove(one.getUUID())).go()) LOOKS.remove(one.getUUID());
        else one.sendOverlayMessage(Component.literal("Moving brings you back."));
    }

    /** From Sequence 1 on: strike somebody in the picture, and they are pulled out of it. */
    static boolean pulls(ServerPlayer player, Entity target) {
        if (!LOOKS.containsKey(player.getUUID()) || !Elsewhere.isAway(player) || !(target instanceof LivingEntity one) || !DoorPathway.isDoor(player, 1)) return false;
        ServerLevel home = Elsewhere.homeLevel(player);
        Vec3 at = Elsewhere.home(player);
        if (home == null || at == null || Spells.isBoss(one) && Spells.cannotBeMoved(one)) return false;
        Vec3 spot = Teleport.standNear(one, home, at.add(Spells.flatLook(player).scale(2.5)), 4);
        if (spot == null) return false;
        PositionFx.throughVeil(Eyes.all((ServerLevel) one.level()), one.position());
        boolean[] went = {false};
        DoorLocks.moves(one, () -> went[0] = Teleport.of(one).ignoringTeleportRoots().fallGuard(40).goTo(home, spot));
        if (went[0]) PositionFx.throughVeil(Eyes.all(home), spot);
        return went[0];
    }

    static void stops() { LOOKS.clear(); }
}
