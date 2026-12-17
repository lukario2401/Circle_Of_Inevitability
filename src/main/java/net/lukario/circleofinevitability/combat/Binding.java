package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * A hold that one entity (the holder) builds on another (the target) by hitting it again and again, and that takes
 * effect once nobody else has hurt the target for a quiet window: the Fool's Spirit Body Threads (each hit tightens
 * them, ten undisturbed seconds make a marionette), and any "wear it down, then it is yours" power.
 *
 *   static final Binding THREADS = Binding.of("fool_threads")
 *           .maxStacks(5).quietTicks(20 * 10).leash(32)
 *           .canBind((holder, target) -> target instanceof Mob && !Spells.isGreat(target))
 *           .keepWhile(holder -> stillWearsIt(holder))
 *           .completeWhen((holder, target) -> hasRoom(holder))          // false: it waits, still held, until true
 *           .onTighten((sl, holder, target, stacks) -> slow(target, stacks))
 *           .onHeld((sl, holder, target, stacks) -> slow(target, stacks))  // once a second while held
 *           .onLoosen((sl, holder, target, stacks) -> snapOne(target))     // someone else hurt it
 *           .onSlip((sl, holder, target, why) -> snapAll(target, why))    // the hold is gone without taking effect
 *           .onComplete((sl, holder, target) -> makeItYours(holder, target));
 *
 *   THREADS.tighten(player, mob);       // in a "struck" hook: returns the stacks now (0: refused)
 *   THREADS.stacks(mob) / holderOf(mob) / holds(player, mob) / quietLeft(mob) / heldBy(player)
 *   THREADS.letGo(mob) / letGoAll(player) / interrupt(mob)
 *
 * Rules:
 *  - one holder per target and binding; another holder's tighten on a held target is refused (0);
 *  - the holder's own hits add a stack (up to maxStacks) but never restart the quiet clock;
 *  - damage from anyone else (not the holder and not on the holder's side: Spells.isFriend by default, see
 *    interruptedBy) takes 'loosenBy' stacks off and restarts the quiet clock; at 0 stacks the hold slips (INTERRUPTED);
 *    damage with no one behind it (a fall, lava) changes nothing;
 *  - each tick the hold slips if the target is gone (TARGET_GONE, also on its death), the holder is dead, offline or in
 *    another world (HOLDER_GONE), keepWhile fails (LET_GO) or they are further apart than the leash (LEASH);
 *  - once the quiet window has passed and completeWhen agrees, the hold ends and onComplete runs.
 * Holds live in memory only: a restart or an unloaded world forgets them (they are seconds long).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Binding {

    /** Why a hold ended without taking effect. */
    public enum Slip { INTERRUPTED, TARGET_GONE, HOLDER_GONE, LET_GO, LEASH }

    /** A change in a hold: 'stacks' is how many it has now. */
    @FunctionalInterface
    public interface Step {
        void run(ServerLevel level, LivingEntity holder, LivingEntity target, int stacks);
    }

    /** A hold that took effect. */
    @FunctionalInterface
    public interface Done {
        void run(ServerLevel level, LivingEntity holder, LivingEntity target);
    }

    /** A hold that slipped. 'holder' may be null (gone); 'target' may be dead or null (gone). */
    @FunctionalInterface
    public interface Slipped {
        void run(ServerLevel level, @Nullable LivingEntity holder, @Nullable LivingEntity target, Slip why);
    }

    /** Every binding made (they live in static fields), so the events below reach them. */
    private static final List<Binding> ALL = new CopyOnWriteArrayList<>();

    /** One hold: who holds which target, in which world, how tight, and since when it has been quiet. */
    private static final class Hold {
        final UUID holder, target;
        final ServerLevel level;
        int stacks;
        long quietSince;
        final long since;

        Hold(UUID holder, UUID target, ServerLevel level, long now) {
            this.holder = holder;
            this.target = target;
            this.level = level;
            this.since = now;
            this.quietSince = now;
        }
    }

    private final String name;
    private int maxStacks = 5;
    private int quietTicks = 20 * 10;
    private double leash = 32;
    private int loosenBy = 1;
    private BiPredicate<LivingEntity, LivingEntity> canBind = (holder, target) -> true;
    private Predicate<LivingEntity> keepWhile = holder -> true;
    private BiPredicate<LivingEntity, LivingEntity> completeWhen = (holder, target) -> true;
    private BiPredicate<LivingEntity, Entity> interruptedBy = (holder, attacker) -> !(attacker instanceof LivingEntity living)
            || !Spells.isFriend(holder, living);
    private @Nullable Step onTighten, onHeld, onLoosen;
    private @Nullable Done onComplete;
    private @Nullable Slipped onSlip;

    private final Map<UUID, Hold> holds = new HashMap<>();      // target -> its hold

    private Binding(String name) {
        this.name = name;
    }

    /** A new binding called 'name' (for logs and tests). Keep it in a static final field. */
    public static Binding of(String name) {
        Binding binding = new Binding(name);
        ALL.add(binding);
        return binding;
    }

    public String name() { return name; }

    // =========================
    // Settings
    // =========================

    /** The most stacks a hold can have (at least 1). Default 5. */
    public Binding maxStacks(int stacks) { this.maxStacks = Math.max(1, stacks); return this; }

    /** How long nobody else may hurt the target before the hold takes effect. Default 200 (10 s). */
    public Binding quietTicks(int ticks) { this.quietTicks = Math.max(1, ticks); return this; }

    /** Further apart than this (or in different worlds) and the hold slips (LEASH). Default 32. */
    public Binding leash(double blocks) { this.leash = blocks; return this; }

    /** Stacks lost when someone else hurts the target. Default 1. */
    public Binding loosenBy(int stacks) { this.loosenBy = Math.max(0, stacks); return this; }

    /** Which targets this holder may start a hold on (asked on the first tighten only). */
    public Binding canBind(BiPredicate<LivingEntity, LivingEntity> canBind) { this.canBind = canBind; return this; }

    /** Asked every tick: false and every hold of this holder slips (LET_GO). */
    public Binding keepWhile(Predicate<LivingEntity> keepWhile) { this.keepWhile = keepWhile; return this; }

    /** Asked once the quiet window has passed: false and it keeps waiting, still held. */
    public Binding completeWhen(BiPredicate<LivingEntity, LivingEntity> completeWhen) { this.completeWhen = completeWhen; return this; }

    /** Whether a hit by 'attacker' counts as someone else's (default: anyone not on the holder's side). */
    public Binding interruptedBy(BiPredicate<LivingEntity, Entity> interruptedBy) { this.interruptedBy = interruptedBy; return this; }

    public Binding onTighten(Step step) { this.onTighten = step; return this; }

    /** Once a second (counted from the hold's first stack) while it is held. */
    public Binding onHeld(Step step) { this.onHeld = step; return this; }

    public Binding onLoosen(Step step) { this.onLoosen = step; return this; }

    public Binding onComplete(Done done) { this.onComplete = done; return this; }

    public Binding onSlip(Slipped slipped) { this.onSlip = slipped; return this; }

    public int maxStacks() { return maxStacks; }

    public int quietTicks() { return quietTicks; }

    public double leash() { return leash; }

    // =========================
    // Use
    // =========================

    /**
     * The holder hit the target: one more stack (a new hold starts at 1, if canBind allows it). Returns the stacks
     * now; 0 when refused (dead, another world, canBind said no, or someone else holds it).
     */
    public int tighten(LivingEntity holder, LivingEntity target) {
        if (holder == null || target == null || holder == target || !target.isAlive() || !holder.isAlive()) return 0;
        if (!(target.level() instanceof ServerLevel level) || holder.level() != level) return 0;
        Hold hold = holds.get(target.getUUID());
        if (hold != null && !hold.holder.equals(holder.getUUID())) return 0;
        if (hold == null) {
            if (!canBind.test(holder, target) || !keepWhile.test(holder)) return 0;
            hold = new Hold(holder.getUUID(), target.getUUID(), level, level.getGameTime());
            holds.put(target.getUUID(), hold);
        }
        hold.stacks = Math.min(maxStacks, hold.stacks + 1);
        if (onTighten != null) onTighten.run(level, holder, target, hold.stacks);
        return hold.stacks;
    }

    /** The stacks on this target (0 when it is not held). */
    public int stacks(@Nullable Entity target) {
        Hold hold = target == null ? null : holds.get(target.getUUID());
        return hold == null ? 0 : hold.stacks;
    }

    /** Who holds this target, or null. */
    public @Nullable UUID holderOf(@Nullable Entity target) {
        Hold hold = target == null ? null : holds.get(target.getUUID());
        return hold == null ? null : hold.holder;
    }

    /** 'holder' holds 'target'. */
    public boolean holds(@Nullable Entity holder, @Nullable Entity target) {
        UUID id = holderOf(target);
        return id != null && holder != null && id.equals(holder.getUUID());
    }

    /** Ticks of quiet still needed before the hold may take effect (0: due now; -1: not held). */
    public int quietLeft(@Nullable Entity target) {
        Hold hold = target == null ? null : holds.get(target.getUUID());
        if (hold == null) return -1;
        return (int) Math.max(0, hold.quietSince + quietTicks - hold.level.getGameTime());
    }

    /** The targets this holder holds now that are loaded in the holder's world, nearest first. */
    public List<LivingEntity> heldBy(LivingEntity holder) {
        List<LivingEntity> found = new ArrayList<>();
        if (!(holder.level() instanceof ServerLevel level)) return found;
        for (Hold hold : holds.values())
            if (hold.holder.equals(holder.getUUID()) && hold.level == level && level.getEntity(hold.target) instanceof LivingEntity target)
                found.add(target);
        found.sort(Comparator.comparingDouble(holder::distanceToSqr));
        return found;
    }

    /** Lets go of this target (the hold slips: LET_GO). */
    public void letGo(@Nullable Entity target) {
        Hold hold = target == null ? null : holds.get(target.getUUID());
        if (hold != null) slip(hold, Slip.LET_GO);
    }

    /** Lets go of every target this holder holds (LET_GO). */
    public void letGoAll(Entity holder) {
        for (Hold hold : new ArrayList<>(holds.values()))
            if (hold.holder.equals(holder.getUUID())) slip(hold, Slip.LET_GO);
    }

    /** As if someone else had just hurt the target: loosenBy stacks off and the quiet clock starts over. */
    public void interrupt(@Nullable Entity target) {
        Hold hold = target == null ? null : holds.get(target.getUUID());
        if (hold == null) return;
        hold.quietSince = hold.level.getGameTime();
        hold.stacks -= loosenBy;
        if (hold.stacks <= 0) {
            slip(hold, Slip.INTERRUPTED);
            return;
        }
        LivingEntity holder = holderEntity(hold);
        if (onLoosen != null && holder != null && hold.level.getEntity(hold.target) instanceof LivingEntity living)
            onLoosen.run(hold.level, holder, living, hold.stacks);
    }

    // =========================
    // Internals
    // =========================

    private static @Nullable LivingEntity holderEntity(Hold hold) {
        Entity found = hold.level.getEntity(hold.holder);
        if (found == null) found = hold.level.getServer().getPlayerList().getPlayer(hold.holder);
        return found instanceof LivingEntity living ? living : null;
    }

    private void slip(Hold hold, Slip why) {
        if (holds.get(hold.target) != hold) return;
        holds.remove(hold.target);
        if (onSlip == null) return;
        LivingEntity holder = holderEntity(hold);
        LivingEntity target = hold.level.getEntity(hold.target) instanceof LivingEntity living ? living : null;
        onSlip.run(hold.level, holder, target, why);
    }

    private void tick(ServerLevel level) {
        if (holds.isEmpty()) return;
        long now = level.getGameTime();
        for (Hold hold : new ArrayList<>(holds.values())) {
            if (hold.level != level || holds.get(hold.target) != hold) continue;
            LivingEntity target = level.getEntity(hold.target) instanceof LivingEntity living ? living : null;
            if (target == null || !target.isAlive()) {
                slip(hold, Slip.TARGET_GONE);
                continue;
            }
            LivingEntity holder = holderEntity(hold);
            if (holder == null || !holder.isAlive() || holder.level() != level) {
                slip(hold, Slip.HOLDER_GONE);
                continue;
            }
            if (!keepWhile.test(holder)) {
                slip(hold, Slip.LET_GO);
                continue;
            }
            if (holder.distanceToSqr(target) > leash * leash) {
                slip(hold, Slip.LEASH);
                continue;
            }
            if (now - hold.quietSince >= quietTicks && completeWhen.test(holder, target)) {
                holds.remove(hold.target);
                if (onComplete != null) onComplete.run(level, holder, target);
                continue;
            }
            if (onHeld != null && now > hold.since && (now - hold.since) % 20 == 0) onHeld.run(level, holder, target, hold.stacks);
        }
    }

    private void hurt(LivingEntity victim, @Nullable Entity attacker) {
        Hold hold = holds.get(victim.getUUID());
        if (hold == null || attacker == null || attacker.getUUID().equals(hold.holder)) return;
        LivingEntity holder = holderEntity(hold);
        if (holder != null && !interruptedBy.test(holder, attacker)) return;
        interrupt(victim);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onBindingLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel level)) return;
        for (Binding binding : ALL) {
            try {
                binding.tick(level);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("Binding {} failed", binding.name, e);
            }
        }
    }

    // Last, so only damage that really lands loosens a hold.
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBindingDamage(LivingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0) return;
        Entity attacker = event.getSource().getEntity();
        for (Binding binding : ALL) binding.hurt(victim, attacker);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onBindingDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        for (Binding binding : ALL) {
            Hold hold = binding.holds.get(dead.getUUID());
            if (hold != null) binding.slip(hold, Slip.TARGET_GONE);
        }
    }

    @SubscribeEvent
    public static void onBindingLevelUnload(LevelEvent.Unload event) {
        for (Binding binding : ALL) binding.holds.values().removeIf(hold -> hold.level == event.getLevel());
    }
}
