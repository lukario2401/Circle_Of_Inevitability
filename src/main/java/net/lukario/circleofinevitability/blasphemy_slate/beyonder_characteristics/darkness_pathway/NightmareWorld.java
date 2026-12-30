package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Nightmare World: everybody around falls into one great dream, and you walk about in it awake. From Sequence 2 on Shape the Dream shapes it for all of
 * them. Friends in it are safe: no madness reaches them, and whoever would die only wakes up.
 */
final class NightmareWorld {

    static final int LASTS = 600, FOR_EVER = 1 << 30, LOOK = 600;

    static final class World {
        final LivingEntity you;
        final ServerLevel sl;
        final Vec3 at;
        final double radius;
        final long began, until;
        final Map<UUID, Integer> minds = new HashMap<>();
        /** Whoever has woken from it is out of it. */
        final Set<UUID> out = new HashSet<>();

        World(LivingEntity you, ServerLevel sl, double radius, int ticks) {
            this.you = you;
            this.sl = sl;
            this.at = you.position();
            this.radius = radius;
            this.began = sl.getGameTime();
            this.until = began + ticks;
        }

        boolean has(LivingEntity one) { return one.level() == sl && one.position().distanceTo(at) <= radius && !out.contains(one.getUUID()); }
    }

    private static final Map<UUID, World> WORLDS = new HashMap<>();

    private NightmareWorld() {}

    /** The key ends it. */
    static boolean ends(ServerPlayer player) { return WORLDS.containsKey(player.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (ends(player)) {
            closes(player);
            return AbilityWheel.Result.FREE;
        }
        opens(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void opens(LivingEntity you, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(you), ticks = sequence == 0 ? FOR_EVER : LASTS;
        double radius = DarknessGrowth.WORLD.at(Math.min(3, sequence));
        World world = new World(you, sl, radius, ticks);
        WORLDS.put(you.getUUID(), world);
        DreamsFx.nightmareWorld(Eyes.all(sl), world.at, radius, Math.min(ticks, LOOK), tag(you));
        Later.run(sl, DreamsFx.WORLD_FOLDED, () -> {
            if (!you.isAlive() || WORLDS.get(you.getUUID()) != world) return;
            List<LivingEntity> fell = new ArrayList<>();
            for (LivingEntity one : Spells.enemiesAround(you, sl, world.at, radius)) {
                int time = DarknessPathway.great(one) ? LASTS / 2 : Math.min(ticks, 72000);
                if (!Tide.canGoUnder(one) || (time = DarknessPathway.holdFor(one, "nightmare_world", time)) == 0) continue;
                Sleepers.Sleep sleep = Sleepers.put(you, one, time, false);
                if (sleep == null) continue;
                fell.add(one);
                DreamsFx.fallsAsleep(Eyes.all(sl), one, Math.min(time, LASTS), Dreaming.tag(one));
                if (one instanceof ServerPlayer player) DarknessHud.dreams(player, time);
                if (sequence <= 1) sleep.onWake.add(() -> {                                                     // what went wrong in it goes wrong outside too
                    Misfortune.add(one, you, 3, Misfortune.MAX_LEVEL, 600);
                    Misfortune.trigger(one, false);
                });
            }
            for (LivingEntity one : fell) if (Sleepers.of(one) instanceof Sleepers.Sleep sleep) sleep.with = List.copyOf(fell);
        });
    }

    private static String tag(LivingEntity you) { return DarknessPathway.tag("nightmare_world", you); }

    static void closes(LivingEntity you) {
        World world = WORLDS.remove(you.getUUID());
        if (world == null) return;
        DreamsFx.worldUnfolds(Eyes.all(world.sl), world.at, world.radius, tag(you));
        for (Sleepers.Sleep sleep : Sleepers.all()) if (sleep.by == you && !sleep.under && sleep.began <= world.began + DreamsFx.WORLD_FOLDED + 2 && sleep.began >= world.began && world.has(sleep.who)) Sleepers.wake(sleep.who);
    }

    static void tick(MinecraftServer server) {
        if (WORLDS.isEmpty()) return;
        for (World world : List.copyOf(WORLDS.values())) {
            long age = world.sl.getGameTime() - world.began;
            if (!world.you.isAlive() || world.you.level() != world.sl || world.sl.getGameTime() >= world.until) {
                closes(world.you);
                continue;
            }
            if (age > 0 && age % (LOOK - 20) == 0) DreamsFx.nightmareWorld(Eyes.all(world.sl), world.at, world.radius, LOOK, tag(world.you));
            if (age % 20 != 0) continue;
            for (LivingEntity one : Spells.alliesAround(world.you, world.sl, world.at, world.radius)) {         // no madness reaches a soul that dreams with you
                int before = world.minds.computeIfAbsent(one.getUUID(), id -> Madness.get(one)), now = Madness.get(one);
                if (now > before) Madness.reduce(one, now - before);
            }
        }
    }

    /** Whoever of your friends would die in it only wakes up. */
    static boolean saves(LivingEntity victim) {
        for (World world : WORLDS.values()) {
            if (!world.has(victim) || victim != world.you && !Spells.isFriend(world.you, victim)) continue;
            world.out.add(victim.getUUID());
            victim.setHealth(Math.max(1, victim.getMaxHealth() * .3f));
            net.lukario.circleofinevitability.combat.DeathSaves.grace(victim, net.lukario.circleofinevitability.combat.DeathSaves.GRACE);
            DreamsFx.wakesUp(Eyes.all(world.sl), victim, Dreaming.tag(victim));
            return true;
        }
        return false;
    }

    static void forget(LivingEntity you) { closes(you); }

    static void stops() { WORLDS.clear(); }
}
