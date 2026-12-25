package net.lukario.circleofinevitability.item.artifacts.uniqueness.fate_spindle;

import net.lukario.circleofinevitability.combat.DamageFx;
import net.lukario.circleofinevitability.combat.DamageLimit;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * One time an Edict comes true: what a Then gets to work with (Edicts.addThen). Kept as it is; whatever it does later (combat/Later) may
 * go on using it.
 */
public final class Breach {

    /** What somebody is to the writer. NONE: no law binds it, whatever it says. */
    public enum Side { ME, FRIEND, FOE, OTHER, NONE }

    public final ServerPlayer writer;
    /** Who did it, and who else had a part in it. */
    public final LivingEntity who;
    public final @Nullable LivingEntity other;
    public final ServerLevel level;
    public final Edict edict;
    public final Edicts.When when;
    public final Edicts.Then then;
    public final Side side;
    /**
     * The spindle's power now, a third more for everyone's law, less for whoever stands above the writer's Sequence and a little more below
     * it, and EDICT_THIRD times as much the third time for whom the Judge does not come.
     */
    public final float strength;
    /** The how manieth breach of this law by this one (0: a blessing). */
    public final int times;

    Breach(ServerPlayer writer, LivingEntity who, @Nullable LivingEntity other, ServerLevel level, Edict edict, Edicts.When when, Edicts.Then then, Side side, int times, float harder) {
        this.writer = writer;
        this.who = who;
        this.other = other;
        this.level = level;
        this.edict = edict;
        this.when = when;
        this.then = then;
        this.side = side;
        this.times = times;
        double gap = Math.clamp(SequenceGap.scale(SequenceGap.of(writer, who)), SpindleTuning.EDICT_GAP_LEAST, SpindleTuning.EDICT_GAP_MOST);
        strength = (float) (FateSpindle.power(writer) * (edict.who() == Edict.Who.EVERYONE ? SpindleTuning.EDICT_EVERYONE : 1) * gap * harder);
    }

    /** Of the writer's side: harm lands, but no more than EDICT_OWN_SHARE of it, and none of them dies of it. */
    public boolean isOwnSide() { return side == Side.ME || side == Side.FRIEND; }

    /**
     * Damage, 'amount' times the strength (half on a boss). A foe is struck in the writer's name. A friend, a servant and a neutral creature
     * are hurt by the law itself, so nobody turns on anybody for it; the writer by the spindle. It is no blow: nobody is safe from the next
     * one for it (nor for a moment longer than they were).
     */
    public void harm(float amount) {
        if (!who.isAlive()) return;
        float damage = amount * strength * (isOwnSide() ? SpindleTuning.EDICT_OWN_SHARE : SpindleFoes.isBoss(who) ? SpindleTuning.EDICT_BOSS : 1);
        if (side == Side.FOE) {
            SpindleWeaves.echo(writer, who, damage);
            return;
        }
        int safe = who.invulnerableTime;
        if (isOwnSide()) DamageLimit.run(who, Math.max(0, who.getHealth() - 1), () -> hurts(damage));
        else hurts(damage);
        who.invulnerableTime = safe;
    }

    private void hurts(float damage) {
        if (side == Side.ME) {
            FateSpindle.UNIQUENESS.wielder(level, writer, FateSpindle.stack(writer)).hurt(damage);
            return;
        }
        who.invulnerableTime = 0;
        DamageFx.credit(writer, who);                                           // the number is the writer's, the blame nobody's
        who.hurtServer(level, level.damageSources().magic(), damage);
    }

    /** How long a hold of so many ticks lasts here: half on a boss, 70% on a player, with the strength, and never more than half again. */
    public int length(int ticks) {
        return Math.clamp(Math.round(Spells.holdLength(who, ticks) * strength), Math.min(10, ticks), Math.max(ticks, ticks * 3 / 2));
    }
}
