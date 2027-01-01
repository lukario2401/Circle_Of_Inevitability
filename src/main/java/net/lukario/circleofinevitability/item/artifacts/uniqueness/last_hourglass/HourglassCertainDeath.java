package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLawDoom;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

/**
 * Certain Death of The Last Hourglass (part 8): unsealed, at Midnight, while it is held. After CERTAIN_DEATH_AFTER_SECONDS
 * without landing a blow the next one cannot miss: a hit by hand lands whatever would have turned it aside, and a swing
 * at the air finds the nearest foe before them. Then the Second Law Pathway's own table says what becomes of it
 * (SecondLawDoom.touchedByDeath): the ordinary die, the strong lose health and are Dying, a boss loses 8% and is Dying,
 * and is never killed by either, once every CERTAIN_DEATH_BOSS_EVERY_SECONDS. Then the time starts again.
 *
 *   HourglassCertainDeath.isReady(player)
 *
 * A blow is a hit by hand, a shot of their own, or an ability that lands just after they cast it. What wears on by itself
 * (their disease, Rot, Dying) is none, or it would never be ready. Only a hit by hand is the deadly one, a sweep once.
 * Nothing on screen counts: a soft sound and a small look on the holder, once, when it is ready.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HourglassCertainDeath {

    /** On a boss: the touch it has had, by anyone's hourglass. */
    private static final String TOUCHED = "circle_of_inevitability_last_hourglass_touched";

    private static final class Clock {
        /** When they last landed a blow, or when it began to count (game time). */
        long since;
        boolean ready;
        /** Whom they have just struck at while it was ready, and whether that blow landed by itself. */
        @Nullable LivingEntity struck;
        boolean landed;

        Clock(long now) {
            this.since = now;
        }
    }

    private static final PlayerMap<Clock> CLOCKS = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private HourglassCertainDeath() {}

    /** Their next blow is the deadly one. */
    public static boolean isReady(@Nullable Player player) {
        Clock clock = player == null ? null : CLOCKS.get(player);
        return clock != null && clock.ready;
    }

    private static boolean works(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && LastHourglass.awake(player) && LastHourglass.unsealed(player)
                && HourglassRagnarok.links(player).midnight(player);
    }

    // =========================
    // The time without a blow
    // =========================

    /** Every tick, for whoever holds it. swings: they have just swung their arm. */
    static void tick(ServerPlayer player, ServerLevel sl, boolean swings) {
        if (!works(player)) {
            CLOCKS.remove(player);
            return;
        }
        long now = sl.getGameTime();
        Clock clock = CLOCKS.computeIfAbsent(player.getUUID(), id -> new Clock(now));
        LivingEntity struck = clock.struck;
        boolean landed = clock.landed;
        clock.struck = null;
        clock.landed = false;
        if (!clock.ready) {
            if (now - clock.since < HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS * 20L) return;
            clock.ready = true;
            HourglassFx.certainDeathReady(player);
            return;
        }
        if (struck == null && swings) struck = before(player, sl);
        if (struck == null || struck.level() != sl) return;
        if (!rests(struck)) lands(player, clock, struck, landed, now);
        else if (landed) {                                      // a plain blow, and the time starts again as after any
            clock.ready = false;
            clock.since = now;
        }
    }

    /** A boss that was touched not long ago (CERTAIN_DEATH_BOSS_EVERY_SECONDS). */
    static boolean rests(LivingEntity target) {
        return HourglassFoes.isBoss(target) && Timers.active(target, TOUCHED);
    }

    /** For the tests: so many ticks go by without a blow. */
    static void rest(ServerPlayer player, int ticks) {
        Clock clock = CLOCKS.get(player);
        if (clock != null) clock.since -= ticks;
    }

    /** The nearest foe before them that they can see, for a swing at the air. */
    private static @Nullable LivingEntity before(ServerPlayer player, ServerLevel sl) {
        for (LivingEntity one : Spells.enemiesInSight(player, sl, HourglassTuning.CERTAIN_DEATH_REACH, HourglassTuning.CERTAIN_DEATH_ANGLE))
            if (HourglassRagnarok.links(player).isFoe(player, one) && !rests(one)) return one;
        return null;
    }

    /** The deadly blow. landed: their own hit got through already; otherwise it does now. */
    private static void lands(ServerPlayer player, Clock clock, LivingEntity target, boolean landed, long now) {
        clock.ready = false;
        clock.since = now;
        if (!landed) SecondLawDoom.struckForSure(player, target, (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (HourglassFoes.isBoss(target)) Timers.start(target, TOUCHED, HourglassTuning.CERTAIN_DEATH_BOSS_EVERY_SECONDS * 20);
        HourglassFx.certainDeath(player, target);
        SecondLawDoom.touchedByDeath(player, target, true);
    }

    // =========================
    // Moments
    // =========================

    @SubscribeEvent
    public static void onHourglassCertainDeathTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl)) return;
        if (CLOCKS.isEmpty() && !LastHourglass.awake(player)) return;
        // a forged weapon's blow lands later than its click: that blow is the strike, the click is not one more
        tick(player, sl, player.swinging && player.swingTime == 0 && player.swingingArm != InteractionHand.OFF_HAND
                && !net.lukario.circleofinevitability.item.spirit_forge.AttackChains.pending(player));
    }

    /** They strike at someone while it is ready: remembered until their next tick, so that a blow which goes wide still lands. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHourglassCertainDeathStrikes(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) return;
        Clock clock = CLOCKS.get(player);
        if (clock != null && clock.ready && clock.struck == null && Spells.isEnemy(player, target)) clock.struck = target;
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onHourglassCertainDeathLanded(LivingDamageEvent event) {
        if (CLOCKS.isEmpty() || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        LivingEntity victim = event.getEntity();
        Clock clock = CLOCKS.get(player);
        if (clock == null || victim == player) return;
        if (!clock.ready) {
            if (isBlow(player, victim, event.getSource())) clock.since = victim.level().getGameTime();
            return;
        }
        if (Spells.isSpellHit(victim) || !Spells.isMelee(event.getSource(), victim) || !Spells.isEnemy(player, victim)) return;
        if (clock.struck == null) clock.struck = victim;            // struck in a way that asks nobody first
        if (clock.struck == victim) clock.landed = true;
    }

    /** A hit by hand, a shot, or an ability just cast. */
    private static boolean isBlow(ServerPlayer player, LivingEntity victim, DamageSource source) {
        if (Spells.isSpellHit(victim)) {
            Casts.Cast cast = Casts.last(player);
            return cast != null && cast.age(player.level()) <= HourglassTuning.CERTAIN_DEATH_CAST_TICKS;
        }
        return Spells.isMelee(source, victim) || source.is(DamageTypeTags.IS_PROJECTILE);
    }

    @SubscribeEvent
    public static void onHourglassCertainDeathStopping(ServerStoppingEvent event) {
        CLOCKS.clear();
    }

    /** The line in the tooltip. */
    public static final class CertainDeath implements UniquenessBoon {
        @Override
        public int minLevel() { return LastHourglass.UNSEALED; }

        @Override
        public Component describe() {
            return Component.literal("Certain Death (Midnight): " + HourglassTuning.CERTAIN_DEATH_AFTER_SECONDS + " s without landing a blow, and your next one can't miss. "
                    + "A swing at the air finds a foe up to " + Math.round(HourglassTuning.CERTAIN_DEATH_REACH) + " blocks before you. The weak die, the strong are Dying, a boss loses 8%, once in "
                    + HourglassTuning.CERTAIN_DEATH_BOSS_EVERY_SECONDS + " s, and never dies of it.");
        }
    }
}
