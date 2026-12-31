package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.LightsOut;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The end of key 1: Nightfall, Eternal Rest, Reap, and the Destination of All Things. */
final class Endings {

    static final int NIGHT = 2400, WORLD = 12000, LOOKS = 40, REST_PLAYER = 120, REST_BOSS = 200, FOR_EVER = 1 << 30, GROWS = 120, COMES_OUT = 400;
    static final double FALLS = 96, REST_REACH = 48, REAPS = 48, FROM = 4, TO = 24;
    static final float REAP = 250, TENTH = .1f, REST_COSTS = .05f, EATS = 50;
    private static final List<EntityType<? extends Mob>> OF_THE_NIGHT = List.of(EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SPIDER);

    private record Fallen(LivingEntity you, ServerLevel level, Vec3 at, double radius, long until, String tag) {
        boolean has(LivingEntity one) { return one.level() == level && one.position().subtract(at).horizontalDistance() <= radius; }
    }

    private static final Map<UUID, Fallen> NIGHTS = new HashMap<>();
    private static final Set<UUID> SHOWN = new HashSet<>();
    /** Whoever a scythe takes: nothing brings them back. */
    static final Set<UUID> REAPED = new HashSet<>();

    private Endings() {}

    // ---------- Nightfall ----------

    static AbilityWheel.Result nightfall(ServerPlayer player, ServerLevel sl) {
        falls(player, sl, DarknessPathway.sequenceOf(player) == 0);
        return AbilityWheel.Result.DONE;
    }

    static boolean isNight(LivingEntity you) { return NIGHTS.containsKey(you.getUUID()); }

    static void falls(LivingEntity player, ServerLevel sl, boolean world) {
        double radius = world ? 1e7 : FALLS;
        int ticks = world ? WORLD : NIGHT;
        String tag = DarknessPathway.tag("nightfall", player);
        Vec3 at = player.position();
        NightFx.nightfall(Eyes.all(sl), player, Math.min(radius, 128), ticks, tag);
        Later.run(sl, NightFx.NIGHT_FALLS, () -> {
            if (!player.isAlive()) return;
            NIGHTS.put(player.getUUID(), new Fallen(player, sl, at, radius, sl.getGameTime() + ticks, tag));
            for (ServerLevel level : world ? sl.getServer().getAllLevels() : List.of(sl)) Nocturnality.forceNight(level, at, world ? 1e8 : radius, ticks);
            if (!net.lukario.circleofinevitability.Config.darknessPutsOutLights) return;
            int seen = 0;
            for (BlockPos pos : LightsOut.near(sl, at, FALLS, 1024)) if (LightsOut.out(player, sl, pos, ticks) && seen++ < 48) NightFx.lampSpark(Eyes.all(sl), Vec3.atCenterOf(pos), Math.min(ticks, 1200), tag);
        });
    }

    /** The monsters of the night leave you alone, as long as you have not struck them. */
    static boolean leavesAlone(LivingEntity mob, @Nullable LivingEntity target) {
        if (NIGHTS.isEmpty() || target == null || !(NIGHTS.get(target.getUUID()) instanceof Fallen night) || !(mob instanceof Enemy) || Spells.isBoss(mob)) return false;
        return night.has(mob) && !net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs.isBeyonder(mob) && !Provoked.within(mob, target, 600);
    }

    private static void nights(ServerLevel sl) {
        for (Fallen night : List.copyOf(NIGHTS.values())) {
            if (night.level != sl) continue;
            if (sl.getGameTime() >= night.until) {
                NIGHTS.remove(night.you.getUUID());
                NightFx.nightEnds(Eyes.all(sl), night.you.position().add(0, 30, 0), night.tag);
                continue;
            }
            if (sl.getGameTime() % COMES_OUT == 0 && sl.getDifficulty() != Difficulty.PEACEFUL) comesOut(night, sl);
        }
        Set<UUID> dark = new HashSet<>();
        for (Fallen night : NIGHTS.values()) for (ServerPlayer one : sl.players()) if (night.radius > 1e6 || night.has(one)) dark.add(one.getUUID());
        for (ServerPlayer one : sl.players()) if (DarknessAscension.isNow(sl.getServer()) || DarknessPermissions.isTheirNight(one)) dark.add(one.getUUID());
        for (ServerPlayer one : sl.players()) if (dark.contains(one.getUUID())) Nocturnality.showNight(one);
        for (ServerPlayer one : sl.players()) if (!dark.contains(one.getUUID()) && SHOWN.contains(one.getUUID())) Nocturnality.showTrueSky(one);
        sl.players().forEach(one -> { if (dark.contains(one.getUUID())) SHOWN.add(one.getUUID()); else SHOWN.remove(one.getUUID()); });
    }

    private static void comesOut(Fallen night, ServerLevel sl) {
        for (int i = 0; i < 3; i++) {
            Vec3 spot = SafeSpots.randomStandSpot(sl, night.you.position(), 16, 32, sl.getRandom());
            if (spot != null) OF_THE_NIGHT.get(sl.getRandom().nextInt(OF_THE_NIGHT.size())).spawn(sl, BlockPos.containing(spot), EntitySpawnReason.EVENT);
        }
    }

    // ---------- Eternal Rest ----------

    /** The key wakes whom you look at, if they rest because of you. */
    static boolean wakes(ServerPlayer player) { return player.level() instanceof ServerLevel sl && resting(player, sl) != null; }

    private static @Nullable LivingEntity resting(ServerPlayer player, ServerLevel sl) {
        return Spells.aimLiving(player, sl, REST_REACH, false, any -> Sleepers.of(any) instanceof Sleepers.Sleep sleep && sleep.by == player && sleep.locked && sleep.left() > REST_BOSS + 20);
    }

    static AbilityWheel.Result eternalRest(ServerPlayer player, ServerLevel sl) {
        if (resting(player, sl) instanceof LivingEntity one) {
            Sleepers.wake(one);
            NightFx.restEnds(Eyes.all(sl), one.position(), DarknessPathway.tag("rest", one));
            return AbilityWheel.Result.FREE;
        }
        LivingEntity target = Spells.aimEnemy(player, sl, REST_REACH);
        if (target == null) return DarknessPathway.refuse(player, "Look at the enemy that shall rest.");
        if (!Tide.canGoUnder(target)) return DarknessPathway.refuse(player, "It never sleeps.");
        Later.repeat(sl, 4, LOOKS + 1, tick -> {
            if (!player.isAlive() || !target.isAlive() || target.level() != sl || Spells.aimEnemy(player, sl, REST_REACH + 8) != target) return false;
            NightFx.restComes(Eyes.all(sl), target, tick / (double) LOOKS);
            if (tick >= LOOKS) rests(player, sl, target);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    static void rests(LivingEntity you, ServerLevel sl, LivingEntity target) {
        boolean great = DarknessPathway.great(target);
        int ticks = target instanceof Player ? REST_PLAYER : great ? REST_BOSS : FOR_EVER;
        if (great) ticks = DarknessPathway.holdFor(target, "eternal_rest", ticks);
        Sleepers.Sleep sleep = ticks == 0 ? null : Sleepers.put(you, target, ticks, false);
        if (sleep == null) return;
        sleep.locked = true;
        sleep.deaf = Long.MAX_VALUE;
        String tag = DarknessPathway.tag("rest", target);
        NightFx.eternalRest(Eyes.all(sl), target, target.getYRot(), great ? ticks : 1200, tag);
        Later.repeat(sl, 20, ticks, tick -> {
            if (!target.isAlive() || Sleepers.of(target) != sleep) return false;
            if (!great) {
                if (tick > 0 && tick % 1180 == 0) NightFx.eternalRest(Eyes.all(sl), target, target.getYRot(), 1200, tag);
            } else if (tick > 0) BlackHair.quietly(() -> DarknessPathway.strikeFlat(you, target, target.getMaxHealth() * REST_COSTS, DarknessPathway.How.TRUE));
            return true;
        }, () -> NightFx.restEnds(Eyes.all(sl), target.position(), tag));
    }

    // ---------- Reap ----------

    static AbilityWheel.Result reap(ServerPlayer player, ServerLevel sl) {
        reaps(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void reaps(LivingEntity you, ServerLevel sl) {
        NightFx.reapWindup(Eyes.all(sl), you);
        Later.run(sl, NightFx.REAP_SWINGS, () -> {
            if (!you.isAlive() || you.level() != sl) return;
            NightFx.reap(Eyes.all(sl), you, REAPS);
            Later.run(sl, NightFx.REAPS, () -> {
                if (!you.isAlive() || you.level() != sl) return;
                Vec3 way = Spells.flatLook(you);
                for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), REAPS)) {
                    if (one.position().subtract(you.position()).dot(way) < -1) continue;
                    NightFx.reaped(Eyes.all(sl), one);
                    REAPED.add(one.getUUID());
                    try {
                        DarknessPathway.strikeFlat(you, one, REAP, DarknessPathway.How.TRUE);
                        if (one.isAlive() && !DarknessPathway.great(one) && one.getHealth() < one.getMaxHealth() * TENTH) Spells.execute(you, one);
                    } finally {
                        REAPED.remove(one.getUUID());
                    }
                }
            });
        });
    }

    // ---------- The Destination of All Things ----------

    static AbilityWheel.Result destination(ServerPlayer player, ServerLevel sl) {
        Vec3 at = player.position();
        String tag = DarknessPathway.tag("destination", player);
        NightFx.destination(Eyes.all(sl), at.add(0, 1, 0), FROM, TO, GROWS, tag);
        Later.repeat(sl, 2, GROWS, tick -> {
            if (!player.isAlive()) return false;
            double radius = NightFx.destinationRadius(FROM, TO, GROWS, tick);
            for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(radius), one -> one.position().distanceTo(at) <= radius && one.getOwner() != player)) {
                NightFx.destinationEats(Eyes.all(sl), shot.position(), at);
                shot.discard();
            }
            if (tick % 10 != 0) return true;
            for (LivingEntity one : Spells.enemiesAround(player, sl, at, radius)) {
                BlackHair.quietly(() -> DarknessPathway.strikeFlat(player, one, EATS / 2, DarknessPathway.How.TRUE));
                if (tick % 20 == 0 && one.isAlive()) Tide.raise(player, one, 1);
            }
            if (tick % 20 != 0) return true;
            // they are not hurt, but they sink like everybody else
            for (LivingEntity one : Spells.alliesAround(player, sl, at, radius)) Tide.raiseAnybody(player, one, 1);
            if (net.lukario.circleofinevitability.Config.darknessPutsOutLights) for (BlockPos pos : LightsOut.near(sl, at, radius, 64)) if (LightsOut.out(player, sl, pos, 1200)) NightFx.destinationEats(Eyes.all(sl), Vec3.atCenterOf(pos), at);
            return true;
        }, () -> NightFx.destinationEnds(Eyes.all(sl), at.add(0, 1, 0), TO, tag));
        Later.repeat(sl, 20, GROWS, tick -> {
            double radius = NightFx.destinationRadius(FROM, TO, GROWS, tick);
            Dome.closeNear(sl, at, radius, owner -> Spells.isEnemy(player, owner));
            Zone.closeNear(sl, at, radius, owner -> Spells.isEnemy(player, owner));
            for (LivingEntity one : Spells.enemiesAround(player, sl, at, radius)) for (Wall.Raised wall : Wall.crossedBy(sl, at.add(0, 1, 0), one.getBoundingBox().getCenter())) if (Spells.isEnemy(player, wall.owner())) Wall.close(wall.owner(), wall.name());
            int r = (int) radius;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-r, -r, -r), BlockPos.containing(at).offset(r, r, r)))
                if (sl.getBlockState(pos).is(Blocks.LIGHT) && player.mayInteract(sl, pos)) sl.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            return player.isAlive();
        });
        return AbilityWheel.Result.DONE;
    }

    static void tick(ServerLevel sl) { if (sl.getGameTime() % 20 == 0) nights(sl); }

    static void forget(UUID who) {
        SHOWN.remove(who);
        NIGHTS.remove(who);
    }

    static void stops() {
        NIGHTS.clear();
        SHOWN.clear();
        REAPED.clear();
    }
}
