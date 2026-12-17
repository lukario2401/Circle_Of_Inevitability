package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.key_of_stars.KeyOfStarsFx;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ModelFx.Ease;
import net.lukario.circleofinevitability.particles.fx.ParticleFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Last Exit (door-unsealed/CONTRACT.md, part 6; PANTS form). A hit that would kill someone wearing the Door as
 * leggings opens a Door under them instead: they drop through it and step out about DISTANCE blocks away, with
 * HEALTH (two hearts), once every COOLDOWN (five minutes).
 *
 * Where they come out:
 *   - "Back" is away from whatever killed them (the attacker, or the one who shot the arrow); with no attacker, behind
 *     the way they face. A fan of spots round that way is tried, nearest to DISTANCE first (straight back, then
 *     turning further aside, then nearer or further), each through DoorTeleport.safeLanding: room to stand, nothing
 *     that burns or cuts at the feet, ground under it and never the void. Dry ground is tried before water.
 *   - If nothing round them will do (they fell into the void, a lava lake, a sealed room), the last safe ground they
 *     stood on (remembered every half second while the leggings are worn, up to FAR_BACK away) is the way out.
 *   - With nowhere safe at all the Door cannot open, and they die (the five minutes are not spent).
 *
 * What it will not do, as the other death saves in the mod: nothing saves from /kill or from damage that ignores
 * every protection (except falling out of the world: the Door is the one thing that can catch that), from a strike
 * that is made to pierce wards (Spells.isPiercing), under a Decree against Resurrection, or while a Teleport root
 * holds them. Not while the form is changing (DoorUnsealed.swapping). It runs after Fate's Netherite revival and
 * Death Wards, so it is only spent when those did not hold them.
 *
 * After the exit: fire is put out, they are as still as the Door left them (no fall), a GRACE moment lets nothing
 * strike them (so the arrow behind the one that "killed" them does not finish them), and the bearer is told when the
 * Door is ready again. Every number is right below.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorLastExit {

    private DoorLastExit() {}

    // =========================
    // Settings (ticks: 20 = 1 second, distances in blocks)
    // =========================

    public static final int COOLDOWN = 5 * 60 * 20;     // once every five minutes
    public static final float HEALTH = 4f;               // they come out with two hearts
    public static final double DISTANCE = 20.0;          // about this far back
    public static final int GRACE = 20;                  // nothing strikes them this long after
    public static final int FALL_GUARD = 100;            // no fall damage this long after
    public static final double FAR_BACK = 96.0;          // the last safe ground counts if no further than this
    public static final int REMEMBER_EVERY = 10;         // the last safe ground is noted this often

    static final String READY_AT = "circle_of_inevitability_door_last_exit_ready";   // game time it can save again
    static final String TOLD = "circle_of_inevitability_door_last_exit_told";        // they were told it is ready
    static final String GRACE_UNTIL = "circle_of_inevitability_door_last_exit_grace";
    static final String SAFE_X = "circle_of_inevitability_door_last_exit_x", SAFE_Y = "circle_of_inevitability_door_last_exit_y",
            SAFE_Z = "circle_of_inevitability_door_last_exit_z", SAFE_DIM = "circle_of_inevitability_door_last_exit_dim";

    /** The ways tried round "back" (degrees aside) and the distances, in the order they are tried. */
    private static final double[] ASIDE = {0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150, 180};
    private static final double[] REACH = {DISTANCE, DISTANCE - 4, DISTANCE + 4, DISTANCE - 8, DISTANCE + 8, DISTANCE - 12};

    // =========================
    // The killing hit
    // =========================

    /**
     * HIGH, with the mod's other death saves: after Fate's revival and Death Wards (HIGHEST), so it is only spent when
     * those did not hold the bearer, and before everything that acts on a death (NORMAL and lower: drops, the
     * Uniquenesses' death bookkeeping), which a cancelled death never reaches.
     */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorLastExit(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer bearer) || !(bearer.level() instanceof ServerLevel)) return false;
        try {
            return save(bearer, event.getSource());
        } catch (RuntimeException | LinkageError e) {
            CircleOfInevitability.LOGGER.error("Last Exit failed; the bearer dies as they would have", e);
            return false;
        }
    }

    /** The moment after: the next blow of the same volley does not land. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onDoorLastExitGrace(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer bearer) || !(bearer.level() instanceof ServerLevel sl)) return false;
        if (!Timers.active(bearer, GRACE_UNTIL)) return false;
        DamageSource source = event.getSource();
        return !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /**
     * Saves the bearer from a death by 'source' if Last Exit may (see the class comment): out through a Door, HEALTH,
     * the cooldown started. True when it did (the death is then cancelled by the listener).
     */
    public static boolean save(ServerPlayer bearer, DamageSource source) {
        if (!(bearer.level() instanceof ServerLevel sl) || !may(bearer, source)) return false;
        Vec3 from = bearer.position();
        Vec3 out = wayOut(bearer, sl, source);
        if (out == null) {
            bearer.sendSystemMessage(Component.literal("Last Exit: the Door finds nowhere safe to open.").withStyle(ChatFormatting.DARK_GRAY));
            return false;
        }
        if (Decree.violate(bearer, Decree.Rule.RESURRECTION)) return false;         // counted only when it would have saved

        long now = sl.getGameTime();
        var data = bearer.getPersistentData();
        if (!bearer.isCreative()) data.putLong(READY_AT, now + COOLDOWN);
        data.putBoolean(TOLD, false);
        Timers.start(bearer, GRACE_UNTIL, GRACE);

        bearer.setHealth(Math.min(bearer.getMaxHealth(), HEALTH));
        bearer.clearFire();
        bearer.setDeltaMovement(Vec3.ZERO);
        bearer.resetFallDistance();
        boolean seen = !hidden(bearer);
        DoorLastExitFx.dropped(sl, bearer, from, seen);
        boolean went = Teleport.of(bearer).ignoringTeleportRoots().fallGuard(FALL_GUARD).goTo(sl, out);
        if (!went) {                                                         // the teleport refused after all: die
            data.remove(READY_AT);
            Timers.clear(bearer, GRACE_UNTIL);
            return false;
        }
        bearer.setDeltaMovement(Vec3.ZERO);
        bearer.hurtMarked = true;
        FallGuard.protect(bearer, FALL_GUARD);
        if (bearer.getAirSupply() < bearer.getMaxAirSupply() / 3) bearer.setAirSupply(bearer.getMaxAirSupply() / 3);
        DoorLastExitFx.cameOut(sl, bearer, out, seen);
        Entity killer = source.getEntity();
        bearer.sendSystemMessage(Component.literal("Last Exit: a Door opened under you"
                        + (killer != null && killer != bearer ? " as " + killer.getName().getString() + " struck" : "")
                        + ". Ready again in " + COOLDOWN / 1200 + " minutes.")
                .withStyle(ChatFormatting.AQUA));
        return true;
    }

    /** Leggings worn and settled, the five minutes past, and nothing forbids it (see the class comment). */
    static boolean may(ServerPlayer bearer, DamageSource source) {
        if (bearer.isRemoved() || bearer.isSpectator()) return false;
        if (DoorUnsealed.form(bearer) != DoorUnsealed.Form.PANTS || DoorUnsealed.swapping(bearer)) return false;
        if (cooldownLeft(bearer) > 0) return false;
        if (source != null) {
            if (source.is(DamageTypes.GENERIC_KILL)) return false;
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) return false;
        }
        if (Spells.isPiercing(bearer)) return false;
        return Teleport.canGo(bearer) && !Decree.forbids(bearer, Decree.Rule.RESURRECTION);
    }

    /** Ticks until Last Exit can save them again (0: ready). */
    public static int cooldownLeft(Player bearer) {
        long at = bearer.getPersistentData().getLongOr(READY_AT, 0L);
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, at - bearer.level().getGameTime()));
    }

    /** Ready at once (tests, an admin). */
    public static void reset(Player bearer) {
        var data = bearer.getPersistentData();
        data.remove(READY_AT);
        Timers.clear(bearer, GRACE_UNTIL);
        data.putBoolean(TOLD, true);
    }

    // =========================
    // Where the Door lets them out
    // =========================

    /**
     * About DISTANCE blocks back from the danger (see the class comment), dry ground first; otherwise the last safe
     * ground they stood on. Null when there is nowhere safe.
     */
    static Vec3 wayOut(ServerPlayer bearer, ServerLevel sl, DamageSource source) {
        Vec3 back = backWay(bearer, source);
        Vec3 here = bearer.position();
        boolean overVoid = here.y < sl.getMinY() + 1 || source != null && source.is(DamageTypes.FELL_OUT_OF_WORLD);
        if (!overVoid) {
            for (boolean dryOnly : new boolean[]{true, false}) {
                for (double reach : REACH) {
                    for (double aside : ASIDE) {
                        Vec3 column = here.add(back.yRot((float) Math.toRadians(aside)).scale(reach));
                        Vec3 spot = groundAt(bearer, sl, column, here.y);
                        if (spot == null || dryOnly && wet(sl, spot)) continue;
                        return spot;
                    }
                }
            }
            Vec3 wider = DoorTeleport.safeLanding(bearer, sl, here.add(back.scale(DISTANCE)), true);   // one wider look
            if (wider != null && wider.distanceTo(here) >= DISTANCE * 0.4 && DoorTeleport.safe(sl, wider)) return wider;
        }
        Vec3 remembered = lastSafe(bearer, sl);
        if (remembered != null && (overVoid || remembered.distanceTo(here) <= FAR_BACK)) {
            Vec3 spot = DoorTeleport.safeLanding(bearer, sl, remembered, true);
            if (spot != null && DoorTeleport.safe(sl, spot)) return spot;
        }
        return null;
    }

    /** Flat and of length 1: from the danger through the bearer and on; with no danger, behind them. */
    static Vec3 backWay(ServerPlayer bearer, DamageSource source) {
        Vec3 from = null;
        if (source != null) {
            Entity danger = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
            if (danger != null && danger != bearer && danger.level() == bearer.level()) from = danger.position();
            else if (source.getSourcePosition() != null) from = source.getSourcePosition();
        }
        Vec3 way = from == null ? Vec3.ZERO : bearer.position().subtract(from);
        way = new Vec3(way.x, 0, way.z);
        if (way.lengthSqr() < 1.0E-4) {
            Vec3 look = bearer.getLookAngle();
            way = new Vec3(-look.x, 0, -look.z);
        }
        if (way.lengthSqr() < 1.0E-4) way = new Vec3(0, 0, -1);
        return way.normalize();
    }

    /**
     * Safe ground in this column near the bearer's height: dropping from a little above their feet, then from higher
     * (a slope up), to the first thing to stand on (no more than 24 down). Null if none fits and is safe.
     */
    static Vec3 groundAt(ServerPlayer bearer, ServerLevel sl, Vec3 column, double nearY) {
        if (!sl.hasChunkAt(BlockPos.containing(column))) return null;
        for (double up : new double[]{1.0, 5.0, 12.0}) {
            double y = Math.min(sl.getMaxY() - 2, Math.max(sl.getMinY() + 1, nearY + up));
            Vec3 start = new Vec3(Math.floor(column.x) + 0.5, y, Math.floor(column.z) + 0.5);
            Vec3 ground = DoorTeleport.groundUnder(sl, start, 24);
            if (ground == null) continue;
            if (Teleport.fits(bearer, sl, ground) && DoorTeleport.safe(sl, ground)) return ground;
        }
        return null;
    }

    private static boolean wet(ServerLevel sl, Vec3 feet) {
        BlockPos at = BlockPos.containing(feet);
        return !sl.getFluidState(at).isEmpty() || !sl.getFluidState(at.below()).isEmpty();
    }

    // =========================
    // The last safe ground, and the notice that the Door is ready again
    // =========================

    @SubscribeEvent
    public static void onDoorLastExitTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer bearer) || !(bearer.level() instanceof ServerLevel sl)) return;
        if (bearer.tickCount % REMEMBER_EVERY != 0 || !bearer.isAlive()) return;
        boolean worn;
        try {
            worn = DoorUnsealed.form(bearer) == DoorUnsealed.Form.PANTS;
        } catch (RuntimeException | LinkageError e) {
            return;
        }
        if (!worn) return;
        if (bearer.onGround() && !bearer.isInLiquid() && !bearer.isOnFire() && DoorTeleport.safe(sl, bearer.position()))
            remember(bearer, sl, bearer.position());
        var data = bearer.getPersistentData();
        if (bearer.tickCount % 20 == 0 && data.contains(READY_AT) && !data.getBooleanOr(TOLD, true) && cooldownLeft(bearer) == 0) {
            data.putBoolean(TOLD, true);
            bearer.sendOverlayMessage(Component.literal("Last Exit is ready: the Door will catch you again.").withStyle(ChatFormatting.AQUA));
            DoorLastExitFx.ready(bearer);
        }
    }

    static void remember(Player bearer, ServerLevel sl, Vec3 feet) {
        var data = bearer.getPersistentData();
        data.putDouble(SAFE_X, feet.x);
        data.putDouble(SAFE_Y, feet.y);
        data.putDouble(SAFE_Z, feet.z);
        data.putString(SAFE_DIM, sl.dimension().toString());
    }

    /** The last safe ground they stood on in this world, or null. */
    static Vec3 lastSafe(Player bearer, ServerLevel sl) {
        var data = bearer.getPersistentData();
        if (!data.getStringOr(SAFE_DIM, "").equals(sl.dimension().toString())) return null;
        return new Vec3(data.getDoubleOr(SAFE_X, 0), data.getDoubleOr(SAFE_Y, 0), data.getDoubleOr(SAFE_Z, 0));
    }

    private static boolean hidden(ServerPlayer bearer) {
        try {
            return DoorHidden.isHidden(bearer);
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    // =========================
    // How it looks and sounds
    // =========================

    /**
     * Where they fall: a Door lies open in the floor under them, a star gate spins round it and they drop through in a
     * flash of blue (the leggings' colour). Where they come out: a Door stands open behind them, a ring of starlight
     * breaks outward and gold motes fall like the last of a totem. The 'seen' rule is DoorTeleportFx's: in the Spirit
     * World only the bearer sees and hears it.
     */
    static final class DoorLastExitFx {
        private DoorLastExitFx() {}

        static final int FRAME = 0xFFFFE6B0;
        static final int PANTS_BLUE = 0xE07C8CFF;

        private static final ParticleFx SPARK = ParticleFx.of("fx/star_door")
                .color(0xFFFFE6B0).endColor(0x002A2A6E)
                .size(0.12f).endSize(0.06f).sizeRandom(0.3f)
                .lifetime(22, 8).gravity(-0.01f).friction(0.9f).glow().spin(5f).randomRotation();
        private static final ParticleFx BLUE = ParticleFx.of("fx/glow")
                .color(0xFFC8D0FF).endColor(0x007C8CFF)
                .size(0.1f).endSize(0.02f).sizeRandom(0.4f)
                .lifetime(24, 10).gravity(0.02f).friction(0.92f).glow();
        private static final ParticleFx GOLD = ParticleFx.of("fx/glow")
                .color(0xFFFFE7A8).endColor(0x00C8962A)
                .size(0.09f).endSize(0.02f).sizeRandom(0.4f)
                .lifetime(30, 10).gravity(0.02f).friction(0.94f).glow();
        private static final ParticleFx TWINKLE = ParticleFx.of("fx/star4")
                .color(0xFFFFFFFF).endColor(0x007C8CFF)
                .size(0.14f).endSize(0.02f).sizeRandom(0.5f)
                .lifetime(20, 10).gravity(0f).friction(0.9f).glow().spin(8f).randomRotation();

        static void dropped(ServerLevel sl, ServerPlayer bearer, Vec3 at, boolean seen) {
            if (!seen) {
                for (int i = 0; i < 10; i++) ParticleShapes.spawnFor(bearer, i % 2 == 0 ? SPARK : TWINKLE, at.add(0, 1, 0).add(jitter(0.6)), jitter(0.05));
                soundFor(bearer, ModSounds.STARS_ESCAPE_TRICK.get(), 0.8f);
                return;
            }
            float yaw = bearer.getYRot();
            ModelFx floorDoor = KeyOfStarsFx.DOOR_FRAME.color(FRAME).scale(1.5f).lifetime(26).fade(0, 10)
                    .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                    .key(4, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
            ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(PANTS_BLUE).scale(1.5f).lifetime(26).fade(0, 10)
                    .key(0, ModelFx.pose().scale(0.3f).alpha(0f))
                    .key(4, ModelFx.pose().scale(1f).alpha(1f).yaw(0f), Ease.OUT_BACK)
                    .key(8, ModelFx.pose().yaw(-110f), Ease.OUT)
                    .key(20, ModelFx.pose().yaw(-110f))
                    .key(26, ModelFx.pose().yaw(0f), Ease.IN);
            Vec3 floor = at.add(0, 0.05, 0).subtract(DoorTeleportFx.ahead(yaw).scale(0.75));
            ParticleShapes.model(sl, floorDoor, floor, yaw, -90f, 0f);           // lying in the floor
            ParticleShapes.model(sl, leaf, floor, yaw, -90f, 0f);
            ModelFx gate = KeyOfStarsFx.STAR_GATE.color(0xC0C8D0FF).scale(3.4f).lifetime(24).fade(0, 12).spin(-9f)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(6, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
            ParticleShapes.model(sl, gate, at.add(0, 0.06, 0), sl.getRandom().nextFloat() * 360f, 0f, 0f);
            SpellFx.closingRing(sl, at, 2.4, 0xC07C8CFF, 10, 0);
            ParticleShapes.burst(sl, SPARK, at.add(0, 1.0, 0), 14, 0.04, 0.14);
            ParticleShapes.burst(sl, BLUE, at.add(0, 0.6, 0), 18, 0.03, 0.12);
            Spells.sound(sl, at, ModSounds.STARS_ESCAPE_TRICK.get(), 1.2f, pitch(0.9f));
            Spells.sound(sl, at, ModSounds.STARS_DOOR_OPEN.get(), 1.0f, pitch(0.7f));
        }

        static void cameOut(ServerLevel sl, ServerPlayer bearer, Vec3 at, boolean seen) {
            if (!seen) {
                for (int i = 0; i < 12; i++) ParticleShapes.spawnFor(bearer, i % 3 == 0 ? GOLD : TWINKLE, at.add(0, 1, 0).add(jitter(0.8)), jitter(0.05));
                soundFor(bearer, ModSounds.STARS_TRAVELERS_ARRIVE.get(), 0.8f);
                return;
            }
            float yaw = bearer.getYRot();
            Vec3 behind = at.subtract(DoorTeleportFx.ahead(yaw).scale(0.7));
            ModelFx frame = KeyOfStarsFx.DOOR_FRAME.color(FRAME).scale(1.6f).lifetime(30).fade(2, 10)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(4, ModelFx.pose().scale(1f).alpha(1f), Ease.OUT_BACK);
            ModelFx leaf = KeyOfStarsFx.DOOR_LEAF.color(PANTS_BLUE).scale(1.6f).lifetime(30).fade(2, 10)
                    .key(0, ModelFx.pose().scale(0.2f).alpha(0f))
                    .key(4, ModelFx.pose().scale(1f).alpha(1f).yaw(-100f), Ease.OUT_BACK)
                    .key(20, ModelFx.pose().yaw(-100f))
                    .key(26, ModelFx.pose().yaw(0f), Ease.IN);
            ParticleShapes.model(sl, frame, behind, yaw, 0f, 0f);
            ParticleShapes.model(sl, leaf, behind, yaw, 0f, 0f);
            SpellFx.shockRing(sl, at, 3.0, 0xC09DB4FF, 12, 1);
            SpellFx.risingRings(sl, at, 0.9, 2.2, 3, 0xA07C8CFF);
            ParticleShapes.burst(sl, GOLD, at.add(0, 1.2, 0), 26, 0.05, 0.2);
            ParticleShapes.burst(sl, TWINKLE, at.add(0, 1.0, 0), 10, 0.03, 0.1);
            Spells.sound(sl, at, ModSounds.STARS_TRAVELERS_ARRIVE.get(), 1.1f, pitch(1.0f));
            Later.run(sl, 5, () -> Spells.sound(sl, at, ModSounds.STARS_CLOSE_THE_DOOR.get(), 0.9f, pitch(1.0f)));
        }

        /** Only the bearer: the Door is ready again. */
        static void ready(ServerPlayer bearer) {
            Vec3 at = bearer.position().add(0, 0.2, 0);
            for (int i = 0; i < 8; i++) ParticleShapes.spawnFor(bearer, i % 2 == 0 ? TWINKLE : BLUE,
                    at.add(jitter(0.5).x, i * 0.2, jitter(0.5).z), new Vec3(0, 0.02, 0));
            soundFor(bearer, ModSounds.STARS_KEY_TURN.get(), 0.5f);
        }

        private static void soundFor(ServerPlayer bearer, net.minecraft.sounds.SoundEvent sound, float volume) {
            bearer.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                    net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                    net.minecraft.sounds.SoundSource.PLAYERS, bearer.getX(), bearer.getY(), bearer.getZ(), volume,
                    pitch(1.0f), bearer.getRandom().nextLong()));
        }

        private static float pitch(float pitch) {
            return pitch * (0.95f + ThreadLocalRandom.current().nextFloat() * 0.1f);
        }

        private static Vec3 jitter(double size) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            return new Vec3((r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size, (r.nextDouble() - 0.5) * 2 * size);
        }
    }
}
