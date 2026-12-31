package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Your Misfortune Is Me: you are gone (status/Phase), and wherever an enemy has a mishap you step out beside it and strike. The key brings you back. */
final class MisfortuneIsMe {

    static final String SELF = "darkness_misfortune";
    static final int LASTS = 600, REST = 20;
    static final double REACH = 64;

    private static final class Me {
        final ServerPlayer you;
        long next;

        Me(ServerPlayer you) { this.you = you; }
    }

    private static final Map<UUID, Me> ALL = new HashMap<>();

    static { Phase.addListener((who, why) -> { if (ALL.remove(who.getUUID()) != null) returns(who); }); }

    private MisfortuneIsMe() {}

    static void init() {}

    static boolean is(ServerPlayer player) { return ALL.containsKey(player.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            Phase.leave(player);
            return AbilityWheel.Result.FREE;
        }
        MisfortuneFx.becomesMisfortune(Eyes.all(sl), player);
        // a cast ends what hides its caster, so it begins a little later
        Later.run(sl, MisfortuneFx.ARE_GONE, () -> { if (player.isAlive() && player.level() == sl && Phase.enter(player, LASTS, SELF)) ALL.put(player.getUUID(), new Me(player)); });
        return AbilityWheel.Result.DONE;
    }

    private static void returns(LivingEntity who) {
        if (who.level() instanceof ServerLevel sl) ConcealmentFx.mistLifts(Eyes.all(sl), who, DarknessPathway.tag("misfortune", who));
    }

    /** Somebody has a mishap, whoever is to blame. */
    static void happened(LivingEntity victim, ServerLevel sl) {
        if (ALL.isEmpty()) return;
        for (Me me : List.copyOf(ALL.values())) {
            boolean god = DarknessPathway.sequenceOf(me.you) == 0;
            long now = sl.getGameTime();
            if (now < me.next || me.you.level() != sl || !Spells.isEnemy(me.you, victim) || victim.distanceTo(me.you) > (god ? REACH * 2 : REACH)) continue;
            me.next = now + (god ? REST / 2 : REST);
            MisfortuneFx.stepsOut(Eyes.all(sl), victim);
            Later.run(sl, MisfortuneFx.STEPS_OUT_HITS, () -> {
                if (me.you.isAlive() && victim.isAlive() && victim.level() == sl)
                    DarknessPathway.strike(me.you, victim, DarknessGrowth.IS_ME.floatAt(DarknessPathway.sequenceOf(me.you)), DarknessPathway.How.PLAIN);
            });
        }
    }

    static void stops() { ALL.clear(); }
}
