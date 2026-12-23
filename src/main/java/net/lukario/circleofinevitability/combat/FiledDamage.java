package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Filed damage: for a while, every blow one attacker lands on certain victims is held back whole and comes due a little
 * later, unless something denies it by then. A Secretary's Pending Approval, a stopped second, a duel settled afterwards:
 *
 *   FiledDamage filing = FiledDamage.on(attacker)
 *           .against(victim -> mine.contains(victim))      // whose blows are filed (default: everyone the attacker hits)
 *           .lasts(160)                                    // how long it files (ticks, default 160)
 *           .due(60)                                       // how much later each blow lands (ticks, default 60)
 *           .deniedIf(blow -> blow.moved() >= 6)           // asked once, when it comes due: true = it never lands
 *           .onFiled(blow -> ...)  .onDenied(blow -> ...)  .onDue(blow -> ...)      // the looks; onDue right before it lands
 *           .onEnd(() -> ...)                              // it files no more (what it has filed is still to come)
 *           .start();
 *   filing.isOpen()   filing.ticksLeft()   filing.stop()   // stop: files no more
 *   filing.drop()                                          // ...and forgets every blow it still holds
 *   FiledDamage.waiting(victim)                            // the blows still to come for this one, soonest first
 *
 * A Blow says whose it is, whom it hit, where (at), how hard (amount) and how far the victim has moved since (moved).
 * The blow is stopped in full, before armour and before anything that softens it, and lands later with the same source
 * and amount: armour, wards and dodges have their say then, once. The victim gets the usual moment of safety when
 * a blow is filed, so standing in a slime does not file twenty of them. A blow that comes due is never filed again.
 *
 * What the attacker's death means is up to deniedIf (attacker().isAlive()); without a rule its last blows still land.
 * It files no more when the attacker is dead or gone. A victim's blows are forgotten when it dies or leaves, all of an
 * attacker's when a player who struck them logs out. Damage that goes through everything (the void, /kill) is not held.
 * Not saved.
 *
 * Its neighbours: status/StoredDamage (a sum of what was already taken), status/DamageWeb (one blow over many).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FiledDamage {

    /** Blows one filing holds at most; one more lands at once. */
    public static int MOST = 200;

    private static final List<FiledDamage> OPEN = new ArrayList<>();
    private static final List<Blow> WAITING = new ArrayList<>();
    /** True while a blow that came due lands: nothing it causes is filed again. */
    private static boolean landing;

    /** One blow that has not landed yet. */
    public static final class Blow {
        private final FiledDamage filing;
        private final LivingEntity victim;
        private final DamageSource source;
        private final float amount, whole;                       // whole: what the attacker struck with
        private final Vec3 at;
        private final Spells.StrikeKind kind;
        private int left;

        private Blow(FiledDamage filing, LivingEntity victim, DamageSource source, float amount, float whole) {
            this.whole = whole;
            this.filing = filing;
            this.victim = victim;
            this.source = source;
            this.amount = amount;
            this.at = victim.position();
            this.kind = Spells.strikeOn(victim);
            this.left = filing.due;
        }

        public LivingEntity attacker() { return filing.attacker; }
        public LivingEntity victim() { return victim; }
        public DamageSource source() { return source; }
        public float amount() { return amount; }
        /** Where the victim stood when it was hit. */
        public Vec3 at() { return at; }
        /** How far (blocks) the victim is from there now. */
        public double moved() { return victim.position().distanceTo(at); }
        /** Ticks until it comes due. */
        public int ticksLeft() { return left; }
    }

    private final LivingEntity attacker;
    private Predicate<LivingEntity> against = victim -> true;
    private int lasts = 160, due = 60;
    private Predicate<Blow> deniedIf = blow -> false;
    private Consumer<Blow> onFiled, onDenied, onDue;
    private Runnable onEnd;
    private boolean open;

    private FiledDamage(LivingEntity attacker) {
        this.attacker = attacker;
    }

    public static FiledDamage on(LivingEntity attacker) { return new FiledDamage(attacker); }

    public FiledDamage against(Predicate<LivingEntity> victims) { this.against = victims; return this; }
    public FiledDamage lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    public FiledDamage due(int ticks) { this.due = Math.max(1, ticks); return this; }
    public FiledDamage deniedIf(Predicate<Blow> rule) { this.deniedIf = rule; return this; }
    public FiledDamage onFiled(Consumer<Blow> action) { this.onFiled = action; return this; }
    public FiledDamage onDenied(Consumer<Blow> action) { this.onDenied = action; return this; }
    public FiledDamage onDue(Consumer<Blow> action) { this.onDue = action; return this; }
    public FiledDamage onEnd(Runnable action) { this.onEnd = action; return this; }

    /** From now on. Several may file the same attacker: each blow goes to the first one it fits. */
    public FiledDamage start() {
        if (open || attacker.level().isClientSide()) return this;
        open = true;
        OPEN.add(this);
        return this;
    }

    public LivingEntity attacker() { return attacker; }
    public boolean isOpen() { return open; }
    public int ticksLeft() { return open ? lasts : 0; }

    /** It files no more. What it has filed still comes due. */
    public void stop() {
        if (!open) return;
        open = false;
        OPEN.remove(this);
        if (onEnd != null) safely(onEnd);
    }

    /** It files no more, and every blow it holds is forgotten. */
    public void drop() {
        stop();
        WAITING.removeIf(blow -> blow.filing == this);
    }

    /** The blows still to come for this one, the soonest first. */
    public static List<Blow> waiting(LivingEntity victim) {
        List<Blow> found = new ArrayList<>();
        for (Blow blow : WAITING) if (blow.victim == victim) found.add(blow);
        found.sort(Comparator.comparingInt(blow -> blow.left));
        return found;
    }

    // =========================
    // Filing and landing
    // =========================

    private boolean files(LivingEntity by, LivingEntity victim) {
        return by.getUUID().equals(attacker.getUUID()) && by != victim && against.test(victim)
                && WAITING.stream().filter(blow -> blow.filing == this).count() < MOST;
    }

    /** How hard the last blow filed over this one was (0: none waits). */
    private float lastOn(LivingEntity victim) {
        float last = 0f;
        for (Blow blow : WAITING) if (blow.filing == this && blow.victim == victim) last = blow.whole;
        return last;
    }

    // HIGH: before the dodges and wards that would be used up now and again when it lands
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onFiledDamageAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (OPEN.isEmpty() || landing || !(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0f
                || !(source.getEntity() instanceof LivingEntity by)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (!victim.isAlive() || victim.isInvulnerableTo(sl, source)
                || victim instanceof Player player && player.getAbilities().invulnerable) return false;       // it would not hurt anyway
        for (FiledDamage filing : List.copyOf(OPEN)) {
            if (!filing.files(by, victim)) continue;
            float amount = event.getAmount();
            boolean safe = victim.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN);
            if (safe) {
                amount -= filing.lastOn(victim);                    // still safe from the last one: only what is more than it counts
                if (amount <= 0f) return true;
            }
            Blow blow = new Blow(filing, victim, source, amount, event.getAmount());
            WAITING.add(blow);
            if (!safe) victim.invulnerableTime = 20;
            if (filing.onFiled != null) safely(() -> filing.onFiled.accept(blow));
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onFiledDamageTick(TickEvent.ServerTickEvent.Post event) {
        for (FiledDamage filing : List.copyOf(OPEN)) {
            if (--filing.lasts <= 0 || !filing.attacker.isAlive() || filing.attacker.isRemoved()) filing.stop();
        }
        if (WAITING.isEmpty()) return;
        for (Blow blow : List.copyOf(WAITING)) {
            if (--blow.left > 0 || !WAITING.remove(blow)) continue;
            if (blow.victim.isAlive() && !blow.victim.isRemoved()) safely(() -> settle(blow));
        }
    }

    private static void settle(Blow blow) {
        FiledDamage filing = blow.filing;
        if (filing.deniedIf.test(blow)) {
            if (filing.onDenied != null) filing.onDenied.accept(blow);
            return;
        }
        if (filing.onDue != null) filing.onDue.accept(blow);
        boolean before = landing;
        landing = true;
        try {
            Spells.landLater(blow.kind, blow.victim, blow.source, blow.amount);
        } finally {
            landing = before;
        }
    }

    private static void safely(Runnable run) {
        try {
            run.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("Filed damage failed", e);
        }
    }

    // =========================
    // Leaving
    // =========================

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onFiledDamageDeath(LivingDeathEvent event) {
        if (!WAITING.isEmpty() && !event.getEntity().level().isClientSide()) WAITING.removeIf(blow -> blow.victim == event.getEntity());
    }

    @SubscribeEvent
    public static void onFiledDamageLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.attacker == event.getEntity()) filing.stop();
        WAITING.removeIf(blow -> blow.victim == event.getEntity() || blow.attacker() == event.getEntity());
    }

    @SubscribeEvent
    public static void onFiledDamageLevelUnload(LevelEvent.Unload event) {
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.attacker.level() == event.getLevel()) filing.stop();
        WAITING.removeIf(blow -> blow.victim.level() == event.getLevel());
    }

    @SubscribeEvent
    public static void onFiledDamageServerStops(ServerStoppingEvent event) {
        OPEN.clear();
        WAITING.clear();
    }
}
