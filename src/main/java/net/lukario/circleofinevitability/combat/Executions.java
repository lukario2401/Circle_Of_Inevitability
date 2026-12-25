package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingUseTotemEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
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
 *    so a totem, a DeathWard, a Substitute and every other save is asked. And a save is worth something: whoever one has just kept
 *    alive (justSaved, a second) is not below any line, though a totem leaves them half a heart. A player is never a boss here,
 *    however much health they have.
 *  - The strong resist (SequenceGap): for each Sequence it stands above the judge a stroke does 15% less, the boss's share and
 *    the line below which it ends are 15% smaller, down to 40%; and end is no death for them: they lose that much of their
 *    full health instead. Standing below the judge changes nothing.
 *  - Nobody is judged who is no enemy of the judge.
 *
 * A stroke is one blow. Called while another blow is landing on the same creature it lands inside that one: wait a tick
 * (Later) if you answer a blow. Held back by a FiledDamage it lands later as what it was, and is not judged a second time; a boss's then
 * brings no more than its share, for the cap on it is gone by the time it lands.
 *
 * Made for The Fate Spindle (the Judge's blade, Blade of Fate, The Last Edict). The guide: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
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

    /** After a save, finish leaves a player alone for so long (ticks). */
    public static final int SAVED_TICKS = 20;
    /** When something last kept a player from dying (game time). */
    private static final PlayerMap<Long> SAVED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private Executions() {}

    // =========================
    // Asking
    // =========================

    /** This judge may judge this one: it lives, is an enemy (never a friend, a spectator or one who is out of the world), and can die at all. */
    public static boolean mayJudge(@Nullable LivingEntity judge, @Nullable LivingEntity one) {
        return judge != null && one != null && one != judge && one.isAlive() && !one.isRemoved() && one.level() instanceof ServerLevel
                && !(one instanceof Player player && player.getAbilities().invulnerable) && Spells.isEnemy(judge, one);
    }

    /** A boss, by these rules: never a player, and one whose full health was cut down (a scar, a drain) is a boss still. */
    public static boolean isBoss(LivingEntity one) {
        return !(one instanceof Player) && (Spells.isBoss(one) || wholeHealth(one) > Spells.BOSS_HEALTH);
    }

    /** Its full health without whatever takes from it now. */
    private static double wholeHealth(LivingEntity one) {
        AttributeInstance max = one.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) return one.getMaxHealth();
        double added = max.getBaseValue(), more = 1, times = 1;
        for (AttributeModifier change : max.getModifiers()) {
            if (change.amount() <= 0) continue;
            switch (change.operation()) {
                case ADD_VALUE -> added += change.amount();
                case ADD_MULTIPLIED_BASE -> more += change.amount();
                case ADD_MULTIPLIED_TOTAL -> times *= 1 + change.amount();
            }
        }
        return added * more * times;
    }

    /** How much of a judgement gets through to this one: all of it (1), or 15% less for each Sequence it stands above the judge (0.4 at least). */
    public static float resisted(LivingEntity judge, LivingEntity one) {
        return (float) Math.min(1, SequenceGap.scale(SequenceGap.of(judge, one)));
    }

    /** Something kept this player from dying within the last second. */
    public static boolean justSaved(LivingEntity one) {
        Long at = SAVED.isEmpty() ? null : SAVED.get(one);
        return at != null && Math.abs(one.level().getGameTime() - at) < SAVED_TICKS;
    }

    /** It has less than this share of its full health left (a boss: less than bossLine), the line being lower for the strong. Never one who was just saved. */
    public static boolean isBelow(LivingEntity judge, LivingEntity one, float line, float bossLine) {
        return !justSaved(one) && one.getHealth() < one.getMaxHealth() * (isBoss(one) ? bossLine : line) * resisted(judge, one);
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
        else if (isBoss(one)) {
            float most = mostFrom(judge, one, bossShare), brings = isHeldBack(judge, one, damage) ? Math.min(damage, most) : damage;
            DamageLimit.run(one, most, () -> Spells.strikeTrue(judge, one, brings));
        } else Spells.strikeTrue(judge, one, damage);
        return outcome(one);
    }

    /** This stroke would not land now but wait (combat/FiledDamage: a Pending Approval on the judge). */
    private static boolean isHeldBack(LivingEntity judge, LivingEntity one, float damage) {
        return FiledDamage.wouldFile(one, judge instanceof Player player ? judge.damageSources().playerAttack(player) : judge.damageSources().mobAttack(judge), damage);
    }

    private static void kill(LivingEntity judge, LivingEntity one) {
        if (one instanceof Player) Spells.strikeWhole(judge, one, Spells.lethal(one));
        else Spells.execute(judge, one);
    }

    private static Outcome outcome(LivingEntity one) {
        return one.isAlive() ? Outcome.STRUCK : Outcome.ENDED;
    }

    // =========================
    // Who was saved
    // =========================

    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onExecutionsSaved(LivingDeathEvent event, boolean wasCancelled) {
        if (wasCancelled) saved(event.getEntity());
    }

    @SubscribeEvent(priority = Priority.MONITOR)
    public static void onExecutionsTotem(LivingUseTotemEvent event, boolean wasCancelled) {
        if (!wasCancelled) saved(event.getEntity());
    }

    private static void saved(LivingEntity one) {
        if (one instanceof Player && !one.level().isClientSide()) SAVED.put(one, one.level().getGameTime());
    }
}
