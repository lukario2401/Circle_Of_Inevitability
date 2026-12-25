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
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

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
 *   FiledDamage.wouldFile(victim, source, amount)          // whether such a blow, struck now, would be held back
 *
 * Or from the other side: what ANYONE does to one victim is filed, as far as you want it (The Last Hourglass files only
 * big hits):
 *
 *   FiledDamage.over(victim)                               // whoever strikes them, the living only
 *           .when((source, amount) -> amount >= 8)         // which blows (default: all; on(attacker) may use it too)
 *           .lands(blow -> blow.amount() / 2)              // what is left of it when it lands (0: nothing does)
 *           ...the rest as above...
 *
 * lasts(ticks) and due(ticks) may be set again while it is open: so much longer from now, and for the blows still to be
 * filed. A blow that fits both goes to the one who files the attacker: that was cast on purpose.
 *
 * A Blow says whose it is, whom it hit, where (at, level), how hard (amount) and how far the victim has moved since (moved).
 * The blow is stopped in full, before armour and before anything that softens it, and lands later with the same source
 * and amount: armour, wards and dodges have their say then, once. The victim gets the usual moment of safety when
 * a blow is filed, so standing in a slime does not file twenty of them. A blow that comes due is never filed again, and one that
 * was an echo when it was struck (combat/PassedOn) is still one when it lands.
 * Filed over(victim), that moment holds back only other blows it files: whatever it leaves alone (a scratch, fire,
 * poison) hurts as if nothing had been filed, so big hits that keep coming never make anyone safe from small ones.
 *
 * What the attacker's death means is up to deniedIf (attacker().isAlive()); without a rule its last blows still land.
 * It files no more when the attacker (over: the victim) is dead or gone. A victim's blows are forgotten when it dies or leaves, all of an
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
    /** How long a blow keeps others off, as in the game: the first half of the moment of safety (ticks). */
    private static final int SAFETY = 20, SAFE_FOR = 10;

    /** One blow that has not landed yet. */
    public static final class Blow {
        private final FiledDamage filing;
        private final LivingEntity victim, by;
        private final DamageSource source;
        private final float amount, whole;                       // whole: what the attacker struck with
        private final ServerLevel level;
        private final Vec3 at;
        private final Spells.StrikeKind kind;
        private final boolean echo = PassedOn.now();             // harm that is an echo is still one when it lands
        private int left;

        private Blow(FiledDamage filing, ServerLevel level, LivingEntity by, LivingEntity victim, DamageSource source, float amount, float whole) {
            this.whole = whole;
            this.filing = filing;
            this.level = level;
            this.by = filing.attacker != null ? filing.attacker : by;
            this.victim = victim;
            this.source = source;
            this.amount = amount;
            this.at = victim.position();
            this.kind = Spells.strikeOn(victim);
            this.left = filing.due;
        }

        public LivingEntity attacker() { return by; }
        public LivingEntity victim() { return victim; }
        public DamageSource source() { return source; }
        public float amount() { return amount; }
        /** Where the victim stood when it was hit. */
        public Vec3 at() { return at; }
        /** ... and in which world. */
        public ServerLevel level() { return level; }
        /** How far (blocks) the victim is from there now (where it was only means something in the same level). */
        public double moved() { return victim.position().distanceTo(at); }
        /** Ticks until it comes due. */
        public int ticksLeft() { return left; }
    }

    /** One of the two: whose blows are filed, or whose wounds. */
    private final @Nullable LivingEntity attacker, over;
    private Predicate<LivingEntity> against = victim -> true;
    private BiPredicate<DamageSource, Float> when = (source, amount) -> true;
    private @Nullable ToDoubleFunction<Blow> lands;
    private int lasts = 160, due = 60;
    private Predicate<Blow> deniedIf = blow -> false;
    private Consumer<Blow> onFiled, onDenied, onDue;
    private Runnable onEnd;
    private boolean open;

    // over: the moment of safety its last blow gave. When it began, from how hard a blow, how much safety there was
    // before, and whether the victim still has it from us (nothing else has hurt them since)
    private long safeAt = Long.MIN_VALUE / 2;
    private float safeFrom;
    private int safeBefore;
    private boolean safetyIsOurs;

    private FiledDamage(@Nullable LivingEntity attacker, @Nullable LivingEntity over) {
        this.attacker = attacker;
        this.over = over;
    }

    /** What this one does to others is filed. */
    public static FiledDamage on(LivingEntity attacker) { return new FiledDamage(attacker, null); }
    /** What anyone alive does to this one is filed. */
    public static FiledDamage over(LivingEntity victim) { return new FiledDamage(null, victim); }

    public FiledDamage against(Predicate<LivingEntity> victims) { this.against = victims; return this; }
    /** Which blows: the source, and how hard it is before armour and before anything that softens it. */
    public FiledDamage when(BiPredicate<DamageSource, Float> rule) { this.when = rule; return this; }
    /** What of a blow really lands, asked once, right before it does (after onDue). 0 or less: nothing. */
    public FiledDamage lands(ToDoubleFunction<Blow> amount) { this.lands = amount; return this; }
    public FiledDamage lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    public FiledDamage due(int ticks) { this.due = Math.max(1, ticks); return this; }
    public FiledDamage deniedIf(Predicate<Blow> rule) { this.deniedIf = rule; return this; }
    public FiledDamage onFiled(Consumer<Blow> action) { this.onFiled = action; return this; }
    public FiledDamage onDenied(Consumer<Blow> action) { this.onDenied = action; return this; }
    public FiledDamage onDue(Consumer<Blow> action) { this.onDue = action; return this; }
    public FiledDamage onEnd(Runnable action) { this.onEnd = action; return this; }

    /** From now on. Several may file the same attacker or victim: each blow goes to the first one it fits. */
    public FiledDamage start() {
        if (open || whose().level().isClientSide()) return this;
        open = true;
        OPEN.add(this);
        return this;
    }

    /** Whose blows are filed; null when it was opened over a victim. */
    public @Nullable LivingEntity attacker() { return attacker; }
    /** Over whom it was opened; null when it files an attacker. */
    public @Nullable LivingEntity victim() { return over; }
    private LivingEntity whose() { return attacker != null ? attacker : over; }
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

    /** True while a blow that came due is landing: a power that already judged it when it was struck can tell. */
    public static boolean isLanding() { return landing; }

    /**
     * Whether a blow like this, struck now, would be held back instead of landing. For a rule that judges a blow as it is struck but
     * listens after this class (HIGH), and so would never see one that is filed.
     */
    public static boolean wouldFile(LivingEntity victim, DamageSource source, float amount) {
        return !OPEN.isEmpty() && !landing && amount > 0f && source.getEntity() instanceof LivingEntity by
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && fitting(by, victim, source, amount) != null;
    }

    // =========================
    // Filing and landing
    // =========================

    private boolean files(LivingEntity by, LivingEntity victim, DamageSource source, float amount) {
        LivingEntity its = attacker != null ? by : victim;
        return its.getUUID().equals(whose().getUUID()) && by != victim && against.test(victim) && when.test(source, amount)
                && WAITING.stream().filter(blow -> blow.filing == this).count() < MOST;
    }

    /** The one this blow goes to: whoever files the attacker first, then whoever files what the victim suffers. */
    private static @Nullable FiledDamage fitting(LivingEntity by, LivingEntity victim, DamageSource source, float amount) {
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.attacker != null && filing.files(by, victim, source, amount)) return filing;
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.over != null && filing.files(by, victim, source, amount)) return filing;
        return null;
    }

    /** How hard the last blow filed over this one was (0: none waits). */
    private float lastOn(LivingEntity victim) {
        float last = 0f;
        for (Blow blow : WAITING) if (blow.filing == this && blow.victim == victim) last = blow.whole;
        return last;
    }

    /** What of this blow is more than the one that keeps the victim safe right now: all of it if none does. */
    private float beyondSafety(LivingEntity victim, DamageSource source, float amount, long now) {
        if (victim.invulnerableTime <= SAFETY - SAFE_FOR || source.is(DamageTypeTags.BYPASSES_COOLDOWN)) return amount;
        if (attacker != null) return amount - lastOn(victim);
        return now - safeAt < SAFE_FOR ? amount - safeFrom : amount;                // safe from something it never filed: whole
    }

    /** The victim is safe for a moment from what it files over them. */
    private void keepSafe(LivingEntity victim, float from, long now) {
        takeSafetyBack(victim, now);                                    // what an earlier one gave is not theirs to keep
        safeAt = now;
        safeFrom = from;
        safeBefore = victim.invulnerableTime;
        safetyIsOurs = true;
        victim.invulnerableTime = SAFETY;
    }

    /** A blow nobody files is about to hurt this one: the safety that filed blows gave does not count against it. */
    private static void takeSafetyBack(LivingEntity victim, long now) {
        for (FiledDamage filing : OPEN) {
            if (filing.over == null || !filing.safetyIsOurs || !filing.over.getUUID().equals(victim.getUUID())) continue;
            filing.safetyIsOurs = false;
            int since = (int) Math.min(SAFETY, now - filing.safeAt);
            // (a tick to and fro: whose turn it was. Anything else: somebody else has set it since, and that stands)
            if (since < SAFETY && Math.abs(victim.invulnerableTime - (SAFETY - since)) <= 1)
                victim.invulnerableTime = Math.max(0, filing.safeBefore - since);
        }
    }

    // HIGH: before the dodges and wards that would be used up now and again when it lands
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onFiledDamageAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (OPEN.isEmpty() || landing || !(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0f) return false;
        if (!victim.isAlive() || victim.isInvulnerableTo(sl, source)
                || victim instanceof Player player && player.getAbilities().invulnerable) return false;       // it would not hurt anyway
        long now = sl.getGameTime();
        FiledDamage filing = source.getEntity() instanceof LivingEntity by && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                ? fitting(by, victim, source, event.getAmount()) : null;
        if (filing == null) {
            takeSafetyBack(victim, now);
            return false;
        }
        float amount = filing.beyondSafety(victim, source, event.getAmount(), now);
        if (amount <= 0f) return true;                                  // still safe from the last one: only what is more than it counts
        boolean safe = victim.invulnerableTime > SAFETY - SAFE_FOR && !source.is(DamageTypeTags.BYPASSES_COOLDOWN);
        Blow blow = new Blow(filing, sl, (LivingEntity) source.getEntity(), victim, source, amount, event.getAmount());
        WAITING.add(blow);
        if (filing.over != null) {
            if (amount < event.getAmount()) filing.safeFrom = event.getAmount();                 // safe from this much now, no longer than before
            else filing.keepSafe(victim, event.getAmount(), now);
        } else if (!safe) victim.invulnerableTime = SAFETY;
        if (filing.onFiled != null) safely(() -> filing.onFiled.accept(blow));
        return true;
    }

    @SubscribeEvent
    public static void onFiledDamageTick(TickEvent.ServerTickEvent.Post event) {
        for (FiledDamage filing : List.copyOf(OPEN)) {
            if (--filing.lasts <= 0 || !filing.whose().isAlive() || filing.whose().isRemoved()) filing.stop();
        }
        if (WAITING.isEmpty()) return;
        for (Blow blow : List.copyOf(WAITING)) {
            if (--blow.left > 0 || !WAITING.remove(blow)) continue;
            if (blow.victim.isAlive() && !blow.victim.isRemoved()) safely(blow.echo ? () -> PassedOn.run(() -> settle(blow)) : () -> settle(blow));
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
            float amount = filing.lands == null ? blow.amount : (float) filing.lands.applyAsDouble(blow);
            if (Spells.landLater(blow.kind, blow.victim, blow.source, amount) && filing.over != null) {
                filing.safeAt = blow.level.getGameTime();               // the game's own safety now; what it files next counts it too
                filing.safeFrom = amount;
                filing.safetyIsOurs = false;
            }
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
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.whose() == event.getEntity()) filing.stop();
        WAITING.removeIf(blow -> blow.victim == event.getEntity() || blow.attacker() == event.getEntity());
    }

    @SubscribeEvent
    public static void onFiledDamageLevelUnload(LevelEvent.Unload event) {
        for (FiledDamage filing : List.copyOf(OPEN)) if (filing.whose().level() == event.getLevel()) filing.stop();
        WAITING.removeIf(blow -> blow.victim.level() == event.getLevel());
    }

    @SubscribeEvent
    public static void onFiledDamageServerStops(ServerStoppingEvent event) {
        OPEN.clear();
        WAITING.clear();
    }
}
