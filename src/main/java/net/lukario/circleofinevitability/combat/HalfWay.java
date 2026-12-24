package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.Tempo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Half way: whatever comes at someone must first cover half the way, then half of the rest, and so on, and never arrives. For a
 * paradox, a field of infinite distance, a sacred space nobody reaches. For players and mobs, from any class:
 *
 *   HalfWay.around(player, 8)                            // blocks: here it begins to slow down
 *           .lasts(200)                                  // ticks (default 200)
 *           .except(entity -> entity == duelPartner)     // these come as they please
 *           .onHeld(thing -> MyFx.ghostImage(sl, thing)) // a shot or a body is caught, and again every second while it is
 *           .onArrived(enemy -> ...)                     // the owner struck it: it is there now
 *           .onEnd(() -> ...)                            // once, however it ended
 *           .start();                                    // a new one takes the place of the owner's old one
 *
 *   HalfWay.of(owner)        HalfWay.stop(owner)        HalfWay.isHeld(entity)      field.ticksLeft()
 *   field.arrive(enemy)      // it has arrived: nothing here holds it any more
 *
 * What it does to those who are not on the owner's side:
 *   - Shots on their way to the owner slow down with every block (combat/ProjectileTempo), hang in the air an arm's length away, and
 *     fall down when it is over. A shot that flies past or away is left alone.
 *   - Bodies live slower the closer they are (status/Tempo: at 2 of 8 blocks a quarter as fast), and their blows with hand and
 *     weapon at the owner do not land: they are still on their way.
 *   - Whoever the owner hurts HAS arrived, and nothing here holds that one any more. So the owner chooses whom to fight.
 *
 * What it does not stop: abilities (a strike of combat/Spells needs no way), blasts, fire, falls, magic. It protects its owner alone, not
 * who stands beside them. It ends when its owner dies, leaves or changes world. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HalfWay {
    /** How far from the owner's body a shot comes to hang, and the line no walker crosses. */
    private static final double HANGS = 0.9, LINE = 1.2;
    /** Nobody is slowed more than this (a body; a shot goes by ProjectileTempo). */
    private static final double SLOWEST = 0.08;
    /** Ticks one slowing of a body holds, and how often onHeld is called again for the same one. */
    private static final int LEASE = 5, AGAIN = 20;
    private static final String TEMPO = "half_way";

    private static final Map<UUID, HalfWay> OPEN = new HashMap<>();

    static {
        ProjectileTempo.addRule(HalfWay::paceOf);
    }

    private final LivingEntity owner;
    private final double radius;
    private int lasts = 200;
    private Predicate<Entity> except = one -> false;
    private @Nullable Consumer<Entity> onHeld;
    private @Nullable Consumer<LivingEntity> onArrived;
    private @Nullable Runnable onEnd;

    private @Nullable ServerLevel level;
    private long until;
    private final Set<UUID> arrived = new HashSet<>();
    /** The shots it has caught, and where each hangs (null: it still flies). */
    private final Map<Projectile, @Nullable Vec3> shots = new HashMap<>();
    /** When onHeld was last called for each body. */
    private final Map<UUID, Long> bodies = new HashMap<>();

    private HalfWay(LivingEntity owner, double radius) {
        this.owner = owner;
        this.radius = Math.max(1, radius);
    }

    // =========================
    // Beginning
    // =========================

    public static HalfWay around(LivingEntity owner, double radius) { return new HalfWay(owner, radius); }

    public HalfWay lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    /** Shots and bodies it does not touch, besides the owner's own side. */
    public HalfWay except(Predicate<Entity> rule) { this.except = rule; return this; }
    /** Something is caught; again every second for a body that still is. */
    public HalfWay onHeld(Consumer<Entity> action) { this.onHeld = action; return this; }
    public HalfWay onArrived(Consumer<LivingEntity> action) { this.onArrived = action; return this; }
    public HalfWay onEnd(Runnable action) { this.onEnd = action; return this; }

    /** From now on. False when the owner is dead or this is the client's side. */
    public boolean start() {
        if (!(owner.level() instanceof ServerLevel sl) || !owner.isAlive()) return false;
        stop(owner);
        level = sl;
        until = sl.getGameTime() + lasts;
        OPEN.put(owner.getUUID(), this);
        return true;
    }

    // =========================
    // Asking
    // =========================

    public static @Nullable HalfWay of(LivingEntity owner) { return OPEN.get(owner.getUUID()); }

    /** It ends now (onEnd runs). */
    public static void stop(LivingEntity owner) {
        HalfWay field = OPEN.get(owner.getUUID());
        if (field != null) field.end();
    }

    /** Is this shot or body on a way that does not end. */
    public static boolean isHeld(Entity entity) {
        for (HalfWay field : OPEN.values()) if (entity instanceof Projectile ? field.shots.containsKey(entity) : entity instanceof LivingEntity body && field.holds(body)) return true;
        return false;
    }

    public LivingEntity owner() { return owner; }
    public int ticksLeft() { return level == null ? 0 : (int) Math.max(0, until - level.getGameTime()); }
    public boolean hasArrived(Entity entity) { return arrived.contains(entity.getUUID()); }

    /** It is there: nothing holds it any more. */
    public void arrive(LivingEntity one) {
        if (!arrived.add(one.getUUID())) return;
        Tempo.remove(one, TEMPO);
        bodies.remove(one.getUUID());
        if (onArrived != null) onArrived.accept(one);
    }

    // =========================
    // Holding
    // =========================

    private boolean holds(LivingEntity body) {
        return body != owner && body.level() == level && !arrived.contains(body.getUUID()) && !except.test(body)
                && Spells.isEnemy(owner, body) && distance(body) <= radius;
    }

    private double distance(Entity thing) {
        return thing instanceof LivingEntity body ? Math.max(0, Math.sqrt(body.getBoundingBox().distanceToSqr(owner.getBoundingBox())))
                : Spells.distanceToBody(owner, thing.position());
    }

    private Vec3 middle() { return owner.getBoundingBox().getCenter(); }

    /** On its way to the owner, and not from a friend. */
    private boolean comes(Projectile shot) {
        if (shot.level() != level || shot.onGround() || except.test(shot)) return false;
        Entity shooter = shot.getOwner();
        if (shooter == owner || shooter instanceof LivingEntity living && Spells.isFriend(owner, living)) return false;
        return shot.getDeltaMovement().dot(middle().subtract(shot.position())) > 0;
    }

    /** For ProjectileTempo: never more than half of the way that is left in one tick, and slower with every block. */
    private static double paceOf(Projectile shot) {
        double pace = 1;
        for (HalfWay field : OPEN.values()) if (field.shots.containsKey(shot) || field.comes(shot)) pace = Math.min(pace, field.pace(shot));
        return pace;
    }

    private double pace(Projectile shot) {
        double distance = distance(shot), speed = shot.getDeltaMovement().length();
        if (distance > radius + speed) return 1;
        double slowed = distance > radius ? 1 : distance / radius;
        return speed < 1.0E-4 ? slowed : Math.min(slowed, distance / (2 * speed));
    }

    private void tick(ServerLevel sl, long now) {
        for (Projectile shot : sl.getEntitiesOfClass(Projectile.class, new AABB(middle(), middle()).inflate(radius + 1), one -> one.isAlive() && !shots.containsKey(one)))
            if (distance(shot) <= radius && comes(shot)) {
                shots.put(shot, null);
                held(shot);
            }
        shots.keySet().removeIf(shot -> shot.isRemoved() || shot.level() != sl || distance(shot) > radius + 1);
        for (Map.Entry<Projectile, @Nullable Vec3> caught : shots.entrySet()) hang(caught);
        for (LivingEntity one : Spells.enemiesAround(owner, sl, middle(), radius + 2)) if (holds(one)) slow(one, now);
    }

    /** Close enough: it stays where it is and goes on coming. */
    private void hang(Map.Entry<Projectile, @Nullable Vec3> caught) {
        Projectile shot = caught.getKey();
        Vec3 spot = caught.getValue();
        if (spot == null) {
            if (distance(shot) <= HANGS) caught.setValue(shot.position());
        } else if (shot.position().distanceToSqr(spot) < 4) shot.setPos(spot);
        else caught.setValue(null);                                          // something carried it off
        shot.hurtMarked = true;
    }

    private void slow(LivingEntity one, long now) {
        double distance = distance(one);
        Tempo.apply(one, TEMPO, Math.clamp(distance / radius, SLOWEST, 1), LEASE);
        if (distance < LINE) {
            Vec3 in = middle().subtract(one.getBoundingBox().getCenter()).multiply(1, 0, 1), motion = one.getDeltaMovement();
            if (in.lengthSqr() > 0.01 && motion.dot(in.normalize()) > 0) {
                one.setDeltaMovement(motion.subtract(in.normalize().scale(motion.dot(in.normalize()))));
                one.hurtMarked = true;
            }
        }
        if (now - bodies.getOrDefault(one.getUUID(), -1000L) < AGAIN) return;
        bodies.put(one.getUUID(), now);
        held(one);
    }

    private void held(Entity thing) {
        if (onHeld != null) onHeld.accept(thing);
    }

    private void end() {
        if (!OPEN.remove(owner.getUUID(), this)) return;
        for (Projectile shot : shots.keySet()) if (!shot.isRemoved()) drop(shot);
        shots.clear();
        if (onEnd != null) onEnd.run();
    }

    /** It never had any strength left: it falls, and what does not fall is gone. */
    private static void drop(Projectile shot) {
        if (shot instanceof AbstractHurtingProjectile || shot.isNoGravity()) {
            shot.discard();
            return;
        }
        shot.setDeltaMovement(0, -0.05, 0);
        shot.hurtMarked = true;
    }

    // =========================
    // Events
    // =========================

    // after every level has ticked: ProjectileTempo has given the shots their own speed back by now
    @SubscribeEvent
    public static void onHalfWayServerTick(TickEvent.ServerTickEvent.Post event) {
        for (HalfWay field : List.copyOf(OPEN.values())) {
            LivingEntity owner = field.owner;
            try {
                if (!owner.isAlive() || owner.isRemoved() || owner.level() != field.level || field.ticksLeft() <= 0) field.end();
                else field.tick(field.level, field.level.getGameTime());
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A half way failed", e);
                OPEN.remove(owner.getUUID(), field);
            }
        }
    }

    /** A shot that is still on its way hits nothing of them. */
    @SubscribeEvent
    public static void onHalfWayShotLands(ProjectileImpactEvent event) {
        if (OPEN.isEmpty() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        HalfWay field = OPEN.get(hit.getEntity().getUUID());
        if (field != null && (field.shots.containsKey(event.getProjectile()) || field.comes(event.getProjectile())))
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /** Neither does a blow by hand or weapon. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onHalfWayAttack(LivingAttackEvent event) {
        if (OPEN.isEmpty()) return false;
        HalfWay field = OPEN.get(event.getEntity().getUUID());
        DamageSource source = event.getSource();
        if (field == null || field.owner != event.getEntity() || Spells.isSpellHit(field.owner) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return source.getEntity() instanceof LivingEntity striker && source.getDirectEntity() == striker && field.holds(striker);
    }

    /** Whom they strike has arrived. */
    @SubscribeEvent
    public static void onHalfWayHurt(LivingHurtEvent event) {
        if (OPEN.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity striker) || striker == event.getEntity()) return;
        HalfWay field = OPEN.get(striker.getUUID());
        if (field != null && event.getAmount() > 0) field.arrive(event.getEntity());
    }

    @SubscribeEvent
    public static void onHalfWayServerStops(ServerStoppingEvent event) {
        OPEN.clear();
    }
}
