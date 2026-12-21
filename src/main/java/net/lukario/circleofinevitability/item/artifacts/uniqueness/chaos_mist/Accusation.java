package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * The Chaos Mist's Accusation (system 7 of the plan, part 4): whatever hits the holder is marked guilty (Guilt, up to 3
 * stacks toward the holder), and the holder's hits on the guilty do 25% more per stack. Each Accusation that lands (a
 * stack gained) fills the Gray bar. A guilty Beyonder mob's next ability may turn on itself (GuiltBackfire), and with
 * two or more guilty foes near, a hit on the holder can move onto the most guilty one (ShiftingBlame).
 *
 * Order in one attack on the holder (LivingAttackEvent, NORMAL): the attacker is accused first, then ShiftingBlame may
 * move the hit. A hit some other ward cancelled earlier (a dome, a death-save grace) accuses no one.
 *
 *   Accusation.accuse(holder, attacker)      // what the hit does: true when a stack was gained (and Gray paid)
 *   Accusation.bonus(holder, target)         // the multiplier on the holder's hit (1 = none, 1.75 at 3 stacks)
 *
 * Who holds it, how strong it is and where Gray goes are Hooks (ChaosMist and GrayBar by default), so game tests and the
 * join can set them. Every number is in ChaosMistTuning (part 4 section). Tests: ChaosMistGuiltGameTests (chaos_mist_guilt_*).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class Accusation {
    private Accusation() {}

    /** What part 4 needs from the core (part 1). Set once by the join; game tests swap them and put them back. */
    public static final class Hooks {
        private Hooks() {}

        /** True while this player has the Mist Sphere on them (awake or dormant): Accusation works for them. */
        public static Predicate<ServerPlayer> holds = ChaosMist::carries;
        /** 1 awake (either hand), 0.5 dormant: chances and the damage bonus scale with it. */
        public static ToDoubleFunction<Player> power = ChaosMist::power;
        /** 1 awake, 0.25 dormant: Gray gains scale with it. */
        public static ToDoubleFunction<Player> rate = ChaosMist::rate;
        /** Adds exactly this much Gray: Accusation.gray has already multiplied it by the rate (GrayBar.add would do it twice). */
        public static BiConsumer<ServerPlayer, Double> gray = (player, amount) -> GrayBar.addExact(player, amount);
    }

    /** Last accusation of one attacker by one holder: holder -> (attacker -> game time). */
    private static final Map<UUID, Map<UUID, Long>> LAST = PlayerMap.untilLogout();

    // =========================
    // The rules
    // =========================

    /** True when Accusation works for this player now. */
    public static boolean holds(@Nullable Player player) {
        return player instanceof ServerPlayer sp && Hooks.holds.test(sp);
    }

    /**
     * 'attacker' hit 'holder': it is marked guilty (ChaosMistTuning.GUILT_PER_HIT stacks, more for a Beyonder mob),
     * once per ACCUSE_GAP_TICKS. Friends of the holder are never accused. True when a stack was gained: that is an
     * Accusation that landed, and it paid GRAY_PER_ACCUSATION times the rate.
     */
    public static boolean accuse(ServerPlayer holder, @Nullable LivingEntity attacker) {
        if (attacker == null || attacker == holder || attacker.isRemoved() || attacker.level() != holder.level()) return false;
        if (Spells.isFriend(holder, attacker)) return false;
        long now = holder.level().getGameTime();
        Map<UUID, Long> mine = LAST.computeIfAbsent(holder.getUUID(), k -> new HashMap<>());
        Long last = mine.get(attacker.getUUID());
        if (last != null && now >= last && now - last < Math.max(0, ChaosMistTuning.ACCUSE_GAP_TICKS)) return false;
        mine.put(attacker.getUUID(), now);
        if (mine.size() > 64) mine.values().removeIf(at -> now - at > 20 * 60);   // attackers long gone

        int before = Guilt.stacks(attacker, holder);
        int add = Math.max(1, ChaosMistTuning.GUILT_PER_HIT)
                + (BeyonderMobs.isBeyonder(attacker) ? Math.max(0, ChaosMistTuning.GUILT_EXTRA_FOR_BEYONDERS) : 0);
        int after = Guilt.mark(attacker, holder, add);
        if (after <= before) return false;                       // already at the top: refreshed, no Gray

        gray(holder, ChaosMistTuning.GRAY_PER_ACCUSATION * (after - before));
        if (holder.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WHITE_ASH, attacker.getX(), attacker.getY() + attacker.getBbHeight() + .3, attacker.getZ(),
                    4 + 3 * after, .25, .15, .25, .01);
            if (after >= Guilt.maxStacks())
                sl.sendParticles(ParticleTypes.WITCH, attacker.getX(), attacker.getY() + attacker.getBbHeight() * .6, attacker.getZ(),
                        8, .3, .4, .3, .02);
        }
        return true;
    }

    /** The multiplier on the holder's hit on 'target': 1 + GUILT_DAMAGE_PER_STACK per stack toward them, times power. */
    public static float bonus(Player holder, @Nullable LivingEntity target) {
        int stacks = Math.min(Guilt.stacks(target, holder), Math.max(0, ChaosMistTuning.GUILT_DAMAGE_MAX_STACKS));
        if (stacks <= 0) return 1f;
        return (float) (1 + ChaosMistTuning.GUILT_DAMAGE_PER_STACK * stacks * Hooks.power.applyAsDouble(holder));
    }

    /**
     * Who made this hit on the holder: the living attacker or shooter (explosions too: a creeper is accused as it
     * dies), never a hit that was itself sent back (thorns, a shifted blow). Null for falls, fire and magic from nowhere.
     */
    public static @Nullable LivingEntity attackerOf(DamageSource source) {
        if (Graft.isSentBack(source)) return null;
        return source.getEntity() instanceof LivingEntity attacker ? attacker : null;
    }

    /** Adds Gray for a part-4 deed, times the holder's rate. */
    static void gray(ServerPlayer holder, double amount) {
        double rate = Hooks.rate.applyAsDouble(holder);
        if (amount > 0 && rate > 0) Hooks.gray.accept(holder, amount * rate);
    }

    // =========================
    // Events
    // =========================

    /** A hit on the holder: accuse whoever made it, then maybe move it onto the most guilty (ShiftingBlame). */
    @SubscribeEvent
    public static boolean onChaosMistAccusationAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer holder) || !(holder.level() instanceof ServerLevel sl)) return false;
        if (event.getAmount() <= 0 || holder.isCreative() || holder.isSpectator() || !holds(holder)) return false;
        DamageSource source = event.getSource();
        LivingEntity attacker = attackerOf(source);
        if (attacker == null) return false;
        accuse(holder, attacker);
        return ShiftingBlame.tryShift(holder, attacker, source, event.getAmount(), sl);
    }

    /** The holder's hits on the guilty land harder. A hit sent back (thorns, a shifted blow) gets no bonus. */
    @SubscribeEvent
    public static void onChaosMistAccusationHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0) return;
        DamageSource source = event.getSource();
        if (Graft.isSentBack(source)) return;
        Player dealer = source.getEntity() instanceof Player p ? p : DamageFx.abilityDealerOf(victim, source, sl);
        if (dealer == null || dealer == victim || !holds(dealer)) return;
        float bonus = bonus(dealer, victim);
        if (bonus > 1f) event.setAmount(event.getAmount() * bonus);
    }
}
