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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.concurrent.ThreadLocalRandom;

/**
 * How Seal Away looks and sounds. Only shows things: DoorSeal does the sealing, at the ticks named here.
 *
 * The key turns in the air before the bearer and a thread of starlight runs to the mob. Behind it a door of the
 * bearer's form stands up out of nothing and swings open, the ground under the mob becomes a closing seal, and the mob
 * is drawn in: at SWALLOW the leaf slams, padlocks scatter, and a barred door stands on the spot for as long as it is
 * held. Each second the barred door glimmers. In the key form it is a cell: the door shudders as the mob inside is hurt,
 * gold-and-ember cracks spit from its edges. In the pants form it is a shelter: it breathes quiet indigo light, and a
 * faint ring of the same light turns at the bearer's knees. When the time is up the bars fall away, the door swings open
 * and the mob steps out; when the key form has worn it down, its door opens in front of the bearer and it falls out dead.
 *
 * Colours: the key form is gold-edged starlight (the key's own), the pants form night-indigo starlight.
 */
public final class DoorSealFx {

    private DoorSealFx() {}

    /** The tick the door has the mob: from here it is out of the world. */
    public static final int SWALLOW = 12;

    // Colours (ARGB)
    static final int KEY_DOOR = 0xFFFFE6B0;          // gold-edged starlight
    static final int KEY_BARS = 0xE0FFD98A;
    static final int PANTS_DOOR = 0xFF9DB4FF;        // night-indigo starlight
    static final int PANTS_BARS = 0xD0A8B8FF;
    static final int EMBER = 0xFFFF9A5A;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(-0.01f).friction(0.92f).glow();
    private static final ParticleFx GOLD_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(24, 10).gravity(-0.015f).friction(0.92f).glow();
    private static final ParticleFx INDIGO_MOTE = ParticleFx.of("fx/glow")
            .color(0xFFB8C4FF).endColor(0x002A2F6E)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(30, 10).gravity(-0.005f).friction(0.93f).glow();
    private static final ParticleFx THREAD = ParticleFx.of("fx/glow")
            .color(0xFFFFF0C8).endColor(0x009DB4FF)
            .size(0.06f).endSize(0.01f)
            .lifetime(10, 4).gravity(0f).friction(0.8f).glow();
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
            .lifetime(14, 4).gravity(0f).friction(0.98f).glow().spin(10f).randomRotation();
    private static final ParticleFx KEYHOLE = ParticleFx.of("fx/keyhole")
            .color(0xFFFFE7A8).endColor(0x009DB4FF)
            .size(0.16f).endSize(0.1f)
            .lifetime(20, 4).gravity(0f).friction(0.9f).glow();
    private static final ParticleFx PADLOCK = ParticleFx.of("fx/padlock")
            .color(0xFFFFE7A8).endColor(0x00C8962A)
            .size(0.14f).endSize(0.1f)
            .lifetime(22, 4).gravity(0.02f).friction(0.9f).glow().spin(6f).randomRotation();
    private static final ParticleFx INDIGO_PADLOCK = ParticleFx.of("fx/padlock")
            .color(0xFFB8C4FF).endColor(0x002A2F6E)
            .size(0.14f).endSize(0.1f)
            .lifetime(22, 4).gravity(0.02f).friction(0.9f).glow().spin(-6f).randomRotation();
    private static final ParticleFx CHAIN = ParticleFx.of("fx/chain_link")
            .color(0xFFE8D8B0).endColor(0x00806040)
            .size(0.12f).endSize(0.08f)
            .lifetime(18, 6).gravity(0.04f).friction(0.9f).glow().randomRotation();
    private static final ParticleFx CRACK = ParticleFx.of("fx/rift_crack")
            .color(0xFFFFD98A).endColor(0x00FF5A2A)
            .size(0.14f).endSize(0.08f).sizeRandom(0.4f)
            .lifetime(14, 6).gravity(0f).friction(0.85f).glow().randomRotation();
    private static final ParticleFx EMBER_SPARK = ParticleFx.of("fx/glow")
            .color(0xFFFFB070).endColor(0x00FF3A1A)
            .size(0.07f).endSize(0.01f).sizeRandom(0.5f)
            .lifetime(12, 6).gravity(0.03f).friction(0.88f).glow();
    private static final ParticleFx VOID_SMOKE = ParticleFx.of("fx/smoke")
            .color(0xA02A2F6E).endColor(0x000E0C2A)
            .size(0.3f).endSize(0.8f).sizeRandom(0.3f)
            .lifetime(22, 10).gravity(-0.01f).friction(0.9f).spin(6f).randomRotation();

    // =========================
    // The seal
    // =========================

    /**
     * The key turns before the bearer, a thread of starlight runs to the mob, and a door of the form's colour stands up
     * behind it and swings open; the mob is drawn toward it. DoorSeal hides it at SWALLOW (see sealed).
     */
    public static void cast(ServerLevel sl, ServerPlayer bearer, LivingEntity target, boolean keyForm) {
        float yaw = doorYaw(bearer.position(), target.position());
        Vec3 at = target.position();
        Vec3 door = doorSpot(at, yaw, target);
        float size = doorSize(target);
        int color = keyForm ? KEY_DOOR : PANTS_DOOR;

        // the key in the air, turning in an unseen lock
        Vec3 hand = bearer.getEyePosition().add(bearer.getLookAngle().scale(0.8)).add(0, -0.25, 0);
        ModelFx key = KeyOfStarsFx.STAR_KEY.color(keyForm ? 0xFFFFE7A8 : 0xFFC8D4FF).scale(0.35f).lifetime(SWALLOW + 4).fade(2, 4)
                .key(0, ModelFx.pose().pitch(90f).forward(-0.3f).alpha(0f))
                .key(4, ModelFx.pose().pitch(90f).forward(0f).alpha(1f), Ease.OUT)
                .key(9, ModelFx.pose().pitch(90f).roll(90f), Ease.IN_OUT);
        ParticleShapes.model(sl, key, hand, bearer.getYRot(), 0f, 0f);
        sound(sl, bearer.position(), ModSounds.STARS_KEY_TURN, 0.9f, wobble(keyForm ? 0.9f : 0.75f));

        // a thread of starlight from the key to the mob
        Vec3 chest = target.position().add(0, target.getBbHeight() * 0.55, 0);
        ParticleShapes.line(sl, THREAD, hand, chest, 3.0);

        // the door stands up behind it and opens; the seal closes on the ground under it
        door(sl, door, yaw, size, color, 5, SWALLOW, SWALLOW + 6, 0);
        ModelFx ring = KeyOfStarsFx.SEAL_RING.color(keyForm ? 0xC0FFE6B0 : 0xC09DB4FF)
                .scale(Math.max(1.6f, target.getBbWidth() * 2.4f)).lifetime(SWALLOW + 8).fade(0, 8).spin(keyForm ? 9f : -9f)
                .key(0, ModelFx.pose().scale(1.4f).alpha(0f))
                .key(SWALLOW, ModelFx.pose().scale(0.6f).alpha(1f), Ease.IN);
        ParticleShapes.model(sl, ring, at.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
        Later.run(sl, 3, () -> sound(sl, door, ModSounds.STARS_DOOR_OPEN, 1.0f, wobble(keyForm ? 1.0f : 0.85f)));

        // the mob's light is drawn off it into the door
        for (int i = 0; i < 3; i++) {
            int delay = 2 + i * 3;
            Later.run(sl, delay, () -> {
                Vec3 from = target.isAlive() ? target.position().add(0, target.getBbHeight() * 0.5, 0) : chest;
                Vec3 into = door.add(0, size, 0);
                for (int j = 0; j < 5; j++) {
                    Vec3 start = from.add(jitter(target.getBbWidth() * 0.6 + 0.2));
                    ParticleShapes.spawn(sl, j % 2 == 0 ? WORM : (keyForm ? GOLD_MOTE : INDIGO_MOTE), start,
                            into.subtract(start).scale(1.0 / 10.0));
                }
            });
        }
        SpellFx.closingRing(sl, at, Math.max(1.5, target.getBbWidth() * 1.8), keyForm ? 0xA0FFE6B0 : 0xA09DB4FF, SWALLOW, 0);
    }

    /** The door had nothing to take after all (it died, went elsewhere): it shuts on empty air. */
    public static void missed(ServerLevel sl, Vec3 at, float yaw) {
        ParticleShapes.burst(sl, DOOR_SPARK, at.add(0, 1.0, 0), 6, 0.02, 0.08);
        sound(sl, at, ModSounds.STARS_CONCEALMENT_SHUT, 0.6f, wobble(1.3f));
    }

    /**
     * SWALLOW: the leaf slams, padlocks and chain links scatter, and a barred door stands on the spot for 'ticks' (cleared
     * early by released / brokenOut / cellEmptied with the same tag).
     */
    public static void sealed(ServerLevel sl, LivingEntity target, Vec3 at, float yaw, int ticks, boolean keyForm, String tag) {
        Vec3 door = doorSpot(at, yaw, target);
        float size = doorSize(target);
        ModelFx barred = KeyOfStarsFx.CLOSED_DOOR.color(keyForm ? KEY_BARS : PANTS_BARS)
                .scale(size * 1.0f, size * 2.0f, 1f).lifetime(ticks + 10).fade(2, 12).tag(tag)
                .key(0, ModelFx.pose().scale(1.5f).alpha(0f))
                .key(4, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.model(sl, barred, door, yaw, 0f, 0f);
        ModelFx sigil = KeyOfStarsFx.DOOR_SIGIL.color(keyForm ? 0x70FFE6B0 : 0x709DB4FF).scale(size * 1.3f)
                .lifetime(ticks + 10).fade(6, 12).spin(keyForm ? 1.5f : -1f).tag(tag);
        ParticleShapes.model(sl, sigil, door.add(0, size, 0), yaw, 0f, 0f);

        Vec3 lock = door.add(0, size, 0);
        ParticleShapes.burst(sl, keyForm ? PADLOCK : INDIGO_PADLOCK, lock, 5, 0.04, 0.1);
        ParticleShapes.burst(sl, CHAIN, lock, 6, 0.05, 0.12);
        ParticleShapes.burst(sl, keyForm ? GOLD_TWINKLE : TWINKLE, lock, 8, 0.03, 0.1);
        SpellFx.shockRing(sl, at, Math.max(1.4, target.getBbWidth() * 1.6), keyForm ? 0xC0FFE6B0 : 0xC09DB4FF, 8, 0);
        sound(sl, door, ModSounds.STARS_CONCEALMENT_SHUT, 1.2f, wobble(keyForm ? 1.0f : 0.8f));
        Later.run(sl, 3, () -> sound(sl, door, ModSounds.STARS_KEY_TURN, 0.8f, wobble(keyForm ? 0.6f : 0.5f)));
    }

    /** Once a second while it is held: the barred door glimmers, a keyhole of light blinks in it. */
    public static void waiting(ServerLevel sl, LivingEntity mob, Vec3 at, float yaw, boolean keyForm) {
        Vec3 door = doorSpot(at, yaw, mob);
        float size = doorSize(mob);
        Vec3 lock = door.add(0, size, 0);
        ParticleShapes.spawn(sl, KEYHOLE, lock, Vec3.ZERO);
        for (int i = 0; i < 3; i++) {
            Vec3 edge = door.add(ahead(yaw + 90f).scale((i - 1) * size * 0.5)).add(0, sl.getRandom().nextDouble() * size * 2.0, 0);
            ParticleShapes.spawn(sl, keyForm ? GOLD_TWINKLE : INDIGO_MOTE, edge, new Vec3(0, 0.02, 0));
        }
    }

    /** Key form: it was hurt behind the door. The door shudders, cracks of gold and ember spit from its edges. */
    public static void cellBites(ServerLevel sl, LivingEntity mob, Vec3 at, float yaw, float damage) {
        Vec3 door = doorSpot(at, yaw, mob);
        float size = doorSize(mob);
        Vec3 middle = door.add(0, size, 0);
        int count = Math.min(10, 3 + (int) (damage / 3f));
        for (int i = 0; i < count; i++) {
            Vec3 edge = middle.add(ahead(yaw + 90f).scale((sl.getRandom().nextDouble() - 0.5) * size * 1.1))
                    .add(0, (sl.getRandom().nextDouble() - 0.5) * size * 1.8, 0);
            ParticleShapes.spawn(sl, i % 3 == 0 ? CRACK : EMBER_SPARK, edge, ahead(yaw).scale(-0.06).add(jitter(0.04)));
        }
        ModelFx shudder = KeyOfStarsFx.DOOR_SIGIL.color(0xA0FF9A5A).scale(size * 1.1f).lifetime(8).fade(0, 6)
                .key(0, ModelFx.pose().scale(1.15f).alpha(1f))
                .key(8, ModelFx.pose().scale(0.95f).alpha(0f), Ease.OUT);
        ParticleShapes.model(sl, shudder, middle, yaw, 0f, 0f);
        sound(sl, door, ModSounds.STARS_DOOR_STEP, 0.7f, wobble(0.55f));
    }

    /** Pants form, every two seconds: a faint ring of indigo starlight turns at the bearer's knees (the Resistance). */
    public static void shelter(ServerLevel sl, ServerPlayer bearer, int sealed) {
        Vec3 knees = bearer.position().add(0, 0.5, 0);
        int count = 6 + sealed * 3;
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count + sl.getGameTime() * 0.05;
            Vec3 spot = knees.add(Math.cos(a) * 0.7, 0, Math.sin(a) * 0.7);
            ParticleShapes.spawn(sl, INDIGO_MOTE, spot, new Vec3(-Math.sin(a) * 0.02, 0.01, Math.cos(a) * 0.02));
        }
    }

    // =========================
    // The way out
    // =========================

    /** Its time is up (or its bearer let go): the bars fall, the door swings open and it steps out. */
    public static void released(ServerLevel sl, LivingEntity mob, Vec3 at, float yaw, String tag) {
        Vec3 door = doorSpot(at, yaw, mob);
        float size = doorSize(mob);
        ParticleShapes.clearModels(sl, door, tag);
        door(sl, door, yaw + 180f, size, DoorTeleportFx.DOOR_GOLD, 2, 12, 20, 0);
        ParticleShapes.burst(sl, CHAIN, door.add(0, size, 0), 5, 0.03, 0.1);
        ParticleShapes.burst(sl, MOTE, mob.position().add(0, mob.getBbHeight() * 0.5, 0), 14, 0.04, 0.12);
        SpellFx.risingRings(sl, mob.position(), Math.max(0.8, mob.getBbWidth()), Math.max(1.5, mob.getBbHeight()), 2, 0xA09DB4FF);
        sound(sl, door, ModSounds.STARS_DOOR_OPEN, 1.0f, wobble(1.1f));
        Later.run(sl, 5, () -> sound(sl, door, ModSounds.STARS_TRAVELERS_ARRIVE, 0.7f, wobble(1.2f)));
    }

    /** Something else tore it out of the door (a power that breaks escapes): the barred door cracks apart. */
    public static void brokenOut(ServerLevel sl, Vec3 at, String tag) {
        ParticleShapes.clearModels(sl, at, tag);
        ParticleShapes.burst(sl, CRACK, at.add(0, 1.0, 0), 10, 0.06, 0.16);
        ParticleShapes.burst(sl, DOOR_SPARK, at.add(0, 1.0, 0), 8, 0.05, 0.14);
        sound(sl, at, ModSounds.STARS_LAYER_TEAR, 1.0f, wobble(0.9f));
    }

    /** Its door has nothing behind it any more (it died there, or was let out elsewhere): the barred door fades. */
    public static void cellEmptied(ServerLevel sl, Vec3 at, String tag) {
        ParticleShapes.clearModels(sl, at, tag);
        ParticleShapes.burst(sl, VOID_SMOKE, at.add(0, 1.0, 0), 8, 0.02, 0.06);
        ParticleShapes.burst(sl, DOOR_SPARK, at.add(0, 1.0, 0), 5, 0.02, 0.06);
    }

    /** Key form wore it down: a door bursts open in front of the bearer and it falls out, dead. */
    public static void fallsOutDead(ServerLevel sl, LivingEntity mob, Vec3 at, float yaw) {
        float size = doorSize(mob);
        Vec3 door = at.add(ahead(yaw + 180f).scale(Math.max(0.6, mob.getBbWidth() * 0.6)));
        door(sl, door, yaw, size, 0xFFFF9A5A, 2, 10, 18, 0);
        ParticleShapes.burst(sl, CRACK, at.add(0, mob.getBbHeight() * 0.5, 0), 10, 0.06, 0.16);
        ParticleShapes.burst(sl, EMBER_SPARK, at.add(0, mob.getBbHeight() * 0.5, 0), 14, 0.05, 0.15);
        ParticleShapes.burst(sl, VOID_SMOKE, at.add(0, mob.getBbHeight() * 0.5, 0), 8, 0.03, 0.08);
        SpellFx.shockRing(sl, at, 2.2, 0xC0FF9A5A, 8, 0);
        sound(sl, at, ModSounds.STARS_EXILE_RETURN, 1.0f, wobble(0.8f));
    }

    // =========================
    // Shared pieces
    // =========================

    /** The yaw a door behind the mob faces: along the line from the bearer to it. */
    static float doorYaw(Vec3 bearer, Vec3 target) {
        Vec3 way = target.subtract(bearer);
        if (way.horizontalDistanceSqr() < 1.0E-4) return 0f;
        return Spells.yawOf(new Vec3(way.x, 0, way.z));
    }

    /** Where the door stands: just behind the mob, on the far side from the bearer. */
    static Vec3 doorSpot(Vec3 at, float yaw, Entity mob) {
        return at.add(ahead(yaw).scale(mob.getBbWidth() * 0.5 + 0.35));
    }

    /** How big its door is: tall enough for it (a 1 x 2 frame scaled up), within reason. */
    static float doorSize(Entity mob) {
        return (float) Math.max(1.0, Math.min(3.0, (mob.getBbHeight() + 0.3) / 2.0));
    }

    private static void door(ServerLevel sl, Vec3 at, float yaw, float size, int color, int opens, int shuts, int ticks, int delay) {
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(color).scale(size).delay(delay).lifetime(ticks).fade(3, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).delay(delay).lifetime(ticks).fade(3, 6)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(opens, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(opens + 5, ModelFx.pose().yaw(-100f), Ease.OUT);
        if (shuts > opens + 5) leaf = leaf.key(shuts - 2, ModelFx.pose().yaw(-100f)).key(shuts, ModelFx.pose().yaw(0f), Ease.IN);
        ParticleShapes.model(sl, frame, at, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, at, yaw, 0f, 0f);
    }

    private static void sound(ServerLevel sl, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.get(), volume, pitch);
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
