package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Outbreak (part 7): OUTBREAK_SICK sick enemies within OUTBREAK_REACH blocks of the holder, and every one of them jumps to
 * Crisis. It looks once a second and goes off by itself, every OUTBREAK_EVERY_SECONDS at most (dormant: half as often).
 * It keeps for later while all of them are in Crisis already. An enemy of a stronger Sequence may resist.
 *
 *   Outbreak.tryNow(player)      // what the second does. True if it went off
 */
public final class Outbreak implements UniquenessBoon {

    public static final Outbreak BOON = new Outbreak();

    /** On the player: when it may go off again. */
    static final String READY_AT = "circle_of_inevitability_last_hourglass_outbreak";

    private Outbreak() {}

    @Override
    public Component describe() {
        return Component.literal("Outbreak: with " + HourglassTuning.OUTBREAK_SICK + " sick enemies within " + (int) HourglassTuning.OUTBREAK_REACH
                + " blocks, all of them jump to Crisis. Every " + HourglassTuning.OUTBREAK_EVERY_SECONDS + " s.");
    }

    @Override
    public void second(Wielder w) {
        tryNow(w.player());
    }

    /** Goes off if it can. False: resting, too few sick enemies, or none of them could go any further. */
    public static boolean tryNow(ServerPlayer player) {
        float power = LastHourglass.power(player);
        if (power <= 0 || player.isSpectator() || Timers.active(player, READY_AT)) return false;
        List<LivingEntity> sick = HourglassPlague.sickFoes(player, HourglassTuning.OUTBREAK_REACH);
        if (sick.size() < HourglassTuning.OUTBREAK_SICK) return false;
        List<LivingEntity> broken = new ArrayList<>();
        for (LivingEntity e : sick)
            if (e.isAlive() && HourglassPlague.takes(player, e) && HourglassPlague.toCrisis(player, e)) broken.add(e);
        if (broken.isEmpty()) return false;
        Timers.start(player, READY_AT, Math.round(HourglassTuning.OUTBREAK_EVERY_SECONDS * 20 / power));
        HourglassFx.outbreak(player, broken);
        player.sendOverlayMessage(Component.literal("Outbreak.").withStyle(ChatFormatting.GRAY));
        return true;
    }
}
