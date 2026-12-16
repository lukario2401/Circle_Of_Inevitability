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
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Returned to Sender (door-unsealed/CONTRACT.md, part 6; PANTS form). A shot that is about to hit someone wearing the
 * Door as leggings goes into a small Door that opens where it would have struck, and comes out of another Door a few
 * blocks in front of whoever shot it, flying straight back at them, as fast as it came (never slower than MIN_SPEED).
 *
 * What it covers: arrows, tridents, fireballs (ghast, blaze, dragon), wither skulls, wind charges, llama spit, thrown
 * potions, snowballs, eggs, firework rockets and every modded Projectile. How:
 *   - The shot never touches the bearer: the impact is skipped and the shot is replaced by an exact copy of itself
 *     (saved and loaded, as when a chunk unloads, so a potion keeps its potion and an arrow its damage and pierce)
 *     put at the exit Door. Copying is the only safe way: a projectile moved in the middle of its own hit check is put
 *     back where it was by the rest of that check.
 *   - The copy belongs to the bearer, so a kill it makes is theirs. Two exceptions keep their sender: a trident (its
 *     Loyalty still brings it home and its thrower can still pick it up) and an ender pearl (it lands at its thrower,
 *     who goes nowhere).
 *   - A returned shot is marked (RETURNED) and is never sent back again by any Door: two bearers shooting at each
 *     other cannot keep one arrow going for ever. The second Door simply lets it land.
 *   - A shot from the bearer's own side (Spells.isFriend: pets, team mates, friends) slips through the small Door and
 *     flies on harmlessly. The bearer's own shots are left alone.
 *   - Shulker bullets home in on their target whatever their owner, so they cannot be sent back: the Door swallows
 *     them. A fishing hook passes through.
 *   - If the shooter is gone, in another world or further than RETURN_RANGE, or there is no room for a Door in front of
 *     them (a wall, a ceiling), the exit Door opens just in front of the bearer instead and the shot flies back along
 *     the way it came.
 *   - At most PER_SECOND shots are sent back in one second; more than that (a dispenser wall) are swallowed by the
 *     Door, so the bearer is still not hit and the server is not flooded with copies.
 *
 * Not while the form is changing (DoorUnsealed.swapping), and not while the bearer walks the Spirit World (DoorHidden
 * already lets every shot through them there). Every number is right below.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorReturnToSender {

    private DoorReturnToSender() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks, speeds in blocks per tick)
    // =========================

    public static final double RETURN_RANGE = 128.0;  // a shooter further than this: the shot goes back the way it came
    public static final double EXIT_GAP = 3.0;        // the exit Door opens this far in front of the shooter...
    public static final double MIN_GAP = 1.2;         // ...but never closer than this to them
    public static final double FRONT_GAP = 0.9;       // the fallback exit Door: this far out from the bearer's side
    public static final double MIN_SPEED = 1.0;       // a returned shot flies at least this fast...
    public static final double MAX_SPEED = 4.0;       // ...and never faster than this
    public static final int PER_SECOND = 10;          // at most this many shots sent back per second; the rest swallowed

    /** On a returned shot (Forge persistent data, which the copy keeps): no Door sends it back again. */
    public static final String RETURNED = "circle_of_inevitability_door_returned";
    static final String WINDOW = "circle_of_inevitability_door_return_window";   // on the bearer: second it counts
    static final String COUNT = "circle_of_inevitability_door_return_count";     // ...and how many went back in it

    /** Shots that cannot be sent back: they home in whatever their owner. The Door swallows them. */
    private static final Set<EntityType<?>> SWALLOWED = Set.of(EntityTypes.SHULKER_BULLET);
    /** Shots a Door lets straight through: a fishing hook. */
    private static final Set<EntityType<?>> PASSED = Set.of(EntityTypes.FISHING_BOBBER);
    /** Shots that come back still belonging to their sender (Loyalty, pickup; a pearl taking its thrower nowhere). */
    private static final Set<EntityType<?>> KEEP_SENDER = Set.of(EntityTypes.TRIDENT, EntityTypes.ENDER_PEARL);

    /** What a Door did with a shot (tests read it from 'handle'). */
    public enum Outcome { NONE, PASSED, RETURNED, SWALLOWED }

    // =========================
    // The shot arrives
    // =========================

    /** After DoorHidden (HIGHEST): in the Spirit World every shot already flies through the bearer. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static void onDoorReturnShot(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (shot.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof ServerPlayer bearer)) return;
        Outcome outcome;
        try {
            outcome = handle(bearer, shot);
        } catch (RuntimeException | LinkageError e) {
            CircleOfInevitability.LOGGER.error("Returned to Sender failed; the shot lands as it would have", e);
            return;
        }
        if (outcome != Outcome.NONE) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /** True when a Door on this player takes shots now: leggings worn, not changing form, not in the Spirit World. */
    public static boolean active(Player bearer) {
        if (bearer == null || !bearer.isAlive() || bearer.isSpectator()) return false;
        if (DoorUnsealed.form(bearer) != DoorUnsealed.Form.PANTS || DoorUnsealed.swapping(bearer)) return false;
        try {
            return !DoorHidden.isHidden(bearer);
        } catch (RuntimeException | LinkageError e) {
            return true;
        }
    }

    /**
     * What the bearer's Door does with a shot that is hitting them, done at once. NONE: the shot lands as usual (no
     * Door, their own shot, already returned once). Anything else: the shot must not touch them (the listener skips the
     * impact); RETURNED means a copy is on its way back and the original is gone.
     */
    public static Outcome handle(ServerPlayer bearer, Projectile shot) {
        if (shot == null || shot.isRemoved() || !(bearer.level() instanceof ServerLevel sl) || shot.level() != sl) return Outcome.NONE;
        if (!active(bearer)) return Outcome.NONE;
        Entity sender = shot.getOwner();
        if (sender == bearer || (sender != null && sender.getUUID().equals(bearer.getUUID()))) return Outcome.NONE;
        if (shot.getPersistentData().getBooleanOr(RETURNED, false)) return Outcome.NONE;  // one Door was enough

        Vec3 at = shot.position();
        Vec3 came = shot.getDeltaMovement();
        if (PASSED.contains(shot.getType())
                || sender instanceof LivingEntity living && Spells.isFriend(bearer, living)) {
            DoorReturnFx.slipped(sl, bearer, at, came);
            return Outcome.PASSED;
        }
        if (SWALLOWED.contains(shot.getType()) || !spend(bearer, sl)) {
            shot.discard();
            DoorReturnFx.swallowed(sl, bearer, at, came);
            return Outcome.SWALLOWED;
        }

        Exit exit = exitFor(sl, bearer, shot, sender);
        Projectile copy = copyOf(sl, shot);
        shot.discard();
        if (copy == null) {                                                  // a shot that cannot be copied: swallowed
            DoorReturnFx.swallowed(sl, bearer, at, came);
            return Outcome.SWALLOWED;
        }
        copy.getPersistentData().putBoolean(RETURNED, true);
        if (!KEEP_SENDER.contains(copy.getType())) copy.setOwner(bearer);
        double speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, came.length()));
        copy.setPos(exit.at().x, exit.at().y - copy.getBbHeight() / 2, exit.at().z);
        copy.shoot(exit.way().x, exit.way().y, exit.way().z, (float) speed, 0f);
        copy.hurtMarked = true;
        if (!sl.addFreshEntity(copy)) {
            DoorReturnFx.swallowed(sl, bearer, at, came);
            return Outcome.SWALLOWED;
        }
        DoorReturnFx.entered(sl, bearer, at, came);
        Later.run(sl, DoorReturnFx.EXIT_DELAY, () -> DoorReturnFx.exited(sl, exit.at(), exit.way()));
        if (sender instanceof ServerPlayer shooter && shooter != bearer)
            shooter.sendOverlayMessage(Component.literal("A Door opens before you: your own shot comes back."));
        return Outcome.RETURNED;
    }

    // =========================
    // Where it comes back out
    // =========================

    /** The exit Door: where the copy appears (its middle) and the way it flies (unit). */
    record Exit(Vec3 at, Vec3 way, boolean atShooter) {}

    /**
     * In front of the shooter when it can (EXIT_GAP out toward the bearer, with room for the Door and nothing solid
     * between it and the shooter); otherwise in front of the bearer, back along the way the shot came (aimed at the
     * shooter if they are close enough to aim at).
     */
    static Exit exitFor(ServerLevel sl, LivingEntity bearer, Projectile shot, Entity sender) {
        Vec3 middle = bearer.position().add(0, bearer.getBbHeight() * 0.55, 0);
        boolean reachable = sender != null && sender.isAlive() && !sender.isRemoved() && sender.level() == sl
                && sender.position().distanceTo(bearer.position()) <= RETURN_RANGE;
        if (reachable) {
            Vec3 target = aimAt(sender);
            Vec3 toward = middle.subtract(target);
            double far = toward.length();
            if (far > 1.0E-3) {
                Vec3 u = toward.scale(1.0 / far);
                double gap = Math.max(Math.min(EXIT_GAP, far * 0.5), Math.min(MIN_GAP, far * 0.5));
                for (double g : new double[]{gap, gap * 0.66, gap * 0.4}) {
                    Vec3 door = target.add(u.scale(g + sender.getBbWidth() / 2));
                    if (open(sl, door, shot) && clear(sl, door, target, shot)) return new Exit(door, u.scale(-1), true);
                    Vec3 higher = door.add(0, 0.8, 0);
                    if (open(sl, higher, shot) && clear(sl, higher, target, shot))
                        return new Exit(higher, target.subtract(higher).normalize(), true);
                }
            }
        }
        // the fallback: a Door before the bearer, the shot going back the way it came
        Vec3 came = shot.getDeltaMovement();
        Vec3 back = came.lengthSqr() > 1.0E-6 ? came.normalize().scale(-1)
                : reachable ? aimAt(sender).subtract(middle).normalize() : bearer.getLookAngle();
        Vec3 door = middle.add(back.scale(bearer.getBbWidth() / 2 + FRONT_GAP));
        if (!open(sl, door, shot)) door = shot.position();
        Vec3 way = reachable && clear(sl, door, aimAt(sender), shot) ? aimAt(sender).subtract(door).normalize() : back;
        return new Exit(door, way, false);
    }

    /** Where to aim at a shooter: a little above the middle of their body. */
    static Vec3 aimAt(Entity sender) {
        return sender.position().add(0, sender.getBbHeight() * 0.6, 0);
    }

    /** Room for the shot at this spot (its own size), in a loaded chunk, not inside a block. */
    private static boolean open(ServerLevel sl, Vec3 middle, Projectile shot) {
        if (!sl.hasChunkAt(BlockPos.containing(middle))) return false;
        if (middle.y < sl.getMinY() || middle.y > sl.getMaxY()) return false;
        Vec3 feet = middle.subtract(0, shot.getBbHeight() / 2, 0);
        return sl.noCollision(shot, shot.getBoundingBox().move(feet.subtract(shot.position())).inflate(0.05));
    }

    /** Nothing solid between two points. */
    private static boolean clear(ServerLevel sl, Vec3 from, Vec3 to, Entity shot) {
        return sl.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot)).getType() == HitResult.Type.MISS;
    }

    /** An exact copy of the shot with a new id (null if this kind of shot will not copy). Not yet in the world. */
    static Projectile copyOf(ServerLevel sl, Projectile shot) {
        try {
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
            shot.saveWithoutId(saved);
            Entity made = shot.getType().create(sl, EntitySpawnReason.TRIGGERED);
            if (!(made instanceof Projectile copy)) {
                if (made != null) made.discard();
                return null;
            }
            copy.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), saved.buildResult()));
            copy.setUUID(UUID.randomUUID());
            return copy;
        } catch (RuntimeException e) {
            CircleOfInevitability.LOGGER.warn("Returned to Sender could not copy {}; the Door swallows it", shot.getType(), e);
            return null;
        }
    }

    /** Counts one more shot sent back this second; false when PER_SECOND went back already. */
    private static boolean spend(ServerPlayer bearer, ServerLevel sl) {
        long second = sl.getGameTime() / 20;
        var data = bearer.getPersistentData();
        if (data.getLongOr(WINDOW, -1L) != second) {
            data.putLong(WINDOW, second);
            data.putInt(COUNT, 0);
        }
        int count = data.getIntOr(COUNT, 0);
        if (count >= PER_SECOND) return false;
        data.putInt(COUNT, count + 1);
        return true;
    }

    // =========================
    // How it looks and sounds
    // =========================

    /**
     * Small Doors, the size of a shot: one swings open where the shot would have struck (facing it) and shuts behind
     * it, another opens before the shooter a moment later and the shot flies out of it. Gold-edged starlight, like
     * every Door of the key; cool blue for the leggings.
     */
    static final class DoorReturnFx {
        private DoorReturnFx() {}

        static final int EXIT_DELAY = 1;
        static final int FRAME = 0xFFFFE6B0;
        static final int PANTS_BLUE = 0xE07C8CFF;

        private static final ParticleFx SPARK = ParticleFx.of("fx/star_door")
                .color(0xFFFFE6B0).endColor(0x002A2A6E)
                .size(0.09f).endSize(0.05f).sizeRandom(0.3f)
                .lifetime(14, 6).gravity(-0.01f).friction(0.88f).glow().spin(6f).randomRotation();
        private static final ParticleFx MOTE = ParticleFx.of("fx/glow")
                .color(0xFFC8D0FF).endColor(0x007C8CFF)
                .size(0.07f).endSize(0.02f).sizeRandom(0.4f)
                .lifetime(16, 6).gravity(0f).friction(0.9f).glow();
        private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
                .color(0xFFFFFFFF).endColor(0x007C8CFF)
                .size(0.1f).endSize(0.02f).sizeRandom(0.5f)
                .lifetime(14, 6).gravity(0f).friction(0.9f).glow().spin(10f).randomRotation();

        /** The shot goes into a small Door that opens where it would have hit. */
        static void entered(ServerLevel sl, LivingEntity bearer, Vec3 at, Vec3 came) {
            Vec3 facing = facing(came, bearer);
            smallDoor(sl, at, facing, 0.55f, 10);
            ParticleShapes.burst(sl, SPARK, at, 6, 0.02, 0.07);
            ParticleShapes.burst(sl, MOTE, at, 5, 0.01, 0.05);
            Spells.sound(sl, at, ModSounds.STARS_DOOR_OPEN.get(), 0.6f, pitch(1.5f));
        }

        /** The shot flies out of a small Door before its sender. */
        static void exited(ServerLevel sl, Vec3 at, Vec3 way) {
            smallDoor(sl, at, flat(way.scale(-1), new Vec3(0, 0, 1)), 0.6f, 12);
            ParticleShapes.burst(sl, TWINKLE, at, 5, 0.03, 0.09);
            ParticleShapes.cone(sl, SPARK, at, way, 25, 6, 0.05, 0.14);
            Spells.sound(sl, at, ModSounds.STARS_INTERFERENCE_REFLECT.get(), 0.8f, pitch(1.2f));
        }

        /** A friend's shot passes through a Door that opens and shuts at once. */
        static void slipped(ServerLevel sl, LivingEntity bearer, Vec3 at, Vec3 came) {
            smallDoor(sl, at, facing(came, bearer), 0.4f, 6);
            ParticleShapes.burst(sl, MOTE, at, 3, 0.01, 0.04);
            Spells.sound(sl, at, ModSounds.STARS_DOOR_STEP.get(), 0.35f, pitch(1.7f));
        }

        /** The Door takes the shot and shuts on it. */
        static void swallowed(ServerLevel sl, LivingEntity bearer, Vec3 at, Vec3 came) {
            ModelFx shut = KeyOfStarsFx.CLOSED_DOOR.color(FRAME).scale(0.5f).lifetime(10).fade(0, 6)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(3, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
            ParticleShapes.modelFacing(sl, shut, at, facing(came, bearer));
            ParticleShapes.burst(sl, SPARK, at, 4, 0.02, 0.05);
            Spells.sound(sl, at, ModSounds.STARS_CLOSE_THE_DOOR.get(), 0.45f, pitch(1.6f));
        }

        /** A frame with its leaf swinging open and shut, 'size' of a full Door, facing 'facing'. */
        private static void smallDoor(ServerLevel sl, Vec3 middle, Vec3 facing, float size, int ticks) {
            Vec3 foot = middle.subtract(0, 0.8 * size, 0);   // the models stand on their foot
            ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(FRAME).scale(size).lifetime(ticks).fade(1, 4)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(3, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
            ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(PANTS_BLUE).scale(size).lifetime(ticks).fade(1, 4)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(3, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                    .key(5, ModelFx.pose().yaw(-100f), Ease.OUT)
                    .key(Math.max(6, ticks - 3), ModelFx.pose().yaw(-100f))
                    .key(ticks, ModelFx.pose().yaw(0f), Ease.IN);
            ParticleShapes.modelFacing(sl, frame, foot, facing);
            ParticleShapes.modelFacing(sl, leaf, foot, facing);
        }

        /** The way a Door at the bearer faces: toward where the shot came from. */
        private static Vec3 facing(Vec3 came, LivingEntity bearer) {
            return flat(came.scale(-1), flat(bearer.getLookAngle(), new Vec3(0, 0, 1)));
        }

        /** 'way' laid flat (Doors stand upright), or 'otherwise' when it points straight up or down. */
        private static Vec3 flat(Vec3 way, Vec3 otherwise) {
            Vec3 flat = new Vec3(way.x, 0, way.z);
            return flat.lengthSqr() < 1.0E-4 ? otherwise : flat.normalize();
        }

        private static float pitch(float pitch) {
            return pitch * (0.92f + ThreadLocalRandom.current().nextFloat() * 0.16f);
        }
    }
}
