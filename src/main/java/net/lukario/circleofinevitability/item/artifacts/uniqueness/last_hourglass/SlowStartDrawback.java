package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Downside 2, Slow start: SLOW_START_LESS less damage in the first SLOW_START_SECONDS of a fight, the blow that begins it
 * included (the Hours' own fight: a lull does not bring it back, only HOURS_FORGET_SECONDS of peace). HourglassPrices.onHourglassSlowBlow takes it off each blow.
 */
public final class SlowStartDrawback implements UniquenessDrawback {
    /** Those who were shown that their blows are weak now. */
    private static final PlayerMap<Boolean> SHOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    @Override
    public Component describe() {
        return Component.literal("Slow start: you do " + Math.round(HourglassTuning.SLOW_START_LESS * 100) + "% less damage in the first "
                + HourglassTuning.SLOW_START_SECONDS + " s of a fight.");
    }

    /** Is their fight still in its first seconds? A blow at a foe out of any fight begins one. */
    static boolean isSlow(ServerPlayer player, LivingEntity victim) {
        return Hours.inFight(player) ? early(player) : HourglassFoes.isFoe(player, victim);
    }

    private static boolean early(ServerPlayer player) {
        return Hours.fightTicks(player) <= HourglassTuning.SLOW_START_SECONDS * 20L;
    }

    /** What is left of a blow. */
    float share(Wielder w) {
        w.reveal(this);
        if (SHOWN.put(w.player(), true) == null) HourglassFx.slowStart(w.player());
        return Math.max(0, 1 - HourglassTuning.SLOW_START_LESS * w.strength());
    }

    @Override
    public void second(Wielder w) {
        if (!SHOWN.has(w.player())) return;
        boolean fighting = Hours.inFight(w.player());
        if (fighting && early(w.player())) return;
        SHOWN.remove(w.player());
        if (fighting && UniquenessItem.active(this, w)) HourglassFx.slowStartOver(w.player());
    }
}
