package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The Door's Spirit World: the bearer steps out of the material world and walks on in the spirit world beside it.
 *
 *   DoorHidden.toggle(player)      // the R entry "Spirit World": in, or back out where they walked to
 *   DoorHidden.isHidden(entity)    // works on both sides (the client hears it from DoorHiddenPacket)
 *   DoorHidden.forceExit(player)   // pulled out now (a downside, losing the Door, a Decree...)
 *
 * While hidden:
 *   - nobody sees them: other players' games stop drawing them (body, armour, held items, name tag, worn models),
 *     no shadow, no potion particles, no footsteps, no sprint dust; mobs forget them and cannot pick them again
 *   - they still see everyone, and other walkers in the Spirit World see each other (with a faint glow of wisps)
 *   - nothing touches them: no damage (except the void and /kill), no knockback, no harmful effects, arrows and
 *     spells pass through them, explosions don't push them, other bodies don't push them, no vibrations for sculk
 *   - they touch nothing: their blows, arrows and spells do nothing to anyone, they cannot pick up items or experience,
 *     cannot break, place or use blocks, cannot trade, ride or interact, and pressure plates and tripwires ignore them.
 *     Eating and drinking still work (it touches nothing outside them)
 *   - they walk, sprint, jump and fly normally; leaving puts them where they walked to (out of a wall, if they
 *     ended inside one)
 *
 * Concealment.isHidden(entity) is also true for a walker, so every ability that passes over concealed bodies passes
 * over them too, and a Concealment that ends on them doesn't show them again. A Decree against Concealment
 * (status/Decree, CONCEALMENT) pulls them out and counts as a Violation; abilities that strip ordinary Concealment
 * (light, interrogation...) don't reach into the Spirit World.
 *
 * Saved with the player while it lasts; logging out, dying or no longer carrying the Door brings them out.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorHidden {

    /** Ticks between two toggles, so one long press can't flicker in and out. */
    public static int TOGGLE_GAP = 20;
    /** Mobs this close that were hunting the walker lose track of them. */
    public static double FORGET_RANGE = 64.0;
    /** How far a walker who ends inside a wall may be moved to come out where they fit. */
    public static double WALL_SEARCH = 4.0;

    private static final String TAG = "circle_of_inevitability_door_hidden";
    private static final String SINCE = "Since";
    private static final String HAD_INVISIBILITY = "HadInvisibility";
    private static final String WAS_SILENT = "WasSilent";
    private static final int CONCEAL_EVERY = 5;   // reminders to the other players' games (ClientConcealment forgets after 30)
    private static final int CONCEAL_TICKS = 20;
    private static final int SYNC_EVERY = 10;     // reminders to the walker's own game and to those who see them
    private static final int SYNC_TICKS = 30;

    /** Who counts as bearing the Door. Tests set it; null asks DoorUniqueness (looked up only when needed). */
    static Predicate<Player> BEARER = null;

    private static final Map<UUID, Long> LAST_TOGGLE = PlayerMap.untilLogout();

    /** Client side: walkers this game was told about (entity id -> System time the reminder runs out). */
    private static final Map<Integer, Long> CLIENT_WALKERS = new ConcurrentHashMap<>();

    private static boolean initialized;

    private DoorHidden() {}

    /** Once, at common setup (CircleOfInevitability.commonSetup). Not a static block: the mixins load this class early. */
    public static void initialize() {
        if (initialized) return;
        initialized = true;
        // a walker's spells find no enemies, and nobody's spells find a walker
        Spells.addSeparationCheck((caster, other) -> isHidden(caster) || isHidden(other));
    }

    private static boolean bears(Player p) {
        return BEARER != null ? BEARER.test(p) : DoorUniqueness.carried(p);
    }

    // =========================
    // API (contract)
    // =========================

    /** The R entry "Spirit World": in if out, out (where they walked to) if in. False when nothing happened. */
    public static boolean toggle(ServerPlayer p) {
        if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
        long now = sl.getGameTime();
        Long last = LAST_TOGGLE.get(p.getUUID());
        if (last != null && now - last < TOGGLE_GAP && now >= last) return false;

        if (isHidden(p)) {
            LAST_TOGGLE.put(p.getUUID(), now);
            exit(p, true);
            return true;
        }
        if (!p.isAlive() || p.isSpectator()) return false;
        if (p.isSleeping()) {
            say(p, "circle_of_inevitability.door.hidden.sleeping");
            return false;
        }
        if (Decree.violate(p, Decree.Rule.CONCEALMENT)) {   // "Concealment is prohibited here!"
            say(p, "circle_of_inevitability.door.hidden.forbidden");
            return false;
        }
        LAST_TOGGLE.put(p.getUUID(), now);
        enter(p, sl);
        return true;
    }

    /** True while this entity walks in the Spirit World. Works on the server and (for those it was told of) the client. */
    public static boolean isHidden(Entity e) {
        if (e == null) return false;
        if (e.level().isClientSide()) {
            Long until = CLIENT_WALKERS.get(e.getId());
            if (until == null) return false;
            if (System.currentTimeMillis() > until) {
                CLIENT_WALKERS.remove(e.getId());
                return false;
            }
            return true;
        }
        return e instanceof Player && e.getPersistentData().contains(TAG);
    }

    /** Pulls them out now, where they stand. Does nothing if they are not hidden. */
    public static void forceExit(ServerPlayer p) {
        if (p != null && isHidden(p)) exit(p, false);
    }

    /** Tests: forget the last toggle, so the next one isn't held back by TOGGLE_GAP. */
    static void clearGap(Player p) {
        LAST_TOGGLE.remove(p.getUUID());
    }

    /** Game time they stepped in (for HUDs and downsides), or -1. */
    public static long hiddenSince(Player p) {
        CompoundTag tag = tag(p);
        return tag == null ? -1 : tag.getLongOr(SINCE, -1L);
    }

    // =========================
    // In and out
    // =========================

    private static void enter(ServerPlayer p, ServerLevel sl) {
        CompoundTag tag = new CompoundTag();
        tag.putLong(SINCE, sl.getGameTime());
        tag.putBoolean(HAD_INVISIBILITY, p.hasEffect(MobEffects.INVISIBILITY));
        tag.putBoolean(WAS_SILENT, p.isSilent());
        p.getPersistentData().put(TAG, tag);

        // let go of what it was touching
        p.stopRiding();
        p.ejectPassengers();
        p.clearFire();
        p.fallDistance = 0;
        p.setSilent(true);

        threshold(sl, p, true);
        keepHidden(p, sl);
        sync(p, SYNC_TICKS);
        say(p, "circle_of_inevitability.door.hidden.enter");
    }

    private static void exit(ServerPlayer p, boolean chosen) {
        CompoundTag tag = tag(p);
        if (tag == null) return;
        p.getPersistentData().remove(TAG);

        if (!tag.getBooleanOr(HAD_INVISIBILITY, false)) p.removeEffect(MobEffects.INVISIBILITY);
        p.setSilent(tag.getBooleanOr(WAS_SILENT, false));
        sync(p, 0);
        PacketHandler.sendToAllClients(new CConcealPacket(p.getId(), 0));
        if (!p.isAlive() || !(p.level() instanceof ServerLevel sl)) return;

        // come out where they walked to; if that is inside a wall (a door shut on them, sand fell), the nearest room
        if (!Teleport.fits(p, sl, p.position())) {
            Vec3 free = Teleport.standNear(p, sl, p.position(), WALL_SEARCH);
            if (free == null) free = straightUp(p, sl);
            if (free != null) Teleport.of(p).ignoringTeleportRoots().go(sl, free);
        }
        p.fallDistance = 0;
        threshold(sl, p, false);
        if (chosen) say(p, "circle_of_inevitability.door.hidden.exit");
    }

    private static Vec3 straightUp(ServerPlayer p, ServerLevel sl) {
        for (int up = 1; up <= 24; up++) {
            Vec3 spot = p.position().add(0, up, 0);
            if (Teleport.fits(p, sl, spot)) return spot;
        }
        return null;
    }

    /** What the world sees where they leave it and where they come back: a door-shaped shimmer and a breath of air. */
    private static void threshold(ServerLevel sl, ServerPlayer p, boolean leaving) {
        Vec3 feet = p.position();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double sideX = Math.cos(yaw), sideZ = Math.sin(yaw);          // across the way they face
        // the frame of a door, 1 wide and 2.2 high, standing where they are
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0;
            double y = feet.y + t * 2.2;
            for (int side : new int[]{-1, 1}) {
                sl.sendParticles(ParticleTypes.END_ROD, feet.x + sideX * .5 * side, y, feet.z + sideZ * .5 * side,
                        1, 0, 0, 0, 0);
            }
            double x = feet.x + sideX * (t - .5);
            double z = feet.z + sideZ * (t - .5);
            sl.sendParticles(ParticleTypes.END_ROD, x, feet.y + 2.2, z, 1, 0, 0, 0, 0);
        }
        sl.sendParticles(leaving ? ParticleTypes.REVERSE_PORTAL : ParticleTypes.PORTAL,
                feet.x, feet.y + 1, feet.z, 40, .3, .7, .3, leaving ? .06 : .4);
        sl.sendParticles(ParticleTypes.SOUL, feet.x, feet.y + 1, feet.z, 6, .3, .6, .3, .02);
        sl.playSound(null, feet.x, feet.y, feet.z, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS,
                .8f, leaving ? .6f : .9f);
        sl.playSound(null, feet.x, feet.y, feet.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS,
                .7f, leaving ? .5f : .8f);
    }

    // =========================
    // While hidden
    // =========================

    private static CompoundTag tag(Player p) {
        CompoundTag data = p.getPersistentData();
        return data.contains(TAG) ? data.getCompoundOrEmpty(TAG) : null;
    }

    /** Everything repeated now and then: invisibility, the mobs' memory, the other players' games. */
    private static void keepHidden(ServerPlayer p, ServerLevel sl) {
        // vanilla invisibility too: no shadow, no particles, mobs only notice it from very close (and are told to forget)
        MobEffectInstance invisible = p.getEffect(MobEffects.INVISIBILITY);
        if (invisible == null || (invisible.getDuration() < 40 && !invisible.isInfiniteDuration()))
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, false, false, false));

        for (Mob mob : sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(FORGET_RANGE), m -> forgets(m, p))) {
            if (mob.getTarget() == p) mob.setTarget(null);
            if (mob.getLastHurtByMob() == p) mob.setLastHurtByMob(null);
            // mobs with a brain (piglins, wardens, villagers...) remember them there
            for (MemoryModuleType<?> memory : MEMORIES) {
                if (remembers(mob, memory, p)) mob.getBrain().eraseMemory(memory);
            }
        }

        // everyone else's game stops drawing them; other walkers keep seeing them
        for (ServerPlayer viewer : sl.getServer().getPlayerList().getPlayers()) {
            if (viewer == p || isHidden(viewer)) {
                if (viewer != p) PacketHandler.sendToPlayer(new CConcealPacket(p.getId(), 0), viewer);
                continue;
            }
            PacketHandler.sendToPlayer(new CConcealPacket(p.getId(), CONCEAL_TICKS), viewer);
        }
    }

    private static final MemoryModuleType<?>[] MEMORIES = {MemoryModuleType.ATTACK_TARGET,
            MemoryModuleType.NEAREST_VISIBLE_PLAYER, MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER,
            MemoryModuleType.ANGRY_AT, MemoryModuleType.HURT_BY_ENTITY};

    private static boolean forgets(Mob mob, ServerPlayer p) {
        if (mob.getTarget() == p || mob.getLastHurtByMob() == p) return true;
        for (MemoryModuleType<?> memory : MEMORIES) if (remembers(mob, memory, p)) return true;
        return false;
    }

    /** True if this brain memory holds the walker (by body, or by UUID for ANGRY_AT). Unregistered memories are skipped. */
    private static boolean remembers(Mob mob, MemoryModuleType<?> memory, ServerPlayer p) {
        var brain = mob.getBrain();
        if (!brain.hasMemoryValue(memory)) return false;
        Object held = brain.getMemory(memory).orElse(null);
        return held == p || p.getUUID().equals(held);
    }

    /** Tells the walker's own game and those who can see them (0 = out). */
    private static void sync(ServerPlayer p, int ticks) {
        PacketHandler.sendToTrackingAndSelf(new DoorHiddenPacket(p.getId(), ticks), p);
    }

    /** Client side: the server said this entity walks in the Spirit World for 'ticks' more ticks (0 = no longer). */
    static void clientSet(int entityId, int ticks) {
        if (ticks <= 0) CLIENT_WALKERS.remove(entityId);
        else CLIENT_WALKERS.put(entityId, System.currentTimeMillis() + ticks * 50L);
    }

    /** Client side: every walker this game knows of (for the wisps). */
    public static java.util.Set<Integer> clientWalkers() {
        return CLIENT_WALKERS.keySet();
    }

    /** Client side: forget everything (left the world). */
    public static void clientClear() {
        CLIENT_WALKERS.clear();
    }

    private static void say(ServerPlayer p, String key) {
        p.sendOverlayMessage(Component.translatable(key));
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDoorHiddenPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer p && isHidden(p)) tick(p);
    }

    /** One tick of a walker (the tick event calls it; tests may too). */
    static void tick(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl) || !isHidden(p)) return;

        if (!p.isAlive() || p.isSpectator()) {
            forceExit(p);
            return;
        }
        if (!bears(p)) {                                   // the Door was dropped, taken, put away
            exit(p, false);
            say(p, "circle_of_inevitability.door.hidden.lost");
            return;
        }
        if (Decree.forbids(p, Decree.Rule.CONCEALMENT)) {        // walked into a Decree against Concealment
            Decree.violate(p, Decree.Rule.CONCEALMENT);
            exit(p, false);
            say(p, "circle_of_inevitability.door.hidden.forbidden");
            return;
        }

        // touching nothing: nothing to land on hard, nothing burning, nobody riding or carried
        p.fallDistance = 0;
        if (p.isOnFire()) p.clearFire();
        if (p.isPassenger()) p.stopRiding();
        if (p.isVehicle()) p.ejectPassengers();
        if (!p.isSilent()) p.setSilent(true);

        long now = sl.getGameTime();
        if (now % CONCEAL_EVERY == 0) keepHidden(p, sl);
        if (now % SYNC_EVERY == 0) sync(p, SYNC_TICKS);
    }

    /** Someone new comes into view: tell their game at once, so the walker never shows for a moment. */
    @SubscribeEvent
    public static void onDoorHiddenStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer viewer) || !(event.getTarget() instanceof ServerPlayer walker)
                || !isHidden(walker)) return;
        PacketHandler.sendToPlayer(new DoorHiddenPacket(walker.getId(), SYNC_TICKS), viewer);
        if (!isHidden(viewer)) PacketHandler.sendToPlayer(new CConcealPacket(walker.getId(), CONCEAL_TICKS), viewer);
    }

    @SubscribeEvent
    public static void onDoorHiddenChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        // the Spirit World lies beside every world: they stay in it, and the new world's players are told now
        if (event.getEntity() instanceof ServerPlayer p && isHidden(p) && p.level() instanceof ServerLevel sl) {
            keepHidden(p, sl);
            sync(p, SYNC_TICKS);
        }
    }

    @SubscribeEvent
    public static void onDoorHiddenLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            forceExit(p);                                        // nobody comes back as an unseen ghost
        }                                                        // (LAST_TOGGLE forgets them by itself)
    }

    @SubscribeEvent
    public static void onDoorHiddenLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // a crash while hidden left the tag behind: undo what it changed
        if (event.getEntity() instanceof ServerPlayer p && isHidden(p)) forceExit(p);
    }

    @SubscribeEvent
    public static void onDoorHiddenClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer p && isHidden(p)) forceExit(p);
    }

    @SubscribeEvent
    public static void onDoorHiddenDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && isHidden(p)) forceExit(p);
    }

    // ---------- nothing touches them ----------

    /** No blow lands on a walker, and no blow of theirs lands on anyone (the void and /kill still reach them). */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDoorHiddenAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide()) return false;
        DamageSource source = event.getSource();
        if (isHidden(victim)) return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return isHidden(source.getEntity()) || isHidden(source.getDirectEntity());
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDoorHiddenKnockback(LivingKnockBackEvent event) {
        return !event.getEntity().level().isClientSide() && isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static void onDoorHiddenEffect(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !isHidden(entity)) return;
        if (!event.getEffectInstance().getEffect().value().isBeneficial()) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static boolean onDoorHiddenTargeted(LivingChangeTargetEvent event) {
        return isHidden(event.getNewTarget());
    }

    /** Arrows, tridents, fireballs and shot spells fly through a walker; and a walker's own shots go through everyone. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onDoorHiddenShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (isHidden(hit.getEntity()) || isHidden(shot.getOwner()))
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent
    public static void onDoorHiddenExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedEntities().removeIf(DoorHidden::isHidden);
    }

    /** No vibrations for sculk sensors and wardens: their steps don't happen in this world. */
    @SubscribeEvent
    public static boolean onDoorHiddenVibration(VanillaGameEvent event) {
        return isHidden(event.getCause());
    }

    // ---------- they touch nothing ----------

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onDoorHiddenHit(AttackEntityEvent event) {
        return isHidden(event.getEntity());
    }

    // (Forge 65 has no EntityInteract event: EntityInteractSpecific below is fired for every entity right-click.)

    @SubscribeEvent
    public static boolean onDoorHiddenInteractAt(PlayerInteractEvent.EntityInteractSpecific event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenUseBlock(PlayerInteractEvent.RightClickBlock event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenBreak(BlockEvent.BreakEvent event) {
        return isHidden(event.getPlayer());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenPlace(BlockEvent.EntityPlaceEvent event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenTrample(BlockEvent.FarmlandTrampleEvent event) {
        return isHidden(event.getEntity());
    }

    /** Items that only act on the walker (food, potions they drink) still work; bows, pearls, buckets don't. */
    @SubscribeEvent
    public static boolean onDoorHiddenUseItem(PlayerInteractEvent.RightClickItem event) {
        return isHidden(event.getEntity()) && !event.getItemStack().has(DataComponents.CONSUMABLE);
    }

    @SubscribeEvent
    public static boolean onDoorHiddenUseItemStart(LivingEntityUseItemEvent.Start event) {
        return isHidden(event.getEntity()) && !event.getItem().has(DataComponents.CONSUMABLE);
    }

    @SubscribeEvent
    public static boolean onDoorHiddenPickup(EntityItemPickupEvent event) {
        return isHidden(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onDoorHiddenPickupXp(PlayerXpEvent.PickupXp event) {
        return isHidden(event.getEntity());
    }

    /** Nobody mounts a walker, and a walker mounts nothing (getting off is always allowed). */
    @SubscribeEvent
    public static boolean onDoorHiddenMount(EntityMountEvent event) {
        if (!event.isMounting()) return false;
        return isHidden(event.getEntityMounting()) || isHidden(event.getEntityBeingMounted());
    }
}
