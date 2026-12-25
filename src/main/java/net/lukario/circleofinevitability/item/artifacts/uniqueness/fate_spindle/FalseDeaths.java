package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_edict.EternalEdictDeath;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The two false deaths of the spindle, both the pathway's own (EternalEdictDeath.feignDeath, dieInstead), for a bearer of any
 * Pathway or none:
 *
 *  - False Death (R, sealed too): they drop dead. A body of theirs lies there for a minute, whatever hunted them hunts it, all that is
 *    harmful falls onto it, and they walk away unseen and quick for FALSE_DEATH_SECONDS or until they strike.
 *  - Prepared Death (unsealed): it happens by itself on a killing blow, once in PREPARED_DEATH_EVERY_SECONDS. A false them dies of the
 *    blow and they stand up to 10 blocks away. SpindleSaves asks it, after The Fork and before Eternal Life.
 *
 * The body and the walk unseen end with the spindle (put away, death, logout, another dimension; Prepared Death's with the seal too).
 */
public final class FalseDeaths {
    /** Prepared Death's line in the tooltip. The save itself is not a boon's: see SpindleSaves. */
    static final UniquenessBoon PREPARED = new UniquenessBoon() {
        @Override public int minLevel() { return FateSpindle.UNSEALED; }

        @Override public Component describe() {
            return Component.literal("Prepared Death: every " + SpindleTuning.PREPARED_DEATH_EVERY_SECONDS / 60 + " min, a killing blow kills a false you."
                    + " You stand up to 10 blocks away with a third of your health, unseen for " + SpindleTuning.PREPARED_DEATH_UNSEEN_SECONDS + " s.");
        }
    };

    /** In the Uniqueness's saved state of the player: until when Prepared Death waits. */
    private static final String READY = "prepared_death_ready";

    /** The body the spindle left, and whether its owner still walks unseen for it. */
    private static final class Feigned {
        final @Nullable LivingEntity body;
        final boolean prepared;
        boolean unseen = true;

        Feigned(@Nullable LivingEntity body, boolean prepared) {
            this.body = body;
            this.prepared = prepared;
        }
    }

    private static final PlayerMap<Feigned> FEIGNED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private FalseDeaths() {}

    // =========================
    // False Death
    // =========================

    static boolean cast(ServerPlayer player, ServerLevel sl) {
        Vec3 at = player.position();
        int unseen = Math.round(SpindleTuning.FALSE_DEATH_SECONDS * 20 * FateSpindle.power(player));
        LivingEntity body = EternalEdictDeath.feignDeath(player, sl, unseen, () -> FateSpindleFx.falseDeath(player, at));
        if (body == null) {
            SpindlePowers.say(player, "There is no room for your body here.");
            FateSpindleFx.fails(player);
            return false;
        }
        FEIGNED.put(player, new Feigned(body, false));
        Spells.tell(player, Component.literal("You drop dead. Nobody sees you walk away, until you strike."));
        return true;
    }

    // =========================
    // Prepared Death
    // =========================

    /** True when it is not waiting. */
    public static boolean ready(ServerPlayer player) {
        return !SpindleSaves.timer(player).active(READY);
    }

    /** Ready again at once: tests, and a save that did not happen after all. */
    static void refund(ServerPlayer player) {
        SpindleSaves.timer(player).clear(READY);
    }

    /** They are dying of 'source': true, and a false them did. False: nothing was spent. */
    static boolean save(ServerPlayer player, DamageSource source) {
        float power = FateSpindle.power(player);
        if (power <= 0 || !FateSpindle.unsealed(player) || !ready(player) || !(player.level() instanceof ServerLevel sl)) return false;
        if (!DeathSaves.check(player, source).price(FateSpindle.UNIQUENESS).rules(Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS).claim()) return false;
        SpindleSaves.timer(player).start(READY, SpindleTuning.PREPARED_DEATH_EVERY_SECONDS * 20);
        LivingEntity body = EternalEdictDeath.dieInstead(player, sl, source.getEntity(), Math.min(1, SpindleTuning.PREPARED_DEATH_HEALTH * power),
                Math.round(SpindleTuning.PREPARED_DEATH_UNSEEN_SECONDS * 20 * power), (died, stands) -> FateSpindleFx.preparedDeath(player, died, stands));
        FEIGNED.put(player, new Feigned(body, true));
        Spells.tell(player, Component.literal("The one who died there was not you."));
        return true;
    }

    // =========================
    // Their end
    // =========================

    static void tick(ServerPlayer player) {
        Feigned one = FEIGNED.isEmpty() ? null : FEIGNED.get(player);
        if (one == null) return;
        if (one.unseen && !Unnoticed.isUnnoticed(player)) {
            one.unseen = false;
            FateSpindleFx.falseDeathEnds(player);
        }
        if (!one.unseen && (one.body == null || one.body.isRemoved())) FEIGNED.remove(player);
    }

    /** What the spindle feigned is over. What the pathway feigns by itself goes on. Safe to call at any time. */
    static void end(ServerPlayer player, FateSpindle.End why) {
        Feigned one = FEIGNED.get(player);
        if (one == null || why == FateSpindle.End.SEALED && !one.prepared) return;
        FEIGNED.remove(player);
        List<LivingEntity> lying = FalseBody.of(player);
        boolean another = !lying.isEmpty() && !lying.contains(one.body);        // the pathway's own came after it, and hides them now
        FalseBody.end(one.body);
        if (!one.unseen || another) return;
        EternalEdictDeath.showAgain(player);
        FateSpindleFx.falseDeathEnds(player);
    }
}
