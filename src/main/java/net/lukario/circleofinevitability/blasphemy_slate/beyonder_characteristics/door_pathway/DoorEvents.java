package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Everything of the Door Pathway that listens to the world. */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
final class DoorEvents {

    /** Where somebody left a world, until they are in the next one. */
    private static final Map<UUID, Vec3> LEFT = new HashMap<>();

    private DoorEvents() {}

    // ---------- time ----------

    @SubscribeEvent
    public static void onDoorServerTick(TickEvent.ServerTickEvent.Post event) {
        var server = event.server();
        DoorLocks.tick(server);
        WoodenDoors.tick(server);
        Times.tick(server.getTickCount());
        for (ServerLevel sl : server.getAllLevels()) {
            Openables.tick(sl);
            Everything.tick(sl);
        }
        if (server.getTickCount() % 200 != 0) return;
        long now = server.overworld().getGameTime();
        OpenYourself.sweep(now);
        Interference.sweep(now);
        Places.sweep(now);
        Acts.sweep(now);
    }

    @SubscribeEvent
    public static void onDoorPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        Peephole.tick(player);
        Trails.tick(player);
        if (player.tickCount % 20 == 0) {
            Interference.second(player, sl);
            Times.second(player, sl);
        }
        if (!DoorPathway.isDoor(player, 9)) {
            if (player.tickCount % 20 == 0) DoorPassives.left(player);
            return;
        }
        DoorPassives.tick(player, sl);
        if (player.tickCount % 100 == 0) Portals.remembersEnd(player);
        if (!DoorPathway.isDoor(player, 0)) return;
        Times.remembers(player, sl);
        DoorOpening.walks(player, sl);
    }

    // ---------- a blow ----------

    /** What never reaches anybody. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        if (attacker == null) return false;
        if (OpenYourself.cannotStrike(attacker)) return true;
        if (Spells.isPiercing(victim)) return false;
        if (Times.isSafe(victim) || OpenYourself.goesThrough(victim, event.getSource(), sl)) return true;
        if (DoorLocks.misses(victim, attacker)) {
            DoorsFx.goesThrough(net.lukario.circleofinevitability.particles.fx.Eyes.all(sl), victim.getBoundingBox().getCenter(), victim.getBoundingBox().getCenter().add(attacker.getLookAngle()));
            return true;
        }
        return DoorPassives.isNotThere(victim, sl, event.getAmount());
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onDoorHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        float amount = DoorLocks.strikes(attacker, victim, event.getSource(), event.getAmount()) * Acts.strikes(attacker, victim);
        if (DoorPathway.striker == attacker) amount = Math.min(amount, DoorPathway.most(attacker, victim));
        event.setAmount(amount);
        Acts.struck(attacker);
    }

    /** An open Concealment lock: nobody can heal them... */
    @SubscribeEvent
    public static boolean onDoorHeal(LivingHealEvent event) { return !event.getEntity().level().isClientSide() && DoorLocks.cannotBeHelped(event.getEntity()); }

    /** ...or strengthen them. */
    @SubscribeEvent
    public static void onDoorEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity().level().isClientSide() || event.getEffectInstance() == null || event.getEffectInstance().getEffect().value().getCategory() != MobEffectCategory.BENEFICIAL) return;
        if (DoorLocks.cannotBeHelped(event.getEntity())) event.setResult(Result.DENY);
    }

    /** A strike at somebody in the picture of a veil. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDoorStrikes(AttackEntityEvent event) {
        return event.getEntity() instanceof ServerPlayer player && Veils.pulls(player, event.getTarget());
    }

    // ---------- what is shut ----------

    private static boolean shut(net.minecraft.world.level.Level level, BlockPos pos, Entity who) {
        return level instanceof ServerLevel sl && (Openables.holds(sl, pos, who) || Everything.refuses(sl, pos, who));
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorUses(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !shut(player.level(), event.getPos(), player)) return false;
        DoorsFx.refused(net.lukario.circleofinevitability.particles.fx.Eyes.all((ServerLevel) player.level()), Vec3.atCenterOf(event.getPos()));
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It is shut, and not for you to open."));
        return true;
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorBreaks(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return false;
        if (Openables.holds(sl, event.getPos(), event.getPlayer())) return true;
        return !WoodenDoors.breaks(sl, event.getPos(), event.getPlayer());
    }

    @SubscribeEvent
    public static void onDoorBlast(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        event.getAffectedBlocks().removeIf(pos -> Openables.holds(sl, pos, null) || !WoodenDoors.breaks(sl, pos, null));
    }

    /** A portal that is shut lets nobody through. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorTravels(EntityTravelToDimensionEvent event) {
        Entity one = event.getEntity();
        if (!(one.level() instanceof ServerLevel sl)) return false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(one.getBoundingBox().getMinPosition()), BlockPos.containing(one.getBoundingBox().getMaxPosition())))
            if (shut(sl, pos, one)) return true;
        if (one instanceof ServerPlayer player && portal(sl, player)) LEFT.put(player.getUUID(), player.position());
        return false;
    }

    private static boolean portal(ServerLevel sl, ServerPlayer player) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(player.getBoundingBox().getMinPosition()), BlockPos.containing(player.getBoundingBox().getMaxPosition()))) {
            var state = sl.getBlockState(pos);
            if (state.is(net.minecraft.world.level.block.Blocks.NETHER_PORTAL) || state.is(net.minecraft.world.level.block.Blocks.END_PORTAL)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onDoorArrives(PlayerEvent.PlayerChangedDimensionEvent event) {
        Vec3 from = LEFT.remove(event.getEntity().getUUID());
        if (from == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel left = player.level().getServer().getLevel(event.getFrom());
        if (left != null) Portals.travelled(player, left, from);
    }

    // ---------- whoever is lost ----------

    @SubscribeEvent
    public static void onDoorShot(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Projectile shot && !event.getLevel().isClientSide()) Places.shoots(shot);
    }

    @SubscribeEvent
    public static void onDoorTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof LivingEntity one) || one.level().isClientSide()) return;
        Vec3 ends = Places.ends(one);
        if (ends == null) return;
        event.setTargetX(ends.x);
        event.setTargetY(ends.y);
        event.setTargetZ(ends.z);
    }

    @SubscribeEvent
    public static void onDoorSound(PlayLevelSoundEvent.AtPosition event) { Peephole.hears(event); }

    // ---------- the end ----------

    @SubscribeEvent
    public static void onDoorLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID who = event.getEntity().getUUID();
        if (event.getEntity() instanceof ServerPlayer player) Peephole.close(player);
        DoorPathway.forget(who);
        Keyhole.forget(who);
        DoorOpening.forget(who);
        Tricks.forget(who);
        Trails.forget(who);
        StarKey.forget(who);
        DoorPassives.forget(who);
        LEFT.remove(who);
    }

    @SubscribeEvent
    public static void onDoorStopped(ServerStoppedEvent event) {
        DoorLocks.stops();
        Openables.stops();
        Peephole.stops();
        Everything.stops();
        Tricks.stops();
        Interference.stops();
        CrystalBall.stops();
        Veils.stops();
        Places.stops();
        Times.stops();
        LEFT.clear();
    }
}
