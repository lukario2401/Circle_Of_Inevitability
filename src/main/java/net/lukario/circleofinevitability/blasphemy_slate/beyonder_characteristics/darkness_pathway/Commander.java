package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Commander of Spirits (Sequence 1) and Call the Spirit Out (Sequence 0). Whoever serves a Darkness Beyonder is let go in the end, never killed by it. */
final class Commander {

    static final double WIDE = 64, WIDER = 128, CALLS = 32;
    static final int SLEEPS = 40, SERVES = 6000, BOSS = 120, BOSS_ZERO = 1200, FOR_GOOD = 72000, HOST = 64, OUT = 120;
    static final float EMPTY = 3;
    private static final String GROUP = "darkness_host";

    private record Serves(Mob mob, long until) {}
    private static final Map<UUID, Serves> SERVING = new HashMap<>();

    /** A body with nobody in it. */
    private record Empty(LivingEntity body, ServerPlayer by, Vec3 spirit, long until) {}
    private static final Map<UUID, Empty> EMPTIES = new HashMap<>();

    static { Marionette.noStrings(GROUP); }

    private Commander() {}

    /** It serves you for so long, and then it is free again. */
    static boolean serves(LivingEntity you, ServerLevel sl, Mob mob, int ticks, String group, int cap) {
        if (DarknessMatchups.belongsToDeath(you, mob) || !Marionette.controlInGroup(mob, you, ticks + 100, group, cap)) return false;
        SERVING.put(mob.getUUID(), new Serves(mob, sl.getGameTime() + ticks));
        return true;
    }

    static AbilityWheel.Result commands(ServerPlayer player, ServerLevel sl) {
        boolean zero = DarknessPathway.sequenceOf(player) == 0;
        double radius = zero ? WIDER : WIDE;
        List<LivingEntity> all = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), one -> one != player && one.isAlive() && !(one instanceof Player) && one.distanceTo(player) <= radius && answers(one)
                && !Marionette.isMarionetteOf(one, player) && !Spells.isFriend(player, one));
        if (all.isEmpty()) return DarknessPathway.refuse(player, "There is no spirit and nothing undead within " + (int) radius + " blocks.");
        SpiritsFx.commander(Eyes.all(sl), player, radius);
        for (LivingEntity one : all) {
            boolean boss = Spells.isBoss(one);
            int sleeps = boss ? zero ? BOSS_ZERO : BOSS : SLEEPS;
            Sleepers.put(player, one, sleeps, false);
            Root.applyOwned(one, "darkness_commander", Math.min(sleeps, SLEEPS), Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES));
            SpiritsFx.commanded(Eyes.all(sl), one, zero ? 200 : 100, DarknessPathway.tag("commanded", one));
            if (boss || !(one instanceof Mob mob)) continue;
            Later.run(sl, SpiritsFx.COMMANDED, () -> {
                if (!mob.isAlive() || !player.isAlive() || player.level() != sl) return;
                Sleepers.wake(mob);
                if (WildSpirits.isWild(mob)) {                                                                            // a wandering one goes where yours are
                    if (Teeth.add(player, WildSpirits.kindOf(mob))) WildSpirits.goes(mob);
                    return;
                }
                serves(player, sl, mob, zero ? FOR_GOOD : SERVES, GROUP, HOST);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    private static boolean answers(LivingEntity one) {
        BodyKind kind = BodyKind.of(one);
        return kind == BodyKind.SPIRIT || kind == BodyKind.UNDEAD;
    }

    static AbilityWheel.Result callsOut(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, CALLS);
        if (target == null) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) CALLS + " blocks.");
        if (BodyKind.of(target) == BodyKind.CONSTRUCT) return DarknessPathway.refuse(player, "There is nobody in it.");
        int ticks = DarknessPathway.holdFor(target, "spirit_out", DarknessPathway.great(target) ? OUT / 2 : OUT);
        if (ticks == 0) return DarknessPathway.refuse(player, "Its spirit holds on to the body: it was outside a moment ago.");
        float yaw = target.yBodyRot;
        Vec3 spirit = SpiritsFx.spiritSpot(target, yaw);
        SpiritsFx.spiritOut(Eyes.all(sl), target, yaw, ticks, DarknessPathway.tag("spirit_out", target));
        Root.applyOwned(target, "darkness_spirit_out", ticks, Set.of(RootRestriction.values()));
        if (target instanceof Mob mob) mob.setTarget(null);
        EMPTIES.put(target.getUUID(), new Empty(target, player, spirit, sl.getGameTime() + ticks));
        Tide.touched(player, target);
        return AbilityWheel.Result.DONE;
    }

    /** Three times the damage while nobody is in the body. */
    static float strikes(LivingEntity victim, float amount) { return !EMPTIES.isEmpty() && EMPTIES.containsKey(victim.getUUID()) ? amount * EMPTY : amount; }

    /** The body died first: the spirit goes into the tooth of whoever pulled it out. */
    static void dies(LivingEntity victim) {
        Empty empty = EMPTIES.remove(victim.getUUID());
        if (empty == null || victim instanceof Player || !empty.by.isAlive() || empty.by.level() != victim.level()) return;
        var spirit = WildSpirits.kindOf(victim);
        if (!Teeth.add(empty.by, spirit)) return;
        SpiritsFx.sealed(Eyes.all((ServerLevel) victim.level()), empty.by, empty.spirit.add(0, 1, 0));
        empty.by.sendOverlayMessage(net.minecraft.network.chat.Component.literal(spirit.title + " sits in your tooth."));
    }

    static void tick() {
        for (Iterator<Empty> it = EMPTIES.values().iterator(); it.hasNext(); ) {
            Empty one = it.next();
            if (one.body.isAlive() && !one.body.isRemoved() && one.until > one.body.level().getGameTime()) continue;
            it.remove();
            if (one.body.isAlive() && one.body.level() instanceof ServerLevel sl) SpiritsFx.spiritReturns(Eyes.all(sl), one.body, one.spirit, DarknessPathway.tag("spirit_out", one.body));
        }
        for (Iterator<Serves> it = SERVING.values().iterator(); it.hasNext(); ) {
            Serves one = it.next();
            if (one.mob.isAlive() && !one.mob.isRemoved() && one.until > one.mob.level().getGameTime()) continue;
            it.remove();
            if (one.mob.isAlive() && Marionette.isMarionette(one.mob)) Marionette.release(one.mob);
        }
    }

    static void stops() {
        SERVING.values().forEach(one -> { if (one.mob.isAlive()) Marionette.release(one.mob); });
        SERVING.clear();
        EMPTIES.clear();
    }
}
