package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Scenery;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Conceal a Place: it is split in two, and one half is yours (combat/Seclusion). A hidden building is not seen at all (combat/Scenery.nothing). */
final class Concealing {

    static final int LASTS = 600, BUILDING = 12000, THEM = 200, PLAYER = 120, BOSS = 80;
    static final double AIMS = 24, DOOR = 1.1, SEEN_FROM = 96, STANDS_IN = 8;
    static final GrowthList.Numbers WIDE = GrowthList.from(4, 6, 12, 12, 12, 12), BUILT = GrowthList.from(2, 24, 24, 64);
    private static final String MINE = "door_hidden", GONE = "door_hidden_blocks", CHOSEN = "conceal", HOME = "door_hidden_home";

    /** 'door': where one goes in and out, or null: it walks along with its owner. */
    private record Place(Seclusion half, @Nullable Vec3 door, boolean building) {}
    private static final Map<UUID, Place> PLACES = new HashMap<>();
    /** Whoever has just gone through the Door steps away from it first. */
    private static final Set<UUID> IN_THE_DOOR = new HashSet<>();

    private Concealing() {}

    static boolean stands(Player player) {
        Place place = PLACES.get(player.getUUID());
        return place != null && place.half.ticksLeft() > 0;
    }

    /** Looking at somebody whom a cast would hide: that is a cast of its own, not the end of the half that stands. */
    static boolean atEnemy(ServerPlayer player) { return Eye.of(player).enemy(player, DoorPathway.grownReach(player, 4, AIMS)) != null; }

    static boolean isIn(LivingEntity owner, LivingEntity one) {
        Place place = PLACES.get(owner.getUUID());
        return place != null && place.half.ticksLeft() > 0 && place.half.has(one);
    }

    static void choose(ServerPlayer player) {
        if (!DoorPathway.isDoor(player, 2)) return;
        boolean building = Kept.chosen(player, CHOSEN).equals("building");
        int wide = BUILT.intAt(DoorPathway.sequenceOf(player));
        AbilityList.create("door_conceal").title("What do you hide?").hint("Look at an enemy to hide it instead, away from everybody but you.")
                .row(DoorPathway.icon("conceal_a_place"), "Yourself", "12 blocks, 30 seconds").description("The hidden half walks along with you and your friends.").marked(!building)
                .row(DoorPathway.icon("concealed_room"), "This place", wide + " blocks, " + (wide > 24 ? "until you end it" : "10 minutes")).description("Whatever is built here is gone for everybody else. Whoever walks into it comes out on the far side.").marked(building)
                .onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, CHOSEN, picks.getFirst() == 1 ? "building" : ""); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        LivingEntity target = eye.enemy(player, DoorPathway.grownReach(player, 4, AIMS));
        if (target != null) return them(player, eye.level(), target);
        if (stands(player)) {
            ends(player);
            return AbilityWheel.Result.FREE;
        }
        boolean building = DoorPathway.isDoor(player, 2) && Kept.chosen(player, CHOSEN).equals("building");
        opens(player, level, player.position(), player.getYRot(), building, true);
        return AbilityWheel.Result.DONE;
    }

    // ---------- around you ----------

    private static void opens(ServerPlayer player, ServerLevel sl, Vec3 at, float yaw, boolean building, boolean shows) {
        ends(player);
        int sequence = DoorPathway.sequenceOf(player);
        boolean walks = !building && sequence <= 3, always = building && sequence == 0;
        double radius = building ? BUILT.at(sequence) : WIDE.at(sequence);
        int ticks = always ? Integer.MAX_VALUE / 2 : building ? BUILDING : DoorPathway.grownTime(player, 4, LASTS);
        List<LivingEntity> with = new ArrayList<>(Spells.alliesAround(player, sl, at, radius));
        with.add(player);
        Eyes eyes = Eyes.all(sl);
        if (shows) ConcealmentFx.concealPlace(eyes, at, radius);
        Later.run(sl, shows ? ConcealmentFx.CONCEALED : 1, () -> {
            if (!Spells.casterStillHere(player, sl)) return;
            Seclusion half = Seclusion.at(walks ? player.position() : at, radius).of(with).silent().lasts(ticks);
            if (walks) half.follows(player);
            if (always) half.unmapped();
            half.open(player, sl, MINE);
            Vec3 edge = at.add(Vec3.directionFromRotation(0, yaw).scale(radius - .5)), ground = Spells.groundNear(player, sl, edge, 6);
            Vec3 door = walks ? null : ground == null ? edge : ground;
            PLACES.put(player.getUUID(), new Place(half, door, building));
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(radius + 32), one -> one.getTarget() != null && with.contains(one.getTarget()))) if (!with.contains(mob)) LoseTrack.forget(mob, mob.getTarget());
            if (building) Scenery.at(Scenery.look().nothing(), at.add(0, 1, 0), radius).depth(0).lasts(ticks).seenFrom(SEEN_FROM).seenBy(one -> !half.has(one)).open(player, sl, GONE);
            if (always) {
                CompoundTag home = new CompoundTag();
                home.putString("in", sl.dimension().toString());
                home.putDouble("x", at.x);
                home.putDouble("y", at.y);
                home.putDouble("z", at.z);
                home.putFloat("yaw", yaw);
                Kept.of(player).put(HOME, home);
            }
            seam(player);
        });
    }

    private static String tag(Player player) { return Space.tag("seam", player); }

    /** Only those who know see where it ends, and its Door. */
    private static void seam(ServerPlayer player) {
        Place place = PLACES.get(player.getUUID());
        if (place == null) return;
        Eyes only = Eyes.only(player);
        if (place.door != null) {
            ConcealmentFx.placeEdge(only, place.half.center(), place.half.radius(), 100, tag(player));
            only.at(DoorLook.SHELF.still("half_door", 0, 100).fade(4, 4).tag(tag(player)), place.door, Spells.yawOf(place.half.center().subtract(place.door)));
        }
    }

    static void ends(ServerPlayer player) {
        Kept.of(player).remove(HOME);
        closes(player);
    }

    private static void closes(ServerPlayer player) {
        Place place = PLACES.remove(player.getUUID());
        if (place == null) return;
        boolean open = place.half.ticksLeft() > 0;
        place.half.end();
        Scenery.close(player, GONE);
        Eyes.only(player).clear(place.half.center(), tag(player));
        if (open) ConcealmentFx.revealed(Eyes.all(player.level()), place.half.center(), Math.min(12, place.half.radius()));
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        if (player.tickCount % 40 == 0 && !PLACES.containsKey(player.getUUID())) returns(player, sl);
        Place place = PLACES.isEmpty() ? null : PLACES.get(player.getUUID());
        if (place == null) return;
        if (place.half.ticksLeft() <= 0) {
            closes(player);
            return;
        }
        if (place.door == null) {
            // whoever touches you comes in
            if (player.tickCount % 5 == 0) for (LivingEntity friend : Spells.alliesAround(player, sl, player.position(), 2)) place.half.join(friend);
        } else if (player.tickCount % 2 == 0) {
            passes(player, sl, place, player);
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(place.door, place.door).inflate(3), one -> one != player && one.isAlive() && Spells.isFriend(player, one))) passes(player, sl, place, one);
        }
        if (place.door != null && player.tickCount % 80 == 0) seam(player);
        if (player.tickCount % 5 == 0) leaves(place, sl);
        if (place.building && player.tickCount % 2 == 0) for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place.half.center(), place.half.radius() * 2, place.half.radius() * 2, place.half.radius() * 2), one -> one.isAlive() && !one.isSpectator() && !place.half.has(one)))
            if (one.getY() >= place.half.center().y - 1 && place.half.covers(one.position())) goesRound(place, sl, one);
        if (DoorPathway.isDoor(player, 1) && player.tickCount % 20 == 0) for (LivingEntity one : Spells.livingAround(player, sl, place.half.center(), place.half.radius())) if (place.half.has(one)) hurries(one);
        if (DoorPathway.isDoor(player, 1) && player.tickCount % 20 == 0 && place.half.has(player)) hurries(player);
    }

    /** At Sequence 0 it is there again whenever you are in that world. */
    private static void returns(ServerPlayer player, ServerLevel sl) {
        CompoundTag home = Kept.of(player).getCompoundOrEmpty(HOME);
        if (home.isEmpty() || !home.getStringOr("in", "").equals(sl.dimension().toString()) || !DoorPathway.isDoor(player, 0)) return;
        Vec3 at = new Vec3(home.getDoubleOr("x", 0), home.getDoubleOr("y", 0), home.getDoubleOr("z", 0));
        opens(player, sl, at, home.getFloatOr("yaw", 0), true, false);
    }

    /** In at the Door, and out at the Door. */
    private static void passes(ServerPlayer owner, ServerLevel sl, Place place, LivingEntity one) {
        if (one.position().distanceTo(place.door) > DOOR) {
            if (one.position().distanceTo(place.door) > DOOR + .5) IN_THE_DOOR.remove(one.getUUID());
            return;
        }
        if (!IN_THE_DOOR.add(one.getUUID())) return;
        boolean in = place.half.has(one);
        Vec3 way = place.door.subtract(place.half.center()).multiply(1, 0, 1).normalize(), there = place.door.add(way.scale(in ? 1.6 : -1.6)), spot = Teleport.standNear(one, sl, there, 2);
        if (in) place.half.drop(one);
        else place.half.join(one);
        ConcealmentFx.hiddenDoorOpens(Eyes.only(owner), place.door, Spells.yawOf(way.scale(-1)), 60, Space.tag("seam_door", owner));
        if (spot != null) DoorLocks.takes(one, sl, spot, 60);
    }

    /** Whoever walks over the edge has left it, and comes back only through the Door. */
    private static void leaves(Place place, ServerLevel sl) {
        if (place.door == null) return;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(place.half.center(), place.half.radius() * 2 + 12, place.half.radius() * 2 + 12, place.half.radius() * 2 + 12), LivingEntity::isAlive))
            if (!place.half.covers(one.position())) place.half.drop(one);
    }

    /** There is nothing here: they are on the far side already. */
    private static void goesRound(Place place, ServerLevel sl, LivingEntity one) {
        if (one.isPassenger() || Spells.cannotBeMoved(one)) return;
        Vec3 centre = place.half.center(), from = one.position().subtract(centre).multiply(1, 0, 1);
        if (from.lengthSqr() < .01) from = new Vec3(1, 0, 0);
        boolean deep = from.length() < place.half.radius() - 3;                                    // was here when it was hidden: out where it is nearest
        Vec3 beyond = centre.add(from.normalize().scale((place.half.radius() + 2) * (deep ? 1 : -1))), spot = Spells.groundNear(one, sl, beyond, 24);
        Vec3 there = Teleport.standNear(one, sl, spot == null ? beyond : spot, 6);
        if (there == null || place.half.covers(there)) there = Teleport.standNear(one, sl, centre.add(from.normalize().scale(place.half.radius() + 2)), 8);
        if (there != null && !place.half.covers(there)) DoorLocks.takes(one, sl, there, 100);
    }

    /** From Sequence 1 on time runs twice as fast for your side in there. */
    private static void hurries(LivingEntity one) {
        for (MobEffectInstance effect : Spells.harmfulEffects(one)) {
            if (effect.isInfiniteDuration()) continue;
            one.removeEffect(effect.getEffect());
            if (effect.getDuration() > 21) one.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() - 20, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
        Spells.giveSpirituality(one, Spells.spiritualityRegenOf(one) * 20);
    }

    /** Wounds mend twice as fast there. */
    static float heals(LivingEntity one, float amount) {
        if (PLACES.isEmpty()) return amount;
        for (Map.Entry<UUID, Place> entry : PLACES.entrySet()) if (entry.getValue().half.ticksLeft() > 0 && entry.getValue().half.has(one) && one.level().getPlayerByUUID(entry.getKey()) instanceof ServerPlayer owner && DoorPathway.isDoor(owner, 1)) return amount * 2;
        return amount;
    }

    // ---------- around an enemy ----------

    private static AbilityWheel.Result them(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        int ticks = DoorPathway.holdFor(player, target, "conceal", Spells.isBoss(target) ? BOSS : target instanceof Player ? PLAYER : THEM);
        if (ticks == 0) return DoorPathway.refuse(player, "It has just been hidden.");
        String tag = Space.tag("hidden", target);
        ConcealmentFx.concealPlace(Eyes.all(sl), target.position(), 3);
        Later.run(sl, ConcealmentFx.CONCEALED, () -> {
            if (!target.isAlive() || target.level() != sl || !Spells.casterStillHere(player, sl)) return;
            Seclusion.at(target.position(), STANDS_IN).of(List.of(target)).follows(target).knownTo(one -> one == player).silent().lasts(ticks).open(player, sl, "door_hides_" + target.getId());
            if (target instanceof Mob mob) mob.setTarget(null);
            for (Mob mob : LoseTrack.chasing(target, 48)) LoseTrack.forget(mob, target);
            Vec3 way = player.position().subtract(target.position()).multiply(1, 0, 1), side = way.lengthSqr() < .01 ? new Vec3(1, 0, 0) : way.normalize();
            ConcealmentFx.hiddenDoor(Eyes.only(player), target.position().add(side.scale(target.getBbWidth() / 2 + 1)), Spells.yawOf(side), ticks, tag);
            DoorLocks.open(player, target, Authority.CONCEALMENT);
            net.lukario.circleofinevitability.advancing.Acting.did(player, "enemy_hidden");
            if (target instanceof ServerPlayer victim) victim.sendOverlayMessage(Component.literal("Everybody is gone."));
            Later.run(sl, ticks, () -> { if (target.isAlive() && target.level() == sl) ConcealmentFx.revealed(Eyes.all(sl), target.position(), 3); });
        });
        return AbilityWheel.Result.DONE;
    }

    static void forget(ServerPlayer player) {
        closes(player);
        IN_THE_DOOR.remove(player.getUUID());
    }

    static void stops() {
        PLACES.clear();
        IN_THE_DOOR.clear();
    }
}
