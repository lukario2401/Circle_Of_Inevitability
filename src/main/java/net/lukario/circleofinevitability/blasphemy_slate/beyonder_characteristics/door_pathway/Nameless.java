package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Strike Out a Name: whoever has none cannot be turned to, helped or heard (status/DeclaredDead does the most of it), and calls nobody. */
final class Nameless {

    static final int LASTS = 600, GREAT = 300;
    static final double REACH = 48;
    /** A mob's own name, kept with it until it has it back. */
    private static final String NAME = "door_struck_name";
    private static final Map<UUID, Long> STRUCK = new HashMap<>();

    private Nameless() {}

    static boolean is(LivingEntity one) { return !STRUCK.isEmpty() && STRUCK.getOrDefault(one.getUUID(), 0L) > one.level().getGameTime(); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel level) {
        Eye eye = Eye.of(player);
        ServerLevel sl = eye.level();
        LivingEntity target = eye.enemy(player, REACH);
        if (target == null) return DoorPathway.refuse(player, "Look at somebody whose name you want gone.");
        int ticks = DoorPathway.holdFor(player, target, "name", DoorLocks.great(target) ? GREAT : LASTS);
        if (ticks == 0) return DoorPathway.refuse(player, "It has had no name just now.");
        ConcealmentFx.strikeName(Eyes.all(sl), target, player, ticks, Space.tag("struck", target));
        Later.run(sl, ConcealmentFx.NAME_GONE, () -> {
            if (target.isAlive() && target.level() == sl) strikes(player, target, sl, ticks);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void strikes(ServerPlayer player, LivingEntity target, ServerLevel sl, int ticks) {
        STRUCK.put(target.getUUID(), sl.getGameTime() + ticks);
        DeclaredDead.apply(player, target, net.lukario.circleofinevitability.combat.Spells.isBoss(target) ? ticks * 2 : ticks);      // it halves a boss' time itself
        Enfeebled.remove(target, "declared_dead");                                       // it is forgotten, not weaker
        if (target instanceof ServerPlayer victim) FalseName.show(victim, " ", ticks);
        else if (target.getCustomName() != null) {
            target.getPersistentData().putString(NAME, target.getCustomName().getString());
            target.setCustomName(Component.literal(" "));
        } else {
            target.getPersistentData().putString(NAME, "");
            target.setCustomName(Component.literal(" "));                                // a boss bar takes its title from here
        }
        DoorLocks.open(player, target, Authority.CONCEALMENT);
        net.lukario.circleofinevitability.advancing.Acting.did(player, "enemy_hidden");
        Later.run(sl, ticks, () -> { if (!is(target)) named(target); });
    }

    /** It has its name back. Also when a world is read again. */
    static void named(LivingEntity one) {
        if (!one.getPersistentData().contains(NAME) || is(one)) return;
        String name = one.getPersistentData().getStringOr(NAME, "");
        one.getPersistentData().remove(NAME);
        one.setCustomName(name.isEmpty() ? null : Component.literal(name));
        STRUCK.remove(one.getUUID());
    }

    /** Nobody comes when it calls. True: this one is gone again. */
    static void joins(Mob mob, ServerLevel sl) {
        if (STRUCK.isEmpty()) return;
        Later.run(sl, 1, () -> {
            UUID master = mob instanceof Vex vex && vex.getOwner() != null ? vex.getOwner().getUUID() : DeclaredDead.masterOf(mob);
            if (master != null && STRUCK.getOrDefault(master, 0L) > sl.getGameTime() && mob.tickCount < 40) mob.discard();
        });
    }

    static void stops() { STRUCK.clear(); }
}
