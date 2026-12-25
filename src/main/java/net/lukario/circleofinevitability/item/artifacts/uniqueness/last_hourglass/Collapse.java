package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Organisations.Organisation;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.raid.Raider;

import java.util.ArrayList;
import java.util.List;

/**
 * Collapse (part 7): the holder kills the leader of a sick pack, and those left turn on each other for COLLAPSE_SECONDS
 * (dormant: half). Who belongs together and who leads is combat/Organisations: three or more monsters of one kind, a
 * raid, a master and its court. The pack is sick when at least COLLAPSE_SICK_SHARE of those left carry the holder's
 * disease. Death by that disease is the holder's kill too.
 *
 * A leader that was hollow when it died led nobody any more. Bosses keep their heads, and one of a stronger Sequence may. The turning is a plain Taunt: it runs out by itself.
 *
 *   Collapse.of(player, dead)     // what the kill does. How many turned
 */
public final class Collapse implements UniquenessBoon {

    public static final Collapse BOON = new Collapse();

    private Collapse() {}

    @Override
    public Component describe() {
        return Component.literal("Collapse: kill the leader of a pack that is at least half sick, and the rest turn on each other for "
                + HourglassTuning.COLLAPSE_SECONDS + " s.");
    }

    @Override
    public void killed(Wielder w, LivingEntity victim) {
        if (victim.getHealth() <= 0f) of(w.player(), victim);
    }

    /** 'dead' was just killed by the player: if it led a sick pack, the rest turn on each other. Returns how many do. */
    public static int of(ServerPlayer player, LivingEntity dead) {
        if (LastHourglass.power(player) <= 0 || dead.level() != player.level() || HollowLeader.diedHollow(dead)) return 0;
        Organisation its = Organisations.leftBy(dead);
        if (its != null && its.kind().equals(Organisations.COURT) && its.leader() == dead) {       // its own servants, and the pack it led
            Organisation pack = Organisations.packLeftBy(dead);
            if (pack != null) its = pack;
        }
        if (its == null || !led(dead, its)) return 0;
        List<LivingEntity> left = new ArrayList<>(its.members());
        left.removeIf(one -> one == dead || !HourglassFoes.isFoe(player, one));
        if (left.size() < 2) return 0;
        long sick = left.stream().filter(one -> HourglassPlague.isSick(player, one)).count();
        if (sick < left.size() * HourglassTuning.COLLAPSE_SICK_SHARE) return 0;
        left.removeIf(one -> !(one instanceof Mob) || HourglassFoes.isBoss(one) || !HourglassPlague.takes(player, one));
        int turned = Taunt.brawl(left, HourglassPlague.ticks(player, HourglassTuning.COLLAPSE_SECONDS), player.getRandom());
        if (turned == 0) return 0;
        HourglassFx.collapse(player, dead.position(), left);
        player.sendOverlayMessage(Component.literal("Their leader is gone. They turn on each other.").withStyle(ChatFormatting.GRAY));
        return turned;
    }

    /** Its leader; for raiders also the one with the banner, whose raid has let go of it by the time it dies. */
    private static boolean led(LivingEntity dead, Organisation its) {
        return its.leader() == dead || dead instanceof Raider raider && raider.isPatrolLeader();
    }
}
