package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Feud: two mobs fight each other, and only each other, for a while, and you hear how it ended. Built on Taunt (each is
 * taunted at the other), and it adds what a "set them on each other" power needs on top:
 *
 *   Feud feud = Feud.start(zombie, skeleton, 400, 32, (f, how, winner) -> pay(how));   // 20 s, ends if 32+ apart
 *   Feud.of(mob)            the feud it is in, or null          feud.opponent(mob)   who it is fighting
 *   feud.ticksLeft()        feud.end(Feud.End.CANCELLED)        Feud.active()        every running feud
 *
 *   - Mobs that cannot fight (a cow, a villager, a pig) are walked over and made to hit, as a marionette is
 *     (STRIKE_DAMAGE every STRIKE_EVERY ticks), so any two mobs can feud. Monsters and neutral mobs fight by themselves.
 *   - It ends by itself with an End: TIME (ran its course), DIED (one of them died: 'winner' is the other, alive),
 *     APART (further apart than 'apart' blocks, or in different worlds), GONE (one was removed, unloaded or stopped
 *     being taunted at the other because something else took it over), CANCELLED (end() from your code).
 *   - When it ends, both taunts are taken off (only the feud's own: a newer taunt stays), each stops targeting the
 *     other and a neutral mob forgets its anger, so neither keeps fighting after the deal is over.
 *   - A death that a death ward cancels does not end it (the listener runs at the lowest priority).
 *   - Its listener runs once, on the server thread, after the taunts are off.
 *
 * Feuds are kept in memory, not saved: after a restart the two Taunts run out on their own (they are saved with the
 * entities) but nobody hears how it ended. Used by the Chaos Mist's brokered conflicts
 * (item/artifacts/uniqueness/chaos_mist/BrokeredConflicts). Guide: docs/SPELL_KIT.md ("Feud").
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Feud {

    /** How a feud ended. */
    public enum End {
        /** It ran its course. */ TIME,
        /** One of them died; the winner is the other. */ DIED,
        /** They got too far apart, or into different worlds. */ APART,
        /** One was removed or unloaded, or something else took its taunt over. */ GONE,
        /** end() was called. */ CANCELLED
    }

    /** Told once when a feud ends. 'winner' is set only for DIED (the one still alive), else null. */
    @FunctionalInterface
    public interface Listener {
        void ended(Feud feud, End how, @Nullable LivingEntity winner);
    }

    /** A mob that cannot fight by itself hits this often (ticks) while it stands next to its foe. */
    public static int STRIKE_EVERY = 20;
    /** And this hard. */
    public static float STRIKE_DAMAGE = 2f;
    /** How fast such a mob walks over to its foe (navigation speed). */
    public static double WALK_SPEED = 1.3;

    private static final Map<UUID, Feud> ACTIVE = new LinkedHashMap<>();   // server thread only

    private final UUID id = UUID.randomUUID();
    private final ServerLevel level;
    private final UUID a, b;
    private final long start, end;
    private final double apart;
    private final String tauntA, tauntB;
    private final @Nullable Listener listener;
    private int strikeA, strikeB;
    private boolean over;

    private Feud(ServerLevel level, Mob a, Mob b, int ticks, double apart, @Nullable Listener listener) {
        this.level = level;
        this.a = a.getUUID();
        this.b = b.getUUID();
        this.start = level.getGameTime();
        this.end = start + ticks;
        this.apart = apart;
        this.tauntA = Taunt.snapshot(a);
        this.tauntB = Taunt.snapshot(b);
        this.listener = listener;
    }

    // =========================
    // API
    // =========================

    /**
     * Sets 'a' and 'b' on each other for 'ticks' ticks; it ends early if they are more than 'apart' blocks apart.
     * Null (and nothing changes) when it cannot be: the same mob, one of them dead, a marionette, concealed, in another
     * world, or already in a feud. A mob in a feud is in only that one.
     */
    public static @Nullable Feud start(Mob a, Mob b, int ticks, double apart, @Nullable Listener listener) {
        if (a == b || ticks <= 0 || !(a.level() instanceof ServerLevel sl) || b.level() != sl) return null;
        if (!a.isAlive() || !b.isAlive() || of(a) != null || of(b) != null) return null;
        if (Marionette.isMarionette(a) || Marionette.isMarionette(b)) return null;
        if (Concealment.isHidden(a) || Concealment.isHidden(b)) return null;
        if (!Taunt.apply(a, b, ticks)) return null;
        if (!Taunt.apply(b, a, ticks)) {
            Taunt.removeIf(a, Taunt.snapshot(a));     // undo the first half
            if (a.getTarget() == b) a.setTarget(null);
            return null;
        }
        Feud feud = new Feud(sl, a, b, ticks, apart, listener);
        ACTIVE.put(feud.id, feud);
        return feud;
    }

    /** The running feud 'entity' is in, or null. */
    public static @Nullable Feud of(@Nullable Entity entity) {
        if (entity == null) return null;
        UUID who = entity.getUUID();
        for (Feud feud : ACTIVE.values()) if (!feud.over && (feud.a.equals(who) || feud.b.equals(who))) return feud;
        return null;
    }

    /** Every running feud (a copy). */
    public static List<Feud> active() {
        return Collections.unmodifiableList(new ArrayList<>(ACTIVE.values()));
    }

    /** Its own id (stable while it runs). */
    public UUID id() { return id; }
    /** The first and second mob's UUIDs. */
    public UUID a() { return a; }
    public UUID b() { return b; }
    /** The level both are in. */
    public ServerLevel level() { return level; }
    /** Game time it started and will end. */
    public long startTime() { return start; }
    public long endTime() { return end; }
    /** Ticks it still runs (0 once over). */
    public int ticksLeft() { return over ? 0 : (int) Math.max(0, end - level.getGameTime()); }
    /** Ticks it was set to last. */
    public int length() { return (int) (end - start); }
    /** True once it has ended. */
    public boolean over() { return over; }

    /** The first mob, if loaded and alive. */
    public @Nullable Mob mobA() { return find(a); }
    /** The second mob, if loaded and alive. */
    public @Nullable Mob mobB() { return find(b); }

    /** Who 'entity' fights in this feud (alive and loaded), or null if it is not in it. */
    public @Nullable Mob opponent(Entity entity) {
        if (entity.getUUID().equals(a)) return find(b);
        if (entity.getUUID().equals(b)) return find(a);
        return null;
    }

    /** True if 'entity' is one of the two. */
    public boolean involves(Entity entity) {
        return entity.getUUID().equals(a) || entity.getUUID().equals(b);
    }

    /** Ends it now (End.CANCELLED unless you say otherwise). Does nothing if it is already over. */
    public void end(End how) {
        finish(how, null);
    }

    // =========================
    // Internals
    // =========================

    private @Nullable Mob find(UUID uuid) {
        return level.getEntity(uuid) instanceof Mob mob && mob.isAlive() && !mob.isRemoved() ? mob : null;
    }

    private void finish(End how, @Nullable LivingEntity winner) {
        if (over) return;
        over = true;
        ACTIVE.remove(id);
        Mob ma = level.getEntity(a) instanceof Mob m ? m : null;
        Mob mb = level.getEntity(b) instanceof Mob m ? m : null;
        calm(ma, mb);
        calm(mb, ma);
        if (listener != null) {
            try {
                listener.ended(this, how, winner);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A feud's listener failed", e);
            }
        }
    }

    /** Takes off the feud's taunt on 'mob' and makes it stop going after 'other'. */
    private void calm(@Nullable Mob mob, @Nullable Mob other) {
        if (mob == null) return;
        String mine = mob.getUUID().equals(a) ? tauntA : tauntB;
        // tauntA / tauntB were read in the constructor, after both taunts were put on: the feud's own. removeIf keeps
        // a newer taunt somebody else put on since.
        Taunt.removeIf(mob, mine);
        if (other != null && mob.getTarget() == other) {
            mob.setTarget(null);
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            if (mob instanceof NeutralMob neutral) neutral.stopBeingAngry();
        }
        mob.getNavigation().stop();
    }

    private void tick() {
        if (over) return;
        Entity ea = level.getEntity(a), eb = level.getEntity(b);
        boolean aDead = ea instanceof LivingEntity la && la.isDeadOrDying();
        boolean bDead = eb instanceof LivingEntity lb && lb.isDeadOrDying();
        if (aDead || bDead) {
            LivingEntity winner = aDead && !bDead ? (LivingEntity) eb : bDead && !aDead ? (LivingEntity) ea : null;
            finish(End.DIED, winner);
            return;
        }
        if (!(ea instanceof Mob ma) || !(eb instanceof Mob mb) || ma.isRemoved() || mb.isRemoved()) {
            finish(End.GONE, null);
            return;
        }
        if (level.getGameTime() >= end) {
            finish(End.TIME, null);
            return;
        }
        if (ma.level() != mb.level() || ma.distanceToSqr(mb) > apart * apart) {
            finish(End.APART, null);
            return;
        }
        // Something else (another taunt, a marionette) took one of them over: the feud is off.
        if (Marionette.isMarionette(ma) || Marionette.isMarionette(mb)
                || !tauntA.equals(Taunt.snapshot(ma)) || !tauntB.equals(Taunt.snapshot(mb))) {
            finish(End.GONE, null);
            return;
        }
        strikeA = walkAndHit(ma, mb, strikeA);
        strikeB = walkAndHit(mb, ma, strikeB);
    }

    /** A mob that cannot fight by itself: walk to the foe and hit it now and then. Returns the new strike wait. */
    private int walkAndHit(Mob mob, Mob foe, int wait) {
        if (wait > 0) wait--;
        if (mob instanceof Enemy || mob instanceof NeutralMob) return wait;   // they know how to fight their target
        if (Blind.isBlind(mob) || Concealment.isHidden(foe)) return wait;
        double reach = (mob.getBbWidth() + foe.getBbWidth()) * 0.5 + 1.3;
        if (mob.distanceToSqr(foe) > reach * reach) {
            if (mob.tickCount % 10 == 0) mob.getNavigation().moveTo(foe, WALK_SPEED);
            return wait;
        }
        mob.getLookControl().setLookAt(foe, 30f, 30f);
        if (wait > 0) return wait;
        mob.swing(InteractionHand.MAIN_HAND);
        foe.hurtServer(level, level.damageSources().mobAttack(mob), STRIKE_DAMAGE);
        return STRIKE_EVERY;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onFeudServerTick(TickEvent.ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        for (Feud feud : new ArrayList<>(ACTIVE.values())) feud.tick();
    }

    // Lowest: a death a ward cancels never gets here, so the feud goes on.
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFeudDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || ACTIVE.isEmpty()) return;
        Feud feud = of(dead);
        if (feud == null) return;
        Mob other = feud.opponent(dead);
        feud.finish(End.DIED, other);
    }

    @SubscribeEvent
    public static void onFeudServerStopping(ServerStoppingEvent event) {
        ACTIVE.clear();
    }
}
