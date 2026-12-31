package net.lukario.circleofinevitability.particles.fx;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Who gets to see and hear a display: everybody, or only certain players. A display that is written with Eyes can be shown either way
 * without being written twice, so what is hidden from the others is one word at the place where it is cast:
 * <pre>
 * static void slam(Eyes eyes, Vec3 at, float yaw) {                 // the display, once
 *     eyes.at(SHELF.run("slam", 16), at, yaw);
 *     eyes.burst(SPARK, at, 12, 0.1, 0.3);
 *     eyes.later(16, () -> eyes.sound(at, BANG, 2f, 1f));
 * }
 * slam(Eyes.all(sl), at, yaw);                                      // everybody
 * slam(Eyes.only(victim), at, yaw);                                 // only the one who stands in it
 * slam(Eyes.only(sl, thoseWhoKnow), at, yaw);                       // a door that only its owner's friends see
 * </pre>
 * It also knows the usual ways of placing a {@link ModelFx}: standing somewhere, on somebody, worn, on a head, stretched from here to there,
 * piece after piece along a way, in a ring of walls. Visual only, server side. With nobody to see it nothing is sent.
 */
public final class Eyes {

    private final ServerLevel level;
    /** null = everybody. */
    private final List<ServerPlayer> viewers;

    private Eyes(ServerLevel level, List<ServerPlayer> viewers) {
        this.level = level;
        this.viewers = viewers;
    }

    /** Everybody near enough. */
    public static Eyes all(ServerLevel sl) {
        return new Eyes(sl, null);
    }

    /** Only these players (who must be in the same world as the first of them). */
    public static Eyes only(ServerPlayer first, ServerPlayer... more) {
        List<ServerPlayer> viewers = new java.util.ArrayList<>(List.of(first));
        viewers.addAll(Arrays.asList(more));
        return new Eyes(first.level(), viewers);
    }

    /** Everybody else in this world: for what stands right before one player's own view. */
    public static Eyes allBut(ServerLevel sl, ServerPlayer one) {
        return only(sl, sl.players().stream().filter(other -> other != one).toList());
    }

    /** Only these players of this world. */
    public static Eyes only(ServerLevel sl, Collection<ServerPlayer> viewers) {
        return new Eyes(sl, List.copyOf(viewers));
    }

    public ServerLevel level() {
        return level;
    }

    /** Is it shown to everybody? */
    public boolean everybody() {
        return viewers == null;
    }

    /** The same moment in time, a little later. */
    public void later(int ticks, Runnable action) {
        Later.run(level, ticks, action);
    }

    // =========================
    // What everything else is built on
    // =========================

    /** One particle, seen up to 'far' (a model: 512 blocks) or not (32 blocks). */
    private void send(ParticleOptions particle, Vec3 at, Vec3 velocity, boolean far) {
        if (viewers == null) {
            if (far) ParticleShapes.spawnFar(level, particle, at, velocity);
            else ParticleShapes.spawn(level, particle, at, velocity);
            return;
        }
        for (ServerPlayer viewer : viewers) {
            if (viewer.level() != level) continue;
            level.sendParticles(viewer, particle, far, far, at.x, at.y, at.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
        }
    }

    // =========================
    // Models
    // =========================

    /** Standing at a spot, its front along 'yaw' (like an entity's). */
    public void at(ModelFx fx, Vec3 spot, float yaw) {
        at(fx, spot, yaw, 0f, 0f);
    }

    public void at(ModelFx fx, Vec3 spot, float yaw, float pitch, float roll) {
        send(fx.rotated(yaw, pitch, roll), spot, Vec3.ZERO, true);
    }

    /** At a spot, its front along 'direction', tipped up or down with it. */
    public void facing(ModelFx fx, Vec3 spot, Vec3 direction) {
        at(fx, spot, Spells.yawOf(direction), Spells.pitchOf(direction), 0f);
    }

    /** Stuck to somebody, 'offset' from their feet, its front along 'yaw'. */
    public void on(ModelFx fx, Entity one, Vec3 offset, float yaw) {
        send(fx.following(one, offset).rotated(yaw, 0f, 0f), one.position().add(offset), Vec3.ZERO, true);
    }

    /** Circling somebody, 'far' blocks off: it begins at the yaw 'begins' and has gone 'degrees' further round after 'ticks'. 'middle' is the centre of its way, from their feet. */
    public void circling(ModelFx fx, Entity one, Vec3 middle, float begins, float far, float degrees, int ticks) {
        // sixteen straight steps to a round: nobody sees the corners. 60 at most, a model has 64 keys
        int steps = Math.clamp((long) Math.ceil(Math.abs(degrees) / 22.5), 1, 60);
        for (int i = 0; i <= steps; i++) {
            double angle = Math.toRadians(degrees * i / steps);
            ModelFx.Pose pose = ModelFx.pose().forward((float) (far * Math.cos(angle))).right((float) (far * Math.sin(angle)));
            fx = fx.key(Math.round((float) ticks * i / steps), pose);
        }
        on(fx, one, middle, begins);
    }

    /** Stuck to somebody, 'above' blocks over their head, its front towards 'viewer' (null: where they look). */
    public void over(ModelFx fx, Entity one, double above, Entity viewer) {
        on(fx, one, new Vec3(0, one.getBbHeight() + above, 0), facingYaw(one, viewer));
    }

    /** Around somebody's body and turning with it, 'above' blocks over their feet. They do not have it in their face in first person. */
    public void worn(ModelFx fx, Entity one, double above) {
        Vec3 offset = new Vec3(0, above, 0);
        send(fx.unseenByWearer().following(one, offset).turning(), one.position().add(offset), Vec3.ZERO, true);
    }

    /** The same for something small they hold before them: they see it too. Its place before the body is its pose: .key(0, pose().forward(.8f).right(.4f)). */
    public void held(ModelFx fx, Entity one, double above) {
        Vec3 offset = new Vec3(0, above, 0);
        send(fx.following(one, offset).turning(), one.position().add(offset), Vec3.ZERO, true);
    }

    /** On somebody's head, 'above' its top (less than 0: before the face), looking where they look. */
    public void onHead(ModelFx fx, Entity one, double above) {
        send(fx.following(one, new Vec3(0, above, 0)).turningWithHead(), one.position().add(0, one.getBbHeight() + above, 0), Vec3.ZERO, true);
    }

    /**
     * On somebody's face: for a model that was drawn over the head of a person 32 units high with its feet at 0 (a mask, a smile, skin that runs). It is fitted to
     * whoever it is, sits exactly on their head and turns and nods with it. Its scale comes on top of that, so 1.05 stands off a little.
     */
    public void onFace(ModelFx fx, Entity one) {
        float size = FxPlaces.personSize(one);
        onHead(fx.scale(fx.scaleX() * size, fx.scaleY() * size, fx.scaleZ() * size), one, -one.getBbHeight());
    }

    /** Beside somebody as 'viewer' sees them, to the right of the body, 'above' blocks over their feet, its front towards the viewer: a gauge, a name plate. */
    public void beside(ModelFx fx, Entity one, Entity viewer, double gap, double above) {
        float yaw = facingYaw(one, viewer);
        Vec3 aside = Vec3.directionFromRotation(0f, yaw - 90f).scale(one.getBbWidth() / 2 + gap);
        on(fx, one, new Vec3(aside.x, above, aside.z), yaw);
    }

    /**
     * A thrown model that cannot miss: it is stuck to its target and only its keys bring it in, so its whole way moves along when they run. It ends 'above'
     * blocks over their feet after 'ticks', do the hit then. Give it frames and a lifetime a little longer than 'ticks', no movement of its own.
     */
    public void homing(ModelFx fx, Vec3 from, Entity target, double above, int ticks) {
        Vec3 way = target.position().add(0, above, 0).subtract(from);
        float yaw = way.horizontalDistance() < .1 ? target.getYRot() : Spells.yawOf(way);
        on(fx.during(0, 0, ModelFx.pose().forward((float) -way.horizontalDistance()).up((float) -way.y))
                .during(0, Math.max(1, ticks), ModelFx.pose().forward(0f).up(0f), ModelFx.Ease.IN), target, new Vec3(0, above, 0), yaw);
    }

    /** A model that is one block long and points to its front (a ray, a rope, a thread), stretched from here to there. */
    public void between(ModelFx fx, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        float length = (float) way.length();
        if (length < 1e-3f) return;
        facing(fx.scale(fx.scaleX(), fx.scaleY(), fx.scaleZ() * length), from, way);
    }

    /** A model 'long' blocks long that points to its front (a trail, footsteps), one piece after the other from here to there: 40 at most. */
    public void along(ModelFx fx, float length, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        int pieces = Math.clamp(Math.round(way.length() / length), 1, 40);
        Vec3 step = way.length() < 1e-3 ? Vec3.ZERO : way.normalize().scale(length);
        for (int i = 0; i < pieces; i++) facing(fx, from.add(step.scale(i)), way);
    }

    /** A wall piece 'width' blocks wide (its front is the inside), side by side in a ring: 48 at most, stretched so that they meet. */
    public void ringOf(ModelFx wall, Vec3 centre, double radius, float width) {
        int pieces = Math.clamp(Math.round(2 * Math.PI * radius / width), 3, 48);
        float stretch = (float) (2 * radius * Math.tan(Math.PI / pieces) / width);
        ModelFx fx = wall.scale(wall.scaleX() * stretch, wall.scaleY(), wall.scaleZ());
        for (int i = 0; i < pieces; i++) {
            float yaw = 360f * i / pieces;
            at(fx, Spells.spotAround(centre, yaw, radius), yaw + 180f);
        }
    }

    /** Takes away the models of this name that stand at a spot, before their time is up. */
    public void clear(Vec3 near, String tag) {
        if (tag != null && !tag.isEmpty()) send(ModelFx.clearingTag(tag), near, Vec3.ZERO, true);
    }

    /** ...and those that are stuck to somebody. */
    public void clear(Entity one, String tag) {
        send(ModelFx.clearing(one, tag), one.position(), Vec3.ZERO, true);
    }

    /** Moves the models of this name that stand somewhere (see ParticleShapes.moveModel): their front along 'direction'. */
    public void move(String tag, Vec3 to, Vec3 direction) {
        send(ModelFx.moving(tag, Spells.yawOf(direction), Spells.pitchOf(direction), 0f), to, Vec3.ZERO, true);
    }

    // =========================
    // Particles, lines, sounds
    // =========================

    public void particle(ParticleOptions particle, Vec3 at, Vec3 velocity) {
        send(particle, at, velocity, false);
    }

    /** Outward in every direction. */
    public void burst(ParticleOptions particle, Vec3 centre, int count, double minSpeed, double maxSpeed) {
        cone(particle, centre, Spells.UP, 360, count, minSpeed, maxSpeed);
    }

    /** Into a cone of 'degrees' around 'direction'. */
    public void cone(ParticleOptions particle, Vec3 from, Vec3 direction, double degrees, int count, double minSpeed, double maxSpeed) {
        RandomSource random = level.getRandom();
        Vec3 forward = direction.normalize();
        for (int i = 0; i < count; i++) {
            particle(particle, from, ParticleShapes.randomDirectionInCone(random, forward, degrees).scale(minSpeed + random.nextDouble() * (maxSpeed - minSpeed)));
        }
    }

    /** Strewn about a body or a spot, hardly moving. */
    public void about(ParticleOptions particle, Vec3 centre, double wide, double high, int count) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 off = new Vec3((random.nextDouble() - .5) * wide, (random.nextDouble() - .5) * high, (random.nextDouble() - .5) * wide);
            particle(particle, centre.add(off), new Vec3(0, .01 + random.nextDouble() * .02, 0));
        }
    }

    public void line(ParticleOptions particle, Vec3 from, Vec3 to, double perBlock) {
        Vec3 way = to.subtract(from);
        int count = Math.clamp((long) Math.ceil(way.length() * perBlock), 1, 400);
        for (int i = 0; i <= count; i++) particle(particle, from.add(way.scale((double) i / count)), Vec3.ZERO);
    }

    /** A flat ring, flying apart (speed over 0) or together (under 0). */
    public void ring(ParticleOptions particle, Vec3 centre, double radius, int count, double outward) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            particle(particle, centre.add(out.scale(radius)), out.scale(outward));
        }
    }

    /** A sound at a place. */
    public void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        if (viewers == null) {
            Spells.sound(level, at, sound, volume, pitch);
            return;
        }
        for (ServerPlayer viewer : viewers) if (viewer.level() == level) SpellFx.soundFor(viewer, at, sound, volume, pitch);
    }

    /** A sound that everybody who is to see this hears beside them, wherever in this world they are. */
    public void soundInTheirEars(SoundEvent sound, float volume, float pitch) {
        for (ServerPlayer viewer : viewers == null ? level.players() : viewers) SpellFx.soundFor(viewer, viewer.getEyePosition(), sound, volume, pitch);
    }

    /** The yaw that turns a model on 'one' towards 'viewer'; without one (or for themselves) it looks where they look. */
    public static float facingYaw(Entity one, Entity viewer) {
        Vec3 way = viewer == null || viewer == one ? one.getLookAngle() : viewer.position().subtract(one.position());
        return way.horizontalDistanceSqr() < 1e-6 ? one.getYRot() : Spells.yawOf(way);
    }
}
