package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.ritual.RitualAltar;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** At home anywhere (Sequence 3), Prayers (Sequence 3) and Ritualistic Magic (Sequence 9). */
final class Home {

    static final int STILL = 40, CALLS_AGAIN = 200, LEADS = 200, BELOW = 8;
    static final double FRIENDS = 8, PRAYS = 128;
    static final float IN_NEED = .3f;

    private record Stands(Vec3 at, int ticks) {}
    private static final Map<UUID, Stands> STANDS = new HashMap<>();
    /** The last ground under their feet. */
    private static final Map<UUID, Vec3> GROUND = new HashMap<>();
    /** Who has heard whom, until when. */
    private static final Map<UUID, Map<UUID, Long>> HEARD = new HashMap<>();

    private Home() {}

    static void init() {
        RitualAltar.addRank(player -> DoorPathway.isDoor(player, 9) ? 1 : 0);
        RitualAltar.addOpenSky(player -> DoorPathway.isDoor(player, 4));
    }

    // ---------- At home anywhere ----------

    /** The Sequence they are at home by: their own, or from Sequence 1 on that of a friend within 8 blocks. 10: they are not. */
    static int by(LivingEntity one) {
        if (one instanceof ServerPlayer && DoorPathway.isDoor(one, 3)) return DoorPathway.sequenceOf(one);
        if (one.level() instanceof ServerLevel sl) for (ServerPlayer host : sl.players()) if (host != one && host.isAlive() && host.distanceTo(one) <= FRIENDS && DoorPathway.isDoor(host, 1) && Spells.isFriend(host, one)) return DoorPathway.sequenceOf(host);
        return 10;
    }

    /** Water, cold, hot ground and the void do nothing to them, and from Sequence 2 on lava. */
    static boolean harmless(LivingEntity one, DamageSource source) {
        boolean lava = source.is(DamageTypes.LAVA) || source.is(DamageTypes.ON_FIRE) && one.isInLava();
        boolean falls = source.is(DamageTypes.FELL_OUT_OF_WORLD);
        if (!lava && !falls && !source.is(DamageTypes.DROWN) && !source.is(DamageTypes.FREEZE) && !source.is(DamageTypes.HOT_FLOOR) && !source.is(DamageTypes.DRY_OUT)) return false;
        int by = by(one);
        if (by > (lava ? 2 : 3)) return false;
        if (falls && one.getY() < one.level().getMinY()) comesBack(one);
        return true;
    }

    /** Whoever falls out of the world steps out of a Door above it. */
    static void comesBack(LivingEntity one) {
        if (!(one.level() instanceof ServerLevel sl)) return;
        Vec3 ground = GROUND.get(one.getUUID());
        if (ground == null || ground.distanceTo(one.position()) > 512 || !net.lukario.circleofinevitability.combat.Teleport.fits(one, sl, ground) || !holds(sl, ground)) {
            BlockPos top = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, one.blockPosition());
            ground = top.getY() > sl.getMinY() ? Vec3.atBottomCenterOf(top) : SafeSpots.nearest(one, sl, new Vec3(one.getX(), sl.getSeaLevel(), one.getZ()), 24, true);
        }
        if (ground == null) {                                                                  // nothing but emptiness: the middle of this world
            BlockPos middle = sl.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, sl.getRespawnData().pos());
            ground = Vec3.atBottomCenterOf(middle.getY() > sl.getMinY() ? middle : sl.getRespawnData().pos());
        }
        if (!DoorLocks.takes(one, sl, ground, 100)) return;
        one.setDeltaMovement(Vec3.ZERO);
        one.hurtMarked = true;
        DoorsFx.stands(Eyes.all(sl), DoorsFx.standing(Math.min(3, DoorPathway.sequenceOf(one)), one.getId()), ground, one.getYRot() + 180, 40, "door_back_" + one.getId());
        DoorsFx.comesOut(Eyes.all(sl), ground);
    }

    private static boolean holds(ServerLevel sl, Vec3 feet) { return !sl.getBlockState(BlockPos.containing(feet).below()).getCollisionShape(sl, BlockPos.containing(feet).below()).isEmpty(); }

    /** Every player, every tick. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        int by = player.tickCount % 5 == 0 || player.getY() < sl.getMinY() ? by(player) : -1;
        if (by >= 0 && by <= 3) {
            player.setAirSupply(player.getMaxAirSupply());
            player.setTicksFrozen(0);
            if (by <= 2 && player.isInLava()) player.clearFire();
            if (player.onGround() && holds(sl, player.position())) GROUND.put(player.getUUID(), player.position());
            if (player.getY() < sl.getMinY() - BELOW) comesBack(player);
        }
        if (!DoorPathway.isDoor(player, 3)) {
            if (!STANDS.isEmpty()) STANDS.remove(player.getUUID());
            return;
        }
        Stands before = STANDS.get(player.getUUID());
        boolean still = before != null && before.at.distanceToSqr(player.position()) < 1.0E-3;
        STANDS.put(player.getUUID(), new Stands(player.position(), still ? before.ticks + 1 : 0));
        if (isUnseen(player) && player.tickCount % 10 == 0) for (Mob mob : LoseTrack.chasing(player, 48)) if (cannotSee(mob, player)) LoseTrack.forget(mob, player);
        if (player.tickCount % 20 == 0) prays(player, sl);
    }

    /** They have stood still for two seconds. */
    static boolean isUnseen(LivingEntity one) {
        Stands now = STANDS.isEmpty() ? null : STANDS.get(one.getUUID());
        return now != null && now.ticks >= STILL;
    }

    /** ...and creatures do not see them, but for the ones that are stronger. */
    static boolean cannotSee(LivingEntity mob, @Nullable LivingEntity one) { return one != null && isUnseen(one) && Beyonders.sequenceOf(mob) >= Beyonders.sequenceOf(one); }

    /** A blow shows where they are. */
    static void moves(LivingEntity one) { STANDS.remove(one.getUUID()); }

    // ---------- Prayers ----------

    private static void prays(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        long now = sl.getServer().overworld().getGameTime();
        for (ServerPlayer friend : sl.getServer().getPlayerList().getPlayers()) {
            if (friend == player || !friend.isAlive() || friend.isSpectator() || friend.getHealth() >= friend.getMaxHealth() * IN_NEED) continue;
            if (sequence > 0 && friend.level() != sl || sequence > 2 && friend.distanceTo(player) > PRAYS || !Spells.isFriend(player, friend)) continue;
            Map<UUID, Long> heard = HEARD.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
            if (heard.getOrDefault(friend.getUUID(), 0L) > now) continue;
            heard.put(friend.getUUID(), now + CALLS_AGAIN);
            FormsFx.prayer(player, friend);
            Travels.pins(player, friend, friend.getGameProfile().name() + ", in need", LEADS);
            Spells.tell(player, Component.literal(friend.getGameProfile().name() + " is in need. For 10 seconds a Traveler's Door leads there."));
        }
    }

    static void forget(UUID who) {
        STANDS.remove(who);
        GROUND.remove(who);
        HEARD.remove(who);
    }

    static void stops() {
        STANDS.clear();
        GROUND.clear();
        HEARD.clear();
    }
}
