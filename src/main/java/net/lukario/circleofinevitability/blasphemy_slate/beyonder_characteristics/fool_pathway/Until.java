package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Something that lasts for a while on somebody: until when, for each of them. Not saved. */
final class Until {

    private final Map<UUID, Long> until = new HashMap<>();

    void set(Entity who, int ticks) { until.put(who.getUUID(), who.level().getGameTime() + ticks); }

    int left(@Nullable Entity who) { return who != null && until.get(who.getUUID()) instanceof Long end ? (int) Math.max(0, Math.min(Integer.MAX_VALUE, end - who.level().getGameTime())) : 0; }

    boolean is(@Nullable Entity who) { return !until.isEmpty() && left(who) > 0; }

    boolean end(UUID who) { return until.remove(who) != null; }

    void clear() { until.clear(); }
}
