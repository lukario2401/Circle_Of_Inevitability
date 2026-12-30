package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Voice: who hears what someone says or sings, and from how many mouths it sounds. For every ability that is heard rather than
 * seen: speeches, songs, orders, whispers, roars. For players and mobs, from any class:
 *
 *   for (LivingEntity one : Voice.enemiesHearing(player, sl, 20)) ...     // nearest to a mouth first
 *   for (LivingEntity one : Voice.alliesHearing(player, sl, 20)) ...
 *   Voice.hears(listener, speaker, 20)                    // is this one reached by any of the speaker's mouths
 *   Voice.loudness(listener, from, 20)                    // 0 (nothing) to 1 (at the mouth), for one sound at one spot
 *
 * What takes from it: every solid block in between takes WALL blocks off the range (WALLS_COUNTED at most; a sound goes over
 * a wall that is only two blocks high), a listener under water is reached half as far, and the deaf (status/Deafened) and
 * whoever sleeps deeply (status/Slumber: DEEP, ETERNAL) hear nothing.
 *
 *   Voice.addInner(speaker -> isAWhisperInTheHeart(speaker));   // this one's voice sounds within: walls, water, deafness, sleep do not matter
 *   Voice.addDeafRule(listener -> wearsWax(listener));          // nothing said aloud reaches this one
 *   Voice.addReach(speaker -> hasACarryingVoice(speaker) ? 4 : 0);    // blocks added to every range of this speaker
 *
 * A voice in the heart asks nothing of ears, but some minds think nothing. Voice.thinksNothing(listener) says so (asleep, or made and
 * not born): leave those out yourself where a thought must be there to be spoken to.
 *
 * Mouthpieces: a creature from whose mouth all of it sounds as well, wherever it goes (in the same world).
 *
 *   Voice.lend(speaker, creature, 3600, 2)      // for 3 minutes, 2 at a time (the oldest falls silent for a new one)
 *   Voice.mouthpieces(speaker)  Voice.isMouthpiece(creature, speaker)  Voice.speakerThrough(creature)  Voice.silence(creature)
 *   Voice.mouths(speaker, sl)                   // the speaker and their mouthpieces in this world: play a sound at each
 *   Voice.nearestMouth(speaker, listener)       // whom this listener hears
 *   Voice.addMouthListener((speaker, creature, on) -> ...)      // its look
 *
 * A creature lends its mouth to one speaker at a time. Kept in memory only. A mouthpiece falls silent when it or its speaker dies,
 * leaves or changes world (one that is in another world when it is lent stays one there: ask mouths(speaker, thatWorld)).
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Voice {
    /** Blocks of range one solid block in between costs, and how many are counted. */
    public static final double WALL = 4;
    public static final int WALLS_COUNTED = 3;
    /** What is left of the range for a listener under water. */
    public static final double UNDER_WATER = 0.5;
    /** A sound finds its way over a wall that is no more than this much higher than the heads on both sides. */
    private static final double OVER = 1.0;

    /** Told whenever a creature begins (true) or stops (false) to lend its mouth. Either may be dead or gone when it stops. */
    @FunctionalInterface
    public interface MouthListener { void changed(LivingEntity speaker, LivingEntity creature, boolean on); }

    /** One lent mouth: whose words, from whom, until when, and the worlds both were in when it was lent. */
    private record Mouth(LivingEntity speaker, LivingEntity creature, Level speakerIn, Level creatureIn, long until) {
        boolean open() {
            return speaker.isAlive() && creature.isAlive() && !speaker.isRemoved() && !creature.isRemoved()
                    && speaker.level() == speakerIn && creature.level() == creatureIn && creatureIn.getGameTime() < until;
        }
    }

    private static final List<Predicate<LivingEntity>> INNER = new ArrayList<>(), DEAF = new ArrayList<>();
    private static final List<ToDoubleFunction<LivingEntity>> REACH = new ArrayList<>();
    private static final List<MouthListener> LISTENERS = new ArrayList<>();
    /** By the creature that lends its mouth, the oldest first. */
    private static final Map<UUID, Mouth> MOUTHS = new LinkedHashMap<>();

    private Voice() {}

    // =========================
    // Rules (once, in a static block)
    // =========================

    /** This one's voice sounds in the heart: walls, water, deafness and sleep do not matter. */
    public static void addInner(Predicate<LivingEntity> speaker) { INNER.add(speaker); }
    /** Nothing said aloud reaches this one. */
    public static void addDeafRule(Predicate<LivingEntity> listener) { DEAF.add(listener); }
    private static final List<java.util.function.BiPredicate<LivingEntity, LivingEntity>> DEAF_TO = new ArrayList<>();
    /** Nothing this speaker says reaches this listener, neither the ears nor the heart: (listener, speaker). */
    public static void addDeafToRule(java.util.function.BiPredicate<LivingEntity, LivingEntity> rule) { DEAF_TO.add(rule); }
    public static boolean isDeafTo(LivingEntity listener, LivingEntity speaker) {
        for (var rule : DEAF_TO) if (rule.test(listener, speaker)) return true;
        return false;
    }
    /** Blocks added to every range of this speaker (all rules together). */
    public static void addReach(ToDoubleFunction<LivingEntity> blocks) { REACH.add(blocks); }
    public static void addMouthListener(MouthListener listener) { LISTENERS.add(listener); }

    // =========================
    // Who hears it
    // =========================

    public static boolean isInner(LivingEntity speaker) {
        for (Predicate<LivingEntity> rule : INNER) if (rule.test(speaker)) return true;
        return false;
    }

    /** A range of this speaker with everything the addReach rules give them: what the calls below use. For drawing the circle. */
    public static double reach(LivingEntity speaker, double range) {
        for (ToDoubleFunction<LivingEntity> rule : REACH) range += rule.applyAsDouble(speaker);
        return Math.max(0, range);
    }

    /** No sound gets into these ears: deaf, fast asleep, or an addDeafRule. */
    public static boolean isDeaf(LivingEntity listener) {
        if (Deafened.isDeaf(listener)) return true;
        Slumber.Kind sleep = Slumber.kind(listener);
        if (sleep == Slumber.Kind.DEEP || sleep == Slumber.Kind.ETERNAL) return true;
        for (Predicate<LivingEntity> rule : DEAF) if (rule.test(listener)) return true;
        return false;
    }

    /** There is no thought in it that could be spoken to: it sleeps, or was made and not born (status/BodyKind: CONSTRUCT). */
    public static boolean thinksNothing(LivingEntity listener) {
        return Slumber.isAsleep(listener) || listener.isSleeping() || BodyKind.of(listener) == BodyKind.CONSTRUCT;
    }

    /** 0 to 1: how loud a sound with this range, made at 'from', is for this listener (its ears, not its heart). */
    public static double loudness(LivingEntity listener, Vec3 from, double range) {
        double distance = Spells.distanceToBody(listener, from);
        if (range <= 0 || distance >= range || isDeaf(listener)) return 0;
        if (listener.isEyeInFluid(FluidTags.WATER)) range *= UNDER_WATER;
        if (distance >= range) return 0;
        range -= WALL * wallsBetween(listener.level(), from, listener.getEyePosition());
        return range <= distance ? 0 : 1 - distance / range;
    }

    /** Is it reached by the speaker or one of their mouthpieces. */
    public static boolean hears(LivingEntity listener, LivingEntity speaker, double range) {
        return listener == speaker || hearsAny(listener, speaker, range, isInner(speaker));
    }

    /** The same for a voice that is always in the heart (or never: ask 'hears'). Only the distance to the nearest mouth counts. */
    public static boolean hearsWithin(LivingEntity listener, LivingEntity speaker, double range) {
        return listener == speaker || hearsAny(listener, speaker, range, true);
    }

    /** Every enemy of the speaker that hears it, nearest to a mouth first. */
    public static List<LivingEntity> enemiesHearing(LivingEntity speaker, ServerLevel sl, double range) {
        return hearing(speaker, sl, range, isInner(speaker), Spells::enemiesAround);
    }

    /** Every friend that hears it (not the speaker). */
    public static List<LivingEntity> alliesHearing(LivingEntity speaker, ServerLevel sl, double range) {
        return hearing(speaker, sl, range, isInner(speaker), Spells::alliesAround);
    }

    /** Every enemy it reaches in the heart, whatever stands between: for a voice that is never heard with ears. */
    public static List<LivingEntity> enemiesHearingWithin(LivingEntity speaker, ServerLevel sl, double range) {
        return hearing(speaker, sl, range, true, Spells::enemiesAround);
    }

    @FunctionalInterface
    private interface Around { List<LivingEntity> of(LivingEntity caster, ServerLevel sl, Vec3 center, double radius); }

    private static List<LivingEntity> hearing(LivingEntity speaker, ServerLevel sl, double range, boolean inner, Around who) {
        double reach = reach(speaker, range);
        Map<LivingEntity, Double> found = new HashMap<>();             // who hears it, and how far from the nearest mouth
        for (LivingEntity mouth : mouths(speaker, sl)) {
            Vec3 from = mouth.getEyePosition();
            for (LivingEntity one : who.of(speaker, sl, from, reach)) {
                if (isDeafTo(one, speaker)) continue;
                double distance = Spells.distanceToBody(one, from);
                Double before = found.get(one);
                if (before != null && before <= distance) continue;
                if (before != null || inner || loudness(one, from, reach) > 0) found.put(one, distance);
            }
        }
        List<LivingEntity> result = new ArrayList<>(found.keySet());
        result.sort(Comparator.comparingDouble(found::get));
        return result;
    }

    private static boolean hearsAny(LivingEntity listener, LivingEntity speaker, double range, boolean inner) {
        if (!(listener.level() instanceof ServerLevel sl)) return false;
        if (isDeafTo(listener, speaker)) return false;
        double reach = reach(speaker, range);
        for (LivingEntity mouth : mouths(speaker, sl)) {
            Vec3 from = mouth.getEyePosition();
            if (inner ? Spells.distanceToBody(listener, from) < reach : loudness(listener, from, reach) > 0) return true;
        }
        return false;
    }

    /** How many solid blocks stand between two heads, WALLS_COUNTED at most: straight, or just over a low wall if that is clearer. */
    private static int wallsBetween(Level level, Vec3 from, Vec3 to) {
        int straight = wallsOn(level, from, to);
        if (straight == 0) return 0;
        Vec3 overFrom = from.add(0, OVER, 0), overTo = to.add(0, OVER, 0);
        if (muffles(level, BlockPos.containing(overFrom)) || muffles(level, BlockPos.containing(overTo))) return straight;
        return Math.min(straight, wallsOn(level, overFrom, overTo));
    }

    private static int wallsOn(Level level, Vec3 from, Vec3 to) {
        BlockPos first = BlockPos.containing(from), last = BlockPos.containing(to);
        int[] walls = {0};
        BlockGetter.traverseBlocks(from, to, level, (blocks, pos) -> {
            if (!pos.equals(first) && !pos.equals(last) && muffles(level, pos)) walls[0]++;
            return walls[0] >= WALLS_COUNTED ? Boolean.TRUE : null;
        }, blocks -> Boolean.FALSE);
        return walls[0];
    }

    /** A whole block of something solid. Leaves, fences, slabs and doors let a voice through. */
    private static boolean muffles(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.is(BlockTags.LEAVES) && state.isCollisionShapeFullBlock(level, pos);
    }

    // =========================
    // Mouthpieces
    // =========================

    /**
     * For so many ticks all this speaker says sounds from the creature's mouth too. 'most' at a time: the oldest falls silent for a
     * new one. Lending it again only makes it last longer. False (and nothing happens) when either is dead or it is the speaker.
     */
    public static boolean lend(LivingEntity speaker, LivingEntity creature, int ticks, int most) {
        if (speaker == creature || most <= 0 || ticks <= 0 || !speaker.isAlive() || !creature.isAlive() || speaker.level().isClientSide()) return false;
        Mouth old = MOUTHS.get(creature.getUUID());
        long until = creature.level().getGameTime() + ticks;
        if (old != null && old.open() && old.speaker == speaker) {
            MOUTHS.put(creature.getUUID(), new Mouth(speaker, creature, speaker.level(), creature.level(), Math.max(until, old.until)));
            return true;
        }
        silence(creature);
        List<LivingEntity> now = mouthpieces(speaker);
        for (int i = 0; i <= now.size() - most; i++) silence(now.get(i));
        MOUTHS.put(creature.getUUID(), new Mouth(speaker, creature, speaker.level(), creature.level(), until));
        tell(speaker, creature, true);
        return true;
    }

    /** Everyone who lends this speaker their mouth, in every world, the oldest first. */
    public static List<LivingEntity> mouthpieces(LivingEntity speaker) {
        if (MOUTHS.isEmpty()) return List.of();
        List<LivingEntity> result = new ArrayList<>();
        for (Mouth mouth : MOUTHS.values()) if (mouth.speaker == speaker && mouth.open()) result.add(mouth.creature);
        return result;
    }

    public static boolean isMouthpiece(Entity creature, LivingEntity speaker) { return speaker != null && speakerThrough(creature) == speaker; }

    /** Whose words come out of it, or null. */
    public static @Nullable LivingEntity speakerThrough(Entity creature) {
        Mouth mouth = MOUTHS.get(creature.getUUID());
        return mouth != null && mouth.creature == creature && mouth.open() ? mouth.speaker : null;
    }

    /** How long it still lends its mouth, 0 when it does not. */
    public static int mouthTicksLeft(Entity creature) {
        return speakerThrough(creature) == null ? 0 : (int) (MOUTHS.get(creature.getUUID()).until - creature.level().getGameTime());
    }

    /** Its mouth is its own again. */
    public static void silence(Entity creature) {
        Mouth mouth = MOUTHS.remove(creature.getUUID());
        if (mouth != null) tell(mouth.speaker, mouth.creature, false);
    }

    /** The speaker first (if they are in this world), then the mouthpieces in it. */
    public static List<LivingEntity> mouths(LivingEntity speaker, ServerLevel sl) {
        List<LivingEntity> result = new ArrayList<>();
        if (speaker.level() == sl) result.add(speaker);
        for (LivingEntity creature : mouthpieces(speaker)) if (creature.level() == sl) result.add(creature);
        return result;
    }

    /** The mouth nearest to this listener in its world; the speaker when there is none. */
    public static LivingEntity nearestMouth(LivingEntity speaker, LivingEntity listener) {
        if (!(listener.level() instanceof ServerLevel sl)) return speaker;
        LivingEntity nearest = Spells.nearest(mouths(speaker, sl), listener);
        return nearest == null ? speaker : nearest;
    }

    private static void tell(LivingEntity speaker, LivingEntity creature, boolean on) {
        for (MouthListener listener : LISTENERS) {
            try {
                listener.changed(speaker, creature, on);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A mouthpiece listener failed", e);
            }
        }
    }

    // =========================
    // Events
    // =========================

    // whoever died, left, changed world or has lent it long enough falls silent
    @SubscribeEvent
    public static void onVoiceServerTick(TickEvent.ServerTickEvent.Post event) {
        if (MOUTHS.isEmpty()) return;
        for (Mouth mouth : List.copyOf(MOUTHS.values())) if (!mouth.open()) silence(mouth.creature);
    }

    @SubscribeEvent
    public static void onVoiceServerStops(ServerStoppingEvent event) {
        MOUTHS.clear();
    }
}
