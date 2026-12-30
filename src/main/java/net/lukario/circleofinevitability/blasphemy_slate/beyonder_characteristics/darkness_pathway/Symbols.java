package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Symbols of Concealment and Terror: for ten seconds you are no person but hundreds of crimson signs in the dark. You drift among them, and where you are at the end you stand. */
final class Symbols {

    static final double WIDE = 48;
    static final int LASTS = 200;

    private record Signs(ServerPlayer you, ServerLevel sl, Vec3 at, long until) {}
    private static final Map<UUID, Signs> ALL = new HashMap<>();

    private Symbols() {}

    /** The key ends it early. */
    static boolean is(ServerPlayer player) { return ALL.containsKey(player.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (is(player)) {
            gathers(player);
            return AbilityWheel.Result.FREE;
        }
        Signs signs = new Signs(player, sl, player.position(), sl.getGameTime() + LASTS);
        ALL.put(player.getUUID(), signs);
        Invulnerable.grant(player, LASTS + 5);
        ConcealmentFx.symbols(Eyes.all(sl), player, WIDE, LASTS, DarknessPathway.tag("symbols", player));
        Later.run(sl, ConcealmentFx.ARE_SIGNS, () -> {
            if (ALL.get(player.getUUID()) != signs) return;
            HiddenBody.hide(player, LASTS);
            Flight.grant(player, LASTS);
        });
        return AbilityWheel.Result.DONE;
    }

    private static void gathers(ServerPlayer player) {
        Signs signs = ALL.remove(player.getUUID());
        if (signs == null) return;
        Flight.end(player);
        FallGuard.protect(player, 100);
        Invulnerable.end(player);
        if (player.level() != signs.sl) {
            HiddenBody.show(player);
            return;
        }
        Vec3 ground = Spells.groundNear(player, signs.sl, player.position(), 8);
        if (ground != null && player.isAlive()) player.teleportTo(ground.x, ground.y, ground.z);
        ConcealmentFx.symbolsGather(Eyes.all(signs.sl), signs.at, player.position(), player.getYRot(), DarknessPathway.tag("symbols", player));
        Later.run(signs.sl, ConcealmentFx.ARE_SIGNS, () -> HiddenBody.show(player));
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Signs signs : List.copyOf(ALL.values())) {
            long now = signs.sl.getGameTime();
            if (now >= signs.until || !signs.you.isAlive() || signs.you.level() != signs.sl) {
                gathers(signs.you);
                continue;
            }
            if (signs.you.position().distanceTo(signs.at) > WIDE) {
                Vec3 in = signs.at.add(signs.you.position().subtract(signs.at).normalize().scale(WIDE - 2));
                signs.you.teleportTo(in.x, in.y, in.z);
            }
            if (now % 10 != 0) continue;
            for (LivingEntity one : Spells.enemiesAround(signs.you, signs.sl, signs.at, WIDE)) {
                Root.applyOwned(one, "darkness_symbols", 15, Set.of(RootRestriction.ABILITIES, RootRestriction.TELEPORT));                  // silent, and no way out
                Moods.horror(signs.you, one, 40);
                Blind.apply(one, 30);
                if (one instanceof ServerPlayer player) DarknessHud.unseeing(player, 30);
                if (one instanceof Mob mob) mob.setTarget(null);
            }
        }
    }

    static void forget(ServerPlayer player) { gathers(player); }

    static void stops() { ALL.clear(); }
}
