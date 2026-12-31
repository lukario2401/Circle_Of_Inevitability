package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Paces: how far somebody has walked since you last asked. For a thing that hears every step, an eye that only sees what moves, a ground that punishes
 * whoever keeps going. Players and mobs alike, measured by where they are and not by what they seem to do. One for each ability (server thread only):
 *
 *   private final Paces paces = new Paces();
 *
 *   if (paces.walked(one) > .15) touches(one);        // ask at a steady beat, every 5 ticks for example; blocks, sideways only
 *   paces.forget(one.getUUID());                      // or let the whole object go
 *
 * 0 the first time and after a long pause, and for whoever does not walk by themselves: a rider, somebody thrown or pulled (Deeds.thrown), somebody who has
 * just been teleported. Rising and falling is no step.
 * Whether somebody runs, strikes, casts or jumps is combat/Deeds. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Paces {

    /** Faster than this (blocks a tick) nobody walks: they were teleported. */
    public static double CARRIED = 1.25;
    /** Not asked for so long, and it begins anew (ticks). */
    public static final int FORGETS = 60;

    private record Print(Level level, Vec3 at, long when) {}

    private final Map<UUID, Print> prints = new HashMap<>();

    public double walked(LivingEntity one) {
        long now = one.level().getGameTime();
        Print before = prints.put(one.getUUID(), new Print(one.level(), one.position(), now));
        if (before == null || before.level != one.level() || now <= before.when || now - before.when > FORGETS || one.isPassenger() || Deeds.isThrown(one)) return 0;
        double far = one.position().subtract(before.at).horizontalDistance();
        return far > CARRIED * (now - before.when) ? 0 : far;
    }

    public void forget(UUID who) { prints.remove(who); }

    public void forget(Entity who) { forget(who.getUUID()); }

    public void clear() { prints.clear(); }
}
