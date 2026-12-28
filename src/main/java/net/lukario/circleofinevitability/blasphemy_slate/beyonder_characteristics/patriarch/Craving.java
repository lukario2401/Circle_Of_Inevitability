package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Craving: a number from 0 to 100 on whoever is worked on, one for each desire.
 * 25 Wanting (10% less damage to the one who woke it), 50 the desire's pull, 100 Lost: for 5 seconds (players 2.5, bosses 1.5) it
 * does nothing but go after what it wants, then 40, and no Lost again for 10 seconds. Giving in ends it and it cannot be woken for
 * 8 seconds. It fades 3 a second after 6 seconds alone, 8 a second more than 32 blocks from whoever woke it. One blow of a fifth of
 * somebody's health halves all of it; milk and cleansing take all of it.
 */
public final class Craving {

    public static final int WANTING = 25, PULL = 50, LOST = 100;

    public static final class Want {
        public final Desire desire;
        public float amount;
        UUID by;
        long fedAt, lostUntil, noLostUntil;
        /** Head Over Heels: Lost wanders about smiling instead of going after what it wants. */
        boolean wanders;
        /** Illusory Pursuit: there is nothing to reach. */
        boolean endless;

        Want(Desire desire) { this.desire = desire; }

        public boolean isLost(ServerLevel sl) { return sl.getGameTime() < lostUntil; }

        LivingEntity caster(ServerLevel sl) {
            return sl.getEntity(by) instanceof LivingEntity one && one.isAlive() ? one : null;
        }

        Vec3 casterAt(ServerLevel sl) {
            LivingEntity caster = caster(sl);
            return caster == null ? null : caster.position();
        }
    }

    private static final class Mind {
        final LivingEntity who;
        final Map<Desire, Want> wants = new LinkedHashMap<>();
        final Map<Desire, Long> sated = new HashMap<>();
        long busyUntil, pulseUntil;
        Desire pulse;

        Mind(LivingEntity who) { this.who = who; }
    }

    private static final Map<UUID, Mind> MINDS = new HashMap<>();
    private static final Identifier SLOW = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_full");
    private static final Map<LivingEntity, Long> SLOWED = new HashMap<>();

    static {
        Cleansing.addListener(Craving::clear);
    }

    private Craving() {}

    private static Mind mind(LivingEntity who) {
        Mind mind = MINDS.get(who.getUUID());
        if (mind == null || mind.who != who) MINDS.put(who.getUUID(), mind = new Mind(who));
        return mind;
    }

    /** How many desires one creature can hold from this caster: 1 up to Sequence 6, 2 from 5, 3 from 2. */
    static int limit(LivingEntity caster) {
        int sequence = Patriarch.sequenceOf(caster);
        return sequence <= 2 ? 3 : sequence <= 5 ? 2 : 1;
    }

    /** Can this creature be made to want this at all? */
    public static boolean canWant(LivingEntity caster, LivingEntity victim, Desire desire) {
        if (victim == caster || !victim.isAlive() || victim.level().isClientSide() || PatriarchRecipient.blessed(victim)) return false;
        if (PatriarchLeviathan.feelsNothing(victim)) return false;
        // Cold scales: nobody can take over the mind of a Leviathan
        if (Patriarch.isPatriarch(victim, Patriarch.LEVIATHAN)) return false;
        BodyKind body = BodyKind.of(victim);
        int sequence = Patriarch.sequenceOf(caster);
        if (body == BodyKind.CONSTRUCT && sequence > 2) return false;
        if (body == BodyKind.UNDEAD && sequence > 3 && !desire.theUndeadFeelIt()) return false;
        return true;
    }

    /**
     * Wakes a desire. 'base' is the number of an ability unlocked at Sequence 'sequence'; growth, Satisfaction and resistance are
     * worked out here. Returns what was added (0: it wants nothing).
     */
    public static float add(LivingEntity caster, LivingEntity victim, Desire desire, float base, int sequence) {
        if (!canWant(caster, victim, desire) || !(victim.level() instanceof ServerLevel sl)) return 0;
        Mind mind = mind(victim);
        long now = sl.getGameTime();
        if (mind.sated.getOrDefault(desire, 0L) > now) return 0;
        float amount = base * Patriarch.growth(caster, sequence) * OwnDesire.strength(caster);
        if (mind.pulse == desire && mind.pulseUntil > now) amount *= 1.5f;
        int gap = SequenceGap.of(victim, caster);
        if (gap > 0) amount *= Math.max(0f, 1f - 0.15f * gap);
        if (Spells.isBoss(victim)) amount *= 0.5f;
        if (victim instanceof Player && Patriarch.isPatriarch(victim, Patriarch.HEDONIST)) amount *= 1.25f;    // Wide awake
        if (Statue.isHeld(victim, PatriarchPriest.STRIPPED)) amount *= 2;       // nothing holds it back
        if (amount <= 0) return 0;

        // two Patriarchs cancel each other out: a new Craving takes away as much of the other's
        for (Want other : List.copyOf(mind.wants.values())) {
            LivingEntity rival = other.caster(sl);
            if (rival == null || rival == caster || !Patriarch.isPatriarch(rival, Patriarch.SCROOGE)) continue;
            float cancelled = Math.min(other.amount, amount);
            other.amount -= cancelled;
            amount -= cancelled;
            if (other.amount <= 0) mind.wants.remove(other.desire);
            if (amount <= 0) return 0;
        }

        Want want = mind.wants.computeIfAbsent(desire, Want::new);
        want.by = caster.getUUID();
        want.fedAt = now;
        want.amount = Math.min(LOST, want.amount + amount);
        while (mind.wants.size() > limit(caster)) {                        // the weakest other desire gives way
            Want weakest = mind.wants.values().stream().filter(one -> one.desire != desire).min(Comparator.comparingDouble(one -> one.amount)).orElse(null);
            if (weakest == null) break;
            mind.wants.remove(weakest.desire);
        }
        if (want.amount >= LOST && want.noLostUntil <= now) {
            int ticks = Spells.isBoss(victim) ? 30 : victim instanceof Player ? 50 : 100;
            if (Patriarch.sequenceOf(caster) <= Patriarch.PRIEST) ticks += 40;       // Executor
            want.lostUntil = now + ticks;
            want.noLostUntil = want.lostUntil + 200;
            want.wanders = false;
            if (victim instanceof Player) Silence.apply(victim, ticks);          // a player can do nothing else either
            PatriarchForms.eyes(caster, victim);
        }
        show(mind, want, sl);
        return amount;
    }

    /** Desires are catching, and your own: the amount as it is, with no growth or resistance. */
    static void give(LivingEntity caster, LivingEntity victim, Desire desire, float amount) {
        if (victim != caster && !canWant(caster, victim, desire) || !(victim.level() instanceof ServerLevel sl)) return;
        Mind mind = mind(victim);
        if (mind.sated.getOrDefault(desire, 0L) > sl.getGameTime()) return;
        Want want = mind.wants.computeIfAbsent(desire, Want::new);
        want.by = caster.getUUID();
        want.fedAt = sl.getGameTime();
        want.amount = Math.min(LOST, want.amount + amount);
        show(mind, want, sl);
    }

    /** A Craving that reaching anything never satisfies. */
    static void endless(LivingEntity caster, LivingEntity victim, Desire desire, float amount) {
        give(caster, victim, desire, amount);
        Want want = want(victim, desire);
        if (want != null) want.endless = true;
    }

    /** Takes the edge off: nothing is Lost, and no want stands above 'most'. */
    static void calm(LivingEntity victim, float most) {
        for (Want want : all(victim)) {
            want.lostUntil = 0;
            want.amount = Math.min(want.amount, most);
        }
    }

    static List<Want> all(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        return mind == null ? List.of() : List.copyOf(mind.wants.values());
    }

    public static float of(LivingEntity victim, Desire desire) {
        Mind mind = MINDS.get(victim.getUUID());
        Want want = mind == null ? null : mind.wants.get(desire);
        return want == null ? 0 : want.amount;
    }

    static Want want(LivingEntity victim, Desire desire) {
        Mind mind = MINDS.get(victim.getUUID());
        return mind == null ? null : mind.wants.get(desire);
    }

    /** The strongest desire it has, or null. */
    static Want strongest(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        return mind == null ? null : mind.wants.values().stream().max(Comparator.comparingDouble(one -> one.amount)).orElse(null);
    }

    static float total(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        float total = 0;
        if (mind != null) for (Want want : mind.wants.values()) total += want.amount;
        return total;
    }

    /** Lost, or busy giving in: it does not fight. */
    public static boolean isHelpless(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        if (mind == null || !(victim.level() instanceof ServerLevel sl)) return false;
        if (mind.busyUntil > sl.getGameTime()) return true;
        for (Want want : mind.wants.values()) if (want.isLost(sl)) return true;
        return false;
    }

    /** Read the Pulse: this desire grows half again as fast in them. */
    static void hasten(LivingEntity victim, Desire desire, int ticks) {
        Mind mind = mind(victim);
        mind.pulse = desire;
        mind.pulseUntil = victim.level().getGameTime() + ticks;
    }

    /** Takes all of it away (milk, cleansing, Smelling Salts, Let Down). */
    public static void clear(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        if (mind == null) return;
        mind.wants.clear();
        mind.busyUntil = 0;
        if (victim instanceof ServerPlayer player) HudCounter.hide(player, "patriarch_craving");
    }

    /** One hard blow clears the head. */
    static void halve(LivingEntity victim) {
        Mind mind = MINDS.get(victim.getUUID());
        if (mind == null) return;
        for (Want want : mind.wants.values()) {
            want.amount /= 2;
            want.lostUntil = 0;
        }
    }

    /** Giving in: free of that desire, and it cannot be woken again for 8 seconds. */
    static void giveIn(LivingEntity victim, Desire desire) {
        Mind mind = mind(victim);
        mind.wants.remove(desire);
        mind.sated.put(desire, victim.level().getGameTime() + 160);
        if (victim instanceof ServerPlayer player) HudCounter.hide(player, "patriarch_craving");
    }

    /** It is busy with what it wanted for so long. */
    static void busy(LivingEntity victim, int ticks) {
        mind(victim).busyUntil = victim.level().getGameTime() + ticks;
        if (victim instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    static void slowed(LivingEntity victim, ServerLevel sl, double share, int ticks) {
        AttributeInstance speed = victim.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.addOrUpdateTransientModifier(new AttributeModifier(SLOW, -share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        SLOWED.put(victim, sl.getGameTime() + ticks);
    }

    private static void show(Mind mind, Want want, ServerLevel sl) {
        if (mind.who instanceof ServerPlayer player)
            HudCounter.show(player, "patriarch_craving", "", want.desire.name, Math.round(want.amount), LOST, want.desire.color);
        LivingEntity caster = want.caster(sl);
        if (!(caster instanceof ServerPlayer viewer) || viewer.level() != mind.who.level()) return;
        PatriarchModels.Entry entry = PatriarchModels.entry("desire_" + want.desire.id);
        if (entry == null) return;
        int level = Math.min(entry.frames() - 1, (int) (want.amount * entry.frames() / LOST));
        ParticleShapes.modelOnFor(viewer, entry.fx().glow().lifetime(11).key(0, ModelFx.pose().frame(level)),
                mind.who, new Vec3(0, mind.who.getBbHeight() + 0.35, 0), 0f, 0f, 0f);
    }

    /** Once a tick, from PatriarchEvents. */
    static void tick() {
        for (Iterator<Map.Entry<LivingEntity, Long>> all = SLOWED.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<LivingEntity, Long> one = all.next();
            if (!one.getKey().isRemoved() && one.getKey().level().getGameTime() < one.getValue()) continue;
            AttributeInstance speed = one.getKey().getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(SLOW);
            all.remove();
        }
        for (Mind mind : List.copyOf(MINDS.values())) {
            LivingEntity who = mind.who;
            if (who.isRemoved() || !who.isAlive() || !(who.level() instanceof ServerLevel sl)) {
                if (who instanceof ServerPlayer player) HudCounter.hide(player, "patriarch_craving");
                MINDS.remove(who.getUUID(), mind);
                continue;
            }
            long now = sl.getGameTime();
            boolean busy = mind.busyUntil > now;
            if (busy && who instanceof Mob mob) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            for (Want want : List.copyOf(mind.wants.values())) {
                if (mind.wants.get(want.desire) != want) continue;
                LivingEntity caster = want.caster(sl);
                if (want.lostUntil != 0 && now >= want.lostUntil) {         // Lost is over
                    want.lostUntil = 0;
                    want.amount = Math.min(want.amount, 40);
                }
                if (!want.isLost(sl) && now - want.fedAt > 120 && now % 20 == 0) {
                    boolean far = caster == null || caster.distanceToSqr(who) > 32 * 32;
                    want.amount -= far ? 8 : 3;
                }
                if (want.amount <= 0) {
                    mind.wants.remove(want.desire);
                    if (who instanceof ServerPlayer player) HudCounter.hide(player, "patriarch_craving");
                    continue;
                }
                if (want.amount >= PULL) want.desire.pull(who, want, sl);
                if (!busy) go(mind, want, sl);
                if (now % 10 == 0 && mind.wants.get(want.desire) == want) show(mind, want, sl);
            }
            if (mind.wants.isEmpty() && !busy && mind.pulseUntil <= now && mind.sated.values().stream().allMatch(until -> until <= now))
                MINDS.remove(who.getUUID(), mind);
        }
    }

    /** It walks to what it wants. Players steer themselves unless they are Lost. */
    private static void go(Mind mind, Want want, ServerLevel sl) {
        LivingEntity who = mind.who;
        boolean lost = want.isLost(sl);
        if (lost && want.wanders && who instanceof Mob mob) {
            mob.setTarget(null);
            if (mob.getNavigation().isDone())
                mob.getNavigation().moveTo(mob.getX() + mob.getRandom().nextInt(9) - 4, mob.getY(), mob.getZ() + mob.getRandom().nextInt(9) - 4, 0.7);
            return;
        }
        Vec3 mirage = PatriarchSpirit.mirageFor(who, want.desire, sl);
        Vec3 at = mirage != null ? mirage : want.desire.wanted(who, want, sl);
        if (at == null) return;
        double reach = Math.max(1.45, who.getBbWidth() / 2 + 1);
        if (!want.endless && who.position().distanceToSqr(at) <= reach * reach
                && (mirage != null ? PatriarchSpirit.closes(who, want.desire, sl, at) : want.desire.reached(who, want, sl, at))) {
            giveIn(who, want.desire);
            return;
        }
        if (who instanceof Mob mob) {
            mob.setTarget(null);
            if (sl.getGameTime() % 5 == 0 || mob.getNavigation().isDone()) mob.getNavigation().moveTo(mob.getNavigation().createPath(at.x, at.y, at.z, 0), 1.1);
        } else if (lost) {
            Spells.pull(who, at, 0.18, 0);
        }
    }

    static void stops() {
        MINDS.clear();
        SLOWED.clear();
    }
}
