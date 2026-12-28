package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * The Wooden Castle: a hall of roots 20 blocks wide for 60 seconds, no real blocks. Every enemy inside feeds it 3 health a second; at
 * 100 its master counts one Sequence stronger, at 300 two. Its gate has 400 health (Sequence 2 and stronger do five times as much).
 */
final class WoodenCastle {

    static final int TICKS = 1200, RADIUS = 10;
    static final String GROUP = "patriarch_castle";

    private static final class Castle {
        final ServerPlayer master;
        final ServerLevel level;
        final Vec3 middle;
        final Mob gate;
        final long until;
        float fed;
        /** The enemies the walls have closed in. */
        final Set<LivingEntity> held = new HashSet<>();

        Castle(ServerPlayer master, ServerLevel level, Vec3 middle, Mob gate) {
            this.master = master;
            this.level = level;
            this.middle = middle;
            this.gate = gate;
            this.until = level.getGameTime() + TICKS;
        }
    }

    private static final Map<UUID, Castle> STANDING = new HashMap<>();

    private WoodenCastle() {}

    /** How many Sequences stronger its master counts now. */
    static int strength(Player player) {
        Castle castle = STANDING.get(player.getUUID());
        if (castle == null || castle.level != player.level() || player.position().distanceToSqr(castle.middle) > RADIUS * RADIUS) return 0;
        return castle.fed >= 300 ? 2 : castle.fed >= 100 ? 1 : 0;
    }

    static boolean isGate(LivingEntity one) {
        return !STANDING.isEmpty() && STANDING.values().stream().anyMatch(castle -> castle.gate == one);
    }

    static AbilityWheel.Result build(ServerPlayer player, ServerLevel sl) {
        fall(player.getUUID());
        Vec3 middle = player.position(), front = Spells.groundAt(player, sl, middle.add(Spells.flatLook(player).scale(RADIUS)));
        Mob gate = Construct.of(EntityTypes.IRON_GOLEM).health(400).lasts(TICKS).limit(GROUP, 1).onEnd((gone, why) -> fall(player.getUUID()))
                .build(player, sl, front, player.getYRot() + 180);
        if (gate == null) return Patriarch.refuse(player, "There is no room for its gate.");
        gate.setNoAi(true);
        gate.addTag(PatriarchHigherEvents.GATE);
        HiddenBody.hide(gate, TICKS + 40);
        Castle castle = new Castle(player, sl, middle, gate);
        STANDING.put(player.getUUID(), castle);
        walls(castle, player.getYRot());
        Spells.sound(sl, middle, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 2f, 0.4f);
        return AbilityWheel.Result.DONE;
    }

    private static void walls(Castle castle, float yaw) {
        int pieces = 14;
        for (int i = 0; i < pieces; i++) {
            float turn = yaw + i * 360f / pieces;
            Vec3 at = castle.middle.add(Vec3.directionFromRotation(0, turn).scale(RADIUS));
            PatriarchFx.at(castle.level, i == 0 ? "castle_gate" : "castle_wall", at, turn + 180, TICKS);
            Vec3 post = castle.middle.add(Vec3.directionFromRotation(0, turn + 180f / pieces).scale(RADIUS));
            PatriarchFx.at(castle.level, "castle_pillar", post, turn, TICKS);
        }
    }

    /** Every tick: who is inside stays inside, while the gate stands. */
    static void tick() {
        for (Castle castle : STANDING.values()) {
            for (LivingEntity one : castle.held) {
                if (!one.isAlive() || one.level() != castle.level || Spells.cannotBeMoved(one)) continue;
                Vec3 out = one.position().subtract(castle.middle).multiply(1, 0, 1);
                if (out.lengthSqr() <= RADIUS * RADIUS) continue;
                Vec3 edge = castle.middle.add(out.normalize().scale(RADIUS - 0.6));
                one.teleportTo(edge.x, one.getY(), edge.z);
                one.setDeltaMovement(0, one.getDeltaMovement().y, 0);
                one.hurtMarked = true;
            }
            if (castle.level.getGameTime() % 10 == 0)
                for (LivingEntity one : Spells.enemiesAround(castle.master, castle.level, castle.middle, RADIUS - 1))
                    if (one != castle.gate) castle.held.add(one);
        }
    }

    /** Once a second. */
    static void second() {
        for (Castle castle : List.copyOf(STANDING.values())) {
            ServerPlayer master = castle.master;
            if (castle.level.getGameTime() >= castle.until || master.isRemoved() || !master.isAlive() || !castle.gate.isAlive()) {
                fall(master.getUUID());
                continue;
            }
            castle.fed += 3 * Spells.enemiesAround(master, castle.level, castle.middle, RADIUS).stream().filter(one -> one != castle.gate).count();
            HudCounter.show(master, "patriarch_castle", "", "Wooden Castle", Math.min(300, (int) castle.fed), 300, 0x9C7A55);
        }
    }

    static void fall(UUID master) {
        Castle castle = STANDING.remove(master);
        if (castle == null) return;
        HudCounter.hide(castle.master, "patriarch_castle");
        for (String model : new String[]{"castle_gate", "castle_wall", "castle_pillar"})
            net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(castle.level, castle.middle, "patriarch/" + model);
        if (castle.gate.isAlive()) Construct.end(castle.gate);
        Spells.sound(castle.level, castle.middle, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 2f, 0.4f);
    }

    static void stops() {
        STANDING.clear();
    }
}
