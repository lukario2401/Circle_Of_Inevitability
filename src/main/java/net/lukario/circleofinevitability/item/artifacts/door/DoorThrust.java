package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Door Thrust, a passive of the unsealed Door's KEY form (door-unsealed/CONTRACT.md, part 2): every third key swing that
 * lands, a door of starlight opens right behind the target, the key comes through it, and the same blow lands a second
 * time from behind, shoving the target toward the bearer.
 *
 *   EVERY       3 landed swings (the count forgets after IDLE_RESET without a hit)
 *   GAP         at least 0.75 s between two thrusts, so the key's fast swings can't chain them
 *   DELAY       the door opens, and 0.3 s later the blow comes out of it
 *   SHARE       the second blow is the first blow's full strength before armor (crit included); half of it ignores
 *               armor like any key blow (DoorKeyStats), but it can't crit again and doesn't count toward the next thrust
 *
 * DoorKeyStats tells it when a key swing lands (landed). The blow misses (the door shuts on nothing) if the target has
 * died, left, been sealed away (DoorSeal), moved more than MISS_RANGE from the door, or if the bearer has left KEY form,
 * let go of the key, started swapping, died or gone. It is a Spells.strike, so it counts as the bearer's hit for
 * marionettes and wolves, and anything that blocks abilities (Concealment, the Spirit World) blocks it too.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorThrust {

    private DoorThrust() {}

    public static final int EVERY = 3;
    public static final int GAP = 15;
    public static final int IDLE_RESET = 80;
    public static final int DELAY = 6;
    public static final float SHARE = 1.0f;
    /** How far from the door the target may have moved when the blow comes out (blocks). */
    public static final double MISS_RANGE = 3.0;
    /** The shove toward the bearer: blocks per tick sideways, and up. */
    public static final double PUSH = 0.45, LIFT = 0.18;

    // colours (ARGB)
    private static final int DOOR_GOLD = 0xFFFFE6B0;
    private static final int STARLIGHT = 0xFF9DB4FF;

    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.13f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0f).friction(0.88f).glow().spin(8f).randomRotation();
    private static final ParticleFx GOLD_TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0f).friction(0.88f).glow().spin(-8f).randomRotation();
    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(20, 8).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(DOOR_GOLD).endColor(0x002A2A6E)
            .size(0.12f).endSize(0.07f).sizeRandom(0.3f)
            .lifetime(18, 6).gravity(-0.01f).friction(0.9f).glow().spin(4f).randomRotation();

    /** One bearer's count. */
    private record Count(int hits, long lastHit, long lastThrust) {}

    private static final Map<UUID, Count> COUNTS = new HashMap<>();
    /** Entities a Door Thrust blow is landing on right now (only during the strike itself). */
    private static final Set<UUID> THRUSTING = new HashSet<>();

    // ---------- the contract

    /** True while a Door Thrust blow is landing on this entity (DoorKeyStats: pierce it, don't crit or count it). */
    public static boolean isThrusting(LivingEntity entity) {
        return !THRUSTING.isEmpty() && entity != null && THRUSTING.contains(entity.getUUID());
    }

    /** Landed swings counted toward the next thrust (tests and the HUD). */
    public static int hits(ServerPlayer player) {
        Count count = COUNTS.get(player.getUUID());
        if (count == null) return 0;
        return player.level().getGameTime() - count.lastHit() > IDLE_RESET ? 0 : count.hits();
    }

    /**
     * A key swing landed on 'victim' with 'before' damage before armor (DoorKeyStats calls it). Every EVERY-th one opens
     * a door behind the target. Returns true if this swing opened one.
     */
    public static boolean landed(ServerPlayer player, LivingEntity victim, float before) {
        if (player == null || victim == null || !victim.isAlive() || before <= 0f) return false;
        if (!DoorKeyStats.active(player) || DoorHidden.isHidden(player)) return false;
        long now = player.level().getGameTime();
        Count was = COUNTS.get(player.getUUID());
        int hits = (was == null || now - was.lastHit() > IDLE_RESET ? 0 : was.hits()) + 1;
        long lastThrust = was == null ? Long.MIN_VALUE / 2 : was.lastThrust();
        if (hits >= EVERY && now - lastThrust >= GAP) {
            COUNTS.put(player.getUUID(), new Count(0, now, now));
            open(player, victim, before * SHARE);
            return true;
        }
        COUNTS.put(player.getUUID(), new Count(Math.min(hits, EVERY), now, lastThrust));
        return false;
    }

    // ---------- the door

    /** The way from the bearer through the target, flat (the door stands on the far side of it). */
    static Vec3 through(ServerPlayer player, LivingEntity victim) {
        Vec3 d = new Vec3(victim.getX() - player.getX(), 0, victim.getZ() - player.getZ());
        if (d.lengthSqr() < 1.0E-4) {
            Vec3 look = player.getLookAngle();
            d = new Vec3(look.x, 0, look.z);
            if (d.lengthSqr() < 1.0E-4) d = new Vec3(0, 0, 1);
        }
        return d.normalize();
    }

    /** Where the door stands: right behind the target, on the far side from the bearer, at its feet. */
    static Vec3 doorAt(ServerPlayer player, LivingEntity victim) {
        return victim.position().add(through(player, victim).scale(victim.getBbWidth() / 2.0 + 0.7));
    }

    /** The yaw whose "ahead" points along 'dir' (DoorTeleportFx.ahead: -sin, 0, cos). */
    static float yawOf(Vec3 dir) {
        return (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
    }

    /** Opens the door behind 'victim' and, DELAY ticks later, lands 'damage' out of it. */
    static void open(ServerPlayer player, LivingEntity victim, float damage) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        Vec3 dir = through(player, victim);
        Vec3 door = doorAt(player, victim);
        float facing = yawOf(dir.scale(-1));                                     // the door faces the target
        float size = Mth.clamp(victim.getBbHeight() / 1.8f * 1.1f, 0.8f, 3.0f);
        opening(sl, door, facing, size);
        Later.run(sl, DELAY, () -> {
            if (!strike(player, victim, damage, door)) fizzle(sl, door, size);
        });
    }

    /** The blow comes out of the door: returns false (and does nothing) if it has nothing to land on. */
    static boolean strike(ServerPlayer player, LivingEntity victim, float damage, Vec3 door) {
        if (player.isRemoved() || !player.isAlive() || victim.isRemoved() || !victim.isAlive()) return false;
        if (victim.level() != player.level() || !(victim.level() instanceof ServerLevel sl)) return false;
        if (!DoorKeyStats.active(player)) return false;               // swapped, let go, left KEY form
        if (DoorSeal.isSealed(victim) || DoorHidden.isHidden(player)) return false;
        if (victim.position().distanceTo(door) > MISS_RANGE + victim.getBbWidth()) return false;

        float health = victim.getHealth();
        THRUSTING.add(victim.getUUID());
        try {
            Spells.strike(player, victim, damage);
        } finally {
            THRUSTING.remove(victim.getUUID());
        }
        if (victim.isAlive()) Spells.push(victim, door, PUSH, LIFT);              // shoved out of the door, toward you
        landing(sl, player, victim, door, victim.getHealth() < health || !victim.isAlive());
        return true;
    }

    // ---------- looks and sounds

    /** A small gold-edged door of starlight swings open behind the target, the key glinting in its gap. */
    private static void opening(ServerLevel sl, Vec3 door, float yaw, float size) {
        int shut = DELAY + 5;
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(DOOR_GOLD).scale(size).lifetime(shut + 6).fade(2, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(4, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK)
                .key(shut + 2, ModelFx.pose().scale(1f).alpha(1f))
                .key(shut + 6, ModelFx.pose().scale(0.3f).alpha(0f), Ease.IN);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).lifetime(shut + 6).fade(2, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(4, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(DELAY - 1, ModelFx.pose().yaw(-100f), Ease.OUT)                 // flung open as the key comes through
                .key(shut, ModelFx.pose().yaw(-100f))
                .key(shut + 4, ModelFx.pose().yaw(0f), Ease.IN);                    // and slammed behind it
        ParticleShapes.model(sl, frame, door, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, door, yaw, 0f, 0f);

        Vec3 middle = door.add(0, 0.9 * size, 0);
        Vec3 ahead = DoorTeleportFx.ahead(yaw);
        ModelFx key = KeyOfStarsFx.STAR_KEY.color(0xFFFFE7A8).scale(0.42f * size).lifetime(DELAY + 6).fade(2, 4)
                .key(0, ModelFx.pose().pitch(90f).forward(-0.5f).alpha(0f))
                .key(DELAY - 1, ModelFx.pose().pitch(90f).forward(-0.2f).alpha(1f), Ease.OUT)
                .key(DELAY + 1, ModelFx.pose().pitch(90f).forward(0.9f).roll(90f), Ease.IN)  // thrust and turn
                .key(DELAY + 6, ModelFx.pose().pitch(90f).forward(0.9f).roll(90f).alpha(0f));
        ParticleShapes.model(sl, key, middle, yaw, 0f, 0f);

        ParticleShapes.burst(sl, DOOR_SPARK, middle, 6, 0.02, 0.07);
        for (int i = 0; i < 6; i++)
            ParticleShapes.burst(sl, i % 2 == 0 ? GOLD_TWINKLE : TWINKLE, middle.add(jitter(0.35 * size)), 1, 0.01, 0.04);
        Spells.sound(sl, door, ModSounds.STARS_KEY_TURN.get(), 0.7f, wobble(1.25f));
        Later.run(sl, 2, () -> Spells.sound(sl, door, ModSounds.STARS_DOOR_OPEN.get(), 0.9f, wobble(1.15f)));
        // stars drawn in from beyond the door, so it is clear the blow comes from the far side
        ParticleShapes.line(sl, MOTE, middle.subtract(ahead.scale(1.2 * size)), middle, 4);
    }

    /** The blow lands from behind: a streak of starlight out of the door, sparks, and a heavy hit. */
    private static void landing(ServerLevel sl, ServerPlayer player, LivingEntity victim, Vec3 door, boolean hurt) {
        Vec3 hit = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
        Vec3 from = door.add(0, victim.getBbHeight() * 0.55, 0);
        ParticleShapes.line(sl, MOTE, from, hit, 6);
        ParticleShapes.line(sl, ParticleTypes.ENCHANTED_HIT, from, hit, 3);
        for (int i = 0; i < 10; i++) ParticleShapes.burst(sl, i % 3 == 0 ? GOLD_TWINKLE : TWINKLE, hit, 1, 0.08, 0.2);
        sl.sendParticles(ParticleTypes.CRIT, hit.x, hit.y, hit.z, hurt ? 12 : 4, 0.25, 0.3, 0.25, 0.3);
        Spells.sound(sl, hit, hurt ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_NODAMAGE, 1f, wobble(0.85f));
        Spells.sound(sl, door, ModSounds.STARS_DOOR_STEP.get(), 0.8f, wobble(1.3f));
        Later.run(sl, 5, () -> Spells.sound(sl, door, SoundEvents.WOODEN_DOOR_CLOSE, 0.45f, wobble(1.5f)));
    }

    /** Nothing to land on: the door shuts on empty air. */
    private static void fizzle(ServerLevel sl, Vec3 door, float size) {
        Vec3 middle = door.add(0, 0.9 * size, 0);
        ParticleShapes.burst(sl, MOTE, middle, 8, 0.01, 0.05);
        Spells.sound(sl, door, SoundEvents.WOODEN_DOOR_CLOSE, 0.5f, wobble(1.7f));
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }

    private static Vec3 jitter(double size) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return new Vec3((r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size);
    }

    // ---------- cleanup

    @SubscribeEvent
    public static void onDoorThrustLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COUNTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDoorThrustClone(PlayerEvent.Clone event) {
        COUNTS.remove(event.getEntity().getUUID());                                // a death starts the count over
    }

    /** For a test: forget every count. */
    static void forgetAll() {
        COUNTS.clear();
    }
}
