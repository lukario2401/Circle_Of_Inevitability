package net.lukario.circleofinevitability.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * Executions: one set of rules for a power that judges: a stroke that nothing softens, "what is left below a tenth ends", an
 * end that comes for whoever it was named for. Every power that asks here agrees on who can be killed outright and who can not:
 *
 *   Executions.mayJudge(judge, one)                      // alive and an enemy; never a friend, a creative player or a spectator
 *   Executions.stroke(judge, one, 80, .12f)              // 80 that nothing softens; a boss loses 12% of its health at most
 *   Executions.finish(judge, one, .1f, .04f)             // whoever is below 10% of their health (a boss: 4%) ends
 *   Executions.end(judge, one, .3f)                      // its end, whoever it is; a boss loses 30%
 *   Executions.isBelow(judge, one, .1f, .04f)            // would finish(...) end it?
 *   Executions.resisted(judge, one)                      // 1, or less for each Sequence it stands above the judge
 *
 * All three say what became of it: SPARED (it may not be judged, or was not below the line), STRUCK, ENDED.
 *
 * THE RULES
 *  - An ordinary creature dies as an execution kills (Spells.execute, Spells.strikeTrue): no shield, ward or armour helps.
 *  - A boss never dies outright. stroke and end take at most their share of its full health and leave it at least SLIVER,
 *    however little it had. Only finish ends one, and only when it is already worn down below the boss's own line: ask it
 *    before your stroke if the stroke itself must not bring it there.
 *  - A player can always still be saved. What kills them is an ordinary killing blow that nothing softens (Spells.strikeWhole),
 *    so a totem, a DeathWard, a Substitute and every other save is asked. A player is never a boss here, however much health they have.
 *  - The strong resist (SequenceGap): for each Sequence it stands above the judge a stroke does 15% less, the boss's share and
 *    the line below which it ends are 15% smaller, down to 40%; and end is no death for them: they lose that much of their
 *    full health instead. Standing below the judge changes nothing.
 *  - Nobody is judged who is no enemy of the judge.
 *
 * A stroke is one blow. Called while another blow is landing on the same creature it lands inside that one: wait a tick
 * (Later) if you answer a blow. Held back by a FiledDamage it lands later as what it was, and is not judged a second time.
 *
 * Made for The Fate Spindle (the Judge's blade, Blade of Fate, The Last Edict). The guide: docs/SPELL_KIT.md
 */
public final class Executions {

    /** What became of the one who was judged. */
    public enum Outcome {
        /** Nothing: it may not be judged, or is not below the line. */
        SPARED,
        /** It was struck and lives: it was too much, something stopped the blow, or something saved it. */
        STRUCK,
        ENDED
    }

    /** What a stroke always leaves a boss (health points). */
    public static final float SLIVER = 1f;

    private Executions() {}

    // =========================
    // Asking
    // =========================

    /** This judge may judge this one: it lives, is an enemy (never a friend, a spectator or one who is out of the world), and can die at all. */
    public static boolean mayJudge(@Nullable LivingEntity judge, @Nullable LivingEntity one) {
        return judge != null && one != null && one != judge && one.isAlive() && !one.isRemoved() && one.level() instanceof ServerLevel
                && !(one instanceof Player player && player.getAbilities().invulnerable) && Spells.isEnemy(judge, one);
    }

    /** A boss, by these rules: never a player. */
    public static boolean isBoss(LivingEntity one) {
        return !(one instanceof Player) && Spells.isBoss(one);
    }

    /** How much of a judgement gets through to this one: all of it (1), or 15% less for each Sequence it stands above the judge (0.4 at least). */
    public static float resisted(LivingEntity judge, LivingEntity one) {
        return (float) Math.min(1, SequenceGap.scale(SequenceGap.of(judge, one)));
    }

    /** It has less than this share of its full health left (a boss: less than bossLine), the line being lower for the strong. */
    public static boolean isBelow(LivingEntity judge, LivingEntity one, float line, float bossLine) {
        return one.getHealth() < one.getMaxHealth() * (isBoss(one) ? bossLine : line) * resisted(judge, one);
    }

    /** What a stroke with this share can take from a boss now: never more than the share, and never its last SLIVER. */
    public static float mostFrom(LivingEntity judge, LivingEntity boss, float share) {
        return Math.max(0, Math.min(boss.getMaxHealth() * share * resisted(judge, boss), boss.getHealth() - SLIVER));
    }

    // =========================
    // Judging
    // =========================

    /** One stroke of 'damage' that nothing softens. A boss loses at most 'bossShare' of its full health and never dies of it. */
    public static Outcome stroke(LivingEntity judge, LivingEntity one, float damage, float bossShare) {
        if (damage <= 0 || !mayJudge(judge, one)) return Outcome.SPARED;
        return strike(judge, one, damage * resisted(judge, one), bossShare);
    }

    /**
     * Whoever is below the line ends: 'line' is a share of their full health, 'bossLine' that of a boss (0: no boss ever). SPARED:
     * nobody was, and nothing happened. STRUCK: something saved them.
     */
    public static Outcome finish(LivingEntity judge, LivingEntity one, float line, float bossLine) {
        if (!mayJudge(judge, one) || !isBelow(judge, one, line, bossLine)) return Outcome.SPARED;
        kill(judge, one);
        return outcome(one);
    }

    /** Its end has come, whatever health it has. A boss loses 'bossShare' of its full health, one who stands above the judge what they do not resist. */
    public static Outcome end(LivingEntity judge, LivingEntity one, float bossShare) {
        if (!mayJudge(judge, one)) return Outcome.SPARED;
        float through = resisted(judge, one);
        if (isBoss(one)) return strike(judge, one, mostFrom(judge, one, bossShare), bossShare);
        if (through < 1) return strike(judge, one, one.getMaxHealth() * through, 0);
        kill(judge, one);
        return outcome(one);
    }

    private static Outcome strike(LivingEntity judge, LivingEntity one, float damage, float bossShare) {
        if (one instanceof Player) Spells.strikeWhole(judge, one, damage);
        else if (isBoss(one)) DamageLimit.run(one, mostFrom(judge, one, bossShare), () -> Spells.strikeTrue(judge, one, damage));
        else Spells.strikeTrue(judge, one, damage);
        return outcome(one);
    }

    private static void kill(LivingEntity judge, LivingEntity one) {
        if (one instanceof Player) Spells.strikeWhole(judge, one, Spells.lethal(one));
        else Spells.execute(judge, one);
    }

    private static Outcome outcome(LivingEntity one) {
        return one.isAlive() ? Outcome.STRUCK : Outcome.ENDED;
    }
}
