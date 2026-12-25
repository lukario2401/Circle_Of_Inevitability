package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A model that flies and hits things: thrown daggers, bolts, shells, cards...
 * Describe it once like a ModelFx (every method returns a NEW copy), then fire it from any ability:
 *
 *   private static final Shot DAGGER = Shot.of(DAGGER_MODEL)   // a ModelFx whose TOP (up in Blockbench) is its front
 *           .speed(3.0)              // blocks per tick
 *           .range(32)               // how far it flies if nothing is in the way
 *           .width(0.4)              // how close its path must pass to an enemy's body to hit it
 *           .tip(0.6)                // blocks from the model's pivot to its tip, so the tip (not the middle) stops at the target
 *           .trail(DAGGER_STREAK)    // a SlashFx.line drawn along its path (optional)
 *           .stick(40);              // stays stuck in a block it hits for 2 seconds (optional)
 *
 *   int arrives = DAGGER
 *           .onHit((target, at) -> Spells.strike(player, target, 12f))      // when it reaches an enemy
 *           .onEnd((at, hitBlock) -> ParticleShapes.burst(sl, DUST, at, 8, 0.05, 0.2))   // where its flight ends
 *           .fire(player, sl, from, direction);
 *
 * It stops at the first enemy in its way; .pierce() makes it fly through all of them (each is hit once).
 * .windup(4) makes it hang in the air for 4 ticks before it leaves.
 * .splitOnEnd(8, 16, SHARD) makes it burst where it ends into 8 smaller shots: one at each enemy within 16 blocks
 * (nearest first), the rest scattered down and out. SHARD is any Shot with its own onHit/onEnd. Shot.scatter(...)
 * does the same burst from anywhere.
 *
 * How it works: the whole flight is worked out when it is fired (where the first block or enemy is), the model is
 * told to fly exactly that far, and the hits are delivered with Later.run when it gets there. An enemy that has
 * moved well out of the way by then is missed. Give it a model without keys of its own.
 * For a model that has an animation of its own (hovers first, flies in a curve...) use AnimatedShot.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Shot {

    @FunctionalInterface
    public interface Hit {
        /** 'at' = the point of the flight path nearest to the target. */
        void hit(LivingEntity target, Vec3 at);
    }

    @FunctionalInterface
    public interface End {
        /** 'at' = where the flight ended; hitBlock = it ended on a block (false: on an enemy, or at the end of its range). */
        void end(Vec3 at, boolean hitBlock);
    }

    /** An enemy further than this (plus the shot's width) from the path when the shot arrives has dodged it. */
    private static final double DODGE_ROOM = 2.0;

    private ModelFx model;
    private double speed = 2.5;
    private double range = 24.0;
    private double width = 0.4;
    private double tip = 0.0;
    private boolean pierce = false;
    private int windup = 0;
    private int stick = 0;
    private SlashFx trail = null;
    private Hit onHit = null;
    private End onEnd = null;
    private int splitCount = 0;
    private double splitReach = 0;
    private Shot splitShard = null;

    private Shot() {}

    private Shot copy() {
        Shot c = new Shot();
        c.model = model; c.speed = speed; c.range = range; c.width = width; c.tip = tip;
        c.pierce = pierce; c.windup = windup; c.stick = stick; c.trail = trail; c.onHit = onHit; c.onEnd = onEnd;
        c.splitCount = splitCount; c.splitReach = splitReach; c.splitShard = splitShard;
        return c;
    }

    /** A shot that looks like this model. Its top (up in Blockbench) points the way it flies. */
    public static Shot of(ModelFx model) {
        Shot shot = new Shot();
        shot.model = model;
        return shot;
    }

    // ---------- customization (each returns a copy) ----------

    /** Another look for the same shot (e.g. a bigger or tinted copy of the model). */
    public Shot model(ModelFx model) { Shot c = copy(); c.model = model; return c; }

    /** Blocks per tick (20 = one block per tick for a whole second). */
    public Shot speed(double blocksPerTick) { Shot c = copy(); c.speed = Math.max(0.05, blocksPerTick); return c; }

    /** How far it flies when nothing stops it. */
    public Shot range(double blocks) { Shot c = copy(); c.range = Math.max(0.5, blocks); return c; }

    /** How fat its path is: it hits enemies whose body comes within this many blocks of the line it flies along. */
    public Shot width(double blocks) { Shot c = copy(); c.width = Math.max(0.0, blocks); return c; }

    /** Blocks from the model's pivot to its tip (at the scale you play it), so the tip is what reaches the target. */
    public Shot tip(double blocks) { Shot c = copy(); c.tip = blocks; return c; }

    /** Flies through enemies instead of stopping at the first one. Every enemy on the path is hit once. */
    public Shot pierce() { Shot c = copy(); c.pierce = true; return c; }

    /** Appears and hangs in the air for this many ticks before it flies. */
    public Shot windup(int ticks) { Shot c = copy(); c.windup = Math.max(0, ticks); return c; }

    /** Stays stuck in the block it hits for this many ticks (0 = disappears on impact). A model with .spin(...) stops turning there. */
    public Shot stick(int ticks) { Shot c = copy(); c.stick = Math.max(0, ticks); return c; }

    /** A streak drawn along its path as it flies (a SlashFx.line). null = none. */
    public Shot trail(SlashFx line) { Shot c = copy(); c.trail = line; return c; }

    /** What happens to each enemy it reaches. */
    public Shot onHit(Hit hit) { Shot c = copy(); c.onHit = hit; return c; }

    /** What happens where its flight ends (on a block, on the enemy that stopped it, or at the end of its range). */
    public Shot onEnd(End end) { Shot c = copy(); c.onEnd = end; return c; }

    /** Where its flight ends it bursts into 'count' 'shard' shots, at the enemies within 'reach' first (after onEnd). */
    public Shot splitOnEnd(int count, double reach, Shot shard) {
        Shot c = copy(); c.splitCount = Math.max(0, count); c.splitReach = reach; c.splitShard = shard; return c;
    }

    // ---------- what it is (for Transit, which can fly a shot itself when it is steered) ----------

    ModelFx look() { return model; }
    double blocksPerTick() { return speed; }
    double reach() { return range; }
    double pathWidth() { return width; }
    double tipLength() { return tip; }
    boolean goesThrough() { return pierce; }
    SlashFx streak() { return trail; }
    Hit hitAction() { return onHit; }

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> SURE = new java.util.ArrayList<>();

    /** Once: while it says true for a caster, their shots fly at whoever they look at and nobody gets out of the way in time. */
    public static void addSure(java.util.function.Predicate<LivingEntity> rule) { SURE.add(rule); }

    private static final java.util.List<java.util.function.ToDoubleFunction<LivingEntity>> PACE = new java.util.ArrayList<>();

    /** Once: the share of its speed at which this one's shots fly (1: as ever). The slowest rule counts. */
    public static void addPace(java.util.function.ToDoubleFunction<LivingEntity> rule) { PACE.add(rule); }

    private static double pace(LivingEntity owner) {
        double pace = 1;
        for (var rule : PACE) pace = Math.min(pace, Math.clamp(rule.applyAsDouble(owner), .05, 1));
        return pace;
    }

    private static boolean isSure(LivingEntity owner) {
        for (var rule : SURE) if (rule.test(owner)) return true;
        return false;
    }

    // ---------- firing ----------

    /**
     * Fires it from 'from' along 'direction'. 'owner' is who it belongs to: it decides who counts as an enemy.
     * @return how many ticks from now its flight ends
     */
    public int fire(LivingEntity owner, ServerLevel sl, Vec3 from, Vec3 direction) {
        if(Prediction.active(owner) && direction.normalize().dot(owner.getLookAngle())>.85) {
            LivingEntity target=Spells.aimEnemy(owner,sl,range);
            if(target!=null)direction=Prediction.aim(owner,target,from,speed);
        }
        boolean sure = isSure(owner);
        LivingEntity sureOf = sure ? Spells.aimEnemy(owner, sl, range) : null;
        if (sureOf != null) direction = sureOf.getBoundingBox().getCenter().subtract(from);
        Vec3 dir = direction.normalize();
        Vec3 far = from.add(dir.scale(range));
        BlockHitResult wall = sl.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        boolean hitBlock = wall.getType() != HitResult.Type.MISS;
        Vec3 stop = wall.getLocation();

        List<LivingEntity> inTheWay = Spells.enemiesOnLine(owner, sl, from, stop, width);   // nearest first
        if (!pierce && !inTheWay.isEmpty()) {
            LivingEntity first = inTheWay.get(0);
            stop = from.add(dir.scale(alongPath(first, from, dir, from.distanceTo(stop))));
            hitBlock = false;
            inTheWay = List.of(first);
        }

        double distance = Math.max(0.3, from.distanceTo(stop));
        int flight = Math.max(1, (int) Math.ceil(distance / (speed * pace(owner))));
        int arrive = windup + flight;

        // The model: modelAlong points its top along the flight, so up(...) in its keys moves it along that line.
        boolean sticks = hitBlock && stick > 0;
        float travel = (float) Math.max(0.0, distance - tip + (sticks ? 0.3 : 0.0));   // a stuck one ends a little way in
        ModelFx flying = model.lifetime(arrive + (sticks ? stick : 2)).fade(0, sticks ? Math.min(stick, 8) : 2);
        if (sticks && model.spinDegrees() != 0f) {
            // something stuck in a wall must not keep whirling: the spin becomes an animation that ends on arrival
            flying = flying.spin(0f).during(0, arrive, ModelFx.pose().spin(model.spinDegrees() * arrive));
        }
        if (windup > 0) {
            flying = flying
                    .key(0, ModelFx.pose().up(-0.2f).scale(0.3f).alpha(0f))
                    .key(windup, ModelFx.pose().up(-0.6f).scale(1f).alpha(1f), ModelFx.Ease.OUT_BACK)   // appears, drawn back
                    .key(arrive, ModelFx.pose().up(travel));
        } else {
            flying = flying.key(arrive, ModelFx.pose().up(travel));
        }
        ParticleShapes.modelAlong(sl, flying, from, dir);
        if (trail != null) {
            ParticleShapes.slashBetween(sl, trail.delay(windup).sweep(flight).lifetime(flight * 2 + 4), from, stop);
        }

        // The hits, each at the tick the shot gets that far.
        if (onHit != null) {
            Hit hit = onHit;
            for (LivingEntity target : inTheWay) {
                double along = alongPath(target, from, dir, distance);
                Vec3 at = from.add(dir.scale(along));
                int when = windup + (int) Math.round(flight * along / distance);
                Later.run(sl, when, () -> {
                    if (!target.isAlive() || target.level() != sl) return;
                    if (!sure && Spells.distanceToBody(target, at) > width + DODGE_ROOM) return;    // it got out of the way
                    hit.hit(target, at);
                });
            }
        }
        if (onEnd != null || (splitShard != null && splitCount > 0)) {
            End end = onEnd;
            Vec3 where = stop;
            boolean onBlock = hitBlock;
            Shot shard = splitShard;
            int count = splitCount;
            double reach = splitReach;
            Later.run(sl, arrive, () -> {
                if (end != null) end.end(where, onBlock);
                if (shard != null && count > 0) scatter(owner, sl, onBlock ? where.subtract(dir.scale(0.6)) : where, shard, count, reach);
            });
        }
        return arrive;
    }

    /** How far along the path (0..max) the target's middle is. */
    private static double alongPath(LivingEntity target, Vec3 from, Vec3 dir, double max) {
        return Mth.clamp(target.getBoundingBox().getCenter().subtract(from).dot(dir), 0.0, max);
    }

    /**
     * Fires 'count' 'shard' shots out of 'at': one at each enemy within 'reach' (nearest first), the rest scattered
     * down and out so they burst on the ground. A few leave each tick, so a big burst fans out.
     */
    public static void scatter(LivingEntity owner, ServerLevel sl, Vec3 at, Shot shard, int count, double reach) {
        if (!Spells.casterStillHere(owner, sl)) return;
        List<LivingEntity> near = new java.util.ArrayList<>(Spells.enemiesAround(owner, sl, at, reach));
        near.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        var random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 aim;
            if (i < near.size()) {
                aim = near.get(i).getBoundingBox().getCenter().subtract(at);
            } else {
                double a = random.nextDouble() * Math.PI * 2;
                aim = new Vec3(Math.cos(a), -0.4 - random.nextDouble() * 0.8, Math.sin(a));
            }
            if (aim.lengthSqr() < 1.0E-4) aim = new Vec3(0, -1, 0);
            Vec3 dir = aim.normalize();
            Runnable go = () -> shard.fire(owner, sl, at.add(dir.scale(0.5)), dir);
            int delay = i / 4;
            if (delay <= 0) go.run();
            else Later.run(sl, delay, go);
        }
    }
}
