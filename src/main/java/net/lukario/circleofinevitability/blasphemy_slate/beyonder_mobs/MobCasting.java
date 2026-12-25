package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Weighted;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * How a Beyonder mob casts (docs/BEYONDER_MOBS.md, "Mobs casting"). Every BeyonderMobRules.THINK_EVERY ticks it
 * gets spirituality back (MobSpirituality), and if it is in a fight (MobSpells.fightTarget) it may, at
 * CAST_CHANCE, cast one of its abilities (MobAbilities), picked by weight among those it can cast right now.
 *
 * It can cast an ability only if all of these hold (whyNot says which one does not):
 *   - it is a Beyonder mob of that ability's Pathway,
 *   - its Sequence is the ability's or stronger,
 *   - it has the ability's spirituality,
 *   - the ability's cooldown for this mob is over, and it has not just cast something (CAST_PAUSE),
 *   - nothing blocks it (it is not bound by Order: a root on ABILITIES, which a hold on everything also is; its
 *     special attacks are not locked: status/AbilityLock; and every addBlocker rule),
 *   - its target is in range (and in sight if the ability needs that), and the ability's when() agrees.
 *
 * Then the ability's cast() runs. If it went off, the spirituality is paid, its cooldown starts, and the cast is
 * remembered like a player's (Casts.mobCast: the crystal ball shows it as its last power, Replication can copy it).
 *
 *   MobCasting.tryCast(mob, MobAbilities.byId("Justiciar/1"), target, sl);   // a cast now, with every check
 *
 * addWatcher(...) sees every cast as it goes off (CastWatcher.before / after), for powers that act on it. addFizzle(...)
 * lets one come to nothing.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class MobCasting {

    private static final String COOLDOWNS = "circle_of_inevitability_mob_cooldowns";
    private static final String PAUSE = "pause";                            // the CAST_PAUSE after any cast

    /** Why a mob cannot cast an ability now (NONE: it can, range and when() aside). */
    public enum Refusal {
        NONE("ready"),
        NOT_A_BEYONDER("no Beyonder"),
        WRONG_PATHWAY("another Pathway's"),
        SEQUENCE_TOO_WEAK("Sequence too weak"),
        NOT_ENOUGH_SPIRITUALITY("not enough spirituality"),
        COOLING_DOWN("cooling down"),
        BLOCKED("kept from casting");

        private final String words;

        Refusal(String words) {
            this.words = words;
        }

        /** "not enough spirituality", for /beyondermob info. */
        public String words() {
            return words;
        }
    }

    /** One more thing that keeps mobs from casting (a Decree that prohibits abilities, a sealed key...). */
    @FunctionalInterface
    public interface Blocker {
        boolean blocks(Mob mob, MobAbility ability);
    }

    private static final List<Blocker> BLOCKERS = new ArrayList<>();

    static {
        // bound by Order (status/Silence) or held (a root on everything): no abilities, as for a player
        addBlocker((mob, ability) -> Root.has(mob, RootRestriction.ABILITIES));
        // its special attacks taken (a Verdict of Deprivation or Maintain Secrecy: status/AbilityLock)
        addBlocker((mob, ability) -> AbilityLock.isLocked(mob));
    }

    private MobCasting() {}

    /** Once, in a static block. */
    public static void addBlocker(Blocker blocker) {
        BLOCKERS.add(blocker);
    }

    /**
     * Sees every cast a mob makes, through tryCast, orderedCast and forceCast: before() right before the ability's
     * cast() runs (every check has passed), after() once it returned (wentOff: it went off; false when it refused or
     * failed). Both run on the server thread. For powers that act on a mob's casting as it happens (the Chaos Mist's
     * guilty Beyonders, whose power can turn on themselves: chaos_mist/GuiltBackfire).
     */
    public interface CastWatcher {
        default void before(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {}

        default void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) {}
    }

    private static final List<CastWatcher> WATCHERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Once, in a static block or a Uniqueness's wiring. */
    public static void addWatcher(CastWatcher watcher) {
        WATCHERS.add(watcher);
    }

    /** A cast that comes to nothing: it is paid for and cools down as if it had gone off, but none of it happens. */
    @FunctionalInterface
    public interface Fizzle {
        boolean fizzles(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl);
    }

    private static final List<Fizzle> FIZZLES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Once, in a static block: asked right before the ability would run, when every check has passed (combat/UseWard). */
    public static void addFizzle(Fizzle rule) {
        FIZZLES.add(rule);
    }

    /** The cast itself, followed by combat/WhatHit. True if it went off, or came to nothing. */
    private static boolean goesOff(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        return WhatHit.during(WhatHit.cast(mob, "cast/" + ability.id(), ability.name()), () -> {
            for (Fizzle rule : FIZZLES) if (rule.fizzles(mob, ability, target, sl)) return true;
            return ability.cast().run(mob, target, sl);
        });
    }

    private static void watchBefore(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        for (CastWatcher watcher : WATCHERS) {
            try {
                watcher.before(mob, ability, target, sl);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A mob cast watcher failed before {} cast by {}", ability, mob, e);
            }
        }
    }

    private static void watchAfter(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) {
        for (CastWatcher watcher : WATCHERS) {
            try {
                watcher.after(mob, ability, target, sl, wentOff);
            } catch (RuntimeException e) {
                CircleOfInevitability.LOGGER.error("A mob cast watcher failed after {} cast by {}", ability, mob, e);
            }
        }
    }

    // =========================
    // Asking
    // =========================

    /** Why this mob cannot cast it now, or NONE (its target, range and when() are not judged here). */
    public static Refusal whyNot(Mob mob, MobAbility ability) {
        if (!BeyonderMobs.isBeyonder(mob)) return Refusal.NOT_A_BEYONDER;
        if (!ability.pathway().equals(BeyonderMobs.pathway(mob))) return Refusal.WRONG_PATHWAY;
        if (BeyonderMobs.sequence(mob) > ability.sequence()) return Refusal.SEQUENCE_TOO_WEAK;
        if (!MobSpirituality.has(mob, ability.cost(mob))) return Refusal.NOT_ENOUGH_SPIRITUALITY;
        if (cooldownLeft(mob, ability) > 0 || pauseLeft(mob) > 0) return Refusal.COOLING_DOWN;
        for (Blocker blocker : BLOCKERS) {
            if (blocker.blocks(mob, ability)) return Refusal.BLOCKED;
        }
        return Refusal.NONE;
    }

    public static boolean canCast(Mob mob, MobAbility ability) {
        return whyNot(mob, ability) == Refusal.NONE;
    }

    /** True if 'target' is where the ability can reach it from the mob (any target, or none, for anyRange). */
    public static boolean inReach(Mob mob, MobAbility ability, LivingEntity target) {
        if (ability.range() <= 0) return true;
        if (target == null || target.level() != mob.level()) return false;
        if (mob.distanceTo(target) > ability.range()) return false;
        return !ability.needsSight() || mob.hasLineOfSight(target);
    }

    /** Ticks before this mob can cast it again (0 = now). */
    public static int cooldownLeft(LivingEntity mob, MobAbility ability) {
        return left(mob, ability.storageId());
    }

    /** Ticks of the pause after its last cast (0 = none). */
    public static int pauseLeft(LivingEntity mob) {
        return left(mob, PAUSE);
    }

    // =========================
    // Casting
    // =========================

    /**
     * Casts it now at 'target' if every check passes (see the class comment). True if it went off. An ability that
     * throws is logged, and waits out its cooldown so it does not fail again at once.
     */
    public static boolean tryCast(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        return tryCast(mob, ability, target, sl, BeyonderMobRules.CAST_PAUSE);
    }

    /** Encounter-specific recovery, while retaining every shared casting check. */
    public static boolean tryCast(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, int recoveryTicks) {
        return checkedCast(mob, ability, target, sl, recoveryTicks, true);
    }

    /**
     * A cast a player ordered (MobCommand's menu): every check of tryCast but when() (the player judges whether it is
     * worth it), with the usual pause after it. True if it went off.
     */
    public static boolean orderedCast(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        return checkedCast(mob, ability, target, sl, BeyonderMobRules.CAST_PAUSE, false);
    }

    private static boolean checkedCast(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, int recoveryTicks, boolean askWhen) {
        if (mob == null || ability == null || sl == null || mob.level() != sl) return false;
        if (whyNot(mob, ability) != Refusal.NONE || !inReach(mob, ability, target)) return false;
        if (askWhen && ability.when() != null && !ability.when().test(mob, target, sl)) return false;
        if (net.lukario.circleofinevitability.combat.HeldActions.defer(mob, () -> checkedCast(mob, ability, target, sl, recoveryTicks, askWhen))) return true;
        float castCost=ability.cost(mob);int castCooldown=ability.cooldown(mob);
        boolean wentOff = false;
        MobAbility registered = MobAbilities.byId(ability.id());
        float coverage = mob instanceof DirectedCaster && registered != null ? Math.max(registered.cost(mob), castCost) : castCost;
        MobSpirituality.prepaid(mob, coverage);                      // the player code it runs may pay for itself
        watchBefore(mob, ability, target, sl);
        try {
            MobStats.noteCast(mob, ability);                          // before: its hits land while it runs
            wentOff = goesOff(mob, ability, target, sl);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A mob ability failed: {} cast by {}", ability, mob, e);
            startCooldown(mob, sl, ability.storageId(), castCooldown);
            return false;
        } finally {
            MobSpirituality.endPrepaid(mob);
            watchAfter(mob, ability, target, sl, wentOff);
        }
        if (!wentOff) return false;                                         // refused: nothing spent
        MobSpirituality.spend(mob, castCost);
        startCooldown(mob, sl, ability.storageId(), Math.round(castCooldown * Math.max(0f, BeyonderMobRules.COOLDOWN_SCALE)));
        startCooldown(mob, sl, PAUSE, Math.max(0, recoveryTicks));
        if (mob instanceof DirectedCaster directed) directed.onAbilityCast(ability);
        reportCast(mob, sl, ability);
        return true;
    }

    /**
     * For testing (/beyondermob cast): casts it now at 'target' whatever its spirituality, cooldowns, range, when()
     * and the CAST_PAUSE say. Its Pathway and Sequence must still allow it. Nothing is spent; the cast is remembered.
     * The Refusal that stopped it, or NONE if it went off (null: it ran but refused, or failed).
     */
    public static Refusal forceCast(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) {
        if (!BeyonderMobs.isBeyonder(mob)) return Refusal.NOT_A_BEYONDER;
        if (!ability.pathway().equals(BeyonderMobs.pathway(mob))) return Refusal.WRONG_PATHWAY;
        if (BeyonderMobs.sequence(mob) > ability.sequence()) return Refusal.SEQUENCE_TOO_WEAK;
        if (ability.range() > 0 && (target == null || target.level() != sl)) return null;     // it needs something to aim at
        float castCost=ability.cost(mob);int castCooldown=ability.cooldown(mob);
        boolean wentOff = false;
        MobSpirituality.prepaid(mob, Float.MAX_VALUE);                     // a test cast spends nothing
        watchBefore(mob, ability, target, sl);
        try {
            MobStats.noteCast(mob, ability);                          // before: its hits land while it runs
            wentOff = goesOff(mob, ability, target, sl);
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.error("A mob ability failed: {} cast by {}", ability, mob, e);
            return null;
        } finally {
            MobSpirituality.endPrepaid(mob);
            watchAfter(mob, ability, target, sl, wentOff);
        }
        if (!wentOff) return null;
        if (mob instanceof DirectedCaster directed) directed.onAbilityCast(ability);
        reportCast(mob, sl, ability);
        return Refusal.NONE;
    }

    private static void reportCast(Mob mob, ServerLevel sl, MobAbility ability) {
        if (ability.ability() == null) return;
        AbilityWheel wheel = ability.entry().isEmpty() ? null : AbilityCatalog.wheelFor(ability.pathway(), ability.entry());
        if (wheel == null) {
            Casts.mobCast(mob, sl, Casts.madeUpFor(mob, sl, ability.ability(), ability.sneak()));
        } else {
            Casts.mobCast(mob, sl, new Casts.Cast(mob.getUUID(), mob.getName().getString(), ability.pathway(),
                    ability.key(), ability.sneak(), wheel, wheel.entry(ability.entry()), ability.ability(),
                    sl.dimension().toString(), mob.position(), sl.getGameTime()));
        }
    }

    /** It forgets every cooldown (it is no Beyonder any more, or a command). */
    public static void clearCooldowns(LivingEntity mob) {
        mob.getPersistentData().remove(COOLDOWNS);
    }

    // =========================
    // The brain
    // =========================

    @SubscribeEvent
    public static void onMobCastingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity instanceof Mob mob) || !(entity.level() instanceof ServerLevel sl)) return;
        int every = Math.max(1, BeyonderMobRules.THINK_EVERY);
        if ((mob.tickCount + mob.getId()) % every != 0 || !BeyonderMobs.isBeyonder(mob)) return;
        MobSpirituality.regen(mob, every);
        if (BeyonderMobRules.MOBS_CAST && !mob.isNoAi() && !(mob instanceof DirectedCaster)) think(mob, sl);
    }

    /** In a fight, maybe one cast: a weighted pick among what it can cast at its target right now. */
    private static void think(Mob mob, ServerLevel sl) {
        if (MobCommand.attacksLocked(mob)) return;                          // a dummy: it casts only when told to
        LivingEntity target = MobSpells.fightTarget(mob);
        if (target == null || pauseLeft(mob) > 0) return;
        // Told to fight one (MobCommand.setTarget): it keeps at it, casting whatever is ready, every time it thinks.
        boolean relentless = MobCommand.setTarget(mob) == target;
        if (!relentless && mob.getRandom().nextDouble() >= BeyonderMobRules.CAST_CHANCE) return;
        List<MobAbility> choices = new ArrayList<>();
        List<LivingEntity> aims = new ArrayList<>();
        for (MobAbility ability : MobAbilities.knownBy(mob)) {
            LivingEntity aim = ability.isSupport() ? supportTarget(mob, ability) : target;
            if (ability.weight() <= 0 || !MobCommand.castsOnItsOwn(mob, ability) || !canCast(mob, ability) || !inReach(mob, ability, aim)) continue;
            if (ability.when() != null && !ability.when().test(mob, aim, sl)) continue;
            choices.add(ability);
            aims.add(aim);
        }
        int pick = Weighted.index(choices, MobAbility::weight, mob.getRandom()::nextInt);
        if (pick >= 0) tryCast(mob, choices.get(pick), aims.get(pick), sl);
    }

    /**
     * What it is about to cast: what a directed encounter winds up, else the likeliest of what it could cast at its target
     * right now (or once its pause is over). Null: it is not fighting, or has nothing it could cast. It decides by chance,
     * so this is a good guess and no promise.
     */
    public static MobAbility likelyNext(Mob mob, ServerLevel sl) {
        if (mob instanceof DirectedCaster directed) return directed.preparing();
        LivingEntity target = MobSpells.fightTarget(mob);
        if (target == null || !BeyonderMobs.isBeyonder(mob) || MobCommand.attacksLocked(mob)) return null;
        MobAbility best = null;
        for (MobAbility ability : MobAbilities.knownBy(mob)) {
            LivingEntity aim = ability.isSupport() ? supportTarget(mob, ability) : target;
            if (ability.weight() <= 0 || best != null && ability.weight() <= best.weight() || !MobCommand.castsOnItsOwn(mob, ability)) continue;
            Refusal why = whyNot(mob, ability);
            if (why != Refusal.NONE && !(why == Refusal.COOLING_DOWN && cooldownLeft(mob, ability) <= pauseLeft(mob))) continue;
            if (inReach(mob, ability, aim) && (ability.when() == null || ability.when().test(mob, aim, sl))) best = ability;
        }
        return best;
    }

    /** Who a helping ability (MobAbility.support) goes on when it casts by itself: a friend's player, else itself. */
    public static LivingEntity supportTarget(Mob mob, MobAbility ability) {
        LivingEntity owner = MobFriends.isFriendMob(mob) ? MobFriends.owner(mob) : null;
        if (owner != null && owner.isAlive() && inReach(mob, ability, owner)) return owner;
        return mob;
    }

    // =========================
    // Internals
    // =========================

    private static int left(LivingEntity mob, String key) {
        CompoundTag tag = mob.getPersistentData().getCompoundOrEmpty(COOLDOWNS);
        long readyAt = tag.getLongOr(key, 0L);
        return (int) Math.max(0L, readyAt - mob.level().getGameTime());
    }

    private static void startCooldown(LivingEntity mob, ServerLevel sl, String key, int ticks) {
        if (ticks <= 0) return;
        CompoundTag tag = mob.getPersistentData().getCompoundOrEmpty(COOLDOWNS);
        tag.putLong(key, sl.getGameTime() + ticks);
        mob.getPersistentData().put(COOLDOWNS, tag);
    }
}
