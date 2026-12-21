package net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Disordered;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * Disorder (round 2 part B, the Chaos aspect; the Mentor of Disorder's gift). The mist round the holder unsettles every
 * enemy in it. Every DISORDER_EVERY_SECONDS (3 s), each enemy within DISORDER_RADIUS (12 blocks, half carried) that is
 * not in disorder already and not resting from the last one rolls DISORDER_CHANCE (20%) x the Sequence gap's scale x
 * power; at most DISORDER_MAX_PER_PULSE (3) a pulse, the nearest first. A higher-Sequence enemy rolls less, or never
 * (MistOdds). One that fails is in disorder for DISORDER_SECONDS (4 s, longer the bigger the gap), one of three kinds:
 *
 *  - TURNED: it loses track of who its enemy is and goes after the nearest other enemy of yours within DISORDER_TURN_RANGE
 *    (Taunt). With nobody to turn on it falters instead.
 *  - FALTER: DISORDER_FALTER_CHANCE (50%) of its blows go wide (Falter).
 *  - STUMBLE: its footing goes: Slowness (DISORDER_STUMBLE_AMPLIFIER) and a lurch to one side.
 *
 * Each disorder sown pays GRAY_PER_DISORDER Gray. The mark is the shared status/Disordered (kind "turned", "falter",
 * "stumble"); ScrambledPowers scrambles a disordered Beyonder more easily and ChaoticCollapse bursts one that dies.
 *
 *   DisorderAura.sow(player, target, kind)    // lays one now (no roll): true when laid
 *   DisorderAura.Hooks.kind                    // test seam: which kind a roll picks
 *
 * A boon on the sphere (.boon(DisorderAura.BOON)): Uniquenesses calls second() once a second while the sphere is on you.
 */
public final class DisorderAura implements UniquenessBoon {

    public static final DisorderAura BOON = new DisorderAura();

    /** The three disorders. */
    public enum Kind {
        TURNED("turned"), FALTER("falter"), STUMBLE("stumble");

        public final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    public static final class Hooks {
        private Hooks() {}

        /** Picks a kind for this target (weights DISORDER_WEIGHT_*). Tests fix it. */
        public static Function<LivingEntity, Kind> kind = target -> weighted();
    }

    private static final String CLOCK = "chaos_mist_disorder_clock";
    /** On a mob: game time before which it cannot be disordered again by the aura. */
    static final String REST = "circle_of_inevitability_chaos_mist_disorder_rest";

    private DisorderAura() {}

    @Override
    public Component describe() {
        return Component.literal("Disorder: every " + WhiteMistBoon.seconds(ChaosMistTuning.DISORDER_EVERY_SECONDS) + ", enemies within "
                + (int) ChaosMistTuning.DISORDER_RADIUS + " blocks may fall into disorder (" + WhiteMistBoon.percent(ChaosMistTuning.DISORDER_CHANCE)
                + ", less against higher Sequences): they turn on each other, swing wide or stumble.");
    }

    // =========================
    // The pulse
    // =========================

    @Override
    public void second(Wielder w) {
        if (!w.every(CLOCK, Math.max(1, ChaosMistTuning.DISORDER_EVERY_SECONDS))) return;
        pulse(w.player());
    }

    /** One pulse of the aura round 'player'. Returns how many fell into disorder. */
    public static int pulse(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel sl) || !MistOdds.holds(player) || player.isSpectator()) return 0;
        double radius = radius(player);
        if (radius <= 0) return 0;
        List<LivingEntity> foes = new ArrayList<>(ChaosMistKeys.enemies(player, radius));
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        long now = sl.getGameTime();
        int sown = 0;
        for (LivingEntity foe : foes) {
            if (sown >= Math.max(0, ChaosMistTuning.DISORDER_MAX_PER_PULSE)) break;
            if (Disordered.isDisordered(foe) || foe.getPersistentData().getLongOr(REST, 0L) > now) continue;
            if (!MistOdds.roll(MistOdds.chance(ChaosMistTuning.DISORDER_CHANCE, player, foe))) continue;
            if (sow(player, foe, Hooks.kind.apply(foe))) sown++;
        }
        return sown;
    }

    /** The aura's reach now: DISORDER_RADIUS held, times power carried. */
    public static double radius(ServerPlayer player) {
        return ChaosMistTuning.DISORDER_RADIUS * Math.min(1, MistOdds.power(player));
    }

    /**
     * Lays a disorder of this kind on 'target' for DISORDER_SECONDS (scaled by the gap), sown by 'player'. No roll here.
     * False when the gap leaves it untouched, or it could not be disordered.
     */
    public static boolean sow(ServerPlayer player, LivingEntity target, Kind kind) {
        return sow(player, target, kind, ChaosMistTuning.DISORDER_SECONDS);
    }

    /** As sow, for 'seconds' before the gap's scale (ChaoticCollapse sows shorter ones). */
    public static boolean sow(ServerPlayer player, LivingEntity target, Kind kind, double seconds) {
        if (target == null || !target.isAlive() || target == player || !(target.level() instanceof ServerLevel sl)) return false;
        if (Disordered.isImmune(target)) return false;
        int ticks = MistOdds.ticks(seconds, player, target);
        if (ticks <= 0) return false;
        Kind did = kind;
        if (kind == Kind.TURNED) {
            LivingEntity other = turnOnto(player, target, sl);
            if (other != null && Taunt.apply(target, other, ticks)) {
                ChaosAspectFx.turned(target, other);
            } else {
                did = Kind.FALTER;
            }
        }
        if (did == Kind.FALTER) {
            Falter.apply(target, "chaos_mist_disorder", (float) ChaosMistTuning.DISORDER_FALTER_CHANCE, ticks);
        } else if (did == Kind.STUMBLE) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, Math.max(0, ChaosMistTuning.DISORDER_STUMBLE_AMPLIFIER)));
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            Vec3 side = target.position().add(Math.cos(angle), 0, Math.sin(angle));
            Spells.push(target, side, ChaosMistTuning.DISORDER_STUMBLE_PUSH, .1);
        }
        if (!Disordered.apply(target, player, ticks, did.id)) return false;
        target.getPersistentData().putLong(REST, sl.getGameTime() + ticks + Math.max(0, ChaosMistTuning.DISORDER_REST_SECONDS) * 20L);
        ChaosAspectFx.disordered(target, did);
        MistOdds.gray(player, ChaosMistTuning.GRAY_PER_DISORDER);
        return true;
    }

    /** The nearest other enemy of the player near 'target' for it to turn on (never the player, never a friend of theirs). */
    static @Nullable LivingEntity turnOnto(ServerPlayer player, LivingEntity target, ServerLevel sl) {
        if (!(target instanceof Mob)) return null;
        double range = ChaosMistTuning.DISORDER_TURN_RANGE;
        Vec3 at = target.position();
        LivingEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (LivingEntity e : Spells.livingAround(player, sl, at, range)) {
            if (e == target || e == player || !e.isAlive() || Spells.isFriend(player, e)) continue;
            if (!ChaosMistKeys.Hooks.isEnemy.test(player, e)) continue;
            double d = e.distanceToSqr(target);
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    private static Kind weighted() {
        int t = Math.max(0, ChaosMistTuning.DISORDER_WEIGHT_TURNED), f = Math.max(0, ChaosMistTuning.DISORDER_WEIGHT_FALTER),
                s = Math.max(0, ChaosMistTuning.DISORDER_WEIGHT_STUMBLE);
        int total = t + f + s;
        if (total <= 0) return Kind.FALTER;
        int r = ThreadLocalRandom.current().nextInt(total);
        if (r < t) return Kind.TURNED;
        return r < t + f ? Kind.FALTER : Kind.STUMBLE;
    }
}
