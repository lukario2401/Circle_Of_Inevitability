package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Steady Spirit, a PANTS-form passive of the unsealed Door (part 5, /mnt/project-files/door-unsealed/CONTRACT.md).
 *
 *   In the Door's Spirit World (DoorHidden.isHidden) the bearer heals slowly: HEAL_AMOUNT every HEAL_EVERY ticks
 *   (half a heart every 2 s, a full 36-health bar in about two minutes).
 *   Stepping back out gives a short burst of Resistance II (BURST_TICKS), once they stayed in at least MIN_INSIDE
 *   ticks, and at most once per BURST_COOLDOWN, so popping in and out can't keep it up.
 *
 * Both need the PANTS form at that moment and rest while the form swaps. Nobody sees the healing (they are in the
 * Spirit World: only they get its few motes); everyone sees the way out: a door of starlight shuts behind them and a
 * ring of light settles on them as the Resistance takes hold. Dying, logging out or being pulled out dead gives no
 * burst.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorSteadySpirit {

    /** Health healed each time (half a heart). */
    public static final float HEAL_AMOUNT = 1.0f;
    /** Ticks between two heals in the Spirit World. */
    public static final int HEAL_EVERY = 40;
    /** Resistance on the way out: level II (amplifier 1) for 5 s. */
    public static final int BURST_AMPLIFIER = 1;
    public static final int BURST_TICKS = 100;
    /** Stay in at least this long (1 s) for the way out to count. */
    public static final int MIN_INSIDE = 20;
    /** At most one burst per this many ticks (20 s). */
    public static final int BURST_COOLDOWN = 400;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFD8FFE8).endColor(0x009DB4FF)
            .size(0.06f).endSize(0.015f).sizeRandom(0.4f)
            .lifetime(20, 8).gravity(-0.02f).friction(0.92f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(18, 8).gravity(0f).friction(0.9f).glow().spin(8f).randomRotation();

    /** Game time each walker was first seen in the Spirit World (in the PANTS form or not). */
    private static final Map<UUID, Long> INSIDE_SINCE = new ConcurrentHashMap<>();
    /** Game time of each bearer's last burst. */
    private static final Map<UUID, Long> LAST_BURST = new ConcurrentHashMap<>();

    /** What one tick did (tests read it). */
    enum Outcome { NOTHING, INSIDE, HEALED, BURST, LEFT_NO_BURST }

    private DoorSteadySpirit() {}

    // =========================
    // Every tick
    // =========================

    @SubscribeEvent
    public static void onDoorSteadyTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer p && (DoorHidden.isHidden(p) || INSIDE_SINCE.containsKey(p.getUUID())))
            step(p, DoorHidden.isHidden(p), p.level().getGameTime());
    }

    /** One tick of a player, given whether they walk the Spirit World now (the tick calls it; tests may too). */
    static Outcome step(ServerPlayer p, boolean hidden, long now) {
        UUID id = p.getUUID();
        if (hidden) {
            Long since = INSIDE_SINCE.putIfAbsent(id, now);
            long in = since == null ? 0 : now - since;
            if (in > 0 && in % HEAL_EVERY == 0 && canHeal(p)) {
                p.heal(HEAL_AMOUNT);
                healFx(p);
                return Outcome.HEALED;
            }
            return Outcome.INSIDE;
        }
        Long since = INSIDE_SINCE.remove(id);
        if (since == null) return Outcome.NOTHING;
        if (!p.isAlive() || p.isSpectator() || !DoorPantsStats.wearing(p) || DoorPantsStats.swapping(p)
                || now - since < MIN_INSIDE) return Outcome.LEFT_NO_BURST;
        Long last = LAST_BURST.get(id);
        if (last != null && now >= last && now - last < BURST_COOLDOWN) return Outcome.LEFT_NO_BURST;
        LAST_BURST.put(id, now);
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, BURST_TICKS, BURST_AMPLIFIER, false, true, true));
        burstFx(p);
        return Outcome.BURST;
    }

    private static boolean canHeal(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && DoorPantsStats.wearing(p) && !DoorPantsStats.swapping(p)
                && p.getHealth() < p.getMaxHealth();
    }

    /** Tests: forget a player's time inside and last burst. */
    static void reset(ServerPlayer p) {
        INSIDE_SINCE.remove(p.getUUID());
        LAST_BURST.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void onDoorSteadyLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        INSIDE_SINCE.remove(event.getEntity().getUUID());       // no burst for leaving the game
    }

    @SubscribeEvent
    public static void onDoorSteadyRespawn(PlayerEvent.PlayerRespawnEvent event) {
        INSIDE_SINCE.remove(event.getEntity().getUUID());       // pulled out by dying: no burst
    }

    // =========================
    // The look
    // =========================

    /** A few pale motes rise through them: only they see it (they are in the Spirit World). */
    private static void healFx(ServerPlayer p) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 4; i++) {
            Vec3 at = p.position().add((r.nextDouble() - .5) * .8, .2 + r.nextDouble() * p.getBbHeight() * .8, (r.nextDouble() - .5) * .8);
            ParticleShapes.spawnFor(p, i == 0 ? TWINKLE : MOTE, at, new Vec3(0, .03, 0));
        }
    }

    /** Out of the Spirit World: a door of starlight shuts behind them and a ring of light settles on them. */
    private static void burstFx(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel sl)) return;
        float yaw = p.getYRot();
        double angle = Math.toRadians(yaw);
        Vec3 behind = p.position().subtract(new Vec3(-Math.sin(angle), 0, Math.cos(angle)).scale(0.7));

        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(0xFFFFE6B0).scale(1.3f).lifetime(18).fade(0, 8)
                .key(0, ModelFx.pose().scale(1f).alpha(1f))
                .key(16, ModelFx.pose().scale(0.6f).alpha(0f), Ease.IN);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(1.3f).lifetime(18).fade(0, 8)
                .key(0, ModelFx.pose().yaw(-100f).alpha(1f))
                .key(6, ModelFx.pose().yaw(0f), Ease.IN)              // swings shut behind them
                .key(16, ModelFx.pose().scale(0.6f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, frame, behind, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, behind, yaw, 0f, 0f);

        ModelFx ring = KeyOfStarsFx.STAR_GATE.color(0xB09DB4FF).scale(2.2f).lifetime(20).fade(0, 10).spin(-5f)
                .key(0, ModelFx.pose().scale(1.4f).alpha(0f))
                .key(8, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT)
                .key(20, ModelFx.pose().scale(0.5f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, ring, p.position().add(0, 0.05, 0), yaw, 0f, 0f);
        ParticleShapes.ring(sl, MOTE, p.position().add(0, 1.0, 0), 0.7, 14, -0.02);

        Spells.sound(sl, p.position(), ModSounds.STARS_CONCEALMENT_SHUT.get(), 0.8f, 1.15f);
        Spells.sound(sl, p.position(), ModSounds.STARS_DOOR_STEP.get(), 0.6f, 0.9f);
    }
}
