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
        KeptSecrets.tick(server);
        DoorPermissions.serverTick(server);
        Ascension.tick(server);
        Cages.tick();
        Labyrinth.tick();
        StarrySky.tick();
        BodySeals.tick(server.getTickCount());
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
        DoorPermissions.tick(player, sl);
        Home.tick(player, sl);
        Trails.tick(player);
        Wander.tick(player, sl);
        Concealing.tick(player, sl);
        Rooms.tick(player, sl);
        Globes.tick(player, sl);
        MythicalForms.tick(player, sl);
        if (player.tickCount % 20 == 0) {
            Interference.second(player, sl);
            KeptSecrets.second(player, sl);
            Times.second(player, sl);
            Recording.second(player);
            Replicas.second(player);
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
        if (BodySeals.unheard(victim, event.getSource()) || DoorPermissions.stops(victim, event.getSource()) || Home.harmless(victim, event.getSource())) return true;
        LivingEntity attacker = event.getSource().getEntity() instanceof LivingEntity one && one != victim ? one : null;
        if (attacker == null) return false;
        if (net.lukario.circleofinevitability.combat.FalseBody.isFalse(victim) && net.lukario.circleofinevitability.combat.FalseBody.ownerId(victim) instanceof UUID owner && sl.getServer().getPlayerList().getPlayer(owner) instanceof ServerPlayer player && Spells.isEnemy(player, attacker))
            net.lukario.circleofinevitability.advancing.Acting.did(player, "image_struck");
        if (Cages.blocks(attacker, victim) || Labyrinth.blocks(attacker, victim)) return true;
        if (OpenYourself.cannotStrike(attacker) || Changes.cannotStrike(attacker, victim, event.getSource())) return true;
        if (Changes.untouched(victim, attacker, event.getSource())) return true;
        if (Spells.isPiercing(victim)) return false;
        if (StarrySky.swallows(victim, attacker, event.getAmount())) return true;
        if (Cages.sure(victim, attacker)) return false;
        if (Changes.breaks(victim, attacker, event.getSource(), sl) || !MythicalForms.finds(victim)) return true;
        if (Times.isSafe(victim) || OpenYourself.goesThrough(victim, event.getSource(), sl)) return true;
        if (DoorLocks.misses(victim, attacker)) {
            DoorsFx.goesThrough(net.lukario.circleofinevitability.particles.fx.Eyes.all(sl), victim.getBoundingBox().getCenter(), victim.getBoundingBox().getCenter().add(attacker.getLookAngle()));
            return true;
        }
        if (Planets.takes(victim)) return true;
        return DoorPassives.isNotThere(victim, sl, event.getAmount());
    }

    /** Whoever has no body to strike. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onDoorSoftened(LivingHurtEvent event) {
        if (!event.getEntity().level().isClientSide() && event.getAmount() > 0) event.setAmount(DoorMobs.softens(event.getEntity(), event.getSource(), DoorPermissions.softens(event.getEntity(), event.getSource(), event.getAmount())));
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onDoorHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim) return;
        float amount = DoorLocks.strikes(attacker, victim, event.getSource(), event.getAmount()) * Acts.strikes(attacker, victim);
        amount = StarrySky.softens(victim, Cages.strikes(victim, attacker, amount));
        if (DoorPathway.striker == attacker) amount = Math.min(amount, DoorPathway.most(attacker, victim));
        amount = AnotherWorld.unarmed(attacker, event.getSource(), amount);
        if (Everywhere.is(victim)) amount *= Everywhere.TENTH;
        event.setAmount(MythicalForms.struck(victim, attacker, event.getSource(), amount));
        Rooms.hurt(victim);
        DoorPermissions.touches(attacker, victim);
        Home.moves(attacker);
        if (attacker instanceof ServerPlayer player && Wander.isAmongStars(player)) Wander.lands(player);          // whoever strikes is no longer out of reach
        Acts.struck(attacker);
        if (victim instanceof ServerPlayer player) Recording.feels(player, attacker);
        if (attacker.getType() == net.minecraft.world.entity.EntityTypes.IRON_GOLEM || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.SONIC_BOOM)) Recording.creature(attacker);
    }

    /** An open Concealment lock: nobody can heal them... */
    @SubscribeEvent
    public static boolean onDoorHeal(LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) return false;
        if (DoorLocks.cannotBeHelped(event.getEntity())) return true;
        event.setAmount(Concealing.heals(event.getEntity(), event.getAmount()));
        return false;
    }

    /** ...or strengthen them. */
    @SubscribeEvent
    public static void onDoorEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity().level().isClientSide() || event.getEffectInstance() == null) return;
        MobEffectCategory kind = event.getEffectInstance().getEffect().value().getCategory();
        if (BodySeals.denies(event.getEntity(), event.getEffectInstance().getEffect()) || DoorPermissions.denies(event.getEntity(), event.getEffectInstance().getEffect())) event.setResult(Result.DENY);
        if (kind == MobEffectCategory.HARMFUL && KeptSecrets.inDome(event.getEntity())) event.setResult(Result.DENY);
        if (kind == MobEffectCategory.BENEFICIAL && DoorLocks.cannotBeHelped(event.getEntity())) event.setResult(Result.DENY);
    }

    /** A strike at somebody in the picture of a veil. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDoorStrikes(AttackEntityEvent event) {
        return event.getEntity() instanceof ServerPlayer player && Veils.pulls(player, event.getTarget());
    }

    // ---------- what is shut ----------

    private static boolean shut(net.minecraft.world.level.Level level, BlockPos pos, Entity who) {
        return level instanceof ServerLevel sl && (Openables.holds(sl, pos, who) || Everything.refuses(sl, pos, who) || DoorPermissions.refuses(sl, pos, who) || KeptSecrets.keeps(sl, pos, who));
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorUses(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        if (Rooms.looksOut(player, event.getPos())) return true;
        if (!shut(player.level(), event.getPos(), player)) {
            Openables.first(player, player.level(), event.getPos());
            return false;
        }
        DoorsFx.refused(net.lukario.circleofinevitability.particles.fx.Eyes.all((ServerLevel) player.level()), Vec3.atCenterOf(event.getPos()));
        player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("It is shut, and not for you to open."));
        return true;
    }

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorBreaks(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return false;
        if (Openables.holds(sl, event.getPos(), event.getPlayer()) || Rooms.keeps(sl, event.getPos()) || KeptSecrets.keeps(sl, event.getPos(), event.getPlayer())) return true;
        return !WoodenDoors.breaks(sl, event.getPos(), event.getPlayer());
    }

    @SubscribeEvent
    public static void onDoorBlast(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        event.getAffectedBlocks().removeIf(pos -> Openables.holds(sl, pos, null) || Rooms.keeps(sl, pos) || !WoodenDoors.breaks(sl, pos, null));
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
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        if (event.getEntity() instanceof LivingEntity one) Nameless.named(one);
        if (event.getEntity() instanceof net.minecraft.world.entity.Mob mob && !event.loadedFromDisk()) {
            Nameless.joins(mob, sl);
            DoorPermissions.joins(mob, sl);
        }
        if (event.getEntity() instanceof Projectile shot) {
            Places.shoots(shot);
            DoorPermissions.shoots(shot);
            if (!event.loadedFromDisk()) Recording.creature(shot.getOwner());
        } else if (event.getEntity() instanceof net.minecraft.world.entity.projectile.EvokerFangs fangs) Recording.creature(fangs.getOwner());
    }

    /** Shut hands shoot nothing. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorSealedHands(EntityJoinLevelEvent event) { return !event.getLevel().isClientSide() && !event.loadedFromDisk() && BodySeals.handsAreShut(event.getEntity()); }

    @SubscribeEvent
    public static boolean onDoorSought(net.minecraftforge.event.entity.living.LivingChangeTargetEvent event) { return !event.getEntity().level().isClientSide() && Home.cannotSee(event.getEntity(), event.getNewTarget()); }

    /** Sealed feet stand where they stand. */
    @SubscribeEvent
    public static boolean onDoorKnocked(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) { return !event.getEntity().level().isClientSide() && (BodySeals.stands(event.getEntity()) || DoorPermissions.cannotBePushed(event.getEntity())); }

    /** A Creeper goes off: that is what it does. */
    @SubscribeEvent
    public static void onDoorCreeper(ExplosionEvent.Start event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof net.minecraft.world.entity.monster.Creeper creeper) Recording.creature(creeper);
    }

    /** Pearls, chorus fruit, Endermen: in reach of a Permission they end before its holder. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onDoorTeleportPermission(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.TeleportCommand || event instanceof EntityTeleportEvent.SpreadPlayersCommand || !(event.getEntity() instanceof LivingEntity one) || !(one.level() instanceof ServerLevel sl)) return;
        Vec3 there = DoorPermissions.lands(one, sl, event.getTarget());
        if (there == null) return;
        event.setTargetX(there.x);
        event.setTargetY(there.y);
        event.setTargetZ(there.z);
    }

    @SubscribeEvent
    public static void onDoorSpawner(net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel() instanceof ServerLevel sl && DoorPermissions.silent(sl, new Vec3(event.getX(), event.getY(), event.getZ()), event.getSpawnReason())) event.setSpawnCancelled(true);
    }

    /** A zombie does not break what is shut either. */
    @SubscribeEvent
    public static boolean onDoorSmashed(net.minecraftforge.event.entity.living.LivingDestroyBlockEvent event) { return event.getEntity().level() instanceof ServerLevel sl && DoorPermissions.refuses(sl, event.getPos(), event.getEntity()); }

    // ---------- a name that cannot be written ----------

    @SubscribeEvent
    public static void onDoorNamed(PlayerEvent.NameFormat event) { if (!event.getEntity().level().isClientSide() && DoorPermissions.isNameless(event.getEntity())) event.setDisplayname(net.minecraft.network.chat.Component.literal(DoorPermissions.STARS)); }

    @SubscribeEvent
    public static void onDoorListed(PlayerEvent.TabListNameFormat event) { if (!event.getEntity().level().isClientSide() && DoorPermissions.isNameless(event.getEntity())) event.setDisplayName(net.minecraft.network.chat.Component.literal(DoorPermissions.STARS)); }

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

    @SubscribeEvent
    public static void onDoorDrops(net.minecraftforge.event.entity.living.LivingDropsEvent event) { ExileDoors.drops(event); }

    /** No weapon: it is not there to be used either. */
    @SubscribeEvent
    public static boolean onDoorUsesItem(PlayerInteractEvent.RightClickItem event) { return !event.getLevel().isClientSide() && AnotherWorld.bound(event.getEntity(), SpaceFx.Rule.NO_WEAPON); }

    /** What they say near a secret stays there. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorChat(net.minecraftforge.event.ServerChatEvent event) { return KeptSecrets.says(event.getPlayer(), event.getMessage()); }

    /** An empty hand picks up a toy. */
    @SubscribeEvent
    public static boolean onDoorPicksUp(PlayerInteractEvent.EntityInteractSpecific event) {
        return event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && Toys.picksUp(player, event.getTarget());
    }

    // ---------- death ----------

    /** Worms of Star gather. Early: before anything counts them among the dead. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorDies(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl)) return false;
        if (BodySeals.saves(victim, event.getSource()) || SealAway.saves(victim, event.getSource(), sl)) return true;
        BodySeals.dies(victim);
        if (victim instanceof ServerPlayer player && Worms.saves(player, event.getSource(), sl)) return true;
        if (event.getSource().getEntity() instanceof LivingEntity killer && killer != victim && (Nameless.is(victim) || KeptSecrets.quietly(killer))) victim.getCombatTracker().recheckStatus();
        return false;
    }

    // ---------- the end ----------

    @SubscribeEvent
    public static void onDoorLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID who = event.getEntity().getUUID();
        if (event.getEntity() instanceof ServerPlayer player) Peephole.close(player);
        if (event.getEntity() instanceof ServerPlayer player) {
            Replicas.forget(player);
            Wander.forget(player);
            Planets.forget(player);
            AnotherWorld.ends(who);
            Concealing.forget(player);
            Changes.forget(player);
            Cages.forget(player);
            BodySeals.forget(player);
            Labyrinth.forget(player);
            StarrySky.forget(player);
            DarkSphere.forget(player);
        }
        Blink.forget(who);
        Rooms.forget(who);
        Worms.forget(who);
        Travels.forget(who);
        ExileDoors.forget(who);
        Everywhere.forget(who);
        DoorPathway.forget(who);
        Recording.forget(who);
        Readers.forget(who);
        States.forget(who);
        Keyhole.forget(who);
        DoorOpening.forget(who);
        Tricks.forget(who);
        Trails.forget(who);
        StarKey.forget(who);
        DoorPermissions.forget(who);
        Home.forget(who);
        DoorPassives.forget(who);
        LEFT.remove(who);
    }

    @SubscribeEvent
    public static void onDoorStopped(ServerStoppedEvent event) {
        DoorLocks.stops();
        Recording.stops();
        Readers.stops();
        States.stops();
        Replicas.stops();
        Blink.stops();
        Travels.stops();
        Wander.stops();
        Planets.stops();
        AnotherWorld.stops();
        Everywhere.stops();
        Openables.stops();
        Peephole.stops();
        Everything.stops();
        Tricks.stops();
        Interference.stops();
        CrystalBall.stops();
        Veils.stops();
        Places.stops();
        Times.stops();
        Concealing.stops();
        KeptSecrets.stops();
        Nameless.stops();
        Rooms.stops();
        Changes.stops();
        MythicalForms.stops();
        Globes.stops();
        Cages.stops();
        BodySeals.stops();
        Labyrinth.stops();
        StarrySky.stops();
        SealAway.stops();
        DarkSphere.stops();
        DoorPermissions.stops();
        DoorMobs.stops();
        Home.stops();
        Ascension.stops();
        LEFT.clear();
    }
}
