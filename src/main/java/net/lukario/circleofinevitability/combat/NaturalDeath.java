package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.item.artifacts.fool.FoolResurrection;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniquenesses;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.DamageLink;
import net.lukario.circleofinevitability.status.DeathWard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * NaturalDeath: a death nobody dealt. It was simply this one's time: old age, the end of a life's thread, the last page.
 * There is no blow to stop, so no death ward, stand-in, totem, link or other save helps. Only a power that starts a
 * whole life over does: Reincarnation (Death, Wheel Of Fortune) and the Resurrection of the Fool's Mask.
 *
 *   switch (NaturalDeath.die(target, caster, true)) {
 *       case DEAD   -> ...      // it is gone; 'caster' has the credit for it
 *       case REBORN -> ...      // it started over
 *       case SPARED -> ...      // it cannot die at all (creative, a spectator, a training dummy)
 *   }
 *   NaturalDeath.die(target, null, false);        // nobody's work, and not even a new life is allowed
 *
 * One more power that starts a life over, once, in a static block. It raises the dying one itself and says true:
 *
 *   NaturalDeath.addRebirth(dying -> MyPhoenix.risesFromAsh(dying));
 *
 * A DeathWard that is a rebirth and not a save: arm it under the name REBIRTH (DeathWard.armWhen with an ability name).
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class NaturalDeath {

    public enum Outcome { DEAD, REBORN, SPARED }

    /** The ability name of a DeathWard that starts a life over. */
    public static final String REBIRTH = "rebirth";
    /** Their unnamed wards are their Reincarnation. */
    private static final Set<String> CYCLES = Set.of("Death", "Wheel Of Fortune");
    /** Saves that forget to ask whether they may are used up one after the other; more than this nobody has. */
    private static final int TRIES = 8;

    private static final List<Predicate<LivingEntity>> REBIRTHS = new ArrayList<>();

    static {
        addRebirth(NaturalDeath::resurrected);
    }

    private NaturalDeath() {}

    /** Once, in a static block: a power that starts a life over. It raises the one who is dying and says true, or does nothing and says false. */
    public static void addRebirth(Predicate<LivingEntity> rebirth) {
        REBIRTHS.add(rebirth);
    }

    /** Its time has come. 'cause' has the credit (null: nobody); 'mayBeReborn' false: not even a new life is allowed it. */
    public static Outcome die(LivingEntity target, @Nullable LivingEntity cause, boolean mayBeReborn) {
        if (!(target.level() instanceof ServerLevel) || !target.isAlive()) return target.isAlive() ? Outcome.SPARED : Outcome.DEAD;
        if (target instanceof Player player && (player.isSpectator() || player.getAbilities().invulnerable)) return Outcome.SPARED;
        if (mayBeReborn) for (Predicate<LivingEntity> rebirth : List.copyOf(REBIRTHS)) if (rebirth.test(target)) return Outcome.REBORN;
        DamageLink.clearRedirect(target);                       // a life that has run out cannot be passed on
        DamageLink.unshare(target);
        Object cycle = mayBeReborn && isRebirth(target) ? DeathWard.snapshot(target) : null;
        if (cycle == null) end(target, cause, () -> false);
        else DeathWard.withSnapshot(target, cycle, () -> end(target, cause, () -> DeathWard.snapshot(target) != cycle));
        if (!target.isAlive()) return Outcome.DEAD;
        return cycle != null && DeathWard.snapshot(target) != cycle ? Outcome.REBORN : Outcome.SPARED;
    }

    private static void end(LivingEntity target, @Nullable LivingEntity cause, java.util.function.BooleanSupplier reborn) {
        if (cause != null && cause != target && cause.level() == target.level()) Spells.strikeThrough(cause, target, Spells.lethal(target));
        for (int i = 0; i < TRIES && target.isAlive() && !reborn.getAsBoolean(); i++)
            if (target.level() instanceof ServerLevel now) target.kill(now);
    }

    /** The ward it wears starts a life over (a Reincarnation) instead of saving one. */
    public static boolean isRebirth(LivingEntity entity) {
        return DeathWard.isArmedBy(entity, REBIRTH) || DeathWard.isArmedBy(entity, "") && CYCLES.contains(Beyonders.pathwayOf(entity));
    }

    /** The Resurrection of the Fool's Mask, if one is left today. It asks the Decrees itself. */
    private static boolean resurrected(LivingEntity dying) {
        if (!(dying instanceof ServerPlayer player)) return false;
        for (Map.Entry<Wielder, UniquenessBoon> boon : Uniquenesses.boons(player))
            if (boon.getValue() == FoolResurrection.BOON && boon.getValue().savesFromDeath(boon.getKey(), player.damageSources().magic())) return true;
        return false;
    }
}
