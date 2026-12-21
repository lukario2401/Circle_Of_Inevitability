package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.NoPush;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * White mist: a Chaos Mist bearer's body comes apart into pale fog for a while (system 8 of
 * /mnt/project-files/chaos-mist/CONTRACT.md). WhiteMist (the low-health escape) and the Vortex (part 6) both use it.
 *
 * While someone is mist:
 *  - nothing hurts them (only the void and /kill still reach them), no knockback moves them, shots pass through them;
 *  - no mob can pick them as a target and no ability can choose them (Spells.addUnchoosableCheck); mobs hunting them
 *    lose them the moment they turn to mist;
 *  - they pass through mobs and players and push nobody (status/NoPush, on both sides);
 *  - they drift fast (Speed II) and no fall hurts them while it lasts and a little after;
 *  - unless the form allows it (Options.canStrike), their swings do nothing: mist has no fists.
 * When it ends they reform (Options.reformAtEnd): where they look, if that is within the reform radius of where the mist
 * began and safe, else at the safest spot in that radius (SafeSpots.safest, furthest from their foes), else where they are.
 *
 *   MistForm.enter(player, 60, MistForm.Options.of("chaos_mist_white_mist").reformWithin(12));  // 3 s, reform within 12
 *   MistForm.enter(player, 400, MistForm.Options.of(MistForm.VORTEX).lookOnly());   // the Vortex: the look, no shelter
 *   MistForm.isMist(entity)                 // both sides (the client hears it from MistFormPacket): looks like mist
 *   MistForm.untouchable(entity)            // server: mist that shelters them (not a look-only form)
 *   MistForm.source(player)  ticksLeft(player)  origin(player)  has(player, source)
 *   MistForm.end(player, source)            // ends that one form only (the Vortex's mist when its web ends)
 *   MistForm.blink(player, spot)            // move a mist body at once (the Vortex's R inside its web)
 *   MistForm.leave(player)                  // ends it now (reforms if the form says so)
 *   MistForm.addListener(listener)          // once: told on every start, every second and every end
 *
 * A look-only form (Options.lookOnly: the Vortex, whose web keeps its own rules on what passes through) is mist to every
 * eye and passes through bodies, but shelters nothing: blows, shots, targets and swings are the caller's business. A
 * sheltering form started during a look-only one goes on top and the look-only one waits under it (and the other way
 * round): when the top one ends, the one under it carries on if its time is not up. So white mist inside the Vortex
 * shelters for 3 s and leaves the Vortex's mist as it was.
 *
 * Hooks for the other parts: part 9 draws the mist (client: isMist and clientMist(); turn SERVER_PARTICLES off once its
 * own look is in), part 10 drains hunger (Listener.second, or poll isMist once a second). Not saved: nobody is left as
 * mist after a restart or a logout. It ends on death and on a change of dimension.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MistForm {

    /** Why a mist form ended. */
    public enum End { TIME, LEFT, DIED, LOGOUT, DIMENSION, REPLACED }

    /** The Vortex's mist form (part 6, look only). WhiteMist.SOURCE is the low-health escape. */
    public static final String VORTEX = "chaos_mist_vortex";

    /**
     * Plain white puffs and breeze sounds from the server while someone is mist, and as they go in, blink and reform.
     * Part 9 switches it off (ChaosMistFx.connect): its own white cloud, mist bursts and sounds take their place.
     */
    public static boolean SERVER_PARTICLES = true;
    /** How often (ticks) the mist reminds the clients, and how long each reminder lasts (it runs out by itself). */
    static final int SYNC_EVERY = 10, SYNC_TICKS = 15;
    /** No fall hurts them for this long after they reform. */
    static final int FALL_GRACE_AFTER = 40;

    /** How a mist form behaves. Make one with of(source) and the chained setters. */
    public static final class Options {
        final String source;
        double reformRadius = 0;
        boolean reformAtEnd = false;
        boolean canStrike = false;
        boolean shelters = true;
        int speedAmplifier = 1;

        private Options(String source) {
            this.source = source == null ? "" : source;
        }

        /** A mist form named 'source' (what isMist's callers and the listeners see; part 10 drains hunger by it). */
        public static Options of(String source) {
            return new Options(source);
        }

        /** Reform when it ends, within 'radius' blocks of where the mist began. */
        public Options reformWithin(double radius) {
            this.reformRadius = Math.max(0, radius);
            this.reformAtEnd = radius > 0;
            return this;
        }

        /** Their swings land as usual while they are mist (the Vortex). */
        public Options striking() {
            this.canStrike = true;
            return this;
        }

        /**
         * Only the look of mist (and passing through bodies): no shelter from blows, shots or targets, swings land, no
         * drift speed and no reform. The Vortex's mist: its web decides what passes through.
         */
        public Options lookOnly() {
            this.shelters = false;
            this.canStrike = true;
            this.speedAmplifier = -1;
            this.reformAtEnd = false;
            this.reformRadius = 0;
            return this;
        }

        /** The Speed level while it lasts (0 = Speed I, -1 = none). Default Speed II. */
        public Options speed(int amplifier) {
            this.speedAmplifier = amplifier;
            return this;
        }

        public String source() { return source; }
        public double reformRadius() { return reformRadius; }
        public boolean reformAtEnd() { return reformAtEnd; }
        public boolean canStrike() { return canStrike; }
        public boolean shelters() { return shelters; }
    }

    /** Hears mist forms begin, last and end (part 9's look, part 10's hunger, sounds of your own). */
    public interface Listener {
        /** 'player' turned to mist for 'ticks' as 'source'. */
        default void entered(ServerPlayer player, String source, int ticks) {}

        /** Once a second while 'player' is mist as 'source'. */
        default void second(ServerPlayer player, String source) {}

        /** 'player''s mist as 'source' ended ('why'); they now stand at 'at' (where they reformed, or where they were). */
        default void left(ServerPlayer player, String source, End why, Vec3 at) {}
    }

    private static final class State {
        final Options options;
        final Vec3 origin;
        final long started;
        long until;
        /** A form of the other kind waiting under this one (a look-only one under a sheltering one), or null. */
        @Nullable State under;

        State(Options options, Vec3 origin, long started, long until) {
            this.options = options;
            this.origin = origin;
            this.started = started;
            this.until = until;
        }
    }

    private static final Map<UUID, State> MIST = new HashMap<>();
    /** Client side: entity id -> when (System millis) the last reminder runs out. */
    private static final Map<Integer, Long> CLIENT_MIST = new ConcurrentHashMap<>();
    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    static {
        NoPush.addRule(MistForm::isMist);
        Spells.addUnchoosableCheck((chooser, target) -> untouchable(target));
    }

    private MistForm() {}

    // =========================
    // API
    // =========================

    /**
     * Turns 'player' into mist for 'ticks' with these options. False when it could not (not alive, no time, client).
     *
     *  - Already mist with a form of the same kind (both sheltering, or both look-only): the new form replaces the old
     *    one (the old one's listeners hear End.REPLACED if its source differs; nobody reforms in between), the time is
     *    the longer of the two and the reform centre stays where the mist first began.
     *  - Already mist with a form of the other kind: the sheltering one is on top and the look-only one waits under it
     *    (see the class comment); both keep their own time.
     */
    public static boolean enter(ServerPlayer player, int ticks, Options options) {
        if (player == null || ticks <= 0 || options == null || !player.isAlive() || !(player.level() instanceof ServerLevel sl)) return false;
        long now = sl.getGameTime();
        State old = MIST.get(player.getUUID());
        State fresh = new State(options, player.position(), now, now + ticks);

        if (old != null && old.options.shelters != options.shelters) {
            if (options.shelters) {                                        // shelter on top, the look waits under it
                fresh.under = old;
                old.under = null;
                MIST.put(player.getUUID(), fresh);
                begin(player, sl, fresh);
            } else {                                                       // the look waits under the shelter
                State waiting = old.under;
                if (waiting != null && waiting.options.source.equals(options.source)) fresh.until = Math.max(fresh.until, waiting.until);
                old.under = fresh;
            }
            for (Listener l : LISTENERS) l.entered(player, options.source, ticks);
            return true;
        }

        boolean sameSource = old != null && old.options.source.equals(options.source);
        if (old != null) {
            fresh = new State(options, old.origin, now, Math.max(now + ticks, old.until));
            fresh.under = old.under;
            if (!sameSource)
                for (Listener l : LISTENERS) l.left(player, old.options.source, End.REPLACED, player.position());
        }
        MIST.put(player.getUUID(), fresh);
        begin(player, sl, fresh);
        if (!sameSource)
            for (Listener l : LISTENERS) l.entered(player, options.source, (int) (fresh.until - now));
        return true;
    }

    /** What a form does as it goes on top: hunters lose them, the drift, the fall guard, the clients told, the look. */
    private static void begin(ServerPlayer player, ServerLevel sl, State state) {
        int left = (int) Math.max(1, state.until - sl.getGameTime());
        if (state.options.shelters) StandBack.lose(sl, player, 32);       // whoever hunted them loses them
        if (state.options.speedAmplifier >= 0)
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, left, state.options.speedAmplifier, false, false, false));
        FallGuard.protect(player, left + FALL_GRACE_AFTER);
        player.resetFallDistance();
        sync(player, Math.min(left, SYNC_TICKS));
        if (SERVER_PARTICLES) {
            puff(sl, player.position(), 30);
            Spells.sound(sl, player.position(), SoundEvents.BREEZE_IDLE_GROUND, .8f, 1.6f);
        }
    }

    /** True while 'entity' is mist. Works on the server and (for those it was told of) the client. */
    public static boolean isMist(@Nullable Entity entity) {
        if (!(entity instanceof Player player)) return false;
        if (player.level().isClientSide()) {
            Long until = CLIENT_MIST.get(player.getId());
            if (until == null) return false;
            if (System.currentTimeMillis() > until) {
                CLIENT_MIST.remove(player.getId());
                return false;
            }
            return true;
        }
        State state = MIST.get(player.getUUID());
        return state != null && state.until > player.level().getGameTime();
    }

    /** True while 'entity' is mist that shelters them (not a look-only form): nothing touches them. Server. */
    public static boolean untouchable(@Nullable Entity entity) {
        if (entity == null || entity.level().isClientSide() || !isMist(entity)) return false;
        State state = MIST.get(entity.getUUID());
        return state != null && state.options.shelters;
    }

    /** True while 'entity' is mist as 'source', on top or waiting under another form. Server. */
    public static boolean has(@Nullable Entity entity, String source) {
        if (entity == null || source == null || !isMist(entity)) return false;
        State state = MIST.get(entity.getUUID());
        long now = entity.level().getGameTime();
        for (State one = state; one != null; one = one.under)
            if (one.options.source.equals(source) && one.until > now) return true;
        return false;
    }

    /**
     * Ends the form named 'source' only: on top it leaves (End.LEFT, the one under it carries on); waiting under another
     * it is dropped quietly (its listeners hear End.LEFT). False when they have no such form.
     */
    public static boolean end(ServerPlayer player, String source) {
        State state = MIST.get(player.getUUID());
        if (state == null || source == null) return false;
        if (state.options.source.equals(source)) {
            leave(player, End.LEFT);
            return true;
        }
        if (state.under != null && state.under.options.source.equals(source)) {
            state.under = null;
            for (Listener l : LISTENERS) l.left(player, source, End.LEFT, player.position());
            return true;
        }
        return false;
    }

    /** What made them mist ("chaos_mist_white_mist", "chaos_mist_vortex", ...), or "" when they are not. Server. */
    public static String source(@Nullable Entity entity) {
        State state = entity == null ? null : MIST.get(entity.getUUID());
        return state == null || !isMist(entity) ? "" : state.options.source;
    }

    /** Ticks of mist left (0 when not mist). Server. */
    public static int ticksLeft(@Nullable Entity entity) {
        State state = entity == null ? null : MIST.get(entity.getUUID());
        return state == null ? 0 : (int) Math.max(0, state.until - entity.level().getGameTime());
    }

    /** Where the mist began (the centre of the reform radius), or null when they are not mist. Server. */
    public static @Nullable Vec3 origin(@Nullable Entity entity) {
        State state = entity == null ? null : MIST.get(entity.getUUID());
        return state == null ? null : state.origin;
    }

    /** The options of their mist form now, or null. Server. */
    public static @Nullable Options options(@Nullable Entity entity) {
        State state = entity == null ? null : MIST.get(entity.getUUID());
        return state == null ? null : state.options;
    }

    /** More time as mist (or less, with a negative 'ticks'; at 0 left it ends next tick). False when not mist. */
    public static boolean extend(ServerPlayer player, int ticks) {
        State state = MIST.get(player.getUUID());
        if (state == null) return false;
        state.until = Math.max(player.level().getGameTime(), state.until + ticks);
        return true;
    }

    /**
     * Moves a mist body to 'spot' (feet) at once, through Teleport (a root or a Decree against passage still holds them).
     * The mist trails from where they were to where they went. False when they are not mist or could not go.
     */
    public static boolean blink(ServerPlayer player, Vec3 spot) {
        if (!isMist(player) || spot == null || !(player.level() instanceof ServerLevel sl)) return false;
        Vec3 from = player.position();
        if (!Teleport.of(player).fallGuard(FALL_GRACE_AFTER).go(sl, spot)) return false;
        if (SERVER_PARTICLES) {
            trail(sl, from, player.position());
            Spells.sound(sl, player.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), .5f, 1.8f);
        }
        return true;
    }

    /** Ends the mist now (End.LEFT); they reform if the form says so. Does nothing if they are not mist. */
    public static void leave(ServerPlayer player) {
        leave(player, End.LEFT);
    }

    /** Ends the mist now for 'why'. They reform (reformAtEnd) unless they died, logged out or changed dimension. */
    public static void leave(ServerPlayer player, End why) {
        State state = MIST.remove(player.getUUID());
        if (state == null) return;
        Vec3 at = player.position();
        boolean alive = why != End.DIED && why != End.LOGOUT && why != End.DIMENSION && player.isAlive();
        if (alive && state.options.reformAtEnd && player.level() instanceof ServerLevel sl) {
            Vec3 spot = reformSpot(player, sl, state.origin, state.options.reformRadius);
            if (spot != null && spot.distanceToSqr(at) > .25 && StandBack.place(player, spot)) {
                if (SERVER_PARTICLES) trail(sl, at, player.position());
                at = player.position();
            }
        }
        if (alive) {
            MobEffectInstance speed = player.getEffect(MobEffects.SPEED);              // only the mist's own drift
            if (speed != null && !speed.isVisible() && speed.getAmplifier() == state.options.speedAmplifier)
                player.removeEffect(MobEffects.SPEED);
            FallGuard.protect(player, FALL_GRACE_AFTER);
            if (player.level() instanceof ServerLevel sl) {
                if (SERVER_PARTICLES) {
                    puff(sl, at, 24);
                    Spells.sound(sl, at, SoundEvents.BREEZE_LAND, .8f, 1.2f);
                }
            }
        }
        State under = state.under;
        boolean resumes = alive && under != null && under.until > player.level().getGameTime();
        sync(player, resumes ? (int) Math.min(SYNC_TICKS, under.until - player.level().getGameTime()) : 0);
        for (Listener l : LISTENERS) l.left(player, state.options.source, why, at);
        if (resumes) {
            MIST.put(player.getUUID(), under);                          // the form under it carries on
        } else if (under != null) {
            for (Listener l : LISTENERS) l.left(player, under.options.source, alive ? End.TIME : why, at);
        }
    }

    /**
     * Where a mist that began at 'origin' reforms, within 'radius' blocks of it: where the player looks, if that spot is
     * within the radius and a safe landing; else the safest landing in the radius (furthest from their foes within
     * twice the radius); else null (they stay where they are).
     */
    public static @Nullable Vec3 reformSpot(ServerPlayer player, ServerLevel sl, Vec3 origin, double radius) {
        if (radius <= 0) return null;
        Vec3 looked = Spells.blinkSpot(player, sl, radius);
        if (looked != null && flat(looked, origin) <= radius * radius && SafeSpots.landingSafe(sl, looked)
                && Math.abs(looked.y - origin.y) <= SafeSpots.SAFEST_HEIGHT) return looked;
        List<LivingEntity> foes = Spells.foesAround(player, sl, origin, radius * 2);
        return SafeSpots.safest(player, sl, origin, radius, foes);
    }

    /** Adds a listener (once, in a static block or a part's connect()). */
    public static void addListener(Listener listener) {
        if (listener != null) LISTENERS.add(listener);
    }

    // =========================
    // The client's side (MistFormPacket)
    // =========================

    static void clientSet(int entityId, int ticks) {
        if (ticks <= 0) CLIENT_MIST.remove(entityId);
        else CLIENT_MIST.put(entityId, System.currentTimeMillis() + ticks * 50L);
    }

    /** Client side: the ids of every body this game was told is mist (part 9 draws them). */
    public static java.util.Set<Integer> clientMist() {
        return CLIENT_MIST.keySet();
    }

    /** Client side: forget everything (left the world). */
    public static void clientClear() {
        CLIENT_MIST.clear();
    }

    // =========================
    // Ticking
    // =========================

    @SubscribeEvent
    public static void onMistFormPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer player && MIST.containsKey(player.getUUID())) tick(player);
    }

    /** One tick of a mist body (the tick event calls it; tests may too). */
    static void tick(ServerPlayer player) {
        State state = MIST.get(player.getUUID());
        if (state == null || !(player.level() instanceof ServerLevel sl)) return;
        long now = sl.getGameTime();
        if (now >= state.until) {
            leave(player, End.TIME);
            return;
        }
        if (state.under != null && now >= state.under.until) {               // the form waiting under it ran out
            String gone = state.under.options.source;
            state.under = null;
            for (Listener l : LISTENERS) l.left(player, gone, End.TIME, player.position());
        }
        player.resetFallDistance();
        if (state.options.shelters && player.isOnFire()) player.clearFire();   // fire finds nothing to burn
        if (SERVER_PARTICLES && now % 2 == 0) puff(sl, player.position(), 4);
        if (now % SYNC_EVERY == 0) sync(player, (int) Math.min(SYNC_TICKS, state.until - now));
        if ((now - state.started) % 20 == 19)
            for (Listener l : LISTENERS) l.second(player, state.options.source);
    }

    private static void sync(ServerPlayer player, int ticks) {
        PacketHandler.sendToTrackingAndSelf(new MistFormPacket(player.getId(), ticks), player);
    }

    private static double flat(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static void puff(ServerLevel sl, Vec3 at, int count) {
        sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .9, at.z, count, .35, .6, .35, .01);
        sl.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + .9, at.z, count, .5, .7, .5, .02);
    }

    private static void trail(ServerLevel sl, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int n = (int) Math.min(40, Math.max(2, step.length() * 2));
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(step.scale(i / (double) n));
            sl.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .9, at.z, 1, .15, .3, .15, .005);
        }
    }

    // =========================
    // Nothing touches mist
    // =========================

    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onMistFormAttacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !untouchable(victim)) return false;
        return !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY);     // the void and /kill still reach
    }

    @SubscribeEvent
    public static boolean onMistFormKnockback(LivingKnockBackEvent event) {
        return !event.getEntity().level().isClientSide() && untouchable(event.getEntity());
    }

    @SubscribeEvent
    public static boolean onMistFormTargeted(LivingChangeTargetEvent event) {
        return !event.getEntity().level().isClientSide() && untouchable(event.getNewTarget());
    }

    @SubscribeEvent
    public static void onMistFormShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (untouchable(hit.getEntity())) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /** Mist has no fists, unless the form allows striking (the Vortex). */
    @SubscribeEvent
    public static boolean onMistFormSwing(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide() || !isMist(event.getEntity())) return false;
        Options options = options(event.getEntity());
        return options != null && !options.canStrike;
    }

    // =========================
    // Ends
    // =========================

    @SubscribeEvent
    public static void onMistFormDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, End.DIED);
    }

    @SubscribeEvent
    public static void onMistFormLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, End.LOGOUT);
    }

    @SubscribeEvent
    public static void onMistFormChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) leave(player, End.DIMENSION);
    }

    /** Someone new comes into view of a mist body: tell their game at once. */
    @SubscribeEvent
    public static void onMistFormStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer viewer) || !(event.getTarget() instanceof ServerPlayer mist)
                || !isMist(mist)) return;
        PacketHandler.sendToPlayer(new MistFormPacket(mist.getId(), Math.min(SYNC_TICKS, ticksLeft(mist))), viewer);
    }
}
