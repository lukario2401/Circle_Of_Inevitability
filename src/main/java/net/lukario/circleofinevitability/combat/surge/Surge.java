package net.lukario.circleofinevitability.combat.surge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CSurgePacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * A surge: sprint, and you go faster and faster up to a cap; past a point your feet leave the ground and you fly where
 * you look; past another, whatever you pass through is hurt; and your body dissolves into darkness (drawn by
 * client/surge/PlayerDissolve) until nothing of you is left to see. Let go of sprint and it all eases back the way it
 * came; stop (let go of forward, or slam into a wall) and it is over at once. It builds while the sprint key is
 * held (toggle sprint works too).
 *
 * Anything can grant one: add a source that says which Profile a player surges with right now (null: none).
 *
 *   Surge.addSource(player -> wearsMyBoots(player) ? MY_SURGE : null);
 *   static final Surge.Profile MY_SURGE = Surge.profile()
 *           .ramp(80, 40)                 // 4 s of sprinting to the cap, 2 s to ease back down
 *           .walk(1f)                     // on foot first: up to +100% speed
 *           .flight(.35f, .6f, 1.1f)      // flies from 35% on, .6 .. 1.1 blocks a tick (12 .. 22 blocks/s) at its limit
 *           .hits(.25f, 10f, 20f, 10)     // from 25% on, 5 .. 10 hearts to whatever it passes, once per 0.5 s each
 *           .limit(.75f);                 // goes only 3/4 of the way (never all darkness)
 *
 * Runs on the server (it decides, from the sprint/forward keys the client reports); CSurgePacket tells the surging
 * player's client how to fly (client/surge/LookFlight) and everyone around how dissolved they look.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Surge {

    /**
     * How one surge behaves. Build with Surge.profile(); every setter returns a new copy. Levels are 0..1 of the way
     * to the whole surge: 'limit' is as far as this one goes (below 1: it never dissolves all the way, and its
     * speed and damage stop short of the top too).
     */
    public record Profile(SpeedRamp ramp, float limit, float walkBoost, float flyFrom, float flySpeed, float topSpeed,
                          float hitFrom, float minHit, float maxHit, int hitCooldown, int style) {
        /** Ticks of sprinting from nothing to the whole surge, and of easing off from the whole surge to nothing. */
        public Profile ramp(int riseTicks, int fallTicks) { return new Profile(new SpeedRamp(riseTicks, fallTicks), limit, walkBoost, flyFrom, flySpeed, topSpeed, hitFrom, minHit, maxHit, hitCooldown, style); }
        /** As far as it goes, 0..1 (1: the whole way, nothing of the player left to see). */
        public Profile limit(float limit) { return new Profile(ramp, Math.clamp(limit, 0f, 1f), walkBoost, flyFrom, flySpeed, topSpeed, hitFrom, minHit, maxHit, hitCooldown, style); }
        /** On foot, before flying: up to +boost speed (1 = double). */
        public Profile walk(float boost) { return new Profile(ramp, limit, boost, flyFrom, flySpeed, topSpeed, hitFrom, minHit, maxHit, hitCooldown, style); }
        /** Flies from level 'from' on (above 1: never), at 'speed' blocks a tick there .. 'top' at its limit. */
        public Profile flight(float from, float speed, float top) { return new Profile(ramp, limit, walkBoost, from, speed, top, hitFrom, minHit, maxHit, hitCooldown, style); }
        /** From level 'from' on, 'min' there .. 'max' at its limit damage to what it passes through, each at most once per 'cooldown' ticks. */
        public Profile hits(float from, float min, float max, int cooldown) { return new Profile(ramp, limit, walkBoost, flyFrom, flySpeed, topSpeed, from, min, max, cooldown, style); }
        /** How the dissolving looks (client/surge/PlayerDissolve.Style ordinal: 0 darkness). */
        public Profile style(int style) { return new Profile(ramp, limit, walkBoost, flyFrom, flySpeed, topSpeed, hitFrom, minHit, maxHit, hitCooldown, style); }

        /** Blocks a tick at 'level' while flying (0: not flying). */
        public float speedAt(float level) {
            return flies(level) ? SpeedRamp.lerp(flySpeed, topSpeed, SpeedRamp.span(level, flyFrom, limit)) : 0;
        }

        public boolean flies(float level) { return level > 0 && level >= flyFrom; }

        public float damageAt(float level) {
            return level < hitFrom ? 0 : SpeedRamp.lerp(minHit, maxHit, SpeedRamp.span(level, hitFrom, limit));
        }

        /** One tick of sprinting: closer to the limit. */
        public float rise(float level) { return Math.min(limit, ramp.rise(level)); }
    }

    public static Profile profile() {
        return new Profile(new SpeedRamp(80, 40), 1f, 1f, .35f, .6f, 1.1f, .25f, 10f, 20f, 10, 0);
    }

    private static final List<Function<ServerPlayer, @Nullable Profile>> SOURCES = new ArrayList<>();

    /** From now on, 'source' may grant a surge: the Profile a player surges with right now, or null. */
    public static void addSource(Function<ServerPlayer, @Nullable Profile> source) {
        SOURCES.add(source);
    }

    private static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "surge_speed");
    private static final Identifier GRAVITY_ID = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "surge_gravity");
    /**
     * Moving less than STUCK_DISTANCE blocks over the last STUCK_TICKS ticks, a surge has hit a wall: it stops. Over
     * several ticks, because a client's moves can come in bursts (a slow or lagging game sends a few at once).
     */
    private static final double STUCK_DISTANCE = .5;
    private static final int STUCK_TICKS = 10;

    /** One player's surge. */
    static final class State {
        float level;
        Vec3 last;
        final Vec3[] trail = new Vec3[STUCK_TICKS];   // where they stood the last STUCK_TICKS ticks
        int ticks;                                      // ticks into this run
        float sent = -1;
        int sinceSent;
        boolean safeFall;            // flew this run: the landing does not hurt
        final PassThrough hits;

        State(Vec3 at, int hitCooldown) {
            this.last = at;
            this.hits = new PassThrough(hitCooldown);
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Surge() {}

    /** How far into its surge this player is, 0..1 (0: none). */
    public static float level(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.level;
    }

    /** The surge this player may have right now, or null (also when they cannot surge: riding, swimming, flying in creative...). */
    public static @Nullable Profile profileOf(ServerPlayer player) {
        if (player.isSpectator() || player.isPassenger() || player.isSleeping() || player.isDeadOrDying()
                || player.getAbilities().flying || player.isFallFlying() || player.isSwimming()) return null;
        for (Function<ServerPlayer, @Nullable Profile> source : SOURCES) {
            Profile profile = source.apply(player);
            if (profile != null) return profile;
        }
        return null;
    }

    @SubscribeEvent
    public static void onSurgePlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || SOURCES.isEmpty()) return;
        Input input = player.getLastClientInput();
        // Sprinting with the sprint key held builds it (the game keeps you sprinting after the key is let go: letting go
        // of it is how you ease off).
        tick(player, input.forward(), player.isSprinting() && input.sprint());
    }

    /** One tick of a player's surge, with their keys as given (public for tests). */
    public static void tick(ServerPlayer player, boolean forward, boolean sprinting) {
        Profile profile = profileOf(player);
        State state = STATES.get(player.getUUID());
        if (profile == null) {
            if (state != null) {
                if (state.level > 0) stop(player, state, null);
                if (!state.safeFall || player.onGround()) STATES.remove(player.getUUID());
            }
            return;
        }
        if (state == null) STATES.put(player.getUUID(), state = new State(player.position(), profile.hitCooldown()));

        Vec3 now = player.position();
        Vec3 from = state.last;
        state.last = now;
        Vec3 then = state.trail[state.ticks % STUCK_TICKS];
        state.trail[state.ticks % STUCK_TICKS] = now;
        float before = state.level;
        if (state.level > profile.limit()) state.level = profile.limit();   // the mode changed to a smaller one

        if (!forward) state.level = 0;                                         // stopped
        else if (sprinting) state.level = profile.rise(state.level);    // faster and faster
        else state.level = profile.ramp().fall(state.level);                   // easing off
        if (before > 0 && state.level > 0) {
            state.ticks++;
            boolean blocked = player.horizontalCollision || (profile.flies(before) && player.verticalCollision);   // as their game last reported
            if (blocked && state.ticks > STUCK_TICKS && then != null && now.distanceTo(then) < STUCK_DISTANCE) state.level = 0;   // into a wall
        } else {
            state.ticks = 0;
            java.util.Arrays.fill(state.trail, null);
        }

        if (state.level <= 0) {
            if (before > 0) stop(player, state, profile);
            if (player.onGround()) state.safeFall = false;
            sync(player, state, profile, false);
            return;
        }

        boolean flying = profile.flies(state.level);
        if (flying) state.safeFall = true;
        else if (player.onGround()) state.safeFall = false;
        if (flying && !profile.flies(before)) feel(player, SoundEvents.PHANTOM_FLAP, .7f, .5f, 30);
        else if (!flying && profile.flies(before)) feel(player, SoundEvents.SOUL_ESCAPE.value(), .6f, .7f, 10);

        // On foot: faster with the surge (whole by the time it flies). Flying: no gravity (also keeps the server
        // from calling it hovering), the client steers.
        float walk = profile.walkBoost() * SpeedRamp.span(state.level, 0, Math.min(1f, profile.flyFrom()));
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, Math.round(walk * 20) / 20f);
        modifier(player, Attributes.GRAVITY, GRAVITY_ID, flying ? -1 : 0);
        if (state.safeFall) player.resetFallDistance();

        float damage = profile.damageAt(state.level);
        if (damage > 0 && player.level() instanceof ServerLevel level) {
            for (var victim : state.hits.sweep(player, from, now, damage, .3)) {
                level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY(0.5), victim.getZ(), 12, .3, .4, .3, .05);
                Spells.sound(level, victim.position(), SoundEvents.PHANTOM_BITE, .6f, .6f);
            }
        }
        sync(player, state, profile, false);
    }

    /** Everything the surge gave goes, at once. */
    private static void stop(ServerPlayer player, State state, @Nullable Profile profile) {
        float was = state.level;
        state.level = 0;
        state.ticks = 0;
        java.util.Arrays.fill(state.trail, null);
        state.hits.clear();
        modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0);
        modifier(player, Attributes.GRAVITY, GRAVITY_ID, 0);
        if (was > .2f && player.level() instanceof ServerLevel level) {
            // the darkness falls off them in one breath
            level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(1), player.getZ(), (int) (10 + 40 * was), .4, .7, .4, .04);
            Spells.sound(level, player.position(), SoundEvents.SOUL_ESCAPE.value(), .8f, .5f);
        }
        sync(player, state, profile, true);
    }

    /** Tells the player and everyone watching them how far into the surge they are (when it changed, and now and then). */
    private static void sync(ServerPlayer player, State state, @Nullable Profile profile, boolean force) {
        state.sinceSent++;
        boolean changed = Math.abs(state.level - state.sent) >= .02f || (state.level == 0) != (state.sent == 0);
        if (!force && !changed && (state.level == 0 || state.sinceSent < 10)) return;
        state.sent = state.level;
        state.sinceSent = 0;
        float speed = profile == null ? 0 : profile.speedAt(state.level);
        int style = profile == null ? 0 : profile.style();
        PacketHandler.sendToTrackingAndSelf(new CSurgePacket(player.getId(), state.level, speed, style), player);
    }

    private static void feel(ServerPlayer player, SoundEvent sound, float volume, float pitch, int ink) {
        if (!(player.level() instanceof ServerLevel level)) return;
        Spells.sound(level, player.position(), sound, volume, pitch);
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(.5), player.getZ(), ink, .3, .3, .3, .03);
    }

    /** Puts (amount != 0) or takes off (0) a not-saved ADD_MULTIPLIED_TOTAL modifier, only when it changed. */
    private static void modifier(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier current = instance.getModifier(id);
        if (amount == 0) {
            if (current != null) instance.removeModifier(id);
            return;
        }
        if (current != null && current.amount() == amount) return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** A landing after a surge does not hurt. */
    @SubscribeEvent
    public static boolean onSurgeFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return false;
        State state = STATES.get(player.getUUID());
        if (state == null || !(state.safeFall || state.level > 0)) return false;
        state.safeFall = false;
        return true;
    }

    @SubscribeEvent
    public static void onSurgeLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        State state = STATES.remove(event.getEntity().getUUID());
        if (state != null && event.getEntity() instanceof ServerPlayer player) {
            modifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0);
            modifier(player, Attributes.GRAVITY, GRAVITY_ID, 0);
        }
    }
}
