package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.screen.ScreenImages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lost Coordinates, a downside of the Door Uniqueness: the doors it opens do not always open where you meant.
 *
 * DoorTeleport.to(p, level, target, true) asks skew(p, target) where the bearer really steps out. A door misses with
 * MISS_CHANCE, more over long distances (MISS_PER_BLOCK, up to MISS_DISTANCE_CAP), more from the spirit world
 * (MISS_HIDDEN, and the miss lands further off), more the harder something among the stars watches you
 * (DoorWatcher's attention, MISS_PER_ATTENTION, and MISS_WATCHER_OUT while its Watcher is out), and always while the
 * Watcher has scrambled your stars (DoorWatcher.takeScrambled). A miss lands OFFSET_MIN to OFFSET_MAX blocks off the
 * mark (further for long doors); one miss in ASTRAY_CHANCE opens onto "the wrong star", up to ASTRAY_OFFSET away.
 *
 * It never puts anyone inside a block, in lava or fire, on magma, cactus, a campfire or a berry bush, in powder snow
 * or cobweb, with their head under water, outside the world border, out of the loaded world or beside lava
 * (safeSpotNear). When there is no such place near the miss, the door opens where it was aimed after all. A target in
 * open air (a step into the sky) may miss into open air; a target on the ground only misses onto ground.
 *
 * One miss in DISORIENT_CHANCE leaves the bearer dizzy when they arrive (nausea, slowness and the stars turning over
 * on their screen). The Unshadowed helmet (DoorUniqueness.exempt), creative and spectator players are spared.
 *
 * Unsealed (DoorUnsealed), doors miss more often: the chance is multiplied by DoorWatcher.unsealedScale and may climb
 * to MISS_CAP_UNSEALED instead of MISS_CAP (scaled). Where a miss lands, and how safe it is, do not change.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class DoorLostCoordinates {
    // ---- how often a door misses (chances, added up, at most MISS_CAP)
    public static final float MISS_CHANCE = .12f, MISS_PER_BLOCK = .004f, MISS_DISTANCE_CAP = .2f, MISS_HIDDEN = .15f,
            MISS_PER_ATTENTION = .002f, MISS_WATCHER_OUT = .15f, MISS_CAP = .75f;
    /** The most a door may miss while the Door is unsealed (a sealed Door stops at MISS_CAP). */
    public static final float MISS_CAP_UNSEALED = .85f;
    // ---- how far it misses (blocks)
    public static final double OFFSET_MIN = 2, OFFSET_PER_BLOCK = .08, OFFSET_MAX = 10, HIDDEN_OFFSET = 1.5, ASTRAY_OFFSET = 24;
    /** Of the misses: how many open onto the wrong star (far off), and how many leave you dizzy. */
    public static final float ASTRAY_CHANCE = .08f, DISORIENT_CHANCE = .2f;
    /** Dizziness: nausea, slowness, the turning stars on screen (ticks), and the delay after the door (ticks). */
    public static final int NAUSEA_TICKS = 20 * 6, SLOW_TICKS = 20 * 3, SWIRL_TICKS = 20 * 3, DISORIENT_DELAY = 3;
    /** How far (blocks, each way) safeSpotNear looks round a missed spot for somewhere to stand. */
    public static final int SEARCH = 4;

    private static final List<String> MISSES = List.of(
            "The door opened a few steps from where you meant.",
            "Your coordinates slipped between the stars.",
            "You stepped out of the wrong door.",
            "The keyhole turned a little too far.",
            "The stars shifted while you were between them. You are not quite where you aimed.");
    private static final List<String> ASTRAY = List.of(
            "The door opened onto the wrong star. You are far from where you meant to be.",
            "Something moved the door while you were in it. This is not the place.");
    private static final List<String> DIZZY = List.of(
            "The stars turned over while you were between them. Which way is up?",
            "You come out of the door upside down inside, and the world spins to catch up.");

    /** Players who come out dizzy, and the game time it hits them. Server only. */
    private static final Map<UUID, Long> DIZZY_AT = new HashMap<>();

    public static final UniquenessDrawback DRAWBACK = new Drawback();

    private DoorLostCoordinates() {}

    /** One way a door can come out: where, and whether it was a miss at all. */
    public record Miss(Vec3 at, boolean missed, boolean astray, boolean dizzy) {}

    // =========================
    // The contract (DoorTeleport.to calls this when useLostCoordinates)
    // =========================

    /**
     * Where 'p' really steps out of a door aimed at 'target': 'target' itself most of the time, a safe spot off the
     * mark when the door misses. Also tells Someone Is Watching that a door was opened (DoorWatcher.doorOpened).
     */
    public static Vec3 skew(ServerPlayer p, Vec3 target) {
        if (target == null || !(p.level() instanceof ServerLevel sl)) return target;
        if (!DoorWatcher.suffers(p)) return target;
        Wielder w = DoorWatcher.wielder(p);
        double distance = p.position().distanceTo(target);
        boolean resisted = w != null && Suppression.resists(p, w.uniqueness().id());
        float strength = w == null ? 1f : Math.max(0f, Math.min(1f, w.strength()));
        boolean forced = !resisted && DoorWatcher.takeScrambled(p);
        float chance = resisted ? 0f : missChance(p, distance) * strength;
        Miss miss = resisted ? new Miss(target, false, false, false) : roll(p, sl, target, distance, chance, forced, p.getRandom());
        if (miss.missed()) tell(p, w, miss);
        DoorWatcher.doorOpened(p, sl, miss.at(), distance);
        return miss.at();
    }

    /** The chance a door aimed 'distance' blocks away misses for 'p' right now (before the Door's strength). */
    public static float missChance(ServerPlayer p, double distance) {
        float chance = MISS_CHANCE + Math.min(MISS_DISTANCE_CAP, (float) distance * MISS_PER_BLOCK);
        if (DoorHidden.isHidden(p)) chance += MISS_HIDDEN;
        chance += DoorWatcher.attention(p) * MISS_PER_ATTENTION;
        if (DoorWatcher.watcherOut(p)) chance += MISS_WATCHER_OUT;
        return scaled(chance, DoorWatcher.unsealedScale(p));
    }

    /**
     * A raw miss chance made worse by an unsealed Door's 'scale' (1 = sealed: unchanged), then capped: MISS_CAP while
     * sealed, MISS_CAP_UNSEALED while unsealed.
     */
    public static float scaled(float chance, float scale) {
        if (!(scale > 1f)) return Math.min(MISS_CAP, chance);
        return Math.min(MISS_CAP_UNSEALED, chance * scale);
    }

    /**
     * Rolls one door: with 'chance' (or always when 'forced') it misses to a safe spot near 'target'. A miss that finds
     * no safe spot is no miss. Public for game tests; it never checks who carries the Door.
     */
    public static Miss roll(LivingEntity who, ServerLevel sl, Vec3 target, double distance, float chance, boolean forced, RandomSource random) {
        if (!forced && random.nextFloat() >= chance) return new Miss(target, false, false, false);
        boolean astray = random.nextFloat() < ASTRAY_CHANCE;
        double reach = astray ? ASTRAY_OFFSET : Math.min(OFFSET_MAX, OFFSET_MIN + distance * OFFSET_PER_BLOCK);
        if (!astray && DoorHidden.isHidden(who)) reach *= HIDDEN_OFFSET;
        boolean ground = grounded(sl, target);
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double r = Math.max(OFFSET_MIN, reach * (.55 + .45 * random.nextDouble()));
            Vec3 wanted = target.add(Math.cos(angle) * r, (random.nextDouble() - .5) * 2, Math.sin(angle) * r);
            Vec3 spot = safeSpotNear(who, sl, wanted, SEARCH, ground);
            if (spot != null && spot.distanceToSqr(target) >= 1.5 * 1.5)
                return new Miss(spot, true, astray, random.nextFloat() < DISORIENT_CHANCE);
            if (astray && attempt == 3) {                       // the wrong star has no room: just a near miss
                astray = false;
                reach = Math.min(OFFSET_MAX, OFFSET_MIN + distance * OFFSET_PER_BLOCK);
            }
        }
        return new Miss(target, false, false, false);
    }

    // =========================
    // Where a body may come out
    // =========================

    /**
     * The nearest spot to 'wanted' (within 'radius' blocks each way, and 3 up or down) where 'who' fits whole and comes
     * to no harm, or null. 'ground': only spots standing on something solid; else open air is fine too.
     */
    public static @Nullable Vec3 safeSpotNear(LivingEntity who, ServerLevel sl, Vec3 wanted, int radius, boolean ground) {
        BlockPos middle = BlockPos.containing(wanted);
        int[] heights = {0, 1, -1, 2, -2, 3, -3};
        for (int r = 0; r <= radius; r++) {
            Vec3 best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;   // only this ring
                    for (int dy : heights) {
                        BlockPos feet = middle.offset(dx, dy, dz);
                        Vec3 at = new Vec3(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
                        if (!safe(who, sl, feet, at, ground)) continue;
                        double d = at.distanceToSqr(wanted);
                        if (d < bestDistance) {
                            best = at;
                            bestDistance = d;
                        }
                        break;                                       // the nearest height in this column is enough
                    }
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /** True when 'who' may stand with their feet in block 'feet' (at 'at'): room, ground if asked, nothing harmful. */
    public static boolean safe(LivingEntity who, ServerLevel sl, BlockPos feet, Vec3 at, boolean ground) {
        if (!sl.hasChunkAt(feet) || !sl.hasChunkAt(feet.below()) || !sl.hasChunkAt(feet.above())) return false;
        if (!sl.getWorldBorder().isWithinBounds(feet)) return false;
        if (feet.getY() <= sl.getMinY() + 1 || feet.getY() >= sl.getMinY() + sl.getHeight() - 3) return false;
        if (!Spells.fits(who, sl, at)) return false;
        BlockState below = sl.getBlockState(feet.below());
        if (ground && !below.isFaceSturdy(sl, feet.below(), Direction.UP)) return false;
        if (harmful(below) || harmful(sl.getBlockState(feet)) || harmful(sl.getBlockState(feet.above()))) return false;
        if (!sl.getBlockState(feet.above()).getFluidState().isEmpty()) return false;     // never with the head under water
        for (Direction side : Direction.Plane.HORIZONTAL) {                                 // never beside lava
            if (lava(sl.getBlockState(feet.relative(side))) || lava(sl.getBlockState(feet.above().relative(side)))
                    || lava(sl.getBlockState(feet.below().relative(side)))) return false;
        }
        return true;
    }

    private static boolean lava(BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.LAVA);
    }

    /** Blocks nobody should come out of a door into, onto or beside. */
    public static boolean harmful(BlockState state) {
        return lava(state) || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POINTED_DRIPSTONE)
                || state.is(Blocks.COBWEB) || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL)
                || state.is(Blocks.END_GATEWAY);
    }

    /** True when there is solid ground under 'target' within 3 blocks (a door aimed at the ground, not at the sky). */
    public static boolean grounded(ServerLevel sl, Vec3 target) {
        BlockPos feet = BlockPos.containing(target);
        for (int down = 0; down <= 3; down++) {
            BlockPos below = feet.below(down + 1);
            if (!sl.hasChunkAt(below)) return false;
            if (!sl.getBlockState(below).getCollisionShape(sl, below).isEmpty()) return true;
        }
        return false;
    }

    // =========================
    // Telling the bearer
    // =========================

    private static void tell(ServerPlayer p, @Nullable Wielder w, Miss miss) {
        if (w != null) w.reveal(DRAWBACK);
        RandomSource random = p.getRandom();
        String line = miss.astray() ? ASTRAY.get(random.nextInt(ASTRAY.size())) : MISSES.get(random.nextInt(MISSES.size()));
        p.sendOverlayMessage(Component.literal(line).withStyle(miss.astray() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.BLUE));
        if (miss.dizzy() && p.level() instanceof ServerLevel sl) DIZZY_AT.put(p.getUUID(), sl.getGameTime() + DISORIENT_DELAY);
    }

    /** The dizziness after a door (also used by game tests). */
    public static void disorient(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, NAUSEA_TICKS, 0, true, true));
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 0, true, true));
        ScreenImages.showFullScreen(p, "door_lost_stars", "door/lost_stars", SWIRL_TICKS);
        DoorWatcher.hear(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, .6f);
        if (p.level() instanceof ServerLevel sl)
            sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getEyeY(), p.getZ(), 12, .6, .4, .6, .02);
        p.sendOverlayMessage(Component.literal(DIZZY.get(p.getRandom().nextInt(DIZZY.size()))).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @SubscribeEvent
    public static void onLostCoordinatesTick(TickEvent.PlayerTickEvent.Post event) {
        if (DIZZY_AT.isEmpty() || !(event.player() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
        Long at = DIZZY_AT.get(p.getUUID());
        if (at == null || sl.getGameTime() < at) return;
        DIZZY_AT.remove(p.getUUID());
        if (DoorWatcher.suffers(p)) disorient(p);
    }

    @SubscribeEvent
    public static void onLostCoordinatesLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DIZZY_AT.remove(event.getEntity().getUUID());
    }

    // =========================
    // The downside as the Uniqueness lists it
    // =========================

    private static final class Drawback implements UniquenessDrawback {
        @Override
        public Component describe() {
            return Component.literal("Lost coordinates: your doors sometimes open off target (" + Math.round(MISS_CHANCE * 100)
                    + "% and up: more over long distances, from the spirit world and while something watches you), "
                    + "never into a wall or lava. Now and then one opens onto the wrong star, or leaves you dizzy. "
                    + "Unsealed, they miss more often.");
        }

        @Override
        public void second(Wielder w) {
            DoorWatcher.remember(w);
        }

        @Override
        public void died(Wielder w) {
            DIZZY_AT.remove(w.player().getUUID());
        }
    }
}
