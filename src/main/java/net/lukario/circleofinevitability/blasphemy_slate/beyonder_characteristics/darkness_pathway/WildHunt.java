package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.SpiritsFx.Spirit;

/** Wild Hunt: all your spirits break out together and ride down a lane. Each strikes everybody in it once and leaves its own mark. Two shades of your own always ride. */
final class WildHunt {

    static final double WIDE = 5, LONG = 20, LONGER = 4, SEEKS = 48, JOINS = 32;
    static final int SHADES = 2, HUNTS = 400, EVERY = 100;

    private WildHunt() {}

    /** From Sequence 4 on you ride along, if you like. */
    static void choose(ServerPlayer player) {
        if (DarknessPathway.sequenceOf(player) > 4) return;
        boolean stays = Kept.chosen(player, "wild_hunt", "").equals("stay");
        AbilityList.create("darkness_hunt").title("Do you ride along?")
                .row(DarknessPathway.icon("wild_hunt"), "Ride along", "").description("You cross the whole lane with them, and nothing can hit you until you arrive.").marked(!stays)
                .row(DarknessPathway.icon("shade"), "Stay where you are", "").description("They ride without you.").marked(stays)
                .onPick((you, picks) -> { if (!picks.isEmpty()) Kept.choose(you, "wild_hunt", picks.getFirst() == 1 ? "stay" : ""); }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        List<Spirit> riders = riders(player, sl, sequence);
        Vec3 from = player.position(), way = Spells.flatLook(player);
        double length = rides(player, sl, from, way, riders, 1);
        if (sequence <= 4 && !Kept.chosen(player, "wild_hunt", "").equals("stay")) ridesAlong(player, sl, from, way, length);
        if (sequence <= 1) Later.run(sl, SpiritsFx.huntAt(riders.size(), length) + 6, () -> { if (player.isAlive() && player.level() == sl) rides(player, sl, from.add(way.scale(length)), way.scale(-1), riders, .5f); });
        if (sequence == 0) Later.repeat(sl, EVERY, HUNTS, tick -> {
            if (!player.isAlive() || player.level() != sl) return false;
            LivingEntity next = tick == 0 ? null : Spells.nearest(Spells.enemiesAround(player, sl, player.position(), SEEKS), player);
            if (next == null) return true;
            Vec3 there = next.position(), toward = there.subtract(player.position()).multiply(1, 0, 1);
            toward = toward.lengthSqr() < .01 ? way : toward.normalize();
            rides(player, sl, there.subtract(toward.scale(length / 2)), toward, riders, 1);
            return true;
        });
        return AbilityWheel.Result.DONE;
    }

    /** Who comes out of your teeth, as many as may ride; null is a shade. */
    private static List<Spirit> riders(ServerPlayer player, ServerLevel sl, int sequence) {
        List<Spirit> all = new ArrayList<>();
        int most = DarknessGrowth.HUNT_RIDERS.intAt(sequence);
        Map<Spirit, Integer> teeth = Teeth.all(player);
        teeth.forEach((spirit, many) -> { for (int i = 0; i < many; i++) all.add(spirit); });
        if (sequence <= 1) for (Mob wild : WildSpirits.around(sl, player.position(), JOINS)) all.add(WildSpirits.kindOf(wild));
        while (all.size() > most) all.removeLast();
        for (int i = 0; i < SHADES && all.size() < most; i++) all.add(null);
        return all;
    }

    /** They ride from here along 'way'. How long the lane is. */
    static double rides(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 way, List<Spirit> riders, float share) {
        int sequence = DarknessPathway.sequenceOf(you);
        double wanted = LONG + LONGER * Math.max(0, 5 - sequence);
        if (sequence > 3) {                                                                                               // before that a wall stops it
            Vec3 chest = from.add(0, 1.2, 0);
            wanted = Math.max(2, Math.min(wanted, sl.clip(new ClipContext(chest, chest.add(way.scale(wanted)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you)).getLocation().distanceTo(chest)));
        }
        double length = wanted;
        float yaw = Spells.yawOf(way), damage = DarknessGrowth.HUNT.floatAt(sequence) * share;
        SpiritsFx.hunt(sequence <= 2 && you instanceof ServerPlayer player ? Eyes.only(player) : Eyes.all(sl), from, yaw, length, WIDE, riders);
        for (LivingEntity one : Spells.enemiesAround(you, sl, from.add(way.scale(length / 2)), length / 2 + WIDE)) {
            double far = far(from, way, one);
            if (!inLane(from, way, one, length)) continue;
            if (sequence <= 2 && one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("A cold wind."));
            for (int n = 0; n < riders.size(); n++) {
                Spirit rider = riders.get(n);
                Later.run(sl, SpiritsFx.huntAt(n, far), () -> {
                    if (!you.isAlive() || !one.isAlive() || one.level() != sl || !inLane(from, way, one, length + LONGER)) return;
                    strikes(you, sl, one, rider, damage, yaw);
                    boolean flees = far(from, way, one) > far + .8;
                    if (sequence <= 3 && flees && one.isAlive()) strikes(you, sl, one, rider, damage, yaw);                 // whoever runs from it is struck twice
                });
            }
        }
        return length;
    }

    private static double far(Vec3 from, Vec3 way, LivingEntity one) { return Math.max(0, one.position().subtract(from).dot(way)); }

    private static boolean inLane(Vec3 from, Vec3 way, LivingEntity one, double length) {
        Vec3 to = one.position().subtract(from);
        double far = to.dot(way);
        return far > -1 && far <= length + 1 && Math.abs(to.y) < 6 && to.subtract(way.scale(far)).horizontalDistance() <= WIDE / 2 + one.getBbWidth() / 2;
    }

    private static void strikes(LivingEntity you, ServerLevel sl, LivingEntity one, Spirit rider, float damage, float yaw) {
        Spirits.One mark = rider == null ? null : Spirits.ALL.get(rider);
        SpiritsFx.riderStrikes(Eyes.all(sl), one, yaw);
        float hits = damage * (mark == null ? 1 : mark.blow) * Spirits.harder(you, one);
        for (int i = mark != null && mark.twice ? 2 : 1; i > 0 && one.isAlive(); i--) DarknessPathway.strike(you, one, hits, mark != null && mark.pierces ? DarknessPathway.How.TRUE : DarknessPathway.How.PLAIN);
        if (mark != null && one.isAlive()) mark.mark.on(you, one, sl);
    }

    /** You cross the whole lane with them, and nothing can hit you until you arrive. */
    private static void ridesAlong(ServerPlayer player, ServerLevel sl, Vec3 from, Vec3 way, double length) {
        if (!Teleport.canGo(player)) return;
        int ticks = (int) Math.ceil(length / SpiritsFx.HUNT_SPEED), all = SpiritsFx.HUNT_STARTS + ticks + 2;
        Invulnerable.grant(player, all);
        HiddenBody.hide(player, all);
        FallGuard.protect(player, all + 60);
        SpiritsFx.spirit(Eyes.all(sl), player, Spirit.SHADOW, all, DarknessPathway.tag("rides", player));
        Later.run(sl, SpiritsFx.HUNT_STARTS, () -> Later.repeat(sl, 1, ticks, tick -> {
            if (!player.isAlive() || player.level() != sl) return false;
            player.setDeltaMovement(way.x * SpiritsFx.HUNT_SPEED, player.horizontalCollision ? .5 : Math.max(-.2, player.getDeltaMovement().y), way.z * SpiritsFx.HUNT_SPEED);
            player.hurtMarked = true;
            return true;
        }, () -> {
            HiddenBody.show(player);
            Eyes.all(sl).clear(player, DarknessPathway.tag("rides", player));
            if (!player.isAlive() || player.level() != sl) return;
            Vec3 end = Spells.groundNear(player, sl, from.add(way.scale(length - 1)), 6);
            player.setDeltaMovement(Vec3.ZERO);
            player.hurtMarked = true;
            Vec3 spot = end == null ? null : Teleport.standNear(player, sl, end, 3);
            if (spot != null) Teleport.of(player).fallGuard(40).go(sl, spot);
        }));
    }
}
