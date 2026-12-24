package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.fate.LuckMath;
import net.lukario.circleofinevitability.fate.LuckUse;
import net.lukario.circleofinevitability.status.Disarm;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Magnified Fate: lean on a creature's next few seconds toward the misfortune its surroundings already hold. Each rule
 * is a condition on the creature and where it stands, and a small outcome; the first rule that fits wins, in order.
 * Nothing outlandish: a stumble near a cliff, a spark near lava, lightning in a storm.
 *
 *   MagnifiedFates.add("Near a cliff", (target, sl) -> ..., (target, sl, caster) -> ...);   // a new rule, one line
 *   MagnifiedFates.pick(target, sl)        // the rule that fits now (the last rule always fits)
 *   MagnifiedFates.befall(caster, target, sl)   // pick one and let it happen now; returns its name
 *
 * The rules are tried in the order they were added, the built-in ones first. The last built-in rule ("Its next attack
 * misses") always fits, so a rule added later only wins when it is more specific: add yours with addFirst to put it
 * ahead of the built-in ones.
 */
public final class MagnifiedFates {

    @FunctionalInterface
    public interface Outcome {
        void happen(LivingEntity target, ServerLevel sl, LivingEntity caster);
    }

    public record Rule(String name, BiPredicate<LivingEntity, ServerLevel> fits, Outcome outcome) {}

    private static final List<Rule> RULES = new ArrayList<>();
    public static final String MISS_NEXT = "spellkit_magnified_miss";

    static {
        add("It stumbles toward the edge", MagnifiedFates::nearDrop, (t, sl, c) -> {
            Vec3 edge = dropDirection(t, sl);
            if (edge != null) t.push(edge.x * 0.6, 0.15, edge.z * 0.6);
            t.hurtMarked = true;
        });
        add("It catches fire", (t, sl) -> nearBlock(t, sl, 3, b -> b.is(Blocks.LAVA) || b.is(Blocks.FIRE) || b.is(Blocks.MAGMA_BLOCK)
                || b.is(Blocks.SOUL_FIRE) || b.is(Blocks.CAMPFIRE)), (t, sl, c) -> t.igniteForSeconds(5));
        add("Its air runs out", (t, sl) -> t.isEyeInFluid(FluidTags.WATER), (t, sl, c) -> t.setAirSupply(0));
        add("Lightning finds it", (t, sl) -> sl.isThundering() && sl.canSeeSky(t.blockPosition().above()), (t, sl, c) -> {
            LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
            if (bolt == null) return;
            bolt.setVisualOnly(false);
            bolt.snapTo(t.position());
            sl.addFreshEntity(bolt);
        });
        add("Another monster turns on it", (t, sl) -> otherMonster(t, sl) != null, (t, sl, c) -> {
            Mob other = otherMonster(t, sl);
            if (other != null) Taunt.apply(other, t, 100);
        });
        add("It drops its weapon", (t, sl) -> !t.getMainHandItem().isEmpty(), (t, sl, c) -> Disarm.apply(t, 100));
        add("Darkness takes its sight", (t, sl) -> sl.getMaxLocalRawBrightness(t.blockPosition()) <= 4,
                (t, sl, c) -> t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0)));
        add("It trips", (t, sl) -> t.getHealth() < t.getMaxHealth() / 4,
                (t, sl, c) -> t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2)));
        add("Its next attack misses", (t, sl) -> true,
                (t, sl, c) -> t.getPersistentData().putLong(MISS_NEXT, sl.getGameTime() + 400));
    }

    private MagnifiedFates() {}

    /** A rule tried after the ones already there. */
    public static void add(String name, BiPredicate<LivingEntity, ServerLevel> fits, Outcome outcome) {
        RULES.add(new Rule(name, fits, outcome));
    }

    /** A rule tried before every other one. */
    public static void addFirst(String name, BiPredicate<LivingEntity, ServerLevel> fits, Outcome outcome) {
        RULES.addFirst(new Rule(name, fits, outcome));
    }

    public static List<Rule> rules() {
        return List.copyOf(RULES);
    }

    /** The first rule that fits this creature where it is now. */
    public static Rule pick(LivingEntity target, ServerLevel sl) {
        for (Rule rule : RULES) if (rule.fits().test(target, sl)) return rule;
        return RULES.getLast();
    }

    /** The name befall returns when the target's Luck turned its fate aside. */
    public static final String SHRUGGED = "Its luck holds";
    /** Hex a magnified fate leaves on its target (fate/FortuneBars, 0..200). */
    public static double HEX_LEFT = 5;

    /**
     * Picks the fitting rule and lets it happen now. Returns its name. The target's fate bars lean it: its Luck may turn
     * the fate aside (10% at Luck 100, 20% at 200; then nothing happens and SHRUGGED is returned), its Hex may bring a
     * second misfortune on top (up to 50% at Hex 200), and every fate that lands leaves HEX_LEFT Hex on it.
     */
    public static String befall(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        double luck = LuckUse.luck(target), hex = LuckUse.hex(target);
        if (Leaning.comes(target.getRandom(), LuckMath.ramp(luck, .001, .1, .2), target, caster)) return SHRUGGED;
        Rule rule = pick(target, sl);
        rule.outcome().happen(target, sl, caster);
        if (target.isAlive() && Leaning.comes(target.getRandom(), LuckMath.ramp(hex, .0025, .25, .5), caster, target)) {
            for (Rule other : RULES) {
                if (other == rule || other == RULES.getLast() || !other.fits().test(target, sl)) continue;
                other.outcome().happen(target, sl, caster);
                break;
            }
        }
        LuckUse.curse(target, HEX_LEFT);
        return rule.name();
    }

    /** True once (and then forgotten) when this creature's next attack was fated to miss. */
    public static boolean missesNow(LivingEntity attacker) {
        long until = attacker.getPersistentData().getLongOr(MISS_NEXT, 0L);
        if (until <= attacker.level().getGameTime()) return false;
        attacker.getPersistentData().remove(MISS_NEXT);
        return true;
    }

    // =========================
    // The surroundings
    // =========================

    private static boolean nearDrop(LivingEntity t, ServerLevel sl) {
        return t.onGround() && dropDirection(t, sl) != null;
    }

    /** The way to a drop of 4 or more blocks within 3 blocks, or null. */
    private static Vec3 dropDirection(LivingEntity t, ServerLevel sl) {
        BlockPos feet = t.blockPosition();
        for (int d = 1; d <= 3; d++) {
            for (int[] way : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                BlockPos at = feet.offset(way[0] * d, 0, way[1] * d);
                boolean open = true;
                for (int down = 0; down <= 4 && open; down++) open = sl.getBlockState(at.below(down)).isAir();
                if (open) return new Vec3(way[0], 0, way[1]);
            }
        }
        return null;
    }

    private static boolean nearBlock(LivingEntity t, ServerLevel sl, int radius,
                                     java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> which) {
        BlockPos center = t.blockPosition();
        for (BlockPos at : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 1, radius)))
            if (which.test(sl.getBlockState(at))) return true;
        return false;
    }

    private static Mob otherMonster(LivingEntity t, ServerLevel sl) {
        for (Mob mob : sl.getEntitiesOfClass(Mob.class, t.getBoundingBox().inflate(10), m -> m != t && m.isAlive() && m instanceof Enemy))
            return mob;
        return null;
    }
}
