package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Unspoken;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Unwritten: you put your finger on whatever an enemy is about to do, and it is rubbed out before it takes effect (combat/Unspoken). */
final class Unwritten {

    static final double REACH = 32;
    static final int WAITS = 200, FIGHT = 600;

    private Unwritten() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, DarknessPathway.grownReach(player, 2, REACH));
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) REACH + " blocks.");
        puts(player, sl, target);
        return AbilityWheel.Result.DONE;
    }

    static void puts(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you), ticks = DarknessPathway.grownTime(you, 2, WAITS);
        String tag = DarknessPathway.tag("unwritten", target);
        if (you instanceof ServerPlayer player) ConcealmentFx.unwrittenWaits(player, target, ticks, tag);
        Unspoken.next(target, sequence <= 1 ? 2 : 1, ticks, sequence <= 1 ? 2 : 1, (who, ability) -> {
            ConcealmentFx.unwritten(Eyes.all(sl), who, you);
            if (!(you instanceof ServerPlayer player)) return;
            player.sendOverlayMessage(Component.literal(ability + ": rubbed out."));
            if (Unspoken.left(who) == 0) Eyes.only(player).clear(who, tag);
        });
        if (sequence == 0) Unspoken.known(target, FIGHT);                                                                // what you have seen once does not work a second time
    }
}
