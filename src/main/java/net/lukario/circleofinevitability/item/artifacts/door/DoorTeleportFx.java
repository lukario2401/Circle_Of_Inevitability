package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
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

import java.util.concurrent.ThreadLocalRandom;

/**
 * How the Door's teleport looks and sounds. Only shows things: DoorTeleport does the moving, at the ticks named here.
 *
 * It is the Door of the Door Pathway, so it is the Traveler's Door grown up: a tall Door of gold-edged starlight swings
 * open before the bearer with a Key turning in it, layers of fainter Doors open behind it into the Spirit World, the
 * floor becomes a turning star gate, and the stars are drawn in through it. Where they come out, a Door stands behind
 * them, a ring of starlight breaks outward and rings of light rise. Built from Key Of Stars' own models and sounds
 * (KeyOfStarsFx.DOOR_FRAME, DOOR_LEAF, STAR_GATE, ANCHOR_SEAL, DOOR_SIGIL, STAR_KEY; ModSounds.STARS_...).
 *
 * Every display takes 'seen': false while the bearer walks the Spirit World (DoorHidden), when only they get the
 * particles and the sounds and nobody else sees a thing.
 *
 *   departure(sl, player, from, seen)   the Door opens; they are inside at ENTERED
 *   arrival(sl, player, at, yaw, seen)  they step out of a Door at 'at'
 *   pulled(sl, player, from, seen)      a Door opens under them at once and takes them (DoorTeleport.to from elsewhere)
 *   marked(sl, player, at)  forgotten(player, at)  glimmer(owner, at)  aimHint(owner, toward)  refused(player)
 */
public final class DoorTeleportFx {

    private DoorTeleportFx() {}

    /** The tick the bearer is inside the Door (from here until the arrival nobody sees them). */
    public static final int ENTERED = 10;

    // Colours (ARGB)
    static final int STARLIGHT = 0xFF9DB4FF;
    static final int STAR_WHITE = 0xFFE8EEFF;
    static final int GOLD = 0xFFFFD98A;
    static final int DOOR_GOLD = 0xFFFFE6B0;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx GOLD_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(-0.015f).friction(0.92f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.13f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(18, 10).gravity(0f).friction(0.9f).glow().spin(8f).randomRotation();
    private static final ParticleFx GOLD_TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.13f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(18, 10).gravity(0f).friction(0.9f).glow().spin(-8f).randomRotation();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFFFE6B0).endColor(0x002A2A6E)
            .size(0.13f).endSize(0.08f).sizeRandom(0.3f)
            .lifetime(22, 8).gravity(-0.01f).friction(0.9f).glow().spin(4f).randomRotation();
    private static final ParticleFx WORM = ParticleFx.of("fx/star_worm")
            .color(0xFFFFE7A8).endColor(0x009DB4FF)
            .size(0.1f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(28, 10).gravity(0f).friction(0.92f).glow().spin(10f).randomRotation();
    private static final ParticleFx KEY = ParticleFx.of("fx/star_key")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.14f).endSize(0.1f).sizeRandom(0.3f)
            .lifetime(24, 8).gravity(0.0f).friction(0.92f).glow().spin(9f).randomRotation();

    // =========================
    // The way in
    // =========================

    /**
     * The Door opens before the bearer at 'from': a Key of Stars turns in a tall Door of gold-edged starlight, its leaf
     * swings in, two fainter Doors open behind it, the floor turns into a star gate and the stars around are drawn in.
     */
    public static void departure(ServerLevel sl, LivingEntity player, Vec3 from, boolean seen) {
        float yaw = player.getYRot();
        Vec3 door = from.add(ahead(yaw).scale(0.9));
        Vec3 middle = door.add(0, 1.3, 0);
        if (seen) {
            door(sl, door, yaw, 1.6f, DOOR_GOLD, 6, ENTERED + 6, ENTERED + 16, 0);
            door(sl, door.add(ahead(yaw).scale(0.7)), yaw, 1.35f, 0xB0C8D4FF, 8, ENTERED + 6, ENTERED + 14, 2);
            door(sl, door.add(ahead(yaw).scale(1.4)), yaw, 1.1f, 0x709DB4FF, 10, ENTERED + 6, ENTERED + 12, 4);
            ModelFx key = KeyOfStarsFx.STAR_KEY.color(0xFFFFE7A8).scale(0.5f).lifetime(ENTERED + 2).fade(2, 4)
                    .key(0, ModelFx.pose().pitch(90f).forward(-0.6f).alpha(0f))
                    .key(4, ModelFx.pose().pitch(90f).forward(0f).alpha(1f), Ease.OUT)
                    .key(8, ModelFx.pose().pitch(90f).roll(90f), Ease.IN_OUT);
            ParticleShapes.model(sl, key, middle.subtract(ahead(yaw).scale(0.15)), yaw, 0f, 0f);
            floor(sl, KeyOfStarsFx.STAR_GATE, from, 2.0, 0xC0FFE6B0, ENTERED + 14, 4f, 0);
            floor(sl, KeyOfStarsFx.STAR_GATE, from, 1.3, 0xA09DB4FF, ENTERED + 12, -6f, 2);
            SpellFx.closingRing(sl, from, 3.0, 0xA09DB4FF, ENTERED, 0);
            ParticleShapes.burst(sl, DOOR_SPARK, middle, 10, 0.03, 0.1);
            Later.run(sl, ENTERED, () -> {
                ParticleShapes.burst(sl, MOTE, middle, 16, 0.04, 0.12);
                ParticleShapes.burst(sl, WORM, middle, 6, 0.02, 0.06);
                stars(sl, middle, 8, 0.05, 0.12);
            });
            sound(sl, from, ModSounds.STARS_KEY_TURN, 0.9f, wobble(0.85f));
            Later.run(sl, 3, () -> sound(sl, from, ModSounds.STARS_TRAVELERS_DOOR, 1.3f, wobble(0.9f)));
        } else if (player instanceof ServerPlayer owner) {
            for (int i = 0; i < 10; i++) ParticleShapes.spawnFor(owner, i % 3 == 0 ? GOLD_TWINKLE : TWINKLE,
                    middle.add(jitter(0.6)), jitter(0.05));
            soundFor(owner, from, ModSounds.STARS_TRAVELERS_DOOR, 0.6f, wobble(1.1f));
        }
    }

    // =========================
    // The way out
    // =========================

    /**
     * The bearer steps out at 'at', facing 'yaw': a Door stands open behind them and shuts, the star gate under them
     * turns the other way, a ring of starlight breaks outward and rings rise round them.
     */
    public static void arrival(ServerLevel sl, LivingEntity player, Vec3 at, float yaw, boolean seen) {
        Vec3 behind = at.subtract(ahead(yaw).scale(0.7));
        if (seen) {
            door(sl, behind, yaw, 1.6f, DOOR_GOLD, 3, 14, 26, 0);
            door(sl, behind.subtract(ahead(yaw).scale(0.6)), yaw, 1.3f, 0x909DB4FF, 4, 12, 22, 1);
            floor(sl, KeyOfStarsFx.STAR_GATE, at, 2.0, 0xC0FFE6B0, 26, -4f, 0);
            SpellFx.shockRing(sl, at, 2.6, 0xC09DB4FF, 10, 2);
            SpellFx.risingRings(sl, at, 1.0, 2.2, 3, 0xA0FFE6B0);
            ParticleShapes.burst(sl, MOTE, at.add(0, 1.0, 0), 16, 0.04, 0.12);
            ParticleShapes.burst(sl, GOLD_MOTE, at.add(0, 0.4, 0), 8, 0.03, 0.08);
            stars(sl, at.add(0, 1.2, 0), 6, 0.03, 0.09);
            sound(sl, at, ModSounds.STARS_TRAVELERS_ARRIVE, 1.1f, wobble(0.95f));
            Later.run(sl, 6, () -> sound(sl, at, ModSounds.STARS_DOOR_STEP, 0.8f, wobble(1.0f)));
        } else if (player instanceof ServerPlayer owner) {
            for (int i = 0; i < 10; i++) ParticleShapes.spawnFor(owner, i % 3 == 0 ? GOLD_TWINKLE : TWINKLE,
                    at.add(0, 1.0, 0).add(jitter(0.8)), jitter(0.05));
            soundFor(owner, at, ModSounds.STARS_TRAVELERS_ARRIVE, 0.6f, wobble(1.1f));
        }
    }

    /**
     * A Door opens under the bearer at once and takes them (a teleport the Door makes on its own, such as the
     * stillness drop): a star gate flashes at their feet, a door sigil flickers and it is gone.
     */
    public static void pulled(ServerLevel sl, LivingEntity player, Vec3 from, boolean seen) {
        if (seen) {
            floor(sl, KeyOfStarsFx.STAR_GATE, from, 1.4, 0xE0C8D4FF, 14, 10f, 0);
            flash(sl, KeyOfStarsFx.DOOR_SIGIL, from.add(0, 1.0, 0), player.getYRot(), 0xFFFFE6B0, 1.8f, 12);
            ParticleShapes.burst(sl, DOOR_SPARK, from.add(0, 0.8, 0), 10, 0.04, 0.12);
            sound(sl, from, ModSounds.STARS_DOOR_OPEN, 1.0f, wobble(0.8f));
        } else if (player instanceof ServerPlayer owner) {
            for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(owner, DOOR_SPARK, from.add(0, 0.8, 0).add(jitter(0.6)), jitter(0.04));
            soundFor(owner, from, ModSounds.STARS_DOOR_OPEN, 0.6f, wobble(0.9f));
        }
    }

    // =========================
    // Marked places
    // =========================

    /** A place is marked: a compass of starlight sinks into the ground and a small Door stands on it for a moment. */
    public static void marked(ServerLevel sl, LivingEntity player, Vec3 at, boolean seen) {
        if (seen) {
            floor(sl, KeyOfStarsFx.ANCHOR_SEAL, at, 1.0, 0xE0FFE6B0, 40, 0.8f, 0);
            ModelFx mark = KeyOfStarsFx.DOOR_FRAME.color(0xA0FFE6B0).scale(0.55f).lifetime(40).fade(4, 16)
                    .key(0, ModelFx.pose().up(1.6f).alpha(0f))
                    .key(12, ModelFx.pose().up(0f).alpha(0.8f), Ease.OUT);
            ParticleShapes.model(sl, mark, at, player.getYRot(), 0f, 0f);
            SpellFx.risingRings(sl, at, 0.9, 1.6, 3, 0xC09DB4FF);
            stars(sl, at.add(0, 0.6, 0), 8, 0.03, 0.08);
            sound(sl, at, ModSounds.STARS_STAR_ANCHOR, 1.0f, wobble(1.0f));
        } else if (player instanceof ServerPlayer owner) {
            glimmer(owner, at);
            soundFor(owner, at, ModSounds.STARS_STAR_ANCHOR, 0.7f, wobble(1.0f));
        }
    }

    /** A marked place is forgotten (only the owner sees and hears it). */
    public static void forgotten(ServerPlayer owner, Vec3 at) {
        for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(owner, MOTE, at.add(0, 0.5, 0).add(jitter(0.5)), jitter(0.05));
        soundFor(owner, owner.position(), ModSounds.STARS_ANCHOR_LIFT, 0.8f, wobble(1.0f));
    }

    /** Each second a marked place near its owner glimmers: a little column of starlight only they see. */
    public static void glimmer(ServerPlayer owner, Vec3 at) {
        for (int i = 0; i < 3; i++) {
            ParticleShapes.spawnFor(owner, i == 0 ? GOLD_TWINKLE : TWINKLE,
                    at.add(jitter(0.25).x, 0.2 + i * 0.6, jitter(0.25).z), new Vec3(0, 0.02, 0));
        }
    }

    /** The bearer is aiming at a far marked place: a gold star hangs 3 blocks out toward it (only they see it). */
    public static void aimHint(ServerPlayer owner, Vec3 toward) {
        Vec3 eye = owner.getEyePosition();
        Vec3 way = toward.add(0, 1.0, 0).subtract(eye);
        if (way.lengthSqr() < 16) return;
        ParticleShapes.spawnFor(owner, GOLD_TWINKLE, eye.add(way.normalize().scale(3.0)), Vec3.ZERO);
        ParticleShapes.spawnFor(owner, KEY, eye.add(way.normalize().scale(3.2)), Vec3.ZERO);
    }

    /** The Door would not open: a barred door flickers before the bearer (only they see and hear it). */
    public static void refused(ServerPlayer owner) {
        Vec3 at = owner.getEyePosition().add(owner.getLookAngle().scale(1.5));
        for (int i = 0; i < 6; i++) ParticleShapes.spawnFor(owner, DOOR_SPARK, at.add(jitter(0.3)), jitter(0.02));
        soundFor(owner, owner.position(), ModSounds.STARS_LAYER_TEAR, 0.5f, wobble(0.7f));
    }

    // =========================
    // Shared pieces
    // =========================

    private static void door(ServerLevel sl, Vec3 at, float yaw, float size, int color, int opens, int shuts, int ticks, int delay) {
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(color).scale(size).delay(delay).lifetime(ticks).fade(3, 8)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).delay(delay).lifetime(ticks).fade(3, 8)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(opens + 6, ModelFx.pose().yaw(-100f), Ease.OUT);
        if (shuts > opens + 6) leaf = leaf.key(shuts, ModelFx.pose().yaw(-100f)).key(shuts + 4, ModelFx.pose().yaw(0f), Ease.IN);
        ParticleShapes.model(sl, frame, at, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, at, yaw, 0f, 0f);
    }

    private static void floor(ServerLevel sl, ModelFx picture, Vec3 ground, double radius, int color, int ticks, float spin, int delay) {
        ModelFx seal = picture.color(color).scale((float) (radius * 2.0)).delay(delay).lifetime(ticks)
                .fade(0, Math.min(14, ticks / 2)).spin(spin)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(10, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.model(sl, seal, ground.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    private static void flash(ServerLevel sl, ModelFx picture, Vec3 at, float yaw, int color, float size, int ticks) {
        ModelFx one = picture.color(color).scale(size).lifetime(ticks).fade(0, Math.max(2, ticks / 2))
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(4, ModelFx.pose().scale(1.1f).alpha(1f), Ease.OUT_BACK)
                .key(ticks, ModelFx.pose().scale(0.9f).alpha(0f), Ease.IN);
        ParticleShapes.model(sl, one, at, yaw, 0f, 0f);
    }

    private static void stars(ServerLevel sl, Vec3 at, int count, double minSpeed, double maxSpeed) {
        for (int i = 0; i < count; i++) ParticleShapes.burst(sl, i % 3 == 0 ? GOLD_TWINKLE : TWINKLE, at, 1, minSpeed, maxSpeed);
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

    static Vec3 ahead(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }
}
