package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * How Revolving Door looks and sounds (DoorRevolving does the striking, at the ticks named there).
 *
 * The key turns in the air before the bearer and a ring of DoorRevolving.DOORS small starlight doors stands up round
 * them, each facing outward, on a star gate as wide as the reach. The whole ring revolves (ORBIT degrees over its life)
 * while a band of starlight with a gold edge sweeps round once (SWEEP_START, SWEEP_TICKS): each door swings open as the
 * band passes it, with a chime that climbs as the sweep goes round. Every creature struck gets a little door of its own
 * that opens right beside it, a cut of light through it and a spray of stars. At the end the ring's doors swing shut
 * together and fade, and the star gate closes.
 *
 * Every door of the ring is one ModelFx frame and one leaf, both placed at the bearer's feet and carried round the
 * circle by their own keyframes (offset forward/right plus a turn), so the ring really revolves on the client.
 */
public final class DoorRevolvingFx {
    private DoorRevolvingFx() {}

    /** The ring's doors stand this far out. */
    static final double RING = 2.6;
    /** The ring turns this far (with the sweep) over its life. */
    static final float ORBIT = 70f;
    /** The ring's doors' size (1.6 is Open a Door's tall door). */
    static final float DOOR_SIZE = .8f;
    /** Ticks from the cast until the ring has faded. */
    static final int LIFE = DoorRevolving.SWEEP_START + DoorRevolving.SWEEP_TICKS + 17;
    /** The ring's doors start to swing shut here. */
    static final int SHUT = LIFE - 9;

    // Colours (ARGB)
    static final int STARLIGHT = 0xFF9DB4FF;
    static final int STAR_WHITE = 0xFFE8EEFF;
    static final int DOOR_GOLD = 0xFFFFE6B0;

    private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
            .color(0xFFE8EEFF).endColor(0x009DB4FF)
            .size(0.08f).endSize(0.02f).sizeRandom(0.4f)
            .lifetime(20, 8).gravity(-0.01f).friction(0.9f).glow();
    private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFFFFF).endColor(0x009DB4FF)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0f).friction(0.88f).glow().spin(10f).randomRotation();
    private static final ParticleFx GOLD_TWINKLE = ParticleFx.of("fx/star4")
            .color(0xFFFFF0C8).endColor(0x00FFD98A)
            .size(0.12f).endSize(0.02f).sizeRandom(0.5f)
            .lifetime(16, 8).gravity(0f).friction(0.88f).glow().spin(-10f).randomRotation();
    private static final ParticleFx DOOR_SPARK = ParticleFx.of("fx/star_door")
            .color(0xFFFFE6B0).endColor(0x002A2A6E)
            .size(0.11f).endSize(0.06f).sizeRandom(0.3f)
            .lifetime(18, 8).gravity(-0.01f).friction(0.9f).glow().spin(5f).randomRotation();

    /** The band of starlight that sweeps round once (full circle, rising yaw, drawn over SWEEP_TICKS). */
    private static final SlashFx BAND = SlashFx.arc("slash/edge")
            .color(0xE09DB4FF).tailColor(0x802A2A6E).headColor(0xFFE8EEFF)
            .radius((float) RING + .2f).arc(360f).width(1.1f).taper(SlashFx.Taper.COMET)
            .layers(3).spread(0.2f)
            .lifetime(DoorRevolving.SWEEP_TICKS + 6).sweep(DoorRevolving.SWEEP_TICKS);
    /** Its gold edge, just outside, a tick behind. */
    private static final SlashFx BAND_EDGE = SlashFx.arc("slash/smooth")
            .color(0xE0FFE6B0).core(0xFFFFFFFF)
            .radius((float) RING + .75f).arc(360f).width(0.14f).taper(SlashFx.Taper.CRESCENT)
            .lifetime(DoorRevolving.SWEEP_TICKS + 4).sweep(DoorRevolving.SWEEP_TICKS);
    /** A dotted circle on the ground at the reach, there from the cast until the sweep ends. */
    private static final SlashFx REACH = SlashFx.arc("slash/dashed_fine")
            .color(0x909DB4FF).radius((float) DoorRevolving.RADIUS).arc(360f).width(0.1f).taper(SlashFx.Taper.UNIFORM)
            .flat().lifetime(DoorRevolving.SWEEP_START + DoorRevolving.SWEEP_TICKS + 4).sweep(3).spin(4f);
    /** The cut of light through a creature struck. */
    private static final SlashFx CUT = SlashFx.line("slash/edge")
            .color(0xE09DB4FF).tailColor(0xC0FFE6B0).headColor(0xFFFFFFFF)
            .width(0.45f).taper(SlashFx.Taper.COMET)
            .layers(2).spread(0.12f)
            .lifetime(8).sweep(2);

    // =========================
    // The ring
    // =========================

    /** The whole ring for one cast, round 'center' (the bearer's feet), the sweep starting at yaw 'start'. */
    static void ring(ServerLevel sl, ServerPlayer p, Vec3 center, float start) {
        int sweepStart = DoorRevolving.SWEEP_START, sweepTicks = DoorRevolving.SWEEP_TICKS;
        boolean clockwise = true;                                              // rising yaw, the way the band draws

        // the key turns once in the air before them
        Vec3 look = Spells.flatLook(p);
        ModelFx key = KeyOfStarsFx.STAR_KEY.color(0xFFFFE7A8).scale(0.45f).lifetime(sweepStart + 4).fade(2, 4)
                .key(0, ModelFx.pose().pitch(90f).forward(-0.5f).alpha(0f))
                .key(3, ModelFx.pose().pitch(90f).forward(0f).alpha(1f), Ease.OUT)
                .key(sweepStart, ModelFx.pose().pitch(90f).roll(clockwise ? 90f : -90f), Ease.IN_OUT);
        ParticleShapes.model(sl, key, p.getEyePosition().add(look.scale(0.8)).add(0, -0.35, 0), start, 0f, 0f);

        // the star gate as wide as the reach, and the dotted reach on the ground
        floor(sl, KeyOfStarsFx.STAR_GATE, center, DoorRevolving.RADIUS, 0x909DB4FF, LIFE, 5f, 0);
        floor(sl, KeyOfStarsFx.STAR_GATE, center, RING * .55, 0xA0FFE6B0, LIFE - 4, -8f, 2);
        ParticleShapes.slash(sl, REACH, center.add(0, 0.08, 0), start, 0f, 0f);

        // the doors stand up all round, then open one by one as the band passes
        for (int i = 0; i < DoorRevolving.DOORS; i++) {
            float offset = (i + .5f) * 360f / DoorRevolving.DOORS;              // the band starts between two doors
            int opens = sweepStart + Math.round(offset / 360f * sweepTicks);
            ringDoor(sl, center, start + offset, opens, i % 2 == 0 ? DOOR_GOLD : 0xE0C8D4FF);
            float pitch = 0.9f + 0.6f * i / DoorRevolving.DOORS;               // the chime climbs as it goes round
            if (i % 2 == 0) Later.run(sl, opens, () -> sound(sl, center, ModSounds.STARS_DOOR_OPEN, 0.45f, wobble(pitch * 1.25f)));
        }

        // the band of starlight sweeps round once (an arc's middle is its yaw, so a full turn from 'start' is centred opposite)
        Vec3 band = center.add(0, 1.0, 0);
        ParticleShapes.slash(sl, BAND.delay(sweepStart), band, start + 180f, 0f, 0f);
        ParticleShapes.slash(sl, BAND_EDGE.delay(sweepStart + 1), band.add(0, 0.15, 0), start + 180f, 0f, 0f);
        for (int t = 0; t <= sweepTicks; t += 2) {
            float yaw = start + 360f * t / sweepTicks;
            Vec3 head = center.add(DoorTeleportFx.ahead(yaw).scale(RING + .3)).add(0, 1.0, 0);
            ParticleFx star = t % 4 == 0 ? TWINKLE : GOLD_TWINKLE;
            Later.run(sl, sweepStart + t, () -> {
                ParticleShapes.burst(sl, star, head, 2, 0.02, 0.06);
                ParticleShapes.burst(sl, MOTE, head, 2, 0.01, 0.04);
            });
        }

        // sounds: the key, the sweep, the doors shutting
        sound(sl, center, ModSounds.STARS_KEY_TURN, 0.9f, wobble(1.15f));
        Later.run(sl, sweepStart, () -> {
            Spells.sound(sl, center, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, wobble(0.7f));
            sound(sl, center, ModSounds.STARS_GALE, 0.5f, wobble(1.4f));
        });
        Later.run(sl, SHUT + 2, () -> sound(sl, center, ModSounds.STARS_CLOSE_THE_DOOR, 0.5f, wobble(1.35f)));
        Later.run(sl, LIFE - 4, () -> SpellFx.closingRing(sl, center, RING + .4, 0x809DB4FF, 6, 0));
    }

    /**
     * One door of the ring: frame and leaf at the bearer's feet, carried round the circle from bearing 'yaw' by their
     * keyframes; it stands up at the start, its leaf swings open at 'opens' and shut at SHUT, and it fades by LIFE.
     */
    private static void ringDoor(ServerLevel sl, Vec3 center, float yaw, int opens, int color) {
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(color).scale(DOOR_SIZE).lifetime(LIFE).fade(2, 6);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(DOOR_SIZE).lifetime(LIFE).fade(2, 6);
        for (int t : keyTicks()) {
            float around = yaw + ORBIT * t / LIFE;
            double a = Math.toRadians(around);
            float forward = (float) (RING * Math.cos(a)), right = (float) (RING * Math.sin(a));
            float grow = standUp(t);
            ModelFx.Pose at = ModelFx.pose().forward(forward).right(right).scale(grow);
            frame = frame.key(t, at.yaw(around));
            leaf = leaf.key(t, at.yaw(around - swing(t, opens)));
        }
        // the particle itself faces yaw 0: the keyframes carry every door round the ring
        ParticleShapes.model(sl, frame, center, 0f, 0f, 0f);
        ParticleShapes.model(sl, leaf, center, 0f, 0f, 0f);
    }

    /** The keyframe ticks of a ring door: every tick while it stands up, then every other one. */
    static List<Integer> keyTicks() {
        List<Integer> ticks = new ArrayList<>();
        for (int t = 0; t <= 4; t++) ticks.add(t);
        for (int t = 6; t < LIFE; t += 2) ticks.add(t);
        ticks.add(LIFE);
        return ticks;
    }

    /** The door's size while it stands up: small, a little past full, then full. */
    static float standUp(int t) {
        return switch (t) {
            case 0 -> 0.25f;
            case 1 -> 0.55f;
            case 2 -> 0.85f;
            case 3 -> 1.08f;
            default -> 1f;
        };
    }

    /** How far the leaf has swung open (degrees) at tick t: open fast at 'opens', shut together at SHUT. */
    static float swing(int t, int opens) {
        float open;
        if (t <= opens) open = 0f;
        else if (t >= opens + 3) open = 100f;
        else open = 100f * (1f - (float) Math.pow(1f - (t - opens) / 3f, 2));    // eases out
        if (t >= SHUT + 4) return 0f;
        if (t > SHUT) open *= 1f - (t - SHUT) / 4f;
        return open;
    }

    // =========================
    // A creature struck
    // =========================

    /** A little door opens right beside the creature, facing it, and the blow comes through it. */
    static void hit(ServerLevel sl, ServerPlayer p, LivingEntity target, Vec3 out) {
        float size = Math.max(.5f, Math.min(1.4f, target.getBbHeight() / 2.2f));
        Vec3 door = target.position().subtract(out.scale(target.getBbWidth() / 2 + 0.35));
        float yaw = Spells.yawOf(out);
        smallDoor(sl, door, yaw, size, DOOR_GOLD, 14);
        Vec3 middle = target.getBoundingBox().getCenter();
        Vec3 from = door.add(0, middle.y - target.getY(), 0).subtract(out.scale(0.4));
        ParticleShapes.slashBetween(sl, CUT, from, middle.add(out.scale(target.getBbWidth() / 2 + 0.9)));
        ParticleShapes.burst(sl, TWINKLE, middle, 5, 0.05, 0.14);
        ParticleShapes.burst(sl, GOLD_TWINKLE, middle, 3, 0.04, 0.1);
        ParticleShapes.burst(sl, DOOR_SPARK, middle, 4, 0.03, 0.09);
        ParticleShapes.burst(sl, MOTE, middle, 6, 0.03, 0.1);
        sound(sl, middle, ModSounds.STARS_DOOR_STEP, 0.8f, wobble(1.3f));
    }

    /**
     * Lost Coordinates: the creature's little door opens a step off, on the wrong side of the turn, and slams on nothing.
     */
    static void astray(ServerLevel sl, ServerPlayer p, LivingEntity target, Vec3 out, Vec3 round) {
        Vec3 off = target.position().add(round.scale(1.4 + ThreadLocalRandom.current().nextDouble())).add(out.scale(0.6));
        float yaw = Spells.yawOf(out);
        smallDoor(sl, off, yaw, .55f, 0xC0C8D4FF, 10);
        Vec3 middle = off.add(0, 0.6, 0);
        ParticleShapes.burst(sl, DOOR_SPARK, middle, 6, 0.04, 0.12);
        ParticleShapes.burst(sl, MOTE, middle, 4, 0.02, 0.06);
        sound(sl, middle, ModSounds.STARS_LAYER_TEAR, 0.45f, wobble(1.35f));
    }

    /** A small door that stands up, swings open, and shuts before it fades. */
    private static void smallDoor(ServerLevel sl, Vec3 at, float yaw, float size, int color, int ticks) {
        ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(color).scale(size).lifetime(ticks).fade(1, 5)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(2, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(0xF0FFFFFF).scale(size).lifetime(ticks).fade(1, 5)
                .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                .key(2, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                .key(4, ModelFx.pose().yaw(-105f), Ease.OUT)
                .key(ticks - 5, ModelFx.pose().yaw(-105f))
                .key(ticks - 2, ModelFx.pose().yaw(0f), Ease.IN);
        ParticleShapes.model(sl, frame, at, yaw, 0f, 0f);
        ParticleShapes.model(sl, leaf, at, yaw, 0f, 0f);
    }

    // =========================
    // Shared pieces
    // =========================

    private static void floor(ServerLevel sl, ModelFx picture, Vec3 ground, double radius, int color, int ticks, float spin, int delay) {
        ModelFx seal = picture.color(color).scale((float) (radius * 2.0)).delay(delay).lifetime(ticks)
                .fade(0, Math.min(10, ticks / 2)).spin(spin)
                .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                .key(6, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
        ParticleShapes.model(sl, seal, ground.add(0, 0.05, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
    }

    private static void sound(ServerLevel sl, Vec3 at, RegistryObject<SoundEvent> sound, float volume, float pitch) {
        Spells.sound(sl, at, sound.get(), volume, pitch);
    }

    private static float wobble(float pitch) {
        return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
    }
}
