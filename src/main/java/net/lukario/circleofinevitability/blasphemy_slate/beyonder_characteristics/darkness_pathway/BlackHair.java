package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.FallGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Black Hair: it grows out of the dark round somebody and holds them, or pulls you to a wall. */
final class BlackHair {

    static final double REACH = 24, NEAR = 8, PULLS = 1.3;
    static final int HOLDS = 60, FOR_EVER = 72000;

    /** Whom the hair of somebody at Sequence 0 holds until they let go. */
    private static final Map<UUID, Set<LivingEntity>> HANGING = new HashMap<>();

    private BlackHair() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (letsGo(player)) {
            for (LivingEntity one : HANGING.remove(player.getUUID())) drops(one, sl);
            return AbilityWheel.Result.FREE;
        }
        double reach = DarknessPathway.grownReach(player, 4, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null) return pulls(player, sl, reach);
        return grows(player, sl, target) ? AbilityWheel.Result.DONE : DarknessPathway.refuse(player, "The hair does not take hold of it.");
    }

    /** At Sequence 0 the key lets go of whoever hangs in it. */
    static boolean letsGo(ServerPlayer player) {
        Set<LivingEntity> all = HANGING.get(player.getUUID());
        if (all == null) return false;
        all.removeIf(one -> !one.isAlive() || one.isRemoved());
        if (all.isEmpty()) HANGING.remove(player.getUUID());
        return !all.isEmpty();
    }

    static boolean grows(LivingEntity you, ServerLevel sl, LivingEntity target) {
        int sequence = DarknessPathway.sequenceOf(you), most = sequence == 0 ? 8 : sequence <= 3 ? 3 : 1;
        List<LivingEntity> targets = new ArrayList<>(List.of(target));
        for (LivingEntity one : Spells.enemiesAround(you, sl, target.position(), NEAR)) if (targets.size() < most && one != target) targets.add(one);
        boolean any = false;
        for (LivingEntity one : targets) any |= takes(you, sl, one, sequence);
        return any;
    }

    private static boolean takes(LivingEntity you, ServerLevel sl, LivingEntity one, int sequence) {
        if (DarknessMatchups.hasOwnHair(one)) return false;
        if (sequence > 1 && (BodyKind.of(one) == BodyKind.SPIRIT || Spells.cannotBeMoved(one) || one.getBbHeight() > 6)) return false;       // mist, shadows and giants
        boolean hangs = sequence == 0 && !DarknessPathway.great(one);
        int ticks = hangs ? FOR_EVER : DarknessPathway.hold(you, one, "hair", 4, HOLDS);
        if (ticks == 0) return false;
        String tag = DarknessPathway.tag("hair", one);
        Eyes eyes = sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl);
        NightFx.hair(eyes, one, hangs ? 1200 : ticks + NightFx.HAIR_HOLDS, tag);
        if (hangs) HANGING.computeIfAbsent(you.getUUID(), id -> new java.util.HashSet<>()).add(one);
        Later.run(sl, NightFx.HAIR_HOLDS, () -> Later.repeat(sl, 10, ticks, tick -> {
            if (!one.isAlive() || one.level() != sl || !you.isAlive() || hangs && !HANGING.getOrDefault(you.getUUID(), Set.of()).contains(one)) return false;
            EnumSet<RootRestriction> holds = EnumSet.of(RootRestriction.MOVE, RootRestriction.JUMP);
            if (sequence <= 1) holds.add(RootRestriction.TELEPORT);
            Root.applyOwned(one, tag, 12, holds);
            if (sequence <= 3) Moods.both(you, one, 40);
            else Moods.calm(you, one, 40);
            Tide.raise(you, one, 1);
            if (tick % 20 != 0) return true;
            NightFx.hairTightens(eyes, one);
            quietly(() -> DarknessPathway.strike(you, one, DarknessGrowth.HAIR.floatAt(sequence), DarknessPathway.How.PLAIN));
            return one.isAlive();
        }, () -> { if (hangs) drops(one, sl); }));
        return true;
    }

    /** A blow that wakes nobody and takes nobody's calm. */
    static void quietly(Runnable blow) {
        boolean before = DarknessPathway.quiet;
        DarknessPathway.quiet = true;
        try {
            blow.run();
        } finally {
            DarknessPathway.quiet = before;
        }
    }

    private static void drops(LivingEntity one, ServerLevel sl) {
        String tag = DarknessPathway.tag("hair", one);
        Root.removeOwned(one, tag);
        NightFx.hairLetsGo(Eyes.all(sl), one, tag);
    }

    /** Aimed at a block it pulls you there. */
    private static AbilityWheel.Result pulls(ServerPlayer player, ServerLevel sl, double reach) {
        var hit = player.pick(reach, 1, false);
        if (hit.getType() != HitResult.Type.BLOCK) return DarknessPathway.refuse(player, "Look at an enemy, or at something the hair can hold on to.");
        Vec3 to = hit.getLocation();
        FallGuard.protect(player, 100);
        Later.repeat(sl, 1, 30, tick -> {
            Vec3 at = player.getBoundingBox().getCenter(), way = to.subtract(at);
            if (!player.isAlive() || player.level() != sl || way.length() < 1.8 || player.isShiftKeyDown()) return false;
            if (tick % 3 == 0) NightFx.hairPulls(Eyes.all(sl), at, to);
            player.setDeltaMovement(way.normalize().scale(Math.min(PULLS, way.length() / 2)));
            player.hurtMarked = true;
            player.fallDistance = 0;
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    static void forget(ServerPlayer player) { if (HANGING.remove(player.getUUID()) instanceof Set<LivingEntity> all && player.level() instanceof ServerLevel sl) all.forEach(one -> drops(one, sl)); }

    static void stops() { HANGING.clear(); }
}
