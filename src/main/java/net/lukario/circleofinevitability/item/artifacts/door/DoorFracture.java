package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CastCheck;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Threshold Wall: the unsealed Door's leggings form (door-unsealed/CONTRACT.md, part 7).
 *
 * The bearer turns the key in the air and space in front of them cracks like a pane of night glass. The crack is not a
 * door: nothing goes through it. Every blow, missile and body of anyone who is not the bearer or a friend stops at it,
 * until it seals shut again a few seconds later.
 *
 *   Looking ahead    a WALL: three panes in a shallow arc RANGE blocks in front (WALL_TICKS, WALL_STRENGTH).
 *   Looking down     a RING: RING_PANES panes all round at RING_RADIUS blocks (RING_TICKS, RING_STRENGTH).
 *
 * What it stops (only what crosses a pane; the bearer and their friends pass both ways):
 *   - projectiles whose next step crosses a pane end there (strain PROJECTILE_STRAIN);
 *   - hits whose line from the attacker (or the blast's centre) to the victim crosses a pane are cancelled (strain =
 *     the damage). Damage that ignores invulnerability, and a strikeThrough (Spells.isPiercing), still land;
 *   - bodies that try to walk through are put back on their own side (strain BODY_STRAIN). What cannot be moved
 *     (Spells.cannotBeMoved) tears through once instead, at TEAR_STRAIN.
 * Strain past its strength shatters it early. When it seals by itself, or the bearer casts it again to close it, the
 * strain it held springs back: every enemy just beyond it within SNAP_RANGE takes SNAP_SHARE of it (at most SNAP_MAX)
 * and is thrown back. A shattered wall gives nothing back.
 *
 * It stays where it was cast. It closes quietly if the bearer leaves the leggings form, steps into the Spirit World,
 * dies, logs out, changes world or goes more than LEASH blocks away. After it closes the key rests REST ticks.
 *
 * Drawn with the mod's own effects (DoorFractureFx): picture models door/fracture_0..5 (growing cracks, painted by
 * tools/model_gen/door/fracture.py), door/fracture_impact and door/fracture_shard. No renderer of its own.
 *
 * Core wires POWER into the leggings form's R list (DoorUnsealed.only(POWER, Form.PANTS)).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorFracture {

    public enum Shape { WALL, RING }

    // ---------- numbers

    /** Blocks from the bearer's feet to the middle pane of a wall. */
    public static final double RANGE = 2.2;
    /** Half the width of the middle pane, and of the two wing panes either side of it. */
    public static final double WALL_HALF_WIDTH = 1.8, WING_HALF_WIDTH = 1.15;
    /** How far the wings turn back toward the bearer (degrees). */
    public static final double WING_TURN = 35;
    /** Panes in a ring, and the ring's radius. */
    public static final int RING_PANES = 8;
    public static final double RING_RADIUS = 2.8;
    /** Half the height of every pane. */
    public static final double HALF_HEIGHT = 1.8;
    /** Looking down further than this (pitch, degrees) raises a ring. */
    public static final float RING_PITCH = 55f;

    /** How long each stands (ticks). */
    public static final int WALL_TICKS = 160, RING_TICKS = 120;
    /** How much each holds before it shatters (damage, roughly). */
    public static final float WALL_STRENGTH = 90f, RING_STRENGTH = 70f;
    /** Strain added by a stopped projectile, a body put back and a body that tears through. */
    public static final float PROJECTILE_STRAIN = 6f, BODY_STRAIN = 1.5f, TEAR_STRAIN = 20f;
    /** The seal's spring-back: share of the strain, its cap, and how far beyond the wall it reaches. */
    public static final float SNAP_SHARE = 0.25f, SNAP_MAX = 12f;
    public static final double SNAP_RANGE = 5.0;
    /** The warning before it seals (ticks before the end). */
    public static final int WARN = 30;
    /** The bearer may not go further than this from it. */
    public static final double LEASH = 24.0;
    /** Rest after it closes (ticks). */
    public static final int REST = DoorRests.of(320);
    /** Ticks the cracks take to spread (only the look: it blocks at once). */
    public static final int GROW = 6;

    // ---------- the R entry

    public static final String ID = "door/unsealed/threshold_wall";
    public static final String NAME = "Threshold Wall";
    public static final String ICON = "door/threshold_wall";
    public static final int SEQUENCE = 7;
    public static final String DESCRIPTION = "Turn the key in the air and space before you cracks like night glass: "
            + "a wall of fractured space that stops every blow, missile and body that is not yours or a friend's. "
            + "Look down to crack it all round you instead. It seals shut after " + WALL_TICKS / 20 + " s (the ring "
            + RING_TICKS / 20 + " s), shatters if it takes too much, and as it seals the force it held springs back at "
            + "whoever stands beyond it. Cast again to seal it at once. Leggings only." + DoorRests.text(REST, "crack again");
    public static final UniquePower POWER = UniquePower.of(ID, NAME, ICON, SEQUENCE, 0, DESCRIPTION,
            (player, level) -> cast(player));

    static final String REST_UNTIL = "circle_of_inevitability_door_fracture_until";
    private static final String LANG = "circle_of_inevitability.door.unsealed.fracture.";

    /** Open fractures, one per bearer (server thread only). */
    private static final Map<UUID, Fracture> OPEN = new HashMap<>();
    /** Test players who count as wearing the leggings without a real key (DoorFractureTests). */
    static final Set<UUID> TEST_PANTS = ConcurrentHashMap.newKeySet();

    private DoorFracture() {}

    // =====================================================================================
    // A pane and a fracture
    // =====================================================================================

    /**
     * One flat, upright pane of cracked space. 'normal' is horizontal, unit length and points away from the bearer
     * (outward); 'right' is along the pane.
     */
    public record Pane(Vec3 center, Vec3 normal, Vec3 right, double halfWidth, double halfHeight) {

        static Pane facing(Vec3 center, Vec3 normal, double halfWidth, double halfHeight) {
            Vec3 n = new Vec3(normal.x, 0, normal.z).normalize();
            return new Pane(center, n, new Vec3(-n.z, 0, n.x), halfWidth, halfHeight);
        }

        /** Signed distance of a point from the pane's plane (+ = the far side, away from the bearer). */
        public double side(Vec3 at) {
            return at.subtract(center).dot(normal);
        }

        /** True if the straight line a..b passes through the pane, widened by 'margin' blocks all round. */
        public boolean crossed(Vec3 a, Vec3 b, double margin) {
            double da = side(a), db = side(b);
            if (da == 0 && db == 0) return false;
            if ((da > 0 && db > 0) || (da < 0 && db < 0)) return false;
            double t = da / (da - db);
            Vec3 at = a.add(b.subtract(a).scale(t));
            Vec3 off = at.subtract(center);
            return Math.abs(off.dot(right)) <= halfWidth + margin && Math.abs(off.y) <= halfHeight + margin;
        }

        /** Where the line a..b meets the pane's plane (the middle of the pane if it runs along it). */
        public Vec3 meeting(Vec3 a, Vec3 b) {
            double da = side(a), db = side(b);
            if (Math.abs(da - db) < 1.0e-6) return center;
            return a.add(b.subtract(a).scale(da / (da - db)));
        }

        /** The yaw an effect needs to face along this pane's normal (like an entity's yaw). */
        public float yaw() {
            return (float) Math.toDegrees(Math.atan2(-normal.x, normal.z));
        }

        AABB box(double grow) {
            double reach = Math.max(halfWidth, 0.5) + grow;
            return new AABB(center.x - reach, center.y - halfHeight - grow, center.z - reach,
                    center.x + reach, center.y + halfHeight + grow, center.z + reach);
        }
    }

    /** One open fracture. */
    static final class Fracture {
        final UUID owner;
        final ServerLevel level;
        final Shape shape;
        final List<Pane> panes;
        final long opened, ends;
        final float strength;
        final String tag;
        float strain;
        int impacts;
        boolean warned;
        /** Unmovable bodies that already tore through (once each). */
        final Set<UUID> torn = new HashSet<>();

        Fracture(ServerPlayer owner, ServerLevel level, Shape shape, List<Pane> panes, long now) {
            this.owner = owner.getUUID();
            this.level = level;
            this.shape = shape;
            this.panes = panes;
            this.opened = now;
            this.ends = now + (shape == Shape.WALL ? WALL_TICKS : RING_TICKS);
            this.strength = shape == Shape.WALL ? WALL_STRENGTH : RING_STRENGTH;
            this.tag = "door_fracture_" + UUID.randomUUID();
        }

        int life() {
            return (int) (ends - opened);
        }

        Vec3 middle() {
            Vec3 sum = Vec3.ZERO;
            for (Pane pane : panes) sum = sum.add(pane.center());
            return sum.scale(1.0 / panes.size());
        }

        /** The pane a..b crosses, or null. */
        Pane crossing(Vec3 a, Vec3 b, double margin) {
            for (Pane pane : panes) if (pane.crossed(a, b, margin)) return pane;
            return null;
        }

        AABB box(double grow) {
            AABB box = null;
            for (Pane pane : panes) box = box == null ? pane.box(grow) : box.minmax(pane.box(grow));
            return box;
        }
    }

    // =====================================================================================
    // The R entry
    // =====================================================================================

    /** Threshold Wall: true if a fracture opened (or the open one was sealed). Refusals tell why and cost nothing. */
    public static boolean cast(ServerPlayer p) {
        if (p == null || !(p.level() instanceof ServerLevel sl) || !p.isAlive() || p.isSpectator()) return false;
        Fracture open = OPEN.get(p.getUUID());
        if (open != null) {                                                    // cast again: it seals now
            seal(open, true);
            return true;
        }
        if (CastCheck.check(p).fx(DoorTeleportFx::refused)
                .unless(DoorUnsealed.swapping(p), line("turning", "The key is still changing its form."))
                .form(pants(p), line("form", "The Threshold Wall answers only while you wear the leggings."))
                .notHidden(DoorHidden.isHidden(p), line("hidden", "In the Spirit World there is no space here to crack."))
                .rested(restLeft(p), left -> line("rest", "Space is still settling: the wall cracks again in %s s.", CastCheck.seconds(left)))
                .refused()) return false;
        raise(p, p.getXRot() > RING_PITCH ? Shape.RING : Shape.WALL);
        return true;
    }

    /** Opens a fracture of this shape for 'p' now, past every gate (the cast and the tests). Replaces any open one. */
    static Fracture raise(ServerPlayer p, Shape shape) {
        ServerLevel sl = (ServerLevel) p.level();
        Fracture old = OPEN.remove(p.getUUID());
        if (old != null) DoorFractureFx.clear(old);
        Fracture f = new Fracture(p, sl, shape, panes(p, shape), sl.getGameTime());
        OPEN.put(p.getUUID(), f);
        DoorFractureFx.open(f);
        return f;
    }

    /** The panes for a cast by 'p' where they stand now. */
    static List<Pane> panes(ServerPlayer p, Shape shape) {
        List<Pane> panes = new ArrayList<>();
        Vec3 feet = p.position();
        double y = feet.y + HALF_HEIGHT - 0.2;                                 // the panes stand on the ground, a little into it
        if (shape == Shape.RING) {
            for (int i = 0; i < RING_PANES; i++) {
                double a = Math.PI * 2 * i / RING_PANES;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 c = new Vec3(feet.x + out.x * RING_RADIUS, y, feet.z + out.z * RING_RADIUS);
                double half = RING_RADIUS * Math.tan(Math.PI / RING_PANES) + 0.15;  // the edges overlap a little: no gaps
                panes.add(Pane.facing(c, out, half, HALF_HEIGHT));
            }
            return panes;
        }
        Vec3 look = flat(p.getLookAngle());
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3 mid = new Vec3(feet.x + look.x * RANGE, y, feet.z + look.z * RANGE);
        panes.add(Pane.facing(mid, look, WALL_HALF_WIDTH, HALF_HEIGHT));
        double turn = Math.toRadians(WING_TURN);
        for (int s = -1; s <= 1; s += 2) {
            // each wing hinges on the middle pane's edge and turns back toward the bearer
            Vec3 hinge = mid.add(right.scale(s * WALL_HALF_WIDTH));
            Vec3 along = right.scale(s * Math.cos(turn)).add(look.scale(-Math.sin(turn)));
            Vec3 c = hinge.add(along.scale(WING_HALF_WIDTH - 0.1));
            Vec3 normal = look.scale(Math.cos(turn)).add(right.scale(s * Math.sin(turn)));
            panes.add(Pane.facing(c, normal, WING_HALF_WIDTH, HALF_HEIGHT));
        }
        return panes;
    }

    // =====================================================================================
    // What it tells the rest of the mod
    // =====================================================================================

    /** True while this player has a fracture open. */
    public static boolean isOpen(ServerPlayer p) {
        return OPEN.containsKey(p.getUUID());
    }

    /** Ticks until the open fracture seals by itself (0 if none). */
    public static int ticksLeft(ServerPlayer p) {
        Fracture f = OPEN.get(p.getUUID());
        return f == null ? 0 : (int) Math.max(0, f.ends - f.level.getGameTime());
    }

    /** The strain the open fracture holds (0 if none). */
    public static float strain(ServerPlayer p) {
        Fracture f = OPEN.get(p.getUUID());
        return f == null ? 0 : f.strain;
    }

    /** Ticks of rest left before it can crack again. */
    public static int restLeft(ServerPlayer p) {
        long until = p.getPersistentData().getLongOr(REST_UNTIL, 0L);
        return (int) Math.max(0, until - p.level().getGameTime());
    }

    /** Ends the rest (tests, creative helpers). */
    public static void rested(ServerPlayer p) {
        p.getPersistentData().remove(REST_UNTIL);
    }

    /**
     * True if a fracture in this level stands between 'from' and 'to' for 'attacker' (null = nobody): any open
     * fracture whose bearer is not the attacker and not the attacker's friend. Other parts may ask it before they
     * strike through (it is what this part itself uses for hits).
     */
    public static boolean blocks(ServerLevel level, Vec3 from, Vec3 to, Entity attacker) {
        return blocking(level, from, to, attacker) != null;
    }

    private static Fracture blocking(ServerLevel level, Vec3 from, Vec3 to, Entity attacker) {
        for (Fracture f : OPEN.values()) {
            if (f.level != level || passes(f, attacker)) continue;
            if (f.crossing(from, to, 0) != null) return f;
        }
        return null;
    }

    /** Closes the player's fracture at once, with no spring-back (the rest still starts). */
    public static void close(ServerPlayer p) {
        Fracture f = OPEN.get(p.getUUID());
        if (f != null) end(f, End.QUIET);
    }

    // =====================================================================================
    // Every tick
    // =====================================================================================

    @SubscribeEvent
    public static void onDoorFractureLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel sl) || OPEN.isEmpty()) return;
        for (Fracture f : List.copyOf(OPEN.values())) {
            if (f.level == sl && OPEN.get(f.owner) == f) tick(f);
        }
    }

    private static void tick(Fracture f) {
        ServerLevel sl = f.level;
        long now = sl.getGameTime();
        ServerPlayer owner = sl.getServer().getPlayerList().getPlayer(f.owner);
        if (owner == null || !owner.isAlive() || owner.level() != sl || owner.isSpectator()
                || DoorHidden.isHidden(owner) || DoorUnsealed.swapping(owner) || !pants(owner)
                || owner.position().distanceTo(f.middle()) > LEASH) {
            end(f, End.QUIET);
            return;
        }
        if (now >= f.ends) {
            seal(f, false);
            return;
        }
        if (!f.warned && now >= f.ends - WARN) {
            f.warned = true;
            DoorFractureFx.warn(f);
        }
        AABB box = f.box(4);
        stopProjectiles(f, owner, box);
        if (OPEN.get(f.owner) != f) return;                                    // it shattered
        holdBodies(f, owner, box);
        if (OPEN.get(f.owner) != f) return;
        DoorFractureFx.idle(f, (int) (now - f.opened));
    }

    /** Projectiles of anyone but the bearer and their friends end where their next step would cross a pane. */
    private static void stopProjectiles(Fracture f, ServerPlayer owner, AABB box) {
        for (Projectile projectile : f.level.getEntitiesOfClass(Projectile.class, box, Entity::isAlive)) {
            if (passes(f, projectile.getOwner())) continue;
            Vec3 now = projectile.position();
            Vec3 next = now.add(projectile.getDeltaMovement());
            Vec3 before = new Vec3(projectile.xo, projectile.yo, projectile.zo);
            Pane pane = f.crossing(now, next, 0.1);
            if (pane == null) pane = f.crossing(before, now, 0.1);             // already through this tick: still stopped
            if (pane == null) continue;
            Vec3 at = pane.meeting(before, next);
            projectile.discard();
            DoorFractureFx.block(f, pane, at, true);
            strain(f, PROJECTILE_STRAIN);
            if (OPEN.get(f.owner) != f) return;
        }
    }

    /** Bodies of anyone but the bearer and their friends that cross a pane are put back on their own side. */
    private static void holdBodies(Fracture f, ServerPlayer owner, AABB box) {
        for (LivingEntity body : f.level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (body.isSpectator() || passes(f, body)) continue;
            double half = body.getBbHeight() * 0.5;
            Vec3 now = body.position().add(0, half, 0);
            Vec3 before = new Vec3(body.xo, body.yo + half, body.zo);
            Pane pane = f.crossing(before, now, body.getBbWidth() * 0.5);
            if (pane == null) continue;
            if (Spells.cannotBeMoved(body)) {
                if (f.torn.add(body.getUUID())) {                              // too heavy to hold: it tears through once
                    DoorFractureFx.block(f, pane, pane.meeting(before, now), false);
                    strain(f, TEAR_STRAIN);
                    if (OPEN.get(f.owner) != f) return;
                }
                continue;
            }
            putBack(body, pane, pane.side(before) >= 0);
            DoorFractureFx.block(f, pane, pane.meeting(before, now), false);
            strain(f, BODY_STRAIN);
            if (OPEN.get(f.owner) != f) return;
        }
    }

    /** Puts a body back on its own side of the pane ('far' = the side away from the bearer) and pushes it off. */
    private static void putBack(LivingEntity body, Pane pane, boolean far) {
        Vec3 away = far ? pane.normal() : pane.normal().reverse();
        Vec3 off = body.position().subtract(pane.center());
        double along = off.dot(pane.right());
        double out = body.getBbWidth() * 0.5 + 0.35;
        Vec3 spot = pane.center().add(pane.right().scale(along)).add(away.scale(out));
        body.teleportTo(spot.x, body.getY(), spot.z);
        body.setDeltaMovement(away.x * 0.45, 0.15, away.z * 0.45);
        body.hurtMarked = true;
    }

    // =====================================================================================
    // Hits across it
    // =====================================================================================

    /** A hit whose line crosses a fracture (from anyone but its bearer and their friends) does not land. */
    @SubscribeEvent
    public static boolean onDoorFractureAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (OPEN.isEmpty() || !(victim.level() instanceof ServerLevel sl)) return false;
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living && Spells.isPiercing(living)) return false;
        Vec3 from = from(source, attacker);
        if (from == null) return false;
        Vec3 to = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
        if (from.distanceToSqr(to) > 32 * 32) return false;
        Fracture f = blocking(sl, from, to, attacker);
        if (f == null) return false;
        Pane pane = f.crossing(from, to, 0);
        DoorFractureFx.block(f, pane, pane.meeting(from, to), true);
        if (source.getDirectEntity() instanceof Projectile projectile) projectile.discard();
        strain(f, Math.max(1f, event.getAmount()));
        return true;
    }

    /** Where a hit comes from: the blast's centre, the missile, or the attacker's eyes; null for hits from nowhere. */
    private static Vec3 from(DamageSource source, Entity attacker) {
        Entity direct = source.getDirectEntity();
        if (direct != null && direct != attacker) {                            // a missile: where it was a moment ago
            return new Vec3(direct.xo, direct.yo + direct.getBbHeight() * 0.5, direct.zo);
        }
        if (attacker != null) return attacker.getEyePosition();
        return source.getSourcePosition();
    }

    // =====================================================================================
    // Strain, sealing and shattering
    // =====================================================================================

    private enum End { SEALED, SHATTERED, QUIET }

    private static void strain(Fracture f, float amount) {
        f.strain += amount;
        if (f.strain >= f.strength) end(f, End.SHATTERED);
    }

    /** Seals it (by itself, or cast again): the strain springs back at the enemies beyond it. */
    private static void seal(Fracture f, boolean early) {
        end(f, End.SEALED);
        float damage = Math.min(SNAP_MAX, f.strain * SNAP_SHARE);
        ServerPlayer owner = f.level.getServer().getPlayerList().getPlayer(f.owner);
        if (owner == null || damage < 1f) return;
        Set<LivingEntity> struck = new HashSet<>();
        for (Pane pane : f.panes) {
            AABB reach = pane.box(SNAP_RANGE);
            for (LivingEntity e : f.level.getEntitiesOfClass(LivingEntity.class, reach, LivingEntity::isAlive)) {
                if (e == owner || !Spells.isEnemy(owner, e) || struck.contains(e)) continue;
                Vec3 at = e.position().add(0, e.getBbHeight() * 0.5, 0);
                double side = pane.side(at);
                Vec3 off = at.subtract(pane.center());
                if (side <= 0 || side > SNAP_RANGE || Math.abs(off.dot(pane.right())) > pane.halfWidth() + 1) continue;
                struck.add(e);
                Spells.strike(owner, e, damage);
                Spells.push(e, pane.center().subtract(pane.normal()), 0.7, 0.25);
                DoorFractureFx.snap(f, pane, e);
            }
        }
    }

    private static void end(Fracture f, End how) {
        if (OPEN.get(f.owner) == f) OPEN.remove(f.owner);
        else return;
        switch (how) {
            case SEALED -> DoorFractureFx.seal(f);
            case SHATTERED -> DoorFractureFx.shatter(f);
            case QUIET -> DoorFractureFx.clear(f);
        }
        ServerPlayer owner = f.level.getServer().getPlayerList().getPlayer(f.owner);
        if (owner != null) {
            if (!owner.isCreative()) owner.getPersistentData().putLong(REST_UNTIL, owner.level().getGameTime() + REST);
            if (how == End.SHATTERED) tell(owner, "shattered", "The wall took too much and shatters.");
        }
    }

    // ---------- closing quietly

    @SubscribeEvent
    public static void onDoorFractureLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) close(p);
    }

    @SubscribeEvent
    public static void onDoorFractureChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) close(p);
    }

    @SubscribeEvent
    public static void onDoorFractureDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) close(p);
    }

    // =====================================================================================
    // Helpers
    // =====================================================================================

    /** True if 'who' goes through this fracture as if it were not there: its bearer and the bearer's friends. */
    private static boolean passes(Fracture f, Entity who) {
        if (who == null) return false;
        if (who.getUUID().equals(f.owner)) return true;
        ServerPlayer owner = f.level.getServer().getPlayerList().getPlayer(f.owner);
        return owner != null && who instanceof LivingEntity living && Spells.isFriend(owner, living);
    }

    /** True if the player wears the key in its leggings form. */
    static boolean pants(ServerPlayer p) {
        return DoorUnsealed.form(p) == DoorUnsealed.Form.PANTS || TEST_PANTS.contains(p.getUUID());
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** One of the wall's lines: its translation key under LANG, with the English fallback. */
    private static Component line(String key, String fallback, Object... args) {
        return Component.translatableWithFallback(LANG + key, fallback, args);
    }

    private static void tell(ServerPlayer p, String key, String fallback) {
        p.sendOverlayMessage(Component.translatableWithFallback(LANG + key, fallback));
    }

    /** Forgets every open fracture without effects (tests). */
    static void reset(ServerPlayer p) {
        Fracture f = OPEN.remove(p.getUUID());
        if (f != null) DoorFractureFx.clear(f);
        TEST_PANTS.remove(p.getUUID());
        rested(p);
    }

    /** Runs one tick of this player's fracture now (tests). */
    static void tickNow(ServerPlayer p) {
        Fracture f = OPEN.get(p.getUUID());
        if (f != null) tick(f);
    }

    /** The open fracture of this player, or null (tests). */
    static Fracture of(ServerPlayer p) {
        return OPEN.get(p.getUUID());
    }
}
