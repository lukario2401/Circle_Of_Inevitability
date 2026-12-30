package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.HitForecast;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Unbound;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a Door Beyonder has without doing anything: Hard to keep, Audience, Premonition, and the seven small stars. */
final class DoorPassives {

    static final int LONGEST = 40, EARLY = 20, DEMIGOD_EARLY = 30, NOT_THERE = 600;
    static final double SEES = 32;
    private static final Map<UUID, Integer> HELD = new HashMap<>();
    private static final Map<UUID, Long> RESTS = new HashMap<>();
    private static final Map<UUID, Integer> SHOWN = new HashMap<>();

    private static final java.util.Set<UUID> FELT = new java.util.HashSet<>();

    private DoorPassives() {}

    static void init() { Root.addDurationScale((target, restriction) -> hold(target)); }

    /** Holds on them end sooner: a quarter from 9, a third from 7, half from 5. */
    static float hold(LivingEntity one) {
        if (!DoorPathway.isDoor(one, 9)) return 1;
        int sequence = DoorPathway.sequenceOf(one);
        return sequence <= 5 ? .5f : sequence <= 7 ? 2 / 3f : .75f;
    }

    static void tick(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        // from Sequence 3 on nothing holds them longer than two seconds
        if (sequence <= 3) {
            boolean held = Root.has(player, RootRestriction.MOVE) || Freeze.isFrozen(player);
            int ticks = held ? HELD.merge(player.getUUID(), 1, Integer::sum) : 0;
            if (!held) HELD.remove(player.getUUID());
            else if (ticks > LONGEST) {
                Unbound.breakControl(player);
                Root.remove(player);
                HELD.remove(player.getUUID());
                FormsFx.slipsFree(Eyes.all(sl), player);
            }
        }
        if (sequence <= 4) Worms.eyes(player, sl, sequence);
        if (sequence <= 5 && player.tickCount % 20 == 0) Travels.horizon(player, sl);
        if (sequence <= Book.WRITES && player.tickCount % 10 == 0) {
            Recording.looksAround(player);
            Readers.looks(player, sl);
        }
        if (player.tickCount % 10 == 0 && sequence <= 7) premonition(player, sl, sequence);
        if (player.tickCount % 40 == 0) {
            Integer before = SHOWN.put(player.getUUID(), sequence);
            if (before == null || before != sequence || player.tickCount % 400 == 0) DoorPathway.stars(player);
            if (sequence <= 8) {
                List<LivingEntity> watch = Tricks.watchers(player);
                for (int i = 0; i < Math.min(8, watch.size()); i++) TricksFx.audience(player, watch.get(i));
            }
        }
    }

    private static void premonition(ServerPlayer player, ServerLevel sl, int sequence) {
        HitForecast.Blow blow = HitForecast.worst(player, sl, SEES, sequence <= 4 ? DEMIGOD_EARLY : EARLY);
        if (blow == null) return;
        DoorHud.premonition(player, blow.from(), Math.max(10, blow.ticks()));
        if (FELT.add(player.getUUID())) {                                                       // acting: was it there when the blow came?
            Vec3 stood = player.position();
            float health = player.getHealth();
            net.lukario.circleofinevitability.combat.Later.run(sl, Math.max(1, blow.ticks()) + 12, () -> {
                FELT.remove(player.getUUID());
                if (player.isAlive() && player.level() == sl && player.getHealth() >= health && player.position().distanceTo(stood) > 1.5) net.lukario.circleofinevitability.advancing.Acting.did(player, "blow_avoided");
            });
        }
        if (sequence <= 2) PositionFx.shotAhead(Eyes.only(player), blow.from(), player.getBoundingBox().getCenter(), 12);
    }

    /** From Sequence 1 on, once every 30 seconds: where the blow lands they are not. */
    static boolean isNotThere(LivingEntity one, ServerLevel sl, float amount) {
        if (amount < 2 || !(one instanceof ServerPlayer) || !DoorPathway.isDoor(one, 1) || RESTS.getOrDefault(one.getUUID(), 0L) > sl.getGameTime()) return false;
        RESTS.put(one.getUUID(), sl.getGameTime() + NOT_THERE);
        DoorsFx.goesThrough(Eyes.all(sl), one.getBoundingBox().getCenter(), one.getBoundingBox().getCenter().add(one.getLookAngle()));
        return true;
    }

    static void left(ServerPlayer player) { if (SHOWN.remove(player.getUUID()) != null) DoorHud.hideStars(player); }

    static void forget(UUID who) {
        FELT.remove(who);
        HELD.remove(who);
        RESTS.remove(who);
        SHOWN.remove(who);
    }
}
