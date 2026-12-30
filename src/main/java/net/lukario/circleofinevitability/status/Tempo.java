package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tempo: how fast time runs for one body. At a third it walks, flies, strikes, jumps and falls as if everything about it
 * took three times as long: it still jumps as high as ever, only slowly. Above 1 it walks, flies and strikes faster.
 *
 *   Tempo.apply(target, "my_pathway_slow", 1.0 / 3, 10);    // a third of its speed for half a second: call it again and again
 *   Tempo.of(target)                                        // its speed now (1 = its own)
 *   Tempo.remove(target, "my_pathway_slow");
 *
 * Every name is its own reason. They never add up: the slowest counts, and only if nothing slows it the fastest does.
 * For players and mobs. Nothing is saved, so nothing is left behind by a death, a logout or a crash. It does not change
 * how fast timers, effects or cooldowns run.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Tempo {

    /** Nobody gets slower or faster than this. */
    public static final double SLOWEST = 0.05, FASTEST = 4;

    private record Reason(double speed, long until) {}

    private static final class Body {
        final LivingEntity who;
        final Map<String, Reason> reasons = new HashMap<>();
        double speed = 1;

        Body(LivingEntity who) {
            this.who = who;
        }
    }

    private static final Identifier ID = Physique.id("tempo");
    private static final String STRIKES = "tempo";
    private static final Map<UUID, Body> BODIES = new HashMap<>();

    private Tempo() {}

    // =========================
    // API
    // =========================

    private static final java.util.List<java.util.function.Predicate<LivingEntity>> UNSLOWED = new java.util.ArrayList<>();

    /** Once, in a static block: while it says true nothing slows this one's time. Being faster still works. */
    public static void addImmunity(java.util.function.Predicate<LivingEntity> rule) { UNSLOWED.add(rule); }

    /** For so many ticks this body lives at 'speed' (0.33 = a third, 2 = twice as fast), for the reason 'name'. The same name starts over. */
    public static void apply(LivingEntity target, String name, double speed, int ticks) {
        if (target.level().isClientSide() || ticks <= 0 || !target.isAlive() || !Double.isFinite(speed)) return;
        if (speed < 1) for (var rule : UNSLOWED) if (rule.test(target)) return;
        Body body = BODIES.get(target.getUUID());
        if (body == null || body.who != target) BODIES.put(target.getUUID(), body = new Body(target));
        body.reasons.put(name, new Reason(Math.clamp(speed, SLOWEST, FASTEST), target.level().getGameTime() + ticks));
        live(body);
    }

    /** This reason ends now; the others go on. */
    public static void remove(LivingEntity target, String name) {
        Body body = BODIES.get(target.getUUID());
        if (body != null && body.reasons.remove(name) != null) live(body);
    }

    /** How fast it lives now: 1 is its own speed. */
    public static double of(LivingEntity entity) {
        Body body = BODIES.get(entity.getUUID());
        return body == null ? 1 : body.speed;
    }

    // =========================
    // Internals
    // =========================

    private static double speed(Body body) {
        long now = body.who.level().getGameTime();
        body.reasons.values().removeIf(reason -> reason.until <= now);
        double slowest = 1, fastest = 1;
        for (Reason reason : body.reasons.values()) {
            slowest = Math.min(slowest, reason.speed);
            fastest = Math.max(fastest, reason.speed);
        }
        return slowest < 1 ? slowest : fastest;
    }

    private static void live(Body body) {
        LivingEntity who = body.who;
        double speed = speed(body);
        body.speed = speed;
        if (body.reasons.isEmpty()) BODIES.remove(who.getUUID(), body);
        times(who, Attributes.MOVEMENT_SPEED, speed);
        times(who, Attributes.FLYING_SPEED, speed);
        times(who, Attributes.JUMP_STRENGTH, Math.min(1, speed));
        times(who, Attributes.GRAVITY, Math.min(1, speed * speed));          // so it jumps as high as ever, only slowly
        times(who, Attributes.ATTACK_SPEED, Math.max(1, speed));
        if (speed < 1) AttackTempo.apply(who, STRIKES, speed, 40);
        else AttackTempo.remove(who, STRIKES);
    }

    private static void times(LivingEntity who, Holder<Attribute> attribute, double times) {
        Physique.keep(who, attribute, ID, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, times != 1);
    }

    private static void end(LivingEntity who) {
        Body body = BODIES.remove(who.getUUID());
        if (body == null) return;
        body.reasons.clear();
        live(body);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onTempoTick(TickEvent.ServerTickEvent.Post event) {
        for (Body body : List.copyOf(BODIES.values())) {
            if (body.who.isRemoved() || !body.who.isAlive()) end(body.who);
            else live(body);
        }
    }

    @SubscribeEvent
    public static void onTempoDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) end(event.getEntity());
    }

    @SubscribeEvent
    public static void onTempoLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        end(event.getEntity());
    }

    @SubscribeEvent
    public static void onTempoServerStopped(ServerStoppedEvent event) {
        BODIES.clear();
    }
}
