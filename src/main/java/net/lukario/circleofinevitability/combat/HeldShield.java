package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * A body held before somebody: grabbed by the collar, carried in front of whoever holds it wherever they turn, and what comes from there
 * hits it instead of them. Then it is let go, thrown, or it tears itself free. For players and mobs on both ends, from any class:
 *
 *   HeldShield.of(target)
 *           .lasts(80)                              // let go after 4 seconds (default)
 *           .tearsFree(40)                          // it gets loose by itself after 2 (default: never before the time is up)
 *           .onTake((held, from) -> ...)            // it has just taken a blow for its holder, which came from there: a look
 *           .onEnd((held, how) -> ...)              // once, however it ended: RELEASED, THROWN, TORN_FREE, DIED, LOST
 *           .hold(caster, sl);                      // false: this one cannot be held (canHold)
 *
 *   HeldShield.heldBy(caster)     HeldShield.holderOf(target)      // null: nobody
 *   HeldShield.release(caster);                                    // sets it down
 *   HeldShield.throwHeld(caster, 8, (body, struck, at) -> ...);    // it flies 8 blocks where the holder looks: 'struck' is the enemy
 *                                                                  // it landed on, or null. Its damage is yours to do
 *
 * While it is held it can do nothing (a root on everything, of this class only) and faces away from its holder. One body for each holder.
 * What it takes: every blow, shot, blast and ability whose source stands in front of the holder. What it does not take: what comes from
 * behind or from nowhere (poison, fire, a fall), what pierces shields (Spells.strikeThrough, strikeTrue), and the held one itself.
 * It cannot hold a boss, whoever cannot be moved or rooted, or its own vehicle. It asks for no Sequence, does no damage and has no look
 * of its own. Kept in memory only. The guide with examples: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HeldShield {

    /** Let go of (or its time was up), thrown, loose by itself, dead, or suddenly somewhere else (it, or its holder). */
    public enum End { RELEASED, THROWN, TORN_FREE, DIED, LOST }

    /** A thrown body has come down at 'at'. struck: the enemy of the thrower it came down on, or null. */
    @FunctionalInterface
    public interface Landing {
        void lands(LivingEntity body, @Nullable LivingEntity struck, Vec3 at);
    }

    /** Between the two bodies, in blocks. */
    private static final double GAP = 0.2;
    /** How much closer it may be drawn where there is no room (a share of the full distance). */
    private static final double[] CLOSER = {1, 0.75, 0.5, 0.25};
    /** Further from its holder than this it is lost: something has carried one of the two away. */
    private static final double LOST_AT = 4;
    /** What is within so many degrees of where the holder looks (level) comes from the front. */
    private static final double FRONT = 75;
    /** A held player is only moved when they are this far from their place: each time is a teleport on their screen. */
    private static final double PLAYER_STRAYS = 0.35;
    private static final int ROOT_EVERY = 5;
    private static final String SOURCE = "held_shield";

    // A thrown body
    private static final double FLIES = 0.8, ARC = 0.7, STRIKES_WITHIN = 0.3;
    private static final double UP_MOST = 0.5, DOWN_MOST = -0.4;

    /** Who is holding, and what. */
    private static final Map<UUID, HeldShield> HOLDS = new HashMap<>();

    private final LivingEntity held;
    private int lasts = 80, tearsFree = Integer.MAX_VALUE;
    private @Nullable BiConsumer<LivingEntity, Vec3> onTake;
    private @Nullable BiConsumer<LivingEntity, End> onEnd;

    private LivingEntity holder;
    private ServerLevel level;
    private int age;
    /** It is taking a blow right now: that one is not passed on again. */
    private boolean taking;

    private HeldShield(LivingEntity held) {
        this.held = held;
    }

    // =========================
    // Holding
    // =========================

    public static HeldShield of(LivingEntity held) {
        return new HeldShield(held);
    }

    public HeldShield lasts(int ticks) {
        this.lasts = Math.max(1, ticks);
        return this;
    }

    /** It gets loose by itself after so many ticks, if that is sooner. */
    public HeldShield tearsFree(int ticks) {
        this.tearsFree = Math.max(1, ticks);
        return this;
    }

    /** It took a blow for its holder. The spot is where that came from. */
    public HeldShield onTake(BiConsumer<LivingEntity, Vec3> action) {
        this.onTake = action;
        return this;
    }

    public HeldShield onEnd(BiConsumer<LivingEntity, End> action) {
        this.onEnd = action;
        return this;
    }

    /** Grabs it. Whoever the holder held before is let go. False: it cannot be held, and nothing happens. */
    public boolean hold(LivingEntity by, ServerLevel sl) {
        if (level != null || !canHold(by, held) || held.level() != sl || by.level() != sl) return false;
        release(by);
        holder = by;
        level = sl;
        held.stopRiding();
        HOLDS.put(by.getUUID(), this);
        carry();
        return true;
    }

    /** Can this one be held by them at all: not a boss, not what nothing moves or roots, not held by somebody already. */
    public static boolean canHold(LivingEntity by, LivingEntity one) {
        return one != by && one.isAlive() && !one.isRemoved() && one != by.getVehicle() && !Spells.isBoss(one) && !Spells.cannotBeMoved(one)
                && !Root.isImmune(one, RootRestriction.MOVE) && holderOf(one) == null && heldBy(one) == null;
    }

    public static @Nullable LivingEntity heldBy(LivingEntity holder) {
        HeldShield hold = HOLDS.get(holder.getUUID());
        return hold == null ? null : hold.held;
    }

    public static @Nullable LivingEntity holderOf(LivingEntity held) {
        for (HeldShield hold : HOLDS.values()) if (hold.held == held) return hold.holder;
        return null;
    }

    /** How long they can still hold on to it (0: they hold nobody). */
    public static int ticksLeft(LivingEntity holder) {
        HeldShield hold = HOLDS.get(holder.getUUID());
        return hold == null ? 0 : Math.max(0, Math.min(hold.lasts, hold.tearsFree) - hold.age);
    }

    public static void release(LivingEntity holder) {
        HeldShield hold = HOLDS.get(holder.getUUID());
        if (hold != null) hold.end(End.RELEASED);
    }

    private void end(End how) {
        if (!HOLDS.remove(holder.getUUID(), this)) return;
        Root.removeOwned(held, SOURCE);
        held.fallDistance = 0;
        if (onEnd != null) onEnd.accept(held, how);
    }

    private void tick() {
        if (!Spells.casterStillHere(holder, level)) end(End.LOST);
        else if (!held.isAlive()) end(End.DIED);
        else if (held.isRemoved() || held.level() != level || held.distanceToSqr(holder) > LOST_AT * LOST_AT + held.getBbWidth() * held.getBbWidth()) end(End.LOST);
        else if (++age >= tearsFree || Root.isImmune(held, RootRestriction.MOVE)) end(End.TORN_FREE);
        else if (age >= lasts) end(End.RELEASED);
        else carry();
    }

    /** Before its holder, its back to them, as far away as there is room. */
    private void carry() {
        if (age % ROOT_EVERY == 0) Root.applyOwned(held, SOURCE, ROOT_EVERY * 2, RootRestriction.EVERYTHING);
        Vec3 look = Spells.flatLook(holder);
        double out = (holder.getBbWidth() + held.getBbWidth()) / 2 + GAP;
        for (double share : CLOSER) {
            Vec3 spot = holder.position().add(look.scale(out * share));
            if (!Teleport.fits(held, level, spot)) continue;
            put(held, spot, Spells.yawOf(look));
            return;
        }
    }

    private static void put(LivingEntity one, Vec3 spot, float yaw) {
        one.fallDistance = 0;
        if (one instanceof Player) {                                       // turns its own head, and is only pulled along when it strays
            if (one.position().distanceToSqr(spot) > PLAYER_STRAYS * PLAYER_STRAYS) one.teleportTo(spot.x, spot.y, spot.z);
            return;
        }
        one.setPos(spot);
        one.setDeltaMovement(Vec3.ZERO);
        one.setYRot(yaw);
        one.setYHeadRot(yaw);
        one.setYBodyRot(yaw);
    }

    // =========================
    // Throwing
    // =========================

    /**
     * Throws whoever they hold so many blocks where they look, in a low arc. It comes down on the first enemy of the thrower in its way,
     * before a wall, or at the end. False: they hold nobody.
     */
    public static boolean throwHeld(LivingEntity holder, double blocks, Landing landing) {
        HeldShield hold = HOLDS.get(holder.getUUID());
        if (hold == null) return false;
        hold.end(End.THROWN);
        LivingEntity body = hold.held;
        ServerLevel sl = hold.level;
        if (!body.isAlive() || body.level() != sl) return true;
        Vec3 look = holder.getLookAngle();
        Vec3 way = Spells.flatLook(holder).add(0, Math.clamp(look.y, DOWN_MOST, UP_MOST), 0).normalize();
        fly(holder, body, sl, body.position(), way, Math.max(1, (int) Math.ceil(blocks / FLIES)), landing);
        return true;
    }

    private static void fly(LivingEntity thrower, LivingEntity body, ServerLevel sl, Vec3 from, Vec3 way, int ticks, Landing landing) {
        boolean[] down = {false};
        Later.repeat(sl, 1, ticks, tick -> {
            if (!body.isAlive() || body.level() != sl || holderOf(body) != null) return !(down[0] = true);
            LivingEntity struck = inTheWay(thrower, body, sl);
            if (struck != null) return !(down[0] = lands(body, struck, landing));
            double share = (tick + 1.0) / ticks;
            Vec3 line = from.add(way.scale(FLIES * (tick + 1))), spot = line.add(0, Math.sin(Math.PI * share) * ARC, 0);
            Vec3 along = new Vec3(line.x, body.getY(), line.z);
            if (!Teleport.fits(body, sl, spot)) spot = along;               // a low roof, or a slope
            if (!Teleport.fits(body, sl, spot)) return !(down[0] = lands(body, null, landing));
            move(body, spot);
            return true;
        }, () -> {
            if (!down[0] && body.isAlive() && body.level() == sl) lands(body, inTheWay(thrower, body, sl), landing);
        });
    }

    private static void move(LivingEntity body, Vec3 spot) {
        body.fallDistance = 0;
        if (body instanceof Player) body.teleportTo(spot.x, spot.y, spot.z);
        else {
            body.setPos(spot);
            body.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static @Nullable LivingEntity inTheWay(LivingEntity thrower, LivingEntity body, ServerLevel sl) {
        return Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(STRIKES_WITHIN),
                one -> one != body && one != thrower && Spells.isEnemy(thrower, one)), body);
    }

    private static boolean lands(LivingEntity body, @Nullable LivingEntity struck, Landing landing) {
        body.fallDistance = 0;
        landing.lands(body, struck, body.position());
        return true;
    }

    // =========================
    // What it takes
    // =========================

    /** Does this blow on them come from where they look. */
    private static boolean isFromTheFront(LivingEntity holder, Vec3 way) {
        Vec3 level = way.multiply(1, 0, 1);
        return level.lengthSqr() < 1.0E-4 || level.normalize().dot(Spells.flatLook(holder)) >= Math.cos(Math.toRadians(FRONT));
    }

    /** The way from the holder to where the blow comes from, null when it comes from nowhere. A shot comes from where it flew from. */
    private static @Nullable Vec3 wayTo(DamageSource source, LivingEntity holder) {
        if (source.getDirectEntity() instanceof Projectile shot && shot.getDeltaMovement().horizontalDistanceSqr() > 0.01) return shot.getDeltaMovement().scale(-1);
        Vec3 at = source.getSourcePosition();
        return at == null ? null : at.subtract(holder.position());
    }

    private boolean takes(DamageSource source, float amount) {
        if (taking || amount <= 0 || !held.isAlive() || source.getEntity() == held || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(CertainDamage.TYPE)) return false;
        Spells.StrikeKind kind = Spells.strikeOn(holder);
        if (kind.piercing() || kind.truly()) return false;
        Vec3 way = wayTo(source, holder);
        if (way == null || !isFromTheFront(holder, way)) return false;
        taking = true;
        try {
            if (kind.spell()) Spells.landLater(kind, held, source, amount);
            else held.hurtServer(level, source, amount);
        } finally {
            taking = false;
        }
        if (onTake != null) onTake.accept(held, holder.getEyePosition().add(way));
        return true;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onHeldShieldAttack(LivingAttackEvent event) {
        if (HOLDS.isEmpty() || event.getEntity().level().isClientSide()) return false;
        HeldShield hold = HOLDS.get(event.getEntity().getUUID());
        return hold != null && hold.holder == event.getEntity() && hold.takes(event.getSource(), event.getAmount());
    }

    @SubscribeEvent
    public static void onHeldShieldTick(TickEvent.LevelTickEvent.Post event) {
        if (HOLDS.isEmpty() || !(event.level() instanceof ServerLevel)) return;
        for (HeldShield hold : List.copyOf(HOLDS.values())) if (hold.level == event.level()) hold.tick();
    }

    @SubscribeEvent
    public static void onHeldShieldUnload(LevelEvent.Unload event) {
        for (HeldShield hold : new ArrayList<>(HOLDS.values())) if (hold.level == event.getLevel()) hold.end(End.LOST);
    }
}
