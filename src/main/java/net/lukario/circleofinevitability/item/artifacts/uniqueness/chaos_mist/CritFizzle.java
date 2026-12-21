package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Conquered;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Downside 3 of the Chaos Mist, Uncertainty cuts both ways: CRIT_FIZZLE_CHANCE (10%) of the bearer's own critical hits
 * fizzle to normal damage. Goes on ChaosMist.UNIQUENESS as .drawback(new CritFizzle()) for its tooltip line; the fizzle
 * itself is this class's own events, for anyone who carries the sphere (held or not: a downside bites whole) and is not
 * spared its downsides (creative, spectator, conquered, fully suppressed).
 *
 * How a crit is known: the game decides a melee crit inside Player.attack, after AttackEntityEvent and before the hurt.
 * So at AttackEntityEvent this class asks the game's own rule (wouldCrit: a charged swing while falling, not on the
 * ground, a ladder, in water, blind, riding or sprinting) and notes the target for that tick; when that same target is
 * hurt by that player's own hand in that tick, the crit's CRIT_MULTIPLIER (vanilla's 1.5) is taken off again. A mod
 * that changes the crit multiplier (Forge's CriticalHitEvent) is not seen: tune CRIT_MULTIPLIER if one does.
 *
 *   CritFizzle.wouldCrit(player)      // the game's rule for a crit, asked before the swing lands
 *   CritFizzle.onFizzle((player, victim) -> ...)   // part 9's look, tests
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CritFizzle implements UniquenessDrawback {

    private record Pending(int targetId, long tick) {}

    private static final Map<UUID, Pending> PENDING = new ConcurrentHashMap<>();
    private static final List<BiConsumer<ServerPlayer, LivingEntity>> LISTENERS = new CopyOnWriteArrayList<>();

    @Override
    public Component describe() {
        return Component.literal("Uncertainty Cuts Both Ways: " + Math.round(ChaosMistTuning.CRIT_FIZZLE_CHANCE * 100)
                + "% of your critical hits fizzle to normal damage.");
    }

    // =========================
    // API
    // =========================

    /** The game's own rule for a melee crit, asked before the swing lands (AttackEntityEvent). */
    public static boolean wouldCrit(Player player) {
        return player.getAttackStrengthScale(.5f) > .9f && player.fallDistance > 0 && !player.onGround()
                && !player.onClimbable() && !player.isInWater() && !player.hasEffect(MobEffects.BLINDNESS)
                && !player.isPassenger() && !player.isSprinting();
    }

    /** True if 'player' carries the sphere and is not spared its downsides. */
    public static boolean suffers(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || Conquered.isConquered(player) || Suppression.complete(player)) return false;
        return !SealedArtifacts.carried(player, ChaosMist.ID).isEmpty() || ChaosMist.awake(player);
    }

    /** What a crit of 'amount' becomes when it fizzles: the crit multiplier taken off. */
    public static float fizzled(float amount) {
        return (float) (amount / Math.max(1, ChaosMistTuning.CRIT_MULTIPLIER));
    }

    /** Adds a listener for every fizzle (once). */
    public static void onFizzle(BiConsumer<ServerPlayer, LivingEntity> listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    /** Notes a crit about to land on 'target' this tick (the swing event does it; tests may too). */
    static void note(ServerPlayer player, LivingEntity target) {
        PENDING.put(player.getUUID(), new Pending(target.getId(), player.level().getGameTime()));
    }

    /**
     * The fizzle's decision for a hurt of 'amount' on 'victim' by 'player''s own hand, with 'roll' as the chance (0..1;
     * below CRIT_FIZZLE_CHANCE = it fizzles). Returns the new amount (the same when nothing fizzled). Uses up the note.
     */
    static float decide(ServerPlayer player, LivingEntity victim, float amount, double roll) {
        Pending pending = PENDING.remove(player.getUUID());
        if (pending == null || pending.targetId() != victim.getId() || pending.tick() != player.level().getGameTime()) return amount;
        if (roll >= ChaosMistTuning.CRIT_FIZZLE_CHANCE || !suffers(player)) return amount;
        show(player, victim);
        for (BiConsumer<ServerPlayer, LivingEntity> l : LISTENERS) l.accept(player, victim);
        return fizzled(amount);
    }

    // =========================
    // Events
    // =========================

    /** LOW: after anything that cancels the swing (a cancelled swing never reaches here). */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onCritFizzleSwing(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        if (!wouldCrit(player) || !suffers(player)) {
            PENDING.remove(player.getUUID());
            return;
        }
        note(player, target);
    }

    @SubscribeEvent(priority = Priority.NORMAL)
    public static void onCritFizzleHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player) return;
        if (PENDING.isEmpty() || !PENDING.containsKey(player.getUUID())) return;
        event.setAmount(decide(player, event.getEntity(), event.getAmount(), player.getRandom().nextDouble()));
    }

    private static void show(ServerPlayer player, LivingEntity victim) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Vec3 at = victim.position().add(0, victim.getBbHeight() * .7, 0);
        sl.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 10, .25, .25, .25, .02);
        sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 4, .2, .2, .2, .01);
        Spells.sound(sl, at, SoundEvents.FIRE_EXTINGUISH, .5f, 1.7f);
    }
}
