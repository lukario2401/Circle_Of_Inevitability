package net.lukario.circleofinevitability.particles.fx;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Spawn particles in shapes. Works with ParticleFx AND vanilla particles (ParticleTypes.FLAME, ...),
 * and from server code (sent to nearby players) or client code (spawned locally).
 *
 *   ParticleShapes.cone(sl, GOLD_SPARK, player.getEyePosition(), player.getLookAngle(), 60, 100, 0.4, 0.8);
 *   ParticleShapes.burst(sl, GOLD_SPARK, target.position(), 40, 0.1, 0.3);
 *   ParticleShapes.line(sl, GOLD_SPARK, from, to, 4);
 *   ParticleShapes.ring(sl, GOLD_SPARK, center, 3.0, 40, 0.0);
 *   ParticleShapes.sphere(sl, GOLD_SPARK, center, 2.0, 80);
 *   ParticleShapes.spiral(sl, GOLD_SPARK, feet, 4, 150, 0.5, 4.0, 0.8, 0.1);          // swirling galaxy
 *   ParticleShapes.slash(sl, SWING, target.getBoundingBox().getCenter(), player);   // SlashFx trails
 *   ParticleShapes.slashBetween(sl, CUT, from, to);                                 // straight cut from A to B
 *   ParticleShapes.alongSlash(sl, SPLINTER, SWING, center, yaw, 0, 0, 6, 20, 0.08, 0.03); // splinters breaking off a slash
 *   ParticleShapes.model(sl, HAMMER, grip, player.getYRot(), 0, 0);                 // 3D model effect (ModelFx)
 *   ParticleShapes.modelOn(sl, CRYSTALS, mob, Vec3.ZERO, 0, 0, 0);                  // 3D model stuck to an entity
 *   ParticleShapes.modelOnTurning(sl, WING, player, shoulders, 0, 0, 0);            // ...that also turns with it (worn)
 *   ParticleShapes.modelAlong(sl, SPEAR, from, player.getLookAngle());              // 3D model pointing along a direction
 *   ParticleShapes.clearModels(sl, mob, "ice");                                     // remove the models tagged "ice" from it
 *
 * For effects in steps (this now, that 5 ticks later) use combat.Later.run(serverLevel, 5, () -> ...).
 *
 * Speeds are in blocks per tick. With friction 1 and no gravity a particle travels
 * speed * lifetime blocks, so for a 10 block cone with a 20 tick particle use speed 0.5.
 */
public final class ParticleShapes {

    private ParticleShapes() {}

    /** One particle at an exact position with an exact velocity. Everything else is built on this. */
    public static void spawn(Level level, ParticleOptions particle, Vec3 position, Vec3 velocity) {
        if (level instanceof ServerLevel serverLevel) {
            // count 0 = vanilla's "use the offset as the exact velocity" mode
            serverLevel.sendParticles(particle, position.x, position.y, position.z, 0,
                    velocity.x, velocity.y, velocity.z, 1.0);
        } else {
            level.addParticle(particle, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        }
    }

    /** Standing still at a position. */
    public static void spawn(Level level, ParticleOptions particle, Vec3 position) {
        spawn(level, particle, position, Vec3.ZERO);
    }

    /**
     * Like spawn(...), but sent to every player within 512 blocks instead of 32.
     * 3D models are played with this, so big ones (a meteor, a falling blade) are seen from far away.
     */
    public static void spawnFar(Level level, ParticleOptions particle, Vec3 position, Vec3 velocity) {
        if (level instanceof ServerLevel serverLevel) {
            for (ServerPlayer viewer : serverLevel.players()) {
                // 26.2: the old long-distance flag is now two (overrideLimiter = 512-block range, alwaysShow =
                // ignore the client's particle setting); in 1.21 the one flag did both, so both are true
                serverLevel.sendParticles(viewer, particle, true, true, position.x, position.y, position.z, 0,
                        velocity.x, velocity.y, velocity.z, 1.0);
            }
        } else {
            level.addParticle(particle, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        }
    }

    /** Like spawn(...), but only 'viewer' sees it (a trail only the hunter sees, a mark only its owner sees). */
    public static void spawnFor(ServerPlayer viewer, ParticleOptions particle, Vec3 position, Vec3 velocity) {
        if (!(viewer.level() instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(viewer, particle, false, false, position.x, position.y, position.z, 0,
                velocity.x, velocity.y, velocity.z, 1.0);
    }

    /**
     * Sprays particles from origin into a cone around direction.
     * @param angleDegrees full opening angle of the cone (90 = 45 degrees to each side)
     * @param minSpeed/maxSpeed each particle gets a random speed in this range (different speeds fill the cone)
     */
    public static void cone(Level level, ParticleOptions particle, Vec3 origin, Vec3 direction,
                            double angleDegrees, int count, double minSpeed, double maxSpeed) {
        RandomSource random = level.getRandom();
        Vec3 forward = direction.normalize();
        for (int i = 0; i < count; i++) {
            Vec3 dir = randomDirectionInCone(random, forward, angleDegrees);
            double speed = minSpeed + random.nextDouble() * (maxSpeed - minSpeed);
            spawn(level, particle, origin, dir.scale(speed));
        }
    }

    /** Explodes outward in every direction. */
    public static void burst(Level level, ParticleOptions particle, Vec3 center, int count,
                             double minSpeed, double maxSpeed) {
        cone(level, particle, center, new Vec3(0, 1, 0), 360, count, minSpeed, maxSpeed);
    }

    /** Still particles along a straight line. perBlock = how many per block of length. */
    public static void line(Level level, ParticleOptions particle, Vec3 from, Vec3 to, double perBlock) {
        Vec3 delta = to.subtract(from);
        int count = Math.max(1, (int) Math.ceil(delta.length() * perBlock));
        for (int i = 0; i <= count; i++) {
            spawn(level, particle, from.add(delta.scale((double) i / count)));
        }
    }

    /**
     * Flat horizontal circle. outwardSpeed > 0 makes it expand like a shockwave,
     * negative pulls inward, 0 stays still.
     */
    public static void ring(Level level, ParticleOptions particle, Vec3 center, double radius, int count,
                            double outwardSpeed) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            spawn(level, particle, center.add(out.scale(radius)), out.scale(outwardSpeed));
        }
    }

    /**
     * Flat spiral "galaxy" of particles around center (lying horizontally).
     * @param arms        number of spiral arms
     * @param count       particles in total
     * @param turns       how far each arm winds around from the inside to the outside (1 = a full circle)
     * @param swirlSpeed  blocks per tick at the outer edge, sideways around the center (0 = still,
     *                    negative = the other way). Particles move in straight lines, so it swirls outward.
     */
    public static void spiral(Level level, ParticleOptions particle, Vec3 center, int arms, int count,
                              double innerRadius, double outerRadius, double turns, double swirlSpeed) {
        RandomSource random = level.getRandom();
        arms = Math.max(1, arms);
        double phase = random.nextDouble() * Math.PI * 2; // every spiral starts at a different angle
        for (int i = 0; i < count; i++) {
            int arm = i % arms;
            double along = random.nextDouble(); // 0 = inside, 1 = outside
            double radius = innerRadius + (outerRadius - innerRadius) * along + (random.nextDouble() - 0.5) * 0.3;
            double angle = phase + Math.PI * 2 * ((double) arm / arms + turns * along) + (random.nextDouble() - 0.5) * 0.2;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 sideways = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            double speed = swirlSpeed * radius / Math.max(outerRadius, 0.001);
            spawn(level, particle, center.add(out.scale(radius)), sideways.scale(speed));
        }
    }

    /** Still particles spread over the surface of a sphere. */
    public static void sphere(Level level, ParticleOptions particle, Vec3 center, double radius, int count) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 dir = randomDirectionInCone(random, new Vec3(0, 1, 0), 360);
            spawn(level, particle, center.add(dir.scale(radius)));
        }
    }

    /**
     * Plays a SlashFx at center. yaw/pitch/roll (degrees) are added to the slash's own rotation,
     * so a preset like .rotation(0, 0, -40) keeps its tilt whichever way it's played.
     */
    public static void slash(Level level, SlashFx slash, Vec3 center, float yaw, float pitch, float roll) {
        spawn(level, slash.rotated(yaw, pitch, roll), center);
    }

    /** Plays a SlashFx at center, turned the way the entity is facing (left/right only). */
    public static void slash(Level level, SlashFx slash, Vec3 center, Entity facing) {
        slash(level, slash, center, facing.getYRot(), 0f, 0f);
    }

    /**
     * A straight SlashFx.line(...) from one point to another: it draws itself from 'from' toward 'to'.
     * Sets the length and direction for you (the preset's own radius and rotation are ignored).
     */
    public static void slashBetween(Level level, SlashFx line, Vec3 from, Vec3 to) {
        slashBetween(level, line, from, to, Vec3.ZERO);
    }

    /**
     * Same, and 'across' says which way the width lies. Only matters for .flat() lines, e.g. a sideways
     * vector makes a flat line lie on the ground like a crack. Vec3.ZERO = don't care.
     */
    public static void slashBetween(Level level, SlashFx line, Vec3 from, Vec3 to, Vec3 across) {
        if (from.distanceToSqr(to) < 1.0E-8) return;
        spawn(level, between(line, from, to, across), from.add(to).scale(0.5));
    }

    /** The line that slashBetween plays, to be put in the middle between the two points (for spawnFor). The points must not be the same. */
    public static SlashFx between(SlashFx line, Vec3 from, Vec3 to, Vec3 across) {
        Vec3 delta = to.subtract(from);
        double length = Math.max(1.0E-4, delta.length());
        Vec3 dir = delta.scale(1.0 / length);

        // the slash's 'forward' must be perpendicular to the line; its 'right' then becomes the line itself
        Vec3 forward = dir.cross(across);
        if (forward.lengthSqr() < 1.0E-8) {
            forward = dir.cross(Math.abs(dir.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
        }
        forward = forward.normalize();
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1, Math.min(1, forward.y))));
        float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));

        double yawRad = Math.toRadians(yaw);
        Vec3 flatRight = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));
        Vec3 flatUp = flatRight.cross(Vec3.directionFromRotation(pitch, yaw)).normalize();
        float roll = (float) Math.toDegrees(Math.atan2(dir.dot(flatUp), dir.dot(flatRight)));

        return line.rotation(yaw, pitch, roll).radius((float) (length / 2));
    }

    /**
     * Spawns particles along a slash's path, e.g. splinters breaking off it. Pass the same slash, center and
     * yaw/pitch/roll you played it with.
     * @param ticksIn      how long the slash has been visible (only matters if it spins)
     * @param outwardSpeed pushes them away from the arc's center (lines: off to either side), blocks per tick
     * @param randomSpeed  extra random kick in any direction
     */
    public static void alongSlash(Level level, ParticleOptions particle, SlashFx slash, Vec3 center,
                                  float yaw, float pitch, float roll, float ticksIn, int count,
                                  double outwardSpeed, double randomSpeed) {
        SlashFx fx = slash.rotated(yaw, pitch, roll);
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++) {
            float t = random.nextFloat();
            Vec3 out = fx.outwardAt(t, ticksIn);
            if (fx.shape() == SlashFx.Shape.LINE && random.nextBoolean()) out = out.scale(-1);
            Vec3 position = center.add(fx.pointAt(t, ticksIn))
                    .add(out.scale((random.nextDouble() - 0.5) * fx.widthBlocks() * 0.6)); // anywhere across its width
            Vec3 kick = randomDirectionInCone(random, out, 360).scale(random.nextDouble() * randomSpeed);
            spawn(level, particle, position, out.scale(outwardSpeed * (0.5 + random.nextDouble())).add(kick));
        }
    }

    // =========================
    // 3D model effects (ModelFx)
    // =========================

    /**
     * Plays a ModelFx with its pivot at position. yaw/pitch/roll (degrees) are added to the effect's own
     * rotation; yaw = the direction its front faces, like an entity's yaw.
     */
    public static void model(Level level, ModelFx model, Vec3 position, float yaw, float pitch, float roll) {
        spawnFar(level, model.rotated(yaw, pitch, roll), position, Vec3.ZERO);
    }

    /** Plays a ModelFx at position, facing the way the entity faces (left/right only). */
    public static void model(Level level, ModelFx model, Vec3 position, Entity facing) {
        model(level, model, position, facing.getYRot(), 0f, 0f);
    }

    /**
     * A ModelFx stuck to an entity: it moves with it and disappears when the entity dies or unloads.
     * offset = from the entity's feet, in world directions (not turned with the entity).
     */
    public static void modelOn(Level level, ModelFx model, Entity entity, Vec3 offset, float yaw, float pitch, float roll) {
        spawnFar(level, model.following(entity, offset).rotated(yaw, pitch, roll), entity.position().add(offset), Vec3.ZERO);
    }

    /**
     * A ModelFx WORN by an entity: stuck to it like modelOn, and it also turns when the entity turns its body
     * (wings on a back, a shield on an arm). It keeps turning in the air and while flying.
     * For what is worn on the head use modelOnHead below: that one follows the head, not the body.
     * yaw is counted from the way the body faces: 0 = the model's front looks the way the entity does,
     * 180 = it looks backward. offset = from the entity's feet; it does not turn, so use it for the height and
     * put anything sideways in the model's keys (pose().right(...), pose().forward(...)), which do turn.
     */
    public static void modelOnTurning(Level level, ModelFx model, Entity entity, Vec3 offset, float yaw, float pitch, float roll) {
        spawnFar(level, model.following(entity, offset).turning().rotated(yaw, pitch, roll), entity.position().add(offset), Vec3.ZERO);
    }

    /**
     * A ModelFx worn on the HEAD of an entity (a crown, a halo, horns, a mask): it sits on top of the head and
     * looks where the head looks, left and right and up and down. 'above' = blocks above the top of the head:
     * 0 = it rests on it, 0.4 = it floats over it, a negative number brings it down in front of the face.
     * It follows the head when the wearer sneaks, and the wearer does not see it in first person.
     * yaw is counted from the way the head looks, as with modelOnTurning.
     */
    public static void modelOnHead(Level level, ModelFx model, Entity entity, double above, float yaw, float pitch, float roll) {
        Vec3 offset = new Vec3(0, above, 0);
        spawnFar(level, model.following(entity, offset).turningWithHead().rotated(yaw, pitch, roll),
                entity.position().add(0, entity.getBbHeight() + above, 0), Vec3.ZERO);
    }

    /**
     * A ModelFx held out in front of an entity's eyes, its TOP (up in Blockbench, as for modelAlong and Shot)
     * pointing where it looks, and turning with its look: a lance someone rides (combat/Transit), a beam
     * being aimed. 'ahead' = blocks in front of the eyes, 'below' = blocks under the line of sight (so the
     * crosshair stays clear). The entity sees it too in first person.
     * Give the model a tag to take it away early: clearModels(level, entity, "my_tag").
     */
    public static void modelInFront(Level level, ModelFx model, Entity entity, double ahead, double below) {
        double eyeBelowTop = entity.getBbHeight() - entity.getEyeHeight();
        // tipped forward 90 degrees: the model's top looks along the line of sight, so up(...) is "ahead" and
        // forward(...) is "down" (see ModelFxRenderer: rotateX(-pitch) turns the model's -Z to straight down)
        ModelFx held = model.key(0, ModelFx.pose().up((float) ahead).forward((float) below)).seenByWearer();
        modelOnHead(level, held, entity, -eyeBelowTop, 0f, 90f, 0f);
    }

    /**
     * Plays a ModelFx with its top (up in Blockbench) pointing along 'direction': spears, arrows, meteors...
     * In its keys, up(...) then moves it along that direction, so .key(10, ModelFx.pose().up(20)) flies
     * 20 blocks that way in 10 ticks.
     */
    public static void modelAlong(Level level, ModelFx model, Vec3 position, Vec3 direction) {
        Vec3 dir = direction.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = 90f - (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
        model(level, model, position, yaw, pitch, 0f);
    }

    /**
     * Plays a ModelFx with its FRONT (north in Blockbench: a beak, a face) looking along 'direction', tipped up or
     * down with it: a bird, a ghost, a fish that flies that way. (modelAlong is for models that point with their top.)
     */
    public static void modelFacing(Level level, ModelFx model, Vec3 position, Vec3 direction) {
        model(level, model, position, facingYaw(direction), facingPitch(direction), 0f);
    }

    // =========================
    // Models only one player sees (a mark only its owner sees, what True Sight shows)
    // =========================

    /**
     * Like model(...), but only 'viewer' sees it: an eye over a watched enemy, a picture only the caster sees.
     * Models are drawn through nothing, so for that player it shows wherever it is in sight range.
     */
    public static void modelFor(ServerPlayer viewer, ModelFx model, Vec3 position, float yaw, float pitch, float roll) {
        if (!(viewer.level() instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(viewer, model.rotated(yaw, pitch, roll), true, true, position.x, position.y, position.z,
                0, 0.0, 0.0, 0.0, 1.0);
    }

    /** Like modelOn(...) (stuck to an entity, going where it goes), but only 'viewer' sees it. */
    public static void modelOnFor(ServerPlayer viewer, ModelFx model, Entity entity, Vec3 offset, float yaw, float pitch, float roll) {
        if (!(viewer.level() instanceof ServerLevel serverLevel)) return;
        Vec3 at = entity.position().add(offset);
        serverLevel.sendParticles(viewer, model.following(entity, offset).rotated(yaw, pitch, roll), true, true,
                at.x, at.y, at.z, 0, 0.0, 0.0, 0.0, 1.0);
    }

    // =========================
    // Models the server moves (a homing raven, a ghost that chases someone: see combat/Seeker)
    // =========================

    /**
     * Moves the models that are NOT stuck to an entity and were given this tag (ModelFx.tag) to 'position',
     * turned to yaw/pitch/roll. They glide there during the next tick, like an entity, so calling this every
     * tick makes them fly smoothly along any path the server works out:
     *   String tag = "my_ghost_" + UUID.randomUUID();
     *   ParticleShapes.modelFacing(sl, GHOST.tag(tag).lifetime(200), from, direction);   // once
     *   ParticleShapes.moveModelFacing(sl, tag, where, heading);                          // every tick after that
     *   ParticleShapes.clearModels(sl, where, tag);                                        // when it is done
     * Their keys and frames keep playing while they move (wings keep beating). Give each model its own tag.
     */
    public static void moveModel(Level level, String tag, Vec3 position, float yaw, float pitch, float roll) {
        if (tag == null || tag.isEmpty()) return;                    // no tag would mean nothing to move
        spawnFar(level, ModelFx.moving(tag, yaw, pitch, roll), position, Vec3.ZERO);
    }

    /** moveModel for a model played with modelFacing: its front looks along 'direction'. */
    public static void moveModelFacing(Level level, String tag, Vec3 position, Vec3 direction) {
        moveModel(level, tag, position, facingYaw(direction), facingPitch(direction), 0f);
    }

    /** moveModel for a model played with modelAlong: its top points along 'direction'. */
    public static void moveModelAlong(Level level, String tag, Vec3 position, Vec3 direction) {
        Vec3 dir = direction.normalize();
        float pitch = 90f - (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
        moveModel(level, tag, position, facingYaw(dir), pitch, 0f);
    }

    /** The yaw (like an entity's) that looks along this direction. */
    private static float facingYaw(Vec3 direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    /** The pitch (like an entity's: + = looking down) that looks along this direction. */
    private static float facingPitch(Vec3 direction) {
        double length = direction.length();
        if (length < 1.0e-6) return 0f;
        return (float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, direction.y / length))));
    }

    /** Removes every ModelFx stuck to this entity (for everyone who can see it). */
    public static void clearModels(Level level, Entity entity) {
        spawnFar(level, ModelFx.clearing(entity), entity.position(), Vec3.ZERO);
    }

    /**
     * Removes only the models stuck to this entity that were given this tag: MODEL.tag("ice").
     * Use it when several effects can sit on the same entity (ice, a mark, a puppet's strings...) so that
     * ending one of them does not wipe the others.
     */
    public static void clearModels(Level level, Entity entity, String tag) {
        spawnFar(level, ModelFx.clearing(entity, tag), entity.position(), Vec3.ZERO);
    }

    /**
     * Removes the models that are NOT stuck to an entity and were given this tag, before their time is up:
     *   String tag = "my_skull_" + UUID.randomUUID();                // its own tag for every cast
     *   ParticleShapes.model(sl, SKULL.tag(tag), from, yaw, 0f, 0f);
     *   ...
     *   ParticleShapes.clearModels(sl, where, tag);                  // it hit something: gone
     * 'position' is only where the message is sent from (players within 512 blocks get it).
     */
    public static void clearModels(Level level, Vec3 position, String tag) {
        if (tag == null || tag.isEmpty()) return;                    // no tag would mean every model there is
        spawnFar(level, ModelFx.clearingTag(tag), position, Vec3.ZERO);
    }

    /** Random unit vector at most angleDegrees/2 away from forward (uniform over the cone). */
    public static Vec3 randomDirectionInCone(RandomSource random, Vec3 forward, double angleDegrees) {
        double halfAngle = Math.toRadians(Math.min(angleDegrees, 360) / 2.0);
        double cosMin = Math.cos(halfAngle);
        double cosTheta = 1 - random.nextDouble() * (1 - cosMin);
        double sinTheta = Math.sqrt(Math.max(0, 1 - cosTheta * cosTheta));
        double phi = random.nextDouble() * Math.PI * 2;

        // two directions perpendicular to forward
        Vec3 helper = Math.abs(forward.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = forward.cross(helper).normalize();
        Vec3 up = right.cross(forward).normalize();

        return forward.scale(cosTheta)
                .add(right.scale(sinTheta * Math.cos(phi)))
                .add(up.scale(sinTheta * Math.sin(phi)));
    }
}
