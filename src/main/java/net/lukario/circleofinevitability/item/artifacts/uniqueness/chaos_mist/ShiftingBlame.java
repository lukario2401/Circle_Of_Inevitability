package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Graft;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoublePredicate;

/**
 * Shifting Blame (part 4 of the Chaos Mist): when at least SHIFT_MIN_GUILTY (2) foes guilty toward the holder stand
 * within SHIFT_RADIUS (12 blocks), Uncertainty may move a hit the holder takes onto the most guilty of them: the holder
 * takes nothing, and the one blamed takes the blow (a thorns hit from the holder, so no one sends it back again).
 *
 *  - Chance SHIFT_CHANCE (25%) times ChaosMist.power; at most once every SHIFT_COOLDOWN_SECONDS (4 s).
 *  - The one blamed is the most guilty other than the attacker (ties: nearest to the holder); when the attacker is
 *    the only guilty one left in reach after that, the blow goes back to the attacker itself.
 *  - The one blamed pays off SHIFT_SPENDS_STACKS of its guilt; the holder gets GRAY_PER_SHIFT Gray (times rate).
 *
 * Called by Accusation's attack listener after the attacker was accused (so the attacker's new stack counts).
 *
 *   ShiftingBlame.blamed(holder, attacker, sl)    // who would take the next shifted hit now (null: no shift possible)
 */
public final class ShiftingBlame {
    private ShiftingBlame() {}

    /** Test seam: decides a roll of this chance (true = it happens). */
    public static final class Hooks {
        private Hooks() {}

        public static DoublePredicate roll = chance -> chance > 0 && java.util.concurrent.ThreadLocalRandom.current().nextDouble() < chance;
    }

    /** When each holder's hit last moved (game time). */
    private static final Map<UUID, Long> LAST = PlayerMap.untilLogout();

    /** The foes guilty toward the holder in reach, most guilty first (friends left out). */
    public static List<LivingEntity> guiltyInReach(ServerPlayer holder, ServerLevel sl) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : Guilt.guiltyAround(holder, sl, holder.position(), ChaosMistTuning.SHIFT_RADIUS)) {
            if (!Spells.isFriend(holder, e)) out.add(e);
        }
        return out;
    }

    /** Who would take a hit moved now (the rules above), or null when fewer than SHIFT_MIN_GUILTY are guilty in reach. */
    public static @Nullable LivingEntity blamed(ServerPlayer holder, @Nullable LivingEntity attacker, ServerLevel sl) {
        List<LivingEntity> guilty = guiltyInReach(holder, sl);
        if (guilty.size() < Math.max(1, ChaosMistTuning.SHIFT_MIN_GUILTY)) return null;
        List<LivingEntity> others = new ArrayList<>(guilty);
        others.remove(attacker);
        LivingEntity pick = Guilt.mostGuilty(others, holder, holder);
        if (pick != null) return pick;
        return attacker != null && guilty.contains(attacker) ? attacker : null;
    }

    /** True while the holder's Shifting Blame waits. */
    public static boolean coolingDown(ServerPlayer holder) {
        Long last = LAST.get(holder.getUUID());
        long now = holder.level().getGameTime();
        return last != null && now >= last && now - last < Math.max(0, ChaosMistTuning.SHIFT_COOLDOWN_SECONDS) * 20L;
    }

    /** Forgets the wait (a test, or a power that resets it). */
    public static void resetCooldown(ServerPlayer holder) {
        LAST.remove(holder.getUUID());
    }

    /**
     * Maybe moves this hit ('amount' before armour) onto the most guilty foe. True when it moved: the caller cancels the
     * hit on the holder.
     */
    public static boolean tryShift(ServerPlayer holder, @Nullable LivingEntity attacker, DamageSource source, float amount, ServerLevel sl) {
        if (amount <= 0 || Graft.isSentBack(source) || coolingDown(holder)) return false;
        LivingEntity target = blamed(holder, attacker, sl);
        if (target == null) return false;
        double chance = ChaosMistTuning.SHIFT_CHANCE * Accusation.Hooks.power.applyAsDouble(holder);
        if (!Hooks.roll.test(chance)) return false;
        if (!Graft.blowBack(holder, target, (float) (amount * ChaosMistTuning.SHIFT_DAMAGE_SCALE))) return false;

        LAST.put(holder.getUUID(), sl.getGameTime());
        Guilt.spend(target, holder, Math.max(0, ChaosMistTuning.SHIFT_SPENDS_STACKS));
        Accusation.gray(holder, ChaosMistTuning.GRAY_PER_SHIFT);
        fx(sl, holder, target);
        return true;
    }

    /** A thread of white mist from the holder to the one blamed, and a puff where the blow lands. */
    private static void fx(ServerLevel sl, ServerPlayer holder, LivingEntity target) {
        Vec3 from = holder.position().add(0, holder.getBbHeight() * .6, 0);
        Vec3 to = target.position().add(0, target.getBbHeight() * .6, 0);
        int steps = (int) Math.min(24, Math.max(4, from.distanceTo(to) * 2));
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            sl.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y, at.z, 2, .05, .05, .05, 0);
        }
        sl.sendParticles(ParticleTypes.POOF, to.x, to.y, to.z, 8, .25, .3, .25, .02);
        Spells.sound(sl, to, SoundEvents.ILLUSIONER_MIRROR_MOVE, .7f, 1.3f);
    }
}
