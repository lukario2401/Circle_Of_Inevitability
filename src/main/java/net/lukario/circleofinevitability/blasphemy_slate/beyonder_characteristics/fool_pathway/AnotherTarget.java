package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Another Target: whatever this enemy aims at you is aimed at something else. First you look at the enemy, then at what it shall be. */
final class AnotherTarget {

    static final int TICKS = 400, PICKS = 200;
    static final double REACH = 48;

    /** At whom or what: somebody, or (null) a stone at 'stone'. */
    private record Turned(LivingEntity you, LivingEntity enemy, @Nullable LivingEntity other, @Nullable Vec3 stone, long until) {}
    private static final Map<UUID, Turned> TURNED = new HashMap<>();
    private record Picking(List<LivingEntity> enemies, long until) {}
    private static final Map<UUID, Picking> PICKING = new HashMap<>();
    private static boolean turning;

    private AnotherTarget() {}

    /** The enemy is chosen: the second look is free. */
    static boolean picks(ServerPlayer player) { return PICKING.get(player.getUUID()) instanceof Picking one && one.until > player.level().getGameTime(); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        double reach = FoolPathway.grownReach(player, 1, REACH);
        LivingEntity seen = Spells.aimEnemy(player, sl, reach);
        if (picks(player)) {
            Picking picking = PICKING.remove(player.getUUID());
            Vec3 stone = seen == null && player.pick(reach, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS ? hit.getLocation() : null;
            for (LivingEntity enemy : picking.enemies) if (enemy.isAlive()) turns(player, sl, enemy, seen != null ? seen : stone != null ? null : enemy, stone);
            return AbilityWheel.Result.FREE;
        }
        List<LivingEntity> enemies = new ArrayList<>();
        if (FoolPathway.sequenceOf(player) == 0) for (LivingEntity one : Spells.enemiesInSight(player, sl, reach, 90)) if (!FoolPathway.onlyLivesHere(player, one)) enemies.add(one);
        if (seen != null && !enemies.contains(seen)) enemies.add(seen);
        if (enemies.isEmpty()) return FoolPathway.refuse(player, "Look at an enemy");
        PICKING.put(player.getUUID(), new Picking(enemies, sl.getGameTime() + PICKS));
        for (LivingEntity enemy : enemies) turns(player, sl, enemy, enemy, null);                          // until you say what, it is itself
        player.sendOverlayMessage(Component.literal("At itself. Look at something else and use it again"));
        return AbilityWheel.Result.DONE;
    }

    static void turns(LivingEntity you, ServerLevel sl, LivingEntity enemy, @Nullable LivingEntity other, @Nullable Vec3 stone) {
        int ticks = FoolPathway.grownTime(you, 1, TICKS);
        TURNED.put(enemy.getUUID(), new Turned(you, enemy, other, stone, sl.getGameTime() + ticks));
        String tag = FoolPathway.tag("other_target", enemy);
        if (other != null) GraftFx.otherTarget(Eyes.all(sl), enemy, other, ticks, tag);
        else if (stone != null) GraftFx.otherTarget(Eyes.all(sl), enemy, stone, ticks, tag);
        if (enemy instanceof Mob && other != null && other != enemy) Taunt.apply(enemy, other, ticks);
    }

    /** What it aims at you lands there instead. True: it did not hit you. */
    static boolean hitsAnother(LivingEntity attacker, LivingEntity victim, float amount) {
        if (turning || TURNED.isEmpty() || !(TURNED.get(attacker.getUUID()) instanceof Turned one) || one.you != victim) return false;
        if (one.until <= victim.level().getGameTime()) {
            TURNED.remove(attacker.getUUID());
            return false;
        }
        if (one.other != null && one.other.isAlive() && one.other.level() == victim.level()) {
            turning = true;
            boolean deadly = FoolRituals.deadly(victim, amount);
            try {
                FoolPathway.strikeFlat(victim, one.other, amount, FoolPathway.How.PLAIN);
                if (deadly && !one.other.isAlive()) FoolRituals.fooled(victim, "fate");
            } finally {
                turning = false;
            }
        }
        return true;
    }

    static void forget(UUID who) {
        TURNED.remove(who);
        PICKING.remove(who);
    }

    static void stops() {
        TURNED.clear();
        PICKING.clear();
    }
}
