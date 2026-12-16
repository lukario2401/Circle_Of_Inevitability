package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.door.DoorDebuffs.Debuff;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import org.jspecify.annotations.Nullable;
import java.util.concurrent.ThreadLocalRandom;

/**
 * How the unsealed Door's debuffs look and sound. Only shows things: DoorDebuffs does the work.
 *
 * A debuff is a Door opening a little way into someone: a Key of Stars turns over their head and a door sigil in the
 * debuff's own colour flashes and shuts, with a few motes of that colour round them. Some have a touch of their own:
 * Blindness shuts a small door before their eyes, Levitation opens a star gate under their feet, Glowing leaves a
 * starlit mark on them, Wither lets in dark motes. Lost Footing is two small Doors: one swings open at their feet and
 * a line of stars runs to the second, a few blocks off, which they tumble out of.
 *
 * Every display takes 'seen' (false while the bearer walks the Spirit World): then only the bearer sees and hears it.
 * Kept small and quick on purpose: in key form it can come every couple of seconds.
 *
 *   debuffed(sl, victim, debuff, seen, bearer)
 *   footingLost(sl, victim, from, way, seen, bearer)    the Door opens under them
 *   footingFound(sl, victim, at, way, seen, bearer)     they tumble out of the other
 */
public final class DoorDebuffsFx {

    private DoorDebuffsFx() {}

    static final int DOOR_GOLD = 0xFFFFE6B0;
    static final int STARLIGHT = 0xFF9DB4FF;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.07f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(18, 8).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.1f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0f).friction(0.9f).glow().spin(8f).randomRotation();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFFFE6B0).endColor(0x002A2A6E)
            .size(0.1f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(18, 6).gravity(-0.01f).friction(0.9f).glow().spin(4f).randomRotation();
    private static final ParticleFx TRAIL = ParticleFx.of("fx/star4")
            .color(0xFFFFE7A8).endColor(0x009DB4FF)
            .size(0.08f).endSize(0.01f).sizeRandom(0.3f)
            .lifetime(14, 6).gravity(0f).friction(0.85f).glow().randomRotation();
    private static final ParticleFx DARK = ParticleFx.of("fx/glow")
            .color(0xFF2A2030).endColor(0x00000000)
            .size(0.09f).endSize(0.03f).sizeRandom(0.4f)
            .lifetime(22, 8).gravity(0.01f).friction(0.9f);

    // =========================
    // A debuff lands
    // =========================

    public static void debuffed(ServerLevel sl, LivingEntity victim, Debuff debuff, boolean seen, @Nullable ServerPlayer bearer) {
        if (victim == null) return;
        float yaw = victim.getYRot();
        Vec3 head = victim.position().add(0, victim.getBbHeight() + 0.45, 0);
        Vec3 middle = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
        int color = debuff.color;
        ParticleFx tinted = MOTE.color(color).endColor(color & 0x00FFFFFF);

        ModelFx key = KeyOfStarsFx.STAR_KEY.color(0xFFFFE7A8).scale(0.3f).lifetime(12).fade(2, 4)
                .key(0, ModelFx.pose().pitch(90f).alpha(0f))
                .key(3, ModelFx.pose().pitch(90f).alpha(1f), Ease.OUT)
                .key(8, ModelFx.pose().pitch(90f).roll(90f), Ease.IN_OUT);
        ModelFx sigil = KeyOfStarsFx.DOOR_SIGIL.color(color | 0xFF000000).scale(0.9f).lifetime(16).fade(0, 8)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(4, ModelFx.pose().scale(1.1f).alpha(1f), Ease.OUT_BACK)
                .key(16, ModelFx.pose().scale(0.6f).alpha(0f), Ease.IN);

        if (seen) {
            ParticleShapes.model(sl, key, head, yaw, 0f, 0f);
            ParticleShapes.model(sl, sigil, middle, yaw, 0f, 0f);
            ParticleShapes.burst(sl, tinted, middle, 8, 0.03, 0.08);
            ParticleShapes.burst(sl, DOOR_SPARK, middle, 3, 0.02, 0.06);
            touch(sl, victim, debuff, yaw, head, middle, null);
            sound(sl, middle, ModSounds.STARS_KEY_TURN, 0.5f, wobble(1.5f));
            accent(sl, null, middle, debuff);
        } else if (bearer != null) {
            ParticleShapes.modelFor(bearer, key, head, yaw, 0f, 0f);
            ParticleShapes.modelFor(bearer, sigil, middle, yaw, 0f, 0f);
            for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(bearer, tinted, middle.add(jitter(0.4)), jitter(0.04));
            touch(sl, victim, debuff, yaw, head, middle, bearer);
            soundFor(bearer, middle, ModSounds.STARS_KEY_TURN, 0.4f, wobble(1.5f));
            accent(sl, bearer, middle, debuff);
        }
    }

    /** Each debuff's own small touch ('only' set: only that player sees it). */
    private static void touch(ServerLevel sl, LivingEntity victim, Debuff debuff, float yaw, Vec3 head, Vec3 middle,
                              @Nullable ServerPlayer only) {
        switch (debuff) {
            case BLINDNESS -> {
                Vec3 eyes = victim.getEyePosition().add(DoorTeleportFx.ahead(yaw).scale(victim.getBbWidth() * 0.5 + 0.25));
                ModelFx shut = KeyOfStarsFx.CLOSED_DOOR.color(0xE0303040).scale(0.45f).lifetime(20).fade(2, 8)
                        .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                        .key(5, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
                show(sl, only, shut, eyes.subtract(0, 0.3, 0), yaw);
            }
            case LEVITATION -> {
                ModelFx gate = KeyOfStarsFx.STAR_GATE.color(0xC0CEFFFF).scale(1.6f).lifetime(20).fade(0, 10).spin(9f)
                        .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                        .key(6, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
                show(sl, only, gate, victim.position().add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f);
                for (int i = 0; i < 6; i++) spawn(sl, only, TWINKLE, victim.position().add(jitter(0.5).x, 0.1, jitter(0.5).z), new Vec3(0, 0.12, 0));
            }
            case GLOWING -> {
                ModelFx mark = KeyOfStarsFx.STARLIT_MARK.color(0xFFFFE6B0).scale(0.6f).lifetime(24).fade(2, 12)
                        .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                        .key(5, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
                show(sl, only, mark, head.add(0, 0.25, 0), yaw);
            }
            case WITHER -> {
                for (int i = 0; i < 8; i++) spawn(sl, only, DARK, middle.add(jitter(0.5)), jitter(0.02));
            }
            case SLOWNESS, MINING_FATIGUE -> {
                ModelFx ring = KeyOfStarsFx.SEAL_RING.color(debuff.color & 0x00FFFFFF | 0xB0000000).scale(1.4f).lifetime(18).fade(0, 8)
                        .key(0, ModelFx.pose().scale(1.4f).alpha(0f))
                        .key(8, ModelFx.pose().scale(0.8f).alpha(1f), Ease.OUT);
                show(sl, only, ring, victim.position().add(0, 0.05, 0), yaw);
            }
            default -> { }
        }
    }

    private static void accent(ServerLevel sl, @Nullable ServerPlayer only, Vec3 at, Debuff debuff) {
        switch (debuff) {
            case BLINDNESS -> play(sl, only, at, ModSounds.STARS_CONCEALMENT_SHUT, 0.45f, wobble(1.4f));
            case LEVITATION -> play(sl, only, at, ModSounds.STARS_GALE, 0.35f, wobble(1.6f));
            case WITHER -> play(sl, only, at, ModSounds.STARS_LAYER_TEAR, 0.3f, wobble(0.7f));
            case GLOWING -> play(sl, only, at, ModSounds.STARS_STARLIT, 0.45f, wobble(1.2f));
            case SLOWNESS, MINING_FATIGUE -> play(sl, only, at, ModSounds.STARS_STARLIGHT_SEAL, 0.3f, wobble(1.5f));
            default -> { }
        }
    }

    // =========================
    // Lost Footing
    // =========================

    /** A small Door opens at their feet, facing the way they are thrown, and a line of stars runs to where they land. */
    public static void footingLost(ServerLevel sl, LivingEntity victim, Vec3 from, Vec3 way, boolean seen, @Nullable ServerPlayer bearer) {
        ServerPlayer only = seen ? null : bearer;
        if (!seen && bearer == null) return;
        float yaw = yawOf(way);
        float size = Math.max(0.6f, Math.min(1.1f, victim.getBbHeight() * 0.5f));
        smallDoor(sl, only, from, yaw, size, 14);
        Vec3 middle = from.add(0, victim.getBbHeight() * 0.5, 0);
        ModelFx sigil = KeyOfStarsFx.DOOR_SIGIL.color(DOOR_GOLD).scale(size * 1.2f).lifetime(10).fade(0, 5)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(3, ModelFx.pose().scale(1.1f).alpha(1f), Ease.OUT_BACK);
        show(sl, only, sigil, middle, yaw);
        for (int i = 0; i < 8; i++) spawn(sl, only, DOOR_SPARK, middle.add(jitter(0.4)), jitter(0.05));
        Vec3 to = from.add(way).add(0, victim.getBbHeight() * 0.5, 0);
        double length = middle.distanceTo(to);
        int steps = Math.max(4, (int) (length * 3));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = middle.lerp(to, i / (double) steps).add(0, Math.sin(Math.PI * i / steps) * 0.6, 0);
            spawn(sl, only, i % 3 == 0 ? DOOR_SPARK : TRAIL, at, Vec3.ZERO);
        }
        play(sl, only, from, ModSounds.STARS_DOOR_OPEN, 0.8f, wobble(1.35f));
        play(sl, only, from, ModSounds.STARS_TUMBLE, 0.45f, wobble(1.2f));
    }

    /** They tumble out of a small Door behind the landing; a small star gate flashes under them. */
    public static void footingFound(ServerLevel sl, LivingEntity victim, Vec3 at, Vec3 way, boolean seen, @Nullable ServerPlayer bearer) {
        ServerPlayer only = seen ? null : bearer;
        if (!seen && bearer == null) return;
        float yaw = yawOf(way);
        float size = Math.max(0.6f, Math.min(1.1f, victim.getBbHeight() * 0.5f));
        Vec3 behind = at.subtract(DoorTeleportFx.ahead(yaw).scale(victim.getBbWidth() * 0.5 + 0.4));
        smallDoor(sl, only, behind, yaw, size, 10);
        ModelFx gate = KeyOfStarsFx.STAR_GATE.color(0xC0FFE6B0).scale(size * 1.6f).lifetime(16).fade(0, 8).spin(-8f)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(6, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        show(sl, only, gate, at.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f);
        Vec3 middle = at.add(0, victim.getBbHeight() * 0.5, 0);
        for (int i = 0; i < 10; i++) spawn(sl, only, i % 2 == 0 ? MOTE : TWINKLE, middle.add(jitter(0.5)), jitter(0.06));
        Later.run(sl, 2, () -> play(sl, only, at, ModSounds.STARS_DOOR_STEP, 0.7f, wobble(1.25f)));
    }

    /** A small Door: the frame grows in, the leaf swings open, holds a moment and shuts. */
    private static void smallDoor(ServerLevel sl, @Nullable ServerPlayer only, Vec3 at, float yaw, float size, int ticks) {
        int opens = 3;
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(DOOR_GOLD).scale(size).lifetime(ticks + 6).fade(2, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).lifetime(ticks + 6).fade(2, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(opens + 4, ModelFx.pose().yaw(-100f), Ease.OUT)
                .key(ticks, ModelFx.pose().yaw(-100f))
                .key(ticks + 4, ModelFx.pose().yaw(0f), Ease.IN);
        show(sl, only, frame, at, yaw);
        show(sl, only, leaf, at, yaw);
    }

    // =========================
    // Shared pieces
    // =========================

    /** The yaw that faces along 'way' (the inverse of DoorTeleportFx.ahead). */
    static float yawOf(Vec3 way) {
        if (way.x * way.x + way.z * way.z < 1.0E-6) return 0f;
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    private static void show(ServerLevel sl, @Nullable ServerPlayer only, ModelFx model, Vec3 at, float yaw) {
        if (only == null) ParticleShapes.model(sl, model, at, yaw, 0f, 0f);
        else ParticleShapes.modelFor(only, model, at, yaw, 0f, 0f);
    }

    private static void spawn(ServerLevel sl, @Nullable ServerPlayer only, ParticleFx particle, Vec3 at, Vec3 velocity) {
        if (only == null) ParticleShapes.spawn(sl, particle, at, velocity);
        else ParticleShapes.spawnFor(only, particle, at, velocity);
    }

    private static void play(ServerLevel sl, @Nullable ServerPlayer only, Vec3 at, RegistryObject<SoundEvent> sound,
                             float volume, float pitch) {
        if (only == null) sound(sl, at, sound, volume, pitch);
        else soundFor(only, at, sound, volume * 0.8f, pitch);
    }

    private static void sound(ServerLevel sl, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.get(), volume, pitch);
    }

    private static void soundFor(ServerPlayer player, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.get()),
                SoundSource.PLAYERS, at.x, at.y, at.z, volume, pitch, player.getRandom().nextLong()));
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }

    private static Vec3 jitter(double size) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return new Vec3((r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size);
    }
}
